package com.api.underworld.repository;

import com.api.underworld.npc.FamilyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, UUID> {
    List<FamilyMember> findByFamilyId(UUID familyId);
    List<FamilyMember> findByNpcId(UUID npcId);
}