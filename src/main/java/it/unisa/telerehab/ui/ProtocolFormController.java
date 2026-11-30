package it.unisa.telerehab.ui;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileRegistry;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.service.ProtocolService;
import java.util.Optional;
import javafx.fxml.FXML;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Controller of the create protocol form (C-03, US-06).
 * <p>
 * The profiles come from {@link ClinicalProfileRegistry}, so the user can only choose a registered
 * profile. Validation is not repeated here: empty name, missing profile and duplicate name are
 * rejected by {@link TherapyProtocol} and {@link ProtocolService}, and their message is shown.
 */
public class ProtocolFormController {

    static final String PROTOCOL_SERVICE_REQUIRED_MESSAGE = "Protocol service is required.";
    static final String REGISTRY_REQUIRED_MESSAGE = "Clinical profile registry is required.";
    static final String EMPTY = "";

    private final ProtocolService protocolService;
    private final ClinicalProfileRegistry profileRegistry;
    private TherapyProtocol createdProtocol;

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

    /** @return the protocol created by this form, empty if the form was cancelled */
    public Optional<TherapyProtocol> getCreatedProtocol() {
        return Optional.ofNullable(createdProtocol);
    }

    @FXML
    private void onSave() {
        errorLabel.setText(EMPTY);
        try {
            createdProtocol = protocolService.create(nameField.getText(), profileChoice.getValue());
            closeWindow();
        } catch (IllegalArgumentException e) {
            // Nothing was stored: create() validates before saving.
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
