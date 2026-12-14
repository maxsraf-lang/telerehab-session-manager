package it.unisa.telerehab.app;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import it.unisa.telerehab.ui.Navigator;
import it.unisa.telerehab.ui.ViewLoader;
import javafx.application.Platform;

/**
 * B-32: loads every FXML view of the application with the same controllers and services as
 * {@link MainApp}, so a broken view (a wrong fx:id, a missing handler, a controller not
 * registered, a typo in the XML) makes {@code mvn test}, the pre-push hook and the CI fail,
 * instead of being found only when the application is started.
 * <p>
 * The views are found in the resource folder, so a new view is tested without changing this
 * class. JavaFX is started once; in the CI it runs on a virtual display (xvfb-run, ci.yml).
 */
class AllViewsLoadTest {

    static final String VIEWS_FOLDER = "/it/unisa/telerehab/ui/";
    static final String FXML_EXTENSION = ".fxml";
    /**
     * A view used to find the folder of the views. The folder itself cannot be asked for: the
     * test classes of the package {@code ui} have the same folder name in target/test-classes,
     * so the class loader could return that folder, which has no FXML file.
     */
    static final String ANCHOR_VIEW = "main-view.fxml";
    static final long TIMEOUT_SECONDS = 10;
    /** Views that must exist; the folder search must find at least these. */
    static final List<String> EXPECTED_VIEWS = List.of(
            "main-view.fxml", "home-view.fxml", "home-button.fxml", "catalog-view.fxml",
            "exercise-form-view.fxml", "protocols-view.fxml", "protocol-form-view.fxml",
            "start-session-view.fxml", "session-monitor-view.fxml");

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown(); // started by another test class in the same JVM
        }
        assertTrue(started.await(TIMEOUT_SECONDS, TimeUnit.SECONDS), "JavaFX did not start");
        Platform.setImplicitExit(false);
    }

    /** @return the file names of all the FXML views in the resource folder, sorted */
    static List<String> viewFileNames() throws IOException, URISyntaxException {
        URL anchor = AllViewsLoadTest.class.getResource(VIEWS_FOLDER + ANCHOR_VIEW);
        assertNotNull(anchor, "View not found: " + VIEWS_FOLDER + ANCHOR_VIEW);
        Path folder = Path.of(anchor.toURI()).getParent();
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(FXML_EXTENSION))
                    .sorted()
                    .toList();
        }
    }

    @Test
    void theSearchFindsEveryKnownView() throws IOException, URISyntaxException {
        assertTrue(viewFileNames().containsAll(EXPECTED_VIEWS),
                "Found " + viewFileNames() + ", expected at least " + EXPECTED_VIEWS);
    }

    /** One test per view, named after the file, so the report says which view is broken. */
    @TestFactory
    Stream<DynamicTest> everyViewLoads() throws IOException, URISyntaxException {
        List<String> views = viewFileNames();
        assertTrue(!views.isEmpty(), "No FXML view found");
        return views.stream()
                .map(fileName -> DynamicTest.dynamicTest(fileName, () -> assertLoads(fileName)));
    }

    /**
     * Loads one view on the JavaFX thread, as the application does, with a fresh set of
     * services and controllers.
     */
    private static void assertLoads(String fileName) throws Exception {
        CompletableFuture<Object> root = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                ViewLoader viewLoader = MainApp.createViewLoader(new Navigator());
                root.complete(viewLoader.load(fileName).root());
            } catch (Throwable e) {
                root.completeExceptionally(e);
            }
        });
        try {
            assertNotNull(root.get(TIMEOUT_SECONDS, TimeUnit.SECONDS), fileName + " has no root");
        } catch (ExecutionException e) {
            fail(fileName + " does not load: " + e.getCause(), e.getCause());
        }
    }
}