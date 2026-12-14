package it.unisa.telerehab.ui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lets a view show another screen of the main window (US-60, B-24): the Home entries open the
 * Catalog or the Protocols tab, and the Home button (B-25) goes back to Home.
 * <p>
 * The controllers are created while the main window is being loaded, before its tabs exist. So
 * they receive this object in the constructor, and {@code MainApp} tells it how to show a screen
 * with {@link #attach} once the window is loaded. Controllers depend only on this class, not on
 * the TabPane of the main window (low coupling), and it can be tested without JavaFX.
 * <p>
 * It is also an Observer subject (B-27): a view can ask to be told when its screen is shown, for
 * example the Home recomputes its dashboard every time it is opened.
 */
public final class Navigator {

    static final String SCREEN_REQUIRED_MESSAGE = "Screen is required.";
    static final String DESTINATION_REQUIRED_MESSAGE = "The way to show a screen is required.";
    static final String NOT_ATTACHED_MESSAGE = "The main window is not ready yet.";
    static final String LISTENER_REQUIRED_MESSAGE = "Listener is required.";

    private Consumer<Screen> destination;
    private final Map<Screen, List<Runnable>> showListeners = new EnumMap<>(Screen.class);

    /**
     * Called by {@code MainApp} when the main window is loaded.
     *
     * @param destination shows the given screen, for example by selecting its tab; not null
     * @throws IllegalArgumentException if {@code destination} is null
     */
    public void attach(Consumer<Screen> destination) {
        if (destination == null) {
            throw new IllegalArgumentException(DESTINATION_REQUIRED_MESSAGE);
        }
        this.destination = destination;
    }

    /**
     * Shows a screen of the main window.
     *
     * @param screen the screen to show, not null
     * @throws IllegalArgumentException if {@code screen} is null
     * @throws IllegalStateException    if the main window is not loaded yet
     */
    public void show(Screen screen) {
        if (screen == null) {
            throw new IllegalArgumentException(SCREEN_REQUIRED_MESSAGE);
        }
        if (destination == null) {
            throw new IllegalStateException(NOT_ATTACHED_MESSAGE);
        }
        destination.accept(screen);
    }

    /**
     * B-27: registers a listener called every time {@code screen} is shown.
     *
     * @param screen   the screen to watch, not null
     * @param listener called when the screen is shown, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public void addShowListener(Screen screen, Runnable listener) {
        if (screen == null) {
            throw new IllegalArgumentException(SCREEN_REQUIRED_MESSAGE);
        }
        if (listener == null) {
            throw new IllegalArgumentException(LISTENER_REQUIRED_MESSAGE);
        }
        showListeners.computeIfAbsent(screen, s -> new ArrayList<>()).add(listener);
    }

    /**
     * Called by {@code MainApp} every time a screen becomes visible, whether through
     * {@link #show} or because the user clicked its tab. Tells that screen's listeners.
     *
     * @param screen the screen now visible, not null
     * @throws IllegalArgumentException if {@code screen} is null
     */
    public void shown(Screen screen) {
        if (screen == null) {
            throw new IllegalArgumentException(SCREEN_REQUIRED_MESSAGE);
        }
        for (Runnable listener : showListeners.getOrDefault(screen, List.of())) {
            listener.run();
        }
    }
}