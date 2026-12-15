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
 * Apache FOP 2.12: the anchored band's limits found by CR-096 phase 1's gate (fop/CR-101); a kept drawing moved up no
 * further than its anchor's first line, and F4's hand-over in plain XSL (fop/CR-102). See README.md, "Changes from
 * Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A word processor's drawing placed from its paragraph ({@code docx4j:anchored-band="word"}, fop/CR-050) where the
 * gate of CR-096 phase 1 found the fork's limits (fop/CR-101). On A4 with 72pt margins the body's foot is at 769.9pt;
 * the lines are 12pt of 10pt Courier, 6pt a character.
 */
public class AnchoredBandLimitsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    private static final int BODY_FOOT = 769900;

    /** A drawing in its zero-height holder: narrow (100pt, square on both sides) or full width (top and bottom). */
    private static String drawing(String keep, int top, int height, boolean narrow, String distances) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"" + top + "pt\" left=\"0pt\" width=\""
                + (narrow ? "100pt" : "451.3pt") + "\" height=\"" + height + "pt\" fox:wrap=\""
                + (narrow ? "square\" fox:wrap-sides=\"both\"" : "top-and-bottom\"")
                + " fox:wrap-distances=\"" + distances + "\""
                + " docx4j:anchored-band=\"word\" docx4j:top-clamp=\"0pt\""
                + (keep == null ? "" : " docx4j:keep-on-page=\"" + keep + "\"")
                + " overflow=\"visible\"><fo:block font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container>"
                + "</fo:block-container>";
    }

    private static String para(String content, String text, boolean word) {
        return "<fo:block" + (word ? WORD : "") + ">" + content + "<fo:inline docx4j:font=\"Courier\">" + text
                + "</fo:inline></fo:block>";
    }

    private static String lines(int n, String label, boolean word) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= n; i++) {
            sb.append(para("", String.format("%s%02d one line of text.", label, i), word));
        }
        return sb.toString();
    }

    private static String areaTree(String flow, boolean word) throws Exception {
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
        return out.toString("UTF-8");
    }

    private static final Pattern DRAWING
            = Pattern.compile("<block [^>]*docx4j:anchored-band[^>]*positioning=\"fixed\"[^>]*>");
    private static final Pattern TOP = Pattern.compile("top-position=\"(-?\\d+)\"");
    private static final Pattern LEFT = Pattern.compile("left-position=\"(-?\\d+)\"");
    private static final Pattern POSITIONED = Pattern.compile("<block [^>]*positioning=\"(absolute|fixed)\"[^>]*>");

    /** @return the settled drawings' tops on the first page, in their order */
    private static List<Integer> drawingTops(String areaTree) {
        return drawingTops(areaTree, 1);
    }

    /** @return the settled drawings' tops on the given page, from 1, in their order */
    private static List<Integer> drawingTops(String areaTree, int pageNumber) {
        String page = areaTree.split("<pageViewport")[pageNumber];
        List<Integer> tops = new ArrayList<Integer>();
        Matcher d = DRAWING.matcher(page);
        while (d.find()) {
            Matcher top = TOP.matcher(d.group());
            if (top.find()) {
                tops.add(Integer.valueOf(top.group(1)));
            }
        }
        return tops;
    }

    /** A drawing 40 below the anchor at 648, 100 high, 3.6pt kept above and below it: moved up, it ends on the foot. */
    @Test
    public void aKeptDrawingMovedUpEndsOnTheFootItsDistanceBelowFallingPast() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String flow = lines(48, "F", word) + para(drawing("body", 40, 100, false, "3.6pt 3.6pt 0pt 0pt"),
                    "ANCHOR one line of text.", word) + lines(20, "P", word);
            List<Integer> tops = drawingTops(areaTree(flow, word));
            assertEquals("the drawing itself ends on the body's foot (fz221, fz222)", BODY_FOOT - 100000,
                    (int) tops.get(0));
        }
    }

    /**
     * A paragraph holding a narrow drawing at its start and a box with no band of its own, 30 below its top: the
     * paragraph's line goes beside the drawing, and the box is drawn from where the paragraph lay, at the column's
     * start, not with the line (11783, its boxes drawn 581pt right).
     */
    @Test
    public void aBoxWithNoBandIsDrawnFromWhereItsParagraphLay() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String box = "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\""
                    + " overflow=\"visible\"><fo:block-container absolute-position=\"absolute\" top=\"30pt\""
                    + " left=\"0pt\" width=\"80pt\" height=\"20pt\" overflow=\"visible\"><fo:block>UNWRAPPED</fo:block>"
                    + "</fo:block-container></fo:block-container>";
            String flow = lines(10, "F", word) + para(drawing(null, 0, 100, true, "0pt 0pt 9pt 9pt") + box,
                    "ANCHOR one line of text.", word) + lines(20, "P", word);
            String page = areaTree(flow, word).split("<pageViewport")[1];
            Matcher w = Pattern.compile("<word[^>]*>UNWRAPPED</word>").matcher(page);
            assertEquals("the box's text is laid out", true, w.find());
            int at = w.start();
            Matcher m = POSITIONED.matcher(page.substring(0, at));
            String last = null;
            while (m.find()) {
                last = m.group();
            }
            assertNotNull("the box is positioned", last);
            assertEquals("drawn fixed on the page: " + last, true, last.contains("positioning=\"fixed\""));
            Matcher left = LEFT.matcher(last);
            Matcher top = TOP.matcher(last);
            assertEquals("at the column's start", true, left.find() && Integer.parseInt(left.group(1)) == 72000);
            assertEquals("30 below the anchor at 192", true, top.find() && Integer.parseInt(top.group(1)) == 222000);
        }
    }

    /**
     * A first paragraph's narrow drawing, 120 high, beside which the next paragraph's first nine lines are 57
     * characters wide, the rest 75; then a paragraph holding a narrow drawing at its start. Read beside the band, the
     * second paragraph takes 15 lines and the third would begin at 264; read again at the column's width after the
     * band's foot it takes 13, so the third begins at 240, and its drawing is placed there (7923, its box a line low).
     */
    @Test
    public void aDrawingIsPlacedWhereItsParagraphLandsNotWhereTheBandsScanReadIt() throws Exception {
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < 86; i++) {
            words.append(i == 0 ? "" : " ").append("abcdefgh");
        }
        for (boolean word : new boolean[] {false, true}) {
            String flow = para(drawing(null, 0, 120, true, "0pt 0pt 9pt 9pt"), "FIRST anchor.", word)
                    + para("", words.toString(), word)
                    + para(drawing(null, 0, 50, true, "0pt 0pt 9pt 9pt"), "SECOND anchor.", word)
                    + lines(20, "P", word);
            List<Integer> tops = drawingTops(areaTree(flow, word));
            assertEquals("two drawings: " + tops, 2, tops.size());
            assertEquals("the first at the page's top", 72000, (int) tops.get(0));
            assertEquals("the second at its paragraph, at 240", 240000, (int) tops.get(1));
        }
    }

    private static final Pattern LINE_IPD = Pattern.compile("<lineArea [^>]*ipd=\"(\\d+)\"");

    /** @return each line's width on the first page, n for narrowed (under the column's 451.3pt), F for full */
    private static String lineWidths(String areaTree) {
        Matcher m = LINE_IPD.matcher(areaTree.split("<pageViewport")[1]);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            sb.append(Integer.parseInt(m.group(1)) < 451300 ? 'n' : 'F');
        }
        return sb.toString();
    }

    /**
     * fop/CR-102: a page's first paragraph holds a kept drawing 9 below its top, inside its 12pt first line, whose
     * foot would pass the body's by 2.1. Word leaves it where it is placed, past the foot (footslack1 A1 to A4, corpus
     * 11783's Week 1 box); it was moved up 2.1.
     */
    @Test
    public void aKeptDrawingInItsAnchorsFirstLineStaysWhereItIsOnThePagesFirstParagraph() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String flow = para(drawing("body", 9, 691, true, "0pt 0pt 9pt 9pt"), "ANCHOR one line of text.", word)
                    + lines(20, "P", word);
            List<Integer> tops = drawingTops(areaTree(flow, word));
            assertEquals("one drawing on the first page: " + tops, 1, tops.size());
            assertEquals("9 below the anchor at the body's top", 81000, (int) tops.get(0));
        }
    }

    /**
     * fop/CR-102: as above, the drawing 20 below its anchor's top, its foot 10.1 past the body's: moved up as far as
     * its anchor's first line's foot, 12 below the anchor, and no further (footslack2 fz303 and fz309); it was moved
     * up the 10.1.
     */
    @Test
    public void aKeptDrawingIsMovedUpNoFurtherThanItsAnchorsFirstLine() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String flow = para(drawing("body", 20, 688, true, "0pt 0pt 9pt 9pt"), "ANCHOR one line of text.", word)
                    + lines(20, "P", word);
            List<Integer> tops = drawingTops(areaTree(flow, word));
            assertEquals("one drawing on the first page: " + tops, 1, tops.size());
            assertEquals("on the anchor's first line's foot", 84000, (int) tops.get(0));
        }
    }

    /**
     * fop/CR-102: 58 lines of 70 characters fill the page to 696; the next paragraph, 12 before it, holds a kept
     * drawing 300 wide and 70 high at its top, so its holder lies at 708, past the foot at 697.9. The drawing goes to
     * the next page with its paragraph, at its top, and the 58 lines stay (corpus 2823); it was moved up onto the first
     * page's foot, and the four lines beside it, too long for the 142 left there, were pushed on.
     */
    @Test
    public void aKeptDrawingWhoseAnchorLiesPastTheFootGoesWithItToTheNextPage() throws Exception {
        String text = " abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh";
        for (boolean word : new boolean[] {false, true}) {
            StringBuilder flow = new StringBuilder();
            for (int i = 0; i < 58; i++) {
                flow.append(para("", String.format("F%02d", i) + text, word));
            }
            flow.append("<fo:block space-before=\"12pt\"" + (word ? WORD : "") + ">"
                    + "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\""
                    + " overflow=\"visible\"><fo:block-container absolute-position=\"absolute\" top=\"0pt\""
                    + " left=\"0pt\" width=\"300pt\" height=\"70pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                    + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" docx4j:anchored-band=\"word\""
                    + " docx4j:top-clamp=\"0pt\" docx4j:keep-on-page=\"body\" overflow=\"visible\">"
                    + "<fo:block font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container></fo:block-container>"
                    + "<fo:inline docx4j:font=\"Courier\">ANCHOR one line of text.</fo:inline></fo:block>")
                    .append(lines(20, "P", word));
            String areaTree = areaTree(flow.toString(), word);
            assertEquals("no drawing on the first page", 0, drawingTops(areaTree, 1).size());
            List<Integer> tops = drawingTops(areaTree, 2);
            assertEquals("one drawing on the second page: " + tops, 1, tops.size());
            assertEquals("at the second page's top", 72000, (int) tops.get(0));
            Matcher w = Pattern.compile("<word[^>]*>([^<]*)</word>").matcher(areaTree.split("<pageViewport")[2]);
            assertEquals("the second page opens with the anchor", true, w.find() && "ANCHOR".equals(w.group(1)));
        }
    }

    /**
     * F4's hand-over (fop/CR-101 §2.3, its first fault; in plain XSL for fop/CR-102): a first paragraph's narrow
     * drawing 40 high, then an empty paragraph holding four narrow drawings stacked from 60 below it to 210, then long
     * lines. The four are armed in the list read beside the first, whose end edge at 40 comes before their tops; they
     * narrow the lines beside them, the 7th to the 19th, where they were dropped and the lines ran over them.
     */
    @Test
    public void stackedDrawingsPastAnEarlierBandsFootNarrowTheLinesBesideThem() throws Exception {
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            words.append(" abcdefgh");
        }
        for (boolean word : new boolean[] {false, true}) {
            StringBuilder stacked = new StringBuilder();
            for (int top = 60; top <= 180; top += 40) {
                stacked.append(drawing(null, top, 30, true, "0pt 0pt 9pt 9pt"));
            }
            StringBuilder flow = new StringBuilder(para(drawing(null, 0, 40, true, "0pt 0pt 9pt 9pt"),
                    "FIRST anchor.", word)).append(para(stacked.toString(), "", word));
            for (int i = 0; i < 12; i++) {
                flow.append(para("", String.format("P%02d", i) + words, word));
            }
            String widths = lineWidths(areaTree(flow.toString(), word));
            assertEquals("beside the first band, the gap, beside the stacked four, past them",
                    "nnnnFFnnnnnnnnnnnnnF", widths.substring(0, 20));
        }
    }
}
