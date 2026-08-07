package com.api.underworld.world;

import com.api.underworld.enums.TerrainType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tile", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"world_id", "pos_x", "pos_y"})
})
public class Tile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private UUID id;

    @Column(name = "pos_x", nullable = false)
    private int x;

    @Column(name = "pos_y", nullable = false)
    private int y;

    @Enumerated(EnumType.STRING)
    @Column(name = "terrain_type", nullable = false)
    private TerrainType terrainType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "world_id", nullable = false)
    private World world;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id", nullable = false)
    private Region region;

    // O NPC que está atualmente neste tile (nullable). Referência simples por ID
    // para evitar acoplamento circular com o módulo de NPCs ainda não implementado.
    @Column(name = "occupant_npc_id")
    private List<String> occupantNpcId; // É o UUID do npc
}
