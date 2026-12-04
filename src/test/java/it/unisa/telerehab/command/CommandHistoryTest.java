package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for C-11 (US-28): {@link CommandHistory} with a fake command. */
class CommandHistoryTest {

    /** Many commands, to show that the history has no size limit (US-28). */
    private static final int MANY_COMMANDS = 1000;

    private final List<String> log = new ArrayList<>();
    private CommandHistory history;

    /** Fake command: it only writes in the log what was called. */
    private final class FakeCommand implements ProtocolCommand {
        private final String name;

        FakeCommand(String name) {
            this.name = name;
        }

        @Override
        public void execute() {
            log.add("execute " + name);
        }

        @Override
        public void undo() {
            log.add("undo " + name);
        }

        @Override
        public String describe(ExerciseNames names) {
            return name;
        }
    }

    /** Fake command whose change is rejected, as a move of the first item up. */
    private static final class RejectedCommand implements ProtocolCommand {
        @Override
        public void execute() {
            throw new IllegalArgumentException("rejected");
        }

        @Override
        public void undo() {
            throw new AssertionError("a rejected command is never undone");
        }

        @Override
        public String describe(ExerciseNames names) {
            throw new AssertionError("a rejected command is never described");
        }
    }

    @BeforeEach
    void setUp() {
        history = new CommandHistory();
    }

    // --- empty history ---
    @Test
    void newHistoryHasNothingToUndoOrRedo() {
        assertFalse(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void undoOnEmptyHistoryIsRejected() {
        IllegalStateException e = assertThrows(IllegalStateException.class, history::undo);
        assertEquals(CommandHistory.NOTHING_TO_UNDO_MESSAGE, e.getMessage());
    }

    // --- execute ---
    @Test
    void executeRunsTheCommandOnceAndAllowsUndo() {
        history.execute(new FakeCommand("A"));

        assertEquals(List.of("execute A"), log);
        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void nullCommandIsRejected() {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> history.execute(null));
        assertEquals(CommandHistory.COMMAND_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void rejectedCommandIsNotRecorded() {
        assertThrows(IllegalArgumentException.class, () -> history.execute(new RejectedCommand()));

        assertFalse(history.canUndo());
    }

    @Test
    void rejectedCommandDoesNotHideThePreviousOne() {
        history.execute(new FakeCommand("A"));
        assertThrows(IllegalArgumentException.class, () -> history.execute(new RejectedCommand()));

        history.undo();

        assertEquals(List.of("execute A", "undo A"), log);
    }

    // --- undo ---
    @Test
    void undoUndoesTheLastCommandFirst() {
        history.execute(new FakeCommand("A"));
        history.execute(new FakeCommand("B"));

        history.undo();

        assertEquals(List.of("execute A", "execute B", "undo B"), log);
        assertTrue(history.canUndo());
    }

    @Test
    void undoMovesTheCommandToTheRedoStack() {
        history.execute(new FakeCommand("A"));

        history.undo();

        assertFalse(history.canUndo());
        assertTrue(history.canRedo());
    }

    @Test
    void historyHasNoSizeLimit() {
        for (int i = 0; i < MANY_COMMANDS; i++) {
            history.execute(new FakeCommand(String.valueOf(i)));
        }
        for (int i = MANY_COMMANDS - 1; i >= 0; i--) {
            assertTrue(history.canUndo());
            history.undo();
            assertEquals("undo " + i, log.get(log.size() - 1));
        }
        assertFalse(history.canUndo());
    }
}