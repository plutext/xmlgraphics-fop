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
 * Apache FOP 2.12: hook obstacles-in-the-line, clear on the first block after an edge beside obstacles, and an end
 * edge at an obstacle's top taken at the content's height (fop/CR-080, Enterprise CR-001 §6.6 item 112). See
 * README.md, "Changes from Apache FOP 2.11". */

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
 * A block whose clear names a side two obstacles' bands narrow, beside a paragraph anchoring both at the page's top
 * (fop/CR-080, Enterprise CR-001 &#xa7;6.6 item 112; Word's round gold-w17, probe br-clear; corpus ndb a4a4ad540d).
 * Word mode. The breaking algorithm tested clear between two boxes of a list only (fop/CR-022), so a clearing block
 * that opened the list read beside the bands, the second obstacle's top taking its edge right before it, was laid
 * beside them. And the list read after an end edge at an obstacle's top was measured from the top, not from the
 * content, which the anchor's line and space-after had carried below it.
 *
 * <p>The anchor opens page 2, after a forced page break, as gold-w17's cases K2 to K5 do: there the right picture's
 * band starts an edge, and the left one's top is an event of the page's set, met as an end edge in that band. (On a
 * list's first page both are armed before the walk and their tops taken as start edges at the content's height.)</p>
 *
 * <p>A4, a column of 451.3pt, Courier 10pt on 12pt lines, words of five characters, 36pt with the space after: twelve
 * to a full line. The right picture's band, 120pt from the body's top (clamped from -25pt) and from x 377.4 with its
 * 9pt side, leaves ten words beside it; the left one's, from 6pt, inside the anchor's own line, to 67pt and to x 95.75,
 * seven words in the gap between the two.</p>
 */
public class ClearBesideBandTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = "docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    /** A run naming its document font, as docx4j writes every run: its pitch is the block's line box. */
    private static String run(String text) {
        return "<fo:inline docx4j:font=\"Courier\">" + text + "</fo:inline>";
    }

    private static final String WORDS;

    static {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 120; i++) {
            sb.append(i > 0 ? " " : "").append("abcde");
        }
        WORDS = sb.toString();
    }

    /** A picture whose band is the paragraph's own from its top, as docx4j writes a word band picture. */
    private static String picture(double top, double left, double width, double height) {
        return "<fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" docx4j:anchored-band=\"word\""
                + " docx4j:top-clamp=\"0pt\" top=\"" + top + "pt\" left=\"" + left + "pt\" width=\"" + width
                + "pt\" height=\"" + height + "pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    /**
     * @param anchorSpaceAfter the anchor paragraph's space-after, in points
     * @param between a block between the anchor and the clearing one, or the empty string
     * @param clear the clearing block's clear, or null for none
     */
    private static Document layout(int anchorSpaceAfter, String between, String clear) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\""
                + " line-height=\"12pt\"><fo:block " + WORD + ">" + run("page 1") + "</fo:block>"
                + "<fo:block break-before=\"page\" " + WORD + " space-after=\"" + anchorSpaceAfter + "pt\">"
                + picture(-25, 386.4, 100, 120) + picture(6, -19.6, 106.35, 61) + run("anchor") + "</fo:block>"
                + between + "<fo:block " + WORD + (clear == null ? "" : " clear=\"" + clear + "\"") + ">"
                + run(WORDS) + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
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

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    private static int bpda(Element e) {
        return e.hasAttribute("bpda") ? intAttr(e, "bpda") : intAttr(e, "bpd");
    }

    /** The lines of a block-level area's children, stacked: each line's top and its number of words of the text. */
    private static int stack(Element parent, int y0, List<int[]> out) {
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
                if (text.startsWith("abcde")) {
                    out.add(new int[] {y, text.split(" ").length});
                }
                y += bpda(e);
            }
        }
        return y;
    }

    /** The lines of the paragraph of words on page 2: each line's top in the flow, in mpt, and its words. */
    private static List<int[]> lines(Document doc) {
        List<int[]> out = new ArrayList<int[]>();
        stack((Element) doc.getElementsByTagName("flow").item(1), 0, out);
        return out;
    }

    private static void assertLine(List<int[]> lines, int i, int top, int words) {
        assertEquals("line " + i + "'s top", top, lines.get(i)[0]);
        assertEquals("line " + i + "'s words", words, lines.get(i)[1]);
    }

    /**
     * gold-w17's K4 and a4a4ad540d's shape: the clearing block right after the anchor's one line, its first line
     * across the left picture's top, which takes its edge right before it. Word sets it below both pictures, at the
     * right one's foot; it was laid in the gap, seven words at 12pt.
     */
    @Test
    public void aClearingBlockOpeningTheListBesideTwoBands() throws Exception {
        List<int[]> lines = lines(layout(0, "", "both"));
        assertLine(lines, 0, 120000, 12);
    }

    /** gold-w17's K3: clear="end" clears the right picture's band, the lower one, and the left one's with it. */
    @Test
    public void aBlockClearingTheEndSide() throws Exception {
        List<int[]> lines = lines(layout(0, "", "end"));
        assertLine(lines, 0, 120000, 12);
    }

    /** clear="start" clears the left picture's band only; the lines go on beside the right one, ten words. */
    @Test
    public void aBlockClearingTheStartSide() throws Exception {
        List<int[]> lines = lines(layout(0, "", "start"));
        assertLine(lines, 0, 67000, 10);
    }

    /**
     * gold-w17's K5: a block between the anchor, whose space-after carries it below the left picture's top, and the
     * clearing block. The edge before the clearing block is taken inside the list (fop/CR-022), cleared to the left
     * picture's foot; the right one's band, on from there, is cleared too. And the list after the left one's top was
     * measured from its top, 16pt above its content: the block was laid at 83pt, beside the right picture.
     */
    @Test
    public void aClearingBlockAfterABlockBesideTwoBands() throws Exception {
        List<int[]> lines = lines(layout(10, "<fo:block " + WORD + ">" + run("x") + "</fo:block>", "both"));
        assertLine(lines, 0, 120000, 12);
    }

    /**
     * No clear: the anchor's line and space-after carry the paragraph to 22pt, below the left picture's top at 6pt. Its
     * lines are beside both bands to the left one's foot, 67pt; from the line at 70pt beside the right one alone, ten
     * words, to its foot, 120pt. Measured from the left one's top, 16pt above the content, the lines at 70pt and 82pt
     * were laid beside both, seven words, and the lines to 130pt beside the right one.
     */
    @Test
    public void theListAfterAnObstaclesTopMeasuredFromTheContent() throws Exception {
        List<int[]> lines = lines(layout(10, "", null));
        assertLine(lines, 0, 22000, 7);
        assertLine(lines, 3, 58000, 7);
        assertLine(lines, 4, 70000, 10);
        assertLine(lines, 8, 118000, 10);
        assertLine(lines, 9, 130000, 12);
    }
}
