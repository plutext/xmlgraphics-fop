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
 * Apache FOP 2.12: UAX #14's LB24 in the pair table, a letter kept with a following prefix or postfix sign
 * (fop/CR-070, Enterprise CR-001 §6.6 item 103). See README.md, "Changes from Apache FOP 2.11". */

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
 * A letter keeps a following currency, per-cent or degree sign (UAX #14's LB24, {@code (AL|HL) x (PR|PO)}), where
 * FOP's pair table, from before Unicode 9.0, broke between them (fop/CR-070, Enterprise CR-001 &#xa7;6.6 item 103).
 *
 * <p>Word's rounds dx17-lb24-w1 and dx17-lb24-w2 (docx4j-76, 2026-12-08): "Ab Abcd$" in a cell that holds "Ab Abcd"
 * but not the sign is set "Ab" / "Abcd$", for $, euro, pound, yen and degree alike; and a word wider than its cell is
 * broken at the character where the edge falls, never earlier at a letter-sign seam, and between the letter and the
 * sign where that is where the edge falls.</p>
 *
 * <p>Courier 12pt is 7.2pt a character, so a 100pt cell holds 13.</p>
 */
public class LetterBeforeSignTestCase {

    /** The signs Word's rounds measured: PR ($, euro, pound, yen) and PO (per-cent, degree). */
    private static final String[] SIGNS = {"$", "€", "£", "¥", "%", "°"};

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** A one-column table, the column {@code width} wide, its cell holding {@code text}. */
    private static String cellFo(String text, String width) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"300pt\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:table table-layout=\"fixed\" width=\"" + width + "\"><fo:table-column column-width=\""
                + width + "\"/>"
                + "<fo:table-body><fo:table-row><fo:table-cell padding=\"0pt\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\">" + text + "</fo:block>"
                + "</fo:table-cell></fo:table-row></fo:table-body></fo:table>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** Lines as FOP's area tree has them, words joined by single spaces; Word mode or FOP's own. */
    private static List<String> lines(String fo, boolean wordMode) throws Exception {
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
        List<String> lines = new ArrayList<>();
        NodeList las = doc.getElementsByTagName("lineArea");
        for (int i = 0; i < las.getLength(); i++) {
            StringBuilder sb = new StringBuilder();
            collectWords((Element) las.item(i), sb);
            lines.add(sb.toString().trim().replaceAll(" +", " "));
        }
        return lines;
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
            } else {
                collectWords(c, sb);
            }
        }
    }

    /** dx17-lb24-w1's shape: "Ab Abcdefghij" (13 characters) fits the 100pt cell and the sign does not; the line
     *  breaks at the space, the sign staying with its word. Was "Ab Abcdefghij" / sign. */
    @Test
    public void aLetterKeepsTheSignAfterItWordMode() throws Exception {
        for (String sign : SIGNS) {
            assertEquals(sign, Arrays.asList("Ab", "Abcdefghij" + sign),
                    lines(cellFo("Ab Abcdefghij" + sign, "100pt"), true));
        }
    }

    /** The same in FOP's own layout: the rule is the pair table's, so both modes. */
    @Test
    public void aLetterKeepsTheSignAfterItFopMode() throws Exception {
        for (String sign : SIGNS) {
            assertEquals(sign, Arrays.asList("Ab", "Abcdefghij" + sign),
                    lines(cellFo("Ab Abcdefghij" + sign, "100pt"), false));
        }
    }

    /** dx17-lb24-w2: a word wider than its cell is broken where the edge falls, not first at the letter-sign seam
     *  ("$abcd$efghijk" / "lmnop", 13 characters a line). Was "$abcd" / "$efghijklmnop", the seam a break. */
    @Test
    public void aWordWiderThanItsCellBreaksAtTheEdgeNotAtTheSign() throws Exception {
        assertEquals(Arrays.asList("$abcd$efghijk", "lmnop"), lines(cellFo("$abcd$efghijklmnop", "100pt"), true));
        assertEquals(Arrays.asList("$abcd€efghijk", "lmnop"),
                lines(cellFo("$abcd€efghijklmnop", "100pt"), true));
        assertEquals("the control, no sign inside", Arrays.asList("$abcdefghijkl", "mnop"),
                lines(cellFo("$abcdefghijklmnop", "100pt"), true));
    }

    /** dx17-lb24-w2: where the edge falls between a letter and the sign, Word breaks there, the per-cent sign too
     *  (Word mode's per-cent rule kept it from the emergency break before: "abcdefghijkl" / "m%no"). */
    @Test
    public void theEdgeMaySplitALetterFromTheSign() throws Exception {
        for (String sign : SIGNS) {
            assertEquals(sign, Arrays.asList("abcdefghijklm", sign + "no"),
                    lines(cellFo("abcdefghijklm" + sign + "no", "100pt"), true));
        }
    }

    /** Corpus real 16_fr-FR_tbl_4801's and 6298's shape: a token a little wider than its cell, the edge just before
     *  its trailing {@code $}. The lone sign is the edge's (18 characters, 129.6pt, in a 130pt cell), as in Word's
     *  PDF; it was the old table's break before the sign that matched it, by accident. */
    @Test
    public void theTemplateTokenBreaksAtTheEdge() throws Exception {
        assertEquals(Arrays.asList("$table.temps_ligne", "$"), lines(cellFo("$table.temps_ligne$", "130pt"), true));
    }
}
