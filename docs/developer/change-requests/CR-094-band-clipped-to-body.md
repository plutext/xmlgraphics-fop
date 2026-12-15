# CR-094: A band crossing the body's foot ends at it

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` at 457d8e730 on 2026-12-14 (a merge commit), on Jason's word here ("merge"), after docx4j-76's gate
  x792/x793 on r151 (§5.1). Built on branch `CR-094-band-clipped-to-body`, cut from `2.12-docx4j.4` at e2498a856 (code
  368dc7d74), drop r151.
  - Ordered: by Jason here on 2026-12-14, "look into item 124", then "lodge an issue for fault 2 at github, then fix
    fault 1".
- **Serves:** Enterprise CR-001 §6.6 item 124, its fault 1 (the loss); found by docx4j-76's round regionobst2 while
  checking `fop/CR-093`.
- **Capability:** none. A fix of the fork's own obstacles, in both modes.
- **Upstream:** none. Apache FOP has no obstacles (`fop/CR-024`).
- **Registry:** `fop/CR-094`, done.

## 1. The case

docx4j-76's round regionobst2 (Word for Mac; docx4j c0417df9c on r147), rq01 to rq03. On A4 with the body from 72 to
769.9, a shape 100pt wide at x 72 runs from 750 to 790 across the body's foot. It is wrapped square, 9pt either side,
and anchored in the body.
- **Word:** the lines beside the shape stop at the foot. In rq01 (widow control) the paragraph is carried, and page 2
  opens with it at full width. In rq03 (no widow control) the third line is beside the shape, and the fourth is on
  page 2.
- **The fork:**
  - rq01: lines at x 181 ending 769.90, 784.56 and 799.21, past the foot;
  - rq03: one page, the lines running to 842.28, off the page. P17 to P20 are on no page, and nothing is logged.

**A plain XSL cut** (`~/fop-session-tools/2026-12-14-item124/cut/`) uses FOP's own layout, no Word mode. It has the
same shape fixed at 750 to 790 on A4, then twenty three-line Helvetica paragraphs.
- **Widows and orphans 1:** one page, lines to 841.51, P18 to P20 lost.
- **Widows and orphans 2:** two pages, lines to 802.86.

It is the same on the `.4` head (r150) and on the released `.1` (r70), `.2` (r103) and `.3` (r111).

## 2. The cause

1. The list read beside the band ends at the page's foot: `fop/CR-036`'s `nextBoxCrossesPageFoot` takes the end edge
   before the box that would cross it. In the cut this is at y 697900, the body's height.
2. `PageBreaker.continueBesideObstacles` (the end edge) then asks which bands are beside the lines at that height.
   Nothing clips a band to the body, so the band, whose foot is at 718000 in the body, is still active there.
3. So a float is begun for its remaining 20100.
4. `PageBreakingAlgorithm` caps a float's height at the room left on the page: `lineWidth − yOffset`, which is 0.
5. A float height of 0 switches every float rule off (`floatHeight != 0` guards them). The rest of the flow is laid
   narrowed, with no foot.

With widows 2, orphans leave no legal break before the second line beside the band, so the first end edge falls past
the foot (703200). Each later line then begins a float of negative height, down to the band's foot. After that the
flow goes on on the same page, past its foot.

## 3. The change

`PageBreaker.activeObstaclesAt` and `nextObstacleEventAfter` take a band's foot no lower than the body's
(`bodyFoot`, the page's body region's height). At the end edge the page's foot takes, nothing is then beside the
lines. The float ends there, and the content after it starts at the foot, so it goes to the next page. Nothing else
reads the clip: a band above the foot, or within the body, is as before.

## 4. Tests

`BandPastFootTestCase`, both modes. A4, Courier 10pt on 12pt lines, and 24 three-line paragraphs, four lines each
beside the band. The band is that of the cut.
- **Widows and orphans 1:**
  - every paragraph is drawn, on two pages, each page's flow within the body;
  - without the change, one page with a flow of 925900 against the body's 697900, the text past the page's edge;
  - with it, 696000 and 168000.
- **Widows and orphans 2:**
  - every paragraph on two pages, page 1's flow at most a line past the body;
  - without the change, 720000;
  - with it, 708000, the line of §6.

All four fail without the change. The fork's obstacle tests (76) pass with it.

## 5. Measured

- **The cut:**
  - widows 1: two pages, every paragraph, the last page-1 line ending 758.91;
  - widows 2: two pages, one line past the foot (§6);
  - a top-and-bottom band, and a square band within the body: unchanged.
- **Through docx4j** (RenderFo, docx4j-76's FOs on r150 with the change as an overlay):
  - rq03: Word's, two lines beside the shape and the rest on page 2;
  - rq01: nothing drawn past the foot, but its fourth line kept, ending at the foot exactly, where Word carries the
    paragraph (§6).
- **The corpus** (fs9 on r7910, the sketch overlay `s124` against r150, 556 documents): 554 the same; the other two
  are 5361 and 11875, their times. No corpus document has a band crossing the foot in fs9's FOs.
- **The build:**
  - CI's command on r7910: 4511 tests, 0 failures, checkstyle 0, spotbugs 0.
  - Drop r151 (`~/fop-renderers/r151-CR-094-368dc7d74/`, the core jar from that build, sha256 b6f2cb2c...; events
    and util r150's, which are r142's; r7910 `~/cp/r151/`). Against r150's jar only `PageBreaker` and its inner
    class differ.
  - rq01 to rq03 and the cuts on r151: as with the overlay above.
  - fs9 r151 against r150: 554 the same, the other two the times (datecheck).

### 5.1 The gate

docx4j-76 on r7910, 2026-12-14: **x792/x793** (fs100, docx4j 0e69db7bb with its held changes, on r151) against
x790/x791 on r150: PASS.
- One mover, up: ndb 4792f8c6c1, 0.5732 to 0.9756, in the n, o and balloons sets. Its lines go from 120 to 82, Word's
  count, on 3 pages: a band crossed the body's foot there, and about 38 lines were drawn past it. The ndb set isn't in
  fs9, which is why §5's corpus run saw nothing.
- Everything else unchanged, events equal per document.
- The probes on r151 against Word for Mac:
  - rq03: two pages, page 1's last line at 752.75 (Word 752.88; r147 one page, to 839.76);
  - rq01 and rq21: nothing past the foot, the last baseline 767.39 (r147 796.69), still keeping the fourth line where
    Word carries at 738.24 (§6);
  - rq02 and rq20 (footer shapes) unchanged, `fop/CR-093`'s.

**The merge is Jason's.**

## 6. Not addressed

- **Fault 2 of item 124** (plutext/xmlgraphics-fop issue 1): where widows, orphans or keeps leave no legal break
  beside the band above the foot, the list's first legal break lies past it, and that line is drawn up to a line's
  height past the foot. Nothing is lost. Word ends the page at the start edge and sets the paragraph at full width on
  the next page. That needs a design.
- **rq01's fourth line:** its foot lies at the body's foot to the hundredth, and the fork keeps it where Word carries
  the paragraph. A fit question at the foot, not this change's.
- **A footnote on such a page:** the cut with a note cited in its second paragraph and a band from 700 to 790.
  - Before this change: with widows 1, the note is drawn on its page but narrowed beside the band, and the paragraphs
    after it are lost; with widows 2, it is drawn on the next page.
  - After it: on the next page in both.
  - With no wrap, or with the band high on the page, it stays on its page.
  - Not measured against Word.
- **Columns and spans:** the clip is the body region's height. A column below a `span="all"` block has the same foot,
  but no test covers it.
