# CR-061: the footnote state a page breaker's restart takes back is the restart's own

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at f79271f78 on 2026-11-29, with `fop/CR-060` and `fop/CR-062`,
  on Jason's word ("merge"), after docx4j-76's gate on drop r107 (b591 against b589, 0 movers, every event count
  equal; `fop/CR-062` §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-061-footnotes-after-restart`, stacked on
  `CR-060-list-start-edge-replay` (code bfeaa59f6).
  - Ordered: by Jason here on 2026-11-29, on docx4j CR-089 round 4's hand-off from docx4j-76 ("Fork's 7, then Apache
    AD"). This CR is round 4's AD, all seven documents: three the fork loses alone, four Apache FOP 2.12 loses too.
- **Serves:** docx4j CR-089 round 4's class AD: `Docx4J.toPDF` lost corpus documents `16055aa6ed…`, `8c7677155f…`,
  `a9dd354eb1…`, `dc32574a6f…`, `252e09d9f1…`, `aa16e131b0…` and `b1356d9c76…` with an `IndexOutOfBoundsException` in
  `PageBreakingAlgorithm.getFootnoteList`, `getFootnoteSplit` or, for `b1356d9c76…`, `updateData2`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** Apache's, both parts. JIRA drafted (`docs/upstream/footnotes-after-restart.txt`), not filed; branch
  `FOP-footnotes-after-restart` in `../fop-upstream-wt` (741d6e3e9, on `main` 8c1244295), local. Jason's.
- **Registry:** `fop/CR-061`, done.

## 1. The failures

On drop r106, through docx4j's own FOP path (RenderFo, docx4j-76's FOs):

```
IndexOutOfBoundsException: Index 16 out of bounds for length 16
  at PageBreakingAlgorithm.getFootnoteList(PageBreakingAlgorithm.java:2943)
  at PageBreakingAlgorithm.getFootnoteSplit(PageBreakingAlgorithm.java:2543)      (8c7677155f: at 2530)
  at PageBreakingAlgorithm.computeDifference(PageBreakingAlgorithm.java:2328)
IndexOutOfBoundsException: Index 0 out of bounds for length 0                       (b1356d9c76)
  at PageBreakingAlgorithm.getFootnoteList(PageBreakingAlgorithm.java:2943)
  at PageBreakingAlgorithm.updateData2(PageBreakingAlgorithm.java:2894)
  … at PageBreakingAlgorithm.handleFloat(PageBreakingAlgorithm.java:3144)
```

With the FOs' `docx4j:` attributes stripped (Apache's strict validation refuses them), measured here:
- **On Apache FOP 2.12 and on Apache `main` 8c1244295:** `a9dd354eb1…` and `dc32574a6f…` fail the same way.
  `252e09d9f1…` and `aa16e131b0…` fail on Enterprise §6.6 item 82's NPE first, which `fop/CR-054` fixed. The other
  three lay out.
- **On r106:** `16055aa6ed…` and `8c7677155f…` lay out (their overflow comes from the fork's paths for docx4j's
  attributes); the other five fail as above.

## 2. The causes

Traced with print statements in overlays on r106 (not in the tree): at each restart, the total footnote length the
restart takes back against the lengths of the note lists it keeps.

- **The empty page's node (six documents).** Where no page can hold the content, here paragraphs kept together and
  with the next, the algorithm inserts an empty page: a node at the previous node's position
  (`BreakingAlgorithm.recoverFromTooLong`, or `PageBreakingAlgorithm`'s override in a keep context, both Apache's).
  `PageBreakingAlgorithm.createNode` gives every node the algorithm's current footnote state, which for this node
  holds the notes cited after its position, met since. A restart from it (`restartFrom`) removes the note lists met
  after its position and takes the node's total back: the total keeps the removed notes' length, and the notes read
  again are added a second time. In `16055aa6ed…` the first restart kept no list and a total of 91992 mpt; the next
  nodes inherit the excess (in `8c7677155f…` 10327 mpt at every restart after the first). Where every list is placed
  the breaker still finds a length to place, and `getFootnoteSplit`, called only when not every note fits, advances
  past the last list.
- **An empty list (b1356d9c76).** A restart that removed every note list leaves `footnotesList` empty, not null
  (`resetFootnotes`). `updateData2` checks it only for null and reads list 0 of none. Apache's guard; only the fork's
  obstacles (`fox:wrap`, hook `obstacles-in-the-line`) reach it here, and Apache FOP 2.12 lays the stripped FO out.

## 3. The fix

- **The empty page's node takes its previous node's footnote state** (`withPreviousFootnotes`, in both
  `recoverFromTooLong` paths): the footnotes cited and placed up to the position both share, the empty page holding
  none.
- **`updateData2` checks the list index against the list's size**, an empty list meaning no list to advance past.

## 4. Tests

Layout tests, each a document's FO cut down by machine to what the fault needs, its text replaced by neutral letters:
- `footnote_restart-after-overflow.xml` (`dc32574a6f…`'s; Apache's shape, upstream-bound): a chain of paragraphs kept
  together and with the next, two footnotes, a first page shorter than the rest. Two pages, a note on each. On
  r106's code, Apache FOP 2.12 and `main`: the exception.
- `footnote_obstacle-restart.xml` (`b1356d9c76…`'s; the fork's, with a page-anchored `fox:wrap` obstacle after a
  footnote): two pages, the note on the second. On r106's code: "Index 0 out of bounds for length 0".

## 5. Measurements

Measured on drop r107 (§7).

## 6. Not addressed

- **Other nodes made at an earlier position with the current state.** The fork's edge nodes (`takePageTopEdge`, the
  float edge in `activateNode`) are made so too. No restart from one was seen to leave a mismatch in the seven
  documents, and none is known; unmeasured.

## 7. Drop and gate

See `fop/CR-062` §7: one drop, r107, carries `fop/CR-060` to `fop/CR-062`. Gated PASS 2026-11-29 by docx4j-76 (b591 on r107 against
b589, 0 movers, every event count equal; round 4's eleven documents complete under strict); merged at f79271f78.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-r4/fork/` (local; the FOs hold corpus text), README.txt there: `ad-src/` (the
overlay tracing each restart's totals and each node's maker), `syn/` (`cli.sh` for Apache FOP 2.12, `main` and r106;
the reducers; `ad-small.fo` and `b1-small.fo`, the cut-down FOs).
