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
 * Apache FOP 2.12: a double border's parts on the paint grid (fop/CR-089). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * On the paint grid (fop/CR-085) a double border's two lines and its gap are each whole units, as Word draws them
 * (fop/CR-089). Word's da01 probe draws w:sz 12's double border as two rules of 1.44pt with a gap of 1.44pt on a 300
 * dpi device and on a 600 dpi one alike: the border's width, 4.5pt, truncated to whole units as one, would be 4.44 at
 * 0.12pt, three parts of 1.48. A solid border keeps CR-085's rule.
 */
public class DoubleBorderGridTestCase {

    private static final Pattern BOTTOM = Pattern.compile("<border-rect [^>]*bottom=\"\\((\\w+),[^,]*,(\\d+)");

    private static String fo(String grid, String border) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + " xmlns:docx4j=\"http://docx4j.org/fop/word-layout\">"
                + "<fo:layout-master-set><fo:simple-page-master master-name=\"p\" page-width=\"612pt\""
                + " page-height=\"792pt\" margin=\"72pt\""
                + (grid == null ? "" : " docx4j:paint-grid=\"" + grid + "\"") + "><fo:region-body/>"
                + "</fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"p\"><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block border-after-width=\"" + border.split(" ")[0] + "\" border-after-style=\""
                + border.split(" ")[1] + "\" border-after-color=\"black\" space-before=\"3.3pt\">A bordered"
                + " paragraph</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    /** The style and width, millipoints, of the first bottom border the page paints. */
    private static String[] bottom(String grid, String border) throws Exception {
        FopFactory factory = new FopFactoryBuilder(new File(".").toURI()).build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_IF, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo(grid, border).getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        Matcher m = BOTTOM.matcher(new String(out.toByteArray(), StandardCharsets.UTF_8));
        assertTrue("a bottom border is painted", m.find());
        return new String[] {m.group(1), m.group(2)};
    }

    @Test
    public void aDoubleBordersPartsAreWholeUnitsAt600Dpi() throws Exception {
        assertEquals("4320", bottom("0.12pt", "4.5pt double black")[1]);
        assertEquals("double", bottom("0.12pt", "4.5pt double black")[0]);
        // w:sz 4: rules of 0.48 and a gap of 0.48
        assertEquals("1440", bottom("0.12pt", "1.5pt double black")[1]);
    }

    @Test
    public void aDoubleBordersPartsAreWholeUnitsAt300Dpi() throws Exception {
        assertEquals("4320", bottom("0.24pt", "4.5pt double black")[1]);
        assertEquals("1440", bottom("0.24pt", "1.5pt double black")[1]);
    }

    @Test
    public void aSolidBorderIsTruncatedWhole() throws Exception {
        assertEquals("4440", bottom("0.12pt", "4.5pt solid black")[1]);
    }

    @Test
    public void offTheGridNothingChanges() throws Exception {
        assertEquals("4500", bottom(null, "4.5pt double black")[1]);
    }
}
