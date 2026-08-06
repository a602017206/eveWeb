package com.starsea.universe;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UniverseApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsFortyFourSystems() throws Exception {
        mockMvc.perform(get("/api/v1/universe/systems"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.systems.length()").value(44))
                .andExpect(jsonPath("$.links.length()").value(org.hamcrest.Matchers.greaterThan(40)))
                .andExpect(jsonPath("$.links[?(@.linkId == 'link-rift-core-low-01')]").isEmpty());
    }

    @Test
    void returnsSectorNeighborhoodWithoutHiddenLinks() throws Exception {
        mockMvc.perform(get("/api/v1/universe/sectors").param("center", "sys-core-01").param("hops", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.centerSystemId").value("sys-core-01"))
                .andExpect(jsonPath("$.systems.length()").value(org.hamcrest.Matchers.lessThan(44)))
                .andExpect(jsonPath("$.links[?(@.linkId == 'link-rift-core-low-01')]").isEmpty());
    }

    @Test
    void includesDiscoveredHiddenLinks() throws Exception {
        mockMvc.perform(get("/api/v1/universe/sectors")
                        .param("center", "sys-core-01")
                        .param("hops", "2")
                        .param("discovered", "link-rift-core-low-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.links[?(@.linkId == 'link-rift-core-low-01')]").isNotEmpty());
    }
}
