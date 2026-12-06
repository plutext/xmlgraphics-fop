# CR-057: a list in a measured header or footer, laid out

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at 98f3ca2dc on 2026-11-29, on Jason's word ("merge"), after
  docx4j-76's gate on drop r105 (b579 against b578, 0 movers, every event count equal; §8). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). The merged
  head's unsigned release build has core, util and events jars equal to r105's, entry for entry. Built on branch
  `CR-057-measured-header-list`, cut from `2.12-docx4j.3` at 4d2bd16e9 (code 204d22ca1).
  - Ordered: by Jason through docx4j-76 on 2026-11-29: "go on [with] the rest of phase 4". Phase 4 of docx4j CR-089
    hands round 2's classes O and P to the fork.
- **Serves:** docx4j CR-089 phase 4, round 2's class O: `Docx4J.toPDF` lost corpus document `7823cf1f…` whole, with a
  `StackOverflowError`. Recorded as Enterprise CR-001 §6.6 item 85.
- **Capability:** none. docx4j writes nothing new and needs no workaround. A document that laid out before lays out
  the same (§4).
- **Upstream:** none. `fox:extent="measured"` is the fork's (`fop/CR-018`), and Apache FOP ignores it.
- **Registry:** `fop/CR-057`, done (portfolio 708a9bb; registered at 9714578).

## 1. The failure

`7823cf1f…` fails the same way on `2.12-docx4j.2` (as released), on `2.12-docx4j.1` (docx4j 17.3.7, where the overflow
came out in `MultiByteFont.performSubstitution`), and on `2.12-docx4j.3`'s head (drop r104). It fails both through
docx4j's own FOP path (RenderFo) and through a consumer's `Docx4J.toFO` with docx4j's default fonts. The stack
repeats one cycle until it overflows:

- `PageProvider.makePage` → the region measurer (`PageSequenceLayoutManager.measureRegions`, CR-018);
- `StaticContentLayoutManager.doLayout` → a list item's `getCombinedKnuthElementsForListItem` → `shouldWeAvoidBreak`
  → `isChangingIPD`;
- `PageProvider.getNextIPD` → `getPageFromColumnIndex` → `getPage` → `cacheNextPage` → `makePage`, and around again.

The document's shape: a page-sequence-master of a first-page master and a default master, each with a header and a
footer, every region but the first page's header measured (`fox:extent="measured"`). The default master's header
holds one list.

## 2. The cause

- **The measurement (CR-018):** a master's header and footer are measured on its first use, in `makePage`, while the
  page is being made. The page is cached only once `makePage` returns.
- **The list item (Apache's):** each step of a list item asks the page provider whether the next column is narrower
  than the current one (`isChangingIPD`, from FOP-2992). `getCurrentIPD` reads the current
  element list's first column; `getNextIPD` reads the one after it, making it if it isn't cached.
- **Together:** where a master is first used after the page-sequence's first page, its header is measured while the
  body's element list is under way. A list item in that header asks for the page after the list's first. That is the
  page being made, not yet cached, so the provider makes it again, measures its master again (not yet recorded as
  measured), and the list item asks again.
- **Why it was rare:** a master used for the first page is measured before any element list starts, where
  `getCurrentIPD` returns -1 and the list item asks nothing. So a single master, or a list in the first page's header
  only, never did it. The 556 corpus documents all laid out on r104.

## 3. The fix

`PageProvider` notes when a master's regions are measured, around the measurer's call in `makePage`. While they are,
`getCurrentIPD` returns -1, "no current element list", as it does before the first list starts. The content laid out
is a region's, not the flow's, and the flow's next column says nothing about it. So a list item in a measured header
asks nothing, and makes no page.

Only the measurement changes. A header's real layout, when its page is finished, asks as before. There the asking
page is cached, and the next one has its master measured already or is measured with the guard. A list item in a
header whose flow's next page is narrower may so avoid a break in the real layout that it didn't in the measurement.
That matters only where the header is broken, which a header isn't.

## 4. Tests and measurements

`MeasuredHeaderListTestCase`: a first-page master and a rest master on a 300pt page, a header holding a one-item
list, 30 lines of body over two pages. Both modes:
- the list in a measured header: two pages, the header's label and body on each, the header 14.4pt tall (measured;
  the stated extent is 10pt);
- the same with a list in the body too, `7823cf1f…`'s shape;
- the control: the stated extent, 10pt, laid out as before.

Without the guard the first two fail with `StackOverflowError` and the control passes.

**`7823cf1f…` through docx4j's own FOP path** (RenderFo, docx4j-76's FO and classpath, the changed class ahead of r104):
it converts in 9 s, 3 pages, the document's own saved count. Each page has its header's and footer's lines.

**Measured on the branch:**
- CI's command: 4303 tests, 0 failures (5 skipped); checkstyle 0; spotbugs 0.
- Drop r105 against r104, the 556 corpus documents through RenderFo: all the same, but for dates, IDs and the
  renderer's version; every render exits 0.
- **The three cases on r105 through a consumer's `Docx4J.toFO`** (docx4j's default fonts): `7823cf1f…` 3 pages in 9 s;
  `74c96437…` 165 pages; `59355cb3…` 17 pages with the fetches refused. The conversion report is empty for all three:
  it has no entry for P1's 16 missing pictures.

## 5. The rest of the hand-off: P1 and P2

docx4j-76 handed three documents. The other two are not this CR's.

**P1, `59355cb3…`, "doesn't finish": FOP waits on the network.**
- **What it is doing:** the main thread is in the FO tree's `ExternalGraphic.bind`, blocked in a socket's connect
  under `ResourceResolverFactory`'s default resolver (`URL.openStream`). That resolver has no connect or read
  timeout.
- **The document:** 16 linked pictures (`a:blip r:link` to external image relationships, no embedded copy), all on one
  outside host. docx4j writes each as an `fo:external-graphic` with the `https` URL.
- **Measured here:** each lookup failed after about two and a half minutes (this machine's sandbox; two had failed by
  5 minutes), so 16 pictures take at least 40 minutes. FOP reports each picture missing twice (32 reports for 16);
  whether the second report is a second fetch is unmeasured.
- **With the fetches refused at once** (a dead local proxy), it lays out in 5.4 s, 17 pages, each picture reported
  missing.
- **Not a layout fault, and docx4j's to decide.** Its `FopFactoryBuilder` takes a resource resolver, so docx4j can
  give a timeout or refuse the network without a fork change. Its writer could also leave a linked picture out, or draw
  it as an empty box at its extent. A server converting uploaded documents also fetches whatever URL a document links
  (as CR-028 found for SVG). Recorded as Enterprise §6.6 item 86.

**P2, `74c96437…`, "277 pages, not finished": U5, fixed by `fop/CR-056`.**
- **The document:** one table of 298 rows, 53 of them marked `w:tblHeader`, with row spans: a header taller than a
  page.
- **On `2.12-docx4j.2`:** through a consumer's `Docx4J.toFO`, the PDF held 4,838 page objects and 327 MB after 5
  minutes, still growing. The header was repeated on every page with a row under it.
- **On r104:** it converts in 8.3 s, 165 pages, both paths. The PDF's 67,870 words match the docx's text (about 68,100
  words by its `w:t` runs).
- **277 is the docx's saved count,** not Word's layout here. The same `app.xml` gives 715,273 words. Word's PDF of it
  is unmeasured.
- Ships with `2.12-docx4j.3`. Enterprise item 84 gets a line.

## 6. Not addressed

- The page provider is still asked for pages from a header's real layout, as Apache asks it.
- P1's resolver and writer: docx4j's (§5).

## 7. Tools

`~/fop-session-tools/2026-11-29-cr089-p4/`:
- `in/`: docx4j-76's FOs and stacks of the three (corpus, not for any repository); `classes/`, `cp-d4j-r2.txt`:
  docx4j's classes and the harness classpath; `cp-r104.txt`: the same with r104's jars;
- `render.sh`: RenderFo, the changed classes in `ov/` first; `topdf.sh` with `tp/ToPdf.java`: a consumer's
  `Docx4J.toFO`; `sample.sh`: a render with the main thread's stack every 30 s;
- `plain/`: the synthetic FOs and `PlainProbe`.

## 8. Drop and gate

**Drop r105:** `~/fop-renderers/r105-CR-057-204d22ca1/`, from CI's build of 204d22ca1:
- core sha256 7f303e58c0c482d106bba5f7d03663b9511c3feb5db60969d5c2081abc8a248e;
- util 011c5de277994170e8e7ac7ccdc2c9e287e8c6501840f2d76d3a1a4a4a6d35b5;
- events 7aef2b3fbf97e960534379f985e2c5c845fe9a1163e85f3aa2118b7c9d2f9954.

Against r104's jars, only `PageProvider`'s three classes differ, and util and events are identical.

**A pass would be:**
- `7823cf1f…` converts;
- nothing else moves against docx4j-76's latest baseline on r104;
- every event count is equal.

**PASS, 2026-11-29** (docx4j-76; its classes are docx4j's current tree, CR-089 phase 4 through M and N, uncommitted
there; b578 and b579 go into Enterprise `attempts.md` with docx4j's next commit). All three checksums matched.
- **Control b578,** those classes on r104: 0 corpus movers. Five table probes moved on the first run
  (table-align-survey-compat14 and 15, table-autofit-wrap, table-cell-measure, table-grid-over-measure). On a rerun
  all five equal b577, so that was the table probes' known noise.
- **Candidate b579,** the same classes on r105: 0 movers and every event count equal against b578. Against b577 (.2)
  and b574 (r104 with older classes) too: 0 movers, events equal, all 326 probes identical. The renderer line reads
  2.12-docx4j.3-SNAPSHOT.
- **The documents,** through a consumer's classpath with r105, under strict: `7823cf1f…` (O) complete in 0.5 s, and
  `74c96437…` (P2) complete in 6.6 s.

**b579 on r105 is the fork's baseline.**

P1's decision (§5) goes to Jason from docx4j-76. Nothing is in the fork for it.
