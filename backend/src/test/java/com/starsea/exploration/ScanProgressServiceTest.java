package com.starsea.exploration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScanProgressServiceTest {

    private ScanProgressService service;

    @BeforeEach
    void setUp() {
        service = new ScanProgressService();
        service.seedSignature(new Signature(
                "sig-data-01",
                "sys-border-01",
                SignatureType.DATA,
                40,
                0.6
        ));
        service.seedSignature(new Signature(
                "sig-relic-01",
                "sys-border-01",
                SignatureType.RELIC,
                55,
                0.7
        ));
    }

    @Test
    void progressiveScanRevealsTypeThenCoordsOnlyToScanner() {
        ScanResult first = service.scan(
                "pilot-scout",
                "sig-data-01",
                30,
                "hull-explorer-yaohuan-01",
                UUID.randomUUID().toString()
        );
        assertEquals(25, first.progressPercent());
        assertEquals(SignatureType.DATA, first.revealedType());
        assertNull(first.warpCoordinates());

        ScanResult full = service.scan(
                "pilot-scout",
                "sig-data-01",
                120,
                "hull-explorer-yaohuan-01",
                UUID.randomUUID().toString()
        );
        assertEquals(100, full.progressPercent());
        assertTrue(full.warpCoordinates() != null && !full.warpCoordinates().isBlank());

        ExplorationRejectedException ex = assertThrows(
                ExplorationRejectedException.class,
                () -> service.warpCoordinatesFor("pilot-other", "sig-data-01")
        );
        assertEquals("NOT_SCANNED", ex.code());

        assertEquals(full.warpCoordinates(), service.warpCoordinatesFor("pilot-scout", "sig-data-01"));
    }

    @Test
    void explorerHullBonusIncreasesScanProgress() {
        ScanResult frigate = service.scan(
                "pilot-a",
                "sig-relic-01",
                40,
                "hull-frigate-yaohuan-01",
                UUID.randomUUID().toString()
        );
        service = new ScanProgressService();
        service.seedSignature(new Signature("sig-relic-01", "sys-border-01", SignatureType.RELIC, 55, 0.7));
        ScanResult explorer = service.scan(
                "pilot-b",
                "sig-relic-01",
                40,
                "hull-explorer-yaohuan-01",
                UUID.randomUUID().toString()
        );
        assertTrue(explorer.progressPercent() > frigate.progressPercent());
    }

    @Test
    void sameCommandIdDoesNotDoubleScanProgress() {
        String commandId = UUID.randomUUID().toString();
        ScanResult first = service.scan("pilot-1", "sig-data-01", 40, "hull-explorer-yaohuan-01", commandId);
        ScanResult second = service.scan("pilot-1", "sig-data-01", 40, "hull-explorer-yaohuan-01", commandId);
        assertEquals(first.progressPercent(), second.progressPercent());
        assertEquals(1, service.scanCountForCommand(commandId));
    }
}
