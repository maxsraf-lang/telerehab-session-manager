package it.unisa.telerehab.ui;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.session.CircuitMode;
import it.unisa.telerehab.session.ExecutionModeType;
import it.unisa.telerehab.session.ExerciseSession;
import it.unisa.telerehab.session.ProtocolRun;
import it.unisa.telerehab.session.SessionService;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Start dialog (D-13, D-24): for a single exercise of the catalog (US-14) the clinician chooses
 * the clinical profile of the patient (D-06); for a whole protocol (US-20) the profile is the
 * target profile of the protocol and cannot be changed, Start is disabled if the protocol is
 * empty, and the clinician chooses the execution mode, Sequential by default (US-32, D-27). For
 * Circuit the number of cycles is chosen too, from 1 to {@code CircuitMode.MAX_CYCLES} (US-35,
 * D-28). The mode is given to the run at start and cannot change afterwards. The session then
 * runs in the Session Monitor (D-14).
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
    static final String PROTOCOL_TITLE_FORMAT = "Protocol %s, %d exercises";
    static final String SESSION_IN_PROGRESS_MESSAGE =
            "Another session is still in progress: wait until it ends.";

    private final SessionService sessionService;
    private final ClinicalProfileRegistry profileRegistry;
    private final ViewLoader viewLoader;
    private Exercise exercise;
    /**
     * The protocol to start and its effective exercises, one block per item of the protocol
     * (C-37); null when starting one exercise.
     */
    private TherapyProtocol protocol;
    private List<List<Exercise>> protocolBlocks = List.of();
    /** True for a protocol with no exercises: Start stays disabled (US-20). */
    private final BooleanProperty nothingToRun = new SimpleBooleanProperty(false);

    @FXML private Label exerciseNameLabel;
    @FXML private ChoiceBox<ClinicalProfile> profileChoice;
    @FXML private Label modeLabel;
    @FXML private ChoiceBox<ExecutionModeType> modeChoice;
    @FXML private Label cyclesLabel;
    @FXML private Spinner<Integer> cyclesSpinner;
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
        // Start needs a profile (D-06) and, for a protocol, at least one exercise (US-20).
        startButton.disableProperty().bind(profileChoice.valueProperty().isNull()
                .or(nothingToRun));
        errorLabel.setText(EMPTY);
        // US-32 (D-27): the execution mode is for a protocol only, so it is hidden until
        // prepareProtocol.
        modeChoice.getItems().setAll(ExecutionModeType.values());
        modeChoice.setValue(ExecutionModeType.DEFAULT);
        // US-35 (D-28): the spinner offers only valid numbers of cycles; the mode checks them too.
        cyclesSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                CircuitMode.MIN_CYCLES, CircuitMode.MAX_CYCLES, CircuitMode.MIN_CYCLES));
        modeChoice.valueProperty().addListener((observable, oldMode, newMode) ->
                showCyclesChoice());
        showModeChoice(false);
    }

    /**
     * @param exerciseToStart the exercise selected in the catalog
     */
    public void prepare(Exercise exerciseToStart) {
        exercise = exerciseToStart;
        exerciseNameLabel.setText(exercise.getName());
    }

    /**
     * Prepares the start of a whole protocol (US-20): the profile is its target profile, shown
     * and locked; Start is disabled if there is nothing to run.
     *
     * @param protocolToStart the protocol selected in the Protocols tab
     * @param blocks          its effective exercises, in order (D-05), one block per item: all
     *                        the exercises of a module are one block (C-37)
     */
    public void prepareProtocol(TherapyProtocol protocolToStart, List<List<Exercise>> blocks) {
        protocol = protocolToStart;
        protocolBlocks = List.copyOf(blocks);
        int exercises = protocolBlocks.stream().mapToInt(List::size).sum();
        exerciseNameLabel.setText(String.format(PROTOCOL_TITLE_FORMAT, protocol.getName(),
                exercises));
        profileChoice.setValue(protocol.getTargetProfile());
        profileChoice.setDisable(true);
        nothingToRun.set(exercises == 0);
        showModeChoice(true);
    }

    private void showModeChoice(boolean shown) {
        modeLabel.setVisible(shown);
        modeLabel.setManaged(shown);
        modeChoice.setVisible(shown);
        modeChoice.setManaged(shown);
        showCyclesChoice();
    }

    /** The number of cycles is asked only for a protocol in a mode that repeats it (Circuit). */
    private void showCyclesChoice() {
        boolean shown = protocol != null && modeChoice.getValue().usesCycles();
        cyclesLabel.setVisible(shown);
        cyclesLabel.setManaged(shown);
        cyclesSpinner.setVisible(shown);
        cyclesSpinner.setManaged(shown);
    }

    @FXML
    private void onStart() {
        if (sessionService.isSessionInProgress()) {
            errorLabel.setText(SESSION_IN_PROGRESS_MESSAGE);
            return;
        }
        Window mainWindow = dialogStage().getOwner();
        closeDialog();
        if (protocol != null) {
            ProtocolRun run = sessionService.startProtocol(protocol, protocolBlocks,
                    modeChoice.getValue().create(cyclesSpinner.getValue()));
            openMonitor(mainWindow, monitor -> monitor.monitor(run));
        } else {
            ExerciseSession session = sessionService.start(exercise, profileChoice.getValue());
            openMonitor(mainWindow, monitor -> monitor.monitor(session));
        }
    }

    @FXML
    private void onCancel() {
        closeDialog();
    }

    /**
     * Opens the Session Monitor in its own window, owned by the main window so it stays in front
     * of it; the monitor ticks the session or the protocol (D-14, D-24).
     *
     * @param startFollowing tells the monitor what to follow
     */
    private void openMonitor(Window mainWindow,
            Consumer<SessionMonitorController> startFollowing) {
        ViewLoader.LoadedView<SessionMonitorController> monitor = viewLoader.load(MONITOR_VIEW);
        startFollowing.accept(monitor.controller());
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
