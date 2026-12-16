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
 * Apache FOP 2.12: a Word-mode line's top at a float's or a band's foot is its box's top (fop/CR-104). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A Word-mode line's top at the foot of a side float or of an obstacle's band (fop/CR-104, Enterprise CR-001 §6.6
 * item 127; ndb d94268aa8a, 0354a8143c, 3cb3ce78a0). Word mode's line box is Word's: the text with the font's line
 * gap, the auto multiple's extra below it emitted after the break as leading glue. The foot test read the line's top
 * a whole space-after above its box, as for FOP's own lines, whose box splits the leading around the text (CR-024
 * &#xa7;11.3), so a line whose top lies within its leading below the foot was set beside the float, narrowed.
 *
 * <p>A4, 72pt margins, so the column is 451.3pt wide; 10pt Courier. In Word mode at 1.15 each line's box is 12pt and
 * its leading 1.8pt, so the k-th line (from 0) of the anchor's paragraph and those after it has its top 13.8k below
 * the anchor's top: the sixth at 69pt. The float, or the obstacle, is 100pt wide at the column's end, its foot 68.5pt
 * below the anchor's top (the sixth line's top 0.5pt below it) or 69.5pt (0.5pt above it).</p>
 */
public class WordLineTopAtFootTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** Word mode's auto spacing at 1.15: a 12pt box, 1.8pt of leading below it. */
    private static final String MULTIPLE = " line-height=\"13.8pt\" docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\""
            + " docx4j:line-rule=\"auto\" docx4j:line-multiple=\"1.15\"";

    /** Word mode's single spacing: a 12pt box and no leading. */
    private static final String SINGLE = " line-height=\"12pt\" docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\""
            + " docx4j:line-rule=\"auto\" docx4j:line-multiple=\"1\"";

    /** FOP's own lines at 13.8pt, the leading split around the text. */
    private static final String FOP = " line-height=\"13.8pt\"";

    /** A right side float, 100pt wide and as high as its foot. */
    private static String sideFloat(String foot) {
        return "<fo:float float=\"right\"><fo:block-container width=\"100pt\" height=\"" + foot + "\">"
                + "<fo:block font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container></fo:float>";
    }

    /** An obstacle (CR-024): a positioned container at the column's end, from its anchor's top, square wrap. */
    private static String obstacle(String foot) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"0pt\" left=\"351.3pt\" width=\"100pt\""
                + " height=\"" + foot + "\" fox:wrap=\"square\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    /** Twelve one-line paragraphs, the first holding the float or the obstacle: the edge between paragraphs. */
    private static String lines(String holder, String spacing) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            sb.append("<fo:block").append(spacing).append(">").append(i == 0 ? holder : "")
                    .append(String.format("<fo:inline docx4j:font=\"Courier\">L%02d one line of text.</fo:inline>", i))
                    .append("</fo:block>");
        }
        return sb.toString();
    }

    /** One paragraph of the given number of words holding the float or the obstacle: the edge between its lines. */
    private static String paragraph(String holder, String spacing, int words) {
        StringBuilder sb = new StringBuilder("<fo:block").append(spacing).append(">").append(holder)
                .append("<fo:inline docx4j:font=\"Courier\">P");
        for (int i = 0; i < words; i++) {
            sb.append(String.format(" w%02dabcd", i));
        }
        return sb.append("</fo:inline></fo:block>").toString();
    }

    private static String areaTree(String flow, boolean word) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\">" + flow
                + "</fo:flow></fo:page-sequence></fo:root>";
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

    private static final Pattern LINE_IPD = Pattern.compile("<lineArea [^>]*ipd=\"(\\d+)\"");

    private static final Pattern FLOW_BPD = Pattern.compile("<flow [^>]*bpd=\"(\\d+)\"");

    /** @return each line's width on the first page, n for narrowed (under the column's 451.3pt), F for full */
    private static String lineWidths(String areaTree) {
        Matcher m = LINE_IPD.matcher(areaTree.split("<pageViewport")[1]);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            sb.append(Integer.parseInt(m.group(1)) < 451300 ? 'n' : 'F');
        }
        return sb.toString();
    }

    /** @return the first page's flow height */
    private static int flowHeight(String areaTree) {
        Matcher m = FLOW_BPD.matcher(areaTree.split("<pageViewport")[1]);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /**
     * Twelve one-line paragraphs at 1.15 (d94268aa8a's shape: the edge between two paragraphs): the sixth, whose top
     * lies 0.5pt below the foot, is full width and stays where it is (twelve lines at their pitch, nothing cleared);
     * with the foot 0.5pt below that top, it is beside the float or the obstacle.
     */
    private static void betweenParagraphs(boolean band) throws Exception {
        String below = areaTree(lines(band ? obstacle("68.5pt") : sideFloat("68.5pt"), MULTIPLE), true);
        assertEquals("the sixth line's top 0.5pt below the foot: full width", "nnnnnFFFFFFF", lineWidths(below));
        assertEquals("and where it was", 165600, flowHeight(below));
        String above = areaTree(lines(band ? obstacle("69.5pt") : sideFloat("69.5pt"), MULTIPLE), true);
        assertEquals("the sixth line's top 0.5pt above the foot: beside it", "nnnnnnFFFFFF", lineWidths(above));
        assertEquals("and where it was", 165600, flowHeight(above));
    }

    /**
     * One paragraph at 1.15 (0354a8143c's shape: the edge between two of its lines): its sixth line, whose top lies
     * 0.5pt below the foot, is full width; with the foot 0.5pt below that top, it is beside the float or the obstacle.
     */
    private static void insideAParagraph(boolean band) throws Exception {
        String below = areaTree(paragraph(band ? obstacle("68.5pt") : sideFloat("68.5pt"), MULTIPLE, 100), true);
        assertEquals("the sixth line's top 0.5pt below the foot: full width", "nnnnnFF",
                lineWidths(below).substring(0, 7));
        String above = areaTree(paragraph(band ? obstacle("69.5pt") : sideFloat("69.5pt"), MULTIPLE, 100), true);
        assertEquals("the sixth line's top 0.5pt above the foot: beside it", "nnnnnnF",
                lineWidths(above).substring(0, 7));
    }

    @Test
    public void aWordLineWhoseTopLiesBelowAFloatsFootIsFullWidthBetweenParagraphs() throws Exception {
        betweenParagraphs(false);
    }

    @Test
    public void aWordLineWhoseTopLiesBelowAFloatsFootIsFullWidthInsideAParagraph() throws Exception {
        insideAParagraph(false);
    }

    @Test
    public void aWordLineWhoseTopLiesBelowABandsFootIsFullWidthBetweenParagraphs() throws Exception {
        betweenParagraphs(true);
    }

    @Test
    public void aWordLineWhoseTopLiesBelowABandsFootIsFullWidthInsideAParagraph() throws Exception {
        insideAParagraph(true);
    }

    /**
     * Beside an obstacle the widows keep a paragraph's last line with the one before it: the boundary is a break of
     * infinite penalty, class line, where only the band's edge may lie (CR-024 &#xa7;11.4). A paragraph of six lines,
     * its last line's top 0.5pt below the foot: that line is full width there too.
     */
    @Test
    public void aWordLineTheWidowsKeepIsFullWidthBelowABandsFoot() throws Exception {
        assertEquals("the last line's top 0.5pt below the foot: full width", "nnnnnF",
                lineWidths(areaTree(paragraph(obstacle("68.5pt"), MULTIPLE, 41), true)));
        assertEquals("the last line's top 0.5pt above the foot: beside it", "nnnnnn",
                lineWidths(areaTree(paragraph(obstacle("69.5pt"), MULTIPLE, 41), true)));
    }

    /**
     * Single spacing: no leading below the box, and the test as it was. Each line's top is 12k below the anchor's,
     * the sixth at 60pt: full width with the foot at 59.5pt, beside the float or the obstacle with it at 60.5pt.
     */
    @Test
    public void singleSpacedWordLinesAreUnchanged() throws Exception {
        for (boolean band : new boolean[] {false, true}) {
            assertEquals("the sixth line's top 0.5pt below the foot", "nnnnnFFFFFFF",
                    lineWidths(areaTree(lines(band ? obstacle("59.5pt") : sideFloat("59.5pt"), SINGLE), true)));
            assertEquals("the sixth line's top 0.5pt above the foot", "nnnnnnFFFFFF",
                    lineWidths(areaTree(lines(band ? obstacle("60.5pt") : sideFloat("60.5pt"), SINGLE), true)));
        }
    }

    /** FOP's own lines keep their leading in the box, and the test as it was (CR-024 &#xa7;11.3). */
    @Test
    public void fopsOwnLinesAreUnchanged() throws Exception {
        for (boolean band : new boolean[] {false, true}) {
            assertEquals("the sixth line's box 0.5pt below the foot", "nnnnnFFFFFFF",
                    lineWidths(areaTree(lines(band ? obstacle("68.5pt") : sideFloat("68.5pt"), FOP), false)));
            assertEquals("the sixth line's box 0.5pt above the foot", "nnnnnnFFFFFF",
                    lineWidths(areaTree(lines(band ? obstacle("69.5pt") : sideFloat("69.5pt"), FOP), false)));
        }
    }
}
