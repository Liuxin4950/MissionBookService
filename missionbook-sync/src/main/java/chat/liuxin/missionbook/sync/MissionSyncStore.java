package chat.liuxin.missionbook.sync;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

/** 任务快照和删除墓碑共用同一行，每次写入都以账号 + 任务 + 版本约束。 */
class MissionSyncStore implements AutoCloseable {
    private static final int PAGE_SIZE = 12;
    private final HikariDataSource dataSource;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    MissionSyncStore(HikariDataSource dataSource, ObjectMapper mapper) {
        this.dataSource = dataSource;
        this.mapper = mapper;
        jdbc = new JdbcTemplate(dataSource);
        jdbc.setQueryTimeout(10);
    }

    Page list(String account, String after) {
        var rows = jdbc.query("""
                SELECT mission_id, revision, payload FROM mission_sync_v1
                WHERE account_id = ? AND mission_id > ? ORDER BY mission_id LIMIT ?
                """, rowMapper(), account, after, PAGE_SIZE + 1);
        if (rows.size() <= PAGE_SIZE) {
            return new Page(account, rows, null);
        }
        return new Page(account, rows.subList(0, PAGE_SIZE), rows.get(PAGE_SIZE - 1).id());
    }

    Snapshot write(String account, String id, long baseRevision, MissionSyncTask task) {
        var payload = task == null ? null : mapper.writeValueAsString(task);
        List<Snapshot> written;
        if (baseRevision == 0) {
            written = jdbc.query("""
                    INSERT INTO mission_sync_v1(account_id, mission_id, revision, payload)
                    VALUES (?, ?, 1, CAST(? AS jsonb)) ON CONFLICT DO NOTHING
                    RETURNING mission_id, revision, payload
                    """, rowMapper(), account, id, payload);
        } else {
            // NULL 表示永久删除。同一内容重试不会推进版本，也不会复活墓碑。
            written = jdbc.query("""
                    UPDATE mission_sync_v1 SET revision = revision + 1, payload = CAST(? AS jsonb)
                    WHERE account_id = ? AND mission_id = ? AND revision = ? AND payload IS NOT NULL
                        AND payload IS DISTINCT FROM CAST(? AS jsonb)
                        AND (? OR (payload ->> 'cancelledAt' IS NULL AND payload ->> 'createdAt' = ?
                            AND payload ->> 'timeZone' = ?))
                    RETURNING mission_id, revision, payload
                    """, rowMapper(), payload, account, id, baseRevision, payload, task == null,
                    task == null ? null : task.createdAt().toString(), task == null ? null : task.timeZone());
        }
        if (!written.isEmpty()) {
            return written.getFirst();
        }
        // 请求已提交但响应丢失时，读回同一快照并返回原版本。
        var current = jdbc.query("""
                SELECT mission_id, revision, payload FROM mission_sync_v1
                WHERE account_id = ? AND mission_id = ? AND revision >= ?
                    AND payload IS NOT DISTINCT FROM CAST(? AS jsonb)
                """, rowMapper(), account, id, baseRevision, payload);
        return current.isEmpty() ? null : current.getFirst();
    }

    private RowMapper<Snapshot> rowMapper() {
        return (result, index) -> {
            var json = result.getString("payload");
            return new Snapshot(result.getString("mission_id"), result.getLong("revision"),
                    json == null ? null : mapper.readValue(json, MissionSyncTask.class));
        };
    }

    @Override
    public void close() {
        dataSource.close();
    }

    record Snapshot(String id, long revision, MissionSyncTask task) {}

    record Page(String account, List<Snapshot> missions, String nextAfter) {}
}
