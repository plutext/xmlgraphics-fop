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
 * Apache FOP 2.12: hook page-paint-transform, Word's markup page (fop/CR-082). See README.md, "Changes from Apache
 * FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSBase;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSNumber;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionGoTo;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDNamedDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageXYZDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.area.AreaTreeModel;
import org.apache.fop.area.AreaTreeParser;
import org.apache.fop.area.RenderPagesModel;
import org.apache.fop.docx4j.Docx4jFop;
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;
import org.apache.fop.fonts.FontInfo;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * Hook {@code page-paint-transform} (fop/CR-082, docx4j CR-100 D5 and D9): a page master's
 * {@code docx4j:paint-transform} paints its pages' content under Word's matrix, with links, bookmarks and fixed
 * containers following it, once in the intermediate format and the area tree; {@code docx4j:markup-pane} is filled
 * first; neither moves the layout. The matrix used, {@code 0.75 0 99} on a 792pt page, maps a point at y from the
 * page's top to 0.75 y + 99 (792 - 0.75 * 792 - 99) and x to 0.75 x.
 */
public class MarkupPageTestCase {

    private static final double K = 0.75;
    private static final double TOP = 99;
    private static final String TRANSFORM = "docx4j:paint-transform=\"0.75 0 99\"";
    private static final String PANE = "docx4j:markup-pane=\"549 0 258 792\"";

    private static File fontFile;

    @BeforeClass
    public static void font() {
        fontFile = new File("test/resources/fonts/ttf/DejaVuLGCSerif.ttf");
        Assume.assumeTrue("DejaVu LGC Serif in fop-core's test resources", fontFile.isFile());
    }

    @Test
    public void theCapabilityIsAdvertised() {
        assertTrue(Docx4jFop.has(Docx4jFop.PAGE_PAINT_TRANSFORM));
    }

    @Test
    public void wordsMatrixIsReadIntoTheIntermediateFormatsSpace() {
        AffineTransform t = MarkupPage.paintTransform(" 0.75  0.96 99 ", 792000);
        assertEquals(0.75, t.getScaleX(), 0);
        assertEquals(0.75, t.getScaleY(), 0);
        assertEquals(0, t.getShearX(), 0);
        assertEquals(960, t.getTranslateX(), 1e-9);
        assertEquals(792000 - 594000 - 99000, t.getTranslateY(), 1e-6);
        assertNull(MarkupPage.paintTransform("0.75 0", 792000));
        assertNull(MarkupPage.paintTransform("0.75 0 99 1", 792000));
        assertNull(MarkupPage.paintTransform("0 0 99", 792000));
        assertNull(MarkupPage.paintTransform("-0.75 0 99", 792000));
        assertNull(MarkupPage.paintTransform("NaN 0 99", 792000));
        assertNull(MarkupPage.paintTransform("0.75 0pt 99", 792000));
        assertNull(MarkupPage.paintTransform("", 792000));
        assertEquals(new Rectangle(549150, 0, 257300, 792250), MarkupPage.pane("549.15 0 257.3 792.25"));
        assertNull(MarkupPage.pane("549 0 0 792"));
        assertNull(MarkupPage.pane("549 0 258"));
        assertNull(MarkupPage.pane("549 0 258 Infinity"));
    }

    /** Every glyph, the link's rectangle, the bookmark's target and a fixed container's text follow Word's matrix. */
    @Test
    public void theContentFollowsTheTransform() throws Exception {
        FopFactory factory = factory(false);
        byte[] plain = render(factory, fo("", ""), MimeConstants.MIME_PDF, false, null);
        byte[] markup = render(factory, fo(TRANSFORM + " " + PANE, ""), MimeConstants.MIME_PDF, false, null);
        List<double[]> a = glyphs(plain);
        List<double[]> b = glyphs(markup);
        assertEquals(a.size(), b.size());
        assertTrue(a.size() > 40);
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i)[0], b.get(i)[0], 0);
            assertEquals("x of glyph " + i, K * a.get(i)[1], b.get(i)[1], 0.01);
            assertEquals("y of glyph " + i, K * a.get(i)[2] + TOP, b.get(i)[2], 0.01);
        }
        // the fixed container at 560pt is drawn on the paper, at 420
        double[] balloon = first(b, 'B');
        assertEquals(420, balloon[1], 0.5);
        PDRectangle linkA = linkRect(plain);
        PDRectangle linkB = linkRect(markup);
        assertEquals(K * linkA.getLowerLeftX(), linkB.getLowerLeftX(), 0.01);
        assertEquals(K * linkA.getUpperRightX(), linkB.getUpperRightX(), 0.01);
        assertEquals(K * linkA.getLowerLeftY() + (792 - K * 792 - TOP), linkB.getLowerLeftY(), 0.01);
        assertEquals(K * linkA.getUpperRightY() + (792 - K * 792 - TOP), linkB.getUpperRightY(), 0.01);
        int[] markA = bookmark(plain);
        int[] markB = bookmark(markup);
        assertEquals(markA[0], markB[0]);
        assertEquals(K * markA[1], markB[1], 1);
        assertEquals(K * markA[2] + (792 - K * 792 - TOP), markB[2], 1);
    }

    /** The pane is filled first, inside the group, grey 0.949; without the attributes there is neither. */
    @Test
    public void thePaneIsFilledFirstInsideTheGroup() throws Exception {
        FopFactory factory = factory(false);
        String c = content(render(factory, fo(TRANSFORM + " " + PANE, ""), MimeConstants.MIME_PDF, false, null), 0);
        int group = c.indexOf("0.75 0 0 0.75 0 99 cm");
        int pane = c.indexOf("0.949 g");
        int text = c.indexOf("BT");
        assertTrue(c, group > 0 && pane > group && text > pane);
        assertTrue(c, c.indexOf("549 0 258 792 re") > pane);
        String c2 = content(render(factory, fo(TRANSFORM + " " + PANE, ""), MimeConstants.MIME_PDF, false, null), 1);
        assertTrue(c2, c2.indexOf("0.75 0 0 0.75 0 99 cm") > 0 && c2.contains("0.949 g"));
        String plain = content(render(factory, fo("", ""), MimeConstants.MIME_PDF, false, null), 0);
        assertFalse(plain, plain.contains("0.75 0 0 0.75"));
        assertFalse(plain, plain.contains("0.949 g"));
        String paneOnly = content(render(factory, fo(PANE, ""), MimeConstants.MIME_PDF, false, null), 0);
        assertTrue(paneOnly, paneOnly.contains("0.949 g") && !paneOnly.contains("0.75 0 0 0.75"));
    }

    /** The intermediate format draws the group, so a replay paints it once; the area tree carries the attribute. */
    @Test
    public void replaysPaintItOnce() throws Exception {
        FopFactory factory = factory(false);
        String fo = fo(TRANSFORM + " " + PANE, "");
        List<double[]> direct = glyphs(render(factory, fo, MimeConstants.MIME_PDF, false, null));

        byte[] ifBytes = render(factory, fo, MimeConstants.MIME_FOP_IF, false, null);
        String ifXml = new String(ifBytes, StandardCharsets.UTF_8);
        assertEquals(ifXml, 2, count(ifXml, "<g transform=\"matrix(0.75,0,0,0.75,0,99000)\">"));
        assertEquals(ifXml, 2,
                count(ifXml, "<rect x=\"549000\" y=\"0\" width=\"258000\" height=\"792000\" fill=\"#f2f2f2\"/>"));
        FOUserAgent ua = factory.newFOUserAgent();
        IFDocumentHandler handler = factory.getRendererFactory().createDocumentHandler(ua, MimeConstants.MIME_PDF);
        IFUtil.setupFonts(handler);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        handler.setResult(new StreamResult(out));
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(ifBytes)),
                new SAXResult(new IFParser().getContentHandler(handler, ua)));
        assertSame(direct, glyphs(out.toByteArray()), 0.001);

        byte[] atBytes = render(factory, fo, MimeConstants.MIME_FOP_AREA_TREE, false, null);
        String atXml = new String(atBytes, StandardCharsets.UTF_8);
        assertTrue(atXml, atXml.contains("paint-transform=\"0.75 0 99\""));
        FOUserAgent ua2 = factory.newFOUserAgent();
        ByteArrayOutputStream out2 = new ByteArrayOutputStream();
        AreaTreeModel model = new RenderPagesModel(ua2, MimeConstants.MIME_PDF, new FontInfo(), out2);
        TransformerFactory.newInstance().newTransformer().transform(new StreamSource(new ByteArrayInputStream(atBytes)),
                new SAXResult(new AreaTreeParser().getContentHandler(model, ua2)));
        model.endDocument();
        assertSame(direct, glyphs(out2.toByteArray()), 0);
    }

    /** A value it can't read gets one warning event however many pages, and the page is painted as without it. */
    @Test
    public void aValueNotUnderstoodIsWarnedOnceAndIgnored() throws Exception {
        FopFactory factory = factory(false);
        final List<Event> events = new ArrayList<Event>();
        EventListener listener = new EventListener() {
            public void processEvent(Event event) {
                if (event.getEventID().endsWith("markupPageAttributeIgnored")) {
                    events.add(event);
                }
            }
        };
        byte[] pdf = render(factory, fo("docx4j:paint-transform=\"0.75 0\"", ""), MimeConstants.MIME_PDF, false,
                listener);
        assertEquals(1, events.size());
        assertEquals("docx4j:paint-transform", events.get(0).getParam("attribute"));
        assertEquals("0.75 0", events.get(0).getParam("value"));
        assertFalse(content(pdf, 0).contains("0.75 0 0 0.75"));
        assertSame(glyphs(render(factory, fo("", ""), MimeConstants.MIME_PDF, false, null)), glyphs(pdf), 0);
    }

    /** Under PDF/UA a figure's bounding box takes the whole transform, and the pane is a plain artifact. */
    @Test
    public void pdfUaFiguresAndThePane() throws Exception {
        File png = File.createTempFile("markup", ".png");
        png.deleteOnExit();
        BufferedImage img = new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB);
        img.getGraphics().setColor(Color.RED);
        img.getGraphics().fillRect(0, 0, 40, 20);
        ImageIO.write(img, "png", png);
        String figure = "<fo:block>PICTURE <fo:external-graphic src=\"" + png.toURI()
                + "\" content-width=\"80pt\" fox:alt-text=\"a red box\"/></fo:block>";
        FopFactory factory = factory(true);
        double[] plain = bbox(render(factory, fo("", figure, true), MimeConstants.MIME_PDF, true, null));
        byte[] pdf = render(factory, fo(TRANSFORM + " " + PANE, figure, true), MimeConstants.MIME_PDF, true, null);
        double[] scaled = bbox(pdf);
        double ty = 792 - K * 792 - TOP;
        assertEquals(K * plain[0], scaled[0], 0.01);
        assertEquals(K * plain[1] + ty, scaled[1], 0.01);
        assertEquals(K * plain[2], scaled[2], 0.01);
        assertEquals(K * plain[3] + ty, scaled[3], 0.01);
        for (int page = 0; page < 2; page++) {
            String c = content(pdf, page);
            int pane = c.indexOf("0.949 g");
            assertTrue(c, pane > 0);
            assertTrue(c, c.substring(0, pane).trim().endsWith("/Artifact\nBMC"));
            assertFalse(c, c.contains("/Pagination"));
        }
    }

    /** fox:scale on the same master scales the paper and everything on it, the paint transform inside it. */
    @Test
    public void foxScaleComposesWithIt() throws Exception {
        FopFactory factory = factory(false);
        List<double[]> markup = glyphs(render(factory, fo(TRANSFORM, ""), MimeConstants.MIME_PDF, false, null));
        List<double[]> both = glyphs(render(factory, fo("fox:scale=\"0.5\" " + TRANSFORM, ""),
                MimeConstants.MIME_PDF, false, null));
        assertEquals(markup.size(), both.size());
        for (int i = 0; i < markup.size(); i++) {
            assertEquals(0.5 * markup.get(i)[1], both.get(i)[1], 0.01);
            assertEquals(0.5 * markup.get(i)[2], both.get(i)[2], 0.01);
        }
    }

    private static void assertSame(List<double[]> a, List<double[]> b, double tolerance) {
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < 3; j++) {
                assertEquals("glyph " + i, a.get(i)[j], b.get(i)[j], tolerance);
            }
        }
    }

    /**
     * Two pages: a paragraph and an internal link on the first, a fixed container past the text's right edge, a
     * bookmark to the second page's block.
     */
    private static String fo(String masterAttrs, String extra) {
        return fo(masterAttrs, extra, false);
    }

    private static String fo(String masterAttrs, String extra, boolean title) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xml:lang=\"en\""
                + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\""
                + " xmlns:docx4j=\"" + WordLayoutElementMapping.URI + "\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"612pt\""
                + " page-height=\"792pt\" " + masterAttrs + "><fo:region-body margin=\"72pt\"/>"
                + "<fo:region-after extent=\"36pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + (title ? "<fo:declarations><x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF"
                + " xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\"><rdf:Description rdf:about=\"\""
                + " xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>Markup page</dc:title>"
                + "</rdf:Description></rdf:RDF></x:xmpmeta></fo:declarations>" : "")
                + "<fo:bookmark-tree><fo:bookmark internal-destination=\"target\"><fo:bookmark-title>Target"
                + "</fo:bookmark-title></fo:bookmark></fo:bookmark-tree>"
                + "<fo:page-sequence master-reference=\"p\" font-family=\"Test Serif\" font-size=\"11pt\">"
                + "<fo:static-content flow-name=\"xsl-region-after\"><fo:block>Footer</fo:block></fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block>First line of the body, then a <fo:basic-link internal-destination=\"target\""
                + " fox:alt-text=\"to the target\">link to the target</fo:basic-link> and more text to fill the"
                + " line and run onto a second line of the paragraph.</fo:block>"
                + "<fo:block-container absolute-position=\"fixed\" left=\"560pt\" top=\"100pt\" width=\"200pt\">"
                + "<fo:block>Balloon</fo:block></fo:block-container>"
                + extra
                + "<fo:block break-before=\"page\" id=\"target\">Target on page two</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static FopFactory factory(boolean pdfUa) throws Exception {
        File conf = File.createTempFile("fop", ".xml");
        conf.deleteOnExit();
        String fonts = "<fonts><font embed-url=\"" + fontFile.toURI() + "\">"
                + "<font-triplet name=\"Test Serif\" style=\"normal\" weight=\"normal\"/></font></fonts>";
        String ua = pdfUa ? "<pdf-ua-mode>PDF/UA-1</pdf-ua-mode>" : "";
        Files.write(conf.toPath(), ("<fop version=\"1.0\"><use-cache>false</use-cache><renderers>"
                + "<renderer mime=\"application/pdf\">" + ua + fonts + "</renderer>"
                + "<renderer mime=\"application/X-fop-intermediate-format\">" + fonts + "</renderer>"
                + "<renderer mime=\"application/X-fop-areatree\">" + fonts + "</renderer>"
                + "</renderers></fop>").getBytes(StandardCharsets.UTF_8));
        return new FopConfParser(conf).getFopFactoryBuilder().build();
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

    /** Each glyph as {page, x, y from the page's top (its baseline)}, in reading order. */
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

    private static double[] first(List<double[]> glyphs, char c) {
        for (double[] g : glyphs) {
            if (g[3] == c) {
                return g;
            }
        }
        return null;
    }

    private static PDRectangle linkRect(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            for (PDAnnotation a : doc.getPage(0).getAnnotations()) {
                if ("Link".equals(a.getSubtype())) {
                    return a.getRectangle();
                }
            }
        }
        return null;
    }

    /** The bookmark's target: {page index, left, top}. */
    private static int[] bookmark(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDOutlineItem item = doc.getDocumentCatalog().getDocumentOutline().getFirstChild();
            PDDestination dest = item.getDestination();
            if (dest == null && item.getAction() instanceof PDActionGoTo) {
                dest = ((PDActionGoTo) item.getAction()).getDestination();
            }
            if (dest instanceof PDNamedDestination) {
                dest = doc.getDocumentCatalog().findNamedDestinationPage((PDNamedDestination) dest);
            }
            PDPageXYZDestination d = (PDPageXYZDestination) dest;
            return new int[] {doc.getPages().indexOf(d.getPage()), d.getLeft(), d.getTop()};
        }
    }

    /** The first structure element's layout bounding box, from its /A dictionary. */
    private static double[] bbox(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            double[] found = find(doc.getDocumentCatalog().getStructureTreeRoot().getCOSObject(), 0);
            assertNotNull(found);
            return found;
        }
    }

    private static double[] find(COSBase base, int depth) {
        if (depth > 40) {
            return null;
        }
        if (base instanceof org.apache.pdfbox.cos.COSObject) {
            base = ((org.apache.pdfbox.cos.COSObject) base).getObject();
        }
        if (base instanceof COSDictionary) {
            COSDictionary d = (COSDictionary) base;
            COSBase a = d.getDictionaryObject(COSName.A);
            if (a instanceof COSDictionary) {
                COSBase box = ((COSDictionary) a).getDictionaryObject(COSName.BBOX);
                if (box instanceof COSArray) {
                    COSArray arr = (COSArray) box;
                    double[] r = new double[4];
                    for (int i = 0; i < 4; i++) {
                        r[i] = ((COSNumber) arr.getObject(i)).floatValue();
                    }
                    return r;
                }
            }
            double[] r = find(d.getDictionaryObject(COSName.K), depth + 1);
            if (r != null) {
                return r;
            }
        } else if (base instanceof COSArray) {
            for (COSBase b : (COSArray) base) {
                double[] r = find(b, depth + 1);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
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
