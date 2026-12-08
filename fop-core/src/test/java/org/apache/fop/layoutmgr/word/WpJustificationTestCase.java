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
 * Apache FOP 2.12: hook wp-justification, Word's WordPerfect justification in Word mode (fop/CR-071, Enterprise
 * CR-001 §6.6 item 104). See README.md, "Changes from Apache FOP 2.11". */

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
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;

/**
 * WordPerfect justification (hook wp-justification, fop/CR-071, Enterprise CR-001 &#xa7;6.6 item 104): for a
 * document with {@code w:compat/w:wpJustification} below compatibility mode 15, Word keeps a justified line's next
 * word wherever the line's natural width with it exceeds the width available by at most an allowance (between 18.22
 * and 19.83pt on a 468pt measure, docx4j-76's probes wp-justification-*), and squeezes the line: its spaces by up to a
 * quarter of a space, its letters the rest.
 *
 * <p>Courier 12pt is 7.2pt a character, spaces too, so the 216pt page holds 30. "aaaa bbbb cccc dddd eeee ffff" is 29
 * characters; with " gg" it is 32, 14.4pt over, within an allowance of 18.72pt; with " ggg" 33, 21.6pt over. Its six
 * spaces are 43.2pt, a quarter of them 10.8pt, so the letters give up 3.6pt.</p>
 */
public class WpJustificationTestCase {

    private static final String LINE = "aaaa bbbb cccc dddd eeee ffff";

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** The page, 216pt wide, holding one block of {@code text}; {@code wp} the allowance written, or null. */
    private static String fo(String wp, String align, String text) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:docx4j=\"http://docx4j.org/fop/word-layout\" docx4j:space-shrink=\"0\""
                + (wp == null ? "" : " docx4j:wp-justification=\"" + wp + "\"") + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"216pt\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\" text-align=\"" + align
                + "\">" + text + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** A Word-mode render's area tree, and its count of lineOverflows events. */
    private static final class Render {
        private final Document areaTree;
        private final int overflows;

        private Render(Document areaTree, int overflows) {
            this.areaTree = areaTree;
            this.overflows = overflows;
        }
    }

    private static Render render(String fo) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        final int[] overflows = {0};
        ua.getEventBroadcaster().addEventListener(new EventListener() {
            public void processEvent(Event event) {
                if (event.getEventKey().equals("lineOverflows")) {
                    overflows[0]++;
                }
            }
        });
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return new Render(dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray())),
                overflows[0]);
    }

    /** The lines of an area tree, words joined by single spaces. */
    private static List<String> lines(Render r) {
        List<String> lines = new ArrayList<>();
        NodeList las = r.areaTree.getElementsByTagName("lineArea");
        for (int i = 0; i < las.getLength(); i++) {
            StringBuilder sb = new StringBuilder();
            collectWords((Element) las.item(i), sb);
            lines.add(sb.toString().trim().replaceAll(" +", " "));
        }
        return lines;
    }

    private static List<String> lines(String wp, String align, String text) throws Exception {
        return lines(render(fo(wp, align, text)));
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

    /** The first line's text areas. */
    private static List<Element> firstLineTexts(Render r) {
        Element line = (Element) r.areaTree.getElementsByTagName("lineArea").item(0);
        NodeList texts = line.getElementsByTagName("text");
        List<Element> out = new ArrayList<>();
        for (int i = 0; i < texts.getLength(); i++) {
            out.add((Element) texts.item(i));
        }
        return out;
    }

    private static int intAttribute(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    /** Within the allowance the next word stays: "gg" is 14.4pt over, the allowance 18.72pt. Was "gg hhhh" on the
     *  next line, as it still is without the attribute (docx4j:space-shrink="0", Word's rule below mode 15). */
    @Test
    public void theNextWordStaysWithinTheAllowance() throws Exception {
        assertEquals(Arrays.asList(LINE + " gg", "hhhh"), lines("18.72pt", "justify", LINE + " gg hhhh"));
        assertEquals(Arrays.asList(LINE, "gg hhhh"), lines(null, "justify", LINE + " gg hhhh"));
        assertEquals("0.26in is 18.72pt", Arrays.asList(LINE + " gg", "hhhh"),
                lines("0.26in", "justify", LINE + " gg hhhh"));
    }

    /** Past the allowance it goes down: "ggg" is 21.6pt over. */
    @Test
    public void theNextWordGoesDownPastTheAllowance() throws Exception {
        assertEquals(Arrays.asList(LINE, "ggg hhhh"), lines("18.72pt", "justify", LINE + " ggg hhhh"));
    }

    /** A percentage is of the line's width: 8% of 216pt is 17.28pt, which holds "gg", and 6% 12.96pt, which does
     *  not. */
    @Test
    public void aPercentageIsOfTheLinesWidth() throws Exception {
        assertEquals(Arrays.asList(LINE + " gg", "hhhh"), lines("8%", "justify", LINE + " gg hhhh"));
        assertEquals(Arrays.asList(LINE, "gg hhhh"), lines("6%", "justify", LINE + " gg hhhh"));
    }

    /** Only a justified paragraph: a ragged one breaks as before. */
    @Test
    public void aRaggedParagraphIsNotSqueezed() throws Exception {
        assertEquals(Arrays.asList(LINE, "gg hhhh"), lines("18.72pt", "start", LINE + " gg hhhh"));
    }

    /** No allowance, an allowance of 0, or one that does not parse: off. */
    @Test
    public void zeroOrUnreadableIsOff() throws Exception {
        assertEquals(Arrays.asList(LINE, "gg hhhh"), lines("0", "justify", LINE + " gg hhhh"));
        assertEquals(Arrays.asList(LINE, "gg hhhh"), lines("wide", "justify", LINE + " gg hhhh"));
    }

    /**
     * The squeezed line is drawn within the page, its spaces giving up a quarter of their width at most and its
     * letters the rest, as negative letter spacing; and it reports no overflow.
     */
    @Test
    public void theLineIsSqueezedSpacesFirstThenLetters() throws Exception {
        Render r = render(fo("18.72pt", "justify", LINE + " gg hhhh"));
        assertEquals(0, r.overflows);
        int ipd = 0;
        for (Element text : firstLineTexts(r)) {
            ipd += intAttribute(text, "ipd");
            assertTrue("letter spacing narrowed", intAttribute(text, "tlsadjust") < 0);
            // the renderer draws a space as 7200 + letter adjust + word adjust; at least three quarters of a space
            int space = 7200 + intAttribute(text, "tlsadjust") + intAttribute(text, "twsadjust");
            assertTrue("a space keeps three quarters of its width: " + space, space >= 5400 - 50);
        }
        assertEquals("the line's text fills the page's width", 216000, ipd);
    }

    /** A line within the allowance at its spaces' quarter alone gives nothing from its letters. */
    @Test
    public void aSmallExcessComesFromTheSpacesAlone() throws Exception {
        // "aaaa bbbb cccc dddd eeee ffff g" is 31 characters, 7.2pt over; a quarter of the spaces is 10.8pt
        Render r = render(fo("18.72pt", "justify", LINE + " g hhhh"));
        assertEquals(Arrays.asList(LINE + " g", "hhhh"), lines(r));
        assertEquals(0, r.overflows);
        for (Element text : firstLineTexts(r)) {
            assertEquals(0, intAttribute(text, "tlsadjust"));
        }
    }

    /** The paragraph's last line keeps its word and is squeezed as the others, Word's rule there too (Word's round
     *  gold-w2: 17.87pt kept, 19.88 refused, at 468pt). */
    @Test
    public void theLastLineIsSqueezedToo() throws Exception {
        Render r = render(fo("18.72pt", "justify", LINE + " gg"));
        assertEquals(Arrays.asList(LINE + " gg"), lines(r));
        assertEquals(0, r.overflows);
        int ipd = 0;
        for (Element text : firstLineTexts(r)) {
            ipd += intAttribute(text, "ipd");
        }
        assertEquals(216000, ipd);
    }
}
