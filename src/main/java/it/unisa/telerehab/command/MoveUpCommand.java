package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Undoable move of a protocol item one place up (US-30, US-28, C-15).
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}. {@code execute()} swaps the item
 * at {@code position} with the previous one; {@code undo()} is the opposite action, a move down of
 * the same item, which is now at {@code position - 1}.
 */
public final class MoveUpCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    /** Description for the "Last change" line (C-22): name, new position from 1. */
    public static final String DESCRIPTION_FORMAT = "moved %s up to position %d";

    private final TherapyProtocol protocol;
    private final int position;
    /** The moved item, read after a successful move, for {@link #describe}. */
    private ProtocolItem movedItem;

    /**
     * @param protocol the protocol to change, not null
     * @param position zero-based position of the item to move; checked by {@link #execute()}
     * @throws IllegalArgumentException if {@code protocol} is null
     */
    public MoveUpCommand(TherapyProtocol protocol, int position) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.position = position;
    }

    /**
     * @throws IndexOutOfBoundsException if there is no item at the position
     * @throws IllegalArgumentException  if the item is the first one (nothing changes)
     */
    @Override
    public void execute() {
        protocol.moveUp(position);
        movedItem = protocol.getItem(position - 1);
    }

    /** Moves the item back down to its original position. */
    @Override
    public void undo() {
        protocol.moveDown(position - 1);
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, ItemNames.of(movedItem, names), position);
    }
}
