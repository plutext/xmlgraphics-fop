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
 * Apache FOP 2.12: a block whose next element after an edge carries no position of a child read again from the child
 * its following element names (fop/CR-067). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A side float's or an obstacle's foot in the space before a nested paragraph whose first box is a float's anchor
 * (fop/CR-067).
 *
 * <p>The paragraph's boxes before the anchor are empty, so the break before it is no edge
 * ({@code PageBreakingAlgorithm}'s {@code nextBoxHasContent}, fop/CR-024 §11.12), and the edge is taken at the next
 * legal break, before the anchor box. A line manager makes that box with no position, so its chain ends at the inner
 * block, the break's own manager, and the page breaker restarted the block at itself
 * ({@code PageBreaker.handleFloatLayout}): the block looked for itself among its children and ran past them, a
 * {@code NoSuchElementException} in {@code LMiter.next}. docx4j CR-089 round 8's AX, corpus 29af7d1392. Both
 * modes.</p>
 */
public class NestedFloatAnchorRestartTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** Four lines, then the nested paragraph: an empty kept container, then a float holding a line; then a block. */
    private static final String AFTER_THE_BAND = "<fo:block>One.</fo:block><fo:block>Two.</fo:block>"
            + "<fo:block>Three.</fo:block><fo:block>Four.</fo:block>"
            + "<fo:block space-before=\"6pt\"><fo:block>"
            + "<fo:block-container keep-with-next.within-column=\"always\"><fo:block/></fo:block-container>"
            + "<fo:float float=\"left\"><fo:block>Float.</fo:block></fo:float></fo:block></fo:block>"
            + "<fo:block>After.</fo:block>";

    /** A side float 63pt tall beside the first line. */
    private static final String SIDE_FLOAT = "<fo:block><fo:float float=\"left\"><fo:block-container width=\"80pt\""
            + " height=\"63pt\"><fo:block/></fo:block-container></fo:float>Zero.</fo:block>";

    /** An obstacle 50pt tall with text on both sides, at the column's top, in an otherwise empty paragraph. */
    private static final String OBSTACLE = "<fo:block><fo:block-container absolute-position=\"absolute\" top=\"0pt\""
            + " left=\"0pt\" width=\"80pt\" height=\"50pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\"><fo:block/>"
            + "</fo:block-container><fo:inline/></fo:block>";

    private static String fo(String first) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"p\" page-height=\"400pt\" page-width=\"300pt\" margin=\"20pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\""
                + " font-family=\"Helvetica\" font-size=\"10pt\" line-height=\"12pt\">" + first + AFTER_THE_BAND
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

    private static String eval(Document doc, String xpath) throws Exception {
        return (String) XPathFactory.newInstance().newXPath().evaluate(xpath, doc, XPathConstants.STRING);
    }

    /** One page; every line drawn once, the nested float's among them. */
    private static void assertLaidOut(String first, String... words) throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode: " : "FOP's layout: ";
            Document doc = areaTree(fo(first), word);
            assertEquals(mode + "pages", "1", eval(doc, "count(//pageViewport)"));
            for (String w : words) {
                assertEquals(mode + w, "1", eval(doc, "count(//word[.='" + w + "'])"));
            }
        }
    }

    @Test
    public void aSideFloatsFoot() throws Exception {
        assertLaidOut(SIDE_FLOAT, "Zero.", "Four.", "Float.", "After.");
    }

    @Test
    public void anObstaclesFoot() throws Exception {
        assertLaidOut(OBSTACLE, "One.", "Four.", "Float.", "After.");
    }
}
