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
 * Apache FOP 2.12: tests of the wrap contexts of a header, a footer or a table cell, and what registers with them
 * (fop/CR-103). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.area.AreaTreeHandler;
import org.apache.fop.fo.flow.BlockContainer;
import org.apache.fop.fo.pagination.PageSequence;
import org.apache.fop.fo.pagination.SideRegion;
import org.apache.fop.fo.pagination.StaticContent;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-103 increment 2.1 (§4.2, §5): the wrap context and what registers with it.
 * <ul>
 * <li>A positioned container with {@code fox:wrap} in a table cell in the body's flow, marked
 * {@code docx4j:anchored-band="word"} or not, registers nothing on the page and leaves the page-sequence unflagged, in
 * both modes, so the lines after its table are those of the same document without {@code fox:wrap} (CR-103 §3.2: it
 * was armed at the table's first step box, from the column's start).</li>
 * <li>A marked container in a header's or footer's table cell keeps CR-087's lines, as
 * {@code StaticContentWrapTestCase} has them: the walk to its context stops at the cell, whose context phase 3
 * makes.</li>
 * <li>A marked container in static content, outside a cell, registers CR-087's rectangle with its region's wrap
 * context, made in Word mode only, and only where the static content holds a marked container.</li>
 * </ul>
 */
public class LocalWrapTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    private static final String MARKER = " docx4j:anchored-band=\"word\"";

    private static final String TEXT = "aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj kkkk llll mmmm nnnn oooo "
            + "pppp qqqq rrrr ssss tttt uuuu vvvv wwww xxxx";

    // ---- a container in a table cell in the body's flow ----

    private static final String BODY_LINE = "<fo:block font-family=\"Courier\" font-size=\"10pt\" line-height=\"12pt\""
            + " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"exact\">";

    /**
     * A 300 by 400pt page holding one table of one cell, whose paragraph holds, in docx4j's zero-height holder, a
     * 100 by 150pt container at its top left, and a paragraph after the table. The container's band, taller than the
     * row, would reach the paragraph after it if the page took it.
     * @param wrap fox:wrap's value, or null for none
     * @param marked whether the container is marked docx4j:anchored-band="word"
     */
    private static String cellInBody(String wrap, boolean marked) {
        return "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\""
                + " page-width=\"300pt\" page-height=\"400pt\" margin=\"0pt\"><fo:region-body/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:table table-layout=\"fixed\" width=\"300pt\">"
                + "<fo:table-column column-width=\"300pt\"/><fo:table-body><fo:table-row><fo:table-cell>" + BODY_LINE
                + "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" top=\"0pt\" left=\"0pt\" width=\"100pt\""
                + " height=\"150pt\"" + (wrap == null ? "" : " fox:wrap=\"" + wrap + "\" fox:wrap-sides=\"right\""
                + " fox:wrap-distances=\"0pt 0pt 0pt 0pt\"") + (marked ? MARKER : "") + ">"
                + "<fo:block>X</fo:block></fo:block-container></fo:block-container>Cell.</fo:block>"
                + "</fo:table-cell></fo:table-row></fo:table-body></fo:table>"
                + BODY_LINE + TEXT + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    /**
     * A container with fox:wrap in a table cell in the body, marked or not, square or top and bottom, in either mode:
     * the page's registry holds nothing, the page-sequence isn't flagged, and the page's body is the same as without
     * fox:wrap, so the paragraph after the table is neither narrowed nor moved below the band. Before CR-103 the
     * container was armed on the page at the table's first box: square wrap narrowed that paragraph's lines to 200pt,
     * top and bottom moved it below the band, in both modes.
     */
    @Test
    public void aCellsContainerRegistersNothingOnThePage() throws Exception {
        for (boolean word : new boolean[] {true, false}) {
            for (boolean marked : new boolean[] {false, true}) {
                // the marker is copied onto the container's area, as any foreign attribute is
                String plain = regionBodies(layOut(cellInBody(null, marked), word).doc);
                for (String wrap : new String[] {"square", "top-and-bottom"}) {
                    String what = (word ? "Word mode, " : "FOP's mode, ") + wrap + (marked ? ", marked" : "");
                    Made made = layOut(cellInBody(wrap, marked), word);
                    assertEquals(what, 1, made.pageSequences.size());
                    PageSequenceLayoutManager pslm = made.pageSequences.get(0);
                    assertTrue(what + ": nothing on the page's registry",
                            pslm.getObstacleRegistry().obstacles().isEmpty());
                    assertFalse(what + ": the page-sequence not flagged", pslm.hasObstacles());
                    for (int[] line : lines(made.doc, "regionBody", TEXT_WORDS)) {
                        assertEquals(what + ": the paragraph after the table at the column's width", 300000, line[0]);
                        assertEquals(what + ": and its start", 0, line[1]);
                    }
                    assertEquals(what + ": the body as without fox:wrap", plain, regionBodies(made.doc));
                }
            }
        }
    }

    private static String regionBodies(Document doc) throws Exception {
        StringWriter w = new StringWriter();
        NodeList bodies = doc.getElementsByTagName("regionBody");
        for (int b = 0; b < bodies.getLength(); b++) {
            TransformerFactory.newInstance().newTransformer().transform(new DOMSource(bodies.item(b)),
                    new StreamResult(w));
        }
        return w.toString();
    }

    // ---- static content: StaticContentWrapTestCase's footer ----

    private static final String WORD = "font-family=\"Courier\" font-size=\"12pt\" line-height=\"16.1pt\" "
            + "docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" docx4j:line-rule=\"auto\"";

    private static final String FRAME = "top=\"0pt\" left=\"0pt\" right=\"0pt\" fox:wrap=\"square\""
            + " fox:wrap-sides=\"both\" fox:wrap-distances=\"0pt 0pt 0pt 0pt\"";

    /**
     * StaticContentWrapTestCase's paragraph: a frame of "abcde" (36pt), aligned to the end, in a zero-height holder
     * that is the paragraph's first child, then the paragraph's text; on a 200pt region its first line is narrowed to
     * 164pt by CR-087's path.
     */
    private static String paragraph(boolean marked, String text) {
        return "<fo:block " + WORD + "><fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" " + FRAME + (marked ? MARKER : "") + ">"
                + "<fo:block start-indent=\"0pt\" end-indent=\"0pt\" " + WORD + " text-align=\"end\">abcde</fo:block>"
                + "</fo:block-container></fo:block-container>" + text + "</fo:block>";
    }

    /** the paragraph in a table of one 200pt cell */
    private static String inCell(String paragraph) {
        return "<fo:table table-layout=\"fixed\" width=\"200pt\"><fo:table-column column-width=\"200pt\"/>"
                + "<fo:table-body><fo:table-row><fo:table-cell>" + paragraph + "</fo:table-cell></fo:table-row>"
                + "</fo:table-body></fo:table>";
    }

    /** StaticContentWrapTestCase's page: 200 by 400pt, a 150pt footer holding {@code footer} */
    private static String footer(String footer) {
        return "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\""
                + " page-width=\"200pt\" page-height=\"400pt\" margin=\"0pt\"><fo:region-body margin-bottom=\"150pt\"/>"
                + "<fo:region-after extent=\"150pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:static-content flow-name=\"xsl-region-after\">"
                + footer + "</fo:static-content><fo:flow flow-name=\"xsl-region-body\"><fo:block>Body.</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** CR-087's lines of {@link #paragraph}, as StaticContentWrapTestCase.theLineBesideTheFrameIsNarrowed has them */
    private static void assertStaticContentWrapLines(String what, List<int[]> lines) {
        assertTrue(what + ": the paragraph's lines", lines.size() > 1);
        assertEquals(what + ": narrowed by the frame's 36pt of text, not the region's 200", 164000, lines.get(0)[0]);
        assertEquals(what, 0, lines.get(0)[1]);
        for (int i = 1; i < lines.size(); i++) {
            assertEquals(what + ": a line below the band", 200000, lines.get(i)[0]);
        }
    }

    /**
     * A marked container in a footer's table cell keeps CR-087's lines, marked or not: the walk to its context stops
     * at the cell. So it does where the footer is a wrap context, made for a marked container outside the table,
     * which alone registers with it. In FOP's own mode the footer is no context and the cell's lines are at its width,
     * marked or not.
     */
    @Test
    public void aMarkedContainerInAFootersCellKeepsTheStaticContentLines() throws Exception {
        for (boolean marked : new boolean[] {false, true}) {
            String what = marked ? "marked" : "unmarked";
            Made made = layOut(footer(inCell(paragraph(marked, TEXT))), true);
            assertStaticContentWrapLines(what, lines(made.doc, "regionAfter", TEXT_WORDS));
            for (StaticContentLayoutManager sclm : made.footers()) {
                assertNull(what + ": the cell's note makes the region no context", sclm.getWrapContext());
            }
            assertNothingOnThePage(what, made);
        }
        Made made = layOut(footer(inCell(paragraph(true, TEXT)) + paragraph(true, "Outer.")), true);
        assertStaticContentWrapLines("with a context in the footer", lines(made.doc, "regionAfter", TEXT_WORDS));
        assertFalse(made.footers().isEmpty());
        for (StaticContentLayoutManager sclm : made.footers()) {
            WrapContext context = sclm.getWrapContext();
            assertNotNull("the marked container outside the table makes the footer a context", context);
            assertEquals("it alone registers with it", 1, context.getObstacles().size());
            BlockContainer fo = (BlockContainer) context.getObstacles().get(0).getLayoutManager().getFObj();
            assertFalse("the container outside the table", fo.isInTableCell());
            assertTrue(fo.isAnchoredBand());
        }
        assertNothingOnThePage("with a context in the footer", made);
        for (boolean marked : new boolean[] {false, true}) {
            // FOP's own mode: no context, nothing on the page, and the cell's lines at its width, as CR-087's path,
            // Word mode's (StaticContentWrapTestCase.outsideWordModeNothingChanges), narrows none
            String what = (marked ? "marked" : "unmarked") + ", FOP's mode";
            made = layOut(footer(inCell(paragraph(marked, TEXT)) + paragraph(marked, "Outer.")), false);
            for (int[] line : lines(made.doc, "regionAfter", TEXT_WORDS)) {
                assertEquals(what + ": the cell's lines at its width", 200000, line[0]);
                assertEquals(what, 0, line[1]);
            }
            assertFalse(made.footers().isEmpty());
            for (StaticContentLayoutManager sclm : made.footers()) {
                assertNull(what + ": no context in FOP's own mode", sclm.getWrapContext());
            }
            assertNothingOnThePage(what, made);
        }
    }

    /**
     * A marked container in static content, outside a cell, registers CR-087's rectangle with its region's context in
     * Word mode: its top from its holder's, its left and width its text's (164 and 36pt). No context is made in FOP's
     * own mode, nor for an unmarked container, and nothing goes to the page.
     */
    @Test
    public void aMarkedContainerInStaticContentLandsInItsRegionsContext() throws Exception {
        Made made = layOut(footer(paragraph(true, TEXT)), true);
        assertFalse(made.footers().isEmpty());
        for (StaticContentLayoutManager sclm : made.footers()) {
            WrapContext context = sclm.getWrapContext();
            assertNotNull("the footer is a context", context);
            assertSame(context.getOwner(), sclm);
            assertEquals(1, context.getObstacles().size());
            Obstacle obstacle = context.getObstacles().get(0);
            BlockContainer fo = (BlockContainer) obstacle.getLayoutManager().getFObj();
            assertTrue(fo.isAnchoredBand());
            assertEquals("CR-087's top, from the holder's", 0, obstacle.getTop());
            assertEquals("CR-087's left, its text's", 164000, obstacle.getLeft());
            assertEquals("CR-087's width, its text's", 36000, obstacle.getWidth());
            assertTrue(obstacle.getHeight() > 0);
        }
        assertNothingOnThePage("marked, Word mode", made);

        made = layOut(footer(paragraph(true, TEXT)), false);
        assertFalse(made.footers().isEmpty());
        for (StaticContentLayoutManager sclm : made.footers()) {
            assertNull("no context in FOP's own mode", sclm.getWrapContext());
        }
        assertNothingOnThePage("marked, FOP's mode", made);

        made = layOut(footer(paragraph(false, TEXT)), true);
        assertFalse(made.footers().isEmpty());
        for (StaticContentLayoutManager sclm : made.footers()) {
            assertNull("no context without the marker", sclm.getWrapContext());
        }
        assertStaticContentWrapLines("unmarked, Word mode", lines(made.doc, "regionAfter", TEXT_WORDS));
        assertNothingOnThePage("unmarked, Word mode", made);
    }

    private static void assertNothingOnThePage(String what, Made made) {
        for (PageSequenceLayoutManager pslm : made.pageSequences) {
            assertTrue(what + ": nothing on the page's registry", pslm.getObstacleRegistry().obstacles().isEmpty());
            assertFalse(what + ": the page-sequence not flagged", pslm.hasObstacles());
        }
    }

    // ---- shared ----

    /** the words of {@link #TEXT}, for picking its lines out */
    private static final String TEXT_WORDS = "aaaa|bbbb|cccc|dddd|eeee|ffff|gggg|hhhh|iiii|jjjj|kkkk|llll|mmmm"
            + "|nnnn|oooo|pppp|qqqq|rrrr|ssss|tttt|uuuu|vvvv|wwww|xxxx";

    /**
     * The lines of a region's paragraphs, outside any viewport, that hold one of the words {@code words}: each {ipd,
     * start indent}, in order. None is a failure.
     */
    private static List<int[]> lines(Document doc, String region, String words) {
        List<int[]> out = new ArrayList<int[]>();
        NodeList regions = doc.getElementsByTagName(region);
        for (int r = 0; r < regions.getLength(); r++) {
            NodeList lines = ((Element) regions.item(r)).getElementsByTagName("lineArea");
            for (int i = 0; i < lines.getLength(); i++) {
                Element line = (Element) lines.item(i);
                if (!inViewport(line, regions.item(r))
                        && line.getTextContent().matches("(?s).*\\b(" + words + ")\\b.*")) {
                    out.add(ipdAndStart(line));
                }
            }
        }
        assertFalse("lines in " + region + " holding " + words, out.isEmpty());
        return out;
    }

    private static int[] ipdAndStart(Element line) {
        String start = line.getAttribute("start-indent");
        return new int[] {Integer.parseInt(line.getAttribute("ipd")),
                start.length() == 0 ? 0 : Integer.parseInt(start)};
    }

    private static boolean inViewport(Node n, Node region) {
        for (Node a = n.getParentNode(); a != null && a != region; a = a.getParentNode()) {
            if (a instanceof Element && "true".equals(((Element) a).getAttribute("is-viewport-area"))) {
                return true;
            }
        }
        return false;
    }

    /** a layout's area tree, and the page-sequence and static-content layout managers it made */
    private static final class Made {
        private final List<PageSequenceLayoutManager> pageSequences = new ArrayList<PageSequenceLayoutManager>();
        private final List<StaticContentLayoutManager> statics = new ArrayList<StaticContentLayoutManager>();
        private Document doc;

        /** the managers made for the footer, the measuring layout's and the page's */
        List<StaticContentLayoutManager> footers() {
            List<StaticContentLayoutManager> out = new ArrayList<StaticContentLayoutManager>();
            for (StaticContentLayoutManager sclm : statics) {
                if ("xsl-region-after".equals(((StaticContent) sclm.getFObj()).getFlowName())) {
                    out.add(sclm);
                }
            }
            return out;
        }
    }

    private static Made layOut(String fo, boolean word) throws Exception {
        File base = new File(".");
        FopFactoryBuilder plain = new FopFactoryBuilder(base.toURI());
        if (word) {
            plain.setWordLayout(WordLayoutTestSupport.settings());
        }
        final Made made = new Made();
        LayoutManagerMapping maker = new LayoutManagerMapping(plain.build().newFOUserAgent()) {
            @Override
            public PageSequenceLayoutManager makePageSequenceLayoutManager(AreaTreeHandler ath, PageSequence ps) {
                PageSequenceLayoutManager pslm = super.makePageSequenceLayoutManager(ath, ps);
                made.pageSequences.add(pslm);
                return pslm;
            }

            @Override
            public StaticContentLayoutManager makeStaticContentLayoutManager(PageSequenceLayoutManager pslm,
                    StaticContent sc, SideRegion reg) {
                StaticContentLayoutManager sclm = super.makeStaticContentLayoutManager(pslm, sc, reg);
                made.statics.add(sclm);
                return sclm;
            }

            @Override
            public StaticContentLayoutManager makeStaticContentLayoutManager(PageSequenceLayoutManager pslm,
                    StaticContent sc, org.apache.fop.area.Block block) {
                StaticContentLayoutManager sclm = super.makeStaticContentLayoutManager(pslm, sc, block);
                made.statics.add(sclm);
                return sclm;
            }
        };
        FopFactoryBuilder b = new FopFactoryBuilder(base.toURI()).setLayoutManagerMakerOverride(maker);
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        made.doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        return made;
    }
}
