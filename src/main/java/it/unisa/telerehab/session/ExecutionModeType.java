package it.unisa.telerehab.session;

/**
 * The execution modes the clinician can choose in the Start dialog of a protocol (US-32, D-27).
 * <p>
 * Each constant creates its own {@link ExecutionMode} (Strategy), so the dialog shows the list
 * and creates the chosen mode without knowing the mode classes and without a {@code switch}.
 * A new mode is a new constant here plus its class, as {@code ADAPTIVE} (A-18).
 * <p>
 * A mode that repeats the sequence ({@link #usesCycles()}, Circuit, D-28) receives the number of
 * cycles chosen in the dialog; the other modes ignore it.
 */
public enum ExecutionModeType {

    SEQUENTIAL(SequentialMode.DISPLAY_NAME) {
        @Override
        public ExecutionMode create(int cycles) {
            return new SequentialMode();
        }
    },

    CIRCUIT(CircuitMode.DISPLAY_NAME) {
        @Override
        public ExecutionMode create(int cycles) {
            return new CircuitMode(cycles);
        }

        @Override
        public boolean usesCycles() {
            return true;
        }
    },

    ADAPTIVE(AdaptiveMode.DISPLAY_NAME) {
        @Override
        public ExecutionMode create(int cycles) {
            return new AdaptiveMode();
        }
    };

    /** The mode selected when the Start dialog opens (US-32). */
    public static final ExecutionModeType DEFAULT = SEQUENTIAL;

    private final String displayName;

    ExecutionModeType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @param cycles the number of cycles chosen in the dialog; used only if {@link #usesCycles()}
     * @return a new mode of this type, given to the {@link ProtocolRun} at start
     * @throws IllegalArgumentException if this type uses cycles and {@code cycles} is not valid
     */
    public abstract ExecutionMode create(int cycles);

    /** @return true if the dialog must ask for the number of cycles (Circuit, US-35) */
    public boolean usesCycles() {
        return false;
    }

    /** @return the name shown in the Start dialog, for example "Sequential" */
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}