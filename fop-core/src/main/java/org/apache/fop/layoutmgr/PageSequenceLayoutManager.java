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
 * Apache FOP 2.11: hook page-number-restart, a following page-sequence continues from the number the last page
 * prints (fop/CR-017.2); and hook measured-region-extents, a master's header and footer measured from the
 * page-sequence's static content (fop/CR-018); and hook obstacles-in-the-line, the page-sequence's obstacle
 * registry and the geometry of a part's column in its page (fop/CR-024 phase A); and the space-before a block keeps
 * at a float's start edge passed to the page breaker (fop/CR-023 §11); and the length of the footnotes before a float's
 * page relayed to the page breaker (fop/CR-040); and the free segments of a band with text on both sides of an
 * obstacle, published with the intrusions, and whether the lines are narrowed by an obstacle (fop/CR-024 phase B);
 * and hook region-wrapped-shapes, a measured region's wrapped shapes placed and their bands moving the body's edge
 * (fop/CR-048). And hook page-overlays, a page's docx4j-overlay static content laid out on the page as it is finished
 * (fop/CR-082); and a row taken off the page's set (fop/CR-084). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.fop.area.Area;
import org.apache.fop.area.AreaTreeHandler;
import org.apache.fop.area.AreaTreeModel;
import org.apache.fop.area.Block;
import org.apache.fop.area.BodyRegion;
import org.apache.fop.area.LineArea;
import org.apache.fop.area.MeasuredExtents;
import org.apache.fop.area.PageViewport;
import org.apache.fop.area.RegionReference;
import org.apache.fop.area.RegionViewport;
import org.apache.fop.complexscripts.bidi.BidiResolver;
import org.apache.fop.fo.Constants;
import org.apache.fop.fo.pagination.PageSequence;
import org.apache.fop.fo.pagination.PageSequenceMaster;
import org.apache.fop.fo.pagination.Region;
import org.apache.fop.fo.pagination.RegionBody;
import org.apache.fop.fo.pagination.SideRegion;
import org.apache.fop.fo.pagination.SimplePageMaster;
import org.apache.fop.fo.pagination.StaticContent;
import org.apache.fop.layoutmgr.inline.ContentLayoutManager;
import org.apache.fop.traits.MinOptMax;

/**
 * LayoutManager for a PageSequence.  This class is instantiated by
 * area.AreaTreeHandler for each fo:page-sequence found in the
 * input document.
 */
public class PageSequenceLayoutManager extends AbstractPageSequenceLayoutManager {

    private static Log log = LogFactory.getLog(PageSequenceLayoutManager.class);

    private PageProvider pageProvider;

    private PageBreaker pageBreaker;

    /** Footnotes coming from repeated table headers, to be added before any other footnote. */
    private List<List<KnuthElement>> tableHeaderFootnotes;

    /** Footnotes coming from repeated table footers, to be added after any other footnote. */
    private List<List<KnuthElement>> tableFooterFootnotes;

    private int startIntrusionAdjustment;
    /**
     * The free segments of the band the lines being read lie in, where an obstacle lets them run on both sides
     * (fop/CR-024 phase B): set by the page breaker after the intrusions, and dropped whenever they change.
     */
    private int[] bandSegments;

    private int endIntrusionAdjustment;

    /** hook obstacles-in-the-line (fop/CR-024): the obstacles registered by this page-sequence's layout managers */
    private final ObstacleRegistry obstacleRegistry = new ObstacleRegistry();

    /**
     * Constructor
     *
     * @param ath the area tree handler object
     * @param pseq fo:page-sequence to process
     */
    public PageSequenceLayoutManager(AreaTreeHandler ath, PageSequence pseq) {
        super(ath, pseq);
        this.pageProvider = new PageProvider(ath, pseq);
        this.pageProvider.setRegionMeasurer(new PageProvider.RegionMeasurer() {
            public MeasuredExtents measure(SimplePageMaster spm, int pageNumber, String pageNumberString,
                    boolean blank) {
                return measureRegions(spm, pageNumber, pageNumberString, blank);
            }
        });
    }

    /** Hook region-wrapped-shapes (fop/CR-048): set while a region is measured. */
    private RegionShapes regionShapes;

    /**
     * Hook measured-region-extents (fop/CR-018): measures a master's region-before and region-after, where they
     * carry fox:extent="measured", by laying out the page-sequence's static content for each into a scratch block
     * of the region's width. The layout runs on a page of the master made with its stated extents, made the
     * current page for the measurement, with no id, reference or marker registered (the measuring mode) and no
     * event reported; the page that was current, or none, is restored afterwards.
     */
    private MeasuredExtents measureRegions(SimplePageMaster spm, int pageNumber, String pageNumberString,
            boolean blank) {
        MeasuredExtents extents = new MeasuredExtents();
        if (spm.getReferenceOrientation() != 0
                || (spm.getWritingMode().getEnumValue() != Constants.EN_LR_TB
                    && spm.getWritingMode().getEnumValue() != Constants.EN_RL_TB)) {
            BlockLevelEventProducer.Provider.get(getPageSequence().getUserAgent().getEventBroadcaster())
                    .measuredExtentUnsupported(spm, spm.getMasterName(), spm.getLocator());
            return extents;
        }
        Page measuringPage = new Page(spm, pageNumber, pageNumberString, blank, false, false);
        Page previousPage = curPage;
        boolean previouslyMeasuring = measuring;
        boolean previouslyMuted = getPageSequence().getUserAgent().setEventsMuted(true);
        try {
            curPage = measuringPage;
            measuring = true;
            measureRegion(spm, Constants.FO_REGION_BEFORE, measuringPage, extents);
            measureRegion(spm, Constants.FO_REGION_AFTER, measuringPage, extents);
        } finally {
            curPage = previousPage;
            measuring = previouslyMeasuring;
            getPageSequence().getUserAgent().setEventsMuted(previouslyMuted);
        }
        if (log.isDebugEnabled()) {
            log.debug("measured master " + spm.getMasterName() + ": " + extents);
        }
        return extents;
    }

    private void measureRegion(SimplePageMaster spm, int regionId, Page measuringPage, MeasuredExtents extents) {
        Region region = spm.getRegion(regionId);
        if (!MeasuredExtents.isRequested(region) || region.getReferenceOrientation() != 0) {
            return;
        }
        StaticContent content = getPageSequence().getStaticContent(region.getRegionName());
        if (content == null) {
            return;
        }
        RegionReference reference = measuringPage.getPageViewport().getRegionReference(regionId);
        Block block = new Block();
        block.setIPD(reference.getIPD());
        StaticContentLayoutManager lm = getLayoutManagerMaker().makeStaticContentLayoutManager(this, content, block);
        RegionShapes shapes = new RegionShapes();
        RegionShapes previousShapes = regionShapes;
        regionShapes = shapes;
        try {
            lm.doLayout();
        } finally {
            regionShapes = previousShapes;
        }
        int extent = block.getBPD() + reference.getBorderAndPaddingWidthBefore()
                + reference.getBorderAndPaddingWidthAfter();
        extents.setExtent(regionId, extent);
        if (!shapes.isEmpty() && block.getChildAreas() != null) {
            addBands(regionId, measuringPage, reference, block, shapes, extent, extents);
        }
    }

    /**
     * Hook region-wrapped-shapes (fop/CR-048): the bands of a measured region's wrapped shapes, as the renderer
     * places them, recorded on the extents. Each is measured from the region's anchored edge, region-before's top or
     * region-after's foot, which the extent doesn't move; region-after's top, from which its stacked content and
     * absolute containers are placed, is its foot less the extent. A band is grown by the container's distances. A
     * square one that leaves room beside it in the body is not counted: Word runs the body's lines beside a narrow
     * box (round cr086-phase4b), which a region's extent can't give.
     */
    private void addBands(int regionId, Page measuringPage, RegionReference reference, Block block,
            RegionShapes shapes, int extent, MeasuredExtents extents) {
        org.apache.fop.area.Page page = measuringPage.getPageViewport().getPage();
        RegionViewport regionViewport = page.getRegionViewport(regionId);
        RegionViewport bodyViewport = page.getRegionViewport(Constants.FO_REGION_BODY);
        if (regionViewport == null || bodyViewport == null) {
            return;
        }
        Rectangle2D region = regionViewport.getViewArea();
        Rectangle2D body = bodyViewport.getViewArea();
        boolean before = (regionId == Constants.FO_REGION_BEFORE);
        int anchoredEdge = (int) Math.round(before ? region.getY() : region.getMaxY());
        int regionTop = before ? anchoredEdge : anchoredEdge - extent;
        int regionLeft = (int) Math.round(region.getX());
        for (RegionShapes.Placed placed : shapes.place(block.getChildAreas(),
                reference.getBorderAndPaddingWidthBefore(), reference.getBorderAndPaddingWidthStart())) {
            RegionShapes.Shape shape = placed.getShape();
            int[] distances = shape.getDistances();
            int x = shape.isFixed() ? placed.getX() : regionLeft + placed.getX();
            int y = shape.isFixed() ? placed.getY() : regionTop + placed.getY();
            int top = y - distances[0];
            int foot = y + shape.getHeight() + distances[1];
            if (shape.getWrap() == Constants.EN_SQUARE && hasRoomBeside(shape.getSides(), x - distances[2],
                    x + placed.getWidth() + distances[3], body)) {
                continue;
            }
            if (before) {
                extents.addBand(regionId, top - anchoredEdge, foot - anchoredEdge);
            } else {
                extents.addBand(regionId, anchoredEdge - foot, anchoredEdge - top);
            }
        }
    }

    /**
     * Hook region-wrapped-shapes (fop/CR-048): whether a square band leaves the body room for its lines beside it,
     * as CR-024 measures room: a segment of {@link Obstacle#MIN_SEGMENT} on either side where text runs on both
     * sides, {@link Obstacle#MIN_ROOM} on the side the text keeps to.
     */
    private static boolean hasRoomBeside(int sides, int left, int right, Rectangle2D body) {
        int roomLeft = (int) Math.round(left - body.getX());
        int roomRight = (int) Math.round(body.getMaxX() - right);
        switch (sides) {
        case Constants.EN_LEFT:
            return roomLeft >= Obstacle.MIN_ROOM;
        case Constants.EN_RIGHT:
            return roomRight >= Obstacle.MIN_ROOM;
        case Constants.EN_LARGEST:
            return Math.max(roomLeft, roomRight) >= Obstacle.MIN_ROOM;
        default:
            return Math.max(roomLeft, roomRight) >= Obstacle.MIN_SEGMENT;
        }
    }

    /**
     * Hook region-wrapped-shapes (fop/CR-048): the record of a measured region's wrapped shapes, set only while
     * its static content is laid out to be measured.
     * @return the record, or null
     */
    RegionShapes getRegionShapes() {
        return regionShapes;
    }

    /** @return the PageProvider applicable to this page-sequence. */
    public PageProvider getPageProvider() {
        return this.pageProvider;
    }

    /**
     * @return the PageSequence being managed by this layout manager
     */
    protected PageSequence getPageSequence() {
        return (PageSequence)pageSeq;
    }

    /**
     * Provides access to this object
     * @return this PageSequenceLayoutManager instance
     */
    public PageSequenceLayoutManager getPSLM() {
        return this;
    }

    public FlowLayoutManager getFlowLayoutManager() {
        if (pageBreaker == null) {
            throw new IllegalStateException("This method can be called only during layout");
        }
        return pageBreaker.getCurrentChildLM();
    }

    /** {@inheritDoc} */
    public void activateLayout() {
        initialize();

        // perform step 5.8 of refinement process (Unicode BIDI Processing)
        if (areaTreeHandler.isComplexScriptFeaturesEnabled()) {
            BidiResolver.resolveInlineDirectionality(getPageSequence());
        }

        LineArea title = null;
        if (getPageSequence().getTitleFO() != null) {
            try {
                ContentLayoutManager clm = getLayoutManagerMaker()
                    .makeContentLayoutManager(this, getPageSequence().getTitleFO());
                Area parentArea = clm.getParentArea(null);
                assert (parentArea instanceof LineArea);
                title = (LineArea) parentArea;
            } catch (IllegalStateException e) {
                // empty title; do nothing
            }
        }

        AreaTreeModel areaTreeModel = areaTreeHandler.getAreaTreeModel();
        org.apache.fop.area.PageSequence pageSequenceAreaObject
                = new org.apache.fop.area.PageSequence(title);
        transferExtensions(pageSequenceAreaObject);
        pageSequenceAreaObject.setLocale(getPageSequence().getLocale());
        areaTreeModel.startPageSequence(pageSequenceAreaObject);
        if (log.isDebugEnabled()) {
            log.debug("Starting layout");
        }

        boolean finished = false;
        while (!finished) {
            initialize();
            curPage = makeNewPage(false);

            pageBreaker = new PageBreaker(this);
            int flowBPD = getCurrentPV().getBodyRegion().getRemainingBPD();
            finished = pageBreaker.doLayout(flowBPD);
            pageProvider.skipPagePositionOnly = true;
        }

        finishPage();
    }

    public void initialize() {
        super.initialize();
        pageProvider.initialize();
    }

    /** {@inheritDoc} */
    public void finishPageSequence() {
        if (pageSeq.hasId()) {
            idTracker.signalIDProcessed(pageSeq.getId());
        }
        // hook page-overlays (fop/CR-082): an overlay that named no page of this sequence
        for (java.util.Map.Entry<String, org.apache.fop.fo.FONode> e : getPageSequence().getFlowMap().entrySet()) {
            if (org.apache.fop.fo.pagination.PageSequence.isOverlayFlowName(e.getKey())
                    && !overlaysPlaced.contains(e.getKey())) {
                BlockLevelEventProducer.Provider.get(pageSeq.getUserAgent().getEventBroadcaster())
                        .overlayNotPlaced(this, e.getKey(), e.getValue().getLocator());
            }
        }
        // hook page-number-restart: a following sequence continues from the number the last page prints
        pageSeq.getRoot().notifyPageSequenceFinished(pageProvider.getPrintedPageNumber(currentPageNum),
                (currentPageNum - startPageNum) + 1);
        areaTreeHandler.notifyPageSequenceFinished(pageSeq,
                (currentPageNum - startPageNum) + 1);
        getPageSequence().releasePageSequence();

        // If this sequence has a page sequence master so we must reset
        // it in preparation for the next sequence
        String masterReference = getPageSequence().getMasterReference();
        PageSequenceMaster pageSeqMaster
            = pageSeq.getRoot().getLayoutMasterSet().getPageSequenceMaster(masterReference);
        if (pageSeqMaster != null) {
            pageSeqMaster.reset();
        }

        if (log.isDebugEnabled()) {
            log.debug("Ending layout");
        }
    }

    /** {@inheritDoc} */
    protected Page createPage(int pageNumber, boolean isBlank) {
        return pageProvider.getPage(isBlank,
                pageNumber, PageProvider.RELTO_PAGE_SEQUENCE);
    }

    @Override
    protected Page makeNewPage(boolean isBlank) {
        return makeNewPage(isBlank, false);
    }

    protected Page makeNewPage(boolean isBlank, boolean emptyContent) {
        Page newPage = super.makeNewPage(isBlank);

        // Empty pages (pages that have been generated from a SPM that has an un-mapped flow name)
        // cannot layout areas from the main flow.  Blank pages can be created from empty pages.
        if (!isBlank && !emptyContent) {
            int i = 0;
            while (!flowNameEquals(newPage, i > 0)) {
                newPage = super.makeNewPage(isBlank);
                i++;
            }
        }

        return newPage;
    }

    private boolean flowNameEquals(Page newPage, boolean strict) {
        String psName = getPageSequence().getMainFlow().getFlowName();
        Region body = newPage.getSimplePageMaster().getRegion(FO_REGION_BODY);
        String name = body.getRegionName();
        if (strict && !name.equals(psName) && !name.equals(((RegionBody)body).getDefaultRegionName())
                && getPageSequence().hasPagePositionLast()) {
            throw new RuntimeException(
                    "The flow-name \"" + name + "\" could not be mapped to a region-name in the layout-master-set");
        }
        return psName.equals(name);
    }

    private void layoutSideRegion(int regionID) {
        SideRegion reg = (SideRegion)curPage.getSimplePageMaster().getRegion(regionID);
        if (reg == null) {
            return;
        }
        StaticContent sc = getPageSequence().getStaticContent(reg.getRegionName());
        if (sc == null) {
            return;
        }

        StaticContentLayoutManager lm = getLayoutManagerMaker()
                                            .makeStaticContentLayoutManager(
                                                this, sc, reg);
        lm.doLayout();
    }

    /** {@inheritDoc} */
    protected void finishPage() {
        // Layout side regions
        layoutSideRegion(FO_REGION_BEFORE);
        layoutSideRegion(FO_REGION_AFTER);
        layoutSideRegion(FO_REGION_START);
        layoutSideRegion(FO_REGION_END);
        layoutOverlay();

        super.finishPage();
    }

    /** Hook page-overlays (fop/CR-082): the overlays laid out in this page-sequence, by flow-name. */
    private final java.util.Set<String> overlaysPlaced = new java.util.HashSet<String>();
    /** Whether a page's overlay is being laid out. */
    private boolean layingOutOverlay;

    /**
     * Hook page-overlays (fop/CR-082): whether a page's overlay is being laid out, where a wrapped container is drawn
     * but moves no line.
     * @return true while an overlay is laid out
     */
    boolean isLayingOutOverlay() {
        return layingOutOverlay;
    }

    /**
     * Hook page-overlays (fop/CR-082): the page's {@code docx4j-overlay-<page index>} static content, laid out into a
     * block of the page's width at its origin, as a header is laid out to be measured (fop/CR-018), and set on the
     * page, whose renderer draws it after the regions. The page's index is the one the area tree model will give it.
     */
    private void layoutOverlay() {
        String name = org.apache.fop.fo.pagination.PageSequence.OVERLAY_FLOW_PREFIX
                + areaTreeHandler.getAreaTreeModel().getNextPageIndex();
        StaticContent content = getPageSequence().getStaticContent(name);
        if (content == null) {
            return;
        }
        Block block = new Block();
        block.setIPD(curPage.getPageViewport().getViewArea().width);
        StaticContentLayoutManager lm = getLayoutManagerMaker().makeStaticContentLayoutManager(this, content, block);
        layingOutOverlay = true;
        try {
            lm.doLayout();
        } finally {
            layingOutOverlay = false;
        }
        curPage.getPageViewport().getPage().setOverlay(block);
        overlaysPlaced.add(name);
    }

    /**
     * The last page number of the sequence may be incremented, as determined by the
     *  force-page-count formatting property semantics
     * @param lastPageNum number of sequence
     * @return the forced last page number of sequence
     */
    protected int getForcedLastPageNum(final int lastPageNum) {
        int forcedLastPageNum = lastPageNum;
        int relativeLastPage = lastPageNum - startPageNum + 1;
        if (getPageSequence().getForcePageCount() ==  Constants.EN_EVEN) {
            if (relativeLastPage % 2 != 0) {
                forcedLastPageNum++;
            }
        } else if (getPageSequence().getForcePageCount() ==  Constants.EN_ODD) {
            if (relativeLastPage % 2 == 0) {
                forcedLastPageNum++;
            }
        } else if (getPageSequence().getForcePageCount() ==  Constants.EN_END_ON_EVEN) {
            if (lastPageNum % 2 != 0) {
                forcedLastPageNum++;
            }
        } else if (getPageSequence().getForcePageCount() ==  Constants.EN_END_ON_ODD) {
            if (lastPageNum % 2 == 0) {
                forcedLastPageNum++;
            }
        } else if ((lastPageNum - startPageNum + 1) % 4 != 0
                && getPageSequence().getForcePageCount() ==  Constants.EN_DOUBLY_EVEN) {
            forcedLastPageNum += 4 - (lastPageNum - startPageNum + 1) % 4;
        } else if (lastPageNum % 4 != 0
                && getPageSequence().getForcePageCount() ==  Constants.EN_END_ON_DOUBLY_EVEN) {
            forcedLastPageNum += 4 - lastPageNum % 4;
        } else if ((lastPageNum - startPageNum + 1) % 4 != 3
                && getPageSequence().getForcePageCount() ==  Constants.EN_DOUBLY_ODD) {
            forcedLastPageNum += 4 - (lastPageNum - startPageNum + 2) % 4;
        } else if (lastPageNum % 4 != 3
                && getPageSequence().getForcePageCount() ==  Constants.EN_END_ON_DOUBLY_ODD) {
            forcedLastPageNum += 4 - (lastPageNum + 1) % 4;
        }
        return forcedLastPageNum;
    }

    /**
     * Indicates whether the column/page at the given index is on the first page of this page sequence.
     *
     * @return {@code true} if the given part is on the first page of the sequence
     */
    boolean isOnFirstPage(int partIndex) {
        return pageProvider.isOnFirstPage(partIndex);
    }

    protected int getLastPageNumber() {
        return pageProvider.getLastPageIndex();
    }

    protected int getWidthOfCurrentPage() {
        if (curPage != null) {
            return (int) curPage.getPageViewport().getViewArea().getWidth();
        }
        return 0;
    }
    /**
     * Registers the given footnotes so that they can be added to the current page, before any other footnote.
     *
     * @param headerFootnotes footnotes coming from a repeated table header
     */
    public void addTableHeaderFootnotes(List<List<KnuthElement>> headerFootnotes) {
        if (tableHeaderFootnotes == null) {
            tableHeaderFootnotes = new ArrayList<List<KnuthElement>>();
        }
        tableHeaderFootnotes.addAll(headerFootnotes);
    }

    public List<List<KnuthElement>> getTableHeaderFootnotes() {
        return getTableFootnotes(tableHeaderFootnotes);
    }

    /**
     * Registers the given footnotes so that they can be added to the current page, after any other footnote.
     *
     * @param footerFootnotes footnotes coming from a repeated table footer
     */
    public void addTableFooterFootnotes(List<List<KnuthElement>> footerFootnotes) {
        if (tableFooterFootnotes == null) {
            tableFooterFootnotes = new ArrayList<List<KnuthElement>>();
        }
        tableFooterFootnotes.addAll(footerFootnotes);
    }

    public List<List<KnuthElement>> getTableFooterFootnotes() {
        return getTableFootnotes(tableFooterFootnotes);
    }

    private List<List<KnuthElement>> getTableFootnotes(List<List<KnuthElement>> tableFootnotes) {
        if (tableFootnotes == null) {
            List<List<KnuthElement>> emptyList = Collections.emptyList();
            return emptyList;
        } else {
            return tableFootnotes;
        }
    }

    /**
     * Clears the footnotes coming from repeated table headers/footers, in order to start
     * afresh for a new page.
     */
    public void clearTableHeadingFootnotes() {
        if (tableHeaderFootnotes != null) {
            tableHeaderFootnotes.clear();
        }
        if (tableFooterFootnotes != null) {
            tableFooterFootnotes.clear();
        }
    }

    public void setStartIntrusionAdjustment(int sia) {
        startIntrusionAdjustment = sia;
        bandSegments = null;
    }

    public void setEndIntrusionAdjustment(int eia) {
        endIntrusionAdjustment = eia;
        bandSegments = null;
    }

    /** @param segments the band's free segments, pairs of edges in the column, or null (fop/CR-024 phase B) */
    void setBandSegments(int[] segments) {
        bandSegments = segments;
    }

    /**
     * @return the free segments of the band the lines being read lie in, as pairs of start and end edges in the
     * column, in order, two or more; or null where the lines are one piece (fop/CR-024 phase B). The intrusions
     * are then the widest segment's, the room of whatever is no line.
     */
    public int[] getBandSegments() {
        return bandSegments == null ? null : bandSegments.clone();
    }

    public int getStartIntrusionAdjustment() {
        return startIntrusionAdjustment;
    }

    public int getEndIntrusionAdjustment() {
        return endIntrusionAdjustment;
    }

    public void recordEndOfFloat(int fHeight) {
        pageBreaker.handleEndOfFloat(fHeight);
    }

    public boolean handlingEndOfFloat() {
        return pageBreaker.handlingEndOfFloat();
    }

    public int getOffsetDueToFloat() {
        return pageBreaker.getOffsetDueToFloat();
    }

    /**
     * Tells the page breaker the space-before a block read again after a float's edge keeps (fop/CR-023 §11).
     * @param space the space, drawn with the block and held by no element of the list read again
     */
    public void setKeptSpaceBefore(int space) {
        pageBreaker.setKeptSpaceBefore(space);
    }

    /** @return the height a list beside a float starts at, its first block's kept space (fop/CR-023 §11) */
    public int getListStartAtFloatEdge() {
        return pageBreaker.getListStartAtFloatEdge();
    }

    public void recordStartOfFloat(int fHeight, int fYOffset) {
        recordStartOfFloat(fHeight, fYOffset, 0, false);
    }

    /**
     * As {@link #recordStartOfFloat(int, int)}, with how far below the flow's height the float was placed and
     * whether its intrusion waits for its top (hook float-offset, fop/CR-023).
     */
    public void recordStartOfFloat(int fHeight, int fYOffset, int fYShift, boolean pending) {
        pageBreaker.handleStartOfFloat(fHeight, fYOffset, fYShift, pending);
    }

    /** @return how far below the flow's height at its insertion the float being handled was placed (fop/CR-023) */
    public int getFloatYShift() {
        return pageBreaker.getFloatYShift();
    }

    /** @return whether a placed float's intrusion still waits for its top (hook float-offset, fop/CR-023) */
    public boolean intrusionPending() {
        return pageBreaker.intrusionPending();
    }

    public boolean handlingStartOfFloat() {
        return pageBreaker.handlingStartOfFloat();
    }

    /**
     * @return whether the float being handled is an obstacle's band (hook obstacles-in-the-line, fop/CR-024 §11.19):
     * the lines beside or below it keep their widows and orphans
     */
    public boolean handlingObstacle() {
        // no page breaker while a static region is laid out (fop/CR-024 phase B)
        return pageBreaker != null && pageBreaker.handlingObstacle();
    }

    /**
     * @return whether the lines are narrowed by an obstacle's band: intrusions in force that are an obstacle's,
     * not a side float's (fop/CR-024 phase B)
     */
    public boolean narrowedByObstacle() {
        return pageBreaker != null && pageBreaker.obstacleIntrusion()
                && getStartIntrusionAdjustment() + getEndIntrusionAdjustment() > 0;
    }

    public int getFloatHeight() {
        return pageBreaker.getFloatHeight();
    }

    public int getFloatYOffset() {
        return pageBreaker.getFloatYOffset();
    }

    public int getCurrentColumnWidth() {
        int flowIPD = getCurrentPV().getCurrentSpan().getColumnWidth();
        flowIPD -= startIntrusionAdjustment + endIntrusionAdjustment;
        return flowIPD;
    }

    /** @return the obstacles registered by this page-sequence's layout managers (hook obstacles-in-the-line) */
    public ObstacleRegistry getObstacleRegistry() {
        return obstacleRegistry;
    }

    /** @return whether a block-container of this page-sequence carries fox:wrap (hook obstacles-in-the-line) */
    public boolean hasObstacles() {
        return getPageSequence().hasObstacles();
    }

    /** @param o an obstacle of the page being filled, in its flow coordinates (fop/CR-024 §11.8) */
    /** @param o a row the page's set no longer holds (fop/CR-084) */
    void removePageObstacle(int[] o) {
        pageBreaker.removePageObstacle(o);
    }

    void addPageObstacle(int[] o) {
        pageBreaker.addPageObstacle(o);
    }

    /** @return the lowest top of an obstacle of the page being filled below the height, or -1 (fop/CR-024 §11.8) */
    int nextObstacleTopAfter(int y) {
        return pageBreaker.nextObstacleTopAfter(y);
    }

    /** A fresh element list begins a new page or column: the page's obstacles are dropped (fop/CR-024 §11.8). */
    void clearPageObstacles() {
        pageBreaker.clearPageObstacles();
    }

    /** @return whether the next event of the float being handled is an obstacle's top (fop/CR-024 §11.8) */
    boolean nextEventIsTop() {
        return pageBreaker.nextEventIsTop();
    }

    /** @param top whether the next event of the float being handled is an obstacle's top (fop/CR-024 §11.8) */
    void setNextEventIsTop(boolean top) {
        pageBreaker.setNextEventIsTop(top);
    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024): where a part's column lies in its page, so that an obstacle given
     * in page coordinates can be set against the lines of the column.
     *
     * @param pageViewport the page the part lies on
     * @param column the part's column on that page, zero-based
     * @param spanAll whether the part spans all columns
     * @return the body's top edge in the page, the column's start edge in the page, and the column's inline size,
     * in millipoints
     */
    public static int[] columnGeometryInPage(PageViewport pageViewport, int column, boolean spanAll) {
        BodyRegion body = pageViewport.getBodyRegion();
        RegionViewport rv = body.getRegionViewport();
        java.awt.geom.Rectangle2D view = rv.getViewArea();
        int bodyTop = (int) view.getY() + rv.getBorderAndPaddingWidthBefore();
        int bodyStart = (int) view.getX() + rv.getBorderAndPaddingWidthStart();
        int bodyIPD = body.getIPD() - rv.getBorderAndPaddingWidthStart() - rv.getBorderAndPaddingWidthEnd();
        if (spanAll || body.getColumnCount() <= 1) {
            return new int[] {bodyTop, bodyStart, bodyIPD};
        }
        int columnStart = 0;
        for (int i = 0; i < column; i++) {
            columnStart += body.getColumnWidth(i) + body.getColumnGap(i);
        }
        return new int[] {bodyTop, bodyStart + columnStart, body.getColumnWidth(column)};
    }

    public void holdFootnotes(List fl, List<Integer> ll, int tfl, int ifl, boolean fp, boolean nf, int fnfi, int fli,
                              int fei, MinOptMax fsl, int pfli, int pfei, int pfb) {
        if (fl != null && fl.size() > 0) {
            pageBreaker.holdFootnotes(fl, ll, tfl, ifl, fp, nf, fnfi, fli, fei, fsl, pfli, pfei, pfb);
        }
    }

    public void retrieveFootnotes(PageBreakingAlgorithm alg) {
        pageBreaker.retrieveFootones(alg);
    }
}
