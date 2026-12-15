# CR-074: Word mode keeps a cantSplit row whole under a repeated header

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at e0bb76267 on 2026-12-09, on Jason's word ("yes"), after docx4j-76's gate on drop
  r118 (x636 on r7910, §6). Built on branch `CR-074-kept-row-whole`, cut from `2.12-docx4j.4` at 19e4db545 (code
  ee2fe95be).
  - Ordered: by Jason here on 2026-12-08 ("Build fop/CR-074 with fix (a) now"), after docx4j-76's round gold-w6 and the
    fork's reading (Enterprise §6.6 item 108).
- **Serves:** Enterprise CR-001 §6.6 item 108, fix (a): a `w:cantSplit` row that cannot fit under a repeated header,
  divided in Word mode where Word sets it whole. Fix (b), Word's mode-15 rule (the header omitted on such a page), is
  not built.
- **Capability:** none. A fix of Word mode's keep bounding (fop/CR-031, docx4j 17.1.0's and 17.3.1's); docx4j writes
  nothing new.
- **Upstream:** none; Word mode is the fork's.
- **Registry:** `fop/CR-074`, done.

## 1. The failure

docx4j-76's round gold-w6 (Word 16.0.20326.20318; golden.ps1 540d075e, both controls glyph-same; probes
table-cantsplit-auto-header and table-cantsplit-header-mixed, docx4j a13d4fe6a). The page is A4 with 49 exact 14pt
lines, under a 28-line `w:tblHeader` row, over `w:cantSplit` rows.

- **Word at modes 12 and 14:** the header repeats on every page. A kept row that doesn't fit in the room left goes to
  the next page, whole under the header, past the foot if it must. Rows that fit share a page. auto-header has 12
  pages, mixed 5.
- **Word at mode 15:** a page whose first body row is a kept row that can't fit under the header gets no header.
  auto-header has 11 pages, mixed 4.
- **The fork (Word mode, r117):** every mode repeats the header and divides every kept row. auto-header has 15 pages,
  mixed 6. ndb 5fbd8a7228 (mode 14) has 152 pages to Word's 132.

Measured in the fork in plain XSL (`~/fop-session-tools/2026-12-08-cantsplit-header/`, README.txt): FOP's own layout
already sets each kept row whole under the header and lets rows that fit share a page, Word's mode-12/14 rule. Word
mode divides them.

## 2. The cause

`WordFlowLayoutManager.boundKeepChains` (docx4j 17.1.0's, moved by fop/CR-031) lets the page breaker into a keep
chain taller than the page. A chain made only of a table's keeps is bounded at the page itself
(`keepChainRowTolerance`, 1.0, docx4j 17.3.1's), as measured for rows kept with the next (Word breaks between them at
modes 12, 14 and 15).

A row's own keep-together is such a chain too. Its height is judged with the width of the break that ends it, and
under a repeated header that width is the header's height (the stepper carries it in every break's width). So a
24-line row under a 28-line header measured 52 lines against the page's 49. Its keeps fell to 900, and the row was
divided.

## 3. The change

- **The break inside a kept row is marked.** `TableStepper` sets `TableHFPenaltyPosition.insideKeptRow` on a break
  inside a row whose keep-together is infinite, Word's cantSplit. `TableContentLayoutManager.isBreakInsideKeptRow`
  reads it.
- **Such a chain is judged by the row's own height.** In `boundKeepChains`, a chain made only of breaks inside a kept
  row is bounded only where the row's own height exceeds the page. That leaves out the break's width (the header's
  height) and the table's header and footer boxes (`isTableHeaderOrFooterBox`). FOP puts the header's own box second
  to last in the table's list, right after the last row, which had divided the table's last kept row.
  - The row is then set whole under the header, past the foot if it must, as FOP's own layout sets it.
  - A row taller than the page on its own still divides: unmeasured in Word, and kept whole its lines would run off.
- **Unchanged:**
  - chains of keeps between rows;
  - chains mixing a row's keeps with others;
  - rows not kept together;
  - every keep outside tables.

Files: `WordFlowLayoutManager.java`, `table/TableStepper.java`, `table/TableHFPenaltyPosition.java`,
`table/TableContentLayoutManager.java`.

## 4. Tests and measurements

`KeptRowUnderHeaderTestCase` (Word mode; each page's lines by row):

- Four 24-line kept rows: each whole under the header, a page each. Was each divided, 9 pages.
- Rows of 10, 24, 10, 10, 24 and 10 lines: rows 3 and 4 share a page, the 24-line rows whole, Word's mode 14. Was the
  24-line rows divided.
- Rows not kept: divided under the header, as before.
- A 60-line kept row with no header: divided, as before.

The first two fail without the change. CI's command: 4375 tests, 0 failures; checkstyle 0; spotbugs 0.

Word's gold-w6 probes through `Docx4J.toPDF` (`~/fop-session-tools/2026-12-08-cantsplit-header/probe/`), pages
against Word's:

| probe | Word | r117 | CR-074 |
|---|---|---|---|
| auto-header, mode 12 | 12 | 15 | 12 |
| auto-header, mode 14 | 12 | 15 | 12 |
| auto-header, mode 15 | 11 | 15 | 12 |
| mixed, mode 14 | 5 | 6 | 5 |
| mixed, mode 15 | 4 | 6 | 5 |
| table-cantsplit-tall-header (exact rows) | 15 | 13 | 13 |
| keep-next-table-first-row-4-cantsplit | 2 | 2 | 2 |

- At modes 12 and 14 the lines match Word's page for page, but for page 1 of auto-header. Word sets the title and the
  header alone there; FOP moves the header with the first row to page 2, as r117 does.
- mixed at mode 14 has no changed line against Word's.

## 5. Not addressed

- **Mode 15** (item 108's fix (b)): Word omits the repeated header on a page whose first row is a kept row that cannot
  fit under it. Not built. It would need a flag from docx4j at mode 15, and a change to how FOP's table repeats its
  header. Mixed's row 5 exception (divided at the foot of a headerless page) stays open.
- **The first page:** Word leaves a header that fits alone at the table's start where the first kept row does not fit
  under it. FOP moves the header with the first row.
- **table-cantsplit-tall-header:** its exact-height rows are not kept by `w:cantSplit`'s rule here; Word's 15 pages
  against 13, unread.

## 6. Drop and gate

**Drop r118:** `~/fop-renderers/r118-CR-074-ee2fe95be/`, core sha256
7212ffe47b8d0025c1babb9f2d6f2b8fae5cf5a54d0a0083446e6a72b54ca80d; util and events are r117's files. Against r117, the
core jar differs in the four classes above.

**The corpus against r117** (21:26:54 to 21:45:13 on 2026-12-08, every render exiting 0; `corpus/run118.sh`,
`cmp118.py`; `out118/` for the next drop): all 556 the same. No corpus document has a kept row that a repeated header
pushes past the page; the probes and the ndb cut (5fbd8a7228) are where the change shows.

**The gate:** handed to docx4j-76 on 2026-12-08.

**Gated PASS 2026-12-08** by docx4j-76 on the r7910 machine: x636 (fs9, docx4j d63e58438's classes, on r118) against
x635 (the same on r117).
- The four corpora and the 358 probes: 0 movers, page counts equal, the corpora's region overflows equal (3374).
- gold-w6 (`~/fidelity-cs`, cs636 against cs635): auto-header at modes 12 and 14 from 15 to 12 pages (Word 12), page
  parity 0.002 to 0.882; line parity 1.000 to 0.941, all of it p1 (Word sets the title and the header there, FOP
  moves the header with the first row; r117's surplus header copies had hidden it). From p2 on, line for line with
  Word, kept row 1 past the foot to yMax 800.9 (Word 801.6). mixed at mode 14 from 6 to 5 pages, 1.0000 both ways.
  Mode 15: auto-header 15 to 12 (Word 11), mixed 6 to 5 (Word 4).
- ndb 5fbd8a7228 (mode 14): 152 to 129 pages, Word 132. Its line parity 0.8748 to 0.8575 (-95 lines) and page parity
  0.474 to 0.442, read by docx4j-76 as no regression: the legislation-history table pairs with Word's page for page from
  Word's p98 to p127, the same rows opening each page, ours 3 pages early, and the lost lines are those 3 pages'
  repeated header and running heads. One page is an earlier drift; at the table's start Word sets the heading alone on
  p93 and starts the table on p94, where ours sets heading, header and the first rows on p92 (the probe's p1 family);
  Word's p94 to p96 rows fall into our p92 and p93, unread.
- Region overflows: the ndb cut +26, all in 5fbd8a7228, and the probes +16, all kept rows past the foot, as Word's.

**x636 on r118 is the fork's baseline.**

**Merged 2026-12-09** at e0bb76267 on Jason's word ("yes"); the merged head's unsigned release build has jars equal to
r118's, entry for entry.

**Word's round gold-w7** (docx4j-76, 2026-12-08; table-cantsplit-taller-than-page and -compat14): a `w:cantSplit` row
taller than the page body (60 lines against 49), no header. In both modes Word moves the row to a fresh page rather
than start it in the room left. At mode 15 it is divided at the foot (49 lines, then 11). At mode 14 it is never
divided: lines 51 to 55 in the bottom margin, lines 56 to 60 in no PDF at all, lost. r118: 6 pages in both modes, page
parity 1.0000 at mode 15 (the row moved, then divided, as Word's); at mode 14 0.9189, where the fork divides the row
rather than lose its last lines as Word does. Jason's answer (2026-12-09): a general property, `contentLoss`, whose
default follows Word, logged whichever way it goes; drafted as fop/CR-075.
