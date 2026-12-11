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
 * Apache FOP 2.12: hook anchor-positions, an empty fo:wrapper with an id and docx4j:anchor="true" is a comment's
 * anchor marker, whose box has no height (fop/CR-082). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.inline;

import java.util.Collections;
import java.util.List;

import org.apache.xmlgraphics.util.QName;

import org.apache.fop.area.Block;
import org.apache.fop.area.inline.InlineArea;
import org.apache.fop.fo.flow.Wrapper;
import org.apache.fop.layoutmgr.BlockLayoutManager;
import org.apache.fop.layoutmgr.BlockStackingLayoutManager;
import org.apache.fop.layoutmgr.KnuthBox;
import org.apache.fop.layoutmgr.KnuthSequence;
import org.apache.fop.layoutmgr.LayoutContext;
import org.apache.fop.layoutmgr.LeafPosition;
import org.apache.fop.layoutmgr.PositionIterator;
import org.apache.fop.layoutmgr.TraitSetter;
import org.apache.fop.layoutmgr.word.WordLayoutElementMapping;

/**
 * This is the layout manager for the fo:wrapper formatting object.
 */
public class WrapperLayoutManager extends LeafNodeLayoutManager {

    /**
     * Creates a new LM for fo:wrapper.
     * @param node the fo:wrapper
     */
    public WrapperLayoutManager(Wrapper node) {
        super(node);
        anchorMarker = node.hasId() && !node.hasChildren()
                && "true".equals(node.getForeignAttributes().get(ANCHOR));
    }

    /** docx4j:anchor, on an empty wrapper with an id: a comment's anchor marker (fop/CR-082). */
    private static final QName ANCHOR = new QName(WordLayoutElementMapping.URI, "docx4j",
            WordLayoutElementMapping.ANCHOR);

    private final boolean anchorMarker;

    /**
     * Hook anchor-positions (fop/CR-082): whether this wrapper is a comment's anchor marker, an empty
     * {@code fo:wrapper} with an id and {@code docx4j:anchor="true"}. Its zero-width box has no alignment context, so
     * that it adds nothing to its line's height: inside a run, the wrapper's own font would otherwise count.
     * @return true for a marker
     */
    public boolean isAnchorMarker() {
        return anchorMarker;
    }

    /** {@inheritDoc} */
    public InlineArea get(LayoutContext context) {
        // Create a zero-width, zero-height dummy area so this node can
        // participate in the ID handling. Otherwise, addId() wouldn't
        // be called. The area must also be added to the tree, because
        // determination of the X,Y position is done in the renderer.
        InlineArea area = new InlineArea();
        if (fobj.hasId()) {
            TraitSetter.setProducerID(area, fobj.getId());
        }
        return area;
    }

    /**
     * Add the area for this layout manager.
     * This adds the dummy area to the parent, *if* it has an id
     * - otherwise it serves no purpose.
     *
     * @param posIter the position iterator
     * @param context the layout context for adding the area
     */
    public void addAreas(PositionIterator posIter, LayoutContext context) {
        if (fobj.hasId()) {
            addId();
            if (parentLayoutManager instanceof BlockStackingLayoutManager
                    && !(parentLayoutManager instanceof BlockLayoutManager)) {
                Block helperBlock = new Block();
                helperBlock.setChangeBarList(getChangeBarList());
                TraitSetter.setProducerID(helperBlock, fobj.getId());
                parentLayoutManager.addChildArea(helperBlock);
            } else {
                InlineArea area = getEffectiveArea(context);
                area.setChangeBarList(getChangeBarList());
                parentLayoutManager.addChildArea(area);
            }
        }
        while (posIter.hasNext()) {
            posIter.next();
        }
    }

    /** {@inheritDoc} */
    protected void addId() {
        getPSLM().addIDToPage(fobj.getId());
    }

    public List<KnuthSequence> getNextKnuthElements(LayoutContext context, int alignment) {
        List<KnuthSequence> list = super.getNextKnuthElements(context, alignment);
        if (parentLayoutManager instanceof LineLayoutManager && !fobj.hasId() && fobj.hasChildren()) {
            return Collections.emptyList();
        }
        return list;
    }

    protected KnuthBox makeBox() {
        if (parentLayoutManager instanceof InlineLayoutManager || fobj.getUserAgent().isLegacyFoWrapper()) {
            if (anchorMarker) {
                // fop/CR-082: a comment's anchor marker inside a run has no height: a box with no alignment context
                // is left out of the line's height, in FOP's layout and in Word mode, where the wrapper's own font
                // (the run's parent's) raised the line. Directly in a block its box is the plain one below, which
                // has none either.
                return new KnuthInlineBox(0, null, notifyPos(new LeafPosition(this, 0)), false);
            }
            return super.makeBox();
        }
        return new KnuthBox(areaInfo.ipdArea.getOpt(), notifyPos(new LeafPosition(this, 0)), false);
    }
}
