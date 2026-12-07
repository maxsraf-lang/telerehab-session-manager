package it.unisa.telerehab.session;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.Exercise;

/** The session has not started yet: only {@code start} is allowed (D-16). */
final class IdleState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.IDLE;
    }

    @Override
    public void start(ExerciseSession session, Exercise exercise, ClinicalProfile profile) {
        session.load(exercise, profile);
        session.changeState(new RunningState());
    }
}
