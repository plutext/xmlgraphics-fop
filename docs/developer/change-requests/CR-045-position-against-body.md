# CR-045: a positioned shape centred on the margin, resolved against the body as laid out

- **Status:** BUILT 2026-11-14 on branch `CR-045-margin-y`, cut from `2.12-docx4j.2` at 9ef3b71ce.
  - Code 91d62638a, drop r88 (§8.5): docx4j-cc's gate b495 found corpus 1806 off by the shift's base (§8.6).
  - The base is now the stated box, `docx4j:margin-box`: code 60ee4c103, drop r89 (§8.7). **Gated PASS** by docx4j-cc
    (b496 on r89 against b495, §8.8) and **MERGED to `2.12-docx4j.2` by fast-forward at 5beea3b2d** on Jason's word
    ("Merge now"); RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). b496 on r89 is the fork's baseline.
  - Fable reviewed the design the same day (§7). docx4j-cc's Word round settled the rule (§8.1).
  - **§8 is the design as built.** Where §3 differs, §8 holds.
- **Ordered:** 2026-11-14 by Jason in this session, after docx4j-cc asked whether anything had been done on docx4j
  CR-083 phase 4b (registry `docx4j/CR-083.4b`). Nothing had.
- **Serves:** docx4j CR-083 phase 4b. No Enterprise CR-001 §6.6 item yet; §6 proposes one.
- **Capability:** a new one, so that docx4j writes the hint only to a fork that resolves it (§3.4).
- **Upstream:** none. The hint is docx4j's, an attribute in the `docx4j:` namespace.

## 1. What Word does, and what docx4j writes

From docx4j CR-083 phase 4b and `CR-083-notes/phase4-findings.md` §1.3, §7, §8 finding 5 and §9, at docx4j
18d5cdfbe.

**Word's watermark** is a VML shape in the header:
- `position:absolute`, 468 by 117pt;
- `mso-position-horizontal:center` and `mso-position-vertical:center`, both relative to the margin
  (`w10:wrap anchorx="margin" anchory="margin"`);
- a negative z-index, so behind the text.

**Word centres it between the body's top, where the header ends, and the bottom margin.**
- **wv47-14:** top margin 36pt, bottom 108pt, a header that runs past the top margin. The ink centre is 397.3 =
  (60.6 + 733.9) / 2, the body's top being 60.6.
- **The header inside the margin** (wv50-03, -04): the stated margins, and docx4j is within 0.2 there.

**What docx4j writes for wv47-14** (its FO from the phase 4 round, `p4r-d4j8/wv47-watermarks.fo`):
- **The master** `s14-default`: `margin-top="35.4pt"`, `margin-bottom="108pt"`, and the region-body's
  `margin-top="0.5999985pt"`, so the body's stated top is 36.
- **The region-before:** `extent="420.0pt" fox:extent="measured"`.
- **In the header's static content**, the watermark as a fixed container, its position computed from the stated margins:
  `<block-container absolute-position="fixed" top="326.45pt" left="9.65pt" width="468pt" height="117pt">`.
  - 326.45 = (36 + 733.9) / 2 - 117 / 2.
  - Word's would be (60.6 + 733.9) / 2 - 117 / 2 = 338.75: 12.3pt lower, the 12.4 docx4j measured.

docx4j writes the placement before the header's height is known. The fork learns that height as it lays the page out:
`fop/CR-018`'s measured region extents set the region-body's top margin to the larger of the stated margin and the
measured header.

## 2. What the fork has

- **`fop/CR-018`, measured region extents:**
  - `PageSequenceLayoutManager.measureRegions` measures each master's region-before and region-after once, on first use.
  - `PageProvider` keeps them per master.
  - `Page(..., MeasuredExtents)` makes the page's `PageViewport`, its region-body clearing them.
  - So when a page's static content and flow are laid out, `getCurrentPV()`'s region-body viewport is the body as laid
    out (`getPage().getRegionViewport(FO_REGION_BODY).getViewArea()`, in page coordinates).
- **A positioned container's place:** `BlockContainerLayoutManager.getAbsOffset()` resolves `top`, `left`, `bottom`
  and `right` against the containing reference area, or for `fixed`, against the page (`getCurrentPV()`'s view area
  sizes the available height and width).
  - `addAreas` sets the viewport's offsets from it.
  - The page-anchored obstacle (`fop/CR-024`, `registerObstacle(offset)`) takes its band from the same offset. A
    resolved place moves a wrapped shape's band with it.

## 3. Design (as drafted; §8 as built)

### 3.1 The hint

`docx4j:margin-y="center"` on an `fo:block-container` with `absolute-position="fixed"` and a fixed `height`.
- **Its box:** the region-body's view area on the page being laid, which is the body as laid out, between the measured
  header and footer or the stated margins.
- **The container's `top`:** resolved as that box's top plus half the box's height less half the container's, all in
  page coordinates as `fixed`'s `top` is.
- **The written `top`** stays docx4j's value from the stated margins. A renderer without the capability uses it, as
  today. A fork with it overrides it.
- **Values:** `center` only, in the first build. It is the one measured (wv47-14; wv50-03 and -04 the controls).
  - `top`, `bottom` and an offset from the margin are the same mechanism.
  - Whether Word measures them from the body as laid out, under a header that overflows, is not measured. docx4j would
    ask for a probe before writing them.

### 3.2 Where

- In `getAbsOffset()`, for a fixed container carrying the hint, with the page's region-body view area known and the
  container's height fixed: `y` is the resolved top.
- **Otherwise** (no current page, an auto height, an unknown value): the written `top`, and an event logged once.
- **Both the area and the obstacle** take the resolved place, through the one method.
- **The horizontal:** the left and right margins don't move with a header, so no hint across.

### 3.3 What doesn't change

- A container without the hint. Every FO docx4j writes today, until it writes the hint.
- **The measuring pass of `fop/CR-018`:** it lays the static content on a scratch page at the stated extents, so a
  hinted container there resolves against the stated body. A fixed container adds nothing to the header's measured
  height, so the measure is unchanged.

### 3.4 The capability

`Docx4jFop.MARGIN_Y = "margin-y"`, the thirty-eighth. docx4j writes `docx4j:margin-y` only where the renderer
advertises it.

### 3.5 Open, for the review and docx4j-cc

1. **The box.** Is the region-body's view area the right "margin" for Word in every case? Three in particular:
   - a footer that runs past the bottom margin (does Word move the bottom too? unmeasured);
   - a page whose header differs (first page, even pages);
   - columns.
2. **Other anchors.** Should `fixed` alone take the hint? docx4j places a page- or margin-anchored shape as a fixed
   container; is any written `absolute` against another reference area?
3. **DrawingML.** Are anchors relative to the margin (`wp:positionV relativeFrom="margin"`) placed by the same
   writer, so that the hint serves them too? Unverified in docx4j's CR.
4. **The name and the values.** Should it be `docx4j:margin-y` with `center`, or something that also says what the
   box is (`body`)?

## 4. Tests (planned)

- **A fixed container with the hint:**
  - in the static content of a master whose region-before is measured and runs past the top margin, its viewport's
    top is the body's centre less half its height;
  - in a master without a measured header, the stated margins' centre.
- **Without the hint,** the written `top`.
- **The obstacle's band** follows a hinted container with `fox:wrap`.

## 5. Gate (planned)

- **The control:** docx4j unchanged, so no hint. 0 movers, events equal, PDFs the same.
- **docx4j writing the hint:** wv47-14 within 0.7pt of Word, its siblings unchanged, and movers only where a
  margin-centred shape sits under an overflowing header.

## 6. Enterprise CR-001 §6.6

A proposed item, to agree with docx4j-cc:
- **The limitation:** XSL-FO positions a fixed container from the page, with no way to name the body region as laid
  out.
- **What follows:** a shape centred on the margin under a header that overflows is drawn as if the header fitted.

## 7. The review (Claude Fable 5.1, read-only, 2026-11-14)

Jason's "delegating to fable as appropriate". Its tool: `perpath.py` in `~/fop-session-tools/2026-11-14-cr045/`,
filled paths' boxes through their transforms.

**Measured, confirming §1.**
- **wv47-14:**
  - Word's ink centre is (234.51, 397.32); docx4j's is 384.95, 12.37 off, vertical only.
  - (T + 733.9) / 2 = 397.32 gives T = 60.74. docx4j's body top on that page, as laid out, is 60.842: a 15.442 line and
    the retained 10pt space-after on 35.4. **The body-as-laid-out rule fits to 0.1pt.**
- **wv50-03, the header inside the margin:**
  - Word 457.12, against the stated margins' 456.96. The rule "header bottom to bottom margin" would give 433.4.
  - So Word's reference top is the larger of the stated margin and the header's bottom: `MeasuredExtents.adjust`'s
    `Math.max(top, before)` (`area/MeasuredExtents.java:111`).
  - wv50-04 agrees: Word 444.03, docx4j 444.04.
- **No footer** in any wv47 or wv50 section, so a footer that overflows is unmeasured by them.

**The coordinate claim, confirmed.**
- While static content is laid out, the region-body's view area is the body as laid out below the measured header.
  - `finishPage` lays the side regions on the current page (`PageSequenceLayoutManager:307-331`), made with its
    master's measured extents (`PageProvider:186-190`, per master).
  - The region rectangles are in page-media coordinates for reference-orientation 0 (`Page:140-146, 183-192`,
    `CTM:314`).
- A fixed viewport's offset is applied in the same coordinates (`IFRenderer.renderBlockViewport:781, 785`). docx4j's
  render shows it: the container's transform is `1 0 0 1 9.65 326.4507`.
- `topSpaceGivenBack` and `intrusionLeftOut` are 0 for `fixed`.

**Traps checked.**
- **A rotated page:** `measureRegions` refuses one.
- **The scratch page** of the measuring pass: the stated body, events muted, and the container's box of 0 adds nothing.
- **First and even masters:** each is measured and cached apart, so the hint resolves per master. That is better than
  docx4j's writer, which takes the section's `pgMar` for every master.
- **Columns:** the view area spans them, so vertical centring is unaffected.

**Findings and what they change:**
1. **(must) The rectangle.** `top` places the content rectangle, padding and border going outward
   (`IFRenderer.java:788`). docx4j's VML text box has its insets as padding. So the border box is centred, and `top`
   lands at its content edge:

   `y = bodyTop + (bodyH - (vpContentBPD + getBPIndents())) / 2 + borderAndPaddingBefore`

   That is the allocation `registerObstacle` takes.
2. **(must) DrawingML's effect extents.**
   - `WordXmlPictureE20.stampAnchorHints` centres the box with its effect extents:
     `py = (refTop + refBottom - (eT + h + eB)) / 2 + eT`.
   - A bare `center` can't say `eT - (eT + eB) / 2`, so the hint takes an optional offset, added after the alignment.
3. **(should) Which page.** `getAbsOffset` runs at element-list time, for the obstacle, and at `addAreas`, for the
   viewport. For a fixed container in the flow, the first sees the list's page and the second the page the box lands
   on.
   - The box resolves at `addAreas` against its own page.
   - The obstacle's band resolves at list time. The two differ only where a list crosses to a page of another master
     with another header height.
   - This is recorded as a limit, and a header's watermark has no wrap.
4. **(should) The footer.** Taking the view area moves the bottom for a footer that overflows. That is inference, and
   the round's probes 10, 11, 12 and 23 decide it. If Word keeps the stated bottom, the box's bottom becomes the page
   height less the stated margin.
5. **(should) Name and binding.**
   - The fork's block-container hooks are `fox:` properties bound through the property list: `fox:wrap`,
     `fox:x-reference`, `fox:top-space` (`FOPropertyMapping:2753-2764`, `BlockContainer.bind:119-122`).
   - The `docx4j:` namespace is Word mode's, read as foreign attributes by the line managers.
   - So `fox:y-reference="body"` with `fox:y-align`, beside CR-038's `fox:x-reference="column"`.
6. **(should) Rotated masters.** Where the page's reference orientation or the region-body's isn't 0, the written
   `top` and one event.
7. **(could) Frames:** `w:framePr vAnchor="margin" yAlign="center|bottom"` is written at the margin's top as a
   placeholder (`WordLayoutFixups:1392-1397`), a third user once `bottom` and `center` are measured.
8. **(could) The obstacle test.** A header's obstacle registers after the page's flow is broken, so §4's band test
   means something only for a flow container.
9. **(could) More tests:**
   - unequal padding before and after;
   - a first-page master with a taller header;
   - a hinted container written with `bottom` instead of `top`.

**§3.5's answers.**
- **The box:** the view area, right for the top (measured) and per master. The bottom waits on the round.
- **The trigger:** every page- or margin-relative position docx4j writes is `fixed`. That covers VML pictures, text
  boxes and shapes, DrawingML pictures and shapes, frames, and floating tables at `tblpY`. `absolute` is
  paragraph-relative or in a cell. So `fixed` alone takes the hint.
- **DrawingML:** the same writer path and container, so the hint serves it, with the offset of finding 2.

## 8. As built

### 8.1 Word's rule: docx4j-cc's round cr083-phase4b-margin

The round is wv51-margin.docx, 23 probes, read silently on bridge 22479f7 with Word 16.0.20326.20318. Details are in
docx4j's `CR-083-notes/phase4-findings.md` §11.

**The rule.** A shape positioned relative to the margin is placed against the body as laid out, in VML
(`mso-position-vertical-relative:margin`) and DrawingML (`relativeFrom="margin"`) alike.
- **Its top** is the top margin or the header's bottom, whichever is lower.
- **Its bottom** is the bottom margin or the footer's top, whichever is higher.
- **Each alignment follows it:** top, centre, bottom and an offset.
- **Page by page:** a titlePg first page's tall header moves its shape, and the second page's short one doesn't.
- **No effect:** two columns change nothing, and a shape relative to the page doesn't move.

**Word's moves against the controls.** The tall header's bottom is 63.24 past the 72 margin.

| case | Word's move |
|---|---|
| VML centre | +31.65 |
| VML top, and an offset of 100 | +63.25 |
| VML bottom | 0 |
| tall footer: centre / bottom | -31.65 / -63.25 |
| both tall | 0 |
| titlePg page 1 / page 2 | +31.65 / 0 |
| two columns | +31.65 |
| diagonal, read by ink | +31.82 |
| DrawingML centre / top / offset / bottom / page / tall footer | +31.64 / +63.27 / +63.27 / 0 / 0 / -31.64 |

### 8.2 The hint: `docx4j:margin-y="top|center|bottom"`

**The namespace, by Jason's rule:** "fox is appropriate for fop and for PRs fop might accept. if it won't be a FOP
PR, then maybe docx4j namespace is better". This hint means something only on the fork's measured extents
(`fop/CR-018`, a docx4j-only hook), so it is `docx4j:`. That is against the review's finding 5, which went by the fork's
existing block-container hooks.

**Its meaning is a shift, not a re-centring.**
- The consumer writes the container's place from the stated margins, exactly as it does today, its own arithmetic
  included: padding as a text box's insets, DrawingML's effect extents.
- `docx4j:margin-y` names the edge of the margin box it aligned that place to.
- The fork moves the place by how far that edge of the body moved as laid out:
  - `top`, and an offset from the margin's top: by the body's top move, the header's overflow;
  - `bottom`: by the body's bottom move, the footer's overflow, upward;
  - `center`: by half the two.
- So the review's two "must" findings, the border box against the content edge (1) and the effect extents (2), don't
  arise: the fork changes no part of the arithmetic.
- **Against the round:** centre +31.62, top +63.24, bottom 0, a tall footer -31.62 and -63.24, both tall 0. Each is
  within 0.05 of Word's, short of docx4j's own header height.
- **docx4j's header height.** docx4j's tall header is 1.8 taller than Word's (docx4j-cc's aside: 25.44 against 24.96 a
  line). The fork moves the shape by its own measured header, so that difference shows.

### 8.3 Where

- **`Page`:** made with measured extents, it records the region-body's top and bottom moves. Those are the adjusted
  rectangle against the region's own, in the page's block-progression direction (`getBodyTopMove`,
  `getBodyBottomMove`).
  - It is measured only at reference-orientation 0, where that direction is down the page. A rotated master measures
    nothing, so it moves nothing: the review's finding 6.
- **`BlockContainerLayoutManager.getAbsOffset`:** for a fixed container with the attribute, adds the move to the
  written `top`, or to the place `bottom` gives (`marginYShift`).
  - Both the viewport and a wrapped container's obstacle take it.
  - The move is the page's on which `getAbsOffset` runs. For static content that is the page itself, master by
    master. For a fixed container in the flow, the obstacle's band is read on the list's page and the box on the page
    it lands on: the review's finding 3, a limit only across masters of different header heights.
- **An unknown value:** the place as written, with one warning.

### 8.4 Tests

**`MarginYTestCase`, 8 tests.** 72pt margins, the header and footer at 35.4pt, Courier 12pt on a 16pt line. The
body's moves are read off the area tree's region-body rectangle.
- the capability;
- centre under a tall header, at half the top move;
- top, and an offset, at the whole move;
- bottom under a tall header, unmoved;
- a tall footer: bottom raised by the whole bottom move, centre by half;
- both tall: the mean;
- **the controls:** a header inside the margin, no measured extents, no attribute, an unknown value;
- a place written with `bottom`, moving the same.

With the shift disabled, 5 fail. `Docx4jHooksTestCase`: 38 capabilities.

### 8.5 Build and drop

- **Code:** 91d62638a.
- **CI's command:** 4204 tests, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.
- **Drop r88** at `~/fop-renderers/r88-CR-045-91d62638a/`: core sha256 dfce6392...; util and events byte for byte
  r87's. The renderer line has 38 hooks.
- **The four corpora's b485 FOs, 556 documents,** through docx4j's render against r87, every glyph matched: **0
  documents change.** docx4j writes no hint yet.
- **wv47-14 with the hint**, end to end. Section 14's fixed container in docx4j's own FO got
  `docx4j:margin-y="center"` and was rendered through docx4j's render on r88.
  - The watermark's ink centre is **397.37**, against Word's 397.32. Without the hint it is 384.95.
  - The container lands at 338.87: the written 326.45 plus half the fork's measured header overflow, 24.84.
  - Files: `~/fop-session-tools/2026-11-14-cr045/` (`wv47-hint.fo`, both PDFs, `perpath.py`).

### 8.6 r88's gate, and the stated box (`docx4j:margin-box`)

**b495** is b494's docx4j builds on r88, docx4j writing the hint, against b494 (docx4j-cc, 2026-11-14).
- **The control:** 0 line movers. The two scorer "movers" are b494's load timeouts recovering. Events equal, the 324
  probes the same, 38 hooks.
- **PDFs changed in 4 documents:**
  - **8785:** a picture relative to the margin, now at Word's within 0.06 (was 5.37 off).
  - **6864:** a picture, now at Word's (was 22.19 off).
  - **9454:** a header text box, now within 0.37 (was 11.6).
  - **1806:** worse.
- **wv51:** every margin-relative probe within docx4j's own header and footer height difference of Word's, 0.94 on
  centre and 1.93 on top. The controls and page-relative probes 0.00.
- **wv47-14:** 397.37 to Word's 397.32.

**1806's defect: the base.**
- The page has a top margin of 51.1 with the header 9.35 down, and a bottom margin of 13.7 with the footer 36 up.
- docx4j centres its watermark on the stated margins, but its FO master can't state a bottom margin above the footer:
  `margin-bottom="36pt"` and the region-body's `margin-bottom="0"` (docx4j's `askRendererToMeasure`, clamped).
- So the master's body bottom is 22.3 above the margin docx4j aligned to. r88's bottom move, measured against the
  master, missed that 22.3, and the centre came out half of it, 11.1, low.

**The laid-out body is Word's box in every case.**
- Its top is the header distance plus the larger of the region-body's margin and the header.
- Where the margin is at least the header distance, that is the larger of the margin and the header's bottom.
- Where it isn't, it is the header's bottom, which Word's "whichever is lower" gives too. The same holds below.
- So only the base was wrong.

**The fix.** docx4j writes the box it aligned to: `docx4j:margin-box="<top> <bottom>"`, points from the page's top,
the document's stated margins.
- The move is the laid-out body less that box: top less top, bottom less bottom, and half the two for `center`.
- `Page` keeps the laid-out body's top and bottom in page coordinates, only at reference-orientation 0, so a rotated
  page moves nothing.
- Without `margin-box`, r88's base, the master's region-body, stays.
- A malformed box: the place as written, with a warning.
- **The test:** `MarginYTestCase.theStatedBoxIsTheBase`, on 1806's page. Its centre moves -19.15 against the stated
  box, -8.0 against the master's.

### 8.7 Drop r89

- **Code:** 60ee4c103.
- **CI's command:** 4205 tests, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.
- **Drop r89** at `~/fop-renderers/r89-CR-045-60ee4c103/`: core sha256 d6616421...; util and events byte for byte
  r88's. 38 hooks.
- **The four corpora's b485 FOs, 556 documents, against r88:** 0 change. They carry no hint.

### 8.8 Gate: PASS, b496 on r89 against b495 (docx4j-cc, 2026-11-14)

- **The builds:** docx4j's writer with `margin-box` on r89, against b495 (r88).
- **Line scores:** 0 movers. Events equal, all 324 probes the same.
- **PDFs** the same apart from the time fields (5361, 11875) and 1806. **1806's watermark is at 99.66 on all four
  pages, against Word's 99.70.** Its box is "51.1 828.25".
- **8785, 6864, 9454, wv51 and wv47:** as on r88.

**Against b493** (r87, no hint):

| document | off before | off now |
|---|---|---|
| 8785 | 5.37 | 0.06 |
| 6864 | 22.19 | 0 |
| 9454's box | 11.6 | 0.37 |
| 1806 | 5.57 | 0.04 |
| wv47-14 | 12.37 | 0.05 |

wv51's margin-relative probes went from 31.65 and 63.25 off to within 0.94 and 1.93, docx4j's own header heights.
