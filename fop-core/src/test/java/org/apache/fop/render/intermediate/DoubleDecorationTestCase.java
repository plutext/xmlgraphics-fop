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
 * Apache FOP 2.12: docx4j:text-decoration-style="double", Word's double underline and line-through (fop/CR-088). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * fop/CR-088: an inline with {@code docx4j:text-decoration-style="double"} has its underline and line-through drawn as
 * Word draws moved text (docx4j CR-100 §3.9): the strike as two rules of the single strike's thickness on either side
 * of its band, the underline as two rules of half the single underline's thickness centred on it, 2.5 thicknesses
 * apart top to top. The pair keeps to the single rule FOP draws.
 */
public class DoubleDecorationTestCase {

    private static String fo(String decoration, String style) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:docx4j=\""
                + WordLayoutElementMapping.URI + "\"><fo:layout-master-set><fo:simple-page-master master-name=\"m\" "
                + "page-width=\"200pt\" page-height=\"100pt\" margin=\"10pt\"><fo:region-body/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block font-family=\"Helvetica\" font-size=\"12pt\">"
                + "<fo:inline text-decoration=\"" + decoration + "\" color=\"#2C6234\" " + style + ">moved</fo:inline>"
                + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    /** The filled rectangles of the intermediate format's page: each {y, height, width}, millipoints. */
    private static List<int[]> rects(String fo) throws Exception {
        FopFactory factory = new FopFactoryBuilder(new File(".").toURI()).build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_IF, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        NodeList rs = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()))
                .getElementsByTagNameNS("*", "rect");
        List<int[]> list = new ArrayList<int[]>();
        for (int i = 0; i < rs.getLength(); i++) {
            Element r = (Element) rs.item(i);
            list.add(new int[] {Integer.parseInt(r.getAttribute("y")), Integer.parseInt(r.getAttribute("height")),
                    Integer.parseInt(r.getAttribute("width"))});
        }
        return list;
    }

    private static final String DOUBLE = "docx4j:text-decoration-style=\"double\"";

    @Test
    public void aDoubleStrikeIsTwoRulesEitherSideOfTheSingle() throws Exception {
        int[] single = rects(fo("line-through", "")).get(0);
        List<int[]> pair = rects(fo("line-through", DOUBLE));
        assertEquals(2, pair.size());
        int h = single[1];
        // each the single's thickness, the gap between them the single's band
        assertEquals(single[0] - h, pair.get(0)[0], 1);
        assertEquals(h, pair.get(0)[1], 1);
        assertEquals(single[0] + h, pair.get(1)[0], 1);
        assertEquals(h, pair.get(1)[1], 1);
        assertEquals(single[2], pair.get(0)[2]);
    }

    @Test
    public void aDoubleUnderlineIsTwoHalfRulesCentredOnTheSingle() throws Exception {
        int[] single = rects(fo("underline", "")).get(0);
        List<int[]> pair = rects(fo("underline", DOUBLE));
        assertEquals(2, pair.size());
        int t = single[1];
        // half the thickness each, centred on the single, 2.5 thicknesses apart top to top
        assertEquals(t / 2.0, pair.get(0)[1], 1);
        assertEquals(t / 2.0, pair.get(1)[1], 1);
        assertEquals(2.5 * t, pair.get(1)[0] - pair.get(0)[0], 1);
        assertEquals(single[0] + t / 2.0, (pair.get(0)[0] + pair.get(1)[0] + pair.get(1)[1]) / 2.0, 1);
    }

    @Test
    public void bothDecorationsAreDrawnDouble() throws Exception {
        assertEquals(4, rects(fo("underline line-through", DOUBLE)).size());
    }

    @Test
    public void anotherStyleIsTheSingleRule() throws Exception {
        assertEquals(1, rects(fo("underline", "docx4j:text-decoration-style=\"single\"")).size());
        assertEquals(1, rects(fo("underline", "")).size());
    }

    @Test
    public void theInnermostInlineDecides() throws Exception {
        String fo = fo("underline", DOUBLE).replace(">moved</fo:inline>",
                "><fo:inline docx4j:text-decoration-style=\"single\">moved</fo:inline></fo:inline>");
        assertEquals(1, rects(fo).size());
    }
}
