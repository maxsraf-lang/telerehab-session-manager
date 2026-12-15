package it.unisa.telerehab.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.service.ExerciseCatalog;

/**
 * Export of Therapy Modules to a Clinical Module Library file (US-49, A-26, D-44): only the given
 * modules, with the data of every exercise they use, once each.
 */
class ModuleLibraryStoreExportTest {

    @TempDir
    Path folder;

    private final ModuleLibraryStore store = new ModuleLibraryStore();
    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private Exercise walk;
    private Exercise squat;
    private Exercise stretch;
    private TherapyModule warmUp;
    private TherapyModule coolDown;

    @BeforeEach
    void setUp() {
        walk = exercise("Walk", 60);
        squat = exercise("Squat", 30);
        stretch = exercise("Stretch", 20);
        catalog.add(walk);
        catalog.add(squat);
        catalog.add(stretch);
        warmUp = new TherapyModule("Warm-up", List.of(
                new ExerciseItem(walk.getId(), ParameterOverrides.of(45, null, null)),
                new ExerciseItem(squat.getId())));
        coolDown = new TherapyModule("Cool-down", List.of(
                new ExerciseItem(walk.getId()), new ExerciseItem(stretch.getId())));
    }

    @Test
    void writesTheFileChosenByTheUser() throws IOException {
        Path file = folder.resolve("library.json");

        store.export(List.of(warmUp), catalog::findById, file);

        assertTrue(Files.exists(file));
        assertEquals(store.toJson(List.of(warmUp), catalog::findById),
                Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void onlyTheGivenModulesAreExported() {
        JsonObject json = json(List.of(coolDown));

        JsonArray modules = json.getAsJsonArray("modules");
        assertEquals(1, modules.size());
        assertEquals("Cool-down", modules.get(0).getAsJsonObject().get("moduleName").getAsString());
        assertEquals(ModuleLibraryFile.FORMAT_VERSION, json.get("formatVersion").getAsInt());
    }

    @Test
    void everyExerciseIsWrittenOnceEvenIfTwoModulesShareIt() {
        JsonArray exercises = json(List.of(warmUp, coolDown)).getAsJsonArray("exercises");

        List<String> names = new ArrayList<>();
        exercises.forEach(e -> names.add(e.getAsJsonObject().get("name").getAsString()));
        assertEquals(List.of("Walk", "Squat", "Stretch"), names);
    }

    @Test
    void moduleKeepsItsExercisesAndTheValuesChangedInTheProtocol() {
        JsonObject module = json(List.of(warmUp)).getAsJsonArray("modules").get(0)
                .getAsJsonObject();

        JsonArray items = module.getAsJsonArray("moduleExercises");
        assertEquals(2, items.size());
        JsonObject first = items.get(0).getAsJsonObject();
        assertEquals(walk.getId().toString(), first.get("exerciseId").getAsString());
        assertEquals(45, first.getAsJsonObject("overrides").get("durationSeconds").getAsInt());
        assertFalse(items.get(1).getAsJsonObject().has("overrides"));
    }

    @Test
    void noModuleIsRejectedAndNoFileIsWritten() {
        Path file = folder.resolve("empty.json");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> store.export(List.of(), catalog::findById, file));

        assertEquals(ModuleLibraryStore.MODULES_REQUIRED_MESSAGE, e.getMessage());
        assertFalse(Files.exists(file));
    }

    @Test
    void exerciseMissingFromTheCatalogIsRejectedAndNoFileIsWritten() {
        Path file = folder.resolve("missing.json");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> store.export(List.of(warmUp), id -> Optional.empty(), file));

        assertTrue(e.getMessage().startsWith(ModuleLibraryStore.EXERCISE_NOT_IN_CATALOG_MESSAGE));
        assertFalse(Files.exists(file));
    }

    @Test
    void nullArgumentsAreRejected() {
        Path file = folder.resolve("null.json");
        List<TherapyModule> withNull = new ArrayList<>();
        withNull.add(null);

        assertThrows(IllegalArgumentException.class,
                () -> store.export(withNull, catalog::findById, file));
        assertThrows(IllegalArgumentException.class,
                () -> store.export(null, catalog::findById, file));
        assertThrows(NullPointerException.class,
                () -> store.export(List.of(warmUp), catalog::findById, null));
    }

    private JsonObject json(List<TherapyModule> modules) {
        return JsonParser.parseString(store.toJson(modules, catalog::findById)).getAsJsonObject();
    }

    private static Exercise exercise(String name, int seconds) {
        return Exercise.builder()
                .id(UUID.randomUUID())
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(seconds)
                .intensity(4)
                .maxSafeHeartRate(130)
                .build();
    }
}