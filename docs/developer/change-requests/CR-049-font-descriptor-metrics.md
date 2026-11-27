# CR-049: a font descriptor's ascent and descent

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at 416861e42 on 2026-11-17, on Jason's word ("Merge now"),
  after docx4j-cc's gate b525 on r93 (0 movers, events equal; §4). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).
  - Built on branch `CR-049-font-descriptor-metrics`, cut from `2.12-docx4j.2` at 04781e1fa (code d6b0dc9ae, drop
    r93).
- **Ordered:** by Jason in this session: "do both as per your recommendation". That came after docx4j-cc's report of
  Enterprise CR-001 §6.6 item 77 (Jason there: "follow the FOP procedure"), his check of the effect in Chrome's PDF
  viewer, and his question on Word's values ("tell me more about Word's taller values").
- **Serves:** Enterprise CR-001 §6.6 item 77.
- **Capability:** none. Part A is a fix; part B is the fork's default, and docx4j writes nothing for either.
- **Upstream:** part A on branch `FOP-cid-descriptor-ascent` in `../fop-upstream-wt`, cut from Apache `main` at
  fef45a4e4: commit c9a25dc19, local. fop-core gives 3733 tests and 0 failures, and checkstyle is clean. The JIRA text
  is `docs/upstream/cid-descriptor-ascent.txt` and the pull request's is
  `../fop-upstream-prs/FOP-cid-descriptor-ascent.md`. Filing, the push and the pull request are Jason's.
- **Registry:** `fop/CR-049`.

## 1. The defect

`PDFFactory.makeFontDescriptor` gives a CID font a `PDFCIDFontDescriptor`. Its constructor passes the font's bounding
box's top and bottom as `/Ascent` and `/Descent` (`PDFCIDFontDescriptor`, line 46). The font's ascender and descender,
which the loader reads (`OpenFont.determineAscDesc`) and the non-CID branch passes, are never used. The code is Apache's
and the same on `main` fef45a4e4.

Every font docx4j embeds is CID (Identity-H), so every one declares its box.
- **No layout effect.** docx4j's PDF and one with only the descriptors corrected render pixel for pixel alike
  (docx4j-cc).
- **What it does change:** a viewer's selection highlight follows the declared values (Jason, in Chrome), and so do
  text extraction's word boxes.
- **Cambria from `cambria.ttc`:** the collection's faces share one box, which Cambria Math sets: 3116 and -2463 per
  1000 units. pdftotext gives a regular Cambria word a box 37.5pt tall at 11pt.

## 2. What Word declares

Read from three of Word's PDFs on the bridge share (`c078c-toc`, `s4c-008304ae`, `nr-cm-60-tblpr-children`), and from
the fonts' tables with fontTools:

| Font | hhea | OS/2 typo | Word's `/Ascent` `/Descent` | FOP's ascender and descender |
|---|---|---|---|---|
| Cambria | 950 / -222 | 778 / -222 | 950 / -222 | 777 / -222 |
| Segoe UI, and its Bold | 1079 / -251 | 728 / -210 | 1079 / -210 | 728 / -210 |
| Aptos | | | 939 / -282 | Akasia, docx4j's clone: 939 / -282 |

- **Word's rule:** hhea's ascender (in these fonts the same as `usWinAscent`) and the OS/2 typo descender, not hhea's.
  Segoe UI shows the difference: its hhea descender is -251, and Word writes -210.
- **Arial and Times New Roman** fit the rule too: Word declares 905/-210 and 891/-216. Their tables weren't read here,
  since the corpus fonts hold their clones.
- **Word's `/FontBBox`** spans the typo descender to the typo ascender, not the glyph box.

## 3. The change

**A, upstream-bound.** A CID font's descriptor declares the font's ascender and descender, as a single-byte font's
does.
- `PDFCIDFontDescriptor` gains a constructor taking the ascent and descent. The old one passes the box's, as before,
  for any other caller.
- `PDFFactory` passes `desc.getAscender()` and `getDescender()`.

**B, the fork.** A TrueType or OpenType font's descriptor declares Word's values, CID or not.
- **`OpenFont.getWordAscent()`:** hhea's ascender, or the font's where hhea gives none.
- **`OpenFont.getWordDescent()`:** the OS/2 typo descender. hhea's where the font has no OS/2 table, or its typo
  descender lies above the baseline (CR-015's sign error). The font's where neither is usable.
- **`OFFontLoader`** records both on the font (`CustomFont.setWordAscentDescent`).
- **`PDFFactory`** declares them in place of the font's own where they are known. A font loaded otherwise (Type1, font
  metrics XML) declares its own, as in A.

Nothing laid out or drawn changes: the font's ascender and descender, which layout uses, are untouched.

Values per 1000 units:

| Font | Before | A (FOP's) | B (Word's) |
|---|---|---|---|
| Cambria | 3116 / -2463 | 777 / -222 | 950 / -222 |
| Segoe UI | 1298 / -411 | 728 / -210 | 1079 / -210 |
| Georgia | 949 / -303 | 756 / -216 | 917 / -217 (from its tables; no Word PDF read) |
| Akasia | 959 / -303 | 939 / -282 | 939 / -282 |

## 4. Tests

**The fork:** `FontDescriptorAscentTestCase`, DejaVu LGC Serif (hhea 928/-236, typo 759/-240 as FOP converts it,
box -347 to 1242):
- a CID font declares 928 and -240, its `/FontBBox` still the glyph box;
- a single-byte font declares the same;
- the CID descriptor's two constructors.

Without the `PDFFactory` change, the first two fail (1242, and 759).

**Upstream:** `CidFontDescriptorTestCase` on `FOP-cid-descriptor-ascent`, the same three with A's values (759 and
-240). On `main`'s `PDFFactory` the CID test fails, giving 1242.

CI's command (`mvn -B package checkstyle:check spotbugs:check`): 4250 tests, 0 failures, 5 skipped; checkstyle 0;
spotbugs 0.

**Drop r93**, at `~/fop-renderers/r93-CR-049-d6b0dc9ae/`:
- core sha256 e904ab0e...: the build of d6b0dc9ae's code;
- util and events: r92's.

**Corpus, r93 against r92** (the 556 documents of the four corpora, b485's FOs, through RenderFo):
- every one rendered;
- every one differs from r92 only in its descriptors' `/Ascent` and `/Descent`, and in the cross-reference offsets
  those shift.
- 86 embedded fonts changed. By count:

| Font | Before | After |
|---|---|---|
| Carlito | 1014 / -258 | 952 / -250 |
| Tinos | 981 / -303 | 891 / -215 |
| Arimo | 1042 / -389 | 905 / -211 |
| Cambria | 3116 / -2463 | 950 / -222 |
| Cambria Bold | 1046 / -298 | 950 / -222 |
| Tahoma | 1034 / -418 | 1000 / -206 |
| Calibri Light | 952 / -268 | 750 / -250 |

- A Type1 font keeps its values (NimbusSansNarrow 718 / -282), as does Wingdings, its typo descender above the
  baseline (898 / -210).

## 5. Not addressed

- **`/FontBBox`** stays the glyph box, Cambria's that of the whole collection. Word writes the typo range. Chrome and
  pdftotext go by `/Ascent` and `/Descent`, and a tool that reads the box would still see it.
- **A font with no hhea ascender** gets its own values. So does a font loaded otherwise than by `OFFontLoader`.
- **A symbol font with a typo descender above the baseline** (Wingdings): B falls back to hhea's descender. What Word
  writes there is unmeasured.

## 6. Gate

docx4j-cc, on a drop:
- 0 movers and events equal, since nothing laid out moves;
- every embedded font's descriptor changed;
- its sample's words selected and extracted at Word's heights.

**Gate: PASS** (docx4j-cc, 2026-11-17).
- b525 is b524's docx4j classes (2e83be83b) with r93's core in place of r92's, util and events byte-identical. Against
  b524: 0 movers, every event count equal, 561 documents scored, 40 capabilities on the scoreboard.
- **Item 77's sample on r93:**
  - Cambria and Cambria Bold 950/-222;
  - Georgia 916/-216 (§3's 917/-217 was rounded from the tables);
  - Segoe UI 1079/-210;
  - Akasia 938/-281, against Word's Aptos 939/-282;
  - Arimo 905/-211.
- pdftotext's Cambria word is 12.9pt tall, where it was 37.5pt on r92. The page renders pixel for pixel as on r92.
- Recorded in Enterprise `attempts.md` and item 77's Fork line, uncommitted there.
