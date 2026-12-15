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
 * and what they leave that context's lines, owned by its layout manager (fop/CR-103). See README.md, "Changes from
 * Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.fop.fo.FONode;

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
 * <p>Increment 2.1 builds the context and the registration only. The rows stay empty: nothing yet places a
 * registered band in the context's coordinates, nor reads the geometry to narrow a line, so a container registered
 * here narrows nothing. That is increment 2.3's (§4.6), on the running height of increment 2.2 (§4.5).</p>
 */
public final class WrapContext {

    /** the layout manager that owns the context: a static content's (or, in phase 3, a table cell's) */
    private final LayoutManager owner;

    /** the bands' rows, in the context's coordinates; empty until increment 2.3 places them */
    private final List<int[]> rows = new ArrayList<int[]>();

    private final BandGeometry geometry = new BandGeometry(rows);

    /** the obstacles registered, in the order their containers were met, one per container's FO node */
    private final List<Obstacle> obstacles = new ArrayList<Obstacle>();

    // TODO fop/CR-103 increment 2.2 (§4.5): the running height, a stack of frames, each the partial lists of a manager
    // collecting children in this context, the junctions between them resolved as SpaceResolver resolves them.

    // TODO fop/CR-103 increment 2.4 (§4.8): the bands settled by pass 1, keyed by the container's FO node, which stays
    // the same across the layout managers made again for pass 2.

    /**
     * @param owner the layout manager that owns the context
     */
    public WrapContext(LayoutManager owner) {
        this.owner = owner;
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
     * Its top is from its holder's top, as CR-087 measures it; the context turns it into its own coordinates with
     * the holder's top once the running height is known (increment 2.2). A container met again, on layout managers
     * made again for the same FO node, replaces its earlier registration rather than adding another, which the page's
     * registry would (CR-096 §6.7).
     * @param obstacle the container's rectangle, its layout manager the container's
     */
    public void register(Obstacle obstacle) {
        FONode node = obstacle.getLayoutManager().getFObj();
        for (int i = 0; i < obstacles.size(); i++) {
            if (obstacles.get(i).getLayoutManager().getFObj() == node) {
                obstacles.set(i, obstacle);
                return;
            }
        }
        obstacles.add(obstacle);
    }

    /** @return the obstacles registered with the context, in the order their containers were met */
    List<Obstacle> getObstacles() {
        return Collections.unmodifiableList(obstacles);
    }
}
