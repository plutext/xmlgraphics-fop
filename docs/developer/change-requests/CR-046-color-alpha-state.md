# CR-046: a colour's alpha is set back, and a stroke's goes to the stroke

- **Status:** DRAFT 2026-11-15, for Fable's review (§7), then the build on branch `CR-046-color-alpha`, cut from
  `2.12-docx4j.2` at 66d745d7c.
- **Ordered:** 2026-11-15 by Jason in this session: "draft a CR for the fix, have fable review it, then implement".
  This came after docx4j-cc's report from docx4j CR-083 phase 7.
- **Serves:** Enterprise CR-001 §6.6 item 74, a text colour's alpha staying on for the rest of the page. docx4j-cc
  recorded it on 2026-11-15, uncommitted at writing.
- **Capability:** none. This is a fix, not a hook (§4). docx4j's workaround, CR-083 D32, stays either way: it writes
  no alpha on a body run's FO colour.
- **Upstream:** Apache's, since FOP-3091 (2022), and the same on Apache `main` (§2.2). No existing JIRA reports it.
  JIRA draft: `docs/upstream/color-alpha-state.txt`, for Jason.

## 1. The defects

FOP-3091 gave PDF output a colour's alpha. `PDFColorHandler.writeAlpha` writes an ExtGState (`/GSn gs`) before the
colour operator, but only where the colour's alpha is neither 255 nor 0. It has three faults and one slip.

1. **The alpha is never set back.** Nothing is written for an opaque colour. FOP's IF painter doesn't wrap text, or
   most fills, in `q`/`Q`. So after a transparent colour, every later fill on the page keeps its alpha: text,
   backgrounds, rules and images. This is item 74.
2. **A stroke colour's alpha goes to the fill.** The handler writes `ca` (the non-stroking alpha) from the colour and
   `CA` (the stroking alpha) as 1, whether the colour is for fill or for stroke. So a translucent border, or the
   outline of simulated bold text, is drawn opaque. And its alpha lands on the fills that follow, within the
   border's `q`/`Q`.
3. **The PDF profile isn't consulted.** Under PDF/A-1 or PDF/X-3:2003, which forbid transparency
   (`PDFProfile.isTransparencyAllowed`), the handler still writes `/ca` below 1. The file then breaks the profile it
   claims, ISO 19005-1 §6.4. FOP's SVG painter checks the profile (`PDFGraphics2D.applyAlpha`); this path doesn't.
4. **The slip:** the DeviceCMYK path calls `writeAlpha` without reading the `alpha` flag. The flag is the caller's
   way of saying "I apply alpha myself": `PDFGraphics2D` passes false and writes its own `gs` first. So a CMYK colour
   with alpha in an SVG gets a second ExtGState from the handler, which sets `CA` back to 1 for a stroke.

The ICC-based, Separation and Lab paths write no alpha at all. That is a limit, not a fault of this CR's. PostScript
and AFP handle a transparent colour only for a rectangle fill (`PSPainterUtil.drawTransparency`, AFP's), each fill
self-contained. That is from reading their code, not measured.

## 2. Measured

Tools: `docs/upstream/repro/FOP-color-alpha-state.fo` (§2.3), base-14 fonts, no configuration.

### 2.1 The fork, r89

Its content stream, page 1:

```
BT
/F1 12 Tf
1 0 0 -1 0 10.266 Tm [(BEFORE plain )] TJ
/GS1 gs                                    % ca .6, CA 1
0.7529 0 0 rg
1 0 0 -1 81.36 10.266 Tm [(TRANSPARENT)] TJ
0 g                                        % black again, and no gs back
1 0 0 -1 170.7 10.266 Tm [( AFTER plain)] TJ
1 0 0 -1 0 24.666 Tm [(NEXT block plain black)] TJ
ET
...
/GS2 gs                                    % ca .502, CA 1, for a border colour at alpha 128
0 0 1 RG
```

Painted with `mutool draw` at 72 dpi, the darkest pixel (0 black, 255 white):
- "BEFORE plain": (0, 0, 0).
- " AFTER plain", the next block's text and the black background's fill: (101, 101, 101), which is 60% black. This
  matches docx4j-cc's reading of wb50-02, 101 to Word's 0.
- The green background: (101, 255, 101).
- The border at alpha 128: (0, 0, 254), drawn opaque where (127, 127, 255) is due.

Under `-pdfprofile PDF/A-1b`, with an embedded font, the document's ExtGStates are still `/ca .6` and
`/ca .5019608`. No veraPDF is installed here, so this rests on ISO 19005-1 §6.4 ("the value of CA and ca shall be
1.0"), not a validator.

### 2.2 Apache main

The worktree's build of `main` 1301bcf74 writes the same stream and paints the same pixels.
`PDFColorHandler`, `PDFContentGenerator` and `PDFPaintingState` are the same in the fork and on `main` fef45a4e4.

### 2.3 Reach

- **The corpora:** none of the 556 b485 FOs (four corpora) writes a colour with alpha. Every colour in them is
  `#RRGGBB` or `rgb(...)`.
- **The survey:** docx4j-cc counts 130 of 1,190,081 documents with a body run carrying a transparent solid fill.
  docx4j's D32 keeps those runs' FO colours opaque.
- **So:** the change is inert on docx4j's output today. It matters for any FO that writes an alpha colour, which is
  FOP's documented `#RRGGBBAA` syntax since FOP-3091.

## 3. The design

### 3.1 The painting state tracks the alpha

- `PDFPaintingState` keeps the fill alpha (`ca`) and the stroke alpha (`CA`) last set by `gs`, both 1 at a page's
  start, in its `PDFData`.
- `save()` copies them, and `restore()` pops them. So they follow `q`/`Q` as PDF's own graphics state does.
- Two methods: `getAlpha(boolean fill)`, and `setAlpha(float, boolean fill)`, which returns whether the value changed.
  This mirrors `setColor`.
- Every `q` and `Q` the PDF renderer writes goes through `PDFContentGenerator.saveGraphicsState` and
  `restoreGraphicsState`, which save and restore the state. There's no `restoreGraphicsState(false)` caller, and a
  new generator, with a fresh state, is made per page (`PDFDocumentHandler.startPage`).
- On the page stream, `PDFColorHandler` is the only writer of `gs`. SVG and the text-effect painter (fop/CR-043)
  draw through `PDFGraphics2D`, inside their own `q`/`Q`.

### 3.2 The handler writes the change, both ways

- `PDFColorHandler` gains a constructor taking the `PDFPaintingState`. `PDFContentGenerator` passes its own. The
  two-argument constructor stays, for `PDFGraphics2D` and `PDFDocumentGraphics2D`, without a state.
- `writeAlpha(color, fill, buffer)` takes the alpha the colour asks for: `alpha / 255` for 1 to 254, else 1. Alpha
  0 stays opaque, as FOP has drawn it since FOP-3091.
- **With a state:** it writes a `gs` only when that value differs from the state's alpha for this operator, and
  then records it. An opaque colour after a transparent one writes `ca 1` back. A run of colours at one alpha
  writes one `gs`.
- **Without a state:** as today, a `gs` only for a value below 1. Those callers paint inside their own `q`/`Q`.
- **The dictionary:** the changed key (`ca` for a fill, `CA` for a stroke) carries the new value, and the other key
  carries the state's current value (1 without a state). So a fill at 0.4 gives `/ca 0.4 /CA 1.0`, the dictionary
  `PDFPainterTestCase.testAlphaColor` pins today. `makeGState(vals, PDFGState.DEFAULT)` still finds an equal
  dictionary already made, so the opaque one is made once per document.

### 3.3 A stroke's alpha goes to the stroke

This falls out of §3.2: for a stroke colour the changed key is `CA`. A translucent border is drawn at its alpha.
Simulated bold's outline, which `PDFPainter` strokes in the text colour, is drawn at the text's alpha, and no fill
picks up a stroke's alpha.

### 3.4 The CMYK path reads the flag

`establishDeviceCMYK` takes the `alpha` flag and calls `writeAlpha` only when it is true, as the sRGB path does.
`PDFContentGenerator` passes true, so the IF painter's CMYK colours keep their alpha. `PDFGraphics2D` passes false
and keeps its own `applyAlpha`.

### 3.5 A profile that forbids transparency

Where `getDocument().getProfile().isTransparencyAllowed()` names a profile (PDF/A-1, PDF/X-3:2003), the colour's
alpha is taken as 1, so the colour is drawn opaque and no `ca`/`CA` below 1 is written. The handler logs one warning
per document naming the profile, through its own `log`.

That is the SVG painter's choice: it ignores the alpha and fires `transparencyIgnored`. The other choice is the
image adapters', which throw `TransparencyDisallowedException` through `verifyTransparencyAllowed`. A text colour's
alpha seems too slight a cause to fail a document. The handler has no user agent, so it can't fire an event without
a new parameter. A log line keeps the change small. Fable's view is asked for (§7).

### 3.6 What doesn't change

- Layout: nothing.
- Opaque colours on a page that never set an alpha: the same stream byte for byte. The check is a float comparison
  against 1.
- `PDFGraphics2D` (SVG, fop/CR-043's effects): the same, but for §3.4's CMYK stroke.
- PostScript, AFP, PCL, Java2D and the IF: untouched.

## 4. Why no capability

docx4j's D32 stays whichever renderer it runs on: on the fork its painter draws the run at its alpha, and Apache FOP
2.12 has the leak. So docx4j has nothing to switch on. A capability can be added later if docx4j wants to write
alpha colours elsewhere (shading, borders) and needs to know the renderer sets them back.

## 5. Tests

- **`PDFPainterTestCase`:**
  - `testAlphaColor` stays as it is.
  - New: a fill at 0.4 then an opaque fill gives two `gs`, the second `/ca 1.0 /CA 1.0`.
  - New: two fills at 0.4 give one `gs`.
  - New: a stroke at 0.5 gives `/ca 1.0 /CA 0.5`.
  - New: an alpha set inside `saveGraphicsState`/`restoreGraphicsState` is not written back after the `Q`. An alpha
    set before the `q` and still in force after the `Q` is not written again.
  - New: under PDF/A-1b no `gs` is written.
- **`PDFPaintingState`:** a unit test that `save`/`restore` carry both alphas.
- **End to end:** the reproducer FO rendered to PDF, the content stream's `gs` operators and their dictionaries read
  back. The opaque text after the transparent run is preceded by an opaque `gs`, and the border's dictionary has
  `CA` below 1.
- **Regression:** the full `fop-core` suite and CI's command (`mvn -B package checkstyle:check spotbugs:check`).

## 6. The gate

- **Corpus:** the 556 corpus documents (the four corpora's b485 FOs) through RenderFo on the drop against r89. They
  write no alpha (§2.3), so every page's glyphs and content streams should be the same.
- **The probe:** docx4j's FO for wb50-02 with the alpha still written (before D32), from docx4j-cc. The line's plain
  words should come back at Word's 0, and the transparent run at its alpha.
- **docx4j-cc's control gate**, against b496 on r89. Expected: 0 movers and events equal.

## 7. Review

To be filled from Fable's read-only review.

## 8. Open for Jason

- The profile rule (§3.5): drop and warn, or fail as images do.
- The upstream branch (`FOP-color-alpha-state` in `../fop-upstream-wt`, cut against `main`) and the JIRA. The text
  is drafted; filing needs his OK.
