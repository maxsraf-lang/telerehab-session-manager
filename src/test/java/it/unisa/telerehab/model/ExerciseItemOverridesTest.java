package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-25 (US-27, D-05): {@link ParameterOverrides}, {@link ExerciseItem#withOverrides}
 * and {@link ExerciseItem#resolve}.
 */
class ExerciseItemOverridesTest {

    /** Repetition-based catalog exercise: 15 reps, intensity 4, max safe HR 120. */
    private final Exercise heelRaises = Exercise.builder()
            .name("Heel raises").district(AnatomicalDistrict.LOWER_LIMB)
            .targetRepetitions(15).intensity(4).maxSafeHeartRate(120).build();
    /** Duration-based catalog exercise: 180 s, intensity 5, max safe HR 125. */
    private final Exercise wallSquat = Exercise.builder()
            .name("Wall squat").district(AnatomicalDistrict.LOWER_LIMB)
            .durationSeconds(180).intensity(5).maxSafeHeartRate(125).build();

    private void assertRejected(String message, Integer duration, Integer reps, Integer intensity) {
        assertEquals(message, assertThrows(IllegalArgumentException.class,
                () -> ParameterOverrides.of(duration, reps, intensity)).getMessage());
    }

    // ===================== ParameterOverrides: valid values =====================

    @Test
    void noneHasNoValue() {
        ParameterOverrides none = ParameterOverrides.none();

        assertTrue(none.isNone());
        assertEquals(Optional.empty(), none.getDurationSeconds());
        assertEquals(Optional.empty(), none.getTargetRepetitions());
        assertEquals(Optional.empty(), none.getIntensity());
    }

    @Test
    void allNullValuesGiveNone() {
        assertSame(ParameterOverrides.none(), ParameterOverrides.of(null, null, null));
    }

    @Test
    void boundaryValuesAreAccepted() {
        assertEquals(Optional.of(1), ParameterOverrides.of(1, null, null).getDurationSeconds());
        assertEquals(Optional.of(1), ParameterOverrides.of(null, 1, null).getTargetRepetitions());
        assertEquals(Optional.of(Exercise.MIN_INTENSITY),
                ParameterOverrides.of(null, null, Exercise.MIN_INTENSITY).getIntensity());
        assertEquals(Optional.of(Exercise.MAX_INTENSITY),
                ParameterOverrides.of(null, null, Exercise.MAX_INTENSITY).getIntensity());
    }

    // ===================== ParameterOverrides: rejected values (same messages as Exercise) ======

    @Test
    void durationZeroIsRejected() {
        assertRejected(Exercise.DURATION_NOT_POSITIVE_MESSAGE, 0, null, null);
    }

    @Test
    void repetitionsZeroIsRejected() {
        assertRejected(Exercise.REPETITIONS_NOT_POSITIVE_MESSAGE, null, 0, null);
    }

    @Test
    void intensityOutOfRangeIsRejected() {
        assertRejected(Exercise.INTENSITY_RANGE_MESSAGE, null, null, Exercise.MIN_INTENSITY - 1);
        assertRejected(Exercise.INTENSITY_RANGE_MESSAGE, null, null, Exercise.MAX_INTENSITY + 1);
    }

    @Test
    void durationAndRepetitionsTogetherAreRejected() {
        assertRejected(Exercise.BOTH_AMOUNTS_MESSAGE, 60, 10, null);
    }

    // ===================== ParameterOverrides: compared by value =====================

    @Test
    void sameValuesAreEqual() {
        assertEquals(ParameterOverrides.of(null, 10, 6), ParameterOverrides.of(null, 10, 6));
        assertEquals(ParameterOverrides.of(null, 10, 6).hashCode(),
                ParameterOverrides.of(null, 10, 6).hashCode());
        assertNotEquals(ParameterOverrides.of(null, 10, 6), ParameterOverrides.of(null, 10, 7));
    }

    // ===================== ExerciseItem.withOverrides =====================

    @Test
    void newItemFollowsTheCatalog() {
        assertTrue(new ExerciseItem(heelRaises.getId()).getOverrides().isNone());
    }

    @Test
    void withOverridesReturnsANewItemAndKeepsTheOldOne() {
        ExerciseItem item = new ExerciseItem(heelRaises.getId());
        ParameterOverrides overrides = ParameterOverrides.of(null, 10, null);

        ExerciseItem edited = item.withOverrides(overrides);

        assertNotSame(item, edited);
        assertEquals(item.getExerciseId(), edited.getExerciseId());
        assertEquals(overrides, edited.getOverrides());
        assertTrue(item.getOverrides().isNone());
    }

    @Test
    void nullOverridesAreRejected() {
        ExerciseItem item = new ExerciseItem(heelRaises.getId());

        assertEquals(ExerciseItem.OVERRIDES_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> item.withOverrides(null)).getMessage());
    }

    // ===================== ExerciseItem.resolve =====================

    @Test
    void withoutOverridesTheCatalogExerciseIsReturned() {
        assertSame(heelRaises, new ExerciseItem(heelRaises.getId()).resolve(heelRaises));
    }

    @Test
    void repetitionsAndIntensityAreOverridden() {
        Exercise effective = new ExerciseItem(heelRaises.getId(), ParameterOverrides.of(null, 10, 6))
                .resolve(heelRaises);

        assertEquals(10, effective.getTargetRepetitions());
        assertEquals(6, effective.getIntensity());
    }

    @Test
    void durationIsOverridden() {
        Exercise effective = new ExerciseItem(wallSquat.getId(), ParameterOverrides.of(120, null, null))
                .resolve(wallSquat);

        assertEquals(120, effective.getDurationSeconds());
        assertEquals(5, effective.getIntensity()); // not overridden: from the catalog
    }

    @Test
    void nameDistrictMaxHrAndIdAlwaysComeFromTheCatalog() {
        Exercise effective = new ExerciseItem(heelRaises.getId(), ParameterOverrides.of(null, 10, 9))
                .resolve(heelRaises);

        assertEquals(heelRaises.getId(), effective.getId());
        assertEquals("Heel raises", effective.getName());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, effective.getDistrict());
        assertEquals(120, effective.getMaxSafeHeartRate());
    }

    @Test
    void overrideOfTheOtherKindIsIgnored() {
        Exercise effective = new ExerciseItem(heelRaises.getId(), ParameterOverrides.of(90, null, null))
                .resolve(heelRaises);

        assertEquals(15, effective.getTargetRepetitions());
        assertNull(effective.getDurationSeconds());
    }

    @Test
    void catalogValuesNotOverriddenAreFollowedAfterAnEditInTheCatalog() {
        ExerciseItem item = new ExerciseItem(heelRaises.getId(), ParameterOverrides.of(null, null, 6));
        Exercise editedInCatalog = heelRaises.toBuilder().targetRepetitions(20).build();

        Exercise effective = item.resolve(editedInCatalog);

        assertEquals(20, effective.getTargetRepetitions());
        assertEquals(6, effective.getIntensity());
    }

    @Test
    void theCatalogExerciseIsNotChanged() {
        new ExerciseItem(heelRaises.getId(), ParameterOverrides.of(null, 10, 6)).resolve(heelRaises);

        assertEquals(15, heelRaises.getTargetRepetitions());
        assertEquals(4, heelRaises.getIntensity());
    }

    @Test
    void anotherExerciseIsRejected() {
        ExerciseItem item = new ExerciseItem(heelRaises.getId());

        assertThrows(IllegalArgumentException.class, () -> item.resolve(wallSquat));
        assertEquals(ExerciseItem.CATALOG_EXERCISE_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> item.resolve(null)).getMessage());
        assertFalse(item.getOverrides().getIntensity().isPresent());
    }
}