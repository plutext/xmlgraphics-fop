# CR-069: Word mode's emergency break keeps a word's breaks when its paragraph is broken again

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at c2cbf1a67 on 2026-12-02, on Jason's word ("merge"), after
  docx4j-76's gate on drop r111 (b610 against b609, four movers, all gains, overflow events falling only; §7).
  RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-069-emergency-break-read-again`, cut from `2.12-docx4j.3` at d3b4d0e59 (code
  f8ec07f59).
  - Ordered: by Jason here on 2026-12-02 ("build it"), after docx4j-76's report of corpus 9775's "%GASSAFE%" (Jason's
    word there was an investigation) and the reading's agreement (Enterprise §6.6 item 102).
- **Serves:** Enterprise CR-001 §6.6 item 102: corpus real3 `15_en-GB_sdt_tbl_9775`'s text box sets "%GASSAFE%" whole
  past its edge (docx4j-76's gate b609, after docx4j addb57ff5); and item 8's open case, a word wider than the column
  beside a float, which is this fault.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. Word mode is docx4j's, in the fork since `fop/CR-031`; Apache FOP has no emergency break.
- **Registry:** `fop/CR-069`, done.

## 1. The failure

On r110, through `Docx4J.toPDF` (docx4j addb57ff5, docx4j-76's repro): page 2 of 9775 has a text box 43.85pt wide
holding a picture, a soft return and "%GASSAFE%" (Carlito 11pt, 55.9pt), centred. Word breaks the word "%GASSAF" /
"E%". r110 sets it whole on one line, past the box.
- It does so since docx4j addb57ff5 gives the box's anchoring paragraph, section 2's first, a retained 14pt space
  before (HTML auto spacing at a later section's start, Word's). With the space at 0 (docx4j-76's probe copy) r110
  breaks the word as Word does. The box's FO is the same in both.
- docx4j's FO reproduces it in the fork's Word mode alone, without docx4j, with base-14 fonts.

## 2. The cause

The fork's own: Word mode's emergency break (`WordLineLayoutManager.emergencyBreaks`), docx4j's since its 17.1.0 and
the fork's since `fop/CR-031`, in every release since 2.12-docx4j.1. Traced with print statements in an overlay on r110,
not in the tree.

1. **The emergency break.** A word wider than its measure is split into its characters, in place, with a zero-width
   auxiliary break between each pair, every element marked as the word's (one token per word). `emergencyUsable` lets
   the breaking take a break inside a word only once the word has a line to itself, which it tells by the token.
2. **A second pass.** A line manager keeps its paragraphs. A block laid out again is broken again from them: read
   again by `PageBreaker.handleFloatLayout` at a float's or an obstacle's edge, or restarted at a change of page width
   (Apache's restart).
3. **The second pass's scan** read the split characters as one over-long word again, since it reads past auxiliary
   elements, and marked the boxes with a new token. The breaks kept the old one, so `emergencyUsable` found boxes of
   another word on every candidate line and refused every break inside the word. It was set whole.

In 9775 the second pass is the page breaker's re-read of the anchoring paragraph at the edge of the square-wrapped
drawing anchored in it (`fox:wrap`, band 15pt to 76.6pt from the page's top): the box's line manager breaks the same
paragraph twice. With the space before at 0 the paragraph is laid out once; why is untraced, and the class doesn't
depend on it.

**The cut-down.** Deleting elements and attributes from docx4j's FO while r110 set the word whole and the fix broke it
left plain XSL plus `fox:wrap`: a block holding a block-container, the word in a 43.85pt block-container, and a fixed
block-container with `fox:wrap="square"`, no space before.

**Item 8's float case is this fault.** `fop/CR-031` §10 recorded a word wider than the column beside a float as staying
beside it, overflowing, "which the float's re-layout cannot split again". The split stands; its breaks are refused.
CR-031 §6 and §10 carry the correction.

**Silent loss.** Nothing is refused; an overflow is logged. In the fork's 556 corpus documents two (three renders) have
URLs in their reference lists set past the page's edge on r110: 170 characters of 2451's and 84 of 8371's are not
drawn on the page.

## 3. The fix

**A word an earlier pass broke keeps its breaks** (`WordLineLayoutManager.brokenBefore`). The scan leaves alone a word
one of whose elements is already marked as a word's: its breaks and its token stand, as the first pass made them. A
word not broken before is measured and split as before, so a pass at a narrower measure still splits a word that now
fits no line.

## 4. Tests

`EmergencyBreakReadAgainTestCase`, Word mode (the emergency break is Word mode's). Each case's word must be on no line
whole, its letters drawn once in order, across two lines or more:
- **a word in a text box whose paragraph is read again at an obstacle** (the cut-down of 9775: a 14-letter word in a
  43.85pt container, the band at the page's top);
- **a word read again from a float's foot** (80 letters, wider than the column, after a side float's foot);
- **a word restarted at a change of page width** (a paragraph begun on a page 260pt wide, the word on one 360pt wide);
- **a word in a paragraph read again before an obstacle** (80 letters, the next paragraph anchoring an obstacle at the
  page's top).

Each fails without the fix, the word on one line. A fifth, **a word laid out once** (the box with the band below its
paragraph), passes with and without it, a guard.

`OverflowBesideFloatTestCase`'s case for a word wider than the column beside a float (`fop/CR-031` §10) pinned the word
whole beside the float. It now pins the word broken: two lines in the 151pt room, the rest below the float's foot at
451pt, 60 letters, no clearance. Without the fix it fails, one line. Word sets it all below the float, broken at the
column's width (float-gap-words case 4): that needs CR-023's mark to move a line wider than the column, not proposed.

## 5. Measurements

Before the tests, as an overlay on r110 (the same rule):
- **9775 through `Docx4J.toPDF`:** "%GASSAF" / "E%", Word's; page 2's text as the 0pt copy's on r110, page 1
  unchanged; the 0pt copy unchanged.
- **A sweep** of 60 synthetic FOs in five shapes, Word mode alone: r110 sets the word whole in 24, the overlay breaks
  all 24. After a side float's foot 9 of 9 (an 80-letter word past the page), a narrow container in a block anchoring
  an obstacle 12 of 18, a paragraph before one anchoring an obstacle 2 of 6, a change of page width 1 of 6. Table cells
  (12 shapes) are not reached; the rest are words that fit their measure, the same in both.
- **The corpus:** the overlay against r110 on the fork's 556 documents: 553 the same, every render exiting 0. 2451
  (real3 and real-c2) and 8371 break their URLs within the margin, every character drawn (170 and 84 more than r110),
  page counts unchanged, overflow warnings 54 to 46 and 44 to 34.
- **Probed, not proposed:** refusing the emergency break in the room beside a float as well leaves the word beside the
  float, whole: CR-023's mark does not move a line wider than the column.

The drop: §7.

## 6. Not addressed

- **Word's case 4,** a word wider than the column beside a float set all below the float (§4).
- **Why 9775's paragraph is laid out once with its space before at 0** (§2): untraced.

## 7. Drop and gate

**Drop r111:** `~/fop-renderers/r111-CR-069-f8ec07f59/`, built from branch `CR-069-emergency-break-read-again` at
f8ec07f59, cut from `2.12-docx4j.3` at d3b4d0e59 (r110's code and the docs since).
- **The jars:**
  - core sha256 f5ec84c2b8d4bf5e5dba2ece3acf11c0d7a858683b2d5e2857c8151e9e06b2d0;
  - util and events are r110's files (r109's), the build's equal to them entry for entry: 24f0f069... and 9198b871....
- **Against r110** only `WordLineLayoutManager` and its inner classes differ.

**Measured on r111:**
- **CI's command:** 4345 tests, 0 failures; checkstyle 0; spotbugs 0.
- **9775 through `Docx4J.toPDF`** (docx4j addb57ff5, docx4j-76's classes): "%GASSAF" / "E%", page 2's text the
  overlay's and the 0pt copy's; page 1 unchanged; the 0pt copy unchanged. 2 pages each.
- **The sweep** on r111: the overlay's outcomes, every one; 24 words whole on r110 broken.
- **Rounds 4, 5, 8 and 9** (RenderFo; round 9's a621727bdf through `Docx4J.toPDF`): every page count as on r110, the
  text the same but for round 4's 4a9d695a5e (AE). Its page 5's three numbered items each hold a run of 54 ellipses,
  which r110 set whole to x 600 on a 595.3pt page, 48 of each drawn; r111 breaks each at the margin, all 162 drawn.
  The same fault, a list read again (round 4's AE is a deferred band in a list begun mid-page).
- **The corpus:** r111 against r110 on the fork's 556 documents: 553 the same, every render exiting 0; the other three
  2451 (real3 and real-c2) and 8371, as the overlay measured (§5). r111's PDFs equal the overlay's on all 556
  (`corpus/run111.sh`, `cmp111.py`; `out111/` for the next drop).

A pass would be:
- 9775's text box at Word's break, "%GASSAF" / "E%";
- the movers lines broken within their measure where r110 set a word whole past it: 9775, 2451, 8371 and any others
  of that kind, read before calling a fail;
- every other document unchanged; event counts equal but for overflow warnings, which may only fall.

Handed to docx4j-76 for the gate.

**Gated PASS 2026-12-02** by docx4j-76 on drop r111: b610 against b609 (the same docx4j classes, r110's core jar
replaced by r111's), run alone.
- **Movers:** four, all gains, all words broken within their measure: real3 8371 +3 (0.9924 to 0.9940), real3 9775 +2
  (0.9854 to 0.9951, back to b605's), 2451 +4 in real3 (0.9811 to 0.9829) and +4 in real-c2 (0.9829 to 0.9848). No
  other document moved.
- **Events:** `linebig` 115 to 76, `line` 7127 to 7125; every other count equal.
- **Probes:** float-gap-words' `linebig` 1 to 0, no line moved.
- **9775's box:** "%GASSAF", then "E%" below the box, clipped by its `a:noAutofit` clip container, as in Word's PDF.
- **b610 on r111 is the fork's baseline.**

**Merged** to `2.12-docx4j.3` by fast-forward at c2cbf1a67 on 2026-12-02, on Jason's word ("merge"). The merged head's
unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set) has jars equal to r111's,
entry for entry.

## 8. Tools

`~/fop-session-tools/2026-12-02-gassafe/fork/` (local; the 9775 documents and FOs hold corpus text), README.txt there:
- `trace/` (the print overlay), `fix/` (the fix as an overlay), `fix2/` (§5's probe);
- `cut/` (`Probe.java`, `reduce.py`, `r0.fo` the cut-down);
- `sweep/` (`gen3.py`, the 60 FOs, the outcomes);
- the corpus: `~/fop-session-tools/2026-11-18-cr050/corpus/rungassafe.sh`, `cmpgassafe.py`, `outgassafe/`.
