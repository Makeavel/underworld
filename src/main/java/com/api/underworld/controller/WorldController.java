package com.api.underworld.controller;


import com.api.underworld.dto.GenerateWorldRequest;
import com.api.underworld.repository.TileRepository;
import com.api.underworld.repository.WorldRepository;
import com.api.underworld.service.WorldGenerationService;
import com.api.underworld.world.Tile;
import com.api.underworld.world.World;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/world")
@RequiredArgsConstructor
public class WorldController {

    private final WorldGenerationService worldGenerationService;
    private final WorldRepository worldRepository;
    private final TileRepository tileRepository;

   /* @PostMapping
    public ResponseEntity<World> createWorld(
            @RequestParam String name,
            @RequestParam(defaultValue = "50") int width,
            @RequestParam(defaultValue = "50") int height) {

        World world = worldGenerationService.generateWorld(name, width, height);
        return ResponseEntity.ok(world);
    }
*/
    @PostMapping("/")
    public ResponseEntity<World> generateWorld(
            @RequestBody GenerateWorldRequest request
    ) {
        World world = worldGenerationService.generateWorld(
                request.name(),
                request.width(),
                request.height(),
                request.seed(),
                request.riverCount(),
                request.villageCount(),
                request.capitalCount()
        );

        return ResponseEntity.ok(world);
    }

   /*  Criar cidade manualmente
   @PostMapping("/{worldId}/settlements")
    public ResponseEntity<Settlement> createSettlement(
            @PathVariable UUID worldId,
            @RequestBody CreateSettlementRequest request) {
        // chama settlementService.createSettlement(...)
    }*/

    @GetMapping("/{worldId}")
    public ResponseEntity<World> getWorld(@PathVariable UUID worldId) {
        World world = worldRepository.findById(worldId).get();
        //Optional<World> world = worldRepository.findById(worldId); //sa bosta aqui findById...
        if (world == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(world);
    }

    @GetMapping("/{worldId}/tiles")
    public ResponseEntity<List<Tile>> getTiles(@PathVariable UUID worldId) {
        return ResponseEntity.ok(tileRepository.findByWorldId(worldId));
    }

    /**
     * Retorna a matriz do mundo já formatada em linhas/colunas,
     * útil para debug visual (ex: imprimir no console ou consumir no front).
     */
    @GetMapping("/{worldId}/map")
    public ResponseEntity<String[][]> getWorldMap(@PathVariable UUID worldId) {
        World world = worldRepository.findById(worldId).get();
        if (world == null) {
            return ResponseEntity.notFound().build();
        }

        List<Tile> tiles = tileRepository.findByWorldId(worldId);
        String[][] matrix = new String[world.getHeight()][world.getWidth()];

        for (Tile tile : tiles) {
            matrix[tile.getY()][tile.getX()] = tile.getTerrainType().name();
        }

        return ResponseEntity.ok(matrix);
    }
}
