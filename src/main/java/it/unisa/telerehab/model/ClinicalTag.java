package it.unisa.telerehab.model;

/**
 * Clinical tag of an exercise (US-37): shows a constraint of the exercise at a glance.
 * An exercise can have several tags, each at most once.
 * <p>
 * {@link #toString()} returns the display name, so JavaFX controls such as a
 * {@code ChoiceBox} show "Cardio-Safe" instead of {@code CARDIO_SAFE} without a converter.
 * Use {@link #name()} and {@link #valueOf(String)} to store and read the value.
 */
public enum ClinicalTag {
    CARDIO_SAFE("Cardio-Safe"),
    SEATED_ONLY("Seated-Only"),
    POST_OP("Post-Op"),
    LOW_IMPACT("Low-Impact"),
    HIGH_FALL_RISK("High-Fall-Risk");

    private final String displayName;

    ClinicalTag(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return the name shown to the user, for example "Cardio-Safe"
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return the display name, see {@link #getDisplayName()}
     */
    @Override
    public String toString() {
        return displayName;
    }
}