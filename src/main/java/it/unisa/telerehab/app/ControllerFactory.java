package it.unisa.telerehab.app;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import javafx.util.Callback;

/**
 * Controller factory given to every {@code FXMLLoader} (tasks D-02, D-21).
 * <p>
 * When an FXML file declares {@code fx:controller}, the loader asks this factory for the
 * controller. {@link MainApp} registers, for each controller class, how to create it with the
 * shared services, for example
 * {@code register(CatalogController.class, () -> new CatalogController(catalog, viewLoader))}.
 * So every view works on the same data, and controllers never create services themselves.
 * <p>
 * A new controller needs one more {@code register} line in {@link MainApp}; if it is missing,
 * the application stops at start-up with a message that names the controller.
 */
public final class ControllerFactory implements Callback<Class<?>, Object> {

    static final String CREATOR_REQUIRED_MESSAGE = "Controller type and creator are required.";
    static final String NO_CREATOR_MESSAGE = "No creator registered in MainApp for controller ";

    private final Map<Class<?>, Supplier<?>> creators = new HashMap<>();

    /**
     * Registers how to create a controller.
     *
     * @param controllerType the class named by {@code fx:controller}, not null
     * @param creator        creates a new controller with its services, not null
     * @param <T>            type of the controller
     * @return this factory, so that calls can be chained
     * @throws IllegalArgumentException if an argument is null
     */
    public <T> ControllerFactory register(Class<T> controllerType, Supplier<? extends T> creator) {
        if (controllerType == null || creator == null) {
            throw new IllegalArgumentException(CREATOR_REQUIRED_MESSAGE);
        }
        creators.put(controllerType, creator);
        return this;
    }

    /**
     * Creates the controller requested by an {@code FXMLLoader}.
     *
     * @param controllerType the class named by {@code fx:controller}
     * @return a new controller instance, created by its registered creator
     * @throws IllegalStateException if no creator is registered for this class
     */
    @Override
    public Object call(Class<?> controllerType) {
        Supplier<?> creator = creators.get(controllerType);
        if (creator == null) {
            throw new IllegalStateException(NO_CREATOR_MESSAGE + controllerType);
        }
        return creator.get();
    }
}
