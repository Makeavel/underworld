package com.api.underworld.service;

import com.api.underworld.enums.NpcStatus;
import com.api.underworld.enums.RelationshipType;
import com.api.underworld.enums.Sex;
import com.api.underworld.npc.Npc;
import com.api.underworld.npc.Relationship;
import com.api.underworld.repository.RelationshipRepository;
import com.api.underworld.util.SimulationConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RelationshipService {

    private final RelationshipRepository relationshipRepository;

    private static final double MARRIAGE_THRESHOLD = 8.98;
    private static final double MIN_SCORE = 0.0;
    private static final double MAX_SCORE = 10.0;
    private static final int MAX_AGE_GAP = 9;
    private static final int MIN_MARRIAGE_AGE = 18;

    /**
     * Busca (ou cria, se não existir) o relacionamento entre dois NPCs.
     * Mantém ordem consistente de IDs para evitar duplicidade (A-B == B-A).
     */
    public Relationship getOrCreateRelationship(Npc npcOne, Npc npcTwo, long currentTick) {
        UUID idA = npcOne.getId();
        UUID idB = npcTwo.getId();

        return relationshipRepository.findBetween(idA, idB)
                .orElseGet(() -> {
                    Npc first = idA.compareTo(idB) < 0 ? npcOne : npcTwo;
                    Npc second = idA.compareTo(idB) < 0 ? npcTwo : npcOne;

                    Relationship relationship = new Relationship();
                    relationship.setNpcA(first);
                    relationship.setNpcB(second);
                    relationship.setAffinityScore(5.0);
                    relationship.setRelationshipType(RelationshipType.STRANGER);
                    relationship.setLastInteractionTick(currentTick);
                    return relationshipRepository.save(relationship);
                });
    }

    /**
     * Aplica um delta de afinidade a partir de uma interação entre dois NPCs.
     * delta positivo = boa interação | delta negativo = ação ruim (ex: agressão, roubo)
     */
    public Relationship applyInteraction(Npc npcOne, Npc npcTwo, double delta, long currentTick) {
        Relationship relationship = getOrCreateRelationship(npcOne, npcTwo, currentTick);

        double newScore = relationship.getAffinityScore() + delta;
        newScore = Math.max(MIN_SCORE, Math.min(MAX_SCORE, newScore));

        relationship.setAffinityScore(newScore);
        relationship.setLastInteractionTick(currentTick);

        updateRelationshipType(relationship);

        return relationshipRepository.save(relationship);
    }

    private void updateRelationshipType(Relationship relationship) {
        // Não rebaixa um casamento já formado automaticamente por flutuação de afinidade
        if (relationship.getRelationshipType() == RelationshipType.SPOUSE) {
            return;
        }

        double score = relationship.getAffinityScore();
        Npc npcA = relationship.getNpcA();
        Npc npcB = relationship.getNpcB();

        boolean isOppositeSex = npcA.getSex() != npcB.getSex();
        boolean bothAdults = npcA.getAge() >= MIN_MARRIAGE_AGE && npcB.getAge() >= MIN_MARRIAGE_AGE;
        boolean acceptableAgeGap = Math.abs(npcA.getAge() - npcB.getAge()) <= MAX_AGE_GAP;

        if (score > MARRIAGE_THRESHOLD && isOppositeSex && bothAdults && acceptableAgeGap) {
            relationship.setRelationshipType(RelationshipType.ROMANTIC);
        } else if (score >= 7.0) {
            relationship.setRelationshipType(RelationshipType.FRIEND);
        } else if (score <= 2.0) {
            relationship.setRelationshipType(RelationshipType.RIVAL);
        } else {
            relationship.setRelationshipType(RelationshipType.ACQUAINTANCE);
        }
    }

    public boolean isEligibleForMarriage(Relationship relationship) {
        Npc npcA = relationship.getNpcA();
        Npc npcB = relationship.getNpcB();

        if (relationship.getRelationshipType() == RelationshipType.SPOUSE) {
            return false;
        }
        if (relationshipRepository.isMarried(npcA.getId())) {
            return false;
        }
        if (relationshipRepository.isMarried(npcB.getId())) {
            return false;
        }

        boolean oppositeSex = npcA.getSex() != npcB.getSex();
        boolean bothAdults = npcA.getAge() >= SimulationConstants.MIN_MARRIAGE_AGE && npcB.getAge() >= SimulationConstants.MIN_MARRIAGE_AGE;
        boolean acceptableAgeGap = Math.abs(npcA.getAge() - npcB.getAge()) <= SimulationConstants.MAX_MARRIAGE_AGE_GAP;
        boolean affinityReached = relationship.getAffinityScore() > SimulationConstants.MARRIAGE_AFFINITY_THRESHOLD;
        boolean bothAlive = npcA.getStatus() == NpcStatus.ALIVE && npcB.getStatus() == NpcStatus.ALIVE;

        return oppositeSex && bothAdults && acceptableAgeGap && affinityReached && bothAlive;
    }


}