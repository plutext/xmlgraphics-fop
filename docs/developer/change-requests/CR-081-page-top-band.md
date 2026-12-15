# CR-081: A page-anchored band meeting a page's first line takes the page's start as its edge

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at f3b9c1f3a on 2026-12-10, on Jason's word ("merge"), after docx4j-76's gate on drop
  r131 (x661, §8). Built on branch `CR-081-page-top-band`, cut from `2.12-docx4j.4` at 4e3947118 (code 1d51cda03,
  f1faa9d77 and c4726f232, §3).
  - Ordered: by Jason here on 2026-12-10 ("build it then have fable review it"), after the trace of §2.
- **Serves:** Enterprise CR-001 §6.6 item 113: a page-anchored obstacle's band over a page's first line leaves that
  line under it. docx4j CR-032 phase 6 step 2's rule (a), a page-anchored table that fits set on its anchor's page at
  its `tblpY`, needs it.
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; the fork's own (fop/CR-024 §11.2, fop/CR-050).
- **Registry:** `fop/CR-081`, done.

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

After the review (§7) and gate x660 (§8), the page-top edge is taken in a second form, and two more changes, all in
`PageBreakingAlgorithm`:

4. **The page-top edge, wanted and then taken** (`wantPageTopEdge`, `takeWantedPageTopEdge`, `pageTopEdgeFrom`): a
   page-anchored obstacle whose band meets the page's first line no longer takes the page's start as the edge at once.
   It is armed as the rewind arms a first obstacle, so the page's other obstacles are armed after it as second
   obstacles of one set, as in r128, and the page-top edge is taken once they are: at the end of the first page's scan,
   or, on a page the walk reaches at a break mid-list, after `armObstaclesOfPageAfter` has armed the rest of the page
   (the scan's loop, now shared). Every row goes to the page breaker as the page's set; the lines beside the bands that
   meet the first line begin at the page's top, a lower band's top is a later event (§11.8).
   - r129 took the edge at once, and the scan, reading on with the edge taken, gave every later unmarked obstacle up:
     the lines ran over a picture below the table (the review's finding 1).
   - r130 stopped the scan there instead, leaving them pending, met again in the list read from the page's top. That
     list, beside a band that narrows the column, ends at its foot: a later obstacle met in it as a first obstacle was
     armed and lost (gate x660: ndb 30aaf19677's second picture run over). And a second picture meeting the first
     line took a second page-top edge in that list, whose restart lost the first block's retained space-before (ndb
     7dfa52fb98's heading, 18pt high).
   - Marked drawings keep CR-050's page-top edge, taken at once, as before.
5. **`rewindRequested`:** a rewind to a list's start restores the width count `initialize` began the list with. A list
   after a float's foot counts from the flow's height there (`listStartFlowY`), but its start node holds 0, and
   `restartFrom` takes the node's totals, so every height read again was that far short of a band measured in the
   flow, and the edge was taken that far late, at or past the band's foot. With 4, the picture below the table is met in
   the list after the table's clearance, its band above its holder, and reached this rewind. It is in every 2.12
   release: on a page begun at a natural break whose top a band covers, a second band lower down was run over (the
   review's x6).
6. **`armObstacleHeldBy`, a second obstacle:** where a page-anchored obstacle armed while another is pending meets the
   page's first line, the page's start is wanted as the edge too (4). Without it the rule held for the first obstacle
   met only: a picture anchored before the table at the page's top took the rewind, and the table left the first line
   under it (the review's finding 2).
7. **A word processor's drawing below a band that clears the column waits** (`wordBandTopInFlow`, CR-050's in turn):
   where the band wanted at the page's top clears the column, a marked drawing anchored in a paragraph below its top is
   left for the list after the edge, where its paragraph lies once the band has pushed it down. Armed with the band,
   as in r128, it was placed where its paragraph lay before the push (the review's x12: 100pt above it). Beside a band
   that only narrows the column the drawing is armed with the set, as in r128 (7dfa52fb98's centred picture).

## 4. Tests

`PageTopBandTestCase` (both modes; A4, Courier 10pt on 12pt lines, a 100pt band across the column in a holder after
the paragraphs, as docx4j writes a page-anchored table):
- `aBandAtTheBodysTopOnTheFirstPage` (gold-w21's probe): the first line at the band's foot, 100pt;
- `aBandWhoseTopLiesWithinTheFirstLine` (af-y1600): at 106pt;
- `aBandBelowTheFirstLinesLeavesThem` (af-y1720's kind): the first two lines where they were, the third below;
- `aBandAtTheTopOfAPageABreakBeforeStarts` (af-pb): page 2's first line at 100pt;
- `aBandWhoseTopLiesWithinTheFirstLineAfterANaturalBreak` (af-nat1600): at 106pt on page 2;
- `aTwoLineFirstParagraph` (af-p1two): both lines below;
- `aSecondBandLowerOnThePage` (the review's x1): a second band from 228pt to 328pt in the flow, its holder after the
  first's: the first line at 100pt, the line crossing the second's top (P11) at its foot, 328pt;
- `aSecondBandWhoseHolderComesFirst` (x1b): the same, the holders the other way round.

- `aSecondPictureBelowOneAtThePagesTop` (gate x660's 30aaf19677): two pictures at the left, the first meeting the
  first line, the second lower: the lines beside each nine words, twelve between;
- `aHeadingsKeptSpaceBesideTwoPicturesAtThePagesTop` (x660's 7dfa52fb98): a heading with a retained 18pt space-before,
  then pictures at the left and the right of the body's top: the heading 18pt down;
- `aDrawingAnchoredBelowABandAcrossThePagesTop` (the review's x12): ANCH's first line beside its drawing.

Nine of the eleven fail on r128 (its `PageBreaker` and `PageBreakingAlgorithm` ahead of the branch's classes); the
control and the heading's space pass. On 1d51cda03 (drop r129) the two two-band tests fail; on f1faa9d77 (drop r130)
the two x660 tests fail, the second picture's lines twelve words, the heading at 0.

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
- **CI's command:** 1d51cda03, 4408 tests, 0 failures, 5 skipped; f1faa9d77, 4410 tests, 0 failures, 5 skipped; the
  revision, 4413 tests, 0 failures, 5 skipped; checkstyle 0 and spotbugs 0 each time.
- **FOP's five `fox:wrap` layout tests**, every line's place against r128: four the same; `block-container_fox-wrap`
  19 lines on case 21's page, its first line below the frame. Cases 13 and 14 move only zero-height blocks. The same
  on f1faa9d77.
- **The review's twenty probes** (§7; `review/`, FOP's own layout, x13 and x14 through docx4j's Word mode too), on
  f1faa9d77: a second band below a top one honoured in either holder order (x1, x1b, x8, x16, x13), a square picture
  beside the lines (x1c), a paragraph-anchored obstacle after a page band (x11), a word processor's drawing (x12);
  x6's second band, run over on r128, now honoured. x14's second table, 430pt tall, would push its holder off page 1:
  CR-024 §11.5's deferral now applies, the table drawn on page 2 with its anchor; r128 cleared its band on page 1 and
  drew both tables on page 2. Lists after a break-before on a block-container, a list-block or a table re-read whole
  (x4, x5, x9). Word's two probes stay at 45 of 45 and 55 of 55.
- **The revision (§3, 4 and 7), as an overlay on r128:** gold-w21 and the variants as r130; the review's probes as
  r130 but x14 (below); x660's two documents through the gate's FOs: 30aaf19677 identical to r128 (38 of 72 lines at
  Word's; r130 21), 7dfa52fb98 r128's but one line 0.1pt (the heading at 94.1, Word's 93.8; r130 76.1). x14's tall
  second table is cleared on page 1 with the set, as r128 does, the first line below the first table (r130 deferred
  it to page 2 with its anchor).

## 6. Not addressed

- **An unmarked obstacle anchored in its paragraph** whose band meets the page's first line keeps CR-024's rule, the
  line under the band. docx4j marks its paragraph-anchored drawings, so it writes none.
- **A two-column page's first column** (the review's x15): a full-width band at the top of page 1 whose holder lands in
  column 2 is armed for column 2 only, the page's start there being the column break; column 1's first line stays
  under it. As r128.
- **A list after a span change** (x3): the band is placed the span's height too low in the list's coordinates, so the
  first line is not seen to cross it, and the lines after it are cleared 12pt late. As r128. The `PageBreaker` change
  (3) counts such a list as begun at its child's start, so once the offset is fixed the rule reaches it.
- **A tall page-anchored table whose clearance pushes the holders to the next page** (x14): the bands are cleared on
  the page the reading began on and the tables drawn on the holders' page, as r128.
- **A marked drawing's band wholly above a first line a kept space put lower** (x7): r128 took the page's start as the
  edge and pushed the line the band's height further down (P01 at 132pt); with (2) it stays (104pt), its text clear of
  the band. Word unmeasured for this shape; it changes CR-050's output there.

## 7. Review

A read-only review by a Fable session on Jason's word, of 1d51cda03 (drop r129), with twenty probes of its own
(`~/fop-session-tools/2026-12-10-pagetop-band/review/`, `gen.py`):
1. **A regression, severe** (verified here): on a page where the rule fires, a later page-anchored obstacle was given
   up in the first page's scan and the lines ran over it (x1, x1c, x8, x16, and docx4j's Word-mode FOs with a second
   holder, x13). Fixed first by stopping the scan, which gate x660 failed, and then by (4); the trace found (5)
   behind it.
2. **Order:** the rule held for the first obstacle met only (x1b). Fixed by (6).
3. **Not reached, as r128:** a two-column page's first column (x15), a list after a span change (x3). §6.
4. **CR-050's output changed** by (2) for a marked drawing's band wholly above a first line that a kept space put lower
   (x7). §6.
5. **Verified fine:** nothing lost, duplicated or thrown in twenty probes; CR §2's account of the break-before position
   confirmed in the code (`BlockStackingLayoutManager.getAuxiliaryPosition`, `SpaceResolver`'s unwrapping).
6. **Tests:** no two-obstacle case, now `aSecondBandLowerOnThePage` and `aSecondBandWhoseHolderComesFirst`.

## 8. Drop and gate

**Drop r129:** `~/fop-renderers/r129-CR-081-1d51cda03/`, built from the branch at 1d51cda03 by CI's command; on r7910 at
`~/cp/r129/`, its classpath `~/fork/fs9/cp-fs9-r129.txt`; core sha256
978c79d31c7caddbb7ba2bc327a113046a95abe180607a166a8270744839328c; util and events r119's files.
- **The corpus, r129 against r128 on r7910** (fs9, docx4j d63e58438): every render exits 0; 549 of 556 the same.
  3475 (real and real-c2) changes one line, page 6's empty break-before paragraph, a lone space, from x 72 to 151.5
  beside the logo at the same height (CR-024 case 13's shape), nothing drawn moving; 278 (real2, real-c2) and 3236 the
  same by layout; 5361 and 11875 their time fields (`cmp-r128-r129.txt`). Superseded by r130 after the review; not
  handed over.

**Drop r130:** `~/fop-renderers/r130-CR-081-f1faa9d77/`, built from the branch at f1faa9d77 by CI's command; on r7910 at
`~/cp/r130/`, its classpath `~/fork/fs9/cp-fs9-r130.txt`; core sha256
b1510a5ca0c9eda977ab325e981189cf813c62c6426715da601fed29a8360e77; util and events r119's files.
- **The corpus, r130 against r128 on r7910** (fs9, docx4j d63e58438): every render exits 0; as r129, 549 of 556 the
  same, 3475's page 6 space beside the logo, 278 and 3236 the same by layout, 5361 and 11875 their time fields; r130
  against r129 554 the same, those two their time fields (`cmp-r128-r130.txt`, `cmp-r129-r130.txt`). fs9 writes no
  page-anchored table as an obstacle (docx4j's rule (a) is fs26's), so the corpus reaches only the frames and pictures
  it already wrote.

Handed to docx4j-76 for the gate x660 (fs26 on r130) against x659 (fs26 on r128).

**Gate x660, FAILED** (docx4j-76, r7910, 2026-12-10): the four corpora and the 366 probes 0 documents on any column;
gold-w21's above-flow probes at Word's; the variants as here; events equal but 9775's bcov 9 to 10 with its layout
the same. The ndb cut up: e1047ee31c +19 matched lines (0.81 to 0.92), 559dcf675c +2 and a page, 29379c07bf +2,
036dd6afba page parity. Two ndb regressions, both the fork's (the FOs the same but temporary image names):
- **30aaf19677** (both forms), 56 to 41 matched: two margin-anchored square pictures on page 1, the first meeting the
  first line, the second at 449pt; from "Doordat je de plastic bubbelflessen leegt" the lines ran over the second.
- **7dfa52fb98** (and 8df6dfa8d7's twin), 25 to 26 candidate lines: two square pictures at the body's top, a centred
  heading first with a retained 18pt space-before; the heading at 76.1 (Word 93.8, r128 94.1), every line 18pt high.
Traced here (§3, 4) on the gate's FOs, and fixed.

**Drop r131:** `~/fop-renderers/r131-CR-081-c4726f232/`, built from the branch at c4726f232 by CI's command; on r7910 at
`~/cp/r131/`, its classpath `~/fork/fs9/cp-fs9-r131.txt`; core sha256
fa4012c0b7997b4e39491531ee47cf716b9379919d32f47c424a72746e4b5609; util and events r119's files.
- **Through docx4j's FOs here** (RenderFo, `runfo2.sh`): gold-w21's two probes, the nine variants and x660's two
  documents line for line as the revision's overlay (§5).
- **The corpus, r131 against r130 on r7910** (fs9, docx4j d63e58438, mutool 1.23.10): every render exits 0; 540 of 556
  the same, the other 16 their date and time fields alone, every line in place (the run crossed a UTC midnight from
  r130's; `datecheck.py`: text equal with the digits masked, positions to 0.05pt). Against r128, as r130: 3475's page 6
  space, 3236 the same by layout, and those fields (`cmp-r128-r131.txt`, `cmp-r130-r131.txt`).

Handed to docx4j-76 for the next gate against x659.

A pass would be, against x659 (docx4j-76's fs26 on r128):
- gold-w21's `float-page-above-flow` and `-two` at Word's lines, and the variants' first lines below the band;
- the corpora with no losses, 3475's page 6 the same; events equal;
- the ndb cut: 30aaf19677 and 7dfa52fb98 (with 8df6dfa8d7) at x659's or better, nothing else down.

**Gate x661, PASS** (docx4j-76, r7910, 2026-12-10 12:19 to 12:24, against x659; r131's jars checked before the run):
- the four corpora and the 366 probes: 0 documents on any column, so 3475's page 6 space shows on none;
- events as x660's: against x659 only 9775's bcov 910 to 911, its layout the same;
- gold-w21's eight float-page renders and the nine variants identical to r130's: above-flow and -two at Word's lines;
- the ndb re-saves 6 up, 0 down: 082d9aa8f2 +3 and c997f74452 +4 (both to 1.0000), 29379c07bf +2, 559dcf675c +2
  (page parity 0.58 to 0.89), e1047ee31c +1, 036dd6afba page parity; the originals 4 up, 0 down; 30aaf19677,
  7dfa52fb98 and 8df6dfa8d7 at x659's exactly.
- Given up against r130: e1047ee31c's re-save +1 (0.8095 to 0.8155) where r130 had +19 (0.9226), from the deferred
  edge; not a loss against x659. Untraced (FOs on r7910, `~/fidelity-ndb/score/n660/fop/` and `n661/fop/`).

Recorded by docx4j-76: Enterprise 3cd467e (item 113's Gated line), docx4j 434469b42 (CR-032). The merge, and whether
it joins `.4`, are Jason's.

**Merged** to `2.12-docx4j.4` by fast-forward at f3b9c1f3a on 2026-12-10, on Jason's word ("merge"); it joins `.4`.
The merged head's unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`) has jars equal to
r131's, entry for entry. **x661 on r131 is the fork's baseline.**
