package chat.liuxin.missionbook;

import chat.liuxin.missionbook.release.ReleaseController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReleaseApiTests {
    @TempDir
    Path directory;

    @Test
    void checksExactTargetAndReadsNewManifestOnRefresh() throws Exception {
        var manifest = directory.resolve("releases.json");
        var mvc = MockMvcBuilders.standaloneSetup(new ReleaseController(manifest.toString(),
                JsonMapper.builder().build())).build();
        var check = get("/api/v1/releases/check").param("platform", "windows")
                .param("arch", "x64").param("channel", "stable").param("buildNumber", "20");
        Files.writeString(manifest, "[" + release("x64", "stable", 20) + ","
                + release("arm64", "stable", 100) + "," + release("x64", "beta", 99) + "]");
        mvc.perform(check).andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.updateAvailable").value(false)).andExpect(jsonPath("$.release.buildNumber").value(20));

        Files.writeString(manifest, "[" + release("x64", "stable", 20) + "," + release("x64", "stable", 21) + "]");
        mvc.perform(check).andExpect(status().isOk()).andExpect(jsonPath("$.updateAvailable").value(true))
                .andExpect(jsonPath("$.release.buildNumber").value(21));

        Files.writeString(manifest, "[]");
        mvc.perform(check).andExpect(status().isOk()).andExpect(jsonPath("$.updateAvailable").value(false))
                .andExpect(jsonPath("$.release").doesNotExist());

        Files.writeString(manifest, "broken");
        mvc.perform(check).andExpect(status().isServiceUnavailable());
    }

    private String release(String arch, String channel, int build) {
        return """
                {"platform":"windows","arch":"%s","channel":"%s","version":"0.2.4","buildNumber":%d,
                 "downloadUrl":"https://downloads.example.test/setup.exe","sha256":"%s"}
                """.formatted(arch, channel, build, "a".repeat(64));
    }
}
