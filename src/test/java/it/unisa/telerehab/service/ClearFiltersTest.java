package it.unisa.telerehab.service;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;

/**
 * Tests of "Clear filters" (B-22, US-43): with the real filters of the filter bar active
 * (district B-19, excluded tags B-20, maximum intensity B-21), clearing the
 * {@link CompositeFilter} shows the whole catalog again, in catalog order.
 */
class ClearFiltersTest {

    private CompositeFilter filters;
    private Exercise squat;
    private Exercise press;
    private Exercise lunge;
    private List<Exercise> catalog;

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
        squat = exercise("Squat", AnatomicalDistrict.LOWER_LIMB, 3).toBuilder()
                .tags(EnumSet.of(ClinicalTag.SEATED_ONLY))
                .build();
        press = exercise("Press", AnatomicalDistrict.UPPER_LIMB, 4);
        lunge = exercise("Lunge", AnatomicalDistrict.LOWER_LIMB, 8);
        catalog = List.of(squat, press, lunge);
        filters = new CompositeFilter();
        filters.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        filters.add(new ExcludeTagsFilter(EnumSet.of(ClinicalTag.SEATED_ONLY)));
        filters.add(new MaxIntensityFilter(6));
    }

    @Test
    void withTheThreeFiltersActiveNoExerciseIsShown() {
        assertEquals(List.of(), filters.filter(catalog));
    }

    @Test
    void clearShowsTheWholeCatalogInCatalogOrder() {
        filters.clear();
        assertEquals(catalog, filters.filter(catalog));
    }

    @Test
    void clearLeavesNoActiveFilter() {
        filters.clear();
        assertTrue(filters.isEmpty());
        assertTrue(filters.getFilters().isEmpty());
    }

    @Test
    void clearWithNoActiveFilterChangesNothing() {
        CompositeFilter empty = new CompositeFilter();
        empty.clear();
        assertTrue(empty.isEmpty());
        assertEquals(catalog, empty.filter(catalog));
    }

    @Test
    void afterClearANewFilterWorksAlone() {
        filters.clear();
        filters.add(new MaxIntensityFilter(4));
        assertEquals(List.of(squat, press), filters.filter(catalog));
    }
}