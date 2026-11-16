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
 * Apache FOP 2.12: hook region-wrapped-shapes, a measured region's wrapped containers placed as the renderer places
 * them (fop/CR-048). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr;

import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.apache.fop.area.Block;
import org.apache.fop.area.BlockViewport;
import org.apache.fop.area.CTM;
import org.apache.fop.area.LineArea;
import org.apache.fop.area.Trait;
import org.apache.fop.traits.Visibility;

/**
 * Hook region-wrapped-shapes (fop/CR-048): the positioned containers marked with {@code fox:wrap} in a region's
 * static content, recorded while the region is measured (fop/CR-018), and placed afterwards by walking the scratch
 * block's areas with the arithmetic of the path-oriented renderers ({@code AbstractRenderer.renderBlocks} and
 * {@code renderBlock}, {@code AbstractPathOrientedRenderer.renderReferenceArea},
 * {@code IFRenderer.renderBlockViewport}). An absolute viewport is placed from the coordinate system its nearest
 * viewport or reference area established, not from the stacking position; a fixed one from the page.
 */
final class RegionShapes {

    /** A marked container, as its layout manager knew it. */
    static final class Shape {

        private final boolean fixed;

        private final int height;

        private final int[] distances;

        private final int wrap;

        private final int sides;

        private Shape(boolean fixed, int height, int[] distances, int wrap, int sides) {
            this.fixed = fixed;
            this.height = height;
            this.distances = distances;
            this.wrap = wrap;
            this.sides = sides;
        }

        /** @return whether the container is fixed, so placed in the page's coordinates */
        boolean isFixed() {
            return fixed;
        }

        /** @return the height of its border box, in millipoints */
        int getHeight() {
            return height;
        }

        /** @return its distances, before, after, start and end, in millipoints */
        int[] getDistances() {
            return distances;
        }

        /** @return its {@code fox:wrap} */
        int getWrap() {
            return wrap;
        }

        /** @return its {@code fox:wrap-sides} */
        int getSides() {
            return sides;
        }
    }

    /** A marked container's border box: its corner in the region viewport's coordinates, or the page's if fixed. */
    static final class Placed {

        private final Shape shape;

        private final int x;

        private final int y;

        private final int width;

        private Placed(Shape shape, int x, int y, int width) {
            this.shape = shape;
            this.x = x;
            this.y = y;
            this.width = width;
        }

        /** @return the container */
        Shape getShape() {
            return shape;
        }

        /** @return the border box's left */
        int getX() {
            return x;
        }

        /** @return the border box's top */
        int getY() {
            return y;
        }

        /** @return the border box's width */
        int getWidth() {
            return width;
        }
    }

    private final Map<LayoutManager, Shape> byManager = new IdentityHashMap<LayoutManager, Shape>();

    private final Map<BlockViewport, Shape> byArea = new IdentityHashMap<BlockViewport, Shape>();

    private List<Placed> placed;

    private AffineTransform state;

    private int currentIP;

    private int currentBP;

    private int containingIP;

    /**
     * Records a marked container once, by its layout manager.
     * @param lm its layout manager
     * @param area its viewport area
     * @param fixed whether it is fixed
     * @param height the height of its border box: the content's, a minimum included, with border and padding
     * @param distances its distances, before, after, start and end
     * @param wrap its {@code fox:wrap}
     * @param sides its {@code fox:wrap-sides}
     */
    void record(LayoutManager lm, BlockViewport area, boolean fixed, int height, int[] distances, int wrap,
            int sides) {
        if (byManager.containsKey(lm)) {
            return;
        }
        Shape shape = new Shape(fixed, height, distances, wrap, sides);
        byManager.put(lm, shape);
        byArea.put(area, shape);
    }

    /** @return whether nothing was recorded */
    boolean isEmpty() {
        return byArea.isEmpty();
    }

    /**
     * Places the recorded containers by walking the region's blocks as the renderer does.
     * @param blocks the blocks the region's static content laid out
     * @param borderPaddingBefore the region's border and padding before, where its stacked content begins
     * @param borderPaddingStart the region's border and padding at the start
     * @return each recorded container found, placed
     */
    List<Placed> place(List<?> blocks, int borderPaddingBefore, int borderPaddingStart) {
        placed = new ArrayList<Placed>();
        state = new AffineTransform();
        currentBP = borderPaddingBefore;
        currentIP = borderPaddingStart;
        containingIP = currentIP;
        walkBlocks(null, blocks);
        return placed;
    }

    private void walkBlocks(Block parent, List<?> blocks) {
        int saveIP = currentIP;
        if (parent != null && !parent.getTraitAsBoolean(Trait.IS_VIEWPORT_AREA)) {
            currentBP += parent.getBorderAndPaddingWidthBefore();
        }
        int contIP = currentIP;
        containingIP = currentIP;
        for (Object o : blocks) {
            if (o instanceof Block) {
                currentIP = contIP;
                containingIP = contIP;
                walkBlock((Block) o);
                containingIP = contIP;
            } else if (o instanceof LineArea) {
                // an inline-level container in a line is not reached (CR-048 §6)
                currentBP += ((LineArea) o).getAllocBPD();
            }
            currentIP = saveIP;
        }
    }

    private void walkBlock(Block block) {
        List<?> children = block.getChildAreas();
        if (block instanceof BlockViewport) {
            if (children != null) {
                walkViewport((BlockViewport) block, children);
            } else {
                currentBP += block.getAllocBPD();
            }
        } else if (block.getTraitAsBoolean(Trait.IS_REFERENCE_AREA)) {
            // a reference area (a table cell) establishes its own coordinates and does not advance the stacking
            int saveIP = currentIP;
            int saveBP = currentBP;
            AffineTransform saveState = state;
            AffineTransform at = new AffineTransform(state);
            at.translate(currentIP, currentBP);
            at.translate(block.getXOffset(), block.getYOffset());
            at.translate(0, block.getSpaceBefore());
            state = at;
            currentIP = 0;
            currentBP = 0;
            if (children != null) {
                walkBlocks(block, children);
            }
            state = saveState;
            currentIP = saveIP;
            currentBP = saveBP;
        } else {
            int saveIP = currentIP;
            int saveBP = currentBP;
            currentIP += block.getXOffset();
            currentBP += block.getYOffset();
            currentBP += block.getSpaceBefore();
            if (children != null && block.getTrait(Trait.VISIBILITY) != Visibility.HIDDEN) {
                walkBlocks(block, children);
            }
            if (block.getPositioning() == Block.ABSOLUTE) {
                currentBP = saveBP;
            } else {
                currentIP = saveIP;
                currentBP = saveBP + block.getAllocBPD();
            }
        }
    }

    private void walkViewport(BlockViewport bv, List<?> children) {
        int saveIP = currentIP;
        int saveBP = currentBP;
        AffineTransform saveState = state;
        int borderPaddingStart = bv.getBorderAndPaddingWidthStart();
        int borderPaddingBefore = bv.getBorderAndPaddingWidthBefore();
        if (bv.getPositioning() == Block.ABSOLUTE || bv.getPositioning() == Block.FIXED) {
            // "left" and "top" give the content rectangle's corner, from the state the nearest viewport or
            // reference area established; a fixed container breaks out to the page's
            AffineTransform position = (bv.getPositioning() == Block.FIXED)
                    ? new AffineTransform() : new AffineTransform(state);
            position.translate(bv.getXOffset(), bv.getYOffset());
            position.translate(-borderPaddingStart, -borderPaddingBefore);
            Shape shape = byArea.get(bv);
            if (shape != null) {
                Point2D corner = position.transform(new Point2D.Double(0, 0), null);
                placed.add(new Placed(shape, (int) Math.round(corner.getX()), (int) Math.round(corner.getY()),
                        bv.getIPD() + borderPaddingStart + bv.getBorderAndPaddingWidthEnd()));
            }
            AffineTransform content = new AffineTransform(position);
            content.translate(borderPaddingStart, borderPaddingBefore);
            if (bv.getCTM() != null) {
                content.concatenate(bv.getCTM().toAffineTransform());
            }
            state = content;
            currentIP = 0;
            currentBP = 0;
            walkBlocks(bv, children);
            state = saveState;
            currentIP = saveIP;
            currentBP = saveBP;
        } else {
            currentBP += bv.getSpaceBefore();
            CTM ctm = new CTM(containingIP, currentBP);
            if (bv.getCTM() != null) {
                ctm = ctm.multiply(bv.getCTM());
            }
            AffineTransform content = new AffineTransform(state);
            content.concatenate(ctm.toAffineTransform());
            state = content;
            currentIP = 0;
            currentBP = 0;
            walkBlocks(bv, children);
            state = saveState;
            currentIP = saveIP;
            currentBP = saveBP + bv.getAllocBPD();
        }
    }
}
