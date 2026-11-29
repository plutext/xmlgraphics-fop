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
 * Apache FOP 2.12: a Word-mode leader whose area is replaced keeps its adjusting info (fop/CR-058). See README.md,
 * "Changes from Apache FOP 2.11". */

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
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * A tab whose stop has a leader FOP does not build itself - an underscore, a hyphen or a middle dot - on a justified
 * line.
 *
 * <p>docx4j writes a tab as an {@code fo:leader} before it knows which stop the tab will reach, so the leader the stop
 * asks for is settled in the line manager, and where FOP's own pattern is not that leader
 * ({@code WordLeaders.setLeaderPattern}) the area is replaced by a run of the character. The replacement had no
 * adjusting info, which FOP's own area took when the leader's elements were made; on a line that is justified,
 * {@code LineArea.finish} applies the line's variation factor to every area on it, and {@code FilledArea}, alone among
 * the areas, does not check for none. So the document was lost with a {@code NullPointerException} (docx4j CR-089
 * round 3, class W: two corpus documents, a form's underscore stops reached by {@code leader-pattern="rule"} tabs in
 * justified paragraphs). fop/CR-058.</p>
 */
public class ReplacedLeaderJustifiedTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = WordLayoutElementMapping.URI;

    /** A tab as docx4j writes it: a rule leader, its length the line manager's. */
    private static final String TAB = "<fo:leader docx4j:tab=\"1\" leader-length=\"0pt\" leader-pattern=\"rule\""
            + " leader-alignment=\"reference-area\"/>";

    /** 12pt Courier is 7.2pt per glyph; the region is 400pt wide, the stop at 144pt (2880 twips). */
    private static String fo(String textAlign, String leader) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:docx4j=\"" + NS + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"400pt\""
                + " page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\""
                + " text-align=\"" + textAlign + "\""
                + " docx4j:tabs=\"2880:left:" + leader + "\" docx4j:tab-default=\"720\" docx4j:tab-ind=\"0:0:.\">"
                + "Name:" + TAB + "aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj kkkk llll mmmm"
                + "</fo:block>"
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

    /** The text of each line, its words and spaces in order. */
    private static String[] lines(Document doc) {
        NodeList las = doc.getElementsByTagName("lineArea");
        String[] lines = new String[las.getLength()];
        for (int i = 0; i < las.getLength(); i++) {
            StringBuilder b = new StringBuilder();
            text((Element) las.item(i), b);
            lines[i] = b.toString();
        }
        return lines;
    }

    private static void text(Element el, StringBuilder b) {
        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (!(n instanceof Element)) {
                continue;
            }
            Element c = (Element) n;
            if ("word".equals(c.getLocalName()) || "space".equals(c.getLocalName())) {
                b.append(c.getTextContent());
            } else {
                text(c, b);
            }
        }
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }

    /** The paragraph lays out, and its first line - justified, the tab on it - carries the underscores. */
    @Test
    public void anUnderscoreLeaderOnAJustifiedLine() throws Exception {
        String[] lines = lines(area(fo("justify", "underscore")));
        assertTrue("expected the paragraph to wrap: " + lines.length, lines.length > 1);
        assertTrue("the underscore leader is not on the first line: " + lines[0], lines[0].contains("____"));
        assertTrue("the first line lost its words: " + lines[0], lines[0].startsWith("Name:")
                && lines[0].contains("aaaa"));
    }

    /** A hyphen leader is replaced the same way. */
    @Test
    public void aHyphenLeaderOnAJustifiedLine() throws Exception {
        String[] lines = lines(area(fo("justify", "hyphen")));
        assertTrue("the hyphen leader is not on the first line: " + lines[0], lines[0].contains("----"));
    }

    /** The replaced leader is as wide justified as start-aligned: the tab's width is its stop's, and the line's
     *  stretch goes to its spaces. */
    @Test
    public void theLeaderKeepsItsWidthWhenJustified() throws Exception {
        String justified = lines(area(fo("justify", "underscore")))[0];
        String start = lines(area(fo("start", "underscore")))[0];
        assertEquals("the leader's run changed under justification: " + justified + " against " + start,
                count(start, '_'), count(justified, '_'));
    }
}
