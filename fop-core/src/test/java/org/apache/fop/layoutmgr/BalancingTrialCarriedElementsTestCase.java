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
 * Apache FOP 2.12: a column-balancing trial's break among the elements carried over to its list declined
 * (fop/CR-068). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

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
 * A table row carried over to a page whose columns of unequal width are balanced before a {@code span="all"} block
 * (fop/CR-068).
 *
 * <p>Page 1's columns end inside the table's last row. A table is not restarted at a change of width, so the page
 * breaker carries the row's remaining elements over to the head of page 2's list. Page 2's columns are balanced by
 * trial ({@code UnequalColumnBalancer}, fop/CR-026 phase B), each trial reading the list again on layout managers
 * thrown away after it, and its list begins with the same carried elements, whose positions name the page breaker's
 * managers. A trial whose first column ended right after them restarted the trial's tree from a position on the page
 * breaker's: {@code RestartAtLM} walked the next element's positions for that manager and ran past them, a
 * {@code NullPointerException}. docx4j CR-089 round 9's BA, corpus a621727bdf: two columns 0.05pt apart in width,
 * then a continuous one-column section. Both modes.</p>
 */
public class BalancingTrialCarriedElementsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final int BEFORE = 32;

    private static final int ROWS = 8;

    private static final int TALL = 4;

    private static String paragraph(String n) {
        return "<fo:block>Paragraph " + n + " of the text.</fo:block>";
    }

    private static String row(int i, int lines) {
        StringBuilder sb = new StringBuilder("<fo:table-row><fo:table-cell border=\"0.5pt solid black\"><fo:block>R")
                .append(i).append("</fo:block></fo:table-cell><fo:table-cell border=\"0.5pt solid black\">");
        for (int k = 1; k <= lines; k++) {
            sb.append("<fo:block>Row ").append(i).append(" line ").append(k).append(".</fo:block>");
        }
        return sb.append("</fo:table-cell></fo:table-row>").toString();
    }

    /**
     * Two columns of the given widths; paragraphs filling page 1's first column, then a table whose last row, four
     * lines tall, page 1's second column ends in; then paragraphs and a block across both columns.
     */
    private static String fo(String widths, int after) {
        StringBuilder sb = new StringBuilder("<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"p\" page-width=\"400pt\" page-height=\"300pt\" margin=\"20pt\">"
                + "<fo:region-body column-count=\"2\" column-gap=\"10pt\" fox:column-widths=\"" + widths + "\""
                + " fox:column-gaps=\"10pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\""
                + " font-family=\"Helvetica\" font-size=\"10pt\">");
        for (int i = 1; i <= BEFORE; i++) {
            sb.append(paragraph(String.valueOf(i)));
        }
        sb.append("<fo:table table-layout=\"fixed\" width=\"100%\"><fo:table-column column-width=\"20%\"/>"
                + "<fo:table-column column-width=\"80%\"/><fo:table-body>");
        for (int i = 1; i < ROWS; i++) {
            sb.append(row(i, 1));
        }
        sb.append(row(ROWS, TALL)).append("</fo:table-body></fo:table>");
        for (int i = 1; i <= after; i++) {
            sb.append(paragraph("A" + i));
        }
        return sb.append("<fo:block span=\"all\" space-before=\"6pt\">Across both columns.</fo:block>"
                + "<fo:block>After it.</fo:block></fo:flow></fo:page-sequence></fo:root>").toString();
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

    /** The innermost blocks holding a line of text. */
    private static String lines(String scope, String text) {
        return "count(" + scope + "//block[not(.//block)][normalize-space(.)='" + text + "'])";
    }

    /**
     * Two pages, every line drawn once, the block across the columns on page 2, and page 2's columns balanced: the
     * first ending with the last of the given paragraphs, the second beginning with the next.
     */
    private static void assertLaidOut(String widths, int after, int firstColumnEndsWith) throws Exception {
        List<String> texts = new ArrayList<String>();
        for (int i = 1; i <= BEFORE; i++) {
            texts.add("Paragraph " + i + " of the text.");
        }
        for (int i = 1; i <= ROWS; i++) {
            texts.add("R" + i);
            for (int k = 1; k <= (i == ROWS ? TALL : 1); k++) {
                texts.add("Row " + i + " line " + k + ".");
            }
        }
        for (int i = 1; i <= after; i++) {
            texts.add("Paragraph A" + i + " of the text.");
        }
        texts.add("Across both columns.");
        texts.add("After it.");
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode: " : "FOP's layout: ";
            Document doc = areaTree(fo(widths, after), word);
            assertEquals(mode + "pages", "2", eval(doc, "count(//pageViewport)"));
            for (String text : texts) {
                assertEquals(mode + text, "1", eval(doc, lines("", text)));
            }
            String page2 = "(//pageViewport)[2]";
            assertEquals(mode + "the carried line on page 2", "1",
                    eval(doc, lines(page2 + "//span[@columnCount][1]/flow[1]", "Row " + ROWS + " line " + TALL + ".")));
            assertEquals(mode + "page 2's first column", "1", eval(doc, lines(page2 + "//span[@columnCount][1]/flow[1]",
                    "Paragraph A" + firstColumnEndsWith + " of the text.")));
            assertEquals(mode + "page 2's second column", "1", eval(doc, lines(page2
                    + "//span[@columnCount][1]/flow[2]", "Paragraph A" + (firstColumnEndsWith + 1) + " of the text.")));
            assertEquals(mode + "the block across the columns", "1",
                    eval(doc, lines(page2 + "//span[not(@columnCount)]", "Across both columns.")));
        }
    }

    /** A trial's first column ended right after the carried row: a {@code NullPointerException}. */
    @Test
    public void theTrialBreakingAfterTheCarriedRow() throws Exception {
        assertLaidOut("140pt 210pt", 2, 1);
    }

    /** The same with columns 0.05pt apart in width, as corpus a621727bdf's. */
    @Test
    public void theTrialBreakingAfterTheCarriedRowNearlyEqualColumns() throws Exception {
        assertLaidOut("175pt 175.05pt", 2, 1);
    }

    /** Two paragraphs more: the trials' first columns end past the carried row, as before. */
    @Test
    public void theTrialsBreakingPastTheCarriedRow() throws Exception {
        assertLaidOut("140pt 210pt", 4, 1);
    }
}
