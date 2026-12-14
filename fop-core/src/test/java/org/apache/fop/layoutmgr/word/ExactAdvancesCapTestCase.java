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
 * Apache FOP 2.12: hook exact-advances, the compression cap on the font's exact advances (fop/CR-090). See README.md,
 * "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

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
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOPException;
import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.fonts.ExactAdvances;
import org.apache.fop.fonts.FontInfo;
import org.apache.fop.fonts.base14.Courier;
import org.apache.fop.render.xml.XMLRenderer;

/**
 * Hook exact-advances (fop/CR-090): Word takes a justified line's next word if and only if its spaces need
 * compressing by no more than the cap, a quarter of their width, by the font's exact advances (docx4j-76's round
 * justcap: 120 cases, Windows at 300 and 600 dpi and the Mac alike). Where the font's metrics know them, Word mode
 * tests the cap on them; elsewhere on the whole millipoints the line was laid out with, as before.
 *
 * <p>The fonts are Courier with every advance 600.4/1000 em (12pt: exactly 7204.8, laid out as 7205) or 599.6/1000 em
 * (7195.2, laid out as 7195), each with and without {@link ExactAdvances}. "aaaaa bbbbb ccccc dddddd abc" is 28 of
 * them, four spaces. At 600.4 the rounding makes the line look longer than it is: at a measure of 194.53pt it needs
 * 7204.4 of an allowance of 7204.8 exactly and is taken, where by the rounded widths it needs 7210 of 7205 and is
 * refused. At 599.6 it looks shorter: at 194.268pt it needs 7197.6 of 7195.2 exactly and is refused, where the
 * rounded widths take it (7192 of 7195).</p>
 */
public class ExactAdvancesCapTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String TEXT = "aaaaa bbbbb ccccc dddddd abc iiiiiiiii jjjjjjjjj kkkkkkkkk";

    private static final String FIVE = "aaaaa bbbbb ccccc dddddd abc";

    private static final String FOUR = "aaaaa bbbbb ccccc dddddd";

    /** Courier with every advance {@code advance}/1000 em, laid out in whole millipoints as docx4j's widths are. */
    public static class RoundCourier extends Courier {
        final double advance;

        RoundCourier(double advance) {
            this.advance = advance;
        }

        @Override
        public int getWidth(int i, int size) {
            return (int) Math.round(advance * size / 1000.0) * 1000;
        }
    }

    /** The same, knowing its exact advances. */
    public static class ExactCourier extends RoundCourier implements ExactAdvances {
        ExactCourier(double advance) {
            super(advance);
        }

        public double getExactWidth(int i, int size) {
            return advance * size / 1000.0;
        }
    }

    /** The area tree's renderer, with the four test faces. */
    public static class TestFontsRenderer extends XMLRenderer {
        TestFontsRenderer(FOUserAgent ua) {
            super(ua);
        }

        @Override
        public void setupFontInfo(FontInfo fontInfo) throws FOPException {
            super.setupFontInfo(fontInfo);
            add(fontInfo, "FXL", "ExactLong", new ExactCourier(600.4));
            add(fontInfo, "FRL", "RoundLong", new RoundCourier(600.4));
            add(fontInfo, "FXS", "ExactShort", new ExactCourier(599.6));
            add(fontInfo, "FRS", "RoundShort", new RoundCourier(599.6));
        }

        private static void add(FontInfo fontInfo, String key, String family, Courier font) {
            fontInfo.addMetrics(key, font);
            fontInfo.addFontProperties(key, family, "normal", 400);
        }
    }

    private static String fo(String family, String width) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"" + width + "\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"" + family + "\" font-size=\"12pt\" line-height=\"14pt\""
                + " text-align=\"justify\">" + TEXT + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    /** The first line's text, words joined by single spaces. */
    private static String firstLine(String family, String width) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ua.setRendererOverride(new TestFontsRenderer(ua));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo(family, width).getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        StringBuilder sb = new StringBuilder();
        collectWords((Element) doc.getElementsByTagName("lineArea").item(0), sb);
        return sb.toString().trim().replaceAll(" +", " ");
    }

    private static void collectWords(Element el, StringBuilder sb) {
        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (!(n instanceof Element)) {
                continue;
            }
            Element c = (Element) n;
            if ("word".equals(c.getLocalName())) {
                sb.append(c.getTextContent());
            } else if ("space".equals(c.getLocalName())) {
                sb.append(' ');
            } else {
                collectWords(c, sb);
            }
        }
    }

    @Test
    public void aLineTheRoundingMakesLongerIsTakenAtTheCap() throws Exception {
        assertEquals("by the rounded widths: refused", FOUR, firstLine("RoundLong", "194.53pt"));
        assertEquals("exactly within the cap: taken", FIVE, firstLine("ExactLong", "194.53pt"));
        assertEquals("exactly over it: refused", FOUR, firstLine("ExactLong", "194.529pt"));
    }

    @Test
    public void aLineTheRoundingMakesShorterIsRefusedOverTheCap() throws Exception {
        assertEquals("by the rounded widths: taken", FIVE, firstLine("RoundShort", "194.268pt"));
        assertEquals("exactly over the cap: refused", FOUR, firstLine("ExactShort", "194.268pt"));
        assertEquals("exactly within it: taken", FIVE, firstLine("ExactShort", "194.271pt"));
    }

    @Test
    public void aLineThatFitsUncompressedIsTakenEitherWay() throws Exception {
        assertEquals(FIVE, firstLine("ExactLong", "202pt"));
        assertEquals(FIVE, firstLine("RoundLong", "202pt"));
    }
}
