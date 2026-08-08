package com.api.underworld.settlement;

import com.api.underworld.enums.SettlementType;
import com.api.underworld.world.World;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "settlement",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_settlement_position",
                        columnNames = {
                                "world_id",
                                "start_x",
                                "start_y"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SettlementType type;

    @Column(name = "start_x", nullable = false)
    private int startX;

    @Column(name = "start_y", nullable = false)
    private int startY;

    @Column(nullable = false)
    private int width;

    @Column(nullable = false)
    private int height;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "world_id", nullable = false)
    private World world;

    @OneToMany(mappedBy = "settlement")
    private List<House> houses = new ArrayList<>();

    public int getEndX() {
        return startX + width - 1;
    }

    public int getEndY() {
        return startY + height - 1;
    }

    public boolean contains(int x, int y) {
        return x >= startX
                && x <= getEndX()
                && y >= startY
                && y <= getEndY();
    }
}