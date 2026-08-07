package com.starsea.industry;

import java.util.List;

public final class IndustrySeed {
    private IndustrySeed() {
    }

    public static BlueprintCatalog catalog() {
        return new BlueprintCatalog(List.of(
                new BlueprintDefinition(
                        "bp-mod-beam-t1",
                        "mod-beam-t1",
                        1,
                        List.of(
                                new BillOfMaterial("mat-electronics-t1", 20),
                                new BillOfMaterial("mat-alloy-t1", 10)
                        ),
                        10,
                        20,
                        FacilityType.ASSEMBLY,
                        60
                ),
                new BlueprintDefinition(
                        "bp-hull-frigate-yaohuan-01",
                        "hull-frigate-yaohuan-01",
                        1,
                        List.of(
                                new BillOfMaterial("mat-alloy-t1", 80),
                                new BillOfMaterial("mat-electronics-t1", 40),
                                new BillOfMaterial("comp-structure-t1", 4)
                        ),
                        10,
                        20,
                        FacilityType.SHIPYARD,
                        300
                ),
                new BlueprintDefinition(
                        "bp-comp-structure-t1",
                        "comp-structure-t1",
                        1,
                        List.of(
                                new BillOfMaterial("mat-alloy-t1", 15),
                                new BillOfMaterial("mat-electronics-t1", 5)
                        ),
                        10,
                        20,
                        FacilityType.COMPONENT,
                        45
                ),
                new BlueprintDefinition(
                        "bp-ammo-charge-t1",
                        "ammo-charge-t1",
                        100,
                        List.of(
                                new BillOfMaterial("mat-alloy-t1", 2),
                                new BillOfMaterial("mat-electronics-t1", 1)
                        ),
                        10,
                        20,
                        FacilityType.ASSEMBLY,
                        20
                )
        ));
    }

    public static List<ResourceNode> belts() {
        return List.of(
                new ResourceNode("belt-core-01", "ore-iron-crystal", 500, 500, false),
                new ResourceNode("belt-sparse-01", "ore-iron-crystal", 40, 40, false),
                new ResourceNode("belt-silicon-01", "ore-silicon-copper", 300, 300, false),
                new ResourceNode("gas-core-01", "gas-ion", 200, 200, true)
        );
    }

    public static List<BillOfMaterial> refineOutputs(String oreItemId, long oreQuantity) {
        return switch (oreItemId) {
            case "ore-iron-crystal" -> List.of(new BillOfMaterial("mat-alloy-t1", Math.max(1, oreQuantity / 2)));
            case "ore-silicon-copper" -> List.of(new BillOfMaterial("mat-electronics-t1", Math.max(1, oreQuantity / 2)));
            case "gas-ion" -> List.of(new BillOfMaterial("fuel-industrial", Math.max(1, oreQuantity / 4)));
            default -> throw new IndustryRejectedException("UNKNOWN_ORE", "No refine recipe for " + oreItemId);
        };
    }

    public static long refineFuelCost(long oreQuantity) {
        return Math.max(1, oreQuantity / 20);
    }
}
