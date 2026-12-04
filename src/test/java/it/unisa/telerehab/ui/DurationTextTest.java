package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests for C-24: rounding of the total time to "about N min", at the boundaries. */
class DurationTextTest {

    @Test
    void noTimeGivesNoText() {
        assertEquals("", DurationText.aboutMinutes(0));
    }

    @Test
    void lessThanOneMinuteIsShownAsOneMinute() {
        assertEquals("about 1 min", DurationText.aboutMinutes(3));
        assertEquals("about 1 min", DurationText.aboutMinutes(29));
        assertEquals("about 1 min", DurationText.aboutMinutes(30));
    }

    @Test
    void roundsToTheNearestMinute() {
        assertEquals("about 1 min", DurationText.aboutMinutes(89));
        assertEquals("about 2 min", DurationText.aboutMinutes(90));
        assertEquals("about 18 min", DurationText.aboutMinutes(18 * 60));
        assertEquals("about 18 min", DurationText.aboutMinutes(18 * 60 + 29));
        assertEquals("about 19 min", DurationText.aboutMinutes(18 * 60 + 30));
    }
}