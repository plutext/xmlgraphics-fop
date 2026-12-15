# CR-091: A table-of-contents entry's leader takes all of its line's stretch

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` at d6e401267 on 2026-12-14 (a merge commit), on Jason's word here ("merge CR-090 and CR-091"), after
  docx4j-76's gate x780/x781 on r148 (§4.1). Built on branch `CR-091-toc-line-spaces`, cut from `2.12-docx4j.4` at
  d52408130 (code f47a5fdef), `.4` merged in at 136ec61f8, drop r148.
  - Ordered: by Jason here on 2026-12-14, "let's fix the table-of-contents style line issue", after the finding
    below (CR-089 §6).
- **Serves:** Word's tab with a leader in a table of contents and wherever docx4j writes a right tab at the margin
  with a leader as a stretching leader; found on docx4j-76's round dpiaudit (da02). Enterprise CR-001 §6.6 item 120.
- **Capability:** none. Word mode's justification, the fork's own.
- **Upstream:** none. XSL shares a justified line's stretch among its glue, as FOP does.
- **Registry:** `fop/CR-091`, done.

## 1. The case

docx4j writes a Word paragraph whose right tab at the margin has a leader (a table of contents' entries; da02's "Entry
1 Aptos 10 ….. 7") as text, a stretching `fo:leader` marked `docx4j:toc-leader`, and the page number, on a block with
`text-align-last="justify"`: the leader stretches to set the page number at the margin. XSL shares a justified line's
stretch among all its glue, so FOP widened the entry's spaces too. Word's tab takes all of it, and the text keeps its
width.

Measured on da02 through docx4j (r142), against Word 365 on the 300 dpi device:

| entry | Word's text end | the fork's | the fork's spaces |
|---|---|---|---|
| Entry 1 Aptos 10 | 141.667 | 144.032 | +0.79 each |
| Entry 1 Times New Roman 12 | 218.580 | 223.436 | +0.98 each, 4.88 over five |

The entry's text was wider than Word's, and the leader's run, which `WordLineLayoutManager.gridTocLeaders` places on
the page's grid measuring from the areas before it, opened late by the same amount.

## 2. The change

- `LayoutContext`: `textUnadjusted`, whether the line's text takes none of its stretch; copied with the context.
- `TextLayoutManager.addAreas`: where it is set, a text area takes no adjustment from the line's ratio
  (`textIPDAdjust`); a letter squeeze (`fop/CR-071`) is untouched.
- `LineLayoutManager.makeInlineLineArea`: a seam, `leaderTakesStretch`, 0 in FOP's own layout. Where it returns a
  ratio the line's children are given it, and the text is unadjusted.
- `WordLineLayoutManager.leaderTakesStretch`: on a stretched line holding a `docx4j:toc-leader` leader, where every
  glue with stretch is that leader's or a text's, the ratio that gives the leader the whole of what the line's ratio
  would have shared: ratio × (leader's stretch + text's stretch) / leader's stretch. A line with any other stretch
  (another leader, a tab) is left as it was; so is a line that shrinks.
- A page-number citation resolved later re-justifies the line by one factor over every area's recorded adjustment
  (`LineArea.handleIPDVariation`); the leader holds all of it, the text none, so the factor stays right.

## 3. Tests

`TocLineSpacesTestCase` (Word mode, Courier 12, a 400pt line): "ab cd" + a marked leader + "9" keeps "ab cd" at 36pt
and the "9" at 392.8, with `text-align-last="justify"` alone and with `text-align="justify"` too; both fail without the
change (39.182). An unmarked leader's line still shares its stretch. Overlay on r142's jars with `TabStopTestCase`,
`GreedyLineBreakingTestCase`, `JustifiedTabLineTestCase`, `ReplacedLeaderJustifiedTestCase`,
`PageNumberCitationWidthTestCase`, `WpJustificationTestCase`: 54 of 54.

## 4. Measured

- da02 through docx4j (RenderFo on r142 with the change as an overlay, docx4j's FO): every entry's text ends where
  Word's does to within 0.16pt (the substitute faces' widths): Aptos 10 141.512 (Word 141.667), Aptos 11 148.463
  (148.631), Aptos 12 155.416 (155.388), Times New Roman 11 205.935 (205.873), Times New Roman 12 218.556 (218.580).
  The runs open on the grid where Word's open, within 0.1pt (Aptos 10 144.000, Word 144.050; Aptos 12 157.920,
  157.990), with Word's dot counts (129, 117, 106 at Aptos 10 to 12); Times New Roman 11 keeps the 1/300 inch model's
  step, which `fop/CR-089` corrects.
- CI's command on r7910: 4475 tests, 0 failures, checkstyle 0, spotbugs 0.
- Drop r146 (`~/fop-renderers/r146-CR-091-f47a5fdef/`, the core jar from that build, sha256 9b9c3490...; events and
  util r142's; r7910 `~/cp/r146/`). Against r142's jar only the four classes changed and their inner classes differ.
- **The corpus** (fs9) on r7910, r146 against r142 (`cmpfs9.py`, `datecheck.py`): the date documents as ever, and the
  table-of-contents lines of 40 documents moved. Their whole-line texts against Word's (`wordcheck.py`) are a poor
  measure here, since a leader line's text holds its dot count, which turns on where the run ends before the page
  number (82 groups nearer, 28 further, 156 neither). Measured instead where this change acts (`tocx.py`: each
  leader line matched to Word's by its entry text): **the entry's text end 741 lines nearer Word's, 27 further; the
  first dot 618 nearer, 139 further.** Typical documents go from 2 to 3pt off Word to about 0.15 (real3 6380: 3.07
  to 0.14; 11231: 3.29 to 0.19; real2 4571: 2.19 to 0.15). One goes the other way, real3 13743 (0.62 to 1.07): its
  entries at natural width are about 1 to 2.6pt narrower than Word's in our faces, which the stretched spaces had
  made up; a metrics matter of that document's, not this change's.

- **On today's base** (docx4j-76 asked for its gate against x778/x779): `.4` (`fop/CR-088`, `fop/CR-089`) merged into
  the branch at 136ec61f8. CI 4504/0 on r7910. Drop r148 (`~/fop-renderers/r148-CR-091-136ec61f8/`, core sha256
  996b031b...; events and util r142's; r7910 `~/cp/r148/`); against r147's jar only this change's classes differ.
  fs9 r148 against r142: 509 the same, 15 date fields, 32 documents' table-of-contents lines; `tocx.py` text end 740
  nearer and 27 further, first dot 617 nearer and 139 further, as r146.

### 4.1 The gate

docx4j-76 on r7910, 2026-12-14: **x780/x781** (fs96, docx4j 7acd34e4f, on r148) against x778/x779 on r147: PASS.
Every set's score unchanged, no document up or down, events equal per document. real2 8695 and ndb 5fbd8a7228 each
one scored line fewer and one merged more: only x moves within their indexes' leader lines, no break or page moved.
Its `tocx.py` over the four corpora (69 documents with leader lines): text end nearer on 745 lines, further on 26
(only 13743, as §4); first dot nearer on 624, further on 133. **The merge is Jason's.**

## 5. Open

- Word opens a run on the grid at or up to a dot before the text's end (Times New Roman 12 at 300 dpi: the text ends at
  218.58, the first dot at 218.50, the cell at 218.40); the grid pass refuses a start before the text and opens such a
  run at the text's end (218.556), a dot later. `fop/CR-089`'s model, noted there.
