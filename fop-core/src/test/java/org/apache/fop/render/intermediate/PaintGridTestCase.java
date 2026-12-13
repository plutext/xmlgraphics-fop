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
 * Apache FOP 2.12: hook paint-grid, Word for Mac's paint grid (fop/CR-085). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.geom.Point2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.util.Matrix;
import org.apache.pdfbox.util.Vector;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Hook {@code paint-grid} (fop/CR-085): with {@code docx4j:paint-grid="0.24pt"} on the page master, text sizes (a
 * subscript's apart), baselines, rules, borders and fills are painted on the 0.24pt grid in content space, glyphs
 * where they were, text under a scale left alone; without it nothing changes; a markup page's grid is before its scale;
 * the intermediate format's replay paints the same; a value that isn't a length is warned of and ignored.
 */
public class PaintGridTestCase {

    private static final double UNIT = 0.24;
    /** How far a painted value may lie from the grid, as the measurement of CR-085 &#xa7;2 allowed. */
    private static final double TOLERANCE = 0.002;
    /** Below this, from the page's top, is the scaled box, which keeps its geometry. */
    private static final double SCALED_TOP = 620;

    private static File fontFile;

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 &#xa7;3.5). */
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
        assertTrue(Docx4jFop.has(Docx4jFop.PAINT_GRID));
    }

    @Test
    public void valuesAndRounding() {
        assertEquals(240, PaintGrid.valueOf("0.24pt").getUnit());
        assertEquals(240, PaintGrid.valueOf(" 0.24 pt ").getUnit());
        assertEquals(240, PaintGrid.valueOf("0.24").getUnit());
        assertNull(PaintGrid.valueOf("0.24mm"));
        assertNull(PaintGrid.valueOf(""));
        assertNull(PaintGrid.valueOf("0pt"));
        assertNull(PaintGrid.valueOf("-0.24pt"));
        assertNull(PaintGrid.valueOf("73pt"));
        assertNull(PaintGrid.valueOf("NaN"));
        assertFalse(PaintGrid.valueOf("0.24pt").isSizesOnly());
        // sizes alone (CR-085 §7)
        assertTrue(PaintGrid.valueOf("0.24pt sizes").isSizesOnly());
        assertEquals(240, PaintGrid.valueOf(" 0.24 pt  sizes ").getUnit());
        assertTrue(PaintGrid.valueOf("0.24 sizes").isSizesOnly());
        assertNull(PaintGrid.valueOf("sizes"));
        assertNull(PaintGrid.valueOf("0.24ptsizes"));
        assertNull(PaintGrid.valueOf("0.24pt baselines"));
        assertNull(PaintGrid.valueOf("0.24pt sizes sizes"));
        PaintGrid g = PaintGrid.valueOf("0.24pt");
        // Word for Mac's sizes (CR-085 §2): to the nearest unit, half up
        int[][] sizes = {{9000, 9120}, {10000, 10080}, {11000, 11040}, {14000, 13920}, {16000, 16080},
            {20000, 19920}, {7200, 7200}, {60, 240}, {0, 0}};
        for (int[] s : sizes) {
            assertEquals(s[1], g.size(s[0]));
        }
        // thicknesses truncated, as Word truncates a border's width: 0.5pt to 0.48, 3pt to 2.88 (12.5 units, 12)
        assertEquals(480, g.thickness(500));
        assertEquals(720, g.thickness(750));
        assertEquals(1440, g.thickness(1500));
        assertEquals(2880, g.thickness(3000));
        assertEquals(4320, g.thickness(4500));
        assertEquals(480, g.thickness(479));
        assertEquals(240, g.thickness(100));
        assertEquals(0, g.thickness(0));
        // 28033140a2's baselines (CR-085 §2)
        assertEquals(82560, g.snap(82474), 0);
        assertEquals(108000, g.snap(107916), 0);
        assertEquals(237120, g.snap(237126), 0);
        assertEquals(240, g.snap(120), 0);
    }

    /** On the grid where the master asks for it, in FOP's layout and Word mode; as before where it doesn't. */
    @Test
    public void textRulesAndFillsGoOnTheGrid() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            FopFactory factory = factory(word);
            Painted without = painted(render(factory, fo(""), MimeConstants.MIME_PDF, null), null);
            Painted with = painted(render(factory, fo(" docx4j:paint-grid=\"0.24pt\""), MimeConstants.MIME_PDF, null),
                    null);
            assertGrid(without, with, 1, word);
        }
    }

    /**
     * Sizes alone (CR-085 §7): each size on the grid, a subscript's apart, and each glyph where it was; baselines,
     * rules, borders and fills as without the attribute, in FOP's layout and Word mode.
     */
    @Test
    public void sizesAloneLeaveTheRestAsItWas() throws Exception {
        for (boolean word : new boolean[] {false, true}) {
            String mode = word ? "Word mode: " : "FOP's layout: ";
            FopFactory factory = factory(word);
            Painted without = painted(render(factory, fo(""), MimeConstants.MIME_PDF, null), null);
            Painted sizes = painted(render(factory, fo(" docx4j:paint-grid=\"0.24pt sizes\""),
                    MimeConstants.MIME_PDF, null), null);
            assertEquals(mode, without.glyphs.size(), sizes.glyphs.size());
            int moved = 0;
            for (int i = 0; i < sizes.glyphs.size(); i++) {
                double[] a = without.glyphs.get(i);
                double[] b = sizes.glyphs.get(i);
                String at = mode + "glyph " + i + " '" + (char) b[4] + "' at " + b[0] + ", " + b[1];
                assertEquals(at, a[4], b[4], 0);
                assertEquals(at, a[0], b[0], 0.002);
                assertEquals(at, a[1], b[1], 0.0005);
                if (b[1] > SCALED_TOP || b[4] == 'Q') {
                    assertEquals(at, a[2], b[2], 0.0005);
                } else {
                    assertTrue(at + ": size " + b[2], onGrid(b[2]));
                    if (Math.abs(a[2] - b[2]) > 0.001) {
                        moved++;
                    }
                }
            }
            assertTrue(mode, moved > 100);
            assertEquals(mode, without.shapes.size(), sizes.shapes.size());
            for (int i = 0; i < sizes.shapes.size(); i++) {
                for (int k = 0; k < 5; k++) {
                    assertEquals(mode + "shape " + i, without.shapes.get(i)[k], sizes.shapes.get(i)[k], 0.0005);
                }
            }
        }
    }

    /** On a markup page (fop/CR-082) the grid is in content space, before the page's scale. */
    @Test
    public void aMarkupPagesGridIsBeforeItsScale() throws Exception {
        String transform = " docx4j:paint-transform=\"0.7466667 3.1 5.2\"";
        double[] m = {0.7466667, 3.1, 5.2};
        for (boolean word : new boolean[] {false, true}) {
            FopFactory factory = factory(word);
            Painted without = painted(render(factory, fo(transform), MimeConstants.MIME_PDF, null), m);
            Painted with = painted(render(factory, fo(transform + " docx4j:paint-grid=\"0.24pt\""),
                    MimeConstants.MIME_PDF, null), m);
            assertGrid(without, with, m[0], word);
        }
    }

    /** The intermediate format carries the grid's painting: its replay paints what the direct render paints. */
    @Test
    public void theIntermediateFormatsReplayPaintsTheSame() throws Exception {
        FopFactory factory = factory(false);
        String fo = fo(" docx4j:paint-grid=\"0.24pt\"");
        Painted direct = painted(render(factory, fo, MimeConstants.MIME_PDF, null), null);
        byte[] ifBytes = render(factory, fo, MimeConstants.MIME_FOP_IF, null);
        FOUserAgent ua = factory.newFOUserAgent();
        IFDocumentHandler handler = factory.getRendererFactory().createDocumentHandler(ua, MimeConstants.MIME_PDF);
        IFUtil.setupFonts(handler);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        handler.setResult(new StreamResult(out));
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(ifBytes)),
                new SAXResult(new IFParser().getContentHandler(handler, ua)));
        Painted replay = painted(out.toByteArray(), null);
        assertEquals(direct.glyphs.size(), replay.glyphs.size());
        for (int i = 0; i < direct.glyphs.size(); i++) {
            double[] a = direct.glyphs.get(i);
            double[] b = replay.glyphs.get(i);
            for (int k = 0; k < a.length; k++) {
                assertEquals(a[k], b[k], 0.0005);
            }
        }
        assertEquals(direct.shapes.size(), replay.shapes.size());
    }

    /** A value that isn't a length is warned of, and the page painted as without it. */
    @Test
    public void aValueNotUnderstoodIsWarnedOfAndIgnored() throws Exception {
        FopFactory factory = factory(false);
        final List<String> events = new ArrayList<String>();
        EventListener listener = new EventListener() {
            public void processEvent(Event event) {
                if (event.getEventID().endsWith("markupPageAttributeIgnored")) {
                    events.add(event.getParam("attribute") + "=" + event.getParam("value"));
                }
            }
        };
        Painted without = painted(render(factory, fo(""), MimeConstants.MIME_PDF, null), null);
        Painted bad = painted(render(factory, fo(" docx4j:paint-grid=\"0.24mm\""), MimeConstants.MIME_PDF, listener),
                null);
        assertEquals(events.toString(), 1, events.size());
        assertEquals("docx4j:paint-grid=0.24mm", events.get(0));
        assertEquals(without.glyphs.size(), bad.glyphs.size());
        for (int i = 0; i < without.glyphs.size(); i++) {
            for (int k = 0; k < 4; k++) {
                assertEquals(without.glyphs.get(i)[k], bad.glyphs.get(i)[k], 0);
            }
        }
    }

    private static void assertGrid(Painted without, Painted with, double k, boolean word) {
        String mode = word ? "Word mode: " : "FOP's layout: ";
        assertEquals(mode, without.glyphs.size(), with.glyphs.size());
        assertTrue(mode + without.glyphs.size(), without.glyphs.size() > 100);
        int offBefore = 0;
        boolean sawSubscript = false;
        boolean sawScaled = false;
        for (int i = 0; i < with.glyphs.size(); i++) {
            double[] a = without.glyphs.get(i);
            double[] b = with.glyphs.get(i);
            String at = mode + "glyph " + i + " '" + (char) b[4] + "' at " + b[0] + ", " + b[1];
            assertEquals(at, a[4], b[4], 0);
            // every glyph's origin along its line where it was, line starts included
            assertEquals(at, a[0], b[0], 0.002);
            if (b[1] > SCALED_TOP) {
                // under a scale: left alone
                sawScaled = true;
                assertEquals(at, a[1], b[1], 0.0005);
                assertEquals(at, a[2], b[2], 0.0005);
                continue;
            }
            assertTrue(at + ": baseline " + b[1], onGrid(b[1]));
            assertEquals(at, a[1], b[1], UNIT / 2 + 0.001);
            if (!onGrid(a[1])) {
                offBefore++;
            }
            if (b[4] == 'Q') {
                // the subscript keeps its size: 65% of 9pt
                sawSubscript = true;
                assertEquals(at, 5.85, b[2], 0.001);
                assertEquals(at, a[2], b[2], 0.0005);
            } else {
                assertTrue(at + ": size " + b[2], onGrid(b[2]));
                assertEquals(at, a[2], b[2], UNIT / 2 + 0.001);
            }
            // the painted size is the grid's size under the page's scale
            assertEquals(at, b[2] * k, b[3], 0.001);
        }
        assertTrue(mode + "the test's baselines are off the grid without it", offBefore > 10);
        assertTrue(mode, sawSubscript);
        assertTrue(mode, sawScaled);
        // rules, borders and fills: every edge and thickness on the grid
        int shapes = 0;
        for (double[] s : with.shapes) {
            if (s[1] > SCALED_TOP || s[3] > SCALED_TOP) {
                continue;
            }
            shapes++;
            String what = mode + (s[4] < 0 ? "fill " : "stroke ") + java.util.Arrays.toString(s);
            if (s[4] < 0) {
                for (int j = 0; j < 4; j++) {
                    assertTrue(what, onGrid(s[j]));
                }
            } else {
                // a stroke's band: its edges and width on the grid; its ends on it, or at the middle of a
                // collapsed border it meets, where two cells' halves of that border join (a 0.72pt border's middle
                // is 1.5 units in)
                double w = s[4];
                assertTrue(what + ": width", onGrid(w) && w >= UNIT - TOLERANCE);
                if (Math.abs(s[1] - s[3]) < 1e-6) {
                    assertTrue(what, onGrid(s[1] - w / 2) && onHalfGrid(s[0]) && onHalfGrid(s[2]));
                } else {
                    assertTrue(what, Math.abs(s[0] - s[2]) < 1e-6);
                    assertTrue(what, onGrid(s[0] - w / 2) && onHalfGrid(s[1]) && onHalfGrid(s[3]));
                }
            }
        }
        // the cells' and box's borders, the shading, the rule, the underline
        assertTrue(mode + with.shapes.size(), shapes >= 10);
        int offShapes = 0;
        for (double[] s : without.shapes) {
            for (int j = 0; j < 4; j++) {
                if (!onGrid(s[j])) {
                    offShapes++;
                }
            }
        }
        assertTrue(mode + "the test's shapes are off the grid without it", offShapes > 0);
    }

    private static boolean onHalfGrid(double v) {
        return onGrid(2 * v) || onGrid(v);
    }

    private static boolean onGrid(double v) {
        double r = v / UNIT;
        return Math.abs(r - Math.rint(r)) * UNIT <= TOLERANCE;
    }

    /**
     * The test's FO: sizes off the grid, line heights that put baselines off it, a subscript, an underline, a rule,
     * a bordered and shaded block, a table with collapsed borders of 0.5pt and 0.75pt, a positioned box at an x and y
     * off the grid, and at the foot a box scaled by fox:transform.
     */
    private static String fo(String masterAttributes) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
            + " xmlns:docx4j=\"http://docx4j.org/fop/word-layout\">"
            + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"612pt\""
            + " page-height=\"792pt\" margin=\"72pt\"" + masterAttributes + "><fo:region-body/>"
            + "</fo:simple-page-master></fo:layout-master-set>"
            + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\""
            + " font-family=\"Test Serif\">"
            + "<fo:block font-size=\"11pt\" line-height=\"1.17\" space-before=\"3.3pt\">Eleven point text that"
            + " runs on to a second line, so that its baselines step by a pitch that is not a whole number of"
            + " units, and a third.</fo:block>"
            + "<fo:block font-size=\"9pt\" line-height=\"12.7pt\">Nine point text with a subscript"
            + "<fo:inline font-size=\"65%\" baseline-shift=\"sub\">Q</fo:inline> and more after it.</fo:block>"
            + "<fo:block font-size=\"14pt\" text-decoration=\"underline\" space-before=\"2.9pt\">Underlined"
            + " fourteen</fo:block>"
            + "<fo:block font-size=\"10pt\" space-before=\"1.1pt\">Before <fo:leader leader-pattern=\"rule\""
            + " rule-thickness=\"0.5pt\" leader-length=\"100.3pt\"/> after</fo:block>"
            + "<fo:block border=\"0.5pt solid black\" padding=\"2.1pt\" background-color=\"#dddddd\""
            + " font-size=\"10pt\" space-before=\"3.7pt\" margin-left=\"5.05pt\">Bordered and shaded</fo:block>"
            + "<fo:table border-collapse=\"collapse\" width=\"300pt\" table-layout=\"fixed\" space-before=\"4.1pt\">"
            + "<fo:table-column column-width=\"150.1pt\"/><fo:table-column column-width=\"149.9pt\"/>"
            + "<fo:table-body><fo:table-row>"
            + "<fo:table-cell border=\"0.5pt solid black\" padding=\"1.3pt\"><fo:block font-size=\"16pt\">Cell"
            + " one</fo:block></fo:table-cell>"
            + "<fo:table-cell border=\"0.75pt solid black\" padding=\"1.3pt\"><fo:block font-size=\"20pt\">Cell"
            + " two</fo:block></fo:table-cell>"
            + "</fo:table-row></fo:table-body></fo:table>"
            + "<fo:block-container absolute-position=\"absolute\" left=\"17.1pt\" top=\"413.33pt\" width=\"200pt\""
            + " height=\"40pt\" border=\"0.6pt solid black\" background-color=\"#eeeeee\">"
            + "<fo:block font-size=\"10pt\">In a positioned box</fo:block></fo:block-container>"
            + "<fo:block-container absolute-position=\"absolute\" left=\"10pt\" top=\"560.37pt\" width=\"200pt\""
            + " height=\"50pt\" fox:transform=\"scale(0.8)\" border=\"0.5pt solid black\">"
            + "<fo:block font-size=\"11pt\">Scaled box</fo:block></fo:block-container>"
            + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static FopFactory factory(boolean word) throws Exception {
        File conf = File.createTempFile("fop", ".xml");
        conf.deleteOnExit();
        String fonts = "<fonts><font embed-url=\"" + fontFile.toURI() + "\">"
                + "<font-triplet name=\"Test Serif\" style=\"normal\" weight=\"normal\"/></font></fonts>";
        Files.write(conf.toPath(), ("<fop version=\"1.0\"><use-cache>false</use-cache><renderers>"
                + "<renderer mime=\"application/pdf\">" + fonts + "</renderer>"
                + "<renderer mime=\"application/X-fop-intermediate-format\">" + fonts + "</renderer>"
                + "</renderers></fop>").getBytes(StandardCharsets.UTF_8));
        FopFactoryBuilder b = new FopConfParser(conf).getFopFactoryBuilder();
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        return b.build();
    }

    private static byte[] render(FopFactory factory, String fo, String mime, EventListener listener)
            throws Exception {
        FOUserAgent ua = factory.newFOUserAgent();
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

    /** What a page paints, in content space: points, y down from the page's top. */
    private static final class Painted {
        /** {x, baseline y, size in content space, size painted, char} */
        final List<double[]> glyphs = new ArrayList<double[]>();
        /** a fill's box {x0, y0, x1, y1, -1}, or a stroked segment {x0, y0, x1, y1, width} */
        final List<double[]> shapes = new ArrayList<double[]>();
    }

    /**
     * Reads page 1's painting back. With a markup page's matrix {k, tx, ty}, maps it back to content space: a point
     * painted at (X, Y), PDF's lower-left origin, lies at ((X - tx) / k, 792 - (Y - ty) / k) from the page's top.
     */
    private static Painted painted(byte[] pdf, final double[] markup) throws IOException {
        final Painted p = new Painted();
        final double k = markup == null ? 1 : markup[0];
        final double tx = markup == null ? 0 : markup[1];
        final double ty = markup == null ? 0 : markup[2];
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDPage page = doc.getPage(0);
            PDFGraphicsStreamEngine engine = new PDFGraphicsStreamEngine(page) {
                private final List<double[]> path = new ArrayList<double[]>();
                private double[] current;

                private double[] content(double x, double y) {
                    return new double[] {(x - tx) / k, 792 - (y - ty) / k};
                }

                @Override
                protected void showGlyph(Matrix trm, PDFont font, int code, Vector displacement) {
                    double[] c = content(trm.getTranslateX(), trm.getTranslateY());
                    String u = font.toUnicode(code);
                    double size = trm.getScalingFactorY();
                    p.glyphs.add(new double[] {c[0], c[1], size / k, size, u == null ? 0 : u.charAt(0)});
                }

                @Override
                public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
                    for (Point2D q : new Point2D[] {p0, p1, p2, p3}) {
                        path.add(new double[] {q.getX(), q.getY(), 0});
                    }
                }

                @Override
                public void moveTo(float x, float y) {
                    current = new double[] {x, y, 1};
                    path.add(current);
                }

                @Override
                public void lineTo(float x, float y) {
                    current = new double[] {x, y, 2};
                    path.add(current);
                }

                @Override
                public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
                    current = new double[] {x3, y3, 3};
                    path.add(current);
                }

                @Override
                public Point2D getCurrentPoint() {
                    return current == null ? new Point2D.Float() : new Point2D.Double(current[0], current[1]);
                }

                @Override
                public void closePath() {
                }

                @Override
                public void endPath() {
                    path.clear();
                }

                @Override
                public void clip(int windingRule) {
                }

                @Override
                public void strokePath() {
                    // the matrix's scale from its determinant: FOP's border painter turns the page for some sides
                    Matrix ctm = getGraphicsState().getCurrentTransformationMatrix();
                    double scale = Math.sqrt(Math.abs(ctm.getScaleX() * ctm.getScaleY()
                            - ctm.getShearX() * ctm.getShearY()));
                    double w = getGraphicsState().getLineWidth() * scale / k;
                    for (int i = 1; i < path.size(); i++) {
                        if (path.get(i)[2] == 2) {
                            double[] a = content(path.get(i - 1)[0], path.get(i - 1)[1]);
                            double[] b = content(path.get(i)[0], path.get(i)[1]);
                            p.shapes.add(new double[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]),
                                Math.max(a[0], b[0]), Math.max(a[1], b[1]), w});
                        }
                    }
                    path.clear();
                }

                @Override
                public void fillPath(int windingRule) {
                    if (!path.isEmpty()) {
                        double x0 = Double.MAX_VALUE;
                        double y0 = Double.MAX_VALUE;
                        double x1 = -Double.MAX_VALUE;
                        double y1 = -Double.MAX_VALUE;
                        for (double[] q : path) {
                            double[] c = content(q[0], q[1]);
                            x0 = Math.min(x0, c[0]);
                            y0 = Math.min(y0, c[1]);
                            x1 = Math.max(x1, c[0]);
                            y1 = Math.max(y1, c[1]);
                        }
                        p.shapes.add(new double[] {x0, y0, x1, y1, -1});
                    }
                    path.clear();
                }

                @Override
                public void fillAndStrokePath(int windingRule) {
                    fillPath(windingRule);
                }

                @Override
                public void shadingFill(COSName shadingName) {
                }

                @Override
                public void drawImage(PDImage pdImage) {
                }
            };
            engine.processPage(page);
        }
        assertNotNull(p);
        assertFalse(p.glyphs.isEmpty());
        return p;
    }
}
