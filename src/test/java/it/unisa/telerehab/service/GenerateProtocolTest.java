package it.unisa.telerehab.service;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.filter.CompositeFilter;
import it.unisa.telerehab.filter.DistrictFilter;
import it.unisa.telerehab.filter.MaxIntensityFilter;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;

/**
 * Tests of "Generate protocol" (B-23, US-44) as the Catalog tab does it: the visible exercises
 * (catalog filtered by the {@link CompositeFilter}), in catalog order, go to
 * {@link ProtocolService#createFromExercises}.
 */
class GenerateProtocolTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;

    private ProtocolService protocols;
    private ExerciseCatalog catalog;
    private CompositeFilter filters;
    private Exercise squat;
    private Exercise press;
    private Exercise lunge;
    private Exercise bridge;

    private static Exercise exercise(String name, AnatomicalDistrict district, int intensity) {
        return Exercise.builder()
                .name(name)
                .district(district)
                .targetRepetitions(10)
                .intensity(intensity)
                .maxSafeHeartRate(130)
                .build();
    }

    /** The ids the Catalog tab passes: the exercises the filters let through, in catalog order. */
    private List<UUID> visibleIds() {
        return filters.filter(catalog.getAll()).stream().map(Exercise::getId).toList();
    }

    @BeforeEach
    void setUp() {
        protocols = new ProtocolService();
        catalog = new ExerciseCatalog(protocols);
        squat = exercise("Squat", AnatomicalDistrict.LOWER_LIMB, 3);
        press = exercise("Press", AnatomicalDistrict.UPPER_LIMB, 4);
        lunge = exercise("Lunge", AnatomicalDistrict.LOWER_LIMB, 8);
        bridge = exercise("Bridge", AnatomicalDistrict.LOWER_LIMB, 5);
        catalog.add(squat);
        catalog.add(press);
        catalog.add(lunge);
        catalog.add(bridge);
        filters = new CompositeFilter();
    }

    @Test
    void theProtocolContainsTheVisibleExercisesInCatalogOrder() {
        filters.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        filters.add(new MaxIntensityFilter(6));
        TherapyProtocol protocol = protocols.createFromExercises("Lower limb", PROFILE, visibleIds());
        assertEquals(List.of(squat.getId(), bridge.getId()), protocol.getExerciseIds());
    }

    @Test
    void withNoFilterTheWholeCatalogIsUsed() {
        TherapyProtocol protocol = protocols.createFromExercises("All", PROFILE, visibleIds());
        assertEquals(List.of(squat.getId(), press.getId(), lunge.getId(), bridge.getId()),
                protocol.getExerciseIds());
    }

    @Test
    void theGeneratedProtocolIsStoredLikeAnyOther() {
        TherapyProtocol protocol = protocols.createFromExercises("All", PROFILE, visibleIds());
        assertEquals(List.of(protocol), protocols.getAll());
    }

    @Test
    void noVisibleExerciseCreatesNoProtocol() {
        filters.add(new MaxIntensityFilter(0));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> protocols.createFromExercises("Empty", PROFILE, visibleIds()));
        assertEquals(ProtocolService.EXERCISES_REQUIRED_MESSAGE, e.getMessage());
        assertEquals(List.of(), protocols.getAll());
    }

    @Test
    void aUsedNameIsRejectedAsInTheCreateForm() {
        protocols.create("Cardio", PROFILE);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> protocols.createFromExercises("cardio", PROFILE, visibleIds()));
        assertEquals(ProtocolService.DUPLICATE_NAME_MESSAGE + "cardio", e.getMessage());
        assertEquals(1, protocols.getAll().size());
    }

    @Test
    void theGeneratedProtocolCanBeEdited() {
        TherapyProtocol protocol = protocols.createFromExercises("All", PROFILE, visibleIds());
        protocol.removeItem(0);
        protocol.addExercise(squat.getId());
        assertEquals(List.of(press.getId(), lunge.getId(), bridge.getId(), squat.getId()),
                protocol.getExerciseIds());
    }

    @Test
    void theCatalogSeesTheGeneratedProtocolAsAUser() {
        TherapyProtocol protocol = protocols.createFromExercises("All", PROFILE, visibleIds());
        assertEquals(List.of(protocol), protocols.findProtocolsUsing(squat.getId()));
    }
}