package com.starsea.market;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.inventory.InventoryRejectedException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 站内订单簿：价格优先、同价时间优先；跨站不撮合。
 */
public class MarketMatchingService {
    private final InMemoryInventoryLedger inventory;
    private final InMemoryWalletLedger wallet;
    private final Map<String, MarketOrder> orders = new ConcurrentHashMap<>();
    private final Map<String, MarketOrder> byCommand = new ConcurrentHashMap<>();
    private final AtomicLong clock = new AtomicLong(1);

    public MarketMatchingService(InMemoryInventoryLedger inventory, InMemoryWalletLedger wallet) {
        this.inventory = inventory;
        this.wallet = wallet;
    }

    public MarketOrder placeSell(
            String ownerId,
            String stationId,
            String itemId,
            long quantity,
            long price,
            String commandId
    ) {
        MarketOrder cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        requirePositive(quantity, price);
        try {
            inventory.withdraw(ownerId, "HANGAR", itemId, quantity);
        } catch (InventoryRejectedException ex) {
            throw new MarketRejectedException("INSUFFICIENT_ASSETS", ex.getMessage());
        }
        MarketOrder order = new MarketOrder(
                "ord-" + UUID.randomUUID(),
                ownerId,
                stationId,
                itemId,
                OrderSide.SELL,
                quantity,
                quantity,
                price,
                clock.getAndIncrement(),
                commandId
        );
        orders.put(order.orderId(), order);
        byCommand.put(commandId, order);
        return order;
    }

    public List<TradeFill> placeBuy(
            String ownerId,
            String stationId,
            String itemId,
            long quantity,
            long maxPrice,
            String commandId
    ) {
        MarketOrder cached = byCommand.get(commandId);
        if (cached != null) {
            return List.of();
        }
        requirePositive(quantity, maxPrice);
        long worstCost = quantity * maxPrice;
        if (wallet.balance(ownerId) < worstCost) {
            throw new MarketRejectedException("INSUFFICIENT_FUNDS", "Buyer cannot cover max spend");
        }

        List<MarketOrder> sells = openSells(stationId, itemId).stream()
                .filter(order -> order.price() <= maxPrice)
                .sorted(Comparator
                        .comparingLong(MarketOrder::price)
                        .thenComparingLong(MarketOrder::placedAtEpochMillis))
                .toList();

        List<TradeFill> fills = new ArrayList<>();
        long remaining = quantity;
        for (MarketOrder sell : sells) {
            if (remaining <= 0) {
                break;
            }
            long take = Math.min(remaining, sell.remaining());
            long cost = take * sell.price();
            wallet.withdraw(ownerId, cost);
            wallet.deposit(sell.ownerId(), cost);
            inventory.deposit(ownerId, "HANGAR", itemId, take, sell.orderId());
            long left = sell.remaining() - take;
            if (left == 0) {
                orders.remove(sell.orderId());
            } else {
                orders.put(sell.orderId(), sell.withRemaining(left));
            }
            fills.add(new TradeFill(
                    "buy-" + commandId,
                    sell.orderId(),
                    ownerId,
                    sell.ownerId(),
                    stationId,
                    itemId,
                    take,
                    sell.price()
            ));
            remaining -= take;
        }

        // 未成交部分不挂单（立即单语义）；仅记录 command 防重放
        byCommand.put(commandId, new MarketOrder(
                "buy-" + commandId,
                ownerId,
                stationId,
                itemId,
                OrderSide.BUY,
                quantity,
                remaining,
                maxPrice,
                clock.getAndIncrement(),
                commandId
        ));
        return List.copyOf(fills);
    }

    public long openSellQuantity(String stationId, String itemId) {
        return openSells(stationId, itemId).stream().mapToLong(MarketOrder::remaining).sum();
    }

    public int orderCountForCommand(String commandId) {
        return byCommand.containsKey(commandId) ? 1 : 0;
    }

    public List<MarketOrder> openSells(String stationId, String itemId) {
        return orders.values().stream()
                .filter(order -> order.side() == OrderSide.SELL)
                .filter(order -> order.stationId().equals(stationId))
                .filter(order -> order.itemId().equals(itemId))
                .filter(order -> order.remaining() > 0)
                .toList();
    }

    private static void requirePositive(long quantity, long price) {
        if (quantity <= 0 || price <= 0) {
            throw new MarketRejectedException("INVALID_ORDER", "Quantity and price must be positive");
        }
    }
}
