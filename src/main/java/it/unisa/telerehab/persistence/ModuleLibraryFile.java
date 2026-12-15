package it.unisa.telerehab.persistence;

import java.util.List;

import it.unisa.telerehab.persistence.ProtocolFile.ExerciseData;
import it.unisa.telerehab.persistence.ProtocolFile.ItemData;

/**
 * Content of a Clinical Module Library file (US-49, US-50, D-19, D-44): plain records that Gson
 * writes and reads as JSON, as for a protocol file.
 * <p>
 * It reuses the records of {@link ProtocolFile}: the data of every exercise used by the modules,
 * once each, so a colleague can import the modules even if the exercises are not in the catalog
 * (as D-18 for protocols), and every module as an {@link ProtocolFile#MODULE_TYPE} item.
 *
 * @param formatVersion version of this format, {@link #FORMAT_VERSION}
 * @param exercises     data of every exercise used by the modules, once each
 * @param modules       the exported modules, in order
 */
record ModuleLibraryFile(int formatVersion, List<ExerciseData> exercises,
                         List<ItemData> modules) {

    /** Version written in new files; a reader can refuse a version it does not know. */
    static final int FORMAT_VERSION = 1;
}