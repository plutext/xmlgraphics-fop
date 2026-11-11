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
 * Apache FOP 2.12: hook obstacles-in-the-line, the free segments of a band with text on both sides of an obstacle
 * (fop/CR-024 phase B). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * {@link Obstacle#freeSegments}: the column less the rooms of the obstacles with text on both sides and less what
 * the side rule of the others keeps the text out of, each segment at least 18pt (Word's minimum, fop/CR-024 §12.3).
 */
public class ObstacleSegmentsTestCase {

    private static final int COLUMN = 451300;

    private static int[] both(int roomStart, int roomEnd) {
        return Obstacle.row(0, 100000, new int[] {0, 0}, false, roomStart, roomEnd, true, COLUMN);
    }

    private static int[] oneSided(int startIntrusion, int endIntrusion) {
        return Obstacle.row(0, 100000, new int[] {startIntrusion, endIntrusion}, false, 0, 0, false, COLUMN);
    }

    private static int[] segments(int[]... rows) {
        List<int[]> active = new ArrayList<int[]>(Arrays.asList(rows));
        return Obstacle.freeSegments(active, COLUMN);
    }

    /** a centred object: a segment on each side */
    @Test
    public void centredObjectLeavesTwoSegments() {
        assertArrayEquals(new int[] {0, 141650, 309650, COLUMN}, segments(both(141650, 309650)));
    }

    /** Word leaves a gap under 18pt empty; 18pt is a segment */
    @Test
    public void segmentUnderEighteenPointsIsNone() {
        assertArrayEquals(new int[] {309650, COLUMN}, segments(both(17999, 309650)));
        assertArrayEquals(new int[] {0, 18000, 309650, COLUMN}, segments(both(18000, 309650)));
    }

    /** both gaps under the minimum: no segment, the band clears */
    @Test
    public void noSegmentWhenBothGapsAreNarrow() {
        assertEquals(0, segments(both(10000, COLUMN - 10000)).length);
    }

    /** item 63's shape: two obstacles whose rooms overlap leave room only beyond both */
    @Test
    public void twoObstaclesLeaveTheRoomBeyondBoth() {
        assertArrayEquals(new int[] {350000, COLUMN}, segments(both(0, 250000), both(150000, 350000)));
    }

    /** an obstacle with a one-sided rule keeps the text out of what its intrusions cover */
    @Test
    public void oneSidedObstacleTakesItsIntrusions() {
        // a centred object with text on both sides, and a picture on the left whose rule keeps the text on its right
        assertArrayEquals(new int[] {309650, COLUMN},
                segments(both(141650, 309650), oneSided(150000, 0)));
    }

    /** a row with the room clamped to the column: an object hanging off the column's end leaves one segment */
    @Test
    public void roomClampedToTheColumn() {
        int[] row = Obstacle.row(0, 100000, new int[] {0, 0}, false, 300000, 600000, true, COLUMN);
        assertEquals(COLUMN, row[Obstacle.ROW_ROOM_END]);
        assertArrayEquals(new int[] {0, 300000}, segments(row));
    }
}
