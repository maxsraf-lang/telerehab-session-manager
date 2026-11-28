package it.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.TherapyProtocol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Application service that owns the therapy protocols (in memory).
 * <p>
 * It enforces the rules that need to know every protocol, such as the uniqueness of the name
 * (decision D-03); the rules of a single protocol stay in {@link TherapyProtocol}.
 * One instance is shared by all the views (composition root in {@code MainApp}).
 */
public class ProtocolService {

    public static final String DUPLICATE_NAME_MESSAGE = "A protocol with this name already exists: ";

    private final List<TherapyProtocol> protocols = new ArrayList<>();

    /**
     * Creates and stores a new empty protocol.
     *
     * @param name          protocol name, not blank and not already used (case-insensitive)
     * @param targetProfile target patient profile, not null
     * @return the created protocol
     * @throws IllegalArgumentException if the name is blank or already used, or the profile is null
     */
    public TherapyProtocol create(String name, ClinicalProfile targetProfile) {
        // Built first: the model validates name and profile and trims the name,
        // so the duplicate check below compares normalised names.
        TherapyProtocol protocol = new TherapyProtocol(name, targetProfile);
        if (existsWithName(protocol.getName())) {
            throw new IllegalArgumentException(DUPLICATE_NAME_MESSAGE + protocol.getName());
        }
        protocols.add(protocol);
        return protocol;
    }

    /**
     * @return a read-only view of all protocols in creation order, empty (never null) when there
     *         are none; changes go through this service, so its rules cannot be bypassed
     */
    public List<TherapyProtocol> getAll() {
        return Collections.unmodifiableList(protocols);
    }

    private boolean existsWithName(String name) {
        // equalsIgnoreCase compares char by char, independent of the default locale.
        return protocols.stream().anyMatch(p -> p.getName().equalsIgnoreCase(name));
    }
}