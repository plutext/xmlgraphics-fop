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
 * Apache FOP 2.12: hook anchored-drawing-band, a drawing's band met at a list's start, taken up after a deferral or
 * read again from a restart (fop/CR-060). See README.md, "Changes from Apache FOP 2.11". */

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
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A word processor's drawing ({@code docx4j:anchored-band="word"}) whose band meets the first line of a page that
 * begins an element list: there is no break there to take as the band's edge, so the page breaker reads the list
 * again from where it began (fop/CR-050 §11 item 4).
 *
 * <p>Where the list began with a restart inside a paragraph, a change of page width here, it is read again from the
 * same restart. The first restart had cut the paragraph's elements up to its position, and the second cut them again
 * from what was left: the cut ran past the paragraph's end, and the layout ended (docx4j CR-089 round 4's T2, corpus
 * 9ea3eebcc6); where the paragraph is long enough, as many words again are lost without a message. fop/CR-060.</p>
 */
public class ListStartEdgeTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    private static final String WORD = " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"exact\"";

    private static String open(boolean word) {
        return "<fo:block font-family=\"Courier\" font-size=\"10pt\" line-height=\"12pt\"" + (word ? WORD : "") + ">";
    }

    /** A 200 by 100pt drawing above its paragraph, top and bottom, clamped to the flow's top. */
    private static String drawing(String top) {
        return "<fo:block-container height=\"0pt\" overflow=\"visible\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"" + top + "\" left=\"0pt\""
                + " width=\"200pt\" height=\"100pt\" overflow=\"visible\" fox:wrap=\"top-and-bottom\""
                + " fox:wrap-distances=\"0pt 0pt 0pt 0pt\" docx4j:anchored-band=\"word\" docx4j:top-clamp=\"0pt\">"
                + "<fo:block>X</fo:block></fo:block-container></fo:block-container>";
    }

    /** The paragraph's words: w000, w001 and so on. */
    private static String words(int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            b.append(i == 0 ? "" : " ").append(String.format("w%03d", i));
        }
        return b.toString();
    }

    /**
     * The first page's body 264pt wide and five lines tall, the rest 364pt wide: a paragraph of {@code words} words
     * runs from the first page into the second, read again there at the new width, and the next paragraph holds a
     * drawing {@code above} it, clamped to the flow's top, whose band meets the second page's first line.
     */
    private static String fo(boolean word, int words, String above) {
        return "<fo:root " + NS + "><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"first\" page-width=\"336pt\" page-height=\"132pt\""
                + " margin=\"36pt\"><fo:region-body/></fo:simple-page-master>"
                + "<fo:simple-page-master master-name=\"rest\" page-width=\"436pt\" page-height=\"400pt\""
                + " margin=\"36pt\"><fo:region-body/></fo:simple-page-master>"
                + "<fo:page-sequence-master master-name=\"m\"><fo:repeatable-page-master-alternatives>"
                + "<fo:conditional-page-master-reference master-reference=\"first\" page-position=\"first\"/>"
                + "<fo:conditional-page-master-reference master-reference=\"rest\" page-position=\"rest\"/>"
                + "</fo:repeatable-page-master-alternatives></fo:page-sequence-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + open(word) + words(words) + "</fo:block>"
                + open(word) + drawing("-" + above) + "Anchor paragraph.</fo:block>"
                + open(word) + "AFTER one.</fo:block>"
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

    /** The words drawn, in order, that begin with "w" and a digit. */
    private static List<String> paragraphWords(Document doc) {
        List<String> found = new ArrayList<String>();
        NodeList words = doc.getElementsByTagName("word");
        for (int i = 0; i < words.getLength(); i++) {
            String w = words.item(i).getTextContent().trim();
            if (w.length() > 1 && w.charAt(0) == 'w' && Character.isDigit(w.charAt(1))) {
                found.add(w);
            }
        }
        return found;
    }

    private static void assertWholeParagraph(boolean word, int n, String above) throws Exception {
        List<String> expected = new ArrayList<String>();
        for (int i = 0; i < n; i++) {
            expected.add(String.format("w%03d", i));
        }
        assertEquals((word ? "Word mode" : "FOP's layout") + ": the paragraph's words", expected,
                paragraphWords(areaTree(fo(word, n, above), word)));
    }

    /** One line of the paragraph on the second page: the second cut ran past the paragraph's end. */
    @Test
    public void aLineOnTheSecondPage() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            assertWholeParagraph(word, 54, "30pt");
        }
    }

    /** Six lines on the second page: the second cut fell inside the paragraph, and 45 of its words were lost. */
    @Test
    public void sixLinesOnTheSecondPage() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            assertWholeParagraph(word, 110, "100pt");
        }
    }
}
