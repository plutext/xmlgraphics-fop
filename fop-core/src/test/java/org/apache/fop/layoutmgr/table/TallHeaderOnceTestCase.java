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
 * Apache FOP 2.12: a table header taller than the page is laid out once, its rows broken as the body's, and the
 * table begins on a new page (fop/CR-056). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.table;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
 * fop/CR-056 (docx4j CR-089 U5): a table header taller than the page. FOP (Apache FOP 2.12 too) repeated it on every
 * page, so that each page overflowed with the header and held one body row: a 100-row table of 61 header rows took 41
 * pages. Word lays such a header out once, its rows broken across pages as the body's, and begins the table on a new
 * page (docx4j-76's Word probes u06 and u07). On a 400pt page with a 328pt body, a row of one 12pt line is 14.4pt, so a
 * page holds 22 rows and a 40-row header is 576pt.
 */
public class TallHeaderOnceTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** a page's capacity in rows: 328pt of body, 14.4pt a row */
    private static final int ROWS_PER_PAGE = 22;

    private static String table(int headerRows, int bodyRows) {
        StringBuilder head = new StringBuilder();
        for (int i = 0; i < headerRows; i++) {
            head.append("<fo:table-row><fo:table-cell><fo:block>H").append(i).append("</fo:block></fo:table-cell>")
                    .append("</fo:table-row>");
        }
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < bodyRows; i++) {
            body.append("<fo:table-row><fo:table-cell><fo:block>B").append(i).append("</fo:block></fo:table-cell>")
                    .append("</fo:table-row>");
        }
        return "<fo:table table-layout=\"fixed\" width=\"300pt\"><fo:table-column column-width=\"300pt\"/>"
                + "<fo:table-header>" + head + "</fo:table-header><fo:table-body>" + body + "</fo:table-body>"
                + "</fo:table>";
    }

    /** the table in docx4j's wrapper, a block with a quarter point of padding before and after */
    private static String wrapped(String table, String attributes) {
        return "<fo:block padding-top=\"0.25pt\" padding-bottom=\"0.25pt\"" + attributes + ">" + table + "</fo:block>";
    }

    private static Document areaTree(String flow, boolean word) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"400pt\" page-height=\"400pt\" margin=\"36pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + flow + "</fo:flow></fo:page-sequence></fo:root>";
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

    /** Per page, its words. */
    private static List<List<String>> pages(Document doc) {
        List<List<String>> result = new ArrayList<List<String>>();
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            List<String> words = new ArrayList<String>();
            NodeList ws = ((Element) pages.item(p)).getElementsByTagName("word");
            for (int i = 0; i < ws.getLength(); i++) {
                words.add(ws.item(i).getTextContent());
            }
            result.add(words);
        }
        return result;
    }

    private static int rows(List<String> words) {
        int n = 0;
        for (String w : words) {
            if (w.matches("[HB][0-9]+")) {
                n++;
            }
        }
        return n;
    }

    /**
     * Every row of the table once, in order, the first on {@code firstPage} (0-based), and no page holding more rows
     * than it has room for.
     */
    private static void assertLaidOutOnce(String what, List<List<String>> pages, int headerRows, int bodyRows,
            int firstPage) {
        List<String> labels = new ArrayList<String>();
        for (int p = 0; p < pages.size(); p++) {
            int n = rows(pages.get(p));
            assertTrue(what + ": page " + (p + 1) + " holds " + n + " rows, more than it has room for",
                    n <= ROWS_PER_PAGE);
            for (String w : pages.get(p)) {
                if (w.matches("[HB][0-9]+")) {
                    labels.add(w);
                }
            }
            if (p < firstPage) {
                assertEquals(what + ": page " + (p + 1) + " holds no row", 0, n);
            }
        }
        List<String> expected = new ArrayList<String>();
        for (int i = 0; i < headerRows; i++) {
            expected.add("H" + i);
        }
        for (int i = 0; i < bodyRows; i++) {
            expected.add("B" + i);
        }
        assertEquals(what + ": every row once, in order", expected, labels);
        assertEquals(what + ": the table's first row opens page " + (firstPage + 1), "H0",
                firstRowOf(pages.get(firstPage)));
    }

    private static String firstRowOf(List<String> words) {
        for (String w : words) {
            if (w.matches("[HB][0-9]+")) {
                return w;
            }
        }
        return null;
    }

    /** u07's shape: a paragraph, then the table; the header once, the table from page 2, both modes. */
    @Test
    public void aHeaderTallerThanThePageIsLaidOutOnceOnANewPage() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode" : "FOP's layout";
            assertLaidOutOnce(mode, pages(areaTree("<fo:block>Title.</fo:block>" + table(40, 20)
                    + "<fo:block>END.</fo:block>", word)), 40, 20, 1);
        }
    }

    /** The same in docx4j's wrapper, whose first child the table is: the page break still comes before the table. */
    @Test
    public void inAWrapperBlock() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode" : "FOP's layout";
            assertLaidOutOnce(mode, pages(areaTree("<fo:block>Title.</fo:block>" + wrapped(table(40, 20), "")
                    + "<fo:block>END.</fo:block>", word)), 40, 20, 1);
        }
    }

    /** The table opens the flow: it begins on page 1, no page before it. */
    @Test
    public void openingTheFlow() throws Exception {
        assertLaidOutOnce("bare", pages(areaTree(table(40, 20) + "<fo:block>END.</fo:block>", true)), 40, 20, 0);
        assertLaidOutOnce("wrapped", pages(areaTree(wrapped(table(40, 20), "") + "<fo:block>END.</fo:block>", true)),
                40, 20, 0);
    }

    /** The wrapper breaks before itself: one page break, not a page holding only its padding. */
    @Test
    public void inAWrapperThatBreaksBefore() throws Exception {
        assertLaidOutOnce("break-before", pages(areaTree("<fo:block>Title.</fo:block>"
                + wrapped(table(40, 20), " break-before=\"page\"") + "<fo:block>END.</fo:block>", true)), 40, 20, 1);
    }

    /** The paragraphs before fill page 1: the table opens page 2, no page between. */
    @Test
    public void afterAFullPage() throws Exception {
        StringBuilder before = new StringBuilder();
        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            before.append("<fo:block>Line.</fo:block>");
        }
        assertLaidOutOnce("after a full page", pages(areaTree(before + wrapped(table(40, 20), "")
                + "<fo:block>END.</fo:block>", true)), 40, 20, 1);
    }

    /** A note cited in such a header's first row is placed once, at the foot of the table's first page. */
    @Test
    public void aNoteInTheHeaderIsPlacedOnce() throws Exception {
        String note = "<fo:footnote><fo:inline baseline-shift=\"super\" font-size=\"7pt\">1</fo:inline>"
                + "<fo:footnote-body><fo:block font-size=\"9pt\">Noted.</fo:block></fo:footnote-body></fo:footnote>";
        String table = table(40, 20).replaceFirst("H0</fo:block>", "H0" + note + "</fo:block>");
        for (boolean word : new boolean[] {false, true}) {
            List<List<String>> pages = pages(areaTree("<fo:block>Title.</fo:block>" + table
                    + "<fo:block>END.</fo:block>", word));
            for (int p = 0; p < pages.size(); p++) {
                assertEquals((word ? "Word mode" : "FOP's layout") + ": page " + (p + 1) + "'s notes",
                        p == 1 ? 1 : 0, Collections.frequency(pages.get(p), "Noted."));
            }
        }
    }

    /** The control: a header that fits on a page is repeated on every page, as before. */
    @Test
    public void aHeaderThatFitsIsRepeated() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<List<String>> pages = pages(areaTree("<fo:block>Title.</fo:block>" + table(10, 40)
                    + "<fo:block>END.</fo:block>", word));
            assertTrue("more than one page", pages.size() > 1);
            for (int p = 0; p < pages.size(); p++) {
                assertEquals((word ? "Word mode" : "FOP's layout") + ": page " + (p + 1) + " opens with the header",
                        "H0", firstRowOf(pages.get(p)));
            }
        }
    }
}
