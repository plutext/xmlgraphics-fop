# CR-068: a column-balancing trial does not restart at a break among the elements carried over to its list

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at 86466083e on 2026-12-02, on Jason's word ("merge"), after
  docx4j-76's gate on drop r110 (b604 against b603, 0 movers, every event count equal; §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch
  `CR-068-trial-carried-elements`, cut from `2.12-docx4j.3` at 5fb8f3c8c (code 7a14f252f).
  - Ordered: by Jason here on 2026-12-02 ("build fop/CR-068"), after docx4j-76's hand-off of docx4j CR-089 round 9's
    BA for a reading and the reading's agreement (Enterprise §6.6 item 101).
- **Serves:** Enterprise CR-001 §6.6 item 101, docx4j CR-089 round 9's class BA: `Docx4J.toPDF` lost corpus document
  `a621727bdf…` with a `NullPointerException` in `RestartAtLM.getRestartAtLM`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. The fault is the fork's own, from `fop/CR-026` phase B (1d6dd8be6).
- **Registry:** `fop/CR-068`, done.

## 1. The failure

On r109, through `Docx4J.toPDF` (docx4j 82600725b, docx4j-76's run reproduced here):

```
NullPointerException: Cannot invoke "org.apache.fop.layoutmgr.Position.getLM()" because "position" is null
  at RestartAtLM.getRestartAtLM(RestartAtLM.java:108)
  at UnequalColumnBalancer.readAgain(UnequalColumnBalancer.java:331)
  at UnequalColumnBalancer.layTrial(UnequalColumnBalancer.java:310)
  at UnequalColumnBalancer.findCap(UnequalColumnBalancer.java:241)
  at PageBreaker.balanceUnequalColumns(PageBreaker.java:412)
```

docx4j 17.3.7 with `2.12-docx4j.2` fails the same way, and so does round 8's docx4j with r108 (docx4j-76). The
document is WPS Office's: one A4 landscape page sequence, two columns of 6,767 and 6,766 twips
(`fox:column-widths="338.35pt 338.3pt"`), then a continuous one-column section (`span="all"`). Apache FOP 2.12
converts it. So does r109 with the section's `w:equalWidth="1"`, docx4j-76's probe copy.

Measured here:
- **RenderFo does not reproduce it.** Its font mapper finds no Source Han Sans CN, so the text is set in a substitute
  and the break falls elsewhere. The stripped FO with base-14 fonts lays out in every mode for the same reason.
- **Plain XSL reaches it,** in the fork's stock layout and in Word mode:
  - two columns of unequal width (140pt and 210pt, or 175pt and 175.05pt);
  - paragraphs, then a table whose four-line last row is split at page 1's foot;
  - then two paragraphs and a `span="all"` block on page 2.

  Apache FOP 2.12 lays it out.
- **Bisected** with old drops' core jars first on the classpath: r25 (phase A) lays the synthetic FO out; r26
  (1d6dd8be6), r27 and `.2`'s r103 fail.

## 2. The cause

The fork's own, from `fop/CR-026` phase B (1d6dd8be6, 2026-10-08), in every release since `2.11-docx4j.6`. Traced
with print statements in an overlay on r109, not in the tree.

1. **The carried elements.** Page 1's columns end inside a table. A table is not restarted at a change of width, so
   the page breaker carries the rest of the table's elements over to the head of page 2's list
   (`RestartAtLM`'s `firstElementsForRestart`). Here that is one box, the remainder of the table's last row, and the
   penalty and glue after it.
2. **The trials.** Page 2 ends at the `span="all"` block, so its columns are balanced by trial. Each trial reads the
   list again on a flow layout manager made for the purpose and thrown away after it. `replayOrigin` puts the same
   carried elements at the head of the trial's list, as at the head of the breaker's (`ListOrigin.firstElements`).
   Their positions name the page breaker's managers, not the trial's.
3. **The break.** A trial capped at half the list's height (62.93pt) ended its first column right after the carried
   row, at the penalty between the table and the next flow child. That penalty's position is the page's own flow
   manager.
4. **The restart.** `readAgain` handed the break to `RestartAtLM`. It walks the next element's chain for the break's
   manager, the page's flow manager. The next element is the trial's, its chain holding only the trial's managers,
   so the walk ran off its end.

Apache's own restarts never mix two trees, so `RestartAtLM`'s walk is sound for them.

**No silent variant.** The walk matches managers by identity, and a trial's chains never hold the page's managers.
So a break among the carried elements either throws, or is declined as one inside a table (`containsNonRestartableLM`),
or by the check that the restart lies on the trial's tree (`onTree`). No trial reads its list again from a wrong
place.

## 3. The fix

**A trial does not restart at a break among the carried elements** (`UnequalColumnBalancer.readAgain`). A break whose
position is not on the trial's tree is declined before `RestartAtLM` is asked. The height the trial was run for counts
as infeasible, as for a break inside a table, and the search goes on above it.

The class javadoc now says what the carried elements are and why a trial doesn't restart among them.

## 4. Tests

`BalancingTrialCarriedElementsTestCase`, both modes. Each case has two columns of unequal width, 32 paragraphs and a
table of eight rows whose four-line last row is split at page 1's foot. Then come paragraphs and a `span="all"` block.
Each expects two pages, every line drawn once, the carried line in page 2's first column, page 2's columns balanced,
and the block across the columns on page 2:
- **the trial breaking after the carried row** (140pt and 210pt, two paragraphs after the table). Without the fix:
  the `NullPointerException`.
- **the same, the columns 0.05pt apart** (175pt and 175.05pt, as the document's). Without the fix: the same.
- **the trials breaking past the carried row** (four paragraphs after the table). It passes with and without the fix,
  a guard for the trials that restart on their own tree.

## 5. Measurements

- **Before the tests, as an overlay on r109** (the same rule):
  - the document through `Docx4J.toPDF` converts, 2 pages. The cap found, 66.57pt, is the true balance there: a
    break among the carried elements left 79.07pt for the second column.
  - Its drawn characters are those of Apache FOP 2.12's render and of the `w:equalWidth="1"` copy's on r109
    (2 pages each).
  - **A sweep** of 594 synthetic FOs (`gen.py`: the paragraphs before, the rows, the last row's lines, the paragraphs
    after, three pairs of widths), area trees in both modes, 1,188 renders:
    - r109 throws on 312, always at `RestartAtLM.java:108`, 104 of 396 for each pair of widths;
    - the overlay lays out all 1,188, every word of each FO drawn exactly once;
    - where r109 lays out (876 renders), the overlay's area trees are byte-identical.
- **The drop:** §7.

## 6. Not addressed

- **The exact reading.** A trial whose first column ends among the carried elements could read the second column
  from the carried elements after the break, followed by the trial tree's list read again from the list's origin at
  the second column's width. Declined instead, where the best balance would end the first column right after the
  carried rows the columns come out less even than they could. Nothing is lost or reordered. How often it happens is
  unmeasured; in the document every such cap was infeasible anyway.
- **A break at an element with no position.** Both `RestartAtLM` and the balancer read such a break from the list's
  first element (Apache's rule), which in a list carrying elements is a carried one. Such breaks were declined before
  and are declined still.

## 7. Drop and gate

**Drop r110:** `~/fop-renderers/r110-CR-068-7a14f252f/`, built from branch `CR-068-trial-carried-elements` at
7a14f252f, cut from `2.12-docx4j.3` at 5fb8f3c8c (r109's code and the docs since).
- **The jars:**
  - core sha256 d33c0ae5eb8456aad951116bcd5b12d3cc70d0a069d1d4b73fdf7d79a855a692;
  - util and events are r109's files, the build's equal to them entry for entry: 24f0f069... and 9198b871....
- **Against r109** only `UnequalColumnBalancer` and its inner classes differ.

**Measured on r110:**
- **CI's command:** 4340 tests, 0 failures; checkstyle 0; spotbugs 0.
- **`a621727bdf` through `Docx4J.toPDF`** (docx4j 82600725b, docx4j-76's jars): 2 pages. Its drawn characters are
  those of Apache FOP 2.12's render and of the `w:equalWidth="1"` copy's on r109; its text is the overlay's.
- **The sweep** on r110: all 1,188 renders lay out, every area tree byte-identical to the overlay's.
- **Through RenderFo**, every page count as on r109: round 8's `29af7d1392` 6, `3e4c6271d6` 2 and `b3be5bff58` 6;
  round 5's `de9e9b36cc` 28 and `dfa5245504` (its picture put back) 6; round 4's eleven documents.
- **The corpus:** r110 against r109 on the fork's 556 documents, all the same, apart from dates, IDs and the
  version. Every render exits 0 (`corpus/run110.sh`, `cmp110.py`; `out110/` for the next drop).

A pass would be:
- `a621727bdf` complete under strict;
- nothing else moves against docx4j's latest baseline on r109;
- every event count is equal.

Handed to docx4j-76 for the gate. Before the hand-off docx4j-76 had found the drop and run `a621727bdf` under strict on
it (StrictBatch, docx4j 82600725b): complete, its `w:equalWidth="1"` copy too.

**Gated PASS 2026-12-02** by docx4j-76 on drop r110, the jar hashes confirmed:
- **b604 against b603.** b604 is b603's classpath with r110's core jar in place of r109's, nothing else changed. 0
  movers, the four scoreboards and the probes byte-identical, every event count equal.
- **Under strict** (docx4j 82600725b on r110): `a621727bdf` complete, and its `w:equalWidth="1"` copy; round 9's 46
  refused documents refused as before, each with the same codes; round 8's `3e4c6271d6`, `29af7d1392` and
  `b3be5bff58` complete.
- **b604 on r110 is the fork's baseline.**

**Merged** to `2.12-docx4j.3` by fast-forward at 86466083e on 2026-12-02, on Jason's word ("merge"). The merged head's
unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set) has jars equal to r110's,
entry for entry.

## 8. Tools

`~/fop-session-tools/2026-12-02-cr089-r9/fork/` (local; the corpus document and FOs hold corpus text), README.txt
there:
- `topdf.sh` (`Docx4J.toPDF` with the balancer logged; this reproduces BA, RenderFo doesn't);
- `trace/` (the print overlay of `RestartAtLM`) and `fix/` (the fix sketch);
- `cut/gen.py` and `cut/b32.fo` (the cut-down);
- `sweep/` (`Sweep.java`, the 594 FOs, the outcomes and area trees).
