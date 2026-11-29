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
 * Apache FOP 2.12: a column-balancing trial reads a paragraph again at the widths the page breaker laid it out at
 * (fop/CR-059). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * A paragraph begun in a narrow column and read again in a wide one, on a page whose columns of unequal width are
 * balanced before a {@code span="all"} block (hook column-widths, fop/CR-026 phase B).
 *
 * <p>The balancing trial lays the page's list out again on a throwaway tree, its paragraph cut where the page
 * breaker's was. Word mode splits a word wider than the line into its characters, in place, so a paragraph broken in
 * a narrow column holds more elements than the same paragraph broken in a wide one, and the restart's index counts
 * them. The trial broke its copy at its own column's width, where nothing is split, and the replayed index ran past
 * the copy's end: an {@code IndexOutOfBoundsException} in {@code LineLayoutManager.getNextKnuthElements}, and the
 * document was lost (docx4j CR-089 round 3, class T: corpus {@code 5f6ea14c05…}, columns of 462.5pt and 52.5pt). The
 * trial now breaks its copy at the widths the breaker's was broken at (fop/CR-059).</p>
 */
public class BalancingTrialWidthsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = WordLayoutElementMapping.URI;

    /** Eight words of ten letters: 72pt each in 12pt Courier, wider than the 40pt column. */
    private static final String LONG_WORDS = "aaaaaaaaaa bbbbbbbbbb cccccccccc dddddddddd eeeeeeeeee ffffffffff"
            + " gggggggggg hhhhhhhhhh";

    private static String filler() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            b.append("<fo:block>filler line ").append(i).append("</fo:block>");
        }
        return b.toString();
    }

    /** A 300pt page of two columns, 220pt and 40pt with a 40pt gap, seven 14pt lines tall. */
    private static String fo(String widths) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\"" + NS + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"300pt\""
                + " page-height=\"98pt\" margin=\"0pt\">"
                + "<fo:region-body column-count=\"2\" column-gap=\"40pt\" fox:column-widths=\"" + widths + "\""
                + " fox:column-gaps=\"40pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\""
                + " font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\">"
                + filler()
                + "<fo:block>" + LONG_WORDS + "</fo:block>"
                + "<fo:block span=\"all\">across</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static Document area(String fo) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** Every letter the area tree's words hold, in order. */
    private static String letters(Document doc) {
        StringBuilder b = new StringBuilder();
        NodeList words = doc.getElementsByTagName("word");
        for (int i = 0; i < words.getLength(); i++) {
            b.append(words.item(i).getTextContent());
        }
        return b.toString();
    }

    /** The paragraph's letters, as the area tree's words hold them, the spaces dropped. */
    private static final String PARAGRAPH = LONG_WORDS.replace(" ", "");

    /** The paragraph begun in the narrow column lays out whole, and the block across the columns after it. */
    @Test
    public void aParagraphFromANarrowColumnIntoAWideOne() throws Exception {
        Document doc = area(fo("220pt 40pt"));
        String text = letters(doc);
        assertTrue("the paragraph lost letters: " + text, text.contains(PARAGRAPH + "across"));
        assertTrue("expected the paragraph to run onto a second page",
                doc.getElementsByTagName("pageViewport").getLength() >= 2);
    }

    /** The other way about, a wide column first and then a narrow one, is laid out whole too. */
    @Test
    public void aParagraphFromAWideColumnIntoANarrowOne() throws Exception {
        String text = letters(area(fo("40pt 220pt")));
        assertTrue("the paragraph lost letters: " + text, text.contains(PARAGRAPH + "across"));
    }
}
