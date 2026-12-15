package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.session.VitalStatus;

/**
 * Texts of the Session Monitor that depend on the limits (A-19, A-21, A-23). The status follows
 * {@link VitalStatus} (D-39), so only one value per status is checked here: the boundaries are
 * tested in {@code VitalStatusTest}.
 */
class VitalSignsTextTest {

    @Test
    void heartRateStatusShowsTheLimitOfTheExercise() {
        assertEquals("Normal (max 120 bpm)", VitalSignsText.heartRateStatus(95, 120));
        assertEquals("Near limit (max 120 bpm)", VitalSignsText.heartRateStatus(112, 120));
        assertEquals("Over limit (max 120 bpm)", VitalSignsText.heartRateStatus(121, 120));
    }

    @Test
    void fatigueAndPainShowTheirThresholds() {
        assertEquals("Near limit (max 8)", VitalSignsText.fatigueStatus(7.5));
        assertEquals("Normal (max 7)", VitalSignsText.painStatus(3));
        assertEquals("Over limit (max 7)", VitalSignsText.painStatus(8));
    }

    @Test
    void everyStatusHasItsStyleClass() {
        assertEquals(VitalSignsText.NORMAL_STYLE, VitalSignsText.styleClass(VitalStatus.NORMAL));
        assertEquals(VitalSignsText.NEAR_LIMIT_STYLE,
                VitalSignsText.styleClass(VitalStatus.NEAR_LIMIT));
        assertEquals(VitalSignsText.OVER_LIMIT_STYLE,
                VitalSignsText.styleClass(VitalStatus.OVER_LIMIT));
    }

    @Test
    void progressIsTheFractionDone() {
        assertEquals(0.0, VitalSignsText.progress(0, 60));
        assertEquals(0.25, VitalSignsText.progress(15, 45));
        assertEquals(1.0, VitalSignsText.progress(60, 0));
    }

    @Test
    void progressIsZeroWhenTheDurationIsZero() {
        assertEquals(0.0, VitalSignsText.progress(0, 0));
    }

    @Test
    void restTextShowsTheCountdown() {
        assertEquals("Rest 00:30", VitalSignsText.restText(30));
        assertEquals("Rest 00:05", VitalSignsText.restText(5));
    }

    @Test
    void aShorterDurationIsShownAsAReduction() {
        Exercise planned = timed(60);
        Exercise reduced = planned.toBuilder().durationSeconds(45).build();

        assertEquals("Reduced from 60 s to 45 s",
                VitalSignsText.reductionText(Optional.of(planned), Optional.of(reduced)));
    }

    @Test
    void fewerRepetitionsAreShownAsAReduction() {
        Exercise planned = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(12)
                .intensity(5)
                .maxSafeHeartRate(120)
                .build();
        Exercise reduced = planned.toBuilder().targetRepetitions(9).build();

        assertEquals("Reduced from 12 to 9 reps",
                VitalSignsText.reductionText(Optional.of(planned), Optional.of(reduced)));
    }

    @Test
    void noReductionWhenTheExerciseIsUnchangedOrMissing() {
        Exercise planned = timed(60);

        assertEquals(VitalSignsText.NO_REDUCTION,
                VitalSignsText.reductionText(Optional.of(planned), Optional.of(planned)));
        assertEquals(VitalSignsText.NO_REDUCTION,
                VitalSignsText.reductionText(Optional.empty(), Optional.of(planned)));
    }

    private static Exercise timed(int seconds) {
        return Exercise.builder()
                .name("Walk")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(seconds)
                .intensity(5)
                .maxSafeHeartRate(120)
                .build();
    }
}