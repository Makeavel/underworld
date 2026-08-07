package com.api.underworld.dto;

import java.util.UUID;

public record ConceptionEvent(
        UUID motherId,
        String motherName,
        UUID fatherId,
        String fatherName,
        long conceptionTick,
        long expectedBirthTick
) {
}