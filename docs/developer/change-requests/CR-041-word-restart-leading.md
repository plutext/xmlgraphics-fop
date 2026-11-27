# CR-041: a list read again after a float's foot, laid as a fresh one

- **Status:** BUILT 2026-11-11 on branch `CR-041-word-restart-leading`, cut from `2.12-docx4j.2` at 939647748, code
  58eaaa4e8, drop r73 at `~/fop-renderers/r73-CR-041-58eaaa4e8/` (§5). Handed to docx4j-cc 2026-11-11 for the gate
  against b423.
  **Gated PASS 2026-11-11 by docx4j-cc (b424 on r73 against b423, §6.1) and MERGED to `2.12-docx4j.2` by fast-forward;
  RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).** b424 on r73 is the fork's baseline for later gates.
- **Ordered:** 2026-11-11 by Jason in this session ("Item 68's fix: trace why the caption fits once the line spacing
  moves, then build and test against b423").
- **Serves:** Enterprise CR-001 §6.6 item 68 (Word mode, a list read again after a restart misses the flow's
  post-processing), and the rest of item 67 (the separator of the float's page's footnotes, Apache's).
- **Capability:** none.

## 1. The defect

After `fop/CR-040`, corpus 2451 kept a residual of -41 lines (real3) and -46 (real-c2) against b421, which drew no
float (gate b423 on r72). Page 15 ended after "(The Kennedy Round, Geneva, 1964-1967, ..." at 526, where Word and b421
set three more lines ("Runda u Tokiju ...", 546 to 587) above footnote 6. Pages 16 to about 53 then ran behind Word.

## 2. The trace

**Word mode's restart path (item 68).** `fop/CR-040` §8 has the detail.
- `WordFlowLayoutManager` overrides only the two-argument `getNextKnuthElements`. That is where it runs
  `moveLeadingBehindBreaks` (each paragraph's last-line `LeadingGlue` moved behind the break after the paragraph, so
  that a page's last line drops it) and `boundKeepChains`.
- A list read again after a float's edge comes through `FlowLayoutManager`'s four-argument method, which skips both.
- Each page of such a list therefore counts one leading more. Page 15 overflowed by 0.92pt.

**Why the caption fits once the leading moves** (Jason's question). A probe that ran both steps on the restart path
recovered page 15, but set the "Tablica 1." caption at the foot of page 14, where Word and b421 set it at the top of
page 15. Traced on r72 with an overlay, comparing page 14's break sums in b421's fresh list and in the probe's re-read
list:
- **In b421**, the break before the caption is at 640120 mpt and the break after it at 660818, in a page of 650900. The
  caption (its line box 13799 and the leading before it, 6899) doesn't fit.
- **In the re-read list**, the break before the caption is at 626692, 13428 less, and the break after it fits.
- **13428 is the footnote separator.**
  - b421 counts it in `computeDifference` because page 14's footnotes 4 and 5 are still to be placed there.
  - The list read again from the float's foot starts with those footnotes counted in its width (Apache's setup, made
    the float's page's own by `fop/CR-040`). Its first node holds them as inserted, so `computeDifference` sees none
    pending and adds no separator.
  - Apache's code never counted the float's page's separator there.
- So r72's page 14 was right by two errors that nearly cancel: the separator missing (-13.4pt) and a leading too many
  (+6.9pt). Moving the leading alone left the separator missing, and the caption fit.

## 3. The fix

1. **`WordFlowLayoutManager`** overrides `FlowLayoutManager`'s four-argument `getNextKnuthElements`, which the
   two-argument method also comes through, and runs both steps there for a fresh list and a list read again alike. The
   two-argument override is gone, so a fresh list is post-processed once, as before.
2. **`PageBreakingAlgorithm`** keeps `floatPageFootnotes`: the float's page's footnotes that a list read again after
   the float's foot starts with (`fop/CR-040`'s length). While the page is the list's first, which it is when the page
   node is the list's first node, `computeDifference` adds the footnote separator, unless footnotes still to be placed
   on that page add it already.

This applies in FOP's own layout too. The separator is Apache's defect, and part 1 is Word mode's.

## 4. Tests

- **`WordLeadingTestCase.lastLeadingOfAParagraphIsDroppedInAListReadAgainAfterAFloat`.** Word mode, a page of 235pt,
  lines of 14pt with 10pt leading, a small float in the first paragraph, then paragraphs of 4, 5 and 5 lines. Page 1
  holds 10 lines, as without the float. On r72 it held 9.
- **Layout test `float_foot-footnotes.xml`, fourth page-sequence:** the control sequence with a footnote separator of
  one 12pt line. The float's page holds 16 lines and the footnote with its separator. On r72 it held 17 and overflowed
  by the separator.
- **2451** (b423's FO through docx4j's path, the change compiled over r72):
  - 71 pages; page 14 as Word's, with "Tablica 1." at the top of page 15; page 15 as Word's ("Runda u Tokiju" at
    545.7, Word's 546.1).
  - Page starts as Word's, of 71: 53, against r72's 45 and b421's 55. Through page 66 every page matches Word wherever
    b421's does.
  - On page 67 CR-041 matches Word's 28 lines where b421 doesn't. Pages 68 to 71 are the bibliography and the lists,
    where b421, CR-041 and Word all differ from each other.

## 5. Build and drop

- **Code:** 58eaaa4e8 on `CR-041-word-restart-leading`. Against `2.12-docx4j.2` (939647748) its Java differs in
  `PageBreakingAlgorithm` and `WordFlowLayoutManager` only.
- **CI's command** (`mvn -B package checkstyle:check spotbugs:check`): 4125 tests, 0 failures, 5 skipped
  (`WordLeadingTestCase` 6 of 6); checkstyle and spotbugs clean.
- **Drop r73** at `~/fop-renderers/r73-CR-041-58eaaa4e8/`: the core, util and events jars, version
  `2.12-docx4j.2-SNAPSHOT`. Util and events are unchanged in code and identical to r72's.
  - core sha256 f526664b1016e5573956605ae82ac8c405d60b1c62114c289d03511a0fba0cf3
  - events efc2ecc8a8d1f667fcd4ecccccc5156474006fff212b4f7f76ddea4a1d649b06
  - util 5ebdf74eddaf73981155464f2d5c654609ab434f1c83583602159b4665216daf
  - `javap` shows `PageBreakingAlgorithm.floatPageFootnotes` and `WordFlowLayoutManager`'s four-argument
    `getNextKnuthElements`.
- **2451 on the drop's own jars**: b423's FO through docx4j's path, b423's classpath with r73 in r72's place. 71 pages,
  page 14 ending at "rada, a kratak pregled ...", page 15's "Runda u Tokiju" at 545.7, and 53 page starts as Word's.

## 6. Gate

Baseline: b423 on r72 (docx4j-cc). Pass looks like this:
- 2451 recovers most of its -41 (real3) and -46 (real-c2) against b421;
- what else moves is read toward Word;
- event counts are equal.

Part 1 reaches every Word-mode document with a float, an obstacle's band or a change of width followed by a page within
one leading of full; part 2, every page with footnotes before a float's foot and a separator.

### 6.1 Result: PASS, b424 on r73 against b423 (docx4j-cc, 2026-11-11)

Five movers, all up. Nothing went down, events are equal, and the probes are unmoved.
- **2451:** +37 in real3 (0.9635 to 0.9811) and +42 in real-c2 (0.9631 to 0.9829), at Word's 71 pages. It is now 4
  lines short of b421 in each corpus (b421 0.9829 and 0.9848).
- **8985** (real3): +19, 66 pages to Word's 65 (0.9603 to 0.9712).
- **4025** (real2): +4, 35 pages to b421's 34 (Word 33). So its -4 at b422, untraced then, was this.
- **2189** (real2): +2, at Word's 3 pages (0.8333 to 0.8704).

Against b421 (the hoist in place, the pictures dropped), over b422 to b424:
- 2451 -4 in each corpus;
- 8985 +18, 11741 +21, 11490 +7, 2189 +2, 5604 +1;
- 4025 0, 2823 -1;
- the pictures of six documents drawn again.

## 7. Upstream

Part 2 is Apache's, with `fop/CR-040`: the two belong in one report. Not filed; Jason's call. Part 1 is the fork's own.
