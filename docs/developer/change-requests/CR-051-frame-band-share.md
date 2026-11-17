# CR-051: a paragraph pushed below an unmarked band keeps only its share of the gap

- **Status:** DRAFTED 2026-11-18, ordered: Jason, "Draft CR-051, build after sb02" (CR-050 §16). Nothing built.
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
