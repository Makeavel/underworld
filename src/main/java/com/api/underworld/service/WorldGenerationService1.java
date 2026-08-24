package com.api.underworld.service;


import com.api.underworld.enums.RegionType;
import com.api.underworld.enums.TerrainType;
import com.api.underworld.repository.RegionRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.repository.WorldRepository;
import com.api.underworld.world.Region;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class WorldGenerationService1 {


    private final WorldRepository worldRepository;
    private final RegionRepository regionRepository;
    private final TileRepository tileRepository;

    private static final Random RANDOM = new Random();


    public World generateWorld(String worldName, int width, int height) {

        World world = new World();

        world.setName(worldName);
        world.setWidth(width);
        world.setHeight(height);
        world = worldRepository.save(world);

        // Cria as 4 regiões (impérios humanos), dividindo a matriz em quadrantes
        Region norlangarth = createRegion(world, "Norlangarth", RegionType.HUMAN_EMPIRE);
        Region sudlangarth = createRegion(world, "Sudlangarth", RegionType.HUMAN_EMPIRE);
        Region eastlangarth = createRegion(world, "Eastlangarth", RegionType.HUMAN_EMPIRE);
        Region wastelangarth = createRegion(world, "Wastelangarth", RegionType.HUMAN_EMPIRE);

        int halfW = width / 2;
        int halfH = height / 2;

        List<Tile> tiles = new ArrayList<>();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {

                Region region = resolveRegion(x, y, halfW, halfH,
                        norlangarth, sudlangarth, eastlangarth, wastelangarth);

                TerrainType terrain = rollTerrain(region.getType(), region.getName());

                Tile tile = new Tile();
                tile.setWorld(world);
                tile.setRegion(region);
                tile.setX(x);
                tile.setY(y);
                tile.setTerrainType(terrain);

                tiles.add(tile);
            }
        }

        // Salva em lote para não sobrecarregar o Postgres tile a tile
        tileRepository.saveAll(tiles);

        return world;
    }

    private Region createRegion(World world, String name, RegionType type) {
        Region region = new Region();
        region.setWorld(world);
        region.setName(name);
        region.setType(type);
        return regionRepository.save(region);
    }

    /**
     * Define a qual quadrante (região) a coordenada (x,y) pertence.
     * NW = Norlangarth | NE = Eastlangarth | SW = Wastelangarth | SE = Sudlangarth
     */
    private Region resolveRegion(int x, int y, int halfW, int halfH,
                                 Region nw, Region se, Region ne, Region sw) {
        boolean isNorth = y < halfH;
        boolean isWest = x < halfW;

        if (isNorth && isWest) return nw;   // Norlangarth
        if (isNorth && !isWest) return ne;  // Eastlangarth
        if (!isNorth && isWest) return sw;  // Wastelangarth
        return se;                          // Sudlangarth
    }

    /**
     * Sorteia o terreno com pesos diferentes dependendo da região,
     * simulando as características descritas no anime.
     */
    private TerrainType rollTerrain(RegionType type, String regionName) {
        int roll = RANDOM.nextInt(100);

        if ("Wastelangarth".equals(regionName)) {
            if (roll < 40) return TerrainType.MOUNTAIN;
            if (roll < 65) return TerrainType.DESERT;
            if (roll < 90) return TerrainType.PLAIN;
            return TerrainType.TOWN;
        }

        if ("Eastlangarth".equals(regionName)) {
            if (roll < 45) return TerrainType.FOREST;
            if (roll < 70) return TerrainType.PLAIN;
            if (roll < 90) return TerrainType.RIVER;
            return TerrainType.TOWN;
        }

        // Norlangarth e Sudlangarth: mais equilibradas (planícies e rios)
        if (roll < 50) return TerrainType.PLAIN;
        if (roll < 70) return TerrainType.FOREST;
        if (roll < 90) return TerrainType.RIVER;
        return TerrainType.TOWN;
    }
}