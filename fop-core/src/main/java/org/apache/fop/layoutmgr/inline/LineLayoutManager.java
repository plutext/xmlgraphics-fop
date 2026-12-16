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

/* Modified by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived
 * from Apache FOP 2.11: hook inline-access, LineBreakPosition public with getters; and a nested block's positions
 * are not wrapped twice when line breaking runs again, and a line overflow is reported when there is no current child
 * (fop/CR-011); and a line that does not fit beside a side float is marked for the page breaking to set it below the
 * float (fop/CR-023). And hook obstacles-in-the-line, a break element of infinite penalty at the line boundaries
 * orphans and widows keep, where an obstacle's edge may lie (fop/CR-024 §11.4), or an offset float's (fop/CR-039).
 * And Word mode (fop/CR-031): the seams WordLineLayoutManager overrides, the Word lines' leading
 * glue and widows across soft returns in postProcessLineBreaks, and the manager's state package-private for that
 * subclass; a line CR-023 marks reports its overflow only when it is laid out unmoved (fop/CR-031 §10). And
 * first-line-indent-after-block: text-indent on the block's first line whatever block-level children precede the
 * inline content (fop/CR-035). And a break between two sequences of a paragraph reads on from there at a restart
 * (fop/CR-037). And hook obstacles-in-the-line, phase B: a visual line laid in the free segments beside an object
 * is one position, a LineBreakPosition holding its segments' lines, and one line area, and Word mode's seam for
 * whether a line's overflow is reported, and a line's first unbroken run measured (fop/CR-024 phase B). And a line
 * ends before its paragraph's closing elements wherever it breaks among them, so that no child is handed their null
 * position (fop/CR-042). And the width the paragraphs were last broken at, read by a column-balancing trial
 * (fop/CR-059). And a restart taken again at the same position, for an edge at the start of the list it began, cuts
 * the paragraphs as they were before it (fop/CR-060). And Word mode's seam at the start of each breaking pass, where
 * the soft-return merge's indexes of the pass before are cleared (fop/CR-066). And Word mode's seams for a line
 * WordPerfect justification squeezes: its ratio from its spaces' share, its letters' share carried to its areas, and
 * no overflow reported within the squeeze (fop/CR-071). And hook anchor-lines, a block's docx4j:change-mark on its last
 * line (fop/CR-088). And Word mode's seam for a line whose stretch a table-of-contents leader takes alone, its text
 * kept at its width (fop/CR-091). And, in a page-sequence with obstacles, the lines of a paragraph laid before a
 * restart counted toward its orphans (fop/CR-098). And a line placed in a segment with the band intrusions its area
 * keeps given, a wrap context's being none (fop/CR-103). And a Word-mode line whose leading goes below its box marked
 * so on its position, for the page breaker's foot test (fop/CR-104). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.inline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.fop.area.Area;
import org.apache.fop.area.LineArea;
import org.apache.fop.area.Trait;
import org.apache.fop.area.inline.InlineArea;
import org.apache.fop.complexscripts.bidi.BidiResolver;
import org.apache.fop.datatypes.Length;
import org.apache.fop.datatypes.Numeric;
import org.apache.fop.fo.Constants;
import org.apache.fop.fo.flow.Block;
import org.apache.fop.fo.properties.CommonHyphenation;
import org.apache.fop.fo.properties.KeepProperty;
import org.apache.fop.fonts.Font;
import org.apache.fop.fonts.FontInfo;
import org.apache.fop.fonts.FontTriplet;
import org.apache.fop.hyphenation.Hyphenation;
import org.apache.fop.hyphenation.Hyphenator;
import org.apache.fop.layoutmgr.Adjustment;
import org.apache.fop.layoutmgr.BlockLayoutManager;
import org.apache.fop.layoutmgr.BlockLevelLayoutManager;
import org.apache.fop.layoutmgr.BreakElement;
import org.apache.fop.layoutmgr.BreakingAlgorithm;
import org.apache.fop.layoutmgr.ElementListObserver;
import org.apache.fop.layoutmgr.FloatContentLayoutManager;
import org.apache.fop.layoutmgr.FootenoteUtil;
import org.apache.fop.layoutmgr.FootnoteBodyLayoutManager;
import org.apache.fop.layoutmgr.InlineKnuthSequence;
import org.apache.fop.layoutmgr.Keep;
import org.apache.fop.layoutmgr.KnuthBlockBox;
import org.apache.fop.layoutmgr.KnuthBox;
import org.apache.fop.layoutmgr.KnuthElement;
import org.apache.fop.layoutmgr.KnuthGlue;
import org.apache.fop.layoutmgr.KnuthPenalty;
import org.apache.fop.layoutmgr.KnuthPossPosIter;
import org.apache.fop.layoutmgr.KnuthSequence;
import org.apache.fop.layoutmgr.LayoutContext;
import org.apache.fop.layoutmgr.LayoutManager;
import org.apache.fop.layoutmgr.LeafPosition;
import org.apache.fop.layoutmgr.ListElement;
import org.apache.fop.layoutmgr.NonLeafPosition;
import org.apache.fop.layoutmgr.PageSequenceLayoutManager;
import org.apache.fop.layoutmgr.Position;
import org.apache.fop.layoutmgr.PositionIterator;
import org.apache.fop.layoutmgr.SpaceSpecifier;
import org.apache.fop.layoutmgr.word.LeadingGlue;
import org.apache.fop.traits.MinOptMax;

/**
 * LayoutManager for lines. It builds one or more lines containing
 * inline areas generated by its sub layout managers.
 * A break is found for each line which may contain one of more
 * breaks from the child layout managers.
 * Once a break is found then it is return for the parent layout
 * manager to handle.
 * When the areas are being added to the page this manager
 * creates a line area to contain the inline areas added by the
 * child layout managers.
 */
public class LineLayoutManager extends InlineStackingLayoutManager
                               implements BlockLevelLayoutManager {

    /**
     * this constant is used to create elements when text-align is center:
     * every TextLM descendant of LineLM must use the same value,
     * otherwise the line breaking algorithm does not find the right
     * break point
     */
    public static final int DEFAULT_SPACE_WIDTH = 3336;

    /**
     * logging instance
     */
    private static Log log = LogFactory.getLog(LineLayoutManager.class);

    // the state below is package-private (private in Apache FOP) for WordLineLayoutManager (fop/CR-031)
    final Block fobj;
    boolean isFirstInBlock;

    /**
     * Private class to store information about inline breaks.
     * Each value holds the start and end indexes into a List of
     * inline break positions.
     */
    public static class LineBreakPosition extends LeafPosition {
        private final int parIndex; // index of the Paragraph this Position refers to
        private final int startIndex; //index of the first element this Position refers to
        private final int availableShrink;
        private final int availableStretch;
        private final int difference;
        private final double dAdjust; // Percentage to adjust (stretch or shrink)
        private final double ipdAdjust; // Percentage to adjust (stretch or shrink)
        private final int startIndent;
        private final int endIndent;
        private final int lineHeight;
        private final int lineWidth;
        private final int spaceBefore;
        private final int spaceAfter;
        private final int baseline;
        /** fop/CR-023: the line's content did not fit beside a side float but would fit the column without it */
        private boolean overflowsBesideFloat;
        /** fop/CR-031 §10: a marked line's overflow, reported when the line is laid out as it is */
        int overflowToReport;
        /** fop/CR-031 §10: the marked line's number in its paragraph, for that report */
        int overflowLine;
        /** fop/CR-071: what the line's letters give up, beyond its spaces, where WordPerfect justification squeezes
         *  it (millipoints) */
        int letterSqueeze;
        /** fop/CR-104: the line's box leaves its space-after out, which follows the break after it as leading glue
         *  (Word mode), so the box begins at the line's top as a word processor draws it */
        private boolean leadingOutOfBox;

        /**
         * docx4j-fo-renderer hook {@code inline-access}: public, so that a consumer's line
         * manager can make its own line break positions.
         *
         * @param lm the line layout manager
         * @param index the paragraph index
         * @param startIndex the first element
         * @param breakIndex the break element
         * @param shrink the available shrink
         * @param stretch the available stretch
         * @param diff the difference
         * @param ipdA the ipd adjustment ratio
         * @param adjust the adjustment ratio
         * @param si the start indent
         * @param ei the end indent
         * @param lh the line height
         * @param lw the line width
         * @param sb the space before
         * @param sa the space after
         * @param bl the baseline
         */
        public LineBreakPosition(LayoutManager lm, int index, int startIndex, int breakIndex,
                int shrink, int stretch, int diff, double ipdA, double adjust, int si,
                int ei, int lh, int lw, int sb, int sa, int bl) {
            super(lm, breakIndex);
            availableShrink = shrink;
            availableStretch = stretch;
            difference = diff;
            parIndex = index;
            this.startIndex = startIndex;
            ipdAdjust = ipdA;
            dAdjust = adjust;
            startIndent = si;
            endIndent = ei;
            lineHeight = lh;
            lineWidth = lw;
            spaceBefore = sb;
            spaceAfter = sa;
            baseline = bl;
        }

        // docx4j-fo-renderer hook inline-access: the position's fields, read by a consumer's line manager

        /** @return the paragraph index */
        public int getParIndex() {
            return parIndex;
        }

        /** @return the first element */
        public int getStartIndex() {
            return startIndex;
        }

        /** @return the available shrink */
        public int getAvailableShrink() {
            return availableShrink;
        }

        /** @return the available stretch */
        public int getAvailableStretch() {
            return availableStretch;
        }

        /** @return the difference */
        public int getDifference() {
            return difference;
        }

        /** @return the adjustment ratio */
        public double getDAdjust() {
            return dAdjust;
        }

        /** @return the ipd adjustment ratio */
        public double getIpdAdjust() {
            return ipdAdjust;
        }

        /** @return the start indent */
        public int getStartIndent() {
            return startIndent;
        }

        /** @return the end indent */
        public int getEndIndent() {
            return endIndent;
        }

        /** @return the line height */
        public int getLineHeight() {
            return lineHeight;
        }

        /** @return the line width */
        public int getLineWidth() {
            return lineWidth;
        }

        /** @return the space before */
        public int getSpaceBefore() {
            return spaceBefore;
        }

        /** @return the space after */
        public int getSpaceAfter() {
            return spaceAfter;
        }

        /** @return the baseline */
        /** @return whether the line's content did not fit beside a side float but would fit without it (fop/CR-023) */
        public boolean overflowsBesideFloat() {
            return overflowsBesideFloat;
        }

        /** @param overflows whether the line's content did not fit beside a side float but would fit without it */
        public void setOverflowsBesideFloat(boolean overflows) {
            overflowsBesideFloat = overflows;
        }

        /**
         * Whether the line's box leaves its space-after out (fop/CR-104): Word mode's line manager makes the box
         * Word's line box, the text with the font's line gap, and emits the auto multiple's extra, the line's
         * space-after, after the break that follows it as a {@link LeadingGlue}. Such a box begins at the line's top
         * as a word processor draws the line. FOP's own lines keep their space-after in the box.
         * @return whether the space-after is out of the line's box
         */
        public boolean isLeadingOutOfBox() {
            return leadingOutOfBox;
        }

        public int getBaseline() {
            return baseline;
        }

    }

    /**
     * A line broken in one of a band's free segments and placed there (fop/CR-024 phase B): it keeps the segment's
     * start, from the line manager's content start, and width, and the band's intrusions it was broken under, for
     * the areas, which are made in a later pass.
     */
    public static final class PlacedLineBreakPosition extends LineBreakPosition {
        private final int segmentStart;
        private final int bandStartIntrusion;
        private final int bandEndIntrusion;

        private PlacedLineBreakPosition(LayoutManager lm, LineBreakPosition l, int si, int width, int segmentStart,
                int bandStartIntrusion, int bandEndIntrusion) {
            super(lm, l.parIndex, l.startIndex, l.getLeafPos(), l.availableShrink, l.availableStretch,
                    l.difference, l.ipdAdjust, l.dAdjust, si, l.endIndent, l.lineHeight, width, l.spaceBefore,
                    l.spaceAfter, l.baseline);
            this.letterSqueeze = l.letterSqueeze;
            this.segmentStart = segmentStart;
            this.bandStartIntrusion = bandStartIntrusion;
            this.bandEndIntrusion = bandEndIntrusion;
        }
    }

    /**
     * A visual line laid in the free segments beside an object (hook obstacles-in-the-line, fop/CR-024 phase B):
     * one position holding the lines its segments were broken into, in order, so that the page breaker, which knows
     * a line by its position being a LineBreakPosition (PageBreakingAlgorithm.lineOf), sees one line, as tall as its
     * tallest segment, and the areas are one line area with a space across each gap. Its element range runs from its
     * first segment's first element to its last segment's break.
     */
    public static final class SegmentedLineBreakPosition extends LineBreakPosition {
        private final List<LineBreakPosition> segments;

        private SegmentedLineBreakPosition(LayoutManager lm, List<LineBreakPosition> segments, int lineHeight,
                int spaceBefore, int spaceAfter, int baseline) {
            super(lm, segments.get(0).parIndex, segments.get(0).startIndex,
                    segments.get(segments.size() - 1).getLeafPos(), 0, 0, 0, 1.0, 0.0,
                    segments.get(0).startIndent, 0, lineHeight, segments.get(0).lineWidth, spaceBefore, spaceAfter,
                    baseline);
            this.segments = segments;
            for (LineBreakPosition segment : segments) {
                if (segment.overflowsBesideFloat()) {
                    setOverflowsBesideFloat(true);
                    overflowToReport = Math.max(overflowToReport, segment.overflowToReport);
                    overflowLine = segment.overflowLine;
                }
            }
        }

        /** @return the lines of the visual line's segments, in order */
        public List<LineBreakPosition> getSegments() {
            return java.util.Collections.unmodifiableList(segments);
        }
    }

    /**
     * A line broken in one of a band's free segments, placed there (fop/CR-024 phase B): its start moved by the
     * segment's offset from the line manager's content start, less a hanging first-line indent the segment does not
     * carry, and its width the segment's.
     * @param l the line as broken
     * @param offset the segment's start, from the content start
     * @param width the segment's width
     * @param dropIndent the first-line indent to take back off its start, or 0
     * @return the line placed in its segment
     */
    LineBreakPosition placedInSegment(LineBreakPosition l, int offset, int width, int dropIndent) {
        return placedInSegment(l, offset, width, dropIndent, getPSLM().getStartIntrusionAdjustment(),
                getPSLM().getEndIntrusionAdjustment());
    }

    /**
     * A line broken in one of a band's free segments, placed there, with the band's intrusions its area keeps
     * (fop/CR-103 §4.6): the page's in the body, where the block was narrowed to the widest segment; none in a wrap
     * context, where the block isn't narrowed and the page's intrusions, read while a region is laid out at the
     * page's end, are no band of the context's.
     * @param l the line as broken
     * @param offset the segment's start, from the content start
     * @param width the segment's width
     * @param dropIndent the first-line indent to take back off its start, or 0
     * @param bandStartIntrusion the start intrusion the block was narrowed by
     * @param bandEndIntrusion the end intrusion the block was narrowed by
     * @return the line placed in its segment
     */
    LineBreakPosition placedInSegment(LineBreakPosition l, int offset, int width, int dropIndent,
            int bandStartIntrusion, int bandEndIntrusion) {
        LineBreakPosition p = new PlacedLineBreakPosition(this, l, l.startIndent + offset - dropIndent, width, offset,
                bandStartIntrusion, bandEndIntrusion);
        p.setOverflowsBesideFloat(l.overflowsBesideFloat);
        p.overflowToReport = l.overflowToReport;
        p.overflowLine = l.overflowLine;
        return p;
    }

    /**
     * Merges the lines of a band's segments into visual lines (fop/CR-024 phase B): {@code visualLines[i]} names the
     * visual line of {@code lines.get(i)}, ascending. A visual line of one segment stays as it is. The merged line's
     * text sits on one baseline, the lowest of its segments', and it is as tall as that baseline and the deepest
     * segment below it make it, its space before and after the largest.
     * @param lines the segments' lines, in order
     * @param visualLines the visual line of each
     * @return the visual lines
     */
    /**
     * @param line a visual line
     * @return its segments' lines, or itself where it is one piece
     */
    static List<LineBreakPosition> segmentsOf(LineBreakPosition line) {
        if (line instanceof SegmentedLineBreakPosition) {
            return ((SegmentedLineBreakPosition) line).segments;
        }
        return java.util.Collections.singletonList(line);
    }

    List<LineBreakPosition> mergeSegmentLines(List<LineBreakPosition> lines, int[] visualLines) {
        List<LineBreakPosition> out = new ArrayList<LineBreakPosition>();
        int i = 0;
        while (i < lines.size()) {
            int j = i + 1;
            while (j < lines.size() && visualLines[j] == visualLines[i]) {
                j++;
            }
            if (j - i == 1) {
                out.add(lines.get(i));
            } else {
                List<LineBreakPosition> group = new ArrayList<LineBreakPosition>(lines.subList(i, j));
                int baseline = 0;
                int below = 0;
                int spaceBefore = 0;
                int spaceAfter = 0;
                for (LineBreakPosition l : group) {
                    baseline = Math.max(baseline, l.baseline);
                    below = Math.max(below, l.lineHeight - l.baseline);
                    spaceBefore = Math.max(spaceBefore, l.spaceBefore);
                    spaceAfter = Math.max(spaceAfter, l.spaceAfter);
                }
                out.add(new SegmentedLineBreakPosition(this, group, baseline + below, spaceBefore, spaceAfter,
                        baseline));
            }
            i = j;
        }
        return out;
    }


    int bidiLevel = -1;
    int textAlignment = EN_JUSTIFY;
    int textAlignmentLast;
    int effectiveAlignment;
    Length textIndent;
    Length lastLineEndIndent;
    CommonHyphenation hyphenationProperties;
    Numeric hyphenationLadderCount;
    int wrapOption = EN_WRAP;
    int whiteSpaceTreament;
    //private LayoutProps layoutProps;

    final Length lineHeight;
    final int lead;
    final int follow;
    AlignmentContext alignmentContext;

    int baselineOffset = -1;

    List<KnuthSequence> knuthParagraphs;

    /** The position this manager last restarted at, and its paragraphs and their elements before that restart cut
     *  them (fop/CR-060). */
    private LeafPosition lastRestart;
    private List<KnuthSequence> parsBeforeLastRestart;
    private List<List<ListElement>> elementsBeforeLastRestart;
    /** The lines of the first paragraph laid before the restart these elements were made from, counted toward its
     *  orphans (fop/CR-098); 0 for a read from the start. */
    private int linesBeforeRestart;

    LineLayoutPossibilities lineLayouts;
    LineLayoutPossibilities[] lineLayoutsList;
    int ipd;
    /**
     * When layout must be re-started due to a change of IPD, there is no need
     * to perform hyphenation on the remaining Knuth sequence once again.
     */
    boolean hyphenationPerformed;

    /**
     * This class is used to remember
     * which was the first element in the paragraph
     * returned by each LM.
     */
    private static final class Update {
        private final InlineLevelLayoutManager inlineLM;
        private final int firstIndex;

        private Update(InlineLevelLayoutManager lm, int index) {
            inlineLM = lm;
            firstIndex = index;
        }
    }

    // this class represents a paragraph
    static class Paragraph extends InlineKnuthSequence {

        private static final long serialVersionUID = 5862072380375189105L;

        /** Number of elements to ignore at the beginning of the list. */
        int ignoreAtStart;
        /** Number of elements to ignore at the end of the list. */
        int ignoreAtEnd;

        // space at the end of the last line (in millipoints)
        MinOptMax lineFiller;
        final int textAlignment;
        /** Not final in Word mode (fop/CR-031): a paragraph which ends at a soft return has its last line justified,
         *  which is known only when the break's block sequence arrives ({@link #justifyLastLine()}). */
        int textAlignmentLast;
        final int textIndent;
        final int lastLineEndIndent;
        // the LM which created the paragraph
        final LineLayoutManager layoutManager;

        Paragraph(LineLayoutManager llm, int alignment, int alignmentLast,
                         int indent, int endIndent) {
            super();
            layoutManager = llm;
            textAlignment = alignment;
            textAlignmentLast = alignmentLast;
            textIndent = indent;
            lastLineEndIndent = endIndent;
        }

        /** Word mode (fop/CR-031): this paragraph ends at a soft return, so Word justifies its last line. Called
         *  before {@link #endSequence()}, which puts the filler glue in for a last line that is not justified. */
        void justifyLastLine() {
            textAlignmentLast = EN_JUSTIFY;
        }

        /** @return the paragraph's own text-align-last, the block's but where {@link #justifyLastLine()} set it */
        int textAlignmentLast() {
            return textAlignmentLast;
        }

        @Override
        public void startSequence() {
            // set the minimum amount of empty space at the end of the
            // last line
            if (textAlignment == EN_CENTER) {
                lineFiller = MinOptMax.getInstance(lastLineEndIndent);
            } else {
                lineFiller = MinOptMax.getInstance(lastLineEndIndent, lastLineEndIndent,
                        layoutManager.ipd);
            }

            // add auxiliary elements at the beginning of the paragraph
            if (textAlignment == EN_CENTER && textAlignmentLast != EN_JUSTIFY) {
                this.add(new KnuthGlue(0, 3 * DEFAULT_SPACE_WIDTH, 0,
                                       null, false));
                ignoreAtStart++;
            }

            // add the element representing text indentation
            // at the beginning of the first paragraph
            if (layoutManager.isFirstInBlock && layoutManager.knuthParagraphs.size() == 0
                        && textIndent != 0) {
                this.add(new KnuthInlineBox(textIndent, null,
                                      null, false));
                ignoreAtStart++;
            }
        }

        public void endParagraph() {
            KnuthSequence finishedPar = this.endSequence();
            if (finishedPar != null) {
                layoutManager.knuthParagraphs.add(finishedPar);
            }
        }

        @Override
        public KnuthSequence endSequence() {
            if (this.size() > ignoreAtStart) {
                if (textAlignment == EN_CENTER
                    && textAlignmentLast != EN_JUSTIFY) {
                    this.add(new KnuthGlue(0, 3 * DEFAULT_SPACE_WIDTH, 0,
                                           null, false));
                    this.add(new KnuthPenalty(lineFiller.getOpt(), -KnuthElement.INFINITE,
                                              false, null, false));
                    ignoreAtEnd = 2;
                } else if (textAlignmentLast != EN_JUSTIFY) {
                    // add the elements representing the space
                    // at the end of the last line
                    // and the forced break
                    this.add(new KnuthPenalty(0, KnuthElement.INFINITE,
                                              false, null, false));
                    this.add(new KnuthGlue(0,
                            lineFiller.getStretch(),
                            lineFiller.getShrink(), null, false));
                    this.add(new KnuthPenalty(lineFiller.getOpt(), -KnuthElement.INFINITE,
                                              false, null, false));
                    ignoreAtEnd = 3;
                } else {
                    // add only the element representing the forced break
                    this.add(new KnuthPenalty(lineFiller.getOpt(), -KnuthElement.INFINITE,
                                              false, null, false));
                    ignoreAtEnd = 1;
                }
                return this;
            } else {
                this.clear();
                return null;
            }
        }

        /**
         * @return true if the sequence contains a box
         */
        public boolean containsBox() {
            for (Object o : this) {
                KnuthElement el = (KnuthElement) o;
                if (el.isBox()) {
                    return true;
                }
            }
            return false;
        }
    }

    // package-private, with its state, for WordLineLayoutManager's greedy breaker (fop/CR-031)
    class LineBreakingAlgorithm extends BreakingAlgorithm {
        final LineLayoutManager thisLLM;
        final int pageAlignment;
        int activePossibility;
        int addedPositions;
        final int textIndent;
        final int lineHeight;
        final int lead;
        final int follow;
        private static final double MAX_DEMERITS = 10e6;

        public LineBreakingAlgorithm(int pageAlign, int textAlign, int textAlignLast, int indent, int fillerWidth,
                int lh, int ld, int fl, boolean first, int maxFlagCount, LineLayoutManager llm) {
            super(textAlign, textAlignLast, first, false, maxFlagCount);
            pageAlignment = pageAlign;
            textIndent = indent;
            lineHeight = lh;
            lead = ld;
            follow = fl;
            thisLLM = llm;
            activePossibility = -1;
        }

        @Override
        public void updateData1(int lineCount, double demerits) {
            lineLayouts.addPossibility(lineCount, demerits);
            if (log.isTraceEnabled()) {
                log.trace("Layout possibility in " + lineCount + " lines; break at position:");
            }
        }

        @Override
        public void updateData2(KnuthNode bestActiveNode,
                                KnuthSequence par,
                                int total) {
            // compute indent and adjustment ratio, according to
            // the value of text-align and text-align-last
            int startIndent;
            int endIndent;
            int difference = bestActiveNode.difference;
            int textAlign = (bestActiveNode.line < total) ? alignment : alignmentLast;
            // Word mode (fop/CR-031): a line with a tab on it is aligned as its tab stop says, by the width
            // without the tab's overhang past the line; elsewhere these are the alignment and difference above
            int alignDifference = lineAlignDifference(bestActiveNode, par, difference);
            textAlign = lineTextAlign(bestActiveNode, par, textAlign);

            switch (textAlign) {
            case Constants.EN_START:
                startIndent = 0;
                endIndent = difference > 0 ? difference : 0;
                break;
            case Constants.EN_END:
                startIndent = alignDifference;
                endIndent = 0;
                break;
            case Constants.EN_CENTER:
                startIndent = alignDifference / 2;
                endIndent = startIndent;
                break;
            default:
            case Constants.EN_JUSTIFY:
                startIndent = 0;
                endIndent = 0;
                break;
            }

            /*
            startIndent += (textAlign == Constants.EN_CENTER)
                      ? difference / 2 : (textAlign == Constants.EN_END) ? difference : 0;
            */
            startIndent += (bestActiveNode.line == 1 && indentFirstPart && isFirstInBlock)
                      ? textIndent : 0;

            double ratio = (textAlign == Constants.EN_JUSTIFY
                || difference < 0 && -difference <= bestActiveNode.availableShrink)
                        ? bestActiveNode.adjustRatio : 0;

            // add nodes at the beginning of the list, as they are found
            // backwards, from the last one to the first one

            // the first time this method is called, initialize activePossibility
            if (activePossibility == -1) {
                activePossibility = 0;
                addedPositions = 0;
            }

            if (addedPositions == lineLayouts.getLineCount(activePossibility)) {
                activePossibility++;
                addedPositions = 0;
            }

            int firstElementIndex = bestActiveNode.line > 1 ? bestActiveNode.previous.position + 1 : 0;
            // Word mode (fop/CR-071): a line WordPerfect justification squeezes takes its spaces' share through the
            // ratio, whatever its alignment, and the rest from its letters, which the glue's shrink does not count
            int letterSqueeze = 0;
            if (difference < 0 && isSqueezedLine(bestActiveNode)) {
                int shrink = bestActiveNode.availableShrink - (addedPositions > 0 ? 0
                        : ((Paragraph) par).lineFiller.getShrink());
                int spaces = Math.max(0, Math.min(Math.min(-difference, shrink),
                        spaceSqueeze(par, firstElementIndex, bestActiveNode.position)));
                ratio = shrink > 0 ? -(double) spaces / shrink : 0;
                letterSqueeze = -difference - spaces;
            }
            int lack = difference + bestActiveNode.availableShrink + letterSqueeze;
            // A line that does not fit beside a side float but would fit the column without it is marked,
            // and the page breaking sets it, with the rest of its paragraph, below the float (fop/CR-023)
            boolean marked = false;
            if (lack < 0 && marksOverflowBesideFloat(par, firstElementIndex, bestActiveNode.position)) {
                int intrusion = getPSLM().getStartIntrusionAdjustment() + getPSLM().getEndIntrusionAdjustment();
                marked = intrusion > 0 && -lack <= intrusion;
            }
            int overflowToReport = 0;
            // if this LLM is nested inside a BlockContainerLayoutManager that is constraining
            // the available width and thus responsible for the overflow then we do not issue
            // warning event here and instead let the BCLM handle that at a later stage
            if (lack < 0 && reportsOverflow(par, firstElementIndex, bestActiveNode.position)
                    && !handleOverflow(-lack)) {
                if (marked) {
                    // a marked line is reported only if it is laid out as it is, not moved below the float or laid
                    // in a pass beside the float that the page breaking discards (fop/CR-031 §10)
                    overflowToReport = -lack;
                } else {
                    InlineLevelEventProducer eventProducer
                        = InlineLevelEventProducer.Provider.get(
                            getFObj().getUserAgent().getEventBroadcaster());
                    // curChildLM is null on the float re-layout pass (PageBreaker.handleFloatLayout)
                    if (curChildLM == null || curChildLM.getFObj() == null) {
                        eventProducer.lineOverflows(this, getFObj().getName(), bestActiveNode.line,
                                -lack, getFObj().getLocator());
                    } else {
                        eventProducer.lineOverflows(this, curChildLM.getFObj().getName(), bestActiveNode.line,
                            -lack, curChildLM.getFObj().getLocator());
                    }
                }
            }

            //log.debug("LLM> (" + (lineLayouts.getLineNumber(activePossibility) - addedPositions)
            //    + ") difference = " + difference + " ratio = " + ratio);
            LineBreakPosition lbp = makeLineBreakPosition(par,
                   firstElementIndex,
                   bestActiveNode.position,
                   bestActiveNode.availableShrink - (addedPositions > 0
                       ? 0 : ((Paragraph) par).lineFiller.getShrink()),
                   bestActiveNode.availableStretch,
                   difference, ratio, startIndent, endIndent);
            lbp.letterSqueeze = letterSqueeze;
            if (marked) {
                lbp.setOverflowsBesideFloat(true);
                lbp.overflowToReport = overflowToReport;
                lbp.overflowLine = bestActiveNode.line;
            }
            lineLayouts.addBreakPosition(lbp, activePossibility);
            addedPositions++;
        }

        /* reset activePossibility, as if breakpoints have not yet been computed
         */
        public void resetAlgorithm() {
            activePossibility = -1;
        }

        /** Word mode's seam (fop/CR-031): the alignment of a line, which a tab on it may change.
         *  @return textAlign, here */
        int lineTextAlign(KnuthNode node, KnuthSequence par, int textAlign) {
            return textAlign;
        }

        /** Word mode's seam (fop/CR-031): the width a line is aligned by.
         *  @return difference, here */
        int lineAlignDifference(KnuthNode node, KnuthSequence par, int difference) {
            return difference;
        }

        /** Word mode's seam (fop/CR-031 §6.2): whether an overflowing line, its elements from and to, may be
         *  marked for CR-023's rule.
         *  @return true, here */
        boolean marksOverflowBesideFloat(KnuthSequence par, int from, int to) {
            return true;
        }

        /** Word mode's seam (fop/CR-024 phase B): whether an overflowing line, its elements from and to, is
         *  reported.
         *  @return true, here */
        boolean reportsOverflow(KnuthSequence par, int from, int to) {
            return true;
        }

        /** Word mode's seam (fop/CR-071): whether the line ending at a node was kept by WordPerfect justification's
         *  allowance, to be squeezed.
         *  @return false, here */
        boolean isSqueezedLine(KnuthNode node) {
            return false;
        }

        /** Word mode's seam (fop/CR-071): how much a squeezed line's spaces, its elements from and to, give up at
         *  most (millipoints); its letters give up the rest.
         *  @return 0, here */
        int spaceSqueeze(KnuthSequence par, int from, int to) {
            return 0;
        }

        /** Word mode's seam (fop/CR-031): whether a line is sized by Word's line box. */
        boolean hasWordLineBox() {
            return false;
        }

        /** Word mode's seam (fop/CR-031): the position of a line sized by Word's line box, where
         *  {@link #hasWordLineBox()}. */
        LineBreakPosition makeWordLineBreakPosition(KnuthSequence par, int firstElementIndex,
                int lastElementIndex, int availableShrink, int availableStretch, int difference, double ratio,
                int startIndent, int endIndent) {
            throw new IllegalStateException("no Word line box");
        }

        private LineBreakPosition makeLineBreakPosition(KnuthSequence par, int firstElementIndex, int lastElementIndex,
                int availableShrink, int availableStretch, int difference, double ratio,
                int startIndent, int endIndent) {
            // line height calculation - spaceBefore may differ from spaceAfter
            // by 1mpt due to rounding
            int spaceBefore = (lineHeight - lead - follow) / 2;
            int spaceAfter = lineHeight - lead - follow - spaceBefore;
            // height before the main baseline
            int lineLead = lead;
            // maximum follow
            int lineFollow = follow;
            // true if this line contains only zero-height, auxiliary boxes
            // and the actual line width is 0; in this case, the line "collapses"
            // i.e. the line area will have bpd = 0
            boolean isZeroHeightLine = (difference == ipd);

            // if line-stacking-strategy is "font-height", the line height
            // is not affected by its content
            if (fobj.getLineStackingStrategy() != EN_FONT_HEIGHT) {
                ListIterator inlineIterator
                    = par.listIterator(firstElementIndex);
                AlignmentContext lastAC = null;
                int maxIgnoredHeight = 0; // See spec 7.13
                for (int j = firstElementIndex;
                     j <= lastElementIndex;
                     j++) {
                    KnuthElement element = (KnuthElement) inlineIterator.next();
                    if (element instanceof KnuthInlineBox) {
                        AlignmentContext ac = ((KnuthInlineBox) element).getAlignmentContext();
                        if (ac != null && lastAC != ac) {
                            if (!ac.usesInitialBaselineTable()
                                || ac.getAlignmentBaselineIdentifier() != EN_BEFORE_EDGE
                                   && ac.getAlignmentBaselineIdentifier() != EN_AFTER_EDGE) {
                                if (fobj.getLineHeightShiftAdjustment() == EN_CONSIDER_SHIFTS
                                    || ac.getBaselineShiftValue() == 0) {
                                    int alignmentOffset = ac.getTotalAlignmentBaselineOffset();
                                    if (alignmentOffset + ac.getAltitude() > lineLead) {
                                        lineLead = alignmentOffset + ac.getAltitude();
                                    }
                                    if (ac.getDepth() - alignmentOffset > lineFollow)  {
                                        lineFollow = ac.getDepth() - alignmentOffset;
                                    }
                                }
                            } else {
                                if (ac.getHeight() > maxIgnoredHeight) {
                                    maxIgnoredHeight = ac.getHeight();
                                }
                            }
                            lastAC = ac;
                        }
                        if (isZeroHeightLine
                            && (!element.isAuxiliary() || ac != null && ac.getHeight() > 0)) {
                            isZeroHeightLine = false;
                        }
                    }
                }

                if (lineFollow < maxIgnoredHeight - lineLead) {
                    lineFollow = maxIgnoredHeight - lineLead;
                }
            }

            constantLineHeight = lineLead + lineFollow;

            if (isZeroHeightLine) {
                return new LineBreakPosition(thisLLM,
                                             knuthParagraphs.indexOf(par),
                                             firstElementIndex, lastElementIndex,
                                             availableShrink, availableStretch,
                                             difference, ratio, 0, startIndent, endIndent,
                                             0, ipd, 0, 0, 0);
            } else if (hasWordLineBox()) {
                return makeWordLineBreakPosition(par, firstElementIndex, lastElementIndex, availableShrink,
                        availableStretch, difference, ratio, startIndent, endIndent);
            } else {
                return new LineBreakPosition(thisLLM,
                                             knuthParagraphs.indexOf(par),
                                             firstElementIndex, lastElementIndex,
                                             availableShrink, availableStretch,
                                             difference, ratio, 0, startIndent, endIndent,
                                             lineLead + lineFollow,
                                             ipd, spaceBefore, spaceAfter,
                                             lineLead);
            }
        }

        @Override
        protected int filterActiveNodes() {
            KnuthNode bestActiveNode = null;

            if (pageAlignment == EN_JUSTIFY) {
                // leave all active nodes and find the optimum line number
                //log.debug("LBA.filterActiveNodes> " + activeNodeCount + " layouts");
                for (int i = startLine; i < endLine; i++) {
                    for (KnuthNode node = getNode(i); node != null; node = node.next) {
                        //log.debug("                       + lines = "
                        //+ node.line + " demerits = " + node.totalDemerits);
                        bestActiveNode = compareNodes(bestActiveNode, node);
                    }
                }

                // scan the node set once again and remove some nodes
                //log.debug("LBA.filterActiveList> layout selection");
                for (int i = startLine; i < endLine; i++) {
                    for (KnuthNode node = getNode(i); node != null; node = node.next) {
                        //if (Math.abs(node.line - bestActiveNode.line) > maxDiff) {
                        //if (false) {
                        if (node.line != bestActiveNode.line
                            && node.totalDemerits > MAX_DEMERITS) {
                            //log.debug("                     XXX lines = "
                            //+ node.line + " demerits = " + node.totalDemerits);
                            removeNode(i, node);
                        } else {
                            //log.debug("                      ok lines = "
                            //+ node.line + " demerits = " + node.totalDemerits);
                        }
                    }
                }
            } else {
                // leave only the active node with fewest total demerits
                for (int i = startLine; i < endLine; i++) {
                    for (KnuthNode node = getNode(i); node != null; node = node.next) {
                        bestActiveNode = compareNodes(bestActiveNode, node);
                        if (node != bestActiveNode) {
                            removeNode(i, node);
                        }
                    }
                }
            }
            return bestActiveNode.line;
        }
    }


    int constantLineHeight = 12000;

    /**
     * Create a new Line Layout Manager.
     * This is used by the block layout manager to create
     * line managers for handling inline areas flowing into line areas.
     * @param block the block formatting object
     * @param lh the default line height
     * @param l the default lead, from top to baseline
     * @param f the default follow, from baseline to bottom
     */
    public LineLayoutManager(Block block, Length lh, int l, int f) {
        super(block);
        fobj = block;
        // the child FObj are owned by the parent BlockLM
        // this LM has all its childLMs preloaded
        fobjIter = null;
        lineHeight = lh;
        lead = l;
        follow = f;
    }

    /** {@inheritDoc} */
    @Override
    public void initialize() {
        bidiLevel = fobj.getBidiLevel();
        textAlignment = fobj.getTextAlign();
        textAlignmentLast = fobj.getTextAlignLast();
        textIndent = fobj.getTextIndent();
        lastLineEndIndent = fobj.getLastLineEndIndent();
        hyphenationProperties = fobj.getCommonHyphenation();
        hyphenationLadderCount = fobj.getHyphenationLadderCount();
        wrapOption = fobj.getWrapOption();
        whiteSpaceTreament = fobj.getWhitespaceTreatment();
        //
        effectiveAlignment = getEffectiveAlignment(textAlignment, textAlignmentLast);
        isFirstInBlock = noLineManagerBefore();
    }

    /**
     * Whether this manager lays out the block's first line-area: text-indent applies to the first line-area child
     * of the block's area (XSL 1.1 §7.16.11), and a block-level child before the inline content, an anchored box's
     * zero-height block-container or an empty block, makes a block-area, not a line-area, so it does not change
     * which line that is. Apache FOP indented only when this manager was the block's first child
     * (fop/CR-035; Enterprise CR-001 item 53).
     * @return true when no earlier child manager of the block is a line manager
     */
    private boolean noLineManagerBefore() {
        for (LayoutManager lm : getParent().getChildLMs()) {
            if (lm == this) {
                return true;
            }
            if (lm instanceof LineLayoutManager) {
                return false;
            }
        }
        return false;
    }

    /**
     * Whether the page-sequence carries an obstacle (an absolutely positioned block-container with fox:wrap), or an
     * fo:float with a fox:float-offset above 0 (fop/CR-039), in which case the boundaries orphans and widows keep get
     * a break element (fop/CR-024 §11.4); without one the element list keeps Apache FOP's shape.
     */
    boolean pageSequenceHasObstacles() {
        PageSequenceLayoutManager pslm = getPSLM();
        return pslm != null && pslm.hasObstacles();
    }

    /**
     * The width of a line's first run that no legal break divides, the least a line beginning there holds: its
     * boxes up to the first glue after a box or the first breakable penalty (with that penalty's width). Glue is left
     * out, white space hanging past a line's end, and leaders with it, whatever their pattern: Word's rule is
     * measured for words (round 3, G), and what it does with a tab's leader in a narrow gap is not. The page breaker
     * sets a line whose first run fits no room beside an obstacle below it (fop/CR-024 §13.9 item 7).
     * @param line a line of this manager's
     * @return the width, or -1 where the line is not this manager's
     */
    public int firstRunWidth(LineBreakPosition line) {
        if (line.getLM() != this || knuthParagraphs == null || line.getParIndex() < 0
                || line.getParIndex() >= knuthParagraphs.size()) {
            return -1;
        }
        KnuthSequence par = knuthParagraphs.get(line.getParIndex());
        int width = 0;
        boolean previousIsBox = false;
        boolean content = false;
        for (int i = Math.max(0, line.getStartIndex()); i < par.size(); i++) {
            Object o = par.get(i);
            if (!(o instanceof KnuthElement)) {
                continue;
            }
            KnuthElement e = (KnuthElement) o;
            if (e.isBox()) {
                if (e.getWidth() > 0 && !e.isAuxiliary()) {
                    width += e.getWidth();
                    content = true;
                }
                previousIsBox = true;
            } else if (e.isGlue()) {
                if (previousIsBox && content) {
                    break;
                }
                previousIsBox = false;
            } else {
                if (e.getPenalty() < KnuthElement.INFINITE && content) {
                    width += e.getWidth();
                    break;
                }
                previousIsBox = false;
            }
        }
        return width;
    }

    /**
     * Whether the float being handled is an obstacle's band (fop/CR-024 §11.19): the lines read again beside or
     * below it keep the widows and orphans the FO gives them, where beside an fo:float Apache FOP relaxes both to 1
     * so that the float's edges can be found at any line (a word processor keeps them; a three-line list item
     * split 2+1 at a page's foot on a page with a frame, corpus 3955). The band's edges within those lines are
     * served by the §11.4 break elements instead.
     */
    boolean handlingObstacle() {
        PageSequenceLayoutManager pslm = getPSLM();
        return pslm != null && pslm.handlingObstacle();
    }

    /**
     * The width this manager's paragraphs were last broken at, the reference IPD of its last call for elements. A
     * column-balancing trial reads it at each restart the page breaker takes, so that its own copy of the
     * paragraphs is broken at the same widths: Word mode splits a word wider than the line into its characters
     * there, so the elements a restart's index counts depend on it (fop/CR-059).
     * @return the width in millipoints, 0 before the first call
     */
    public int getLineIPD() {
        return ipd;
    }

    private int getEffectiveAlignment(int alignment, int alignmentLast) {
        if (textAlignment != EN_JUSTIFY && textAlignmentLast == EN_JUSTIFY) {
            return 0;
        } else {
            return textAlignment;
        }
    }

    /** {@inheritDoc} */
    @Override
    public List<ListElement> getNextKnuthElements(LayoutContext context, int alignment) {
        linesBeforeRestart = 0;
        if (alignmentContext == null) {
            FontInfo fi = fobj.getFOEventHandler().getFontInfo();
            FontTriplet[] fontkeys = fobj.getCommonFont().getFontState(fi);
            Font fs = fi.getFontInstance(fontkeys[0], fobj.getCommonFont().fontSize.getValue(this));
            alignmentContext = new AlignmentContext(fs, lineHeight.getValue(this),
                    context.getWritingMode());
        }
        context.setAlignmentContext(alignmentContext);
        ipd = context.getRefIPD();

        //PHASE 1: Create Knuth elements
        if (knuthParagraphs == null) {
            // it's the first time this method is called
            knuthParagraphs = new ArrayList<KnuthSequence>();

            // here starts Knuth's algorithm
            collectInlineKnuthElements(context);
        } else {
            // this method has been called before
            // all line breaks are already calculated
        }

        // return finished when there's no content
        if (knuthParagraphs.size() == 0) {
            setFinished(true);
            return null;
        }

        //PHASE 2: Create line breaks
        return createLineBreaks(context.getBPAlignment(), context);
    }

    /**
     * Get a sequence of KnuthElements representing the content
     * of the node assigned to the LM.
     * @param context   the LayoutContext used to store layout information
     * @param alignment the desired text alignment
     * @param restartPosition position at restart
     * @return the list of KnuthElements
     * @see LayoutManager#getNextKnuthElements(LayoutContext,int)
     */
    public List<ListElement> getNextKnuthElements(LayoutContext context, int alignment,
            LeafPosition restartPosition) {
        int parIndex = 0;
        int restartPositionIdx = 0;
        if (restartPosition != null && restartPosition == lastRestart) {
            // the same restart again: a list begun by this restart, read again from where it began for an edge at
            // its start (hook anchored-drawing-band, PageBreaker.handleFloatLayout). The first cut the paragraphs
            // below, and the position counts the elements as they were before it: they are put back. Cut again,
            // the paragraph lost as many elements again, or the cut ran past its end and the layout ended (corpus
            // 9ea3eebcc6, docx4j CR-089 round 4's T2; fop/CR-060)
            knuthParagraphs = new ArrayList<KnuthSequence>(parsBeforeLastRestart);
            for (int i = 0; i < parsBeforeLastRestart.size(); i++) {
                KnuthSequence par = parsBeforeLastRestart.get(i);
                par.clear();
                par.addAll(elementsBeforeLastRestart.get(i));
            }
        } else if (restartPosition != null && knuthParagraphs != null) {
            lastRestart = restartPosition;
            parsBeforeLastRestart = new ArrayList<KnuthSequence>(knuthParagraphs);
            elementsBeforeLastRestart = new ArrayList<List<ListElement>>(knuthParagraphs.size());
            for (KnuthSequence par : knuthParagraphs) {
                elementsBeforeLastRestart.add(new ArrayList<ListElement>(par));
            }
        }
        if (restartPosition != null) {
            log.trace("Restarting line breaking from index " + restartPosition.getIndex());
            parIndex = restartPosition.getLeafPos();
            restartPositionIdx = restartPosition.getIndex();
        }
        // a restart at a band's edge goes on with the paragraph on the same page, or the next: the lines laid
        // before it satisfy its orphans as far as they go. Counted from the restart, the lines read again beside a
        // band begun inside a paragraph had no break after the first of them, the page breaker took the next past
        // the page's foot, and the lines up to it were drawn below the body (fop/CR-098, Enterprise CR-001 §6.6 item
        // 124's fault 2: Word's round regionobst2, rq21, the paragraph's second line kept beside the shape)
        linesBeforeRestart = restartPosition instanceof LinesBeforePosition && pageSequenceHasObstacles()
                ? ((LinesBeforePosition) restartPosition).getLinesBefore() : 0;

        for (int i = 0; i < parIndex; i++) {
            if (knuthParagraphs.size() > 1) {
                knuthParagraphs.remove(0);
            }
        }
        parIndex = 0;

        KnuthSequence paragraph = knuthParagraphs.get(parIndex);
        if (paragraph instanceof Paragraph) {
            ((Paragraph) paragraph).ignoreAtStart = 0;
            isFirstInBlock = false;
        }
        if (restartPositionIdx == 0 && !paragraph.isEmpty()
                && !((KnuthElement) paragraph.get(0)).isAuxiliary()) {
            restartPositionIdx = -1;
        }
        paragraph.subList(0, restartPositionIdx + 1).clear();
        Iterator<KnuthElement> iter = paragraph.iterator();
        while (iter.hasNext() && !iter.next().isBox()) {
            iter.remove();
        }
        // the loop above reads past the first box: a nested block's sequence of one box is left whole, not emptied
        if (!iter.hasNext() && (paragraph.isInlineSequence() || paragraph.isEmpty())) {
            knuthParagraphs.remove(parIndex);
        }

        // return finished when there's no content
        if (knuthParagraphs.size() == 0) {
            setFinished(true);
            return null;
        }

        ipd = context.getRefIPD();
        //PHASE 2: Create line breaks
        return createLineBreaks(context.getBPAlignment(), context);
    }

    /**
     * Phase 1 of Knuth algorithm: Collect all inline Knuth elements before determining line breaks.
     * @param context the LayoutContext
     */
    private void collectInlineKnuthElements(LayoutContext context) {
        LayoutContext inlineLC = LayoutContext.copyOf(context);

        // convert all the text in a sequence of paragraphs made
        // of KnuthBox, KnuthGlue and KnuthPenalty objects
        boolean previousIsBox = false;

        StringBuffer trace = new StringBuffer("LineLM:");

        Paragraph lastPar = null;

        InlineLevelLayoutManager curLM;
        while ((curLM = (InlineLevelLayoutManager) getChildLM()) != null) {
            List<KnuthSequence> inlineElements = curLM.getNextKnuthElements(inlineLC, effectiveAlignment);
            processInlineElements(curLM, inlineElements);
            if (inlineElements == null || inlineElements.size() == 0) {
                /* curLM.getNextKnuthElements() returned null or an empty list;
                 * this can happen if there is nothing more to layout,
                 * so just iterate once more to see if there are other children */
                continue;
            }

            if (lastPar != null) {
                KnuthSequence firstSeq = inlineElements.get(0);

                // finish last paragraph before a new block sequence
                if (!firstSeq.isInlineSequence()) {
                    endingParagraph(lastPar, true);
                    lastPar.endParagraph();
                    ElementListObserver.observe(lastPar, "line", null);
                    lastPar = null;
                    if (log.isTraceEnabled()) {
                        trace.append(" ]");
                    }
                    previousIsBox = false;
                }

                // does the first element of the first paragraph add to an existing word?
                if (lastPar != null) {
                    KnuthElement thisElement;
                    thisElement = (KnuthElement) firstSeq.get(0);
                    if (thisElement.isBox() && !thisElement.isAuxiliary()
                            && previousIsBox) {
                        lastPar.addALetterSpace();
                    }
                }
            }

            // loop over the KnuthSequences (and single KnuthElements) in returnedList
            for (Object inlineElement : inlineElements) {
                KnuthSequence sequence = (KnuthSequence) inlineElement;
                // the sequence contains inline Knuth elements
                if (sequence.isInlineSequence()) {
                    // look at the last element
                    ListElement lastElement = sequence.getLast();
                    assert lastElement != null;
                    previousIsBox = lastElement.isBox()
                            && !((KnuthElement) lastElement).isAuxiliary()
                            && ((KnuthElement) lastElement).getWidth() != 0;

                    // if last paragraph is open, add the new elements to the paragraph
                    // else this is the last paragraph
                    if (lastPar == null) {
                        lastPar = new Paragraph(this,
                                textAlignment, textAlignmentLast,
                                textIndent.getValue(this),
                                lastLineEndIndent.getValue(this));
                        lastPar.startSequence();
                        if (log.isTraceEnabled()) {
                            trace.append(" [");
                        }
                    } else {
                        if (log.isTraceEnabled()) {
                            trace.append(" +");
                        }
                    }
                    lastPar.addAll(sequence);
                    if (log.isTraceEnabled()) {
                        trace.append(" I");
                    }

                    // finish last paragraph if it was closed with a linefeed
                    if (lastElement.isPenalty()
                            && ((KnuthPenalty) lastElement).getPenalty()
                            == -KnuthPenalty.INFINITE) {
                        // a penalty item whose value is -inf
                        // represents a preserved linefeed,
                        // which forces a line break
                        lastPar.removeLast();
                        if (!lastPar.containsBox()) {
                            //only a forced linefeed on this line
                            //-> compensate with an auxiliary glue
                            lastPar.add(new KnuthGlue(ipd, 0, ipd, null, true));
                        }
                        lastPar.endParagraph();
                        ElementListObserver.observe(lastPar, "line", null);
                        lastPar = null;
                        if (log.isTraceEnabled()) {
                            trace.append(" ]");
                        }
                        previousIsBox = false;
                    }
                } else { // the sequence is a block sequence
                    // the positions will be wrapped with this LM in postProcessLineBreaks
                    knuthParagraphs.add(sequence);
                    if (log.isTraceEnabled()) {
                        trace.append(" B");
                    }
                }
            } // end of loop over returnedList
        }

        if (lastPar != null) {
            endingParagraph(lastPar, false);
            lastPar.endParagraph();
            ElementListObserver.observe(lastPar, "line", fobj.getId());
            if (log.isTraceEnabled()) {
                trace.append(" ]");
            }
        }
        log.trace(trace);
    }

    /**
     * Word mode's seam (fop/CR-031): the passes over a child's elements before they join a paragraph.
     * @param curLM the child
     * @param inlineElements its elements, possibly null or empty
     */
    void processInlineElements(InlineLevelLayoutManager curLM, List<KnuthSequence> inlineElements) {
    }

    /**
     * Word mode's seam (fop/CR-031): a paragraph is about to end.
     * @param par the paragraph
     * @param atBlockSequence true where a block-level sequence ends it, false where the manager's content does
     */
    void endingParagraph(Paragraph par, boolean atBlockSequence) {
    }

    /**
     * Phase 2 of Knuth algorithm: find optimal break points.
     * @param alignment alignment in BP direction of the paragraph
     * @param context the layout context
     * @return a list of Knuth elements representing broken lines
     */
    private List<ListElement> createLineBreaks(int alignment, LayoutContext context) {
        // find the optimal line breaking points for each paragraph
        Iterator<KnuthSequence> paragraphsIterator = knuthParagraphs.iterator();
        lineLayoutsList = new LineLayoutPossibilities[knuthParagraphs.size()];
        noBreakBefore = null;
        boundaryPosition = null;
        beforeLineBreaks();
        LineLayoutPossibilities llPoss;
        for (int i = 0; paragraphsIterator.hasNext(); i++) {
            KnuthSequence seq = paragraphsIterator.next();
            if (!seq.isInlineSequence()) {
                // This set of line layout possibilities does not matter;
                // we only need an entry in lineLayoutsList.
                llPoss = new LineLayoutPossibilities();
            } else {
                llPoss = findOptimalBreakingPoints(alignment, (Paragraph) seq,
                                                   !paragraphsIterator.hasNext());
            }
            lineLayoutsList[i] = llPoss;
        }
        afterLineBreaks();

        setFinished(true);

        //Post-process the line breaks found
        return postProcessLineBreaks(alignment, context);
    }

    /**
     * Find the optimal linebreaks for a paragraph
     * @param alignment alignment of the paragraph
     * @param currPar the Paragraph for which the linebreaks are found
     * @param isLastPar flag indicating whether currPar is the last paragraph
     * @return the line layout possibilities for the paragraph
     */
    // package-private for WordLineLayoutManager, whose breaking is greedy (fop/CR-031)
    LineLayoutPossibilities findOptimalBreakingPoints(int alignment, Paragraph currPar,
                                                              boolean isLastPar) {
        // use the member lineLayouts, which is read by LineBreakingAlgorithm.updateData1 and 2
        lineLayouts = new LineLayoutPossibilities();
        double maxAdjustment = 1;
        LineBreakingAlgorithm alg = new LineBreakingAlgorithm(alignment,
                                        textAlignment, textAlignmentLast,
                                        textIndent.getValue(this), currPar.lineFiller.getOpt(),
                                        lineHeight.getValue(this), lead, follow,
                                        (knuthParagraphs.indexOf(currPar) == 0),
                                        hyphenationLadderCount.getEnum() == EN_NO_LIMIT
                                            ? 0 : hyphenationLadderCount.getValue(),
                                        this);
        alg.setConstantLineWidth(ipd);
        boolean canWrap = (wrapOption != EN_NO_WRAP);
        boolean canHyphenate = (canWrap && hyphenationProperties.hyphenate.getEnum() == EN_TRUE);

        // find hyphenation points, if allowed and not yet done
        if (canHyphenate && !hyphenationPerformed) {
            // make sure findHyphenationPoints() is bypassed if
            // the method is called twice (e.g. due to changing page-ipd)
            hyphenationPerformed = isLastPar;
            findHyphenationPoints(currPar);
        }

        // first try: do not consider hyphenation points as legal breaks
        int allowedBreaks = (canWrap ? BreakingAlgorithm.NO_FLAGGED_PENALTIES
                : BreakingAlgorithm.ONLY_FORCED_BREAKS);
        int breakingPoints = alg.findBreakingPoints(currPar, maxAdjustment, false, allowedBreaks);

        if (breakingPoints == 0 || alignment == EN_JUSTIFY) {
            // if the first try found a set of breaking points, save them
            if (breakingPoints > 0) {
                alg.resetAlgorithm();
                lineLayouts.savePossibilities(false);
            } else {
                // the first try failed
                log.debug("No set of breaking points found with maxAdjustment = " + maxAdjustment);
            }

            // now try something different
            log.debug("Hyphenation possible? " + canHyphenate);
            boolean simpleLineBreaking = fobj.getUserAgent().isSimpleLineBreaking();

            // Note: if allowedBreaks is guaranteed to be unchanged by alg.findBreakingPoints(),
            // the below check can be simplified to 'if (canHyphenate) ...'
            if (canHyphenate && allowedBreaks != BreakingAlgorithm.ONLY_FORCED_BREAKS) {
                // consider every hyphenation point as a legal break
                allowedBreaks = BreakingAlgorithm.ALL_BREAKS;
            } else if (!simpleLineBreaking) {
                // try with a higher threshold
                maxAdjustment = 5;
            }

            breakingPoints = alg.findBreakingPoints(currPar, maxAdjustment, false, allowedBreaks);
            if (breakingPoints == 0) {
                // the second try failed too, try with a huge threshold
                // and force the algorithm to find a set of breaking points
                if (log.isDebugEnabled()) {
                    log.debug("No set of breaking points found with maxAdjustment = "
                            + maxAdjustment + (canHyphenate ? " and hyphenation" : ""));
                }
                if (!simpleLineBreaking) {
                    maxAdjustment = 20;
                }
                alg.findBreakingPoints(currPar, maxAdjustment, true, allowedBreaks);
            }

            // use non-hyphenated breaks, when possible
            lineLayouts.restorePossibilities();
        }

        return lineLayouts;
    }

    /**
     * The position of the break before sequence p of this paragraph: its start, which a restart at this break reads
     * on from (fop/CR-037). A bare Position is no LeafPosition, so the block handed this manager no restart and it
     * read from its first sequence again: the lines before the break were drawn twice, or at a change of width one
     * was lost. Under legacy-invalid-break-position a break here stays what that setting pins.
     */
    /**
     * Per sequence, where the boundary before it is no break at all: a visual line that a soft return continues
     * straddles it (fop/CR-024 phase B, §12.6 finding 3). Null where none is.
     */
    boolean[] noBreakBefore;
    /**
     * Per sequence, the position the boundary before it restarts from, where that is not the sequence's start: the
     * previous sequence's last line was moved into a visual line after the boundary, and a restart there reads that
     * line again (fop/CR-024 phase B). Null where none is.
     */
    Position[] boundaryPosition;

    /** Word mode's seam (fop/CR-066): the paragraphs' lines are about to be broken, every sequence in turn; what the
     *  pass before kept of the sequences is cleared here, since a restart may have cut sequences from the list's
     *  head. */
    void beforeLineBreaks() {
    }

    /** Word mode's seam (fop/CR-024 phase B): every sequence's lines are broken; visual lines that a soft return
     *  continues are merged across it here. */
    void afterLineBreaks() {
    }

    /** @return the position the boundary before sequence p restarts from (fop/CR-024 phase B) */
    private Position boundaryBefore(int p) {
        return boundaryPosition != null && boundaryPosition[p] != null ? boundaryPosition[p]
                : positionBetweenSequences(p);
    }

    private Position positionBetweenSequences(int p) {
        return fobj.getUserAgent().isLegacyInvalidBreakPosition() ? new Position(this) : new LeafPosition(this, p, 0);
    }

    /**
     * The position inside this manager's own wrapping, where an earlier pass left one. The
     * elements of a nested block-level sequence are kept in knuthParagraphs and are wrapped in
     * place, here and by the ancestor managers. When line breaking runs again over the same
     * paragraphs (the content after a float, or after a change of IPD), they would be wrapped a
     * second time, and adding their areas would re-enter the enclosing block's manager, whose
     * area is then flushed early and the lines after the nested block are lost.
     *
     * <p>Only the NonLeafPositions are walked, since the wrapping is made of them. Any other
     * position ends the walk; a TableContentPosition returns itself from getPosition().</p>
     *
     * @param pos the element's position
     * @return the position inside this manager's wrapping, or pos if there is none
     */
    private Position unwrapEarlierPass(Position pos) {
        for (Position p = pos; p instanceof NonLeafPosition; p = p.getPosition()) {
            if (p.getLM() == this) {
                return p.getPosition();
            }
        }
        return pos;
    }

    /**
     * Creates the element list in BP direction for the broken lines.
     * @param alignment the currently applicable vertical alignment
     * @param context the layout context
     * @return the newly built element list
     */
    private List<ListElement> postProcessLineBreaks(int alignment, LayoutContext context) {

        List<ListElement> returnList = new LinkedList<>();

        int endIndex = -1;
        // Word mode (fop/CR-031): the previous line's extra leading, emitted after the break possibility that
        // follows the line (glue after a taken break is dropped, so the last line of a page keeps only its text
        // box); and the widows and orphans counted across a paragraph's soft returns. Neither, elsewhere.
        int pendingLeading = 0;
        int[] linesBefore = linesAcrossSoftReturns();
        for (int p = 0; p < knuthParagraphs.size(); p++) {
            // penalty between paragraphs
            if (p > 0 && noBreakBefore != null && noBreakBefore[p]) {
                // inside a visual line that a soft return continues: no break, and no edge (fop/CR-024 phase B)
                returnList.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, boundaryBefore(p), false));
            } else if (p > 0 && linesBefore != null && !breakAllowedBefore(linesBefore[p], linesBefore)) {
                // within the widows or orphans counted across the soft returns
                if (pageSequenceHasObstacles()) {
                    returnList.add(new BreakElement(boundaryBefore(p), KnuthElement.INFINITE,
                            Constants.EN_LINE, context));
                } else {
                    returnList.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, boundaryBefore(p),
                            false));
                }
                if (pendingLeading > 0) {
                    returnList.add(new LeadingGlue(pendingLeading));
                    pendingLeading = 0;
                }
            } else if (p > 0) {
                Keep keep = getKeepTogether();
                returnList.add(new BreakElement(
                            boundaryBefore(p),
                            keep.getPenalty(),
                            keep.getContext(),
                            context));
                if (pendingLeading > 0) {
                    returnList.add(new LeadingGlue(pendingLeading));
                    pendingLeading = 0;
                }
            }

            LineLayoutPossibilities llPoss = lineLayoutsList[p];
            KnuthSequence seq = knuthParagraphs.get(p);

            if (!seq.isInlineSequence()) {
                List<ListElement> targetList = new LinkedList<ListElement>();
                for (Object aSeq : seq) {
                    ListElement tempElement;
                    tempElement = (ListElement) aSeq;
                    LayoutManager lm = tempElement.getLayoutManager();
                    if (baselineOffset < 0 && lm != null && lm.hasLineAreaDescendant()) {
                        baselineOffset = lm.getBaselineOffset();
                    }
                    if (lm != this) {
                        tempElement.setPosition(notifyPos(new NonLeafPosition(this,
                                unwrapEarlierPass(tempElement.getPosition()))));
                    }
                    targetList.add(tempElement);
                }
                returnList.addAll(targetList);
            } else if (seq.isInlineSequence() && alignment == EN_JUSTIFY) {
                /* justified vertical alignment (not in the XSL FO recommendation):
                   create a multi-layout sequence whose elements will contain
                   a conventional Position */
                Position returnPosition = new LeafPosition(this, p);
                createElements(returnList, llPoss, returnPosition);
            } else {
                /* "normal" vertical alignment: create a sequence whose boxes
                   represent effective lines, and contain LineBreakPositions */
                int startIndex = 0;
                int previousEndIndex = 0;
                for (int i = 0;
                        i < llPoss.getChosenLineCount();
                        i++) {
                    int orphans = fobj.getOrphans();
                    int widows = fobj.getWidows();
                    if (handlingFloat() && !handlingObstacle()) {
                        orphans = 1;
                        widows = 1;
                    }
                    // the lines of this paragraph before the break, those laid before a restart included (fop/CR-098)
                    int lineNumber = (linesBefore != null ? linesBeforeRestart + linesBefore[p]
                            : p == 0 ? linesBeforeRestart : 0) + i;
                    boolean outsideWidowsAndOrphans = linesBefore != null
                            ? breakAllowedBefore(linesBefore[p] + i, linesBefore)
                            : lineNumber >= orphans && i <= llPoss.getChosenLineCount() - widows;
                    if (returnList.size() > 0
                            && i > 0 //if i==0 break generated above already
                            && outsideWidowsAndOrphans) {
                        // penalty allowing a page break between lines
                        Keep keep = getKeepTogether();
                        returnList.add(new BreakElement(
                                new LinesBeforePosition(this, p, endIndex, lineNumber),
                                    keep.getPenalty(),
                                    keep.getContext(),
                                    context));
                    } else if (returnList.size() > 0 && i > 0 && pageSequenceHasObstacles()) {
                        // hook obstacles-in-the-line (fop/CR-024 §11.4): a boundary orphans or widows keep is no
                        // page break (an infinite penalty of class line, which the page breaker never takes),
                        // but it is where the lines beside an object begin when the object's band starts inside
                        // the paragraph's first or last lines, so the page breaker can make the edge there and
                        // read the lines after it again, narrowed, as a word processor narrows them
                        returnList.add(new BreakElement(
                                new LinesBeforePosition(this, p, endIndex, lineNumber),
                                    KnuthElement.INFINITE,
                                    Constants.EN_LINE,
                                    context));
                    } else if (i > 0 && pendingLeading > 0) {
                        // no break allowed here: the leading glue must not become one
                        returnList.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, null, true));
                    }
                    if (i > 0 && pendingLeading > 0) {
                        returnList.add(new LeadingGlue(pendingLeading));
                        pendingLeading = 0;
                    }
                    endIndex = llPoss.getChosenPosition(i).getLeafPos();
                    // create a list of the FootnoteBodyLM handling footnotes
                    // whose citations are in this line
                    List<FootnoteBodyLayoutManager> footnoteList = FootenoteUtil.getFootnotes(
                            seq, startIndex, endIndex);
                    LineBreakPosition chosen = llPoss.getChosenPosition(i);
                    if (chosen instanceof SegmentedLineBreakPosition) {
                        // the segments of a visual line a soft return continues lie in earlier sequences too: their
                        // footnotes are this line's (fop/CR-024 phase B)
                        for (LineBreakPosition segment : ((SegmentedLineBreakPosition) chosen).segments) {
                            if (segment.parIndex != p) {
                                footnoteList = new ArrayList<FootnoteBodyLayoutManager>(footnoteList);
                                footnoteList.addAll(FootenoteUtil.getFootnotes(knuthParagraphs.get(segment.parIndex),
                                        segment.startIndex, segment.getLeafPos()));
                            }
                        }
                    }
                    List<FloatContentLayoutManager> floats = FloatContentLayoutManager.checkForFloats(seq,
                            startIndex, endIndex);
                    startIndex = endIndex + 1;
                    LineBreakPosition lbp = llPoss.getChosenPosition(i);
                    if (baselineOffset < 0) {
                        baselineOffset = lbp.spaceBefore + lbp.baseline;
                    }
                    // a Word line's leading (its spaceAfter) goes into a LeadingGlue after the next break
                    // possibility; FOP's lines keep it in the box
                    boolean leadingBelow = hasLeadingBelowLines();
                    int boxHeight = lbp.lineHeight + lbp.spaceBefore + (leadingBelow ? 0 : lbp.spaceAfter);
                    // the box begins at the line's top where its leading is moved out of it, which the page
                    // breaker's foot test reads (fop/CR-104)
                    lbp.leadingOutOfBox = leadingBelow && lbp.spaceAfter > 0;
                    if (floats.isEmpty()) {
                        returnList.add(new KnuthBlockBox(boxHeight, footnoteList, lbp, false));
                    } else {
                        // add a line with height zero and no content and attach float to it
                        returnList.add(new KnuthBlockBox(0, Collections.emptyList(), null, false, floats));
                        // add a break element to signal that we should restart LB at this break
                        Keep keep = getKeepTogether();
                        returnList.add(new BreakElement(new LeafPosition(this, p, previousEndIndex), keep
                                .getPenalty(), keep.getContext(), context));
                        // add the original line where the float was but without the float now
                        returnList.add(new KnuthBlockBox(boxHeight, footnoteList, lbp, false));
                    }
                    if (leadingBelow) {
                        pendingLeading = lbp.spaceAfter;
                    }
                    previousEndIndex = endIndex;
                }
            }
        }
        if (pendingLeading > 0) {
            // the last line's leading, which the flow's Word mode moves behind the break possibility it adds after
            // this block; the empty box keeps the list from ending in glue, which the flow would take for a break
            // possibility of its own and add no penalty (BlockStackingLayoutManager.addInBetweenBreak)
            returnList.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, null, true));
            returnList.add(new LeadingGlue(pendingLeading));
            returnList.add(new KnuthBox(0, null, true));
        }

        return returnList;
    }

    /** Word mode's seam (fop/CR-031): whether each line's leading goes below it as glue. @return false here */
    boolean hasLeadingBelowLines() {
        return false;
    }

    /** Word mode's seam (fop/CR-031): the lines before each of the manager's Knuth paragraphs, where widows and
     *  orphans are counted across its soft returns. @return null here: each paragraph counts its own */
    int[] linesAcrossSoftReturns() {
        return null;
    }

    /** Whether a page may break before the line {@code line}, counted from 0 across the soft returns, by the
     *  block's widows and orphans (fop/CR-031). */
    boolean breakAllowedBefore(int line, int[] linesBefore) {
        int total = linesBefore[linesBefore.length - 1];
        // the lines laid before a restart count toward the orphans, not the widows (fop/CR-098)
        return line + linesBeforeRestart >= fobj.getOrphans() && line <= total - fobj.getWidows();
    }

    /**
     * A break between two lines of a paragraph, with the paragraph's lines before it (fop/CR-098): the lines
     * read again from it, at a band's edge, count them toward the paragraph's orphans.
     */
    static final class LinesBeforePosition extends LeafPosition {

        private final int linesBefore;

        LinesBeforePosition(LayoutManager layoutManager, int pos, int index, int linesBefore) {
            super(layoutManager, pos, index);
            this.linesBefore = linesBefore;
        }

        /** @return the paragraph's lines before this break */
        int getLinesBefore() {
            return linesBefore;
        }
    }

    private void createElements(List<ListElement> list, LineLayoutPossibilities llPoss,
                                Position elementPosition) {
        /* number of normal, inner lines */
        int innerLines = 0;
        /* number of lines that can be used in order to fill more space */
        int optionalLines = 0;
        /* number of lines that can be used in order to fill more space
           only if the paragraph is not parted */
        int conditionalOptionalLines = 0;
        /* number of lines that can be omitted in order to fill less space */
        int eliminableLines = 0;
        /* number of lines that can be omitted in order to fill less space
           only if the paragraph is not parted */
        int conditionalEliminableLines = 0;
        /* number of the first unbreakable lines */
        int firstLines = fobj.getOrphans();
        /* number of the last unbreakable lines */
        int lastLines = fobj.getWidows();
        /* sub-sequence used to separate the elements representing different lines */
        List<KnuthElement> breaker = new LinkedList<KnuthElement>();

        /* comment out the next lines in order to test particular situations */
        if (fobj.getOrphans() + fobj.getWidows() <= llPoss.getMinLineCount()) {
            innerLines = llPoss.getMinLineCount() - (fobj.getOrphans() + fobj.getWidows());
            optionalLines = llPoss.getMaxLineCount() - llPoss.getOptLineCount();
            eliminableLines = llPoss.getOptLineCount() - llPoss.getMinLineCount();
        } else if (fobj.getOrphans() + fobj.getWidows() <= llPoss.getOptLineCount()) {
            optionalLines = llPoss.getMaxLineCount() - llPoss.getOptLineCount();
            eliminableLines = llPoss.getOptLineCount() - (fobj.getOrphans() + fobj.getWidows());
            conditionalEliminableLines
                    = (fobj.getOrphans() + fobj.getWidows()) - llPoss.getMinLineCount();
        } else if (fobj.getOrphans() + fobj.getWidows() <= llPoss.getMaxLineCount()) {
            optionalLines = llPoss.getMaxLineCount() - (fobj.getOrphans() + fobj.getWidows());
            conditionalOptionalLines
                    = (fobj.getOrphans() + fobj.getWidows()) - llPoss.getOptLineCount();
            conditionalEliminableLines = llPoss.getOptLineCount() - llPoss.getMinLineCount();
            firstLines -= conditionalOptionalLines;
        } else {
            conditionalOptionalLines = llPoss.getMaxLineCount() - llPoss.getOptLineCount();
            conditionalEliminableLines = llPoss.getOptLineCount() - llPoss.getMinLineCount();
            firstLines = llPoss.getOptLineCount();
            lastLines = 0;
        }
        /* comment out the previous lines in order to test particular situations */

        /* use these lines to test particular situations
        innerLines = 0;
        optionalLines = 1;
        conditionalOptionalLines = 2;
        eliminableLines = 0;
        conditionalEliminableLines = 0;
        firstLines = 1;
        lastLines = 3;
        */

        if (lastLines != 0
            && (conditionalOptionalLines > 0 || conditionalEliminableLines > 0)) {
            breaker.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, elementPosition, false));
            breaker.add(new KnuthGlue(0, -conditionalOptionalLines * constantLineHeight,
                                        -conditionalEliminableLines * constantLineHeight,
                                        Adjustment.LINE_NUMBER_ADJUSTMENT, elementPosition, false));
            breaker.add(new KnuthPenalty(conditionalOptionalLines * constantLineHeight,
                                           0, false, elementPosition, false));
            breaker.add(new KnuthGlue(0, conditionalOptionalLines * constantLineHeight,
                                        conditionalEliminableLines * constantLineHeight,
                                        Adjustment.LINE_NUMBER_ADJUSTMENT, elementPosition, false));
        } else if (lastLines != 0) {
            breaker.add(new KnuthPenalty(0, 0, false, elementPosition, false));
        }

        // creation of the elements:
        // first group of lines
        list.add(new KnuthBox(firstLines * constantLineHeight, elementPosition,
                              (lastLines == 0
                               && conditionalOptionalLines == 0
                               && conditionalEliminableLines == 0)));
        if (conditionalOptionalLines > 0
            || conditionalEliminableLines > 0) {
            list.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, elementPosition, false));
            list.add(new KnuthGlue(0, conditionalOptionalLines * constantLineHeight,
                                   conditionalEliminableLines * constantLineHeight,
                                   Adjustment.LINE_NUMBER_ADJUSTMENT, elementPosition, false));
            list.add(new KnuthBox(0, elementPosition, (lastLines == 0)));
        }

        // optional lines
        for (int i = 0; i < optionalLines; i++) {
            list.addAll(breaker);
            list.add(new KnuthBox(0, elementPosition, false));
            list.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, elementPosition, false));
            list.add(new KnuthGlue(0, constantLineHeight, 0,
                                   Adjustment.LINE_NUMBER_ADJUSTMENT, elementPosition, false));
            list.add(new KnuthBox(0, elementPosition, false));
        }

        // eliminable lines
        for (int i = 0; i < eliminableLines; i++) {
            list.addAll(breaker);
            list.add(new KnuthBox(constantLineHeight, elementPosition, false));
            list.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, elementPosition, false));
            list.add(new KnuthGlue(0, 0, constantLineHeight,
                                   Adjustment.LINE_NUMBER_ADJUSTMENT, elementPosition, false));
            list.add(new KnuthBox(0, elementPosition, false));
        }

        // inner lines
        for (int i = 0; i < innerLines; i++) {
            list.addAll(breaker);
            list.add(new KnuthBox(constantLineHeight, elementPosition, false));
        }

        // last group of lines
        if (lastLines > 0) {
            list.addAll(breaker);
            list.add(new KnuthBox(lastLines * constantLineHeight,
                                  elementPosition, true));
        }
    }

    /** {@inheritDoc} */
    public boolean mustKeepTogether() {
        return ((BlockLevelLayoutManager) getParent()).mustKeepTogether();
    }

    /** {@inheritDoc} */
    public KeepProperty getKeepTogetherProperty() {
        return ((BlockLevelLayoutManager) getParent()).getKeepTogetherProperty();
    }

    /** {@inheritDoc} */
    public KeepProperty getKeepWithPreviousProperty() {
        return ((BlockLevelLayoutManager) getParent()).getKeepWithPreviousProperty();
    }

    /** {@inheritDoc} */
    public KeepProperty getKeepWithNextProperty() {
        return ((BlockLevelLayoutManager) getParent()).getKeepWithNextProperty();
    }

    /** {@inheritDoc} */
    public Keep getKeepTogether() {
        return ((BlockLevelLayoutManager) getParent()).getKeepTogether();
    }

    /** {@inheritDoc} */
    public boolean mustKeepWithPrevious() {
        return !getKeepWithPrevious().isAuto();
    }

    /** {@inheritDoc} */
    public boolean mustKeepWithNext() {
        return !getKeepWithNext().isAuto();
    }

    /** {@inheritDoc} */
    public Keep getKeepWithNext() {
        return Keep.KEEP_AUTO;
    }

    /** {@inheritDoc} */
    public Keep getKeepWithPrevious() {
        return Keep.KEEP_AUTO;
    }

    /** {@inheritDoc} */
    public int negotiateBPDAdjustment(int adj, KnuthElement lastElement) {
        Position lastPos = lastElement.getPosition();
        assert (lastPos instanceof LeafPosition);
        LeafPosition pos = (LeafPosition) lastPos;
        //if (lastElement.isPenalty()) {
        //    totalAdj += lastElement.getWidth();
        //}
        //int lineNumberDifference = (int)((double) totalAdj / constantLineHeight);
        int lineNumberDifference = (int) Math.round((double) adj / constantLineHeight
                                                    + (adj > 0 ? -0.4 : 0.4));
        //log.debug("   LLM> variazione calcolata = " + ((double) totalAdj / constantLineHeight)
        //+ " variazione applicata = " + lineNumberDifference);
        LineLayoutPossibilities llPoss;
        llPoss = lineLayoutsList[pos.getLeafPos()];
        lineNumberDifference = llPoss.applyLineCountAdjustment(lineNumberDifference);
        return lineNumberDifference * constantLineHeight;
    }

    /** {@inheritDoc} */
    public void discardSpace(KnuthGlue spaceGlue) {
    }

    /** {@inheritDoc} */
    @Override
    public List<ListElement> getChangedKnuthElements(List<ListElement> oldList, int alignment, int depth) {
        return getChangedKnuthElements(oldList, alignment);
    }

    /** {@inheritDoc} */
    @Override
    public List<ListElement> getChangedKnuthElements(List<ListElement> oldList, int alignment) {
        List<ListElement> returnList = new LinkedList<>();
        for (int p = 0; p < knuthParagraphs.size(); p++) {
            LineLayoutPossibilities llPoss = lineLayoutsList[p];
            //log.debug("demerits of the chosen layout: " + llPoss.getChosenDemerits());
            int orphans = fobj.getOrphans();
            int widows = fobj.getWidows();
            if (handlingFloat() && !handlingObstacle()) {
                orphans = 1;
                widows = 1;
            }
            for (int i = 0; i < llPoss.getChosenLineCount(); i++) {
                if (!((BlockLevelLayoutManager) parentLayoutManager).mustKeepTogether() && i >= orphans
                        && i <= llPoss.getChosenLineCount() - widows) {
                    // null penalty allowing a page break between lines
                    returnList.add(new KnuthPenalty(0, 0, false, new Position(this), false));
                } else if (i > 0 && pageSequenceHasObstacles()) {
                    // hook obstacles-in-the-line (fop/CR-024 §11.4, §11.19): a boundary a keep, the orphans or the
                    // widows hold is no page break, but it is where a band's edge may be made, which the lines
                    // read again beside a band need as much as the first reading does
                    returnList.add(new KnuthPenalty(0, KnuthElement.INFINITE, false, Constants.EN_LINE,
                            new Position(this), false));
                }
                LineBreakPosition lbp = llPoss.getChosenPosition(i);
                //log.debug("LLM.getChangedKnuthElements> lineWidth= "
                // + lbp.lineWidth + " difference= " + lbp.difference);
                //log.debug("                             shrink= "
                // + lbp.availableShrink + " stretch= " + lbp.availableStretch);
                //log.debug("linewidth= " + lbp.lineWidth + " difference= "
                //+ lbp.difference + " indent= " + lbp.startIndent);
                MinOptMax contentIPD;
                if (alignment == EN_JUSTIFY) {
                    contentIPD = MinOptMax.getInstance(
                        lbp.lineWidth - lbp.difference - lbp.availableShrink,
                        lbp.lineWidth - lbp.difference,
                        lbp.lineWidth - lbp.difference + lbp.availableStretch);
                } else if (alignment == EN_CENTER) {
                    contentIPD = MinOptMax.getInstance(lbp.lineWidth - 2 * lbp.startIndent);
                } else if (alignment == EN_END) {
                    contentIPD = MinOptMax.getInstance(lbp.lineWidth - lbp.startIndent);
                } else {
                    contentIPD
                        = MinOptMax.getInstance(lbp.lineWidth - lbp.difference + lbp.startIndent);
                }
                returnList.add(new KnuthBlockBox(lbp.lineHeight, contentIPD, (lbp.ipdAdjust != 0
                        ? lbp.lineWidth - lbp.difference : 0),
                                                 lbp, false));
            }
        }
        return returnList;
    }

    /**
     * Find hyphenation points for every word in the current paragraph.
     *
     * @param currPar the paragraph whose words will be hyphenated
     */
    void findHyphenationPoints(Paragraph currPar) {
        // hyphenate every word
        ListIterator currParIterator = currPar.listIterator(currPar.ignoreAtStart);
        // list of TLM involved in hyphenation
        List<Update> updateList = new LinkedList<>();
        KnuthElement firstElement;
        KnuthElement nextElement;
        // current InlineLevelLayoutManager
        InlineLevelLayoutManager currLM = null;
        // number of KnuthBox elements containing word fragments
        int boxCount;
        // number of auxiliary KnuthElements between KnuthBoxes
        int auxCount;
        StringBuffer sbChars;

        // find all hyphenation points
        while (currParIterator.hasNext()) {
            firstElement = (KnuthElement) currParIterator.next();
            //
            if (firstElement.getLayoutManager() != currLM) {
                currLM = (InlineLevelLayoutManager) firstElement.getLayoutManager();
                if (currLM != null) {
                    updateList.add(new Update(currLM, currParIterator.previousIndex()));
                } else {
                    break;
                }
            } else if (currLM == null) {
                break;
            }

            // collect word fragments, ignoring auxiliary elements;
            // each word fragment was created by a different TextLM
            if (firstElement.isBox() && !firstElement.isAuxiliary()) {
                boxCount = 1;
                auxCount = 0;
                sbChars = new StringBuffer();
                sbChars.append(currLM.getWordChars(firstElement.getPosition()));
                // look if next elements are boxes too
                while (currParIterator.hasNext()) {
                    nextElement = (KnuthElement) currParIterator.next();
                    if (nextElement.isBox() && !nextElement.isAuxiliary()) {
                        // a non-auxiliary KnuthBox: append word chars
                        if (currLM != nextElement.getLayoutManager()) {
                            currLM = (InlineLevelLayoutManager) nextElement.getLayoutManager();
                            updateList.add(new Update(currLM, currParIterator.previousIndex()));
                        }
                        // append text to recreate the whole word
                        boxCount++;
                        sbChars.append(currLM.getWordChars(nextElement.getPosition()));
                    } else if (!nextElement.isAuxiliary()) {
                        // a non-auxiliary non-box KnuthElement: stop
                        // go back to the last box or auxiliary element
                        currParIterator.previous();
                        break;
                    } else {
                        if (currLM != nextElement.getLayoutManager()) {
                            currLM = (InlineLevelLayoutManager) nextElement.getLayoutManager();
                            updateList.add(new Update(currLM, currParIterator.previousIndex()));
                        }
                        // an auxiliary KnuthElement: simply ignore it
                        auxCount++;
                    }
                }
                if (log.isTraceEnabled()) {
                    log.trace(" Word to hyphenate: " + sbChars);
                }
                // find hyphenation points
                HyphContext hc = getHyphenContext(sbChars);
                // ask each LM to hyphenate its word fragment
                if (hc != null) {
                    KnuthElement element = null;
                    for (int i = 0; i < (boxCount + auxCount); i++) {
                        currParIterator.previous();
                    }
                    for (int i = 0; i < (boxCount + auxCount); i++) {
                        element = (KnuthElement) currParIterator.next();
                        if (element.isBox() && !element.isAuxiliary()) {
                            ((InlineLevelLayoutManager)
                             element.getLayoutManager()).hyphenate(element.getPosition(), hc);
                        } else {
                            // nothing to do, element is an auxiliary KnuthElement
                        }
                    }
                }
            }
        }
        processUpdates(currPar, updateList);
    }

    private void processUpdates(Paragraph par, List<Update> updateList) {
        // create iterator for the updateList
        ListIterator updateListIterator = updateList.listIterator();
        Update currUpdate;
        int elementsAdded = 0;

        while (updateListIterator.hasNext()) {
            // ask the LMs to apply the changes and return
            // the new KnuthElements to replace the old ones
            currUpdate = (Update) updateListIterator.next();
            int fromIndex = currUpdate.firstIndex;
            int toIndex;
            if (updateListIterator.hasNext()) {
                Update nextUpdate = (Update) updateListIterator.next();
                toIndex = nextUpdate.firstIndex;
                updateListIterator.previous();
            } else {
                // maybe this is not always correct!
                toIndex = par.size() - par.ignoreAtEnd
                    - elementsAdded;
            }

            // applyChanges() returns true if the LM modifies its data,
            // so it must return new KnuthElements to replace the old ones
            if (currUpdate.inlineLM
                .applyChanges(par.subList(fromIndex + elementsAdded,
                                              toIndex + elementsAdded))) {
                // insert the new KnuthElements
                List<ListElement> newElements = currUpdate.inlineLM.getChangedKnuthElements(
                    par.subList(fromIndex + elementsAdded,
                                     toIndex + elementsAdded),
                     /*flaggedPenalty,*/ effectiveAlignment);
                // remove the old elements
                par.subList(fromIndex + elementsAdded,
                                toIndex + elementsAdded).clear();
                // insert the new elements
                par.addAll(fromIndex + elementsAdded, newElements);
                elementsAdded += newElements.size() - (toIndex - fromIndex);
            }
        }
        updateList.clear();
    }

    /**
     * Line area is always considered to act as a fence.
     * @param isNotFirst ignored
     * @return always true
     */
    @Override
    protected boolean hasLeadingFence(boolean isNotFirst) {
        return true;
    }

    /**
     * Line area is always considered to act as a fence.
     * @param isNotLast ignored
     * @return always true
     */
    @Override
    protected boolean hasTrailingFence(boolean isNotLast) {
        return true;
    }

    private HyphContext getHyphenContext(StringBuffer sbChars) {
        // Word mode (fop/CR-031): a word Word leaves whole gets no hyphenation point at all
        if (!hyphenatable(sbChars)) {
            return null;
        }
        // Find all hyphenation points in this word
        // (get in an array of offsets)
        // hyphenationProperties are from the block level?.
        // Note that according to the spec,
        // they also "apply to" fo:character.
        // I don't know what that means, since
        // if we change language in the middle of a "word",
        // the effect would seem quite strange!
        // Or perhaps in that case, we say that it's several words.
        // We probably should bring the hyphenation props up from the actual
        // TextLM which generate the hyphenation buffer,
        // since these properties inherit and could be specified
        // on an inline or wrapper below the block level.
        Hyphenation hyph = Hyphenator.hyphenate(hyphenationProperties.language.getString(),
                               hyphenationProperties.country.getString(),
                               getFObj().getUserAgent().getHyphenationResourceResolver(),
                               getFObj().getUserAgent().getHyphenationPatternNames(),
                               forPatternLookup(sbChars),
                               hyphenationProperties.hyphenationRemainCharacterCount.getValue(),
                               hyphenationProperties.hyphenationPushCharacterCount.getValue(),
                               getFObj().getUserAgent());
        // They hyph structure contains the information we need
        // Now start from prev: reset to that position, ask that LM to get
        // a Position for the first hyphenation offset. If the offset isn't in
        // its characters, it returns null,
        // but must tell how many chars it had.
        // Keep looking at currentBP using next hyphenation point until the
        // returned size is greater than the available size
        // or no more hyphenation points remain. Choose the best break.
        if (hyph != null) {
            return new HyphContext(hyph.getHyphenationPoints());
        } else {
            return null;
        }
    }

    /** Word mode's seam (fop/CR-031): whether a word may be hyphenated. @return true here */
    boolean hyphenatable(CharSequence word) {
        return true;
    }

    /** Word mode's seam (fop/CR-031): the word as the hyphenation patterns are asked about it.
     *  @return the word, here */
    String forPatternLookup(StringBuffer word) {
        return word.toString();
    }

    @Override
    public boolean hasLineAreaDescendant() {
        return true;
    }

    @Override
    public int getBaselineOffset() {
        return baselineOffset;
    }

    /**
     * Add the areas with the break points.
     *
     * @param parentIter the iterator of break positions
     * @param context the context for adding areas
     */
    @Override
    public void addAreas(PositionIterator parentIter,
                         LayoutContext context) {
        while (parentIter.hasNext()) {
            Position pos = parentIter.next();
            boolean isLastPosition = !parentIter.hasNext();
            if (pos instanceof SegmentedLineBreakPosition) {
                addSegmentedInlineArea(context, ((SegmentedLineBreakPosition) pos).segments,
                        (LineBreakPosition) pos, isLastPosition);
            } else if (pos instanceof PlacedLineBreakPosition && keepsColumnPositionInBand()) {
                addSegmentedInlineArea(context, java.util.Collections.singletonList((LineBreakPosition) pos),
                        (LineBreakPosition) pos, isLastPosition);
            } else if (pos instanceof LineBreakPosition) {
                addInlineArea(context, (LineBreakPosition) pos, isLastPosition);
            } else if ((pos instanceof NonLeafPosition) && pos.generatesAreas()) {
                addBlockArea(context, pos, isLastPosition);
            } else {
                /*
                 * pos was the Position inside a penalty item, nothing to do;
                 * or Pos does not generate an area,
                 * i.e. it stand for spaces, borders and padding.
                 */
            }
        }
        setCurrentArea(null); // ?? necessary
    }

    /**
     * Add a line with inline content
     * @param context the context for adding areas
     * @param lbp the position for which the line is generated
     * @param isLastPosition true if this is the last position of this LM
     */
    /**
     * Hook anchor-lines (fop/CR-088): the block's {@code docx4j:change-mark}, a paragraph mark's change, on its last
     * line: the last line of this manager's last paragraph, where this manager is the block's last child.
     * @param lineArea the line area
     */
    private void markChangeMark(LineArea lineArea) {
        Object mark = fobj.getForeignAttributes().get(org.apache.fop.layoutmgr.BlockLayoutManager.CHANGE_MARK);
        if (mark == null || getParent() == null) {
            return;
        }
        List<LayoutManager> siblings = getParent().getChildLMs();
        if (!siblings.isEmpty() && siblings.get(siblings.size() - 1) == this) {
            lineArea.setForeignAttribute(org.apache.fop.layoutmgr.BlockLayoutManager.CHANGE_MARK, (String) mark);
        }
    }

    private void addInlineArea(LayoutContext context, LineBreakPosition lbp,
            boolean isLastPosition) {
        parentLayoutManager.addChildArea(makeInlineLineArea(context, lbp, isLastPosition, lbp.lineHeight,
                lbp.baseline));
    }

    /**
     * Adds a visual line laid in a band's free segments (fop/CR-024 phase B): each segment's line is made as a line
     * of its own, at the visual line's height and baseline, so that it aligns and justifies in its own width; their
     * inline areas then go into one line area, at the first segment's start, with a space across each gap.
     * A page-number citation that resolves later re-aligns the whole line, not the segment it is in (a limit).
     */
    private void addSegmentedInlineArea(LayoutContext context, List<LineBreakPosition> segments,
            LineBreakPosition slbp, boolean isLastPosition) {
        // a paragraph with a fill or borders keeps the column's position and width, so that its borders run down
        // its margins through the band, as Word draws them; its lines are then placed in the segments from there,
        // and its fill is drawn per segment, and a bottom border in the band split by segment (§12.6, round 3, H)
        boolean keepsColumn = keepsColumnPositionInBand() && segments.get(0) instanceof PlacedLineBreakPosition;
        int shift = 0;
        boolean fill = false;
        org.apache.fop.traits.BorderProps bottomBorder = null;
        int padStart = 0;
        int padEnd = 0;
        int padAfter = 0;
        org.apache.fop.fo.properties.CommonBorderPaddingBackground bpb = fobj.getCommonBorderPaddingBackground();
        org.apache.fop.area.Area parentArea = keepsColumn ? parentLayoutManager.getParentArea(null) : null;
        keepsColumn = parentArea instanceof org.apache.fop.area.Block;
        if (keepsColumn) {
            PlacedLineBreakPosition first = (PlacedLineBreakPosition) segments.get(0);
            shift = first.bandStartIntrusion;
            org.apache.fop.area.Block block = (org.apache.fop.area.Block) parentArea;
            if (!block.keepsColumnPosition()) {
                block.setIPD(block.getIPD() + first.bandStartIntrusion + first.bandEndIntrusion);
                block.setKeepsColumnPosition(true);
            }
            fill = bpb.hasBackground();
            LineBreakPosition lastSegment = segments.get(segments.size() - 1);
            boolean paragraphsLastLine = lastSegment.parIndex == knuthParagraphs.size() - 1
                    && lastSegment.getLeafPos() >= knuthParagraphs.get(lastSegment.parIndex).size() - 1;
            if (paragraphsLastLine && block.getTrait(Trait.BORDER_AFTER) != null) {
                // the paragraph ends in the band: its bottom border is drawn under each segment, not under the object
                bottomBorder = (org.apache.fop.traits.BorderProps) block.getTrait(Trait.BORDER_AFTER);
                block.getTraits().remove(Trait.BORDER_AFTER);
                padAfter = bpb.getPaddingAfter(false, this);
            }
            if (fill || bottomBorder != null) {
                // the fill covers the paragraph's padding, as its own fill does elsewhere
                padStart = bpb.getPaddingStart(false, this);
                padEnd = bpb.getPaddingEnd(false, this);
            }
        }
        boolean wrap = fill || bottomBorder != null;
        LineArea visual = null;
        int x = 0;
        for (int k = 0; k < segments.size(); k++) {
            LineBreakPosition segment = segments.get(k);
            LineArea part = makeInlineLineArea(context, segment, isLastPosition && k == segments.size() - 1,
                    slbp.getLineHeight(), slbp.getBaseline());
            int start = part.getStartIndent() + shift;
            int segmentStart = start;
            int segmentWidth = 0;
            if (segment instanceof PlacedLineBreakPosition) {
                segmentStart = ((PlacedLineBreakPosition) segment).segmentStart + shift;
                segmentWidth = segment.lineWidth;
            }
            if (wrap) {
                // the segment as an inline area of its own, from its padding's start
                start = segmentStart - padStart;
            }
            if (visual == null) {
                visual = new LineArea(EN_START, 0, 0, 0);
                visual.setChangeBarList(getChangeBarList());
                if (start != 0) {
                    visual.addTrait(Trait.START_INDENT, start);
                }
                visual.setBPD(part.getBPD());
                visual.setBidiLevel(part.getBidiLevel());
                visual.addTrait(Trait.SPACE_BEFORE, slbp.getSpaceBefore());
                visual.addTrait(Trait.SPACE_AFTER, slbp.getSpaceAfter());
                x = start;
            } else if (start > x) {
                // the gap: from the end of the previous segment to this segment's first area
                org.apache.fop.area.inline.Space gap = new org.apache.fop.area.inline.Space();
                gap.setIPD(start - x);
                visual.addInlineArea(gap);
                gap.setParentArea(visual);
                x = start;
            }
            if (wrap) {
                org.apache.fop.area.inline.InlineParent box = new org.apache.fop.area.inline.InlineParent();
                int lead = part.getStartIndent() + shift - segmentStart;
                if (lead > 0) {
                    org.apache.fop.area.inline.Space s = new org.apache.fop.area.inline.Space();
                    s.setIPD(lead);
                    box.addChildArea(s);
                }
                for (Object o : part.getInlineAreas()) {
                    box.addChildArea((org.apache.fop.area.inline.InlineArea) o);
                }
                box.setIPD(Math.max(segmentWidth, box.getIPD()));
                box.setBPD(slbp.getLineHeight() + slbp.getSpaceAfter());
                if (padStart != 0) {
                    box.addTrait(Trait.PADDING_START, padStart);
                }
                if (padEnd != 0) {
                    box.addTrait(Trait.PADDING_END, padEnd);
                }
                if (bottomBorder != null) {
                    box.addTrait(Trait.BORDER_AFTER, bottomBorder);
                    if (padAfter != 0) {
                        box.addTrait(Trait.PADDING_AFTER, padAfter);
                    }
                }
                if (fill) {
                    org.apache.fop.layoutmgr.TraitSetter.addBackground(box, bpb, this, 0, 0,
                            box.getIPD() + padStart + padEnd, box.getBPD() + padAfter);
                }
                visual.addInlineArea(box);
                box.setParentArea(visual);
                x += box.getAllocIPD();
            } else {
                for (Object o : part.getInlineAreas()) {
                    org.apache.fop.area.inline.InlineArea area = (org.apache.fop.area.inline.InlineArea) o;
                    visual.addInlineArea(area);
                    area.setParentArea(visual);
                    x += area.getAllocIPD();
                }
            }
        }
        visual.setIPD(x - visual.getStartIndent());
        parentLayoutManager.addChildArea(visual);
    }

    /**
     * @return whether this manager's lines in a band laid in segments keep their paragraph at the column's position
     * and width (fop/CR-024 phase B): a paragraph of the flow's own with a fill or borders, whose borders Word draws
     * down its margins through the band and whose fill it draws per segment. A nested block, a list's, keeps
     * phase A's narrowing (a limit).
     */
    private boolean keepsColumnPositionInBand() {
        org.apache.fop.fo.properties.CommonBorderPaddingBackground bpb = fobj.getCommonBorderPaddingBackground();
        return (bpb.hasBackground() || bpb.hasBorder())
                && parentLayoutManager instanceof org.apache.fop.layoutmgr.BlockLayoutManager
                && parentLayoutManager.getParent() instanceof org.apache.fop.layoutmgr.FlowLayoutManager;
    }

    /**
     * Makes the line area of a line, at a height and baseline: the line's own, or its visual line's where it is one
     * segment of a band's visual line (fop/CR-024 phase B).
     */
    private LineArea makeInlineLineArea(LayoutContext context, LineBreakPosition lbp, boolean isLastPosition,
            int lineHeight, int baseline) {

        if (lbp.overflowToReport > 0) {
            // a line marked beside a side float and laid out as it is, not moved below the float: its overflow is
            // real, and reported now, once (fop/CR-031 §10)
            InlineLevelEventProducer.Provider.get(getFObj().getUserAgent().getEventBroadcaster())
                    .lineOverflows(this, getFObj().getName(), lbp.overflowLine, lbp.overflowToReport,
                            getFObj().getLocator());
            lbp.overflowToReport = 0;
        }

        KnuthSequence seq = knuthParagraphs.get(lbp.parIndex);
        int startElementIndex = lbp.startIndex;
        int endElementIndex = lbp.getLeafPos();

        // Word mode (fop/CR-031): a line with a tab on it is aligned as its tab stop says
        int lineAlignment = lineAlignment(seq, startElementIndex, endElementIndex,
                lbp.getLeafPos() < seq.size() - 1 ? textAlignment : textAlignmentLast);
        LineArea lineArea = new LineArea(lineAlignment,
                lbp.difference, lbp.availableStretch, lbp.availableShrink);
        lineArea.setChangeBarList(getChangeBarList());
        // hook anchor-lines (fop/CR-088): a paragraph mark's change, on the block's last line
        if (lbp.getLeafPos() >= seq.size() - 1 && lbp.parIndex == knuthParagraphs.size() - 1) {
            markChangeMark(lineArea);
        }

        if (lbp.startIndent != 0) {
            lineArea.addTrait(Trait.START_INDENT, lbp.startIndent);
        }
        if (lbp.endIndent != 0) {
            lineArea.addTrait(Trait.END_INDENT, lbp.endIndent);
        }
        lineArea.setBPD(lineHeight);
        lineArea.setIPD(lbp.lineWidth);
        lineArea.setBidiLevel(bidiLevel);
        lineArea.addTrait(Trait.SPACE_BEFORE, lbp.spaceBefore);
        lineArea.addTrait(Trait.SPACE_AFTER, lbp.spaceAfter);
        alignmentContext.resizeLine(lineHeight, baseline);

        if (seq instanceof Paragraph) {
            Paragraph currPar = (Paragraph) seq;
            // ignore the first elements added by the LineLayoutManager
            startElementIndex += (startElementIndex == 0) ? currPar.ignoreAtStart : 0;

            // if this is the last line area that for this paragraph,
            // ignore the last elements added by the LineLayoutManager and
            // subtract the last-line-end-indent from the area ipd
            if (endElementIndex == (currPar.size() - 1)) {
                endElementIndex -= currPar.ignoreAtEnd;
                lineArea.setIPD(lineArea.getIPD() - lastLineEndIndent.getValue(this));
            }
        }

        // ignore the last element in the line if it is a KnuthGlue object
        ListIterator seqIterator = seq.listIterator(endElementIndex);
        KnuthElement lastElement = (KnuthElement) seqIterator.next();
        // the TLM which created the last KnuthElement in this line
        LayoutManager lastLM = lastElement.getLayoutManager();
        // (Word mode, fop/CR-031: a line ending in a tab keeps it, the tab being no space)
        if (lastElement.isGlue() && !isTab((KnuthGlue) lastElement)) {
            // Remove trailing spaces if allowed so
            if (whiteSpaceTreament == EN_IGNORE_IF_SURROUNDING_LINEFEED
                    || whiteSpaceTreament == EN_IGNORE
                    || whiteSpaceTreament == EN_IGNORE_IF_BEFORE_LINEFEED) {
                endElementIndex--;
                // this returns the same KnuthElement
                seqIterator.previous();
                if (seqIterator.hasPrevious()) {
                    lastLM = ((KnuthElement) seqIterator.previous()).getLayoutManager();
                }
            }
        }

        // A centred last line that overflows is broken at the paragraph's closing glue, one element before its
        // forced break, and where white-space-treatment keeps a trailing glue nothing above takes that glue off.
        // It has no position: the line ends before the paragraph's closing elements, which no child made, so that
        // none is handed them and the last child is told it is last (fop/CR-042).
        if (seq instanceof Paragraph && endElementIndex >= seq.size() - ((Paragraph) seq).ignoreAtEnd) {
            endElementIndex = seq.size() - 1 - ((Paragraph) seq).ignoreAtEnd;
            lastLM = ((KnuthElement) seq.get(endElementIndex)).getLayoutManager();
        }

        // Remove leading spaces if allowed so
        if (whiteSpaceTreament == EN_IGNORE_IF_SURROUNDING_LINEFEED
                || whiteSpaceTreament == EN_IGNORE
                || whiteSpaceTreament == EN_IGNORE_IF_AFTER_LINEFEED) {
            // ignore KnuthGlue and KnuthPenalty objects
            // at the beginning of the line
            seqIterator = seq.listIterator(startElementIndex);
            while (seqIterator.hasNext()) {
                KnuthElement e = (KnuthElement) seqIterator.next();
                // (Word mode, fop/CR-031: a line broken at a tab begins with it, measured from the line's start)
                if (e.isBox() || e.isGlue() && isTab((KnuthGlue) e)) {
                    break;
                }
                startElementIndex++;
            }
        }
        // Add the inline areas to lineArea
        PositionIterator inlinePosIter = new KnuthPossPosIter(seq, startElementIndex,
                endElementIndex + 1);

        LayoutContext lc = LayoutContext.offspringOf(context);
        lc.setAlignmentContext(alignmentContext);
        lc.setSpaceAdjust(lbp.dAdjust);
        lc.setIPDAdjust(lbp.ipdAdjust);
        lc.setLetterSqueeze(lbp.letterSqueeze > 0
                ? letterSqueezeRatio(seq, startElementIndex, endElementIndex, lbp.letterSqueeze) : 0);
        double leaderRatio = leaderTakesStretch(seq, startElementIndex, endElementIndex, lbp.ipdAdjust);
        if (leaderRatio > 0) {
            lc.setIPDAdjust(leaderRatio);
            lc.setTextUnadjusted(true);
        }
        lc.setLeadingSpace(new SpaceSpecifier(true));
        lc.setTrailingSpace(new SpaceSpecifier(false));
        lc.setFlags(LayoutContext.RESOLVE_LEADING_SPACE, true);

        setCurrentArea(lineArea);
        setChildContext(lc);
        LayoutManager childLM;
        while ((childLM = inlinePosIter.getNextChildLM()) != null) {
            lc.setFlags(LayoutContext.LAST_AREA, (childLM == lastLM));
            childLM.addAreas(inlinePosIter, lc);
            lc.setLeadingSpace(lc.getTrailingSpace());
            lc.setTrailingSpace(new SpaceSpecifier(false));
        }
        lineAreasAdded(seq, startElementIndex, endElementIndex, lineArea);

        // if display-align is distribute, add space after
        if (context.getSpaceAfter() > 0
                && (!context.isLastArea() || !isLastPosition)) {
            lineArea.setBPD(lineArea.getBPD() + context.getSpaceAfter());
        }
        lineArea.finish();
        if (lineArea.getBidiLevel() >= 0) {
            BidiResolver.reorder(lineArea);
        }
        return lineArea;
    }

    /** Word mode's seam (fop/CR-031): the alignment of a line, which a tab on it may change.
     *  @return alignment, here */
    int lineAlignment(KnuthSequence seq, int from, int to, int alignment) {
        return alignment;
    }

    /** Word mode's seam (fop/CR-071): what a squeezed line's letters, its elements from and to, give up per
     *  millipoint of their width, for its squeeze in millipoints.
     *  @return 0, here */
    double letterSqueezeRatio(KnuthSequence seq, int from, int to, int squeeze) {
        return 0;
    }

    /** Word mode's seam (fop/CR-091): where a stretched line's stretch is to be taken by its table-of-contents
     *  leader alone, the adjustment ratio that gives the leader all of it, the line's text then kept at its width.
     *  @param seq the line's paragraph
     *  @param from the line's first element
     *  @param to its last element, inclusive
     *  @param ratio the line's adjustment ratio
     *  @return 0, here: the line's stretch is shared as XSL shares it */
    double leaderTakesStretch(KnuthSequence seq, int from, int to, double ratio) {
        return 0;
    }

    /** Word mode's seam (fop/CR-031): whether a glue is a tab, which is no space to drop at a line's ends.
     *  @return false here */
    boolean isTab(KnuthGlue glue) {
        return false;
    }

    /** Word mode's seam (fop/CR-031): a line's inline areas have been added (its page-number tabs and leaders
     *  are settled here). */
    void lineAreasAdded(KnuthSequence seq, int from, int to, LineArea lineArea) {
    }

    /**
     * Add a line with block content
     * @param context the context for adding areas
     * @param pos the position for which the line is generated
     * @param isLastPosition true if this is the last position of this LM
     */
    private void addBlockArea(LayoutContext context, Position pos, boolean isLastPosition) {
        /* Nested block-level content;
         * go down the LM stack again;
         * "unwrap" the positions and put the child positions in a new list.
         * The positionList must contain one area-generating position,
         * which creates one line area.
         */
        List<Position> positionList = new ArrayList<>(1);
        Position innerPosition = pos.getPosition();
        positionList.add(innerPosition);

        // do we have the last LM?
        LayoutManager lastLM = null;
        if (isLastPosition) {
            lastLM = innerPosition.getLM();
        }

        LineArea lineArea = new LineArea();
        lineArea.setChangeBarList(getChangeBarList());
        setCurrentArea(lineArea);
        LayoutContext lc = LayoutContext.newInstance();
        lc.setAlignmentContext(alignmentContext);
        setChildContext(lc);

        PositionIterator childPosIter = new PositionIterator(positionList.listIterator());
        LayoutContext blocklc = LayoutContext.offspringOf(context);
        blocklc.setLeadingSpace(new SpaceSpecifier(true));
        blocklc.setTrailingSpace(new SpaceSpecifier(false));
        blocklc.setFlags(LayoutContext.RESOLVE_LEADING_SPACE, true);
        LayoutManager childLM;
        while ((childLM = childPosIter.getNextChildLM()) != null) {
            // set last area flag
            blocklc.setFlags(LayoutContext.LAST_AREA,
                             (context.isLastArea() && childLM == lastLM));
            blocklc.setStackLimitBP(context.getStackLimitBP());
            // Add the line areas to Area
            childLM.addAreas(childPosIter, blocklc);
            blocklc.setLeadingSpace(blocklc.getTrailingSpace());
            blocklc.setTrailingSpace(new SpaceSpecifier(false));
        }
        lineArea.updateExtentsFromChildren();
        if (lineArea.getBidiLevel() >= 0) {
            BidiResolver.reorder(lineArea);
        }
        lineArea.completeTraits(fobj.getUserAgent());
        parentLayoutManager.addChildArea(lineArea);
    }

    /** {@inheritDoc} */
    @Override
    public void addChildArea(Area childArea) {
        // Make sure childArea is inline area
        if (childArea instanceof InlineArea) {
            Area parent = getCurrentArea();
            if (getContext().resolveLeadingSpace()) {
                addSpace(parent, getContext().getLeadingSpace().resolve(false),
                        getContext().getSpaceAdjust());
            }
            parent.addChildArea(childArea);
        }
    }

    // --------- Property Resolution related functions --------- //

    /** {@inheritDoc} */
    @Override
    public boolean getGeneratesBlockArea() {
        return true;
    }

    /** {@inheritDoc} */
    @Override
    public boolean getGeneratesLineArea() {
        return true;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isRestartable() {
        return true;
    }

    /**
     * Whether this LM can handle horizontal overflow error messages (only a BlockContainerLayoutManager can).
     * @param milliPoints horizontal overflow
     * @return true if handled by a BlockContainerLayoutManager
     */
    public boolean handleOverflow(int milliPoints) {
        if (getParent() instanceof BlockLayoutManager) {
            return ((BlockLayoutManager) getParent()).handleOverflow(milliPoints);
        }
        return false;
    }
}
