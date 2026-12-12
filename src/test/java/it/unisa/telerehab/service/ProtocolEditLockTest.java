package it.unisa.telerehab.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.command.AddExerciseCommand;
import it.unisa.telerehab.command.CommandHistory;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.session.SessionStateType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-38 (D-43): the histories given by {@link ProtocolService} refuse every change while
 * the {@link SessionActivity} reports a session in progress (Running, Paused, Safety-Paused) and
 * accept them again when it ends. These are the objects wired together in {@code MainApp}.
 */
class ProtocolEditLockTest {

    private static final UUID SQUAT = UUID.randomUUID();

    private SessionActivity activity;
    private TherapyProtocol protocol;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        activity = new SessionActivity();
        ProtocolService service = new ProtocolService(activity);
        protocol = service.create("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = service.historyOf(protocol.getId());
    }

    @Test
    void changesAreAllowedWithoutASession() {
        assertTrue(activity.canEdit());

        history.execute(new AddExerciseCommand(protocol, SQUAT));

        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
    }

    @Test
    void everyStateInProgressRefusesExecuteUndoAndRedo() {
        history.execute(new AddExerciseCommand(protocol, SQUAT));
        history.undo();
        history.redo();
        for (SessionStateType state : new SessionStateType[] {SessionStateType.RUNNING,
                SessionStateType.PAUSED, SessionStateType.SAFETY_PAUSED}) {
            activity.onStateChanged(state);

            assertFalse(history.canEdit(), state.name());
            assertThrows(IllegalStateException.class,
                    () -> history.execute(new AddExerciseCommand(protocol, SQUAT)), state.name());
            assertThrows(IllegalStateException.class, history::undo, state.name());
            assertEquals(List.of(SQUAT), protocol.getExerciseIds(), state.name());
        }
    }

    @Test
    void changesAreAllowedAgainWhenTheSessionEnds() {
        for (SessionStateType end : new SessionStateType[] {SessionStateType.COMPLETED,
                SessionStateType.STOPPED}) {
            activity.onStateChanged(SessionStateType.RUNNING);
            activity.onStateChanged(end);

            assertTrue(history.canEdit(), end.name());
            history.execute(new AddExerciseCommand(protocol, SQUAT));
        }
        assertEquals(List.of(SQUAT, SQUAT), protocol.getExerciseIds());
    }

    @Test
    void sameRuleForEveryProtocol() {
        ProtocolService service = new ProtocolService(activity);
        TherapyProtocol other = service.create("Shoulder", ClinicalProfileType.ATHLETIC);
        activity.onStateChanged(SessionStateType.RUNNING);

        assertFalse(service.historyOf(other.getId()).canEdit());
    }

    @Test
    void nullPermissionIsRejected() {
        assertEquals(ProtocolService.EDIT_PERMISSION_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> new ProtocolService(null))
                        .getMessage());
    }
}
