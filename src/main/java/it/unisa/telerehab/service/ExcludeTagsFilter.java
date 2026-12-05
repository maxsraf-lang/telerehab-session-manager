package it.unisa.telerehab.service;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import it.unisa.telerehab.model.ClinicalTag;
import it.unisa.telerehab.model.Exercise;

/**
 * Hides the exercises that have at least one of the excluded clinical tags, the
 * contraindications chosen by the clinician (US-41, D-16). A concrete {@link ExerciseFilter}.
 */
public final class ExcludeTagsFilter implements ExerciseFilter {

    public static final String TAGS_REQUIRED_MESSAGE =
            "The tags to exclude are required: use an empty set to exclude none.";
    public static final String TAG_REQUIRED_MESSAGE = "A tag to exclude must not be null.";

    private final Set<ClinicalTag> excludedTags;

    /**
     * @param excludedTags the tags to exclude, not null and without null elements; the filter
     *                     keeps its own copy, so changing this set later does not change it
     * @throws IllegalArgumentException if {@code excludedTags} is null or contains null
     */
    public ExcludeTagsFilter(Set<ClinicalTag> excludedTags) {
        if (excludedTags == null) {
            throw new IllegalArgumentException(TAGS_REQUIRED_MESSAGE);
        }
        Set<ClinicalTag> copy = EnumSet.noneOf(ClinicalTag.class);
        for (ClinicalTag tag : excludedTags) {
            if (tag == null) {
                throw new IllegalArgumentException(TAG_REQUIRED_MESSAGE);
            }
            copy.add(tag);
        }
        this.excludedTags = Collections.unmodifiableSet(copy);
    }

    /** @return the excluded tags, in enum order; unmodifiable */
    public Set<ClinicalTag> getExcludedTags() {
        return excludedTags;
    }

    /** @return true if the exercise has none of the excluded tags */
    @Override
    public boolean isShown(Exercise exercise) {
        return Collections.disjoint(exercise.getTags(), excludedTags);
    }
}