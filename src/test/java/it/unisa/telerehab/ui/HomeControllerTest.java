package it.unisa.telerehab.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.service.DashboardService;
import it.unisa.telerehab.service.ExerciseCatalog;
import it.unisa.telerehab.service.ProtocolService;
import it.unisa.telerehab.service.SessionHistory;

/**
 * Tests of the home screen (B-24, B-27, US-60, US-45): each entry shows the right screen, the
 * main window opens on the Home tab with home-view.fxml in place of hello-view.fxml, and the
 * view has the "Most prescribed exercises" panel.
 */
class HomeControllerTest {

    private final List<Screen> shown = new ArrayList<>();
    private Navigator navigator;
    private DashboardService dashboard;
    private HomeController home;

    private static String read(String fileName) throws IOException {
        try (InputStream in = HomeControllerTest.class
                .getResourceAsStream(ViewLoader.VIEWS_FOLDER + fileName)) {
            assertTrue(in != null, fileName + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @BeforeEach
    void setUp() {
        navigator = new Navigator();
        navigator.attach(shown::add);
        ProtocolService protocols = new ProtocolService();
        dashboard = new DashboardService(new ExerciseCatalog(protocols), protocols,
                new SessionHistory(() -> "Session", Clock.systemDefaultZone()));
        home = new HomeController(navigator, dashboard);
    }

    @Test
    void catalogEntryShowsTheCatalog() {
        home.onCatalog();
        assertEquals(List.of(Screen.CATALOG), shown);
    }

    @Test
    void protocolsEntryShowsTheProtocols() {
        home.onProtocols();
        assertEquals(List.of(Screen.PROTOCOLS), shown);
    }

    @Test
    void startASessionEntryShowsTheCatalogWhereTheExerciseIsChosen() {
        home.onStartSession();
        assertEquals(List.of(Screen.CATALOG), shown);
    }

    @Test
    void nullNavigatorIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new HomeController(null, dashboard));
        assertEquals(HomeController.NAVIGATOR_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullDashboardIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new HomeController(navigator, null));
        assertEquals(HomeController.DASHBOARD_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void prescriptionsTextUsesSingularAndPlural() {
        assertEquals("1 prescription", HomeController.prescriptionsText(1));
        assertEquals("3 prescriptions", HomeController.prescriptionsText(3));
    }

    @Test
    void homeViewHasTheMostPrescribedPanel() throws IOException {
        String homeView = read("home-view.fxml");
        assertTrue(homeView.contains("Most prescribed exercises"));
        assertTrue(homeView.contains("fx:id=\"mostPrescribedBox\""));
    }

    @Test
    void homeIsTheFirstTabOfTheMainWindow() throws IOException {
        String mainView = read("main-view.fxml");
        int home = mainView.indexOf("<Tab text=\"" + Screen.HOME.getTabText() + "\">");
        int catalog = mainView.indexOf("<Tab text=\"" + Screen.CATALOG.getTabText() + "\">");
        int protocols = mainView.indexOf("<Tab text=\"" + Screen.PROTOCOLS.getTabText() + "\">");
        assertTrue(home >= 0 && home < catalog && catalog < protocols);
        assertTrue(mainView.contains("<fx:include source=\"home-view.fxml\"/>"));
    }

    @Test
    void homeViewHasTheThreeEntries() throws IOException {
        String homeView = read("home-view.fxml");
        assertTrue(homeView.contains("fx:controller=\"it.unisa.telerehab.ui.HomeController\""));
        assertTrue(homeView.contains("#onCatalog"));
        assertTrue(homeView.contains("#onProtocols"));
        assertTrue(homeView.contains("#onStartSession"));
    }

    @Test
    void helloViewIsGone() {
        assertEquals(null, HomeControllerTest.class
                .getResource(ViewLoader.VIEWS_FOLDER + "hello-view.fxml"));
    }
}