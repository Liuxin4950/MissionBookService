package chat.liuxin.missionbook.sync;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/v1/sync/missions")
public class MissionSyncController implements DisposableBean {
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_:-]{0,127}");
    private static final int MAX_REQUEST_BYTES = 2 * 1024 * 1024;
    private final Map<String, String> accounts;
    private final MissionSyncStore store;
    private final ObjectReader writes;

    public MissionSyncController(@Value("${missionbook.sync.accounts-file:}") String accountsFile,
                                 @Value("${missionbook.sync.jdbc-url:}") String jdbcUrl,
                                 @Value("${missionbook.sync.username:}") String username,
                                 @Value("${missionbook.sync.password:}") String password,
                                 ObjectMapper mapper) throws IOException {
        writes = mapper.readerFor(Write.class).with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES,
                DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
        if (accountsFile.isBlank() && jdbcUrl.isBlank()) {
            accounts = Map.of();
            store = null;
            return;
        }
        if (accountsFile.isBlank() || !jdbcUrl.startsWith("jdbc:postgresql:")) {
            throw new IllegalArgumentException("Sync requires an accounts file and a PostgreSQL JDBC URL");
        }
        try (var input = Files.newInputStream(Path.of(accountsFile))) {
            Map<String, String> configured = mapper.readValue(input, new TypeReference<>() {});
            if (configured == null || configured.isEmpty() || configured.entrySet().stream().anyMatch(entry ->
                    !HASH.matcher(entry.getKey()).matches() || !validId(entry.getValue()))) {
                throw new IllegalArgumentException("Sync accounts file must map token SHA-256 hashes to account IDs");
            }
            accounts = Map.copyOf(configured);
        }
        var config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(6);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(5000);
        config.setInitializationFailTimeout(-1);
        store = new MissionSyncStore(new HikariDataSource(config), mapper);
    }

    @GetMapping
    public ResponseEntity<MissionSyncStore.Page> list(@RequestHeader(value = HttpHeaders.AUTHORIZATION,
            required = false) String authorization, @RequestParam(defaultValue = "") String after) {
        var account = authenticate(authorization);
        if (!after.isEmpty() && !validId(after)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid_cursor");
        }
        try {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(store.list(account, after));
        } catch (DataAccessException e) {
            throw unavailable(e);
        }
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MissionSyncStore.Snapshot> write(@RequestHeader(value = HttpHeaders.AUTHORIZATION,
            required = false) String authorization, @PathVariable String id, InputStream input) {
        var account = authenticate(authorization);
        if (!validId(id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid_mission_id");
        }
        Write write;
        try {
            byte[] bytes = input.readNBytes(MAX_REQUEST_BYTES + 1);
            if (bytes.length > MAX_REQUEST_BYTES) {
                throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "mission_too_large");
            }
            write = writes.readValue(bytes);
        } catch (IOException | JacksonException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid_mission_json");
        }
        if (write == null || write.baseRevision() == null || write.baseRevision() < 0
                || (write.task() == null ? write.baseRevision() == 0 : !write.task().valid())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid_mission_snapshot");
        }
        try {
            var snapshot = store.write(account, id, write.baseRevision(), write.task());
            if (snapshot == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "mission_version_conflict");
            }
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(snapshot);
        } catch (DataAccessException e) {
            throw unavailable(e);
        }
    }

    private String authenticate(String authorization) {
        if (store == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mission_sync_disabled");
        }
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            var token = authorization.substring(7);
            if (TOKEN.matcher(token).matches()) {
                var account = accounts.get(tokenHash(token));
                if (account != null) return account;
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "invalid_sync_credentials") {
            @Override
            public HttpHeaders getHeaders() {
                var headers = new HttpHeaders();
                headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                headers.setCacheControl(CacheControl.noStore());
                return headers;
            }
        };
    }

    private static boolean validId(String value) {
        return value != null && ID.matcher(value).matches();
    }

    private static String tokenHash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ResponseStatusException unavailable(DataAccessException cause) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mission_sync_storage_unavailable", cause);
    }

    @Override
    public void destroy() {
        if (store != null) store.close();
    }

    private record Write(Long baseRevision, MissionSyncTask task) {}
}
