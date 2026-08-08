package com.api.underworld.service;

import com.api.underworld.enums.SettlementType;
import com.api.underworld.repository.HouseRepository;
import com.api.underworld.repository.SettlementRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.settlement.House;
import com.api.underworld.settlement.Settlement;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final HouseRepository houseRepository;
    private final TileRepository tileRepository;

    public Settlement createSettlement(
            World world,
            String name,
            SettlementType type,
            int startX,
            int startY,
            int width,
            int height
    ) {
        validateSettlementSize(type, width, height);
        validateSettlementBounds(world, startX, startY, width, height);
        validateAreaAvailable(world, startX, startY, width, height);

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

    private void validateSettlementSize(
            SettlementType type,
            int width,
            int height
    ) {
        if (!type.supportsSize(width, height)) {
            throw new IllegalArgumentException(
                    "O assentamento " + type +
                            " precisa ter pelo menos " +
                            type.getMinimumWidth() + "x" +
                            type.getMinimumHeight() + " tiles."
            );
        }
    }

    private void validateSettlementBounds(
            World world,
            int startX,
            int startY,
            int width,
            int height
    ) {
        if (startX < 0
                || startY < 0
                || startX + width > world.getWidth()
                || startY + height > world.getHeight()) {

            throw new IllegalArgumentException(
                    "O assentamento ultrapassa os limites do mundo."
            );
        }
    }

    private void validateAreaAvailable(
            World world,
            int startX,
            int startY,
            int width,
            int height
    ) {
        List<Settlement> settlements =
                settlementRepository.findByWorldId(world.getId());

        for (Settlement existing : settlements) {
            boolean overlaps = rectanglesOverlap(
                    startX,
                    startY,
                    width,
                    height,
                    existing.getStartX(),
                    existing.getStartY(),
                    existing.getWidth(),
                    existing.getHeight()
            );

            if (overlaps) {
                throw new IllegalArgumentException(
                        "A área escolhida já pertence a outro assentamento."
                );
            }
        }
    }

    private boolean rectanglesOverlap(
            int x1,
            int y1,
            int width1,
            int height1,
            int x2,
            int y2,
            int width2,
            int height2
    ) {
        return x1 < x2 + width2
                && x1 + width1 > x2
                && y1 < y2 + height2
                && y1 + height1 > y2;
    }

    private void createHousesInsideSettlement(Settlement settlement) {
        World world = settlement.getWorld();

        /*
         * Usa apenas tiles PLAIN, TOWN ou CAPITAL como casas.
         * Deixe uma borda de um tile para circulação.
         */
        for (int x = settlement.getStartX() + 1;
             x < settlement.getEndX();
             x++) {

            for (int y = settlement.getStartY() + 1;
                 y < settlement.getEndY();
                 y++) {

                Tile tile = tileRepository
                        .findByWorldIdAndXAndY(world.getId(), x, y); // tinha orElse(null) aqui

                if (tile == null) {
                    continue;
                }

                switch (tile.getTerrainType()) {
                    case PLAIN, TOWN, CAPITAL -> {
                        createHouse(settlement, x, y);
                    }
                    default -> {
                        // rios, montanhas, lagos e desertos não recebem casas
                    }
                }
            }
        }
    }

    private House createHouse(
            Settlement settlement,
            int x,
            int y
    ) {
        World world = settlement.getWorld();

        if (houseRepository
                .findByWorldIdAndPositionXAndPositionY(
                        world.getId(),
                        x,
                        y
                )
                .isPresent()) {
            return null;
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

    public House findAvailableHouse(UUID worldId) {
        return houseRepository.findAvailableHouses(worldId)
                .stream()
                .findFirst()
                .orElse(null);
    }

    public House buildHouseForFamily(World world) {
        List<Settlement> settlements =
                settlementRepository.findByWorldId(world.getId());

        /*
         * Primeiro tenta construir em um assentamento existente.
         */
        for (Settlement settlement : settlements) {
            House house = buildHouseInsideSettlement(settlement);

            if (house != null) {
                return house;
            }
        }

        /*
         * Se não houver assentamento com espaço, cria uma nova vila.
         */
        Settlement village = findSpaceForNewVillage(world);

        if (village == null) {
            throw new IllegalStateException(
                    "Não há espaço suficiente para construir uma nova vila."
            );
        }

        return village.getHouses()
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "A nova vila foi criada sem casas."
                        ));
    }

    private House buildHouseInsideSettlement(Settlement settlement) {
        World world = settlement.getWorld();

        for (int x = settlement.getStartX() + 1;
             x < settlement.getEndX();
             x++) {

            for (int y = settlement.getStartY() + 1;
                 y < settlement.getEndY();
                 y++) {

                Optional<House> existing =
                        houseRepository.findByWorldIdAndPositionXAndPositionY(
                                world.getId(),
                                x,
                                y
                        );

                if (existing.isPresent()) {
                    continue;
                }

                Tile tile = tileRepository
                        .findByWorldIdAndXAndY(world.getId(), x, y); // tinha orElse(null) aqui

                if (tile == null) {
                    continue;
                }

                if (tile.getTerrainType() !=
                        com.api.underworld.enums.TerrainType.PLAIN
                        && tile.getTerrainType() !=
                        com.api.underworld.enums.TerrainType.TOWN
                        && tile.getTerrainType() !=
                        com.api.underworld.enums.TerrainType.CAPITAL) {
                    continue;
                }

                return createHouse(settlement, x, y);
            }
        }

        return null;
    }

    private Settlement findSpaceForNewVillage(World world) {
        int villageWidth = SettlementType.VILLAGE.getMinimumWidth();
        int villageHeight = SettlementType.VILLAGE.getMinimumHeight();

        for (int x = 0; x <= world.getWidth() - villageWidth; x++) {
            for (int y = 0; y <= world.getHeight() - villageHeight; y++) {
                try {
                    return createSettlement(
                            world,
                            "Nova Vila",
                            SettlementType.VILLAGE,
                            x,
                            y,
                            villageWidth,
                            villageHeight
                    );
                } catch (IllegalArgumentException ignored) {
                    /*
                     * Tenta a próxima posição.
                     */
                }
            }
        }

        return null;
    }
}