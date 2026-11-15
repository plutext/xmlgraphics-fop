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
 * Apache FOP 2.12: a colour's alpha set back, and a stroke's put on the stroke (fop/CR-046). See README.md, "Changes
 * from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.pdf;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.color.ColorSpace;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.xmlgraphics.java2d.color.ColorSpaces;
import org.apache.xmlgraphics.java2d.color.ColorWithAlternatives;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;
import org.apache.fop.pdf.PDFGState;
import org.apache.fop.pdf.PDFPaintingState;
import org.apache.fop.traits.BorderStyle;

/**
 * A colour's alpha in PDF output (FOP-3091's {@code #RRGGBBAA}) is written as a gs operator; FOP wrote none for an
 * opaque colour, so the alpha stayed on for the rest of the page, and it put a stroke colour's alpha on the fill
 * (fop/CR-046, Enterprise CR-001 §6.6 item 74).
 */
public class ColorAlphaStateTestCase {

    private static final Color BLACK_40 = new Color(0, 0, 0, 102);
    private static final Color RED_40 = new Color(192, 0, 0, 102);
    private static final Color BLUE_50 = new Color(0, 0, 255, 128);

    /** A page painted through PDFPainter: its content stream, and its ExtGStates by name. */
    private static final class Page {
        private final FOUserAgent userAgent;
        private final PDFDocumentHandler handler;
        private final PDFPainter painter;
        private final List<Event> events = new ArrayList<Event>();

        Page(String pdfAMode) throws Exception {
            userAgent = FopFactory.newInstance(new File(".").toURI()).newFOUserAgent();
            if (pdfAMode != null) {
                userAgent.getRendererOptions().put("pdf-a-mode", pdfAMode);
            }
            userAgent.getEventBroadcaster().addEventListener(new EventListener() {
                public void processEvent(Event event) {
                    events.add(event);
                }
            });
            handler = new PDFDocumentHandler(new org.apache.fop.render.intermediate.IFContext(userAgent));
            handler.setResult(new StreamResult(new ByteArrayOutputStream()));
            handler.startDocument();
            handler.startPage(0, "", "", new Dimension());
            painter = new PDFPainter(handler, null);
        }

        String stream() throws IOException {
            painter.generator.getStream().getFilterList().setDisableAllFilters(true);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            painter.generator.getStream().output(bos);
            return bos.toString("UTF-8");
        }

        Map<String, String> gStates() throws IOException {
            Map<String, String> byName = new HashMap<String, String>();
            for (PDFGState g : handler.getCurrentPage().getGStates()) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                g.output(bos);
                byName.put(g.getName(), bos.toString("UTF-8").replace("\n", " "));
            }
            return byName;
        }

        /** The ExtGState dictionaries of the stream's gs operators, in order. */
        List<String> gsInOrder() throws IOException {
            Map<String, String> byName = gStates();
            List<String> order = new ArrayList<String>();
            Matcher m = Pattern.compile("/(GS\\d+) gs").matcher(stream());
            while (m.find()) {
                order.add(byName.get(m.group(1)));
            }
            return order;
        }
    }

    private static String dict(String ca, String strokeCA) {
        return "<< /Type /ExtGState /ca " + ca + " /CA " + strokeCA + " >>";
    }

    /** An opaque fill after a transparent one sets the alpha back (item 74). */
    @Test
    public void anOpaqueFillSetsTheAlphaBack() throws Exception {
        Page page = new Page(null);
        page.painter.fillRect(new Rectangle(10, 10), BLACK_40);
        page.painter.fillRect(new Rectangle(10, 10), Color.BLACK);
        List<String> gs = page.gsInOrder();
        assertEquals(2, gs.size());
        assertEquals(dict("0.4", "1.0"), gs.get(0));
        assertEquals(dict("1.0", "1.0"), gs.get(1));
    }

    /** Colours at one alpha write it once; a page that never sets an alpha writes no gs. */
    @Test
    public void oneAlphaIsWrittenOnce() throws Exception {
        Page page = new Page(null);
        page.painter.fillRect(new Rectangle(10, 10), BLACK_40);
        page.painter.fillRect(new Rectangle(10, 10), RED_40);
        assertEquals(1, page.gsInOrder().size());

        Page opaque = new Page(null);
        opaque.painter.fillRect(new Rectangle(10, 10), Color.BLACK);
        opaque.painter.fillRect(new Rectangle(10, 10), Color.RED);
        assertTrue(opaque.gsInOrder().isEmpty());
    }

    /** A stroke colour's alpha goes on the stroke (CA), not the fill; the line's q/Q confines it. */
    @Test
    public void aStrokeAlphaGoesOnTheStroke() throws Exception {
        Page page = new Page(null);
        page.painter.drawLine(new Point(0, 0), new Point(10000, 0), 1000, BLUE_50, BorderStyle.SOLID);
        page.painter.fillRect(new Rectangle(10, 10), Color.BLACK);
        String stream = page.stream();
        assertTrue(stream, stream.contains(" RG"));
        assertEquals(1, page.gsInOrder().size());
        assertEquals(dict("1.0", "0.5019608"), page.gsInOrder().get(0));
    }

    /** The alpha follows q/Q: set inside, it is not written back after the Q; set outside, not written again. */
    @Test
    public void theAlphaFollowsSaveAndRestore() throws Exception {
        Page page = new Page(null);
        PDFContentGenerator generator = page.painter.generator;
        page.painter.fillRect(new Rectangle(10, 10), BLACK_40);
        generator.saveGraphicsState();
        page.painter.fillRect(new Rectangle(10, 10), Color.BLACK);
        generator.restoreGraphicsState();
        page.painter.fillRect(new Rectangle(10, 10), RED_40);
        page.painter.fillRect(new Rectangle(10, 10), Color.BLACK);
        List<String> gs = page.gsInOrder();
        assertEquals(3, gs.size());
        assertEquals(dict("0.4", "1.0"), gs.get(0));
        assertEquals(dict("1.0", "1.0"), gs.get(1));
        assertEquals(dict("1.0", "1.0"), gs.get(2));

        PDFPaintingState state = new PDFPaintingState();
        state.setAlpha(0.4f, true);
        state.save();
        assertEquals(0.4f, state.getAlpha(true), 0f);
        state.setAlpha(1f, true);
        state.setAlpha(0.5f, false);
        state.restore();
        assertEquals(0.4f, state.getAlpha(true), 0f);
        assertEquals(1f, state.getAlpha(false), 0f);
    }

    /** An ICC-based colour after a transparent one sets the alpha back, as an sRGB one does. */
    @Test
    public void anIccColourSetsTheAlphaBack() throws Exception {
        Page page = new Page(null);
        page.painter.fillRect(new Rectangle(10, 10), BLACK_40);
        page.painter.fillRect(new Rectangle(10, 10),
                new Color(ColorSpace.getInstance(ColorSpace.CS_GRAY), new float[] {0.5f}, 1f));
        String stream = page.stream();
        assertTrue(stream, stream.contains(" cs 0.5 sc\n"));
        List<String> gs = page.gsInOrder();
        assertEquals(2, gs.size());
        assertEquals(dict("1.0", "1.0"), gs.get(1));
    }

    /** A colour with alternatives is drawn at its own alpha, not its alternative's. */
    @Test
    public void theColoursOwnAlphaIsWritten() throws Exception {
        Page page = new Page(null);
        Color cmyk = new Color(ColorSpaces.getDeviceCMYKColorSpace(), new float[4], 0.4f);
        page.painter.fillRect(new Rectangle(10, 10), new ColorWithAlternatives(0, 0, 0, 128, new Color[] {cmyk}));
        String stream = page.stream();
        assertTrue(stream, stream.contains("0 0 0 0 k\n"));
        assertEquals(dict("0.5019608", "1.0"), page.gsInOrder().get(0));
    }

    /** Under PDF/A-1, which forbids transparency, no alpha is written, and one event says so. */
    @Test
    public void pdfA1WritesNoAlpha() throws Exception {
        Page page = new Page("PDF/A-1b");
        page.painter.fillRect(new Rectangle(10, 10), BLACK_40);
        page.painter.fillRect(new Rectangle(10, 10), RED_40);
        assertTrue(page.gsInOrder().isEmpty());
        int ignored = 0;
        for (Event e : page.events) {
            if (e.getEventKey().equals("transparencyIgnored")) {
                ignored++;
            }
        }
        assertEquals(1, ignored);
    }

    /**
     * The reproducer's shape end to end: the text after a transparent run is preceded by an opaque gs, and the
     * border's alpha is on the stroke.
     */
    @Test
    public void theTextAfterATransparentRunIsOpaque() throws Exception {
        String conf = "<fop version=\"1.0\"><renderers><renderer mime=\"application/pdf\">"
                + "<filterList><value>null</value></filterList></renderer></renderers></fop>";
        FopFactory factory = new FopConfParser(new ByteArrayInputStream(conf.getBytes("UTF-8")),
                new File(".").toURI()).getFopFactoryBuilder().build();
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"300pt\" page-height=\"400pt\" margin=\"20pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\" "
                + "font-family=\"Helvetica\" font-size=\"12pt\">"
                + "<fo:block>BEFORE <fo:inline color=\"#C0000099\">TRANSPARENT</fo:inline> AFTER</fo:block>"
                + "<fo:block border=\"2pt solid #0000FF80\">BORDER</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_PDF, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        String pdf = out.toString("ISO-8859-1");

        Map<String, String> dicts = new HashMap<String, String>();
        Matcher d = Pattern.compile("(\\d+) 0 obj\n<<\n/Type /ExtGState\n([^>]*)>>").matcher(pdf);
        while (d.find()) {
            dicts.put(d.group(1), d.group(2).replace("\n", " ").trim());
        }
        Map<String, String> names = new HashMap<String, String>();
        Matcher n = Pattern.compile("/(GS\\d+) (\\d+) 0 R").matcher(pdf);
        while (n.find()) {
            names.put(n.group(1), dicts.get(n.group(2)));
        }
        int run = pdf.indexOf("(TRANSPARENT)");
        int after = pdf.indexOf("( AFTER)");
        assertTrue(run > 0 && after > run);
        Matcher back = Pattern.compile("/(GS\\d+) gs").matcher(pdf.substring(run, after));
        assertTrue("no gs between the run and the plain text", back.find());
        assertEquals("/ca 1.0 /CA 1.0", names.get(back.group(1)));
        assertTrue(names.toString(), names.containsValue("/ca 1.0 /CA 0.5019608"));
        assertTrue(names.toString(), names.containsValue("/ca 0.6 /CA 1.0"));
    }
}
