package it.unisa.telerehab.command;

import it.unisa.telerehab.model.TherapyProtocol;
import java.util.UUID;

/**
 * Undoable addition of a catalog exercise at the end of a protocol (US-10, US-28, C-12).
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}; the parameters of the operation
 * (the protocol and the exercise id) are fields set by the constructor. {@code undo()} is the
 * opposite action: it removes the item that {@code execute()} added.
 */
public final class AddExerciseCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String EXERCISE_ID_REQUIRED_MESSAGE = "Exercise id is required.";
    /** Description for the "Last change" line (C-22): name, position from 1. */
    public static final String DESCRIPTION_FORMAT = "added %s at position %d";

    private final TherapyProtocol protocol;
    private final UUID exerciseId;
    /** Where execute() put the item: the last position at that moment. */
    private int addedPosition;

    /**
     * @param protocol   the protocol to change, not null
     * @param exerciseId id of the catalog exercise to add, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public AddExerciseCommand(TherapyProtocol protocol, UUID exerciseId) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        if (exerciseId == null) {
            throw new IllegalArgumentException(EXERCISE_ID_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.exerciseId = exerciseId;
    }

    /** Appends the exercise at the end of the protocol (D-04: it may already be there). */
    @Override
    public void execute() {
        protocol.addExercise(exerciseId);
        addedPosition = protocol.getItems().size() - 1;
    }

    /** Removes the item added by {@link #execute()}. */
    @Override
    public void undo() {
        protocol.removeItem(addedPosition);
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, names.nameOf(exerciseId), addedPosition + 1);
    }
}