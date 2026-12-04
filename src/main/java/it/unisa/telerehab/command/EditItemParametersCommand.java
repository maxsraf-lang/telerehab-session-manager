package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Undoable change of the duration or repetitions and intensity of one exercise, only inside one
 * protocol (US-27, US-28, C-26).
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}. Before the change, the command
 * keeps the previous {@link ParameterOverrides}: an immutable snapshot that plays the role of a
 * Memento (Command + Memento for undo). {@code undo()} puts it back.
 */
public final class EditItemParametersCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String OVERRIDES_REQUIRED_MESSAGE =
            "Overrides are required (use ParameterOverrides.none()).";
    /** Description for the "Last change" line (C-22): name, position from 1. */
    public static final String DESCRIPTION_FORMAT = "changed %s at position %d";

    private final TherapyProtocol protocol;
    private final int position;
    private final ParameterOverrides newOverrides;
    /** The values before execute(): the snapshot used by undo(). */
    private ParameterOverrides previousOverrides;
    /** The edited item, read after a successful change, for {@link #describe}. */
    private ProtocolItem editedItem;

    /**
     * @param protocol     the protocol to change, not null
     * @param position     zero-based position of the exercise; checked by {@link #execute()}
     * @param newOverrides the values to use, {@link ParameterOverrides#none()} to follow the
     *                     catalog again; not null
     * @throws IllegalArgumentException if {@code protocol} or {@code newOverrides} is null
     */
    public EditItemParametersCommand(TherapyProtocol protocol, int position,
                                     ParameterOverrides newOverrides) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        if (newOverrides == null) {
            throw new IllegalArgumentException(OVERRIDES_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.position = position;
        this.newOverrides = newOverrides;
    }

    /**
     * Saves the current values (query), then sets the new ones (command).
     *
     * @throws IndexOutOfBoundsException if there is no item at the position
     * @throws IllegalArgumentException  if the item is not a single exercise (nothing changes)
     */
    @Override
    public void execute() {
        ParameterOverrides before = protocol.getOverrides(position);
        protocol.setOverrides(position, newOverrides);
        previousOverrides = before;
        editedItem = protocol.getItem(position);
    }

    /** Puts back the values saved by {@link #execute()}. */
    @Override
    public void undo() {
        protocol.setOverrides(position, previousOverrides);
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, ItemNames.of(editedItem, names), position + 1);
    }
}