package it.unisa.telerehab.app;

import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.util.Callback;

/**
 * Controller factory given to every {@code FXMLLoader} (task D-02).
 * <p>
 * The services are created once in {@link MainApp} and registered here. When an FXML file
 * declares {@code fx:controller}, the loader asks this factory for the controller, and the
 * factory calls the controller's public constructor whose parameters are all registered
 * services, passing the shared instances. So every view works on the same data, and
 * controllers never create services themselves.
 * <p>
 * The factory has no list of controllers: a new controller only needs a public constructor
 * that asks for the services it uses, and this class is never modified (Open/Closed Principle).
 */
public final class ControllerFactory implements Callback<Class<?>, Object> {

    static final String SERVICE_REQUIRED_MESSAGE = "Service type and instance are required.";
    static final String NO_USABLE_CONSTRUCTOR_MESSAGE =
            "No public constructor whose parameters are all registered services in ";
    static final String CREATION_FAILED_MESSAGE = "Cannot create controller ";

    private final Map<Class<?>, Object> services = new HashMap<>();

    /**
     * Registers a shared service. Controllers receive it when their constructor declares a
     * parameter of exactly this type.
     *
     * @param type    the type controllers ask for (a class or an interface), not null
     * @param service the shared instance, not null
     * @param <T>     type of the service
     * @return this factory, so that calls can be chained
     * @throws IllegalArgumentException if {@code type} or {@code service} is null
     */
    public <T> ControllerFactory register(Class<T> type, T service) {
        if (type == null || service == null) {
            throw new IllegalArgumentException(SERVICE_REQUIRED_MESSAGE);
        }
        services.put(type, service);
        return this;
    }

    /**
     * Creates the controller requested by an {@code FXMLLoader}.
     * <p>
     * Among the public constructors whose parameters are all registered services, the one with
     * the most parameters is used; a public no-argument constructor is therefore always usable.
     *
     * @param controllerType the class named by {@code fx:controller}
     * @return a new controller instance with its services
     * @throws IllegalStateException if no constructor is usable or the constructor fails
     */
    @Override
    public Object call(Class<?> controllerType) {
        Constructor<?> constructor = findUsableConstructor(controllerType);
        Object[] arguments = Arrays.stream(constructor.getParameterTypes())
                .map(services::get)
                .toArray();
        try {
            return constructor.newInstance(arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(CREATION_FAILED_MESSAGE + controllerType.getName(), e);
        }
    }

    private Constructor<?> findUsableConstructor(Class<?> controllerType) {
        return Arrays.stream(controllerType.getConstructors())
                .filter(this::hasOnlyRegisteredParameters)
                .max(Comparator.comparingInt(Constructor::getParameterCount))
                .orElseThrow(() -> new IllegalStateException(
                        NO_USABLE_CONSTRUCTOR_MESSAGE + controllerType.getName()));
    }

    private boolean hasOnlyRegisteredParameters(Constructor<?> constructor) {
        return services.keySet().containsAll(List.of(constructor.getParameterTypes()));
    }
}
