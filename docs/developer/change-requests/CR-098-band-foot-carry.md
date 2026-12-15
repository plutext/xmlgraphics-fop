# CR-098: the page's foot read in a list beside a band

- **Status:** MERGED to `2.12-docx4j.5` at 70a627df0 on 2026-12-15 (a merge commit), on Jason's word here ("merge then
  close GitHub issue 1"), after docx4j-76's gate x816/x817 on r153 (§5.1). Unreleased. Built on branch
  `CR-098-band-foot-carry`, cut from `2.12-docx4j.5` at 800d45d6e (code 85f76efa9), drop r153.
  - Ordered: by Jason here on 2026-12-15, "fix Fault 2 and in parallel Write 0c's design", after docx4j-76's list
    of what docx4j wants first on `.5` (fault 2 first, as a precondition of `fop/CR-096` phase 1).
- **Serves:** Enterprise CR-001 §6.6 item 124, its fault 2 (plutext/xmlgraphics-fop issue 1); a precondition of
  `fop/CR-096` phase 1 (CR-096 §5), whose boxes moved up to the foot have lines beside them (fz71, fz84, fz85).
- **Capability:** none. A fix of the fork's own obstacles, in both modes.
- **Upstream:** none. Apache FOP has no obstacles (`fop/CR-024`).
- **Registry:** `fop/CR-098`, done.

## 1. The case

Item 124's fault 2, left open by `fop/CR-094`: where widows, orphans or a keep leave no legal break beside an obstacle's
band above the body's foot, the first lies past it, and the lines up to it are drawn below the body. Nothing is lost.

- **Issue 1's cut** (`~/fop-session-tools/2026-12-15-cr098/cut/c1-widows2.fo`): A4, margins 72 (the body's foot at
  769.9 on the page), a 100pt square obstacle fixed at 750 to 790, x 72, both sides; twenty three-line Helvetica
  paragraphs, widows and orphans 2. On r152 P16's second line, beside the obstacle, ends at 773.56, 3.7pt past the foot.
- **Word** (docx4j-76's round regionobst2, Word for Mac; `~/claude-scratch-archive/docx4j/regionobst2-20261214/`):
  - rq01 (widow control on): page 1 ends at 740.45, and the paragraph's third line opens page 2 at full width;
  - rq03 (widow control off): the third line beside the shape (755.09), the fourth on page 2;
  - rq21 (the body a line lower): the paragraph's second line beside the shape (755.09), the rest on page 2.
  - So the break is decided on the narrowed lines, and a carried line takes its own page's width.
- **The fork on r152**, through docx4j's managers (RenderFo, docx4j-76's FOs):
  - rq01: two lines beside the shape, the last ending at 769.90, the foot, where Word carries the line;
  - rq03: as Word's;
  - rq21: the paragraph's third line beside the shape too, ending at 769.91, where Word carries it.

## 2. The cause

1. **A list beside a band doesn't read the page's foot.** Its heights count from the start edge, so the page's fit
   never reads them against the page. `fop/CR-036`'s `nextBoxCrossesPageFoot` takes the end edge before a box that would
   cross the foot, reading the next box only.
2. **Where the next legal break lies past the foot, nothing stops it.** With widows or orphans of 2, the break after a
   line that fits may not be legal. Then the end edge is taken at the next legal break, past the foot: `handleBox` asks
   for it once the content reaches the band's foot (CR-094 clips that to the body's), and the first legal break after
   takes it. The lines up to it are drawn past the foot.
3. **A restart counts orphans from itself.** A list beside a band begun after a paragraph's first line is a restart of
   the paragraph's line manager, which applies the orphans to the restart's own lines (`LineLayoutManager`'s
   `i >= orphans`). In rq21 the list begins after the paragraph's first line, so the break after the list's first line,
   the paragraph's second, isn't legal, though it is by the paragraph's own count. The first legal break comes a line
   later, past the foot.

## 3. The change

- **(a) The last legal break that fits ends the page** (`PageBreakingAlgorithm.nextLegalBreakCrossesPageFoot`). At a
  legal break in a list beside a band, on the list's first page, an end edge is taken where the content up to the next
  legal break would cross the page's foot. It reads past a zero-height holder as `nextBoxCrossesPageFoot` does. The
  edge is marked (`edgeBeforeCarriedContent`), and `PageBreaker` reads it as `fop/CR-036`'s edge at the page's foot: the
  content after it goes to the next page, its space-before discarded there.
- **(b) Where nothing fits, the page ends at the list's start** (`firstBreakBesideBandPastPageFoot`,
  `takeEdgeAtListStart`). Where the list's first legal break already lies past the foot, the edge is the list's start,
  an end edge, as `fop/CR-050`'s edge at a list's start is a start edge. It applies only to a list begun part-way down
  the page that the page breaker can read again from where it began. `PageBreaker.endBandAtPageFoot` sets the lines
  back to the column's width and ends the band at the page's foot. The list, read again from its origin, then opens the
  next page at its width there.
- **(c) The lines before a restart count toward its orphans** (`LineLayoutManager`). In a page-sequence with obstacles,
  a break between two lines carries the paragraph's lines before it (`LinesBeforePosition`). A restart from it counts
  them toward the paragraph's orphans, across soft returns too (Word mode's `breakAllowedBefore`); the widows are
  counted as before. Elsewhere nothing changes.

## 4. Tests

`BandFootCarryTestCase`, both modes, on `BandPastFootTestCase`'s page (A4, Courier 10pt on 12pt lines, 24 three-line
paragraphs, four beside the band; the band at 678 to 718 in the body, across its foot at 697.9). A spacer before the
paragraphs moves where the band's top falls among the lines. Each case asks for every paragraph, two pages, and each
page's flow within the body.

| case | r152, page 1's flow | (a) and (b) only | the change |
|---|---|---|---|
| widows 2, no spacer: (a) | 708000 | 684000 | 684000 |
| widows 3, a 10pt spacer: (b) | 706000 | 670000 | 670000 |
| widows 2, a 9pt spacer: (c), page 1 within two lines of the foot | 705000 | 669000, a line short | 681000 |

- All six fail on r152.
- The two (c) cases fail with (a) and (b) only.
- The two (a) cases fail with (a) switched off (a scratch toggle, not in the tree).
- `BandPastFootTestCase`'s widows cases, which allowed a line past the body for this fault, now ask for each page's flow
  within it; they fail on r152.

## 5. Measured

- **Issue 1's cut and its variants** (`~/fop-session-tools/2026-12-15-cr098/cut/`, FOP's own layout, an overlay on
  r152):
  - c1 (widows 2): page 1 ends after P15 (744.26), and page 2 opens with P16 at full width (x 72);
  - c3 (widows 3, a taller band): the same, where r152 drew two of P16's lines past the foot;
  - c5 (a footnote cited in the carried line): the line and its note both on page 2;
  - c2 (widows 1) and c6 (top-and-bottom): unchanged.
- **Through docx4j's managers** (RenderFo on fs9's harness, docx4j-76's FOs, the overlay on r152), against Word for
  Mac:
  - rq01: page 1 ends at 740.62 (Word 740.45), and page 2 opens with the third line at 85.79 (Word 85.49);
  - rq03: unchanged, as Word's;
  - rq21: the paragraph's second line kept beside the shape at 755.27 (Word 755.09), and page 2 opens with the third
    at 85.79 (Word 85.49).
- **The build:**
  - CI's command on r7910 at 85f76efa9 (11:51 to 11:55): 4520 tests, 0 failures, checkstyle 0, spotbugs 0.
  - Drop r153 (`~/fop-renderers/r153-CR-098-85f76efa9/`, the core jar from that build, sha256 ac8aff53...; events and
    util r152's; r7910 `~/cp/r153/`). Against r152's jar only `PageBreaker`, `PageBreakingAlgorithm` and
    `LineLayoutManager`, with their inner classes, differ, and `LineLayoutManager$LinesBeforePosition` is new.
  - The cuts and rq01, rq03 and rq21 on r153: as with the overlay above.
- **The corpus** (fs9 on r7910, r153 against r152, 556 documents, the corpus fingerprint 9f7c0130, mutool 1.23.10): no
  line moves. 540 differ in bytes only, the producer's version (`.5-SNAPSHOT`). The other 16 differ in their DATE and
  TIME fields alone, r152 having run the day before: 15 in digits only (`datecheck.py`), and 5361's "Printed ... PM"
  line, read at 12:56 AM. No corpus document has a band crossing the foot in fs9's FOs (as for CR-094).

### 5.1 The gate

docx4j-76 on r7910, 2026-12-15 (01:17 to 01:28 UTC): **x816/x817** (fs110 with r153's core, sha256 ac8aff53...
checked) against x814/x815 (fs110 on r151, which equals r152 on the corpus): **PASS**.
- The four corpora's scores byte-identical to x814's; the probes, cn, cn balloons and the cr100 probes unchanged;
  events equal per kind in both halves.
- ndb n, o and n balloons: three changed, all up, none the renderer's: dd9c48af48 0.9375 to 0.9643, 714166b02d
  0.7436 to 0.7692, badc3ff7cc_file_196 0.9283 to 0.9327 (o: 0.7220 to 0.7265). Each prints the date, x814 having run
  the day before; none has a `fox:wrap` in its FO, and dd9c48af48 no anchored object. 4792f8c6c1 didn't move.
- docx4j's HEAD with its held changes, through the fidelity harness on r153 (vm-common faces), against Word for Mac:
  - rq01: page 1 ends at 741.47 (Word 741.62), the carried line opening page 2 at 86.64 (Word 86.66); on r147 its
    lines ran to 785.42;
  - rq03: Word's lines (lost on r147; CR-094's);
  - rq21: page 1's last line beside the shape at 756.12 from x 181 (Word 756.26 from x 181), page 2 at 86.64 (Word
    86.66);
  - rq02 and rq20 (footer shapes) unchanged, `fop/CR-093`'s.
- **x816/x817 on r153 are the branch's baselines.**

Merged at 70a627df0 on Jason's word ("merge then close GitHub issue 1"). The merged head: CI's command on r7910 4520
tests, 0 failures, checkstyle 0, spotbugs 0; its core jar equal to r153's in every entry. plutext/xmlgraphics-fop issue 1
closed the same day.

## 6. Not addressed

- **An edge still breaks a keep-together paragraph** beside a band (c4): the edge after its first line, which fits.
  The `fop/CR-031` §10 and `fop/CR-024` §11.4 boundaries, not this fault. Word's handling is unmeasured.
- **The restart's orphans outside page-sequences with obstacles:** Apache's restart for a change of width, and a
  side float's end edge mid-paragraph, still count orphans from the restart. Kept as they are so that documents with
  no obstacle can't move.
- **Footnotes' room:** like `nextBoxCrossesPageFoot`, the page's foot is read without the footnotes the page already
  holds (read from the code, not measured).
- **A restart at a boundary between a block's Knuth paragraphs** (a nested block, a soft return) counts the lines
  before it as 0, as before.
