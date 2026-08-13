package com.api.underworld.service;

import com.api.underworld.enums.SettlementType;
import com.api.underworld.repository.HouseRepository;
import com.api.underworld.repository.SettlementRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.settlement.House;
import com.api.underworld.settlement.Settlement;
import com.api.underworld.util.SettlementRules;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor

public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final HouseRepository houseRepository;
    private final TileRepository tileRepository;

    /**
     * Cria um assentamento após validar:
     *
     * - tamanho mínimo;
     * - limites do mundo;
     * - ausência de sobreposição;
     * - existência dos tiles da área.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Settlement createSettlement(
            World world,
            String name,
            SettlementType type,
            int startX,
            int startY,
            int width,
            int height
    ) {
        validateBasicDimensions(startX, startY, width, height);
        validateMinimumSize(type, width, height);
        validateWorldBounds(world, startX, startY, width, height);
        validateNoOverlap(world, startX, startY, width, height);
        validateTilesExist(world, startX, startY, width, height);
        validateMajorityHabitableTerrain(world, startX, startY, width, height);
        validateNoOverlap(world, startX, startY, width, height);

        Settlement settlement = new Settlement();
        settlement.setName(name);
        settlement.setType(type);
        settlement.setWorld(world);
        settlement.setStartX(startX);
        settlement.setStartY(startY);
        settlement.setWidth(width);
        settlement.setHeight(height);

        settlement = settlementRepository.save(settlement);

        createHousesInsideSettlement(settlement);

        return settlement;
    }

    private void validateBasicDimensions(
            int startX,
            int startY,
            int width,
            int height
    ) {
        if (startX < 0 || startY < 0) {
            throw new IllegalArgumentException(
                    "As coordenadas iniciais não podem ser negativas."
            );
        }

        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "A largura e a altura devem ser maiores que zero."
            );
        }
    }

    /**
     * Regra:
     * - VILLAGE precisa ter pelo menos 7x7;
     * - KINGDOM precisa ter pelo menos 9x9.
     */
    private void validateMinimumSize(
            SettlementType type,
            int width,
            int height
    ) {
        if (!type.supportsSize(width, height)) {
            throw new IllegalArgumentException(
                    "O assentamento " + type +
                            " precisa ter pelo menos " +
                            type.getMinimumWidth() + "x" +
                            type.getMinimumHeight() +
                            " tiles."
            );
        }
    }

    /**
     * Regra: o assentamento não pode ultrapassar o mundo.
     */
    private void validateWorldBounds(
            World world,
            int startX,
            int startY,
            int width,
            int height
    ) {
        int endX = startX + width - 1;
        int endY = startY + height - 1;

        if (endX >= world.getWidth() || endY >= world.getHeight()) {
            throw new IllegalArgumentException(
                    "O assentamento ultrapassa os limites do mundo. " +
                            "Área solicitada: (" + startX + "," + startY + ") até (" +
                            endX + "," + endY + "). " +
                            "Limites do mundo: (" +
                            (world.getWidth() - 1) + "," +
                            (world.getHeight() - 1) + ")."
            );
        }
    }

    /**
     * Regra: assentamentos não podem ocupar áreas sobrepostas.
     */
    private void validateNoOverlap(
            World world,
            int startX,
            int startY,
            int width,
            int height
    ) {
        List<Settlement> possibleOverlaps =
                settlementRepository.findPotentialOverlaps(
                        world.getId(),
                        startX,
                        startY,
                        width,
                        height
                );

        if (!possibleOverlaps.isEmpty()) {
            Settlement conflict = possibleOverlaps.get(0);

            throw new IllegalArgumentException(
                    "O assentamento se sobrepõe ao assentamento existente: "
                            + conflict.getName()
            );
        }
    }

    /**
     * Garante que todos os tiles da área existam no mundo.
     */
    private void validateTilesExist(
            World world,
            int startX,
            int startY,
            int width,
            int height
    ) {
        for (int x = startX; x < startX + width; x++) {
            for (int y = startY; y < startY + height; y++) {
                tileRepository
                        .findByWorldIdAndXAndY(world.getId(), x, y)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "O tile (" + startX + "," + startY +
                                                ") não existe no mundo."
                                ));
            }
        }
    }

    /**
     * Cria casas dentro dos limites internos do assentamento.
     *
     * A borda externa fica livre para circulação.
     */
    private void createHousesInsideSettlement(
            Settlement settlement
    ) {
        World world = settlement.getWorld();

        int firstX = settlement.getStartX() + 1;
        int lastX = settlement.getEndX() - 1;

        int firstY = settlement.getStartY() + 1;
        int lastY = settlement.getEndY() - 1;

        for (int x = firstX; x <= lastX; x++) {
            for (int y = firstY; y <= lastY; y++) {
                tryCreateHouse(settlement, x, y);
            }
        }
    }

    /**
     * Cria uma casa somente se:
     *
     * - estiver dentro do assentamento;
     * - estiver dentro do mundo;
     * - não houver outra casa no tile;
     * - o tile existir;
     * - o terreno for habitável.
     */
    @Transactional
    public House tryCreateHouse(
            Settlement settlement,
            int x,
            int y
    ) {
        World world = settlement.getWorld();

        validateHousePositionInsideSettlement(settlement, x, y);
        validatePositionInsideWorld(world, x, y);

        Tile tile = tileRepository
                .findByWorldIdAndXAndY(world.getId(), x, y)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "O tile da casa não existe no mundo."
                        ));

        validateHouseTerrain(tile);

        House existingHouse = houseRepository
                .findByWorldIdAndPositionXAndPositionY(
                        world.getId(),
                        x,
                        y
                )
                .orElse(null);

        if (existingHouse != null) {
            throw new IllegalArgumentException(
                    "Já existe uma casa no tile (" + x + "," + y + ")."
            );
        }

        House house = new House();
        house.setName("Casa de " + settlement.getName());
        house.setPositionX(x);
        house.setPositionY(y);
        house.setCapacity(6);
        house.setWorld(world);
        house.setSettlement(settlement);

        return houseRepository.save(house);
    }

    /**
     * Garante que a maior parte da área do assentamento seja terreno habitável,
     * evitando que reinos/vilas sejam criados majoritariamente sobre água ou montanha.
     */
    private void validateMajorityHabitableTerrain(
            World world,
            int startX,
            int startY,
            int width,
            int height
    ) {
        int totalTiles = width * height;
        int habitableTiles = 0;

        for (int x = startX; x < startX + width; x++) {
            for (int y = startY; y < startY + height; y++) {
                Tile tile = tileRepository.findByWorldIdAndXAndY(world.getId(), x, y)
                        .orElse(null);

                if (tile != null && SettlementRules.canBuildHouseOn(tile.getTerrainType())) {
                    habitableTiles++;
                }
            }
        }

        double habitableRatio = (double) habitableTiles / totalTiles;

        if (habitableRatio < 0.6) {
            throw new IllegalArgumentException(
                    "A área possui terreno majoritariamente inabitável (" +
                            String.format("%.0f%%", habitableRatio * 100) +
                            " habitável). Mínimo exigido: 60%."
            );
        }
    }

    private void validateHousePositionInsideSettlement(
            Settlement settlement,
            int x,
            int y
    ) {
        if (!settlement.contains(x, y)) {
            throw new IllegalArgumentException(
                    "A casa precisa estar dentro dos limites do assentamento."
            );
        }
    }

    private void validatePositionInsideWorld(
            World world,
            int x,
            int y
    ) {
        if (x < 0
                || y < 0
                || x >= world.getWidth()
                || y >= world.getHeight()) {
            throw new IllegalArgumentException(
                    "A casa ultrapassa os limites do mundo."
            );
        }
    }

    private void validateHouseTerrain(Tile tile) {
        if (!SettlementRules.canBuildHouseOn(
                tile.getTerrainType()
        )) {
            throw new IllegalArgumentException(
                    "Não é possível construir uma casa no terreno "
                            + tile.getTerrainType() +
                            ". Terrenos proibidos: RIVER, LAKE e MOUNTAIN."
            );
        }
    }

    /**
     * Procura uma casa livre para um novo NPC.
     */
    @Transactional
    public House findAvailableHouse(UUID worldId) {
        return houseRepository
                .findAvailableHousesForUpdate(worldId)
                .stream()
                .findFirst()
                .orElse(null);
    }

    /**
     * Constrói uma casa em um assentamento existente.
     */
    @Transactional
    public House buildHouseInsideSettlement(
            Settlement settlement
    ) {
        for (int x = settlement.getStartX();
             x <= settlement.getEndX();
             x++) {

            for (int y = settlement.getStartY();
                 y <= settlement.getEndY();
                 y++) {

                if (houseRepository
                        .findByWorldIdAndPositionXAndPositionY(
                                settlement.getWorld().getId(),
                                x,
                                y
                        )
                        .isPresent()) {
                    continue;
                }

                Tile tile = tileRepository
                        .findByWorldIdAndXAndY(
                                settlement.getWorld().getId(),
                                x,
                                y
                        )
                        .orElse(null);

                if (tile == null
                        || !SettlementRules.canBuildHouseOn(
                        tile.getTerrainType())) {
                    continue;
                }

                return tryCreateHouse(settlement, x, y);
            }
        }

        return null;
    }

    /**
     * Procura uma casa em qualquer assentamento existente.
     * Se não encontrar, constrói em um assentamento com espaço.
     */
    /*public House findOrBuildHouse(World world) {
        House availableHouse = findAvailableHouse(world.getId());

        if (availableHouse != null) {
            return availableHouse;
        }

        List<Settlement> settlements =
                settlementRepository.findByWorldId(world.getId());

        for (Settlement settlement : settlements) {
            House builtHouse = buildHouseInsideSettlement(settlement);

            if (builtHouse != null) {
                return builtHouse;
            }
        }

        throw new IllegalStateException(
                "Não há casas disponíveis nem espaço para construir."
        );
    }*/

    /**
     * Procura uma casa em qualquer assentamento existente.
     * Se não encontrar espaço em nenhum assentamento (ou não houver nenhum),
     * cria uma nova vila (7x7) em uma posição livre do mundo.
     */
    @Transactional
    public House findOrBuildHouse(World world) {
        House availableHouse = findAvailableHouse(world.getId());

        if (availableHouse != null) {
            return availableHouse;
        }

        List<Settlement> settlements =
                settlementRepository.findByWorldId(world.getId());

        for (Settlement settlement : settlements) {
            House builtHouse = buildHouseInsideSettlement(settlement);

            if (builtHouse != null) {
                return builtHouse;
            }
        }

        // Nenhum assentamento existente tem espaço (ou não existe nenhum ainda).
        // Cria uma nova vila automaticamente.
        Settlement newVillage = createNewVillageWithAvailableSpace(world);

        House houseInNewVillage = buildHouseInsideSettlement(newVillage);

        if (houseInNewVillage == null) {
            throw new IllegalStateException(
                    "A vila foi criada, mas nenhuma casa pôde ser construída nela. " +
                            "Verifique se o terreno da área é habitável."
            );
        }

        return houseInNewVillage;
    }

    /**
     * Procura, em toda a extensão do mundo, uma posição livre onde uma vila
     * (7x7) possa ser criada sem sobrepor assentamentos existentes e sem
     * ultrapassar os limites do mundo.
     */

    private Settlement createNewVillageWithAvailableSpace(World world) {
        int villageWidth = SettlementType.VILLAGE.getMinimumWidth();
        int villageHeight = SettlementType.VILLAGE.getMinimumHeight();

        for (int x = 0; x <= world.getWidth() - villageWidth; x++) {
            for (int y = 0; y <= world.getHeight() - villageHeight; y++) {
                try {
                    return createSettlement(
                            world,
                            "Vila " + (x) + "-" + (y),
                            SettlementType.VILLAGE,
                            x,
                            y,
                            villageWidth,
                            villageHeight
                    );
                } catch (IllegalArgumentException ignored) {
                    // Posição inválida (sobreposição, tile inexistente, etc).
                    // Tenta a próxima posição.
                }
            }
        }

        throw new IllegalStateException(
                "Não há espaço disponível no mundo para criar uma nova vila " +
                        villageWidth + "x" + villageHeight + "."
        );
    }
}