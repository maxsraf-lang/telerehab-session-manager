package it.unisa.telerehab.command;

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

    private final TherapyProtocol protocol;
    private final int position;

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
    }

    /** Moves the item back down to its original position. */
    @Override
    public void undo() {
        protocol.moveDown(position - 1);
    }
}