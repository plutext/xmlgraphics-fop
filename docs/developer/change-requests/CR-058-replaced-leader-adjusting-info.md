# CR-058: a Word-mode leader whose area is replaced keeps its adjusting info

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at aaedb99a4 on 2026-11-29, with `fop/CR-059`, on Jason's word
  ("merge"), after docx4j-76's gate on drop r106 (b584 against b583, 0 movers, every event count equal; CR-059 §7).
  RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-058-word-leader-adjusting-info`, cut from `2.12-docx4j.3` at 51a28117a (code
  646c0a7ad).
  - Ordered: by Jason through docx4j-76 on 2026-11-29 ("do phase 5"). Phase 5 of docx4j CR-089 hands round 3's
    classes T, W and V to the fork. This CR is W; T is `fop/CR-059`, stacked on this branch.
- **Serves:** docx4j CR-089 phase 5, round 3's class W: `Docx4J.toPDF` lost corpus documents `898d8bb4c3…` and
  `70109d6549…` whole, with a `NullPointerException` in `FilledArea.applyVariationFactor`.
- **Capability:** none. docx4j writes nothing new and needs no workaround. Nothing that laid out before is drawn
  differently (§4).
- **Upstream:** none. The replacement is Word mode's (`fop/CR-031`); Apache FOP builds every leader area itself and
  gives each its adjusting info.
- **Registry:** `fop/CR-058`, done.

## 1. The failure

Both documents fail the same way on drop r105, through docx4j's own FOP path (RenderFo with docx4j-76's FOs):

```
NullPointerException: Cannot invoke "InlineArea$InlineAdjustingInfo.applyVariationFactor(double)"
    because "this.adjustingInfo" is null
  at FilledArea.applyVariationFactor(FilledArea.java:140)
  at InlineParent.applyVariationFactor(InlineParent.java:119)
  at InlineParent.applyVariationFactor(InlineParent.java:119)
  at LineArea.finish(LineArea.java:260)
  at LineLayoutManager.makeInlineLineArea / addInlineArea / addAreas
```

Their shape: a form whose paragraphs are justified and hold tabs that reach a stop with an underscore leader
(`docx4j:tabs="567:left:none;8222:left:underscore"` in `70109d6549…`, `367:left:underscore` in `898d8bb4c3…`). docx4j
writes each tab as `<fo:leader docx4j:tab="1" leader-pattern="rule" …/>`.

## 2. The cause

- **docx4j writes a tab before it knows its stop.** A tab is an `fo:leader` whose length and leader the line manager
  settles once it knows which stop the tab reaches (`WordLeaders.setLeaderPattern`).
- **XSL FO offers `dots` and `rule` and no other repeating glyph.** So where the stop's leader is an underscore, a
  hyphen or a middle dot, or is dots where the FO asked for a rule, `setLeaderPattern` replaces the leader's area with
  a run of the character: a new `FilledArea` built by `charArea`, or a rule built by `ruleArea`.
- **FOP's own area had adjusting info, the replacement none.** `LeaderLayoutManager.getNextKnuthElements` gives the
  area it builds an `InlineAdjustingInfo` (its stretch and shrink). At `addAreas`, `LeafNodeLayoutManager.widthAdjustArea`
  sets the adjustment on whichever area is current, a no-op where there is no info.
- **A justified line applies its variation factor to every area on it.** `LineArea.finish` walks the line's areas
  where its alignment is `justify`, so a tab on any line of a justified paragraph but its last.
  `InlineArea.applyVariationFactor` checks for no info, as do `AbstractTextArea`'s and `Space`'s, but
  `FilledArea`'s override does not. A replaced underscore, hyphen or middle-dot leader on a justified line threw.
  A replaced rule is an `inline.Leader`, whose default check let it pass.

The replacement came into the fork with Word mode (`fop/CR-031`, 27ed437d3, moved from docx4j's `LBP`).

## 3. The fix

`setLeaderPattern` gives the replacement the replaced area's adjusting info, `fresh.setAdjustingInfo(area.getAdjustingInfo())`.
The replacement is then what FOP's own area was to the line: `widthAdjustArea` sets its adjustment, and
`LineArea.finish` applies the variation factor to it as to any area.

For a tab the adjustment is 0: the line manager settles the tab's width as a fixed one (`WordLeaders.setLeafIPD`), so
the area has no stretch and the variation factor moves nothing. So a replaced leader is drawn as it was on a line that
isn't justified, and as FOP's own dots are on a justified one.

`FilledArea` itself is left as Apache's. Apache never builds one without the info.

## 4. Tests and measurements

`ReplacedLeaderJustifiedTestCase` (Word mode, 12pt Courier on a 400pt page, a stop at 144pt, the tab after `Name:`
and before a sentence that wraps):
- an underscore stop on a justified line: the paragraph lays out, and its first line carries the underscores and
  its words;
- a hyphen stop likewise;
- the underscore run is as long justified as start-aligned.

Without the fix all three fail with the documents' `NullPointerException`.

**The two documents through docx4j's own FOP path** (RenderFo, docx4j-76's FOs, the changed class ahead of r105):
`70109d6549…` converts, 6 pages; `898d8bb4c3…` converts, 202 pages. `70109d6549…`'s form draws its underscore runs
(`Name/Nom: ______ Function/Fonction:`).

Measured on the drop with `fop/CR-059`: see CR-059 §7.

## 5. Not addressed

- A replaced leader in a stretching table-of-contents entry: such a leader is settled by
  `WordLineLayoutManager.gridTocLeaders`, which keeps FOP's own area, so it doesn't reach this path.
- `blankLeaderArea`'s replacements (a `Space`, or a space `TextArea`) take no info. Both check for none, and a tab's
  adjustment is 0.

## 6. Tools

`~/fop-session-tools/2026-11-29-cr089-p5/` (local; the FOs hold corpus text):
- `fo/`, `stacks/`: docx4j-76's FOs of the four documents and their round 3 stacks;
- `render.sh`: RenderFo, the changed classes in `ov/` first (CR-057's `rf/` and `fidelity/`), on r105's classpath.
