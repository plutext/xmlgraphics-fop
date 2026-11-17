# CR-050: an anchored drawing's band, placed once and kept below the top margin

- **Status:** ORDERED 2026-11-18: Jason, "CR-050 §8 decisions as recommended" (§8.5). Nothing built yet.
  - Next: Fable's review of this design, then the build on a branch cut from `2.12-docx4j.2`.
  - docx4j-cc's probe round runs in parallel, once the bridge's pause ends.
- **Requested:** docx4j-cc raised Enterprise items 78 and 79 (Enterprise ecd63cb) from docx4j CR-082's Word round
  anchor-top. Jason in that session: "raise it with the fork session".
- **Serves:** Enterprise CR-001 §6.6 items 78 and 79. It touches item 10 and CR-024's obstacles (§3).
- **Capability:** a new one, `anchored-drawing-band` (proposed), the 41st. docx4j writes the marker only where the fork
  reports it.
- **Upstream:** none. Word's rule, a docx4j hook.
- **Registry:** `fop/CR-050`, to be registered.

## 1. What Word does

These come from docx4j-cc's round anchor-top (bridge 157341a), probes an01 to an09: mode 15, a 544pt page, margins
36pt, a 12pt label paragraph, then the anchor's paragraph. The source is docx4j `CR-082-notes/phase1-findings.md` §5
and Enterprise items 78 and 79. The positions below were re-read here from Word's PDFs, in points from the page's top:

| probe | drawing, anchor, wrap | Word's drawing | label line | anchor paragraph |
|---|---|---|---|---|
| an01 | picture 200 x 100, paragraph +0, stated effect t=103, top and bottom | 139 | 240 to 252 | 264 |
| an02 | picture, paragraph +0, t=6, top and bottom | 48 | 149 to 161 | 173 |
| an03 | picture, paragraph +0, t=20; the label two lines | 60 | 149 to 173 | 197 |
| an04 | picture, page +10, top and bottom | 10 | 111 to 123 | 135 |
| an05 | picture, paragraph -30, nothing stated, top and bottom | 36 | 137 to 149 | 161 |
| an06 | picture, paragraph -30, no wrap | 18 | 37 to 49, unmoved | 61 |
| an07 | WordArt turned, paragraph +0, no wrap | | unmoved | |
| an08 | WordArt turned, margin +0, top and bottom | | pushed (224) | |
| an09 | WordArt 432 x 72 unturned, paragraph +0, t=20, top and bottom | about 56 (box 59.5) | 129 to 141 | 153 |

**Word's rule, read from these:**
1. **Placed once (item 78's ground).** A wrapped drawing anchored in its paragraph is placed from where that
   paragraph lies before the drawing's own band applies. In an02 the label then goes below the band and the
   paragraph after it, but the drawing stays at 48. It doesn't follow its paragraph down.
2. **Kept below the top margin (item 78).** Relative to its paragraph, its box's top less its stated effect extent's
   top is moved down to the top margin where it would be above it: an01 at 36 + 103, an05 at 36, an09 at about 56.
   Not for no wrap (an06, an07), nor relative to the page or the margin (an04, an08).
3. **Every line meeting its band goes below it (item 79),** before its anchor or after: the label in an01 to an05,
   an08 and an09.

## 2. What the fork does now

Reproduced here on r93's code (2.12-docx4j.2, CR-049 merged), with FOs in docx4j's obstacle form: a zero-height holder
in the anchor paragraph holding a positioned container with `fox:wrap="top-and-bottom"`. Tools are in this session's
scratchpad, `cr050/`.

| shape | the fork | Word |
|---|---|---|
| paragraph +0, distance before 6 (an02) | label 37.4, drawing about 148, anchor 149 | label 149, drawing 48, anchor 161 |
| paragraph -30 (an05) | label 37.4, drawing about 88, anchor 119 | label 137, drawing 36, anchor 161 |
| page +10, fixed (an04) | label 37.4, drawing 10, anchor 111 | label 111, drawing 10, anchor 135 |

**Two faults:**
- **No line before the anchor moves.** The label stays even where the band covers it, for an anchored band and for a
  page-anchored one. CR-024 §10.1's restart from the page's first break was meant for a band starting above the
  current position. Its rules for a band at the page's top come from frames: §11.15's test case 21, "nothing moves",
  read from Word on 5218's frames, and a pending band wholly above the next line given up. Which rule stops the label
  here is untraced.
- **A drawing whose band starts at or above its holder is dragged down with it.** The band pushes the anchor
  paragraph's first line, and with it the zero-height holder, below the band. The drawing is placed from the holder,
  so it ends up over its own paragraph's text.

  This is why docx4j's writer uses the obstacle path only where the band starts a line or more below the paragraph's
  top (`anchorImage`, `off - distT >= linePitch`). Otherwise it reserves the band in the flow at the paragraph,
  which leaves the label and can't clamp.

## 3. The design

**A marker for Word's drawing rule:** `docx4j:anchored-band="word"` on a positioned `fo:block-container` with
`fox:wrap`. docx4j writes it on wrapped drawings (pictures, shapes, WordArt, text boxes), never on frames. So CR-024's
frame rules, its test case 21 among them, stay as they are.

1. **Placed once.**
   - A marked container anchored in its paragraph (absolute) is armed where its holder lies when its band is first
     taken up. Its page position is recorded on its `Obstacle` there.
   - From then on it is page-fixed for that page. A later reading of the page (§10.1's restart, or any after it)
     doesn't take it up again where its holder lands. §13.9 item 3's move with the holder, which is right for a holder
     another band pushes, is not done for one its own band pushes.
   - The container is drawn at the recorded page position: at `addAreas` its viewport is placed as a fixed one, from
     the page's corner and the column's start edge, whatever the holder's final place.
2. **Kept below the top of the column.**
   - `docx4j:top-clamp="<length>"`, the drawing's stated effect extent's top: where the box's top less that length
     would lie above the top of the body region on the page, the drawing and its band move down until it doesn't.
   - docx4j writes it only for a drawing relative to its paragraph.
   - The band's distances are not part of the clamp. Word's probes had none beyond the effect extent (§6).
3. **Every line meeting the band goes below it.**
   - Where a marked band starts above the current position on the page, the breaker restarts from the page's first
     break with the band registered, as §10.1 intended, and every line meeting it goes below it, the page's first
     line too.
   - For a marked page-anchored container (fixed) it is the same: an04 and an08.
   - The "nothing moves" of test case 21 stays for unmarked bands.
4. **Both modes, top and bottom only.** A marked square band is treated as an unmarked one until Word is measured
   (§6).

**What docx4j would write**, on the capability:
- A wrapped drawing relative to its paragraph, top and bottom, takes the obstacle path whatever its offset (no longer
  only a line or more below the paragraph's top). It carries the marker and `docx4j:top-clamp`, its stated effect top.
- One relative to the page or the margin carries the marker without the clamp.
- No wrap, frames, and square wrap: as today.

## 4. Capability

`Docx4jFop.ANCHORED_DRAWING_BAND = "anchored-drawing-band"` (proposed), the 41st. Without it docx4j keeps its
reservation in the flow, as today.

## 5. Tests

On a page shaped like the round's: 544pt, margins 36, a 12pt label, then the anchor paragraph.
1. **an02's shape:** the label goes below the band, the drawing stays at 48, and the anchor paragraph follows the
   label.
2. **an01's and an05's:** clamped to 36 + the clamp. The label goes below the clamped band.
3. **an04's, page-anchored:** the label goes below.
4. **Unmarked bands** of each shape: as today, test case 21 included.
5. **No wrap, marked:** nothing moves, and no clamp.
6. **Two marked drawings,** the second anchored after the first's band: each placed once, the second where its holder
   lands after the first's push.
7. **A marked band crossing the page's foot:** CR-024 §13.9's deferral, with the drawing placed once on the page it
   lands on.
8. **Word mode and FOP's own managers.**
9. **The capability count:** 41.

## 6. Not measured, and limits

- **Square wrap,** for both rules. Treated as unmarked until a probe.
- **The clamp's distance:** whether Word's wrap distance (distT) counts with the effect extent. The probes had none.
- **The clamp's other edges:** a header that runs past the margin (the body's top as laid out, or the margin?), and a
  later column's top.
- **A drawing on a page after its anchor's line,** where the anchor paragraph is split across a break.
- **Which CR-024 rule keeps the label today** is untraced (§2); the build starts by tracing it.

## 7. Size

Four to six days to a drop, given CR-024's history:
- the trace and the settle-once state on `Obstacle`: a day and a half;
- the restart for marked bands above the current position, the page's first line included: a day and a half;
- the clamp, and drawing a settled container at its page position: a day;
- the tests and CI: a day;
- the corpus render against r93 and the hand-off: half a day.

## 8. Decisions for Jason

1. **Take it on now.** Recommended. It is the last of round anchor-top's findings, and docx4j has no workaround.
2. **The marker.** Recommended: `docx4j:anchored-band="word"` with `docx4j:top-clamp`, in the `docx4j:` namespace by
   his rule of 2026-11-14, since it is Word's rule and not a FOP one.
3. **Word's probes first.** Recommended: one small round from docx4j-cc, in parallel with the build, not before it:
   - square wrap, for both rules;
   - a distT with an effect extent;
   - a header that runs past the margin;
   - two drawings in one paragraph.
4. **A Fable review before the build.** Recommended, since it changes how CR-024's obstacles are taken up again.

### 8.5 Decided

Jason, 2026-11-18, in this session: "CR-050 §8 decisions as recommended".
1. **Taken on now.**
2. **The marker:** `docx4j:anchored-band="word"` with `docx4j:top-clamp`, in the `docx4j:` namespace.
3. **Word's probes in parallel, not blocking:** square wrap, a distT with an effect extent, a header running past the
   margin, two drawings in one paragraph. docx4j-cc runs them once the bridge's pause for the VM's dry run ends.
4. **A Fable review before the build.**

docx4j-cc confirmed on 2026-11-18 that frames keep 5218's "nothing moves" and docx4j won't mark them. It will send
the FOs for an01 to an09 in the marked obstacle form from a scratch build of its writer change.
