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
 * Apache FOP 2.12: Word mode's break opportunities, moved from docx4j-export-fo (fop/CR-031, docx4j CR-071). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.layoutmgr.word;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.fop.fonts.GlyphMapping;
import org.apache.fop.text.linebreak.LineBreakStatus;
import org.apache.fop.text.linebreak.LineBreakUtils;

/**
 * Where a line may be broken inside a run of text, as Word mode's line manager
 * ({@code org.apache.fop.layoutmgr.inline.WordLineLayoutManager}) will break it. Moved from docx4j-export-fo with its
 * entry points unchanged (fop/CR-031, docx4j CR-071 D6): docx4j's {@code TableWriter} calls {@link #breakBefore}
 * while it writes the FO, before any factory exists, by reflection.
 *
 * <p>The opportunities are FOP's own: {@link LineBreakStatus}, its table-driven
 * UAX #14 implementation, is what {@code TextLayoutManager.getNextKnuthElements}
 * consults character by character, and it is consulted here the same way.  On top
 * of that come the adjustments the line manager makes for Word (word-layout-rules.md
 * &#xa7;4.3), stated once here so that the line manager and anything measuring text
 * ahead of it cannot drift apart:</p>
 * <ul>
 * <li>{@link #noBreakAfter}: Word does not break after a solidus, where UAX #14 lets
 *     FOP break;</li>
 * <li>{@link #noBreakBetween}: nor between a letter and a reverse solidus, where
 *     FOP's pair table does.  Both of these are applied by
 *     {@code WordLineLayoutManager.suppressWordBreaks};</li>
 * <li>{@link #startsSolidusLedWord}: Word breaks before a solidus-led word that
 *     follows a space, where UAX #14's LB13 forbids a break before class SY
 *     ({@code WordLineLayoutManager.solidusLeadingBreaks}).</li>
 * </ul>
 *
 * <p>The autofit column sizer ({@code org.docx4j.convert.out.fo.TableWriter}) takes a
 * cell's minimum width to be its widest run between these opportunities, so a URL
 * is measured to its {@code ?} and its hyphens, where it will be broken, rather than
 * whole.  Two things the line manager can also do are deliberately <em>not</em>
 * opportunities here.  Hyphenation points: FOP inserts them into a word only where
 * the block asks to be hyphenated, and whether Word lets hyphenation narrow a column
 * is unmeasured (the reference machine hyphenates none of the corpus documents that
 * ask for it), so the minimum stays the whole word - a column is then never narrower
 * than the text needs with hyphenation off, which is how the harness scores.  And the
 * emergency break (&#xa7;4.3, &#xa7;6.11), which splits a word wider than its measure
 * at whatever character reaches the edge: it is a consequence of the width, not an
 * input to it - fed back into the sizer it would make every minimum one character,
 * which is not what Word does when it sizes a column.</p>
 *
 * <p>The @since tags are docx4j's releases.</p>
 */
public final class WordBreakOpportunities {

    private WordBreakOpportunities() {
    }

    /** Whether {@link #applyWordPairTable} has run. */
    private static boolean pairTableApplied;

    /** The cells {@link #applyWordPairTable} changed, each {before, after, FOP's value}, for
     *  {@link #restoreFopPairTable}. */
    private static final List<int[]> CHANGED = new ArrayList<int[]>();

    private static final Log LOG = LogFactory.getLog(WordBreakOpportunities.class);

    /**
     * Word does not break a line after a solidus: a URL, or a pair of words joined by
     * a slash, goes whole to the next line (word-layout-rules.md &#xa7;4.3).
     */
    public static boolean noBreakAfter(char c) {
        return c == '/';
    }

    /**
     * Whether a break UAX #14 (as FOP applies it) allows between these two adjacent
     * characters is one Word does not take: after a solidus ({@link #noBreakAfter}),
     * or between a letter and a reverse solidus.  FOP's pair table was generated from
     * a Unicode version before 9.0, whose LB24 added {@code (AL|HL) x (PR|PO)}, so it
     * broke {@code Quejas|\Clientes}; Word sets the token whole (measured on a
     * 311-page corpus document whose category column holds
     * {@code Quejas\Clientes\Minoristas}: Word's line holds it whole, three times over,
     * where ours broke it before each backslash).  A letter here is class AL after LB1's
     * resolution, as {@link LineBreakStatus} resolves it.
     *
     * <p>Since fop/CR-070 the table itself holds LB24 (AL x PR and AL x PO an indirect
     * break, both modes), so the letter-and-backslash and per-cent rules
     * ({@link #noBreakBeforePerCent}) find no break left to refuse; they stay as
     * predicates. The reason this rule was once the backslash's alone was a misreading:
     * two corpus templates' {@code $table.temps_ligne$} tokens, whose trailing {@code $}
     * Word puts on a line of its own, were taken for a break Word takes between a letter
     * and a dollar sign. The token is 1.25pt wider than its 88.2pt cell, and the lone
     * {@code $} is Word's character break of a word wider than its measure, which falls
     * wherever the edge does (Word rounds dx17-lb24-w1 and dx17-lb24-w2, Enterprise CR-001
     * &#xa7;6.6 item 103): Word keeps a letter with a following $, euro, pound, yen,
     * per-cent or degree sign wherever the word fits a line, and Word mode's emergency
     * break splits a word that does not at the edge, the sign included.</p>
     *
     * @param after the following character, or -1 where it is not known (only the
     *        solidus rule then applies)
     */
    public static boolean noBreakBetween(char before, int after) {
        if (noBreakAfter(before)) {
            return true;
        }
        if (after == '\\' && isLetter(before)) {
            return true;
        }
        return noBreakBeforePerCent(before, after);
    }

    /**
     * Word does not break between a letter and a <b>per-cent sign</b>, where FOP did.
     *
     * <p>Same root as the reverse solidus above: FOP's pair table predated Unicode 9.0's
     * LB24, which added {@code (AL|HL) x (PR|PO)}, so it held {@code AL x PO} as a
     * <em>direct</em> break and set {@code VAT|%}. Word keeps the sign with the word.
     * {@code NU x PO} is already indirect in the table, so {@code 100%} never broke.</p>
     *
     * <p>Measured on corpus document {@code 5253} on a 100pt Courier measure, which is
     * one of the two break defects that took its page from Word's 14 to 15.</p>
     *
     * <p>The rule was the per-cent sign's and not the whole of class PO, as the reverse
     * solidus rule was the backslash's and not the whole of PR. Since fop/CR-070 the pair
     * table holds all of LB24 (a currency sign and a degree sign measured as Word's, Word
     * rounds dx17-lb24-w1 and dx17-lb24-w2), so this finds no break left to refuse.</p>
     *
     * @since 17.2.0 (CR-001 batch 48 item 3)
     */
    public static boolean noBreakBeforePerCent(char before, int after) {
        return after == '%' && isLetter(before);
    }

    /**
     * Word breaks <b>after</b> a hyphen followed by a digit, where UAX #14 does not.
     *
     * <p>Rule LB25 keeps a hyphen with the number after it - FOP's pair table holds
     * {@code HY x NU} as an <em>indirect</em> break, which without an intervening space
     * is no break at all - so {@code 1997-05-12}, {@code 2013-2014}, {@code ISO-8601}
     * and {@code T-1000} are unbreakable tokens, where the same hyphen before a letter
     * ({@code HY x AL}, a direct break) breaks: {@code x-|y}. Word breaks after the
     * hyphen in both.</p>
     *
     * <p>Measured on corpus document {@code 5253} on a 100pt Courier measure, the other
     * half of the page it lost against Word's 14.</p>
     *
     * <p>It is the hyphen's rule, not every dash's, and the class decides rather than a
     * list of characters: measured on FOP's own table, U+002D HYPHEN-MINUS is the only
     * HY, while U+2010 HYPHEN, U+2012 FIGURE DASH and U+2013 EN DASH are all BA - which
     * is a direct break before a digit already - and U+2011 NON-BREAKING HYPHEN is GL,
     * which must not break at all. So only the hyphen-minus is touched.</p>
     *
     * @since 17.2.0 (CR-001 batch 48 item 3)
     */
    public static boolean breakBetween(char before, int after) {
        if (after < 0 || after > Character.MAX_VALUE) {
            return false;
        }
        return LineBreakUtils.getLineBreakProperty(before) == LineBreakUtils.LINE_BREAK_PROPERTY_HY
                && LineBreakUtils.getLineBreakProperty((char) after)
                        == LineBreakUtils.LINE_BREAK_PROPERTY_NU;
    }

    /**
     * Whether a line may break between the last character of one text and the first of
     * the next - the seam of two runs - as it may between the same two characters inside
     * one text.  Each {@code FOText} gets its own {@link LineBreakStatus}, and UAX #14
     * decides a break before a character from the pair it makes with the one before it,
     * so the opportunity after a hyphen which ends one {@code fo:inline} is not seen
     * when the next begins; what FOP puts at such a seam instead is a <em>flagged</em>
     * penalty after a {@code -} or {@code /}, which the breaking algorithm ignores with
     * hyphenation off and would take after a solidus with it on.  Word breaks after the
     * hyphen whichever run it is in, and never after the solidus.  The same pair table,
     * with Word's adjustments, gives the answer for the seam
     * ({@code WordLineLayoutManager.seamBreaks}) - but only for a run ending in a
     * <b>hyphen or dash</b>, which is the population that was measured (107 lines Word
     * breaks at such a seam over three corpora).  Reading every pair the table allows
     * was measured too and costs two documents: Word keeps {@code 4፡30} - an Ethiopic
     * word space, class BA, between digits - and {@code $${{...}}} whole where the pair
     * table breaks after the {@code ፡} and between the two {@code $} (0.4627 -> 0.3881
     * and 0.9570 -> 0.9355 of Word's lines), so a seam at any other character is left
     * as FOP has it.  A space on either side is FOP's own business and is not a seam.
     *
     * @since 17.2.0
     */
    public static boolean breakAtSeam(char before, char after) {
        if (!isHyphenOrDash(before) || GlyphMapping.isSpace(after)) {
            return false;
        }
        return breakBefore(new String(new char[] { before, after }))[1];
    }

    /** A hyphen-minus, hyphen, figure dash, en dash, em dash or horizontal bar. */
    private static boolean isHyphenOrDash(char c) {
        return c == '-' || c == '\u2010' || c == '\u2012' || c == '\u2013' || c == '\u2014' || c == '\u2015';
    }

    /** Class AL, including what LB1 resolves to it (AI, SG, XX, an unassigned code point,
     *  and SA where it is not a combining mark). */
    private static boolean isLetter(char c) {
        byte cls = LineBreakUtils.getLineBreakProperty(c);
        switch (cls) {
            case LineBreakUtils.LINE_BREAK_PROPERTY_AL:
            case LineBreakUtils.LINE_BREAK_PROPERTY_AI:
            case LineBreakUtils.LINE_BREAK_PROPERTY_SG:
            case LineBreakUtils.LINE_BREAK_PROPERTY_XX:
            case 0:
                return true;
            case LineBreakUtils.LINE_BREAK_PROPERTY_SA:
                int type = Character.getType(c);
                return type != Character.COMBINING_SPACING_MARK && type != Character.NON_SPACING_MARK;
            default:
                return false;
        }
    }

    /**
     * Whether the text at {@code i} opens a solidus-led word: one or more solidi
     * followed by a letter or digit ({@code /Registration}, {@code //server}).  Word
     * breaks before such a word where it follows a space; UAX #14 does not (LB13).
     * {@code / } on its own, or a solidus that ends the text, is not one.
     */
    public static boolean startsSolidusLedWord(CharSequence text, int i) {
        int n = text.length();
        if (i < 0 || i >= n || text.charAt(i) != '/') {
            return false;
        }
        int j = i + 1;
        while (j < n && text.charAt(j) == '/') {
            j++;
        }
        return j < n && Character.isLetterOrDigit(text.charAt(j));
    }

    /**
     * Teach FOP's own pair table that a hyphen before a digit breaks, so that its text
     * managers split the box there.
     *
     * <p>{@link #breakBetween} states the rule, and that is enough for anything which
     * <em>measures</em> text ({@link #breakBefore}, and through it the autofit sizer and
     * {@link #breakAtSeam}). It is not enough for the line itself: FOP decides where a
     * word may break while it builds the Knuth elements, in
     * {@code TextLayoutManager.getNextKnuthElements}, and a break it does not see is a
     * box it does not split - there is no penalty for the line manager to relax
     * afterwards, as there is for the seam and the solidus-led word. The one lever that
     * does not mean reimplementing that method is the table it reads:
     * {@code LineBreakUtils.PAIR_TABLE[HY][NU]} goes from {@code INDIRECT_BREAK} - a
     * break only across a space, so none inside {@code 1997-05} - to
     * {@code DIRECT_BREAK}, which is what the table already holds for {@code HY x AL}.
     *
     * <p><b>Its reach.</b> The table is static, so the change is process-wide: every FOP
     * layout in the JVM sees it, not only Word mode's. That is why it is done only when a
     * factory is built with Word mode on and {@code breakOpportunities} (default true), and
     * why it is worth saying out loud - a host doing its own FOP work beside docx4j would
     * inherit it. It goes through the fork's own override,
     * {@code LineBreakUtils.setLineBreakPairProperty} (hook pair-table).
     * The narrower alternative, splitting the box in the line manager afterwards, means
     * building a {@code GlyphMapping} and re-indexing every {@code LeafPosition} of the
     * text manager, which is a great deal more to go wrong in the hottest path of the
     * exporter.
     *
     * <p>Idempotent, and a no-op where FOP's table has changed shape (a value other
     * than the {@code INDIRECT_BREAK} measured here is left alone and logged).
     *
     * <p>Since 17.3.1 it also lets a line break at a space before {@code , . : ; ? !}
     * ({@link #breakAfterSpacesBeforePunctuation}).</p>
     *
     * @since 17.2.0 (CR-001 batch 48 item 3)
     */
    public static synchronized void applyWordPairTable() {
        if (pairTableApplied) {
            return;
        }
        pairTableApplied = true;
        int hyProp = LineBreakUtils.LINE_BREAK_PROPERTY_HY;
        int nuProp = LineBreakUtils.LINE_BREAK_PROPERTY_NU;
        PairWriter write = (before, after, value) -> CHANGED.add(new int[] {before, after,
                LineBreakUtils.setLineBreakPairProperty(before, after, value)});
        byte was = pair(hyProp, nuProp);
        if (was != LineBreakUtils.INDIRECT_BREAK) {
            LOG.info("FOP's line-break pair table holds HY x NU as " + was
                    + ", not the indirect break this was measured against; left alone");
        } else {
            write.set(hyProp, nuProp, LineBreakUtils.DIRECT_BREAK);
        }
        breakAfterSpacesBeforePunctuation(write);
    }

    /**
     * Put FOP's own values back in the cells {@link #applyWordPairTable} changed, so that the next Word-mode factory
     * applies Word's again. For a JVM whose other FOP layouts must see UAX #14 as FOP has it after Word mode ran:
     * fop-core's own test suite, whose {@code LineBreakStatusTestCase} reads the table (fop/CR-031 §3.5).
     */
    public static synchronized void restoreFopPairTable() {
        for (int i = CHANGED.size() - 1; i >= 0; i--) {
            int[] c = CHANGED.get(i);
            LineBreakUtils.setLineBreakPairProperty(c[0], c[1], (byte) c[2]);
        }
        CHANGED.clear();
        pairTableApplied = false;
    }

    /**
     * Word breaks at a <b>space before</b> {@code , . : ;} (UAX #14 class IS) and {@code ? !}
     * (class EX), where UAX #14's rule LB13 forbids it - "do not break before ... even
     * after spaces" - and FOP's pair table with it.
     *
     * <p>Measured on the break-after-space-uax14 probe (CR-001 batch 52): ragged paragraphs
     * whose first line holds {@code ... WORD} with a point to spare but not
     * {@code ... WORD ,}; for each of {@code " ,"} {@code " ."} {@code " ?"} {@code " :"}
     * {@code " ;"} {@code " !"} Word ends the line with WORD and begins the next with the
     * punctuation, where docx4j took WORD down with it.  The ellipsis (class IN) already
     * breaks after a space, as does a space before an opening bracket, and both agree.
     * 69 lines of ledger8's 80 near misses are this shape.</p>
     *
     * <p>So the pair (X, IS) and (X, EX) goes from a prohibited break to an indirect one,
     * which is a break only across spaces: {@code WORD,} stays whole.  Only for a class X
     * that may break across spaces before a letter at all ({@code X x AL} not prohibited),
     * so that LB14's {@code ( ,} and LB12's no-break space keep their hold.  Closing
     * brackets and SY are not measured and left as they are.  @since 17.3.1</p>
     */
    private static void breakAfterSpacesBeforePunctuation(PairWriter write) {
        int al = LineBreakUtils.LINE_BREAK_PROPERTY_AL;
        int changed = 0;
        for (int before = 1; ; before++) {
            byte toLetter;
            try {
                toLetter = pair(before, al);
            } catch (RuntimeException e) {
                break;   // past the table
            }
            if (toLetter == LineBreakUtils.PROHIBITED_BREAK || toLetter == LineBreakUtils.COMBINING_PROHIBITED_BREAK) {
                continue;
            }
            for (int after
                    : new int[] { LineBreakUtils.LINE_BREAK_PROPERTY_IS, LineBreakUtils.LINE_BREAK_PROPERTY_EX }) {
                if (pair(before, after) == LineBreakUtils.PROHIBITED_BREAK) {
                    write.set(before, after, LineBreakUtils.INDIRECT_BREAK);
                    changed++;
                }
            }
        }
        LOG.debug("break after spaces before IS and EX: " + changed + " pairs");
    }

    private static byte pair(int before, int after) {
        return LineBreakUtils.getLineBreakPairProperty(before, after);
    }

    private interface PairWriter {
        void set(int before, int after, byte value);
    }

    /**
     * For each character of {@code text}, whether a line may be broken immediately
     * before it, as the line manager will decide: UAX #14 as FOP applies it (a
     * mandatory break counts), less the breaks of {@link #noBreakBetween}, plus the
     * break before a solidus-led word after a space.  Index 0 is never a break (LB2).
     *
     * <p>The text is one text node's worth, as FOP sees it: a new
     * {@link LineBreakStatus} for each, which is why a word running across two
     * {@code fo:inline}s cannot break at the seam - FOP's text managers do not either,
     * and a trailing space is the one thing that breaks there.</p>
     */
    public static boolean[] breakBefore(CharSequence text) {
        int n = text.length();
        boolean[] out = new boolean[n];
        LineBreakStatus status = new LineBreakStatus();
        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            boolean brk;
            switch (status.nextChar(c)) {
                case LineBreakStatus.DIRECT_BREAK:
                case LineBreakStatus.INDIRECT_BREAK:
                case LineBreakStatus.COMBINING_INDIRECT_BREAK:
                case LineBreakStatus.EXPLICIT_BREAK:
                    brk = true;
                    break;
                default:
                    brk = false;
            }
            if (i > 0) {
                char prev = text.charAt(i - 1);
                if (brk) {
                    if (noBreakBetween(prev, c)) {
                        brk = false;
                    }
                } else if (GlyphMapping.isSpace(prev) && startsSolidusLedWord(text, i)) {
                    brk = true;
                } else if (breakBetween(prev, c)) {
                    brk = true;
                }
            }
            out[i] = brk;
        }
        return out;
    }
}
