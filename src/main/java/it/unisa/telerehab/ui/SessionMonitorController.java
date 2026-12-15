package it.unisa.telerehab.ui;

import java.util.Objects;
import java.util.Optional;

import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.session.ExerciseSession;
import it.unisa.telerehab.session.ProtocolRun;
import it.unisa.telerehab.session.SessionListener;
import it.unisa.telerehab.session.SessionStateType;
import it.unisa.telerehab.session.VitalStatus;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

/**
 * Session Monitor window (D-14, US-14, US-15): shows heart rate, SpO2, fatigue, pain, the state
 * and the elapsed and remaining time (D-15) of a running session.
 * <p>
 * It is a {@link SessionListener} of the session (Observer): the session never calls the UI by
 * name. The session has no timer, so this window drives it: a JavaFX {@link Timeline} calls
 * {@code tick()} every {@code ExerciseSession.TICK_SECONDS} and stops when the session is
 * finished.
 * <p>
 * The Pause (D-17), Resume (D-18) and Stop (D-19) buttons are enabled only when the session
 * allows their action: the controller asks the session at every change of state, so the rule
 * stays in the state classes. Stop asks for confirmation; Cancel leaves the session as it is.
 * Closing the window while the session is in progress asks the same confirmation, because
 * without the window nothing would tick the session any more.
 * <p>
 * A whole protocol (US-20, D-24) is followed in the same window: the monitor ticks the
 * {@link ProtocolRun}, which sends it the events of every exercise as one session, and the
 * buttons act on the session of the current exercise. The title is the current exercise and a
 * line shows the next one, "-" on the last one (US-21, D-25); Skip moves to the next exercise
 * and is enabled only when the run allows it (US-18, D-26), never for a single exercise. In
 * Circuit mode a line shows "Cycle k / N" (US-36, D-29).
 * <p>
 * When the session enters Safety-Paused, an alert lists every cause with its value and limit
 * (US-24, US-25, A-15). After a safety pause, Resume is enabled too, but it asks the clinician
 * to confirm and then calls {@code confirmResume()} instead of {@code resume()} (US-26, A-16).
 * <p>
 * Adaptive mode and readability (A-19, A-21, A-23): during the rest between two exercises a line
 * counts it down and Stop ends the whole run ({@link ProtocolRun#stop()}); a line shows when the
 * current exercise was reduced; a bar shows the progress of the exercise; heart rate, fatigue and
 * pain show their status with the limit, coloured by a style class of telerehab.css (D-39). The
 * texts come from {@link VitalSignsText}, so they are unit tested without JavaFX.
 */
public class SessionMonitorController implements SessionListener {

    static final String NO_VALUE = "-";
    static final String CYCLE_FORMAT = "Cycle %d / %d";
    /** A run of one cycle has nothing to count: the cycle line is hidden. */
    static final int ONE_CYCLE = 1;
    static final String SESSION_REQUIRED_MESSAGE = "The session to monitor is required.";
    static final String RUN_REQUIRED_MESSAGE = "The protocol run to monitor is required.";
    static final String STOP_TITLE = "Stop session";
    static final String STOP_QUESTION = "Stop the session?";
    static final String STOP_WARNING = "The exercise ends now and cannot be resumed.";
    static final String SAFETY_RESUME_TITLE = "Resume after safety pause";
    static final String SAFETY_RESUME_QUESTION = "Resume the exercise?";
    static final String SAFETY_RESUME_WARNING = "Check the patient before resuming. If a limit is "
            + "still exceeded, the session pauses again.";
    /** Style class of the safety pause alert in telerehab.css (orange header, A-15). */
    static final String SAFETY_ALERT_STYLE = "safety-alert";

    @FXML private Label exerciseNameLabel;
    @FXML private Label stateLabel;
    @FXML private Label nextExerciseLabel;
    @FXML private HBox cycleRow;
    @FXML private Label cycleLabel;
    @FXML private Label elapsedValue;
    @FXML private Label remainingValue;
    @FXML private Label heartRateValue;
    @FXML private Label spo2Value;
    @FXML private Label fatigueValue;
    @FXML private Label painValue;
    @FXML private Button pauseButton;
    @FXML private Button resumeButton;
    @FXML private Button stopButton;
    @FXML private Button skipButton;
    @FXML private Label reductionLabel;
    @FXML private HBox restRow;
    @FXML private Label restLabel;
    @FXML private ProgressBar exerciseProgress;
    @FXML private Label heartRateStatus;
    @FXML private Label fatigueStatus;
    @FXML private Label painStatus;

    /** The session of the current exercise. */
    private ExerciseSession session;
    /** The protocol being executed; null when the monitor follows a single exercise. */
    private ProtocolRun run;
    private Timeline ticker;

    @FXML
    private void initialize() {
        heartRateValue.setText(NO_VALUE);
        spo2Value.setText(NO_VALUE);
        fatigueValue.setText(NO_VALUE);
        painValue.setText(NO_VALUE);
        showRow(restRow, false);
        showRow(reductionLabel, false);
    }

    /**
     * Follows a session that has just been started (D-13) and starts ticking it.
     *
     * @param sessionToMonitor the started session, not null
     * @throws NullPointerException if {@code sessionToMonitor} is null
     */
    public void monitor(ExerciseSession sessionToMonitor) {
        session = Objects.requireNonNull(sessionToMonitor, SESSION_REQUIRED_MESSAGE);
        session.addListener(this);
        follow(session::tick);
    }

    /**
     * Follows a protocol that has just been started (D-24) and starts ticking it.
     *
     * @param runToMonitor the started run, not null
     * @throws NullPointerException if {@code runToMonitor} is null
     */
    public void monitor(ProtocolRun runToMonitor) {
        run = Objects.requireNonNull(runToMonitor, RUN_REQUIRED_MESSAGE);
        session = run.getCurrentSession().orElseThrow();
        run.addListener(this);
        sessionPlanController.follow(run);
        follow(run::tick);
    }

    /** Shows the current exercise and calls {@code tick} every {@code TICK_SECONDS}. */
    private void follow(Runnable tick) {
        showCurrentExercise();
        ticker = new Timeline(new KeyFrame(Duration.seconds(ExerciseSession.TICK_SECONDS),
                event -> {
                    tick.run();
                    // A rest, or an exercise added or removed (D-30), changes the next exercise
                    // and Skip without a change of state; a new cycle starts with Running.
                    showProtocolProgress();
                    updateButtons();
                    sessionPlanController.updateButtons(); // Skip module, as Skip (C-37)
                }));
        ticker.setCycleCount(Animation.INDEFINITE);
        ticker.play();
    }

    /** Name, state, time and buttons of the session of the current exercise. */
    private void showCurrentExercise() {
        exerciseNameLabel.setText(session.getCurrentExercise().getName());
        stateLabel.setText(session.getState().getDisplayName());
        onTimeChanged(session.getElapsedSeconds(), session.getRemainingSeconds());
        showProtocolProgress();
        updateButtons();
    }

    /**
     * Next exercise of the protocol, always "-" for a single exercise (US-21); "Cycle k / N" when
     * the run repeats the sequence (Circuit, US-36, D-29), hidden otherwise.
     */
    private void showProtocolProgress() {
        Optional<Exercise> next = run == null ? Optional.empty() : run.getNextExercise();
        nextExerciseLabel.setText(nextExerciseText(next));
        boolean cycles = run != null && run.getTotalCycles() > ONE_CYCLE;
        cycleRow.setVisible(cycles);
        cycleRow.setManaged(cycles);
        if (cycles) {
            cycleLabel.setText(cycleText(run.getCurrentCycle(), run.getTotalCycles()));
        }
        showAdaptiveMode();
    }

    /**
     * Rest countdown (A-19) and reduction of the current exercise (A-21) of the Adaptive mode;
     * both hidden for a single exercise and when there is nothing to show.
     */
    private void showAdaptiveMode() {
        int restSeconds = run == null ? 0 : run.getRestSecondsLeft();
        showRow(restRow, restSeconds > 0);
        if (restSeconds > 0) {
            restLabel.setText(VitalSignsText.restText(restSeconds));
        }
        String reduction = run == null ? VitalSignsText.NO_REDUCTION
                : VitalSignsText.reductionText(run.getPlannedCurrentExercise(),
                        run.getCurrentExercise());
        reductionLabel.setText(reduction);
        showRow(reductionLabel, !reduction.isEmpty());
    }

    /** Shows or hides a node, and frees its space when hidden. */
    private static void showRow(Node row, boolean visible) {
        row.setVisible(visible);
        row.setManaged(visible);
    }

    /**
     * @param current the cycle being executed, from 1
     * @param total   how many cycles the run executes
     * @return for example "Cycle 2 / 3" (US-36)
     */
    static String cycleText(int current, int total) {
        return String.format(CYCLE_FORMAT, current, total);
    }

    /**
     * @param next the next exercise, empty on the last one
     * @return its name, or "-" when there is none (US-21)
     */
    static String nextExerciseText(Optional<Exercise> next) {
        return next.map(Exercise::getName).orElse(NO_VALUE);
    }

    @Override
    public void onSample(TelemetrySample sample) {
        heartRateValue.setText(TelemetryText.heartRate(sample.getHeartRateBpm()));
        spo2Value.setText(TelemetryText.spo2(sample.getSpo2Percentage()));
        fatigueValue.setText(TelemetryText.fatigue(sample.getFatigueIndex()));
        painValue.setText(TelemetryText.pain(sample.getPainScore()));
        int maxSafeHeartRate = session.getCurrentExercise().getMaxSafeHeartRate();
        showStatus(heartRateStatus,
                VitalStatus.ofHeartRate(sample.getHeartRateBpm(), maxSafeHeartRate),
                VitalSignsText.heartRateStatus(sample.getHeartRateBpm(), maxSafeHeartRate));
        showStatus(fatigueStatus, VitalStatus.ofFatigue(sample.getFatigueIndex()),
                VitalSignsText.fatigueStatus(sample.getFatigueIndex()));
        showStatus(painStatus, VitalStatus.ofPain(sample.getPainScore()),
                VitalSignsText.painStatus(sample.getPainScore()));
    }

    /** Text and colour of a status (D-39): the old style class is replaced by the new one. */
    private static void showStatus(Label label, VitalStatus status, String text) {
        label.setText(text);
        label.getStyleClass().removeAll(VitalSignsText.STATUS_STYLES);
        label.getStyleClass().add(VitalSignsText.styleClass(status));
    }

    @Override
    public void onTimeChanged(int elapsedSeconds, int remainingSeconds) {
        elapsedValue.setText(DurationText.minutesSeconds(elapsedSeconds));
        remainingValue.setText(DurationText.minutesSeconds(remainingSeconds));
        exerciseProgress.setProgress(VitalSignsText.progress(elapsedSeconds, remainingSeconds));
    }

    @Override
    public void onStateChanged(SessionStateType state) {
        if (run != null) {
            // In a protocol, Running can come from the session of the next exercise.
            run.getCurrentSession().ifPresent(current -> session = current);
            exerciseNameLabel.setText(session.getCurrentExercise().getName());
            showProtocolProgress();
        }
        stateLabel.setText(state.getDisplayName());
        updateButtons();
        if (state.isFinished()) {
            ticker.stop();
        }
        if (state == SessionStateType.SAFETY_PAUSED) {
            showSafetyAlert();
        }
    }

    @FXML
    private void onPause() {
        session.pause();
    }

    /**
     * Resume from Paused (D-18), or from Safety-Paused after the clinician confirms (US-26,
     * A-16). The session keeps ticking while the confirmation is open, so it is asked again
     * after the answer, as for Stop.
     */
    @FXML
    private void onResume() {
        if (!session.canConfirmResume()) {
            session.resume();
            return;
        }
        if (confirmSafetyResume() && session.canConfirmResume()) {
            session.confirmResume();
        }
    }

    /** Upcoming exercises of a protocol (Area C, C-35), from the included session-plan-view. */
    @FXML private SessionPlanController sessionPlanController;

    /** US-18 (D-26): Skip asks the run again, as the button may be one tick old. */
    @FXML
    private void onSkip() {
        if (run != null && run.canSkip()) {
            run.skip();
        }
    }

    @FXML
    private void onStop() {
        if (confirmStop()) {
            stopIfStillPossible();
        }
    }

    /** Enables each button only when the session allows its action. */
    private void updateButtons() {
        pauseButton.setDisable(!session.canPause());
        resumeButton.setDisable(!(session.canResume() || session.canConfirmResume()));
        stopButton.setDisable(!canStop());
        skipButton.setDisable(run == null || !run.canSkip());
    }

    /**
     * Closing the window while the session is in progress stops it, after the same confirmation
     * as Stop; with Cancel, or in a state that cannot be stopped, the window stays open.
     */
    void onCloseRequest(WindowEvent event) {
        if (session == null || !isInProgress()) {
            return;
        }
        if (canStop() && confirmStop()) {
            stopIfStillPossible();
        } else {
            event.consume();
        }
    }

    /** @return true until the session ends; a protocol also between two exercises (D-24) */
    private boolean isInProgress() {
        return run != null ? !run.isFinished() : !session.getState().isFinished();
    }

    /**
     * @return true if Stop is allowed: for a protocol the run decides, so Stop works also
     *         during a rest (A-19); for a single exercise its session decides (D-19)
     */
    private boolean canStop() {
        return run != null ? run.canStop() : session.canStop();
    }

    /**
     * The session keeps running while the confirmation is open, so it may have completed in the
     * meantime: then there is nothing left to stop. A protocol is stopped as a whole (A-19).
     */
    private void stopIfStillPossible() {
        if (!canStop()) {
            return;
        }
        if (run != null) {
            run.stop();
        } else {
            session.stop();
        }
    }

    /**
     * Shows every cause of the safety pause with its value and limit (US-24, US-25, A-15).
     * <p>
     * This runs inside a tick of the {@link Timeline}, where JavaFX does not allow
     * {@code showAndWait}: the alert is opened with {@code show}, which does not block, and it is
     * modal, so the clinician reads it before using Resume or Stop.
     */
    private void showSafetyAlert() {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.initOwner(stateLabel.getScene().getWindow());
        alert.setTitle(SafetyAlertText.TITLE);
        alert.setHeaderText(SafetyAlertText.HEADER);
        alert.setContentText(SafetyAlertText.content(session.getSafetyCauses()));
        ViewLoader.style(alert);
        alert.getDialogPane().getStyleClass().add(SAFETY_ALERT_STYLE);
        alert.show();
    }

    /** @return true if the clinician confirms the Stop; Cancel or closing the dialog: false */
    private boolean confirmStop() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(stopButton.getScene().getWindow());
        confirmation.setTitle(STOP_TITLE);
        confirmation.setHeaderText(STOP_QUESTION);
        confirmation.setContentText(STOP_WARNING);
        ViewLoader.style(confirmation);
        return confirmation.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    /**
     * @return true if the clinician confirms the resume after a safety pause; Cancel or closing
     *         the dialog: false (US-26)
     */
    private boolean confirmSafetyResume() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(resumeButton.getScene().getWindow());
        confirmation.setTitle(SAFETY_RESUME_TITLE);
        confirmation.setHeaderText(SAFETY_RESUME_QUESTION);
        confirmation.setContentText(SAFETY_RESUME_WARNING);
        ViewLoader.style(confirmation);
        return confirmation.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }
}