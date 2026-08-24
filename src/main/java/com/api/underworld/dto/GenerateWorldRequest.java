package com.api.underworld.dto;

public record GenerateWorldRequest(
        String name,
        int width,
        int height,
        long seed,
        int riverCount,
        int villageCount,
        int capitalCount
) {
}