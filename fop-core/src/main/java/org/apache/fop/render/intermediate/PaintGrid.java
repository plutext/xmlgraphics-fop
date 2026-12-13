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
 * Apache FOP 2.12: hook paint-grid, Word for Mac's paint grid, read from a page master's docx4j:paint-grid
 * (fop/CR-085). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.geom.AffineTransform;

import org.apache.xmlgraphics.util.QName;

import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * Hook {@code paint-grid} (fop/CR-085): Word for Mac paints on a grid of 1/300 inch (0.24pt) in content space, before
 * any page transform: a run's font size is rounded to the nearest unit, half up, each line's baseline to the nearest
 * unit, and rules, borders and fills are painted with their edges on it and their thicknesses truncated to it; line
 * starts, glyph origins within a line and images are not. A page master carries the unit as
 * {@code docx4j:paint-grid="0.24pt"}; {@link IFRenderer} paints the master's pages on it. The layout is unchanged.
 *
 * <p>{@code docx4j:paint-grid="0.24pt sizes"} puts the sizes alone on the grid, each glyph kept where it was painted,
 * and leaves baselines, rules, borders and fills as they are: Word for Windows rounds its sizes to the grid too, but
 * not its baselines (docx4j-76's reading of 25 Word 365 PDFs; CR-085 &#xa7;7).</p>
 *
 * <p>The grid's origin is the page's top left, the intermediate format's. Word for Mac's own page sizes lie on the
 * grid (an A4 page is 595.2 by 841.92pt), so its top-left and bottom-left grids coincide.</p>
 */
public final class PaintGrid {

    /** The grid's unit, on a page master and so on its pages' viewports. */
    public static final QName ATTRIBUTE = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.PAINT_GRID);

    /** The largest unit read, 72pt. */
    private static final int MAX_UNIT = 72000;

    /** How far a transform's matrix may lie from a translation's and still be taken for one. */
    private static final double EPSILON = 1e-9;

    /** How far below a whole number of units a thickness may lie and still be taken for it, in units. */
    private static final double THICKNESS_TOLERANCE = 0.01;

    /** The value's second word for sizes alone. */
    public static final String SIZES = "sizes";

    private final int unit;
    private final boolean sizesOnly;

    private PaintGrid(int unit, boolean sizesOnly) {
        this.unit = unit;
        this.sizesOnly = sizesOnly;
    }

    /**
     * The grid an attribute's value names.
     * @param value a length in points, "0.24pt" or "0.24", and for sizes alone the word "sizes" after it
     * @return the grid, or null where the value is not a length from 0.001pt to 72pt, with "sizes" or nothing after it
     */
    public static PaintGrid valueOf(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        boolean sizesOnly = false;
        if (v.endsWith(SIZES) && v.length() > SIZES.length()
                && Character.isWhitespace(v.charAt(v.length() - SIZES.length() - 1))) {
            sizesOnly = true;
            v = v.substring(0, v.length() - SIZES.length()).trim();
        }
        if (v.endsWith("pt")) {
            v = v.substring(0, v.length() - 2).trim();
        }
        double points;
        try {
            points = Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return null;
        }
        if (Double.isNaN(points) || Double.isInfinite(points)) {
            return null;
        }
        long mpt = Math.round(points * 1000);
        if (mpt < 1 || mpt > MAX_UNIT) {
            return null;
        }
        return new PaintGrid((int) mpt, sizesOnly);
    }

    /** @return the unit in millipoints */
    public int getUnit() {
        return unit;
    }

    /** @return true where the sizes alone go on the grid: not baselines, rules, borders or fills */
    public boolean isSizesOnly() {
        return sizesOnly;
    }

    /**
     * A font size on the grid: the nearest whole number of units, half up, and at least one.
     * @param size the size in millipoints
     * @return the size painted, in millipoints
     */
    public int size(int size) {
        if (size <= 0) {
            return size;
        }
        long n = (long) Math.floor(size / (double) unit + 0.5);
        return (int) (Math.max(1, n) * unit);
    }

    /**
     * A thickness on the grid: the whole number of units it holds, and at least one where there is any. Word truncates
     * a border's width to the grid, where it rounds a size: a 3pt border, 12.5 units, inks 12 (Enterprise CR-001,
     * batch 49, on Word 365's goldens); a 0.5pt one is 0.48pt on Word for Mac's (CR-085 &#xa7;2). A width a hundredth
     * of a unit short of a whole number is taken for it, so that a width already on the grid stays there.
     * @param thickness the thickness in millipoints
     * @return the thickness painted, in millipoints
     */
    public int thickness(double thickness) {
        if (!(thickness > 0)) {
            return 0;
        }
        long n = (long) Math.floor(thickness / unit + THICKNESS_TOLERANCE);
        return (int) (Math.max(1, n) * unit);
    }

    /**
     * A coordinate of content space on the grid: the nearest unit, half up.
     * @param v the coordinate in millipoints
     * @return the coordinate on the grid
     */
    public double snap(double v) {
        return Math.floor(v / unit + 0.5) * unit;
    }

    /**
     * Whether a transform from the current coordinates to content space only moves them. The grid is applied only
     * there: Word does not put scaled text on it, and rotated text is not measured.
     * @param t the transform
     * @return true where it is a translation
     */
    public static boolean isTranslation(AffineTransform t) {
        return Math.abs(t.getScaleX() - 1) < EPSILON && Math.abs(t.getScaleY() - 1) < EPSILON
                && Math.abs(t.getShearX()) < EPSILON && Math.abs(t.getShearY()) < EPSILON;
    }
}
