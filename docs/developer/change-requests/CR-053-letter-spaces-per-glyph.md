# CR-053: a letter-spaced word with fewer glyphs than characters

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at b31eca0c6 on 2026-11-27, with CR-054, on Jason's word
  ("merge"), after docx4j-76's gate on drop r102 (b557 against the control b556, 0 movers, every event count equal;
  §5). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). Built on branch `CR-053-letter-spaces-per-glyph`, cut from `2.12-docx4j.2` at a4c311b32 (code
  3d15d3b17).
  - Ordered: by Jason through docx4j-76 on 2026-11-27: "yes, H should go into 2.12-docx4j.2". `.2` was held until it
    was fixed, gated and merged, and after Jason's ruling on class I, CR-054 too.
- **Serves:** docx4j CR-089 phase 0, class H (docx4j `CR-089-notes/phase0-findings.md`, f5d567568). One document of the
  1,000-document toPDF run, `4703c56d…`, was lost whole. Recorded as Enterprise CR-001 §6.6 item 81 (Enterprise 582693f, with the "Open:" tally).
- **Capability:** none. This is a fix to Word mode's line manager, the fork's own (CR-031, docx4j's before that).
- **Upstream:** none. `fixLetterSpaces` is Word mode's.
- **Registry:** `fop/CR-053`, registered at docx4j-portfolio 6323983; done sent to docx4j-portfolio-9e at the merge.

## 1. The failure

`IllegalArgumentException: factor < 0; was: -3`, from `MinOptMax.mult` in `WordLineLayoutManager.fixLetterSpaces`,
in Word mode only. It happens on the released `2.12-docx4j.1`, r100 and r101 alike, so it is not a regression. The
whole render is lost.

The document: mostly Malayalam in Noto Sans Malayalam, with 566 letter-spaced inlines and blocks (-0.4pt to 0.13pt;
docx4j-76's reading).

## 2. The cause

`fixLetterSpaces` makes a word's width hold one letter space after each glyph, as FOP's painter draws them (CR-001 §6.6
item 16). On the complex-script path (`GlyphMapping.processWordMapping`) the two counts it compares are in different
units:
- the width holds `letterSpaceCount` spaces, counted in the source text's characters (`calculateLetterSpaces`:
  length − 1, plus one at a break opportunity);
- the word's length, `getWordLength()`, is the mapped text's, one character per glyph.

A substitution that merges characters makes fewer glyphs than characters: a ligature (DejaVu LGC Serif's "fi" makes
"fifi" two glyphs) or a conjunct (Malayalam). The count to put back, `added = wordLength − letterSpaceCount`, is then
negative, and `MinOptMax.mult` takes no negative factor. A Latin word with a ligature does it as well as Malayalam does.

## 3. The fix

A negative count is taken off: `areaIPD.minus(ls.mult(−added))`. The width then holds one letter space per glyph, the
painter's count, and that is the choice made.
- **The other choice, not restoring a negative count,** was rejected. It would have left the width holding the spaces
  of the merged characters, which the painter doesn't draw, so measure and paint would differ by them.
- **What Word does** with a letter-spaced ligature or cluster is unmeasured. This fix keeps the PDF and makes measure
  and paint agree; it doesn't claim Word's spacing. A Word probe would be a round of its own, and none is asked for.
- **The subtraction is safe:** the width came from the glyphs' widths plus `letterSpaceCount` letter spaces, and at
  most that many come off, so `minus` finds the stretch and shrink it needs.

## 4. Tests

`LetterSpacingWidthTestCase.aLetterSpacedLigatureKeepsALetterSpacePerGlyph`, in Word mode with the complex-script path
on, in DejaVu LGC Serif:
- **"fifi", "office" and "abab"** lay out at 0.5pt and −0.5pt, and their mapped texts are "ﬁﬁ", "oﬃce" and "abab".
- **Each word's width** grows by its glyph count less one, times the letter spacing.
- **On r101** it fails with `factor < 0; was: -1`.
- **Against the alternative,** not restoring a negative count, it fails: "fifi" at 0.5pt is 16984 where 16484 is
  expected.

The test configures the font for the area tree's renderer too. The class's earlier configuration names only the PDF
renderer's fonts, which the area tree's renderer doesn't read (§6).

**The document through `Docx4J.toPDF`** (`~/fop-session-tools/2026-11-27-lmiter/run.sh`, docx4j's jars of
2026-11-25):
- on r101 it fails as reported;
- with the fix it converts, in 62 pages, as many as with Word mode off; on drop r103 too.

**Measured on the branch:**
- CI's command: 4279 tests, 0 failures; checkstyle 0; spotbugs 0.
- Drop r102 (`~/fop-renderers/r102-CR-053-3d15d3b17/`, core sha256 51284372...) against r101, the 556 corpus
  documents through RenderFo: all the same.

## 5. Gate

docx4j-76, on drop r102, handed over on 2026-11-27:
- the control r101 against the candidate on the fidelity corpora and the probes;
- phase 0's 1,000 documents;
- phase 6's lost set.

A pass: against b553, 0 movers and every event count equal. A word whose count to put back is 0 or more takes r101's
path, so only a document that was lost before can change; phase 0's class H document converts.

**PASS, 2026-11-27** (docx4j-76, docx4j 22f056438 throughout, the drop's sha256 checked):
- **Corpora:** the control b556 on r101; b557 on r102 against it: 0 movers, every event count equal, the probes'
  scoreboard identical (325 rows).
- **Phase 0's sample** through `Docx4J.toPDF`, each run with that drop's three jars alone: 4703c56d converts on r102
  and on r103, and the other 999 as on r101.
- **Phase 6's inputs (1,318):** nothing lost on r102 that converted on r101.

**b556 and b557 are the fork's baselines** until CR-054's b558.

## 6. Seen, not fixed

`LetterSpacingWidthTestCase`'s configuration puts its font under the PDF renderer, and its documents are laid out for
the area tree. In a probe of the same configuration, the area tree's renderer didn't read it and substituted "any"
("Font Test Serif not found"). So the class's earlier tests are likely laid out in the fallback font.
`fopItselfStillHasTheDefect` skips itself where the complex-script path is not taken, and its comment puts that down to
surefire's module path. The probe points to the renderer's configuration instead.

The earlier tests are left as they are. Configured with the font, they would measure the complex path for the first
time, and what they would find is unread.
