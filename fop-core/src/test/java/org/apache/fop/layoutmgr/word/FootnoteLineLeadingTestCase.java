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
 * Apache FOP 2.12: Word mode's leading below a page's last line counted above a footnote area (fop/CR-078, Enterprise
 * CR-001 §6.6 item 111). See README.md, "Changes from Apache FOP 2.11". */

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
 * Word mode's leading below a page's last line, counted above a footnote area (fop/CR-078, Enterprise CR-001
 * &#xa7;6.6 item 111). Word's round gold-f4: at double spacing Word keeps a page's last body line above its footnotes
 * only when the line's whole height fits, the space double spacing adds below the text included; at a page's foot
 * with no footnote that space may hang below the margin. Word mode keeps it behind the break, a {@link LeadingGlue},
 * which drops at any page break. Word's round gold-w18: so from compatibility mode 15 only; below it Word fits the line
 * by its text. docx4j marks a mode 15 document with {@code docx4j:footnote-line-leading="true"} on fo:root.
 */
public class FootnoteLineLeadingTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** Times 12pt double spaced, as docx4j writes w:spacing line="480" auto: a 13.8pt text box on a 27.6pt pitch. */
    private static final String DOUBLE = "docx4j:line-box=\"13.8pt\" docx4j:baseline=\"10.8pt\""
            + " docx4j:line-rule=\"auto\" line-height=\"27.6pt\"";

    private static final String NOTE = "<fo:footnote><fo:inline>1</fo:inline><fo:footnote-body><fo:block"
            + " docx4j:line-box=\"11.5pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"auto\" line-height=\"11.5pt\""
            + " font-size=\"10pt\">1 The note.</fo:block></fo:footnote-body></fo:footnote>";

    /**
     * @param bodyHeight the body's height in points
     * @param note whether the first line cites a note
     * @param oneParagraph the lines as one paragraph's, else each a paragraph of its own (gold-f4's shape)
     */
    private static Document layout(double bodyHeight, boolean note, boolean oneParagraph) throws Exception {
        return layout(bodyHeight, note, oneParagraph, true);
    }

    /** @param mode15 whether fo:root carries docx4j:footnote-line-leading="true", as docx4j writes from mode 15 */
    private static Document layout(double bodyHeight, boolean note, boolean oneParagraph, boolean mode15)
            throws Exception {
        StringBuilder fo = new StringBuilder("<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\""
                + (mode15 ? " docx4j:footnote-line-leading=\"true\"" : "") + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"300pt\""
                + " page-height=\"" + bodyHeight + "pt\" margin=\"0pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"p\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Times\" font-size=\"12pt\">");
        if (oneParagraph) {
            fo.append("<fo:block " + DOUBLE + ">");
            for (int i = 1; i <= 20; i++) {
                fo.append("line" + i + (i == 1 && note ? NOTE : "") + "<fo:block/>");
            }
            fo.append("</fo:block>");
        } else {
            for (int i = 1; i <= 20; i++) {
                fo.append("<fo:block " + DOUBLE + ">line" + i + (i == 1 && note ? NOTE : "") + "</fo:block>");
            }
        }
        fo.append("</fo:flow></fo:page-sequence></fo:root>");
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.toString().getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** The body lines ("lineN") on the first page. */
    private static List<String> firstPageLines(Document doc) {
        List<String> out = new ArrayList<String>();
        Element page = (Element) doc.getElementsByTagName("pageViewport").item(0);
        NodeList las = page.getElementsByTagName("lineArea");
        for (int i = 0; i < las.getLength(); i++) {
            String text = las.item(i).getTextContent().replaceAll("\\s+", " ").trim();
            if (text.startsWith("line")) {
                out.add(text);
            }
        }
        return out;
    }

    /*
     * A body of 282.5pt holds nine double-spaced lines and a one-line note whole (9 x 27.6 + 11.5 = 259.9pt; ten,
     * 287.5), and ten with the last line's text but not its leading (9 x 27.6 + 13.8 + 11.5 = 273.7pt).
     */

    /** gold-f4's shape, each line a paragraph: the tenth line, whose leading would not fit above the note, moves on. */
    @Test
    public void aLastLineAboveANoteNeedsItsLeadingParagraphs() throws Exception {
        assertEquals(9, firstPageLines(layout(282.5, true, false)).size());
    }

    /** The same with the lines one paragraph's: the leading between lines is behind the break there too. */
    @Test
    public void aLastLineAboveANoteNeedsItsLeadingOneParagraph() throws Exception {
        assertEquals(9, firstPageLines(layout(282.5, true, true)).size());
    }

    /** Without a note the last line's leading may hang below the foot, Word's rule at a plain foot: ten lines. */
    @Test
    public void withoutANoteTheLeadingHangsBelowTheFoot() throws Exception {
        assertEquals(10, firstPageLines(layout(282.5, false, false)).size());
        assertEquals(10, firstPageLines(layout(282.5, false, true)).size());
    }

    /** Below mode 15, no attribute: Word fits the last line above the note by its text (gold-w18), ten lines. */
    @Test
    public void belowMode15TheLastLineFitsByItsText() throws Exception {
        assertEquals(10, firstPageLines(layout(282.5, true, false, false)).size());
        assertEquals(10, firstPageLines(layout(282.5, true, true, false)).size());
    }

    /** A body of 290pt holds ten lines whole above the note (287.5pt): the tenth stays. */
    @Test
    public void aLastLineWhoseLeadingFitsStays() throws Exception {
        assertEquals(10, firstPageLines(layout(290, true, false)).size());
    }
}
