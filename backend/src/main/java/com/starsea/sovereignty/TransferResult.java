package com.starsea.sovereignty;

public record TransferResult(
        String structureId,
        String systemId,
        String newOwnerFleetId,
        long mintedIsk,
        long mintedItems,
        String commandId
) {
}
