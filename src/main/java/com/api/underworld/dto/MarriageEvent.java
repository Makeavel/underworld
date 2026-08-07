package com.api.underworld.dto;

import java.util.UUID;

public record MarriageEvent(
        UUID familyId,
        UUID husbandId,
        String husbandName,
        UUID wifeId,
        String wifeName,
        Integer homeTileX,
        Integer homeTileY
) {
}