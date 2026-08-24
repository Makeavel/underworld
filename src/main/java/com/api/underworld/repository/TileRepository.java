package com.api.underworld.repository;

import com.api.underworld.world.Tile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TileRepository extends JpaRepository<Tile, UUID> {

    List<Tile> findByWorldId(UUID worldId);
    List<Tile> findByRegionId(UUID regionId);
    //Tile findByWorldIdAndXAndY(UUID worldId, int x, int y);
    Optional<Tile> findByWorldIdAndXAndY(UUID worldId, int x, int y);
}
