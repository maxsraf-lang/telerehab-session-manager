package it.unisa.telerehab.model;

/**
 * Body area trained by an exercise (US-01).
 * <p>
 * {@link #toString()} returns the display name, so JavaFX controls such as a
 * {@code ChoiceBox} show "Upper Limb" instead of {@code UPPER_LIMB} without a converter.
 * Use {@link #name()} and {@link #valueOf(String)} to store and read the value.
 */
public enum AnatomicalDistrict {
    UPPER_LIMB("Upper Limb"),
    LOWER_LIMB("Lower Limb"),
    CORE("Core"),
    CARDIO("Cardio");

    private final String displayName;

    AnatomicalDistrict(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return the name shown to the user, for example "Upper Limb"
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