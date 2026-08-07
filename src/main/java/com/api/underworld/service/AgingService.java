package com.api.underworld.service;

import com.api.underworld.dto.AgingEvent;
import com.api.underworld.npc.Npc;
import com.api.underworld.repository.NpcRepository;
import com.api.underworld.util.SimulationConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AgingService {

    private final NpcRepository npcRepository;

    /**
     * Verifica todos os NPCs vivos do mundo e envelhece quem atingiu
     * o tick do próximo aniversário. Usa "while" para cobrir o caso
     * (raro) de múltiplos aniversários acumulados em um único avanço.
     */
    public int processAging(UUID worldId, long currentTick) {
        List<Npc> npcs = npcRepository.findAliveByWorldId(worldId);

        int agedCount = 0;

        for (Npc npc : npcs) {
            boolean hadBirthday = false;

            while (currentTick >= npc.getNextBirthdayTick()) {
                npc.setAge(npc.getAge() + 1);
                npc.setNextBirthdayTick(
                        npc.getNextBirthdayTick() + SimulationConstants.DAYS_PER_YEAR
                );
                hadBirthday = true;
            }

            if (hadBirthday) {
                npcRepository.save(npc);
                agedCount++;
            }
        }

        return agedCount;
    }

    public List<AgingEvent> processAgingLog(UUID worldId, long currentTick) {
        List<Npc> npcs = npcRepository.findAliveByWorldId(worldId);

        List<AgingEvent> events = new ArrayList<>();

        for (Npc npc : npcs) {
            boolean hadBirthday = false;

            while (currentTick >= npc.getNextBirthdayTick()) {
                npc.setAge(npc.getAge() + 1);
                npc.setNextBirthdayTick(
                        npc.getNextBirthdayTick() + SimulationConstants.DAYS_PER_YEAR
                );
                hadBirthday = true;
            }

            if (hadBirthday) {
                npcRepository.save(npc);
                events.add(new AgingEvent(npc.getId(), npc.getName(), npc.getAge()));
            }
        }

        return events;
    }
}

