package it.unisa.telerehab.ui;

/**
 * The screens of the main window, one tab each (D-01, US-60). The tab text is the text of the
 * tab in {@code main-view.fxml}, so the {@link Navigator} can find the tab of a screen.
 */
public enum Screen {

    /** The home screen shown at start-up (B-24). */
    HOME("Home"),
    CATALOG("Catalog"),
    PROTOCOLS("Protocols");

    private final String tabText;

    Screen(String tabText) {
        this.tabText = tabText;
    }

    /** @return the text of this screen's tab in the main window */
    public String getTabText() {
        return tabText;
    }

    /**
     * @param tabText the text of a tab of the main window
     * @return the screen of that tab, or null if no screen has that text
     */
    public static Screen ofTabText(String tabText) {
        for (Screen screen : values()) {
            if (screen.tabText.equals(tabText)) {
                return screen;
            }
        }
        return null;
    }
}