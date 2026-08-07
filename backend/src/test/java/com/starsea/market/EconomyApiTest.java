package com.starsea.market;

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
class EconomyApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void demoTradeRouteMatchesAndCompletesContract() throws Exception {
        mockMvc.perform(post("/api/v1/economy/demo/trade-route")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerId":"pilot-economy-api","commandId":"cmd-economy-demo-1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fills").value(1))
                .andExpect(jsonPath("$.contractStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.buyerHangarAlloy").value(5));
    }
}
