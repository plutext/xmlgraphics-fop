# CR-044: a list label on its paragraph's first baseline

- **Status:** BUILT 2026-11-14 on branch `CR-044-label-on-first-baseline`, cut from `2.12-docx4j.2` at b714a973d: code
  3bd86a494, drop r87 (§4). **Gated PASS** by docx4j-cc (b493 on r87 against b492, §5) and **MERGED to `2.12-docx4j.2`
  by fast-forward at 182624cb0** on Jason's word ("Merge now"); RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). b493 on r87 is the fork's baseline.
- **Ordered:** 2026-11-14 by Jason in this session ("fix it"), after the measurement he asked for ("measure that gap
  please", `fop/CR-043` §11.1).
- **Serves:** Enterprise CR-001 §6.6 item 72 (Enterprise 015b18e), found from docx4j-cc's wb84-09 (CR-043 §11).
- **Capability:** none. docx4j writes nothing for it.
- **Upstream:** none. Word mode's list item is the fork's own (`fop/CR-031`).

## 1. The defect

Word puts a list's number on its paragraph's first baseline. In Word mode the label is a block of its own, laid on its
own `docx4j:baseline`. Where the body's first line is taller above than the label's line, nothing brings the label
down to it, so the number is drawn above the baseline. The body's line is taller because of one of two things:
- an inline picture on it;
- a taller run.

Measured over the four corpora's b485 FOs through docx4j's render on r86 (CR-043 §11.1;
`~/fop-session-tools/2026-11-14-list-label-gap/`):
- **Corpus:** 556 documents, 19,083 list items. 70 items, in 10 distinct documents, have the label 0.26 to 11.0pt too
  high:
  - 6541 (21 items, 0.26 to 2.88);
  - 13383 (6.6 and 11.0);
  - 3630 (3.12), 545 (1.69), 3115 (1.08, 1.55), 10244 (1.40);
  - 6826 (0.94), 12013 (0.93), 9919 (0.60), 194 (0.46).
- **Word:** the number is on the first line's baseline in all 32 items found in both PDFs, 0.00 each time.

The offsets fall into four bands:

| label to body offset | items |
|---|---|
| within ±10mpt | 18,942 |
| 11 to 49mpt | 55 |
| 50 to 249mpt | 6 |
| 250mpt and more | 70 |
| label below by 11 to 249mpt | 10 |

The first three bands and the last are the label's and the body's declared boxes rounding apart.

## 2. The fix (`WordListItemLayoutManager.labelOnFirstBaseline`)

Once the list item's areas exist, the baselines of the label's first text and the body's first text are found, each
from its block's top.
- **How the baseline is found** (`firstBaseline`): a block's border and padding before, its space-before, a nested
  block's height where it holds no line, the first line's own space-before, and the offsets of the inline parents
  above the text, as the renderer reaches them.
  - White-space text is passed over.
  - A leader's pattern (`FilledArea`) is not looked into, because its characters hang on the rule's thickness.
- **The shift:** where the body's is lower by `LABEL_BASELINE_MIN_SHIFT` (50mpt) or more, the label's block, which is
  absolutely positioned in the item, gets that difference as its y offset. Nothing else moves.
- **The item's height** is unchanged where the label's descent is no more than the body first line's. In every
  measured item the shifted label ends at or above the body's first line (13383: 12.17 + 6.6 = 18.77, that line
  exactly).
- **Only down.** A label below the body's first baseline is the label's own taller line, which the body's first line
  already takes (`docx4j:label-ascent`). The 10 items measured that way are rounding.
- **Where the first line holds no text** (a picture alone, say), nothing is found and nothing moves.
- **With docx4j's room for an effect** written on the label's block (CR-083 phase 5, `WordLayoutFixups.listLabelLines`),
  the label is already on the body's baseline, so the shift there is 0.

It runs first in `addAreas`, before the label's leader grid and suffix space, which work across only.

## 3. Tests

**`LabelOnFirstBaselineTestCase`**, Word mode, Courier 12pt, both blocks declaring a 14pt box with the baseline at
11pt:
- **A plain item:** not moved, with no top-offset.
- **A taller run** (20pt with a 24pt line height) on the first line: the label on the body's baseline, 18.857.
- **An inline container 30pt high** on the first line: the label on the body's baseline, 30.

With the shift disabled, the last two fail: the label stays at 11.0. `WordListItemTestCase` passes unchanged.

## 4. Build and drop

- **Code:** 3bd86a494.
- **CI's command:** 4196 tests, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.
- **Drop r87** at `~/fop-renderers/r87-CR-044-3bd86a494/`: core sha256 e6b820d4...; util and events byte for byte
  r86's. The renderer line has 37 hooks.

**Measured against r86** through docx4j's render (RenderFo, b444's classpath), on all four corpora's b485 FOs, 556
documents. The r86 side is the measurement run's renders, the probe build being r86's layout. Every glyph was matched
by page, character and x (`glyphs.py` in `~/fop-session-tools/2026-11-14-list-label-gap/`):
- **What changed:** 20 corpus documents.
  - In each, only list labels' glyphs moved, and only down, by the measured offsets.
  - 6541: 54 glyphs, 0.26 to 2.88.
  - 13383: 6.6 and 11.0.
  - 3630, 545, 3115, 10244, 6826, 12013, 9919, 194: as §1 has them.
  - Six of them have offsets of 0.09 to 0.17 in the 50-to-249mpt band: 9808, 12363, 13749, the other corpus's 9919.
- **What didn't:** no page count changed, no event count changed, no other glyph moved, and no glyph was lost.
- **Against Word:** the items found in both PDFs before (§1), checked again on r87. All 30 that could be found have
  the number on the first line's baseline, 0.00, as Word has it. On r86 they were 0.26 to 3.12.

## 5. Gate: PASS, b493 on r87 against b492 (docx4j-cc, 2026-11-14)

- **The builds:** b492's docx4j builds (CR-083 phase 5's step 2 and the label-block room, uncommitted there) on r87,
  against the same builds on r86. The core's sha256 matches (e6b820d4).
- **Movers:** two, both up: real3's and real-c2's 13383, +2 lines each (0.9519 to 0.9529).
- **Events:** every count equal. 37 hooks.
- **PDFs changed:** exactly the documents of §4 (194, 9808, 6826, 3115, 12013, 10244, 6541, 12363, 545, 13749, 13383,
  9919, 3630), plus the time fields (5361, 11875). The probes' 324 PDFs are unchanged.
- Recorded in Enterprise's register, uncommitted there until Jason's next commit.
