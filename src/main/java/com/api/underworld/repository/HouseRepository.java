package com.api.underworld.repository;

import com.api.underworld.settlement.House;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseRepository extends JpaRepository<House, UUID> {

    List<House> findByWorldId(UUID worldId);

    List<House> findBySettlementId(UUID settlementId);

    Optional<House> findByWorldIdAndPositionXAndPositionY(
            UUID worldId,
            int positionX,
            int positionY
    );

    @Query("""
        SELECT h
        FROM House h
        WHERE h.world.id = :worldId
          AND h.family IS NULL
        ORDER BY h.id
    """)
    List<House> findAvailableHouses(
            @Param("worldId") UUID worldId
    );

    @Query("""
        SELECT h
        FROM House h
        WHERE h.settlement.id = :settlementId
          AND h.family IS NULL
        ORDER BY h.id
    """)
    List<House> findAvailableHousesBySettlement(
            @Param("settlementId") UUID settlementId
    );
}