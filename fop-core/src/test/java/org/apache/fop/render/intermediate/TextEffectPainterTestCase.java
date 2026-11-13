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
 * Apache FOP 2.12: the text-effect painter (fop/CR-043). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.docx4j.TextEffectKeys;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * The text-effect painter (hook {@code text-effects}, fop/CR-043): called once under and once over each group of a
 * run's text on a line in one font, with the font file's glyph ids at the positions the PDF painter draws them; its
 * SVG drawn as an artifact; the text drawn invisibly where it drew the glyphs, in PDF (mode 3), Java2D (not drawn)
 * and the intermediate format (an attribute read back). DejaVu LGC Serif, from fop-core's test resources.
 */
public class TextEffectPainterTestCase {

    private static final String NS = "xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\"";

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

    /** A painter that records its calls and draws a small rectangle, saying it drew the glyphs. */
    static final class Recorder implements BiFunction<String, Map<String, Object>, Map<String, Object>> {
        final List<String> ids = new ArrayList<String>();
        final List<Map<String, Object>> calls = new ArrayList<Map<String, Object>>();
        boolean glyphsDrawn = true;
        boolean decorationsDrawn;
        boolean draws = true;

        public Map<String, Object> apply(String id, Map<String, Object> run) {
            ids.add(id);
            calls.add(run);
            Map<String, Object> r = new HashMap<String, Object>();
            if (draws) {
                r.put(TextEffectKeys.SVG, svg());
                r.put(TextEffectKeys.RECT, new Rectangle2D.Double(0, -10, 20, 12));
            }
            if (TextEffectKeys.PHASE_UNDER.equals(run.get(TextEffectKeys.PHASE))) {
                r.put(TextEffectKeys.GLYPHS_DRAWN, glyphsDrawn);
                r.put(TextEffectKeys.DECORATIONS_DRAWN, decorationsDrawn);
            }
            return r;
        }

        Map<String, Object> under(int group) {
            Map<String, Object> m = calls.get(2 * group);
            assertEquals(TextEffectKeys.PHASE_UNDER, m.get(TextEffectKeys.PHASE));
            assertEquals(TextEffectKeys.PHASE_OVER, calls.get(2 * group + 1).get(TextEffectKeys.PHASE));
            return m;
        }
    }

    private static Document svg() {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(true);
            String s = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"20\" height=\"12\" viewBox=\"0 0 20 12\">"
                    + "<rect width=\"20\" height=\"12\" fill=\"#ff0000\"/></svg>";
            return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String fo(String blockAttrs, String content) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" " + NS + ">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"300pt\" "
                + "page-height=\"300pt\" margin=\"20pt\"><fo:region-body/></fo:simple-page-master>"
                + "</fo:layout-master-set><fo:page-sequence master-reference=\"m\" language=\"en\">"
                + "<fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block font-family=\"Test Serif\" font-size=\"12pt\" " + blockAttrs + ">" + content
                + "</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static FopFactory factory(boolean word) throws Exception {
        File conf = File.createTempFile("fop", ".xml");
        conf.deleteOnExit();
        String fonts = "<fonts><font embed-url=\"" + fontFile.toURI() + "\" kerning=\"yes\">"
                + "<font-triplet name=\"Test Serif\" style=\"normal\" weight=\"normal\"/></font></fonts>";
        Files.write(conf.toPath(), ("<fop version=\"1.0\"><use-cache>false</use-cache><renderers>"
                + "<renderer mime=\"application/pdf\">" + fonts + "</renderer>"
                + "<renderer mime=\"image/png\">" + fonts + "</renderer>"
                + "<renderer mime=\"application/X-fop-intermediate-format\">" + fonts + "</renderer>"
                + "</renderers></fop>").getBytes(StandardCharsets.UTF_8));
        FopFactoryBuilder b = new FopConfParser(conf).getFopFactoryBuilder();
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        return b.build();
    }

    private static byte[] render(String fo, String mime, BiFunction<String, Map<String, Object>,
            Map<String, Object>> painter, boolean accessibility) throws Exception {
        return render(factory(false), fo, mime, painter, accessibility);
    }

    private static byte[] render(FopFactory factory, String fo, String mime, BiFunction<String, Map<String, Object>,
            Map<String, Object>> painter, boolean accessibility) throws Exception {
        FOUserAgent ua = factory.newFOUserAgent();
        ua.setAccessibility(accessibility);
        ua.setTextEffectPainter(painter);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(mime, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        return out.toByteArray();
    }

    /** The first page's content streams, decoded. */
    private static String content(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDPage page = doc.getPage(0);
            try (InputStream in = page.getContents()) {
                return new String(readAll(in), StandardCharsets.ISO_8859_1);
            }
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0;) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static String text(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    /** The x of each glyph of the first occurrence of a word, as PDFBox reads them from the page. */
    private static double[] glyphXs(byte[] pdf, final String word) throws IOException {
        final List<Double> xs = new ArrayList<Double>();
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper() {
                @Override
                protected void writeString(String text, List<TextPosition> positions) throws IOException {
                    StringBuilder sb = new StringBuilder();
                    for (TextPosition p : positions) {
                        sb.append(p.getUnicode());
                    }
                    int at = sb.indexOf(word);
                    if (xs.isEmpty() && at >= 0) {
                        for (int i = at; i < at + word.length(); i++) {
                            xs.add((double) positions.get(i).getXDirAdj());
                        }
                    }
                }
            };
            stripper.setSortByPosition(false);
            stripper.getText(doc);
        }
        double[] a = new double[xs.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = xs.get(i);
        }
        return a;
    }

    private static final String RUN = "Plain <fo:inline docx4j:text-effect=\"fx1\">Shadow</fo:inline> end";

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.TEXT_EFFECTS));
    }

    /** One under and one over call, with the run's text, the font file's glyph ids and its file. */
    @Test
    public void oneCallPairWithTheFilesGlyphIds() throws Exception {
        Recorder r = new Recorder();
        render(fo("", RUN), MimeConstants.MIME_PDF, r, false);
        assertEquals(2, r.calls.size());
        assertEquals("fx1", r.ids.get(0));
        Map<String, Object> m = r.under(0);
        assertEquals("Shadow", m.get(TextEffectKeys.TEXT));
        assertEquals(fontFile.toURI(), m.get(TextEffectKeys.FONT_URI));
        assertEquals(12.0, (Double) m.get(TextEffectKeys.FONT_SIZE), 0);
        java.awt.Font awt = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, fontFile);
        GlyphVector gv = awt.createGlyphVector(new FontRenderContext(null, false, false), "Shadow");
        int[] expected = new int[gv.getNumGlyphs()];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = gv.getGlyphCode(i);
        }
        assertArrayEquals(expected, (int[]) m.get(TextEffectKeys.GLYPHS));
        assertEquals(Boolean.FALSE, m.get(TextEffectKeys.RTL));
        Rectangle2D frame = (Rectangle2D) m.get(TextEffectKeys.FRAME);
        assertEquals(0, frame.getX(), 0);
        assertTrue(frame.getWidth() > 30);
    }

    /** The glyphs' positions are where the PDF has them: plain, letter-spaced, justified, and kerned. */
    @Test
    public void thePositionsAreThePdfs() throws Exception {
        String[] shapes = {
            RUN,
            "Plain <fo:inline docx4j:text-effect=\"fx1\" letter-spacing=\"1.5pt\">Shadow</fo:inline> end",
            "<fo:inline docx4j:text-effect=\"fx1\">AVATAR WAVE Shadow</fo:inline> end",
            "Plain <fo:inline docx4j:text-effect=\"fx1\"><fo:inline>Sha</fo:inline><fo:inline>dow</fo:inline>"
                + "</fo:inline> end",
        };
        String[] words = {"Shadow", "Shadow", "AVATAR WAVE Shadow", "Shadow"};
        for (int s = 0; s < shapes.length; s++) {
            for (String attrs : new String[] {"", "text-align=\"justify\" text-align-last=\"justify\""}) {
                Recorder r = new Recorder();
                r.glyphsDrawn = false;
                byte[] pdf = render(fo(attrs, shapes[s]), MimeConstants.MIME_PDF, r, false);
                double[] painter = (double[]) r.under(0).get(TextEffectKeys.X);
                double[] page = glyphXs(pdf, words[s]);
                assertEquals(words[s].length(), page.length);
                for (int i = 0; i < page.length; i++) {
                    assertEquals(shapes[s] + " " + attrs + " glyph " + i, page[i] - page[0], painter[i] - painter[0],
                            0.01);
                }
            }
        }
    }

    /** The text the painter drew is drawn in mode 3, the next text in mode 0, and both are still text. */
    @Test
    public void theTextIsInvisibleAndStillText() throws Exception {
        byte[] pdf = render(fo("", RUN), MimeConstants.MIME_PDF, new Recorder(), false);
        String c = content(pdf);
        // the painter's drawing, twice (under and over), its red rectangle filled before the text
        assertEquals(c, 2, count(c, "1 0 0 rg"));
        assertTrue(c, c.indexOf("1 0 0 rg") < c.indexOf("3 Tr"));
        int three = c.indexOf("3 Tr");
        assertTrue(c, three > 0);
        assertTrue(c, c.indexOf("0 Tr", three) > three);
        assertTrue(text(pdf).contains("Plain Shadow end"));
    }

    /** A painter that draws no glyphs leaves the text visible. */
    @Test
    public void noGlyphsDrawnLeavesTheTextVisible() throws Exception {
        Recorder r = new Recorder();
        r.glyphsDrawn = false;
        assertFalse(content(render(fo("", RUN), MimeConstants.MIME_PDF, r, false)).contains("3 Tr"));
    }

    /** Without a painter, the run's id changes nothing on the page. */
    @Test
    public void withoutAPainterNothingChanges() throws Exception {
        assertEquals(content(render(fo("", "Plain <fo:inline>Shadow</fo:inline> end"), MimeConstants.MIME_PDF, null,
                false)), content(render(fo("", RUN), MimeConstants.MIME_PDF, null, false)));
    }

    /** With accessibility on, the painter's drawing is an artifact, and no Figure is made of it. */
    @Test
    public void theDrawingIsAnArtifact() throws Exception {
        byte[] pdf = render(fo("", RUN), MimeConstants.MIME_PDF, new Recorder(), true);
        String c = content(pdf);
        assertTrue(c, c.contains("/Artifact\nBMC"));
        assertTrue(c, c.contains("/MCID"));
        String raw = new String(pdf, StandardCharsets.ISO_8859_1);
        assertFalse(raw.contains("/Figure"));
        assertTrue(text(pdf).contains("Shadow"));
    }

    /** A run split by a tab (a leader) is one group; two runs with one id are two. */
    @Test
    public void groupsAreRunsOnALine() throws Exception {
        Recorder r = new Recorder();
        render(fo("", "<fo:inline docx4j:text-effect=\"fx1\">ab<fo:leader leader-length=\"20pt\"/>cd</fo:inline>"),
                MimeConstants.MIME_PDF, r, false);
        assertEquals(2, r.calls.size());
        Map<String, Object> m = r.under(0);
        assertEquals("abcd", m.get(TextEffectKeys.TEXT));
        double[][] spans = (double[][]) m.get(TextEffectKeys.TEXT_SPANS);
        assertEquals(2, spans.length);
        double[] x = (double[]) m.get(TextEffectKeys.X);
        assertEquals(spans[1][0], x[2], 0.001);
        assertTrue(spans[1][0] >= spans[0][1] + 20 - 0.001);
        Rectangle2D frame = (Rectangle2D) m.get(TextEffectKeys.FRAME);
        assertEquals(spans[1][0] + spans[1][1], frame.getWidth(), 0.001);

        Recorder two = new Recorder();
        render(fo("", "<fo:inline docx4j:text-effect=\"fx1\">ab</fo:inline><fo:inline docx4j:text-effect=\"fx2\">cd"
                + "</fo:inline>"), MimeConstants.MIME_PDF, two, false);
        assertEquals(4, two.calls.size());
        assertEquals("ab", two.under(0).get(TextEffectKeys.TEXT));
        assertEquals("cd", two.under(1).get(TextEffectKeys.TEXT));
    }

    /**
     * docx4j's run: an outer inline with the id, an inner inline per chunk of text, a leader for a tab (wb80-12). The
     * run on its line is one group across the chunks and the tab, as Word's frame is (fop/CR-043 §10).
     */
    @Test
    public void aRunInChunksIsOneGroup() throws Exception {
        Recorder r = new Recorder();
        render(fo("", "<fo:inline docx4j:text-effect=\"fx12\"><fo:inline>before</fo:inline>"
                + "<fo:leader leader-length=\"30pt\"/><fo:inline>after the tab</fo:inline></fo:inline>"
                + "<fo:inline> and plain words</fo:inline>"), MimeConstants.MIME_PDF, r, false);
        assertEquals(2, r.calls.size());
        Map<String, Object> m = r.under(0);
        assertEquals("beforeafter the tab", m.get(TextEffectKeys.TEXT));
        double[][] spans = (double[][]) m.get(TextEffectKeys.TEXT_SPANS);
        assertEquals(2, spans.length);
        assertTrue(spans[1][0] >= spans[0][1] + 30 - 0.001);
        assertEquals(spans[1][0], ((double[]) m.get(TextEffectKeys.X))[6], 0.001);
        assertEquals(spans[1][0] + spans[1][1], ((Rectangle2D) m.get(TextEffectKeys.FRAME)).getWidth(), 0.001);

        // syllables in chunks (docx4j splits a run at its soft hyphens): one group
        Recorder syllables = new Recorder();
        render(fo("", "<fo:inline docx4j:text-effect=\"fx23\"><fo:inline>Sha</fo:inline><fo:inline>dow</fo:inline>"
                + "<fo:inline>ing</fo:inline></fo:inline>"), MimeConstants.MIME_PDF, syllables, false);
        assertEquals(2, syllables.calls.size());
        assertEquals("Shadowing", syllables.under(0).get(TextEffectKeys.TEXT));
    }

    /** In Word mode a tab with no leader is a text area holding a space, with no id (WordLeaders): the run's group
     *  goes on across it (wb80-12 as docx4j writes it). */
    @Test
    public void aWordModeTabInARunIsInItsGroup() throws Exception {
        Recorder r = new Recorder();
        render(factory(true), fo("line-height=\"14pt\" docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" "
                + "docx4j:line-rule=\"auto\" docx4j:tabs=\"2880:0:0\" docx4j:tab-default=\"720\" "
                + "docx4j:tab-ind=\"0:0\"", "<fo:inline docx4j:text-effect=\"fx12\"><fo:inline>before</fo:inline>"
                + "<fo:leader docx4j:tab=\"1\" leader-length=\"0pt\" leader-pattern=\"space\"/>"
                + "<fo:inline>after the tab</fo:inline></fo:inline>"), MimeConstants.MIME_PDF, r, false);
        assertEquals(2, r.calls.size());
        assertEquals("beforeafter the tab", r.under(0).get(TextEffectKeys.TEXT));
        assertEquals(144.0, ((double[][]) r.under(0).get(TextEffectKeys.TEXT_SPANS))[1][0], 0.5);
    }

    /** A font change inside a run starts a group of its own (wb82-24, -25: a fallback's part has its own frame). */
    @Test
    public void aFontChangeInARunStartsAGroup() throws Exception {
        Recorder r = new Recorder();
        render(fo("", "<fo:inline docx4j:text-effect=\"fx24\"><fo:inline>ab</fo:inline>"
                + "<fo:inline font-family=\"Courier\">cd</fo:inline><fo:inline>ef</fo:inline></fo:inline>"),
                MimeConstants.MIME_PDF, r, false);
        assertEquals(6, r.calls.size());
        assertEquals("ab", r.under(0).get(TextEffectKeys.TEXT));
        assertEquals("cd", r.under(1).get(TextEffectKeys.TEXT));
        assertEquals("ef", r.under(2).get(TextEffectKeys.TEXT));
    }

    /** A run across two lines is a group on each, the first with the space suppressed at its break. */
    @Test
    public void aRunAcrossLinesIsAGroupOnEach() throws Exception {
        Recorder r = new Recorder();
        render(fo("", "<fo:inline docx4j:text-effect=\"fx1\">Shadow Shadow Shadow Shadow Shadow Shadow Shadow Shadow"
                + "</fo:inline>"), MimeConstants.MIME_PDF, r, false);
        assertEquals(4, r.calls.size());
        assertTrue((Double) r.under(0).get(TextEffectKeys.TRAILING_SPACE) > 2);
        assertEquals(0.0, (Double) r.under(1).get(TextEffectKeys.TRAILING_SPACE), 0);
    }

    /** The decorations are described; where the painter draws them FOP draws none. */
    @Test
    public void decorations() throws Exception {
        String fo = fo("", "Plain <fo:inline docx4j:text-effect=\"fx1\" text-decoration=\"underline line-through\">"
                + "Shadow</fo:inline> end");
        Recorder r = new Recorder();
        String drawnByFop = new String(render(fo, MimeConstants.MIME_FOP_IF, r, false), StandardCharsets.UTF_8);
        Map<String, Object> m = r.under(0);
        double[] underline = (double[]) m.get(TextEffectKeys.UNDERLINE);
        assertNotNull(underline);
        assertTrue(underline[0] > 0 && underline[1] > 0);
        assertNotNull(m.get(TextEffectKeys.LINE_THROUGH));
        assertTrue(((double[]) m.get(TextEffectKeys.LINE_THROUGH))[0] < 0);
        assertEquals(null, m.get(TextEffectKeys.OVERLINE));
        Recorder drawing = new Recorder();
        drawing.decorationsDrawn = true;
        String drawnByPainter = new String(render(fo, MimeConstants.MIME_FOP_IF, drawing, false),
                StandardCharsets.UTF_8);
        assertEquals(count(drawnByFop, "<line ") + count(drawnByFop, "<rect ") - 2,
                count(drawnByPainter, "<line ") + count(drawnByPainter, "<rect "));
    }

    private static int count(String s, String what) {
        int n = 0;
        for (int i = s.indexOf(what); i >= 0; i = s.indexOf(what, i + 1)) {
            n++;
        }
        return n;
    }

    /** The intermediate format keeps the drawing and the invisible text, and renders them again. */
    @Test
    public void theIntermediateFormatKeepsThem() throws Exception {
        FopFactory factory = factory(false);
        byte[] ifBytes = render(factory, fo("", RUN), MimeConstants.MIME_FOP_IF, new Recorder(), false);
        String ifXml = new String(ifBytes, StandardCharsets.UTF_8);
        assertTrue(ifXml, ifXml.contains(":invisible=\"true\""));
        assertTrue(ifXml, ifXml.contains("<svg"));
        FOUserAgent ua = factory.newFOUserAgent();
        IFDocumentHandler handler = factory.getRendererFactory().createDocumentHandler(ua, MimeConstants.MIME_PDF);
        IFUtil.setupFonts(handler);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        handler.setResult(new StreamResult(out));
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(ifBytes)),
                new SAXResult(new IFParser().getContentHandler(handler, ua)));
        String c = content(out.toByteArray());
        assertTrue(c, c.contains("3 Tr"));
        assertTrue(text(out.toByteArray()).contains("Shadow"));
    }

    /** Java2D has no invisible text: the text the painter drew isn't drawn. */
    @Test
    public void java2dDrawsNoInvisibleText() throws Exception {
        Recorder r = new Recorder();
        r.draws = false;
        String fo = fo("", "<fo:inline docx4j:text-effect=\"fx1\">Shadow</fo:inline>");
        assertTrue(darkPixels(render(fo, MimeConstants.MIME_PNG, null, false)) > 50);
        assertEquals(0, darkPixels(render(fo, MimeConstants.MIME_PNG, r, false)));
    }

    private static int darkPixels(byte[] png) throws IOException {
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) & 0xff) < 128) {
                    n++;
                }
            }
        }
        return n;
    }

    /** In Word mode the frame down is the run's Word box; a right-to-left run says so. */
    @Test
    public void theFrameInWordModeAndDirection() throws Exception {
        Recorder r = new Recorder();
        render(factory(true), fo("line-height=\"14pt\" docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" "
                + "docx4j:line-rule=\"auto\"", RUN), MimeConstants.MIME_PDF, r, false);
        Rectangle2D frame = (Rectangle2D) r.under(0).get(TextEffectKeys.FRAME);
        assertEquals(-11.0, frame.getY(), 0.001);
        assertEquals(14.0, frame.getHeight(), 0.001);

        Recorder rtl = new Recorder();
        // Hebrew letters, which the test font lacks: their bidi level is what is read
        render(fo("", "<fo:inline docx4j:text-effect=\"fx1\">\u05e9\u05dc\u05d5\u05dd</fo:inline>"),
                MimeConstants.MIME_PDF, rtl, false);
        assertEquals(Boolean.TRUE, rtl.under(0).get(TextEffectKeys.RTL));
    }
}
