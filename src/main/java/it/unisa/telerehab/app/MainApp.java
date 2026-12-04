package it.unisa.telerehab.app;

import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;
import it.unisa.telerehab.ui.CatalogController;
import it.unisa.telerehab.ui.ExerciseFormController;
import it.unisa.telerehab.ui.ProtocolFormController;
import it.unisa.telerehab.ui.ProtocolsController;
import it.unisa.telerehab.ui.ViewLoader;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX entry point of the Telerehab Session Manager.
 *
 * <p>It creates <b>one</b> instance of each service, registers in the {@link ControllerFactory}
 * how to create each controller with those services, and opens the main window (D-01). Every
 * controller receives the same instances (D-02, D-21), so a change made in one tab is visible in
 * the others.</p>
 */
public class MainApp extends Application {

    private static final String MAIN_VIEW = "main-view.fxml";
    private static final String WINDOW_TITLE = "Telerehab Session Manager";
    private static final double WINDOW_WIDTH = 900;
    private static final double WINDOW_HEIGHT = 600;

    @Override
    public void start(Stage stage) {
        ViewLoader viewLoader = createViewLoader();
        Parent root = viewLoader.load(MAIN_VIEW).root();
        stage.setTitle(WINDOW_TITLE);
        stage.setScene(new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT));
        stage.show();
    }

    /**
     * Creates the shared services and registers how to create each controller with them.
     * A new controller needs one more {@code register} line here.
     */
    private static ViewLoader createViewLoader() {
        ControllerFactory controllerFactory = new ControllerFactory();
        ViewLoader viewLoader = new ViewLoader(controllerFactory);
        ProtocolService protocolService = new ProtocolService();
        // The catalog asks the protocol service whether an exercise is used (D-02, D-25).
        ExerciseCatalog catalog = new ExerciseCatalog(protocolService);
        // The create protocol form offers only registered profiles (US-06, C-03).
        ClinicalProfileRegistry profileRegistry = new ClinicalProfileRegistry();
        // One line per controller: which shared services it receives (D-21).
        controllerFactory
                .register(CatalogController.class,
                        () -> new CatalogController(catalog, viewLoader))
                .register(ExerciseFormController.class,
                        () -> new ExerciseFormController(catalog))
                .register(ProtocolsController.class,
                        () -> new ProtocolsController(protocolService, catalog, viewLoader))
                .register(ProtocolFormController.class,
                        () -> new ProtocolFormController(protocolService, profileRegistry));
        return viewLoader;
    }

    public static void main(String[] args) {
        launch(args);
    }
}