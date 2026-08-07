package com.starsea.ship;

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
class AssetApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsCatalogAndFitsModule() throws Exception {
        mockMvc.perform(get("/api/v1/assets/catalog/hulls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(36));

        mockMvc.perform(get("/api/v1/assets/catalog/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12));

        mockMvc.perform(post("/api/v1/assets/inventory/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId":"pilot-api",
                                  "containerId":"HANGAR",
                                  "itemId":"hull-frigate-yaohuan-01",
                                  "quantity":1,
                                  "blueprintOrConfigId":"bp-hull-frigate-yaohuan-01"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/assets/inventory/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId":"pilot-api",
                                  "containerId":"HOLD",
                                  "itemId":"mod-beam-t1",
                                  "quantity":1,
                                  "blueprintOrConfigId":"bp-mod-beam-t1"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/assets/ships/ship-api-1/fit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId":"pilot-api",
                                  "hullId":"hull-frigate-yaohuan-01",
                                  "moduleId":"mod-beam-t1",
                                  "slotType":"HIGH",
                                  "slotIndex":0,
                                  "skills":["skill.frigate.yaohuan.1","skill.weapon.beam.1"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules.length()").value(1));
    }
}
