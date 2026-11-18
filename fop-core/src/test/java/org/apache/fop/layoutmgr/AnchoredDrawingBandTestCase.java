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
 * Apache FOP 2.12: hook anchored-drawing-band, a word processor's drawing placed once, kept below the flow's top, its
 * band meeting the page's first line (fop/CR-050). See README.md, "Changes from Apache FOP 2.11". */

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

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Hook anchored-drawing-band (fop/CR-050, Enterprise CR-001 §6.6 items 78 and 79): a wrapped drawing marked
 * {@code docx4j:anchored-band="word"} is placed once, from where its paragraph lies before its own band applies; one
 * relative to its paragraph is kept below the flow's top less its stated effect extent ({@code docx4j:top-clamp}); and
 * every line its band meets goes below it, or beside it for square wrap, the page's first line too. A paragraph's
 * drawings are placed in turn. The page is Word's rounds' (anchor-top, cr050-probes): 544pt square, margins 36pt, a
 * 12pt label line, then the anchor's paragraph; each drawing 200 by 100pt. Courier 10pt on a 12pt line. The places
 * are Word's, read from its PDFs (CR-050 §1 and §10), in the flow's millipoints from the body's top unless stated.
 */
public class AnchoredDrawingBandTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"exact\"";

    private static String open(boolean word) {
        return "<fo:block font-family=\"Courier\" font-size=\"10pt\" line-height=\"12pt\"" + (word ? WORD : "") + ">";
    }

    /** a 200 by 100pt drawing in its holder, top and left from the holder, or in the page where fixed */
    private static String drawing(String position, String top, String left, String wrap, String distances,
            String clamp, boolean marked) {
        return "<fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"" + position + "\" top=\"" + top + "\" left=\"" + left
                + "\" width=\"200pt\" height=\"100pt\" overflow=\"visible\""
                + (wrap == null ? "" : " fox:wrap=\"" + wrap + "\"")
                + ("square".equals(wrap) ? " fox:wrap-sides=\"both\"" : "")
                + " fox:wrap-distances=\"" + distances + "\""
                + (marked ? " docx4j:anchored-band=\"word\"" : "")
                + (marked && clamp != null ? " docx4j:top-clamp=\"" + clamp + "\"" : "")
                + "><fo:block>X</fo:block></fo:block-container></fo:block-container>";
    }

    /** a drawing relative to its paragraph, top and bottom, its stated effect top both its distance and its clamp */
    private static String anchored(String top, String effect) {
        return drawing("absolute", top, "0pt", "top-and-bottom", effect + " 0pt 0pt 0pt", effect, true);
    }

    /** the label, the anchor's paragraph holding the drawings, and two paragraphs after it */
    private static String body(boolean word, String label, String drawings) {
        return open(word) + label + "</fo:block>" + open(word) + drawings + "Anchor paragraph.</fo:block>"
                + open(word) + "AFTER one.</fo:block>" + open(word) + "AFTER two.</fo:block>";
    }

    private static String fo(String body, String header) {
        String master = header == null
                ? "<fo:simple-page-master master-name=\"m\" page-width=\"544pt\" page-height=\"544pt\" margin=\"36pt\">"
                        + "<fo:region-body/></fo:simple-page-master>"
                : "<fo:simple-page-master master-name=\"m\" page-width=\"544pt\" page-height=\"544pt\""
                        + " margin-top=\"18pt\" margin-bottom=\"36pt\" margin-left=\"36pt\" margin-right=\"36pt\">"
                        + "<fo:region-body margin-top=\"18pt\"/><fo:region-before extent=\"272pt\""
                        + " fox:extent=\"measured\"/></fo:simple-page-master>";
        return "<fo:root " + NS + "><fo:layout-master-set>" + master + "</fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\">"
                + (header == null ? "" : "<fo:static-content flow-name=\"xsl-region-before\">" + header
                        + "</fo:static-content>")
                + "<fo:flow flow-name=\"xsl-region-body\">" + body + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static Document areaTree(String fo, boolean word) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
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
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** A line of the flow: its text, its line box's top in the flow, its block's offset from the column's start. */
    private static final class Line {
        private final String text;
        private final int y;
        private final int left;

        Line(String text, int y, int left) {
            this.text = text;
            this.y = y;
            this.left = left;
        }
    }

    /** A drawing's viewport: how it is positioned, and where. */
    private static final class Drawing {
        private final String positioning;
        private final int top;
        private final int left;
        private final int page;

        Drawing(String positioning, int top, int left, int page) {
            this.positioning = positioning;
            this.top = top;
            this.left = left;
            this.page = page;
        }
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    private static int bpda(Element e) {
        return e.hasAttribute("bpda") ? intAttr(e, "bpda") : intAttr(e, "bpd");
    }

    /** the lines of a block-level area's children, stacked; a positioned block takes no room in the flow */
    private static int stack(Element parent, int y0, int left0, List<Line> out) {
        int y = y0;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            Element e = (Element) n;
            if ("block".equals(e.getLocalName())) {
                if (e.hasAttribute("positioning")) {
                    continue;
                }
                // a block's allocation holds its spaces; its children begin below its space-before
                stack(e, y + intAttr(e, "space-before"), left0 + intAttr(e, "left-offset"), out);
                y += bpda(e);
            } else if ("lineArea".equals(e.getLocalName())) {
                out.add(new Line(e.getTextContent().replaceAll("\\s+", " ").trim(), y, left0));
                y += bpda(e);
            }
        }
        return y;
    }

    /** the lines with text of each page's flow, in order */
    private static List<List<Line>> lines(Document doc) {
        List<List<Line>> pages = new ArrayList<List<Line>>();
        NodeList flows = doc.getElementsByTagName("flow");
        for (int i = 0; i < flows.getLength(); i++) {
            List<Line> all = new ArrayList<Line>();
            stack((Element) flows.item(i), 0, 0, all);
            List<Line> withText = new ArrayList<Line>();
            for (Line l : all) {
                if (l.text.length() > 0) {
                    withText.add(l);
                }
            }
            pages.add(withText);
        }
        return pages;
    }

    /** the 200pt drawings' viewports, in page order */
    private static List<Drawing> drawings(Document doc) {
        List<Drawing> out = new ArrayList<Drawing>();
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            NodeList blocks = ((Element) pages.item(p)).getElementsByTagName("block");
            for (int i = 0; i < blocks.getLength(); i++) {
                Element b = (Element) blocks.item(i);
                if (b.hasAttribute("positioning")
                        && ("200000".equals(b.getAttribute("ipd")) || "100000".equals(b.getAttribute("ipd"))
                            || "350000".equals(b.getAttribute("ipd")))) {
                    out.add(new Drawing(b.getAttribute("positioning"), intAttr(b, "top-position"),
                            intAttr(b, "left-position"), p));
                }
            }
        }
        return out;
    }

    private static Line line(List<Line> lines, String start) {
        for (Line l : lines) {
            if (l.text.startsWith(start)) {
                return l;
            }
        }
        throw new AssertionError("no line starting \"" + start + "\" in " + texts(lines));
    }

    private static String texts(List<Line> lines) {
        StringBuilder sb = new StringBuilder();
        for (Line l : lines) {
            sb.append('[').append(l.text).append(" @").append(l.y).append(" +").append(l.left).append(']');
        }
        return sb.toString();
    }

    private static final String LABEL = "LABEL line";

    /** the drawing's top in the page, and the label's and the anchor's line tops in the flow, page 1 */
    private static void assertPlaces(Document doc, int drawingTop, int labelY, int anchorY) {
        List<Drawing> d = drawings(doc);
        assertEquals(1, d.size());
        assertEquals("fixed", d.get(0).positioning);
        assertEquals("the drawing's top in the page", drawingTop, d.get(0).top);
        assertEquals("the drawing's start edge in the page", 36000, d.get(0).left);
        List<Line> p1 = lines(doc).get(0);
        assertEquals("the label: " + texts(p1), labelY, line(p1, "LABEL").y);
        assertEquals("the anchor's paragraph: " + texts(p1), anchorY, line(p1, "Anchor").y);
        assertEquals(anchorY + 12000, line(p1, "AFTER one").y);
    }

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.ANCHORED_DRAWING_BAND));
    }

    /** an02: +0, a stated effect top of 6pt, the band 42 to 148 over the label: the label below, the drawing at 48 */
    @Test
    public void an02BandOverTheLabel() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            assertPlaces(areaTree(fo(body(word, LABEL, anchored("0pt", "6pt")), null), word), 48000, 112000, 124000);
        }
    }

    /** an01: a stated effect top of 103pt clamps the drawing to 36 + 103; the label below its band, at 239 */
    @Test
    public void an01ClampedToTheFlowTop() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            assertPlaces(areaTree(fo(body(word, LABEL, anchored("0pt", "103pt")), null), word), 139000, 203000,
                    215000);
        }
    }

    /** an05: 30pt above its paragraph, nothing stated: clamped to the flow's top, 36, the label at 136 */
    @Test
    public void an05AboveTheParagraphClamped() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            assertPlaces(areaTree(fo(body(word, LABEL, anchored("-30pt", "0pt")), null), word), 36000, 100000,
                    112000);
        }
    }

    /** an03: a label of two lines puts the paragraph at 60, the drawing there unclamped; the label goes below whole */
    @Test
    public void an03TwoLineLabelBelowWhole() throws Exception {
        String label = "LABEL that runs past the column's end at Courier 10pt, so that it takes a second line of"
                + " text before the anchor";
        for (boolean word : new boolean[] {false, true}) {
            Document doc = areaTree(fo(body(word, label, anchored("0pt", "20pt")), null), word);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 124000, p1.get(0).y);
            assertEquals(texts(p1), 136000, p1.get(1).y);
            assertPlaces(doc, 60000, 124000, 148000);
        }
    }

    /** an04: page-relative at page +10 (fixed): the label below its band, at 110 */
    @Test
    public void an04PageRelative() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String fixed = drawing("fixed", "10pt", "36pt", "top-and-bottom", "0pt 0pt 0pt 0pt", null, true);
            assertPlaces(areaTree(fo(body(word, LABEL, fixed), null), word), 10000, 74000, 86000);
        }
    }

    /** c04: a wrap distance of 20pt with the stated 20: the clamp takes the stated top alone, the drawing at 56 */
    @Test
    public void c04DistanceNotInTheClamp() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String d = drawing("absolute", "0pt", "0pt", "top-and-bottom", "40pt 0pt 0pt 0pt", "20pt", true);
            assertPlaces(areaTree(fo(body(word, LABEL, d), null), word), 56000, 120000, 132000);
        }
    }

    /** c06: a header of four lines from 18 runs past the margin to 66: the clamp is to the body as laid out */
    @Test
    public void c06ClampBelowAHeaderPastTheMargin() throws Exception {
        StringBuilder header = new StringBuilder();
        for (int i = 1; i <= 4; i++) {
            header.append(open(false)).append("HEADER LINE ").append(i).append("</fo:block>");
        }
        for (boolean word : new boolean[] {false, true}) {
            Document doc = areaTree(fo(body(word, LABEL, anchored("0pt", "103pt")), header.toString()), word);
            List<Drawing> d = drawings(doc);
            assertEquals(1, d.size());
            assertEquals("66 + 103", 169000, d.get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 203000, line(p1, "LABEL").y);
        }
    }

    /** c01 to c03: square, the band's lines beside it, the label's too, at the room's end */
    @Test
    public void c01SquareClampedTheLabelBeside() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String d = drawing("absolute", "0pt", "0pt", "square", "103pt 0pt 0pt 0pt", "103pt", true);
            Document doc = areaTree(fo(body(word, LABEL, d), null), word);
            List<Drawing> dr = drawings(doc);
            assertEquals(139000, dr.get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 0, line(p1, "LABEL").y);
            assertEquals("beside: " + texts(p1), 200000, line(p1, "LABEL").left);
            assertEquals(texts(p1), 12000, line(p1, "Anchor").y);
            assertEquals(texts(p1), 200000, line(p1, "Anchor").left);
        }
    }

    /** c03: square, +0, t=6: no clamp; the band from 42 over the label, which goes beside */
    @Test
    public void c03SquareBandOverTheLabel() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String d = drawing("absolute", "0pt", "0pt", "square", "6pt 0pt 0pt 0pt", "6pt", true);
            Document doc = areaTree(fo(body(word, LABEL, d), null), word);
            assertEquals(48000, drawings(doc).get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 200000, line(p1, "LABEL").left);
        }
    }

    /**
     * c08: two drawings in one paragraph, placed in turn: A (+0, t=103) at 139, its band moving the label to 239 and
     * the paragraph to 251; B (+150, at x 240) from there, at 401.
     */
    @Test
    public void c08TwoDrawingsInTurn() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String two = anchored("0pt", "103pt")
                    + drawing("absolute", "150pt", "240pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
            Document doc = areaTree(fo(body(word, LABEL, two), null), word);
            List<Drawing> d = drawings(doc);
            assertEquals(2, d.size());
            assertEquals(139000, d.get(0).top);
            assertEquals(401000, d.get(1).top);
            assertEquals(276000, d.get(1).left);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 203000, line(p1, "LABEL").y);
            assertEquals(texts(p1), 215000, line(p1, "Anchor").y);
        }
    }

    /**
     * c09: A (t=30) clamped to 66, its band to 166 moving the label there and the paragraph to 178; B (t=60) at 178,
     * its band from 118 moving the label again, to 278; A stays.
     */
    @Test
    public void c09SecondBandMovesTheLabelAgain() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String two = anchored("0pt", "30pt")
                    + drawing("absolute", "0pt", "240pt", "top-and-bottom", "60pt 0pt 0pt 0pt", "60pt", true);
            Document doc = areaTree(fo(body(word, LABEL, two), null), word);
            List<Drawing> d = drawings(doc);
            assertEquals(2, d.size());
            assertEquals(66000, d.get(0).top);
            assertEquals(178000, d.get(1).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 242000, line(p1, "LABEL").y);
            assertEquals(texts(p1), 254000, line(p1, "Anchor").y);
        }
    }

    /**
     * Two paragraphs' drawings: the first, +12 from its paragraph at 12, has its band 24 to 124 over the line before
     * the second's paragraph, AFTER one, which goes below it to 124; the second paragraph follows, to 136, and its
     * drawing is placed from there, at page 172, its band moving its line again, to 236. Placed where its holder
     * first lay, it would be at 72 (CR-050 §16: a drawing waits for a band that moves the line before its paragraph).
     */
    @Test
    public void drawingsOfTwoParagraphsInTurn() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String a = drawing("absolute", "12pt", "0pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
            String b = drawing("absolute", "0pt", "240pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
            String body = body(word, LABEL, a).replace("AFTER two.", b + "Second anchor.");
            Document doc = areaTree(fo(body, null), word);
            List<Drawing> d = drawings(doc);
            assertEquals(2, d.size());
            assertEquals(60000, d.get(0).top);
            assertEquals(172000, d.get(1).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 124000, line(p1, "AFTER one").y);
            assertEquals(texts(p1), 236000, line(p1, "Second anchor").y);
        }
    }

    /** Five plain lines, then a paragraph holding the given drawings, and a line after it. */
    private static String midPage(boolean word, String drawings) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(open(word)).append("Plain line ").append(i).append("</fo:block>");
        }
        return sb.append(open(word)).append(drawings).append("Anchor paragraph.</fo:block>").append(open(word))
                .append("AFTER one.</fo:block>").toString();
    }

    /**
     * Two drawings in one paragraph mid-page, the paragraph at 96: their bands meet only the paragraph's own lines,
     * so neither moves its top, and both are placed from it, at their offsets, as Word bands them (docx4j's round
     * anchor-side-by-side). sb01's shape, +6 and +8 at x 0 and 240 (its +10 and +12 would start below Courier's text
     * here): at 102 and 104, the line at 204. sb02: both +0 at x 0
     * and 150, overlapping by 50, both at 96, the line at 196; r97 put the second at 196, below the first
     * (CR-050 §16).
     */
    @Test
    public void twoDrawingsInOneParagraphMidPage() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String sb01 = drawing("absolute", "6pt", "0pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true)
                    + drawing("absolute", "8pt", "240pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
            Document doc = areaTree(fo(midPage(word, sb01), null), word);
            assertEquals(102000, drawings(doc).get(0).top);
            assertEquals(104000, drawings(doc).get(1).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 168000, line(p1, "Anchor").y);
            String sb02 = drawing("absolute", "0pt", "0pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true)
                    + drawing("absolute", "0pt", "150pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
            doc = areaTree(fo(midPage(word, sb02), null), word);
            assertEquals(96000, drawings(doc).get(0).top);
            assertEquals(96000, drawings(doc).get(1).top);
            p1 = lines(doc).get(0);
            assertEquals(texts(p1), 160000, line(p1, "Anchor").y);
        }
    }

    /**
     * A band in a span="all" block followed by two columns, marked or not: the list read again after the band's edge
     * is the block's, in one column, and the paragraphs after it are laid in two. The span was taken from the
     * context, which had been read to the change to two columns, and the paragraphs were laid in the block's one
     * column (corpus 3236 at docx4j-cc's gate b533; fop/CR-050 §12).
     */
    @Test
    public void bandInASpanAllBlockBeforeTwoColumns() throws Exception {
        StringBuilder columns = new StringBuilder();
        for (int i = 0; i < 30; i++) {
            columns.append(open(false)).append("COLUMN text ").append(i + 1).append("</fo:block>");
        }
        for (boolean word : new boolean[] {false, true}) {
            for (boolean marked : new boolean[] {false, true}) {
                String d = drawing("absolute", "0pt", "0pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", marked);
                String fo = "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\""
                        + " page-width=\"544pt\" page-height=\"544pt\" margin=\"36pt\"><fo:region-body"
                        + " column-count=\"2\" column-gap=\"36pt\"/></fo:simple-page-master></fo:layout-master-set>"
                        + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                        + "<fo:block span=\"all\">" + body(word, LABEL, d) + "</fo:block>" + columns
                        + "</fo:flow></fo:page-sequence></fo:root>";
                Document doc = areaTree(fo, word);
                NodeList all = doc.getElementsByTagName("lineArea");
                int seen = 0;
                for (int i = 0; i < all.getLength(); i++) {
                    Element l = (Element) all.item(i);
                    if (l.getTextContent().trim().startsWith("COLUMN")) {
                        seen++;
                        assertTrue("in a column of 218pt (word " + word + ", marked " + marked + "): "
                                + l.getAttribute("ipd"), intAttr(l, "ipd") <= 218000);
                    } else if (l.getTextContent().trim().startsWith("AFTER two")) {
                        assertEquals("the block in one column", 472000, intAttr(l, "ipd"));
                    }
                }
                assertEquals(30, seen);
            }
        }
    }

    private static final String BEFORE_24 = " space-before=\"24pt\" space-before.conditionality=\"retain\"";

    /**
     * cr050-space s01: a label with 24pt before (kept at the page's top, s00) puts the anchor's paragraph at 72; the
     * drawing (+0, t=6) there, its band 66 to 172; the label goes below it and keeps its space, at 196.
     */
    @Test
    public void s01LabelKeepsItsSpaceBelowTheBand() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String body = body(word, LABEL, anchored("0pt", "6pt")).replaceFirst(">", BEFORE_24 + ">");
            Document doc = areaTree(fo(body, null), word);
            assertEquals(72000, drawings(doc).get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 160000, line(p1, "LABEL").y);
            assertEquals(texts(p1), 172000, line(p1, "Anchor").y);
        }
    }

    /**
     * cr050-space s03: the anchor's own paragraph first on the page with 24pt before: Word measures the drawing (+0,
     * t=6) from the paragraph's top above its space, 36, clamped to 42; the paragraph's line goes below the band, 36
     * to 142, and keeps its space, at 166.
     */
    @Test
    public void s03MeasuredFromAboveTheSpaceBefore() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String body = open(word).replace(">", BEFORE_24 + ">") + anchored("0pt", "6pt") + "Anchor paragraph."
                    + "</fo:block>" + open(word) + "AFTER one.</fo:block>";
            Document doc = areaTree(fo(body, null), word);
            assertEquals(42000, drawings(doc).get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 130000, line(p1, "Anchor").y);
            assertEquals(texts(p1), 142000, line(p1, "AFTER one").y);
        }
    }

    /**
     * Five plain lines, the fifth with a space after, then the anchor's paragraph with a space before, holding a
     * drawing, top and bottom, nothing stated; a label with its own space before between them when given.
     */
    private static String shareBody(boolean word, int after, int labelBefore, int before, String top) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(open(word).replace(">", i == 5 ? " space-after=\"" + after + "pt\">" : ">"))
                    .append("Plain line ").append(i).append("</fo:block>");
        }
        if (labelBefore > 0) {
            sb.append(open(word).replace(">", " space-before=\"" + labelBefore + "pt\">"))
                    .append("LABEL line</fo:block>");
        }
        sb.append(open(word).replace(">", " space-before=\"" + before + "pt\">"))
                .append(drawing("absolute", top, "0pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true))
                .append("Anchor paragraph.</fo:block>").append(open(word)).append("AFTER one.</fo:block>");
        return sb.toString();
    }

    /**
     * Round cr050-share: the gap between two paragraphs is the greater of the space after and the space before, and
     * the paragraph's share of it is the rest after the space after. A drawing is measured from above the share, and
     * a paragraph its band pushes keeps only its share below it. Line 5's foot is at page 96.
     * p01, after 12 before 24: the picture at 108, the anchor at the foot plus 12, 220.
     * p02, after 24 before 12: the picture at 120, the anchor at the foot, 220.
     * p03, after 18 before 18: the picture at 114, the anchor at the foot, 214.
     * p04, after 18, a label with 24 before, the picture -30 from the anchor's paragraph (its holder at 132): the
     * picture at 102, the label pushed to its foot plus 6, 208, the anchor at 220.
     * The spaces mid-page as docx4j writes them, not retained: a retained space-before is lost by a block read
     * again after a band's edge mid-page (CR-024's restart; §13).
     */
    @Test
    public void shareOfTheGap() throws Exception {
        int[][] cases = {
            // after, label's before, before, top, picture, anchor's line in the page, label's line or 0
            {12, 0, 24, 0, 108, 220, 0},
            {24, 0, 12, 0, 120, 220, 0},
            {18, 0, 18, 0, 114, 214, 0},
            {18, 24, 0, -30, 102, 220, 208},
        };
        for (boolean word : new boolean[] {false, true}) {
            for (int[] c : cases) {
                String name = "after " + c[0] + " label " + c[1] + " before " + c[2] + " (word " + word + ")";
                Document doc = areaTree(fo(shareBody(word, c[0], c[1], c[2], c[3] + "pt"), null), word);
                assertEquals(name, c[4] * 1000, drawings(doc).get(0).top);
                List<Line> p1 = lines(doc).get(0);
                assertEquals(name + ": " + texts(p1), (c[5] - 36) * 1000, line(p1, "Anchor").y);
                if (c[6] > 0) {
                    assertEquals(name + ": " + texts(p1), (c[6] - 36) * 1000, line(p1, "LABEL").y);
                }
            }
        }
    }

    /** a marked drawing as {@link #drawing}, with docx4j:allow-overlap="0" */
    private static String noOverlap(String position, String top, String left) {
        String clamp = "fixed".equals(position) ? null : "0pt";
        String marked = drawing(position, top, left, "top-and-bottom", "0pt 0pt 0pt 0pt", clamp, true);
        String band = "docx4j:anchored-band=\"word\"";
        return marked.replace(band, band + " docx4j:allow-overlap=\"0\"");
    }

    /**
     * Word's round cr050-overlap: a pair in one paragraph mid-page at x 0 and 150, overlapping by 50. Where either says
     * allowOverlap="0", Word moves the later one right to the earlier one's edge, at its height (o01 to o03 at 236);
     * relative to the page too (o05, at page y 100). With both allowing it, they overlap (sb02, at 186). CR-050 §16.
     */
    @Test
    public void allowOverlapMovesTheLaterRight() throws Exception {
        String a = drawing("absolute", "0pt", "0pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
        String b = drawing("absolute", "0pt", "150pt", "top-and-bottom", "0pt 0pt 0pt 0pt", "0pt", true);
        String[][] cases = {
            // the pair, the second's x in the page, the line's top in the flow
            {noOverlap("absolute", "0pt", "0pt") + noOverlap("absolute", "0pt", "150pt"), "236000", "160000"},
            {a + noOverlap("absolute", "0pt", "150pt"), "236000", "160000"},
            {noOverlap("absolute", "0pt", "0pt") + b, "236000", "160000"},
            {a + b, "186000", "160000"},
            {noOverlap("fixed", "100pt", "36pt") + noOverlap("fixed", "100pt", "186pt"), "236000", "164000"},
        };
        for (boolean word : new boolean[] {false, true}) {
            for (String[] c : cases) {
                Document doc = areaTree(fo(midPage(word, c[0]), null), word);
                List<Drawing> d = drawings(doc);
                assertEquals(2, d.size());
                assertEquals(36000, d.get(0).left);
                assertEquals("the second's x (word " + word + ")", Integer.parseInt(c[1]), d.get(1).left);
                assertEquals(d.get(0).top, d.get(1).top);
                List<Line> p1 = lines(doc).get(0);
                assertEquals(texts(p1), Integer.parseInt(c[2]), line(p1, "Anchor").y);
            }
        }
    }

    /**
     * Word's round cr050-overlap2, allowOverlap="0" on both: the later drawing goes to the earlier one's right edge
     * where it fits, whichever side it overlaps from (d01: 100 wide, from the left, to 322); else to its left edge
     * (r01: 200 wide, no room right, to 108); else below it at its own x (r02: no room either side, to 196, the line
     * below its band at 296). CR-050 §16.
     */
    @Test
    public void allowOverlapRightLeftOrBelow() throws Exception {
        String[][] cases = {
            // A's left, B's left, width; B's x and top in the page; the line's top in the flow
            {"186pt", "136pt", "100pt", "322000", "96000", "160000"},
            {"272pt", "222pt", "200pt", "108000", "96000", "160000"},
            {"136pt", "100pt", "200pt", "136000", "196000", "260000"},
        };
        for (boolean word : new boolean[] {false, true}) {
            for (String[] c : cases) {
                String pair = (noOverlap("absolute", "0pt", c[0]) + noOverlap("absolute", "0pt", c[1]))
                        .replace("width=\"200pt\"", "width=\"" + c[2] + "\"");
                Document doc = areaTree(fo(midPage(word, pair), null), word);
                List<Drawing> d = drawings(doc);
                assertEquals(2, d.size());
                String name = "A " + c[0] + " B " + c[1] + " (word " + word + ")";
                assertEquals(name, 96000, d.get(0).top);
                assertEquals(name, Integer.parseInt(c[3]), d.get(1).left);
                assertEquals(name, Integer.parseInt(c[4]), d.get(1).top);
                List<Line> p1 = lines(doc).get(0);
                assertEquals(name + ": " + texts(p1), Integer.parseInt(c[5]), line(p1, "Anchor").y);
            }
        }
    }

    /**
     * fop/CR-051, Word's round cr050-frame, f02: an unmarked frame relative to the page at y 100, its band 100 to 200,
     * in a paragraph of its own after line 5 (18 after), then a paragraph with 24 before, which the band pushes below
     * it: at its foot plus its share, 6, at 206, where CR-024 kept the whole 24.
     */
    @Test
    public void frameBandPushedParagraphKeepsItsShare() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= 5; i++) {
                sb.append(open(word).replace(">", i == 5 ? " space-after=\"18pt\">" : ">"))
                        .append("Plain line ").append(i).append("</fo:block>");
            }
            sb.append(open(word)).append(drawing("fixed", "100pt", "36pt", "top-and-bottom", "0pt 0pt 0pt 0pt",
                    null, false)).append("</fo:block>");
            sb.append(open(word).replace(">", " space-before=\"24pt\">")).append("Anchor paragraph.</fo:block>")
                    .append(open(word)).append("AFTER one.</fo:block>");
            Document doc = areaTree(fo(sb.toString(), null), word);
            assertEquals(100000, drawings(doc).get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals("word " + word + ": " + texts(p1), 170000, line(p1, "Anchor").y);
        }
    }

    /**
     * Word's round cr050-fits: the move off an earlier drawing fits where it stays on the page, in the margin if need
     * be, not only in the column (36 to 508 on the 544pt page). cp01: B (100) beside A at 336 goes right to 436, past
     * the column. cp02: A 350 wide from 86, B to its right at 436. cp03: A from 108 to 458, no room right on the page,
     * so B goes left to 8 (CR-050 §17).
     */
    @Test
    public void allowOverlapFitsOnThePage() throws Exception {
        String[][] cases = {
            // A's left and width, B's left and width, B's x in the page
            {"300pt", "100pt", "280pt", "100pt", "436000"},
            {"50pt", "350pt", "120pt", "100pt", "436000"},
            {"72pt", "350pt", "200pt", "100pt", "8000"},
        };
        for (boolean word : new boolean[] {false, true}) {
            for (String[] c : cases) {
                String w = "width=\"200pt\"";
                String pair = noOverlap("absolute", "0pt", c[0]).replace(w, "width=\"" + c[1] + "\"")
                        + noOverlap("absolute", "0pt", c[2]).replace(w, "width=\"" + c[3] + "\"");
                Document doc = areaTree(fo(midPage(word, pair), null), word);
                List<Drawing> d = drawings(doc);
                assertEquals(2, d.size());
                String name = "A " + c[0] + " B " + c[2] + " (word " + word + ")";
                assertEquals(name, Integer.parseInt(c[4]), d.get(1).left);
                assertEquals(name, 96000, d.get(1).top);
            }
        }
    }

    /** unmarked, an02's shape: as before, the label stays and the drawing goes with its holder (CR-024) */
    @Test
    public void unmarkedAsBefore() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String d = drawing("absolute", "0pt", "0pt", "top-and-bottom", "6pt 0pt 0pt 0pt", "6pt", false);
            Document doc = areaTree(fo(body(word, LABEL, d), null), word);
            assertEquals("absolute", drawings(doc).get(0).positioning);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(texts(p1), 0, line(p1, "LABEL").y);
            assertEquals(texts(p1), 112000, line(p1, "Anchor").y);
        }
    }

    /** marked with no wrap: no band, no clamp; nothing moves (a guard: no wrap registers no obstacle) */
    @Test
    public void markedWithNoWrapMovesNothing() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String d = drawing("absolute", "-30pt", "0pt", null, "0pt 0pt 0pt 0pt", "0pt", true);
            Document doc = areaTree(fo(body(word, LABEL, d), null), word);
            assertEquals("absolute", drawings(doc).get(0).positioning);
            assertEquals(-30000, drawings(doc).get(0).top);
            List<Line> p1 = lines(doc).get(0);
            assertEquals(0, line(p1, "LABEL").y);
            assertEquals(12000, line(p1, "Anchor").y);
        }
    }

    /**
     * A marked band that would cross the page's foot: the paragraph goes to the next page with its drawing
     * (CR-024 §13.9's deferral), settled there once, its label line kept on the page before.
     */
    @Test
    public void bandCrossingTheFootSettledOnTheNextPage() throws Exception {
        StringBuilder filler = new StringBuilder();
        for (int i = 0; i < 32; i++) {
            filler.append(open(false)).append("filler ").append(i + 1).append("</fo:block>");
        }
        for (boolean word : new boolean[] {false, true}) {
            String body = filler + body(word, LABEL, anchored("0pt", "0pt"));
            Document doc = areaTree(fo(body, null), word);
            List<Drawing> d = drawings(doc);
            assertEquals(1, d.size());
            assertEquals("on the second page", 1, d.get(0).page);
            assertEquals("fixed", d.get(0).positioning);
            List<Line> p2 = lines(doc).get(1);
            assertEquals("at the paragraph's top on the new page: " + texts(p2), 36000 + line(p2, "Anchor").y - 100000,
                    d.get(0).top);
        }
    }
}
