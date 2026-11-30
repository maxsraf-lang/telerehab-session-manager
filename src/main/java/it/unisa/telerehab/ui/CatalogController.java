package it.unisa.telerehab.ui;

import java.util.function.Consumer;

import it.unisa.telerehab.model.Exercise;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controller of {@code catalog-view.fxml}, the Catalog tab (B-08, US-02).
 * <p>
 * It opens the exercise form in a modal window through the shared {@link ViewLoader}, so the
 * form controller receives the shared services (D-02).
 */
public class CatalogController {

    static final String EXERCISE_FORM_VIEW = "exercise-form-view.fxml";
    static final String NEW_EXERCISE_WINDOW_TITLE = "New exercise";
    static final String VIEW_LOADER_REQUIRED_MESSAGE = "View loader is required.";

    private final ViewLoader viewLoader;

    @FXML private TableView<Exercise> exerciseTable;

    /**
     * @param viewLoader the shared loader used to open the exercise form, not null
     * @throws IllegalArgumentException if {@code viewLoader} is null
     */
    public CatalogController(ViewLoader viewLoader) {
        if (viewLoader == null) {
            throw new IllegalArgumentException(VIEW_LOADER_REQUIRED_MESSAGE);
        }
        this.viewLoader = viewLoader;
    }

    @FXML
    private void onNewExercise() {
        openExerciseForm(NEW_EXERCISE_WINDOW_TITLE, form -> { });
    }

    /**
     * Opens the exercise form in a modal window and waits until it is closed.
     * Also meant for the Edit button (D-06):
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
        // B-09: refresh the table from the catalog here.
    }
}