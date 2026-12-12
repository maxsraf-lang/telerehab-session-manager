package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-29: {@link TherapyModule}, the composite of the protocol items (US-51, D-20, D-41).
 */
class TherapyModuleTest {

    /** 10 reps = 10 x 3 s = 30 s. */
    private final Exercise armCircles = Exercise.builder()
            .name("Arm circles").district(AnatomicalDistrict.UPPER_LIMB)
            .targetRepetitions(10).intensity(2).maxSafeHeartRate(115).build();
    /** 60 s. */
    private final Exercise marching = Exercise.builder()
            .name("Marching on the spot").district(AnatomicalDistrict.LOWER_LIMB)
            .durationSeconds(60).intensity(3).maxSafeHeartRate(120).build();

    /** Fake catalog: a map instead of the ExerciseCatalog. */
    private final Map<UUID, Exercise> exercises = Map.of(
            armCircles.getId(), armCircles, marching.getId(), marching);
    private final Function<UUID, Optional<Exercise>> catalog =
            id -> Optional.ofNullable(exercises.get(id));

    private final ExerciseItem first = new ExerciseItem(armCircles.getId());
    private final ExerciseItem second = new ExerciseItem(marching.getId());

    @Test
    void keepsNameAndExercisesInOrder() {
        TherapyModule module = new TherapyModule("Warm-up Routine", List.of(first, second));

        assertEquals("Warm-up Routine", module.getName());
        assertEquals(List.of(first, second), module.getExercises());
    }

    @Test
    void nameIsTrimmed() {
        assertEquals("Warm-up", new TherapyModule("  Warm-up ", List.of(first, second)).getName());
    }

    @Test
    void blankOrNullNameIsRejected() {
        for (String name : Arrays.asList(null, "", "   ")) {
            assertEquals(TherapyModule.NAME_REQUIRED_MESSAGE,
                    assertThrows(IllegalArgumentException.class,
                            () -> new TherapyModule(name, List.of(first, second))).getMessage());
        }
    }

    @Test
    void nullListIsRejected() {
        assertEquals(TherapyModule.EXERCISES_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new TherapyModule("Warm-up", null)).getMessage());
    }

    @Test
    void oneExerciseIsTooFew() {
        assertEquals(TherapyModule.TOO_FEW_EXERCISES_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new TherapyModule("Warm-up", List.of(first))).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> new TherapyModule("Warm-up", List.of()));
    }

    @Test
    void twoExercisesAreEnough() {
        assertEquals(TherapyModule.MIN_EXERCISES,
                new TherapyModule("Warm-up", List.of(first, second)).getExercises().size());
    }

    @Test
    void nullExerciseIsRejected() {
        assertEquals(TherapyModule.EXERCISE_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new TherapyModule("Warm-up", Arrays.asList(first, null)))
                        .getMessage());
    }

    @Test
    void laterChangesToTheCallerListDoNotChangeTheModule() {
        List<ExerciseItem> list = new ArrayList<>(List.of(first, second));
        TherapyModule module = new TherapyModule("Warm-up", list);

        list.add(new ExerciseItem(armCircles.getId()));

        assertEquals(2, module.getExercises().size());
        assertThrows(UnsupportedOperationException.class,
                () -> module.getExercises().add(first));
    }

    @Test
    void sameExerciseTwiceIsAllowed() {
        ExerciseItem again = new ExerciseItem(armCircles.getId());
        TherapyModule module = new TherapyModule("Arms", List.of(first, again));

        assertEquals(List.of(armCircles.getId(), armCircles.getId()), module.getExerciseIds());
    }

    @Test
    void exerciseIdsAreThoseOfTheChildrenInOrder() {
        TherapyModule module = new TherapyModule("Warm-up", List.of(second, first));

        assertEquals(List.of(marching.getId(), armCircles.getId()), module.getExerciseIds());
    }

    @Test
    void durationIsTheSumOfTheChildren() {
        TherapyModule module = new TherapyModule("Warm-up", List.of(first, second));

        assertEquals(10 * Exercise.SECONDS_PER_REPETITION + 60,
                module.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void valuesChangedInTheProtocolAreKeptInsideTheModule() {
        ExerciseItem shorter = new ExerciseItem(marching.getId(),
                ParameterOverrides.of(30, null, null));
        TherapyModule module = new TherapyModule("Warm-up", List.of(first, shorter));

        assertEquals(30 + 30, module.getSimulatedDurationSeconds(catalog));
        assertEquals(30, module.getEffectiveExercises(catalog).get(1).getDurationSeconds());
    }

    @Test
    void effectiveExercisesSkipTheOnesMissingFromTheCatalog() {
        ExerciseItem missing = new ExerciseItem(UUID.randomUUID());
        TherapyModule module = new TherapyModule("Warm-up", List.of(first, missing));

        assertEquals(List.of(armCircles), module.getEffectiveExercises(catalog));
        assertEquals(30, module.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void protocolCountsTheModuleAsOneItem() {
        TherapyProtocol protocol =
                new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(marching.getId());
        protocol.insertItem(0, new TherapyModule("Warm-up", List.of(first, second)));

        assertEquals(2, protocol.getItems().size());
        assertEquals(List.of(armCircles.getId(), marching.getId(), marching.getId()),
                protocol.getExerciseIds());
        assertEquals(30 + 60 + 60, protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void twoEqualModulesAreDistinctItems() {
        TherapyModule a = new TherapyModule("Warm-up", List.of(first, second));
        TherapyModule b = new TherapyModule("Warm-up", List.of(first, second));

        assertNotSame(a, b);
        assertEquals(false, a.equals(b));
    }
}