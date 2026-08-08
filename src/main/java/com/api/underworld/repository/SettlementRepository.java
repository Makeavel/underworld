package com.api.underworld.repository;

import com.api.underworld.enums.SettlementType;
import com.api.underworld.settlement.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SettlementRepository extends JpaRepository<Settlement, UUID> {

    List<Settlement> findByWorldId(UUID worldId);

    List<Settlement> findByWorldIdAndType(
            UUID worldId,
            SettlementType type
    );

    @Query("""
        SELECT s
        FROM Settlement s
        WHERE s.world.id = :worldId
          AND :startX < (s.startX + s.width)
          AND (:startX + :width) > s.startX
          AND :startY < (s.startY + s.height)
          AND (:startY + :height) > s.startY
    """)
    List<Settlement> findPotentialOverlaps(
            @Param("worldId") UUID worldId,
            @Param("startX") int startX,
            @Param("startY") int startY,
            @Param("width") int width,
            @Param("height") int height
    );

}