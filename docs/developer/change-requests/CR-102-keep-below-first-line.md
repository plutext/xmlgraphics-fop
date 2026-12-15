# CR-102: a kept drawing moved up no further than its anchor's first line

- **Status:** MERGED to `2.12-docx4j.5` at b2cfbe5a5 on 2026-12-16 (a merge commit), on Jason's word here ("merge"),
  after docx4j-76's gate on drop r162 (§3.1). Unreleased. Ordered by Jason in docx4j-76's session on 2026-12-16
  ("push, then start plan step 1; instruct the fork please"): plan step 1 is to finish `fop/CR-096` phase 1 on the
  unreleased `2.12-docx4j.5`, 11783 first. The rest of phase 1's open items (CR-101 §3.2) are in this CR too, as
  docx4j-76 agreed, not in a CR-103. Built on branch `CR-102-keep-below-first-line`, cut from `2.12-docx4j.5` at
  dd3c3c2a6.
- **Serves:** docx4j's marking of a paragraph-placed box with room beside it
  (`docx4j.convert.out.fo.floats.narrowBoxAsObstacle`, off by default). On r161, turning it on lost one document,
  11783 (gate x842 against x840), and Enterprise CR-001 §6.6 item 8 (Enterprise ae74992) names that loss as what keeps
  the property off. Item 8 also lists 2823, which this CR fixes too.
- **Capability:** none. It changes `fop/CR-100`'s keep-on-page (hook `obstacle-keep-on-page`) and is the fork's own.
- **Upstream:** none. Apache FOP has no anchored band.
- **Registry:** `fop/CR-102`, done.

## 1. What the gate left open

From CR-101 §3.2 and docx4j-76's brief for plan step 1:
- **11783** (real): with narrow marking, its page 1 "Week 1" box (VML, 114.95 x 523.5pt, 9pt below a paragraph at
  the body's top) is drawn 2.27pt higher than in the default form and in Word, which are the same. Nothing else on its
  six pages moves. That box is 0.7455 to 0.7236 on the scoreboard, the only down with the property on.
- **2823** (real2): with narrow marking, 12 pages to Word's 11. Page 10's picture is drawn 165pt low, at 201, while its
  paragraph lands on page 11.
- **559dcf675c** (ndb): its title "General Data Protection Regulation" set in segments beside a drawing, where Word
  fits it on one line.
- **A plain-XSL test for F4's hand-over** (`fop/CR-101` §2.3, its first fault), which CR-101 tested only through
  49fe5bd42a.
- **Word's VML offset at the foot:** Word stops a moved VML box 0.5 to 1.1pt short of the foot.

## 2. The traces

Through docx4j-76's fs115 (docx4j df790af05) on r161, from its FOs and the docx
(`~/fop-session-tools/2026-12-16-cr102/`).

### 2.1 11783: keep-on-page fires where Word's doesn't

- Narrow marking writes `docx4j:keep-on-page="body"` on each box. Week 1 is the tallest: its foot is 2.27pt past the
  body's foot, which is its footer's top (two Calibri 11pt lines of 13.43pt, the page number and an empty paragraph,
  above the stated bottom margin). CR-100 moves it up 2.27pt.
- Word leaves it there. Its footer's page number is 0.4pt lower than the fork's, so its box crosses by about 1.9pt.
- Phase1b's fz211 had a VML box 2.5pt past the foot moved, and fz209, 2pt clear, left alone. Nothing measured lay
  between, and the anchor was also the section's last paragraph and the page's first.
- **Word's rounds footslack1 and footslack2** (docx4j-76, Word for Mac, 45 probes in 11783's geometry, docx4j
  3394932f7; readings in `word_float_probes.py` and `footslack1.tsv`, `footslack2.tsv`) settled it. Word moves a box
  crossing the foot up to end on it, **but never above the foot of its anchor's first line**:
  - a box whose top lies in that line isn't moved at all: footslack1's A1 to A4 at every crossing from 0 to 3pt, the
    section break in the paragraph or not, VML or DrawingML; fz297 to fz301 up to 20pt past;
  - one below it is moved as far as that line's foot: fz302, fz303, and fz309 in DrawingML;
  - where that isn't far enough, the anchor and its box go to the next page (fz304 and fz305, the anchor the page's
    second paragraph): CR-100 §7's F1;
  - but where the anchor is the page's first paragraph the box stays where it is placed, past the foot. That is
    11783.
  - With no footer above the margin (footslack1 B), a box in its first line crossing the stated foot by 0.5 to 2.5pt
    isn't moved either. Phase1b's fz211 was moved because its box lay far below its anchor.
- **Word for Windows** (16.0.20326.20440, both rounds, docx4j 07d0e1867) moves and leaves the same boxes on all 45.
  - Five VML boxes are under a point lower than the Mac's: fz300 and fz301 at offset 0 by 0.74, and the moved fz302,
    fz303 and fz306 by 0.5 to 0.76. fz303 stops at 50.50 where the Mac's stops at 50.00.
  - DrawingML is the same on both.
  - Its 11783-geometry page number baseline is 576.5 (the Mac's 576.2), as in 11783's own PDF.

### 2.2 2823: a holder past the foot

- Page 9's list reaches the page 10 picture's holder at 716.6pt, past that page's foot at 707.3pt. The whole of page
  9 lies before it with no feasible break, so the walk's only page start is the list's own, page 9's.
- r161 arms the band there and moves it up to end on page 9's foot. The table rows above (two columns of 220pt) can't
  go beside it, so they go to page 10. The band is armed again where the holder then lies on page 10 and settled at
  201, but its paragraph goes on to page 11.
- In the default form the band crosses the foot unmoved, CR-024's deferral breaks the page before the holder, and the
  band is taken up on page 10, as Word's.
- A drawing whose anchor's first line lies past the page's foot isn't on that page. Word places it from its
  paragraph, on the page the paragraph lands on.

### 2.3 559dcf675c: docx4j's

- The logo left of the title is an unwrapped absolute container plus an `fo:float` docx4j writes for its wrap, 90.75pt
  wide with 9pt padding, at the margin. The logo itself is placed 57.05pt left of the column (wrapTight, behindDoc), so
  its band ends at 105.7 at most, and Word's lines start at 92.6. The fork's start at 171.8.
- The title opens with ten preserved spaces (44.5pt at 16pt bold), which Word keeps (text from 137.1). docx4j's rule
  writing leading whitespace as an `fo:leader` of its width (Enterprise CR-001, batch 2's E19) didn't fire, the
  paragraph's first runs being empty, and FOP drops the spaces.
- With both, Word's line is 341pt for a 340.5pt title. Without the float the fork sets the title on one line; without
  the right-hand band too.
- Both are docx4j's. docx4j-76 took them on 2026-12-16, to gate on their own.

### 2.4 Not taken: Word's VML shortfall

Word stops a moved VML box short of the foot: by 1.0pt on the Mac and 0.5 to 1.1pt on Windows (phase1b), and 1.25pt in
footslack2's fz302. DrawingML ends on it. The figure varies between Words, and the fork can't tell VML from DrawingML
without a new marker. docx4j-76 agreed.

## 3. As built

**The code** (`PageBreakingAlgorithm.armObstacleHeldBy`, CR-100's keep-on-page):
- **The cap,** under `body`: a drawing crossing the foot is moved up by the crossing, but no further than its drawn
  top's height above its anchor's first line's foot (`firstLineFoot`: the holder's place, the glue and boxes after
  it, and the first box with content). The drawn top is the rectangle's top less the container's before border and
  padding, as F5's foot (`Obstacle.getDrawingTopBelowBand`).
- **Where the cap holds it short,** the paragraph goes with the drawing to the next page, by CR-024's deferral as F1's
  did. That deferral already leaves a page's first paragraph where it is (no break before its holder), so there the
  drawing stays past the foot.
- **A drawing moved up in the body without the cap** leaves its paragraph on the page. CR-100 sent it with the drawing
  where the moved band held the paragraph's first line, which the cap now rules out but for the distance kept above the
  box. A band clearing the column at the foot unmoved, and `paper`'s moves (modes 12 and 14), keep CR-100's test:
  footslack was mode 15 only.
- **A drawing whose anchor's first line lies past the page's foot,** `body` or `paper`, isn't kept on that page: it is
  taken up as an unkept drawing is, deferred with its paragraph.

**Tests** (`AnchoredBandLimitsTestCase`, both modes):
- a drawing in its anchor's first line on the page's first paragraph, 2.1pt past the foot, stays (11783);
- one 20pt below its anchor, 10.1pt past, moved up to its first line's foot;
- a kept drawing 300pt wide whose holder lies past the foot goes to the next page with its paragraph, the lines above
  staying (2823);
- F4's hand-over in plain XSL: four narrow drawings stacked in an empty paragraph, their tops past an earlier band's
  end edge, narrow the lines beside them.
- The first three fail on r161's code. The fourth fails on r158's, before F4's fix: its lines run full width past
  the four, checked with r158's jar in FOP's own layout.

**Measured** (fs115 on r161 against the same with the change, on r7910; `~/fop-session-tools/2026-12-16-cr102/`):
- **footslack1 and footslack2, narrow on:** all 45 at Word's place. VML ends up to 1.25pt short in Word (§2.4), and
  DrawingML on the foot. r161 had 33 of them moved.
- **11783 narrow:** line for line the default form, Week 1 at Word's 44.4 to 567.9.
- **2823 narrow:** line for line the default form, 11 pages, its pictures on pages 10 and 11.
- **Phase1b, round phase1, the trial's probes, their text-box copies and the bench at target mac,** default and narrow:
  nothing moves.
- **The four corpora** (556, fs115, `cmpfs9.py` by layout; 20:42 to 21:11 UTC):
  - default form: 555 the same, and 11875 by its time field alone, as always;
  - narrow: 553 the same, 11783 and 2823 as above, 11875 by its time.
- CI's command: 4544 tests, 0 failures, checkstyle 0, spotbugs 0 (code e1665430f).

**Drop r162:** `~/fop-renderers/r162-CR-102-e1665430f/`, on r7910 `~/cp/r162/`; core sha256 f196a53a...
(`f196a53adf5a3ec9eb9df0578023bf7699eb074a4a8fe85c2378f8db4ac6d9d2`). Events and util are r161's. Against r161's core,
`Obstacle` and `PageBreakingAlgorithm` differ, nothing else.

### 3.1 The gate, 2026-12-16

docx4j-76 on r7910, drop r162 (core sha256 matched; events and util `.4`'s, as in every r161 gate):
- **Control x856/x857** (fs115 default on r162, against x840/x841 on r161): 0 changed in every set, events equal.
- **Candidate x858/x859** (fs115 with `narrowBoxAsObstacle=true` on r162, against x842/x843 on r161): events equal, no
  down.
  - 11783: 0.7236 to 0.7455, the default form's score.
  - 2823: 12 pages to Word's 11 (page parity 0.8644 to 0.9977), line for line the default form; line parity unchanged
    at 0.9977.
- **The property on against off, both on r162** (x858 against x856): no down anywhere. Up: 49fe5bd42a 0.909 to 0.961,
  4994 0.90 to 0.954, 561 0.941 to 0.958, 7923 0.948 to 0.959, 6614, 7046. 11783 no longer keeps the property off; docx4j
  turns it on at its move to `.5` (Jason's plan, step 5).
- **x856/x857 and x858/x859 on r162 are the branch's baselines.** The merge is Jason's.

### 3.2 The merge, 2026-12-16

- Merged to `2.12-docx4j.5` at b2cfbe5a5 (a merge commit) on Jason's word here ("merge").
- The merged head: CI's command 4544 tests, 0 failures, checkstyle 0, spotbugs 0, on r7910. Its core jar is r162's in
  all 2849 entries, so docx4j-76's gates on r162 are the head's.
- **x856/x857 and x858/x859 on r162 are the fork's baselines.**
- The worktree `../fop-cr102-wt` is removed; the branch is kept, local.
- With CR-102, CR-096 phase 1 is finished in the fork (Jason's plan, step 1). `.5` is released at the plan's end (step
  4), after docx4j's §8 list and phase 2's design review; docx4j then moves to `.5` and turns `narrowBoxAsObstacle` on.

**Found, not phase 1's, not built:**
- **2823, both forms:** pages 10 and 11 are 12.2pt low. The fork prints a header there ("Pagina 8 van 7",
  "Pagina 1 van 7") which Word's pages don't have, so the measured header pushes the body down. That's the start of
  a page-master-by-content part (`fop/CR-017`) on a page its deferred holder opens. Whose it is isn't read.
- **CR-024's deferral where no legal break precedes the holder** (a kept block before it, kept with the next): the
  holder stays on the page past the foot and its drawing is left unsettled, drawn from it. That's r161's for an unkept
  drawing too; a kept one now takes the same path, where r161 moved it onto the foot.
</content>
</invoke>
