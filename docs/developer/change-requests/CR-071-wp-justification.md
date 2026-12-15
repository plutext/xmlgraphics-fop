# CR-071: WordPerfect justification, and Word's 0.25 space floor

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 0eb24bb2a on 2026-12-08, on Jason's word ("yes"), after docx4j-76's gate on drop
  r114 (x628 and x629 on r7910, §7). Built on branch `CR-071-wp-justification`, cut from `2.12-docx4j.4` at 4e6fdfd17
  (CR-070 §9's merge record; code 7ce7b60cf).
  - Ordered: by Jason here on 2026-12-08 ("yes to both"), after docx4j-76's hand-off of Enterprise §6.6 item 104 and
    its request for the 0.25 default; the same word merged CR-070 §9.
- **Serves:** Enterprise CR-001 §6.6 item 104: under `w:compat/w:wpJustification` below compatibility mode 15, Word
  keeps a justified line's next word within an allowance of about 18.7pt and squeezes the line, where Word mode sends
  the word down. Four statutes in docx4j's neurotic-docx-bench cut lose 1,449 lines to it. And Word's floor for a
  compressed space in ordinary justification, 25%, where Word mode's default was 0.245.
- **Capability:** `wp-justification`, the 42nd. docx4j writes `docx4j:wp-justification` on `fo:root` only where it
  is present, and keeps writing `docx4j:space-shrink="0"` below mode 15. The 0.25 default needs no capability.
- **Upstream:** none. Word's rules, in Word mode.
- **Registry:** `fop/CR-071`, done.

## 1. The failure

docx4j-76's hand-off, 2026-12-08. The neurotic-docx-bench cut (872 web-crawled documents, scored as n623) has four
statutes in Courier New 12pt, justified, at compatibility mode 14 with `w:compat/w:wpJustification` ("justify like
WordPerfect 6.x"). Word keeps words on lines that Word mode sends down, and the four lose 1,449 lines, about a fifth of
the cut's class 2 deficit. Below mode 15 docx4j writes `docx4j:space-shrink="0"`, Word's rule without the flag, so
Word mode never compresses a justified line there. The documents are scoring material only and never enter a
repository; docx4j's register cause is causes/wp-justification-compression.md.

## 2. Word's rule, measured

docx4j-76's probes wp-justification-* (docx4j's Corpus.java, docx4j 59cd32963, 0ec8e9117, a1669d0b3), Word
16.0.20326.20318 on the C2255, cut by hand and through the bridge, whose controls matched the hand cuts glyph for
glyph.

- **The flag alone does it.** Next words brought up: the flag alone 83 of 112; all 36 WordPerfect preset flags 83;
  the preset without it 3; no flag 3. The 3 are construction artefacts.
- **At mode 15 the flag changes nothing:** mode 15's own rule (c < s/2, the cap) stands.
- **At modes 14 and 12 (identical) there is no ratio rule and no per-space cap.** A justified line keeps its next
  word when its natural width, that word included, exceeds the available width by at most an allowance A.
  - On a 468pt measure, A is in (18.22, 19.83]pt, whatever the face (Liberation Serif, Arial, Courier New), the size
    (10, 12, 14pt), the spaces (6 to 24) or the letters (42 to 115).
  - Liberation Serif took cases needing 50% of every space.
  - Whether A is a fixed amount or about 4% of the line (18.72pt) was open. Probe wp-justification-measure-compat14
    (Word's round gold-w2, docx4j-76, 2026-12-08) settled it: **a share of the line**, in (3.82%, 3.94%]. Word kept
    7.96pt and refused 9.22pt on a 234pt measure, 12.93 and 14.14 on 351pt, 17.87 and 19.11 on 468pt (Liberation
    Serif 12, 6 or 12 spaces). docx4j writes "3.9%" since docx4j 161b8d51b. On r114, against "18.9pt": the measure
    probe 0.8022 to 1.0000, the ndb cut +40 lines, none down.
- **The squeeze** (wp-justification-capacity-compat14, Liberation Serif 12pt, 468pt; a drawn advance is the next
  glyph's x less this one's):
  - On 6-space lines that kept the next word, at excesses of 5.85, 7.85, 9.84, 11.85, 13.84, 15.84 and 17.83pt:
    - the spaces were drawn at 2.35, 2.35, 2.35, 2.31, 2.31, 2.28 and 2.24pt for 3.00 (0.65 to 0.76pt off each,
      nearly constant);
    - the 93 to 95 letters lost on average 0.024, 0.045, 0.066, 0.085, 0.105, 0.123 and 0.142pt (at most 0.35 to
      0.53pt on one).
  - So the word spaces saturate near 21 to 25% of a space, and the letters take the rest, growing with the excess.
  - On 24-space lines whole-dot rounding at 300 dpi is as large as the effect.
  - Courier New's glyphs and spaces were drawn at 6.96pt for 7.2.
- **Only a squeezed line narrows its glyphs.** A line that does not keep the next word is stretched, its glyphs at
  their own widths (mean +0.004pt, at most 0.108, rounding at 300 dpi). The 6-space lines at an excess of 19.83pt or
  more drop the next word and draw their spaces at 4.29pt.
- **A paragraph's last line keeps its word under the same rule** (gold-w2: 17.87pt kept, 19.88 refused, at 468pt),
  as §4.1 builds it.
- **Not measured:**
  - an allowance under CR-024's segments;
  - anything outside justified paragraphs.

## 3. The cause

Word mode's greedy fit, `WordLineLayoutManager.WordLineBreakingAlgorithm.considerLegalBreak`, keeps a word that
overflows only through two tests:

- `fitsByShrinkingSpaces`: at most maxSpaceShrink of the line's spaces;
- `worthCompressing`: c < s/2.

`docx4j:space-shrink="0"` below mode 15 closes both altogether.

The squeeze also reaches the text only through the word spaces' glue, whose shrink is a third of a space (letter
spacing "normal" has none). So a 6-space line absorbing 18.7pt would run its spaces past their minimum, toward
nothing, and report an overflow. `LineLayoutManager` gives a line not justified (the paragraph's last) no ratio at
all where its glue cannot absorb its excess.

## 4. The change

### 4.1 WordPerfect justification

- **The signal:** `docx4j:wp-justification` on `fo:root` (`WordLayoutElementMapping.WP_JUSTIFICATION`), the
  allowance, as either of:
  - a length: points, or pt, in, mm, cm or pc;
  - a percentage of the line's width.

  Absent, 0, or unreadable: off. The interface was agreed with docx4j-76 on 2026-12-08. Reading both forms lets
  docx4j write whichever the measure probe supports, with no second change here.
- **The fit** (`considerLegalBreak`): in a justified paragraph, a line keeps its next word when its excess is at most
  the allowance. A percentage is of the line's width: under CR-024's segments, the segment's.
  - There is no maxSpaceShrink cap and no c < s/2 test.
  - The paragraph's last line is broken the same way, since the breaker does not know it is last: Word's rule there
    too, measured in round gold-w2 (§2).
  - Unchanged: hyphenation fragments (maxHyphenSpaceShrink, capped by space-shrink, so 0 below mode 15), the
    emergency break, and ragged paragraphs.
- **Which lines are squeezed:** `commit` records a line committed within the allowance with a negative difference,
  by its node (`squeezedNodes`). `LineLayoutManager`'s new seam `isSqueezedLine` reads that record.
- **The squeeze** (`LineLayoutManager.LineBreakingAlgorithm.updateData2`, whatever the line's alignment):
  - The spaces give up to `WP_SPACE_SHRINK`, a quarter of their natural width after the line's last tab (seam
    `spaceSqueeze`). That goes through the line's ratio, limited by the glue's shrink.
  - The letters give up the rest, `LineBreakPosition.letterSqueeze`.
  - The line's lack counts the letters' share, so a squeezed line reports no overflow and is not CR-023's mark.
- **Drawing it:**
  - `addInlineArea` passes the letters' share to the line's text managers as `LayoutContext.letterSqueeze`, per
    millipoint of the line's letters' width (seam `letterSqueezeRatio`, from its text boxes, spaces left out).
  - `TextLayoutManager.addMappingAreas` takes its area's share by its letters' width (`lettersWidth`), as negative
    letter spacing over the area's letter gaps. Any remainder of the division goes to the word spaces, and the area's
    width is exact.
  - The renderer applies letter spacing to every glyph and every space and takes it back off each space (FOP's own
    arithmetic), so a word space keeps the width the ratio gives it. The words stay apart by at least three quarters
    of a space.
  - A leader's pattern is not squeezed (`ContentLayoutManager`, as it already zeroes the ratio).
- **A quarter** is from §2's Liberation Serif lines (0.65 to 0.76pt of 3pt). It is also Word's own floor for
  ordinary justification (§4.2). Courier New's reading (spaces at 6.96pt for 7.2, a dot) does not fit it: there Word
  takes much more from the letters than this does. The score reads the break decision, not glyph x positions
  (docx4j-76), and this keeps words apart. docx4j-76's reading was spaces first, then the letters; the model is
  taken from it.

### 4.2 Word's floor for a compressed space: 0.25

`WordLayoutSettings.DEFAULT_MAX_SPACE_SHRINK` goes from 0.245 to 0.25 (docx4j-76's request, 2026-12-08).

- **Word's round gold-w1** (probe justified-compression-floor): c from 23.5 to 26.5% by 0.5 against s 80, in Times New
  Roman, Arial, Calibri and their clones, at 11 and 12pt.
  - Every face took 24.5 to 24.9%.
  - Five of the six face and size cells took the case built at 25.0%. Arial and Liberation Sans 12 refused theirs,
    and Liberation Serif 12 refused 25.1%.
  - Every face refused 25.5% and above.
  - Word lays out with exact advances.
- **docx4j's gate x624 against x623r**, on its mode-15 documents only, where an explicit 0.25 is what a 0.25 default
  would be:
  - lines: real +20, real2 +27, real3 +9, real-c2 +11, the probes +2, the ndb cut +112, +181 in all;
  - 33 documents up, 3 down, no page count lost.
  - Of the corpus lines 0.25 brought up, measured at 24.51 to 24.97% in x624's PDFs, Word kept 55 and refused 8. The 8
    are in four documents, and one of them refused 24.81% while accepting 24.83% and 24.87%, so something particular
    to those documents decides them, not the floor.
- **Why the fork's default:** `documentSpaceShrink` takes an explicit `maxSpaceShrink` as given, uncapped by
  `docx4j:space-shrink`. So docx4j could not pass 0.25 without switching compression on below mode 15 (its first try,
  x624 on every document, cost the older ones 5 points). docx4j sets its own `WordLayoutCustomizer` constant to match
  once a drop carries this.

## 5. Tests

- `WpJustificationTestCase` (Word mode, Courier 12pt on a 216pt page, which holds 30 characters):
  - a word 14.4pt over stays within an allowance of 18.72pt, 0.26in or 8%, and goes down without the attribute;
  - 21.6pt over goes down; 6% (12.96pt) is too little;
  - a ragged paragraph, an allowance of 0 or an unreadable one, as before;
  - the squeezed line's text fills the page's 216pt exactly, its letter spacing negative, each space at least three
    quarters of its width, and no lineOverflows event;
  - a 7.2pt excess comes from the spaces alone;
  - the last line keeps its word and is squeezed.

  With the rule switched off, five of the eight fail; the other three are the guards where the word goes down.
- `WordLayoutSettingsTestCase.testDocx4jDefaults`: 0.25.
- `Docx4jHooksTestCase`: `wp-justification`, 42 capabilities.

On the test's line, drawn as PDF and read with mutool: letters 7.011pt for 7.2, spaces 5.588pt, and the last glyph
ending at 216.003pt.

## 6. Not addressed

- Word's distribution of the squeeze beyond Liberation Serif's 6-space lines (§4.1): Courier New's whole-dot reading,
  and whole-dot rounding generally.
- Segments: an allowance under CR-024's segments is unmeasured. The last line and the allowance's form were settled
  by Word's round gold-w2 (§2): a share of the line, 3.9%, the last line alike.
- Stretching under the flag: §2's (b) finds stretched lines' glyphs at their own widths, as Word mode draws them.

## 7. Drop and gate

**Drop r114:** `~/fop-renderers/r114-CR-071-7ce7b60cf/`, core sha256
1733fdd1cbd3c6c04c93cdc4e69b19ba754e098954be9e6fbe76b91f6e568132; util and events are r113's files, the build's equal to
them entry for entry. CI's command: 4359 tests, 0 failures; checkstyle 0; spotbugs 0.

**The corpus against r113** (the fork's 556 documents through docx4j's RenderFo, 17:46:01 to 18:06:04 on 2026-12-08,
every render exiting 0; `corpus/run114.sh`, `cmp114.py`, `linesum114.py`; `out114/` for the next drop): 541 the same,
15 changed.
- **All 15 are the 0.25 default.** No corpus FO carries `docx4j:wp-justification` (docx4j writes it only on the
  capability), and all 15 are mode-15 documents with no `docx4j:space-shrink`. None of the 351 FOs that carry
  `docx4j:space-shrink="0"` changed.
- 14 have one or two changed groups of lines in justified paragraphs, the text the same. The pulled-up line checked,
  13419's ("... the parent company"), has its 18 spaces compressed by 24.71% of their width, between the old 0.245
  and Word's 0.25.
- real2 8814 has one page fewer (37 to 36), its text differing only in page numbers (its TOC and footers).
- The counts of mutool's lines move in two documents (177, 10495) where justified lines are read as word fragments;
  their text is the same.

**The gate:** handed to docx4j-76 on 2026-12-08: r114 alone against x627 (the 0.25 default), then with docx4j's half
writing `docx4j:wp-justification` (the ndb cut with the four statutes against n627).

**Gated PASS 2026-12-08** by docx4j-76, on the r7910 machine; the renderer line read `2.12-docx4j.4-SNAPSHOT` with
`wp-justification` among the hooks.
- **x628, r114 alone against x627** (docx4j 5a83d8a5a): real +27, real2 +33, real3 +49, real-c2 +17, the probes +2, the
  ndb cut +122. 49 documents up, 4 down, one page count gained (real2 8814), no errors.
  - The four down are x624's knife edge: 13419, ndb 260b98f6e8 and 31665191de, and one more. The corpus lines the
    floor brings up measured 24.5 to 24.97%; Word kept 55 and refused 8, in four documents (§4.2).
  - Nothing below mode 15 moved. The probe justified-compression-floor went from 0.9525 to 0.9941.
- **x629, docx4j's half on r114 against x628** (docx4j 74e7d0e79, writing `docx4j:wp-justification="18.9pt"`):
  - the four corpora and the probes otherwise unchanged;
  - the ndb cut +1,728 lines, 5 up, 0 down, 2 page counts gained: 041ec70002 0.2898 to 1.0000 (37 pages to Word's
    35), 8a1cf7652a and 0e847e911d to 1.0000, 89f9e4fb28 0.9954 (16 pages to 15), and its redline twin 0.4605 to
    0.9328;
  - the probes wp-justification-alone and -preset 0.5193 to 1.0000, capacity-compat14 and -12 0.6944 to 1.0000; the
    controls (none, preset-without, alone-compat15) unchanged at 1.0000.

The breaks match Word's wherever they can be read. **x629 on r114 is the fork's baseline.** The measure probe (a fixed
allowance or a share of the line, and the last line) came in with Word's round gold-w2 the same evening: a share,
3.9%, which docx4j writes since 161b8d51b, and the last line alike (§2).

**Merged 2026-12-08** at 0eb24bb2a on Jason's word ("yes"); the merged head's unsigned release build has jars equal to
r114's, entry for entry.
