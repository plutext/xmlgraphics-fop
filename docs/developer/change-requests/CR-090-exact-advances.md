# CR-090: Word's compression cap, on the font's exact advances

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` at f77785682 on 2026-12-14 (a merge commit, after `fop/CR-091`'s), on Jason's word here ("merge CR-090
  and CR-091"), after docx4j-76's gate x784/x785 on r149 (§5.1). Built on branch `CR-090-cap-rounding`, cut from
  `2.12-docx4j.4` at d52408130, `.4` (with `fop/CR-088` and `fop/CR-089`) merged in at e63e2a44e (code b8260cbd7 and
  10ce53baa), drop r149. The first build (§6) failed its corpus check and was replaced.
  - Ordered: by Jason here on 2026-12-14, "Build after CR-089 (Recommended)", on docx4j-76's request from his drift
    work; then, the first build failing, "Ask for a Word probe first"; then, on the probe's answer, "Rebuild it to
    Word's rule (Recommended)".
- **Serves:** docx4j-76's drift work (Jason: "Old drifts behind correct fixes"), ndb dc5d0f4350; docx4j-76's round
  justcap.
- **Capability:** `exact-advances`, the 53rd.
- **Upstream:** none. Word mode's line breaking, the fork's own.
- **Registry:** `fop/CR-090`, done.

## 1. The case

docx4j-76's report. ndb dc5d0f4350 (Windows target), page 5: a justified Arial 10 paragraph in a table cell, "a) Have a
substantial adverse effect, either directly…". Word breaks its first line after "directly" (6 lines); the fork broke
before it (7 lines), and every later page drifted (+11.5, then +23, +46pt).

- Word compresses the line's 7 spaces to 2.159pt, 9 dots of a 12-dot space: exactly its 25% cap.
- By the font's exact advances the line needs 24.967% (natural 224.5557pt, measure 219.70, space 2.7783).
- `WordLineLayoutManager.fitsByShrinkingSpaces` measured `difference` -4862 against an allowance of 0.25 × 7 × 2778
  = 4861.5 millipoints, and refused the line by half a millipoint.
- The line's boxes sum to 224562 millipoints: each of the 46 glyph advances is rounded to a millipoint (docx4j's
  widths, Word's at the size), 6.3 over the line; the space is rounded down from 2778.32.

With `maxSpaceShrink=0.2505` docx4j-76 had all 23 pages within 0.8pt of Word, lines within 1pt from 330 of 1656 to
1566 of 1641. The cap itself is right (docx4j's register, justified-compression-cap).

## 2. Word's rule: the round justcap

docx4j-76's round justcap (`word_justify_cap_probes.py`): 15 files, a face, size and number of spaces each (Arial 10
and 11, Times New Roman 12, Calibri 11, Corbel 9.5; 4, 7 and 12 spaces), each paragraph a case whose next word needs
the spaces compressed by 24.90, 24.95, 24.98, 25.00, 25.02, 25.05, 25.10 or 25.20% of their width by Word's own faces'
exact advances (`justcap-cases.tsv`). Printed through Word 365 on the FX DocuPrint C2255 (300 dpi), Microsoft Print to
PDF (600 dpi) and Word for Mac: **the three decide all 120 cases alike.** So there are no device dots.

- Word takes the word where the excess over the cap, by the exact advances, is at most about half a millipoint: by the
  table, +0.45 taken (Arial 11, 7 spaces, "25.00") and +0.6 refused (Arial 10, 12 spaces, "25.00"); every case
  further either side as that.
- The fork today (the rounded widths): 79 of the 96 cases in the four faces docx4j draws as Word's (Corbel is a
  substitute there), erring both ways by face (Arial 11 too strict, Calibri 11 too loose).

## 3. The change

- **`org.apache.fop.fonts.ExactAdvances`** (new): font metrics that know their glyphs' advances unrounded,
  `getExactWidth(glyph, size)` in millipoints, NaN where unknown. docx4j's `WordWidthsLazyFont` already holds them
  (`exact`, from the font's design units): it implements this as `ex[idx] * size / 1000.0`, with `getWidth`'s index.
- **`WordLineLayoutManager.fitsByShrinkingSpaces`:** where every text font on the line implements it
  (`exactCorrection`), the line's width and its spaces' after its last tab are corrected by each glyph's exact advance
  less the whole millipoints it was laid out with, walking the glyphs as `GlyphMapping` measured them (its substituted
  characters where it has them, `Font.getCharWidth` for the rounded advance); the word is taken iff the excess is at
  most `EXACT_CAP_TOLERANCE`, 0.57 millipoints. Kerning, letter spacing and anything not a font's text are left as laid
  out. Elsewhere, or where a glyph can't be placed, the rounded test, as before.
- **The tolerance:** computed here from docx4j's exact advances, justcap's highest taken case is +0.5615 and its lowest
  refused +0.5859 (the table's +0.45 and +0.6, about 0.1 below ours on every case of a file: the table's natural widths
  are to 0.0001pt); 0.57 lies between. It is fitted to that pair, 0.024 millipoints apart; a line that close to Word's
  edge is rare.
- The walk starts at a paragraph's first box: at a paragraph's start `active.position` is that box, not a break.
- Capability `exact-advances` (`Docx4jFop.EXACT_ADVANCES`): docx4j implements the interface where the fork carries it.

## 4. Tests

`ExactAdvancesCapTestCase` (Word mode, through `XMLRenderer`'s fonts): Courier with every advance 600.4/1000 em (12pt:
7204.8 exactly, laid out 7205) and 599.6 (7195.2, laid out 7195), each with and without the interface, the measure set
to the millipoint. The longer: 194.53pt taken exactly (an excess of -0.4), refused by the rounded widths (7210 of
7205); 194.529pt refused exactly (+0.6). The shorter: 194.268pt refused exactly (+2.4), taken by the rounded widths;
194.271pt taken exactly. The removed `CapRoundingTestCase` was the first build's. With `GreedyLineBreakingTestCase`,
Word's `HyphenationTestCase`, `JustifiedTabLineTestCase`, `WpJustificationTestCase` and `TabStopTestCase`: 57 of 57 on
an overlay of r147.

## 5. Measured

- **justcap through docx4j** (r147 with this change as an overlay, and a scratch copy of docx4j's `WordWidthsLazyFont`
  implementing the interface, `~/fop-session-tools/2026-12-14-cr090-build/wwsrc/`; docx4j-76's FOs on r144, read with
  its reader): **96 of 96 as Word** in Arial 10 and 11, Times New Roman 12 and Calibri 11; 79 of 96 without the change.
  Corbel 9.5, a substitute face in docx4j, 12 of 24 either way.
- **The corpus lines:** dc5d0f4350's first line on page 5 an excess of -6.4 (taken, as Word); real 177's §9 line +2.05
  (refused, as Word, which the first build had taken). real2 3640's line comes to -3.7 in docx4j's face and is taken;
  Word refuses it in Corbel 9.5, its substitute for Akkurat-Light, which docx4j doesn't draw: a font-substitution
  difference, as justcap's Corbel cases.
- **CI's command** on r7910: 4504 tests, 0 failures, checkstyle 0, spotbugs 0 (10ce53baa; the run before it, b8260cbd7,
  failed spotbugs on an unconfirmed cast of `getFontMetrics()`, now read once).
- **Drop r149** (`~/fop-renderers/r149-CR-090-10ce53baa/`, core sha256 55e8cd76...; events and util r142's; r7910
  `~/cp/r149/`).
- **The corpus** (fs9 on r7910, with the scratch `WordWidthsLazyFont` in front: `cp-fs9-r149x.txt`, `~/cp/ww-exact`),
  r149x against r142: 539 the same, 16 date fields, one mover, real2 3640, away from Word (`wordcheck.py`: the
  substitution case above). Without docx4j's side nothing reaches the new test: `exactCorrection` finds no font with
  the interface (docx4j-76's control x782/x783 on r149 equals x778/x779, scores and events).

### 5.1 The gate

docx4j-76 on r7910, 2026-12-14: control **x782/x783** (fs96 on r149, no interface) equals x778/x779 on r147, scores and
events. Candidate **x784/x785** (fs97: docx4j 7acd34e4f with `WordWidthsLazyFont` implementing `ExactAdvances` as
`ex[idx] * size / 1000.0` through its `exactIndex`, else NaN; compiled against r149) against the control: PASS.
- Up: ndb dc5d0f4350 0.9722 to 0.9986 (in the n, o and balloons sets); ndb 0d67ac6183 0.9452 to 0.9534; the probe
  justified-compression-floor 0.9941 to 1.0.
- Down: only real2 3640, 0.9211 to 0.9199, the Corbel substitution case (§5).
- real, real3, c2, cn, cn balloons and the CR-100 probes unchanged; real 177 1.0 in both. Events equal per document.
- docx4j's side is held as a patch (`~/claude-scratch-archive/docx4j/cr090-exact/held-cr090.patch`): docx4j builds
  against the released `.3`, so it lands when a released renderer carries the interface.

**The merge is Jason's.**

## 6. The first build, replaced

The first build allowed a rounding bound: a line over the cap by no more than half a millipoint for each character and
space on it fitted. It is kept here as the record of why it went.

### 6.1 The change

`fitsByShrinkingSpaces`: a line whose spaces must shrink past the cap by no more than the rounding of its widths fits.
The bound (`roundingBound`) is half a millipoint for each character of the line's text (each text box's glyph
mapping's length, `TextLayoutManager.getMappings` read by the box's own index) and each space (each glue of width), from
the last break to the candidate. Not `getWordChars`, which adds a hyphenation pass's offset to the index and read past
the mappings when the breaker called it during that pass (CI's first run, `HyphenationTestCase`).
It is the most the widths' rounding can move the line's measure: each glyph's advance and each space is rounded once.
It is read only where the cap refuses the line. Every path through the cap test takes it: the line's own fit, a
hyphenation fragment's (`maxHyphenSpaceShrink`), and `fitsAt`, whether a line would still fit ending at an element
(the tab rules). No attribute and no capability: a fix to Word mode.

### 6.2 Tests

`CapRoundingTestCase` (Word mode, Courier 12, exact widths, the measure set to the millipoint): a line at the cap
fits; over it by 1 and by 10 millipoints, within its 14, it fits; over it by 40 it doesn't. The in-rounding case fails
without the change. `GreedyLineBreakingTestCase` unchanged.

### 6.3 Measured

- dc5d0f4350 through docx4j (`RenderFo` on r142 with the change as an overlay, docx4j-76's FO): the line breaks after
  "directly", as Word; the document's text, page by page, is identical to docx4j-76's render at
  `maxSpaceShrink=0.2505`. Without the change the overlay's render equals docx4j's own.
- CI's command on r7910: 4475 tests, 0 failures, checkstyle 0, spotbugs 0 (85ab194ad; the first run, f8d79ecfc, had
  `HyphenationTestCase`'s error, §2).
- Drop r145 (`~/fop-renderers/r145-CR-090-85ab194ad/`, the core jar from that build, sha256 f03c0d6e...; events and
  util r142's; r7910 `~/cp/r145/`). Against r142's jar only `WordLineLayoutManager`'s classes differ.
- **The corpus (fs9) on r7910, r145 against r142: FAILED.** 538 the same, 16 date fields, and two movers, both away
  from Word (`wordcheck.py`):
  - real 177, §9's first line "Die Nichtigkeit einer einzelnen Bestimmung": over the cap by 8 millipoints by the
    rounded widths (3064 against an allowance of 3056, four spaces of 3056); the bound, 19.5, took it. Word refuses
    it and sets "Die Nichtigkeit einer einzelnen" stretched wide; r142 had Word's line. Old 11 of 11 lines in Word,
    new 2 of 15.
  - real2 3640: over by 7 (9136 against 9129, twelve spaces of 3043); the bound, 61.5, took it; Word refuses. Old 1
    of 3, new 0 of 3.
  - So Word's decision is not the exact widths plus a millipoint's rounding: dc5d0f4350 over by 0.5 is taken, these
    over by 7 and 8 are refused, where this bound took all three. docx4j-76's reading of dc5d0f4350 ("9 dots of a
    12-dot space") suggests Word decides in device units. Read with a debug print in a scratch overlay
    (`~/fop-session-tools/2026-12-14-cr090-build/dbgsrc/`).
- **Held, on Jason's word** ("Ask for a Word probe first", 2026-12-14): a Word round of justified lines either side of
  the cap, in several faces, sizes and numbers of spaces, on the 300 and 600 dpi devices and the Mac, to find Word's
  arithmetic before this is rebuilt (asked of docx4j-76). Not handed to the gate.

### 6.4 Open

- The bound is the rounding's worst case. Where the rounding errs the other way, a line Word refuses by up to the
  bound is taken. On a line of 50 characters that is 25 millipoints, a hundredth of a space's compression.
