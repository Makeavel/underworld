package com.api.underworld.repository;

import com.api.underworld.npc.Npc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NpcRepository extends JpaRepository<Npc, UUID> {

    List<Npc> findByWorldId(UUID worldId);
    List<Npc> findByWorldIdAndPositionXAndPositionY(UUID worldId, int x, int y);
    @Query(""" 
        SELECT n FROM Npc n WHERE n.world.id = :worldId AND n.status = 'ALIVE' 
    """)
    List<Npc> findAliveByWorldId(@Param("worldId") UUID worldId);

    @Query("""
        SELECT COUNT(n)FROM Npc n WHERE n.house.id = :houseId
          AND n.status = 'ALIVE'
          AND n.id NOT IN (:npcAId, :npcBId)
    """)
    long countOtherResidents(
            @Param("houseId") UUID houseId,
            @Param("npcAId") UUID npcAId,
            @Param("npcBId") UUID npcBId
    );

    @Query("""
    SELECT n
    FROM Npc n
    JOIN Relationship r
      ON (
            r.npcA.id = n.id
         OR r.npcB.id = n.id
      )
    WHERE r.relationshipType = 'SPOUSE'
""")
    List<Npc> findMarriedNpcs();
}