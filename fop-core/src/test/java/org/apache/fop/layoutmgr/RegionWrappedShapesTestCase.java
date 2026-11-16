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
 * Apache FOP 2.12: tests of hook region-wrapped-shapes (fop/CR-048). See README.md, "Changes from Apache FOP 2.11". */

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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.area.AreaTreeHandler;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.fo.pagination.PageSequence;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * A wrapped shape in a measured header or footer moves the body's edge where its band reaches it (fop/CR-048). The
 * page is Word's of round cr086-phase4a: A4, 72pt margins, the header and footer at 35.4pt, so the body's stated
 * top is 72 and its stated foot 769.9 (841.9 high here, Word's 841.92). The header's text is one 16pt line.
 */
public class RegionWrappedShapesTestCase {

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    private static final String LINE = "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"16pt\">";

    private static final String TEXT = LINE + "Header text</fo:block>";

    private static final String BODY;

    static {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(LINE).append("L").append(i).append("</fo:block>");
        }
        BODY = sb.toString();
    }

    /** a positioned container, its place and size written, marked with {@code wrap} unless that is null */
    private static String box(String position, String place, String size, String wrap, String more) {
        return "<fo:block-container absolute-position=\"" + position + "\" " + place + " " + size
                + (wrap == null ? "" : " fox:wrap=\"" + wrap + "\"") + (more == null ? "" : " " + more) + ">"
                + LINE + "box</fo:block></fo:block-container>";
    }

    /** docx4j's form: a zero-height in-flow holder, the absolute container placed from it */
    private static String held(String place, String size, String wrap, String more) {
        return "<fo:block-container height=\"0pt\">" + box("absolute", place, size, wrap, more)
                + "</fo:block-container>";
    }

    private static String fo(String header, String footer, String body, boolean measured, String regionBeforeMore) {
        String m = measured ? " fox:extent=\"measured\"" : "";
        return "<fo:root " + NS + "><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"595.3pt\" page-height=\"841.9pt\""
                + " margin-top=\"35.4pt\" margin-bottom=\"35.4pt\" margin-left=\"72pt\" margin-right=\"72pt\">"
                + "<fo:region-body margin-top=\"36.6pt\" margin-bottom=\"36.6pt\"/>"
                + "<fo:region-before extent=\"10pt\"" + m + (regionBeforeMore == null ? "" : " " + regionBeforeMore)
                + "/><fo:region-after extent=\"10pt\"" + m + "/>"
                + "</fo:simple-page-master></fo:layout-master-set>" + sequence(header, footer, body)
                + "</fo:root>";
    }

    private static String sequence(String header, String footer, String body) {
        return "<fo:page-sequence master-reference=\"m\">"
                + "<fo:static-content flow-name=\"xsl-region-before\">" + header + "</fo:static-content>"
                + "<fo:static-content flow-name=\"xsl-region-after\">" + (footer == null ? LINE + "Footer</fo:block>"
                : footer) + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\">" + (body == null ? BODY : body) + "</fo:flow>"
                + "</fo:page-sequence>";
    }

    private static Document areaTree(String fo) throws Exception {
        FopFactory factory = new FopFactoryBuilder(new File(".").toURI()).build();
        return areaTree(fo, factory, factory.newFOUserAgent());
    }

    private static Document areaTree(String fo, FopFactory factory, FOUserAgent ua) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** @return the rect of the n-th (from 0) region viewport holding the named region, on the first page */
    private static int[] rect(Document doc, String region, int page) {
        NodeList regions = doc.getElementsByTagName(region);
        Element viewport = (Element) regions.item(page).getParentNode();
        String[] r = viewport.getAttribute("rect").split(" ");
        return new int[] {Integer.parseInt(r[0]), Integer.parseInt(r[1]), Integer.parseInt(r[2]),
            Integer.parseInt(r[3])};
    }

    /** @return the body's top and foot on the first page, in millipoints from the page's top */
    private static int[] body(String fo) throws Exception {
        int[] r = rect(areaTree(fo), "regionBody", 0);
        return new int[] {r[1], r[1] + r[3]};
    }

    private static int bodyTop(String header) throws Exception {
        return body(fo(header, null, null, true, null))[0];
    }

    private static int bodyFoot(String footer) throws Exception {
        return body(fo(TEXT, footer, null, true, null))[1];
    }

    private static final String COLUMN = "width=\"451.3pt\" height=\"54pt\"";

    private static final String AT_TOP = "top=\"0pt\" left=\"0pt\"";

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.REGION_WRAPPED_SHAPES));
    }

    /**
     * p4a-10's shape: a column-wide box at the header's top, wrapped top and bottom, puts the body below its foot,
     * 89.4, where Word's first line's top is 89.3 to 90.3; the header stays as tall as its text.
     */
    @Test
    public void aBoxAtTheHeadersTopPutsTheBodyBelowIt() throws Exception {
        Document doc = areaTree(fo(held(AT_TOP, COLUMN, "top-and-bottom", null) + TEXT, null, null, true, null));
        assertEquals(89400, rect(doc, "regionBody", 0)[1]);
        assertEquals(16000, rect(doc, "regionBefore", 0)[3]);
        assertEquals(89400, bodyTop(held(AT_TOP, COLUMN, "square", null) + TEXT));
    }

    /** Not wrapped (p4a-45): the body at the stated margin, as before. */
    @Test
    public void anUnmarkedBoxMovesNothing() throws Exception {
        assertEquals(72000, bodyTop(held(AT_TOP, COLUMN, null, null) + TEXT));
    }

    /** p4b-01 and 03: a narrow box at the top. Square leaves room beside it, which A leaves as before. */
    @Test
    public void aNarrowSquareBoxIsNotCountedATopAndBottomOneIs() throws Exception {
        String narrow = "width=\"144pt\" height=\"54pt\"";
        assertEquals(72000, bodyTop(held(AT_TOP, narrow, "square", null) + TEXT));
        assertEquals(89400, bodyTop(held(AT_TOP, narrow, "top-and-bottom", null) + TEXT));
        assertEquals(72000, bodyTop(held(AT_TOP, narrow, "square", "fox:wrap-sides=\"right\"") + TEXT));
        assertEquals(89400, bodyTop(held(AT_TOP, narrow, "square", "fox:wrap-sides=\"left\"") + TEXT));
    }

    /** A band wholly above the body's edge moves nothing; one below it (p4b-04's 80pt) is left as before. */
    @Test
    public void aBandThatDoesNotReachTheEdgeMovesNothing() throws Exception {
        assertEquals(72000, bodyTop(held(AT_TOP, "width=\"451.3pt\" height=\"20pt\"", "top-and-bottom", null)
                + TEXT));
        assertEquals(72000, bodyTop(held("top=\"44.6pt\" left=\"0pt\"", COLUMN, "top-and-bottom", null) + TEXT));
    }

    /** p4b-09: a distance of 12pt after the box puts the body 12pt lower (Word 102.25 and 101.29). */
    @Test
    public void theDistancesGrowTheBand() throws Exception {
        assertEquals(101400, bodyTop(held(AT_TOP, COLUMN, "top-and-bottom", "fox:wrap-distances=\"0pt 12pt\"")
                + TEXT));
    }

    /** A second band reaching the edge the first set moves it on. */
    @Test
    public void aChainOfBands() throws Exception {
        assertEquals(100400, bodyTop(held(AT_TOP, "width=\"451.3pt\" height=\"40pt\"", "top-and-bottom", null)
                + held("top=\"35pt\" left=\"0pt\"", "width=\"451.3pt\" height=\"30pt\"", "top-and-bottom", null)
                + TEXT));
    }

    /**
     * p4a-40's shape: a footer's 200pt box, fixed with its foot at the page's foot, bounds the body's foot at its
     * top; the footer stays as tall as its text. With a distance of 12pt before it (p4b-11), 12pt higher.
     */
    @Test
    public void aFootersFixedBoxBoundsTheBody() throws Exception {
        String footer = "<fo:block-container height=\"0pt\">" + box("fixed", "top=\"641.9pt\" left=\"72pt\"",
                "width=\"451.3pt\" height=\"200pt\"", "top-and-bottom", null) + "</fo:block-container>"
                + LINE + "Footer</fo:block>";
        Document doc = areaTree(fo(TEXT, footer, null, true, null));
        int[] r = rect(doc, "regionBody", 0);
        assertEquals(641900, r[1] + r[3]);
        assertEquals(16000, rect(doc, "regionAfter", 0)[3]);
        String distanced = "<fo:block-container height=\"0pt\">" + box("fixed", "top=\"641.9pt\" left=\"72pt\"",
                "width=\"451.3pt\" height=\"200pt\"", "top-and-bottom", "fox:wrap-distances=\"12pt 0pt\"")
                + "</fo:block-container>" + LINE + "Footer</fo:block>";
        assertEquals(629900, bodyFoot(distanced));
    }

    /** An absolute box placed above its holder at the footer's top: the region's top is its foot less the extent. */
    @Test
    public void aFootersAbsoluteBoxIsPlacedFromTheRegionsTop() throws Exception {
        // the footer's foot 806.5, its text 16pt, so its top and the holder at 790.5; the box 590.5 to 790.5
        assertEquals(590500, bodyFoot(held("top=\"-200pt\" left=\"0pt\"", "width=\"451.3pt\" height=\"200pt\"",
                "top-and-bottom", null) + LINE + "Footer</fo:block>"));
    }

    /** The walk: a holder below two paragraphs, the second with space before. */
    @Test
    public void theWalkCountsSpaceBefore() throws Exception {
        // the holder at 16 + 6 + 16 = 38; the box from 28 to 68; the text's edge 38
        String header = TEXT + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"16pt\""
                + " space-before=\"6pt\">B</fo:block>"
                + held("top=\"-10pt\" left=\"0pt\"", "width=\"451.3pt\" height=\"40pt\"", "top-and-bottom", null);
        assertEquals(103400, bodyTop(header));
        // the holder inside the spaced paragraph, at its start: at 16 + 6 = 22, the box from 22 to 62
        String inside = TEXT + "<fo:block font-family=\"Courier\" font-size=\"12pt\" line-height=\"16pt\""
                + " space-before=\"6pt\">" + held(AT_TOP, "width=\"451.3pt\" height=\"40pt\"", "top-and-bottom", null)
                + "B</fo:block>";
        assertEquals(97400, bodyTop(inside));
    }

    /** The walk: an absolute container in a plain block below a paragraph is placed from the region, not the block. */
    @Test
    public void anAbsoluteContainerInAPlainBlockTakesTheNearestViewportsOrigin() throws Exception {
        String header = TEXT + "<fo:block>" + box("absolute", AT_TOP, "width=\"451.3pt\" height=\"40pt\"",
                "top-and-bottom", null) + "</fo:block>";
        assertEquals(75400, bodyTop(header));
    }

    /** The walk: a container directly in the static content is placed from the region viewport's corner. */
    @Test
    public void aContainerDirectlyInTheRegionIgnoresItsPadding() throws Exception {
        String header = box("absolute", AT_TOP, "width=\"451.3pt\" height=\"40pt\"", "top-and-bottom", null) + TEXT;
        // padding on a region is FOP's extension, refused under strict validation
        FopFactory lax = new FopFactoryBuilder(new File(".").toURI()).setStrictFOValidation(false).build();
        Document doc = areaTree(fo(header, null, null, true, "padding-before=\"5pt\""), lax, lax.newFOUserAgent());
        assertEquals(75400, rect(doc, "regionBody", 0)[1]);
    }

    /** The recorded height: an auto-height container keeps its minimum, which its area doesn't carry. */
    @Test
    public void anAutoHeightContainerKeepsItsMinimum() throws Exception {
        assertEquals(85400, bodyTop(held(AT_TOP, "width=\"451.3pt\" block-progression-dimension.minimum=\"50pt\"",
                "top-and-bottom", null) + TEXT));
    }

    /** p4b-18: a box in a header table's cell doesn't move the body. */
    @Test
    public void aBoxInATableCellIsNotCounted() throws Exception {
        String header = "<fo:table width=\"451.3pt\" table-layout=\"fixed\"><fo:table-column column-width=\"225pt\"/>"
                + "<fo:table-column column-width=\"226.3pt\"/><fo:table-body><fo:table-row><fo:table-cell>" + TEXT
                + "</fo:table-cell><fo:table-cell>" + held(AT_TOP, "width=\"200pt\" height=\"60pt\"",
                "top-and-bottom", null) + LINE + "x</fo:block></fo:table-cell></fo:table-row></fo:table-body>"
                + "</fo:table>";
        assertEquals(72000, bodyTop(header));
    }

    /** A marked container placed against the margin is not counted: the measuring page would misplace it. */
    @Test
    public void aBoxWithMarginYIsNotCounted() throws Exception {
        String header = "<fo:block-container height=\"0pt\">" + box("fixed", "top=\"35.4pt\" left=\"72pt\"", COLUMN,
                "top-and-bottom", "docx4j:margin-y=\"top\"") + "</fo:block-container>" + TEXT;
        assertEquals(72000, bodyTop(header));
    }

    /**
     * p4b-12: a shape placed against the margin stays at the text's edge, 72, under a header box that moves the body
     * to 89.4, with docx4j:margin-box as without it.
     */
    @Test
    public void aMarginRelativeShapeKeepsToTheTextsEdge() throws Exception {
        String header = held(AT_TOP, COLUMN, "top-and-bottom", null) + TEXT;
        String[] shapes = {"docx4j:margin-y=\"top\"", "docx4j:margin-y=\"top\" docx4j:margin-box=\"72pt 769.9pt\""};
        for (String hint : shapes) {
            String body = LINE + "<fo:block-container height=\"0pt\">" + box("fixed", "top=\"72pt\" left=\"72pt\"",
                    "width=\"100pt\" height=\"20pt\"", null, hint) + "</fo:block-container>L1</fo:block>";
            Document doc = areaTree(fo(header, null, body, true, null));
            assertEquals(89400, rect(doc, "regionBody", 0)[1]);
            assertEquals(hint, 72000, shapeTop(doc, "100000"));
        }
    }

    private static int shapeTop(Document doc, String ipd) {
        NodeList blocks = doc.getElementsByTagName("block");
        for (int i = 0; i < blocks.getLength(); i++) {
            Element b = (Element) blocks.item(i);
            if (b.hasAttribute("top-position") && ipd.equals(b.getAttribute("ipd"))) {
                return Integer.parseInt(b.getAttribute("top-position"));
            }
        }
        throw new AssertionError("no container " + ipd + " wide");
    }

    /** Measured per page-sequence: a second sequence without the box has its body at the margin. */
    @Test
    public void eachPageSequenceIsMeasuredOnItsOwn() throws Exception {
        String fo = fo(held(AT_TOP, COLUMN, "top-and-bottom", null) + TEXT, null, null, true, null);
        fo = fo.replace("</fo:root>", sequence(TEXT, null, null) + "</fo:root>");
        Document doc = areaTree(fo);
        assertEquals(89400, rect(doc, "regionBody", 0)[1]);
        assertEquals(72000, rect(doc, "regionBody", 1)[1]);
    }

    /** A region not measured: the marker moves nothing. */
    @Test
    public void aRegionNotMeasuredIsUnchanged() throws Exception {
        assertEquals(72000, body(fo(held(AT_TOP, COLUMN, "top-and-bottom", null) + TEXT, null, null, false,
                null))[0]);
    }

    /**
     * The marker in a header marks no obstacle in the body's lines and leaves none pending in the registry; on a
     * container in the body it does, as before.
     */
    @Test
    public void inAHeaderTheMarkerIsNoObstacle() throws Exception {
        List<PageSequenceLayoutManager> header = layOut(fo(held(AT_TOP, COLUMN, "top-and-bottom", null) + TEXT,
                null, null, true, null));
        assertEquals(1, header.size());
        assertFalse(header.get(0).hasObstacles());
        assertFalse(header.get(0).getObstacleRegistry().hasPending());
        List<PageSequenceLayoutManager> unmeasured = layOut(fo(held(AT_TOP, COLUMN, "top-and-bottom", null) + TEXT,
                null, null, false, null));
        assertFalse(unmeasured.get(0).hasObstacles());
        assertFalse(unmeasured.get(0).getObstacleRegistry().hasPending());
        List<PageSequenceLayoutManager> body = layOut(fo(TEXT, null, held("top=\"200pt\" left=\"0pt\"",
                "width=\"100pt\" height=\"20pt\"", "square", null) + BODY, true, null));
        assertTrue(body.get(0).hasObstacles());
    }

    private static List<PageSequenceLayoutManager> layOut(String fo) throws Exception {
        File base = new File(".");
        FopFactory plain = new FopFactoryBuilder(base.toURI()).build();
        final List<PageSequenceLayoutManager> made = new ArrayList<PageSequenceLayoutManager>();
        LayoutManagerMapping maker = new LayoutManagerMapping(plain.newFOUserAgent()) {
            @Override
            public PageSequenceLayoutManager makePageSequenceLayoutManager(AreaTreeHandler ath, PageSequence ps) {
                PageSequenceLayoutManager pslm = super.makePageSequenceLayoutManager(ath, ps);
                made.add(pslm);
                return pslm;
            }
        };
        FopFactory factory = new FopFactoryBuilder(base.toURI()).setLayoutManagerMakerOverride(maker).build();
        areaTree(fo, factory, factory.newFOUserAgent());
        return made;
    }
}
