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
 * Apache FOP 2.12: hook obstacles-in-the-line, two obstacles anchored in one paragraph on a page after their element
 * list's first (fop/CR-077 and fop/CR-079, Enterprise CR-001 §6.6 item 110). See README.md, "Changes from Apache FOP
 * 2.11". */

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
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Two obstacles anchored in one paragraph, side by side, their band's top inside the paragraph's own line, on a page
 * after their element list's first (fop/CR-077, Enterprise CR-001 &#xa7;6.6 item 110, corpus ndb 008e54e6e2). Word
 * mode. On the list's first page both are armed before the walk; on a later page the first is armed at its box, its
 * edge taken before the holder, and the second is met in the list read again beside the first's band. Its edge,
 * clearing to the band's foot with nothing beside the lines, left the first's narrowing on for every later line.
 * The second was measured there against the column the first narrowed, so a pair that left a segment between them
 * laid page 2's band lines over the first (fop/CR-079).
 *
 * <p>And two pictures at the start of a paragraph at the page's top (corpus real2 5604, Word's round gold-w12's A
 * shape): the first page's scan armed the second before the first, whose holder was then passed (fop/CR-079).</p>
 *
 * <p>A4, a column of 451.3pt, Courier 10pt (six points a character) on 12pt lines: words of five characters, 36pt with
 * the space after, twelve to a full line. Seventy one-line paragraphs fill page 1 (58 lines) and twelve lines of page
 * 2, so the anchor is page 2's thirteenth line; the paragraph after it, 600 words, runs to page 3.</p>
 */
public class ObstaclePairBesideBandTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = "docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    private static String words(String w, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(i > 0 ? " " : "").append(w);
        }
        return sb.toString();
    }

    private static String obstacle(double left, double width, double height) {
        return "<fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"6pt\" left=\"" + left + "pt\" width=\""
                + width + "pt\" height=\"" + height + "pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    /**
     * @param filler the one-line paragraphs before the anchor
     * @param leftWidth the left obstacle's width, at the column's start
     * @param height both obstacles' height
     */
    private static Document layout(int filler, double leftWidth, double height) throws Exception {
        StringBuilder fo = new StringBuilder("<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\""
                + " line-height=\"12pt\">");
        for (int i = 0; i < filler; i++) {
            fo.append("<fo:block " + WORD + ">filler</fo:block>");
        }
        // the right obstacle first, as in 008e54e6e2: room 219 to 447 with its distances; the left one's from the
        // column's start; together, at 210pt, they leave 4.3pt, under the 18pt a segment needs
        fo.append("<fo:block " + WORD + " white-space-treatment=\"preserve\">" + obstacle(228, 210, height)
                + obstacle(0, leftWidth, height) + " </fo:block>");
        fo.append("<fo:block " + WORD + ">" + words("abcde", 600) + "</fo:block>");
        fo.append("</fo:flow></fo:page-sequence></fo:root>");
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.toString().getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** The lines of the paragraph after the anchor: each line's number of words, and the page it is on. */
    private static List<int[]> lines(Document doc) {
        List<int[]> out = new ArrayList<int[]>();
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            NodeList las = ((Element) pages.item(p)).getElementsByTagName("lineArea");
            for (int i = 0; i < las.getLength(); i++) {
                String text = ((Element) las.item(i)).getTextContent().replaceAll("\\s+", " ").trim();
                if (text.startsWith("abcde")) {
                    out.add(new int[] {text.split(" ").length, p + 1});
                }
            }
        }
        return out;
    }

    /** Every line of the paragraph but its last holds twelve words, the column's full width. */
    private static void assertFullWidth(List<int[]> lines) {
        for (int i = 0; i < lines.size() - 1; i++) {
            assertEquals("line " + i + " on page " + lines.get(i)[1], 12, lines.get(i)[0]);
        }
    }

    /** The control: on the list's first page the pair clears the column at its band and the lines after are full. */
    @Test
    public void aPairLeavingNoRoomOnTheListsFirstPage() throws Exception {
        List<int[]> lines = lines(layout(0, 210, 0.01));
        assertEquals(1, lines.get(0)[1]);
        assertFullWidth(lines);
    }

    /**
     * 008e54e6e2's shape: on page 2 the lines after the band are full width, as on page 1. They were laid beside the
     * first obstacle's band, six words a line (219pt, the right obstacle's room's start), to the flow's end.
     */
    @Test
    public void aPairLeavingNoRoomOnALaterPage() throws Exception {
        List<int[]> lines = lines(layout(70, 210, 0.01));
        assertEquals(2, lines.get(0)[1]);
        assertTrue("the paragraph runs to page 3", lines.get(lines.size() - 1)[1] == 3);
        assertFullWidth(lines);
    }

    /** The control: a left obstacle 100pt wide leaves a 110pt segment between the two, three words a line. */
    @Test
    public void aPairLeavingASegmentOnTheListsFirstPage() throws Exception {
        List<int[]> lines = lines(layout(0, 100, 40));
        assertSegmentThenFull(lines);
    }

    /** The band, 40pt from 6pt into the anchor's line, holds the paragraph's first three lines. */
    private static void assertSegmentThenFull(List<int[]> lines) {
        for (int i = 0; i < 3; i++) {
            assertEquals("band line " + i, 3, lines.get(i)[0]);
        }
        assertFullWidth(lines.subList(3, lines.size()));
    }
    /** gold-w12's A shape: a word band picture, its band from the paragraph's top, clamped to the body's. */
    private static String picture(double left, double width) {
        return "<fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" docx4j:anchored-band=\"word\""
                + " docx4j:top-clamp=\"0pt\" top=\"-25pt\" left=\"" + left + "pt\" width=\"" + width + "pt\""
                + " height=\"120pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\" fox:wrap-distances=\"0pt 0pt 9pt 9pt\""
                + " overflow=\"visible\"><fo:block font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container>"
                + "</fo:block-container>";
    }

    /**
     * A paragraph at the page's top holding two pictures at its start, 120pt tall at -25pt (clamped to the body's
     * top), at x -19.6 (106.35pt wide) and 386.4 (100pt wide): with their 9pt sides a gap of 95.75 to 377.4.
     * @param rightFirst whether the right picture is anchored first, as in corpus real2 5604
     */
    private static Document layoutHeading(boolean rightFirst) throws Exception {
        String right = picture(386.4, 100);
        String left = picture(-19.6, 106.35);
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\""
                + " line-height=\"12pt\"><fo:block " + WORD + ">" + (rightFirst ? right + left : left + right)
                + words("abcde", 200) + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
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

    /**
     * Word's round gold-w12, B1 as B2: on page 2 the band's lines are laid in the segment between the two, three words
     * a line, as on page 1. Measured in the narrowed column, the second dropped the first from the band's segments and
     * the lines ran from the left one's room to the column's end, over the right one: nine words.
     */
    @Test
    public void aPairLeavingASegmentOnALaterPage() throws Exception {
        List<int[]> lines = lines(layout(70, 100, 40));
        assertEquals(2, lines.get(0)[1]);
        assertSegmentThenFull(lines);
    }

    /**
     * gold-w12's A shape: both pictures narrow their paragraph's lines in the band, seven words in the 281.65pt gap,
     * the right one anchored first. The right one was never armed and the lines ran to the column's end, ten words.
     */
    @Test
    public void twoPicturesAtThePagesTopRightFirst() throws Exception {
        assertGapThenFull(lines(layoutHeading(true)));
    }

    /** The same, the left one anchored first (gold-w12's A2, Word's lines as A1's). */
    @Test
    public void twoPicturesAtThePagesTopLeftFirst() throws Exception {
        assertGapThenFull(lines(layoutHeading(false)));
    }

    /** The band, 120pt from the body's top, holds the paragraph's first ten lines, seven words each; then twelve. */
    private static void assertGapThenFull(List<int[]> lines) {
        for (int i = 0; i < 10; i++) {
            assertEquals("band line " + i, 7, lines.get(i)[0]);
        }
        assertFullWidth(lines.subList(10, lines.size()));
    }
}
