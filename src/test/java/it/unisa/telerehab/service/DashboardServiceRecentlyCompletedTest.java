package it.unisa.telerehab.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.SessionOutcome;
import it.unisa.telerehab.model.SessionRecord;
import it.unisa.telerehab.session.SessionStateType;

/**
 * Tests of {@link DashboardService#recentlyCompleted()} (B-28, US-46, D-09, D-17): only Completed
 * sessions, the most recent first, at most {@value DashboardService#RECENT_N}, with name and date.
 */
class DashboardServiceRecentlyCompletedTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Rome");
    private static final Instant NOW = Instant.parse("2026-12-14T09:30:00Z");

    private String currentName;
    private SessionHistory history;
    private DashboardService dashboard;

    /** Simulates a session called {@code name} that ends with {@code end}. */
    private void finish(String name, SessionStateType end) {
        currentName = name;
        history.onStateChanged(end);
    }

    private static List<String> names(List<SessionRecord> records) {
        return records.stream().map(SessionRecord::name).toList();
    }

    @BeforeEach
    void setUp() {
        history = new SessionHistory(() -> currentName, Clock.fixed(NOW, ZONE));
        ProtocolService protocols = new ProtocolService();
        dashboard = new DashboardService(new ExerciseCatalog(protocols), protocols, history);
    }

    @Test
    void noSessionGivesAnEmptyList() {
        assertTrue(dashboard.recentlyCompleted().isEmpty());
    }

    @Test
    void aCompletedSessionIsListedWithNameAndDate() {
        finish("Cardio morning", SessionStateType.COMPLETED);
        List<SessionRecord> recent = dashboard.recentlyCompleted();
        assertEquals(1, recent.size());
        assertEquals("Cardio morning", recent.get(0).name());
        assertEquals(LocalDateTime.ofInstant(NOW, ZONE), recent.get(0).endedAt());
        assertEquals(SessionOutcome.COMPLETED, recent.get(0).outcome());
    }

    @Test
    void stoppedSessionsAreNotListed() {
        finish("Completed one", SessionStateType.COMPLETED);
        finish("Stopped one", SessionStateType.STOPPED);
        assertEquals(List.of("Completed one"), names(dashboard.recentlyCompleted()));
    }

    @Test
    void onlyStoppedSessionsGiveAnEmptyList() {
        finish("Stopped", SessionStateType.STOPPED);
        assertTrue(dashboard.recentlyCompleted().isEmpty());
    }

    @Test
    void theMostRecentComesFirst() {
        finish("First", SessionStateType.COMPLETED);
        finish("Second", SessionStateType.COMPLETED);
        finish("Third", SessionStateType.COMPLETED);
        assertEquals(List.of("Third", "Second", "First"), names(dashboard.recentlyCompleted()));
    }

    @Test
    void showsAtMostTheLastRecentN() {
        for (int i = 1; i <= DashboardService.RECENT_N + 2; i++) {
            finish("Session " + i, SessionStateType.COMPLETED);
        }
        assertEquals(List.of("Session 7", "Session 6", "Session 5", "Session 4", "Session 3"),
                names(dashboard.recentlyCompleted()));
    }

    @Test
    void stoppedSessionsDoNotTakeAPlaceInTheLastFive() {
        for (int i = 1; i <= DashboardService.RECENT_N; i++) {
            finish("Completed " + i, SessionStateType.COMPLETED);
        }
        finish("Stopped late", SessionStateType.STOPPED);
        assertEquals(List.of("Completed 5", "Completed 4", "Completed 3", "Completed 2",
                "Completed 1"), names(dashboard.recentlyCompleted()));
    }

    @Test
    void theResultCannotBeModified() {
        finish("Cardio", SessionStateType.COMPLETED);
        List<SessionRecord> recent = dashboard.recentlyCompleted();
        assertThrows(UnsupportedOperationException.class, () -> recent.remove(0));
    }
}