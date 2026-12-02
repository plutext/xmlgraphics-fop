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
 * Apache FOP 2.12: a word Word mode's emergency break split on an earlier pass, broken again when its paragraph is
 * laid out again (fop/CR-069). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A word wider than its measure, which Word mode's emergency break splits into its characters, in a paragraph laid
 * out more than once by the same line manager (fop/CR-069). A line manager keeps its paragraphs, and a block read
 * again at a float's or an obstacle's edge, or restarted at a change of page width, is broken again from them. The
 * second pass read the split characters as one over-long word again and marked their boxes as a new word, leaving the
 * breaks between them marked as the old one, so that every break inside the word was refused and it was set whole,
 * past its box, its column or the page: docx4j-76's corpus 9775, a text box's word, and 2451's and 8371's URLs, whose
 * ends fell off the page. Each case but the last fails without the fix.
 */
public class EmergencyBreakReadAgainTestCase {

    private static final String HEAD = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\"><fo:layout-master-set>";

    private static final String PAGE = "<fo:simple-page-master master-name=\"p\" page-width=\"400pt\""
            + " page-height=\"500pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>";

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** A word of n capital letters, "Q" first and "Z" last, with no break opportunity inside it. */
    private static String token(int n) {
        StringBuilder sb = new StringBuilder("Q");
        for (int i = 0; i < n - 2; i++) {
            sb.append((char) ('A' + i * 7 % 26));
        }
        return sb.append('Z').toString();
    }

    private static String words(int n, String prefix) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= n; i++) {
            sb.append(i > 1 ? " " : "").append(prefix).append(i);
        }
        return sb.toString();
    }

    private static String doc(String masters, String master, String body) {
        return HEAD + masters + "</fo:layout-master-set><fo:page-sequence master-reference=\"" + master + "\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Helvetica\" font-size=\"10pt\">" + body
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** A page-anchored obstacle on the right of the page, its band from top for 60pt. */
    private static String obstacle(int top) {
        return "<fo:block-container absolute-position=\"fixed\" top=\"" + top + "pt\" left=\"200pt\" width=\"120pt\""
                + " height=\"60pt\" fox:wrap=\"square\" fox:wrap-sides=\"both\"><fo:block>obstacle</fo:block>"
                + "</fo:block-container>";
    }

    /** The cut-down of 9775: a word in a 43.85pt container in a block that anchors an obstacle after it. */
    private static String box(int obstacleTop) {
        return doc(PAGE, "p", "<fo:block><fo:block-container><fo:block>a</fo:block></fo:block-container>"
                + "<fo:block-container width=\"43.85pt\"><fo:block>" + token(14) + "</fo:block></fo:block-container>"
                + obstacle(obstacleTop) + words(40, "q") + "</fo:block>");
    }

    /**
     * The word is broken: no line holds it whole, and its characters are drawn once, in order, across at least the
     * given number of lines.
     */
    private static void assertBroken(Document doc, String token, int lines) throws Exception {
        NodeList nl = (NodeList) XPathFactory.newInstance().newXPath().evaluate("//lineArea", doc,
                XPathConstants.NODESET);
        StringBuilder all = new StringBuilder();
        int holding = 0;
        for (int i = 0; i < nl.getLength(); i++) {
            String text = nl.item(i).getTextContent().replaceAll("\\s", "");
            assertTrue("a line holds " + token + " whole: " + text, !text.contains(token));
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("[A-Z]{2,}").matcher(text);
            while (m.find()) {
                if (token.contains(m.group())) {
                    holding++;
                    break;
                }
            }
            all.append(text);
        }
        assertEquals(token + " drawn once", 1, all.toString().split(token, -1).length - 1);
        assertTrue(token + " on " + holding + " lines", holding >= Math.min(lines, 2));
    }

    /** 9775's shape: the obstacle's band at the page's top, so the block is read again from its start. */
    @Test
    public void aWordInATextBoxWhoseParagraphIsReadAgainAtAnObstacle() throws Exception {
        assertBroken(OverflowBesideFloatTestCase.layOut(box(10), new int[1]), token(14), 2);
    }

    /** An 80-letter word, wider than the column, in a paragraph read again from a side float's foot. */
    @Test
    public void aWordReadAgainFromAFloatsFoot() throws Exception {
        String fo = doc(PAGE, "p", "<fo:block><fo:float float=\"start\"><fo:block-container width=\"150pt\""
                + " height=\"60pt\"><fo:block>f</fo:block></fo:block-container></fo:float>" + words(25, "w") + " "
                + token(80) + " " + words(20, "e") + "</fo:block>");
        assertBroken(OverflowBesideFloatTestCase.layOut(fo, new int[1]), token(80), 2);
    }

    /** A paragraph begun on a page 260pt wide and restarted on one 360pt wide, the word on the second. */
    @Test
    public void aWordRestartedAtAChangeOfPageWidth() throws Exception {
        String masters = "<fo:simple-page-master master-name=\"n\" page-width=\"300pt\" page-height=\"200pt\""
                + " margin=\"20pt\"><fo:region-body/></fo:simple-page-master><fo:simple-page-master master-name=\"w\""
                + " page-width=\"400pt\" page-height=\"200pt\" margin=\"20pt\"><fo:region-body/>"
                + "</fo:simple-page-master><fo:page-sequence-master master-name=\"nw\">"
                + "<fo:single-page-master-reference master-reference=\"n\"/>"
                + "<fo:repeatable-page-master-reference master-reference=\"w\"/></fo:page-sequence-master>";
        String fo = doc(masters, "nw", "<fo:block>" + words(140, "w") + " " + token(70) + " " + words(20, "e")
                + "</fo:block>");
        assertBroken(OverflowBesideFloatTestCase.layOut(fo, new int[1]), token(70), 2);
    }

    /** A word wider than the column in a paragraph before one anchoring an obstacle whose band is at the top. */
    @Test
    public void aWordInAParagraphReadAgainBeforeAnObstacle() throws Exception {
        String fo = doc(PAGE, "p", "<fo:block>" + words(5, "w") + " " + token(80) + " " + words(10, "e")
                + "</fo:block><fo:block>" + obstacle(10) + words(60, "q") + "</fo:block>");
        assertBroken(OverflowBesideFloatTestCase.layOut(fo, new int[1]), token(80), 2);
    }

    /** A guard: the band below the box's paragraph, which is laid out once and broken as before. */
    @Test
    public void aWordLaidOutOnce() throws Exception {
        assertBroken(OverflowBesideFloatTestCase.layOut(box(120), new int[1]), token(14), 2);
    }
}
