# CR-084: A page-anchored picture's holder goes with its line at a band's foot, and its band with it

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` with fop/CR-083 by fast-forward at 10feb6891 on 2026-12-13, on Jason's word here ("merge"), and joins
  `.4`; the merged head's unsigned release build has jars equal to r138's, entry for entry. GATED PASS on drop r138
  (docx4j-76's x726 and x727, §8), after r136 failed x722 (§8). Built on branch `CR-084-holder-keep-band-foot`, stacked
  on `CR-083-line-multiple` (code 1630fda30 and cd9a51a06, as the branch stands after its rebases; §8).
  - Ordered: by Jason here on 2026-12-13 ("Build both", with fop/CR-083), after docx4j-76's brief from the CR-100 bench
    and the trace of §2.
- **Serves:** a new Enterprise CR-001 §6.6 item (116, proposed, agreed with docx4j-76): a page-anchored picture's
  holder, kept with its paragraph's first line, is split from it at a band's foot that lies above the body's foot, and
  its band is armed for the wrong page. It completes item 58's rule (fop/CR-038: an anchored object's holder goes with
  what follows it) at item 55's page-foot test (fop/CR-036), and corrects item 113's page-set arming (fop/CR-081) for
  a holder that lands on a later page. docx4j's workaround is item 62's keep on the holder, which docx4j now writes for
  pictures too (`WordLayoutFixups.anchorImage`, 17.3.9-SNAPSHOT).
- **Capability:** none. docx4j writes nothing new for this.
- **Upstream:** none. The fork's own (fop/CR-024, fop/CR-036, fop/CR-081).
- **Registry:** `fop/CR-084`, done.

## 1. The failure

Bench 30aaf19677 (docx4j-76's; score −13) has three `wp:anchor` pictures, wrapSquare, positioned from the margin.
Image3, at the top left, is anchored in paragraph 23, which Word lays out at the top of page 2. Page 1 matches Word
line for line: 38 lines, the last at y 744.7 to 759.1, the body's foot at 771.05.

On r134, with docx4j's keep on image3's holder, paragraph 23's line goes to page 2. But the holder stays at page 1's
foot, so image3 is drawn at page 1's top, over image1, and page 2's text runs full width.

The trigger is image2's band: its foot, 449.45 + 320.15 = 769.6, lies between the page's last line and the body's foot.
- Shortened by 20pt (foot 749.6), the keep alone moves image3 to page 2.
- A forced page break before paragraph 23 gives image3 on page 2, with its text at x 323.85 (Word 323.8).

## 2. The trace

Two faults, both the fork's. FOs and harness are in `~/fop-session-tools/2026-12-13-bench/` (bench documents, not
redistributable).

**(1) The edge falls after the holder.** At a band's foot the end edge is taken at the first legal break after which
the content lies below the foot, or before a box that would cross the page's foot (`nextBoxCrossesPageFoot`,
fop/CR-036). The latter stopped at the first box after the break: before the holder, that is the holder's zero-height
box, which crosses nothing. After the holder comes docx4j's keep, an infinite penalty of class page and column. The
breaker offers it as a legal break, and the line after it crosses the page's foot. So the edge was taken there:
- page 1 got the holder and the block it opens (the area tree shows paragraph 23's block on page 1 holding only the
  holder);
- the list read again after the edge began with the line, which no page could hold where it started;
- `recoverFromTooLong` sent it to page 2 behind an empty part.

`nextBoxHasContent` has read past such a holder since fop/CR-038 ("it goes with what follows"). The page-foot test
never did.

**(2) The band is armed for page 1.** With (1) fixed, the holder goes to page 2 with its line, and image3 is drawn
there, but page 2's text still runs full width over it (x 70.8 where Word's is 323.8).
- `scanObstaclesOfFirstPage` (fop/CR-079, fop/CR-081) arms the obstacles of every box within the list's first page.
  It reads the holder where it lies before the page's bands narrow the lines above it, so image3's band was armed for
  page 1, its row added to page 1's set, and the obstacle marked started.
- When the holder was met again on page 2, `firstHeldBy` passed it by as started, and nothing armed its band there.

The same happens without (1): where the keep alone moves the holder to page 2 (image2 shortened), page 2's lines ran
full width as well. On the bench, image3's band on page 1 lay behind image1's, so page 1 showed nothing of it.

## 3. The fix

**(1)** `nextBoxCrossesPageFoot` reads past an empty block-container's box (`isEmptyContainerBox`, CR-038's test), and
the glue after it, to the first box with content. The edge is then the break before the holder, which goes with its
line into the list read again, and to page 2.

**(2)** An obstacle records the number of the page it was taken up for (`Obstacle.setArmedPage`, from the page viewport
the band was measured against). When a page-relative obstacle's holder is met again where every active node of the
reading begins on a later page (`earliestActivePage`), its row is taken off the page's set (`PageBreaker`'s, and the
breaker's armed list) and it is taken up again there (`takeUpOnLaterPage`, then the usual arming). A holder met on the
page it was taken up for is left alone: an active node still on that page means the holder may land there.

The bench FO then gives page 2 as Word's: image3 on page 2, the text beside it at x 323.9 (Word 323.8).

## 4. Tests

`HolderKeepBandFootTestCase` (layoutmgr), both modes. The page is A4 with Courier 10pt on 12pt lines, one line a
paragraph, so 58 lines to the page. It has three page-anchored pictures 200pt wide at the column's start, square both
sides, so lines beside them are 242.3pt wide:
- **The bench's shape:** the second band's foot is at 697pt, between the 58th line's foot (696pt) and the body's
  (697.9pt). The third picture's holder is kept with the 59th paragraph. Now the picture is on page 2 and the
  paragraph beside it. Before (1), the picture was on page 1; before (2), the line ran full width.
- **The second band's foot above the last line:** the keep alone moves the holder. Before (2), the line ran full
  width.
- **A holder on the page it was taken up for:** it stays there, its band with it.

Two of the three fail without the change.

## 5. Measurements

The bench's FO variants through RenderFo, on r135 with the change as an overlay:
- a1 and c1, which carry the keep: image3 on page 2, the text beside it.
- b1, which has a forced break: unchanged.
- a0 and c0, without the keep: unchanged. There an ordinary break after the holder is legal, and docx4j's keep is what
  says otherwise.

## 6. Not addressed

- **A band armed for the wrong page still narrows that page's lines.** On the bench, page 1's lines beside image1 are
  at x 323.9, image3's edge (243.9 + 9.1 from 70.85), where Word's are at 323.2, image1's (248.75 + 9.25 from 65.3):
  0.6pt narrower. By the time the holder is met on page 2, page 1's lines are laid. r134 is the same. Getting it
  right needs the page's scan to know where its holders land, which it can't before the lines are broken.
- **docx4j-76's possible second case, 1aa7a03758:** a full-page behindDoc wrapNone picture, drawn on page 1 where
  Word's is on page 3. Not checked. A wrapNone picture has no band, so this change's mechanism doesn't reach it.

## 7. Drop and gate

**The code:** 547217eab. **CI's command:** 4449 tests, 0 failures; checkstyle 0; spotbugs 0.

**The drop:** r136, `~/fop-renderers/r136-CR-084-547217eab/` (r7910 `~/cp/r136/`). It carries CR-083 too; the three jars
are CI's. Core sha256 6948a82d70c994b7274602f1686e023feb345ff07c160003f35f6b3f88e0cc03.

**The corpus** (fs9 on r7910, 19:01 to 19:17 UTC on 2026-12-12, mutool 1.23.10), r136 against r135: 554 of 556 the
same; 5361 and 11875 differ only in their time digits. fs9's FOs (docx4j d63e58438) put no keep on a picture's holder,
and no page-anchored picture in them lands on a later page than its page's scan expects.

**The gate:** docx4j-76's, with 30aaf19677 among x660's documents (fop/CR-081's). To follow.

## 8. Gate x722 on r136, and the correction

**x722 and x723** (docx4j-76, r7910; fs70 with the holder's keep and `docx4j:line-multiple`, on r136 against r134;
comment balloons off and on, identical results): NOT a pass.
- **Gains:** ndb 30aaf19677 0.7887 to 1.0000, 3 pages as Word's (it had 2); af540c50e4 0.6040 to 0.6238; 2319b00645
  +0.0024.
- **Losses:** ndb e1047ee31c went from 6 pages, Word's, to 16. This was this change's part (2) alone: part (1) alone
  gives 6. The other losses were fop/CR-083's (its §6).

e1047ee31c has five full-width boxes 130.55pt down their pages, each a band that clears the column. Each was taken up
again on the next page when its holder was met there. Its own clearance then pushed the holder on to the following page,
and the next: pages 4 to 10. A band that clears the column pushes its own holder, which fop/CR-024 §11.5's deferral
deals with.

**The correction (cd9a51a06 as the branch stands; f029364b7 when r137 was built):**
- an obstacle whose band clears the column records no page to be taken up again from;
- an obstacle taken up again on a later page isn't taken up again a second time (`Obstacle.setTakenUpOnLaterPage`).

Results:
- e1047ee31c is back at 6 pages, line for line as on r134;
- the bench variants a1 and c1 are as at r136 (image3 on page 2, the text beside it at 323.9);
- `HolderKeepBandFootTestCase` passes.

**r137** (CR-083 and CR-084 corrected, head f029364b7; `~/fop-renderers/r137-CR-084-f029364b7/`, r7910 `~/cp/r137/`, core
sha256 a75f66caf15b11d5414bdebfbf535687ee85cb08ebabd4bdffae144ca88efc19): CI's command 4451 tests, 0 failures;
checkstyle 0; spotbugs 0. The corpus (fs9 on r7910, 19:55 to 20:45 UTC, mutool 1.23.10) against r136: 554 of 556 the
same; 5361 and 11875 differ only in their time digits. docx4j-76's re-gate: to follow.

The branch was rebased twice onto CR-083's corrections, so its commits were rewritten. The code first built as
547217eab (r136) is 1630fda30 as the branch stands, and the correction built as f029364b7 (r137) is cd9a51a06; r138 was
built from cd9a51a06. The drops keep the names they were built under.

**Gate x724 on r137** (fs71): nearly clean for this change.
- 30aaf19677 0.7887 to 1.0000, at Word's 3 pages.
- e1047ee31c back as on r134.
- One mover to explain: ndb af540c50e4, 2 pages to 3, its score 0.6040 to 0.6238.
  - Its page-anchored floating table, square at 312.8 on page 2, had its band armed for page 1 by the page's scan. On
    r134, page 2's lines ran under the table ("Cases reported" at 369, "Statistics" at 448, the table drawn from 312.8
    to about 650).
  - With this change the band is armed on page 2, and those lines go below it.
  - The page runs over because of older drift: our page 2 opens with about 8 lines Word has on page 1. And Word sets the
    footnote lines beside the table in its 52.8pt room, words broken, where Word mode sends them below.
  - Explained, not this change's fault.

**r138** (CR-083's blank-line correction, its §7; this change as in r137; head cd9a51a06;
`~/fop-renderers/r138-CR-084-cd9a51a06/`, r7910 `~/cp/r138/`, core sha256
457fd3182f336ee312057b84f4fa51f5fe88f81d6c535f0aee3aeed4dfbe9980):
- CI's command 4452 tests, 0 failures; checkstyle 0; spotbugs 0.
- The corpus (fs9 on r7910, 21:04 to 21:43 UTC, mutool 1.23.10) against r137: 554 of 556 the same; 5361 and 11875 time
  digits only.
- docx4j-76's re-gate: below.

**Gate x726 and x727 on r138** (fs71 on r138 against x720 and x721): PASS.
- Events, exceptions and probes as before.
- 30aaf19677 at 1.0000 and Word's 3 pages; af540c50e4 at 3 pages, as explained above.
- e1047ee31c as on r134.
- **x726 and x727 on r138 are the branch's baselines.**
