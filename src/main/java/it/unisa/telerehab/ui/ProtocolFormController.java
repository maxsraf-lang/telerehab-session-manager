package it.unisa.telerehab.ui;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ProtocolService;
import javafx.fxml.FXML;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Controller of the create protocol form (C-03, US-06), reused by "Generate protocol" in the
 * Catalog tab (B-23, US-44): after {@link #prepareFromExercises} the same name and profile
 * fields create a protocol that already contains the given exercises.
 * <p>
 * The profiles come from {@link ClinicalProfileRegistry}, so the user can only choose a registered
 * profile. Validation is not repeated here: empty name, missing profile and duplicate name are
 * rejected by {@link TherapyProtocol} and {@link ProtocolService}, and their message is shown.
 */
public class ProtocolFormController {

    static final String PROTOCOL_SERVICE_REQUIRED_MESSAGE = "Protocol service is required.";
    static final String REGISTRY_REQUIRED_MESSAGE = "Clinical profile registry is required.";
    static final String EMPTY = "";
    static final String GENERATE_TITLE = "Generate protocol";
    static final String GENERATE_INFO_FORMAT =
            "The protocol will contain the %d visible exercises, in catalog order.";

    private final ProtocolService protocolService;
    private final ClinicalProfileRegistry profileRegistry;
    private TherapyProtocol createdProtocol;
    /** The exercises to put in the protocol (B-23), or null for an empty protocol (C-03). */
    private List<UUID> exerciseIds;

    @FXML private Label titleLabel;
    @FXML private Label exercisesLabel;
    @FXML private TextField nameField;
    @FXML private ChoiceBox<ClinicalProfile> profileChoice;
    @FXML private Label errorLabel;

    /** The services are passed by the ControllerFactory (D-02). */
    public ProtocolFormController(ProtocolService protocolService,
                                  ClinicalProfileRegistry profileRegistry) {
        if (protocolService == null) {
            throw new IllegalArgumentException(PROTOCOL_SERVICE_REQUIRED_MESSAGE);
        }
        if (profileRegistry == null) {
            throw new IllegalArgumentException(REGISTRY_REQUIRED_MESSAGE);
        }
        this.protocolService = protocolService;
        this.profileRegistry = profileRegistry;
    }

    @FXML
    private void initialize() {
        profileChoice.getItems().setAll(profileRegistry.getAll());
        profileChoice.setConverter(new StringConverter<>() {
            @Override
            public String toString(ClinicalProfile profile) {
                return profile == null ? EMPTY : profile.name();
            }

            @Override
            public ClinicalProfile fromString(String text) {
                return null; // the choice box is not editable
            }
        });
        errorLabel.setText(EMPTY);
    }

    /**
     * B-23 (US-44): turns this form into the "Generate protocol" form. On Save the protocol is
     * created with {@link ProtocolService#createFromExercises}, so name and profile are checked
     * exactly as in the create form, and the exercises are added in the given order.
     *
     * @param exerciseIds ids of the visible catalog exercises, in catalog order; the service
     *                    rejects a null or empty list when Save is clicked
     */
    public void prepareFromExercises(List<UUID> exerciseIds) {
        this.exerciseIds = exerciseIds;
        int count = exerciseIds == null ? 0 : exerciseIds.size();
        titleLabel.setText(GENERATE_TITLE);
        exercisesLabel.setText(String.format(GENERATE_INFO_FORMAT, count));
        exercisesLabel.setVisible(true);
        exercisesLabel.setManaged(true);
    }

    /** @return the protocol created by this form, empty if the form was cancelled */
    public Optional<TherapyProtocol> getCreatedProtocol() {
        return Optional.ofNullable(createdProtocol);
    }

    @FXML
    private void onSave() {
        errorLabel.setText(EMPTY);
        try {
            createdProtocol = (exerciseIds == null)
                    ? protocolService.create(nameField.getText(), profileChoice.getValue())
                    : protocolService.createFromExercises(
                            nameField.getText(), profileChoice.getValue(), exerciseIds);
            closeWindow();
        } catch (IllegalArgumentException e) {
            // Nothing was stored: create() and createFromExercises() validate before saving.
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        closeWindow();
    }

    private void closeWindow() {
        nameField.getScene().getWindow().hide();
    }
}