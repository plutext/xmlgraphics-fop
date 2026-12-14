# CR-090: A justified line at Word's compression cap, within its widths' rounding

- **Status:** BUILT on branch `CR-090-cap-rounding`, cut from `2.12-docx4j.4` at d52408130; not gated, not merged.
  - Ordered: by Jason here on 2026-12-14, "Build after CR-089 (Recommended)", on docx4j-76's request from his drift
    work.
- **Serves:** docx4j-76's drift work (Jason: "Old drifts behind correct fixes"), ndb dc5d0f4350.
- **Capability:** none. Word mode's line breaking, the fork's own.
- **Upstream:** none.
- **Registry:** `fop/CR-090`, in_progress.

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

## 2. The change

`fitsByShrinkingSpaces`: a line whose spaces must shrink past the cap by no more than the rounding of its widths fits.
The bound (`roundingBound`) is half a millipoint for each character of the line's text (each text box's glyph
mapping's length, `TextLayoutManager.getMappings` read by the box's own index) and each space (each glue of width), from
the last break to the candidate. Not `getWordChars`, which adds a hyphenation pass's offset to the index and read past
the mappings when the breaker called it during that pass (CI's first run, `HyphenationTestCase`).
It is the most the widths' rounding can move the line's measure: each glyph's advance and each space is rounded once.
It is read only where the cap refuses the line. Every path through the cap test takes it: the line's own fit, a
hyphenation fragment's (`maxHyphenSpaceShrink`), and `fitsAt`, whether a line would still fit ending at an element
(the tab rules). No attribute and no capability: a fix to Word mode.

## 3. Tests

`CapRoundingTestCase` (Word mode, Courier 12, exact widths, the measure set to the millipoint): a line at the cap
fits; over it by 1 and by 10 millipoints, within its 14, it fits; over it by 40 it doesn't. The in-rounding case fails
without the change. `GreedyLineBreakingTestCase` unchanged.

## 4. Measured

- dc5d0f4350 through docx4j (`RenderFo` on r142 with the change as an overlay, docx4j-76's FO): the line breaks after
  "directly", as Word; the document's text, page by page, is identical to docx4j-76's render at
  `maxSpaceShrink=0.2505`. Without the change the overlay's render equals docx4j's own.
- CI's command on r7910: 4475 tests, 0 failures, checkstyle 0, spotbugs 0 (85ab194ad; the first run, f8d79ecfc, had
  `HyphenationTestCase`'s error, §2).
- Drop r145 (`~/fop-renderers/r145-CR-090-85ab194ad/`, the core jar from that build, sha256 f03c0d6e...; events and
  util r142's; r7910 `~/cp/r145/`). Against r142's jar only `WordLineLayoutManager`'s classes differ.
- Pending: the corpus (fs9) on r7910 against r142.

## 5. Open

- The bound is the rounding's worst case. Where the rounding errs the other way, a line Word refuses by up to the
  bound is taken. On a line of 50 characters that is 25 millipoints, a hundredth of a space's compression.
