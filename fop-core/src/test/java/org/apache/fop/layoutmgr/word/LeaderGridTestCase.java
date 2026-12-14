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
 * Apache FOP 2.12: hook leader-grid's tests (fop/CR-089). See README.md, "Changes from Apache FOP 2.11". */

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
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * Hook leader-grid (fop/CR-089): {@code docx4j:leader-grid} on fo:root names the grid a leader's characters step on.
 *
 * <p>Word for Windows steps a leader's characters by their advance at their size on the device's dots, both rounded
 * half up, and opens the run on a whole multiple of that step from the page's left edge (docx4j-76's round dpiaudit,
 * da02, at 300 and 600 dpi). Word for Mac has no grid: the step is the advance at the stated size, the run opened on a
 * whole multiple of it from the page's left edge. Without the attribute the step is the advance at the stated size on
 * Word's 1/300 inch, as before.</p>
 *
 * <p>Courier's advance is 0.6 of its size. At 7pt it is 4.2: on 1/300 inch 17.5 units, rounded half up to 18, 4.32;
 * on the dots of a 300 dpi device the size is first 7/0.24 = 29.2 units, 6.96, so the advance 4.176, 17.4 units,
 * 4.08. At 7.1pt the advance is 4.26; at 600 dpi the size is 59.2 units, 7.08, the advance 4.248, 35.4 units, 4.20;
 * with no grid it stays 4.26.</p>
 */
public class LeaderGridTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = WordLayoutElementMapping.URI;

    private static String dotTab(String size) {
        return "<fo:leader docx4j:tab=\"1\" font-size=\"" + size + "\" leader-length=\"0pt\" leader-pattern=\"dots\"/>";
    }

    /** A table-of-contents entry's stretching leader at Courier 11pt (TabStopTestCase's). */
    private static final String TOC_LEADER_11 =
            "<fo:leader docx4j:toc-leader=\"dot\" font-size=\"11pt\" leader-pattern=\"dots\""
            + " leader-length.minimum=\"12pt\" leader-length.optimum=\"40pt\""
            + " leader-length.maximum=\"100%\"/>";

    /** @param grid docx4j:leader-grid on fo:root, or null for none */
    private static String fo(String grid, String tabs, String blockAttrs, String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:docx4j=\"" + NS + "\""
                + (grid == null ? "" : " docx4j:leader-grid=\"" + grid + "\"") + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"400pt\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\""
                + " docx4j:tabs=\"" + tabs + "\" docx4j:tab-default=\"720\" docx4j:tab-ind=\"0:0:.\""
                + (blockAttrs == null ? "" : " " + blockAttrs) + ">" + content + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static String tabFo(String grid, String size) {
        return fo(grid, "4000:right:dot", null, "abc" + dotTab(size) + "wxyz");
    }

    private static String tocFo(String grid) {
        return fo(grid, "", "text-align=\"justify\" text-align-last=\"justify\"", "abc" + TOC_LEADER_11 + "9");
    }

    @Test
    public void withoutTheAttributeTheStepIsOnWordsInchGridFromTheStatedSize() throws Exception {
        assertEquals(at(4.32), dotUnitWidths(tabFo(null, "7pt")));
        assertEquals(at(4.32), dotUnitWidths(tabFo(null, "7.1pt")));
    }

    @Test
    public void onA300DpiDeviceTheSizeIsOnTheDotsFirst() throws Exception {
        assertEquals(at(4.08), dotUnitWidths(tabFo("0.24pt", "7pt")));
        assertEquals(at(4.08), dotUnitWidths(tabFo("0.24", "7pt")));
    }

    @Test
    public void onA600DpiDeviceTheStepIsOnItsDots() throws Exception {
        assertEquals(at(4.2), dotUnitWidths(tabFo("0.12pt", "7.1pt")));
    }

    @Test
    public void withNoGridTheStepIsTheAdvance() throws Exception {
        assertEquals(at(4.26), dotUnitWidths(tabFo("none", "7.1pt")));
        assertEquals(at(4.2), dotUnitWidths(tabFo("none", "7pt")));
    }

    @Test
    public void anUnreadableValueIsWordsInchGrid() throws Exception {
        assertEquals(at(4.32), dotUnitWidths(tabFo("dots", "7pt")));
        assertEquals(at(4.32), dotUnitWidths(tabFo("0pt", "7pt")));
    }

    /**
     * A tab's run opens on a whole multiple of its step from the page's left edge. "abc" at Courier 12 ends at 21.6;
     * Courier 11's dots step 6.72 on Word's inch grid, so the run opens at 26.88, a blank of 5.28; with no grid they
     * step 6.6 and the run opens at 26.4, a blank of 4.8.
     */
    @Test
    public void aTabsRunOpensOnAMultipleOfItsStep() throws Exception {
        assertEquals(at(26.88 - 21.6), leaderPhases(tabFo(null, "11pt")));
        assertEquals(at(26.88 - 21.6), leaderPhases(tabFo("0.24pt", "11pt")));
        assertEquals(at(26.4 - 21.6), leaderPhases(tabFo("none", "11pt")));
    }

    /** And a table-of-contents entry's stretching leader the same, in its own pass from the line. */
    @Test
    public void aTocLeadersRunOpensOnAMultipleOfItsStep() throws Exception {
        assertEquals(at(6.72), dotUnitWidths(tocFo(null)));
        assertEquals(at(26.88 - 21.6), leaderPhases(tocFo(null)));
        assertEquals(at(6.6), dotUnitWidths(tocFo("none")));
        assertEquals(at(26.4 - 21.6), leaderPhases(tocFo("none")));
    }

    /** FOP's area tree for this FO, with the Word layout managers in place. */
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

    /** The step each dot leader repeats on, in points, once per leader (TabStopTestCase's reader). */
    private static List<Double> dotUnitWidths(String fo) throws Exception {
        List<Double> out = new ArrayList<>();
        NodeList parents = area(fo).getElementsByTagName("inlineparent");
        for (int i = 0; i < parents.getLength(); i++) {
            Element parent = (Element) parents.item(i);
            if (parent.getElementsByTagName("inlineparent").getLength() > 0) {
                continue;
            }
            NodeList texts = parent.getElementsByTagName("text");
            for (int j = 0; j < texts.getLength(); j++) {
                Element text = (Element) texts.item(j);
                if (!".".equals(text.getTextContent())) {
                    continue;
                }
                Double w = round(ipd(text, "ipd"));
                if (!out.contains(w)) {
                    out.add(w);
                }
            }
        }
        return out;
    }

    /** The blank each dot leader opens with, in points (TabStopTestCase's reader). */
    private static List<Double> leaderPhases(String fo) throws Exception {
        List<Double> out = new ArrayList<>();
        NodeList parents = area(fo).getElementsByTagName("inlineparent");
        for (int i = 0; i < parents.getLength(); i++) {
            List<Element> kids = childElements((Element) parents.item(i));
            if (kids.isEmpty()) {
                continue;
            }
            Element first = kids.get(0);
            boolean blank = "space".equals(first.getLocalName())
                    || ("text".equals(first.getLocalName()) && isTabSpace(first));
            if (!blank || kids.size() < 2 || !"inlineparent".equals(kids.get(1).getLocalName())) {
                continue;
            }
            double phase = round(ipd(first, "ipd"));
            if (phase > 0) {
                out.add(phase);
            }
        }
        return out;
    }

    private static boolean isTabSpace(Element text) {
        String t = text.getTextContent();
        return t != null && t.length() > 0 && t.trim().isEmpty();
    }

    private static List<Element> childElements(Element el) {
        List<Element> out = new ArrayList<>();
        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element) {
                out.add((Element) children.item(i));
            }
        }
        return out;
    }

    private static double ipd(Element el, String attr) {
        String v = el.getAttribute(attr);
        return v.length() == 0 ? 0 : Double.parseDouble(v) / 1000.0;
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private static List<Double> at(double... xs) {
        List<Double> out = new ArrayList<>();
        for (double x : xs) {
            out.add(round(x));
        }
        return out;
    }
}
