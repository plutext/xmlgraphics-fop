# CR-056: a table header taller than the page, laid out once on a new page

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at 711b21baa on 2026-11-29, with CR-055, on Jason's word
  ("merge"), after docx4j-76's gate on drop r104 (b574 against b572, 0 movers, every event count equal; §4).
  RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). The merged head's unsigned release build has core, util and events jars equal to r104's, entry
  for entry. Built on branch `CR-056-tall-header-once`,
  stacked on `CR-055-header-footnotes-once` (cut from `2.12-docx4j.3` at eb5b8f300; code 3335ae2f2).
  - Ordered: by Jason through docx4j-76 on 2026-11-29: "yes, send U5 and U6". He had scheduled it on 2026-11-27: "U6
    after 17.3.7, with U5".
- **Serves:** docx4j CR-089 U5 (§8 there). Recorded as Enterprise CR-001 §6.6 item 84.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** Apache's defect: Apache FOP 2.12 does the same on a plain FO (§2). The JIRA text is drafted in
  `docs/upstream/table-header-taller-than-page.txt`. The branch `FOP-table-header-taller-than-page` is in
  `../fop-upstream-wt`, one commit 76894705b on Apache `main` 8c1244295 (fop-core 3735 tests, 0 failures; checkstyle
  clean), local. Filing, the push and the pull request are Jason's.
- **Registry:** `fop/CR-056`, to be sent to docx4j-portfolio-9e.

## 1. Word

docx4j-76's probes, one paragraph and then a table of 100 rows of three columns, on A4 with 1in margins (a 698pt
body, 50 rows a page):
- **u06-row0-longmerge:** header row 0, its first cell merged down to row 60. docx4j writes one header of 61 rows.
- **u07-tallheader-plain:** 61 header rows (`w:tblHeader` on each), no merge.

Word, both probes alike:
- page 1 holds the paragraph alone;
- page 2 holds rows R00 to R49, page 3 R50 to R99, and the paragraph after the table is on page 4;
- the header is laid out once. Its rows break across pages 2 and 3 as the body's do, and nothing is repeated on page 3.

**The rule from Word:** a header that does not fit on a page is not repeated, and the table begins on a new page.

## 2. FOP

- **docx4j's renders on `2.12-docx4j.2`:** 41 pages each. The 61-row header (about 850pt) is repeated on every page
  with one body row under it, every page overflowing. u07 does it on docx4j's head before CR-089 too; u06 was lost
  whole before CR-089 phase 1 (class A).
- **Apache FOP 2.12, a plain FO** (a 400pt page, a 40-row header of 576pt, 20 body rows): the same. Page 1 holds the
  paragraph alone. Pages 2 to 21 each hold the whole header and one body row, 41 rows where a page has room for 22.

**The cause.** `TableContentLayoutManager` lays a repeated header out as one box of its whole height. That height is
in the width of every break in the body (`TableStepper`), and no break inside the header exists. Where the header is
taller than the page, no break is feasible, and the breaker puts one row on each overflowing page.

## 3. The fix

Where a header that is not omitted at breaks is taller than the block-progression-dimension the table breaks in:
- **Measured:** the table's layout context's stack limit, a page's or column's body, kept by `TableLayoutManager`
  (`getAvailableBPD`). The table's content was given none.
- **The header is laid out once,** its rows with the body's (`TableRowIterator.headerThenBody`): the stepper breaks
  between and inside them as it does the body's, and a repeated footer still takes its place at each break.
- **Its height is left out of every break,** and no header is drawn at a break.
- **The table asks for a page break before itself:**
  - through the content's break-before, which `TableLayoutManager` turns into a forced break at the start of its
    list;
  - or, where the table is its parent's first child, by putting that forced break first in its own list. The parent
    takes its break-before from the FO before the table is laid out and suppresses the table's, so the break comes
    after the parent's border and padding before. That is docx4j's shape: a table in a block with a quarter point of
    padding before and after.
- **Footnotes cited in such a header** go where the cells cite them, once.

Both modes: FOP's own layout overflowed every page.

## 4. Tests

`TallHeaderOnceTestCase`, synthetic FOs on a 400pt page (22 rows a page), a 40-row header, 20 body rows:
- every row once and in order, no page holding more rows than it has room for, and the table's first row opening a
  new page;
- bare, both modes; in docx4j's padded wrapper, both modes;
- opening the flow, bare and wrapped: the table on page 1, no page before it;
- in a wrapper that breaks before itself: one break, no page holding only the padding;
- after a full page of paragraphs: the table opens page 2;
- a note cited in the header's first row: once, at the foot of the table's first page;
- the control: a 10-row header still repeats on every page.

Mutants:
- without the change, five fail (41 rows on a page);
- without the content's break-before, two fail (rows on page 1);
- without the table's own break, the wrapped case fails.

The layout test `table-header_taller-than-page.xml` (FOP's layout, the plain FO of §2): four pages, the table from
page 2, the header once. It passes here. On Apache `main` 8c1244295 it fails without the fix (22 pages) and passes
with it.

A guard against a blank page, where a wrapper breaks before itself or opens the flow, was tried and removed: the
tests pass without it, as FOP lays those cases out without a page holding only the padding.

**The probes, through docx4j's own FOP path** (RenderFo, docx4j-76's FOs, both CRs' classes ahead of
`2.12-docx4j.2`): u06 and u07 at Word's rows on every page, four pages each. u06's merged first column is split as
Word splits it, R00 to R49 on page 2.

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

- **A header that fits on a page but leaves no room for a row.** It is still repeated. Word's handling is unmeasured,
  and docx4j-76 offers a Word round.
- **A header that fits but that, with a repeated footer, doesn't.** Unmeasured; repeated as before.
- **A header taller than the page with `table-omit-header-at-break="true"`.** It stays one box and overflows its page.
  docx4j doesn't write it.
- **The test is against the table's first page.** Where later pages are shorter (another page master), the header may
  be taller than those only. It is repeated there as before.
- **A table restarted at a page's top** (CR-024's edges) with such a header: unmeasured.

## 6. Tools

`~/fop-session-tools/2026-11-29-u5u6/` (CR-055 §6):
- `plain/`: the plain FOs and the edge cases, `probe.sh` (FOP's layout and Word mode, the fork's classes);
- `cp-apache-2.12.txt`: Apache FOP 2.12's classpath for `PlainProbe`.
