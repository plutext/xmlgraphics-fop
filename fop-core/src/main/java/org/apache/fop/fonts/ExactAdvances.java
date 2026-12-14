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
 * Apache FOP 2.12: hook exact-advances (fop/CR-090). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.fonts;

/**
 * Hook exact-advances (fop/CR-090): font metrics that know their glyphs' advances unrounded. A font's
 * {@link FontMetrics#getWidth(int, int)} is whole millipoints, so a line's width as laid out carries each glyph's
 * rounding; Word decides whether a justified line's spaces may be compressed to take another word on the font's
 * exact advances (docx4j-76's round justcap: 120 cases, Windows at 300 and 600 dpi and the Mac alike). Word mode
 * corrects a line's width by each glyph's rounding where its font implements this.
 */
public interface ExactAdvances {

    /**
     * The glyph's advance at this size, unrounded.
     * @param i the glyph, as {@link FontMetrics#getWidth(int, int)} takes it
     * @param size the font size, millipoints
     * @return the advance, millipoints; NaN where it is not known
     */
    double getExactWidth(int i, int size);
}
