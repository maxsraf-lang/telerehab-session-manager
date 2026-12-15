package it.unisa.telerehab.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.persistence.ProtocolFile.ExerciseData;
import it.unisa.telerehab.persistence.ProtocolFile.ItemData;
import it.unisa.telerehab.persistence.ProtocolFileStore.InvalidFileException;

/**
 * Exports Therapy Modules to a Clinical Module Library file (US-49, A-26) and reads them back
 * (US-50, A-27), so clinicians can share standard blocks such as "Warm-up".
 * <p>
 * The file is JSON written with Gson (D-44) and contains the modules and the data of every
 * exercise they use, once each. The conversion of exercises and modules is the one of
 * {@link ProtocolFileStore}, written once in this package; the model knows nothing about JSON.
 * <p>
 * Reading changes nothing: it checks the whole file and returns an {@link ImportResult} with the
 * modules to add, the names skipped because a module with that name already exists (D-19) and
 * the exercises missing in the catalog. The caller adds them, so the change of the protocol goes
 * through a command and can be undone (US-28).
 */
public final class ModuleLibraryStore {

    public static final String MODULES_REQUIRED_MESSAGE = "Select at least one module to export.";
    public static final String MODULE_REQUIRED_MESSAGE = "Module to export is required.";
    public static final String CATALOG_REQUIRED_MESSAGE = "Catalog lookup is required.";
    public static final String FILE_REQUIRED_MESSAGE = "File is required.";
    public static final String EXERCISE_NOT_IN_CATALOG_MESSAGE =
            "A module uses an exercise that is not in the catalog: ";

    public static final String NOT_A_LIBRARY_FILE_MESSAGE =
            "The file is not a valid Clinical Module Library file.";
    public static final String UNSUPPORTED_VERSION_MESSAGE =
            "The library file has an unsupported format version: ";
    public static final String INVALID_DATA_MESSAGE = "The library file contains invalid data: ";
    public static final String EXISTING_NAMES_REQUIRED_MESSAGE =
            "Existing module names are required.";

    /**
     * What a library file brings (US-50): nothing is changed until the caller applies it.
     *
     * @param modules          the modules to add, in file order
     * @param skippedNames     the modules not added because the name already exists (D-19)
     * @param missingExercises the exercises of the added modules that are not in the catalog
     */
    public record ImportResult(List<TherapyModule> modules, List<String> skippedNames,
                               List<Exercise> missingExercises) {

        public ImportResult {
            modules = List.copyOf(modules);
            skippedNames = List.copyOf(skippedNames);
            missingExercises = List.copyOf(missingExercises);
        }
    }

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Writes the modules to {@code file}, replacing it if it exists (US-49). Everything is
     * checked before the file is written.
     *
     * @param modules the modules selected by the user, at least one, none null
     * @param catalog finds a catalog exercise by id, for example {@code catalog::findById}
     * @param file    the file chosen by the user, not null
     * @throws IOException              if the file cannot be written
     * @throws IllegalArgumentException if no module is given, a module is null or uses an
     *                                  exercise that is not in the catalog
     */
    public void export(List<TherapyModule> modules, Function<UUID, Optional<Exercise>> catalog,
                       Path file) throws IOException {
        Objects.requireNonNull(file, FILE_REQUIRED_MESSAGE);
        Files.writeString(file, toJson(modules, catalog), StandardCharsets.UTF_8);
    }

    /**
     * @param modules the modules to convert, at least one
     * @param catalog finds a catalog exercise by id
     * @return the JSON text written by {@link #export}
     * @throws IllegalArgumentException as {@link #export}
     */
    String toJson(List<TherapyModule> modules, Function<UUID, Optional<Exercise>> catalog) {
        return gson.toJson(toFile(modules, catalog));
    }

    /**
     * Reads a Clinical Module Library file (US-50). A module whose name is already among
     * {@code existingNames}, or earlier in the same file, is skipped and reported (D-19); names
     * are compared ignoring case and spaces at the ends, as protocol names.
     *
     * @param file          the file chosen by the user, not null
     * @param catalog       finds a catalog exercise by id; an exercise in the catalog keeps the
     *                      catalog data, as for protocol files (D-18)
     * @param existingNames names of the modules already there, for example those of the protocol
     * @return what the file brings; nothing is changed
     * @throws IOException              if the file cannot be read
     * @throws IllegalArgumentException if the file is not a valid library file (the message
     *                                  says why)
     */
    public ImportResult read(Path file, Function<UUID, Optional<Exercise>> catalog,
                             Collection<String> existingNames) throws IOException {
        Objects.requireNonNull(file, FILE_REQUIRED_MESSAGE);
        Objects.requireNonNull(catalog, CATALOG_REQUIRED_MESSAGE);
        Objects.requireNonNull(existingNames, EXISTING_NAMES_REQUIRED_MESSAGE);
        ModuleLibraryFile data = parse(Files.readString(file, StandardCharsets.UTF_8));

        Set<String> usedNames = new HashSet<>();
        for (String name : existingNames) {
            usedNames.add(key(name));
        }
        List<TherapyModule> modules = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        Map<UUID, Exercise> fileExercises;
        try {
            fileExercises = ProtocolFileStore.toExercises(data.exercises());
            Function<UUID, Optional<Exercise>> lookup = id -> catalog.apply(id)
                    .or(() -> Optional.ofNullable(fileExercises.get(id)));
            for (ItemData item : data.modules()) {
                if (!ProtocolFile.MODULE_TYPE.equals(item.type())) {
                    throw new InvalidFileException(NOT_A_LIBRARY_FILE_MESSAGE);
                }
                TherapyModule module = ProtocolFileStore.toModule(item, lookup);
                if (usedNames.add(key(module.getName()))) {
                    modules.add(module);
                } else {
                    skipped.add(module.getName());
                }
            }
        } catch (InvalidFileException e) {
            throw e; // already a clear message about the file
        } catch (IllegalArgumentException e) {
            // A value refused by the model, for example a module with one exercise.
            throw new IllegalArgumentException(INVALID_DATA_MESSAGE + e.getMessage(), e);
        } catch (NullPointerException e) {
            throw new IllegalArgumentException(
                    INVALID_DATA_MESSAGE + ProtocolFileStore.MISSING_VALUE, e);
        }
        return new ImportResult(modules, skipped, missingExercises(modules, catalog,
                fileExercises));
    }

    private ModuleLibraryFile parse(String text) {
        ModuleLibraryFile data;
        try {
            data = gson.fromJson(text, ModuleLibraryFile.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException(NOT_A_LIBRARY_FILE_MESSAGE, e);
        }
        // A protocol file has no "modules": it is refused here, with a clear message.
        if (data == null || data.exercises() == null || data.modules() == null) {
            throw new IllegalArgumentException(NOT_A_LIBRARY_FILE_MESSAGE);
        }
        if (data.formatVersion() != ModuleLibraryFile.FORMAT_VERSION) {
            throw new IllegalArgumentException(UNSUPPORTED_VERSION_MESSAGE + data.formatVersion());
        }
        return data;
    }

    /** @return the name as compared by D-19: no spaces at the ends, case ignored */
    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** @return the exercises of the added modules that the catalog does not have, once each */
    private static List<Exercise> missingExercises(List<TherapyModule> modules,
                                                   Function<UUID, Optional<Exercise>> catalog,
                                                   Map<UUID, Exercise> fileExercises) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (TherapyModule module : modules) {
            ids.addAll(module.getExerciseIds());
        }
        List<Exercise> missing = new ArrayList<>();
        for (UUID id : ids) {
            if (catalog.apply(id).isEmpty()) {
                missing.add(fileExercises.get(id));
            }
        }
        return missing;
    }

    private static ModuleLibraryFile toFile(List<TherapyModule> modules,
                                            Function<UUID, Optional<Exercise>> catalog) {
        if (modules == null || modules.isEmpty()) {
            throw new IllegalArgumentException(MODULES_REQUIRED_MESSAGE);
        }
        Objects.requireNonNull(catalog, CATALOG_REQUIRED_MESSAGE);
        // Each exercise once, in the order of first use, even if two modules share it (D-04).
        Set<UUID> ids = new LinkedHashSet<>();
        List<ItemData> moduleData = new ArrayList<>();
        for (TherapyModule module : modules) {
            if (module == null) {
                throw new IllegalArgumentException(MODULE_REQUIRED_MESSAGE);
            }
            ids.addAll(module.getExerciseIds());
            moduleData.add(ProtocolFileStore.toData(module));
        }
        List<ExerciseData> exercises = new ArrayList<>();
        for (UUID id : ids) {
            Exercise exercise = catalog.apply(id).orElseThrow(
                    () -> new IllegalArgumentException(EXERCISE_NOT_IN_CATALOG_MESSAGE + id));
            exercises.add(ProtocolFileStore.toData(exercise));
        }
        return new ModuleLibraryFile(ModuleLibraryFile.FORMAT_VERSION, exercises, moduleData);
    }
}