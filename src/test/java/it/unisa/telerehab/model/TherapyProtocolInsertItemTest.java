package it.unisa.telerehab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for C-12 (US-28): {@link TherapyProtocol#getItem} and {@link TherapyProtocol#insertItem}. */
class TherapyProtocolInsertItemTest {

    private static final UUID SQUAT = UUID.randomUUID();
    private static final UUID PLANK = UUID.randomUUID();
    private static final UUID BIKE = UUID.randomUUID();

    private TherapyProtocol protocol;
    private final ExerciseItem bikeItem = new ExerciseItem(BIKE);

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Knee rehab", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(SQUAT);
        protocol.addExercise(PLANK);
    }

    // --- getItem (query) ---
    @Test
    void getItemReturnsTheItemWithoutChangingTheProtocol() {
        ProtocolItem first = protocol.getItems().get(0);

        assertSame(first, protocol.getItem(0));
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void getItemRejectsPositionsOutOfRange() {
        assertEquals(TherapyProtocol.INVALID_POSITION_MESSAGE + 2,
                assertThrows(IndexOutOfBoundsException.class,
                        () -> protocol.getItem(2)).getMessage());
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.getItem(-1));
    }

    // --- insertItem: valid positions 0..size ---
    @Test
    void insertAtTheBeginning() {
        protocol.insertItem(0, bikeItem);

        assertEquals(List.of(BIKE, SQUAT, PLANK), protocol.getExerciseIds());
        assertSame(bikeItem, protocol.getItem(0));
    }

    @Test
    void insertInTheMiddle() {
        protocol.insertItem(1, bikeItem);

        assertEquals(List.of(SQUAT, BIKE, PLANK), protocol.getExerciseIds());
    }

    @Test
    void insertAtPositionEqualToSizeAppends() {
        protocol.insertItem(2, bikeItem);

        assertEquals(List.of(SQUAT, PLANK, BIKE), protocol.getExerciseIds());
    }

    @Test
    void insertIntoEmptyProtocolAtPositionZero() {
        TherapyProtocol empty = new TherapyProtocol("Empty", ClinicalProfileType.ATHLETIC);

        empty.insertItem(0, bikeItem);

        assertEquals(List.of(BIKE), empty.getExerciseIds());
    }

    // --- insertItem: invalid input, protocol unchanged ---
    @Test
    void insertAfterSizeIsRejected() {
        assertEquals(TherapyProtocol.INVALID_POSITION_MESSAGE + 3,
                assertThrows(IndexOutOfBoundsException.class,
                        () -> protocol.insertItem(3, bikeItem)).getMessage());
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void insertAtNegativePositionIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.insertItem(-1, bikeItem));
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }

    @Test
    void insertOfNullItemIsRejected() {
        assertEquals(TherapyProtocol.ITEM_REQUIRED_MESSAGE,
                assertThrows(IllegalArgumentException.class,
                        () -> protocol.insertItem(0, null)).getMessage());
        assertEquals(List.of(SQUAT, PLANK), protocol.getExerciseIds());
    }
}