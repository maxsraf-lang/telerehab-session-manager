package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import java.util.stream.Collectors;

/**
 * Shared helper of the commands: the name of a protocol item, written once (DRY).
 * <p>
 * A single exercise is shown with its catalog name, a Therapy Module with its own name (C-32),
 * because the clinician thinks of the module as one item ("removed Warm-up at position 1").
 * <p>
 * Public since C-31: the Protocols tab shows the rows with the same rule, so the rule is written
 * once for the "Last change" line and for the list.
 */
public final class ItemNames {

    public static final String SEPARATOR = ", ";

    private ItemNames() {
        // utility class
    }

    /**
     * @return the name of a module, or the name of the exercise of a single item
     */
    public static String of(ProtocolItem item, ExerciseNames names) {
        // The only type check on items in this package: the model does not know the names of the
        // exercises (they are in the catalog), so the item cannot describe itself.
        if (item instanceof TherapyModule) {
            return ((TherapyModule) item).getName();
        }
        return exercisesOf(item, names);
    }

    /**
     * @return the names of every exercise in the item, joined with {@link #SEPARATOR}
     */
    public static String exercisesOf(ProtocolItem item, ExerciseNames names) {
        return item.getExerciseIds().stream()
                .map(names::nameOf)
                .collect(Collectors.joining(SEPARATOR));
    }
}