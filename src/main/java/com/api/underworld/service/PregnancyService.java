package com.api.underworld.service;

import com.api.underworld.dto.BirthEvent;
import com.api.underworld.dto.ConceptionEvent;
import com.api.underworld.enums.FamilyRole;
import com.api.underworld.enums.NpcStatus;
import com.api.underworld.enums.Sex;
import com.api.underworld.npc.Family;
import com.api.underworld.npc.FamilyMember;
import com.api.underworld.npc.Npc;
import com.api.underworld.npc.Relationship;
import com.api.underworld.repository.FamilyMemberRepository;
import com.api.underworld.repository.NpcRepository;
import com.api.underworld.repository.RelationshipRepository;
import com.api.underworld.util.SimulationConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class PregnancyService {

    private final RelationshipRepository relationshipRepository;
    private final NpcRepository npcRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final MarriageService marriageService;

    private static final Random RANDOM = new Random();
    private static final double CONCEPTION_CHANCE = 0.003; // 0,3% por tick
    private static final long GESTATION_TICKS = 270; // 9 meses ~ 270 dias

    private static final String[] CHILD_NAMES_MALE = {"Ren", "Souta", "Hiro", "Yuu"};
    private static final String[] CHILD_NAMES_FEMALE = {"Mei", "Yui", "Ai", "Sora"};

    /**
     * Roda o sorteio de concepção para todos os casais casados que ainda não estão grávidos.
     */
    public int processConceptions(long currentTick) {
        List<Relationship> couples = relationshipRepository.findMarriedCouplesAvailableForPregnancy();

        int pregnancies = 0;

        for (Relationship couple : couples) {
            Npc npcA = couple.getNpcA();
            Npc npcB = couple.getNpcB();

            if (npcA.getStatus() != NpcStatus.ALIVE ||
                    npcB.getStatus() != NpcStatus.ALIVE) {
                continue;
            }

            if (RANDOM.nextDouble() < CONCEPTION_CHANCE) {
                couple.setPregnancyStartTick(currentTick);
                relationshipRepository.save(couple);
                pregnancies++;
            }
        }

        return pregnancies;
    }

    public List<ConceptionEvent> processConceptionsLog(long currentTick) {
        List<Relationship> couples = relationshipRepository.findMarriedCouplesAvailableForPregnancy();

        List<ConceptionEvent> events = new ArrayList<>();

        for (Relationship couple : couples) {
            Npc npcA = couple.getNpcA();
            Npc npcB = couple.getNpcB();

            if (npcA.getStatus() != NpcStatus.ALIVE || npcB.getStatus() != NpcStatus.ALIVE) {
                continue;
            }

            if (RANDOM.nextDouble() < SimulationConstants.CONCEPTION_CHANCE) {
                couple.setPregnancyStartTick(currentTick);
                relationshipRepository.save(couple);

                Npc father = npcA.getSex() == Sex.MALE ? npcA : npcB;
                Npc mother = npcA.getSex() == Sex.FEMALE ? npcA : npcB;

                events.add(new ConceptionEvent(
                        mother.getId(), mother.getName(),
                        father.getId(), father.getName(),
                        currentTick,
                        currentTick + SimulationConstants.GESTATION_TICKS
                ));
            }
        }

        return events;
    }

    /**
     * Verifica gestações em andamento e realiza o nascimento quando o prazo se cumpre.
     */
    public int processBirths(long currentTick) {
        List<Relationship> pregnantCouples =
                relationshipRepository.findPregnantCouples();

        int births = 0;

        for (Relationship couple : pregnantCouples) {
            Long startTick = couple.getPregnancyStartTick();

            if (startTick == null) {
                continue;
            }

            long elapsedTicks = currentTick - startTick;

            if (elapsedTicks >= GESTATION_TICKS) {
                bornChild(couple, currentTick);

                couple.setPregnancyStartTick(null);
                relationshipRepository.save(couple);

                births++;
            }
        }

        return births;
    }

    public List<BirthEvent> processBirthsLog(long currentTick) {
        List<Relationship> pregnantCouples = relationshipRepository.findPregnantCouples();

        List<BirthEvent> events = new ArrayList<>();

        for (Relationship couple : pregnantCouples) {
            Long startTick = couple.getPregnancyStartTick();

            if (startTick == null) {
                continue;
            }

            long elapsedTicks = currentTick - startTick;

            if (elapsedTicks >= SimulationConstants.GESTATION_TICKS) {
                BirthEvent event = bornChildLog(couple, currentTick);

                couple.setPregnancyStartTick(null);
                relationshipRepository.save(couple);

                events.add(event);
            }
        }

        return events;
    }

    private void bornChild(Relationship couple, long currentTick) {
        Npc father = couple.getNpcA().getSex() == Sex.MALE ? couple.getNpcA() : couple.getNpcB();
        Npc mother = couple.getNpcA().getSex() == Sex.FEMALE ? couple.getNpcA() : couple.getNpcB();

        Sex childSex = RANDOM.nextBoolean() ? Sex.MALE : Sex.FEMALE;

        Npc child = new Npc();
        child.setName(randomChildName(childSex));
        child.setSex(childSex);
        child.setAge(0);
        child.setBirthTick(currentTick);
        child.setNextBirthdayTick(SimulationConstants.calculateNextBirthdayTick(currentTick, 0));
        child.setStatus(NpcStatus.ALIVE);
        child.setWorld(father.getWorld());

        Family family = findFamilyOfCouple(father, mother);

        if (family != null) {
            marriageService.addChild(family, child);
        } else {
            npcRepository.save(child);
        }
    }

    private BirthEvent bornChildLog(Relationship couple, long currentTick) {
        Npc father = couple.getNpcA().getSex() == Sex.MALE ? couple.getNpcA() : couple.getNpcB();
        Npc mother = couple.getNpcA().getSex() == Sex.FEMALE ? couple.getNpcA() : couple.getNpcB();

        Sex childSex = RANDOM.nextBoolean() ? Sex.MALE : Sex.FEMALE;

        Npc child = new Npc();
        child.setName(randomChildName(childSex));
        child.setSex(childSex);
        child.setAge(0);
        child.setBirthTick(currentTick);
        child.setNextBirthdayTick(SimulationConstants.calculateNextBirthdayTick(currentTick, 0));
        child.setStatus(NpcStatus.ALIVE);
        child.setWorld(father.getWorld());

        Family family = findFamilyOfCouple(father, mother);

        if (family != null) {
            marriageService.addChild(family, child);
        } else {
            npcRepository.save(child);
        }

        return new BirthEvent(
                child.getId(), child.getName(), child.getSex().name(),
                father.getId(), father.getName(),
                mother.getId(), mother.getName(),
                family != null ? family.getId() : null
        );
    }

    private Family findFamilyOfCouple(Npc father, Npc mother) {
        List<FamilyMember> fatherMemberships = familyMemberRepository.findByNpcId(father.getId());

        return fatherMemberships.stream()
                .filter(fm -> fm.getRole() == FamilyRole.FATHER)
                .map(FamilyMember::getFamily)
                .filter(family -> family.getMother() != null && family.getMother().getId().equals(mother.getId()))
                .findFirst()
                .orElse(null);
    }

    private String randomChildName(Sex sex) {
        String[] pool = sex == Sex.MALE ? CHILD_NAMES_MALE : CHILD_NAMES_FEMALE;
        return pool[RANDOM.nextInt(pool.length)];
    }
}