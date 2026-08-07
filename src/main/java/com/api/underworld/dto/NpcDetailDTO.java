package com.api.underworld.dto;

import java.util.List;
import java.util.UUID;

public record NpcDetailDTO(
        UUID id,
        String name,
        String sex,
        int age,
        String status,
        int positionX,
        int positionY,
        int goldAmount,
        FamilySummaryDTO family,
        List<RelationshipSummaryDTO> relationships
) {
}