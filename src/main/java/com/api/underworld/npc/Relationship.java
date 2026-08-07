package com.api.underworld.npc;

import com.api.underworld.enums.RelationshipType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "relationship", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"npc_a_id", "npc_b_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class Relationship {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "npc_a_id", nullable = false)
    private Npc npcA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "npc_b_id", nullable = false)
    private Npc npcB;

    @Column(name = "affinity_score", nullable = false)
    private double affinityScore = 5.0; // escala 0.0 a 10.0

    @Enumerated(EnumType.STRING)
    @Column(name = "relationship_type", nullable = false)
    private RelationshipType relationshipType = RelationshipType.STRANGER;

    @Column(name = "last_interaction_tick", nullable = false)
    private long lastInteractionTick;

    @Column(name = "pregnancy_start_tick")
    private Long pregnancyStartTick; // null = não grávida/gestando
}