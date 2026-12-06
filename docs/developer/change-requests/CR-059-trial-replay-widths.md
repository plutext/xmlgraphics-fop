# CR-059: a column-balancing trial reads a paragraph again at the widths it was laid out at

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at aaedb99a4 on 2026-11-29, with `fop/CR-058`, on Jason's word
  ("merge"), after docx4j-76's gate on drop r106 (b584 against b583, 0 movers, every event count equal; §7).
  RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-059-trial-replay-widths`, stacked on `CR-058-word-leader-adjusting-info` (code
  5fff5f8c8).
  - Ordered: by Jason through docx4j-76 on 2026-11-29 ("do phase 5"). Phase 5 of docx4j CR-089 hands round 3's
    classes T, W and V to the fork. This CR is T; W is `fop/CR-058`.
- **Serves:** docx4j CR-089 phase 5, round 3's class T: `Docx4J.toPDF` lost corpus document `5f6ea14c05…` whole, with
  an `IndexOutOfBoundsException` ("toIndex = 28") in `LineLayoutManager.getNextKnuthElements`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. The trial is the fork's (`fop/CR-026` phase B, hook `column-widths`), and the paragraph's
  dependence on its width is Word mode's (`fop/CR-031`).
- **Registry:** `fop/CR-059`, done.

## 1. The failure

On drop r105, through docx4j's own FOP path (RenderFo with docx4j-76's FO):

```
IndexOutOfBoundsException: toIndex = 28
  at LineLayoutManager.getNextKnuthElements(LineLayoutManager.java:1100)    the restart's subList
  at WordLineLayoutManager.getNextKnuthElements(WordLineLayoutManager.java:2723)
  at BlockLayoutManager.getNextChildElements … FlowLayoutManager.getNextKnuthElements
  at UnequalColumnBalancer.replayOrigin(UnequalColumnBalancer.java:394)
  at UnequalColumnBalancer.layTrial / findCap
  at PageBreaker.balanceUnequalColumns
```

The document's shape: a section of two columns, 462.5pt and 52.5pt (`fox:column-widths="462.5pt 52.5pt"`), then a
`span="all"` block.

## 2. The cause

Traced with print statements in an overlay on r105 (not in the tree):

- **The page breaker's paragraph.** The fourth flow child's line manager first collected its paragraph at 11pt, the
  52.5pt column less the block's indents: 8 elements. Broken there, it held 38, since Word mode's emergency break
  (`WordLineLayoutManager.emergencyBreaks`, docx4j's E10) splits a word wider than the line into one element per
  character, in place in the paragraph. The changing-IPD restart into the next page's 462.5pt column cut it at index 27
  of those 38.
- **The trial's copy.** To balance that page's columns before the `span="all"` block, `UnequalColumnBalancer` lays
  the list out again on a throwaway tree. It primes the flow child at the trial column's width, 421pt for the line,
  and replays the breaker's restarts (`replayLineRestarts`) at that width too. At 421pt nothing is split: the copy's
  paragraph kept its 8 elements, and the replayed cut at 27 ran past its end.
- **Why only now.** CR-026 phase B assumed a paragraph's elements don't depend on the width it is broken at, which
  holds for Apache's layout: hyphenation inserts its points once whatever the width. Word mode's emergency break
  depends on the width, so a paragraph begun in a column narrower than one of its words and read again in a wider one
  is cut differently.

## 3. The fix

- **The page breaker records the widths** with each restart a line manager takes (`PageBreaker.recordListOrigin`): the
  flow's width for the list before the restart, the list that held the paragraph, and the line manager's own width
  there (`LineLayoutManager.getLineIPD`, new, the reference IPD of its last call for elements). `updateLayoutContext`,
  called once for each list, notes the list's width. `recordListOrigin` reads it before the new list's call.
- **The trial breaks its copy at those widths.** The flow child is primed at the width of the list before the first
  restart (`primeContext`). Each restart replayed before the last is laid out at the line width the next restart
  recorded, the width the breaker's line manager was laid out at after it. Before, those replays were given the
  flow's width, not the line's, so a block's indents were not taken off. The last restart, which began the page's
  list, is read at the trial's own column as before.
- **A trial whose list can't be read again declines.** Where a replayed restart's index still lies past the copy's
  paragraph, the trial catches the `IndexOutOfBoundsException` and gives up. The page is laid out unbalanced, as when
  the list read again differs in size from the breaker's, a check the trial already had. The catch covers the
  replays and the call that reads the list again, and nothing else.

## 4. Tests

`BalancingTrialWidthsTestCase` (Word mode, 12pt Courier, a 300pt page of 220pt and 40pt columns seven lines tall,
filler, then a paragraph of eight ten-letter words and a `span="all"` block):
- the narrow column first: the paragraph begun in it and read again in the next page's wide column lays out whole,
  every letter in order, then the block across the columns;
- the wide column first, likewise.

On r105's code both throw the document's exception (`toIndex = 76`, `toIndex = 13`). With the fix and the catch
made to rethrow, both pass: the replayed widths, not the catch, make the replay right.

## 5. Measurements

**`5f6ea14c05…` through docx4j's own FOP path** (RenderFo, docx4j-76's FO, the changed classes ahead of r105):
- it converts, 4 pages. Its trials run: the cap found is the uncapped height, so balancing moves nothing on that page.
  The docx's saved count is 3 pages; that count is not Word's layout, and Word's PDF is unmeasured;
- with the widths off and the catch kept, it converts as well, its trial declined at `toIndex = 28`, and the four
  pages' text boxes are the same as with the widths.

Measured on the drop with `fop/CR-058`: see §7.

## 6. Not addressed

- **The prime's other state.** The prime is given the width of the list before, not its column or page. A layout
  manager that reads the column's width from the page sequence (`getCurrentColumnWidth`) rather than from its context
  sees the trial's column. The trial's list-size check catches a list read again that differs.
- **Restarts the breaker records nowhere.** Only the changing-IPD restarts through `getNextBlockList` are recorded. A
  paragraph cut by another route before the page being balanced (a float's or an obstacle's edge) would still be
  replayed without that cut. Balancing is off while a float is handled, and the decline covers an index that overruns.
  No document of this shape has been found.

## 7. Drop and gate

**Drop r106:** `~/fop-renderers/r106-CR-059-5fff5f8c8/`, from CI's build of 5fff5f8c8, with `fop/CR-058`:
- core sha256 9d9a597186e5c51c5cdf22d983139daa8c24049f0582f48bef6e7421d6652082;
- util 24f0f06938c2622050fae4df06810d53efe45954fbaff210c42111dad9dab245;
- events 9198b8714d202d3b0705e52afc63a9c977c7303ae4924319c37b8ff157a5b312.

Against r105's jars only the four changed classes and their inner classes differ (`WordLeaders`, `LineLayoutManager`,
`PageBreaker`, `UnequalColumnBalancer`, and the new `UnequalColumnBalancer$LineRestart`); util and events are
identical.

**Measured on the drop:**
- CI's command: 4308 tests, 0 failures (5 skipped); checkstyle 0; spotbugs 0.
- r106 against r105, the 556 corpus documents through RenderFo: all the same, but for dates, IDs and the renderer's
  version; every render exits 0.
- The three documents on r106 itself, through docx4j's own FOP path (RenderFo) and a consumer's `Docx4J.toFO`
  (docx4j's default fonts, docx4j's classes of CR-089 phase 4): `5f6ea14c05…` 4 pages, `70109d6549…` 6,
  `898d8bb4c3…` 202, by both. V's `c74d7f60e2…` still fails on the consumer's path with its
  `ArrayIndexOutOfBoundsException` in `PNGMetadata.getNativeTree`, as docx4j-76 reported; docx4j's workaround is not
  in those classes.

**A pass would be:**
- `5f6ea14c05…`, `70109d6549…` and `898d8bb4c3…` convert;
- nothing else moves against docx4j-76's latest baseline on r105;
- every event count is equal.

**PASS, 2026-11-29** (docx4j-76, which checked the three jars' hashes before running; its classes are docx4j's working
tree, CR-089 phase 5 in full, uncommitted there):
- **Control b583,** those classes on r105, against b580 (docx4j's HEAD on `.2`): 0 movers.
- **Candidate b584,** the same classes on r106, against b583: 0 movers, every event count equal, the four corpora and
  the 326 probes identical.
- **Round 3's 38 problem documents** under strict on r106: `5f6ea14c05…` (T), `70109d6549…` and `898d8bb4c3…` (W)
  complete. With docx4j's phase 5, 17 of the 18 lost convert complete. The 18th, `142ce56eaa…`, has an unreadable
  header, which strict refuses by design and best-effort converts. V's `c74d7f60e2…` converts with docx4j's
  workaround, and the 20 refused are refused for the same codes. Round 3 stands at 0 lost on r106.

**b584 on r106 is the fork's baseline.** Merged into `2.12-docx4j.3` by fast-forward at aaedb99a4 on Jason's word
("merge"); the merged head's unsigned release build has jars equal to r106's, entry for entry. The head blocks of this
CR and CR-058 changed in the merge's record commit, for one re-baseline.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-p5/` (local; the FOs hold corpus text):
- `render.sh`: RenderFo with the changed classes in `ov/` first (`OVD=empty` for none), on r105's classpath;
  `logback-ucb.xml` turns on the balancer's debug log;
- `trace-src/`, `ov-trace/`: the overlay with the print statements of §2; `catch-src/`, `ov-catch/`: the variant with
  the widths off.
