package it.unisa.telerehab.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Tests of the Home button (B-25, US-60): it goes back to the home screen, and every screen
 * other than the Home includes it, with no inline style.
 */
class HomeButtonControllerTest {

    private static final String INCLUDE = "<fx:include source=\"home-button.fxml\"/>";

    private static String read(String fileName) throws IOException {
        try (InputStream in = HomeButtonControllerTest.class
                .getResourceAsStream(ViewLoader.VIEWS_FOLDER + fileName)) {
            assertTrue(in != null, fileName + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void homeShowsTheHomeScreen() {
        List<Screen> shown = new ArrayList<>();
        Navigator navigator = new Navigator();
        navigator.attach(shown::add);
        new HomeButtonController(navigator).onHome();
        assertEquals(List.of(Screen.HOME), shown);
    }

    @Test
    void nullNavigatorIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new HomeButtonController(null));
        assertEquals(HomeButtonController.NAVIGATOR_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void theButtonViewUsesItsControllerAndNoInlineStyle() throws IOException {
        String button = read("home-button.fxml");
        assertTrue(button.contains("fx:controller=\"it.unisa.telerehab.ui.HomeButtonController\""));
        assertTrue(button.contains("#onHome"));
        assertTrue(!button.contains("style=\""));
    }

    @Test
    void theCatalogIncludesTheHomeButton() throws IOException {
        assertTrue(read("catalog-view.fxml").contains(INCLUDE));
    }

    @Test
    void theProtocolsIncludeTheHomeButton() throws IOException {
        assertTrue(read("protocols-view.fxml").contains(INCLUDE));
    }
}