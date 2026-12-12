package it.unisa.telerehab.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-31 (US-51): {@link GroupCommand#canGroup}, the query that enables the Group button.
 * It must accept exactly the selections that {@code execute()} accepts.
 */
class GroupCommandCanGroupTest {

    private TherapyProtocol protocol;

    /** Protocol: three single exercises. */
    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        for (int i = 0; i < 3; i++) {
            protocol.addExercise(UUID.randomUUID());
        }
    }

    @Test
    void twoOrMoreExercisesCanBeGrouped() {
        assertTrue(GroupCommand.canGroup(protocol, List.of(0, 1)));
        assertTrue(GroupCommand.canGroup(protocol, List.of(2, 0)));
        assertTrue(GroupCommand.canGroup(protocol, List.of(0, 1, 2)));
    }

    @Test
    void fewerThanTwoAreNotEnough() {
        assertFalse(GroupCommand.canGroup(protocol, List.of()));
        assertFalse(GroupCommand.canGroup(protocol, List.of(1)));
    }

    @Test
    void positionsOutOfRangeOrRepeatedAreRefused() {
        assertFalse(GroupCommand.canGroup(protocol, List.of(1, 3)));
        assertFalse(GroupCommand.canGroup(protocol, List.of(-1, 0)));
        assertFalse(GroupCommand.canGroup(protocol, List.of(1, 1)));
        assertFalse(GroupCommand.canGroup(protocol, Arrays.asList(0, null)));
    }

    @Test
    void aModuleCannotBeSelected() {
        new CommandHistory().execute(new GroupCommand(protocol, List.of(0, 1), "Core"));

        assertFalse(GroupCommand.canGroup(protocol, List.of(0, 1)));
    }

    @Test
    void nullArgumentsGiveFalse() {
        assertFalse(GroupCommand.canGroup(null, List.of(0, 1)));
        assertFalse(GroupCommand.canGroup(protocol, null));
    }
}