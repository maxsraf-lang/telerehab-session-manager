package it.unisa.telerehab.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.persistence.ProtocolFile.ExerciseData;
import it.unisa.telerehab.persistence.ProtocolFile.ItemData;
import it.unisa.telerehab.persistence.ProtocolFile.OverridesData;

/**
 * Saves a protocol to a JSON file (US-47, D-18, D-44) and, with A-25, loads it back.
 * <p>
 * The file contains the protocol, its modules, the parameters changed in the protocol and the
 * data of every exercise it uses, so it can be opened where the catalog does not have them.
 * The conversion between model and file is here, in the package {@code persistence}: the model
 * classes know nothing about JSON (D-44).
 */
public final class ProtocolFileStore {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol to save is required.";
    public static final String CATALOG_REQUIRED_MESSAGE = "Catalog lookup is required.";
    public static final String FILE_REQUIRED_MESSAGE = "File is required.";
    public static final String EXERCISE_NOT_IN_CATALOG_MESSAGE =
            "The protocol uses an exercise that is not in the catalog: ";

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Writes the protocol to {@code file}, replacing it if it exists.
     *
     * @param protocol the protocol to save, not null
     * @param catalog  finds a catalog exercise by id, for example {@code catalog::findById}
     * @param file     the file chosen by the user, not null
     * @throws IOException              if the file cannot be written
     * @throws IllegalArgumentException if an exercise of the protocol is not in the catalog
     */
    public void save(TherapyProtocol protocol, Function<UUID, Optional<Exercise>> catalog,
                     Path file) throws IOException {
        Objects.requireNonNull(file, FILE_REQUIRED_MESSAGE);
        Files.writeString(file, toJson(protocol, catalog), StandardCharsets.UTF_8);
    }

    /**
     * @param protocol the protocol to convert, not null
     * @param catalog  finds a catalog exercise by id
     * @return the JSON text written by {@link #save}
     * @throws IllegalArgumentException if an exercise of the protocol is not in the catalog
     */
    String toJson(TherapyProtocol protocol, Function<UUID, Optional<Exercise>> catalog) {
        return gson.toJson(toFile(protocol, catalog));
    }

    private static ProtocolFile toFile(TherapyProtocol protocol,
                                       Function<UUID, Optional<Exercise>> catalog) {
        Objects.requireNonNull(protocol, PROTOCOL_REQUIRED_MESSAGE);
        Objects.requireNonNull(catalog, CATALOG_REQUIRED_MESSAGE);
        List<ExerciseData> exercises = new ArrayList<>();
        // Each exercise once, in the order of first use, even if the protocol repeats it (D-04).
        for (UUID id : new LinkedHashSet<>(protocol.getExerciseIds())) {
            Exercise exercise = catalog.apply(id).orElseThrow(
                    () -> new IllegalArgumentException(EXERCISE_NOT_IN_CATALOG_MESSAGE + id));
            exercises.add(toData(exercise));
        }
        List<ItemData> items = new ArrayList<>();
        for (ProtocolItem item : protocol.getItems()) {
            items.add(toData(item));
        }
        return new ProtocolFile(ProtocolFile.FORMAT_VERSION, protocol.getName(),
                protocol.getTargetProfile().name(), exercises, items);
    }

    private static ExerciseData toData(Exercise exercise) {
        List<String> tags = new ArrayList<>();
        for (ClinicalTag tag : exercise.getTags()) {
            tags.add(tag.name());
        }
        return new ExerciseData(exercise.getId().toString(), exercise.getName(),
                exercise.getDistrict().name(), exercise.getDurationSeconds(),
                exercise.getTargetRepetitions(), exercise.getIntensity(),
                exercise.getMaxSafeHeartRate(), tags);
    }

    private static ItemData toData(ProtocolItem item) {
        if (item instanceof TherapyModule module) {
            List<ItemData> moduleExercises = new ArrayList<>();
            for (ExerciseItem exercise : module.getExercises()) {
                moduleExercises.add(toData(exercise));
            }
            return new ItemData(ProtocolFile.MODULE_TYPE, null, null, module.getName(),
                    moduleExercises);
        }
        return toData((ExerciseItem) item);
    }

    private static ItemData toData(ExerciseItem item) {
        return new ItemData(ProtocolFile.EXERCISE_TYPE, item.getExerciseId().toString(),
                toData(item.getOverrides()), null, null);
    }

    /** @return the changed parameters, or null when the item follows the catalog */
    private static OverridesData toData(ParameterOverrides overrides) {
        if (overrides.isNone()) {
            return null;
        }
        return new OverridesData(overrides.getDurationSeconds().orElse(null),
                overrides.getTargetRepetitions().orElse(null),
                overrides.getIntensity().orElse(null));
    }
}