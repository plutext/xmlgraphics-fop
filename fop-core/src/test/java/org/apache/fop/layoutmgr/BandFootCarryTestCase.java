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
 * Apache FOP 2.12: hook obstacles-in-the-line, the page's foot read in a list beside a band (fop/CR-098). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Where widows, orphans or a keep leave no legal break beside an obstacle's band above the body's foot (fop/CR-098,
 * Enterprise CR-001 §6.6 item 124's fault 2; plutext/xmlgraphics-fop issue 1). The page ends at the last legal break
 * whose content fits, the list's start where none does, and the rest goes to the next page at its width there; the
 * lines of a paragraph laid before a restart at the band's edge count toward its orphans. Word's round regionobst2
 * (rq01, rq03, rq21): the break decided on the narrowed lines, a carried line set at its own page's width. Before
 * this, the first legal break was taken past the foot, and the lines up to it were drawn below the body.
 *
 * <p>Both modes. {@link BandPastFootTestCase}'s page: A4, margins 72pt, the body 697.9pt tall; Courier 10pt on 12pt
 * lines, three-line paragraphs at the column's width, four beside the band; a 100pt obstacle at the column's start,
 * 9pt either side, fixed from 750pt to 790pt on the page (678pt to 718pt in the body, across its foot), held in the
 * first paragraph. A spacer before the paragraphs moves where the band's top falls among the lines.</p>
 */
public class BandFootCarryTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    private static final int BODY = 697900;

    private static final int LINE = 12000;

    private static final int PARAGRAPHS = 24;

    private static final String TEXT = " abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh"
            + " abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh"
            + " abcdefgh abcdefgh abcdefgh abcdefgh";

    private static String holder() {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\""
                + " keep-with-next.within-page=\"always\"><fo:block-container absolute-position=\"fixed\" top=\"750pt\""
                + " left=\"72pt\" width=\"100pt\" height=\"40pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    private static String flow(int spacer, int widows, boolean word) {
        String keeps = " widows=\"" + widows + "\" orphans=\"" + widows + "\"" + (word ? WORD : "");
        StringBuilder sb = new StringBuilder();
        if (spacer > 0) {
            sb.append("<fo:block-container height=\"").append(spacer).append("pt\"><fo:block/></fo:block-container>");
        }
        for (int i = 1; i <= PARAGRAPHS; i++) {
            sb.append("<fo:block").append(keeps).append(">").append(i == 1 ? holder() : "")
                    .append("<fo:inline docx4j:font=\"Courier\">P").append(i < 10 ? "0" : "").append(i).append(TEXT)
                    .append("</fo:inline></fo:block>");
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

    /** Each page's flow height, as the area tree records it. */
    private static List<Integer> flowHeights(Document doc) {
        List<Integer> heights = new ArrayList<Integer>();
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            int h = 0;
            NodeList flows = ((Element) pages.item(p)).getElementsByTagName("flow");
            for (int i = 0; i < flows.getLength(); i++) {
                h = Math.max(h, Integer.parseInt(((Element) flows.item(i)).getAttribute("bpd")));
            }
            heights.add(h);
        }
        return heights;
    }

    /** The paragraph labels drawn, in order. */
    private static String labels(Document doc) {
        StringBuilder sb = new StringBuilder();
        NodeList words = doc.getElementsByTagName("word");
        Pattern label = Pattern.compile("^P\\d\\d$");
        for (int i = 0; i < words.getLength(); i++) {
            String w = words.item(i).getTextContent();
            Matcher m = label.matcher(w);
            if (m.matches()) {
                sb.append(w).append(' ');
            }
        }
        return sb.toString().trim();
    }

    private static String allLabels() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= PARAGRAPHS; i++) {
            sb.append('P').append(i < 10 ? "0" : "").append(i).append(' ');
        }
        return sb.toString().trim();
    }

    /** Every paragraph drawn, on two pages, each page's flow within the body; @return page 1's flow height */
    private static int withinTheBody(int spacer, int widows, boolean word) throws Exception {
        Document doc = layout(flow(spacer, widows, word), word);
        List<Integer> heights = flowHeights(doc);
        assertEquals("every paragraph drawn", allLabels(), labels(doc));
        assertEquals("two pages " + heights, 2, heights.size());
        for (int h : heights) {
            assertTrue("a page's flow within the body: " + heights, h <= BODY);
        }
        return heights.get(0);
    }

    /**
     * Widows and orphans of 2: the next box after a break beside the band fits above the foot, but the break after it
     * is no legal one, and the next lies past the foot. The page ends at the break: the content up to the next legal
     * break crosses the foot (rule (a)). The page had ended 10pt past the body.
     */
    @Test
    public void thePageEndsAtTheLastLegalBreakThatFits() throws Exception {
        withinTheBody(0, 2, false);
    }

    @Test
    public void thePageEndsAtTheLastLegalBreakThatFitsInWordMode() throws Exception {
        withinTheBody(0, 2, true);
    }

    /**
     * Widows and orphans of 3, the band's top 10pt lower among the lines: no legal break of the list beside the band
     * lies above the foot, and the page ends at the list's start (rule (b)), the list read again on the next page.
     * The page had ended 8pt past the body.
     */
    @Test
    public void aListBesideTheBandWithNoBreakAboveTheFootGoesToTheNextPage() throws Exception {
        withinTheBody(10, 3, false);
    }

    @Test
    public void aListBesideTheBandWithNoBreakAboveTheFootGoesToTheNextPageInWordMode() throws Exception {
        withinTheBody(10, 3, true);
    }

    /**
     * Widows and orphans of 2, the band's top 9pt lower: the list beside the band begins after a paragraph's first
     * line, and a break after the list's first line, the paragraph's second, is legal by the paragraph's own lines,
     * as Word counts them (rq21: that line kept beside the shape). Counted from the restart, there was none, and the
     * page ended two lines short of the foot: a line carried that fits.
     */
    @Test
    public void theLinesBeforeARestartCountTowardItsOrphans() throws Exception {
        int page1 = withinTheBody(9, 2, false);
        assertTrue("page 1 filled to within two lines of the foot: " + page1, page1 > BODY - 2 * LINE);
    }

    @Test
    public void theLinesBeforeARestartCountTowardItsOrphansInWordMode() throws Exception {
        int page1 = withinTheBody(9, 2, true);
        assertTrue("page 1 filled to within two lines of the foot: " + page1, page1 > BODY - 2 * LINE);
    }
}
