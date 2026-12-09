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
 * Apache FOP 2.12: a line broken at the space between a quotation mark and an opening bracket, as Word breaks it
 * (fop/CR-076, Enterprise CR-001 §6.6 item 109). See README.md, "Changes from Apache FOP 2.11". */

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
 * A line breaks at the space between a quotation mark and an opening bracket, whatever the mark's direction, as Word
 * breaks it, where FOP's pair table, with UAX #14's LB15 as it stood before Unicode 15.1, kept the mark, the space and
 * the bracket together (fop/CR-076, Enterprise CR-001 &#xa7;6.6 item 109).
 *
 * <p>Word (ndb 547e741fe3, mode 15, Times New Roman 12): "...and his or her family\u201D / (p. 133)" and
 * "child!\u201D / (M12-6)", the line to the quotation mark short of the measure by 9pt and 19pt. Word's round
 * gold-f4 (docx4j-76, 2026-12-09), each shape at eight widths: line 1 ends at the quotation mark for a final mark, a
 * straight one, an initial one after a letter, and an initial one after a space (\u201C and \u00AB), where Unicode
 * 15.1's LB15a would keep the space.</p>
 *
 * <p>Courier 12pt is 7.2pt a character, so a 100pt cell holds 13.</p>
 */
public class QuoteBeforeBracketTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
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

    /** 547e741fe3's shape: "aaaa bbbbb\u201D" (11 characters) fits the cell and the bracket's word does not; the line
     *  breaks at the space after the quotation mark. Was "aaaa" / "bbbbb\u201D (p." / "133)", the mark, the space and
     *  the bracket one unit. */
    @Test
    public void aFinalQuotationMarkBreaksBeforeTheBracketWordMode() throws Exception {
        assertEquals(Arrays.asList("aaaa bbbbb\u201D", "(p. 133)"),
                lines(cellFo("aaaa bbbbb\u201D (p. 133)", "100pt"), true));
    }

    /** The same in FOP's own layout: the rule is the pair table's, so both modes. */
    @Test
    public void aFinalQuotationMarkBreaksBeforeTheBracketFopMode() throws Exception {
        assertEquals(Arrays.asList("aaaa bbbbb\u201D", "(p. 133)"),
                lines(cellFo("aaaa bbbbb\u201D (p. 133)", "100pt"), false));
    }

    /** A straight quotation mark is neither initial nor final: it breaks there too. */
    @Test
    public void aStraightQuotationMarkBreaksBeforeTheBracket() throws Exception {
        assertEquals(Arrays.asList("aaaa bbbbb\"", "(p. 133)"),
                lines(cellFo("aaaa bbbbb\" (p. 133)", "100pt"), true));
    }

    /** gold-f4's Q3 and Q6: an initial mark after a letter, and a closing guillemet, break there too. */
    @Test
    public void otherMarksAfterALetterBreakBeforeTheBracket() throws Exception {
        assertEquals(Arrays.asList("aaaa bbbbb\u201C", "(p. 133)"),
                lines(cellFo("aaaa bbbbb\u201C (p. 133)", "100pt"), true));
        assertEquals(Arrays.asList("aaaa bbbbb\u00BB", "(p. 133)"),
                lines(cellFo("aaaa bbbbb\u00BB (p. 133)", "100pt"), true));
    }

    /** gold-f4's Q4 and Q5: an initial mark after a space, which opens a quotation, keeps line 1 and the bracket goes
     *  down ("aaaa bbbbb \u201C" fits the cell). Unicode 15.1's LB15a would keep the space; Word breaks it. */
    @Test
    public void anInitialQuotationMarkAfterASpaceBreaksToo() throws Exception {
        assertEquals(Arrays.asList("aaaa bbbbb \u201C", "(p. 1)"),
                lines(cellFo("aaaa bbbbb \u201C (p. 1)", "100pt"), true));
        assertEquals(Arrays.asList("aaaa bbbbb \u00AB", "(p. 1)"),
                lines(cellFo("aaaa bbbbb \u00AB (p. 1)", "100pt"), true));
    }
}
