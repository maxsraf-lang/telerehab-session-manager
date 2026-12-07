package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests of the texts of the vital signs in the Session Monitor (D-14). */
class TelemetryTextTest {

    @Test
    void heartRateIsRoundedToWholeBeats() {
        assertEquals("95 bpm", TelemetryText.heartRate(95.4));
        assertEquals("96 bpm", TelemetryText.heartRate(95.5));
    }

    @Test
    void spo2HasOneDecimalWithADot() {
        assertEquals("97.6 %", TelemetryText.spo2(97.64));
        assertEquals("100.0 %", TelemetryText.spo2(100.0));
    }

    @Test
    void fatigueHasOneDecimalOnItsScale() {
        assertEquals("0.0 / 10", TelemetryText.fatigue(0.0));
        assertEquals("3.2 / 10", TelemetryText.fatigue(3.24));
        assertEquals("10.0 / 10", TelemetryText.fatigue(10.0));
    }

    @Test
    void painIsShownOnItsScale() {
        assertEquals("0 / 10", TelemetryText.pain(0));
        assertEquals("7 / 10", TelemetryText.pain(7));
        assertEquals("10 / 10", TelemetryText.pain(10));
    }
}
