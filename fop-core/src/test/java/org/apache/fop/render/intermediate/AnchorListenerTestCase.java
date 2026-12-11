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
 * Apache FOP 2.12: hook anchor-positions, the anchor listener (fop/CR-082). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.xml.transform.Transformer;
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

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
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
import org.apache.fop.docx4j.AnchorKeys;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.fonts.FontInfo;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Hook {@code anchor-positions} (fop/CR-082, docx4j CR-100 D8): the anchor listener is told where each id was drawn,
 * once, with its page, its x and its line (an inline) or its box (a block), in points on the page before the page's
 * paint transform; a comment's marker ({@code docx4j:anchor="true"}) adds nothing to its line, in FOP's layout and in
 * Word mode.
 */
public class AnchorListenerTestCase {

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

    /** Records the listener's calls, by id. */
    static final class Recorder implements Consumer<Map<String, Object>> {
        final Map<String, Map<String, Object>> byId = new LinkedHashMap<String, Map<String, Object>>();
        int calls;

        public void accept(Map<String, Object> m) {
            calls++;
            byId.put((String) m.get(AnchorKeys.ID), m);
        }

        Map<String, Object> get(String id) {
            Map<String, Object> m = byId.get(id);
            assertNotNull(id + " in " + byId.keySet(), m);
            return m;
        }
    }

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.ANCHOR_POSITIONS));
    }

    /** Markers mid-line, across lines, alone in a block, on a split row's next page; and a block's box. */
    @Test
    public void eachIdIsToldOnceWhereItWasDrawn() throws Exception {
        Recorder r = new Recorder();
        byte[] pdf = render(factory(false), fo(""), MimeConstants.MIME_PDF, r);
        Map<String, Object> s = r.get("s");
        assertEquals(AnchorKeys.KIND_INLINE, s.get(AnchorKeys.KIND));
        assertEquals(0, s.get(AnchorKeys.PAGE_INDEX));
        assertEquals(0, s.get(AnchorKeys.PAGE_SEQUENCE));
        assertEquals(Boolean.TRUE, s.get(AnchorKeys.UPRIGHT));
        assertEquals(Boolean.FALSE, s.get(AnchorKeys.LINE_START));
        // the body's first line: its top at the region's top, 14pt line-height
        assertEquals(72, (Double) s.get(AnchorKeys.LINE_TOP), 0.001);
        assertEquals(86, (Double) s.get(AnchorKeys.LINE_BOTTOM), 0.001);
        double ct = (Double) s.get(AnchorKeys.LINE_CONTENT_TOP);
        double cb = (Double) s.get(AnchorKeys.LINE_CONTENT_BOTTOM);
        assertTrue(ct > 72 && cb < 86 && cb > ct);
        // x is where the next glyph starts: "Marked" after the marker
        assertEquals(glyphX(pdf, 0, "Marked"), (Double) s.get(AnchorKeys.X), 0.01);

        Map<String, Object> e = r.get("e");
        assertTrue((Double) e.get(AnchorKeys.LINE_TOP) > (Double) s.get(AnchorKeys.LINE_TOP));

        Map<String, Object> alone = r.get("alone");
        assertEquals(Boolean.TRUE, alone.get(AnchorKeys.LINE_START));
        assertEquals(72, (Double) alone.get(AnchorKeys.X), 0.001);

        Map<String, Object> row = r.get("row");
        assertEquals(1, row.get(AnchorKeys.PAGE_INDEX));
        assertEquals(glyphX(pdf, 1, "Continued"), (Double) row.get(AnchorKeys.X), 0.01);

        Map<String, Object> box = r.get("box");
        assertEquals(AnchorKeys.KIND_BLOCK, box.get(AnchorKeys.KIND));
        assertEquals(72, (Double) box.get(AnchorKeys.X), 0.001);
        assertTrue((Double) box.get(AnchorKeys.BOTTOM) > (Double) box.get(AnchorKeys.TOP));

        assertEquals(r.byId.size(), r.calls);
    }

    /** Under a page's paint transform the positions are the same: before it. */
    @Test
    public void positionsAreBeforeThePaintTransform() throws Exception {
        Recorder plain = new Recorder();
        render(factory(false), fo(""), MimeConstants.MIME_PDF, plain);
        Recorder scaled = new Recorder();
        render(factory(false), fo("docx4j:paint-transform=\"0.75 0.96 99\""), MimeConstants.MIME_PDF, scaled);
        assertEquals(plain.byId.keySet(), scaled.byId.keySet());
        for (String id : plain.byId.keySet()) {
            for (Map.Entry<String, Object> e : plain.byId.get(id).entrySet()) {
                Object v = scaled.byId.get(id).get(e.getKey());
                if (e.getValue() instanceof Double) {
                    assertEquals(id + " " + e.getKey(), (Double) e.getValue(), (Double) v, 0.001);
                } else {
                    assertEquals(id + " " + e.getKey(), e.getValue(), v);
                }
            }
        }
    }

    /** The intermediate format is told; its replay has no areas and isn't; the area tree's replay is. */
    @Test
    public void whichRendersTellIt() throws Exception {
        FopFactory factory = factory(false);
        Recorder direct = new Recorder();
        byte[] ifBytes = render(factory, fo(""), MimeConstants.MIME_FOP_IF, direct);
        assertTrue(direct.byId.containsKey("s"));

        Recorder replay = new Recorder();
        FOUserAgent ua = factory.newFOUserAgent();
        ua.setAnchorListener(replay);
        IFDocumentHandler handler = factory.getRendererFactory().createDocumentHandler(ua, MimeConstants.MIME_PDF);
        IFUtil.setupFonts(handler);
        handler.setResult(new StreamResult(new ByteArrayOutputStream()));
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(ifBytes)),
                new SAXResult(new IFParser().getContentHandler(handler, ua)));
        assertEquals(0, replay.calls);

        byte[] atBytes = render(factory, fo(""), MimeConstants.MIME_FOP_AREA_TREE, null);
        Recorder at = new Recorder();
        FOUserAgent ua2 = factory.newFOUserAgent();
        ua2.setAnchorListener(at);
        AreaTreeModel model = new RenderPagesModel(ua2, MimeConstants.MIME_PDF, new FontInfo(),
                new ByteArrayOutputStream());
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(atBytes)),
                new SAXResult(new AreaTreeParser().getContentHandler(model, ua2)));
        model.endDocument();
        assertEquals(direct.byId.keySet(), at.byId.keySet());
        assertEquals((Double) direct.get("s").get(AnchorKeys.X), (Double) at.get("s").get(AnchorKeys.X), 0.001);
        assertEquals((Double) direct.get("row").get(AnchorKeys.LINE_TOP),
                (Double) at.get("row").get(AnchorKeys.LINE_TOP), 0.001);
    }

    /** A listener that throws is called no more in that render, and the render completes. */
    @Test
    public void aFailingListenerIsDropped() throws Exception {
        final int[] calls = {0};
        byte[] pdf = render(factory(false), fo(""), MimeConstants.MIME_PDF, new Consumer<Map<String, Object>>() {
            public void accept(Map<String, Object> m) {
                calls[0]++;
                throw new IllegalStateException("listener failed");
            }
        });
        assertEquals(1, calls[0]);
        assertTrue(text(pdf).contains("Continued"));
    }

    /** No listener: nothing changes, and the PDF is the same as with one. */
    @Test
    public void theListenerChangesNothingDrawn() throws Exception {
        FopFactory factory = factory(false);
        assertEquals(glyphs(render(factory, fo(""), MimeConstants.MIME_PDF, null)),
                glyphs(render(factory, fo(""), MimeConstants.MIME_PDF, new Recorder())));
    }

    /**
     * A marker inside a run of a smaller font than the run's parent adds nothing to the line's height: every glyph
     * where it is without the markers, in FOP's layout and in Word mode; and in Word mode letter-spaced too, which
     * recounts a word's letter spaces. (In FOP's own layout a marker between letter-spaced runs takes a join's letter
     * space, as a following word would: a known limit there, CR-082 §12.)
     */
    @Test
    public void markersMoveNothing() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            FopFactory factory = factory(word);
            assertEquals("word mode " + word, glyphs(render(factory, runs(false, false), MimeConstants.MIME_PDF, null)),
                    glyphs(render(factory, runs(true, false), MimeConstants.MIME_PDF, null)));
        }
        FopFactory word = factory(true);
        assertEquals(glyphs(render(word, runs(false, true), MimeConstants.MIME_PDF, null)),
                glyphs(render(word, runs(true, true), MimeConstants.MIME_PDF, null)));
    }

    /**
     * A run's trailing space before a marker keeps its width (docx4j-76's gate x685): the shapes docx4j writes, a
     * marker after a run ending in a space, markers after the next run's text before its closing space, and preserved
     * spaces. FOP's white-space handling had left the first run's trailing space pending to the block's end, where it
     * was removed as if before a linefeed, whether or not the wrappers were markers (fop/CR-082 §13).
     */
    @Test
    public void aSpaceBeforeAMarkerKeepsItsWidth() throws Exception {
        String m = "<fo:wrapper id=\"%s\" docx4j:anchor=\"true\"/>";
        String[][] shapes = {
            // 5253: a marker closing an outer inline whose run ends with a space
            {"<fo:inline><fo:inline>relationships. </fo:inline>" + String.format(m, "a") + "</fo:inline>"
                + "<fo:inline><fo:inline>Facilitating learning.</fo:inline></fo:inline>", ""},
            // 10848: an end marker before the paragraph's closing space, after the next run's text
            {"<fo:inline>bright and a </fo:inline><fo:inline>healthy life." + String.format(m, "b") + " </fo:inline>",
                ""},
            // 8061e5912f: preserved spaces, then markers after the next run's text
            {"<fo:inline>Ouch         </fo:inline><fo:inline>." + String.format(m, "c") + String.format(m, "d")
                + "         </fo:inline>", " white-space-collapse=\"false\""},
        };
        for (boolean word : new boolean[] {false, true}) {
            FopFactory factory = factory(word);
            for (String[] shape : shapes) {
                String marked = block(shape[0], shape[1]);
                String unmarked = block(shape[0].replaceAll("<fo:wrapper [^>]*/>", ""), shape[1]);
                assertEquals("word mode " + word + ": " + shape[0],
                        glyphs(render(factory, unmarked, MimeConstants.MIME_PDF, null)),
                        glyphs(render(factory, marked, MimeConstants.MIME_PDF, null)));
            }
        }
    }

    private static String block(String content, String blockAttrs) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"300pt\""
                + " page-height=\"400pt\"><fo:region-body margin=\"20pt\"/>"
                + "</fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\" font-family=\"Test Serif\" font-size=\"10pt\">"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block" + blockAttrs + ">" + content
                + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    /** Without docx4j:anchor the wrapper's box takes its parent's font, as Apache's: the line grows. */
    @Test
    public void anUnmarkedWrapperIsApaches() throws Exception {
        FopFactory factory = factory(false);
        String unmarked = runs(false, false);
        String plainWrappers = runs(true, false).replace(" docx4j:anchor=\"true\"", "");
        assertFalse(glyphs(render(factory, unmarked, MimeConstants.MIME_PDF, null))
                .equals(glyphs(render(factory, plainWrappers, MimeConstants.MIME_PDF, null))));
    }

    /**
     * A body: a paragraph with a start marker mid-line and an end marker on its second line, a block holding only a
     * marker, a block with an id, and a table whose one row runs onto page 2 with a marker there.
     */
    private static String fo(String masterAttrs) {
        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            rows.append("<fo:block>Row line ").append(i).append("</fo:block>");
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"612pt\""
                + " page-height=\"792pt\" " + masterAttrs + "><fo:region-body margin=\"72pt\"/>"
                + "</fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\" font-family=\"Test Serif\" font-size=\"11pt\""
                + " line-height=\"14pt\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block>First words <fo:wrapper id=\"s\" docx4j:anchor=\"true\"/>Marked text that runs on"
                + " long enough to fill this line and reach the next one, where the range<fo:wrapper id=\"e\""
                + " docx4j:anchor=\"true\"/> ends.</fo:block>"
                + "<fo:block><fo:wrapper id=\"alone\" docx4j:anchor=\"true\"/></fo:block>"
                + "<fo:block id=\"box\" border=\"1pt solid black\">A block with an id</fo:block>"
                + "<fo:table width=\"100%\" table-layout=\"fixed\"><fo:table-column column-width=\"100%\"/>"
                + "<fo:table-body><fo:table-row><fo:table-cell>" + rows
                + "<fo:block><fo:wrapper id=\"row\" docx4j:anchor=\"true\"/>Continued on the next page</fo:block>"
                + "</fo:table-cell></fo:table-row></fo:table-body></fo:table>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** Runs of 8pt text in a 14pt inline of an 8pt paragraph, with or without markers between and inside them. */
    private static String runs(boolean markers, boolean letterSpaced) {
        String m = markers ? "<fo:wrapper id=\"m%d\" docx4j:anchor=\"true\"/>" : "";
        String ls = letterSpaced ? " letter-spacing=\"1pt\"" : "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            b.append("<fo:inline font-size=\"8pt\"").append(ls).append(">run ").append(i).append(" text")
                    .append(String.format(m, 2 * i)).append(" more</fo:inline>")
                    .append(String.format(m, 2 * i + 1));
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"300pt\""
                + " page-height=\"400pt\"><fo:region-body margin=\"20pt\"/>"
                + "</fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\" font-family=\"Test Serif\" font-size=\"8pt\">"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block><fo:inline font-size=\"14pt\">" + b
                + "</fo:inline></fo:block><fo:block>After</fo:block></fo:flow></fo:page-sequence></fo:root>";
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

    private static byte[] render(FopFactory factory, String fo, String mime, Consumer<Map<String, Object>> listener)
            throws Exception {
        FOUserAgent ua = factory.newFOUserAgent();
        ua.setAnchorListener(listener);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(mime, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        return out.toByteArray();
    }

    private static String text(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    /** Every glyph as "page char x y", rounded to 0.001pt. */
    private static List<String> glyphs(byte[] pdf) throws IOException {
        final List<String> out = new ArrayList<String>();
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            for (int i = 0; i < doc.getNumberOfPages(); i++) {
                final int page = i;
                PDFTextStripper stripper = new PDFTextStripper() {
                    @Override
                    protected void writeString(String s, List<TextPosition> positions) throws IOException {
                        for (TextPosition p : positions) {
                            out.add(String.format(java.util.Locale.ROOT, "%d %s %.3f %.3f", page, p.getUnicode(),
                                    p.getXDirAdj(), p.getYDirAdj()));
                        }
                    }
                };
                stripper.setSortByPosition(false);
                stripper.setStartPage(i + 1);
                stripper.setEndPage(i + 1);
                stripper.getText(doc);
            }
        }
        return out;
    }

    /** The x of the first glyph of a word on a page. */
    private static double glyphX(byte[] pdf, final int pageIndex, final String word) throws IOException {
        final double[] x = {Double.NaN};
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper() {
                @Override
                protected void writeString(String s, List<TextPosition> positions) throws IOException {
                    StringBuilder sb = new StringBuilder();
                    for (TextPosition p : positions) {
                        sb.append(p.getUnicode());
                    }
                    int at = sb.indexOf(word);
                    if (Double.isNaN(x[0]) && at >= 0) {
                        x[0] = positions.get(at).getXDirAdj();
                    }
                }
            };
            stripper.setStartPage(pageIndex + 1);
            stripper.setEndPage(pageIndex + 1);
            stripper.getText(doc);
        }
        return x[0];
    }
}
