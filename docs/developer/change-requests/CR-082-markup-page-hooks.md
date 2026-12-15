# CR-082: Word's markup page: a page paint transform, the markup pane, anchor positions and per-page overlays

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 4fb2219bc on 2026-12-11, on Jason's word here ("merge"), and joins `.4`; the merged
  head's unsigned release build has jars equal to r134's, entry for entry. Built in two drops on branch
  `CR-082-markup-page`, cut from `2.12-docx4j.4` at 6fce6e977. Drop 1 (§3.1, §3.2), r132, GATED PASS (x682 and x683,
  docx4j-76). Drop 2 (§3.3, §3.4): r133 failed gate x685 on an Apache white-space defect, fixed in r134 (§14), GATED
  PASS (x687 and x688, docx4j-76).
  - Ordered: by Jason here on 2026-12-11 ("CR-082 decisions as recommended"), after Fable's review (§11), so in two
    drops, with §9's ten decisions as recommended.
- **Serves:** docx4j CR-100 (comment balloons in PDF output, as Word prints them with markup), its decisions D5 (a),
  D8 (a) and D9 (a), which Jason took as recommended on 2026-12-11. No Enterprise CR-001 §6.6 item covers it: §6.6 was
  read at 3030ad0, and the file mentions balloons only in a corpus note (line 4891).
- **Capabilities:** `page-paint-transform`, `anchor-positions` and `page-overlays`, the 45th to 47th (§3.5).
- **Upstream:** none. These are `docx4j:` extensions for a Word rendering, not XSL.
- **Registry:** `fop/CR-082`, done.

## 1. Why

When Word prints a document with a live comment and markup shown, it does three things to every page (CR-100 §3.2,
§3.5, §3.6):

- **It scales the page's content.** Each page is painted under `k 0 0 k tx ty cm` on the same paper. The lines stay
  where the layout put them, relative to each other, and nothing re-flows. `k`, `tx` and `ty` follow measured laws
  per target. For example, Letter with 1in margins on the Mac gives k = 224/300, tx 0.96 and ty 100.8; on Windows `tx`
  is about 0.
- **It draws a grey pane at the right.** The pane is grey 0.949 and as tall as the scaled page. It runs from
  W − mr + 7.16 to W − mr + 266.7 in page units, so it passes the paper's right edge by up to 1.1pt.
- **It draws the balloons in the pane.** Each balloon is placed from the line where its comment's range starts. Its
  connector runs from the range's end along the bottom of that line. A stack of balloons stays on its anchor's page:
  no balloon goes to another page.

FOP can do none of this:

- **No page scale.** `fox:scale` scales the paper (the MediaBox) with the content, for prepress, so it isn't Word's
  scale.
- **No anchor position.** Nothing reports where an inline landed. The renderer computes the position of each id, but
  only to complete a link. docx4j's own passes give a page at most (CR-100 §4, §10 B2).
- **No per-page carrier.** A page can lie wholly inside one split paragraph or table row, so no block of its own
  starts there to carry its balloons. Static content belongs to a master, not to one page (CR-100 §10 B3).

So the fork adds four things. docx4j then lays the document out as now, reads where the anchors fell, places the
balloons with CR-100 §3.5's rules, and lays the document out again with the balloons as overlays. The body never
moves, which a check in docx4j confirms (CR-100 §4).

## 2. The four pieces, in brief

| Piece | CR-100 | FO | Fork |
|---|---|---|---|
| Page paint transform | D5 | `docx4j:paint-transform="k tx ty"` on `fo:simple-page-master` | one IF group per page, in `IFRenderer` |
| Markup pane | D9 | `docx4j:markup-pane="x y width height"` on `fo:simple-page-master` | one grey rectangle, first, in the group |
| Anchor positions | D8 hook 1 | empty `<fo:wrapper id="..." docx4j:anchor="true"/>` markers | `FOUserAgent.setAnchorListener`, called while rendering |
| Per-page overlays | D8 hook 2 | `<fo:static-content flow-name="docx4j-overlay-<page index>">` | laid out as the page finishes, drawn last in the group |

## 3. Design

### 3.1 The page paint transform (D5)

**FO.** `docx4j:paint-transform="k tx ty"` on `fo:simple-page-master`, in the namespace
`http://docx4j.org/fop/word-layout` (`WordLayoutElementMapping.URI`). The three numbers are Word's PDF matrix
`k 0 0 k tx ty cm`, in pt, with PDF's lower-left origin, as CR-100 measures them. docx4j writes them as it reads them
from Word's output, and the fork converts.

**Carried already.** A master's foreign attributes reach its `PageViewport` (`PageViewport`'s constructor,
`setForeignAttributes(spm.getForeignAttributes())`). From there:
- `XMLRenderer` writes them on `pageViewport`, and `AreaTreeParser` reads them back;
- `IFRenderer` writes them on the IF `page` element.

**Painted.** In `IFRenderer.renderPage`, right after `startPageContent()`:
- The attribute converts to IF space (millipoints, y down):
  `AffineTransform(k, 0, 0, k, tx·1000, (H − k·H − ty)·1000)`, with H the page height.
- That transform is pushed as an `IFGraphicContext.Group` on the **base** graphic context (`pushGroup`, then
  `group.start(painter)`), not through `saveGraphicsState`. This matters because `breakOutOfStateStack`, which draws
  `absolute-position="fixed"` containers, pops the state stack but leaves the base groups, so fixed containers stay
  scaled.
- After `super.renderPage(page)`, the groups are dropped and ended innermost first, and the graphic context is reset
  for the next page.

**Why `IFRenderer`, not `PDFDocumentHandler`.** The IF XML then carries the transform as an ordinary
`<g transform="matrix(...)">`, so an IF replay (`-ifin`) draws it once. A document handler acting on the page
attribute would apply it again on a replay.

**What follows the group, measured on a scratch overlay** (`~/fop-session-tools/2026-12-11-paint-scale/`):
- every line, at 0.96 + k·x and 99.84 + k·y from the top, to 0.0001pt: body, header, footer, table, page 2;
- link `/Rect`s, the bookmark's `/XYZ`, an `svg:a` rectangle, and a gradient's pattern `/Matrix`;
- fixed containers, including a container past the paper's right edge, which is then drawn on the paper;
- CR-043's text-effect frames, which are local;
- the AT XML round trip (`-atin`), with identical lines and annotations;
- the IF round trip (`-ifin` with no overlay), within 0.00033pt, the IF serializer's six decimals.

The content stream starts `1 0 0 -1 0 792 cm` then `0.74666667 0 0 0.74666667 0.96 99.84 cm`. That composes to Word's
`k 0 0 k 0.96 100.8 cm`, though not as the same literal operators.

**Bad values.** A malformed attribute, or k ≤ 0, gets a warning event (a new `Docx4jEventProducer` method or
equivalent) and the page is painted as if the attribute were absent.

**Implementation notes, from the review (§11):**
- **A fresh graphic context each page.** Each page starts with a new `IFGraphicContext`, since `dropGroups` doesn't
  undo the base context's transform (M5).
- **`fox:scale` on the same master.** Both apply. `fox:scale` stays the document handler's, scaling the paper and
  everything on it, and the paint transform works inside it. A test pins the composition (M4).
- **Figure bounding boxes in PDF/UA.** `PDFPainter.addStructTreeBBox` adds only the transform's translation, so under
  `k` every figure's `/BBox` would be wrong in PDF/UA mode. It transforms the whole rectangle by the current
  transform and takes the bounds (S6). This is needed only under a paint transform, and it changes nothing at scale 1.

### 3.2 The markup pane (D9)

**FO.** `docx4j:markup-pane="x y width height"` on `fo:simple-page-master`:
- in pt and page units, before the transform;
- origin at the page's top left, y down, as FO's own `top` and `left`.

docx4j computes the pane from the target's law and the section's right margin, for example
x = W − mr + 7.16, y 0, width 259.55, and height the page's plus 0.25. The fork carries no Word constant.

**Painted.** Filled grey 0.949 (sRGB 242, 242, 242) by `painter.fillRect`. It goes:
- inside the page group, so it scales with the page;
- before anything else on the page, so it lies under every region.

It is drawn whenever the attribute is present, with or without a paint transform. Without the transform it is of no
use (most of it lies past the paper), and docx4j never writes it alone.

**Why the fork draws it (CR-100 D9).** A fixed container in `region-before` would be fragile on docx4j's side:
- a section without a header has no `region-before`;
- headers are written into several masters;
- docx4j's fixups and its header and footer pre-pass read that static content.

**Tagged PDF** (the review's S6):
- `IFContext`'s region type is set in `renderRegionViewport` and never cleared. From page 2 on, the pane would
  inherit the previous page's last region and be marked a `/Pagination /Footer` artifact. The fork clears the region
  type around the pane.
- `PDFPainter.fillRect` marks an artifact only under PDF/UA. In a plain tagged PDF the fill is left unmarked, which is
  acceptable.
- Tests cover both modes.

### 3.3 Anchor positions (D8, hook 1)

**FO.** An anchor is an empty `<fo:wrapper id="..."/>`. docx4j writes three for each comment: the range's start, the
range's end, and the reference (CR-100 §4). Under §9's decision 9 (b), each marker also carries
`docx4j:anchor="true"`, which only §3.3's height rule reads. The id machinery needs nothing new:
- `WrapperLayoutManager` already makes an id'd wrapper a zero-width inline area with the id as its producer id;
- between blocks, it makes a zero-height block.

**Measured** (`~/fop-session-tools/2026-12-11-anchors-overlay/README.txt`, including the review's cases):
- **FOP's own layout:** markers placed mid-line, across lines, alone in a block, and on a split row's continuation
  moved nothing. All 21 lines were identical with and without them. A marker alone in a block is laid on a
  zero-height line at the block's top, and is reported there.
- **Word mode** (through docx4j's RenderFo on two ndb documents, 147 and 77 markers at block starts and ends, between
  words and inside words):
  - every line's text, y and page are the same;
  - on a line holding a marker, glyphs move sideways by up to 0.066pt. The marker cuts the text area in two, and the
    second part is placed at the layout's own x, where before the PDF's accumulated advances had placed it.
- **An empty paragraph in Word mode** (docx4j writes it as a block holding one preserved space). A marker before or
  after the space was reported in all 24 of 30aaf19677's empty paragraphs, and every glyph was identical. A comment
  on an empty paragraph gets its anchor.
- **Letter-spacing** (the review's S3). In Word mode, with 1pt letter-spacing on every inline and a marker straight
  after every fourth word, no line or y moved. But the rest of a marked line shifted left by up to 2.71pt in
  30aaf19677, and 0.049pt in 7dfa52fb98. That shift could change a line's fit. In FOP's own layout, 2pt letter-spacing
  showed no change after a word, and 0.61pt with the marker after a space.
  - **Corrected at the build (§12):** the letter space a join adds after a word is the one the word takes before the
    space that follows it when unmarked, so it is right in FOP's layout. Withholding it made a line 2pt short. Word
    mode's shift arises only for a marker that cuts a run's text. At run boundaries, docx4j's contract, with the same
    run split on both sides, every glyph is identical, letter-spaced or not.
- **An end marker after trailing white space** (the review's S4):
  - In FOP's own layout, on an exactly full line, the marker lands at the next line's start at zero height and moves
    nothing. It is then on the wrong line for a range's end. Written before the space, it stays on its line.
  - In Word mode, with a space and an end marker at every paragraph's end, the space is now drawn: glyphs move by up
    to 1.54pt in 7dfa52fb98, and in 30aaf19677 a space is carried to the next line's start. The 0.40pt the lines
    below a marked list item moved was the marker's height (below), not the space.
  - So docx4j writes an end marker before any trailing white space (below).

**The marker has no height** (as built, §12; first written as "takes no part in letter spacing", which measurement
corrected). Inside a run, an id-only empty `fo:wrapper` is a `KnuthInlineBox` with the wrapper's own alignment
context, its parent's font. A line counts that font's ascent and descent, as it would a character's. In 7dfa52fb98 that
raised a line 0.40pt where the run's parent had a larger font than the run. For a marker the box has no alignment
context, which both line managers leave out of a line's height. Directly in a block, its box is the plain one Apache
gives, which has no height either. Making that one an inline box too would give a marker-only block a full line. Which
wrappers this covers is §9's decision 9.

**docx4j's side of the contract** (the review's M7 and S4):
- Markers go only at run boundaries, where Word's `commentRangeStart`, `commentRangeEnd` and `commentReference`
  sit. A marker then cuts no text that isn't already cut, which removes most of the ligature, kerning and
  hyphenation risk.
- An end marker goes before any white space that ends its line or paragraph. `line-start` (below) lets docx4j catch
  one that still lands on a next line.

**API.** On `FOUserAgent`:
`setAnchorListener(java.util.function.Consumer<java.util.Map<String, Object>> listener)`, and its getter. It is
JDK-typed, so docx4j needs no fork type to set it, as with CR-043's `setTextEffectPainter`. The keys are constants
in `org.apache.fop.docx4j.AnchorKeys`:

| Key | Value |
|---|---|
| `id` | the area's id |
| `kind` | `inline` or `block` |
| `page-index` | `Integer`, 0-based across the document: `PageViewport.getPageIndex()`, as IF's `page-index` |
| `page-sequence` | `Integer`, the 0-based ordinal of the page's sequence |
| `x` | `Double`, pt: the inline's start, or the block's left edge |
| `line-top`, `line-bottom` | `Double`, pt: the inline's line area, from the top of its space-before to the bottom of its space-after |
| `line-content-top`, `line-content-bottom` | `Double`, pt: the same line area without its space-before and space-after (`LineArea`'s own extent) |
| `line-start` | `Boolean`: the marker is the first area on its line |
| `upright` | `Boolean`: false where the transform at the marker rotates or skews it (a rotated container or cell) |
| `top`, `bottom` | `Double`, pt: a block's top and bottom (kind `block`) |

All coordinates are on the page: origin at the top left, y down, and before the paint transform. The fork keeps the
page group's transform and applies its inverse to the renderer's current transform. With no transform, it applies
nothing.

**No `baseline` key** (the review's S1). `LineArea` keeps no baseline, and a zero-height marker sits at its line's
content top, so a baseline would need defining case by case, a marker in a superscript run among them. CR-100 needs
the line's top for a balloon and its bottom for the connector. Both line boxes are given exactly from the `LineArea`,
which records the line top at `renderLineArea`'s entry. If Word's tint probe needs a font extent, a key can be added
then.

**Rotation** (the review's M2). With `upright` false, `x` and the tops and bottoms are the transformed corner points,
not a line box. Such anchors are outside CR-100's scope, and docx4j reports them in a ConversionReport entry.

**When it fires.**
- From `IFRenderer.renderInlineArea` and `renderBlock`, once per id: the first area FOP registers for it, on the first
  page that has it. The listener keeps its own set of reported ids, because `getTargetableID`'s suppression goes
  through `idPositions`, which fills only under document navigation (the review's S1).
- **Exceptions** (the review's M3). The text-effect painter's policy applies: a `RuntimeException` from the listener
  is caught and logged as a warning, and the render goes on. Here the warning is given once per render, and the
  listener is not called again in that render.
- For every id, not only markers. docx4j filters by its own prefix. Ids on blocks let docx4j's measuring layout of the
  balloons report each balloon's height, with no AT XML to parse (CR-100 §4).
- Independently of `hasDocumentNavigation()`, and without the 5pt `extraMarginBefore` that link targets get.
- The line comes from the `currentLine` field that CR-043 already keeps.

**Where it fires:**
- on FO rendered to PDF or to IF;
- on an AT XML replay (`-atin`), since `IFRenderer` renders the parsed areas and producer ids are carried there. This
  is to be confirmed by a test.

**Where it doesn't fire:**
- On an IF replay, which has no areas. docx4j's measuring run must render, not just lay out: to IF into a null stream
  will do.
- In the AWT viewer and print renderer, which aren't IF-based.

**Coverage.** An anchor in any of these is reported at the renderer's own position:
- body text and table cells;
- a row split across pages, on the page with the marker's line (measured on FOP's layout);
- columns;
- text beside side floats and obstacles;
- block-containers.

For a repeated table header row, only its first page is reported. Ids in static content are reported as the renderer
meets them, on their first page; CR-100 leaves anchors in regions, text boxes and footnotes for later.

### 3.4 Per-page overlays (D8, hook 2)

**FO.** In the page-sequence that holds page index `i`:
`<fo:static-content flow-name="docx4j-overlay-i">` (for example `docx4j-overlay-37`). Its children are
`absolute-position="fixed"` block-containers placed in page coordinates and page units, before the transform: the
balloons, their connectors and the range's brackets. docx4j knows each page's sequence from hook 1's `page-sequence`.
Range tints aren't overlays: docx4j writes them as `background-color` on the range's inlines, which FOP draws line by
line under the text, and which moves nothing (measured in Word mode: every glyph identical).

**Validation.** `PageSequence.addFlow` raises `flowNameNotMapped`, which is FATAL, for a static content mapped to no
region. A flow-name `docx4j-overlay-` followed by a non-negative integer is exempt. Any other unmapped name keeps
Apache's rule.

**Layout.**
- In `PageSequenceLayoutManager.finishPage`, after the four side regions, the fork looks up
  `docx4j-overlay-<i>` in the page-sequence.
- If it's there, the fork lays it out into a detached `Block` of the page's width through
  `getLayoutManagerMaker().makeStaticContentLayoutManager(this, content, block)`. That is the path CR-018's
  `measureRegion` already uses for headers, through docx4j's own makers in Word mode.
- The page's index isn't set yet at that point: `AreaTreeModel.addPage` sets it in `super.finishPage()`. So the fork
  computes it from the model, the sequence's start index plus its page count so far, through a small accessor.
- While the overlay is laid out:
  - obstacle registration is off. A `fox:wrap` container in an overlay would otherwise reach the next page's body
    (CR-024, CR-048). It gets a warning event and no band.
  - the overlay isn't a region of any master, so CR-018's measured extents never see it.

**Area tree.**
- The block is set on the `Page` as its overlay (a new field), once per page.
- `IFRenderer.renderPage` draws it after `super.renderPage(page)` and before the page group is dropped, so it lies
  inside the transform. It draws from the page's origin, with `currentIPPosition` and `currentBPPosition` reset to 0
  and the region type cleared (the review's M1 and S6).
- `AbstractRenderer` doesn't draw it, so the AWT viewer and print renderer draw no overlay, as they draw no transform.
- Its fixed containers break out to the page, as anywhere else.
- `XMLRenderer` writes it as `<overlay>` after the region viewports inside `<page>`, and `AreaTreeParser` reads it
  back.
- The IF needs nothing new: the overlay is drawn content.

**Order on the page:** the pane, the five regions, then the overlay.

**A name for no page.** A `docx4j-overlay-<i>` whose page `i` isn't in its sequence is never laid out. At the
sequence's end it gets a warning event (`overlayNotPlaced`, naming the flow and the sequence's index range).

**Text.** Overlay text is laid out by FOP like any static content, in Word mode too. A balloon's lines and height
therefore match docx4j's measuring layout of the same block at the same width. No line needs to come pre-broken.

**Balloon lines for CR-100's cuts** (the review's S5). CR-100 cuts a balloon to as many words as fit on one line, and
cuts a stack to the band. For that, docx4j reads its measuring layout line by line. That layout is a small document
of its own, so docx4j renders it to the AT XML. Each `lineArea` there carries its words and its height. These are
relative facts, so no position arithmetic is needed, unlike §8's D8 (b). The fork needs no change for it (§9,
decision 7).

The cut balloon is laid out again in the final run, and a total-fit breaker can re-break earlier lines when a
paragraph's tail changes. So docx4j writes a cut balloon's kept lines as they were measured: one block, or one
explicit line break, per line. A drop 2 test confirms that an uncut balloon breaks the same in both layouts.

**Tagged PDF** (the review's S6). `FO2StructureTreeConverter.startStatic` makes a whole static content an artifact
when the `fo:static-content` has `role="artifact"`. The role has to be on the `fo:static-content`, not on its
containers. Without it, every overlay is tagged in FO order, ahead of the body. The fork treats `docx4j-overlay-*`
static content as an artifact by default (§9, decision 6).

### 3.5 Capabilities

| Capability | Meaning | Drop |
|---|---|---|
| `page-paint-transform` | `docx4j:paint-transform` and `docx4j:markup-pane` on `fo:simple-page-master` are honoured | 1 |
| `anchor-positions` | `FOUserAgent.setAnchorListener` reports ids' positions while rendering | 2 |
| `page-overlays` | `docx4j-overlay-<page index>` static content is laid out and drawn on its page | 2 |

They go in `Docx4jFop`, the README's hooks table and its table of changes, with docx4j's `FopCapabilities` probe
reading them as usual. With two drops, docx4j can test each stage on its own (docx4j-76's choice).

### 3.6 Out of scope

- Outputs other than PDF:
  - the AWT viewer and print renderer, which aren't IF-based: they ignore the attributes and draw no overlay;
  - PostScript, AFP, PCL and bitmaps, which take the IF group but are neither measured nor wanted (CR-100 D1).
- Anchors in text boxes, footnotes, headers and footers (CR-100 §4's phase 2 scope).
- Any placement logic: the fork reports positions and draws what it is given, and the rules stay docx4j's.
- `fox:scale`, which is unchanged.

## 4. Delivery and size

**Two drops, one branch** (`CR-082-markup-page`, cut from `2.12-docx4j.4`), each handed to docx4j-76's gate:

| Drop | Holds | Size |
|---|---|---|
| 1 | §3.1 transform and §3.2 pane, capability `page-paint-transform` | 3 to 3.5 days |
| 2 | §3.3 anchors and §3.4 overlays, capabilities `anchor-positions` and `page-overlays` | 3.75 to 4.75 days |

That is about 7 to 8 days in all. As first written (bd5e5bc66), it was 2.5 to 3 days plus 3 to 4 days, 5.5 to 7 days.

The review (§11) added work to each drop:
- **Drop 1, half a day:**
  - PDF/UA's figure bounding boxes;
  - the region type cleared around the pane;
  - accessibility and PDF/UA runs;
  - the `fox:scale` test.
- **Drop 2, 0.75 day:**
  - the marker's letter-space fix and its Word-mode test;
  - the listener's own reported-id set and exception policy;
  - overlays as artifacts and the region type cleared around them;
  - the further tests in §5.

The size of each piece:

| Piece | Size |
|---|---|
| Transform, with the PDF/UA bounding-box fix | 2.5 to 3 days |
| Pane | 0.5 day |
| Anchors | 1.25 to 1.75 days |
| Overlays | 2.75 to 3.25 days |

Drop 2 saves about a quarter of a day on drop 1's tests and round-trip checks.

## 5. Tests

**Drop 1:**
- **Layout-engine tests with `if-checks`:** the page's `<g transform>` is Word's matrix converted. The pane is the
  group's first child, at its rectangle and colour. A malformed attribute gives the event and no group.
- **A JUnit test rendering to PDF and reading it with PDFBox** (a test dependency already):
  - internal and external link `/Rect`s, a named destination's and a bookmark's target;
  - a fixed container's text, read through PDFBox's text positions, at Word's transformed positions;
  - with no attribute, byte-identical to today's PDF but for dates and ids.
- **Round trips:** AT XML (`-atin`) and IF (`-ifin`) are equal to the direct render. The IF round trip applies the
  transform once.

**Drop 2:**
- **The listener:** markers in body text, across lines, alone in a block, in a table cell on a split row's
  continuation, in two columns, beside a side float, in a block-container, and in a repeated header row (one report).
  Each report is checked against the adjacent glyphs' positions from the same render. The run is repeated under a
  paint transform: the reports are the same, before the transform.
- **The overlays:**
  - overlays on pages 0 and 2 of a three-page sequence;
  - a name for a page in another sequence gives the event;
  - a non-integer suffix keeps Apache's FATAL error;
  - `fox:wrap` in an overlay gives the event and no band;
  - an `if-checks` case finds the overlay drawn after the regions inside the group;
  - AT XML and IF round trips.
- **Word mode:** a test through the Word layout settings, with a marker inside a word and an overlay paragraph
  wrapping in Segoe UI or a stand-in.
- **From the review (§11):**
  - **Marker shapes, both modes.** A marker in an empty paragraph, as docx4j writes one, and in a truly empty block:
    reported at the block's top. An end marker on an exactly full line, before and after the space: `line-start`
    tells the two apart. Letter-spaced lines with markers after words: every glyph identical to the unmarked line.
  - **The listener:** on `-atin`, and under a last-page redo (`page-position="last"`).
  - **Overlays:**
    - on a forced blank page, on a `page-position="last"` page, and in a second sequence (index continuity);
    - an overlay holding a link, and a fixed container holding a link, both under the transform;
    - an uncut balloon that breaks the same in its measuring layout and in the overlay.
  - **Tagged PDF:** accessibility and PDF/UA runs for both drops. The pane and the overlays are artifacts, not
    `/Pagination` ones. Figure bounding boxes are scaled under `k`.
  - **`fox:scale` with the paint transform:** both apply, on one master.

**Both drops:** CI's command (`mvn -B package checkstyle:check spotbugs:check`). On r7910, fs9 over the 556 corpus
documents against r131: all layout-identical, since no FO there carries the attributes, markers or overlays.

## 6. The gate (docx4j-76)

- **Drop 1:**
  - a control with no attributes: 0 movers, events equal, against the baseline then current (x661 on r131 or later);
  - then CR-100 phase 2a, docx4j writing the transform and the pane on its commented set, scored against Word.
- **Drop 2:**
  - a control with no markers: 0 movers;
  - the same control with a no-op listener set, over the whole corpus: 0 movers and no exception. Ids are everywhere,
    so this exercises reporting in footnotes, regions and rotated containers (the review's addition);
  - then markers on: 0 line movers, with glyphs drifting sideways by at most 0.07pt;
  - then the balloons, CR-100's own exit criteria.

## 7. Risks

- **A marker inside a word.** It cuts the word's text area. Line breaks didn't move in the two documents, but
  hyphenation and ligatures across the cut are unmeasured. docx4j's contract (§3.3) puts markers only at run
  boundaries, where the text is already cut, which leaves little of this risk.
- **A marker that cuts a run's text** in letter-spaced text shifted the rest of its line by up to 2.71pt in Word
  mode. At run boundaries, docx4j's contract, nothing moves (§3.3, as built).
- **A marker inside a run** raised its line by its parent's font (0.40pt). The marker's box now has no height (§3.3).
- **An end marker after trailing white space** draws the space and moves glyphs by up to 1.54pt in Word mode.
  docx4j's contract puts the marker before the space. `line-start` and the exact-fit test catch a miss.
- **A marker in an otherwise empty paragraph** is reported in both modes (measured, §3.3). This is not a risk, but
  the test stays.
- **The 0.066pt sideways drift** on lines holding a marker. It's within any reading's tolerance, but a byte comparison
  of PDFs will see it.
- **Overlay restrictions.** No `fox:wrap` (it is refused, §3.4). No id that something references, and no `fo:marker`.
- **Memory.** The FO tree keeps each sequence's overlays until the sequence ends. That grows with the comments' text,
  which a large commented document can make substantial; it is held for one sequence at a time.
- **Cost in docx4j.** The anchor run is one more layout and render for each commented document, and a NUMPAGES
  document takes three (CR-100 §4).
- **Fixed containers** inside the group rely on `breakOutOfStateStack` popping the state stack only, as measured. A
  later change there must keep the base groups.
- **A later merge of Apache `main`** touching `IFRenderer.renderPage`, `PageSequence.addFlow` or
  `renderPageAreas` will conflict there.

## 8. Alternatives considered

- **D5 (b): a wider page, then the PDF scaled after.**
  - Fork rules read the page's width, for example CR-050 §17's page fit, so a wider page changes layout.
  - The post-pass would have to move every annotation, destination and pattern matrix that §3.1 gets for free.
- **D8 (b): anchors from the AT XML.** Not recommended, even as a fallback. The AT XML has relative positions only.
  Deriving absolute ones means mirroring the renderer's arithmetic in docx4j:
  - viewport transforms;
  - spans and CR-026's unequal columns;
  - side floats;
  - cell offsets and collapsed borders;
  - space resolution;
  - absolute and fixed containers;
  - CR-045's margin-y moves and CR-024's band offsets;
  - Word mode's leading.

  Each later fork change that moves an area would then need a twin there.
- **A stock-FOP fallback, should D12 ever change.** `fox:destination` on each marker, rendered to IF, gives
  `nav:goto-xy` (measured):
  - the page index exactly, including a split row's continuation;
  - x exactly;
  - y as the marker's content top less FOP's 5pt link margin;
  - no line extent.

  D12 (a) needs neither.
- **Overlays as an SVG per page from a callback**, drawn through CR-043's SVG path. About a day in the fork, but:
  - docx4j would break and place every line itself: FOP's SVG bridge registers SVG 1.1 bridges only, and an SVG 1.2
    `flowRoot` draws nothing (measured);
  - the text would be drawn by Batik;
  - the overlay would be missing from the area tree.
- **Overlays keyed by master:** one master per page through `fo:single-page-master-reference`. This works on stock
  FOP, but N masters disturb what is keyed by master: CR-018's measurements, CR-057's measured headers, and docx4j's
  fixups. A layout that runs a page longer has no master for that page.
- **The pane in `region-before`:** D9 (b), §3.2.

## 9. Decisions for Jason

1. **Build it, after Fable's review** (Jason's order of steps). Recommended: two drops as in §4.
2. **Capabilities: three or one.** Recommended: three (§3.5), docx4j-76's choice, so that each drop is testable on its
   own.
3. **The listener reports every id, or only a prefix given with it.** Recommended: every id, with docx4j filtering.
   This keeps the contract to one setter, and block ids serve the balloon-height measurement.
4. **`fox:wrap` in an overlay: warning and no band, or FATAL.** Recommended: warning and no band.
5. **The pane's colour: fixed grey 0.949, or a fifth token.** Recommended: fixed. Both targets measure 0.949, and a
   token can be added later without breaking the form.

The review agreed with decisions 1 to 5, adding the own reported-id set to decision 3. It named the following as
missing:

6. **Overlays as artifacts by default.** Recommended: yes. The fork treats `docx4j-overlay-*` static content as
   `role="artifact"` unless the FO gives another role. Word's balloons aren't body text, and nothing else keeps them
   from being tagged ahead of the body.
7. **Balloon lines for CR-100's cuts.** The choices:
   - (a) docx4j reads its measuring layout's AT XML line by line, with no fork change;
   - (b) a `lines` key in the listener's block reports, about a quarter of a day;
   - (c) a marker per word in the measuring FO.

   Recommended: (a). The AT XML gives each line's words and height directly, and it is a small separate layout.
8. **Listener exceptions.** Recommended: the text-effect painter's policy, as §3.3 has it: caught, warned once per
   render, listener stopped for that render. The alternative is to let them fail the render.
9. **Which wrappers have no height** (§3.3's rule; first written as a letter-space rule, §12). The choices:
   - (a) every empty `fo:wrapper` that carries only an id. Apache has the same effect, so this is an upstream
     question too.
   - (b) only those docx4j marks with `docx4j:anchor="true"`.

   Recommended: (b). It keeps the change off every document docx4j doesn't mark, and the controls stay at 0 movers.
   (a) can follow as an upstream report on Jason's word.
10. **`fox:scale` with the paint transform.** Recommended: both apply, composed and tested (§3.1). The alternative is
    to refuse the pair. docx4j writes no `fox:scale`.

The empty-paragraph report the review asked about needs no decision: it was measured as reported in both modes
(§3.3).

## 10. References

- docx4j CR-100 (`../docx4j/docs/developer/change-requests/CR-100-comment-balloons-in-pdf-output.md`):
  - §3.2, §3.5 and §3.6, Word's geometry;
  - §4, docx4j's design;
  - §7, D5, D8, D9 and D12, with this sizing;
  - §10, Fable's review of CR-100.
- Probes, local only (they hold ndb FOs, not redistributable):
  - `~/fop-session-tools/2026-12-11-paint-scale/README.txt`, the transform;
  - `~/fop-session-tools/2026-12-11-anchors-overlay/README.txt`, the markers, tints, fallback and SVG.
- Fork CRs:
  - CR-018, measured extents: the static-content layout path;
  - CR-043, text effects: the JDK-typed callback, `currentLine`, and the SVG artifact path;
  - CR-024 and CR-048, obstacles in regions.

## 11. Review (Fable, 2026-12-11)

Jason, in docx4j-76's session: "the fork build needs a CR, written by you or it, then reviewed by fable before
implementation". docx4j-76 had a Fable session review bd5e5bc66 independently. It was read-only, with the CR, the
fop-core code and CR-100, and neither session's conclusions. The full text is docx4j-76's, at
`~/claude-scratch-archive/docx4j/cr100/reviews/fop-CR-082-fable-review.md`.

**Verdict:** ready with changes, nothing blocking. These claims were checked against the code and hold:
- the base group survives `breakOutOfStateStack`;
- link rectangles and id positions take the page group;
- the matrix's `H − kH − ty`;
- no double application on an IF or AT replay;
- the page index from `AreaTreeModel.addPage`, through an accessor;
- `addFlow` as the only `flowNameNotMapped` site;
- `measureRegion`'s layout path;
- capabilities 45 to 47.

**Its findings, and what this revision did with them.** Where a finding was inferred, it was measured before the
revision, on FOP's CLI and on docx4j's Word mode through RenderFo, on x660's two ndb documents
(`~/fop-session-tools/2026-12-11-anchors-overlay/README.txt`).

| Finding | Here |
|---|---|
| S1 `baseline` has no source; first-once needs its own state; capture the line top | `baseline` dropped. Two line boxes from `LineArea`, plus `line-start`. The listener keeps its own reported-id set (§3.3) |
| S2 a marker-only block may report nothing | Measured: reported in both modes, in a truly empty block and in docx4j's empty paragraph (24 of 24). The finding doesn't hold; the test stays (§3.3, §5) |
| S3 a marker after a word adds a letter space | Measured in Word mode: the rest of the line shifts by up to 2.71pt under 1pt letter-spacing. This revision called for an auxiliary box. **Corrected at the build (§12):** the join's letter space is right, and the shift arose only for a marker cutting a run's text; at run boundaries nothing moves. What did move lines was the marker's height inside a run, now none (§3.3) |
| S4 an end marker after trailing white space | Measured: on the next line at zero height (FOP's layout); the space drawn and lines moved 0.40pt (Word mode). docx4j's contract puts the marker before the space; `line-start` and an exact-fit test catch a miss (§3.3) |
| S5 no line-level report for balloon text | The measuring layout's AT XML gives each line's words and height; decision 7. Cut balloons are written line by line (§3.4) |
| S6 tagged PDF: stale region type, the pane's marking, the overlay's role, figure bounding boxes | Region type cleared around the pane and the overlay. Overlays are artifacts by default (decision 6). Figure bounding boxes take the whole transform (§3.1, §3.2, §3.4) |
| M1 positions before the overlay; AWT and print | Reset. The overlay is drawn by `IFRenderer` only, so AWT and print draw none (§3.4, §3.6) |
| M2 rotation | `upright` key (§3.3) |
| M3 listener exceptions | The text-effect painter's policy; decision 8 (§3.3) |
| M4 `fox:scale` with the transform | Both apply, tested; decision 10 (§3.1) |
| M5 a fresh graphic context each page | Stated (§3.1) |
| M6 memory | Restated (§7) |
| M7 markers only at run boundaries | docx4j's contract (§3.3) |
| Tests to add | All in §5 and §6 |

**Not verified by the review, and still to test in the build:**
- whether `PageBreaker`'s last-page redo calls `finishPage` once for each final page;
- non-PDF IF painters, which are out of scope (§3.6).

The two Word-mode paths it raised, S3 and S4, are now measured.

## 12. Drop 1 as built

On Jason's word here ("CR-082 decisions as recommended"), branch `CR-082-markup-page` from `2.12-docx4j.4` at
6fce6e977.

**Code:**
- `render.intermediate.MarkupPage` (new): the two attributes' names, Word's grey, and their parsing. A value that
  isn't three (or four) finite numbers, with k (or the width and height) above 0, is not understood.
- `IFRenderer.renderPage`: `startMarkupPage` and `endMarkupPage` around `super.renderPage`, as §3.1 and §3.2.
  - A fresh base graphic context; the group pushed on it.
  - The pane filled first, with the region type cleared.
  - At the end, the groups ended innermost first, and a fresh context.
  - A value not understood gets `RendererEventProducer.markupPageAttributeIgnored`, once for each attribute and
    value in a render.
- `PDFPainter.addStructTreeBBox`: where the current transform scales without shearing, by a factor other than 0 and
  ±1, the figure's box is taken through the whole transform. Otherwise it is Apache's translation, unchanged.
  Apache's `PDFPainterTestCase` pins that translation under a degenerate all-zero matrix, which a first form of this
  rule took for a scale (CI's first run, 2 failures).
- `Docx4jFop.PAGE_PAINT_TRANSFORM`, the 45th; `WordLayoutElementMapping.PAINT_TRANSFORM` and `MARKUP_PANE`.

**Tests:**
- `MarkupPageTestCase`, eight tests:
  - the parsing;
  - every glyph, the link's rectangle, the bookmark's target and a fixed container's text under the transform, against
    the same document without it;
  - the pane first inside the group, on both pages, and nothing without the attributes;
  - the intermediate format's group drawn once on an IF replay (within 0.001pt), and the area tree's replay equal;
  - a value not understood: one event over two pages, painted as without it;
  - PDF/UA: the figure's bounding box through the transform, the pane a plain `/Artifact BMC` on both pages, never
    `/Pagination`;
  - `fox:scale` composing with it.
- `simple-page-master_docx4j-paint-transform.xml`:
  - IF: the group's matrix, the pane as its first child, the body and a fixed container inside it, nothing on a page
    whose master's value isn't understood;
  - AT: the attributes on the page's viewport.

**Measured on the CLI** (`~/fop-session-tools/2026-12-11-cr082-build/`, an overlay on r131). The paint-scale probe of
CR-100's sizing, the pane now the attribute's, gives the probe overlay's 13 lines exactly:
- the `/Rect`s, the bookmark's `/XYZ` and the gradient's `/Matrix` the same;
- `-ifin` within 0.00033pt, and `-atin` the same;
- the pane drawn `0.949 g` inside the group.

A document without the attributes is byte-for-byte r131's but for its dates and ids.

**The drop:** r132, `~/fop-renderers/r132-CR-082-61add624e/` (code 61add624e). The three jars are CI's; core sha256
636b0ab12e42e43729289f3f5d57bd56eae0a1cbc6badb3836abaae6a676f78f. CI's command: 4424 tests, 0 failures; checkstyle 0;
spotbugs 0.

**The corpus** (fs9 on r7910, 06:41 to 06:53 UTC, mutool 1.23.10), r132 against r131. Of the 556 documents, 540 are
the same and 16 differ only in date and time digits (`datecheck.py`): the 16 that differed between r130 and r131. No
FO in the corpus carries the attributes.

**Found, not this change's.** FOP's area tree parser can't read back a document's XMP metadata from
`fo:declarations` (`EmptyStackException` in `handleExternallyGeneratedObject`). It fails the same way on r131 without
these attributes, so the area-tree round-trip test uses a document without a title.

**Gate, drop 1 (docx4j-76, r7910; docx4j 84d7df988 as fs51): PASS.**
- **x682's control, balloons off, against x681:**
  - byte-identical on the four corpora, the probes, n682 and the 118 commented documents;
  - events identical;
  - no FO carries the attributes.
- **Balloons on, the 118:**
  - every FO carries the transform;
  - k and the top read from the pane match Word's on all 692 comparable pages, and the law and table hold on all 694;
  - pane rectangles within 0.15pt;
  - no `markupPageAttributeIgnored`.
- **The de-scaled body, balloons on against off:** 116 of 118 identical. The other 2 differ only where text runs under
  the pane, which the reader now drops on both sides.
- **The 54 CR-100 probes:** 1399 of 1399, as before.
- **x683, the switch on over the corpora:** no row changes.

## 13. Drop 2 as built

On the same word, on the same branch, after drop 1's hand-off.

**Code:**
- **The anchor listener** (§3.3). `FOUserAgent.setAnchorListener`, its keys in `docx4j.AnchorKeys`.
  - `IFRenderer` tells each id once, keeping its own reported-id set:
    - from `renderInlineArea`: the line top captured at `renderLineArea`'s entry, the line's first leaf for
      `line-start`;
    - from `renderBlock`: a fixed block in the page's own coordinates.
  - Positions are taken through the inverse of the page's paint transform.
  - A listener that throws is warned of once and dropped for the render.
- **The marker** (§3.3). `WrapperLayoutManager.isAnchorMarker()`: an empty `fo:wrapper` with an id and
  `docx4j:anchor="true"`. Inside a run its box is a `KnuthInlineBox` with no alignment context, so it has no height.
- **The overlays** (§3.4).
  - `PageSequence.isOverlayFlowName` and the exemption in `addFlow`.
  - `PageSequenceLayoutManager.layoutOverlay` in `finishPage`, the page's index from the new
    `AreaTreeModel.getNextPageIndex()`; `Page.getOverlay`.
  - Drawing: `IFRenderer.renderPageAreas` draws the overlay after the regions, inside the page group, with the region
    type cleared.
  - Area tree: `XMLRenderer.renderPageAreas` writes `<overlay>`, and `AreaTreeParser.OverlayMaker` reads it back.
  - Tagged PDF: `FO2StructureTreeConverter` makes an overlay an artifact unless it states a role.
  - Events: `BlockLevelEventProducer.overlayNotPlaced` from `finishPageSequence`; `overlayWrapIgnored` from
    `BlockContainerLayoutManager.registerObstacle`. A wrapped container in static content already registers no band.
- **Capabilities:** `Docx4jFop.ANCHOR_POSITIONS` and `PAGE_OVERLAYS`, the 46th and 47th.

**What the build corrected in §3.3** (measured first, notes `~/fop-session-tools/2026-12-11-anchors-overlay/`):
- **Letter spacing.** A first fix withheld the letter space a word-to-marker join adds. That made a line 2pt short in
  FOP's own layout, since the join gives back the letter space the word has before a following space when unmarked.
  It was reverted. Word mode's shift (the review's S3) arose only for a marker cutting a run's text. At run
  boundaries, with the same split on both sides, every glyph is identical, letter-spaced or not, in two ndb documents.
- **Height.** The 0.40pt line rise in 7dfa52fb98 was the marker's height inside a run (its parent's font). With no
  alignment context it is gone.
- **Where the plain box stays.** A marker directly in a block keeps Apache's plain box: an inline box there gave a
  marker-only block a 14pt line.
- **The trailing space stands** (S4): docx4j writes an end marker before trailing white space.
- **A known limit:** in FOP's own layout (not Word mode), a marker between two letter-spaced runs takes a join's letter
  space. docx4j renders through Word mode.

**Tests:**
- `AnchorListenerTestCase`, eight tests:
  - the reports: mid-line, the next line, a marker-only block, a block's box, a split row's continuation on page 2, x
    against the next glyph;
  - the same reports under a paint transform;
  - IF told, its replay not, the area tree's replay told;
  - a listener that throws;
  - a listener changes nothing drawn;
  - markers move nothing in both modes, letter-spaced in Word mode;
  - an unmarked wrapper still Apache's.
- `MarkupPageOverlayTestCase`, nine tests:
  - overlay names;
  - overlays on pages 0, 1 and 2 across two sequences, in both modes: the body's glyphs as without them, each balloon
    on its page under the transform, wrapped by FOP;
  - area-tree and IF replays;
  - a link in an overlay;
  - an overlay naming no page of its sequence, and a wrapped container, both warned, the body unmoved;
  - another unmapped name still refused;
  - tagged PDF: no structure content added, only artifacts, no `/Pagination`;
  - a blank page `force-page-count` adds, and a `page-position="last"` page.
- CI's command: 4441 tests, 0 failures; checkstyle 0; spotbugs 0.

**Measured on the CLI** (an overlay on r131, `~/fop-session-tools/2026-12-11-cr082-build/harness/`):
- the listener's reports equal `fox:destination`'s positions on the sizing probe;
- the overlay probe's body is identical, and its replays (`-atin`, `-ifin`) are identical.

**Unread:** a wrapped container nested inside another container of an overlay wasn't drawn in a first form of the
test. docx4j nests none.

**Measured in Word mode on r133** (RenderFo, x660's two documents): 56 markers between paragraphs, the shape docx4j
writes for a range that ends between them, moved nothing, and every one is reported. Neither document is long enough
to put a keep-with-next at a page break beside one; that is the gate's to see.

**The corpus** (fs9 on r7910, 07:21 to 07:34 UTC), r133 against r132. Of the 556 documents, 554 are the same; 5361 and
11875 differ in time-of-day digits only, as always. No FO in the corpus carries markers or overlays.

**The drop:** r133, `~/fop-renderers/r133-CR-082-898e9186c/` (code 898e9186c). The three jars are CI's; core sha256
e1884c8720174ef01ce8432f89656e7162c71c2d8f5cee0b768ff498ce8deca7; events and util the same as r132's.

## 14. Gate x685 on r133, and r134

**x685** (docx4j-76, r7910; docx4j 1507c7fca writing the markers):
- **The control, markers off (x684 against x682):** byte-identical everywhere, events equal.
- **Markers on:** lines moved in six documents.
  - **One cause was docx4j's.** A range end between paragraphs left a marker among blocks before a keep-with-next
    heading, which moved 9.6pt. docx4j 8e4714055 writes no end or reference marker among blocks, and moves a start
    marker to the next block's first line.
  - **The rest were a space before a marker losing its width:** "Ouch         ." became "Ouch." (8061e5912f,
    cbb3bab843); "a healthy" became "ahealthy" (10848, after docx4j's S4 move of the end marker before the closing
    space); "relationships. Facilitating" (5253); "required , no" (0edc50c464); "within which" (df68cbafb7).

**The cause is Apache's, in `XMLWhiteSpaceHandler`.** It does the same on r131 with plain id-only wrappers, in FOP's
own layout too.
- An inline whose run ends in white space is held pending, in case the space ends the line, and is cleared only when
  later text is seen.
- The clearing tested the count of the last call alone. A run's text handled in a call before a wrapper child,
  followed by its closing spaces after the wrapper (".`<wrapper/>`         "), left the earlier inline pending to the
  block's end, where its white space was removed as if before a linefeed.
- **The fix:** any call that sees text other than white space clears the pending inlines.
- **Upstream:** this is Apache's defect, not sent. A report is Jason's to order.

**r134** (code 18b5de515; `~/fop-renderers/r134-CR-082-18b5de515/`, core sha256
93735d89e95c305b6e28ae350d00ef05cb7431869afa4d8547403d584b792e80):
- **The six documents** (Word mode through RenderFo on r133 with the fix): each with markers now equals its marker-free
  twin exactly (dy 0, dx 0). The twins themselves are unchanged by the fix.
- **`AnchorListenerTestCase.aSpaceBeforeAMarkerKeepsItsWidth`:** the three shapes, both modes. It fails without the
  fix.
- **CI's command:** 4442 tests, 0 failures; checkstyle 0; spotbugs 0.
- **The corpus** (fs9 on r7910, 08:00 to 08:12 UTC), r134 against r133: 553 of 556 the same, and 5361 and 11875 time
  digits only.
  - **7235** (real2, page 13), unmarked, is Apache's defect met without markers: a table-of-contents entry
    "acoustique » " before its dot leader.
  - **Word** keeps that space's width: about 2.6pt from the end of "»" to the first dot, at 499.1 in Word's PDF.
  - r133 dropped it. r134 keeps it, and the dot leader starts at the next dot position (2 dots fewer). Toward Word.
  - docx4j-76's control should expect that one mover.

**Gate on r134 (docx4j-76, r7910, 19:15 to 19:25 AEDT; docx4j 8e4714055 as fs53): PASS.**
- **x687, the control with markers off, against x684:** identical everywhere, events equal. 7235's leader change
  doesn't move its row.
- **x688, balloons on with markers:**
  - the 118 identical to the marker-free run with balloons on, about 1440 markers in their FOs;
  - the 54 CR-100 probes identical;
  - the corpora and the ndb set unchanged against x687.
- **The only differences** are the two already explained: text under the pane, and the numbering stories' median dy
  0.02 to 0.03 from the matrix. The new events are docx4j's own `render.comments.top_approximate`.
- **The markers are neutral on r134.** **r134 is the branch's baseline.**
