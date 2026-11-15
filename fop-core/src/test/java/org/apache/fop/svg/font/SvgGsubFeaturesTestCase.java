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
 * Apache FOP 2.12: hook svg-gsub-features, the delta read from the run's element or its ancestors (fop/CR-047).
 * See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.svg.font;

import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;

import org.apache.fop.fo.extensions.ExtensionElementMapping;

/**
 * The lookup of {@code fox:gsub-features} from a run's element, on a plain DOM (whose parents are its DOM parents).
 * The CSS-parent walk through a {@code use} is measured end to end, in {@code SvgTextLigaturesTestCase}.
 */
public class SvgGsubFeaturesTestCase {

    private static final String SVG = "http://www.w3.org/2000/svg";

    private Document doc;

    private Element g;

    private Element text;

    private Element tspan;

    @Before
    public void setUp() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        doc = factory.newDocumentBuilder().newDocument();
        Element svg = doc.createElementNS(SVG, "svg");
        doc.appendChild(svg);
        g = doc.createElementNS(SVG, "g");
        svg.appendChild(g);
        text = doc.createElementNS(SVG, "text");
        g.appendChild(text);
        tspan = doc.createElementNS(SVG, "tspan");
        text.appendChild(tspan);
    }

    private static void set(Element element, String value) {
        element.setAttributeNS(ExtensionElementMapping.URI, "fox:gsub-features", value);
    }

    @Test
    public void noAttributeIsNoDelta() {
        assertNull(FOPGVTGlyphVector.gsubFeaturesOf(new SoftReference<Element>(tspan)));
    }

    @Test
    public void theElementsOwnValue() {
        set(tspan, " -liga  +clig ");
        assertArrayEquals(new String[] {"-liga", "+clig"},
                FOPGVTGlyphVector.gsubFeaturesOf(new SoftReference<Element>(tspan)));
    }

    @Test
    public void theNearestAncestorWins() {
        set(g, "-liga");
        assertArrayEquals(new String[] {"-liga"}, FOPGVTGlyphVector.gsubFeaturesOf(new SoftReference<Element>(tspan)));
        set(text, "+clig");
        assertArrayEquals(new String[] {"+clig"}, FOPGVTGlyphVector.gsubFeaturesOf(new WeakReference<Element>(tspan)));
    }

    @Test
    public void anEmptyValueEndsTheSearch() {
        set(g, "-liga");
        set(text, "");
        assertNull(FOPGVTGlyphVector.gsubFeaturesOf(new SoftReference<Element>(tspan)));
    }

    @Test
    public void anythingButAReferenceToANodeIsNoDelta() {
        set(tspan, "-liga");
        assertNull(FOPGVTGlyphVector.gsubFeaturesOf(null));
        assertNull(FOPGVTGlyphVector.gsubFeaturesOf(tspan));
        assertNull(FOPGVTGlyphVector.gsubFeaturesOf(new SoftReference<String>("tspan")));
    }
}
