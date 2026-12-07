package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.HypertensiveProfile;

/** Tests of the text of a clinical profile in a ChoiceBox (D-13). */
class ClinicalProfileConverterTest {

    private final ClinicalProfileConverter converter = new ClinicalProfileConverter();

    @Test
    void profileIsShownWithItsName() {
        assertEquals("CARDIAC_REHAB", converter.toString(ClinicalProfileType.CARDIAC_REHAB));
    }

    @Test
    void profileAddedLaterIsShownWithItsName() {
        HypertensiveProfile hypertensive = new HypertensiveProfile();
        assertEquals(hypertensive.name(), converter.toString(hypertensive));
    }

    @Test
    void noProfileIsShownAsEmptyText() {
        assertEquals(ClinicalProfileConverter.NO_PROFILE, converter.toString(null));
    }

    @Test
    void textIsNeverConvertedBack() {
        assertNull(converter.fromString("CARDIAC_REHAB"));
    }
}
