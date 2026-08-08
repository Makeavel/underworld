package com.api.underworld.event;

import com.api.underworld.enums.WorldEventType;
import com.api.underworld.world.World;
//import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;

import java.util.UUID;

@Entity
@Table(name = "world_event")
@Getter
@Setter
@NoArgsConstructor
public class WorldEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "world_id", nullable = false)
    private World world;

    @Column(nullable = false)
    private long tick;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private WorldEventType eventType;

    /**
     * Payload flexível em JSON. Estrutura varia conforme o eventType
     * (ver DTOs de evento já existentes: InteractionEvent, MarriageEvent, etc.)
     */
   // @Column(columnDefinition = "jsonb", nullable = false)
   // private String payload;
}