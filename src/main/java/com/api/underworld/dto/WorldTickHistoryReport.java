package com.api.underworld.dto;

import java.util.List;
import java.util.UUID;

public record WorldTickHistoryReport(
        UUID worldId,
        String worldName,
        long tick,
        int stabilityLevelAtQuery,
        List<InteractionEvent> interactions,
        List<MovementEvent> movements,
        List<MarriageEvent> marriages,
        List<ConceptionEvent> conceptions,
        List<BirthEvent> births,
        List<AgingEvent> agedNpcs
) {
}