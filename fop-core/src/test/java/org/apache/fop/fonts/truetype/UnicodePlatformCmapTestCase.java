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
 * Apache FOP 2.12: a Unicode-platform cmap subtable read where the font has no Microsoft-platform one
 * (fop/CR-095). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.fonts.truetype;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.io.InternalResourceResolver;
import org.apache.fop.apps.io.ResourceResolverFactory;
import org.apache.fop.fonts.CMapSegment;
import org.apache.fop.fonts.CustomFont;
import org.apache.fop.fonts.EmbeddingMode;
import org.apache.fop.fonts.EncodingMode;

/**
 * A font whose only Unicode character maps are the Unicode platform's (platform 0), as many of the faces macOS ships
 * are (Helvetica, Geneva, Courier ...), is read through them: the test tree's fonts with their Microsoft-platform
 * cmap records relabelled to the Unicode platform's map their characters to the same glyphs as the originals.
 */
public class UnicodePlatformCmapTestCase {

    private static final String DEJAVU = "test/resources/fonts/ttf/DejaVuLGCSerif.ttf";

    /** Has (3,10) format 12 too, so it has characters outside the BMP. */
    private static final String ANDROID_EMOJI = "test/resources/fonts/ttf/AndroidEmoji.ttf";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void aBmpMapOnTheUnicodePlatformIsRead() throws IOException {
        byte[] original = Files.readAllBytes(Paths.get(DEJAVU));
        byte[] relabelled = relabelled(original);
        TTFFile before = read(original);
        TTFFile after = read(relabelled);
        assertEquals(before.getCMaps(), after.getCMaps());
        assertTrue(after.getCMaps().size() > 100);
    }

    @Test
    public void aFullRepertoireMapOnTheUnicodePlatformIsRead() throws IOException {
        byte[] original = Files.readAllBytes(Paths.get(ANDROID_EMOJI));
        byte[] relabelled = relabelled(original);
        TTFFile before = read(original);
        TTFFile after = read(relabelled);
        assertEquals(before.getCMaps(), after.getCMaps());
        boolean beyondBmp = false;
        for (CMapSegment s : after.getCMaps()) {
            beyondBmp |= s.getUnicodeEnd() > 0xFFFF;
        }
        assertTrue("the (0,4) map read, not the (0,3) one", beyondBmp);
    }

    @Test
    public void theLoaderLoadsIt() throws IOException {
        File font = tmp.newFile("DejaVuLGCSerif-unicode-platform.ttf");
        OutputStream out = new FileOutputStream(font);
        try {
            out.write(relabelled(Files.readAllBytes(Paths.get(DEJAVU))));
        } finally {
            out.close();
        }
        CustomFont before = load(new File(DEJAVU));
        CustomFont after = load(font);
        assertEquals(before.getFullName(), after.getFullName());
        for (char c : "AéΩ€".toCharArray()) {
            assertTrue(after.hasChar(c));
        }
    }

    private static TTFFile read(byte[] font) throws IOException {
        FontFileReader reader = new FontFileReader(new ByteArrayInputStream(font));
        TTFFile ttf = new TTFFile(false, false);
        assertTrue("the cmap read", ttf.readFont(reader, OFFontLoader.readHeader(reader), (String) null));
        return ttf;
    }

    private static CustomFont load(File font) throws IOException {
        InternalResourceResolver resolver = ResourceResolverFactory.createDefaultInternalResourceResolver(
                new File(".").toURI());
        OFFontLoader loader = new OFFontLoader(font.toURI(), null, true, EmbeddingMode.AUTO, EncodingMode.AUTO,
                false, false, resolver, false, false, false);
        return loader.getFont();
    }

    /**
     * A copy of a font with its cmap's (3,1) records labelled (0,3) and its (3,10) records (0,4), so that it has no
     * Microsoft-platform character map left.
     */
    private static byte[] relabelled(byte[] font) {
        byte[] b = font.clone();
        int numTables = u16(b, 4);
        for (int i = 0; i < numTables; i++) {
            int record = 12 + 16 * i;
            if (b[record] == 'c' && b[record + 1] == 'm' && b[record + 2] == 'a' && b[record + 3] == 'p') {
                int cmap = (int) u32(b, record + 8);
                int subtables = u16(b, cmap + 2);
                int relabelled = 0;
                for (int k = 0; k < subtables; k++) {
                    int r = cmap + 4 + 8 * k;
                    int platform = u16(b, r);
                    int encoding = u16(b, r + 2);
                    if (platform == 3 && (encoding == 1 || encoding == 10)) {
                        put16(b, r, 0);
                        if (encoding == 1) {
                            put16(b, r + 2, 3);
                        } else {
                            put16(b, r + 2, 4);
                        }
                        relabelled++;
                    }
                }
                assertTrue(relabelled > 0);
                return b;
            }
        }
        throw new AssertionError("no cmap");
    }

    private static int u16(byte[] b, int at) {
        return ((b[at] & 0xff) << 8) | (b[at + 1] & 0xff);
    }

    private static long u32(byte[] b, int at) {
        return ((long) u16(b, at) << 16) | u16(b, at + 2);
    }

    private static void put16(byte[] b, int at, int v) {
        b[at] = (byte) (v >> 8);
        b[at + 1] = (byte) v;
    }
}
