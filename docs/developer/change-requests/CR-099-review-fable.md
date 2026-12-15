# Review of fop/CR-099 (the flow read on demand after an edge; CR-096 phase 0c)

Reviewer: a Fable 5.1 agent that did not write the CR. Read-only: the document at aae32303f
(`docs/developer/change-requests/CR-099-windowed-reread.md`), the code at the same commit, CR-096 §6.1 and §13,
CR-093 §9 and §10, CR-098 §2 and §3. Nothing run, nothing edited. Code paths are under
`fop-core/src/main/java/org/apache/fop/layoutmgr/`; line numbers are at aae32303f (the CR cites 800d45d6e, whose
`PageBreakingAlgorithm` numbers are about 124 lower from line 760 on). Where a statement is reasoning rather than a
read of the code, it says "inference".

## Verdict

**Build with changes.** Design D holds: the walk reads the same elements in the same order, so the breaks are the
full list's, *provided* three things the document leaves open are settled first. Two of them make D produce
different elements today as drafted (the footnote separator's length, the span-change signal), one makes the seams
produce different elements (the three post-processing passes look ahead to the next pull), and §4.6's bound for
`deferUnreadAnchoredBands` has a counter-example. None of them argues for A or B; each has a fix inside D. The
§4.1 observer guard also switches D off for the whole layout-engine suite, so the suite as planned would test nothing.

## Findings

### High

**H1. The footnote separator's length is in the algorithm before the walk; under D it arrives mid-walk, or not at all.**
- `AbstractBreaker.createPageBreakingAlgorithm` (516-521) passes `footnoteSeparatorLength` into the constructor, and
  `PageBreakingAlgorithm` copies it (326) and reads its own copy at 2750, 2795-2800 and 3093-3104.
- The breaker's field is set by `PageBreaker.handleFootnoteSeparator` (559-582), which runs from
  `getNextKnuthElements` (593-596, 612-615) only after `containsFootnotes` has seen a `KnuthBlockBox` with anchors
  in the *whole* collected list. Today that is before the algorithm exists. Under D, per chunk (§4.5), the first
  citation of the flow can be in a chunk pulled during the walk; the running algorithm then has `MinOptMax.ZERO`
  (the field's initial value, `AbstractBreaker` 233) and lays the page with no separator. Every re-read list whose
  first citation lies past its first chunk, in a flow with no earlier footnote, breaks differently.
- Fix: the per-chunk `containsFootnotes` step, on first finding a citation, runs `handleFootnoteSeparator` and sets
  the length on the running algorithm (a setter; `loadFootnotes` at 4165-4181 already assigns the field) *before*
  the chunk is exposed. This is exact: the length is read only where footnotes are pending (2744-2750, 3092-3104),
  which needs a box with anchors to have been handled (699-706), i.e. after that chunk's exposure; and at 2795 only
  with `floatPageFootnotes > 0`, relayed from an earlier list that already had it. Add the test: body obstacles on
  pages 1 to 4, the flow's first footnote on page 5, D on and off.

**H2. The seams: all three post-processing passes look forward to the next finite break, which lies in the next pull.**
- `WordFlowLayoutManager.moveLeadingBehindBreaks` (454-500): for a `LeadingGlue` it scans forward to the next box or
  finite penalty (464-475). At a chunk's end there is neither, so `target < 0 && !boxFollows` and the glue is
  **removed** as "the flow's last line" (493-497). On the whole list it is moved behind the in-between break of the
  next block (489-492). A Word-mode paragraph ending a chunk loses its last leading: a line moves.
- `WordFlowLayoutManager.boundKeepChains` (154-272): at a legal break the chain is judged at `height + p.getWidth()`
  (221, 231); at the list's end it is judged at `height` alone (267-271). A chain ending a chunk is judged without the
  break's width (which carries a table's repeated header, 209-216); the whole list judges it with. And the in-between
  break's strength is known only after the next child is collected: `FlowLayoutManager.addChildElements` collects the
  child (188-190) and then adds the `BreakElement` from the child's keep-with-previous (194-197;
  `BlockStackingLayoutManager.addInBetweenBreak` 524-547). So "a chunk ends only at a break that isn't an infinite
  keep" (§4.3) cannot be decided before the next child is pulled.
- `SpaceResolver.resolveElementList` (627-701): the trailing unresolved group of a chunk is resolved with `last = true`
  (657, 677-689); on the whole list it is resolved together with the break and the next block's leading spaces, with
  `last = false`. `first` (631, 699) is true for the list's first group only, so it must be carried across chunks.
- The document names the `first`/`last` question (§4.3) but calls the other two "local". They are local in the
  wrong direction: they look ahead.
- Fix: define a **settled frontier**. After each pull, run the three passes (in today's order: resolve, move leading,
  bound chains) over the elements from the previous frontier, with carried state; expose to the walk only the elements
  up to and including the last finite penalty (`< INFINITE`, forced breaks included) that came out of a fully
  resolved group. Everything after it is the unsettled tail: its glue may move (490-491 inserts right after the
  penalty, shifting later indexes), its infinite penalties may be reduced (377-379), its spaces are unresolved. A
  keep chain longer than a page holds the frontier back for a page; that is the chain read whole, as §4.3 intends.
  A pull that ends the list (no next child, a forced break, a span change) must first complete it in place
  (`endSequence` 177-197: trailing non-boxes stripped, the penalty-glue-penalty terminator appended; the forced break
  removed and its class read, `AbstractBreaker` 865-893) and only then expose the tail: the walk must see the
  terminator, never the raw forced break (its class sets `currentKeepContext`, `PageBreakingAlgorithm` 2040-2060, and
  `handleFloatLayout` reads `isForcedBreak()` at 1755). `endBlockSequence` today copies into a new `BlockSequence`
  (205-215); under D the completion must be in place, since `alg.par`, `blockList`, `originalList` and
  `effectiveList` are the one object.

**H3. §4.6's bound for `deferUnreadAnchoredBands` is unsound; a counter-example (inference, not run).**
- The scan (816-839 in the CR; 929-953 here, `for (i = edgeIdx + 1; i < par.size(); i++)` to a forced break) puts off
  the page every *started* anchored obstacle with a row whose holder box lies after the edge in this list. The CR
  infers "the holder lies before that page's foot" because the obstacle was started on the page its holder lay on,
  and proposes the scan end at the foot plus the walk's reach (about half a page).
- But the holder's place in *this* list is not where it lay when the obstacle was armed; that is the scan's whole
  purpose (the comment at 918-925: "its holder pushed down since by the lines narrowed beside the band that ends
  here"). The push is bounded by the band's height, about a page, not by half a page. Shape: paragraph A holds
  picture O1 (narrow, room beside, band y 100 to 650 on a 700pt body); paragraph B, right after A, holds picture O2
  (anchored, band from B's top, 300pt tall). The first read's page scan (`scanObstaclesOfFirstPage` 1000-1023,
  `armObstaclesOfPageAfter` 1029-1056) arms both and gives O2 a row at B's full-width place, y 420
  (`setRow` 1160, `armedObstacles.add` 1181). After O1's top edge A is read beside the band: 40 full-width lines
  become about 34 narrow ones in the band and the rest below it at full width, so B's box lands about 1270pt from
  the page's top, 620pt past O1's foot edge at 650. The unbounded scan finds B's box and moves O2's row to
  `UNREAD_BAND`; a scan bounded at 700 + 350 does not. `continueBesideObstacles` (1355-1443) then finds O2's stale
  row active at 650 (`activeObstaclesAt`), and the lines after the foot are laid beside a band whose picture is on
  the next page. Different layout.
- `fop/CR-098` adds the same call from `endBandAtPageFoot` (1331-1341) at a list's *start*, where the scan covers the
  whole list and the holder can be anywhere in it.
- Fix, exact and without a scan: the started anchored obstacles with a row on this page are few (the page's set).
  For each, decide "holder not yet met in this list at or before the edge": `handleBox` already calls
  `startedHolderOf` for every box (`placeUnreadBand` 1222-1223, `takeUpOnLaterPage` 1283-1284), so record the started
  holders met up to the edge. A holder not met is after the edge in this list, or before the list's start; tell them
  apart by document order of the holder's manager against the list origin's (`UnequalColumnBalancer.ListOrigin`
  holds the flow child index or the restart position; within one flow child, the managers' preorder). Where that
  comparison is not available, fall back to the scan bounded at the foot plus a page plus the walk's reach, with the
  check mode of §4.6 comparing against the unbounded scan on the shape above, which should be a test either way.

**H4. The §4.1 observer guard turns D off for the whole layout-engine suite.**
- `LayoutEngineTestCase` (fop-core/src/test/java/org/apache/fop/layoutengine/LayoutEngineTestCase.java 140-141) adds an
  `ElementListCollector` to `ElementListObserver` for every test, element-list checks or not. With "not while an
  element-list observer is active", every test in `fop/test/layoutengine/standard-testcases` and the fork's own
  Word-mode layout tests run eager, and §5's "the layout tests, both modes, with D on and off" compares eager with
  eager. The equality runs would then rest on fs9 and the probes alone.
- Fix: under an observer, run D and complete the list after the walk (pull the rest of the flow, then
  `observeElementList`), so the observer sees a whole list and the element-list checks see today's elements *unless*
  collection depends on state the walk changed, which is exactly what should fail a test. Or at least run the suite
  a second time with the property forcing D on and the observer's lists ignored. Say which in §4.1 and §5.

### Medium

**M1. The span-change signal is read by the walk from the shared `childLC`, and under D it arrives mid-walk.**
- `FlowLayoutManager.handleSpanChange` (213-237) runs for every child collected (170), the restart's first included,
  and calls `context.signalSpanChange(span)`. `LayoutContext.signalSpanChange` (607-620) sets
  `currentSpan = nextSpan` (which `getNextBlockList` had reset to `NOT_SET`, `AbstractBreaker` 821, then
  `restoreSpan` 827) so `getCurrentSpan()` returns `EN_NONE` from the signal on.
- `PageBreakingAlgorithm` reads `childLC.getCurrentSpan()` at 444 (`initialize`: `retrieveFootnotes`, and
  `totalWidth += insertedFootnotesLength`, 448-451 and 480-482), 1034 (a page-relative obstacle's column geometry)
  and 1489 (`columnOf`, a settled drawing's place). Today the signal precedes the walk and all three see the
  post-signal value; under D the reads before the pull that meets the change see the restored span. A re-read list
  in a `span="all"` stretch that ends at a span change back to columns is laid differently where footnotes are
  relayed or a page-relative obstacle is armed.
- Today's value after the signal (`EN_NONE` for a list that *is* in a span-all stretch) looks like a latent quirk,
  not a rule; but fixing it is a behaviour change to gate on its own. For D, snapshot the list's span at its start
  (it is what `restoreSpan` set) into the algorithm, or exclude page-sequences with span changes from the first
  build. Test documents: CR-026's 10598, 6116, 1137, 11092.

**M2. `nextSequenceStartsOn` and `handleSpanChange` are computed at `getNextBlockList`'s return; under D the list's end
is known at completion, possibly mid-walk.**
- `AbstractBreaker.getNextBlockList` (856-901) reads the forced break's class (872-889) and the span signal
  (`handleSpanChange`, 858, 864; `PageBreaker` 224-237 sets `needColumnBalancing`) and returns the value `doLayout`
  keeps for the next list (413, 457, 486) as its `startOn` (861) and for `handleBreakTrait` (`PageBreaker` 292).
  `needColumnBalancing` is read right after the walk (`balanceUnequalColumns` 421). Route all of it through the
  list's completion record, read when the next list is begun and before `balanceUnequalColumns`.

**M3. The lazy list's surface.** `BlockSequence extends BlockKnuthSequence extends KnuthSequence extends ArrayList`
(`KnuthSequence` 30). `ArrayList.get` checks the private `size` field before any override can pull; iterators,
`listIterator(int)` (`handleFloatLayout` 1765, `KnuthSequence.getFirstBoxIndex` 191-196), `indexOf` (1110, 1135,
1581, 1607, 3692, 3894, 3915, and 1061's `par.indexOf(first)`), `contains`, `toArray`, `subList`, `addAll`,
`toString` (`log.trace(par)`, `BreakingAlgorithm` 566; `LOG.trace(elems)`, `SpaceResolver` 629) all read the field.
Enumerate and override every path; keep the superclass's storage empty and the elements in a field of the lazy list,
so that a missed path fails at once (an empty list) rather than silently reading a short one; `indexOf` must search
the collected prefix only (its argument is always a collected element). Define the `size()` rule precisely:
`KnuthSequence.getElement` (183-187) calls `size()` *before* `get(index)`, so "pull until one element lies beyond the
highest index read" must count the index about to be read; otherwise `getElement` returns null at the frontier.

**M4. A cell's `fox:wrap` container registers a new obstacle at every re-read of its row group** (CR-096 §6.7;
`RowGroupLayoutManager` 106-107 makes the cell managers again; `ObstacleRegistry.register` 48-56 deduplicates on the
manager). Under D a table is re-collected only when it is within the walk's reach, so fewer duplicates exist, and
`hasPending` (88-95) and `firstHeldBy` (105-115) can answer differently; a duplicate is held by the table's box
(`setParent(tableLM)`, 107) and gets armed there. The CR's "no more often" (§4.7) is right in the other direction:
less often, and `hasPending` sees it. Deduplicate on the FO (`getFObj()`) before or with D, as a change gated on its
own (likely 0 movers, since docx4j writes no cell containers yet, Enterprise item 114), or exclude.

**M5. The estimate leaves out the pulls before and after the walk.** `moveAnchoredBands` runs in `initialize` for
every list after a foot (473-478, 788: `for (i < par.size() && y <= pageHeight)`) and pulls a page before the walk
starts; `armObstaclesOfPageAfter` (1029-1056) a page in a fresh list's first-page scan; the post-walk reads
(`addAreasForFloats` 1877-1884, `continueBesideObstacles`' `firstBlockAfterEdgeClear`, `firstBoxAfterEdgeFixedIPD`,
`firstLineTextBottomAfterEdge`, `firstRunAfterEdgeWidth`) stop at the next content box. §2.5's sketch counted `get`
during the walk only (it says so). So a pass is nearer 1.5 to 2 pages than "the walk's reach plus a flow child", and
§5's 1.35 times becomes about 1.4 to 1.6 by the same arithmetic, against an acceptance of 1.5. The index (§4.9) is
needed to land under it, and the elements-collected counter of §5 should be read on the first drop, not the last.

**M6. The size.** H1 to H4 and M1 to M4 are each a day or two of design and test on top of §6's list, and the
frontier rule (H2) is the kind of thing that takes a second drop. 12 to 18 days, two drops likely, rather than 9 to 13.

**M7. Scope guards to add or state.** (a) A page being balanced (`balancingCap > 0`, `PageBreaker` 414-419) walks the
same list a second time (`findBreaksUnderCap` 440-451); D is consistent with it, but take unequal-column
page-sequences out of the first build and say so (the CR's "columns alike" describes the cap-finding pass only, 421).
(b) Apache's restart for a change of width also reads the list after the walk through `RestartAtLM` (`AbstractBreaker`
466-479) for `firstElementsForRestart`; bounded by the next restartable manager, but list it among the readers (§4.4).
(c) The side-float edges (CR-023, CR-033, CR-034: `splittableFloatOf`, `drawSplitParts`) ride the same path; the test
list has them, which is right; name them in §4.1.

### Low

**L1.** The CR's line numbers are 800d45d6e's; `PageBreakingAlgorithm` moved by about 124 lines after CR-098 (its
3412/3420 are 3536/3544 here; 760/961 are about 884/1085). Re-cite at the build's base.

**L2.** §2.1's mechanism is slightly off, the conclusion right: while a float is handled every active node is
deactivated at every legal break (`BreakingAlgorithm` 1046-1049) and one is re-activated where the break is feasible;
once the break is the edge (`edgeElementIdx >= 0`) `PageBreakingAlgorithm.activateNode` (1850-1864) records the edge
node and activates nothing, so the walk ends at the first feasible break at or after the edge
(`findBreakingPoints` 584-586). The half page past the edge in §2.5 is the forward scans at the edge
(`nextLegalBreakCrossesPageFoot` 2289-2321, `widthUpToNextBox`, `nextLineCrosses`) plus the walk to that break.

**L3.** §4.7 confirmed, path by path. Collection reads of page-sequence state are the intrusions and band segments
only (`LineLayoutManager` 355, 702; `WordLineLayoutManager` 4245, 4666-4667, 4816-4822; `FlowLayoutManager` 426 is
area-time), set between passes (`PageBreaker` 1989-1991, 1333-1334, 1424-1430), and the current viewport's column
width (`WordLineLayoutManager` 4665, 4820; `WordListItemLayoutManager` 505), which `addAreas` moves, not the walk.
The walk writes `setStarted`, `setRow`, `settle`, `setArmedPage`, `takeUpAgain`, `setNextEventIsTop`,
`addPageObstacle`; no collection path reads any of them (grep over `layoutmgr/`). `settledDrawing` is read in
`getParentArea` (`BlockContainerLayoutManager` 1164, 1222), area-time, as the CR inferred. Table header and footer
footnotes are added to the PSLM in `addAreas` (`TableContentLayoutManager` 534, 569), not in collection. So the
divergence paths are H1, M1 and M4, not the registry or the intrusions.

**L4.** §4.4's `lastListLastChild` claim confirmed: only `recordListOrigin`'s fresh-list branch reads it (372-388); a
restart's branch (390) does not; and a fresh list follows a completed one, since every edge and every width change
restarts (`handleFloatLayout` 1717, 1730, 1736, 1821; `AbstractBreaker` 486).

**L5.** §3.1 confirmed: A cannot be made exact without carrying the active-node set across the window's end, which is
D; a commit rule on the active nodes' common ancestor keeps the committed breaks but not the demerits after them
(`BreakingAlgorithm` 1387-1391; `KnuthPageNode`'s footnote fields 340-345). §3.2 and §3.3 agreed.

**L6.** A legal break before a table beside a band scans the table to its end (`nonRestartableExtent` 2378-2390,
`startsNonRestartableThePageCannotHold`); one flow child, so a 300-page table is pulled whole there. §8's "little to
save in a flow that is one child" covers it; say that it is also *where* the pull is largest.

**L7.** The digest (§4.8) should hash the settled prefix only (H2) and, at each pass's start, the registry's started
flags and rows, the intrusions and the page's obstacle set, so a divergence is localised to collection or to the walk.

**L8.** `getNextKnuthElements`' pull loop (`PageBreaker` 588-590, 606-609) and `FlowLayoutManager`'s `isFinished`
(161, 204-206) and `hasMoreContent()` (630-632) are consistent with D once `setFinished` moves to completion; the
`while (hasMoreContent())` loop (`AbstractBreaker` 408) reads it after each pass, by when completion has or has not
happened correctly. Noted as checked, no change.

## Changes asked

1. Hand the footnote separator's length to the running algorithm at the chunk that first cites a note, before
   exposing the chunk (H1); add the page-5-footnote test.
2. Replace §4.3 with the settled-frontier rule (H2): exposure up to the last finite penalty of a resolved group;
   the three passes incremental with carried state; completion in place before the final tail is exposed.
3. Replace §4.6's bound with the exact rule from the started holders met up to the edge (H3), or bound the scan at
   the foot plus a page plus the reach with the check mode; add the two-long-paragraphs shape as a test either way.
4. Under an element-list observer, run D and complete after the walk, or run the suite twice (H4); say so in §4.1 and §5.
5. Snapshot the list's span into the algorithm, or exclude span-changing page-sequences (M1); route the list's end
   class and span signal through a completion record (M2).
6. Specify the lazy list's overrides and the empty-superclass safeguard, and the `size()` rule with `getElement`'s
   probe counted (M3).
7. Deduplicate cell registrations on the FO, gated separately, or exclude cells' containers (M4).
8. Re-estimate with the pre- and post-walk pulls counted, and read the collected-elements counter on the first drop
   (M5); size at 12 to 18 days (M6).
9. Exclude unequal-column page-sequences from the first build; list `RestartAtLM` and the side-float edges among the
   readers (M7).
10. Re-cite the code at the build's base (L1); correct §2.1's mechanism (L2); widen the digest (L7).

## What I could not check

- Nothing was run. H3's counter-example is reasoning over `armObstaclesOfPageAfter`, `armObstacleHeldBy`,
  `deferUnreadAnchoredBands` and `continueBesideObstacles`; it wants an FO on r152 before it is believed.
- `ElementListCollector.observe`'s copy timing (whether it copies the list at observation or holds a reference);
  H4 stands either way.
- `UnequalColumnBalancer` beyond `findCap`'s entry (224-245): its trials run on a fresh flow manager, not the breaker's
  list, and only after a walk with no edge; I did not read the trial code.
- `WordLineLayoutManager`'s 5,000 lines beyond the greps for page-sequence state; `RestartAtLM`'s forward reach;
  `BlockContainerBreaker`'s nested `doLayout` under collection (it reads the current viewport, which the walk does not
  move).
- The 0b sketch's overlay source (`~/fop-session-tools/2026-12-15-cr099-0c/src`) was not read; §2.5's numbers are
  taken as given.
