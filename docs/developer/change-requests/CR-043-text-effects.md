# CR-043: text effects on body text, painted by the consumer through a callback

- **Status:** DRAFT 2026-11-14, a design only, not ordered for building. Nothing is built. docx4j-cc answered the
  same day (§6): it accepts §2's corrections and agrees with the design as §3 now has it. The design is ready for
  Jason's review.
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

## 3. Design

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
