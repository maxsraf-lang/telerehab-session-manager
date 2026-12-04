package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-24: {@link TherapyProtocol#getSimulatedDurationSeconds}, the total time shown as
 * "about N min" in the Protocols tab.
 */
class TherapyProtocolDurationTest {

    /** 15 reps = 15 x 3 s = 45 s. */
    private final Exercise heelRaises = Exercise.builder()
            .name("Heel raises").district(AnatomicalDistrict.LOWER_LIMB)
            .targetRepetitions(15).intensity(4).maxSafeHeartRate(120).build();
    /** 180 s. */
    private final Exercise wallSquat = Exercise.builder()
            .name("Wall squat").district(AnatomicalDistrict.LOWER_LIMB)
            .durationSeconds(180).intensity(5).maxSafeHeartRate(125).build();
    /** 1 rep = 3 s, the shortest exercise. */
    private final Exercise singleRep = Exercise.builder()
            .name("Single step").district(AnatomicalDistrict.LOWER_LIMB)
            .targetRepetitions(1).intensity(1).maxSafeHeartRate(110).build();

    /** Fake catalog: a map instead of the ExerciseCatalog. */
    private final Map<UUID, Exercise> exercises = Map.of(
            heelRaises.getId(), heelRaises, wallSquat.getId(), wallSquat,
            singleRep.getId(), singleRep);
    private final Function<UUID, Optional<Exercise>> catalog =
            id -> Optional.ofNullable(exercises.get(id));

    private TherapyProtocol protocol;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
    }

    @Test
    void emptyProtocolLastsZeroSeconds() {
        assertEquals(0, protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void shortestExerciseLastsThreeSeconds() {
        protocol.addExercise(singleRep.getId());

        assertEquals(Exercise.SECONDS_PER_REPETITION,
                protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void durationAndRepetitionExercisesAreSummed() {
        protocol.addExercise(heelRaises.getId());
        protocol.addExercise(wallSquat.getId());

        assertEquals(45 + 180, protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void sameExerciseTwiceCountsTwice() {
        protocol.addExercise(wallSquat.getId());
        protocol.addExercise(wallSquat.getId());

        assertEquals(360, protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void valuesChangedInTheProtocolAreUsed() {
        protocol.insertItem(0, new ExerciseItem(heelRaises.getId(),
                ParameterOverrides.of(null, 10, null)));
        protocol.insertItem(1, new ExerciseItem(wallSquat.getId(),
                ParameterOverrides.of(60, null, null)));

        assertEquals(10 * Exercise.SECONDS_PER_REPETITION + 60,
                protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void exerciseNotInTheCatalogCountsZero() {
        protocol.addExercise(UUID.randomUUID());
        protocol.addExercise(wallSquat.getId());

        assertEquals(180, protocol.getSimulatedDurationSeconds(catalog));
    }

    @Test
    void nullCatalogIsRejected() {
        assertEquals(TherapyProtocol.CATALOG_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> protocol.getSimulatedDurationSeconds(null)).getMessage());
    }
}