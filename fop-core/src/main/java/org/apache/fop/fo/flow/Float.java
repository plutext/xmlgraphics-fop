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
 * Apache FOP 2.11: hook float-offset, the fox:float-offset property (fop/CR-023), and whether it was written
 * (fop/CR-027); and the layout state of a float whose table is split across pages, kept on the FO so that the
 * anchor's paragraph, read again on the next page, continues the same table (fop/CR-034); and a float with an offset
 * marks its page-sequence, so that the line boundaries orphans and widows keep can be its start edge (fop/CR-039).
 * See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.fo.flow;

// XML
import org.xml.sax.Attributes;
import org.xml.sax.Locator;

import org.apache.fop.apps.FOPException;
import org.apache.fop.datatypes.Length;
import org.apache.fop.fo.FONode;
import org.apache.fop.fo.FObj;
import org.apache.fop.fo.PropertyList;
import org.apache.fop.fo.ValidationException;

/**
 * Class modelling the <a href="http://www.w3.org/TR/xsl/#fo_float">
 * <code>fo:float</code></a> object.
 */
public class Float extends FObj {
    // The value of properties relevant for fo:float (commented out for performance.
    private int foFloat;
    private int clear;
    // End of property values
    private boolean inWhiteSpace;
    private Length floatOffset; // fop/CR-023
    private boolean floatOffsetGiven; // fop/CR-027
    private boolean disabled;
    /**
     * fop/CR-034: the float content layout manager of a split table whose later rows are still to be placed, kept
     * here because a restart of the anchor's block makes new layout managers; null when nothing is pending.
     */
    private Object layoutContinuation;

    /**
     * Base constructor
     *
     * @param parent    the parent {@link FONode}
     */
    public Float(FONode parent) {
        super(parent);
    }

    /** {@inheritDoc} */
    public void bind(PropertyList pList) throws FOPException {
        super.bind(pList);
        foFloat = pList.get(PR_FLOAT).getEnum();
        clear = pList.get(PR_CLEAR).getEnum();
        floatOffset = pList.get(PR_X_FLOAT_OFFSET).getLength(); // fop/CR-023
        floatOffsetGiven = pList.getExplicit(PR_X_FLOAT_OFFSET) != null; // fop/CR-027
        if (floatOffsetGiven && floatOffset.getValue() > 0) {
            // fop/CR-039: the float's intrusion starts at the first break after which a line would cross its top,
            // which may lie between lines that orphans or widows keep together (the break after a paragraph's
            // first line, with orphans 2). The page-sequence's line managers then emit a break element at those
            // boundaries, as for an obstacle (fop/CR-024 §11.4): never a page break, but an edge the page breaker
            // may take. Without one the edge came a line late (Enterprise CR-001 §6.6 item 64)
            for (FONode node = getParent(); node != null; node = node.getParent()) {
                if (node instanceof org.apache.fop.fo.pagination.PageSequence) {
                    ((org.apache.fop.fo.pagination.PageSequence) node).noteOffsetFloat();
                    break;
                }
            }
        }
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
    public void endOfNode() throws FOPException {
        if (firstChild == null) {
            missingChildElementError("(%block;)+");
        }
    }

    /** {@inheritDoc} */
    public String getLocalName() {
        return "float";
    }

    /**
     * {@inheritDoc}
     * @return {@link org.apache.fop.fo.Constants#FO_FLOAT}
     */
    public int getNameId() {
        return FO_FLOAT;
    }

    public int getFloat() {
        return foFloat;
    }

    /**
     * Hook float-offset (fop/CR-023): how far below the top of its anchor block, the block's own space-before
     * included and the previous block's space-after not, the float begins; the lines above it keep the full width.
     * @return the fox:float-offset length, 0pt by default
     */
    public Length getFloatOffset() {
        return floatOffset;
    }

    /**
     * Whether fox:float-offset was written on this float, even as 0pt: such a float keeps its side-float placement
     * and never takes the in-flow placement a float as wide as its containing block otherwise gets (FOP-3331),
     * where the offset could not be honoured (fop/CR-027).
     * @return true if the attribute was given
     */
    public boolean hasFloatOffset() {
        return floatOffsetGiven;
    }

    public void setInWhiteSpace(boolean iws) {
        inWhiteSpace = iws;
    }

    /**
     * @return the layout state of this float's table split across pages, set by the layout managers; null when
     * none is pending (fop/CR-034)
     */
    public Object getLayoutContinuation() {
        return layoutContinuation;
    }

    /** @param continuation the layout state of a split table, or null when its last part is placed (fop/CR-034) */
    public void setLayoutContinuation(Object continuation) {
        layoutContinuation = continuation;
    }

    public boolean getInWhiteSpace() {
        return inWhiteSpace;
    }

    public void processNode(String elementName, Locator locator, Attributes attlist, PropertyList pList)
            throws FOPException {
        if (findAncestor(FO_TABLE) > 0) {
            disabled = true;
            getFOValidationEventProducer().unimplementedFeature(this, "fo:table", getName(), getLocator());
        } else {
            super.processNode(elementName, locator, attlist, pList);
        }
    }

    public boolean isDisabled() {
        return disabled;
    }
}
