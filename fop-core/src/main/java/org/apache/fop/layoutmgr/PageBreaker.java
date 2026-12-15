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
 * Apache FOP 2.11: hook page-master-by-content, each page made for the part of the page-sequence that owns it
 * (fop/CR-017); the space between paragraphs at a side float's edge is kept, the edge being no break in the
 * flow (fop/CR-020); the content after an edge forced by clear is laid out at the float's foot (fop/CR-022);
 * hook float-offset, the float placed at its target top (fop/CR-023); and hook column-widths, columns of unequal
 * width balanced before a span="all" block by trial (fop/CR-026 phase B); and hook obstacles-in-the-line, an
 * obstacle taken up at its start edge as a float whose area is already drawn (fop/CR-024 phase A); and the content
 * after an edge read from the block after a Word line's leading, not from the block the leading closes (fop/CR-031);
 * and a float's intrusion ended at a forced page break (fop/CR-031 §11); and a table wider than the room beside an
 * offset float, at the float's start edge, set below the float with nothing beside it (fop/CR-032); and hook
 * float-table-split, a floating table too tall for the page below its anchor drawn in parts page by page with
 * nothing beside them, the anchor's block read again on the page where the table ends (fop/CR-034); and the
 * space-before a block keeps at a float's start edge counted in the list beside the float (fop/CR-023 §11); and an
 * edge before a box that would cross the page's foot taken as a break in the flow (fop/CR-036); and the length of the
 * footnotes before a float's page relayed with the rest of the footnotes (fop/CR-040); and the free segments of a band
 * with text on both sides of an obstacle, its widest the intrusions, published for its lines, and at a foot an
 * anchored band whose holder is unread put off the page, and a band cleared for a first word wider than every
 * segment (fop/CR-024 phase B); and hook anchored-drawing-band, an edge at a list's start, a page's top a drawing's
 * band meets, the list read again from where it began; and a list read again in the page's current span, not the
 * context's (fop/CR-050); and a paragraph any band pushes keeping only its share of the gap (fop/CR-051); and the
 * widths a line manager was laid out at recorded with its restarts, for a column-balancing trial (fop/CR-059); and
 * a block whose next element after an edge carries no position of a child read again from the child its following
 * element names, not from the block itself (fop/CR-067); and the intrusions set back where a start edge clears to a
 * band's foot with nothing beside the lines there (fop/CR-077); and the first block after an edge beside obstacles
 * clearing the bands whose side its clear names, and the list after an end edge at an obstacle's top read from the
 * flow's height where the flow lies below the top (fop/CR-080); and a list begun at a flow child that gave the list
 * before nothing but its break-before counted as begun at the child's start (fop/CR-081); and a row taken off the
 * page's set where its obstacle is taken up again on a later page (fop/CR-084); and a band's foot taken no lower than
 * the body's, so that nothing is beside the lines at the page's foot (fop/CR-094); and an end edge at the start of a
 * list beside a band that fits nothing above the page's foot, the list read again on the next page (fop/CR-098); and
 * a list read again after an edge read on demand, only as far as the page breaker reads it (fop/CR-099); and the
 * obstacles armed in a list that ends at a band's foot kept in the page's set (fop/CR-101). See README.md, "Changes
 * from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.fop.area.Block;
import org.apache.fop.area.BodyRegion;
import org.apache.fop.area.Footnote;
import org.apache.fop.area.PageViewport;
import org.apache.fop.area.Span;
import org.apache.fop.fo.Constants;
import org.apache.fop.fo.FObj;
import org.apache.fop.fo.pagination.Region;
import org.apache.fop.fo.pagination.RegionBody;
import org.apache.fop.fo.pagination.StaticContent;
import org.apache.fop.layoutmgr.BreakingAlgorithm.KnuthNode;
import org.apache.fop.layoutmgr.PageBreakingAlgorithm.PageBreakingLayoutListener;
import org.apache.fop.layoutmgr.inline.LineLayoutManager;
import org.apache.fop.layoutmgr.list.ListItemLayoutManager;
import org.apache.fop.layoutmgr.word.LeadingGlue;
import org.apache.fop.traits.MinOptMax;

/**
 * Handles the breaking of pages in an fo:flow
 */
public class PageBreaker extends AbstractBreaker {

    private boolean firstPart = true;
    private boolean pageBreakHandled;
    private boolean needColumnBalancing;
    /** Hook column-widths (fop/CR-026 phase B): the height the columns of the current page are held to, 0 for none. */
    private int balancingCap;
    private int balancingPage;
    /** How the current list was read (fop/CR-026 phase B). */
    private UnequalColumnBalancer.ListOrigin lastListOrigin;
    /** Whether the current list, read from a flow child, began at that child's start (fop/CR-050). */
    private boolean lastListAtChildStart;
    /**
     * The flow child the last element of the list before that names one belongs to, or null (fop/CR-081): a child
     * other than the one a list begins at gave that list nothing, or only its break-before, whose position the space
     * resolver has unwrapped past the child.
     */
    private LayoutManager lastListLastChild;

    /** fop/CR-099: the system property that turns reading a list again on demand off ({@code false}) */
    static final String ON_DEMAND_PROPERTY = "org.apache.fop.layoutmgr.rereadOnDemand";
    /** fop/CR-099: under an element-list observer the list is read eagerly, unless this property is {@code true} */
    static final String ON_DEMAND_UNDER_OBSERVER_PROPERTY = ON_DEMAND_PROPERTY + ".underObserver";
    /** fop/CR-099: checks, at each pull, that the elements exposed are those the passes give with more collected */
    static final String ON_DEMAND_CHECK_PROPERTY = ON_DEMAND_PROPERTY + ".check";
    /** fop/CR-099: the flow children a list read on demand collects first; each pull then doubles what it holds */
    private static final int FIRST_PULL = 4;
    /** fop/CR-099: the flow children collected by lists read on demand, for the tests */
    static final java.util.concurrent.atomic.AtomicLong ON_DEMAND_CHILDREN
            = new java.util.concurrent.atomic.AtomicLong();

    /** fop/CR-099: the last list read on demand, abandoned when the flow is read again from elsewhere */
    private OnDemandBlockSequence lastOnDemand;
    /** fop/CR-099: whether this page-sequence's lists may be read on demand (the first build's scope), once known */
    private Boolean onDemandPageSequence;
    /** Whether the list being read is read again from a flow child's start, at an edge at its start (fop/CR-050). */
    private boolean listStartRestart;
    /** The part of the space kept below a drawing's band that is the space-after before it (fop/CR-050). */
    private int clearanceGivenBack;
    /** The restarts each line manager has taken, in order, with the widths before each (fop/CR-026 phase B,
     *  fop/CR-059). */
    private final Map<LayoutManager, List<UnequalColumnBalancer.LineRestart>> lineRestarts
            = new IdentityHashMap<LayoutManager, List<UnequalColumnBalancer.LineRestart>>();
    /** The width the list being read is laid out at, -1 before the first (fop/CR-059). */
    private int listIPD = -1;
    private PageProvider pageProvider;
    private Block separatorArea;
    private boolean spanAllActive;
    private boolean layoutRedone;
    private int previousIndex;
    private boolean handlingStartOfFloat;
    private boolean handlingEndOfFloat;
    private int floatHeight;
    private int floatYOffset;
    private int pendingFloatClearance; // fop/CR-022
    /** The space-before the block read again after an edge keeps, held by no element of its list (fop/CR-023 §11). */
    private int keptSpaceBefore;
    /** Whether the content after the edge just taken goes to the next page, the edge being a page break (CR-036). */
    private boolean edgeAtPageFoot;
    /** Whether the height the list beside a float starts at holds the glue after its edge: an end edge's does. */
    private boolean edgeHeightHoldsSpace;
    /**
     * hook obstacles-in-the-line (fop/CR-024 §11.8): the obstacles taken up on the page being filled, in its flow
     * coordinates: top, foot, start intrusion, end intrusion, whether it clears the column (1 or 0). The lines at
     * any height are narrowed by every obstacle whose band holds it, and the foot of one is the start of the rest.
     */
    private final List<int[]> pageObstacles = new ArrayList<int[]>();
    /** Whether the next event of the float being handled is an obstacle's top, not a foot (§11.8). */
    private boolean nextEventIsTop;
    private int floatYShift; // fop/CR-023
    private boolean intrusionPending; // fop/CR-023: the float is placed, its intrusion waits for its top
    private int savedStartIntrusion; // fop/CR-023
    private int savedEndIntrusion; // fop/CR-023
    private int floatTopY; // fop/CR-023: the placed float's top in the page

    private List<ListElement> relayedFootnotesList;
    private List<Integer> relayedLengthList;
    private int relayedTotalFootnotesLength;
    private int relayedInsertedFootnotesLength;
    private boolean relayedFootnotesPending;
    private boolean relayedNewFootnotes;
    private int relayedFirstNewFootnoteIndex;
    private int relayedFootnoteListIndex;
    private int relayedFootnoteElementIndex = -1;
    private MinOptMax relayedFootnoteSeparatorLength;
    private int previousFootnoteListIndex = -2;
    private int previousFootnoteElementIndex = -2;
    /** the footnotes inserted before the relayed footnotes' page began (fop/CR-040) */
    private int relayedPageFootnoteBase;
    private int prevousColumnCount;

    /**
     * The FlowLayoutManager object, which processes
     * the single fo:flow of the fo:page-sequence
     */
    private FlowLayoutManager childFLM;

    private StaticContentLayoutManager footnoteSeparatorLM;

    /**
     * Construct page breaker.
     * @param pslm the page sequence layout manager
     */
    public PageBreaker(PageSequenceLayoutManager pslm) {
        this.pslm = pslm;
        this.pageProvider = pslm.getPageProvider();
        this.childFLM = pslm.getLayoutManagerMaker().makeFlowLayoutManager(
                pslm, pslm.getPageSequence().getMainFlow());
    }

    /** {@inheritDoc} */
    protected void updateLayoutContext(LayoutContext context) {
        int flowIPD = pslm.getCurrentColumnWidth();
        context.setRefIPD(flowIPD);
        // AbstractBreaker calls this once for each list, after recordListOrigin has read the width before
        listIPD = flowIPD;
    }

    /** {@inheritDoc} */
    protected LayoutManager getTopLevelLM() {
        return pslm;
    }

    /** {@inheritDoc} */
    protected PageProvider getPageProvider() {
        return pslm.getPageProvider();
    }

    /**
     * Starts the page breaking process.
     * @param flowBPD the constant available block-progression-dimension (used for every part)
     */
    boolean doLayout(int flowBPD) {
        return doLayout(flowBPD, false);
    }

    /** {@inheritDoc} */
    protected PageBreakingLayoutListener createLayoutListener() {
        return new PageBreakingLayoutListener() {

            public void notifyOverflow(int part, int amount, FObj obj) {
                Page p = pageProvider.getPageFromColumnIndex(part);
                RegionBody body = (RegionBody)p.getSimplePageMaster().getRegion(
                        Region.FO_REGION_BODY);
                BlockLevelEventProducer eventProducer = BlockLevelEventProducer.Provider.get(
                        body.getUserAgent().getEventBroadcaster());

                boolean canRecover = (body.getOverflow() != Constants.EN_ERROR_IF_OVERFLOW);
                boolean needClip = (body.getOverflow() == Constants.EN_HIDDEN
                        || body.getOverflow() == Constants.EN_ERROR_IF_OVERFLOW);
                eventProducer.regionOverflow(this, body.getName(),
                        p.getPageViewport().getPageNumberString(),
                        amount, needClip, canRecover,
                        body.getLocator());
            }

        };
    }

    /** {@inheritDoc} */
    protected int handleSpanChange(LayoutContext childLC, int nextSequenceStartsOn) {
        needColumnBalancing = false;
        if (childLC.getNextSpan() != Constants.NOT_SET) {
            //Next block list will have a different span.
            nextSequenceStartsOn = childLC.getNextSpan();
            needColumnBalancing = childLC.getNextSpan() == Constants.EN_ALL
                    && childLC.getDisableColumnBalancing() == Constants.EN_FALSE;

        }
        if (needColumnBalancing) {
            log.debug(
                    "Column balancing necessary for the next element list!!!");
        }
        return nextSequenceStartsOn;
    }

    /** {@inheritDoc} */
    protected int getNextBlockList(LayoutContext childLC,
            int nextSequenceStartsOn) {
        if (handlingStartOfFloat && !firstPart && startsNewPageOrColumn(nextSequenceStartsOn)) {
            endFloatAtForcedBreak();
        }
        return getNextBlockList(childLC, nextSequenceStartsOn, null, null, null);
    }

    private static boolean startsNewPageOrColumn(int breakClass) {
        return breakClass == Constants.EN_ANY || breakClass == Constants.EN_PAGE || breakClass == Constants.EN_COLUMN
                || breakClass == Constants.EN_ODD_PAGE || breakClass == Constants.EN_EVEN_PAGE;
    }

    /**
     * The list before ended at a forced break with a float's foot, or an obstacle's band, still below it: the float
     * is on the page before, so the list after the break starts at the column's full width, read as a fresh list.
     * Kept on, the intrusion narrowed the next page's lines and the list there was broken as beside the float, its
     * foot measured from where the float began on the page before (two floats of one anchor whose foot lay below
     * the paragraphs before a page break: the next page's text 109pt in from the margin, and with a table that does
     * not fit beside a float sent below it (fop/CR-031 §11), that table's content lost; docx4j's floating-table probe,
     * gate b270).
     */
    private void endFloatAtForcedBreak() {
        handlingStartOfFloat = false;
        handlingEndOfFloat = false;
        intrusionPending = false;
        obstacleFloat = false;
        floatHeight = 0;
        pslm.setStartIntrusionAdjustment(0);
        pslm.setEndIntrusionAdjustment(0);
        childFLM.handleFloatOff();
    }

    /** {@inheritDoc} */
    protected int getNextBlockList(LayoutContext childLC, int nextSequenceStartsOn,
            Position positionAtIPDChange, LayoutManager restartLM, List<ListElement> firstElements) {
        // the flow is read again from here: a list read on demand before can no longer pull (fop/CR-099)
        if (lastOnDemand != null) {
            lastOnDemand.abandon();
            lastOnDemand = null;
        }
        recordListOrigin(positionAtIPDChange, restartLM, firstElements);
        if (positionAtIPDChange != null || firstElements != null) {
            // a list read again from inside the list before is in the span that list was laid in, the page's
            // current one. The context's current span says otherwise once the list before has been read to a span
            // change: a span="all" block read again after an obstacle's edge then took the two-column content after
            // it into its list, signalling no change there, and it was laid in one column (corpus 3236, docx4j's
            // marked drawing at the top of a one-column section; fop/CR-050 §12). AbstractBreaker restores this.
            childLC.restoreSpan(spanAllActive ? Constants.EN_ALL : Constants.EN_NONE);
        }
        if (!layoutRedone && !handlingFloat()) {
            if (!firstPart) {
                // if this is the first page that will be created by
                // the current BlockSequence, it could have a break
                // condition that must be satisfied;
                // otherwise, we may simply need a new page
                handleBreakTrait(nextSequenceStartsOn);
            }
            firstPart = false;
            pageBreakHandled = true;

            pageProvider.setStartOfNextElementList(pslm.getCurrentPageNum(), pslm.getCurrentPV()
                    .getCurrentSpan().getCurrentFlowIndex(), this.spanAllActive);
        }
        // a list read again from a block after a side float's edge: that block keeps the space-before the
        // list before resolved, since the edge is no break in the flow (fop/CR-020)
        // an edge the next box goes to a new page from is a break in the flow after all: the block's space-before
        // is discarded at the page's top, as at any page break (Word's float-foot-edges, fop/CR-036 §7)
        // a list read again from its start at a drawing's band is read as it was first, a fresh list at the page's
        // top: no space kept from a list before, and its first block's break-before not served again (fop/CR-050)
        boolean floatRestart = handlingFloat() && positionAtIPDChange != null && !edgeAtPageFoot && !listStartRestart;
        edgeAtPageFoot = false;
        keptSpaceBefore = 0;
        if (floatRestart) {
            childLC.setFlags(LayoutContext.FLOAT_RESTART, true);
        }
        if (listStartRestart) {
            childLC.setFlags(LayoutContext.SUPPRESS_BREAK_BEFORE, true);
        }
        int next;
        try {
            next = super.getNextBlockList(childLC, nextSequenceStartsOn, positionAtIPDChange,
                    restartLM, firstElements);
        } finally {
            if (floatRestart) {
                childLC.setFlags(LayoutContext.FLOAT_RESTART, false);
            }
            if (listStartRestart) {
                childLC.setFlags(LayoutContext.SUPPRESS_BREAK_BEFORE, false);
            }
        }
        ownPagesOfNewList();
        lastListLastChild = null;
        if (blockLists != null && !blockLists.isEmpty()) {
            BlockSequence seq = blockLists.get(blockLists.size() - 1);
            // a list read on demand finds it when it ends: only a fresh list reads it, which follows a list ended
            // (fop/CR-099; CR-099 §11, L4)
            if (!(seq instanceof OnDemandBlockSequence) || ((OnDemandBlockSequence) seq).isComplete()) {
                lastListLastChild = lastFlowChildOf(seq);
            }
        }
        return next;
    }

    /** The flow child the last element of a list belongs to, read from the list's end. */
    private LayoutManager lastFlowChildOf(BlockSequence seq) {
        for (int i = seq.size() - 1; i >= 0; i--) {
            Position p = ((ListElement) seq.get(i)).getPosition();
            if (p != null && p.getLM() == childFLM && p.getPosition() != null) {
                return p.getPosition().getLM();
            }
        }
        return null;
    }

    /** {@inheritDoc} */
    @Override
    protected int readOnDemand(LayoutContext childLC, int nextSequenceStartsOn, Position positionAtIPDChange,
            LayoutManager restartAtLM) {
        if (!onDemandApplies()) {
            return NOT_ON_DEMAND;
        }
        // the algorithm of the list before is done with: the next one takes the separator when it is made
        runningAlgorithm = null;
        ReReadSource source = new ReReadSource(
                childFLM.openCollector(childLC, alignment, positionAtIPDChange, restartAtLM), childLC,
                nextSequenceStartsOn);
        OnDemandBlockSequence list = new OnDemandBlockSequence(nextSequenceStartsOn, getCurrentDisplayAlign(), source);
        list.prime();
        if (list.isComplete() && list.exposedSize() == 0) {
            // nothing to lay out: as an eager list that ends empty, none is added
            return list.getNextSequenceStartsOn();
        }
        blockLists.add(list);
        lastOnDemand = list;
        return list.getNextSequenceStartsOn();
    }

    /**
     * Whether a list read again here may be read on demand (fop/CR-099; CR-099 §11's scope): not turned off, not under
     * an element-list observer (unless forced), and a page-sequence in the first build's scope.
     */
    private boolean onDemandApplies() {
        if ("false".equals(System.getProperty(ON_DEMAND_PROPERTY))) {
            return false;
        }
        if (ElementListObserver.isObservationActive()
                && !"true".equals(System.getProperty(ON_DEMAND_UNDER_OBSERVER_PROPERTY))) {
            return false;
        }
        if (pageProvider.getOwnership().isActive()) {
            return false;
        }
        if (onDemandPageSequence == null) {
            onDemandPageSequence = pageSequenceAllowsOnDemand();
        }
        return onDemandPageSequence;
    }

    /**
     * The first build's scope (CR-099 §11): no page master for the last or only page (their redo reads whether the
     * flow is finished), no master of several columns (balancing, unequal columns), no flow child spanning all
     * columns (the span's signal, M1), and no fox:wrap container in a table cell (re-registered at each read, M4).
     */
    private boolean pageSequenceAllowsOnDemand() {
        org.apache.fop.fo.pagination.PageSequence ps = pslm.getPageSequence();
        if (ps.hasPagePositionLast() || ps.hasPagePositionOnly()) {
            return false;
        }
        for (org.apache.fop.fo.pagination.SimplePageMaster spm
                : ps.getRoot().getLayoutMasterSet().getSimplePageMasters()) {
            Region body = spm.getRegion(Constants.FO_REGION_BODY);
            if (body instanceof RegionBody && ((RegionBody) body).getColumnCount() > 1) {
                return false;
            }
        }
        org.apache.fop.fo.FONode.FONodeIterator it = ps.getMainFlow().getChildNodes();
        while (it != null && it.hasNext()) {
            org.apache.fop.fo.FONode child = it.next();
            if (child instanceof org.apache.fop.fo.flow.Block
                    && ((org.apache.fop.fo.flow.Block) child).getSpan() == Constants.EN_ALL
                    || child instanceof org.apache.fop.fo.flow.BlockContainer
                    && ((org.apache.fop.fo.flow.BlockContainer) child).getSpan() == Constants.EN_ALL) {
                return false;
            }
            if (wrapsInCell(child, false)) {
                return false;
            }
        }
        return true;
    }

    /** Whether a fox:wrap container lies in a table cell in this subtree. */
    private static boolean wrapsInCell(org.apache.fop.fo.FONode node, boolean inCell) {
        boolean cell = inCell || node instanceof org.apache.fop.fo.flow.table.TableCell;
        if (cell && node instanceof org.apache.fop.fo.flow.BlockContainer
                && ((org.apache.fop.fo.flow.BlockContainer) node).getWrap() != Constants.EN_NONE) {
            return true;
        }
        org.apache.fop.fo.FONode.FONodeIterator it = node.getChildNodes();
        while (it != null && it.hasNext()) {
            if (wrapsInCell(it.next(), cell)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The source of a list read again on demand (fop/CR-099; CR-099 §11's settled frontier). It collects the flow's
     * children, each pull doubling what it holds, and keeps them as collected. At each pull it applies the passes an
     * eager list gets, in their order, to all it holds: space resolution and Word mode's leading, then Word mode's keep
     * chains, after setting back the penalties the chains lowered at the pull before. It exposes the elements up to
     * the frontier, the last penalty finite before the chains with a content box after it: every group of spaces up
     * to it is resolved with what follows, every leading glue finds its place at or before it, every chain ends at or
     * before it, so nothing up to it depends on where the collected elements end. At the list's end it completes the
     * list as the eager list is completed, and exposes the rest.
     */
    private final class ReReadSource implements OnDemandBlockSequence.Source {

        private final FlowLayoutManager.Collector collector;
        private final LayoutContext context;
        private final int startsOn;
        private final List<ListElement> raw = new ArrayList<ListElement>();
        private final Map<KnuthPenalty, Integer> lowered = new IdentityHashMap<KnuthPenalty, Integer>();
        private final boolean check = "true".equals(System.getProperty(ON_DEMAND_CHECK_PROPERTY));
        private int footnotesRead;
        private boolean separatorMade;
        private int exposed;
        private int children;
        // the page-sequence's state the lines of a re-read list are broken in, as the eager list read it when the
        // pass began: the edge's handling after the walk sets them for the next pass, and a pull made then would
        // break its lines at the next pass's widths (CR-099 §4.7)
        private final int startIntrusion;
        private final int endIntrusion;
        private final int[] bandSegments;

        ReReadSource(FlowLayoutManager.Collector collector, LayoutContext context, int startsOn) {
            this.collector = collector;
            this.context = context;
            this.startsOn = startsOn;
            startIntrusion = pslm.getStartIntrusionAdjustment();
            endIntrusion = pslm.getEndIntrusionAdjustment();
            bandSegments = pslm.getBandSegments();
        }

        /** One flow child collected in the page-sequence's state the pass began with. */
        private boolean collectOne() {
            int sia = pslm.getStartIntrusionAdjustment();
            int eia = pslm.getEndIntrusionAdjustment();
            int[] segments = pslm.getBandSegments();
            pslm.setStartIntrusionAdjustment(startIntrusion);
            pslm.setEndIntrusionAdjustment(endIntrusion);
            pslm.setBandSegments(bandSegments);
            try {
                return collector.next(raw);
            } finally {
                pslm.setStartIntrusionAdjustment(sia);
                pslm.setEndIntrusionAdjustment(eia);
                pslm.setBandSegments(segments);
            }
        }

        public List<ListElement> collected() {
            return raw;
        }

        public boolean liesBeyondCollected(LayoutManager lm) {
            if (collector.hasEnded()) {
                return false;
            }
            LayoutManager child = lm;
            while (child != null && child.getParent() != childFLM) {
                child = child.getParent();
            }
            LayoutManager last = collector.lastChild();
            if (child == null || last == null) {
                return child != null;
            }
            List<LayoutManager> flowChildren = childFLM.getChildLMs();
            return flowChildren.indexOf(child) > flowChildren.indexOf(last);
        }

        public void pull(OnDemandBlockSequence list) {
            while (true) {
                boolean more = true;
                int n = Math.max(FIRST_PULL, children);
                for (int i = 0; i < n && more; i++) {
                    more = collectOne();
                    children++;
                    ON_DEMAND_CHILDREN.incrementAndGet();
                }
                readFootnotes();
                for (Map.Entry<KnuthPenalty, Integer> e : lowered.entrySet()) {
                    e.getKey().setPenalty(e.getValue());
                }
                lowered.clear();
                List<ListElement> proc = new ArrayList<ListElement>(raw);
                childFLM.resolveBeforeChains(proc);
                int frontier = more ? frontierOf(proc) : -1;
                java.util.Set<ListElement> rawSet = Collections.newSetFromMap(
                        new IdentityHashMap<ListElement, Boolean>());
                rawSet.addAll(raw);
                for (ListElement le : proc) {
                    if (le instanceof KnuthPenalty && rawSet.contains(le)) {
                        lowered.put((KnuthPenalty) le, ((KnuthPenalty) le).getPenalty());
                    }
                }
                childFLM.boundChains(proc);
                if (check) {
                    checkPrefix(list, proc);
                }
                if (!more) {
                    complete(list, proc);
                    return;
                }
                if (frontier > exposed) {
                    list.expose(new ArrayList<ListElement>(proc.subList(exposed, frontier)));
                    exposed = frontier;
                    return;
                }
            }
        }

        /** A note cited in a box collected is read once, when the box is collected, as containsFootnotes reads it. */
        private void readFootnotes() {
            boolean cites = false;
            for (; footnotesRead < raw.size(); footnotesRead++) {
                ListElement element = raw.get(footnotesRead);
                if (element instanceof KnuthBlockBox && ((KnuthBlockBox) element).hasAnchors()) {
                    cites = true;
                    KnuthBlockBox box = (KnuthBlockBox) element;
                    List<List<KnuthElement>> footnotes = getFootnoteKnuthElements(childFLM, context,
                            box.getFootnoteBodyLMs());
                    for (List<KnuthElement> footnote : footnotes) {
                        box.addElementList(footnote);
                    }
                }
            }
            if (cites && !separatorMade) {
                // the separator is made when the list first cites a note, as an eager list makes it when read; the
                // algorithm walking the list takes its length before the box is exposed (CR-099 §11, H1)
                separatorMade = true;
                handleFootnoteSeparator();
                if (runningAlgorithm != null) {
                    runningAlgorithm.setFootnoteSeparatorLength(footnoteSeparatorLength);
                }
            }
        }

        /** The frontier: after the last penalty finite before the chains with a content box after it; 0 for none. */
        private int frontierOf(List<ListElement> proc) {
            int lastBox = -1;
            for (int i = proc.size() - 1; i >= 0 && lastBox < 0; i--) {
                KnuthElement e = (KnuthElement) proc.get(i);
                if (e.isBox() && !(e.isAuxiliary() && e.getWidth() == 0)) {
                    lastBox = i;
                }
            }
            for (int i = lastBox - 1; i >= 0; i--) {
                KnuthElement e = (KnuthElement) proc.get(i);
                if (e.isPenalty() && e.getPenalty() < KnuthElement.INFINITE) {
                    return i + 1;
                }
            }
            return 0;
        }

        /** The list's end: as AbstractBreaker.getNextBlockList and BlockSequence.endSequence complete an eager list. */
        private void complete(OnDemandBlockSequence list, List<ListElement> proc) {
            int next = handleSpanChange(context, startsOn);
            Position breakPosition = null;
            if (ElementListUtils.endsWithForcedBreak(proc)) {
                KnuthPenalty breakPenalty = (KnuthPenalty) org.apache.fop.util.ListUtil.removeLast(proc);
                breakPosition = breakPenalty.getPosition();
                next = startsOnAfter(breakPenalty);
                if (ElementListUtils.isEmptyBox(proc)) {
                    org.apache.fop.util.ListUtil.removeLast(proc);
                }
            }
            while (!proc.isEmpty() && !((KnuthElement) org.apache.fop.util.ListUtil.getLast(proc)).isBox()) {
                org.apache.fop.util.ListUtil.removeLast(proc);
            }
            int ignoreAtEnd = 0;
            if (!proc.isEmpty()) {
                proc.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, null, false));
                proc.add(new KnuthGlue(0, 10000000, 0, null, false));
                proc.add(new KnuthPenalty(0, -KnuthElement.INFINITE, false, breakPosition, false));
                ignoreAtEnd = 3;
            }
            if (proc.size() < exposed) {
                throw new IllegalStateException("fop/CR-099: the completed list is shorter than what it exposed");
            }
            list.expose(new ArrayList<ListElement>(proc.subList(exposed, proc.size())));
            exposed = proc.size();
            list.markComplete(ignoreAtEnd, next);
            lastListLastChild = lastFlowChildOf(list);
        }

        /** The check mode: the elements exposed are those the passes give now, with more collected. */
        private void checkPrefix(OnDemandBlockSequence list, List<ListElement> proc) {
            int head = list.headInserted();
            for (int i = 0; i < exposed; i++) {
                ListElement a = proc.get(i);
                ListElement b = list.exposedGet(head + i);
                if (!sameElement(a, b)) {
                    throw new IllegalStateException("fop/CR-099 check: element " + i + " exposed as " + b
                            + " is now " + a);
                }
            }
        }
    }

    /** Whether two elements are the same as the page breaker reads them (fop/CR-099's check mode). */
    private static boolean sameElement(ListElement a, ListElement b) {
        if (a == b) {
            return true;
        }
        if (a.getClass() != b.getClass() || !(a instanceof KnuthElement)) {
            return false;
        }
        KnuthElement x = (KnuthElement) a;
        KnuthElement y = (KnuthElement) b;
        if (x.getWidth() != y.getWidth() || x.isAuxiliary() != y.isAuxiliary()) {
            return false;
        }
        if (x.isGlue() && (x.getStretch() != y.getStretch() || x.getShrink() != y.getShrink())) {
            return false;
        }
        if (x.isPenalty() && (x.getPenalty() != y.getPenalty() || ((KnuthPenalty) x).isPenaltyFlagged()
                != ((KnuthPenalty) y).isPenaltyFlagged()
                || ((KnuthPenalty) x).getBreakClass() != ((KnuthPenalty) y).getBreakClass())) {
            return false;
        }
        Position p = x.getPosition();
        Position q = y.getPosition();
        if (p == null || q == null) {
            return p == q;
        }
        return p.getClass() == q.getClass() && p.getLM() == q.getLM() && p.getIndex() == q.getIndex();
    }

    /**
     * Hook anchored-drawing-band (fop/CR-050): whether the current list can be read again from where it began, for
     * an edge at its start: a list read from a flow child's start, or one read again from a position with nothing of
     * a non-restartable manager carried over.
     */
    private boolean listRestartable() {
        UnequalColumnBalancer.ListOrigin origin = lastListOrigin;
        if (origin == null) {
            return false;
        }
        if (origin.isRestart()) {
            return origin.getPosition() != null && origin.getPosition().getLM() != null
                    && (origin.getFirstElements() == null || origin.getFirstElements().isEmpty());
        }
        return lastListAtChildStart && origin.getFlowChildIndex() < childFLM.getChildLMs().size();
    }

    /** {@inheritDoc} */
    @Override
    protected PageBreakingAlgorithm createPageBreakingAlgorithm(LayoutContext childLC, boolean autoHeight,
            PageBreakingAlgorithm.PageBreakingLayoutListener listener) {
        PageBreakingAlgorithm alg = super.createPageBreakingAlgorithm(childLC, autoHeight, listener);
        alg.setListRestartable(listRestartable());
        return alg;
    }

    /**
     * Hook column-widths (fop/CR-026 phase B): notes how the list about to be read begins, so that a balancing
     * trial can read it again on a throwaway tree, and the restarts each line manager takes, so that the
     * trial's line manager can be cut as the page breaker's is.
     */
    private void recordListOrigin(Position positionAtIPDChange, LayoutManager restartLM,
            List<ListElement> firstElements) {
        if (positionAtIPDChange == null && firstElements == null) {
            balancingCap = 0;
            LayoutManager current = childFLM.curChildLM;
            int index = current == null ? 0 : childFLM.getChildLMs().indexOf(current);
            if (current != null && current.isFinished()) {
                index++;
            }
            lastListOrigin = new UnequalColumnBalancer.ListOrigin(index);
            // a child begun already began the list before, unless all it gave was the break-before that list
            // ended at (fop/CR-050). Read from the list's elements (fop/CR-081): the manager of the break the list
            // ended at, which CR-050 compared, is never a flow child's, the space resolver's position for a block's
            // break-before unwrapping the block's own to null (Word's round gold-w21's af-pb, a page-anchored band
            // at the top of a page a break-before starts, the page's first line left under it)
            lastListAtChildStart = current == null || current.isFinished() || current != lastListLastChild;
            return;
        }
        lastListOrigin = new UnequalColumnBalancer.ListOrigin(positionAtIPDChange, restartLM, firstElements);
        if (positionAtIPDChange == null || (restartLM != null && restartLM.getParent() == childFLM)) {
            return;
        }
        LayoutManager lm = positionAtIPDChange.getLM();
        if (lm instanceof LineLayoutManager) {
            List<UnequalColumnBalancer.LineRestart> restarts = lineRestarts.get(lm);
            if (restarts == null) {
                restarts = new ArrayList<UnequalColumnBalancer.LineRestart>();
                lineRestarts.put(lm, restarts);
            }
            // the widths the paragraph was broken at before this restart: the list before's, which held it, and the
            // line manager's own; a trial breaks its copy there, since Word mode splits a word wider than the line
            // into its characters, and the restart's index counts them (corpus 5f6ea14c05, fop/CR-059)
            restarts.add(new UnequalColumnBalancer.LineRestart(
                    positionAtIPDChange instanceof LeafPosition ? (LeafPosition) positionAtIPDChange : null,
                    listIPD, ((LineLayoutManager) lm).getLineIPD()));
        }
    }

    /** {@inheritDoc} */
    @Override
    protected BalancedBreaking balanceUnequalColumns(PageBreakingAlgorithm alg, int partCount,
            BlockSequence blockList, LayoutContext childLC, int flowBPD, boolean autoHeight) {
        if (balancingCap > 0 && pslm.getCurrentPageNum() != balancingPage) {
            balancingCap = 0;
        }
        if (balancingCap > 0) {
            // a later column of a page being balanced
            return findBreaksUnderCap(blockList, childLC, flowBPD, autoHeight);
        }
        if (!needColumnBalancing || layoutRedone || spanAllActive || alg.handlingFloat() || handlingFloat()
                || lastListOrigin == null) {
            return null;
        }
        Span span = pslm.getCurrentPV().getCurrentSpan();
        if (span.getColumnWidths() == null || span.getColumnCount() < 2 || !columnsDiffer(span)) {
            return null;
        }
        UnequalColumnBalancer balancer = new UnequalColumnBalancer(this, childFLM, lineRestarts, childLC,
                flowBPD, alignment);
        int cap = balancer.findCap(lastListOrigin, blockList);
        if (cap < 0) {
            return null;
        }
        balancingCap = cap;
        balancingPage = pslm.getCurrentPageNum();
        return findBreaksUnderCap(blockList, childLC, flowBPD, autoHeight);
    }

    private BalancedBreaking findBreaksUnderCap(BlockSequence blockList, LayoutContext childLC, int flowBPD,
            boolean autoHeight) {
        PageBreakingAlgorithm alg = createPageBreakingAlgorithm(childLC, autoHeight, createLayoutListener());
        alg.setConstantLineWidth(flowBPD);
        alg.setBalancingCap(balancingCap, false);
        int partCount = alg.findBreakingPoints(blockList, 1, true, BreakingAlgorithm.ALL_BREAKS);
        if (log.isDebugEnabled()) {
            log.debug("column balancing by trial: " + partCount + " part(s) under cap " + balancingCap
                    + " on page " + balancingPage);
        }
        return new BalancedBreaking(alg, partCount);
    }

    private static boolean columnsDiffer(Span span) {
        for (int col = 1; col < span.getColumnCount(); col++) {
            if (span.getColumnWidth(col) != span.getColumnWidth(col - 1)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hook page-master-by-content (fop/CR-017): finds where each part begins in the element list just
     * built, and, where the list starts on a page still empty whose owner is not the part of the list's first
     * box, makes that page again for its owner.
     */
    private void ownPagesOfNewList() {
        PageOwnership ownership = pageProvider.getOwnership();
        ownership.initialize(pslm.getCurrentPage());
        // the first page was handed out before the parts were found: record its owner as any later page's
        pageProvider.recordHandedOutPage(pslm.getCurrentPageNum());
        if (!ownership.isActive() || blockLists == null || blockLists.isEmpty()) {
            return;
        }
        BlockSequence list = blockLists.get(blockLists.size() - 1);
        ownership.scan(list);
        PageOwnership.Part owner = ownership.ownerAfter(-1);
        boolean first = ownership.opensPart(-1);
        int pageNumber = pslm.getCurrentPageNum();
        PageProvider.OwnerRecord record = pageProvider.getOwnerRecord(pageNumber);
        if (log.isDebugEnabled()) {
            log.debug("page-master-by-content: list on page " + pageNumber + " starts in " + owner
                    + (first ? " (its first page)" : "") + "; the page's recorded owner "
                    + (record == null ? "none" : record.part + (record.first ? " (first)" : ""))
                    + "; empty " + pslm.getCurrentPage().getPageViewport().getPage().isEmpty());
        }
        if (layoutRedone || handlingFloat()
                || !pslm.getCurrentPage().getPageViewport().getPage().isEmpty()) {
            return;
        }
        if (owner == null || (record != null && record.part == owner && record.first == first)) {
            return;
        }
        pageProvider.setPendingOwner(owner, first);
        try {
            pslm.setCurrentPage(pageProvider.getPage(false, pageNumber, PageProvider.RELTO_PAGE_SEQUENCE));
        } finally {
            pageProvider.clearPendingOwner();
        }
        pageProvider.setStartOfNextElementList(pageNumber,
                pslm.getCurrentPV().getCurrentSpan().getCurrentFlowIndex(), this.spanAllActive);
    }

    /** {@inheritDoc} */
    @Override
    protected void notePartOwner(PageBreakPosition pbp, boolean starting) {
        if (starting && pageProvider.getOwnership().isActive()) {
            pageProvider.setPendingOwner(pbp.pageOwner, pbp.opensOwner);
        } else {
            pageProvider.clearPendingOwner();
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void noteCommittedTo(int position) {
        pageProvider.getOwnership().commitTo(position);
    }

    private boolean containsFootnotes(List<ListElement> contentList, LayoutContext context) {
        boolean containsFootnotes = false;
        if (contentList != null) {
            for (Object aContentList : contentList) {
                ListElement element = (ListElement) aContentList;
                if (element instanceof KnuthBlockBox
                        && ((KnuthBlockBox) element).hasAnchors()) {
                    // element represents a line with footnote citations
                    containsFootnotes = true;
                    KnuthBlockBox box = (KnuthBlockBox) element;
                    List<List<KnuthElement>> footnotes = getFootnoteKnuthElements(childFLM, context,
                            box.getFootnoteBodyLMs());
                    for (List<KnuthElement> footnote : footnotes) {
                        box.addElementList(footnote);
                    }
                }
            }
        }
        return containsFootnotes;
    }

    public static List<List<KnuthElement>> getFootnoteKnuthElements(FlowLayoutManager flowLM, LayoutContext context,
            List<FootnoteBodyLayoutManager> footnoteBodyLMs) {
        List<List<KnuthElement>> footnotes = new ArrayList<>();
        LayoutContext footnoteContext = LayoutContext.copyOf(context);
        footnoteContext.setStackLimitBP(context.getStackLimitBP());
        footnoteContext.setRefIPD(flowLM.getPSLM()
                .getCurrentPV().getRegionReference(Constants.FO_REGION_BODY).getIPD());
        for (FootnoteBodyLayoutManager fblm : footnoteBodyLMs) {
            fblm.setParent(flowLM);
            fblm.initialize();
            List<KnuthElement> footnote = fblm.getNextKnuthElements(footnoteContext, Constants.EN_START);
            // TODO this does not respect possible stacking constraints between footnotes
            SpaceResolver.resolveElementList(footnote);
            footnotes.add(footnote);
        }
        return footnotes;
    }

    private void handleFootnoteSeparator() {
        StaticContent footnoteSeparator;
        footnoteSeparator = pslm.getPageSequence().getStaticContent("xsl-footnote-separator");
        if (footnoteSeparator != null) {
            // the footnote separator can contain page-dependent content such as
            // page numbers or retrieve markers, so its areas cannot simply be
            // obtained now and repeated in each page;
            // we need to know in advance the separator bpd: the actual separator
            // could be different from page to page, but its bpd would likely be
            // always the same

            // create a Block area that will contain the separator areas
            separatorArea = new Block();
            separatorArea.setIPD(pslm.getCurrentPV()
                        .getRegionReference(Constants.FO_REGION_BODY).getIPD());
            // create a StaticContentLM for the footnote separator
            footnoteSeparatorLM
                    = pslm.getLayoutManagerMaker().makeStaticContentLayoutManager(
                        pslm, footnoteSeparator, separatorArea);
            footnoteSeparatorLM.doLayout();

            footnoteSeparatorLength = MinOptMax.getInstance(separatorArea.getBPD());
        }
    }

    /** {@inheritDoc} */
    protected List<ListElement> getNextKnuthElements(LayoutContext context, int alignment) {
        List<ListElement> contentList = null;

        while (!childFLM.isFinished() && contentList == null) {
            contentList = childFLM.getNextKnuthElements(context, alignment);
        }

        // scan contentList, searching for footnotes
        if (containsFootnotes(contentList, context)) {
            // handle the footnote separator
            handleFootnoteSeparator();
        }

        return contentList;
    }

    /** {@inheritDoc} */
    protected List<ListElement> getNextKnuthElements(LayoutContext context, int alignment,
            Position positionAtIPDChange, LayoutManager restartAtLM) {
        List<ListElement> contentList = null;

        do {
            contentList = childFLM.getNextKnuthElements(context, alignment, positionAtIPDChange,
                    restartAtLM);
        } while (!childFLM.isFinished() && contentList == null);

        // scan contentList, searching for footnotes
        if (containsFootnotes(contentList, context)) {
            // handle the footnote separator
            handleFootnoteSeparator();
        }
        return contentList;
    }

    /**
     * @return current display alignment
     */
    protected int getCurrentDisplayAlign() {
        return pslm.getCurrentPage().getSimplePageMaster().getRegion(
                Constants.FO_REGION_BODY).getDisplayAlign();
    }

    /**
     * @return whether or not this flow has more page break opportunities
     */
    protected boolean hasMoreContent() {
        return !childFLM.isFinished();
    }

    /**
     * Adds an area to the flow layout manager
     * @param posIter the position iterator
     * @param context the layout context
     */
    protected void addAreas(PositionIterator posIter, LayoutContext context) {
        if (footnoteSeparatorLM != null) {
            StaticContent footnoteSeparator = pslm.getPageSequence().getStaticContent(
                    "xsl-footnote-separator");
            // create a Block area that will contain the separator areas
            separatorArea = new Block();
            separatorArea.setIPD(
                    pslm.getCurrentPV().getRegionReference(Constants.FO_REGION_BODY).getIPD());
            // create a StaticContentLM for the footnote separator
            footnoteSeparatorLM = pslm.getLayoutManagerMaker().makeStaticContentLayoutManager(
            pslm, footnoteSeparator, separatorArea);
            footnoteSeparatorLM.doLayout();
        }

        childFLM.addAreas(posIter, context);
    }

    /**
     * {@inheritDoc}
     * This implementation checks whether to trigger column-balancing,
     * or whether to take into account a 'last-page' condition.
     */
    protected void doPhase3(PageBreakingAlgorithm alg, int partCount,
            BlockSequence originalList, BlockSequence effectiveList) {

        if (needColumnBalancing) {
            if (balancingCap > 0) {
                // hook column-widths (fop/CR-026 phase B): the columns were balanced by trial and the parts found
                // under the cap; the last column holds the remainder
                balancingCap = 0;
                addAreas(alg, partCount, originalList, effectiveList);
                return;
            }
            //column balancing for the last part
            redoLayout(alg, partCount, originalList, effectiveList);
            return;
        }

        if (shouldRedoLayout(partCount)) {
            redoLayout(alg, partCount, originalList, effectiveList);
            return;
        }

        //nothing special: just add the areas now
        addAreas(alg, partCount, originalList, effectiveList);
    }

    protected void prepareToRedoLayout(PageBreakingAlgorithm alg, int partCount,
            BlockSequence originalList,
            BlockSequence effectiveList) {
        int newStartPos = 0;
        int restartPoint = pageProvider.getStartingPartIndexForLastPage(partCount);
        if (restartPoint > 0 && !layoutRedone) {
            // Add definitive areas for the parts before the
            // restarting point
            addAreas(alg, restartPoint, originalList, effectiveList);
            // Get page break from which we restart
            PageBreakPosition pbp = alg.getPageBreaks().get(restartPoint - 1);
            newStartPos = alg.par.getFirstBoxIndex(pbp.getLeafPos() + 1);
            // Handle page break right here to avoid any side-effects
            if (newStartPos > 0) {
                handleBreakTrait(Constants.EN_PAGE);
            }
        }
        pageBreakHandled = true;
        // Update so the available BPD is reported correctly
        int currentPageNum = pslm.getCurrentPageNum();
        int currentColumn = pslm.getCurrentPV().getCurrentSpan().getCurrentFlowIndex();
        pageProvider.setStartOfNextElementList(currentPageNum, currentColumn, spanAllActive);

        // Make sure we only add the areas we haven't added already
        effectiveList.ignoreAtStart = newStartPos;
        if (!layoutRedone) {
            // Handle special page-master for last page
            setLastPageIndex(currentPageNum);
//          BodyRegion lastBody = pageProvider.getPage(false, currentPageNum).getPageViewport().getBodyRegion();
            pslm.setCurrentPage(pageProvider.getPage(false, currentPageNum));
            previousIndex = pageProvider.getIndexOfCachedLastPage();
        } else {
            setLastPageIndex(currentPageNum + 1);
//            pslm.setCurrentPage(previousPage);
            pageProvider.discardCacheStartingWith(previousIndex);
            pslm.setCurrentPage(pageProvider.getPage(false, currentPageNum));
        }
        layoutRedone = true;
    }

    /**
     * Restart the algorithm at the break corresponding to the given partCount. Used to
     * re-do the part after the last break in case of either column-balancing or a last
     * page-master.
     */
    private void redoLayout(PageBreakingAlgorithm alg, int partCount,
            BlockSequence originalList, BlockSequence effectiveList) {

        int newStartPos = 0;
        int restartPoint = pageProvider.getStartingPartIndexForLastPage(partCount);
        if (restartPoint > 0) {
            //Add definitive areas for the parts before the
            //restarting point
            addAreas(alg, restartPoint, originalList, effectiveList);
            //Get page break from which we restart
            PageBreakPosition pbp = alg.getPageBreaks().get(restartPoint - 1);
            newStartPos = alg.par.getFirstBoxIndex(pbp.getLeafPos() + 1);
            //Handle page break right here to avoid any side-effects
            if (newStartPos > 0) {
                // hook page-master-by-content: the page the redo starts is owned by the part of its first box
                PageOwnership ownership = pageProvider.getOwnership();
                if (ownership.isActive()) {
                    pageProvider.setPendingOwner(ownership.ownerAfter(pbp.getLeafPos()),
                            ownership.opensPart(pbp.getLeafPos()));
                }
                try {
                    handleBreakTrait(Constants.EN_PAGE);
                } finally {
                    pageProvider.clearPendingOwner();
                }
            }
        }

        log.debug("Restarting at " + restartPoint
                + ", new start position: " + newStartPos);

        pageBreakHandled = true;
        //Update so the available BPD is reported correctly
        int currentPageNum = pslm.getCurrentPageNum();

        pageProvider.setStartOfNextElementList(currentPageNum,
                pslm.getCurrentPV().getCurrentSpan().getCurrentFlowIndex(), this.spanAllActive);

        //Make sure we only add the areas we haven't added already
        effectiveList.ignoreAtStart = newStartPos;

        PageBreakingAlgorithm algRestart;
        if (needColumnBalancing) {
            log.debug("Column balancing now!!!");
            log.debug("===================================================");

            //Restart last page
            algRestart = new BalancingColumnBreakingAlgorithm(
                    getTopLevelLM(), getPageProvider(), createLayoutListener(),
                    alignment, Constants.EN_START, footnoteSeparatorLength,
                    isPartOverflowRecoveryActivated(),
                    pslm.getCurrentPV().getBodyRegion().getColumnCount());
            log.debug("===================================================");
        } else  {
            // Handle special page-master for last page
            BodyRegion currentBody = pageProvider.getPage(false, currentPageNum)
                    .getPageViewport().getBodyRegion();

            setLastPageIndex(currentPageNum);

            BodyRegion lastBody = pageProvider.getPage(false, currentPageNum)
                    .getPageViewport().getBodyRegion();
            lastBody.getMainReference().setSpans(currentBody.getMainReference().getSpans());
            log.debug("Last page handling now!!!");
            log.debug("===================================================");
            //Restart last page
            algRestart = new PageBreakingAlgorithm(
                    getTopLevelLM(), getPageProvider(), createLayoutListener(),
                    alg.getAlignment(), alg.getAlignmentLast(),
                    footnoteSeparatorLength,
                    isPartOverflowRecoveryActivated(), false, false, null);
            log.debug("===================================================");
        }

        int optimalPageCount = algRestart.findBreakingPoints(effectiveList,
                    newStartPos,
                    1, true, BreakingAlgorithm.ALL_BREAKS);
        if (algRestart.getPageBreaks() != null) {
            log.debug("restart: optimalPageCount= " + optimalPageCount
                    + " pageBreaks.size()= " + algRestart.getPageBreaks().size());
        }

        boolean fitsOnePage
            = optimalPageCount <= pslm.getCurrentPV()
                .getBodyRegion().getMainReference().getCurrentSpan().getColumnCount();

        if (needColumnBalancing) {
            if (!fitsOnePage) {
                log.warn(
                        "Breaking algorithm produced more columns than are available.");
                /* reenable when everything works
                throw new IllegalStateException(
                        "Breaking algorithm must not produce more columns than available.");
                */
            }
        } else {
            boolean ipdChange = algRestart.getIPDdifference() != 0;
            if (fitsOnePage && !ipdChange) {
                //Replace last page
                pslm.setCurrentPage(pageProvider.getPage(false, currentPageNum));
            } else {
                if (optimalPageCount > pslm.getCurrentPV().getBodyRegion().getMainReference().getColumnCount()) {
                    setLastPageIndex(currentPageNum + 2);
                } else {
                    setLastPageIndex(currentPageNum + 1);
                }
                //Last page-master cannot hold the content.
                //Add areas now...
                addAreas(alg, restartPoint, partCount - restartPoint, originalList, effectiveList);
                if (!ipdChange && pslm.currentPageNum == currentPageNum) {
                    setLastPageIndex(currentPageNum + 1);
                    //...and add a blank last page
                    pslm.setCurrentPage(pslm.makeNewPage(true));
                }
                return;
            }
        }

        addAreas(algRestart, optimalPageCount, originalList, effectiveList);
    }

    private void setLastPageIndex(int currentPageNum) {
        int lastPageIndex = pslm.getForcedLastPageNum(currentPageNum);
        pageProvider.setLastPageIndex(lastPageIndex);
    }

    /** {@inheritDoc} */
    protected void startPart(BlockSequence list, int breakClass, boolean emptyContent) {
        log.debug("startPart() breakClass=" + getBreakClassName(breakClass));
        if (pslm.getCurrentPage() == null) {
            throw new IllegalStateException("curPage must not be null");
        }
        if (!pageBreakHandled) {

            //firstPart is necessary because we need the first page before we start the
            //algorithm so we have a BPD and IPD. This may subject to change later when we
            //start handling more complex cases.
            if (!firstPart) {
                // if this is the first page that will be created by
                // the current BlockSequence, it could have a break
                // condition that must be satisfied;
                // otherwise, we may simply need a new page
                handleBreakTrait(breakClass, emptyContent);
                // a clearance to a float's or an obstacle's foot belongs to the page the edge lies on: the
                // content that did not fit below the foot there starts the next page at its top, not that far
                // down it (corpus 13544, a column-wide page-anchored table ending 12pt above the page's foot;
                // fop/CR-024 §11.7); and the page's obstacles are the page's (§11.8)
                pendingFloatClearance = 0;
                pageObstacles.clear();
            }
            pageProvider.setStartOfNextElementList(pslm.getCurrentPageNum(),
                    pslm.getCurrentPV().getCurrentSpan().getCurrentFlowIndex(),
                    this.spanAllActive);
        }
        pageBreakHandled = false;
        // add static areas and resolve any new id areas
        // finish page and add to area tree
        firstPart = false;
    }

    /** {@inheritDoc} */
    protected void handleEmptyContent() {
        pslm.getCurrentPV().getPage().fakeNonEmpty();
    }

    /** {@inheritDoc} */
    protected void finishPart(PageBreakingAlgorithm alg, PageBreakPosition pbp) {
        // add footnote areas
        if (!pslm.getTableHeaderFootnotes().isEmpty()
                || pbp.footnoteFirstListIndex < pbp.footnoteLastListIndex
                || pbp.footnoteFirstElementIndex <= pbp.footnoteLastElementIndex
                || !pslm.getTableFooterFootnotes().isEmpty()) {
            for (List<KnuthElement> footnote : pslm.getTableHeaderFootnotes()) {
                addFootnoteAreas(footnote);
            }
            // call addAreas() for each FootnoteBodyLM
            for (int i = pbp.footnoteFirstListIndex; i <= pbp.footnoteLastListIndex; i++) {
                List elementList = alg.getFootnoteList(i);
                int firstIndex = (i == pbp.footnoteFirstListIndex
                        ? pbp.footnoteFirstElementIndex : 0);
                int lastIndex = (i == pbp.footnoteLastListIndex
                        ? pbp.footnoteLastElementIndex : elementList.size() - 1);
                addFootnoteAreas(elementList, firstIndex, lastIndex + 1);
            }
            for (List<KnuthElement> footnote : pslm.getTableFooterFootnotes()) {
                addFootnoteAreas(footnote);
            }
            // set the offset from the top margin
            Footnote parentArea = pslm.getCurrentPV().getBodyRegion().getFootnote();
            int topOffset = pslm.getCurrentPV().getBodyRegion().getBPD() - parentArea.getBPD();
            if (separatorArea != null) {
                topOffset -= separatorArea.getBPD();
            }
            parentArea.setTop(topOffset);
            parentArea.setSeparator(separatorArea);
        }
        pslm.getCurrentPV().getCurrentSpan().notifyFlowsFinished();
        pslm.clearTableHeadingFootnotes();
    }

    private void addFootnoteAreas(List<KnuthElement> footnote) {
        addFootnoteAreas(footnote, 0, footnote.size());
    }

    private void addFootnoteAreas(List<KnuthElement> footnote, int startIndex, int endIndex) {
        SpaceResolver.performConditionalsNotification(footnote, startIndex, endIndex - 1, -1);
        LayoutContext childLC = LayoutContext.newInstance();
        AreaAdditionUtil.addAreas(null, new KnuthPossPosIter(footnote, startIndex, endIndex), childLC);
    }

    /** {@inheritDoc} */
    protected FlowLayoutManager getCurrentChildLM() {
        return childFLM;
    }

    /** {@inheritDoc} */
    protected void observeElementList(List elementList) {
        ElementListObserver.observe(elementList, "breaker",
                pslm.getFObj().getId());
    }

    /**
     * Depending on the kind of break condition, move to next column
     * or page. May need to make an empty page if next page would
     * not have the desired "handedness".
     * @param breakVal - value of break-before or break-after trait.
     */
    private void handleBreakTrait(int breakVal) {
        handleBreakTrait(breakVal, false);
    }

    private void handleBreakTrait(int breakVal, boolean emptyContent) {
        Page curPage = pslm.getCurrentPage();
        switch (breakVal) {
        case Constants.EN_ALL:
            //break due to span change in multi-column layout
            curPage.getPageViewport().createSpan(true);
            this.spanAllActive = true;
            return;
        case Constants.EN_NONE:
            curPage.getPageViewport().createSpan(false);
            this.spanAllActive = false;
            return;
        case Constants.EN_COLUMN:
        case Constants.EN_AUTO:
        case Constants.EN_PAGE:
        case -1:
            PageViewport pv = curPage.getPageViewport();

            //Check if previous page was spanned
            boolean forceNewPageWithSpan = false;
            RegionBody rb = (RegionBody)curPage.getSimplePageMaster().getRegion(
                    Constants.FO_REGION_BODY);
            forceNewPageWithSpan
                    = (rb.getColumnCount() > 1
                        && pv.getCurrentSpan().getColumnCount() == 1);

            if (forceNewPageWithSpan) {
                checkPagePositionOnly();
                log.trace("Forcing new page with span");
                curPage = pslm.makeNewPage(false);
                curPage.getPageViewport().createSpan(true);
            } else {
                if (breakVal == Constants.EN_PAGE) {
                    handleBreakBeforeFollowingPage(breakVal);
                } else {
                    if (pv.getCurrentSpan().hasMoreFlows()) {
                        log.trace("Moving to next flow");
                        pv.getCurrentSpan().moveToNextFlow();
                    } else {
                        checkPagePositionOnly();
                        log.trace("Making new page");
                        pslm.makeNewPage(false, emptyContent);
                    }
                }
            }
            return;
        default:
            handleBreakBeforeFollowingPage(breakVal);
        }
    }

    private void checkPagePositionOnly() {
        if (pslm.getCurrentPage().isPagePositionOnly && !pslm.fobj.getUserAgent().isLegacySkipPagePositionOnly()) {
            throw new PagePositionOnlyException();
        }
    }

    private void handleBreakBeforeFollowingPage(int breakVal) {
        log.debug("handling break-before after page " + pslm.getCurrentPageNum() + " breakVal="
                + getBreakClassName(breakVal));
        if (needBlankPageBeforeNew(breakVal)) {
            checkPagePositionOnly();
            log.trace("Inserting blank page");
            /* curPage = */pslm.makeNewPage(true);
        }
        if (needNewPage(breakVal)) {
            checkPagePositionOnly();
            log.trace("Making new page");
            /* curPage = */pslm.makeNewPage(false);
        }
    }

    /**
     * Check if a blank page is needed to accommodate
     * desired even or odd page number.
     * @param breakVal - value of break-before or break-after trait.
     */
    private boolean needBlankPageBeforeNew(int breakVal) {
        if (breakVal == Constants.EN_PAGE
                || (pslm.getCurrentPage().getPageViewport().getPage().isEmpty())) {
            // any page is OK or we already have an empty page
            return false;
        } else {
            /* IF we are on the kind of page we need, we'll need a new page. */
            if (pslm.getCurrentPageNum() % 2 == 0) { // even page
                return (breakVal == Constants.EN_EVEN_PAGE);
            } else { // odd page
                return (breakVal == Constants.EN_ODD_PAGE);
            }
        }
    }

    /**
     * See if need to generate a new page
     * @param breakVal - value of break-before or break-after trait.
     */
    private boolean needNewPage(int breakVal) {
        if (pslm.getCurrentPage().getPageViewport().getPage().isEmpty()) {
            if (breakVal == Constants.EN_PAGE) {
                return false;
            } else if (pslm.getCurrentPageNum() % 2 == 0) { // even page
                return (breakVal == Constants.EN_ODD_PAGE);
            } else { // odd page
                return (breakVal == Constants.EN_EVEN_PAGE);
            }
        } else {
            return true;
        }
    }

    protected boolean shouldRedoLayout() {
        return shouldRedoLayout(-1);
    }

    protected boolean shouldRedoLayout(int partCount) {
        boolean lastPageMasterDefined = pslm.getPageSequence().hasPagePositionLast();
        if (!lastPageMasterDefined && partCount != -1) {
            lastPageMasterDefined = pslm.getPageSequence().hasPagePositionOnly() && pslm.isOnFirstPage(partCount - 1);
        }
        return (!hasMoreContent() && lastPageMasterDefined && !layoutRedone);
    }

    protected boolean wasLayoutRedone() {
        return layoutRedone;
    }

    protected boolean lastPageHasIPDChange(int optimalPageCount) {
        boolean lastPageMasterDefined = pslm.getPageSequence().hasPagePositionLast();
        boolean onlyPageMasterDefined = pslm.getPageSequence().hasPagePositionOnly();
        if (lastPageMasterDefined && !onlyPageMasterDefined) {
            // code not very robust and unable to handle situations were only and last are defined
            int currentColumnCount = pageProvider.getCurrentColumnCount();
            boolean changeInColumnCount = prevousColumnCount > 0 && prevousColumnCount != currentColumnCount;
            prevousColumnCount = currentColumnCount;
            if ((currentColumnCount > 1 && optimalPageCount % currentColumnCount == 0) || changeInColumnCount) {
                return false;
            }
            int currentIPD = this.pageProvider.getCurrentIPD();
            int lastPageIPD = this.pageProvider.getLastPageIPD();
            return lastPageIPD != -1 && currentIPD != lastPageIPD;
        }
        return false;
    }

    protected boolean handlingStartOfFloat() {
        return handlingStartOfFloat;
    }

    protected void handleStartOfFloat(int fHeight, int fYOffset) {
        handleStartOfFloat(fHeight, fYOffset, 0, false);
    }

    /**
     * As {@link #handleStartOfFloat(int, int)}, with how far below the flow's height the float was placed and
     * whether its intrusion into the lines waits for its top (hook float-offset, fop/CR-023).
     */
    protected void handleStartOfFloat(int fHeight, int fYOffset, int fYShift, boolean pending) {
        handlingStartOfFloat = true;
        handlingEndOfFloat = false;
        edgeHeightHoldsSpace = false;
        floatHeight = fHeight;
        floatYOffset = fYOffset;
        floatYShift = fYShift;
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        floatTopY = fYOffset + fYShift;
        if (pending) {
            // hook float-offset (fop/CR-023): the float lies below the flow's height here; the lines up to its
            // top keep the full width, so the intrusion the float's area set is held back until the breaking
            // algorithm reaches the top (resolvePendingIntrusion)
            intrusionPending = true;
            savedStartIntrusion = pslm.getStartIntrusionAdjustment();
            savedEndIntrusion = pslm.getEndIntrusionAdjustment();
            pslm.setStartIntrusionAdjustment(0);
            pslm.setEndIntrusionAdjustment(0);
        } else {
            intrusionPending = false;
            childFLM.handleFloatOn();
        }
    }

    /**
     * Whether the float being handled is an obstacle's band rather than an fo:float (hook obstacles-in-the-line,
     * fop/CR-024 §11.19): the lines read again beside or below a band keep the widows and orphans the FO gives them,
     * where Apache FOP relaxes both to 1 beside a float.
     */
    private boolean obstacleFloat;

    /** @return whether the float being handled is an obstacle's band (fop/CR-024 §11.19) */
    protected boolean handlingObstacle() {
        return handlingFloat() && obstacleFloat;
    }

    /** @return whether the intrusions last set are an obstacle's band's, not a side float's (fop/CR-024 phase B) */
    protected boolean obstacleIntrusion() {
        return obstacleFloat;
    }

    /** @return whether a placed float's intrusion still waits for its top (hook float-offset, fop/CR-023) */
    protected boolean intrusionPending() {
        return intrusionPending;
    }

    /**
     * The breaking algorithm reached the top of a placed float: the intrusion is switched on from here, and the
     * float is handled from this height on, its foot the shift plus its height below (hook float-offset, fop/CR-023).
     */
    private void resolvePendingIntrusion(PageBreakingAlgorithm alg) {
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        // the float's top below the flow's height here, both in the page: exact whichever block the resolved
        // space between the blocks at this break was given to
        int edgeY = pslm.getCurrentPV().getCurrentFlow().getBPD();
        int fixed = alg.firstBoxAfterEdgeFixedIPD();
        // a first box that would cross the page's foot takes the same way: nothing is beside the float, and the
        // box goes to the next page, as it does after an end edge (Word's float-foot-edges, fop/CR-036 §7)
        edgeAtPageFoot = alg.firstBoxAfterEdgeCrossesPageFoot(floatYOffset);
        if (edgeAtPageFoot
                || fixed >= 0 && fixed > pslm.getCurrentColumnWidth() - savedStartIntrusion - savedEndIntrusion) {
            // the first box after the edge asks for more width than the room beside the float: a table of fixed
            // width that would reach the float's top, which a word processor sets wholly below the float, its
            // first row included, and leaves nothing beside the float (Word's float-top-crossing-table probe;
            // corpus 4083's date table, set beside the float past the margin). The content after the edge starts
            // at the float's foot, as after an end edge forced by clear (fop/CR-022), and the float is over: the
            // rule beside an obstacle's band (CR-024 §11.20, continueBesideObstacles) for fo:float (fop/CR-032)
            intrusionPending = false;
            pslm.setStartIntrusionAdjustment(0);
            pslm.setEndIntrusionAdjustment(0);
            int clearance = Math.max(0, floatTopY + floatHeight - edgeY);
            pendingFloatClearance += clearance;
            floatYOffset = edgeY;
            handleEndOfFloat(clearance);
            return;
        }
        pslm.setStartIntrusionAdjustment(savedStartIntrusion);
        pslm.setEndIntrusionAdjustment(savedEndIntrusion);
        handleStartOfFloat(floatHeight, edgeY, Math.max(0, floatTopY - edgeY), false);
    }

    /**
     * Hook float-table-split (fop/CR-034): the breaking algorithm took the float's start edge before a floating
     * table's anchor, the table being too tall for the page below its top. Its first part is drawn on this page at
     * the anchor's top plus the offset with nothing beside it; while what is left is taller than a page, a new page
     * is begun and the next part drawn at its top; and the page where the rest fits is left open with the float
     * over, so that the anchor's block, read again from its start, opens it with the rest of the table beside its
     * lines. That is a word processor's rule (Word's float-three-pages probe, 2026-11-03): the anchor on the table's
     * last page, nothing beside the earlier parts, the offset kept on the first page only.
     */
    private void drawSplitParts(PageBreakingAlgorithm alg, LayoutContext childLC) {
        FloatContentLayoutManager fclm = alg.getSplitFloat();
        int top = alg.getSplitAnchorTopInPage() + fclm.getFloatOffset();
        int pagesMade = 0;
        while (true) {
            int room = pslm.getCurrentPV().getBodyRegion().getRemainingBPD() - top;
            if (fclm.remainingContentHeight() <= room) {
                break;
            }
            int to = fclm.splitIndexFor(room);
            if (to < 0) {
                // no row fits the page: the rest is placed whole by the anchor and cut at the foot, as before
                break;
            }
            fclm.setTargetTop(top);
            fclm.processRange(childLC, to);
            // nothing is set beside the part: the page ends with it
            pslm.setStartIntrusionAdjustment(0);
            pslm.setEndIntrusionAdjustment(0);
            pslm.getCurrentPV().getPage().fakeNonEmpty();
            if (fclm.getRangeStart() >= fclm.getContentElements().size()) {
                break;
            }
            checkPagePositionOnly();
            pslm.makeNewPage(false);
            pagesMade++;
            top = 0;
        }
        intrusionPending = false;
        pendingFloatClearance = 0;
        floatYOffset = 0;
        floatYShift = 0;
        floatTopY = 0;
        handleEndOfFloat(0);
        if (pagesMade > 0) {
            // the next list opens on the page left open, not the page this list began on
            pageObstacles.clear();
            pageProvider.setStartOfNextElementList(pslm.getCurrentPageNum(),
                    pslm.getCurrentPV().getCurrentSpan().getCurrentFlowIndex(), spanAllActive);
        }
    }

    /**
     * The position naming a block's child in the first of the following elements whose chain names one, skipping
     * those with no position below the block (fop/CR-067).
     * @param iter the elements after the one whose chain ended at the block
     * @param block the block
     * @return the block's position whose sub-position is the child's; or null where an element outside the block, or
     * the list's end, comes first
     */
    private static Position childNamedAfter(Iterator iter, LayoutManager block) {
        while (iter.hasNext()) {
            KnuthElement element = (KnuthElement) iter.next();
            Position position = element.getPosition();
            if (position == null || position instanceof SpaceResolver.SpaceHandlingPosition
                    || position instanceof SpaceResolver.SpaceHandlingBreakPosition
                    || element instanceof LeadingGlue) {
                continue;
            }
            Position q = position;
            while (q != null && q.getLM() != block) {
                q = q.getPosition() == q ? null : q.getPosition();
            }
            if (q == null) {
                return null;
            }
            if (q.getPosition() != null && q.getPosition() != q) {
                return q;
            }
        }
        return null;
    }

    /**
     * The flow's child after the one a layout manager lies in, or that child itself when it is the last
     * (fop/CR-024 §11.12).
     */
    private LayoutManager nextBlockOfFlowAfter(LayoutManager lm) {
        LayoutManager child = lm;
        while (child != null && child.getParent() != childFLM) {
            child = child.getParent();
        }
        if (child == null) {
            return null;
        }
        List<LayoutManager> children = childFLM.getChildLMs();
        int i = children.indexOf(child);
        return (i >= 0 && i + 1 < children.size()) ? children.get(i + 1) : child;
    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024): the breaking algorithm reached the start edge before an obstacle's
     * band. Nothing is drawn, the object being on the page already; the column is narrowed as the obstacle's side
     * rule asks, and the obstacle is handled from here as a float whose foot lies at the band's foot.
     */
    private void startObstacle(PageBreakingAlgorithm alg) {
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        obstacleFloat = true;
        int edgeY = pslm.getCurrentPV().getCurrentFlow().getBPD();
        for (int[] o : alg.takeArmedObstacles()) {
            addPageObstacleOnce(o);
        }
        // the obstacles beside the lines from this edge: those whose band begins at or above the top the edge was
        // taken for and ends below the edge (§11.8); the lines are narrowed by all of them until the next event,
        // the first foot among them or the first top below
        pendingFloatClearance = 0;
        // a paragraph a band pushes below it keeps its own share of the gap above it, not the space-after before it,
        // which stays above the band; at a page's top nothing precedes it (fop/CR-050, cr050-share p04; a frame's
        // band too, fop/CR-051, cr050-frame f02)
        clearanceGivenBack = edgeY > 0 ? alg.keptSpaceOfBlockBeforeEdge() : 0;
        try {
            continueBesideObstacles(alg, alg.getArmedTopInFlow(), edgeY, false);
        } finally {
            clearanceGivenBack = 0;
        }
    }

    /**
     * An end edge at the start of a list beside a band, nothing of which fits above the page's foot (fop/CR-098): the
     * lines are set back to the column's width, and the float ends at the page's foot, so that the list read again
     * from where it began starts there and its first box goes to the next page, as after fop/CR-036's edge before a
     * box crossing the foot. An anchored band whose holder the list holds is put off the page, as at any foot's edge.
     */
    private void endBandAtPageFoot(PageBreakingAlgorithm alg) {
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        pslm.setEndIntrusionAdjustment(0);
        pslm.setStartIntrusionAdjustment(0);
        edgeAtPageFoot = true;
        pendingFloatClearance = 0;
        int footY = alg.getFloatHeight() + floatYOffset;
        alg.deferUnreadAnchoredBands(alg.getBestFloatEdgeNode().position, footY);
        continueBesideObstacles(alg, footY, footY, true);
    }

    /**
     * From a height on the page, the obstacles beside the lines there decide how the content after the edge goes
     * on (§11.8, §11.14): none, and the next list is read as after a float's foot, the page's later tops pending;
     * a clearing one, and the content starts at the first height where none clears, every consecutive clearing
     * band skipped as one clearance (an edge forced by clear, fop/CR-022; ten letterhead frames with overlapping
     * bands lost the taller one at the first foot, corpus 6603); narrowing ones there, and a float is handled from
     * that height to the next event with their intrusions.
     *
     * @param alg the breaking algorithm, which holds the edge and the list it was taken in
     * @param top the top the edge was taken for, or the event's height at an end edge
     * @param y where the content after the edge lies, in the page
     * @param ending whether this is an end edge, whose float must end when nothing is beside the lines
     */
    private void continueBesideObstacles(PageBreakingAlgorithm alg, int top, int y, boolean ending) {
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        // every band begun by the content's height is beside the lines there, not only those at or above the
        // top the edge was taken for (frames anchored a few points apart, corpus 6603)
        top = Math.max(top, y);
        int[] active = activeObstaclesAt(top, y);
        int end = y;
        int firstClear = alg.firstBlockAfterEdgeClear();
        while (true) {
            if (active != null && active[2] == 0 && clearsSideOf(firstClear, active)) {
                // the first block after the edge clears a side a band there narrows: it goes below the band, as
                // a word processor sets the text after a clearing break. The breaking algorithm tests clear only
                // between two boxes of a list (fop/CR-022), so a clearing block opening the list read beside a
                // band was laid in it, where a band's event, another obstacle's top, took its edge right before
                // the block (fop/CR-080, Enterprise CR-001 §6.6 item 112: Word's round gold-w17, K3 and K4;
                // ndb a4a4ad540d). Every consecutive band on a side it names is cleared
                active = new int[] {active[0], active[1], 1};
            }
            if (active == null) {
                // a band whose top falls inside the first line after the edge is beside that line: its text
                // crosses the top, so it is no line in the gap above the band, and a clearing band there clears it
                // too (a 12pt line box over an 11.35pt gap between a letterhead's frames, corpus 6603; §11.18)
                int inside = obstacleTopInsideFirstLineAfter(alg, end);
                if (inside >= 0) {
                    top = inside;
                    active = activeObstaclesAt(inside, end);
                }
            }
            if (active != null && active[2] == 0 && end == y
                    && alg.firstBoxAfterEdgeFixedIPD() > columnWidthLessIntrusions(active)) {
                // the first box after the edge asks for more width than the room beside the band: a table of
                // fixed width, or a container, that a word processor sets below the object, as it sets a word
                // that does not fit. The band clears the column for it (§11.20); for a box after it the end edge
                // does the same (PageBreakingAlgorithm.overflowsBesideFloatAtNextBox)
                active = new int[] {active[0], active[1], 1};
            }
            if (active != null && active[2] == 0 && end == y && firstWordFitsNoRoom(alg, active)) {
                // the first line after the edge begins with a word wider than every segment beside the band but
                // not than the column: a word processor sets it on the first line below the object, the band's
                // lines left empty (Word's round-3 reading G, CR-024 §12.3: fb40's G2, a 200pt word opening the
                // paragraph). A word met later in the band ends it at the end edge before its line (the line's
                // CR-023 mark); this first line has no break before it in the list beside the band, and was laid
                // there over its segment (CR-024 §13.9 item 7)
                active = new int[] {active[0], active[1], 1};
            }
            if (active == null || active[2] == 0) {
                break;
            }
            int next = nextObstacleEventAfter(end == y ? top : end, end);
            if (next <= end) {
                break;
            }
            end = next;
            active = activeObstaclesAt(end, end);
        }
        int clearance = end - y;
        if (active == null) {
            // nothing beside the lines from the end of the clearance: the next list is read as after a float's
            // foot, with the page's later tops pending
            clearance = Math.max(0, clearance - clearanceGivenBack);
            nextEventIsTop = false;
            pendingFloatClearance += clearance;
            if (ending) {
                // the float ends at the event plus the clearance, measured from where it began
                pslm.recordEndOfFloat(y - floatYOffset + clearance);
            } else {
                // a start edge met while an earlier band is handled, in the list read again beside it: the band it
                // set stays narrowing the lines unless it is set back here, as an end edge sets it back before it comes
                // here, and the lines after were narrowed until a forced break (fop/CR-077, Enterprise CR-001 §6.6
                // item 110: two obstacles anchored in one paragraph on a page after the list's first)
                pslm.setStartIntrusionAdjustment(0);
                pslm.setEndIntrusionAdjustment(0);
                pslm.setBandSegments(null);
                floatYOffset = y;
                handleEndOfFloat(clearance);
            }
            return;
        }
        int next = nextObstacleEventAfter(end == y ? top : end, end);
        nextEventIsTop = isObstacleTop(next);
        pendingFloatClearance += clearance;
        pslm.setStartIntrusionAdjustment(active[0]);
        pslm.setEndIntrusionAdjustment(active[1]);
        // a band with text on both sides: its lines are laid in the free segments, published until the
        // intrusions next change (fop/CR-024 phase B)
        pslm.setBandSegments(segmentsOf(active));
        obstacleFloat = true;
        handleStartOfFloat(Math.max(0, next - end), end, 0, false);
        edgeHeightHoldsSpace = ending;
    }

    /**
     * Whether a block's clear names a side the obstacles beside the lines narrow (fop/CR-080).
     * @param clear the block's clear, {@link Constants#EN_NONE} for none
     * @param active the intrusions at the start and end sides, as {@link #activeObstaclesAt} gives them
     */
    private static boolean clearsSideOf(int clear, int[] active) {
        return clear == Constants.EN_BOTH || clear == Constants.EN_START && active[0] > 0
                || clear == Constants.EN_END && active[1] > 0;
    }

    /**
     * @return the top of the first obstacle below {@code y} when the first line after the edge, laid at {@code y},
     * has its text across it (§11.18); -1 when none, or when the line lies wholly above it
     */
    private int obstacleTopInsideFirstLineAfter(PageBreakingAlgorithm alg, int y) {
        int next = nextObstacleTopAfter(y);
        int textBottom = next < 0 ? 0 : alg.firstLineTextBottomAfterEdge();
        return textBottom > 0 && y + textBottom > next ? next : -1;
    }

    /**
     * Whether the first line after the edge begins with a run no break divides, its white space left out, that is
     * wider than the room beside the band, the widest segment, and no wider than the column (CR-024 §13.9 item 7).
     */
    private boolean firstWordFitsNoRoom(PageBreakingAlgorithm alg, int[] active) {
        int run = alg.firstRunAfterEdgeWidth();
        if (run <= 0) {
            return false;
        }
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        int column = pslm.getCurrentPV().getCurrentSpan().getColumnWidth();
        return run > columnWidthLessIntrusions(active) && run <= column;
    }

    /** @return the column's width less the start and end intrusions of the active obstacles (§11.20) */
    private int columnWidthLessIntrusions(int[] active) {
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
        return pslm.getCurrentPV().getCurrentSpan().getColumnWidth() - active[0] - active[1];
    }

    /** @return whether an obstacle of the page begins at the height (§11.8) */
    boolean isObstacleTop(int y) {
        for (int[] o : pageObstacles) {
            if (o[0] == y) {
                return true;
            }
        }
        return false;
    }

    /** @return whether the next event of the float being handled is an obstacle's top (§11.8) */
    boolean nextEventIsTop() {
        return nextEventIsTop;
    }

    /** @param top whether the next event of the float being handled is an obstacle's top (§11.8) */
    void setNextEventIsTop(boolean top) {
        nextEventIsTop = top;
    }

    /**
     * The narrowing the obstacles of the page ask for below a height: those whose band begins at or above
     * {@code top} and ends below {@code y}. The start and end intrusions are the largest of theirs, and the third
     * value is 1 when any of them clears the column (§11.8).
     * <p>Where one of them lets the lines run on both sides (fop/CR-024 phase B), the lines are laid in the free
     * segments beside them all ({@link Obstacle#freeSegments}): the intrusions are then the widest segment's, the
     * first of the widest on a tie, which is the room of a block that is no line; none at least
     * {@link Obstacle#MIN_SEGMENT} wide clears the column; and the segments follow the three values, their count
     * and then their edges in the column. Two obstacles on opposite sides so leave the room between them, where the
     * largest of their intrusions left a negative room that cleared the band (Enterprise CR-001 §6.6 item 63).</p>
     * @return the three values (and the segments), or null when no obstacle is beside the lines there
     */
    int[] activeObstaclesAt(int top, int y) {
        int start = 0;
        int end = 0;
        int clears = 0;
        boolean any = false;
        boolean bothSides = false;
        int columnWidth = 0;
        List<int[]> active = new ArrayList<int[]>();
        int bodyFoot = bodyFoot();
        for (int[] o : pageObstacles) {
            if (o[0] <= top && Math.min(o[1], bodyFoot) > y) {
                any = true;
                start = Math.max(start, o[2]);
                end = Math.max(end, o[3]);
                clears = Math.max(clears, o[4]);
                active.add(o);
                if (o.length >= Obstacle.ROW_LENGTH && o[Obstacle.ROW_BOTH_SIDES] == 1) {
                    bothSides = true;
                    columnWidth = o[Obstacle.ROW_COLUMN_WIDTH];
                }
            }
        }
        if (!any) {
            return null;
        }
        if (!bothSides || clears > 0) {
            return new int[] {start, end, clears};
        }
        int[] segments = Obstacle.freeSegments(active, columnWidth);
        if (segments.length == 0) {
            return new int[] {columnWidth, 0, 1};
        }
        int widest = 0;
        for (int i = 2; i < segments.length; i += 2) {
            if (segments[i + 1] - segments[i] > segments[widest + 1] - segments[widest]) {
                widest = i;
            }
        }
        int[] out = new int[4 + segments.length];
        out[0] = segments[widest];
        out[1] = columnWidth - segments[widest + 1];
        out[2] = 0;
        out[3] = segments.length / 2;
        System.arraycopy(segments, 0, out, 4, segments.length);
        return out;
    }

    /**
     * @param active what {@link #activeObstaclesAt} gave
     * @return the free segments it carries when there are two or more, as pairs of edges in the column, else null
     */
    private static int[] segmentsOf(int[] active) {
        if (active == null || active.length < 4 || active[2] != 0 || active[3] < 2) {
            return null;
        }
        int[] segments = new int[active.length - 4];
        System.arraycopy(active, 4, segments, 0, segments.length);
        return segments;
    }

    /**
     * The next height after {@code y} at which the obstacles beside the lines change: the lowest foot among those
     * active at {@code top} and below {@code y}, or the lowest top below {@code top}, whichever comes first (§11.8).
     * @return that height, or the page's height when nothing changes below
     */
    int nextObstacleEventAfter(int top, int y) {
        int next = Integer.MAX_VALUE;
        int bodyFoot = bodyFoot();
        for (int[] o : pageObstacles) {
            if (o[0] <= top && Math.min(o[1], bodyFoot) > y) {
                next = Math.min(next, Math.min(o[1], bodyFoot));
            } else if (o[0] > top) {
                next = Math.min(next, o[0]);
            }
        }
        if (next == Integer.MAX_VALUE) {
            next = pslm.getCurrentPV().getBodyRegion().getBPD();
        }
        return next;
    }

    /**
     * The body's foot, below which no band of the page is beside a line (fop/CR-094, Enterprise CR-001 §6.6 item
     * 124). A band crossing the foot was read as still beside the lines at the end edge the page's foot took
     * (fop/CR-036), and a float was begun there for the band's remaining height; the breaking algorithm caps a
     * float's height at the room left on the page, none, and a float height of 0 switches its rules off, so the rest
     * of the flow was laid narrowed with no foot, past the page and lost where widows and orphans let every line go
     * (docx4j-76's round regionobst2, rq03: four paragraphs on no page, nothing logged; in every 2.12 release).
     * Where they kept a line, each later line was taken beside a band of negative height down to its foot, and the
     * flow went on, on the same page, past its foot (rq01). Clipped, the edge at the foot ends what is beside the
     * lines there, and the content after it goes to the next page.
     * @return the height of the page's body region
     */
    private int bodyFoot() {
        return pslm.getCurrentPV().getBodyRegion().getBPD();
    }

    /** @return the lowest top of a page obstacle below the height, or -1 (§11.8) */
    int nextObstacleTopAfter(int y) {
        int next = -1;
        for (int[] o : pageObstacles) {
            if (o[0] > y && (next < 0 || o[0] < next)) {
                next = o[0];
            }
        }
        return next;
    }

    /** @param o an obstacle met while a float or another obstacle is on, added to the page's set (§11.8) */
    /** A row taken off the page's set: its obstacle is taken up again on a later page (fop/CR-084). */
    void removePageObstacle(int[] o) {
        pageObstacles.remove(o);
    }

    void addPageObstacle(int[] o) {
        pageObstacles.add(o);
    }

    /** A row added to the page's set unless it is there already, as a capped band's row may be (fop/CR-101). */
    private void addPageObstacleOnce(int[] o) {
        if (!pageObstacles.contains(o)) {
            pageObstacles.add(o);
        }
    }

    /** A fresh element list begins a new page or column: the page's obstacles are dropped (§11.8). */
    void clearPageObstacles() {
        pageObstacles.clear();
    }

    /** @return how far below the flow's height at its insertion the float being handled was placed (fop/CR-023) */
    protected int getFloatYShift() {
        return floatYShift;
    }

    protected int getFloatHeight() {
        return floatHeight;
    }

    protected int getFloatYOffset() {
        return floatYOffset;
    }

    protected boolean handlingEndOfFloat() {
        return handlingEndOfFloat;
    }

    protected void handleEndOfFloat(int fHeight) {
        handlingEndOfFloat = true;
        handlingStartOfFloat = false;
        floatHeight = fHeight;
        childFLM.handleFloatOff();
    }

    protected boolean handlingFloat() {
        return (handlingStartOfFloat || handlingEndOfFloat);
    }

    /** {@inheritDoc} */
    @Override
    protected int takeFloatClearance() {
        int clearance = pendingFloatClearance;
        pendingFloatClearance = 0;
        return clearance;
    }

    public int getOffsetDueToFloat() {
        handlingEndOfFloat = false;
        return floatHeight + floatYOffset;
    }

    /** @param space the space-before the block read again after an edge keeps (fop/CR-023 §11) */
    public void setKeptSpaceBefore(int space) {
        keptSpaceBefore = space;
    }

    /**
     * The height at which the list beside a float starts, its first block's kept space-before, measured from the
     * edge. The block draws that space (fop/CR-020), but the list read again holds no element for it, and the list
     * before ended at the edge, above it: uncounted, every height from this list on lay that far above the flow,
     * and the next offset float on the page was drawn that far too high (corpus 4083's B.6 table; fop/CR-023 §11).
     * An end edge's height holds the glue after it already (fop/CR-020), so an obstacle taken up there adds nothing.
     *
     * @return the height, 0 where the block keeps no space
     */
    public int getListStartAtFloatEdge() {
        return edgeHeightHoldsSpace ? 0 : keptSpaceBefore;
    }

    protected int handleFloatLayout(PageBreakingAlgorithm alg, int optimalPageCount, BlockSequence blockList,
            LayoutContext childLC) {
        pageBreakHandled = true;
        List firstElements = Collections.EMPTY_LIST;
        KnuthNode floatNode = alg.getBestFloatEdgeNode();
        int floatPosition = floatNode.position;
        KnuthElement floatElem = alg.getElement(floatPosition);
        Position positionAtBreak = floatElem.getPosition();
        if (alg.hasSplitEdge()) {
            // hook float-table-split (fop/CR-034): the edge lies before a floating table's anchor; the parts up to
            // it are added, the table's first parts drawn page by page (addAreasForFloats), and the anchor's block
            // is read again from its start on the page where the table ends
            addAreas(alg, optimalPageCount, blockList, blockList);
            noteCommittedTo(floatPosition);
            blockLists.clear();
            blockListIndex = -1;
            LayoutManager anchorLM = alg.getSplitAnchorLM();
            return getNextBlockList(childLC, Constants.EN_COLUMN, new Position(anchorLM), anchorLM, firstElements);
        }
        if (alg.hasListStartEdge()) {
            // hook anchored-drawing-band (fop/CR-050): the edge is this list's start, a page's top whose first line a
            // drawing's band meets. Nothing comes before it: the page is begun with the band known (addAreasForFloats,
            // startObstacle), and the list is read again from where it began, a flow child from its start (as the
            // split edge reads the anchor's block) or the position it was read again from
            UnequalColumnBalancer.ListOrigin origin = lastListOrigin;
            addAreas(alg, optimalPageCount, blockList, blockList);
            noteCommittedTo(floatPosition);
            blockLists.clear();
            blockListIndex = -1;
            if (origin.isRestart()) {
                return getNextBlockList(childLC, Constants.EN_COLUMN, origin.getPosition(), origin.getRestartLM(),
                        origin.getFirstElements());
            }
            LayoutManager lm = childFLM.getChildLMs().get(origin.getFlowChildIndex());
            listStartRestart = true;
            try {
                return getNextBlockList(childLC, Constants.EN_COLUMN, new Position(lm), lm, firstElements);
            } finally {
                listStartRestart = false;
            }
        }
        if (!(positionAtBreak instanceof SpaceResolver.SpaceHandlingBreakPosition)) {
            throw new UnsupportedOperationException("Don't know how to restart at position" + positionAtBreak);
        }
        /* Retrieve the original position wrapped into this space position */
        positionAtBreak = positionAtBreak.getPosition();
        addAreas(alg, optimalPageCount, blockList, blockList);
        // hook page-master-by-content: the elements read again after the float start in the part in force there
        noteCommittedTo(floatPosition);
        blockLists.clear();
        blockListIndex = -1;
        LayoutManager restartAtLM = null;
        if (positionAtBreak != null && positionAtBreak.getIndex() == -1) {
            if (positionAtBreak instanceof ListItemLayoutManager.ListItemPosition) {
                restartAtLM = positionAtBreak.getLM();
            } else if (floatElem.isForcedBreak() && positionAtBreak.getLM() != null
                    && positionAtBreak.getLM().getParent() == childFLM) {
                // the edge at a forced page break, the start of the page an obstacle's band covers (hook
                // obstacles-in-the-line, fop/CR-024 §11.5): the break belongs to the block that carries
                // break-before, so the content after the edge is that block, read again from its start, as a
                // restart for a change of width reads a block; the general case below would restart one level
                // inside it, which a consumer's line manager need not support
                restartAtLM = positionAtBreak.getLM();
            } else {
                Position position;
                Iterator iter = blockList.listIterator(floatPosition + 1);
                KnuthElement nextElement;
                // a Word line's leading behind the break belongs to the block before it, which it would read
                // again (fop/CR-031 §9)
                do {
                    nextElement = (KnuthElement) iter.next();
                    position = nextElement.getPosition();
                } while (position == null || position instanceof SpaceResolver.SpaceHandlingPosition
                        || position instanceof SpaceResolver.SpaceHandlingBreakPosition
                        && position.getPosition().getIndex() == -1
                        || nextElement instanceof LeadingGlue);
                // the manager the break belongs to, or the nearest of its ancestors that the next box's chain
                // passes through: the content after the edge is the chain's manager below it (a keep penalty
                // of an empty inline run before a nested block of the same paragraph, hook
                // obstacles-in-the-line, fop/CR-024 §11.12; Apache's own case is the manager itself)
                Position nextBox = position;
                LayoutManager surroundingLM = positionAtBreak.getLM();
                Position found = null;
                boolean self = false;
                for (LayoutManager a = surroundingLM; a != null && found == null; a = a.getParent()) {
                    for (Position q = nextBox; q != null; q = q.getPosition() == q ? null : q.getPosition()) {
                        if (q.getLM() == a) {
                            if (q.getPosition() != null && q.getPosition() != q) {
                                found = q;
                            } else if (a == surroundingLM) {
                                // the break's own manager holds the next box as its leaf: it reads itself again
                                // from the break (a line manager's breaks between sequences no longer come here,
                                // fop/CR-037)
                                self = true;
                            }
                            break;
                        }
                    }
                    if (self) {
                        break;
                    }
                }
                if (self && surroundingLM instanceof BlockStackingLayoutManager) {
                    // the next element's chain ends at the break's own block with no position below it: a child's
                    // element that carries none, as a line manager's anchor box for a float. A block reads itself
                    // again from a child, never from itself, so the child is the one its following elements name;
                    // where none does, the content after the edge is the next block (fop/CR-067)
                    found = childNamedAfter(iter, surroundingLM);
                    self = false;
                }
                if (found != null) {
                    restartAtLM = found.getPosition().getLM();
                } else if (self) {
                    restartAtLM = surroundingLM;
                } else {
                    restartAtLM = nextBlockOfFlowAfter(surroundingLM);
                    log.warn("A float's edge falls before a box outside the paragraph it ends; the content after"
                            + " the edge is read again from the next block");
                }
            }
        }
        int nextSequenceStartsOn = getNextBlockList(childLC, Constants.EN_COLUMN, positionAtBreak,
                restartAtLM, firstElements);
        return nextSequenceStartsOn;
    }

    protected void addAreasForFloats(PageBreakingAlgorithm alg, int startPart, int partCount,
            BlockSequence originalList, BlockSequence effectiveList, final LayoutContext childLC,
            int lastBreak, int startElementIndex, int endElementIndex) {
        FloatPosition pbp = alg.getFloatPosition();

        // Check the last break position for forced breaks
        int lastBreakClass;
        if (startElementIndex == 0) {
            lastBreakClass = effectiveList.getStartOn();
        } else {
            ListElement lastBreakElement = effectiveList.getElement(endElementIndex);
            if (lastBreakElement.isPenalty()) {
                KnuthPenalty pen = (KnuthPenalty) lastBreakElement;
                if (pen.getPenalty() == KnuthPenalty.INFINITE) {
                    /**
                     * That means that there was a keep.within-page="always", but that
                     * it's OK to break at a column. TODO The break class is being
                     * abused to implement keep.within-column and keep.within-page.
                     * This is very misleading and must be revised.
                     */
                    lastBreakClass = Constants.EN_COLUMN;
                } else {
                    lastBreakClass = pen.getBreakClass();
                }
            } else {
                lastBreakClass = Constants.EN_COLUMN;
            }
        }

        // the end of the new part
        endElementIndex = pbp.getLeafPos();

        // ignore the first elements added by the
        // PageSequenceLayoutManager
        startElementIndex += (startElementIndex == 0) ? effectiveList.ignoreAtStart : 0;

        log.debug("PLM> part: " + (startPart + partCount + 1) + ", start at pos " + startElementIndex
                + ", break at pos " + endElementIndex + ", break class = "
                + getBreakClassName(lastBreakClass));

        startPart(effectiveList, lastBreakClass, false);

        int displayAlign = getCurrentDisplayAlign();

        // The following is needed by SpaceResolver.performConditionalsNotification()
        // further down as there may be important Position elements in the element list trailer
        int notificationEndElementIndex = endElementIndex;
        // A float's edge is no break in the flow: the content goes on below the float on the same page, so
        // the space between the paragraph beside the float and the one below it is kept, not discarded as
        // at a page break. The notification runs to the last glue before the next box, which tells the edge's
        // break position it is no break and resolves that space (fop/CR-020).
        for (int i = endElementIndex + 1; i < effectiveList.size(); i++) {
            KnuthElement le = (KnuthElement) effectiveList.get(i);
            if (le.isBox() || le.isForcedBreak()) {
                break;
            } else if (le.isGlue()) {
                notificationEndElementIndex = i;
            }
        }

        // ignore the last elements added by the
        // PageSequenceLayoutManager
        endElementIndex -= (endElementIndex == (originalList.size() - 1)) ? effectiveList.ignoreAtEnd : 0;

        // ignore the last element in the page if it is a KnuthGlue
        // object
        if (((KnuthElement) effectiveList.get(endElementIndex)).isGlue()) {
            endElementIndex--;
        }

        // ignore KnuthGlue and KnuthPenalty objects
        // at the beginning of the line
        startElementIndex = alg.par.getFirstBoxIndex(startElementIndex);

        // an edge at the list's start has nothing before it, whatever element its node names (fop/CR-050)
        if (startElementIndex <= endElementIndex && !alg.hasListStartEdge()) {
            if (log.isDebugEnabled()) {
                log.debug("     addAreas from " + startElementIndex + " to " + endElementIndex);
            }
            // set the space adjustment ratio
            childLC.setSpaceAdjust(pbp.bpdAdjust);
            // add space before if display-align is center or bottom
            // add space after if display-align is distribute and
            // this is not the last page
            if (pbp.difference != 0 && displayAlign == Constants.EN_CENTER) {
                childLC.setSpaceBefore(pbp.difference / 2);
            } else if (pbp.difference != 0 && displayAlign == Constants.EN_AFTER) {
                childLC.setSpaceBefore(pbp.difference);
            }

            // the part up to an edge is the first of its list when the list began at the edge before, and takes
            // the clearance pending from that edge as an ordinary part does (AbstractBreaker.addAreas): without
            // this, in a chain of edges every clearance after the first was lost and the list's heights and the
            // areas drifted apart by it (corpus 6603's letterhead with top-and-bottom frames, fop/CR-024 §11.17)
            int floatClearance = takeFloatClearance();
            int spaceBeforeClearance = childLC.getSpaceBefore();
            if (floatClearance > 0) {
                childLC.setSpaceBefore(spaceBeforeClearance + floatClearance);
            }
            // Handle SpaceHandling(Break)Positions, see SpaceResolver!
            SpaceResolver.performConditionalsNotification(effectiveList, startElementIndex,
                    notificationEndElementIndex, lastBreak);
            // Add areas of lines, in the current page, before the float or during float
            addAreas(new KnuthPossPosIter(effectiveList, startElementIndex, endElementIndex + 1), childLC);
            if (floatClearance > 0) {
                childLC.setSpaceBefore(spaceBeforeClearance);
            }
            // add areas for the float, if applicable
            boolean placed = false;
            if (alg.hasSplitEdge()) {
                // hook float-table-split (fop/CR-034): the edge before a floating table's anchor
                drawSplitParts(alg, childLC);
                placed = true;
            } else if (alg.handlingStartOfFloat()) {
                for (int k = startElementIndex; k < endElementIndex + 1; k++) {
                    ListElement le = effectiveList.getElement(k);
                    if (le instanceof KnuthBlockBox) {
                        KnuthBlockBox kbb = (KnuthBlockBox) le;
                        // hook float-offset (fop/CR-023): each float's top in the page is the anchor block's top
                        // plus its own offset; the floats of one anchor are handled as one, from the first top
                        // to the lowest foot, and a float whose top lies below the anchor's first line keeps the
                        // lines up to the top full width, one inside that line intrudes now
                        int anchorTop = alg.getFloatAnchorTopInPage();
                        int firstShift = -1;
                        int lowestFoot = 0;
                        int yOffset = 0;
                        for (FloatContentLayoutManager fclm : kbb.getFloatContentLMs()) {
                            fclm.setTargetTop(anchorTop >= 0 && fclm.getFloatOffset() > 0
                                    ? anchorTop + fclm.getFloatOffset() : -1);
                            fclm.processAreas(childLC);
                            int shift = fclm.getFloatYShift();
                            firstShift = firstShift < 0 ? shift : Math.min(firstShift, shift);
                            lowestFoot = Math.max(lowestFoot, shift + fclm.getFloatHeight());
                            yOffset = fclm.getFloatYOffset();
                            placed = true;
                        }
                        if (placed) {
                            PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
                            obstacleFloat = false;
                            pslm.recordStartOfFloat(lowestFoot - firstShift, yOffset, firstShift,
                                    firstShift > 0 && firstShift >= alg.getFloatAnchorLineHeight());
                        }
                    }
                }
            }
            if (alg.handlingStartOfFloat() && intrusionPending && !placed) {
                // no anchor in this part: the algorithm reached a placed float's top (hook float-offset, fop/CR-023)
                resolvePendingIntrusion(alg);
            } else if (alg.handlingStartOfFloat() && !placed && alg.hasObstacleEdge()) {
                // the edge before an obstacle's band (hook obstacles-in-the-line, fop/CR-024)
                startObstacle(alg);
            } else if (placed) {
                // a float's edge taken while obstacles of the page were armed, the first page's scan taking them up
                // before the walk reached the float (§11.8): only an obstacle's own edge moved them to the page's
                // set, so they were lost, taken up and on no list, and the lines after the float's foot ran past
                // them (fop/CR-024 phase B: corpus 11741's page 14, a paragraph-anchored picture below a list
                // item's side float, gate b434). The page's set keeps them, and the list after the foot finds the
                // next top there, the band moved with its holder (moveAnchoredBands).
                for (int[] o : alg.takeArmedObstacles()) {
                    addPageObstacleOnce(o);
                }
            }
            if (alg.handlingEndOfFloat()) {
                PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
                pslm.setEndIntrusionAdjustment(0);
                pslm.setStartIntrusionAdjustment(0);
                // so too an edge before content that crosses the foot by the next legal break (fop/CR-098)
                edgeAtPageFoot = alg.firstBoxAfterEdgeCrossesPageFoot(floatYOffset) || alg.edgeBeforeCarriedContent();
                int effectiveFloatHeight = alg.getFloatHeight();
                // an edge forced by clear lies above the foot: the next part starts below it (fop/CR-022)
                pendingFloatClearance = alg.getFloatClearance();
                // the event this edge was taken for, in the page: the foot of what ended, or the top of the next
                // obstacle; the obstacles beside the lines below it, if any, go on from here (§11.8)
                int eventY = effectiveFloatHeight + floatYOffset;
                if (nextEventIsTop) {
                    // an obstacle's top, where the lines after the edge go on where they are (§11.8): where they lie
                    // below the top already, the space after the edge carrying the next line past it, the next list
                    // starts at the flow's height, not at the top. From the top, every height in it lay that far
                    // above its lines and a band's foot was reached that far late (fop/CR-080: gold-w17's K5,
                    // 13pt). The edge's own height is no measure of it: it holds the glue after the break, which
                    // the flow keeps where it is a paragraph's space-after (K5) and drops where it is the space
                    // between two blocks (ndb 559dcf675c, 6pt)
                    eventY = Math.max(eventY, pslm.getCurrentPV().getCurrentFlow().getBPD());
                }
                // drawings placed from their paragraphs armed in this list, whose top lies at or past the foot reached
                // first: taken up and on no list, they were lost at the foot, and the lines after it ran over them
                // (fop/CR-101, F4: bench 49fe5bd42a, an empty paragraph's four stacked bands read beside a header's
                // narrow box, its foot met before their top). The page's set keeps them, as for a float's edge above,
                // and the list after the foot finds the next top there. Other obstacles are left as they were: a
                // fixed box's band kept so restarts at its top, which adds the space before a line there (corpus
                // 4253, 22pt, where the lines past the box lie as Word's without its band)
                for (int[] o : alg.takeArmedObstacles()) {
                    if (o[0] >= eventY && alg.isArmedWordBand(o)) {
                        addPageObstacleOnce(o);
                    }
                }
                // an anchored band whose holder is not laid yet begins below the foot (fop/CR-024 phase B)
                alg.deferUnreadAnchoredBands(alg.getBestFloatEdgeNode().position, eventY);
                continueBesideObstacles(alg, eventY, eventY, true);
            }
            if (alg.handlingFloat()) {
                PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
                alg.relayFootnotes(pslm);
            }
        } else if (alg.hasSplitEdge()) {
            // the edge is the page's start, the anchor opening the page: the table's first part is drawn on this
            // page with nothing beside it (hook float-table-split, fop/CR-034)
            drawSplitParts(alg, childLC);
        } else if (alg.handlingStartOfFloat() && alg.hasObstacleEdge()) {
            // the edge is the page's start, whose band an obstacle covers: the new page is begun with nothing on
            // it, and the next list fills it with its lines narrowed (hook obstacles-in-the-line, fop/CR-024)
            startObstacle(alg);
        } else if (alg.carriesListToNextPage()) {
            // the edge is the start of a list beside a band, none of which fits above the page's foot
            // (fop/CR-098): nothing is added, the band ends at the page's foot, and the list, read again from where
            // it began (handleFloatLayout), opens the next page at its full width, its space-before discarded there
            endBandAtPageFoot(alg);
        } else {
            // no content for this part
            handleEmptyContent();
        }

        pageBreakHandled = true;
    }

    public void holdFootnotes(List fl, List<Integer> ll, int tfl, int ifl, boolean fp, boolean nf, int fnfi, int fli,
                              int fei, MinOptMax fsl, int pfli, int pfei, int pfb) {
        relayedFootnotesList = fl;
        relayedLengthList = ll;
        relayedTotalFootnotesLength = tfl;
        relayedInsertedFootnotesLength = ifl;
        relayedFootnotesPending = fp;
        relayedNewFootnotes = nf;
        relayedFirstNewFootnoteIndex = fnfi;
        relayedFootnoteListIndex = fli;
        relayedFootnoteElementIndex = fei;
        relayedFootnoteSeparatorLength = fsl;
        previousFootnoteListIndex = pfli;
        previousFootnoteElementIndex = pfei;
        relayedPageFootnoteBase = pfb;
    }

    public void retrieveFootones(PageBreakingAlgorithm alg) {
        if (relayedFootnotesList != null && relayedFootnotesList.size() > 0) {
            alg.loadFootnotes(relayedFootnotesList, relayedLengthList, relayedTotalFootnotesLength,
                    relayedInsertedFootnotesLength, relayedFootnotesPending, relayedNewFootnotes,
                    relayedFirstNewFootnoteIndex, relayedFootnoteListIndex, relayedFootnoteElementIndex,
                    relayedFootnoteSeparatorLength, previousFootnoteListIndex,
                    previousFootnoteElementIndex, relayedPageFootnoteBase);
            if (alg.handlingFloat()) {
                relayedFootnotesList = null;
                relayedLengthList = null;
                relayedTotalFootnotesLength = 0;
                relayedInsertedFootnotesLength = 0;
                relayedFootnotesPending = false;
                relayedNewFootnotes = false;
                relayedFirstNewFootnoteIndex = 0;
                relayedFootnoteListIndex = 0;
                relayedFootnoteElementIndex = -1;
                relayedFootnoteSeparatorLength = null;
                relayedPageFootnoteBase = 0;
            }
        }
    }

    protected void addAreas(PageBreakingAlgorithm alg, int startPart, int partCount,
                            BlockSequence originalList, BlockSequence effectiveList, final LayoutContext childLC) {
        super.addAreas(alg, startPart, partCount, originalList, effectiveList, childLC);
        if (!alg.handlingFloat()) {
            PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) getTopLevelLM();
            alg.relayFootnotes(pslm);
        }
    }
}
