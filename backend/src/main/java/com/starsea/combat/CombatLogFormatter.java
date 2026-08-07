package com.starsea.combat;

import java.util.ArrayList;
import java.util.List;

/** 将结构化战斗事件压成可读战报行。 */
public class CombatLogFormatter {
    public List<String> format(List<CombatLogEvent> events) {
        List<String> lines = new ArrayList<>(events.size());
        for (CombatLogEvent event : events) {
            String module = event.moduleId() == null ? "-" : event.moduleId();
            lines.add(String.format(
                    "[%s] %s %s amount=%d layer=%s (%s)",
                    event.phase(),
                    module,
                    event.code(),
                    event.amount(),
                    event.layer(),
                    event.detail()
            ));
        }
        return lines;
    }
}
