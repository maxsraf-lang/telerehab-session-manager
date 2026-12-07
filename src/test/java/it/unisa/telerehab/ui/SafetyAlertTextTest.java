package it.unisa.telerehab.ui;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.session.SafetyCause;
import it.unisa.telerehab.session.SafetyMonitor;

/**
 * Texts of the safety pause alert (A-15, US-24, US-25): every cause with its value and limit.
 * The measured heart rate keeps one decimal, so a value just over the limit never reads as the
 * limit itself.
 */
class SafetyAlertTextTest {

    private static final String NL = System.lineSeparator();

    @Test
    void heartRateLineShowsTheMeasuredValueWithOneDecimalAndTheLimit() {
        SafetyCause cause = new SafetyCause(SafetyCause.Type.HEART_RATE, 126.4, 120);

        assertEquals("Heart rate 126.4 bpm, limit 120 bpm", SafetyAlertText.line(cause));
    }

    @Test
    void aValueJustOverTheLimitDoesNotReadAsTheLimit() {
        SafetyCause cause = new SafetyCause(SafetyCause.Type.HEART_RATE, 80.3, 80);

        assertEquals("Heart rate 80.3 bpm, limit 80 bpm", SafetyAlertText.line(cause));
    }

    @Test
    void painLineShowsValueAndLimitOnTheScale() {
        SafetyCause cause = new SafetyCause(SafetyCause.Type.PAIN, 8,
                SafetyMonitor.PAIN_CRITICAL_LIMIT);

        assertEquals("Pain 8 / 10, limit 7 / 10", SafetyAlertText.line(cause));
    }

    @Test
    void contentListsEveryCauseInOrderThenTheInstruction() {
        List<SafetyCause> causes = List.of(
                new SafetyCause(SafetyCause.Type.HEART_RATE, 126, 120),
                new SafetyCause(SafetyCause.Type.PAIN, 8, SafetyMonitor.PAIN_CRITICAL_LIMIT));

        assertEquals("Heart rate 126.0 bpm, limit 120 bpm" + NL
                + "Pain 8 / 10, limit 7 / 10" + NL
                + NL
                + SafetyAlertText.FOOTER, SafetyAlertText.content(causes));
    }

    @Test
    void contentWithOneCauseHasOneLine() {
        String content = SafetyAlertText.content(List.of(
                new SafetyCause(SafetyCause.Type.HEART_RATE, 121, 120)));

        assertTrue(content.startsWith("Heart rate 121.0 bpm, limit 120 bpm" + NL + NL));
    }
}