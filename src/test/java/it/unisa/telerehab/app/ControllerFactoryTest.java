package it.unisa.telerehab.app;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ExerciseUsageChecker;
import it.unisa.telerehab.service.ProtocolService;

class ControllerFactoryTest {

    private ControllerFactory factory;
    private ExerciseCatalog catalog;
    private ProtocolService protocolService;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        protocolService = new ProtocolService();
        factory = new ControllerFactory()
                .register(ExerciseCatalog.class, catalog)
                .register(ProtocolService.class, protocolService);
    }

    @Test
    void createsControllerWithNoArgumentConstructor() {
        assertInstanceOf(NoServiceController.class, factory.call(NoServiceController.class));
    }

    @Test
    void injectsTheRegisteredService() {
        CatalogController controller = (CatalogController) factory.call(CatalogController.class);
        assertSame(catalog, controller.catalog);
    }

    @Test
    void injectsSeveralServices() {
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
    void prefersTheConstructorWithMostRegisteredServices() {
        OverloadedController controller =
                (OverloadedController) factory.call(OverloadedController.class);
        assertSame(catalog, controller.catalog);
    }

    @Test
    void injectsAServiceRegisteredByItsInterface() {
        factory.register(ExerciseUsageChecker.class, protocolService);
        UsageController controller = (UsageController) factory.call(UsageController.class);
        assertSame(protocolService, controller.usageChecker);
    }

    @Test
    void rejectsControllerThatNeedsAnUnregisteredService() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> factory.call(UsageController.class));
        assertTrue(e.getMessage().contains(UsageController.class.getName()));
    }

    @Test
    void wrapsAnExceptionThrownByTheControllerConstructor() {
        assertThrows(IllegalStateException.class, () -> factory.call(FailingController.class));
    }

    @Test
    void rejectsNullServiceType() {
        assertThrows(IllegalArgumentException.class, () -> factory.register(null, catalog));
    }

    @Test
    void rejectsNullServiceInstance() {
        assertThrows(IllegalArgumentException.class,
                () -> factory.register(ExerciseCatalog.class, null));
    }

    // Fake controllers: public, as FXML controllers are, so that getConstructors() sees them.

    public static class NoServiceController {
        public NoServiceController() {
        }
    }

    public static class CatalogController {
        final ExerciseCatalog catalog;

        public CatalogController(ExerciseCatalog catalog) {
            this.catalog = catalog;
        }
    }

    public static class TwoServicesController {
        final ExerciseCatalog catalog;
        final ProtocolService protocolService;

        public TwoServicesController(ExerciseCatalog catalog, ProtocolService protocolService) {
            this.catalog = catalog;
            this.protocolService = protocolService;
        }
    }

    public static class OverloadedController {
        ExerciseCatalog catalog;

        public OverloadedController() {
        }

        public OverloadedController(ExerciseCatalog catalog) {
            this.catalog = catalog;
        }
    }

    public static class UsageController {
        final ExerciseUsageChecker usageChecker;

        public UsageController(ExerciseUsageChecker usageChecker) {
            this.usageChecker = usageChecker;
        }
    }

    public static class FailingController {
        public FailingController() {
            throw new IllegalStateException("constructor failure");
        }
    }
}
