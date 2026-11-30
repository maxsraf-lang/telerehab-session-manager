package it.unisa.telerehab.ui;

import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.ProtocolItem;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;
import java.util.stream.Collectors;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * Controller of the Protocols tab (MVC: the view is {@code protocols-view.fxml}).
 * <p>
 * It only translates user actions into calls to the service and the model, and shows their
 * results: every rule (validation, duplicates, positions) lives in {@link ProtocolService} and
 * {@link TherapyProtocol}, which are covered by unit tests.
 * Covers C-04 (US-07), C-03 entry point (US-06), C-05 (US-08), C-06 (US-09), C-07 (US-10),
 * C-08 (US-11).
 */
public class ProtocolsController {

    static final String PROTOCOL_FORM_VIEW = "protocol-form-view.fxml";
    static final String NEW_PROTOCOL_WINDOW_TITLE = "New protocol";
    static final String PROTOCOL_SERVICE_REQUIRED_MESSAGE = "Protocol service is required.";
    static final String CATALOG_REQUIRED_MESSAGE = "Exercise catalog is required.";
    static final String VIEW_LOADER_REQUIRED_MESSAGE = "View loader is required.";
    static final String NO_PROTOCOLS_MESSAGE = "No protocols yet. Click 'New protocol' to create one.";
    static final String NO_SELECTION_MESSAGE = "Select a protocol to see its exercises.";
    static final String EMPTY_PROTOCOL_MESSAGE =
            "This protocol has no exercises yet. Add one from the catalog below.";
    static final String DETAIL_TITLE = "Exercises";
    static final String DETAIL_TITLE_PREFIX = "Exercises of ";
    static final String UNKNOWN_EXERCISE = "(exercise not in the catalog)";
    static final String NAMES_SEPARATOR = ", ";
    static final String POSITION_SEPARATOR = ". ";
    static final String EMPTY = "";
    static final String DELETE_WINDOW_TITLE = "Delete protocol";
    static final String DELETE_QUESTION_PREFIX = "Delete the protocol '";
    static final String DELETE_QUESTION_SUFFIX = "'?";
    static final String DELETE_EXPLANATION =
            "The exercises stay in the catalog. This cannot be undone.";

    private final ProtocolService protocolService;
    private final ExerciseCatalog catalog;
    private final ViewLoader viewLoader;

    @FXML private TableView<TherapyProtocol> protocolTable;
    @FXML private TableColumn<TherapyProtocol, String> nameColumn;
    @FXML private TableColumn<TherapyProtocol, String> profileColumn;
    @FXML private Button deleteButton;
    @FXML private Label detailTitle;
    @FXML private ListView<ProtocolItem> itemList;
    @FXML private Button removeButton;
    @FXML private ComboBox<Exercise> catalogChoice;
    @FXML private Button addButton;

    /** The services are passed by the ControllerFactory (D-02), so every view shares the same data. */
    public ProtocolsController(ProtocolService protocolService, ExerciseCatalog catalog,
                               ViewLoader viewLoader) {
        if (protocolService == null) {
            throw new IllegalArgumentException(PROTOCOL_SERVICE_REQUIRED_MESSAGE);
        }
        if (catalog == null) {
            throw new IllegalArgumentException(CATALOG_REQUIRED_MESSAGE);
        }
        if (viewLoader == null) {
            throw new IllegalArgumentException(VIEW_LOADER_REQUIRED_MESSAGE);
        }
        this.protocolService = protocolService;
        this.catalog = catalog;
        this.viewLoader = viewLoader;
    }

    @FXML
    private void initialize() {
        // C-04 (US-07): name and patient profile, informative message when there are no protocols.
        nameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getName()));
        profileColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getTargetProfile().name()));
        protocolTable.setPlaceholder(placeholder(NO_PROTOCOLS_MESSAGE));
        protocolTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldSelection, newSelection) -> showItems(newSelection));

        // C-06 (US-09): one row per protocol item, so the selected row index is the position
        // passed to removeItem (C-08).
        itemList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ProtocolItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null
                        ? null
                        : (getIndex() + 1) + POSITION_SEPARATOR + describe(item));
            }
        });

        // C-07 (US-10): exercises chosen from the catalog by name.
        catalogChoice.setConverter(new StringConverter<>() {
            @Override
            public String toString(Exercise exercise) {
                return exercise == null ? EMPTY : exercise.getName();
            }

            @Override
            public Exercise fromString(String text) {
                return null; // the combo box is not editable
            }
        });
        // Observer: when an exercise is added, edited or deleted in the Catalog tab, this tab
        // updates the names shown and the exercises that can be chosen.
        catalog.addListener(this::onCatalogChanged);

        // Buttons are enabled only when their action is possible.
        BooleanBinding noProtocolSelected =
                protocolTable.getSelectionModel().selectedItemProperty().isNull();
        deleteButton.disableProperty().bind(noProtocolSelected);
        catalogChoice.disableProperty().bind(noProtocolSelected);
        addButton.disableProperty().bind(
                noProtocolSelected.or(catalogChoice.valueProperty().isNull()));
        removeButton.disableProperty().bind(
                itemList.getSelectionModel().selectedItemProperty().isNull());

        refreshCatalogChoice();
        refreshProtocols();
        showItems(null);
    }

    /** C-03 (US-06): opens the create protocol form and selects the new protocol, if any. */
    @FXML
    private void onNewProtocol() {
        ViewLoader.LoadedView<ProtocolFormController> form = viewLoader.load(PROTOCOL_FORM_VIEW);
        Stage dialog = new Stage();
        dialog.setTitle(NEW_PROTOCOL_WINDOW_TITLE);
        dialog.initOwner(protocolTable.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setScene(new Scene(form.root()));
        dialog.showAndWait();
        refreshProtocols();
        form.controller().getCreatedProtocol()
                .ifPresent(created -> protocolTable.getSelectionModel().select(created));
    }

    /**
     * C-05 (US-08): deletes the selected protocol only after confirmation; on Cancel nothing
     * changes. The catalog is not touched.
     */
    @FXML
    private void onDeleteProtocol() {
        TherapyProtocol protocol = protocolTable.getSelectionModel().getSelectedItem();
        if (protocol == null) {
            return; // not reachable: the Delete button is disabled in this case
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(protocolTable.getScene().getWindow());
        confirmation.setTitle(DELETE_WINDOW_TITLE);
        confirmation.setHeaderText(
                DELETE_QUESTION_PREFIX + protocol.getName() + DELETE_QUESTION_SUFFIX);
        confirmation.setContentText(DELETE_EXPLANATION);
        confirmation.showAndWait()
                .filter(ButtonType.OK::equals)
                .ifPresent(ok -> {
                    protocolService.delete(protocol.getId());
                    refreshProtocols(); // the selection is cleared, so the detail panel empties too
                });
    }

    /** C-07 (US-10): appends the chosen catalog exercise; it can be added more than once (D-04). */
    @FXML
    private void onAddExercise() {
        TherapyProtocol protocol = protocolTable.getSelectionModel().getSelectedItem();
        Exercise exercise = catalogChoice.getValue();
        if (protocol == null || exercise == null) {
            return; // not reachable: the Add button is disabled in this case
        }
        if (catalog.findById(exercise.getId()).isEmpty()) {
            // D-02: a protocol must never reference an exercise that is not in the catalog.
            catalogChoice.setValue(null);
            return;
        }
        // Sprint 2 (US-28): this call becomes an undoable command.
        protocol.addExercise(exercise.getId());
        showItems(protocol);
        itemList.scrollTo(protocol.getItems().size() - 1);
    }

    /** C-08 (US-11): removes only the selected occurrence; the catalog is not touched. */
    @FXML
    private void onRemoveSelected() {
        TherapyProtocol protocol = protocolTable.getSelectionModel().getSelectedItem();
        int position = itemList.getSelectionModel().getSelectedIndex();
        if (protocol == null || position < 0) {
            return; // not reachable: the Remove button is disabled in this case
        }
        // Sprint 2 (US-28): this call becomes an undoable command.
        protocol.removeItem(position);
        showItems(protocol);
    }

    private void refreshProtocols() {
        protocolTable.getItems().setAll(protocolService.getAll());
    }

    private void refreshCatalogChoice() {
        catalogChoice.getItems().setAll(catalog.getAll());
    }

    /**
     * Called by the catalog after every change. Reloads the exercises that can be chosen, keeps
     * the current choice only if it still exists (with its new values), and redraws the items so
     * that edited names are shown.
     */
    private void onCatalogChanged() {
        Exercise chosen = catalogChoice.getValue();
        refreshCatalogChoice();
        catalogChoice.setValue(null); // forces the combo box to redraw an edited name
        if (chosen != null) {
            catalog.findById(chosen.getId()).ifPresent(catalogChoice::setValue);
        }
        itemList.refresh();
    }

    /** C-06 (US-09): shows the items of the protocol in prescribed order, or an informative message. */
    private void showItems(TherapyProtocol protocol) {
        itemList.getSelectionModel().clearSelection();
        if (protocol == null) {
            detailTitle.setText(DETAIL_TITLE);
            itemList.setPlaceholder(placeholder(NO_SELECTION_MESSAGE));
            itemList.getItems().clear();
            return;
        }
        detailTitle.setText(DETAIL_TITLE_PREFIX + protocol.getName());
        itemList.setPlaceholder(placeholder(EMPTY_PROTOCOL_MESSAGE));
        itemList.getItems().setAll(protocol.getItems());
    }

    /**
     * Text of an item: the names of its exercises, read from the catalog because the protocol
     * only references them (D-05). Works for any {@link ProtocolItem}, so also for future modules.
     */
    private String describe(ProtocolItem item) {
        return item.getExerciseIds().stream()
                .map(id -> catalog.findById(id).map(Exercise::getName).orElse(UNKNOWN_EXERCISE))
                .collect(Collectors.joining(NAMES_SEPARATOR));
    }

    private static Label placeholder(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        return label;
    }
}