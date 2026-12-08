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
 * Apache FOP 2.12: a float's anchor that opens its block takes the edge right before that block and is read again
 * from its own block (fop/CR-072, Enterprise CR-001 §6.6 item 105). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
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

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * A side float whose table, or box, does not fit below its anchor is never left undrawn (fop/CR-072, Enterprise
 * CR-001 &#xa7;6.6 item 105, ndb be1fd554f4), in FOP's layout and Word mode alike.
 *
 * <p>Word's round float-empty-anchor (docx4j-76, 2026-12-08) splits a text-anchored floating table at the page's
 * foot in every shape: the table's later rows, then the anchor paragraph and what follows, on the next page; a
 * keepNext heading before it stays above the table's first part. Before this change the fork lost:</p>
 * <ul>
 * <li>a float behind a keep-with-next from the block before, where the float had to move (it fits an empty page
 * but not below its anchor, and could not split): CR-023's move found no break to restart from, and the float was
 * never drawn (A);</li>
 * <li>the table's later parts, where the anchor's paragraph holds nothing but the float and a block follows it: the
 * split read that block again, not the anchor's (B);</li>
 * <li>a heading kept with the anchor's paragraph, where the table split: the edge was the last legal break, before
 * the heading, and the heading was neither on the page nor in the block read again (D).</li>
 * </ul>
 *
 * <p>The page is 400pt square with 20pt margins, a 360pt body; the table's rows are about 30.75pt, the anchor's block
 * has 24pt before it, the float 19.8pt of offset below the anchor's top, so 10 rows fit below a heading on a page and
 * 11 fit an empty one.</p>
 */
public class FloatAnchorEdgeTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String table(int rows) {
        StringBuilder sb = new StringBuilder("<fo:table table-layout=\"fixed\" width=\"300pt\">"
                + "<fo:table-column column-width=\"300pt\"/><fo:table-body>");
        for (int i = 1; i <= rows; i++) {
            sb.append("<fo:table-row><fo:table-cell border=\"0.75pt solid black\" height=\"30pt\"><fo:block>row ")
                    .append(i).append("</fo:block></fo:table-cell></fo:table-row>");
        }
        return sb.append("</fo:table-body></fo:table>").toString();
    }

    private static final String BOX = "<fo:block-container width=\"300pt\" height=\"330pt\" border=\"1pt solid black\">"
            + "<fo:block>BOX</fo:block></fo:block-container>";

    /**
     * A page of "Page one.", then a heading (after a page break where {@code breakBefore}, keeping with what follows
     * where {@code keep}), then an anchor block holding a right float of {@code content} at {@code offset} (or none),
     * the anchor's own text and a block after it where given.
     */
    private static String fo(boolean breakBefore, boolean keep, String offset, String content, String anchorText,
            String after) {
        String kn = keep ? " keep-with-next=\"always\"" : "";
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"400pt\""
                + " page-height=\"400pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Helvetica\" font-size=\"12pt\">"
                + "<fo:block>Page one.</fo:block>"
                + "<fo:block" + (breakBefore ? " break-before=\"page\"" : "") + kn
                + " font-size=\"14pt\" line-height=\"16pt\">HEADING</fo:block>"
                + "<fo:block space-before=\"24pt\" line-height=\"16pt\"" + kn + "><fo:float float=\"right\""
                + (offset == null ? "" : " fox:float-offset=\"" + offset + "\"") + "><fo:block>" + content
                + "</fo:block></fo:float>" + (anchorText == null ? "" : anchorText) + "</fo:block>"
                + (after == null ? "" : "<fo:block>" + after + "</fo:block>")
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** Each page's words, joined by single spaces, the rows' "row N" written "rN". */
    private static List<String> pages(String fo, boolean wordMode) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (wordMode) {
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
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        List<String> pages = new ArrayList<>();
        NodeList pvs = doc.getElementsByTagName("pageViewport");
        for (int i = 0; i < pvs.getLength(); i++) {
            StringBuilder sb = new StringBuilder();
            collectWords((Element) pvs.item(i), sb);
            pages.add(sb.toString().trim().replaceAll(" +", " ").replaceAll("row (\\d+)", "r$1"));
        }
        return pages;
    }

    private static void collectWords(Element el, StringBuilder sb) {
        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (!(n instanceof Element)) {
                continue;
            }
            Element c = (Element) n;
            if ("word".equals(c.getLocalName())) {
                sb.append(c.getTextContent());
            } else if ("space".equals(c.getLocalName())) {
                sb.append(' ');
            } else if ("block".equals(c.getLocalName()) || "lineArea".equals(c.getLocalName())) {
                sb.append(' ');
                collectWords(c, sb);
                sb.append(' ');
            } else {
                collectWords(c, sb);
            }
        }
    }

    private static String rows(int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i <= to; i++) {
            sb.append(i == from ? "" : " ").append('r').append(i);
        }
        return sb.toString();
    }

    private static void assertPages(String fo, String... expected) throws Exception {
        assertEquals("FOP's layout", Arrays.asList(expected), pages(fo, false));
        assertEquals("Word mode", Arrays.asList(expected), pages(fo, true));
    }

    /** A: 11 rows fit an empty page but not below the anchor, behind the heading's keep. Was never drawn. */
    @Test
    public void aTableBehindAKeepSplits() throws Exception {
        assertPages(fo(true, true, "19.8pt", table(11), null, null),
                "Page one.", "HEADING " + rows(1, 10), "r11");
    }

    /** A, a float that cannot split: it moves with its anchor, the keep giving way. Was never drawn. */
    @Test
    public void aBoxBehindAKeepMoves() throws Exception {
        assertPages(fo(true, true, "19.8pt", BOX, null, null),
                "Page one.", "HEADING", "BOX");
    }

    /** B: the anchor's paragraph holds only the float and a block follows: the rest of the table, then the block.
     *  Was row 11 lost. */
    @Test
    public void theRestOfTheTableComesBeforeTheBlockAfter() throws Exception {
        assertPages(fo(true, true, "19.8pt", table(11), null, "After."),
                "Page one.", "HEADING " + rows(1, 10), "r11 After.");
    }

    /** B over three pages, no keep: was 21 of the 30 rows. */
    @Test
    public void aLongTableKeepsEveryPart() throws Exception {
        assertPages(fo(true, false, "19.8pt", table(30), null, "After."),
                "Page one.", "HEADING " + rows(1, 10), rows(11, 21), rows(22, 30) + " After.");
    }

    /** C: a table taller than the page, nothing after the anchor, offset 0: split, not cut at the page's edge. */
    @Test
    public void aTableTallerThanThePageSplits() throws Exception {
        assertPages(fo(true, false, null, table(14), null, null),
                "Page one.", "HEADING " + rows(1, 11), rows(12, 14));
    }

    /** D: a heading kept with the anchor's paragraph, mid-page, the table split: the heading stays above the table's
     *  first part, as Word keeps it. Was lost. */
    @Test
    public void aKeptHeadingStaysAboveTheTable() throws Exception {
        assertPages(fo(false, true, "19.8pt", table(11), "Anchor text.", null),
                "Page one. HEADING " + rows(1, 10), "r11 Anchor text.");
    }
}
