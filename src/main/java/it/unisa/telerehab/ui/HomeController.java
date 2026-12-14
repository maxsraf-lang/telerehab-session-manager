package it.unisa.telerehab.ui;

import java.util.List;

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
 * Protocols screens, and it shows the dashboard: the most prescribed exercises (B-27, US-45).
 * The dashboard is computed again every time the Home is shown, so it follows every change of
 * the catalog and of the protocols.
 */
public class HomeController {

    static final String NAVIGATOR_REQUIRED_MESSAGE = "Navigator is required.";
    static final String DASHBOARD_REQUIRED_MESSAGE = "Dashboard service is required.";
    static final String NO_PRESCRIPTIONS_MESSAGE =
            "No exercise is in a protocol yet. Add exercises to a protocol to see them here.";
    static final String ONE_PRESCRIPTION_TEXT = "1 prescription";
    static final String PRESCRIPTIONS_FORMAT = "%d prescriptions";
    static final String RANK_STYLE = "chip";
    static final String NAME_STYLE = "strong";
    static final String COUNT_STYLE = "muted";
    static final String EMPTY_STYLE = "muted";
    static final double ROW_SPACING = 8;

    private final Navigator navigator;
    private final DashboardService dashboard;

    @FXML private VBox mostPrescribedBox;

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

    /**
     * B-27 (US-45): one row per most prescribed exercise, with its position, name and number of
     * prescriptions; a message when no exercise is in a protocol.
     */
    private void refreshDashboard() {
        List<PrescribedExercise> rows = dashboard.mostPrescribed();
        mostPrescribedBox.getChildren().clear();
        if (rows.isEmpty()) {
            Label empty = new Label(NO_PRESCRIPTIONS_MESSAGE);
            empty.getStyleClass().add(EMPTY_STYLE);
            empty.setWrapText(true);
            mostPrescribedBox.getChildren().add(empty);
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
     * @param count number of prescriptions, at least 1
     * @return "1 prescription" or "N prescriptions"
     */
    static String prescriptionsText(int count) {
        return count == 1 ? ONE_PRESCRIPTION_TEXT : String.format(PRESCRIPTIONS_FORMAT, count);
    }
}