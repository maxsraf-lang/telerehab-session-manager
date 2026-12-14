package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * Status of the vital signs (US-61, D-39), tested at limit - 1, 90%, limit and limit + 1.
 * Over the limit means strictly greater, as for the safety pause (D-12); near the limit starts
 * at CLOSE_TO_THRESHOLD (90%).
 */
class VitalStatusTest {

    private static final int MAX_SAFE_HEART_RATE = 120;

    // ---------- Heart rate: limit 120, 90% = 108 ----------

    @Test
    void heartRateJustBelowNinetyPercentIsNormal() {
        assertEquals(VitalStatus.NORMAL, VitalStatus.ofHeartRate(107, MAX_SAFE_HEART_RATE));
    }

    @Test
    void heartRateAtNinetyPercentIsNearTheLimit() {
        assertEquals(VitalStatus.NEAR_LIMIT, VitalStatus.ofHeartRate(108, MAX_SAFE_HEART_RATE));
    }

    @Test
    void heartRateOneBelowTheLimitIsNearTheLimit() {
        assertEquals(VitalStatus.NEAR_LIMIT, VitalStatus.ofHeartRate(119, MAX_SAFE_HEART_RATE));
    }

    @Test
    void heartRateAtTheLimitIsNearAndNotOver() {
        assertEquals(VitalStatus.NEAR_LIMIT, VitalStatus.ofHeartRate(120, MAX_SAFE_HEART_RATE),
                "D-12: the limit itself is not over");
    }

    @Test
    void heartRateOneAboveTheLimitIsOver() {
        assertEquals(VitalStatus.OVER_LIMIT, VitalStatus.ofHeartRate(121, MAX_SAFE_HEART_RATE));
    }

    @Test
    void aFractionAboveTheLimitIsAlreadyOver() {
        assertEquals(VitalStatus.OVER_LIMIT, VitalStatus.ofHeartRate(120.1, MAX_SAFE_HEART_RATE));
    }

    // ---------- Pain: limit 7, 90% = 6.3 ----------

    @Test
    void painOneBelowTheLimitIsNormalBecauseItIsUnderNinetyPercent() {
        assertEquals(VitalStatus.NORMAL, VitalStatus.ofPain(6));
    }

    @Test
    void painAtTheLimitIsNearTheLimit() {
        assertEquals(VitalStatus.NEAR_LIMIT, VitalStatus.ofPain(SafetyMonitor.PAIN_CRITICAL_LIMIT));
    }

    @Test
    void painOneAboveTheLimitIsOver() {
        assertEquals(VitalStatus.OVER_LIMIT, VitalStatus.ofPain(SafetyMonitor.PAIN_CRITICAL_LIMIT + 1));
    }

    // ---------- Fatigue: limit 8, 90% = 7.2 ----------

    @Test
    void fatigueJustBelowNinetyPercentIsNormal() {
        assertEquals(VitalStatus.NORMAL, VitalStatus.ofFatigue(7.1));
    }

    @Test
    void fatigueAtNinetyPercentIsNearTheLimit() {
        assertEquals(VitalStatus.NEAR_LIMIT, VitalStatus.ofFatigue(7.2));
    }

    @Test
    void fatigueOneBelowTheLimitIsNormalBecauseItIsUnderNinetyPercent() {
        assertEquals(VitalStatus.NORMAL, VitalStatus.ofFatigue(VitalStatus.FATIGUE_THRESHOLD - 1));
    }

    @Test
    void fatigueAtTheLimitIsNearTheLimit() {
        assertEquals(VitalStatus.NEAR_LIMIT, VitalStatus.ofFatigue(VitalStatus.FATIGUE_THRESHOLD));
    }

    @Test
    void fatigueOneAboveTheLimitIsOver() {
        assertEquals(VitalStatus.OVER_LIMIT, VitalStatus.ofFatigue(VitalStatus.FATIGUE_THRESHOLD + 1));
    }

    // ---------- Text shown with the colour ----------

    @Test
    void everyStatusHasAText() {
        assertEquals("Normal", VitalStatus.NORMAL.getDisplayName());
        assertEquals("Near limit", VitalStatus.NEAR_LIMIT.getDisplayName());
        assertEquals("Over limit", VitalStatus.OVER_LIMIT.getDisplayName());
    }
}