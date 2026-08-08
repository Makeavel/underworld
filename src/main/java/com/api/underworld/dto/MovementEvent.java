package com.api.underworld.dto;

import java.util.UUID;

public record MovementEvent(
        UUID npcId,
        String npcName,
        int oldX,
        int oldY,
        int newX,
        int newY,
        String terrainType
) {
}