package com.starsea.navigation;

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
class NavigationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void plansRouteAndRejectsOversizedTransit() throws Exception {
        mockMvc.perform(get("/api/v1/navigation/routes")
                        .param("from", "sys-core-01")
                        .param("to", "sys-border-01")
                        .param("profile", "FASTEST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hops").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/v1/navigation/pilots/pilot-api/location")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"systemId":"sys-core-01"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/navigation/transit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pilotId":"pilot-api",
                                  "linkId":"link-gate-1001",
                                  "shipClass":"CAPITAL",
                                  "mass":1000000,
                                  "fuelUnits":50
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SHIP_CLASS"));
    }

    @Test
    void reportsHighSecCrimeResponseWindow() throws Exception {
        mockMvc.perform(post("/api/v1/navigation/crime")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "systemId":"sys-core-01",
                                  "action":"ATTACK",
                                  "actorPilotId":"pilot-raider"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseForce").value("POLICE"))
                .andExpect(jsonPath("$.responseSeconds").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.greaterThanOrEqualTo(4),
                        org.hamcrest.Matchers.lessThanOrEqualTo(10)
                )));
    }
}
