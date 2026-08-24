package com.api.underworld.service;

import com.api.underworld.enums.TerrainType;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class RiverGenerationService {

    private final TileRepository tileRepository;

    private static final int MIN_RIVER_LENGTH = 8;
    private static final int MAX_RIVER_ATTEMPTS = 200;

    /**
     * Gera rios a partir de nascentes em regiões montanhosas,
     * seguindo sempre o caminho de maior declive (menor elevação vizinha)
     * até encontrar água existente ou a borda do mapa.
     *
     * Isso garante um "rastro contínuo": cada tile do rio é sempre
     * adjacente ao anterior, sem saltos ou desconexões.
     */
    public List<Tile> generateRivers(World world, int riverCount, long seed) {
        Random random = new Random(seed + 5000);

        Map<String, Tile> tileMap = loadTileMap(world);

        List<Tile> mountainTiles = tileMap.values().stream()
                .filter(tile -> tile.getTerrainType() == TerrainType.MOUNTAIN)
                .toList();

        if (mountainTiles.isEmpty()) {
            return List.of(); // Sem montanhas, sem nascentes possíveis
        }

        List<Tile> riverTiles = new ArrayList<>();
        int riversCreated = 0;
        int attempts = 0;

        while (riversCreated < riverCount && attempts < MAX_RIVER_ATTEMPTS) {
            attempts++;

            Tile source = mountainTiles.get(random.nextInt(mountainTiles.size()));

            List<Tile> path = traceRiverPath(source, tileMap, world);

            if (path.size() >= MIN_RIVER_LENGTH) {
                for (Tile tile : path) {
                    if (tile.getTerrainType() != TerrainType.LAKE) {
                        tile.setTerrainType(TerrainType.RIVER);
                        riverTiles.add(tile);
                    }
                }
                riversCreated++;
            }
        }

        return tileRepository.saveAll(riverTiles);
    }

    /**
     * Segue sempre para o vizinho de menor elevação (maior declive),
     * simulando o fluxo natural da água. Para ao atingir LAKE, borda
     * do mapa, ou quando não há mais declive possível (mínimo local).
     */
    private List<Tile> traceRiverPath(Tile source, Map<String, Tile> tileMap, World world) {
        List<Tile> path = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        Tile current = source;

        while (true) {
            String key = current.getX() + ":" + current.getY();

            if (visited.contains(key)) {
                break; // Evita loops
            }

            visited.add(key);
            path.add(current);

            if (current.getTerrainType() == TerrainType.LAKE) {
                break; // Rio chegou a um lago — foz encontrada
            }

            Tile next = findLowestNeighbor(current, tileMap, world, visited);

            if (next == null) {
                break; // Mínimo local ou borda do mapa — fim do rio
            }

            current = next;
        }

        return path;
    }

    private Tile findLowestNeighbor(
            Tile current,
            Map<String, Tile> tileMap,
            World world,
            Set<String> visited
    ) {
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        Tile lowest = null;
        double lowestElevation = current.getElevation();

        for (int[] dir : directions) {
            int nx = current.getX() + dir[0];
            int ny = current.getY() + dir[1];

            if (nx < 0 || ny < 0 || nx >= world.getWidth() || ny >= world.getHeight()) {
                continue;
            }

            String key = nx + ":" + ny;

            if (visited.contains(key)) {
                continue;
            }

            Tile neighbor = tileMap.get(key);

            if (neighbor == null) {
                continue;
            }

            if (neighbor.getElevation() < lowestElevation) {
                lowestElevation = neighbor.getElevation();
                lowest = neighbor;
            }
        }

        return lowest;
    }

    private Map<String, Tile> loadTileMap(World world) {
        List<Tile> tiles = tileRepository.findByWorldId(world.getId());

        Map<String, Tile> map = new HashMap<>();

        for (Tile tile : tiles) {
            map.put(tile.getX() + ":" + tile.getY(), tile);
        }

        return map;
    }
}