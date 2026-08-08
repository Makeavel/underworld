package com.api.underworld.service;

import com.api.underworld.enums.WorldEventType;
import com.api.underworld.event.WorldEvent;
import com.api.underworld.repository.WorldEventRepository;
import com.api.underworld.world.World;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorldEventRecorderService {

    private final WorldEventRepository worldEventRepository;
    private final ObjectMapper objectMapper;

    @SneakyThrows
    public <T> void recordAll(World world, long tick, WorldEventType type, List<T> events) {
        for (T event : events) {
            WorldEvent worldEvent = new WorldEvent();
            worldEvent.setWorld(world);
            worldEvent.setTick(tick);
            worldEvent.setEventType(type);
           // worldEvent.setPayload(objectMapper.writeValueAsString(event));
            worldEventRepository.save(worldEvent);
        }
    }
}