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
 * Apache FOP 2.12: hook static-content-wrap, a block's lines in static content narrowed beside a positioned container
 * marked fox:wrap (fop/CR-087). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.inline;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * fop/CR-087: in Word mode, the lines of a footer's paragraph that follow a holder of no height, whose absolutely
 * positioned container is marked {@code fox:wrap="square"}, are narrowed while they cross the container's band, as
 * Word lays a footer's paragraph beside a wrap-around frame (docx4j CR-099 phase 6, fs06). The shape is docx4j's: the
 * holder is the paragraph's first child, the container spans the region (left and right 0, no width) and its block
 * is aligned to its side, so the container is as wide, for the wrap, as its text.
 *
 * <p>Courier 12pt on a 200pt region: the frame's "abcde" is 36pt wide, each line 14pt with 2.1pt of leading below
 * (1.15 lines), so a line's top is 16.1pt below the one before.</p>
 */
public class StaticContentWrapTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static final String WORD = "font-family=\"Courier\" font-size=\"12pt\" line-height=\"16.1pt\" "
            + "docx4j:line-box=\"14pt\" docx4j:baseline=\"11pt\" docx4j:line-rule=\"auto\"";

    private static final String MARK = "fox:wrap=\"square\" fox:wrap-sides=\"both\" "
            + "fox:wrap-distances=\"0pt 0pt 0pt 0pt\"";

    private static final String TEXT = "aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj kkkk llll mmmm nnnn oooo "
            + "pppp qqqq rrrr ssss tttt uuuu vvvv wwww xxxx";

    /**
     * @param container the absolutely positioned container's attributes
     * @param frameBlock the attributes of the block in it
     */
    private static String fo(String container, String frameBlock) {
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\" xmlns:fox=\""
                + "http://xmlgraphics.apache.org/fop/extensions\" xmlns:docx4j=\"" + WordLayoutElementMapping.URI
                + "\"><fo:layout-master-set><fo:simple-page-master master-name=\"m\" page-width=\"200pt\" "
                + "page-height=\"400pt\" margin=\"0pt\"><fo:region-body margin-bottom=\"150pt\"/>"
                + "<fo:region-after extent=\"150pt\"/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:static-content flow-name=\"xsl-region-after\">"
                + "<fo:block " + WORD + "><fo:block-container height=\"0pt\" start-indent=\"0pt\" end-indent=\"0pt\">"
                + "<fo:block-container absolute-position=\"absolute\" " + container + ">"
                + "<fo:block start-indent=\"0pt\" end-indent=\"0pt\" " + WORD + " " + frameBlock + ">abcde</fo:block>"
                + "</fo:block-container></fo:block-container>" + TEXT + "</fo:block></fo:static-content>"
                + "<fo:flow flow-name=\"xsl-region-body\"><fo:block>Body.</fo:block></fo:flow></fo:page-sequence>"
                + "</fo:root>";
    }

    private static Document areaTree(String fo, boolean word) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** The footer paragraph's own lines, those in no viewport (a block area marked as one): each {its width, its
     *  start indent}. */
    private static List<int[]> paragraphLines(Document doc) {
        Element region = (Element) doc.getElementsByTagName("regionAfter").item(0);
        NodeList lines = region.getElementsByTagName("lineArea");
        List<int[]> out = new ArrayList<int[]>();
        for (int i = 0; i < lines.getLength(); i++) {
            Element line = (Element) lines.item(i);
            if (inViewport(line, region)) {
                continue;
            }
            String start = line.getAttribute("start-indent");
            out.add(new int[] {Integer.parseInt(line.getAttribute("ipd")),
                    start.length() == 0 ? 0 : Integer.parseInt(start)});
        }
        return out;
    }

    private static boolean inViewport(Node n, Node region) {
        for (Node a = n.getParentNode(); a != null && a != region; a = a.getParentNode()) {
            if (a instanceof Element && "true".equals(((Element) a).getAttribute("is-viewport-area"))) {
                return true;
            }
        }
        return false;
    }

    private static List<int[]> lines(String container, String frameBlock) throws Exception {
        return paragraphLines(areaTree(fo(container, frameBlock), true));
    }

    /** fs06's shape: the frame one line high, at the end side; the first line is narrowed, the rest full. */
    @Test
    public void theLineBesideTheFrameIsNarrowed() throws Exception {
        List<int[]> lines = lines("top=\"0pt\" left=\"0pt\" right=\"0pt\" " + MARK, "text-align=\"end\"");
        assertEquals("narrowed by the frame's 36pt of text, not the region's 200", 164000, lines.get(0)[0]);
        assertEquals(0, lines.get(0)[1]);
        for (int i = 1; i < lines.size(); i++) {
            assertEquals("a line below the band", 200000, lines.get(i)[0]);
        }
    }

    /** Word's frame holds its paragraph's spacing after (fs06's Normal, 8pt): the band is 24.1pt, two lines'. */
    @Test
    public void theFramesSpacingAfterIsInItsBand() throws Exception {
        List<int[]> lines = lines("top=\"0pt\" left=\"0pt\" right=\"0pt\" " + MARK,
                "text-align=\"end\" space-after=\"8pt\" space-after.conditionality=\"retain\"");
        assertEquals(164000, lines.get(0)[0]);
        assertEquals(164000, lines.get(1)[0]);
        assertEquals(200000, lines.get(2)[0]);
    }

    /** A frame at the start side: the lines beside it start past it. */
    @Test
    public void aFrameAtTheStartMovesTheLinesStart() throws Exception {
        List<int[]> lines = lines("top=\"0pt\" left=\"0pt\" right=\"0pt\" " + MARK, "text-align=\"start\"");
        assertEquals(164000, lines.get(0)[0]);
        assertEquals(36000, lines.get(0)[1]);
        assertEquals(200000, lines.get(1)[0]);
        assertEquals(0, lines.get(1)[1]);
    }

    /** A frame that states its width is that wide, whatever its text. */
    @Test
    public void aStatedWidthIsTheFrames() throws Exception {
        List<int[]> lines = lines("top=\"0pt\" left=\"150pt\" width=\"50pt\" " + MARK, "text-align=\"end\"");
        assertEquals(150000, lines.get(0)[0]);
        assertEquals(200000, lines.get(1)[0]);
    }

    /** A frame lower down: the lines whose text crosses its band are narrowed, those above and below are not. */
    @Test
    public void onlyTheLinesCrossingTheBandAreNarrowed() throws Exception {
        // the band 40 to 56.1pt; the lines' tops 0, 16.1, 32.2, 48.3, 64.4: the third and fourth cross it
        List<int[]> lines = lines("top=\"40pt\" left=\"0pt\" right=\"0pt\" " + MARK, "text-align=\"end\"");
        int[] expected = {200000, 200000, 164000, 164000, 200000};
        for (int i = 0; i < expected.length; i++) {
            assertEquals("line " + (i + 1), expected[i], lines.get(i)[0]);
        }
    }

    /** Unmarked, the lines run under the frame, as before. */
    @Test
    public void unmarkedTheLinesRunUnder() throws Exception {
        for (int[] line : lines("top=\"0pt\" left=\"0pt\" right=\"0pt\"", "text-align=\"end\"")) {
            assertEquals(200000, line[0]);
        }
    }

    /** FOP's own line breaking, outside Word mode, is unchanged. */
    @Test
    public void outsideWordModeNothingChanges() throws Exception {
        String fo = fo("top=\"0pt\" left=\"0pt\" right=\"0pt\" " + MARK, "text-align=\"end\"");
        for (int[] line : paragraphLines(areaTree(fo, false))) {
            assertEquals(200000, line[0]);
        }
    }
}
