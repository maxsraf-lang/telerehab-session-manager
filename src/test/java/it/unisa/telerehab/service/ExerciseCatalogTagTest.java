package it.unisa.telerehab.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;

/** Tests of {@link ExerciseCatalog#addTag} (B-14, US-37). */
class ExerciseCatalogTagTest {

    private ExerciseCatalog catalog;
    private Exercise squat;
    private int notifications;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        squat = Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(12)
                .intensity(3)
                .maxSafeHeartRate(140)
                .tags(Set.of(ClinicalTag.LOW_IMPACT))
                .build();
        catalog.add(squat);
        notifications = 0;
        catalog.addListener(() -> notifications++);
    }

    private Exercise stored() {
        return catalog.findById(squat.getId()).orElseThrow();
    }

    @Test
    void addTagAddsTheTagAndKeepsTheOthers() {
        catalog.addTag(squat.getId(), ClinicalTag.CARDIO_SAFE);
        assertEquals(Set.of(ClinicalTag.LOW_IMPACT, ClinicalTag.CARDIO_SAFE), stored().getTags());
    }

    @Test
    void addTagKeepsIdAndOtherFields() {
        catalog.addTag(squat.getId(), ClinicalTag.POST_OP);
        Exercise after = stored();
        assertEquals(squat.getId(), after.getId());
        assertEquals("Squat", after.getName());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, after.getDistrict());
        assertEquals(12, after.getTargetRepetitions());
        assertEquals(3, after.getIntensity());
        assertEquals(140, after.getMaxSafeHeartRate());
    }

    @Test
    void addTagKeepsThePositionInTheCatalog() {
        Exercise plank = squat.toBuilder().id(UUID.randomUUID()).name("Plank").build();
        catalog.add(plank);
        catalog.addTag(squat.getId(), ClinicalTag.POST_OP);
        assertEquals(List.of(squat, plank), catalog.getAll());
    }

    @Test
    void addTagNotifiesListeners() {
        catalog.addTag(squat.getId(), ClinicalTag.POST_OP);
        assertEquals(1, notifications);
    }

    @Test
    void tagAlreadyPresentIsRejectedWithClearMessage() {
        UUID id = squat.getId();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.addTag(id, ClinicalTag.LOW_IMPACT));
        assertEquals("The exercise already has the tag Low-Impact.", e.getMessage());
        assertEquals(ExerciseCatalog.TAG_ALREADY_PRESENT_MESSAGE + "Low-Impact.", e.getMessage());
    }

    @Test
    void rejectedTagLeavesCatalogUnchangedAndNotifiesNobody() {
        UUID id = squat.getId();
        assertThrows(IllegalArgumentException.class, () -> catalog.addTag(id, ClinicalTag.LOW_IMPACT));
        assertEquals(Set.of(ClinicalTag.LOW_IMPACT), stored().getTags());
        assertEquals(0, notifications);
    }

    @Test
    void nullTagIsRejected() {
        UUID id = squat.getId();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.addTag(id, null));
                assertEquals(Exercise.TAG_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void unknownIdIsRejected() {
        UUID unknown = UUID.randomUUID();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.addTag(unknown, ClinicalTag.POST_OP));
        assertEquals(ExerciseCatalog.EXERCISE_NOT_FOUND_MESSAGE + unknown, e.getMessage());
    }

    @Test
    void nullIdIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.addTag(null, ClinicalTag.POST_OP));
        assertEquals(ExerciseCatalog.ID_REQUIRED_MESSAGE, e.getMessage());
    }
}