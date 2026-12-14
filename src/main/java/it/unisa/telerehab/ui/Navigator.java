package it.unisa.telerehab.ui;

import java.util.function.Consumer;

/**
 * Lets a view show another screen of the main window (US-60, B-24): the Home entries open the
 * Catalog or the Protocols tab, and the Home button (B-25) goes back to Home.
 * <p>
 * The controllers are created while the main window is being loaded, before its tabs exist. So
 * they receive this object in the constructor, and {@code MainApp} tells it how to show a screen
 * with {@link #attach} once the window is loaded. Controllers depend only on this class, not on
 * the TabPane of the main window (low coupling), and it can be tested without JavaFX.
 */
public final class Navigator {

    static final String SCREEN_REQUIRED_MESSAGE = "Screen is required.";
    static final String DESTINATION_REQUIRED_MESSAGE = "The way to show a screen is required.";
    static final String NOT_ATTACHED_MESSAGE = "The main window is not ready yet.";

    private Consumer<Screen> destination;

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
}