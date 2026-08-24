package com.api.underworld.dto;

import java.util.List;
import java.util.UUID;

public record WorldTickDetailedReport(
        UUID worldId,
        long previousTick,
        long currentTick,
        List<InteractionEvent> interactions,
        List<MovementEvent> movements,
        List<MarriageEvent> marriages,
        List<ConceptionEvent> conceptions,
        List<BirthEvent> births,
        List<AgingEvent> agedNpcs
) {
}