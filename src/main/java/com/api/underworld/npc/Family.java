package com.api.underworld.npc;

import com.api.underworld.settlement.House;
import com.api.underworld.world.Tile;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "family")
@Getter
@Setter
@NoArgsConstructor
public class Family {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String surname;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "father_id")
    private Npc father;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mother_id")
    private Npc mother;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_house_id", unique = true)
    private House homeHouse;

    @Column(name = "founded_tick", nullable = false)
    private long foundedTick;

    @OneToMany(mappedBy = "family", cascade = CascadeType.ALL)
    private List<FamilyMember> members = new ArrayList<>();
}