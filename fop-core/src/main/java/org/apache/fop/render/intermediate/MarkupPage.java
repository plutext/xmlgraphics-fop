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
 * Apache FOP 2.12: hook page-paint-transform, Word's markup page, read from a page master's docx4j:paint-transform
 * and docx4j:markup-pane (fop/CR-082). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;

import org.apache.xmlgraphics.util.QName;

import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * Hook {@code page-paint-transform} (fop/CR-082, docx4j CR-100 D5 and D9): Word, printing with markup and a live
 * comment, paints each page's content under {@code k 0 0 k tx ty cm} on the same paper, and draws a grey pane beside
 * it. A page master carries the two as {@code docx4j:paint-transform="k tx ty"} (Word's matrix, pt, PDF's lower-left
 * origin) and {@code docx4j:markup-pane="x y width height"} (pt, page units before the transform, from the page's top
 * left); {@link IFRenderer} paints the page's content in one group under the first, the second filled first inside it.
 */
public final class MarkupPage {

    /** Word's matrix "k tx ty", on a page master and so on its pages' viewports. */
    public static final QName PAINT_TRANSFORM = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.PAINT_TRANSFORM);
    /** Word's markup pane "x y width height", on a page master and so on its pages' viewports. */
    public static final QName MARKUP_PANE = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.MARKUP_PANE);
    /** Word's pane, grey 0.949 (CR-100 &#xa7;3.5). */
    public static final Color PANE_COLOR = new Color(242, 242, 242);

    private MarkupPage() {
    }

    /**
     * Word's matrix as the intermediate format's transform for a page: millipoints, y down from the page's top. A
     * point at y from the top lies, under Word's matrix, at k*y + (H - k*H - ty) from the top.
     * @param value the attribute's value, "k tx ty"
     * @param pageHeight the page's height in millipoints
     * @return the transform, or null where the value is not three finite numbers with k above 0
     */
    public static AffineTransform paintTransform(String value, int pageHeight) {
        double[] v = numbers(value, 3);
        if (v == null || !(v[0] > 0)) {
            return null;
        }
        double k = v[0];
        return new AffineTransform(k, 0, 0, k, v[1] * 1000, pageHeight - k * pageHeight - v[2] * 1000);
    }

    /**
     * The pane's rectangle in millipoints, page units.
     * @param value the attribute's value, "x y width height"
     * @return the rectangle, or null where the value is not four finite numbers with a width and height above 0
     */
    public static Rectangle pane(String value) {
        double[] v = numbers(value, 4);
        if (v == null || !(v[2] > 0) || !(v[3] > 0)) {
            return null;
        }
        return new Rectangle((int) Math.round(v[0] * 1000), (int) Math.round(v[1] * 1000),
                (int) Math.round(v[2] * 1000), (int) Math.round(v[3] * 1000));
    }

    private static double[] numbers(String value, int count) {
        if (value == null) {
            return null;
        }
        String[] parts = value.trim().split("\\s+");
        if (parts.length != count) {
            return null;
        }
        double[] numbers = new double[count];
        for (int i = 0; i < count; i++) {
            try {
                numbers[i] = Double.parseDouble(parts[i]);
            } catch (NumberFormatException e) {
                return null;
            }
            if (Double.isNaN(numbers[i]) || Double.isInfinite(numbers[i])
                    || Math.abs(numbers[i]) > 1e6) {
                return null;
            }
        }
        return numbers;
    }
}
