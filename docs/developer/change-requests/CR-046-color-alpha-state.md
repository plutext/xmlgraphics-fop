# CR-046: a colour's alpha is set back, and a stroke's goes to the stroke

- **Status:** BUILT 2026-11-15 on branch `CR-046-color-alpha`, cut from `2.12-docx4j.2` at 66d745d7c, after Fable's
  read-only review (§7). Code 0c569060d, drop r90 (§6.1): 0 change on the 556 corpus documents against r89, and
  docx4j's two probes at Word's. **Gated PASS by docx4j-cc** (b508 on r90 against b507 and b496: 0 movers,
  events equal, §6.2). **MERGED to `2.12-docx4j.2` by fast-forward at 0e3c70a39 on Jason's word ("Merge now"),
  2026-11-15; RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).** b508 on r90 is the fork's baseline.
- **Ordered:** 2026-11-15 by Jason in this session: "draft a CR for the fix, have fable review it, then implement".
  This came after docx4j-cc's report from docx4j CR-083 phase 7.
- **Serves:** Enterprise CR-001 §6.6 item 74, a text colour's alpha staying on for the rest of the page. docx4j-cc
  recorded it on 2026-11-15, with the Fork line this session sent; uncommitted at writing.
- **Capability:** none. This is a fix, not a hook (§4). docx4j's workaround, CR-083 D32, stays either way: it writes
  no alpha on a body run's FO colour.
- **Upstream:** Apache's, since FOP-3091 (FOP 2.8, 2022), and the same on Apache `main` (§2.2). No existing JIRA
  reports it. JIRA draft: `docs/upstream/color-alpha-state.txt`, for Jason.

## 1. The defects

FOP-3091 gave PDF output a colour's alpha. Before the colour operator, `PDFColorHandler.writeAlpha` writes an
ExtGState (`/GSn gs`), but only where the colour's alpha is neither 255 nor 0. It has three faults and two slips.

1. **The alpha is never set back.** Nothing is written for an opaque colour. FOP's IF painter doesn't wrap text, or
   most fills, in `q`/`Q`. So after a transparent colour, every later fill on the page keeps its alpha: text,
   backgrounds, rules and images (§2.1). This is item 74.
2. **A stroke colour's alpha goes to the fill.** The handler writes `ca` (the non-stroking alpha) from the colour and
   `CA` (the stroking alpha) as 1, whether the colour is for fill or for stroke.
   - A translucent border is drawn opaque. So is the outline of simulated bold text, which `PDFPainter` strokes in the
     text colour.
   - The stroke's alpha lands on the fills that follow, within the border's `q`/`Q`.
3. **The PDF profile isn't consulted.** PDF/A-1 and PDF/X-3:2003 forbid transparency
   (`PDFProfile.isTransparencyAllowed`), but the handler still writes `/ca` below 1. The file then breaks the profile
   it claims (ISO 19005-1 §6.4). FOP's SVG painter checks the profile (`PDFGraphics2D.applyAlpha`); this path doesn't.
4. **A slip: only two colour spaces write alpha.** Only the sRGB and DeviceCMYK paths write it, each its own way:
   - The sRGB path reads the `alpha` flag. The flag is the caller's way of saying "I apply alpha myself":
     `PDFGraphics2D` passes false and writes its own `gs` first.
   - The CMYK path ignores the flag. So a CMYK colour with alpha in an SVG gets a second ExtGState, and a stroke's
     `CA` goes back to 1.
   - The ICC-based, Separation and Lab paths write none. So under any fix for fault 1 inside the per-space paths, an
     opaque ICC colour after a transparent one would not set the alpha back. Fable caught this (§7).
5. **A slip: the alternative's alpha is used.** A colour with alternatives (`fop-rgb-icc`) takes its alpha from the
   alternative drawn, not from the colour. FOP's parser gives the alternative the fallback's alpha as a float, so the
   two can differ by one step: 128 against 127, measured by Fable.

PostScript and AFP handle a transparent colour only for a rectangle fill (`PSPainterUtil.drawTransparency`, AFP's),
each fill self-contained. That is from reading their code, not measured.

## 2. Measured

Reproducer: `docs/upstream/repro/FOP-color-alpha-state.fo`, base-14 fonts, no configuration.

### 2.1 The fork, r89

The content stream, page 1:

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
- " AFTER plain", the next block's text, and the black background's fill: (101, 101, 101), which is 60% black. This
  matches docx4j-cc's reading of wb50-02: 101 against Word's 0.
- The green background: (101, 255, 101).
- The border at alpha 128: (0, 0, 254), drawn opaque where about (127, 127, 255) is due.
- An image (Fable's measurement): the same JPEG drawn before and after a translucent run has its darkest pixel at
  (20, 32, 19) and (114, 121, 113).

docx4j's own FOs, as written before D32 (`fo-pre-d32/`, from docx4j-cc), have the same leak on page 2 (wb50-02 and
wb91-02). The words of the paragraph after the heading's transparent run are at 101: "Plain words before the
effect", then, after the second run, "it, and plain words after it". Word's are at 0.

Under `-pdfprofile PDF/A-1b`, with an embedded font, the ExtGStates are still `/ca .6` and `/ca .5019608`. No veraPDF
is installed here, so this rests on ISO 19005-1 §6.4 ("the value of CA and ca shall be 1.0"), not a validator.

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

## 3. The design, as built

### 3.1 The painting state tracks the alpha

- `PDFPaintingState`'s `PDFData` gains `fillAlpha` and `strokeAlpha`, both 1 at a page's start.
- `PDFData.clone()` copies them, so `save()` pushes them and `restore()` pops them, as PDF's `q` and `Q` do. Apache's
  slip in that method, `obj.backPaint = this.paint`, is left alone: it isn't this CR's.
- Two methods: `getAlpha(boolean fill)`, and `setAlpha(float, boolean fill)`, which returns whether the value changed.
  This mirrors `setColor`.
- **Every `q` and `Q` passes through the state.** The PDF renderer writes them only in `PDFContentGenerator`'s
  `saveGraphicsState`, `restoreGraphicsState` and `restoreGraphicsStateAccess`, which save and restore the state.
  Nothing calls `restoreGraphicsState(false)`. A new generator, with a fresh state, is made per page
  (`PDFDocumentHandler.startPage`).
- **The only other `gs` writer is `PDFGraphics2D.applyAlpha`**, for SVG and fop/CR-043's effects. The image
  handlers' own `q`/`Q` confines its output (`PDFImageHandlerSVG`, `PDFImageHandlerGraphics2D`). `PDFGraphics2D`
  shares the generator's painting state but records nothing in it, so the tracked alpha after the handler's `Q` is
  the one before its `q`.
- A `gs` inside `BT`/`ET` is legal (ISO 32000-1 Table 51), and FOP already wrote one there.

### 3.2 One alpha per colour, written as a change

- **One place:** `establishColor` calls `writeAlpha` once, first, from the colour itself, under the `alpha` flag. It
  is no longer called from the sRGB and CMYK paths. So every colour space (sRGB, CMYK, ICC-based, Separation, Lab) is
  drawn at the colour's alpha, and every one sets it back. That covers slips 4 and 5.
- **A state for the IF painter:** `PDFColorHandler` gains a constructor taking the `PDFPaintingState`, and
  `PDFContentGenerator` passes its own. The two-argument constructor stays, for `PDFGraphics2D` and
  `PDFDocumentGraphics2D`, which have no state.
- **The value:** `alpha / 255` for 1 to 254, else 1. Alpha 0 stays opaque, as FOP-3091 drew it. `PDFGraphics2D`
  instead draws nothing at alpha 0, an inconsistency left as Apache's.
- **With a state:** a `gs` is written only when the value differs from the state's alpha for this operator, and then
  recorded. An opaque colour after a transparent one writes `ca 1` back. A run of colours at one alpha writes one
  `gs`.
- **Without a state:** as before, a `gs` only for a value below 1, since those callers paint inside their own
  `q`/`Q`.
- **The dictionary:** the operator's key (`ca` for a fill, `CA` for a stroke) carries the new value. The other key
  carries the state's current value, or 1 without a state.
  - So a fill at 0.4 is `/ca 0.4 /CA 1.0`, which `PDFPainterTestCase.testAlphaColor` pins and which is unchanged.
  - `makeGState(vals, PDFGState.DEFAULT)` still finds an equal dictionary already made, so the opaque one is made
    once per document. Fable checked the reuse: an existing dictionary that lacks a key can match only where the
    wanted value for that key is 1, which is then the tracked value. That's safe.
- **The record is taken at call time.** The public `updateColor(Color, boolean, StringBuffer)` and
  `setColor(Color, boolean, PDFStream)` record the alpha when called. A caller that buffered the code and dropped
  it, or wrote it to another stream, would leave the state wrong. Every caller in the tree passes `null` or the page
  stream.

### 3.3 A stroke's alpha goes on the stroke

This follows from §3.2: for a stroke colour the key is `CA`. A translucent border is drawn at its alpha. Simulated
bold's outline is drawn at the text's alpha. No fill picks up a stroke's alpha.

### 3.4 A profile that forbids transparency

Where `getDocument().getProfile().isTransparencyAllowed()` names a profile (PDF/A-1, PDF/X-3:2003), the colour's alpha
is taken as 1 before the comparison. So no `ca` or `CA` below 1 is written, and the colour is drawn opaque.

**The report.** The document handler gives each page's generator one listener
(`PDFColorHandler.TransparencyIgnoredListener`). It fires the new WARN event `PDFEventProducer.transparencyIgnored`
the first time, once per document. Without a listener, the handler logs its first case.

**Why ignore, not fail:** this is FOP's choice for vector content. `PDFGraphics2D` ignores an SVG's alpha and fires
`SVGEventProducer.transparencyIgnored`. A bitmap's alpha can't be dropped without changing the image, so
`ImageRenderedAdapter` and `ImageRawPNGAdapter` throw `TransparencyDisallowedException` instead. Fable advised the
event over the draft's log line, and its once-per-document flag on the document handler rather than the per-page
colour handler (§7). Failing the document instead is Jason's call (§8).

**What Word does,** measured 2026-11-15:
- **Word's ordinary PDF** of wb50 writes, before the run, `/GS16 gs` (`/ca .6`), and after it `/GS10 gs` (`/ca 1`) to
  set it back. Each dictionary carries only the key it changes, with `/BM /Normal`. That is §3.2's pattern.
- **Word 365's "PDF/A compliant"** save, which Jason made from the same docx (`wb50-body-effects-word365-pdfa.pdf`
  in the bridge's `portfolio/wb50-body-effects/`), writes **PDF/A-3a** (`pdfaid:part` 3, conformance A, output intent
  sRGB), not PDF/A-1. Page 2 is drawn exactly as in the ordinary PDF: `ca .6`, then `ca 1` back. PDF/A-2 and PDF/A-3
  allow transparency.
- **The fork under those profiles:** `isTransparencyAllowed` forbids transparency only for PDF/A-1 and
  PDF/X-3:2003, so r90 does what Word does. The reproducer under `-pdfprofile PDF/A-2b` and `PDF/A-3b` writes
  `/ca .6`, `/ca 1` back and the border's `/CA .5019608`, with no warning. Under PDF/A-1b it writes none, with one
  warning.
- **So Word gives no rule for PDF/A-1,** since it doesn't write it.

### 3.5 What doesn't change

- Layout: nothing.
- A page that sets no alpha: its stream byte for byte, since no `gs` is written while the value is 1 and the state's
  is 1.
- `PDFGraphics2D` (SVG, fop/CR-043's effects): the same, except a CMYK colour's alpha. It is no longer written by the
  handler, which had set a stroke's `CA` back to 1. Within one SVG, `PDFGraphics2D.applyAlpha` writes only non-opaque
  values, so it has the same never-set-back leak among its own shapes. That leak is Apache's, it is confined by the
  image handler's `q`/`Q`, and it is out of scope here.
- PostScript, AFP, PCL, Java2D and the IF: untouched.

## 4. Why no capability

docx4j's D32 stays whichever renderer it runs on: on the fork its painter draws the run at its alpha, and Apache FOP
2.12 has the leak. So docx4j has nothing to switch on. A capability can be added later if docx4j wants to write
alpha colours elsewhere (shading, borders) and needs to know the renderer sets them back.

## 5. Tests

`ColorAlphaStateTestCase` (new, eight tests), through `PDFPainter` on a `PDFDocumentHandler`:
- An opaque fill after one at 0.4: two `gs`, the second `/ca 1.0 /CA 1.0`.
- Two fills at 0.4: one `gs`. Opaque fills alone: none.
- A line at alpha 128: `/ca 1.0 /CA 0.5019608`. An opaque fill after the line's `Q` writes nothing.
- Save and restore:
  - an alpha set inside `saveGraphicsState`/`restoreGraphicsState` is not written back after the `Q`;
  - one set before the `q` is not written again after it;
  - `PDFPaintingState` carries both alphas through `save`/`restore`.
- An ICC-based grey after a fill at 0.4 writes `ca 1` (slip 4).
- A `ColorWithAlternatives` at 128 with a CMYK alternative at 0.4 is written at 128's alpha (slip 5).
- Under PDF/A-1b: no `gs`, and one `transparencyIgnored` event for two transparent fills.
- End to end, an FO rendered uncompressed:
  - a `gs` setting `/ca 1.0 /CA 1.0` comes between the transparent run and the plain text after it;
  - the border's dictionary is `/ca 1.0 /CA 0.5019608`.

`PDFPainterTestCase.testAlphaColor` passes unchanged.

## 6. The gate

### 6.1 Drop r90, measured here

- **The drop:** code 0c569060d, at `~/fop-renderers/r90-CR-046-0c569060d/`. The core jar's sha256 is
  86292050...cdd92a; the events and util jars are byte for byte r89's.
- **CI's command:** 4213 tests, 0 failures (5 skipped), checkstyle 0, spotbugs 0.
- **The corpus:** the 556 corpus documents (the four corpora's b485 FOs) through RenderFo on r90 against r89, all
  exit 0, the renderer line the fork's with its 38 hooks.
  - Glyphs, page counts and overflow events: 0 documents changed.
  - Two documents write a `gs`, from SVG. Their `gs` operators and dictionaries are r89's.
  - Decompressed (`mutool clean -d`), every PDF is r89's byte for byte, but for the dates and the `/ID`.
- **The probes:** docx4j's FOs as written before D32, rendered through FOP's command line.
  - On page 2 of wb50 and wb91, the plain words after the transparent runs are at 0, Word's (101 on r89). The runs
    are still at their alpha: (216, 101, 101) for wb50's red and (254, 217, 101) for wb91's gold.
  - No other page changes: of wb50's 25 pages and wb91's 5, painted at 50 dpi, only page 2 differs from r89.
- **The reproducer:**
  - The stream writes `/GS2 gs` (`/ca 1 /CA 1`) before " AFTER plain". The border's dictionary is
    `/ca 1 /CA .5019608`.
  - Painted, the text after the run, the next block and the black background are at 0, and the green background is
    (0, 255, 0). The border is (126, 126, 254), its 50% (before: opaque).

Tools: `~/fop-session-tools/2026-11-15-cr046/` (README there).

### 6.2 docx4j-cc's gate: PASS

2026-11-15, b508 against b507 and b496:
- **b508:** docx4j as in b507 (CR-083 D31 to D33, uncommitted there) on r90. The core sha256 was checked; the events
  and util jars are r89's.
- **Against the control b507,** the same docx4j on r89: 0 movers, every event count equal. Against b496: the same.
- **Independently,** docx4j's pre-D32 wb50 FO through FOP's command line: page 2's plain words darkest 101 on r89, 0
  on r90.

Recorded in the Enterprise register's attempts.md, uncommitted there. **b508 on r90 is the fork's baseline once
merged.**

## 7. Review

Fable reviewed the draft (7cfe0348c) read-only on 2026-11-15, reading the code and rendering the reproducer with
r89's jars. Its findings, and what was done with each:

- **The state tracking is sound,** on two conditions the draft didn't state. Both are now in §3.1 and §3.2:
  - the alpha fields must be copied in `PDFData.clone()`;
  - `PDFGraphics2D`'s `gs` writes are confined by the image handler's `q`/`Q`, not its own.

  Fable traced every `q`/`Q` and `gs` writer on the page stream. It found no `restoreGraphicsState(false)` caller,
  and the bare `getState().save()` in `PDFImageHandlerSVG` paired inside the handler's `q`/`Q`. Marked content,
  layers and links touch no graphics state.
- **The dictionary rule and `makeGState`'s reuse are sound** (§3.2).
- **A hole in the draft:** the ICC, Separation and Lab paths write no alpha, so under the draft's design they would
  never set it back either, and item 74 would stay for them. Done: `writeAlpha` is hoisted into `establishColor`,
  from the original colour, under the flag. That also took slip 4's CMYK flag and slip 5's alternative alpha.
- **The profile rule:** an event, not a log line or a throw, since a colour is vector content. And "once per
  document" can't live on the colour handler, which is made per page. Done as Fable advised (§3.4).
- **Images are affected by `ca`:** measured (§2.1).
- **Tests:** a stroke, PDF/A, an ICC colour after a translucent fill, and an alternative whose alpha differs by a
  step. All four are in §5.
- **API:** compatible. The two-argument constructor stays, `establishColor`'s signature is unchanged, and
  `writeAlpha` and `PDFData` are private. No subclass of either class is in the tree.

## 8. Decided, and open for Jason

- **The profile rule (§3.4): decided 2026-11-15,** after Word's PDF/A-3a reading: "Ignore + warn". Under PDF/A-1 and
  PDF/X-3:2003 the alpha is dropped, with the event once per document, as built.
- **Open:** the upstream branch (`FOP-color-alpha-state` in `../fop-upstream-wt`, cut against `main`) and the JIRA. The text
  is drafted; filing needs his OK.
