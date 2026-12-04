package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests that do not need the JavaFX toolkit. Loading a real view is checked by running the
 * application (mvn javafx:run), as the Definition of Done asks for UI stories.
 */
class ViewLoaderTest {

    private static final String MISSING_VIEW = "no-such-view.fxml";

    private final ViewLoader viewLoader = new ViewLoader(type -> null);

    @Test
    void rejectsNullControllerFactory() {
        assertThrows(IllegalArgumentException.class, () -> new ViewLoader(null));
    }

    @Test
    void missingViewIsReportedWithItsName() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> viewLoader.load(MISSING_VIEW));
        assertTrue(e.getMessage().endsWith(MISSING_VIEW));
    }

    @ParameterizedTest
    @ValueSource(strings = {"main-view.fxml", "catalog-view.fxml", "protocols-view.fxml"})
    void mainWindowViewsAreInTheViewsFolder(String fxmlFileName) {
        assertNotNull(ViewLoader.class.getResource(ViewLoader.VIEWS_FOLDER + fxmlFileName));
    }
    @Test
    void commonStylesheetIsInTheViewsFolder() {
        assertNotNull(ViewLoader.class.getResource(ViewLoader.VIEWS_FOLDER + ViewLoader.STYLESHEET),
                "D-35: every view loads " + ViewLoader.STYLESHEET);
    }
}
