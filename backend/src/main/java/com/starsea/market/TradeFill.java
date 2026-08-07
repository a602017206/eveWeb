package com.starsea.market;

public record TradeFill(
        String buyOrderId,
        String sellOrderId,
        String buyerId,
        String sellerId,
        String stationId,
        String itemId,
        long quantity,
        long price
) {
}
