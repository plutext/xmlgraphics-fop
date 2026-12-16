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
 * Apache FOP 2.11: hook page-master-by-content, a page's height asked for with the part of the page-sequence that
 * owns it, carried on the node that starts it (fop/CR-017); and a side float ends at the break before the first
 * line lying below its foot, the space between paragraphs counted, and not inside a table, which cannot be read
 * again from there (fop/CR-020); and a block-level FO whose clear names the side a float is on ends the float at the
 * break before it, its content starting at the float's foot (fop/CR-022); and hook float-offset, a float's start edge
 * at the first break after which a line would cross the float's top, `fox:float-offset` below its anchor block's top
 * (fop/CR-023), and a line that does not fit beside a float ends it, the line set at its foot (fop/CR-023 §4.2); and
 * hook column-widths, the parts held to a height while columns of unequal width are balanced (fop/CR-026 phase B);
 * and hook obstacles-in-the-line, an obstacle held by a box armed as a virtual float for the page the box lands on,
 * its start edge the first break before its band, a block's last line fitted above the band with the border and
 * padding the block closes with (fop/CR-024 phase A); and a line that does not fit the room beside an obstacle ends
 * the band at a boundary the orphans keep (fop/CR-031 §10); and a table wider than the room beside a side float ends
 * the float before it, as beside an obstacle (fop/CR-031 §11); and a table that would reach an offset float's top
 * takes the start edge before it through a keep-with-next (fop/CR-032); and a side float the page cannot hold below
 * its anchor moves to the next page with the anchor whatever its offset, where only an offset float did (fop/CR-033);
 * and hook float-table-split, a floating table the page cannot hold below its anchor split at the float's start edge
 * before the anchor, the edge the last legal break before it or the page's start (fop/CR-034); and the space
 * resolver's auxiliary box read past when the box after a break is looked for (fop/CR-032, 4083's B.6), and when
 * the gap before an offset float's anchor is read, so that a bordered anchor's space-before counts (fop/CR-023 §10);
 * and a list beside a float started at the space its first block keeps (fop/CR-023 §11); and the edge taken before a
 * box beside a float that would cross the page's foot (fop/CR-036); and a side float's end edge taken at a keep of
 * class line, and before an anchored box's empty holder, which goes with what follows it (fop/CR-038); and the content
 * read again after a float's foot counts only the footnotes of the float's page, not those of the pages before it
 * since the element list began (fop/CR-040), and their separator (fop/CR-041); and an obstacle's room kept with its
 * row, for a band with text on both sides; an anchored obstacle whose band would cross the page's foot moved with
 * its paragraph, the page's top in a list read again after a foot, and an anchored band moved with its holder; a list
 * item's step of no height read past for an edge, and the first run after an edge measured (fop/CR-024 phase B);
 * and hook anchored-drawing-band, a word processor's drawing placed once, kept below the flow's top, its band
 * meeting the page's first line, and a paragraph's drawings placed in turn (fop/CR-050); and a paragraph an
 * unmarked band pushes below it keeps only its share of the gap (fop/CR-051); and a page's start an obstacle's edge
 * only where the content after it can be read again, and a deferred drawing's holder read before its index is
 * cleared (fop/CR-052); and a box whose footnotes were never laid out, in a block-container's own breaker, passed
 * over (fop/CR-054); and a deferred band's landing page is found with the box measured from the page's top, not
 * from a list's start mid-page (fop/CR-060); and an empty page's node, made where content would overflow, holds its
 * previous node's footnotes, and a part read after a restart that removed every footnote list reads none (fop/CR-061);
 * and the nodes and element indexes kept here moved on with their elements where an element is inserted at the
 * paragraph's head (fop/CR-063); and a float's anchor that opens its block takes the edge right before that block,
 * a keep there giving way, and is read again from its own block, so that a float, or what is kept to it, is never
 * left undrawn (fop/CR-072); and an obstacle anchored in its paragraph measured against its column's own width, the box
 * in hand armed before the first page's scan arms the boxes after it (fop/CR-079); and the clear of the first block
 * after an edge (fop/CR-080); and Word mode's leading below a page's last line counted where the page places
 * footnotes (fop/CR-078); and a page-anchored obstacle's band meeting the page's first line taking the page's start
 * as its edge once the page's other obstacles are armed, and a list read again from its start counting from where it
 * began (fop/CR-081); and an anchored object's zero-height holder read past at the page-foot test of an end edge, so
 * the holder goes with its line, and a page-anchored obstacle whose holder lands on a later page than it was taken
 * up for taken up again there (fop/CR-084); and the page's foot read in a list beside a band, the end edge taken at
 * the last legal break whose content fits above it, and the page ended at the list's start where none does
 * (fop/CR-098); and, for a list read on demand, the footnote separator's length set while the list is walked and the
 * scan for unread anchored bands bounded by what it must collect (fop/CR-099); hook obstacle-keep-on-page, a drawing
 * placed from its paragraph moved up to end on the body's or the paper's foot, and sent on with its paragraph only
 * where its paragraph's first line falls in its band at the foot, moved up there or clearing the column (fop/CR-100,
 * §7); and a drawing placed from its paragraph not placed by the first page's scan from a holder past a band's foot,
 * taken up again on the page its holder lands on, its paragraph's origin recorded where it is settled, and a capped
 * band's row kept in the armed set (fop/CR-101); a kept drawing moved up no further than its anchor's first line,
 * and not moved onto a page its anchor's first line lies past (fop/CR-102); and a Word-mode line whose box leaves its
 * leading out read at a float's or a band's foot from the box's top, not a space-after above it (fop/CR-104). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.fop.area.PageViewport;
import org.apache.fop.fo.Constants;
import org.apache.fop.fo.FONode;
import org.apache.fop.fo.FObj;
import org.apache.fop.fo.flow.Block;
import org.apache.fop.fo.flow.BlockContainer;
import org.apache.fop.fo.flow.ListBlock;
import org.apache.fop.fo.flow.table.Table;
import org.apache.fop.fo.properties.CommonBorderPaddingBackground;
import org.apache.fop.layoutmgr.AbstractBreaker.FloatPosition;
import org.apache.fop.layoutmgr.AbstractBreaker.PageBreakPosition;
import org.apache.fop.layoutmgr.WhitespaceManagementPenalty.Variant;
import org.apache.fop.layoutmgr.inline.LineLayoutManager;
import org.apache.fop.layoutmgr.inline.WordLineLayoutManager;
import org.apache.fop.layoutmgr.list.ListItemLayoutManager;
import org.apache.fop.layoutmgr.word.LeadingGlue;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;
import org.apache.fop.traits.MinOptMax;
import org.apache.fop.util.ListUtil;

// CSOFF: InnerAssignment

class PageBreakingAlgorithm extends BreakingAlgorithm {

    /** the logger for the class */
    private static Log log = LogFactory.getLog(PageBreakingAlgorithm.class);

    private final LayoutManager topLevelLM;
    private final PageProvider pageProvider;
    private final PageBreakingLayoutListener layoutListener;
    /** List of PageBreakPosition elements. */
    private LinkedList<PageBreakPosition> pageBreaks;

    /** Footnotes which are cited between the currently considered active node (previous
     * break) and the current considered break. Its type is
     * List&lt;List&lt;KnuthElement&gt;&gt;, it contains the sequences of KnuthElement
     * representing the footnotes bodies.
     */
    private List<List<KnuthElement>> footnotesList;
    /** Cumulated bpd of unhandled footnotes. */
    private List<Integer> lengthList;
    /** Length of all the footnotes which will be put on the current page. */
    private int totalFootnotesLength;
    /**
     * Length of all the footnotes which have already been inserted, up to the currently
     * considered element. That is, footnotes from the currently considered page plus
     * footnotes from its preceding pages.
     */
    private int insertedFootnotesLength;

    /** True if footnote citations have been met since the beginning of the page sequence. */
    private boolean footnotesPending;
    /** True if the elements met after the previous break point contain footnote citations. */
    private boolean newFootnotes;
    /** Index of the first footnote met after the previous break point. */
    private int firstNewFootnoteIndex;
    /** Index of the last footnote inserted on the current page. */
    private int footnoteListIndex;
    /** Index of the last element of the last footnote inserted on the current page. */
    private int footnoteElementIndex = -1;

    // demerits for a page break that splits a footnote
    private final int splitFootnoteDemerits = 5000;
    // demerits for a page break that defers a whole footnote to the following page
    private final int deferredFootnoteDemerits = 10000;
    private MinOptMax footnoteSeparatorLength;

    // the method noBreakBetween(int, int) uses these variables
    // to store parameters and result of the last call, in order
    // to reuse them and take less time
    private int storedPrevBreakIndex = -1;
    private int storedBreakIndex = -1;
    private boolean storedValue;

    //Controls whether overflows should be warned about or not
    private boolean autoHeight;

    //Controls whether a single part should be forced if possible (ex. block-container)
    private boolean favorSinglePart;

    private int ipdDifference;
    private KnuthNode bestNodeForIPDChange;
    /** Hook column-widths (fop/CR-026 phase B): a height the parts are held to, 0 for none. */
    private int balancingCap;
    private boolean capLastColumn;
    public KnuthNode bestNodeForLastPage;

    //Used to keep track of switches in keep-context
    private int currentKeepContext = Constants.EN_AUTO;
    private KnuthNode lastBeforeKeepContextSwitch;

    // just one float for now...
    private boolean handlingStartOfFloat;
    private boolean handlingEndOfFloat;
    private int floatHeight;
    /** The content height at the float's edge, up to the first box below the float (fop/CR-020). */
    private int floatEdgeWidth;
    /** Where the next box's line box begins, as a word processor draws it, relative to the box's top (CR-024 §11.3). */
    private int floatEdgeTextOffset;
    private int floatClearance; // fop/CR-022
    /** fop/CR-023: an offset float's top in list coordinates while its intrusion waits for it, else -1. */
    private int pendingFloatTop = -1;
    /** fop/CR-023: the height of the anchor's first line, the one the float's area is placed before. */
    private int floatAnchorLineHeight;
    /** fop/CR-023: the anchor block's top, in list coordinates, for the floats whose start edge is being taken. */
    private int floatAnchorListTop = -1;
    /** fop/CR-023: the foot of the offset float whose start edge is being taken, in list coordinates. */
    private int floatStartListBottom;
    /** fop/CR-023: whether that float, with its offset, fits a page of its own; if not, no page is refused for it. */
    private boolean floatFitsAnEmptyPage;
    /** fop/CR-023: the top of the float whose start edge is being taken, in list coordinates, else -1. */
    private int floatStartListTop = -1;
    /** fop/CR-023: the anchor block's top in the page when an offset float's start edge is taken; -1 otherwise. */
    private int floatAnchorTopInPage = -1;
    private int edgeElementIdx = -1; // fop/CR-022: the legal break under consideration while a float is on
    // hook obstacles-in-the-line (fop/CR-024): the obstacle armed at the box holding it, taken up at the edge
    // before its band as a float whose area is already drawn
    private Obstacle armedObstacle;
    private int armedTop;
    /** The obstacles armed for the page, in its flow coordinates (§11.8): top, foot, intrusions, clears. */
    private final List<int[]> armedObstacles = new ArrayList<int[]>();
    /** The rows of armedObstacles that are word processor's drawings placed from their paragraphs (fop/CR-101, F4). */
    private final java.util.Set<int[]> armedWordBands
            = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<int[], Boolean>());
    /** fop/CR-024 phase B: the top given an anchored band whose holder is unread below a foot, off every page */
    private static final int UNREAD_BAND = Integer.MAX_VALUE / 4;
    /** The top, in the page, that the pending edge is taken for (§11.8). */
    private int armedTopInFlow;
    /** Whether the pending edge is an obstacle's, not an offset float's (fop/CR-024). */
    private boolean obstacleEdge;
    /** Whether this list's widths are the page's flow heights (a list after a float's foot) (fop/CR-024). */
    private boolean listInFlowCoordinates;
    /** Whether the float being handled ends at an obstacle's top, where the lines beside it change (§11.8). */
    private boolean floatEndsAtTop;
    /** Whether the list's first page has been scanned for the obstacles its boxes hold (§11.8). */
    private boolean obstaclesScanned;
    /** The flow's height on its page where this list starts, when the list starts mid-page (fop/CR-024). */
    private int listStartFlowY;
    /**
     * The width count this list's reading begins with, as initialize set it: a list after a float's foot counts
     * from the flow's height there, the list's start node from 0 (fop/CR-081).
     */
    private int listStartTotalWidth;
    /** The page start a band meeting its first line asks to be the edge, taken once the page is armed (CR-081). */
    private KnuthNode pageTopEdgeWanted;
    /** The lowest top among the bands that ask for the page-top edge, in the page's flow (CR-081). */
    private int pageTopWantedInFlow;
    /** Whether the obstacles of a page's boxes are being armed ahead of the walk (CR-081). */
    private boolean scanningPage;
    /** The page start to read the elements again from, for an obstacle whose band begins above its box (fop/CR-024). */
    private KnuthNode rewindTo;
    // hook anchored-drawing-band (fop/CR-050)
    /** The highest top, in the page's flow, of the bands of word processors' drawings armed in this reading. They
     *  apply from the list after their edge, so a drawing whose holder lies below one waits for that list. */
    private int wordBandTopInFlow = Integer.MAX_VALUE;
    /** Whether the page breaker can read this list again from where it began, for an edge at its start. */
    private boolean listRestartable;
    /** Whether the edge is this list's start: a page's top whose first line a drawing's band meets. */
    private boolean listStartEdge;
    // fop/CR-098 (Enterprise CR-001 §6.6 item 124, fault 2): the page's foot read in a list beside a band
    /** Whether a legal break of this list beside a band has been read: its first decides whether any fits. */
    private boolean besideBreakSeen;
    /** Whether the edge is this list's start because nothing of it fits above the page's foot beside the band. */
    private boolean carriedAtListStart;
    /** Whether the end edge was taken because the content up to the next legal break crosses the page's foot. */
    private boolean edgeBeforeCarriedContent;
    // hook float-table-split (fop/CR-034): a floating table the page cannot hold below its anchor is split, its
    // first part on this page with nothing beside it and the anchor on the page where the table ends
    /** The last legal break seen, and the content height there, for the edge before the anchor. */
    private int lastLegalBreakIdx = -1;
    private int lastLegalBreakWidth;
    /** The float whose table may be split, armed at its anchor box; null for any other float. */
    private FloatContentLayoutManager splitFloat;
    /** The flow's child holding the anchor, read again from its start after the split edge. */
    private LayoutManager splitAnchorLM;
    /** The last legal break before the anchor box, and the content height there. */
    private int preAnchorBreakIdx = -1;
    private int preAnchorBreakWidth;
    /** Whether the edge node is the split edge, before the anchor, not an edge after it. */
    private boolean splitEdge;
    // fop/CR-072: where the anchor opens its block (a flow child), the break right before that block, whatever its
    // penalty, and the totals there; -1 where the anchor's block has content before it or opens the list
    private int anchorBlockEdgeIdx = -1;
    private int anchorBlockEdgeWidth;
    private int anchorBlockEdgeStretch;
    private int anchorBlockEdgeShrink;
    /** The anchor block's top in the page, for the split edge's page. */
    private int splitAnchorTopInPage;
    // hook obstacles-in-the-line (fop/CR-024 §11.5): an obstacle whose band, clearing the column, would push the
    // box that holds it past the page's foot: the page breaks before the box, and the obstacle is taken up on
    // the page the box lands on
    private Obstacle deferredObstacle;
    /** hook obstacle-keep-on-page (fop/CR-100): the page a kept drawing's band ends, its top a foot there, or null */
    private KnuthNode keptFootPageStart;
    /** fop/CR-100: that band's top, in the list's heights */
    private int keptFootTop;
    /** fop/CR-100: the index of the drawing's holder; the page's breaks after it end above the band */
    private int keptFootFrom;
    private int deferredBoxIndex = -1;
    private int deferredBoxWidth;
    private int deferredBandHeight;
    private int deferredBandBottomInPage;
    private int[] deferredIntrusions;
    /** fop/CR-024 phase B: a deferred obstacle relative to its box, the band's top from the box, and its row's
     *  room, side rule and column; null for a page-relative clearing band */
    private int[] deferredFromBox;
    private KnuthNode bestFloatEdgeNode;
    private FloatPosition floatPosition;
    private int previousFootnoteListIndex = -2;
    private int previousFootnoteElementIndex = -2;
    private boolean relayingFootnotes;
    /**
     * The length of the footnotes inserted before the page the relayed footnotes are on began, from the start of the
     * element list they were counted in: what is left of insertedFootnotesLength is that page's own (fop/CR-040).
     */
    private int pageFootnoteBase;
    /**
     * The footnotes of a float's page counted in the width this list starts with, after the float's foot: the page
     * the list's first node begins has them, and their separator (fop/CR-041).
     */
    private int floatPageFootnotes;
    private LayoutContext childLC;

    /**
     * Construct a page breaking algorithm.
     * @param topLevelLM the top level layout manager
     * @param pageProvider the page provider
     * @param layoutListener the layout listener
     * @param alignment     alignment of the paragraph/page. One of {@link Constants#EN_START},
     *                  {@link Constants#EN_JUSTIFY}, {@link Constants#EN_CENTER},
     *                  {@link Constants#EN_END}.
     *                  For pages, {@link Constants#EN_BEFORE} and {@link Constants#EN_AFTER}
     *                  are mapped to the corresponding inline properties,
     *                  {@link Constants#EN_START} and {@link Constants#EN_END}.
     * @param alignmentLast alignment of the paragraph's last line
     * @param footnoteSeparatorLength length of footnote separator
     * @param partOverflowRecovery  {@code true} if too long elements should be moved to
     *                              the next line/part
     * @param autoHeight true if auto height
     * @param favorSinglePart true if favoring single part
     * @see BreakingAlgorithm
     */
    public PageBreakingAlgorithm(LayoutManager topLevelLM,
                                 PageProvider pageProvider,
                                 PageBreakingLayoutListener layoutListener,
                                 int alignment, int alignmentLast,
                                 MinOptMax footnoteSeparatorLength,
                                 boolean partOverflowRecovery, boolean autoHeight,
                                 boolean favorSinglePart, LayoutContext childLC) {
        super(alignment, alignmentLast, true, partOverflowRecovery, 0);
        this.topLevelLM = topLevelLM;
        this.pageProvider = pageProvider;
        this.layoutListener = layoutListener;
        best = new BestPageRecords();
        this.footnoteSeparatorLength = footnoteSeparatorLength;
        this.autoHeight = autoHeight;
        this.favorSinglePart = favorSinglePart;
        this.childLC = childLC;
    }

    /**
     * This class represents a feasible breaking point
     * with extra information about footnotes.
     */
    protected class KnuthPageNode extends KnuthNode {

        /** Additional length due to already inserted footnotes. */
        public int insertedFootnotes;

        /** Total length of the footnotes. */
        public int totalFootnotes;

        /** Index of the last inserted footnote. */
        public int footnoteListIndex;

        /** Index of the last inserted element of the last inserted footnote. */
        public int footnoteElementIndex;

        /**
         * Hook page-master-by-content: the part owning the page the part starting at this node lies on, and
         * whether that page is the part's first; null without parts.
         */
        PageOwnership.Part pageOwner;
        boolean opensOwner;

        /**
         * Pending variants of dynamic contents that were evaluated WRT this node.
         * When computing page difference for a break element, the total width of these variants
         * will be added to 'actualWidth'.
         */
        private final List<Variant> pendingVariants = new ArrayList<Variant>();
        private int totalVariantsWidth;

        public KnuthPageNode(int position,
                             int line, int fitness,
                             int totalWidth, int totalStretch, int totalShrink,
                             int insertedFootnotes, int totalFootnotes,
                             int footnoteListIndex, int footnoteElementIndex,
                             double adjustRatio, int availableShrink, int availableStretch,
                             int difference, double totalDemerits, KnuthNode previous) {
            super(position, line, fitness,
                  totalWidth, totalStretch, totalShrink,
                  adjustRatio, availableShrink, availableStretch,
                  difference, totalDemerits, previous);
            this.totalFootnotes = totalFootnotes;
            this.insertedFootnotes = insertedFootnotes;
            this.footnoteListIndex = footnoteListIndex;
            this.footnoteElementIndex = footnoteElementIndex;
        }

        public void addVariant(Variant variant) {
            pendingVariants.add(variant);
            totalVariantsWidth += variant.width;
        }

    }

    /**
     * this class stores information about how the nodes
     * which could start a line ending at the current element
     */
    protected class BestPageRecords extends BestRecords {

        private final int[] bestInsertedFootnotesLength = new int[4];
        private final int[] bestTotalFootnotesLength = new int[4];
        private final int[] bestFootnoteListIndex = new int[4];
        private final int[] bestFootnoteElementIndex = new int[4];

        @Override
        public void addRecord(double demerits, KnuthNode node, double adjust,
                              int availableShrink, int availableStretch,
                              int difference, int fitness) {
            super.addRecord(demerits, node, adjust,
                            availableShrink, availableStretch,
                            difference, fitness);
            bestInsertedFootnotesLength[fitness] = insertedFootnotesLength;
            bestTotalFootnotesLength[fitness] = totalFootnotesLength;
            bestFootnoteListIndex[fitness] = footnoteListIndex;
            bestFootnoteElementIndex[fitness] = footnoteElementIndex;
        }

        public int getInsertedFootnotesLength(int fitness) {
            return bestInsertedFootnotesLength[fitness];
        }

        public int getTotalFootnotesLength(int fitness) {
            return bestTotalFootnotesLength[fitness];
        }

        public int getFootnoteListIndex(int fitness) {
            return bestFootnoteListIndex[fitness];
        }

        public int getFootnoteElementIndex(int fitness) {
            return bestFootnoteElementIndex[fitness];
        }


    }

    /** {@inheritDoc} */
    @Override
    protected void initialize() {
        super.initialize();
        pageTopEdgeWanted = null;
        insertedFootnotesLength = 0;
        pageFootnoteBase = 0;
        floatPageFootnotes = 0;
        footnoteListIndex = 0;
        footnoteElementIndex = -1;
        if (topLevelLM instanceof PageSequenceLayoutManager) {
            PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) topLevelLM;
            boolean spanAll = childLC != null && childLC.getCurrentSpan() == Constants.EN_ALL;
            if (pslm.handlingStartOfFloat() || pslm.handlingEndOfFloat() || spanAll) {
                pslm.retrieveFootnotes(this);
            }
            if (pslm.handlingStartOfFloat()) {
                // the first block's kept space-before lies between the edge and this list's first box, and no
                // element here holds it (fop/CR-023 §11)
                totalWidth += pslm.getListStartAtFloatEdge();
                if (pslm.intrusionPending()) {
                    // hook float-offset (fop/CR-023): the float's area is placed, its top the shift below this
                    // list's start; the lines keep the full width until one would cross it, where the
                    // intrusion starts (considerLegalBreak, startPendingFloat)
                    pendingFloatTop = pslm.getFloatYShift();
                } else {
                    // the foot is the float's height below its top, which lies the shift below the break that
                    // started the intrusion, where this list starts (fop/CR-023)
                    floatHeight = Math.min(pslm.getFloatHeight() + pslm.getFloatYShift(),
                            lineWidth - pslm.getFloatYOffset());
                    // this list starts at the float's start edge, that far down the page (fop/CR-024)
                    listStartFlowY = pslm.getFloatYOffset();
                    floatEndsAtTop = pslm.nextEventIsTop();
                }
            }
            if (pslm.handlingEndOfFloat()) {
                // the footnotes on the float's page lie below it: the relayed length less what the pages before
                // it hold, which counted from the start of the list the footnotes were relayed from, pages earlier
                // where that list began on an earlier page (fop/CR-040; Apache counted the whole length, and the
                // page ended early by the earlier pages' footnotes: corpus 2451 at gate b422, Enterprise CR-001
                // §6.6 item 67)
                floatPageFootnotes = insertedFootnotesLength - pageFootnoteBase;
                totalWidth += pslm.getOffsetDueToFloat() + floatPageFootnotes;
                // this list starts at the float's foot, where its width count begins (fop/CR-024)
                listStartFlowY = totalWidth;
                listInFlowCoordinates = true;
            } else if (spanAll) {
                totalWidth += insertedFootnotesLength;
            }
            if (listInFlowCoordinates && !handlingStartOfFloat && pendingFloatTop < 0) {
                // a list after a float's foot, on the same page: an obstacle of the page taken up already whose
                // band begins below the foot has the edge before it pending from its top (§11.8). A list beside a
                // float runs to the next event itself, and a fresh list begins a new page or column.
                moveAnchoredBands(pslm);
                int next = pslm.nextObstacleTopAfter(listStartFlowY);
                if (next >= 0) {
                    pendingFloatTop = next;
                    armedTop = next;
                    armedTopInFlow = next;
                    obstacleEdge = true;
                }
            } else if (!pslm.handlingStartOfFloat() && !listInFlowCoordinates) {
                // a fresh list begins a new page or column (a forced break, a change of width): the obstacles
                // taken up on the page before are not its, whatever page the breaker has open (gate b246 on r36:
                // a probe's cases separated by page breaks, each case's picture found pending at the top of the
                // next case's list, which then broke after its first line)
                pslm.clearPageObstacles();
            }
        }
        listStartTotalWidth = totalWidth;
    }

    /**
     * Overridden to defer a part to the next page, if it
     * must be kept within one page, but is too large to fit in
     * the last column.
     * {@inheritDoc}
     */
    @Override
    protected KnuthNode recoverFromTooLong(KnuthNode lastTooLong) {

        if (log.isDebugEnabled()) {
            log.debug("Recovering from too long: " + lastTooLong);
            log.debug("\tlastTooShort = " + getLastTooShort());
            log.debug("\tlastBeforeKeepContextSwitch = " + lastBeforeKeepContextSwitch);
            log.debug("\tcurrentKeepContext = "
                      + AbstractBreaker.getBreakClassName(currentKeepContext));
        }

        if (lastBeforeKeepContextSwitch == null
                || currentKeepContext == Constants.EN_AUTO) {
            return withPreviousFootnotes(super.recoverFromTooLong(lastTooLong));
        }

        KnuthNode node = lastBeforeKeepContextSwitch;
        lastBeforeKeepContextSwitch = null;
        // content would overflow, insert empty page/column(s) and try again
        while (!pageProvider.endPage(node.line - 1)) {
            log.trace("Adding node for empty column");
            node = withPreviousFootnotes(createNode(
                    node.position,
                    node.line + 1, 1,
                    0, 0, 0,
                    0, 0, 0,
                    0, 0, node));
        }
        return node;
    }

    /**
     * An empty page's node, made where content would overflow, lies at its previous node's position, and its
     * footnotes are its previous node's: those cited up to there, and those placed up to there, the empty page holding
     * none. Made with the algorithm's current state, it carried the footnotes cited since, after its position. A
     * restart from it removes the note lists met after the position and takes the node's total back: the total held
     * the removed notes' length, and the notes read again were counted a second time. With every list placed, the
     * page breaker still found a length left to place, and the footnote split read past the last list
     * ({@code IndexOutOfBoundsException} in {@code getFootnoteList}; docx4j CR-089 round 4's AD, seven corpus
     * documents, four of them on Apache FOP 2.12 too; fop/CR-061).
     */
    @Override
    protected List<KnuthNode> nodesKeptAtInsertion() {
        // the nodes this algorithm keeps across an overflow's recovery, moved on with their elements (fop/CR-063)
        return Arrays.asList(bestNodeForIPDChange, bestNodeForLastPage, lastBeforeKeepContextSwitch, rewindTo,
                bestFloatEdgeNode);
    }

    @Override
    protected void elementInsertedAtHead() {
        super.elementInsertedAtHead();
        // and the element indexes it keeps (fop/CR-063)
        storedPrevBreakIndex = movedOn(storedPrevBreakIndex);
        storedBreakIndex = movedOn(storedBreakIndex);
        edgeElementIdx = movedOn(edgeElementIdx);
        lastLegalBreakIdx = movedOn(lastLegalBreakIdx);
        preAnchorBreakIdx = movedOn(preAnchorBreakIdx);
        anchorBlockEdgeIdx = movedOn(anchorBlockEdgeIdx);
        deferredBoxIndex = movedOn(deferredBoxIndex);
    }

    private static int movedOn(int elementIndex) {
        return elementIndex < 0 ? elementIndex : elementIndex + 1;
    }

    private static KnuthNode withPreviousFootnotes(KnuthNode node) {
        if (node instanceof KnuthPageNode && node.previous instanceof KnuthPageNode) {
            KnuthPageNode page = (KnuthPageNode) node;
            KnuthPageNode previous = (KnuthPageNode) node.previous;
            page.totalFootnotes = previous.totalFootnotes;
            page.insertedFootnotes = previous.insertedFootnotes;
            page.footnoteListIndex = previous.footnoteListIndex;
            page.footnoteElementIndex = previous.footnoteElementIndex;
        }
        return node;
    }

    /**
     * Compare two KnuthNodes and return the node with the least demerit.
     *
     * @param node1 The first knuth node.
     * @param node2 The other knuth node.
     * @return the node with the least demerit.
     */
    @Override
    protected KnuthNode compareNodes(KnuthNode node1, KnuthNode node2) {

        /* if either node is null, return the other one */
        if (node1 == null || node2 == null) {
            return (node1 == null) ? node2 : node1;
        }

        /* if either one of the nodes corresponds to a mere column-break,
         * and the other one corresponds to a page-break, return the page-break node
         */
        if (pageProvider != null) {
            if (pageProvider.endPage(node1.line - 1)
                    && !pageProvider.endPage(node2.line - 1)) {
                return node1;
            } else if (pageProvider.endPage(node2.line - 1)
                    && !pageProvider.endPage(node1.line - 1)) {
                return node2;
            }
        }

        /* all other cases: use superclass implementation */
        return super.compareNodes(node1, node2);
    }

    /** {@inheritDoc} */
    @Override
    protected KnuthNode createNode(int position,
                                   int line, int fitness,
                                   int totalWidth, int totalStretch, int totalShrink,
                                   double adjustRatio, int availableShrink, int availableStretch,
                                   int difference, double totalDemerits, KnuthNode previous) {
        KnuthPageNode node = new KnuthPageNode(position, line, fitness,
                                 totalWidth, totalStretch, totalShrink,
                                 insertedFootnotesLength, totalFootnotesLength,
                                 footnoteListIndex, footnoteElementIndex,
                                 adjustRatio, availableShrink, availableStretch,
                                 difference, totalDemerits, previous);
        assignPageOwner(node, previous);
        return node;
    }

    /** {@inheritDoc} */
    @Override
    protected KnuthNode createNode(int position, int line, int fitness,
                                   int totalWidth, int totalStretch, int totalShrink) {
        KnuthPageNode node = new KnuthPageNode(position, line, fitness,
                                 totalWidth, totalStretch, totalShrink,
                                 ((BestPageRecords) best).getInsertedFootnotesLength(fitness),
                                 ((BestPageRecords) best).getTotalFootnotesLength(fitness),
                                 ((BestPageRecords) best).getFootnoteListIndex(fitness),
                                 ((BestPageRecords) best).getFootnoteElementIndex(fitness),
                                 best.getAdjust(fitness), best.getAvailableShrink(fitness),
                                 best.getAvailableStretch(fitness), best.getDifference(fitness),
                                 best.getDemerits(fitness), best.getNode(fitness));
        assignPageOwner(node, best.getNode(fitness));
        return node;
    }

    /** Whether the nodes being created are those of pages holding only footnote bodies. */
    private boolean creatingFootnotePages;

    /**
     * Hook page-master-by-content (fop/CR-017): the part owning the page a new node's part lies on. A page
     * already handed out for areas keeps the owner recorded for it; the first column of any other page is
     * owned by the part of its first box; a later column, and a page holding only footnote bodies, by the
     * owner of the node before.
     */
    private void assignPageOwner(KnuthPageNode node, KnuthNode previous) {
        if (pageProvider == null || !pageProvider.getOwnership().isActive()) {
            return;
        }
        KnuthPageNode previousPageNode = (previous instanceof KnuthPageNode) ? (KnuthPageNode) previous : null;
        if (creatingFootnotePages && previousPageNode != null) {
            node.pageOwner = previousPageNode.pageOwner;
            node.opensOwner = false;
            return;
        }
        PageProvider.OwnerRecord record = pageProvider.getOwnerRecord(pageProvider.pageNumberOfPart(node.line));
        if (record != null) {
            node.pageOwner = record.part;
            node.opensOwner = record.first;
        } else if (previousPageNode == null || pageProvider.partOpensPage(node.line)) {
            PageOwnership ownership = pageProvider.getOwnership();
            node.pageOwner = ownership.ownerAfter(node.position);
            node.opensOwner = ownership.opensPart(node.position);
        } else {
            node.pageOwner = previousPageNode.pageOwner;
            node.opensOwner = previousPageNode.opensOwner;
        }
    }

    /**
     * Page-breaking specific handling of the given box. Currently it adds the footnotes
     * cited in the given box to the list of to-be-handled footnotes.
     * {@inheritDoc}
     */
    @Override
    protected void handleBox(KnuthBox box) {
        super.handleBox(box);
        // a box whose footnotes were never laid out, in a breaker other than the page's (a block-container's own,
        // with a fixed block-progression-dimension): its footnotes are the page's, carried there by the container's
        // box. Taken here, the null element lists ended the layout (NullPointerException in handleFootnotes; docx4j
        // CR-089 phase 1, class I; Apache FOP 2.12 the same; fop/CR-054)
        if (box instanceof KnuthBlockBox
            && ((KnuthBlockBox) box).hasAnchors() && ((KnuthBlockBox) box).getElementLists() != null) {
            handleFootnotes(((KnuthBlockBox) box).getElementLists());
            if (!newFootnotes) {
                newFootnotes = true;
                firstNewFootnoteIndex = footnotesList.size() - 1;
            }
        }
        if (box instanceof KnuthBlockBox && ((KnuthBlockBox) box).hasFloatAnchors()) {
            // hook float-table-split (fop/CR-034): a single floating table whose anchor's block can be read again
            // from its start may be split across pages; a continuation keeps no offset, as a word processor opens
            // the next page's part at the body's top (Word's float-three-pages probe)
            int boxIdx = par.indexOf(box);
            splitFloat = splittableFloatOf((KnuthBlockBox) box, boxIdx);
            splitAnchorLM = splitFloat == null ? null : splitRestartLM(boxIdx);
            if (splitAnchorLM == null) {
                splitFloat = null;
            }
            preAnchorBreakIdx = lastLegalBreakIdx;
            preAnchorBreakWidth = lastLegalBreakWidth;
            // fop/CR-072: where the anchor opens its block, the edge is right before that block, not at the last
            // legal break: what lies between, a heading kept with the anchor's paragraph, is this page's content.
            // Taken at the last legal break, the split edge left it out of the page and out of the block read again
            // after the split, and it was never drawn; and a move found no break to restart from behind the keep, and
            // the float was never drawn (Enterprise CR-001 §6.6 item 105, ndb be1fd554f4)
            noteAnchorBlockEdge(box, boxIdx);
            if (anchorBlockEdgeIdx > preAnchorBreakIdx) {
                preAnchorBreakIdx = anchorBlockEdgeIdx;
                preAnchorBreakWidth = anchorBlockEdgeWidth;
            }
            int offset = floatOffsetOf((KnuthBlockBox) box);
            // hook float-offset (fop/CR-023): the float's top is `offset` below the top of its anchor
            // block including the block's own space-before, which is the box's position less that space,
            // where the resolved gap before the box also holds the previous block's space-after (a word
            // processor measures from the anchor's own spacing; the docx4j session's probes, 2026-10-08).
            // The float's area is still placed at this break; its intrusion into the lines waits for the top.
            // Armed for an offset of 0 as well since fop/CR-033: a side float the page cannot hold below its
            // anchor goes to the next page with the anchor whatever its offset (computeDifference,
            // createForcedNodes), where before only an offset float moved and a float with none was drawn past
            // the page's foot and lost there, in Apache FOP's own layout too (Word's float-foot-crossing probe:
            // a picture moves whole with its anchor; a floating table splits, which the fork cannot do yet, so
            // it moves as well). The float's placement at offset 0 is unchanged: the target top is set for an
            // offset above 0 only (PageBreaker.addAreasForFloats).
            // The gap before the box is read past the space resolver's auxiliary box: where the anchor block
            // has a border or padding before, the resolver writes the space, its auxiliary box, and then the
            // border and padding as the glue the block keeps at a page top; the block's top is above that glue,
            // and the offset counted the space out, 18pt low for a bordered heading (Enterprise CR-001 item 54,
            // corpus 4083; fop/CR-023 §10). Only the anchor block's own border and padding count: that glue also
            // holds an enclosing block's, which lie above the anchor's top.
            int gapBefore = glueBefore(box);
            int ownBefore = Math.min(glueAfterResolverBox(box), anchorBorderPaddingBefore((KnuthBlockBox) box));
            int anchorTop = totalWidth - ownBefore
                    - Math.min(gapBefore - ownBefore, anchorSpaceBefore((KnuthBlockBox) box));
            floatAnchorListTop = anchorTop;
            floatStartListTop = anchorTop + offset;
            floatAnchorLineHeight = nextContentBoxWidth(box);
            int bottom = splitFloat != null ? offset + splitFloat.remainingContentHeight()
                    : floatBottomOf((KnuthBlockBox) box);
            floatStartListBottom = anchorTop + bottom;
            // a table of which at least one row fits an empty page below its offset is split there (fop/CR-034)
            floatFitsAnEmptyPage = bottom <= lineWidth
                    || (splitFloat != null && splitFloat.splitIndexFor(lineWidth - offset) >= 0);
            handlingStartOfFloat = true;
        }
        if (floatHeight != 0 && totalWidth >= floatHeight) {
            handlingEndOfFloat = true;
        }
        if (!obstaclesScanned) {
            obstaclesScanned = true;
            scanObstaclesOfFirstPage(box);
        }
        armObstacleHeldBy(box);
    }

    /**
     * A list read again after a band's or a float's foot: an obstacle anchored in its paragraph, its holder in this
     * list, was taken up where its holder lay when the page was first read, before the lines above it were laid
     * beside the band that ends at the foot. Narrowed there, they took more lines, and the holder lies lower now;
     * the band goes with it, as a word processor moves an anchored picture with its paragraph. Its row in the
     * page's set is moved to the holder's height here, before the next top is read from the set. Without this the
     * band stayed where the holder had been, and the lines above the paragraph went beside a picture drawn below
     * them (fop/CR-024 phase B: consecutive paragraphs, each with a picture at its top, the band of each after the
     * first some lines above it). A band that begins above its holder (a negative offset) is left where it was.
     */
    private void moveAnchoredBands(PageSequenceLayoutManager pslm) {
        ObstacleRegistry registry = pslm.getObstacleRegistry();
        // this list's widths are the page's flow heights, its first the foot's (initialize)
        int y = totalWidth;
        int pageHeight = getLineWidth(0);
        List<Obstacle> moved = new ArrayList<Obstacle>();
        for (int i = 0; i < par.size() && y <= pageHeight; i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                Obstacle o = registry.startedHolderOf(e.getPosition());
                // a word processor's drawing was placed once, and stays (fop/CR-050)
                if (o != null && !o.isPageRelative() && o.getBandTop() >= 0 && o.getRow() != null
                        && !moved.contains(o) && !o.isWordBand()) {
                    moved.add(o);
                    int[] row = o.getRow();
                    int shift = y + o.getBandTop() - row[0];
                    if (shift != 0 && log.isDebugEnabled()) {
                        log.debug("Anchored band moved " + shift + " with its holder: " + o);
                    }
                    row[0] += shift;
                    row[1] += shift;
                }
                y += e.getWidth();
            } else if (e.isGlue()) {
                y += e.getWidth();
            } else if (e.isForcedBreak()) {
                break;
            }
        }
    }

    /**
     * At a band's or a float's foot, the anchored obstacles whose holders this list holds after the edge: none is
     * laid yet, and a band that begins at or below its holder cannot begin above the foot. One taken up where its
     * holder lay when the page was first read can lie above it, its holder pushed down since by the lines narrowed
     * beside the band that ends here; read as on at the foot, the lines below went on beside it and it stayed there
     * (fop/CR-024 phase B: a first paragraph that took three lines read full width and six beside its picture, the
     * second paragraph's picture taken up three lines up). Such a band is put off the page, where nothing of the page
     * reads it, until its holder is read: the list after the foot moves it there (moveAnchoredBands), a list beside
     * another band when it meets the holder (placeUnreadBand).
     * @param edgeIdx the index of the foot's edge in this list
     * @param footY the foot's height on the page
     */
    protected void deferUnreadAnchoredBands(int edgeIdx, int footY) {
        if (!(topLevelLM instanceof PageSequenceLayoutManager)) {
            return;
        }
        ObstacleRegistry registry = ((PageSequenceLayoutManager) topLevelLM).getObstacleRegistry();
        if (par instanceof OnDemandBlockSequence && !((OnDemandBlockSequence) par).isComplete()) {
            deferUnreadAnchoredBandsOnDemand((OnDemandBlockSequence) par, registry, edgeIdx);
            return;
        }
        for (int i = edgeIdx + 1; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isForcedBreak()) {
                break;
            }
            if (e.isBox()) {
                Obstacle o = registry.startedHolderOf(e.getPosition());
                if (o != null && !o.isPageRelative() && o.getBandTop() >= 0 && o.getRow() != null
                        && o.getRow()[0] < UNREAD_BAND && !o.isWordBand()) {
                    // where it begins is known only when its holder is read again below the foot: until then it is
                    // no event of the page, and no band beside the first line after the foot (§11.18 would take a
                    // top just below the foot as beside that line)
                    int[] row = o.getRow();
                    int shift = UNREAD_BAND - row[0];
                    row[0] += shift;
                    row[1] += shift;
                }
            }
        }
    }

    /** Whether a started obstacle is one deferUnreadAnchoredBands puts off the page when its holder follows. */
    private static boolean unreadBandCandidate(Obstacle o) {
        return o != null && !o.isPageRelative() && o.getBandTop() >= 0 && o.getRow() != null
                && o.getRow()[0] < UNREAD_BAND && !o.isWordBand();
    }

    /**
     * {@link #deferUnreadAnchoredBands} for a list read on demand (fop/CR-099, CR-099 §11's H3), with the result of the
     * scan to the list's end: the list is collected until every started candidate's holder is collected, or the list
     * has ended (a forced break before a holder ends the list there, as the eager list ends), and then the scan reads
     * the elements exposed after the edge and the boxes collected and not yet exposed, which are the list's own. A
     * scan to the list's end would read the rest of the flow.
     */
    private void deferUnreadAnchoredBandsOnDemand(OnDemandBlockSequence list, ObstacleRegistry registry,
            int edgeIdx) {
        OnDemandBlockSequence.Source source = list.source();
        for (Obstacle o : registry.obstacles()) {
            if (o.isStarted() && unreadBandCandidate(o)) {
                while (!list.isComplete() && source.liesBeyondCollected(o.getLayoutManager())) {
                    list.pullOnce();
                }
            }
        }
        java.util.Set<ListElement> exposed = java.util.Collections.newSetFromMap(
                new java.util.IdentityHashMap<ListElement, Boolean>());
        int n = list.exposedSize();
        for (int i = 0; i < n; i++) {
            exposed.add(list.exposedGet(i));
        }
        for (int i = edgeIdx + 1; i < n; i++) {
            KnuthElement e = (KnuthElement) list.exposedGet(i);
            if (e.isForcedBreak()) {
                return;
            }
            if (e.isBox()) {
                putOffUnreadBand(registry.startedHolderOf(e.getPosition()));
            }
        }
        for (ListElement le : source.collected()) {
            // the elements as collected: those resolved away (spaces, breaks) are no boxes, and those exposed are read
            if (exposed.contains(le) || !(le instanceof KnuthElement)) {
                continue;
            }
            KnuthElement e = (KnuthElement) le;
            if (e.isForcedBreak()) {
                return;
            }
            if (e.isBox()) {
                putOffUnreadBand(registry.startedHolderOf(e.getPosition()));
            }
        }
    }

    /** Puts a candidate's band off the page until its holder is read (deferUnreadAnchoredBands). */
    private static void putOffUnreadBand(Obstacle o) {
        if (unreadBandCandidate(o)) {
            int[] row = o.getRow();
            int shift = UNREAD_BAND - row[0];
            row[0] += shift;
            row[1] += shift;
        }
    }

    /**
     * Hook fop/CR-099: the footnote separator's length, made when a list read on demand first met a note while it was
     * walked (CR-099 §11's H1): read only where notes are pending, after the box citing them is handled.
     * @param length the separator's length
     */
    void setFootnoteSeparatorLength(MinOptMax length) {
        footnoteSeparatorLength = length;
    }

    /**
     * An anchored obstacle whose band was put off the page at a foot (deferUnreadAnchoredBands) and not yet moved
     * to its holder: the holder is met now. Beside a band, the obstacle's row is set at the holder and the list
     * ends no later than its top, as for an obstacle first met there; elsewhere the obstacle is taken up again
     * where the holder lands (fop/CR-024 phase B).
     * @return whether the box was such a holder, and is dealt with
     */
    private boolean placeUnreadBand(KnuthBox box, PageSequenceLayoutManager pslm) {
        Obstacle o = pslm.getObstacleRegistry().startedHolderOf(box.getPosition());
        if (o == null || o.getRow() == null || o.getRow()[0] < UNREAD_BAND) {
            return false;
        }
        KnuthNode pageStart = currentPageStart();
        if (!handlingFloat() || pageStart == null || pageStart.line > 0) {
            o.takeUpAgain();
            return false;
        }
        int[] row = o.getRow();
        int bandTop = totalWidth + o.getBandTop();
        int shift = bandTop - pageTopInList(pageStart) - row[0];
        row[0] += shift;
        row[1] += shift;
        int topInList = Math.max(bandTop, 0);
        if (topInList < floatHeight) {
            floatHeight = topInList;
            floatEndsAtTop = true;
            pslm.setNextEventIsTop(true);
        }
        return true;
    }

    /**
     * Where the top of the page a node begins lies in this list's widths (fop/CR-024 phase B). A list beside a
     * float begins at the float's start edge, that far down the page, and counts its widths from there, so its page
     * lies that far above its start. A list read again after a float's or a band's foot counts the page's flow
     * heights, its widths starting at the foot's (initialize), so its page's top is its start. Phase A subtracted
     * the start in both. A page-relative obstacle's band came out right, the start cancelling, but the heights read
     * against it, the box's on the page and the lines', were that far off; an anchored obstacle's band, measured
     * from its box, lay that far down the page, past its foot (corpus 719's figures, each anchored in the band of
     * the one before, drawn below page 10's foot at gate b432).
     */
    private int pageTopInList(KnuthNode pageStart) {
        return pageStart.totalWidth - (pageStart.line == 0 && !listInFlowCoordinates ? listStartFlowY : 0);
    }

    /**
     * Before the list's first box is handled, the boxes that lie within its first page are read for the obstacles
     * they hold, each armed as if met where it lies (§11.8): the page's events, every top and foot, are then known
     * before the page is walked, where an obstacle met only when its box is reached could lie after the foot of
     * another, which ends the walk, or below its own band's top. The box in hand is left to handleBox.
     */
    private void scanObstaclesOfFirstPage(KnuthBox first) {
        if (!(topLevelLM instanceof PageSequenceLayoutManager)
                || !((PageSequenceLayoutManager) topLevelLM).getObstacleRegistry().hasPending()) {
            return;
        }
        if (currentPageStart() == null) {
            return;
        }
        scanningPage = true;
        try {
            // the box in hand first, as the walk meets it: an obstacle it holds is armed before those of the boxes
            // after it. Armed after them, its holder was passed while a later obstacle's edge was taken, and it was
            // matched only further on, through its paragraph's own position, at the wrong height (fop/CR-079,
            // Enterprise CR-001 §6.6 item 110: corpus real2 5604's two logos; Word's round gold-w12)
            armObstacleHeldBy(first);
            if (currentPageStart() == null) {
                return;
            }
            armObstaclesOfPageAfter(first);
        } finally {
            scanningPage = false;
        }
        takeWantedPageTopEdge();
    }

    /**
     * The obstacles of the boxes after one, to the end of the page it lies on, each armed as if met where it lies
     * (§11.8; the first page's scan, and fop/CR-081's page-top edge on a later page).
     */
    private void armObstaclesOfPageAfter(KnuthBox first) {
        KnuthNode pageStart = currentPageStart();
        int pageTopInList = pageTopInList(pageStart);
        int pageHeight = getLineWidth(pageStart);
        int saved = totalWidth;
        int cumulative = totalWidth - first.getWidth();
        for (int i = par.indexOf(first); i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (e != first) {
                    totalWidth = cumulative;
                    armObstacleHeldBy((KnuthBox) e);
                }
                cumulative += e.getWidth();
            } else if (e.isGlue()) {
                cumulative += e.getWidth();
            } else if (e.isForcedBreak() && i > par.indexOf(first)) {
                // the page ends here whatever the height: a box after a forced break lies on a later page, whose
                // obstacles are armed when that page is walked (a probe's cases separated by page breaks, each
                // with a page-anchored picture, gate b246 on r36: the next case's picture was taken for this page)
                break;
            }
            if (cumulative - pageTopInList > pageHeight) {
                break;
            }
        }
        totalWidth = saved;
    }

    /**
     * Hook obstacles-in-the-line (fop/CR-024 phase A): a box holding an obstacle not yet started arms it for the
     * page the box lands on: the obstacle's band and room are set against that page's body and the part's column,
     * the narrowing of the lines beside it found by its side rule, and the intrusion made pending from the band's
     * top, as an offset float's is (fop/CR-023), so that the start edge is the first legal break after which a
     * line would cross the top, and the foot ends it as a float's foot does. A band that begins above the box is
     * taken from the box on (the lines above it keep their width). An obstacle met while a float is on, or while
     * another obstacle is pending, waits for the next box that holds it, which is read again after the edge only
     * when the box lies after it.
     */
    private void armObstacleHeldBy(KnuthBox box) {
        if (!(topLevelLM instanceof PageSequenceLayoutManager)) {
            return;
        }
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) topLevelLM;
        ObstacleRegistry registry = pslm.getObstacleRegistry();
        if (placeUnreadBand(box, pslm)) {
            return;
        }
        takeUpOnLaterPage(box, pslm);
        if (!registry.hasPending()) {
            return;
        }
        Obstacle obstacle = registry.firstHeldBy(box.getPosition());
        if (obstacle == null) {
            return;
        }
        if (scanningPage && floatHeight > 0 && totalWidth >= floatHeight && obstacle.isWordBand()
                && !obstacle.isPageRelative()) {
            // a word processor's drawing is placed once, from where its paragraph lies (fop/CR-050), and stays: not
            // from the first page's scan of a list read beside a band, at a holder past that band's foot. The lines
            // there are broken at the band's width, and are read again at the column's after the foot's edge, so the
            // holder lies elsewhere; the drawing is placed when the list after the foot meets it (fop/CR-101, F2:
            // corpus 7923, its box a line low, the lines run through it; 559dcf675c's icons beside their headings)
            return;
        }
        if (obstacle == deferredObstacle) {
            // read again after the page broke before the box: taken up for the page it lands on now
            deferredObstacle = null;
            deferredBoxIndex = -1;
        }
        KnuthNode pageStart = currentPageStart();
        if (pageStart == null) {
            // the edge is taken, the reading over: a word processor's drawing is met again in the list after it,
            // where its paragraph lies once the band before it applies (fop/CR-050, cr050-probes c09)
            if (!obstacle.isWordBand()) {
                obstacle.setStarted();
            }
            return;
        }
        if (pendingFloatTop >= 0 && !obstacleEdge) {
            // an offset float's intrusion is pending in this list (fop/CR-023): the obstacle is left for a later
            // list, which reads its box again after the float's edge when the box lies after it (§11.12; the
            // anchor probe's page 5, where the pending top had been taken for an obstacle's and zeroed)
            return;
        }
        boolean first = armedObstacle == null && !obstacleEdge && !handlingFloat();
        if (handlingFloat() && (pageStart.line > 0 || handlingEndOfFloat)) {
            // met while a float is on, after a page break inside the list, or at its edge: waits for a later box
            obstacle.setStarted();
            return;
        }
        int pageTopInList = pageTopInList(pageStart);
        int holderInFlow = totalWidth - pageTopInList;
        int lineBefore = obstacle.isWordBand() && wordBandTopInFlow < Integer.MAX_VALUE
                ? textBottomBeforeHolder(box) : Integer.MAX_VALUE;
        if (lineBefore < Integer.MAX_VALUE && wordBandTopInFlow < lineBefore - pageTopInList) {
            // hook anchored-drawing-band (fop/CR-050): a drawing is placed from where its paragraph lies once the
            // bands placed before it apply, as Word places a paragraph's drawings in turn. A band armed in this
            // reading moves the paragraph where it meets the line before it (cr050-probes c08 and c09: the label);
            // the drawing is met again in the list after that band's edge, which the line's move puts before the
            // holder. A band that meets only the paragraph's own lines moves its top nowhere: the drawing is placed
            // now, beside the first, overlapping it as Word's allowOverlap lets it (sb02, CR-050 §16)
            return;
        }
        int pageHeight = getLineWidth(pageStart);
        int armedPage = -1;
        int bandTop;
        int bandBottom;
        int roomStart;
        int roomEnd;
        int columnWidth;
        if (obstacle.isPageRelative()) {
            boolean spanAll = childLC != null && childLC.getCurrentSpan() == Constants.EN_ALL;
            int column = 0;
            PageViewport pv;
            if (pageProvider != null) {
                column = pageProvider.columnIndexOfPart(pageStart.line);
                pv = pageProvider.getPage(false, pageProvider.pageIndexOfPart(pageStart.line),
                        PageProvider.RELTO_CURRENT_ELEMENT_LIST).getPageViewport();
            } else {
                pv = pslm.getCurrentPV();
            }
            armedPage = pv.getPageNumber();
            int[] geometry = PageSequenceLayoutManager.columnGeometryInPage(pv, column, spanAll);
            bandTop = pageTopInList + obstacle.getBandTop() - geometry[0];
            bandBottom = pageTopInList + obstacle.getBandBottom() - geometry[0];
            roomStart = obstacle.getRoomStart() - geometry[1];
            roomEnd = obstacle.getRoomEnd() - geometry[1];
            columnWidth = geometry[2];
        } else {
            // a drawing relative to its paragraph is measured from the paragraph's top, above its space-before, and
            // kept below the flow's top, its band moved down with it (fop/CR-050)
            int above = obstacle.isWordBand()
                    ? Math.min(paragraphAboveHolder(box, obstacle, pageStart.line == 0 ? -1 : pageStart.position),
                            holderInFlow) : 0;
            int clamp = obstacle.clampShift(holderInFlow - above);
            bandTop = totalWidth - above + obstacle.getBandTop() + clamp;
            bandBottom = totalWidth - above + obstacle.getBandBottom() + clamp;
            roomStart = obstacle.getRoomStart();
            roomEnd = obstacle.getRoomEnd();
            if (obstacle.isWordBand() && pageProvider != null) {
                // the page the drawing is placed on, for its holder landing on a later page (takeUpOnLaterPage)
                armedPage = pageProvider.getPage(false, pageProvider.pageIndexOfPart(pageStart.line),
                        PageProvider.RELTO_CURRENT_ELEMENT_LIST).getPageViewport().getPageNumber();
            }
            // the column's own width, as the page's set measures every row (PageBreaker.continueBesideObstacles): a
            // list read again beside an earlier obstacle's band has the column less that band's intrusions, and the
            // second of two obstacles anchored in one paragraph, met there on a page after the list's first, was
            // measured in it (fop/CR-079, Enterprise CR-001 §6.6 item 110's fault (1); Word's round gold-w12, B1 as B2)
            columnWidth = pslm.getCurrentPV().getCurrentSpan().getColumnWidth();
        }
        // a word processor's drawing that would overlap an earlier one of the page, either saying allowOverlap="0",
        // goes to its right, its left or below it (fop/CR-050 §16)
        int boxInFlowAsPlaced = bandTop - pageTopInList + obstacle.getTop() - obstacle.getBandTop();
        int[] overlapShift = obstacle.isWordBand() ? overlapShift(obstacle, pageStart, boxInFlowAsPlaced)
                : new int[2];
        roomStart += overlapShift[0];
        roomEnd += overlapShift[0];
        bandTop += overlapShift[1];
        bandBottom += overlapShift[1];
        // hook obstacle-keep-on-page (fop/CR-100, CR-096 §15): a drawing placed from its paragraph whose foot would
        // pass the body's foot ("body", Word's mode 15) or the paper's ("paper", modes 12 and 14) is moved up to end on
        // it, each drawing of the paragraph on its own, one wholly past the foot too (round phase1 P1, P4)
        int keep = obstacle.getKeepOnPage();
        if (keep != Obstacle.KEEP_NONE && holderKeptTogether(obstacle)) {
            // a drawing in a paragraph that keeps its lines together goes with the paragraph, placed from it on the
            // page it lands on, not moved up on this one first (phase1 P5: fz178, fz179, both modes)
            keep = Obstacle.KEEP_NONE;
        }
        // a drawing whose paragraph's first line lies past this page's foot is not on this page: it goes with its
        // paragraph to the page that line lands on, and is kept there, not moved up onto this page's foot (fop/CR-102:
        // corpus 2823, a picture's holder at 716.6 on a page whose foot is 707.3 moved up onto it, the lines above
        // pushed to the next page and the picture drawn there, its paragraph on the page after)
        boolean holderPastFoot = keep != Obstacle.KEEP_NONE && !obstacle.isPageRelative()
                && totalWidth + nextContentBoxWidth(box) - pageTopInList > pageHeight;
        if (holderPastFoot) {
            keep = Obstacle.KEEP_NONE;
        }
        int placedTop = bandTop;
        int placedBottom = bandBottom;
        boolean keepCapped = false;
        if (keep != Obstacle.KEEP_NONE) {
            int foot = pageTopInList + (keep == Obstacle.KEEP_BODY ? pageHeight : paperFootInBody(pageStart));
            // the drawing itself is moved to end on the foot, the distance the lines keep below it falling past the
            // foot (fop/CR-101, F5: Word's round phase1b, fz221 and fz222, a box with 3.6pt above and below ending on
            // the foot, the lines above it ending 3.6pt above its top; corpus 5123)
            int drawingBottom = bandBottom - obstacle.getBandFootBelowDrawing();
            if (drawingBottom > foot) {
                int up = drawingBottom - foot;
                if (keep == Obstacle.KEEP_BODY) {
                    // never above the foot of its anchor's first line (fop/CR-102; Word's rounds footslack1 and
                    // footslack2: a box whose top lies in that line is not moved at all, one below it is moved up as
                    // far as the line's foot); where that is not far enough the paragraph goes with it to the next
                    // page, as F1's, unless it is the page's first, where the box stays past the foot (corpus 11783)
                    int room = Math.max(0, bandTop + obstacle.getDrawingTopBelowBand() - firstLineFoot(box));
                    if (up > room) {
                        keepCapped = true;
                        up = room;
                    }
                }
                bandTop -= up;
                bandBottom -= up;
                boxInFlowAsPlaced -= up;
                if (log.isDebugEnabled()) {
                    log.debug("Drawing kept on its page, moved up " + up + ": " + obstacle);
                }
            }
        }
        // the earliest point of the list the band can be honoured from: the page's top, or the list's start
        // where the list began mid-page (the lines above it are areas already), the foot's height in a list read
        // again after a foot
        int reachable = (pageStart.line == 0) ? (listInFlowCoordinates ? listStartFlowY : pageStart.totalWidth)
                : pageTopInList;
        if (bandBottom <= reachable || bandTop >= pageTopInList + pageHeight) {
            // not on this page's body, or above what this list can read again
            return;
        }
        int[] intrusions = obstacle.intrusionsIn(roomStart, roomEnd, columnWidth);
        if (intrusions == null) {
            return;
        }
        if (first && intrusions[0] + intrusions[1] >= columnWidth && obstacle.isPageRelative()) {
            // the band clears the column: the box that holds the obstacle moves down by the band's height on
            // the page. If it would then lie past the page's foot, the page breaks before it, the box lands on
            // the next page with the object, and this page's lines would have been cleared for nothing (corpus
            // 8362, CR-024 §11.5). As a word processor moves the object with its anchor, the page is made to
            // break before the box (computeDifference, too long from the box on) and the obstacle is taken up on
            // the page the box lands on (considerLegalBreak, or handleBox again after the restart)
            int bandHeightInPage = (bandBottom - pageTopInList) - Math.max(bandTop - pageTopInList, 0);
            int boxY = totalWidth - pageTopInList;
            // what the band pushes down is the content laid within it, not its height: a band above every
            // line of the page (a letterhead's frames anchored at the page's foot, corpus 5218) pushes nothing
            int pushed = Math.min(bandHeightInPage, contentWithin(pageStart, Math.max(bandTop, pageTopInList),
                    Math.min(bandBottom, totalWidth)));
            if (boxY + pushed >= pageHeight) {
                if (bandHeightInPage + nextContentBoxWidth(box) >= pageHeight) {
                    // no page holds the band and a line below it: the object is drawn where it lands
                    obstacle.setStarted();
                    return;
                }
                deferredObstacle = obstacle;
                deferredBoxIndex = par.indexOf(box);
                deferredBoxWidth = totalWidth;
                deferredBandHeight = bandHeightInPage;
                deferredBandBottomInPage = bandBottom - pageTopInList;
                deferredIntrusions = intrusions;
                deferredFromBox = null;
                if (log.isDebugEnabled()) {
                    log.debug("Obstacle deferred to the next page, its band would push its box past this one: "
                            + obstacle);
                }
                return;
            }
        }
        if (first && !obstacle.isPageRelative()) {
            // an obstacle anchored in its paragraph whose band would run past the page's foot: as a word processor
            // moves the picture with its paragraph to the next page, the page breaks before the box that holds it
            // and the band is taken up on the page the box lands on, where the lines beside it fit (fop/CR-024
            // phase B; docx4j-cc's float-foot-crossing probe, a 240pt picture near page 7's foot, whose lines ran to
            // y 850 on an 841.9pt page; what a side float, CR-033's move, did). A drawing kept on its page goes with
            // its paragraph only where its band, at the foot, holds the paragraph's own first line, and the band was
            // moved up there or clears the column: elsewhere Word keeps the paragraph on its page, the drawing moved
            // up or, in modes 12 and 14, where it is (fop/CR-100; floats0 fz09, fz69, fz80, fz81 against phase1 P1
            // to P4). A narrow band moved up over the paragraph's line takes it on too (CR-100 §7, F1:
            // float-foot-crossing cases 4 and 6, a 242pt square picture beside which Word sets the anchor's lines on
            // the next page)
            int boxY = totalWidth - pageTopInList;
            int bandTopFromBox = placedTop - totalWidth;
            int bandHeight = placedBottom - placedTop;
            boolean movedUp = bandBottom < placedBottom;
            boolean withParagraph;
            if (keep == Obstacle.KEEP_NONE) {
                withParagraph = bandBottom - pageTopInList > pageHeight || holderPastFoot;
            } else if (keepCapped) {
                // a drawing that could not end on the foot below its anchor's first line (fop/CR-102; F1's case)
                withParagraph = true;
            } else {
                // moved up in the body, a drawing stops below its anchor's first line and the paragraph stays
                // (fop/CR-102); one ending on the foot unmoved, a band clearing the column, or one moved up in modes
                // 12 and 14 takes the paragraph whose first line its band holds
                withParagraph = (keep == Obstacle.KEEP_PAPER || !movedUp)
                        && bandBottom - pageTopInList >= pageHeight
                        && (movedUp || intrusions[0] + intrusions[1] >= columnWidth)
                        && totalWidth < bandBottom && totalWidth + nextContentBoxWidth(box) > bandTop;
            }
            if (withParagraph && boxY > 0
                    && Math.max(0, bandTopFromBox) + bandHeight < pageHeight) {
                deferredObstacle = obstacle;
                deferredBoxIndex = par.indexOf(box);
                deferredBoxWidth = totalWidth;
                deferredBandHeight = Math.max(0, bandTopFromBox) + bandHeight;
                deferredBandBottomInPage = placedBottom - pageTopInList;
                deferredIntrusions = intrusions;
                // the band's top from the box unclamped: a drawing's clamp is taken again where it lands (fop/CR-050)
                deferredFromBox = new int[] {obstacle.getBandTop(), bandHeight, roomStart, roomEnd,
                    obstacle.wrapsBothSides() ? 1 : 0, columnWidth};
                if (log.isDebugEnabled()) {
                    log.debug("Obstacle deferred to the next page with its paragraph, its band would cross this"
                            + " page's foot: " + obstacle);
                }
                return;
            }
        }
        if (keep != Obstacle.KEEP_NONE && first && intrusions[0] + intrusions[1] >= columnWidth
                && bandBottom - pageTopInList >= pageHeight && bandTop >= totalWidth
                && legalBreakAfterHolderWithin(box, bandTop - totalWidth)) {
            // a kept drawing's band that clears the column at the page's foot ends the page at its top: no line goes
            // beside it or below it there, so the page breaks before the first line or row crossing its top and the
            // rest begins the next page, with no edge to read again from; a table's rows that fit stay above it
            // (fop/CR-100, phase1 P3: fz159, fz160)
            obstacle.setStarted();
            keptFootPageStart = pageStart;
            keptFootTop = bandTop;
            keptFootFrom = par.indexOf(box);
            settleWordBand(obstacle, pageStart, boxInFlowAsPlaced, overlapShift);
            // the page's set takes the band too, for a list read again on this page after another obstacle's edge,
            // whose lines then end at its top as at any band clearing the column (fz146: a second drawing of the
            // paragraph placed above it)
            int[] row = Obstacle.row(bandTop - pageTopInList, bandBottom - pageTopInList, intrusions, true,
                    roomStart, roomEnd, obstacle.wrapsBothSides(), columnWidth);
            obstacle.setRow(row);
            pslm.addPageObstacle(row);
            // and the armed set, handed to the page's set at this list's edge: added straight to the set while the
            // list was walked, it was dropped where the list's parts reached a new page before the edge, the set then
            // cleared for it (fop/CR-101, F4: bench 49fe5bd42a's page 3, a paragraph's lowest drawing moved up to the
            // foot and the next paragraph laid over it)
            armedObstacles.add(row);
            armedWordBands.add(row);
            return;
        }
        obstacle.setStarted();
        boolean clears = intrusions[0] + intrusions[1] >= columnWidth;
        // a page-relative band that clears the column is not taken up again on a later page: its own clearance pushes
        // its holder, which CR-024 §11.5's deferral deals with, and taken up again there it pushed the holder on to the
        // next page, and the next (gate x722: ndb e1047ee31c's five full-width boxes, 6 pages to 16). A drawing placed
        // from its paragraph is taken up on the page its holder lands on, once (fop/CR-101, F4)
        obstacle.setArmedPage(clears && obstacle.isPageRelative() ? -1 : armedPage);
        // the row carries the obstacle's room too, so that a band with text on both sides is laid in the free
        // segments beside it (fop/CR-024 phase B)
        int[] inFlow = Obstacle.row(bandTop - pageTopInList, bandBottom - pageTopInList, intrusions, clears,
                roomStart, roomEnd, obstacle.wrapsBothSides(), columnWidth);
        obstacle.setRow(inFlow);
        if (obstacle.isWordBand()) {
            wordBandTopInFlow = Math.min(wordBandTopInFlow, bandTop - pageTopInList);
            settleWordBand(obstacle, pageStart, boxInFlowAsPlaced, overlapShift);
        }
        if (handlingFloat()) {
            // met while a float or another obstacle is on, in a list that starts on this page: the page's set
            // takes it, and the next event comes no later than its top; a top above this box is read again from
            // the list's start (§11.8)
            pslm.addPageObstacle(inFlow);
            int topInList = Math.max(bandTop, 0);
            if (topInList < floatHeight) {
                floatHeight = topInList;
                floatEndsAtTop = true;
                pslm.setNextEventIsTop(true);
                if (bandTop < totalWidth) {
                    rewindTo = listStart();
                }
            }
            return;
        }
        armedObstacles.add(inFlow);
        if (obstacle.isWordBand() && !obstacle.isPageRelative()) {
            armedWordBands.add(inFlow);
        }
        boolean meetsFirstLine = firstLineOfPageCrosses(pageStart, bandTop, bandBottom)
                && (pageStart.line > 0 ? pageStartRestartable(pageStart) : listRestartable);
        if (!first && armedObstacle != null && obstacleEdge && obstacle.isPageRelative() && !obstacle.isWordBand()
                && meetsFirstLine) {
            // a second page-anchored obstacle whose band meets the page's first line: the page's start is the edge,
            // as for the first below (fop/CR-081's review: a picture anchored before the table at the page's top)
            if (clears) {
                wordBandTopInFlow = Math.min(wordBandTopInFlow, bandTop - pageTopInList);
            }
            wantPageTopEdge(pageStart, bandTop - pageTopInList);
        }
        if (!first) {
            // a second obstacle of the page while the first is pending: the edge is taken for the earlier top
            if (bandTop >= totalWidth) {
                armedTop = Math.min(pendingFloatTop, bandTop);
            } else {
                armedTop = Math.min(pendingFloatTop, Math.max(bandTop, pageStart.totalWidth));
                if (rewindTo == null) {
                    rewindTo = pageStart;
                }
            }
            pendingFloatTop = armedTop;
            armedTopInFlow = armedTop - pageTopInList;
            pageTopEdgeFrom(box);
            return;
        }
        armedObstacle = obstacle;
        if (obstacle.isPageRelative() && !obstacle.isWordBand() && meetsFirstLine) {
            // a page-anchored obstacle's band meeting the page's first line (fop/CR-081, Enterprise CR-001 §6.6 item
            // 113; Word's round gold-w21, a page-anchored table at the body's top): the page's start is the edge, as
            // for a drawing below. The rewind below took the first legal break after which a line crosses the top,
            // which lies after the page's first line, and left that line under the band at a list's start (page 1,
            // after a forced break) or where the top lies within the line. The edge is taken once the page's other
            // obstacles are armed, each as a second obstacle of the page's set, as the rewind armed them: taken at
            // once, those after it were given up, or met in the list read again beside this band as first obstacles
            // of a list that ends at its foot, or took a second page-top edge (gate x660: ndb 30aaf19677's second
            // picture run over, 7dfa52fb98's heading 18pt high). Not an obstacle anchored in its paragraph, whose
            // band moves with its paragraph (block-container_fox-wrap_anchored's third case)
            armedTop = Math.max(bandTop, pageStart.totalWidth);
            pendingFloatTop = armedTop;
            armedTopInFlow = armedTop - pageTopInList;
            obstacleEdge = true;
            if (clears) {
                // a word processor's drawing anchored below a band that clears the column waits for the list after
                // the edge, where its paragraph lies once the band has pushed it down, as after a drawing's band
                // (fop/CR-050's in turn; the review's x12, a drawing drawn 100pt above its paragraph as in r128)
                wordBandTopInFlow = Math.min(wordBandTopInFlow, bandTop - pageTopInList);
            }
            wantPageTopEdge(pageStart, bandTop - pageTopInList);
            pageTopEdgeFrom(box);
            return;
        }
        if (obstacle.isWordBand() && meetsFirstLine) {
            // hook anchored-drawing-band (fop/CR-050): a drawing's band meets every line, the page's first too, which
            // goes below it or beside it (Word's anchor-top round, item 79): the page's start is the edge. At a
            // list's start that is no break, and the page breaker reads the list again from where it began
            armedTopInFlow = bandTop - pageTopInList;
            if (pageStart.line > 0) {
                takePageTopEdge(pageStart);
            } else {
                listStartEdge = true;
                takePageTopEdge(pageStart);
            }
            return;
        }
        if (bandTop >= totalWidth) {
            // the band lies ahead: the edge is the first legal break after which a line would cross its top
            armedTop = bandTop;
        } else if (bandTop > pageTopInList || pageStart.line == 0 || !pageStartRestartable(pageStart)) {
            // the band begins above the box, on this page: the elements from the page's start are read again
            // with the band known, and the edge found as above (CR-024 §10.1). At a list's start the page's
            // top lies above the list, so the lines before the list keep their width and the first line of the
            // list is the earliest the edge can be. So too where the band covers the page's top but no restart
            // resolves from the page's start, a break between a table's rows: the edge is the first break after
            // which the content can be read again, past the table (fop/CR-052)
            armedTop = Math.max(bandTop, pageStart.totalWidth);
            rewindTo = pageStart;
        } else {
            // the band covers the page's top: the page's start, a break in this list, is the edge itself
            armedTopInFlow = bandTop - pageTopInList;
            takePageTopEdge(pageStart);
            return;
        }
        pendingFloatTop = armedTop;
        armedTopInFlow = armedTop - pageTopInList;
        obstacleEdge = true;
        if (log.isDebugEnabled()) {
            log.debug("Obstacle armed: " + obstacle + " band " + bandTop + ".." + bandBottom + " in list, intrusions "
                    + intrusions[0] + "/" + intrusions[1] + (rewindTo != null ? ", read again from "
                    + rewindTo.position : ""));
        }
    }

    /**
     * A page-anchored obstacle taken up for a page whose holder is met again where every reading of this list puts it
     * on a later page: its row is taken off the page's set, and it is taken up again where the holder lands
     * (fop/CR-084). The page's scan (scanObstaclesOfFirstPage) reads a holder where it lies before the page's bands
     * narrow the lines above it; pushed below the page's foot since, the holder lands on the next page, where its
     * band was never armed, the picture drawn there with the lines run over it (docx4j-76's CR-100 bench,
     * 30aaf19677, once the holder went with its line). A holder met on the page it was taken up for is left alone.
     */
    private void takeUpOnLaterPage(KnuthBox box, PageSequenceLayoutManager pslm) {
        Obstacle o = pslm.getObstacleRegistry().startedHolderOf(box.getPosition());
        if (o == null || (!o.isPageRelative() && !o.isWordBand()) || o.getArmedPage() < 0 || o.isTakenUpOnLaterPage()
                || pageProvider == null) {
            return;
        }
        if (earliestActivePage() > o.getArmedPage()) {
            int[] row = o.getRow();
            if (row != null) {
                armedObstacles.remove(row);
                pslm.removePageObstacle(row);
            }
            if (log.isDebugEnabled()) {
                log.debug("Obstacle taken up again on a later page, its holder met there: " + o);
            }
            o.takeUpAgain();
            o.setTakenUpOnLaterPage();
        }
    }

    /** The number of the earliest page an active node begins, -1 where none (fop/CR-084). */
    private int earliestActivePage() {
        for (int i = startLine; i < endLine; i++) {
            KnuthNode node = getNode(i);
            if (node != null) {
                return pageProvider.getPage(false, pageProvider.pageIndexOfPart(node.line),
                        PageProvider.RELTO_CURRENT_ELEMENT_LIST).getPageViewport().getPageNumber();
            }
        }
        return -1;
    }

    /** The node this list's reading began from (§11.8). */
    private KnuthNode listStart() {
        KnuthNode node = getNode(0);
        return node != null ? node : currentPageStart();
    }

    /** {@inheritDoc} */
    @Override
    protected int rewindRequested(int elementIndex) {
        if (rewindTo == null) {
            return NO_REWIND;
        }
        KnuthNode node = rewindTo;
        rewindTo = null;
        removeAllNodes();
        int next = restartFrom(node, elementIndex);
        if (node.line == 0) {
            // every legal break of the list is read again, its first among them (fop/CR-098)
            besideBreakSeen = false;
            // the list's start node counts from 0, where initialize began the reading at the flow's height for a
            // list after a float's foot: read again from it, every height was that far short of a band measured
            // in the flow, and the edge was taken that far late, at or past the band's foot (fop/CR-081's review:
            // a picture's band below a page-anchored table's, met in the list read after the table's clearance)
            totalWidth = listStartTotalWidth;
        }
        // the list's start node is no break: its totals hold nothing, so every element is read again from the
        // first, where a break node's trailing glue is in its totals and the reading goes on from its next box
        return node.line == 0 ? -1 : next;
    }

    /**
     * The start of a page an armed obstacle's band covers, a break in this list, is the edge itself: the parts
     * before it are added, the float part is empty, and the next list begins on the new page with the lines
     * narrowed from its first (fop/CR-024 §11.2).
     */
    private void takePageTopEdge(KnuthNode pageStart) {
        armedTop = pageStart.totalWidth;
        obstacleEdge = true;
        removeAllNodes();
        handlingStartOfFloat = true;
        bestFloatEdgeNode = createNode(pageStart.position, pageStart.line + 1, pageStart.fitness,
                pageStart.totalWidth, pageStart.totalStretch, pageStart.totalShrink, 0, 0, 0, 0,
                pageStart.totalDemerits, pageStart);
        if (log.isDebugEnabled()) {
            log.debug("Obstacle armed at the page's top: " + armedObstacle + ", the edge at " + pageStart.position);
        }
    }

    /** The page start an obstacle's band meeting its first line asks to be the edge (fop/CR-081). */
    private void wantPageTopEdge(KnuthNode pageStart, int topInFlow) {
        if (pageTopEdgeWanted == null) {
            pageTopEdgeWanted = pageStart;
            pageTopWantedInFlow = topInFlow;
        } else {
            pageTopWantedInFlow = Math.max(pageTopWantedInFlow, topInFlow);
        }
    }

    /**
     * Outside the first page's scan, the page's start wanted as the edge is taken once the page's later obstacles
     * are armed (fop/CR-081): a page begun at a break mid-list, which no scan reads.
     */
    private void pageTopEdgeFrom(KnuthBox box) {
        if (pageTopEdgeWanted == null || scanningPage) {
            return;
        }
        scanningPage = true;
        try {
            armObstaclesOfPageAfter(box);
        } finally {
            scanningPage = false;
        }
        takeWantedPageTopEdge();
    }

    /**
     * The page's start wanted as the edge, taken (fop/CR-081): every row armed for the page goes to the page
     * breaker as its set, the lines beside the bands that meet the first line from the page's top, a lower band's
     * top a later event (§11.8).
     */
    private void takeWantedPageTopEdge() {
        if (pageTopEdgeWanted == null || currentPageStart() == null) {
            pageTopEdgeWanted = null;
            return;
        }
        KnuthNode pageStart = pageTopEdgeWanted;
        pageTopEdgeWanted = null;
        rewindTo = null;
        if (pageStart.line == 0) {
            listStartEdge = true;
        }
        takePageTopEdge(pageStart);
        armedTopInFlow = pageTopWantedInFlow;
    }

    /**
     * Whether a page's start, a break in this list, can be an edge: the page breaker reads the content after it
     * again from the layout manager there, which a table cannot do from a row. The page-top edge had been taken at
     * any page's start: a drawing's band meeting the first line of a page that began between a table's rows ended
     * the layout (NoSuchElementException in LMiter.next, the table asked for a child to restart at and given none;
     * docx4j CR-089, corpus 2db5e3dc; fop/CR-052).
     * @param pageStart the page's start, a break node
     * @return whether a restart resolves from it
     */
    private boolean pageStartRestartable(KnuthNode pageStart) {
        return pageStart.position >= 0 && edgeRestartable(pageStart.position)
                && !insideNonRestartable(pageStart.position);
    }

    /**
     * Whether the first line of the page beginning at a node, its text, meets a band: reaches below its top and
     * begins above its foot (fop/CR-050; the foot since fop/CR-081, a band wholly above a line that a space read past
     * a holder put lower being no band it crosses): the glue and penalties at the page's top are discarded, a box of
     * no height (a drawing's holder) read past.
     * @param pageStart the page's start, a break or the list's start
     * @param top the band's top, in this list's widths
     * @param foot the band's foot, in this list's widths
     */
    private boolean firstLineOfPageCrosses(KnuthNode pageStart, int top, int foot) {
        int bottom;
        int from;
        if (pageStart.line == 0) {
            bottom = listInFlowCoordinates ? listStartFlowY : pageStart.totalWidth;
            from = 0;
        } else {
            bottom = pageStart.totalWidth;
            from = pageStart.position + 1;
        }
        boolean seenBox = false;
        for (int i = from; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (e.getWidth() > 0) {
                    LineLayoutManager.LineBreakPosition line = lineOf(e.getPosition());
                    int textTop = line == null ? 0 : line.getSpaceBefore();
                    return bottom + textBottomOfBox(i) > top && bottom + textTop < foot;
                }
                seenBox = true;
            } else if (e.isGlue()) {
                if (seenBox) {
                    bottom += e.getWidth();
                }
            } else if (e.isForcedBreak() && i > from) {
                return false;
            }
        }
        return false;
    }

    /**
     * A word processor's drawing anchored in its paragraph is settled where its band was armed (fop/CR-050): its box's
     * place on that page, which it is drawn at wherever its holder lands, as Word places it once.
     * @param boxInFlow the box's top in the page's flow, clamped
     */
    private void settleWordBand(Obstacle obstacle, KnuthNode pageStart, int boxInFlow, int[] shift) {
        PageViewport pv = pageOf(pageStart);
        int[] box = boxInPage(obstacle, pageStart, pv, boxInFlow);
        obstacle.settle(pv, box[0] + shift[0], box[1] + shift[1]);
        LayoutManager holder = obstacle.getLayoutManager().getParent();
        if (!obstacle.isPageRelative() && holder != null && holder.getParent() instanceof BlockLayoutManager
                && topLevelLM instanceof PageSequenceLayoutManager) {
            // fop/CR-101 (F3): the paragraph's other boxes are placed from where it lies now, before its own bands
            // move its lines (11783's boxes drawn 581pt right in the widest segment, 6614's below two clearing bands)
            PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) topLevelLM;
            int[] g = columnOf(pageStart, pv);
            pslm.getObstacleRegistry().settleParagraph(holder.getParent(), pv, g[1],
                    g[0] + totalWidth - pageTopInList(pageStart), pslm.getStartIntrusionAdjustment());
        }
        if (log.isDebugEnabled()) {
            log.debug("Drawing settled at " + (box[0] + shift[0]) + "," + (box[1] + shift[1]) + ": " + obstacle);
        }
    }

    /**
     * Hook obstacle-keep-on-page (fop/CR-100): whether the page can break after a drawing's holder, its paragraph's
     * first line taken, before the content reaches the given height below it.
     */
    private boolean legalBreakAfterHolderWithin(KnuthBox holder, int room) {
        int width = 0;
        boolean afterBox = false;
        boolean content = false;
        for (int i = par.indexOf(holder) + 1; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                width += e.getWidth();
                if (width > room) {
                    return false;
                }
                afterBox = true;
                content |= e.getWidth() > 0;
            } else if (e.isGlue()) {
                if (afterBox && content) {
                    return true;
                }
                width += e.getWidth();
                afterBox = false;
            } else {
                if (content && (e.isForcedBreak() || ((KnuthPenalty) e).getPenalty() < KnuthElement.INFINITE)) {
                    return width + e.getWidth() <= room;
                }
                afterBox = false;
            }
        }
        return false;
    }

    /** Hook obstacle-keep-on-page (fop/CR-100): whether a drawing's paragraph keeps its lines together. */
    private static boolean holderKeptTogether(Obstacle obstacle) {
        LayoutManager holderLM = obstacle.getLayoutManager().getParent();
        LayoutManager paragraph = holderLM == null ? null : holderLM.getParent();
        return paragraph instanceof BlockLayoutManager
                && !((BlockLayoutManager) paragraph).getKeepTogether().isAuto();
    }

    /**
     * Hook obstacle-keep-on-page (fop/CR-100): the paper's foot below the top of the body of the page a part begins,
     * which Word's modes 12 and 14 keep a paragraph-placed drawing above.
     */
    private int paperFootInBody(KnuthNode pageStart) {
        PageViewport pv = pageOf(pageStart);
        return (int) pv.getViewArea().getHeight() - columnOf(pageStart, pv)[0];
    }

    /** The page a part begins, where the page breaker lays it (fop/CR-050). */
    private PageViewport pageOf(KnuthNode pageStart) {
        if (pageProvider != null) {
            return pageProvider.getPage(false, pageProvider.pageIndexOfPart(pageStart.line),
                    PageProvider.RELTO_CURRENT_ELEMENT_LIST).getPageViewport();
        }
        return ((PageSequenceLayoutManager) topLevelLM).getCurrentPV();
    }

    /** The geometry of the column a part lies in: the body's top, the column's start and width, in the page. */
    private int[] columnOf(KnuthNode pageStart, PageViewport pv) {
        boolean spanAll = childLC != null && childLC.getCurrentSpan() == Constants.EN_ALL;
        int column = pageProvider != null ? pageProvider.columnIndexOfPart(pageStart.line) : 0;
        return PageSequenceLayoutManager.columnGeometryInPage(pv, column, spanAll);
    }

    /**
     * A drawing's box in the page: a fixed one where it is, an anchored one at the column's start plus its left and
     * the body's top plus its top in the flow; with the page's right and left edges, which bound a move off another
     * drawing (fop/CR-050 §17).
     * @return x, y, the page's right edge and its left edge, in the page
     */
    private int[] boxInPage(Obstacle obstacle, KnuthNode pageStart, PageViewport pv, int boxInFlow) {
        int right = (int) pv.getViewArea().getWidth();
        if (obstacle.isPageRelative()) {
            return new int[] {obstacle.getLeft(), obstacle.getTop(), right, 0};
        }
        int[] g = columnOf(pageStart, pv);
        return new int[] {g[1] + obstacle.getLeft(), g[0] + boxInFlow, right, 0};
    }

    /**
     * Hook anchored-drawing-band (fop/CR-050 §16): where a word processor's drawing goes to clear the drawings settled
     * before it on the page that it would overlap, either saying allowOverlap="0". Word moves the later drawing to the
     * earlier one's right edge where it fits there, whichever side it overlaps from; else to its left edge where it
     * fits; else below it, to its foot, at its own x; flush, the wrap distances not counted (rounds cr050-overlap and
     * cr050-overlap2: o01 to o03 and o05, d01 and d02, r01, r02, t01 to t03). It fits where it stays on the page, in
     * the margin if need be (round cr050-fits: cp01 to 436, cp03 to 8 on a 544pt page whose column is 36 to 508).
     * @param boxInFlow the box's top in the page's flow, for an anchored one
     * @return the move, millipoints to the right and down
     */
    private int[] overlapShift(Obstacle obstacle, KnuthNode pageStart, int boxInFlow) {
        if (!(topLevelLM instanceof PageSequenceLayoutManager)) {
            return new int[2];
        }
        PageViewport pv = pageOf(pageStart);
        List<Obstacle> earlier = ((PageSequenceLayoutManager) topLevelLM).getObstacleRegistry().settledOn(pv);
        if (earlier.isEmpty()) {
            return new int[2];
        }
        int[] box = boxInPage(obstacle, pageStart, pv, boxInFlow);
        int x = box[0];
        int y = box[1];
        int w = obstacle.getWidth();
        int h = obstacle.getHeight();
        for (int pass = 0; pass <= earlier.size(); pass++) {
            boolean moved = false;
            for (Obstacle o : earlier) {
                if (o == obstacle || (obstacle.allowsOverlap() && o.allowsOverlap())) {
                    continue;
                }
                int ox = o.getSettledX();
                int oy = o.getSettledY();
                if (x < ox + o.getWidth() && ox < x + w && y < oy + o.getHeight() && oy < y + h) {
                    if (ox + o.getWidth() + w <= box[2]) {
                        x = ox + o.getWidth();
                    } else if (ox - w >= box[3]) {
                        x = ox - w;
                    } else {
                        x = box[0];
                        y = oy + o.getHeight();
                    }
                    moved = true;
                }
            }
            if (!moved) {
                break;
            }
        }
        return new int[] {x - box[0], y - box[1]};
    }

    /**
     * Hook anchored-drawing-band (fop/CR-050): how far above a drawing's holder its paragraph begins, its share of
     * the gap above it. Word measures a drawing relative to its paragraph from the paragraph's top above its share:
     * the gap between two paragraphs is the greater of the space after the one and the space before the other, the
     * space after comes first, and the paragraph's share is the rest (rounds cr050-space s03, cr050-mid and
     * cr050-share: after 12, before 24, the picture 12 above the holder; after 24, before 12, at it). Its border and
     * padding before count with its space, as CR-023 takes a float's anchor's top. Other holders before it in the
     * paragraph are read past; a space-after counts only from a block on the same page.
     * @param holder the box holding the drawing
     * @param obstacle the drawing
     * @param pageStartIndex the index of the element the page begins at, -1 at the list's start
     * @return the height, 0 where the holder is not in a block of its own paragraph
     */
    private int paragraphAboveHolder(KnuthBox holder, Obstacle obstacle, int pageStartIndex) {
        LayoutManager holderLM = obstacle.getLayoutManager().getParent();
        LayoutManager paragraph = holderLM == null ? null : holderLM.getParent();
        if (!(paragraph instanceof BlockLayoutManager)) {
            return 0;
        }
        int glue = 0;
        int previous = -1;
        for (int i = par.indexOf(holder) - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (e.getWidth() > 0) {
                    previous = i;
                    break;
                }
            } else if (e.isGlue()) {
                glue += e.getWidth();
            }
        }
        int previousAfter = previous > pageStartIndex ? spaceAfterOfBlockOf(getElement(previous)) : 0;
        Block block = ((BlockLayoutManager) paragraph).getBlockFO();
        CommonBorderPaddingBackground borders = block.getCommonBorderPaddingBackground();
        int own = block.getCommonMarginBlock().spaceBefore.getOptimum(null).getLength().getValue()
                + borders.getBorderBeforeWidth(false) + borders.getPaddingBefore(false, paragraph);
        return Math.max(0, Math.min(glue - previousAfter, own));
    }

    /**
     * Where the text of the line before a holder's paragraph ends, in this list's widths: the content box before the
     * holder, the glue and the boxes of no height (other holders) between read past (fop/CR-050 §16).
     * @return the height, or Integer.MAX_VALUE where no content precedes the holder in this list
     */
    private int textBottomBeforeHolder(KnuthBox holder) {
        int y = totalWidth;
        for (int i = par.indexOf(holder) - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (e.getWidth() > 0) {
                    return y - e.getWidth() + textBottomOfBox(i);
                }
            } else if (e.isGlue()) {
                y -= e.getWidth();
            }
        }
        return Integer.MAX_VALUE;
    }

    /** The innermost block a box lies in, as its position chain gives it, or null (fop/CR-050). */
    private static BlockLayoutManager blockOf(KnuthElement e) {
        BlockLayoutManager block = null;
        for (Position p = e.getPosition(); p != null; p = p.getPosition() == p ? null : p.getPosition()) {
            if (p.getLM() instanceof BlockLayoutManager) {
                block = (BlockLayoutManager) p.getLM();
            }
        }
        return block;
    }

    /** The space-after the innermost block a box lies in states, its optimum; 0 for none (fop/CR-050). */
    private static int spaceAfterOfBlockOf(KnuthElement e) {
        BlockLayoutManager block = blockOf(e);
        return block == null ? 0
                : block.getBlockFO().getCommonMarginBlock().spaceAfter.getOptimum(null).getLength().getValue();
    }

    /**
     * At an obstacle's start edge, how much of the space the first block after the edge keeps is the space-after of
     * the block before it. A paragraph a band pushes below it keeps only its own share of the gap, and the block keeps
     * the gap as resolved; the clearance gives the rest back. Word's, for a drawing's band (fop/CR-050, round
     * cr050-share, p04: a label with 24 before after a line with 18 after, at the band's foot plus 6) and for a
     * frame's (fop/CR-051, round cr050-frame, f02: the foot plus 6 where the fork had 24), marked or not. 0 at any
     * other edge, or where no block precedes the edge in this list.
     */
    int keptSpaceOfBlockBeforeEdge() {
        if (!obstacleEdge || bestFloatEdgeNode == null) {
            return 0;
        }
        int edge = bestFloatEdgeNode.position;
        int previous = -1;
        for (int i = edge; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                previous = i;
                break;
            }
        }
        // the space laid below the band before the pushed paragraph's text: the space the first block read again
        // keeps, as the list before resolved it, and the glue after that block's first box up to the text (a frame's
        // own paragraph of no height before the pushed one, cr050-frame f02)
        int first = -1;
        int next = -1;
        int laid = 0;
        for (int i = edge + 1; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (first < 0) {
                    first = i;
                }
                if (e.getWidth() > 0) {
                    next = i;
                    break;
                }
            } else if (e.isGlue() && first >= 0) {
                laid += e.getWidth();
            } else if (e.isForcedBreak()) {
                break;
            }
        }
        if (previous < 0 || next < 0) {
            return 0;
        }
        BlockLayoutManager restarted = blockOf(getElement(first));
        BlockLayoutManager pushed = blockOf(getElement(next));
        if (pushed == null) {
            return 0;
        }
        if (restarted != null && restarted.effSpaceBefore != null) {
            laid += restarted.effSpaceBefore.getOpt();
        }
        int before = pushed.getBlockFO().getCommonMarginBlock().spaceBefore.getOptimum(null).getLength().getValue();
        int share = Math.max(0, before - spaceAfterOfBlockOf(getElement(previous)));
        return Math.max(0, laid - share);
    }

    /** @param restartable whether the page breaker can read this list again from where it began (fop/CR-050) */
    void setListRestartable(boolean restartable) {
        listRestartable = restartable;
    }

    /** @return whether the edge is this list's start, a page's top a drawing's band meets (fop/CR-050) */
    boolean hasListStartEdge() {
        return listStartEdge && bestFloatEdgeNode != null;
    }

    /**
     * A deferred obstacle (§11.5) at a legal break after its box: the first active node whose page holds the box
     * below the band is the start of the page the box lands on, and the band covers that page's top, so that
     * node is the edge; with none, the nodes whose pages cannot hold it are deactivated as too long by
     * computeDifference, and the algorithm's restart reads the box again.
     * @return whether the edge was taken, which ends the algorithm
     */
    private boolean takeDeferredObstacle(int elementIdx) {
        if (deferredObstacle == null || elementIdx <= deferredBoxIndex || handlingFloat()) {
            return false;
        }
        for (int line = startLine; line < endLine; line++) {
            for (KnuthNode node = getNode(line); node != null; node = node.next) {
                // the box's height on the node's page, from the page's top: a list begun mid-page has its first page's
                // top above its start, and measured from the start, the page the band had been deferred from was
                // taken for the page the box lands on; the list's start, no break, was then the edge, and the layout
                // ended (corpus 4a9d695a5e and 5c18f780e3, docx4j CR-089 round 4's AE; fop/CR-060)
                int boxY = deferredBoxWidth - pageTopInList(node);
                // the landing page's start is the edge, so a restart must resolve from it (fop/CR-052)
                if (boxY >= 0 && boxY + deferredBandHeight < getLineWidth(node)
                        && (node.line == 0 || pageStartRestartable(node))) {
                    Obstacle obstacle = deferredObstacle;
                    // the holder is read below, after the deferral is cleared: its index was cleared first, and a
                    // drawing's deferral read element -1 (IndexOutOfBoundsException; fop/CR-052)
                    int holderIndex = deferredBoxIndex;
                    deferredObstacle = null;
                    deferredBoxIndex = -1;
                    obstacle.setStarted();
                    armedObstacle = obstacle;
                    if (deferredFromBox != null) {
                        // anchored in its paragraph: the band lies where the box landed (fop/CR-024 phase B)
                        int[] f = deferredFromBox;
                        // a drawing measured from its paragraph's top, kept below the flow's top, and settled on the
                        // page its paragraph lands on (fop/CR-050)
                        KnuthBox holder = (KnuthBox) getElement(holderIndex);
                        int above = obstacle.isWordBand()
                                ? Math.min(paragraphAboveHolder(holder, obstacle, node.position), boxY) : 0;
                        int clamp = obstacle.clampShift(boxY - above);
                        int top = boxY - above + f[0] + clamp;
                        int[] shift = new int[2];
                        if (obstacle.isWordBand()) {
                            int boxInFlow = boxY - above + obstacle.getTop() + clamp;
                            shift = overlapShift(obstacle, node, boxInFlow);
                            settleWordBand(obstacle, node, boxInFlow, shift);
                            top += shift[1];
                        }
                        boolean clears = deferredIntrusions[0] + deferredIntrusions[1] >= f[5];
                        int[] row = Obstacle.row(top, top + f[1], deferredIntrusions, clears, f[2] + shift[0],
                                f[3] + shift[0], f[4] == 1, f[5]);
                        obstacle.setRow(row);
                        armedObstacles.add(row);
                        armedTopInFlow = Math.max(0, top);
                    } else {
                        armedObstacles.add(Obstacle.row(deferredBandBottomInPage - deferredBandHeight,
                            deferredBandBottomInPage, deferredIntrusions, true, 0, 0, false, 0));
                        armedTopInFlow = deferredBandBottomInPage - deferredBandHeight;
                    }
                    deferredFromBox = null;
                    takePageTopEdge(node);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The height of the boxes and glue of this list that lie between two heights of it, read from the page's
     * start node (fop/CR-024 §11.15).
     */
    private int contentWithin(KnuthNode pageStart, int from, int to) {
        int content = 0;
        int y = pageStart.totalWidth;
        for (int i = pageStart.position + 1; i < par.size() && y < to; i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() || e.isGlue()) {
                int w = e.getWidth();
                int top = Math.max(y, from);
                int bottom = Math.min(y + w, to);
                if (bottom > top) {
                    content += bottom - top;
                }
                y += w;
            }
        }
        return content;
    }

    /** The lowest foot among the obstacles armed for the page, in list coordinates (fop/CR-024 §11.15). */
    private int armedBottomInList(int pageTopInList) {
        int bottom = -1;
        for (int[] o : armedObstacles) {
            bottom = Math.max(bottom, o[1] + pageTopInList);
        }
        return bottom;
    }

    /** The top of the page being filled, in list coordinates (fop/CR-024 §11.15). */
    private int currentPageTopInList() {
        KnuthNode pageStart = currentPageStart();
        return pageStart == null ? 0 : pageTopInList(pageStart);
    }

    /** The active node of the highest part number: the start of the page being filled (fop/CR-024). */
    private KnuthNode currentPageStart() {
        for (int i = endLine - 1; i >= startLine; i--) {
            KnuthNode node = getNode(i);
            if (node != null) {
                return node;
            }
        }
        return null;
    }

    /**
     * @return whether the float start edge being handled is an obstacle's, armed here or pending from the
     * page's set
     */
    protected boolean hasObstacleEdge() {
        return obstacleEdge;
    }

    /** @return the obstacles armed for the page, in its flow coordinates, handed over once (fop/CR-024 §11.8) */
    protected List<int[]> takeArmedObstacles() {
        List<int[]> armed = new ArrayList<int[]>(armedObstacles);
        armedObstacles.clear();
        return armed;
    }

    /**
     * @param row a row of the obstacles armed for the page
     * @return whether it is a word processor's drawing placed from its paragraph (fop/CR-101, F4)
     */
    protected boolean isArmedWordBand(int[] row) {
        return armedWordBands.contains(row);
    }

    /** @return the top, in the page, that the pending edge was taken for (fop/CR-024 §11.8) */
    protected int getArmedTopInFlow() {
        return armedTopInFlow;
    }

    /**
     * While a float is being handled, a legal break that is the float's edge ends the algorithm there: the node
     * that would be activated is recorded as the edge node instead, and nothing stays active. Before this, an
     * edge at a break the page could also take (its ratio within the threshold) was passed over, every later
     * break deactivated the nodes before it, and the edge became the forced break at the page's end, inside
     * whatever was there: a table in corpus document 4083, where the deferral of fop/CR-020 then left no edge
     * node and handleFloat threw NullPointerException (fop/CR-022 §3.5). A break the page cannot take at all
     * (too long or too short) still reaches createForcedNodes, which records the edge as before.
     */
    @Override
    protected void activateNode(KnuthNode node, int difference, double r, double demerits, int fitnessClass,
            int availableShrink, int availableStretch) {
        if (handlingFloat() && edgeElementIdx >= 0) {
            noteFloatTargetTop(node);
            int[] glue = glueUpToNextBox(edgeElementIdx);
            if (bestFloatEdgeNode == null || demerits <= bestFloatEdgeNode.totalDemerits) {
                bestFloatEdgeNode = createNode(edgeElementIdx, node.line + 1, fitnessClass, totalWidth + glue[0],
                        totalStretch + glue[1], totalShrink + glue[2], r, availableShrink, availableStretch,
                        difference, demerits, node);
                splitEdge = false;
            }
            return;
        }
        super.activateNode(node, difference, r, demerits, fitnessClass, availableShrink, availableStretch);
    }

    /** The width, stretch and shrink of the glue from the break up to the next box, as forceNode counts them. */
    private int[] glueUpToNextBox(int elementIdx) {
        int[] glue = new int[3];
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                break;
            } else if (e.isGlue()) {
                glue[0] += e.getWidth();
                glue[1] += e.getStretch();
                glue[2] += e.getShrink();
            } else if (e.isForcedBreak() && i != elementIdx) {
                break;
            }
        }
        return glue;
    }

    /** The content height as if the break were just before the next box, as forceNode measures a node. */
    private int widthUpToNextBox(int elementIdx) {
        int width = totalWidth;
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement tempElement = getElement(i);
            if (tempElement.isBox()) {
                break;
            } else if (tempElement.isGlue()) {
                width += tempElement.getWidth();
            } else if (tempElement.isForcedBreak() && i != elementIdx) {
                break;
            }
        }
        return width;
    }

    /**
     * Overridden to consider penalties with value {@link KnuthElement#INFINITE}
     * as legal break-points, if the current keep-context allows this
     * (a keep-*.within-page="always" constraint still permits column-breaks)
     * {@inheritDoc}
     */
    @Override
    protected void handlePenaltyAt(KnuthPenalty penalty, int position,
                                   int allowedBreaks) {
        super.handlePenaltyAt(penalty, position, allowedBreaks);
        /* if the penalty had value INFINITE, default implementation
         * will not have considered it a legal break, but it could still
         * be one.
         */
        if (penalty.getPenalty() == KnuthPenalty.INFINITE) {
            int breakClass = penalty.getBreakClass();
            if (breakClass == Constants.EN_PAGE
                    || breakClass == Constants.EN_COLUMN) {
                considerLegalBreak(penalty, position);
            } else if (breakClass == Constants.EN_LINE && pendingFloatTop >= 0 && !handlingFloat()
                    && !insideNonRestartable(position) && nextBoxHasContent(position) && edgeRestartable(position)
                    && (nextLineCrosses(position, pendingFloatTop)
                            || nonRestartableReaches(position, pendingFloatTop))) {
                // a line boundary that orphans or widows keep (hook obstacles-in-the-line, fop/CR-024 §11.4):
                // no page break, but the edge before the first line that would cross a pending band's top,
                // which considerLegalBreak takes (startPendingFloat) and elementCanEndLine then allows; and a
                // keep-with-next (an infinite penalty of class line) before a table that would reach the top of
                // a pending float: the edge is before the table all the same, as a word processor sets such a
                // table below a floating table and leaves the heading kept with it where it is (Word's
                // float-top-crossing-table probe, case 2; fop/CR-032). Without this the table was set full width
                // over the float, no edge being offered inside it (corpus 4083's date table)
                considerLegalBreak(penalty, position);
            } else if (breakClass == Constants.EN_LINE && floatHeight != 0
                    && nextBoxHasContent(position) && edgeRestartable(position)
                    && (handlingEndOfFloat || (floatEndsAtTop ? nextLineCrosses(position, floatHeight)
                            : widthUpToNextBox(position) + lineBoxTopOffsetOfNextBox(position) >= floatHeight)
                        || overflowsBesideFloatAtNextBox(position))) {
                // and the edge at an obstacle's foot, or at the next band's top, within those lines: the lines
                // beside a band keep their widows and orphans (§11.19), so the boundary is where the lines
                // widen again, which considerLegalBreak takes as the end edge (the foot found by handleBox at
                // the box across it, or by the test considerLegalBreak makes at a legal break); and before a line
                // that does not fit the room beside the band, which a word processor sets below the object with
                // the rest of its paragraph whatever the orphans (CR-023 §4.2's mark; Word's float-gap-words
                // case 3, fop/CR-031 §10). So too at a side float's foot, and between blocks: a keep-with-next is
                // an infinite penalty of class line, so a paragraph kept with the one above and wholly below the
                // foot was set beside the float, no edge being offered before it (fop/CR-038)
                considerLegalBreak(penalty, position);
            }
        }
    }

    /**
     * Handles the footnotes cited inside a block-level box. Updates footnotesList and the
     * value of totalFootnotesLength with the lengths of the given footnotes.
     * @param elementLists list of KnuthElement sequences corresponding to the footnotes
     * bodies
     */
    private void handleFootnotes(List<List<KnuthElement>> elementLists) {
        // initialization
        if (!footnotesPending) {
            footnotesPending = true;
            footnotesList = new ArrayList<List<KnuthElement>>();
            lengthList = new ArrayList<Integer>();
            totalFootnotesLength = 0;
        }
        if (!newFootnotes) {
            newFootnotes = true;
            firstNewFootnoteIndex = footnotesList.size();
        }

        // compute the total length of the footnotes
        for (List<KnuthElement> noteList : elementLists) {
            int noteLength = 0;
            footnotesList.add(noteList);
            for (KnuthElement element : noteList) {
                if (element.isBox() || element.isGlue()) {
                    noteLength += element.getWidth();
                }
            }
            int prevLength = (lengthList == null || lengthList.isEmpty())
                    ? 0
                    : ListUtil.getLast(lengthList);
            if (lengthList != null) {
                lengthList.add(prevLength + noteLength);
            }
            totalFootnotesLength += noteLength;
        }
    }

    /** {@inheritDoc} */
    @Override
    protected int restartFrom(KnuthNode restartingNode, int currentIndex) {
        if (handlingStartOfFloat && bestFloatEdgeNode == null) {
            // the float's start was refused (createForcedNodes): the anchor box is handled again from the restart
            handlingStartOfFloat = false;
            floatStartListTop = -1;
            floatAnchorListTop = -1;
            floatStartListBottom = 0;
            if (armedObstacle != null) {
                // an armed obstacle stays pending from its band's top (fop/CR-024)
                pendingFloatTop = armedTop;
            }
        }

        int returnValue = super.restartFrom(restartingNode, currentIndex);
        newFootnotes = false;
        if (footnotesPending) {
            // remove from footnotesList the note lists that will be met
            // after the restarting point
            for (int j = currentIndex; j >= restartingNode.position; j--) {
                final KnuthElement resetElement = getElement(j);
                if (resetElement instanceof KnuthBlockBox
                        && ((KnuthBlockBox) resetElement).hasAnchors()) {
                    resetFootnotes(((KnuthBlockBox) resetElement).getElementLists());
                }
            }
            assert restartingNode instanceof KnuthPageNode;
            KnuthPageNode restartingPageNode = (KnuthPageNode) restartingNode;
            footnoteElementIndex = restartingPageNode.footnoteElementIndex;
            footnoteListIndex = restartingPageNode.footnoteListIndex;
            totalFootnotesLength = restartingPageNode.totalFootnotes;
            insertedFootnotesLength = restartingPageNode.insertedFootnotes;
        }
        return returnValue;
    }

    private void resetFootnotes(List<List<KnuthElement>> elementLists) {
        for (int i = 0; i < elementLists.size(); i++) {
            ListUtil.removeLast(footnotesList);
            ListUtil.removeLast(lengthList);
        }
        // update footnotesPending;
        if (footnotesList.size() == 0) {
            footnotesPending = false;
        }
    }

    /** {@inheritDoc} */
    @Override
    protected void considerLegalBreak(KnuthElement element, int elementIdx) {
        if (element.isPenalty()) {
            int breakClass = ((KnuthPenalty) element).getBreakClass();
            switch (breakClass) {
            case Constants.EN_PAGE:
                if (this.currentKeepContext != breakClass) {
                    this.lastBeforeKeepContextSwitch = getLastTooShort();
                }
                this.currentKeepContext = breakClass;
                break;
            case Constants.EN_COLUMN:
                if (this.currentKeepContext != breakClass) {
                    this.lastBeforeKeepContextSwitch = getLastTooShort();
                }
                this.currentKeepContext = breakClass;
                break;
            case Constants.EN_AUTO:
                this.currentKeepContext = breakClass;
                break;
            default:
                //nop
            }
        }
        boolean edgeDeferred = false;
        edgeElementIdx = elementIdx;
        if (!handlingFloat()) {
            // the last legal break before a float's anchor is the split edge's place (fop/CR-034)
            lastLegalBreakIdx = elementIdx;
            lastLegalBreakWidth = totalWidth;
        }
        if (takeDeferredObstacle(elementIdx)) {
            return;
        }
        if (pendingFloatTop >= 0 && !handlingFloat() && !insideNonRestartable(elementIdx)
                && nextBoxHasContent(elementIdx) && edgeRestartable(elementIdx)) {
            // the intrusion cannot start inside a table, which is not restarted from a row (CR-020): a table
            // starting at this break that reaches the float's top takes the start here, before it. A break
            // before a box without content (a block's end marker after its last line) is no edge: the restart
            // from it would resolve outside the paragraph; the break after the marker, between the blocks, is
            // (fop/CR-024 §11.12)
            if (nextLineCrosses(elementIdx, pendingFloatTop) || nonRestartableReaches(elementIdx, pendingFloatTop)) {
                if (obstacleEdge && !armedObstacles.isEmpty() && widthUpToNextBox(elementIdx)
                        >= armedBottomInList(currentPageTopInList())) {
                    // every armed band lies wholly above the next line: nothing is beside the lines, and an
                    // edge here would clear the page's content down by the bands' height (corpus 5218's
                    // letterhead frames, anchored at the page's foot; §11.15). The obstacles are given up.
                    armedObstacles.clear();
                    armedObstacle = null;
                    pendingFloatTop = -1;
                    obstacleEdge = false;
                } else {
                    startPendingFloat();
                }
            }
        }
        if (floatHeight != 0) {
            if (firstBreakBesideBandPastPageFoot(element)) {
                // no legal break of the list beside the band lies above the page's foot (orphans, widows or a keep
                // leave none): the page ends at the list's start, and the list goes to the next page, read again
                // at its width there. Laid beside the band, the lines up to the first legal break were drawn past
                // the foot (fop/CR-098, Enterprise CR-001 §6.6 item 124's fault 2; plutext/xmlgraphics-fop issue 1;
                // Word's round regionobst2, rq01: the break decided on the narrowed lines, a carried line set at
                // its own page's width). A box reaching the band's foot may have asked for the end edge already
                // (handleBox); this break would have been it
                takeEdgeAtListStart();
                edgeElementIdx = -1;
                newFootnotes = false;
                return;
            }
            besideBreakSeen = true;
            // A side float ends at the first legal break after which the content lies wholly below the
            // float's foot: the content height before the break plus the glue up to the next box, the space
            // between two paragraphs included. Without this, a space carrying the next line below the foot
            // left that line laid out beside the float, since only handleBox tested the foot. The height at
            // the edge is kept for deactivateNode, so the content after the float starts below that space
            // (fop/CR-020).
            int edgeWidth = widthUpToNextBox(elementIdx);
            // A line lies below the foot when its line box does, which a word processor draws with the line's
            // leading above its text: the box begins a half-leading above FOP's, whose leading is split around
            // the text (CR-024 §11.3, Word's readings of 2026-10-15). A Word-mode line's box is already that line
            // box, its auto multiple's extra after it as leading glue, so it begins at the box's top (fop/CR-104)
            int textOffset = lineBoxTopOffsetOfNextBox(elementIdx);
            // A block-level FO whose clear names the float's side must not sit beside it: the break before its
            // first box is the float's edge too, and deactivateNode keeps the float's foot as the height the
            // content after the edge starts at, so the FO is laid out below the float (fop/CR-022).
            // at an obstacle's top the lines beside the float change from the first line whose text crosses the
            // top, as at a start edge (§11.8); at a foot, from the first line whose box lies below it
            boolean reachesEvent = nextBoxHasContent(elementIdx) && (floatEndsAtTop
                    ? nextLineCrosses(elementIdx, floatHeight) : edgeWidth + textOffset >= floatHeight);
            if (!handlingEndOfFloat && edgeRestartable(elementIdx) && (reachesEvent || clearsFloatAtNextBox(elementIdx)
                    || overflowsBesideFloatAtNextBox(elementIdx) || nextBoxCrossesPageFoot(elementIdx, edgeWidth)
                    || startsNonRestartableThePageCannotHold(elementIdx, edgeWidth))) {
                handlingEndOfFloat = true;
            } else if (!handlingEndOfFloat && edgeRestartable(elementIdx)
                    && nextLegalBreakCrossesPageFoot(elementIdx, edgeWidth)) {
                // the next box fits above the page's foot, but the next legal break lies past it: this is the last
                // break the page can take, and the content after it goes to the next page (fop/CR-098)
                handlingEndOfFloat = true;
                edgeBeforeCarriedContent = true;
            }
            if (handlingEndOfFloat) {
                floatEdgeWidth = edgeWidth;
                floatEdgeTextOffset = textOffset;
                // The content after the edge is read again from the layout manager there, which a table
                // cannot do (it is not restartable): a break inside one is not the edge, which waits for the
                // first legal break after it. The rows below the float keep the table's width, which the
                // table set once for all its rows, so nothing is drawn differently (fop/CR-020).
                LayoutManager inside = nonRestartableLMOfNextBox(elementIdx);
                edgeDeferred = inside != null && inside == nonRestartableLMOfPreviousBox(elementIdx);
            }
        }
        if (edgeDeferred) {
            handlingEndOfFloat = false;
        }
        super.considerLegalBreak(element, elementIdx);
        if (edgeDeferred) {
            handlingEndOfFloat = true;
            if (activeNodeCount == 0 && bestFloatEdgeNode == null) {
                // a forced break inside the table, made with float handling off: no edge can be taken here (a
                // table is not restarted from a row) and none was taken before it. The float is given up and the
                // page breaks here; the lines after keep the width they were set to beside the float (fop/CR-022)
                log.warn("A side float whose edge falls inside a table the page cannot hold: the float is given up"
                        + " at the page break inside the table, and the lines after it keep their narrowed width.");
                disableFloatHandling();
            }
        }
        edgeElementIdx = -1;
        newFootnotes = false;
    }



    private LayoutManager nonRestartableLMOfNextBox(int elementIdx) {
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && !isSpaceResolverBox(e)) {
                return nonRestartableLM(e.getPosition());
            }
        }
        return null;
    }

    /**
     * Whether a box is one the space resolver made, an auxiliary box of no width before a border or padding, with
     * no position of a layout manager's own. The box before a table's border-before after a space is one: read as
     * the next box, it hid the table from the tests that take a pending float's start edge before a table that
     * reaches the float's top (nextBoxHasContent, nonRestartableLMOfNextBox), so a keep-with-next heading with
     * space-after before such a table was never the edge and the table was set full width over the float (corpus
     * 4083's B.6 under docx4j's step 2, fop/CR-032's case; read 2026-11-04). A block's end marker is auxiliary too
     * but carries the block's position, and stays the box those tests stop at (CR-024 §11.12).
     */
    private static boolean isSpaceResolverBox(KnuthElement e) {
        return e.isBox() && e.isAuxiliary() && e.getWidth() == 0
                && (e.getPosition() == null || e.getPosition() instanceof SpaceResolver.SpaceHandlingPosition);
    }

    /**
     * Whether the next box after the break starts a block-level FO whose clear names the side the current float
     * is on (fop/CR-022). The FO starts there when a layout manager in the box's position chain carrying clear is
     * absent from the previous box's chain; at the head of the list there is no previous box and nothing clears.
     */
    private boolean clearsFloatAtNextBox(int elementIdx) {
        if (!(topLevelLM instanceof PageSequenceLayoutManager)) {
            return false;
        }
        PageSequenceLayoutManager pslm = (PageSequenceLayoutManager) topLevelLM;
        boolean floatAtStart = pslm.getStartIntrusionAdjustment() > 0;
        boolean floatAtEnd = pslm.getEndIntrusionAdjustment() > 0;
        if (!floatAtStart && !floatAtEnd) {
            return false;
        }
        Position previous = positionOfPreviousBox(elementIdx);
        if (previous == null) {
            return false;
        }
        for (Position p = positionOfNextBox(elementIdx); p != null; p = nextInChain(p)) {
            LayoutManager lm = p.getLM();
            if (lm == null) {
                continue;
            }
            int clear = clearOf(lm.getFObj());
            if (clear == Constants.EN_NONE || chainHasLM(previous, lm)) {
                continue;
            }
            if (clear == Constants.EN_BOTH || (clear == Constants.EN_START && floatAtStart)
                    || (clear == Constants.EN_END && floatAtEnd)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the next box starts a non-restartable layout manager (a table's) whose elements would carry the
     * content past the end of the page while the float is on. The edge is then taken here, before the table, and
     * the table starts at the float's foot (the clearance) and breaks across the page as any table does. Deferring
     * the edge into such a table (fop/CR-020) ended in a forced break inside it made with float handling off, no
     * edge node, and a NullPointerException in handleFloat (corpus document 4083, 2026-10-08; fop/CR-022 §3.5).
     */
    private boolean startsNonRestartableThePageCannotHold(int elementIdx, int edgeWidth) {
        LayoutManager starting = nonRestartableLMOfNextBox(elementIdx);
        if (starting == null || starting == nonRestartableLMOfPreviousBox(elementIdx)) {
            return false;
        }
        return edgeWidth + nonRestartableExtent(elementIdx, starting) > lineWidth;
    }

    /**
     * Whether the next box with content would cross the page's foot (fop/CR-036). The heights of a list beside a
     * float start at the float's edge, so the page's fit never reads them against the page: the page's foot is
     * known here only as the cap on the float's foot, which a box lying wholly below it reaches. A box beginning
     * above that foot and crossing it stayed beside the float, drawn past the body's foot, where a word processor
     * moves it, as it does with no float (Enterprise CR-001 item 55, Word's float-foot-empties). The edge is taken
     * before it, and the content after the edge goes to the next page. An anchored object's zero-height holder is
     * read past, with the glue after it, as nextBoxHasContent reads it: it goes with what follows it (fop/CR-038).
     * Stopped at, the edge fell after the holder, at the keep docx4j writes between it and its paragraph's first
     * line, and the holder stayed at this page's foot while the line went to the next page, its picture drawn on
     * this page (fop/CR-084; docx4j-76's CR-100 bench, 30aaf19677).
     */
    private boolean nextBoxCrossesPageFoot(int elementIdx, int edgeWidth) {
        KnuthNode pageStart = currentPageStart();
        if (pageStart == null) {
            return false;
        }
        int afterHolder = -1;
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && !isSpaceResolverBox(e)) {
                if (isEmptyContainerBox(e)) {
                    afterHolder = Math.max(afterHolder, 0);
                    continue;
                }
                return e.getWidth() > 0 && edgeWidth + Math.max(afterHolder, 0) + e.getWidth()
                        > getLineWidth(pageStart) - listStartFlowY;
            } else if (e.isGlue() && afterHolder >= 0) {
                afterHolder += e.getWidth();
            } else if (e.isForcedBreak() && i != elementIdx) {
                return false;
            }
        }
        return false;
    }

    /**
     * Whether the content of a list beside a band, from this legal break up to the next, would cross the page's foot
     * (fop/CR-098): the next box fits, but orphans, widows or a keep leave no break before one that does not, so this
     * break is the last the page can take. Without this the end edge was taken at the next legal break, past the
     * foot, and the lines up to it were drawn beside the band below the body (Enterprise CR-001 §6.6 item 124's
     * fault 2). A zero-height holder is read past, as {@link #nextBoxCrossesPageFoot} reads it.
     */
    private boolean nextLegalBreakCrossesPageFoot(int elementIdx, int edgeWidth) {
        KnuthNode pageStart = currentPageStart();
        if (handlingStartOfFloat || listInFlowCoordinates || pageStart == null || pageStart.line != 0) {
            return false;
        }
        int room = getLineWidth(pageStart) - listStartFlowY;
        // edgeWidth holds the glue up to the next box; past it every element counts, up to the next legal break
        int width = edgeWidth;
        boolean pastBox = false;
        boolean content = false;
        boolean afterContentBox = false;
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                width += e.getWidth();
                pastBox = true;
                afterContentBox = e.getWidth() > 0 && !isSpaceResolverBox(e) && !isEmptyContainerBox(e);
                content |= afterContentBox;
            } else if (e.isGlue()) {
                if (afterContentBox) {
                    return content && width > room;
                }
                if (pastBox) {
                    width += e.getWidth();
                }
            } else if (i != elementIdx) {
                if (e.isForcedBreak() || ((KnuthPenalty) e).getPenalty() < KnuthElement.INFINITE) {
                    return content && width + e.getWidth() > room;
                }
                afterContentBox = false;
            }
        }
        return false;
    }

    /**
     * Whether this list, read beside a band from a start edge part-way down the page, has no legal break above the
     * page's foot: its first, the element given, lies past it (fop/CR-098). The list's heights start at the edge, so
     * the page's foot is read here, as {@link #nextBoxCrossesPageFoot} reads it.
     */
    private boolean firstBreakBesideBandPastPageFoot(KnuthElement element) {
        if (besideBreakSeen || handlingStartOfFloat || listInFlowCoordinates || listStartFlowY <= 0
                || !listRestartable) {
            return false;
        }
        KnuthNode pageStart = currentPageStart();
        if (pageStart == null || pageStart.line != 0) {
            return false;
        }
        int content = totalWidth + (element.isPenalty() ? element.getWidth() : 0);
        return content > getLineWidth(pageStart) - listStartFlowY;
    }

    /**
     * The page ends at this list's start, nothing of it fitting beside the band above the page's foot (fop/CR-098):
     * an end edge at the list's start, with the band's foot at the page's, so that nothing is beside the lines from
     * there; the page breaker reads the list again from where it began (as after fop/CR-050's edge at a list's
     * start), and its first box goes to the next page.
     */
    private void takeEdgeAtListStart() {
        KnuthNode listStart = currentPageStart();
        removeAllNodes();
        handlingEndOfFloat = true;
        listStartEdge = true;
        carriedAtListStart = true;
        floatEndsAtTop = false;
        floatClearance = 0;
        floatHeight = getLineWidth(listStart) - listStartFlowY;
        bestFloatEdgeNode = createNode(listStart.position, listStart.line + 1, listStart.fitness,
                listStart.totalWidth, listStart.totalStretch, listStart.totalShrink, 0, 0, 0, 0,
                listStart.totalDemerits, listStart);
        if (log.isDebugEnabled()) {
            log.debug("Nothing beside the band fits above the page's foot: the page ends at the list's start");
        }
    }

    /** @return whether the edge is this list's start, none of it fitting above the page's foot (fop/CR-098) */
    boolean carriesListToNextPage() {
        return carriedAtListStart && bestFloatEdgeNode != null;
    }

    /** @return whether the end edge lies before content that crosses the page's foot (fop/CR-098) */
    boolean edgeBeforeCarriedContent() {
        return edgeBeforeCarriedContent;
    }

    /** The height of the elements of a non-restartable layout manager starting after this break (CR-022, CR-023). */
    private int nonRestartableExtent(int elementIdx, LayoutManager starting) {
        int extent = 0;
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && nonRestartableLM(e.getPosition()) != starting) {
                break;
            }
            if (e.isBox() || e.isGlue()) {
                extent += e.getWidth();
            }
        }
        return extent;
    }

    /**
     * Whether a non-restartable layout manager (a table's) starting after this break would reach below the given
     * height with its elements: the edge is then before the table, which cannot take one inside (fop/CR-023).
     */
    private boolean nonRestartableReaches(int elementIdx, int top) {
        LayoutManager starting = nonRestartableLMOfNextBox(elementIdx);
        return starting != null && widthUpToNextBox(elementIdx) + nonRestartableExtent(elementIdx, starting) > top;
    }

    /** Whether this break lies inside a non-restartable layout manager, a table's (fop/CR-023). */
    private boolean insideNonRestartable(int elementIdx) {
        LayoutManager inside = nonRestartableLMOfNextBox(elementIdx);
        return inside != null && inside == nonRestartableLMOfPreviousBox(elementIdx);
    }

    /**
     * Whether the next box is a line that did not fit beside the float but would fit without it (marked by
     * LineLayoutManager): the edge is here, and the clearance sets the line, with the rest of its paragraph, at
     * the float's foot, as a word processor moves a word that does not fit beside a table (fop/CR-023 §4.2); or
     * starts a block that asks for more width than the room beside the float (§11.20, fop/CR-031 §11).
     */
    private boolean overflowsBesideFloatAtNextBox(int elementIdx) {
        for (Position p = positionOfNextBox(elementIdx); p != null; p = nextInChain(p)) {
            if (p instanceof LineLayoutManager.LineBreakPosition
                    && ((LineLayoutManager.LineBreakPosition) p).overflowsBesideFloat()) {
                return true;
            }
        }
        // beside an fo:float too, as Word sets a table that does not fit the room beside a floating table
        // (docx4j's float-gap-tables probe, fop/CR-031 §11). The rule was confined to obstacles at first, since
        // gate b270 lost the floating-table probe's case 3 and 8985: the first was a float's intrusion kept on
        // past a forced page break (PageBreaker.endFloatAtForcedBreak), the second the rule taking an unfixed
        // width for wider than a negative room. The block's first box is read past an auxiliary one, which the
        // space resolver puts before a table's border-before after a space (the probe's tables, each after its
        // anchor's space-after: the edge was found inside the table only)
        for (Position p = positionOfNextNonAuxiliaryBox(elementIdx); p != null; p = nextInChain(p)) {
            if (blockWiderThanRoomBesideFloat(p.getLM())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a block-level box beside the float asks for more width than the room there: a table of fixed width,
     * or whose fixed columns sum to more, or a container of fixed width, which a word processor sets below the
     * object as it sets a word that does not fit (hook obstacles-in-the-line, fop/CR-024 §11.20: a letterhead's
     * page-anchored table left 0.25pt beside it, and the flow's table laid there, 568pt wide, was lost). The width
     * read is the FO's, not the laid one, which for a paragraph is the column's whatever the column. Beside an
     * fo:float too since fop/CR-031 §11. A block whose FO fixes no width is never wider: between two floats that
     * overlap, the room is negative, and the -1 that says no width was fixed had sent every empty paragraph there
     * below the floats (corpus 8985's page 13, -1.85pt, gate b312; and b270's 8985 loss before).
     */
    private boolean blockWiderThanRoomBesideFloat(LayoutManager lm) {
        if (!(topLevelLM instanceof PageSequenceLayoutManager)) {
            return false;
        }
        int fixed = fixedIPDOf(lm);
        int room = ((PageSequenceLayoutManager) topLevelLM).getCurrentColumnWidth();
        return fixed >= 0 && fixed > room;
    }

    /**
     * The inline size a block-level layout manager's FO fixes: a table's inline-progression-dimension when not
     * auto, else the sum of its columns' widths under fixed layout; a block-container's when not auto; -1 for
     * anything else (§11.20).
     */
    static int fixedIPDOf(LayoutManager lm) {
        if (lm instanceof org.apache.fop.layoutmgr.table.TableLayoutManager) {
            org.apache.fop.layoutmgr.table.TableLayoutManager tlm
                    = (org.apache.fop.layoutmgr.table.TableLayoutManager) lm;
            Table table = tlm.getTable();
            if (table.getInlineProgressionDimension().getOptimum(tlm).getEnum() != Constants.EN_AUTO) {
                return table.getInlineProgressionDimension().getOptimum(tlm).getLength().getValue(tlm);
            }
            if (!table.isAutoLayout()) {
                int sum = 0;
                for (Object o : table.getColumns()) {
                    org.apache.fop.fo.flow.table.TableColumn col = (org.apache.fop.fo.flow.table.TableColumn) o;
                    if (col != null && col.getColumnWidth() != null) {
                        sum += col.getColumnWidth().getValue(tlm);
                    }
                }
                return sum;
            }
            return -1;
        } else if (lm instanceof BlockContainerLayoutManager) {
            BlockContainerLayoutManager bclm = (BlockContainerLayoutManager) lm;
            BlockContainer bc = (BlockContainer) bclm.getFObj();
            if (bc.getInlineProgressionDimension().getOptimum(bclm).getEnum() != Constants.EN_AUTO) {
                return bc.getInlineProgressionDimension().getOptimum(bclm).getLength().getValue(bclm);
            }
        }
        return -1;
    }

    /**
     * The inline size the FO fixes for the first box after the float edge being handled, by {@link #fixedIPDOf}
     * over the box's position chain; -1 when none is fixed or no box follows (§11.20). The box is read past an
     * auxiliary one, which the space resolver puts before a table's border-before after a space and which has no
     * position (fop/CR-031 §11's reading for the end edge; fop/CR-032 for the start edge).
     */
    int firstBoxAfterEdgeFixedIPD() {
        if (bestFloatEdgeNode == null) {
            return -1;
        }
        for (int i = bestFloatEdgeNode.position; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0 && !e.isAuxiliary()) {
                int fixed = -1;
                for (Position p = e.getPosition(); p != null; p = nextInChain(p)) {
                    fixed = Math.max(fixed, fixedIPDOf(p.getLM()));
                }
                return fixed;
            } else if (e.isForcedBreak() && i != bestFloatEdgeNode.position) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * The clear of the first block-level FO that starts after the float edge being handled: the first in the first
     * box's position chain that carries clear and is absent from the chain of the box before the edge, as
     * {@link #clearsFloatAtNextBox} reads a break inside a list (fop/CR-080).
     *
     * @return the FO's clear; {@link Constants#EN_NONE} when none starts there, or no box follows before a forced
     * break
     */
    int firstBlockAfterEdgeClear() {
        if (bestFloatEdgeNode == null) {
            return Constants.EN_NONE;
        }
        Position previous = positionOfPreviousBox(bestFloatEdgeNode.position);
        for (int i = bestFloatEdgeNode.position; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0 && !e.isAuxiliary()) {
                for (Position p = e.getPosition(); p != null; p = nextInChain(p)) {
                    LayoutManager lm = p.getLM();
                    if (lm == null || previous != null && chainHasLM(previous, lm)) {
                        continue;
                    }
                    int clear = clearOf(lm.getFObj());
                    if (clear != Constants.EN_NONE) {
                        return clear;
                    }
                }
                return Constants.EN_NONE;
            } else if (e.isForcedBreak() && i != bestFloatEdgeNode.position) {
                return Constants.EN_NONE;
            }
        }
        return Constants.EN_NONE;
    }

    /**
     * The width of the first line's first run after the float edge being handled, the least that line holds: its
     * boxes up to the first legal break, white space left out (LineLayoutManager.firstRunWidth); -1 when the first
     * box after the edge is no line, or none follows (CR-024 §13.9 item 7).
     */
    int firstRunAfterEdgeWidth() {
        if (bestFloatEdgeNode == null) {
            return -1;
        }
        for (int i = bestFloatEdgeNode.position; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0 && !e.isAuxiliary()) {
                LineLayoutManager.LineBreakPosition line = lineOf(e.getPosition());
                return line != null && line.getLM() instanceof LineLayoutManager
                        ? ((LineLayoutManager) line.getLM()).firstRunWidth(line) : -1;
            } else if (e.isForcedBreak() && i != bestFloatEdgeNode.position) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * Whether the first box after the float's start edge would cross the page's foot (fop/CR-036): a list has no
     * break before its first box, so {@link #nextBoxCrossesPageFoot} cannot take the edge before that box. The
     * edge node's total already holds the glue after the break up to the next box, an auxiliary one included, so
     * only glue past such a box, a border's or padding's, is added here (fop/CR-036 §6).
     *
     * @param listTopInPage where this list starts in the page
     */
    boolean firstBoxAfterEdgeCrossesPageFoot(int listTopInPage) {
        if (bestFloatEdgeNode == null) {
            return false;
        }
        int bottom = listTopInPage + bestFloatEdgeNode.totalWidth;
        boolean pastAuxiliaryBox = false;
        for (int i = bestFloatEdgeNode.position; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0 && !e.isAuxiliary()) {
                return bottom + e.getWidth() > getLineWidth(bestFloatEdgeNode);
            } else if (e.isBox()) {
                pastAuxiliaryBox = true;
            } else if (e.isGlue() && pastAuxiliaryBox) {
                bottom += e.getWidth();
            } else if (e.isForcedBreak() && i != bestFloatEdgeNode.position) {
                return false;
            }
        }
        return false;
    }

    private static int clearOf(FObj fo) {
        if (fo instanceof Block) {
            return ((Block) fo).getClear();
        } else if (fo instanceof Table) {
            return ((Table) fo).getClear();
        } else if (fo instanceof BlockContainer) {
            return ((BlockContainer) fo).getClear();
        } else if (fo instanceof ListBlock) {
            return ((ListBlock) fo).getClear();
        }
        return Constants.EN_NONE;
    }

    /** The position wrapped by this one, or null at the end of the chain: a TableContentPosition returns itself. */
    private static Position nextInChain(Position p) {
        Position next = p.getPosition();
        return (next == p) ? null : next;
    }

    private static boolean chainHasLM(Position position, LayoutManager lm) {
        for (Position p = position; p != null; p = nextInChain(p)) {
            if (p.getLM() == lm) {
                return true;
            }
        }
        return false;
    }

    private Position positionOfNextBox(int elementIdx) {
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                return e.getPosition();
            }
        }
        return null;
    }

    private Position positionOfNextNonAuxiliaryBox(int elementIdx) {
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && !e.isAuxiliary()) {
                return e.getPosition();
            }
        }
        return null;
    }

    private Position positionOfPreviousBox(int elementIdx) {
        for (int i = elementIdx - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                return e.getPosition();
            }
        }
        return null;
    }

    private LayoutManager nonRestartableLMOfPreviousBox(int elementIdx) {
        for (int i = elementIdx - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                return nonRestartableLM(e.getPosition());
            }
        }
        return null;
    }

    /** The outermost layout manager in a position's chain that cannot be restarted, or null. */
    private static LayoutManager nonRestartableLM(Position position) {
        for (Position p = position; p != null; p = p.getPosition()) {
            LayoutManager lm = p.getLM();
            if (lm != null && !lm.isRestartable()) {
                return lm;
            }
        }
        return null;
    }

    /** {@inheritDoc} */
    @Override
    protected boolean elementCanEndLine(KnuthElement element, int line, int difference) {
        if (handlingFloat()) {
            // While a side float is being handled, a legal break ends the algorithm as the float's start or
            // edge, which is no page break: a keep's infinite penalty (keep-together, keep-with-next; INFINITE
            // is 1000) must not stop the node loop here, or nothing is deactivated, no edge node is made, and
            // the algorithm walks on to the next unkept break, inside whatever follows (fop/CR-022 §3.5).
            return true;
        }
        if (!(element.isPenalty()) || pageProvider == null) {
            return true;
        } else {
            KnuthPenalty p = (KnuthPenalty) element;
            if (p.getPenalty() <= 0) {
                return true;
            } else {
                int context = p.getBreakClass();
                switch (context) {
                case Constants.EN_LINE:
                case Constants.EN_COLUMN:
                    return p.getPenalty() < KnuthPenalty.INFINITE;
                case Constants.EN_PAGE:
                    return p.getPenalty() < KnuthPenalty.INFINITE
                            || !pageProvider.endPage(line - 1);
                case Constants.EN_AUTO:
                    log.debug("keep is not auto but context is");
                    return true;
                default:
                    if (p.getPenalty() < KnuthPenalty.INFINITE) {
                        log.debug("Non recognized keep context:" + context);
                        return true;
                    } else {
                        return false;
                    }
                }
            }
        }
    }

    /** {@inheritDoc} */
    @Override
    protected int computeDifference(KnuthNode activeNode, KnuthElement element,
                                    int elementIndex) {
        KnuthPageNode pageNode = (KnuthPageNode) activeNode;
        if (keptFootPageStart == activeNode && elementIndex > keptFootFrom
                && totalWidth + (element.isPenalty() ? element.getWidth() : 0) > keptFootTop) {
            // hook obstacle-keep-on-page (fop/CR-100): the page ends above a kept drawing's band at its foot
            return -getLineWidth(activeNode) - 1;
        }
        if (deferredObstacle != null && elementIndex > deferredBoxIndex
                && deferredBoxWidth - pageNode.totalWidth + deferredBandHeight >= getLineWidth(activeNode)) {
            // a page that cannot hold a deferred obstacle's box below the band is too long from the box on, so
            // it breaks before the box (fop/CR-024 §11.5)
            return -getLineWidth(activeNode) - 1;
        }
        if (handlingStartOfFloat && !handlingEndOfFloat && floatStartListTop >= 0 && floatFitsAnEmptyPage
                && floatStartListBottom - pageNode.totalWidth > getLineWidth(activeNode)) {
            // hook float-offset (fop/CR-023): at an offset float's start edge, a page that cannot hold the
            // float below its anchor is too long here, so the page breaks before the anchor and the anchor
            // and its float start the next page together, as a word processor keeps them
            return -getLineWidth(activeNode) - 1;
        }
        int actualWidth = totalWidth - pageNode.totalWidth;
        int notesHere = 0;
        int footnoteSplit;
        boolean canDeferOldFN;
        actualWidth += pageNode.totalVariantsWidth;
        if (element instanceof WhitespaceManagementPenalty) {
            actualWidth += handleWhitespaceManagementPenalty(pageNode,
                    (WhitespaceManagementPenalty) element, elementIndex);
        } else if (element.isPenalty()) {
            actualWidth += element.getWidth();
        }
        if (footnotesPending) {
            // compute the total length of the footnotes not yet inserted
            int allFootnotes = totalFootnotesLength - pageNode.insertedFootnotes;
            if (allFootnotes > 0) {
                // this page contains some footnote citations
                // add the footnote separator width
                actualWidth += footnoteSeparatorLength.getOpt();
                if (actualWidth + allFootnotes <= getLineWidth(activeNode)) {
                    // there is enough space to insert all footnotes:
                    // add the whole allFootnotes length
                    actualWidth += allFootnotes;
                    notesHere = allFootnotes;
                    insertedFootnotesLength = pageNode.insertedFootnotes + allFootnotes;
                    footnoteListIndex = footnotesList.size() - 1;
                    footnoteElementIndex
                        = getFootnoteList(footnoteListIndex).size() - 1;
                } else if (((canDeferOldFN = canDeferOldFootnotes(
                             pageNode, elementIndex))
                            || newFootnotes)
                           && (footnoteSplit = getFootnoteSplit(
                               pageNode, getLineWidth(activeNode) - actualWidth,
                                canDeferOldFN)) > 0) {
                    // it is allowed to break or even defer footnotes if either:
                    //  - there are new footnotes in the last piece of content, and
                    //    there is space to add at least a piece of the first one
                    //  - or the previous page break deferred some footnote lines, and
                    //    this is the first feasible break; in this case it is allowed
                    //    to break and defer, if necessary, old and new footnotes
                    actualWidth += footnoteSplit;
                    notesHere = footnoteSplit;
                    insertedFootnotesLength = pageNode.insertedFootnotes + footnoteSplit;
                    // footnoteListIndex has been set in getFootnoteSplit()
                    // footnoteElementIndex has been set in getFootnoteSplit()
                } else {
                    // there is no space to add the smallest piece of footnote,
                    // or we are trying to add a piece of content with no footnotes and
                    // it does not fit in the page, because of previous footnote bodies
                    // that cannot be broken:
                    // add the whole allFootnotes length, so this breakpoint will be discarded
                    actualWidth += allFootnotes;
                    insertedFootnotesLength = pageNode.insertedFootnotes + allFootnotes;
                    footnoteListIndex = footnotesList.size() - 1;
                    footnoteElementIndex
                        = getFootnoteList(footnoteListIndex).size() - 1;
                }
            } else {
                // all footnotes have already been placed on previous pages
            }
        } else {
            // there are no footnotes
        }
        if (pageNode.position == 0 && floatPageFootnotes > 0 && footnoteSeparatorLength != null
                && !(footnotesPending && totalFootnotesLength - pageNode.insertedFootnotes > 0)) {
            // the float's page has footnotes, counted in the width this list starts with; their separator is
            // counted here, where Apache counted it only for footnotes still to be placed, so none of the float's
            // page was (fop/CR-041: corpus 2451's page 14, 13.4pt; Enterprise CR-001 §6.6 item 67)
            actualWidth += footnoteSeparatorLength.getOpt();
        }
        if ((notesHere > 0 || pageNode.position == 0 && floatPageFootnotes > 0) && footnoteLineLeading()) {
            // Word mode from compatibility mode 15: above a footnote area Word counts the page's last line whole, the
            // leading below its text too. Word mode keeps that leading behind the break, a LeadingGlue, so that it
            // drops at a page's foot as Word drops it there (fop/CR-031); a page placing footnotes counts it where
            // docx4j marks the document (fop/CR-078, Enterprise CR-001 §6.6 item 111: Word's rounds gold-f4 and
            // gold-w18, mode 15 whole, modes 11 and 14 by the text; corpus ndb 689072d58f)
            actualWidth += leadingAfterBreak(elementIndex);
        }
        int diff = getLineWidth(activeNode) - actualWidth;
        if (autoHeight && diff < 0) {
            //getLineWidth() for auto-height parts return 0 so the diff will be negative
            return 0; //...but we don't want to shrink in this case. Stick to optimum.
        } else {
            return diff;
        }
    }

    /** Whether docx4j wrote {@code docx4j:footnote-line-leading="true"} on fo:root, read once (fop/CR-078). */
    private Boolean footnoteLineLeading;

    private boolean footnoteLineLeading() {
        if (footnoteLineLeading == null) {
            FONode root = topLevelLM == null ? null : topLevelLM.getFObj();
            while (root != null && root.getParent() != null) {
                root = root.getParent();
            }
            footnoteLineLeading = root instanceof FObj && "true".equals(WordLineLayoutManager.foreignAttribute(
                    (FObj) root, WordLayoutElementMapping.FOOTNOTE_LINE_LEADING));
        }
        return footnoteLineLeading;
    }

    /**
     * @param breakIndex the index of a break
     * @return the width of Word mode's leading right after the break, the leading below the text of the line before
     *         it, or 0 (fop/CR-078)
     */
    private int leadingAfterBreak(int breakIndex) {
        if (breakIndex + 1 < par.size()) {
            KnuthElement next = getElement(breakIndex + 1);
            if (next instanceof LeadingGlue) {
                return next.getWidth();
            }
        }
        return 0;
    }

    /**
     * Evaluates the variants corresponding to the given penalty until one that
     * leads to an acceptable adjustment ratio is found. That variant will
     * be added to the list of pending variants in the given active node.
     */
    private int handleWhitespaceManagementPenalty(KnuthPageNode activeNode,
            WhitespaceManagementPenalty penalty, int elementIndex) {
        for (Variant var : penalty.getVariants()) {
            int difference = computeDifference(activeNode, var.getPenalty(), elementIndex);
            double r = computeAdjustmentRatio(activeNode, difference);
            if (r >= -1.0) {
                activeNode.addVariant(var);
                return var.width;
            }
        }
        return 0;
    }

    /**
     * Checks whether footnotes from preceding pages may be deferred to the page after
     * the given element.
     * @param node active node for the preceding page break
     * @param contentElementIndex index of the Knuth element considered for the
     * current page break
     * @return  true if footnotes can be deferred
     */
    private boolean canDeferOldFootnotes(KnuthPageNode node, int contentElementIndex) {
        return (noBreakBetween(node.position, contentElementIndex)
                && deferredFootnotes(node.footnoteListIndex,
                        node.footnoteElementIndex, node.insertedFootnotes));
    }

    /**
     * Returns true if there may be no breakpoint between the two given elements.
     * @param prevBreakIndex index of the element from the currently considered active
     * node
     * @param breakIndex index of the currently considered breakpoint
     * @return true if no element between the two can be a breakpoint
     */
    private boolean noBreakBetween(int prevBreakIndex, int breakIndex) {
        // this method stores the parameters and the return value from previous calls
        // in order to avoid scanning the element list unnecessarily:
        //  - if there is no break between element #i and element #j
        //    there will not be a break between #(i+h) and #j too
        //  - if there is a break between element #i and element #j
        //    there will be a break between #(i-h) and #(j+k) too
        if (storedPrevBreakIndex != -1
            && ((prevBreakIndex >= storedPrevBreakIndex
                 && breakIndex == storedBreakIndex
                 && storedValue)
                || (prevBreakIndex <= storedPrevBreakIndex
                    && breakIndex >= storedBreakIndex
                    && !storedValue))) {
            // use the stored value, do nothing
        } else {
            // compute the new value
            int index;
            // ignore suppressed elements
            for (index = prevBreakIndex + 1;
                    !par.getElement(index).isBox();
                    index++) {
                //nop
            }
            // find the next break
            for (;
                 index < breakIndex;
                 index++) {
                if (par.getElement(index).isGlue() && par.getElement(index - 1).isBox()
                    || par.getElement(index).isPenalty()
                       && ((KnuthElement) par
                           .getElement(index)).getPenalty() < KnuthElement.INFINITE) {
                    // break found
                    break;
                }
            }
            // update stored parameters and value
            storedPrevBreakIndex = prevBreakIndex;
            storedBreakIndex = breakIndex;
            storedValue = (index == breakIndex);
        }
        return storedValue;
    }

    /**
     * Returns true if their are (pieces of) footnotes to be typeset on the current page.
     * @param listIndex index of the last inserted footnote for the currently considered
     * active node
     * @param elementIndex index of the last element of the last inserted footnote
     * @param length total length of all footnotes inserted so far
     */
    private boolean deferredFootnotes(int listIndex, int elementIndex, int length) {
        return ((newFootnotes
                 && firstNewFootnoteIndex != 0
                 && (listIndex < firstNewFootnoteIndex - 1
                     || elementIndex < getFootnoteList(listIndex).size() - 1))
                || length < totalFootnotesLength);
    }

    /**
     * Tries to split the flow of footnotes to put one part on the current page.
     * @param activeNode currently considered previous page break
     * @param availableLength available space for footnotes
     * @param canDeferOldFootnotes
     * @return ...
     */
    private int getFootnoteSplit(KnuthPageNode activeNode, int availableLength,
                boolean canDeferOldFootnotes) {
        return getFootnoteSplit(activeNode.footnoteListIndex,
                                activeNode.footnoteElementIndex,
                                activeNode.insertedFootnotes,
                                availableLength, canDeferOldFootnotes);
    }

    /**
     * Tries to split the flow of footnotes to put one part on the current page.
     * @param prevListIndex index of the last footnote on the previous page
     * @param prevElementIndex index of the last element of the last footnote
     * @param prevLength total length of footnotes inserted so far
     * @param availableLength available space for footnotes on this page
     * @param canDeferOldFootnotes
     * @return ...
     */
    private int getFootnoteSplit(int prevListIndex, int prevElementIndex, int prevLength,
                                 int availableLength, boolean canDeferOldFootnotes) {
        if (availableLength <= 0) {
            return 0;
        } else {
            // the split should contain a piece of the last footnote
            // together with all previous, not yet inserted footnotes;
            // but if this is not possible, try adding as much content as possible
            int splitLength = 0;
            ListIterator<KnuthElement> noteListIterator;
            KnuthElement element;
            boolean somethingAdded = false;

            // prevListIndex and prevElementIndex points to the last footnote element
            // already placed in a page: advance to the next element
            int listIndex = prevListIndex;
            int elementIndex = prevElementIndex;
            if (elementIndex == getFootnoteList(listIndex).size() - 1) {
                listIndex++;
                elementIndex = 0;
            } else {
                elementIndex++;
            }

            // try adding whole notes
            if (footnotesList.size() - 1 > listIndex) {
                // add the previous footnotes: these cannot be broken or deferred
                if (!canDeferOldFootnotes && newFootnotes && firstNewFootnoteIndex > 0) {
                    splitLength = lengthList.get(firstNewFootnoteIndex - 1) - prevLength;
                    listIndex = firstNewFootnoteIndex;
                    elementIndex = 0;
                }
                // try adding the new footnotes
                while (lengthList.get(listIndex) - prevLength
                       <= availableLength) {
                    splitLength = lengthList.get(listIndex) - prevLength;
                    somethingAdded = true;
                    listIndex++;
                    elementIndex = 0;
                }
                // as this method is called only if it is not possible to insert
                // all footnotes, at this point listIndex and elementIndex points to
                // an existing element, the next one we will try to insert
            }

            // try adding a split of the next note
            noteListIterator = getFootnoteList(listIndex).listIterator(elementIndex);

            int prevSplitLength = 0;
            int prevIndex = -1;
            int index = -1;

            while (splitLength <= availableLength) {
                if (somethingAdded) {
                    prevSplitLength = splitLength;
                    prevIndex = index;
                }
                // get a sub-sequence from the note element list
                boolean boxPreceding = false;
                while (noteListIterator.hasNext()) {
                    // as this method is called only if it is not possible to insert
                    // all footnotes, and we have already tried (and failed) to insert
                    // this whole footnote, the while loop will never reach the end
                    // of the note sequence
                    element = noteListIterator.next();
                    if (element.isBox()) {
                        // element is a box
                        splitLength += element.getWidth();
                        boxPreceding = true;
                        if (splitLength > prevSplitLength) {
                            // and it is non-empty
                            somethingAdded = true;
                        }
                    } else if (element.isGlue()) {
                        // element is a glue
                        if (boxPreceding) {
                            // end of the sub-sequence
                            index = noteListIterator.previousIndex();
                            break;
                        }
                        boxPreceding = false;
                        splitLength += element.getWidth();
                    } else {
                        // element is a penalty
                        if (element.getPenalty() < KnuthElement.INFINITE) {
                            // end of the sub-sequence
                            index = noteListIterator.previousIndex();
                            break;
                        }
                        boxPreceding = false;
                    }
                }
            }

            // if prevSplitLength is 0, this means that the available length isn't enough
            // to insert even the smallest split of the last footnote, so we cannot end a
            // page here
            // if prevSplitLength is > 0 we can insert some footnote content in this page
            // and insert the remaining in the following one
            if (!somethingAdded) {
                // there was not enough space to add a piece of the first new footnote
                // this is not a good break
                prevSplitLength = 0;
            } else if (prevSplitLength > 0) {
                // prevIndex is -1 if we have added only some whole footnotes
                footnoteListIndex = (prevIndex != -1) ? listIndex : listIndex - 1;
                footnoteElementIndex = (prevIndex != -1)
                    ? prevIndex
                    : getFootnoteList(footnoteListIndex).size() - 1;
            }
            return prevSplitLength;
        }
    }

    /** {@inheritDoc} */
    @Override
    protected double computeAdjustmentRatio(KnuthNode activeNode, int difference) {
        // compute the adjustment ratio
        if (difference > 0) {
            int maxAdjustment = totalStretch - activeNode.totalStretch;
            // add the footnote separator stretch if some footnote content will be added
            if (((KnuthPageNode) activeNode).insertedFootnotes < totalFootnotesLength) {
                maxAdjustment += footnoteSeparatorLength.getStretch();
            }
            if (maxAdjustment > 0) {
                return (double) difference / maxAdjustment;
            } else {
                return INFINITE_RATIO;
            }
        } else if (difference < 0) {
            int maxAdjustment = totalShrink - activeNode.totalShrink;
            // add the footnote separator shrink if some footnote content will be added
            if (((KnuthPageNode) activeNode).insertedFootnotes < totalFootnotesLength) {
                maxAdjustment += footnoteSeparatorLength.getShrink();
            }
            if (maxAdjustment > 0) {
                return (double) difference / maxAdjustment;
            } else {
                return -INFINITE_RATIO;
            }
        } else {
            return 0;
        }
    }

    /** {@inheritDoc} */
    @Override
    protected double computeDemerits(KnuthNode activeNode, KnuthElement element,
                                    int fitnessClass, double r) {
        double demerits = 0;
        // compute demerits
        double f = Math.abs(r);
        f = 1 + 100 * f * f * f;
        if (element.isPenalty()) {
            double penalty = element.getPenalty();
            if (penalty >= 0) {
                f += penalty;
                demerits = f * f;
            } else if (!element.isForcedBreak()) {
                demerits = f * f - penalty * penalty;
            } else {
                demerits = f * f;
            }
        } else {
            demerits = f * f;
        }

        if (element.isPenalty() && ((KnuthPenalty) element).isPenaltyFlagged()
            && getElement(activeNode.position).isPenalty()
            && ((KnuthPenalty) getElement(activeNode.position)).isPenaltyFlagged()) {
            // add demerit for consecutive breaks at flagged penalties
            demerits += repeatedFlaggedDemerit;
        }
        if (Math.abs(fitnessClass - activeNode.fitness) > 1) {
            // add demerit for consecutive breaks
            // with very different fitness classes
            demerits += incompatibleFitnessDemerit;
        }

        if (footnotesPending) {
            if (footnoteListIndex < footnotesList.size() - 1) {
                // add demerits for the deferred footnotes
                demerits += (footnotesList.size() - 1 - footnoteListIndex)
                                * deferredFootnoteDemerits;
            }
            if (footnoteListIndex < footnotesList.size()) {
                if (footnoteElementIndex
                        < getFootnoteList(footnoteListIndex).size() - 1) {
                    // add demerits for the footnote split between pages
                    demerits += splitFootnoteDemerits;
                }
            } else {
                //TODO Why can this happen in the first place? Does anybody know? See #44160
            }
        }
        demerits += activeNode.totalDemerits;
        return demerits;
    }

    /** {@inheritDoc} */
    @Override
    protected void finish() {
        for (int i = startLine; i < endLine; i++) {
            // @SuppressFBWarnings("BC_UNCONFIRMED_CAST_OF_RETURN_VALUE")
            for (KnuthPageNode node = (KnuthPageNode) getNode(i);
                 node != null;
                 node = (KnuthPageNode) node.next) {
                if (node.insertedFootnotes < totalFootnotesLength) {
                    // layout remaining footnote bodies
                    createOwnedFootnotePages(node);
                }
            }
        }
    }

    /**
     * Hook page-master-by-content (fop/CR-017): creates the pages holding only footnote bodies, which take the
     * owner of the page before them, not the part in force at the end of the list.
     */
    private void createOwnedFootnotePages(KnuthPageNode lastNode) {
        if (pageProvider != null && pageProvider.getOwnership().isActive()
                && lastNode.previous instanceof KnuthPageNode) {
            lastNode.pageOwner = ((KnuthPageNode) lastNode.previous).pageOwner;
            lastNode.opensOwner = false;
        }
        creatingFootnotePages = true;
        try {
            createFootnotePages(lastNode);
        } finally {
            creatingFootnotePages = false;
        }
    }

    private void createFootnotePages(KnuthPageNode lastNode) {

        insertedFootnotesLength = lastNode.insertedFootnotes;
        footnoteListIndex = lastNode.footnoteListIndex;
        footnoteElementIndex = lastNode.footnoteElementIndex;
        int availableBPD = getLineWidth(lastNode);
        int split = 0;
        KnuthPageNode prevNode = lastNode;

        // create pages containing the remaining footnote bodies
        while (insertedFootnotesLength < totalFootnotesLength) {
            if (totalFootnotesLength - insertedFootnotesLength <= availableBPD) {
                // All the remaining footnotes fit
                insertedFootnotesLength = totalFootnotesLength;
                footnoteListIndex = lengthList.size() - 1;
                footnoteElementIndex = getFootnoteList(footnoteListIndex).size() - 1;
            } else if ((split = getFootnoteSplit(
                        footnoteListIndex, footnoteElementIndex,
                         insertedFootnotesLength, availableBPD, true)) > 0) {
                // add a piece of a footnote
                availableBPD -= split;
                insertedFootnotesLength += split;
                // footnoteListIndex has already been set in getFootnoteSplit()
                // footnoteElementIndex has already been set in getFootnoteSplit()
            } else {
                // cannot add any content: create a new node and start again
                // @SuppressFBWarnings("BC_UNCONFIRMED_CAST_OF_RETURN_VALUE")
                KnuthPageNode node = (KnuthPageNode)
                                     createNode(lastNode.position, prevNode.line + 1, 1,
                                                insertedFootnotesLength - prevNode.insertedFootnotes,
                                                0, 0,
                                                0, 0, 0,
                                                0, 0, prevNode);
                addNode(node.line, node);
                removeNode(prevNode.line, prevNode);

                prevNode = node;
                availableBPD = getLineWidth(node);
            }
        }
        // create the last node
        // @SuppressFBWarnings("BC_UNCONFIRMED_CAST_OF_RETURN_VALUE")
        KnuthPageNode node = (KnuthPageNode)
                             createNode(lastNode.position, prevNode.line + 1, 1,
                                        totalFootnotesLength - prevNode.insertedFootnotes, 0, 0,
                                        0, 0, 0,
                                        0, 0, prevNode);
        addNode(node.line, node);
        removeNode(prevNode.line, prevNode);
    }

    /**
     * @return a list of {@link PageBreakPosition} elements
     *          corresponding to the computed page- and column-breaks
     */
    public LinkedList<PageBreakPosition> getPageBreaks() {
        return pageBreaks;
    }

    /**
     * Insert the given {@link PageBreakPosition} as the first
     * element in the list of page-breaks
     *
     * @param pageBreak the position to insert
     */
    public void insertPageBreakAsFirst(PageBreakPosition pageBreak) {
        if (pageBreaks == null) {
            pageBreaks = new LinkedList<PageBreakPosition>();
        }
        pageBreaks.addFirst(pageBreak);
    }

    /**
     * Removes all page breaks from the result list. This is used by block-containers and
     * static-content when it is only desired to know where there is an overflow but later the
     * whole content should be painted as one part.
     */
    public void removeAllPageBreaks() {
        if (pageBreaks == null || pageBreaks.isEmpty()) {
            return;
        }
        pageBreaks.subList(0, pageBreaks.size() - 1).clear();
    }

    /** {@inheritDoc} */
    @Override
    public void updateData1(int total, double demerits) {
    }

    /** {@inheritDoc} */
    @Override
    public void updateData2(KnuthNode bestActiveNode,
                            KnuthSequence sequence,
                            int total) {
        //int difference = (bestActiveNode.line < total)
        //      ? bestActiveNode.difference : bestActiveNode.difference + fillerMinWidth;
        // Check if the given node has an attached variant of a dynamic content
        KnuthPageNode pageNode = (KnuthPageNode) bestActiveNode;
        KnuthPageNode previousPageNode = ((KnuthPageNode) pageNode.previous);
        for (Variant var : previousPageNode.pendingVariants) {
            WhitespaceManagementPenalty penalty = var.getWhitespaceManagementPenalty();
            // A WMPenalty should not be activated more than once. The reason is simply
            // because a dynamic content cannot occupy multiple pages at the same time.
            if (!penalty.hasActiveVariant()) {
                penalty.setActiveVariant(var);
            }
        }
        int difference = bestActiveNode.difference;
        if (difference + bestActiveNode.availableShrink < 0) {
            if (!autoHeight) {
                if (layoutListener != null) {
                    layoutListener.notifyOverflow(bestActiveNode.line - 1, -difference, getFObj());
                }
            }
        }
        boolean isNonLastPage = (bestActiveNode.line < total);
        int blockAlignment = isNonLastPage ? alignment : alignmentLast;
        // it is always allowed to adjust space, so the ratio must be set regardless of
        // the value of the property display-align; the ratio must be <= 1
        double ratio = bestActiveNode.adjustRatio;
        if (ratio < 0) {
            // page break with a negative difference:
            // spaces always have enough shrink
            difference = 0;
        } else if (ratio <= 1 && isNonLastPage) {
            // not-last page break with a positive difference smaller than the available stretch:
            // spaces can stretch to fill the whole difference
            difference = 0;
        } else if (ratio > 1) {
            // not-last page with a positive difference greater than the available stretch
            // spaces can stretch to fill the difference only partially
            ratio = 1;
            difference -= bestActiveNode.availableStretch;
        } else {
            // last page with a positive difference:
            // spaces do not need to stretch
            if (blockAlignment != Constants.EN_JUSTIFY) {
                ratio = 0;
            } else {
                //Stretch as much as possible on last page
                difference = 0;
            }
        }

        // add nodes at the beginning of the list, as they are found
        // backwards, from the last one to the first one
        if (log.isDebugEnabled()) {
            log.debug("BBA> difference=" + difference + " ratio=" + ratio
                    + " position=" + bestActiveNode.position);
        }
        if (handlingFloat() && floatPosition == null) {
            floatPosition = new FloatPosition(this.topLevelLM, bestActiveNode.position, ratio, difference);
        } else {
            boolean useRelayedFootnotes = relayingFootnotes && bestActiveNode.previous.position == 0;
            // compute the indexes of the first footnote list and the first element in that list
            int firstListIndex = (useRelayedFootnotes) ? previousFootnoteListIndex
                    : ((KnuthPageNode) bestActiveNode.previous).footnoteListIndex;
            int firstElementIndex = (useRelayedFootnotes) ? previousFootnoteElementIndex
                    : ((KnuthPageNode) bestActiveNode.previous).footnoteElementIndex;
            if (useRelayedFootnotes) {
                previousFootnoteListIndex = -2;
                previousFootnoteElementIndex = -2;
                relayingFootnotes = false;
            }
            // a restart that removed every note list leaves the list empty, not null: there is no list to advance
            // past (corpus b1356d9c76, docx4j CR-089 round 4's AD; fop/CR-061)
            if (footnotesList != null && firstListIndex < footnotesList.size()
                    && firstElementIndex == getFootnoteList(firstListIndex).size() - 1) {
                // advance to the next list
                firstListIndex++;
                firstElementIndex = 0;
            } else {
                firstElementIndex++;
            }
            PageBreakPosition pbp = new PageBreakPosition(this.topLevelLM, bestActiveNode.position,
                    firstListIndex, firstElementIndex, ((KnuthPageNode) bestActiveNode).footnoteListIndex,
                    ((KnuthPageNode) bestActiveNode).footnoteElementIndex, ratio, difference);
            // hook page-master-by-content: the owner of the part ending here, from the node that started it
            pbp.pageOwner = previousPageNode.pageOwner;
            pbp.opensOwner = previousPageNode.opensOwner;
            insertPageBreakAsFirst(pbp);
        }
    }

    /** {@inheritDoc} */
    @Override
    protected int filterActiveNodes() {
        // leave only the active node with fewest total demerits
        KnuthNode bestActiveNode = null;
        for (int i = startLine; i < endLine; i++) {
            for (KnuthNode node = getNode(i); node != null; node = node.next) {
                if (favorSinglePart
                        && node.line > 1
                        && bestActiveNode != null
                        && Math.abs(bestActiveNode.difference) < bestActiveNode.availableShrink) {
                    //favor current best node, so just skip the current node because it would
                    //result in more than one part
                } else {
                    bestActiveNode = compareNodes(bestActiveNode, node);
                }
                if (node != bestActiveNode) {
                    removeNode(i, node);
                }
            }
        }
        assert (bestActiveNode != null);
        return bestActiveNode.line;
    }

    /**
     * Obtain the element-list corresponding to the footnote at the given index.
     *
     * @param index the index in the list of footnotes
     * @return  the element-list
     */
    protected final List<KnuthElement> getFootnoteList(int index) {
        return footnotesList.get(index);
    }

    /** @return the associated top-level formatting object. */
    public FObj getFObj() {
        return topLevelLM.getFObj();
    }

    /**
     * The height of the part starting at a node: of its page under the part of the page-sequence owning
     * it where there is one (hook page-master-by-content), else as {@link #getLineWidth(int)}.
     * @param node the node the part starts at
     * @return the available height
     */
    protected int getLineWidth(KnuthNode node) {
        if (pageProvider != null && node instanceof KnuthPageNode && ((KnuthPageNode) node).pageOwner != null) {
            KnuthPageNode pageNode = (KnuthPageNode) node;
            return capped(node.line, pageProvider.getAvailableBPD(node.line, pageNode.pageOwner,
                    pageNode.opensOwner));
        }
        return getLineWidth(node.line);
    }

    /** {@inheritDoc} */
    @Override
    protected int getLineWidth(int line) {
        int bpd;
        if (pageProvider != null) {
            bpd = capped(line, pageProvider.getAvailableBPD(line));
        } else {
            bpd = super.getLineWidth(line);
        }
        if (log.isTraceEnabled()) {
            log.trace("getLineWidth(" + line + ") -> " + bpd);
        }
        return bpd;
    }

    /**
     * Hook column-widths (fop/CR-026 phase B): holds the parts to a height, so that columns of unequal width
     * are balanced before a span="all" block: each column takes what fits under the cap and the last column of
     * the page the remainder. Nothing changes with a cap of 0.
     * @param cap the height in millipoints, 0 for none
     * @param lastColumn whether the page's last column is held to it too (a trial), or takes the page's height
     */
    public void setBalancingCap(int cap, boolean lastColumn) {
        this.balancingCap = cap;
        this.capLastColumn = lastColumn;
    }

    private int capped(int line, int bpd) {
        if (balancingCap > 0 && (capLastColumn || pageProvider == null || !pageProvider.endPage(line))) {
            return Math.min(bpd, balancingCap);
        }
        return bpd;
    }

    /**
     * Interface to notify about layout events during page breaking.
     */
    public interface PageBreakingLayoutListener {

        /**
         * Issued when an overflow is detected
         * @param part the number of the part (page) this happens on
         * @param amount the amount by which the area overflows (in mpt)
         * @param obj the root FO object where this happens
         */
        void notifyOverflow(int part, int amount, FObj obj);

    }

    @Override
    protected KnuthNode recoverFromOverflow() {
        if (compareIPDs(getLastTooLong().line - 1) != 0) {
            /**
             * If the IPD of the next page changes, disable the recovery mechanism as the
             * inline content has to be re-laid out according to the new IPD anyway.
             */
            return getLastTooLong();
        } else {
            return super.recoverFromOverflow();
        }
    }

    /** {@inheritDoc} */
    @Override
    protected int getIPDdifference() {
        return ipdDifference;
    }

    /** {@inheritDoc} */
    @Override
    protected int handleIpdChange() {
        log.trace("Best node for ipd change:" + bestNodeForIPDChange);
        // TODO finish()
        /*
         * The third parameter is used to determine if this is the last page, so
         * if the content must be vertically justified or not. If we are here
         * this means that there is further content and the next page has a
         * different ipd. So tweak the parameter to fall into the non-last-page
         * case.
         */
        calculateBreakPoints(bestNodeForIPDChange, par, bestNodeForIPDChange.line + 1);
        activeLines = null;
        return bestNodeForIPDChange.line;
    }

    /**
     * Add a node at the end of the given line's existing active nodes.
     * If this is the first node in the line, adjust endLine accordingly.
     * @param line number of the line ending at the node's corresponding breakpoint
     * @param node the active node to add
     */
    @Override
    protected void addNode(int line, KnuthNode node) {
        if (node.position < par.size() - 1 && line > 0
                && (ipdDifference = compareIPDs(line - 1)) != 0) {
            log.trace("IPD changes at page " + line);
            if (bestNodeForIPDChange == null
                    || node.totalDemerits < bestNodeForIPDChange.totalDemerits) {
                bestNodeForIPDChange = node;
            }
        } else {
            if (node.position == par.size() - 1) {
                /*
                 * The whole sequence could actually fit on the last page before
                 * the IPD change. No need to do any special handling.
                 */
                ipdDifference = 0;
            } else if (line > 0 /*&& (bestNodeForLastPage == null
                     || node.totalDemerits < bestNodeForLastPage.totalDemerits)*/) {
                bestNodeForLastPage = node;
            }
            super.addNode(line, node);
        }
    }

    KnuthNode getBestNodeBeforeIPDChange() {
        return bestNodeForIPDChange;
    }

    private int compareIPDs(int line) {
        if (pageProvider == null) {
            return 0;
        }
        return pageProvider.compareIPDs(line);
    }

    KnuthNode getBestNodeForLastPage() {
        return bestNodeForLastPage;
    }

    protected boolean handlingFloat() {
        return (handlingStartOfFloat || handlingEndOfFloat);
    }

    protected void createForcedNodes(KnuthNode node, int line, int elementIdx, int difference, double r,
            double demerits, int fitnessClass, int availableShrink, int availableStretch, int newWidth,
            int newStretch, int newShrink) {
        if (pendingFloatTop >= 0 && !handlingFloat() && r <= -1 && !insideNonRestartable(elementIdx)) {
            // the page ends before an offset float's top: the float starts here, at the page's end (fop/CR-023)
            startPendingFloat();
        }
        if (handlingFloat() && r <= -1 && pageCannotHoldFloat(node)) {
            // hook float-offset (fop/CR-023): a page that cannot hold the float below its anchor is no start for
            // it; the node is too long as usual, and with no edge the algorithm restarts from the last too-short
            // break, the one before the anchor, where the anchor is handled again on the next page
            if (splitFloat != null && (bestFloatEdgeNode == null || splitEdge)
                    && splitFloat.splitIndexFor(getLineWidth(node) - (floatStartListTop - node.totalWidth)) >= 0) {
                // hook float-table-split (fop/CR-034): a table of which at least one row fits below its top on
                // this page is split instead. The float's start edge is the last legal break before the anchor,
                // or the page's start when the anchor opens the page: the part up to it is this page's content,
                // the table's first part is drawn below it with nothing beside, and the anchor's block is read
                // again on the page where the table ends (PageBreaker.addAreasForFloats, handleFloatLayout)
                boolean breakBefore = preAnchorBreakIdx > node.position;
                if (bestFloatEdgeNode == null || demerits <= bestFloatEdgeNode.totalDemerits) {
                    bestFloatEdgeNode = createNode(breakBefore ? preAnchorBreakIdx : node.position, node.line + 1,
                            fitnessClass, breakBefore ? preAnchorBreakWidth : node.totalWidth, 0, 0, 0, 0, 0, 0,
                            demerits, node);
                    splitEdge = true;
                    splitAnchorTopInPage = Math.max(0, floatAnchorListTop - node.totalWidth);
                }
            }
            if (!splitEdge && anchorBlockEdgeIdx > node.position
                    && (getLastTooShort() == null || getLastTooShort().position <= node.position)) {
                // fop/CR-072: the float moves to the next page with its anchor, which needs a break before the
                // anchor's block to restart from; behind a keep there was none after the page's start, the restart
                // came back to this page each time, and the float was never drawn. The keep gives way: the break
                // right before the anchor's block is the one to restart from, as a too-short page
                setLastTooShort(createNode(anchorBlockEdgeIdx, node.line + 1, fitnessClass, anchorBlockEdgeWidth,
                        anchorBlockEdgeStretch, anchorBlockEdgeShrink, 1, 0, 0, 0, demerits, node));
            }
            super.createForcedNodes(node, line, elementIdx, difference, r, demerits, fitnessClass, availableShrink,
                    availableStretch, newWidth, newStretch, newShrink);
            return;
        }
        if (handlingFloat()) {
            noteFloatTargetTop(node);
            if (bestFloatEdgeNode == null || demerits <= bestFloatEdgeNode.totalDemerits) {
                bestFloatEdgeNode = createNode(elementIdx, line + 1, fitnessClass, newWidth, newStretch,
                        newShrink, r, availableShrink, availableStretch, difference, demerits, node);
            }
        } else {
            super.createForcedNodes(node, line, elementIdx, difference, r, demerits, fitnessClass,
                    availableShrink, availableStretch, newWidth, newStretch, newShrink);
        }
    }

    protected int handleFloat() {
        calculateBreakPoints(bestFloatEdgeNode, par, bestFloatEdgeNode.line);
        activeLines = null;
        return bestFloatEdgeNode.line - 1;
    }

    /**
     * The text bottom of the first line after the float edge being handled, below where that line is laid: its
     * space-before plus its line height, as the lines are read against a band's top (§11.3), or the box's own
     * height for a box that is no line, with the border and padding its block closes with where it is the block's
     * last line (§11.21); 0 when no box follows the edge (hook obstacles-in-the-line, CR-024 §11.18).
     */
    int firstLineTextBottomAfterEdge() {
        if (bestFloatEdgeNode == null) {
            return 0;
        }
        for (int i = bestFloatEdgeNode.position; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                return textBottomOfBox(i);
            } else if (e.isForcedBreak() && i != bestFloatEdgeNode.position) {
                return 0;
            }
        }
        return 0;
    }

    protected KnuthNode getBestFloatEdgeNode() {
        return bestFloatEdgeNode;
    }

    protected FloatPosition getFloatPosition() {
        return floatPosition;
    }

    protected int getFloatHeight() {
        return floatHeight;
    }

    /** {@inheritDoc} */
    @Override
    protected boolean floatEdgeFound() {
        return bestFloatEdgeNode != null;
    }

    /** Whether the page starting at the node cannot hold an offset float below its anchor (fop/CR-023). */
    private boolean pageCannotHoldFloat(KnuthNode pageStart) {
        // the page's own height (a first page's master may differ; hook page-master-by-content), not the nominal
        return handlingStartOfFloat && !handlingEndOfFloat && floatStartListTop >= 0 && floatFitsAnEmptyPage
                && floatStartListBottom - pageStart.totalWidth > getLineWidth(pageStart);
    }

    /** fop/CR-023: the largest fox:float-offset of the floats anchored in a box. */
    private static int floatOffsetOf(KnuthBlockBox box) {
        int offset = 0;
        for (FloatContentLayoutManager fclm : box.getFloatContentLMs()) {
            offset = Math.max(offset, fclm.getFloatOffset());
        }
        return offset;
    }

    /**
     * The foot of the first line after a holder box, in the list's coordinates: the holder's place, the glue and boxes
     * after it, and the first box with content (fop/CR-102).
     */
    private int firstLineFoot(KnuthBox box) {
        int y = totalWidth;
        for (int i = par.indexOf(box) + 1; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                y += e.getWidth();
                if (e.getWidth() > 0) {
                    return y;
                }
            } else if (e.isGlue()) {
                y += e.getWidth();
            }
        }
        return y;
    }

    /** The width of the first box with content after a box: the anchor's first line, for the anchor box (CR-023). */
    private int nextContentBoxWidth(KnuthBox box) {
        for (int i = par.indexOf(box) + 1; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                return e.getWidth();
            }
        }
        return 0;
    }

    /** @return the height of the first line of the anchor of the float whose start edge was just taken (fop/CR-023) */
    protected int getFloatAnchorLineHeight() {
        return floatAnchorLineHeight;
    }

    /** The lowest foot of the floats anchored in a box, below the anchor block's top: offset plus height (CR-023). */
    private static int floatBottomOf(KnuthBlockBox box) {
        int bottom = 0;
        for (FloatContentLayoutManager fclm : box.getFloatContentLMs()) {
            bottom = Math.max(bottom, fclm.getFloatOffset() + fclm.remainingContentHeight());
        }
        return bottom;
    }

    /**
     * The float of an anchor box whose table may be split across pages (hook float-table-split, fop/CR-034): the
     * box carries one float, its content a table with a break to take, and the anchor lies in no table itself.
     * Two floats on one anchor, a picture, a text box, keep fop/CR-033's move.
     */
    private FloatContentLayoutManager splittableFloatOf(KnuthBlockBox box, int boxIdx) {
        List<FloatContentLayoutManager> fclms = box.getFloatContentLMs();
        if (fclms.size() != 1 || !fclms.get(0).contentSplittable() || boxIdx < 0
                || insideNonRestartable(boxIdx)) {
            return null;
        }
        return fclms.get(0);
    }

    /**
     * The flow's child to read again from its start after a split edge (fop/CR-034): the one the anchor's first
     * line lies in, provided no box with content before the anchor in this list belongs to it as well, since that
     * content would be laid out twice. An anchor paragraph that is the flow's child itself, or the first content
     * of one, qualifies; null otherwise, and the float moves whole.
     */
    private LayoutManager splitRestartLM(int anchorIdx) {
        LayoutManager top = anchorFlowChild(anchorIdx);
        if (top == null) {
            return null;
        }
        for (int i = anchorIdx - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                return flowChildOf(e.getPosition()) == top ? null : top;
            }
        }
        return top;
    }

    /**
     * The flow's child the anchor box lies in (fop/CR-072): from the box's own position, else from the first box with
     * content after it. The first content box alone was another block's where the anchor's paragraph holds nothing
     * but the float: the split read that block again after the table's first part, never met the anchor box again,
     * and the table's later parts were never drawn (Enterprise CR-001 §6.6 item 105's B).
     */
    private LayoutManager anchorFlowChild(int anchorIdx) {
        LayoutManager top = anchorIdx >= 0 && anchorIdx < par.size()
                ? flowChildOf(getElement(anchorIdx).getPosition()) : null;
        return top != null ? top : flowChildOf(positionOfNextContentBox(anchorIdx));
    }

    /**
     * Notes the break right before the anchor's block, and the totals there, where the anchor box opens that block
     * and content of another lies before it in this list (fop/CR-072): the first glue or penalty after that content,
     * whatever its penalty. -1 otherwise.
     */
    private void noteAnchorBlockEdge(KnuthBox box, int anchorIdx) {
        anchorBlockEdgeIdx = -1;
        LayoutManager top = anchorIdx < 0 ? null : anchorFlowChild(anchorIdx);
        if (top == null) {
            return;
        }
        int content = -1;
        for (int i = anchorIdx - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                if (flowChildOf(e.getPosition()) == top) {
                    return; // the anchor's block has content before the anchor
                }
                content = i;
                break;
            }
        }
        if (content < 0) {
            return;
        }
        int edge = -1;
        for (int i = content + 1; i < anchorIdx; i++) {
            if (!getElement(i).isBox()) {
                edge = i;
                break;
            }
        }
        if (edge < 0) {
            return;
        }
        // the totals before the edge's element: the anchor's, its own width already counted, less what lies from
        // the edge to the anchor
        int width = totalWidth - box.getWidth();
        int stretch = totalStretch;
        int shrink = totalShrink;
        for (int i = edge; i < anchorIdx; i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                width -= e.getWidth();
            } else if (e.isGlue()) {
                width -= e.getWidth();
                stretch -= e.getStretch();
                shrink -= e.getShrink();
            }
        }
        anchorBlockEdgeIdx = edge;
        anchorBlockEdgeWidth = width;
        anchorBlockEdgeStretch = stretch;
        anchorBlockEdgeShrink = shrink;
    }

    /**
     * The manager under the flow that a position's chain passes through, or null (fop/CR-034): the chain is read
     * from the flow's own wrapping down, and the deepest manager's parents up where the chain stops short.
     */
    private static LayoutManager flowChildOf(Position p) {
        LayoutManager deepest = null;
        for (Position q = p; q != null; q = nextInChain(q)) {
            LayoutManager lm = q.getLM();
            if (lm != null && lm.getParent() instanceof FlowLayoutManager) {
                return lm;
            }
            if (lm != null) {
                deepest = lm;
            }
        }
        LayoutManager lm = deepest;
        while (lm != null && lm.getParent() != null && !(lm.getParent() instanceof FlowLayoutManager)) {
            lm = lm.getParent();
        }
        return lm != null && lm.getParent() instanceof FlowLayoutManager ? lm : null;
    }

    /** @return whether the edge node is a split edge before a floating table's anchor (fop/CR-034) */
    protected boolean hasSplitEdge() {
        return splitEdge && bestFloatEdgeNode != null;
    }

    /** @return the float whose table is split at the split edge (fop/CR-034) */
    protected FloatContentLayoutManager getSplitFloat() {
        return splitFloat;
    }

    /** @return the flow's child to read again from its start after the split edge (fop/CR-034) */
    protected LayoutManager getSplitAnchorLM() {
        return splitAnchorLM;
    }

    /** @return the anchor block's top in the page the split edge lies on (fop/CR-034) */
    protected int getSplitAnchorTopInPage() {
        return splitAnchorTopInPage;
    }

    /** The block the floats in a box are anchored in: the nearest fo:block above the first (fop/CR-023). */
    private static Block anchorBlock(KnuthBlockBox box) {
        for (FloatContentLayoutManager fclm : box.getFloatContentLMs()) {
            for (FONode node = fclm.getFObj(); node != null; node = node.getParent()) {
                if (node instanceof Block) {
                    return (Block) node;
                }
            }
        }
        return null;
    }

    /** The anchor block's own space-before (its optimum), for the floats anchored in a box (fop/CR-023). */
    private static int anchorSpaceBefore(KnuthBlockBox box) {
        Block block = anchorBlock(box);
        return block == null ? 0 : block.getCommonMarginBlock().spaceBefore.getOptimum(null).getLength().getValue();
    }

    /** The anchor block's own border and padding before, for the floats anchored in a box (fop/CR-023 §10). */
    private static int anchorBorderPaddingBefore(KnuthBlockBox box) {
        Block block = anchorBlock(box);
        if (block == null) {
            return 0;
        }
        CommonBorderPaddingBackground borders = block.getCommonBorderPaddingBackground();
        return borders.getBorderBeforeWidth(false) + borders.getPaddingBefore(false, box.getLayoutManager());
    }

    /**
     * The glue immediately before a box in the list: the resolved space before its block (fop/CR-023), read past
     * the space resolver's auxiliary box, which separates the space from the border and padding the block keeps
     * at a page top (§10).
     */
    private int glueBefore(KnuthBox box) {
        int glue = 0;
        for (int i = par.indexOf(box) - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (isSpaceResolverBox(e)) {
                    continue;
                }
                break;
            } else if (e.isGlue()) {
                glue += e.getWidth();
            }
        }
        return glue;
    }

    /**
     * The glue between the space resolver's auxiliary box and the box after it: the border and padding before
     * the block and any block enclosing it, and any space retained at a page top; 0 where no such box precedes
     * the box (fop/CR-023 §10).
     */
    private int glueAfterResolverBox(KnuthBox box) {
        int glue = 0;
        for (int i = par.indexOf(box) - 1; i >= 0; i--) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                return isSpaceResolverBox(e) ? glue : 0;
            } else if (e.isGlue()) {
                glue += e.getWidth();
            }
        }
        return 0;
    }

    /**
     * Whether the first line with content after this break would reach below the given height (fop/CR-023): its
     * text, ascent to descent, not the half-leading below it, as a word processor tests a line against an object
     * (CR-024 §11.3), with the border and padding its block closes with where it is the block's last line
     * (§11.21).
     */
    private boolean nextLineCrosses(int elementIdx, int top) {
        int bottom = totalWidth;
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox()) {
                if (e.getWidth() > 0) {
                    return bottom + textBottomOfBox(i) > top;
                }
            } else if (e.isGlue()) {
                bottom += e.getWidth();
            } else if (e.isForcedBreak() && i != elementIdx) {
                return true;
            }
        }
        return true;
    }

    /**
     * Whether the content after this break can be read again from it, as PageBreaker.handleFloatLayout resolves
     * a restart: the break's position is a break possibility the space resolver wrapped, and either a leaf
     * position (a line's end, read again by its line manager), a list item's, or a manager's own position with the
     * next box's chain passing through that manager to a child of it. A keep penalty after a paragraph's last
     * line, with the paragraph's own position, followed by a block-level sibling inside the same block, is none
     * of these: the resolution walked off the chain there (corpus 5218's form, fop/CR-024 §11.12). Such a break is
     * no edge; the next legal break is.
     */
    private boolean edgeRestartable(int elementIdx) {
        Position p = getElement(elementIdx).getPosition();
        if (!(p instanceof SpaceResolver.SpaceHandlingBreakPosition)) {
            return false;
        }
        Position inner = p.getPosition();
        if (inner == null) {
            return true;
        }
        if (inner.getIndex() != -1 || inner instanceof ListItemLayoutManager.ListItemPosition) {
            return true;
        }
        LayoutManager surrounding = inner.getLM();
        Position next = positionOfNextContentBox(elementIdx);
        for (LayoutManager a = surrounding; a != null; a = a.getParent()) {
            for (Position q = next; q != null; q = nextInChain(q)) {
                if (q.getLM() == a) {
                    // the chain's manager below it reads the content again; the break's own manager reads
                    // itself again where its box is the chain's leaf
                    return nextInChain(q) != null || a == surrounding;
                }
            }
        }
        return false;
    }

    /** The position of the first box with content after a break, or null (CR-024 §11.12). */
    private Position positionOfNextContentBox(int elementIdx) {
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                return e.getPosition();
            }
        }
        return null;
    }


    /**
     * Whether the first box after this break has content (a width), not a block's end marker (CR-024 §11.12). An
     * empty block-container's box is read past: that is an anchored object's zero-height holder, which goes with what
     * follows it, so the break before it is the edge. Stopped at, the edge fell between it and its block's first line,
     * and the holder took the float's intrusion where the line did not (corpus 4083's B.3, fop/CR-038).
     */
    private boolean nextBoxHasContent(int elementIdx) {
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && !isSpaceResolverBox(e) && !isEmptyContainerBox(e)) {
                return e.getWidth() > 0;
            }
        }
        return false;
    }

    /**
     * Whether a box is a block-container's of no height: it holds nothing the flow makes room for (fop/CR-038). A
     * list item's step of no height that carries no float is read past too: a step holding only an object's holder
     * in the body, beside the label's first part. Its stepping counts the label's line in the next step, so the break
     * after it is no edge (the label's line drawn before it, the body read again from the step's height, a line below
     * its label), and the edge is the break before the item (fop/CR-024 phase B, the list-item reproducers of b432).
     */
    private static boolean isEmptyContainerBox(KnuthElement e) {
        if (e.getWidth() != 0 || e.isAuxiliary()) {
            return false;
        }
        Position leaf = null;
        for (Position p = e.getPosition(); p != null; p = nextInChain(p)) {
            leaf = p;
        }
        if (leaf instanceof ListItemLayoutManager.ListItemPosition) {
            return !(e instanceof KnuthBlockBox && ((KnuthBlockBox) e).hasFloatAnchors());
        }
        return leaf != null && leaf.getLM() instanceof BlockContainerLayoutManager;
    }

    /**
     * The bottom of a box with content, below its top, as it is read against a band's top: a line's text, its
     * space-before plus its line height (§11.3), or the box's own height for a box that is no line; and where the
     * box is the last content of its block, the border and padding the block closes with. A word processor fits a
     * paragraph's last line above an anchored object together with its after-border and the space inside it (the
     * border's width counts, the space after the paragraph does not), and when they do not fit, that line alone
     * goes below the object, whatever the widows: the probes table-floating-page-border-above and -2 read against
     * Word on 2026-10-16, and a letterhead's empty bordered paragraph after its address table, m1 (CR-024 §11.21).
     */
    private int textBottomOfBox(int boxIdx) {
        KnuthElement e = getElement(boxIdx);
        LineLayoutManager.LineBreakPosition line = lineOf(e.getPosition());
        int textBottom = line == null ? e.getWidth() : line.getSpaceBefore() + line.getLineHeight();
        return textBottom + closingAfterBox(boxIdx);
    }

    /**
     * The border and padding a block closes with after this box, where the box is the block's last content: what
     * the space resolver kept of the after-side border and padding at the break after it, or at the list's end
     * (the block's own and its enclosing blocks'); 0 where a box with content comes first, the box being no last
     * line, or a break the resolver did not make (CR-024 §11.21).
     */
    private int closingAfterBox(int boxIdx) {
        for (int i = boxIdx + 1; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            Position p = e.getPosition();
            if (e.isBox()) {
                if (e.getWidth() > 0) {
                    return 0;
                } else if (p instanceof SpaceResolver.SpaceHandlingPosition) {
                    return ((SpaceResolver.SpaceHandlingPosition) p).getSpaceResolver()
                            .borderAndPaddingBeforeBreak();
                }
            } else if (e.isPenalty() && p instanceof SpaceResolver.SpaceHandlingBreakPosition) {
                return ((SpaceResolver.SpaceHandlingBreakPosition) p).getSpaceResolver()
                        .borderAndPaddingBeforeBreak();
            }
        }
        return 0;
    }

    /** The line a box's position chain ends in, or null for a box that is no line (CR-024 §11.3). */
    private static LineLayoutManager.LineBreakPosition lineOf(Position position) {
        Position leaf = null;
        for (Position p = position; p != null; p = nextInChain(p)) {
            leaf = p;
        }
        return (leaf instanceof LineLayoutManager.LineBreakPosition)
                ? (LineLayoutManager.LineBreakPosition) leaf : null;
    }

    /**
     * Where the line box of the first box after this break begins, relative to the box's top, as a word processor
     * draws the line: its leading above its text, so a half-leading above FOP's box, which splits the leading
     * around the text (the box's space-after, negated); 0 for a box that is no line (CR-024 §11.3). And 0 for a
     * Word-mode line whose box leaves its leading out (fop/CR-104): that box is already Word's line box, the font's
     * line gap above the text inside it, and the auto multiple's extra, its space-after, which Word puts below the
     * text, follows the break after it as leading glue. Read a space-after above the box, such a line was taken that
     * far high, and set beside a float or a band whose foot its top lies below (ndb d94268aa8a, 0354a8143c,
     * 3cb3ce78a0; Enterprise CR-001 §6.6 item 127).
     */
    private int lineBoxTopOffsetOfNextBox(int elementIdx) {
        for (int i = elementIdx; i < par.size(); i++) {
            KnuthElement e = getElement(i);
            if (e.isBox() && e.getWidth() > 0) {
                LineLayoutManager.LineBreakPosition line = lineOf(e.getPosition());
                if (line == null || line.isLeadingOutOfBox()) {
                    return 0;
                }
                return -line.getSpaceAfter();
            }
        }
        return 0;
    }

    /** The intrusion of an offset float starts at this break (fop/CR-023). */
    private void startPendingFloat() {
        handlingStartOfFloat = true;
        pendingFloatTop = -1;
    }

    /** The anchor block's top in the page: its list height less the page's start node's (fop/CR-023). */
    private void noteFloatTargetTop(KnuthNode pageStart) {
        if (handlingStartOfFloat && floatStartListTop >= 0) {
            floatAnchorTopInPage = floatAnchorListTop - pageStart.totalWidth;
        }
    }

    /** @return the anchor block's top in the page when an offset float's start edge was just taken, else -1 */
    protected int getFloatAnchorTopInPage() {
        return floatAnchorTopInPage;
    }

    /** The space between a float's edge forced by clear and the float's foot, else 0 (fop/CR-022). */
    protected int getFloatClearance() {
        return floatClearance;
    }

    protected boolean handlingStartOfFloat() {
        return handlingStartOfFloat;
    }

    protected boolean handlingEndOfFloat() {
        return handlingEndOfFloat;
    }

    /**
     * Deactivate the given node
     *
     * @param node  the node
     * @param line  the line number
     */
    protected void deactivateNode(KnuthNode node, int line) {
        super.deactivateNode(node, line);
        if (handlingEndOfFloat) {
            // the height at the edge, the glue before the next box included (fop/CR-020), and never above
            // the float's foot, which an edge forced by clear lies before: the difference is the clearance the
            // content after the edge is laid out below (fop/CR-022)
            int edge = Math.max(totalWidth, floatEdgeWidth);
            if (floatEndsAtTop) {
                // an obstacle's top: the lines after the edge go on where they are, narrowed by it too (§11.8)
                floatClearance = 0;
                floatHeight = Math.min(floatHeight, edge);
            } else if (edge + floatEdgeTextOffset >= floatHeight) {
                // the next line's box, as a word processor draws it, lies below the foot: it stays where it is,
                // and the content after the edge starts at its top (CR-024 §11.3); a Word-mode line's box is that
                // box already, its leading below the text out of it (fop/CR-104)
                floatClearance = 0;
                floatHeight = edge;
            } else {
                floatClearance = Math.max(0, floatHeight - edge);
                floatHeight = Math.max(floatHeight, edge);
            }
        }
    }

    protected void disableFloatHandling() {
        handlingEndOfFloat = false;
        handlingStartOfFloat = false;
    }

    public void loadFootnotes(List fl, List<Integer> ll, int tfl, int ifl, boolean fp, boolean nf, int fnfi, int fli,
            int fei, MinOptMax fsl, int pfli, int pfei, int pfb) {
        footnotesList = fl;
        lengthList = ll;
        totalFootnotesLength = tfl;
        insertedFootnotesLength = ifl;
        footnotesPending = fp;
        newFootnotes = nf;
        firstNewFootnoteIndex = fnfi;
        footnoteListIndex = fli;
        footnoteElementIndex = fei;
        footnoteSeparatorLength = fsl;
        previousFootnoteListIndex = pfli;
        previousFootnoteElementIndex = pfei;
        relayingFootnotes = !(previousFootnoteListIndex == -2 && previousFootnoteElementIndex == -2);
        pageFootnoteBase = pfb; // fop/CR-040
    }

    public void relayFootnotes(PageSequenceLayoutManager pslm) {
        if (!relayingFootnotes && bestFloatEdgeNode != null) {
            previousFootnoteListIndex = ((KnuthPageNode) bestFloatEdgeNode.previous).footnoteListIndex;
            previousFootnoteElementIndex = ((KnuthPageNode) bestFloatEdgeNode.previous).footnoteElementIndex;
            // the footnotes inserted before the float's page began; a list that is itself relaying is on the page
            // its relay began, and keeps the length it was given (fop/CR-040)
            pageFootnoteBase = ((KnuthPageNode) bestFloatEdgeNode.previous).insertedFootnotes;
        }
        pslm.holdFootnotes(footnotesList, lengthList, totalFootnotesLength, insertedFootnotesLength,
                footnotesPending, newFootnotes, firstNewFootnoteIndex, footnoteListIndex,
                footnoteElementIndex, footnoteSeparatorLength, previousFootnoteListIndex,
                previousFootnoteElementIndex, pageFootnoteBase);
    }
}
