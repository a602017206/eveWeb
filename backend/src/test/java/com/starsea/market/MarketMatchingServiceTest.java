package com.starsea.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.starsea.inventory.InMemoryInventoryLedger;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MarketMatchingServiceTest {

    private InMemoryInventoryLedger inventory;
    private InMemoryWalletLedger wallet;
    private MarketMatchingService market;

    @BeforeEach
    void setUp() {
        inventory = new InMemoryInventoryLedger();
        wallet = new InMemoryWalletLedger();
        market = new MarketMatchingService(inventory, wallet);
    }

    @Test
    void matchesPriceThenTimePriorityWithinSameStation() {
        wallet.deposit("buyer", 10_000);
        inventory.deposit("seller-cheap", "HANGAR", "mat-alloy-t1", 5, null);
        inventory.deposit("seller-late", "HANGAR", "mat-alloy-t1", 5, null);
        inventory.deposit("seller-early-high", "HANGAR", "mat-alloy-t1", 5, null);

        market.placeSell("seller-early-high", "station-core-01", "mat-alloy-t1", 5, 120, UUID.randomUUID().toString());
        market.placeSell("seller-cheap", "station-core-01", "mat-alloy-t1", 5, 100, UUID.randomUUID().toString());
        market.placeSell("seller-late", "station-core-01", "mat-alloy-t1", 5, 100, UUID.randomUUID().toString());

        List<TradeFill> fills = market.placeBuy(
                "buyer",
                "station-core-01",
                "mat-alloy-t1",
                8,
                150,
                UUID.randomUUID().toString()
        );

        assertEquals(2, fills.size());
        assertEquals("seller-cheap", fills.get(0).sellerId());
        assertEquals(100, fills.get(0).price());
        assertEquals(5, fills.get(0).quantity());
        assertEquals("seller-late", fills.get(1).sellerId());
        assertEquals(3, fills.get(1).quantity());
        assertEquals(8, inventory.quantity("buyer", "HANGAR", "mat-alloy-t1"));
    }

    @Test
    void rejectsBuyWhenWalletInsufficient() {
        inventory.deposit("seller", "HANGAR", "mat-alloy-t1", 10, null);
        market.placeSell("seller", "station-core-01", "mat-alloy-t1", 10, 50, UUID.randomUUID().toString());
        wallet.deposit("buyer", 100);

        MarketRejectedException ex = assertThrows(
                MarketRejectedException.class,
                () -> market.placeBuy("buyer", "station-core-01", "mat-alloy-t1", 5, 50, UUID.randomUUID().toString())
        );
        assertEquals("INSUFFICIENT_FUNDS", ex.code());
        assertEquals(0, inventory.quantity("seller", "HANGAR", "mat-alloy-t1"));
        assertEquals(10, market.openSellQuantity("station-core-01", "mat-alloy-t1"));
        assertEquals(100, wallet.balance("buyer"));
    }

    @Test
    void isolatesOrderBooksByStationRegion() {
        wallet.deposit("buyer", 5_000);
        inventory.deposit("seller", "HANGAR", "mat-alloy-t1", 4, null);
        market.placeSell("seller", "station-core-01", "mat-alloy-t1", 4, 80, UUID.randomUUID().toString());

        List<TradeFill> fills = market.placeBuy(
                "buyer",
                "station-border-01",
                "mat-alloy-t1",
                4,
                100,
                UUID.randomUUID().toString()
        );

        assertTrue(fills.isEmpty());
        assertEquals(0, inventory.quantity("buyer", "HANGAR", "mat-alloy-t1"));
        assertEquals(4, market.openSellQuantity("station-core-01", "mat-alloy-t1"));
    }

    @Test
    void sameCommandIdDoesNotDoublePlaceSell() {
        inventory.deposit("seller", "HANGAR", "mat-alloy-t1", 10, null);
        String commandId = UUID.randomUUID().toString();

        market.placeSell("seller", "station-core-01", "mat-alloy-t1", 4, 90, commandId);
        market.placeSell("seller", "station-core-01", "mat-alloy-t1", 4, 90, commandId);

        assertEquals(6, inventory.quantity("seller", "HANGAR", "mat-alloy-t1"));
        assertEquals(4, market.openSellQuantity("station-core-01", "mat-alloy-t1"));
        assertEquals(1, market.orderCountForCommand(commandId));
    }
}
