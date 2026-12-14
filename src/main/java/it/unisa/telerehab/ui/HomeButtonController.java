package it.unisa.telerehab.ui;

import javafx.fxml.FXML;

/**
 * Controller of {@code home-button.fxml}, the Home button that every screen includes
 * (US-60, B-25): it goes back to the home screen. One small view reused with
 * {@code <fx:include>}, so the button looks and works the same everywhere and the Catalog and
 * Protocols controllers do not change.
 */
public class HomeButtonController {

    static final String NAVIGATOR_REQUIRED_MESSAGE = "Navigator is required.";

    private final Navigator navigator;

    /**
     * @param navigator shows the home screen, not null
     * @throws IllegalArgumentException if {@code navigator} is null
     */
    public HomeButtonController(Navigator navigator) {
        if (navigator == null) {
            throw new IllegalArgumentException(NAVIGATOR_REQUIRED_MESSAGE);
        }
        this.navigator = navigator;
    }

    @FXML
    void onHome() {
        navigator.show(Screen.HOME);
    }
}