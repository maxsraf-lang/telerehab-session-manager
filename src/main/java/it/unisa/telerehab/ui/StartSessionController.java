package it.unisa.telerehab.ui;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.session.ExerciseSession;
import it.unisa.telerehab.session.SessionService;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Start dialog of a single exercise (D-13, US-14): the clinician chooses the clinical profile of
 * the patient (D-06) and starts the session, which then runs in the Session Monitor (D-14).
 * <p>
 * The session is created by the {@link SessionService}, which attaches every listener (history,
 * Protocols tab, ...), so this dialog does not know them (D-11). If another session is still in
 * progress the dialog says so and starts nothing.
 * <p>
 * The monitor window is owned by the main window, so it always stays in front of it and never
 * ends up hidden behind the catalog.
 */
public class StartSessionController {

    static final String MONITOR_VIEW = "session-monitor-view.fxml";
    static final String MONITOR_WINDOW_TITLE = "Session Monitor";
    static final String EMPTY = "";
    static final String SESSION_SERVICE_REQUIRED_MESSAGE = "Session service is required.";
    static final String REGISTRY_REQUIRED_MESSAGE = "Clinical profile registry is required.";
    static final String VIEW_LOADER_REQUIRED_MESSAGE = "View loader is required.";
    static final String SESSION_IN_PROGRESS_MESSAGE =
            "Another session is still in progress: wait until it ends.";

    private final SessionService sessionService;
    private final ClinicalProfileRegistry profileRegistry;
    private final ViewLoader viewLoader;
    private Exercise exercise;

    @FXML private Label exerciseNameLabel;
    @FXML private ChoiceBox<ClinicalProfile> profileChoice;
    @FXML private Label errorLabel;
    @FXML private Button startButton;

    /**
     * @param sessionService  creates and starts the session, not null
     * @param profileRegistry the profiles the clinician can choose, not null
     * @param viewLoader      opens the Session Monitor, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public StartSessionController(SessionService sessionService,
                                  ClinicalProfileRegistry profileRegistry, ViewLoader viewLoader) {
        if (sessionService == null) {
            throw new IllegalArgumentException(SESSION_SERVICE_REQUIRED_MESSAGE);
        }
        if (profileRegistry == null) {
            throw new IllegalArgumentException(REGISTRY_REQUIRED_MESSAGE);
        }
        if (viewLoader == null) {
            throw new IllegalArgumentException(VIEW_LOADER_REQUIRED_MESSAGE);
        }
        this.sessionService = sessionService;
        this.profileRegistry = profileRegistry;
        this.viewLoader = viewLoader;
    }

    @FXML
    private void initialize() {
        profileChoice.getItems().setAll(profileRegistry.getAll());
        profileChoice.setConverter(new ClinicalProfileConverter());
        // Start needs a profile (D-06).
        startButton.disableProperty().bind(profileChoice.valueProperty().isNull());
        errorLabel.setText(EMPTY);
    }

    /**
     * @param exerciseToStart the exercise selected in the catalog
     */
    public void prepare(Exercise exerciseToStart) {
        exercise = exerciseToStart;
        exerciseNameLabel.setText(exercise.getName());
    }

    @FXML
    private void onStart() {
        if (sessionService.isSessionInProgress()) {
            errorLabel.setText(SESSION_IN_PROGRESS_MESSAGE);
            return;
        }
        Window mainWindow = dialogStage().getOwner();
        closeDialog();
        ExerciseSession session = sessionService.start(exercise, profileChoice.getValue());
        openMonitor(session, mainWindow);
    }

    @FXML
    private void onCancel() {
        closeDialog();
    }

    /**
     * Opens the Session Monitor in its own window, owned by the main window so it stays in front
     * of it; the monitor ticks the session (D-14).
     */
    private void openMonitor(ExerciseSession session, Window mainWindow) {
        ViewLoader.LoadedView<SessionMonitorController> monitor = viewLoader.load(MONITOR_VIEW);
        monitor.controller().monitor(session);
        Stage stage = new Stage();
        stage.initOwner(mainWindow);
        stage.setTitle(MONITOR_WINDOW_TITLE);
        stage.setScene(new Scene(monitor.root()));
        stage.setOnCloseRequest(monitor.controller()::onCloseRequest);
        stage.show();
    }

    private Stage dialogStage() {
        return (Stage) startButton.getScene().getWindow();
    }

    private void closeDialog() {
        dialogStage().hide();
    }
}
