package it.unisa.telerehab.ui;

import javafx.fxml.FXML;

/**
 * Controller of {@code home-view.fxml}, the home screen shown at start-up (US-60, B-24, D-38).
 * It replaces the Pre-Game {@code hello-view.fxml}. Its entries open the Catalog and the
 * Protocols screens; the dashboard panels (B-27, B-29) will be added to this view.
 */
public class HomeController {

    static final String NAVIGATOR_REQUIRED_MESSAGE = "Navigator is required.";

    private final Navigator navigator;

    /**
     * @param navigator shows the other screens of the main window, not null
     * @throws IllegalArgumentException if {@code navigator} is null
     */
    public HomeController(Navigator navigator) {
        if (navigator == null) {
            throw new IllegalArgumentException(NAVIGATOR_REQUIRED_MESSAGE);
        }
        this.navigator = navigator;
    }

    @FXML
    void onCatalog() {
        navigator.show(Screen.CATALOG);
    }

    @FXML
    void onProtocols() {
        navigator.show(Screen.PROTOCOLS);
    }

    /**
     * "Start a session": a session starts from an exercise of the catalog (Start session button,
     * D-13), so the Catalog is opened, where the clinician selects the exercise.
     */
    @FXML
    void onStartSession() {
        navigator.show(Screen.CATALOG);
    }
}