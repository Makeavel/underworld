package com.api.underworld.service;

import com.api.underworld.dto.MarriageEvent;
import com.api.underworld.enums.FamilyRole;
import com.api.underworld.enums.RelationshipType;
import com.api.underworld.enums.TerrainType;
import com.api.underworld.npc.*;
import com.api.underworld.repository.*;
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

        Npc husband = relationship.getNpcA().getSex() == com.api.underworld.enums.Sex.MALE
                ? relationship.getNpcA() : relationship.getNpcB();
        Npc wife = relationship.getNpcA().getSex() == com.api.underworld.enums.Sex.FEMALE
                ? relationship.getNpcA() : relationship.getNpcB();

        Tile homeTile = findAvailableHomeTile(husband.getWorld().getId());

        Family family = new Family();
        family.setSurname(husband.getName() + " Family");
        family.setFather(husband);
        family.setMother(wife);
        family.setHomeTile(homeTile);
        family.setFoundedTick(currentTick);
        family = familyRepository.save(family);

        addMember(family, husband, FamilyRole.FATHER);
        addMember(family, wife, FamilyRole.MOTHER);

        husband.setFamily(family);
        wife.setFamily(family);

        if (homeTile != null) {
            husband.setPositionX(homeTile.getX());
            husband.setPositionY(homeTile.getY());
            wife.setPositionX(homeTile.getX());
            wife.setPositionY(homeTile.getY());
        }

        npcRepository.save(husband);
        npcRepository.save(wife);

        relationship.setRelationshipType(RelationshipType.SPOUSE);
        relationshipRepository.save(relationship);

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
                        family.getHomeTile() != null ? family.getHomeTile().getX() : null,
                        family.getHomeTile() != null ? family.getHomeTile().getY() : null
                ));
            }
        }

        return events;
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

    private void addMember(Family family, Npc npc, FamilyRole role) {
        FamilyMember member = new FamilyMember();
        member.setFamily(family);
        member.setNpc(npc);
        member.setRole(role);
        familyMemberRepository.save(member);
    }

    /**
     * Adiciona um filho recém-nascido à família.
     */
    public void addChild(Family family, Npc child) {
        child.setFamily(family);

        if (family.getHomeTile() != null) {
            child.setPositionX(family.getHomeTile().getX());
            child.setPositionY(family.getHomeTile().getY());
        }

        npcRepository.save(child);
        addMember(family, child, FamilyRole.CHILD);
    }
}