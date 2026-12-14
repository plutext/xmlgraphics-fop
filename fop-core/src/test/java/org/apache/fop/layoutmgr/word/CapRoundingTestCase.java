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
 * Apache FOP 2.12: a justified line at Word's compression cap within its widths' rounding (fop/CR-090). See
 * README.md, "Changes from Apache FOP 2.11". */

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

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * Word mode takes a justified line whose spaces must shrink by its compression cap (0.25 of their width) to within
 * the rounding of the line's widths: half a millipoint for each character and each space (fop/CR-090). docx4j's
 * widths are Word's at the size rounded to a millipoint each, so a line Word fits at exactly its cap (docx4j-76's
 * ndb dc5d0f4350: 9 dots of a 12-dot space) measured over it here by half a millipoint.
 *
 * <p>Courier 12pt: every character and space 7.2pt. "aaaaa bbbbb ccccc dddddd abc" is 28 of them, 201.6pt, with four
 * spaces of 28.8pt that may give 7.2pt; at a measure of 194.4pt it fits at exactly the cap. Its 24 letters and four
 * spaces allow 14 millipoints more.</p>
 */
public class CapRoundingTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String TEXT = "aaaaa bbbbb ccccc dddddd abc iiiiiiiii jjjjjjjjj kkkkkkkkk";

    private static String fo(String width) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"" + width + "\" "
                + "page-height=\"400pt\" margin=\"0pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"14pt\" text-align=\"justify\">"
                + TEXT + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    /** The first line's text, words joined by single spaces. */
    private static String firstLine(String width) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo(width).getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        StringBuilder sb = new StringBuilder();
        collectWords((Element) doc.getElementsByTagName("lineArea").item(0), sb);
        return sb.toString().trim().replaceAll(" +", " ");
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

    @Test
    public void aLineAtTheCapFits() throws Exception {
        assertEquals("aaaaa bbbbb ccccc dddddd abc", firstLine("194.4pt"));
    }

    @Test
    public void aLineOverTheCapByLessThanItsRoundingFits() throws Exception {
        assertEquals("aaaaa bbbbb ccccc dddddd abc", firstLine("194.399pt"));
        assertEquals("aaaaa bbbbb ccccc dddddd abc", firstLine("194.39pt"));
    }

    @Test
    public void aLineOverTheCapByMoreThanItsRoundingDoesNot() throws Exception {
        assertEquals("aaaaa bbbbb ccccc dddddd", firstLine("194.36pt"));
        assertEquals("aaaaa bbbbb ccccc dddddd", firstLine("194pt"));
    }
}
