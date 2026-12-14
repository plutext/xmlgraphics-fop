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
 * Apache FOP 2.12: hook decoration-rules, underlines and line-throughs drawn from the font as Word draws them
 * (fop/CR-088). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * Hook {@code decoration-rules} (fop/CR-088): with {@code docx4j:decoration-rules="font"} on fo:root an underline's
 * top is the post table's underline position below the baseline and its thickness the post table's, a line-through's
 * top OS/2's strikeout position above it and its thickness OS/2's strikeout size, as Word draws them; on a page with a
 * paint grid the tops on the nearest unit from the baseline and the thicknesses whole units. DejaVu LGC Serif at 12pt:
 * underline position -130/2048 (0.756pt below), thickness 90/2048 (0.528pt); strikeout 530/2048 (3.108pt above),
 * 102/2048 (0.600pt).
 */
public class DecorationRulesTestCase {

    private static File fontFile;

    @BeforeClass
    public static void font() {
        fontFile = new File("test/resources/fonts/ttf/DejaVuLGCSerif.ttf");
        Assume.assumeTrue("DejaVu LGC Serif in fop-core's test resources", fontFile.isFile());
    }

    private static final int UNIT = 240;

    private static String fo(String decoration, String rules, String grid, String style) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:docx4j=\""
                + WordLayoutElementMapping.URI + "\" " + rules + "><fo:layout-master-set><fo:simple-page-master "
                + "master-name=\"m\" page-width=\"200pt\" page-height=\"100pt\" margin=\"10pt\" " + grid + ">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set><fo:page-sequence "
                + "master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\"><fo:block font-family=\"Test Serif\" "
                + "font-size=\"12pt\"><fo:inline text-decoration=\"" + decoration + "\" " + style + ">ruled</fo:inline>"
                + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    private static final String FONT = "docx4j:decoration-rules=\"font\"";
    private static final String GRID = "docx4j:paint-grid=\"0.24pt\"";
    private static final String DOUBLE = "docx4j:text-decoration-style=\"double\"";

    /** {the text's baseline, then each filled rectangle's top and height}, millipoints, in the page's coordinates */
    private static int[] render(String fo) throws Exception {
        File conf = File.createTempFile("fop", ".xml");
        conf.deleteOnExit();
        String fonts = "<fonts><font embed-url=\"" + fontFile.toURI() + "\">"
                + "<font-triplet name=\"Test Serif\" style=\"normal\" weight=\"normal\"/></font></fonts>";
        Files.write(conf.toPath(), ("<fop version=\"1.0\"><use-cache>false</use-cache><renderers>"
                + "<renderer mime=\"application/X-fop-intermediate-format\">" + fonts + "</renderer>"
                + "</renderers></fop>").getBytes(StandardCharsets.UTF_8));
        FopFactory factory = new FopConfParser(conf).getFopFactoryBuilder().build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_IF, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        List<Integer> v = new ArrayList<Integer>();
        v.add(Integer.parseInt(((Element) doc.getElementsByTagNameNS("*", "text").item(0)).getAttribute("y")));
        NodeList rs = doc.getElementsByTagNameNS("*", "rect");
        for (int i = 0; i < rs.getLength(); i++) {
            Element r = (Element) rs.item(i);
            v.add(Integer.parseInt(r.getAttribute("y")));
            v.add(Integer.parseInt(r.getAttribute("height")));
        }
        int[] a = new int[v.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = v.get(i);
        }
        return a;
    }

    @Test
    public void theFontsUnderlineExactlyWithoutAGrid() throws Exception {
        int[] r = render(fo("underline", FONT, "", ""));
        assertEquals(3, r.length);
        assertEquals("its top 0.756pt below the baseline", 756, r[1] - r[0], 12);
        assertEquals("0.528pt thick", 528, r[2], 12);
    }

    @Test
    public void theFontsStrikeExactlyWithoutAGrid() throws Exception {
        int[] r = render(fo("line-through", FONT, "", ""));
        assertEquals(3, r.length);
        assertEquals("its top 3.108pt above the baseline", 3108, r[0] - r[1], 12);
        assertEquals("0.600pt thick", 600, r[2], 12);
    }

    @Test
    public void onAGridTheTopsAndThicknessesAreWholeUnits() throws Exception {
        int[] u = render(fo("underline", FONT, GRID, ""));
        // 0.756 is 3.15 units: 0.72; 0.528 is 2.2: 0.48
        assertEquals(720, u[1] - u[0]);
        assertEquals(480, u[2]);
        int[] s = render(fo("line-through", FONT, GRID, ""));
        // 3.108 is 12.95 units: 3.12 above; 0.600 is 2.5, half up: 0.72
        assertEquals(3120, s[0] - s[1]);
        assertTrue("whole units", s[2] % UNIT == 0 && Math.abs(s[2] - 600) <= UNIT / 2);
    }

    @Test
    public void doubleOnAGridFromTheSnappedSingle() throws Exception {
        int[] s = render(fo("line-through", FONT, GRID, ""));
        int[] d = render(fo("line-through", FONT, GRID, DOUBLE));
        assertEquals(5, d.length);
        int t = s[2];
        assertEquals("a rule of the single's thickness above its band", s[1] - t, d[1]);
        assertEquals(t, d[2]);
        assertEquals("and one below", s[1] + t, d[3]);
        assertEquals(t, d[4]);
        int[] u = render(fo("underline", FONT, GRID, DOUBLE));
        assertEquals(5, u.length);
        // half the single's 0.48: one unit each, their tops 2.5 x 0.48 = 1.20 apart, centred on the single (0.72 to
        // 1.20 below the baseline): 0.24 and 1.44
        assertEquals(UNIT, u[2]);
        assertEquals(UNIT, u[4]);
        assertEquals(1200, u[3] - u[1]);
        assertEquals(240, u[1] - u[0]);
    }

    @Test
    public void withoutTheAttributeFopsRuleStands() throws Exception {
        int[] plain = render(fo("underline", "", "", ""));
        int[] font = render(fo("underline", FONT, "", ""));
        assertTrue("FOP's rule is elsewhere", plain[1] - plain[0] != font[1] - font[0]);
    }
}
