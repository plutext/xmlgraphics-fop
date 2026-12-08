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
 * Apache FOP 2.12: a row kept together, Word's cantSplit, set whole under a repeated header in Word mode (fop/CR-074,
 * Enterprise CR-001 §6.6 item 108). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;

import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;

/**
 * Word mode sets a row kept together (Word's {@code w:cantSplit}, written {@code keep-together.within-page="always"})
 * whole under a repeated header, past the page's foot if it must, as Word does at modes 12 and 14 (docx4j-76's round
 * gold-w6; fop/CR-074, Enterprise CR-001 &#xa7;6.6 item 108). Word mode's keep bounding had divided such a row on every
 * page: its own keeps and the header's height exceeded the page. FOP's own layout keeps it whole already.
 *
 * <p>The page body holds 49 lines of 14pt; the header is 28 lines; rows are 24 or 10 lines.</p>
 */
public class KeptRowUnderHeaderTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private static String lines(String tag, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= n; i++) {
            sb.append("<fo:block>").append(tag).append(' ').append(i).append("</fo:block>");
        }
        return sb.toString();
    }

    /** A title, then a table with a 28-line header (or none) over rows of the given lines, kept together or not. */
    private static String fo(boolean header, boolean kept, int... rows) {
        StringBuilder body = new StringBuilder();
        for (int k = 0; k < rows.length; k++) {
            body.append("<fo:table-row").append(kept ? " keep-together.within-page=\"always\"" : "")
                    .append("><fo:table-cell><fo:block-container>").append(lines("R" + (k + 1), rows[k]))
                    .append("</fo:block-container></fo:table-cell></fo:table-row>");
        }
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\"><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"595pt\" page-height=\"841.9pt\""
                + " margin-top=\"72pt\" margin-bottom=\"72pt\" margin-left=\"72pt\" margin-right=\"72pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\""
                + " font-family=\"Helvetica\" font-size=\"10pt\" line-height=\"14pt\""
                + " line-stacking-strategy=\"font-height\"><fo:block>TITLE</fo:block>"
                + "<fo:table table-layout=\"fixed\" width=\"400pt\"><fo:table-column column-width=\"400pt\"/>"
                + (header ? "<fo:table-header><fo:table-row><fo:table-cell><fo:block-container>" + lines("H", 28)
                        + "</fo:block-container></fo:table-cell></fo:table-row></fo:table-header>" : "")
                + "<fo:table-body>" + body + "</fo:table-body></fo:table></fo:flow></fo:page-sequence></fo:root>";
    }

    /** Word mode: each page's rows as "R1x24" (row 1, 24 of its lines), the header's lines as "H28", joined by "+". */
    private static List<String> pages(String fo) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(WordLayoutTestSupport.settings());
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        List<String> pages = new ArrayList<>();
        NodeList pvs = doc.getElementsByTagName("pageViewport");
        for (int i = 0; i < pvs.getLength(); i++) {
            Map<String, Integer> count = new TreeMap<>();
            NodeList words = ((Element) pvs.item(i)).getElementsByTagName("word");
            for (int w = 0; w < words.getLength(); w++) {
                String text = words.item(w).getTextContent();
                if (text.matches("H|R\\d+")) {
                    count.merge(text, 1, Integer::sum);
                }
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> e : count.entrySet()) {
                sb.append(sb.length() == 0 ? "" : "+").append(e.getKey()).append(e.getValue());
            }
            pages.add(sb.toString());
        }
        return pages;
    }

    /** Four 24-line kept rows: each whole under the header, a page each (was each divided, 9 pages). */
    @Test
    public void aKeptRowIsSetWholeUnderTheHeader() throws Exception {
        assertEquals(Arrays.asList("", "H28+R124", "H28+R224", "H28+R324", "H28+R424"),
                pages(fo(true, true, 24, 24, 24, 24)));
    }

    /** Kept rows that fit share a page under the header: rows 3 and 4 together (Word's mode 14, gold-w6's mixed). */
    @Test
    public void keptRowsThatFitShareAPage() throws Exception {
        assertEquals(Arrays.asList("H28+R110", "H28+R224", "H28+R310+R410", "H28+R524", "H28+R610"),
                pages(fo(true, true, 10, 24, 10, 10, 24, 10)));
    }

    /** Rows not kept together are divided under the header, as before. */
    @Test
    public void rowsNotKeptAreDividedAsBefore() throws Exception {
        assertEquals(Arrays.asList("H28+R120", "H28+R14+R217", "H28+R27+R314", "H28+R310+R411", "H28+R413"),
                pages(fo(true, false, 24, 24, 24, 24)));
    }

    /** A kept row taller than the whole page still divides, with no header: unmeasured, and kept whole its lines
     *  would run off the page. */
    @Test
    public void aKeptRowTallerThanThePageStillDivides() throws Exception {
        assertEquals(Arrays.asList("", "R149", "R111+R210"), pages(fo(false, true, 60, 10)));
    }
}
