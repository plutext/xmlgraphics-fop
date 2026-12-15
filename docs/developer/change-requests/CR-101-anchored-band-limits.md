# CR-101: the anchored band's limits found by CR-096 phase 1's gate (F2 to F5)

- **Status:** IN PROGRESS, not built. Ordered 2026-12-15 by Jason here: "now fix F2 to F5", after `fop/CR-100` §7's F1
  merged. On branch `CR-101-anchored-band-limits`, cut from `2.12-docx4j.5` at a0bbae997.
- **Serves:** docx4j's marking of a paragraph-placed box with room for text beside it
  (`docx4j.convert.out.fo.floats.narrowBoxAsObstacle`, off by default since docx4j 3296c0c7d), which these limits
  hold back: round 1 of CR-100's gate (x826) lost nine documents, and with F1 fixed six are still down against
  docx4j's default form (CR-100 §6, §7). Enterprise CR-001 §6.6 items 8 and 10, the paragraph-anchored cases; item
  126 is checked against F2.
- **Capability:** none. Each fault is the fork's own, in its obstacles (`fop/CR-024`, `fop/CR-050`, `fop/CR-100`).
- **Upstream:** none. Apache FOP has no obstacles.
- **Registry:** `fop/CR-101`, in_progress.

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

To come.
