# CR-078: Word mode counts a page's last line whole above a footnote area

- **Status:** BUILT on branch `CR-078-footnote-line-leading`, cut from `2.12-docx4j.4` at afa98a513; not gated, not
  merged.
  - Ordered: by Jason here on 2026-12-09 ("fix item 111"), after the trace he ordered first ("trace cause 6 and
    record it").
- **Serves:** Enterprise CR-001 §6.6 item 111: a double-spaced page with footnotes takes one more line than Word's
  (Word's round gold-f4; ndb 689072d58f).
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; Word mode's leading is the fork's (fop/CR-031).
- **Registry:** `fop/CR-078`, in_progress.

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

To come with the drop (§7): CI's command, the corpus on r7910 against r123, gold-f4's probes and 689072d58f on the
drop.

## 6. Not addressed

- **Exact spacing:** gold-f4's exact28 agreed with Word in all 18 cases before this change and with the overlay
  (§5); where Word mode puts an exact line's extra was not read here.
- **A note split across pages:** the leading is counted where the page places a part of a note; Word's rule for the
  line above a continued note is unmeasured.

## 7. Drop and gate

To come.
