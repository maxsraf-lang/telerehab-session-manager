package it.unisa.telerehab.session;

import it.unisa.telerehab.model.Exercise;

/**
 * Default execution mode (US-32): the exercises run once, in the prescribed order, with no rest
 * between them and without changes (US-20, D-10).
 */
public final class SequentialMode implements ExecutionMode {

    static final String DISPLAY_NAME = "Sequential";
    static final int ONE_CYCLE = 1;
    static final int NO_REST_SECONDS = 0;

    @Override
    public String getDisplayName() {
        return DISPLAY_NAME;
    }

    @Override
    public int getCycles() {
        return ONE_CYCLE;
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
