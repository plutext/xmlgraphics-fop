# CR-072: A float's anchor takes the edge right before its own block

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 99b5de342 on 2026-12-08, on Jason's word ("yes"), after docx4j-76's gate on drop
  r115 (x630 on r7910, §7). Built on branch `CR-072-float-anchor-edge`, cut from `2.12-docx4j.4` at 8c1fa9b1c (code
  cd27fb2a4).
  - Ordered: by Jason here on 2026-12-08, "fix the disappearing floating tables once the probe result is to hand",
    after docx4j-76's triage report and the fork's reading (Enterprise §6.6 item 105). Word's round float-empty-anchor
    (§2) came in the same evening.
- **Serves:** Enterprise CR-001 §6.6 item 105: a side float, or what is kept to it, left undrawn where its table
  crosses the page's foot (ndb be1fd554f4's "History of changes", never drawn).
- **Capability:** none. A fix of the fork's own float rules (fop/CR-023, CR-033, CR-034); docx4j writes nothing new.
- **Upstream:** none; the rules it corrects are the fork's.
- **Registry:** `fop/CR-072`, done.

## 1. The failure

docx4j-76's ndb1 triage (rank 16, cause E), 2026-12-08: in be1fd554f4 the last table, a text-anchored floating table
(`w:tblpPr` tblpY 396) anchored in the document's last paragraph, an empty Heading 1, after a heading that keeps with
next, is drawn on no page. Word draws it on p8. FOP logs one region-body overflow.

Read in the fork with plain XSL (§3), in FOP's layout and Word mode alike, four shapes lose content:

- **A.** A float that fits an empty page but not below its anchor, behind a keep-with-next from the block before: 3
  pages, the float in no content stream, page 2 logged as exceeding its viewport by 360.001pt. A table and a
  fixed-height box alike. With no keep, it moves whole and is drawn.
- **B.** An anchor paragraph that holds nothing but the float, with a block after it: the table is split and its parts
  after the first are never placed, with no event. 11 rows: row 11 lost. 30 rows: 9 lost.
- **C.** The same anchor, nothing after it, a table taller than the page: not split, the rows past the foot drawn
  below the page's edge.
- **D.** A heading kept with the anchor's paragraph, mid-page, where the table splits: the heading is never drawn.
  be1fd554f4 shows it as soon as its table can split (§6).

## 2. Word's rule

docx4j-76's round float-empty-anchor (gold-w2-probes-r2, Word 16.0.20326.20318 on the C2255, A4, 1in margins;
docx4j 9d7f4b157): 35 exact 14pt lines, then a full-width table of exact 16pt rows at tblpY 0, anchored 504pt down
the body, mode 15. y is the baseline from the top.

- **last** (15 rows, the anchor last): rows 1 to 12 on p1 (y 586.01 to 761.98), rows 13 to 15 on p2 (81.86 to
  113.78), the anchor paragraph at 131.81, the line after the last row.
- **next** (15 rows, six paragraphs after): the same split; the anchor at 131.81 on p2, what follows after it (145.49
  to 392.76).
- **kept** (a keepNext heading before the table): the heading stays on p1 (587.45), the table below it, rows 1 to 11
  (599.93 to 760.06); rows 12 to 15 on p2 (81.86 to 129.89), the anchor at 147.89.
- **tall** (60 rows): rows 1 to 12 on p1, 13 to 55 on p2, 56 to 60 on p3, the anchor at 163.73 on p3.

Word splits the text-anchored table at the page's foot in every shape. Nothing moves to the next page, nothing is
dropped, nothing goes past the edge. The anchor paragraph and everything after it come after the table's last part,
and a keepNext heading before it stays above the table's first part.

The round's anchors carry the harness's label ("P37"), so they are not empty. The bare anchors, a `w:p` with no runs
(float-bare-anchor-*, docx4j 88ed96a2f, Word's round gold-w3 the same evening), lay out exactly as the labelled ones
to the hundredth of a point, the empty anchor keeping the line at about 131.8 that "P37" had. docx4j gives an empty
paragraph a line of its own, so through docx4j the labelled and bare probes lay out alike too (§5).

## 3. The cause

`PageBreakingAlgorithm`, the fork's float rules:

- **The split's restart** (fop/CR-034). After the table's first part, the anchor's block is read again from its start
  (`splitRestartLM`). That block was found through the first box with content after the anchor box. An anchor
  paragraph that holds nothing but the float has none of its own, so with a block after it (B) that block was read
  again: the anchor box was never met again and the table's remaining range never placed. With nothing after it (A, C)
  there was no split.
- **The split's edge** (fop/CR-034). The edge was the last legal break before the anchor. Content between that break
  and the anchor's block, a heading kept with it (D), was neither this page's content nor in the block read again.
- **The move** (fop/CR-023, armed for every side float by fop/CR-033). A float that cannot split and does not fit
  below its anchor moves to the next page with it. The refusal relies on restarting from the last too-short break
  before the anchor. Behind a keep there is none after the page's start, so the restart came back to the same page
  each time (traced: the refusal at the page's start node, line 0 to 5) and the float's edge was never taken (A).

## 4. The change

- **The anchor's block** (`anchorFlowChild`): the flow's child the anchor box's own position lies in, and only failing
  that the first content box's after it. `splitRestartLM` reads it again from there, so an anchor paragraph that holds
  only the float is split like any other (B, C).
- **The edge before the anchor's block** (`noteAnchorBlockEdge`, at the anchor box). Where the anchor opens its block
  and another block's content lies before it in the list, the edge is the first glue or penalty after that content,
  whatever its penalty, with the totals there. The split edge takes it where it lies after the last legal break.
  What is kept to the anchor (a heading) is then this page's content, above the table's first part, as Word keeps it
  (D, and A where the table can split).
- **The move behind a keep** (`createForcedNodes`). Where the refusal makes no split edge and no too-short break lies
  after the page's start, the node at that edge is the restart's last too-short break
  (`BreakingAlgorithm.setLastTooShort`, new and protected). The keep gives way, the page ends before the anchor's
  block, and the float moves with its anchor (A, a float that cannot split).
- Unchanged: an anchor inside its paragraph's content (the edge stays the last legal break), two floats on one
  anchor, an anchor in a table.

Files: `PageBreakingAlgorithm.java`, `BreakingAlgorithm.java`.

## 5. Tests and measurements

`FloatAnchorEdgeTestCase` (FOP's layout and Word mode, each page's words). All six fail without the change:

- A table behind a keep splits: rows 1 to 10 below the heading, row 11 on the next page. It was drawn on no page.
- A box behind a keep moves: the heading on its page, the box on the next. It was drawn on no page.
- A block after the anchor follows the table's last part: row 11, then "After.". Row 11 was lost.
- 30 rows, no keep: 10, 11, then 9 rows, then "After.". It was 21 of 30.
- 14 rows taller than the page, offset 0: rows 1 to 11, then 12 to 14. They were drawn past the edge.
- A heading kept with the anchor, mid-page: on the page with rows 1 to 10. It was lost.

Word's round through docx4j (`Docx4J.toPDF`; `~/fop-session-tools/2026-12-08-float-loss/probe/`, `rows.py`): r114 and
this change alike match Word in all four shapes, labelled and bare. The rows fall on the same pages, at the same y to
0.6pt, and the anchor comes after the last part. Their anchors have lines of their own, and r114 already split them.

be1fd554f4's last two blocks (`cut1.fo`, local only):

- As docx4j writes it: the heading on p1, the table whole on p2, 8 rows as Word's. It was drawn on no page.
- With `keep-together.within-page="auto"` on the `fo:float`: the heading and 7 rows on p1, the last row on p2. That
  is Word's split; Word fits all 8 on p8 because its table is 7.7pt shorter (§6).

## 6. Not addressed

- **be1fd554f4's table can't split as docx4j writes it.** Its anchor block carries `keep-together.within-page="always"`
  (the heading's keepLines). The property is inherited, so every break in the float's table is infinite (all 37
  penalties), and the table moves whole instead of splitting. Whether Word applies the anchor paragraph's keepLines
  to a table floating from it is unmeasured: in be1fd554f4 Word's table simply fits (this CR first said Word does not,
  an inference, withdrawn on docx4j-76's correction). Its probes float-anchor-keeplines-keeplines and -bare (docx4j
  bec8fda3d) are staged for Word's next round; if Word splits there, docx4j writes
  `keep-together.within-page="auto"` on the `fo:float`. The 5pt offset and 0.3pt a row that make the table 7.7pt
  too tall are docx4j-76's too.
  **Measured since** (Word's round gold-w4 r2, docx4j-76, 2026-12-08): the anchor's keepLines and keepNext do not hold
  a floating table. Word splits it at the foot (rows 1 to 12 on p1, 13 to 15 on p2), the anchor after its last part,
  as with a plain anchor. docx4j now writes `keep-together.within-page` and `.within-column` "auto" on the `fo:float`
  (docx4j d63e58438). Its gate x635 against x634, both on r117, moved nothing but be1fd554f4 (page parity 0.67 to
  0.93): Appendix B's table follows its heading on p8 and splits at the foot. Word's p8 holds it whole, 9 pages to
  Word's 8, the 5pt offset and 0.3pt a row still docx4j-76's.
- **At offset 0 the fit test and the placement disagree by the anchor's space-before.** The test reads the float's top
  from the anchor block's top above its space-before (fop/CR-023's rule for an offset). At offset 0 the float is
  still drawn below the space (fop/CR-033 left that placement as it was). So a float that fits by the test is drawn
  past the body's foot by up to the space-before: 11 rows behind a 24pt space-before end 18pt past it. Found here,
  not in the corpus. Word's probes have no space-before; docx4j-76 offers a variant with one, which would show where
  Word puts a tblpY 0 table against its anchor's space-before.
  **Measured since** (float-anchor-space-before, gold-w4 r2): Word sets a tblpY 0 table at the top of the anchor's
  24pt space-before, right under the line before (12.1pt below it, the step with no space), and the space goes below
  the table, before the anchor's line (42.5pt from the last row to the anchor's baseline, against 18.9pt with no
  space); crossing the foot the same, rows 1 to 12 on p2, 13 to 15 on p3. So the fit test, from the top of the space,
  is Word's reading, and the fork's placement at offset 0, below the space, is what would be wrong. docx4j writes such
  a full-width, zero-offset table in the flow, so its renders match; a float at offset 0 whose anchor has a
  space-before would be drawn that space low. Not met; not fixed.
- **A continuation in plain XSL starts below the body's top by the anchor's space-before** (CR-034 §7's open item):
  24pt in the plain-XSL shapes. Through docx4j the probes' continuations are at Word's y.
- **A float taller than a page that has no break at all** is still cut at the foot (CR-034 §6).
- **Bare anchors in Word itself:** in Word's next round.

## 7. Drop and gate

**Drop r115:** `~/fop-renderers/r115-CR-072-cd27fb2a4/`, core sha256
b130a4c163452ccf2e9518b24553ffcff4f17579f57689c8412d327178071f71; util and events are r114's files, the build's equal to
them entry for entry. Against r114, the core jar differs in `BreakingAlgorithm` and `PageBreakingAlgorithm` and their
inner classes alone. CI's command: 4365 tests, 0 failures; checkstyle 0; spotbugs 0.

**The corpus against r114** (the fork's 556 documents through docx4j's RenderFo, 18:37:42 to 18:57:47 on 2026-12-08,
every render exiting 0; `corpus/run115.sh`, `cmp115.py`; `out115/` for the next drop): 555 the same, 1 changed.
- **real2 6705 gains a heading r114 lost:** "General information on this Scheme", kept with next before a floating
  table that splits (shape D), drawn at y 297.04 on p1 (Word's 297.22). r114, and every release since 2.12-docx4j.1,
  drew no such line; the rest of the document is unchanged.

**Word's rounds through docx4j on r115** (`Docx4J.toPDF`, `probe/rows.py`): float-empty-anchor and float-bare-anchor,
all eight documents, with Word's rows on each page, y within 0.5pt, and the anchor after the last part. r114 gave the
same; through docx4j an empty anchor has its line.

**The gate:** handed to docx4j-76 on 2026-12-08.

**Gated PASS 2026-12-08** by docx4j-76 on the r7910 machine: x630 (x629's docx4j classes, 74e7d0e79, on r115) against
x629 on r114.
- real, real3, real-c2: 0 lines either way. real2: +1 line, 6705 up 0.0040 (the heading back). The probes: 0 movers.
- The ndb cut (n630 against n629): +92 lines, 1 up, 0 down: be1fd554f4 up 0.3097, its table drawn, on p9 (the
  inherited keep-together, §6).
- No page count changed, no new errors. Events: the corpora's region-body overflows equal (3,376); the ndb cut's one
  fewer (1,344 to 1,343), be1fd554f4's on page 8 gone.

**x630 on r115 is the fork's baseline.**

**Merged 2026-12-08** at 99b5de342 on Jason's word ("yes"); the merged head's unsigned release build has jars equal to
r115's, entry for entry.
