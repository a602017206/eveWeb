package com.starsea.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CombatLogFormatterTest {

    @Test
    void formatsExplainableDamageAndBlockLines() {
        CombatLogFormatter formatter = new CombatLogFormatter();
        List<String> lines = formatter.format(List.of(
                new CombatLogEvent("ATTACK", "beam", "THERMAL", 64, "SHIELD", "resisted"),
                new CombatLogEvent("MODULE_BLOCK", "beam", "NO_CAPACITOR", 0, "NONE", "capacitor too low"),
                new CombatLogEvent("EWAR", "web", "EVACUATE_RESET", 0, "NONE", "tackle cleared evacuate")
        ));

        assertTrue(lines.get(0).contains("beam"));
        assertTrue(lines.get(0).contains("SHIELD"));
        assertTrue(lines.get(1).contains("NO_CAPACITOR"));
        assertTrue(lines.get(2).contains("EVACUATE_RESET"));
    }
}
