package it.unisa.telerehab.ui;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/** Tests of {@link Navigator} (B-24, B-27, US-60), without JavaFX. */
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

    @Test
    void ofTabTextFindsTheScreen() {
        assertEquals(Screen.HOME, Screen.ofTabText("Home"));
        assertEquals(Screen.PROTOCOLS, Screen.ofTabText("Protocols"));
        assertNull(Screen.ofTabText("Unknown"));
    }

    @Test
    void shownTellsOnlyTheListenersOfThatScreen() {
        List<String> calls = new ArrayList<>();
        Navigator navigator = new Navigator();
        navigator.addShowListener(Screen.HOME, () -> calls.add("home"));
        navigator.addShowListener(Screen.CATALOG, () -> calls.add("catalog"));
        navigator.shown(Screen.HOME);
        navigator.shown(Screen.PROTOCOLS);
        navigator.shown(Screen.HOME);
        assertEquals(List.of("home", "home"), calls);
    }

    @Test
    void shownWithoutListenersDoesNothing() {
        new Navigator().shown(Screen.CATALOG);
    }

    @Test
    void nullShowListenerIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Navigator().addShowListener(Screen.HOME, null));
        assertEquals(Navigator.LISTENER_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullScreenOfAShowListenerIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Navigator().addShowListener(null, () -> { }));
        assertEquals(Navigator.SCREEN_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullShownScreenIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Navigator().shown(null));
        assertEquals(Navigator.SCREEN_REQUIRED_MESSAGE, e.getMessage());
    }
}