# CR-081: A page-anchored band meeting a page's first line takes the page's start as its edge

- **Status:** BUILT on branch `CR-081-page-top-band`, cut from `2.12-docx4j.4` at 4e3947118. Not gated, not merged.
  - Ordered: by Jason here on 2026-12-10 ("build it then have fable review it"), after the trace of §2.
- **Serves:** Enterprise CR-001 §6.6 item 113: a page-anchored obstacle's band over a page's first line leaves that
  line under it. docx4j CR-032 phase 6 step 2's rule (a), a page-anchored table that fits set on its anchor's page at
  its `tblpY`, needs it.
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; the fork's own (fop/CR-024 §11.2, fop/CR-050).
- **Registry:** `fop/CR-081`, in_progress.

## 1. The failure

docx4j-76's round gold-w21 (Word 365, 2026-12-10; probes `float-page-above-flow` and `-two`): 25 one-line
paragraphs, then a full-width table anchored to the page at `tblpY` 72pt, the body's top. docx4j writes the table as
an obstacle: a fixed `fo:block-container` with `fox:wrap="square"`, in a holder after the 25th paragraph. Word puts
the table at y 76 and every line of the page below it, "Before 1" at 205. Every 2.12 release puts every line below it
but the first, which stays at 75 under the table.

docx4j-76's variants (`~/fidelity-cr030/repro/r128-pagetop-band/`, r128 against Word):
- The band covers the page's top where the page begins an element list: page 1, or a page a break-before starts.
  The first line stays under the band. Where the page begins at a natural break mid-list, the same band is honoured.
- The band's top lies within the page's first line (73pt, 80pt), at a list's start or at a natural break: that
  line is laid before the band. At the line's foot (86pt) the line rightly stays.
- A two-line first paragraph keeps its first line under the band and puts its second below.

## 2. The trace

`PageBreakingAlgorithm.armObstacleHeldBy` arms the band when the box holding the obstacle is met, after the lines
above it. For a band beginning above the box (fop/CR-024 §11.2) it has two cases:
- **The band covers the page's top and the page's start is a break:** that break is the edge (`takePageTopEdge`).
- **Otherwise:** every node is dropped and the page is read again with the band pending. The edge is then the first
  legal break after which a line crosses the band's top. There is none before the page's first line: at a list's start
  the start node is no break, and at a natural break the page's own start is never offered again. So the edge is the
  break after the first line, which is laid before the band.

fop/CR-050 built the missing rule for a word processor's drawings (`docx4j:anchored-band="word"`, CR-050 §11 item 4):
where the page's first line's text crosses the band's top, the page's start is the edge, and at a list's start the
page breaker reads the list again from where it began (`listStartEdge`, CR-026's `ListOrigin`). docx4j doesn't mark a
table, nor a frame.

A second fault, found on the variant `af-pb` with CR-050's rule widened: a list can be read again from its start only
where it began at a flow child's start (`PageBreaker.listRestartable`). CR-050 counted a child already begun as at
its start where all it had given was the break-before the list before ended at, comparing the child with that break's
layout manager. That is never the child: the space resolver turns the break into a `SpaceHandlingBreakPosition`, which
unwraps the block's auxiliary `NonLeafPosition(block, null)` to null. So a page a break-before starts was never read
again from its start, for a marked drawing either.

## 3. The fix

1. **`PageBreakingAlgorithm.armObstacleHeldBy`:** CR-050's first-line edge for a page-relative obstacle too, not only
   for a marked drawing. Not for an unmarked obstacle anchored in its paragraph: in the first page's scan after the
   page-top edge such an obstacle is given up where a drawing is left for the list after it, and widened to every
   obstacle the rule lost the second of two in FOP's layout test `block-container_fox-wrap_anchored` (its third case).
2. **`PageBreakingAlgorithm.firstLineOfPageCrosses`:** the line meets the band: its text reaches below the band's top,
   as before, and the line begins above the band's foot. A band wholly above a first line that a space read past a
   zero-height holder put lower is no band it crosses.
3. **`PageBreaker`:** a list begun at a flow child that gave the list before nothing, or only its break-before, is
   begun at the child's start. Read from the list before's own elements: the last that names a flow child names
   another. This replaces CR-050's comparison with the break's manager (`lastListBreakLM`), which never matched.

## 4. Tests

`PageTopBandTestCase` (both modes; A4, Courier 10pt on 12pt lines, a 100pt band across the column in a holder after
the paragraphs, as docx4j writes a page-anchored table):
- `aBandAtTheBodysTopOnTheFirstPage` (gold-w21's probe): the first line at the band's foot, 100pt;
- `aBandWhoseTopLiesWithinTheFirstLine` (af-y1600): at 106pt;
- `aBandBelowTheFirstLinesLeavesThem` (af-y1720's kind): the first two lines where they were, the third below;
- `aBandAtTheTopOfAPageABreakBeforeStarts` (af-pb): page 2's first line at 100pt;
- `aBandWhoseTopLiesWithinTheFirstLineAfterANaturalBreak` (af-nat1600): at 106pt on page 2;
- `aTwoLineFirstParagraph` (af-p1two): both lines below.

Five of the six fail without the fix (r128's `PageBreaker` and `PageBreakingAlgorithm` ahead of the branch's classes),
each at its first assertion, the line at 0; the control passes either way.

`block-container_fox-wrap.xml` case 21 (a frame at the page's top, corpus 5218's shape) is this item's shape. Its
comment said the body began 300pt down and nothing was cleared. In every release the first block's 300pt space-before
is discarded at the page's top, the first line lies under the frame, and the lines after it are cleared to the frame's
foot. Its first line now goes below the frame with the rest; the comment is rewritten and two checks pin it.

## 5. Measurements

- **gold-w21 and the variants** through docx4j's FO (docx4j-76's fs26 FOs, r128 against this change's two classes as
  an overlay; `~/fop-session-tools/2026-12-10-pagetop-band/`), the top of "P01":
  - float-page-above-flow and -two: every line at Word's within 0.5pt, 45 of 45 and 55 of 55 (r128 10 and 20);
  - af-y1440, af-pb, af-nat1440: 205.0 (Word's 204.7 for the probe); af-y1460 206.0; af-y1600 and af-nat1600 213.0;
    af-p1two both lines below; af-y1720 and af-y3000 as r128.
- **CI's command** (1d51cda03): 4408 tests, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.
- **FOP's five `fox:wrap` layout tests**, every line's place against r128: four the same; `block-container_fox-wrap`
  19 lines on case 21's page, its first line below the frame. Cases 13 and 14 move only zero-height blocks.

## 6. Not addressed

- **An unmarked obstacle anchored in its paragraph** whose band meets the page's first line keeps CR-024's rule, the
  line under the band. docx4j marks its paragraph-anchored drawings, so it writes none.

## 7. Review

To come: a read-only review by a Fable session, on Jason's word.

## 8. Drop and gate

**Drop r129:** `~/fop-renderers/r129-CR-081-1d51cda03/`, built from the branch at 1d51cda03 by CI's command; on r7910 at
`~/cp/r129/`, its classpath `~/fork/fs9/cp-fs9-r129.txt`; core sha256
978c79d31c7caddbb7ba2bc327a113046a95abe180607a166a8270744839328c; util and events r119's files.
- **The corpus, r129 against r128 on r7910** (fs9, docx4j d63e58438): to come.

A pass would be, against x659 (docx4j-76's fs26 on r128):
- gold-w21's `float-page-above-flow` and `-two` at Word's lines, and the variants' first lines below the band;
- the corpora with no losses, 3475's page 6 the same; events equal.
