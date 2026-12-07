package it.unisa.telerehab.ui;

import java.util.Locale;

/**
 * Texts of the vital signs shown in the Session Monitor (D-14, US-14).
 * <p>
 * Presentation only, kept apart from the controller and without JavaFX, so the formats can be
 * unit tested (as {@code DurationText} does for the protocol time). Numbers use a dot as decimal
 * separator, like the rest of the interface, whatever the language of the computer.
 */
final class TelemetryText {

    /** Fatigue and pain are scores from 0 to this value. */
    static final int SCORE_MAX = 10;
    static final String HEART_RATE_FORMAT = "%d bpm";
    static final String SPO2_FORMAT = "%.1f %%";
    static final String FATIGUE_FORMAT = "%.1f / %d";
    static final String PAIN_FORMAT = "%d / %d";

    private TelemetryText() {
        // utility class
    }

    /** @return the heart rate rounded to whole beats, for example "95 bpm" */
    static String heartRate(double bpm) {
        return String.format(Locale.ROOT, HEART_RATE_FORMAT, Math.round(bpm));
    }

    /** @return the oxygen saturation with one decimal, for example "97.6 %" */
    static String spo2(double percentage) {
        return String.format(Locale.ROOT, SPO2_FORMAT, percentage);
    }

    /** @return the fatigue with one decimal on its scale, for example "3.2 / 10" */
    static String fatigue(double fatigueIndex) {
        return String.format(Locale.ROOT, FATIGUE_FORMAT, fatigueIndex, SCORE_MAX);
    }

    /** @return the pain score on its scale, for example "2 / 10" */
    static String pain(int painScore) {
        return String.format(Locale.ROOT, PAIN_FORMAT, painScore, SCORE_MAX);
    }
}
