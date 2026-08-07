package com.api.underworld.controller;

import com.api.underworld.dto.WorldTickDetailedReport;
import com.api.underworld.dto.WorldTickResult;
import com.api.underworld.service.WorldTickService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/world")
@RequiredArgsConstructor
public class WorldTickController {

    private final WorldTickService worldTickService;

    @PostMapping("/{worldId}/tick")
    public ResponseEntity<WorldTickResult> advanceTick(@PathVariable UUID worldId) {
        return ResponseEntity.ok(worldTickService.advanceTick(worldId));
    }

    @PostMapping("/{worldId}/tickLog")
    public ResponseEntity<WorldTickDetailedReport> advanceTick2(@PathVariable UUID worldId) {
        return ResponseEntity.ok(worldTickService.advanceTickLog(worldId));
    }


}