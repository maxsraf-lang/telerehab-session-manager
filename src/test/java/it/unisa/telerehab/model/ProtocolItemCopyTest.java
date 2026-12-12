package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Tests for C-34 (US-53, D-41): {@link ProtocolItem#copy()}, the Prototype of the protocol items.
 */
class ProtocolItemCopyTest {

    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();
    private static final ParameterOverrides SHORTER = ParameterOverrides.of(30, null, null);

    private final ExerciseItem plank = new ExerciseItem(PLANK, SHORTER);
    private final ExerciseItem bike = new ExerciseItem(BIKE);
    private final TherapyModule core = new TherapyModule("Core", List.of(plank, bike));

    @Test
    void exerciseCopyIsANewItemWithTheSameValues() {
        ExerciseItem copy = plank.copy();

        assertNotSame(plank, copy);
        assertEquals(PLANK, copy.getExerciseId());
        assertSame(SHORTER, copy.getOverrides());
    }

    @Test
    void moduleCopyKeepsNameAndOrderWithNewExercises() {
        TherapyModule copy = core.copy();

        assertNotSame(core, copy);
        assertEquals("Core", copy.getName());
        assertEquals(List.of(PLANK, BIKE), copy.getExerciseIds());
        assertNotSame(plank, copy.getExercises().get(0));
        assertNotSame(bike, copy.getExercises().get(1));
        assertEquals(SHORTER, copy.getExercises().get(0).getOverrides());
    }

    @Test
    void copyThroughTheInterfaceKeepsTheConcreteType() {
        ProtocolItem item = core;

        assertTrue(item.copy() instanceof TherapyModule);
        assertTrue(((ProtocolItem) plank).copy() instanceof ExerciseItem);
    }

    @Test
    void namedCopyHasTheNewName() {
        assertEquals("Core (copy)", core.copyNamed("Core (copy)").getName());
        assertEquals("Core", core.getName());
    }

    @Test
    void namedCopyNeedsAName() {
        assertEquals(TherapyModule.NAME_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class, () -> core.copyNamed(" "))
                        .getMessage());
    }
}