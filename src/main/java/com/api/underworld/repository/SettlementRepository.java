package com.api.underworld.repository;

import com.api.underworld.enums.SettlementType;
import com.api.underworld.settlement.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SettlementRepository extends JpaRepository<Settlement, UUID> {

    List<Settlement> findByWorldId(UUID worldId);

    List<Settlement> findByWorldIdAndType(
            UUID worldId,
            SettlementType type
    );
}