package it.unisa.telerehab.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.AnatomicalDistrict;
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
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;

/**
 * Saves a protocol to a JSON file (US-47, A-24) and loads it back (US-48, A-25), as decided in
 * D-18 and D-44.
 * <p>
 * The file contains the protocol, its modules, the parameters changed in the protocol and the
 * data of every exercise it uses, so it can be opened where the catalog does not have them.
 * The conversion between model and file is here, in the package {@code persistence}: the model
 * classes know nothing about JSON (D-44).
 * <p>
 * Loading reads and checks the whole file first and changes nothing until it is valid; then the
 * protocol is created (a name already in use is rejected, D-18), the exercises missing in the
 * catalog are added and the items are inserted. An exercise already in the catalog keeps the
 * catalog data.
 * <p>
 * The conversions of exercises, items and modules are package-private: the Clinical Module
 * Library ({@link ModuleLibraryStore}, US-49, US-50) uses the same file records and the same
 * checks, so they are written once.
 */
public final class ProtocolFileStore {

    public static final String PROTOCOL_REQUIRED_MESSAGE = "Protocol to save is required.";
    public static final String CATALOG_REQUIRED_MESSAGE = "Catalog lookup is required.";
    public static final String FILE_REQUIRED_MESSAGE = "File is required.";
    public static final String EXERCISE_NOT_IN_CATALOG_MESSAGE =
            "The protocol uses an exercise that is not in the catalog: ";

    public static final String NOT_A_PROTOCOL_FILE_MESSAGE =
            "The file is not a valid protocol file.";
    public static final String UNSUPPORTED_VERSION_MESSAGE =
            "The protocol file has an unsupported format version: ";
    public static final String UNKNOWN_PROFILE_MESSAGE =
            "The protocol file has an unknown patient profile: ";
    public static final String UNKNOWN_EXERCISE_MESSAGE =
            "The file uses an exercise that it does not contain: ";
    public static final String INVALID_DATA_MESSAGE = "The protocol file contains invalid data: ";
    static final String MISSING_VALUE = "a required value is missing.";
    public static final String SERVICE_REQUIRED_MESSAGE = "Protocol service is required.";
    public static final String PROFILES_REQUIRED_MESSAGE = "Profile lookup is required.";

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

    /**
     * Loads a protocol from {@code file} (US-48): the protocol is added to {@code protocols}, and
     * the exercises it uses that are not in {@code catalog} are added to the catalog (D-18).
     * If the file is not valid, or the name is already used, nothing changes.
     *
     * @param file      the file chosen by the user, not null
     * @param catalog   the exercise catalog, where missing exercises are added
     * @param protocols the protocol service, where the protocol is added
     * @param profiles  finds a patient profile by name, for example {@code registry::findByName}
     * @return the loaded protocol
     * @throws IOException              if the file cannot be read
     * @throws IllegalArgumentException if the file is not a valid protocol file (the message
     *                                  says why) or a protocol with the same name exists
     */
    public TherapyProtocol load(Path file, ExerciseCatalog catalog, ProtocolService protocols,
                                Function<String, Optional<ClinicalProfile>> profiles)
            throws IOException {
        Objects.requireNonNull(file, FILE_REQUIRED_MESSAGE);
        Objects.requireNonNull(catalog, CATALOG_REQUIRED_MESSAGE);
        Objects.requireNonNull(protocols, SERVICE_REQUIRED_MESSAGE);
        Objects.requireNonNull(profiles, PROFILES_REQUIRED_MESSAGE);
        ProtocolFile data = parse(Files.readString(file, StandardCharsets.UTF_8));

        // 1. Read and check everything, without changing anything.
        ClinicalProfile profile = profiles.apply(data.targetProfile()).orElseThrow(
                () -> new IllegalArgumentException(UNKNOWN_PROFILE_MESSAGE + data.targetProfile()));
        Map<UUID, Exercise> fileExercises;
        List<ProtocolItem> items;
        try {
            fileExercises = toExercises(data.exercises());
            Function<UUID, Optional<Exercise>> lookup = id -> catalog.findById(id)
                    .or(() -> Optional.ofNullable(fileExercises.get(id)));
            items = toItems(data.items(), lookup);
        } catch (InvalidFileException e) {
            throw e; // already a clear message about the file
        } catch (IllegalArgumentException e) {
            // A value refused by the model, for example an intensity of 99.
            throw new IllegalArgumentException(INVALID_DATA_MESSAGE + e.getMessage(), e);
        } catch (NullPointerException e) {
            throw new IllegalArgumentException(INVALID_DATA_MESSAGE + MISSING_VALUE, e);
        }

        // 2. Apply: the service rejects a name already in use before anything is added.
        TherapyProtocol protocol = protocols.create(data.name(), profile);
        for (Exercise exercise : fileExercises.values()) {
            if (catalog.findById(exercise.getId()).isEmpty()) {
                catalog.add(exercise);
            }
        }
        for (int position = 0; position < items.size(); position++) {
            protocol.insertItem(position, items.get(position));
        }
        return protocol;
    }

    private ProtocolFile parse(String text) {
        ProtocolFile data;
        try {
            data = gson.fromJson(text, ProtocolFile.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException(NOT_A_PROTOCOL_FILE_MESSAGE, e);
        }
        if (data == null || data.exercises() == null || data.items() == null) {
            throw new IllegalArgumentException(NOT_A_PROTOCOL_FILE_MESSAGE);
        }
        if (data.formatVersion() != ProtocolFile.FORMAT_VERSION) {
            throw new IllegalArgumentException(UNSUPPORTED_VERSION_MESSAGE + data.formatVersion());
        }
        return data;
    }

    /** @return the exercises of the file by id, in file order; the model checks every value */
    static Map<UUID, Exercise> toExercises(List<ExerciseData> exercises) {
        Map<UUID, Exercise> result = new LinkedHashMap<>();
        for (ExerciseData data : exercises) {
            EnumSet<ClinicalTag> tags = EnumSet.noneOf(ClinicalTag.class);
            if (data.tags() != null) {
                for (String tag : data.tags()) {
                    tags.add(ClinicalTag.valueOf(tag));
                }
            }
            Exercise.Builder builder = Exercise.builder()
                    .id(UUID.fromString(data.id()))
                    .name(data.name())
                    .district(AnatomicalDistrict.valueOf(data.district()))
                    .intensity(data.intensity())
                    .maxSafeHeartRate(data.maxSafeHeartRate())
                    .tags(tags);
            if (data.durationSeconds() != null) {
                builder.durationSeconds(data.durationSeconds());
            }
            if (data.targetRepetitions() != null) {
                builder.targetRepetitions(data.targetRepetitions());
            }
            Exercise exercise = builder.build();
            result.put(exercise.getId(), exercise);
        }
        return result;
    }

    private static List<ProtocolItem> toItems(List<ItemData> items,
                                              Function<UUID, Optional<Exercise>> lookup) {
        List<ProtocolItem> result = new ArrayList<>();
        for (ItemData data : items) {
            if (ProtocolFile.MODULE_TYPE.equals(data.type())) {
                result.add(toModule(data, lookup));
            } else if (ProtocolFile.EXERCISE_TYPE.equals(data.type())) {
                result.add(toExerciseItem(data, lookup));
            } else {
                throw new InvalidFileException(NOT_A_PROTOCOL_FILE_MESSAGE);
            }
        }
        return result;
    }

    /** @return the module of the file, with its exercises; the model checks name and size */
    static TherapyModule toModule(ItemData data, Function<UUID, Optional<Exercise>> lookup) {
        List<ExerciseItem> moduleExercises = new ArrayList<>();
        for (ItemData exercise : data.moduleExercises()) {
            moduleExercises.add(toExerciseItem(exercise, lookup));
        }
        return new TherapyModule(data.moduleName(), moduleExercises);
    }

    /** The item is resolved once with its exercise, so overrides that do not fit are refused. */
    private static ExerciseItem toExerciseItem(ItemData data,
                                               Function<UUID, Optional<Exercise>> lookup) {
        UUID id = UUID.fromString(data.exerciseId());
        Exercise exercise = lookup.apply(id).orElseThrow(
                () -> new InvalidFileException(UNKNOWN_EXERCISE_MESSAGE + id));
        OverridesData overrides = data.overrides();
        ExerciseItem item = overrides == null
                ? new ExerciseItem(id)
                : new ExerciseItem(id, ParameterOverrides.of(overrides.durationSeconds(),
                        overrides.targetRepetitions(), overrides.intensity()));
        item.resolve(exercise);
        return item;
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

    static ExerciseData toData(Exercise exercise) {
        List<String> tags = new ArrayList<>();
        for (ClinicalTag tag : exercise.getTags()) {
            tags.add(tag.name());
        }
        return new ExerciseData(exercise.getId().toString(), exercise.getName(),
                exercise.getDistrict().name(), exercise.getDurationSeconds(),
                exercise.getTargetRepetitions(), exercise.getIntensity(),
                exercise.getMaxSafeHeartRate(), tags);
    }

    static ItemData toData(ProtocolItem item) {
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

    /** A problem of the file itself, whose message is already clear for the user. */
    static final class InvalidFileException extends IllegalArgumentException {

        private static final long serialVersionUID = 1L;

        InvalidFileException(String message) {
            super(message);
        }
    }
}