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
 * Apache FOP 2.12: hook obstacles-in-the-line, a page-anchored obstacle's band meeting the page's first line taking
 * the page's start as its edge (fop/CR-081, Enterprise CR-001 §6.6 item 113). See README.md, "Changes from Apache
 * FOP 2.11". */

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
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A page-anchored obstacle whose band meets the first line of its page: the line goes below the band, as every line
 * after it does (fop/CR-081, Enterprise CR-001 &#xa7;6.6 item 113; Word's round gold-w21, probes float-page-above-flow
 * and -two: a full-width table anchored to the page at the body's top, after 25 paragraphs). fop/CR-024 &#xa7;11.2's
 * rewind takes the first legal break after which a line crosses the band's top, which follows the page's first line;
 * the page's start was the edge only where it was a break and the band covered it. So the first line was left under
 * the band where the page begins an element list (page 1; a page a break-before starts) or where the band's top lies
 * within the line. fop/CR-050 had built the rule for a word processor's drawings alone.
 *
 * <p>Both modes. A4, a column of 451.3pt, Courier 10pt on 12pt lines, one line a paragraph. The obstacle is a fixed
 * container 100pt tall across the column, in a zero-height holder after the paragraphs as docx4j writes a page-anchored
 * table, square on both sides, 9pt either side: it clears the column, so a line meeting its band goes to its foot.</p>
 */
public class PageTopBandTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    /** A one-line paragraph, its run naming its document font as docx4j writes every run. */
    private static String para(String label, String attrs, boolean word) {
        return "<fo:block" + (word ? WORD : "") + attrs + "><fo:inline docx4j:font=\"Courier\">" + label
                + " abcde abcde</fo:inline></fo:block>";
    }

    private static String paras(String prefix, int from, int to, boolean word) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i <= to; i++) {
            sb.append(para(prefix + (i < 10 ? "0" : "") + i, "", word));
        }
        return sb.toString();
    }

    /** The holder and its fixed container, the band from page y top to top + 100pt, across the column. */
    private static String obstacle(double top) {
        return "<fo:block-container start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"fixed\" top=\"" + top + "pt\" left=\"72pt\""
                + " width=\"451.3pt\" height=\"100pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    private static Document layout(String flow, boolean word) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\""
                + " line-height=\"12pt\">" + flow + "</fo:flow></fo:page-sequence></fo:root>";
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    private static int bpda(Element e) {
        return e.hasAttribute("bpda") ? intAttr(e, "bpda") : intAttr(e, "bpd");
    }

    /** Each line's top in the flow, in mpt, keyed by its first word, stacked through the block-level areas. */
    private static int stack(Element parent, int y0, List<Object[]> out) {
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
                stack(e, y + intAttr(e, "space-before"), out);
                y += bpda(e);
            } else if ("lineArea".equals(e.getLocalName())) {
                String text = e.getTextContent().replaceAll("\\s+", " ").trim();
                if (text.length() > 0) {
                    out.add(new Object[] {text.split(" ")[0], y});
                }
                y += bpda(e);
            }
        }
        return y;
    }

    /** The top of the line beginning with a word on a page (1-based), or -1. */
    private static int top(Document doc, int page, String first) {
        List<Object[]> lines = new ArrayList<Object[]>();
        stack((Element) doc.getElementsByTagName("flow").item(page - 1), 0, lines);
        for (Object[] l : lines) {
            if (first.equals(l[0])) {
                return (Integer) l[1];
            }
        }
        return -1;
    }

    private static void assertTop(Document doc, int page, String first, int topMpt, boolean word) {
        assertEquals(first + "'s top on page " + page + (word ? ", Word mode" : ", FOP's layout"), topMpt,
                top(doc, page, first));
    }

    /**
     * gold-w21's float-page-above-flow (af-y1440): the band at the body's top on page 1, an element list's start, no
     * break: the first line goes to the band's foot, 100pt, with the rest; it was left at 0, under the band.
     */
    @Test
    public void aBandAtTheBodysTopOnTheFirstPage() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(paras("P", 1, 25, word) + obstacle(72) + paras("A", 1, 3, word), word);
            assertTop(doc, 1, "P01", 100000, word);
            assertTop(doc, 1, "P02", 112000, word);
            assertTop(doc, 1, "A01", 400000, word);
        }
    }

    /** af-y1600: the band's top 6pt down, within the first line: that line goes below it; it was laid before it. */
    @Test
    public void aBandWhoseTopLiesWithinTheFirstLine() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(paras("P", 1, 25, word) + obstacle(78), word);
            assertTop(doc, 1, "P01", 106000, word);
            assertTop(doc, 1, "P02", 118000, word);
        }
    }

    /** af-y1720's kind: a band whose top lies below the first two lines leaves them where they are. */
    @Test
    public void aBandBelowTheFirstLinesLeavesThem() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(paras("P", 1, 25, word) + obstacle(100), word);
            assertTop(doc, 1, "P01", 0, word);
            assertTop(doc, 1, "P02", 12000, word);
            assertTop(doc, 1, "P03", 128000, word);
        }
    }

    /**
     * af-pb: page 2 begins at a break-before, after a block with a space after it, and the band covers its top: the
     * list read again from that block's start. CR-050's test for a list begun at a flow child's start never matched a
     * block's break-before, the space resolver's position for it having lost the block, and the first line stayed.
     */
    @Test
    public void aBandAtTheTopOfAPageABreakBeforeStarts() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(para("P00", " space-after=\"10pt\"", word)
                    + para("P01", " break-before=\"page\"", word) + paras("P", 2, 25, word) + obstacle(72), word);
            assertTop(doc, 1, "P00", 0, word);
            assertTop(doc, 2, "P01", 100000, word);
            assertTop(doc, 2, "P02", 112000, word);
        }
    }

    /**
     * af-nat1600: page 2 begins at a natural break mid-list, and the band's top lies within its first line: the page's
     * start, a break, is the edge, where the line crossing the top was laid before it.
     */
    @Test
    public void aBandWhoseTopLiesWithinTheFirstLineAfterANaturalBreak() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(paras("F", 1, 58, word) + paras("P", 1, 25, word) + obstacle(78), word);
            assertTop(doc, 1, "F58", 684000, word);
            assertTop(doc, 2, "P01", 106000, word);
            assertTop(doc, 2, "P02", 118000, word);
        }
    }

    /**
     * A second page-anchored band lower on the page, 228pt to 328pt in the flow, its holder after the first's: both
     * honoured, the first line below the first and the line crossing the second's top (P11, 220pt to 232pt once the
     * first has cleared 100pt) below the second. The first page's scan read on past the page-top edge and gave the
     * second up, and the list read again after the first band's clearance, rewound to its start for the second, counted
     * its heights from 0, not from that clearance, and took the edge 100pt late: the lines ran over it (the review).
     */
    @Test
    public void aSecondBandLowerOnThePage() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(paras("P", 1, 25, word) + obstacle(72) + obstacle(300), word);
            assertTop(doc, 1, "P01", 100000, word);
            assertTop(doc, 1, "P10", 208000, word);
            assertTop(doc, 1, "P11", 328000, word);
            assertTop(doc, 1, "P12", 340000, word);
        }
    }

    /**
     * The same two bands, the lower one's holder first: the band at the page's top is the second armed, and it took
     * the rewind of a second obstacle, its first line left under it.
     */
    @Test
    public void aSecondBandWhoseHolderComesFirst() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(paras("P", 1, 25, word) + obstacle(300) + obstacle(72), word);
            assertTop(doc, 1, "P01", 100000, word);
            assertTop(doc, 1, "P10", 208000, word);
            assertTop(doc, 1, "P11", 328000, word);
        }
    }

    /** A picture at page x 72, its band 9pt wider on the right, anchored to the page, held where it stands. */
    private static String picture(double top, double left, double size) {
        return "<fo:block-container start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"fixed\" top=\"" + top + "pt\" left=\"" + left + "pt\""
                + " width=\"" + size + "pt\" height=\"" + size + "pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    /** The number of words of the line of a page (1-based) whose top is a height, or -1. */
    private static int wordsAt(Document doc, int page, int topMpt) {
        List<Object[]> lines = new ArrayList<Object[]>();
        stackWords((Element) doc.getElementsByTagName("flow").item(page - 1), 0, lines);
        for (Object[] l : lines) {
            if ((Integer) l[0] == topMpt) {
                return (Integer) l[1];
            }
        }
        return -1;
    }

    private static int stackWords(Element parent, int y0, List<Object[]> out) {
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
                stackWords(e, y + intAttr(e, "space-before"), out);
                y += bpda(e);
            } else if ("lineArea".equals(e.getLocalName())) {
                String text = e.getTextContent().replaceAll("\\s+", " ").trim();
                out.add(new Object[] {y, text.length() == 0 ? 0 : text.split(" ").length});
                y += bpda(e);
            }
        }
        return y;
    }

    /**
     * Gate x660's ndb 30aaf19677: two pictures at the left of the column, anchored to the page, the first meeting the
     * page's first line (0 to 100pt in the flow), the second lower (228pt to 328pt), their holders after a long
     * paragraph: the lines beside each are narrowed, nine words to the twelve of a full line. Taken at once, the
     * page-top edge left the second to the list read beside the first, which ends at its foot, and the lines ran over
     * it.
     */
    @Test
    public void aSecondPictureBelowOneAtThePagesTop() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            StringBuilder long1 = new StringBuilder("<fo:block" + (word ? WORD : "")
                    + "><fo:inline docx4j:font=\"Courier\">");
            for (int i = 0; i < 400; i++) {
                long1.append(i > 0 ? " " : "").append("abcde");
            }
            long1.append("</fo:inline></fo:block>");
            Document doc = layout(long1 + picture(72, 72, 100) + picture(300, 72, 100), word);
            String mode = word ? ", Word mode" : ", FOP's layout";
            assertEquals("the first line beside the first picture" + mode, 9, wordsAt(doc, 1, 0));
            assertEquals("a line between the pictures" + mode, 12, wordsAt(doc, 1, 180000));
            assertEquals("a line beside the second picture" + mode, 9, wordsAt(doc, 1, 240000));
        }
    }

    /**
     * Gate x660's ndb 7dfa52fb98: a heading first, its 18pt space-before retained, then a paragraph holding a picture
     * at the left of the body's top and one holding a picture at its right: the heading's line, meeting both bands,
     * stays 18pt down. Each picture took the page-top edge in turn; the second took it in the list read again for the
     * first, and the heading's space was lost.
     */
    @Test
    public void aHeadingsKeptSpaceBesideTwoPicturesAtThePagesTop() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(para("H01", " space-before=\"18pt\" space-before.conditionality=\"retain\""
                    + " keep-with-next=\"always\"", word)
                    + "<fo:block" + (word ? WORD : "") + ">" + picture(72, 72, 76.8)
                    + "<fo:inline docx4j:font=\"Courier\">P02 abcde</fo:inline></fo:block>"
                    + "<fo:block" + (word ? WORD : "") + ">" + picture(72, 446.5, 76.8)
                    + "<fo:inline docx4j:font=\"Courier\">P03 abcde</fo:inline></fo:block>"
                    + paras("P", 4, 20, word), word);
            assertTop(doc, 1, "H01", 18000, word);
        }
    }

    /**
     * The review's x12: the band across the column at the page's top, then a paragraph (ANCH, at 400pt once the
     * band has pushed the paragraphs before it 100pt down) with a word processor's drawing at its own top on the right
     * (`docx4j:anchored-band="word"`): the drawing waits for the list after the band's edge, as after a drawing's band
     * (fop/CR-050's in turn), and its paragraph's first line is beside it. Armed with the band, it was placed where its
     * paragraph lay before the push, 100pt above it, and the line ran the column's width (as in r128).
     */
    @Test
    public void aDrawingAnchoredBelowABandAcrossThePagesTop() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            StringBuilder anch = new StringBuilder("<fo:block" + (word ? WORD : "") + ">"
                    + "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                    + "<fo:block-container absolute-position=\"absolute\" top=\"0pt\" left=\"301.3pt\" width=\"150pt\""
                    + " height=\"100pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                    + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\""
                    + " docx4j:anchored-band=\"word\" docx4j:top-clamp=\"0pt\" overflow=\"visible\"><fo:block"
                    + " font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container></fo:block-container>"
                    + "<fo:inline docx4j:font=\"Courier\">ANCH");
            for (int i = 0; i < 60; i++) {
                anch.append(" abcde");
            }
            anch.append("</fo:inline></fo:block>");
            Document doc = layout(paras("P", 1, 25, word) + obstacle(72) + anch, word);
            assertTop(doc, 1, "ANCH", 400000, word);
            int words = wordsAt(doc, 1, 400000);
            assertEquals("ANCH's first line beside the drawing" + (word ? ", Word mode" : ", FOP's layout"), true,
                    words > 0 && words < 12);
        }
    }

    /** af-p1two: a two-line first paragraph: both its lines go below the band; the first was left under it. */
    @Test
    public void aTwoLineFirstParagraph() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            StringBuilder two = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                two.append(" abcde");
            }
            Document doc = layout("<fo:block" + (word ? WORD : "") + "><fo:inline docx4j:font=\"Courier\">T01"
                    + two + " T02" + two + "</fo:inline></fo:block>" + paras("P", 2, 25, word) + obstacle(72), word);
            assertTop(doc, 1, "T01", 100000, word);
            assertTop(doc, 1, "T02", 112000, word);
        }
    }
}
