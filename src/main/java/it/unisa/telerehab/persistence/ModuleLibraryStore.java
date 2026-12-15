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
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.persistence.ProtocolFile.ExerciseData;
import it.unisa.telerehab.persistence.ProtocolFile.ItemData;

/**
 * Exports Therapy Modules to a Clinical Module Library file (US-49, A-26), so a clinician can
 * share standard blocks such as "Warm-up" with colleagues.
 * <p>
 * The file is JSON written with Gson (D-44) and contains the selected modules and the data of
 * every exercise they use, once each. The conversion of exercises and modules is the one of
 * {@link ProtocolFileStore}, written once in this package; the model knows nothing about JSON.
 */
public final class ModuleLibraryStore {

    public static final String MODULES_REQUIRED_MESSAGE = "Select at least one module to export.";
    public static final String MODULE_REQUIRED_MESSAGE = "Module to export is required.";
    public static final String CATALOG_REQUIRED_MESSAGE = "Catalog lookup is required.";
    public static final String FILE_REQUIRED_MESSAGE = "File is required.";
    public static final String EXERCISE_NOT_IN_CATALOG_MESSAGE =
            "A module uses an exercise that is not in the catalog: ";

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