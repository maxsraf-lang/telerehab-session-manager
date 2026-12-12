package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-32 (US-51): the existing commands (remove, move up, move down, edit values) treat a
 * {@link TherapyModule} as one item, without any change to the commands themselves (Composite).
 */
class ModuleAsOneItemTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();
    private static final UUID STEP = UUID.randomUUID();
    private static final ExerciseNames NAMES = Map.of(
            SQUAT, "Squat", PLANK, "Plank", BIKE, "Bike", STEP, "Step")::get;

    private TherapyProtocol protocol;
    private CommandHistory history;
    private TherapyModule core;
    private List<ProtocolItem> before;

    /** Protocol: Squat, Core(Plank, Bike), Step. */
    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = new CommandHistory();
        core = new TherapyModule("Core", List.of(new ExerciseItem(PLANK), new ExerciseItem(BIKE)));
        protocol.addExercise(SQUAT);
        protocol.insertItem(1, core);
        protocol.addExercise(STEP);
        before = List.copyOf(protocol.getItems());
    }

    @Test
    void removeTakesAwayTheWholeModule() {
        history.execute(new RemoveItemCommand(protocol, 1));

        assertEquals(List.of(SQUAT, STEP), protocol.getExerciseIds());
        assertEquals("removed Core at position 2",
                history.describeLastChange(NAMES).orElseThrow());
    }

    @Test
    void undoOfRemovePutsTheSameModuleBack() {
        history.execute(new RemoveItemCommand(protocol, 1));

        history.undo();

        assertEquals(before, protocol.getItems());
        assertSame(core, protocol.getItem(1));
    }

    @Test
    void moveUpMovesTheWholeModule() {
        history.execute(new MoveUpCommand(protocol, 1));

        assertSame(core, protocol.getItem(0));
        assertEquals(List.of(PLANK, BIKE, SQUAT, STEP), protocol.getExerciseIds());
        assertEquals("moved Core up to position 1",
                history.describeLastChange(NAMES).orElseThrow());
    }

    @Test
    void moveDownMovesTheWholeModuleAndUndoRestores() {
        history.execute(new MoveDownCommand(protocol, 1));

        assertEquals(List.of(SQUAT, STEP, PLANK, BIKE), protocol.getExerciseIds());

        history.undo();

        assertEquals(before, protocol.getItems());
    }

    @Test
    void valuesOfAModuleCannotBeEditedAsOneExercise() {
        assertThrows(IllegalArgumentException.class, () -> history.execute(
                new EditItemParametersCommand(protocol, 1, ParameterOverrides.of(30, null, null))));

        assertEquals(before, protocol.getItems());
        assertFalse(history.canUndo());
    }

    @Test
    void singleExerciseIsStillDescribedByItsName() {
        history.execute(new RemoveItemCommand(protocol, 0));

        assertEquals("removed Squat at position 1",
                history.describeLastChange(NAMES).orElseThrow());
    }
}