# CR-101: the anchored band's limits found by CR-096 phase 1's gate (F2 to F5)

- **Status:** MERGED to `2.12-docx4j.5` at e30cb7802 on 2026-12-16 (a merge commit), on Jason's word here ("merge"),
  after docx4j-76's gate on drop r161 (§3.1). Unreleased. Ordered 2026-12-15 by Jason here: "now fix F2 to F5", after
  `fop/CR-100` §7's F1 merged. Built on branch `CR-101-anchored-band-limits`, cut from `2.12-docx4j.5` at a0bbae997.
- **Serves:** docx4j's marking of a paragraph-placed box with room for text beside it
  (`docx4j.convert.out.fo.floats.narrowBoxAsObstacle`, off by default since docx4j 3296c0c7d), which these limits
  hold back: round 1 of CR-100's gate (x826) lost nine documents, and with F1 fixed six are still down against
  docx4j's default form (CR-100 §6, §7). Enterprise CR-001 §6.6 items 8 and 10, the paragraph-anchored cases; item
  126 is checked against F2.
- **Capability:** none. Each fault is the fork's own, in its obstacles (`fop/CR-024`, `fop/CR-050`, `fop/CR-100`).
- **Upstream:** none. Apache FOP has no obstacles.
- **Registry:** `fop/CR-101`, done.

## 1. The faults

From docx4j-76's reading of x826 (`~/claude-scratch-archive/docx4j/cr096-phase1-build-20261215/fork/README.txt`),
each reproduced here on r157 (CR-100 §7.2):
- **F2:** a band armed where its holder first lay stays armed when the holder ends a line or a page away; where the
  box is drawn nothing wraps (561, 7923, 559dcf675c, 2823). docx4j-76 has 561 with no marker and with no
  `anchored-band`. F1's fix raised 561 (0.9333 to 0.9578 in x834).
- **F3:** an empty paragraph holding side-by-side bands has its own line set in a gap beside or below them, and its
  unwrapped boxes are drawn from that line (11783, 581pt right; 6614, 156pt low).
- **F4:** after an empty paragraph's four stacked bands, the next empty paragraph and the lines after it run over
  the bands (49fe5bd42a: 3 pages for Word's 5).
- **F5:** 5123's VML box moved up 2.56pt to the measured foot, where Word leaves it. Not established: docx4j-76's
  Word round phase1b (Q2: VML and DrawingML boxes crossing the foot, under a footer above the stated foot, at modes
  15 and 14) settles it.

## 2. The traces

F2, F3 and F4 were traced in parallel by three forks of this session, each from docx4j-76's FOs through docx4j's
managers on r158, with debug prints in an overlay, and each fix measured alone
(`~/fop-session-tools/2026-12-15-cr101/f2/`, `f3/`, `f4/`). They were combined and measured together here
(`int/`). F5 was read from docx4j-76's Word round phase1b (Q2, both Words).

### 2.1 F2, a band placed from where its holder first lay

Two mechanisms; F4's second covers one of them.
- **On the same page** (7923, 559dcf675c). After the edge of a page's first bands, the list read beside them is scanned
  for the page's other obstacles (`scanObstaclesOfFirstPage`, `armObstaclesOfPageAfter`). The scan arms every holder
  on the page where that reading puts it, so a holder past the bands' foot is armed too. Its lines above were broken
  at the bands' width, so it lies lower than it will: 7923's "Student support team" holder by one line (11.5pt). A word
  band is placed once and stays (`fop/CR-050`), so it isn't taken up again where the list after the foot meets its
  holder. Its drawing stayed a line low, and the lines ran where Word wraps them.
- **A page away** (561): the holder lands on a later page, where the band was never armed. F4's second fix takes it up
  there. r158 already had 561's cut right, by F1's fix (CR-100 §7.1).
- 2823 (a picture 165pt low on its page) is not reached by either; not traced.

### 2.2 F3, a paragraph's unwrapped boxes drawn with its moved line

- An absolute container with no `fox:wrap`, in docx4j's zero-height holder, is drawn from its holder.
- The holder is placed where the paragraph's part lands, after the paragraph's own bands have moved it:
  - across, into the band's widest free segment (`FlowLayoutManager.addChildArea` sets the part's x to that segment's
    start intrusion);
  - or down, below a clearing band.
- `BlockContainerLayoutManager.intrusionLeftOut` takes the x back only for a box placed from the column or one that
  wraps.
- So 11783's character-relative VML boxes went 580.9pt right, and 6614's (unmarked) 156pt down.
- Only marked drawings escape this, settled once at their first arming. Word places the paragraph's other boxes from
  where the paragraph lies before its own bands move its lines.

### 2.3 F4, an empty paragraph's stacked bands lost

Three faults, each needed for 49fe5bd42a.
1. **A band armed in a list that ends at another band's foot is dropped.** Page 2's narrow header-like drawings take
   the first edge. The list read beside them is scanned, and the next empty paragraph's four stacked bands (and the
   one after's five) are armed and started. The walk then reaches the narrow band's end edge before their tops. At an
   end edge the armed rows were never handed to the page's set, so they were started, in no set, and never armed
   again: the lines after ran over them.
2. **A paragraph-relative word band started for one page isn't taken up on the page its holder lands on.**
   `takeUpOnLaterPage` served page-relative obstacles only (`fop/CR-084`).
3. **The cap path's row is lost.** CR-100's cap path added its row straight to the page's set during the walk. The set
   is cleared when the walk's list reaches a new page, so the row went with it.

### 2.4 F5, a moved box with a distance below it

Word's round phase1b (Q2, Mac and Windows), with docx4j-76's readings:
- **Word moves the box itself to end on the foot.** Its bottom wrap distance falls past the foot. With 3.6pt above and
  below (fz221, fz222), the box is at 669.9 to 769.9 and the lines above end 3.6pt over its top.
- **The fork ended the band, distance included, on the foot:** 666.3 to 766.3.
- **Word's foot under a footer that rises above the stated margin is the footer's top.** That is the fork's measured
  foot already (fz223 to fz226).
- **5123:** its 3.6pt is that distance. Its footer's top, 778.90, is the fork's foot. r157 ended the box at 775.29 and,
  with F1's rule, the band then counted as moved up over its anchor's line.
- **Not taken:** Word stops a moved VML box short of the foot, by 1.0pt on the Mac and 0.5 to 1.1pt on Windows,
  varying by case. The lines beside are the same either way.

## 3. As built, 2026-12-15

**The code:**
- **F2** (`PageBreakingAlgorithm.armObstacleHeldBy`): the first page's scan, in a list read beside a band, doesn't
  arm a word band whose holder lies past that band's foot. The list after the foot arms it where it meets the holder.
- **F3:**
  - `PageBreakingAlgorithm.settleWordBand` records the paragraph's origin on the page (the column's start, the holder's
    top, the start intrusion then) when its drawing is settled (`ObstacleRegistry.settleParagraph`).
  - `BlockContainerLayoutManager.getParentArea` draws an absolute container with no wrap, held directly by a holder in
    that paragraph, fixed from that origin. Its x is from the column where it is placed from the column, otherwise
    from the intrusion then in force; its y is the origin's top plus its offset.
- **F4:**
  1. at a band's end edge, `PageBreaker` hands the page's set the word bands armed in the list whose top lies at or
     past the foot (`addPageObstacleOnce`; `PageBreakingAlgorithm.isArmedWordBand`);
  2. a word band records its armed page, `takeUpOnLaterPage` serves word bands too, and `setArmedPage` keeps -1 for a
     clearing page-relative band only;
  3. the cap path's row also goes into the armed set.
- **F5:** a kept drawing is moved by its drawn box's foot. That is the band's foot less the distance after and the
  container's before border and padding, which the container is drawn above its rectangle by and which docx4j's
  distances make up for (`Obstacle.setDrawingRaise`, `getBandFootBelowDrawing`, set in `markWordBand`).

**Measured** (docx4j's managers on r158 with the overlay):

| case | r158 | built | Word |
|---|---|---|---|
| 7923, "Hold to high" box text | 220.5 | 209.0 | 209.4 |
| 7923, "Short term goal" line ends at x | 519.3 | 387.9 | 390.1 |
| 559dcf675c, the four headings' x | 72.0 | 103.0 to 105.0 | 103.0 to 105.2 |
| 11783, the unwrapped boxes' text x | 602.7 | 21.8 | 22.6 |
| 6614 (unmarked form), "Week 1" y | 376.3 | 220.0 | 220.4 |
| 49fe5bd42a (A.fo), pages | 3 | 5 | 5 |
| 49fe5bd42a, "General Comments" | 551.2 | 553.6 | 553.7 |
| phase1b fz221/fz222, the box | 666.3 to 766.3 | 669.9 to 769.9 | 669.9 to 769.9 (DrawingML) |

- **docx4j-76's four sets** (round phase1, the trial's probes, their text-box copies, the bench at target mac):
  - default form: unchanged, but 854e54d0d4's box 2pt lower (F5; its page-wide box is docx4j's Q1);
  - with `narrowBoxAsObstacle=true`: unchanged, but 49fe5bd42a (3 pages to 5, toward Word) and 854e54d0d4 as above.
- **`AnchoredBandLimitsTestCase`:** F2, F3 and F5 in plain XSL, both modes; each fails without its change.
- **Item 126** (§6.6): its three FOs throw as before. It is unmarked bands, which none of this touches.
- **fs9 r159** (F2 to F4, 3e704d4ac) against r158 found one mover, 4253. A fixed text box's band was handed to the
  page's set by F4's first fix, and its restart put the lines after it 22pt low, where r158 had Word's ("Preparada por"
  at 477). F4's hand-over is now for drawings placed from their paragraphs only (1edc78ce5), and 4253 is r158's again.
- CI's command on r7910 4540 tests, 0 failures, checkstyle 0, spotbugs 0. Drop r161 (1edc78ce5;
  `~/fop-renderers/r161-CR-101-1edc78ce5/`, core sha256 4ca42d72...; events and util r153's; r7910 `~/cp/r161/`).
- **fs9 on r7910** (docx4j d63e58438, which marks its drawings `anchored-band`):
  - r161 against r159 (12:17:25 to 12:29:49 UTC): 553 of 556 the same, 5361's and 11875's times, and 4253 back to r158's
    line for line.
  - r159 against r158: besides 4253, two documents whose text is the same and pictures moved, 719 and 11256 (the same
    in r161). In 719 two pictures go 34.5pt and 11.5pt up, to Word's places exactly (360.296 for 360.3, 670.069 for
    670.07), and one on the next page 11.5pt up. In 11256 the same two pictures go 34.5pt and 11.5pt up, away from
    Word's place on the page (314.3) but to Word's place from their paragraphs: 25.9 and 23.5pt below the paragraph
    lines Word draws them 26.0 and 23.4pt below, where r158 had 60.4 (over the next paragraph's text) and 35.0. The
    page's text there is 34.4pt above Word's, from earlier pages (11 against Word's 9). F2's scan, both.

**Not done:** 2823 (F2(c)); a plain-XSL test for F4; the VML offset.

### 3.1 The gate, 2026-12-15

docx4j-76's, on drop r161:
- **The control,** x836/x837: docx4j's default form (fs114, 3296c0c7d) on r161 against x832/x833 on r158.
  - Up: ndb f43f6ef305 (a compare redline), 0.9809 to 0.9973, now 100%/100%. The image-anchored probe, median dy
    -56.77 to 0.04.
  - 719 and 11256: scores the same, their pictures moved (§3); real3's line events 2901 to 2911.
  - **One mixed down, ndb 559dcf675c,** 0.9593 to 0.9512 (parity 96%/86% to 95%/92%; max dy 172.99 to 61.20, median
    18.34 to 29.80). Read here from the gate's FOs and PDFs (`~/fop-session-tools/2026-12-15-cr101/g559/`; the FOs
    differ only in a picture's temporary path):
    - r161 puts page 1's and page 2's headings beside their icons at Word's x (104.2, 103.0), where r158 ran them
      through the icons (x 72);
    - r161 sets page 1's last bullet ("To comply with the law…") on page 2, where r158 drew it with its text 2.5pt past
      the body's foot (772.4 against 769.9). Word has it on page 1 at 754.2, because Word's page 1 lies 18pt above the
      fork's, in r158 and r161 alike. Word sets the title "General Data Protection Regulation" on one line (94.6). The
      fork sets it in segments beside a drawing ("General", "Data", "Protection" on one line, "Regulation" on the
      next, 91.2 and 112.8), so every later line is a line lower.
    - So the loss is r158's line past the foot no longer covering for the title's extra line. That title's segments
      are an older difference, not traced.
- **The candidate,** x838/x839: fs114 with `narrowBoxAsObstacle=true` on r161 against x834/x835 on r158. No down
  anywhere.
  - Up: 49fe5bd42a 0.7792 to 0.961, 11783 0.6582 to 0.7236, 5123 0.92 to 0.98, 7923 0.9455 to 0.9591, 4994 0.9478 to
    0.9536, 559dcf675c 0.9431 to 0.9512, f43f6ef305 0.9809 to 0.9973.
  - Events: bcov 214 to 219 (real2) and 960 to 990 (real3); line 2901 to 2911 (real3: 719, 11256).
- **The narrow form against the default, both on r161** (x838 against x836, what turning docx4j's property on would
  do now):
  - up: 49fe5bd42a, 561, 4994, 7923, 6614, 7046;
  - down: 11783 (0.7455 to 0.7236; its boxes at 21.8 for Word's 22.6, the parity still below the default's) and
    badc3ff7cc (docx4j's box size). docx4j keeps the property off.
- **x836/x837 on r161 are the branch's baselines.**

### 3.2 The merge, 2026-12-16

Merged to `2.12-docx4j.5` at e30cb7802 (a merge commit) on Jason's word here ("merge"); `.5` had moved on since the
branch's cut only in `CLAUDE.md`. The merged head: CI's command on r7910 4540 tests, 0 failures, checkstyle 0,
spotbugs 0; its core jar equal to r161's in all 2849 entries, so docx4j-76's gate on r161 is the head's. **x836/x837
on r161 are the fork's baselines.** The worktree `../fop-cr101-wt` is removed; the branch is kept, local.

Open, not ordered: 2823 (F2's case none of the fixes reaches); 11783's line match with narrow marking; 559dcf675c's
title set in segments beside its drawing; a plain-XSL test of F4's hand-over; Word's VML offset at the foot (0.5 to
1.1pt short), not taken.
