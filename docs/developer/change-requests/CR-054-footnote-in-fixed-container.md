# CR-054: a footnote cited in a block-container of fixed height

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at b31eca0c6 on 2026-11-27, with CR-053, on Jason's word
  ("merge"), after docx4j-76's gate on drop r103, both fixes (b558 against b557, 0 movers, every event count equal;
  §4). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). Built on branch `CR-054-footnote-in-fixed-container`, stacked on `CR-053-letter-spaces-per-glyph`
  (cut from `2.12-docx4j.2` at a4c311b32; code 40aff6be3).
  - Asked for by docx4j-76 on 2026-11-27, to be fixed alongside CR-053.
  - Ordered for `2.12-docx4j.2`: by Jason through docx4j-76 on 2026-11-27: "class I should go into 2.12-docx4j.2".
    `.2` was held until CR-053 and CR-054 were both gated and merged.
- **Serves:** docx4j CR-089 phase 1, class I. Recorded as Enterprise CR-001 §6.6 item 82 (Enterprise 209398b, with the "Open:" tally).
  - One corpus document, `3f1900f9…`, is lost whole once docx4j's own fault in it (class E) is fixed.
  - Apache FOP's own: Apache FOP 2.12 fails the same way on the cut-down FO.
- **Capability:** none. This is a fix.
- **Upstream:** Apache's defect. The JIRA text is drafted in `docs/upstream/footnote-fixed-block-container.txt`, and
  the branch `FOP-footnote-fixed-block-container` is in `../fop-upstream-wt` (cbc2163e0 on Apache `main` 8c1244295; fop-core 3735 tests, 0 failures; checkstyle clean), local. Filing, the push and the pull
  request are Jason's.
- **Registry:** `fop/CR-054`, registered at docx4j-portfolio 6323983; done sent to docx4j-portfolio-9e at the merge.

## 1. The failure

`NullPointerException: Cannot invoke "java.util.List.iterator()" because "elementLists" is null`, in
`PageBreakingAlgorithm.handleFootnotes`, from `handleBox` under `BlockContainerLayoutManager.generateNonInlinedBox`.

**The FO is valid XSL:** a footnote is forbidden only under an absolutely positioned block-container. In the corpus
document docx4j writes a clipping `fo:block-container` with `block-progression-dimension` and `overflow="hidden"` for a
row of exact height (`w:trHeight hRule="exact"`), and a footnote's citation lies inside it, in a table header's cell.

**Reproduced with a cut-down FO** (`~/fop-session-tools/2026-11-27-lmiter/i/`):
- a footnote in a 17pt block-container fails in the flow, in a table body cell, and in a table header cell, on Apache
  FOP 2.12 (line 437) as on r101 (line 1693);
- the same container of automatic height lays out, the footnote at the page's foot.

## 2. The cause

A block-container whose height is fixed is laid out by a breaker of its own (`BlockContainerBreaker`), and its content
becomes one box in the flow.
- **The inner breaker:** its content's lines with citations are `KnuthBlockBox`es whose footnotes have no element lists.
  Only the page's breaker lays footnotes out (`PageBreaker.containsFootnotes`), so their lists are null, and the inner
  breaker's `PageBreakingAlgorithm.handleBox` handed them to `handleFootnotes`.
- **The container's box** was a plain `KnuthBox`. Even without the crash, its footnotes would never have reached the
  page.

## 3. The fix

- **`BlockContainerLayoutManager.generateNonInlinedBox`:** where the content cites footnotes, the container's box is a
  `KnuthBlockBox` carrying them (`FootenoteUtil.getFootnotes` over the inner breaker's list). The page's breaker lays
  them out and places them at the page's foot, and a table's stepper takes them from its cells, as from any line.
- **`PageBreakingAlgorithm.handleBox`:** a box whose footnotes have no element lists is passed over. These are the
  footnotes of the inner breaker's lines, which the container's box now carries to the page.

Neither part alone is enough:
- the guard alone keeps the layout and loses the footnote;
- the carry alone still ends the layout.

## 4. Tests

`FootnoteInFixedBlockContainerTestCase`, both modes:
- **The three shapes:** a 17pt container citing a footnote, in the flow, in a body cell and in a header cell. Each is
  one page, the footnote's text in the page's footnote area, and the citation in the body once.
- **The control:** the same container of automatic height, which always worked.

The three fail on r102 (`NullPointerException`) and pass with the fix. The layout test
`footnote_block-container_fixed-bpd.xml` (all three shapes in one FO) passes here, and on Apache `main` 8c1244295 it
fails with the exception without the fix and passes with it.

**The document through `Docx4J.toPDF`**, with docx4j-76's working copy of 2026-11-27 (its class E fixed) ahead of
docx4j's jars of 2026-11-25:
- on r102 it fails with the `NullPointerException`;
- on drop r103 (both fixes) it converts, in 8 pages. A mutant of each part alone fails them too: the
guard alone (the footnote missing), and the carry alone (the crash).

That reading predates docx4j's commit of the same fix (CR-089 phase 1, 22f056438); docx4j-76 reads it again on the
commit.

**Measured on the branch:**
- CI's command: 4286 tests, 0 failures; checkstyle 0; spotbugs 0.
- Drop r103 (`~/fop-renderers/r103-CR-054-40aff6be3/`, core sha256 f96d55ce...) against r102, the 556 corpus
  documents through RenderFo: all the same.

**The gate**, docx4j-76's, on r103 against r102, or against b553 for both fixes at once:
- 0 movers and every event count equal on the corpora; only a document lost before can change;
- phase 6's class I document converts, its note at the page's foot.

**PASS, 2026-11-27** (docx4j-76, docx4j 22f056438 throughout, the drop's sha256 checked):
- **Corpora:** b558 on r103 against b557 on r102: 0 movers, every event count equal, the probes' scoreboard identical
  (325 rows).
- **Phase 6's inputs (1,318)** through `Docx4J.toPDF`, each run with that drop's three jars alone: 3f1900f9 converts
  on r103, in 8 pages (on r102 it fails with the `NullPointerException`); the rest as on r101.
- **Phase 0's sample:** 4703c56d converts, and the other 999 as on r101.
- **3f1900f9's two notes:** both at a page's foot.
  - Note 1 is cited in a table's header row (Grid Table 4, its first row by table style) that repeats from page 3
    onto page 4, and it is placed at the foot of both: §5's behaviour.
  - Note 2 is at page 6's foot.
  - docx4j-76 offers Jason a Word probe of a repeated header's note, built from the shape.

**b558 on r103 is the fork's baseline.**

## 5. Not addressed

- **A footnote in a header that repeats over pages** is placed on every page the header repeats on, with its citation,
  as FOP places a footnote in a plain header cell. Measured on a 30-row table over two pages, on Apache FOP 2.12 (plain
  cell) and with the fix (plain cell and fixed container alike): one note on each page. **Word places it once**, at
  the foot of the header's first page, the mark repeated with the header (docx4j-76's Word round cr089-fn1, Jason's
  order, 2026-11-27; Word's PDFs read here too). That is Enterprise CR-001 §6.6 item 83 and docx4j CR-089 U6, Apache's
  design (`TableContentLayoutManager.addAreas` hands a repeated header's footnotes to
  `PageSequenceLayoutManager.addTableHeaderFootnotes`, which `PageBreaker.finishPart` draws on each page), scheduled
  by Jason for after docx4j 17.3.7 with U5. Not CR-054's: r101 lays the probes out as r103 does.
- **A citation the container clips** (overflow="hidden") still has its footnote placed.
