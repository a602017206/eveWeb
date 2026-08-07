package com.starsea.industry;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Task 8 内存 Outbox；完工/领取写入，供后续接 JDBC Outbox。 */
public final class InMemoryIndustryOutbox {
    private final CopyOnWriteArrayList<IndustryOutboxEvent> events = new CopyOnWriteArrayList<>();

    public void append(IndustryOutboxEvent event) {
        events.add(event);
    }

    public List<IndustryOutboxEvent> events() {
        return List.copyOf(events);
    }

    public int countByType(String eventType) {
        return (int) events.stream().filter(e -> e.eventType().equals(eventType)).count();
    }
}
