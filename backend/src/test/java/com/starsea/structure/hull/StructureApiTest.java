package com.starsea.structure.hull;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class StructureApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogsAndDemoAnchorsStandardHull() throws Exception {
        mockMvc.perform(get("/api/v1/structures/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].structureClass").exists());

        mockMvc.perform(post("/api/v1/structures/demo/anchor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":"pilot-structure-api","commandId":"cmd-structure-demo-1","structureClass":"STANDARD"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONLINE"))
                .andExpect(jsonPath("$.services").isArray());
    }

    @Test
    void rejectsSovereigntyCoreInWormholeViaApi() throws Exception {
        String body = mockMvc.perform(post("/api/v1/structures/package")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":"pilot-x","structureClass":"SOVEREIGNTY_CORE","commandId":"cmd-sov-1"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String structureId = body.replaceAll("(?s).*\"structureId\"\\s*:\\s*\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/v1/structures/" + structureId + "/anchor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"systemId":"sys-rift-01","security":-0.5,"commandId":"cmd-sov-anchor"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REGION_DENIED"));
    }
}
