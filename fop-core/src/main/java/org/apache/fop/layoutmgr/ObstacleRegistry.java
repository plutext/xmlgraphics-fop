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
 * Apache FOP 2.11: hook obstacles-in-the-line, the obstacles of a page-sequence, registered by the layout
 * managers that make them and taken up by the page breaker (fop/CR-024 phase A); an anchored obstacle's holder
 * read again after another band's foot (fop/CR-024 phase B); a drawing's obstacle found by its container, to draw it
 * where its band was settled (fop/CR-050); the obstacles listed for a list read on demand, and indexed by their
 * managers and the managers' ancestors, with a count of those pending, in place of scans of the whole registry
 * (fop/CR-099, CR-096 §6.1 (ii)); where a paragraph lay on its page when its first drawing was settled (fop/CR-101).
 * See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The obstacles of a page-sequence (hook obstacles-in-the-line, fop/CR-024 phase A). A layout manager that makes
 * an obstacle registers it when it makes its elements, before the page breaker has placed the box that holds it;
 * the page breaker, meeting a box, asks for the obstacles not yet started whose layout manager lies below one in
 * the box's position chain, since the container is laid out inside its wrapper and only the wrapper's box is in
 * the page's list.
 */
public final class ObstacleRegistry {

    private final List<Obstacle> obstacles = new ArrayList<Obstacle>();

    // fop/CR-099: the index. Each obstacle under its own manager, and under each of that manager's ancestors as
    // they were when it was registered, in the order of registration; and the number not started. Every query
    // answers as the scan of the whole registry in registration order did (the check mode runs both).
    private final Map<LayoutManager, Obstacle> byManager = new IdentityHashMap<LayoutManager, Obstacle>();
    private final Map<LayoutManager, List<Obstacle>> byAncestor = new IdentityHashMap<LayoutManager, List<Obstacle>>();
    private int pending;
    private final boolean check = "true".equals(System.getProperty(PageBreaker.ON_DEMAND_CHECK_PROPERTY));

    /**
     * Registers an obstacle. A layout manager whose elements are made again, after a float's edge or a change of
     * width, registers its obstacle again: the first registration stands, with what the page breaker did with it.
     * @param obstacle an obstacle made by a layout manager of this page-sequence
     */
    public void register(Obstacle obstacle) {
        LayoutManager lm = obstacle.getLayoutManager();
        if (byManager.containsKey(lm)) {
            return;
        }
        obstacles.add(obstacle);
        byManager.put(lm, obstacle);
        for (LayoutManager a = lm; a != null; a = a.getParent()) {
            List<Obstacle> held = byAncestor.get(a);
            if (held == null) {
                held = new ArrayList<Obstacle>(2);
                byAncestor.put(a, held);
            }
            held.add(obstacle);
        }
        if (!obstacle.isStarted()) {
            pending++;
        }
        obstacle.attach(this);
    }

    /** An obstacle registered here was started ({@code true}) or taken up again (fop/CR-099). */
    void startedChanged(boolean started) {
        pending += started ? -1 : 1;
    }

    /**
     * The obstacle a container registered (hook anchored-drawing-band, fop/CR-050): a drawing whose band was settled
     * on a page is drawn there.
     * @param layoutManager the container's layout manager
     * @return its obstacle, or null
     */
    public Obstacle of(LayoutManager layoutManager) {
        return byManager.get(layoutManager);
    }

    /**
     * The word processor's drawings settled on a page, in the order they were settled (fop/CR-050 §16).
     * @param page the page
     * @return the drawings
     */
    public List<Obstacle> settledOn(org.apache.fop.area.PageViewport page) {
        List<Obstacle> settled = new ArrayList<Obstacle>();
        for (Obstacle o : obstacles) {
            if (o.isWordBand() && o.getSettledPage() == page) {
                settled.add(o);
            }
        }
        return settled;
    }

    // fop/CR-101 (F3): where a paragraph holding a word processor's drawing lay on its page when its first drawing
    // was settled there: the page, the column's start and the holder's top in the page, the start intrusion then
    private final Map<LayoutManager, Object[]> paragraphOrigins = new IdentityHashMap<LayoutManager, Object[]>();

    /**
     * Records where a paragraph lies on a page as its first drawing there is settled (fop/CR-101, F3), as Word places
     * the paragraph's other boxes from it: before the bands its own drawings make move its lines across or down. The
     * first record on a page stands, as the drawing's own settling is done once.
     * @param paragraph the paragraph's layout manager
     * @param page the page
     * @param x the column's start edge in the page
     * @param y the top of the paragraph's holders in the page
     * @param startIntrusion the start intrusion then in force, an earlier band's or float's
     */
    public void settleParagraph(LayoutManager paragraph, org.apache.fop.area.PageViewport page, int x, int y,
            int startIntrusion) {
        Object[] known = paragraphOrigins.get(paragraph);
        if (known == null || known[0] != page) {
            paragraphOrigins.put(paragraph, new Object[] {page, x, y, startIntrusion});
        }
    }

    /**
     * @param paragraph a paragraph's layout manager
     * @param page the page being filled
     * @return the column's start, the holders' top and the start intrusion where the paragraph's first drawing was
     *     settled on this page, or null (fop/CR-101, F3)
     */
    public int[] paragraphOrigin(LayoutManager paragraph, org.apache.fop.area.PageViewport page) {
        Object[] known = paragraphOrigins.get(paragraph);
        if (known == null || known[0] != page) {
            return null;
        }
        return new int[] {(Integer) known[1], (Integer) known[2], (Integer) known[3]};
    }

    /** @return the obstacles registered, in order (fop/CR-099), not to be changed */
    public List<Obstacle> obstacles() {
        return java.util.Collections.unmodifiableList(obstacles);
    }

    /** @return whether any obstacle is registered and not yet started */
    public boolean hasPending() {
        if (check) {
            boolean scanned = false;
            for (Obstacle o : obstacles) {
                scanned |= !o.isStarted();
            }
            if (scanned != (pending > 0)) {
                throw new IllegalStateException("fop/CR-099 check: the pending count " + pending + " against the scan");
            }
        }
        return pending > 0;
    }

    /**
     * The first obstacle not yet started that a box holds: one whose layout manager is, or descends from, the
     * innermost layout manager of the box's position chain (the wrapper's, for a word processor's anchored
     * object). The outer managers of the chain, the flow's above all, are ancestors of every obstacle and
     * decide nothing.
     * @param position the box's position
     * @return the obstacle, or null
     */
    public Obstacle firstHeldBy(Position position) {
        if (obstacles.isEmpty() || position == null) {
            return null;
        }
        Obstacle found = null;
        List<Obstacle> held = byAncestor.get(leafOf(position));
        if (held != null) {
            for (Obstacle o : held) {
                if (!o.isStarted()) {
                    found = o;
                    break;
                }
            }
        }
        if (check) {
            Obstacle scanned = null;
            for (Obstacle o : obstacles) {
                if (!o.isStarted() && heldBy(position, o.getLayoutManager())) {
                    scanned = o;
                    break;
                }
            }
            if (scanned != found) {
                throw new IllegalStateException("fop/CR-099 check: firstHeldBy " + found + " against " + scanned);
            }
        }
        return found;
    }

    /**
     * The first obstacle taken up already whose holder a box is: the innermost layout manager of the box's position
     * chain is a block-container's, and the obstacle's layout manager is or descends from it. A box of the
     * paragraph itself holds its obstacle for {@link #firstHeldBy}, but is not its holder, and is not taken here
     * (fop/CR-024 phase B).
     * @param position the box's position
     * @return the obstacle, or null
     */
    public Obstacle startedHolderOf(Position position) {
        if (obstacles.isEmpty() || position == null) {
            return null;
        }
        LayoutManager leaf = null;
        for (Position p = position; p != null; p = next(p)) {
            if (p.getLM() != null) {
                leaf = p.getLM();
            }
        }
        if (!(leaf instanceof BlockContainerLayoutManager)) {
            return null;
        }
        Obstacle found = null;
        List<Obstacle> held = byAncestor.get(leaf);
        if (held != null) {
            for (Obstacle o : held) {
                if (o.isStarted()) {
                    found = o;
                    break;
                }
            }
        }
        if (check) {
            Obstacle scanned = null;
            for (Obstacle o : obstacles) {
                if (o.isStarted() && heldBy(position, o.getLayoutManager())) {
                    scanned = o;
                    break;
                }
            }
            if (scanned != found) {
                throw new IllegalStateException("fop/CR-099 check: startedHolderOf " + found + " against " + scanned);
            }
        }
        return found;
    }

    /** The innermost layout manager of a position's chain, or null. */
    private static LayoutManager leafOf(Position position) {
        LayoutManager leaf = null;
        for (Position p = position; p != null; p = next(p)) {
            if (p.getLM() != null) {
                leaf = p.getLM();
            }
        }
        return leaf;
    }

    private static boolean heldBy(Position position, LayoutManager obstacleLM) {
        LayoutManager leaf = null;
        for (Position p = position; p != null; p = next(p)) {
            if (p.getLM() != null) {
                leaf = p.getLM();
            }
        }
        if (leaf == null) {
            return false;
        }
        for (LayoutManager a = obstacleLM; a != null; a = a.getParent()) {
            if (a == leaf) {
                return true;
            }
        }
        return false;
    }

    /** The position wrapped by this one, or null at the end of the chain: a position may return itself. */
    private static Position next(Position p) {
        Position n = p.getPosition();
        return (n == p) ? null : n;
    }
}
