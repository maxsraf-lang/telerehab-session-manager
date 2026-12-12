package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;

/**
 * Undoable grouping of the selected exercises into a named {@link TherapyModule} (US-51, C-30).
 * <p>
 * Command pattern: the receiver is the {@link TherapyProtocol}. The selected items leave the
 * protocol and the new module takes the place of the first of them; the exercises keep their
 * order in the protocol, whatever the order of the selection (D-45). The selection may skip
 * items (Ctrl+click): the items in between stay where they are, after the module.
 * <p>
 * Every check is done before the protocol is changed, so a rejected grouping leaves it as it was
 * and the history does not record it. {@code undo()} removes the module and puts the <b>same</b>
 * exercise items back in their <b>original</b> positions.
 */
public final class GroupCommand implements ProtocolCommand {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol is required.";
    public static final String POSITIONS_REQUIRED_MESSAGE = "Selected positions are required.";
    public static final String DUPLICATE_POSITION_MESSAGE = "A position is selected twice: ";
    public static final String NOT_A_SINGLE_EXERCISE_MESSAGE =
            "A module can contain only single exercises, not the item at position ";
    /** Description for the "Last change" line (C-22): exercises, module name, position from 1. */
    public static final String DESCRIPTION_FORMAT = "grouped %s into %s at position %d";

    private final TherapyProtocol protocol;
    private final String name;
    /** Selected positions in ascending order (protocol order). */
    private final List<Integer> positions;

    /** The exercises grouped by execute(), in protocol order, kept to undo the grouping. */
    private List<ExerciseItem> groupedItems;
    /** The module created by the first execute(); redo puts the same object back. */
    private TherapyModule module;

    /**
     * @param protocol  the protocol to change, not null
     * @param positions zero-based positions of the selected items, in any order; checked by
     *                  {@link #execute()}
     * @param name      module name; checked by {@link TherapyModule}
     * @throws IllegalArgumentException if {@code protocol} or {@code positions} is null, or a
     *                                  position is null or selected twice
     */
    public GroupCommand(TherapyProtocol protocol, List<Integer> positions, String name) {
        if (protocol == null) {
            throw new IllegalArgumentException(PROTOCOL_REQUIRED_MESSAGE);
        }
        if (positions == null) {
            throw new IllegalArgumentException(POSITIONS_REQUIRED_MESSAGE);
        }
        TreeSet<Integer> sorted = new TreeSet<>();
        for (Integer position : positions) {
            if (position == null) {
                throw new IllegalArgumentException(POSITIONS_REQUIRED_MESSAGE);
            }
            if (!sorted.add(position)) {
                throw new IllegalArgumentException(DUPLICATE_POSITION_MESSAGE + position);
            }
        }
        this.protocol = protocol;
        this.positions = List.copyOf(sorted);
        this.name = name;
    }

    /**
     * Says whether the given positions can be grouped (query, C-31): at least
     * {@link TherapyModule#MIN_EXERCISES} distinct positions, each one a single exercise (D-20).
     * The view uses it to enable the Group button, so the rule is not repeated there.
     *
     * @param protocol  the protocol, may be null (then {@code false})
     * @param positions the selected zero-based positions, may be null (then {@code false})
     * @return {@code true} if {@link #execute()} would accept them, apart from the module name
     */
    public static boolean canGroup(TherapyProtocol protocol, List<Integer> positions) {
        if (protocol == null || positions == null
                || positions.size() < TherapyModule.MIN_EXERCISES
                || new HashSet<>(positions).size() != positions.size()) {
            return false;
        }
        for (Integer position : positions) {
            if (position == null || position < 0 || position >= protocol.getItems().size()
                    || !(protocol.getItem(position) instanceof ExerciseItem)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Replaces the selected exercises with one module at the position of the first of them.
     *
     * @throws IndexOutOfBoundsException if a position has no item
     * @throws IllegalArgumentException  if a selected item is a module (D-20), fewer than
     *                                   {@link TherapyModule#MIN_EXERCISES} are selected or the
     *                                   name is blank; in every error case nothing changes
     */
    @Override
    public void execute() {
        // 1. Queries and checks only (CQS): the protocol is not touched yet.
        List<ExerciseItem> items = new ArrayList<>();
        for (int position : positions) {
            ProtocolItem item = protocol.getItem(position);
            if (!(item instanceof ExerciseItem)) {
                throw new IllegalArgumentException(NOT_A_SINGLE_EXERCISE_MESSAGE + position);
            }
            items.add((ExerciseItem) item);
        }
        TherapyModule newModule = module != null ? module : new TherapyModule(name, items);

        // 2. Changes: from the last position, so the earlier positions do not shift.
        for (int i = positions.size() - 1; i >= 0; i--) {
            protocol.removeItem(positions.get(i));
        }
        protocol.insertItem(firstPosition(), newModule);
        groupedItems = items;
        module = newModule;
    }

    /** Removes the module and puts each exercise back in its original position. */
    @Override
    public void undo() {
        protocol.removeItem(firstPosition());
        // Ascending order: each position is final once the items before it are back.
        for (int i = 0; i < positions.size(); i++) {
            protocol.insertItem(positions.get(i), groupedItems.get(i));
        }
    }

    @Override
    public String describe(ExerciseNames names) {
        return String.format(DESCRIPTION_FORMAT, ItemNames.exercisesOf(module, names),
                module.getName(), firstPosition() + 1);
    }

    private int firstPosition() {
        return positions.get(0);
    }
}