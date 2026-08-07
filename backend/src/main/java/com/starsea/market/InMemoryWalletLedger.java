package com.starsea.market;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 简易信用钱包；余额永不为负。 */
public final class InMemoryWalletLedger {
    private final Map<String, Long> balances = new ConcurrentHashMap<>();

    public long balance(String ownerId) {
        return balances.getOrDefault(ownerId, 0L);
    }

    public synchronized void deposit(String ownerId, long amount) {
        requirePositive(amount);
        balances.merge(ownerId, amount, Long::sum);
    }

    public synchronized void withdraw(String ownerId, long amount) {
        requirePositive(amount);
        long current = balance(ownerId);
        if (current < amount) {
            throw new MarketRejectedException("INSUFFICIENT_FUNDS", "Wallet balance too low for " + ownerId);
        }
        balances.put(ownerId, current - amount);
    }

    public synchronized void transfer(String fromOwnerId, String toOwnerId, long amount) {
        withdraw(fromOwnerId, amount);
        deposit(toOwnerId, amount);
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new MarketRejectedException("INVALID_AMOUNT", "Amount must be positive");
        }
    }
}
