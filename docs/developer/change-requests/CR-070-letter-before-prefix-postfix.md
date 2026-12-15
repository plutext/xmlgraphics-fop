# CR-070: A letter keeps a following currency, per-cent or degree sign (UAX #14's LB24)

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at ca18f841b on 2026-12-08, on Jason's word ("merge"), after docx4j-76's gate on drop
  r112 (b615 against b613, 14 movers, all gains, events equal; §7). Built on branch
  `CR-070-letter-before-prefix-postfix`, cut from `2.12-docx4j.4` at 433edd4c0 (code cf337f2d0).
  - Ordered: by Jason here on 2026-12-08 ("yes"), after docx4j-76's hand-off of Enterprise §6.6 item 103 and Word's
    round dx17-lb24-w2, which he asked for first ("docx4j-76's round first").
- **Serves:** Enterprise CR-001 §6.6 item 103: "Ab Abcd$" in a cell that holds "Ab Abcd" and not the sign is set
  "Ab Abcd" / "$" where Word sets "Ab" / "Abcd$"; and a word wider than its cell broken first at a letter-sign seam
  where Word breaks at the edge.
- **Capability:** none. docx4j writes nothing new and has no workaround.
- **Upstream:** Apache's. JIRA drafted, not filed (`docs/upstream/lb24-letter-prefix-postfix.txt`); branch
  `FOP-lb24-letter-prefix-postfix` in `../fop-upstream-wt`, local. Filing, the push and the pull request are Jason's.
- **Registry:** `fop/CR-070`, done.

## 1. The failure

docx4j-76's Word rounds, Word 365 over the bridge (958f35f), 2026-12-08:
- **dx17-lb24-w1** (`~/claude-scratch-archive/docx4j/lb24-results/`): 8 strings in one-cell fixed tables, 880 to 1140
  twips, bold Calibri 11. Word never sets a sign alone: a cell too narrow for "Ab Abcd$" breaks at the space, "Ab" /
  "Abcd$", for $, €, £, ¥ and °. docx4j 17.3.8 sets the sign alone at 980 to 1080 twips ("Ab Abcd" / "$").
- **dx17-lb24-w2** (`~/claude-scratch-archive/docx4j/lb24-w2-results/`, Word's PDF eaeb4aa58342466e): 9 tokens with
  no space, one-cell fixed tables, 600 to 1700 twips step 50, Arial 10. Inside a token wider than its cell Word breaks
  at the character where the edge falls, filling each line; of 381 breaks in 207 cells none came early at a
  letter-sign seam (docx4j-76's check, Arial's AFM widths, 0.05pt). Where the edge falls between a letter and a
  following $, €, %, ° Word breaks there. docx4j 17.3.8 breaks at the seam first: at 1000 twips "$abcd / $efghijkl /
  mnop" where Word sets "$abcd$e / fghijklm / nop".

So LB24 holds where the word fits a line, and Word's character break of a word that doesn't ignores it.

## 2. The cause

Apache's: FOP's line-break pair table (`fop-core/src/main/codegen/unicode/data/LineBreakPairTable.txt`, and the
`LineBreakUtils.PAIR_TABLE` generated from it) is from a Unicode version before 9.0. UAX #14 revision 37 (Unicode 9.0)
revised LB24 to "Do not break between numeric prefix/postfix and letters, or between letters and prefix/postfix":
`(PR | PO) × (AL | HL)` and `(AL | HL) × (PR | PO)`. Revision 35 (Unicode 8.0) still had only `PR × ID`,
`PR × (AL | HL)`, `PO × (AL | HL)`. The table has PR × AL and PO × AL as indirect breaks but AL × PR and AL × PO as
direct ones: $ + \ £ ¥ € (PR) and % ° ‰ ¢ (PO) break from a letter before them. Apache `main` (deadc1c7e) is the same.

In Word mode this gave two wrong results:
- **A word that fits:** the break before the sign is the last that fits, so the sign goes alone ("Ab Abcd" / "$").
- **A word that doesn't:** the emergency break (`WordLineLayoutManager.emergencyBreaks`) splits a word at its edge, but
  a word ends at a real break opportunity, so "$abcd$efghijklmnop" was two words, "$abcd" and "$efghijklmnop", and the
  line broke at the seam before either was split. A per-cent sign, kept by Word mode's own rule
  (`WordBreakOpportunities.noBreakBeforePerCent`, docx4j 17.2.0), was a suppressed join the emergency break would not
  break at: "abcdefghijkl" / "m%no" where the edge fell before the sign.

**A misreading, corrected.** In September docx4j tried the whole of LB24 (docx4j 1da6d9c84) and lost two templates,
corpus real `16_fr-FR_tbl_4801` and `16_fr-FR_tbl_6298`, whose `$table.temps_ligne$` tokens Word sets with the
trailing `$` alone. docx4j concluded that Word breaks between a letter and a dollar sign and kept only the backslash
(`word-layout-rules.md` §4.3, `WordBreakOpportunities.noBreakBetween`'s javadoc). docx4j-76 read Word's PDFs: the token
(Arial 10, 89.45pt) is 1.25pt wider than its cell's 88.2pt, and the lone `$` is where Word's character break falls. The
old table's break before the sign matched it by accident; dx17-lb24-w2's case C sets the same token at 850 twips
"$table. / temps / _ligne / $", the edge's breaks. The fork's emergency break gives the template's result without the
break (§4).

## 3. The fix

**AL × PR and AL × PO are indirect breaks** (a break only across a space), in `LineBreakPairTable.txt` and in
`LineBreakUtils.PAIR_TABLE`'s AL row. Both modes: the table is FOP's.
- **Edited by hand in both.** Regenerating `LineBreakUtils` reads `LineBreak.txt` from unicode.org's current data,
  which would change many characters' classes; that is a change of its own, not proposed. The generated file's change
  notice and a comment at the table say so.
- **FOP has no class HL**: Hebrew letters are AL in its data, so the AL row covers LB24's both halves.
- **Word mode:** a letter-sign token is now one box, so Word mode's emergency break splits a word wider than its
  measure at the edge, the sign included, as Word does. Its backslash and per-cent rules
  (`WordBreakOpportunities.noBreakBetween`, `noBreakBeforePerCent`) find no penalty left to suppress; they stay, their
  javadoc corrected. `WordBreakOpportunities.breakBefore`, which docx4j's autofit sizer calls, reads the same table, so
  a column's minimum for "Abcd$" is the whole token, as Word's.

## 4. Tests

- **`LineBreakStatusTestCase.testLetterBeforePrefixOrPostfix`** (Apache's test class; the upstream test): the break
  actions for a letter before $, €, £, ¥, +, \, % and °, "US$100", a prefix inside a word ("$abcd$efgh"), and a word
  ending in a sign after a space ("Ab Abcd$", "Abcd $5": the space still breaks).
- **`LetterBeforeSignTestCase`** (Word mode unless said; Courier 12pt, 13 characters to a 100pt cell):
  - "Ab Abcdefghij" plus each of $ € £ ¥ % ° is set "Ab" / "Abcdefghij" plus the sign, in Word mode and in FOP's own
    layout;
  - a word wider than its cell breaks at the edge, not at the seam: "$abcd$efghijk" / "lmnop", "$abcd€efghijk" /
    "lmnop", and the control "$abcdefghijkl" / "mnop";
  - where the edge falls between a letter and the sign Word mode breaks there, the per-cent sign too:
    "abcdefghijklm" / "%no";
  - the template's shape: "$table.temps_ligne$" in a 130pt cell (129.6pt without its last character) is set
    "$table.temps_ligne" / "$" by the emergency break. It passes with and without the fix, a guard.

  The first four fail without the fix ("Ab Abcdefghij" / "$"; "$abcd" / "$efghijklmnop"; "abcdefghijkl" / "m%no").
- **Expectations moved** with the table: `WordBreakOpportunitiesTestCase` (the sizer's units: `$table.temps_ligne$`
  and "US$100" whole), `SeamBreakTestCase.onlyAHyphenOrDashMakesASeamAnOpportunity` (the token before the seam
  "eeee$$fff" goes down whole; still no line ends at the seam), `SolidusBreakTestCase.fopItselfKeepsALetterWithABackslash`
  (FOP's own layout no longer breaks `Quejas|\Clientes`; it asserted that it did).

## 5. Measurements

On r112 (§7):
- **Word's round dx17-lb24-w2** through `Docx4J.toPDF` (docx4j 17.3.8-SNAPSHOT's classes of 2026-12-02, the round-9
  harness), each cell's lines against Word's: r111 96 of 207, r112 197 of 207.
  - r111 misses B, D, E, G and I (a letter-sign seam inside the token) at 20 or 21 of 23 widths each, breaking at the
    seam first: at 900 twips "$abcd / $efghij / klmnop" for Word's "$abcd$ / efghijkl / mnop"; F (per cent) at 4.
  - r112 misses ten: all nine cases at 650 twips, letters-only A and the plain control H among them, and C at 1150.
    Each is a first line one character short of Word's at a knife edge: at 650 docx4j's cell measure is 0.024pt short
    of Word's ("abcd" is 21.68pt to Word's 21.70, docx4j-76's reading); at 1150 "$table.tem" is 46.69pt in a 46.70pt
    measure. docx4j's measure, not the break rule.
  - C's 850, the template's shape, "$table. / temps / _ligne / $", is Word's on both.
- **The JIRA's example** (`jira-example.fo`, FOP's own layout, the command line): "Ab Abcd$" in a 55pt container,
  Courier 12pt: r111 "Ab Abcd" / "$", r112 "Ab" / "Abcd$".
- **Bytecode against r111:** `LineBreakUtils` differs in two constants, the AL row's two cells; `WordLineLayoutManager`
  and `WordBreakOpportunities` in line numbers only (javadoc).
- **The corpus:** r112 against r111 on the fork's 556 documents (`corpus/run112.sh`, `cmp112.py`): every render exits
  0; 540 the same, 16 differ (14 documents; 3942 and 12723 in two corpora each). Read line by line
  (`linediff.py`), every changed line is a break at or inside a word holding a letter before a PR or PO sign:
  - **the old table's break before the sign, gone** (a `+` in URLs and a chemical formula, `$` after `=` or `<`, `°`
    after a letter): the word is now set whole at a space or after a hyphen (3942, 5936, 8695, 9888, 9919, 11398), or,
    wider than its line, put on a line of its own or broken at the edge (4994, 5253, 6251, 7639, 12723);
  - **the emergency break kept off a suppressed per-cent or backslash join**, a character early: URLs' `%20` (1219,
    5253, 7639, 7923) and 12301's narrow category column, now broken at the edge as Word's round breaks them.
  - Page counts all unchanged. In 4994, 6251 and 12723 (both corpora) a line crosses a page boundary: the token takes a
    line more or less.
  - Whether each is Word's is the gate's to score: dx17-lb24-w2's rules say so for every shape but the whole word
    moved to its own line, which is Word mode's measured first step (`fop/CR-031`; the emergency break's javadoc).

## 6. Not addressed

- **The rest of the table's age.** FOP's classes and pair table are from before Unicode 9.0 throughout (no HL, CJ, RI,
  ZWJ, EB, EM; LB25's newer form; LB30's brackets). Only LB24's half that Word measured is changed.
- **The pair-table hook's javadoc and README row** say "Unicode 8.0 made HY x NU a direct break". UAX #14 still keeps
  HY × NU (LB25); Word's break after a hyphen before a digit is Word's, not a later Unicode's. Found here, not
  changed by this CR.
- **docx4j's documents:** `word-layout-rules.md` §4.3's "Word breaks between a letter and a dollar sign" is docx4j's
  to correct (docx4j-76 will, on this CR's result).

## 7. Drop and gate

**Drop r112:** `~/fop-renderers/r112-CR-070-cf337f2d0/`, built from branch `CR-070-letter-before-prefix-postfix` at
cf337f2d0, cut from `2.12-docx4j.4` at 433edd4c0 (r111's code, `2.12-docx4j.3`'s release, and the docs since).
- **The jars** (all three this build's, `2.12-docx4j.4-SNAPSHOT`):
  - core sha256 f1e47a6d57d4e9e7cfe90088564b93ce4b91a310a5245baa988190ff07359516;
  - util 603585da0445eea1aa93772a8fe54453a2fed6a842be7bfd4eb827696ab7b541 and events
    2addc6e9dbdb958f2d26c211ea9e7ab0cc5c12313950d3d23c7c5af6d5ca55bf, equal to r111's entry for entry but their
    `maven/` poms (the version).
- **Against r111** only `LineBreakUtils`, `WordLineLayoutManager` and `WordBreakOpportunities` differ, and the
  manifest's version; in bytecode only `LineBreakUtils`' two cells (§5).

**Measured on r112:**
- **CI's command:** 4351 tests, 0 failures; checkstyle 0; spotbugs 0.
- **Word's round dx17-lb24-w2** 197 of 207 cells, r111's 96; the JIRA's example as the fix says; the corpus 540 of 556
  the same, the 16 read (§5).
- **Upstream:** `FOP-lb24-letter-prefix-postfix` (fac941b0f) on Apache `main` deadc1c7e: fop-core 3734 tests, 0
  failures, checkstyle 0; the test fails on `main` without the fix.

A pass would be:
- dx17-lb24-w2's B, D, E, G and I at Word's lines wherever docx4j's cell measure is not the knife edge (all but 650
  twips; C at 1150 the same edge); and w1's "Ab Abcd$" at Word's "Ab" / "Abcd$";
- real 4801 and 6298 keeping "$table.temps_ligne" / "$" (the edge's break);
- the movers those of §5, read against Word before calling a loss; every other document unchanged; event counts equal
  but for overflow warnings, which may move only where a word is now set whole or broken at the edge.

Handed to docx4j-76 for the gate against b613 (docx4j `VERSION_17_3_9` at a0a5cb735 on `2.12-docx4j.3`; not b614, a
reverted trial).

**Gated PASS 2026-12-08** by docx4j-76 on drop r112: b615 against b613, the scoreboards naming
`2.12-docx4j.4-SNAPSHOT` and `2.12-docx4j.3`, no aggregate jar on the classpath.
- **Movers:** 14, all gains, +57 lines; §5's list, page counts unchanged. real 1219 +2, 5253 +5; real2 7639 +2, 9888
  +2, 8695 +2; real3 4994 +5, 9919 +11, 3942 +3, 6251 +5, 5936 +2, 12301 +9 (the backslash column), 12723 +3; real-c2
  3942 +3, 12723 +3.
- **Events:** every count equal, overflow warnings included. The probes' scoreboard and every corpus's classes file
  byte for byte b613's.
- **The templates:** real 4801 and 6298 keep "$table.temps_ligne" / "$", at y 115.88 and 127.38 as on b613 (Word's
  115.73 and 127.25).
- **Word's rounds on r112** (docx4j-76's reading, cell by cell): w1 111 of 111 cells as Word's; w2 at Word's lines but
  the nine cases at 650 twips and C at 1150, the knife-edge cells of §5.
- **b615 on r112 is the fork's baseline.**

**Merged** to `2.12-docx4j.4` by fast-forward at ca18f841b on 2026-12-08, on Jason's word ("merge"). The merged head's
unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set) has jars equal to r112's,
entry for entry.

## 8. Tools

`~/fop-session-tools/2026-12-08-cr070/` (local):
- `topdf.sh`: `Docx4J.toPDF` through the round-9 harness, on a classpath file (`cp-r111.txt`, `cp-r112.txt`);
- `cmpprobe.py`: a render's cells against Word's lines of dx17-lb24-w2 (`probe/word-raw.txt`, docx4j-76's `raw.txt`);
- `probe/`: the probe's docx (docx4j-76's `lb24-wide-probe.docx`), r111's and r112's PDFs;
- the corpus: `~/fop-session-tools/2026-11-18-cr050/corpus/run112.sh`, `cmp112.py`; `out112/` for the next drop.

## 9. Follow-up: Word mode's backslash and per-cent rules retired

Ordered by Jason here on 2026-12-08, with the merge: "if you are sure nothing in docx4j uses the two old Word-mode rules
for a backslash and % after a letter, then let's delete them".

- **Checked first:** docx4j reaches `WordBreakOpportunities` by one MethodHandle, to `breakBefore` alone
  (`org.docx4j.convert.out.fo.BreakOpportunities`); no Java file on docx4j's `VERSION_17_3_8` or `VERSION_17_3_9`
  names `noBreakBetween` or `noBreakBeforePerCent`, and Enterprise names them only in its register's notes. docx4j's
  poms are the only consumers of the fork among the local repositories. docx4j-76 said the same from its side.
- **Retired:** `noBreakBetween`'s letter-and-backslash clause, `noBreakBeforePerCent` and the private `isLetter` they
  shared. `noBreakBetween` keeps its signature and the solidus rule (`noBreakAfter`), which
  `WordLineLayoutManager.suppressWordBreaks` and `breakBefore` still apply.
- **Why it changes nothing:** since §3 FOP's text managers offer no break between a letter (AL, and what LB1 resolves
  to AL) and a PR or PO sign, so neither clause had a penalty to make infinite, nor a break to refuse in `breakBefore`.
- **Tests:** `WordBreakOpportunitiesTestCase` asserts the units the table now gives (`VAT%`, `VAT°`, a space before
  the sign still a break) where it asserted the predicates.

**Built** on branch `CR-070-retire-word-rules`, cut from `2.12-docx4j.4` at a202f7b33 (CR-070's merge record), code
bb7078096. **Drop r113:** `~/fop-renderers/r113-CR-070-bb7078096/`, core sha256
8197d7d95821de3a43e24fbadb0a4fc0846fc6f6801b53bf1d098c36855aebaf; util and events are r112's files, the build's equal to
them entry for entry.
- **Against r112:** in bytecode `WordBreakOpportunities` loses `noBreakBeforePerCent` and `isLetter` and nothing else
  changes; `WordLineLayoutManager` differs in line numbers only (javadoc).
- **CI's command:** 4351 tests, 0 failures; checkstyle 0; spotbugs 0.
- **The corpus:** r113 against r112 on the fork's 556 documents, every render exiting 0: all 556 the same
  (`corpus/run113.sh`, `cmp113.py`; `out113/` for the next drop).
- **Word's round dx17-lb24-w2:** r113's text the same as r112's, 197 of 207 cells.

Not gated: the output is r112's, which b615 gated. The merge, a fast-forward of `2.12-docx4j.4`, is Jason's.

**Merged 2026-12-08** to `2.12-docx4j.4` by fast-forward to f1038666f, on Jason's word ("yes", to merging without
a gate); unreleased. The merged head's unsigned release build has jars equal to r113's, entry for entry.
