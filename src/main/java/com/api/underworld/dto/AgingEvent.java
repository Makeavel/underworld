package com.api.underworld.dto;

import java.util.UUID;

public record AgingEvent(
        UUID npcId,
        String npcName,
        int newAge
) {
}