# CR-100: a paragraph-placed box kept on its page, as Word keeps it (CR-096 phase 1)

- **Status:** MERGED to `2.12-docx4j.5` at ea5e8a1eb on 2026-12-15 (a merge commit, after `fop/CR-099`'s), on Jason's
  word here ("do the merges"). Unreleased. Written 2026-12-15 by the fork session under Jason's standing order of that
  day ("ok push .5 now then let CR-099 run through its review and build, with phase 1 after it. don't stop to ask me
  anything unless absolutely necessary"). The marker and its values were agreed with docx4j-76 the same day. Built the
  same day on branch `CR-100-keep-on-page`, stacked on `fop/CR-099`'s; drop r157. docx4j-76's gates are in §6.
- **Serves:** `fop/CR-096` phase 1 (§4.2, §5), with Word's rounds floats0, floats1 (CR-096 §12) and phase1 (§15),
  and docx4j's trial (§14). The bench's 49fe5bd42a, 63db0bebfc and 854e54d0d4 (up to 124 points, CR-096 §5). Enterprise
  CR-001 §6.6 items 8 and 123's float cases.
- **Capability:** `obstacle-keep-on-page`, the 54th. docx4j writes the marker only where the capability is.
- **Upstream:** none. The fork's obstacles (`fop/CR-024`) are its own.
- **Registry:** `fop/CR-100`, done.

Built on `fop/CR-099`'s branch: phase 1 adds body obstacles (docx4j's `wideBoxAsObstacle`), and CR-099 is their cost's
bound (CR-096 §5's precondition). Code is cited at CR-099's head on `CR-099-reread-on-demand`. Paths are under
`fop-core/src/main/java/org/apache/fop/`.

## 1. What Word does (CR-096 §12, §14, §15)

A wrapped box placed from its paragraph (`w:positionV relativeFrom="paragraph"`), not from the page:
1. **Mode 15:** where its foot would pass the body's foot, it is moved up to end on the foot. Each box on its own,
   whether it crosses the foot, crosses the paper or lies wholly past it (fz144, fz06 to fz08, fz72); boxes that fit
   stay, overlapped if a moved one comes over them (fz141). The anchor stays on its page (fz141 to fz152, fz68,
   fz82 to fz85, fz88, fz89) unless its own line falls in the moved band, when the paragraph and its box go to the
   next page together (fz09, fz69, fz80, fz81).
2. **Modes 12 and 14:** only a box past the paper's edge is moved, to end at the paper's foot (fz165, fz166, fz171,
   fz172, fz72). One past the body's foot but short of the paper stays where it is, drawn across the foot, the lines
   stopping above its top (fz162 to fz164, fz168 to fz170, fz11); one wholly between the foot and the paper is
   ignored, the lines running to the foot (fz167, fz173).
3. **A moved band is the page's foot for a table** after it: the table goes whole to the next page, or the rows that
   fit stay above the band and the rest go over; beside a narrow band the rows are beside it (fz159 to fz161).
4. **A box anchored in a paragraph that moves** (keepLines, keepNext, widows) goes with it and is placed from it on
   the page it lands on, not moved up on the page it left (fz178, fz179).
5. **Not moved:** page-placed boxes (fz174), unwrapped boxes, tables and frames (fz10, fz12, fz86, fz87).

## 2. What the fork does on r153

`PageBreakingAlgorithm.armObstacleHeldBy` places a paragraph-anchored band from its holder (CR-050's measure from the
paragraph's top, its clamp, CR-050 §16's overlap shift) and then:
- returns, leaving the band unarmed, where its top is at or past the body's foot (`bandTop >= pageTopInList +
  pageHeight`): the box is drawn where it lands, past the body or the paper (fz07, 854e54d0d4);
- for the page's first obstacle only (`first`), where the band would cross the foot and the box's offset plus its
  band fits a page, defers the obstacle: the page breaks before the holder and both go to the next page
  (`deferredObstacle`, a single field). Word does that only where the anchor's own line falls in the band; elsewhere
  it keeps the anchor and moves the box (fz147, fz150 to fz152, fz159 to fz161, fz143), or, in modes 12 and 14,
  keeps both (fz162, fz168);
- where the offset plus the band is a page or more, arms the band in place across the foot (fz04, fz05, fz70, fz71);
- a second box crossing the foot is never deferred and is drawn across it.

Through docx4j with its switch on, r153 has 1947 of Word's 2531 reader lines in round phase1 (CR-096 §15).

## 3. The change

### 3.1 The marker

`docx4j:keep-on-page` on an absolute `fo:block-container` with `fox:wrap` (`WordLayoutElementMapping.KEEP_ON_PAGE`),
read with the drawing's other marks (`BlockContainerLayoutManager.markWordBand`) onto the `Obstacle`:
- `body`: Word's mode 15 rule (§1.1);
- `paper`: modes 12 and 14 (§1.2);
- anything else, or none: today's behaviour, with a warning for a value not known.
Only on a paragraph-relative obstacle (`absolute-position="absolute"`); on a fixed one it is ignored. docx4j writes it
on paragraph-placed, wrapped pictures and shapes, `body` or `paper` by the document's compatibility mode.

### 3.2 The rule

In `armObstacleHeldBy`, once the band is placed (after the clamp and the overlap shift), for a marked obstacle:
- **The foot:** `body`, the body's foot on this page (`pageTopInList + pageHeight`); `paper`, the paper's foot in the
  same coordinates, from the page viewport's height and the column's top on the page
  (`PageSequenceLayoutManager.columnGeometryInPage`).
- **The move:** where the band's foot passes that foot, the band is shifted up to end on it. For `paper`, a band
  whose top is at or past the body's foot and that isn't moved is left unarmed, as today (§1.2's "ignored").
- **The holder's line:** where the band, as placed or moved, clears the column and the holder's first line would
  reach its top (the holder's box plus the next content box's width), the obstacle is deferred with its paragraph,
  as today (the box placed from the holder again on the next page, and the rule taken again there). Elsewhere it is
  never deferred: armed where it is placed or moved, for every box of the paragraph, not the first only.
- The settled drawing (CR-050's `settleWordBand`) records the moved place, so the box is drawn there.

### 3.3 What follows a moved band

A band at the body's foot that clears the column ends the page for whatever reaches it: CR-024's start edge before
the first line or row crossing its top, the clearance to its foot, which is the page's. Tables are stepped by rows,
so the rows that fit stay. To check on the probes (fz159 to fz161; docx4j-76 reports r147's tables ignoring body
obstacles, rq12 to rq15, and 49fe5bd42a's page 3); fixed here if they don't.

### 3.4 A paragraph that moves

The holder's placement first, the move on the page the holder lands on (§1.4): a paragraph that breaks before its
holder (a keep, widows) reads the holder again after the edge, and `deferUnreadAnchoredBands` puts off an obstacle whose
holder isn't on the page. To check with the marker on fz178 and fz179, which r153 lays as Word without it.

## 4. Tests and the gate

- **Tests** (`KeepOnPageTestCase`, both modes where the mode applies): §1's shapes in plain XSL: one box past the foot,
  crossing the paper, wholly past; several boxes (stacked, side by side, four); the anchor's line in the moved band;
  `paper` short of the paper, past it, between; a table after a moved band (whole, rows, beside a narrow band); a
  kept paragraph holding its box; no marker, no change.
- **Round phase1 through docx4j** (docx4j-76's FOs with `wideBoxAsObstacle` and the marker) against Word's
  readings, `cmpround.py`; and floats0's and floats1's probes of §14.
- **CI** on r7910, a drop, fs9 against CR-099's drop (no FO carries the marker: the same).
- **docx4j-76's gate:** the control (no marker: 0 movers), then the candidate with docx4j writing the marker and its
  switch on, each mover read; the bench documents.

## 5. Size

2 to 4 days (CR-096 §5), more if §3.3's tables need work.

## 6. As built, 2026-12-15

On branch `CR-100-keep-on-page`, stacked on `CR-099-reread-on-demand` (rebased on its head 703fc1d8b, drop r156), in the
worktree `../fop-cr100-wt`.

**The code:**
- `WordLayoutElementMapping.KEEP_ON_PAGE`; `Obstacle.setKeepOnPage`, `getKeepOnPage` (none for a page-relative
  obstacle or one not marked `anchored-band`), read in `BlockContainerLayoutManager.markWordBand`, an unknown value
  warned of and ignored.
- `PageBreakingAlgorithm.armObstacleHeldBy`, after the clamp and the overlap shift:
  - the move (§3.2) to the body's foot, or the paper's (`paperFootInBody`, the viewport's height less the column's
    top), the settled drawing's place moved with it;
  - the deferral with the paragraph, for a marked drawing, only where the band at the foot clears the column and the
    holder's first line (the holder plus the next content box) reaches into it; the deferral's figures stay the band
    as placed;
  - a marked drawing in a paragraph that keeps its lines together is taken as unmarked (`holderKeptTogether`): Word
    sends the paragraph and its drawing over together (fz178, fz179; the move had narrowed the lines above the
    paragraph on the page it left);
  - a lone marked band that clears the column at the foot, lying ahead of its holder, with a legal break after the
    holder's first line above it (`legalBreakAfterHolderWithin`): no edge; the page's breaks after the holder whose
    content crosses its top are too long (`computeDifference`, `keptFootPageStart`), so the page ends above it and a
    table's rows that fit stay (fz160, where the edge, which can't be taken inside a table, had let the rows run
    over the band); the band goes into the page's set as well, for a list read again on the page after another
    drawing's edge (fz146).
- `Docx4jFop.OBSTACLE_KEEP_ON_PAGE`, the 54th capability.

**Measured** (docx4j-76's FOs with its switch `wideBoxAsObstacle`, the marker added by each probe's mode, through
docx4j's managers with RenderFo on r154, and again on r156 with the same counts;
`~/fop-session-tools/2026-12-15-cr100/`, `cmpround.py`, `runall.sh`,
`runtrial.sh`):
- Round phase1 against Word: 1947 to 2266 of 2531 reader lines. At Word's now: fz143, fz145 to fz147, fz150, fz151,
  fz159 to fz162, fz165, fz166, fz168, fz171, fz172, fz178 and fz179 as before. Left: P2's spacing (fz149, fz152,
  fz154, fz155, fz157, fz158: docx4j's, fixed at fbbb4be81; with its form 255 of 255), P5's kept paragraph beside a
  page-placed band (fz174 to fz177) and P6's notes (fz182 to fz185), fop/CR-098's open limits.
- The §14 trial's probes against Word for Windows: 1106 to 1327 of 1349; fz04, fz06, fz08, fz68, fz70 to fz72, fz82
  to fz85, fz88 and fz89 to Word's line for line; none worse.
- `KeepOnPageTestCase`: nine shapes, both modes where the mode applies; six fail without the change, the other three
  pin what it keeps (no move where the anchor's line falls in the band, nothing between the feet, a kept paragraph).

**Drop r157** (7ac7c3a1e, the code the same as fe05e8532 after the rebase on CR-099's gate record;
`~/fop-renderers/r157-CR-100-7ac7c3a1e/`, core sha256 7e20ffb9...; events and util r153's; r7910 `~/cp/r157/`): CI's
command 4535 tests, 0 failures, checkstyle 0, spotbugs 0 (r7910). fs9 on r7910 against r156 (04:47 to 05:01 UTC):
all 556 the same but 5361's and 11875's dates; no corpus FO carries the marker.

**Next:** docx4j-76's gate: the control against x822/x823 on r156 (no marker), then docx4j writing the marker with
`wideBoxAsObstacle` (CR-096 phase 1's docx4j side, Jason's word in docx4j-76's session), the bench's 49fe5bd42a,
63db0bebfc and 854e54d0d4 among the movers to read.

**Merged** to `2.12-docx4j.5` at ea5e8a1eb on 2026-12-15 (a merge commit, after `fop/CR-099`'s at becbdd9e5), on
Jason's word here ("do the merges"), before the gate's result. The CR doc's add/add conflict was taken from the
branch: `.5`'s 0a7220649 is the branch's 27aeae5d7, built on since. The merged head: CI's command on r7910 4535 tests,
0 failures, checkstyle 0, spotbugs 0; its core jar equal to r157's in all 2849 entries, so the gate on r157 is the
merged head's. The worktree `../fop-cr100-wt` is removed; the branch is kept, local.

**The gate, 2026-12-15:**
- **The control: PASS.** x824/x825 (fs112 with r157's core, its sha256 checked) against x822/x823 (fs112 on r156),
  docx4j-76 on r7910 from 08:46:49 UTC: 0 changed in every set (real, real2, real3, real-c2, the probes, ndb n and o,
  cn, balloons, docx4j CR-100's probes), events equal in both halves, no timeouts. With the merged head's core equal
  to r157's, the merged `.5` is clean against x822/x823. **x824/x825 on r157 are the fork's baselines**, and the
  candidate's.
- **The candidate: PASS on its second round.** docx4j's side of phase 1 (the marker by mode under
  `obstacle-keep-on-page`, `wideBoxAsObstacle` on where the capability is, P2's fix in the trial's wide text-box
  branch, the trial's three docx4j items), built in docx4j-76's worktree on Jason's word there.
  - Round 1, x826/x827 (docx4j cdd164c10) against x824/x825: FAIL, nine downs. docx4j marked every paragraph-placed
    band, made narrow square text boxes obstacles and kept wide boxes on the page; each down traced by docx4j-76 to a
    limit of r157's or a knife edge, F1 to F5 below. On Central `.4` the same classes (x828/x829) changed nothing.
  - Round 2, x830/x831 (docx4j 3296c0c7d) against x824/x825: PASS, no down anywhere, events equal. docx4j writes
    `docx4j:keep-on-page` only on a band that clears the column (top and bottom, or square with under 18pt beside it
    on both sides); a wide text box is the marked obstacle only where it is its paragraph's one positioned box; a box
    with room beside it is written as before 17.3.9 unless
    `docx4j.convert.out.fo.floats.narrowBoxAsObstacle=true`, which gives round 1's FOs. Up: ndb 2b479f55f8 (0.9457
    to 0.9894) and 63db0bebfc (0.9476 to 0.9714, Word's 7 pages, both sets); real2 10747 to Word's 2 pages from 3;
    dy only, 13232 and 854e54d0d4. Round phase1 2308 of 2531 (2208 without docx4j's change, 2348 with the narrow
    property); the trial probes 1278 of 1349.
  - **x830/x831 on r157 are the fork's baselines.** docx4j's five commits are unpushed, on Jason's word there.
- **The renderer's limits round 1 found** (docx4j-76's reading; FOs, cuts and Word's numbers in
  `~/claude-scratch-archive/docx4j/cr096-phase1-build-20261215/fork/README.txt`). docx4j's default form reaches none
  of them now; each is what keeps it from marking a box with room beside it:
  - **F1:** a narrow moved band whose anchor's own line lies in it: Word takes the paragraph and box to the next page,
    r157 moves the box up and keeps the anchor beside it (float-foot-crossing cases 4 and 6; 11741 the knife edge).
    The deferral of §3.2 is only where the band clears the column.
  - **F2:** a band armed where its holder first lay, the holder then ending a page or a line away, nothing wrapping
    where the box is drawn (561, 7923, 559dcf675c, 2823). Not CR-100's alone: 561 does it with no marker and with no
    `anchored-band`.
  - **F3:** an empty holder's line set in the gap between side-by-side bands, its paragraph's unwrapped boxes going
    with it (11783 drawn 581pt right; 6614).
  - **F4:** lines laid over an empty paragraph's four stacked bands (49fe5bd42a, 3 pages for Word's 5).
  - **F5:** not established: 5123's VML box moved up 2.56pt to r157's measured foot, where Word leaves it. Word's foot
    there is lower, or Word doesn't move a VML box; no probe has one.
  - Reproduced here, F1 fixed: §7.

## 7. The gate's limits, 2026-12-15

docx4j-76's round 1 FOs, laid out here through docx4j's managers on r157 (its `RenderFo2` and patch classes;
`~/fop-session-tools/2026-12-15-cr100-f/`, `rf.sh`, `lines.py`, `runset.sh`). All five reproduce as docx4j-76 read
them. F1 is fixed on branch `CR-100-anchor-in-narrow-band`, cut from `2.12-docx4j.5` at 8dca7c17b; F2 to F5 are not.

### 7.1 F1: a narrow band moved up over its paragraph's first line (built)

- **The case:** float-foot-crossing case 4 (`fork/ffc/case4-marked.fo`): a 242pt square picture, both sides, at the top
  of its anchor P178, whose line would be at 576 to 590 on page 7; moved up, the band is 530 to 770. Word sends P178
  and its picture to page 8, P178 beside the picture there. r157 keeps P178 on page 7 beside the moved band (x 323,
  587.2) and opens page 8 with P180. Unmarked, r157 is Word's.
- **The cause:** §3.2's deferral with the paragraph asked that the band clear the column. CR-096 §12's reading of
  floats0 has no such term: "If the moved box then meets its own anchor's line, the anchor takes the next page".
  fz09, fz69, fz80 and fz81 happened to be full width, and no probe had a narrow moved band over its anchor's line.
- **The change** (1ce48185b, `PageBreakingAlgorithm.armObstacleHeldBy`): a kept band at the foot that holds its
  paragraph's first line takes the paragraph on where the band was moved up there, whatever its width, or where it
  clears the column, as before. A band not moved keeps the old rule: a `paper` band short of the paper, or one ending
  on the foot exactly. Word is unmeasured there.
- **Measured:**
  - case 4: P178 opens page 2 of the cut at 85.8 from x 323, P179 at 174.2, P181 from x 72 at 334.0, as Word's (83.1,
    173.8, 355.5 there, their pitch docx4j's);
  - docx4j-76's four sets (round phase1, the trial's probes, their text-box copies, the bench at target mac), with
    its default form and with `narrowBoxAsObstacle=true`: no reading changed (with the property 2348 of 2531, 1327 of
    1349, 1179 of 1179); my own phase1 and trial forms the same (2266, 1327);
  - `KeepOnPageTestCase`: a narrow drawing at its anchor, moved up over its line, goes on with it, both modes (fails
    without the change: the anchor on page 1); a narrow drawing moved up below the anchor's line leaves it;
  - CI's command on r7910 4537 tests, 0 failures, checkstyle 0, spotbugs 0.
- **11741, corrected:** this section first said the fix wouldn't move 11741, its picture's foot being 0.2pt above the
  body's (785.0 against 785.2). That was wrong: it left out the picture's bottom wrap distance, 0.25pt, which puts the
  band's foot 0.05pt past the body's, so r157 moved it up by that and kept the anchor beside it. On r158 the anchor's
  line opens page 32 (82.3), as Word's and x824's do; 56 pages, Word's count (with `narrowBoxAsObstacle=true`,
  `~/fop-session-tools/2026-12-15-cr100-f/f11741/`). docx4j-76's gate found it.
- **Drop r158** (1ce48185b; `~/fop-renderers/r158-CR-100-1ce48185b/`, core sha256 caaeac73...; events and util r153's;
  r7910 `~/cp/r158/`): against r157 only `PageBreakingAlgorithm` and its two inner classes differ. fs9 on r7910 against
  r157 (10:28:33 to 10:40:42 UTC): 554 of 556 the same, 5361's and 11875's times the others.
- **Handed to docx4j-76's gate:** the control, its default form on r158 against x830/x831 (0 movers: it marks only
  bands that clear the column); the candidate, `narrowBoxAsObstacle=true` on r158 against round 1's x826/x827 on
  r157 (float-foot-crossing cases 4 and 6 back at Word's, nothing else moved).
- **GATED PASS** (docx4j-76):
  - the control, x832/x833: docx4j's default form (3296c0c7d, fs114) on r158 against x830/x831, 0 changed in every
    set, events equal;
  - the candidate, x834/x835: fs114 with `narrowBoxAsObstacle=true` on r158 against x826/x827 (fs113 on r157, the
    same FOs). No down. Up: float-foot-crossing 0.981 to 1.0 (Word's again), 11741 0.991 to 0.994 (x824's again),
    561 0.9333 to 0.9578, above the default form's 0.9411 (so the fix reaches F2's 561 too; how is unread). Events:
    real2's bcov 215 to 214, nothing else.
  - With the property on, against docx4j's default form (x830), six documents are still down: 11783 (F3), 7923 and
    559dcf675c (F2), 5123 (F5), 49fe5bd42a (F4), and badc3ff7cc (docx4j's own box size). docx4j keeps the property
    off.
  - **x832/x833 on r158 are the fork's baselines.**
- **Merged** to `2.12-docx4j.5` at a32a51fc8 on 2026-12-15 (a merge commit), on Jason's word here ("merge"). The
  merged head: CI's command on r7910 4537 tests, 0 failures, checkstyle 0, spotbugs 0; its core jar r158's in all 2849
  entries. The worktree `../fop-cr100b-wt` is removed; the branch is kept, local.

### 7.2 F2 to F5 (reproduced, not built)

- **F2, a band armed where its holder first lay:** 561's cut6 on r157 narrows page 1's last lines (548.0 to 734.3,
  ending at x 186 to 239), and page 2 draws the box with the holder's lines over it at full width (127.1 to 313.4);
  cut3, the box on page 1, is right (479.0 to 623.9 ending at x 188 to 236). The mechanism isn't traced yet. The likely
  one: the band armed when the walk first met its holder (near 461) isn't taken back when an earlier box's edge
  (Figure B's) pushes the holder on. docx4j-76 has it with no marker and with no `anchored-band`, so it is `fop/CR-024`'s
  and `fop/CR-050`'s arming, not CR-100's.
- **F3, an empty holder's line set between side-by-side bands:** 11783's x826 FO on r157 draws the two unwrapped
  boxes' text from x 602.7, where Word's is from 22.6.
- **F4, lines over an empty paragraph's stacked bands:** 49fe5bd42a's A.fo on r157 is 3 pages, where Word's is 5.
- **F5:** wants a Word probe of a VML box at the foot (docx4j-76's).
