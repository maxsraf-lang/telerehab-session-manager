package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/** Tests of {@link DistrictFilter} (B-18, US-40). */
class DistrictFilterTest {

    private static Exercise exercise(AnatomicalDistrict district) {
        return Exercise.builder()
                .name("Exercise")
                .district(district)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }

    @Test
    void showsExercisesOfTheChosenDistrict() {
        DistrictFilter filter = new DistrictFilter(AnatomicalDistrict.LOWER_LIMB);
        assertTrue(filter.isShown(exercise(AnatomicalDistrict.LOWER_LIMB)));
    }

    @Test
    void hidesExercisesOfEveryOtherDistrict() {
        DistrictFilter filter = new DistrictFilter(AnatomicalDistrict.LOWER_LIMB);
        assertFalse(filter.isShown(exercise(AnatomicalDistrict.UPPER_LIMB)));
        assertFalse(filter.isShown(exercise(AnatomicalDistrict.CORE)));
        assertFalse(filter.isShown(exercise(AnatomicalDistrict.CARDIO)));
    }

    @Test
    void keepsTheChosenDistrict() {
        assertEquals(AnatomicalDistrict.CORE, new DistrictFilter(AnatomicalDistrict.CORE).getDistrict());
    }

    @Test
    void nullDistrictIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new DistrictFilter(null));
        assertEquals(DistrictFilter.DISTRICT_REQUIRED_MESSAGE, e.getMessage());
    }
}