package it.unisa.telerehab.command;

import it.unisa.telerehab.model.ProtocolItem;
import java.util.stream.Collectors;

/**
 * Shared helper of the commands: the name of a protocol item, written once (DRY).
 * An item may contain more than one exercise (Therapy Module, Epic 4): the names are joined.
 */
final class ItemNames {

    static final String SEPARATOR = ", ";

    private ItemNames() {
        // utility class
    }

    static String of(ProtocolItem item, ExerciseNames names) {
        return item.getExerciseIds().stream()
                .map(names::nameOf)
                .collect(Collectors.joining(SEPARATOR));
    }
}
