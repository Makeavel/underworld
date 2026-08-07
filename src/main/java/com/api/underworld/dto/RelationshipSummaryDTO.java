package com.api.underworld.dto;

import java.util.UUID;

public record RelationshipSummaryDTO(
        UUID otherNpcId,
        String otherNpcName,
        double affinityScore,
        String relationshipType
) {
}