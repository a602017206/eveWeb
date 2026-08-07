package com.starsea.combat;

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
class CombatApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void demoRoundProducesExplainableLogAndLayers() throws Exception {
        mockMvc.perform(post("/api/v1/combat/demo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"commandId":"cmd-combat-demo-1","seed":42}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commandId").value("cmd-combat-demo-1"))
                .andExpect(jsonPath("$.log").isArray())
                .andExpect(jsonPath("$.defender.shieldHp").value(org.hamcrest.Matchers.lessThan(40)));
    }

    @Test
    void resolveRejectsMissingCombatant() throws Exception {
        mockMvc.perform(post("/api/v1/combat/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"commandId":"cmd-bad","seed":1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMBAT_REJECTED"));
    }
}
