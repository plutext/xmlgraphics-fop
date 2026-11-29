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
 * Apache FOP 2.12: a mark-to-ligature anchor is looked up only among the ligature's own components (fop/CR-062).
 * See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.complexscripts.fonts;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * A mark-to-ligature subtable (GPOS lookup type 5) whose ligatures have different numbers of components.
 *
 * <p>The subtable's anchor matrix holds, for each ligature, one row of anchors per component of that ligature. The
 * lookup asks for a component counted back from the mark, bounded by the most components any ligature in the subtable
 * has, and read the ligature's row at that index: for a ligature with fewer components the index lay past its rows,
 * and the text's layout ended with an {@code ArrayIndexOutOfBoundsException} (docx4j CR-089 round 4's AF: corpus
 * 18c599f08e, an embedded Arabic font). fop/CR-062.</p>
 */
public class MarkToLigatureComponentsTestCase {

    private static final int MARK = 10;
    private static final int LONG_LIGATURE = 20;
    private static final int SHORT_LIGATURE = 21;

    private final GlyphPositioningTable.Anchor anchor = new GlyphPositioningTable.Anchor(100, 200);

    /** A subtable of two ligatures: the first of three components, the second of two; one mark class. */
    private GlyphSubtable subtable() {
        GlyphPositioningTable.MarkAnchor[] marks = {new GlyphPositioningTable.MarkAnchor(0, anchor)};
        GlyphPositioningTable.Anchor[][][] ligatures = {
            {{anchor}, {anchor}, {anchor}},
            {{anchor}, {anchor}}
        };
        List entries = Arrays.asList(new Object[] {
            GlyphCoverageTable.createCoverageTable(Arrays.asList(new Integer[] {LONG_LIGATURE, SHORT_LIGATURE})),
            1, 3, marks, ligatures});
        return GlyphPositioningTable.createSubtable(GlyphPositioningTable.GPOS_LOOKUP_TYPE_MARK_TO_LIGATURE, "lu0", 0,
                0, 1, Arrays.asList(new Integer[] {MARK}), entries);
    }

    private GlyphPositioningTable.Anchor ligatureAnchor(int ligature, int component) throws Exception {
        GlyphSubtable st = subtable();
        Method m = st.getClass().getMethod("getLigatureAnchor", int.class, int.class, int.class, int.class);
        m.setAccessible(true);
        return (GlyphPositioningTable.Anchor) m.invoke(st, ligature, 3, component, 0);
    }

    /** The shorter ligature's last component has its anchor. */
    @Test
    public void aComponentOfTheShorterLigature() throws Exception {
        assertSame(anchor, ligatureAnchor(SHORT_LIGATURE, 1));
    }

    /** A component past the shorter ligature's own, though within the longest's, has no anchor. */
    @Test
    public void aComponentPastTheShorterLigature() throws Exception {
        assertNull(ligatureAnchor(SHORT_LIGATURE, 2));
    }

    /** The longer ligature's third component keeps its anchor. */
    @Test
    public void theLongerLigatureKeepsItsThirdComponent() throws Exception {
        assertNotNull(ligatureAnchor(LONG_LIGATURE, 2));
    }
}
