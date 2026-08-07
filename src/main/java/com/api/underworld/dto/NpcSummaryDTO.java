package com.api.underworld.dto;

import java.util.UUID;

public record NpcSummaryDTO(
        UUID id,
        String name,
        String sex,
        int age,
        String status
) {
}