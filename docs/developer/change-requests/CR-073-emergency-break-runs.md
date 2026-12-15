# CR-073: Word mode's emergency break at a run boundary and at no measure

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 8ae92b850 on 2026-12-08, on Jason's word ("yes"), after docx4j-76's gate on drop
  r117 (x633 on r7910, §6). Built on branch `CR-073-emergency-break-runs`, cut from `2.12-docx4j.4` at f7ef1a53b
  (CR-072's merge record; code b03a29ee1, then 7976a4494 after the corpus, §4).
  - Ordered: by Jason here on 2026-12-08 ("yes", to building the fix for items 106 and 107, with CR-072's merge),
    after docx4j-76's hand-off of two shapes from its compare-merged-table probes and the fork's reading.
- **Serves:** Enterprise CR-001 §6.6 items 106 (no break between two runs of one over-long word) and 107 (no word
  broken where the measure is zero or less).
- **Capability:** none. A fix of Word mode's own rule (fop/CR-031, docx4j 17.1.0's emergency break).
- **Upstream:** none; Word mode is the fork's.
- **Registry:** `fop/CR-073`, done.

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
  command caught it. And only between two runs of text (`isTextBox`, 7976a4494): beside a field the boundary is not a
  break. A page-number citation is measured with a placeholder until it is resolved, so corpus 3765's "1/2" (a page
  number, "/" and the citation) looked over-long in its narrow cell and broke "1" / "/2", where it fits once resolved
  and Word sets it whole.
- **No measure.** A widest line of 0 or less (FOP clamps a negative one to 0) is taken as 0, so every word is too
  long for any line and is split: one glyph a line at the indent. Not in a list item's label or body, above any table
  cell (`inListItem`, 7976a4494): docx4j may write either with no width, which is not Word's indent past the measure,
  and Word sets a number whole (corpus 6116's label "e)" broke "e" / ")"). Not where a hanging first line still has
  room (`hangingRoom`): unmeasured, left as before.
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
- A page number and a run after it in a 2pt column keep together: "1a" / "b".
- A list label of no width keeps "e)" whole.
- Guards: with 5pt left, one glyph a line as before; in a wide cell, "text text" on one line.

The two fixes fail without the change, and the two exceptions fail on the first build (b03a29ee1).

Word's two probes through `Docx4J.toPDF` (`probe/`), against Word's PDFs:

- **cell-emergency-break-runs:** 48 lines as Word's (r115: 47, "Li"), every line within 0.3pt of Word's.
- **cell-indent-exceeds-width:** 2 pages as Word's (r115: 1). Page 2's 34 lines match Word's from "left 3000" to
  "P01 after" (759.0 against 759.6).
  - The cells' glyphs, which Word clips and mutool does not extract, are drawn in ours.
  - Page 2 opens with the last glyphs of the 5040 cell, which Word's page 1 holds clipped.

**The first build's corpus run (drop r116, b03a29ee1)** against r115: the 556 documents, 19:20:51 to 19:39:07,
every render exiting 0. 535 were the same and 21 changed (15 documents, some in two corpora), the text the same in
all. Each changed group of lines was read against Word's golden (`corpus/wordcheck116.py`):

- 29 groups came closer to Word: URLs and tokens broken where Word breaks them, and words a run boundary had split.
  Examples: 10855's "diversity", 12363's "CHANTIER", 12301's "or" (nine times), 7320's "(1400+1500)", and 1679's
  placeholder tokens.
- 5 went further from Word, in two shapes: 3765's page number (twice in each of two corpora) and 6116's list label.
  Both shapes are now excepted (§3).
- 10 matched neither: Word's extraction joins those lines differently.

Re-rendered on the exceptions (7976a4494), the 15 documents give 27 groups closer to Word, 0 further and 5 neither.
6116 and 3765 are as r115. So are 3057, 13459 and 12723: the boundary there was beside a box that is no text, and
12723's "patches", one of the gains, went with it.

## 5. Not addressed

- **The clip.** Word clips a cell's glyphs at the cell's edge; the fork draws them past it (item 107's second part).
- **Narrow measures above zero.** The space rule is confined to a measure of zero or less. With a positive measure
  narrower than a glyph, a space still ends an empty line (measured here: "text text" in a 2pt column sets t, e, x, t,
  an empty line, then t, e, x, t). Word's rule there is unmeasured.
- **A run boundary beside a field or a picture.** Corpus 11257's caption sets an inline picture, then "3" and
  ".6. att. ...", with nothing between; Word breaks after the picture. r115 broke "3." / "6.", and this change "3" /
  ".6." (both runs are text): wrong either way. Word's break after an inline picture is unmeasured.
- **table-cantsplit-tall-header:** waiting on docx4j-76's probes with auto-height rows.

## 6. Drop and gate

**Drop r116:** `~/fop-renderers/r116-CR-073-b03a29ee1/`, core sha256
8772a2c0f8b0cf68bf34f17cbb7aa31865c33854f6237b665e506f7a3965101a; util and events are r115's files, the build's equal to
them entry for entry. Against r115, the core jar differs in `WordLineLayoutManager` and its inner classes alone. CI's
command: 4369 tests, 0 failures; checkstyle 0; spotbugs 0 (the first run failed `SolidusBreakTestCase`, §3).

Drop r116 never went to the gate: its corpus run found the two shapes in §4, and r117 replaces it.

**Drop r117:** `~/fop-renderers/r117-CR-073-7976a4494/`, core sha256
46308f58efae5b1e06d97aa9a2f89394f2a501ad487d18f89a5df58ecf328630; util and events are r115's files. Against r115, the
core jar differs in `WordLineLayoutManager` and its inner classes alone. CI's command: 4371 tests, 0 failures;
checkstyle 0; spotbugs 0.

**The corpus against r115** (19:53:38 to 20:11:44 on 2026-12-08, every render exiting 0; `corpus/run117.sh`,
`cmp117.py`, `wordcheck117.py`; `out117/` for the next drop): 544 the same, 12 changed, the text and the page count the
same in all. Against Word's goldens: 27 changed groups of lines closer to Word, 0 further, 5 neither. Those 5 are
11257 (§5) and four of 3331's and real2 1679's groups, which Word's extraction joins differently.

**The gate:** handed to docx4j-76 on 2026-12-08.

**Gated PASS 2026-12-08** by docx4j-76 on the r7910 machine: x633 (docx4j's fs6 classes, 74e7d0e79, x630's own, on
r117) against x630 (the same classes on r115).
- The corpora: 9 up, 0 down, +49 lines. real +4 (10855, 1657); real2 +4 (12363, 8695); real3 +22 (7320, 12301);
  real-c2 +19 (1679 +0.0503, 7320, 12363). The probes: 0 movers.
- The two probes: cell-indent-exceeds-width +0.7374, cell-emergency-break-runs +0.0417, one page count now right.
- The ndb cut: +229 lines, 10 up, 1 down, one more page count right.
  - 6fffde4ae2 +0.1334, 22 to 26 pages (Word 26).
  - b535008087 +0.1010, 25897f5751 +0.0631.
  - 2b479f55f8, 23 to 34 pages (Word 33). About ten pages of a table r115 squeezed are restored, page for page with
    Word's, one page late; the extra page is at the cover, as on r115.
  - The one down, d9b54326f3 -0.0090, is docx4j's: a btLr cell merged down 27 rows, which docx4j rotates but
    measures at 11pt, the first row's height, where it should be the merged rows'. r115 overflowed the 11pt a word a
    line; r117 breaks each word a glyph a line, right for an 11pt measure (the register's cell-btlr-vmerge-measure;
    docx4j-76's correction of its first reading, "never rotated").
- FOP's region overflows: the corpora 3376 to 3374. The ndb cut 1343 to 1779, all in documents that moved up or stood
  level (2b479f55f8 +308, 6fffde4ae2 +94, ...). In 2b479f55f8 they are the glyph lines in a 1.3pt column under 5.15pt
  paddings (item 107's shape), one per line, which Word sets too, clipped (Enterprise register 397c7b4, 52abab5).

**x633 on r117 is the fork's baseline.**

**Merged 2026-12-08** at 8ae92b850 on Jason's word ("yes"); the merged head's unsigned release build has jars equal to
r117's, entry for entry.
