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

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.apache.fop.area.inline.FilledArea;
import org.apache.fop.area.inline.Space;
import org.apache.fop.fo.Constants;
import org.apache.fop.layoutmgr.LeafPosition;
import org.apache.fop.layoutmgr.inline.LineLayoutManager.LineBreakPosition;
import org.apache.fop.text.linebreak.LineBreakUtils;

/**
 * The hooks docx4j reads reflectively (CR-020 phase 1): each is named in
 * {@link Docx4jFop#capabilities()} and behaves as its contract says.
 */
public class Docx4jHooksTestCase {

    @Test
    public void testCapabilityNames() {
        assertTrue(Docx4jFop.has(Docx4jFop.PAIR_TABLE));
        assertTrue(Docx4jFop.has(Docx4jFop.LEADER_PLACEMENT));
        assertTrue(Docx4jFop.has(Docx4jFop.INLINE_ACCESS));
        assertTrue(Docx4jFop.has(Docx4jFop.GLYF_EMPTY_GLYPH));
        assertTrue(Docx4jFop.has(Docx4jFop.GSUB_FEATURES));
        assertTrue(Docx4jFop.has(Docx4jFop.LOOKUP_FALLBACK));
        assertTrue(Docx4jFop.has(Docx4jFop.KERNING_FLAG));
        assertTrue(Docx4jFop.has(Docx4jFop.SHARED_GLYPH_TOUNICODE));
        assertTrue(Docx4jFop.has(Docx4jFop.RULE_STYLE_INT));
        assertTrue(Docx4jFop.has(Docx4jFop.LETTER_SPACE_WIDTH));
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_NUMBER_ZERO));
        assertTrue(Docx4jFop.has(Docx4jFop.CONTINUATION_DISPLAY_ALIGN));
        assertTrue(Docx4jFop.has(Docx4jFop.TO_UNICODE_MAP));
        assertTrue(Docx4jFop.has(Docx4jFop.ASCENDER_DESCENDER));
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_MASTER_BY_CONTENT));
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_NUMBER_RESTART));
        assertTrue(Docx4jFop.has(Docx4jFop.MEASURED_REGION_EXTENTS));
        assertTrue(Docx4jFop.has(Docx4jFop.SIDE_FLOAT_EDGES));
        assertTrue(Docx4jFop.has(Docx4jFop.SIMULATE_STYLE_PER_FACE));
        assertTrue(Docx4jFop.has(Docx4jFop.FLOAT_OFFSET));
        assertTrue(Docx4jFop.has(Docx4jFop.FLOAT_OVERFLOW_BELOW));
        assertTrue(Docx4jFop.has(Docx4jFop.ROW_FIRST_PART_ROOM));
        assertTrue(Docx4jFop.has(Docx4jFop.COLUMN_WIDTHS));
        assertTrue(Docx4jFop.has(Docx4jFop.COLUMN_BALANCING));
        assertTrue(Docx4jFop.has(Docx4jFop.OBSTACLES_IN_THE_LINE));
        assertTrue(Docx4jFop.has(Docx4jFop.SVG_EMBEDDED_RESOURCES_ONLY));
        assertTrue(Docx4jFop.has(Docx4jFop.WORD_LAYOUT));
        assertTrue(Docx4jFop.has(Docx4jFop.WIDE_BLOCK_BELOW_FLOAT));
        assertTrue(Docx4jFop.has(Docx4jFop.BOX_X_FROM_COLUMN));
        assertTrue(Docx4jFop.has(Docx4jFop.BOX_TOP_SPACE));
        assertTrue(Docx4jFop.has(Docx4jFop.TAB_PAST_CELL));
        assertTrue(Docx4jFop.has(Docx4jFop.LINE_SEGMENTS));
        assertTrue(Docx4jFop.has(Docx4jFop.FIXED_TAB_BESIDE_OBSTACLE));
        assertTrue(Docx4jFop.has(Docx4jFop.TEXT_EFFECTS));
        assertTrue(Docx4jFop.has(Docx4jFop.MARGIN_Y));
        assertTrue(Docx4jFop.has(Docx4jFop.SVG_GSUB_FEATURES));
        assertTrue(Docx4jFop.has(Docx4jFop.REGION_WRAPPED_SHAPES));
        assertTrue(Docx4jFop.has(Docx4jFop.ANCHORED_DRAWING_BAND));
        assertTrue(Docx4jFop.has(Docx4jFop.WP_JUSTIFICATION));
        assertTrue(Docx4jFop.has(Docx4jFop.KEPT_ROW_OVERFLOW));
        assertTrue(Docx4jFop.has(Docx4jFop.FOOTNOTE_LINE_LEADING));
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_PAINT_TRANSFORM));
        assertTrue(Docx4jFop.has(Docx4jFop.ANCHOR_POSITIONS));
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_OVERLAYS));
        assertTrue(Docx4jFop.has(Docx4jFop.PAINT_GRID));
        assertTrue(Docx4jFop.has(Docx4jFop.STATIC_CONTENT_WRAP));
        assertTrue(Docx4jFop.has(Docx4jFop.ANCHOR_LINES));
        assertTrue(Docx4jFop.has(Docx4jFop.DECORATION_RULES));
        assertTrue(Docx4jFop.has(Docx4jFop.LEADER_GRID));
        assertTrue(Docx4jFop.has(Docx4jFop.EXACT_ADVANCES));
        assertTrue(Docx4jFop.has(Docx4jFop.OBSTACLE_KEEP_ON_PAGE));
        assertTrue(Docx4jFop.has(Docx4jFop.REGION_LINES_WRAP));
        assertEquals(55, Docx4jFop.capabilities().size());
    }

    @Test
    public void testRuleStyleFromEnumValue() {
        org.apache.fop.area.inline.Leader rule = new org.apache.fop.area.inline.Leader();
        rule.setRuleStyle(Constants.EN_DOTTED);
        assertEquals(Constants.EN_DOTTED, rule.getRuleStyle().getEnumValue());
        rule.setRuleStyle(Constants.EN_SOLID);
        assertEquals(Constants.EN_SOLID, rule.getRuleStyle().getEnumValue());
    }

    @Test
    public void testPairTableOverride() {
        int hy = LineBreakUtils.LINE_BREAK_PROPERTY_HY;
        int nu = LineBreakUtils.LINE_BREAK_PROPERTY_NU;
        byte was = LineBreakUtils.getLineBreakPairProperty(hy, nu);
        assertEquals("HY x NU is an indirect break in the table as shipped", LineBreakUtils.INDIRECT_BREAK, was);
        try {
            assertEquals(was, LineBreakUtils.setLineBreakPairProperty(hy, nu, LineBreakUtils.DIRECT_BREAK));
            assertEquals(LineBreakUtils.DIRECT_BREAK, LineBreakUtils.getLineBreakPairProperty(hy, nu));
        } finally {
            LineBreakUtils.setLineBreakPairProperty(hy, nu, was);
        }
        assertEquals(was, LineBreakUtils.getLineBreakPairProperty(hy, nu));
    }

    @Test
    public void testPairTableOverrideRejectsBadArguments() {
        try {
            LineBreakUtils.setLineBreakPairProperty(0, 1, LineBreakUtils.DIRECT_BREAK);
            fail("property 0 is outside the table");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            LineBreakUtils.setLineBreakPairProperty(1, 1, (byte) 9);
            fail("9 is not a break class");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void testFilledAreaUnit() {
        FilledArea run = new FilledArea();
        Space unit = new Space();
        unit.setIPD(100);
        run.addChildArea(unit);
        run.setUnitWidth(100);
        run.setIPD(550);
        assertEquals(5, run.getChildAreas().size());
        assertEquals(1, run.getUnitAreas().size());
        assertSame(unit, run.getUnitAreas().get(0));
    }

    @Test
    public void testLeafPosSetter() {
        LeafPosition p = new LeafPosition(null, 3);
        p.setLeafPos(7);
        assertEquals(7, p.getLeafPos());
    }

    @Test
    public void testLineBreakPositionGetters() {
        LineBreakPosition p = new LineBreakPosition(null, 1, 2, 3, 4, 5, 6, 0.5, 0.25, 7, 8, 9, 10, 11, 12, 13);
        assertEquals(1, p.getParIndex());
        assertEquals(2, p.getStartIndex());
        assertEquals(3, p.getLeafPos());
        assertEquals(4, p.getAvailableShrink());
        assertEquals(5, p.getAvailableStretch());
        assertEquals(6, p.getDifference());
        assertEquals(0.5, p.getIpdAdjust(), 0);
        assertEquals(0.25, p.getDAdjust(), 0);
        assertEquals(7, p.getStartIndent());
        assertEquals(8, p.getEndIndent());
        assertEquals(9, p.getLineHeight());
        assertEquals(10, p.getLineWidth());
        assertEquals(11, p.getSpaceBefore());
        assertEquals(12, p.getSpaceAfter());
        assertEquals(13, p.getBaseline());
    }
}
