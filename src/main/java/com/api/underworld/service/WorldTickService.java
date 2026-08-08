package com.api.underworld.service;

import com.api.underworld.dto.*;
import com.api.underworld.enums.WorldEventType;
import com.api.underworld.world.World;
import com.api.underworld.repository.WorldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class WorldTickService {

    private final WorldRepository worldRepository;
    private final InteractionService interactionService;
    private final MarriageService marriageService;
    private final PregnancyService pregnancyService;
    private final AgingService agingService;
    private final WorldEventRecorderService eventRecorder;
    private final MovementService movementService;

    public WorldTickResult advanceTick(UUID worldId) {
        World world = worldRepository.findByIdForUpdate(worldId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Mundo não encontrado: " + worldId
                        ));

        long previousTick = world.getCurrentTick();
        long newTick = previousTick + 1;
        /*
         * O tick é processado usando o valor atual.
         * Só incrementamos ao final, após todas as regras.
         */
        int interactions = interactionService.processInteractions(worldId, previousTick);
        int marriages = marriageService.processMarriages(previousTick);
        int pregnancies = pregnancyService.processConceptions(previousTick);
        int births = pregnancyService.processBirths(previousTick);
        // Envelhecimento é calculado já considerando o novo dia (newTick)

        int agedNpcs = agingService.processAging(worldId, newTick);
        processAging(world);

        world.setCurrentTick(previousTick + 1);
        worldRepository.save(world);

        return new WorldTickResult(
                world.getId(),
                previousTick,
                world.getCurrentTick(),
                interactions,
                marriages,
                pregnancies,
                births,
                agedNpcs

        );
    }

    private void processAging(World world) {
        /*
         * Se 1 tick = 1 dia, não é necessário alterar age
         * diariamente. O age pode representar anos completos.
         *
         * Futuramente, adicione birthTick e calcule:
         * idade = (currentTick - birthTick) / 365
         */
    }

    public WorldTickDetailedReport  advanceTickLog(UUID worldId) {
        World world = worldRepository.findByIdForUpdate(worldId)
                .orElseThrow(() -> new IllegalArgumentException("Mundo não encontrado: " + worldId));

        long previousTick = world.getCurrentTick();
        long newTick = previousTick + 1;

        List<InteractionEvent> interactions = interactionService.processInteractionsLog(worldId, previousTick);
        List<MovementEvent> movements = movementService.processMovementLog(worldId);
        List<MarriageEvent> marriages = marriageService.processMarriagesLog(previousTick);
        List<ConceptionEvent> conceptions = pregnancyService.processConceptionsLog(previousTick);
        List<BirthEvent> births = pregnancyService.processBirthsLog(previousTick);
        List<AgingEvent> agedNpcs = agingService.processAgingLog(worldId, newTick);

        // Persistindo o histórico — sempre associado ao tick que estava em processamento (previousTick)
        eventRecorder.recordAll(world, previousTick, WorldEventType.INTERACTION, interactions);
        eventRecorder.recordAll(world, previousTick, WorldEventType.MOVEMENT, movements);
        eventRecorder.recordAll(world, previousTick, WorldEventType.MARRIAGE, marriages);
        eventRecorder.recordAll(world, previousTick, WorldEventType.CONCEPTION, conceptions);
        eventRecorder.recordAll(world, previousTick, WorldEventType.BIRTH, births);
        eventRecorder.recordAll(world, previousTick, WorldEventType.AGING, agedNpcs);

        world.setCurrentTick(newTick);
        worldRepository.save(world);

        return new WorldTickDetailedReport(
                world.getId(), previousTick, newTick,
                interactions, movements , marriages, conceptions, births, agedNpcs
        );
    }


}