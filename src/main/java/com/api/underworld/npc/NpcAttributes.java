package com.api.underworld.npc;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "npc_attributes")
@Getter
@Setter
@NoArgsConstructor
public class NpcAttributes {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "npc_id", nullable = false, unique = true)
    private Npc npc;

    @Column(nullable = false)
    private int strength = 10;

    @Column(nullable = false)
    private int intelligence = 10;

    @Column(nullable = false)
    private int charisma = 10;

    @Column(nullable = false)
    private int faith = 10;

    @Column(name = "taboo_index", nullable = false)
    private int tabooIndex = 0;

    @Column(name = "lifespan_expectancy", nullable = false)
    private int lifespanExpectancy = 80;
}