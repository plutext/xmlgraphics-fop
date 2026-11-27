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
 * Apache FOP 2.12: a footnote cited in a block-container of fixed block-progression-dimension placed on its page
 * (fop/CR-054). See README.md, "Changes from Apache FOP 2.11". */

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

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-054 (docx4j CR-089 phase 1, class I; Apache FOP 2.12 the same): a footnote cited in a block-container with a
 * fixed block-progression-dimension, which XSL allows where the container is not absolutely positioned. Such a
 * container is laid out by a breaker of its own, which lays no footnote out, and its page breaking algorithm took
 * the cited footnotes' element lists, null, and ended the layout (NullPointerException in handleFootnotes). docx4j
 * writes the container for a row of exact height (w:trHeight hRule="exact") to clip it, so a footnote in such a row
 * lost the whole document (corpus 3f1900f9). The container's box now carries the footnotes, which the page's breaker
 * places at the page's foot, as it does a footnote in a container of automatic height.
 */
public class FootnoteInFixedBlockContainerTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NOTE = "<fo:footnote>"
            + "<fo:inline baseline-shift=\"super\" font-size=\"7pt\">1</fo:inline><fo:footnote-body>"
            + "<fo:block font-size=\"9pt\">The note.</fo:block></fo:footnote-body></fo:footnote>";

    /** a 17pt container, its content clipped, citing the footnote; "auto" leaves its height to its content */
    private static String container(String bpd) {
        return "<fo:block-container" + ("auto".equals(bpd) ? "" : " block-progression-dimension=\"" + bpd + "\"")
                + " overflow=\"hidden\"><fo:block><fo:inline>Cited" + NOTE + "</fo:inline></fo:block>"
                + "</fo:block-container>";
    }

    /** a table of three rows of 17pt, the container in its header's cell or its first body row's */
    private static String table(boolean inHeader) {
        String cited = "<fo:table-cell display-align=\"center\">" + container("17pt") + "</fo:table-cell>";
        String plain = "<fo:table-cell><fo:block>Row</fo:block></fo:table-cell>";
        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            rows.append("<fo:table-row height=\"17pt\">").append(!inHeader && i == 0 ? cited : plain)
                    .append("</fo:table-row>");
        }
        return "<fo:table table-layout=\"fixed\" width=\"300pt\"><fo:table-column column-width=\"300pt\"/>"
                + "<fo:table-header><fo:table-row height=\"17pt\">" + (inHeader ? cited : plain)
                + "</fo:table-row></fo:table-header><fo:table-body>" + rows + "</fo:table-body></fo:table>";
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

    /** the words of the page's footnote area, and the words of its body, joined by spaces */
    private static String[] footAndBody(Document doc) {
        NodeList pages = doc.getElementsByTagName("pageViewport");
        assertEquals("one page", 1, pages.getLength());
        StringBuilder foot = new StringBuilder();
        StringBuilder flow = new StringBuilder();
        NodeList words = ((Element) pages.item(0)).getElementsByTagName("word");
        for (int i = 0; i < words.getLength(); i++) {
            Element w = (Element) words.item(i);
            boolean inFootnote = false;
            for (org.w3c.dom.Node n = w.getParentNode(); n != null; n = n.getParentNode()) {
                if ("footnote".equals(n.getLocalName())) {
                    inFootnote = true;
                    break;
                }
            }
            StringBuilder sb = inFootnote ? foot : flow;
            sb.append(sb.length() > 0 ? " " : "").append(w.getTextContent());
        }
        return new String[] {foot.toString(), flow.toString()};
    }

    private static void assertNoteAtTheFoot(String what, String body) throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = what + (word ? ", Word mode" : ", FOP's layout");
            String[] fb = footAndBody(areaTree(body, word));
            assertEquals(mode + ": the footnote at the page's foot", "The note.", fb[0]);
            assertEquals(mode + ": the citation in the body, once: " + fb[1], 1, fb[1].split("Cited", -1).length - 1);
        }
    }

    /** In the flow: the container between two paragraphs. */
    @Test
    public void aFootnoteInAFixedContainer() throws Exception {
        assertNoteAtTheFoot("in the flow", container("17pt"));
    }

    /** In a table's body cell. */
    @Test
    public void aFootnoteInAFixedContainerInABodyCell() throws Exception {
        assertNoteAtTheFoot("in a body cell", table(false));
    }

    /** In a table header's cell, corpus 3f1900f9's shape: a row of exact height clipped by its container. */
    @Test
    public void aFootnoteInAFixedContainerInAHeaderCell() throws Exception {
        assertNoteAtTheFoot("in a header cell", table(true));
    }

    /** The container of automatic height, laid out in the flow's own list, which always placed the footnote. */
    @Test
    public void aFootnoteInAnAutomaticContainer() throws Exception {
        assertNoteAtTheFoot("of automatic height", container("auto"));
    }
}
