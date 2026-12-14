package it.unisa.telerehab.session;

import it.unisa.telerehab.model.Exercise;

/**
 * Circuit mode (US-35, D-15, D-28): the whole sequence is repeated for N cycles, chosen before
 * start, with no rest between exercises and between cycles.
 */
public final class CircuitMode implements ExecutionMode {

    static final String DISPLAY_NAME = "Circuit";
    public static final int MIN_CYCLES = 1;
    public static final int MAX_CYCLES = 10;
    static final int NO_REST_SECONDS = 0;
    static final String INVALID_CYCLES_MESSAGE =
            "The number of cycles must be between " + MIN_CYCLES + " and " + MAX_CYCLES + ": ";

    private final int cycles;

    /**
     * @param cycles how many times the sequence is executed, from {@link #MIN_CYCLES} to
     *               {@link #MAX_CYCLES}
     * @throws IllegalArgumentException if {@code cycles} is out of that range (0 and 11 included)
     */
    public CircuitMode(int cycles) {
        if (cycles < MIN_CYCLES || cycles > MAX_CYCLES) {
            throw new IllegalArgumentException(INVALID_CYCLES_MESSAGE + cycles);
        }
        this.cycles = cycles;
    }

    @Override
    public String getDisplayName() {
        return DISPLAY_NAME;
    }

    @Override
    public int getCycles() {
        return cycles;
    }

    @Override
    public int getRestSecondsAfter(ExerciseResult previous) {
        return NO_REST_SECONDS;
    }

    @Override
    public Exercise prepareNext(Exercise next, ExerciseResult previous) {
        return next;
    }
}
