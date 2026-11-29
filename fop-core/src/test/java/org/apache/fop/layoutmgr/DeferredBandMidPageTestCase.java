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
 * Apache FOP 2.12: a deferred band at a list begun mid-page (fop/CR-060). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.stream.StreamSource;

import org.junit.AfterClass;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.apache.fop.apps.Fop;
import org.apache.fop.apps.FopFactory;
import org.apache.fop.apps.FopFactoryBuilder;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.layoutmgr.word.WordLayoutTestSupport;

/**
 * A drawing anchored in its paragraph, its band deferred because it would run past the page's foot, in an element
 * list that began mid-page: a page-anchored drawing near the foot took its start edge inside the same paragraph, and
 * the page's list was read again from the second drawing's holder, 669.6pt down the page.
 *
 * <p>The deferred band is taken up on the page its box lands on, the first active node whose page holds the box below
 * the band (fop/CR-024 phase B). The box was measured from each node's own height, which for the list's start is the
 * list's start, not its page's top: the page the band had been deferred from was taken for the landing page, and its
 * start, element 0 of the list, became an edge no restart could be read from ("Don't know how to restart at
 * position"; docx4j CR-089 round 4's AE, corpus 4a9d695a5e and 5c18f780e3). fop/CR-060.</p>
 *
 * <p>The FO ({@code deferred-band-mid-page.fo}) is the first document's, cut down by machine to what the fault needs,
 * its text replaced by neutral letters.</p>
 */
public class DeferredBandMidPageTestCase {

    /** FOP's own pair table back for the tests that follow in this JVM (fop/CR-031 §3.5). */
    @AfterClass
    public static void restoreFopPairTable() {
        WordLayoutTestSupport.restoreFopPairTable();
    }

    private Document areaTree(boolean word) throws Exception {
        FopFactoryBuilder b = new FopFactoryBuilder(new File(".").toURI());
        if (word) {
            b.setWordLayout(WordLayoutTestSupport.settings());
        }
        FopFactory factory = b.build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fop fop = factory.newFop(MimeConstants.MIME_FOP_AREA_TREE, factory.newFOUserAgent(), out);
        InputStream fo = getClass().getResourceAsStream("deferred-band-mid-page.fo");
        try {
            TransformerFactory.newInstance().newTransformer().transform(new StreamSource(fo),
                    new SAXResult(fop.getDefaultHandler()));
        } finally {
            fo.close();
        }
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        return dbf.newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
    }

    /** The characters of the words drawn, in order, white space left out: Word mode may draw a word in two areas. */
    private static String text(Document doc) {
        StringBuilder b = new StringBuilder();
        NodeList words = doc.getElementsByTagName("word");
        for (int i = 0; i < words.getLength(); i++) {
            b.append(words.item(i).getTextContent().replaceAll("\\s", ""));
        }
        return b.toString();
    }

    /** Word mode lays the document out, and draws every character FOP's own layout draws. */
    @Test
    public void theDocumentLaysOutWhole() throws Exception {
        String fop = text(areaTree(false));
        assertTrue("FOP's layout drew no text", fop.length() > 0);
        assertEquals("the text Word mode drew", fop, text(areaTree(true)));
    }
}
