package com.api.underworld.repository;

import com.api.underworld.npc.NpcAttributes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NpcAttributesRepository extends JpaRepository<NpcAttributes, UUID> {

    Optional<NpcAttributes> findByNpcId(UUID npcId);
}