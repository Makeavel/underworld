package com.api.underworld.repository;

import com.api.underworld.world.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RegionRepository extends JpaRepository<Region, UUID> {

    List<Region> findByWorldId(Long worldId);
}