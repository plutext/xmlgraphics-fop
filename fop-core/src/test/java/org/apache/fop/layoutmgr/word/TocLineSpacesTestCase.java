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
 * Apache FOP 2.12: a table-of-contents entry's leader takes all of its line's stretch (fop/CR-091). See README.md,
 * "Changes from Apache FOP 2.11". */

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
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * Word mode: a table-of-contents entry's leader takes all of its line's stretch, and the entry's text keeps its width
 * (fop/CR-091).
 *
 * <p>docx4j writes Word's right tab with a leader in such an entry as a stretching leader marked
 * {@code docx4j:toc-leader}, on a line justified by {@code text-align-last}. XSL shares a justified line's stretch
 * among all its glue, so the entry's spaces widened with the leader; Word's tab takes it all. Courier 12: "ab cd" is
 * 36pt wide, and the page number "9" ends the 400pt line at 392.8.</p>
 */
public class TocLineSpacesTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = WordLayoutElementMapping.URI;

    private static final String TOC_LEADER = "<fo:leader docx4j:toc-leader=\"dot\" leader-pattern=\"dots\""
            + " leader-length.minimum=\"0pt\" leader-length.optimum=\"0pt\" leader-length.maximum=\"100%\"/>";

    private static final String PLAIN_LEADER = "<fo:leader leader-pattern=\"dots\""
            + " leader-length.minimum=\"0pt\" leader-length.optimum=\"0pt\" leader-length.maximum=\"100%\"/>";

    private static String fo(String blockAttrs, String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:docx4j=\"" + NS + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"400pt\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\" " + blockAttrs + ">"
                + content + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    private static final String LAST = "text-align-last=\"justify\"";

    /** Each text area of the first line: {its text, x, width}, points. */
    private static List<Object[]> texts(String fo) throws Exception {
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
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        List<Object[]> texts = new ArrayList<Object[]>();
        Element line = (Element) doc.getElementsByTagName("lineArea").item(0);
        walk(line, new double[] {0}, texts);
        return texts;
    }

    private static void walk(Element el, double[] x, List<Object[]> texts) {
        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (!(n instanceof Element)) {
                continue;
            }
            Element c = (Element) n;
            String name = c.getLocalName();
            if ("text".equals(name)) {
                double w = ipd(c);
                if (c.getTextContent().trim().length() > 0) {
                    texts.add(new Object[] {c.getTextContent(), round(x[0]), round(w)});
                }
                x[0] += w;
            } else if ("space".equals(name) || "leader".equals(name)) {
                x[0] += ipd(c);
            } else if ("inlineparent".equals(name) && c.getElementsByTagName("text").getLength() > 0
                    && ".".equals(c.getElementsByTagName("text").item(0).getTextContent())) {
                x[0] += ipd(c);       // a dot leader's run, counted whole
            } else {
                walk(c, x, texts);
            }
        }
    }

    private static double ipd(Element el) {
        String v = el.getAttribute("ipd");
        return v.length() == 0 ? 0 : Double.parseDouble(v) / 1000.0;
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }

    private static Object[] text(List<Object[]> texts, String s) {
        for (Object[] t : texts) {
            if (s.equals(t[0])) {
                return t;
            }
        }
        throw new AssertionError("no text area \"" + s + "\" in " + texts.size());
    }

    @Test
    public void anEntrysTextKeepsItsWidth() throws Exception {
        List<Object[]> texts = texts(fo(LAST, "ab cd" + TOC_LEADER + "9"));
        assertEquals(36.0, (Double) text(texts, "ab cd")[2], 0.001);
        assertEquals(392.8, (Double) text(texts, "9")[1], 0.001);
    }

    @Test
    public void soWhenTheParagraphIsJustifiedToo() throws Exception {
        List<Object[]> texts = texts(fo("text-align=\"justify\" " + LAST, "ab cd" + TOC_LEADER + "9"));
        assertEquals(36.0, (Double) text(texts, "ab cd")[2], 0.001);
        assertEquals(392.8, (Double) text(texts, "9")[1], 0.001);
    }

    @Test
    public void anUnmarkedLeadersLineSharesItsStretchAsXslDoes() throws Exception {
        List<Object[]> texts = texts(fo(LAST, "ab cd" + PLAIN_LEADER + "9"));
        assertTrue("the text widened", (Double) text(texts, "ab cd")[2] > 36.5);
        // FOP shares the stretch in whole millipoints, so its sum can fall a millipoint short
        assertEquals(392.8, (Double) text(texts, "9")[1], 0.01);
    }
}
