# CR-043: text effects on body text, painted by the consumer through a callback

- **Status:** BUILT 2026-11-14 on branch `CR-043-text-effects`, cut from `2.12-docx4j.2` at 45687e5c7: code
  c53ccc6a7 and 55f0e39f5, drop r85 (§9.6). **Control gate PASS** (b482 on r85 against b481, docx4j-cc, §9.7) and
  **MERGED to `2.12-docx4j.2` by fast-forward at a3a0ceb10** on Jason's word ("Merge now"), before docx4j's step 2;
  RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). b482 on r85 is the fork's baseline.
  - Drafted the same day, and docx4j-cc agreed the draft (§6).
  - Then docx4j's round (cr083-phase5, 88 probes) corrected it, and the build follows the round (§9).
  - **§9 is the design as built.** Where §3 differs, §9 holds.
- **Ordered:** 2026-11-14 by Jason in this session ("do CR-043").
- **Requested:** 2026-11-14 by docx4j-cc, for docx4j CR-083 phase 5 (WordArt effects on body text), which Jason
  started there ("commence phase 5"). It is a request to draft from docx4j's committed design:
  - CR-083 §6 phase 5, the "Designed 2026-11-14" bullet;
  - §8 D20 to D22 (D20 revises D3);
  - §10, the fork bullet;
  - `CR-083-notes/phase5-findings.md` §1.1, §2 and §4.

  All read in `../docx4j` at VERSION_17_3_7 7304f27b5. Building needs Jason's word here.
- **Serves:** docx4j CR-083 phase 5 (registry `docx4j/CR-083.5`, which depends on this) and Enterprise CR-001 §6.6
  item 70, added 2026-11-14 (§7).
- **Capability:** `text-effects`, the thirty-seventh. A docx4j that has it writes the attributes and sets the
  painter. Against a fork without it, docx4j writes neither.
- **Upstream:** none. The hook is docx4j's own: an id the fork passes on, a callback, and invisible text. A FOP user
  could use invisible text and the artifact draw, but there is no sign anyone has asked.

## 1. What docx4j asks

From docx4j-cc's message of 2026-11-14 and CR-083 §10:

1. A capability `text-effects`, advertised as `word-layout` is.
2. `docx4j:effect-room` (above and below, in points) on a run's inline, added in `WordLineLayoutManager.wordLine` to
   the span's ascent and descent before the line takes the maximum.
   - Exact spacing gives no room.
   - Under atLeast spacing and auto spacing's multiple, the round (cr083-phase5) decides two things: whether slack
     absorbs the room, and whether the factor applies to it.
3. `docx4j:text-effect` (an id) on the run's innermost inline, copied onto the run's `TextArea`. `IFRenderer.renderText`
   hands it to the painter.
4. A text-effect painter, found per render through the `FOUserAgent`. It is not set on a shared `FopFactory`, which
   `FORendererApacheFOP` reuses across conversions and threads.
   - **Called** for each text area with an id: under its text, after its background, and over it.
   - **Given:**
     - the glyph ids;
     - their positions as the fork sets them (dx, dp, letter and word spacing, the hyphen);
     - the font and the size;
     - any simulated bold or italic;
     - the span's box: its pitch split by the ascent share, on Word's 0.24pt grid.
   - **Returns** an SVG document and a rectangle. The fork draws them with `IFPainter.drawImage(Document, Rectangle)`
     as an artifact, not as a Figure.
5. Text rendering mode 3 (invisible) where the painter says it drew the glyphs:
   - in PDF, inside the text object `drawText` opens;
   - in Java2D, by skipping the fill;
   - in the IF serializer, as an attribute on `<text>`.

   Mode 2 stays an option for a solid outline over a solid fill, decided by the gate's PDF sizes.
6. A run split into several text areas on one line (by a tab, a font fallback or a hyphen). Its gradient frame is
   either the enclosing `InlineParent`'s rectangle or the union of that line's areas with the id. The round says
   which.

## 2. What the fork has: docx4j's reading, checked

I read docx4j's §2 against `2.12-docx4j.2` at e06e12a37 (the tree is unchanged since). Most of it holds. Four points
are corrected or added here.

- **Glyph ids: the PDF painter's are the subset's, not the file's.** `PDFPainter.drawTextWithDX` maps each character
  through `font.mapCodePoint` (`PDFPainter.java:580`).
  - Under subset embedding, FOP's default, `MultiByteFont.mapCodePoint` returns `cidSet.mapCodePoint(...)`
    (`MultiByteFont.java:438`). That is the subset's selector (`CIDSubset.java:104`), and calling it also adds the
    glyph to the subset.
  - The file's glyph id is `MultiByteFont.findGlyphIndex(cp)` (`MultiByteFont.java:258`). It is public and changes no
    state.
  - So the fork hands the painter `findGlyphIndex`'s ids. Those are what `java.awt.Font.createGlyphVector(frc, int[])`
    draws from the same file (CR-083 D4).
  - With FOP's ids, docx4j would have drawn the wrong glyphs wherever a font is subset, which is nearly everywhere.
- **The artifact needs no new painter method.** `PDFPainter.drawImage(Document, Rectangle)` (`PDFPainter.java:366`)
  marks the image by the IF context's structure element:
  - with none, `PDFLogicalStructureHandler.addImageContentItem(null)` returns its `ARTIFACT`
    (`PDFLogicalStructureHandler.java:173`);
  - `PDFImageHandlerSVG` then wraps the drawing in `/Artifact BMC` (`PDFImageHandlerSVG.java:158`);
  - `addStructTreeBBox` skips an artifact.

  So the fork resets the structure element around the effect's draw and re-establishes the text's afterwards.
  `IFRenderer.renderText` sets the text's element at line 1049, after the background and before the words. The text
  keeps its Span and ActualText.
- **Simulated bold writes its own `2 Tr`.** `PDFPainter.startSimulateStyle` (`PDFPainter.java:621`) strokes a bold
  triplet on a face that isn't bold with a raw `2 Tr` and a line width, and `endSimulateStyle` writes `0 Tr`. Both
  bypass `PDFTextUtil`'s mode tracking.
  - Under mode 3 that stroke must be skipped. Otherwise the invisible text is drawn filled and stroked over docx4j's
    paths.
  - The painter is told the bold is simulated and draws it itself.
  - Likewise `drawSVGText` (`PDFPainter.java:520`, a font with an SVG table) must not draw when the text is invisible.
- **The painter's type must be JDK types only.**
  - docx4j calls the fork's setters by reflection: `WordLayoutCustomizer.java:636` calls
    `setWordLayoutFontMetrics(BiFunction)`, so that its classes still load against Apache FOP.
  - `setWordLayoutFontMetrics`'s javadoc says "JDK types only" for that reason.
  - A painter interface of the fork's own would break that, so the painter is JDK-typed (§3.4; agreed with
    docx4j-cc, §6).
- Also seen:
  - `XMLRenderer` writes every area's foreign attributes (`transferForeignObjects`, `XMLRenderer.java:263`). So
    docx4j's first pass, an area tree, will carry `docx4j:text-effect` on its `<text>` elements.
  - `AreaTreeParser` doesn't read a text area's foreign attributes back. That matters only to an area tree rendered
    later (`-atin`).
  - docx4j's line numbers in `wordLine` are one off on this tree:
    - the maxima are at 1365 and 1366;
    - atLeast at 1425;
    - auto's leading at 1433.

## 3. Design (as drafted; §9 as built)

### 3.1 The capability

`Docx4jFop.TEXT_EFFECTS = "text-effects"`, the thirty-seventh, in the README's hooks table. A docx4j that has it:
- writes `docx4j:text-effect` and `docx4j:effect-room`;
- sets the painter on each conversion's `FOUserAgent`.

Against a fork without the capability it does neither, and drops the effects as today, keeping the solid fill.

### 3.2 The room (`docx4j:effect-room`, Word mode)

`WordLayoutElementMapping.EFFECT_ROOM = "effect-room"`: two lengths, above and below, in points. They are read off
the innermost inline as `docx4j:font` is (`innermostForeignAttribute`).

In `wordLine` each run's room is kept apart from its box:
- The line's plain ascent and descent are measured as today.
- Beside them, the largest `alt + above` and `(pitch - alt) + below` over the line's runs.
- The plain values go through `declaredBaselineLine` and the label rule (`fullSizeLine`, `labelExtra`) unchanged.
- The line then takes whichever is larger, the corrected value or the run's reach:
  `ascent = max(ascent, maxAltPlusAbove)`, and likewise below.

The result is D22's "added before the maximum", each run's own reach with the line taking the most. Two reasons to
keep the room apart:
- A line holding no room is unchanged, to the bit.
- The declared-baseline correction and the label rule both test whether the line is exactly the declared box. A
  room added into the plain values would turn those tests off for every line with an effect.

Under each spacing rule:
- **Exact:** none. `wordLine` skips the run loop (`WordLineLayoutManager.java:1254`), as D22 decides.
- **AtLeast:** as built, `box = max(ascent + descent, lineHeight)` (1425), so any slack absorbs the room. If the
  round finds Word adds it on top, the room becomes `max(plain box, lineHeight) + excess`. That is a two-line
  change, made when docx4j says.
- **Auto:** as built, the multiple's leading is `box x factor - box` over the box with the room (1433). If the round
  finds Word leaves the room out of the multiple, the leading is taken from the box without it. Also a few lines.

Without Word mode no room is given (D22). The attribute is then ignored.

### 3.3 The id onto the text area (`docx4j:text-effect`)

`WordLayoutElementMapping.TEXT_EFFECT = "text-effect"`. `TextLayoutManager.addMappingAreas`, which makes each
`TextArea`, does the following:
- reads the attribute off the innermost inline that has it. This is the walk `innermostForeignAttribute` makes, from
  the text manager's own parent chain up to the block.
- puts it in the area's foreign attributes (`AreaTreeObject.foreignAttributes`). No new trait.

Both modes: the id doesn't need Word mode, only the room does.

The span's box goes on the same area:
- **In Word mode:** the run's ascent and descent as `wordLine` measures them, before the room. That is its pitch split
  by its ascent share, Word's grid included. The per-run measurement is factored out of `wordLine`'s loop, so that
  the line and the area use one computation.
- **Elsewhere:** FOP's font box (ascender, descender).

Only where the area has an id.

### 3.4 The painter

A setter on `FOUserAgent`, per render, JDK types only. docx4j-cc agreed it on 2026-11-14 (§6, a). docx4j sets it
by reflection, as it sets `setWordLayoutFontMetrics`:

```java
/** docx4j-fo-renderer hook text-effects (fop/CR-043). */
public void setTextEffectPainter(BiFunction<String, Map<String, Object>, Map<String, Object>> painter)
```

**Called** with the run's id and a map, once with `"phase" = "under"` and once with `"over"`.

**Given:**
- `glyphs`: `int[]`, the file's glyph ids (§2), or `null` where the font has none (a single-byte or Type 1 font).
  docx4j reports those and doesn't draw them.
- `x` and `y`: `double[]` in points, each glyph's origin, relative to the area's start on its baseline (y down).
  They come from the same arithmetic as `PDFPainter.drawTextWithDX` and `drawTextWithDP`: the char widths, letter
  spacing, word spacing on adjustable spaces, a fixed-width space as a space, dx and dp. They are applied to the text
  the fork draws, after `StringUtils.processSoftHyphen`, so the hyphen is in it.
- `text`: `String`, that text, in the visual order drawn.
- `font-uri` and `font-name`: the face's embedded file (`CustomFont.getEmbedFileURI`) and its full name.
- `font-size`: points.
- `bold-simulated`: `Boolean`. `italic-shear`: `Double`, 0 or 0.3333. Both from the face's `simulate-style`, as
  `startSimulateStyle` decides them.
- `area`: `Rectangle2D`, the text area's box: its advance across, and its span box (§3.3) down.
- `run-on-line`: `Rectangle2D`, the enclosing inline area's rectangle on the line, which is the run's span across
  every text area of the run on that line.

  Both frames are passed, so that docx4j's painter takes whichever the round says (§1 item 6) and the fork doesn't
  wait on it.
- `color`: the text's colour.

**Returns** `null` when it draws nothing, or a map:
- `svg`: an `org.w3c.dom.Document`;
- `rect`: a `Rectangle2D` in points, relative to the same origin;
- on the `under` call, `glyphs-drawn`: `Boolean`, whether the painter draws the glyphs, so that the fork draws the
  text invisibly.

A map is weakly typed, but it is JDK-only. It can also gain keys later without breaking docx4j's reflection call.

The keys are constants in a new fork class, `org.apache.fop.docx4j.TextEffectKeys`, so that both sides spell them
the same. docx4j copies the strings rather than referencing the class, which Apache FOP lacks.

```java
public final class TextEffectKeys {
    // given to the painter
    public static final String PHASE = "phase";                  // String: PHASE_UNDER or PHASE_OVER
    public static final String PHASE_UNDER = "under";
    public static final String PHASE_OVER = "over";
    public static final String GLYPHS = "glyphs";                // int[]: the font file's glyph ids; null for a
                                                                 //   single-byte or Type 1 face
    public static final String X = "x";                          // double[]: each glyph's origin, pt, from the
    public static final String Y = "y";                          //   area's start on its baseline, y down
    public static final String TEXT = "text";                    // String: the text drawn, in visual order
    public static final String FONT_URI = "font-uri";            // java.net.URI: the face's embedded file
    public static final String FONT_NAME = "font-name";          // String: the face's full name
    public static final String FONT_SIZE = "font-size";          // Double: pt
    public static final String BOLD_SIMULATED = "bold-simulated"; // Boolean
    public static final String ITALIC_SHEAR = "italic-shear";    // Double: 0 or 0.3333
    public static final String COLOR = "color";                  // java.awt.Color: the text's colour
    public static final String AREA = "area";                    // java.awt.geom.Rectangle2D: the text area's
                                                                 //   advance across and span box down, pt
    public static final String RUN_ON_LINE = "run-on-line";      // java.awt.geom.Rectangle2D: the enclosing
                                                                 //   inline's rectangle on the line, pt
    // returned by the painter
    public static final String SVG = "svg";                      // org.w3c.dom.Document
    public static final String RECT = "rect";                    // java.awt.geom.Rectangle2D: pt, same origin
    public static final String GLYPHS_DRAWN = "glyphs-drawn";    // Boolean, on the under call
}
```

The rectangles share the glyphs' origin: the area's start on its baseline, in points, y down.

The FO's attribute names are in `WordLayoutElementMapping`:
- `TEXT_EFFECT = "text-effect"`;
- `EFFECT_ROOM = "effect-room"`;
- `INVISIBLE = "invisible"`, on the IF's `<text>`.

In `IFRenderer.renderText`, for an area with an id and a painter set:
1. the background and borders, as now;
2. the structure element reset, the `under` call, its SVG drawn with `painter.drawImage(Document, Rectangle)`, the
   text's structure element established again;
3. the text, invisible if `glyphs-drawn`. The words are already gathered in `TextUtil` before its flush (line 1070),
   so the glyphs and positions are read from that buffer.
4. the `over` call, drawn the same way;
5. the decorations, as now.

Steps 2 and 4 are skipped when the painter returns `null`. With no painter, or no id, nothing changes.

Each area is drawn whole before the next, so a run's pictures come after the previous run's text. That is Word's
order (phase 5 findings §1.1).

An id with no painter set is FO rendered outside docx4j (D21's cost). The fork draws the text as it is and reports
nothing; docx4j's painter is what finds no table.

### 3.5 Invisible text

An `IFContext` flag, set by `IFRenderer` around step 3 as `setHyphenated` is, and read by each painter's `drawText`:
- **PDF:** inside the text object `drawText` opens, `PDFTextUtil.setTextRenderingMode(TR_INVISIBLE)`, and `TR_FILL`
  for the next text that isn't invisible.
  - `PDFTextUtil` tracks the mode and writes `Tr` only on a change (`PDFTextUtil.java:219`). The mode lasts the text
    object, which spans text areas, so it is set on every `drawText`.
  - The simulated bold's raw `2 Tr` and the SVG-table path are skipped under it (§2).
- **IF serializer:** `docx4j:invisible="true"` on `<text>`. `IFParser.TextHandler` (`IFParser.java:665`) reads it back
  and sets the flag, so an IF rendered later is drawn the same.
  - The effect pictures are in the IF already, as `<image>` elements with their SVG inline and no structure
    reference, so they come back as artifacts.
  - The IF schema under `fop/src/documentation` is documentation only and already lacks `next-is-space`; it gains the
    attribute with the rest.
- **Java2D** (PNG, TIFF, print): the glyph vector isn't drawn.
- **PostScript, AFP, PCL:** the text isn't drawn. None of them has an invisible mode, and none keeps a text layer that
  docx4j reads. Their effect pictures are drawn as in PDF.

  **Known limit** (docx4j-cc accepted it 2026-11-14): in PostScript, AFP and PCL, a run whose glyphs the painter draws
  has no text, only its paths. It can't be searched or copied there.

**Mode 2:** an option for a solid outline over a solid fill, where the painter would draw no glyph paths (D20).
- The fork's half would be a third return key: an outline width and colour, which the PDF painter would draw as
  `2 Tr` with that stroke.
- It is not in the first build. It goes in if the gate's PDF sizes call for it, about half a day then.

## 4. Tests

- **The room:** unit tests on `wordLine`.
  - Auto spacing: a run with room raises its line by the excess over the line's plain ascent and descent. Another
    run's larger plain ascent absorbs it.
  - Exact spacing: none.
  - AtLeast spacing: absorbed by slack, as built.
  - A line with no room is identical to today's. So are its declared baseline and the label rule.
- **The id and the box:** an area tree whose `<text>` carries `docx4j:text-effect` only where the inline does, in
  both modes. In Word mode the span box is the run's `wordLine` measure.
- **The painter:** a test painter returning a small SVG and `glyphs-drawn`.
  - **PDF:** each run's SVG is drawn in the content stream before the run's text, and `3 Tr` is in its text object.
    The next run is back at `0 Tr`. PDFBox extracts the run's text.
  - **Accessibility on:** the SVG is in `/Artifact BMC`, and the text keeps its MCID, its Span and its ActualText
    (hyphenated).
  - **Simulated bold** under mode 3 has no `2 Tr`.
  - **The positions** handed over equal PDFBox's glyph positions, within a millipoint, in four cases: letter
    spacing, a justified line (word spacing), GPOS kerning (dp), and a hyphenated line's end.
  - **The glyph ids** equal the file's cmap ids under subset embedding, a ligature included.
  - **The IF round trip:** IF to PDF gives the same page as straight to PDF.
- **Without a painter or an id:** PDFs byte for byte as today on the existing suite.
- CI's command: `mvn -B package checkstyle:check spotbugs:check`.

## 5. Gate

Two gates, docx4j-cc's.
1. **The fork alone**, docx4j unchanged, against the baseline of the day (b453 on r84 today). docx4j writes no
   attribute and sets no painter, so the pass is 0 movers, every event count equal, and every probe's PDF identical.
2. **docx4j's phase 5 gate**, with its painter, per CR-083 §6 phase 5:
   - the round's probes within phase 3's tolerances;
   - movers only among the corpora's 12 documents with effects, read line by line;
   - their PDF size and render time against b478.

   The room moves lines by design, so that gate's movers are read as the room.

## 6. Questions for docx4j-cc, answered 2026-11-14

docx4j-cc accepted all four of §2's corrections; they go into phase 5 findings §2. Its answers:
1. **The painter's type:** the JDK `BiFunction` with maps, as proposed. docx4j sets it by reflection. The keys are
   constants (§3.4). On a single-byte or Type 1 face, `glyphs` is null and docx4j reports the run and draws nothing.
2. **AtLeast and auto** (§3.2): the room kept apart, `max(plain, alt + above)`, is agreed. It is D22's "added before
   the maximum", and it leaves `declaredBaselineLine` and the list-label rule intact.
   - Built as D22 has it for now: absorbed by atLeast's slack, multiplied by auto's factor.
   - docx4j-cc sends any change once it has read the round (cr083-phase5, wb81).
3. **The frame:** both `area` and `run-on-line` are passed. docx4j's painter picks one once the round is read.
4. **Decorations:** later, and only if the round shows Word paints the underline as the glyphs (probes wb80-17 to
   -19).
5. **Size:** four days, plus half a day for mode 2 if it's wanted. CR-083 §11 changes to match.
6. **Other outputs:** no text in PostScript, AFP or PCL where the painter draws the glyphs is acceptable, recorded as
   a known limit (§3.5).

Still open: render time. Each run with an effect becomes an SVG that Batik builds and `PDFGraphics2D` draws, on every
line the run spans. The gate's render-time numbers on the 12 documents say whether that matters.

## 7. Enterprise CR-001 §6.6

**Item 70 added 2026-11-14** (Enterprise 85031ab), agreed with docx4j-cc. The limitation stands whether or not
this CR is ordered.

It reads: FOP can't draw a text run's outline, gradient or transparent fill, or its shadow, glow or reflection, and
gives such a run no room in its line. docx4j's workaround draws a solid `w14:textFill` as the text's colour (an alpha
as `#RRGGBBAA`, 00 written 01) and drops the rest in PDF (CR-083 phase 5 step 1). The fork's side is this CR.

## 8. Size

About four days, against CR-083 §11's three. docx4j-cc noted the four days, and CR-083 §11 changes to match.
- the room, with its tests: half a day;
- the id and the span box onto the area, with the measurement factored out of `wordLine`: half a day;
- the painter: one and a half days.
  - Covers the setter, the two calls in `renderText`, the artifact draw, the glyph ids and positions, and both frames.
- invisible text in each painter, the serializer and the parser, with simulated bold and the SVG-table path: one
  day;
- the tests above, the README, the capability, CI: half a day.

Two things push it past three:
- the subset's glyph ids (§2);
- the room kept apart from the declared-baseline and label rules (§3.2).

Mode 2, if wanted, is half a day more.

## 9. As built

docx4j-cc read its round, cr083-phase5 (88 probes, Word 365), on 2026-11-14 while the build was under way. Its
corrections are in docx4j's `CR-083-notes/phase5-findings.md` §6. The build follows them.

### 9.1 The room (`WordLineLayoutManager.wordLine`)

- **The run's box** is measured by `runBox`. This is `wordLine`'s per-run code moved into a method of its own,
  unchanged, so that the run's text areas get the same measure (§9.2).
- **Each run's reach** is the run's box plus its `docx4j:effect-room`. The line takes the most above and the most
  below, separately. That is kept apart from the plain line's ascent and descent: those go through
  `declaredBaselineLine` and the list label's rule first. Then the line's ascent is the most of its plain ascent
  (raised by the label) and the reach above, and its descent likewise below.
- **The spacing rules** are as built in the draft. The round measured each one as Word's:
  - **Exact:** no room (wb81: every pitch 24.0).
  - **Auto's multiple** applies to the room (wb81-13: 1.15 measured 22.08, predicted 22.07). The leading below a 24pt
    line at 1.15 is 3.6pt.
  - **AtLeast under the natural height:** the room as at single spacing.
  - **AtLeast with slack:** the line keeps its height, and its baseline moves up by the room below, Word's rule. The
    code puts atLeast's baseline at the line height less the descent, and the room below is in the descent.
- **A raised run** (a superscript) takes the room of its unraised box. Word does (1.92pt above and below at 14pt),
  and the run box already leaves the shift out.
- **An empty paragraph whose mark has an effect** takes the room (3.86pt at 14pt). docx4j has no run to put it on, so
  it writes `docx4j:effect-room` on the `fo:block`. Each line the block lays takes the block's box plus that room.
- **A paragraph of spaces alone** takes none, as in Word. Preserved spaces make no box, so no run is measured.
- **A line without room is not touched.** The room step runs only where a run or the block carries
  `docx4j:effect-room`.
  - The first build applied it wherever the reach exceeded the line, and a reach of 0 exceeded the negative descent
    of `wordLine`'s fallback. That fallback is for a Word box smaller than the block font's ascent with nothing
    measurable on the line.
  - Corpus 6116 and 8236 hold such lines (0.712pt boxes). The first r85, never handed over, moved them 6.8pt; the
    corpus check before the drop caught it (§9.6).
  - `EffectRoomTestCase.aLineWithoutRoomIsNotTouched` pins it: 712 with the gate, 7548 without.

### 9.2 The text areas (`TextLayoutManager`, `WordLineLayoutManager.markTextEffect`)

Each text area of a run whose innermost inline carries `docx4j:text-effect` gets three foreign attributes, all in
the `docx4j:` namespace:
- `text-effect`: the id.
- `span-box`: in Word mode, the run's box as `runBox` measures it. Elsewhere the renderer uses the font's ascender
  and descender.
- `trailing-space`: the width of a space FOP suppressed at the line's break after the area. It is set where the
  area is the last on its line and the next glyph mapping is a space.
  - Word's frame includes that space (wb80-02: the frame to 508.08, the glyphs to 503.1).
  - The painter can't know a space was dropped, so docx4j-cc asked for it.

The area tree XML writes them, as it writes every area's foreign attributes.

**Found in the build, Apache's:** `UnflattenProcessor`, which rebuilds a line's areas for bidi reordering, copied a
text area's traits but not its foreign attributes. So any reordered line lost its ids, and right-to-left text never
reached the painter. It now copies them. Stock FOP puts no foreign attributes on text areas, so for stock FOP this
changes nothing.

### 9.3 The painter (`IFRenderer`, `TextEffectPainting`, `TextEffectKeys`)

**Groups, not areas** (the round, wb80-12, -13, wb82-23 to -25): Word's frame and pictures are one per run, per line,
per font. A run's part on a line spans:
- a tab;
- soft hyphens;
- the line-end hyphen;
- trailing spaces.

A font fallback starts a part of its own. So the painter is called once per group: the text areas of one inline on
one line, with one id and one font, consecutive except for leaders and spaces between them.
- **Under** is called when the group's first area is drawn, after its background and before its text. Its
  glyphs, positions and frame cover the whole group, gathered ahead from the later areas the way `renderWord` and
  `renderSpace` gather them.
- **Over** is called after the group's last area's text.
- A run's highlight is its `fo:inline`'s background, which the renderer draws before the inline's children, so
  before the picture, as in Word (wb80-20).

**The keys** (`org.apache.fop.docx4j.TextEffectKeys`). FRAME replaces the draft's AREA and RUN_ON_LINE.

Given:
- PHASE: `under` or `over`.
- GLYPHS: the font file's ids, from `findGlyphIndex`; null for a single-byte or Type 1 face.
- X and Y: each glyph's origin in points from the group's start on its baseline, y down.
- TEXT.
- FONT_URI, FONT_NAME, FONT_SIZE.
- BOLD_SIMULATED, ITALIC_SHEAR.
- COLOR.
- RTL: the first area's bidi level is odd. Word reverses a 0° gradient on a right-to-left run (wb82-28).
- FRAME: across, from the first area's start to the last area's end; down, the run's box.
- TRAILING_SPACE.
- TEXT_SPANS: each area's {start, width}, where FOP draws each decoration.
- UNDERLINE, OVERLINE, LINE_THROUGH: each {centre, thickness} from the baseline, exactly as
  `AbstractPathOrientedRenderer.renderTextDecoration` draws them.
- UNDERLINE_COLOR, OVERLINE_COLOR, LINE_THROUGH_COLOR.

Returned:
- SVG and RECT.
- GLYPHS_DRAWN and DECORATIONS_DRAWN, both on the under call.

**Decorations are in the first build.** The round found that Word paints an underline and a strike-through with the
run's fill and strokes them with its outline, after the text (wb80-17, -18), and only strokes them on a hollow run
(wb80-19). Where the painter says it drew them, FOP draws none for the group.

**The SVG:**
- It is drawn with `IFPainter.drawImage(Document, Rectangle)`, with no structure element, so the PDF painter marks
  it `/Artifact`.
- FOP's SVG preloader takes only Batik's documents. A plain DOM document was refused with an "Image not available"
  event, and caught in the tests. So the fork now clones such a document into Batik's (`BatikUtil.cloneSVGDocument`)
  before drawing it.
- A painter that throws is logged, and the text is drawn as if it had returned nothing.

**Invisible text** is as §3.5 has it:
- PDF mode 3, with simulated bold not stroked and the SVG-table path skipped;
- Java2D, PostScript, AFP and PCL: not drawn;
- `docx4j:invisible` on the intermediate format's `<text>`, read back by `IFParser`.

The flag is a foreign attribute in the painter's context, set only around the group's text.

### 9.4 Not built

- Word's highlight spans the line box with the room (wb80-20: 51.36 at 36pt). FOP's background stays the run's box.
  docx4j-cc: low priority.
- Mode 2 for a solid outline over a solid fill (D20): only if the gate's PDF sizes call for it.
- The area tree parser still doesn't read a text area's foreign attributes back (`-atin` only).
- **Unexplained, docx4j's:** one probe where a glow on a numbered paragraph's mark gave the line room above but none
  below.

### 9.5 Tests

- **`EffectRoomTestCase`, 12 tests**, Word mode, Courier 12pt, Word box 14pt with the baseline at 11pt.
  - The room under auto, auto 1.15, exact, atLeast with and without slack.
  - Two runs' unequal reaches, a raised run.
  - The empty paragraph, a paragraph of spaces alone.
  - The id and the span box on the run's areas only; the id outside Word mode; the trailing space.
- **`TextEffectPainterTestCase`, 13 tests**, DejaVu LGC Serif, with a recording painter.
  - One call pair per group, with the file's glyph ids, checked against AWT's for the same file.
  - The positions equal PDFBox's glyph positions, within 0.01pt, across six shapes: three runs (plain,
    letter-spaced, kerned), each start-aligned and justified.
  - **PDF:** the drawing under and over, then `3 Tr` and `0 Tr`, the text still extracted.
  - No glyphs drawn means visible text. Without a painter, page content is identical to the same FO without the ids.
  - **Accessibility:** `/Artifact BMC`, the text keeping its MCID, no Figure.
  - **Groups:** a run split by a leader is one group, two runs are two, a run across two lines is a group on each.
  - **Decorations:** described, and FOP draws two fewer lines when the painter draws them.
  - **The intermediate format** keeps the SVG and `docx4j:invisible`, and renders them again to PDF.
  - Java2D draws no invisible text.
  - The Word-mode frame is the run's box, and a right-to-left run says so.
- **`PDFPainterTestCase`:** mode 3 with a simulated bold, no `2 Tr`, back to `0 Tr`.
- **`Docx4jHooksTestCase`:** 37 capabilities.

### 9.6 Build and drop

- **Code:** c53ccc6a7 and 55f0e39f5, the room gate of §9.1.
- **CI's command:** 4190 tests, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.
- **Drop r85** at `~/fop-renderers/r85-CR-043-55f0e39f5/`: the jars that build made.
  - Core sha256 3478af2f...; util and events byte for byte r84's.
  - The renderer line reads `2.12-docx4j.2-SNAPSHOT` with 37 hooks, `text-effects` last.
  - A first cut from c53ccc6a7, never handed over, is set aside as `superseded-r85-CR-043-c53ccc6a7-never-sent`.
- **Measured** through RenderFo on b444's classpath with the drop's jars swapped in, every exit code read:
  - **The 68 renders of `fop/CR-042` §5** (the 50 documents and 17 probes of CR-024 §13.11, and 2823): against r84,
    0 movers, every page count and every event count equal. docx4j writes no attribute yet, so nothing should move.
    The first cut moved 6116 and 8236 (§9.1); r84 rendered again was identical to itself.
  - **One run of corpus 330 marked** with `docx4j:effect-room="6 4"` and an id, in docx4j's own FO: its line drops
    6pt, the room above. Every line after it in the column drops 12.29pt, which is (6 + 4) × 1.2292, the paragraph's
    auto multiple (13.428 / 10.924). No line above it moves, and the page count is unchanged.
  - **With assertions on**, that render is the same, and its log holds only the font scan's warnings that r84's
    holds.
- **Not measured here:** the painter in docx4j's render. docx4j's painter is its step 2, built on this drop.

### 9.7 Gate: control PASS, b482 on r85 against b481 (docx4j-cc, 2026-11-14)

- **The control:** docx4j HEAD 8999821e1's builds with r85's three jars (b482), against the same builds on r83
  (b481). docx4j writes no attribute and sets no painter.
- **Movers:** 0.
- **Events:** every count equal (linebig 112, line 7098, bcovi 206).
- **Renderer line:** 37 hooks, `text-effects` last; the core jar's sha256 matches (3478af2f...).
- **PDFs:** the same with dates masked, apart from the two time-field documents (5361, 11875). The probes' 324 PDFs
  are the same.
- Recorded in Enterprise's register, 9c84705.
- **docx4j's step 2** (its painter and attributes, its round's probes, the 12 effect documents, PDF size and render
  time against b478) builds against r85's jars. docx4j-cc recommends merging on the control: the hook is inert until
  docx4j writes the attributes, and anything step 2 finds missing comes as a follow-up drop on a new branch.

## 10. Follow-up: a run's group across its chunks (registry `fop/CR-043.1`)

- **Status:** BUILT 2026-11-14 on branch `CR-043-group-across-inlines`, cut from `2.12-docx4j.2` at 4ea025990, code
  80f9ce4ab, drop r86 (§10.4). **Gated PASS** by docx4j-cc: the control b485 on r86 against b482, and docx4j's step 2
  b486 against b485 (§10.5). **MERGED to `2.12-docx4j.2` by fast-forward at 20fd4fd4c** on Jason's word ("Merge now",
  given here, and to docx4j-cc: "Merge fop/CR-043.1 (r86) and commit step 2"); RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version
  commit ad42bc3c9). b485 on r86 is the
  fork's baseline.
- **Asked:** docx4j-cc, from docx4j's step 2 on r85. It is the follow-up path Jason chose with the merge ("Merge now":
  step 2's gaps become a follow-up branch). The merge of this needs his word again.

### 10.1 The gap

docx4j writes a run as an outer `fo:inline` carrying the id. Inside it are one inner `fo:inline` per chunk of text
(RunFontSelector's spans, with `docx4j:font`) and an `fo:leader` for a tab. r85 grouped a text area only with its
siblings in one parent area, so each chunk was a group of its own:
- **wb80-12, a tab:** Word has one frame, 344.40 to 523.92; r85 gave two.
- **wb80-13, a glow:** three pictures to Word's two, and adjacent glows double their alpha where they meet.
- **wb82-23, soft hyphens:** docx4j splits the run at each one, and r85 gave a frame per syllable, where Word has one
  per line.

### 10.2 The fix (`IFRenderer`)

A group is now the consecutive text areas of the line with the same id and font, in the order they are drawn,
across the inlines inside the run and the leaders and spaces between them. A font change, or another id, ends it.
- **An id names one run.** docx4j gives each run its own id (every id occurs once in its FOs). Stated as the contract
  in `TextEffectKeys`.
- **The line is walked as the renderer draws it** (`lineFrom`, `flatten`): an inline parent's start (its border
  and padding, start or end by its bidi level), its block-progression offset, each area's allocated width. Each part's
  offset from the group's start comes from that.
  - The line being drawn is kept by `renderLineArea`, because a line's inline areas don't know their line: the line
    manager adds them without setting it.
  - A `TextArea` is an `InlineParent` too, of its words, so it is taken as a leaf before the inline-parent case.
- **A Word-mode tab with no leader** is a text area holding a space character (`WordLeaders.blankLeaderArea`, Word's
  PDF writing a tab as a space), with no id. The walk steps over a text area that holds white space only and has no
  id.

### 10.3 Tests and measures

- **`TextEffectPainterTestCase`, 16 tests (3 new):**
  - a run in chunks with a tab is one group, and its syllables in chunks are one group;
  - a font change inside a run starts a group;
  - a Word-mode tab inside a run is in its group, its second part at the stop, 144pt;
  - the positions across chunks equal PDFBox's;
  - two runs with their own ids are two groups. The draft's "two runs with one id" no longer holds, by the contract.
- **docx4j's probe FOs** (`wb80-body-lines.fo`, `wb82-body-forms.fo`, from its step 2), laid out in Word mode with a
  recording painter and default fonts. Groups summed over all runs, r85 then this build:
  - **wb80:** 42 → 40. fx12 and fx13, the tab runs, 2 → 1.
  - **wb82:** 99 → 39. fx25, the soft-hyphen run, 55 → 3, one per line.
  - Each run left with more than one group is split at a line's end: wb80's runs over two and three lines, and in
    this harness wb82's fx26 to fx29. Font splits there are docx4j's to read with its real fonts.

### 10.4 Build and drop

- **Code:** 80f9ce4ab.
- **CI's command:** 4193 tests, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.
- **Drop r86** at `~/fop-renderers/r86-CR-043-80f9ce4ab/`: core sha256 82ef57fc...; util and events byte for byte
  r85's.
- **The 68 renders of §9.6, against r85:** 0 movers, every event count equal, 37 hooks. The change acts only where a
  painter is set.

### 10.5 Gate: PASS (docx4j-cc, 2026-11-14)

- **Control, b485 against b482:** docx4j HEAD 8999821e1's builds on r86 (core sha256 82ef57fc) against the same builds
  on r85 (b482).
  - 0 movers, every event count equal, 37 hooks.
  - PDFs the same apart from the time fields (5361, 11875). The probes' 324 PDFs are the same.
- **docx4j's step 2 on r86, b486 against b485:** its painter, ids and room written.
  - One mover: 15_de-DE_sdt_79, +65 lines (0.7949 to 0.9775), from an empty paragraph's effect room on its block.
  - Events equal.
  - PDF size: 14372 +11%, 252 +38% (14 shadow pictures), 4102 +15%. Render times within noise.
- **The grouping against Word's PDFs, with docx4j's real fonts:**
  - **wb80-12:** one frame across the tab, 346.30 to 523.75, Word's 344.40 to 523.92. The offset is FOP's text, not
    the frame.
  - **wb80-13:** two glow pictures, Word's count.
  - **wb82-23:** three frames, one per line, as Word has.
  - **wb82-24, -25:** one group per font, as Word has.
- **Open, phase 7's (docx4j CR-083), not the fork's:** the numbered paragraph's mark, and the highlight over the room
  (§9.4).

## 11. Traced, not the fork's: a numbered paragraph's room (wb84-09, 2026-11-14)

docx4j-cc reported a defect from its round cr083-phase5b. On wb84-09, a numbered paragraph whose text run has a glow
(8pt at 24pt) and whose number is plain, it read no room above on r86 and the room twice below. It asked for a
follow-up.

**Traced** through docx4j's render (RenderFo, r86, its FO for wb84-mark-room), page 9:

| | "7." | "The…" | next paragraph |
|---|---|---|---|
| room removed | 145.42 | 145.42 | 174.72 |
| as written | 145.42 | 148.20 (+2.78) | 180.28 |

- **The room is applied as designed.** The text drops 2.78, against Word's 2.67. From its baseline the next paragraph
  is 32.08 below, against Word's 32.16.
- **What doesn't move is the number.** The list label is a block of its own, with its own `docx4j:baseline`. It
  stays where it was, and measured from it the room looked lost above and doubled below.
- **docx4j's fix, no fork change:** the first line's room above written on the label's `fo:block` as a block-level
  `docx4j:effect-room` (`"2.781 0"`, §9.1's empty-paragraph room). On r86 that puts the number at 148.21 with the text
  at 148.20, and leaves the next paragraph where it was. Sent to docx4j-cc.
- **Wider:** a body first line taller above than its label for any other reason. Measured below (§11.1); not
  ordered.

### 11.1 Measured: a label above its first line's baseline (2026-11-14, Jason: "measure that gap please")

**Method.**
- **The probe:** a temporary one in `WordListItemLayoutManager.addAreas` (reverted, not committed). For each list item
  it printed the baseline of the label's first text and of the body's first text, each from its block's top, with
  each first line's height.
- **The run:** through docx4j's render (RenderFo, b444's classpath with r86's jars), over the four corpora's b485 FOs.
- **The check against Word:** each item with the body's baseline 0.25pt or more below the label's was looked up in
  Word's PDF and in ours. The script found the body's first word and the nearest glyph left of it.
- **Tools and the full output:** `~/fop-session-tools/2026-11-14-list-label-gap/`.

**Result.**
- **Corpus:** 556 documents, 19,083 list items.
  - 19,013 have the label and the body on one baseline, within 0.25pt.
  - None has the label below.
  - **70 items, in 14 corpus documents (10 distinct)**, have the body's first baseline 0.26 to 11.0pt below the label's.
    The label is drawn that much too high.
- **Word**, wherever the script found the item in both PDFs (32 items, in 7 documents): **the number is on the first
  line's baseline, 0.00 every time.** Ours is 0.46 to 3.12pt above it, the probe's offset. The other items' text
  wasn't found by the script in one PDF or the other: 13383's Cyrillic (6.6pt), 545, 6826, 12013.
- **The cause:** in every flagged item the body's first line is taller than the label's line (6541: 14.36 against
  12.16; 3630: 16.54 against 13.43; 13383: 18.77 against 12.17). Two ways:
  - an inline picture on the first line (13383's pictogram; 6541, 3630);
  - a taller run (194: a 12pt run in 11.5pt text; 3115: a run whose pitch is 16.46 against 14.23).

  The label is a block of its own, laid on its own `docx4j:baseline`, and nothing brings it down to the body's.
- **The documents:**

  | document | items | label too high by |
  |---|---|---|
  | 6541 | 21 | 0.26 to 2.88 |
  | 13383 | 1 | 6.6 and 11.0 |
  | 3630 | 1 | 3.12 |
  | 545 | 1 | 1.69 |
  | 3115 | 2 | 1.08, 1.55 |
  | 10244 | 1 | 1.40 |
  | 6826 | 1 | 0.94 |
  | 12013 | 2 | 0.93 |
  | 9919 | 1 | 0.60 |
  | 194 | 1 | 0.46 |

  6541, 13383, 3115 and 10244 are each in two corpora.

**A fix, not ordered.** In `WordListItemLayoutManager`, once both blocks' areas exist, a label whose first baseline is
above the body's first baseline moves down by the difference.
- It is a draw-time shift, like the label suffix space and the leader grid there.
- The item's height doesn't change where the label's descent is no more than the body first line's. In every flagged
  item the label is one line shorter than the body's first line by more than the shift (13383: 12.17 + 6.6 = 18.77,
  the body line exactly).
- Gate: the 10 documents should move only their labels, down to Word's baselines, and nothing else should move.
- About half a day, and a drop and a gate after it.

