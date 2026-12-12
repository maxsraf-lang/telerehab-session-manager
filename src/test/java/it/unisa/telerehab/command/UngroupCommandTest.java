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
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-33 (US-52): {@link UngroupCommand} with the real {@link TherapyProtocol} as
 * receiver, run through a {@link CommandHistory}.
 */
class UngroupCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();
    private static final UUID STEP = UUID.randomUUID();

    private TherapyProtocol protocol;
    private CommandHistory history;
    private TherapyModule core;
    private ExerciseItem plank;
    private ExerciseItem bike;

    /** Protocol: Squat, Core(Plank, Bike), Step. */
    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = new CommandHistory();
        plank = new ExerciseItem(PLANK, ParameterOverrides.of(30, null, null));
        bike = new ExerciseItem(BIKE);
        core = new TherapyModule("Core", List.of(plank, bike));
        protocol.addExercise(SQUAT);
        protocol.insertItem(1, core);
        protocol.addExercise(STEP);
    }

    @Test
    void exercisesTakeThePlaceOfTheModuleInTheSameOrder() {
        history.execute(new UngroupCommand(protocol, 1));

        assertEquals(4, protocol.getItems().size());
        assertSame(plank, protocol.getItem(1));
        assertSame(bike, protocol.getItem(2));
        assertEquals(List.of(SQUAT, PLANK, BIKE, STEP), protocol.getExerciseIds());
    }

    @Test
    void valuesChangedInTheProtocolAreKept() {
        history.execute(new UngroupCommand(protocol, 1));

        assertEquals(ParameterOverrides.of(30, null, null), protocol.getOverrides(1));
    }

    @Test
    void undoPutsTheSameModuleBack() {
        List<ProtocolItem> before = List.copyOf(protocol.getItems());
        history.execute(new UngroupCommand(protocol, 1));

        history.undo();

        assertEquals(before, protocol.getItems());
        assertSame(core, protocol.getItem(1));
    }

    @Test
    void redoUngroupsAgain() {
        history.execute(new UngroupCommand(protocol, 1));
        history.undo();

        history.redo();

        assertEquals(List.of(SQUAT, PLANK, BIKE, STEP), protocol.getExerciseIds());
        assertSame(plank, protocol.getItem(1));
    }

    @Test
    void groupThenUngroupGivesBackTheSameItems() {
        List<ProtocolItem> before = List.copyOf(protocol.getItems());
        history.execute(new GroupCommand(protocol, List.of(0, 2), "Mixed"));

        history.execute(new UngroupCommand(protocol, 0));
        history.undo();
        history.undo();

        assertEquals(before, protocol.getItems());
    }

    @Test
    void singleExerciseCannotBeUngroupedAndNothingChanges() {
        List<ProtocolItem> before = List.copyOf(protocol.getItems());

        assertEquals(UngroupCommand.NOT_A_MODULE_MESSAGE + 0,
                assertThrows(IllegalArgumentException.class,
                        () -> history.execute(new UngroupCommand(protocol, 0))).getMessage());

        assertEquals(before, protocol.getItems());
        assertFalse(history.canUndo());
    }

    @Test
    void positionOutOfRangeIsRejected() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new UngroupCommand(protocol, 3)));
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new UngroupCommand(protocol, -1)));
    }

    @Test
    void nullProtocolIsRejected() {
        assertEquals(UngroupCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new UngroupCommand(null, 0)).getMessage());
    }

    @Test
    void lastChangeNamesTheModuleAndThePosition() {
        history.execute(new UngroupCommand(protocol, 1));

        assertEquals("ungrouped Core at position 2",
                history.describeLastChange(id -> "x").orElseThrow());
    }
}