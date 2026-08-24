package com.api.underworld.service;

import com.api.underworld.dto.MovementEvent;
import com.api.underworld.enums.TerrainType;
import com.api.underworld.npc.Family;
import com.api.underworld.npc.Npc;
import com.api.underworld.repository.NpcRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.settlement.House;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class MovementService {

    private final NpcRepository npcRepository;
    private final TileRepository tileRepository;

    private static final Random RANDOM = new Random();

    /**
     * Probabilidade de um NPC solteiro (sem família) tentar se mover.
     */
    private static final double SOLO_MOVEMENT_CHANCE = 0.30;

    /**
     * Probabilidade de uma família (casal + filhos presentes) tentar se mover junta.
     */
    private static final double FAMILY_MOVEMENT_CHANCE = 0.30;

    /**
     * Distância máxima (Chebyshev) que um NPC pode ficar da própria casa.
     * Acima disso, o NPC é forçado a se mover na direção de casa.
     */
    private static final int MAX_DISTANCE_FROM_HOME = 4;

    private static final List<TerrainType> WALKABLE_TERRAINS = List.of(
            TerrainType.PLAIN,
            TerrainType.FOREST,
            TerrainType.DESERT,
            TerrainType.TOWN,
            TerrainType.CAPITAL
    );

    public List<MovementEvent> processMovementLog(UUID worldId) {
        List<Npc> npcs = npcRepository.findAliveByWorldId(worldId);

        List<MovementEvent> events = new ArrayList<>();

        Map<UUID, List<Npc>> npcsByFamily = npcs.stream()
                .filter(npc -> npc.getFamily() != null)
                .collect(Collectors.groupingBy(npc -> npc.getFamily().getId()));

        List<Npc> soloNpcs = npcs.stream()
                .filter(npc -> npc.getFamily() == null)
                .toList();

        // Movimento sincronizado por família (casal + filhos presentes na mesma posição)
        for (List<Npc> familyMembers : npcsByFamily.values()) {
            events.addAll(processFamilyMovement(familyMembers));
        }

        // Movimento individual para NPCs sem família
        for (Npc npc : soloNpcs) {
            MovementEvent event = tryMoveIndividual(npc);

            if (event != null) {
                events.add(event);
            }
        }

        npcRepository.saveAll(npcs);

        return events;
    }

    public int processMovement(UUID worldId) {
        return processMovementLog(worldId).size();
    }

    // ------------------------------------------------------------------
    // MOVIMENTO FAMILIAR
    // ------------------------------------------------------------------

    /**
     * Move os membros da família que estiverem atualmente na mesma posição
     * (geralmente todos em casa, ou todos já viajando juntos).
     *
     * Membros que estiverem em posições diferentes do restante da família
     * (ex: um filho adulto que já saiu de casa) não são arrastados
     * junto — eles se movem de forma independente.
     */
    private List<MovementEvent> processFamilyMovement(List<Npc> familyMembers) {
        List<MovementEvent> events = new ArrayList<>();

        Map<String, List<Npc>> groupedByPosition = familyMembers.stream()
                .collect(Collectors.groupingBy(
                        npc -> npc.getPositionX() + ":" + npc.getPositionY()
                ));

        for (List<Npc> group : groupedByPosition.values()) {
            if (group.isEmpty()) {
                continue;
            }

            Npc reference = group.get(0);
            House house = reference.getHouse();

            if (house == null) {
                continue;
            }

            boolean mustReturnHome = isBeyondMaxDistance(
                    reference.getPositionX(),
                    reference.getPositionY(),
                    house.getPositionX(),
                    house.getPositionY()
            );

            boolean shouldTryMove = mustReturnHome
                    || RANDOM.nextDouble() <= FAMILY_MOVEMENT_CHANCE;

            if (!shouldTryMove) {
                continue;
            }

            World world = reference.getWorld();

            Tile destination = mustReturnHome
                    ? stepTowardsHome(world, reference, house)
                    : pickRandomNeighbor(world, reference.getPositionX(), reference.getPositionY());

            if (destination == null) {
                continue;
            }

            for (Npc member : group) {
                int oldX = member.getPositionX();
                int oldY = member.getPositionY();

                member.setPositionX(destination.getX());
                member.setPositionY(destination.getY());

                events.add(new MovementEvent(
                        member.getId(),
                        member.getName(),
                        oldX,
                        oldY,
                        destination.getX(),
                        destination.getY(),
                        destination.getTerrainType().name()
                ));
            }
        }

        return events;
    }

    // ------------------------------------------------------------------
    // MOVIMENTO INDIVIDUAL (NPCs sem família)
    // ------------------------------------------------------------------

    private MovementEvent tryMoveIndividual(Npc npc) {
        House house = npc.getHouse();

        if (house == null) {
            return null; // NPC sem casa não deveria ocorrer, mas por segurança não se move
        }

        boolean mustReturnHome = isBeyondMaxDistance(
                npc.getPositionX(),
                npc.getPositionY(),
                house.getPositionX(),
                house.getPositionY()
        );

        boolean shouldTryMove = mustReturnHome
                || RANDOM.nextDouble() <= SOLO_MOVEMENT_CHANCE;

        if (!shouldTryMove) {
            return null;
        }

        World world = npc.getWorld();

        Tile destination = mustReturnHome
                ? stepTowardsHome(world, npc, house)
                : pickRandomNeighbor(world, npc.getPositionX(), npc.getPositionY());

        if (destination == null) {
            return null;
        }

        int oldX = npc.getPositionX();
        int oldY = npc.getPositionY();

        npc.setPositionX(destination.getX());
        npc.setPositionY(destination.getY());

        return new MovementEvent(
                npc.getId(),
                npc.getName(),
                oldX,
                oldY,
                destination.getX(),
                destination.getY(),
                destination.getTerrainType().name()
        );
    }

    // ------------------------------------------------------------------
    // LÓGICA DE DISTÂNCIA E DESTINO
    // ------------------------------------------------------------------

    /**
     * Distância de Chebyshev (movimento em grade, sem diagonais restritas).
     */
    private boolean isBeyondMaxDistance(
            int currentX,
            int currentY,
            int homeX,
            int homeY
    ) {
        int distance = Math.max(
                Math.abs(currentX - homeX),
                Math.abs(currentY - homeY)
        );

        return distance >= MAX_DISTANCE_FROM_HOME;
    }

    /**
     * Escolhe, entre os vizinhos válidos, aquele que reduz a distância até a casa.
     * Se nenhum vizinho aproximar (situação rara, ex: cercado por terreno inválido),
     * permanece na posição atual.
     */
    private Tile stepTowardsHome(World world, Npc npc, House house) {
        int currentX = npc.getPositionX();
        int currentY = npc.getPositionY();

        List<Tile> neighbors = findWalkableNeighbors(world, currentX, currentY);

        if (neighbors.isEmpty()) {
            return null;
        }

        int currentDistance = Math.max(
                Math.abs(currentX - house.getPositionX()),
                Math.abs(currentY - house.getPositionY())
        );

        Tile best = null;
        int bestDistance = currentDistance;

        for (Tile candidate : neighbors) {
            int candidateDistance = Math.max(
                    Math.abs(candidate.getX() - house.getPositionX()),
                    Math.abs(candidate.getY() - house.getPositionY())
            );

            if (candidateDistance < bestDistance) {
                bestDistance = candidateDistance;
                best = candidate;
            }
        }

        return best; // pode ser null se nenhum vizinho aproximar
    }

    private Tile pickRandomNeighbor(World world, int currentX, int currentY) {
        List<Tile> neighbors = findWalkableNeighbors(world, currentX, currentY);

        if (neighbors.isEmpty()) {
            return null;
        }

        return neighbors.get(RANDOM.nextInt(neighbors.size()));
    }

    private List<Tile> findWalkableNeighbors(World world, int currentX, int currentY) {
        List<Tile> neighbors = new ArrayList<>();

        addIfWalkable(neighbors, world, currentX - 1, currentY);
        addIfWalkable(neighbors, world, currentX + 1, currentY);
        addIfWalkable(neighbors, world, currentX, currentY - 1);
        addIfWalkable(neighbors, world, currentX, currentY + 1);

        return neighbors;
    }

    private void addIfWalkable(List<Tile> tiles, World world, int x, int y) {
        if (x < 0 || x >= world.getWidth()) {
            return;
        }

        if (y < 0 || y >= world.getHeight()) {
            return;
        }

        tileRepository.findByWorldIdAndXAndY(world.getId(), x, y)
                .filter(tile -> WALKABLE_TERRAINS.contains(tile.getTerrainType()))
                .ifPresent(tiles::add);

    }
}