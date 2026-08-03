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
}
