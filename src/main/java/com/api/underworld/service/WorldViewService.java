package com.api.underworld.service;

import com.api.underworld.dto.*;
import com.api.underworld.npc.FamilyMember;
import com.api.underworld.npc.Npc;
import com.api.underworld.npc.Relationship;
import com.api.underworld.repository.FamilyMemberRepository;
import com.api.underworld.repository.NpcRepository;
import com.api.underworld.repository.RelationshipRepository;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.world.Tile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorldViewService {

    private final NpcRepository npcRepository;
    private final RelationshipRepository relationshipRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final TileRepository tileRepository;

    /**
     * Monta o mapa completo, agrupando NPCs por posição (x,y).
     * Permite múltiplos NPCs na mesma célula.
     */
    public List<MapTileDTO> getWorldMapWithNpcs(UUID worldId) {
        List<Tile> tiles = tileRepository.findByWorldId(worldId);
        List<Npc> npcs = npcRepository.findByWorldId(worldId);

        Map<String, List<Npc>> npcsByPosition = npcs.stream()
                .collect(Collectors.groupingBy(npc -> npc.getPositionX() + ":" + npc.getPositionY()));

        return tiles.stream()
                .map(tile -> {
                    String key = tile.getX() + ":" + tile.getY();
                    List<NpcSummaryDTO> npcsHere = npcsByPosition.getOrDefault(key, List.of()).stream()
                            .map(npc -> new NpcSummaryDTO(
                                    npc.getId(), npc.getName(), npc.getSex().name(),
                                    npc.getAge(), npc.getStatus().name()))
                            .toList();

                    return new MapTileDTO(tile.getX(), tile.getY(), tile.getTerrainType().name(), npcsHere);
                })
                .toList();
    }

    /**
     * Retorna todos os NPCs de um mundo em formato resumido (listagem simples).
     */
    public List<NpcSummaryDTO> listNpcs(UUID worldId) {
        return npcRepository.findByWorldId(worldId).stream()
                .map(npc -> new NpcSummaryDTO(
                        npc.getId(), npc.getName(), npc.getSex().name(),
                        npc.getAge(), npc.getStatus().name()))
                .toList();
    }

    /**
     * Retorna o detalhamento completo de um NPC: posição, família, filhos, bens e relacionamentos.
     */
    public NpcDetailDTO getNpcDetail(UUID npcId) {
        Npc npc = npcRepository.findById(npcId)
                .orElseThrow(() -> new IllegalArgumentException("NPC não encontrado: " + npcId));

        FamilySummaryDTO familyDTO = buildFamilySummary(npc);
        List<RelationshipSummaryDTO> relationships = buildRelationshipSummaries(npc);

        return new NpcDetailDTO(
                npc.getId(), npc.getName(), npc.getSex().name(), npc.getAge(),
                npc.getStatus().name(), npc.getPositionX(), npc.getPositionY(),
                npc.getGoldAmount(), familyDTO, relationships
        );
    }

    private FamilySummaryDTO buildFamilySummary(Npc npc) {
        if (npc.getFamily() == null) {
            return null;
        }

        var family = npc.getFamily();
        List<FamilyMember> members = familyMemberRepository.findByFamilyId(family.getId());

        List<String> childrenNames = members.stream()
                .filter(fm -> fm.getRole() == com.api.underworld.enums.FamilyRole.CHILD)
                .map(fm -> fm.getNpc().getName())
                .toList();

        Integer homeX = family.getHomeHouse() != null ? family.getHomeHouse().getPositionX() : null;
        Integer homeY = family.getHomeHouse() != null ? family.getHomeHouse().getPositionY() : null;

        return new FamilySummaryDTO(
                family.getId(),
                family.getSurname(),
                family.getFather() != null ? family.getFather().getName() : null,
                family.getMother() != null ? family.getMother().getName() : null,
                childrenNames,
                homeX, homeY
        );
    }

    private List<RelationshipSummaryDTO> buildRelationshipSummaries(Npc npc) {
        List<Relationship> relationships = relationshipRepository.findAllByNpcId(npc.getId());

        return relationships.stream()
                .map(rel -> {
                    Npc other = rel.getNpcA().getId().equals(npc.getId()) ? rel.getNpcB() : rel.getNpcA();
                    return new RelationshipSummaryDTO(
                            other.getId(), other.getName(),
                            rel.getAffinityScore(), rel.getRelationshipType().name()
                    );
                })
                .toList();
    }
}