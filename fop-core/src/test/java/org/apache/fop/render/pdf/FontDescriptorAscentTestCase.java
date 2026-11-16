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
 * Apache FOP 2.12: a font descriptor's ascent and descent (fop/CR-049, Enterprise CR-001 item 77). See README.md,
 * "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.pdf;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDFontDescriptor;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.pdf.PDFCIDFontDescriptor;

/**
 * A font's descriptor declares the ascent and descent Word declares, not the font's bounding box. DejaVu LGC Serif
 * has, per 1000 units: hhea 928 and -236, OS/2 typo 759 and -240 as FOP converts them (which it lays text out
 * with), a bounding box from -347 to 1242. Word's rule gives 928 and -240; the bounding box gave a CID font 1242 and
 * -347, and a single-byte font declared 759 and -240.
 */
public class FontDescriptorAscentTestCase {

    private static PDFontDescriptor descriptor(String encodingMode) throws Exception {
        String conf = "<fop version=\"1.0\"><renderers><renderer mime=\"application/pdf\">"
                + "<filterList><value>null</value></filterList><fonts>"
                + "<font embed-url=\"test/resources/fonts/ttf/DejaVuLGCSerif.ttf\""
                + (encodingMode == null ? "" : " encoding-mode=\"" + encodingMode + "\"") + ">"
                + "<font-triplet name=\"DejaVuLGCSerif\" style=\"normal\" weight=\"normal\"/></font>"
                + "</fonts></renderer></renderers></fop>";
        FopFactory factory = new FopConfParser(new ByteArrayInputStream(conf.getBytes("UTF-8")),
                new File(".").toURI()).getFopFactoryBuilder().build();
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"300pt\" page-height=\"200pt\" margin=\"20pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\" "
                + "font-family=\"DejaVuLGCSerif\" font-size=\"11pt\"><fo:block>Selection height</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_PDF, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        try (PDDocument doc = Loader.loadPDF(out.toByteArray())) {
            PDResources resources = doc.getPage(0).getResources();
            for (COSName name : resources.getFontNames()) {
                PDFont font = resources.getFont(name);
                if (font.getName().contains("DejaVuLGCSerif")) {
                    return (font instanceof PDType0Font) ? ((PDType0Font) font).getDescendantFont().getFontDescriptor()
                            : font.getFontDescriptor();
                }
            }
        }
        return null;
    }

    /** A CID font (FOP's default for TrueType): Word's ascent and descent, not the bounding box's top and bottom. */
    @Test
    public void aCidFontDeclaresWordsAscentAndDescent() throws Exception {
        PDFontDescriptor d = descriptor(null);
        assertNotNull(d);
        assertEquals(928f, d.getAscent(), 0f);
        assertEquals(-240f, d.getDescent(), 0f);
        assertEquals(1242f, d.getFontBoundingBox().getUpperRightY(), 1f);
    }

    /** A single-byte font: the same, where it declared the typo ascender FOP lays text out with. */
    @Test
    public void aSingleByteFontDeclaresTheSame() throws Exception {
        PDFontDescriptor d = descriptor("single-byte");
        assertNotNull(d);
        assertEquals(928f, d.getAscent(), 0f);
        assertEquals(-240f, d.getDescent(), 0f);
    }

    /** The CID descriptor's constructors: the font's own ascent and descent, or, as before, the box's. */
    @Test
    public void theCidDescriptorsConstructors() {
        int[] box = {-500, -347, 1500, 1242};
        PDFCIDFontDescriptor own = new PDFCIDFontDescriptor("F", box, 760, -240, 700, 32, 0, 80, null);
        assertEquals(760, ((Number) own.get("Ascent")).intValue());
        assertEquals(-240, ((Number) own.get("Descent")).intValue());
        PDFCIDFontDescriptor boxed = new PDFCIDFontDescriptor("F", box, 700, 32, 0, 80, null);
        assertEquals(1242, ((Number) boxed.get("Ascent")).intValue());
        assertEquals(-347, ((Number) boxed.get("Descent")).intValue());
    }
}
