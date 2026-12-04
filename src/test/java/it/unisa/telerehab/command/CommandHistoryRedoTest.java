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
 * Tests for C-14 (US-29): {@link CommandHistory#redo()}, with the real commands on a protocol.
 * Criteria: redo re-applies the last undone change; a new change after an undo clears the redo
 * history; nothing to redo means redo is not possible.
 */
class CommandHistoryRedoTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(SQUAT);
        protocol.addExercise(PLANK);
        history = new CommandHistory();
    }

    // --- nothing to redo ---
    @Test
    void redoOnNewHistoryIsRejected() {
        assertFalse(history.canRedo());
        IllegalStateException e = assertThrows(IllegalStateException.class, history::redo);
        assertEquals(CommandHistory.NOTHING_TO_REDO_MESSAGE, e.getMessage());
    }

    @Test
    void redoAfterExecuteWithoutUndoIsRejected() {
        history.execute(new AddExerciseCommand(protocol, BIKE));

        assertFalse(history.canRedo());
        assertThrows(IllegalStateException.class, history::redo);
    }

    // --- criterion 1: redo re-applies the last undone change ---
    @Test
    void redoReappliesTheUndoneChange() {
        history.execute(new AddExerciseCommand(protocol, BIKE));
        history.undo();

        history.redo();

        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void redoAfterRedoIsRejectedWhenTheRedoStackIsEmpty() {
        history.execute(new RemoveItemCommand(protocol, 0));
        history.undo();
        history.redo();

        assertThrows(IllegalStateException.class, history::redo);
        assertEquals(List.of(PLANK), protocol.getExerciseIds());
    }

    @Test
    void severalUndoneChangesAreRedoneInTheOriginalOrder() {
        history.execute(new AddExerciseCommand(protocol, BIKE));
        history.execute(new MoveUpCommand(protocol, 2));
        history.execute(new RemoveItemCommand(protocol, 0));
        List<UUID> afterAllChanges = protocol.getExerciseIds();

        history.undo();
        history.undo();
        history.undo();
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());

        history.redo();
        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
        history.redo();
        assertEquals(List.of(SQUAT, BIKE, PLANK), protocol.getExerciseIds());
        history.redo();
        assertEquals(afterAllChanges, protocol.getExerciseIds());
        assertFalse(history.canRedo());
    }

    @Test
    void undoAfterRedoUndoesTheChangeAgain() {
        history.execute(new MoveDownCommand(protocol, 0));
        history.undo();
        history.redo();

        history.undo();

        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
        assertTrue(history.canRedo());
    }

    // --- criterion 2: a new change clears the redo history ---
    @Test
    void newChangeAfterUndoClearsTheRedoHistory() {
        history.execute(new AddExerciseCommand(protocol, BIKE));
        history.undo();
        assertTrue(history.canRedo());

        history.execute(new RemoveItemCommand(protocol, 1));

        assertFalse(history.canRedo());
        assertThrows(IllegalStateException.class, history::redo);
        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
    }

    @Test
    void rejectedNewChangeDoesNotClearTheRedoHistory() {
        history.execute(new AddExerciseCommand(protocol, BIKE));
        history.undo();

        assertThrows(IllegalArgumentException.class,
                () -> history.execute(new MoveUpCommand(protocol, 0)));

        assertTrue(history.canRedo());
        history.redo();
        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
    }
}