package com.api.underworld.util;

import java.util.Random;

/**
 * Gerador de ruído de valor 2D com interpolação suave (smoothstep).
 * Usado para criar elevação de terreno de forma procedural e coerente,
 * evitando padrões puramente aleatórios (tile a tile).
 */
public class NoiseGenerator {

    private final int[] permutation;
    private static final int PERMUTATION_SIZE = 256;

    public NoiseGenerator(long seed) {
        Random random = new Random(seed);
        permutation = new int[PERMUTATION_SIZE * 2];

        int[] base = new int[PERMUTATION_SIZE];
        for (int i = 0; i < PERMUTATION_SIZE; i++) {
            base[i] = i;
        }

        // Embaralha o array (Fisher-Yates) usando a seed fornecida
        for (int i = PERMUTATION_SIZE - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int temp = base[i];
            base[i] = base[j];
            base[j] = temp;
        }

        for (int i = 0; i < PERMUTATION_SIZE; i++) {
            permutation[i] = base[i];
            permutation[i + PERMUTATION_SIZE] = base[i];
        }
    }

    /**
     * Retorna um valor de ruído suavizado entre 0.0 e 1.0
     * para as coordenadas informadas (podem ser fracionárias).
     */
    public double noise(double x, double y) {
        int xi = (int) Math.floor(x) & 255;
        int yi = (int) Math.floor(y) & 255;

        double xf = x - Math.floor(x);
        double yf = y - Math.floor(y);

        double u = smoothstep(xf);
        double v = smoothstep(yf);

        int aa = permutation[permutation[xi] + yi];
        int ab = permutation[permutation[xi] + yi + 1];
        int ba = permutation[permutation[xi + 1] + yi];
        int bb = permutation[permutation[xi + 1] + yi + 1];

        double x1 = lerp(gradient(aa, xf, yf), gradient(ba, xf - 1, yf), u);
        double x2 = lerp(gradient(ab, xf, yf - 1), gradient(bb, xf - 1, yf - 1), u);

        double result = lerp(x1, x2, v);

        // Normaliza de [-1, 1] para [0, 1]
        return (result + 1.0) / 2.0;
    }

    /**
     * Combina múltiplas camadas de ruído (oitavas) para gerar
     * terrenos mais naturais, com detalhes em diferentes escalas.
     */
    public double octaveNoise(double x, double y, int octaves, double persistence) {
        double total = 0;
        double frequency = 1;
        double amplitude = 1;
        double maxValue = 0;

        for (int i = 0; i < octaves; i++) {
            total += noise(x * frequency, y * frequency) * amplitude;
            maxValue += amplitude;
            amplitude *= persistence;
            frequency *= 2;
        }

        return total / maxValue;
    }

    private double smoothstep(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    private double gradient(int hash, double x, double y) {
        int h = hash & 3;
        double u = h < 2 ? x : y;
        double v = h < 2 ? y : x;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}