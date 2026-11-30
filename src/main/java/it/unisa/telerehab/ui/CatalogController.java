package it.unisa.telerehab.ui;

import java.util.function.Consumer;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.service.ExerciseCatalog;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controller of {@code catalog-view.fxml}, the Catalog tab (B-08, B-09, US-02).
 * <p>
 * It shows the exercises of the shared {@link ExerciseCatalog} and opens the exercise form in a
 * modal window through the shared {@link ViewLoader}, so the form controller receives the same
 * services (D-02). The table is refreshed when the tab opens and after the form is closed.
 */
public class CatalogController {

    static final String EXERCISE_FORM_VIEW = "exercise-form-view.fxml";
    static final String NEW_EXERCISE_WINDOW_TITLE = "New exercise";
    static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    static final String VIEW_LOADER_REQUIRED_MESSAGE = "View loader is required.";
    static final String EMPTY_CATALOG_MESSAGE = "No exercises yet. Click 'New exercise' to create one.";

    private final ExerciseCatalog catalog;
    private final ViewLoader viewLoader;

    @FXML private TableView<Exercise> exerciseTable;
    @FXML private TableColumn<Exercise, String> nameColumn;
    @FXML private TableColumn<Exercise, String> districtColumn;
    @FXML private TableColumn<Exercise, Integer> intensityColumn;

    /**
     * @param catalog    the shared exercise catalog, not null
     * @param viewLoader the shared loader used to open the exercise form, not null
     * @throws IllegalArgumentException if an argument is null
     */
    public CatalogController(ExerciseCatalog catalog, ViewLoader viewLoader) {
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        if (viewLoader == null) {
            throw new IllegalArgumentException(VIEW_LOADER_REQUIRED_MESSAGE);
        }
        this.catalog = catalog;
        this.viewLoader = viewLoader;
    }

    @FXML
    private void initialize() {
        nameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getName()));
        districtColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDistrict().getDisplayName()));
        intensityColumn.setCellValueFactory(
                cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getIntensity()));
                exerciseTable.setPlaceholder(new Label(EMPTY_CATALOG_MESSAGE));
        refresh();
    }

    @FXML
    private void onNewExercise() {
        openExerciseForm(NEW_EXERCISE_WINDOW_TITLE, form -> { });
    }

    /** Reloads the table from the catalog, in catalog (insertion) order. */
    private void refresh() {
        exerciseTable.setItems(FXCollections.observableArrayList(catalog.getAll()));
    }

    /**
     * Opens the exercise form in a modal window, waits until it is closed and then refreshes
     * the table. Also meant for the Edit button (D-06):
     * {@code openExerciseForm("Edit exercise", form -> form.editExercise(selected))}.
     *
     * @param windowTitle title of the form window
     * @param prepare     called with the form controller before the window is shown
     */
    private void openExerciseForm(String windowTitle, Consumer<ExerciseFormController> prepare) {
        ViewLoader.LoadedView<ExerciseFormController> form = viewLoader.load(EXERCISE_FORM_VIEW);
        prepare.accept(form.controller());

        Stage dialog = new Stage();
        dialog.setTitle(windowTitle);
        dialog.initOwner(exerciseTable.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(form.root()));
        dialog.showAndWait();
        refresh();
    }
}