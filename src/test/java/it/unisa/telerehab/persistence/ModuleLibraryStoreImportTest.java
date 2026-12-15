package it.unisa.telerehab.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ExerciseCatalog;

/**
 * Reading a Clinical Module Library file (US-50, A-27, D-19): the modules come back with their
 * exercises and values, a name already present is skipped and reported, the exercises missing in
 * the catalog are returned, and a wrong file is refused with a clear message. Nothing changes.
 */
class ModuleLibraryStoreImportTest {

    @TempDir
    Path folder;

    private final ModuleLibraryStore store = new ModuleLibraryStore();
    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private Exercise walk;
    private Exercise squat;
    private Exercise stretch;
    private TherapyModule warmUp;
    private TherapyModule coolDown;
    private Path library;

    @BeforeEach
    void setUp() throws IOException {
        walk = exercise("Walk");
        squat = exercise("Squat");
        stretch = exercise("Stretch");
        catalog.add(walk);
        catalog.add(squat);
        catalog.add(stretch);
        warmUp = new TherapyModule("Warm-up", List.of(
                new ExerciseItem(walk.getId(), ParameterOverrides.of(45, null, null)),
                new ExerciseItem(squat.getId())));
        coolDown = new TherapyModule("Cool-down", List.of(
                new ExerciseItem(walk.getId()), new ExerciseItem(stretch.getId())));
        library = folder.resolve("library.json");
        store.export(List.of(warmUp, coolDown), catalog::findById, library);
    }

    @Test
    void modulesComeBackWithTheirExercisesAndValues() throws IOException {
        ModuleLibraryStore.ImportResult result = store.read(library, catalog::findById, List.of());

        assertEquals(List.of("Warm-up", "Cool-down"), names(result.modules()));
        TherapyModule read = result.modules().get(0);
        assertEquals(warmUp.getExerciseIds(), read.getExerciseIds());
        assertEquals(Optional.of(45),
                read.getExercises().get(0).getOverrides().getDurationSeconds());
        assertTrue(result.skippedNames().isEmpty());
        assertTrue(result.missingExercises().isEmpty(), "every exercise is in the catalog");
    }

    @Test
    void moduleWithANameAlreadyPresentIsSkippedAndReported() throws IOException {
        ModuleLibraryStore.ImportResult result =
                store.read(library, catalog::findById, List.of(" warm-UP "));

        assertEquals(List.of("Cool-down"), names(result.modules()));
        assertEquals(List.of("Warm-up"), result.skippedNames());
    }

    @Test
    void secondModuleWithTheSameNameInTheFileIsSkipped() throws IOException {
        TherapyModule otherWarmUp = new TherapyModule("Warm-up", List.of(
                new ExerciseItem(stretch.getId()), new ExerciseItem(squat.getId())));
        store.export(List.of(warmUp, otherWarmUp), catalog::findById, library);

        ModuleLibraryStore.ImportResult result = store.read(library, catalog::findById, List.of());

        assertEquals(1, result.modules().size());
        assertEquals(warmUp.getExerciseIds(), result.modules().get(0).getExerciseIds());
        assertEquals(List.of("Warm-up"), result.skippedNames());
    }

    @Test
    void allNamesPresentMeansNothingToAdd() throws IOException {
        ModuleLibraryStore.ImportResult result =
                store.read(library, catalog::findById, List.of("Warm-up", "Cool-down"));

        assertTrue(result.modules().isEmpty());
        assertEquals(List.of("Warm-up", "Cool-down"), result.skippedNames());
    }

    @Test
    void exercisesMissingInTheCatalogAreReturnedWithTheDataOfTheFile() throws IOException {
        Function<UUID, Optional<Exercise>> onlyWalk =
                id -> id.equals(walk.getId()) ? Optional.of(walk) : Optional.empty();

        ModuleLibraryStore.ImportResult result = store.read(library, onlyWalk, List.of());

        assertEquals(List.of("Squat", "Stretch"),
                result.missingExercises().stream().map(Exercise::getName).toList());
        assertEquals(squat.getId(), result.missingExercises().get(0).getId());
    }

    @Test
    void exercisesOfASkippedModuleAreNotReturned() throws IOException {
        Function<UUID, Optional<Exercise>> onlyWalk =
                id -> id.equals(walk.getId()) ? Optional.of(walk) : Optional.empty();

        ModuleLibraryStore.ImportResult result =
                store.read(library, onlyWalk, List.of("Cool-down"));

        assertEquals(List.of("Squat"),
                result.missingExercises().stream().map(Exercise::getName).toList());
    }

    @Test
    void protocolFileIsRefused() throws IOException {
        TherapyProtocol protocol = new TherapyProtocol("Cardio", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(walk.getId());
        Path protocolFile = folder.resolve("protocol.json");
        new ProtocolFileStore().save(protocol, catalog::findById, protocolFile);

        assertInvalid(protocolFile, ModuleLibraryStore.NOT_A_LIBRARY_FILE_MESSAGE);
    }

    @Test
    void textThatIsNotJsonIsRefused() throws IOException {
        assertInvalid(write("not a library"), ModuleLibraryStore.NOT_A_LIBRARY_FILE_MESSAGE);
        assertInvalid(write(""), ModuleLibraryStore.NOT_A_LIBRARY_FILE_MESSAGE);
    }

    @Test
    void unsupportedVersionIsRefused() throws IOException {
        String text = Files.readString(library, StandardCharsets.UTF_8)
                .replace("\"formatVersion\": 1", "\"formatVersion\": 99");

        assertInvalid(write(text), ModuleLibraryStore.UNSUPPORTED_VERSION_MESSAGE);
    }

    @Test
    void moduleWithOneExerciseIsRefusedAsInvalidData() throws IOException {
        String text = "{\"formatVersion\": 1, \"exercises\": [], \"modules\": ["
                + "{\"type\": \"module\", \"moduleName\": \"Solo\", \"moduleExercises\": ["
                + "{\"type\": \"exercise\", \"exerciseId\": \"" + walk.getId() + "\"}]}]}";

        assertInvalid(write(text), ModuleLibraryStore.INVALID_DATA_MESSAGE);
    }

    @Test
    void exerciseNeitherInTheFileNorInTheCatalogIsRefused() throws IOException {
        // The module points to an exercise that the file does not contain.
        String text = Files.readString(library, StandardCharsets.UTF_8).replace(
                "\"exerciseId\": \"" + squat.getId(),
                "\"exerciseId\": \"" + UUID.randomUUID());

        assertInvalid(write(text), ProtocolFileStore.UNKNOWN_EXERCISE_MESSAGE);
    }

    private void assertInvalid(Path file, String messageStart) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> store.read(file, catalog::findById, List.of()));
        assertTrue(e.getMessage().startsWith(messageStart), e.getMessage());
    }

    private Path write(String text) throws IOException {
        Path file = folder.resolve("written.json");
        Files.writeString(file, text, StandardCharsets.UTF_8);
        return file;
    }

    private static List<String> names(List<TherapyModule> modules) {
        return modules.stream().map(TherapyModule::getName).toList();
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .id(UUID.randomUUID())
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(60)
                .intensity(4)
                .maxSafeHeartRate(130)
                .build();
    }
}