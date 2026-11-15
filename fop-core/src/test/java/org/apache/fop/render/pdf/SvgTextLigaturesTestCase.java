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
 * Apache FOP 2.12: SVG text publishes its own letters after a ligature, and fox:gsub-features turns its ligatures
 * off (fop/CR-047). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.pdf;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;

/**
 * One PDF holding FO text and SVG text in DejaVuLGCSerif, read back glyph by glyph through its ToUnicode. The CMap
 * is one per document, so a glyph given the wrong text in SVG text was wrong in the FO text too (Enterprise CR-001
 * item 75). Each line is read as its text and the number of its glyphs that stand for more than one letter.
 */
public class SvgTextLigaturesTestCase {

    private static final String WORDS = "office reflection";

    private static final String TEXT = "font-family=\"DejaVuLGCSerif\" font-size=\"12\"";

    private static List<Line> lines;

    private static final class Line {
        private final StringBuilder text = new StringBuilder();
        private int ligatures;
        private final List<Float> xs = new ArrayList<Float>();
    }

    @BeforeClass
    public static void render() throws Exception {
        String conf = "<fop version=\"1.0\"><renderers><renderer mime=\"application/pdf\">"
                + "<filterList><value>null</value></filterList><fonts>"
                + "<font embed-url=\"test/resources/fonts/ttf/DejaVuLGCSerif.ttf\">"
                + "<font-triplet name=\"DejaVuLGCSerif\" style=\"normal\" weight=\"normal\"/></font>"
                + "</fonts></renderer></renderers></fop>";
        FopFactory factory = new FopConfParser(new ByteArrayInputStream(conf.getBytes("UTF-8")),
                new File(".").toURI()).getFopFactoryBuilder().build();
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" xmlns:xlink=\"http://www.w3.org/1999/xlink\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" width=\"300\" height=\"170\">"
                + "<defs><text id=\"u\" x=\"0\" y=\"0\" " + TEXT + ">" + WORDS + "</text></defs>"
                + "<text x=\"0\" y=\"20\" " + TEXT + ">" + WORDS + "</text>"
                + "<text fox:gsub-features=\"-liga\" x=\"0\" y=\"40\" " + TEXT + ">" + WORDS + "</text>"
                + "<text x=\"0\" y=\"60\" " + TEXT + ">office <tspan fox:gsub-features=\"-liga\">reflection</tspan>"
                + "</text>"
                + "<g fox:gsub-features=\"-liga\">"
                + "<text x=\"0\" y=\"80\" " + TEXT + ">" + WORDS + "</text>"
                + "<text x=\"0\" y=\"100\" " + TEXT + "><tspan fox:gsub-features=\"\">office</tspan> reflection"
                + "</text>"
                + "<use xlink:href=\"#u\" y=\"120\"/>"
                + "</g>"
                + "<text fox:gsub-features=\"-liga\" x=\"0 20 40 60 80 100\" y=\"140\" " + TEXT + ">office</text>"
                + "</svg>";
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"400pt\" page-height=\"400pt\" margin=\"20pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\" "
                + "font-family=\"DejaVuLGCSerif\" font-size=\"12pt\">"
                + "<fo:block>Before " + WORDS + "</fo:block>"
                + "<fo:block><fo:instream-foreign-object>" + svg + "</fo:instream-foreign-object></fo:block>"
                + "<fo:block>After " + WORDS + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_PDF, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        lines = read(out.toByteArray());
    }

    private static List<Line> read(byte[] pdf) throws IOException {
        final Map<Integer, Line> byY = new TreeMap<Integer, Line>();
        PDFTextStripper stripper = new PDFTextStripper() {
            @Override
            protected void processTextPosition(TextPosition position) {
                Integer y = Math.round(position.getYDirAdj());
                Line line = byY.get(y);
                if (line == null) {
                    line = new Line();
                    byY.put(y, line);
                }
                String unicode = position.getUnicode();
                line.text.append(unicode);
                if (unicode.length() > 1) {
                    line.ligatures++;
                }
                line.xs.add(position.getXDirAdj());
            }
        };
        try (PDDocument document = Loader.loadPDF(pdf)) {
            stripper.getText(document);
        }
        return new ArrayList<Line>(byY.values());
    }

    private static void assertLine(int index, String text, int ligatures) {
        Line line = lines.get(index);
        assertEquals("line " + index, text, line.text.toString());
        assertEquals("ligatures on line " + index + " (" + text + ")", ligatures, line.ligatures);
    }

    /** Every line reads its own letters, the FO text's before and after the SVG included. */
    @Test
    public void everyLineReadsItsOwnLetters() {
        assertEquals(9, lines.size());
        assertLine(0, "Before " + WORDS, 2);
        assertLine(8, "After " + WORDS, 2);
        for (int i = 1; i < 7; i++) {
            assertEquals("line " + i, WORDS, lines.get(i).text.toString());
        }
        assertEquals("office", lines.get(7).text.toString());
    }

    /** With no attribute, SVG text ligates as before: ffi and fl. */
    @Test
    public void svgTextWithNoAttributeLigates() {
        assertLine(1, WORDS, 2);
    }

    /** -liga on the text, on a tspan, or on an ancestor turns off the ligatures it reaches. */
    @Test
    public void minusLigaReachesTheTextItHolds() {
        assertLine(2, WORDS, 0);
        assertLine(3, WORDS, 1);
        assertLine(4, WORDS, 0);
    }

    /** An empty value is no delta, and ends the search: the tspan's office ligates, the g's reflection does not. */
    @Test
    public void anEmptyValueEndsTheSearch() {
        assertLine(5, WORDS, 1);
    }

    /** Text drawn through a use takes the value of the use's ancestors, as CSS inherits. */
    @Test
    public void textThroughAUseInheritsFromTheUsesAncestors() {
        assertLine(6, WORDS, 0);
    }

    /** With ligatures off and an x per character, each glyph sits at its own x. */
    @Test
    public void eachGlyphKeepsItsX() {
        List<Float> xs = lines.get(7).xs;
        assertEquals(6, xs.size());
        for (int i = 1; i < xs.size(); i++) {
            assertEquals("glyph " + i, 20f, xs.get(i) - xs.get(i - 1), 0.05f);
        }
    }
}
