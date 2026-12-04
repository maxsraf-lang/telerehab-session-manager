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
 * Tests for C-12 (US-28): {@link AddExerciseCommand} and {@link RemoveItemCommand} with the real
 * {@link TherapyProtocol} as receiver, run through a {@link CommandHistory}.
 */
class AddRemoveItemCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = new CommandHistory();
    }

    private void addAll(UUID... exerciseIds) {
        for (UUID id : exerciseIds) {
            protocol.addExercise(id);
        }
    }

    // --- AddExerciseCommand ---
    @Test
    void addAppendsTheExercise() {
        addAll(SQUAT);

        history.execute(new AddExerciseCommand(protocol, PLANK));

        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void undoOfAddRestoresTheProtocol() {
        addAll(SQUAT);
        history.execute(new AddExerciseCommand(protocol, PLANK));

        history.undo();

        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
    }

    @Test
    void undoOfAddOnEmptyProtocolLeavesItEmpty() {
        history.execute(new AddExerciseCommand(protocol, SQUAT));

        history.undo();

        assertEquals(List.of(), protocol.getExerciseIds());
    }

    @Test
    void undoOfAddOfAnExerciseAlreadyPresentRemovesOnlyTheNewOccurrence() {
        addAll(SQUAT, PLANK);
        ProtocolItem firstSquat = protocol.getItem(0);
        history.execute(new AddExerciseCommand(protocol, SQUAT));

        history.undo();

        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
        assertSame(firstSquat, protocol.getItem(0));
    }

    @Test
    void addRejectsNullArguments() {
        assertEquals(AddExerciseCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new AddExerciseCommand(null, SQUAT)).getMessage());
        assertEquals(AddExerciseCommand.EXERCISE_ID_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new AddExerciseCommand(protocol, null)).getMessage());
    }

    // --- RemoveItemCommand ---
    @Test
    void removeRemovesTheItemAtThePosition() {
        addAll(SQUAT, PLANK, BIKE);

        history.execute(new RemoveItemCommand(protocol, 1));

        assertEquals(List.of(SQUAT, BIKE), protocol.getExerciseIds());
    }

    @Test
    void undoOfRemovePutsTheSameItemBackInTheSamePlace() {
        addAll(SQUAT, PLANK, BIKE);
        ProtocolItem plank = protocol.getItem(1);
        history.execute(new RemoveItemCommand(protocol, 1));

        history.undo();

        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
        assertSame(plank, protocol.getItem(1));
    }

    @Test
    void undoOfRemoveOfFirstAndLastItem() {
        addAll(SQUAT, PLANK, BIKE);
        history.execute(new RemoveItemCommand(protocol, 0));
        history.execute(new RemoveItemCommand(protocol, 1));
        assertEquals(List.of(PLANK), protocol.getExerciseIds());

        history.undo();
        history.undo();

        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
    }

    @Test
    void removeOfOneOccurrenceKeepsTheOtherOne() {
        addAll(SQUAT, PLANK, SQUAT);
        ProtocolItem lastSquat = protocol.getItem(2);

        history.execute(new RemoveItemCommand(protocol, 0));

        assertEquals(List.of(PLANK, SQUAT), protocol.getExerciseIds());
        assertSame(lastSquat, protocol.getItem(1));
    }

    @Test
    void removeAtAnInvalidPositionIsRejectedAndNotRecorded() {
        addAll(SQUAT, PLANK);

        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new RemoveItemCommand(protocol, 2)));
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new RemoveItemCommand(protocol, -1)));

        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }

    @Test
    void removeRejectsNullProtocol() {
        assertEquals(RemoveItemCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new RemoveItemCommand(null, 0)).getMessage());
    }

    // --- add and remove together ---
    @Test
    void mixedChangesAreUndoneInReverseOrder() {
        addAll(SQUAT);
        history.execute(new AddExerciseCommand(protocol, PLANK));
        history.execute(new RemoveItemCommand(protocol, 0));
        history.execute(new AddExerciseCommand(protocol, BIKE));
        assertEquals(List.of(PLANK, BIKE), protocol.getExerciseIds());

        history.undo();
        assertEquals(List.of(PLANK), protocol.getExerciseIds());
        history.undo();
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
        history.undo();
        assertEquals(List.of(SQUAT), protocol.getExerciseIds());
        assertFalse(history.canUndo());
    }
}