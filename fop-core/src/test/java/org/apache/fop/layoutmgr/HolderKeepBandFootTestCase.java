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
 * Apache FOP 2.12: hook obstacles-in-the-line, a page-anchored obstacle's holder kept with its line at a band's foot,
 * and its band taken up on the page the holder lands on (fop/CR-084). See README.md, "Changes from Apache FOP
 * 2.11". */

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
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A page-anchored picture's holder kept with its paragraph's first line, where a band's foot lies between the page's
 * last line and the body's foot (fop/CR-084; docx4j-76's CR-100 bench, 30aaf19677). docx4j writes a page-anchored
 * picture as a fixed container in a zero-height holder first in its paragraph, kept with the next. The holder goes to
 * the next page with its line, and the picture's band is taken up there: the line goes beside it.
 *
 * <p>Both modes. A4, a column of 451.3pt, Courier 10pt on 12pt lines, one line a paragraph, 58 lines to the page (the
 * body is 697.9pt). Three page-anchored pictures, each 200pt wide at the column's start, square on both sides, 9pt
 * either side, so the lines beside them start 209pt in and are 242.3pt wide. The first, 300pt tall at the body's top,
 * is held before the first paragraph; the second, 297pt tall from 400pt down, before the 21st, its foot at 697pt,
 * between the 58th line's foot (696pt) and the body's; the third, 250pt tall at the body's top, by the 59th
 * paragraph, which no longer fits.</p>
 */
public class HolderKeepBandFootTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    private static final int BESIDE = 242300;
    private static final int FULL = 451300;

    /** A one-line paragraph, its run naming its document font as docx4j writes every run; a holder first if given. */
    private static String para(String label, String holder, boolean word) {
        return "<fo:block" + (word ? WORD : "") + ">" + holder + "<fo:inline docx4j:font=\"Courier\">" + label
                + " abcde abcde</fo:inline></fo:block>";
    }

    /** A zero-height holder and its fixed container, 200pt wide at the column's start, from page y top. */
    private static String holder(int top, int height, boolean keep) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\""
                + (keep ? " keep-with-next.within-page=\"always\" keep-with-next.within-column=\"always\"" : "")
                + "><fo:block-container absolute-position=\"fixed\" top=\"" + top + "pt\" left=\"72pt\" width=\"200pt\""
                + " height=\"" + height + "pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    /**
     * @param paragraphs the paragraphs before the third picture's
     * @param secondHeight the second picture's height, its foot 400pt below the body's top plus it
     */
    private static String flow(int paragraphs, int secondHeight, boolean word) {
        StringBuilder sb = new StringBuilder(holder(72, 300, false));
        for (int i = 1; i <= paragraphs; i++) {
            sb.append(para("P" + (i < 10 ? "0" : "") + i, i == 21 ? holder(472, secondHeight, false) : "", word));
        }
        sb.append(para("H01", holder(72, 250, true), word));
        for (int i = 2; i <= 5; i++) {
            sb.append(para("H0" + i, "", word));
        }
        return sb.toString();
    }

    private static Document layout(String flow, boolean word) throws Exception {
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
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** The page (1-based) holding the fixed container of a height, or -1. */
    private static int pageOfFixed(Document doc, int heightMpt) {
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            NodeList blocks = ((Element) pages.item(p)).getElementsByTagName("block");
            for (int i = 0; i < blocks.getLength(); i++) {
                Element b = (Element) blocks.item(i);
                if ("fixed".equals(b.getAttribute("positioning"))
                        && String.valueOf(heightMpt).equals(b.getAttribute("bpd"))) {
                    return p + 1;
                }
            }
        }
        return -1;
    }

    /** {the page (1-based), the line's width} of the line beginning with a word, or null. */
    private static int[] line(Document doc, String first) {
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            NodeList lines = ((Element) pages.item(p)).getElementsByTagName("lineArea");
            for (int i = 0; i < lines.getLength(); i++) {
                Element l = (Element) lines.item(i);
                if (l.getTextContent().replaceAll("\\s+", " ").trim().startsWith(first + " ")) {
                    return new int[] {p + 1, Integer.parseInt(l.getAttribute("ipd"))};
                }
            }
        }
        return null;
    }

    private static void assertLine(Document doc, String first, int page, int width, boolean word) {
        String mode = word ? ", Word mode" : ", FOP's layout";
        int[] l = line(doc, first);
        assertEquals(first + "'s page" + mode, page, l[0]);
        assertEquals(first + "'s width" + mode, width, l[1]);
    }

    /**
     * The bench's shape: the second band's foot lies between the page's last line and the body's foot. The page-foot
     * test stopped at the holder, so the edge was taken at the keep after it: the holder stayed on page 1, its picture
     * drawn there, and H01 went to page 2 at full width. And once the holder went with its line, the third band,
     * armed for page 1 by the page's scan, was never armed on page 2: H01 still ran full width under the picture.
     */
    @Test
    public void aKeptHolderGoesWithItsLineAndItsBand() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(flow(58, 297, word), word);
            assertLine(doc, "P58", 1, BESIDE, word);
            assertEquals("the third picture's page" + (word ? ", Word mode" : ", FOP's layout"), 2,
                    pageOfFixed(doc, 250000));
            assertLine(doc, "H01", 2, BESIDE, word);
            assertLine(doc, "H02", 2, BESIDE, word);
        }
    }

    /**
     * The second band's foot above the page's last line: the keep alone moves the holder to page 2 with its line, as
     * before, but the third band, armed for page 1 by the page's scan, was not armed there either: H01 ran full width.
     */
    @Test
    public void aBandFootAboveTheLastLine() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(flow(58, 270, word), word);
            assertEquals(2, pageOfFixed(doc, 250000));
            assertLine(doc, "H01", 2, BESIDE, word);
        }
    }

    /** A holder that lands on the page its band was taken up for stays there, its band with it. */
    @Test
    public void aHolderOnThePageItWasTakenUpFor() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            Document doc = layout(flow(10, 297, word), word);
            assertEquals(1, pageOfFixed(doc, 250000));
            assertLine(doc, "H01", 1, BESIDE, word);
        }
    }
}
