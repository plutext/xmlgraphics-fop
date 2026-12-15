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
 * Apache FOP 2.12: the band geometry taken into BandGeometry, its queries over hand-made rows (fop/CR-103). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.apache.fop.fo.Constants;

/**
 * {@link BandGeometry} (fop/CR-103 §4.1): the page breaker's two queries, {@link BandGeometry#active} and
 * {@link BandGeometry#nextEvent}, with the body's foot as their clip; and a line's {@link BandGeometry#room}, the
 * free segments of the line within its range, or none, with the bands' 1pt and 18pt least rooms and a floor. The
 * column is A4's less 72pt margins, 451.3pt; heights and widths are in millipoints.
 */
public class BandGeometryTestCase {

    private static final int COLUMN = 451300;

    /** the body's foot on A4 with 72pt margins */
    private static final int FOOT = 697900;

    /** a band whose lines run on the side its intrusions leave */
    private static int[] oneSided(int top, int foot, int startIntrusion, int endIntrusion) {
        return Obstacle.row(top, foot, new int[] {startIntrusion, endIntrusion}, false, 0, 0, false, COLUMN);
    }

    /** a band whose lines run on both sides of its room */
    private static int[] both(int top, int foot, int roomStart, int roomEnd) {
        return Obstacle.row(top, foot, new int[] {0, 0}, false, roomStart, roomEnd, true, COLUMN);
    }

    /** a band that clears the column */
    private static int[] clearing(int top, int foot) {
        return Obstacle.row(top, foot, new int[] {COLUMN, 0}, true, 0, COLUMN, false, COLUMN);
    }

    private static BandGeometry geometry(int[]... rows) {
        return new BandGeometry(new ArrayList<int[]>(Arrays.asList(rows)));
    }

    // ---- active: PageBreaker's activeObstaclesAt ----

    /** nothing begun at or above the top: nothing beside the lines */
    @Test
    public void activeIsNullWithoutABand() {
        assertNull(geometry().active(0, 0, FOOT));
        assertNull(geometry(oneSided(100000, 200000, 0, 300000)).active(50000, 50000, FOOT));
        // a band ended at or above the height is no longer beside the lines
        assertNull(geometry(oneSided(0, 100000, 0, 300000)).active(0, 100000, FOOT));
    }

    /** one-sided bands: each side's intrusion is the largest of theirs (fop/CR-024 §11.8) */
    @Test
    public void activeOneSidedTakesTheLargestOfEachSide() {
        BandGeometry g = geometry(oneSided(0, 100000, 50000, 0), oneSided(0, 80000, 30000, 20000));
        assertArrayEquals(new int[] {50000, 20000, 0}, g.active(0, 0, FOOT));
        // past the second band's foot the first is alone
        assertArrayEquals(new int[] {50000, 0, 0}, g.active(0, 80000, FOOT));
    }

    /** a clearing band clears, a band with text on both sides notwithstanding */
    @Test
    public void activeClearingBandClears() {
        assertArrayEquals(new int[] {COLUMN, 0, 1}, geometry(clearing(0, 100000)).active(0, 0, FOOT));
        assertArrayEquals(new int[] {COLUMN, 0, 1},
                geometry(both(0, 100000, 100000, 300000), clearing(0, 100000)).active(0, 0, FOOT));
    }

    /** text on both sides: the widest segment's intrusions, then the segments' count and edges (phase B) */
    @Test
    public void activeBothSidedGivesTheWidestSegment() {
        assertArrayEquals(new int[] {300000, 0, 0, 2, 0, 100000, 300000, COLUMN},
                geometry(both(0, 100000, 100000, 300000)).active(0, 0, FOOT));
        // a tie: the first of the widest
        assertArrayEquals(new int[] {0, 309650, 0, 2, 0, 141650, 309650, COLUMN},
                geometry(both(0, 100000, 141650, 309650)).active(0, 0, FOOT));
    }

    /** text on both sides with no segment of 18pt: the band clears the column */
    @Test
    public void activeBothSidedWithNoSegmentClears() {
        assertArrayEquals(new int[] {COLUMN, 0, 1},
                geometry(both(0, 100000, 10000, COLUMN - 10000)).active(0, 0, FOOT));
    }

    /** a band crossing the body's foot ends at it (fop/CR-094): nothing is beside the lines at the foot */
    @Test
    public void activeClippedAtTheFoot() {
        BandGeometry g = geometry(oneSided(600000, 900000, 0, 300000));
        assertArrayEquals(new int[] {0, 300000, 0}, g.active(600000, FOOT - 1, FOOT));
        assertNull(g.active(600000, FOOT, FOOT));
        // unclipped, the band would still be beside the lines there
        assertArrayEquals(new int[] {0, 300000, 0}, g.active(600000, FOOT, Integer.MAX_VALUE));
    }

    // ---- nextEvent: PageBreaker's nextObstacleEventAfter ----

    /** the lowest foot among those active, or the lowest top below, whichever comes first (§11.8) */
    @Test
    public void nextEventIsTheFirstFootOrTop() {
        BandGeometry g = geometry(oneSided(0, 300000, 0, 200000), oneSided(200000, 500000, 0, 100000));
        assertEquals(200000, g.nextEvent(0, 0, FOOT));
        assertEquals(300000, g.nextEvent(200000, 200000, FOOT));
        assertEquals(500000, g.nextEvent(300000, 300000, FOOT));
    }

    /** nothing changes below: the foot */
    @Test
    public void nextEventWithNothingBelowIsTheFoot() {
        assertEquals(FOOT, geometry().nextEvent(0, 0, FOOT));
        // a band ended above the height and begun above the top changes nothing
        assertEquals(FOOT, geometry(oneSided(0, 100000, 0, 200000)).nextEvent(0, 200000, FOOT));
    }

    /** a band's foot past the body's is taken at the body's (fop/CR-094) */
    @Test
    public void nextEventClippedAtTheFoot() {
        BandGeometry g = geometry(oneSided(600000, 900000, 0, 300000));
        assertEquals(FOOT, g.nextEvent(600000, 600000, FOOT));
        assertEquals(900000, g.nextEvent(600000, 600000, Integer.MAX_VALUE));
    }

    /** the rows are the caller's list, read as they stand when asked */
    @Test
    public void rowsReadAsTheyStand() {
        List<int[]> rows = new ArrayList<int[]>();
        BandGeometry g = new BandGeometry(rows);
        assertNull(g.active(0, 0, FOOT));
        int[] row = oneSided(0, 100000, 0, 200000);
        rows.add(row);
        assertArrayEquals(new int[] {0, 200000, 0}, g.active(0, 0, FOOT));
        rows.remove(row);
        assertNull(g.active(0, 0, FOOT));
    }

    // ---- room: a line's ----

    /** a line crossing no band has its whole range, whatever its width */
    @Test
    public void roomWithoutABandIsTheRange() {
        BandGeometry.Room room = geometry(oneSided(100000, 200000, 0, 300000)).room(0, 12000, 20000, 400000, 18000);
        assertFalse(room.isBeside());
        assertFalse(room.isNone());
        assertArrayEquals(new int[] {20000, 400000}, room.getSegments());
        assertEquals(0, room.getStartIntrusion());
        assertEquals(0, room.getEndIntrusion());
        assertEquals(-1, room.getNext());
        assertFalse(geometry().room(0, 12000, 0, 10000, 18000).isNone());
    }

    /** a band counts where the line's text crosses it: its top above the line's foot, its foot below the line's top */
    @Test
    public void roomCountsABandTheLineCrosses() {
        BandGeometry g = geometry(oneSided(100000, 200000, 0, 300000));
        assertFalse(g.room(88000, 12000, 0, COLUMN, 0).isBeside());
        assertTrue(g.room(88001, 12000, 0, COLUMN, 0).isBeside());
        assertTrue(g.room(199999, 12000, 0, COLUMN, 0).isBeside());
        assertFalse(g.room(200000, 12000, 0, COLUMN, 0).isBeside());
    }

    /** one-sided bands: one segment, each side's intrusion the largest of theirs, the next event the lowest foot */
    @Test
    public void roomOneSidedIsOnePiece() {
        BandGeometry g = geometry(oneSided(100000, 300000, 50000, 0), oneSided(100000, 200000, 30000, 151300),
                oneSided(400000, 500000, 0, 400000));
        BandGeometry.Room room = g.room(150000, 12000, 0, COLUMN, 0);
        assertTrue(room.isBeside());
        assertFalse(room.isNone());
        assertEquals(1, room.getSegmentCount());
        assertArrayEquals(new int[] {50000, 300000}, room.getSegments());
        assertEquals(50000, room.getStartIntrusion());
        assertEquals(151300, room.getEndIntrusion());
        assertEquals(200000, room.getNext());
    }

    /** the range within the column: the intrusions are measured into it */
    @Test
    public void roomOneSidedWithinItsRange() {
        BandGeometry.Room room = geometry(oneSided(0, 100000, 50000, 100000)).room(0, 12000, 20000, 400000, 0);
        assertArrayEquals(new int[] {50000, 351300}, room.getSegments());
        assertEquals(30000, room.getStartIntrusion());
        assertEquals(48700, room.getEndIntrusion());
        // an intrusion short of the range's edge doesn't reach it
        room = geometry(oneSided(0, 100000, 10000, 0)).room(0, 12000, 20000, 400000, 0);
        assertArrayEquals(new int[] {20000, 400000}, room.getSegments());
        assertEquals(0, room.getStartIntrusion());
    }

    /** a one-sided band leaves 1pt at the least (fop/CR-024 §11.20), the room under it none */
    @Test
    public void roomOneSidedLeastIsOnePoint() {
        BandGeometry g = geometry(oneSided(0, 100000, 300000, 0), oneSided(0, 100000, 0, 150300));
        BandGeometry.Room room = g.room(0, 12000, 0, COLUMN, 0);
        assertFalse(room.isNone());
        assertArrayEquals(new int[] {300000, 301000}, room.getSegments());
        room = geometry(oneSided(0, 100000, 300000, 0), oneSided(0, 100000, 0, 150301)).room(0, 12000, 0, COLUMN, 0);
        assertTrue(room.isBeside());
        assertTrue(room.isNone());
        assertEquals(0, room.getSegmentCount());
        // the one-piece reading is kept whatever room it leaves
        assertEquals(300000, room.getStartIntrusion());
        assertEquals(150301, room.getEndIntrusion());
        assertEquals(100000, room.getNext());
    }

    /** the floor raises the least room: an empty line asks for 18pt (fop/CR-103 §2.3) */
    @Test
    public void roomFloorRaisesTheLeast() {
        BandGeometry g = geometry(oneSided(0, 100000, 0, COLUMN - 10000));
        assertFalse(g.room(0, 12000, 0, COLUMN, 0).isNone());
        assertTrue(g.room(0, 12000, 0, COLUMN, 18000).isNone());
        assertFalse(g.room(0, 12000, 0, COLUMN, 10000).isNone());
    }

    /** a clearing band leaves no room */
    @Test
    public void roomClearingBandIsNone() {
        BandGeometry.Room room = geometry(clearing(0, 100000), both(0, 50000, 100000, 300000)).room(0, 12000, 0,
                COLUMN, 0);
        assertTrue(room.isBeside());
        assertTrue(room.isNone());
        assertEquals(50000, room.getNext());
    }

    /** text on both sides: the free segments, each at least 18pt (fop/CR-024 §12.3), the widest the intrusions */
    @Test
    public void roomBothSidedGivesTheSegments() {
        BandGeometry.Room room = geometry(both(0, 100000, 100000, 300000)).room(0, 12000, 0, COLUMN, 0);
        assertEquals(2, room.getSegmentCount());
        assertArrayEquals(new int[] {0, 100000, 300000, COLUMN}, room.getSegments());
        assertEquals(300000, room.getStartIntrusion());
        assertEquals(0, room.getEndIntrusion());
        // a gap under 18pt is none; 18pt is a segment
        assertArrayEquals(new int[] {309650, COLUMN},
                geometry(both(0, 100000, 17999, 309650)).room(0, 12000, 0, COLUMN, 0).getSegments());
        assertArrayEquals(new int[] {0, 18000, 309650, COLUMN},
                geometry(both(0, 100000, 18000, 309650)).room(0, 12000, 0, COLUMN, 0).getSegments());
        // the floor raises the 18pt
        assertArrayEquals(new int[] {309650, COLUMN},
                geometry(both(0, 100000, 18000, 309650)).room(0, 12000, 0, COLUMN, 20000).getSegments());
    }

    /** text on both sides within a range: a segment the range cuts under 18pt is none */
    @Test
    public void roomBothSidedWithinItsRange() {
        BandGeometry.Room room = geometry(both(0, 100000, 141650, 309650)).room(0, 12000, 130000, COLUMN, 0);
        assertArrayEquals(new int[] {309650, COLUMN}, room.getSegments());
        assertEquals(179650, room.getStartIntrusion());
        assertEquals(0, room.getEndIntrusion());
    }

    /** text on both sides with no segment of 18pt: none, the range cleared */
    @Test
    public void roomBothSidedWithNoSegmentIsNone() {
        BandGeometry.Room room = geometry(both(0, 100000, 10000, COLUMN - 10000)).room(0, 12000, 0, COLUMN, 0);
        assertTrue(room.isNone());
        assertEquals(COLUMN, room.getStartIntrusion());
        assertEquals(0, room.getEndIntrusion());
        assertEquals(100000, room.getNext());
    }

    /**
     * The static-content lines' reading (hook static-content-wrap, fop/CR-087), as it was before the geometry: each
     * side the largest of the intrusions of the bands the line's box crosses, or null.
     */
    private static int[] staticContentReading(List<int[]> bands, int top, int lineBox) {
        int[] in = null;
        for (int[] band : bands) {
            if (top < band[1] && top + lineBox > band[0]) {
                in = in == null ? new int[2] : in;
                in[0] = Math.max(in[0], band[2]);
                in[1] = Math.max(in[1], band[3]);
            }
        }
        return in;
    }

    /** the room read in one piece gives the static-content lines' intrusions, line by line, as before */
    @Test
    public void roomReadInOnePieceIsTheStaticContentReading() {
        List<int[]> rows = new ArrayList<int[]>();
        rows.add(oneSided(0, 40000, 0, 200000));
        rows.add(oneSided(30000, 90000, 120000, 0));
        rows.add(oneSided(60000, 70000, 0, 330000));
        rows.add(oneSided(100000, 100000, 0, 100000));
        rows.add(oneSided(110000, 160000, 451000, 0));
        BandGeometry g = new BandGeometry(rows);
        for (int top = -20000; top < 200000; top += 500) {
            for (int box = 1; box <= 30001; box += 6000) {
                int[] expected = staticContentReading(rows, top, box);
                BandGeometry.Room room = g.room(top, box, 0, COLUMN, 0);
                assertEquals(expected != null, room.isBeside());
                if (expected != null) {
                    assertArrayEquals(expected, new int[] {room.getStartIntrusion(), room.getEndIntrusion()});
                }
            }
        }
    }

    // ---- the combination, moved from Obstacle ----

    /** the side rule's intrusions in the column (fop/CR-024 §11.4, §11.20) */
    @Test
    public void intrusionsInBySideRule() {
        int sq = Constants.EN_SQUARE;
        assertNull(BandGeometry.intrusionsIn(sq, Constants.EN_LEFT, COLUMN, COLUMN + 1000, COLUMN));
        assertArrayEquals(new int[] {COLUMN, 0},
                BandGeometry.intrusionsIn(Constants.EN_TOP_AND_BOTTOM, Constants.EN_BOTH, 0, 100000, COLUMN));
        // the text to the left: the room from the object's start to the column's end
        assertArrayEquals(new int[] {0, COLUMN - 300000},
                BandGeometry.intrusionsIn(sq, Constants.EN_LEFT, 300000, 400000, COLUMN));
        // the text to the right: the room from the column's start to the object's end
        assertArrayEquals(new int[] {100000, 0},
                BandGeometry.intrusionsIn(sq, Constants.EN_RIGHT, 50000, 100000, COLUMN));
        // largest, and both as largest: the wider side, the start on a tie
        assertArrayEquals(new int[] {0, COLUMN - 300000},
                BandGeometry.intrusionsIn(sq, Constants.EN_LARGEST, 300000, 400000, COLUMN));
        assertArrayEquals(new int[] {100000, 0},
                BandGeometry.intrusionsIn(sq, Constants.EN_BOTH, 50000, 100000, COLUMN));
        assertArrayEquals(new int[] {0, COLUMN - 100000},
                BandGeometry.intrusionsIn(sq, Constants.EN_BOTH, 100000, COLUMN - 100000, COLUMN));
    }

    /** a sliver under 1pt on the side the rule names is no room: the band clears (fop/CR-024 §11.20) */
    @Test
    public void intrusionsInSliverUnderOnePointClears() {
        int sq = Constants.EN_SQUARE;
        assertArrayEquals(new int[] {COLUMN, 0},
                BandGeometry.intrusionsIn(sq, Constants.EN_RIGHT, 0, COLUMN - 999, COLUMN));
        assertArrayEquals(new int[] {COLUMN - 1000, 0},
                BandGeometry.intrusionsIn(sq, Constants.EN_RIGHT, 0, COLUMN - 1000, COLUMN));
        assertArrayEquals(new int[] {COLUMN, 0}, BandGeometry.intrusionsIn(sq, Constants.EN_LEFT, 999, 50000, COLUMN));
    }

    /** Obstacle's own forms read the geometry's */
    @Test
    public void obstacleDelegatesToTheGeometry() {
        Obstacle o = new Obstacle(null, false, 0, 300000, 100000, 50000, Constants.EN_SQUARE, Constants.EN_LARGEST,
                new int[] {0, 0, 9000, 9000});
        assertArrayEquals(BandGeometry.intrusionsIn(Constants.EN_SQUARE, Constants.EN_LARGEST, o.getRoomStart(),
                o.getRoomEnd(), COLUMN), o.intrusionsIn(o.getRoomStart(), o.getRoomEnd(), COLUMN));
        List<int[]> active = new ArrayList<int[]>();
        active.add(both(0, 100000, 141650, 309650));
        active.add(oneSided(0, 100000, 150000, 0));
        assertArrayEquals(BandGeometry.freeSegments(active, COLUMN), Obstacle.freeSegments(active, COLUMN));
    }
}
