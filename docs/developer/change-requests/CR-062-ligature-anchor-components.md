# CR-062: a mark-to-ligature anchor is looked up among the ligature's own components

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at f79271f78 on 2026-11-29, with `fop/CR-060` and `fop/CR-061`,
  on Jason's word ("merge"), after docx4j-76's gate on drop r107 (b591 against b589, 0 movers, every event count
  equal; §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-062-ligature-anchor-components`, stacked on
  `CR-061-footnotes-after-restart` (code 270e6b514).
  - Ordered: by Jason here on 2026-11-29, on docx4j CR-089 round 4's hand-off from docx4j-76 ("Fork's 7, then Apache
    AD"). This CR is round 4's AF, the document of the two the fork loses alone.
- **Serves:** docx4j CR-089 round 4's class AF: `Docx4J.toPDF` lost corpus document `18c599f08e…` with an
  `ArrayIndexOutOfBoundsException` ("Index 2 out of bounds for length 2") in
  `GlyphPositioningTable$MarkToLigatureSubtableFormat1.getLigatureAnchor`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** Apache's code. JIRA drafted (`docs/upstream/ligature-anchor-components.txt`), not filed; branch
  `FOP-ligature-anchor-components` in `../fop-upstream-wt` (a2f5d3382, on `main` 8c1244295), local. Jason's.
- **Registry:** `fop/CR-062`, done.

## 1. The failure

On drop r106, through docx4j's own FOP path (RenderFo, docx4j-76's FO), and with the FO's `docx4j:` attributes
stripped:

```
ArrayIndexOutOfBoundsException: Index 2 out of bounds for length 2
  at GlyphPositioningTable$MarkToLigatureSubtableFormat1.getLigatureAnchor(GlyphPositioningTable.java:998)
  at GlyphPositioningTable$MarkToLigatureSubtable.position(GlyphPositioningTable.java:910)
  … at MultiByteFont.performPositioning … GlyphMapping.processWordMapping
```

The font is a subset embedded in the docx (`___WRD_EMBED_SUB_911`, the document's Arabic Typesetting). Apache FOP 2.12
lays the stripped FO out (5 pages). Which of the fork's font changes first brings the lookup into play is untraced.

## 2. The cause

Apache's code. A mark-to-ligature subtable (GPOS lookup type 5) holds, for each ligature it covers, one row of anchors
per component of that ligature. `MarkToLigatureSubtable.position` walks back from the mark to the ligature and asks
`getLigatureAnchor` for the component at that distance, bounded by `getMaxComponentCount()`, the most components any
ligature of the subtable has. `getLigatureAnchor` checked the component against that maximum and read the ligature's
own row (`lcm [ component ]`), which for a ligature with fewer components is shorter: index 2 of 2.

## 3. The fix

`getLigatureAnchor` reads the component only where the ligature has it (`component < lcm.length`, `lcm` non-null);
otherwise there is no anchor, as for a mark class the ligature has none for. The walk's choice of component, the
distance back from the mark, is Apache's and unchanged.

## 4. Tests

`MarkToLigatureComponentsTestCase`: a subtable of two ligatures, of three and two components, and one mark class:
- the shorter ligature's last component has its anchor;
- a component past the shorter ligature's own, within the longer's, has none (on r106's code and on `main`: the
  exception);
- the longer ligature's third component keeps its anchor.

## 5. Measurements

Measured on drop r107 (§7).

## 6. Not addressed

- **The component the walk asks for** is the distance back from the mark, not the ligature component the mark
  attaches to (which a GSUB ligature's component associations would give). Apache's, unchanged.
- **Round 4's other AF document,** `cb56cc892d…`: `GlyphSequence.getGlyph` past the glyph buffer from
  `MarkToBaseSubtable.position`, in Noto Sans Khmer. It fails on Apache FOP 2.12 too (docx4j-76's reading; reproduced
  here with the font mapped by a configuration) and is not ordered: Enterprise §6.6 records it.

## 7. Drop and gate

**Drop r107:** `~/fop-renderers/r107-CR-062-270e6b514/`, from CI's command at 270e6b514, with `fop/CR-060` and
`fop/CR-061`:
- core sha256 4623570a046aa42a5e137019522ddf0c192edc2d4acb06da1e7a94faf956c427;
- util 24f0f06938c2622050fae4df06810d53efe45954fbaff210c42111dad9dab245 and events
  9198b8714d202d3b0705e52afc63a9c977c7303ae4924319c37b8ff157a5b312, r106's files: the build's util and events jars
  equal them entry for entry.

Against r106's core only the three changed classes and their inner classes differ (`PageBreakingAlgorithm`,
`LineLayoutManager`, `GlyphPositioningTable`).

**Measured on the drop:**
- CI's command: 4320 tests, 0 failures (5 skipped); checkstyle 0; spotbugs 0.
- Round 4's eleven layout documents through docx4j's own FOP path (RenderFo, docx4j-76's FOs, the FOs' pictures gone):
  every one converts. `4a9d695a5e…` 5 pages, `5c18f780e3…` 5, `16055aa6ed…` 39, `8c7677155f…` 70, `b1356d9c76…` 12,
  `a9dd354eb1…` 449, `dc32574a6f…` 25, `252e09d9f1…` 207, `aa16e131b0…` 257, `18c599f08e…` 5, `9ea3eebcc6…` 81.
  The docx's saved counts are not Word's layout, and Word's PDFs are unmeasured.
- r107 against r106, the 556 corpus documents through RenderFo: all the same, but for dates, IDs and the renderer's
  version; every render exits 0 (`~/fop-session-tools/2026-11-18-cr050/corpus/run107.sh`, `cmp107.py`, `out107/` for
  the next drop).

**A pass would be:**
- the eleven documents convert;
- nothing else moves against docx4j-76's latest baseline on r106 (b584);
- every event count is equal.

**PASS, 2026-11-29** (docx4j-76, which checked the three jars' hashes before running, util and events byte for byte
r106's):
- **Gate b591,** docx4j HEAD 9ef7fdf60 with r107's jars, against b589 (the same docx4j on r106, docx4j-76's latest
  r106 baseline, used in place of b584, which ran an older docx4j): 0 movers, every event count equal (linebig 115,
  line 7127, clip 1553, bcov 1389, bcovi 206, region 73, body 19, glyph 63, font 8, render 68, other 87).
- **Round 4's eleven documents under strict** (HEAD docx4j on r107): all complete.

**b591 on r107 is the fork's baseline.** Merged into `2.12-docx4j.3` by fast-forward at f79271f78 on Jason's word
("merge"); the merged head's unsigned release build has jars equal to r107's, entry for entry. The head blocks of this
CR and of `fop/CR-060` and `fop/CR-061` changed in the merge's record commit, for one re-baseline.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-r4/fork/` (local; the FOs hold corpus text), README.txt there: `render.sh`
(`CPF=cp-r107.txt` for the drop), `syn/khmer.xconf` (Noto Sans Khmer mapped for `cb56cc892d…`).
