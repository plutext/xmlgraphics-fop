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
 * Apache FOP 2.12: an obstacle's edge only where the content after it can be read again, and a list item's label or
 * body the step ends done at a restart (fop/CR-052). See README.md, "Changes from Apache FOP 2.11". */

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

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-052 (docx4j CR-089, class "FOP's layout: NoSuchElementException"): an obstacle's edge is a break the page
 * breaker reads the content after again, from the layout manager there. Two edges named a manager that could not:
 * <ul>
 * <li>a page's start between a table's rows, taken as the edge of a band covering the page's top (fop/CR-024 §11.2)
 * or meeting its first line (fop/CR-050): the table, which cannot be read again from a row, was asked for a child
 * to restart at and given none (corpus 2db5e3dc);</li>
 * <li>in Word mode, the break after a list item's first step, its label one line: the label's list ends with the
 * leading moved behind its line, elements with no position of their own, so the label's block was asked to
 * restart at itself (corpus 1c8a341d).</li>
 * </ul>
 * Both ended the layout, and with it the PDF, in {@code LMiter.next}. The page is 544pt square, margins 36pt; Courier
 * 10pt; each drawing 200 by 100pt, fixed in the page.
 */
public class EdgeRestartTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    /** a paragraph, 12pt lines; in Word mode with Word's line box, and leading below it where the line is taller */
    private static String open(boolean word, int lineHeight, String extra) {
        return "<fo:block font-family=\"Courier\" font-size=\"10pt\" line-height=\"" + lineHeight + "pt\""
                + (word ? " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\"" : "")
                + extra + ">";
    }

    /** a 200 by 100pt drawing fixed in the page at a top, 300pt from the page's left, in its zero-height holder */
    private static String drawing(String top, String wrap, boolean marked) {
        return "<fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"fixed\" top=\"" + top + "\" left=\"300pt\""
                + " width=\"200pt\" height=\"100pt\" overflow=\"visible\" fox:wrap=\"" + wrap + "\""
                + ("square".equals(wrap) ? " fox:wrap-sides=\"both\"" : "")
                + " fox:wrap-distances=\"0pt 0pt 0pt 0pt\""
                + (marked ? " docx4j:anchored-band=\"word\"" : "")
                + "><fo:block>X</fo:block></fo:block-container></fo:block-container>";
    }

    private static String fo(String body) {
        return "<fo:root " + NS + "><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"544pt\" page-height=\"544pt\" margin=\"36pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">" + body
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

    /** A line of the flow: its text and its line box's top in the flow. */
    private static final class Line {
        private final String text;
        private final int y;

        Line(String text, int y) {
            this.text = text;
            this.y = y;
        }
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    private static int bpda(Element e) {
        return e.hasAttribute("bpda") ? intAttr(e, "bpda") : intAttr(e, "bpd");
    }

    /**
     * the lines of a block-level area's children, stacked; a drawing takes no room in the flow, and a list item's
     * label and body, positioned absolutely in the item, both start at its top
     */
    private static int stack(Element parent, int y0, List<Line> out) {
        int y = y0;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            Element e = (Element) n;
            if ("block".equals(e.getLocalName())) {
                if (e.hasAttribute("positioning")) {
                    if (!e.hasAttribute("top-position")) {
                        stack(e, y, out);
                    }
                    continue;
                }
                stack(e, y + intAttr(e, "space-before"), out);
                y += bpda(e);
            } else if ("lineArea".equals(e.getLocalName())) {
                out.add(new Line(e.getTextContent().replaceAll("\\s+", " ").trim(), y));
                y += bpda(e);
            }
        }
        return y;
    }

    /** the lines with text of each page's flow, in order */
    private static List<List<Line>> lines(Document doc) {
        List<List<Line>> pages = new ArrayList<List<Line>>();
        NodeList flows = doc.getElementsByTagName("flow");
        for (int i = 0; i < flows.getLength(); i++) {
            List<Line> all = new ArrayList<Line>();
            stack((Element) flows.item(i), 0, all);
            List<Line> withText = new ArrayList<Line>();
            for (Line l : all) {
                if (l.text.length() > 0) {
                    withText.add(l);
                }
            }
            pages.add(withText);
        }
        return pages;
    }

    /** how many lines of the document start with a text */
    private static int count(List<List<Line>> pages, String start) {
        int n = 0;
        for (List<Line> page : pages) {
            for (Line l : page) {
                if (l.text.startsWith(start)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static Line line(List<Line> lines, String start) {
        for (Line l : lines) {
            if (l.text.startsWith(start)) {
                return l;
            }
        }
        throw new AssertionError("no line starting \"" + start + "\" in " + texts(lines));
    }

    private static String texts(List<Line> lines) {
        StringBuilder sb = new StringBuilder();
        for (Line l : lines) {
            sb.append('[').append(l.text).append(" @").append(l.y).append(']');
        }
        return sb.toString();
    }

    /** the 200pt drawings' tops in the page, with the page each is on */
    private static List<int[]> drawings(Document doc) {
        List<int[]> out = new ArrayList<int[]>();
        NodeList pages = doc.getElementsByTagName("pageViewport");
        for (int p = 0; p < pages.getLength(); p++) {
            NodeList blocks = ((Element) pages.item(p)).getElementsByTagName("block");
            for (int i = 0; i < blocks.getLength(); i++) {
                Element b = (Element) blocks.item(i);
                if (b.hasAttribute("positioning") && "200000".equals(b.getAttribute("ipd"))) {
                    out.add(new int[] {p, intAttr(b, "top-position")});
                }
            }
        }
        return out;
    }

    /**
     * A table of 50 rows, 600pt, runs onto the second page, which begins between two of its rows; after the table, a
     * paragraph holds a drawing fixed 20pt down the page, whose band covers the page's top (unmarked, fop/CR-024
     * §11.2) and meets its first line (marked, fop/CR-050). The page's start was the edge, and the table, read again
     * from it, ended the layout. A table is not read again from a row, so its rows on that page keep their place;
     * the edge is the first break after which the content can be read again. Every row is drawn once.
     */
    @Test
    public void aPageThatBeginsBetweenTableRowsUnderABand() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            for (boolean marked : new boolean[] {false, true}) {
                StringBuilder rows = new StringBuilder();
                for (int i = 0; i < 50; i++) {
                    rows.append("<fo:table-row><fo:table-cell>").append(open(word, 12, "")).append("Row ")
                            .append(i + 1).append(" of the table.</fo:block></fo:table-cell></fo:table-row>");
                }
                String body = "<fo:table table-layout=\"fixed\" width=\"472pt\"><fo:table-column"
                        + " column-width=\"472pt\"/><fo:table-body>" + rows + "</fo:table-body></fo:table>"
                        + open(word, 12, "") + drawing("20pt", "top-and-bottom", marked)
                        + "Holder paragraph.</fo:block>" + open(word, 12, "") + "AFTER one.</fo:block>";
                String mode = (word ? "Word mode" : "FOP's layout") + (marked ? ", marked" : ", unmarked");
                Document doc = areaTree(fo(body), word);
                List<List<Line>> pages = lines(doc);
                assertEquals(mode, 2, pages.size());
                for (int i = 0; i < 50; i++) {
                    assertEquals(mode + ": row " + (i + 1), 1, count(pages, "Row " + (i + 1) + " "));
                }
                assertEquals(mode, 1, count(pages, "Holder paragraph."));
                assertEquals(mode, 1, count(pages, "AFTER one."));
                List<int[]> d = drawings(doc);
                assertEquals(mode, 1, d.size());
                assertEquals(mode + ": the drawing on the second page", 1, d.get(0)[0]);
                assertEquals(mode + ": fixed 20pt down the page", 20000, d.get(0)[1]);
                List<Line> p2 = pages.get(1);
                assertEquals(mode + ": the second page begins with the table's rows: " + texts(p2), 0,
                        line(p2, "Row ").y);
            }
        }
    }

    /**
     * A list item after the drawing's holder: a one-line label beside a body of six lines (orphans and widows 1), the
     * drawing's band from 30pt in the flow, so the edge is the break after the item's first step, its label's one
     * line beside the body's first. In Word mode the label's list ends with the leading moved behind its line, which
     * left the restart at the label's own block. The label is now done there, as it is for the steps after it. The
     * label is drawn once, every word of the body once, and below a top-and-bottom band the body's second line is at
     * the band's foot, 130pt (the drawing at 66pt in the page, 30pt in the flow, 100pt tall).
     */
    @Test
    public void aWordListItemAtAnEdgeAfterItsFirstStep() throws Exception {
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            words.append(i == 0 ? "" : " ").append(String.format("word%02d", i + 1));
        }
        for (boolean word : new boolean[] {false, true}) {
            for (String wrap : new String[] {"top-and-bottom", "square"}) {
                for (boolean marked : new boolean[] {false, true}) {
                    String item = "<fo:list-block provisional-distance-between-starts=\"36pt\""
                            + " provisional-label-separation=\"6pt\"><fo:list-item>"
                            + "<fo:list-item-label end-indent=\"label-end()\">" + open(word, 14, "") + "1.</fo:block>"
                            + "</fo:list-item-label><fo:list-item-body start-indent=\"body-start()\">"
                            + open(word, 14, " orphans=\"1\" widows=\"1\"") + words + "</fo:block>"
                            + "</fo:list-item-body></fo:list-item></fo:list-block>";
                    String body = open(word, 14, "") + drawing("66pt", wrap, marked) + "Holder paragraph.</fo:block>"
                            + item + open(word, 14, "") + "AFTER one.</fo:block>";
                    String mode = (word ? "Word mode" : "FOP's layout") + ", " + wrap + (marked ? ", marked" : "");
                    Document doc = areaTree(fo(body), word);
                    List<List<Line>> pages = lines(doc);
                    assertEquals(mode, 1, pages.size());
                    List<Line> p1 = pages.get(0);
                    assertEquals(mode + ": the label once: " + texts(p1), 1, count(pages, "1."));
                    for (int i = 0; i < 60; i++) {
                        String w = String.format("word%02d", i + 1);
                        int n = 0;
                        for (Line l : p1) {
                            for (String t : l.text.split(" ")) {
                                if (t.equals(w)) {
                                    n++;
                                }
                            }
                        }
                        assertEquals(mode + ": " + w + " once", 1, n);
                    }
                    assertEquals(mode + ": the label beside the body's first line", line(p1, "word01").y,
                            line(p1, "1.").y);
                    if ("top-and-bottom".equals(wrap)) {
                        assertEquals(mode + ": the body's second line at the band's foot: " + texts(p1), 130000,
                                line(p1, "word11").y);
                    }
                    assertEquals(mode, 1, count(pages, "AFTER one."));
                }
            }
        }
    }

    /**
     * The same edge where the body ends at the item's first step and the label goes on: a label of two lines, 30pt
     * wide, beside a body of one. The body is done after the step, and the label's second line goes to the band's
     * foot.
     */
    @Test
    public void aWordListItemAtAnEdgeWhereItsBodyEnds() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String item = "<fo:list-block provisional-distance-between-starts=\"36pt\""
                    + " provisional-label-separation=\"6pt\"><fo:list-item>"
                    + "<fo:list-item-label end-indent=\"label-end()\">" + open(word, 14, " orphans=\"1\" widows=\"1\"")
                    + "LBLA LBLB</fo:block></fo:list-item-label><fo:list-item-body start-indent=\"body-start()\">"
                    + open(word, 14, "") + "Body line.</fo:block></fo:list-item-body></fo:list-item></fo:list-block>";
            String body = open(word, 14, "") + drawing("66pt", "top-and-bottom", false) + "Holder paragraph.</fo:block>"
                    + item + open(word, 14, "") + "AFTER one.</fo:block>";
            String mode = word ? "Word mode" : "FOP's layout";
            Document doc = areaTree(fo(body), word);
            List<List<Line>> pages = lines(doc);
            List<Line> p1 = pages.get(0);
            assertEquals(mode + ": " + texts(p1), 1, count(pages, "LBLA"));
            assertEquals(mode + ": " + texts(p1), 1, count(pages, "LBLB"));
            assertEquals(mode + ": " + texts(p1), 1, count(pages, "Body line."));
            assertEquals(mode + ": the body beside the label's first line", line(p1, "LBLA").y,
                    line(p1, "Body line.").y);
            assertEquals(mode + ": the label's second line at the band's foot: " + texts(p1), 130000,
                    line(p1, "LBLB").y);
            assertEquals(mode, 1, count(pages, "AFTER one."));
        }
    }
}
