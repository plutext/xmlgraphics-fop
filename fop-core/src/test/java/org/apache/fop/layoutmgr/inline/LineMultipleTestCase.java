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
 * Apache FOP 2.12: Word mode's auto multiple read from docx4j:line-multiple (fop/CR-083). See README.md, "Changes from
 * Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.inline;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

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

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-083: Word mode takes a paragraph's auto multiple from docx4j:line-multiple where docx4j writes it, and each
 * run's natural pitch as its span's line-height over the multiple. The block here is sized as docx4j sizes one whose
 * dominant run is a subscript (bench 9082a99ee8): its line-height is the declared 12pt size's pitch, 14pt, times 1.15;
 * its line-box and baseline are the drawn 7.8pt size's (65%), 9.1pt and 7.15pt. Its lines hold a full-size run beside
 * the subscript. Word sizes each line from the tallest run at its declared size, 14pt, times the multiple.
 */
public class LineMultipleTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = "xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\"";

    /** Two lines' worth of each run, Courier on a 200pt page. */
    private static final String RUNS = "<fo:inline font-size=\"12pt\" line-height=\"16pt\" docx4j:font=\"Courier\">"
            + "aaaa bbbb cccc dddd </fo:inline><fo:inline baseline-shift=\"-1.76pt\" font-size=\"7.8pt\">"
            + "<fo:inline line-height=\"16.1pt\" docx4j:font=\"Courier\">eeee ffff gggg hhhh iiii jjjj kkkk llll"
            + "</fo:inline></fo:inline><fo:inline font-size=\"12pt\" line-height=\"16pt\" docx4j:font=\"Courier\">"
            + " mmmm nnnn oooo pppp</fo:inline>";

    private static String fo(String blockAttributes) {
        return fo("font-size=\"7.8pt\" line-height=\"16.1pt\" docx4j:line-box=\"9.1pt\" docx4j:baseline=\"7.15pt\" "
                + blockAttributes, RUNS);
    }

    private static String fo(String blockAttributes, String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"200pt\" "
                + "page-height=\"400pt\" margin=\"0pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block font-family=\"Courier\" "
                + "docx4j:line-rule=\"auto\" " + blockAttributes + ">" + content + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** Each line's box, leading below and the offsets of its areas: what the layout gives the lines. */
    private static String lineAreas(Document doc) {
        StringBuilder sb = new StringBuilder();
        NodeList lines = doc.getElementsByTagName("lineArea");
        for (int i = 0; i < lines.getLength(); i++) {
            Element line = (Element) lines.item(i);
            sb.append(line.getAttribute("bpd")).append('+').append(line.getAttribute("space-after"));
            NodeList inner = line.getElementsByTagName("*");
            for (int j = 0; j < inner.getLength(); j++) {
                sb.append(' ').append(((Element) inner.item(j)).getAttribute("offset"));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static Document areaTree(String fo) throws Exception {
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

    /** {each line's box (its area's height), the baseline of its first full-size run within it} */
    private static int[][] lines(Document doc) {
        NodeList lines = doc.getElementsByTagName("lineArea");
        int[][] out = new int[lines.getLength()][];
        for (int i = 0; i < lines.getLength(); i++) {
            Element line = (Element) lines.item(i);
            NodeList texts = line.getElementsByTagName("text");
            Element text = null;
            for (int j = 0; j < texts.getLength() && text == null; j++) {
                if ("12000".equals(((Element) texts.item(j)).getAttribute("font-size"))) {
                    text = (Element) texts.item(j);
                }
            }
            int baseline = offsetsToLine(text) + Integer.parseInt(text.getAttribute("baseline"));
            out[i] = new int[] {Integer.parseInt(line.getAttribute("bpd")), baseline};
        }
        return out;
    }

    /** the offsets of an area and its parents up to the line */
    private static int offsetsToLine(Element e) {
        int offset = 0;
        for (Element a = e; a != null && !"lineArea".equals(a.getLocalName()); a = (Element) a.getParentNode()) {
            if (a.hasAttribute("offset")) {
                offset += Integer.parseInt(a.getAttribute("offset"));
            }
        }
        return offset;
    }

    @Test
    public void eachLineIsTheDeclaredSizesBoxWithTheMultiple() throws Exception {
        int[][] lines = lines(areaTree(fo("docx4j:line-multiple=\"1.15\"")));
        assertEquals(3, lines.length);
        for (int i = 0; i < 2; i++) {
            // a line holding the subscript: its 16.1pt over 1.15 is the full-size pitch, 14pt, the line's box; the
            // full-size run's baseline at the ascent share, the block's 7.15 : 9.1 (11pt), not 9.04pt's (3.9pt high)
            assertEquals("box", 14000, lines[i][0]);
            assertEquals("baseline", 11000, lines[i][1]);
        }
        // the last line holds the full-size run alone, whose 16pt over 1.15 is its box: the tallest run governs its
        // own line only (CR-001 §6.2, line-mixed)
        assertEquals("box", 13913, lines[2][0]);
        assertEquals("baseline", 10932, lines[2][1]);
    }

    @Test
    public void theLinesAreTheBoxTimesTheMultipleApart() throws Exception {
        Document doc = areaTree(fo("docx4j:line-multiple=\"1.15\""));
        NodeList lines = doc.getElementsByTagName("lineArea");
        // each line's leading below it, its box times 1.15 less the box
        assertEquals("2100", ((Element) lines.item(0)).getAttribute("space-after"));
        assertEquals("2087", ((Element) lines.item(2)).getAttribute("space-after"));
    }

    @Test
    public void withoutTheMultipleTheRatioIsTheDrawnSizes() throws Exception {
        // the reading before fop/CR-083, kept where docx4j writes no multiple: 16.1 / 9.1, every run scaled by the
        // drawn size's share, the box 9.1pt and its baseline 7.15pt
        int[][] lines = lines(areaTree(fo("")));
        assertEquals(3, lines.length);
        assertEquals("box", 9100, lines[0][0]);
        assertEquals("baseline", 7150, lines[0][1]);
    }

    /**
     * A block docx4j sized from a full-size run: its line-height over its line-box is the multiple but for docx4j's
     * rounding of the line-height, and its lines are read as before, the stated multiple aside (gate x722: taken as
     * stated, lines moved 0.1pt here and there in ordinary paragraphs).
     */
    @Test
    public void anOrdinaryBlockIsReadAsBefore() throws Exception {
        String block = "font-size=\"12pt\" line-height=\"16.103pt\" docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" ";
        String runs = "<fo:inline line-height=\"16.103pt\" docx4j:font=\"Courier\">aaaa bbbb cccc dddd eeee ffff gggg"
                + "</fo:inline><fo:inline line-height=\"16.051pt\" docx4j:font=\"Courier\"> hhhh iiii jjjj</fo:inline>";
        assertEquals(lineAreas(areaTree(fo(block, runs))),
                lineAreas(areaTree(fo(block + "docx4j:line-multiple=\"1.15\"", runs))));
    }

    /**
     * A multiple below 1 counts as 1: docx4j applies it to nothing, the block's and the spans' line-heights the plain
     * pitch (gate x722: corpus 536's 0.9, every line 11% tall where taken as stated). An ordinary block is read as
     * before; one sized from a subscript has the full-size box and no leading.
     */
    @Test
    public void aMultipleBelowOneCountsAsOne() throws Exception {
        String block = "font-size=\"12pt\" line-height=\"14pt\" docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" ";
        String runs = "<fo:inline line-height=\"14pt\" docx4j:font=\"Courier\">aaaa bbbb cccc dddd eeee ffff gggg"
                + "</fo:inline>";
        assertEquals(lineAreas(areaTree(fo(block, runs))),
                lineAreas(areaTree(fo(block + "docx4j:line-multiple=\"0.9\"", runs))));
        String sub = "font-size=\"7.8pt\" line-height=\"14pt\" docx4j:line-box=\"9.1pt\" docx4j:baseline=\"7.15pt\" "
                + "docx4j:line-multiple=\"0.9\"";
        String subRuns = "<fo:inline font-size=\"12pt\" line-height=\"14pt\" docx4j:font=\"Courier\">aaaa </fo:inline>"
                + "<fo:inline baseline-shift=\"-1.76pt\" font-size=\"7.8pt\"><fo:inline line-height=\"14pt\" "
                + "docx4j:font=\"Courier\">eeee ffff</fo:inline></fo:inline>";
        Element line = (Element) areaTree(fo(sub, subRuns)).getElementsByTagName("lineArea").item(0);
        assertEquals("14000", line.getAttribute("bpd"));
        assertEquals("0", line.getAttribute("space-after"));
    }

    /**
     * A paragraph of a raised space alone, sized from it: nothing on its line is measured, and the line is the declared
     * size's box times the multiple, as before this change (gate x724: corpus real2 4571's blank superscript
     * paragraphs, two thirds of Word's height where the drawn size's box took the multiple).
     */
    @Test
    public void aBlankLineOfASuperscriptSizedBlock() throws Exception {
        String block = "font-size=\"7.8pt\" line-height=\"16.1pt\" docx4j:line-box=\"9.1pt\" docx4j:baseline=\"7.15pt\" "
                + "white-space-treatment=\"preserve\" white-space-collapse=\"false\" ";
        String space = "<fo:inline baseline-shift=\"4pt\" font-size=\"7.8pt\"><fo:inline line-height=\"16.1pt\" "
                + "docx4j:font=\"Courier\"> </fo:inline></fo:inline>";
        Element line = (Element) areaTree(fo(block + "docx4j:line-multiple=\"1.15\"", space))
                .getElementsByTagName("lineArea").item(0);
        assertEquals("the declared size's box", "14000", line.getAttribute("bpd"));
        assertEquals("its leading", "2100", line.getAttribute("space-after"));
    }

    @Test
    public void aMultipleNotUnderstoodIsNone() {
        assertEquals(1.15, WordLineLayoutManager.lineMultiple(" 1.15 "), 0);
        assertEquals(0, WordLineLayoutManager.lineMultiple(null), 0);
        assertEquals(0, WordLineLayoutManager.lineMultiple("auto"), 0);
        assertEquals(0, WordLineLayoutManager.lineMultiple("0"), 0);
        assertEquals(0, WordLineLayoutManager.lineMultiple("-1.15"), 0);
        assertEquals(0, WordLineLayoutManager.lineMultiple("NaN"), 0);
        assertEquals(0, WordLineLayoutManager.lineMultiple("Infinity"), 0);
    }
}
