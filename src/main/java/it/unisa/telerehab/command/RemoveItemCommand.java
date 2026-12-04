package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Undoable removal of the item at a given position of a protocol (US-11, US-28, C-12).
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}. Before removing, the command
 * keeps the removed item and its position, so {@code undo()} puts the <b>same</b> item back in
 * the <b>same</b> place. The removal is by position, because the same exercise may appear more
 * than once (D-04).
 */
public final class RemoveItemCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    /** Description for the "Last change" line (C-22): name, position from 1. */
    public static final String DESCRIPTION_FORMAT = "removed %s at position %d";

    private final TherapyProtocol protocol;
    private final int position;
    /** The item removed by execute(), kept to undo the removal. */
    private ProtocolItem removedItem;

    /**
     * @param protocol the protocol to change, not null
     * @param position zero-based position of the item to remove; checked by {@link #execute()}
     * @throws IllegalArgumentException if {@code protocol} is null
     */
    public RemoveItemCommand(TherapyProtocol protocol, int position) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.position = position;
    }

    /**
     * Reads the item (query), then removes it (command): CQS on the protocol.
     *
     * @throws IndexOutOfBoundsException if there is no item at the position; nothing changes
     */
    @Override
    public void execute() {
        ProtocolItem item = protocol.getItem(position);
        protocol.removeItem(position);
        removedItem = item;
    }

    /** Puts the removed item back at its position. */
    @Override
    public void undo() {
        protocol.insertItem(position, removedItem);
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, ItemNames.of(removedItem, names), position + 1);
    }
}