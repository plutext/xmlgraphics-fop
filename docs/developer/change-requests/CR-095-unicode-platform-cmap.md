# CR-095: A font whose only Unicode cmap is the Unicode platform's

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` at ae646549d on 2026-12-15 (a merge commit), on Jason's word here ("merge"), after docx4j-76's Linux
  gate x812/x813 on r152 (§5.1); the Mac bench render on r152 not yet run. Built on branch
  `CR-095-unicode-platform-cmap`, cut from `2.12-docx4j.4` at 6fe9f9467 (code e8fe9704a and 8123d15cc), drop r152. sbix
  faces are left to the caller (§7, 3).
  - Ordered: by Jason here on 2026-12-15, "Build it".
  - Filed 2026-12-14 from docx4j-76's report and patch (its font work, which Jason ordered in its session).
- **Serves:** Enterprise CR-001 §6.6 item 125. docx4j's side is committed at 6ca1141b4 (unpushed), and it changes
  nothing with today's renderer.
- **Capability:** none proposed. docx4j's `PhysicalFonts` asks the renderer's own reader whether it reads such a face,
  by reflection on `org.apache.fop.fonts.truetype`, so it needs no name to go by.
- **Upstream:** Apache's defect, and the same on Apache `main` deadc1c7e. docx4j-76 drafted a JIRA
  (`~/claude-scratch-archive/docx4j/fonts2-20261214/renderer/JIRA-draft.txt`). Filing it and pushing an upstream branch
  are Jason's.
- **Registry:** `fop/CR-095`, done.

## 1. The case

docx4j-76 found that 159 faces macOS ships have no Microsoft-platform (3,x) cmap subtable, only a Unicode-platform
(0,x) one. These include Helvetica, Helvetica Neue, Times, Courier, Geneva, Lucida Grande, Futura, Didot, Hoefler Text,
and PT Sans and PT Serif. The fork refuses them:

    Unsupported TrueType font: No Unicode or Symbol cmap table not present. Aborting
    java.io.IOException: The font does not have a Unicode cmap table: ...

So FOP's auto-detection skips them, and a configured one fails to load. Word for Mac draws these faces. docx4j draws
substitutes (Helvetica as Arimo, Geneva as Arial).

Read here (2026-12-14) from docx4j-76's copies of four faces (in its scratch folder, never in a repository):

| face | cmap subtables |
|---|---|
| Geneva.ttf | (0,3) format 12 only |
| Helvetica.ttc | (0,3) format 4, then Macintosh (1,x) format 6 |
| Courier.ttc | (0,3) format 4, then (1,x) format 6 |
| Palatino.ttc | (0,3) format 4, (1,0) format 6, (3,1) format 4 |

## 2. The cause

`OpenFont.readCMAP` notes only platform 3's subtables: (3,10), (3,1) and the symbol map (3,0). With none of them it
returns false, and `OFFontLoader.read` throws. But a (0,x) subtable is a Unicode map in the same formats, 4 and 12,
that `readUnicodeCmap` already reads for platform 3. `readUnicodeCmap` reads by the subtable's format. It uses the
encoding id only to move a symbol font's U+F020 to U+F0FF codes into Latin-1 (encoding 0). So only the selection
refuses these faces.

## 3. The change (proposed)

This is docx4j-76's patch (`fop-unicode-platform-cmap.patch` beside the JIRA draft). It changes `readCMAP` only:
- It remembers the first (0,0) to (0,3) subtable (the BMP) and the (0,4) subtable (the full repertoire).
- It uses one of them only where the font has no platform 3 subtable, (0,4) before (0,3), as (3,10) comes before
  (3,1).
- It reads them as Unicode maps, never with the symbol rule.
- It leaves (0,5), variation sequences in format 14, and (0,6), last resort in format 13, unread. Neither is a map of
  this kind.

A font with a platform 3 subtable is read exactly as before.

## 4. Tests (when built)

The test needs no new font file. It takes the test tree's `DejaVuLGCSerif.ttf`, already redistributable, and
relabels its (3,1) record (0,3) in memory. That font then has only (0,3) subtables. The test checks:
- the relabelled font loads;
- its glyph mapping equals the original's;
- without the change, it fails to load.

## 5. Measured

- **docx4j-76** made an experiment jar: r151's core with the patched `OpenFont`, sha256 44a4e130.... It ran it on the
  bench Mac over 1000 documents, with 0 failed.
  - 24 PDFs change face: 18 Helvetica, 3 Helvetica Neue, 2 Geneva and 1 Lucida Grande. No page count changes.
  - ab517eeffc (Geneva): lines matching Word went from 17 to 30 of 37, and the median |dy| from 47.3 to 0.02pt.
  - Registering these faces without the renderer's fix failed 5 of 15 conversions. That is why docx4j asks the reader
    first.
- **Here** (2026-12-14), each font was loaded as `OFFontLoader` loads it (`TTFFile.readFont`), first on r151 and then
  on the experiment jar:
  - Geneva, Helvetica (sub-font Helvetica), Courier and the relabelled DejaVu are refused on r151 and read on the
    experiment jar.
  - The relabelled DejaVu has 148 cmap segments, the same as the original's.
  - DejaVu and Palatino read on both jars.
  - The probe is in `~/fop-session-tools/2026-12-14-cr095-cmap0/`.

- **The build** (2026-12-15):
  - CI's command on r7910 at 8123d15cc: 4514 tests, 0 failures; checkstyle 0; spotbugs 0. The first run, at
    e8fe9704a, failed checkstyle only, on the new test's import order.
  - `UnicodePlatformCmapTestCase` passes its 3 cases with the change and fails all 3 on r151.
  - Drop r152 is at `~/fop-renderers/r152-CR-095-8123d15cc/` (r7910 `~/cp/r152/`). Its core jar's sha256 is
    d0f251965e7cd185137729ab7674714f7da3ca6148b0e87f0ef511c659ea5047. Its events and util jars are r151's. Against
    r151's core, only `OpenFont` and its inner classes differ.
  - r152 reads Geneva, Helvetica, Courier, Times Roman and the relabelled DejaVu, with the experiment jar's segment
    counts.
  - fs9 r152 against r151 on r7910: 554 of 556 the same; the other two are the time fields of 5361 and 11875. No
    corpus font lacks a Microsoft-platform cmap on Linux.

### 5.1 The gate

- **Linux, PASS** (docx4j-76, 2026-12-15, 07:58 to 08:09 AEDT on r7910): x812/x813 is fs108 with r152's core (sha256
  checked), against x808/x809 (fs108 on r151).
  - All 11 sets are unchanged, with 0 documents changed in any: real, real2, real3, real-c2, the probes, ndb n and o,
    cn, ndb n balloons, cn balloons and the cr100 probes.
  - The four corpora's scoreboards are byte-identical to x808's.
  - Events are equal per kind.
  - The renderer line reads 53 hooks, as r151's.
  - As predicted: no corpus font lacks a Microsoft-platform cmap.
- **The merged head** (ae646549d, on r7910): CI's command 4514 tests, 0 failures; its core jar, from CI and from its
  unsigned release build, equal to r152's entry for entry, events and util differing only in the manifest.
- **The Mac bench render on r152, PASS** (docx4j-76, 2026-12-15, 08:32 to 08:38 AEDT, Word for Mac's machine, macOS
  26.4.1, on Jason's word in its session: "run Mac bench render on r152"). Two lanes over the bench's 1000 documents,
  each with its own font cache, both writing 1000 of 1000 with 0 failed:
  - control: the experiment jar's core (44a4e130...) with fonts2's final docx4j jars;
  - candidate: the same set with r152's core (d0f25196...).
  - **Control against r152: 2 of 1000 differ,** both clock fields (c1a1763682, c997f74452: the time printed, three
    minutes apart). Fonts, pages and every line's match and dy against Word are identical. So r152 draws as the
    experiment jar did.
  - **The base (r151) against r152:** 25 documents change face, and no page count changes. 24 are the experiment's
    (Helvetica 18, Helvetica Neue 3, Geneva 2, Lucida Grande 1). The 25th, 67f497f378 (Cambria to Microsoft YaHei),
    is docx4j's own 微软雅黑 fix (aabdd4eec), not the renderer.
  - ab517eeffc: lines matching Word 17 to 30 of 37, median |dy| 47.28 to 0.02pt. Its redline 73cbfcf155: 18 to 31 of
    55, 42.84 to 0.02. 476ab12079 (Helvetica Neue): median |dy| 49.44 to 1.44.
  - The experiment's table had b72ad4f19a (Courier) too. Under docx4j's 6ca1141b4 as merged, macOS's Courier and Times
    stay unregistered, so it doesn't change here: docx4j's choice, not the renderer's.
  - The base's other 11 differences are layout only: docx4j's own changes between the base's jars and the final ones,
    and the two clocks.
  - Files: `~/claude-scratch-archive/docx4j/fonts2-20261214/renders/{r152,r152-ctl}/`; `r152-ctl-vs-r152.tsv`,
    `base-vs-r152.tsv` and `fix-vs-r152.tsv` beside `fulldiff.tsv`.
  - The head block above still says the Mac render was not yet run. It stays as it was when the registry baselined it
    at the merge's record commit; this section supersedes it.

## 6. Not covered

- **CFF outlines in a .ttc:** 99 macOS faces, among them Hiragino, Apple SD Gothic Neo and Kohinoor, are refused for a
  different reason ("'loca' table not found"). This is docx4j-76's reading, not measured here.
- **sbix faces:** with the change, Apple Color Emoji's cmap becomes readable. Its glyphs are sbix bitmaps, which FOP
  can't draw. docx4j refuses an sbix face itself. FOP's own auto-detection on a Mac would register it (§7, 3).
- **Single-byte encoding mode:** not measured. docx4j uses CID mode, FOP's default for TrueType.

## 7. Decisions for Jason

1. **Build it.** Decided 2026-12-15: "Build it". It would go on its own branch from `2.12-docx4j.4`, with the test of
   §4. Then CI on r7910, a drop, fs9 (which should be the same, since no corpus font lacks a platform 3 cmap), and
   docx4j-76's gate. No capability.
2. **Upstream.** Proposed: an upstream branch against Apache `main` with docx4j-76's JIRA text. The post and the push
   are Jason's.
3. **sbix faces in FOP's own loader.** Either leave them to the caller, as the patch does (recommended: it is the
   smallest change, and docx4j already refuses them), or refuse a face whose glyphs are sbix bitmaps only.
   - Jason asked instead what drawing sbix bitmaps would take. That became `fop/CR-097`, proposed (sbix and CBDT
     drawn as pictures). This build leaves sbix faces to the caller, as docx4j-76 agreed.
