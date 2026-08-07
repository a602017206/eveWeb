package com.starsea.market;

public record MarketOrder(
        String orderId,
        String ownerId,
        String stationId,
        String itemId,
        OrderSide side,
        long quantity,
        long remaining,
        long price,
        long placedAtEpochMillis,
        String commandId
) {
    MarketOrder withRemaining(long next) {
        return new MarketOrder(
                orderId,
                ownerId,
                stationId,
                itemId,
                side,
                quantity,
                next,
                price,
                placedAtEpochMillis,
                commandId
        );
    }
}
