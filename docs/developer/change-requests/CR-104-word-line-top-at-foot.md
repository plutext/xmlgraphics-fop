# CR-104: a Word-mode line's top at a float's or band's foot

- **Status:** MERGED to `2.12-docx4j.5` at 8f210c6cf on 2026-12-16 (a merge commit), on Jason's word here
  ("merging CR-104"), after docx4j-76's gate on drop r167 (§9.1) and the merged head's on r168 (§9.2). Unreleased.
  Ordered the same day ("CR-104 decisions as recommended", §8.1), after it was written on his word ("The d94268aa8a
  trio: please write fop/CR-104"). Built on branch `CR-104-word-line-top-at-foot`, cut from `.5` at e518d2c93.
- **Serves:** Enterprise CR-001 §6.6 item 127, recorded by docx4j-76 at Enterprise ad86bec with this session's
  wording. ndb d94268aa8a, 0354a8143c and 3cb3ce78a0, one template; docx4j-76's plan-step-2 list (CR-096 §8's "the
  obstacle form in place of the float spacer", 65 points between them), which docx4j-76 handed here as a renderer
  question.
- **Capability:** none. It corrects the fork's own foot test (`fop/CR-024` §11.3) for Word mode's lines. docx4j writes
  nothing new and has nothing to change.
- **Upstream:** none. The rule is the fork's, and the line box it misreads is Word mode's.
- **Registry:** `fop/CR-104`, done.

## 1. The case

ndb d94268aa8a, page 1. A right picture, wrapSquare `wrapText="left"`, 175.45 x 108.85 at x 350.70 to 526.15 and y
70.00 to 178.85, 0.85pt above its paragraph. docx4j writes it as the picture positioned, plus a right `fo:float`
(`padding-left="11.35pt"`) holding a spacer `fo:block-container` 173.75 wide and 114.3 high, anchored in the empty
paragraph before a 22pt heading (line-height 29.093, space-after 8pt).

The next paragraph's first line (11pt, line-height 14.546, `docx4j:line-multiple` 1.15):
- **Word:** baseline 197.09, full width (70.82 to 496.05). Its top, 186.78, is below the band's foot.
- **The fork** (r161, and Central `.4`): baseline 196.99, narrowed to end at 308.03 beside the float. Every line after
  it breaks at other words.

0354a8143c and 3cb3ce78a0 are the same template. There the fault is inside the body paragraph, its third line narrowed
(to 300.10 and 301.89, where Word's run to 502.59 and 349.44), and everything after it is a line low. Line parity:
d94268aa8a 0.8909, 0354a8143c 0.9455, 3cb3ce78a0 0.9688 (docx4j-76).

docx4j-76 tried a one-sided marked obstacle in place of the float. It moved none of the three, because an obstacle's
end edge goes through the same foot test (§2; read from the code, not run).

## 2. The mechanism

Traced here through docx4j's managers on r161 with trace prints (`~/fop-session-tools/2026-12-16-d942/`). Line
numbers are at 2.12-docx4j.5's head.

- At a candidate end edge, `PageBreakingAlgorithm.considerLegalBreak` asks whether the next line lies below the
  float's foot: `edgeWidth + textOffset >= floatHeight` (2403).
  - `edgeWidth` is `widthUpToNextBox`: the glue before the next box included, which is where the 8pt space-after goes.
  - `textOffset` is `lineBoxTopOffsetOfNextBox` (4390-4398), which is `-line.getSpaceAfter()`.
  - The same pair decides the infinite line penalties at 2212 and the clearance in `deactivateNode` at 4449
    (`floatEdgeTextOffset`).
- That offset is `fop/CR-024` §11.3's rule for FOP's own lines, whose `KnuthBlockBox` holds the leading split around
  the text: Word draws the box a half-leading higher, so the test reads the line's top that far above.
- A Word-mode line's box is already Word's line box: its `spaceBefore` is the font's line gap above the text. Its
  `spaceAfter` is the auto multiple's extra, which Word puts below the text (Enterprise §6.6 item 14).
  `WordLineLayoutManager` sets it (260-262, 1673-1687), and `LineLayoutManager` leaves it out of the box and emits it
  after the break as a `LeadingGlue` (1676-1691). The heading's baselines confirm Word's placement: its first line's
  top 91.40 + baseline 20.64 = 112.03, Word 112.1.
- So for every Word-mode line spaced by a multiple above 1, the test reads the line's top a whole `spaceAfter` above
  where its box begins: 1.897pt at Arial 11 × 1.15. A line whose top lies within that distance below the foot is
  taken as beside the float.
  - The break before it is refused.
  - `handleBox` (779) takes the end edge one line later, after a line already broken at the float's width.

**The numbers** (d94268aa8a):
- The list beside the float begins at page y 70.85, the anchor line's top and the float's top. `floatHeight` is
  114300, so the foot is at page 185.15.
- At the break between the heading and "Dass" (element 17), `edgeWidth` is 115825: the heading's last line ends at
  104030, then 3795 of `LeadingGlue` and the 8000 space. The line's top is at page 186.675.
- The test: 115825 − 1897 = 113928 < 114300. It is short by 0.372pt, so no edge there.
- "Dass" line 1 ends at 128474 ≥ 114300. `handleBox` asks for the edge, and it is taken after that line (130371).

**0354a8143c and 3cb3ce78a0** (the same numbers in both): between body lines 2 and 3, `edgeWidth` 114502 − 1897 =
112605 < 114300. The edge goes one line later, so line 3 is narrowed.

**docx4j's float is right.** Word's band foot is the picture's top 70.00 + 108.85 + `effectExtent` b 0.65 + `distB`
5.65 (71755 EMU) = 185.15, which is the float's foot exactly. Word's next lines start below it: 186.78 in d94268aa8a,
about 185.3 in the other two.

**CR-024 §11.3 predicted the other sign.** Its last sentence said a docx4j line manager would test the foot "one
leading below Word's". That was written before `fop/CR-031` moved Word mode into the fork and its leading behind the
break (`fop/CR-041`). Since then the test reads Word-mode lines one leading *above*. This CR corrects that sentence
when it is built.

## 3. The change

In `lineBoxTopOffsetOfNextBox`: a Word-mode line, whose box leaves its leading out, has its top at the box's top (an
offset of 0). Every other line keeps `-spaceAfter`.
- **FOP's own lines** keep the leading inside the box, so they are unchanged.
- **Single-spaced Word-mode lines** have no `spaceAfter`, so they are unchanged. CR-024 §11.3's probes were
  single-spaced (line-height = line box = 13.799), and its test case 10 doesn't move.
- **How to tell a Word-mode line:** the scratch overlay tests the box's width against `spaceBefore + lineHeight`. The
  build should mark it explicitly instead, with a flag on `LineBreakPosition` set by Word mode's line manager when it
  moves the leading out, read here. That way a box of that width by coincidence can't trip it.
- **Where it acts:** the three sites that use the offset (2212, 2403 and `deactivateNode` 4449). They serve floats and
  obstacles' bands alike, since obstacles are floats in this model (`fop/CR-024` §10.5).
- **The comments** at 2393-2395 and 4447-4448 and CR-024 §11.3's last sentence are corrected to say what Word mode's
  box is.

## 4. Measured: a scratch overlay on r161

The overlay is the change above, switched on by `-Dfix.wordtop=true`. Without the switch it gives r161's lines
exactly. Each cell is baseline / x-end in pt.

| line | Word | r161 | with the change |
|---|---|---|---|
| d94268aa8a "Dass..." line 1 | 197.09 / 496.05 | 196.99 / **308.03** | 196.99 / 496.31 |
| d94268aa8a line 2 | 211.51 / 498.43 | 211.54 / 524.42 (other words) | 211.54 / 498.76 |
| d94268aa8a line 3 | 226.15 / 505.87 | 226.08 / 515.27 (other words) | 226.08 / 506.09 |
| 0354a8143c body line 3 | 195.65 / 502.59 | 195.67 / **300.10** | 195.67 / 502.40 |
| 0354a8143c the next paragraph | 276.6 | 290.9 | 276.4 |
| 3cb3ce78a0 body line 3 | 195.65 / 349.44 | 195.67 / **301.89** (and a line more) | 195.67 / 349.58 |
| 3cb3ce78a0 the next paragraph | 218.23 | 232.8 | 218.22 |

Lines at Word's place (page, and y within 3pt), r161 against the change:
- d94268aa8a: 37 → 41 of Word's 58;
- 0354a8143c: 16 → 97 of 114;
- 3cb3ce78a0: 8 → 23 of 34.

No line moved further from Word. In 0354a8143c and 3cb3ce78a0, everything after the paragraph comes up a line, onto
Word's lines.

## 5. Risks

- **The reach:** every Word-mode line spaced by an auto multiple above 1, at a side float's or an obstacle band's
  foot. A line whose top lies within its `spaceAfter` below a foot goes full width instead of beside it, and the
  lines after it may break at other words. docx4j-76 expects the three documents up, and reads every other mover.
- **The evidence** is these three documents, from one template, read against Word's PDFs (both Words' goldens agree
  on the corpus). It confirms the direction. It doesn't map the boundary: whether Word's test is the line box's top
  exactly, at other multiples (1.5, 2), and at a band's foot as at a float's. A probe round would settle it (§8).
- **The start edge and the text-bottom test** (`nextLineCrosses`, CR-024 §11.3) read `spaceBefore + lineHeight`, which
  Word mode's box already is. Read from the code, they aren't affected; the build's tests check it.

## 6. Tests

`WordLineTopAtFootTestCase`, plain XSL:
- **Word mode, 1.15 spacing, a right float:** a line whose top lies 0.5pt below the float's foot is full width, where
  it was narrowed. One whose top lies 0.5pt above is narrowed.
- **The same at an obstacle's band** (`fox:wrap` square): the same two lines.
- **Word mode, single spacing:** unchanged. CR-024's test case 10 still passes.
- **FOP's own mode:** unchanged, both shapes.

Each Word-mode multiple case fails on r161's code.

## 7. Plan, if ordered

1. A branch `CR-104-word-line-top-at-foot` from `2.12-docx4j.5`, in a worktree, beside CR-103's.
2. The change and the tests. CI's command on r7910.
3. A drop. The pre-check, fs115 on the four corpora, default and narrow, against the current head's drop: expected
   movers are Word-mode multiple-spaced lines at a foot only.
4. docx4j-76's gate: the control against the fork's baselines, and the three documents read.
5. The merge, on Jason's word.

About a day with the gate. It is independent of `fop/CR-103` (a body float's end edge, not a region's lines). A merge
of either wants the other rebased only in `PageBreakingAlgorithm`'s change notice.

## 8. Decisions for Jason

1. **Build it.** Recommended: yes. It is the fork's fault, about ten lines of code, and docx4j has no workaround.
2. **A Word probe first, or in parallel.** Recommended: in parallel, docx4j-76's. Lines spaced 1.15, 1.5 and 2, with
   tops 0.5, 1, 2 and 3pt below a float's foot and below a band's foot, on both Words. It maps the boundary the three
   documents don't (§5). If it disagrees, the change is revised before the merge.
3. **The release line.** Recommended: `2.12-docx4j.5`, beside `fop/CR-103`, since `.5` is released after phase 2 is
   built anyway.
4. **The Word-mode marker:** an explicit flag on `LineBreakPosition`, not the overlay's width test (§3). Recommended:
   the flag.

### 8.1 Decided, 2026-12-16

Jason, here: "CR-104 decisions as recommended".
1. **Build it.**
2. **docx4j-76's Word probe, in parallel:** lines spaced 1.15, 1.5 and 2, with tops 0.5, 1, 2 and 3pt below a float's
   foot and below a band's foot, on both Words. If it disagrees, the change is revised before the merge.
3. **On `2.12-docx4j.5`,** beside `fop/CR-103`.
4. **An explicit flag on `LineBreakPosition`,** set where Word mode moves the line's leading out of its box, read by
   the foot test.

## 9. As built, 2026-12-16

On branch `CR-104-word-line-top-at-foot`, cut from `2.12-docx4j.5` at e518d2c93. Built by an agent from this CR; its
diff read and checked here.

**The code** (6b3f9eda0):
- `LineLayoutManager.LineBreakPosition` gains a flag, `isLeadingOutOfBox()`. It is set in `postProcessLineBreaks`, the
  only place where a box leaves its leading out: when the line manager keeps its leading below its lines (Word mode
  with `docx4j:line-box`), and the line's `spaceAfter` is above 0, just before that `spaceAfter` becomes the
  `LeadingGlue`.
- `PageBreakingAlgorithm.lineBoxTopOffsetOfNextBox` returns 0 for a flagged line, and `-spaceAfter` as before for
  every other.
- The three sites read the offset through that method: `handlePenaltyAt`, `considerLegalBreak` (and its copy into
  `floatEdgeTextOffset`) and `deactivateNode`. They changed nothing else.
- The comments at the foot test are corrected.

**CR-024 §11.3** gains a dated correction note (a12ef412d); its old sentence is kept.

**Tests** (`WordLineTopAtFootTestCase`, 7). Word mode at 1.15 (a 12pt box with 1.8pt of leading glue):
- a line 0.5pt below a float's foot, full width and in place, against 0.5pt above, narrowed: between paragraphs and
  inside one;
- the same at an obstacle's band;
- a widows-kept last line below a band's foot (the class-line penalty path);
- single-spaced Word lines and FOP's own lines unchanged.
The five Word-mode multiple cases fail on the branch's base code. CR-024's test case 10
(`block-container_fox-wrap.xml`) is FOP's own mode, which the change can't reach, and passes.

CI's command: 4551/0, checkstyle 0, spotbugs 0 (r7910, cr104-full).

**Drop r167** (core sha256 cec6f3c0...; events and util as `.4`'s). Against r162's core, only `PageBreakingAlgorithm`
and `LineLayoutManager` (and their inner classes) differ. Its pre-check, fs115 on r162 against r167, the four
corpora (04:07 to 04:35 UTC), moved three documents besides 11875's time field, the same in both forms. Each moved to
Word's lines:
- real3 4253: "RNC 112-10143-6" from x 240.8 to 85.0, Word's 85.0;
- real2 2189: page 3's URL line breaks where Word's does (lines at Word's place 23 to 25);
- real3 8371: page 49's caption full width at 316.9 (Word 317.1), and the pages after it follow (lines at Word's place
  1507 to 1797, of Word's 2018).

### 9.1 The gate, 2026-12-16

docx4j-76 on r7910, drop r167, on today's docx4j (fs122), in four pairs:
- **Baseline x892/x893** (fs122 on r162 against x886/x887 on r161): 0 changed in every set, so CR-102's default form
  is inert on today's classes too.
- **Default x894/x895** (fs122 on r167 against x892/x893): events equal. Movers, all up:
  - real2 2189: 0.8704 to 0.9074;
  - real3 8371: 0.9929 to 0.9951;
  - ndb d94268aa8a: 0.8909 to 0.9636;
  - 0354a8143c: 0.9455 to 1.0;
  - 3cb3ce78a0: 0.9688 to 1.0.
  Everything else is 0, the probes included. real3 4253, a mover in the fs115 pre-check, doesn't move on fs122.
- **Narrow x896/x897 and x898/x899:**
  - the same five up, plus real2 7046 (0.9087 to 0.913);
  - its three existing overflowing containers are each reported once more (bcov 219 to 222), at the same positions
    and by the same amounts: one more layout pass, not a new overflow.
- **Nothing down. x894/x895 and x898/x899 on r167 are the branch's baselines.** Enterprise §6.6 item 127 records it
  (docx4j-76). The merge is Jason's.

**Word's rounds wordtop1 and wordtop2** (docx4j-76, Word for Mac and Word for Windows, which agree within 0.48pt and
on every narrowed-or-full decision; docx4j fd4306a6a): §8.1's probe.
- Lines spaced 1.15, 1.5 and 2, the third line's box top placed 0.5pt above and 0.5, 1, 2 and 3pt below the foot:
  - of a band (wrap both sides; docx4j writes an anchored band, fz355 to fz369);
  - of a float (wrapText left; docx4j writes `fo:float`, fz370 to fz384).
- At every multiple and both feet, 0.5pt above is narrowed, and 0.5 to 3pt below is full width. **Word tests the line
  box's top, which is the change as built.**
- Set A (fz340 to fz354) missed the boundary: Word placed its picture 40pt above its paragraph for a −20pt offset.
  That's a side finding, unmeasured, not this CR's.

### 9.2 The merge, 2026-12-16

- Merged to `2.12-docx4j.5` at 8f210c6cf (a merge commit) on Jason's word here ("merging CR-104"), onto `.5` holding
  `fop/CR-103` phase 2 since f6f72e5cd. The conflicts were the change notice of `LineLayoutManager` (both CRs'
  sentences kept), the README's rows and the `.5` note's entries (both kept, CR-103's then CR-104's); no code
  conflicted.
- The merged head on r7910: CI's command 4618 tests, 0 failures, checkstyle 0, spotbugs 0 (CR-103's 4611 and this
  CR's 7).
- **Combined drop r168** (core sha256 693a8456...; events and util r166's). Against r166's core only
  `PageBreakingAlgorithm` and `LineLayoutManager` differ.
- **Pre-check,** fs115 on r166 against r168, the four corpora: in both forms exactly this CR's fs115 movers (real2 2189,
  real3 8371, real3 4253) and 11875 by its time.
- **docx4j-76's gate on r168:**
  - control x900/x901 (fs122 against x888/x889 on r166): up only, 2189, 8371, d94268aa8a, 0354a8143c and 3cb3ce78a0;
    nothing else changed; events equal.
  - candidate x902/x903 (fs123 against x890/x891): the same five. `fop/CR-103`'s movers are unmoved; events equal.
- So the merged head is `fop/CR-103`'s gate plus this CR's, nothing between them. **x900 to x903 on r168 are the
  fork's baselines.**
- The worktree `../fop-cr104-wt` is removed; the branch is kept, local.
