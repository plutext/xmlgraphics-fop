# CR-063: the nodes made before recoverFromTooLong inserts a penalty move on with their elements

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at cc2465b9a on 2026-11-30, with `fop/CR-064`, on Jason's
  word ("merge"), after docx4j-76's gate on drop r108 (b595 against b594, 0 movers, every event count equal;
  `fop/CR-064` §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-063-recovery-node-positions`, cut from `2.12-docx4j.3` at
  bb26ddd81 (code 098bbdf8f).
  - Ordered: by Jason here on 2026-11-29 ("build a fork fix for item 96 and item 97"), after docx4j-76's hand-off of
    docx4j CR-089 round 5.
- **Serves:** Enterprise CR-001 §6.6 item 96, docx4j CR-089 round 5's class AD: `Docx4J.toPDF` lost corpus document
  `de9e9b36cc…` with an `IndexOutOfBoundsException` in `PageBreakingAlgorithm.getFootnoteList`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** Apache's. JIRA drafted (`docs/upstream/recovery-node-positions.txt`), not filed; branch
  `FOP-recovery-node-positions` in `../fop-upstream-wt` (e9c4ca691, on `main` 8c1244295), local. Jason's.
- **Registry:** `fop/CR-063`, done.

## 1. The failure

On drop r107, through docx4j's own FOP path (RenderFo, docx4j-76's FO):

```
IndexOutOfBoundsException: Index 0 out of bounds for length 0
  at PageBreakingAlgorithm.getFootnoteList(PageBreakingAlgorithm.java:2974)
  at PageBreaker.finishPart(PageBreaker.java:888)
  at AbstractBreaker.addAreas(AbstractBreaker.java:762)
```

The document's one footnote is cited in a block-container fixed at 756.79pt. The container is in the cell of a
table's first row, kept together and with the next, on a landscape page whose body is 517pt. docx4j 17.3.7 with
`2.12-docx4j.2` fails the same way (docx4j-76). Through docx4j's path, Apache FOP 2.12 fails first on item 82's NPE (a
footnote in a fixed-bpd container, fixed in the fork by `fop/CR-054`).

Measured here:
- **The stripped FO** (`docx4j:` attributes removed) fails the same way in the fork's Word mode alone, with no docx4j
  and base-14 fonts. The fork's stock layout lays it out in 27 pages.
- **A synthetic FO** of a dozen lines fails on Apache FOP 2.12 and on Apache `main` 8c1244295 (in `updateData2`), and
  on r107's stock layout and Word mode (in `finishPart`, past `fop/CR-061`'s guard there). It holds a line with a
  footnote citation and a 500pt picture, on a 360pt body, then a block.

## 2. The cause

Apache's. Traced with print statements in an overlay on r107, not in the tree: each node's maker and footnote state,
the element list's head at each, and each restart.

1. **The insertion.** Where the first too-long node is the element list's first break and the list does not begin
   with a penalty, `BreakingAlgorithm.recoverFromTooLong` inserts a zero penalty at index 0
   (`KnuthPenalty.DUMMY_ZERO_PENALTY`). This is so that an empty page can have a break of its own before the first
   box. Every element moves one place on, but the nodes made before keep their positions.
2. **The stale node.** One of those nodes is the too-long node itself, just kept by `recoverFromOverflow` as
   `lastRecovered`, the point the recovery rolls back to.
3. **The roll-back.** Once the empty pages the recovery inserts pass `getMaxRecoveryAttempts` (five), the breaker rolls
   back to `lastRecovered` and restarts from it. Its position now names the element before its break.
4. **The lost note.** In the document, as in the synthetic FO, that element is the box citing the footnote.
   `PageBreakingAlgorithm.restartFrom` removes the note lists of the boxes met from the restart's position on, its
   loop including the position itself, so the box's list goes. It then takes back the node's footnote state, which
   counts the note as placed. The box is not read again.
5. **The failure.** The note lists are empty where every later node holds one note placed. The first page's part
   reads list 0 of none: in `updateData2` on Apache, and in `PageBreaker.finishPart` past `fop/CR-061`'s guard.

**Where it is reached.** The document reaches it only in Word mode. `fop/CR-031`'s bounded keep chains
(`WordFlowLayoutManager.boundKeepChains`) reduce the row's keep to a penalty of 900, a legal break straight after the
757.8pt box. In FOP's stock layout the first legal break comes after the next box, so the stale position names a box
with no note, and the document lays out.

**Not item 92's cause.** Round 4's `b1356d9c76`, cut down, shows no such roll-back.

## 3. The fix

**The nodes made before the insertion move on with the elements they name** (`BreakingAlgorithm.elementInsertedAtHead`,
called where the penalty is inserted). That is `lastTooLong`, `lastTooShort`, `lastDeactivated` and `lastRecovered`,
and the nodes before each of them, each chain moved once. `KnuthNode.position` is no longer final.

A start node at the head, with no previous node, stays. It stands before the inserted penalty, where the empty page's
node is then made, as Apache's insertion means. A start node further on is moved like the rest (a list read from a
later start, `PageBreaker`'s restart).

`PageBreakingAlgorithm` names the nodes it keeps across a recovery (`nodesKeptAtInsertion`): `bestNodeForIPDChange`,
`bestNodeForLastPage`, `lastBeforeKeepContextSwitch`, and the fork's `rewindTo` and `bestFloatEdgeNode`. It also moves
the element indexes it keeps: Apache's `storedPrevBreakIndex` and `storedBreakIndex`, and the fork's `edgeElementIdx`,
`lastLegalBreakIdx`, `preAnchorBreakIdx` and `deferredBoxIndex`.

With the fix, the roll-back restarts after the box. The box and its note are on the first page, overflowing it, as FOP
lays out any content no page can hold.

## 4. Tests

- `RecoveryNodePositionsTestCase`, both modes: a line holding the citation and a 500pt picture, and a block-container
  fixed at 500pt holding it (the document's shape), each first in a 360pt body, then a block. Expected: two pages,
  the note and the tall box on the first, the block after on the second. Without the fix: the exception, in all four.
- The layout test `footnote_tall-first-box.xml` (Apache's shape, upstream-bound): the line. Without the fix: the
  exception.

## 5. Measurements

- **Before the tests, as an overlay on r107:**
  - the synthetic FO: 2 pages in both modes;
  - the stripped FO: Word mode 28 pages; the stock layout 27 pages, its text identical to r107's;
  - the document through RenderFo: 28 pages, the note at page 1's foot.
- **The drop, r108** (`fop/CR-064` §7): `de9e9b36cc` converts, 28 pages; round 4's eleven documents as on r107; the
  556 corpus documents the same as on r107.

## 6. Not addressed

- **Indexes held outside the algorithm.** Where the page breaker reads a list again from a later start
  (`PageBreaker`'s restart), the caller keeps that start index itself (`newStartPos`), and an insertion would move
  the elements under it. This is Apache's design, unmeasured, and no document is known to reach it. The fork's own
  indexes in `PageBreakingAlgorithm` are moved (§3). Only an insertion with a float or an obstacle pending at the
  list's start would exercise them, and none has been seen.
- **The current element's index in the main loop.** After an insertion, the main loop's index is one short. The
  restart that follows reads from its node's position, so only the restart's footnote loop sees the short index. That
  loop then stops one element early, at the element before the current one. The current element is a legal break,
  never a box citing a note, so nothing is missed.

## 7. Drop and gate

See `fop/CR-064` §7: one drop, r108, carries both. Gated PASS 2026-11-29 by docx4j-76 (b595 on r108 against b594,
0 movers, every event count equal; `de9e9b36cc` and `dfa5245504` complete under strict); merged at cc2465b9a.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-r5/fork/` (local; the FOs hold corpus text), README.txt there: `ad-src/` (the
trace overlay), `fix96-src/` (the fix as an overlay on r107), `syn/` (`cli.sh`, `wf.sh`, `tall1.fo` and `tall2.fo`,
the synthetic FOs).
