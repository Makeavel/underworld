package com.api.underworld.repository;

import com.api.underworld.world.World;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorldRepository extends JpaRepository<World, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT w
        FROM World w
        WHERE w.id = :id
    """)
    Optional<World> findByIdForUpdate(@Param("id") UUID id);
}