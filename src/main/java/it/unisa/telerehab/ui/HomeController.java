package it.unisa.telerehab.ui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import it.unisa.telerehab.model.SessionRecord;
import it.unisa.telerehab.service.DashboardService;
import it.unisa.telerehab.service.DashboardService.PrescribedExercise;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controller of {@code home-view.fxml}, the home screen shown at start-up (US-60, B-24, D-38).
 * It replaces the Pre-Game {@code hello-view.fxml}. Its entries open the Catalog and the
 * Protocols screens, and it shows the dashboard: the most prescribed exercises (B-27, US-45)
 * and the recently completed protocols (B-29, US-46).
 * The dashboard is computed again every time the Home is shown, so it follows every change of
 * the catalog, of the protocols and of the session history.
 */
public class HomeController {

    static final String NAVIGATOR_REQUIRED_MESSAGE = "Navigator is required.";
    static final String DASHBOARD_REQUIRED_MESSAGE = "Dashboard service is required.";
    static final String NO_PRESCRIPTIONS_MESSAGE =
            "No exercise is in a protocol yet. Add exercises to a protocol to see them here.";
    static final String NO_COMPLETED_MESSAGE =
            "No session completed yet. Completed sessions appear here, stopped ones do not.";
    static final String ONE_PRESCRIPTION_TEXT = "1 prescription";
    static final String PRESCRIPTIONS_FORMAT = "%d prescriptions";
    static final String RANK_STYLE = "chip";
    static final String NAME_STYLE = "strong";
    static final String COUNT_STYLE = "muted";
    static final String DATE_STYLE = "muted";
    /** End date of a completed session, for example "14 Dec 2026, 10:30". */
    static final DateTimeFormatter ENDED_AT_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);
    static final String EMPTY_STYLE = "muted";
    static final double ROW_SPACING = 8;

    private final Navigator navigator;
    private final DashboardService dashboard;

    @FXML private VBox mostPrescribedBox;
    @FXML private VBox recentlyCompletedBox;

    /**
     * @param navigator shows the other screens of the main window, not null
     * @param dashboard computes the figures of the dashboard, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public HomeController(Navigator navigator, DashboardService dashboard) {
        if (navigator == null) {
            throw new IllegalArgumentException(NAVIGATOR_REQUIRED_MESSAGE);
        }
        if (dashboard == null) {
            throw new IllegalArgumentException(DASHBOARD_REQUIRED_MESSAGE);
        }
        this.navigator = navigator;
        this.dashboard = dashboard;
    }

    @FXML
    private void initialize() {
        // B-27: the Home is shown at start-up and every time its tab is selected again.
        navigator.addShowListener(Screen.HOME, this::refreshDashboard);
        refreshDashboard();
    }

    @FXML
    void onCatalog() {
        navigator.show(Screen.CATALOG);
    }

    @FXML
    void onProtocols() {
        navigator.show(Screen.PROTOCOLS);
    }

    /**
     * "Start a session": a session starts from an exercise of the catalog (Start session button,
     * D-13), so the Catalog is opened, where the clinician selects the exercise.
     */
    @FXML
    void onStartSession() {
        navigator.show(Screen.CATALOG);
    }

    /** Computes both panels of the dashboard again. */
    private void refreshDashboard() {
        showMostPrescribed();
        showRecentlyCompleted();
    }

    /**
     * B-27 (US-45): one row per most prescribed exercise, with its position, name and number of
     * prescriptions; a message when no exercise is in a protocol.
     */
    private void showMostPrescribed() {
        List<PrescribedExercise> rows = dashboard.mostPrescribed();
        mostPrescribedBox.getChildren().clear();
        if (rows.isEmpty()) {
            mostPrescribedBox.getChildren().add(emptyMessage(NO_PRESCRIPTIONS_MESSAGE));
            return;
        }
        int position = 1;
        for (PrescribedExercise row : rows) {
            Label rank = new Label(String.valueOf(position++));
            rank.getStyleClass().add(RANK_STYLE);
            Label name = new Label(row.exercise().getName());
            name.getStyleClass().add(NAME_STYLE);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label count = new Label(prescriptionsText(row.count()));
            count.getStyleClass().add(COUNT_STYLE);
            HBox line = new HBox(ROW_SPACING, rank, name, spacer, count);
            line.setAlignment(Pos.CENTER_LEFT);
            mostPrescribedBox.getChildren().add(line);
        }
    }

    /**
     * B-29 (US-46): one row per recently completed session, the most recent first, with its name
     * and end date; a message when no session has been completed (Stopped ones are not shown).
     */
    private void showRecentlyCompleted() {
        List<SessionRecord> records = dashboard.recentlyCompleted();
        recentlyCompletedBox.getChildren().clear();
        if (records.isEmpty()) {
            recentlyCompletedBox.getChildren().add(emptyMessage(NO_COMPLETED_MESSAGE));
            return;
        }
        for (SessionRecord record : records) {
            Label name = new Label(record.name());
            name.getStyleClass().add(NAME_STYLE);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label date = new Label(endedAtText(record.endedAt()));
            date.getStyleClass().add(DATE_STYLE);
            HBox line = new HBox(ROW_SPACING, name, spacer, date);
            line.setAlignment(Pos.CENTER_LEFT);
            recentlyCompletedBox.getChildren().add(line);
        }
    }

    private static Label emptyMessage(String text) {
        Label empty = new Label(text);
        empty.getStyleClass().add(EMPTY_STYLE);
        empty.setWrapText(true);
        return empty;
    }

    /**
     * @param endedAt when the session ended, not null
     * @return the date as shown in the dashboard, for example "14 Dec 2026, 10:30"
     */
    static String endedAtText(LocalDateTime endedAt) {
        return ENDED_AT_FORMAT.format(endedAt);
    }

    /**
     * @param count number of prescriptions, at least 1
     * @return "1 prescription" or "N prescriptions"
     */
    static String prescriptionsText(int count) {
        return count == 1 ? ONE_PRESCRIPTION_TEXT : String.format(PRESCRIPTIONS_FORMAT, count);
    }
}