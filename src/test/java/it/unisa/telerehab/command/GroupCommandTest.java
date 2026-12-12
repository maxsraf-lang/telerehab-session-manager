package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-30 (US-51, D-45): {@link GroupCommand} with the real {@link TherapyProtocol} as
 * receiver, run through a {@link CommandHistory}.
 */
class GroupCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();
    private static final UUID STEP = UUID.randomUUID();
    private static final ExerciseNames NAMES = Map.of(
            SQUAT, "Squat", PLANK, "Plank", BIKE, "Bike", STEP, "Step")::get;

    private TherapyProtocol protocol;
    private CommandHistory history;
    /** The original items, to check that undo puts the same objects back. */
    private List<ProtocolItem> before;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = new CommandHistory();
        for (UUID id : List.of(SQUAT, PLANK, BIKE, STEP)) {
            protocol.addExercise(id);
        }
        before = List.copyOf(protocol.getItems());
    }

    private void group(String name, Integer... positions) {
        history.execute(new GroupCommand(protocol, Arrays.asList(positions), name));
    }

    @Test
    void adjacentExercisesBecomeOneModuleInTheSamePlace() {
        group("Core", 1, 2);

        assertEquals(3, protocol.getItems().size());
        TherapyModule module = (TherapyModule) protocol.getItem(1);
        assertEquals("Core", module.getName());
        assertEquals(List.of(before.get(1), before.get(2)), module.getExercises());
        assertEquals(List.of(SQUAT, PLANK, BIKE, STEP), protocol.getExerciseIds());
    }

    @Test
    void selectionOrderDoesNotChangeTheExerciseOrder() {
        group("Core", 2, 1);

        assertEquals(List.of(SQUAT, PLANK, BIKE, STEP), protocol.getExerciseIds());
    }

    @Test
    void nonAdjacentExercisesGoToThePositionOfTheFirst() {
        group("Warm-up", 0, 2);

        assertEquals(List.of(SQUAT, BIKE, PLANK, STEP), protocol.getExerciseIds());
        assertTrue(protocol.getItem(0) instanceof TherapyModule);
        assertSame(before.get(1), protocol.getItem(1));
        assertSame(before.get(3), protocol.getItem(2));
    }

    @Test
    void wholeProtocolCanBecomeOneModule() {
        group("All", 0, 1, 2, 3);

        assertEquals(1, protocol.getItems().size());
        assertEquals(List.of(SQUAT, PLANK, BIKE, STEP), protocol.getExerciseIds());
    }

    @Test
    void undoPutsTheSameItemsBackInTheirPositions() {
        group("Warm-up", 0, 2, 3);

        history.undo();

        assertEquals(before, protocol.getItems());
        for (int i = 0; i < before.size(); i++) {
            assertSame(before.get(i), protocol.getItem(i));
        }
    }

    @Test
    void redoGroupsAgainWithTheSameModule() {
        group("Core", 1, 2);
        ProtocolItem module = protocol.getItem(1);
        history.undo();

        history.redo();

        assertSame(module, protocol.getItem(1));
        assertEquals(3, protocol.getItems().size());
    }

    @Test
    void oneExerciseIsNotEnoughAndNothingChanges() {
        assertEquals(TherapyModule.TOO_FEW_EXERCISES_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> group("Core", 1))
                        .getMessage());

        assertEquals(before, protocol.getItems());
        assertFalse(history.canUndo());
    }

    @Test
    void emptySelectionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> group("Core"));
        assertEquals(before, protocol.getItems());
    }

    @Test
    void blankNameIsRejectedAndNothingChanges() {
        assertEquals(TherapyModule.NAME_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> group("  ", 0, 1))
                        .getMessage());

        assertEquals(before, protocol.getItems());
        assertFalse(history.canUndo());
    }

    @Test
    void moduleCannotGoInsideAModuleAndNothingChanges() {
        group("Core", 1, 2);
        List<ProtocolItem> afterFirst = List.copyOf(protocol.getItems());

        assertEquals(GroupCommand.NOT_A_SINGLE_EXERCISE_MESSAGE + 1,
                assertThrows(IllegalArgumentException.class, () -> group("Big", 0, 1))
                        .getMessage());

        assertEquals(afterFirst, protocol.getItems());
    }

    @Test
    void positionOutOfRangeIsRejectedAndNothingChanges() {
        assertThrows(IndexOutOfBoundsException.class, () -> group("Core", 3, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> group("Core", -1, 0));

        assertEquals(before, protocol.getItems());
    }

    @Test
    void samePositionTwiceIsRejected() {
        assertEquals(GroupCommand.DUPLICATE_POSITION_MESSAGE + 1,
                assertThrows(IllegalArgumentException.class,
                        () -> new GroupCommand(protocol, List.of(1, 1), "Core")).getMessage());
    }

    @Test
    void nullArgumentsAreRejected() {
        assertEquals(GroupCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new GroupCommand(null, List.of(0, 1), "Core")).getMessage());
        assertEquals(GroupCommand.POSITIONS_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new GroupCommand(protocol, null, "Core")).getMessage());
        assertEquals(GroupCommand.POSITIONS_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new GroupCommand(protocol, Arrays.asList(0, null), "Core"))
                        .getMessage());
    }

    @Test
    void lastChangeNamesTheExercisesTheModuleAndThePosition() {
        group("Core", 2, 1);

        assertEquals("grouped Plank, Bike into Core at position 2",
                history.describeLastChange(NAMES).orElseThrow());
    }

    @Test
    void moduleIsMadeOfExerciseItems() {
        group("Core", 0, 1);

        for (ExerciseItem item : ((TherapyModule) protocol.getItem(0)).getExercises()) {
            assertTrue(before.contains(item));
        }
    }
}