# CR-051: a paragraph pushed below an unmarked band keeps only its share of the gap

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at 32014f31a on 2026-11-18, on Jason's word ("yes"), after
  docx4j-cc's gates on drop r100 (b544, b545; §7). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). Built on branch `CR-051-frame-band-share` (code
  cbd2378ec), in drop r100 with CR-050 §17 (Jason: "Both in one drop, r100").
  - Ordered: Jason, "Draft CR-051, build after sb02" (CR-050 §16).
- **Serves:** Word's rule for a frame's band, measured in round cr050-frame (f02). It is the unmarked counterpart of
  CR-050 §14's share, which marked drawings already have.
- **Capability:** none. It is a change to CR-024's unmarked bands, the fork's own, toward Word. It moves output that
  no consumer opted into, so it is gated as a fix, the control expected to move.
- **Upstream:** none. CR-024's bands are the fork's.
- **Registry:** `fop/CR-051`, to be registered.

## 1. What Word does

docx4j-cc's round cr050-frame (Word 16.0.20326.20318, bridge 958f35f, all silent; FOs in
`~/fop-session-tools/2026-11-18-cr050/docx4j-fos-cr050-frame/`). Five plain 12pt lines from 36, line 5 with 18pt after,
its foot at 96; then a `notBeside` frame 200 by 100 exact; then the anchor paragraph with 24pt before.

| probe | Word | r97 |
|---|---|---|
| f00, no frame | the next paragraph at 120, 96 plus the greater of 18 and 24 | 120 |
| f01, the frame relative to the text, y 0 | the frame 114 to 214; the paragraph at 220, its foot plus 6 | docx4j's: the frame laid in the flow without its height |
| **f02, the frame relative to the page, y 100** | **the frame 100 to 200; the paragraph at 206, its foot plus 6** | the frame 100 to 200; the paragraph at **224**, its foot plus 24 |

- In f02 Word reckons the share against line 5's 18 after, through the frame's own paragraph between, whose spacing is
  0. A paragraph pushed below a frame's band keeps its share of the gap, max(0, before less the space-after before it),
  as below a drawing's (CR-050 §14, cr050-share p04).
- f01 is docx4j's to read: `WordLayoutFixups.floatFrame` leaves a text-anchored `notBeside` frame in the flow, without
  its height or width (docx4j-cc's, 2026-11-18).

## 2. What the fork does

A page-anchored frame reaches the fork as CR-024's obstacle: a fixed container with `fox:wrap="top-and-bottom"`, no
marker (`positionFrame`). Once docx4j's writer change is in (a6b9845cf), frames are the only unmarked top-and-bottom
bands in the body, beside CR-048's header and footer bands. docx4j versions that don't write the marker leave every
band unmarked.

At a band's clearing start edge mid-page, the block after the edge keeps the space-before the list before resolved
(CR-020's float restart), the whole gap. So f02's paragraph lies at the foot plus 24.

## 3. The design

- CR-050 §14 built it for marked bands: `PageBreakingAlgorithm.keptSpaceOfBlockBeforeEdge`, read where
  `PageBreaker.startObstacle` takes a clearing start edge mid-page, shortens the clearance by the part of the kept space
  that is the space-after before the block.
- This CR lifts the marker condition for that part alone: any top-and-bottom band's start edge, frames included.
- The origin's share (`paragraphAboveHolder`) stays for marked drawings. A frame's place is docx4j's, page-relative
  or in the flow.
- The edge at a page's top is unchanged, since nothing precedes it there (CR-050 §13, s01 to s03).

## 4. Tests and gates

- **Tests:** f02's shape, unmarked, in both modes; a side float's edge (CR-020), which this doesn't touch; CR-024's
  frame tests (5218, 6603's shapes) as they are, or updated where Word's share applies to them.
- **Corpus:** r98 against r97 on the 556 documents. Movers are expected where a frame's band pushes a paragraph whose
  space-before exceeds the space-after before it. Each mover is read against Word's PDF.
- **docx4j-cc's gate:** a control whose movers are only frames, toward Word.

## 5. Size

Half a day: the condition, the tests, CI, the corpus read and the hand-off.

## 6. Not measured

- A frame relative to its paragraph laid as a band. docx4j writes those in the flow (f01).
- An unmarked band in a docx4j version without the marker, on a drawing: the share is CR-050 §14's measurement, which
  this extends.

## 7. As built (2026-11-18)

Branch `CR-051-frame-band-share`, cut from `2.12-docx4j.2` at 63ea88daf; code cbd2378ec.

**The change:** `PageBreakingAlgorithm.keptSpaceOfBlockBeforeEdge` now acts at any obstacle's start edge mid-page,
marked or not.
- The space laid below the band before the pushed paragraph's text is read as the space the first block read again
  keeps, as the list before resolved it, plus the glue after that block's first box up to the text.
- In f02 the edge lies after line 5, and the first block read again is the frame's own paragraph, of no height. The
  pushed paragraph's 24 is an element after it, not a kept space; the first version read only the pushed block's kept
  space, which wasn't resolved there, and moved nothing.
- The share, max(0, its space-before less the space-after of the block before the edge), is kept. The clearance gives
  the rest back.

**Measured:**
- Word's f02 at Word's 206.
- Every probe of the earlier rounds unchanged, the marked share's p04 and m02 included.
- Test `frameBandPushedParagraphKeepsItsShare`, both modes; it fails with the share kept to marked bands.

**Drop r100** (38d6a68e0, with CR-050 §17; `~/fop-renderers/r100-CR-051-38d6a68e0/`, core sha256 6cd1cc9d...):
- CI's command: 4275 tests, 0 failures; checkstyle 0; spotbugs 0.
- The corpus against r93: all 556 the same (`corpus/cmp100.py`). b485's FOs hold no frame band that pushes a paragraph
  whose space-before exceeds the space-after before it.
- On the jar: f02 at Word's place; every other probe of Word's rounds as on r99.
- Handed to docx4j-cc for the gate with CR-050 §17.

**The gates on r100: PASS** (docx4j-cc):
- Control b544 (b531's docx4j classes, no marker, on r100) against b539: 0 movers, every event count equal.
- Candidate b545 (docx4j 40eaeeee0) against b543, the same writer on r99: 0 movers, events equal. Against b544, the same
  four movers toward Word as before.
- No corpus frame's band pushes a paragraph whose space-before exceeds the space-after above it, so CR-051 moves
  nothing in the corpus.
- **f01, docx4j's:** docx4j 40eaeeee0 now writes a text-anchored `notBeside` frame as an in-flow block-container of its
  width, and of its height where exact. With r100 all three frame probes match Word: f00's anchor at 121.4 (Word's
  121.8), f01's at 221.4 (221.9), f02's at 207.4 (207.7).
- **b544 and b545 on r100 are the baselines.** Merged at 32014f31a on Jason's word ("yes").
