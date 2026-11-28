package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class AnatomicalDistrictTest {

    @Test
    void hasFourValuesInExpectedOrder() {
        assertArrayEquals(
            new AnatomicalDistrict[] {
                AnatomicalDistrict.UPPER_LIMB,
                AnatomicalDistrict.LOWER_LIMB,
                AnatomicalDistrict.CORE,
                AnatomicalDistrict.CARDIO
            },
            AnatomicalDistrict.values());
    }

    @Test
    void displayNamesAreCorrect() {
        assertEquals("Upper Limb", AnatomicalDistrict.UPPER_LIMB.getDisplayName());
        assertEquals("Lower Limb", AnatomicalDistrict.LOWER_LIMB.getDisplayName());
        assertEquals("Core",       AnatomicalDistrict.CORE.getDisplayName());
        assertEquals("Cardio",     AnatomicalDistrict.CARDIO.getDisplayName());
    }

    @Test
    void toStringReturnsDisplayName() {
        for (AnatomicalDistrict d : AnatomicalDistrict.values()) {
            assertEquals(d.getDisplayName(), d.toString());
        }
    }
}