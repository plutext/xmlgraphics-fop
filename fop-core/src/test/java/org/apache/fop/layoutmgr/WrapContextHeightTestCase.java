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
 * Apache FOP 2.12: tests of a wrap context's running height and its check mode (fop/CR-103). See README.md, "Changes
 * from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.fo.pagination.SideRegion;
import org.apache.fop.fo.pagination.StaticContent;
import org.apache.fop.layoutmgr.inline.LineLayoutManager;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-103 increment 2.2 (§4.5, §5): a wrap context's running height. In Word mode, in a header whose static content
 * holds a marked container, so that the region is a context, each line manager's top, as it begins, and the marked
 * container's holder's top, as the container registers, are predicted from the frames of the managers collecting,
 * their spaces, borders and paddings resolved as the space resolver resolves them. The check mode
 * ({@link WrapContext#CHECK_PROPERTY}, on in every test) compares each prediction with the resolved list and must find
 * nothing; the predictions are compared with the area tree too, each line's top as the renderer stacks it.
 */
public class WrapContextHeightTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    /** the check mode on for each test */
    @Before
    public void checkOn() {
        System.setProperty(WrapContext.CHECK_PROPERTY, "true");
    }

    /** and off after it, for the tests that follow in this JVM */
    @After
    public void checkOff() {
        System.clearProperty(WrapContext.CHECK_PROPERTY);
    }

    private static final String NS = "xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
            + " xmlns:fox=\"http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\""
            + WordLayoutElementMapping.URI + "\"";

    /** Word's exact line rule: every line 12pt */
    private static final String EXACT = "font-family=\"Courier\" font-size=\"10pt\" line-height=\"12pt\""
            + " docx4j:line-box=\"12pt\" docx4j:baseline=\"9pt\" docx4j:line-rule=\"exact\"";

    /** Word's auto line rule: a 14pt line box with 2.1pt of leading below it, Word mode's LeadingGlue */
    private static final String AUTO = "font-family=\"Courier\" font-size=\"12pt\" line-height=\"16.1pt\""
            + " docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" docx4j:line-rule=\"auto\"";

    /** some fifty Courier characters a line at 10pt in the 300pt region: this is three lines */
    private static final String LONG = "aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj kkkk llll mmmm nnnn oooo "
            + "pppp qqqq rrrr ssss tttt uuuu vvvv wwww xxxx yyyy zzzz";

    /** a holder of no height, docx4j's, holding a marked square container: it makes the region a context */
    private static final String HOLDER = "<fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\">"
            + "<fo:block-container absolute-position=\"absolute\" top=\"0pt\" left=\"0pt\" width=\"36pt\""
            + " height=\"24pt\" fox:wrap=\"square\" fox:wrap-sides=\"right\" fox:wrap-distances=\"0pt 0pt 0pt 0pt\""
            + " docx4j:anchored-band=\"word\"><fo:block font-family=\"Courier\" font-size=\"10pt\">X</fo:block>"
            + "</fo:block-container></fo:block-container>";

    /** the marked paragraph, ending a header that has none of its own */
    private static final String MARKED = "<fo:block " + EXACT + ">" + HOLDER + "Marked.</fo:block>";

    /** a 300 by 500pt page, its region-before 250pt and holding {@code header} */
    private static String page(String header) {
        return "<fo:root " + NS + "><fo:layout-master-set><fo:simple-page-master master-name=\"m\""
                + " page-width=\"300pt\" page-height=\"500pt\" margin=\"0pt\"><fo:region-body margin-top=\"250pt\"/>"
                + "<fo:region-before extent=\"250pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:static-content flow-name=\"xsl-region-before\">"
                + header + "</fo:static-content><fo:flow flow-name=\"xsl-region-body\"><fo:block>Body.</fo:block>"
                + "</fo:flow></fo:page-sequence></fo:root>";
    }

    private static String para(String id, String attributes, String text) {
        return "<fo:block id=\"" + id + "\" " + EXACT + attributes + ">" + text + "</fo:block>";
    }

    // ---- the tests ----

    /**
     * Paragraphs with space-before and space-after: a conditional space-before dropped at the context's top; a
     * space-after and the next space-before collapsing to the greater; a space-before of higher precedence winning
     * over a greater one; and auto-rule paragraphs, whose last line's leading is glue after it. Each line's top as
     * predicted, as laid, and, for the exact-rule paragraphs, as counted by hand.
     */
    @Test
    public void spacesBeforeAndAfterCollapse() throws Exception {
        String header = para("p1", " space-before=\"6pt\" space-after=\"10pt\"", "One.")
                + para("p2", " space-before=\"6pt\" space-after=\"4pt\"", "Two.")
                + para("p3", " space-before=\"20pt\" space-after=\"5pt\"", "Three.")
                + para("p4", " space-before=\"3pt\" space-before.precedence=\"2\"", "Four.")
                + "<fo:block id=\"p5\" " + AUTO + " space-before=\"7pt\" space-after=\"2pt\">" + LONG + "</fo:block>"
                + "<fo:block id=\"p6\" " + AUTO + " space-before=\"1pt\">Six.</fo:block>"
                + MARKED;
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        assertEquals("a conditional space-before dropped at the context's top", 0, first(predicted, "p1"));
        assertEquals("12pt of line, then 10pt: the greater of 10 after and 6 before", 22000, first(predicted, "p2"));
        assertEquals("34pt, then the greater of 4 after and 20 before", 54000, first(predicted, "p3"));
        assertEquals("66pt, then 3pt of precedence 2 over 5pt of precedence 0", 69000, first(predicted, "p4"));
        assertEquals("81pt, then the greater of 0 after and 7 before", 88000, first(predicted, "p5"));
    }

    /**
     * A paragraph with a border and padding, before, after, and at the context's top, where its border and padding
     * are kept: the lines after it below its after-border and padding, and the spaces round it collapsing outside
     * them.
     */
    @Test
    public void bordersAndPadding() throws Exception {
        String border = " border-before-style=\"solid\" border-before-width=\"2pt\" padding-before=\"3pt\""
                + " border-after-style=\"solid\" border-after-width=\"1pt\" padding-after=\"4pt\"";
        String header = para("q0", border + " space-before=\"6pt\"", "Bordered first.")
                + para("q1", " space-before=\"5pt\"", "Plain.")
                + para("q2", border + " space-before=\"6pt\" space-after=\"8pt\"", LONG)
                + para("q3", " space-before=\"5pt\"", "After.")
                + MARKED;
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        assertEquals("q2's lines below its 6pt, 2pt border and 3pt padding",
                first(predicted, "q1") + 12000 + 6000 + 2000 + 3000, first(predicted, "q2"));
        assertEquals("q3 below q2's three lines, its 4pt padding and 1pt border, and the greater of 8 and 5",
                first(predicted, "q2") + 36000 + 4000 + 1000 + 8000, first(predicted, "q3"));
    }

    /**
     * Nested blocks: a block's lines before and after a nested block, two managers of one block; a nested block
     * opening its parent, whose space-before meets the parent's at one junction; the paragraph after them.
     */
    @Test
    public void nestedBlocks() throws Exception {
        String header = para("n0", " space-after=\"3pt\"", "Before.")
                + "<fo:block id=\"outer\" " + EXACT + " space-before=\"4pt\" padding-before=\"2pt\">Outer one."
                + "<fo:block id=\"inner\" " + EXACT + " space-before=\"8pt\" space-after=\"3pt\""
                + " border-before-style=\"solid\" border-before-width=\"1pt\">" + LONG + "</fo:block>"
                + "Outer two.</fo:block>"
                + "<fo:block id=\"o2\" " + EXACT + " space-before=\"4pt\" space-after=\"6pt\">"
                + "<fo:block id=\"i2\" " + EXACT + " space-before=\"9pt\">Inner first.</fo:block>Then outer.</fo:block>"
                + para("n3", " space-before=\"2pt\"", "After.")
                + MARKED;
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        assertEquals("two line managers in the outer block", 2, predicted.get("outer").size());
        assertEquals("12pt of line, then the greater of 3 after and 4 before, and 2pt of padding", 18000,
                first(predicted, "outer"));
        assertEquals("30pt, then 8pt and 1pt of border", 39000, first(predicted, "inner"));
        assertEquals("three lines to 75pt, then the nested block's 3pt after", 78000,
                predicted.get("outer").get(1).intValue());
        assertEquals("90pt, then the nested block's 9pt and its parent's 4pt at one junction: the greater", 99000,
                first(predicted, "i2"));
        assertEquals("123pt, then the greater of 6 after and 2 before", 129000, first(predicted, "n3"));
    }

    /**
     * Lists: each item's label and body read from the item's top, as lists of their own, so a body's first
     * space-before, conditional, is dropped and the label's height is never added to the body's; a body's second
     * paragraph; a second item below the taller of the first's label and body; the paragraph after the list.
     */
    @Test
    public void listItems() throws Exception {
        String label = "<fo:list-item-label end-indent=\"label-end()\">";
        String body = "<fo:list-item-body start-indent=\"body-start()\">";
        String header = para("l0", " space-after=\"5pt\"", "Before the list.")
                + "<fo:list-block id=\"list\" provisional-distance-between-starts=\"36pt\""
                + " provisional-label-separation=\"6pt\" space-before=\"8pt\" space-after=\"4pt\">"
                + "<fo:list-item id=\"item1\" space-before=\"3pt\">" + label
                + para("lab1", "", "1. aa bb cc dd") + "</fo:list-item-label>" + body
                + para("bod1", " space-before=\"5pt\" space-after=\"2pt\"", "Short body.")
                + para("bod1b", " space-before=\"7pt\"", "Second body paragraph.")
                + "</fo:list-item-body></fo:list-item>"
                + "<fo:list-item id=\"item2\" space-before=\"6pt\">" + label
                + para("lab2", "", "2.") + "</fo:list-item-label>" + body
                + para("bod2", "", LONG) + "</fo:list-item-body></fo:list-item></fo:list-block>"
                + para("l3", " space-before=\"2pt\"", "After the list.")
                + MARKED;
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        assertEquals("12pt of line, then the greatest of 5 after, the list's 8 and the item's 3", 20000,
                first(predicted, "lab1"));
        assertEquals("the label and the body from the item's top, the body's first space dropped",
                first(predicted, "lab1"), first(predicted, "bod1"));
        assertEquals("the body's second paragraph below its first, the label's lines not counted",
                first(predicted, "bod1") + 12000 + 7000, first(predicted, "bod1b"));
        assertEquals(first(predicted, "lab2"), first(predicted, "bod2"));
    }

    /**
     * Block-containers in the flow, one of auto height with a border and padding and one of fixed height: each a box
     * of the frame it is in, the lines after it below it. Its own lines are in no context, so nothing is predicted for
     * them and the check mode doesn't count them missed.
     */
    @Test
    public void blockContainersInTheFlow() throws Exception {
        String header = para("c0", " space-after=\"4pt\"", "Before.")
                + "<fo:block-container id=\"bc1\" space-before=\"6pt\" space-after=\"3pt\" padding=\"3pt\""
                + " border-style=\"solid\" border-width=\"1pt\">" + para("inbc1", "", LONG) + "</fo:block-container>"
                + para("c1", " space-before=\"5pt\"", "Between.")
                + "<fo:block-container id=\"bc2\" height=\"30pt\" space-before=\"2pt\">" + para("inbc2", "", "Fixed.")
                + "</fo:block-container>"
                + para("c2", " space-before=\"1pt\"", "After.")
                + MARKED;
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        assertFalse("nothing predicted inside a container", predicted.containsKey("inbc1"));
        assertFalse(predicted.containsKey("inbc2"));
        assertEquals("the fixed container's 30pt and the greater of 0 and 1pt after it",
                first(predicted, "c1") + 12000 + 2000 + 30000 + 1000, first(predicted, "c2"));
    }

    /**
     * A holder after several paragraphs, of both line rules, a bordered one among them: its top, as its container
     * registers, is the running height there, which is its paragraph's first line's top, as laid.
     */
    @Test
    public void aHolderAfterSeveralParagraphs() throws Exception {
        String header = "<fo:block id=\"h0\" " + AUTO + " space-after=\"6pt\">" + LONG + "</fo:block>"
                + para("h1", " space-before=\"9pt\" border-before-style=\"solid\" border-before-width=\"1pt\""
                        + " padding-before=\"2pt\" padding-after=\"3pt\" space-after=\"2pt\"", "Bordered.")
                + "<fo:block id=\"h2\" " + EXACT + " space-before=\"4pt\">" + HOLDER + "The holder's paragraph."
                + "</fo:block>";
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        for (StaticContentLayoutManager sclm : made.headers()) {
            WrapContext context = sclm.getWrapContext();
            assertEquals(1, context.getObstacles().size());
            Obstacle obstacle = context.getObstacles().get(0);
            Integer holderTop = context.holderTop(obstacle);
            assertNotNull("the holder met in the frames", holderTop);
            assertEquals("the holder's top, its paragraph's first line's", first(predicted, "h2"),
                    holderTop.intValue());
            assertEquals(holderTop, context.topOf(obstacle.getLayoutManager().getParent()));
        }
    }

    /**
     * The check mode's {@code all}: a context for every static content in Word mode, marked or not, so that a corpus
     * run checks the running height. An unmarked header of lists, nested blocks, a table and a block-container is a
     * context, the check finds nothing, and the area tree is the same as with the check mode off. In FOP's own mode no
     * context is made.
     */
    @Test
    public void theCheckModesAllChecksAnUnmarkedHeaderAndChangesNothing() throws Exception {
        String header = para("a0", " space-after=\"4pt\"", LONG)
                + "<fo:list-block provisional-distance-between-starts=\"36pt\" space-before=\"3pt\">"
                + "<fo:list-item><fo:list-item-label end-indent=\"label-end()\">" + para("al", "", "1.")
                + "</fo:list-item-label><fo:list-item-body start-indent=\"body-start()\">"
                + para("ab", " space-before=\"2pt\"", LONG) + "</fo:list-item-body></fo:list-item></fo:list-block>"
                + "<fo:table table-layout=\"fixed\" width=\"300pt\" space-before=\"5pt\">"
                + "<fo:table-column column-width=\"300pt\"/><fo:table-body><fo:table-row><fo:table-cell>"
                + para("cell", "", "In a cell.") + "</fo:table-cell></fo:table-row></fo:table-body></fo:table>"
                + "<fo:block id=\"a1\" " + EXACT + " space-before=\"6pt\">Then."
                + para("a2", " space-before=\"3pt\"", "Nested.") + "</fo:block>"
                + "<fo:block-container height=\"20pt\">" + para("a3", "", "Boxed.") + "</fo:block-container>"
                + para("a4", " space-before=\"2pt\"", "Last.");
        System.clearProperty(WrapContext.CHECK_PROPERTY);
        String without = regionBefore(layOut(page(header), true).doc);
        System.setProperty(WrapContext.CHECK_PROPERTY, "all");
        Made made = layOut(page(header), true);
        Map<String, List<Integer>> predicted = checkedAndLaidAsPredicted(made);
        assertFalse("nothing predicted in a cell", predicted.containsKey("cell"));
        assertFalse("nothing predicted in a container", predicted.containsKey("a3"));
        assertEquals("the region laid as with the check mode off", without, regionBefore(made.doc));

        made = layOut(page(header), false);
        assertFalse(made.headers().isEmpty());
        for (StaticContentLayoutManager sclm : made.headers()) {
            assertNull("no context in FOP's own mode", sclm.getWrapContext());
        }
    }

    /**
     * The check mode reports what the frames don't see. A holder with a space-before of its own: a block-container
     * adds no frame, so its top is predicted above that space, here 4pt where the space resolver gives the greater
     * 5pt; docx4j's holder has none. And a block inside an inline: its lines are the inline's, in the line manager's
     * own list, and no frame reaches them, so their manager has no predicted top.
     */
    @Test
    public void theCheckModeReportsWhatTheFramesMiss() throws Exception {
        String holder = HOLDER.replace("<fo:block-container height=\"0pt\"",
                "<fo:block-container height=\"0pt\" space-before=\"5pt\"");
        Made made = layOut(page(para("m0", "", "Before.") + "<fo:block id=\"m1\" " + EXACT
                + " space-before=\"4pt\">" + holder + "Holder spaced.</fo:block>"), true);
        List<String> found = mismatches(made);
        assertEquals("one difference: " + found, 1, found.size());
        assertTrue(found.get(0), found.get(0).contains("BlockContainerLayoutManager")
                && found.get(0).contains("predicted at 16000 mpt, laid at 17000 mpt"));

        made = layOut(page(para("m2", "", "Text <fo:inline><fo:block id=\"m3\" " + EXACT + ">In an inline.</fo:block>"
                + "</fo:inline> more.") + MARKED), true);
        found = mismatches(made);
        assertEquals("one difference: " + found, 1, found.size());
        assertTrue(found.get(0), found.get(0).contains("id=m3") && found.get(0).contains("no predicted top"));
    }

    private static List<String> mismatches(Made made) {
        assertFalse(made.headers().isEmpty());
        List<String> out = new ArrayList<String>();
        for (StaticContentLayoutManager sclm : made.headers()) {
            out.addAll(sclm.getWrapContext().getMismatches());
        }
        return out;
    }

    // ---- the checks ----

    /**
     * For every header's context, the measuring layout's and the page's: the check mode compared each line's top and
     * found nothing; and the tops each predicted are those of the area tree, block by block, each line manager's top
     * that of the line beginning its run of lines in its block's area.
     * @return the predicted tops of the line managers, by their block's id, in order
     */
    private static Map<String, List<Integer>> checkedAndLaidAsPredicted(Made made) {
        assertFalse("a header laid out", made.headers().isEmpty());
        Map<String, List<Integer>> laid = runTops(made.doc, "regionBefore");
        Map<String, List<Integer>> predicted = null;
        for (StaticContentLayoutManager sclm : made.headers()) {
            WrapContext context = sclm.getWrapContext();
            assertNotNull("the header is a wrap context", context);
            assertTrue("the check mode on", context.isChecking());
            assertEquals("the check mode found nothing: " + context.getMismatches(), 0,
                    context.getMismatches().size());
            Map<String, List<Integer>> tops = new LinkedHashMap<String, List<Integer>>();
            int lines = 0;
            for (LayoutManager lm : context.getPredicted()) {
                if (lm instanceof LineLayoutManager) {
                    lines++;
                    String id = lm.getFObj().getId();
                    if (id != null && id.length() > 0) {
                        List<Integer> list = tops.get(id);
                        if (list == null) {
                            list = new ArrayList<Integer>();
                            tops.put(id, list);
                        }
                        list.add(context.topOf(lm));
                    }
                }
            }
            assertTrue("the check mode compared every line manager's top", context.getChecked() >= lines);
            for (Map.Entry<String, List<Integer>> e : tops.entrySet()) {
                assertEquals("block " + e.getKey() + ": the tops predicted are the area tree's", laid.get(e.getKey()),
                        e.getValue());
            }
            if (predicted == null) {
                predicted = tops;
            } else {
                assertEquals("the measuring layout and the page's alike", predicted, tops);
            }
        }
        return predicted;
    }

    private static int first(Map<String, List<Integer>> tops, String id) {
        List<Integer> list = tops.get(id);
        assertNotNull("a top predicted for " + id, list);
        return list.get(0);
    }

    // ---- the area tree ----

    /**
     * The tops of a region's lines, in millipoints from the region's top, as the renderer stacks the areas
     * (AbstractRenderer.renderBlocks and renderBlock): for each block area with a producer id, the top of each line
     * that begins a run of lines in it, the first or one after a child block. A viewport is a box: its lines aren't
     * read.
     */
    private static Map<String, List<Integer>> runTops(Document doc, String region) {
        Map<String, List<Integer>> out = new LinkedHashMap<String, List<Integer>>();
        stack((Element) doc.getElementsByTagNameNS("*", region).item(0), 0, out);
        return out;
    }

    private static void stack(Element parent, int contentTop, Map<String, List<Integer>> out) {
        String id = parent.getAttribute("prod-id");
        int y = contentTop;
        boolean inRun = false;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            Element e = (Element) n;
            if ("lineArea".equals(e.getLocalName())) {
                if (!inRun && id.length() > 0) {
                    List<Integer> list = out.get(id);
                    if (list == null) {
                        list = new ArrayList<Integer>();
                        out.put(id, list);
                    }
                    list.add(y);
                }
                inRun = true;
                y += alloc(e);
            } else if ("block".equals(e.getLocalName())) {
                inRun = false;
                String positioning = e.getAttribute("positioning");
                boolean positioned = "absolute".equals(positioning) || "fixed".equals(positioning);
                if (!"true".equals(e.getAttribute("is-viewport-area"))) {
                    stack(e, y + intAttr(e, "top-offset") + intAttr(e, "space-before") + bapBefore(e), out);
                }
                if (!positioned) {
                    y += alloc(e);
                }
            }
        }
    }

    /** an area's allocated block-progression dimension: its spaces, border, padding and content */
    private static int alloc(Element e) {
        if (e.hasAttribute("bpda")) {
            return intAttr(e, "bpda");
        }
        String[] bap = bap(e);
        return intAttr(e, "space-before") + Integer.parseInt(bap[2]) + intAttr(e, "bpd") + Integer.parseInt(bap[3])
                + intAttr(e, "space-after");
    }

    private static int bapBefore(Element e) {
        return Integer.parseInt(bap(e)[2]);
    }

    /** the area's border and padding: start, end, before, after */
    private static String[] bap(Element e) {
        String bap = e.getAttribute("bap");
        return bap.length() == 0 ? new String[] {"0", "0", "0", "0"} : bap.trim().split("\\s+");
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        return v.length() == 0 ? 0 : Integer.parseInt(v);
    }

    private static String regionBefore(Document doc) throws Exception {
        StringWriter w = new StringWriter();
        TransformerFactory.newInstance().newTransformer().transform(
                new DOMSource(doc.getElementsByTagNameNS("*", "regionBefore").item(0)), new StreamResult(w));
        return w.toString();
    }

    // ---- the layout ----

    /** a layout's area tree, and the static-content layout managers it made */
    private static final class Made {
        private final List<StaticContentLayoutManager> statics = new ArrayList<StaticContentLayoutManager>();
        private Document doc;

        /** the managers made for the header, the measuring layout's (if measured) and the page's */
        List<StaticContentLayoutManager> headers() {
            List<StaticContentLayoutManager> out = new ArrayList<StaticContentLayoutManager>();
            for (StaticContentLayoutManager sclm : statics) {
                if ("xsl-region-before".equals(((StaticContent) sclm.getFObj()).getFlowName())) {
                    out.add(sclm);
                }
            }
            return out;
        }
    }

    private static Made layOut(String fo, boolean word) throws Exception {
        File base = new File(".");
        FopFactoryBuilder plain = new FopFactoryBuilder(base.toURI());
        if (word) {
            plain.setWordLayout(WordLayoutTestSupport.settings());
        }
        final Made made = new Made();
        LayoutManagerMapping maker = new LayoutManagerMapping(plain.build().newFOUserAgent()) {
            @Override
            public StaticContentLayoutManager makeStaticContentLayoutManager(PageSequenceLayoutManager pslm,
                    StaticContent sc, SideRegion reg) {
                StaticContentLayoutManager sclm = super.makeStaticContentLayoutManager(pslm, sc, reg);
                made.statics.add(sclm);
                return sclm;
            }

            @Override
            public StaticContentLayoutManager makeStaticContentLayoutManager(PageSequenceLayoutManager pslm,
                    StaticContent sc, org.apache.fop.area.Block block) {
                StaticContentLayoutManager sclm = super.makeStaticContentLayoutManager(pslm, sc, block);
                made.statics.add(sclm);
                return sclm;
            }
        };
        FopFactoryBuilder b = new FopFactoryBuilder(base.toURI()).setLayoutManagerMakerOverride(maker);
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        TransformerFactory.newInstance().newTransformer().transform(
                new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        made.doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        return made;
    }
}
