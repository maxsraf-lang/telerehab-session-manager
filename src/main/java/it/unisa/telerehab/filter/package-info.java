/**
 * Catalog filters (area B, US-40..US-44, D-16): {@link it.unisa.telerehab.filter.ExerciseFilter}
 * is a Strategy that says whether an exercise is shown, with the concrete strategies
 * {@link it.unisa.telerehab.filter.DistrictFilter},
 * {@link it.unisa.telerehab.filter.ExcludeTagsFilter} and
 * {@link it.unisa.telerehab.filter.MaxIntensityFilter};
 * {@link it.unisa.telerehab.filter.CompositeFilter} (Composite) keeps the active filters in AND.
 * The filters act on the catalog view only, never on the catalog data. They depend only on the
 * {@code model} package (B-31).
 */
package it.unisa.telerehab.filter;