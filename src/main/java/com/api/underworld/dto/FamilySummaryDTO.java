package com.api.underworld.dto;

import java.util.List;
import java.util.UUID;

public record FamilySummaryDTO(
        UUID familyId,
        String surname,
        String fatherName,
        String motherName,
        List<String> childrenNames,
        Integer homeTileX,
        Integer homeTileY
) {
}