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
 * Apache FOP 2.12: a list in a measured header or footer is laid out, where its measurement made its page again
 * without end (hook measured-region-extents, fop/CR-057). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;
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

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-057 (docx4j CR-089 phase 4, class O): a list in a header whose extent is measured (fox:extent="measured",
 * fop/CR-018). A list item asks the page provider whether the next page is narrower. Where the master was first used
 * after the first page, that question was put while the master's header was measured for the page being made, which
 * is not cached yet, so the page was made again and its header measured again, until the stack overflowed. A master
 * used for the first page is measured before any element list starts, so a single master never did it.
 */
public class MeasuredHeaderListTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String list(String text) {
        return "<fo:list-block provisional-distance-between-starts=\"18pt\"><fo:list-item>"
                + "<fo:list-item-label end-indent=\"label-end()\"><fo:block>1.</fo:block></fo:list-item-label>"
                + "<fo:list-item-body start-indent=\"body-start()\"><fo:block>" + text + "</fo:block>"
                + "</fo:list-item-body></fo:list-item></fo:list-block>";
    }

    private static String master(String name, boolean measured) {
        return "<fo:simple-page-master master-name=\"" + name + "\" page-width=\"300pt\" page-height=\"300pt\""
                + " margin=\"20pt\"><fo:region-body margin-top=\"30pt\"/><fo:region-before extent=\"10pt\""
                + (measured ? " fox:extent=\"measured\"" : "") + "/></fo:simple-page-master>";
    }

    /**
     * A first-page master and a rest master, both asking for the header's extent to be measured where measured is
     * set; a header holding a list; 30 lines of body, two pages, so that the rest master is first used for page 2.
     */
    private static String fo(boolean measured, boolean bodyList) {
        StringBuilder flow = new StringBuilder(bodyList ? list("Body") : "");
        for (int i = 0; i < 30; i++) {
            flow.append("<fo:block>a").append(i).append("</fo:block>");
        }
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\"><fo:layout-master-set>"
                + master("first", measured) + master("rest", measured)
                + "<fo:page-sequence-master master-name=\"m\"><fo:repeatable-page-master-alternatives>"
                + "<fo:conditional-page-master-reference page-position=\"first\" master-reference=\"first\"/>"
                + "<fo:conditional-page-master-reference page-position=\"rest\" master-reference=\"rest\"/>"
                + "</fo:repeatable-page-master-alternatives></fo:page-sequence-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:static-content flow-name=\"xsl-region-before\">"
                + list("Header") + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\" font-size=\"10pt\" line-height=\"12pt\">" + flow
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static Document areaTree(String fo, boolean word) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /**
     * Two pages, each with the header's list, label and body, in a region-before of the given height.
     * @param mode the case, for the messages
     * @param doc the area tree
     * @param extent the region-before's height on each page, in millipoints
     */
    private static void assertHeaderOnEachPage(String mode, Document doc, int extent) {
        NodeList pages = doc.getElementsByTagName("pageViewport");
        assertEquals(mode + ": pages", 2, pages.getLength());
        for (int p = 0; p < pages.getLength(); p++) {
            Element before = (Element) ((Element) pages.item(p)).getElementsByTagName("regionBefore").item(0);
            assertEquals(mode + ": page " + (p + 1) + "'s header height", String.valueOf(extent),
                    before.getAttribute("bpd"));
            NodeList words = before.getElementsByTagName("word");
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < words.getLength(); i++) {
                text.append(words.item(i).getTextContent()).append(' ');
            }
            assertEquals(mode + ": page " + (p + 1) + "'s header", "1. Header ", text.toString());
        }
    }

    /**
     * A list in a measured header, both modes: the header is measured, 14.4pt, and laid out on both pages.
     * @throws Exception if the layout fails, as it did with a StackOverflowError
     */
    @Test
    public void testListInMeasuredHeader() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode" : "FOP's layout";
            assertHeaderOnEachPage(mode, areaTree(fo(true, false), word), 14400);
        }
    }

    /**
     * Corpus 7823cf1f's shape: a list in the body too, which asks for the next page itself, the rest master's first
     * use. Both modes.
     * @throws Exception if the layout fails, as it did with a StackOverflowError
     */
    @Test
    public void testListInMeasuredHeaderAndBody() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode" : "FOP's layout";
            Document doc = areaTree(fo(true, true), word);
            assertHeaderOnEachPage(mode, doc, 14400);
            NodeList body = ((Element) doc.getElementsByTagName("pageViewport").item(0))
                    .getElementsByTagName("regionBody");
            assertTrue(mode + ": the body's list on page 1",
                    ((Element) body.item(0)).getTextContent().replace("\n", "").contains("Body"));
        }
    }

    /**
     * The control: the stated extent, the list laid out as before, in a 10pt header.
     * @throws Exception if the layout fails
     */
    @Test
    public void testListInStatedHeader() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode" : "FOP's layout";
            assertHeaderOnEachPage(mode, areaTree(fo(false, true), word), 10000);
        }
    }
}
