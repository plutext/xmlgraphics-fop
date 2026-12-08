# CR-073: Word mode's emergency break at a run boundary and at no measure

- **Status:** BUILT on branch `CR-073-emergency-break-runs`, cut from `2.12-docx4j.4` at f7ef1a53b (CR-072's merge
  record) on 2026-12-08 (code b03a29ee1); not gated, not merged.
  - Ordered: by Jason here on 2026-12-08 ("yes", to building the fix for items 106 and 107, with CR-072's merge),
    after docx4j-76's hand-off of two shapes from its compare-merged-table probes and the fork's reading.
- **Serves:** Enterprise CR-001 §6.6 items 106 (no break between two runs of one over-long word) and 107 (no word
  broken where the measure is zero or less).
- **Capability:** none. A fix of Word mode's own rule (fop/CR-031, docx4j 17.1.0's emergency break).
- **Upstream:** none; Word mode is the fork's.
- **Registry:** `fop/CR-073`, in progress.

## 1. The failure

docx4j-76, 2026-12-08, from the compare-merged-table probes (Word's round gold-w2, Word 16.0.20326.20318), read by a
Fable agent of its own against docx4j 74e7d0e79 on r114:

- **Item 106, a run boundary** (probe cell-emergency-break-runs, 0.9583; ndb b535008087, whose repeated header row is
  11.5pt short on 11 pages). In a 240-twip fixed column Word sets "Limitations" written as two runs ("L" +
  "imitations") one glyph a line, at a pitch of 13.2. Word mode set "Li", then one a line, so the row was 13.2pt short.
- **Item 107, no measure** (probe cell-indent-exceeds-width, 0.2626, 2 pages for Word's 1; ndb 6fffde4ae2 and
  2b479f55f8). Word sets "left 2700 hanging 0 text" in a 140pt cell one glyph a line at the indent, the trailing space
  kept on the line: 20 lines, the row 274.6pt, where Word mode's was 76.6pt. Word clips the glyphs in a cell (x 212.98,
  past the cell's edge at 212.26). In the body (`w:ind` left 9500, past the A4 measure) they are painted at x 547.18.

Measured in the fork in plain XSL, Word mode (`~/fop-session-tools/2026-12-08-emergency-shapes/`, README.txt):

- In a 2pt column, "Limitations" as one run gives 11 lines of one glyph each.
- As "L" + "imitations" it gives "Li", then one a line. As "Lim" + "itations" it gives "L", "i", "mi", and so on.
- In a 140pt cell, "text text" at start-indent 145pt is set "text" / "text", whole. At 135pt (5pt left) it is
  already one glyph a line.

## 2. The cause

`WordLineLayoutManager.emergencyBreaks`, Word's last resort for a word too long for any line:

- **Item 106.** The scan measures an over-long word across its boxes and marks them as one word, but
  `splitForEmergencyBreak` puts its zero-width breaks only between the characters inside each box. A run boundary
  falls between two boxes, so nothing breaks there.
- **Item 107.** It returned at once where the widest line is zero or less, so no word was split.

## 3. The change

- **A break at each run boundary of an over-long word.** As `emergencyBreaks` splits the word's boxes, from the last
  backwards, it puts the same zero-width break (`runBoundaryBreak`) right after each box that has a later box of the
  word. The break is marked as the word's, so `emergencyUsable` takes it only once the word has a line to itself. Its
  position stands for no glyph and is wrapped as the earlier box's own is, or failing that the later's. Only at a run
  boundary (`isRunBoundary`): nothing between the two boxes but auxiliary elements and infinite penalties. A glue, or a
  break `suppressWordBreaks` refused, is a join Word's rules hold even in the emergency break: no break after a
  solidus (`SolidusBreakTestCase`, Word's break-longword golden). The first build put a break there too, and CI's
  command caught it.
- **No measure.** A widest line below 0 is taken as 0, so every word is too long for any line and is split: one glyph
  a line at the indent.
- **The space at no measure.** With no measure, a break with nothing of width before it (no box, no glue wider than
  0) ends no line (`lineHoldsNothing`). The break at a space's own penalty, right after the overfull break at its glue,
  had ended an empty line between words. Word keeps the trailing space on the glyph's line. This is confined to a line
  width of 0 or less, where every glyph is a line.
- Also corrected: two comments (`wpJustifies`, `WpJustificationTestCase`) that called CR-071's last line unmeasured.
  Word's round gold-w2 measured it.

Files: `layoutmgr/inline/WordLineLayoutManager.java`.

## 4. Tests and measurements

`EmergencyBreakRunsTestCase` (Word mode; Helvetica 11pt):

- One run in a 2pt column: one glyph a line, as before.
- Two runs ("L" + "imitations", and "Lim" + "itations"): one glyph a line. Was "Li", then one a line.
- Start-indent 145pt in a 140pt cell: "text text" and "a text of five words" one glyph a line, no line for a space.
  Was "text" / "", "text", whole.
- Guards: with 5pt left, one glyph a line as before; in a wide cell, "text text" on one line.

The two fixes fail without the change; the guards pass both ways.

Word's two probes through `Docx4J.toPDF` (`probe/`), against Word's PDFs:

- **cell-emergency-break-runs:** 48 lines as Word's (r115: 47, "Li"), every line within 0.3pt of Word's.
- **cell-indent-exceeds-width:** 2 pages as Word's (r115: 1). Page 2's 34 lines match Word's from "left 3000" to
  "P01 after" (759.0 against 759.6).
  - The cells' glyphs, which Word clips and mutool does not extract, are drawn in ours.
  - Page 2 opens with the last glyphs of the 5040 cell, which Word's page 1 holds clipped.

## 5. Not addressed

- **The clip.** Word clips a cell's glyphs at the cell's edge; the fork draws them past it (item 107's second part).
- **Narrow measures above zero.** The space rule is confined to a measure of zero or less. With a positive measure
  narrower than a glyph, a space still ends an empty line (measured here: "text text" in a 2pt column sets t, e, x, t,
  an empty line, then t, e, x, t). Word's rule there is unmeasured.
- **table-cantsplit-tall-header:** waiting on docx4j-76's probes with auto-height rows.

## 6. Drop and gate

**Drop r116:** `~/fop-renderers/r116-CR-073-b03a29ee1/`, core sha256
8772a2c0f8b0cf68bf34f17cbb7aa31865c33854f6237b665e506f7a3965101a; util and events are r115's files, the build's equal to
them entry for entry. Against r115, the core jar differs in `WordLineLayoutManager` and its inner classes alone. CI's
command: 4369 tests, 0 failures; checkstyle 0; spotbugs 0 (the first run failed `SolidusBreakTestCase`, §3).

The corpus against r115 and the gate: pending.
