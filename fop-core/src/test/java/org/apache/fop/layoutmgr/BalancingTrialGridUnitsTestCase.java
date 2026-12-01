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
 * Apache FOP 2.12: the layout state a column-balancing trial's managers set on a grid unit given back when the trials
 * end (fop/CR-065). See README.md, "Changes from Apache FOP 2.11". */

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
 * A table in the first of two columns of unequal width, before a {@code span="all"} block (fop/CR-065).
 *
 * <p>Before the block the columns are balanced by trial ({@code UnequalColumnBalancer}, fop/CR-026 phase B), each
 * trial laying the list out again on layout managers thrown away after it. A table's managers keep each cell's layout
 * manager and elements on the FO tree's {@code PrimaryGridUnit}, and the page's own managers draw the cell from them;
 * the trials' set their own there, so the cell's areas went to the last trial's tree. In the flow the table was not
 * drawn, without a message; in an inline container a {@code NullPointerException} in
 * {@code InlineLayoutManager.addChildArea}. docx4j CR-089 round 8's AY, corpus b3be5bff58: an inline text box holding
 * a table, in a section of unequal columns. Both modes.</p>
 */
public class BalancingTrialGridUnitsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String TABLE = "<fo:table width=\"100pt\" table-layout=\"fixed\">"
            + "<fo:table-column column-width=\"50pt\"/><fo:table-column column-width=\"50pt\"/><fo:table-body>"
            + "<fo:table-row><fo:table-cell border=\"0.5pt solid black\"><fo:block>Cell one</fo:block></fo:table-cell>"
            + "<fo:table-cell border=\"0.5pt solid black\"><fo:block>Cell two</fo:block></fo:table-cell>"
            + "</fo:table-row></fo:table-body></fo:table>";

    /** An inline text box holding the table, as docx4j writes one. */
    private static final String TEXT_BOX = "<fo:block>Before the box <fo:inline><fo:inline-container width=\"120pt\""
            + " height=\"40pt\"><fo:block-container absolute-position=\"absolute\" left=\"0pt\" top=\"0pt\""
            + " width=\"120pt\" height=\"40pt\">" + TABLE + "</fo:block-container></fo:inline-container></fo:inline>"
            + " after the box.</fo:block>";

    private static String paragraphs(int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            sb.append("<fo:block space-after=\"4pt\">Plain text in a column of unequal width, ").append(i)
                    .append(", enough words to fill a few lines here.</fo:block>");
        }
        return sb.toString();
    }

    /** Two columns, 140pt and 210pt, the content in the first, then a block across both. */
    private static String fo(String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"p\" page-width=\"400pt\" page-height=\"500pt\" margin=\"20pt\">"
                + "<fo:region-body column-count=\"2\" column-gap=\"10pt\" fox:column-widths=\"140pt 210pt\""
                + " fox:column-gaps=\"10pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\""
                + " font-family=\"Helvetica\" font-size=\"10pt\">" + content
                + "<fo:block span=\"all\" space-before=\"6pt\">Across both columns.</fo:block>"
                + "<fo:block>After it.</fo:block></fo:flow></fo:page-sequence></fo:root>";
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

    /** One page, both cells drawn on it with their borders, the block across the columns after them. */
    private static void assertTableDrawn(String content) throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode: " : "FOP's layout: ";
            Document doc = areaTree(fo(content), word);
            assertEquals(mode + "pages", "1", eval(doc, "count(//pageViewport)"));
            assertEquals(mode + "the first cell, bordered", "1",
                    eval(doc, "count(//block[@border-before][normalize-space(.)='Cell one'])"));
            assertEquals(mode + "the second cell, bordered", "1",
                    eval(doc, "count(//block[@border-before][normalize-space(.)='Cell two'])"));
            assertEquals(mode + "the block across the columns", "1",
                    eval(doc, "count(//span[not(@columnCount)]//block[normalize-space(.)='Across both columns.'])"));
        }
    }

    /** The table first in the flow: not drawn, without a message. */
    @Test
    public void aTableFirstInTheFirstColumn() throws Exception {
        assertTableDrawn(TABLE + paragraphs(0, 8));
    }

    /** The table in an inline text box: a {@code NullPointerException}. */
    @Test
    public void aTableInATextBoxInTheFirstColumn() throws Exception {
        assertTableDrawn(paragraphs(0, 4) + TEXT_BOX + paragraphs(4, 8));
    }

    /** A table the balancing trials reach in the second column, read again by the page's own managers there. */
    @Test
    public void aTableInTheSecondColumn() throws Exception {
        assertTableDrawn(paragraphs(0, 4) + TABLE + paragraphs(4, 8));
    }
}
