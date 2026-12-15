# CR-080: A clearing block beside obstacles' bands, and the list after an obstacle's top measured from the content

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 0f2b98d82 on 2026-12-09, on Jason's word ("Merge CR-080"), after docx4j-76's gate
  on drop r127 (x650, §7). Built on branch `CR-080-clear-beside-band`, cut from `2.12-docx4j.4` at 793005924 (code
  5a83f7db0, change 2 revised at 6dd7a735d).
  - Ordered: by Jason here on 2026-12-09 ("Build the clear fix as fop/CR-080"), after Word's round gold-w17.
- **Serves:** Enterprise CR-001 §6.6 item 112: `clear` beside an obstacle's band not honoured where the clearing block
  opens the list read beside the band, or names the end side.
- **Capability:** none. docx4j writes `clear` on the block after a `w:br w:clear` break (its `WordLayoutFixups
  .clearBreaks`, uncommitted there), which every release since `2.11-docx4j.6` reads in a list (fop/CR-022).
- **Upstream:** none; the fork's own (fop/CR-024 §11.8, fop/CR-022).
- **Registry:** `fop/CR-080`, done.

## 1. The failure

Two faults, both in every 2.12 release:
1. **A clearing block that opens a list.** fop/CR-022 tests `clear` in a band's end-edge search,
   `PageBreakingAlgorithm.clearsFloatAtNextBox`: at a break between two boxes of a list, the next box starting a
   block whose clear names a side the band narrows. Where a band's event, another obstacle's top, takes its edge right
   before the clearing block, the list read again beside the bands begins with that block, and no break precedes it:
   the clear is never seen, and the block is laid beside the bands (gold-w17's K4; ndb a4a4ad540d, docx4j writing its
   `w:br w:clear="all"`).
   - The same path misses `clear="end"` beside two pictures (K3).
   - K1 (the clearing block right after the pictures' paragraph's text) and K5 (a paragraph holding only the break)
     were honoured, K5 only in part (2 below).
2. **The list after an obstacle's top measured from the top.** In `deactivateNode`, an end edge taken for an
   obstacle's top recorded `Math.min(floatHeight, edge)`: the top where the line after the edge crosses it, as §11.8
   meant. Where a paragraph's space-after carries the next line wholly below the top, the content lies below the top,
   and the list read next beside both bands was measured from the top: every height in it lay that far above its
   lines, and the band's foot was reached that far late.
   - gold-w17's K5: 13pt. Its in-list clear cleared to the left picture's foot as measured, 13pt above the content's,
     and so laid the clearing block beside the right picture by chance near Word's place.
   - Without clear: a paragraph after such an anchor keeps its narrowed lines that much past a band's foot.
   - Reached after a forced page break (gold-w17's K2 to K5), where the second picture's top is an event of the page's
     set met in the first's band; on a list's first page both are armed before the walk and their tops taken as start
     edges at the content's height (K1).

## 2. Word

Word's round gold-w17 (docx4j-76, Word 20440, 2026-12-09, probe `br-clear`): two pictures `wrapSquare bothSides` in
one paragraph, the right one's foot at 146.6, the left one's at 132.0:
- **K1** (`w:clear="all"` at a paragraph's end): "Call for Applications" at 172.7, below both.
- **K2** (`"left"`): 111.3, nothing cleared: Word does not clear for left. docx4j writes no clear for it.
- **K3** (`"right"`): 172.7, below both (the right is the lower).
- **K4** (`"all"` mid-paragraph): "Before the break" at 72.3 beside the right picture only; "after the break" at
  146.9, the band's foot; Call at 170.6.
- **K5** (a paragraph holding only the break): Call at 172.7.

## 3. The fix

- **`PageBreaker.continueBesideObstacles`:** where the first block after the edge has a clear naming a side a band
  there narrows (`clearsSideOf`: both, or start or end with an intrusion on that side), the band clears the column
  for it, every consecutive band on a side it names with it, as §11.20 clears for a first box wider than the room.
  `PageBreakingAlgorithm.firstBlockAfterEdgeClear` reads the block as `clearsFloatAtNextBox` reads one inside a list:
  the first in the first box's position chain with a clear, absent from the chain of the box before the edge.
- **`PageBreaker`, an end edge's handling:** at an obstacle's top (`nextEventIsTop`), the next list starts at the
  flow's height where the flow lies below the top, not at the top. Where the line after the edge crosses the top, the
  flow lies above it and nothing changes.
  - r126 (§7) took the edge's own height instead, in `deactivateNode`. That height holds the glue after the break,
    which the flow keeps where it is a paragraph's space-after (K5: the flow 25.4pt, the edge 25.4) and drops where it
    is the space between two blocks (ndb 559dcf675c: the flow 73.6pt, the edge 79.6, the top 73.9). On 559dcf675c
    r126 measured the list beside an icon 6pt ahead of its content, and page 1's last bullet went to page 2, where
    r125 and Word keep it (gate x649).

## 4. Tests

`ClearBesideBandTestCase` (Word mode; A4, Courier 10pt on 12pt lines, the anchor opening page 2 after a forced page
break): the right picture's band to 120pt, the left one's from 6pt (inside the anchor's line) to 67pt.
- `aClearingBlockOpeningTheListBesideTwoBands` (K4's shape): the clearing block's first line at 120pt, twelve words
  (was 12pt in the gap, seven);
- `aBlockClearingTheEndSide` (K3): the same;
- `aBlockClearingTheStartSide`: at the left one's foot, 67pt, ten words beside the right one;
- `aClearingBlockAfterABlockBesideTwoBands` (K5): at 120pt (was 83pt beside the right one);
- `theListAfterAnObstaclesTopMeasuredFromTheContent` (no clear): ten words from 70pt to the right one's foot, twelve
  from 130pt (were seven to 82pt, ten to 130pt).

All five fail without the fix. With the clear rule alone the four clear cases are cleared 6 to 16pt low; with the
height alone only the last passes. The text is in runs naming their document font, as docx4j writes them: see §6.

## 5. Measurements

- **gold-w17's probe and a4a4ad540d** through docx4j's FO (fs17, docx4j writing the clear breaks), r125 against this
  change's classes as an overlay (`~/fop-session-tools/2026-12-09-square-pair/cr080h/fix`); y of "Call for
  Applications" (Word / r125 / CR-080):
  - K1 172.7 / 173.4 / 173.4; K3 172.7 / 112.0 / 173.4; K5 172.7 / 171.8 / 173.4;
  - K4: "after the break" 146.9 / 87.8 / 149.2, Call 170.6 / 112.0 / 173.4;
  - K2 111.3 / 112.0 / 158.8: this FO still carries `clear="start"` for left, which docx4j no longer writes;
  - a4a4ad540d: Call 170.7 / 108.0 / 172.5; its heading 194.2 / 131.5 / 196.0.

On r126 (§7; its change 2 since revised, §3):
- **CI's command:** 4397 tests, 0 failures; checkstyle 0; spotbugs 0.
- **The corpus, r126 against r125 on r7910** (fs9, docx4j d63e58438, which writes no clear breaks): every render
  exits 0; 554 of 556 the same, 5361 and 11875 in their time fields. Neither change is reached by those FOs: the clear
  breaks come with docx4j's fs17, and no document there has a band's top after a forced page break with the content
  carried past it.

- **docx4j-76's gate x649** (fs17 on r126 against x648): the corpora and probes unchanged, events equal; ndb
  a4a4ad540d +1 in both forms, every line Word's; 30aaf19677 +1 (a line below an obstacle full width, as Word's);
  559dcf675c −2 (§3, r126's change 2). gold-w17 on r7910: K1, K3, K5 at 170.3 (Word 172.7, docx4j's offset as r125's
  K1); K4 "after the break" 146.9 (146.9), Call 170.3 (170.6); a4a4ad540d's Call 170.7 and heading 194.2, Word's.
  K2 with fs18 (no clear for left) is docx4j's own loss, pre-existing.
- **The revision** (`cr080h/fix2`, an overlay on r125): 559dcf675c identical to r125 line for line; 30aaf19677 as
  r126; gold-w17 and a4a4ad540d as r126; `ClearBesideBandTestCase` 5 of 5.

## 6. Not addressed

- **K4's 2.3pt:** the line after a clear at a 1.15-spaced paragraph lies 2.3pt below Word's (K1's 0.7pt is r125's
  own). Unread.
- **A run naming no document font, read again after an edge:** Word mode's run pitch, `h * wordLineBox / (lead +
  follow)`, is taken from a height already scaled, and grows by the same ratio at each restart (12pt lines to 18.3pt
  and 28pt with Courier's 7.86pt in a 12pt box). docx4j names the font on every run (`docx4j:font`), which takes the
  line box itself, so its FOs do not reach it; found writing this CR's test, not traced, in every 2.12 release.

## 7. Drop and gate

**Drop r126:** `~/fop-renderers/r126-CR-080-5a83f7db0/`, built from branch `CR-080-clear-beside-band` at 5a83f7db0
by CI's command; on r7910 at `~/cp/r126/`, its classpath `~/fork/fs9/cp-fs9-r126.txt`; core sha256
5dd30a2406789e1b3934fe1c7612560c73c3292e589536e7cd74ca226ccf2d27; util and events r119's files.
- **On r7910:** `~/fork/fs9/r126/`, `cmp-r125-r126.txt`. gold-w17's and a4a4ad540d's renders here:
  `~/fop-session-tools/2026-12-09-square-pair/clear/` (`*-tree.pdf`).

A pass would be, against x648 (fs17 on r125):
- gold-w17's K1, K3, K4 and K5 and a4a4ad540d's heading below the pictures at §5's places;
- the documents whose clear breaks fs17 writes (real 4621 and 2009, real2 and real-c2 6541, real3 3411, 2331 and
  11257, ndb a4a4ad540d and af540c50e4) read against Word where they move; every other document and probe unchanged;
  events equal.

Handed to docx4j-76 for the gate against x648: x649 (§5), one mover against, 559dcf675c, from change 2 as r126 had it.

**Drop r127:** `~/fop-renderers/r127-CR-080-6dd7a735d/`, built from the branch at 6dd7a735d (change 2 revised, §3) by
CI's command (4397 tests, 0 failures; checkstyle 0; spotbugs 0); on r7910 at `~/cp/r127/`, its classpath
`~/fork/fs9/cp-fs9-r127.txt`; core sha256 e97901667e42cd51fc0c51a12cfd2330c8b43c52d4d139ffb495f7177f954616; util and
events r119's files. A pass is r126's, with 559dcf675c as on x648.
- **The corpus, r127 against r125 on r7910** (fs9): every render exits 0; 554 of 556 the same, 5361 and 11875 in
  their time fields (`cmp-r125-r127.txt`).

Handed to docx4j-76 for the gate against x648.

**GATED PASS 2026-12-09** by docx4j-76 on r7910: x650 (fs17, docx4j writing the clear breaks, on r127) against x648
(the same on r125), long documents included.
- **The four corpora and the probes:** unchanged; events equal to x648's.
- **The ndb cut:** +3, nothing down: a4a4ad540d +1 in both forms, every line Word's; 30aaf19677 +1. 559dcf675c at
  x648's layout (x649's −2 undone).
- **gold-w17 on r127** (fs18, docx4j writing no clear for left): K1, K3 and K5's Call at 170.3 (Word 172.7, the 2.4pt
  r125 has at K1); K4's "after the break" at 146.9, Word's, its Call 170.3 (170.6). K2 at 95.7 (111.3) is docx4j's own
  loss at a break opening a paragraph's flow.
- **x650 on r127 is the fork's baseline** for this branch. The merge is Jason's.

**Merged** to `2.12-docx4j.4` by fast-forward at 0f2b98d82 on 2026-12-09, on Jason's word ("Merge CR-080"). The merged
head's unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`) has jars equal to r127's, entry
for entry.
