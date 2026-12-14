package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;

/** Tests for D-25 (US-21): the "Next" line of the Session Monitor, "-" on the last exercise. */
class SessionMonitorNextExerciseTest {

    @Test
    void showsTheNameOfTheNextExercise() {
        Exercise lunge = Exercise.builder()
                .name("Lunge")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(30)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();

        assertEquals("Lunge", SessionMonitorController.nextExerciseText(Optional.of(lunge)));
    }

    @Test
    void showsADashOnTheLastExercise() {
        assertEquals("-", SessionMonitorController.nextExerciseText(Optional.empty()));
    }
}
