package it.unisa.telerehab.ui;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import it.unisa.telerehab.session.SafetyCause;

/**
 * Texts of the safety pause alert (A-15, US-24, US-25): one line per cause, with the measured
 * value and the exceeded limit.
 * <p>
 * Presentation only, kept apart from the controller and without JavaFX, so it can be unit
 * tested, as {@code TelemetryText} does for the Session Monitor. Values use the same formats as
 * the monitor, so the clinician reads the same number in both places.
 */
final class SafetyAlertText {

    static final String TITLE = "Safety pause";
    static final String HEADER = "The session has been paused for the safety of the patient.";
    static final String FOOTER = "Check the patient, then press Resume to continue or Stop to end "
            + "the exercise.";
    static final String LINE_FORMAT = "%s %s, limit %s";
    /**
     * The measured heart rate keeps one decimal: rounded to whole beats, a value just over the
     * limit (80.3 > 80) would read as the limit itself ("80 bpm, limit 80 bpm").
     */
    static final String MEASURED_HEART_RATE_FORMAT = "%.1f bpm";
    static final String HEART_RATE_LABEL = "Heart rate";
    static final String PAIN_LABEL = "Pain";

    private SafetyAlertText() {
        // utility class
    }

    /**
     * @param cause one exceeded limit
     * @return for example "Heart rate 126 bpm, limit 120 bpm" or "Pain 8 / 10, limit 7 / 10"
     */
    static String line(SafetyCause cause) {
        return switch (cause.type()) {
            case HEART_RATE -> String.format(LINE_FORMAT, HEART_RATE_LABEL,
                    String.format(Locale.ROOT, MEASURED_HEART_RATE_FORMAT, cause.value()),
                    TelemetryText.heartRate(cause.limit()));
            case PAIN -> String.format(LINE_FORMAT, PAIN_LABEL,
                    TelemetryText.pain((int) cause.value()), TelemetryText.pain((int) cause.limit()));
        };
    }

    /**
     * @param causes every cause of the safety pause, in the order given by the SafetyMonitor
     * @return one line per cause, then the instruction for the clinician
     */
    static String content(List<SafetyCause> causes) {
        String lines = causes.stream()
                .map(SafetyAlertText::line)
                .collect(Collectors.joining(System.lineSeparator()));
        return lines + System.lineSeparator() + System.lineSeparator() + FOOTER;
    }
}