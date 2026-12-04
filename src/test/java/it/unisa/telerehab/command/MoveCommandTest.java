package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-15 (US-30) and C-16 (US-31): {@link MoveUpCommand} and {@link MoveDownCommand} run
 * through a {@link CommandHistory}, criterion "The operation is undoable".
 */
class MoveCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();
    private static final List<UUID> INITIAL = List.of(SQUAT, PLANK, BIKE);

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

    // --- MoveUpCommand ---
    @Test
    void moveUpAndUndoRestoreTheOrderAndTheSameItem() {
        ProtocolItem bike = protocol.getItem(2);
        history.execute(new MoveUpCommand(protocol, 2));
        assertEquals(List.of(SQUAT, BIKE, PLANK), protocol.getExerciseIds());

        history.undo();

        assertEquals(INITIAL, protocol.getExerciseIds());
        assertSame(bike, protocol.getItem(2));
    }

    @Test
    void moveUpOfTheFirstItemIsRejectedAndNotRecorded() {
        assertThrows(IllegalArgumentException.class,
                () -> history.execute(new MoveUpCommand(protocol, 0)));

        assertEquals(INITIAL, protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }

    // --- MoveDownCommand ---
    @Test
    void moveDownAndUndoRestoreTheOrderAndTheSameItem() {
        ProtocolItem squat = protocol.getItem(0);
        history.execute(new MoveDownCommand(protocol, 0));
        assertEquals(List.of(PLANK, SQUAT, BIKE), protocol.getExerciseIds());

        history.undo();

        assertEquals(INITIAL, protocol.getExerciseIds());
        assertSame(squat, protocol.getItem(0));
    }

    @Test
    void moveDownOfTheLastItemIsRejectedAndNotRecorded() {
        assertThrows(IllegalArgumentException.class,
                () -> history.execute(new MoveDownCommand(protocol, 2)));

        assertEquals(INITIAL, protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }

    // --- several moves ---
    @Test
    void movingAnItemFromLastToFirstAndUndoingEveryStep() {
        history.execute(new MoveUpCommand(protocol, 2));
        history.execute(new MoveUpCommand(protocol, 1));
        assertEquals(List.of(BIKE, SQUAT, PLANK), protocol.getExerciseIds());

        history.undo();
        assertEquals(List.of(SQUAT, BIKE, PLANK), protocol.getExerciseIds());
        history.undo();
        assertEquals(INITIAL, protocol.getExerciseIds());
    }

    @Test
    void movesMixedWithAddAndRemoveAreUndoneInReverseOrder() {
        history.execute(new MoveDownCommand(protocol, 0));
        history.execute(new RemoveItemCommand(protocol, 2));
        history.execute(new AddExerciseCommand(protocol, BIKE));
        history.execute(new MoveUpCommand(protocol, 2));
        assertEquals(List.of(PLANK, BIKE, SQUAT), protocol.getExerciseIds());

        history.undo();
        history.undo();
        history.undo();
        history.undo();

        assertEquals(INITIAL, protocol.getExerciseIds());
    }

    // --- constructor ---
    @Test
    void nullProtocolIsRejected() {
        assertEquals(MoveUpCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new MoveUpCommand(null, 1)).getMessage());
        assertEquals(MoveDownCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new MoveDownCommand(null, 0)).getMessage());
    }
}