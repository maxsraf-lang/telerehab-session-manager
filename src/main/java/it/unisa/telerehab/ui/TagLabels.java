package it.unisa.telerehab.ui;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import it.unisa.telerehab.model.ClinicalTag;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * Builds the coloured labels of the clinical tags (B-17, US-39), so the catalog table, the
 * details panel and the protocol rows show tags in the same way.
 * <p>
 * A tag label has the style class {@value #CHIP_STYLE_CLASS} (shape, from telerehab.css) and
 * the class of its tag (colours, from {@value #TAGS_STYLESHEET}): no inline style, as decided
 * for every view (D-35).
 */
public final class TagLabels {

    static final String CHIP_STYLE_CLASS = "chip";
    static final String TAG_STYLE_CLASS_PREFIX = "tag-";
    static final String TAGS_STYLESHEET = "tags.css";
    static final double CHIP_SPACING = 4;

    private TagLabels() {
    }

    /**
     * @param tag a clinical tag, not null
     * @return its style class, for example {@code tag-cardio-safe} for {@code CARDIO_SAFE}
     */
    public static String styleClassOf(ClinicalTag tag) {
        return TAG_STYLE_CLASS_PREFIX + tag.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * @param tag a clinical tag, not null
     * @return a coloured label showing the tag's display name
     */
    public static Label of(ClinicalTag tag) {
        Label label = new Label(tag.getDisplayName());
        label.getStyleClass().addAll(CHIP_STYLE_CLASS, styleClassOf(tag));
        return label;
    }

    /**
     * @param tags the tags to show, in the order to show them (an exercise gives them in enum
     *             order); may be empty
     * @return one coloured label per tag, in the same order
     */
    public static List<Label> labelsOf(Collection<ClinicalTag> tags) {
        return tags.stream().map(TagLabels::of).toList();
    }

    /**
     * @param tags the tags to show, as for {@link #labelsOf(Collection)}
     * @return a new row of coloured labels, one per tag; empty if there are no tags
     */
    public static HBox rowOf(Collection<ClinicalTag> tags) {
        HBox row = new HBox(CHIP_SPACING);
        row.getChildren().setAll(labelsOf(tags));
        return row;
    }
}