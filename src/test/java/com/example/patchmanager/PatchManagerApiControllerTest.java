package com.example.patchmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    properties = {
        "spring.datasource.url=jdbc:h2:mem:patchmanager;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
    }
)
@AutoConfigureMockMvc
class PatchManagerApiControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createPatchAndList() throws Exception {
        mockMvc.perform(
                post("/api/patches")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("name", "1.2.3")))
            )
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/patches"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("1.2.3"));
    }

    @Test
    void duplicatePatchNameReturnsConflict() throws Exception {
        Map<String, String> payload = Map.of("name", "1.2.4");
        mockMvc.perform(
                post("/api/patches")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(payload))
            )
            .andExpect(status().isCreated());

        mockMvc.perform(
                post("/api/patches")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(payload))
            )
            .andExpect(status().isConflict());
    }

    @Test
    void createCommitWithPatchNameCreatesPatch() throws Exception {
        Map<String, Object> payload = Map.of(
            "commitNumber", "99",
            "author", "Jane",
            "description", "Fix critical issue",
            "patchName", "2.0.1"
        );

        mockMvc.perform(
                post("/api/commits")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(payload))
            )
            .andExpect(status().isCreated());

        JsonNode patches = objectMapper.readTree(
            mockMvc.perform(get("/api/patches"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()
        );

        assertThat(patches).isNotEmpty();
        JsonNode commits = objectMapper.readTree(
            mockMvc.perform(get("/api/commits"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()
        );
        assertThat(commits.get(0).get("patchId").isNull()).isFalse();
    }

    @Test
    void moveCommitBetweenPatches() throws Exception {
        mockMvc.perform(
                post("/api/patches")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("name", "3.0.0")))
            )
            .andExpect(status().isCreated());

        mockMvc.perform(
                post("/api/patches")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("name", "3.0.1")))
            )
            .andExpect(status().isCreated());

        mockMvc.perform(
                post("/api/commits")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "commitNumber", "100",
                        "author", "Sam",
                        "description", "Initial change",
                        "patchName", "3.0.0"
                    )))
            )
            .andExpect(status().isCreated());

        JsonNode commits = objectMapper.readTree(
            mockMvc.perform(get("/api/commits"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()
        );

        long commitId = commits.get(0).get("id").asLong();

        JsonNode patches = objectMapper.readTree(
            mockMvc.perform(get("/api/patches"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()
        );
        long targetPatchId = patches.get(0).get("id").asLong();

        mockMvc.perform(
                put("/api/commits/{id}/move", commitId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("patchId", targetPatchId)))
            )
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/commits"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].patchId").value(targetPatchId));
    }

    @Test
    void healthEndpointRespondsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"));
    }
}
