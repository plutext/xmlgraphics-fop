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
 * Apache FOP 2.12: the wrap context, the bands of the word processor's drawings in a header, a footer or a table cell
 * and what they leave that context's lines, owned by its layout manager, and the running height of its collection,
 * with its check mode; and the bands placed as rows from their holders' tops, for the lines (fop/CR-103). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.fop.fo.FONode;
import org.apache.fop.fo.FObj;
import org.apache.fop.layoutmgr.inline.InlineContainerLayoutManager;
import org.apache.fop.layoutmgr.inline.LineLayoutManager;
import org.apache.fop.layoutmgr.list.ListBlockLayoutManager;
import org.apache.fop.layoutmgr.list.ListItemLayoutManager;
import org.apache.fop.layoutmgr.table.TableCellLayoutManager;

/**
 * A context whose lines wrap around the word processor's drawings anchored in it, laid out locally rather than on the
 * page (fop/CR-103 §4.2): a region, owned by its static content's layout manager, and, in phase 3, a table cell,
 * owned in Word mode by the cell's layout manager. It holds a {@link BandGeometry} over the context's rows, in the
 * context's coordinates.
 * <p>A context is made only where its FO holds a marked container: an absolute {@code fo:block-container} with
 * {@code fox:wrap} and {@code docx4j:anchored-band="word"}, which notes itself on its nearest
 * {@code fo:static-content} or {@code fo:table-cell} at bind. The container's layout manager registers its rectangle
 * with the nearest context up the manager tree, CR-087's rectangle: its top from its holder's top, its left from the
 * holder's reference area plus the holder's start-indent (BlockContainerLayoutManager).</p>
 * <p><b>The running height</b> (increment 2.2, §4.5). The context is collected once, in order, from its own top. Each
 * manager that collects children in it publishes a frame, the partial lists it has built so far, before each child,
 * and takes it away after: the owner's collection (a region's, StaticContentLayoutManager), the child loop of
 * {@link BlockStackingLayoutManager}, which serves blocks and lists, and {@link ListItemLayoutManager}, whose label
 * and body share the item's top. A line manager's top, as it begins, and a holder's, as its container registers, is
 * the height of the frames' lists in document order, every run of spaces, borders and paddings among them resolved
 * by {@link SpaceResolver}'s own rule ({@link SpaceResolver#resolveElementList} on a copy, closed by a box standing for
 * what comes next). So it is the height before that manager's first element once the owner's list is resolved. A
 * block-container, a table and anything else not framed is a box of the frame it is in: its own lines are in no
 * context (its walk stops there, §4.2).</p>
 * <p><b>The check mode</b>, {@link #CHECK_PROPERTY}. After the owner's list is collected and resolved, each predicted
 * top is compared with the height before that manager's first element in the resolved list (in a list item's label
 * and body, from the item's top, as they are laid). Any difference, a holder met outside the frames, or a line
 * manager of the context's with no prediction (a frame missed) is logged and kept. Off, it costs nothing.</p>
 * <p><b>The bands</b> (increment 2.3, §4.6). A registered rectangle is placed once, as its container registers: its
 * band's top and foot are its holder's top in the context plus its own (CR-087's rectangle hangs from its holder), its
 * room in the context's column, the region's content width. It is placed as a row ({@link Obstacle#row}), the side rule
 * read as the page breaker reads it, so that a band with text on both sides leaves the lines its free segments. The
 * line managers of the context read the rows through {@link #getGeometry}, each visual line asking for its room
 * (WordLineLayoutManager). A band is placed from where its holder lies when it is met, and doesn't follow a holder its
 * own wrap moves, as Word places a drawing once (I, fz139; CR-050's rule).</p>
 */
public final class WrapContext {

    /**
     * fop/CR-103 §4.5: the system property for the check mode. {@code true} checks every context made; {@code all}
     * also makes a context for every static content laid out in Word mode, marked or not, so that a corpus run, whose
     * documents carry no marker, checks the running height on every header and footer. A context changes no layout
     * until increment 2.3, so either value lays out as without it.
     */
    public static final String CHECK_PROPERTY = "org.apache.fop.layoutmgr.wrapContextCheck";

    /**
     * fop/CR-103 §4.6: the system property that, set to {@code off}, keeps a context's bands from its lines, as before
     * increment 2.3: the bands are placed, and no line reads them. For the tests, to show what the line driver does.
     */
    public static final String LINES_PROPERTY = "org.apache.fop.layoutmgr.wrapContextLines";

    private static final Log LOG = LogFactory.getLog(WrapContext.class);

    /** the layout manager that owns the context: a static content's (or, in phase 3, a table cell's) */
    private final LayoutManager owner;

    /** the bands' rows, in the context's coordinates: those of {@link #placed} that are placed, in the same order */
    private final List<int[]> rows = new ArrayList<int[]>();

    private final BandGeometry geometry = new BandGeometry(rows);

    /** the obstacles registered, in the order their containers were met, one per container's FO node */
    private final List<Obstacle> obstacles = new ArrayList<Obstacle>();

    /** each registered obstacle's holder's top in the context, by the obstacles' index; null where none was known */
    private final List<Integer> holderTops = new ArrayList<Integer>();

    /**
     * each registered obstacle's band, as a row in the context, by the obstacles' index; null where it isn't placed:
     * its holder's top unknown, or its room outside the context's column
     */
    private final List<int[]> placed = new ArrayList<int[]>();

    /** the frames of the managers collecting now, outermost first */
    private final List<Frame> frames = new ArrayList<Frame>();

    /** the tops predicted, of line managers as they began and of holders as their containers registered */
    private final Map<LayoutManager, Integer> tops = new IdentityHashMap<LayoutManager, Integer>();

    /** the managers of {@link #tops}, in the order they were met */
    private final List<LayoutManager> topOrder = new ArrayList<LayoutManager>();

    /** whether the check mode is on for this context */
    private final boolean check;

    /** the check mode's count of tops compared */
    private int checked;

    /** the check mode's differences */
    private final List<String> mismatches = new ArrayList<String>();

    // TODO fop/CR-103 increment 2.4 (§4.8): the bands settled by pass 1, keyed by the container's FO node, which stays
    // the same across the layout managers made again for pass 2; until then each band is placed in the one pass, as its
    // container registers (place).

    /**
     * @param owner the layout manager that owns the context
     */
    public WrapContext(LayoutManager owner) {
        this.owner = owner;
        String mode = System.getProperty(CHECK_PROPERTY);
        this.check = "true".equals(mode) || "all".equals(mode);
    }

    /**
     * @return whether a context is made for every static content in Word mode, marked or not: the check mode's
     *         {@code all} (fop/CR-103 §4.5)
     */
    static boolean checksEveryRegion() {
        return "all".equals(System.getProperty(CHECK_PROPERTY));
    }

    /** @return the layout manager that owns the context */
    public LayoutManager getOwner() {
        return owner;
    }

    /** @return the geometry over the context's rows */
    public BandGeometry getGeometry() {
        return geometry;
    }

    /**
     * A marked container's rectangle registers with the context, in place of the page's registry (fop/CR-103 §4.2).
     * Its top is from its holder's top, as CR-087 measures it. The holder is met here, during its own collection, so
     * its top in the context is the running height now (§4.5), kept for increment 2.3 to place the band
     * ({@link #holderTop}). A container met again, on layout managers made again for the same FO node, replaces its
     * earlier registration rather than adding another, which the page's registry would (CR-096 §6.7).
     * @param obstacle the container's rectangle, its layout manager the container's
     */
    public void register(Obstacle obstacle) {
        Integer holderTop = holderMet(obstacle.getLayoutManager().getParent());
        int[] row = holderTop == null ? null : place(obstacle, holderTop.intValue());
        FONode node = obstacle.getLayoutManager().getFObj();
        boolean replaced = false;
        for (int i = 0; i < obstacles.size(); i++) {
            if (obstacles.get(i).getLayoutManager().getFObj() == node) {
                obstacles.set(i, obstacle);
                holderTops.set(i, holderTop);
                placed.set(i, row);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            obstacles.add(obstacle);
            holderTops.add(holderTop);
            placed.add(row);
        }
        rows.clear();
        for (int[] r : placed) {
            if (r != null) {
                rows.add(r);
            }
        }
    }

    /**
     * fop/CR-103 §4.6: an obstacle's band as a row in the context, placed from its holder's top. Its top and foot are
     * the holder's top plus the rectangle's band ({@link Obstacle#getBandTop}, {@link Obstacle#getBandBottom}); its
     * room is in the context's column, the owner's content width, from the column's start, where CR-087's rectangle
     * is (the holder's reference area's start plus its start-indent); its side rule as the page breaker takes it
     * ({@link Obstacle#intrusionsIn}), a band leaving no room on the side its rule names clearing the column, so that
     * the lines go below it (R4, fz50), and a square band on both sides leaving the free segments beside it (J, fz140).
     * <p>The band is placed once, here, where the holder lies when it is met. A band reaching above its holder (a
     * negative top, or a distance before greater than its top) narrows only the lines broken after it is placed: those
     * after its holder.</p>
     * @param obstacle the registered obstacle
     * @param holderTop its holder's top in the context
     * @return the row, or null where the room lies outside the column
     */
    private int[] place(Obstacle obstacle, int holderTop) {
        // TODO fop/CR-103 increment 2.4 (§4.8): a band whose top is above its holder's (obstacle.getBandTop() < 0)
        // reaches lines broken before its holder was met, which one pass leaves as they are (fz51: the lines before a
        // holder 20pt below the band's top are beside it in Word). 2.4 places such a band in a first pass, a muted
        // collection on managers made again, and the real collection reads it settled from the start.
        int width = owner.getContentAreaIPD();
        int[] intrusions = obstacle.intrusionsIn(obstacle.getRoomStart(), obstacle.getRoomEnd(), width);
        if (width <= 0 || intrusions == null) {
            return null;
        }
        return Obstacle.row(holderTop + obstacle.getBandTop(), holderTop + obstacle.getBandBottom(), intrusions,
                intrusions[0] + intrusions[1] >= width, obstacle.getRoomStart(), obstacle.getRoomEnd(),
                obstacle.wrapsBothSides(), width);
    }

    /**
     * @return whether a band is placed in the context: its line managers then read their lines' room from it
     *     (fop/CR-103 §4.6); none, as in a context the check mode's {@code all} made without a marker, lays them out as
     *     without a context. Always false where {@link #LINES_PROPERTY} is {@code off}
     */
    public boolean hasBands() {
        return !rows.isEmpty() && !"off".equals(System.getProperty(LINES_PROPERTY));
    }

    /** @return the obstacles registered with the context, in the order their containers were met */
    List<Obstacle> getObstacles() {
        return Collections.unmodifiableList(obstacles);
    }

    /**
     * fop/CR-103 §4.5: the top, in the context, of a registered obstacle's holder, which its container's rectangle
     * hangs from: the band's top in the context is this plus the obstacle's own top.
     * @param obstacle an obstacle registered with the context
     * @return the holder's top, in millipoints from the context's top; null where the obstacle isn't registered here,
     *         or its holder was met outside the frames (the check mode reports it)
     */
    public Integer holderTop(Obstacle obstacle) {
        int i = obstacles.indexOf(obstacle);
        return i < 0 ? null : holderTops.get(i);
    }

    /**
     * fop/CR-103 §4.5: the top predicted for a manager of the context: a line manager's as its collection began, or
     * a holder's as its container registered.
     * @param lm the manager
     * @return its top, in millipoints from the context's top; null where none was predicted
     */
    public Integer topOf(LayoutManager lm) {
        return tops.get(lm);
    }

    /** @return the managers with a predicted top, in the order they were met, for the tests */
    List<LayoutManager> getPredicted() {
        return Collections.unmodifiableList(topOrder);
    }

    // ---- the running height (§4.5) ----

    /**
     * The owner's collection begins: no frame is open, and the tops and bands of any collection before are forgotten.
     */
    void begin() {
        frames.clear();
        tops.clear();
        topOrder.clear();
        checked = 0;
        mismatches.clear();
        // and the bands of any collection before: each is placed again as its container registers in this one
        obstacles.clear();
        holderTops.clear();
        placed.clear();
        rows.clear();
    }

    /**
     * A manager collecting in the context is about to ask a child for its elements: its frame, the lists it has built
     * so far, goes on the stack until {@link #leave}. The owner's collection calls it with its own list as
     * {@code marks} and no {@code content}; {@link BlockStackingLayoutManager}'s child loop with its first visible
     * marks and its children's elements so far, the in-between break that will follow them counted. A child line
     * manager's top is taken now; a block or a list takes part in the context, its own loop adding frames. A manager
     * that is neither the owner, with no frame open, nor the child the frame on top is asking is ignored, and so is
     * its {@link #leave}: it collects outside the context's collection.
     * @param manager the manager collecting
     * @param marks its first visible marks (or, for the owner, its list so far)
     * @param content its children's elements so far, followed by an in-between break where not empty; null for none
     * @param child the child about to be asked
     */
    public void enter(LayoutManager manager, List<ListElement> marks, List<ListElement> content,
            LayoutManager child) {
        if (!admits(manager)) {
            return;
        }
        frames.add(new Frame(manager, marks, content, child, null, false));
        if (child instanceof LineLayoutManager) {
            predict(child, runningTop());
        } else if (takesPart(child)) {
            ((BlockStackingLayoutManager) child).setFrameContext(this);
        }
    }

    /**
     * A list item in the context, its first visible marks made, is about to ask its label and its body for their
     * elements: one frame for both, so that each starts at the item's top and the label's height is never the body's.
     * The label's and the body's lists are each resolved on their own, as if in a new reference area
     * ({@link ListItemLayoutManager}; XSL 1.0 §6.8.3), so the frames after this one are resolved apart from those
     * before it.
     * @param item the list item's manager
     * @param marks its first visible marks
     * @param label the label's manager
     * @param body the body's manager
     */
    public void enterListItem(LayoutManager item, List<ListElement> marks, BlockStackingLayoutManager label,
            BlockStackingLayoutManager body) {
        if (!admits(item)) {
            return;
        }
        frames.add(new Frame(item, marks, null, label, body, true));
        label.setFrameContext(this);
        body.setFrameContext(this);
    }

    /**
     * The manager's child has given its elements: its frame comes off the stack. A manager whose frame isn't on top
     * changes nothing (its {@link #enter} was ignored).
     * @param manager the manager whose child has finished
     */
    public void leave(LayoutManager manager) {
        if (!frames.isEmpty() && frames.get(frames.size() - 1).manager == manager) {
            frames.remove(frames.size() - 1);
        }
    }

    /** @return whether a manager's frame may go on the stack now */
    private boolean admits(LayoutManager manager) {
        return frames.isEmpty() ? manager == owner : frames.get(frames.size() - 1).asks(manager);
    }

    /**
     * @return whether a child takes part in the context, its own child loop adding frames: a block, a list block or
     *         a list item. A block-container is its own reference area, and a table's cells are contexts of their
     *         own (§4.5): each is one box of the frame it is in, its lines in no context.
     */
    private static boolean takesPart(LayoutManager child) {
        return child instanceof BlockLayoutManager || child instanceof ListBlockLayoutManager
                || child instanceof ListItemLayoutManager;
    }

    /**
     * A holder is met as its container registers, during the holder's collection: its top is the running height,
     * where the frame on top is its parent's, asking it. Its own space-before, border and padding are not in it,
     * since a block-container adds no frame: docx4j's holder has none, and the check mode reports one that has.
     * @return the holder's top, or null where it is met outside the frames
     */
    private Integer holderMet(LayoutManager holder) {
        if (holder == null || frames.isEmpty() || !frames.get(frames.size() - 1).asks(holder)) {
            return null;
        }
        int top = runningTop();
        predict(holder, top);
        return top;
    }

    private void predict(LayoutManager lm, int top) {
        if (tops.put(lm, top) == null) {
            topOrder.add(lm);
        }
    }

    /**
     * The running height: the frames' lists in document order, each frame's marks, then its content and the
     * in-between break that will follow it, every run resolved as {@link SpaceResolver} will resolve it, before a box
     * standing for the first element of the child being asked. A list item's frame closes the lists before it: its
     * label's and body's frames are resolved as lists of their own, from the item's top.
     * @return the height, in millipoints from the context's top
     */
    private int runningTop() {
        int top = 0;
        List<ListElement> run = new LinkedList<ListElement>();
        for (Frame frame : frames) {
            run.addAll(frame.marks);
            if (frame.content != null && !frame.content.isEmpty()) {
                run.addAll(frame.content);
                // the break the manager adds between its children, before the child's elements
                // (BlockStackingLayoutManager.addInBetweenBreak): no height unbroken, but a run of spaces is
                // resolved around it as it will be
                run.add(new BreakElement(new Position(null), 0, LayoutContext.newInstance()));
            }
            if (frame.newArea) {
                top += resolvedHeight(run);
                run.clear();
            }
        }
        return top + resolvedHeight(run);
    }

    /**
     * The height of a list as laid unbroken, its runs resolved by the space resolver's own rule, before a box that
     * stands for what follows the list: the boxes' and glues' widths. The list is copied, so the frames' lists and
     * their elements are untouched (the resolver replaces elements in the list it is given, and changes none).
     */
    private static int resolvedHeight(List<ListElement> list) {
        if (list.isEmpty()) {
            return 0;
        }
        List<ListElement> copy = new LinkedList<ListElement>(list);
        KnuthBox next = new KnuthBox(0, null, true);
        copy.add(next);
        SpaceResolver.resolveElementList(copy);
        int height = 0;
        for (ListElement el : copy) {
            if (el == next) {
                break;
            }
            if (el.isBox() || el.isGlue()) {
                height += ((KnuthElement) el).getWidth();
            }
        }
        return height;
    }

    // ---- the check mode (§4.5) ----

    /** @return whether the check mode is on for this context */
    boolean isChecking() {
        return check;
    }

    /**
     * The check mode, once the owner's list is collected and resolved: each predicted top against the height before
     * the manager's first element in that list, a list item's label and body read from the item's top as they are
     * laid; a holder met outside the frames; and a line manager of this context in the list with no prediction, a
     * frame missed. Each difference is logged and kept ({@link #getMismatches}).
     * @param resolved the owner's list, its spaces resolved
     */
    void check(List<ListElement> resolved) {
        if (!check) {
            return;
        }
        Map<LayoutManager, Integer> laid = new IdentityHashMap<LayoutManager, Integer>();
        List<LayoutManager> unpredicted = new ArrayList<LayoutManager>();
        lay(resolved, 0, laid, unpredicted);
        for (LayoutManager lm : topOrder) {
            Integer at = laid.get(lm);
            if (at == null) {
                // a manager that gave no element, as a line manager of white space only: nothing of it is laid
                if (LOG.isDebugEnabled()) {
                    LOG.debug("fop/CR-103 wrap context check: " + describe(lm) + " laid nothing");
                }
                continue;
            }
            checked++;
            int predicted = tops.get(lm).intValue();
            if (predicted != at.intValue()) {
                mismatch(describe(lm) + " predicted at " + predicted + " mpt, laid at " + at + " mpt");
            }
        }
        for (int i = 0; i < obstacles.size(); i++) {
            if (holderTops.get(i) == null) {
                mismatch("the holder of " + describe(obstacles.get(i).getLayoutManager())
                        + " met outside the running height");
            }
        }
        for (LayoutManager lm : unpredicted) {
            mismatch(describe(lm) + " has no predicted top (a frame missed)");
        }
        if (LOG.isDebugEnabled()) {
            LOG.debug("fop/CR-103 wrap context check: " + describe(owner) + ", " + checked + " tops, "
                    + mismatches.size() + " mismatches");
        }
    }

    /**
     * Walks a resolved list, noting the height before the first element whose position names each manager; a list
     * item's label and body lists are walked from the item's first element, its top below its own marks.
     */
    private void lay(List<ListElement> list, int base, Map<LayoutManager, Integer> laid,
            List<LayoutManager> unpredicted) {
        if (list == null) {
            return;
        }
        int height = base;
        for (ListElement el : list) {
            Position next;
            for (Position pos = el.getPosition(); pos != null; pos = next) {
                if (pos instanceof SpaceResolver.SpaceHandlingPosition
                        || pos instanceof SpaceResolver.SpaceHandlingBreakPosition) {
                    // the resolver's own elements, which name the break's manager, not its content
                    break;
                }
                // a table's step names itself as its position (TableContentPosition): its cells' content is no line
                // of this context's
                next = pos.getPosition() == pos ? null : pos.getPosition();
                LayoutManager lm = pos.getLM();
                if (lm == null || laid.containsKey(lm)) {
                    continue;
                }
                laid.put(lm, height);
                if (lm instanceof LineLayoutManager && !tops.containsKey(lm) && contextOf(lm) == this
                        && !isSoftReturnBlock(lm)) {
                    unpredicted.add(lm);
                }
                if (lm instanceof ListItemLayoutManager) {
                    ListItemLayoutManager item = (ListItemLayoutManager) lm;
                    lay(item.getLabelList(), height, laid, unpredicted);
                    lay(item.getBodyList(), height, laid, unpredicted);
                }
            }
            if (el.isBox() || el.isGlue()) {
                height += ((KnuthElement) el).getWidth();
            }
        }
    }

    /**
     * fop/CR-103 §4.5: whether a line manager is the lines of a block inside an inline with no content or no line
     * height: docx4j's soft return (a {@code w:br}), an empty block of 0pt line-height preserving linefeeds inside the
     * run's {@code fo:inline} (its form in a header: corpus real 15_de-DE_tbl_1660 and 14_pl-PL_tbl_10905, 2.2's
     * corpus check). No frame reaches a block inside an inline, so its line manager has no predicted top, and the check
     * doesn't report it as a frame missed: it lays nothing of height, and the paragraph's lines after it are its parent
     * line manager's, the next sequences of its lines, whose tops go on from the lines before the break (§4.6). A block
     * inside an inline that holds content of height is still reported (2.2's limit: its lines have no predicted top).
     * @param lm a line manager
     * @return whether it is such a block's
     */
    private static boolean isSoftReturnBlock(LayoutManager lm) {
        FObj fo = lm.getFObj();
        if (!(fo instanceof org.apache.fop.fo.flow.Block)) {
            return false;
        }
        boolean inInline = false;
        for (FONode n = fo.getParent(); n != null && !(n instanceof org.apache.fop.fo.flow.Block); n = n.getParent()) {
            if (n instanceof org.apache.fop.fo.flow.InlineLevel) {
                inInline = true;
                break;
            }
        }
        if (!inInline) {
            return false;
        }
        org.apache.fop.fo.flow.Block block = (org.apache.fop.fo.flow.Block) fo;
        return !block.hasChildren() || block.getLineHeight().getOptimum(lm).getLength().getValue(lm) == 0;
    }

    private void mismatch(String what) {
        String message = "fop/CR-103 wrap context check, " + describe(owner) + ": " + what;
        mismatches.add(message);
        LOG.warn(message);
    }

    /** @return the check mode's differences, for the tests */
    List<String> getMismatches() {
        return Collections.unmodifiableList(mismatches);
    }

    /** @return the number of predicted tops the check mode compared, for the tests */
    int getChecked() {
        return checked;
    }

    /**
     * The context a line manager's lines are in, by the walk up the managers: a static content's, where no table
     * cell, block-container or inline-container, each its own reference area, and no flow comes first. A marked
     * container's registration walks up the managers by the same stops (BlockContainerLayoutManager).
     * @param lm a line manager
     * @return its context, or null
     */
    public static WrapContext contextOf(LayoutManager lm) {
        for (LayoutManager p = lm.getParent(); p != null; p = p.getParent()) {
            if (p instanceof StaticContentLayoutManager) {
                return ((StaticContentLayoutManager) p).getWrapContext();
            }
            if (p instanceof TableCellLayoutManager || p instanceof BlockContainerLayoutManager
                    || p instanceof InlineContainerLayoutManager || p instanceof FlowLayoutManager
                    || p instanceof PageSequenceLayoutManager) {
                return null;
            }
        }
        return null;
    }

    private static String describe(LayoutManager lm) {
        String name = lm.getClass().getSimpleName();
        FObj fo = lm.getFObj();
        if (fo != null) {
            String id = fo.getId();
            name += " of " + fo.getName() + (id != null && id.length() > 0 ? " id=" + id : "")
                    + (fo.getLocator() != null ? " line " + fo.getLocator().getLineNumber() : "");
        }
        return name;
    }

    /** A manager collecting in the context: the lists it has built so far, and the child it is asking. */
    private static final class Frame {
        private final LayoutManager manager;
        private final List<ListElement> marks;
        private final List<ListElement> content;
        private final LayoutManager child;
        private final LayoutManager otherChild;
        /** whether the lists after this frame are resolved apart, as a list item's label's and body's are */
        private final boolean newArea;

        private Frame(LayoutManager manager, List<ListElement> marks, List<ListElement> content, LayoutManager child,
                LayoutManager otherChild, boolean newArea) {
            this.manager = manager;
            this.marks = marks;
            this.content = content;
            this.child = child;
            this.otherChild = otherChild;
            this.newArea = newArea;
        }

        /** @return whether the manager is the child this frame's manager is asking */
        private boolean asks(LayoutManager lm) {
            return lm != null && (lm == child || lm == otherChild);
        }
    }
}
