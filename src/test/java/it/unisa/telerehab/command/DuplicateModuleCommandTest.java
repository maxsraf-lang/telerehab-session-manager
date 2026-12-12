package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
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
 * Tests for C-34 (US-53): {@link DuplicateModuleCommand} with the real {@link TherapyProtocol}
 * as receiver, run through a {@link CommandHistory}.
 */
class DuplicateModuleCommandTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;
    private CommandHistory history;
    private TherapyModule core;
    private List<ProtocolItem> before;

    /** Protocol: Core(Plank, Bike), Squat. */
    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        history = new CommandHistory();
        core = new TherapyModule("Core", List.of(
                new ExerciseItem(PLANK, ParameterOverrides.of(30, null, null)),
                new ExerciseItem(BIKE)));
        protocol.insertItem(0, core);
        protocol.addExercise(SQUAT);
        before = List.copyOf(protocol.getItems());
    }

    private TherapyModule duplicateAt(int position) {
        history.execute(new DuplicateModuleCommand(protocol, position));
        return (TherapyModule) protocol.getItem(position + 1);
    }

    @Test
    void copyIsInsertedRightAfterTheOriginalWithTheCopyName() {
        TherapyModule copy = duplicateAt(0);

        assertEquals(3, protocol.getItems().size());
        assertSame(core, protocol.getItem(0));
        assertEquals("Core (copy)", copy.getName());
        assertEquals(List.of(PLANK, BIKE, PLANK, BIKE, SQUAT), protocol.getExerciseIds());
    }

    @Test
    void copyIsIndependentOfTheOriginal() {
        TherapyModule copy = duplicateAt(0);

        assertNotSame(core, copy);
        for (int i = 0; i < core.getExercises().size(); i++) {
            assertNotSame(core.getExercises().get(i), copy.getExercises().get(i));
        }
    }

    @Test
    void copyKeepsTheValuesChangedInTheProtocol() {
        TherapyModule copy = duplicateAt(0);

        assertEquals(ParameterOverrides.of(30, null, null),
                copy.getExercises().get(0).getOverrides());
    }

    @Test
    void removingTheCopyLeavesTheOriginal() {
        duplicateAt(0);

        history.execute(new RemoveItemCommand(protocol, 1));

        assertEquals(before, protocol.getItems());
    }

    @Test
    void undoRemovesOnlyTheCopy() {
        duplicateAt(0);

        history.undo();

        assertEquals(before, protocol.getItems());
    }

    @Test
    void redoPutsTheSameCopyBack() {
        TherapyModule copy = duplicateAt(0);
        history.undo();

        history.redo();

        assertSame(copy, protocol.getItem(1));
    }

    @Test
    void lastModuleIsDuplicatedAtTheEnd() {
        history.execute(new MoveDownCommand(protocol, 0));

        TherapyModule copy = duplicateAt(1);

        assertSame(copy, protocol.getItem(2));
    }

    @Test
    void copyOfACopyGetsTheSuffixAgain() {
        duplicateAt(0);

        assertEquals("Core (copy) (copy)", duplicateAt(1).getName());
    }

    @Test
    void singleExerciseCannotBeDuplicatedAndNothingChanges() {
        assertEquals(DuplicateModuleCommand.NOT_A_MODULE_MESSAGE + 1,
                assertThrows(IllegalArgumentException.class,
                        () -> history.execute(new DuplicateModuleCommand(protocol, 1)))
                        .getMessage());

        assertEquals(before, protocol.getItems());
        assertFalse(history.canUndo());
    }

    @Test
    void positionOutOfRangeIsRejected() {
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new DuplicateModuleCommand(protocol, 2)));
        assertThrows(IndexOutOfBoundsException.class,
                () -> history.execute(new DuplicateModuleCommand(protocol, -1)));
    }

    @Test
    void nullProtocolIsRejected() {
        assertEquals(DuplicateModuleCommand.PROTOCOL_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> new DuplicateModuleCommand(null, 0)).getMessage());
    }

    @Test
    void lastChangeNamesTheCopyAndItsPosition() {
        duplicateAt(0);

        assertEquals("duplicated Core (copy) at position 2",
                history.describeLastChange(id -> "x").orElseThrow());
    }
}