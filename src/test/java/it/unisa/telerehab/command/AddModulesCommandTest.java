package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Tests for A-27 (US-50): {@link AddModulesCommand} appends the imported modules to the real
 * {@link TherapyProtocol}, through a {@link CommandHistory}, so the import can be undone and is
 * refused during a session (D-43).
 */
class AddModulesCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;
    private CommandHistory history;
    private TherapyModule warmUp;
    private TherapyModule coolDown;
    private List<ProtocolItem> before;

    /** Protocol: Squat; library: Warm-up(Plank, Bike), Cool-down(Bike, Plank). */
    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = new CommandHistory();
        protocol.addExercise(SQUAT);
        warmUp = new TherapyModule("Warm-up",
                List.of(new ExerciseItem(PLANK), new ExerciseItem(BIKE)));
        coolDown = new TherapyModule("Cool-down",
                List.of(new ExerciseItem(BIKE), new ExerciseItem(PLANK)));
        before = List.copyOf(protocol.getItems());
    }

    @Test
    void modulesAreAppendedAtTheEndInOrder() {
        history.execute(new AddModulesCommand(protocol, List.of(warmUp, coolDown)));

        assertEquals(3, protocol.getItems().size());
        assertSame(warmUp, protocol.getItem(1));
        assertSame(coolDown, protocol.getItem(2));
    }

    @Test
    void undoRemovesOnlyTheImportedModules() {
        history.execute(new AddModulesCommand(protocol, List.of(warmUp, coolDown)));

        history.undo();

        assertEquals(before, protocol.getItems());
    }

    @Test
    void redoPutsTheSameModulesBack() {
        history.execute(new AddModulesCommand(protocol, List.of(warmUp, coolDown)));
        history.undo();

        history.redo();

        assertSame(warmUp, protocol.getItem(1));
        assertSame(coolDown, protocol.getItem(2));
    }

    @Test
    void importIntoAnEmptyProtocolStartsAtTheFirstPosition() {
        TherapyProtocol empty = new TherapyProtocol("Empty", ClinicalProfileType.CARDIAC_REHAB);

        new CommandHistory().execute(new AddModulesCommand(empty, List.of(warmUp)));

        assertEquals(List.of(warmUp), empty.getItems());
    }

    @Test
    void lastChangeNamesTheModulesAndThePosition() {
        history.execute(new AddModulesCommand(protocol, List.of(warmUp, coolDown)));

        assertEquals("imported Warm-up, Cool-down at position 2",
                history.describeLastChange(id -> "x").orElseThrow());
    }

    @Test
    void importIsRefusedDuringASessionAndNothingChanges() {
        CommandHistory locked = new CommandHistory(() -> false);

        assertThrows(IllegalStateException.class,
                () -> locked.execute(new AddModulesCommand(protocol, List.of(warmUp))));

        assertEquals(before, protocol.getItems());
        assertFalse(locked.canUndo());
    }

    @Test
    void invalidArgumentsAreRejected() {
        List<TherapyModule> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> new AddModulesCommand(null, List.of(warmUp)));
        assertThrows(IllegalArgumentException.class,
                () -> new AddModulesCommand(protocol, null));
        assertThrows(IllegalArgumentException.class,
                () -> new AddModulesCommand(protocol, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new AddModulesCommand(protocol, withNull));
    }
}