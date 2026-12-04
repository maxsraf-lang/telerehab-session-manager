package it.unisa.telerehab.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;

/** Tests of {@link ExerciseCatalog#removeTag} (B-16, US-38). */
class ExerciseCatalogRemoveTagTest {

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
                .tags(Set.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.LOW_IMPACT, ClinicalTag.POST_OP))
                .build();
        catalog.add(squat);
        notifications = 0;
        catalog.addListener(() -> notifications++);
    }

    private Exercise stored() {
        return catalog.findById(squat.getId()).orElseThrow();
    }

    @Test
    void removeTagRemovesOnlyThatTag() {
        catalog.removeTag(squat.getId(), ClinicalTag.LOW_IMPACT);
        assertEquals(Set.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.POST_OP), stored().getTags());
    }

    @Test
    void removingTheLastTagLeavesNoTags() {
        Exercise single = squat.toBuilder().id(UUID.randomUUID()).tags(Set.of(ClinicalTag.SEATED_ONLY)).build();
        catalog.add(single);
        catalog.removeTag(single.getId(), ClinicalTag.SEATED_ONLY);
        assertTrue(catalog.findById(single.getId()).orElseThrow().getTags().isEmpty());
    }

    @Test
    void removeTagKeepsIdAndOtherFields() {
        catalog.removeTag(squat.getId(), ClinicalTag.POST_OP);
        Exercise after = stored();
        assertEquals(squat.getId(), after.getId());
        assertEquals("Squat", after.getName());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, after.getDistrict());
        assertEquals(12, after.getTargetRepetitions());
        assertEquals(3, after.getIntensity());
        assertEquals(140, after.getMaxSafeHeartRate());
    }

    @Test
    void removeTagKeepsThePositionInTheCatalog() {
        Exercise plank = squat.toBuilder().id(UUID.randomUUID()).name("Plank").build();
        catalog.add(plank);
        catalog.removeTag(squat.getId(), ClinicalTag.POST_OP);
        assertEquals(List.of(squat, plank), catalog.getAll());
    }

    @Test
    void removeTagNotifiesListeners() {
        catalog.removeTag(squat.getId(), ClinicalTag.POST_OP);
        assertEquals(1, notifications);
    }

    @Test
    void absentTagIsRejectedWithClearMessage() {
        UUID id = squat.getId();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.removeTag(id, ClinicalTag.HIGH_FALL_RISK));
        assertEquals("The exercise does not have the tag High-Fall-Risk.", e.getMessage());
        assertEquals(ExerciseCatalog.TAG_NOT_PRESENT_MESSAGE + "High-Fall-Risk.", e.getMessage());
    }

    @Test
    void rejectedRemovalLeavesCatalogUnchangedAndNotifiesNobody() {
        UUID id = squat.getId();
        assertThrows(IllegalArgumentException.class,
                () -> catalog.removeTag(id, ClinicalTag.HIGH_FALL_RISK));
        assertEquals(Set.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.LOW_IMPACT, ClinicalTag.POST_OP),
                stored().getTags());
        assertEquals(0, notifications);
    }

    @Test
    void nullTagIsRejected() {
        UUID id = squat.getId();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.removeTag(id, null));
        assertEquals(Exercise.TAG_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void unknownIdIsRejected() {
        UUID unknown = UUID.randomUUID();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.removeTag(unknown, ClinicalTag.POST_OP));
        assertEquals(ExerciseCatalog.EXERCISE_NOT_FOUND_MESSAGE + unknown, e.getMessage());
    }

    @Test
    void nullIdIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> catalog.removeTag(null, ClinicalTag.POST_OP));
        assertEquals(ExerciseCatalog.ID_REQUIRED_MESSAGE, e.getMessage());
    }
}