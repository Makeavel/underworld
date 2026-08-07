package com.api.underworld.dto;

import java.util.List;

public record MapTileDTO(
        int x,
        int y,
        String terrainType,
        List<NpcSummaryDTO> npcsHere
) {
}