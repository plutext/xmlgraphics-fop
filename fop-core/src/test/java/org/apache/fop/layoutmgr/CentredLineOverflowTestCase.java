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
 * Apache FOP 2.12: a centred last line that overflows ends before its paragraph's closing elements (fop/CR-042).
 * See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.inline.LineLayoutManager;
import org.apache.fop.layoutmgr.inline.TextLayoutManager;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A centred paragraph ends with two elements of the line manager's own, a glue with no position and the forced
 * break. A last line that overflows is broken at the glue, and where white-space-treatment keeps a trailing glue
 * the line's last child was handed its null position, which {@code TextLayoutManager.addAreas} and
 * {@code InlineContainerLayoutManager.addAreas} assert against (fop/CR-042; Apache FOP's own, on its main too).
 * Each test lays the shape out in FOP's own mode and in Word mode. A4, Courier 10pt, six points a character; a block
 * with an end-indent of 450pt is 1.3pt wide.
 */
public class CentredLineOverflowTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** These tests show the fault only with assertions on in FOP's layout managers, as surefire runs them. */
    @Test
    public void assertionsAreOnInTheLayoutManagers() {
        assertTrue(LineLayoutManager.class.desiredAssertionStatus());
        assertTrue(TextLayoutManager.class.desiredAssertionStatus());
    }

    /** corpus 2823's shape: a table cell narrower than the one preserved space it holds, centred */
    @Test
    public void preservedSpaceWiderThanItsBlock() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            Document doc = layout("end-indent=\"450pt\" white-space-treatment=\"preserve\"", " ", word);
            assertEquals(1, doc.getElementsByTagName("text").getLength());
            assertEquals(1, doc.getElementsByTagName("space").getLength());
        }
    }

    /** a word wider than its block, white space preserved */
    @Test
    public void preservedWordWiderThanItsBlock() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            Document doc = layout("end-indent=\"450pt\" white-space-treatment=\"preserve\"", "abcdefgh", word);
            assertEquals("abcdefgh", words(doc));
        }
    }

    /** the same under ignore-if-after-linefeed, which keeps a trailing glue too */
    @Test
    public void wordWiderThanItsBlockIgnoringWhiteSpaceAfterALinefeed() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            Document doc = layout("end-indent=\"450pt\" white-space-treatment=\"ignore-if-after-linefeed\"",
                    "abcdefgh", word);
            assertEquals("abcdefgh", words(doc));
        }
    }

    /** an inline-container wider than its block: its manager asserts that it is handed one position only */
    @Test
    public void inlineContainerWiderThanItsBlock() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            Document doc = layout("end-indent=\"450pt\" white-space-treatment=\"preserve\"",
                    "<fo:inline-container width=\"20pt\"><fo:block>x</fo:block></fo:inline-container>", word);
            assertEquals("x", words(doc));
        }
    }

    /** the last of several lines overflowing, its word 156pt in a block of 151.3pt */
    @Test
    public void lastOfSeveralLinesOverflowing() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            Document doc = layout("end-indent=\"300pt\" white-space-treatment=\"preserve\"",
                    "abcdefgh ijklmnopq rstuvwxyz abcdefghijklmnopqrstuvwxyz", word);
            assertEquals("abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyz", words(doc));
        }
    }

    /** @return the text of every word area, in order */
    private static String words(Document doc) {
        StringBuilder sb = new StringBuilder();
        NodeList all = doc.getElementsByTagName("word");
        for (int i = 0; i < all.getLength(); i++) {
            sb.append(all.item(i).getTextContent());
        }
        return sb.toString();
    }

    /**
     * @param blockAttrs the centred block's other attributes
     * @param content the block's content
     * @param word whether in Word mode
     * @return the area tree
     */
    private static Document layout(String blockAttrs, String content, boolean word) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"A4\" page-width=\"595.3pt\""
                + " page-height=\"841.9pt\" margin=\"72pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"A4\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"10pt\""
                + " line-height=\"12pt\"><fo:block text-align=\"center\" " + blockAttrs + ">" + content
                + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }
}
