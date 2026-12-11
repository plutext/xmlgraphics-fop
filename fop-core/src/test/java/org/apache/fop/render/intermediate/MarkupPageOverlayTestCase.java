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
 * Apache FOP 2.12: hook page-overlays, a page's overlay (fop/CR-082). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.area.AreaTreeModel;
import org.apache.fop.area.AreaTreeParser;
import org.apache.fop.area.RenderPagesModel;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;
import org.apache.fop.fo.pagination.PageSequence;
import org.apache.fop.fonts.FontInfo;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Hook {@code page-overlays} (fop/CR-082, docx4j CR-100 D8): a static content named
 * {@code docx4j-overlay-<page index>} is laid out on that page and drawn after its regions, inside its paint
 * transform, its text laid out by FOP; the body doesn't move; the area tree and the intermediate format carry it; in
 * a tagged PDF it is an artifact; one naming no page of its sequence, and a wrapped container in one, are warned of.
 */
public class MarkupPageOverlayTestCase {

    private static File fontFile;

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    @BeforeClass
    public static void font() {
        fontFile = new File("test/resources/fonts/ttf/DejaVuLGCSerif.ttf");
        Assume.assumeTrue("DejaVu LGC Serif in fop-core's test resources", fontFile.isFile());
    }

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_OVERLAYS));
    }

    @Test
    public void overlayNames() {
        assertTrue(PageSequence.isOverlayFlowName("docx4j-overlay-0"));
        assertTrue(PageSequence.isOverlayFlowName("docx4j-overlay-123456789"));
        assertFalse(PageSequence.isOverlayFlowName("docx4j-overlay-"));
        assertFalse(PageSequence.isOverlayFlowName("docx4j-overlay--1"));
        assertFalse(PageSequence.isOverlayFlowName("docx4j-overlay-1a"));
        assertFalse(PageSequence.isOverlayFlowName("docx4j-overlay-1234567890"));
        assertFalse(PageSequence.isOverlayFlowName("xsl-region-before"));
    }

    /**
     * Overlays on pages 0 and 1 of the first sequence and page 2 of the second, under a paint transform: each on its
     * page at Word's place, its text wrapped to its box; the body as without them; in FOP's layout and Word mode.
     */
    @Test
    public void eachOverlayIsDrawnOnItsPageAndTheBodyDoesNotMove() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            FopFactory factory = factory(word);
            List<double[]> without = glyphs(render(factory, fo(false, ""), MimeConstants.MIME_PDF, false, null));
            byte[] pdf = render(factory, fo(true, ""), MimeConstants.MIME_PDF, false, null);
            List<double[]> with = glyphs(pdf);
            List<double[]> overlay = bodyFirst(without, with);
            // each balloon on its page, at 0.75 * 560 = 420 from the left, under the transform
            String[] texts = textsByPage(pdf);
            assertTrue(texts[0], texts[0].contains("Balloon one"));
            assertTrue(texts[1], texts[1].contains("Balloon two") && !texts[1].contains("Balloon one"));
            assertTrue(texts[2], texts[2].contains("Balloon three"));
            double[] first = overlay.get(0);
            assertEquals(0, first[0], 0);
            assertEquals(420, first[1], 0.5);
            // the first balloon's text is wrapped to its box: more than one line
            double lastY = first[2];
            int lines = 1;
            for (double[] g : overlay) {
                if (g[0] == 0 && g[2] > lastY + 1) {
                    lines++;
                    lastY = g[2];
                }
            }
            assertTrue("word " + word + " lines " + lines, lines > 1);
        }
    }

    /** The area tree carries the overlays and its replay draws them; so does the intermediate format's. */
    @Test
    public void replaysDrawThem() throws Exception {
        FopFactory factory = factory(false);
        List<double[]> direct = glyphs(render(factory, fo(true, ""), MimeConstants.MIME_PDF, false, null));
        byte[] atBytes = render(factory, fo(true, ""), MimeConstants.MIME_FOP_AREA_TREE, false, null);
        String at = new String(atBytes, StandardCharsets.UTF_8);
        assertEquals(at, 3, count(at, "<overlay>"));
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AreaTreeModel model = new RenderPagesModel(ua, MimeConstants.MIME_PDF, new FontInfo(), out);
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(atBytes)),
                new SAXResult(new AreaTreeParser().getContentHandler(model, ua)));
        model.endDocument();
        assertSame(direct, glyphs(out.toByteArray()), 0.001);

        byte[] ifBytes = render(factory, fo(true, ""), MimeConstants.MIME_FOP_IF, false, null);
        FOUserAgent ua2 = factory.newFOUserAgent();
        IFDocumentHandler handler = factory.getRendererFactory().createDocumentHandler(ua2, MimeConstants.MIME_PDF);
        IFUtil.setupFonts(handler);
        ByteArrayOutputStream out2 = new ByteArrayOutputStream();
        handler.setResult(new StreamResult(out2));
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(ifBytes)),
                new SAXResult(new IFParser().getContentHandler(handler, ua2)));
        assertSame(direct, glyphs(out2.toByteArray()), 0.001);
    }

    /** A link in an overlay is a link, its rectangle under the transform. */
    @Test
    public void aLinkInAnOverlayFollowsTheTransform() throws Exception {
        byte[] pdf = render(factory(false), fo(true, "<fo:block><fo:basic-link external-destination=\"url(https://"
                + "example.org/)\">Linked balloon</fo:basic-link></fo:block>"), MimeConstants.MIME_PDF, false, null);
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDAnnotation link = null;
            for (PDAnnotation a : doc.getPage(0).getAnnotations()) {
                if ("Link".equals(a.getSubtype())) {
                    link = a;
                }
            }
            assertNotNull(link);
            assertEquals(420, link.getRectangle().getLowerLeftX(), 0.5);
            assertTrue(link.getRectangle().getUpperRightX() < 612);
        }
    }

    /** One naming a page outside its sequence is warned of and not drawn; a wrapped container in one moves nothing. */
    @Test
    public void misplacedAndWrappedAreWarned() throws Exception {
        FopFactory factory = factory(false);
        final List<String> events = new ArrayList<String>();
        EventListener listener = new EventListener() {
            public void processEvent(Event event) {
                String id = event.getEventID();
                if (id.endsWith("overlayNotPlaced") || id.endsWith("overlayWrapIgnored")) {
                    events.add(id.substring(id.lastIndexOf('.') + 1) + " " + event.getParam("flowName"));
                }
            }
        };
        String extra = "<fo:static-content flow-name=\"docx4j-overlay-7\"><fo:block>Nowhere</fo:block>"
                + "</fo:static-content>";
        String wrapped = "<fo:block-container absolute-position=\"fixed\" left=\"72pt\" top=\"72pt\" width=\"200pt\""
                + " height=\"100pt\" fox:wrap=\"square\"><fo:block>Wrapped</fo:block></fo:block-container>";
        String balloonTwo = "Balloon two</fo:block></fo:block-container>";
        byte[] pdf = render(factory, fo(true, "").replace("<!--first-->", extra)
                .replace(balloonTwo, balloonTwo + wrapped), MimeConstants.MIME_PDF, false, listener);
        assertTrue(events.toString(), events.contains("overlayNotPlaced docx4j-overlay-7"));
        assertTrue(events.toString(), events.contains("overlayWrapIgnored null"));
        String[] texts = textsByPage(pdf);
        assertFalse(String.join(" ", texts).contains("Nowhere"));
        assertTrue(texts[1], texts[1].contains("Wrapped"));
        bodyFirst(glyphs(render(factory, fo(false, ""), MimeConstants.MIME_PDF, false, null)), glyphs(pdf));
    }

    /** A flow-name that isn't an overlay's, mapped to no region, is refused as Apache refuses it. */
    @Test
    public void anOtherUnmappedNameIsRefused() throws Exception {
        String fo = fo(true, "").replace("docx4j-overlay-1\"", "docx4j-overlay-x\"");
        try {
            render(factory(false), fo, MimeConstants.MIME_PDF, false, null);
            fail("an unmapped flow-name");
        } catch (TransformerException e) {
            StringBuilder chain = new StringBuilder();
            for (Throwable t = e; t != null; t = t.getCause()) {
                chain.append(t).append(' ');
            }
            assertTrue(chain.toString(), chain.toString().contains("docx4j-overlay-x"));
        }
    }

    /** In a tagged PDF an overlay is an artifact, never a /Pagination one. */
    @Test
    public void inATaggedPdfItIsAnArtifact() throws Exception {
        FopFactory factory = factory(false);
        String without = content(render(factory, fo(false, ""), MimeConstants.MIME_PDF, true, null), 0);
        String with = content(render(factory, fo(true, ""), MimeConstants.MIME_PDF, true, null), 0);
        assertEquals(count(without, "/MCID"), count(with, "/MCID"));
        assertTrue(with, count(with, "/Artifact") > count(without, "/Artifact"));
        assertFalse(with, with.contains("/Pagination"));
    }

    /** An overlay on a blank page that force-page-count adds, and on a page-position="last" page. */
    @Test
    public void blankAndLastPagesTakeTheirs() throws Exception {
        String fo = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\">"
                + "<fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"rest\" page-width=\"612pt\" page-height=\"792pt\">"
                + "<fo:region-body margin=\"72pt\"/></fo:simple-page-master>"
                + "<fo:simple-page-master master-name=\"last\" page-width=\"612pt\" page-height=\"792pt\">"
                + "<fo:region-body margin=\"72pt\"/></fo:simple-page-master>"
                + "<fo:page-sequence-master master-name=\"psm\"><fo:repeatable-page-master-alternatives>"
                + "<fo:conditional-page-master-reference master-reference=\"last\" page-position=\"last\"/>"
                + "<fo:conditional-page-master-reference master-reference=\"rest\"/>"
                + "</fo:repeatable-page-master-alternatives></fo:page-sequence-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"psm\" force-page-count=\"even\" font-family=\"Test Serif\">"
                + "<fo:static-content flow-name=\"docx4j-overlay-0\"><fo:block-container absolute-position=\"fixed\""
                + " left=\"400pt\" top=\"72pt\" width=\"150pt\"><fo:block>Zero</fo:block></fo:block-container>"
                + "</fo:static-content>"
                + "<fo:static-content flow-name=\"docx4j-overlay-1\"><fo:block-container absolute-position=\"fixed\""
                + " left=\"400pt\" top=\"72pt\" width=\"150pt\"><fo:block>One</fo:block></fo:block-container>"
                + "</fo:static-content>"
                + "<fo:static-content flow-name=\"docx4j-overlay-2\"><fo:block-container absolute-position=\"fixed\""
                + " left=\"400pt\" top=\"72pt\" width=\"150pt\"><fo:block>Two</fo:block></fo:block-container>"
                + "</fo:static-content>"
                + "<fo:static-content flow-name=\"docx4j-overlay-3\"><fo:block-container absolute-position=\"fixed\""
                + " left=\"400pt\" top=\"72pt\" width=\"150pt\"><fo:block>Three</fo:block></fo:block-container>"
                + "</fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block>Page one</fo:block>"
                + "<fo:block break-before=\"page\">Page two</fo:block>"
                + "<fo:block break-before=\"page\">Page three, the last</fo:block></fo:flow></fo:page-sequence>"
                + "</fo:root>";
        String[] texts = textsByPage(render(factory(false), fo, MimeConstants.MIME_PDF, false, null));
        assertEquals(4, texts.length);
        assertTrue(texts[0], texts[0].contains("Zero"));
        assertTrue(texts[1], texts[1].contains("One"));
        assertTrue(texts[2], texts[2].contains("Two") && texts[2].contains("the last"));
        assertTrue(texts[3], texts[3].contains("Three"));
    }

    /**
     * Each page's glyphs without overlays are the first drawn on that page with them, where they are; the rest, the
     * overlays' glyphs, are returned.
     */
    private static List<double[]> bodyFirst(List<double[]> without, List<double[]> with) {
        List<double[]> rest = new ArrayList<double[]>();
        int i = 0;
        int j = 0;
        while (j < with.size()) {
            double[] w = with.get(j);
            if (i < without.size() && without.get(i)[0] == w[0]) {
                for (int k = 0; k < 4; k++) {
                    assertEquals("glyph " + i, without.get(i)[k], w[k], 0.001);
                }
                i++;
            } else {
                rest.add(w);
            }
            j++;
        }
        assertEquals(without.size(), i);
        return rest;
    }

    private static void assertSame(List<double[]> a, List<double[]> b, double tolerance) {
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < 3; j++) { // positions: a replay's text extraction can read a ligature as one char
                assertEquals("glyph " + i, a.get(i)[j], b.get(i)[j], tolerance);
            }
        }
    }

    /**
     * Two sequences under a paint transform of 0.75: pages 0 and 1, then page 2; with overlays, a balloon on each, the
     * first wrapping; extra content goes into page 0's balloon; {@code <!--first-->} marks where more static
     * content may go in the first sequence.
     */
    private static String fo(boolean overlays, String extra) {
        String master = "docx4j:paint-transform=\"0.75 0 99\" docx4j:markup-pane=\"549 0 258 792\"";
        String o0 = !overlays ? "" : "<fo:static-content flow-name=\"docx4j-overlay-0\"><fo:block-container"
                + " absolute-position=\"fixed\" left=\"560pt\" top=\"72pt\" width=\"200pt\">"
                + "<fo:block font-size=\"9pt\">"
                + "Balloon one, whose text is long enough to wrap within the width of its box</fo:block>" + extra
                + "</fo:block-container></fo:static-content>";
        String o1 = !overlays ? "" : "<fo:static-content flow-name=\"docx4j-overlay-1\"><fo:block-container"
                + " absolute-position=\"fixed\" left=\"560pt\" top=\"200pt\" width=\"200pt\"><fo:block>Balloon two"
                + "</fo:block></fo:block-container></fo:static-content>";
        String o2 = !overlays ? "" : "<fo:static-content flow-name=\"docx4j-overlay-2\"><fo:block-container"
                + " absolute-position=\"fixed\" left=\"560pt\" top=\"300pt\" width=\"200pt\"><fo:block>Balloon three"
                + "</fo:block></fo:block-container></fo:static-content>";
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            body.append("<fo:block>Body paragraph ").append(i).append(" with words enough to fill a line of the"
                    + " page and run on to a second one.</fo:block>");
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"612pt\""
                + " page-height=\"792pt\" " + master + "><fo:region-body margin=\"72pt\"/>"
                + "</fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\" font-family=\"Test Serif\" font-size=\"11pt\">"
                + o0 + o1 + "<!--first-->"
                + "<fo:flow flow-name=\"xsl-region-body\">" + body
                + "<fo:block break-before=\"page\">Page two's body</fo:block></fo:flow></fo:page-sequence>"
                + "<fo:page-sequence master-reference=\"p\" font-family=\"Test Serif\" font-size=\"11pt\">" + o2
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block>Second sequence's body</fo:block></fo:flow>"
                + "</fo:page-sequence></fo:root>";
    }

    private static FopFactory factory(boolean word) throws Exception {
        File conf = File.createTempFile("fop", ".xml");
        conf.deleteOnExit();
        String fonts = "<fonts><font embed-url=\"" + fontFile.toURI() + "\">"
                + "<font-triplet name=\"Test Serif\" style=\"normal\" weight=\"normal\"/></font></fonts>";
        Files.write(conf.toPath(), ("<fop version=\"1.0\"><use-cache>false</use-cache><renderers>"
                + "<renderer mime=\"application/pdf\">" + fonts + "</renderer>"
                + "<renderer mime=\"application/X-fop-intermediate-format\">" + fonts + "</renderer>"
                + "<renderer mime=\"application/X-fop-areatree\">" + fonts + "</renderer>"
                + "</renderers></fop>").getBytes(StandardCharsets.UTF_8));
        FopFactoryBuilder b = new FopConfParser(conf).getFopFactoryBuilder();
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        return b.build();
    }

    private static byte[] render(FopFactory factory, String fo, String mime, boolean accessibility,
            EventListener listener) throws Exception {
        FOUserAgent ua = factory.newFOUserAgent();
        ua.setAccessibility(accessibility);
        if (listener != null) {
            ua.getEventBroadcaster().addEventListener(listener);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(mime, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        return out.toByteArray();
    }

    /** Each glyph as {page, x, y from the page's top, char}, in reading order. */
    private static List<double[]> glyphs(byte[] pdf) throws IOException {
        final List<double[]> glyphs = new ArrayList<double[]>();
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            for (int i = 0; i < doc.getNumberOfPages(); i++) {
                final int page = i;
                PDFTextStripper stripper = new PDFTextStripper() {
                    @Override
                    protected void writeString(String text, List<TextPosition> positions) throws IOException {
                        for (TextPosition p : positions) {
                            glyphs.add(new double[] {page, p.getXDirAdj(), p.getYDirAdj(), p.getUnicode().charAt(0)});
                        }
                    }
                };
                stripper.setSortByPosition(false);
                stripper.setStartPage(i + 1);
                stripper.setEndPage(i + 1);
                stripper.getText(doc);
            }
        }
        return glyphs;
    }

    private static String[] textsByPage(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            String[] texts = new String[doc.getNumberOfPages()];
            for (int i = 0; i < texts.length; i++) {
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setStartPage(i + 1);
                stripper.setEndPage(i + 1);
                texts[i] = stripper.getText(doc);
            }
            return texts;
        }
    }

    private static String content(byte[] pdf, int pageIndex) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDPage page = doc.getPage(pageIndex);
            try (InputStream in = page.getContents()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0;) {
                    out.write(buf, 0, n);
                }
                return new String(out.toByteArray(), StandardCharsets.ISO_8859_1);
            }
        }
    }

    private static int count(String s, String what) {
        int n = 0;
        for (int i = s.indexOf(what); i >= 0; i = s.indexOf(what, i + 1)) {
            n++;
        }
        return n;
    }
}
