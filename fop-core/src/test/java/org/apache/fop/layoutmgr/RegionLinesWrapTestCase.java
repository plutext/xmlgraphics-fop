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
 * Apache FOP 2.12: tests of a header's lines laid in its wrap context's bands, against Word's, and of a band reaching
 * above its holder, settled by a first collection and drawn where it was settled, and of a page-anchored shape in a
 * header, its band read from its FO and settled before the lines, and of FOP's own mode laying each of these as without
 * the marker (fop/CR-103). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.fo.pagination.SideRegion;
import org.apache.fop.fo.pagination.StaticContent;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-103 increment 2.3 (§4.6, §4.7): in Word mode, a header holding a container marked
 * {@code docx4j:anchored-band="word"} is a wrap context, and the container's band narrows the lines of every paragraph
 * of the header it meets, not only its holder's: in visual lines of one segment, or two on either side of a band
 * mid-column; a line with no room, or whose first word fits no segment, below the band; an empty line asking 18pt;
 * the tab stops from the margin; each segment aligning its own text; the header's extent its lines as laid, so that the
 * body follows.
 *
 * <p>The cases are Word's probes as plain XSL: floats0's group 6 (fz49, fz50), floats1's fz112 and fz140, and round
 * regionwrap1's P1 (fz321, fz322) and P10 (fz327 to fz329), Word for Mac, with Windows agreeing on floats0 and floats1
 * (CR-103 §2.1). Their page: A4, margins of 72pt, the header 35.4pt from the top (Word's 708 twips), the column 72 to
 * 523.3. Word's text is Aptos 12pt single, a 14.64pt line with its baseline 11.16pt down (fz49: 46.56 from a top at
 * 35.4); here Courier 12pt at that line, so a line's breaks differ from Word's but its top, baseline, start and centre
 * are Word's, and each is asserted against Word's PDF within 0.5pt. Word's first line in a header beside a band is
 * 0.24pt taller than the rest (Mac and Windows alike), which this line doesn't model; it is within the 0.5pt.</p>
 *
 * <p>The check mode of the running height is on in every test and finds nothing. Each test but the guards fails with
 * the line driver off ({@link WrapContext#LINES_PROPERTY}), where the bands are placed and narrow nothing, as in
 * 2.2.</p>
 *
 * <p>Increment 2.4 (§4.8, §4.15): a band reaching above its holder, its top less its distance before above the holder's
 * top, narrows the lines before the holder too, as Word's (floats0's fz51, floats1's fz139), the region collected
 * twice; it stays where the first collection placed it though its own wrap moves its holder down (I), and the container
 * is drawn there, the header's measured extent and CR-048's bands reading that place. Each 2.4 test but its guards
 * fails with one collection ({@link WrapContext#PASSES_PROPERTY} {@code one}), as in 2.3; every 2.3 test lays out in
 * one collection either way.</p>
 *
 * <p>Increment 2.4b (§1.2, decision 12; round regionwrap1's P9): a page-anchored shape in a header, a marked fixed
 * container, wraps the header's text exactly as a paragraph-anchored one at the same place (fz323 against fz324), the
 * lines before its holder too, in one collection; one in a footer, and an unmarked one, leave the lines under them.
 * Each 2.4b test but its guards fails with the fixed shapes left out ({@link WrapContext#FIXED_PROPERTY}
 * {@code off}), as before 2.4b.</p>
 *
 * <p>Increment 2.5 (§4.13, §7's guards): in FOP's own mode no context is made, and a marked header, its band at its
 * holder's top, above it or page-anchored, is laid out and drawn as without the marker.</p>
 */
public class RegionLinesWrapTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** the check mode on for each test */
    @Before
    public void checkOn() {
        System.setProperty(WrapContext.CHECK_PROPERTY, "true");
    }

    /** and off after it, for the tests that follow in this JVM */
    @After
    public void checkOff() {
        System.clearProperty(WrapContext.CHECK_PROPERTY);
    }

    /** Word's tolerance against these probes, in points */
    private static final double TOLERANCE = 0.5;

    /** the column's start edge and the header's top on the page, in points */
    private static final double LEFT = 72;
    private static final double TOP = 35.4;

    /** the column's centre, and the two segments' centres beside a picture from 222 to 373.3 (fz140, fz327-fz329) */
    private static final double COLUMN_CENTRE = 297.65;
    private static final double LEFT_SEGMENT_CENTRE = 142.5;
    private static final double RIGHT_SEGMENT_CENTRE = 452.8;

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    /** Aptos 12pt single's line, as docx4j writes it, in Courier */
    private static final String WORD = "font-family=\"Courier\" font-size=\"12pt\" line-height=\"14.64pt\""
            + " docx4j:line-box=\"14.64pt\" docx4j:baseline=\"11.16pt\" docx4j:line-rule=\"auto\"";

    /** fz320's stops: a centre stop at the column's centre, a right stop at its end, both from the margin */
    private static final String STOPS = "docx4j:tabs=\"4513:center:none;9026:right:none\" docx4j:tab-default=\"720\""
            + " docx4j:tab-ind=\"0:0:.\"";

    private static final String TAB = "<fo:leader docx4j:tab=\"1\" leader-length=\"0pt\" leader-pattern=\"space\"/>";

    private static final String FOX = "The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so that"
            + " this paragraph runs on past the end of its first line and onto a second, which gives the pitch of its"
            + " lines.";

    /**
     * docx4j's holder of no height, its paragraph's first child, holding a square container 40pt high from the
     * holder's top, marked unless {@code marked} is false.
     * @param left the container's left in the column, in points
     * @param width its width
     * @param distances its distances before, after, start and end
     */
    private static String holder(double left, double width, String distances, String sides, boolean marked) {
        return holder(0, left, width, 40, distances, sides, marked);
    }

    private static String holder(double top, double left, double width, double height, String distances,
            String sides, boolean marked) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"" + top + "pt\" left=\"" + left + "pt\""
                + " width=\"" + width + "pt\" height=\"" + height + "pt\" fox:wrap=\"square\" fox:wrap-sides=\""
                + sides + "\" fox:wrap-distances=\"" + distances + "\""
                + (marked ? " docx4j:anchored-band=\"word\"" : "")
                + "><fo:block font-size=\"1pt\"/></fo:block-container></fo:block-container>";
    }

    /** a square shape on both sides with Word's 9pt left and right (the probes' distL and distR of 114300 EMU) */
    private static String shape(double left, double width) {
        return holder(left, width, "0pt 0pt 9pt 9pt", "both", true);
    }

    private static String para(String align, String content) {
        return "<fo:block " + WORD + " text-align=\"" + align + "\">" + content + "</fo:block>";
    }

    private static String tabbed(int n, String holder) {
        return "<fo:block " + WORD + " " + STOPS + " text-align=\"start\">" + holder + "L" + n + TAB + "Centre " + n
                + TAB + "R" + n + "</fo:block>";
    }

    /** Word's page: A4, margins of 72pt, the header 35.4pt from the top and measured, the body from 72pt or below it */
    private static String page(String header) {
        return page(header, "");
    }

    /** Word's page, the region-body given further properties: margins narrowing it, for CR-048's bands */
    private static String page(String header, String body) {
        return "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\""
                + " page-width=\"595.3pt\" page-height=\"841.9pt\" margin-top=\"35.4pt\" margin-bottom=\"35.4pt\""
                + " margin-left=\"72pt\" margin-right=\"72pt\"><fo:region-body margin-top=\"36.6pt\""
                + " margin-bottom=\"36.6pt\"" + (body.length() > 0 ? " " + body : "") + "/>"
                + "<fo:region-before extent=\"10pt\" fox:extent=\"measured\"/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:static-content flow-name=\"xsl-region-before\">" + header + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block " + WORD + ">Body.</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    // ---- floats0 group 6 and floats1: the band's lines ----

    /**
     * fz49: a shape 100 by 40 at the column's start, held by the first of four centred one-line paragraphs. Word sets
     * the first three beside it, each centred in the room right of 181 (the shape's right plus 9), the holder's
     * paragraph and the two after it alike (R1, R3), and the fourth, whose text is below the shape's foot, centred on
     * the column (R2).
     */
    @Test
    public void fz49TheBandNarrowsEveryParagraphItMeets() throws Exception {
        String header = para("center", shape(0, 100) + "Header line 1");
        for (int i = 2; i <= 4; i++) {
            header += para("center", "Header line " + i);
        }
        List<Line> lines = header(header);
        double[] wordBaselines = {46.56, 61.44, 76.08, 90.72};
        double[] wordCentres = {352.15, 352.15, 352.15, COLUMN_CENTRE};
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            Line line = lines.get(i);
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], line.baseline);
            assertEquals(1, line.runs.size());
            assertNear("line " + (i + 1) + " centred as Word's", wordCentres[i], line.runs.get(0).centre());
        }
    }

    /**
     * fz50: the shape 445 wide, 9pt from the text on every side, leaves no room beside it: Word sets every line below
     * its band's foot, the first line's top at 84.4 (35.4 + 40 + 9), its baseline 95.8 (R4).
     */
    @Test
    public void fz50NoRoomSetsTheLinesBelowTheBand() throws Exception {
        String header = para("center", holder(0, 445, "9pt 9pt 9pt 9pt", "both", true) + "Header line 1");
        for (int i = 2; i <= 4; i++) {
            header += para("center", "Header line " + i);
        }
        List<Line> lines = header(header);
        double[] wordBaselines = {95.76, 110.40, 125.04, 139.68};
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], lines.get(i).baseline);
            assertNear("centred on the column", COLUMN_CENTRE, lines.get(i).runs.get(0).centre());
        }
        assertNear("the first line's top at the band's foot", 84.4, lines.get(0).top);
    }

    /**
     * fz112: a shape 300 wide at the column's start leaves 142.3pt right of 381. The holder's line is set there; the
     * next paragraph is one word wider than the room, and Word sets it below the band's foot, from the margin (R5: the
     * drop alone); the paragraphs after it follow below.
     */
    @Test
    public void fz112AWordWiderThanTheRoomGoesBelowTheBand() throws Exception {
        String header = para("start", shape(0, 300) + "Header line 1")
                + para("start", "Headerwordheaderwordheaderwordheaderword")
                + para("start", "Header line 3") + para("start", "Header line 4");
        List<Line> lines = header(header);
        double[] wordStarts = {381.00, 72.00, 72.00, 72.00};
        double[] wordBaselines = {46.56, 86.64, 101.28, 115.92};
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s start", wordStarts[i], lines.get(i).runs.get(0).start);
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], lines.get(i).baseline);
        }
        assertNear("the dropped line's top at the band's foot", 75.4, lines.get(1).top);
    }

    /**
     * fz140: a picture 151.3 by 40 mid-column, 9pt from the text at each side, leaves 141pt each side of it. Word
     * sets the paragraph's lines in two segments, 72 to 213 and from 382.3, while they cross its band, three visual
     * lines, then at the full width (R8, J).
     */
    @Test
    public void fz140LinesInTwoSegments() throws Exception {
        List<Line> lines = header(para("start", shape(150, 151.3) + "Header. " + FOX + " " + FOX));
        double[] wordBaselines = {46.56, 61.44, 76.08, 90.72};
        for (int i = 0; i < 3; i++) {
            Line line = lines.get(i);
            assertNear("visual line " + (i + 1) + "'s baseline", wordBaselines[i], line.baseline);
            assertEquals("visual line " + (i + 1) + " in two segments", 2, line.runs.size());
            assertNear("its left segment's text from the margin", 72.0, line.runs.get(0).start);
            assertTrue("within the left segment", line.runs.get(0).end <= 213.0 + TOLERANCE);
            assertNear("its right segment's text from the picture's right plus 9", 382.3, line.runs.get(1).start);
            assertTrue("within the right segment", line.runs.get(1).end <= 523.3 + TOLERANCE);
        }
        Line below = lines.get(3);
        assertNear("below the picture", wordBaselines[3], below.baseline);
        assertEquals(1, below.runs.size());
        assertNear(72.0, below.runs.get(0).start);
        assertTrue("at the full width", below.runs.get(0).end > 382.3);
    }

    // ---- the line driver's own rules ----

    /**
     * The 18pt least room of an empty line (CR-103 §2.3, decision 10; D in the body, unmeasured in a header): a band
     * leaving 12pt at the column's end keeps beside it a one-letter line, which fits, and sets an empty paragraph
     * below it; leaving 20pt, the empty paragraph stays beside it.
     */
    @Test
    public void anEmptyLineAsks18pt() throws Exception {
        for (double room : new double[] {12, 20}) {
            // the shape from the margin, 9pt from the text at its end: the room is the column less its band
            double width = 451.3 - room - 9;
            List<Line> lines = header(para("start", holder(0, width, "0pt 0pt 0pt 9pt", "right", true) + "A")
                    + para("start", " ") + para("start", "Below."));
            assertNear("a word that fits the room is beside the band", 46.56, lines.get(0).baseline);
            assertNear(LEFT + width + 9, lines.get(0).runs.get(0).start);
            Line empty = lines.get(1);
            if (room < 18) {
                assertNear("with " + room + "pt of room, the empty line below the band", TOP + 40, empty.top);
            } else {
                assertNear("with " + room + "pt of room, the empty line beside the band", TOP + 14.64, empty.top);
            }
        }
    }

    /**
     * A line moved below a band carries the move into the breaker's own heights (CR-103 §4.6, review finding 11): a
     * shape across the column from 0 to 20pt and a second from 36pt, at the start and 200pt wide. The first line goes
     * below the first band, to 20pt, and crosses no other; the second line's top is then 34.64pt, so it crosses the
     * second band and is narrowed. Read as if the first line weren't moved, the second would lie at 14.64pt, beside
     * neither.
     */
    @Test
    public void aDroppedLinesMoveIsInTheNextLinesTop() throws Exception {
        String twoBands = holder(0, 0, 451.3, 20, "0pt 0pt 0pt 0pt", "both", true)
                + holder(36, 0, 200, 40, "0pt 0pt 0pt 9pt", "right", true);
        List<Line> lines = header(para("start", twoBands + FOX));
        assertNear("below the first band", TOP + 20, lines.get(0).top);
        assertNear("at the full width", LEFT, lines.get(0).runs.get(0).start);
        assertNear("the second line's top", TOP + 34.64, lines.get(1).top);
        assertNear("beside the second band", LEFT + 209, lines.get(1).runs.get(0).start);
    }

    /**
     * The header's extent is its lines as laid, the band's drops and extra lines included, and the body follows
     * (R10, fz49's body after its fourth line, at 94.0): fz112's header ends at 119.32, its fourth line's foot, where
     * its four lines without the band's would end at 93.96.
     */
    @Test
    public void theHeaderGrowsWithItsWrappedLinesAndTheBodyFollows() throws Exception {
        String header = para("start", shape(0, 300) + "Header line 1")
                + para("start", "Headerwordheaderwordheaderwordheaderword")
                + para("start", "Header line 3") + para("start", "Header line 4");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double foot = lines.get(3).top + 14.64;
        assertNear("the header's last line's foot", 119.32, foot);
        assertNear("the header's extent", foot - TOP, regionRect(made.doc, "regionBefore")[3]);
        assertNear("the body from the header's foot", foot, regionRect(made.doc, "regionBody")[1]);
    }

    /**
     * A soft return in a visual line of two segments (CR-103 §4.6, phase B's rule, CR-024 §12.3, 2; unmeasured in a
     * header): the text after a {@code w:br}, written as docx4j writes it, goes on in the right segment of the same
     * visual line, as in the body, and the lines after it in their own visual lines' segments.
     */
    @Test
    public void aSoftReturnGoesOnInTheNextSegment() throws Exception {
        String br = "<fo:inline><fo:block line-height=\"0pt\" linefeed-treatment=\"preserve\""
                + " white-space-treatment=\"preserve\">&#10;</fo:block></fo:inline>";
        List<Line> lines = header(para("start", shape(150, 151.3) + "aaaaa aaaaa aaaaa" + br
                + "bbbbb bbbbb bbbbb bbbbb bbbbb bbbbb") + para("start", "After."));
        Line first = null;
        for (Line line : lines) {
            if (first == null && line.runs.size() > 0 && line.runs.get(0).text.startsWith("aaaaa")) {
                first = line;
            }
        }
        assertEquals("both sides of the break in the first visual line", 2, first.runs.size());
        assertNear(46.56, first.baseline);
        assertNear(72.0, first.runs.get(0).start);
        assertTrue(first.runs.get(1).text.startsWith("bbbbb"));
        assertNear("the break's text in the right segment", 382.3, first.runs.get(1).start);
        Line second = lines.get(lines.indexOf(first) + 1);
        assertNear(61.20, second.baseline);
        assertEquals("the rest of the paragraph in the next visual line's left segment", 1, second.runs.size());
        assertNear(72.0, second.runs.get(0).start);
        assertTrue(second.runs.get(0).end <= 213.0 + TOLERANCE);
        Line after = lines.get(lines.size() - 1);
        assertNear("the paragraph after, a line lower", 75.84, after.baseline);
        assertTrue("still beside the band: in its left segment", after.runs.get(0).end <= 213.0 + TOLERANCE);
    }

    /**
     * Two soft returns in a paragraph beside a band, in docx4j's form in a header (an empty block of 0pt line-height
     * preserving linefeeds inside the run's inline; corpus real 15_de-DE_tbl_1660 and 14_pl-PL_tbl_10905): a soft
     * return doesn't end the paragraph, and its lines after each break are narrowed while they cross the band as
     * those before it are, then at the full width below it. The lines after a break are the paragraph's own line
     * manager's, its next sequences, each from the foot of the lines before; the break's own block, which no frame
     * reaches, isn't reported by the check (2.2's corpus check found 191 such reports in fs115).
     */
    @Test
    public void aParagraphIsNarrowedThroughItsSoftReturns() throws Exception {
        String br = "<fo:inline><fo:block line-height=\"0pt\" linefeed-treatment=\"preserve\""
                + " white-space-treatment=\"preserve\"></fo:block></fo:inline>";
        List<Line> lines = header(para("start", shape(0, 100) + "First part" + br + "Second part" + br
                + "Third part third part third part third part third part third part third part")
                + para("start", "After."));
        assertEquals(5, lines.size());
        double[] baselines = {46.56, 61.20, 75.84, 90.48, 105.12};
        double[] starts = {181.0, 181.0, 181.0, LEFT, LEFT};
        for (int i = 0; i < 5; i++) {
            assertNear("line " + (i + 1) + "'s baseline", baselines[i], lines.get(i).baseline);
            assertNear("line " + (i + 1) + "'s start: beside the band to its foot at 75.4", starts[i],
                    lines.get(i).runs.get(0).start);
        }
        assertTrue("the second break's line narrowed to the room", lines.get(2).runs.get(0).end <= 523.3 + TOLERANCE);
        assertTrue("and the next at the full width", lines.get(3).runs.get(0).text.startsWith("third"));
    }

    // ---- round regionwrap1, P1: the tab stops beside a band ----

    /**
     * fz321: three tabbed lines beside a picture from the margin to 172. Word starts them at 181 and measures their
     * stops from the margin: "Centre" centred on fz320's centre stop (297.65) and "R" ending on its right stop (523.3),
     * as with no picture.
     */
    @Test
    public void fz321TheStopsAreTheMarginsBesideAPicture() throws Exception {
        List<Line> lines = header(tabbed(1, shape(0, 100)) + tabbed(2, "") + tabbed(3, ""));
        double[] wordBaselines = {46.60, 61.40, 76.10};
        for (int i = 0; i < 3; i++) {
            Line line = lines.get(i);
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], line.baseline);
            assertEquals(3, line.runs.size());
            assertNear("L from the picture's right plus 9", 181.00, line.runs.get(0).start);
            assertNear("Centre on the centre stop", 297.645, line.runs.get(1).centre());
            assertNear("R on the right stop", 523.30, line.runs.get(2).end);
        }
    }

    /**
     * fz322: the picture to 332, so the centre stop is under it and the lines start at 341. Word skips the centre stop:
     * "Centre 1" takes the right stop; "R1", whose tab reaches no stop left on the line, wraps to the next line, still
     * beside the picture, and goes to the right stop. Paragraph 2 likewise, its "R2" wrapping below the picture, where
     * the line is the column's and the tab reaches the centre stop from the margin.
     */
    @Test
    public void fz322AStopUnderThePictureIsSkippedAndATabWithNoneLeftWraps() throws Exception {
        List<Line> lines = header(tabbed(1, shape(0, 260)) + tabbed(2, "") + tabbed(3, ""));
        assertEquals(5, lines.size());
        double[] wordBaselines = {46.60, 61.40, 76.10, 90.70, 105.40};
        for (int i = 0; i < 5; i++) {
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], lines.get(i).baseline);
        }
        assertNear("L1 from 341", 341.00, lines.get(0).runs.get(0).start);
        assertNear("Centre 1 on the right stop", 523.29, lines.get(0).runs.get(1).end);
        assertEquals("R1 wrapped", 1, lines.get(1).runs.size());
        assertNear("R1 on the right stop", 523.30, lines.get(1).runs.get(0).end);
        assertNear("L2 from 341", 341.00, lines.get(2).runs.get(0).start);
        assertNear("Centre 2 on the right stop", 523.29, lines.get(2).runs.get(1).end);
        assertEquals("R2 wrapped below the picture", 1, lines.get(3).runs.size());
        assertNear("R2 on the centre stop, from the margin", 297.65, lines.get(3).runs.get(0).centre());
        assertNear("L3 at the margin", 72.00, lines.get(4).runs.get(0).start);
        assertNear(297.645, lines.get(4).runs.get(1).centre());
        assertNear(523.30, lines.get(4).runs.get(2).end);
    }

    // ---- round regionwrap1, P10: centred text in two segments ----

    /**
     * fz327: a long centred paragraph round fz140's picture. Word centres each segment's text in its segment (on 142.5
     * and 452.8), three visual lines, then centres the lines below the picture on the column.
     */
    @Test
    public void fz327EachSegmentCentresItsText() throws Exception {
        List<Line> lines = header(para("center", shape(150, 151.3) + "Header. " + FOX + " " + FOX));
        double[] wordBaselines = {46.60, 61.40, 76.10, 90.70};
        for (int i = 0; i < 3; i++) {
            Line line = lines.get(i);
            assertNear("visual line " + (i + 1) + "'s baseline", wordBaselines[i], line.baseline);
            assertEquals(2, line.runs.size());
            assertNear("the left segment's text centred in it", LEFT_SEGMENT_CENTRE, line.runs.get(0).centre());
            assertNear("the right segment's text centred in it", RIGHT_SEGMENT_CENTRE, line.runs.get(1).centre());
        }
        assertNear(wordBaselines[3], lines.get(3).baseline);
        assertEquals(1, lines.get(3).runs.size());
        assertNear("below the picture, on the column", COLUMN_CENTRE, lines.get(3).runs.get(0).centre());
    }

    /**
     * fz328: four short centred paragraphs. A visual line fills its segments in order: Word sets each of the first
     * three, which fits the left segment, there alone, centred in it (108.27 to 176.73), the right segment empty; the
     * fourth, below the picture, centred on the column.
     */
    @Test
    public void fz328AShortLineGoesInTheFirstSegmentAlone() throws Exception {
        String header = para("center", shape(150, 151.3) + "Header line 1");
        for (int i = 2; i <= 4; i++) {
            header += para("center", "Header line " + i);
        }
        List<Line> lines = header(header);
        double[] wordBaselines = {46.60, 61.40, 76.10, 90.70};
        double[] wordCentres = {LEFT_SEGMENT_CENTRE, LEFT_SEGMENT_CENTRE, LEFT_SEGMENT_CENTRE, COLUMN_CENTRE};
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], lines.get(i).baseline);
            assertEquals("line " + (i + 1) + " one piece", 1, lines.get(i).runs.size());
            assertNear("line " + (i + 1) + "'s centre", wordCentres[i], lines.get(i).runs.get(0).centre());
        }
    }

    /**
     * fz329: one centred paragraph of 14 words. Its words fill the left segment and then the right, each segment's
     * text centred in it (Word's second line: 89.51 to 195.46 and 434.52 to 471.08); in Courier it takes a visual line
     * more, its last word in the left segment alone.
     */
    @Test
    public void fz329WordsFillTheLeftSegmentThenTheRight() throws Exception {
        List<Line> lines = header(para("center", shape(150, 151.3)
                + "Header words one two three four five six seven eight nine ten eleven twelve."));
        double[] wordBaselines = {46.60, 61.40};
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            if (i < wordBaselines.length) {
                assertNear("visual line " + (i + 1) + "'s baseline", wordBaselines[i], line.baseline);
            }
            assertNear("the first segment's text centred in it", LEFT_SEGMENT_CENTRE, line.runs.get(0).centre());
            if (line.runs.size() > 1) {
                assertNear("the second segment's text centred in it", RIGHT_SEGMENT_CENTRE,
                        line.runs.get(1).centre());
            }
        }
        assertEquals("a full visual line first", 2, lines.get(0).runs.size());
        assertEquals("the last word in the first segment alone", 1, lines.get(lines.size() - 1).runs.size());
    }

    // ---- increment 2.4: a band above its holder (§4.8, §4.15) ----

    /**
     * fz51 (floats0): a shape 100 by 40 at the column's start, held by the third of four centred one-line paragraphs
     * and 20pt above its top, 9pt from the text at either side. Word sets all four lines beside it, each centred in the
     * room right of 181, those before the holder's paragraph too, and draws the shape at 44.70, the third paragraph's
     * top less 20 (Mac; Windows within 0.1pt).
     */
    @Test
    public void fz51TheBandReachesTheLinesBeforeItsHolder() throws Exception {
        String header = para("center", "Header line 1") + para("center", "Header line 2")
                + para("center", holder(-20, 0, 100, 40, "0pt 0pt 9pt 9pt", "both", true) + "Header line 3")
                + para("center", "Header line 4");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double[] wordBaselines = {46.56, 61.44, 76.08, 90.72};
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], lines.get(i).baseline);
            assertEquals(1, lines.get(i).runs.size());
            assertNear("line " + (i + 1) + " centred beside the shape as Word's", 352.15,
                    lines.get(i).runs.get(0).centre());
        }
        assertNear("the shape drawn where Word draws it", 44.70, drawnTops(made.doc).get(0));
        assertPasses(made, 2);
    }

    /**
     * fz139 (floats1): a picture 60 by 60 at the column's start, held by the third paragraph, H3, and 40pt above its
     * top, 9pt from the text at either side. Word places it from where H3 lies before the picture's own wrap moves it,
     * its top at 39.35 (H3's top then, 79.35, less 40), and sets every line its band meets beside it, from 141: H1,
     * H2's three lines, where two at the full width would have held it, and H3's line, which those moved down to 94.2,
     * still beside the picture's foot at 99.35; H4 below it at the margin. The picture doesn't follow H3 (I). Here H2
     * is shorter, so that in Courier it takes two lines at the full width and three beside the picture, as Word's does
     * in Aptos.
     */
    @Test
    public void fz139TheBandStaysWhereItWasPlacedThoughItsOwnWrapMovesItsHolder() throws Exception {
        String header = para("start", "H1 short.")
                + para("start", "H2 The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so that"
                        + " this paragraph runs on past the end.")
                + para("start", holder(-40, 0, 60, 60, "0pt 0pt 9pt 9pt", "both", true)
                        + "H3 The quick brown fox jumps over the lazy dog.")
                + para("start", "H4 The quick brown fox jumps over the lazy dog.");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double[] wordBaselines = {46.56, 61.44, 76.08, 90.72, 105.36, 120.00};
        double[] wordStarts = {141.00, 141.00, 141.00, 141.00, 141.00, 72.00};
        assertEquals(6, lines.size());
        for (int i = 0; i < 6; i++) {
            assertNear("line " + (i + 1) + "'s baseline", wordBaselines[i], lines.get(i).baseline);
            assertEquals(1, lines.get(i).runs.size());
            assertNear("line " + (i + 1) + "'s start", wordStarts[i], lines.get(i).runs.get(0).start);
        }
        assertTrue("H3 moved down by H2's third line", lines.get(4).runs.get(0).text.startsWith("H3"));
        assertNear("the picture drawn where Word draws it, not 40 above H3 as laid (53.96)", 39.35,
                drawnTops(made.doc).get(0));
        assertPasses(made, 2);
    }

    /**
     * A container 5pt below its holder's top with a distance before of 12pt: its band's top is 7pt above the holder's,
     * which a test on the container's top alone would miss (CR-103 §4.8). The paragraph before the holder's, whose
     * line's box reaches the holder's top, is set beside the band, as the holder's own line and the next are; the
     * fourth paragraph is below it. The container is drawn at its holder's top plus 5. (Not measured in Word: the
     * trigger's case.)
     */
    @Test
    public void aBandFiveBelowItsHolderWithTwelveBeforeReachesTheLineAbove() throws Exception {
        String header = para("start", "Header line 1")
                + para("start", holder(5, 0, 100, 20, "12pt 0pt 9pt 9pt", "both", true) + "Header line 2")
                + para("start", "Header line 3") + para("start", "Header line 4");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double[] starts = {181, 181, 181, LEFT};
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s baseline", 46.56 + i * 14.64, lines.get(i).baseline);
            assertNear("line " + (i + 1) + "'s start: beside the band from 7pt above the holder", starts[i],
                    lines.get(i).runs.get(0).start);
        }
        assertNear("the container 5pt below its holder", TOP + 14.64 + 5, drawnTops(made.doc).get(0));
        assertPasses(made, 2);
    }

    /**
     * A band reaching four paragraphs above its holder: a shape 50pt above the fifth paragraph, 40pt high, sets the
     * four paragraphs before its holder's beside it, none of whose lines is broken until the holder is met, and the
     * holder's own line and the sixth paragraph at the margin, below the band's foot. (Not measured in Word: fz51's
     * rule further up.)
     */
    @Test
    public void aNegativeTopReachesSeveralParagraphsBeforeItsHolder() throws Exception {
        String header = "";
        for (int i = 1; i <= 6; i++) {
            header += para("start", (i == 5 ? holder(-50, 0, 100, 40, "0pt 0pt 9pt 9pt", "both", true) : "")
                    + "Header line " + i);
        }
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        assertEquals(6, lines.size());
        for (int i = 0; i < 6; i++) {
            assertNear("line " + (i + 1) + "'s baseline", 46.56 + i * 14.64, lines.get(i).baseline);
            assertNear("line " + (i + 1) + "'s start", i < 4 ? 181 : LEFT, lines.get(i).runs.get(0).start);
        }
        assertNear("the shape 50 above its holder", TOP + 4 * 14.64 - 50, drawnTops(made.doc).get(0));
        assertPasses(made, 2);
    }

    /**
     * A band whose own wrap moves its holder stays (I): a shape 300 wide, 14pt above the second paragraph and 50 high,
     * leaves the first paragraph, one line at the full width, 142.3pt beside it, where it takes three lines; the holder
     * goes down two lines with them, and its own line is beside the band's foot. The band stays where the first
     * collection placed it, from the holder's top there: the third paragraph, at 58.56 in the region, is below its foot
     * (50.64) and at the margin, where a band that followed its holder (from 29.92 to 79.92) would narrow it; and the
     * shape is drawn at 36.04 on the page, not 14 above the holder as laid (65.32).
     */
    @Test
    public void aBandWhoseOwnWrapMovesItsHolderStays() throws Exception {
        String header = para("start", "The quick brown fox jumps over the lazy dog, and the lazy")
                + para("start", holder(-14, 0, 300, 50, "0pt 0pt 9pt 9pt", "both", true) + "Header line 2")
                + para("start", "Header line 3");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        assertEquals(5, lines.size());
        double[] starts = {381, 381, 381, 381, LEFT};
        for (int i = 0; i < 5; i++) {
            assertNear("line " + (i + 1) + "'s baseline", 46.56 + i * 14.64, lines.get(i).baseline);
            assertNear("line " + (i + 1) + "'s start", starts[i], lines.get(i).runs.get(0).start);
        }
        assertTrue(lines.get(3).runs.get(0).text.startsWith("Header line 2"));
        assertNear("the shape drawn where its band stayed", TOP + 14.64 - 14, drawnTops(made.doc).get(0));
        assertPasses(made, 2);
    }

    /**
     * The measured header's extent and CR-048's record of its shapes read the place the shape is drawn, not its
     * holder's (CR-103 §4.15): a shape 200 by 80 at the column's start, 30pt above the third paragraph, beside which
     * the first paragraph takes two lines; the body is 201.3 wide, so the shape leaves it no room beside it and its
     * band moves the body's edge (hook region-wrapped-shapes). The band stays from where the holder lay before the
     * first paragraph took its second line, its foot at 114.68 on the page, and the body begins there, below the
     * header's four lines (93.96); a shape drawn from its holder as laid would end at 129.32. (Not measured in Word:
     * the model's own check.)
     */
    @Test
    public void theMeasuredExtentAndRegionShapesReadTheDrawnPlace() throws Exception {
        String header = para("start", "The quick brown fox jumps over the lazy dog.") + para("start", "Header line 2")
                + para("start", holder(-30, 0, 200, 80, "0pt 0pt 9pt 9pt", "both", true) + "Header line 3");
        Made made = layOut(page(header, "margin-right=\"250pt\""), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + " beside the shape", 281, lines.get(i).runs.get(0).start);
        }
        assertNear("the header's extent its four lines", 4 * 14.64, regionRect(made.doc, "regionBefore")[3]);
        assertNear("the body from the band's foot as drawn", TOP - 0.72 + 80, regionRect(made.doc, "regionBody")[1]);
        assertNear("the shape drawn where its band stayed", TOP - 0.72, drawnTops(made.doc).get(0));
        assertPasses(made, 2);
    }

    /**
     * 28edf41599's shape: a holder that opens the region, its paragraph's first child in the region's first paragraph,
     * has no line before it, so its band, 20pt above it, takes one collection: its lines and the next paragraph's,
     * which its band meets, beside it, the third at the margin. (A guard: it holds with one collection or two.)
     */
    @Test
    public void aHolderOpeningTheRegionTakesOneCollection() throws Exception {
        String header = para("start", holder(-20, 0, 100, 40, "0pt 0pt 9pt 9pt", "both", true) + "Header line 1")
                + para("start", "Header line 2") + para("start", "Header line 3");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double[] starts = {181, 181, LEFT};
        for (int i = 0; i < 3; i++) {
            assertNear("line " + (i + 1) + "'s start", starts[i], lines.get(i).runs.get(0).start);
        }
        assertNear("the shape 20 above the region's top", TOP - 20, drawnTops(made.doc).get(0));
        assertPasses(made, 1);
    }

    /**
     * A band whose top is at or below its holder's, fz49's, takes one collection: no line before its holder can cross
     * it. (A guard.)
     */
    @Test
    public void aBandBelowItsHoldersTopTakesOneCollection() throws Exception {
        String header = para("start", "Header line 1") + para("start", shape(0, 100) + "Header line 2");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        assertNear("the line before the holder at the margin", LEFT, lines.get(0).runs.get(0).start);
        assertNear("the holder's line beside the shape", 181, lines.get(1).runs.get(0).start);
        assertPasses(made, 1);
    }

    /**
     * A marked container in a retrieved marker is placed as in one collection, from its holder's top in the second: the
     * marker's FO nodes are cloned again each time it is retrieved, so no band settled in the first collection could be
     * found again by its node. Here a shape 20pt above the second paragraph narrows the first to two lines, which move
     * the second paragraph and the retrieved paragraph after it down a line; the retrieved paragraph's shape, 300 wide
     * from its holder's top, is placed there, beside its own line alone, and none is left where the first collection
     * put it: the second paragraph's line, where it lay in the first collection, is beside the first shape only, from
     * 181. (Not measured in Word: docx4j writes no marker in a header.)
     */
    @Test
    public void aBandInARetrievedMarkerIsPlacedFromItsHolderInTheSecondCollection() throws Exception {
        String header = para("start", "The quick brown fox jumps over the lazy dog, and the lazy")
                + para("start", holder(-20, 0, 100, 40, "0pt 0pt 9pt 9pt", "both", true) + "Header line 2")
                + "<fo:retrieve-marker retrieve-class-name=\"h\"/>";
        String marker = para("start", holder(0, 0, 300, 20, "0pt 0pt 9pt 9pt", "both", true) + "Marker line");
        String fo = page(header).replace("<fo:block " + WORD + ">Body.</fo:block>", "<fo:block " + WORD + ">"
                + "<fo:marker marker-class-name=\"h\">" + marker + "</fo:marker>Body.</fo:block>");
        Made made = layOut(fo, true);
        List<Line> lines = lines(made.doc, "regionBefore");
        assertEquals(4, lines.size());
        double[] starts = {181, 181, 181, 381};
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s baseline", 46.56 + i * 14.64, lines.get(i).baseline);
            assertNear("line " + (i + 1) + "'s start", starts[i], lines.get(i).runs.get(0).start);
        }
        assertTrue(lines.get(3).runs.get(0).text.startsWith("Marker"));
        List<Double> drawn = drawnTops(made.doc);
        assertNear("the first shape where its band was settled", TOP + 14.64 - 20, drawn.get(0));
        assertNear("the retrieved shape from its holder as laid", TOP + 3 * 14.64, drawn.get(1));
        assertPasses(made, 2);
    }

    // ---- increment 2.4b: a page-anchored shape in a header (§1.2, decision 12) ----

    /** fz323's four paragraphs, each of two lines at the full width in Courier, H1 holding {@code holder} */
    private static String fz323Header(String holder) {
        return para("start", holder + "H1 The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so"
                + " that this paragraph runs on past.")
                + para("start", "H2 The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so it"
                        + " runs on.")
                + para("start", "H3 The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so that"
                        + " this paragraph runs on past.")
                + para("start", "H4 The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so that"
                        + " this paragraph runs on past.");
    }

    /**
     * docx4j's form of a page-anchored drawing (WordLayoutFixups.positioned): a holder of no height, its paragraph's
     * first child, holding a fixed container at its page place, square.
     */
    private static String fixed(double top, double left, double width, double height, String distances,
            String sides, String more) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"fixed\" top=\"" + top + "pt\" left=\"" + left + "pt\""
                + " width=\"" + width + "pt\" height=\"" + height + "pt\" fox:wrap=\"square\" fox:wrap-sides=\""
                + sides + "\" fox:wrap-distances=\"" + distances + "\"" + (more.length() > 0 ? " " + more : "")
                + "><fo:block font-size=\"1pt\"/></fo:block-container></fo:block-container>";
    }

    /** fz323's shape: 100 by 50 at page x 260 and y 40, 9pt from the text at either side, marked */
    private static final String FZ323_SHAPE = fixed(40, 260, 100, 50, "0pt 0pt 9pt 9pt", "both",
            "docx4j:anchored-band=\"word\"");

    /**
     * fz323 (round regionwrap1, P9; both Words within 0.3pt): a square shape 100 wide at page x 260, anchored to the
     * page from y 40 to 90, over a header of four paragraphs. Word sets every line whose text crosses its band in two
     * segments, from the margin to 250.6 and from 369.0 (the shape's right plus 9), and the lines below it at the full
     * width: H1's two lines in two segments and its end in the left segment alone, H2's first line, whose top (79.4)
     * is above the shape's foot, in two, and from H2's second line, at the full width. In Courier the paragraphs break
     * as Word's do in Aptos, segment for segment; each line's baseline is Word's within 0.5pt, its segments start at
     * Word's and end within them. The shape is settled before the lines are collected, so one collection serves, and it
     * is drawn where it is fixed.
     */
    @Test
    public void fz323APageAnchoredShapeWrapsTheHeadersLines() throws Exception {
        Made made = layOut(page(fz323Header(FZ323_SHAPE)), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double[] wordBaselines = {46.60, 61.40, 76.10, 90.70, 105.40, 120.00, 134.60, 149.30, 163.90};
        int[] wordSegments = {2, 2, 1, 2, 1, 1, 1, 1, 1};
        assertEquals(9, lines.size());
        for (int i = 0; i < 9; i++) {
            Line line = lines.get(i);
            String what = "line " + (i + 1);
            assertNear(what + "'s baseline", wordBaselines[i], line.baseline);
            assertEquals(what + "'s segments: " + line.runs, wordSegments[i], line.runs.size());
            assertNear(what + " from the margin", LEFT, line.runs.get(0).start);
            boolean beside = line.top < 90 - TOLERANCE;
            if (beside) {
                assertTrue(what + " within the left segment, to 251", line.runs.get(0).end <= 251 + TOLERANCE);
            } else {
                assertTrue(what + " at the full width, under where the shape is", line.runs.get(0).end > 369);
            }
            if (line.runs.size() == 2) {
                assertNear(what + "'s right segment from the shape's right plus 9", 369.0, line.runs.get(1).start);
                assertTrue(what + " within the right segment", line.runs.get(1).end <= 523.3 + TOLERANCE);
            }
        }
        assertTrue("line 3 is H1's end, in the left segment", lines.get(2).runs.get(0).text.contains("past."));
        assertTrue("line 4 is H2's first", lines.get(3).runs.get(0).text.startsWith("H2"));
        Element shape = positioned(made.doc, "fixed").get(0);
        assertEquals("drawn where it is fixed", 40000, intAttr(shape, "top-position"));
        assertEquals(260000, intAttr(shape, "left-position"));
        assertFixedBands(made, 1);
        assertPasses(made, 1);
    }

    /**
     * fz324, fz323's control (P9): the same shape anchored to H1, 4.6pt below its top and 188pt from the margin, at
     * the same place on the page. Word's lines are fz323's, every one; so are these: each line's baseline, top and
     * segments, and the header's extent and the body's place, which the measuring layout read from those lines.
     */
    @Test
    public void fz323LaysOutAsFz324ItsParagraphAnchoredControl() throws Exception {
        Made pageAnchored = layOut(page(fz323Header(FZ323_SHAPE)), true);
        Made paragraphAnchored = layOut(page(fz323Header(holder(4.6, 188, 100, 50, "0pt 0pt 9pt 9pt", "both",
                true))), true);
        List<Line> fz323 = lines(pageAnchored.doc, "regionBefore");
        List<Line> fz324 = lines(paragraphAnchored.doc, "regionBefore");
        assertEquals(fz324.size(), fz323.size());
        for (int i = 0; i < fz324.size(); i++) {
            assertEquals("line " + (i + 1) + "'s top", fz324.get(i).top, fz323.get(i).top, 1e-6);
            assertEquals("line " + (i + 1) + "'s baseline", fz324.get(i).baseline, fz323.get(i).baseline, 1e-6);
            assertEquals("line " + (i + 1) + "'s segments", fz324.get(i).runs.toString(),
                    fz323.get(i).runs.toString());
        }
        for (String region : new String[] {"regionBefore", "regionBody"}) {
            double[] a = regionRect(pageAnchored.doc, region);
            double[] b = regionRect(paragraphAnchored.doc, region);
            for (int k = 0; k < 4; k++) {
                assertEquals(region + "'s rectangle", b[k], a[k], 1e-6);
            }
        }
        assertNear("the header's extent its nine lines, H1's third beside the shape", 9 * 14.64,
                regionRect(pageAnchored.doc, "regionBefore")[3]);
    }

    /**
     * A page-anchored shape over lines that come before its holder: a shape 100 by 20 at the column's start and the
     * header's top, 9pt from the text at either side, held by the fourth of four one-line paragraphs. Its band is
     * known before any line is broken, so the first two paragraphs' lines, whose text crosses it, are set beside it,
     * from 181, though its holder comes after them, and the third and fourth at the margin; one collection serves.
     * (Not measured in Word: fz323's rule where the holder comes later. A paragraph-anchored shape in this place would
     * reach above its holder and take two collections.)
     */
    @Test
    public void aPageAnchoredShapeNarrowsLinesBeforeItsHolderInOneCollection() throws Exception {
        String header = para("start", "Header line 1") + para("start", "Header line 2")
                + para("start", "Header line 3")
                + para("start", fixed(TOP, LEFT, 100, 20, "0pt 0pt 9pt 9pt", "both", "docx4j:anchored-band=\"word\"")
                        + "Header line 4");
        Made made = layOut(page(header), true);
        List<Line> lines = lines(made.doc, "regionBefore");
        double[] starts = {181, 181, LEFT, LEFT};
        assertEquals(4, lines.size());
        for (int i = 0; i < 4; i++) {
            assertNear("line " + (i + 1) + "'s baseline", 46.56 + i * 14.64, lines.get(i).baseline);
            assertNear("line " + (i + 1) + "'s start", starts[i], lines.get(i).runs.get(0).start);
        }
        Element shape = positioned(made.doc, "fixed").get(0);
        assertEquals("drawn where it is fixed", 35400, intAttr(shape, "top-position"));
        assertEquals(72000, intAttr(shape, "left-position"));
        assertFixedBands(made, 1);
        assertPasses(made, 1);
    }

    /**
     * A page-anchored shape in a footer keeps today's lines (decision 12): region-after's place is up from the page's
     * foot by its measured extent, which the lines its shape would narrow change, so its fixed shapes stay out, and a
     * footer whose only marked shape is fixed makes no context. fz325's shape, 100 wide at page x 260, over a footer's
     * second to fourth lines: every line at the full width, run under it. (A guard: it holds with the fixed shapes
     * taken or not.)
     */
    @Test
    public void aPageAnchoredShapeInAFooterLeavesItsLinesUnderIt() throws Exception {
        String line = "The quick brown fox jumps over the lazy dog, and the lazy dog lets it, so that this paragraph"
                + " runs on past.";
        String footer = para("start", fixed(760, 260, 100, 40, "0pt 0pt 9pt 9pt", "both",
                "docx4j:anchored-band=\"word\"") + "F1 " + line) + para("start", "F2 " + line);
        String fo = "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\""
                + " page-width=\"595.3pt\" page-height=\"841.9pt\" margin-top=\"35.4pt\" margin-bottom=\"35.4pt\""
                + " margin-left=\"72pt\" margin-right=\"72pt\"><fo:region-body margin-top=\"36.6pt\""
                + " margin-bottom=\"36.6pt\"/><fo:region-after extent=\"10pt\" fox:extent=\"measured\"/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:static-content flow-name=\"xsl-region-after\">" + footer + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block " + WORD + ">Body.</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        Made made = layOut(fo, true);
        List<Line> lines = lines(made.doc, "regionAfter");
        assertEquals(4, lines.size());
        double regionTop = regionRect(made.doc, "regionAfter")[1];
        assertNear("the footer's extent its four lines at the full width", 841.9 - 35.4 - 4 * 14.64, regionTop);
        for (int i = 0; i < 4; i++) {
            assertEquals(1, lines.get(i).runs.size());
            assertNear("line " + (i + 1) + " from the margin", LEFT, lines.get(i).runs.get(0).start);
            assertTrue("line " + (i + 1) + " at the full width, under the shape",
                    lines.get(i).runs.get(0).end > 369);
        }
        assertTrue("the shape over lines 2 to 4", lines.get(1).top + 14.64 > 760 && lines.get(3).top < 800);
        for (StaticContentLayoutManager sclm : made.statics) {
            assertEquals("no context for a footer whose only marked shape is fixed", null, sclm.getWrapContext());
        }
        Element shape = positioned(made.doc, "fixed").get(0);
        assertEquals("drawn where it is fixed", 760000, intAttr(shape, "top-position"));
    }

    /**
     * fz323's shape unmarked, and marked but placed against the margin ({@code docx4j:margin-y}, whose place the
     * header's measured extent moves): the header's lines run under it at the full width, as before 2.4b; the
     * unmarked one makes no context, the one against the margin a context with no band. (A guard.)
     */
    @Test
    public void anUnmarkedOrMarginPlacedFixedShapeLeavesTheLinesUnderIt() throws Exception {
        String unmarked = fixed(40, 260, 100, 50, "0pt 0pt 9pt 9pt", "both", "");
        String margin = fixed(40, 260, 100, 50, "0pt 0pt 9pt 9pt", "both", "docx4j:anchored-band=\"word\""
                + " docx4j:margin-y=\"top\" docx4j:margin-box=\"72 806.5\"");
        String[] shapes = {unmarked, margin};
        for (int k = 0; k < shapes.length; k++) {
            Made made = layOut(page(fz323Header(shapes[k])), true);
            List<Line> lines = lines(made.doc, "regionBefore");
            assertEquals("each paragraph two lines at the full width", 8, lines.size());
            for (int i = 0; i < 8; i++) {
                assertEquals(1, lines.get(i).runs.size());
                assertNear(LEFT, lines.get(i).runs.get(0).start);
                if (i % 2 == 0) {
                    assertTrue("paragraph " + (i / 2 + 1) + "'s first line at the full width, under the shape",
                            lines.get(i).runs.get(0).end > 369);
                }
            }
            for (StaticContentLayoutManager sclm : made.statics) {
                WrapContext context = sclm.getWrapContext();
                if (k == 0) {
                    assertEquals("no context for an unmarked shape", null, context);
                } else if (context != null) {
                    assertEquals("no band for a shape against the margin", 0, context.getFixedBands());
                }
            }
        }
    }

    /** every region-before context the layout made, the measuring layout's and the page's, holding that many fixed
     *  shapes' bands */
    private static void assertFixedBands(Made made, int bands) {
        int contexts = 0;
        for (StaticContentLayoutManager sclm : made.statics) {
            if (sclm.getWrapContext() != null) {
                contexts++;
                assertEquals("the region's fixed bands", bands, sclm.getWrapContext().getFixedBands());
            }
        }
        assertTrue("a context made", contexts > 0);
    }

    /** the positioned viewports on the first page, of a positioning ("fixed" or "absolute"), in document order */
    private static List<Element> positioned(Document doc, String positioning) {
        Element page = (Element) doc.getElementsByTagNameNS("*", "pageViewport").item(0);
        org.w3c.dom.NodeList all = page.getElementsByTagNameNS("*", "block");
        List<Element> out = new ArrayList<Element>();
        for (int i = 0; i < all.getLength(); i++) {
            Element e = (Element) all.item(i);
            if (positioning.equals(e.getAttribute("positioning"))) {
                out.add(e);
            }
        }
        assertTrue("a " + positioning + " viewport drawn", !out.isEmpty());
        return out;
    }

    /** every context the layout made, the measuring layout's and the page's, collected that many times */
    private static void assertPasses(Made made, int passes) {
        int contexts = 0;
        for (StaticContentLayoutManager sclm : made.statics) {
            if (sclm.getWrapContext() != null) {
                contexts++;
                int expected = "one".equals(System.getProperty(WrapContext.PASSES_PROPERTY)) ? 1 : passes;
                assertEquals("the region's collections", expected, sclm.getWrapContext().getPasses());
            }
        }
        assertTrue("a context made", contexts > 0);
    }

    /**
     * The tops of region-before's absolute viewports on the first page, each from the top of the content of the
     * viewport or reference area it is in (its holder's), as the renderer places them (IFRenderer.renderBlockViewport).
     */
    private static List<Double> drawnTops(Document doc) {
        Element r = (Element) doc.getElementsByTagNameNS("*", "regionBefore").item(0);
        List<Double> out = new ArrayList<Double>();
        drawnIn(r, 0, 0, regionRect(doc, "regionBefore")[1], out);
        return out;
    }

    private static void drawnIn(Element parent, int top, int origin, double y0, List<Double> out) {
        int y = top;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            Element e = (Element) n;
            if ("lineArea".equals(e.getLocalName())) {
                y += intAttr(e, "space-before") + intAttr(e, "bpd") + intAttr(e, "space-after");
            } else if ("block".equals(e.getLocalName())) {
                String positioning = e.getAttribute("positioning");
                if ("absolute".equals(positioning)) {
                    out.add(y0 + (origin + intAttr(e, "top-position")) / 1000.0);
                    continue;
                }
                int inner = y + intAttr(e, "space-before") + bap(e)[2];
                drawnIn(e, inner, "true".equals(e.getAttribute("is-viewport-area")) ? inner : origin, y0, out);
                if (!"fixed".equals(positioning)) {
                    y += alloc(e);
                }
            }
        }
    }

    // ---- the guards ----

    /**
     * fz49's header unmarked keeps CR-087's lines: the holder's own lines narrowed, the paragraphs after it at the full
     * width; no band reaches the context. (A guard: it holds with the line driver on or off.)
     */
    @Test
    public void unmarkedTheHoldersLinesAloneAreNarrowed() throws Exception {
        String header = para("center", holder(0, 100, "0pt 0pt 9pt 9pt", "both", false) + "Header line 1");
        for (int i = 2; i <= 4; i++) {
            header += para("center", "Header line " + i);
        }
        List<Line> lines = header(header);
        assertNear("the holder's line beside the shape", 352.15, lines.get(0).runs.get(0).centre());
        for (int i = 1; i < 4; i++) {
            assertNear("a later paragraph's line at the full width", COLUMN_CENTRE, lines.get(i).runs.get(0).centre());
        }
    }

    /**
     * A marked container whose holder is in an inline-container, its own reference area, registers with no context,
     * as a line's walk to its context stops there too (2.2's open issue): it keeps CR-087's path, its holder's own
     * lines narrowed, and the region's lines are laid out as without it. (A guard of the registration's walk.)
     */
    @Test
    public void aHolderInAnInlineContainerKeepsCR087sPath() throws Exception {
        String header = "<fo:block " + WORD + "><fo:inline-container width=\"451.3pt\">"
                + para("start", shape(0, 100) + "Inside.") + "</fo:inline-container></fo:block>"
                + para("start", "After.");
        Made made = layOut(page(header), true);
        for (StaticContentLayoutManager sclm : made.statics) {
            if (sclm.getWrapContext() != null) {
                assertEquals("nothing registered with the region's context", 0,
                        sclm.getWrapContext().getObstacles().size());
            }
        }
        assertEquals("the holder's own line beside the shape, by CR-087 (100 + 9)", 109000,
                intAttr(lineHolding(made.doc, "Inside."), "start-indent"));
        assertEquals("the region's next paragraph at the margin", 0,
                intAttr(lineHolding(made.doc, "After."), "start-indent"));
    }

    /** the region-before's line area holding a text, wherever it is */
    private static Element lineHolding(Document doc, String text) {
        Element region = (Element) doc.getElementsByTagNameNS("*", "regionBefore").item(0);
        org.w3c.dom.NodeList all = region.getElementsByTagNameNS("*", "lineArea");
        Element found = null;
        for (int i = 0; i < all.getLength(); i++) {
            Element line = (Element) all.item(i);
            if (line.getElementsByTagNameNS("*", "lineArea").getLength() == 0 && line.getTextContent().contains(text)) {
                found = line;
            }
        }
        assertTrue("a line holding " + text, found != null);
        return found;
    }

    /** In FOP's own mode, no context is made: the marked header's lines run at the full width. (A guard.) */
    @Test
    public void inFopsOwnModeNothingNarrows() throws Exception {
        String header = para("center", shape(0, 100) + "Header line 1") + para("center", "Header line 2");
        Made made = layOut(page(header), false);
        for (Line line : lines(made.doc, "regionBefore")) {
            assertNear(COLUMN_CENTRE, line.runs.get(0).centre());
        }
        for (StaticContentLayoutManager sclm : made.statics) {
            assertEquals(null, sclm.getWrapContext());
        }
    }

    /**
     * In FOP's own mode, a band above its holder (fz51's header, two collections in Word mode) and a page-anchored
     * shape in a header (fz323's, its band read from its FO in Word mode) narrow nothing either: no context is made,
     * the region and the body are laid out as with the marker removed, every line at the full width, and
     * each shape is drawn where it was before CR-103, the absolute one from its holder as laid, the fixed one where it
     * is fixed. (A guard: CR-103 is Word mode's, §4.13.)
     */
    @Test
    public void inFopsOwnModeABandAboveItsHolderOrAPageAnchoredShapeNarrowsNothing() throws Exception {
        String marker = " docx4j:anchored-band=\"word\"";
        String fz51 = para("center", "Header line 1") + para("center", "Header line 2")
                + para("center", holder(-20, 0, 100, 40, "0pt 0pt 9pt 9pt", "both", true) + "Header line 3")
                + para("center", "Header line 4");
        String[] headers = {fz51, fz323Header(FZ323_SHAPE)};
        for (int k = 0; k < headers.length; k++) {
            String what = k == 0 ? "fz51's band above its holder" : "fz323's page-anchored shape";
            assertTrue(what + " is marked", headers[k].contains(marker));
            Made marked = layOut(page(headers[k]), false);
            Made unmarked = layOut(page(headers[k].replace(marker, "")), false);
            for (StaticContentLayoutManager sclm : marked.statics) {
                assertEquals(what + ": no context in FOP's own mode", null, sclm.getWrapContext());
            }
            List<Line> lines = lines(marked.doc, "regionBefore");
            List<Line> plain = lines(unmarked.doc, "regionBefore");
            assertEquals(what + ": the lines", plain.size(), lines.size());
            for (int i = 0; i < lines.size(); i++) {
                Line line = lines.get(i);
                String which = what + ", line " + (i + 1);
                assertEquals(which + "'s top as unmarked", plain.get(i).top, line.top, 1e-6);
                assertEquals(which + "'s baseline as unmarked", plain.get(i).baseline, line.baseline, 1e-6);
                assertEquals(which + "'s runs as unmarked", plain.get(i).runs.toString(), line.runs.toString());
                Run first = line.runs.get(0);
                Run last = line.runs.get(line.runs.size() - 1);
                if (k == 0) {
                    assertNear(which + " centred on the column", COLUMN_CENTRE, (first.start + last.end) / 2);
                } else {
                    assertNear(which + " from the margin", LEFT, first.start);
                }
            }
            if (k == 0) {
                assertEquals(what + ": drawn from its holder as laid", drawnTops(unmarked.doc).toString(),
                        drawnTops(marked.doc).toString());
            } else {
                List<Run> h1 = lines.get(0).runs;
                assertTrue(what + ": H1's first line at the full width, under the shape",
                        h1.get(h1.size() - 1).end > 369);
                Element shape = positioned(marked.doc, "fixed").get(0);
                assertEquals(what + ": drawn where it is fixed", 40000, intAttr(shape, "top-position"));
                assertEquals(260000, intAttr(shape, "left-position"));
            }
            for (String region : new String[] {"regionBefore", "regionBody"}) {
                double[] a = regionRect(marked.doc, region);
                double[] b = regionRect(unmarked.doc, region);
                for (int r = 0; r < 4; r++) {
                    assertEquals(what + ": " + region + "'s rectangle as unmarked", b[r], a[r], 1e-6);
                }
            }
        }
    }

    // ---- the layout ----

    /** a line of the header: its top and baseline on the page, and its text's runs */
    private static final class Line {
        private double top;
        private double baseline;
        private final List<Run> runs = new ArrayList<Run>();
    }

    /** a run of text on a line, a tab's or a segment's gap ending it: its start and end on the page, and its text */
    private static final class Run {
        private final double start;
        private final double end;
        private final String text;

        private Run(double start, double end, String text) {
            this.start = start;
            this.end = end;
            this.text = text;
        }

        private double centre() {
            return (start + end) / 2;
        }

        @Override
        public String toString() {
            return "'" + text + "' " + start + " to " + end;
        }
    }

    private static void assertNear(double expected, double actual) {
        assertNear("", expected, actual);
    }

    private static void assertNear(String what, double expected, double actual) {
        assertTrue(what + ": " + actual + "pt, Word's " + expected + "pt",
                Math.abs(expected - actual) <= TOLERANCE + 1e-9);
    }

    /**
     * Lays the header out in Word mode, checks every context the layout made found nothing, and reads the header's
     * lines from the area tree.
     */
    private static List<Line> header(String header) throws Exception {
        Made made = layOut(page(header), true);
        return lines(made.doc, "regionBefore");
    }

    /**
     * The lines of a region on the first page, in page coordinates, as the renderer stacks the areas
     * (AbstractRenderer.renderBlocks): a line's top past its space before; its baseline, its first text area's; its
     * runs, each a text area's that holds more than white space, a tab's leader or a segment's gap between them.
     */
    private static List<Line> lines(Document doc, String region) {
        Element r = (Element) doc.getElementsByTagNameNS("*", region).item(0);
        double[] rect = regionRect(doc, region);
        List<Line> out = new ArrayList<Line>();
        stack(r, 0, rect[0], rect[1], out);
        return out;
    }

    private static void stack(Element parent, int top, double x0, double y0, List<Line> out) {
        int y = top;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            Element e = (Element) n;
            if ("lineArea".equals(e.getLocalName())) {
                y += intAttr(e, "space-before");
                out.add(line(e, x0, y0 + y / 1000.0));
                y += intAttr(e, "bpd") + intAttr(e, "space-after");
            } else if ("block".equals(e.getLocalName())) {
                String positioning = e.getAttribute("positioning");
                if (!"true".equals(e.getAttribute("is-viewport-area"))) {
                    stack(e, y + intAttr(e, "space-before") + bap(e)[2], x0, y0, out);
                }
                if (!"absolute".equals(positioning) && !"fixed".equals(positioning)) {
                    y += alloc(e);
                }
            }
        }
    }

    private static Line line(Element e, double x0, double top) {
        Line line = new Line();
        line.top = top;
        int x = intAttr(e, "start-indent");
        boolean baselineRead = false;
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            Element c = (Element) n;
            int w = intAttr(c, "ipd");
            String text = c.getTextContent();
            if ("text".equals(c.getLocalName()) && !c.hasAttribute("tlsadjust") && text.trim().length() > 0) {
                line.runs.add(new Run(x0 + x / 1000.0, x0 + (x + w) / 1000.0, text));
                if (!baselineRead) {
                    line.baseline = top + (intAttr(c, "offset") + intAttr(c, "baseline")) / 1000.0;
                    baselineRead = true;
                }
            }
            x += w;
        }
        return line;
    }

    /** a region viewport's rectangle on the first page: x, y, width, height, in points */
    private static double[] regionRect(Document doc, String region) {
        Element r = (Element) doc.getElementsByTagNameNS("*", region).item(0);
        String[] rect = ((Element) r.getParentNode()).getAttribute("rect").trim().split("\\s+");
        double[] out = new double[4];
        for (int i = 0; i < 4; i++) {
            out[i] = Double.parseDouble(rect[i]) / 1000.0;
        }
        return out;
    }

    private static int alloc(Element e) {
        if (e.hasAttribute("bpda")) {
            return intAttr(e, "bpda");
        }
        int[] bap = bap(e);
        return intAttr(e, "space-before") + bap[2] + intAttr(e, "bpd") + bap[3] + intAttr(e, "space-after");
    }

    private static int[] bap(Element e) {
        String bap = e.getAttribute("bap");
        if (bap.length() == 0) {
            return new int[4];
        }
        String[] parts = bap.trim().split("\\s+");
        int[] out = new int[4];
        for (int i = 0; i < 4; i++) {
            out[i] = Integer.parseInt(parts[i]);
        }
        return out;
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    /** a layout's area tree, and the static-content layout managers it made */
    private static final class Made {
        private final List<StaticContentLayoutManager> statics = new ArrayList<StaticContentLayoutManager>();
        private Document doc;
    }

    /**
     * Lays the FO out, keeping the static-content managers it makes (the measuring layout's and the page's), and in
     * Word mode checks that each made a context whose check found nothing.
     */
    private static Made layOut(String fo, boolean word) throws Exception {
        File base = new File(".");
        FopFactoryBuilder plain = new FopFactoryBuilder(base.toURI());
        if (word) {
            plain.setWordLayout(WordLayoutTestSupport.settings());
        }
        final Made made = new Made();
        LayoutManagerMapping maker = new LayoutManagerMapping(plain.build().newFOUserAgent()) {
            @Override
            public StaticContentLayoutManager makeStaticContentLayoutManager(PageSequenceLayoutManager pslm,
                    StaticContent sc, SideRegion reg) {
                StaticContentLayoutManager sclm = super.makeStaticContentLayoutManager(pslm, sc, reg);
                made.statics.add(sclm);
                return sclm;
            }

            @Override
            public StaticContentLayoutManager makeStaticContentLayoutManager(PageSequenceLayoutManager pslm,
                    StaticContent sc, org.apache.fop.area.Block block) {
                StaticContentLayoutManager sclm = super.makeStaticContentLayoutManager(pslm, sc, block);
                made.statics.add(sclm);
                return sclm;
            }
        };
        FopFactoryBuilder b = new FopFactoryBuilder(base.toURI()).setLayoutManagerMakerOverride(maker);
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        made.doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        if (word) {
            for (StaticContentLayoutManager sclm : made.statics) {
                WrapContext context = sclm.getWrapContext();
                if (context == null) {
                    continue;
                }
                assertEquals("the running height's check finds nothing", "[]", context.getMismatches().toString());
            }
        }
        return made;
    }
}
