package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for {@link ProtocolService#getAll()} (US-07, task C-04). */
class ProtocolServiceGetAllTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;

    private ProtocolService service;

    @BeforeEach
    void setUp() {
        service = new ProtocolService();
    }

    @Test
    void noProtocolsGivesEmptyList() {
        assertTrue(service.getAll().isEmpty());
    }

    @Test
    void createdProtocolsAreListedInCreationOrder() {
        TherapyProtocol first = service.create("Cardio", PROFILE);
        TherapyProtocol second = service.create("Strength", ClinicalProfileType.ATHLETIC);
        assertEquals(List.of(first, second), service.getAll());
    }

    @Test
    void listedProtocolExposesNameAndProfile() {
        service.create("Cardio", PROFILE);
        TherapyProtocol listed = service.getAll().get(0);
        assertEquals("Cardio", listed.getName());
        assertEquals(PROFILE, listed.getTargetProfile());
    }

    @Test
    void listCannotBeModifiedFromOutside() {
        TherapyProtocol other = new TherapyProtocol("Bypass", PROFILE);
        assertThrows(UnsupportedOperationException.class, () -> service.getAll().add(other));
    }

    @Test
    void rejectedCreationsStoreNothing() {
        service.create("Cardio", PROFILE);
        assertThrows(IllegalArgumentException.class, () -> service.create("CARDIO", PROFILE));
        assertThrows(IllegalArgumentException.class, () -> service.create("   ", PROFILE));
        assertThrows(IllegalArgumentException.class, () -> service.create("Strength", null));
        assertEquals(1, service.getAll().size());
    }
}