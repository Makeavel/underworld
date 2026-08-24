package com.api.underworld.service;

import com.api.underworld.enums.SettlementType;
import com.api.underworld.repository.WorldRepository;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class WorldGenerationService {

    private final WorldRepository worldRepository;
    private final TerrainGenerationService terrainGenerationService;
    private final RiverGenerationService riverGenerationService;
    private final SettlementService settlementService;
    private final RoadGenerationService roadGenerationService;

    /**
     * Orquestra a geração completa e procedural do mundo, na ordem correta:
     *
     * 1. Terreno base (ruído de elevação → biomas)
     * 2. Rios (rastro contínuo a partir de nascentes em montanhas)
     * 3. Assentamentos (vilas e reinos em terrenos habitáveis)
     * 4. Estradas (conectando assentamentos via A*)
     */
    public World generateWorld(
            String name,
            int width,
            int height,
            long seed,
            int riverCount,
            int villageCount,
            int capitalCount
    ) {
        World world = new World();
        world.setName(name);
        world.setWidth(width);
        world.setHeight(height);
        world.setCurrentTick(0);
        world.setStabilityLevel(100);

        world = worldRepository.save(world);

        // Fase 1: terreno
        terrainGenerationService.generateTerrain(world, seed);

        // Fase 2: rios (dependem do terreno já ter elevação e montanhas definidas)
        riverGenerationService.generateRivers(world, riverCount, seed);

        // Fase 3: assentamentos (dependem do terreno final, incluindo rios)
        generateSettlements(world, villageCount, capitalCount, seed);

        // Fase 4: estradas (dependem de já existir mais de um assentamento)
        roadGenerationService.generateRoads(world);

        return world;
    }

    private void generateSettlements(
            World world,
            int villageCount,
            int capitalCount,
            long seed
    ) {
        Random random = new Random(seed + 9000);

        for (int i = 0; i < capitalCount; i++) {
            tryPlaceSettlement(world, SettlementType.CAPITAL, "Reino " + (i + 1), random);
        }

        for (int i = 0; i < villageCount; i++) {
            tryPlaceSettlement(world, SettlementType.VILLAGE, "Vila " + (i + 1), random);
        }
    }

    private void tryPlaceSettlement(
            World world,
            SettlementType type,
            String name,
            Random random
    ) {
        int width = type.getMinimumWidth();
        int height = type.getMinimumHeight();

        int maxAttempts = 100;

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            int startX = random.nextInt(Math.max(1, world.getWidth() - width));
            int startY = random.nextInt(Math.max(1, world.getHeight() - height));

            try {
                settlementService.createSettlement(
                        world, name, type, startX, startY, width, height
                );
                return; // Sucesso
            } catch (IllegalArgumentException ignored) {
                // Posição inválida (sobreposição, terreno inadequado, etc.)
                // Tenta outra posição aleatória.
            }
        }

        // Não conseguiu posicionar após várias tentativas — não é fatal,
        // apenas esse assentamento específico não foi criado.
    }
}