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
 * Apache FOP 2.12: the soft-return merge's indexes cleared at the start of each breaking pass (fop/CR-066). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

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

/**
 * A paragraph of soft returns whose head lies beside a short obstacle's band, read again from the band's foot
 * (fop/CR-066).
 *
 * <p>Word mode breaks a paragraph in the band's free segments, and where a soft return continues a visual line it
 * keeps, by the sequences' indexes, which sequence continues which (fop/CR-024 phase B). The indexes were cleared only
 * where sequence 0 was broken. The band's edge restarts the paragraph from its foot, cutting the sequences before it,
 * and the list it leaves here begins with a soft return's block sequence, so no sequence 0 was broken: the pass
 * before's indexes were read against the shorter list, beyond its end ({@code ArrayIndexOutOfBoundsException}), or
 * within it, joining two full-width lines across a soft return that was not there. docx4j CR-089 round 8's AW, corpus
 * 3e4c6271d6: a column of tab leaders and soft returns beside two drawings. Each soft return is docx4j's: a block
 * preserving a linefeed, in an inline, the first of a pair with no line height.</p>
 */
public class SoftReturnMergeRestartTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** A line of text after a leader, as docx4j writes a tab. */
    private static String text(String words) {
        return "<fo:inline font-size=\"11pt\"><fo:inline line-height=\"13.4pt\"><fo:leader leader-pattern=\"space\""
                + " leader-length=\"5pt\"/>" + words + "</fo:inline></fo:inline>";
    }

    /** A soft return; the first of a pair has no line height. */
    private static String softReturn(boolean first) {
        return "<fo:inline font-size=\"11pt\"><fo:block" + (first ? " line-height=\"0pt\"" : "")
                + " linefeed-treatment=\"preserve\" white-space-treatment=\"preserve\">&#10;</fo:block></fo:inline>";
    }

    /** A 2pt obstacle with text on both sides at the paragraph's top, then the paragraph's runs. */
    private static String fo(String runs) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" font-family=\"Helvetica\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-height=\"842pt\""
                + " page-width=\"595pt\" margin-top=\"18pt\" margin-bottom=\"35pt\" margin-left=\"71pt\""
                + " margin-right=\"71pt\"><fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-size=\"11pt\" line-height=\"15.4pt\" space-after=\"10pt\""
                + " white-space-treatment=\"preserve\"> </fo:block>"
                + "<fo:block font-size=\"11pt\" line-height=\"13.4pt\" space-after=\"10pt\""
                + " white-space-collapse=\"false\">"
                + "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\" overflow=\"visible\">"
                + "<fo:block-container absolute-position=\"absolute\" fox:wrap=\"square\" fox:wrap-sides=\"both\""
                + " fox:wrap-distances=\"0pt 0pt 9pt 9pt\" top=\"9pt\" left=\"171pt\" width=\"46pt\" height=\"2pt\""
                + " background-color=\"#cccccc\"><fo:block font-size=\"0pt\" line-height=\"0pt\"/></fo:block-container>"
                + "</fo:block-container>" + runs + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    private static Document areaTree(String fo) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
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

    /** The visual lines holding a word. */
    private static String linesWith(Document doc, String word) throws Exception {
        return eval(doc, "count(//lineArea[.//word[.='" + word + "']])");
    }

    /** A pair of soft returns, then text, a soft return and text: the pass before's indexes past the list's end. */
    @Test
    public void theIndexesPastTheList() throws Exception {
        Document doc = areaTree(fo(text("Word1a Word1b") + softReturn(true) + softReturn(false)
                + text("Word2a Word2b") + softReturn(true) + text("Word3a Word3b")));
        assertEquals("pages", "1", eval(doc, "count(//pageViewport)"));
        for (String w : new String[] {"Word1a", "Word2a", "Word3a"}) {
            assertEquals(w, "1", linesWith(doc, w));
        }
    }

    /** One run more: the indexes within the list, which joined its last two lines. */
    @Test
    public void theIndexesWithinTheList() throws Exception {
        Document doc = areaTree(fo(text("Word1a Word1b") + softReturn(true) + softReturn(false)
                + text("Word2a Word2b") + softReturn(true) + text("Word3a Word3b") + softReturn(true)
                + text("Word4a Word4b")));
        assertEquals("pages", "1", eval(doc, "count(//pageViewport)"));
        for (String w : new String[] {"Word1a", "Word2a", "Word3a", "Word4a"}) {
            assertEquals(w, "1", linesWith(doc, w));
        }
        assertEquals("Word3a and Word4a on one line", "0",
                eval(doc, "count(//lineArea[.//word[.='Word3a']][.//word[.='Word4a']])"));
    }
}
