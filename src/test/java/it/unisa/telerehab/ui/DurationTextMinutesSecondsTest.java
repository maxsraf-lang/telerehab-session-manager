package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests for D-15: elapsed and remaining time as "mm:ss", at the boundaries of the minute. */
class DurationTextMinutesSecondsTest {

    @Test
    void zeroIsAllZeros() {
        assertEquals("00:00", DurationText.minutesSeconds(0));
    }

    @Test
    void lessThanOneMinuteHasOnlySeconds() {
        assertEquals("00:01", DurationText.minutesSeconds(1));
        assertEquals("00:59", DurationText.minutesSeconds(59));
    }

    @Test
    void sixtySecondsIsOneMinute() {
        assertEquals("01:00", DurationText.minutesSeconds(60));
        assertEquals("01:01", DurationText.minutesSeconds(61));
    }

    @Test
    void minutesAndSecondsHaveTwoDigits() {
        assertEquals("10:05", DurationText.minutesSeconds(10 * 60 + 5));
    }

    @Test
    void pastOneHourTheMinutesKeepCounting() {
        assertEquals("75:00", DurationText.minutesSeconds(75 * 60));
    }
}
