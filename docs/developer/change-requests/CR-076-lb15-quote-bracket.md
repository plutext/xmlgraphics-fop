# CR-076: A line breaks at the space between a closing quotation mark and an opening bracket (UAX #14's LB15)

- **Status:** BUILT on branch `CR-076-lb15-quote-bracket`, cut from `2.12-docx4j.4` at af53d1102; not gated, not
  merged.
  - Ordered: by Jason here on 2026-12-09 ("order the item 109 table fix, if docx4j-76 agrees"). docx4j-76 agreed the
    same day to form (b) of §3, the table and the quotation mark's direction.
- **Serves:** Enterprise CR-001 §6.6 item 109: "family” (p. 133)" kept on one line, so the line broke before
  `family”`, where Word breaks at the space after the quotation mark (ndb 547e741fe3, 26 lines).
- **Capability:** none. docx4j writes nothing new and has no workaround.
- **Upstream:** Apache's. JIRA drafted, not filed (`docs/upstream/lb15-quote-bracket.txt`); branch
  `FOP-lb15-quote-bracket` in `../fop-upstream-wt`, local (§7). Filing, the push and the pull request are Jason's.
- **Registry:** `fop/CR-076`, in_progress.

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

Word mode adds nothing for quotation marks. Its pair-table changes (`WordBreakOpportunities.applyWordPairTable`: HY x NU,
the space before , . : ; ? !) do not touch QU or OP.

## 3. The fix

Two forms were put to docx4j-76 (2026-12-09):
- **(a) the table only:** QU x OP an indirect break. The table has one class, QU, for both directions, so this would
  also break the space after an initial quotation mark, which LB15a forbids. This was docx4j-76's reason for not
  using the `pair-table` hook as a workaround.
- **(b) the table and the mark's direction:** as (a), and `LineBreakStatus` keeps the break prohibited after an initial
  quotation mark that opens a quotation. That is 15.1's answer for this pair.

docx4j-76 agreed to (b). As built:
- **The table:** QU x OP is `%`, an indirect break (a break only across a space), in `LineBreakPairTable.txt` and in
  `LineBreakUtils.PAIR_TABLE`'s QU row (the 27th cell, 4 to 1). Both modes: the table is FOP's.
  - **Edited by hand in both,** as fop/CR-070 did for LB24: regenerating `LineBreakUtils` reads current Unicode data,
    which would change many characters' classes. The generated file's change notice and a comment at the table say so.
- **The direction (`LineBreakStatus.nextChar`):** whenever a character other than a space or a combining mark is read,
  the status notes whether it is an initial quotation mark that opens a quotation: class QU, general category Pi
  (`Character.INITIAL_QUOTE_PUNCTUATION`: “ ‘ « ‹ ‛ ‟), and LB15a's context before it (the start of the text, or a
  space, a mandatory break, OP, QU, GL or ZW; `opensQuotation`). Where the table's indirect break would be taken for
  QU x OP after such a mark, it is prohibited instead.
  - The context matters for German, which closes a quotation with “ (Pi) after a letter: „Zitat“ (S. 133) breaks at
    the space, as 15.1 has it. Without it, every Pi mark would keep the bracket.
  - `reset()` leaves the note alone. It is read only while the left class is QU, which the same character sets, and
    `nextChar` itself resets after a mandatory break, after the note is taken.
- **What breaks now:** the space after a final mark (” ’ » ›) and after a straight one (" ', neither Pi nor Pf), before
  an opening bracket. **What doesn't:** the space after an initial mark that opens a quotation; a mark directly
  against the bracket.
- **Only this pair changes.** LB15a's other effect (no break after an initial mark's space before anything, such as «
  texte » with plain spaces) and LB15b's are not taken: FOP's table breaks there as before, and Word is unmeasured.
- **Word mode:** `WordBreakOpportunities.breakBefore`, which docx4j's autofit column sizer calls, reads the same status,
  so a column's minimum for `family” (p.` is now its widest part, `family”`, not the whole.

## 4. Tests

- **`LineBreakStatusTestCase.testQuotationMarkBeforeBracket`** (Apache's test class; the upstream test): the break
  actions for a final, a straight and a single final mark before a bracket ("a” (b", "a\" (b", "a’ [b"), the ndb's
  "child!” (M12-6)", two spaces, a mark against the bracket, an initial mark at the start, after a space (“ and «), after
  a bracket and after a leading space, and German's closing “ after a letter.
- **`LineBreakStatusTestCase.testNextChar`:** Apache's expectation for `' (In Quotes) '` moves at its third character:
  the straight apostrophe, neither initial nor final, now breaks at the space before the bracket (15.1's reading). It
  pinned LB15 as it stood.
- **`QuoteBeforeBracketTestCase`** (Courier 12pt, 13 characters to a 100pt cell):
  - "aaaa bbbbb” (p. 133)" is set "aaaa bbbbb”" / "(p. 133)" in Word mode and in FOP's own layout; was "aaaa" /
    "bbbbb” (p." / "133)";
  - the same with a straight mark;
  - after an initial mark, “ or «, the mark goes down with the bracket's word: "aaaa bbbbb" / "“ (p. 1)".
- **Without the fix,** `testQuotationMarkBeforeBracket`, `testNextChar` (with its new expectation) and three of
  `QuoteBeforeBracketTestCase`'s four fail. **With the table alone, form (a),** `testQuotationMarkBeforeBracket` and
  `anInitialQuotationMarkKeepsTheBracket` fail ("aaaa bbbbb “" / "(p. 1)").

## 5. Measurements

To come with the drop (§7): CI's command; the corpus on r7910 against r119's baseline; the bytecode against r119.

## 6. Not addressed

- **The rest of LB15a and LB15b.** See §3: only QU x OP changes.
- **The rest of the table's age.** FOP's classes and pair table are older still (fop/CR-070 §6). Unicode 16.0's LB19
  and LB19a (quotation marks in East Asian context) are not taken either.
- **Word after an initial quotation mark is unmeasured.** docx4j-76 will add `“ (`, with and without the space, and `«
  (` at a line's end to the next Word round it puts to Jason, after gold-f3. If Word differs from 15.1 there,
  `LineBreakStatus.opensQuotation` and the note it feeds are the one place to change.

## 7. Drop and gate

To come.
