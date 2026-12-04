package it.unisa.telerehab.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import it.unisa.telerehab.model.ClinicalTag;

/**
 * Tests of {@link TagLabels} and of the tag stylesheet (B-17, US-39). They read only names and
 * files, so they need no JavaFX window.
 */
class TagLabelsTest {

    private static String resource(String fileName) throws IOException {
        try (InputStream in = TagLabels.class.getResourceAsStream(ViewLoader.VIEWS_FOLDER + fileName)) {
            assertNotNull(in, fileName + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void styleClassIsPrefixedLowerCaseWithDashes() {
        assertEquals("tag-cardio-safe", TagLabels.styleClassOf(ClinicalTag.CARDIO_SAFE));
        assertEquals("tag-seated-only", TagLabels.styleClassOf(ClinicalTag.SEATED_ONLY));
        assertEquals("tag-post-op", TagLabels.styleClassOf(ClinicalTag.POST_OP));
        assertEquals("tag-low-impact", TagLabels.styleClassOf(ClinicalTag.LOW_IMPACT));
        assertEquals("tag-high-fall-risk", TagLabels.styleClassOf(ClinicalTag.HIGH_FALL_RISK));
    }

    @Test
    void everyTagHasAColourRuleExtendingChip() throws IOException {
        String css = resource(TagLabels.TAGS_STYLESHEET);
        for (ClinicalTag tag : ClinicalTag.values()) {
            String selector = "." + TagLabels.CHIP_STYLE_CLASS + "." + TagLabels.styleClassOf(tag);
            assertTrue(css.contains(selector), "no rule " + selector + " in tags.css");
        }
    }

    @Test
    void commonStylesheetImportsTheTagStylesheet() throws IOException {
        String css = resource(ViewLoader.STYLESHEET);
        assertTrue(css.contains("@import \"" + TagLabels.TAGS_STYLESHEET + "\""));
    }
}