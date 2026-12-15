package it.unisa.telerehab.command;

import java.util.List;
import java.util.stream.Collectors;

import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Undoable addition of the modules imported from a Clinical Module Library (US-50, A-27): they
 * are appended at the end of the protocol, in the order of the file.
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}. Running through the
 * {@link CommandHistory}, the import can be undone (US-28) and is refused while a session is in
 * progress (D-43), like every other change of a protocol. {@code undo()} removes the same
 * modules; redo puts the same objects back.
 */
public final class AddModulesCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String MODULES_REQUIRED_MESSAGE = "At least one module is required.";
    /** Description for the "Last change" line (C-22): module names, first position from 1. */
    public static final String DESCRIPTION_FORMAT = "imported %s at position %d";
    static final String NAMES_SEPARATOR = ", ";

    private final TherapyProtocol protocol;
    private final List<TherapyModule> modules;
    /** Where execute() put the first module: the end of the protocol at that moment. */
    private int firstPosition;

    /**
     * @param protocol the protocol to change, not null
     * @param modules  the modules to append, at least one, none null
     * @throws IllegalArgumentException if the protocol is null, or the list is null, empty or
     *                                  contains null
     */
    public AddModulesCommand(TherapyProtocol protocol, List<TherapyModule> modules) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        if (modules == null || modules.isEmpty()) {
            throw new IllegalArgumentException(MODULES_REQUIRED_MESSAGE);
        }
        // A loop and not contains(null): List.of(...) throws on contains(null).
        for (TherapyModule module : modules) {
            if (module == null) {
                throw new IllegalArgumentException(MODULES_REQUIRED_MESSAGE);
            }
        }
        this.protocol = protocol;
        this.modules = List.copyOf(modules);
    }

    /** Appends the modules at the end of the protocol, in order. */
    @Override
    public void execute() {
        firstPosition = protocol.getItems().size();
        for (int i = 0; i < modules.size(); i++) {
            protocol.insertItem(firstPosition + i, modules.get(i));
        }
    }

    /** Removes the modules added by {@link #execute()}. */
    @Override
    public void undo() {
        for (int i = 0; i < modules.size(); i++) {
            protocol.removeItem(firstPosition);
        }
    }

    @Override
    public String describe(ExerciseNames names) {
        String moduleNames = modules.stream()
                .map(TherapyModule::getName)
                .collect(Collectors.joining(NAMES_SEPARATOR));
        return String.format(DESCRIPTION_FORMAT, moduleNames, firstPosition + 1);
    }
}