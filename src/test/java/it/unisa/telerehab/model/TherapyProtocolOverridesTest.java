package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-26 (US-27): {@link TherapyProtocol#getOverrides},
 * {@link TherapyProtocol#setOverrides} and the effective exercises of an item ({@link ProtocolItem#getEffectiveExercises}, C-27).
 */
class TherapyProtocolOverridesTest {

    private final Exercise heelRaises = Exercise.builder()
            .name("Heel raises").district(AnatomicalDistrict.LOWER_LIMB)
            .targetRepetitions(15).intensity(4).maxSafeHeartRate(120).build();
    private final Exercise wallSquat = Exercise.builder()
            .name("Wall squat").district(AnatomicalDistrict.LOWER_LIMB)
            .durationSeconds(180).intensity(5).maxSafeHeartRate(125).build();
    private final Map<UUID, Exercise> exercises =
            Map.of(heelRaises.getId(), heelRaises, wallSquat.getId(), wallSquat);
    private final Function<UUID, Optional<Exercise>> catalog =
            id -> Optional.ofNullable(exercises.get(id));

    private TherapyProtocol protocol;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(heelRaises.getId());
        protocol.addExercise(wallSquat.getId());
    }

    // --- getOverrides / setOverrides ---
    @Test
    void newItemFollowsTheCatalog() {
        assertTrue(protocol.getOverrides(0).isNone());
    }

    @Test
    void setOverridesChangesOnlyThatItem() {
        ParameterOverrides tenReps = ParameterOverrides.of(null, 10, 6);

        protocol.setOverrides(0, tenReps);

        assertEquals(tenReps, protocol.getOverrides(0));
        assertTrue(protocol.getOverrides(1).isNone());
        assertEquals(List.of(heelRaises.getId(), wallSquat.getId()), protocol.getExerciseIds());
    }

    @Test
    void noneRestoresTheCatalogValues() {
        protocol.setOverrides(1, ParameterOverrides.of(60, null, null));

        protocol.setOverrides(1, ParameterOverrides.none());

        assertTrue(protocol.getOverrides(1).isNone());
    }

    @Test
    void theCatalogExerciseIsNotChanged() {
        protocol.setOverrides(0, ParameterOverrides.of(null, 10, 6));

        assertEquals(15, heelRaises.getTargetRepetitions());
        assertEquals(4, heelRaises.getIntensity());
    }

    @Test
    void sameExerciseInAnotherProtocolIsNotChanged() {
        TherapyProtocol other = new TherapyProtocol("Other", ClinicalProfileType.ATHLETIC);
        other.addExercise(heelRaises.getId());

        protocol.setOverrides(0, ParameterOverrides.of(null, 10, 6));

        assertTrue(other.getOverrides(0).isNone());
    }

    @Test
    void invalidPositionsAreRejected() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> protocol.setOverrides(2, ParameterOverrides.none()));
        assertThrows(IndexOutOfBoundsException.class,
                () -> protocol.setOverrides(-1, ParameterOverrides.none()));
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.getOverrides(2));
    }

    @Test
    void nullOverridesAreRejected() {
        assertEquals(TherapyProtocol.OVERRIDES_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> protocol.setOverrides(0, null)).getMessage());
        assertTrue(protocol.getOverrides(0).isNone());
    }

    // --- effective exercises (what the Protocols tab shows) ---
    @Test
    void effectiveExerciseUsesTheValuesOfTheProtocol() {
        protocol.setOverrides(0, ParameterOverrides.of(null, 10, 6));

        Exercise effective = protocol.getItem(0).getEffectiveExercises(catalog).get(0);

        assertEquals(10, effective.getTargetRepetitions());
        assertEquals(6, effective.getIntensity());
    }

    @Test
    void withoutOverridesTheEffectiveExerciseIsTheCatalogOne() {
        assertSame(wallSquat, protocol.getItem(1).getEffectiveExercises(catalog).get(0));
    }

    @Test
    void exerciseMissingFromTheCatalogGivesNoEffectiveExercise() {
        protocol.addExercise(UUID.randomUUID());

        assertEquals(List.of(), protocol.getItem(2).getEffectiveExercises(catalog));
    }

    @Test
    void totalTimeFollowsTheEditedValues() {
        protocol.setOverrides(0, ParameterOverrides.of(null, 10, null));

        assertEquals(10 * Exercise.SECONDS_PER_REPETITION + 180,
                protocol.getSimulatedDurationSeconds(catalog));
    }
}