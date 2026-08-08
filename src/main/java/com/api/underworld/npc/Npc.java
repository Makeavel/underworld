package com.api.underworld.npc;

import com.api.underworld.enums.NpcStatus;
import com.api.underworld.enums.Sex;
import com.api.underworld.settlement.House;
import com.api.underworld.world.World;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "npc")
@Getter
@Setter
@NoArgsConstructor
public class Npc {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sex sex;

    @Column(nullable = false)
    private int age;

    @Column(name = "birth_tick", nullable = false)
    private long birthTick;

    @Column(name = "next_birthday_tick", nullable = false)
    private long nextBirthdayTick;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NpcStatus status = NpcStatus.ALIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "world_id", nullable = false)
    private World world;

    @Column(name = "position_x", nullable = false)
    private int positionX;

    @Column(name = "position_y", nullable = false)
    private int positionY;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "family_id")
    private Family family;

    @Column(name = "gold_amount", nullable = false)
    private int goldAmount = 0; // "bens" simplificados por enquanto

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "house_id", nullable = false)
    private House house;
}