/*
 * Copyright 2026, Plutext Pty Ltd.
 *
 * This file is part of the docx4j FO renderer (docx4j-fo-renderer), a modified
 * distribution derived from Apache FOP 2.11. It is not part of Apache FOP.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.fop.docx4j;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The marker of the docx4j FO renderer: its presence on the classpath tells docx4j
 * (docx4j-export-fo's {@code FopCapabilities}) that the renderer is this fork rather than
 * Apache FOP, and {@link #capabilities()} names the hooks it carries, so that docx4j can
 * gate each hook-dependent rule and fall back where the hook is absent.
 *
 * <p>Capability names are stable strings, one per hook; a name is added when the hook lands
 * and never removed while the hook exists. docx4j reads this class reflectively, so its
 * shape (a {@code version()} and a {@code capabilities()} static, both without arguments)
 * is a contract.</p>
 *
 * @see <a href="https://github.com/plutext/xmlgraphics-fop">the fork</a>
 */
public final class Docx4jFop {

    /** The Apache FOP line this renderer is based on. */
    public static final String APACHE_FOP_LINE = "2.12";

    /** {@code LineBreakUtils.setLineBreakPairProperty}: one cell of the line-break pair table overridden. */
    public static final String PAIR_TABLE = "pair-table";

    /**
     * {@code FilledArea.getUnitAreas}, {@code LeafNodeLayoutManager.getCurrentArea/setAreaInfoIPD}
     * (its {@code setCurrentArea} is Apache's own), {@code LeaderLayoutManager.getFont}: a placed
     * leader's unit, and the leaf manager's area and width, for a line manager that grids and
     * phases leaders.
     */
    public static final String LEADER_PLACEMENT = "leader-placement";

    /**
     * {@code TextLayoutManager.getMappings/getLetterSpaceIPD/getSpaceCharIPD/getFOText},
     * {@code AlignmentContext(Font,int,WritingMode)} and {@code getLineHeight},
     * {@code InlineLayoutManager.getFont}, {@code LeafPosition.setLeafPos},
     * {@code LineLayoutManager.LineBreakPosition} (public constructor and getters),
     * {@code ListItemLayoutManager.getBodyList}: what a consumer's line and list managers read.
     */
    public static final String INLINE_ACCESS = "inline-access";

    /** {@code GlyfTable.isComposite} is false for an empty glyph: a font whose last glyph is empty embeds. */
    public static final String GLYF_EMPTY_GLYPH = "glyf-empty-glyph";

    /**
     * {@code fox:gsub-features}, an inherited property carrying a delta over the GSUB features
     * the script's processor would apply: {@code -liga} drops one, {@code +clig} adds one,
     * space separated. Lets a producer express Word's {@code w14:ligatures} per run. Absent,
     * FOP applies exactly what it applies today.
     */
    public static final String GSUB_FEATURES = "gsub-features";

    /**
     * {@code GlyphTable.matchLookups} falls back from (script, language) to (script, dflt) before
     * (DFLT, dflt), as OpenType layout engines do. A producer may write a language on every block
     * without losing the font's substitution and kerning where the font has no language system for
     * it, and a font with no DFLT script table shapes and kerns under its own script.
     */
    public static final String LOOKUP_FALLBACK = "lookup-fallback";

    /**
     * A font declared with {@code kerning="false"} is positioned without the GPOS {@code kern}
     * feature, as it already was without the legacy kern table; marks are still positioned. A
     * producer that declares a font twice, plain and kerned, gets kerning only where it asked.
     */
    public static final String KERNING_FLAG = "kerning-flag";

    /**
     * A glyph that two code points share (a Kangxi radical and its ideograph; U+2009 and U+202F in
     * Tinos) publishes to ToUnicode the character the document wrote, not the lowest code point the
     * character map gives the glyph. docx4j may leave a CJK font's layout tables on where it had to
     * declare {@code advanced="false"} to keep radicals out of the text layer (Enterprise CR-001 item
     * 26, fop/CR-006).
     */
    public static final String SHARED_GLYPH_TOUNICODE = "shared-glyph-tounicode";

    /**
     * {@code area.inline.Leader.setRuleStyle(int)}: the rule style from its XSL enumeration value,
     * the form Apache FOP 2.11 had and FOP-3325 replaced with {@code BorderStyle}. Code compiled
     * against 2.11 that builds rule leaders runs on this renderer (fop/CR-009).
     */
    public static final String RULE_STYLE_INT = "rule-style-int";

    /**
     * On the path for fonts with substitution or positioning tables ({@code GlyphMapping}'s mapping
     * path) a word's counted letter spaces are in its width, as they always were on the other path.
     * A consumer may take {@code GlyphMapping.letterSpaceCount} as the letter spaces already in
     * {@code areaIPD} on both paths (Enterprise CR-001 item 16, fop/CR-010).
     */
    public static final String LETTER_SPACE_WIDTH = "letter-space-width";

    /**
     * {@code FOUserAgent.setPageNumberZeroAllowed(boolean)}: with it set, initial-page-number="0"
     * numbers the first page 0 (Word's cover page, {@code w:pgNumType w:start="0"}), where FOP's
     * default, the XSL error recovery, makes it 1. The PDF page labels write such a page as a
     * prefix label (Enterprise CR-001 item 38, fop/CR-012).
     */
    public static final String PAGE_NUMBER_ZERO = "page-number-zero";

    /**
     * {@code fox:continuation-display-align} on fo:table-cell (TableCell.getContinuationDisplayAlign):
     * the display-align of a cell's parts after the first when it is broken across pages, where a word
     * processor sets them from the top whatever the cell's vertical alignment; auto, the default, keeps
     * display-align (Enterprise CR-001 item 39, fop/CR-013).
     */
    public static final String CONTINUATION_DISPLAY_ALIGN = "continuation-display-align";

    /**
     * {@code <to-unicode code-point="F04A" unicode="263A"/>} in a font's configuration entry: the text
     * the ToUnicode CMap publishes for a glyph reached through that code point, so a symbol font's
     * private-use text (Wingdings, Symbol, Webdings) extracts as its Unicode equivalent. The text layer
     * alone; glyphs and layout are unchanged (fop/CR-014).
     */
    public static final String TO_UNICODE_MAP = "to-unicode-map";

    /**
     * A TrueType or OpenType font's ascender and descender are not taken from an OS/2 typo descender
     * above the baseline (Wingdings, the Lucida faces: a sign error in the font), and are not made 0
     * for a font without the 'd' and 'p' glyphs whose ascender and descender together exceed the em
     * (symbol fonts, and many fonts for other scripts): the hhea values stand there (Enterprise
     * CR-001 item 40, fop/CR-015).
     */
    public static final String ASCENDER_DESCENDER = "ascender-descender";

    /**
     * {@code fox:page-sequence-master-reference} on a block-level FO in the main flow names a
     * page-sequence-master (one unbounded repeatable-page-master-alternatives): the pages whose first line
     * lies at or after it, up to the next such FO, take their masters from it, as a word processor takes a
     * page's margins and header from the section owning its first line. Absent, FOP chooses masters as
     * before (docx4j CR-031, fop/CR-017).
     */
    public static final String PAGE_MASTER_BY_CONTENT = "page-master-by-content";

    /**
     * {@code fox:page-number-restart="S"} on an FO carrying {@code fox:page-sequence-master-reference} restarts its
     * part's page numbers at S, as Word restarts a continuous section's: the page the part starts on prints its
     * owner's number, and the count begins there, or with {@code fox:page-number-restart-parity="keep"} (odd and
     * even headers) on the next page where S's parity differs. A following page-sequence continues from the
     * number the last page prints (docx4j CR-031 phase 3, fop/CR-017.2).
     */
    public static final String PAGE_NUMBER_RESTART = "page-number-restart";

    /**
     * {@code fox:extent="measured"} on {@code fo:region-before} or {@code fo:region-after}: the region is as tall
     * as its static content, measured per page-sequence and master, and the region-body's margin on that side is
     * the larger of its stated margin and that height, so the body clears the region, as a word processor places
     * it below its header. The lr-tb and rl-tb writing modes at reference-orientation 0 (docx4j CR-031 phase 5,
     * fop/CR-018).
     */
    public static final String MEASURED_REGION_EXTENTS = "measured-region-extents";

    /**
     * A side float ends at the break before the first line lying wholly below its foot, the space there counted
     * and kept, and its end never falls inside a table, where FOP threw (Enterprise CR-001 items 44 and 45,
     * fop/CR-020). Content set beside a float, as docx4j's text-box band is, depends on it.
     */
    public static final String SIDE_FLOAT_EDGES = "side-float-edges";

    /**
     * A font entry with {@code simulate-style} synthesises a style as Word does, per face: an italic triplet is
     * sheared only where the face's italic angle is 0, a bold one stroked only where the face's weight class is
     * below 700, and the stroke is 1/35 em, not a fixed 0.31543pt. So a family's italic face can be declared for
     * its bold italic and is drawn emboldened, not slanted twice (Enterprise CR-001 item 46, fop/CR-021).
     */
    public static final String SIMULATE_STYLE_PER_FACE = "simulate-style-per-face";

    /**
     * The {@code clear} property on a block-level FO ({@code fo:block}, {@code fo:block-container}, {@code fo:table},
     * {@code fo:list-block}) is honoured after a side float: an FO whose clear names the float's side ends the float
     * at the break before it and is laid out below the float's foot, full width, where Apache FOP reads clear on
     * {@code fo:float} only and sets the FO beside the float (fop/CR-022; Enterprise CR-001 item 45's text, CR-020 §7).
     * docx4j writes it on a table that follows a text box's band.
     */
    public static final String CLEAR_AFTER_SIDE_FLOAT = "clear-after-side-float";

    /**
     * {@code fox:float-offset} on {@code fo:float}: the float begins that far below the top of its anchor block,
     * the block's own space-before included and the previous block's space-after not, and the lines above it keep
     * the full width, as a word processor places a table
     * a stated distance below the paragraph it is anchored to (docx4j CR-032, Enterprise CR-001 item 8;
     * fop/CR-023 §4.1).
     */
    public static final String FLOAT_OFFSET = "float-offset";

    /**
     * A line whose content does not fit beside a side float, but would fit the column without it, is set at the
     * float's foot with the rest of its paragraph, full width, as a word processor moves a word that does not fit
     * beside a table below it; FOP let the line overflow the column (docx4j CR-032; fop/CR-023 §4.2).
     */
    public static final String FLOAT_OVERFLOW_BELOW = "float-overflow-below";

    /**
     * A table row's first part at a page's foot must have room for the after padding and border its cells give up
     * at the split, though it does not draw them: a row whose first line would fit only without the cell's bottom
     * margin goes whole to the next page, as a word processor lays it, where FOP started it and split after the
     * line. Off by default, since Apache's own tests measure a row's first part without the margin; the producer
     * turns it on with {@code FOUserAgent.setRowFirstPartRoom(true)} (fop/CR-025; Enterprise CR-001 item 48).
     */
    public static final String ROW_FIRST_PART_ROOM = "row-first-part-room";

    /**
     * {@code fox:column-widths} and {@code fox:column-gaps} on {@code fo:region-body}: a length per column and one
     * per pair of columns, so that the body's columns take widths of their own, as a word processor's section
     * whose columns are not equal; each column is laid at its width through the changing-IPD restart, and the
     * renderers step by each column's width and gap. {@code column-count} is kept, so Apache FOP lays equal
     * columns from it. Lists that disagree with {@code column-count} or with the body's width are ignored with a
     * warning ({@code columnWidthsIgnored}) and the columns stay equal (fop/CR-026; Enterprise CR-001 item 49).
     */
    public static final String COLUMN_WIDTHS = "column-widths";

    /**
     * Columns of unequal width are balanced before a {@code span="all"} block (fop/CR-026 phase B): the page
     * breaker finds by trial the smallest height the columns can be held to with the content still ending on the
     * page, laying the list out again column by column on throwaway layout managers, and lays the columns out
     * under that height; the block follows on the page. Without it the first column was filled, the remainder
     * went to the second, and the block opened the next page behind an empty span, as Apache FOP lays unequal
     * columns with {@code fox:disable-column-balancing}, which still turns balancing off per block. Needs
     * {@link #COLUMN_WIDTHS}; equal columns are balanced by Apache FOP's own algorithm as before.
     */
    public static final String COLUMN_BALANCING = "column-balancing";

    /**
     * {@code fox:wrap}, {@code fox:wrap-sides} and {@code fox:wrap-distances} on an absolutely positioned
     * {@code fo:block-container}: the lines of the page the container lands on wrap around it, as around a side
     * float whose area is already drawn, on the side the side rule names ({@code left}, {@code right}, or the wider
     * side for {@code largest} and, in phase A, {@code both}), keeping the four distances; {@code top-and-bottom}
     * sends the lines below it. A word processor's page- or margin-anchored picture, text box or table with square
     * wrap is such a container, which Apache FOP lays the lines under (fop/CR-024 phase A; Enterprise CR-001
     * item 11). Phase A lays a line in one piece: text on both sides of an obstacle is phase B.
     */
    public static final String OBSTACLES_IN_THE_LINE = "obstacles-in-the-line";

    /**
     * An SVG graphic, inline or external, loads only the external resources embedded in it as {@code data:} URLs,
     * by default: a {@code file:}, {@code http:} or other reference from {@code image}, {@code use}, {@code tref}, a
     * font or a stylesheet is refused, the graphic is not drawn and an {@code svgNotBuilt} event says why. Apache
     * FOP applies Batik's same-host rule, under which a document laid out from a file base URI, the usual case, may
     * read any file on the machine into the output; and FOP's own image bridge applied no rule at all.
     * {@code FopFactoryBuilder.setSvgEmbeddedResourcesOnly(false)}, or {@code <svg-embedded-resources-only>false}
     * in the configuration, restores Batik's rule (fop/CR-028).
     */
    public static final String SVG_EMBEDDED_RESOURCES_ONLY = "svg-embedded-resources-only";

    /**
     * Word mode: Word's greedy line breaking and the layout rules around it (the line box and the leading below it,
     * tab stops and leaders, the hyphenation zone, emergency breaks, list items, page-number citations), in the
     * fork's own layout managers, turned on by {@code FopFactoryBuilder.setWordLayout(Map)} with docx4j's settings
     * and off by default; and the {@code docx4j:} namespace it reads, and {@code WordBreakOpportunities}' entry
     * point for an FO writer (fop/CR-031, docx4j CR-071; Enterprise CR-001 item 4).
     */
    public static final String WORD_LAYOUT = "word-layout";

    /**
     * A table or block-container whose FO fixes a width greater than the room beside a side float goes below the
     * float, as Word sets a table that does not fit beside a floating table; one that fits stays beside it. Before,
     * the rule held beside an obstacle's band only (fop/CR-024 §11.20), and beside an fo:float the table was laid in
     * the room and overflowed it. With it, a float's intrusion ends at a forced page break, where it had narrowed the
     * next page's lines (fop/CR-031 §11; Enterprise CR-001 item 8).
     */
    public static final String WIDE_BLOCK_BELOW_FLOAT = "wide-block-below-float";

    /**
     * A side float whose content is a table, and which the page cannot hold below its anchor, is split across pages
     * as Word splits a floating table: the rows that fit are drawn on the anchor's page from the float's top with
     * nothing beside them, further pages take whole parts, and the anchor's paragraph opens the page where the
     * table ends, beside its last rows. A header row repeats on every part, the offset holds on the first page
     * only. Before, such a float moved whole with its anchor (fop/CR-033), or, taller than a page, was cut at the
     * page's foot (fop/CR-034; Enterprise CR-001 item 8).
     */
    public static final String FLOAT_TABLE_SPLIT = "float-table-split";

    /**
     * A block's text-indent is applied to its first line whatever block-level children precede the inline content:
     * an anchored text box's or picture's zero-height block-container, or an empty block. Apache FOP indents only
     * when the inline content is the block's first child; XSL 1.1 §7.16.11's letter (the first child of the block's
     * area, provided it is a line-area) reads the same way, so this is Word's rule, beyond the letter, as a
     * hanging indent's author means it. docx4j's two writer workarounds (a nested block for a hanging indent, a
     * leader for a positive one) are unnecessary on a renderer with this capability (fop/CR-035; Enterprise CR-001
     * item 53).
     */
    public static final String FIRST_LINE_INDENT_AFTER_BLOCK = "first-line-indent-after-block";

    /**
     * {@code fox:x-reference="column"} on an absolutely positioned {@code fo:block-container}: its left is measured
     * from the column, so a side float beside the block holding it does not move it. Without it the container moves
     * with that block. Word keeps a box measured from the margin or the page where it is beside a float, at any
     * compatibility mode, and one measured from the text from mode 15 (probe {@code vml-box-float-edge}; fop/CR-038).
     */
    public static final String BOX_X_FROM_COLUMN = "box-x-from-column";

    /**
     * {@code fox:top-space} on an absolutely positioned {@code fo:block-container}: the part of its {@code top} that
     * stands for its anchor's space-before. Where the block opens the column, what the page dropped of that space is
     * given back, so the box hangs from the paragraph's top as Word's does (probe {@code vml-box-page-top};
     * fop/CR-038). Further down it does nothing.
     */
    public static final String BOX_TOP_SPACE = "box-top-space";

    /**
     * {@code docx4j:tab-past-cell="true"} on {@code fo:root}: in a table cell, a tab that reaches a custom left stop
     * past the cell's edge is honoured, where Word mode otherwise breaks the line. Word's rule below compatibility
     * mode 15 (probe {@code tab-trailing-narrow-cell}; fop/CR-038).
     */
    public static final String TAB_PAST_CELL = "tab-past-cell";

    /**
     * Text on both sides of an object (Enterprise CR-001 item 10): an obstacle with square wrap on both sides
     * ({@code fox:wrap="square"}, {@code fox:wrap-sides="both"}) lays the lines beside it, in Word mode, in the free
     * segments on either side, each at least 18pt, Word's rules (skip rule, a line break going on in the next segment,
     * tab stops across the object, shading and borders per segment), where phase A laid them in the wider side alone.
     * Blocks that are no lines keep the widest segment. A consumer may write a picture anchored in its paragraph with
     * text on both sides as an anchor-relative obstacle on this (fop/CR-024 phase B).
     */
    public static final String LINE_SEGMENTS = "line-segments";

    /**
     * A leading tab beside an obstacle (Enterprise CR-001 item 10): in Word mode, a leader marked
     * {@code docx4j:tab="fixed"}, a tab before any text that a consumer measured against the paragraph's start, keeps
     * its {@code leader-length} on every line but one beside an obstacle, where it is measured from the margin as a
     * Word-mode tab, by the block's {@code docx4j:tabs}, the stops under the object skipped. A consumer marks such
     * leaders on this capability alone: a renderer without it takes any marked leader for a tab it measures
     * (fop/CR-024 §13.10).
     */
    public static final String FIXED_TAB_BESIDE_OBSTACLE = "fixed-tab-beside-obstacle";

    /**
     * Text effects on body text (Enterprise CR-001 item 70, docx4j CR-083 phase 5): a run's {@code docx4j:text-effect}
     * id is put on its text areas, and a painter set per render with {@code FOUserAgent.setTextEffectPainter} is called
     * under and over each such area with its glyphs as placed ({@link TextEffectKeys}); what it returns, an SVG
     * document, is drawn as an artifact, and where it says it drew the glyphs the text is drawn invisibly (PDF text
     * rendering mode 3). In Word mode a run's {@code docx4j:effect-room} (above and below, in points) is room its line
     * gives it, each run's own reach, the line taking the most (fop/CR-043).
     */
    public static final String TEXT_EFFECTS = "text-effects";

    /**
     * A shape centred on, or aligned to, the margin under a header or footer that runs past it (docx4j CR-083 phase
     * 4b): {@code docx4j:margin-y="top|center|bottom"} on an {@code fo:block-container} with
     * {@code absolute-position="fixed"} names the edge of the margin box its written place was aligned to, and the
     * place moves with that edge of the body as laid out under the measured header and footer
     * ({@code measured-region-extents}), by half of each for {@code center}, as Word places it (fop/CR-045).
     */
    public static final String MARGIN_Y = "margin-y";

    /**
     * A GSUB feature delta on SVG text: {@code fox:gsub-features} ({@code -liga}, {@code -liga +clig}, the syntax of
     * {@link #GSUB_FEATURES}) on an SVG {@code text}, {@code tspan} or any ancestor, the nearest that carries it
     * winning and an empty value meaning none, applies to the text it holds where that text is in a FOP font. So
     * WordArt can turn ligatures off where Word draws none. A renderer with this capability also publishes the right
     * letters for SVG text after a ligature, which it did not before (the reorder pass's fix, shipped with this
     * hook in one change). The delta reaches the PDF and PostScript output; the Java2D and AFP font wrappers drop it,
     * on FO text too (fop/CR-047).
     */
    public static final String SVG_GSUB_FEATURES = "svg-gsub-features";

    /**
     * A wrapped shape in a measured header or footer ({@code measured-region-extents}): {@code fox:wrap} on an
     * absolutely positioned or fixed {@code fo:block-container} in {@code fo:static-content} moves the body's edge
     * past the shape's band, grown by {@code fox:wrap-distances}, where the band reaches the edge the region's text
     * sets; the region keeps its text's extent, so the text stays where it is. Not counted: a band below the edge, a
     * square one leaving room beside it in the body, a container in a table cell or with {@code docx4j:margin-y}.
     * A shape placed against the margin ({@link #MARGIN_Y}) keeps to the text's edges. Without this capability,
     * {@code fox:wrap} in static content marks the page-sequence as holding obstacles and moves nothing
     * (fop/CR-048).
     */
    public static final String REGION_WRAPPED_SHAPES = "region-wrapped-shapes";

    /**
     * A word processor's wrapped drawing laid as Word lays it: {@code docx4j:anchored-band="word"} on an absolutely
     * positioned or fixed {@code fo:block-container} with {@code fox:wrap} (top and bottom, or square) marks it. Its
     * band is placed once, an anchored one from where its holder lies before the band applies, and drawn there
     * whatever its paragraph's place after; every line it meets goes below it, or beside it for square wrap, the
     * page's first line and the paragraphs before the anchor's too; a paragraph's drawings are placed in turn, in the
     * FO's order. {@code docx4j:top-clamp="<length>"} on an anchored one, its stated effect extent above the box,
     * moves it down until its top less that length is at the body's top as laid out. Ignored in a table cell.
     * Without this capability the marker is unread and the band is CR-024's, frames' rules included (fop/CR-050).
     */
    public static final String ANCHORED_DRAWING_BAND = "anchored-drawing-band";

    /**
     * Word's WordPerfect justification, in Word mode ({@link #WORD_LAYOUT}): {@code docx4j:wp-justification} on
     * {@code fo:root}, a length ({@code "18.72pt"}) or a percentage of the line's width ({@code "4%"}), is the
     * allowance by which a justified line's natural width, its next word included, may exceed the width available
     * and the word still be kept; there is then no other cap on compressing its spaces and no comparison with the
     * shorter line's stretch. Such a line is squeezed, its word spaces by up to a quarter of a space and its letters,
     * through their letter spacing, the rest; it reports no overflow. For a document with
     * {@code w:compat/w:wpJustification} below compatibility mode 15. Without this capability the attribute is unread
     * (fop/CR-071, Enterprise CR-001 &#xa7;6.6 item 104).
     */
    public static final String WP_JUSTIFICATION = "wp-justification";

    /**
     * Word's rule for a row kept together ({@code w:cantSplit}) taller than the page, in Word mode
     * ({@link #WORD_LAYOUT}): {@code docx4j:kept-row-overflow="true"} on {@code fo:root}, written below compatibility
     * mode 15, has such a row set whole on a fresh page and run past the page's foot and edge, losing what lies beyond
     * as Word does, where the property {@code docx4j.convert.out.fo.wordLayout.contentLoss} is {@code word}, the
     * default; with {@code keep} the row is divided and its content kept. Either way a WARN event says which
     * ({@code BlockLevelEventProducer.wordContentLost} or {@code wordContentKept}). Without this capability the
     * attribute is unread and the row divides (fop/CR-075).
     */
    public static final String KEPT_ROW_OVERFLOW = "kept-row-overflow";

    /**
     * Word's rule for a page's last line above a footnote area, in Word mode ({@link #WORD_LAYOUT}):
     * {@code docx4j:footnote-line-leading="true"} on {@code fo:root}, written from compatibility mode 15, has a page
     * that places footnotes fit its last body line by its whole height, the leading below its text counted, as Word
     * does from mode 15; below it Word, and the renderer without the attribute, fit the line by its text. Without this
     * capability the attribute is unread (fop/CR-078, Enterprise CR-001 &#xa7;6.6 item 111).
     */
    public static final String FOOTNOTE_LINE_LEADING = "footnote-line-leading";

    /**
     * Word's markup page, whatever the layout mode: {@code docx4j:paint-transform="k tx ty"} on
     * {@code fo:simple-page-master} has each of its pages' content painted under Word's matrix
     * {@code k 0 0 k tx ty cm} (pt, PDF's lower-left origin) on the same paper, as Word prints a document with markup
     * and a live comment; {@code docx4j:markup-pane="x y width height"} (pt, page units before the transform, from the
     * page's top left) is filled grey 0.949 first, under everything on the page. The layout is unchanged. Painted by
     * the intermediate-format renderer, so PDF and the intermediate format carry it; the AWT viewer and print renderer
     * ignore it. Without this capability both attributes are unread (fop/CR-082, docx4j CR-100 D5 and D9).
     */
    public static final String PAGE_PAINT_TRANSFORM = "page-paint-transform";

    /**
     * Where each id was drawn: {@code FOUserAgent.setAnchorListener(Consumer<Map<String, Object>>)} is told, while
     * pages are rendered to PDF or the intermediate format, each id's first area, on the first page that has it: its
     * page's index and sequence, its x, and for an inline (a comment's anchor marker, an empty {@code fo:wrapper} with
     * the id) its line's top and bottom, for a block its own, in points on the page before the page's paint
     * transform ({@code org.apache.fop.docx4j.AnchorKeys}). A marker that also carries
     * {@code docx4j:anchor="true"} adds nothing to its line's height. Without this capability nothing is told
     * (fop/CR-082, docx4j CR-100 D8).
     */
    public static final String ANCHOR_POSITIONS = "anchor-positions";

    /**
     * Per-page overlays: an {@code fo:static-content} named {@code docx4j-overlay-<page index>} (the page's index in
     * the document, from 0), in the page-sequence that holds that page and mapped to no region, is laid out on that
     * page as it is finished, at the page's origin and its width, and drawn after the page's regions, inside its
     * paint transform; its fixed containers are placed on the page in page units. The body's layout is unchanged. In a
     * tagged PDF it is an artifact unless it states a role. One that names no page of its sequence, and a wrapped
     * container in one, are warned of. Without this capability such a static content is refused as mapped to no region
     * (fop/CR-082, docx4j CR-100 D8).
     */
    public static final String PAGE_OVERLAYS = "page-overlays";

    /**
     * Word for Mac's paint grid, whatever the layout mode: {@code docx4j:paint-grid="0.24pt"} on
     * {@code fo:simple-page-master} has each of its pages painted on a grid of that unit in content space, before the
     * page's paint transform, from the page's top left: a run's font size to the nearest unit, half up (a sub- or
     * superscript's, on a shifted baseline, kept), each glyph kept where the layout put it, each text area's baseline
     * to the nearest unit, and rules, borders and fills with their edges and thicknesses on it (a thickness at least
     * one unit). Line starts, other x positions, images and the layout are unchanged, and so is anything under a
     * scale or rotation. Painted by the intermediate-format renderer, so PDF, PostScript and the intermediate format
     * carry it. Without this capability the attribute is unread (fop/CR-085, docx4j CR-100's Mac target).
     */
    public static final String PAINT_GRID = "paint-grid";

    /**
     * Word mode: in static content, the lines of an {@code fo:block} that follow a child holding an absolutely
     * positioned {@code fo:block-container} marked {@code fox:wrap="square"} (with {@code fox:wrap-sides} and
     * {@code fox:wrap-distances}, as in the body) are narrowed while they cross its band, the text on the side the
     * rule names ({@code both} as {@code largest}), as Word lays a header's or footer's paragraph beside a wrap-around
     * frame.
     * A container that states no width is as wide, for the wrap, as its laid-out lines. The band is measured from the
     * top of the lines after the holder, the room from the reference area's start edge. Without this capability the
     * lines run under the container (fop/CR-087, docx4j CR-099 phase 6, fs06).
     */
    public static final String STATIC_CONTENT_WRAP = "static-content-wrap";

    /**
     * The anchor listener ({@code anchor-positions}) told of a block's lines: an {@code fo:block} with an id and
     * {@code docx4j:anchor="lines"} is reported once for each of its own line areas, on every page and in every column
     * it is drawn in, as {@code AnchorKeys.KIND_LINE}, with the line's column, region, index in the block and the
     * block's part on that page (its spaces as laid out included). In static content such a block's lines, and the
     * anchors on them, are reported on every page the region is painted on. A line holding an {@code fo:inline} marked
     * {@code docx4j:change="n"}, or a line of an {@code fo:block} so marked, is reported once for each change on it as
     * {@code AnchorKeys.KIND_CHANGE_LINE}, wherever it is drawn, and an empty marked block's place, so that a consumer
     * draws Word's change bars with no marker in the text. Without this capability these attributes are unread and each
     * id reported once (fop/CR-088, docx4j CR-100 phase 7, change bars).
     */
    public static final String ANCHOR_LINES = "anchor-lines";

    /**
     * Word's decoration rules: {@code docx4j:decoration-rules="font"} on {@code fo:root} has underlines and
     * line-throughs drawn from the font as Word draws them (an underline's top at the post table's underline position,
     * a line-through's at OS/2's strikeout position, each as thick as the font says; on a page with a paint grid the
     * tops on the nearest unit and the thicknesses whole units), and {@code docx4j:text-decoration-style="double"} on
     * an {@code fo:inline} draws them double, as Word draws moved text, from the single rule. Without this capability
     * both attributes are unread (fop/CR-088, docx4j CR-100 phase 7).
     */
    public static final String DECORATION_RULES = "decoration-rules";

    /**
     * Word mode: {@code docx4j:leader-grid} on {@code fo:root}, a length (the device's dot, 0.24pt at 300 dpi or 0.12pt
     * at 600) or "none", has a leader's characters step on that grid by their advance at their size on it, both
     * rounded half up, and its run begin on a whole multiple of its step from the page's left edge; "none" steps by
     * the advance at the stated size, as Word for Mac does. And under {@code paint-grid} a double border's lines and
     * gap are each whole units. Without this capability the attribute is unread and leaders step on Word's 1/300 inch
     * from the stated size (fop/CR-089).
     */
    public static final String LEADER_GRID = "leader-grid";

    /**
     * Word mode: where a font's metrics implement {@code org.apache.fop.fonts.ExactAdvances}, a justified line's spaces
     * are compressed to take another word if and only if they need no more than the cap by the font's exact advances,
     * as Word decides it; elsewhere on the whole millipoints the line was laid out with, as before (fop/CR-090).
     */
    public static final String EXACT_ADVANCES = "exact-advances";

    /**
     * {@code docx4j:keep-on-page} on an absolute container marked {@code docx4j:anchored-band="word"}: "body" moves a
     * drawing placed from its paragraph up to end on the body's foot where its foot would pass it, each drawing on its
     * own, and sends it to the next page with its paragraph only where its band there clears the column and the
     * paragraph's first line falls in it, as Word's mode 15; "paper" moves it up to end on the paper's foot only where
     * it would pass the paper, and otherwise leaves it where it is, as modes 12 and 14. Without this capability the
     * attribute is unread: such a band crossing the foot sends the paragraph to the next page, and one wholly past
     * the foot is drawn where it lands (fop/CR-100, CR-096 phase 1).
     */
    public static final String OBSTACLE_KEEP_ON_PAGE = "obstacle-keep-on-page";

    /**
     * Word mode: in a header's or footer's static content, a square-wrapped picture or shape marked
     * {@code docx4j:anchored-band="word"} narrows the lines of every paragraph of its region whose text crosses its
     * band, not only its holder's, in one segment or two, as Word lays a header's or footer's text round a wrapped
     * drawing. A line with no room beside the band, or whose first word fits no segment, is set below it; each segment
     * aligns its own text; tab stops are measured from the margin, those under the band skipped; a band above its
     * holder narrows the lines before the holder too, and stays where it was placed, from where its holder lay without
     * it; and the region's measured extent grows with the wrapped lines. Under this capability docx4j may write the
     * marker on an absolute {@code fo:block-container} with {@code fox:wrap="square"}, {@code fox:wrap-sides} and
     * {@code fox:wrap-distances}, in its zero-height holder at its paragraph's start, as {@code static-content-wrap}'s
     * frames are written; or on a page-anchored ({@code absolute-position="fixed"}) one in a header, not a footer, its
     * {@code top}, {@code left}, {@code width} and {@code height} stated in absolute lengths. A marked container in a
     * table cell of the header or footer keeps {@code static-content-wrap}'s lines. Nothing else gates it: the marker
     * is the opt-in, and released docx4j writes none in static content. A renderer without this capability lays a
     * marked absolute container as {@code static-content-wrap}'s, its holder's own lines alone narrowed, and runs the
     * lines under a fixed one. FOP's own mode is unchanged (fop/CR-103, CR-096 phase 2).
     */
    public static final String REGION_LINES_WRAP = "region-lines-wrap";

    private static final Set<String> CAPABILITIES;

    static {
        Set<String> caps = new LinkedHashSet<String>();
        caps.add(PAIR_TABLE);
        caps.add(LEADER_PLACEMENT);
        caps.add(INLINE_ACCESS);
        caps.add(GLYF_EMPTY_GLYPH);
        caps.add(GSUB_FEATURES);
        caps.add(LOOKUP_FALLBACK);
        caps.add(KERNING_FLAG);
        caps.add(SHARED_GLYPH_TOUNICODE);
        caps.add(RULE_STYLE_INT);
        caps.add(LETTER_SPACE_WIDTH);
        caps.add(PAGE_NUMBER_ZERO);
        caps.add(CONTINUATION_DISPLAY_ALIGN);
        caps.add(TO_UNICODE_MAP);
        caps.add(ASCENDER_DESCENDER);
        caps.add(PAGE_MASTER_BY_CONTENT);
        caps.add(PAGE_NUMBER_RESTART);
        caps.add(MEASURED_REGION_EXTENTS);
        caps.add(SIDE_FLOAT_EDGES);
        caps.add(SIMULATE_STYLE_PER_FACE);
        caps.add(CLEAR_AFTER_SIDE_FLOAT);
        caps.add(FLOAT_OFFSET);
        caps.add(FLOAT_OVERFLOW_BELOW);
        caps.add(ROW_FIRST_PART_ROOM);
        caps.add(COLUMN_WIDTHS);
        caps.add(COLUMN_BALANCING);
        caps.add(OBSTACLES_IN_THE_LINE);
        caps.add(SVG_EMBEDDED_RESOURCES_ONLY);
        caps.add(WORD_LAYOUT);
        caps.add(WIDE_BLOCK_BELOW_FLOAT);
        caps.add(FLOAT_TABLE_SPLIT);
        caps.add(FIRST_LINE_INDENT_AFTER_BLOCK);
        caps.add(BOX_X_FROM_COLUMN);
        caps.add(BOX_TOP_SPACE);
        caps.add(TAB_PAST_CELL);
        caps.add(LINE_SEGMENTS);
        caps.add(FIXED_TAB_BESIDE_OBSTACLE);
        caps.add(TEXT_EFFECTS);
        caps.add(MARGIN_Y);
        caps.add(SVG_GSUB_FEATURES);
        caps.add(REGION_WRAPPED_SHAPES);
        caps.add(ANCHORED_DRAWING_BAND);
        caps.add(WP_JUSTIFICATION);
        caps.add(KEPT_ROW_OVERFLOW);
        caps.add(FOOTNOTE_LINE_LEADING);
        caps.add(PAGE_PAINT_TRANSFORM);
        caps.add(ANCHOR_POSITIONS);
        caps.add(PAGE_OVERLAYS);
        caps.add(PAINT_GRID);
        caps.add(STATIC_CONTENT_WRAP);
        caps.add(ANCHOR_LINES);
        caps.add(DECORATION_RULES);
        caps.add(LEADER_GRID);
        caps.add(EXACT_ADVANCES);
        caps.add(OBSTACLE_KEEP_ON_PAGE);
        caps.add(REGION_LINES_WRAP);
        CAPABILITIES = Collections.unmodifiableSet(caps);
    }

    private Docx4jFop() {
    }

    /**
     * The renderer's version, e.g. {@code 2.12-docx4j.1}, from the jar manifest, or
     * {@code 2.12-docx4j.development} when the classes are not loaded from the built jar.
     * @return the version string
     */
    public static String version() {
        Package p = Docx4jFop.class.getPackage();
        String v = (p == null) ? null : p.getImplementationVersion();
        return (v == null) ? APACHE_FOP_LINE + "-docx4j.development" : v;
    }

    /**
     * The names of the hooks this renderer carries.
     * @return an unmodifiable set of capability names
     */
    public static Set<String> capabilities() {
        return CAPABILITIES;
    }

    /**
     * Whether this renderer carries the named hook.
     * @param capability a capability name
     * @return true if present
     */
    public static boolean has(String capability) {
        return CAPABILITIES.contains(capability);
    }
}
