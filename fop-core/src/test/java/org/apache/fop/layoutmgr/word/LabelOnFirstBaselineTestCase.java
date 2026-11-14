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
 * Apache FOP 2.12: a list label on its paragraph's first baseline (fop/CR-044). See README.md, "Changes from Apache
 * FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * Word puts a list's number on its paragraph's first baseline; where the body's first line is taller above than the
 * label's (a taller run, an inline object), Word mode's label is moved down to it (fop/CR-044, Enterprise CR-001 item
 * 72). Courier 12pt, the label's and the body's blocks declaring a 14pt Word box with the baseline at 11pt.
 */
public class LabelOnFirstBaselineTestCase {

    private static final String NS = "xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\"";
    private static final String WORD = "docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" docx4j:line-rule=\"auto\" "
            + "line-height=\"14pt\"";

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String fo(String body) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"300pt\" "
                + "page-height=\"400pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\" font-family=\"Courier\" font-size=\"12pt\">"
                + "<fo:list-block provisional-distance-between-starts=\"24pt\"><fo:list-item>"
                + "<fo:list-item-label end-indent=\"label-end()\"><fo:block " + WORD + ">1.</fo:block>"
                + "</fo:list-item-label><fo:list-item-body start-indent=\"body-start()\"><fo:block " + WORD
                + " docx4j:label-ascent=\"11pt\">" + body + "</fo:block></fo:list-item-body></fo:list-item>"
                + "</fo:list-block></fo:flow></fo:page-sequence></fo:root>";
    }

    private static Document areaTree(String fo) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** The list item's label block and body block, the item's first two block children. */
    private static Element[] labelAndBody(Document doc) {
        Element label = null;
        Element body = null;
        for (Node n = doc.getElementsByTagName("lineArea").item(0); n != null; n = n.getParentNode()) {
            if (n instanceof Element && "block".equals(n.getNodeName()) && n.getParentNode() != null) {
                Node parent = n.getParentNode();
                Element first = null;
                Element second = null;
                for (Node c = parent.getFirstChild(); c != null; c = c.getNextSibling()) {
                    if (c instanceof Element && "block".equals(c.getNodeName())) {
                        if (first == null) {
                            first = (Element) c;
                        } else if (second == null) {
                            second = (Element) c;
                        }
                    }
                }
                if (second != null) {
                    label = first;
                    body = second;
                    break;
                }
            }
        }
        return new Element[] {label, body};
    }

    /** A block's first text's baseline from the item's top: its top-offset, then down to its first line's text. */
    private static int baseline(Element block) {
        int top = block.hasAttribute("top-offset") ? Integer.parseInt(block.getAttribute("top-offset")) : 0;
        Element line = (Element) block.getElementsByTagName("lineArea").item(0);
        return top + textBaseline(line, 0);
    }

    private static int textBaseline(Element e, int offset) {
        for (Node c = e.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (!(c instanceof Element)) {
                continue;
            }
            Element el = (Element) c;
            int off = el.hasAttribute("offset") ? Integer.parseInt(el.getAttribute("offset")) : 0;
            if ("text".equals(el.getNodeName()) && el.getTextContent().trim().length() > 0) {
                return offset + off + Integer.parseInt(el.getAttribute("baseline"));
            } else if ("inlineparent".equals(el.getNodeName())) {
                int found = textBaseline(el, offset + off);
                if (found >= 0) {
                    return found;
                }
            }
        }
        return -1;
    }

    /** A plain item: the label and the body on one baseline, the label not moved. */
    @Test
    public void aPlainItemIsNotMoved() throws Exception {
        Element[] lb = labelAndBody(areaTree(fo("<fo:inline>plain text</fo:inline>")));
        assertEquals(baseline(lb[0]), baseline(lb[1]));
        assertTrue(!lb[0].hasAttribute("top-offset"));
    }

    /** A taller run on the first line (fop/CR-044: corpus 194, 3115): the label moves down to its baseline. */
    @Test
    public void aTallerRunBringsTheLabelDown() throws Exception {
        Element[] lb = labelAndBody(areaTree(fo("<fo:inline>plain</fo:inline> <fo:inline font-size=\"20pt\" "
                + "line-height=\"24pt\">TALL</fo:inline> <fo:inline>text</fo:inline>")));
        int label = baseline(lb[0]);
        int body = baseline(lb[1]);
        assertTrue("the body's first baseline is lower: " + body, body > 11000 + 1000);
        assertEquals(body, label);
    }

    /** An inline object on the first line (corpus 13383's pictogram, 6541, 3630): the label moves down to it. */
    @Test
    public void anInlineObjectBringsTheLabelDown() throws Exception {
        Element[] lb = labelAndBody(areaTree(fo("<fo:inline>see </fo:inline><fo:inline-container width=\"10pt\" "
                + "height=\"30pt\"><fo:block/></fo:inline-container><fo:inline> here</fo:inline>")));
        int label = baseline(lb[0]);
        int body = baseline(lb[1]);
        assertTrue("the body's first baseline is lower: " + body, body > 11000 + 1000);
        assertEquals(body, label);
    }
}
