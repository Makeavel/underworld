package com.api.underworld.util;

public final class SimulationConstants {

    private SimulationConstants() {
    }

    public static final long DAYS_PER_YEAR = 365L;
    public static final long GESTATION_TICKS = 270L;
    public static final double CONCEPTION_CHANCE = 0.05;
    public static final int MIN_MARRIAGE_AGE = 18;
    public static final int MAX_MARRIAGE_AGE_GAP = 15;
    public static final double MARRIAGE_AFFINITY_THRESHOLD = 8.98;

    /**
     * Calcula o tick do próximo aniversário a partir do nascimento e da idade atual.
     */
    public static long calculateNextBirthdayTick(long birthTick, int currentAge) {
        return birthTick + ((currentAge + 1) * DAYS_PER_YEAR);
    }
}