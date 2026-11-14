# CR-045: a positioned shape centred on the margin, resolved against the body as laid out

- **Status:** DESIGN 2026-11-14, reviewed the same day by a Claude Fable 5.1 session, read-only (§7). Its verdict:
  build with changes. Not built.
  - docx4j-cc has staged a Word round, cr083-phase4b-margin (wv51-margin.docx, 23 probes). It covers top, centre,
    bottom and offset, footers, a first page, columns and DrawingML margin anchors.
  - The portfolio submits the round when Jason starts the bridge.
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

## 3. Design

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
