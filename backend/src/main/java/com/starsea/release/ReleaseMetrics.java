package com.starsea.release;

/** 内容解锁观测指标：舰损场次、制造履约率、区域贸易笔数、日活跃。 */
public record ReleaseMetrics(
        int shipLossBattles,
        double manufacturingFulfillmentRate,
        int regionalTradeFills,
        int dailyActivePilots
) {
}
