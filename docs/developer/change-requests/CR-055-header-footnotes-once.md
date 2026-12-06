# CR-055: a repeated table header's footnotes placed once

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at 711b21baa on 2026-11-29, with CR-056, on Jason's word
  ("merge"), after docx4j-76's gate on drop r104 (b574 against b572, 0 movers, every event count equal; §4).
  RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). The merged head's unsigned release build has core, util and events jars equal to r104's, entry
  for entry. Built on branch `CR-055-header-footnotes-once`,
  cut from `2.12-docx4j.3` at eb5b8f300 (code 38f69f9aa).
  - Ordered: by Jason through docx4j-76 on 2026-11-29: "yes, send U5 and U6". He had scheduled it on 2026-11-27: "U6
    after 17.3.7, with U5". docx4j 17.3.7 is out.
- **Serves:** docx4j CR-089 U6 (`docs/developer/change-requests/CR-089-pdf-output-not-lost.md` §8 there). Recorded as
  Enterprise CR-001 §6.6 item 83.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. Apache's behaviour is its design (§2), so this is Word's rule in Word mode only.
- **Registry:** `fop/CR-055`, to be sent to docx4j-portfolio-9e.

## 1. Word and FOP

docx4j-76's Word round cr089-fn1, three probes of three tables of 100 rows over three pages. Header row 0 cites note
1, and body row 60, on page 2, cites note 2:
- f01: the row's own `w:tblHeader`;
- f02: the table style's first row, corpus 3f1900f9's shape;
- f03: f01 at exact row height, CR-054's class I shape.

| | page 1 | page 2 | page 3 |
|---|---|---|---|
| **Word** (f01, f02 and f03 alike) | rows to R45 (f03 R44); note 1 | rows to R92 (f03 R90); note 2 alone | rows to R99; no footnote area |
| **FOP** (r101 and r103 alike) | rows to R45 (f03 R44); note 1 | rows to R91 (f03 R89); notes 1 and 2 | rows to R99; note 1 |

- **Word repeats the citation:** the mark "1" is in the header on every page. Only the note is placed once.
- **The rule from Word:** a repeated header's footnotes belong to its first occurrence and are not placed again.

## 2. The cause, Apache's design

`TableContentLayoutManager.getNextKnuthElements`, for a repeated header that cites footnotes:
- **Page 1:** a `KnuthBlockBox` of the footnotes' negative height opens the table's list and carries them.
- **Every later page:** the header's height at each break (`TableStepper`'s break width) includes the footnotes'
  height.
- **The last page:** a box of their height ends the list.
- **The drawing:** `addAreas`, laying out a repeated header, hands its footnotes to
  `PageSequenceLayoutManager.addTableHeaderFootnotes`, and `PageBreaker.finishPart` draws them in that page's
  footnote area.

So every page the header repeats on keeps room for the notes and draws them. Apache FOP 2.12 does the same with a
plain header cell (CR-054 §5).

## 3. The fix

In Word mode (`FOUserAgent.getWordLayout()` set):
- The header's footnotes ride on a `KnuthBlockBox` of zero height that opens the table's list. That box lies on the
  table's first page, the header's first occurrence, so the page breaker lays the notes out there.
- The header's height at a break no longer includes them, and no box ends the list.
- The header's footnotes are not handed to `addTableHeaderFootnotes`. No later page keeps room for them or draws them.

FOP's own layout keeps Apache's behaviour. A header with `table-omit-header-at-break="true"` is unchanged: it is laid
out once already, its footnotes on its own box.

## 4. Tests

`HeaderFootnoteOnceTestCase`, synthetic FOs, a 400pt page:
- **Word mode, cr089-fn1's shape** (45 rows, row 30 citing note two): three pages. Page 1's foot holds note one, page
  2's note two alone, and page 3 has no footnote. The header is on every page, once.
- **Word mode, no room kept:** page 2 holds as many rows as under a header citing nothing.
- **FOP's layout:** note one at the foot of every page.
- **A one-page table:** the note once, both modes.

The two Word-mode tests fail without the fix. A mutant that keeps the room after page 1 but draws nothing fails the
second (20 rows to 21).

**The probes, through docx4j's own FOP path** (RenderFo, docx4j-76's FOs and classpath, the fix's classes ahead of
`2.12-docx4j.2`): f01, f02 and f03 at Word's rows and notes on every page.

**Measured on the branch** (`CR-056-tall-header-once`, with CR-055 under it):
- CI's command: 4297 tests, 0 failures; checkstyle 0; spotbugs 0.
- Drop r104 (`~/fop-renderers/r104-CR-056-3335ae2f2/`, both CRs, core sha256 e86047452b27...) against r103, the 556
  corpus documents through RenderFo: all the same, but for dates, IDs and the renderer's version.

**PASS, 2026-11-29** (docx4j-76, gate b574; Enterprise register `attempts.md`, uncommitted there, going in with its
CR-089 phase 3 commit):
- **Corpora:** b574 on r104 (the renderer line reads 2.12-docx4j.3-SNAPSHOT) against b572 (docx4j d6853faef on
  2.12-docx4j.2): 0 movers, every event count equal, the four corpora's scoreboards and the 326 probes identical. No
  timeouts.
- **The five probes,** rendered from their docx on r104 and read per page against Word's PDFs:
  - f01, f02 and f03 match Word on every page: page 2 ends at R92 (f03's at R90), note 1 on page 1 only, note 2 on
    page 2;
  - u06 and u07 are four pages, R00 to R49 on page 2 and R50 to R99 on page 3, as Word's;
  - row tops on pages 2 and 3 of u07 and f01 are 0.24 to 0.57pt above Word's.

**b574 on r104 is the fork's baseline.**

## 5. Not addressed

- **A repeated footer's footnotes** take the same path (`addTableFooterFootnotes`). Word's placement of them is
  unmeasured, so the footer is left as it is. docx4j-76 offers a Word round.
- **A header taller than the page** is CR-056's.

## 6. Tools

`~/fop-session-tools/2026-11-29-u5u6/`:
- `out/` and `in/`: docx4j-76's FOs and source documents of the five probes (synthetic);
- `classes/`, `cp-d4j-r2.txt`: docx4j's classes and the harness classpath;
- `render.sh`, `overlay.sh`, `rows.sh`: renders through RenderFo with the changed classes first, and a page's rows and
  notes.
