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

/* Modified by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived from
 * Apache FOP 2.12: whether the static content holds a positioned container with fox:wrap marked
 * docx4j:anchored-band="word", for its region's wrap context, and whether it holds such a container fixed on the page
 * with square wrap (fop/CR-103). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.fo.pagination;

// XML
import org.xml.sax.Locator;

import org.apache.fop.apps.FOPException;
import org.apache.fop.fo.FONode;
import org.apache.fop.fo.ValidationException;

/**
 * Class modelling the <a href="http://www.w3.org/TR/xsl/#fo_static-content">
 * <code>fo:static-content</code></a> object.
 */
public class StaticContent extends Flow {

    /** fop/CR-103: whether a marked container noted itself here */
    private boolean anchoredBand;

    /** fop/CR-103: whether a marked fixed container with square wrap noted itself here */
    private boolean fixedRegionBand;

    /**
     * @param parent FONode that is the parent of this object
     */
    public StaticContent(FONode parent) {
        super(parent);
    }

    /** {@inheritDoc} */
    public void startOfNode() throws FOPException {
        if (getFlowName() == null || getFlowName().equals("")) {
            missingPropertyError(FLOW_NAME);
        }
        getFOEventHandler().startStatic(this);
    }

    /**
     * Make sure content model satisfied, if so then tell the
     * FOEventHandler that we are at the end of the flow.
     * {@inheritDoc}
     */
    public void endOfNode() throws FOPException {
        if (firstChild == null && getUserAgent().validateStrictly()) {
            missingChildElementError("(%block;)+");
        }
        getFOEventHandler().endStatic(this);
    }

    /**
     * {@inheritDoc}
     * <br>XSL Content Model: (%block;)+
     */
    protected void validateChildNode(Locator loc, String nsURI, String localName)
                throws ValidationException {
        if (FO_URI.equals(nsURI)) {
            if (!isBlockItem(nsURI, localName)) {
                invalidChildError(loc, nsURI, localName);
            }
        }
    }

    /** {@inheritDoc} */
    public String getLocalName() {
        return "static-content";
    }

    /**
     * {@inheritDoc}
     * @return {@link org.apache.fop.fo.Constants#FO_STATIC_CONTENT}
     */
    public int getNameId() {
        return FO_STATIC_CONTENT;
    }

    /**
     * fop/CR-103 §4.2: an absolute container with fox:wrap marked {@code docx4j:anchored-band="word"} is held in this
     * static content, outside any cell or text box, so that in Word mode its layout manager makes the region a wrap
     * context.
     */
    public void noteAnchoredBand() {
        anchoredBand = true;
    }

    /**
     * fop/CR-103 §4.2.
     * @return whether a marked container noted itself on this static content ({@link #noteAnchoredBand()})
     */
    public boolean holdsAnchoredBand() {
        return anchoredBand;
    }

    /**
     * fop/CR-103 §1.2, decision 12: a fixed container with square wrap marked {@code docx4j:anchored-band="word"} is
     * held in this static content, outside any cell or text box, so that in Word mode, where the static content is laid
     * into region-before, its layout manager makes the region a wrap context with that container's band in it from the
     * start (BlockContainer.isFixedRegionBand).
     */
    public void noteFixedRegionBand() {
        fixedRegionBand = true;
    }

    /**
     * fop/CR-103 §1.2, decision 12.
     * @return whether a marked fixed container noted itself on this static content ({@link #noteFixedRegionBand()})
     */
    public boolean holdsFixedRegionBand() {
        return fixedRegionBand;
    }
}
