# CR-076: A line breaks at the space between a closing quotation mark and an opening bracket (UAX #14's LB15)

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 6cc0ccd85 on 2026-12-09, with fop/CR-077 stacked on it, on Jason's word ("merge
  CR-076 and CR-077 into 2.12-docx4j.4"), after docx4j-76's gate on drop r121 (x644, §7). Built on branch
  `CR-076-lb15-quote-bracket`, cut from `2.12-docx4j.4` at af53d1102.
  - Ordered: by Jason here on 2026-12-09 ("order the item 109 table fix, if docx4j-76 agrees"). docx4j-76 agreed the
    same day to form (b) of §3; Word's round gold-f4 then measured Word's rule, form (a), which r121 has (§3.1).
- **Serves:** Enterprise CR-001 §6.6 item 109: "family” (p. 133)" kept on one line, so the line broke before
  `family”`, where Word breaks at the space after the quotation mark (ndb 547e741fe3, 26 lines). Form (a), Word's
  rule: a break at the space after any quotation mark before an opening bracket.
- **Capability:** none. docx4j writes nothing new and has no workaround.
- **Upstream:** Apache's. JIRA drafted, not filed (`docs/upstream/lb15-quote-bracket.txt`); branch
  `FOP-lb15-quote-bracket` in `../fop-upstream-wt`, local (§7). Filing, the push and the pull request are Jason's.
- **Registry:** `fop/CR-076`, done.

## 1. The failure

docx4j-76's ndb2 triage (the bench cut on n643, docx4j d1db5dc9e on r119; `~/fidelity-ndb/triage/ndb2-part-A.md`,
rank 20), ndb 547e741fe3, mode 15, Times New Roman 12:
- **Word** breaks at the space between a closing quotation mark (U+201D) and an opening bracket. On p2, "...and his or
  her family” / (p. 133)", the line to the quote 445.24pt in a 454.20pt measure; on p9, "child!” / (M12-6)", the same at
  435.52pt.
- **The fork** keeps `family” (p.` together, a 461pt unit, so the line breaks before `family”` and the paragraph takes
  a line more: 26 lines, 5 directly and 21 pushed over the page feet from p9 to p17.

## 2. The cause

Apache's. FOP's line-break pair table (`fop-core/src/main/codegen/unicode/data/LineBreakPairTable.txt`, and the
`LineBreakUtils.PAIR_TABLE` generated from it) has QU x OP as `^`, a break prohibited even across spaces. That is UAX
#14's LB15, "Do not break within ‘”[’, even with intervening spaces", `QU SP* × OP`, as it stood before Unicode 15.1.

Unicode 15.1 (UAX #14 revision 51) replaced LB15 with LB15a to LB15d:
- **LB15a:** `(sot | BK | CR | LF | NL | OP | QU | GL | SP | ZW) [\p{Pi}&QU] SP* ×`: no break in the spaces after an
  initial quotation mark that opens a quotation.
- **LB15b:** `× [\p{Pf}&QU] (SP | GL | WJ | CL | QU | CP | EX | IS | SY | BK | CR | LF | NL | ZW | eot)`: no break
  before a final quotation mark that closes one.
- **LB15c and LB15d:** a break at a space before IS NU; no break before IS otherwise.

So under 15.1 the space after a final quotation mark (”) is a break before an opening bracket (LB18), the space after
an initial one (“) is not (LB15a), and a quotation mark directly against the bracket still is not (LB19, `QU ×`).
Apache `main` has the old table too.

Word mode adds nothing for quotation marks. Its pair-table changes (`WordBreakOpportunities.applyWordPairTable`: HY x
NU, the space before , . : ; ? !) do not touch QU or OP.

## 3. The fix

Two forms were put to docx4j-76 (2026-12-09):
- **(a) the table only:** QU x OP an indirect break. The table has one class, QU, for both directions, so this would
  also break the space after an initial quotation mark, which LB15a forbids. This was docx4j-76's reason for not
  using the `pair-table` hook as a workaround.
- **(b) the table and the mark's direction:** as (a), and `LineBreakStatus` keeps the break prohibited after an initial
  quotation mark that opens a quotation. That is 15.1's answer for this pair.

docx4j-76 agreed to (b), and r120 was built with it (§3.2). **Word's round gold-f4 then showed Word breaks after an
initial mark that follows a space too** (§3.1), so the fork takes (a) from r121, Word's rule, and the upstream branch
keeps (b), Unicode's.

### 3.1 As built from r121: the table only, Word's rule

docx4j-76's round gold-f4 (Word 20440, 2026-12-09; `~/claude-scratch-archive/docx4j/gold-f4-results/`, probe
`linebreak-quote-bracket`): eight shapes, each at eight widths where the mark fits line 1 and ` (p.` doesn't. Word
breaks at the space after the mark and keeps it on line 1 in all of them:
- Q1 `family” (p.` (Pf), Q2 `family" (p.` (straight), Q3 `family“ (p.` (Pi after a letter), Q6 `family» (p.` (Pf);
- **Q4 `family “ (p.` and Q5 `family « (p.`: a Pi mark after a space, LB15a's own context.** Word ends line 1 with
  `family “` and `family «`; r120 would have ended it with `family`.
- Against the bracket, `family”(p.` and `family “(p.`, Word keeps them together, as FOP does.

So Word's rule is `QU SP ÷ OP` for every quotation mark. As built from r121:
- **The table:** QU x OP is `%`, an indirect break (a break only across a space), in `LineBreakPairTable.txt` and in
  `LineBreakUtils.PAIR_TABLE`'s QU row (the 27th cell, 4 to 1). Both modes: the table is FOP's.
  - **Edited by hand in both,** as fop/CR-070 did for LB24: regenerating `LineBreakUtils` reads current Unicode data,
    which would change many characters' classes. The generated file's change notice and a comment at the table say so.
- **`LineBreakStatus` is Apache's again;** r120's direction check is gone.
- **The fork departs from Unicode 15.1 here, in both modes:** LB15a would keep the space after a Pi mark that opens a
  quotation. FOP's own layout follows Word's rule as Word mode does, as fop/CR-070's table change serves both. The
  upstream branch has 15.1's rule, (b) (§7).

### 3.2 r120: the table and the quotation mark's direction (superseded)

- **The direction (`LineBreakStatus.nextChar`):** whenever a character other than a space or a combining mark is read,
  the status notes whether it is an initial quotation mark that opens a quotation: class QU, general category Pi
  (`Character.INITIAL_QUOTE_PUNCTUATION`: “ ‘ « ‹ ‛ ‟), and LB15a's context before it (the start of the text, or a
  space, a mandatory break, OP, QU, GL or ZW; `opensQuotation`). Where the table's indirect break would be taken for
  QU x OP after such a mark, it is prohibited instead.
  - The context matters for German, which closes a quotation with “ (Pi) after a letter: „Zitat“ (S. 133) breaks at
    the space, as 15.1 has it. Without it, every Pi mark would keep the bracket.
  - `reset()` leaves the note alone. It is read only while the left class is QU, which the same character sets, and
    `nextChar` itself resets after a mandatory break, after the note is taken.
- **What broke:** the space after a final mark (” ’ » ›) and after a straight one (" ', neither Pi nor Pf), before
  an opening bracket. **What didn't:** the space after an initial mark that opens a quotation; a mark directly
  against the bracket.

In both forms:
- **Only this pair changes.** LB15a's other effect (no break after an initial mark's space before anything, such as «
  texte » with plain spaces) and LB15b's are not taken: FOP's table breaks there as before.
- **Word mode:** `WordBreakOpportunities.breakBefore`, which docx4j's autofit column sizer calls, reads the same status,
  so a column's minimum for `family” (p.` is now its widest part, `family”`, not the whole.

## 4. Tests

As of r121:
- **`LineBreakStatusTestCase.testQuotationMarkBeforeBracket`** (Apache's test class): the break actions for a final, a
  straight and a single final mark before a bracket ("a” (b", "a\" (b", "a’ [b"), the ndb's "child!” (M12-6)", two
  spaces, a mark against the bracket; an initial mark at the start, after a space (“ and «), after a bracket and after
  a letter, and German's closing “ after „: all a break at the space; an initial mark against the bracket, none.
- **`LineBreakStatusTestCase.testNextChar`:** Apache's expectation for `' (In Quotes) '` moves at its third character:
  the straight apostrophe now breaks at the space before the bracket. It pinned LB15 as it stood.
- **`QuoteBeforeBracketTestCase`** (Courier 12pt, 13 characters to a 100pt cell), gold-f4's shapes:
  - "aaaa bbbbb” (p. 133)" is set "aaaa bbbbb”" / "(p. 133)" in Word mode and in FOP's own layout; was "aaaa" /
    "bbbbb” (p." / "133)";
  - the same with a straight mark, an initial mark after a letter (Q3) and a closing guillemet (Q6);
  - after an initial mark that follows a space, “ or « (Q4, Q5): "aaaa bbbbb “" / "(p. 1)".
- **r120's tests** asserted 15.1's LB15a for Q4 and Q5 ("aaaa bbbbb" / "“ (p. 1)"); gold-f4 measured Word the other way.
  The upstream branch keeps them (§7).

## 5. Measurements

### 5.1 On r121

- **ndb 547e741fe3** on r7910: line for line r120's, 719 lines on Word's page (r119 693, Word 730).
- **The corpus:** r121 against r119 on r7910 (fs9, mutool 1.23.10): every render exits 0; 523 the same, 33 differ, the
  same documents in the same classes as r120's (§5.2). r121 against r120: 554 the same; the other two, 5361 and 11875,
  differ in their time fields alone, the runs half an hour apart. No corpus document has an initial mark after a space
  before a bracket, the one shape r120 and r121 set apart. So §5.2's reading of the movers against Word holds for r121.
- **Bytecode against r119:** core differs in `LineBreakUtils` alone; util and events are r119's files.
- **CI's command:** 4386 tests, 0 failures; checkstyle 0; spotbugs 0.

### 5.2 On r120 (form (b), superseded)

On r120 (§7):
- **ndb 547e741fe3** through the fs9 harness on r7910, against Word's golden (18 pages in all three): lines on Word's
  page 693 on r119, 719 on r120, of Word's 730. That is +26, item 109's count. The two breaks are Word's: p2 "...his
  or her family”" / "(p. 133)", p9 "...He is a normal child!”" / "(M12-6)"; p9's paragraph takes a line less, and the
  line it frees pulls p10's first line back.
- **The corpus:** r120 against r119 on the fork's 556 documents, both on r7910 (harness fs9, docx4j d63e58438, TZ UTC,
  en_US; `cmpfs9.py`, mutool 1.23.10). Every render exits 0, 556 PDFs a side. 523 are the same; 33 differ.
  - **16 in dates alone,** the 12 documents with date and time fields (the known third difference; r119 ran on 8
    December UTC, r120 on 9 December): 13749, 278, 5075 and 12723 in two corpora each, 13886, 2860, 14350, 11875,
    719, 6156, 11256, 5361.
  - **17 at a quotation mark before a bracket,** 13 documents (3959, 6541, 7320 and 12672 in two corpora each; 13459,
    9919, 11398, 5554, 13118, 7639, 12284, 6416, 6293). Each changed line group either ends a line at the mark and opens
    the next with the bracket, or is the rest of such a paragraph re-flowing. They are straight marks ('left'),
    single and double curly ones (‘place’, ”), » in Russian and ” after „ in Romanian.
  - **Page counts:** unchanged in all 33.
- **Against Word's goldens** (`wordcheck.py`, each changed group's lines, stripped, looked up in Word's lines): 28
  groups, 25 closer to Word (more of the new lines are Word's), 0 further, 3 neither.
  - Two of the three are 7320's justified paragraph in two corpora: its new lines are both Word's, and its old
    stretched line read as fragments.
  - The third is 13459 (real-c2): "‘Acknowledge All’" is now on the first line, as in Word. But Word also keeps the
    "(" there and breaks before an inline picture after it, a break FOP doesn't offer. That's not this CR's.
- **Bytecode against r119:** core differs in `LineBreakStatus` and `LineBreakUtils` alone; util and events are r119's
  files.
- **CI's command:** 4385 tests, 0 failures; checkstyle 0; spotbugs 0.
- **Upstream:** `FOP-lb15-quote-bracket` (7c4b6a3a5) on Apache `main` deadc1c7e: fop-core 3734 tests, 0 failures,
  checkstyle 0. On `main` without the fix `testQuotationMarkBeforeBracket` and `testNextChar`'s moved expectation fail.
  The worktree's `fop-core/target/classes` hold `main`'s line-break classes after that check; rebuild before using
  them.

## 6. Not addressed

- **The rest of LB15a and LB15b.** See §3: only QU x OP changes.
- **The rest of the table's age.** FOP's classes and pair table are older still (fop/CR-070 §6). Unicode 16.0's LB19
  and LB19a (quotation marks in East Asian context) are not taken either.
- **Unicode 15.1's LB15a, in the fork.** Word breaks where LB15a would not (§3.1), so the fork follows Word; FOP's own
  layout in the fork does too.

## 7. Drop and gate

**Drop r121** (form (a), §3.1): `~/fop-renderers/r121-CR-076-4f5c1514c/`, built from branch
`CR-076-lb15-quote-bracket` at 4f5c1514c; on r7910 at `~/cp/r121/`, its classpath `~/fork/fs9/cp-fs9-r121.txt`.
- **The jars:** core sha256 b615ba6929751f23285810dc7b8edc3ae44981895c3e83e75244f6a71154a752; util and events r119's
  files (603585da..., 2addc6e9...).
- **Measured:** §5.1. On r7910: `~/fork/fs9/r121/`, `cmp-r119-r121.txt`, `cmp-r120-r121.txt`, `one-547e/r121/`.
- **Handed to docx4j-76** for the gate against x641 on r119, in place of r120. Its pass: r120's below, and gold-f4's
  Q4 and Q5 shapes broken as Word breaks them.

**GATED PASS 2026-12-09** by docx4j-76 on r7910: x644 (fs15, docx4j d1db5dc9e, on r121) against x643 (the same classes
on r119), the full run, long documents included.
- **The four corpora:** 14 movers, all up, +112 lines (3959, 5554, 11398, 7639, 13118, 12672, 12284, 6293, 7320, 6416,
  9919, some in two corpora); no page change, no new error.
- **The 364 probes:** 0 movers. **FOP events:** equal per document in every corpus.
- **The ndb cut** (n644 against n643): 547e741fe3 692 to 718 matched lines (Word 730), 18 pages as Word; b7f325bd51
  +2, 42148810f2 +2, 246c7fcf50 +3. dd9c48af48 -6, 714166b02d -1 and badc3ff7cc -1 are not this change's: rendered
  alone, r119 and r121 give them identical lines and scores, the full runs' scores differ by run order (docx4j's side,
  docx4j-76 chasing it).
- **gold-f4's quote probe on r121:** all 72 paragraphs end line 1 where Word does (r119 24 of 72).
- **x643 and x644 are the fork's baselines.** The merge, a fast-forward of `2.12-docx4j.4`, is Jason's.

**Merged** to `2.12-docx4j.4` by fast-forward at 6cc0ccd85 on 2026-12-09, with fop/CR-077 stacked on it, on Jason's
word ("merge CR-076 and CR-077 into 2.12-docx4j.4"). The merged head's unsigned release build (`-Prelease clean verify
-DskipTests -Dgpg.skip=true`) has jars equal to r123's, entry for entry, which carries this CR's code as r121 did.

**The upstream branch** `FOP-lb15-quote-bracket` (7c4b6a3a5) keeps r120's form (b), Unicode 15.1's LB15a: Apache
follows UAX #14, and the fork carries Word's departure. Whether the pull request carries (b), or (a) with Word's
reading, is Jason's when he files.

**Drop r120 (superseded):** `~/fop-renderers/r120-CR-076-1228bc5f2/`, built from branch `CR-076-lb15-quote-bracket`
at 1228bc5f2; on r7910 at `~/cp/r120/`, its classpath `~/fork/fs9/cp-fs9-r120.txt`.
- **The jars:** core sha256 23670c5a8704f83d2fefb170336fc3af1d6af7a0ef559449d36ce5e12b23a75b; util and events r119's
  files (603585da..., 2addc6e9...), this build's equal to them entry for entry.
- **Measured:** §5.2.
- **Tools:** `~/fop-session-tools/harness-fs9/` (`runall.sh`, `cmpfs9.py`, `qbclass.py`, `wordcheck.py`); on r7910,
  `~/fork/fs9/r120/`, `cmp-r119-r120.txt`, `qb-r119-r120.txt`, `wordcheck-r120.txt`, and `one-547e/`.

A pass would be:
- 547e741fe3 at Word's breaks on p2 and p9, its lines on Word's page up;
- the movers those of §5, each a break at the space between a quotation mark and an opening bracket or its paragraph's
  re-flow, read against Word before calling a loss;
- every other document unchanged; event counts equal but for overflow warnings, which may move only where such a
  line is now broken.

Handed to docx4j-76 for the gate against x641 on r119 (docx4j b8c7e0d6c).
