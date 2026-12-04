package it.unisa.telerehab.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/** Tests of {@link CompositeFilter} (B-18, US-40, US-43). */
class CompositeFilterTest {

    /** A second filter for the AND tests; the real intensity filter comes with B-21. */
    private static final ExerciseFilter INTENSITY_AT_MOST_5 = e -> e.getIntensity() <= 5;

    private CompositeFilter composite;
    private Exercise squatLow;
    private Exercise lungeHigh;
    private Exercise pressLow;

    private static Exercise exercise(String name, AnatomicalDistrict district, int intensity) {
        return Exercise.builder()
                .name(name)
                .district(district)
                .targetRepetitions(10)
                .intensity(intensity)
                .maxSafeHeartRate(130)
                .build();
    }

    @BeforeEach
    void setUp() {
        composite = new CompositeFilter();
        squatLow = exercise("Squat", AnatomicalDistrict.LOWER_LIMB, 3);
        lungeHigh = exercise("Lunge", AnatomicalDistrict.LOWER_LIMB, 8);
        pressLow = exercise("Press", AnatomicalDistrict.UPPER_LIMB, 4);
    }

    @Test
    void withNoActiveFilterEveryExerciseIsShown() {
        assertTrue(composite.isEmpty());
        assertEquals(List.of(squatLow, lungeHigh, pressLow),
                composite.filter(List.of(squatLow, lungeHigh, pressLow)));
    }

    @Test
    void oneFilterBehavesLikeThatFilter() {
        composite.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        assertEquals(List.of(squatLow, lungeHigh),
                composite.filter(List.of(squatLow, lungeHigh, pressLow)));
    }

    @Test
    void activeFiltersAreCombinedInAnd() {
        composite.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        composite.add(INTENSITY_AT_MOST_5);
        assertTrue(composite.isShown(squatLow));
        assertFalse(composite.isShown(lungeHigh));
        assertFalse(composite.isShown(pressLow));
    }

    @Test
    void filterKeepsTheCatalogOrder() {
        composite.add(INTENSITY_AT_MOST_5);
        assertEquals(List.of(squatLow, pressLow),
                composite.filter(List.of(squatLow, lungeHigh, pressLow)));
    }

    @Test
    void removedFilterNoLongerHides() {
        DistrictFilter lowerLimb = new DistrictFilter(AnatomicalDistrict.LOWER_LIMB);
        composite.add(lowerLimb);
        composite.remove(lowerLimb);
        assertTrue(composite.isShown(pressLow));
        assertTrue(composite.isEmpty());
    }

    @Test
    void clearShowsEveryExerciseAgain() {
        composite.add(new DistrictFilter(AnatomicalDistrict.UPPER_LIMB));
        composite.add(INTENSITY_AT_MOST_5);
        composite.clear();
        assertTrue(composite.isEmpty());
        assertEquals(List.of(squatLow, lungeHigh, pressLow),
                composite.filter(List.of(squatLow, lungeHigh, pressLow)));
    }

    @Test
    void aCompositeCanContainAnotherComposite() {
        CompositeFilter inner = new CompositeFilter();
        inner.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        composite.add(inner);
        composite.add(INTENSITY_AT_MOST_5);
        assertEquals(List.of(squatLow), composite.filter(List.of(squatLow, lungeHigh, pressLow)));
    }

    @Test
    void getFiltersReturnsTheActiveFiltersAndIsUnmodifiable() {
        composite.add(INTENSITY_AT_MOST_5);
        List<ExerciseFilter> active = composite.getFilters();
        assertEquals(List.of(INTENSITY_AT_MOST_5), active);
        assertThrows(UnsupportedOperationException.class, () -> active.add(INTENSITY_AT_MOST_5));
    }

    @Test
    void addingNullIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> composite.add(null));
        assertEquals(CompositeFilter.FILTER_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void removingNullIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> composite.remove(null));
        assertEquals(CompositeFilter.FILTER_REQUIRED_MESSAGE, e.getMessage());
    }
}