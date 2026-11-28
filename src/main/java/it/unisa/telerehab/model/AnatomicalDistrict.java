package it.unisa.telerehab.model;

public enum AnatomicalDistrict {
    UPPER_LIMB("Upper Limb"),
    LOWER_LIMB("Lower Limb"),
    CORE("Core"),
    CARDIO("Cardio");

    private final String displayName;

    AnatomicalDistrict(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}