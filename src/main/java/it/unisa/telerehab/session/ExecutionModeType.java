package it.unisa.telerehab.session;

/**
 * The execution modes the clinician can choose in the Start dialog of a protocol (US-32, D-27).
 * <p>
 * Each constant creates its own {@link ExecutionMode} (Strategy), so the dialog shows the list
 * and creates the chosen mode without knowing the mode classes and without a {@code switch}.
 * A new mode is a new constant here plus its class: {@code CIRCUIT} comes with D-28,
 * {@code ADAPTIVE} with A-18.
 */
public enum ExecutionModeType {

    SEQUENTIAL(SequentialMode.DISPLAY_NAME) {
        @Override
        public ExecutionMode create() {
            return new SequentialMode();
        }
    };

    /** The mode selected when the Start dialog opens (US-32). */
    public static final ExecutionModeType DEFAULT = SEQUENTIAL;

    private final String displayName;

    ExecutionModeType(String displayName) {
        this.displayName = displayName;
    }

    /** @return a new mode of this type, given to the {@link ProtocolRun} at start */
    public abstract ExecutionMode create();

    /** @return the name shown in the Start dialog, for example "Sequential" */
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
