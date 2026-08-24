package com.api.underworld.service;

import com.api.underworld.enums.TerrainType;
import com.api.underworld.repository.SettlementRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.settlement.Settlement;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class RoadGenerationService {

    private final TileRepository tileRepository;
    private final SettlementRepository settlementRepository;

    /**
     * Gera estradas conectando cada assentamento ao seu vizinho mais próximo,
     * formando uma malha viária mínima (semelhante a uma minimum spanning tree),
     * usando A* para o traçado real do caminho no terreno.
     */
    public void generateRoads(World world) {
        List<Settlement> settlements = settlementRepository.findByWorldId(world.getId());

        if (settlements.size() < 2) {
            return; // Não há o que conectar
        }

        Map<String, Tile> tileMap = loadTileMap(world);

        Set<UUID> connected = new HashSet<>();
        connected.add(settlements.get(0).getId());

        // Algoritmo estilo Prim: conecta sempre o assentamento não-conectado
        // mais próximo de qualquer assentamento já conectado.
        while (connected.size() < settlements.size()) {
            Settlement bestFrom = null;
            Settlement bestTo = null;
            double bestDistance = Double.MAX_VALUE;

            for (Settlement from : settlements) {
                if (!connected.contains(from.getId())) {
                    continue;
                }

                for (Settlement to : settlements) {
                    if (connected.contains(to.getId())) {
                        continue;
                    }

                    double distance = euclideanDistance(from, to);

                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestFrom = from;
                        bestTo = to;
                    }
                }
            }

            if (bestFrom == null || bestTo == null) {
                break;
            }

            List<Tile> path = findPathAStar(bestFrom, bestTo, tileMap, world);

            applyRoadToPath(path);

            connected.add(bestTo.getId());
        }
    }

    private double euclideanDistance(Settlement a, Settlement b) {
        int centerAx = a.getStartX() + a.getWidth() / 2;
        int centerAy = a.getStartY() + a.getHeight() / 2;
        int centerBx = b.getStartX() + b.getWidth() / 2;
        int centerBy = b.getStartY() + b.getHeight() / 2;

        int dx = centerAx - centerBx;
        int dy = centerAy - centerBy;

        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Implementação de A* para encontrar o melhor caminho entre dois
     * assentamentos, priorizando terrenos de baixo custo de travessia.
     */
    private List<Tile> findPathAStar(
            Settlement from,
            Settlement to,
            Map<String, Tile> tileMap,
            World world
    ) {
        int startX = from.getStartX() + from.getWidth() / 2;
        int startY = from.getStartY() + from.getHeight() / 2;
        int goalX = to.getStartX() + to.getWidth() / 2;
        int goalY = to.getStartY() + to.getHeight() / 2;

        String startKey = startX + ":" + startY;
        String goalKey = goalX + ":" + goalY;

        PriorityQueue<AStarNode> openSet = new PriorityQueue<>(
                Comparator.comparingDouble(node -> node.fScore)
        );

        Map<String, Double> gScore = new HashMap<>();
        Map<String, String> cameFrom = new HashMap<>();

        gScore.put(startKey, 0.0);
        openSet.add(new AStarNode(startKey, heuristic(startX, startY, goalX, goalY)));

        Set<String> closedSet = new HashSet<>();

        while (!openSet.isEmpty()) {
            AStarNode currentNode = openSet.poll();
            String currentKey = currentNode.key;

            if (currentKey.equals(goalKey)) {
                return reconstructPath(cameFrom, currentKey, tileMap);
            }

            if (closedSet.contains(currentKey)) {
                continue;
            }

            closedSet.add(currentKey);

            String[] parts = currentKey.split(":");
            int cx = Integer.parseInt(parts[0]);
            int cy = Integer.parseInt(parts[1]);

            for (int[] dir : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];

                if (nx < 0 || ny < 0 || nx >= world.getWidth() || ny >= world.getHeight()) {
                    continue;
                }

                String neighborKey = nx + ":" + ny;
                Tile neighborTile = tileMap.get(neighborKey);

                if (neighborTile == null) {
                    continue;
                }

                double moveCost = terrainCost(neighborTile.getTerrainType());

                if (moveCost == Double.POSITIVE_INFINITY) {
                    continue; // Terreno intransponível (ex: água profunda)
                }

                double tentativeGScore = gScore.getOrDefault(currentKey, Double.MAX_VALUE) + moveCost;

                if (tentativeGScore < gScore.getOrDefault(neighborKey, Double.MAX_VALUE)) {
                    cameFrom.put(neighborKey, currentKey);
                    gScore.put(neighborKey, tentativeGScore);

                    double fScore = tentativeGScore + heuristic(nx, ny, goalX, goalY);
                    openSet.add(new AStarNode(neighborKey, fScore));
                }
            }
        }

        return List.of(); // Sem caminho encontrado
    }

    private double terrainCost(TerrainType terrainType) {
        return switch (terrainType) {
            case PLAIN -> 1.0;
            case ROAD -> 0.5;  // Reutilizar estradas existentes é mais barato
            case FOREST -> 2.0;
            case DESERT -> 2.5;
            case FARM -> 1.1;
            case DUNGEON, CAVE  -> 0.0;
            case VOLCANO -> 4.0;
            case SNOW -> 1.9;
            case MOUNTAIN -> 8.0;   // Muito custoso, mas não impossível
            case RIVER -> 6.0;      // Requer "pontes" — custoso, mas permitido
            case LAKE -> Double.POSITIVE_INFINITY; // Intransponível
            case TOWN, VILLAGE, CAPITAL -> 0.5;
        };
    }

    private double heuristic(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2); // Distância Manhattan
    }

    private List<Tile> reconstructPath(
            Map<String, String> cameFrom,
            String currentKey,
            Map<String, Tile> tileMap
    ) {
        List<Tile> path = new ArrayList<>();
        String key = currentKey;

        while (key != null) {
            Tile tile = tileMap.get(key);
            if (tile != null) {
                path.add(tile);
            }
            key = cameFrom.get(key);
        }

        Collections.reverse(path);
        return path;
    }

    private void applyRoadToPath(List<Tile> path) {
        List<Tile> toUpdate = new ArrayList<>();

        for (Tile tile : path) {
            // Não sobrescreve terrenos especiais (rio, cidade, etc.)
            if (tile.getTerrainType() == TerrainType.PLAIN
                    || tile.getTerrainType() == TerrainType.FOREST
                    || tile.getTerrainType() == TerrainType.DESERT) {
                tile.setTerrainType(TerrainType.ROAD);
                toUpdate.add(tile);
            }
        }

        tileRepository.saveAll(toUpdate);
    }

    private Map<String, Tile> loadTileMap(World world) {
        List<Tile> tiles = tileRepository.findByWorldId(world.getId());
        Map<String, Tile> map = new HashMap<>();

        for (Tile tile : tiles) {
            map.put(tile.getX() + ":" + tile.getY(), tile);
        }

        return map;
    }

    private static class AStarNode {
        String key;
        double fScore;

        AStarNode(String key, double fScore) {
            this.key = key;
            this.fScore = fScore;
        }
    }
}