package it.unisa.telerehab.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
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
            C controller = loader.getController();
            return new LoadedView<>(root, controller);
        } catch (IOException e) {
            throw new UncheckedIOException(VIEW_NOT_LOADED_MESSAGE + fxmlFileName, e);
        }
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
