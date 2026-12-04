package it.unisa.telerehab.command;

/**
 * An undoable change to a therapy protocol (Command pattern, US-28, D-13).
 * <p>
 * Each concrete command (add, remove, move, ...) receives the {@code TherapyProtocol} it changes
 * (the receiver) and keeps the data it needs to undo itself, for example the removed item and
 * its position. The commands are run only through a {@link CommandHistory}, so the user interface
 * never changes a protocol directly and every change can be undone.
 */
public interface ProtocolCommand {

    /**
     * Applies the change to the protocol.
     * <p>
     * If the change is not allowed (for example an invalid position) the method throws an
     * exception and leaves the protocol unchanged, so the history does not record it.
     */
    void execute();

    /** Restores the protocol as it was before {@link #execute()}. */
    void undo();

    /**
     * Describes the change for the "Last change" line of the Protocols tab (C-22), for example
     * "removed Heel raises at position 5". Positions are shown from 1, as in the list.
     * Called only after {@link #execute()}.
     *
     * @param names gives the exercise names, not null
     * @return a short description, never null
     */
    String describe(ExerciseNames names);
}
