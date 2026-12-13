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
 * Apache FOP 2.12: Word mode's auto leading on a line an inline picture raises taken of the line's text (fop/CR-086).
 * See README.md, "Changes from Apache FOP 2.11". */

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
 * fop/CR-086: in Word mode, automatic spacing's leading on a line an inline picture raises is the multiple of the
 * line's text, not of the picture's height. docx4j-76's round tier2 (Word 365 for Windows, Word for Mac alike,
 * 2026-12-13): a 72pt picture first on a line of a 12pt paragraph at 1.15 lines has the next line one ordinary line
 * of the paragraph below its baseline (t2p02), where the fork put the surplus of 1.15 x the picture's line below it;
 * a picture alone on a line, a line break after it, has the paragraph's own line's leading (t2b06).
 *
 * <p>The blocks here are sized as docx4j sizes a 12pt paragraph at 1.15 lines: Courier, its line-box 14pt and
 * baseline 11pt, its line-height 16.1pt, the multiple stated.</p>
 */
public class PictureLineLeadingTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = "xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\"";

    private static final String BLOCK = "font-size=\"12pt\" line-height=\"16.1pt\" docx4j:line-box=\"14pt\" "
            + "docx4j:baseline=\"11pt\" docx4j:line-rule=\"auto\" docx4j:line-multiple=\"1.15\"";

    /** a picture whose bottom sits on the baseline, the given points square */
    private static String picture(int points) {
        return "<fo:instream-foreign-object content-width=\"" + points + "pt\" content-height=\"" + points + "pt\">"
                + "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"" + points + "\" height=\"" + points + "\">"
                + "<rect width=\"" + points + "\" height=\"" + points + "\" fill=\"gray\"/></svg>"
                + "</fo:instream-foreign-object>";
    }

    private static final String TEXT = "aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj kkkk llll mmmm nnnn";

    private static String run(String content) {
        return "<fo:inline font-size=\"12pt\" line-height=\"16.1pt\" docx4j:font=\"Courier\">" + content
                + "</fo:inline>";
    }

    private static String fo(String blockAttributes, String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"200pt\" "
                + "page-height=\"400pt\" margin=\"0pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block font-family=\"Courier\" " + blockAttributes + ">"
                + content + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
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

    /** {each line's box (its area's height), the leading below it} */
    private static int[][] lines(Document doc) {
        NodeList lines = doc.getElementsByTagName("lineArea");
        int[][] out = new int[lines.getLength()][];
        for (int i = 0; i < lines.getLength(); i++) {
            Element line = (Element) lines.item(i);
            String after = line.getAttribute("space-after");
            out[i] = new int[] {Integer.parseInt(line.getAttribute("bpd")),
                    after.length() == 0 ? 0 : Integer.parseInt(after)};
        }
        return out;
    }

    /** t2p02's shape: the picture first on the paragraph's first line, text beside it and on the lines after. */
    @Test
    public void thePicturesLineTakesTheTextsLeading() throws Exception {
        int[][] lines = lines(areaTree(fo(BLOCK, run(picture(72) + " " + TEXT))));
        assertEquals(4, lines.length);
        // the picture's 72pt above the baseline, the text's 3pt below it
        assertEquals("box", 75000, lines[0][0]);
        // 1.15 x the text's 14pt line less the line: 2.1pt, where the whole 75pt box's was 11.25pt
        assertEquals("leading", 2100, lines[0][1]);
        for (int i = 1; i < lines.length; i++) {
            assertEquals("box", 14000, lines[i][0]);
            assertEquals("leading", 2100, lines[i][1]);
        }
    }

    /** t2p04's shape: text before the picture on its line. */
    @Test
    public void soWhereThePictureIsNotFirst() throws Exception {
        int[][] lines = lines(areaTree(fo(BLOCK, run("aaaa " + picture(72) + " " + TEXT))));
        assertEquals(75000, lines[0][0]);
        assertEquals(2100, lines[0][1]);
    }

    /** t2b06's shape: the picture alone on a line, a line break after it, then text; no descent, as before, and the
     *  paragraph's own line's leading, not the picture's 10.8pt. */
    @Test
    public void aPictureAloneOnALineTakesTheParagraphsLeading() throws Exception {
        int[][] lines = lines(areaTree(fo(BLOCK + " linefeed-treatment=\"preserve\"",
                run(picture(60) + "&#x0A;aaaa bbbb"))));
        assertEquals(2, lines.length);
        assertEquals("box", 60000, lines[0][0]);
        assertEquals("leading", 2100, lines[0][1]);
        assertEquals("box", 14000, lines[1][0]);
        assertEquals("leading", 2100, lines[1][1]);
    }

    /** A picture no taller than the text raises nothing: the line is the text's, as before. */
    @Test
    public void aSmallPictureChangesNothing() throws Exception {
        int[][] lines = lines(areaTree(fo(BLOCK, run("aaaa " + picture(8) + " " + TEXT))));
        assertEquals(14000, lines[0][0]);
        assertEquals(2100, lines[0][1]);
    }

    /** At single spacing there is no leading to take, picture or not. */
    @Test
    public void singleSpacingHasNoLeading() throws Exception {
        String single = "font-size=\"12pt\" line-height=\"14pt\" docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" "
                + "docx4j:line-rule=\"auto\" docx4j:line-multiple=\"1\"";
        int[][] lines = lines(areaTree(fo(single, "<fo:inline font-size=\"12pt\" line-height=\"14pt\" "
                + "docx4j:font=\"Courier\">" + picture(72) + " " + TEXT + "</fo:inline>")));
        assertEquals(75000, lines[0][0]);
        assertEquals(0, lines[0][1]);
    }

    /**
     * A paragraph docx4j marks as a picture alone (WordLayoutFixups.imageOnlyLineBox: its line-box and baseline the
     * picture's height, its line-height the picture's plus the multiple's leading of the paragraph font's line, no
     * line-multiple) is left as it was: its leading is the one it states, 2.1pt.
     */
    @Test
    public void docx4jsPictureOnlyParagraphIsAsItWas() throws Exception {
        String imageOnly = "font-size=\"12pt\" line-height=\"74.1pt\" docx4j:line-box=\"72pt\" "
                + "docx4j:baseline=\"72pt\" docx4j:line-rule=\"auto\"";
        int[][] lines = lines(areaTree(fo(imageOnly, "<fo:inline font-size=\"12pt\" line-height=\"74.1pt\">"
                + picture(72) + "</fo:inline>")));
        assertEquals(1, lines.length);
        assertEquals(72000, lines[0][0]);
        assertEquals(2100, lines[0][1]);
    }

    /** The rule itself: the text's line where a picture raises the line, the paragraph's where there is no text. */
    @Test
    public void multipliedBox() {
        // no picture, or one no taller than the text: the box
        assertEquals(14000, WordLineLayoutManager.multipliedBox(14000, 3000, 11000, 0, 14000, 11000, 14000));
        assertEquals(14000, WordLineLayoutManager.multipliedBox(14000, 3000, 11000, 8000, 14000, 11000, 14000));
        // a picture over the text: the text's ascent and descent
        assertEquals(14000, WordLineLayoutManager.multipliedBox(75000, 3000, 11000, 72000, 14000, 11000, 14000));
        // a line of smaller text beside the picture: that text's line
        assertEquals(9000, WordLineLayoutManager.multipliedBox(74000, 2000, 7000, 72000, 14000, 11000, 14000));
        // no text on the line: the paragraph's line
        assertEquals(14000, WordLineLayoutManager.multipliedBox(60000, 0, 0, 60000, 14000, 11000, 14000));
        // docx4j's picture-only paragraph (line-box == baseline): the box, as before
        assertEquals(72000, WordLineLayoutManager.multipliedBox(72000, 0, 0, 72000, 72000, 72000, 72000));
    }
}
