package com.api.underworld.dto;

import java.util.UUID;

public record BirthEvent(
        UUID childId,
        String childName,
        String sex,
        UUID fatherId,
        String fatherName,
        UUID motherId,
        String motherName,
        UUID familyId
) {
}