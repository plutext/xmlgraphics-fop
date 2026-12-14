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
 * Apache FOP 2.12: hook anchor-lines, a marked block's lines told to the anchor listener (fop/CR-088). See README.md,
 * "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopConfParser;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.docx4j.AnchorKeys;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * Hook {@code anchor-lines} (fop/CR-088, docx4j CR-100 phase 7): an {@code fo:block} with an id and
 * {@code docx4j:anchor="lines"} is told to the anchor listener line by line, on every page and in every column, with
 * its page part's extent; in static content its lines, and the anchors on them, on every page.
 */
public class AnchorLinesTestCase {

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

    /** Records the listener's calls, in order. */
    static final class Recorder implements Consumer<Map<String, Object>> {
        final List<Map<String, Object>> calls = new ArrayList<Map<String, Object>>();

        public void accept(Map<String, Object> m) {
            calls.add(m);
        }

        /** The calls of one kind for one id, in order. */
        List<Map<String, Object>> of(String id, String kind) {
            List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
            for (Map<String, Object> m : calls) {
                if (id.equals(m.get(AnchorKeys.ID)) && kind.equals(m.get(AnchorKeys.KIND))) {
                    out.add(m);
                }
            }
            return out;
        }
    }

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    private static final String TEXT = "Alpha bravo charlie delta echo foxtrot golf hotel india juliet kilo lima mike "
            + "november oscar papa quebec romeo sierra tango uniform victor whiskey xray yankee zulu.";

    /**
     * A page 200pt by 160pt, its body 36pt in from the top and bottom, 88pt tall: six lines of 14pt. A lead block of
     * two lines, then the block under test (space 10pt before, 6pt after), then a tail block; a header holding a
     * block with a marker.
     * @param columns the body's column count
     * @param mark the marked blocks' docx4j:anchor
     */
    private static String fo(int columns, String mark) {
        String block = "font-family=\"Test Serif\" font-size=\"12pt\" line-height=\"14pt\"";
        return "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\" "
                + "page-width=\"200pt\" page-height=\"160pt\" margin=\"0pt\"><fo:region-body margin=\"36pt 20pt\" "
                + "column-count=\"" + columns + "\" column-gap=\"10pt\"/><fo:region-before extent=\"30pt\"/>"
                + "</fo:simple-page-master></fo:layout-master-set><fo:page-sequence master-reference=\"m\">"
                + "<fo:static-content flow-name=\"xsl-region-before\"><fo:block id=\"h\" " + block + " " + mark + ">"
                + "Head <fo:wrapper id=\"hm\" docx4j:anchor=\"true\"/>marked</fo:block>"
                + "<fo:block " + block + ">Other <fo:wrapper id=\"um\" docx4j:anchor=\"true\"/>head</fo:block>"
                + "</fo:static-content><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block " + block + ">Lead one two three four five six seven eight nine ten.</fo:block>"
                + "<fo:block id=\"p\" " + block + " space-before=\"10pt\" space-after=\"6pt\" " + mark + ">" + TEXT
                + "<fo:block id=\"nested\">Nested.</fo:block>" + TEXT + "</fo:block>"
                + "<fo:block " + block + ">Tail.</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    private static FopFactory factory() throws Exception {
        File conf = File.createTempFile("fop", ".xml");
        conf.deleteOnExit();
        String fonts = "<fonts><font embed-url=\"" + fontFile.toURI() + "\">"
                + "<font-triplet name=\"Test Serif\" style=\"normal\" weight=\"normal\"/></font></fonts>";
        Files.write(conf.toPath(), ("<fop version=\"1.0\"><use-cache>false</use-cache><renderers>"
                + "<renderer mime=\"application/pdf\">" + fonts + "</renderer>"
                + "</renderers></fop>").getBytes(StandardCharsets.UTF_8));
        FopFactoryBuilder b = new FopConfParser(conf).getFopFactoryBuilder();
        return b.build();
    }

    private static Recorder render(String fo) throws Exception {
        Recorder r = new Recorder();
        FopFactory factory = factory();
        FOUserAgent ua = factory.newFOUserAgent();
        ua.setAnchorListener(r);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_PDF, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes(StandardCharsets.UTF_8))),
                new SAXResult(fop.getDefaultHandler()));
        return r;
    }

    private static double d(Map<String, Object> m, String key) {
        return (Double) m.get(key);
    }

    private static int i(Map<String, Object> m, String key) {
        return (Integer) m.get(key);
    }

    private static final String LINES = "docx4j:anchor=\"lines\"";

    /** One call per line of the marked block, in order, across its pages, with each page part's extent. */
    @Test
    public void eachLineOfAMarkedBlockIsTold() throws Exception {
        Recorder r = render(fo(1, LINES));
        List<Map<String, Object>> lines = r.of("p", AnchorKeys.KIND_LINE);
        assertTrue(lines.size() > 10);
        int lastPage = 0;
        for (int n = 0; n < lines.size(); n++) {
            Map<String, Object> m = lines.get(n);
            assertEquals("the line's index", n, i(m, AnchorKeys.LINE_INDEX));
            assertEquals("body", m.get(AnchorKeys.REGION));
            assertEquals(0, i(m, AnchorKeys.COLUMN));
            assertEquals(Boolean.TRUE, m.get(AnchorKeys.UPRIGHT));
            assertEquals(20, d(m, AnchorKeys.X), 0.001);
            assertTrue(i(m, AnchorKeys.PAGE_INDEX) >= lastPage);
            lastPage = i(m, AnchorKeys.PAGE_INDEX);
            assertEquals(14, d(m, AnchorKeys.LINE_BOTTOM) - d(m, AnchorKeys.LINE_TOP), 0.001);
            assertTrue(d(m, AnchorKeys.BLOCK_TOP) <= d(m, AnchorKeys.LINE_TOP));
            assertTrue(d(m, AnchorKeys.BLOCK_BOTTOM) >= d(m, AnchorKeys.LINE_BOTTOM));
        }
        assertTrue("over more than one page", lastPage > 0);
        // the first page's part: the lead block's three lines (36 to 78), then the 10pt space before
        Map<String, Object> first = lines.get(0);
        assertEquals(0, i(first, AnchorKeys.PAGE_INDEX));
        assertEquals(88, d(first, AnchorKeys.LINE_TOP), 0.001);
        assertEquals(78, d(first, AnchorKeys.BLOCK_TOP), 0.001);
        // that part ends at its last line: no space after at the break
        Map<String, Object> lastOnFirst = lastOnPage(lines, 0);
        assertEquals(d(lastOnFirst, AnchorKeys.LINE_BOTTOM), d(first, AnchorKeys.BLOCK_BOTTOM), 0.001);
        // a later page's part starts at the region's top, its space before not repeated
        Map<String, Object> second = firstOnPage(lines, 1);
        assertEquals(36, d(second, AnchorKeys.LINE_TOP), 0.001);
        assertEquals(36, d(second, AnchorKeys.BLOCK_TOP), 0.001);
        // the last part ends 6pt below its last line: the space after
        Map<String, Object> last = lines.get(lines.size() - 1);
        assertEquals(d(last, AnchorKeys.LINE_BOTTOM) + 6, d(last, AnchorKeys.BLOCK_BOTTOM), 0.001);
        // the nested block's line is its own, not told as the marked block's
        Map<String, Object> nested = r.of("nested", AnchorKeys.KIND_BLOCK).get(0);
        for (Map<String, Object> m : lines) {
            assertTrue(i(m, AnchorKeys.PAGE_INDEX) != i(nested, AnchorKeys.PAGE_INDEX)
                    || d(m, AnchorKeys.LINE_TOP) != d(nested, AnchorKeys.TOP));
        }
        assertTrue(r.of("nested", AnchorKeys.KIND_LINE).isEmpty());
    }

    /** In two columns: each line's column, the index running on from one column to the next. */
    @Test
    public void aLineTellsItsColumn() throws Exception {
        List<Map<String, Object>> lines = render(fo(2, LINES)).of("p", AnchorKeys.KIND_LINE);
        boolean second = false;
        for (int n = 0; n < lines.size(); n++) {
            Map<String, Object> m = lines.get(n);
            assertEquals(n, i(m, AnchorKeys.LINE_INDEX));
            int column = i(m, AnchorKeys.COLUMN);
            assertTrue(column == 0 || column == 1);
            // the columns 80pt wide with a 10pt gap, from x 20
            assertEquals(column == 0 ? 20 : 105, d(m, AnchorKeys.X), 0.001);
            second |= column == 1;
        }
        assertTrue("a line in the second column", second);
    }

    /** In static content a marked block's lines, and the anchors on them, are told on every page; others once. */
    @Test
    public void staticContentIsToldOnEveryPage() throws Exception {
        Recorder r = render(fo(1, LINES));
        int pages = 0;
        for (Map<String, Object> m : r.calls) {
            pages = Math.max(pages, i(m, AnchorKeys.PAGE_INDEX) + 1);
        }
        assertTrue(pages > 1);
        List<Map<String, Object>> head = r.of("h", AnchorKeys.KIND_LINE);
        List<Map<String, Object>> marker = r.of("hm", AnchorKeys.KIND_INLINE);
        assertEquals(pages, head.size());
        assertEquals(pages, marker.size());
        for (int p = 0; p < pages; p++) {
            assertEquals(p, i(head.get(p), AnchorKeys.PAGE_INDEX));
            assertEquals(0, i(head.get(p), AnchorKeys.LINE_INDEX));
            assertEquals("before", head.get(p).get(AnchorKeys.REGION));
            assertEquals(-1, i(head.get(p), AnchorKeys.COLUMN));
            assertEquals(p, i(marker.get(p), AnchorKeys.PAGE_INDEX));
            assertEquals(d(marker.get(0), AnchorKeys.X), d(marker.get(p), AnchorKeys.X), 0.001);
        }
        // a marker in an unmarked header block: the first page only, as before
        assertEquals(1, r.of("um", AnchorKeys.KIND_INLINE).size());
        assertEquals(1, r.of("h", AnchorKeys.KIND_BLOCK).size());
    }

    /** Unmarked, no line is told, and the header's marker once. */
    @Test
    public void unmarkedNothingChanges() throws Exception {
        Recorder r = render(fo(1, ""));
        for (Map<String, Object> m : r.calls) {
            assertTrue(!AnchorKeys.KIND_LINE.equals(m.get(AnchorKeys.KIND)));
        }
        assertEquals(1, r.of("hm", AnchorKeys.KIND_INLINE).size());
    }

    /**
     * docx4j:change on inlines: a change running over pages in a block also marked for its lines, two changes on one
     * line, an empty marked block, a changed run in the header; a run of no change on its own line.
     */
    private static String changes() {
        String block = "font-family=\"Test Serif\" font-size=\"12pt\" line-height=\"14pt\"";
        return "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\" "
                + "page-width=\"200pt\" page-height=\"160pt\" margin=\"0pt\"><fo:region-body margin=\"36pt 20pt\"/>"
                + "<fo:region-before extent=\"30pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:static-content flow-name=\"xsl-region-before\">"
                + "<fo:block " + block + ">Head <fo:inline docx4j:change=\"h\">changed</fo:inline></fo:block>"
                + "</fo:static-content><fo:flow flow-name=\"xsl-region-body\">"
                + "<fo:block " + block + ">Lead one two three four five six seven eight nine ten.</fo:block>"
                + "<fo:block id=\"c\" docx4j:anchor=\"lines\" " + block + ">Before <fo:inline docx4j:change=\"7\">"
                + TEXT + " " + TEXT + "</fo:inline></fo:block>"
                + "<fo:block " + block + "><fo:inline docx4j:change=\"1\">one</fo:inline> "
                + "<fo:inline docx4j:change=\"2\">two</fo:inline></fo:block>"
                + "<fo:block " + block + ">Unchanged text.</fo:block>"
                + "<fo:block docx4j:change=\"9\" " + block + "/>"
                + "<fo:block id=\"mk\" docx4j:anchor=\"lines\" docx4j:change-mark=\"m\" " + block + ">" + TEXT
                + "</fo:block></fo:flow></fo:page-sequence></fo:root>";
    }

    private static List<Map<String, Object>> changeLines(Recorder r, String change) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> m : r.calls) {
            if (AnchorKeys.KIND_CHANGE_LINE.equals(m.get(AnchorKeys.KIND)) && change.equals(m.get(AnchorKeys.CHANGE))) {
                out.add(m);
            }
        }
        return out;
    }

    /** Each line holding a changed run is told of, over pages, as the block's own lines are. */
    @Test
    public void eachLineOfAChangeIsTold() throws Exception {
        Recorder r = render(changes());
        List<Map<String, Object>> lines = r.of("c", AnchorKeys.KIND_LINE);
        List<Map<String, Object>> changed = changeLines(r, "7");
        assertEquals("every line of the block holds the change", lines.size(), changed.size());
        boolean secondPage = false;
        for (int n = 0; n < lines.size(); n++) {
            Map<String, Object> l = lines.get(n);
            Map<String, Object> c = changed.get(n);
            assertEquals(i(l, AnchorKeys.PAGE_INDEX), i(c, AnchorKeys.PAGE_INDEX));
            assertEquals(d(l, AnchorKeys.LINE_TOP), d(c, AnchorKeys.LINE_TOP), 0.001);
            assertEquals(d(l, AnchorKeys.LINE_BOTTOM), d(c, AnchorKeys.LINE_BOTTOM), 0.001);
            assertEquals(d(l, AnchorKeys.BLOCK_TOP), d(c, AnchorKeys.BLOCK_TOP), 0.001);
            assertEquals(d(l, AnchorKeys.BLOCK_BOTTOM), d(c, AnchorKeys.BLOCK_BOTTOM), 0.001);
            assertEquals("c", c.get(AnchorKeys.ID));
            assertEquals("body", c.get(AnchorKeys.REGION));
            assertEquals(0, i(c, AnchorKeys.COLUMN));
            secondPage |= i(c, AnchorKeys.PAGE_INDEX) > 0;
        }
        assertTrue("over a page break", secondPage);
    }

    /** Two changes on a line: a call for each; a line of no change: none; an empty marked block: its place. */
    @Test
    public void eachChangeOnALineAndAnEmptyBlock() throws Exception {
        Recorder r = render(changes());
        List<Map<String, Object>> one = changeLines(r, "1");
        List<Map<String, Object>> two = changeLines(r, "2");
        assertEquals(1, one.size());
        assertEquals(1, two.size());
        assertEquals(d(one.get(0), AnchorKeys.LINE_TOP), d(two.get(0), AnchorKeys.LINE_TOP), 0.001);
        assertEquals(null, one.get(0).get(AnchorKeys.ID));
        List<Map<String, Object>> empty = changeLines(r, "9");
        assertEquals(1, empty.size());
        assertTrue(d(empty.get(0), AnchorKeys.LINE_TOP) >= d(two.get(0), AnchorKeys.LINE_BOTTOM));
        int calls = 0;
        for (Map<String, Object> m : r.calls) {
            if (AnchorKeys.KIND_CHANGE_LINE.equals(m.get(AnchorKeys.KIND))) {
                calls++;
            }
        }
        int pages = changeLines(r, "h").size();
        assertEquals("no call for the unchanged line", r.of("c", AnchorKeys.KIND_LINE).size() + 2 + 1 + pages + 1,
                calls);
    }

    /** A paragraph mark's change: one call, for the block's last line. */
    @Test
    public void aParagraphMarksChangeBarsItsLastLine() throws Exception {
        Recorder r = render(changes());
        List<Map<String, Object>> lines = r.of("mk", AnchorKeys.KIND_LINE);
        assertTrue(lines.size() > 1);
        List<Map<String, Object>> mark = changeLines(r, "m");
        assertEquals(1, mark.size());
        Map<String, Object> last = lines.get(lines.size() - 1);
        assertEquals(i(last, AnchorKeys.PAGE_INDEX), i(mark.get(0), AnchorKeys.PAGE_INDEX));
        assertEquals(d(last, AnchorKeys.LINE_TOP), d(mark.get(0), AnchorKeys.LINE_TOP), 0.001);
        assertEquals("mk", mark.get(0).get(AnchorKeys.ID));
    }

    /** A changed run in static content is told of on every page. */
    @Test
    public void aChangeInStaticContentOnEveryPage() throws Exception {
        Recorder r = render(changes());
        int pages = 0;
        for (Map<String, Object> m : r.calls) {
            pages = Math.max(pages, i(m, AnchorKeys.PAGE_INDEX) + 1);
        }
        List<Map<String, Object>> head = changeLines(r, "h");
        assertTrue(pages > 1);
        assertEquals(pages, head.size());
        for (int p = 0; p < pages; p++) {
            assertEquals(p, i(head.get(p), AnchorKeys.PAGE_INDEX));
            assertEquals("before", head.get(p).get(AnchorKeys.REGION));
            assertEquals(-1, i(head.get(p), AnchorKeys.COLUMN));
        }
    }

    private static Map<String, Object> firstOnPage(List<Map<String, Object>> lines, int page) {
        for (Map<String, Object> m : lines) {
            if (i(m, AnchorKeys.PAGE_INDEX) == page) {
                return m;
            }
        }
        throw new AssertionError("no line on page " + page);
    }

    private static Map<String, Object> lastOnPage(List<Map<String, Object>> lines, int page) {
        Map<String, Object> last = null;
        for (Map<String, Object> m : lines) {
            if (i(m, AnchorKeys.PAGE_INDEX) == page) {
                last = m;
            }
        }
        return last;
    }
}
