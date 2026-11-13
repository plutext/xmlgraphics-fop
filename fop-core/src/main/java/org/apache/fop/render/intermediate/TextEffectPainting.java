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
 * Apache FOP 2.12: hook text-effects, a text area described to the text-effect painter, and the invisible text the
 * painters draw where it drew the glyphs (fop/CR-043). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.xmlgraphics.util.QName;

import org.apache.fop.area.Trait;
import org.apache.fop.area.inline.TextArea;
import org.apache.fop.docx4j.TextEffectKeys;
import org.apache.fop.fonts.CustomFont;
import org.apache.fop.fonts.Font;
import org.apache.fop.fonts.FontTriplet;
import org.apache.fop.fonts.MultiByteFont;
import org.apache.fop.fonts.SingleByteEncoding;
import org.apache.fop.fonts.Typeface;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.util.CharUtilities;

/**
 * Hook {@code text-effects} (fop/CR-043): what the text-effect painter is told of a text area, and the flag by which
 * the renderer has a painter draw a text invisibly. See {@link TextEffectKeys} for the painter's maps.
 */
public final class TextEffectPainting {

    /** A run's text-effect id on its text area. */
    public static final QName TEXT_EFFECT = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.TEXT_EFFECT);
    /** Word mode's box for the run, "ascent descent" in millipoints, on its text area. */
    public static final QName SPAN_BOX = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.SPAN_BOX);
    /** The width of the space suppressed after a text area at its line's break, millipoints, on the area. */
    public static final QName TRAILING_SPACE = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.TRAILING_SPACE);
    /** In the painter's context while a text is drawn invisibly, and on the intermediate format's text element. */
    public static final QName INVISIBLE = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.INVISIBLE);
    /** The context's foreign attributes while a text is drawn invisibly. */
    static final Map<QName, String> INVISIBLE_ATTRIBUTES = Collections.singletonMap(INVISIBLE, "true");

    private TextEffectPainting() {
    }

    /**
     * Whether the text now drawn is to be drawn invisibly, a text-effect painter having drawn its glyphs. A painter
     * draws it in PDF's text rendering mode 3, or not at all where it has no such mode.
     * @param context the painter's context
     * @return true to draw the text invisibly
     */
    public static boolean isInvisible(IFContext context) {
        return context != null && "true".equals(context.getForeignAttribute(INVISIBLE));
    }

    /** One text area of a group: its text as the painter draws it, and where it starts from the group's first. */
    static final class Part {
        final TextArea area;
        final String text;
        final int[][] dp;
        final int dx;
        final int dy;

        /**
         * @param area the text area
         * @param text its text as drawn (soft hyphens as the painter draws them)
         * @param dp its position adjustments, indexed by the text's char index, or null
         * @param dx its text's start from the group's, millipoints
         * @param dy its baseline from the group's, millipoints, y down
         */
        Part(TextArea area, String text, int[][] dp, int dx, int dy) {
            this.area = area;
            this.text = text;
            this.dp = dp;
            this.dx = dx;
            this.dy = dy;
        }
    }

    /**
     * Describes a group of a run's text areas on a line, in one font, as the painters place its glyphs: the same
     * advances as {@code PDFPainter.drawTextWithDX} and {@code drawTextWithDP} and {@code Java2DPainter.drawText}
     * (the character's width, the letter spacing on every glyph, the word spacing on an adjustable space, a position
     * adjustment's placement and advance), relative to the group's start on its baseline, in points, y down.
     *
     * @param parts the group's text areas, the first the group's start
     * @param tf the face (a lazy font unwrapped)
     * @param font the font at its size
     * @param triplet the font triplet (for the simulated style)
     * @param color the text's colour
     * @return the map the painter is given, without its phase
     */
    static Map<String, Object> describe(List<Part> parts, Typeface tf, Font font, FontTriplet triplet,
            Color color) {
        int n = 0;
        StringBuilder all = new StringBuilder();
        for (Part part : parts) {
            n += part.text.length();
            all.append(part.text);
        }
        MultiByteFont mbf = tf instanceof MultiByteFont ? (MultiByteFont) tf : null;
        int[] glyphs = new int[n];
        double[] xs = new double[n];
        double[] ys = new double[n];
        double[][] spans = new double[parts.size()][];
        int count = 0;
        for (int p = 0; p < parts.size(); p++) {
            Part part = parts.get(p);
            String text = part.text;
            int[][] dp = part.dp;
            int letterSpacing = part.area.getTextLetterSpaceAdjust();
            int wordSpacing = part.area.getTextWordSpaceAdjust();
            spans[p] = new double[] {part.dx / 1000d, part.area.getIPD() / 1000d};
            double penX = part.dx;
            double penY = 0;
            for (int i = 0; i < text.length(); i++) {
                int cp = text.charAt(i);
                if (CharUtilities.containsSurrogatePairAt(text, i)) {
                    cp = Character.toCodePoint((char) cp, text.charAt(++i));
                }
                // a fixed-width space the font lacks is drawn as a space, at the fixed width (PDFPainter)
                boolean fixedMissing = !font.hasCodePoint(cp) && CharUtilities.isFixedWidthSpace(cp);
                int[] pa = dp != null && i < dp.length ? dp[i] : null;
                glyphs[count] = mbf == null ? 0 : glyphId(mbf, fixedMissing ? CharUtilities.SPACE : cp);
                xs[count] = (penX + (pa != null ? pa[0] : 0)) / 1000d;
                ys[count] = (part.dy - (penY + (pa != null ? pa[1] : 0))) / 1000d;
                count++;
                double advance = font.getCharWidth(cp) + letterSpacing;
                if (!fixedMissing && wordSpacing != 0 && CharUtilities.isAdjustableSpace(cp)) {
                    advance += wordSpacing;
                }
                if (pa != null) {
                    advance += pa[2];
                    penY += pa[3];
                }
                penX += advance;
            }
        }
        TextArea first = parts.get(0).area;
        Part lastPart = parts.get(parts.size() - 1);
        Map<String, Object> run = new HashMap<String, Object>();
        run.put(TextEffectKeys.GLYPHS, mbf == null ? null : Arrays.copyOf(glyphs, count));
        run.put(TextEffectKeys.X, Arrays.copyOf(xs, count));
        run.put(TextEffectKeys.Y, Arrays.copyOf(ys, count));
        run.put(TextEffectKeys.TEXT, all.toString());
        if (tf instanceof CustomFont) {
            URI uri = ((CustomFont) tf).getEmbedFileURI();
            if (uri != null) {
                run.put(TextEffectKeys.FONT_URI, uri);
            }
        }
        run.put(TextEffectKeys.FONT_NAME, tf.getFullName());
        int size = font.getFontSize();
        run.put(TextEffectKeys.FONT_SIZE, size / 1000d);
        boolean bold = false;
        double shear = 0;
        if (tf instanceof CustomFont && ((CustomFont) tf).getSimulateStyle() && triplet != null) {
            CustomFont face = (CustomFont) tf;
            bold = triplet.getWeight() == 700 && face.getWeight() < 700;
            shear = "italic".equals(triplet.getStyle()) && face.getItalicAngle() == 0 ? 0.3333 : 0;
        }
        run.put(TextEffectKeys.BOLD_SIMULATED, bold);
        run.put(TextEffectKeys.ITALIC_SHEAR, shear);
        if (color != null) {
            run.put(TextEffectKeys.COLOR, color);
        }
        run.put(TextEffectKeys.RTL, first.getBidiLevel() > 0 && (first.getBidiLevel() & 1) == 1);
        int ascent = first.getBaselineOffset();
        int descent = first.getBPD() - ascent;
        String box = first.getForeignAttributeValue(SPAN_BOX);
        if (box != null) {
            String[] b = box.trim().split("\\s+");
            try {
                ascent = Integer.parseInt(b[0]);
                descent = Integer.parseInt(b[1]);
            } catch (RuntimeException e) {
                // keep the area's own box
            }
        }
        run.put(TextEffectKeys.FRAME, new Rectangle2D.Double(0, -ascent / 1000d,
                (lastPart.dx + lastPart.area.getIPD()) / 1000d, (ascent + descent) / 1000d));
        run.put(TextEffectKeys.TEXT_SPANS, spans);
        String trailing = lastPart.area.getForeignAttributeValue(TRAILING_SPACE);
        double trailingSpace = 0;
        if (trailing != null) {
            try {
                trailingSpace = Integer.parseInt(trailing.trim()) / 1000d;
            } catch (NumberFormatException e) {
                // none
            }
        }
        run.put(TextEffectKeys.TRAILING_SPACE, trailingSpace);
        // the decorations as AbstractPathOrientedRenderer.renderTextDecoration draws them
        double descender = tf.getDescender(size) / 1000d;
        double capHeight = tf.getCapHeight(size) / 1000d;
        double thickness = -descender / 8 / 1000;
        if (first.hasUnderline()) {
            run.put(TextEffectKeys.UNDERLINE, new double[] {-descender / 2 / 1000, thickness});
            putColor(run, TextEffectKeys.UNDERLINE_COLOR, first.getTrait(Trait.UNDERLINE_COLOR));
        }
        if (first.hasOverline()) {
            run.put(TextEffectKeys.OVERLINE, new double[] {-1.1 * capHeight / 1000, thickness});
            putColor(run, TextEffectKeys.OVERLINE_COLOR, first.getTrait(Trait.OVERLINE_COLOR));
        }
        if (first.hasLineThrough()) {
            run.put(TextEffectKeys.LINE_THROUGH, new double[] {-0.45 * capHeight / 1000, thickness});
            putColor(run, TextEffectKeys.LINE_THROUGH_COLOR, first.getTrait(Trait.LINETHROUGH_COLOR));
        }
        return run;
    }

    private static void putColor(Map<String, Object> run, String key, Object color) {
        if (color instanceof Color) {
            run.put(key, color);
        }
    }

    /** The font file's glyph id for a code point, as {@code MultiByteFont.mapCodePoint} finds it, without the
     *  subset's renumbering (which is what the PDF painter writes). */
    private static int glyphId(MultiByteFont mbf, int cp) {
        int gid = mbf.findGlyphIndex(cp);
        if (gid == SingleByteEncoding.NOT_FOUND_CODE_POINT) {
            gid = mbf.findGlyphIndex(Typeface.NOT_FOUND);
            if (gid == SingleByteEncoding.NOT_FOUND_CODE_POINT) {
                gid = 0;
            }
        }
        return gid;
    }
}
