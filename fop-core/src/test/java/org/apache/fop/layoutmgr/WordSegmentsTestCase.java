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
 * Apache FOP 2.12: hook obstacles-in-the-line, phase B, Word mode's lines in the free segments beside an object with
 * text on both sides (fop/CR-024 phase B), and a leading tab or picture there (§13.10). See README.md, "Changes
 * from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Word mode's lines beside an object with text on both sides (fop/CR-024 phase B, §12.3's rules): A4, a column of
 * 451.3pt from x 72, an object 150pt wide and 120pt tall at the column's top with distances of 9pt either side, and
 * Courier 10pt, six points a character, so that the widths are exact.
 */
public class WordSegmentsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = "docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    /** n words of five characters, 30pt each, 36pt with the space after */
    private static String words(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(i > 0 ? " " : "").append("abcde");
        }
        return sb.toString();
    }

    private static Document layout(double gap, String blockAttrs, boolean word) throws Exception {
        return layout(gap, blockAttrs, words(120), word);
    }

    private static Document layoutText(double gap, String text) throws Exception {
        return layout(gap, "", text, true);
    }

    /**
     * @param gap the left gap, from the column's start to the object's left distance
     * @param blockAttrs the paragraph's own attributes besides Word's
     * @param text the paragraph's content
     * @param word whether in Word mode
     */
    private static Document layout(double gap, String blockAttrs, String text, boolean word) throws Exception {
        return layout(gap, 150, blockAttrs, text, word, null);
    }

    /**
     * As {@link #layout(double, String, String, boolean)}, with the object's width, and the user agent's events
     * given to a listener.
     */
    private static Document layout(double gap, double objectWidth, String blockAttrs, String text, boolean word,
            EventListener listener) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\""
                + " line-height=\"12pt\">"
                + "<fo:block><fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\""
                + " end-indent=\"0pt\"><fo:block-container absolute-position=\"fixed\" top=\"72pt\" left=\""
                + (72 + gap + 9) + "pt\" width=\"" + objectWidth + "pt\" height=\"120pt\" fox:wrap=\"square\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block>X</fo:block>"
                + "</fo:block-container></fo:block-container></fo:block>"
                + "<fo:block " + WORD + " " + blockAttrs + ">" + text + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        if (listener != null) {
            ua.getEventBroadcaster().addEventListener(listener);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** the paragraph's line areas, in order (the object's own line is not one of them) */
    private static List<Element> lines(Document doc) {
        List<Element> out = new ArrayList<Element>();
        NodeList all = doc.getElementsByTagName("lineArea");
        for (int i = 0; i < all.getLength(); i++) {
            Element l = (Element) all.item(i);
            if (l.getTextContent().contains("abcde")) {
                out.add(l);
            }
        }
        return out;
    }

    private static int startIndent(Element line) {
        String si = line.getAttribute("start-indent");
        return si.isEmpty() ? 0 : Integer.parseInt(si);
    }

    /** @return the line's space area across a gap, or null */
    private static Element gap(Element line) {
        for (Node n = line.getFirstChild(); n != null; n = n.getNextSibling()) {
            // a gap's space has no height; a space leader's has its rule thickness (fop/CR-099: a fixed tab's
            // leader is FOP's space again on a line below the band, where it had kept the band's breaking's)
            if (n instanceof Element && "space".equals(n.getNodeName())
                    && "0".equals(((Element) n).getAttribute("bpd"))) {
                return (Element) n;
            }
        }
        return null;
    }

    /** @return the inline progression width of the line's areas before its gap */
    private static int widthBeforeGap(Element line) {
        int w = 0;
        for (Node n = line.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) {
                if ("space".equals(n.getNodeName())) {
                    return w;
                }
                String ipd = ((Element) n).getAttribute("ipd");
                w += ipd.isEmpty() ? 0 : Integer.parseInt(ipd);
            }
        }
        return w;
    }

    /** a centred object: each band line runs in both gaps, the right segment's text from the gap's start */
    @Test
    public void centredObjectLinesRunOnBothSides() throws Exception {
        List<Element> lines = lines(layout(141.65, "", true));
        Element first = lines.get(0);
        assertNotNull("a band line laid in two segments has a space across the gap", gap(first));
        // the band's widest segment is the first (a tie), so the lines' content starts at the column's start
        assertEquals(0, startIndent(first));
        // the right segment begins where the object's room ends: 141.65 + 9 + 150 + 9
        int gapWidth = Integer.parseInt(gap(first).getAttribute("ipd"));
        assertEquals(309650, startIndent(first) + widthBeforeGap(first) + gapWidth);
    }

    /**
     * Word's skip rule (§12.3, 6): a word that does not fit the segment goes to the same line's next one, and the next
     * line's left segment is tried again. A 40pt left gap; the first word is 42pt, so the first line starts in the
     * right segment (from 208pt, the widest, offset 0); the next line's left segment takes a 30pt word (offset
     * -208pt), a gap phase A's one-piece line never used.
     */
    @Test
    public void wordThatDoesNotFitTheLeftSegmentGoesToTheRight() throws Exception {
        List<Element> lines = lines(layout(40, "", "abcdefg " + words(40), true));
        assertTrue("the first line: the right segment alone", gap(lines.get(0)) == null);
        assertEquals(0, startIndent(lines.get(0)));
        assertEquals("the next line's left segment is tried again", -208000, startIndent(lines.get(1)));
        assertNotNull(gap(lines.get(1)));
    }

    /** round 3, E2: a positive first-line indent goes to the segment the first line starts in */
    @Test
    public void firstLineIndentGoesToTheRightSegmentWhenTheLeftIsSkipped() throws Exception {
        // a 40pt gap less a 24pt indent leaves 16pt, under the 30pt word: the first line starts in the right
        // segment (from 208pt, the widest, offset 0), indented; the second fills the left gap (offset -208pt)
        List<Element> lines = lines(layout(40, "text-indent=\"24pt\"", true));
        assertEquals(24000, startIndent(lines.get(0)));
        assertTrue(gap(lines.get(0)) == null);
        assertEquals(-208000, startIndent(lines.get(1)));
        assertNotNull(gap(lines.get(1)));
    }

    /** round 3, E3: a hanging first line carries nothing to a segment that starts at the object */
    @Test
    public void hangingIndentIsNotCarriedToTheRightSegment() throws Exception {
        // start-indent 36pt, hanging 24pt: the first line at 12pt, 28pt of the 40pt gap, under the 30pt word.
        // It starts in the right segment at the gap's start, 208pt: from the content start, 208 + 36 (the widest
        // segment's intrusion and the start-indent), that is -36pt, not -60pt.
        List<Element> lines = lines(layout(40, "start-indent=\"36pt\" text-indent=\"-24pt\"", true));
        assertEquals(-36000, startIndent(lines.get(0)));
    }

    /**
     * §12.3, 2: a line break goes on in the next segment. Four 30pt words fill the left gap (141.65pt); after a
     * {@code w:br}, written as docx4j writes it (a nested block preserving the linefeed), the text goes on in the
     * right gap of the same visual line, not on the next line.
     */
    @Test
    public void lineBreakGoesOnInTheNextSegment() throws Exception {
        String br = "<fo:inline><fo:block line-height=\"0pt\" linefeed-treatment=\"preserve\""
                + " white-space-treatment=\"preserve\">&#10;</fo:block></fo:inline>";
        Document doc = layoutText(141.65, "aaaaa aaaaa aaaaa aaaaa" + br + "bbbbb bbbbb bbbbb bbbbb bbbbb");
        Element first = null;
        NodeList all = doc.getElementsByTagName("lineArea");
        for (int i = 0; i < all.getLength() && first == null; i++) {
            if (all.item(i).getTextContent().contains("aaaaa")) {
                first = (Element) all.item(i);
            }
        }
        assertNotNull(first);
        assertNotNull("the visual line holds both sides of the break", gap(first));
        String text = first.getTextContent();
        assertTrue(text.indexOf("aaaaa") < text.indexOf("bbbbb"));
    }

    private static final String TAB = "<fo:leader docx4j:tab=\"1\" leader-length=\"0pt\" leader-pattern=\"space\"/>";

    /** @return the x, from the content start, of the line's first area holding the word, or -1 */
    private static int xOf(Element line, String word) {
        int x = startIndent(line);
        for (Node n = line.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) {
                if (n.getTextContent().contains(word)) {
                    return x;
                }
                String ipd = ((Element) n).getAttribute("ipd");
                x += ipd.isEmpty() ? 0 : Integer.parseInt(ipd);
            }
        }
        return -1;
    }

    private static Element lineHolding(Document doc, String word) {
        NodeList all = doc.getElementsByTagName("lineArea");
        for (int i = 0; i < all.getLength(); i++) {
            if (all.item(i).getTextContent().contains(word)) {
                return (Element) all.item(i);
            }
        }
        return null;
    }

    /**
     * §12.3, 4: a tab whose next default stop (every 36pt from the margin) lies past the left gap goes to the first
     * default stop in the right gap; the stops under the object are skipped. Four 30pt words end at 138pt; the next
     * stop, 144pt, is past the gap's 141.65pt; the right gap starts at 309.65pt, and its first stop is 324pt.
     */
    @Test
    public void tabPastTheLeftGapGoesToTheFirstStopInTheRight() throws Exception {
        Document doc = layout(141.65, "docx4j:tabs=\"\" docx4j:tab-default=\"720\" docx4j:tab-ind=\"0:0:.\"",
                "aaaaa aaaaa aaaaa aaaaa" + TAB + "bbbbb", true);
        Element line = lineHolding(doc, "bbbbb");
        assertNotNull(line);
        assertEquals(324000, xOf(line, "bbbbb"));
    }

    /** §12.3, 4: a custom stop in the right gap (330pt) takes the text there, at the stop, not the gap's start */
    @Test
    public void tabToACustomStopInTheRightGap() throws Exception {
        Document doc = layout(141.65, "docx4j:tabs=\"6600:left:none\" docx4j:tab-default=\"720\""
                + " docx4j:tab-ind=\"0:0:.\"", "aaaaa" + TAB + "bbbbb", true);
        Element line = lineHolding(doc, "bbbbb");
        assertNotNull(line);
        assertEquals(330000, xOf(line, "bbbbb"));
        assertTrue("the text before the tab is on the same visual line", line.getTextContent().contains("aaaaa"));
    }

    /** @return the block area holding the paragraph's lines */
    private static Element paragraphBlock(Document doc) {
        for (Element l : lines(doc)) {
            Node parent = l.getParentNode();
            if (parent instanceof Element && "block".equals(parent.getNodeName())) {
                return (Element) parent;
            }
        }
        return null;
    }

    private static List<Element> children(Element e, String name) {
        List<Element> out = new ArrayList<Element>();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element && name.equals(n.getNodeName())) {
                out.add((Element) n);
            }
        }
        return out;
    }

    /** round 3, H1: a shaded paragraph is filled per line per segment, nothing over the object */
    @Test
    public void shadedParagraphIsFilledPerSegment() throws Exception {
        Document doc = layout(141.65, "background-color=\"#D9E2F3\"", true);
        Element first = lines(doc).get(0);
        List<Element> boxes = children(first, "inlineparent");
        assertEquals("one fill per segment", 2, boxes.size());
        for (Element box : boxes) {
            assertFalse(box.getAttribute("background").isEmpty());
            assertEquals("141650", box.getAttribute("ipd"));
        }
        assertTrue("the block's own fill is not drawn over the object",
                paragraphBlock(doc).getAttribute("background").isEmpty());
    }

    /** round 3, H2: a bordered paragraph keeps the column's position and width, its borders down its margins */
    @Test
    public void borderedParagraphKeepsTheColumn() throws Exception {
        Document doc = layout(141.65, "border=\"0.5pt solid #000000\" padding=\"1pt\"", true);
        Element block = paragraphBlock(doc);
        assertEquals("the column's width, as outside the band (phase A narrowed it to a segment's)", "451300",
                block.getAttribute("ipd"));
        assertTrue("not shifted to a segment", block.getAttribute("left-offset").isEmpty());
        assertFalse(block.getAttribute("border-end").isEmpty());
    }

    /** round 3, H3: a bordered paragraph that ends in the band has its bottom border under its segments */
    @Test
    public void bottomBorderInTheBandIsSplitBySegment() throws Exception {
        Document doc = layout(141.65, "border=\"0.5pt solid #000000\" padding=\"1pt\"", words(10), true);
        assertTrue("not under the object", paragraphBlock(doc).getAttribute("border-after").isEmpty());
        List<Element> lines = lines(doc);
        Element last = lines.get(lines.size() - 1);
        boolean underASegment = false;
        for (Element box : children(last, "inlineparent")) {
            underASegment |= !box.getAttribute("border-after").isEmpty();
        }
        assertTrue(underASegment);
    }

    /** FOP's own layout keeps phase A's one-piece line in the widest segment */
    /**
     * The overflow events of a paragraph of two leaders of a pattern, 49.5pt and 51pt, laid in the band beside an
     * object that leaves 10pt on the left, under the minimum, and 20pt on the right (corpus 4253's shape).
     */
    private static int overflowEvents(String pattern) throws Exception {
        return overflowEvents(pattern, "");
    }

    /** As {@link #overflowEvents(String)}, the leaders in inlines of these attributes. */
    private static int overflowEvents(String pattern, String inlineAttrs) throws Exception {
        String text = "<fo:inline " + inlineAttrs + "><fo:leader leader-length=\"49.5pt\" leader-pattern=\""
                + pattern + "\"/></fo:inline><fo:inline " + inlineAttrs + "><fo:leader leader-length=\"51pt\""
                + " leader-pattern=\"" + pattern + "\"/></fo:inline>";
        return overflowEvents(10, 403.3, text);
    }

    /** @return the line overflow events of a paragraph laid beside an object leaving this left gap */
    private static int overflowEvents(double gap, double objectWidth, String text) throws Exception {
        final List<Event> overflows = new ArrayList<Event>();
        layout(gap, objectWidth, "", text, true, new EventListener() {
            public void processEvent(Event event) {
                if (event.getEventID().endsWith("InlineLevelEventProducer.lineOverflows")) {
                    overflows.add(event);
                }
            }
        });
        return overflows.size();
    }

    /**
     * Word lets white space hang past a line's end: a blank paragraph of tabs, which docx4j writes as leaders of
     * spaces, wider than the band's one segment, is laid there with no overflow (corpus 4253, its lines after at
     * Word's heights; docx4j-cc's control b435). Leaders of dots as wide are drawn, and still overflow.
     */
    @Test
    public void whiteSpaceWiderThanEverySegmentIsNoOverflow() throws Exception {
        assertEquals(0, overflowEvents("space"));
        assertEquals(1, overflowEvents("dots"));
    }

    /** a paragraph below the band holding one leader, 500pt, of a pattern, in an inline of these attributes */
    private static int overflowEventsBelowTheBand(String pattern, String inlineAttrs) throws Exception {
        return overflowEvents(141.65, 150, words(200) + "</fo:block><fo:block " + WORD + "><fo:inline " + inlineAttrs
                + "><fo:leader leader-length=\"500pt\" leader-pattern=\"" + pattern + "\"/></fo:inline>");
    }

    /**
     * Everywhere in Word mode, not beside an obstacle only (fop/CR-024 §13.11): a line of white space wider than the
     * column reports no overflow below the band; a leader of dots as wide still does (twice: the paragraph is laid
     * before the band's edge and again after it).
     */
    @Test
    public void whiteSpaceWiderThanTheColumnIsNoOverflow() throws Exception {
        assertEquals(0, overflowEventsBelowTheBand("space", ""));
        assertTrue(overflowEventsBelowTheBand("dots", "") > 0);
    }

    /**
     * White space that is drawn, a background or a border on the inline holding it, or a text decoration, still
     * reports its overflow, beside the band and below it (fop/CR-024 §13.11: 8985's tab under a highlight). An
     * underlined preserved space reports, the same space plain does not.
     */
    @Test
    public void decoratedWhiteSpaceStillOverflows() throws Exception {
        assertTrue(overflowEvents("space", "background-color=\"yellow\"") > 0);
        assertTrue(overflowEventsBelowTheBand("space", "background-color=\"yellow\"") > 0);
        assertTrue(overflowEventsBelowTheBand("space", "border=\"0.5pt solid black\"") > 0);
        assertTrue(overflowEventsOfOneSpace("text-decoration=\"underline\"") > 0);
        assertEquals(0, overflowEventsOfOneSpace(""));
    }

    /**
     * a paragraph below the band 1.3pt wide holding one preserved space, of these attributes: corpus 2823's shape, a
     * table cell narrower than its one space (2823's is centred, which with assertions on had failed one in
     * {@code TextLayoutManager.addAreas}, Apache's fault: {@code CentredLineOverflowTestCase}, fop/CR-042)
     */
    private static int overflowEventsOfOneSpace(String blockAttrs) throws Exception {
        return overflowEvents(141.65, 150, words(200) + "</fo:block><fo:block " + WORD + " end-indent=\"450pt\""
                + " white-space-treatment=\"preserve\" " + blockAttrs + "> ");
    }

    /** a word of 30 characters, 180pt: wider than either 141.65pt segment, narrower than the column */
    private static final String LONG_WORD = "abcdefghijklmnopqrstuvwxyzabcd";

    /**
     * Round 3, G2: a paragraph in the band that opens with a word wider than every segment. Word sets the word on
     * the first line below the object, the band's lines after the paragraph before left empty. The skip rule's
     * restart lost a paragraph's first box: the word was not measured in the right segment, and was drawn there,
     * past it (fop/CR-024 §13.9 item 7).
     */
    @Test
    public void paragraphOpeningWithAWordWiderThanEverySegmentGoesBelowTheObject() throws Exception {
        Document doc = layoutText(141.65, "abcde</fo:block><fo:block " + WORD + ">" + LONG_WORD + " " + words(30));
        Element line = lineHolding(doc, LONG_WORD);
        assertNotNull(line);
        assertEquals("the word's line is below the object, the column's width", "451300", line.getAttribute("ipd"));
        assertTrue(gap(line) == null);
    }

    /**
     * The same word opening the band's first line, with no break before it beside the band: the band clears for
     * it, as for a table wider than the room (§11.20), and the line is the first below the object (§13.9 item 7).
     */
    @Test
    public void bandOpeningWithAWordWiderThanEverySegmentClears() throws Exception {
        Document doc = layoutText(141.65, LONG_WORD + " " + words(30));
        Element line = lineHolding(doc, LONG_WORD);
        assertNotNull(line);
        assertEquals("the word's line is below the object, the column's width", "451300", line.getAttribute("ipd"));
        assertTrue(gap(line) == null);
    }

    /** the block attributes docx4j writes with its tabs: no custom stop, defaults every 36pt, no indent */
    private static final String TABS = "docx4j:tabs=\"\" docx4j:tab-default=\"720\" docx4j:tab-ind=\"0:0:.\"";

    /** a leading tab docx4j measured against the paragraph's start, as it writes it on fixed-tab-beside-obstacle */
    private static String fixedTab(double length) {
        return "<fo:leader docx4j:tab=\"fixed\" leader-length=\"" + length + "pt\" leader-pattern=\"space\"/>";
    }

    /** @return the left offsets of the line's enclosing block areas, a block narrowed to a segment's among them */
    private static int blockOffset(Element line) {
        int x = 0;
        for (Node n = line.getParentNode(); n instanceof Element; n = n.getParentNode()) {
            String off = ((Element) n).getAttribute("left-offset");
            x += off.isEmpty() ? 0 : Integer.parseInt(off);
        }
        return x;
    }

    /** @return the x, from the column's start, of the line's first area holding the word */
    private static int columnX(Element line, String word) {
        return blockOffset(line) + xOf(line, word);
    }

    /** @return the end, from the column's start, of the line's last area */
    private static int lineEnd(Element line) {
        int x = blockOffset(line) + startIndent(line);
        for (Node n = line.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) {
                String ipd = ((Element) n).getAttribute("ipd");
                x += ipd.isEmpty() ? 0 : Integer.parseInt(ipd);
            }
        }
        return x;
    }

    /**
     * Word's fb50-leading probe, K1 and K3 (fop/CR-024 §13.10): a 10pt left gap is under the minimum, so the
     * band is one segment from 178pt, laid as an intrusion. A leading tab goes to the first stop past the segment's
     * start, from the margin: a custom stop at 100pt, under the object, is skipped, and the default 180pt is taken.
     * docx4j's own length, 36pt from the paragraph's start, put the text at 214pt.
     */
    @Test
    public void fixedLeadingTabBesideAOneSegmentBandIsMeasuredFromTheMargin() throws Exception {
        Document doc = layout(10, "docx4j:tabs=\"2000:left:none\" docx4j:tab-default=\"720\" docx4j:tab-ind=\"0:0:.\"",
                fixedTab(36) + "bbbbb " + words(30), true);
        Element line = lineHolding(doc, "bbbbb");
        assertNotNull(line);
        assertEquals(180000, columnX(line, "bbbbb"));
    }

    /** Below the band the same tab keeps its length, 50pt, where measured it would reach the stop at 72pt. */
    @Test
    public void fixedLeadingTabKeepsItsLengthOutsideTheBand() throws Exception {
        Document doc = layoutText(141.65, words(200) + "</fo:block><fo:block " + WORD + " " + TABS + ">"
                + fixedTab(50) + "bbbbb");
        Element line = lineHolding(doc, "bbbbb");
        assertNotNull(line);
        assertTrue(gap(line) == null);
        assertEquals(50000, columnX(line, "bbbbb"));
    }

    /**
     * K7: the tab and a 60pt word do not fit the 40pt left gap, so the line goes to the right segment, from 208pt,
     * where the tab is measured again and takes the first stop there, 216pt. The restart after the skip resumed
     * past the tab, which was drawn at its old 36pt, and the line ran past the column.
     */
    @Test
    public void leadingTabAfterTheSkipIsMeasuredInTheNextSegment() throws Exception {
        Document doc = layout(40, TABS, fixedTab(36) + "bbbbbbbbbb " + words(30), true);
        Element line = lineHolding(doc, "bbbbbbbbbb");
        assertNotNull(line);
        assertEquals(216000, columnX(line, "bbbbbbbbbb"));
        assertTrue(lineEnd(line) <= 451300);
    }

    /**
     * Q7: a 60pt picture opening the paragraph does not fit the 40pt left gap; Word sets it as a word, at the right
     * segment's start, 208pt, its text after it (the text area from 268pt, its leading space in it). The restart
     * resumed past the picture, and the line was broken as if it were not there, past the column.
     */
    @Test
    public void leadingPictureAfterTheSkipIsSetInTheNextSegment() throws Exception {
        String picture = "<fo:instream-foreign-object content-width=\"60pt\" content-height=\"10pt\">"
                + "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"60pt\" height=\"10pt\"/>"
                + "</fo:instream-foreign-object>";
        Document doc = layoutText(40, picture + " bbbbb " + words(30));
        Element line = lineHolding(doc, "bbbbb");
        assertNotNull(line);
        assertEquals(268000, columnX(line, "bbbbb"));
        assertTrue(lineEnd(line) <= 451300);
    }

    @Test
    public void fopLayoutStaysOnePiece() throws Exception {
        List<Element> lines = lines(layout(141.65, "", false));
        for (Element l : lines) {
            assertFalse(gap(l) != null);
        }
    }
}
