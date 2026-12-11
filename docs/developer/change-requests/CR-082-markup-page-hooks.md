# CR-082: Word's markup page: a page paint transform, the markup pane, anchor positions and per-page overlays

- **Status:** PROPOSED on 2026-12-11, not ordered, nothing built. Jason (in docx4j-76's session): "the fork build
  needs a CR, written by you or it, then reviewed by fable before implementation". A Fable review comes before any
  build (§9), then Jason's word here.
- **Serves:** docx4j CR-100 (comment balloons in PDF output, as Word prints them with markup), its decisions D5 (a),
  D8 (a) and D9 (a), which Jason took as recommended on 2026-12-11. No Enterprise CR-001 §6.6 item covers it: §6.6 was
  read at 3030ad0, and the file mentions balloons only in a corpus note (line 4891).
- **Capabilities:** `page-paint-transform`, `anchor-positions` and `page-overlays`, the 45th to 47th (§3.5).
- **Upstream:** none. These are `docx4j:` extensions for a Word rendering, not XSL.
- **Registry:** `fop/CR-082`, proposed.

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
| Anchor positions | D8 hook 1 | empty `<fo:wrapper id="..."/>` markers | `FOUserAgent.setAnchorListener`, called while rendering |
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

**Tagged PDF.** The pane must be an artifact. The tests check that the fill is outside every structure element; if it
isn't, it is wrapped in an `Artifact` marked-content sequence.

### 3.3 Anchor positions (D8, hook 1)

**FO.** An anchor is an empty `<fo:wrapper id="..."/>`. docx4j writes three for each comment: the range's start, the
range's end, and the reference (CR-100 §4). Nothing new is needed in the FO:
- `WrapperLayoutManager` already makes an id'd wrapper a zero-width inline area with the id as its producer id;
- between blocks, it makes a zero-height block.

**Measured** (`~/fop-session-tools/2026-12-11-anchors-overlay/`):
- **FOP's own layout:** markers placed mid-line, across lines, alone in a block, and on a split row's continuation
  moved nothing. All 21 lines were identical with and without them, and a marker alone in a block lays no line.
- **Word mode** (through docx4j's RenderFo on two ndb documents, 147 and 77 markers at block starts and ends, between
  words and inside words):
  - every line's text, y and page are the same;
  - on a line holding a marker, glyphs move sideways by up to 0.066pt. The marker cuts the text area in two, and the
    second part is placed at the layout's own x, where before the PDF's accumulated advances had placed it.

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
| `baseline` | `Double`, pt: the line's baseline |
| `top`, `bottom` | `Double`, pt: a block's top and bottom (kind `block`) |

All coordinates are on the page: origin at the top left, y down, and before the paint transform. The fork keeps the
page group's transform and applies its inverse to the renderer's current transform. With no transform, it applies
nothing.

**When it fires.**
- From `IFRenderer.renderInlineArea` and `renderBlock`, once per id: the first area FOP registers for it, on the first
  page that has it (`getTargetableID`'s rule).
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
- `AbstractRenderer.renderPageAreas` draws it after the five regions, from the page's origin. Under CR-082's group,
  that is inside the transform.
- Its fixed containers break out to the page, as anywhere else.
- `XMLRenderer` writes it as `<overlay>` after the region viewports inside `<page>`, and `AreaTreeParser` reads it
  back.
- The IF needs nothing new: the overlay is drawn content.

**Order on the page:** the pane, the five regions, then the overlay.

**A name for no page.** A `docx4j-overlay-<i>` whose page `i` isn't in its sequence is never laid out. At the
sequence's end it gets a warning event (`overlayNotPlaced`, naming the flow and the sequence's index range).

**Text.** Overlay text is laid out by FOP like any static content, in Word mode too. A balloon's lines and height
therefore match docx4j's measuring layout of the same block at the same width. No line needs to come pre-broken.

**Tagged PDF.** FOP honours `role="artifact"` (`Accessibility.ROLE_ARTIFACT`). docx4j puts it on the overlay's
containers; otherwise they are tagged as content.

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
  - the AWT viewer and print renderer, which aren't IF-based and ignore the attributes;
  - PostScript, AFP, PCL and bitmaps, which take the IF group but are neither measured nor wanted (CR-100 D1).
- Anchors in text boxes, footnotes, headers and footers (CR-100 §4's phase 2 scope).
- Any placement logic: the fork reports positions and draws what it is given, and the rules stay docx4j's.
- `fox:scale`, which is unchanged.

## 4. Delivery and size

**Two drops, one branch** (`CR-082-markup-page`, cut from `2.12-docx4j.4`), each handed to docx4j-76's gate:

| Drop | Holds | Size |
|---|---|---|
| 1 | §3.1 transform and §3.2 pane, capability `page-paint-transform` | 2.5 to 3 days |
| 2 | §3.3 anchors and §3.4 overlays, capabilities `anchor-positions` and `page-overlays` | 3 to 4 days |

That is 5.5 to 7 days in all, against 5.5 to 6.5 days for one drop: the second hand-off costs about half a day. The
size of each piece:

| Piece | Size |
|---|---|
| Transform | 2 to 2.5 days |
| Pane | 0.5 day |
| Anchors | 1 to 1.5 days |
| Overlays | 2.5 to 3 days |

Drop 2 saves about half a day on drop 1's tests and round-trip checks.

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

**Both drops:** CI's command (`mvn -B package checkstyle:check spotbugs:check`). On r7910, fs9 over the 556 corpus
documents against r131: all layout-identical, since no FO there carries the attributes, markers or overlays.

## 6. The gate (docx4j-76)

- **Drop 1:**
  - a control with no attributes: 0 movers, events equal, against the baseline then current (x661 on r131 or later);
  - then CR-100 phase 2a, docx4j writing the transform and the pane on its commented set, scored against Word.
- **Drop 2:**
  - a control with no markers: 0 movers;
  - then markers on: 0 line movers, with glyphs drifting sideways by at most 0.07pt;
  - then the balloons, CR-100's own exit criteria.

## 7. Risks

- **A marker inside a word.** It cuts the word's text area. Line breaks didn't move in the two documents, but
  hyphenation and ligatures across the cut are unmeasured. Word also splits a run at `commentRangeStart`, so this
  would be Word's too, but that is unmeasured.
- **A marker in an otherwise empty paragraph.** FOP's layout lays no line for it. In Word mode it is unmeasured.
- **The 0.066pt sideways drift** on lines holding a marker. It's within any reading's tolerance, but a byte comparison
  of PDFs will see it.
- **Overlay restrictions.** No `fox:wrap` (it is refused, §3.4). No id that something references, and no `fo:marker`.
  The FO tree keeps each sequence's overlays until the sequence ends: small, a few hundred static contents at most.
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
