package com.api.underworld.controller;

import com.api.underworld.npc.Npc;
import com.api.underworld.repository.WorldRepository;
import com.api.underworld.service.NpcGenerationService;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/npc")
@RequiredArgsConstructor
public class NpcController {

    private final NpcGenerationService npcGenerationService;
    private final WorldRepository worldRepository;

    @PostMapping("/generate")
    public ResponseEntity<List<Npc>> generateNpcs(
            @RequestParam UUID worldId,
            @RequestParam(defaultValue = "10") int quantity) {

        World world = worldRepository.findById(worldId)
                .orElseThrow(() -> new IllegalArgumentException("Mundo não encontrado: " + worldId));

        List<Npc> npcs = npcGenerationService.generateNpcs(world, quantity);
        return ResponseEntity.ok(npcs);
    }
}