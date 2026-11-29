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
 * Apache FOP 2.12: a colour PNG's samples read as RGB where its embedded profile is not an RGB profile
 * (fop/CR-064). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_ColorSpace;
import java.awt.color.ICC_Profile;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.ComponentColorModel;
import java.awt.image.DataBuffer;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

import javax.imageio.ImageIO;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.xmlgraphics.image.loader.ImageInfo;
import org.apache.xmlgraphics.image.loader.impl.ImageRawPNG;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.pdf.FlateFilter;
import org.apache.fop.pdf.PDFDeviceColorSpace;
import org.apache.fop.pdf.PDFDocument;
import org.apache.fop.render.pdf.ImageRawPNGAdapter;
import org.apache.fop.render.ps.ImageEncoderPNG;

/**
 * A colour PNG (PNG colour types 2 and 6) whose embedded profile is a CMYK printer profile, which PNG does not allow
 * there (fop/CR-064). xmlgraphics-commons builds its colour model on the profile, four colour components where the
 * samples hold three, and FOP read four bytes a pixel from rows of three, past the end of the data
 * ({@code EOFException}, the document lost; docx4j CR-089 round 5's V3, corpus dfa5245504). Its samples are read as RGB
 * now, the profile ignored.
 */
public class RawPNGProfileColourTypeTestCase {

    private static ICC_Profile cmyk;

    /** The test tree's CMYK printer profile (surefire runs in fop/). */
    @BeforeClass
    public static void loadProfile() throws IOException {
        cmyk = ICC_Profile.getInstance("test/resources/color/ISOcoated_v2_300_bas.icc");
        assertEquals(ColorSpace.TYPE_CMYK, cmyk.getColorSpaceType());
    }

    /** A raw PNG whose model xmlgraphics-commons built on the CMYK profile, with alpha or not. */
    private static ImageRawPNG png(boolean alpha, final byte[] idat) {
        ColorModel cm = new ComponentColorModel(new ICC_ColorSpace(cmyk), alpha, false,
                alpha ? ColorModel.TRANSLUCENT : ColorModel.OPAQUE, DataBuffer.TYPE_BYTE);
        ImageRawPNG png = mock(ImageRawPNG.class);
        when(png.getColorModel()).thenReturn(cm);
        when(png.getColorSpace()).thenReturn(cm.getColorSpace());
        when(png.getICCProfile()).thenReturn(cmyk);
        when(png.getRenderingIntent()).thenReturn(-1);
        when(png.getBitDepth()).thenReturn(8);
        when(png.getSize()).thenReturn(RawPNGTestUtil.getImageSize());
        when(png.getInfo()).thenReturn(new ImageInfo("cmyk-profile.png", "image/png"));
        when(png.createInputStream()).thenAnswer(new Answer<InputStream>() {
            public InputStream answer(InvocationOnMock invocation) {
                return new ByteArrayInputStream(idat);
            }
        });
        return png;
    }

    @Test
    public void theColourModelIsTheSamples() {
        for (boolean alpha : new boolean[] {false, true}) {
            ImageRawPNG png = png(alpha, new byte[0]);
            assertTrue(RawPNGColorModel.ignoresProfile(png));
            ColorModel cm = RawPNGColorModel.of(png);
            assertEquals(ColorSpace.TYPE_RGB, cm.getColorSpace().getType());
            assertEquals(alpha ? 4 : 3, cm.getNumComponents());
            assertEquals(alpha, cm.hasAlpha());
            assertNull(RawPNGColorModel.iccProfile(png));
        }
    }

    @Test
    public void anRGBProfileIsKept() {
        ICC_Profile srgb = ICC_Profile.getInstance(ColorSpace.CS_sRGB);
        ImageRawPNG png = mock(ImageRawPNG.class);
        ColorModel cm = new ComponentColorModel(new ICC_ColorSpace(srgb), false, false, ColorModel.OPAQUE,
                DataBuffer.TYPE_BYTE);
        when(png.getColorModel()).thenReturn(cm);
        when(png.getICCProfile()).thenReturn(srgb);
        assertFalse(RawPNGColorModel.ignoresProfile(png));
        assertTrue(RawPNGColorModel.of(png) == cm);
        assertTrue(RawPNGColorModel.iccProfile(png) == srgb);
    }

    @Test
    public void thePDFImageIsRGB() throws IOException {
        for (boolean alpha : new boolean[] {false, true}) {
            byte[] idat = RawPNGTestUtil.buildGRGBAData(-1, 10, 20, 30, alpha ? 128 : -1);
            ImageRawPNGAdapter adapter = new ImageRawPNGAdapter(png(alpha, idat), "cmyk");
            adapter.setup(new PDFDocument("test"));
            assertEquals(3, ((FlateFilter) adapter.getPDFFilter()).getColors());
            assertEquals(PDFDeviceColorSpace.DEVICE_RGB, adapter.getColorSpace().getColorSpace());
            assertNull(adapter.getICCStream());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            adapter.outputContents(out);
            assertArrayEquals(RawPNGTestUtil.buildGRGBAData(-1, 10, 20, 30, -1), out.toByteArray());
        }
    }

    @Test
    public void thePostScriptImageIsRGB() throws IOException {
        for (boolean alpha : new boolean[] {false, true}) {
            byte[] idat = RawPNGTestUtil.buildGRGBAData(-1, 10, 20, 30, alpha ? 128 : -1);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            new ImageEncoderPNG(png(alpha, idat)).writeTo(out);
            assertArrayEquals(RawPNGTestUtil.buildGRGBAData(-1, 10, 20, 30, -1), out.toByteArray());
        }
    }

    /** An RGB PNG written by ImageIO, with an iCCP chunk holding the CMYK profile inserted after its header. */
    private static byte[] rgbPNGWithCMYKProfile() throws IOException {
        BufferedImage image = new BufferedImage(40, 20, BufferedImage.TYPE_3BYTE_BGR);
        for (int y = 0; y < 20; y++) {
            for (int x = 0; x < 40; x++) {
                image.setRGB(x, y, (x * 6) << 16 | (y * 12) << 8 | 0x40);
            }
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        byte[] bytes = png.toByteArray();

        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write("CMYK printer profile".getBytes("ISO-8859-1"));
        data.write(0);
        data.write(0);
        DeflaterOutputStream deflate = new DeflaterOutputStream(data);
        deflate.write(cmyk.getData());
        deflate.close();
        byte[] type = "iCCP".getBytes("ISO-8859-1");
        CRC32 crc = new CRC32();
        crc.update(type);
        crc.update(data.toByteArray());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        DataOutputStream chunks = new DataOutputStream(out);
        int afterHeader = 8 + 4 + 4 + 13 + 4; // the signature, then IHDR's length, type, data and CRC
        chunks.write(bytes, 0, afterHeader);
        chunks.writeInt(data.size());
        chunks.write(type);
        chunks.write(data.toByteArray());
        chunks.writeInt((int) crc.getValue());
        chunks.write(bytes, afterHeader, bytes.length - afterHeader);
        chunks.close();
        return out.toByteArray();
    }

    private static byte[] render(File picture, String mime) throws Exception {
        String fo = "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"p\" page-width=\"300pt\" page-height=\"300pt\""
                + " margin=\"20pt\"><fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block>A picture: <fo:external-graphic src=\"" + picture.toURI() + "\"/></fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
        FopFactory factory = FopFactory.newInstance(new File(".").toURI());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(mime, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        return out.toByteArray();
    }

    /** The whole path: xmlgraphics-commons' raw PNG loader, then FOP's PDF and PostScript output. */
    @Test
    public void aDocumentWithThePicture() throws Exception {
        File picture = File.createTempFile("cmyk-profile", ".png");
        try {
            Files.write(picture.toPath(), rgbPNGWithCMYKProfile());
            BufferedImage read = ImageIO.read(picture);
            assertEquals("ImageIO reads the picture as RGB", 3, read.getColorModel().getNumColorComponents());

            String pdf = new String(render(picture, MimeConstants.MIME_PDF), "ISO-8859-1");
            assertTrue("the image is in the PDF", pdf.contains("/Subtype /Image"));
            assertTrue("its colour space is RGB", pdf.contains("/ColorSpace /DeviceRGB"));
            // FOP's own DefaultRGB is an sRGB profile, of three components: the CMYK profile would be of four
            assertFalse("the CMYK profile is not embedded", pdf.contains("/N 4"));
            assertTrue("PostScript written", render(picture, MimeConstants.MIME_POSTSCRIPT).length > 0);
        } finally {
            picture.delete();
        }
    }
}
