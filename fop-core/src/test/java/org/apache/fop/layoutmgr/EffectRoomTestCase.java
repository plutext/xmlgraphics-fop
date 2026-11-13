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
 * Apache FOP 2.12: a run's effect room in its Word line, and its text areas marked for the text-effect painter
 * (fop/CR-043). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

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
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A run's {@code docx4j:effect-room} in Word mode (fop/CR-043, docx4j CR-083 phase 5, D22 and the round cr083-phase5):
 * the room is added to the run's box, each run's own reach, the line taking the most; exact spacing gives none,
 * atLeast's slack absorbs it with the baseline moved up by the room below, auto's multiple applies to it. And a run's
 * {@code docx4j:text-effect} put on its text areas with Word's box for the run.
 *
 * <p>Courier 12pt in a block whose Word box is 14pt with the baseline at 11pt: a run's box is 11pt above its baseline
 * and 3pt below.</p>
 */
public class EffectRoomTestCase {

    private static final String NS = "xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\"";

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String fo(String rule, String lineHeight, String blockAttrs, String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"300pt\" "
                + "page-height=\"400pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"" + lineHeight + "\" "
                + "docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" docx4j:line-rule=\"" + rule + "\" "
                + blockAttrs + ">" + content + "</fo:block>"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\">next</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static Document areaTree(String fo) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** @return {the first line's height, its first text's baseline from the line's top} */
    private static int[] firstLine(String fo) throws Exception {
        Element line = (Element) areaTree(fo).getElementsByTagName("lineArea").item(0);
        Element text = (Element) line.getElementsByTagName("text").item(0);
        int baseline = Integer.parseInt(text.getAttribute("offset")) + Integer.parseInt(text.getAttribute("baseline"));
        return new int[] {Integer.parseInt(line.getAttribute("bpd")), baseline};
    }

    private static final String RUN = "plain <fo:inline docx4j:effect-room=\"6 4\">glow</fo:inline> text";
    private static final String PLAIN = "plain <fo:inline>glow</fo:inline> text";

    /** Auto spacing, single: the run's box 11 above and 3 below, its reach 17 and 7, so the line is 24pt. */
    @Test
    public void autoSpacingTakesTheRunsReach() throws Exception {
        assertArrayEquals(new int[] {14000, 11000}, (firstLine(fo("auto", "14pt", "", PLAIN))));
        assertArrayEquals(new int[] {24000, 17000}, (firstLine(fo("auto", "14pt", "", RUN))));
    }

    /** Auto's multiple applies to the room (wb81-13: 1.15 measured 22.08, predicted 22.07): the leading below a 24pt
     *  line at 1.15 is 3.6pt, below a plain one 2.1pt. */
    @Test
    public void autosMultipleAppliesToTheRoom() throws Exception {
        NodeList lines = areaTree(fo("auto", "16.1pt", "", RUN + " and more words to wrap onto a second line"))
                .getElementsByTagName("lineArea");
        Element first = (Element) lines.item(0);
        Element second = (Element) lines.item(1);
        assertEquals("24000", first.getAttribute("bpd"));
        assertEquals("3600", first.getAttribute("space-after"));
        assertEquals("14000", second.getAttribute("bpd"));
        assertEquals("2100", second.getAttribute("space-after"));
    }

    /** Exact spacing gives no room (wb81: every pitch 24.0). */
    @Test
    public void exactSpacingGivesNone() throws Exception {
        assertArrayEquals((firstLine(fo("exact", "14pt", "", PLAIN))),
                (firstLine(fo("exact", "14pt", "", RUN))));
    }

    /** AtLeast with slack: the line keeps its 30pt and its baseline moves up by the room below (wb81). */
    @Test
    public void atLeastSlackKeepsTheLineAndRaisesTheBaselineByTheRoomBelow() throws Exception {
        assertArrayEquals(new int[] {30000, 27000}, (firstLine(fo("atLeast", "30pt", "", PLAIN))));
        assertArrayEquals(new int[] {30000, 23000}, (firstLine(fo("atLeast", "30pt", "", RUN))));
    }

    /** AtLeast under the natural height: the room as at single spacing. */
    @Test
    public void atLeastUnderTheReachTakesIt() throws Exception {
        assertArrayEquals(new int[] {24000, 17000}, (firstLine(fo("atLeast", "14pt", "", RUN))));
    }

    /** The line takes the most of its runs' reaches, above and below apart. */
    @Test
    public void theLineTakesEachRunsMost() throws Exception {
        String two = "x <fo:inline docx4j:effect-room=\"6 1\">a</fo:inline> "
                + "<fo:inline docx4j:effect-room=\"2pt 5pt\">b</fo:inline>";
        assertArrayEquals(new int[] {25000, 17000}, (firstLine(fo("auto", "14pt", "", two))));
    }

    /** A raised run's room is its unraised box's: the shift doesn't count (wb81, a superscript). */
    @Test
    public void aRaisedRunsRoomIsItsUnraisedBoxs() throws Exception {
        String raised = "plain <fo:inline baseline-shift=\"4pt\" docx4j:effect-room=\"6 4\">glow</fo:inline>";
        assertArrayEquals(new int[] {24000, 17000}, (firstLine(fo("auto", "14pt", "", raised))));
    }

    /** An empty paragraph (docx4j writes a preserved space) whose mark has an effect: the room on the block. */
    @Test
    public void anEmptyParagraphTakesTheBlocksRoom() throws Exception {
        String attrs = "white-space-treatment=\"preserve\" docx4j:effect-room=\"3 2\"";
        assertArrayEquals(new int[] {19000, 14000}, (firstLine(fo("auto", "14pt", attrs, " "))));
    }

    /** A paragraph of spaces alone takes none, though its run has room (wb81): its spaces make no box. Preserved as
     *  docx4j writes them; with white-space-collapse on, FOP lays no line at all. */
    @Test
    public void aParagraphOfSpacesAloneTakesNone() throws Exception {
        String attrs = "white-space-treatment=\"preserve\" white-space-collapse=\"false\"";
        Element line = (Element) areaTree(fo("auto", "14pt", attrs,
                "<fo:inline docx4j:effect-room=\"6 4\">   </fo:inline>")).getElementsByTagName("lineArea").item(0);
        assertEquals("14000", line.getAttribute("bpd"));
    }

    /** A line with no room is not touched, though its descent is below 0: a Word box smaller than the block font's
     *  ascent, with nothing measurable on the line (corpus 6116 and 8236, 0.712pt boxes, which r85's first build moved
     *  6.8pt by raising that descent to 0). The line is its box. */
    @Test
    public void aLineWithoutRoomIsNotTouched() throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"300pt\" "
                + "page-height=\"400pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"0.712pt\" "
                + "docx4j:line-box=\"0.712pt\" docx4j:line-rule=\"auto\"><fo:leader/></fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        Element line = (Element) areaTree(fo).getElementsByTagName("lineArea").item(0);
        assertEquals("712", line.getAttribute("bpd"));
    }

    /** The id goes on the run's text areas, with Word's box for the run; nothing on the others. */
    @Test
    public void theIdAndTheRunsBoxAreOnItsTextAreas() throws Exception {
        Document doc = areaTree(fo("auto", "14pt", "",
                "plain <fo:inline docx4j:text-effect=\"fx1\"><fo:inline>glow</fo:inline></fo:inline> text"));
        NodeList texts = doc.getElementsByTagName("text");
        int marked = 0;
        for (int i = 0; i < texts.getLength(); i++) {
            Element t = (Element) texts.item(i);
            String id = t.getAttributeNS(WordLayoutElementMapping.URI, WordLayoutElementMapping.TEXT_EFFECT);
            if (t.getTextContent().contains("glow")) {
                assertEquals("fx1", id);
                assertEquals("11000 3000",
                        t.getAttributeNS(WordLayoutElementMapping.URI, WordLayoutElementMapping.SPAN_BOX));
                marked++;
            } else {
                assertEquals("", id);
            }
        }
        assertEquals(1, marked);
    }

    /** The space suppressed at a line's break after a run's text is on the run's last area on that line (Word's frame
     *  includes it, wb80-02): Courier 12pt's space is 7.2pt; the paragraph's last line has none. */
    @Test
    public void theSpaceSuppressedAtALineBreakIsOnTheArea() throws Exception {
        Document doc = areaTree(fo("auto", "14pt", "", "<fo:inline docx4j:text-effect=\"fx1\">"
                + "abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh</fo:inline>"));
        NodeList lines = doc.getElementsByTagName("lineArea");
        Element first = (Element) ((Element) lines.item(0)).getElementsByTagName("text").item(0);
        Element second = (Element) ((Element) lines.item(1)).getElementsByTagName("text").item(0);
        assertEquals("7200", first.getAttributeNS(WordLayoutElementMapping.URI,
                WordLayoutElementMapping.TRAILING_SPACE));
        assertNull(second.getAttributeNodeNS(WordLayoutElementMapping.URI, WordLayoutElementMapping.TRAILING_SPACE));
    }

    /** Outside Word mode the id is still put on the area, without a box. */
    @Test
    public void theIdOutsideWordMode() throws Exception {
        String fo = fo("auto", "14pt", "", "<fo:inline docx4j:text-effect=\"fx1\">glow</fo:inline>");
        FopFactory factory = new FopFactoryBuilder(new File(".").toURI()).build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Element t = (Element) dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()))
                .getElementsByTagName("text").item(0);
        assertEquals("fx1", t.getAttributeNS(WordLayoutElementMapping.URI, WordLayoutElementMapping.TEXT_EFFECT));
        assertNull(t.getAttributeNodeNS(WordLayoutElementMapping.URI, WordLayoutElementMapping.SPAN_BOX));
    }

}
