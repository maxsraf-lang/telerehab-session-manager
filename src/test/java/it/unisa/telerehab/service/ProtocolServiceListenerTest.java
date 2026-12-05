package it.unisa.telerehab.service;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Tests of the observers of {@link ProtocolService} (B-23): they are told after every successful
 * create, generate and delete, and never when the operation is refused.
 */
class ProtocolServiceListenerTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;

    private ProtocolService service;
    private int notifications;

    @BeforeEach
    void setUp() {
        service = new ProtocolService();
        notifications = 0;
        service.addListener(() -> notifications++);
    }

    @Test
    void createNotifiesOnce() {
        service.create("Cardio", PROFILE);
        assertEquals(1, notifications);
    }

    @Test
    void createFromExercisesNotifiesOnce() {
        service.createFromExercises("Generated", PROFILE, List.of(UUID.randomUUID()));
        assertEquals(1, notifications);
    }

    @Test
    void deleteNotifiesOnce() {
        TherapyProtocol protocol = service.create("Cardio", PROFILE);
        notifications = 0;
        service.delete(protocol.getId());
        assertEquals(1, notifications);
    }

    @Test
    void refusedCreateDoesNotNotify() {
        service.create("Cardio", PROFILE);
        notifications = 0;
        assertThrows(IllegalArgumentException.class, () -> service.create("cardio", PROFILE));
        assertEquals(0, notifications);
    }

    @Test
    void refusedCreateFromExercisesDoesNotNotify() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createFromExercises("Generated", PROFILE, List.of()));
        assertEquals(0, notifications);
    }

    @Test
    void theListenerSeesTheNewProtocol() {
        int[] protocolsSeen = new int[1];
        service.addListener(() -> protocolsSeen[0] = service.getAll().size());
        service.create("Cardio", PROFILE);
        assertEquals(1, protocolsSeen[0]);
    }

    @Test
    void nullListenerIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.addListener(null));
        assertEquals(ProtocolService.LISTENER_REQUIRED_MESSAGE, e.getMessage());
    }
}