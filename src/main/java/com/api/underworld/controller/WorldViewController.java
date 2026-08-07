package com.api.underworld.controller;

import com.api.underworld.dto.MapTileDTO;
import com.api.underworld.dto.NpcDetailDTO;
import com.api.underworld.dto.NpcSummaryDTO;
import com.api.underworld.service.WorldViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/world/{worldId}")
@RequiredArgsConstructor
public class WorldViewController {

    private final WorldViewService worldViewService;

    /**
     * Lista todos os NPCs de um mundo (visão resumida).
     */
    @GetMapping("/npcs")
    public ResponseEntity<List<NpcSummaryDTO>> listNpcs(@PathVariable UUID worldId) {
        return ResponseEntity.ok(worldViewService.listNpcs(worldId));
    }

    /**
     * Mapa completo com os NPCs posicionados em cada tile (podendo haver mais de um por célula).
     */
    @GetMapping("/map-npcs")
    public ResponseEntity<List<MapTileDTO>> getMapWithNpcs(@PathVariable UUID worldId) {
        return ResponseEntity.ok(worldViewService.getWorldMapWithNpcs(worldId));
    }

    /**
     * Detalhes completos de um NPC: localização, família, filhos, bens e relacionamentos.
     */
    @GetMapping("/npcs/{npcId}")
    public ResponseEntity<NpcDetailDTO> getNpcDetail(
            @PathVariable UUID worldId,
            @PathVariable UUID npcId) {
        return ResponseEntity.ok(worldViewService.getNpcDetail(npcId));
    }
}