package com.starsea.shared.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.UseMainMethod;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 验证写命令的回执、版本与 Outbox 会提交到 MySQL，而不是仅驻留在应用内存。
 *
 * <p>每次测试使用独立玩家 ID，并在结束时删除该玩家的临时数据，不污染本地开发账本。</p>
 */
@SpringBootTest(
        useMainMethod = UseMainMethod.NEVER,
        properties = {"spring.autoconfigure.exclude=", "starsea.command.redis-lock.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("db")
@DirtiesContext
class MySqlCommandStoreIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String playerId = "integration-" + UUID.randomUUID();

    @AfterEach
    void removeTestLedgerEntries() {
        jdbcTemplate.update("DELETE FROM outbox_event WHERE aggregate_id = ?", playerId);
        jdbcTemplate.update("DELETE FROM config_version_reference WHERE aggregate_type = ? AND aggregate_id = ?",
                "player-command", playerId);
        jdbcTemplate.update("DELETE FROM command_receipt WHERE player_id = ?", playerId);
        jdbcTemplate.update("DELETE FROM command_aggregate_version WHERE player_id = ?", playerId);
    }

    @Test
    void persistsReceiptVersionAndOutboxForAcceptedCommand() throws Exception {
        var commandId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/commands/navigate")
                        .contentType("application/json")
                        .content("""
                                {"playerId":"%s","commandId":"%s","expectedVersion":0,
                                "ruleVersion":"rules-1","payload":{"destination":"sys-aurora"}}
                                """.formatted(playerId, commandId)))
                .andExpect(status().isOk());

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM command_receipt WHERE player_id = ? AND command_id = ?",
                Integer.class, playerId, commandId.toString()));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM command_aggregate_version WHERE player_id = ? AND version = 1",
                Integer.class, playerId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_event WHERE aggregate_id = ? AND command_id = ?",
                Integer.class, playerId, commandId.toString()));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM config_version_reference WHERE aggregate_type = ? AND aggregate_id = ? "
                        + "AND actor_id = ? AND command_id = ? AND rule_version = ?",
                Integer.class, "player-command", playerId, playerId, commandId.toString(), "rules-1"));
    }
}
