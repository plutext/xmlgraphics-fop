# CR-097: Colour bitmap glyphs: sbix and CBDT

- **Status:** PROPOSED, not built. Written 2026-12-15 by the fork session on Jason's word here ("write a CR for
  drawing sbix bitmaps and Linux's Noto Color Emoji bitmap format"), after his question about what drawing sbix would
  take (`fop/CR-095` §7). Building it is Jason's word (§8).
- **Serves:** Enterprise CR-001 §6.6 item 71, its bitmap half ("a CBDT or sbix glyph as its bitmap"). Item 71's
  other half, Segoe UI Emoji's COLR/CPAL layers, is not this CR (§6).
- **Capability (when built):** `colour-bitmap-glyphs` (proposed). docx4j would register an sbix or CBDT face only
  on a renderer reporting it. Today docx4j refuses sbix faces (6ca1141b4).
- **Upstream:** Apache's gap too. It is a sibling of FOP-2994, which draws OpenType SVG glyphs as pictures. It is
  upstream-bound once built and gated.
- **Registry:** `fop/CR-097`, proposed.

## 1. The case

Two font formats hold colour glyphs as bitmaps:

- **sbix** is Apple's format, used by Apple Color Emoji, the emoji face Word for Mac draws with.
- **CBDT with CBLC** is Google's format, used by Noto Color Emoji, the emoji face of most Linux systems. That is where
  docx4j usually renders.

Each glyph is a PNG, held at one or more sizes ("strikes", in pixels per em). Word draws a colour emoji in colour.
Item 71 has its two ways: as a picture in Word's own PDF export, and as the font's colour layers when printed to PDF.

## 2. What FOP does (measured here, 2026-12-15)

- **Noto Color Emoji is refused at load.** The system's copy (`/usr/share/fonts/noto/NotoColorEmoji.ttf`) has these
  tables: CBDT, CBLC, GSUB, OS/2, cmap, head, hhea, hmtx, maxp, name, post, vhea and vmtx. It has no glyf, loca or
  CFF.
  - Its CBLC holds one strike: 109 ppem, 32-bit colour, glyphs 4 to 4026. It uses index format 1 and image format
    17 (small metrics, then the PNG).
  - r152 (`fop/CR-095`) refuses it: "'loca' table not found, happens when the font file doesn't contain TrueType
    outlines". So FOP's auto-detection skips the face, and a configured one fails.
- **Apple Color Emoji:** its cmap is Unicode-platform only, which `fop/CR-095` now reads (docx4j-76's JIRA draft).
  Whether FOP then loads it depends on whether it has glyf and loca. That isn't read here, since there is no copy on
  this machine (§5, item 2).
- **FOP's SVG route**, from FOP-2994, is the nearest thing to this. `AbstractIFPainter.drawSVGText` draws each glyph
  of a run as a picture (`drawImage` on a `data:` URL) at the glyph's box. It is called from `PDFPainter` and
  `PSPainter`. It has three limits this CR must not copy:
  - it goes by code point, so a ligature glyph (a flag, a ZWJ sequence, a skin tone) is drawn as its parts, or not
    at all;
  - it takes the whole run or nothing;
  - it draws no text under the picture, so the emoji can't be copied or searched.
- **ActualText alone doesn't carry the text.** Test PDF:
  `~/fop-session-tools/2026-12-15-cr097-bitmap-glyphs/actualtext-over-picture.pdf`, a picture inside
  `/Span <</ActualText U+1F600>> BDC ... EMC`. Neither pdftotext 26.08.0 nor mutool 1.28.5 extracts the ActualText
  of a span that holds no glyphs. Both give "Before" and "after" with nothing between. So the text needs invisible
  glyphs under the picture (§3.5).

## 3. The change (proposed)

### 3.1 Loading a font with no outlines

Where a TrueType font has an sbix table, or CBDT and CBLC, and no glyf or loca, `TTFFile` loads it without outlines.
- Advances come from hmtx, as now.
- The line's metrics come from hhea and OS/2, as now.
- Each glyph's box comes from its bitmap's metrics in the strike used (§3.3), so `getBoundingBox` and the line
  heights that use it are not 0.

A font with outlines as well as bitmaps keeps its outlines for the subset (§3.5). The bitmaps are drawn over the
outlines.

### 3.2 Reading the bitmaps

- **CBLC and CBDT** (OpenType's EBLC and EBDT layout, with PNG images):
  - CBLC: each strike's ppem and its index subtables, formats 1 to 5;
  - CBDT: image formats 17 (small metrics), 18 (big metrics) and 19 (metrics in CBLC), each a PNG.
  - Other image formats aren't colour. They are left undrawn, with one warning per font.
- **sbix:** each strike's ppem and ppi, and each glyph's origin offset and graphic type.
  - The types read are `png ` and `dupe` (another glyph's data).
  - `jpg ` and `tiff` are left undrawn with a warning, unless phase 0 finds Apple Color Emoji using them (§5, item
    2).
- The tables are indexed at load, and a glyph's PNG bytes are read when it is first drawn, not before: Noto Color
  Emoji's CBDT is 10.6 MB.

### 3.3 Which strike

Noto Color Emoji has one strike. Apple Color Emoji is understood to have several, but none are read here (§5,
item 2).

**Proposed:** the largest strike. A PDF has no device resolution to fit, and each picture is written once a document
(§3.4).

The other choice is the smallest strike at or above the size times a target resolution, which makes smaller files.
Word for Mac's choice, the pixel size of its pictures, is a probe (§5, item 1).

### 3.4 Drawing

A glyph is drawn as a picture where its font has a bitmap for it, by glyph id, after substitution. FOP's text
reaches the painter with substituted glyphs as private-use characters, which the font maps back to glyph ids.

- **The box:** the scale is font size / ppem.
  - CBDT: x is the pen plus bearingX × scale; the top is the baseline less bearingY × scale. The width and height are
    the image's pixels × scale.
  - sbix: the image's bottom-left corner is at the origin offset × scale from the glyph's origin.
- **One picture per glyph and strike:** the picture is loaded through its `data:image/png` URI. FOP's image cache
  keys pictures by URI, so each picture should be written once a document; a test checks it (§4).
- **Mixed runs:** a run is split where glyphs with bitmaps meet glyphs without, so an emoji in a run of text is drawn
  without falling back for the whole run.
- **Outputs:** PDF and PostScript, the two outputs on the SVG route. Java2D, AFP and PCL draw nothing for these
  glyphs, as now.

### 3.5 The text under the picture

The glyphs are written as text too, invisibly (rendering mode 3, as `fop/CR-043` does for a painted effect). That
keeps the emoji searchable and copyable. The font needs a program to write them in:

- **(a) Proposed:** the colour font's own subset, with empty outlines: a glyf of empty glyphs and a loca to match,
  written by `TTFSubSetFile` for a font that has none. ToUnicode maps them as it maps any glyph. It is about a
  day.
- **(b)** Invisible text in another face that has the character. There is rarely one: DejaVu Sans has U+1F600, most
  faces don't.
- **(c)** ActualText alone. §2 shows two common extractors drop it.

For a font with outlines as well (§3.1), the subset is the usual one.

## 4. Tests (when built)

A test can't use Noto Color Emoji or Apple Color Emoji: one is 10.6 MB, the other is Apple's. The tests build tiny
fonts in memory instead.
- **CBDT:** three glyphs, one strike, with PNGs made by ImageIO. Checks:
  - it loads with the advances and boxes of its metrics;
  - a run "a😀b" in it draws one image XObject at the computed box;
  - the PDF's text is "a😀b" (pdfbox's extraction);
  - the image is written once for two uses.
- **sbix:** two strikes and a `dupe` glyph. Checks: the largest strike is drawn, and the `dupe` glyph draws its
  target's image.
- **A ligature glyph** (a GSUB ligature of two code points) draws one picture.
- **Each format refused today:** each loading test fails without the change.

## 5. Phase 0, before a build

1. **Word for Mac and Apple Color Emoji** (docx4j-76's bench Mac, a probe round on Jason's word). A paragraph of
   emoji at 8, 11, 24 and 72pt: single, a flag, a ZWJ family, a skin tone, and one with VS16. From Word's PDF:
   - each picture's pixel size (the strike Word takes) and its box against the baseline;
   - whether the text extracts;
   - whether Word for Mac's PDF draws pictures or another form.
2. **Apple Color Emoji's tables** (docx4j-76, read on the Mac, nothing copied):
   - whether it has glyf and loca;
   - its strikes;
   - the graphic types in use;
   - its hmtx advances against Word's pen.
3. **The reach:** emoji (U+1F000 to U+1FAFF, U+2600 to U+27BF with VS16) in the four corpora and the bench, and
   which face Word drew them in. Item 71 says no corpus document had one in November.
4. **docx4j's side:** which face docx4j maps an emoji run to on Linux (Segoe UI Emoji in the docx, Noto Color Emoji
   on the system), and whether its own font reader refuses a CBDT face as it does an sbix one.

## 6. Not covered

- **COLR and CPAL,** Segoe UI Emoji's format, which Word for Windows draws with and which docx4j's documents mostly
  come from. It is item 71's other half: vector layers, each in its palette colour, as Word's printer path draws
  them. It is a different painter path (outlines in colours, not pictures) and would be a CR of its own. COLRv1's
  gradients are a further step.
- **OpenType SVG** stays on FOP-2994's route, with its limits (§2). Moving it onto this CR's route, by glyph and with
  text under, would be a small follow-up once this exists.
- **Vertical text** (vmtx, vhea, vertical bitmap metrics).
- **Monochrome or greyscale bitmap strikes** (EBDT, and CBDT's formats 1 to 9).

## 7. Size

For both formats, the PDF and PostScript painters, and the tests, the estimate is 6 to 9 days. It is wider than the
4 to 6 days given to Jason here on 2026-12-15 for sbix alone, now that Noto Color Emoji is in and §2 has measured two
things:
- a font with no outlines must load (§3.1);
- the text needs a synthesised subset (§3.5).

| part | days |
|---|---|
| loading without outlines; boxes from bitmap metrics (§3.1) | 1 to 1.5 |
| CBLC/CBDT reader (§3.2) | 1 |
| sbix reader (§3.2) | 0.5 to 1 |
| drawing by glyph, strike choice, run splitting, PDF and PS (§3.3, §3.4) | 1.5 to 2 |
| the empty-outline subset and the invisible text (§3.5) | 1 to 1.5 |
| tests with synthesised fonts (§4) | 1 to 2 |

Phase 0 is docx4j-76's rounds, plus half a day here to read them.

## 8. Decisions for Jason

1. **Whether to build, and when.** Recommended: phase 0's count (§5, item 3) and the Mac probe (§5, item 1) first.
   Item 71 found no corpus document with an emoji, and the bench is Word for Mac's.
2. **The strike** (§3.3). Recommended: the largest strike, unless Word for Mac's PDF shows a rule worth matching.
3. **The text layer** (§3.5). Recommended: (a), the colour font's own subset with empty outlines.
4. **The outputs** (§3.4). Recommended: PDF and PostScript only.
5. **COLR/CPAL** (§6), Word for Windows' emoji format. It is likely the larger need for docx4j's documents. Write it
   up as a CR of its own, now or after this one?
6. **Upstream:** a JIRA and an upstream branch after the fork's gate, as for FOP-2994's sibling. Recommended: yes,
   both Jason's to file.
