# CR-087: In static content, a block's lines wrap around a positioned container its child holds

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 68aae0674 on 2026-12-14, on Jason's word here ("merge"), after docx4j-76's gate on
  r142 (§5.1: no movers from the renderer). The merged head's unsigned release build has jars equal to r142's, entry for
  entry. Built on branch `CR-087-static-content-wrap`, cut from `2.12-docx4j.4` at 232b3e7f6 (code dd8090d45), drop
  r142.
  - Ordered: by Jason here on 2026-12-13, about 22:05 AEDT, as a standing order: "if the docx4j agent send you a spec
    for \"fs06: a long footer paragraph next to a wrap-around frame should have its first line narrowed, as Word draws
    it.\" please proceed to implement without waiting for any further word from me". docx4j-76 sent the spec at about
    22:25 (docx4j CR-099 §7, phase 6, step 2, at docx4j 0e7e89049).
- **Serves:** docx4j CR-099 phase 6 (text frames in headers and footers), probe fs06; Enterprise CR-001 §6.6 item
  119.
- **Capability:** `static-content-wrap`, the 49th.
- **Upstream:** none. A word processor's frame in a header or footer, laid in the fork's Word mode.
- **Registry:** `fop/CR-087`, done.

## 1. The case

docx4j-76's round frshapes (`word_frame_shapes_probes.py`, Word 365 for Windows; Word for Mac within 0.24pt on fs01 to
fs06). fs06: a footer holds a one-paragraph text frame, `w:framePr w:wrap="around" w:vAnchor="text" w:hAnchor="margin"
w:xAlign="right"`, no `w:w`, no `w:y`, its text "Footer: framed text.", then a plain paragraph long enough for two
lines at full width. A4, 72pt margins, Normal Aptos 12 at 1.16 lines with 8pt after.

**Word:** the frame is as wide as its text, 101.2pt, from 422.09 to the right margin at 523.3, at the top of the next
paragraph. That paragraph's lines are laid in the room beside the frame while they cross it, and full width after: three
lines, 759.10 / 776.16 / 792.96, where the paragraph alone takes two. The footer grows upward. Read here from Word's PDF:
the first line ends after "first" at 418.19, the second after "are" at 383.15, each where the next word would pass the
frame's left edge. So the second line is beside the frame too (§3).

**docx4j** (step 1) writes the frame as an absolutely positioned `fo:block-container` (top the frame's `w:y`, left and
right set, no width; its block `text-align="end"`) in a zero-height `fo:block-container` that is the next paragraph's
`fo:block`'s first child. **The fork** (r141) read `fox:wrap` only in the body's flow (`fop/CR-024`), and a side float
isn't laid out in static content; `fop/CR-048` reads `fox:wrap` in static content only for the body's edge. So the
paragraph ran under the frame: two lines, 775.83 / 792.80, the texts overlapping.

## 2. The change

- **Registration** (`BlockContainerLayoutManager.registerLinesObstacle`): an absolutely positioned container (not
  fixed) in static content, marked `fox:wrap="square"`, whose parent is a block-container (the holder) whose parent is
  an `fo:block`'s manager, is kept on that block's manager for the lines after the holder
  (`BlockLayoutManager.addLinesObstacle`). Its rectangle is the body's (`Obstacle`): its top from the holder's top, its
  left from the reference area's start edge (the holder's start-indent added), its distances and side rule.
- **Its width:** where the container states no width, its extent is its laid-out lines' (`contentExtent`): the least
  start and the greatest end of each line's content as its alignment placed it, from the `LineBreakPosition`s of the
  container's breaker, its block's start-indent added, and the container's border and padding. Word sizes a frame of no
  width to its text. A stated width is used as it is.
- **The lines** (`WordLineLayoutManager`): the block's line manager directly after the holder takes the holder's
  obstacles (`BlockLayoutManager.getLinesObstacles`) as bands, each its top and foot (grown by the distances before and
  after) from where the lines begin, and its intrusions in the lines' column by the side rule
  (`Obstacle.intrusionsIn`: `both` as `largest`, phase A's rule). Word mode's greedy breaker knows each line's top as
  it builds it: the committed lines' boxes and leadings (`wordLine`). A line is beside a band where its text crosses it,
  Word's rule of `fop/CR-024` §11.3, its text taken as the block's line box; its width is the column less the
  intrusions while it is built (`getLineWidth`), and its position carries that width and its start past the start
  intrusion (`makeWordLineBreakPosition`). A paragraph's lines after a forced break go on from where the last ended.
- **Not done:** a band outside the column, or one leaving no room (under 1pt) on the side its rule names, is left
  out: the lines run under it as before, where Word would set them below it. No probe asks for it (docx4j-76). FOP's own
  line breaking (no Word mode) is unchanged. A block without `docx4j:line-box` is unchanged.

The region's measured extent (`fop/CR-018`) is the lines as laid, so the footer grows with them. `fop/CR-048` still
records the container for the body's edge; a frame within the region's text reaches nothing.

## 3. The frame's spacing after

Word's second line is beside the frame too: the frame's own paragraph is Normal, `w:after="160"` (8pt), and Word's
frame holds its paragraph's spacing, so its band is 16.97 + 8 = 24.97pt, and the second line's top (16.97) is in it,
the third's (33.94) not. docx4j's frame block writes no space-after. With `space-after="8pt"`
(`space-after.conditionality="retain"`) added by hand on the frame's block, the fork breaks all three lines as Word
does (§5). The container is absolute, so its height doesn't touch the footer's extent, and the frame's text doesn't
move. Put to docx4j-76: docx4j writes the frame paragraph's spacing on its block.

## 4. Tests

`StaticContentWrapTestCase` (Word mode, Courier 12pt, a 200pt region, the frame's "abcde" 36pt wide, lines of 14pt
with 2.1pt below):
- fs06's shape: the first line 164pt wide, the rest 200pt;
- the frame's block with 8pt after: the first two lines narrowed, the third full;
- a frame at the start side: the line starts at 36pt;
- a stated width (50pt at 150pt): the line 150pt;
- a frame 40pt down: only the lines whose text crosses its band, the third and fourth;
- guards: unmarked, the lines run under it; outside Word mode, nothing changes.

Without the change the first five fail. `Docx4jHooksTestCase`: 49 capabilities.

## 5. Measured

- docx4j-76's FOs of the 14 frshapes probes (docx4j 0e7e89049, vm-common fonts, Aptos as its metric clone Akasia) and
  the 9 marked as docx4j would mark them (fs01 to fs06, fs11, hs01, hs02), through docx4j's FOP path (RenderFo) on
  r141 and an overlay of this change:
  - **fs06 marked:** the frame at 421.88 to 523.30; the first line narrowed, ending after "first" at 416.31 (Word
    418.19); three lines, 758.86 / 775.83 / 792.80 (Word 759.10 / 776.16 / 792.96). The second line runs full width,
    Word's beside the frame (§3).
  - **fs06 with the frame's 8pt after:** the three lines end at 416.31 / 381.07 / 288.29, Word's 418.19 / 383.15 /
    288.19, the same words.
  - **The other 8 marked and all 14 unmarked:** every line as on r141, each probe within 0.25pt of Word's baselines.
- CI's command: 4472 tests, 0 failures (5 skipped), checkstyle 0, spotbugs 0 (22:44 to 22:46, the portfolio's slot).
- Drop r142: `~/fop-renderers/r142-CR-087-dd8090d45/`, core sha256 b529d2ff...; events and util are r141's (r139's).
  Its core jar differs from r141's only in the four changed classes and their inner classes. r7910 has it at
  `~/cp/r142/`.
- The corpus (fs9, 556 documents) on r7910, r142 against r141 (`cmpfs9.py`): 554 the same, the other two 5361 and
  11875, which always differ, being times. No corpus FO holds the shape (docx4j at fs9 marks no frame in static
  content this way), so §6's last limit doesn't arise there.

### 5.1 The gate

docx4j-76, 2026-12-14, on r7910, with docx4j's steps 1 and 2 (VERSION_17_3_9, f3742190a and 8b3b1c884: frames out of
the flow at their `w:y`; the marking on `static-content-wrap` and the frame paragraph's spacing):
- **x758/x759** (class set fs87 on r142) against x756/x757 (fs86 on r141), 49 hooks: events equal; the 368 probes and
  the ndb, commented and CR-100 probe sets unchanged. Three movers, all footer page-number frames: real 4055 0.9891 to
  1.0; 8132 (real2 and real-c2) 0.9801 to 0.9772; real3 1214 0.9675 to 0.9477. docx4j-76's reading: docx4j's step 1
  moved them; on r141 and on `.3` they lay out the same, so none is the renderer's.
- **x760/x761** (fs88, docx4j's step 3, 02f65bad1, on r142) against x758/x759: no scoreboard changed; 1214's page
  numbers at Word's.
- The frshapes and frshapes2 probes (23) with docx4j's marking on r142: every baseline within 0.33pt of Word's; fs06 on
  Word's words.

No movers from the renderer. The merge is Jason's.

## 6. Limits and open

- Lines aren't set below a band that leaves no room beside it, as Word would set them.
- `both` is laid as `largest`: no text on both sides of a frame in a header or footer.
- The band is measured from where the lines after the holder begin, which is the holder's top for docx4j's holder of
  no height; a holder with a height would put the band that much low.
- A container docx4j marks for `fop/CR-048` (a header's or footer's wrapped shape) in this shape now wraps the lines
  after its holder too; the corpus run shows whether any document has it.
