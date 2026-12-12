package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-38 (D-43): {@link CommandHistory} refuses every change when its
 * {@link EditPermission} says no, and leaves protocol and stacks as they were.
 */
class CommandHistoryLockTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();

    private TherapyProtocol protocol;
    /** Fake permission: the test opens and closes it. */
    private boolean editAllowed;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        editAllowed = true;
        history = new CommandHistory(() -> editAllowed);
    }

    private void assertLocked(Runnable action) {
        assertEquals(CommandHistory.EDIT_LOCKED_MESSAGE,
                assertThrows(IllegalStateException.class, action::run).getMessage());
    }

    @Test
    void defaultHistoryAlwaysAllowsChanges() {
        assertTrue(new CommandHistory().canEdit());
    }

    @Test
    void canEditFollowsThePermission() {
        assertTrue(history.canEdit());
        editAllowed = false;
        assertFalse(history.canEdit());
    }

    @Test
    void executeIsRefusedAndNothingChanges() {
        editAllowed = false;

        assertLocked(() -> history.execute(new AddExerciseCommand(protocol, SQUAT)));

        assertEquals(List.of(), protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }

    @Test
    void undoIsRefusedAndTheChangeStays() {
        history.execute(new AddExerciseCommand(protocol, SQUAT));
        editAllowed = false;

        assertLocked(history::undo);

        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
        assertTrue(history.canUndo());
    }

    @Test
    void redoIsRefusedAndTheUndoStays() {
        history.execute(new AddExerciseCommand(protocol, SQUAT));
        history.undo();
        editAllowed = false;

        assertLocked(history::redo);

        assertEquals(List.of(), protocol.getExerciseIds());
        assertTrue(history.canRedo());
    }

    @Test
    void lockIsCheckedBeforeTheEmptyStacks() {
        editAllowed = false;

        assertLocked(history::undo);
        assertLocked(history::redo);
    }

    @Test
    void historyWorksAgainWhenThePermissionReturns() {
        history.execute(new AddExerciseCommand(protocol, SQUAT));
        editAllowed = false;
        assertLocked(() -> history.execute(new AddExerciseCommand(protocol, PLANK)));

        editAllowed = true;
        history.execute(new AddExerciseCommand(protocol, PLANK));
        history.undo();

        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
    }

    @Test
    void nullCommandIsStillReportedAsSuch() {
        editAllowed = false;

        assertEquals(CommandHistory.COMMAND_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> history.execute(null))
                        .getMessage());
    }

    @Test
    void nullPermissionIsRejected() {
        assertEquals(CommandHistory.PERMISSION_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> new CommandHistory(null))
                        .getMessage());
    }
}