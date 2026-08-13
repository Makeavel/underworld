package com.api.underworld.service;

import com.api.underworld.enums.TerrainType;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.util.NoiseGenerator;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TerrainGenerationService {

    private final TileRepository tileRepository;

    private static final double NOISE_SCALE = 0.08;
    private static final int OCTAVES = 4;
    private static final double PERSISTENCE = 0.5;

    // Limiares de elevação para definir o bioma
    private static final double WATER_THRESHOLD = 0.30;
    private static final double PLAIN_THRESHOLD = 0.55;
    private static final double FOREST_THRESHOLD = 0.75;
    private static final double MOUNTAIN_THRESHOLD = 0.88;
    // Acima de MOUNTAIN_THRESHOLD → MOUNTAIN
    // Entre WATER_THRESHOLD e um limiar bem baixo → LAKE (bolsões isolados)

    private static final double DESERT_NOISE_SCALE = 0.05;
    private static final double DESERT_THRESHOLD = 0.65;

    /**
     * Gera todo o terreno base do mundo usando ruído de valor com oitavas.
     * Este método deve ser chamado ANTES de qualquer assentamento ou rio.
     */
    public List<Tile> generateTerrain(World world, long seed) {
        NoiseGenerator elevationNoise = new NoiseGenerator(seed);
        NoiseGenerator desertNoise = new NoiseGenerator(seed + 1000);

        List<Tile> tiles = new ArrayList<>();

        for (int x = 0; x < world.getWidth(); x++) {
            for (int y = 0; y < world.getHeight(); y++) {

                double elevation = elevationNoise.octaveNoise(
                        x * NOISE_SCALE,
                        y * NOISE_SCALE,
                        OCTAVES,
                        PERSISTENCE
                );

                double desertFactor = desertNoise.noise(
                        x * DESERT_NOISE_SCALE,
                        y * DESERT_NOISE_SCALE
                );

                TerrainType terrainType = resolveTerrainType(elevation, desertFactor);

                Tile tile = new Tile();
                tile.setX(x);
                tile.setY(y);
                tile.setElevation(elevation);
                tile.setTerrainType(terrainType);
                tile.setWorld(world);

                tiles.add(tile);
            }
        }

        return tileRepository.saveAll(tiles);
    }

    private TerrainType resolveTerrainType(double elevation, double desertFactor) {
        if (elevation < WATER_THRESHOLD) {
            return TerrainType.LAKE;
        }

        if (elevation < PLAIN_THRESHOLD) {
            // Zonas baixas e quentes (desertFactor alto) viram deserto
            if (desertFactor > DESERT_THRESHOLD) {
                return TerrainType.DESERT;
            }
            return TerrainType.PLAIN;
        }

        if (elevation < FOREST_THRESHOLD) {
            return TerrainType.FOREST;
        }

        if (elevation < MOUNTAIN_THRESHOLD) {
            return TerrainType.FOREST;
        }

        return TerrainType.MOUNTAIN;
    }
}