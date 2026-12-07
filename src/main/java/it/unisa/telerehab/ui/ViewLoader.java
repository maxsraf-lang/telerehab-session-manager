package it.unisa.telerehab.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Dialog;
import javafx.scene.layout.Region;
import javafx.util.Callback;

/**
 * Loads the FXML views of the application with the shared controller factory (task D-02).
 * <p>
 * Every view, including dialogs opened later by a controller (for example the exercise form,
 * B-07 and D-06), must be loaded through this class: a plain {@code new FXMLLoader(...)} would
 * not use the controller factory, and its controller would not receive the shared services.
 * A controller that opens other views asks for a {@code ViewLoader} in its constructor.
 */
public final class ViewLoader {

    static final String VIEWS_FOLDER = "/it/unisa/telerehab/ui/";
    static final String CONTROLLER_FACTORY_REQUIRED_MESSAGE = "Controller factory is required.";
    static final String VIEW_NOT_FOUND_MESSAGE = "FXML view not found: ";
    static final String VIEW_NOT_LOADED_MESSAGE = "Cannot load FXML view: ";
    /** Common stylesheet of every view, main window and dialogs (D-35, task A-17). */
    static final String STYLESHEET = "telerehab.css";
    static final String STYLESHEET_NOT_FOUND_MESSAGE = "Stylesheet not found: ";

    private final Callback<Class<?>, Object> controllerFactory;

    /**
     * @param controllerFactory factory used to create the controllers of every view, not null
     * @throws IllegalArgumentException if {@code controllerFactory} is null
     */
    public ViewLoader(Callback<Class<?>, Object> controllerFactory) {
        if (controllerFactory == null) {
            throw new IllegalArgumentException(CONTROLLER_FACTORY_REQUIRED_MESSAGE);
        }
        this.controllerFactory = controllerFactory;
    }

    /**
     * Loads a view from the {@value #VIEWS_FOLDER} resource folder.
     *
     * @param fxmlFileName file name only, for example {@code "exercise-form-view.fxml"}
     * @param <C>          type of the view's controller
     * @return the root node and the controller (null if the view declares no controller)
     * @throws IllegalStateException if the file does not exist
     * @throws UncheckedIOException  if the file cannot be read or parsed
     */
    public <C> LoadedView<C> load(String fxmlFileName) {
        URL viewUrl = ViewLoader.class.getResource(VIEWS_FOLDER + fxmlFileName);
        if (viewUrl == null) {
            throw new IllegalStateException(VIEW_NOT_FOUND_MESSAGE + fxmlFileName);
        }
        FXMLLoader loader = new FXMLLoader(viewUrl);
        loader.setControllerFactory(controllerFactory);
        try {
            Parent root = loader.load();
            root.getStylesheets().add(stylesheetUrl()); // A-17
            C controller = loader.getController();
            return new LoadedView<>(root, controller);
        } catch (IOException e) {
            throw new UncheckedIOException(VIEW_NOT_LOADED_MESSAGE + fxmlFileName, e);
        }
    }

    /**
     * Prepares a dialog created in code, such as an {@code Alert}: it does not pass through
     * {@link #load} and is shown in a scene of its own, so it gets the common stylesheet here
     * (D-35, A-15). Its minimum height follows its content, otherwise JavaFX cuts long texts
     * with "...".
     *
     * @param dialog the dialog to prepare, not null
     */
    public static void style(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(stylesheetUrl());
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
    }

    // A-17
    /**
     * The common stylesheet is added to the root of every view, not only to the main scene,
     * because the dialogs are shown in a scene of their own (D-35).
     *
     * @return the URL of {@value #STYLESHEET}
     * @throws IllegalStateException if the stylesheet is missing from the resources
     */
    private static String stylesheetUrl() {
        URL url = ViewLoader.class.getResource(VIEWS_FOLDER + STYLESHEET);
        if (url == null) {
            throw new IllegalStateException(STYLESHEET_NOT_FOUND_MESSAGE + STYLESHEET);
        }
        return url.toExternalForm();
    }

    /**
     * A loaded view: its root node, to put in a scene or a dialog, and its controller, to pass
     * it data (for example the exercise to edit, D-06).
     *
     * @param root       root node of the view
     * @param controller controller of the view, or null if the view declares none
     * @param <C>        type of the controller
     */
    public record LoadedView<C>(Parent root, C controller) {
    }
}