package com.api.underworld.dto;

import java.util.UUID;

public record WorldTickResult(
        UUID worldId,
        long previousTick,
        long currentTick,
        int interactions,
        int marriages,
        int pregnancies,
        int births,
        int agedNpcs
) {
}