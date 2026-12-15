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
 * Apache FOP 2.12: a list read again after an edge on demand, laid out as the eager list (fop/CR-099). See README.md,
 * "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.After;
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
 * A page list read again after an obstacle's edge, read on demand (fop/CR-099, CR-096 phase 0c): the area tree is the
 * one the eager list gives, in both modes, for the shapes CR-099 §11's review named; and the lists read on demand
 * collect a bounded number of the flow's children, where the eager re-read collects the rest of the flow at every
 * edge. The check mode is on throughout: a pull that would change an element already exposed fails the layout.
 */
public class OnDemandRereadTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    @After
    public void clearProperties() {
        System.clearProperty(PageBreaker.ON_DEMAND_PROPERTY);
        System.clearProperty(PageBreaker.ON_DEMAND_CHECK_PROPERTY);
    }

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"";

    private static final String TEXT = " abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh"
            + " abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh abcdefgh";

    /** A page-anchored obstacle at page y 400 to 450, as a word processor's object, held in its paragraph. */
    private static String fixedShape(int width) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"fixed\" top=\"400pt\" left=\"72pt\" width=\"" + width
                + "pt\" height=\"50pt\" fox:wrap=\"square\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    /** An obstacle anchored in its paragraph, tall and narrow: a word processor's picture beside the text. */
    private static String anchoredShape(int height) {
        return "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"0pt\" left=\"0pt\" width=\"100pt\""
                + " height=\"" + height + "pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 9pt 0pt 9pt\" overflow=\"visible\"><fo:block font-size=\"0pt\""
                + " line-height=\"0pt\"/></fo:block-container></fo:block-container>";
    }

    private static String para(String attrs, String content, boolean word) {
        return "<fo:block" + attrs + (word ? WORD : "") + "><fo:inline docx4j:font=\"Courier\">" + content
                + "</fo:inline></fo:block>";
    }

    /** One obstacle a page, at a page's fifth paragraph: the cost case of CR-093 §10. */
    private static String everyPage(int pages, int width, boolean word) {
        StringBuilder sb = new StringBuilder();
        int k = 0;
        for (int p = 0; p < pages; p++) {
            for (int i = 0; i < 18; i++) {
                k++;
                sb.append(para("", (i == 4 ? fixedShape(width) : "") + "P" + k + TEXT, word));
            }
        }
        return sb.toString();
    }

    /** H1: obstacles on the first pages, the flow's first note later, cited where a list read on demand pulls it. */
    private static String firstNoteLate(boolean word) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 140; i++) {
            String content = (i % 18 == 5 && i < 80 ? fixedShape(100) : "") + "P" + i + TEXT;
            if (i == 95) {
                content += "<fo:footnote><fo:inline baseline-shift=\"super\" font-size=\"7pt\">1</fo:inline>"
                        + "<fo:footnote-body><fo:block font-size=\"9pt\" line-height=\"11pt\">1 A note, the flow's"
                        + " first.</fo:block></fo:footnote-body></fo:footnote>";
            }
            sb.append(para("", content, word));
        }
        return sb.toString();
    }

    /**
     * H3: pairs of paragraphs, each holding a tall narrow picture, the first paragraph long, so the second's holder
     * is pushed down by the lines narrowed beside the first, then plain paragraphs. (A second such pair after the
     * first throws in every release since fop/CR-094, read eagerly too: a fault of its own, not this CR's.)
     */
    private static String anchoredPairs(boolean word) {
        StringBuilder sb = new StringBuilder();
        StringBuilder longText = new StringBuilder();
        for (int j = 0; j < 12; j++) {
            longText.append(TEXT);
        }
        sb.append(para("", anchoredShape(300) + "A" + longText, word));
        sb.append(para("", anchoredShape(300) + "B" + TEXT, word));
        for (int j = 0; j < 48; j++) {
            sb.append(para("", "C" + j + TEXT, word));
        }
        return sb.toString();
    }

    /**
     * A band on the first page, and pages below it paragraphs holding only a leading tab docx4j measured, a fixed
     * tab (fop/CR-024 §13.10), as fs9's 5075 ends. Read eagerly, the list read again beside the band breaks every
     * later paragraph beside it, and the tab's leader was left as that breaking set it.
     */
    private static String fixedTabsBelowBand() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 120; i++) {
            sb.append(para("", (i == 5 ? fixedShape(100) : "") + "P" + i + TEXT, true));
            if (i % 10 == 0) {
                sb.append("<fo:block" + WORD + " docx4j:tab-default=\"720\" docx4j:tab-ind=\"0:0:.\""
                        + " docx4j:tabs=\"3900:left:none\"><fo:inline><fo:leader docx4j:tab=\"fixed\""
                        + " leader-length=\"195pt\" leader-pattern=\"space\"/></fo:inline></fo:block>");
            }
        }
        return sb.toString();
    }

    /** Forced page breaks between obstacles, a keep-with-next chain and a table across a band. */
    private static String breaksKeepsTable(boolean word) {
        StringBuilder sb = new StringBuilder();
        for (int p = 0; p < 6; p++) {
            for (int i = 0; i < 14; i++) {
                String attrs = i == 0 && p > 0 ? " break-before=\"page\"" : i >= 8 && i < 12
                        ? " keep-with-next.within-page=\"always\"" : "";
                sb.append(para(attrs, (i == 4 ? fixedShape(451) : "") + "P" + p + "." + i + TEXT, word));
            }
            sb.append("<fo:table width=\"100%\" table-layout=\"fixed\"><fo:table-column column-width=\"100%\"/>"
                    + "<fo:table-body>");
            for (int r = 0; r < 12; r++) {
                sb.append("<fo:table-row><fo:table-cell><fo:block>row " + r + "</fo:block></fo:table-cell>"
                        + "</fo:table-row>");
            }
            sb.append("</fo:table-body></fo:table>");
        }
        return sb.toString();
    }

    private static String areaTree(String flow, boolean word, boolean onDemand) throws Exception {
        System.setProperty(PageBreaker.ON_DEMAND_PROPERTY, onDemand ? "true" : "false");
        System.setProperty(PageBreaker.ON_DEMAND_CHECK_PROPERTY, "true");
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

    /**
     * The area trees with the list read on demand and eagerly are the same; @return the children it collected. The
     * element-list observers a test before may have left registered for the JVM (DebugHelper's) are put aside, since
     * under an observer a list is read eagerly (CR-099 §11, H4).
     */
    private static long sameAsEager(String flow, boolean word) throws Exception {
        java.lang.reflect.Field observers = ElementListObserver.class.getDeclaredField("activeObservers");
        observers.setAccessible(true);
        Object saved = observers.get(null);
        observers.set(null, null);
        try {
            String eager = areaTree(flow, word, false);
            PageBreaker.ON_DEMAND_CHILDREN.set(0);
            String onDemand = areaTree(flow, word, true);
            long children = PageBreaker.ON_DEMAND_CHILDREN.get();
            assertEquals("the area tree read on demand", eager, onDemand);
            return children;
        } finally {
            observers.set(null, saved);
        }
    }

    @Test
    public void anObstacleOnEveryPageIsLaidOutAsTheEagerList() throws Exception {
        long narrow = sameAsEager(everyPage(20, 100, false), false);
        long wide = sameAsEager(everyPage(20, 451, false), false);
        // 360 paragraphs: the eager re-read collects the rest of the flow at each edge, about 13,000 children for
        // the narrow shape's 40 edges; read on demand, a few pages' worth at each
        assertTrue("read on demand, and bounded: " + narrow, narrow > 0 && narrow < 3000);
        assertTrue("read on demand, and bounded: " + wide, wide > 0 && wide < 3000);
    }

    @Test
    public void anObstacleOnEveryPageIsLaidOutAsTheEagerListInWordMode() throws Exception {
        long narrow = sameAsEager(everyPage(20, 100, true), true);
        assertTrue("read on demand, and bounded: " + narrow, narrow > 0 && narrow < 3000);
    }

    @Test
    public void theFlowsFirstNoteCitedLateTakesTheSeparator() throws Exception {
        sameAsEager(firstNoteLate(false), false);
        sameAsEager(firstNoteLate(true), true);
    }

    @Test
    public void anchoredPicturesInConsecutiveParagraphsAreDeferredAsInTheEagerList() throws Exception {
        sameAsEager(anchoredPairs(false), false);
        sameAsEager(anchoredPairs(true), true);
    }

    @Test
    public void aFixedTabPagesBelowABandKeepsItsLeader() throws Exception {
        sameAsEager(fixedTabsBelowBand(), true);
    }

    @Test
    public void forcedBreaksKeepsAndTablesAreLaidOutAsTheEagerList() throws Exception {
        sameAsEager(breaksKeepsTable(false), false);
        sameAsEager(breaksKeepsTable(true), true);
    }
}
