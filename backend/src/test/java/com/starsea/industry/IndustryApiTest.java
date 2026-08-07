package com.starsea.industry;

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
class IndustryApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsBlueprintCatalogAndRunsDemoPipeline() throws Exception {
        mockMvc.perform(get("/api/v1/industry/blueprints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].blueprintTypeId").exists());

        mockMvc.perform(post("/api/v1/industry/demo/pipeline")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":"pilot-industry-api","commandId":"cmd-industry-demo-1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hangarBeam").value(1))
                .andExpect(jsonPath("$.job.status").value("CLAIMED"))
                .andExpect(jsonPath("$.outboxEvents").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void miningWithoutNodeReturnsConflict() throws Exception {
        mockMvc.perform(post("/api/v1/industry/mining/cycle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId":"pilot-x",
                                  "nodeId":"belt-missing",
                                  "containerId":"HOLD",
                                  "cycles":1,
                                  "commandId":"cmd-mine-miss"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_BELT"));
    }
}
