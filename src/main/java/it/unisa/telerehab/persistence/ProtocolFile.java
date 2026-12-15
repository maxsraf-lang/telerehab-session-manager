package it.unisa.telerehab.persistence;

import java.util.List;

/**
 * Content of a protocol file (US-47, US-48, D-18, D-44): plain records that Gson writes and reads
 * as JSON. The classes of the model are not changed for the file format; {@link ProtocolFileStore}
 * converts between these records and the model.
 * <p>
 * Ids, enums and profiles are written as text (UUID string, enum name, profile name), so the
 * file can be read by a person and does not depend on the internal structure of the classes.
 *
 * @param formatVersion version of this format, {@link #FORMAT_VERSION}
 * @param name          protocol name
 * @param targetProfile name of the target patient profile, for example "CARDIAC_REHAB"
 * @param exercises     data of every exercise used by the protocol, once each (D-18)
 * @param items         the protocol items, in order: single exercises and modules
 */
record ProtocolFile(int formatVersion, String name, String targetProfile,
                    List<ExerciseData> exercises, List<ItemData> items) {

    /** Version written in new files; a reader can refuse a version it does not know. */
    static final int FORMAT_VERSION = 1;

    /** Value of {@link ItemData#type()} for a single exercise. */
    static final String EXERCISE_TYPE = "exercise";

    /** Value of {@link ItemData#type()} for a clinical module. */
    static final String MODULE_TYPE = "module";

    /** All the data of a catalog exercise, so a missing one can be added on load (D-18). */
    record ExerciseData(String id, String name, String district, Integer durationSeconds,
                        Integer targetRepetitions, int intensity, int maxSafeHeartRate,
                        List<String> tags) {
    }

    /**
     * One protocol item. For {@link #EXERCISE_TYPE}: {@code exerciseId} and {@code overrides};
     * for {@link #MODULE_TYPE}: {@code moduleName} and {@code moduleExercises}. The fields of
     * the other type are null and Gson does not write them.
     */
    record ItemData(String type, String exerciseId, OverridesData overrides, String moduleName,
                    List<ItemData> moduleExercises) {
    }

    /** Parameters changed only in this protocol (US-27); null values follow the catalog. */
    record OverridesData(Integer durationSeconds, Integer targetRepetitions, Integer intensity) {
    }
}