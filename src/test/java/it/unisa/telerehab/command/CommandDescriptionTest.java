package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-22 (US-28, US-29): {@code describe} of every command and
 * {@link CommandHistory#describeLastChange}, used by the "Last change" line.
 */
class CommandDescriptionTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID HEEL_RAISES = UUID.randomUUID();
    private static final Map<UUID, String> NAME_MAP =
            Map.of(SQUAT, "Wall squat", PLANK, "Plank", HEEL_RAISES, "Heel raises");
    /** Fake catalog: the names come from a map instead of the ExerciseCatalog. */
    private static final ExerciseNames NAMES = NAME_MAP::get;

    private TherapyProtocol protocol;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(SQUAT);
        protocol.addExercise(PLANK);
        protocol.addExercise(HEEL_RAISES);
        history = new CommandHistory();
    }

    private String lastChange() {
        return history.describeLastChange(NAMES).orElseThrow();
    }

    // --- one description per command, positions from 1 ---
    @Test
    void addIsDescribedWithNameAndNewPosition() {
        history.execute(new AddExerciseCommand(protocol, SQUAT));

        assertEquals("added Wall squat at position 4", lastChange());
    }

    @Test
    void removeIsDescribedWithNameAndOldPosition() {
        history.execute(new RemoveItemCommand(protocol, 2));

        assertEquals("removed Heel raises at position 3", lastChange());
    }

    @Test
    void removeOfTheFirstItemIsPositionOne() {
        history.execute(new RemoveItemCommand(protocol, 0));

        assertEquals("removed Wall squat at position 1", lastChange());
    }

    @Test
    void moveUpIsDescribedWithTheNewPosition() {
        history.execute(new MoveUpCommand(protocol, 2));

        assertEquals("moved Heel raises up to position 2", lastChange());
    }

    @Test
    void moveDownIsDescribedWithTheNewPosition() {
        history.execute(new MoveDownCommand(protocol, 0));

        assertEquals("moved Wall squat down to position 2", lastChange());
    }

    // --- describeLastChange follows the undo stack ---
    @Test
    void newHistoryHasNoLastChange() {
        assertEquals(Optional.empty(), history.describeLastChange(NAMES));
    }

    @Test
    void afterUndoTheLastChangeIsThePreviousOne() {
        history.execute(new RemoveItemCommand(protocol, 2));
        history.execute(new MoveUpCommand(protocol, 1));

        history.undo();

        assertEquals("removed Heel raises at position 3", lastChange());
    }

    @Test
    void afterUndoingEverythingThereIsNoLastChange() {
        history.execute(new AddExerciseCommand(protocol, PLANK));

        history.undo();

        assertTrue(history.describeLastChange(NAMES).isEmpty());
    }

    @Test
    void afterRedoTheRedoneChangeIsTheLastOne() {
        history.execute(new MoveDownCommand(protocol, 1));
        history.undo();

        history.redo();

        assertEquals("moved Plank down to position 3", lastChange());
    }

    @Test
    void describingDoesNotChangeTheHistory() {
        history.execute(new AddExerciseCommand(protocol, PLANK));

        history.describeLastChange(NAMES);
        history.describeLastChange(NAMES);

        assertTrue(history.canUndo());
        history.undo();
        assertTrue(history.describeLastChange(NAMES).isEmpty());
    }

    @Test
    void nullNamesAreRejected() {
        assertEquals(CommandHistory.NAMES_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> history.describeLastChange(null)).getMessage());
    }
}