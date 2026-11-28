package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.TherapyProtocol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProtocolServiceTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;
    private static final ClinicalProfile OTHER_PROFILE = ClinicalProfileType.ATHLETIC;
    private static final String EXISTING_NAME = "Cardio";

    private ProtocolService service;

    /** Each test starts from a service that already contains the protocol "Cardio". */
    @BeforeEach
    void setUp() {
        service = new ProtocolService();
        service.create(EXISTING_NAME, PROFILE);
    }

    private void assertDuplicate(String name, ClinicalProfile profile) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create(name, profile));
        assertEquals(ProtocolService.DUPLICATE_NAME_MESSAGE + name.trim(), ex.getMessage());
    }

    // --- valid creation ---
    @Test
    void createReturnsProtocolWithGivenData() {
        TherapyProtocol p = service.create("Pulmonary week 1", PROFILE);
        assertEquals("Pulmonary week 1", p.getName());
        assertSame(PROFILE, p.getTargetProfile());
    }

    @Test
    void similarButDifferentNameIsAccepted() {
        assertEquals("Cardio 2", service.create("Cardio 2", PROFILE).getName());
    }

    // --- duplicate names (D-03) ---
    @Test
    void sameNameIsRejected() {
        assertDuplicate("Cardio", PROFILE);
    }

    @Test
    void sameNameWithDifferentCaseIsRejected() {
        assertDuplicate("CARDIO", PROFILE);
        assertDuplicate("cardio", PROFILE);
    }

    @Test
    void sameNameWithSurroundingSpacesIsRejected() {
        assertDuplicate("  Cardio  ", PROFILE);
    }

    @Test
    void sameNameWithDifferentProfileIsRejected() {
        assertDuplicate("Cardio", OTHER_PROFILE);
    }

    // --- validation delegated to the model ---
    @Test
    void blankNameIsRejectedWithModelMessage() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create("   ", PROFILE));
        assertEquals(TherapyProtocol.NAME_REQUIRED_MESSAGE, ex.getMessage());
    }

    @Test
    void missingProfileIsRejectedWithModelMessage() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create("Pulmonary", null));
        assertEquals(TherapyProtocol.PROFILE_REQUIRED_MESSAGE, ex.getMessage());
    }

    @Test
    void rejectedDuplicateDoesNotBlockLaterValidCreation() {
        assertDuplicate("cardio", PROFILE);
        assertEquals("Strength", service.create("Strength", PROFILE).getName());
    }
}