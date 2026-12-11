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
 * Apache FOP 2.11: the warnings of hook page-master-by-content (fop/CR-017), page-number-restart (fop/CR-017.2)
 * and measured-region-extents (fop/CR-018); and Word mode's contentLoss, content lost as Word loses it or kept where
 * Word would lose it (fop/CR-075); and hook page-overlays, an overlay that names no page of its sequence, and a
 * wrapped container in an overlay (fop/CR-082). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import org.xml.sax.Locator;

import org.apache.fop.events.EventBroadcaster;
import org.apache.fop.events.EventProducer;
import org.apache.fop.fo.pagination.PageProductionException;

/**
 * Event producer interface for block-level layout managers.
 */
public interface BlockLevelEventProducer extends EventProducer {

    /**
     * Provider class for the event producer.
     */
    final class Provider {

        private Provider() { }

        /**
         * Returns an event producer.
         * @param broadcaster the event broadcaster to use
         * @return the event producer
         */
        public static BlockLevelEventProducer get(EventBroadcaster broadcaster) {
            return broadcaster.getEventProducerFor(BlockLevelEventProducer.class);
        }
    }

    /**
     * The contents of a table-row are too big to fit in the constraints.
     * @param source the event source
     * @param row the row number
     * @param effCellBPD the effective extent in block-progression direction of the cell
     * @param maxCellBPD the maximum extent in block-progression direction of the cell
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void rowTooTall(Object source, int row, int effCellBPD, int maxCellBPD, Locator loc);

    /**
     * Auto-table layout is not supported, yet.
     * @param source the event source
     * @param loc the location of the error or null
     * @event.severity INFO
     */
    void tableFixedAutoWidthNotSupported(Object source, Locator loc);

    /**
     * An formatting object is too wide.
     * @param source the event source
     * @param elementName the formatting object
     * @param effIPD the effective extent in inline-progression direction of the table contents
     * @param maxIPD the maximum extent in inline-progression direction available
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void objectTooWide(Object source, String elementName, int effIPD, int maxIPD, Locator loc);

    /**
     * An overconstrained geometry adjustment rule was triggered (5.3.4, XSL 1.0).
     * @param source the event source
     * @param elementName the formatting object
     * @param amount the amount of the adjustment (in mpt)
     * @param loc the location of the error or null
     * @event.severity INFO
     */
    void overconstrainedAdjustEndIndent(Object source, String elementName, int amount, Locator loc);

    /**
     * Contents IPD overflow a viewport.
     * @param source the event source
     * @param elementName the formatting object
     * @param amount the amount by which the contents overflow (in mpt)
     * @param clip true if the content will be clipped
     * @param canRecover indicates whether FOP can recover from this problem and continue working
     * @param loc the location of the error or null
     * @event.severity ERROR
     */
    void viewportIPDOverflow(Object source, String elementName, int amount, boolean clip,
            boolean canRecover, Locator loc);

    /**
     * Contents BPD overflow a viewport.
     * @param source the event source
     * @param elementName the formatting object
     * @param amount the amount by which the contents overflow (in mpt)
     * @param clip true if the content will be clipped
     * @param canRecover indicates whether FOP can recover from this problem and continue working
     * @param loc the location of the error or null
     * @event.severity ERROR
     */
    void viewportBPDOverflow(Object source, String elementName, int amount, boolean clip,
            boolean canRecover, Locator loc);

    /**
     * Contents overflow a region viewport.
     * @param source the event source
     * @param elementName the formatting object
     * @param page the page number/name where the overflow happened
     * @param amount the amount by which the contents overflow (in mpt)
     * @param clip true if the content will be clipped
     * @param canRecover indicates whether FOP can recover from this problem and continue working
     * @param loc the location of the error or null
     * @throws LayoutException the layout error provoked by the method call
     * @event.severity FATAL
     */
    void regionOverflow(Object source, String elementName,
            String page,
            int amount, boolean clip, boolean canRecover,
            Locator loc) throws LayoutException;

    /**
     * Contents overflow a static region viewport.
     * @param source the event source
     * @param elementName the formatting object
     * @param page the page number/name where the overflow happened
     * @param amount the amount by which the contents overflow (in mpt)
     * @param clip true if the content will be clipped
     * @param canRecover indicates whether FOP can recover from this problem and continue working
     * @param loc the location of the error or null
     * @throws LayoutException the layout error provoked by the method call
     * @event.severity FATAL
     */
    void staticRegionOverflow(Object source, String elementName,
            String page,
            int amount, boolean clip, boolean canRecover,
            Locator loc) throws LayoutException;

    /**
     * Indicates that FOP doesn't support flows that are not mapped to region-body, yet.
     * @param source the event source
     * @param flowName the flow name
     * @param masterName the page master name
     * @param loc the location of the error or null
     * @throws UnsupportedOperationException the layout error provoked by the method call
     * @event.severity FATAL
     */
    void flowNotMappingToRegionBody(Object source, String flowName, String masterName,
            Locator loc) throws UnsupportedOperationException;

    /**
     * A page sequence master is exhausted.
     * @param source the event source
     * @param pageSequenceMasterName the name of the page sequence master
     * @param canRecover indicates whether FOP can recover from this problem and continue working
     * @param loc the location of the error or null
     * @throws PageProductionException the error provoked by the method call
     * @event.severity FATAL
     */
    void pageSequenceMasterExhausted(Object source, String pageSequenceMasterName,
            boolean canRecover, Locator loc) throws PageProductionException;

    /**
     * No subsequences in page sequence master.
     * @param source the event source
     * @param pageSequenceMasterName the name of the page sequence master
     * @param loc the location of the error or null
     * @throws PageProductionException the error provoked by the method call
     * @event.severity FATAL
     */
    void missingSubsequencesInPageSequenceMaster(Object source, String pageSequenceMasterName,
            Locator loc) throws PageProductionException;

    /**
     * No single-page-master matching in page sequence master.
     * @param source the event source
     * @param pageSequenceMasterName the name of the page sequence master
     * @param pageMasterName the name of the page master not matching
     * @param loc the location of the error or null
     * @throws PageProductionException the error provoked by the method call
     * @event.severity FATAL
     */
    void noMatchingPageMaster(Object source, String pageSequenceMasterName,
            String pageMasterName, Locator loc) throws PageProductionException;

    /**
     * An element that cannot handle changing IPD (list, table) is flowing to a narrower
     * page. Some content may be lost.
     *
     * @param source the event source
     * @event.severity WARN
     */
    void nonRestartableContentFlowingToNarrowerPage(Object source);

    /**
     * A feasible layout has reached the given number of parts (columns or pages).
     *
     * @param source the event source
     * @param partCount the number of parts that the layout has reached
     * @event.severity INFO
     */
    void layoutHasReachedParts(Object source, int partCount);

    /**
     * Last page master reference missing.
     *
     * @param source the event source
     * @event.severity WARN
     */
    void lastPageMasterReferenceMissing(Object source, Locator loc);

    /**
     * Hook page-master-by-content: fox:page-sequence-master-reference on an FO that cannot carry it is ignored.
     * @param source the event source
     * @param psmName the page-sequence-master named
     * @param elementName the FO carrying it
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageMasterReferenceMisplaced(Object source, String psmName, String elementName, Locator loc);

    /**
     * Hook page-master-by-content: fox:page-sequence-master-reference naming a page-sequence-master not in the
     * required form is ignored.
     * @param source the event source
     * @param psmName the page-sequence-master named
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageMasterReferenceNotAlternatives(Object source, String psmName, Locator loc);

    /**
     * Hook page-master-by-content: fox:page-sequence-master-reference naming a master whose region-body is not
     * named for the flow is ignored.
     * @param source the event source
     * @param psmName the page-sequence-master named
     * @param masterName the simple-page-master
     * @param flowName the flow's name
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageMasterReferenceNoBodyForFlow(Object source, String psmName, String masterName, String flowName,
            Locator loc);

    /**
     * Hook page-master-by-content: fox:page-sequence-master-reference naming a master whose body differs from
     * the page-sequence's in its width or column count is ignored.
     * @param source the event source
     * @param psmName the page-sequence-master named
     * @param masterName the simple-page-master
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageMasterReferenceBodyDiffers(Object source, String psmName, String masterName, Locator loc);

    /**
     * Hook page-master-by-content: the alternatives with page-position "last" or "only" of a page-sequence-master
     * named by fox:page-sequence-master-reference are ignored, and the others apply.
     * @param source the event source
     * @param psmName the page-sequence-master named
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageMasterReferenceLastOrOnlyIgnored(Object source, String psmName, Locator loc);

    /**
     * Hook page-number-restart: a fox:page-number-restart that is not a whole number is ignored.
     * @param source the event source
     * @param value the value given
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageNumberRestartInvalid(Object source, String value, Locator loc);

    /**
     * Hook page-number-restart: a fox:page-number-restart-parity other than "keep" is ignored.
     * @param source the event source
     * @param value the value given
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void pageNumberRestartParityInvalid(Object source, String value, Locator loc);

    /**
     * Hook measured-region-extents: fox:extent="measured" on a master outside the lr-tb and rl-tb writing modes
     * at reference-orientation 0 is ignored, and the stated extents apply.
     * @param source the event source
     * @param masterName the simple-page-master
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void measuredExtentUnsupported(Object source, String masterName, Locator loc);

    /**
     * Word mode's contentLoss is Word's way (fop/CR-075): content is lost where Word loses it, so that the pages after
     * it are Word's.
     * @param source the event source
     * @param rule the place where Word loses content
     * @param detail what is lost
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void wordContentLost(Object source, String rule, String detail, Locator loc);

    /**
     * Hook page-overlays (fop/CR-082): a page's overlay, the static content {@code docx4j-overlay-<page index>},
     * names no page of its page-sequence, and is not drawn.
     * @param source the event source
     * @param flowName the static content's flow-name
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void overlayNotPlaced(Object source, String flowName, Locator loc);

    /**
     * Hook page-overlays (fop/CR-082): a container with fox:wrap in a page's overlay is drawn, but moves no line.
     * @param source the event source
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void overlayWrapIgnored(Object source, Locator loc);

    /**
     * Word mode's contentLoss is {@code keep} (fop/CR-075): content Word would lose is kept, and the PDF differs from
     * Word's from there.
     * @param source the event source
     * @param rule the place where Word loses content
     * @param detail what is kept
     * @param loc the location of the error or null
     * @event.severity WARN
     */
    void wordContentKept(Object source, String rule, String detail, Locator loc);
}
