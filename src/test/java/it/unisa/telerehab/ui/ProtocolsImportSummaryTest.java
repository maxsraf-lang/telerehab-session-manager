package it.unisa.telerehab.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The message shown after importing a Clinical Module Library (US-50, A-27, D-19): what was
 * imported and what was skipped because the protocol already has a module with that name.
 */
class ProtocolsImportSummaryTest {

    @Test
    void importedModulesAreListed() {
        assertEquals("Imported: Warm-up, Cool-down.",
                ProtocolsController.importSummary(List.of("Warm-up", "Cool-down"), List.of()));
    }

    @Test
    void skippedModulesAreReportedOnANewLine() {
        assertEquals("Imported: Cool-down.\n"
                + "Skipped, a module with the same name is already in the protocol: Warm-up.",
                ProtocolsController.importSummary(List.of("Cool-down"), List.of("Warm-up")));
    }

    @Test
    void nothingImportedIsSaid() {
        assertEquals("No module imported.\n"
                + "Skipped, a module with the same name is already in the protocol: "
                + "Warm-up, Cool-down.",
                ProtocolsController.importSummary(List.of(), List.of("Warm-up", "Cool-down")));
    }
}