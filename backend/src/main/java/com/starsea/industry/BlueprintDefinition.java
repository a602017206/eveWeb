package com.starsea.industry;

import java.util.List;

/** 蓝图类型配方：输入、产出与研究上限。 */
public record BlueprintDefinition(
        String blueprintTypeId,
        String outputItemId,
        long outputQuantity,
        List<BillOfMaterial> baseMaterials,
        int maxMaterialEfficiency,
        int maxTimeEfficiency,
        FacilityType requiredFacility,
        int baseSeconds
) {
}
