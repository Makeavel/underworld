package com.api.underworld.repository;

import com.api.underworld.enums.RelationshipType;
import com.api.underworld.npc.Relationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RelationshipRepository extends JpaRepository<Relationship, UUID> {

    @Query("SELECT r FROM Relationship r WHERE " +
            "(r.npcA.id = :idA AND r.npcB.id = :idB) OR " +
            "(r.npcA.id = :idB AND r.npcB.id = :idA)")
    Optional<Relationship> findBetween(@Param("idA") UUID idA, @Param("idB") UUID idB);

    @Query("SELECT r FROM Relationship r WHERE r.npcA.id = :npcId OR r.npcB.id = :npcId")
    List<Relationship> findAllByNpcId(@Param("npcId") UUID npcId);

    @Query("SELECT r FROM Relationship r WHERE r.pregnancyStartTick IS NOT NULL")
    List<Relationship> findPregnantCouples();

    @Query("""
        SELECT r
        FROM Relationship r
        WHERE
            (r.npcA.id = :npcId OR r.npcB.id = :npcId)
            AND r.relationshipType = :type
    """)
    List<Relationship> findByNpcAndType(
            @Param("npcId") UUID npcId,
            @Param("type") RelationshipType type
    );

    @Query("""
        SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
        FROM Relationship r
        WHERE
            (r.npcA.id = :npcId OR r.npcB.id = :npcId)
            AND r.relationshipType = 'SPOUSE'
    """)
    boolean isMarried(@Param("npcId") UUID npcId);

    @Query("""
        SELECT r
        FROM Relationship r
        WHERE r.relationshipType = 'SPOUSE'
          AND r.pregnancyStartTick IS NULL
    """)
    List<Relationship> findMarriedCouplesAvailableForPregnancy();

}
