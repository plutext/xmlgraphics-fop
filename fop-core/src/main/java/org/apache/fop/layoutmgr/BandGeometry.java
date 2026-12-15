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
 * Apache FOP 2.12: the band geometry, a context's bands as rows and the room they leave a line, taken out of the page
 * breaker, Obstacle and the static-content lines of hook static-content-wrap (fop/CR-103). See README.md, "Changes
 * from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.List;

import org.apache.fop.fo.Constants;

/**
 * The bands of a context's obstacles, held as rows ({@link Obstacle#row}'s values) in the context's coordinates,
 * and what they leave the lines (fop/CR-103 §4.1). The page's body is one context: its rows are the page breaker's
 * set, in the page's flow heights and the column's inline positions (fop/CR-024 §11.8). The lines of a block in
 * static content beside a positioned container are another (hook static-content-wrap, fop/CR-087): their rows are
 * from where the lines begin, in the lines' own column.
 * <p>It answers two kinds of question. The page breaker's, {@link #active} and {@link #nextEvent}: what is beside the
 * lines below a height, and where that next changes, a band clipped to the body's foot. And a line's,
 * {@link #room}: the free segments the bands its text crosses leave it within its range, or none. The combination
 * of the bands is {@link #freeSegments} and {@link #intrusionsIn}, as fop/CR-024 made them.</p>
 */
public final class BandGeometry {

    /** the rows, the caller's list, read as they stand when asked */
    private final List<int[]> rows;

    /**
     * @param rows the bands' rows, as {@link Obstacle#row} makes them. The list is the caller's and is read as it
     *     stands at each question: the page breaker adds and removes rows as the page is filled
     */
    public BandGeometry(List<int[]> rows) {
        this.rows = rows;
    }

    /**
     * The narrowing the bands ask for below a height: those whose band begins at or above {@code top} and ends below
     * {@code y}, a band's foot taken no lower than {@code foot}. The start and end intrusions are the largest of
     * theirs, and the third value is 1 when any of them clears the column (fop/CR-024 §11.8).
     * <p>Where one of them lets the lines run on both sides (fop/CR-024 phase B), the lines are laid in the free
     * segments beside them all ({@link #freeSegments}): the intrusions are then the widest segment's, the first of
     * the widest on a tie, which is the room of a block that is no line; none at least {@link Obstacle#MIN_SEGMENT}
     * wide clears the column; and the segments follow the three values, their count and then their edges in the
     * column. Two obstacles on opposite sides so leave the room between them, where the largest of their intrusions
     * left a negative room that cleared the band (Enterprise CR-001 §6.6 item 63).</p>
     * <p>Moved from {@code PageBreaker.activeObstaclesAt} (fop/CR-103), the body's foot passed in (fop/CR-094).</p>
     * @param top the top the bands must begin at or above
     * @param y the height they must end below
     * @param foot the foot below which no band is beside a line: the body's (fop/CR-094)
     * @return the three values (and the segments), or null when no band is beside the lines there
     */
    public int[] active(int top, int y, int foot) {
        int start = 0;
        int end = 0;
        int clears = 0;
        boolean any = false;
        boolean bothSides = false;
        int columnWidth = 0;
        List<int[]> active = new ArrayList<int[]>();
        for (int[] o : rows) {
            if (o[0] <= top && Math.min(o[1], foot) > y) {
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
        int[] segments = freeSegments(active, columnWidth);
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
     * The next height after {@code y} at which the bands beside the lines change: the lowest foot among those active
     * at {@code top} and below {@code y}, or the lowest top below {@code top}, whichever comes first (fop/CR-024
     * §11.8); a band's foot taken no lower than {@code foot}.
     * <p>Moved from {@code PageBreaker.nextObstacleEventAfter} (fop/CR-103), the body's foot passed in
     * (fop/CR-094).</p>
     * @param top the top the active bands begin at or above
     * @param y the height they end below
     * @param foot the foot below which no band is beside a line, and the height returned when nothing changes below
     * @return that height, or {@code foot} when nothing changes below
     */
    public int nextEvent(int top, int y, int foot) {
        int next = Integer.MAX_VALUE;
        for (int[] o : rows) {
            if (o[0] <= top && Math.min(o[1], foot) > y) {
                next = Math.min(next, Math.min(o[1], foot));
            } else if (o[0] > top) {
                next = Math.min(next, o[0]);
            }
        }
        if (next == Integer.MAX_VALUE) {
            next = foot;
        }
        return next;
    }

    /**
     * The room the bands leave a line {@code [top, top + height)} within its range {@code [from, to)}. A band counts
     * where the line's text crosses it, not its leading alone (fop/CR-024 §11.3): its top above the line's foot and
     * its foot below the line's top, as the static-content lines test it (fop/CR-087). The bands it crosses are
     * combined as {@link #active} combines the page's:
     * <ul>
     * <li>where none lets the lines run on both sides, or one clears the column, the line is one piece: each side's
     * intrusion is the largest of theirs, a band's start intrusion from its column's start and its end intrusion
     * from its column's end ({@link Obstacle#ROW_COLUMN_WIDTH}), each measured into the range. The piece is room
     * where no band clears and it is at least {@link Obstacle#MIN_ROOM} wide, the least a one-sided band leaves
     * (fop/CR-024 §11.20);</li>
     * <li>else the line is laid in the free segments beside them all ({@link #freeSegments}), within the range, each
     * at least {@link Obstacle#MIN_SEGMENT} wide (fop/CR-024 §12.3); the intrusions are the widest segment's, the
     * first of the widest on a tie.</li>
     * </ul>
     * {@code floor} raises the least room on either reading. A line crossing no band has the whole range, whatever
     * its width.
     * @param top the line's top, in the context
     * @param height the line's height: Word's line box where the line is not yet broken
     * @param from the range's start edge, in the context
     * @param to the range's end edge, in the context
     * @param floor the least room the line asks for, in millipoints: 0 for the bands' own least
     * @return the answer
     */
    public Room room(int top, int height, int from, int to, int floor) {
        List<int[]> crossing = new ArrayList<int[]>();
        int start = 0;
        int end = 0;
        int clears = 0;
        boolean bothSides = false;
        int columnWidth = 0;
        int next = -1;
        for (int[] o : rows) {
            if (top < o[1] && top + height > o[0]) {
                crossing.add(o);
                int column = o.length >= Obstacle.ROW_LENGTH ? o[Obstacle.ROW_COLUMN_WIDTH] : to;
                if (o[2] > 0) {
                    start = Math.max(start, o[2] - from);
                }
                if (o[3] > 0) {
                    end = Math.max(end, to - (column - o[3]));
                }
                clears = Math.max(clears, o[4]);
                if (o.length >= Obstacle.ROW_LENGTH && o[Obstacle.ROW_BOTH_SIDES] == 1) {
                    bothSides = true;
                    columnWidth = o[Obstacle.ROW_COLUMN_WIDTH];
                }
                next = next < 0 ? o[1] : Math.min(next, o[1]);
            }
        }
        if (crossing.isEmpty()) {
            return new Room(false, new int[] {from, to}, 0, 0, -1);
        }
        if (!bothSides || clears > 0) {
            int least = Math.max(Obstacle.MIN_ROOM, floor);
            boolean none = clears > 0 || (to - end) - (from + start) < least;
            return new Room(true, none ? new int[0] : new int[] {from + start, to - end}, start, end, next);
        }
        int least = Math.max(Obstacle.MIN_SEGMENT, floor);
        int[] free = freeSegments(crossing, columnWidth);
        List<Integer> edges = new ArrayList<Integer>();
        for (int i = 0; i < free.length; i += 2) {
            int s = Math.max(from, free[i]);
            int e = Math.min(to, free[i + 1]);
            if (e - s >= least) {
                edges.add(s);
                edges.add(e);
            }
        }
        if (edges.isEmpty()) {
            return new Room(true, new int[0], to - from, 0, next);
        }
        int[] segments = new int[edges.size()];
        for (int i = 0; i < segments.length; i++) {
            segments[i] = edges.get(i);
        }
        int widest = 0;
        for (int i = 2; i < segments.length; i += 2) {
            if (segments[i + 1] - segments[i] > segments[widest + 1] - segments[widest]) {
                widest = i;
            }
        }
        return new Room(true, segments, segments[widest] - from, to - segments[widest + 1], next);
    }

    /**
     * The free segments of a band's lines where an obstacle with text on both sides is among those beside them
     * (fop/CR-024 phase B): the column less the room of every obstacle with text on both sides, and less what the
     * side rule of every other one keeps the text out of (its intrusions), each segment at least
     * {@link Obstacle#MIN_SEGMENT} wide. Item 63's shape, two obstacles on opposite sides, leaves the segment between
     * them instead of a negative room.
     * <p>Moved from {@code Obstacle.freeSegments} (fop/CR-103).</p>
     *
     * @param active the rows of the obstacles beside the lines, at least one with text on both sides
     * @param columnWidth the column's width
     * @return the segments' start and end edges in the column, in order, in pairs; empty when none is wide enough
     */
    public static int[] freeSegments(List<int[]> active, int columnWidth) {
        List<int[]> free = new ArrayList<int[]>();
        free.add(new int[] {0, columnWidth});
        for (int[] o : active) {
            if (o.length >= Obstacle.ROW_LENGTH && o[Obstacle.ROW_BOTH_SIDES] == 1) {
                free = subtract(free, o[Obstacle.ROW_ROOM_START], o[Obstacle.ROW_ROOM_END]);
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
            if (f[1] - f[0] >= Obstacle.MIN_SEGMENT) {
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

    /**
     * The narrowing of the column an obstacle asks for, by its side rule, as the start and end intrusion
     * adjustments a side float sets: for {@code top-and-bottom} the whole column; for {@code square} the room
     * from the column's start edge to the obstacle's end, or from its start to the column's end edge, the lines
     * going on the other side; the whole column where the side the rule names has no room, so that the lines go
     * below (fop/CR-024 §11.4). {@code both} is laid as {@code largest} in phase A, which lays a line in one piece.
     * <p>Moved from {@code Obstacle.intrusionsIn} (fop/CR-103), the obstacle's wrap and side rule passed in.</p>
     *
     * @param wrap {@link Constants#EN_SQUARE} or {@link Constants#EN_TOP_AND_BOTTOM}
     * @param sides the side rule: {@link Constants#EN_BOTH}, {@link Constants#EN_LEFT}, {@link Constants#EN_RIGHT}
     *     or {@link Constants#EN_LARGEST}
     * @param roomStart the obstacle's room, start edge, relative to the column's start edge
     * @param roomEnd the obstacle's room, end edge, relative to the column's start edge
     * @param columnWidth the column's inline size
     * @return the start and end intrusion adjustments, or null when the obstacle lies outside the column
     */
    public static int[] intrusionsIn(int wrap, int sides, int roomStart, int roomEnd, int columnWidth) {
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
        if ((textAtStart ? freeStart : freeEnd) < Obstacle.MIN_ROOM) {
            // no room on the side the rule names: the lines go below, as for top-and-bottom (§11.4). A sliver
            // under a point is none: a letterhead table 0.25pt short of the column's end edge left lines of that
            // width beside it, and the flow's table laid there was lost (§11.20)
            return new int[] {columnWidth, 0};
        }
        return textAtStart ? new int[] {0, columnWidth - start} : new int[] {end, 0};
    }

    /**
     * What the bands leave a line: {@link BandGeometry#room}'s answer (fop/CR-103 §4.1).
     */
    public static final class Room {

        private final boolean beside;
        private final int[] segments;
        private final int startIntrusion;
        private final int endIntrusion;
        private final int next;

        private Room(boolean beside, int[] segments, int startIntrusion, int endIntrusion, int next) {
            this.beside = beside;
            this.segments = segments;
            this.startIntrusion = startIntrusion;
            this.endIntrusion = endIntrusion;
            this.next = next;
        }

        /** @return whether the line's text crosses a band */
        public boolean isBeside() {
            return beside;
        }

        /** @return whether the bands leave the line no room: no segment at least the least room */
        public boolean isNone() {
            return segments.length == 0;
        }

        /**
         * @return the free segments' start and end edges in the context, in order, in pairs: the whole range where
         *     the line crosses no band; empty where there is no room
         */
        public int[] getSegments() {
            return segments.clone();
        }

        /** @return the number of free segments */
        public int getSegmentCount() {
            return segments.length / 2;
        }

        /**
         * @return the line's start intrusion in one piece, from its range's start edge: the largest of the bands', or
         *     the widest segment's start; the range's width where both-sided bands leave no segment. Read whether or
         *     not there is room: the range less the two intrusions may be under the least room, or negative
         */
        public int getStartIntrusion() {
            return startIntrusion;
        }

        /** @return the line's end intrusion in one piece, from its range's end edge (see {@link #getStartIntrusion}) */
        public int getEndIntrusion() {
            return endIntrusion;
        }

        /**
         * @return the lowest foot among the bands the line crosses, the height at which they next change for it; -1
         *     where it crosses none
         */
        public int getNext() {
            return next;
        }
    }
}
