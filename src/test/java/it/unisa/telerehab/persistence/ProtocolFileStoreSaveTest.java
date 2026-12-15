package it.unisa.telerehab.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ExerciseCatalog;

/**
 * Saving a protocol to a JSON file (US-47, A-24, D-18, D-44): the file contains the protocol,
 * its modules, the changed parameters and the data of every exercise it uses.
 */
class ProtocolFileStoreSaveTest {

    @TempDir
    Path folder;

    private final ProtocolFileStore store = new ProtocolFileStore();
    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private Exercise walk;
    private Exercise squat;
    private TherapyProtocol protocol;

    @BeforeEach
    void setUp() {
        walk = Exercise.builder()
                .name("Walk")
                .district(AnatomicalDistrict.CARDIO)
                .durationSeconds(60)
                .intensity(3)
                .maxSafeHeartRate(120)
                .tags(EnumSet.of(ClinicalTag.LOW_IMPACT))
                .build();
        squat = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
        catalog.add(walk);
        catalog.add(squat);

        protocol = new TherapyProtocol("Cardio start", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(walk.getId());
        protocol.addExercise(squat.getId());
        protocol.setOverrides(1, ParameterOverrides.of(null, 12, null));
        protocol.insertItem(2, new TherapyModule("Warm-up",
                List.of(new ExerciseItem(walk.getId()), new ExerciseItem(squat.getId()))));
    }

    @Test
    void writesTheFileChosenByTheUser() throws IOException {
        Path file = folder.resolve("cardio.json");

        store.save(protocol, catalog::findById, file);

        assertTrue(Files.exists(file));
        assertEquals(store.toJson(protocol, catalog::findById),
                Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void savesNameProfileAndFormatVersion() {
        JsonObject json = saved();

        assertEquals("Cardio start", json.get("name").getAsString());
        assertEquals("CARDIAC_REHAB", json.get("targetProfile").getAsString());
        assertEquals(ProtocolFile.FORMAT_VERSION, json.get("formatVersion").getAsInt());
    }

    @Test
    void savesEveryUsedExerciseOnceWithAllItsData() {
        JsonArray exercises = saved().getAsJsonArray("exercises");

        assertEquals(2, exercises.size(), "walk and squat are used twice but saved once");
        JsonObject first = exercises.get(0).getAsJsonObject();
        assertEquals(walk.getId().toString(), first.get("id").getAsString());
        assertEquals("Walk", first.get("name").getAsString());
        assertEquals("CARDIO", first.get("district").getAsString());
        assertEquals(60, first.get("durationSeconds").getAsInt());
        assertEquals(3, first.get("intensity").getAsInt());
        assertEquals(120, first.get("maxSafeHeartRate").getAsInt());
        assertEquals("LOW_IMPACT", first.getAsJsonArray("tags").get(0).getAsString());
    }

    @Test
    void aRepetitionExerciseHasRepetitionsAndNoDuration() {
        JsonObject second = saved().getAsJsonArray("exercises").get(1).getAsJsonObject();

        assertEquals(10, second.get("targetRepetitions").getAsInt());
        assertFalse(second.has("durationSeconds"));
    }

    @Test
    void savesTheItemsInOrderWithTheChangedParametersOnly() {
        JsonArray items = saved().getAsJsonArray("items");

        assertEquals(3, items.size());
        JsonObject first = items.get(0).getAsJsonObject();
        assertEquals("exercise", first.get("type").getAsString());
        assertEquals(walk.getId().toString(), first.get("exerciseId").getAsString());
        assertFalse(first.has("overrides"), "no overrides: the catalog values apply");
        JsonObject second = items.get(1).getAsJsonObject();
        assertEquals(12, second.getAsJsonObject("overrides").get("targetRepetitions").getAsInt());
    }

    @Test
    void savesAModuleWithItsNameAndExercises() {
        JsonObject module = saved().getAsJsonArray("items").get(2).getAsJsonObject();

        assertEquals("module", module.get("type").getAsString());
        assertEquals("Warm-up", module.get("moduleName").getAsString());
        JsonArray moduleExercises = module.getAsJsonArray("moduleExercises");
        assertEquals(2, moduleExercises.size());
        assertEquals(squat.getId().toString(),
                moduleExercises.get(1).getAsJsonObject().get("exerciseId").getAsString());
    }

    @Test
    void anExerciseMissingFromTheCatalogIsRefused() {
        Function<UUID, Optional<Exercise>> emptyCatalog = id -> Optional.empty();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> store.save(protocol, emptyCatalog, folder.resolve("x.json")));

        assertTrue(error.getMessage().startsWith(
                ProtocolFileStore.EXERCISE_NOT_IN_CATALOG_MESSAGE));
        assertFalse(Files.exists(folder.resolve("x.json")), "nothing is written");
    }

    private JsonObject saved() {
        return JsonParser.parseString(store.toJson(protocol, catalog::findById))
                .getAsJsonObject();
    }
}