/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/* Added by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived from
 * Apache FOP 2.12: Word mode's docx4j: namespace, moved from docx4j-export-fo (fop/CR-031, docx4j CR-071);
 * docx4j:wp-justification (fop/CR-071); docx4j:kept-row-overflow (fop/CR-075); docx4j:footnote-line-leading
 * (fop/CR-078); docx4j:paint-transform, docx4j:markup-pane and docx4j:anchor (fop/CR-082); docx4j:line-multiple
 * (fop/CR-083); docx4j:paint-grid (fop/CR-085); docx4j:anchor="lines", docx4j:change, docx4j:text-decoration-style
 * and docx4j:decoration-rules (fop/CR-088); docx4j:leader-grid (fop/CR-089); docx4j:keep-on-page (fop/CR-100). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.util.HashMap;

import org.apache.fop.fo.ElementMapping;

/**
 * The {@code docx4j:} namespace of Word mode (fop/CR-031, docx4j CR-071), moved from docx4j's
 * {@code org.docx4j.fop.wordlayout.WordLayoutElementMapping} with its attribute names unchanged. Registered so that
 * its attributes on {@code fo:block}, {@code fo:root} and the inline FOs are accepted (FOP rejects attributes in an
 * unknown namespace as invalid properties) and kept as the FO's foreign attributes, where the Word-mode managers
 * read them. docx4j writes them only when the renderer advertises {@code word-layout}. No elements are defined.
 *
 * <p>On {@code fo:block}:</p>
 * <ul>
 * <li>{@code docx4j:line-box}: the height of the text box of each line (Word's single-spacing pitch for the
 * paragraph's font: ascent, descent and external leading); the difference between the block's line-height and this
 * is the extra leading Word puts below the text, which is dropped at the bottom of a page;</li>
 * <li>{@code docx4j:baseline}: where Word puts the baseline within that box (ascent plus external leading for "auto"
 * spacing);</li>
 * <li>{@code docx4j:line-rule}: auto, exact or atLeast ({@code w:lineRule}), which decides where any difference
 * between the block's line-height and the box goes: below as droppable leading, above, or nowhere (clipped);</li>
 * <li>{@code docx4j:line-multiple}: for auto spacing, the paragraph's multiple, which each line's natural height is
 * multiplied by (see {@link #LINE_MULTIPLE}).</li>
 * </ul>
 * <p>and on {@code fo:root}:</p>
 * <ul>
 * <li>{@code docx4j:space-shrink}: how far the spaces of a justified line may be compressed to pull a word in (see
 * {@link #SPACE_SHRINK});</li>
 * <li>{@code docx4j:wp-justification}: WordPerfect justification's allowance (see {@link #WP_JUSTIFICATION});</li>
 * <li>{@code docx4j:kept-row-overflow}: Word's rule for a kept row taller than the page (see
 * {@link #KEPT_ROW_OVERFLOW});</li>
 * <li>{@code docx4j:footnote-line-leading}: Word's rule for a page's last line above a footnote area (see
 * {@link #FOOTNOTE_LINE_LEADING});</li>
 * <li>{@code docx4j:hyphenation-zone}, {@code docx4j:hyphen-limit} and {@code docx4j:hyphenate-caps}: the
 * document's hyphenation settings (see {@link #HYPHENATION_ZONE}).</li>
 * </ul>
 * <p>and on {@code fo:simple-page-master}, read by the renderer whatever the layout mode:</p>
 * <ul>
 * <li>{@code docx4j:paint-transform} and {@code docx4j:markup-pane}: Word's markup page, the page's content scaled
 * and a grey pane drawn beside it (see {@link #PAINT_TRANSFORM});</li>
 * <li>{@code docx4j:paint-grid}: Word for Mac's paint grid, on which text sizes, baselines, rules and fills are
 * painted (see {@link #PAINT_GRID}).</li>
 * </ul>
 * <p>and on an {@code fo:inline}, read by the renderer whatever the layout mode: {@code docx4j:text-decoration-style}
 * (see {@link #TEXT_DECORATION_STYLE}); on {@code fo:root}, {@code docx4j:decoration-rules} (see
 * {@link #DECORATION_RULES}).</p>
 */
public class WordLayoutElementMapping extends ElementMapping {

    /** The namespace. */
    public static final String URI = "http://docx4j.org/fop/word-layout";

    public static final String LINE_BOX = "line-box";
    public static final String BASELINE = "baseline";
    /** auto | exact | atLeast: how the block's line-height relates to the box. */
    public static final String LINE_RULE = "line-rule";
    /** on a block whose line rule is auto: the paragraph's multiple ({@code w:spacing/@w:line} / 240), which each
     *  line's natural height is multiplied by. Without it the multiple is read as the block's line-height over its
     *  line-box, which is wrong where docx4j sized the block from a sub- or superscript run: its line-height is
     *  the declared size's, its line-box the drawn size's (fop/CR-083). */
    public static final String LINE_MULTIPLE = "line-multiple";
    /** on a list item's first block: the label's natural ascent, part of its first line */
    public static final String LABEL_ASCENT = "label-ascent";
    /** on a list item's <b>label</b> block: the {@code w:suff} separator the level puts
     *  between the number and the text - "tab" or "space".  Absent for "nothing", and
     *  absent from a list block docx4j did not write for a numbered paragraph.  Word
     *  writes that separator as one space glyph in the PDF's text layer;
     *  the list item manager puts it in ours. */
    public static final String LABEL_SUFFIX = "label-suffix";
    /** on a small-caps span: the fraction of the run's size its glyphs are drawn at.
     *  Word scales a small-caps run's glyphs, not its line, so the line is sized from the
     *  declared size; without this FOP takes a line's ascent from the 80% inline where
     *  that inline is a block's only content. */
    public static final String SMALL_CAPS = "small-caps";
    /** on fo:root: how far this document's Word engine may compress the spaces of a
     *  justified line to pull a word in, as a fraction of their natural width.  Word
     *  only does that from compatibility mode 15 (the Word 2013 layout engine); for
     *  an older document docx4j writes 0. */
    public static final String SPACE_SHRINK = "space-shrink";
    /**
     * on fo:root, for a document with {@code w:compat/w:wpJustification} ("justify like WordPerfect 6.x") below
     * compatibility mode 15: how far a justified line's natural width, its next word included, may exceed the width
     * available and the word still be kept on it, as a length ({@code "18.72pt"}) or a percentage of the line's width
     * ({@code "4%"}); absent, or 0, means off. Such a line is squeezed, its word spaces by up to a quarter of a space
     * and its letters the rest, and there is no other cap and no comparison with the stretch the shorter line would
     * take. Read only where the renderer has the capability {@code wp-justification} (fop/CR-071, Enterprise CR-001
     * &#xa7;6.6 item 104).
     */
    public static final String WP_JUSTIFICATION = "wp-justification";
    /**
     * on fo:root, "true" below compatibility mode 15: Word's rule for a row kept together ({@code w:cantSplit}) that is
     * taller than the page applies. Word moves such a row to a fresh page and never divides it, running it past the
     * page's foot and edge and losing what lies beyond (docx4j-76's round gold-w7, mode 14; at mode 15 Word divides
     * it). With it the renderer follows {@code docx4j.convert.out.fo.wordLayout.contentLoss}: Word's way, the default,
     * or the row divided to keep its content; either way an event says which. Read only where the renderer has the
     * capability {@code kept-row-overflow} (fop/CR-075).
     */
    public static final String KEPT_ROW_OVERFLOW = "kept-row-overflow";
    /**
     * on fo:root, "true" from compatibility mode 15: above a footnote area Word fits a page's last body line by its
     * whole height, the leading below its text counted, where below mode 15 it fits it by its text (docx4j-76's round
     * gold-w18: modes 11 and 14 by the text, mode 15 whole; gold-f4 and gold-w14, all mode 15). Read only where the
     * renderer has the capability {@code footnote-line-leading} (fop/CR-078, Enterprise CR-001 &#xa7;6.6 item 111).
     */
    public static final String FOOTNOTE_LINE_LEADING = "footnote-line-leading";
    /**
     * on fo:simple-page-master, "k tx ty": Word's matrix {@code k 0 0 k tx ty cm} (pt, PDF's lower-left origin) under
     * which Word, printing with markup and a live comment, paints each page's content on the same paper. The renderer
     * paints the page's content under it (fop/CR-082, docx4j CR-100 D5; capability {@code page-paint-transform}).
     */
    public static final String PAINT_TRANSFORM = "paint-transform";
    /**
     * on fo:simple-page-master, "x y width height": Word's markup pane, in pt and page units before the paint
     * transform, from the page's top left; the renderer fills it grey 0.949 under everything on the page (fop/CR-082,
     * docx4j CR-100 D9).
     */
    public static final String MARKUP_PANE = "markup-pane";
    /**
     * on fo:simple-page-master, a length such as "0.24pt": Word for Mac's paint grid (1/300 inch), on which it paints
     * text sizes, baselines, rules, borders and fills, in content space before any paint transform. The renderer paints
     * its pages on it; the layout is unchanged (fop/CR-085; capability {@code paint-grid}).
     */
    public static final String PAINT_GRID = "paint-grid";
    /**
     * on fo:root, a length (the device's dot: 0.24pt at 300 dpi, 0.12pt at 600) or "none": the grid a leader's
     * characters step on, by their advance at their size on it, both rounded half up; "none" Word for Mac's, the
     * advance at the stated size. Absent, Word's 1/300 inch from the stated size (fop/CR-089; capability {@code
     * leader-grid}).
     */
    public static final String LEADER_GRID = "leader-grid";
    /**
     * on an empty fo:wrapper with an id, "true": a comment's anchor marker (docx4j CR-100), which takes no part in
     * letter spacing, so that a line holding one is the line without it (fop/CR-082 &#xa7;3.3; capability
     * {@code anchor-positions}).
     */
    public static final String ANCHOR = "anchor";
    /**
     * on an fo:inline whose text is underlined or struck through, "double": Word's double rules, as it draws moved text
     * (a strike as two rules of the single strike's thickness outside its band; an underline as two rules of half its
     * thickness, centred on it, 2.5 thicknesses apart), from the single rule's place and thickness; the innermost
     * inline carrying it decides; other values draw the single rule (fop/CR-088; capability
     * {@code decoration-rules}).
     */
    public static final String TEXT_DECORATION_STYLE = "text-decoration-style";
    /**
     * on fo:root, "font": underlines and line-throughs drawn as Word draws them, from the font: an underline's top at
     * the post table's underline position below the baseline and its thickness the post table's, a line-through's top
     * at OS/2's strikeout position above it and its thickness OS/2's strikeout size; on a page with a paint grid each
     * top on the nearest unit and each thickness the nearest whole number of units, at least one (fop/CR-088;
     * capability {@code decoration-rules}).
     */
    public static final String DECORATION_RULES = "decoration-rules";
    /**
     * on an fo:inline or an fo:block, a tracked change's number: the anchor listener is told of each line holding an
     * inline so marked, once for each change on it, and of an empty marked block's place (fop/CR-088; capability
     * {@code anchor-lines}). It changes nothing in the layout, so docx4j's merging of like inlines stands.
     */
    public static final String CHANGE = "change";
    /**
     * on an fo:block, a tracked change's number for its paragraph mark (inserted, deleted or moved): the anchor
     * listener is told of the block's last line, once, as a line of that change, as Word bars a paragraph's last line
     * for its mark (fop/CR-088; capability {@code anchor-lines}).
     */
    public static final String CHANGE_MARK = "change-mark";

    /** on fo:root: w:hyphenationZone in twips - the largest gap this document's Word
     *  engine tolerates at the end of a line before it hyphenates the next word.
     * */
    public static final String HYPHENATION_ZONE = "hyphenation-zone";
    /** on fo:root: w:consecutiveHyphenLimit - how many lines in a row may end in a
     *  hyphen.  Absent, or 0, means no limit. */
    public static final String HYPHEN_LIMIT = "hyphen-limit";
    /** on fo:root: "false" for w:doNotHyphenateCaps - a word in all capitals is not
     *  hyphenated. */
    public static final String HYPHENATE_CAPS = "hyphenate-caps";

    /** on fo:root: "true" for w:compat/w:noTabHangInd - a hanging indent makes no
     *  implicit tab stop at the paragraph's left indent.  Off in every compatibility
     *  mode, so it is written only for a document which states the flag. */
    public static final String NO_TAB_HANG_IND = "no-tab-hang-ind";
    /** on fo:root: "true" where, in a table cell, a tab reaching a custom left stop past the cell's edge is honoured
     *  and does not break the line: Word's rule below compatibility mode 15 (fop/CR-038). */
    public static final String TAB_PAST_CELL = "tab-past-cell";
    /** on a justified paragraph's fo:block: the line that ends at each of its soft returns
     *  is justified, as Word justifies it unless w:compat/w:doNotExpandShiftReturn is set.
     * */
    public static final String JUSTIFY_SOFT_RETURN = "justify-soft-return";

    /** on an fo:leader: it stands in for a w:tab, and the line manager
     *  gives it the width from the x it starts at to the tab stop it reaches. */
    public static final String TAB = "tab";
    /** on the <b>stretching</b> fo:leader of a table-of-contents entry: it came from a
     *  {@code w:tab} with a {@code w:leader}, so the line manager puts its
     *  characters on Word's grid - but it is not laid out against the stops and gets no
     *  width from the line manager, which is why it is not {@link #TAB}.  The value is
     *  the {@code w:leader} kind. */
    public static final String TOC_LEADER = "toc-leader";
    /** on an fo:page-number-citation: the shape of the number Word last wrote there,
     *  which the page-number citation manager measures the citation by while its
     *  page is unknown. */
    public static final String PLACEHOLDER = "placeholder";
    /** on a paragraph's fo:block: its custom tab stops, "pos:align:leader;..." in
     *  twips from the left margin (w:val="clear" stops included: they clear the
     *  default stops before them). */
    public static final String TABS = "tabs";
    /** with {@link #TABS}: the default tab interval in twips (w:defaultTabStop). */
    public static final String TAB_DEFAULT = "tab-default";
    /** with {@link #TABS}: "left:firstLineOffset" in twips, the paragraph's indents,
     *  which put the stops and the running x in one frame. */
    public static final String TAB_IND = "tab-ind";
    /** on a run's fo:inline: the id of the run's text effects, which a consumer's painter draws (fop/CR-043); put on
     *  the run's text areas, read off the innermost inline that carries it. */
    public static final String TEXT_EFFECT = "text-effect";
    /** on a run's fo:inline, in Word mode: the room the run's effects take beyond its box, "above below" in points
     *  (one value for both), added to the run's ascent and descent before its line takes the largest (fop/CR-043). */
    public static final String EFFECT_ROOM = "effect-room";
    /** on a text area, set by the fork (not written by a consumer): the run's box as Word mode measures it,
     *  "ascent descent" in millipoints, for the text-effect painter's frame (fop/CR-043). */
    public static final String SPAN_BOX = "span-box";
    /** on a text area, set by the fork: the width of the space suppressed after it at its line's break, in
     *  millipoints, for the text-effect painter's frame (fop/CR-043). */
    public static final String TRAILING_SPACE = "trailing-space";
    /** on the intermediate format's text element: the text is drawn invisibly, a text-effect painter having drawn its
     *  glyphs (fop/CR-043). */
    public static final String INVISIBLE = "invisible";
    /** on a fixed fo:block-container placed against the margin: "top", "center" or "bottom", the edge of the margin box
     *  its written place was aligned to, which moves with that edge of the body as laid out (fop/CR-045). */
    public static final String MARGIN_Y = "margin-y";
    /** with {@link #MARGIN_Y}: "top bottom", the margin box the container's written place was aligned to, in points
     *  from the page's top (the document's stated margins, which a master's region-body may not state where a
     *  header or footer distance exceeds its margin); the place moves by the body as laid out less that box
     *  (fop/CR-045). */
    public static final String MARGIN_BOX = "margin-box";
    /** on a positioned fo:block-container with fox:wrap: "word", a word processor's wrapped drawing, whose band is
     *  placed once, where its holder lies before the band applies, and pushes or narrows every line it meets, the
     *  page's first line too (hook anchored-drawing-band, fop/CR-050). Not written on a frame. */
    public static final String ANCHORED_BAND = "anchored-band";
    /** with {@link #ANCHORED_BAND}, on an absolute container: a length, the drawing's stated effect extent above its
     *  box; the box is moved down until its top less this length is at or below the flow's top (fop/CR-050). */
    public static final String TOP_CLAMP = "top-clamp";
    /** with {@link #ANCHORED_BAND}: "0" where the drawing may not overlap another, Word's allowOverlap="0"; a later
     *  drawing that would overlap an earlier one either of which says so is moved to its right (fop/CR-050 §16). */
    public static final String ALLOW_OVERLAP = "allow-overlap";
    /** with {@link #ANCHORED_BAND}, on an absolute container: "body", a box whose foot would pass the body's foot is
     *  moved up to end on it, as Word's mode 15 keeps a paragraph-placed box on its page; "paper", one whose foot would
     *  pass the paper's edge is moved up to end at the paper's foot, and one past the body's foot only stays where it
     *  is, as modes 12 and 14 (hook obstacle-keep-on-page, fop/CR-100). */
    public static final String KEEP_ON_PAGE = "keep-on-page";

    public WordLayoutElementMapping() {
        namespaceURI = URI;
    }

    @Override
    protected void initialize() {
        if (foObjs == null) {
            foObjs = new HashMap<String, Maker>(); // attributes only
        }
    }

    @Override
    public String getStandardPrefix() {
        return "docx4j";
    }
}
