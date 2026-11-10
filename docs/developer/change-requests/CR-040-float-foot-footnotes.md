# CR-040: the content after a float's foot counts only its page's footnotes

- **Status:** BUILT 2026-11-11 on branch `CR-040-float-foot-footnotes`, cut from `2.12-docx4j.2` at 3a18fab5b; the code
  commit and the drop are in §5. Not gated, not merged.
- **Ordered:** 2026-11-11 by Jason through docx4j-cc ("Commit the hoistFloats removal and Have the fork build its
  footnote fix").
- **Serves:** Enterprise CR-001 §6.6 item 67: at a float's foot, footnotes placed on earlier pages are counted again.
- **Capability:** none. It fixes Apache FOP's own float handling, not a hook. docx4j has no workaround to lift.

## 1. The defect

docx4j-cc's gate b422 removed docx4j's `WordLayoutFixups.hoistFloats`, so that its floats stay in their paragraphs
and are drawn (§6.6 items 36 and 66). Corpus 2451 then lost 71 lines and gained a page.

On page 14 the restored picture (a left float, 178.5 by 212.2pt) is at Word's place. But the page ended after the
paragraph ending "dvije trećine ukupnog uvoza", about 80pt early. The empty paragraph and "Ukratko, ako se govori o
rundama ..." (about 83pt) went to page 15, though Word sets them on page 14 above footnotes 4 and 5, as b421 did
without the float.

## 2. The mechanism

At a float's end edge the page breaker reads the content again from the float's foot in a new element list
(`PageBreaker.handleFloatLayout`). The new list's algorithm starts the page's used height at
`pslm.getOffsetDueToFloat() + insertedFootnotesLength` (`PageBreakingAlgorithm.initialize`'s setup, the
`handlingEndOfFloat` branch). The footnote state comes from the old list, relayed through `relayFootnotes`,
`PageSequenceLayoutManager.holdFootnotes` and `PageBreaker.retrieveFootones` into `loadFootnotes`.

`insertedFootnotesLength` there is the total of every footnote placed since that old list BEGAN, not the float's page's.
Where the list began pages earlier, those pages' footnotes are counted a second time, and the page ends that much
early.

Measured on r71 with a trace overlay (2451's b422 FO, docx4j's Word-mode managers): 137988 mpt added at page 14's
float foot, where page 14's own footnotes 4 and 5 are 57495. The other 80493 is footnotes 1 to 3, on earlier pages.

Reproduced outside docx4j, on a two-page FO: footnotes on page 1, then a float whose foot falls on page 2. Page 2 holds 7
fewer lines (140pt) than without the float; page 1's three footnotes are 144pt. The same on the fork's CLI (r71) and on
an Apache `main` build (1301bcf74 plus one unrelated commit), so it is Apache's.

It doesn't show where the footnotes are on the float's own page, which is counted right. So it needs footnotes on an
earlier page of the same element list. A list that starts on the float's page (after a forced break, or at the start
of a page-sequence) can't have them. That is why 2451 met it and docx4j's probes did not.

## 3. The fix

FOP already relays where the float's page's footnotes begin, for adding their areas: `previousFootnoteListIndex` and
`previousFootnoteElementIndex`, taken in `relayFootnotes` from `bestFloatEdgeNode.previous`, the node that began the
page. A list that is itself relaying keeps the indexes it was given, since it started on that page.

CR-040 relays that node's `insertedFootnotes` beside them, the same way:
- `PageBreakingAlgorithm.pageFootnoteBase` is set in `relayFootnotes` from `bestFloatEdgeNode.previous`, kept by a
  list that is relaying, and passed through `holdFootnotes` and `loadFootnotes`, each gaining one parameter.
- At the end edge the list starts at `getOffsetDueToFloat() + insertedFootnotesLength - pageFootnoteBase`.
- The base is 0 when nothing was relayed, so a list without relayed footnotes is as before.

Files: `PageBreakingAlgorithm`, `PageBreaker`, `PageSequenceLayoutManager`. docx4j calls none of the three methods
whose signatures changed.

Not changed: the setup's `span="all"` branch also adds the relayed `insertedFootnotesLength`. It is not reached by
this defect's relay (the base is set only at a float's edge), and it is not measured here.

## 4. Tests

- Layout test `float_foot-footnotes.xml`, three page-sequences:
  1. a footnote of three lines on page 1, a float's foot on page 2: page 2 holds 20 lines (r71: 17);
  2. footnotes on page 1 and, before the float, on page 2: page 2 holds 18 lines and its own footnote (r71: 15);
  3. the control, the footnote on the float's own page: 17 lines with or without the fix.
- The test fails on r71 at exactly the two checks the fix changes.
- 2451's b422 FO through docx4j's managers, with the change compiled over r71: Word's 71 pages, with page 14 as
  Word's ("Ukratko" at 598.3 to 639.7, Word's 599.7 to 640.9, footnotes 4 and 5 below it).
- b422's other movers (4025, 2823, 8985, 11741, 5604) don't reach it: none counts earlier footnotes at a float's foot,
  and the fix changes none of their page counts. 4025's -4 is another cause, untraced.

## 5. Build and drop

See the commit that follows this one on the branch and the drop line added there.

## 6. Gate

Baseline: docx4j-cc's b422 (r71's jars, docx4j 543601b4d with the hoist removed). Pass: 2451 back to Word's 71 pages
with page 14 as Word's; nothing else moves, or what moves is read toward Word; event counts equal but for 2451.

## 7. Upstream

Apache's defect: the end-edge setup line is Apache's, from its float support. Not filed; a JIRA text and a pull request
are Jason's call. Reproducer: the two-page FO of §2 (`~/fop-session-tools/2026-11-11-2451-float-page-end/min/p2-float.fo`,
no corpus content).
