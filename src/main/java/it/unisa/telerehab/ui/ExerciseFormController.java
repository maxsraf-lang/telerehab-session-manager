package it.unisa.telerehab.ui;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.service.ExerciseCatalog;
import javafx.fxml.FXML;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;

/**
 * Controller of {@code exercise-form-view.fxml}, used both to create (US-01) and to edit
 * (US-04, D-06) an exercise.
 * <p>
 * It receives the shared {@link ExerciseCatalog} from the {@code ControllerFactory} (D-02) and
 * never creates services. It contains no validation rules: they all live in
 * {@code Exercise.Builder.build()}, whose message is shown as it is in the error label.
 * <p>
 * The form is opened in its own window with {@code ViewLoader.load("exercise-form-view.fxml")}:
 * a valid Save and Cancel close that window.
 */
public class ExerciseFormController {

    static final String CREATE_TITLE = "Create exercise";
    static final String EDIT_TITLE = "Edit exercise";
    static final String DURATION_LABEL = "Duration (s)";
    static final String REPETITIONS_LABEL = "Repetitions";
    static final String INTENSITY_FIELD = "Intensity";
    static final String MAX_HR_FIELD = "Max safe heart rate";
    static final String NOT_A_NUMBER_MESSAGE = " must be a whole number.";
    static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    static final String EXERCISE_REQUIRED_MESSAGE = "Exercise to edit is required.";

    private final ExerciseCatalog catalog;

    /** Exercise being edited, or null when the form creates a new exercise. */
    private Exercise editedExercise;

    @FXML private Label titleLabel;
    @FXML private TextField nameField;
    @FXML private ChoiceBox<AnatomicalDistrict> districtChoice;
    @FXML private ToggleGroup amountTypeGroup;
    @FXML private RadioButton durationRadio;
    @FXML private RadioButton repetitionsRadio;
    @FXML private Label amountLabel;
    @FXML private TextField amountField;
    @FXML private Spinner<Integer> intensitySpinner;
    @FXML private TextField maxHeartRateField;
    @FXML private Label errorLabel;

    /**
     * @param catalog the shared exercise catalog, not null
     * @throws IllegalArgumentException if {@code catalog} is null
     */
    public ExerciseFormController(ExerciseCatalog catalog) {
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        this.catalog = catalog;
    }

    @FXML
    private void initialize() {
        titleLabel.setText(CREATE_TITLE);
        districtChoice.getItems().setAll(AnatomicalDistrict.values());
        intensitySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                Exercise.MIN_INTENSITY, Exercise.MAX_INTENSITY, Exercise.MIN_INTENSITY));
        amountTypeGroup.selectedToggleProperty()
                .addListener((obs, oldToggle, newToggle) -> updateAmountLabel());
        updateAmountLabel();
    }

    /**
     * Switches the form to edit mode (US-04, D-06): fills the fields with the values of
     * {@code exercise}. Save then replaces it in the catalog, keeping its id.
     * Call it after loading the view and before showing the window.
     *
     * @param exercise the catalog exercise to edit, not null
     * @throws IllegalArgumentException if {@code exercise} is null
     */
    public void editExercise(Exercise exercise) {
        if (exercise == null) {
            throw new IllegalArgumentException(EXERCISE_REQUIRED_MESSAGE);
        }
        editedExercise = exercise;
        titleLabel.setText(EDIT_TITLE);
        nameField.setText(exercise.getName());
        districtChoice.setValue(exercise.getDistrict());
        boolean hasDuration = exercise.getDurationSeconds() != null;
        if (hasDuration) {
            durationRadio.setSelected(true);
            amountField.setText(String.valueOf(exercise.getDurationSeconds()));
        } else {
            repetitionsRadio.setSelected(true);
            amountField.setText(String.valueOf(exercise.getTargetRepetitions()));
        }
        intensitySpinner.getValueFactory().setValue(exercise.getIntensity());
        maxHeartRateField.setText(String.valueOf(exercise.getMaxSafeHeartRate()));
        errorLabel.setText("");
    }

    @FXML
    private void onSave() {
        errorLabel.setText("");
        try {
            Exercise exercise = readForm().build();
            if (editedExercise == null) {
                catalog.add(exercise);
            } else {
                catalog.update(exercise.getId(), exercise);
            }
            closeWindow();
        } catch (IllegalArgumentException e) {
            // Also catches NumberFormatException (a subclass), thrown by parseInt with a clear message.
            // If anything fails, add/update is never reached: nothing is saved.
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        closeWindow();
    }

    /**
     * Copies the fields into a builder: a new one when creating, a copy of the edited
     * exercise (same id) when editing.
     */
    private Exercise.Builder readForm() {
        Integer amount = parseOptionalInt(amountField.getText(), amountLabel.getText());
        boolean isDuration = durationRadio.isSelected();
        Exercise.Builder builder = (editedExercise == null)
                ? Exercise.builder()
                : editedExercise.toBuilder();
        return builder
                .name(nameField.getText())
                .district(districtChoice.getValue())
                // Both always set: switching type while editing must clear the other value.
                .durationSeconds(isDuration ? amount : null)
                .targetRepetitions(isDuration ? null : amount)
                .intensity(parseInt(intensitySpinner.getEditor().getText(), INTENSITY_FIELD))
                .maxSafeHeartRate(parseInt(maxHeartRateField.getText(), MAX_HR_FIELD));
    }

    private void updateAmountLabel() {
        amountLabel.setText(durationRadio.isSelected() ? DURATION_LABEL : REPETITIONS_LABEL);
    }

    private void closeWindow() {
        nameField.getScene().getWindow().hide();
    }

    /** Converts text to int; on failure throws NumberFormatException with a message for the user. */
    private static int parseInt(String text, String fieldName) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new NumberFormatException(fieldName + NOT_A_NUMBER_MESSAGE);
        }
    }

    /** Empty field becomes null: the builder decides whether that is allowed. */
    private static Integer parseOptionalInt(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return parseInt(text, fieldName);
    }
}