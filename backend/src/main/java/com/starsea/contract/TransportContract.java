package com.starsea.contract;

public record TransportContract(
        String contractId,
        String issuerId,
        String carrierId,
        String originStationId,
        String destinationStationId,
        String itemId,
        long quantity,
        long deposit,
        long freight,
        long volume,
        ContractStatus status,
        String createCommandId
) {
    TransportContract withCarrier(String carrierId) {
        return new TransportContract(
                contractId,
                issuerId,
                carrierId,
                originStationId,
                destinationStationId,
                itemId,
                quantity,
                deposit,
                freight,
                volume,
                ContractStatus.IN_TRANSIT,
                createCommandId
        );
    }

    TransportContract withStatus(ContractStatus status) {
        return new TransportContract(
                contractId,
                issuerId,
                carrierId,
                originStationId,
                destinationStationId,
                itemId,
                quantity,
                deposit,
                freight,
                volume,
                status,
                createCommandId
        );
    }
}
