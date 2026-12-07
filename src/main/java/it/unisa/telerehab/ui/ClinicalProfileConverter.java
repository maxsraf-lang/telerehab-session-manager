package it.unisa.telerehab.ui;

import edu.unisa.medsim.ClinicalProfile;
import javafx.util.StringConverter;

/**
 * Text of a clinical profile in a ChoiceBox: its name, for example "CARDIAC_REHAB" (D-13).
 * <p>
 * Written once for every ChoiceBox of profiles (DRY): the Start dialog uses it, and the protocol
 * form can use it instead of its own converter. The choice boxes are not editable, so
 * {@link #fromString} is never used and returns null.
 */
final class ClinicalProfileConverter extends StringConverter<ClinicalProfile> {

    static final String NO_PROFILE = "";

    @Override
    public String toString(ClinicalProfile profile) {
        return profile == null ? NO_PROFILE : profile.name();
    }

    @Override
    public ClinicalProfile fromString(String text) {
        return null; // the choice box is not editable
    }
}
