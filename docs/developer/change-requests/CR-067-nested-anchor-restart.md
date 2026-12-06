# CR-067: a block is read again after an edge from the child its following elements name, not from itself

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at fd9e74812 on 2026-12-01, with `fop/CR-065` and
  `fop/CR-066`, on Jason's word ("merge"), after docx4j-76's gate on drop r109 (b601 against b600, 0 movers, every
  event count equal; §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-067-nested-anchor-restart`, stacked on
  `CR-066-soft-return-merge-maps` (code 51ccbf2be).
  - Ordered: by Jason here on 2026-12-01 ("build the fixes; you pick the order"), after docx4j-76's hand-off of
    docx4j CR-089 round 8 for a reading. Built third: it ends the layout but loses nothing silently, and docx4j could
    avoid it.
- **Serves:** Enterprise CR-001 §6.6 item 99, docx4j CR-089 round 8's class AX: `Docx4J.toPDF` lost corpus document
  `29af7d1392…` with a `NoSuchElementException` in `LMiter.next`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. The fault is the fork's own, from `fop/CR-024` §11.12 (c79fefc86).
- **Registry:** `fop/CR-067`, done.

## 1. The failure

On drop r108, through docx4j's own FOP path (RenderFo, docx4j-76's FO):

```
NoSuchElementException
  at LMiter.next(LMiter.java:69)
  at AbstractLayoutManager.setCurrentChildLM(AbstractLayoutManager.java:132)
  at BlockStackingLayoutManager.getNextKnuthElements(BlockStackingLayoutManager.java:282)
  ...
  at PageBreaker.handleFloatLayout(PageBreaker.java:1695)
```

docx4j 17.3.7 with `2.12-docx4j.2` fails the same way (docx4j-76). The document has six pages, five page sequences,
one `fo:float`, 59 absolutely placed containers and 18 lists.

Measured here:
- **The stripped FO** (`docx4j:` attributes removed) fails the same way in the fork's Word mode alone and in its stock
  layout. Apache FOP 2.12 lays it out: 10 pages through RenderFo, 11 through its command line.
- **Plain XSL reaches it:**
  - a left float 63pt tall beside a line, then four one-line blocks;
  - then `<fo:block space-before="6pt"><fo:block>` holding an empty block-container and an `fo:float`.
  - It fails for float heights of 61 to 66pt. The nesting matters.
- **An obstacle's band** (`fox:wrap`) reaches it the same way.
- **Bisected** with old drops' core jars first on the classpath: r37 lays the synthetic FO out; r38 (c79fefc86) and
  `.2`'s r103 fail.

## 2. The cause

The fork's own, from `fop/CR-024` §11.12 (c79fefc86, 2026-10-15), in every release since `2.11-docx4j.7`. Traced with
print statements in an overlay on r108, not in the tree.

1. **No edge before the paragraph.** The float's foot falls in the space before the nested paragraph. That paragraph's
   boxes before the float's anchor are all empty (the empty container), so the break before it is not taken as the
   edge: `PageBreakingAlgorithm` asks that the next box have content (`nextBoxHasContent`, c79fefc86).
2. **The edge before the anchor.** Apache's rule for the float's end then takes the edge at the next legal break,
   before the nested float's anchor box.
3. **The anchor box's chain.** A line manager makes that box with no position (`LineLayoutManager`'s anchor for a float,
   `new KnuthBlockBox(0, ..., null, ...)`). The block above wraps it, so its chain ends at
   `NonLeafPosition(innerBlock, null)`: the inner block, with nothing below it.
4. **The restart.** The break belongs to the inner block. `PageBreaker.handleFloatLayout`'s case for a chain that ends
   at the break's own manager (c79fefc86, meant for a line manager's own leaf) made the inner block its own restart
   child.
5. **The failure.** `BlockStackingLayoutManager.getNextKnuthElements` looked for that child among its children and ran
   past them.

Not item 80's (`fop/CR-052`) mechanism, nor item 90's (`fop/CR-060`).

## 3. The fix

**A block is never its own restart child** (`PageBreaker.handleFloatLayout`, `childNamedAfter`). Where the chain ends
at the break's own manager and that manager is a block (`BlockStackingLayoutManager`), the restart reads on through
the following elements:
- it skips those with no position, or none below the block;
- it stops at the first whose chain names one of the block's children, and restarts there. Here that is the line
  manager the anchor box came from: its next element is the break element it adds after the anchor, carrying its own
  position, and a line manager reads itself again from the break, as Apache's float restart does.

Where an element outside the block, or the list's end, comes first, the content after the edge is the next block, as
for a box outside the paragraph (the existing fallback, with its warning).

A line manager's own leaf is read as before.

## 4. Tests

`NestedFloatAnchorRestartTestCase`, both modes. Four one-line blocks, then the nested paragraph (an empty kept
container, then a float holding a line), then a block. Expected: one page, each line drawn once, the float's among
them:
- **a side float's foot.** A left float 63pt tall beside the first line. Without the fix: the
  `NoSuchElementException`.
- **an obstacle's foot.** A 50pt obstacle with text on both sides, at the column's top, in an otherwise empty
  paragraph. Without the fix: the same.

## 5. Measurements

- **Before the tests, as an overlay on r108** (a fork of this session; the same rule, with the self case left for a
  block where nothing names a child):
  - the synthetic FOs and their variants lay out, the float's text and the block after each drawn once;
  - the stripped document: 11 pages in the stock layout and 10 through RenderFo, as Apache's. No character of Apache's
    output is missing; 378 to 380 more characters are drawn, not checked;
  - the document through RenderFo: 6 pages.
- **The drop:** §7.

## 6. Not addressed

- **The edge rule itself.** An alternative would let `nextBoxHasContent` read past a float's anchor box, so that the
  break before the paragraph is the edge. That would move edges in documents that lay out today; unmeasured.
- **docx4j's FO.** Writing the `fo:float` before its holder container also avoids the failure. The document then
  converts on r108 in 8 pages, against 6 with the fix; neither has been compared with Word.

## 7. Drop and gate

One drop carries `fop/CR-065` to `fop/CR-067`.

**Drop r109:** `~/fop-renderers/r109-CR-067-51ccbf2be/`, built from branch `CR-067-nested-anchor-restart` at 51ccbf2be,
stacked on `CR-066-soft-return-merge-maps` (2f7e0c3f6) and `CR-065-balancing-trial-grid-units` (9be580055), cut from
`2.12-docx4j.3` at ea87b033d (r108's code).
- **The jars:**
  - core sha256 44c5ce0c13cc41a448566a466aea25562c9a2c0ce94546690e1d0ad20337f242;
  - util and events are r108's files, the build's equal to them entry for entry: 24f0f069... and 9198b871....
- **Against r108** only these core classes differ: `PrimaryGridUnit` (and its new `LayoutState`),
  `UnequalColumnBalancer`, `PageBreaker`, `LineLayoutManager` and `WordLineLayoutManager`, with their inner classes.

**Measured on r109:**
- **CI's command:** 4337 tests, 0 failures; checkstyle 0; spotbugs 0.
- **Through RenderFo**, docx4j-76's FOs on docx4j 25c60411f:
  - `3e4c6271d6` (AW) converts, 2 pages; `29af7d1392` (AX) 6 pages; `b3be5bff58` (AY) 6 pages.
  - Their stripped FOs against Apache FOP 2.12's: no character Apache draws is missing (AY's 16 differ only as the fi
    ligature, which Apache publishes as a private-use code point), and no line is drawn more often than Apache draws
    it. AX draws 386 characters more, text Apache cuts at narrow lines' ends.
  - Round 5's `de9e9b36cc` 28 pages and `dfa5245504` (its picture put back) 6 pages, as on r108; round 4's eleven
    documents, every page count as on r108.
- **The corpus:** r109 against r108 on the fork's 556 documents, all the same, apart from dates, IDs and the version.
  Every render exits 0 (`corpus/run109.sh`, `cmp109.py`; `out109/` for the next drop).

A pass would be:
- `3e4c6271d6`, `29af7d1392` and `b3be5bff58` complete under strict;
- nothing else moves against b595 (r108);
- every event count is equal.

Handed to docx4j-76 for the gate.

**Gated PASS 2026-12-01** by docx4j-76 on drop r109, the jar hashes confirmed:
- **Under strict** (docx4j 25c60411f on r109): `3e4c6271d6`, `29af7d1392` and `b3be5bff58` complete, nothing left
  out. On r108 all three are lost.
- **b601 against b600.** Both are docx4j's phase 10 jars, b601 on r109 and b600 on r108, only the core jar swapped. 0
  movers, the scoreboards of real, real2, real3 and real-c2 and the probes' byte-identical, every event count equal.
- **The silent variants:** no corpus of the gate moved, so none holds one.
- **b601 on r109 is the fork's baseline.**

**Merged** to `2.12-docx4j.3` by fast-forward at fd9e74812 on 2026-12-01, on Jason's word ("merge"). The merged head's
unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set) has jars equal to r109's,
entry for entry.

## 8. Tools

`~/fop-session-tools/2026-12-01-cr089-r8/fork/` (local; the FOs hold corpus text), README.txt there; `ax/` (its own
README.txt: the reducer, the synthetic FOs and variants, the trace overlay, the fix sketch).
