package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Undoable duplication of a {@link TherapyModule} (US-53, C-34): an independent copy named
 * "X (copy)" is inserted right after the original.
 * <p>
 * The copy is made with the Prototype pattern ({@link TherapyModule#copyNamed}): the module copies
 * itself and its exercises, so the command does not need to know how a module is built. Command
 * pattern: the receiver is the {@link TherapyProtocol}; {@code undo()} removes the copy, and
 * {@code redo} puts the <b>same</b> copy back.
 */
public final class DuplicateModuleCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String NOT_A_MODULE_MESSAGE = "There is no module at position ";
    /** Added to the name of the original (US-53). */
    public static final String COPY_SUFFIX = " (copy)";
    /** Description for the "Last change" line (C-22): module name, position of the copy from 1. */
    public static final String DESCRIPTION_FORMAT = "duplicated %s at position %d";

    private final TherapyProtocol protocol;
    private final int position;
    /** The copy created by the first execute(); redo inserts the same object. */
    private TherapyModule duplicate;

    /**
     * @param protocol the protocol to change, not null
     * @param position zero-based position of the module to duplicate; checked by
     *                 {@link #execute()}
     * @throws IllegalArgumentException if {@code protocol} is null
     */
    public DuplicateModuleCommand(TherapyProtocol protocol, int position) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.position = position;
    }

    /**
     * Inserts a copy of the module right after it.
     *
     * @throws IndexOutOfBoundsException if there is no item at the position
     * @throws IllegalArgumentException  if the item is a single exercise; in both cases nothing
     *                                   changes
     */
    @Override
    public void execute() {
        ProtocolItem item = protocol.getItem(position);
        if (!(item instanceof TherapyModule)) {
            throw new IllegalArgumentException(NOT_A_MODULE_MESSAGE + position);
        }
        if (duplicate == null) {
            TherapyModule original = (TherapyModule) item;
            duplicate = original.copyNamed(original.getName() + COPY_SUFFIX);
        }
        protocol.insertItem(copyPosition(), duplicate);
    }

    /** Removes the copy; the original is never touched. */
    @Override
    public void undo() {
        protocol.removeItem(copyPosition());
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, duplicate.getName(), copyPosition() + 1);
    }

    private int copyPosition() {
        return position + 1;
    }
}