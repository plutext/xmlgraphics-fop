# CR-060: a deferred band at a list begun mid-page, and a list-start edge's replay of a restart

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at f79271f78 on 2026-11-29, with `fop/CR-061` and `fop/CR-062`,
  on Jason's word ("merge"), after docx4j-76's gate on drop r107 (b591 against b589, 0 movers, every event count
  equal; `fop/CR-062` §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-060-list-start-edge-replay`, cut from `2.12-docx4j.3` at
  333719050 (code 5bd439abb).
  - Ordered: by Jason here on 2026-11-29, on docx4j CR-089 round 4's hand-off from docx4j-76 ("Fork's 7, then Apache
    AD"): the seven documents the fork loses first, then Apache's footnote fault. This CR is round 4's AE and T2.
- **Serves:** docx4j CR-089 round 4's classes AE and T2: `Docx4J.toPDF` lost corpus documents `4a9d695a5e…` and
  `5c18f780e3…` (AE) with an `UnsupportedOperationException` ("Don't know how to restart at position") in
  `PageBreaker.handleFloatLayout`, and `9ea3eebcc6…` (T2) with an `IndexOutOfBoundsException` ("toIndex = 70") in
  `LineLayoutManager.getNextKnuthElements`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. Both faults are the fork's: the deferral of an anchored band (`fop/CR-024` phase B) and the
  list-start edge of hook `anchored-drawing-band` (`fop/CR-050`).
- **Registry:** `fop/CR-060`, done.

## 1. The failures

On drop r106, through docx4j's own FOP path (RenderFo, docx4j-76's FOs):

```
AE  UnsupportedOperationException: Don't know how to restart at positionNonLeafPos:1130(Flow…)
      at PageBreaker.handleFloatLayout(PageBreaker.java:1624)
T2  IndexOutOfBoundsException: toIndex = 70
      at LineLayoutManager.getNextKnuthElements(LineLayoutManager.java:1112)       the restart's subList
      at WordLineLayoutManager.getNextKnuthElements(WordLineLayoutManager.java:2723)
      … at PageBreaker.handleFloatLayout(PageBreaker.java:1612)                     the list-start edge's replay
```

With the FOs' `docx4j:` attributes stripped, all three lay out on Apache FOP 2.12; on r106 `4a9d695a5e…` and
`9ea3eebcc6…` do, and `5c18f780e3…` fails another way (§6). All three fail the same way as above with the fork's Word
mode alone (no docx4j, base-14 fonts, the text replaced by neutral letters).

## 2. The causes

Traced with print statements in overlays on r106 (not in the tree):

- **AE: the page a deferred band was deferred from was taken for the page its box lands on.** Not `fop/CR-050`'s:
  the cut-down FO (§4) needs no marked drawing. A drawing anchored in its paragraph whose band would run past the
  page's foot is deferred (`fop/CR-024` phase B, after §11.5): the page
  breaks before the box that holds it, and the band is taken up on the page the box lands on, where the first active
  node whose page holds the box and its band below it is the edge (`PageBreakingAlgorithm.takeDeferredObstacle`). In
  both documents the list was a restart that began mid-page: 684.7pt down page 5 in `4a9d695a5e…`, 304.5pt down in
  `5c18f780e3…`, its holder a box near the list's start. The landing check measured the box from each node's own
  height, which for the list's start (line 0) is the list's start, not its page's top (`pageTopInList`, 684.7 and
  304.5pt above it). So the very page the band had been deferred from was taken for the landing page, its start the
  edge: an ordinary page-top edge at element 0, where `handleFloatLayout` had no break position to restart at.
- **T2: the list-start edge's replay cut a paragraph twice.** Where a marked drawing's band (`docx4j:anchored-band=
  "word"`) meets the first line of a page that begins an element list, there is no break to take as the edge, so the
  page breaker reads the list again from where it began (`PageBreaker.handleFloatLayout`, `hasListStartEdge`;
  `fop/CR-050` §11 item 4). In `9ea3eebcc6…` the list had itself begun with a
  restart inside a paragraph, at `LeafPos:69`. A restart cuts the line manager's paragraph to the elements after its
  position (`paragraph.subList(0, index + 1).clear()`) and nothing puts them back. The list-start edge reads the list
  again from the same position (`ListOrigin.getPosition()`, the same object), so the line manager, restarted a second
  time at index 69, cut the 40 elements the first restart had left: the cut ran past the end. Where the paragraph is
  long enough the second cut does not throw, and as many elements again are lost without a message. Word mode's
  emergency break has nothing to do with it, though the symptom is T's (`fop/CR-059`).

## 3. The fix

- **The deferred band's landing page** (`takeDeferredObstacle`): the box is measured from the node's page's top,
  `pageTopInList`, as the arming does. For every node but the list's start that is the node's height, as before. At
  a list begun mid-page the list's start is no longer taken for the landing page; the deferral goes on as designed,
  the pages that cannot hold the box deactivated as too long and the box read again. A first version took the list's
  start as `fop/CR-050`'s list-start edge instead (the list read again with the band known): both documents converted
  too, but the band was taken up on the page it had been deferred from, and in `5c18f780e3…` the lines beside it lay
  64pt lower on its last page, toward the foot.
- **The replay** (`LineLayoutManager.getNextKnuthElements` with a restart position): a line manager keeps its
  paragraphs and their elements as they were before its last restart. Restarted again at the very same position, it
  puts them back first, then cuts as before. A restart at any other position keeps the state as it was.

## 4. Tests

- `ListStartEdgeTestCase`, both modes. A page-sequence whose first page's body is 264pt wide and five lines tall,
  the rest 364pt wide, so that a paragraph running onto the second page is read again there by a restart inside it.
  The next paragraph holds a marked drawing above it, clamped to the flow's top, whose band meets the second page's
  first line:
  - one line of the paragraph on the second page: on r106's code the second cut runs past the paragraph's end
    (`toIndex = 142`);
  - six lines on the second page: on r106's code the layout finishes, and w045 to w089, 45 of the paragraph's 110
    words, are missing without a message.
- `DeferredBandMidPageTestCase`, Word mode against FOP's own layout. The FO (`deferred-band-mid-page.fo`, a test
  resource) is `4a9d695a5e…`'s, cut down by machine to the 14 KB the fault needs, its text replaced by neutral
  letters. The deferred band needs no `docx4j:` attribute: a page-anchored drawing near the foot takes its start edge
  between the two drawings' holders in one paragraph, and the second drawing, anchored in that paragraph, is
  deferred in the list read again from there. On r106's code Word mode throws the documents' exception; with the fix
  it draws the same text as FOP's own layout, which lays this FO out on r106 too.

## 5. Measurements

Through docx4j's own FOP path (RenderFo, docx4j-76's FOs), the changed classes ahead of r106:
- `4a9d695a5e…` and `5c18f780e3…` convert, 5 pages each, every page's words those of Apache FOP 2.12's render of the
  stripped FO. The first version of the fix (§3) gave the same pages; in `5c18f780e3…` nine lines of the last page lay
  64pt lower under it.
- `9ea3eebcc6…` converts, 81 pages: the words of r106's render of the stripped FO, each once, in another order where
  text runs around the drawing.

Measured on the drop with `fop/CR-061` and `fop/CR-062`: see `fop/CR-062` §7.

## 6. Not addressed

- **An unmarked band's edge at a forced break with no position.** `5c18f780e3…`'s FO with its `docx4j:` attributes
  stripped fails on r106 in `handleFloatLayout` too, at a forced break whose position is null (an edge from
  `createForcedNodes`). docx4j writes no such FO, and Apache FOP 2.12 lays the stripped FO out; unmeasured further.
- **Other managers' state at a replayed restart.** Only the line manager is known to cut its content at a restart.
  The documents' layouts read again whole (§5).

## 7. Drop and gate

See `fop/CR-062` §7: one drop, r107, carries `fop/CR-060` to `fop/CR-062`. Gated PASS 2026-11-29 by docx4j-76 (b591 on r107 against
b589, 0 movers, every event count equal; round 4's eleven documents complete under strict); merged at f79271f78.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-r4/fork/` (local; the FOs hold corpus text), README.txt there:
- `render.sh`: RenderFo with an overlay first on round 4's r106 classpath (`CPF` for Apache FOP 2.12's);
- `strip.py`, `fo-strip/`: the FOs without their `docx4j:` attributes;
- `syn/`: `neutral.py` (the text replaced), `wf.sh` (the fork's Word mode alone), `reduce2.py` (the reducer);
- `trace-src/`, `ae-src/`: the overlays with the print statements of §2.
