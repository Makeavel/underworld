package com.api.underworld.service;

import com.api.underworld.dto.InteractionEvent;
import com.api.underworld.npc.Npc;
import com.api.underworld.npc.Relationship;
import com.api.underworld.repository.NpcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InteractionService {

    private final NpcRepository npcRepository;
    private final RelationshipService relationshipService;

    @Transactional
    public int processInteractions(UUID worldId, long currentTick) {
        List<Npc> npcs = npcRepository.findAliveByWorldId(worldId);

        Map<String, List<Npc>> groupedByPosition = npcs.stream()
                .collect(Collectors.groupingBy(
                        npc -> npc.getPositionX() + ":" + npc.getPositionY()
                ));


        int interactionCount = 0;

        for (List<Npc> occupants : groupedByPosition.values()) {
            if (occupants.size() < 2) {
                continue;
            }

            for (int i = 0; i < occupants.size(); i++) {
                for (int j = i + 1; j < occupants.size(); j++) {
                    Npc npcA = occupants.get(i);
                    Npc npcB = occupants.get(j);

                    // Casais continuam podendo interagir com outras pessoas,
                    // mas isso não permite um segundo casamento.
                    double delta = calculateInteractionDelta(npcA, npcB);

                    relationshipService.applyInteraction(
                            npcA,
                            npcB,
                            delta,
                            currentTick
                    );

                    interactionCount++;
                }
            }
        }

        return interactionCount;
    }

    @Transactional
    public List<InteractionEvent> processInteractionsLog(UUID worldId, long currentTick) {
        List<Npc> npcs = npcRepository.findAliveByWorldId(worldId);

        Map<String, List<Npc>> groupedByPosition = npcs.stream()
                .collect(Collectors.groupingBy(
                        npc -> npc.getPositionX() + ":" + npc.getPositionY()
                ));

        List<InteractionEvent> events = new ArrayList<>();

        for (List<Npc> occupants : groupedByPosition.values()) {
            if (occupants.size() < 2) {
                continue;
            }

            for (int i = 0; i < occupants.size(); i++) {
                for (int j = i + 1; j < occupants.size(); j++) {
                    Npc npcA = occupants.get(i);
                    Npc npcB = occupants.get(j);

                    double delta = calculateInteractionDelta(npcA, npcB);

                    Relationship relationship = relationshipService.applyInteraction(
                            npcA, npcB, delta, currentTick
                    );

                    events.add(new InteractionEvent(
                            npcA.getId(), npcA.getName(),
                            npcB.getId(), npcB.getName(),
                            delta,
                            relationship.getAffinityScore(),
                            relationship.getRelationshipType().name()
                    ));
                }
            }
        }

        return events;
    }

    private double calculateInteractionDelta(Npc npcA, Npc npcB) {
        /*
         * Por enquanto, uma interação neutra/positiva.
         * Futuramente pode considerar personalidade, profissão,
         * histórico, rivalidades, família e ações anteriores.
         */
        return 0.10;
    }
}