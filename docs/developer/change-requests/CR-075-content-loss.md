# CR-075: contentLoss, Word's losses kept or not, and logged either way

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 9292d5ea5 on 2026-12-09, on Jason's word ("merge CR-075 into 2.12-docx4j.4"), after
  docx4j-76's gate on drop r119 (x640 and x641 on r7910, §6). Built on branch `CR-075-content-loss`, cut from
  `2.12-docx4j.4` at a43ca265f (code 18b3803f4), on Jason's word ("yes, build CR-075").
  - Asked for by Jason here on 2026-12-09, answering gold-w7's mode-14 giant row: "what if we had a PDF ContentLoss
    property which defaults to LikeWord? ... Users would be encouraged to set the ContentLoss property to retain
    content". Then, to the draft and its merge order: "yes, and please log whenever the contentLoss property is
    triggered either way, either we're warning that content was lost, or that the PDF will differ from Word."
- **Serves:** Enterprise CR-001 §6.6 item 108's last reading (Word's round gold-w7): a `w:cantSplit` row taller than
  the page at mode 14. It would serve, later, any other place where Word loses content and the fork has to choose.
- **Capability:** `kept-row-overflow`, the 43rd, for docx4j's per-rule flag (§3.2).
- **Upstream:** none; Word mode is the fork's.
- **Registry:** `fop/CR-075`, done.

## 1. The question

Word's round gold-w7 (docx4j-76, 2026-12-08; table-cantsplit-taller-than-page and -compat14) has a `w:cantSplit` row
taller than the page body (60 lines against 49), with no header.

- **In both modes** Word moves the row to a fresh page rather than start it in the room left.
- **At mode 15** Word divides it at the foot: 49 lines, then 11.
- **At mode 14** Word never divides it. Lines 51 to 55 are in the bottom margin (line 55's baseline 1.9pt above the
  paper's edge), and lines 56 to 60 are in no PDF at all: Word loses them. The next row opens the next page.

fop/CR-074 divides such a row in both modes after moving it, so mode 15 is Word's and mode 14 keeps the content. At
mode 14 the pages after the row then differ from Word's: Word's next row opens a fresh page, and ours follows the
row's last 11 lines.

Jason's rule: a property chooses between the two, defaulting to Word's way. It is general, not one per case, so a user
who wants no content lost sets one switch. And it is logged whichever way it goes.

## 2. The property

`docx4j.convert.out.fo.wordLayout.contentLoss`, one of:

- **`word`** (the default): lose content where Word loses it, so the pages after it stay Word's.
- **`keep`**: never lose content where Word would; split it, or draw past an edge, instead, though the PDF then differs
  from Word's there.

It is read through `WordLayoutSettings`, like every other Word-mode setting. docx4j passes its
`docx4j.convert.out.fo.wordLayout.*` properties as they are, so docx4j writes nothing for the property itself. An
unreadable value counts as the default and is logged once.

Each rule that consults it fires one of two events, a WARN either way (`BlockLevelEventProducer`):

- `wordContentLost(source, rule, detail, loc)`: "Content is lost as Word loses it ({rule}: {detail}); set
  docx4j.convert.out.fo.wordLayout.contentLoss=keep to keep it."
- `wordContentKept(source, rule, detail, loc)`: "Content Word would lose is kept ({rule}: {detail}); the PDF differs from
  Word's from here."

Both are FOP events, so docx4j's gates count them with the others and a user's event listener sees them. They are
generic, a rule's name and its detail as their arguments, so a later rule needs no new event.

## 3. The first rule: a kept row taller than the page, below mode 15

### 3.1 In the fork

- **Where:** `WordFlowLayoutManager.boundKeepChains`, the place fop/CR-074 made. A chain made only of breaks inside a
  row kept together is bounded only where the row's own height exceeds the page. That is this case.
- **Without docx4j's flag** (§3.2), or at mode 15 where docx4j writes none: as fop/CR-074, the row divides and no event
  fires. Word divides it too.
- **With the flag, `contentLoss=word`:** the row is not bounded. It stays whole, and FOP has already moved it to a fresh
  page, as Word does. It is set past the foot and the paper's edge, and the next row opens the next page.
  `wordContentLost` fires with rule `cantSplit row taller than the page` and the row's height against the body's.
  - FOP draws the lines past the paper's edge where Word leaves them out. They are invisible on the page but still in
    the content stream, so they can be selected and extracted.
- **With the flag, `contentLoss=keep`:** the row is bounded and divides, as fop/CR-074. `wordContentKept` fires.

Files: `WordFlowLayoutManager.java`, `word/WordLayoutSettings.java`, `word/WordLayoutElementMapping.java`,
`BlockLevelEventProducer.java` and its message XML, `docx4j/Docx4jFop.java`, the README's rows.

### 3.2 From docx4j

A per-rule flag on `fo:root`, `docx4j:kept-row-overflow="true"`, meaning "Word's rule applies here". This was agreed
with docx4j-76 on 2026-12-09, in the form of `tab-past-cell="true"`.

- **When:** docx4j writes it below compatibility mode 15, the condition of `space-shrink` and `tab-past-cell`, and only
  where the renderer has the capability `kept-row-overflow`. It is a few lines in `WordLayoutFixups.lineBoxAttributes`.
- **Not the value:** `word` or `keep` comes from the property alone. docx4j forwards every
  `docx4j.convert.out.fo.wordLayout.*` key by its full name, a system property winning over docx4j.properties, and
  does not decide the value itself.
- **Measured:** mode 14 only (gold-w7). Mode 12, and 11 and below, are unmeasured for this rule. In gold-w6 mode 12
  equalled mode 14 in every reading, one legacy table layout behind both. docx4j-76 offers
  table-cantsplit-taller-than-page-compat12 for the next Word round, on Jason's word.
- **Until a renderer that defines the name is on Central,** docx4j carries the string itself, as 7203f34a5 does for
  `wp-justification`.

### 3.3 As built (2026-12-09)

As §2 to §3.2. In addition:
- **Decided once a row.** A kept row's chain under the flag is decided once, where it ends. The mid-chain bound that
  fop/CR-074 applies to a row taller than the page is held back for it, so that `word` can leave the whole row
  unbounded.
- **Logged once a row.** A restart reads the flow's list again, so each row is reported once, keyed by its table's FO
  and its index (`TableHFPenaltyPosition.keptRowIndex`, `TableContentLayoutManager.keptRowKey`). The flow manager keeps
  the rows it has reported.
- **The event's detail** names the row and its height against the page's, and under `word` how much of it runs past the
  page's foot. Its locator is the table's.
- **Where it shows:** on the plain shape (a 60-line kept row on a 49-line page), `word` puts lines 1 to 55 on the paper
  and 56 to 60 past its edge, as in Word, with the next row on the next page.

## 4. Tests

- A 60-line kept row on a 49-line page, the flag written:
  - `contentLoss=word`: the row whole on a fresh page, the next row on the next page, one `wordContentLost`;
  - `contentLoss=keep`: divided 49 and 11, one `wordContentKept`;
  - an unreadable value: as `word`, logged once.
- The flag not written: divided, no event.
- A kept row that fits the page: no event either way.
- Word's gold-w7 probes through docx4j, once docx4j writes the flag: mode 14 at Word's pages under `word`, with one
  warning; mode 15 as now.

As built, `ContentLossTestCase` (Word mode, the area tree's lines by page, the wordContent events):
- the default: row 1's 60 lines on p2, row 2 on p3, one `wordContentLost`;
- `keep`: 49 and 11, one `wordContentKept`;
- `wide`: as the default;
- no flag: divided, no event;
- a 40-line kept row: no event.

Three of the five fail without the change; the other two pass either way. `Docx4jHooksTestCase`: 43 capabilities.
CI's command: 4380 tests, 0 failures; checkstyle 0; spotbugs 0.

## 5. Size

About half a day in the fork, and docx4j's flag behind its capability. The gate is docx4j-76's: gold-w7 at mode 14
under the default, the corpora unmoved, and the events counted.

## 6. Drop and gate

**Drop r119:** `~/fop-renderers/r119-CR-075-18b3803f4/`, core sha256
932e790321967106f6f35c089188bb875c8df38d91af7eb8c44da95a005e6107; util and events are r118's files. Its event model
carries the two events.

**The corpus against r118** (06:49:48 to 07:08:22 on 2026-12-09, every render exiting 0; `corpus/run119.sh`,
`cmp119.py`): all 556 the same. No corpus FO carries `docx4j:kept-row-overflow`, which docx4j writes only once a
renderer has the capability.

**The gate:** handed to docx4j-76 on 2026-12-09, with docx4j's flag. **GATED PASS 2026-12-09** by docx4j-76 on r7910,
an idle machine, on all three criteria:
- **No flag:** x640 (docx4j cd698e280's classes, fs12, on r119) against x639 (the same classes on r118). 0 movers on
  the four corpora, the 364 probes and the ndb cut. The overflow events are equal (3374 and 1805), and no contentLoss
  event fires.
- **The flag:** x641 against x640. docx4j b8c7e0d6c writes `docx4j:kept-row-overflow="true"` below mode 15 once a
  renderer has `kept-row-overflow`. 0 line movers anywhere.
  - gold-w7's table-cantsplit-taller-than-page-compat14: page parity 0.9189 to 1.0000, Word's pages, with two
    `wordContentLost` warnings (table A's row 2 at 840.5pt and table B's row 1 at 840.8pt, on 698pt pages).
  - With `-Ddocx4j.convert.out.fo.wordLayout.contentLoss=keep` (`~/fidelity-cs/cs641k`): 0.9189, r118's, with two
    `wordContentKept` warnings.
  - No document in the corpora or the ndb cut has the shape: 0 such events there.
- **Mode 15:** table-cantsplit-taller-than-page at 1.0000 before and after.

x640 and x641 on r119 are the fork's baselines. docx4j cd698e280 measures a rotated (`w:textDirection`) cell by the
rows it spans (x639: +100 lines, 10 up), so corpus documents with rotated merged cells move against baselines older
than x639.

**For the release text:** the log carries the events' messages, not their keys, so a search for `wordContentLost` or
`wordContentKept` finds nothing. Search for "Word loses it" and "Word would lose is kept" instead (docx4j-76).

Merged at 9292d5ea5 on Jason's word ("merge CR-075 into 2.12-docx4j.4"); the merged head's unsigned release build
(`-Prelease clean verify -DskipTests -Dgpg.skip=true`) has jars equal to r119's, entry for entry.
