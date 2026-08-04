package com.starsea.shared.command;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CommandApiTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void acceptsAnAuthoritativeCommandEnvelope() throws Exception {
        mockMvc.perform(post("/api/v1/commands/navigate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"playerId":"pilot-001","commandId":"f581ad6b-b90f-4dd9-b724-0b9b8f51f41c",
                                "expectedVersion":0,"ruleVersion":"rules-1","payload":{"destination":"sys-aurora"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.resultingVersion").value(1));
    }

    @Test
    void rejectsAnUnknownRuleVersionAsAClientRequestError() throws Exception {
        mockMvc.perform(post("/api/v1/commands/navigate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"playerId":"pilot-invalid-rule","commandId":"aac1c592-23af-4d17-bb69-fc7bd5983661",
                                "expectedVersion":0,"ruleVersion":"rules-retired","payload":{"destination":"sys-aurora"}}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("urn:starsea:inactive-rule-version"));
    }
}
