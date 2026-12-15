# CR-083: Word mode takes a paragraph's auto multiple from docx4j:line-multiple

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` with fop/CR-084 by fast-forward at 10feb6891 on 2026-12-13, on Jason's word here ("merge"), and joins
  `.4`; the merged head's unsigned release build has jars equal to r138's, entry for entry. GATED PASS on drop r138
  (docx4j-76's x726 and x727, §8), after r136 failed x722 (§6) and r137 x724 (§7). Built on branch
  `CR-083-line-multiple`, cut from `2.12-docx4j.4` at 47a9cb032 (code afec102e0, fb866bd3c, 890a9fadc), with fop/CR-084
  stacked on it.
  - Ordered: by Jason here on 2026-12-13 ("Build both", with fop/CR-084), after docx4j-76's brief from the CR-100 bench
    and the reading of §2.
- **Serves:** a new Enterprise CR-001 §6.6 item (115, proposed, agreed with docx4j-76): Word mode recovers the auto
  multiple as the block's line-height over its line-box, which is wrong where docx4j sized the block from a sub- or
  superscript run. It narrows item 1's workaround (Word mode's per-run pitch, fop/CR-031) and the guide's rule 5 ("Word's
  per-run pitch and the multiple").
- **Capability:** none (agreed with docx4j-76). docx4j writes the attribute whatever the renderer, and a renderer
  without this change ignores it, so the FO is the same either way.
- **Upstream:** none. Word mode is the fork's own.
- **Registry:** `fop/CR-083`, done.

## 1. The failure

Word sizes each line from the tallest run on it, at the run's declared size, and multiplies that by the paragraph's
auto multiple (CR-001 §6.2, `line-mixed`). A `w:vertAlign` run counts at its full size; its raise or drop doesn't count.

docx4j sizes a block from the run holding the most characters. Where that run is a subscript or superscript, it writes:
- the block's `line-height` at the declared size times the multiple (11pt Calibri at 1.15: 15.442pt);
- its `font-size`, `docx4j:line-box` and `docx4j:baseline` at the drawn size, 65% (7.15pt: 8.728pt and 6.808pt).

Word mode recovered the multiple as line-height over line-box, 1.769 for a 1.15 paragraph. Every run on every line of
the paragraph was measured through that ratio:
- In `WordLineLayoutManager.runBox`, a run whose span's line-height differed from the block's took its pitch times
  line-box over line-height: the Verdana run's natural pitch became 15.374 × 8.728 / 15.442 = 8.69pt, ascent 7.19pt
  for 11.06.
- A run whose span's line-height equalled the block's took the line-box, 8.728pt.
- `wordLine` then multiplied the line's box by 1.769.

Each line came out about as tall as Word's, but its baseline sat 3.9pt high. Bench 9082a99ee8 (docx4j-76's): the
pitch into paragraph 3 is 22.2pt where Word's is 26.1; c5b63f5273 is similar. Each lost 10 points in the bench score.
docx4j has written such blocks since 17.0.5; fa75f25f5 (17.3.9-SNAPSHOT) exposed it for deleted text.

## 2. The fix

docx4j now writes `docx4j:line-multiple` on every Word-layout block whose rule is auto. The value is the effective
`w:spacing/@w:line` / 240, or 1 where there is none. It isn't written for exact or atLeast spacing, nor on a
picture-only line (`imageOnlyLineBox` removes it). Its test is docx4j-export-fo-tests
`BenchLossesFoTest.theParagraphsMultipleOnTheBlock`.

`WordLineLayoutManager` reads it, as `WordLayoutElementMapping.LINE_MULTIPLE`; a value that isn't a positive finite
number under 100 counts as absent. Where it is present and the rule is auto:
- **`runBox`:** a run's natural pitch is its span's line-height over the multiple. This replaces both the
  pitch × line-box / line-height branch and the "a span naming its document font with the block's line-height is the
  block's box" shortcut. docx4j sets a span's line-height at the run's declared size times the multiple, so this is a
  sub- or superscript run's full-size pitch too. A run with no line-height of its own, its span naming no document
  font, keeps FOP's content height scaled by the block font's box, as before.
- **`wordLine`:** the auto factor is the multiple, where it was line-height over line-box. A multiple of 1 or less
  puts no leading below, as before.

Where the attribute is absent, nothing changes. The baseline shift was already left out: `wordLine` takes each run's
box, not its baseline.

## 3. Tests

`LineMultipleTestCase` (layoutmgr.inline) lays out a block sized as docx4j sizes the bench's: line-height 16.1pt, the
declared 12pt size's 14pt pitch times 1.15, and a line-box of 9.1pt with a 7.15pt baseline from the drawn 7.8pt size.
Its lines hold a full-size run beside the subscript.
- **With the multiple:** a line holding the subscript is 14pt, the full-size run's baseline 11pt down. The last line,
  which holds the full-size run alone, is that run's 13.913pt (16 / 1.15). Each line's leading is its box times 1.15
  less the box: 2.1pt, then 2.087pt.
- **Without it:** the box is 9.1pt and the baseline 7.15pt, the reading before this change.
- **Parsing:** "auto", 0, negatives, NaN and infinity count as no multiple.

Three of the four fail without the change.

## 4. Measurements

Through RenderFo on r134's classpath with the change as an overlay, using docx4j-76's FOs written by its current tree
(`~/fop-session-tools/2026-12-13-bench/`; bench documents, not redistributable). The figures are line bottoms from
`mutool`:

| | r134 | with the change | Word |
|---|---|---|---|
| 9082a99ee8, paragraph 3's first line | 134.4 | 138.3 | 137.3 |
| 9082a99ee8, its second line | 160.5 | 164.4 | 163.3 |
| c5b63f5273, its third line | 129.8 | 133.4 | 133.5 |

The pitch is Word's. 9082a99ee8's 1pt offset throughout is DejaVu Sans standing in for Verdana, as docx4j-76 expected.

## 5. Drop and gate

**The code:** afec102e0. **CI's command:** 4446 tests, 0 failures; checkstyle 0; spotbugs 0. The first run caught an
over-long line in the change notice.

**The drop:** r135, `~/fop-renderers/r135-CR-083-afec102e0/` (r7910 `~/cp/r135/`). The three jars are CI's; core sha256
3e58560c154cc4746eab80e32b984a766c4f084c330b51fec8bdb7e9068c0503.

**The corpus** (fs9 on r7910, 18:53 to 19:13 UTC on 2026-12-12, mutool 1.23.10), r135 against r134: 540 of 556 the
same. The 16 others differ only in date and time fields (`datecheck.py`): 15 in their digits, and 5361 in its printed
time's AM/PM as well, the day having changed between the runs. fs9's FOs carry no `docx4j:line-multiple`, so nothing
else was expected to move.

**The gate:** docx4j-76's, with its tree writing the attribute. To follow.

## 6. Gate x722 on r136, and the correction

**x722 and x723** (docx4j-76, r7910; fs70, which writes the attribute and the picture holder's keep; r136, which
carries fop/CR-084 too; against x720 and x721, fs70 on r134; comment balloons off and on, identical results): NOT a
pass. 9082a99ee8 and c5b63f5273 gained, but there were about 300 movers, where only blocks sized from a sub- or
superscript run were expected. The losses:
- real 15_en-US_536, 1 page to 2;
- real3 16_en-AU_num_tbl_3493, 16 to 17;
- real2 12_en-US_tbl_1933, 0.9451 to 0.8681;
- ndb 3c4058034c, 1.0000 to 0.8776, and 2cf5d3545b, 0.4898 to 0.4694.

Rendering their FOs on r134, r135 and r136 put every one of these on this change, r135 against r134. (ndb e1047ee31c's
16 pages were fop/CR-084's, its §8.) Each holds blocks whose multiple is below 1. There, docx4j writes the block's
line-height equal to its line-box, and the spans' line-heights are the plain pitch too, so a multiple below 1 is applied
to nothing. Taken as stated, 536's 0.9 made every line 11% tall. Elsewhere, the block's line-height over its line-box is
the multiple but for docx4j's rounding of the line-height to 0.001pt, so taken as stated, lines moved 0.1pt here and
there (e1047ee31c's 1.079 paragraphs).

**The correction (fb866bd3c):** the stated multiple is taken only where the block's line-height over its line-box
departs from it by more than 1%. That means the block was sized from a run whose line-height and box are at different
sizes. A multiple below 1 counts as 1. Elsewhere the lines are read as before. Results:
- the five documents lay out line for line as on r134;
- 9082a99ee8 and c5b63f5273 lay out as at r135;
- `LineMultipleTestCase` adds an ordinary block read as before, and a multiple below 1 counting as 1. Both fail on r135.

**Drop r137** (with fop/CR-084 corrected; its §8) went to docx4j-76's re-gate.

## 7. Gate x724 on r137, and a second correction

**x724 and x725** (fs71, which writes the multiple as max(m, 1); r137 against x720 and x721; comment balloons off and on,
identical results): nearly clean.
- Events equal; exception counts equal; the 368 probes and the 56 CR-100 probes unchanged.
- The ndb movers are the expected set: the nine documents with a mostly sub- or superscript text (a3ac900bd7, 2bf4db734d,
  bb77c5d70e, 316da9cc94, d1b63a3385, ca4ccabff6, c5b63f5273, 9082a99ee8, 88e7b62a09) moved, at 1.0000.
- x722's losers are back as on r134.
- Real corpora: 10 movers. All kept their scores but real2 14_tr-TR_sdt_num_tbl_4571, 0.9996 to 0.9992.

**4571 (this change's):** page 68's heading was 7.2pt high (Word 354.0, r134 353.8, r137 346.6).
- Its two blank paragraphs hold a superscript space alone and are sized from it. Nothing on the line is measured, so
  the line fell back to the block's own box, the drawn size's, which the stated multiple made two thirds of Word's.
- **The correction (890a9fadc):** where the stated multiple applies, a line with nothing measured takes the declared
  size's box, the block's line-height over the multiple, split as the block's.
- 4571 is back at r134's lines, but for the two raised spaces themselves, 4pt lower in their own lines; Word's PDF draws
  no glyph there.
- `LineMultipleTestCase.aBlankLineOfASuperscriptSizedBlock` fails on r137.

## 8. Gate x726 on r138: PASS

**x726 and x727** (docx4j-76, r7910; fs71 on r138 against x720 and x721, fs70 on r134; comment balloons off and on,
identical results): PASS.
- Events equal; exception counts equal (32/78/13); the 368 probes and the 56 CR-100 probes unchanged.
- The ndb movers are the nine documents with mostly sub- or superscript text, at 1.0000, plus fop/CR-084's two (its §8).
- real2 4571 back at x720's 0.9996. The corpora's other movers (real 4, real2 2, real-c2 2) keep their scores; real3 0.
- **x726 and x727 on r138 are the branch's baselines.**
