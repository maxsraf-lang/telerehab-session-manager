package it.unisa.telerehab.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Undo and redo history of one therapy protocol (Command pattern, US-28, US-29, D-13, D-27).
 * <p>
 * Two stacks hold the commands: the last executed command is on top of the undo stack, the last
 * undone command is on top of the redo stack. The stacks have no size limit, so the history is
 * unlimited (US-28). There is one history per protocol, so undoing in one protocol never
 * changes another one.
 * <p>
 * {@link #canUndo()} and {@link #canRedo()} are queries without side effects (Command Query
 * Separation): the user interface uses them to enable or disable the Undo and Redo buttons.
 * <p>
 * No change while a session is in progress (D-43, C-38): execute, undo and redo are refused when
 * the {@link EditPermission} says no. The rule is checked here, in the Invoker, and not only by
 * the buttons of the view, so no client can bypass it.
 */
public final class CommandHistory {

    public static final String COMMAND_REQUIRED_MESSAGE = "Command is required.";
    public static final String NOTHING_TO_UNDO_MESSAGE = "There is nothing to undo.";
    public static final String NOTHING_TO_REDO_MESSAGE = "There is nothing to redo.";
    public static final String NAMES_REQUIRED_MESSAGE = "Exercise names are required.";
    public static final String PERMISSION_REQUIRED_MESSAGE = "Edit permission is required.";
    public static final String EDIT_LOCKED_MESSAGE =
            "The protocol cannot be changed while a session is in progress.";

    private final Deque<ProtocolCommand> undoStack = new ArrayDeque<>();
    private final Deque<ProtocolCommand> redoStack = new ArrayDeque<>();
    private final EditPermission permission;

    /** Creates a history whose changes are always allowed ({@link EditPermission#ALWAYS}). */
    public CommandHistory() {
        this(EditPermission.ALWAYS);
    }

    /**
     * @param permission says whether changes are allowed now (D-43), not null
     * @throws IllegalArgumentException if {@code permission} is null
     */
    public CommandHistory(EditPermission permission) {
        if (permission == null) {
            throw new IllegalArgumentException(PERMISSION_REQUIRED_MESSAGE);
        }
        this.permission = permission;
    }

    /**
     * Executes a command and records it, so that it can be undone.
     * <p>
     * The command is recorded only after a successful {@code execute()}: if the change is
     * rejected the exception reaches the caller and the history stays as it was. A successful new
     * command clears the redo stack.
     *
     * @param command the change to apply
     * @throws IllegalArgumentException if {@code command} is {@code null}
     * @throws IllegalStateException    if a session is in progress (D-43); nothing changes
     */
    public void execute(ProtocolCommand command) {
        if (command == null) {
            throw new IllegalArgumentException(COMMAND_REQUIRED_MESSAGE);
        }
        requireEditAllowed();
        command.execute();
        undoStack.push(command);
        // A new change makes the undone commands meaningless: they no longer start from the
        // state they were created for (US-29, criterion 2).
        redoStack.clear();
    }

    /**
     * Undoes the last executed command and moves it to the redo stack.
     *
     * @throws IllegalStateException if a session is in progress (D-43) or there is nothing to
     *                               undo
     */
    public void undo() {
        requireEditAllowed();
        if (!canUndo()) {
            throw new IllegalStateException(NOTHING_TO_UNDO_MESSAGE);
        }
        // Removed from the stack only after a successful undo, so a failure loses nothing.
        ProtocolCommand last = undoStack.peek();
        last.undo();
        undoStack.pop();
        redoStack.push(last);
    }

    /**
     * Executes again the last undone command and moves it back to the undo stack (US-29, C-14).
     *
     * @throws IllegalStateException if a session is in progress (D-43) or there is nothing to
     *                               redo
     */
    public void redo() {
        requireEditAllowed();
        if (!canRedo()) {
            throw new IllegalStateException(NOTHING_TO_REDO_MESSAGE);
        }
        // Removed from the stack only after a successful execute, as in undo().
        ProtocolCommand last = redoStack.peek();
        last.execute();
        redoStack.pop();
        undoStack.push(last);
    }

    /**
     * Describes the last change that can be undone, for the "Last change" line of the Protocols
     * tab (C-22). It is a query: the history is not changed.
     *
     * @param names gives the exercise names, not null
     * @return the description of the command on top of the undo stack, or empty if there is
     *         nothing to undo
     * @throws IllegalArgumentException if {@code names} is null
     */
    public Optional<String> describeLastChange(ExerciseNames names) {
        if (names == null) {
            throw new IllegalArgumentException(NAMES_REQUIRED_MESSAGE);
        }
        return canUndo() ? Optional.of(undoStack.peek().describe(names)) : Optional.empty();
    }

    /**
     * Query for the view (C-38): when it is {@code false} every editing button is disabled.
     *
     * @return {@code true} if the protocol may be changed now (no session in progress)
     */
    public boolean canEdit() {
        return permission.canEdit();
    }

    /** @return {@code true} if at least one command can be undone */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /** @return {@code true} if at least one undone command can be redone */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** Shared check of execute, undo and redo (D-43). */
    private void requireEditAllowed() {
        if (!canEdit()) {
            throw new IllegalStateException(EDIT_LOCKED_MESSAGE);
        }
    }
}
