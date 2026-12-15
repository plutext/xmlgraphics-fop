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
 * Apache FOP 2.11: hook obstacles-in-the-line, a rectangle on the page the lines wrap around (fop/CR-024 phase A); and
 * the free segments beside the obstacles of a band with text on both sides, and an anchored obstacle's row kept to
 * be moved with its holder (fop/CR-024 phase B); a word processor's drawing, its band settled once and kept below the
 * flow's top (hook anchored-drawing-band, fop/CR-050); the page a page-relative obstacle was taken up for
 * (fop/CR-084); the registry told when it is started or taken up again (fop/CR-099); a box kept on its page, moved up
 * to the body's or the paper's foot (hook obstacle-keep-on-page, fop/CR-100); how far its band's foot lies below the
 * drawn box's (fop/CR-101), and its top below its band's (fop/CR-102). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.List;

import org.apache.fop.fo.Constants;

/**
 * An obstacle in the line: a rectangle the lines of a page wrap around, grown by the distances the text keeps
 * from it, with a side rule (hook obstacles-in-the-line, fop/CR-024 phase A). An absolutely positioned
 * {@code fo:block-container} with {@code fox:wrap} is one; its rectangle is page-relative when the container is
 * {@code fixed}, and relative to the top of the box that holds it and the column's start edge when it is
 * {@code absolute}. The page breaker meets the box that holds the container, registers the obstacle for the page
 * that box lands on, and handles it as a side float whose area is already drawn: the lines from the first legal
 * break before the rectangle's top to the first after its foot are narrowed to the side the rule names.
 */
public final class Obstacle {

    private final LayoutManager layoutManager;
    private final boolean pageRelative;
    private final int top;
    private final int left;
    private final int width;
    private final int height;
    private final int wrap;
    private final int sides;
    private final int distanceBefore;
    private final int distanceAfter;
    private final int distanceStart;
    private final int distanceEnd;
    private boolean started;
    /** the number of the page a page-relative obstacle was taken up for (fop/CR-084) */
    private int armedPage = -1;
    /** whether it was taken up again on a later page (fop/CR-084) */
    private boolean takenUpOnLaterPage;
    /** the row the page breaker made for the obstacle on its page, in that page's flow heights, or null */
    private int[] row;
    /** hook anchored-drawing-band (fop/CR-050): a word processor's drawing, docx4j:anchored-band="word" */
    private boolean wordBand;
    /** its stated effect extent above the box, docx4j:top-clamp, in millipoints; -1 without one */
    private int topClamp = -1;
    /** whether it may overlap another word processor's drawing, Word's allowOverlap (fop/CR-050 §16) */
    private boolean allowOverlap = true;
    /** hook obstacle-keep-on-page (fop/CR-100): {@link #KEEP_NONE}, {@link #KEEP_BODY} or {@link #KEEP_PAPER} */
    private int keepOnPage = KEEP_NONE;
    private int drawingRaise;
    /** fop/CR-100: no keep-on-page marker; the band is taken as before */
    public static final int KEEP_NONE = 0;
    /** fop/CR-100: docx4j:keep-on-page="body", a band past the body's foot moved up to end on it (Word's mode 15) */
    public static final int KEEP_BODY = 1;
    /** fop/CR-100: docx4j:keep-on-page="paper", a band past the paper moved up to its foot (Word's modes 12, 14) */
    public static final int KEEP_PAPER = 2;
    /** the page its band was settled on, null until then; with the box's place there, in page coordinates */
    private org.apache.fop.area.PageViewport settledPage;
    private int settledX;
    private int settledY;

    /**
     * @param layoutManager the layout manager of the container, by which the box holding it is recognised
     * @param pageRelative whether the rectangle is in page coordinates (a fixed container)
     * @param top the rectangle's top edge, in millipoints
     * @param left the rectangle's start edge, in millipoints
     * @param width the rectangle's inline size, in millipoints
     * @param height the rectangle's block size, in millipoints
     * @param wrap {@link Constants#EN_SQUARE} or {@link Constants#EN_TOP_AND_BOTTOM}
     * @param sides {@link Constants#EN_BOTH}, {@link Constants#EN_LEFT}, {@link Constants#EN_RIGHT} or
     * {@link Constants#EN_LARGEST}
     * @param distances the distances the lines keep from the rectangle: before, after, start, end, in millipoints
     */
    public Obstacle(LayoutManager layoutManager, boolean pageRelative, int top, int left, int width, int height,
            int wrap, int sides, int[] distances) {
        this.layoutManager = layoutManager;
        this.pageRelative = pageRelative;
        this.top = top;
        this.left = left;
        this.width = width;
        this.height = height;
        this.wrap = wrap;
        this.sides = sides;
        this.distanceBefore = distances[0];
        this.distanceAfter = distances[1];
        this.distanceStart = distances[2];
        this.distanceEnd = distances[3];
    }

    /** @return the layout manager of the container that is the obstacle */
    public LayoutManager getLayoutManager() {
        return layoutManager;
    }

    /** @return whether the rectangle is in page coordinates */
    public boolean isPageRelative() {
        return pageRelative;
    }

    /** @return the top of the band the lines keep out of: the rectangle's top less the distance before */
    public int getBandTop() {
        return top - distanceBefore;
    }

    /** @return the foot of the band the lines keep out of: the rectangle's foot plus the distance after */
    public int getBandBottom() {
        return top + height + distanceAfter;
    }

    /**
     * A drawing kept on its page: the before border and padding of its container, which is drawn that far above its
     * rectangle (fop/CR-101, F5). docx4j's distances make up for it in the band.
     * @param raise the container's before border and padding, in millipoints
     */
    public void setDrawingRaise(int raise) {
        drawingRaise = raise;
    }

    /**
     * @return how far the band's foot lies below the drawn box's foot: the distance after, and the before border and
     *     padding the box is drawn above its rectangle by (fop/CR-101, F5)
     */
    public int getBandFootBelowDrawing() {
        return distanceAfter + drawingRaise;
    }

    /**
     * @return how far the drawn box's top lies below the band's top: the distance before, less the before border and
     *     padding the box is drawn above its rectangle by (fop/CR-102)
     */
    public int getDrawingTopBelowBand() {
        return distanceBefore - drawingRaise;
    }

    /** The least room beside an obstacle that counts as room for the lines: 1pt, in millipoints (§11.20). */
    public static final int MIN_ROOM = 1000;

    /**
     * The least width of a segment of a line beside an obstacle with text on both sides: Word leaves a gap under
     * 18pt (a quarter inch) empty, on either side and at any font size, measured on the free gap (fop/CR-024 §12.3,
     * round 1). In millipoints.
     */
    public static final int MIN_SEGMENT = 18000;

    /** The index, in a page obstacle's row, of its room's start in the column (fop/CR-024 phase B). */
    public static final int ROW_ROOM_START = 5;
    /** The index of its room's end in the column. */
    public static final int ROW_ROOM_END = 6;
    /** The index of 1 when the lines may run on both sides of it, else 0. */
    public static final int ROW_BOTH_SIDES = 7;
    /** The index of the column's width its row was made for. */
    public static final int ROW_COLUMN_WIDTH = 8;
    /** The length of a page obstacle's row. */
    public static final int ROW_LENGTH = 9;

    /**
     * @return whether the lines may run on both sides of this obstacle: square wrap on both sides (fop/CR-024
     * phase B); its rows then carry its room, and a band holding it is laid in segments
     */
    public boolean wrapsBothSides() {
        return wrap == Constants.EN_SQUARE && sides == Constants.EN_BOTH;
    }

    /**
     * A page obstacle's row, as the page breaker keeps it (fop/CR-024 §11.8, and phase B's room).
     * @param bandTop the band's top in the page's flow
     * @param bandBottom its foot
     * @param intrusions the start and end intrusions it asks for alone ({@link #intrusionsIn})
     * @param clears whether it clears the column
     * @param roomStart its room's start edge in the column
     * @param roomEnd its room's end edge in the column
     * @param bothSides whether the lines may run on both sides of it
     * @param columnWidth the column's width
     * @return the row
     */
    public static int[] row(int bandTop, int bandBottom, int[] intrusions, boolean clears, int roomStart,
            int roomEnd, boolean bothSides, int columnWidth) {
        return new int[] {bandTop, bandBottom, intrusions[0], intrusions[1], clears ? 1 : 0,
            Math.max(0, roomStart), Math.min(columnWidth, roomEnd), bothSides ? 1 : 0, columnWidth};
    }

    /**
     * The free segments of a band's lines where an obstacle with text on both sides is among those beside them
     * (fop/CR-024 phase B): the column less the room of every obstacle with text on both sides, and less what the
     * side rule of every other one keeps the text out of (its intrusions), each segment at least
     * {@link #MIN_SEGMENT} wide. Item 63's shape, two obstacles on opposite sides, leaves the segment between them
     * instead of a negative room.
     *
     * @param active the rows of the obstacles beside the lines, at least one with text on both sides
     * @param columnWidth the column's width
     * @return the segments' start and end edges in the column, in order, in pairs; empty when none is wide enough
     */
    public static int[] freeSegments(List<int[]> active, int columnWidth) {
        List<int[]> free = new ArrayList<int[]>();
        free.add(new int[] {0, columnWidth});
        for (int[] o : active) {
            if (o.length >= ROW_LENGTH && o[ROW_BOTH_SIDES] == 1) {
                free = subtract(free, o[ROW_ROOM_START], o[ROW_ROOM_END]);
            } else {
                if (o[2] > 0) {
                    free = subtract(free, 0, o[2]);
                }
                if (o[3] > 0) {
                    free = subtract(free, columnWidth - o[3], columnWidth);
                }
            }
        }
        List<Integer> edges = new ArrayList<Integer>();
        for (int[] f : free) {
            if (f[1] - f[0] >= MIN_SEGMENT) {
                edges.add(f[0]);
                edges.add(f[1]);
            }
        }
        int[] out = new int[edges.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = edges.get(i);
        }
        return out;
    }

    private static List<int[]> subtract(List<int[]> free, int from, int to) {
        List<int[]> out = new ArrayList<int[]>();
        for (int[] f : free) {
            if (to <= f[0] || from >= f[1]) {
                out.add(f);
                continue;
            }
            if (from > f[0]) {
                out.add(new int[] {f[0], from});
            }
            if (to < f[1]) {
                out.add(new int[] {to, f[1]});
            }
        }
        return out;
    }

    /** @return the start edge of the room the lines keep out of: the rectangle's start less the distance start */
    public int getRoomStart() {
        return left - distanceStart;
    }

    /** @return the end edge of the room the lines keep out of: the rectangle's end plus the distance end */
    public int getRoomEnd() {
        return left + width + distanceEnd;
    }

    /** @return {@link Constants#EN_SQUARE} or {@link Constants#EN_TOP_AND_BOTTOM} */
    public int getWrap() {
        return wrap;
    }

    /** @return the side rule */
    public int getSides() {
        return sides;
    }

    /** @return whether the page breaker has taken this obstacle up */
    public boolean isStarted() {
        return started;
    }

    /** The page breaker has taken the obstacle up, or found it has no effect on the lines. */
    public void setStarted() {
        if (!started) {
            started = true;
            if (registry != null) {
                registry.startedChanged(true);
            }
        }
    }

    /** fop/CR-099: the registry holding this obstacle, told when it is started or taken up again */
    private ObstacleRegistry registry;

    /** @param registry the registry now holding this obstacle (fop/CR-099) */
    void attach(ObstacleRegistry registry) {
        this.registry = registry;
    }

    /**
     * The row the page breaker made for the obstacle (see {@link #row}), which the page's set holds: an anchored
     * obstacle's band is moved in it when its holder is read again lower on the page (fop/CR-024 phase B).
     * @return the row, or null
     */
    public int[] getRow() {
        return row;
    }

    /** @param row the row the page breaker made for the obstacle */
    public void setRow(int[] row) {
        this.row = row;
    }

    /**
     * The obstacle is to be taken up again, where its holder lands: its band was put off the page at a foot, its
     * holder unread, and the holder is met where no band of the page can be moved to it (fop/CR-024 phase B).
     */
    public void takeUpAgain() {
        if (started && registry != null) {
            registry.startedChanged(false);
        }
        started = false;
        row = null;
        armedPage = -1;
    }

    /**
     * @param page the number of the page a page-relative obstacle was taken up for, -1 where none (fop/CR-084)
     */
    public void setArmedPage(int page) {
        armedPage = page;
    }

    /** @return the number of the page a page-relative obstacle was taken up for, -1 where none (fop/CR-084) */
    public int getArmedPage() {
        return armedPage;
    }

    /** The obstacle was taken up again on a later page, its holder met there; it is not again (fop/CR-084). */
    public void setTakenUpOnLaterPage() {
        takenUpOnLaterPage = true;
    }

    /** @return whether the obstacle was taken up again on a later page (fop/CR-084) */
    public boolean isTakenUpOnLaterPage() {
        return takenUpOnLaterPage;
    }

    /**
     * The narrowing of the column the obstacle asks for, by its side rule, as the start and end intrusion
     * adjustments a side float sets: for {@code top-and-bottom} the whole column; for {@code square} the room
     * from the column's start edge to the obstacle's end, or from its start to the column's end edge, the lines
     * going on the other side; the whole column where the side the rule names has no room, so that the lines go
     * below (§11.4). {@code both} is laid as {@code largest} in phase A, which lays a line in one piece.
     *
     * @param roomStart the obstacle's room, start edge, relative to the column's start edge
     * @param roomEnd the obstacle's room, end edge, relative to the column's start edge
     * @param columnWidth the column's inline size
     * @return the start and end intrusion adjustments, or null when the obstacle lies outside the column
     */
    public int[] intrusionsIn(int roomStart, int roomEnd, int columnWidth) {
        int start = Math.max(0, roomStart);
        int end = Math.min(columnWidth, roomEnd);
        if (end <= start) {
            return null;
        }
        if (wrap == Constants.EN_TOP_AND_BOTTOM) {
            return new int[] {columnWidth, 0};
        }
        int freeStart = start;
        int freeEnd = columnWidth - end;
        boolean textAtStart;
        if (sides == Constants.EN_LEFT) {
            textAtStart = true;
        } else if (sides == Constants.EN_RIGHT) {
            textAtStart = false;
        } else {
            textAtStart = freeStart >= freeEnd;
        }
        if ((textAtStart ? freeStart : freeEnd) < MIN_ROOM) {
            // no room on the side the rule names: the lines go below, as for top-and-bottom (§11.4). A sliver
            // under a point is none: a letterhead table 0.25pt short of the column's end edge left lines of that
            // width beside it, and the flow's table laid there was lost (§11.20)
            return new int[] {columnWidth, 0};
        }
        return textAtStart ? new int[] {0, columnWidth - start} : new int[] {end, 0};
    }

    /**
     * Hook anchored-drawing-band (fop/CR-050): the obstacle is a word processor's drawing. Its band is placed once,
     * where its holder lies before the band applies, and every line it meets goes below it or beside it, the page's
     * first line too; one relative to its paragraph is moved down until its top less its stated effect extent is at
     * the flow's top.
     * @param clamp the stated effect extent above the box, in millipoints, or -1 for none
     */
    public void setWordBand(int clamp) {
        wordBand = true;
        topClamp = clamp;
    }

    /** @param allow whether the drawing may overlap another, Word's allowOverlap (fop/CR-050 §16) */
    public void setAllowOverlap(boolean allow) {
        allowOverlap = allow;
    }

    /** @return whether the drawing may overlap another (fop/CR-050 §16) */
    public boolean allowsOverlap() {
        return allowOverlap;
    }

    /** @param keep {@link #KEEP_NONE}, {@link #KEEP_BODY} or {@link #KEEP_PAPER} (hook obstacle-keep-on-page) */
    public void setKeepOnPage(int keep) {
        keepOnPage = keep;
    }

    /**
     * @return {@link #KEEP_BODY} or {@link #KEEP_PAPER} for a word processor's drawing relative to its paragraph that
     * is kept on its page (fop/CR-100), else {@link #KEEP_NONE}
     */
    public int getKeepOnPage() {
        return wordBand && !pageRelative ? keepOnPage : KEEP_NONE;
    }

    /** @return the rectangle's inline size */
    public int getWidth() {
        return width;
    }

    /** @return the rectangle's block size */
    public int getHeight() {
        return height;
    }

    /** @return whether the obstacle is a word processor's drawing (fop/CR-050) */
    public boolean isWordBand() {
        return wordBand;
    }

    /**
     * How far a word processor's drawing relative to its paragraph moves down to keep its top less its stated effect
     * extent at or below the flow's top (fop/CR-050): Word's anchor-top and cr050-probes rounds, the edge the body's
     * top as laid out and the wrap distance not counted.
     * @param holderInFlow the holder's top in the page's flow
     * @return the move, millipoints down, 0 where none
     */
    public int clampShift(int holderInFlow) {
        if (!wordBand || pageRelative || topClamp < 0) {
            return 0;
        }
        return Math.max(0, topClamp - (holderInFlow + top));
    }

    /** @return the rectangle's top from the box that holds it, or in the page for a fixed container */
    public int getTop() {
        return top;
    }

    /** @return the rectangle's start edge from the column's start edge, or in the page for a fixed container */
    public int getLeft() {
        return left;
    }

    /**
     * A word processor's drawing anchored in its paragraph is settled: it is drawn here on that page, wherever its
     * holder lands (fop/CR-050).
     * @param page the page
     * @param x the box's start edge in the page, in millipoints
     * @param y the box's top in the page, in millipoints
     */
    public void settle(org.apache.fop.area.PageViewport page, int x, int y) {
        settledPage = page;
        settledX = x;
        settledY = y;
    }

    /** @return the page the drawing was settled on, or null */
    public org.apache.fop.area.PageViewport getSettledPage() {
        return settledPage;
    }

    /** @return the settled box's start edge in its page */
    public int getSettledX() {
        return settledX;
    }

    /** @return the settled box's top in its page */
    public int getSettledY() {
        return settledY;
    }

    /** {@inheritDoc} */
    @Override
    public String toString() {
        return "Obstacle[" + (pageRelative ? "page " : "anchor ") + left + "," + top + " " + width + "x" + height
                + " wrap=" + wrap + " sides=" + sides + (wordBand ? " word clamp=" + topClamp : "")
                + (started ? " started" : "") + "]";
    }
}
