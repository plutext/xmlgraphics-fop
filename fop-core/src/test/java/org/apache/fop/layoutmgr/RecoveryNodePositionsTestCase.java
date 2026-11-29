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
 * Apache FOP 2.12: the nodes made before recoverFromTooLong inserts a penalty at the paragraph's head moved on with
 * their elements (fop/CR-063). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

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
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A footnote cited in a box no page can hold, at the start of the flow's element list, the box followed straight
 * away by a legal break (fop/CR-063).
 *
 * <p>The first break is too long and the list does not begin with a penalty, so the breaker inserts a zero penalty
 * at the list's head to make an empty page before it ({@code BreakingAlgorithm.recoverFromTooLong}), and every
 * element moves one place on. The node too long, kept as the recovery's point to roll back to, kept its position,
 * which named the box. When the empty pages ran out of attempts, the breaker restarted from it: the box's footnote
 * list was removed, the node still holding the note as placed, and the box was not read again, so the first page's
 * part read a footnote list of none ({@code IndexOutOfBoundsException} in
 * {@code PageBreakingAlgorithm.getFootnoteList}). docx4j CR-089 round 5's AD, corpus de9e9b36cc, which reached it
 * through Word mode's bounded keeps: a fixed-height block-container in a table's kept row. Apache FOP's own, in
 * both modes.</p>
 */
public class RecoveryNodePositionsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NOTE = "<fo:footnote><fo:inline>1</fo:inline><fo:footnote-body><fo:block>Note one."
            + "</fo:block></fo:footnote-body></fo:footnote>";

    /** A body 360pt tall, the tall box first in the flow, then a block. */
    private static String fo(String tallBox) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"p\" page-width=\"300pt\" page-height=\"400pt\" margin=\"20pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\">"
                + tallBox + "<fo:block>After.</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    /** A line holding the citation and a picture 500pt tall. */
    private static final String TALL_LINE = "<fo:block>Tall" + NOTE + "<fo:instream-foreign-object>"
            + "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"100pt\" height=\"500pt\">"
            + "<rect width=\"100\" height=\"500\" fill=\"#ccc\"/></svg></fo:instream-foreign-object></fo:block>";

    /** A block-container fixed at 500pt holding the citation, the document's shape (its box carries the note since
     * fop/CR-054). */
    private static final String TALL_CONTAINER = "<fo:block-container height=\"500pt\"><fo:block>Tall" + NOTE
            + "</fo:block></fo:block-container>";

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

    /** The tall box and its note on the first page, overflowing it, and the block after on the second. */
    private static void assertLaidOut(String tallBox) throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode: " : "FOP's layout: ";
            Document doc = areaTree(fo(tallBox), word);
            assertEquals(mode + "pages", "2", eval(doc, "count(//pageViewport)"));
            assertEquals(mode + "the note on the first page", "Note one.",
                    eval(doc, "normalize-space(//pageViewport[1]//footnote/block[1])"));
            assertEquals(mode + "the tall box on the first page", "Tall",
                    eval(doc, "normalize-space(//pageViewport[1]//flow//word[1])"));
            assertEquals(mode + "the block after on the second page", "After.",
                    eval(doc, "normalize-space(//pageViewport[2]//flow)"));
        }
    }

    @Test
    public void aTallLine() throws Exception {
        assertLaidOut(TALL_LINE);
    }

    @Test
    public void aTallContainer() throws Exception {
        assertLaidOut(TALL_CONTAINER);
    }
}
