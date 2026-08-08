package com.api.underworld.settlement;

import com.api.underworld.npc.Family;
import com.api.underworld.npc.Npc;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "house",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_house_position",
                        columnNames = {
                                "world_id",
                                "position_x",
                                "position_y"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class House {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "position_x", nullable = false)
    private int positionX;

    @Column(name = "position_y", nullable = false)
    private int positionY;

    @Column(nullable = false)
    private int capacity = 6;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "world_id", nullable = false)
    private com.api.underworld.world.World world;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "settlement_id", nullable = false)
    private Settlement settlement;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "family_id", unique = true)
    private Family family;

    @OneToMany(mappedBy = "house")
    private List<Npc> residents = new ArrayList<>();

    public boolean isOccupied() {
        return family != null;
    }

    public boolean hasSpace() {
        return residents.size() < capacity;
    }
}