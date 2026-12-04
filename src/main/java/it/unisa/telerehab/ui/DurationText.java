package it.unisa.telerehab.ui;

/**
 * Text of the total time of a protocol in the Protocols tab, "about 18 min" (C-24).
 * <p>
 * Presentation only: the seconds are computed by {@code TherapyProtocol}; here they are rounded
 * to whole minutes for the reader. Kept apart from the controller, without JavaFX, so the
 * rounding can be unit tested.
 */
final class DurationText {

    static final String ABOUT_MINUTES_FORMAT = "about %d min";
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
}