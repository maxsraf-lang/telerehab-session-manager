package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.List;

/**
 * Undoable ungrouping of a {@link TherapyModule} (US-52, C-33): the module leaves the protocol and
 * its exercises take its place, in the same order.
 * <p>
 * Command pattern, the inverse of {@link GroupCommand}: the receiver is the
 * {@link TherapyProtocol}. The exercises put in the protocol are the <b>same</b> objects that
 * were inside the module, so values changed in this protocol (US-27) are kept. {@code undo()}
 * removes them and puts the <b>same</b> module back in its position.
 */
public final class UngroupCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String NOT_A_MODULE_MESSAGE = "There is no module at position ";
    /** Description for the "Last change" line (C-22): module name, position from 1. */
    public static final String DESCRIPTION_FORMAT = "ungrouped %s at position %d";

    private final TherapyProtocol protocol;
    private final int position;
    /** The module removed by execute(), kept to undo the ungrouping. */
    private TherapyModule module;

    /**
     * @param protocol the protocol to change, not null
     * @param position zero-based position of the module; checked by {@link #execute()}
     * @throws IllegalArgumentException if {@code protocol} is null
     */
    public UngroupCommand(TherapyProtocol protocol, int position) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        this.protocol = protocol;
        this.position = position;
    }

    /**
     * Replaces the module with its exercises.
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
        TherapyModule found = (TherapyModule) item;
        protocol.removeItem(position);
        List<ExerciseItem> exercises = found.getExercises();
        for (int i = 0; i < exercises.size(); i++) {
            protocol.insertItem(position + i, exercises.get(i));
        }
        module = found;
    }

    /** Removes the exercises of the module and puts the module back in its position. */
    @Override
    public void undo() {
        for (int i = 0; i < module.getExercises().size(); i++) {
            protocol.removeItem(position);
        }
        protocol.insertItem(position, module);
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, module.getName(), position + 1);
    }
}
