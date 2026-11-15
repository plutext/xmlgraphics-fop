# CR-047: SVG text publishes its own letters, and can turn its ligatures off

- **Status:** DRAFTED 2026-11-15, not built. The cause is confirmed and the fix's two forms are measured as scratch
  overlays (§2), with nothing in the tree. **§8 decided by Jason, 2026-11-15: "CR-047 §8 decisions as recommended;
  Fable to review before build."** On branch `CR-047-svg-ligatures`, cut from `2.12-docx4j.2` at 5fa78b06b. The build
  follows Fable's read-only review (§10).
- **Ordered:** 2026-11-15 by Jason in this session: "write a fork CR for the fix and include SVG ligature work in it".
  This came after docx4j-cc's finding, which this session confirmed read-only the same day.
- **Serves:** Enterprise CR-001 §6.6 item 75, SVG text with a ligature publishing the wrong letters in ToUnicode.
  docx4j-cc recorded it 2026-11-15, uncommitted at writing; its Fork reading went to docx4j-cc the same day.
  Related: item 30, the private-use code point for a ligature, which `fop/CR-002` narrowed.
- **Two parts:**
  - **A, a fix:** the reorder pass reads in step, so no glyph is given its neighbour's text. No capability.
  - **B, a hook:** `fox:gsub-features` on SVG `text`, `tspan` and their ancestors, the FO hook's delta on SVG text.
    Capability `svg-gsub-features` (§4).
- **Upstream:** part A's defect is ours, from `fop/CR-002`, and is also on FOP-3345 (pull request #116, open), measured
  on Apache `main` (§2.3). Apache's reorder pass reads out of step too, but publishes nothing wrong from it (§1.3). Part
  B is a docx4j hook, fork-only.

## 1. The defect

### 1.1 What happens

docx4j writes WordArt as SVG `<text>` in an `fo:instream-foreign-object` (docx4j CR-083). In Carlito with ligatures,
the page is drawn right but the text layer reads "Hclln Wnrld - rcﬂc" and so on. The subset's ToUnicode maps e's
glyph to `c`, o's to `n`, and c and the ti ligature to U+E000.

The CMap is written once per document. So every use of a glyph that has been given the wrong text publishes it, on
every page, FO body text included (§2.1). One WordArt line in Carlito garbles the document's whole Carlito text layer.

### 1.2 Why

`GlyphMapping.processWordMapping` maps a word in five steps. Step 3 substitutes (`MultiByteFont.performSubstitution`,
which ends in `mapGlyphsToChars`), and step 5 reorders combining marks
(`GlyphMapping.java:159`, `font.reorderCombiningMarks(mcs, gpa, script, language, associations)`).

- **The reorder pass:** `MultiByteFont.reorderCombiningMarks` (`MultiByteFont.java:642`):
  - takes `mcs`, the characters substitution produced, one per glyph;
  - maps them back to glyphs with `mapCharsToGlyphs(cs, associations)`;
  - reorders, and maps back to characters with `mapGlyphsToChars`.
- **The two indexes:** the associations are substitution's, which index the original text. The sequence the pass
  builds holds `mcs`. `mapCharsToGlyphs` keeps the associations whenever their count equals `cs.length()`
  (`MultiByteFont.java:757`), and that holds whenever no supplementary character is present.
- **Out of step:** after a ligature, `mcs` is shorter than the text. Every later glyph's association points past its
  own character in `mcs`, at a later glyph's.
- **The wrong text recorded:** in `mapGlyphsToChars`, `findUnsubstitutedCharacter` (`MultiByteFont.java:780`) reads
  `ca[association.start]`, finds a character that doesn't map to the glyph, and returns 0. So `recordGlyphMeaning`
  (`MultiByteFont.java:863`, `fop/CR-002`) records that neighbour's character as the glyph's text. The first record
  wins, so the wrong text is final for the document.
- **In " - reflection",** the substituted characters are ` - re` U+FB02 `ec` U+E000 `on`:
  - e's association points at `c`, so e means "c";
  - c's points at U+E000, so c means U+E000;
  - the ti ligature gets a second meaning, "on", against its first, "ti", so it gets none and keeps U+E000.

  In "3D rotation" o means "n". That is docx4j-cc's CMap entry for entry.
- **Why only SVG text:** FO text passes `retainAssociations` false (`TextLayoutManager.java:996`). The associations are
  null, so the pass's sequence gets identity associations over `mcs` and reads in step. `FOPGVTGlyphVector` passes
  true (`FOPGVTGlyphVector.java:100`). It keeps the associations because `ComplexGlyphLayout.getAciIndex` places each
  glyph at its first character's x.
- **Why only some fonts:** the pass runs only for a font with GDEF. Carlito and DejaVuLGCSerif have it, with `liga`.

### 1.3 Apache's part

The pass reads out of step on Apache `main` as well. With no meanings, though, `mapGlyphsToChars` falls back to
`findCharacterFromGlyphIndex`, the glyph's lowest cmap code point, so the text it returns stays right. The exception
would be a glyph with two code points where substitution kept the higher one: a CJK ideograph sharing its glyph with
a Kangxi radical (FOP-3340, `fop/CR-006`). In SVG text after a ligature, `mcs` would then carry the radical, and
`buildGlyphs` hands that to `CIDSubset.mapChar`. That case is unmeasured; it needs a font with ligatures, GDEF and
shared CJK glyphs. Part A's in-step form removes it with the rest.

## 2. Measured

The tools, reproducers and overlays are in `~/fop-session-tools/2026-11-15-item75/` (README).

### 2.1 r90

`svgtext.fo` has three SVG `text` lines in Carlito, with no docx4j and no per-character x. `mixed.fo` has the same,
plus FO body text before and after.

| document | r90 | Apache `main` 1301bcf74 |
|---|---|---|
| svgtext | "Hclln Wnrld", "- rcﬂcnn", "3D rntann" | right, but "ti" as U+E000 (item 30) |
| bodytext (the same words as FO text) | right | "reﬂection" |
| mixed, the FO text | "Bndy tcxt bcfnrc: Hclln Wnrld, nlnur." | right, but "aer" |
| mixed in DejaVuLGCSerif, the FO text | "Bndyﬄiexiﬄbefnre" (spaces as ﬄ) | right, presentation forms |
| docx4j-cc's WordArt.fo (FOP CLI) | all six lines garbled | — |

### 2.2 The fix, as scratch overlays

Each overlay is a javac overlay of `MultiByteFont` on r90.

- **ov:** no meaning is recorded during the reorder pass.
- **ov3:** the in-step form, §3.1 without the guard.

Both read every document in §2.1 right, Carlito and DejaVuLGCSerif, the ligatures as their letters ("reflection",
"office afflict"), where Apache publishes U+E000 or presentation forms. Every page-1 content stream is byte-identical
to r90's, WordArt.fo's included. So the drawing, and the per-character x placement through the associations, are
unchanged.

### 2.3 Pull request #116

FOP-3345's six main sources (`CIDFull`, `CIDSet`, `CIDSubset`, `MultiByteFont`, `PDFFactory`, `PDFToUnicodeCMap`) were
compiled over Apache `main` 1301bcf74. `mixed.fo` reads exactly as on r90: "Bndy tcxt bcfnrc". So #116, if merged as it
stands, brings the defect to Apache.

### 2.4 The switch, as a scratch overlay

The overlay is of `FOPGVTGlyphVector` (ov2).

- **The element reaches the glyph vector.** Batik's `SVGTextElementBridge.getFontList` puts a `SoftReference` to each
  `text` or `tspan` element under `TEXT_COMPOUND_ID` on its characters. `SVGTextFragment` read it at `first()`.
- **A `<text fox:gsub-features="-liga">`** drew its fl and ti as single letters. The next line kept its ti ligature.
- **A tspan:** a `<tspan fox:gsub-features="-liga">` inside a plain `text` is a run of its own. Batik splits runs at
  each element whether or not the attribute is there, so the attribute itself moves nothing. The text after the tspan
  went back to ligatures.
- **An ancestor:** on a `<g>` holding the `text`, the value reached it by walking up.

## 3. Design

### 3.1 Part A: the reorder pass reads in step

In `MultiByteFont.reorderCombiningMarks`, where `gdef` is not null:

1. **Build the pass's sequence with no associations,** `mapCharsToGlyphs(cs, null)`. So each glyph's association is
   its own index in `cs`, and `mapGlyphsToChars` reads each glyph's own character. Each glyph then passes
   `findUnsubstitutedCharacter`:
   - a ligature's private-use code point maps back to its glyph (`addPrivateUseMapping`);
   - a presentation form is in the cmap;
   - a kept CJK ideograph maps to its own glyph.

   So no meaning is recorded, and the pass returns `cs` in the reordered order.
2. **Permute the caller's associations by the same reorder.** Output glyph k came from input glyph
   `ogs.getAssociation(k).getStart()`, so the caller gets `associations.get(that)` for each k. Where their count is
   not the glyph count, the caller gets the pass's own associations, as today.
   - Today the reorder carries the caller's associations through `DefaultScriptProcessor`'s `order` array, so the
     result is the same list.
   - Arabic and Khmer don't reorder here (they return the sequence).
3. **Guard:** no meaning is recorded during this pass. Its sequence is substitution's output, not the text, so it has
   nothing to say about what a glyph stands for. This covers the cases step 1 doesn't: a glyph `mapGlyphsToChars`
   gave the missing-character `#` once the private-use area was exhausted, and any script processor that reorders
   differently.
   `mapGlyphsToChars` gains a flag, or the pass a field, as ov did.

**FO text is unchanged by construction:** its associations are null today, so step 1 is what it already does. Steps 2
and 3 touch only a caller that passes associations, and SVG text is the only one (`GlyphMapping`'s two callers).

**Why both:**
- The guard alone (ov) fixes item 75, but leaves the pass reading out of step, so §1.3's radical case stays.
- The in-step form alone (ov3) fixes item 75 and §1.3, but leaves meanings open to any later pass that misreads.

Change notices go in `MultiByteFont` (it carries CR-002's already).

### 3.2 Part B: `fox:gsub-features` on SVG text

- **What it is:** `fox:gsub-features` in FOP's extension namespace (`http://xmlgraphics.apache.org/fop/extensions`),
  on an SVG `text` or `tspan` or any ancestor element. It has the FO property's syntax: a space-separated delta such as
  `-liga` or `-liga +clig` (CR-001). The nearest element carrying the attribute wins, and an empty value means no
  delta, which stops the walk. That is how the FO property inherits.
- **Where it's read:** `FOPGVTGlyphVector.SVGTextFragment`'s constructor already reads `SCRIPT`, `LANGUAGE` and
  `BIDI_LEVEL` at `first()`. It also reads `TEXT_COMPOUND_ID`. If that is a `Reference` to an `Element`, it walks up
  the parents for the attribute. `getGsubFeatures()` (`FOPGVTGlyphVector.java:165`, null today) returns the tokens, and
  `GlyphMapping` already passes them to `performSubstitution`.
- **The parser:** the tokens are split as `FOText.parseGsubFeatures` does. That moves to one shared static, say
  `TextFragment.parseGsubFeatures`, so both read one syntax.
- **Absent:** no element, no attribute or an empty value means null, which is today's behaviour exactly. That covers
  the glyph vectors `FOPGVTFont` makes from a plain `String` or `char[]`, which have no attributes.
- **The SoftReference** can't clear mid-render: the SVG document is held by its foreign object while the text is laid
  out and painted.
- **Layout and painting agree:** Batik's `GlyphLayout` lays out with the glyph vector the painter draws
  (`NativeTextPainter` takes it from the layout, `layout.getGlyphVector()`). So the advances and the drawn glyphs come
  from one substitution. `PDFTextPainter` and `PSTextPainter` extend `NativeTextPainter`. The other outputs (Java2D,
  AFP) are unread here; the glyph vector is the same object wherever a `FOPGVTFont` lays the text out.
- **Scope:** only text in a FOP font, `FOPGVTFont`. A family that falls back to Batik's AWT fonts ("Dialog" in
  WordArt.fo) has no GSUB here anyway.

### 3.3 What docx4j would do (its side, not this CR)

- **The attribute:** docx4j writes `fox:gsub-features` on the SVG `text` or `tspan` of each run, with the delta it
  already writes on FO for the run's `w14:ligatures`. Then WordArt in a document that doesn't ask for ligatures draws
  none, as Word does, and one that asks keeps them with the right text, through part A.
- **The gate:** docx4j gates the attribute on `svg-gsub-features`. A renderer with that capability has part A too, so
  docx4j can also tell from it that an SVG ligature publishes its letters.
- **Charts (docx4j-chart-render):** they can do the same if their text reaches FOP as SVG `text`. Their effect is
  unmeasured.

## 4. Capability

**`svg-gsub-features`, the 39th.** The capability is for docx4j's gating (§3.3).

- **Constant:** `Docx4jFop.SVG_GSUB_FEATURES`, with javadoc naming the attribute, its inheritance and part A.
- **README:** a hooks-table row, plus a changes-table row for part A.
- **The count:** `Docx4jHooksTestCase` goes from 38 to 39.

Part A is a fix and takes no capability of its own.

## 5. Tests

The font is DejaVuLGCSerif from FOP's test tree (GDEF, `liga` with fi, fl, ffi, ffl). §2.1 shows it hit like Carlito.

1. **`MultiByteFontTestCase`:**
   - Build the meanings: `GlyphMapping.doGlyphMapping` over "office reflection" with `retainAssociations` true.
   - No unsubstituted glyph has a meaning, and the ligatures have their letters.
   - The returned associations equal today's: the original text's indexes, in order.
   - The same with `retainAssociations` false: today's result exactly.
2. **End to end,** in the CR-046 test's pattern:
   - The document: an FO with FO text, then SVG text with ligatures, then FO text, rendered to PDF.
   - The check: the ToUnicode is parsed (the `ToUnicodeCharacterisationTestCase` reader), and every selector's
     destination is its glyph's own text.
   - On r90 the case fails, with e as "c".
3. **The switch:**
   - `text` with `-liga`, a `tspan` with `-liga` in a plain `text`, and `-liga` on an ancestor `g` are each drawn with
     no ligature glyph in the subset (the selector count and the CMap).
   - An empty value on a `tspan` under a `-liga` `g` ligates.
   - With no attribute, the content stream is today's.
4. **`Docx4jHooksTestCase`:** 39 capabilities, with `svg-gsub-features` among them.
5. **CI's command:** `mvn -B package checkstyle:check spotbugs:check`, and the full fop-core suite.

## 6. Measurement and gate

1. **Drop r91 against r90,** on the 556 corpus documents (the CR-044 runner):
   - every content stream byte-identical, but for dates and IDs;
   - any ToUnicode change listed, by document. Only documents with SVG text in a font with GDEF and GSUB, where a
     substitution changed the glyph count, can move.
2. **This session's reproducers** (§2), each reading right on r91.
3. **docx4j-cc's gate:** 0 movers and events equal against b508 on r90.
   - Jason's `__tmp/WordArt.docx` should then read like Word's text layer.
   - With docx4j writing the attribute (its side, on its own word): ligatures only where `w14:ligatures` asks.

## 7. Size

| part | estimate |
|---|---|
| A, with tests 1 and 2 | half a day |
| B, with tests 3 and 4 | a day |
| The drop and the corpus run | half a day |
| **Total, before docx4j-cc's gate** | **about two days** |

## 8. Decisions

**Decided 2026-11-15 by Jason, in this session: "CR-047 §8 decisions as recommended; Fable to review before build."**
So:

1. The attribute is `fox:gsub-features`, the FO hook's name and syntax.
2. It gets a capability of its own, `svg-gsub-features`.
3. The attribute inherits from ancestor elements, nearest wins, an empty value stopping the walk.
4. Part A takes both forms: the in-step pass, and no meanings recorded in it.
5. Part A goes onto FOP-3345 as a follow-up commit, made locally in `../fop-upstream-wt`. Pushing it, and any comment
   on #116 or FOP-3345, wait on Jason's word.
6. Fable reviews the CR read-only before the build (§10).

The options as written for the decision follow, kept.

1. **The attribute's name:** `fox:gsub-features` on SVG elements, the FO hook's own name and syntax (recommended,
   one syntax for both), or a `docx4j:` name. Jason's rule of 2026-11-14: "fox is appropriate for fop and for PRs fop
   might accept". The FO hook is fork-only, but it is already `fox:`.
2. **The capability:** a capability of its own, `svg-gsub-features` (recommended), or the existing `gsub-features`
   widened. A docx4j build that gated SVG on `gsub-features` would write the attribute to renderers that ignore it in
   SVG, and would have no way to tell part A was there.
3. **Inheritance from ancestors** (recommended, as FO inherits), or `text` and `tspan` only.
4. **Part A's two forms together** (recommended, §3.1), or the guard alone, the smaller change.
5. **Pull request #116:**
   - Part A belongs on FOP-3345 too, as a follow-up commit on that branch in `../fop-upstream-wt`, against Apache
     `main` and with its test.
   - Pushing it, which updates the open request, and any comment on #116 or FOP-3345 are outward, so they are
     Jason's word.
   - Until then #116 should not be merged as it stands (§2.3).
6. **A Fable review** before the build, as for CR-045 and CR-046.

## 9. Not in this CR

- **Kerning in SVG text** (a GPOS delta): the FO side has no GPOS delta hook either.
- **ActualText per cluster** (`fop/CR-019`): it would carry what ToUnicode cannot, such as a ccmp decomposition's
  second glyph. That is not needed here: with part A, a ligature's ToUnicode entry is its letters.
- **A supplementary character in SVG text:** `buildGlyphs` maps it as two UTF-16 units, and `mapCharsToGlyphs` then
  drops the associations on the count test. That is Apache's, unmeasured here, and part A's step 2 leaves it as today.
