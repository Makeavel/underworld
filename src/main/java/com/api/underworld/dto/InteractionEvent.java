package com.api.underworld.dto;

import java.util.UUID;

public record InteractionEvent(
        UUID npcAId,
        String npcAName,
        UUID npcBId,
        String npcBName,
        double delta,
        double newAffinityScore,
        String relationshipType
) {
}