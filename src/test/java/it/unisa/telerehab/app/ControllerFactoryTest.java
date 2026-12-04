package it.unisa.telerehab.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;

/**
 * Tests of {@link ControllerFactory} (D-02, D-21): controllers are created by the creators
 * registered in MainApp, and two controllers can share the same service instance.
 */
class ControllerFactoryTest {

    private ControllerFactory factory;
    private ExerciseCatalog catalog;
    private ProtocolService protocolService;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        protocolService = new ProtocolService();
        factory = new ControllerFactory()
                .register(CatalogController.class, () -> new CatalogController(catalog))
                .register(TwoServicesController.class,
                        () -> new TwoServicesController(catalog, protocolService));
    }

    @Test
    void createsTheRequestedController() {
        assertInstanceOf(CatalogController.class, factory.call(CatalogController.class));
    }

    @Test
    void createdControllerReceivesTheRegisteredService() {
        CatalogController controller = (CatalogController) factory.call(CatalogController.class);
        assertSame(catalog, controller.catalog);
    }

    @Test
    void createdControllerReceivesSeveralServices() {
        TwoServicesController controller =
                (TwoServicesController) factory.call(TwoServicesController.class);
        assertSame(catalog, controller.catalog);
        assertSame(protocolService, controller.protocolService);
    }

    @Test
    void differentControllersShareTheSameServiceInstance() {
        CatalogController first = (CatalogController) factory.call(CatalogController.class);
        TwoServicesController second =
                (TwoServicesController) factory.call(TwoServicesController.class);
        assertSame(first.catalog, second.catalog);
    }

    @Test
    void eachCallCreatesANewController() {
        assertNotSame(factory.call(CatalogController.class), factory.call(CatalogController.class));
    }

    @Test
    void unregisteredControllerIsRejectedWithItsName() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> factory.call(UnregisteredController.class));
        assertEquals(ControllerFactory.NO_CREATOR_MESSAGE + UnregisteredController.class,
                e.getMessage());
    }

    @Test
    void registerReturnsTheSameFactoryForChaining() {
        assertSame(factory, factory.register(UnregisteredController.class,
                UnregisteredController::new));
    }

    @Test
    void nullControllerTypeIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.register(null, () -> new CatalogController(catalog)));
        assertEquals(ControllerFactory.CREATOR_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullCreatorIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.register(CatalogController.class, null));
        assertEquals(ControllerFactory.CREATOR_REQUIRED_MESSAGE, e.getMessage());
    }

    // Fake controllers, so that these tests do not need JavaFX.

    static class CatalogController {
        final ExerciseCatalog catalog;

        CatalogController(ExerciseCatalog catalog) {
            this.catalog = catalog;
        }
    }

    static class TwoServicesController {
        final ExerciseCatalog catalog;
        final ProtocolService protocolService;

        TwoServicesController(ExerciseCatalog catalog, ProtocolService protocolService) {
            this.catalog = catalog;
            this.protocolService = protocolService;
        }
    }

    static class UnregisteredController {
    }
}
