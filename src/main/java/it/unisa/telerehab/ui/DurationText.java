package it.unisa.telerehab.ui;

import java.util.Locale;

/**
 * Texts of a duration: the total time of a protocol in the Protocols tab, "about 18 min" (C-24),
 * and the elapsed and remaining time in the Session Monitor, "01:05" (D-15).
 * <p>
 * Presentation only: the seconds are computed by {@code TherapyProtocol} and
 * {@code ExerciseSession}; here they only become text. Kept apart from the controllers, without
 * JavaFX, so the formatting can be unit tested.
 */
final class DurationText {

    static final String ABOUT_MINUTES_FORMAT = "about %d min";
    static final String MINUTES_SECONDS_FORMAT = "%02d:%02d";
    static final int SECONDS_PER_MINUTE = 60;
    /** A protocol that lasts less than one minute is shown as "about 1 min", never "about 0". */
    static final int MIN_SHOWN_MINUTES = 1;

    private DurationText() {
        // utility class
    }

    /**
     * @param totalSeconds total time of the protocol in seconds
     * @return "about N min" with N rounded to the nearest minute (at least 1), or an empty string
     *         when the protocol has no time (empty protocol)
     */
    static String aboutMinutes(int totalSeconds) {
        if (totalSeconds <= 0) {
            return "";
        }
        long rounded = Math.round((double) totalSeconds / SECONDS_PER_MINUTE);
        long minutes = Math.max(MIN_SHOWN_MINUTES, rounded);
        return String.format(ABOUT_MINUTES_FORMAT, minutes);
    }

    /**
     * @param seconds a time in seconds, not negative
     * @return the time as "mm:ss", for example "01:05"; past one hour the minutes keep counting
     *         ("75:00")
     */
    static String minutesSeconds(int seconds) {
        return String.format(Locale.ROOT, MINUTES_SECONDS_FORMAT,
                seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
    }
}
