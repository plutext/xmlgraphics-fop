# CR-092: A page's foot measured with the lines' exact heights

- **Status:** PROPOSED, DEFERRED: nothing is built. Jason, in docx4j-76's session, 2026-12-14: "write that up as a CR
  for the fork, but we won't implement it yet". Drafted by docx4j-76 from its round `footladder`; filed here, the
  design sketch (§4) not decided.
- **Serves:** docx4j's Word-layout fidelity (ndb bench redline a1899173ff, page 6); docx4j-76's round `footladder`;
  Enterprise CR-001 §6.6 item 122.
- **Capability (when built):** proposed `exact-line-heights`. No FO carries the attribute today, so nothing would move
  until docx4j writes it.
- **Upstream:** none. Word's arithmetic in the fork's Word mode.
- **Registry:** `fop/CR-092`, proposed, deferred.

## 1. The case

ndb bench redline a1899173ff, page 6 (reference: the bench's Word for Mac PDF). Body foot 771.0 (page 841.9, bottom
margin 70.9); the header and the footer are one line each, well clear of it. The last paragraph is two lines of Arial 11
at `w:line` 288, 12pt after, widow control, so it goes or stays whole.

- docx4j + fork r147: last baseline 768.667, descent 2.331, so the line's foot is 770.998. It fits by 0.002pt and is
  set.
- Word carries the paragraph to page 7 (baselines 81.12 and 96.48).
- From the table above it to that line, the millipoint heights sum 0.0048pt less than the exact ones. Most of the loss
  is 14 Normal lines, each 13.650299pt exactly, laid at 13.650. So the exact foot is about 0.003pt past the margin.

## 2. The measurements (round `footladder`, 14 probes, Word for Mac 16.115.3 and Word 365 for Windows)

Generator `docx4j-layout-fidelity/tools/word_page_foot_ladder_probes.py` (docx4j 8e30f7b4b, in a worktree, not yet
merged); readings
`~/claude-scratch-archive/docx4j/footknife-20261214/mac-footladder.txt`. Each probe steps the last line's foot (d = foot
minus the body's foot, computed from the exact heights) across the bottom margin.

| Ladder | Word for Mac |
|---|---|
| Coarse, one twip a step (4 files) | set to d −0.0011 / −0.0224 / −0.0016 / −0.0014; carried from +0.0489 / +0.0276 / +0.0484 / +0.0486 |
| Test line at an exact or at-least height (2 files) | set at +0.0000, carried at +0.0500 |
| Fine, d in (0, +0.05], by filler lines whose heights aren't whole twips (4 files) | carried at every step; least d +0.0001, +0.0006, +0.0010, +0.0040 |
| Fine, d in (−0.05, 0] (4 files) | set at every step to −0.0005, except one step carried at −0.0002 after three Normal lines |

Word adds line heights unrounded (no twip, device dot or millipoint), and its edge is zero to within about 0.0005pt.
(Arial 11 single is 12.648926pt; Normal's Arial 11 at `w:line` 259, 13.650299pt.)

docx4j + r147 on the same probes: identical on the coarse ladders. fk13 (Normal's lines, the bench page's arithmetic) is
set at all 27 steps from d +0.0001 to +0.0079, where Word carries. fk08 and fk12 are carried at −0.0005, −0.0019 and
−0.0015, where Word sets (Arial 11 single laid at 12.649, rounded up).

## 3. Why docx4j can't settle it

docx4j states each line's height in the FO to the millipoint, and the renderer adds whole millipoints. Each line is up
to
0.0005pt out, and a page of them can be several thousandths. No rule on docx4j's side can carry the remainder from one
line to the next.

## 4. A design sketch (not decided)

- docx4j writes a line's exact height alongside the millipoint one (for example `docx4j:exact-line-height`, in points to
  six places, or a per-block exact line pitch), only under the Word-layout fixups.
- In Word mode the renderer keeps a running exact sum of the stacked heights, a double, beside its millipoint one in the
  page breaker's fit test. The page-foot test (`fits`) compares the exact sum with the body's extent; placement stays in
  millipoints. Alternatively it carries each line's sub-millipoint remainder forward and adds a millipoint when it
  accumulates.
- Tolerance: Word's edge is zero to about 0.0005pt (one probe step carried at −0.0002), so compare at a tolerance of
  zero, and probe tighter if the Windows readings disagree.
- Without the attribute, nothing changes.

## 5. Open before building

- Word for Windows (2026-12-14, docx4j-76): on the FX DocuPrint C2255 (300 dpi) Word decides every one of the 343 steps
  in all 14 probes as Word for Mac does, at the same edges (coarse -0.0011 set and +0.0489 carried; exact and at-least
  heights set at +0.0000; fk14 set at -0.0005 and carried at -0.0002). So the printer's line-pitch stretch doesn't move
  the edge: Word sums unrounded heights before any device grid. Readings
  `~/claude-scratch-archive/docx4j/footknife-20261214/c2255-footladder.txt`. On Microsoft Print to PDF (600 dpi, the
  same day) Word decides all 343 steps as Word for Mac does, at the same edges (readings `ptopdf-footladder.txt`, the
  same folder). So the edge is at zero on the 300 dpi printer, the 600 dpi one and the Mac alike, with no device grid
  in it.
- Frequency: a page's foot falls within a few thousandths of its margin about once in a thousand pages or two. The value
  is low, hence deferred.
- docx4j side (when ordered): write the exact height; FopCapabilities entry; test on the fk probes.

## 6. Related

- `fop/CR-090` (`exact-advances`) is the same kind of fix across a line: a justified line's compression cap decided on
  the font's exact advances, where docx4j's millipoint widths erred either way. That one decides at about half a
  millipoint (docx4j-76's justcap); this one's edge is zero to about 0.0005pt by the Mac readings. If both are built,
  the
  exact quantities come from docx4j on two hooks, a font's advances and a line's height.
