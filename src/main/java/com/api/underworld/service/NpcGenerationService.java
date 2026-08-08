package com.api.underworld.service;

import com.api.underworld.enums.NpcStatus;
import com.api.underworld.enums.Sex;
import com.api.underworld.enums.TerrainType;
import com.api.underworld.npc.Npc;
import com.api.underworld.npc.NpcAttributes;
import com.api.underworld.repository.NpcAttributesRepository;
import com.api.underworld.repository.NpcRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.settlement.House;
import com.api.underworld.util.SimulationConstants;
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
public class NpcGenerationService {

    private final NpcRepository npcRepository;
    private final NpcAttributesRepository npcAttributesRepository;
    private final TileRepository tileRepository;
    private final SettlementService settlementService;

    private static final Random RANDOM = new Random();

    private static final List<TerrainType> UNINHABITABLE = List.of(
            TerrainType.MOUNTAIN, TerrainType.RIVER, TerrainType.LAKE
    );

    private static final String[] MALE_NAMES = {
            "Kirito", "Eugeo", "Gasfel", "Zink", "Golgorosso", "Humbert"
    };

    private static final String[] FEMALE_NAMES = {
            "Alice", "Ronye", "Tiese", "Selka", "Sortiliena", "Fanatio"
    };

    public List<Npc> generateNpcs(World world, int quantity) {

        // remove esse habitabletiles depois?
        List<Tile> habitableTiles = tileRepository.findByWorldId(world.getId()).stream()
                .filter(tile -> !UNINHABITABLE.contains(tile.getTerrainType()))
                .toList();

        if (habitableTiles.isEmpty()) {
            throw new IllegalStateException("Nenhum tile habitável encontrado para gerar NPCs.");
        }

        List<Npc> generated = new ArrayList<>();
        long currentTick = world.getCurrentTick();

        for (int i = 0; i < quantity; i++) {
            Sex sex = RANDOM.nextBoolean() ? Sex.MALE : Sex.FEMALE;

            int desiredAge = 18 + RANDOM.nextInt(42); // 18 a 59 anos <- olha isso aqui dps
            long birthTick = currentTick - (desiredAge * SimulationConstants.DAYS_PER_YEAR);
            long nextBirthdayTick = SimulationConstants.calculateNextBirthdayTick(birthTick, desiredAge);

            House house = resolveHouseForNewNpc(world);

            Npc npc = new Npc();
            npc.setName(randomName(sex));
            npc.setSex(sex);
            npc.setAge(desiredAge);
            npc.setBirthTick(birthTick);
            npc.setNextBirthdayTick(nextBirthdayTick);
            npc.setStatus(NpcStatus.ALIVE);
            npc.setWorld(world);
            npc.setHouse(house);
            npc.setPositionX(house.getPositionX());
            npc.setPositionY(house.getPositionY());

            npc = npcRepository.save(npc);

            NpcAttributes attributes = new NpcAttributes();
            attributes.setNpc(npc);
            attributes.setStrength(5 + RANDOM.nextInt(15));
            attributes.setIntelligence(5 + RANDOM.nextInt(15));
            attributes.setCharisma(5 + RANDOM.nextInt(15));
            attributes.setFaith(5 + RANDOM.nextInt(15));
            attributes.setTabooIndex(0);
            attributes.setLifespanExpectancy(70 + RANDOM.nextInt(30));

            npcAttributesRepository.save(attributes);

            generated.add(npc);
        }

        return generated;
    }

    private House resolveHouseForNewNpc(World world) {
        House availableHouse = settlementService.findAvailableHouse(world.getId());

        if (availableHouse != null) {
            return availableHouse;
        }

        return settlementService.buildHouseForFamily(world);
    }
    private String randomName(Sex sex) {
        String[] pool = sex == Sex.MALE ? MALE_NAMES : FEMALE_NAMES;
        return pool[RANDOM.nextInt(pool.length)];
    }
}