package com.starsea.market;

import com.starsea.inventory.InMemoryInventoryLedger;
import com.starsea.contract.TransportContractService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class MarketConfiguration {
    @Bean
    InMemoryWalletLedger walletLedger() {
        return new InMemoryWalletLedger();
    }

    @Bean
    MarketMatchingService marketMatchingService(InMemoryInventoryLedger inventory, InMemoryWalletLedger wallet) {
        return new MarketMatchingService(inventory, wallet);
    }

    @Bean
    TransportContractService transportContractService(InMemoryInventoryLedger inventory, InMemoryWalletLedger wallet) {
        return new TransportContractService(inventory, wallet);
    }
}
