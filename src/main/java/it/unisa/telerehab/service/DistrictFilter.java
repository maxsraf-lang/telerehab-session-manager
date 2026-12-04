package it.unisa.telerehab.service;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/**
 * Shows only the exercises of one anatomical district (US-40). A concrete {@link ExerciseFilter}.
 */
public final class DistrictFilter implements ExerciseFilter {

    public static final String DISTRICT_REQUIRED_MESSAGE = "The district to filter by is required.";

    private final AnatomicalDistrict district;

    /**
     * @param district the district whose exercises are shown, not null
     * @throws IllegalArgumentException if {@code district} is null
     */
    public DistrictFilter(AnatomicalDistrict district) {
        if (district == null) {
            throw new IllegalArgumentException(DISTRICT_REQUIRED_MESSAGE);
        }
        this.district = district;
    }

    /** @return the district whose exercises are shown */
    public AnatomicalDistrict getDistrict() {
        return district;
    }

    /** @return true if the exercise belongs to the district of this filter */
    @Override
    public boolean isShown(Exercise exercise) {
        return exercise.getDistrict() == district;
    }
}