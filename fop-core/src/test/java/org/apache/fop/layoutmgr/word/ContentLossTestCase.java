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
 * Apache FOP 2.12: contentLoss, Word's mode-14 rule for a kept row taller than the page, logged either way
 * (fop/CR-075, Enterprise CR-001 §6.6 item 108). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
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
import org.apache.fop.events.Event;
import org.apache.fop.events.EventListener;

/**
 * contentLoss (fop/CR-075, Jason's rule): a row kept together ({@code w:cantSplit}) taller than the page, where
 * docx4j writes {@code docx4j:kept-row-overflow="true"} (below compatibility mode 15), is set whole as Word sets it at
 * mode 14, losing what runs past the page's edge, by default; or divided with {@code contentLoss=keep}. Either way one
 * WARN event says which (Word's round gold-w7, docx4j-76).
 *
 * <p>The page body holds 49 lines of 14pt; the kept row has 60, then a row of 10.</p>
 */
public class ContentLossTestCase {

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

    /** A title, then a table of kept rows of the given lines; docx4j's flag on fo:root where {@code flag}. */
    private static String fo(boolean flag, int... rows) {
        StringBuilder body = new StringBuilder();
        for (int k = 0; k < rows.length; k++) {
            body.append("<fo:table-row keep-together.within-page=\"always\"><fo:table-cell><fo:block-container>")
                    .append(lines("R" + (k + 1), rows[k]))
                    .append("</fo:block-container></fo:table-cell></fo:table-row>");
        }
        return "<fo:root xmlns:fo=\"http://www.w3.org/1999/XSL/Format\""
                + (flag ? " xmlns:docx4j=\"http://docx4j.org/fop/word-layout\" docx4j:kept-row-overflow=\"true\"" : "")
                + "><fo:layout-master-set>"
                + "<fo:simple-page-master master-name=\"m\" page-width=\"595pt\" page-height=\"841.9pt\""
                + " margin-top=\"72pt\" margin-bottom=\"72pt\" margin-left=\"72pt\" margin-right=\"72pt\">"
                + "<fo:region-body/></fo:simple-page-master></fo:layout-master-set>"
                + "<fo:page-sequence master-reference=\"m\"><fo:flow flow-name=\"xsl-region-body\""
                + " font-family=\"Helvetica\" font-size=\"10pt\" line-height=\"14pt\""
                + " line-stacking-strategy=\"font-height\"><fo:block>TITLE</fo:block>"
                + "<fo:table table-layout=\"fixed\" width=\"400pt\"><fo:table-column column-width=\"400pt\"/>"
                + "<fo:table-body>" + body + "</fo:table-body></fo:table></fo:flow></fo:page-sequence></fo:root>";
    }

    /** A render's pages, each its rows' lines as "R1x60", and the wordContent events' keys. */
    private static final class Render {
        private final List<String> pages = new ArrayList<>();
        private final List<String> events = new ArrayList<>();
    }

    private static Render render(String fo, String contentLoss) throws Exception {
        Map<String, String> settings = new HashMap<>(WordLayoutTestSupport.settings());
        if (contentLoss != null) {
            settings.put(WordLayoutSettings.PREFIX + "contentLoss", contentLoss);
        }
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        b.setWordLayout(settings);
        FopFactory factory = b.build();
        FOUserAgent ua = factory.newFOUserAgent();
        final Render r = new Render();
        ua.getEventBroadcaster().addEventListener(new EventListener() {
            public void processEvent(Event event) {
                if (event.getEventKey().startsWith("wordContent")) {
                    r.events.add(event.getEventKey());
                }
            }
        });
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, ua, out);
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.transform(new StreamSource(new ByteArrayInputStream(fo.getBytes("UTF-8"))),
                new SAXResult(fop.getDefaultHandler()));
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        NodeList pvs = doc.getElementsByTagName("pageViewport");
        for (int i = 0; i < pvs.getLength(); i++) {
            Map<String, Integer> count = new TreeMap<>();
            NodeList words = ((Element) pvs.item(i)).getElementsByTagName("word");
            for (int w = 0; w < words.getLength(); w++) {
                String text = words.item(w).getTextContent();
                if (text.matches("R\\d+")) {
                    count.merge(text, 1, Integer::sum);
                }
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> e : count.entrySet()) {
                sb.append(sb.length() == 0 ? "" : "+").append(e.getKey()).append('x').append(e.getValue());
            }
            r.pages.add(sb.toString());
        }
        return r;
    }

    /** By default Word's way: the row whole on a fresh page, the next row on the next, and one warning of the loss. */
    @Test
    public void byDefaultTheRowIsSetWholeAndTheLossLogged() throws Exception {
        Render r = render(fo(true, 60, 10), null);
        assertEquals(Arrays.asList("", "R1x60", "R2x10"), r.pages);
        assertEquals(Arrays.asList("wordContentLost"), r.events);
    }

    /** keep: the row divided, and one warning that the PDF differs from Word's. */
    @Test
    public void keepDividesTheRowAndLogsTheDifference() throws Exception {
        Render r = render(fo(true, 60, 10), "keep");
        assertEquals(Arrays.asList("", "R1x49", "R1x11+R2x10"), r.pages);
        assertEquals(Arrays.asList("wordContentKept"), r.events);
    }

    /** An unreadable value is the default. */
    @Test
    public void anUnreadableValueIsWordsWay() throws Exception {
        Render r = render(fo(true, 60, 10), "wide");
        assertEquals(Arrays.asList("", "R1x60", "R2x10"), r.pages);
        assertEquals(Arrays.asList("wordContentLost"), r.events);
    }

    /** Without docx4j's flag (mode 15, where Word divides the row too): divided, and no event. */
    @Test
    public void withoutTheFlagTheRowDividesSilently() throws Exception {
        Render r = render(fo(false, 60, 10), null);
        assertEquals(Arrays.asList("", "R1x49", "R1x11+R2x10"), r.pages);
        assertEquals(new ArrayList<String>(), r.events);
    }

    /** A kept row that fits the page loses nothing and keeps nothing: no event. */
    @Test
    public void aRowThatFitsLogsNothing() throws Exception {
        Render r = render(fo(true, 40, 10), null);
        assertEquals(new ArrayList<String>(), r.events);
    }
}
