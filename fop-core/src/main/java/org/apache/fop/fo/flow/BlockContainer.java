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
 * Apache FOP 2.11: the clear property is read on this block-level FO, so that a side float ends before it and its
 * content starts at the float's foot (fop/CR-022); and fox:wrap, fox:wrap-sides and fox:wrap-distances, read on an
 * absolutely positioned container so that the lines of its page wrap around it (hook obstacles-in-the-line,
 * fop/CR-024); and fox:x-reference and fox:top-space, read on one to say what its left and top are measured from
 * (hooks box-x-from-column and box-top-space, fop/CR-038); and in fo:static-content, fox:wrap marks no obstacle in
 * the body's lines, its band moving the body's edge instead where the region is measured (hook region-wrapped-shapes,
 * fop/CR-048); and in a table cell, fox:wrap marks no obstacle in the page's lines, and docx4j:anchored-band="word" is
 * read on such a container and noted on its nearest table cell or static content, where its wrap context is made,
 * and a fixed one with square wrap noted on its static content, whose region-before's lines it narrows
 * (fop/CR-103). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.fo.flow;

import org.xml.sax.Locator;

import org.apache.fop.apps.FOPException;
import org.apache.fop.datatypes.Length;
import org.apache.fop.datatypes.Numeric;
import org.apache.fop.fo.FONode;
import org.apache.fop.fo.FObj;
import org.apache.fop.fo.PropertyList;
import org.apache.fop.fo.ValidationException;
import org.apache.fop.fo.properties.BreakPropertySet;
import org.apache.fop.fo.properties.CommonAbsolutePosition;
import org.apache.fop.fo.properties.CommonBorderPaddingBackground;
import org.apache.fop.fo.properties.CommonMarginBlock;
import org.apache.fop.fo.properties.KeepProperty;
import org.apache.fop.fo.properties.LengthRangeProperty;
import org.apache.fop.traits.Direction;
import org.apache.fop.traits.WritingMode;
import org.apache.fop.traits.WritingModeTraits;
import org.apache.fop.traits.WritingModeTraitsGetter;

/**
 * Class modelling the <a href="http://www.w3.org/TR/xsl/#fo_block-container">
 * <code>fo:block-container</code></a> object.
 */
public class BlockContainer extends FObj implements BreakPropertySet, WritingModeTraitsGetter {
    // The value of FO traits (refined properties) that apply to fo:block-container.
    private CommonAbsolutePosition commonAbsolutePosition;
    private CommonBorderPaddingBackground commonBorderPaddingBackground;
    private CommonMarginBlock commonMarginBlock;
    private LengthRangeProperty blockProgressionDimension;
    private int breakAfter;
    private int breakBefore;
    private int clear; // fop/CR-022
    // private ToBeImplementedProperty clip;
    private int displayAlign;
    private LengthRangeProperty inlineProgressionDimension;
    private KeepProperty keepTogether;
    private KeepProperty keepWithNext;
    private KeepProperty keepWithPrevious;
    private int overflow;
    private Numeric referenceOrientation;
    private int span;
    private int disableColumnBalancing;
    private int wrap; // fop/CR-024
    private int wrapSides;
    private String wrapDistances;
    private String xReference; // fop/CR-038
    private Length topSpace;
    private boolean anchoredBand; // fop/CR-103
    private boolean fixedRegionBand;
    private WritingModeTraits writingModeTraits;
    // Unused but valid items, commented out for performance:
    //     private int intrusionDisplace;
    //     private Numeric zIndex;
    // End of FO trait values

    /** used for FO validation */
    private boolean blockItemFound;

    /**
     * Creates a new BlockContainer instance as a child of
     * the given {@link FONode}.
     *
     * @param parent {@link FONode} that is the parent of this object
     */
    public BlockContainer(FONode parent) {
        super(parent);
    }

    /** {@inheritDoc} */
    public void bind(PropertyList pList) throws FOPException {
        super.bind(pList);
        commonAbsolutePosition = pList.getAbsolutePositionProps();
        commonBorderPaddingBackground = pList.getBorderPaddingBackgroundProps();
        commonMarginBlock = pList.getMarginBlockProps();
        blockProgressionDimension = pList.get(PR_BLOCK_PROGRESSION_DIMENSION).getLengthRange();
        breakAfter = pList.get(PR_BREAK_AFTER).getEnum();
        breakBefore = pList.get(PR_BREAK_BEFORE).getEnum();
        clear = pList.get(PR_CLEAR).getEnum(); // fop/CR-022
        // clip = pList.get(PR_CLIP);
        displayAlign = pList.get(PR_DISPLAY_ALIGN).getEnum();
        inlineProgressionDimension = pList.get(PR_INLINE_PROGRESSION_DIMENSION).getLengthRange();
        keepTogether = pList.get(PR_KEEP_TOGETHER).getKeep();
        keepWithNext = pList.get(PR_KEEP_WITH_NEXT).getKeep();
        keepWithPrevious = pList.get(PR_KEEP_WITH_PREVIOUS).getKeep();
        overflow = pList.get(PR_OVERFLOW).getEnum();
        referenceOrientation = pList.get(PR_REFERENCE_ORIENTATION).getNumeric();
        span = pList.get(PR_SPAN).getEnum();
        writingModeTraits = new WritingModeTraits(
            WritingMode.valueOf(pList.get(PR_WRITING_MODE).getEnum()),
            pList.getExplicit(PR_WRITING_MODE) != null);
        disableColumnBalancing = pList.get(PR_X_DISABLE_COLUMN_BALANCING).getEnum();
        wrap = pList.get(PR_X_WRAP).getEnum(); // fop/CR-024
        wrapSides = pList.get(PR_X_WRAP_SIDES).getEnum();
        wrapDistances = pList.get(PR_X_WRAP_DISTANCES).getString();
        xReference = pList.get(PR_X_X_REFERENCE).getString(); // fop/CR-038
        topSpace = pList.get(PR_X_TOP_SPACE).getLength();
        if (wrap != EN_NONE && (commonAbsolutePosition.absolutePosition == EN_ABSOLUTE
                || commonAbsolutePosition.absolutePosition == EN_FIXED)) {
            // the page-sequence's line managers then emit the break elements an obstacle's edge may need; not for a
            // container in a header or footer, whose band moves the body's edge (hook region-wrapped-shapes,
            // fop/CR-048), nor for one in a table cell, which no page's lines wrap around (fop/CR-103 §4.2)
            for (FONode node = getParent(); node != null; node = node.getParent()) {
                if (node instanceof org.apache.fop.fo.pagination.StaticContent
                        || node instanceof org.apache.fop.fo.flow.table.TableCell) {
                    break;
                }
                if (node instanceof org.apache.fop.fo.pagination.PageSequence) {
                    ((org.apache.fop.fo.pagination.PageSequence) node).noteObstacle();
                    break;
                }
            }
            anchoredBand = "word".equals(foreignAttribute(
                    org.apache.fop.layoutmgr.word.WordLayoutElementMapping.ANCHORED_BAND));
            if (anchoredBand && commonAbsolutePosition.absolutePosition == EN_ABSOLUTE) {
                noteAnchoredBand();
            } else if (anchoredBand && wrap == EN_SQUARE) {
                noteFixedRegionBand();
            }
        }
    }

    /**
     * fop/CR-103 §4.2: a marked absolute container notes itself on the nearest fo:table-cell or fo:static-content,
     * whose layout manager makes a wrap context only where one is noted, so that a document without the marker takes
     * no new path. The walk is the registration's (BlockContainerLayoutManager): it passes the container's holder, a
     * block-container not absolutely positioned, and stops at any other block-container, a text box's, which is its
     * own reference area, and at the flow. A fixed container notes none here ({@link #noteFixedRegionBand}).
     */
    private void noteAnchoredBand() {
        FONode node = getParent();
        if (node instanceof BlockContainer && !((BlockContainer) node).isAbsoluteOrFixed()) {
            node = node.getParent();
        }
        for (; node != null; node = node.getParent()) {
            if (node instanceof org.apache.fop.fo.flow.table.TableCell) {
                ((org.apache.fop.fo.flow.table.TableCell) node).noteAnchoredBand();
                return;
            }
            if (node instanceof org.apache.fop.fo.pagination.StaticContent) {
                ((org.apache.fop.fo.pagination.StaticContent) node).noteAnchoredBand();
                return;
            }
            if (node instanceof BlockContainer || node instanceof org.apache.fop.fo.pagination.Flow) {
                return;
            }
        }
    }

    /**
     * fop/CR-103 §1.2, decision 12 (round regionwrap1, P9: Word wraps a header's text round a page-anchored shape
     * exactly as round a paragraph-anchored one at the same place): a marked fixed container with square wrap notes
     * itself on its fo:static-content, where the walk up from it, past its holder (a block-container not positioned),
     * meets no table cell, other block-container (a text box's), inline-container, retrieved marker or flow first. Its
     * region's layout manager takes its band into the region's wrap context from the start, where the region is
     * region-before; in region-after, whose place depends on the extent the wrapped lines would change, it keeps
     * today's lines (StaticContentLayoutManager). A fixed container in a cell, and an unmarked one, note nothing.
     */
    private void noteFixedRegionBand() {
        FONode node = getParent();
        if (node instanceof BlockContainer && !((BlockContainer) node).isAbsoluteOrFixed()) {
            node = node.getParent();
        }
        for (; node != null; node = node.getParent()) {
            if (node instanceof org.apache.fop.fo.pagination.StaticContent) {
                fixedRegionBand = true;
                ((org.apache.fop.fo.pagination.StaticContent) node).noteFixedRegionBand();
                return;
            }
            if (node instanceof org.apache.fop.fo.flow.table.TableCell || node instanceof BlockContainer
                    || node instanceof InlineContainer || node instanceof AbstractRetrieveMarker
                    || node instanceof org.apache.fop.fo.pagination.Flow) {
                return;
            }
        }
    }

    /**
     * fop/CR-103 §1.2, decision 12: whether this is a marked fixed container with square wrap that noted itself on its
     * static content ({@link #noteFixedRegionBand}), whose band its region's wrap context reads from this FO before the
     * region's lines are collected, where the region is region-before.
     * @return true for such a container
     */
    public boolean isFixedRegionBand() {
        return fixedRegionBand;
    }

    private boolean isAbsoluteOrFixed() {
        return commonAbsolutePosition.absolutePosition == EN_ABSOLUTE
                || commonAbsolutePosition.absolutePosition == EN_FIXED;
    }

    /** a foreign attribute in Word mode's docx4j: namespace, trimmed, or null where it isn't written */
    private String foreignAttribute(String localName) {
        java.util.Map<?, ?> attributes = getForeignAttributes();
        if (attributes == null) {
            return null;
        }
        for (java.util.Map.Entry<?, ?> e : attributes.entrySet()) {
            org.apache.xmlgraphics.util.QName name = (org.apache.xmlgraphics.util.QName) e.getKey();
            if (org.apache.fop.layoutmgr.word.WordLayoutElementMapping.URI.equals(name.getNamespaceURI())
                    && localName.equals(name.getLocalName())) {
                return String.valueOf(e.getValue()).trim();
            }
        }
        return null;
    }

    /**
     * fop/CR-103: whether this container, positioned and with fox:wrap, is marked {@code docx4j:anchored-band="word"},
     * a word processor's wrapped drawing (hook anchored-drawing-band, fop/CR-050), which registers with the wrap
     * context of the static content holding it.
     * @return true where the marker is written on a positioned container with fox:wrap
     */
    public boolean isAnchoredBand() {
        return anchoredBand;
    }

    /**
     * Hook region-wrapped-shapes (fop/CR-048).
     * @return whether this container is in an fo:static-content: a header's or footer's
     */
    public boolean isInStaticContent() {
        for (FONode node = getParent(); node != null; node = node.getParent()) {
            if (node instanceof org.apache.fop.fo.pagination.StaticContent) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hook region-wrapped-shapes (fop/CR-048): Word lays a shape anchored in a table's cell out in the cell, so it
     * doesn't move the body (round cr086-phase4b).
     * @return whether an fo:table-cell holds this container, within its flow or static content
     */
    public boolean isInTableCell() {
        for (FONode node = getParent(); node != null; node = node.getParent()) {
            if (node instanceof org.apache.fop.fo.flow.table.TableCell) {
                return true;
            }
            if (node instanceof org.apache.fop.fo.pagination.Flow) {
                return false;
            }
        }
        return false;
    }

    /** {@inheritDoc} */
    public void startOfNode() throws FOPException {
        super.startOfNode();
        getFOEventHandler().startBlockContainer(this);
    }

    /**
     * {@inheritDoc}
     * <br>XSL Content Model: marker* (%block;)+
     * <br><b>BUT</b>: "In addition an fo:block-container that does not generate an
     * absolutely positioned area may have a sequence of zero or more
     * fo:markers as its initial children."
     * The latter refers to block-containers with absolute-position="absolute"
     * or absolute-position="fixed".
     */
    protected void validateChildNode(Locator loc, String nsURI, String localName)
        throws ValidationException {
        if (FO_URI.equals(nsURI)) {
            if ("marker".equals(localName)) {
                if (commonAbsolutePosition.absolutePosition == EN_ABSOLUTE
                        || commonAbsolutePosition.absolutePosition == EN_FIXED) {
                    getFOValidationEventProducer()
                            .markerBlockContainerAbsolutePosition(this, locator);
                }
                if (blockItemFound) {
                   nodesOutOfOrderError(loc, "fo:marker", "(%block;)");
                }
            } else if (!isBlockItem(FO_URI, localName)) {
                invalidChildError(loc, FO_URI, localName);
            } else {
                blockItemFound = true;
            }
        }
    }

    /** {@inheritDoc} */
    public void endOfNode() throws FOPException {
        if (!blockItemFound) {
            missingChildElementError("marker* (%block;)+");
        }

        getFOEventHandler().endBlockContainer(this);
    }

    /** @return <code>true</code> (BlockContainer can generate Reference Areas) */
    public boolean generatesReferenceAreas() {
        return true;
    }

    /** @return the {@link CommonAbsolutePosition} */
    public CommonAbsolutePosition getCommonAbsolutePosition() {
        return commonAbsolutePosition;
    }

    /** @return the {@link CommonMarginBlock} */
    public CommonMarginBlock getCommonMarginBlock() {
        return commonMarginBlock;
    }

    /** @return the {@link CommonBorderPaddingBackground} */
    public CommonBorderPaddingBackground getCommonBorderPaddingBackground() {
        return commonBorderPaddingBackground;
    }

    /**
     * @return the "block-progression-dimension" FO trait.
     */
    public LengthRangeProperty getBlockProgressionDimension() {
        return blockProgressionDimension;
    }

    /** @return the "display-align" FO trait. */
    public int getDisplayAlign() {
        return displayAlign;
    }

    /** @return the "break-after" FO trait. */
    public int getBreakAfter() {
        return breakAfter;
    }

    /** @return the "break-before" FO trait. */
    public int getBreakBefore() {
        return breakBefore;
    }

    /**
     * The clear property: which side's floats this FO must not sit beside (fop/CR-022).
     * @return EN_START, EN_END, EN_BOTH or EN_NONE
     */
    public int getClear() {
        return clear;
    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024): how the lines of the page wrap around this container when it is
     * absolutely positioned.
     * @return EN_NONE, EN_SQUARE or EN_TOP_AND_BOTTOM
     */
    public int getWrap() {
        return wrap;
    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024): which side of the container the lines go on.
     * @return EN_BOTH, EN_LEFT, EN_RIGHT or EN_LARGEST
     */
    public int getWrapSides() {
        return wrapSides;
    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024): the distances the lines keep from the container, as written:
     * up to four space-separated lengths, before, after, start and end; "none" when not written.
     * @return the fox:wrap-distances string
     */
    public String getWrapDistances() {
        return wrapDistances;
    }

    /**
     * Hook box-x-from-column (fop/CR-038): whether an absolutely positioned container's left is measured from the
     * column, so that a side float beside the block holding it does not move it.
     * @return true for fox:x-reference="column"
     */
    public boolean isXFromColumn() {
        return "column".equals(xReference);
    }

    /**
     * Hook box-top-space (fop/CR-038): how much of an absolutely positioned container's top stands for its anchor's
     * space-before.
     * @return the fox:top-space length, 0pt by default
     */
    public Length getTopSpace() {
        return topSpace;
    }

    /** @return the "keep-with-next" FO trait.  */
    public KeepProperty getKeepWithNext() {
        return keepWithNext;
    }

    /** @return the "keep-with-previous" FO trait.  */
    public KeepProperty getKeepWithPrevious() {
        return keepWithPrevious;
    }

    /** @return the "keep-together" FO trait.  */
    public KeepProperty getKeepTogether() {
        return keepTogether;
    }

    /** @return the "inline-progression-dimension" FO trait */
    public LengthRangeProperty getInlineProgressionDimension() {
        return inlineProgressionDimension;
    }

    /** @return the "overflow" FO trait */
    public int getOverflow() {
        return overflow;
    }

    /** @return the "reference-orientation" FO trait */
    public int getReferenceOrientation() {
        return referenceOrientation.getValue();
    }

    /** @return the "span" FO trait */
    public int getSpan() {
        return this.span;
    }

    /**
     * @return the "fox:disable-column-balancing" property, one of
     * {@link org.apache.fop.fo.Constants#EN_TRUE},
     * {@link org.apache.fop.fo.Constants#EN_FALSE}
     */
    public int getDisableColumnBalancing() {
        return disableColumnBalancing;
    }

    /**
     * Obtain inline progression direction.
     * @return the inline progression direction
     */
    public Direction getInlineProgressionDirection() {
        return writingModeTraits.getInlineProgressionDirection();
    }

    /**
     * Obtain block progression direction.
     * @return the block progression direction
     */
    public Direction getBlockProgressionDirection() {
        return writingModeTraits.getBlockProgressionDirection();
    }

    /**
     * Obtain column progression direction.
     * @return the column progression direction
     */
    public Direction getColumnProgressionDirection() {
        return writingModeTraits.getColumnProgressionDirection();
    }

    /**
     * Obtain row progression direction.
     * @return the row progression direction
     */
    public Direction getRowProgressionDirection() {
        return writingModeTraits.getRowProgressionDirection();
    }

    /**
     * Obtain (baseline) shift direction.
     * @return the (baseline) shift direction
     */
    public Direction getShiftDirection() {
        return writingModeTraits.getShiftDirection();
    }

    /**
     * Obtain writing mode.
     * @return the writing mode
     */
    public WritingMode getWritingMode() {
        return writingModeTraits.getWritingMode();
    }

    /**
     * Obtain writing mode explicit indicator.
     * @return the writing mode explicit indicator
     */
    public boolean getExplicitWritingMode() {
        return writingModeTraits.getExplicitWritingMode();
    }

    /** {@inheritDoc} */
    public String getLocalName() {
        return "block-container";
    }

    /**
     * {@inheritDoc}
     * @return {@link org.apache.fop.fo.Constants#FO_BLOCK_CONTAINER}
     */
    public int getNameId() {
        return FO_BLOCK_CONTAINER;
    }

    @Override
    protected boolean isBidiBoundary(boolean propagate) {
        return getExplicitWritingMode();
    }

}
