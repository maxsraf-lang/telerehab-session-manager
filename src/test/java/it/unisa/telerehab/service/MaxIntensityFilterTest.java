package it.unisa.telerehab.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/** Tests of {@link MaxIntensityFilter} (B-21, US-42): at the cap, below and above it. */
class MaxIntensityFilterTest {

    private static final int CAP = 6;

    private static Exercise exercise(String name, AnatomicalDistrict district, int intensity) {
        return Exercise.builder()
                .name(name)
                .district(district)
                .targetRepetitions(10)
                .intensity(intensity)
                .maxSafeHeartRate(130)
                .build();
    }

    @Test
    void exerciseAtTheCapIsShown() {
        assertTrue(new MaxIntensityFilter(CAP)
                .isShown(exercise("At cap", AnatomicalDistrict.CORE, CAP)));
    }

    @Test
    void exerciseAboveTheCapIsHidden() {
        assertFalse(new MaxIntensityFilter(CAP)
                .isShown(exercise("Cap + 1", AnatomicalDistrict.CORE, CAP + 1)));
    }

    @Test
    void exerciseBelowTheCapIsShown() {
        assertTrue(new MaxIntensityFilter(CAP)
                .isShown(exercise("Cap - 1", AnatomicalDistrict.CORE, CAP - 1)));
    }

    @Test
    void capAtTheMinimumShowsOnlyMinimumIntensity() {
        MaxIntensityFilter filter = new MaxIntensityFilter(Exercise.MIN_INTENSITY);
        assertTrue(filter.isShown(
                exercise("Zero", AnatomicalDistrict.CORE, Exercise.MIN_INTENSITY)));
        assertFalse(filter.isShown(
                exercise("One", AnatomicalDistrict.CORE, Exercise.MIN_INTENSITY + 1)));
    }

    @Test
    void capAtTheMaximumShowsEveryExercise() {
        MaxIntensityFilter filter = new MaxIntensityFilter(Exercise.MAX_INTENSITY);
        assertTrue(filter.isShown(
                exercise("Ten", AnatomicalDistrict.CORE, Exercise.MAX_INTENSITY)));
    }

    @Test
    void filterKeepsTheCatalogOrder() {
        Exercise easy = exercise("Easy", AnatomicalDistrict.CORE, 2);
        Exercise hard = exercise("Hard", AnatomicalDistrict.CORE, 9);
        Exercise medium = exercise("Medium", AnatomicalDistrict.CORE, CAP);
        assertEquals(List.of(easy, medium),
                new MaxIntensityFilter(CAP).filter(List.of(easy, hard, medium)));
    }

    @Test
    void combinedInAndWithTheDistrictFilter() {
        Exercise squatEasy = exercise("Squat", AnatomicalDistrict.LOWER_LIMB, 3);
        Exercise lungeHard = exercise("Lunge", AnatomicalDistrict.LOWER_LIMB, 8);
        Exercise pressEasy = exercise("Press", AnatomicalDistrict.UPPER_LIMB, 3);
        CompositeFilter composite = new CompositeFilter();
        composite.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        composite.add(new MaxIntensityFilter(CAP));
        assertEquals(List.of(squatEasy),
                composite.filter(List.of(squatEasy, lungeHard, pressEasy)));
    }

    @Test
    void keepsTheCap() {
        assertEquals(CAP, new MaxIntensityFilter(CAP).getMaxIntensity());
    }

    @Test
    void capBelowTheMinimumIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new MaxIntensityFilter(Exercise.MIN_INTENSITY - 1));
        assertEquals(MaxIntensityFilter.MAX_INTENSITY_RANGE_MESSAGE, e.getMessage());
    }

    @Test
    void capAboveTheMaximumIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new MaxIntensityFilter(Exercise.MAX_INTENSITY + 1));
        assertEquals(MaxIntensityFilter.MAX_INTENSITY_RANGE_MESSAGE, e.getMessage());
    }
}