package it.unisa.telerehab.command;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Tests of {@link MoveItemCommand} (B-30, US-55): a dragged item goes to the dropped position,
 * down and up, the move is undoable and redoable through the {@link CommandHistory}, and an
 * invalid move changes nothing.
 */
class MoveItemCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();
    private static final UUID LUNGE = UUID.randomUUID();
    private static final List<UUID> INITIAL = List.of(SQUAT, PLANK, BIKE, LUNGE);
    private static final Map<UUID, String> NAMES =
            Map.of(SQUAT, "Squat", PLANK, "Plank", BIKE, "Bike", LUNGE, "Lunge");

    private TherapyProtocol protocol;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        for (UUID id : INITIAL) {
            protocol.addExercise(id);
        }
        history = new CommandHistory();
    }

    @Test
    void dragDownPutsTheItemAtTheDroppedPosition() {
        ProtocolItem squat = protocol.getItem(0);
        history.execute(new MoveItemCommand(protocol, 0, 2));
        assertEquals(List.of(PLANK, BIKE, SQUAT, LUNGE), protocol.getExerciseIds());
        assertSame(squat, protocol.getItem(2));
    }

    @Test
    void dragUpPutsTheItemAtTheDroppedPosition() {
        history.execute(new MoveItemCommand(protocol, 3, 1));
        assertEquals(List.of(SQUAT, LUNGE, PLANK, BIKE), protocol.getExerciseIds());
    }

    @Test
    void dragToTheEndAndToTheStart() {
        history.execute(new MoveItemCommand(protocol, 0, 3));
        assertEquals(List.of(PLANK, BIKE, LUNGE, SQUAT), protocol.getExerciseIds());
        history.execute(new MoveItemCommand(protocol, 3, 0));
        assertEquals(INITIAL, protocol.getExerciseIds());
    }

    @Test
    void undoRestoresTheOrderAndTheSameItem() {
        ProtocolItem bike = protocol.getItem(2);
        history.execute(new MoveItemCommand(protocol, 2, 0));
        history.undo();
        assertEquals(INITIAL, protocol.getExerciseIds());
        assertSame(bike, protocol.getItem(2));
    }

    @Test
    void redoMovesItAgain() {
        history.execute(new MoveItemCommand(protocol, 0, 2));
        history.undo();
        history.redo();
        assertEquals(List.of(PLANK, BIKE, SQUAT, LUNGE), protocol.getExerciseIds());
    }

    @Test
    void aModuleMovesAsOneItem() {
        protocol.insertItem(1, new TherapyModule("Warm-up",
                List.of(new ExerciseItem(BIKE), new ExerciseItem(LUNGE))));
        // items: Squat, [Bike, Lunge], Plank, Bike, Lunge
        history.execute(new MoveItemCommand(protocol, 1, 4));
        assertTrue(protocol.getItem(4) instanceof TherapyModule);
        assertEquals(List.of(SQUAT, PLANK, BIKE, LUNGE, BIKE, LUNGE), protocol.getExerciseIds());
        history.undo();
        assertTrue(protocol.getItem(1) instanceof TherapyModule);
    }

    @Test
    void dropOnTheSameRowIsRejectedAndNotRecorded() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> history.execute(new MoveItemCommand(protocol, 1, 1)));
        assertEquals(MoveItemCommand.SAME_POSITION_MESSAGE, e.getMessage());
        assertEquals(INITIAL, protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }

    @Test
    void aPositionOutOfTheProtocolIsRejectedAndChangesNothing() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new MoveItemCommand(protocol, 0, 4)));
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new MoveItemCommand(protocol, -1, 2)));
        assertEquals(INITIAL, protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }

    @Test
    void canMoveSaysWhichDropsAreAccepted() {
        assertTrue(MoveItemCommand.canMove(protocol, 0, 3));
        assertTrue(MoveItemCommand.canMove(protocol, 3, 0));
        assertFalse(MoveItemCommand.canMove(protocol, 2, 2));
        assertFalse(MoveItemCommand.canMove(protocol, 0, 4));
        assertFalse(MoveItemCommand.canMove(protocol, -1, 0));
        assertFalse(MoveItemCommand.canMove(null, 0, 1));
    }

    @Test
    void describeGivesTheNameAndTheNewPositionFromOne() {
        history.execute(new MoveItemCommand(protocol, 0, 2));
        assertEquals("moved Squat to position 3",
                history.describeLastChange(NAMES::get).orElseThrow());
    }

    @Test
    void nullProtocolIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new MoveItemCommand(null, 0, 1));
        assertEquals(MoveItemCommand.PROTOCOL_REQUIRED_MESSAGE, e.getMessage());
    }
}