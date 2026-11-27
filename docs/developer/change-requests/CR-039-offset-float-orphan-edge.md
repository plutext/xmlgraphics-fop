# CR-039: an offset float's start edge between lines that orphans or widows keep

- **Status:** BUILT 2026-11-11 on branch `CR-039-offset-float-orphan-edge`, cut from `2.12-docx4j.2` at 333ca272d (the
  code of `2.12-docx4j.1`, released at c69e89ffb, plus the version and `.gitignore` commits), code e7e5b7bb7, drop r71
  at `~/fop-renderers/r71-CR-039-e7e5b7bb7/` (core sha256 111c65af...; util and events alongside, unchanged in code;
  version `2.12-docx4j.2-SNAPSHOT`, line 2.12, 34 capabilities). Against c69e89ffb its Java differs in CR-039's three
  files only, and its pom in the revision. Handed to docx4j-cc 2026-11-11 for the gate.
  **Gated PASS 2026-11-11 by docx4j-cc (b412 on r71 against b411, §6) and MERGED to `2.12-docx4j.2` by fast-forward;
  RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).** b412 on r71 is the fork's baseline for later gates.
  Ordered 2026-11-10 by Jason through docx4j-cc ("yes, ask the fork session to build item 64 on its branch and send a jar
  drop for the gate").
- **Serves:** Enterprise CR-001 §6.6 item 64: an offset float's start edge waits for a break the page may take, so
  orphans hold it off the line it crosses.
- **Capability:** none. A fix to the fork's own `fox:float-offset` (`fop/CR-023`), not a hook; docx4j has no
  workaround to lift.

## 1. The defect

A side float with `fox:float-offset` starts its intrusion at the first break after which a line would cross its top
(`fop/CR-023` §4.1). Where that line is one orphans or widows keep with the line before (the anchor's second line,
with orphans 2), Word sets it beside the float whatever the widow control; the fork set it full width and began
beside the float a line later. docx4j's wrap probe fw10-01 (CR-080 phase 4): a picture 24pt below its paragraph's
top, the float 20.4pt down (Word's wrap starting the picture's distT, 3.6pt, above it), the second line from 11.5 to
23.0pt. Word puts it at x 226.18. On `2.12-docx4j.1` it was at 72 with orphans 2 and at 226 with orphans 1.

The same cause has a harsher shape. A paragraph of three lines with orphans and widows of 2 has no legal break inside
it, so no line was beside the float at all. The float was drawn over the second and third lines.

## 2. The mechanism

Measured 2026-11-10 (Enterprise CR-001 item 64, the fork's paragraph). The page breaker already takes an infinite
penalty of class `line` as an offset float's start edge (`PageBreakingAlgorithm.handlePenaltyAt`, `fop/CR-024`
§11.4). But `LineLayoutManager` emits that element at a boundary that orphans or widows keep only when
`PageSequence.hasObstacles()` is true, which only a block-container carrying `fox:wrap` set. With orphans 2 the
first element after line 1 was therefore the legal break after line 2.

The test that proved it: docx4j's orphans-2 FO with one inert obstacle added, a 50 by 10pt fixed container with
`fox:wrap` at y 780, below all the text, set the second line at 226. docx4j-cc then checked its probe documents.
`fw10-shapes.fo` and `fw11-pictures.fo` each carry one `fox:wrap` obstacle, and every square page in them was Word's.
`fw12-shape-only.fo` carries none, and each of its square pages set the second line at 72.

## 3. The change

`Float.bind`: a float whose `fox:float-offset` is written and above 0 marks its page-sequence
(`PageSequence.noteOffsetFloat`), set when the FO tree is built, as `BlockContainer.bind` marks it for an obstacle.
The line managers of that page-sequence then emit the §11.4 break elements at the boundaries orphans and widows keep.
These are infinite penalties of class `line`, never a page break. The page breaker takes one only as an edge: a
pending float's top (`pendingFloatTop`), or, while a float is handled, its foot or the next event. Nothing in the page
breaker changed.

A float written with offset 0 does not mark the page-sequence: its edge is the anchor's top, a break between blocks.

What changes beyond the defect: every paragraph of a page-sequence with an offset float gets those elements, the
element list's shape that every page-sequence with an obstacle has had since `2.11-docx4j.7`. The corpus gate is the
measure of whether that moves anything else.

Files: `fo.flow.Float`, `fo.pagination.PageSequence`; `LineLayoutManager`'s javadoc only.

## 4. Measured

On the branch, through FOP's stock managers (the probe in the layout test below, and docx4j's two FOs with the
`docx4j:` attributes stripped, Arimo from `~/fidelity-fonts/vm-common`):

| Case | `2.12-docx4j.1` | CR-039 |
|---|---|---|
| fw10-01, orphans 2 (`a-widow-on.fo`), second line x | 72.00 | 226.00 (Word 226.18) |
| fw10-01, orphans 1 (`b-widow-off.fo`), second line x | 226.00 | 226.00 |
| probe 1, orphans 2: lines beside the float | from the third, 4 | from the second, 4 |
| probe 2, a three-line paragraph | none beside, the float over lines 2 and 3 | lines 2 and 3 beside |
| probe 3, orphans 1 (the control) | from the second, 4 | from the second, 4 |
| probe 4, one line of room at the page's foot | the paragraph whole on the next page | the same |

With the fix, `a-widow-on` sets every line where `b-widow-off` does.

In Word mode (`FopFactoryBuilder.setWordLayout`, docx4j's FOs as written, `docx4j:` attributes kept), the same:
`a-widow-on`'s second line at x 72 and y 108.63 on `2.12-docx4j.1`, at x 226 and y 108.63 with the fix (Word 226.18
and 108.60), and every line where `b-widow-off` sets it. `b-widow-off` is unchanged.

The layout test fails on `2.12-docx4j.1`: there its FO gives the first sequence's `a16` and the second's `c17` full
width.

## 5. Tests

- Layout test `float_offset_orphans.xml`, four sequences, the cases of §4.
- Word mode's 19 test classes (`layoutmgr/word`) and the full suite under CI's command
  (`mvn -B package checkstyle:check spotbugs:check`): 4121 run, 0 failures, 5 skipped; checkstyle 0; spotbugs 0.

## 6. Gate

docx4j-cc gates the drop against b411 (docx4j's current jars with the FOP jars swapped, and a fresh control). As
acceptance it re-renders the cr080-phase4 wrap probes, where fw12's square pages should be Word's, the second line
beside the picture.

A pass: fw12's square pages at Word's lines; every other mover read as toward Word, or explained; event counts equal
or explained. On a pass: merge to `2.12-docx4j.2` by fast-forward, item 64 closed in Enterprise CR-001 with the
merge commit, and the registry to done through docx4j-portfolio.

### 6.1 Result: PASS (2026-11-11)

Gate b412 (docx4j-cc): b411's jars with r71's core, util and events swapped, the sha256s matching, the aggregate jar
off the classpath; the renderer line `2.12-docx4j.2-SNAPSHOT`, 34 hooks. Against b411: 0 movers on the four corpora
and the probes; every event count equal (linebig 111, line 8527, clip 1551, bcov 1380, bcovi 660, region 73, body 18,
glyph 63, font 8, other 87).

Acceptance, CR-080 phase 4's three wrap files on b411's jars and b412's (docx4j's `read_wrap.py`): fw12-01 to 05, 08
and 10 had their second line full width, 153 to 159pt out, and are each within 0.22pt of Word's. Pages that miss went
from 24 to 17. fw10 and fw11 are unchanged, as expected: each already carries an obstacle. The fw12 pages still
missing have other causes: fw12-06 and 07, lines with no height above a top-and-bottom band; fw12-09, text on both
sides of a centred object (Enterprise items 10 and 11). Recorded by docx4j-cc in Enterprise a593428.
