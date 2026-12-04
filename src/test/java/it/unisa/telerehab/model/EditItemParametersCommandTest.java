package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-26 (US-27, criterion "The operation is undoable", US-28):
 * {@link EditItemParametersCommand} run through a {@link CommandHistory}.
 */
class EditItemParametersCommandTest {

    private static final UUID HEEL_RAISES = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final ExerciseNames NAMES =
            Map.of(HEEL_RAISES, "Heel raises", PLANK, "Plank")::get;
    private static final ParameterOverrides TEN_REPS = ParameterOverrides.of(null, 10, 6);
    private static final ParameterOverrides TWELVE_REPS = ParameterOverrides.of(null, 12, null);

    private TherapyProtocol protocol;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(HEEL_RAISES);
        protocol.addExercise(PLANK);
        history = new CommandHistory();
    }

    @Test
    void editSetsTheNewValues() {
        history.execute(new EditItemParametersCommand(protocol, 0, TEN_REPS));

        assertEquals(TEN_REPS, protocol.getOverrides(0));
    }

    @Test
    void undoRestoresTheCatalogValues() {
        history.execute(new EditItemParametersCommand(protocol, 0, TEN_REPS));

        history.undo();

        assertTrue(protocol.getOverrides(0).isNone());
    }

    @Test
    void undoOfASecondEditRestoresTheFirstEdit() {
        history.execute(new EditItemParametersCommand(protocol, 0, TEN_REPS));
        history.execute(new EditItemParametersCommand(protocol, 0, TWELVE_REPS));

        history.undo();

        assertEquals(TEN_REPS, protocol.getOverrides(0));
    }

    @Test
    void redoAppliesTheEditAgain() {
        history.execute(new EditItemParametersCommand(protocol, 1, TEN_REPS));
        history.undo();

        history.redo();

        assertEquals(TEN_REPS, protocol.getOverrides(1));
    }

    @Test
    void editIsUndoneTogetherWithMovesAndRemovals() {
        history.execute(new EditItemParametersCommand(protocol, 0, TEN_REPS));
        history.execute(new MoveDownCommand(protocol, 0));
        history.execute(new RemoveItemCommand(protocol, 1));
        assertEquals(1, protocol.getItems().size());

        history.undo(); // the edited item comes back, with its values
        assertEquals(TEN_REPS, protocol.getOverrides(1));
        history.undo();
        assertEquals(TEN_REPS, protocol.getOverrides(0));
        history.undo();
        assertTrue(protocol.getOverrides(0).isNone());
    }

    @Test
    void editAtAnInvalidPositionIsRejectedAndNotRecorded() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new EditItemParametersCommand(protocol, 2, TEN_REPS)));

        assertFalse(history.canUndo());
    }

    @Test
    void editIsDescribedForTheLastChangeLine() {
        history.execute(new EditItemParametersCommand(protocol, 1, TEN_REPS));

        assertEquals("changed Plank at position 2",
                history.describeLastChange(NAMES).orElseThrow());
    }

    @Test
    void nullArgumentsAreRejected() {
        assertEquals(EditItemParametersCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new EditItemParametersCommand(null, 0, TEN_REPS)).getMessage());
        assertEquals(EditItemParametersCommand.OVERRIDES_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new EditItemParametersCommand(protocol, 0, null)).getMessage());
    }
}