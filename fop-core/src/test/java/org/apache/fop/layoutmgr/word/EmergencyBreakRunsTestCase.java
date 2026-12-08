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
 * Apache FOP 2.12: Word mode's emergency break at a run boundary and at a measure of zero or less (fop/CR-073,
 * Enterprise CR-001 §6.6 items 106 and 107). See README.md, "Changes from Apache FOP 2.11". */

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
 * Word mode's emergency break, Word's last resort for a word too long for any line, breaks where Word does (fop/CR-073,
 * Enterprise CR-001 &#xa7;6.6 items 106 and 107; docx4j-76's probes cell-emergency-break-runs and
 * cell-indent-exceeds-width, Word's round gold-w2):
 * <ul>
 * <li>at a run boundary as anywhere: a word of two runs ("L" + "imitations") in a column no glyph fits is set one
 * glyph a line, where the glyphs either side of the boundary shared a line ("Li");</li>
 * <li>where the measure is zero or less (an indent past the cell): one glyph a line at the indent, the space after a
 * word kept on its last glyph's line, where every word was set whole past the measure.</li>
 * </ul>
 * Helvetica 11pt; a 2pt column holds no glyph.
 */
public class EmergencyBreakRunsTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** A one-column table {@code width} wide, its cell's block with {@code blockAttrs} holding {@code text}. */
    private static String cellFo(String width, String blockAttrs, String text) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"400pt\""
                + " page-height=\"600pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Helvetica\" font-size=\"11pt\">"
                + "<fo:table table-layout=\"fixed\" width=\"" + width + "\"><fo:table-column column-width=\"" + width
                + "\"/><fo:table-body><fo:table-row><fo:table-cell padding=\"0pt\"><fo:block " + blockAttrs + ">"
                + text + "</fo:block></fo:table-cell></fo:table-row></fo:table-body></fo:table>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** Each line's words, Word mode, a space written "_". */
    private static List<String> lines(String fo) throws Exception {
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
        List<String> lines = new ArrayList<>();
        NodeList las = doc.getElementsByTagName("lineArea");
        for (int i = 0; i < las.getLength(); i++) {
            StringBuilder sb = new StringBuilder();
            collect((Element) las.item(i), sb);
            lines.add(sb.toString());
        }
        return lines;
    }

    private static void collect(Element el, StringBuilder sb) {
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
                sb.append('_');
            } else {
                collect(c, sb);
            }
        }
    }

    private static List<String> glyphs(String s) {
        List<String> out = new ArrayList<>();
        for (char c : s.toCharArray()) {
            if (c != ' ') {
                out.add(String.valueOf(c));
            }
        }
        return out;
    }

    /** One run: one glyph a line, as before. */
    @Test
    public void oneRunIsOneGlyphALine() throws Exception {
        assertEquals(glyphs("Limitations"), lines(cellFo("2pt", "", "Limitations")));
    }

    /** Two runs: was "Li", then one a line (item 106). */
    @Test
    public void aRunBoundaryIsABreakToo() throws Exception {
        assertEquals(glyphs("Limitations"),
                lines(cellFo("2pt", "", "<fo:inline>L</fo:inline><fo:inline>imitations</fo:inline>")));
        assertEquals(glyphs("Limitations"),
                lines(cellFo("2pt", "", "<fo:inline>Lim</fo:inline><fo:inline color=\"red\">itations</fo:inline>")));
    }

    /** An indent past the cell: one glyph a line, no line for the space between words (item 107). Was "text" /
     *  "text", whole, past the measure. */
    @Test
    public void noMeasureIsOneGlyphALine() throws Exception {
        assertEquals(glyphs("texttext"), lines(cellFo("140pt", "start-indent=\"145pt\"", "text text")));
        assertEquals(glyphs("atextoffivewords"),
                lines(cellFo("140pt", "start-indent=\"145pt\"", "a text of five words")));
    }

    /** Not beside a field: a page number and the run after it keep together, as a page-number citation is measured
     *  with a placeholder until resolved (corpus 3765's "1/2", broken "1" / "/2" before this exception). */
    @Test
    public void aFieldAndItsTextKeepTogether() throws Exception {
        List<String> got = lines(cellFo("2pt", "", "<fo:page-number/><fo:inline>ab</fo:inline>"));
        assertEquals(Arrays.asList("1a", "b"), got);
    }

    /** Not in a list item: a label of no width keeps its number whole, as Word sets it (corpus 6116's "e)"). */
    @Test
    public void aListLabelOfNoWidthIsNotBroken() throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"400pt\""
                + " page-height=\"600pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Helvetica\" font-size=\"11pt\">"
                + "<fo:list-block provisional-distance-between-starts=\"0pt\" provisional-label-separation=\"0pt\">"
                + "<fo:list-item><fo:list-item-label end-indent=\"label-end()\"><fo:block>e)</fo:block>"
                + "</fo:list-item-label><fo:list-item-body start-indent=\"body-start()\"><fo:block>text</fo:block>"
                + "</fo:list-item-body></fo:list-item></fo:list-block></fo:flow></fo:page-sequence></fo:root>";
        assertEquals(Arrays.asList("e)", "text"), lines(fo));
    }

    /** With a little measure left the rule was already Word's, and a word that fits is not broken. */
    @Test
    public void aMeasureLeftIsAsBefore() throws Exception {
        assertEquals(glyphs("texttext"), lines(cellFo("140pt", "start-indent=\"135pt\"", "text text")));
        assertEquals(Arrays.asList("text_text"), lines(cellFo("140pt", "", "text text")));
    }
}
