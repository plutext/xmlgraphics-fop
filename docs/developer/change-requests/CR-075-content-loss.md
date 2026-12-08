# CR-075: contentLoss, Word's losses kept or not, and logged either way

- **Status:** DRAFTED on 2026-12-09, not ordered, nothing built.
  - Asked for by Jason here on 2026-12-09, answering gold-w7's mode-14 giant row: "what if we had a PDF ContentLoss
    property which defaults to LikeWord? ... Users would be encouraged to set the ContentLoss property to retain
    content". Then, to the draft and its merge order: "yes, and please log whenever the contentLoss property is
    triggered either way, either we're warning that content was lost, or that the PDF will differ from Word."
- **Serves:** Enterprise CR-001 §6.6 item 108's last reading (Word's round gold-w7): a `w:cantSplit` row taller than
  the page at mode 14. It would serve, later, any other place where Word loses content and the fork has to choose.
- **Capability:** `kept-row-overflow`, the 43rd, for docx4j's per-rule flag (§3.2).
- **Upstream:** none; Word mode is the fork's.
- **Registry:** `fop/CR-075`, proposed.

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

## 4. Tests

- A 60-line kept row on a 49-line page, the flag written:
  - `contentLoss=word`: the row whole on a fresh page, the next row on the next page, one `wordContentLost`;
  - `contentLoss=keep`: divided 49 and 11, one `wordContentKept`;
  - an unreadable value: as `word`, logged once.
- The flag not written: divided, no event.
- A kept row that fits the page: no event either way.
- Word's gold-w7 probes through docx4j, once docx4j writes the flag: mode 14 at Word's pages under `word`, with one
  warning; mode 15 as now.

## 5. Size

About half a day in the fork, and docx4j's flag behind its capability. The gate is docx4j-76's: gold-w7 at mode 14
under the default, the corpora unmoved, and the events counted.
