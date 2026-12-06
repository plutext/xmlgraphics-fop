# CR-066: Word mode's soft-return merge indexes are cleared at the start of each breaking pass

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at fd9e74812 on 2026-12-01, with `fop/CR-065` and
  `fop/CR-067`, on Jason's word ("merge"), after docx4j-76's gate on drop r109 (b601 against b600, 0 movers, every
  event count equal; `fop/CR-067` §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-066-soft-return-merge-maps`, stacked on
  `CR-065-balancing-trial-grid-units` (code 2f7e0c3f6).
  - Ordered: by Jason here on 2026-12-01 ("build the fixes; you pick the order"), after docx4j-76's hand-off of
    docx4j CR-089 round 8 for a reading. Built second: it joins two lines without a message, in released `.2`.
- **Serves:** Enterprise CR-001 §6.6 item 98, docx4j CR-089 round 8's class AW: `Docx4J.toPDF` lost corpus document
  `3e4c6271d6…` with an `ArrayIndexOutOfBoundsException` in `WordLineLayoutManager.afterLineBreaks`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. The fault is the fork's Word mode, from `fop/CR-024` phase B increment 3 (520a4ccd7).
- **Registry:** `fop/CR-066`, done.

## 1. The failure

On drop r108, through docx4j's own FOP path (RenderFo, docx4j-76's FO):

```
ArrayIndexOutOfBoundsException: Index 20 out of bounds for length 16
  at WordLineLayoutManager.afterLineBreaks(WordLineLayoutManager.java:4053)
  at LineLayoutManager.createLineBreaks(LineLayoutManager.java:1328)
```

docx4j 17.3.7 with `2.12-docx4j.2` fails the same way (docx4j-76). The paragraph:
- anchors two drawings wrapped on both sides;
- is a column of tab leaders and 14 soft returns, six of them pairs;
- writes each soft return as docx4j does, an `fo:block linefeed-treatment="preserve"` in an `fo:inline` (the first of
  a pair with no line height).

Measured here:
- **The stripped FO** (`docx4j:` attributes removed) fails the same way in the fork's Word mode alone. The fork's stock
  layout and Apache FOP 2.12 lay it out, 2 pages. So the fault is Word mode's.
- **A synthetic FO** (Helvetica, neutral text) fails the same way. It has a 2pt obstacle with text on both sides at a
  paragraph's top, then text, a pair of soft returns, text, a soft return, text.
- **The silent case.** One run more (a soft return and text) throws nothing. The last two lines, both full width below
  the band, are joined on one line, as if a soft return continued the one into the other: the soft return between
  them is lost (no words are lost). How many documents show it is unmeasured.

## 2. The cause

The fork's own, from `fop/CR-024` phase B increment 3 (520a4ccd7, 2026-11-11), in released `.2`. Traced with print
statements in an overlay on r108, not in the tree.

1. **The indexes.** In a band laid in segments, Word mode carries the text after a soft return on in the next segment
   of the same visual line. It records, by the sequences' indexes in the paragraph's list, which sequence continues
   which (`continuesFrom`) and the segment each sequence's last line lies in (`sequenceEndSegment`).
   `afterLineBreaks` then merges each such pair's lines.
2. **The clearing.** Both were cleared where sequence 0 was broken.
3. **The restart.** In the document, the paragraph's second pass recorded that sequence 22 continues 20, of 23. The
   band's edge (`PageBreaker.handleFloatLayout`) then restarted the paragraph from its foot. That cut the first 7
   sequences from the list.
4. **The stale read.** The 16 left begin with a soft return's block sequence, which is never broken, so no sequence 0
   was broken and the indexes stayed. `afterLineBreaks` read `lineLayoutsList[20]` of 16.
   - Where the stale indexes fall within the shorter list, it merged two lines no soft return joins: the silent case.
   - Where they name a block sequence, the same read throws an `IndexOutOfBoundsException` ("0 of 0") instead.

## 3. The fix

**The indexes are the pass's own, cleared at its start.** `LineLayoutManager` gains the seam `beforeLineBreaks`,
called where `createLineBreaks` begins a pass. `WordLineLayoutManager` clears both maps there and no longer at
sequence 0. Nothing reads them outside the pass.

## 4. Tests

`SoftReturnMergeRestartTestCase`, Word mode. A 2pt obstacle with text on both sides at a paragraph's top, then runs
and soft returns in docx4j's form:
- **the indexes past the list.** Text, a pair of soft returns, text, a soft return, text. Without the fix: the
  `ArrayIndexOutOfBoundsException`.
- **the indexes within the list.** One run more. Expected: each run on its own line. Without the fix: the last two on
  one line.

## 5. Measurements

- **Before the tests, as an overlay on r108** (a fork of this session; both maps cleared at the end of
  `afterLineBreaks`, the same rule from the other end):
  - every synthetic shape lays out, the silent one as two lines;
  - the stripped FO in Word mode alone 2 pages;
  - the document through RenderFo 2 pages (Word's 1; that difference is unread).
- **The drop:** `fop/CR-067` §7.

## 6. Not addressed

- **The document's page count.** It converts in 2 pages where Word's has 1; whether that is this paragraph's band or
  something else on the page is unread.

## 7. Drop and gate

See `fop/CR-067` §7: one drop, r109, carries `fop/CR-065` to `fop/CR-067`. Gated PASS 2026-12-01 by docx4j-76 (b601 on
r109 against b600, 0 movers, every event count equal; the three documents complete under strict); merged at fd9e74812.

## 8. Tools

`~/fop-session-tools/2026-12-01-cr089-r8/fork/` (local; the FOs hold corpus text), README.txt there; `aw/` (its own
README.txt: `gen.py`, `scan.py`, the cut-down FOs, the trace overlay, the fix sketch).
