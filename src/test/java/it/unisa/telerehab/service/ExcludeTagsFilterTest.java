package it.unisa.telerehab.service;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;

/** Tests of {@link ExcludeTagsFilter} (B-20, US-41). */
class ExcludeTagsFilterTest {

    private static Exercise exercise(String name, AnatomicalDistrict district,
                                     ClinicalTag... tags) {
        Set<ClinicalTag> tagSet = EnumSet.noneOf(ClinicalTag.class);
        tagSet.addAll(Arrays.asList(tags));
        return Exercise.builder()
                .name(name)
                .district(district)
                .targetRepetitions(10)
                .intensity(5)
                .maxSafeHeartRate(130)
                .tags(tagSet)
                .build();
    }

    private static final Exercise SQUAT = exercise("Squat", AnatomicalDistrict.LOWER_LIMB,
            ClinicalTag.LOW_IMPACT, ClinicalTag.HIGH_FALL_RISK);
    private static final Exercise PRESS = exercise("Press", AnatomicalDistrict.UPPER_LIMB,
            ClinicalTag.SEATED_ONLY);
    private static final Exercise PLANK = exercise("Plank", AnatomicalDistrict.CORE);

    @Test
    void exerciseWithAnExcludedTagIsHidden() {
        ExcludeTagsFilter filter = new ExcludeTagsFilter(Set.of(ClinicalTag.HIGH_FALL_RISK));
        assertFalse(filter.isShown(SQUAT));
    }

    @Test
    void exerciseWithOnlyOtherTagsIsShown() {
        ExcludeTagsFilter filter = new ExcludeTagsFilter(Set.of(ClinicalTag.HIGH_FALL_RISK));
        assertTrue(filter.isShown(PRESS));
    }

    @Test
    void exerciseWithoutTagsIsShown() {
        ExcludeTagsFilter filter = new ExcludeTagsFilter(Set.of(ClinicalTag.POST_OP));
        assertTrue(filter.isShown(PLANK));
    }

    @Test
    void atLeastOneOfTheExcludedTagsIsEnoughToHide() {
        ExcludeTagsFilter filter = new ExcludeTagsFilter(
                Set.of(ClinicalTag.POST_OP, ClinicalTag.SEATED_ONLY));
        assertFalse(filter.isShown(PRESS));
        assertTrue(filter.isShown(SQUAT));
    }

    @Test
    void noExcludedTagShowsEveryExercise() {
        ExcludeTagsFilter filter = new ExcludeTagsFilter(Set.of());
        assertEquals(List.of(SQUAT, PRESS, PLANK), filter.filter(List.of(SQUAT, PRESS, PLANK)));
    }

    @Test
    void filterKeepsTheCatalogOrder() {
        ExcludeTagsFilter filter = new ExcludeTagsFilter(Set.of(ClinicalTag.LOW_IMPACT));
        assertEquals(List.of(PRESS, PLANK), filter.filter(List.of(SQUAT, PRESS, PLANK)));
    }

    @Test
    void combinedInAndWithTheDistrictFilter() {
        CompositeFilter composite = new CompositeFilter();
        composite.add(new DistrictFilter(AnatomicalDistrict.LOWER_LIMB));
        composite.add(new ExcludeTagsFilter(Set.of(ClinicalTag.HIGH_FALL_RISK)));
        Exercise lunge = exercise("Lunge", AnatomicalDistrict.LOWER_LIMB, ClinicalTag.CARDIO_SAFE);
        assertEquals(List.of(lunge), composite.filter(List.of(SQUAT, PRESS, PLANK, lunge)));
    }

    @Test
    void changingTheGivenSetDoesNotChangeTheFilter() {
        Set<ClinicalTag> given = EnumSet.of(ClinicalTag.POST_OP);
        ExcludeTagsFilter filter = new ExcludeTagsFilter(given);
        given.add(ClinicalTag.HIGH_FALL_RISK);
        assertEquals(Set.of(ClinicalTag.POST_OP), filter.getExcludedTags());
        assertTrue(filter.isShown(SQUAT));
    }

    @Test
    void excludedTagsAreUnmodifiable() {
        Set<ClinicalTag> excluded =
                new ExcludeTagsFilter(Set.of(ClinicalTag.POST_OP)).getExcludedTags();
        assertThrows(UnsupportedOperationException.class,
                () -> excluded.add(ClinicalTag.LOW_IMPACT));
    }

    @Test
    void nullSetIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new ExcludeTagsFilter(null));
        assertEquals(ExcludeTagsFilter.TAGS_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void nullTagInTheSetIsRejected() {
        Set<ClinicalTag> withNull = new HashSet<>(Arrays.asList(ClinicalTag.POST_OP, null));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new ExcludeTagsFilter(withNull));
        assertEquals(ExcludeTagsFilter.TAG_REQUIRED_MESSAGE, e.getMessage());
    }
}