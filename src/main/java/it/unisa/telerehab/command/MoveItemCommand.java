package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Undoable move of a protocol item from one position to any other (US-55, B-30): what the
 * drag-and-drop in the protocol list does. The items between the two positions shift by one.
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}. {@code execute()} takes the item
 * out of {@code from} and puts the same object back at {@code to}; {@code undo()} is the same
 * move in the opposite direction, so the protocol returns exactly as it was. It uses only
 * {@code removeItem} and {@code insertItem} of the protocol (C-12), so the model does not change.
 */
public final class MoveItemCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String INVALID_POSITION_MESSAGE = "No protocol item at position ";
    public static final String SAME_POSITION_MESSAGE =
            "The item is already at that position: nothing to move.";
    /** Description for the "Last change" line (C-22): name, new position from 1. */
    public static final String DESCRIPTION_FORMAT = "moved %s to position %d";

    private final TherapyProtocol protocol;
    private final int from;
    private final int to;
    /** The moved item, read after a successful move, for {@link #describe}. */
    private ProtocolItem movedItem;

    /**
     * @param protocol the protocol to change, not null
     * @param from     zero-based position of the item to move; checked by {@link #execute()}
     * @param to       zero-based position the item must have after the move
     * @throws IllegalArgumentException if {@code protocol} is null
     */
    public MoveItemCommand(TherapyProtocol protocol, int from, int to) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.from = from;
        this.to = to;
    }

    /**
     * Says whether a move would be accepted: both positions exist and they are different. The
     * view asks it before running the command, so a drop on the same row records nothing.
     *
     * @param protocol the protocol, may be null (then false)
     * @param from     position of the dragged item
     * @param to       position where it is dropped
     * @return {@code true} if {@link #execute()} would move the item
     */
    public static boolean canMove(TherapyProtocol protocol, int from, int to) {
        if (protocol == null) {
            return false;
        }
        int size = protocol.getItems().size();
        return from >= 0 && from < size && to >= 0 && to < size && from != to;
    }

    /**
     * Moves the item. Both positions are checked first, so a rejected move leaves the protocol
     * unchanged and the history does not record it.
     *
     * @throws IndexOutOfBoundsException if {@code from} or {@code to} is not a position of the
     *                                   protocol
     * @throws IllegalArgumentException  if {@code from} equals {@code to}
     */
    @Override
    public void execute() {
        int size = protocol.getItems().size();
        requireExisting(from, size);
        requireExisting(to, size);
        if (from == to) {
            throw new IllegalArgumentException(SAME_POSITION_MESSAGE);
        }
        move(from, to);
        movedItem = protocol.getItem(to);
    }

    /** Moves the same item back to {@code from}. */
    @Override
    public void undo() {
        move(to, from);
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, ItemNames.of(movedItem, names), to + 1);
    }

    private void move(int source, int target) {
        ProtocolItem item = protocol.getItem(source);
        protocol.removeItem(source);
        protocol.insertItem(target, item);
    }

    private static void requireExisting(int position, int size) {
        if (position < 0 || position >= size) {
            throw new IndexOutOfBoundsException(INVALID_POSITION_MESSAGE + position);
        }
    }
}