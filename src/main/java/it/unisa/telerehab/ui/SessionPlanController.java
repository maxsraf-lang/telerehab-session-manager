package it.unisa.telerehab.ui;

import java.util.List;
import java.util.stream.IntStream;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.session.ProtocolRun;
import it.unisa.telerehab.session.SessionListener;
import it.unisa.telerehab.session.SessionStateType;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

/**
 * Controller of {@code session-plan-view.fxml} (Area C), included in the Session Monitor: the
 * exercises of the running protocol not started yet, and the changes the clinician can make to
 * them during the session:
 * <ul>
 * <li>C-35 (US-22): "+ Add to session" appends an exercise at the end of the remaining
 * sequence;</li>
 * <li>C-36 (US-23): "Remove" takes the selected exercise out of it;</li>
 * <li>C-39/C-40 (US-57, US-58): "▲" and "▼" move the selected exercise one place;</li>
 * <li>C-37 (US-54): "Skip module" stops the current exercise and goes to the first exercise
 * after its module.</li>
 * </ul>
 * The current exercise is not in the list, so it can never be removed or moved, nor can an
 * exercise already completed.
 * <p>
 * Remove and Skip module ask no confirmation: they change only this run, not the protocol, and
 * a dialog open while the run keeps ticking could leave the selected position out of date. Skip
 * module follows the same rules as Skip (D-08): never during a rest or in Safety-Paused.
 * <p>
 * Only the run of this session changes, never the protocol (D-43). The rules are in
 * {@link ProtocolRun} (D-30): this class asks the run before every action, so they are not
 * written twice. It is a {@link SessionListener} of the run (Observer): the list is shown again
 * when an exercise starts and when the run ends. A rest starts without a change of state, so the
 * Session Monitor calls {@link #updateButtons()} at every tick, as it does for its own Skip.
 * <p>
 * For a single exercise there is nothing to plan: the section stays hidden until
 * {@link #follow(ProtocolRun)} is called.
 */
public class SessionPlanController implements SessionListener {

    static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    static final String RUN_REQUIRED_MESSAGE = "The protocol run is required.";
    static final String ROW_FORMAT = "%d. %s · %s";
    static final String REPETITIONS_FORMAT = "%d reps";
    static final String NOTHING_UPCOMING = "No other exercise in this cycle";
    static final String ADD_TITLE = "Add to session";
    static final String ADD_HEADER = "The exercise is added at the end of this session only.";
    static final String EMPTY_CATALOG_MESSAGE = "The catalog has no exercises.";
    static final int NO_SELECTION = -1;

    private final ExerciseCatalog catalog;

    @FXML private VBox planBox;
    @FXML private ListView<String> upcomingList;
    @FXML private Button skipModuleButton;
    @FXML private Button addButton;
    @FXML private Button removeButton;
    @FXML private Button upButton;
    @FXML private Button downButton;

    /** The protocol being executed; null for a single exercise. */
    private ProtocolRun run;

    /**
     * @param catalog the exercises that can be added, not null
     * @throws IllegalArgumentException if {@code catalog} is null
     */
    public SessionPlanController(ExerciseCatalog catalog) {
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        this.catalog = catalog;
    }

    @FXML
    private void initialize() {
        upcomingList.setPlaceholder(new Label(NOTHING_UPCOMING));
        upcomingList.getSelectionModel().selectedIndexProperty()
                .addListener((observable, before, selected) -> updateButtons());
        updateButtons();
    }

    /**
     * Shows the section and follows a protocol that has just been started (D-24).
     *
     * @param runToFollow the started run, not null
     * @throws IllegalArgumentException if {@code runToFollow} is null
     */
    public void follow(ProtocolRun runToFollow) {
        if (runToFollow == null) {
            throw new IllegalArgumentException(RUN_REQUIRED_MESSAGE);
        }
        run = runToFollow;
        run.addListener(this);
        planBox.setVisible(true);
        planBox.setManaged(true);
        refresh();
    }

    /** A new exercise (also after a Skip or a rest) or the end of the run changes the list. */
    @Override
    public void onStateChanged(SessionStateType state) {
        refresh();
    }

    /**
     * Enables each button as the run allows it now. Called by the Session Monitor at every tick:
     * a rest changes Skip module without a change of state.
     */
    public void updateButtons() {
        int selected = selectedRow();
        skipModuleButton.setDisable(!canSkipModule(run));
        addButton.setDisable(!canAdd(run));
        removeButton.setDisable(!canRemove(run, selected));
        upButton.setDisable(!canMoveUp(run, selected));
        downButton.setDisable(!canMoveDown(run, selected));
    }

    /** C-35 (US-22): the chosen catalog exercise is appended to the remaining sequence. */
    @FXML
    private void onAdd() {
        List<Exercise> exercises = catalog.getAll();
        if (exercises.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION, EMPTY_CATALOG_MESSAGE);
            alert.initOwner(addButton.getScene().getWindow());
            alert.setTitle(ADD_TITLE);
            ViewLoader.style(alert);
            alert.showAndWait();
            return;
        }
        ChoiceDialog<Exercise> chooser = new ChoiceDialog<>(exercises.get(0), exercises);
        chooser.initOwner(addButton.getScene().getWindow());
        chooser.setTitle(ADD_TITLE);
        chooser.setHeaderText(ADD_HEADER);
        ViewLoader.style(chooser);
        chooser.showAndWait()
                // The run keeps ticking while the dialog is open: it may have ended meanwhile.
                .filter(chosen -> canAdd(run))
                .ifPresent(chosen -> {
                    // A catalog exercise is already the effective one: no override to resolve.
                    run.addExercise(chosen);
                    refresh();
                    upcomingList.scrollTo(upcomingList.getItems().size() - 1);
                });
    }

    /** C-36 (US-23): the selected exercise, not started yet, leaves the remaining sequence. */
    @FXML
    private void onRemove() {
        int selected = selectedRow();
        // Asked again: the button may be one change old.
        if (canRemove(run, selected)) {
            run.removeUpcoming(selected);
            refresh();
        }
    }

    /** C-39 (US-57): the selected exercise goes one place up and stays selected. */
    @FXML
    private void onMoveUp() {
        int selected = selectedRow();
        if (canMoveUp(run, selected)) {
            run.moveUpcomingUp(selected);
            refresh();
            upcomingList.getSelectionModel().select(selected - 1);
        }
    }

    /** C-40 (US-58): the selected exercise goes one place down and stays selected. */
    @FXML
    private void onMoveDown() {
        int selected = selectedRow();
        if (canMoveDown(run, selected)) {
            run.moveUpcomingDown(selected);
            refresh();
            upcomingList.getSelectionModel().select(selected + 1);
        }
    }

    /**
     * C-37 (US-54): the run stops the current exercise and starts the first one after its module;
     * the new Running state refreshes the list and the Session Monitor.
     */
    @FXML
    private void onSkipModule() {
        if (canSkipModule(run)) {
            run.skipModule();
        }
    }

    /**
     * Upcoming exercises and buttons, as the run allows them now. A new list clears the
     * selection, so a position chosen before a change is never used after it.
     */
    private void refresh() {
        upcomingList.getItems().setAll(rows(run.getUpcomingExercises()));
        updateButtons();
    }

    private int selectedRow() {
        return upcomingList.getSelectionModel().getSelectedIndex();
    }

    /**
     * @param run the protocol being executed, null for a single exercise
     * @return true if an exercise can be added now: only while the run is in progress (US-22)
     */
    static boolean canAdd(ProtocolRun run) {
        return run != null && run.canAddExercise();
    }

    /**
     * @param run      the protocol being executed, null for a single exercise
     * @param selected the selected row, as in {@link ProtocolRun#getUpcomingExercises()};
     *                 {@value #NO_SELECTION} when no row is selected
     * @return true if that exercise can be removed now: it is not started yet and the run is in
     *         progress (US-23)
     */
    static boolean canRemove(ProtocolRun run, int selected) {
        return run != null && run.canRemoveUpcoming(selected);
    }

    /**
     * @param run      the protocol being executed, null for a single exercise
     * @param selected the selected row, {@value #NO_SELECTION} when none
     * @return true if that exercise can go one place up: not the first row, which would pass the
     *         current exercise (US-57)
     */
    static boolean canMoveUp(ProtocolRun run, int selected) {
        return run != null && run.canMoveUpcomingUp(selected);
    }

    /**
     * @param run      the protocol being executed, null for a single exercise
     * @param selected the selected row, {@value #NO_SELECTION} when none
     * @return true if that exercise can go one place down: not the last row (US-58)
     */
    static boolean canMoveDown(ProtocolRun run, int selected) {
        return run != null && run.canMoveUpcomingDown(selected);
    }

    /**
     * @param run the protocol being executed, null for a single exercise
     * @return true if the rest of the current module can be skipped now (US-54)
     */
    static boolean canSkipModule(ProtocolRun run) {
        return run != null && run.canSkipModule();
    }

    /**
     * @param upcoming the exercises not started yet, in order
     * @return one row each, numbered from 1
     */
    static List<String> rows(List<Exercise> upcoming) {
        return IntStream.range(0, upcoming.size())
                .mapToObj(index -> rowText(index + 1, upcoming.get(index)))
                .toList();
    }

    /**
     * @param number   position shown to the clinician, from 1
     * @param exercise the upcoming exercise
     * @return for example "1. Squat · 00:30" or "2. Lunge · 10 reps"
     */
    static String rowText(int number, Exercise exercise) {
        Integer seconds = exercise.getDurationSeconds();
        String amount = seconds != null
                ? DurationText.minutesSeconds(seconds)
                : String.format(REPETITIONS_FORMAT, exercise.getTargetRepetitions());
        return String.format(ROW_FORMAT, number, exercise.getName(), amount);
    }
}
