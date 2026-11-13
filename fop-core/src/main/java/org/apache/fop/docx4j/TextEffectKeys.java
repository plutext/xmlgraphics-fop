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
 * Apache FOP 2.12: the keys of the text-effect painter's maps (fop/CR-043). See README.md, "Changes from Apache
 * FOP 2.11". */

/* $Id$ */

package org.apache.fop.docx4j;

/**
 * The keys of the maps the text-effect painter is given and returns (capability {@code text-effects}, fop/CR-043).
 * The painter is a {@code BiFunction<String, Map<String, Object>, Map<String, Object>>} set per render with
 * {@code FOUserAgent.setTextEffectPainter}: JDK types only, so that a consumer sets it by reflection and still loads
 * against Apache FOP. A consumer copies these strings rather than referencing this class.
 *
 * <p>It is called once for each group of a run's text on a line in one font: the consecutive text areas of a line with
 * one {@code docx4j:text-effect} id and one font, across the inlines inside the run (its chunks) and the tabs and
 * spaces between them; a font fallback starts a group of its own. An id names one run: a consumer gives each run its
 * own, on the run's outer inline (fop/CR-043 §10). It is called with the id and a map: once before the group's text is
 * drawn ({@link #PHASE_UNDER}, after its first area's background) and once after its last area's text
 * ({@link #PHASE_OVER}). Lengths are in points; positions and rectangles are relative to the group's start on its
 * baseline, y down.</p>
 */
public final class TextEffectKeys {

    /** String: {@link #PHASE_UNDER} or {@link #PHASE_OVER}. */
    public static final String PHASE = "phase";
    /** The call before the group's text. */
    public static final String PHASE_UNDER = "under";
    /** The call after the group's text. */
    public static final String PHASE_OVER = "over";
    /** int[]: the font file's glyph id of each glyph drawn; null for a face whose ids are not the file's (a single-byte
     *  or Type 1 face). */
    public static final String GLYPHS = "glyphs";
    /** double[]: each glyph's origin across, in points from the group's start, as the fork places it (character
     *  widths, letter spacing, word spacing on adjustable spaces, kerning and other position adjustments). */
    public static final String X = "x";
    /** double[]: each glyph's origin down, in points from the group's baseline, y down. */
    public static final String Y = "y";
    /** String: the text drawn, a hyphen at a hyphenated line's end included, in the visual order drawn. */
    public static final String TEXT = "text";
    /** java.net.URI: the face's embedded font file; absent where the face has none. */
    public static final String FONT_URI = "font-uri";
    /** String: the face's full name. */
    public static final String FONT_NAME = "font-name";
    /** Double: the font size in points. */
    public static final String FONT_SIZE = "font-size";
    /** Boolean: the bold is simulated (stroked at 1/35 em), the face not being bold (fop/CR-021). */
    public static final String BOLD_SIMULATED = "bold-simulated";
    /** Double: the shear of a simulated italic, 0 or 0.3333 (fop/CR-021). */
    public static final String ITALIC_SHEAR = "italic-shear";
    /** java.awt.Color: the text's colour. */
    public static final String COLOR = "color";
    /** Boolean: the text is right to left (its bidi level odd). */
    public static final String RTL = "rtl";
    /** java.awt.geom.Rectangle2D: the group's frame: across, from its first area's start to its last area's end; down,
     *  the run's box (in Word mode the run's ascent and descent as the Word line measures them, its pitch split by its
     *  ascent share; otherwise the font's ascender and descender). */
    public static final String FRAME = "frame";
    /** Double: the width of the space FOP suppressed after the group at its line's break, in points, 0 where none;
     *  Word's frame includes it, which {@link #FRAME} does not. */
    public static final String TRAILING_SPACE = "trailing-space";
    /** double[][]: each of the group's text areas across, {start, width} in points; FOP draws a decoration over
     *  each. */
    public static final String TEXT_SPANS = "text-spans";
    /** double[]: {centre, thickness} of the underline FOP draws, in points from the baseline, y down; absent where
     *  the text has none. */
    public static final String UNDERLINE = "underline";
    /** java.awt.Color: the underline's colour. */
    public static final String UNDERLINE_COLOR = "underline-color";
    /** double[]: {centre, thickness} of the overline, as {@link #UNDERLINE}. */
    public static final String OVERLINE = "overline";
    /** java.awt.Color: the overline's colour. */
    public static final String OVERLINE_COLOR = "overline-color";
    /** double[]: {centre, thickness} of the line-through, as {@link #UNDERLINE}. */
    public static final String LINE_THROUGH = "line-through";
    /** java.awt.Color: the line-through's colour. */
    public static final String LINE_THROUGH_COLOR = "line-through-color";

    /** Returned, org.w3c.dom.Document: an SVG document to draw, as an artifact. */
    public static final String SVG = "svg";
    /** Returned, java.awt.geom.Rectangle2D: where to draw {@link #SVG}, in points, relative to the group's start on
     *  its baseline. */
    public static final String RECT = "rect";
    /** Returned on the under call, Boolean: the painter draws the glyphs, so the fork draws the group's text
     *  invisibly. */
    public static final String GLYPHS_DRAWN = "glyphs-drawn";
    /** Returned on the under call, Boolean: the painter draws the group's decorations, so the fork draws none. */
    public static final String DECORATIONS_DRAWN = "decorations-drawn";

    private TextEffectKeys() {
    }
}
