package it.unisa.telerehab.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import edu.unisa.medsim.ClinicalProfileRegistry;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;

/**
 * Loading a protocol from a JSON file (US-48, A-25, D-18): the loaded protocol is identical to
 * the saved one, missing exercises are added to the catalog, a name already in use is rejected
 * and an invalid file gives a clear message. When loading fails nothing changes.
 */
class ProtocolFileStoreLoadTest {

    @TempDir
    Path folder;

    private final ProtocolFileStore store = new ProtocolFileStore();
    private final ClinicalProfileRegistry profiles = new ClinicalProfileRegistry();
    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final ProtocolService protocols = new ProtocolService();
    private Exercise walk;
    private Exercise squat;
    private TherapyProtocol saved;
    private Path file;

    /** Another session: an empty catalog and no protocols, where the file is loaded. */
    private final ExerciseCatalog otherCatalog = new ExerciseCatalog();
    private final ProtocolService otherProtocols = new ProtocolService();

    @BeforeEach
    void setUp() throws IOException {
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

        saved = protocols.create("Cardio start", ClinicalProfileType.CARDIAC_REHAB);
        saved.addExercise(walk.getId());
        saved.addExercise(squat.getId());
        saved.setOverrides(1, ParameterOverrides.of(null, 12, null));
        saved.insertItem(2, new TherapyModule("Warm-up",
                List.of(new ExerciseItem(walk.getId()), new ExerciseItem(squat.getId()))));

        file = folder.resolve("cardio.json");
        store.save(saved, catalog::findById, file);
    }

    // ---------- Round trip ----------

    @Test
    void theLoadedProtocolIsIdenticalToTheSavedOne() throws IOException {
        TherapyProtocol loaded = load(file);

        assertEquals(saved.getName(), loaded.getName());
        assertEquals(saved.getTargetProfile().name(), loaded.getTargetProfile().name());
        assertEquals(saved.getItems().size(), loaded.getItems().size());
        assertEquals(store.toJson(saved, catalog::findById),
                store.toJson(loaded, otherCatalog::findById),
                "saving the loaded protocol gives the same file: items, modules, overrides");
    }

    @Test
    void theLoadedProtocolIsAddedToTheProtocols() throws IOException {
        TherapyProtocol loaded = load(file);

        assertEquals(List.of(loaded), otherProtocols.getAll());
    }

    // ---------- Catalog (D-18) ----------

    @Test
    void exercisesMissingInTheCatalogAreAddedWithTheirData() throws IOException {
        load(file);

        assertEquals(2, otherCatalog.getAll().size());
        Exercise added = otherCatalog.findById(squat.getId()).orElseThrow();
        assertEquals("Squat", added.getName());
        assertEquals(10, added.getTargetRepetitions());
        assertEquals(130, added.getMaxSafeHeartRate());
        assertEquals(EnumSet.of(ClinicalTag.LOW_IMPACT),
                otherCatalog.findById(walk.getId()).orElseThrow().getTags());
    }

    @Test
    void exercisesAlreadyInTheCatalogAreNotAddedAgain() throws IOException {
        ProtocolService emptyProtocols = new ProtocolService();

        store.load(file, catalog, emptyProtocols, profiles::findByName);

        assertEquals(2, catalog.getAll().size());
    }

    // ---------- Name already in use ----------

    @Test
    void aProtocolWithAnExistingNameIsRejectedAndNothingChanges() {
        ExerciseCatalog emptyCatalog = new ExerciseCatalog();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> store.load(file, emptyCatalog, protocols, profiles::findByName));

        assertTrue(error.getMessage().startsWith(ProtocolService.DUPLICATE_NAME_MESSAGE));
        assertEquals(1, protocols.getAll().size());
        assertTrue(emptyCatalog.getAll().isEmpty(), "no exercise is added");
    }

    // ---------- Invalid files: clear message, nothing changes ----------

    @Test
    void aFileThatIsNotJsonGivesAClearMessage() throws IOException {
        assertInvalid(write("this is not a protocol"),
                ProtocolFileStore.NOT_A_PROTOCOL_FILE_MESSAGE);
    }

    @Test
    void anEmptyFileGivesAClearMessage() throws IOException {
        assertInvalid(write(""), ProtocolFileStore.NOT_A_PROTOCOL_FILE_MESSAGE);
    }

    @Test
    void aFileOfAnotherVersionIsRejected() throws IOException {
        assertInvalid(modified(json -> json.addProperty("formatVersion", 2)),
                ProtocolFileStore.UNSUPPORTED_VERSION_MESSAGE);
    }

    @Test
    void anUnknownProfileIsRejected() throws IOException {
        assertInvalid(modified(json -> json.addProperty("targetProfile", "ASTRONAUT")),
                ProtocolFileStore.UNKNOWN_PROFILE_MESSAGE);
    }

    @Test
    void anExerciseWithAnInvalidValueIsRejected() throws IOException {
        assertInvalid(modified(json -> exercise(json, 0).addProperty("intensity", 99)),
                ProtocolFileStore.INVALID_DATA_MESSAGE);
    }

    @Test
    void anItemWithAnExerciseNotInTheFileIsRejected() throws IOException {
        Path broken = modified(json -> json.getAsJsonArray("exercises").remove(1));

        assertInvalid(broken, ProtocolFileStore.UNKNOWN_EXERCISE_MESSAGE);
    }

    @Test
    void aMissingFileGivesAnIoError() {
        assertThrows(NoSuchFileException.class, () -> load(folder.resolve("missing.json")));
    }

    // ---------- Helpers ----------

    private TherapyProtocol load(Path protocolFile) throws IOException {
        return store.load(protocolFile, otherCatalog, otherProtocols, profiles::findByName);
    }

    private void assertInvalid(Path invalidFile, String expectedStart) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> load(invalidFile));

        assertTrue(error.getMessage().startsWith(expectedStart), error.getMessage());
        assertTrue(otherProtocols.getAll().isEmpty(), "no protocol is added");
        assertTrue(otherCatalog.getAll().isEmpty(), "no exercise is added");
    }

    private Path write(String text) throws IOException {
        Path invalidFile = folder.resolve("invalid.json");
        Files.writeString(invalidFile, text, StandardCharsets.UTF_8);
        return invalidFile;
    }

    /** @return a copy of the saved file with one change, made on its JSON */
    private Path modified(Consumer<JsonObject> change) throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        change.accept(json);
        return write(json.toString());
    }

    private static JsonObject exercise(JsonObject json, int index) {
        return json.getAsJsonArray("exercises").get(index).getAsJsonObject();
    }
}