package it.unisa.telerehab.session;

import it.unisa.telerehab.model.Exercise;

/**
 * Execution mode of a protocol (US-32, D-40): Strategy used by {@link ProtocolRun}.
 * <p>
 * The run executes the exercises one after another and asks its mode only what changes between
 * the modes: how many times the sequence is repeated (Circuit, US-35), the rest after an exercise
 * and the next exercise as it will be executed (Adaptive, US-33, US-34). A new mode is a new
 * class; {@link ProtocolRun} does not change (Open/Closed).
 * <p>
 * Implementations: {@code SequentialMode} (D-27), {@code CircuitMode} (D-28),
 * {@code AdaptiveMode} (A-18, A-20).
 */
public interface ExecutionMode {

    /** @return the name shown in the Start dialog, for example "Sequential" */
    String getDisplayName();

    /** @return how many times the whole sequence is executed: 1, or N in Circuit mode */
    int getCycles();

    /**
     * @param previous the exercise just finished, with its peak values
     * @return the rest in seconds before the next exercise; 0 for no rest (D-10)
     */
    int getRestSecondsAfter(ExerciseResult previous);

    /**
     * @param next     the next exercise as written in the protocol
     * @param previous the exercise just finished, with its peak values
     * @return the next exercise as it will be executed: {@code next} itself, or a reduced copy
     *         in Adaptive mode (US-34)
     */
    Exercise prepareNext(Exercise next, ExerciseResult previous);
}
