package it.unisa.telerehab.ui;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.command.AddExerciseCommand;
import it.unisa.telerehab.command.AddModulesCommand;
import it.unisa.telerehab.command.CommandHistory;
import it.unisa.telerehab.command.DuplicateModuleCommand;
import it.unisa.telerehab.command.EditItemParametersCommand;
import it.unisa.telerehab.command.ExerciseNames;
import it.unisa.telerehab.command.GroupCommand;
import it.unisa.telerehab.command.ItemNames;
import it.unisa.telerehab.command.MoveDownCommand;
import it.unisa.telerehab.command.MoveItemCommand;
import it.unisa.telerehab.command.MoveUpCommand;
import it.unisa.telerehab.command.ProtocolCommand;
import it.unisa.telerehab.command.RemoveItemCommand;
import it.unisa.telerehab.command.UngroupCommand;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ExerciseItem;
import it.unisa.telerehab.model.ParameterOverrides;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyModule;
import it.unisa.telerehab.persistence.ModuleLibraryStore;
import it.unisa.telerehab.persistence.ProtocolFileStore;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;
import it.unisa.telerehab.service.SessionActivity;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controller of the Protocols tab (MVC: the view is {@code protocols-view.fxml}), laid out as
 * screen 4 of the interface design (C-20).
 * <p>
 * It only translates user actions into calls to the service and the model, and shows their
 * results. Every change to a protocol is a {@link ProtocolCommand} run through the
 * {@link CommandHistory} of that protocol, taken from {@link ProtocolService#historyOf}
 * (Command pattern, C-13): this controller is the Client, the history is the Invoker and the
 * protocol is the Receiver. Every rule (positions, first and last item, duplicates) lives in the
 * model and the service, which are covered by unit tests.
 * <p>
 * Covers US-06..US-11 (Sprint 1) and, in Sprint 2, C-13 (Undo), C-14 (Redo), C-15 and C-16
 * (arrows), C-20 (layout), C-21 (+ Add from catalog), C-22 (Last change), C-24 (total time),
 * C-27 (Edit: values changed only in this protocol), C-17 (Undo and Redo disabled during a
 * session). In Sprint 3: C-38 (no change during a session, D-43) and C-31 (Therapy Modules:
 * multiple selection, Group, a module shown as one expandable row with Ungroup and Duplicate),
 * B-30 (US-55: drag-and-drop of a row to another position, through {@link MoveItemCommand}).
 * D-24 (US-20, Christian): Start opens the Start dialog for the selected protocol; it is disabled
 * for an empty protocol and during a session.
 */
public class ProtocolsController {

    static final String PROTOCOL_FORM_VIEW = "protocol-form-view.fxml";
    static final String NEW_PROTOCOL_WINDOW_TITLE = "New protocol";
    static final String START_SESSION_VIEW = "start-session-view.fxml";
    static final String START_SESSION_WINDOW_TITLE = "Start protocol";
    static final String PROTOCOL_SERVICE_REQUIRED_MESSAGE = "Protocol service is required.";
    static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    static final String VIEW_LOADER_REQUIRED_MESSAGE = "View loader is required.";
    static final String SESSION_ACTIVITY_REQUIRED_MESSAGE = "Session activity is required.";

    static final String NO_PROTOCOLS_MESSAGE = "No protocols yet. Click '+ New' to create one.";
    // A-24 (US-47): saving the selected protocol to a JSON file (D-18, D-44).
    static final String SAVE_WINDOW_TITLE = "Save protocol to file";
    static final String PROTOCOL_FILES = "Protocol files (*.json)";
    static final String PROTOCOL_FILE_PATTERN = "*.json";
    static final String PROTOCOL_FILE_EXTENSION = ".json";
    static final String UNSAFE_FILE_NAME_CHARACTERS = "[\\\\/:*?\"<>|]";
    static final String SAVE_ERROR_TITLE = "Protocol not saved";
    // A-25 (US-48): loading a protocol from a JSON file (D-18).
    static final String LOAD_WINDOW_TITLE = "Load protocol from file";
    static final String LOAD_ERROR_TITLE = "Protocol not loaded";
    // A-26 (US-49): export of the selected modules to a Clinical Module Library file
    static final String EXPORT_WINDOW_TITLE = "Export modules to a Clinical Module Library";
    static final String LIBRARY_FILES = "Clinical Module Library (*.json)";
    static final String LIBRARY_FILE_NAME = "module-library.json";
    static final String EXPORT_ERROR_TITLE = "Modules not exported";
    // A-27 (US-50): import of a Clinical Module Library into the selected protocol
    static final String IMPORT_WINDOW_TITLE = "Import modules from a Clinical Module Library";
    static final String IMPORT_RESULT_TITLE = "Modules imported";
    static final String IMPORT_ERROR_TITLE = "Modules not imported";
    static final String IMPORTED_FORMAT = "Imported: %s.";
    static final String SKIPPED_FORMAT =
            "Skipped, a module with the same name is already in the protocol: %s.";
    static final String NOTHING_IMPORTED = "No module imported.";
    static final String LINE_BREAK = "\n";
    static final String PROFILE_REGISTRY_REQUIRED_MESSAGE = "Profile registry is required.";
    static final String NO_SELECTION_TITLE = "No protocol selected";
    static final String NO_SELECTION_MESSAGE = "Select a protocol to see its exercises.";
    static final String EMPTY_PROTOCOL_MESSAGE =
            "This protocol has no exercises yet. Click '+ Add from catalog'.";
    static final String TARGET_PROFILE_PREFIX = "Target profile ";
    static final String CARD_DETAIL_FORMAT = "%s · %d exercises";
    static final String UNKNOWN_EXERCISE = "(exercise not in the catalog)";
    static final String NAMES_SEPARATOR = ", ";
    static final String DETAIL_SEPARATOR = " · ";
    static final String REPETITIONS_FORMAT = "%d reps";
    static final String DURATION_FORMAT = "%02d:%02d";
    static final String INTENSITY_FORMAT = "intensity %d";
    static final int SECONDS_PER_MINUTE = 60;
    static final String LAST_CHANGE_FORMAT = "Last change: %s · Undo available";
    static final String EMPTY = "";

    static final String MOVE_UP_TEXT = "▲";
    static final String MOVE_DOWN_TEXT = "▼";
    /** B-30: opacity of the row under the mouse while an item is dragged over it. */
    static final double DROP_TARGET_OPACITY = 0.5;
    static final double NORMAL_OPACITY = 1.0;
    static final String REMOVE_TEXT = "Remove";
    static final String EDIT_TEXT = "Edit";

    /** C-31 (US-51..US-53): Therapy Modules in the list. */
    static final String UNGROUP_TEXT = "Ungroup";
    static final String DUPLICATE_TEXT = "Duplicate";
    static final String EXPAND_TEXT = "▸";
    static final String COLLAPSE_TEXT = "▾";
    static final String MODULE_DETAIL_FORMAT = "Module · %d exercises";
    static final String CHILD_FORMAT = "%d. %s · %s";
    static final String GROUP_WINDOW_TITLE = "Group into a module";
    static final String GROUP_HEADER =
            "Name of the new module, for example 'Warm-up Routine' or 'Knee Mobility Block'.";
    static final String GROUP_FIELD = "Module name:";

    /** C-27 (US-27): dialog that changes the values of one exercise only in this protocol. */
    static final String EDIT_WINDOW_TITLE = "Edit in this protocol";
    static final String EDIT_HEADER_FORMAT =
            "%s: the new values apply only to this protocol, the catalog does not change.";
    static final String REPETITIONS_FIELD = "Repetitions";
    static final String DURATION_FIELD = "Duration (seconds)";
    static final String INTENSITY_FIELD = "Intensity (0-10)";
    static final String USE_CATALOG_TEXT = "Use catalog values";
    static final String NOT_A_NUMBER_MESSAGE = "Enter whole numbers.";
    static final String EDITED_MARK = "changed in this protocol";
    static final int FORM_GAP = 8;

    static final String ADD_WINDOW_TITLE = "Add from catalog";
    static final String ADD_HEADER = "Choose the exercise to add at the end of the protocol.";
    static final String EMPTY_CATALOG_MESSAGE =
            "The catalog is empty. Create an exercise in the Catalog tab first.";
    static final String CHANGE_REJECTED_TITLE = "Change not possible";

    static final String DELETE_WINDOW_TITLE = "Delete protocol";
    static final String DELETE_QUESTION_PREFIX = "Delete the protocol '";
    static final String DELETE_QUESTION_SUFFIX = "'?";
    static final String DELETE_EXPLANATION =
            "The exercises stay in the catalog. This cannot be undone.";

    /** Style classes of the common stylesheet telerehab.css (A-17, D-35). */
    static final String STRONG_STYLE = "strong";
    static final String MUTED_STYLE = "muted";
    static final String POSITION_STYLE = "chip";
    static final String DANGER_BUTTON_STYLE = "button-danger";

    private final ProtocolService protocolService;
    private final ExerciseCatalog catalog;
    private final ViewLoader viewLoader;
    /** C-17, C-38 (D-43): tells when a session starts or ends, so the buttons are redrawn. */
    private final SessionActivity sessionActivity;
    /** Names of the exercises for the command descriptions (C-22), read from the catalog. */
    private final ExerciseNames exerciseNames;

    @FXML private ListView<TherapyProtocol> protocolList;
    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private Button undoButton;
    @FXML private Button redoButton;
    @FXML private Button addButton;
    @FXML private Button startButton;
    @FXML private ListView<ProtocolItem> itemList;
    @FXML private Label lastChangeLabel;
    @FXML private Button deleteButton;
    @FXML private MenuItem saveItem;
    @FXML private MenuItem exportModulesItem;
    @FXML private MenuItem importModulesItem;
    /** A-24: writes the selected protocol to a file; it has no state, so the view creates it. */
    private final ProtocolFileStore fileStore = new ProtocolFileStore();
    private final ModuleLibraryStore libraryStore = new ModuleLibraryStore();
    @FXML private Button groupButton;

    /** C-31: the modules whose exercises are shown under their row (view state only). */
    private final Set<TherapyModule> expandedModules = new HashSet<>();

    /** A-25: turns the profile name written in a protocol file into the profile. */
    private final ClinicalProfileRegistry profileRegistry;

    public ProtocolsController(ProtocolService protocolService, ExerciseCatalog catalog,
                               ViewLoader viewLoader, SessionActivity sessionActivity,
                               ClinicalProfileRegistry profileRegistry) {
        if (protocolService == null) {
            throw new IllegalArgumentException(PROTOCOL_SERVICE_REQUIRED_MESSAGE);
        }
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        if (viewLoader == null) {
            throw new IllegalArgumentException(VIEW_LOADER_REQUIRED_MESSAGE);
        }
        if (sessionActivity == null) {
            throw new IllegalArgumentException(SESSION_ACTIVITY_REQUIRED_MESSAGE);
        }
        if (profileRegistry == null) {
            throw new IllegalArgumentException(PROFILE_REGISTRY_REQUIRED_MESSAGE);
        }
        this.protocolService = protocolService;
        this.sessionActivity = sessionActivity;
        this.catalog = catalog;
        this.viewLoader = viewLoader;
        this.profileRegistry = profileRegistry;
        this.exerciseNames = this::nameOf;
    }

    @FXML
    private void initialize() {
        protocolList.setPlaceholder(placeholder(NO_PROTOCOLS_MESSAGE));
        protocolList.setCellFactory(list -> new ProtocolCardCell());
        protocolList.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldSelection, newSelection) -> showProtocol());

        itemList.setCellFactory(list -> new ItemRowCell());
        // C-31 (US-51): several rows can be selected (Ctrl/Cmd+click) to group them.
        itemList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        itemList.getSelectionModel().getSelectedIndices()
                .addListener((ListChangeListener<Integer>) change -> {
                    updateGroupButton();
                    updateExportItem();
                });

        // Observer: names edited or exercises deleted in the Catalog tab are shown here at once.
        catalog.addListener(this::onCatalogChanged);
        // Observer (C-17, C-38): when a session starts or ends, the editing buttons are updated.
        sessionActivity.addChangeListener(this::showProtocol);
        // Observer (B-23): a protocol generated in the Catalog tab appears here at once.
        protocolService.addListener(this::onProtocolsChanged);

        refreshProtocols();
        showProtocol();
    }

    // ===================== Actions =====================

    @FXML
    private void onNewProtocol() {
        ViewLoader.LoadedView<ProtocolFormController> form = viewLoader.load(PROTOCOL_FORM_VIEW);
        Stage dialog = new Stage();
        dialog.setTitle(NEW_PROTOCOL_WINDOW_TITLE);
        dialog.initOwner(protocolList.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(form.root()));
        dialog.showAndWait();
        refreshProtocols();
        form.controller().getCreatedProtocol()
                .ifPresent(created -> protocolList.getSelectionModel().select(created));
    }

    /**
     * D-24 (US-20): opens the Start dialog with the effective exercises of the selected protocol,
     * in order, so the run executes the values changed in this protocol (D-05). Each item is one
     * block, so the run knows where a module ends (C-37, US-54).
     */
    @FXML
    private void onStartProtocol() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol == null) {
            return; // not reachable: the button is disabled in this case
        }
        List<List<Exercise>> blocks = protocol.getItems().stream()
                .map(item -> item.getEffectiveExercises(catalog::findById))
                .toList();
        ViewLoader.LoadedView<StartSessionController> start = viewLoader.load(START_SESSION_VIEW);
        start.controller().prepareProtocol(protocol, blocks);
        Stage dialog = new Stage();
        dialog.setTitle(START_SESSION_WINDOW_TITLE);
        dialog.initOwner(protocolList.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(start.root()));
        dialog.showAndWait();
    }

    /** C-21 (US-10): the chosen catalog exercise is appended through {@link AddExerciseCommand}. */
    @FXML
    private void onAddFromCatalog() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol == null) {
            return; // not reachable: the button is disabled in this case
        }
        List<Exercise> exercises = catalog.getAll();
        if (exercises.isEmpty()) {
            showMessage(Alert.AlertType.INFORMATION, ADD_WINDOW_TITLE, EMPTY_CATALOG_MESSAGE);
            return;
        }
        ChoiceDialog<Exercise> chooser = new ChoiceDialog<>(exercises.get(0), exercises);
        chooser.initOwner(protocolList.getScene().getWindow());
        chooser.setTitle(ADD_WINDOW_TITLE);
        chooser.setHeaderText(ADD_HEADER);
        chooser.showAndWait()
                // D-02: a protocol must never reference an exercise that is not in the catalog.
                .filter(chosen -> catalog.findById(chosen.getId()).isPresent())
                .ifPresent(chosen -> run(new AddExerciseCommand(protocol, chosen.getId())));
        if (!protocol.getItems().isEmpty()) {
            itemList.scrollTo(protocol.getItems().size() - 1);
        }
    }

    /** C-13 (US-28). */
    @FXML
    private void onUndo() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol != null && historyOf(protocol).canEdit() && historyOf(protocol).canUndo()) {
            historyOf(protocol).undo();
            showProtocol();
        }
    }

    /** C-14 (US-29). */
    @FXML
    private void onRedo() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol != null && historyOf(protocol).canEdit() && historyOf(protocol).canRedo()) {
            historyOf(protocol).redo();
            showProtocol();
        }
    }

    /**
     * C-31 (US-51): the selected exercises become one named module through {@link GroupCommand},
     * so the grouping can be undone. The name is checked by the model.
     */
    @FXML
    private void onGroup() {
        TherapyProtocol protocol = selectedProtocol();
        List<Integer> positions =
                new ArrayList<>(itemList.getSelectionModel().getSelectedIndices());
        if (!GroupCommand.canGroup(protocol, positions)) {
            return; // not reachable: the button is disabled in this case
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(protocolList.getScene().getWindow());
        dialog.setTitle(GROUP_WINDOW_TITLE);
        dialog.setHeaderText(GROUP_HEADER);
        dialog.setContentText(GROUP_FIELD);
        dialog.showAndWait()
                .ifPresent(name -> run(new GroupCommand(protocol, positions, name)));
    }

        /**
     * A-24 (US-47): saves the selected protocol to a JSON file chosen by the user, with its
     * modules and the data of its exercises (D-18). The protocol does not change, so Save is
     * allowed also while a session runs.
     */
    @FXML
    private void onSaveToFile() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol == null) {
            return; // not reachable: the button is disabled in this case
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(SAVE_WINDOW_TITLE);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(PROTOCOL_FILES, PROTOCOL_FILE_PATTERN));
        chooser.setInitialFileName(fileNameFor(protocol));
        File file = chooser.showSaveDialog(protocolList.getScene().getWindow());
        if (file == null) {
            return; // the user cancelled
        }
        try {
            fileStore.save(protocol, catalog::findById, file.toPath());
        } catch (IOException | IllegalArgumentException e) {
            showMessage(Alert.AlertType.ERROR, SAVE_ERROR_TITLE, e.getMessage());
        }
    }

        /**
     * A-26 (US-49): exports the selected modules to a Clinical Module Library file chosen by the
     * user, with the data of the exercises they use, so colleagues can import them (US-50).
     */
    @FXML
    private void onExportModules() {
        List<TherapyModule> modules = selectedModules();
        if (modules.isEmpty()) {
            return; // not reachable: the menu item is disabled in this case
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(EXPORT_WINDOW_TITLE);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(LIBRARY_FILES, PROTOCOL_FILE_PATTERN));
        chooser.setInitialFileName(LIBRARY_FILE_NAME);
        File file = chooser.showSaveDialog(protocolList.getScene().getWindow());
        if (file == null) {
            return; // the user cancelled
        }
        try {
            libraryStore.export(modules, catalog::findById, file.toPath());
        } catch (IOException | IllegalArgumentException e) {
            showMessage(Alert.AlertType.ERROR, EXPORT_ERROR_TITLE, e.getMessage());
        }
    }
        /**
     * A-27 (US-50): adds the modules of a Clinical Module Library file at the end of the selected
     * protocol. A module whose name is already in the protocol is skipped and reported (D-19);
     * the exercises missing in the catalog are added first, then the modules go through
     * {@link AddModulesCommand}, so the import can be undone. An invalid file changes nothing.
     */
    @FXML
    private void onImportModules() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol == null || !historyOf(protocol).canEdit()) {
            return; // not reachable: the menu item is disabled in these cases
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(IMPORT_WINDOW_TITLE);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(LIBRARY_FILES, PROTOCOL_FILE_PATTERN));
        File file = chooser.showOpenDialog(protocolList.getScene().getWindow());
        if (file == null) {
            return; // the user cancelled
        }
        ModuleLibraryStore.ImportResult result;
        try {
            result = libraryStore.read(file.toPath(), catalog::findById, moduleNamesOf(protocol));
        } catch (IOException | IllegalArgumentException e) {
            showMessage(Alert.AlertType.ERROR, IMPORT_ERROR_TITLE, e.getMessage());
            return;
        }
        if (!result.modules().isEmpty()) {
            result.missingExercises().forEach(catalog::add);
            run(new AddModulesCommand(protocol, result.modules()));
        }
        showMessage(Alert.AlertType.INFORMATION, IMPORT_RESULT_TITLE, importSummary(
                result.modules().stream().map(TherapyModule::getName).toList(),
                result.skippedNames()));
    }

    /** @return the names of the modules of the protocol, compared with the file (D-19) */
    private static List<String> moduleNamesOf(TherapyProtocol protocol) {
        List<String> names = new ArrayList<>();
        for (ProtocolItem item : protocol.getItems()) {
            if (item instanceof TherapyModule module) {
                names.add(module.getName());
            }
        }
        return names;
    }

    /**
     * @param imported names of the modules added
     * @param skipped  names of the modules skipped because already in the protocol (D-19)
     * @return the message shown after an import (US-50), for example
     *         "Imported: Cool-down." and, on a new line, the skipped modules
     */
    static String importSummary(List<String> imported, List<String> skipped) {
        String summary = imported.isEmpty() ? NOTHING_IMPORTED
                : String.format(IMPORTED_FORMAT, String.join(NAMES_SEPARATOR, imported));
        if (!skipped.isEmpty()) {
            summary += LINE_BREAK + String.format(SKIPPED_FORMAT,
                    String.join(NAMES_SEPARATOR, skipped));
        }
        return summary;
    }
    
    /** @return the protocol name as a file name, for example "Cardio start.json" */
    private static String fileNameFor(TherapyProtocol protocol) {
        return protocol.getName().replaceAll(UNSAFE_FILE_NAME_CHARACTERS, "_")
                + PROTOCOL_FILE_EXTENSION;
    }

    /**
     * A-25 (US-48): loads a protocol from a JSON file chosen by the user and selects it. The
     * exercises missing in the catalog are added (D-18); a name already in use or an invalid
     * file is refused with a message, and then nothing changes.
     */
    @FXML
    private void onLoadFromFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(LOAD_WINDOW_TITLE);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(PROTOCOL_FILES, PROTOCOL_FILE_PATTERN));
        File file = chooser.showOpenDialog(protocolList.getScene().getWindow());
        if (file == null) {
            return; // the user cancelled
        }
        try {
            TherapyProtocol loaded = fileStore.load(file.toPath(), catalog, protocolService,
                    profileRegistry::findByName);
            refreshProtocols();
            protocolList.getSelectionModel().select(loaded);
        } catch (IOException | IllegalArgumentException e) {
            showMessage(Alert.AlertType.ERROR, LOAD_ERROR_TITLE, e.getMessage());
        }
    }
    
    @FXML
    private void onDeleteProtocol() {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol == null) {
            return; // not reachable: the button is disabled in this case
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(protocolList.getScene().getWindow());
        confirmation.setTitle(DELETE_WINDOW_TITLE);
        confirmation.setHeaderText(
                DELETE_QUESTION_PREFIX + protocol.getName() + DELETE_QUESTION_SUFFIX);
        confirmation.setContentText(DELETE_EXPLANATION);
        confirmation.showAndWait()
                .filter(ButtonType.OK::equals)
                .ifPresent(ok -> {
                    protocolService.delete(protocol.getId());
                    refreshProtocols(); // the selection is cleared, so the detail empties too
                });
    }

    /**
     * Runs a change through the history of the selected protocol and redraws the view. The
     * buttons already prevent invalid changes; if the model still rejects one, its message is
     * shown and nothing changes (the history does not record it).
     */
    private void run(ProtocolCommand command) {
        TherapyProtocol protocol = selectedProtocol();
        try {
            historyOf(protocol).execute(command);
        } catch (IllegalArgumentException | IndexOutOfBoundsException | IllegalStateException e) {
            showMessage(Alert.AlertType.WARNING, CHANGE_REJECTED_TITLE, e.getMessage());
        }
        showProtocol();
    }

    /**
     * C-27 (US-27): asks the new duration or repetitions and intensity of the exercise at
     * {@code index} and applies them through {@link EditItemParametersCommand}, so the change is
     * undoable. Values equal to the catalog are not stored: they keep following the catalog.
     */
    private void editRow(int index) {
        TherapyProtocol protocol = selectedProtocol();
        if (protocol == null || !(protocol.getItem(index) instanceof ExerciseItem)) {
            return; // only a single exercise has its own values
        }
        ExerciseItem item = (ExerciseItem) protocol.getItem(index);
        Optional<Exercise> found = catalog.findById(item.getExerciseId());
        if (found.isEmpty()) {
            return; // D-02: not reachable, a used exercise cannot be deleted
        }
        Exercise inCatalog = found.get();
        Exercise effective = item.resolve(inCatalog);
        boolean byDuration = inCatalog.getDurationSeconds() != null;

        TextField amount = new TextField(String.valueOf(byDuration
                ? effective.getDurationSeconds() : effective.getTargetRepetitions()));
        TextField intensity = new TextField(String.valueOf(effective.getIntensity()));
        GridPane form = new GridPane();
        form.setHgap(FORM_GAP);
        form.setVgap(FORM_GAP);
        form.addRow(0, new Label(byDuration ? DURATION_FIELD : REPETITIONS_FIELD), amount);
        form.addRow(1, new Label(INTENSITY_FIELD), intensity);

        ButtonType useCatalog = new ButtonType(USE_CATALOG_TEXT, ButtonBar.ButtonData.LEFT);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(protocolList.getScene().getWindow());
        dialog.setTitle(EDIT_WINDOW_TITLE);
        dialog.setHeaderText(String.format(EDIT_HEADER_FORMAT, inCatalog.getName()));
        dialog.getDialogPane().getButtonTypes()
                .addAll(useCatalog, ButtonType.CANCEL, ButtonType.OK);
        dialog.getDialogPane().setContent(form);

        Optional<ButtonType> choice = dialog.showAndWait();
        if (choice.isEmpty() || choice.get() == ButtonType.CANCEL) {
            return;
        }
        if (choice.get() == useCatalog) {
            run(new EditItemParametersCommand(protocol, index, ParameterOverrides.none()));
            return;
        }
        ParameterOverrides overrides;
        try {
            int newAmount = Integer.parseInt(amount.getText().trim());
            int newIntensity = Integer.parseInt(intensity.getText().trim());
            Integer catalogAmount = byDuration
                    ? inCatalog.getDurationSeconds() : inCatalog.getTargetRepetitions();
            Integer changedAmount = newAmount == catalogAmount ? null : newAmount;
            Integer changedIntensity =
                    newIntensity == inCatalog.getIntensity() ? null : newIntensity;
            // Same validation as exercise creation (US-27): ParameterOverrides uses its constants.
            overrides = byDuration
                    ? ParameterOverrides.of(changedAmount, null, changedIntensity)
                    : ParameterOverrides.of(null, changedAmount, changedIntensity);
        } catch (NumberFormatException e) {
            showMessage(Alert.AlertType.WARNING, CHANGE_REJECTED_TITLE, NOT_A_NUMBER_MESSAGE);
            return;
        } catch (IllegalArgumentException e) {
            showMessage(Alert.AlertType.WARNING, CHANGE_REJECTED_TITLE, e.getMessage());
            return;
        }
        run(new EditItemParametersCommand(protocol, index, overrides));
    }

    // ===================== Display =====================

    private void refreshProtocols() {
        protocolList.getItems().setAll(protocolService.getAll());
    }

    /**
     * B-23: the list of protocols changed (for example a protocol was generated in the Catalog
     * tab). The list is shown again and the selected protocol stays selected, if it still exists.
     */
    private void onProtocolsChanged() {
        TherapyProtocol selected = selectedProtocol();
        refreshProtocols();
        if (selected != null && protocolList.getItems().contains(selected)) {
            protocolList.getSelectionModel().select(selected);
        }
    }

    private void onCatalogChanged() {
        protocolList.refresh();
        showProtocol();
    }

    /** Redraws the right card from the selected protocol and its history. */
    private void showProtocol() {
        TherapyProtocol protocol = selectedProtocol();
        boolean none = protocol == null;
        deleteButton.setDisable(none);
        saveItem.setDisable(none); // A-24: saving does not change the protocol, so no lock
        addButton.setDisable(none);
        startButton.setDisable(none);
        if (none) {
            titleLabel.setText(NO_SELECTION_TITLE);
            subtitleLabel.setText(EMPTY);
            itemList.setPlaceholder(placeholder(NO_SELECTION_MESSAGE));
            itemList.getItems().clear();
            undoButton.setDisable(true);
            redoButton.setDisable(true);
            groupButton.setDisable(true);
            exportModulesItem.setDisable(true);
            importModulesItem.setDisable(true);
            lastChangeLabel.setText(EMPTY);
            return;
        }
        CommandHistory history = historyOf(protocol);
        titleLabel.setText(protocol.getName());
        // C-24: "Target profile CARDIAC_REHAB · about 18 min", from the effective exercises.
        String duration = DurationText.aboutMinutes(
                protocol.getSimulatedDurationSeconds(catalog::findById));
        subtitleLabel.setText(TARGET_PROFILE_PREFIX + protocol.getTargetProfile().name()
                + (duration.isEmpty() ? EMPTY : DETAIL_SEPARATOR + duration));
        itemList.setPlaceholder(placeholder(EMPTY_PROTOCOL_MESSAGE));
        // The positions change after every command: an old selection would point elsewhere.
        itemList.getSelectionModel().clearSelection();
        itemList.getItems().setAll(protocol.getItems());
        itemList.refresh(); // positions changed: the arrows of every row must be recomputed
        // D-43 (C-38): during a session the history refuses every change, so every editing
        // button is disabled; the rule is asked to the history, not repeated here.
        boolean locked = !history.canEdit();
        addButton.setDisable(locked);
        importModulesItem.setDisable(locked); // A-27: the import changes the protocol (D-43)
        // D-24 (US-20): Start is disabled for an empty protocol and while a session runs.
        startButton.setDisable(locked || protocol.getItems().isEmpty());
        undoButton.setDisable(locked || !history.canUndo());
        redoButton.setDisable(locked || !history.canRedo());
        updateGroupButton();
        updateExportItem();
        lastChangeLabel.setText(history.describeLastChange(exerciseNames)
                .map(description -> String.format(LAST_CHANGE_FORMAT, description))
                .orElse(EMPTY));
        protocolList.refresh(); // the card shows the number of exercises
    }

    private TherapyProtocol selectedProtocol() {
        return protocolList.getSelectionModel().getSelectedItem();
    }

    /**
     * C-31: Group is enabled only for a selection that {@link GroupCommand#canGroup} accepts and
     * when no session is in progress (D-43); the rules are asked, not repeated here.
     */
    private void updateGroupButton() {
        TherapyProtocol protocol = selectedProtocol();
        List<Integer> positions = itemList.getSelectionModel().getSelectedIndices();
        groupButton.setDisable(protocol == null || !historyOf(protocol).canEdit()
                || !GroupCommand.canGroup(protocol, positions));
    }


        /**
     * A-26 (US-49): "Export selected modules" is enabled when at least one selected row is a
     * module. Exporting does not change the protocol, so it is allowed also during a session.
     */
    private void updateExportItem() {
        exportModulesItem.setDisable(selectedModules().isEmpty());
    }

    /** @return the selected rows that are modules, in protocol order (A-26) */
    private List<TherapyModule> selectedModules() {
        List<Integer> positions =
                new ArrayList<>(itemList.getSelectionModel().getSelectedIndices());
        positions.sort(null);
        List<TherapyModule> modules = new ArrayList<>();
        for (int position : positions) {
            if (itemList.getItems().get(position) instanceof TherapyModule module) {
                modules.add(module);
            }
        }
        return modules;
    }

    /** C-31: shows or hides the exercises of a module under its row. */
    private void toggleExpanded(TherapyModule module) {
        if (!expandedModules.remove(module)) {
            expandedModules.add(module);
        }
        itemList.refresh();
    }

    private CommandHistory historyOf(TherapyProtocol protocol) {
        return protocolService.historyOf(protocol.getId());
    }

    private String nameOf(UUID exerciseId) {
        return catalog.findById(exerciseId).map(Exercise::getName).orElse(UNKNOWN_EXERCISE);
    }

    /** C-31: one rule for the list and the "Last change" line ({@link ItemNames}). */
    private String namesOf(ProtocolItem item) {
        return ItemNames.of(item, exerciseNames);
    }

    /**
     * B-17: the clinical tags of the exercises of an item, read from the catalog (the item only
     * references them, D-05), without repeats and in enum order.
     */
    private Set<ClinicalTag> tagsOf(ProtocolItem item) {
        Set<ClinicalTag> tags = EnumSet.noneOf(ClinicalTag.class);
        for (UUID id : item.getExerciseIds()) {
            catalog.findById(id).ifPresent(exercise -> tags.addAll(exercise.getTags()));
        }
        return tags;
    }

    /** "15 reps · intensity 4" or "03:00 · intensity 5", from the catalog exercise. */
    private String detailOf(ProtocolItem item) {
        if (item instanceof TherapyModule) {
            // C-31: "Module · 3 exercises · about 4 min"; the exercises are shown when expanded.
            String module = String.format(MODULE_DETAIL_FORMAT, item.getExerciseIds().size());
            String duration = DurationText.aboutMinutes(
                    item.getSimulatedDurationSeconds(catalog::findById));
            return duration.isEmpty() ? module : module + DETAIL_SEPARATOR + duration;
        }
        // C-27: the effective values (catalog + values changed in this protocol, US-27).
        String doses = item.getEffectiveExercises(catalog::findById).stream()
                .map(ProtocolsController::dose)
                .collect(Collectors.joining(NAMES_SEPARATOR));
        return isEdited(item) ? doses + DETAIL_SEPARATOR + EDITED_MARK : doses;
    }

    private static boolean isEdited(ProtocolItem item) {
        return item instanceof ExerciseItem && !((ExerciseItem) item).getOverrides().isNone();
    }

    static String dose(Exercise exercise) {
        String amount = exercise.getTargetRepetitions() != null
                ? String.format(REPETITIONS_FORMAT, exercise.getTargetRepetitions())
                : String.format(DURATION_FORMAT,
                        exercise.getDurationSeconds() / SECONDS_PER_MINUTE,
                        exercise.getDurationSeconds() % SECONDS_PER_MINUTE);
        return amount + DETAIL_SEPARATOR + String.format(INTENSITY_FORMAT, exercise.getIntensity());
    }

    /** C-31: one line per exercise of an expanded module, "1. Plank · 10 reps · intensity 3". */
    private List<Label> childLabels(TherapyModule module) {
        List<Label> labels = new ArrayList<>();
        List<ExerciseItem> exercises = module.getExercises();
        for (int i = 0; i < exercises.size(); i++) {
            ExerciseItem exercise = exercises.get(i);
            Label label = new Label(String.format(CHILD_FORMAT, i + 1,
                    nameOf(exercise.getExerciseId()), detailOf(exercise)));
            label.getStyleClass().add(MUTED_STYLE);
            labels.add(label);
        }
        return labels;
    }

    /** Shows or hides a node, which then takes no space when hidden. */
    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void showMessage(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.initOwner(protocolList.getScene().getWindow());
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static Label placeholder(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add(MUTED_STYLE);
        return label;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    // ===================== Cells =====================

    /** Left list: one card per protocol, "PROFILE · N exercises" (US-07, C-20). */
    private final class ProtocolCardCell extends ListCell<TherapyProtocol> {
        private final Label name = new Label();
        private final Label detail = new Label();
        private final VBox card = new VBox(2, name, detail);

        ProtocolCardCell() {
            name.getStyleClass().add(STRONG_STYLE);
            detail.getStyleClass().add(MUTED_STYLE);
        }

        @Override
        protected void updateItem(TherapyProtocol protocol, boolean empty) {
            super.updateItem(protocol, empty);
            setText(null);
            if (empty || protocol == null) {
                setGraphic(null);
                return;
            }
            name.setText(protocol.getName());
            detail.setText(String.format(CARD_DETAIL_FORMAT,
                    protocol.getTargetProfile().name(), protocol.getExerciseIds().size()));
            setGraphic(card);
        }
    }

    /**
     * Right list: one row per protocol item with position, name, dose and intensity, and its own
     * up, down and Remove buttons (C-20). The row index is the position given to the commands.
     * A row can also be dragged onto another row to move it there (B-30, US-55).
     */
    private final class ItemRowCell extends ListCell<ProtocolItem> {
        private final Label position = new Label();
        private final Label name = new Label();
        private final Label detail = new Label();
        private final HBox tags = new HBox(TagLabels.CHIP_SPACING);
        private final Button up = new Button(MOVE_UP_TEXT);
        private final Button down = new Button(MOVE_DOWN_TEXT);
        private final Button edit = new Button(EDIT_TEXT);
        private final Button remove = new Button(REMOVE_TEXT);
        private final Button expand = new Button(EXPAND_TEXT);
        private final Button ungroup = new Button(UNGROUP_TEXT);
        private final Button duplicate = new Button(DUPLICATE_TEXT);
        private final VBox children = new VBox(2);
        private final HBox row;

        ItemRowCell() {
            position.getStyleClass().add(POSITION_STYLE);
            name.getStyleClass().add(STRONG_STYLE);
            detail.getStyleClass().add(MUTED_STYLE);
            remove.getStyleClass().add(DANGER_BUTTON_STYLE);
            up.setOnAction(e -> run(new MoveUpCommand(selectedProtocol(), getIndex())));
            down.setOnAction(e -> run(new MoveDownCommand(selectedProtocol(), getIndex())));
            remove.setOnAction(e -> run(new RemoveItemCommand(selectedProtocol(), getIndex())));
            edit.setOnAction(e -> editRow(getIndex()));
            // C-31: buttons shown only on a module row.
            expand.setOnAction(e -> toggleExpanded((TherapyModule) getItem()));
            ungroup.setOnAction(e -> run(new UngroupCommand(selectedProtocol(), getIndex())));
            duplicate.setOnAction(
                    e -> run(new DuplicateModuleCommand(selectedProtocol(), getIndex())));
            row = new HBox(12, position, expand, new VBox(2, name, detail, tags, children),
                    spacer(), edit, ungroup, duplicate, up, down, remove);
            row.setAlignment(Pos.CENTER_LEFT);
            // B-30 (US-55): a row can be dragged onto another row, or below the last one.
            setOnDragDetected(this::onDragDetected);
            setOnDragOver(this::onDragOver);
            setOnDragEntered(e -> {
                if (acceptsDrop(e)) {
                    setOpacity(DROP_TARGET_OPACITY);
                }
            });
            setOnDragExited(e -> setOpacity(NORMAL_OPACITY));
            setOnDragDropped(this::onDragDropped);
        }

        /** B-30: starts dragging this row, unless it is empty or a session is in progress. */
        private void onDragDetected(MouseEvent event) {
            TherapyProtocol protocol = selectedProtocol();
            if (isEmpty() || getItem() == null || protocol == null
                    || !historyOf(protocol).canEdit()) {
                return;
            }
            Dragboard board = startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(String.valueOf(getIndex()));
            board.setContent(content);
            board.setDragView(snapshot(null, null));
            event.consume();
        }

        private void onDragOver(DragEvent event) {
            if (acceptsDrop(event)) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        }

        /**
         * B-30: moves the dragged row here through {@link MoveItemCommand}, so the move is
         * undoable. The command runs after the drop event, because it redraws the whole list.
         */
        private void onDragDropped(DragEvent event) {
            boolean moved = false;
            if (acceptsDrop(event)) {
                TherapyProtocol protocol = selectedProtocol();
                int from = draggedIndex(event);
                int to = dropIndex();
                Platform.runLater(() -> run(new MoveItemCommand(protocol, from, to)));
                moved = true;
            }
            event.setDropCompleted(moved);
            event.consume();
        }

        /** @return true if the drag comes from another row of this list and the move is valid */
        private boolean acceptsDrop(DragEvent event) {
            return event.getGestureSource() instanceof ItemRowCell
                    && event.getGestureSource() != this
                    && event.getDragboard().hasString()
                    && MoveItemCommand.canMove(
                            selectedProtocol(), draggedIndex(event), dropIndex());
        }

        private int draggedIndex(DragEvent event) {
            return Integer.parseInt(event.getDragboard().getString());
        }

        /** @return this row's position, or the last position for the empty space below the rows */
        private int dropIndex() {
            return isEmpty() ? itemList.getItems().size() - 1 : getIndex();
        }

        @Override
        protected void updateItem(ProtocolItem item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            TherapyProtocol protocol = selectedProtocol();
            if (empty || item == null || protocol == null) {
                setGraphic(null);
                return;
            }
            int index = getIndex();
            position.setText(String.valueOf(index + 1));
            name.setText(namesOf(item));
            detail.setText(detailOf(item));
            // B-17 (US-39): the tags of the item's exercises, as coloured chips under the name;
            // the line takes no space when there are none.
            Set<ClinicalTag> itemTags = tagsOf(item);
            tags.getChildren().setAll(TagLabels.labelsOf(itemTags));
            tags.setVisible(!itemTags.isEmpty());
            tags.setManaged(!itemTags.isEmpty());
            // US-30, US-31: the rule is asked to the model, not repeated here; D-43 (C-38): no
            // change while a session is in progress.
            boolean locked = !historyOf(protocol).canEdit();
            up.setDisable(locked || !protocol.canMoveUp(index));
            down.setDisable(locked || !protocol.canMoveDown(index));
            edit.setDisable(locked);
            remove.setDisable(locked);
            // C-31: a module has Ungroup and Duplicate instead of Edit (its values are those of
            // its exercises), and can be expanded to show them.
            boolean module = item instanceof TherapyModule;
            boolean open = module && expandedModules.contains(item);
            show(edit, !module);
            show(expand, module);
            show(ungroup, module);
            show(duplicate, module);
            ungroup.setDisable(locked);
            duplicate.setDisable(locked);
            expand.setText(open ? COLLAPSE_TEXT : EXPAND_TEXT);
            List<Label> lines = open ? childLabels((TherapyModule) item) : List.of();
            children.getChildren().setAll(lines);
            show(children, open);
            setGraphic(row);
        }
    }
}