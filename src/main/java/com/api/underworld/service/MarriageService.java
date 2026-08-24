package com.api.underworld.service;

import com.api.underworld.dto.MarriageEvent;
import com.api.underworld.enums.FamilyRole;
import com.api.underworld.enums.RelationshipType;
import com.api.underworld.enums.Sex;
import com.api.underworld.enums.TerrainType;
import com.api.underworld.npc.*;
import com.api.underworld.repository.*;
import com.api.underworld.settlement.House;
import com.api.underworld.world.Tile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class MarriageService {

    private final RelationshipRepository relationshipRepository;
    private final RelationshipService relationshipService;
    private final FamilyRepository familyRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final NpcRepository npcRepository;
    private final TileRepository tileRepository;
    private final SettlementService settlementService;
    private final HouseRepository houseRepository;

    private static final Random RANDOM = new Random();
    private static final List<TerrainType> HOME_TERRAINS = List.of(TerrainType.TOWN, TerrainType.CAPITAL);

    /**
     * Tenta casar dois NPCs, criando a entidade Family e definindo residência.
     * Retorna a Family criada, ou null se não elegíveis.
     */
    public Family tryMarry(Relationship relationship, long currentTick) {
        if (!relationshipService.isEligibleForMarriage(relationship)) {
            return null;
        }

        Npc husband = relationship.getNpcA().getSex() == Sex.MALE
                ? relationship.getNpcA() : relationship.getNpcB();
        Npc wife = relationship.getNpcA().getSex() == Sex.FEMALE
                ? relationship.getNpcA() : relationship.getNpcB();

        validateSameWorld(husband, wife);
        validateNotAlreadyMarried(husband, wife);

        // Guarda as casas antigas ANTES de qualquer mudança de residência.
        House husbandOldHouse = husband.getHouse();
        House wifeOldHouse = wife.getHouse();

        House house = settlementService.findAvailableHouse(husband.getWorld().getId());

        if (house == null) {
            house = settlementService.findOrBuildHouse(husband.getWorld());
        }

        validateHouseForMarriage(house, husband, wife);

        Family family = new Family();
        family.setSurname(husband.getName() + " Family");
        family.setFather(husband);
        family.setMother(wife);
        family.setHomeHouse(house);
        family.setFoundedTick(currentTick);

        family = familyRepository.save(family);

        house.setFamily(family);
        houseRepository.save(house);

        addMember(family, husband, FamilyRole.FATHER);
        addMember(family, wife, FamilyRole.MOTHER);

        husband.setFamily(family);
        wife.setFamily(family);

        husband.setHouse(house);
        wife.setHouse(house);

        husband.setPositionX(house.getPositionX());
        husband.setPositionY(house.getPositionY());

        wife.setPositionX(house.getPositionX());
        wife.setPositionY(house.getPositionY());

        npcRepository.save(husband);
        npcRepository.save(wife);

        // Libera as casas antigas, se estiverem realmente vazias após a mudança.
        releaseOldHouseIfEmpty(husbandOldHouse, house, husband, wife);
        releaseOldHouseIfEmpty(wifeOldHouse, house, husband, wife);

        relationship.setRelationshipType(RelationshipType.SPOUSE);
        relationshipRepository.save(relationship);

        validateSpouseHouseConsistency(husband, wife);

        return family;
    }

    public int processMarriages(long currentTick) {
        List<Relationship> relationships =
                relationshipRepository.findAll();

        int marriages = 0;

        for (Relationship relationship : relationships) {
            if (relationship.getRelationshipType()
                    != RelationshipType.ROMANTIC) {
                continue;
            }
            if (!relationshipService.isEligibleForMarriage(relationship)) {
                continue;
            }
            Family family = tryMarry(relationship, currentTick);

            if (family != null) {
                marriages++;
            }
        }

        return marriages;
    }

    @Transactional
    public List<MarriageEvent> processMarriagesLog(long currentTick) {
        List<Relationship> relationships = relationshipRepository.findAll();

        List<MarriageEvent> events = new ArrayList<>();

        for (Relationship relationship : relationships) {
            if (relationship.getRelationshipType() != RelationshipType.ROMANTIC) {
                continue;
            }

            if (!relationshipService.isEligibleForMarriage(relationship)) {
                continue;
            }

            Family family = tryMarry(relationship, currentTick);

            if (family != null) {
                events.add(new MarriageEvent(
                        family.getId(),
                        family.getFather().getId(), family.getFather().getName(),
                        family.getMother().getId(), family.getMother().getName(),
                        family.getHomeHouse() != null ? family.getHomeHouse().getPositionX() : null,
                        family.getHomeHouse() != null ? family.getHomeHouse().getPositionY() : null
                ));
            }
        }

        return events;
    }

    private void validateHouseForMarriage(House house, Npc husband, Npc wife) {
        if (house == null) {
            throw new IllegalArgumentException(
                    "O casal precisa possuir uma casa."
            );
        }

        if (house.getFamily() != null) {
            throw new IllegalStateException(
                    "A casa já pertence a outra família."
            );
        }

        if (!house.getWorld().getId().equals(
                husband.getWorld().getId()
        )) {
            throw new IllegalStateException(
                    "A casa pertence a outro mundo."
            );
        }

        if (!house.getWorld().getId().equals(
                wife.getWorld().getId()
        )) {
            throw new IllegalStateException(
                    "Os NPCs não pertencem ao mesmo mundo."
            );
        }
    }

    private Tile findAvailableHomeTile(java.util.UUID worldId) {
        List<Tile> homeTiles = tileRepository.findByWorldId(worldId).stream()
                .filter(tile -> HOME_TERRAINS.contains(tile.getTerrainType()))
                .toList();

        if (homeTiles.isEmpty()) {
            return null; // fallback: casal fica sem residência definida por enquanto
        }

        return homeTiles.get(RANDOM.nextInt(homeTiles.size()));
    }

    private void releaseOldHouseIfEmpty(House oldHouse, House newHouse, Npc husband, Npc wife) {
        if (oldHouse == null) {
            return; // NPC não tinha casa anterior (não deveria ocorrer, mas por segurança)
        }

        if (oldHouse.getId().equals(newHouse.getId())) {
            return; // Já é a mesma casa nova — nada a liberar
        }

        long remainingResidents = npcRepository.countOtherResidents(
                oldHouse.getId(),
                husband.getId(),
                wife.getId()
        );

        if (remainingResidents == 0) {
            oldHouse.setFamily(null);
            houseRepository.save(oldHouse);
        }
        // Se remainingResidents > 0, a casa continua ocupada por outros
        // membros (ex: pais do NPC que ainda moram lá) e não deve ser liberada.
    }

    private void addMember(Family family, Npc npc, FamilyRole role) {
        FamilyMember member = new FamilyMember();
        member.setFamily(family);
        member.setNpc(npc);
        member.setRole(role);
        familyMemberRepository.save(member);
    }

    private void validateSameWorld(Npc husband, Npc wife) {
        if (husband.getWorld() == null
                || wife.getWorld() == null) {
            throw new IllegalStateException(
                    "Os NPCs precisam estar vinculados a um mundo."
            );
        }

        if (!husband.getWorld().getId().equals(
                wife.getWorld().getId()
        )) {
            throw new IllegalStateException(
                    "NPCs de mundos diferentes não podem se casar."
            );
        }
    }

    private void validateNotAlreadyMarried(Npc husband, Npc wife) {
        if (relationshipRepository.isMarried(
                husband.getId()
        )) {
            throw new IllegalStateException(
                    "O NPC masculino já possui um cônjuge."
            );
        }

        if (relationshipRepository.isMarried(
                wife.getId()
        )) {
            throw new IllegalStateException(
                    "O NPC feminino já possui um cônjuge."
            );
        }
    }

    private void validateSpouseHouseConsistency(
            Npc npcA,
            Npc npcB
    ) {
        if (npcA.getHouse() == null
                || npcB.getHouse() == null) {
            throw new IllegalStateException(
                    "NPCs casados não podem ficar sem casa."
            );
        }

        if (!npcA.getHouse().getId().equals(
                npcB.getHouse().getId()
        )) {
            throw new IllegalStateException(
                    "NPCs casados precisam estar vinculados à mesma casa."
            );
        }
    }

    /**
     * Adiciona um filho recém-nascido à família.
     */
    public void addChild(Family family, Npc child) {
        child.setFamily(family);
        child.setHouse(family.getHomeHouse());

        House house = family.getHomeHouse();

        if (house != null) {
            child.setPositionX(house.getPositionX());
            child.setPositionY(house.getPositionY());
        }
        npcRepository.save(child);
        addMember(family, child, FamilyRole.CHILD);
    }
}