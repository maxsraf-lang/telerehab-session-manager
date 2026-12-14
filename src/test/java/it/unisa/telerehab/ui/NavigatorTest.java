package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Tests of {@link Navigator} (B-24, US-60), without JavaFX. */
class NavigatorTest {

    @Test
    void showPassesTheScreenToTheAttachedDestination() {
        List<Screen> shown = new ArrayList<>();
        Navigator navigator = new Navigator();
        navigator.attach(shown::add);
        navigator.show(Screen.CATALOG);
        navigator.show(Screen.HOME);
        assertEquals(List.of(Screen.CATALOG, Screen.HOME), shown);
    }

    @Test
    void showBeforeAttachIsRefused() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new Navigator().show(Screen.HOME));
        assertEquals(Navigator.NOT_ATTACHED_MESSAGE, e.getMessage());
    }

    @Test
    void nullScreenIsRejected() {
        Navigator navigator = new Navigator();
        navigator.attach(screen -> { });
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> navigator.show(null));
        assertEquals(Navigator.SCREEN_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullDestinationIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Navigator().attach(null));
        assertEquals(Navigator.DESTINATION_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void theTabTextsAreThoseOfTheMainWindow() {
        assertEquals("Home", Screen.HOME.getTabText());
        assertEquals("Catalog", Screen.CATALOG.getTabText());
        assertEquals("Protocols", Screen.PROTOCOLS.getTabText());
    }
}