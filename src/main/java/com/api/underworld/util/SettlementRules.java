package com.api.underworld.util;

import com.api.underworld.enums.TerrainType;

import java.util.Set;

public final class SettlementRules {

    private SettlementRules() {
    }

    /**
     * Terrenos permitidos para casas.
     *
     * DESERT foi incluído como habitável.
     * Se desertos não puderem receber casas, remova-o desta lista.
     */
    public static final Set<TerrainType> HOUSE_TERRAINS = Set.of(
            TerrainType.PLAIN,
            TerrainType.FOREST,
            //TerrainType.DESERT,
            TerrainType.TOWN,
            TerrainType.CAPITAL
    );

    public static boolean canBuildHouseOn(TerrainType terrainType) {
        return HOUSE_TERRAINS.contains(terrainType)
                && terrainType != TerrainType.RIVER
                && terrainType != TerrainType.LAKE
                && terrainType != TerrainType.MOUNTAIN;
    }
}