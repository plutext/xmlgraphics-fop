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
 * Apache FOP 2.11: hook obstacles-in-the-line, an absolutely positioned container with fox:wrap registered as an
 * obstacle the lines of its page wrap around (fop/CR-024 phase A); hooks box-x-from-column and box-top-space, what
 * such a container's left and top are measured from (fop/CR-038); and an obstacle drawn from the column, where its
 * room is (fop/CR-024 phase B); and hook margin-y, a fixed container placed against the margin moved with the body as
 * laid out (fop/CR-045); and hook region-wrapped-shapes, such a container in a measured header or footer recorded for
 * its band, and no obstacle (fop/CR-048); and hook anchored-drawing-band, a word processor's drawing marked for Word's
 * rule, drawn where its band was settled (fop/CR-050); and the footnotes cited in a container of fixed
 * block-progression-dimension carried by its box to the page (fop/CR-054); and hook page-overlays, a wrapped
 * container in a page's overlay warned of (fop/CR-082); and hook static-content-wrap, such a container in static
 * content kept for the lines after its holder, a container of no stated width as wide as its lines (fop/CR-087); and
 * hook obstacle-keep-on-page, docx4j:keep-on-page read onto the obstacle (fop/CR-100); and an absolute container with
 * no band of its own, in a paragraph whose drawing was settled on the page, drawn from where the paragraph lay then
 * (fop/CR-101); and a fox:wrap container in a table cell kept off the page's registry, and a marked one in static
 * content registered with its region's wrap context, the walk stopping where a line's walk to its context stops, at an
 * inline-container too, and drawn where its band was settled, its holder's move since taken off its absolute offset;
 * a marked fixed one registering nothing, its band read from its FO by region-before's context (fop/CR-103). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.awt.Point;
import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Stack;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.fop.area.Area;
import org.apache.fop.area.Block;
import org.apache.fop.area.BlockParent;
import org.apache.fop.area.BlockViewport;
import org.apache.fop.area.CTM;
import org.apache.fop.area.SideFloat;
import org.apache.fop.area.Trait;
import org.apache.fop.datatypes.FODimension;
import org.apache.fop.datatypes.Length;
import org.apache.fop.fo.flow.BlockContainer;
import org.apache.fop.fo.properties.CommonAbsolutePosition;
import org.apache.fop.fo.properties.CommonBorderPaddingBackground;
import org.apache.fop.fo.properties.KeepProperty;
import org.apache.fop.fo.properties.LengthRangeProperty;
import org.apache.fop.traits.MinOptMax;
import org.apache.fop.traits.SpaceVal;

/**
 * LayoutManager for a block-container FO.
 */
public class BlockContainerLayoutManager extends SpacedBorderedPaddedBlockLayoutManager
        implements BreakOpportunity {

    /**
     * logging instance
     */
    private static Log log = LogFactory.getLog(BlockContainerLayoutManager.class);

    private BlockViewport viewportBlockArea;
    private Block referenceArea;

    private CommonAbsolutePosition abProps;
    private FODimension relDims;
    private CTM absoluteCTM;
    private Length width;
    private Length height;
    //private int vpContentIPD;
    private int vpContentBPD;

    // When viewport should grow with the content.
    private boolean autoHeight = true;
    private boolean inlineElementList;

    /* holds the (one-time use) fo:block space-before
    and -after properties.  Large fo:blocks are split
    into multiple Area.Blocks to accomodate the subsequent
    regions (pages) they are placed on.  space-before
    is applied at the beginning of the first
    Block and space-after at the end of the last Block
    used in rendering the fo:block.
    */
    //TODO space-before|after: handle space-resolution rules
    private MinOptMax foBlockSpaceBefore;
    private MinOptMax foBlockSpaceAfter;

    private int horizontalOverflow;
    private double contentRectOffsetX;
    private double contentRectOffsetY;

    /**
     * Create a new block container layout manager.
     * @param node block-container node to create the layout manager for.
     */
    public BlockContainerLayoutManager(BlockContainer node) {
        super(node);
        setGeneratesBlockArea(true);
    }

    /** {@inheritDoc} */
    @Override
    public void initialize() {
        abProps = getBlockContainerFO().getCommonAbsolutePosition();
        foBlockSpaceBefore = new SpaceVal(getBlockContainerFO().getCommonMarginBlock()
                    .spaceBefore, this).getSpace();
        foBlockSpaceAfter = new SpaceVal(getBlockContainerFO().getCommonMarginBlock()
                    .spaceAfter, this).getSpace();
        startIndent = getBlockContainerFO().getCommonMarginBlock().startIndent.getValue(this);
        endIndent = getBlockContainerFO().getCommonMarginBlock().endIndent.getValue(this);

        if (blockProgressionDirectionChanges()) {
            height = getBlockContainerFO().getInlineProgressionDimension()
                            .getOptimum(this).getLength();
            width = getBlockContainerFO().getBlockProgressionDimension()
                            .getOptimum(this).getLength();
        } else {
            height = getBlockContainerFO().getBlockProgressionDimension()
                            .getOptimum(this).getLength();
            width = getBlockContainerFO().getInlineProgressionDimension()
                            .getOptimum(this).getLength();
        }

        // use optimum space values
        adjustedSpaceBefore = getBlockContainerFO().getCommonMarginBlock()
            .spaceBefore.getSpace().getOptimum(this).getLength().getValue(this);
        adjustedSpaceAfter = getBlockContainerFO().getCommonMarginBlock()
            .spaceAfter.getSpace().getOptimum(this).getLength().getValue(this);
    }

    @Override
    protected CommonBorderPaddingBackground getCommonBorderPaddingBackground() {
        return getBlockContainerFO().getCommonBorderPaddingBackground();
    }

    private void resetSpaces() {
        this.discardBorderBefore = false;
        this.discardBorderAfter = false;
        this.discardPaddingBefore = false;
        this.discardPaddingAfter = false;
        this.effSpaceBefore = null;
        this.effSpaceAfter = null;
    }

    /** @return the content IPD */
    protected int getRotatedIPD() {
        return getBlockContainerFO().getInlineProgressionDimension()
                .getOptimum(this).getLength().getValue(this);
    }

    private boolean needClip() {
        int overflow = getBlockContainerFO().getOverflow();
        return (overflow == EN_HIDDEN || overflow == EN_ERROR_IF_OVERFLOW);
    }

    private int getBPIndents() {
        int indents = 0;
        /* TODO This is wrong isn't it?
        indents += getBlockContainerFO().getCommonMarginBlock()
                    .spaceBefore.getOptimum(this).getLength().getValue(this);
        indents += getBlockContainerFO().getCommonMarginBlock()
                    .spaceAfter.getOptimum(this).getLength().getValue(this);
        */
        indents += getBlockContainerFO().getCommonBorderPaddingBackground()
                    .getBPPaddingAndBorder(false, this);
        return indents;
    }

    protected boolean isAbsoluteOrFixed() {
        return (abProps.absolutePosition == EN_ABSOLUTE
                || abProps.absolutePosition == EN_FIXED);
    }

    private boolean isFixed() {
        return (abProps.absolutePosition == EN_FIXED);
    }

    /** {@inheritDoc} */
    @Override
    public int getContentAreaBPD() {
        if (autoHeight) {
            return -1;
        } else {
            return this.vpContentBPD;
        }
    }

    /** {@inheritDoc} */
    @Override
    public List<ListElement> getNextKnuthElements(LayoutContext context, int alignment) {
        return getNextKnuthElements(context, alignment, null, null, null);
    }

    /**
     * Overridden to handle writing-mode, and different stack limit
     * setup.
     * {@inheritDoc}
     */
    @Override
    protected LayoutContext makeChildLayoutContext(LayoutContext context) {
        LayoutContext childLC = LayoutContext.newInstance();
        childLC.setStackLimitBP(
                context.getStackLimitBP().minus(MinOptMax.getInstance(relDims.bpd)));
        childLC.setRefIPD(relDims.ipd);
        childLC.setWritingMode(getBlockContainerFO().getWritingMode());
        return childLC;
    }

    /** {@inheritDoc} */
    @Override
    public List<ListElement> getNextKnuthElements(LayoutContext context, int alignment, Stack lmStack,
        Position restartPosition, LayoutManager restartAtLM) {

        resetSpaces();
        // special treatment for position="absolute|fixed"
        if (isAbsoluteOrFixed()) {
            return getNextKnuthElementsAbsolute(context);
        }

        boolean isRestart = (lmStack != null);
        boolean emptyStack = (!isRestart || lmStack.isEmpty());

        setupAreaDimensions(context);

        List<ListElement> returnedList;
        List<ListElement> contentList = new LinkedList<ListElement>();
        List<ListElement> returnList = new LinkedList<ListElement>();

        if (!breakBeforeServed(context, returnList)) {
            return returnList;
        }

        addFirstVisibleMarks(returnList, context, alignment);

        if (autoHeight && inlineElementList) {

            LayoutManager curLM; // currently active LM
            LayoutManager prevLM = null; // previously active LM

            LayoutContext childLC;
            if (isRestart) {
                if (emptyStack) {
                    assert restartAtLM != null && restartAtLM.getParent() == this;
                    curLM = restartAtLM;
                } else {
                    curLM = (LayoutManager) lmStack.pop();
                }
                curLM.setFinished(false);
                setCurrentChildLM(curLM);
            }

            while ((curLM = getChildLM()) != null) {
                childLC = makeChildLayoutContext(context);

                // get elements from curLM
                if (!isRestart || emptyStack) {
                    if (isRestart) {
                        curLM.reset();
                    }
                    returnedList = getNextChildElements(curLM, context, childLC, alignment,
                            null, null, null);
                } else {
                    returnedList = getNextChildElements(curLM, context, childLC, alignment,
                            lmStack, restartPosition, restartAtLM);
                    // once encountered, irrelevant for following child LMs
                    emptyStack = true;
                }
                if (contentList.isEmpty() && childLC.isKeepWithPreviousPending()) {
                    //Propagate keep-with-previous up from the first child
                    context.updateKeepWithPreviousPending(childLC.getKeepWithPreviousPending());
                    childLC.clearKeepWithPreviousPending();
                }
                if (returnedList.size() == 1
                        && ElementListUtils.startsWithForcedBreak(returnedList)) {
                    // a descendant of this block has break-before
                    contentList.addAll(returnedList);

                    // "wrap" the Position inside each element
                    // moving the elements from contentList to returnList
                    wrapPositionElements(contentList, returnList);

                    return returnList;
                } else {
                    if (prevLM != null) {
                        // there is a block handled by prevLM
                        // before the one handled by curLM
                        addInBetweenBreak(contentList, context, childLC);
                    }
                    contentList.addAll(returnedList);
                    if (returnedList.isEmpty()) {
                        continue;
                    }
                    if (ElementListUtils.endsWithForcedBreak(returnedList)) {
                        // a descendant of this block has break-after
                        if (curLM.isFinished() && !hasNextChildLM()) {
                            // there is no other content in this block;
                            // it's useless to add space after before a page break
                            setFinished(true);
                        }

                        wrapPositionElements(contentList, returnList);
                        return returnList;
                    }
                }
                // propagate and clear
                context.updateKeepWithNextPending(childLC.getKeepWithNextPending());
                childLC.clearKeepsPending();
                prevLM = curLM;
            }
            wrapPositionElements(contentList, returnList);
        } else {
            returnList.add(generateNonInlinedBox());
        }

        addLastVisibleMarks(returnList, context, alignment);

        addKnuthElementsForBreakAfter(returnList, context);

        context.updateKeepWithNextPending(getKeepWithNext());

        setFinished(true);
        return returnList;
    }

    private void setupAreaDimensions(LayoutContext context) {
        autoHeight = false;
        int maxbpd = context.getStackLimitBP().getOpt();
        int allocBPD;
        BlockContainer fo = getBlockContainerFO();
        if (height.getEnum() == EN_AUTO
                || (!height.isAbsolute() && getAncestorBlockAreaBPD() <= 0)) {
            //auto height when height="auto" or "if that dimension is not specified explicitly
            //(i.e., it depends on content's block-progression-dimension)" (XSL 1.0, 7.14.1)
            allocBPD = maxbpd;
            autoHeight = true;
            //Cannot easily inline element list when ref-or<>"0"
            inlineElementList = (fo.getReferenceOrientation() == 0);
        } else {
            allocBPD = height.getValue(this); //this is the content-height
            allocBPD += getBPIndents();
        }
        vpContentBPD = allocBPD - getBPIndents();

        referenceIPD = context.getRefIPD();
        if (width.getEnum() == EN_AUTO) {
            updateContentAreaIPDwithOverconstrainedAdjust();
        } else {
            int contentWidth = width.getValue(this);
            updateContentAreaIPDwithOverconstrainedAdjust(contentWidth);
        }

        contentRectOffsetX = 0;
        contentRectOffsetY = 0;

        int level = fo.getBidiLevel();
        if ((level < 0) || ((level & 1) == 0)) {
            contentRectOffsetX += fo.getCommonMarginBlock().startIndent.getValue(this);
        } else {
            contentRectOffsetX += fo.getCommonMarginBlock().endIndent.getValue(this);
        }
        contentRectOffsetY += fo.getCommonBorderPaddingBackground().getBorderBeforeWidth(false);
        contentRectOffsetY += fo.getCommonBorderPaddingBackground().getPaddingBefore(false, this);

        updateRelDims();

        int availableIPD = referenceIPD - getIPIndents();
        if (getContentAreaIPD() > availableIPD) {
            BlockLevelEventProducer eventProducer = BlockLevelEventProducer.Provider.get(
                    fo.getUserAgent().getEventBroadcaster());
            eventProducer.objectTooWide(this, fo.getName(),
                    getContentAreaIPD(), context.getRefIPD(),
                    fo.getLocator());
        }
    }

    private KnuthBox generateNonInlinedBox() {

        MinOptMax range = MinOptMax.getInstance(relDims.ipd);
        BlockContainerBreaker breaker = new BlockContainerBreaker(this, range);
        breaker.doLayout(relDims.bpd, autoHeight);
        boolean contentOverflows = breaker.isOverflow();
        if (autoHeight) {
            //Update content BPD now that it is known
            int newHeight = breaker.deferredAlg.totalWidth;
            if (blockProgressionDirectionChanges()) {
                setContentAreaIPD(newHeight);
            } else {
                vpContentBPD = newHeight;
            }
            updateRelDims();
        }

        Position bcPosition = new BlockContainerPosition(this, breaker);
        // the footnotes cited in the content go with the container's box, to be placed by the page's breaker, as
        // they are where the content is laid out in the flow (fop/CR-054)
        List<FootnoteBodyLayoutManager> footnotes = breaker.deferredOriginalList == null
                ? Collections.<FootnoteBodyLayoutManager>emptyList()
                : FootenoteUtil.getFootnotes(breaker.deferredOriginalList);
        KnuthBox knuthBox = footnotes.isEmpty()
                ? new KnuthBox(vpContentBPD, notifyPos(bcPosition), false)
                : new KnuthBlockBox(vpContentBPD, footnotes, notifyPos(bcPosition), false);
        //TODO Handle min/opt/max for block-progression-dimension
        /* These two elements will be used to add stretchability to the above box
        returnList.add(new KnuthPenalty(0, KnuthElement.INFINITE,
                               false, returnPosition, false));
        returnList.add(new KnuthGlue(0, 1 * constantLineHeight, 0,
                               LINE_NUMBER_ADJUSTMENT, returnPosition, false));
        */

        if (contentOverflows) {
            BlockLevelEventProducer eventProducer = BlockLevelEventProducer.Provider.get(
                    getBlockContainerFO().getUserAgent().getEventBroadcaster());
            boolean canRecover = (getBlockContainerFO().getOverflow() != EN_ERROR_IF_OVERFLOW);
            eventProducer.viewportBPDOverflow(this, getBlockContainerFO().getName(),
                    breaker.getOverflowAmount(), needClip(), canRecover,
                    getBlockContainerFO().getLocator());
        }
        return knuthBox;
    }

    private boolean blockProgressionDirectionChanges() {
        return getBlockContainerFO().getReferenceOrientation() % 180 != 0;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isRestartable() {
        return true;
    }

    private List<ListElement> getNextKnuthElementsAbsolute(LayoutContext context) {
        autoHeight = false;

        boolean bpDirectionChanges = blockProgressionDirectionChanges();
        Point offset = getAbsOffset();
        int allocBPD;
        int allocIPD;
        if (height.getEnum() == EN_AUTO
                || (!height.isAbsolute() && getAncestorBlockAreaBPD() <= 0)) {
            //auto height when height="auto" or "if that dimension is not specified explicitly
            //(i.e., it depends on content's blockprogression-dimension)" (XSL 1.0, 7.14.1)
            allocBPD = 0;
            if (abProps.bottom.getEnum() != EN_AUTO) {
                int availHeight;
                if (isFixed()) {
                    availHeight = (int)getCurrentPV().getViewArea().getHeight();
                } else {
                    availHeight = context.getStackLimitBP().getOpt();
                }
                allocBPD = availHeight;
                allocBPD -= offset.y;
                if (abProps.bottom.getEnum() != EN_AUTO) {
                    allocBPD -= abProps.bottom.getValue(this);
                    if (allocBPD < 0) {
                        //TODO Fix absolute b-c layout, layout may need to be defferred until
                        //after page breaking when the size of the containing box is known.
                        /* Warning disabled due to a interpretation mistake.
                         * See: http://marc.theaimsgroup.com/?l=fop-dev&m=113189981926163&w=2
                        log.error("The current combination of top and bottom properties results"
                                + " in a negative extent for the block-container. 'bottom' may be"
                                + " at most " + (allocBPD + abProps.bottom.getValue(this)) + " mpt,"
                                + " but was actually " + abProps.bottom.getValue(this) + " mpt."
                                + " The nominal available height is " + availHeight + " mpt.");
                        */
                        allocBPD = 0;
                    }
                } else {
                    if (allocBPD < 0) {
                        /* Warning disabled due to a interpretation mistake.
                         * See: http://marc.theaimsgroup.com/?l=fop-dev&m=113189981926163&w=2
                        log.error("The current combination of top and bottom properties results"
                                + " in a negative extent for the block-container. 'top' may be"
                                + " at most " + availHeight + " mpt,"
                                + " but was actually " + offset.y + " mpt."
                                + " The nominal available height is " + availHeight + " mpt.");
                        */
                        allocBPD = 0;
                    }
                }
            } else {
                allocBPD = context.getStackLimitBP().getOpt();
                if (!bpDirectionChanges) {
                    autoHeight = true;
                }
            }
        } else {
            allocBPD = height.getValue(this); //this is the content-height
            allocBPD += getBPIndents();
        }
        if (width.getEnum() == EN_AUTO) {
            int availWidth;
            if (isFixed()) {
                availWidth = (int)getCurrentPV().getViewArea().getWidth();
            } else {
                availWidth = context.getRefIPD();
            }
            allocIPD = availWidth;
            if (abProps.left.getEnum() != EN_AUTO) {
                allocIPD -= abProps.left.getValue(this);
            }
            if (abProps.right.getEnum() != EN_AUTO) {
                allocIPD -= abProps.right.getValue(this);
                if (allocIPD < 0) {
                    /* Warning disabled due to a interpretation mistake.
                     * See: http://marc.theaimsgroup.com/?l=fop-dev&m=113189981926163&w=2
                    log.error("The current combination of left and right properties results"
                            + " in a negative extent for the block-container. 'right' may be"
                            + " at most " + (allocIPD + abProps.right.getValue(this)) + " mpt,"
                            + " but was actually " + abProps.right.getValue(this) + " mpt."
                            + " The nominal available width is " + availWidth + " mpt.");
                    */
                    allocIPD = 0;
                }
            } else {
                if (allocIPD < 0) {
                    /* Warning disabled due to a interpretation mistake.
                     * See: http://marc.theaimsgroup.com/?l=fop-dev&m=113189981926163&w=2
                    log.error("The current combination of left and right properties results"
                            + " in a negative extent for the block-container. 'left' may be"
                            + " at most " + allocIPD + " mpt,"
                            + " but was actually " + abProps.left.getValue(this) + " mpt."
                            + " The nominal available width is " + availWidth + " mpt.");
                    */
                    allocIPD = 0;
                }
                if (bpDirectionChanges) {
                    autoHeight = true;
                }
            }
        } else {
            allocIPD = width.getValue(this); //this is the content-width
            allocIPD += getIPIndents();
        }

        vpContentBPD = allocBPD - getBPIndents();
        setContentAreaIPD(allocIPD - getIPIndents());

        contentRectOffsetX = 0;
        contentRectOffsetY = 0;
        updateRelDims();

        MinOptMax range = MinOptMax.getInstance(relDims.ipd);
        BlockContainerBreaker breaker = new BlockContainerBreaker(this, range);
        breaker.doLayout((autoHeight ? 0 : relDims.bpd), autoHeight);
        boolean contentOverflows = breaker.isOverflow();
        if (autoHeight) {
            //Update content BPD now that it is known
            int newHeight = breaker.deferredAlg.totalWidth;
            // hook obstacles-in-the-line (fop/CR-024 §11.18): a positioned container with an auto height keeps
            // block-progression-dimension.minimum as the least of its extent, as a word processor's frame of
            // "at least" height grows with its text and no further, so its viewport and its obstacle are the
            // greater of the minimum and the content
            if (!bpDirectionChanges) {
                LengthRangeProperty bpd = getBlockContainerFO().getBlockProgressionDimension();
                if (!bpd.getMinimum(this).isAuto()) {
                    int minimum = bpd.getMinimum(this).getLength().getValue(this) - getBPIndents();
                    if (minimum > newHeight) {
                        newHeight = minimum;
                    }
                }
            }
            if (bpDirectionChanges) {
                setContentAreaIPD(newHeight);
            } else {
                vpContentBPD = newHeight;
            }
            updateRelDims();
        }
        List<ListElement> returnList = new LinkedList<ListElement>();
        if (!breaker.isEmpty()) {
            Position bcPosition = new BlockContainerPosition(this, breaker);
            returnList.add(new KnuthBox(0, notifyPos(bcPosition), false));
            registerObstacle(offset, breaker);

            //TODO Maybe check for page overflow when autoHeight=true
            if (!autoHeight & (contentOverflows)) {
                BlockLevelEventProducer eventProducer = BlockLevelEventProducer.Provider.get(
                        getBlockContainerFO().getUserAgent().getEventBroadcaster());
                boolean canRecover = (getBlockContainerFO().getOverflow() != EN_ERROR_IF_OVERFLOW);
                eventProducer.viewportBPDOverflow(this, getBlockContainerFO().getName(),
                        breaker.getOverflowAmount(), needClip(), canRecover,
                        getBlockContainerFO().getLocator());
            }
            // this handles the IPD (horizontal) overflow
            if (this.horizontalOverflow > 0) {
                BlockLevelEventProducer eventProducer = BlockLevelEventProducer.Provider
                        .get(getBlockContainerFO().getUserAgent().getEventBroadcaster());
                boolean canRecover = (getBlockContainerFO().getOverflow() != EN_ERROR_IF_OVERFLOW);
                eventProducer.viewportIPDOverflow(this, getBlockContainerFO().getName(),
                        this.horizontalOverflow, needClip(), canRecover, getBlockContainerFO().getLocator());
            }
        }

        setFinished(true);
        return returnList;
    }

    private void updateRelDims() {
        Rectangle2D rect = new Rectangle2D.Double(
                contentRectOffsetX, contentRectOffsetY,
                getContentAreaIPD(),
                this.vpContentBPD);
        relDims = new FODimension(0, 0);
        absoluteCTM = CTM.getCTMandRelDims(
                getBlockContainerFO().getReferenceOrientation(),
                getBlockContainerFO().getWritingMode(),
                rect, relDims);
    }

    private static class BlockContainerPosition extends NonLeafPosition {

        private BlockContainerBreaker breaker;

        public BlockContainerPosition(LayoutManager lm, BlockContainerBreaker breaker) {
            super(lm, null);
            this.breaker = breaker;
        }

        public BlockContainerBreaker getBreaker() {
            return this.breaker;
        }

    }

    private class BlockContainerBreaker extends AbstractBreaker {

        private BlockContainerLayoutManager bclm;
        private MinOptMax ipd;

        //Info for deferred adding of areas
        private PageBreakingAlgorithm deferredAlg;
        private BlockSequence deferredOriginalList;
        private BlockSequence deferredEffectiveList;

        public BlockContainerBreaker(BlockContainerLayoutManager bclm, MinOptMax ipd) {
            this.bclm = bclm;
            this.ipd = ipd;
        }

        /** {@inheritDoc} */
        protected void observeElementList(List elementList) {
            ElementListObserver.observe(elementList, "block-container",
                    bclm.getBlockContainerFO().getId());
        }

        /** {@inheritDoc} */
        protected boolean isPartOverflowRecoveryActivated() {
            //For block-containers, this must be disabled because of wanted overflow.
            return false;
        }

        /** {@inheritDoc} */
        protected boolean isSinglePartFavored() {
            return true;
        }

        public int getDifferenceOfFirstPart() {
            PageBreakPosition pbp = this.deferredAlg.getPageBreaks().getFirst();
            return pbp.difference;
        }

        public boolean isOverflow() {
            return !isEmpty()
                    && ((deferredAlg.getPageBreaks().size() > 1)
                        || (deferredAlg.totalWidth - deferredAlg.totalShrink)
                            > deferredAlg.getLineWidth());
        }

        public int getOverflowAmount() {
            return (deferredAlg.totalWidth - deferredAlg.totalShrink)
                - deferredAlg.getLineWidth();
        }

        protected LayoutManager getTopLevelLM() {
            return bclm;
        }

        protected LayoutContext createLayoutContext() {
            LayoutContext lc = super.createLayoutContext();
            lc.setRefIPD(ipd.getOpt());
            lc.setWritingMode(getBlockContainerFO().getWritingMode());
            return lc;
        }

        protected List<ListElement> getNextKnuthElements(LayoutContext context, int alignment) {
            LayoutManager curLM; // currently active LM
            List<ListElement> returnList = new LinkedList<ListElement>();

            while ((curLM = getChildLM()) != null) {
                LayoutContext childLC = makeChildLayoutContext(context);

                List<ListElement> returnedList = null;
                if (!curLM.isFinished()) {
                    returnedList = curLM.getNextKnuthElements(childLC, alignment);
                }
                if (returnedList != null) {
                    bclm.wrapPositionElements(returnedList, returnList);
                }
            }
            SpaceResolver.resolveElementList(returnList);
            setFinished(true);
            return returnList;
        }

        protected int getCurrentDisplayAlign() {
            return getBlockContainerFO().getDisplayAlign();
        }

        protected boolean hasMoreContent() {
            return !isFinished();
        }

        protected void addAreas(PositionIterator posIter, LayoutContext context) {
            AreaAdditionUtil.addAreas(bclm, posIter, context);
        }

        protected void doPhase3(PageBreakingAlgorithm alg, int partCount,
                BlockSequence originalList, BlockSequence effectiveList) {
            //Defer adding of areas until addAreas is called by the parent LM
            this.deferredAlg = alg;
            this.deferredOriginalList = originalList;
            this.deferredEffectiveList = effectiveList;
        }

        protected void finishPart(PageBreakingAlgorithm alg, PageBreakPosition pbp) {
            //nop for bclm
        }

        protected LayoutManager getCurrentChildLM() {
            return curChildLM;
        }

        public void addContainedAreas(LayoutContext layoutContext) {
            if (isEmpty()) {
                return;
            }
            //Rendering all parts (not just the first) at once for the case where the parts that
            //overflow should be visible.
            this.deferredAlg.removeAllPageBreaks();
            this.addAreas(this.deferredAlg,
                          0,
                          this.deferredAlg.getPageBreaks().size(),
                          this.deferredOriginalList, this.deferredEffectiveList,
                          LayoutContext.offspringOf(layoutContext));
        }

    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024): a container with fox:wrap is an obstacle the lines of its page wrap
     * around; its rectangle is the viewport's allocation, in page coordinates for a fixed container and relative
     * to the box that holds it, and the column's start edge, for an absolute one.
     * @param offset the container's offset, from getAbsOffset
     * @param breaker the breaker that laid out its content
     */
    private void registerObstacle(Point offset, BlockContainerBreaker breaker) {
        BlockContainer fo = getBlockContainerFO();
        if (fo.getWrap() == EN_NONE) {
            return;
        }
        if (fo.isInStaticContent()) {
            // hook region-wrapped-shapes (fop/CR-048): no body box holds a header's container, which would stay
            // pending, one more on every page; its band moves the body's edge instead
            if (getPSLM() != null && getPSLM().isLayingOutOverlay()) {
                // hook page-overlays (fop/CR-082): in a page's overlay it moves nothing
                BlockLevelEventProducer.Provider.get(fo.getUserAgent().getEventBroadcaster())
                        .overlayWrapIgnored(this, fo.getLocator());
            } else {
                registerInStaticContent(offset, breaker);
            }
            return;
        }
        if (fo.isInTableCell()) {
            // fop/CR-103 §4.2: a container in a table cell, marked or not, in either mode, is kept off the page's
            // registry, as its FO kept the page-sequence unflagged at bind. On the page it was armed at the table's
            // first step box, whose innermost manager is the table's, its band placed from that box's top and its
            // room from the column's start, and a reading of the row group made again registered it again
            // (CR-103 §3.2). In Word mode, phase 3 makes the cell a wrap context of its own; until then, and in FOP's
            // own mode, such a container narrows nothing.
            return;
        }
        int width = getContentAreaIPD() + getIPIndents();
        int height = vpContentBPD + getBPIndents();
        if (width <= 0 || height <= 0) {
            return;
        }
        Obstacle obstacle = new Obstacle(this, isFixed(), offset.y, offset.x, width, height,
                fo.getWrap(), fo.getWrapSides(), parseWrapDistances(fo.getWrapDistances()));
        markWordBand(obstacle);
        getPSLM().getObstacleRegistry().register(obstacle);
    }

    /**
     * A container with fox:wrap in static content, outside a page's overlay: a marked one whose walk up the layout
     * managers finds its region's wrap context registers there (fop/CR-103 §4.2); any other, a marked one whose walk
     * stops at a table cell or a text box's container included, keeps CR-087's path, which takes square wrap only.
     * <p>A fixed container registers nothing either way: {@link #linesObstacle} refuses it. A marked fixed one in
     * region-before has its band in the region's context already, read from its FO before the region's lines were
     * collected (fop/CR-103 decision 12, WrapContext.begin), and it is drawn where it is fixed; in region-after, whose
     * place its wrapped lines would move, its lines run under it, as they always have.</p>
     * @param offset the container's offset, from getAbsOffset
     * @param breaker the breaker that laid out its content
     */
    private void registerInStaticContent(Point offset, BlockContainerBreaker breaker) {
        BlockContainer fo = getBlockContainerFO();
        WrapContext context = fo.isAnchoredBand() ? nearestWrapContext() : null;
        if (context != null) {
            // fop/CR-103 §4.2: CR-087's rectangle, to the context and never to CR-087's block: the context places its
            // band from the holder's top and narrows every line of the region it meets (§4.6). docx4j writes the marker
            // in the body's flow only (all four of its call sites, CR-103 §4.2), so no released output moves.
            Obstacle obstacle = linesObstacle(offset, breaker);
            if (obstacle != null) {
                context.register(obstacle);
            }
        } else if (fo.getWrap() == EN_SQUARE) {
            registerLinesObstacle(offset, breaker);
        }
    }

    /**
     * fop/CR-103 §4.2: the wrap context nearest this container up the layout managers, with which a marked container
     * registers. The walk passes the container's holder, a block-container not absolutely positioned, and stops at a
     * table cell, whose context phase 3 makes, so that before it a container in a header's cell keeps CR-087's lines
     * (review finding 1: the region's context would place its band from a holder the region never sees, the table
     * reaching the region as step boxes); at any other block-container, a text box's, its own reference area; at an
     * inline-container, its own reference area too, where a line's walk to its context stops (WrapContext.contextOf),
     * so that the two walks agree and a holder there, whose top the region's frames don't see, keeps CR-087's path;
     * and at the flow. A static content's manager answers with its context, which it made only in Word mode and where
     * its static content holds a marked container.
     * @return the region's context, or null where the walk stops first or the region has none
     */
    private WrapContext nearestWrapContext() {
        LayoutManager lm = getParent();
        if (lm instanceof BlockContainerLayoutManager && !((BlockContainerLayoutManager) lm).isAbsoluteOrFixed()) {
            lm = lm.getParent();
        }
        for (; lm != null; lm = lm.getParent()) {
            if (lm instanceof StaticContentLayoutManager) {
                return ((StaticContentLayoutManager) lm).getWrapContext();
            }
            if (lm instanceof org.apache.fop.layoutmgr.table.TableCellLayoutManager
                    || lm instanceof BlockContainerLayoutManager
                    || lm instanceof org.apache.fop.layoutmgr.inline.InlineContainerLayoutManager
                    || lm instanceof FlowLayoutManager || lm instanceof PageSequenceLayoutManager) {
                return null;
            }
        }
        return null;
    }

    /**
     * fop/CR-103 §4.8, §4.15: how far this container's holder moved down after its band was settled, where the band
     * reaches above its holder and its region was collected twice: the lines before the holder, narrowed by the band in
     * the second collection, moved the holder down, and the band stayed where the first collection placed it, as Word
     * places a drawing once (I, fz139). The container is drawn there, the shift taken off its absolute offset from its
     * holder. It stays absolute, not fixed in the page as {@link #settledDrawing()}'s drawing is: CR-048's
     * {@code addBands} reads an absolute shape in the region's coordinates and a fixed one in the page's, and
     * region-after's block is placed up from the page's foot by its measured extent, so a fixed viewport would be read
     * wrong by both, where the absolute offset is read right by the measuring page's walk and drawn right on the page.
     * @return the shift, in millipoints down; 0 for any container but a marked absolute one in static content
     *     registered with a context that settled its band
     */
    private int wrapContextShift() {
        BlockContainer fo = getBlockContainerFO();
        if (abProps.absolutePosition != EN_ABSOLUTE || !fo.isAnchoredBand() || !fo.isInStaticContent()) {
            return 0;
        }
        WrapContext context = nearestWrapContext();
        return context == null ? 0 : context.shiftOf(this);
    }

    /**
     * Hook static-content-wrap (fop/CR-087): a container marked {@code fox:wrap="square"} in static content, held in a
     * block-container that is a child of an {@code fo:block}: the block's lines directly after that holder wrap around
     * it, as Word lays a footer's paragraph beside a wrap-around frame (docx4j CR-099 phase 6, fs06; docx4j writes a
     * frame so, its holder of no height the paragraph's first child). The rectangle is {@link #linesObstacle}'s.
     * @param offset the container's offset, from getAbsOffset
     * @param breaker the breaker that laid out its content
     */
    private void registerLinesObstacle(Point offset, BlockContainerBreaker breaker) {
        Obstacle obstacle = linesObstacle(offset, breaker);
        if (obstacle != null) {
            BlockContainerLayoutManager holder = (BlockContainerLayoutManager) getParent();
            ((BlockLayoutManager) holder.getParent()).addLinesObstacle(holder, obstacle);
        }
    }

    /**
     * Hook static-content-wrap (fop/CR-087): the rectangle of a container in static content, in the shape CR-087
     * reads: absolute, not fixed, held in a block-container that isn't positioned and is a child of a block. The
     * rectangle's top is the container's, from the holder's top, which is where the lines after the holder begin; its
     * left is from the reference area's start edge, the holder's start-indent added. A container that states no width
     * is as wide, for the wrap, as its laid-out lines: Word sizes a frame of no stated width to its text (fs06: 101.2pt
     * of a region's 451.3). It is also the rectangle a marked container registers with a wrap context (fop/CR-103
     * §4.2).
     * @param offset the container's offset, from getAbsOffset
     * @param breaker the breaker that laid out its content
     * @return the rectangle as an obstacle, or null where the container isn't in that shape or has no extent
     */
    private Obstacle linesObstacle(Point offset, BlockContainerBreaker breaker) {
        if (!isAbsoluteOrFixed() || isFixed() || !(getParent() instanceof BlockContainerLayoutManager)) {
            return null;
        }
        BlockContainerLayoutManager holder = (BlockContainerLayoutManager) getParent();
        if (holder.isAbsoluteOrFixed() || !(holder.getParent() instanceof BlockLayoutManager)) {
            return null;
        }
        int left = offset.x;
        int width = getContentAreaIPD() + getIPIndents();
        if (this.width.getEnum() == EN_AUTO) {
            int[] extent = contentExtent(breaker);
            if (extent != null) {
                CommonBorderPaddingBackground bp = getBlockContainerFO().getCommonBorderPaddingBackground();
                left = offset.x + extent[0];
                width = extent[1] - extent[0] + bp.getIPPaddingAndBorder(false, this);
            }
        }
        int height = vpContentBPD + getBPIndents();
        if (width <= 0 || height <= 0) {
            return null;
        }
        left += holder.getBlockContainerFO().getCommonMarginBlock().startIndent.getValue(holder);
        BlockContainer fo = getBlockContainerFO();
        return new Obstacle(this, false, offset.y, left, width, height, fo.getWrap(), fo.getWrapSides(),
                parseWrapDistances(fo.getWrapDistances()));
    }

    /**
     * Hook static-content-wrap (fop/CR-087): the extent of a container's laid-out lines, from its content
     * rectangle's start edge: the least start and the greatest end of each line's content, as its alignment placed it
     * in its block, the block's start-indent added.
     * @param breaker the breaker that laid out the content
     * @return {start, end} in millipoints, or null where it holds no lines
     */
    private static int[] contentExtent(BlockContainerBreaker breaker) {
        if (breaker.deferredOriginalList == null) {
            return null;
        }
        int start = Integer.MAX_VALUE;
        int end = Integer.MIN_VALUE;
        for (Object o : breaker.deferredOriginalList) {
            Position pos = ((ListElement) o).getPosition();
            while (pos != null && !(pos instanceof org.apache.fop.layoutmgr.inline.LineLayoutManager.LineBreakPosition)
                    && pos.getPosition() != pos) {
                pos = pos.getPosition();
            }
            if (!(pos instanceof org.apache.fop.layoutmgr.inline.LineLayoutManager.LineBreakPosition)) {
                continue;
            }
            org.apache.fop.layoutmgr.inline.LineLayoutManager.LineBreakPosition lbp
                    = (org.apache.fop.layoutmgr.inline.LineLayoutManager.LineBreakPosition) pos;
            if (lbp.getLineWidth() - lbp.getStartIndent() - lbp.getEndIndent() <= 0) {
                continue;
            }
            int indent = 0;
            if (lbp.getLM() != null && lbp.getLM().getFObj() instanceof org.apache.fop.fo.flow.Block) {
                indent = ((org.apache.fop.fo.flow.Block) lbp.getLM().getFObj()).getCommonMarginBlock().startIndent
                        .getValue(lbp.getLM());
            }
            start = Math.min(start, indent + lbp.getStartIndent());
            end = Math.max(end, indent + lbp.getLineWidth() - lbp.getEndIndent());
        }
        return start < end ? new int[] {start, end} : null;
    }

    /**
     * Hook anchored-drawing-band (fop/CR-050): this container's obstacle, where it is a word processor's drawing whose
     * band was settled on the page being filled: one anchored in its paragraph, drawn there whatever its holder's
     * place; one fixed, drawn where it is, or moved off another (§16). Null otherwise, and where an anchored one's
     * holder landed on another page, where it is drawn at its holder.
     */
    private Obstacle settledDrawing() {
        if (!isAbsoluteOrFixed() || getBlockContainerFO().getWrap() == EN_NONE || getCurrentPV() == null) {
            return null;
        }
        PageSequenceLayoutManager pslm = getPSLM();
        Obstacle o = pslm == null ? null : pslm.getObstacleRegistry().of(this);
        if (o == null || !o.isWordBand() || o.getSettledPage() != getCurrentPV()) {
            return null;
        }
        return o;
    }

    /**
     * fop/CR-101 (F3): where this container's paragraph lay on the page being filled when its first drawing was
     * settled there, for an absolute container with no band of its own, held directly by a holder in that paragraph.
     * @return the column's start, the holders' top and the start intrusion then, in the page; or null
     */
    private int[] paragraphOrigin() {
        if (abProps.absolutePosition != EN_ABSOLUTE || getBlockContainerFO().getWrap() != EN_NONE
                || getCurrentPV() == null || getBlockContainerFO().isInTableCell()) {
            return null;
        }
        LayoutManager holder = getParent();
        if (!(holder instanceof BlockContainerLayoutManager)
                || ((BlockContainerLayoutManager) holder).abProps.absolutePosition != EN_AUTO
                || !(holder.getParent() instanceof BlockLayoutManager)) {
            return null;
        }
        PageSequenceLayoutManager pslm = getPSLM();
        return pslm == null ? null : pslm.getObstacleRegistry().paragraphOrigin(holder.getParent(), getCurrentPV());
    }

    /**
     * Hook anchored-drawing-band (fop/CR-050): {@code docx4j:anchored-band="word"} marks a word processor's drawing,
     * whose band is placed once and meets the page's first line too, and {@code docx4j:top-clamp} the stated effect
     * extent above an anchored one's box, which keeps it below the flow's top. Not in a table cell, whose layout
     * managers are made again, so that the settled state would be lost.
     */
    private void markWordBand(Obstacle obstacle) {
        BlockContainer fo = getBlockContainerFO();
        String band = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(fo,
                org.apache.fop.layoutmgr.word.WordLayoutElementMapping.ANCHORED_BAND);
        if (!"word".equals(band) || fo.isInTableCell()) {
            return;
        }
        int clamp = -1;
        String text = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(fo,
                org.apache.fop.layoutmgr.word.WordLayoutElementMapping.TOP_CLAMP);
        if (text != null && !isFixed()) {
            int[] lengths = parseWrapDistances(text);
            if (LENGTH.matcher(text).matches() && lengths[0] >= 0) {
                clamp = lengths[0];
            } else {
                log.warn("docx4j:top-clamp=\"" + text + "\" is not one length of 0 or more; no clamp");
            }
        }
        obstacle.setWordBand(clamp);
        // Word's allowOverlap="0": moved off an earlier drawing it would overlap (fop/CR-050 §16)
        obstacle.setAllowOverlap(!"0".equals(org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(
                fo, org.apache.fop.layoutmgr.word.WordLayoutElementMapping.ALLOW_OVERLAP)));
        // hook obstacle-keep-on-page (fop/CR-100): kept on its page as Word's mode 15 ("body") or 12 and 14 ("paper")
        String keep = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(fo,
                org.apache.fop.layoutmgr.word.WordLayoutElementMapping.KEEP_ON_PAGE);
        if ("body".equals(keep)) {
            obstacle.setKeepOnPage(Obstacle.KEEP_BODY);
        } else if ("paper".equals(keep)) {
            obstacle.setKeepOnPage(Obstacle.KEEP_PAPER);
        } else if (keep != null) {
            log.warn("docx4j:keep-on-page=\"" + keep + "\" is neither body nor paper; the box is not kept on its page");
        }
        if (obstacle.getKeepOnPage() != Obstacle.KEEP_NONE) {
            // the container is drawn its before border and padding above its rectangle; moved up, the drawing ends on
            // the foot, not the band (fop/CR-101, F5)
            CommonBorderPaddingBackground bp = fo.getCommonBorderPaddingBackground();
            obstacle.setDrawingRaise(bp.getBorderBeforeWidth(false) + bp.getPaddingBefore(false, this));
        }
    }

    /**
     * Hook region-wrapped-shapes (fop/CR-048): while a header or footer is measured, a positioned container with
     * {@code fox:wrap} records its viewport and the height of its border box, the minimum of CR-024 §11.18 included,
     * which an auto-height viewport's area doesn't carry. Not one in a table cell, which Word lays out in the cell,
     * nor one placed against the margin ({@code docx4j:margin-y}), which the measuring page would misplace.
     */
    private void recordRegionShape() {
        BlockContainer fo = getBlockContainerFO();
        if (fo.getWrap() == EN_NONE || !isAbsoluteOrFixed() || viewportBlockArea == null
                || !fo.isInStaticContent() || fo.isInTableCell()) {
            return;
        }
        PageSequenceLayoutManager pslm = getPSLM();
        RegionShapes shapes = (pslm != null) ? pslm.getRegionShapes() : null;
        if (shapes == null) {
            return;
        }
        if (org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(fo,
                org.apache.fop.layoutmgr.word.WordLayoutElementMapping.MARGIN_Y) != null) {
            return;
        }
        shapes.record(this, viewportBlockArea, isFixed(), vpContentBPD + getBPIndents(),
                parseWrapDistances(fo.getWrapDistances()), fo.getWrap(), fo.getWrapSides());
    }

    private static final java.util.regex.Pattern LENGTH
            = java.util.regex.Pattern.compile("([-+]?[0-9]*\\.?[0-9]+)\\s*([a-z]+)");

    /** fox:wrap-distances: up to four lengths, before after start end; a missing one is 0, a malformed list all 0. */
    static int[] parseWrapDistances(String text) {
        int[] distances = new int[4];
        if (text == null || text.trim().length() == 0 || "none".equals(text.trim())) {
            return distances;
        }
        String[] tokens = text.trim().split("[\\s,]+");
        for (int i = 0; i < tokens.length && i < 4; i++) {
            java.util.regex.Matcher m = LENGTH.matcher(tokens[i]);
            if (!m.matches()) {
                return new int[4];
            }
            try {
                distances[i] = org.apache.fop.fo.properties.FixedLength.getInstance(
                        Double.parseDouble(m.group(1)), m.group(2)).getValue();
            } catch (RuntimeException e) {
                return new int[4];
            }
        }
        return distances;
    }

    private Point getAbsOffset() {
        int x = 0;
        int y = 0;
        if (abProps.left.getEnum() != EN_AUTO) {
            x = abProps.left.getValue(this);
        } else if (abProps.right.getEnum() != EN_AUTO
                && width.getEnum() != EN_AUTO) {
            x = getReferenceAreaIPD()
                - abProps.right.getValue(this) - width.getValue(this);
        }
        if (abProps.top.getEnum() != EN_AUTO) {
            y = abProps.top.getValue(this);
        } else if (abProps.bottom.getEnum() != EN_AUTO
                && height.getEnum() != EN_AUTO) {
            y = getReferenceAreaBPD()
                - abProps.bottom.getValue(this) - height.getValue(this);
        }
        y += marginYShift();
        return new Point(x, y);
    }

    /**
     * Hook margin-y (fop/CR-045): Word places a shape positioned relative to the margin against the body as laid out,
     * the top margin or the header's bottom, whichever is lower, and the bottom margin or the footer's top, whichever
     * is higher; top, centre, bottom and an offset alike, page by page (docx4j CR-083 phase 4b, its round
     * cr083-phase4b-margin; wv47-14). A consumer writes the container's place from the stated margins, before the
     * header's height is known, and {@code docx4j:margin-y} the edge of the margin box it was aligned to; the place
     * moves with that edge of the body as {@code fop/CR-018}'s measured extents laid it out, by half of each for
     * {@code center}. A fixed container only, which is how a consumer places a page- or margin-anchored shape.
     * @return the move, millipoints down the page; 0 without the attribute or a page
     */
    private int marginYShift() {
        if (!isFixed() || getCurrentPV() == null) {
            return 0;
        }
        String edge = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(getBlockContainerFO(),
                org.apache.fop.layoutmgr.word.WordLayoutElementMapping.MARGIN_Y);
        if (edge == null) {
            return 0;
        }
        org.apache.fop.area.Page page = getCurrentPV().getPage();
        if (page == null) {
            return 0;
        }
        int topMove = page.getBodyTopMove();
        int bottomMove = page.getBodyBottomMove();
        /* The box the place was aligned to, where the consumer states it: a master's region-body states the
         * document's margin only where no header or footer distance exceeds it (corpus 1806, a footer 36pt up over a
         * 13.7pt margin, the master's body bottom 22.3 above the margin docx4j centred on). The body as laid out is
         * Word's box either way: the margin or the header's bottom, whichever is lower, and likewise below. */
        String box = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.foreignAttribute(getBlockContainerFO(),
                org.apache.fop.layoutmgr.word.WordLayoutElementMapping.MARGIN_BOX);
        if (box != null) {
            int[] tb = marginBox(box);
            if (tb == null || page.getBodyTop() < 0) {
                log.warn("docx4j:margin-box=\"" + box + "\" not used: not two lengths, or a rotated page");
                return 0;
            }
            topMove = page.getBodyTop() - tb[0];
            bottomMove = page.getBodyBottom() - tb[1];
        }
        if ("top".equals(edge)) {
            return topMove;
        } else if ("bottom".equals(edge)) {
            return bottomMove;
        } else if ("center".equals(edge)) {
            return (topMove + bottomMove) / 2;
        }
        log.warn("docx4j:margin-y=\"" + edge + "\" is not top, center or bottom; the container is placed as written");
        return 0;
    }

    /** "top bottom" in points, a unit "pt" allowed: {top, bottom} in millipoints, or null */
    static int[] marginBox(String value) {
        String[] parts = value.trim().split("[\\s,]+");
        if (parts.length != 2) {
            return null;
        }
        int[] mpt = new int[2];
        for (int i = 0; i < 2; i++) {
            String v = parts[i].endsWith("pt") ? parts[i].substring(0, parts[i].length() - 2) : parts[i];
            try {
                mpt[i] = (int) Math.round(Double.parseDouble(v) * 1000);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return mpt;
    }

    /** {@inheritDoc} */
    @Override
    public void addAreas(PositionIterator parentIter, LayoutContext layoutContext) {
        getParentArea(null);

        // if this will create the first block area in a page
        // and display-align is bottom or center, add space before
        if (layoutContext.getSpaceBefore() > 0) {
            addBlockSpacing(0.0, MinOptMax.getInstance(layoutContext.getSpaceBefore()));
        }

        LayoutManager childLM;
        LayoutManager lastLM = null;
        LayoutContext lc = LayoutContext.offspringOf(layoutContext);
        lc.setSpaceAdjust(layoutContext.getSpaceAdjust());
        // set space after in the LayoutContext for children
        if (layoutContext.getSpaceAfter() > 0) {
            lc.setSpaceAfter(layoutContext.getSpaceAfter());
        }
        BlockContainerPosition bcpos = null;
        PositionIterator childPosIter;

        // "unwrap" the NonLeafPositions stored in parentIter
        // and put them in a new list;
        List<Position> positionList = new LinkedList<Position>();
        Position pos;
        Position firstPos = null;
        Position lastPos = null;
        while (parentIter.hasNext()) {
            pos = parentIter.next();
            if (pos.getIndex() >= 0) {
                if (firstPos == null) {
                    firstPos = pos;
                }
                lastPos = pos;
            }
            Position innerPosition = pos;
            if (pos instanceof NonLeafPosition) {
                innerPosition = pos.getPosition();
            }
            if (pos instanceof BlockContainerPosition) {
                if (bcpos != null) {
                    throw new IllegalStateException("Only one BlockContainerPosition allowed");
                }
                bcpos = (BlockContainerPosition)pos;
                //Add child areas inside the reference area
                //bcpos.getBreaker().addContainedAreas();
            } else if (innerPosition == null) {
                //ignore (probably a Position for a simple penalty between blocks)
            } else if (innerPosition.getLM() == this
                    && !(innerPosition instanceof MappingPosition)) {
                // pos was created by this BlockLM and was inside a penalty
                // allowing or forbidding a page break
                // nothing to do
            } else {
                // innerPosition was created by another LM
                positionList.add(innerPosition);
                lastLM = innerPosition.getLM();
            }
        }

        addId();

        registerMarkers(true, isFirst(firstPos), isLast(lastPos));

        if (bcpos == null) {
            // the Positions in positionList were inside the elements
            // created by the LineLM
            childPosIter = new PositionIterator(positionList.listIterator());

            while ((childLM = childPosIter.getNextChildLM()) != null) {
                // set last area flag
                lc.setFlags(LayoutContext.LAST_AREA,
                        (layoutContext.isLastArea() && childLM == lastLM));
                lc.setStackLimitBP(layoutContext.getStackLimitBP());
                // Add the line areas to Area
                childLM.addAreas(childPosIter, lc);
            }
        } else {
            //Add child areas inside the reference area
            bcpos.getBreaker().addContainedAreas(layoutContext);
        }

        registerMarkers(false, isFirst(firstPos), isLast(lastPos));

        TraitSetter.addSpaceBeforeAfter(viewportBlockArea, layoutContext.getSpaceAdjust(),
                effSpaceBefore, effSpaceAfter);
        flush();

        recordRegionShape();

        viewportBlockArea = null;
        referenceArea = null;
        resetSpaces();

        notifyEndOfLayout();
    }

    /**
     * Get the parent area for children of this block container.
     * This returns the current block container area
     * and creates it if required.
     *
     * {@inheritDoc}
     */
    @Override
    public Area getParentArea(Area childArea) {
        if (referenceArea == null) {
            boolean switchedProgressionDirection = blockProgressionDirectionChanges();
            boolean allowBPDUpdate = autoHeight && !switchedProgressionDirection;
            int level = getBlockContainerFO().getBidiLevel();

            viewportBlockArea = new BlockViewport(allowBPDUpdate);
            viewportBlockArea.setChangeBarList(getChangeBarList());
            viewportBlockArea.addTrait(Trait.IS_VIEWPORT_AREA, Boolean.TRUE);
            if (level >= 0) {
                viewportBlockArea.setBidiLevel(level);
            }
            viewportBlockArea.setIPD(getContentAreaIPD());
            if (allowBPDUpdate) {
                viewportBlockArea.setBPD(0);
            } else {
                viewportBlockArea.setBPD(this.vpContentBPD);
            }
            transferForeignAttributes(viewportBlockArea);

            TraitSetter.setProducerID(viewportBlockArea, getBlockContainerFO().getId());
            TraitSetter.setLayer(viewportBlockArea, getBlockContainerFO().getLayer());
            TraitSetter.addBorders(viewportBlockArea,
                    getBlockContainerFO().getCommonBorderPaddingBackground(),
                    discardBorderBefore, discardBorderAfter, false, false, this);
            TraitSetter.addPadding(viewportBlockArea,
                    getBlockContainerFO().getCommonBorderPaddingBackground(),
                    discardPaddingBefore, discardPaddingAfter, false, false, this);
            TraitSetter.addMargins(viewportBlockArea,
                    getBlockContainerFO().getCommonBorderPaddingBackground(),
                    startIndent, endIndent,
                    this);

            viewportBlockArea.setCTM(absoluteCTM);
            viewportBlockArea.setClip(needClip());

            if (abProps.absolutePosition == EN_ABSOLUTE
                    || abProps.absolutePosition == EN_FIXED) {
                Point offset = getAbsOffset();
                viewportBlockArea.setXOffset(offset.x - intrusionLeftOut());
                viewportBlockArea.setYOffset(offset.y + topSpaceGivenBack() - wrapContextShift());
            } else {
                //nop
            }

            referenceArea = new Block();
            referenceArea.setChangeBarList(getChangeBarList());
            referenceArea.addTrait(Trait.IS_REFERENCE_AREA, Boolean.TRUE);
            if (level >= 0) {
                referenceArea.setBidiLevel(level);
            }
            TraitSetter.setProducerID(referenceArea, getBlockContainerFO().getId());

            if (abProps.absolutePosition == EN_ABSOLUTE) {
                viewportBlockArea.setPositioning(Block.ABSOLUTE);
            } else if (abProps.absolutePosition == EN_FIXED) {
                viewportBlockArea.setPositioning(Block.FIXED);
            }
            Obstacle settled = settledDrawing();
            if (settled != null) {
                // hook anchored-drawing-band (fop/CR-050): a word processor's drawing is drawn where its band was
                // settled on this page, whatever its holder's place now, as Word places it once: the band moved the
                // holder's paragraph below it, and an absolute viewport would follow the holder
                viewportBlockArea.setXOffset(settled.getSettledX());
                viewportBlockArea.setYOffset(settled.getSettledY());
                viewportBlockArea.setPositioning(Block.FIXED);
            } else {
                int[] origin = paragraphOrigin();
                if (origin != null) {
                    // fop/CR-101 (F3): a box with no band of its own, in a paragraph whose drawing was settled on this
                    // page, is drawn from where the paragraph lay then, as Word places it: its holder has since gone
                    // with the paragraph's lines, across into the band's widest segment or below a clearing band
                    Point offset = getAbsOffset();
                    boolean fromColumn = getBlockContainerFO().isXFromColumn();
                    viewportBlockArea.setXOffset(origin[0] + (fromColumn ? 0 : origin[2]) + offset.x);
                    viewportBlockArea.setYOffset(origin[1] + offset.y + topSpaceGivenBack());
                    viewportBlockArea.setPositioning(Block.FIXED);
                }
            }

            // Set up dimensions
            // Must get dimensions from parent area
            /*Area parentArea =*/ parentLayoutManager.getParentArea(referenceArea);
            //int referenceIPD = parentArea.getIPD();
            referenceArea.setIPD(relDims.ipd);
            // Get reference IPD from parentArea
            setCurrentArea(viewportBlockArea); // ??? for generic operations
        }
        return referenceArea;
    }

    /**
     * Hook box-x-from-column (fop/CR-038): the flow moves a block set beside a side float by the float's start
     * intrusion, and a container positioned inside it with the block. Where its left is measured from the column
     * that move is taken back. A word processor keeps a box measured from the margin or the page where it is, beside
     * a float, and from compatibility mode 15 one measured from the text too (Word's vml-box-float-edge).
     *
     * @return what the block holding this container is moved by, 0 where its left follows the block
     */
    private int intrusionLeftOut() {
        // an obstacle (fox:wrap) is measured from the column too: its room is registered so, and the band's lines
        // are laid beside it there, so it must be drawn there (fop/CR-024 phase B: corpus 719's figures in
        // consecutive paragraphs, each anchored in the band of the one before, drawn 301pt right of the room)
        boolean fromColumn = getBlockContainerFO().isXFromColumn()
                || getBlockContainerFO().getWrap() != EN_NONE;
        return abProps.absolutePosition == EN_ABSOLUTE && fromColumn && handlingFloat()
                ? getPSLM().getStartIntrusionAdjustment() : 0;
    }

    /**
     * Hook box-top-space (fop/CR-038): a word processor hangs a text-relative box from its paragraph's top, above
     * the paragraph's space-before, and that holds where the space is dropped because the paragraph opens a page.
     * The writer steps back over the space statically in top; the part the page dropped is given back here. Only in
     * a block that opens the column: further down, the space above a block may be another block's, the block
     * recording none of it, and nothing is dropped.
     *
     * @return the length to add to top, 0 where the space stands or none is named
     */
    private int topSpaceGivenBack() {
        if (abProps.absolutePosition != EN_ABSOLUTE) {
            return 0;
        }
        int named = getBlockContainerFO().getTopSpace().getValue(this);
        if (named <= 0) {
            return 0;
        }
        int kept = 0;
        for (LayoutManager lm = getParent(); lm != null; lm = lm.getParent()) {
            if (lm instanceof FlowLayoutManager) {
                return holdsContent(getCurrentPV().getCurrentFlow()) ? 0 : named - Math.min(named, kept);
            }
            if (lm instanceof BlockContainerLayoutManager) {
                if (((BlockContainerLayoutManager) lm).abProps.absolutePosition != EN_AUTO) {
                    return 0;
                }
            } else if (!(lm instanceof BlockLayoutManager)) {
                return 0;
            }
            if (holdsContent(lm.getParentArea(null))) {
                return 0;
            }
            MinOptMax space = ((SpacedBorderedPaddedBlockLayoutManager) lm).effSpaceBefore;
            kept += space == null ? 0 : space.getOpt();
        }
        return 0;
    }

    /** Whether an area has a child with height so far, a side float, which lies beside the flow, apart. */
    private static boolean holdsContent(Area area) {
        if (area instanceof BlockParent && ((BlockParent) area).getChildAreas() != null) {
            for (Object child : ((BlockParent) area).getChildAreas()) {
                if (!(child instanceof SideFloat) && ((Area) child).getAllocBPD() > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Add the child to the block container.
     *
     * {@inheritDoc}
     */
    @Override
    public void addChildArea(Area childArea) {
        if (referenceArea != null) {
            referenceArea.addBlock((Block) childArea);
        }
    }

    /**
     * Force current area to be added to parent area.
     * {@inheritDoc}
     */
    @Override
    protected void flush() {
        viewportBlockArea.addBlock(referenceArea, autoHeight);

        TraitSetter.addBackground(viewportBlockArea,
                getBlockContainerFO().getCommonBorderPaddingBackground(),
                this);

        super.flush();
    }

    /** {@inheritDoc} */
    @Override
    public int negotiateBPDAdjustment(int adj, KnuthElement lastElement) {
        // TODO Auto-generated method stub
        return 0;
    }

    /** {@inheritDoc} */
    @Override
    public void discardSpace(KnuthGlue spaceGlue) {
        // TODO Auto-generated method stub
    }

    /** {@inheritDoc} */
    @Override
    public KeepProperty getKeepTogetherProperty() {
        return getBlockContainerFO().getKeepTogether();
    }

    /** {@inheritDoc} */
    @Override
    public KeepProperty getKeepWithPreviousProperty() {
        return getBlockContainerFO().getKeepWithPrevious();
    }

    /** {@inheritDoc} */
    @Override
    public KeepProperty getKeepWithNextProperty() {
        return getBlockContainerFO().getKeepWithNext();
    }

    /**
     * @return the BlockContainer node
     */
    protected BlockContainer getBlockContainerFO() {
        return (BlockContainer) fobj;
    }

    // --------- Property Resolution related functions --------- //

    /** {@inheritDoc} */
    @Override
    public boolean getGeneratesReferenceArea() {
        return true;
    }

    /** {@inheritDoc} */
    @Override
    public boolean getGeneratesBlockArea() {
        return true;
    }

    /** {@inheritDoc} */
    public boolean handleOverflow(int milliPoints) {
        if (milliPoints > this.horizontalOverflow) {
            this.horizontalOverflow = milliPoints;
        }
        return true;
    }

}


