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
 * Apache FOP 2.12: Word mode's test SolidusBreakTestCase, moved from docx4j-export-fo's SolidusBreakTest
  * (fop/CR-031, docx4j
 * CR-071). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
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
import static org.junit.Assert.assertFalse;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * Word does not break a line after a solidus (measured on the Getting Started
 * guide, CR-001 §6.10), where UAX #14 allows one; the line manager suppresses
 * those break opportunities.  Courier 12pt on a 200pt line: 27 characters.
 */
public class SolidusBreakTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String fo(String text) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"200pt\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\">" + text + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static List<String> lines(String fo, boolean wordLayout) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (wordLayout) {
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

    // "Most docx files use" is 19 characters; "http://schemas.example.org/main" 31: it
    // cannot share the first line, and cannot be split at a solidus
    private static final String URL = "Most docx files use http://schemas.example.org/main namespace";

    /** 25 characters, 180pt: it fits the 200pt line, so the only break that could fall
     *  after its solidus is an ordinary one - which is what this rule suppresses. */
    private static final String SHORT_URL = "Most docx files use http://schemas.org/a namespace";

    @Test
    public void noBreakAfterSolidus() throws Exception {
        List<String> got = lines(fo(SHORT_URL), true);
        assertEquals("Most docx files use", got.get(0));
        assertEquals("http://schemas.org/a", got.get(1));
        for (String l : got) {
            assertFalse(l, l.endsWith("/"));
        }
    }

    /**
     * A URL longer than the whole measure is a different rule: the emergency break splits
     * it at the last character that fits, which may be the solidus itself.  Word's
     * {@code break-longword} golden breaks a token 5.0pt past its measure, so from 17.2.0
     * the body's tolerance is a twip and a 223.2pt URL on a 200pt line is broken rather
     * than painted whole (CR-001 batch 47 item 4). The break still does not fall after the
     * solidus: twenty-seven Courier characters fit the line and the twenty-seventh is the
     * solidus, and the split takes twenty-six - the suppression this class is about holds
     * inside the emergency break as well.
     */
    @Test
    public void aUrlLongerThanTheMeasureIsBrokenWhereTheMeasureFalls() throws Exception {
        List<String> got = lines(fo(URL), true);
        assertEquals("Most docx files use", got.get(0));
        assertEquals("http://schemas.example.org", got.get(1));
        assertEquals("/main namespace", got.get(2));
        for (String l : got) {
            assertFalse(l, l.endsWith("/"));
        }
    }

    @Test
    public void fopItselfBreaksThere() throws Exception {
        List<String> got = lines(fo(URL), false);
        boolean broken = false;
        for (String l : got) {
            broken |= l.endsWith("/");
        }
        assertEquals("FOP (UAX #14) breaks after a solidus", true, broken);
    }

    /**
     * Word breaks <em>before</em> a word which begins with a solidus; UAX #14 rule LB13
     * forbids a break before class SY, so FOP made the space and the word one
     * unbreakable unit.  Measured (CR-001 &#xa7;4.3) on an 84.2pt header cell holding
     * "Roll Number /Registration Number": Word sets "Roll Number " and "/Registration ",
     * where ours painted "Roll" and then a 93.5pt "Number /Registration" 6pt outside the
     * table.
     */
    @Test
    public void breaksBeforeASlashLedWord() throws Exception {
        // "aaaa bbbb cccc dddd" = 19 chars, and "/Registration" (13) does not fit after it
        List<String> got = lines(fo("aaaa bbbb cccc dddd /Registration Number"), true);
        assertEquals("aaaa bbbb cccc dddd", got.get(0));
        assertEquals("/Registration Number", got.get(1));
    }

    @Test
    public void fopItselfWillNotBreakBeforeASlashLedWord() throws Exception {
        List<String> got = lines(fo("aaaa bbbb cccc dddd /Registration Number"), false);
        // LB13 forbids a break before the "/", so FOP's only opportunity is after it
        assertEquals("UAX #14 LB13 keeps the space and the slash-led word together",
                "aaaa bbbb cccc dddd /", got.get(0));
    }

    /**
     * Word does not break between a letter and a backslash (nor a plus or a currency
     * sign): FOP's UAX #14 pair table predated Unicode 9.0's LB24, so it did until
     * fop/CR-070. Measured on a 311-page corpus document whose category column holds
     * {@code Quejas\Clientes\Minoristas}: Word's line holds it whole, ours broke it
     * before each backslash (17.2.0).
     */
    @Test
    public void noBreakBeforeABackslash() throws Exception {
        // "aaaa bbbb cccc" = 14 chars; the 26-character token cannot follow it and goes whole to line 2
        List<String> got = lines(fo("aaaa bbbb cccc Quejas\\Clientes\\Minoristas end"), true);
        assertEquals("aaaa bbbb cccc", got.get(0));
        assertEquals("Quejas\\Clientes\\Minoristas", got.get(1));
        for (String l : got) {
            assertFalse(l, l.startsWith("\\"));
        }
    }

    /** FOP's own layout keeps the token whole too since fop/CR-070: the pair table holds
     *  UAX #14's LB24, AL x PR an indirect break. Until then it broke before each backslash. */
    @Test
    public void fopItselfKeepsALetterWithABackslash() throws Exception {
        List<String> got = lines(fo("aaaa bbbb cccc Quejas\\Clientes\\Minoristas end"), false);
        for (String l : got) {
            assertFalse("FOP (UAX #14 LB24 since Unicode 9.0) keeps a letter with a backslash", l.startsWith("\\"));
        }
    }

    @Test
    public void slashJoinedWordsStayTogether() throws Exception {
        // "aaaa bbbb cccc dddd eeee" = 24 chars; "OpenOffice/jodconverter" (23) must go whole to line 2
        List<String> got = lines(fo("aaaa bbbb cccc dddd eeee OpenOffice/jodconverter can"), true);
        assertEquals("aaaa bbbb cccc dddd eeee", got.get(0));
        assertEquals("OpenOffice/jodconverter can", got.get(1));
    }
}
