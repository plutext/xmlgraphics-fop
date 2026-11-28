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
 * Apache FOP 2.12: in Word mode a repeated table header's footnotes are placed once, on the header's first page
 * (fop/CR-055). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.table;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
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
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-055 (docx4j CR-089 U6, Enterprise CR-001 §6.6 item 83): a footnote cited in a table header that repeats
 * over pages. Word places the note once, at the foot of the header's first page, and repeats only the citation with
 * the header (docx4j-76's Word round cr089-fn1). FOP places it at the foot of every page the header repeats on and
 * keeps room for it there, Apache's design, which FOP's own layout keeps.
 */
public class HeaderFootnoteOnceTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String note(String mark, String text) {
        return "<fo:footnote><fo:inline baseline-shift=\"super\" font-size=\"7pt\">" + mark + "</fo:inline>"
                + "<fo:footnote-body><fo:block font-size=\"9pt\">" + text + "</fo:block></fo:footnote-body>"
                + "</fo:footnote>";
    }

    /**
     * A table of {@code rows} body rows of one line, under a repeated header that cites note one if
     * {@code headerNote}; body row {@code citingRow} cites note two (none if below 0).
     */
    private static String table(boolean headerNote, int rows, int citingRow) {
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < rows; i++) {
            body.append("<fo:table-row><fo:table-cell><fo:block>R").append(i)
                    .append(i == citingRow ? note("2", "Note two.") : "").append("</fo:block></fo:table-cell>")
                    .append("</fo:table-row>");
        }
        return "<fo:table table-layout=\"fixed\" width=\"300pt\"><fo:table-column column-width=\"300pt\"/>"
                + "<fo:table-header><fo:table-row><fo:table-cell><fo:block>Head"
                + (headerNote ? note("1", "Note one.") : "") + "</fo:block></fo:table-cell></fo:table-row>"
                + "</fo:table-header><fo:table-body>" + body + "</fo:table-body></fo:table>";
    }

    private static Document areaTree(String body, boolean word) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"400pt\" page-height=\"400pt\" margin=\"36pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block>Before.</fo:block>" + body + "<fo:block>After.</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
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

    /** Per page: the words of its footnote area, and the words of its body, each joined by spaces. */
    private static List<String[]> pages(Document doc) {
        List<String[]> result = new ArrayList<String[]>();
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            StringBuilder foot = new StringBuilder();
            StringBuilder flow = new StringBuilder();
            NodeList words = ((Element) pages.item(p)).getElementsByTagName("word");
            for (int i = 0; i < words.getLength(); i++) {
                Element w = (Element) words.item(i);
                boolean inFootnote = false;
                for (Node n = w.getParentNode(); n != null; n = n.getParentNode()) {
                    if ("footnote".equals(n.getLocalName())) {
                        inFootnote = true;
                        break;
                    }
                }
                StringBuilder sb = inFootnote ? foot : flow;
                sb.append(sb.length() > 0 ? " " : "").append(w.getTextContent());
            }
            result.add(new String[] {foot.toString(), flow.toString()});
        }
        return result;
    }

    private static int count(String words, String word) {
        int n = 0;
        for (String w : words.split(" ")) {
            if (w.equals(word)) {
                n++;
            }
        }
        return n;
    }

    /** The number of body rows on a page: its words that begin with "R" and a digit. */
    private static int rows(String flow) {
        int n = 0;
        for (String w : flow.split(" ")) {
            if (w.matches("R[0-9]+")) {
                n++;
            }
        }
        return n;
    }

    /**
     * Word mode, cr089-fn1's shape: note one at page 1's foot only, note two alone at its own page's foot, no
     * footnote area on a page that cites none but the repeated header; the header and its citation on every page.
     */
    @Test
    public void aRepeatedHeadersNoteIsPlacedOnceInWordMode() throws Exception {
        List<String[]> pages = pages(areaTree(table(true, 45, 30), true));
        assertEquals("three pages", 3, pages.size());
        assertEquals("page 1's foot: note one", "Note one.", pages.get(0)[0]);
        assertEquals("page 2's foot: note two alone", "Note two.", pages.get(1)[0]);
        assertEquals("page 3: no footnote", "", pages.get(2)[0]);
        for (int p = 0; p < pages.size(); p++) {
            assertEquals("page " + (p + 1) + ": the header once", 1, count(pages.get(p)[1], "Head"));
        }
    }

    /**
     * Word mode: a page after the first keeps no room for the header's note. Page 2 holds as many rows as it does
     * under a header that cites nothing.
     */
    @Test
    public void noRoomIsKeptForTheNoteAfterTheFirstPageInWordMode() throws Exception {
        List<String[]> cited = pages(areaTree(table(true, 45, -1), true));
        List<String[]> plain = pages(areaTree(table(false, 45, -1), true));
        assertEquals("page 2: no footnote", "", cited.get(1)[0]);
        assertEquals("page 2's rows as under a header citing nothing", rows(plain.get(1)[1]), rows(cited.get(1)[1]));
        assertEquals("page 1 holds fewer rows, its note at its foot", "Note one.", cited.get(0)[0]);
        assertTrue("page 1 holds fewer rows than under a header citing nothing",
                rows(cited.get(0)[1]) < rows(plain.get(0)[1]));
    }

    /** FOP's own layout keeps Apache's design: the note at the foot of every page the header repeats on. */
    @Test
    public void fopsLayoutPlacesTheNoteOnEveryPage() throws Exception {
        List<String[]> pages = pages(areaTree(table(true, 45, 30), false));
        assertEquals("three pages", 3, pages.size());
        for (int p = 0; p < pages.size(); p++) {
            assertEquals("page " + (p + 1) + ": note one at its foot", 1, count(pages.get(p)[0], "one."));
        }
    }

    /** A table that fits on one page: the note once, in both modes. */
    @Test
    public void aTableOnOnePagePlacesTheNoteOnce() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            List<String[]> pages = pages(areaTree(table(true, 5, -1), word));
            assertEquals("one page", 1, pages.size());
            assertEquals((word ? "Word mode" : "FOP's layout") + ": the note at the foot", "Note one.",
                    pages.get(0)[0]);
        }
    }
}
