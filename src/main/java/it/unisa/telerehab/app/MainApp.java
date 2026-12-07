package it.unisa.telerehab.app;

import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;
import it.unisa.telerehab.service.SessionActivity;
import it.unisa.telerehab.service.SessionHistory;
import it.unisa.telerehab.session.SessionService;
import it.unisa.telerehab.telemetry.MedsimTelemetryProvider;
import it.unisa.telerehab.ui.CatalogController;
import it.unisa.telerehab.ui.ExerciseFormController;
import it.unisa.telerehab.ui.ProtocolFormController;
import it.unisa.telerehab.ui.ProtocolsController;
import it.unisa.telerehab.ui.SessionMonitorController;
import it.unisa.telerehab.ui.StartSessionController;
import it.unisa.telerehab.ui.ViewLoader;
import java.time.Clock;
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
    /** Fixed seed of the simulated telemetry, so a session can be repeated in a demo (D-11). */
    static final long TELEMETRY_SEED = 42L;
    /** Name recorded if a session ends without a current exercise (not reachable). */
    static final String UNKNOWN_SESSION_NAME = "(unknown exercise)";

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
        // D-11: one SessionService creates every session; the provider has a fixed seed, so a
        // session can be repeated in a demo.
        SessionService sessionService = new SessionService(
                profile -> new MedsimTelemetryProvider(profile, TELEMETRY_SEED));
        // C-17 (D-13): tells the Protocols tab whether a session is in progress.
        SessionActivity sessionActivity = new SessionActivity();
        sessionService.addListener(sessionActivity);
        // C-18 (US-19, D-17): records every finished session, Completed or Stopped.
        SessionHistory sessionHistory = new SessionHistory(
                () -> sessionService.getCurrentSession()
                        .map(session -> session.getCurrentExercise().getName())
                        .orElse(UNKNOWN_SESSION_NAME),
                Clock.systemDefaultZone());
        sessionService.addListener(sessionHistory);
        // One line per controller: which shared services it receives (D-21).
        controllerFactory
                .register(CatalogController.class,
                        () -> new CatalogController(catalog, viewLoader))
                .register(ExerciseFormController.class,
                        () -> new ExerciseFormController(catalog))
                .register(ProtocolsController.class,
                        () -> new ProtocolsController(protocolService, catalog, viewLoader,
                                sessionActivity))
                .register(ProtocolFormController.class,
                        () -> new ProtocolFormController(protocolService, profileRegistry))
                .register(StartSessionController.class,
                        () -> new StartSessionController(sessionService, profileRegistry,
                                viewLoader))
                .register(SessionMonitorController.class, SessionMonitorController::new);
        return viewLoader;
    }

    public static void main(String[] args) {
        launch(args);
    }
}