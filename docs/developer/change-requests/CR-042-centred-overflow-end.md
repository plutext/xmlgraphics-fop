# CR-042: a centred last line that overflows ends before its paragraph's closing elements

- **Status:** BUILT 2026-11-12 on branch `CR-042-centred-overflow-end`, cut from `2.12-docx4j.2` at 0f51503c1, code
  2628df45f, drop r84 (§5).
  **Gated PASS 2026-11-12 by docx4j-cc (b453 on r84 against b449, §6.1) and MERGED to `2.12-docx4j.2` by fast-forward
  at 21436e534; RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).** b453 on r84 is the fork's baseline for later gates.
- **Ordered:** 2026-11-12 by Jason in this session ("correct the 'centred preserved space' sentence in CR-024 §13.11
  now then fix it in 2.12-docx4j.2 only"), after "look into this please" on the fault CR-024 §13.11 had recorded.
- **Serves:** no Enterprise CR-001 §6.6 item. The fault fails an assertion and draws nothing wrong, so docx4j has no
  workaround for it. It does keep the shape out of unit tests, since assertions are on in docx4j's test JVMs and in
  this repository's (§6.6 item 24 is the same kind of fault). CR-024 §13.11's test of corpus 2823's cell had to be
  start-aligned for it.
- **Capability:** none. Without assertions nothing changes (§4).
- **Upstream:** the fault is Apache's (§2), but by Jason's order the fix is in the fork only (§7).

## 1. The defect

With assertions on, FOP fails an `AssertionError` in `TextLayoutManager.addAreas` (`assert (nextPos instanceof
LeafPosition)`), or in `InlineContainerLayoutManager.addAreas` (`assert inlineContainerPosition == null`), when all
three of these hold:
- `text-align="center"`, with a `text-align-last` other than `justify`;
- `white-space-treatment` `preserve` or `ignore-if-after-linefeed`;
- the paragraph's last line overflows its block.

The content can be a space, a word, or an inline-container. Stock FOP and Word mode fail alike. Corpus 2823 has the
shape: a table cell 1.3pt wide holding one preserved space, centred.

Without assertions the page is right. `TextLayoutManager` skips a null position on the line after its assertion
("Ignore elements without Positions"), and `InlineContainerLayoutManager` never reads the second position.

## 2. The trace

Reproducers and harness: `~/fop-session-tools/2026-11-12-cr042/` (§5).
- For a centred paragraph, `Paragraph.startSequence` adds a glue with no position at the start. `endSequence` adds
  another, then the forced break, with `ignoreAtEnd = 2`.
- When the last line overflows, the breaker takes the closing glue (element `size - 2`) as the line's break. That
  glue follows a box, so it is a legal break. For start, end or justified text the closing elements begin with a
  penalty, so no break falls among them but the forced one.
- `LineLayoutManager.makeInlineLineArea` strips the closing elements only from a line ending at the paragraph's last
  element (`endElementIndex == size - 1`).
- Under the default `white-space-treatment` a trailing glue is trimmed anyway, which happens to take the closing glue
  off. `preserve` and `ignore-if-after-linefeed` keep a trailing glue.
- `PositionIterator.checkNext` passes an element with no layout manager to the current child (`lm != null`). So the
  line's last child is handed the glue's null position.
- The same glue made `lastLM` null, so no child was given `LAST_AREA`.

Reproduced on Apache `main` 1301bcf74's compiled classes (`../fop-upstream-wt`, which also carries one commit of ours
in `LineLayoutManager.initialize`, unrelated). Line 217 there, 222 here. Both assertions are Apache's: the text
manager's from 2015, and the inline-container's from its manager's first version. No FOP JIRA reports it (searched
2026-11-12).

## 3. The fix

`LineLayoutManager.makeInlineLineArea`: after the trailing-glue trim, a line whose end still lies among the
paragraph's closing elements (`endElementIndex >= size - ignoreAtEnd`) ends before them, and `lastLM` is read from
its new last element. The clamp sits after the trim so that it acts only where a closing element would otherwise
still be handed to a child. Every range that was already right is unchanged.

Not changed:
- The line's alignment. `text-align-last` already comes out right for such a line, measured with `end` and `start`.
- The last-line-end-indent, which `makeInlineLineArea` subtracts only from a line ending at the forced break. An
  overflowing centred last line broken at the closing glue doesn't get it under the default `white-space-treatment`
  either. That is Apache's behaviour and a separate question.

Seen, not this change's: Word mode's greedy breaker lays the lone forced break after such a line as a second, empty
line area of zero height. That happens before the fix as after it, and the area trees are identical.

## 4. Tests

`CentredLineOverflowTestCase`, six tests, each shape in FOP's own mode and in Word mode:
- assertions are on in the layout managers (the tests show nothing otherwise);
- a preserved space wider than its block (2823's shape);
- a preserved word wider than its block;
- a word under `ignore-if-after-linefeed`;
- an inline-container wider than its block;
- the last of several lines overflowing.

Without the fix (the main file stashed) five of them fail: four at `TextLayoutManager.addAreas:222`, one at
`InlineContainerLayoutManager.addAreas:243`. With it, all six pass.

Before the build, the 24 reproducer shapes in both modes, through a scratch overlay of the fix: every one passes with
assertions on, and every area tree, assertions off, is identical to the code before the fix.

## 5. Build and drop

Code 2628df45f. CI's command: 4163 tests, 0 failures, 5 skipped; checkstyle and spotbugs clean.

Drop r84 at `~/fop-renderers/r84-CR-042-2628df45f/`, the jars that build made. Core sha256 1b09f1e6...; the events and
util jars are byte for byte r83's. Measured through RenderFo against r83, on b444's classpath with the drop's jars
swapped in, every exit code read:
- **The 50 documents and 17 probes of CR-024 §13.11, and 2823 with one space underlined:** 68 renders, 0 movers,
  every page count and every event count equal.
- **2823 with assertions on**, plain and underlined: both fail at `TextLayoutManager.addAreas:222` on r83, and
  render on r84.
- The renderer line reads `2.12-docx4j.2-SNAPSHOT` with 36 hooks.

## 6. Gate

The control only, docx4j unchanged, against b449 on r83. A pass is 0 movers and every event count equal: the fix
changes no area in any shape measured.

### 6.1 Result: PASS, b453 on r84 against b449 (docx4j-cc, 2026-11-12)

- **Jars:** b449's classpath (b431's docx4j jars) with r84's core, util and events in place of r83's. The core's
  sha256 matches; util and events are byte for byte r83's.
- **Movers:** 0. The scoreboard statuses are equal in all four corpora.
- **Events equal:** linebig 136, line 7108, clip 1551, bcov 1380, bcovi 206, region 73, body 19, glyph 63, font 8,
  other 87.
- **PDFs:** compared byte for byte with dates and file IDs masked. All are identical but 16 date-field documents,
  which print the render day. The 324 probes' PDFs are all identical.
- **Renderer line:** 36 hooks in both runs.
- **Not done:** docx4j's export-fo tests were not extended with a centred, preserved, overflowing cell (offered as a
  bonus, not a condition).

## 7. Upstream

Not sent, by Jason's order ("in 2.12-docx4j.2 only"). The fault and its fix are Apache's, so a JIRA and a pull
request against `main` would be the usual course; that is his call.
