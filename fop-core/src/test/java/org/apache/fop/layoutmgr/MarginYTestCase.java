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
 * Apache FOP 2.12: hook margin-y, a fixed container placed against the margin moved with the body as laid out
 * (fop/CR-045). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * Hook margin-y (fop/CR-045, docx4j CR-083 phase 4b): a fixed container whose place a consumer wrote from the stated
 * margins, marked {@code docx4j:margin-y} with the edge of the margin box it was aligned to, moves with that edge of
 * the body as the measured header and footer (fop/CR-018) laid it out, by half of each for {@code center}: Word's rule
 * (docx4j's round cr083-phase4b-margin). The page: 72pt margins, the header and footer at 35.4pt, Courier 12pt on a
 * 16pt line, so a header of four lines is 64pt, 27.4pt past the stated top.
 */
public class MarginYTestCase {

    private static final String NS = "xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";
    private static final String LINE = "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"16pt\">";

    private static String lines(int n, String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(LINE).append(text).append(' ').append(i + 1).append("</fo:block>");
        }
        return sb.toString();
    }

    /** a 468 by 117pt fixed container, its place written at {@code top} (or {@code bottom}) from the stated margins */
    private static String shape(String position, String marginY) {
        return LINE + "<fo:block-container height=\"0pt\"><fo:block-container absolute-position=\"fixed\" " + position
                + " left=\"63.65pt\" width=\"468pt\" height=\"117pt\""
                + (marginY == null ? "" : " docx4j:margin-y=\"" + marginY + "\"")
                + "><fo:block>shape</fo:block></fo:block-container></fo:block-container></fo:block>";
    }

    private static String fo(String header, String footer, boolean measured) {
        String m = measured ? " fox:extent=\"measured\"" : "";
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"595.3pt\" "
                + "page-height=\"841.9pt\" margin-top=\"35.4pt\" margin-bottom=\"35.4pt\" margin-left=\"72pt\" "
                + "margin-right=\"72pt\"><fo:region-body margin-top=\"36.6pt\" margin-bottom=\"36.6pt\"/>"
                + "<fo:region-before extent=\"420pt\"" + m + "/><fo:region-after extent=\"420pt\"" + m + "/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:static-content flow-name=\"xsl-region-before\">" + header + "</fo:static-content>"
                + "<fo:static-content flow-name=\"xsl-region-after\">" + footer + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\">" + LINE + "body</fo:block></fo:flow>"
                + "</fo:page-sequence></fo:root>";
    }

    private static Document areaTree(String fo) throws Exception {
        FopFactory factory = new FopFactoryBuilder(new File(".").toURI()).build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** the fixed containers' top-positions, in page order */
    private static List<Integer> shapeTops(Document doc) {
        List<Integer> tops = new ArrayList<Integer>();
        NodeList blocks = doc.getElementsByTagName("block");
        for (int i = 0; i < blocks.getLength(); i++) {
            Element b = (Element) blocks.item(i);
            if (b.hasAttribute("top-position") && "468000".equals(b.getAttribute("ipd"))) {
                tops.add(Integer.parseInt(b.getAttribute("top-position")));
            }
        }
        return tops;
    }

    /** @return {the shape's top, the body's top move, its bottom move}, the moves read off the region-body's rect */
    private static int[] place(String fo) throws Exception {
        Document doc = areaTree(fo);
        List<Integer> tops = shapeTops(doc);
        assertEquals(1, tops.size());
        Element body = (Element) doc.getElementsByTagName("regionBody").item(0).getParentNode();
        String[] r = body.getAttribute("rect").split(" ");
        int y = Integer.parseInt(r[1]);
        int h = Integer.parseInt(r[3]);
        return new int[] {tops.get(0), y - 72000, y + h - (841900 - 72000)};
    }

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.MARGIN_Y));
    }

    /** wv51-01's shape: centred on the margin under a tall header, moved by half the header's overflow */
    @Test
    public void centreUnderATallHeader() throws Exception {
        int[] p = place(fo(shape("top=\"320pt\"", "center") + lines(3, "header"), lines(1, "footer"), true));
        assertTrue("the header runs past the margin: " + p[1], p[1] > 10000);
        assertEquals(0, p[2]);
        assertEquals(320000 + p[1] / 2, p[0]);
    }

    /** wv51-03 and -07: the top of the margin, or an offset from it, moved by the whole overflow */
    @Test
    public void topAndOffsetUnderATallHeader() throws Exception {
        int[] p = place(fo(shape("top=\"72pt\"", "top") + lines(3, "header"), lines(1, "footer"), true));
        assertEquals(72000 + p[1], p[0]);
        p = place(fo(shape("top=\"172pt\"", "top") + lines(3, "header"), lines(1, "footer"), true));
        assertEquals(172000 + p[1], p[0]);
    }

    /** wv51-05: the bottom of the margin doesn't move for a tall header */
    @Test
    public void bottomUnderATallHeaderStays() throws Exception {
        int[] p = place(fo(shape("top=\"652.9pt\"", "bottom") + lines(3, "header"), lines(1, "footer"), true));
        assertEquals(652900, p[0]);
    }

    /** wv51-10, -11: a tall footer raises the bottom, and the centre by half */
    @Test
    public void aTallFooterRaisesBottomAndCentre() throws Exception {
        int[] p = place(fo(shape("top=\"652.9pt\"", "bottom"), lines(4, "footer"), true));
        assertTrue("the footer runs past the margin: " + p[2], p[2] < -10000);
        assertEquals(0, p[1]);
        assertEquals(652900 + p[2], p[0]);
        p = place(fo(shape("top=\"320pt\"", "center"), lines(4, "footer"), true));
        assertEquals(320000 + p[2] / 2, p[0]);
    }

    /** wv51-12: both tall, by as much, the centre stays */
    @Test
    public void bothTallTheCentreMovesByTheirMean() throws Exception {
        int[] p = place(fo(shape("top=\"320pt\"", "center") + lines(3, "header"), lines(4, "footer"), true));
        assertEquals(320000 + (p[1] + p[2]) / 2, p[0]);
    }

    /** the controls: a header inside the margin, no measured extents, no attribute, a value it doesn't know */
    @Test
    public void theControlsStayWhereWritten() throws Exception {
        int[] p = place(fo(shape("top=\"320pt\"", "center"), lines(1, "footer"), true));
        assertEquals(0, p[1]);
        assertEquals(320000, p[0]);
        assertEquals(320000, place(fo(shape("top=\"320pt\"", "center") + lines(3, "header"), lines(1, "footer"),
                false))[0]);
        assertEquals(320000, place(fo(shape("top=\"320pt\"", null) + lines(3, "header"), lines(1, "footer"),
                true))[0]);
        assertEquals(320000, place(fo(shape("top=\"320pt\"", "middle") + lines(3, "header"), lines(1, "footer"),
                true))[0]);
    }

    /** corpus 1806's page: the top margin 51.1 over a header 9.35 down, the bottom margin 13.7 under a footer 36 up,
     *  so the master's region-body bottom is clamped 22.3 above the margin docx4j centred on. The box it aligned to
     *  is stated, and the place moves by the body as laid out less that box. */
    private static String fo1806(String marginBox) {
        String shape = LINE + "<fo:block-container height=\"0pt\"><fo:block-container absolute-position=\"fixed\" "
                + "top=\"94.18pt\" left=\"63.65pt\" width=\"468pt\" height=\"117pt\" docx4j:margin-y=\"center\""
                + (marginBox == null ? "" : " docx4j:margin-box=\"" + marginBox + "\"")
                + "><fo:block>shape</fo:block></fo:block-container></fo:block-container></fo:block>";
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"595.3pt\" "
                + "page-height=\"841.9pt\" margin-top=\"9.35pt\" margin-bottom=\"36pt\" margin-left=\"72pt\" "
                + "margin-right=\"72pt\"><fo:region-body margin-top=\"41.75pt\" margin-bottom=\"0pt\"/>"
                + "<fo:region-before extent=\"420pt\" fox:extent=\"measured\"/>"
                + "<fo:region-after extent=\"420pt\" fox:extent=\"measured\"/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:static-content flow-name=\"xsl-region-before\">" + shape + "</fo:static-content>"
                + "<fo:static-content flow-name=\"xsl-region-after\">" + lines(1, "footer") + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\">" + LINE + "body</fo:block></fo:flow>"
                + "</fo:page-sequence></fo:root>";
    }

    /** the stated box is the base: laid-out top 51.1 (the margin) and bottom 841.9 - 36 - 16 = 789.9, against the
     *  box 51.1 and 828.2, so the centre moves (0 - 38.3) / 2; without it the master's clamped body is the base */
    @Test
    public void theStatedBoxIsTheBase() throws Exception {
        assertEquals(94180 - 19150, shapeTops(areaTree(fo1806("51.1 828.2"))).get(0).intValue());
        assertEquals(94180 - 19150, shapeTops(areaTree(fo1806("51.1pt 828.2pt"))).get(0).intValue());
        assertEquals(94180 - 8000, shapeTops(areaTree(fo1806(null))).get(0).intValue());
        assertEquals(94180, shapeTops(areaTree(fo1806("51.1"))).get(0).intValue());
    }

    /** a place written with bottom rather than top moves the same */
    @Test
    public void aPlaceWrittenFromTheBottomMovesTheSame() throws Exception {
        int[] written = place(fo(shape("bottom=\"405pt\"", null) + lines(3, "header"), lines(1, "footer"), true));
        int[] p = place(fo(shape("bottom=\"405pt\"", "center") + lines(3, "header"), lines(1, "footer"), true));
        assertEquals(written[0] + p[1] / 2, p[0]);
    }
}
