package it.unisa.telerehab.ui;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import it.unisa.telerehab.filter.CompositeFilter;
import it.unisa.telerehab.filter.DistrictFilter;
import it.unisa.telerehab.filter.ExcludeTagsFilter;
import it.unisa.telerehab.filter.MaxIntensityFilter;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ExerciseInUseException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controller of {@code catalog-view.fxml}, the Catalog tab (US-02..US-05, US-37..US-44).
 * The filters it uses are in the package {@code filter} (B-31).
 * <p>
 * It shows the exercises of the shared {@link ExerciseCatalog} that the active filters let
 * through (district B-19, excluded tags B-20, maximum intensity B-21; D-16: the filters act on
 * this view, never on the catalog); "Clear filters" removes them all at once (B-22) and
 * "Generate protocol" creates a protocol with the visible exercises (B-23). It opens
 * the exercise form in a modal window through the shared {@link ViewLoader} for New and Edit
 * (D-06), deletes with confirmation (D-10), and in the details panel shows the selected
 * exercise with its clinical tags, which the clinician can add (B-15) and remove (B-16). Tags
 * are shown as coloured chips in the table and in the details panel (B-17). The table is
 * refreshed when the tab opens and after every change of the catalog or of the filters.
 */
public class CatalogController {

    static final String EXERCISE_FORM_VIEW = "exercise-form-view.fxml";
    static final String NEW_EXERCISE_WINDOW_TITLE = "New exercise";
    static final String EDIT_EXERCISE_WINDOW_TITLE = "Edit exercise";
    static final String DELETE_TITLE = "Delete exercise";
    static final String DELETE_QUESTION = "Delete the exercise \"%s\"?";
    static final String DELETE_WARNING = "The exercise is removed from the catalog.";
    static final String DELETE_BLOCKED_HEADER = "The exercise cannot be deleted";
    static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    static final String VIEW_LOADER_REQUIRED_MESSAGE = "View loader is required.";
    static final String EMPTY_CATALOG_MESSAGE = "No exercises yet. Click 'New exercise' to create one.";
    static final String NOT_SET = "-";
    static final String EMPTY = "";
    static final String NO_TAGS_MESSAGE = "No tags";
    static final String NO_MATCH_MESSAGE = "No exercise matches the filters.";
    static final String ALL_DISTRICTS_TEXT = "All districts";
    static final String VISIBLE_COUNT_FORMAT = "%d of %d exercises visible";
    static final String NO_EXCLUDED_TAGS_TEXT = "None";
    static final String EXCLUDED_TAGS_SEPARATOR = ", ";
    static final String PROTOCOL_FORM_VIEW = "protocol-form-view.fxml";
    static final String START_SESSION_VIEW = "start-session-view.fxml";
    static final String START_SESSION_WINDOW_TITLE = "Start session";
    static final String GENERATE_PROTOCOL_WINDOW_TITLE = "Generate protocol";
    static final String PROTOCOL_GENERATED_HEADER = "Protocol generated";
    static final String PROTOCOL_GENERATED_FORMAT =
            "\"%s\" contains %d exercises. You can open and edit it in the Protocols tab.";

    private final ExerciseCatalog catalog;
    private final ViewLoader viewLoader;
    /** The active filters of this view, in AND (Composite, B-18); empty = whole catalog. */
    private final CompositeFilter filters = new CompositeFilter();
    /** The district filter in {@link #filters}, or null when "All districts" is chosen. */
    private DistrictFilter districtFilter;
    /** The excluded-tags filter in {@link #filters}, or null when no tag is excluded. */
    private ExcludeTagsFilter excludeTagsFilter;
    /** The maximum-intensity filter in {@link #filters}, or null when the maximum is the top. */
    private MaxIntensityFilter maxIntensityFilter;
    /** One check box per tag in the "Exclude contraindications" menu (B-20). */
    private final Map<ClinicalTag, CheckBox> excludeTagBoxes = new EnumMap<>(ClinicalTag.class);

    @FXML private ChoiceBox<DistrictChoice> districtChoice;
    @FXML private MenuButton excludeTagsButton;
    @FXML private Spinner<Integer> maxIntensitySpinner;
    @FXML private Button clearFiltersButton;
    @FXML private Label visibleCountLabel;
    @FXML private Button generateProtocolButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Button startSessionButton;
    @FXML private TableView<Exercise> exerciseTable;
    @FXML private TableColumn<Exercise, String> nameColumn;
    @FXML private TableColumn<Exercise, String> districtColumn;
    @FXML private TableColumn<Exercise, Integer> intensityColumn;
    @FXML private TableColumn<Exercise, Set<ClinicalTag>> tagsColumn;
    @FXML private Label nameValue;
    @FXML private Label districtValue;
    @FXML private Label durationValue;
    @FXML private Label repetitionsValue;
    @FXML private Label intensityValue;
    @FXML private Label maxHeartRateValue;
    @FXML private ListView<ClinicalTag> tagList;
    @FXML private Button removeTagButton;
    @FXML private ChoiceBox<ClinicalTag> tagChoice;
    @FXML private Button addTagButton;
    @FXML private Label tagMessage;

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
        // B-17 (US-39): tags as coloured chips, in the table and in the details panel.
        tagsColumn.setCellValueFactory(
                cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getTags()));
        tagsColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Set<ClinicalTag> tags, boolean empty) {
                super.updateItem(tags, empty);
                setText(null);
                setGraphic(empty || tags == null ? null : TagLabels.rowOf(tags));
            }
        });
        tagList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ClinicalTag tag, boolean empty) {
                super.updateItem(tag, empty);
                setText(null);
                setGraphic(empty || tag == null ? null : TagLabels.of(tag));
            }
        });
        exerciseTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldSelection, newSelection) -> showDetails(newSelection));
        // Edit (D-06) and Delete (D-10) are possible only on a selected exercise.
        editButton.disableProperty().bind(
                exerciseTable.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(editButton.disableProperty());
        // D-13 (US-14): a session is started for the selected exercise.
        startSessionButton.disableProperty().bind(editButton.disableProperty());
        // B-15, B-16: Add needs an exercise and a tag to add; Remove needs a tag selected in the
        // list of the exercise's tags. Selecting another exercise clears the previous message.
        tagList.setPlaceholder(new Label(NO_TAGS_MESSAGE));
        tagChoice.getItems().setAll(ClinicalTag.values());
        tagChoice.disableProperty().bind(
                exerciseTable.getSelectionModel().selectedItemProperty().isNull());
        addTagButton.disableProperty().bind(
                exerciseTable.getSelectionModel().selectedItemProperty().isNull()
                        .or(tagChoice.valueProperty().isNull()));
        removeTagButton.disableProperty().bind(
                tagList.getSelectionModel().selectedItemProperty().isNull());
        exerciseTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldSelection, newSelection) -> tagMessage.setText(EMPTY));
        // B-19 (US-40): the district filter of the filter bar; "All districts" means no filter.
        districtChoice.getItems().add(DistrictChoice.ALL);
        for (AnatomicalDistrict district : AnatomicalDistrict.values()) {
            districtChoice.getItems().add(new DistrictChoice(district));
        }
        districtChoice.setValue(DistrictChoice.ALL);
        districtChoice.valueProperty()
                .addListener((obs, oldChoice, newChoice) -> onDistrictChanged(newChoice));
        // B-20 (US-41): one check box per tag; the menu stays open so several tags can be ticked.
        for (ClinicalTag tag : ClinicalTag.values()) {
            CheckBox box = new CheckBox(tag.getDisplayName());
            box.selectedProperty()
                    .addListener((obs, wasSelected, isSelected) -> onExcludedTagsChanged());
            CustomMenuItem item = new CustomMenuItem(box);
            item.setHideOnClick(false);
            excludeTagsButton.getItems().add(item);
            excludeTagBoxes.put(tag, box);
        }
        excludeTagsButton.setText(NO_EXCLUDED_TAGS_TEXT);
        // B-21 (US-42): maximum intensity from 0 to 10; it starts at the top, so nothing is hidden.
        maxIntensitySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                Exercise.MIN_INTENSITY, Exercise.MAX_INTENSITY, Exercise.MAX_INTENSITY));
        maxIntensitySpinner.valueProperty()
                .addListener((obs, oldValue, newValue) -> onMaxIntensityChanged(newValue));
        // Observer: whoever changes the catalog, the table shows it again through the filters.
        catalog.addListener(this::refresh);
        showDetails(null);
        refresh();
    }

    @FXML
    private void onNewExercise() {
        openExerciseForm(NEW_EXERCISE_WINDOW_TITLE, form -> { });
    }

    /**
     * D-06 (US-04): opens the same form used for creation, prefilled with the selected exercise.
     * Validation and saving are the form's (B-07), so no code is duplicated here.
     */
    @FXML
    private void onEditExercise() {
        Exercise selected = exerciseTable.getSelectionModel().getSelectedItem();
        openExerciseForm(EDIT_EXERCISE_WINDOW_TITLE, form -> form.editExercise(selected));
    }

    /**
     * D-13 (US-14): opens the Start dialog for the selected exercise; the dialog starts the
     * session and opens the Session Monitor.
     */
    @FXML
    private void onStartSession() {
        Exercise selected = exerciseTable.getSelectionModel().getSelectedItem();
        ViewLoader.LoadedView<StartSessionController> dialog = viewLoader.load(START_SESSION_VIEW);
        dialog.controller().prepare(selected);
        showModal(START_SESSION_WINDOW_TITLE, dialog.root());
    }

    /**
     * D-10 (US-05): asks for confirmation, then removes the selected exercise. On Cancel nothing
     * changes. If protocols use the exercise the catalog refuses (D-02, D-09) and its message,
     * which lists those protocols, is shown as it is.
     */
    @FXML
    private void onDeleteExercise() {
        Exercise selected = exerciseTable.getSelectionModel().getSelectedItem();
        if (!confirmDeletion(selected)) {
            return;
        }
        try {
            catalog.remove(selected.getId());
        } catch (ExerciseInUseException e) {
            showDeletionBlocked(e.getMessage());
        }
        refresh();
    }

    /**
     * B-15 (US-37): adds the chosen tag to the selected exercise. The catalog refuses a tag the
     * exercise already has (B-14) and its message is shown as it is under the controls.
     */
    @FXML
    private void onAddTag() {
        Exercise selected = exerciseTable.getSelectionModel().getSelectedItem();
        ClinicalTag tag = tagChoice.getValue();
        changeTags(() -> catalog.addTag(selected.getId(), tag));
    }

    /**
     * B-16 (US-38): removes the tag selected in the details panel from the selected exercise;
     * its other tags stay as they are.
     */
    @FXML
    private void onRemoveTag() {
        Exercise selected = exerciseTable.getSelectionModel().getSelectedItem();
        ClinicalTag tag = tagList.getSelectionModel().getSelectedItem();
        changeTags(() -> catalog.removeTag(selected.getId(), tag));
    }

    /**
     * B-19 (US-40): replaces the district filter in the active filters and shows the table again.
     * The other filters (B-20, B-21) are not touched, so they stay combined in AND.
     */
    private void onDistrictChanged(DistrictChoice choice) {
        if (districtFilter != null) {
            filters.remove(districtFilter);
            districtFilter = null;
        }
        if (choice != null && choice.district() != null) {
            districtFilter = new DistrictFilter(choice.district());
            filters.add(districtFilter);
        }
        refresh();
    }

    /**
     * B-20 (US-41): replaces the excluded-tags filter with one built from the ticked tags (none
     * ticked: no filter) and shows the table again; the other filters stay as they are.
     */
    private void onExcludedTagsChanged() {
        Set<ClinicalTag> excluded = EnumSet.noneOf(ClinicalTag.class);
        excludeTagBoxes.forEach((tag, box) -> {
            if (box.isSelected()) {
                excluded.add(tag);
            }
        });
        if (excludeTagsFilter != null) {
            filters.remove(excludeTagsFilter);
            excludeTagsFilter = null;
        }
        if (!excluded.isEmpty()) {
            excludeTagsFilter = new ExcludeTagsFilter(excluded);
            filters.add(excludeTagsFilter);
        }
        excludeTagsButton.setText(excluded.isEmpty()
                ? NO_EXCLUDED_TAGS_TEXT
                : excluded.stream()
                        .map(ClinicalTag::getDisplayName)
                        .collect(Collectors.joining(EXCLUDED_TAGS_SEPARATOR)));
        refresh();
    }

    /**
     * B-21 (US-42): replaces the maximum-intensity filter and shows the table again. At the top
     * value no filter is needed, because every exercise is at most {@value Exercise#MAX_INTENSITY}.
     */
    private void onMaxIntensityChanged(Integer maxIntensity) {
        if (maxIntensityFilter != null) {
            filters.remove(maxIntensityFilter);
            maxIntensityFilter = null;
        }
        if (maxIntensity != null && maxIntensity < Exercise.MAX_INTENSITY) {
            maxIntensityFilter = new MaxIntensityFilter(maxIntensity);
            filters.add(maxIntensityFilter);
        }
        refresh();
    }

    /**
     * B-22 (US-43): removes every active filter and puts the filter bar back to its starting
     * state: "All districts", no tag excluded, maximum intensity {@value Exercise#MAX_INTENSITY}.
     * The table shows the whole catalog again, in catalog order.
     */
    @FXML
    private void onClearFilters() {
        districtChoice.setValue(DistrictChoice.ALL);
        excludeTagBoxes.values().forEach(box -> box.setSelected(false));
        maxIntensitySpinner.getValueFactory().setValue(Exercise.MAX_INTENSITY);
        filters.clear();
        districtFilter = null;
        excludeTagsFilter = null;
        maxIntensityFilter = null;
        excludeTagsButton.setText(NO_EXCLUDED_TAGS_TEXT);
        refresh();
    }

    /**
     * B-23 (US-44): opens the protocol form, prepared with the visible exercises in catalog
     * order (the order of the table), so name and profile are asked with the same validation as
     * US-06. On Save the form calls {@code createFromExercises}; the new protocol is a normal
     * protocol, shown and editable in the Protocols tab. On Cancel nothing is created.
     */
    @FXML
    private void onGenerateProtocol() {
        List<UUID> exerciseIds = exerciseTable.getItems().stream()
                .map(Exercise::getId)
                .toList();
        ViewLoader.LoadedView<ProtocolFormController> form = viewLoader.load(PROTOCOL_FORM_VIEW);
        form.controller().prepareFromExercises(exerciseIds);
        showModal(GENERATE_PROTOCOL_WINDOW_TITLE, form.root());
        form.controller().getCreatedProtocol().ifPresent(protocol -> {
            Alert done = new Alert(Alert.AlertType.INFORMATION);
            done.initOwner(exerciseTable.getScene().getWindow());
            done.setTitle(GENERATE_PROTOCOL_WINDOW_TITLE);
            done.setHeaderText(PROTOCOL_GENERATED_HEADER);
            done.setContentText(String.format(PROTOCOL_GENERATED_FORMAT,
                    protocol.getName(), protocol.getItems().size()));
            done.showAndWait();
        });
    }

    /**
     * Runs a tag change on the catalog: on success refreshes the table (the same exercise stays
     * selected, so the details show the new tags); on refusal shows the catalog's message.
     */
    private void changeTags(Runnable change) {
        tagMessage.setText(EMPTY);
        try {
            change.run();
        } catch (IllegalArgumentException e) {
            tagMessage.setText(e.getMessage());
            return;
        }
        refresh();
    }

    /** @return true only if the user chose OK; closing the dialog counts as Cancel */
    private boolean confirmDeletion(Exercise exercise) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(exerciseTable.getScene().getWindow());
        confirmation.setTitle(DELETE_TITLE);
        confirmation.setHeaderText(String.format(DELETE_QUESTION, exercise.getName()));
        confirmation.setContentText(DELETE_WARNING);
        return confirmation.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private void showDeletionBlocked(String message) {
        Alert blocked = new Alert(Alert.AlertType.WARNING);
        blocked.initOwner(exerciseTable.getScene().getWindow());
        blocked.setTitle(DELETE_TITLE);
        blocked.setHeaderText(DELETE_BLOCKED_HEADER);
        blocked.setContentText(message);
        blocked.showAndWait();
    }

    /**
     * Reloads the table with the exercises the active filters let through, in catalog
     * (insertion) order, and selects again the exercise that was selected, if it is still
     * visible. Called after every change of the catalog or of the filters (B-19..B-23).
     */
    private void refresh() {
        Exercise selected = exerciseTable.getSelectionModel().getSelectedItem();
        List<Exercise> all = catalog.getAll();
        List<Exercise> visible = filters.filter(all);
        exerciseTable.setItems(FXCollections.observableArrayList(visible));
        exerciseTable.setPlaceholder(
                new Label(all.isEmpty() ? EMPTY_CATALOG_MESSAGE : NO_MATCH_MESSAGE));
        visibleCountLabel.setText(String.format(VISIBLE_COUNT_FORMAT, visible.size(), all.size()));
        // B-22: there is nothing to clear while no filter is active.
        clearFiltersButton.setDisable(filters.isEmpty());
        // B-23: a protocol is generated only from at least one visible exercise.
        generateProtocolButton.setDisable(visible.isEmpty());
        // The edited exercise equals the old one (same id), so the table would not redraw its
        // row and would keep showing the old values: force every row to be redrawn.
        exerciseTable.refresh();
        // Exercise equality is by id, so after an edit the new version of the same exercise is
        // selected and the details panel shows the updated values (US-03, US-04).
        if (selected != null && exerciseTable.getItems().contains(selected)) {
            exerciseTable.getSelectionModel().select(selected);
        }
    }

    /**
     * Shows all the parameters of the selected exercise in the details panel (B-12, US-03).
     *
     * @param exercise the selected exercise, or null to empty the panel
     */
    private void showDetails(Exercise exercise) {
        if (exercise == null) {
            nameValue.setText(EMPTY);
            districtValue.setText(EMPTY);
            durationValue.setText(EMPTY);
            repetitionsValue.setText(EMPTY);
            intensityValue.setText(EMPTY);
            maxHeartRateValue.setText(EMPTY);
            tagList.getItems().clear();
            return;
        }
        nameValue.setText(exercise.getName());
        districtValue.setText(exercise.getDistrict().getDisplayName());
        durationValue.setText(valueOrNotSet(exercise.getDurationSeconds()));
        repetitionsValue.setText(valueOrNotSet(exercise.getTargetRepetitions()));
        intensityValue.setText(String.valueOf(exercise.getIntensity()));
        maxHeartRateValue.setText(String.valueOf(exercise.getMaxSafeHeartRate()));
        tagList.getItems().setAll(exercise.getTags());
    }

    /** Duration and repetitions are optional: exactly one of them is null. */
    private static String valueOrNotSet(Integer value) {
        return (value == null) ? NOT_SET : String.valueOf(value);
    }

    /**
     * Opens the exercise form in a modal window, waits until it is closed and then refreshes
     * the table. Used by the New exercise and Edit buttons.
     *
     * @param windowTitle title of the form window
     * @param prepare     called with the form controller before the window is shown
     */
    private void openExerciseForm(String windowTitle, Consumer<ExerciseFormController> prepare) {
        ViewLoader.LoadedView<ExerciseFormController> form = viewLoader.load(EXERCISE_FORM_VIEW);
        prepare.accept(form.controller());
        showModal(windowTitle, form.root());
        refresh();
    }

    /** Shows a form in a modal window over the Catalog tab and waits until it is closed. */
    private void showModal(String windowTitle, Parent root) {
        Stage dialog = new Stage();
        dialog.setTitle(windowTitle);
        dialog.initOwner(exerciseTable.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(root));
        dialog.showAndWait();
    }

    /**
     * One entry of the district ChoiceBox of the filter bar (B-19): a district, or {@link #ALL}
     * for no district filter. Its text is what the ChoiceBox shows.
     */
    record DistrictChoice(AnatomicalDistrict district) {

        static final DistrictChoice ALL = new DistrictChoice(null);

        @Override
        public String toString() {
            return district == null ? ALL_DISTRICTS_TEXT : district.getDisplayName();
        }
    }
}