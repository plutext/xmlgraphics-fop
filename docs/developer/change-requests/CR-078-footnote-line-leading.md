# CR-078: Word mode counts a page's last line whole above a footnote area

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 96b74c60d on 2026-12-09, on Jason's word ("Merge CR-078"), after docx4j-76's gate
  on drop r128 (x652 and x653, §8). Built on branch `CR-078-footnote-line-leading`, cut from `2.12-docx4j.4` at
  afa98a513 and rebased onto it at ab04aeb62 (CR-079, CR-080); the rule gated on mode 15 (code fc45d5ff2, §8).
  - Ordered: by Jason here on 2026-12-09 ("fix item 111"), after the trace he ordered first ("trace cause 6 and
    record it"); revised on his word ("Revise CR-078") after Word's round gold-w18.
- **Serves:** Enterprise CR-001 §6.6 item 111: a double-spaced page with footnotes takes one more line than Word's
  (Word's round gold-f4; ndb 689072d58f).
- **Capability:** `footnote-line-leading`, the 44th: docx4j writes `docx4j:footnote-line-leading="true"` on fo:root
  from compatibility mode 15.
- **Upstream:** none; Word mode's leading is the fork's (fop/CR-031).
- **Registry:** `fop/CR-078`, done.

## 1. The failure

Word's round gold-f4 (docx4j-76, Word 16.0.20326.20440; probes footnote-fit-line-extent-auto480, -auto240, -exact28,
18 one-page cases each, a spacer stepped by eighths of a pitch, Liberation Serif 12 lines past the foot, a 10pt note
of one or two lines):
- **Double spacing (480 auto):** Word keeps a page's last body line above its footnotes only when the line's text
  bottom is 27.1 to 29.2pt above the first footnote line: the line's whole height, the ≈13.8pt double spacing adds
  below the text included. The fork keeps it at 13.0 to 15.3pt: 9 of the 18 cases a line more than Word's.
- **Single (240 auto) and exact 28pt:** all 36 cases as Word's (no space below the text).
- **At a plain page foot** the space below the last line may hang below the margin, in Word and in the fork.

ndb 689072d58f (docx4j-76's ndb triage, cause footnote-fit-line-extent): double-spaced, footnotes on 13 pages; the
pages differ by a line or two for 52 pages, the footnotes landing elsewhere.

## 2. The cause

The fork's own, Word mode since fop/CR-031 (traced 2026-12-09, Enterprise item 111):
- Word mode's line manager emits each line's leading below its text as a `LeadingGlue` after the break that follows
  the line; for a paragraph's last line `WordFlowLayoutManager.moveLeadingBehindBreaks` moves it behind the next
  break. At a page break the glue opens the next page and is discarded: Word's rule at a plain foot.
- `PageBreakingAlgorithm.computeDifference` counts the page's content up to the break, plus its footnotes and their
  separator, never the glue after the break. So above a footnote area the last line's leading was not counted.

## 3. The fix

**`PageBreakingAlgorithm.computeDifference`:** where the page places footnotes (all those pending, or a split's part)
or holds a float's page's footnotes (fop/CR-041's case), the `LeadingGlue` right after the break is counted with the
page (`leadingAfterBreak`). A page without footnotes is as before. Only Word mode makes `LeadingGlue`, so FOP's own
layout is unchanged.

## 4. Tests

**`FootnoteLineLeadingTestCase`** (Word mode; Times 12pt double spaced, a 13.8pt text box on a 27.6pt pitch; a one-line
10pt note cited in the first line; a body 282.5pt tall holds nine lines and the note whole, ten with the last line's
text but not its leading):
- each line a paragraph (gold-f4's shape), and the lines one paragraph's: nine lines (was ten);
- without the note: ten, the leading hanging below the foot, in both shapes;
- a body of 290pt, where the tenth line's leading fits above the note: ten.

Without the fix the first two fail; the others pass either way.

## 5. Measurements

- **An overlay of the same rule on r119** (`~/fop-session-tools/2026-12-09-footnote-fit/`, the trace's): gold-f4
  auto480 9 of 18 cases at Word's body lines to 18 of 18; auto240 and exact28 18 of 18 either way; 689072d58f lines on
  Word's page 1186 to 1449 of Word's 1486, 52 pages either way.

On r124 (§7):
- **CI's command:** 4393 tests, 0 failures; checkstyle 0; spotbugs 0.
- **gold-f4 on r7910:** auto480 9 of 18 cases at Word's body lines on r123, 18 of 18 on r124; auto240 and exact28 18
  of 18 on both. **689072d58f:** 1186 to 1451 lines on Word's page (of 1486), 52 pages on both.
- **The corpus, r124 against r123 on r7910:** 545 of 556 the same; 5361 and 11875 in their time fields; **nine moved,
  most away from Word** (lines on Word's page, r123 to r124):
  - real3 4899: 2202 to 1449, 80 pages to 81 (Word 80);
  - 2451: 2045 to 1885 (real-c2) and 2019 to 1929 (real3), 71 pages to 72 (Word 71);
  - real2 5743: 372 to 274, 17 pages to 18 (Word 17); real2 6960: 1894 to 1879; real3 11231: 58 to 34;
  - real-c2 7320: 2751 to 2750; real3 7320: 1286 to 1370; real2 1587: 135 to 167.
- **Read on the movers** (corrected 2026-12-09, below):
  - **Retracted: "the rule fires on a page with no footnote".** The trace's page 2 was the second page of its element
    list, which begins at 4899's "HYRJE" (document page 4): it is document page 5, which carries footnote 1 in Word
    and on r123. The rule fired where notes are drawn. 4899's document page 2, a table of contents, changed because
    its entries print page numbers (fields): a later page broken differently changes them, and the contents lines
    with them. No phantom notes.
  - **On the first page that differs and is not a contents page, every one holding notes:**
    - Word keeps the line r124 moves, at a break inside a paragraph: 4899 p22, 11231 p23, 6960 p41; at a
      paragraph's end with 41 note lines on the page: 2451 p15 (real-c2 and real3). r123's page is Word's page in
      4899 and 2451.
    - Word moves it, as r124 does: real3 7320 p8, inside a paragraph.
    - real-c2 7320 p22, 5743 p9, 1587 p14: the pages already differed from Word's; no reading.
  - So the rule as built is broader than Word's; gold-f4 measured only paragraph-final, double-spaced lines with one-
    or two-line notes. Word's round gold-w14 (docx4j-76, ordered by Jason) measures a break inside a paragraph at
    double and 1.5 spacing, and a page whose note is cited later.

### 5.1 Word's round gold-w14 (docx4j-76, 2026-12-09)

Ordered by Jason ("Item 111: yes to both"): gold-f4's 18 stepped cases with the body one paragraph (w:br lines, and
wrapping prose) at double and 1.5 spacing, the lines-per-paragraph control at 1.5, and a page whose note is cited
later.
- **Word** counts the line's whole height above a footnote area at a break inside a paragraph as at a paragraph's end,
  w:br or wrapped, and at 1.5 spacing (≈6.9pt below the text) as at double. The page with no note carries no space.
- **r124** matches Word's last body line on 211 of 216 pages (r125, without the rule, 165): br-auto480 36 of 36,
  wrap-auto480 54 of 54, br-auto360 35 of 36, wrap-auto360 52 of 54, lines-auto360 35 of 36. The miss is C17 in each
  1.5 probe (a 2-line note): Word keeps line 30 with a 22.3pt gap, r124 moves it, a knife edge of about 0.5pt.
- So the rule's shape is Word's where widow control is off, as in every probe. The corpus losses (§5) are breaks inside
  paragraphs where Word keeps the line, with widow control on: what the probes held fixed. A widow-control probe is
  proposed to Jason; gold-w15 (tall note areas) is running.

### 5.2 Word's round gold-w15 and 4899 traced again (2026-12-09)

- **gold-w15** (docx4j-76; tall note areas, three notes of 4 or 10 lines each cited on lines 1 to 3, double spacing):
  Word's threshold is gold-f4's. r124 matches Word's last body line on 36 of 36 pages (r125 26).
- **4899 page 22 under r124**, RETRACTED by §5.3 (read on wrong list pages; the elements are a paragraph's lines, not
  blank paragraphs) (local trace overlays, `~/fop-session-tools/2026-12-09-footnote-fit/tr78b`, `tr123`):
  the line r124 moves is not the leading's threshold at work. r123's page 22 begins at the break after element 1725,
  r124's at 1718: the same visible page 21 (its foot blank paragraphs) and page 22, but in the breaker's measure
  r124's page 22 carries 43.9pt more from its start (two 1.5-spaced lines), so at its last candidates the note area no
  longer fits (the break after "…ti shmangin" is discarded, notes and all, with or without the leading). Why the
  total-fit choice moves that boundary at blank paragraphs once the leading is counted on the pages with notes is not
  read yet.
- So every probe has Word's rule as r124 has it (gold-f4 18 of 18, gold-w14 211 of 216, gold-w15 36 of 36); the corpus
  losses come from the page breaker's choice elsewhere, which the next trace reads.

### 5.3 4899 page 22 read again (2026-12-09)

On Jason's word ("trace why 4899's page 21/22 boundary moves"); overlays `tr78b21` (r124) and `tr12321` (r123) in
`~/fop-session-tools/2026-12-09-footnote-fit/`, printing every chosen page break and the candidates around them.
- **§5.2's reading was wrong.** 4899's body list begins on document page 7, so its page 16 is document page 22, not
  19; the breaks at 1718 and 1725 end list page 18, document page 24. The elements there are a 1.5-spaced paragraph's
  lines (a 14.648pt box, the break, a 7.325pt `LeadingGlue`), not blank paragraphs.
- **The rule acts on page 22 itself.** The two paths agree to element 1431 (page 22's start) and part there: r123
  ends page 22 at 1530 with 2.3pt to spare, notes and all; counting the 7.3pt leading after that break leaves it
  5.0pt over, so r124 ends the page one line earlier, at 1527 ("…ti shm" to page 23). Every later boundary moves,
  and r124 ends with a page more. So the corpus loss is the rule, where Word keeps the line.
- **Word's page 22:** the line where r123 has it (706.5 against 706.0), the notes alike (735.3 against 734.8), the
  separator's rule 1.6pt lower (728.2 against 726.6). With docx4j's separator, a 13.43pt block whose rule lies 6.4pt
  down, Word's separator begins near 721.5 and its last line box ends near 717.8: Word keeps the line with about
  3.7pt free below it, half its 7.3pt leading. Estimated from glyph boxes and the rule, not measured from Word's
  layout.
- **So Word's rule is not r124's here.** gold-w14 measured Word counting the whole leading at 1.5 spacing (C17's
  0.5pt aside); on 4899's page 22 Word counts at most half of it. What separates them is unread: widow control (on in
  4899, off in every probe), the separator's style, the fonts (Carlito 12 here, the probes' Times). A Word round on
  4899's page 22 cut down, one factor at a time, would settle it; not ordered.

### 5.4 Word's round gold-w18: the compatibility mode decides (2026-12-09)

docx4j-76's round, seven cuts of 4899's page 22, each in 25 sections stepping the top margin from -12 to +12pt (Word
20440; base step 0 is Word's 4899 page 22 exactly). The gap is the first note line's top less the last body line's
text bottom:

| Variant (mode from Word's re-save) | Kept down to | Moved at |
|---|---|---|
| base: mode 11, widow control absent | 15.8 | 14.8 |
| widow control off, and on | 15.8 | 14.8 |
| mode 14 | 15.8 | 14.8 |
| mode 15 | 23.8 | 22.8 |
| Liberation Serif, mode 11 | 13.6 | 12.6 |
| as the probes: serif, mode 15, widow control off | 21.3 | 20.3 |

- **Mode 15** fits the last line by its whole height, the 1.5 leading counted (7.3pt for Calibri, 6.9pt for
  Liberation Serif), as gold-f4 and gold-w14 found: every probe was mode 15.
- **Modes 11 and 14** fit it by its text, as r123 does, and mode 12's corpus pages agree (11231 p23, 2451 p15; not
  measured in the round). Widow control and the fonts change nothing.
- **So r124's rule is Word's in mode 15 only.** The corpus's moved lines read by their documents' modes (from Word's
  re-saves): 4899 p22 and 6960 p41 mode 11, 11231 p23 and 2451 p15 mode 12, where Word keeps the line; 689072d58f mode
  15, where it counts it. real3 7320 p8, mode 14, where Word was read to move the line too, is no case of it: a
  mismatched pairing, RETRACTED in §8.
- **The shape this asks for**, as `space-shrink`, `wp-justification` and `kept-row-overflow` are read: an attribute on
  fo:root that docx4j writes from mode 15, `docx4j:footnote-line-leading="true"`, read only where the renderer has a
  capability `footnote-line-leading`; without it r123's rule. Built on Jason's word (§8).

## 6. Not addressed

- **Exact spacing:** gold-f4's exact28 agreed with Word in all 18 cases before this change and with the overlay
  (§5); where Word mode puts an exact line's extra was not read here.
- **A note split across pages:** the leading is counted where the page places a part of a note; Word's rule for the
  line above a continued note is unmeasured.

## 7. Drop and gate

**Drop r124:** `~/fop-renderers/r124-CR-078-e4bb7f640/`, built from branch `CR-078-footnote-line-leading` at
e4bb7f640; on r7910 at `~/cp/r124/`, its classpath `~/fork/fs9/cp-fs9-r124.txt`; core sha256
c9f35cc2a59a25a6d4c674f79d5dd61e5ede7d42d2560d77fa9e771274c9f193; util and events r119's files.
- **On r7910:** `~/fork/fs9/r124/`, `cmp-r123-r124.txt`, `one-fn/` (gold-f4's probes), `one-689/`.
- **Not handed to the gate:** the corpus moves away from Word (§5); the rule is broader than Word's. On Jason's word
  ("Item 111: yes to both") the trace was done (§5: no phantom notes, the claim retracted) and Word's round gold-w14
  ordered; the rule is to be narrowed from it.

## 8. The revision: the rule from compatibility mode 15 (2026-12-09)

On Jason's word ("Revise CR-078"), after gold-w18 (§5.4).
- **real3 7320 p8 read first.** Word's and the fork's pages part on page 2, the contents page, which ends differently;
  from page 3 the fork's pages hold other text than Word's (Word's page 7 carries note 4, r123's note 5; Word's page 8
  opens "Приказ №342н", r123's "необходимости проведения"). So §5's "Word moves it, as r124 does: real3 7320 p8"
  paired two pages that are not the same page of text, and is RETRACTED: 7320 says nothing of the rule in mode 14.
- **The branch** was rebased onto `2.12-docx4j.4` at ab04aeb62 (CR-079 and CR-080 merged), its CLAUDE.md commit
  dropped (`.4` holds that text); the README row, the `.4` release note's entry and `PageBreakingAlgorithm`'s change
  notice merged by hand.
- **The change:** `computeDifference` counts the leading after the break where the page places footnotes only where
  fo:root carries `docx4j:footnote-line-leading="true"` (`PageBreakingAlgorithm.footnoteLineLeading`, read once from
  the root, as `WordFlowLayoutManager.keptRowOverflow` reads its attribute). `WordLayoutElementMapping
  .FOOTNOTE_LINE_LEADING`; capability `Docx4jFop.FOOTNOTE_LINE_LEADING`, the 44th (`Docx4jHooksTestCase` 44).
  Without the attribute every page is as r123's, below mode 15 Word's.
- **Tests:** `FootnoteLineLeadingTestCase`'s cases carry the attribute; `belowMode15TheLastLineFitsByItsText`, without
  it, keeps ten lines above the note. On r127's classes alone the two attribute cases fail (ten lines, not nine).
- **CI's command:** 4402 tests, 0 failures; checkstyle 0; spotbugs 0.
- **Drop r128:** `~/fop-renderers/r128-CR-078-fc45d5ff2/`, built from the branch at fc45d5ff2 by CI's command; on
  r7910 at `~/cp/r128/`, its classpath `~/fork/fs9/cp-fs9-r128.txt`; core sha256
  e27669cfeafe4c32fd1e8e29380856cf5c2759c7912e519296cafbe384281b27; util and events r119's files.
- **The corpus, r128 against r127 on r7910** (fs9, which writes no such attribute): every render exits 0; 554 of 556
  the same, 5361 and 11875 in their time fields (`cmp-r127-r128.txt`).
- **689072d58f** (its fs9 FO, the attribute added by hand on fo:root): r128 lays it out as r124 line for line, 52
  pages; without the attribute, as before (`~/fop-session-tools/2026-12-09-footnote-fit/c689/`).

A pass would be, in two parts:
- **control:** docx4j's FOs without the attribute (fs19 on r128) against x651 (fs19 on r127): 0 movers, events equal;
- **candidate:** docx4j writing the attribute from mode 15: 689072d58f and the mode 15 probes (gold-f4, gold-w14,
  gold-w15, gold-w18's mode 15 cuts) at Word's; documents below mode 15 unchanged.

Handed to docx4j-76 for the gate.

**GATED PASS 2026-12-09** by docx4j-76 on r7910, in two parts:
- **Control, x652** (fs19 on r128, no attribute, against x651 on r127): 0 movers in all six sets; events equal.
- **Candidate, x653** (fs20, docx4j writing `docx4j:footnote-line-leading` from mode 15, on r128, against x652):
  - the four corpora and the probes: 0 movers, events equal (every document r124 moved there is below mode 15);
  - the ndb cut +120, its three movers all mode 15: 689072d58f 1388 to 1503 of 1517 lines, page parity 0.75 to 0.99;
    260b98f6e8 +6; 636ef078e7 −1 matched line, every changed page nearer Word's (p4's last body line 721.0 to 684.0,
    Word 669.7);
  - gold-w18's cuts: base, mode14 and serif unchanged at Word's step; mode15 from step +2 to −6, Word's; as-probes to a
    20.6pt gap, inside Word's threshold (20.3 to 21.3);
  - Word's footnote rounds (`~/fn-read`): auto480 line-extent and inside-br 612 to 621 of 621, tall notes 1007 to
    1017 of 1017, inside-wrap 1365 to 1374 of 1377; auto360 795 to 800 of 801 and 1800 to 1805 of 1809; auto240,
    exact28 and cited-later at 100% either way. The few 1.5-spaced lines left are unread, not a blocker.
- docx4j's attribute is uncommitted there. **x653 on r128 is this branch's baseline.** The merge is Jason's.

**Merged** to `2.12-docx4j.4` by fast-forward at 96b74c60d on 2026-12-09, on Jason's word ("Merge CR-078"). The merged
head's unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`) has jars equal to r128's, entry
for entry. Its effect needs docx4j's attribute writer, uncommitted there at the merge; without the attribute nothing
changes (x652).
