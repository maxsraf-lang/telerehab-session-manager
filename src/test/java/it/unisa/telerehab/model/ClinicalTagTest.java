package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class ClinicalTagTest {

    @Test
    void hasFiveValuesInExpectedOrder() {
        assertArrayEquals(
                new ClinicalTag[] {
                    ClinicalTag.CARDIO_SAFE,
                    ClinicalTag.SEATED_ONLY,
                    ClinicalTag.POST_OP,
                    ClinicalTag.LOW_IMPACT,
                    ClinicalTag.HIGH_FALL_RISK
                },
                ClinicalTag.values());
    }

    @Test
    void displayNamesAreCorrect() {
        assertEquals("Cardio-Safe", ClinicalTag.CARDIO_SAFE.getDisplayName());
        assertEquals("Seated-Only", ClinicalTag.SEATED_ONLY.getDisplayName());
        assertEquals("Post-Op", ClinicalTag.POST_OP.getDisplayName());
        assertEquals("Low-Impact", ClinicalTag.LOW_IMPACT.getDisplayName());
        assertEquals("High-Fall-Risk", ClinicalTag.HIGH_FALL_RISK.getDisplayName());
    }

    @Test
    void toStringReturnsDisplayName() {
        for (ClinicalTag tag : ClinicalTag.values()) {
            assertEquals(tag.getDisplayName(), tag.toString());
        }
    }
}