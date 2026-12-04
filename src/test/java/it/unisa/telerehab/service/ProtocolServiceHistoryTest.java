package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.command.AddExerciseCommand;
import it.unisa.telerehab.command.CommandHistory;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for C-13 (US-28, D-13): {@link ProtocolService#historyOf}, one history per protocol. */
class ProtocolServiceHistoryTest {

    private static final UUID SQUAT = UUID.randomUUID();

    private ProtocolService service;
    private TherapyProtocol knee;
    private TherapyProtocol cardio;

    @BeforeEach
    void setUp() {
        service = new ProtocolService();
        knee = service.create("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        cardio = service.create("Cardio A", ClinicalProfileType.ATHLETIC);
    }

    @Test
    void sameProtocolAlwaysGetsTheSameHistory() {
        assertSame(service.historyOf(knee.getId()), service.historyOf(knee.getId()));
    }

    @Test
    void newHistoryIsEmpty() {
        CommandHistory history = service.historyOf(knee.getId());

        assertFalse(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void differentProtocolsHaveIndependentHistories() {
        CommandHistory kneeHistory = service.historyOf(knee.getId());
        kneeHistory.execute(new AddExerciseCommand(knee, SQUAT));

        CommandHistory cardioHistory = service.historyOf(cardio.getId());

        assertNotSame(kneeHistory, cardioHistory);
        assertFalse(cardioHistory.canUndo());
        assertTrue(service.historyOf(knee.getId()).canUndo());
    }

    @Test
    void generatedProtocolHasItsHistoryToo() {
        TherapyProtocol generated =
                service.createFromExercises("Lower limb", ClinicalProfileType.ATHLETIC,
                        List.of(SQUAT));

        assertFalse(service.historyOf(generated.getId()).canUndo());
    }

    @Test
    void nullIdIsRejected() {
        assertEquals(ProtocolService.PROTOCOL_ID_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> service.historyOf(null)).getMessage());
    }

    @Test
    void unknownIdIsRejected() {
        UUID unknown = UUID.randomUUID();

        assertEquals(ProtocolService.PROTOCOL_NOT_FOUND_MESSAGE + unknown,
                assertThrows(IllegalArgumentException.class,
                        () -> service.historyOf(unknown)).getMessage());
    }

    @Test
    void historyOfADeletedProtocolIsNoLongerAvailable() {
        service.historyOf(knee.getId()).execute(new AddExerciseCommand(knee, SQUAT));

        service.delete(knee.getId());

        assertThrows(IllegalArgumentException.class, () -> service.historyOf(knee.getId()));
    }

    @Test
    void protocolRecreatedWithTheSameNameStartsWithAnEmptyHistory() {
        service.historyOf(knee.getId()).execute(new AddExerciseCommand(knee, SQUAT));
        service.delete(knee.getId());

        TherapyProtocol again = service.create("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);

        assertFalse(service.historyOf(again.getId()).canUndo());
    }
}
