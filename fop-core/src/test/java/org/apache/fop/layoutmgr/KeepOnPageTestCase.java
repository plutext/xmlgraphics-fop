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
 * Apache FOP 2.12: hook obstacle-keep-on-page, a drawing placed from its paragraph kept on its page as Word keeps it
 * (fop/CR-100). See README.md, "Changes from Apache FOP 2.11". */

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
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A drawing placed from its paragraph, marked {@code docx4j:keep-on-page} (fop/CR-100, CR-096 phase 1; Word's round
 * phase1, CR-096 §15). On A4 with 72pt margins the body's foot is at 769.9pt and the paper's at 841.9pt; the lines
 * are 12pt, so a paragraph after n one-line paragraphs begins at 72 + 12n.
 */
public class KeepOnPageTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    private static final int BODY_FOOT = 769900;
    private static final int PAPER_FOOT = 841900;

    /** A drawing in its zero-height holder: full width unless narrow, its band top-and-bottom or square. */
    private static String box(String keep, int top, int height, boolean narrow) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"" + top + "pt\" left=\"0pt\" width=\""
                + (narrow ? "100pt" : "451.3pt") + "\" height=\"" + height + "pt\" fox:wrap=\""
                + (narrow ? "square\" fox:wrap-sides=\"both\" fox:wrap-distances=\"0pt 0pt 9pt 9pt\""
                        : "top-and-bottom\" fox:wrap-distances=\"0pt 0pt 0pt 0pt\"")
                + " docx4j:anchored-band=\"word\" docx4j:top-clamp=\"0pt\""
                + (keep == null ? "" : " docx4j:keep-on-page=\"" + keep + "\"")
                + " overflow=\"visible\"><fo:block font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container>"
                + "</fo:block-container>";
    }

    private static String para(String label, String attrs, String content, boolean word) {
        return "<fo:block" + attrs + (word ? WORD : "") + ">" + content + "<fo:inline docx4j:font=\"Courier\">"
                + label + " one line of text.</fo:inline></fo:block>";
    }

    /** n one-line paragraphs F01..., the anchor paragraph with its drawings, then P01 to P20. */
    private static String flow(int before, String drawings, String anchorAttrs, String between, boolean word) {
        return flow(before, drawings, anchorAttrs, between, 20, word);
    }

    /** n one-line paragraphs F01..., the anchor paragraph with its drawings, then P01 on. */
    private static String flow(int before, String drawings, String anchorAttrs, String between, int after,
            boolean word) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= before; i++) {
            sb.append(para(String.format("F%02d", i), "", "", word));
        }
        sb.append(para("ANCHOR", anchorAttrs, drawings, word));
        sb.append(between);
        for (int i = 1; i <= after; i++) {
            sb.append(para(String.format("P%02d", i), "", "", word));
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

    /** A page as laid out: its settled drawings' tops in the page (drawn fixed there, fop/CR-050), its labels. */
    private static final class Page {
        final List<Integer> drawings = new ArrayList<Integer>();
        final List<String> labels = new ArrayList<String>();
    }

    private static final Pattern DRAWING
            = Pattern.compile("<block [^>]*docx4j:anchored-band[^>]*positioning=\"fixed\"[^>]*>");
    private static final Pattern TOP = Pattern.compile("top-position=\"(-?\\d+)\"");
    private static final Pattern LABEL = Pattern.compile("<word>([FPR]\\d\\d|ANCHOR)</word>");

    private static List<Page> pages(String flow, boolean word) throws Exception {
        List<Page> pages = new ArrayList<Page>();
        String[] parts = areaTree(flow, word).split("<pageViewport");
        for (int i = 1; i < parts.length; i++) {
            Page page = new Page();
            Matcher d = DRAWING.matcher(parts[i]);
            while (d.find()) {
                Matcher top = TOP.matcher(d.group());
                if (top.find()) {
                    page.drawings.add(Integer.valueOf(top.group(1)));
                }
            }
            Matcher l = LABEL.matcher(parts[i]);
            while (l.find()) {
                page.labels.add(l.group(1));
            }
            pages.add(page);
        }
        return pages;
    }

    /** @return the number of the page (from 1) a label is drawn on, 0 for none */
    private static int pageOf(List<Page> pages, String label) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).labels.contains(label)) {
                return i + 1;
            }
        }
        return 0;
    }

    /** The anchor at 648, its drawing 40 below it and 100 high, so past the body's foot by 18pt (fz147). */
    @Test
    public void aDrawingPastTheBodysFootIsMovedUpToEndOnIt() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<Page> kept = pages(flow(48, box("body", 40, 100, false), "", "", word), word);
            assertEquals("the anchor stays on its page", 1, pageOf(kept, "ANCHOR"));
            assertEquals("the drawing ends on the body's foot", BODY_FOOT - 100000,
                    (int) kept.get(0).drawings.get(0));
            assertEquals("the lines after it go to the next page", 2, pageOf(kept, "P01"));
            List<Page> unmarked = pages(flow(48, box(null, 40, 100, false), "", "", word), word);
            assertEquals("unmarked, the paragraph goes to the next page with its drawing, as before", 2,
                    pageOf(unmarked, "ANCHOR"));
        }
    }

    /** The drawing 130 below the anchor, wholly past the body's foot (fz06 to fz08, fz144's third and fourth box). */
    @Test
    public void aDrawingWhollyPastTheBodysFootIsMovedUpToo() throws Exception {
        List<Page> kept = pages(flow(48, box("body", 130, 100, false), "", "", false), false);
        assertEquals(1, pageOf(kept, "ANCHOR"));
        assertEquals(BODY_FOOT - 100000, (int) kept.get(0).drawings.get(0));
        List<Page> unmarked = pages(flow(48, box(null, 130, 100, false), "", "", false), false);
        assertTrue("unmarked, its band not taken: drawn where it lands, the lines run on to the foot",
                unmarked.get(0).drawings.isEmpty() && pageOf(unmarked, "P01") == 1);
    }

    /** Two drawings in one paragraph: the one that fits stays, the one past the foot is moved (fz141, fz145). */
    @Test
    public void eachDrawingOfTheParagraphIsMovedOnItsOwn() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<Page> kept = pages(flow(40, box("body", 10, 60, false) + box("body", 190, 60, false), "", "",
                    word), word);
            assertEquals(1, pageOf(kept, "ANCHOR"));
            List<Integer> tops = kept.get(0).drawings;
            assertEquals("two drawings on page 1: " + tops, 2, tops.size());
            assertTrue("the first where it was placed, 10 below the anchor at 552: " + tops,
                    tops.contains(562000));
            assertTrue("the second moved up to end on the foot: " + tops, tops.contains(BODY_FOOT - 60000));
        }
    }

    /** The anchor at 696 and its drawing at it: moved up, the anchor's own line falls in it (fz09, fz69). */
    @Test
    public void theParagraphGoesWithItsDrawingWhereItsLineFallsInTheMovedBand() throws Exception {
        List<Page> kept = pages(flow(52, box("body", 0, 100, false), "", "", false), false);
        assertEquals("the anchor goes to the next page", 2, pageOf(kept, "ANCHOR"));
        assertTrue("its drawing with it", kept.get(0).drawings.isEmpty() && kept.get(1).drawings.size() == 1);
    }

    /**
     * A narrow drawing at the anchor at 696, moved up to 669.9 to 769.9: the anchor's line falls in it, so the
     * paragraph and its drawing go to the next page together, though there is room beside the band (CR-100 &#xa7;7, F1:
     * float-foot-crossing cases 4 and 6).
     */
    @Test
    public void theParagraphGoesWithANarrowDrawingWhereItsLineFallsInTheMovedBand() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<Page> kept = pages(flow(52, box("body", 0, 100, true), "", "", word), word);
            assertEquals("the anchor goes to the next page", 2, pageOf(kept, "ANCHOR"));
            assertTrue("its drawing with it", kept.get(0).drawings.isEmpty() && kept.get(1).drawings.size() == 1);
        }
    }

    /** A narrow drawing 40 below the anchor at 648, moved up to end on the foot: the anchor's line above it stays. */
    @Test
    public void aNarrowDrawingMovedUpBelowTheAnchorsLineLeavesTheParagraph() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<Page> kept = pages(flow(48, box("body", 40, 100, true), "", "", word), word);
            assertEquals("the anchor stays on its page", 1, pageOf(kept, "ANCHOR"));
            assertEquals("the drawing ends on the body's foot", BODY_FOOT - 100000,
                    (int) kept.get(0).drawings.get(0));
        }
    }

    /** Modes 12 and 14: a drawing past the body's foot but short of the paper stays where it is (fz162). */
    @Test
    public void paperLeavesADrawingShortOfThePaperWhereItIs() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<Page> kept = pages(flow(10, box("paper", 520, 100, false), "", "", 55, word), word);
            assertEquals("the anchor stays on its page", 1, pageOf(kept, "ANCHOR"));
            assertEquals("the drawing where it was placed, 520 below the anchor at 192", 712000,
                    (int) kept.get(0).drawings.get(0));
            assertEquals("the lines stop above its top: P42 ends at 708", 1, pageOf(kept, "P42"));
            assertEquals("P43 would end at 720", 2, pageOf(kept, "P43"));
        }
    }

    /** Modes 12 and 14: a drawing past the paper's edge is moved up to end at the paper's foot (fz165). */
    @Test
    public void paperMovesADrawingPastThePaperToItsFoot() throws Exception {
        List<Page> kept = pages(flow(10, box("paper", 600, 100, false), "", "", false), false);
        assertEquals(1, pageOf(kept, "ANCHOR"));
        assertEquals(PAPER_FOOT - 100000, (int) kept.get(0).drawings.get(0));
    }

    /** Modes 12 and 14: a drawing wholly between the body's foot and the paper's is no obstacle (fz167). */
    @Test
    public void paperIgnoresADrawingBetweenTheFootAndThePaper() throws Exception {
        List<Page> kept = pages(flow(10, box("paper", 590, 50, false), "", "", 55, false), false);
        List<Page> none = pages(flow(10, "", "", "", 55, false), false);
        assertEquals("page 1 holds the lines it holds without the drawing", none.get(0).labels, kept.get(0).labels);
    }

    /** A table after a moved band: the rows that fit stay above the band, the rest open the next page (fz160). */
    @Test
    public void aMovedBandIsATablesFoot() throws Exception {
        StringBuilder table = new StringBuilder("<fo:table width=\"451.3pt\" table-layout=\"fixed\">"
                + "<fo:table-column column-width=\"451.3pt\"/><fo:table-body>");
        for (int r = 1; r <= 5; r++) {
            table.append("<fo:table-row><fo:table-cell padding-before=\"1.5pt\" padding-after=\"1.5pt\"><fo:block>R0")
                    .append(r).append("</fo:block></fo:table-cell></fo:table-row>");
        }
        table.append("</fo:table-body></fo:table>");
        for (boolean word : new boolean[] {false, true}) {
            // the anchor at 624, its line to 636; rows of 15pt from there; the band moved to 703.9 to 769.9
            List<Page> kept = pages(flow(46, box("body", 100, 66, false), "", table.toString(), word), word);
            assertEquals(BODY_FOOT - 66000, (int) kept.get(0).drawings.get(0));
            assertEquals("R04 above the band", 1, pageOf(kept, "R04"));
            assertEquals("R05 would cross its top: the next page", 2, pageOf(kept, "R05"));
        }
    }

    /** A drawing in a paragraph that keeps its lines together goes with it, not moved up first (fz178, fz179). */
    @Test
    public void aKeptParagraphTakesItsDrawingWithIt() throws Exception {
        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            lines.append(" abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh");
        }
        String kept = "<fo:block keep-together.within-page=\"always\">" + box("body", 0, 118, true)
                + "<fo:inline docx4j:font=\"Courier\">ANCHOR" + lines + "</fo:inline></fo:block>";
        StringBuilder flow = new StringBuilder();
        for (int i = 1; i <= 49; i++) {
            flow.append(para(String.format("F%02d", i), "", "", false));
        }
        flow.append(kept);
        List<Page> pages = pages(flow.toString(), false);
        assertEquals("the kept paragraph on the next page", 2, pageOf(pages, "ANCHOR"));
        assertEquals("its drawing with it, at its top", 72000, (int) pages.get(1).drawings.get(0));
        assertTrue("nothing drawn on page 1", pages.get(0).drawings.isEmpty());
    }
}
