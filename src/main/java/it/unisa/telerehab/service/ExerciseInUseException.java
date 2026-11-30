package it.unisa.telerehab.service;

import java.util.List;

import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Thrown when an exercise cannot be deleted because some protocols use it (US-05, decision D-02).
 * <p>
 * A dedicated type lets the UI tell this case, which the clinician can solve by editing the
 * listed protocols, apart from programming errors such as an unknown id. The message already
 * lists the protocols, so the UI can show it as it is.
 */
public class ExerciseInUseException extends IllegalStateException {

    public static final String MESSAGE_PREFIX =
            "The exercise cannot be deleted because it is used in these protocols: ";
    static final String NAME_SEPARATOR = ", ";

    private static final long serialVersionUID = 1L;

    private final List<String> protocolNames;

    /**
     * @param protocols the protocols that use the exercise, not empty
     */
    public ExerciseInUseException(List<TherapyProtocol> protocols) {
        super(MESSAGE_PREFIX + String.join(NAME_SEPARATOR, namesOf(protocols)));
        this.protocolNames = namesOf(protocols);
    }

    /**
     * @return the names of the protocols that use the exercise, in creation order; unmodifiable
     */
    public List<String> getProtocolNames() {
        return protocolNames;
    }

    private static List<String> namesOf(List<TherapyProtocol> protocols) {
        return protocols.stream().map(TherapyProtocol::getName).toList();
    }
}
