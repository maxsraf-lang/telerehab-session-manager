package it.unisa.telerehab.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/** Tests of the clinical tags of an exercise (B-14, US-37). */
class ExerciseTagsTest {

    private Exercise.Builder validBuilder() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .targetRepetitions(12)
                .intensity(3)
                .maxSafeHeartRate(140);
    }

    private void assertRejected(Exercise.Builder builder, String expectedMessage) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, builder::build);
        assertEquals(expectedMessage, e.getMessage());
    }

    @Test
    void newExerciseHasNoTags() {
        assertTrue(validBuilder().build().getTags().isEmpty());
    }

    @Test
    void builderSetsTags() {
        Exercise e = validBuilder()
                .tags(Set.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.LOW_IMPACT))
                .build();
        assertEquals(Set.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.LOW_IMPACT), e.getTags());
    }

    @Test
    void emptySetsAreAccepted() {
        Exercise.Builder withSetOf = validBuilder().tags(Set.of());
        Exercise.Builder withEnumSet = validBuilder().tags(EnumSet.noneOf(ClinicalTag.class));
        assertDoesNotThrow(withSetOf::build);
        assertDoesNotThrow(withEnumSet::build);
    }

    @Test
    void tagsAreInEnumOrder() {
        Exercise e = validBuilder()
                .tags(Set.of(ClinicalTag.HIGH_FALL_RISK, ClinicalTag.CARDIO_SAFE, ClinicalTag.POST_OP))
                .build();
        assertEquals(
                List.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.POST_OP, ClinicalTag.HIGH_FALL_RISK),
                new ArrayList<>(e.getTags()));
    }

    @Test
    void getTagsIsUnmodifiable() {
        Set<ClinicalTag> tags = validBuilder().build().getTags();
        assertThrows(UnsupportedOperationException.class, () -> tags.add(ClinicalTag.POST_OP));
    }

    @Test
    void changingTheGivenSetDoesNotChangeTheExercise() {
        Set<ClinicalTag> given = EnumSet.of(ClinicalTag.SEATED_ONLY);
        Exercise e = validBuilder().tags(given).build();
        given.add(ClinicalTag.POST_OP);
        assertEquals(Set.of(ClinicalTag.SEATED_ONLY), e.getTags());
    }

    @Test
    void toBuilderKeepsTags() {
        Exercise original = validBuilder().tags(Set.of(ClinicalTag.POST_OP)).build();
        Exercise copy = original.toBuilder().name("Deep Squat").build();
        assertEquals(Set.of(ClinicalTag.POST_OP), copy.getTags());
        assertEquals(original.getId(), copy.getId());
    }

    @Test
    void nullTagsAreRejected() {
        assertRejected(validBuilder().tags(null), Exercise.TAGS_REQUIRED_MESSAGE);
    }

    @Test
    void nullTagInTheSetIsRejected() {
        Set<ClinicalTag> withNull = new HashSet<>(Arrays.asList(ClinicalTag.CARDIO_SAFE, null));
        assertRejected(validBuilder().tags(withNull), Exercise.TAG_REQUIRED_MESSAGE);
    }
}