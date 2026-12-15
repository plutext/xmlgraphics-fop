# CR-086: Word mode's auto leading on a picture's line is the text's, not the picture's

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at e692a3274 on 2026-12-13, on Jason's word here ("merge"), after docx4j-76's gate
  x754/x755 on r141 (§5.1: up, with two real3 downs read as pagination). The merged head's unsigned release build has
  jars equal to r141's, entry for entry. Built on branch `CR-086-picture-line-leading`, cut from `2.12-docx4j.4` at
  72351b3a7 (code cdf4dfc16), drop r141.
  - Ordered: by Jason through docx4j-76 on 2026-12-13, about 20:47 AEDT ("don't ship the docx4j workaround; instead
    send the fix to the FOP fork session and leave docx4j as it is until a fork jar with it arrives"), after docx4j-76's
    round tier2 (§1).
- **Serves:** Enterprise CR-001 §6.6 item 118: Word mode multiplied the whole of a line's box, an inline picture's rise
  in it, by the paragraph's auto multiple, where Word multiplies the line's text.
- **Capability:** none. docx4j writes nothing new: its workaround (docx4j 1bb5708f2, `pictureLineLeading`) is not
  shipped, on Jason's word, and docx4j's FO is the same with or without this change.
- **Upstream:** none. Word mode is the fork's own.
- **Registry:** `fop/CR-086`, done.

## 1. The failure

docx4j-76's round tier2 (2026-12-13; `word_tier2_probes.py` in docx4j's `docx4j-layout-fidelity/tools`, Word 365 for
Windows, Word for Mac the same within 0.25pt): a 72pt inline picture in a three-line 12pt Aptos paragraph (single line
14.65pt), then a paragraph. The picture is at 96.97 to 168.97 in every probe. Baselines, in points from the page's
top, of the picture's line, the paragraph's next two lines and the next paragraph:

| probe | shape | Word | docx4j and r139 |
|---|---|---|---|
| t2p01 | the picture first on the line, 1.0 lines | 169.01 / 183.65 / 198.29; 212.95 | 168.97 / 183.62 / 198.26; 212.91 |
| t2p02 | the same at 1.15 (`w:line="276"`) | 169.01 / 185.81 / 202.63; 219.67 | 168.97 / 194.93 / 211.77; 228.62 |
| t2p03 | the same at 2.0 | 169.01 / 198.29 / 227.59; 256.87 | 168.97 / 259.00 / 288.30; 317.60 |
| t2p04 | 1.15, text before the picture on its line | as t2p02 | as t2p02 |
| t2p05 | a 1.15 paragraph holding only the picture | below it 199.51 | 199.40 |
| t2b06 | a 60pt picture, a line break in a 24pt run, text, 1.16 lines | the text 170.69, next 187.49 | 177.74 / 194.71 |

In Word the line after the picture's is one ordinary line of the paragraph below the picture's baseline: 14.64 at 1.0,
16.80 at 1.15 (14.65 x 1.147, as between any two of its lines), 29.28 at 2.0. The picture adds its height above the
baseline and nothing to the leading. A list label's rise above the text is treated the same way; the fork already
leaves it out of the multiple (`wordLine`, since docx4j 17.2.0).

t2b06's picture line holds no text: the line break after the picture is in a run of its own, and docx4j writes it as a
block of no height. Word gives that line no descent and the leading of the paragraph's own line: 13.72 from the
picture's foot to the next baseline is the 12pt ascent (11.27) and 2.45, which is about the 2.32 extra of a 12pt line at
1.16.

t2p05 was already right. docx4j writes a paragraph that holds only a picture with its `docx4j:line-box` and
`docx4j:baseline` both the picture's height, and its `line-height` the picture's height plus the multiple's leading of
the paragraph font's line (`WordLayoutFixups.imageOnlyLineBox`, docx4j 17.1.0, measured on the picture-header-cell
golden).

**The fork** (fop/CR-031's `WordLineLayoutManager.wordLine`, in every 2.12 release): under auto spacing the line's box
is the most ascent and descent of its runs, where a box whose bottom sits on the baseline (a picture; `runBox` returns
its altitude and no descent) raises the ascent. The leading was `round(box x factor) - box`, the picture inside the
box: at 1.15, 0.15 x (72 + 3.38) = 11.3pt below the picture's line where Word has 2.2; at 2.0, 75.4pt where Word has
14.65.

docx4j-76 wrote a workaround (docx4j 1bb5708f2, unmerged): it hands such a paragraph over under the at-least rule with
the leading inside each run's box. Its limits are the reason the fix belongs here. A picture-only line in a text
paragraph (t2b06) gets no leading; the leading is no longer the leading the line manager may drop at a page's foot; and
runs in another face are split in the paragraph's proportions. Jason: not to be shipped.

## 2. The fix

`WordLineLayoutManager.wordLine` keeps two more measures while it reads the line's runs: the ascent of its text runs
alone, and the tallest box whose bottom sits on the baseline. Under auto spacing with a factor above 1 the leading is
taken of `multipliedBox(...)`:
- where a picture raises the line above its text, the text's line: the text runs' ascent (or their effects' room,
  fop/CR-043, if higher) plus the line's descent;
- where the line holds a picture and no text, the paragraph's own line: the block's line-height over the stated
  multiple (fop/CR-083) where that is taken, else its `docx4j:line-box`. The line's descent stays 0, as before;
- otherwise, and in a paragraph docx4j marks as a picture alone (line-box equal to baseline), the line's box, as
  before.

The line's box, its baseline and the label's rise are unchanged; only the leading below a raised line changes. Exact
and at-least spacing are not touched.

## 3. Tests

`PictureLineLeadingTestCase` (Word mode, Courier at 12pt, a 14pt line at 1.15 as docx4j writes it; the pictures are
SVG `fo:instream-foreign-object`s):
- t2p02's shape: the 72pt picture's line is 75pt with 2.1pt of leading, its following lines 14pt with 2.1pt;
- t2p04's shape, text before the picture: the same;
- t2b06's shape, a 60pt picture alone before a line break: a 60pt line, 2.1pt of leading;
- guards that pass both ways: a picture smaller than the text; single spacing; docx4j's picture-only paragraph (its
  2.1pt as stated);
- `multipliedBox` itself.

Without the change the first three fail: 11.25pt, 11.25pt and 9.0pt of leading.

## 4. Measured

- CI's command: 4465 tests, 0 failures (5 skipped), checkstyle 0, spotbugs 0 (20:55 to 20:57, the portfolio's slot).
- Drop r141: `~/fop-renderers/r141-CR-086-cdf4dfc16/`, core sha256 1089aed5...; events and util are r139's. Its core
  jar differs from r139's only in `WordLineLayoutManager`'s classes. r7910 has it at `~/cp/r141/`.
- docx4j-76's FOs of the six probes (docx4j 1f9732b07, without 1bb5708f2; Aptos as its metric clone Akasia, from
  `~/fidelity-fonts/vm-common`), laid out through docx4j's FOP path (RenderFo) on r139 and r141. Baselines on page 1,
  from the picture's line:

  | probe | Word | r139 | r141 |
  |---|---|---|---|
  | t2p01 | 169.01 183.65 198.29 212.95 | 168.97 183.62 198.26 212.91 | the same |
  | t2p02 | 169.01 185.81 202.63 219.67 | 168.97 194.93 211.77 228.62 | 168.97 185.81 202.66 219.51 |
  | t2p03 | 169.01 198.29 227.59 256.87 | 168.97 259.00 288.30 317.60 | 168.97 198.27 227.56 256.86 |
  | t2p04 | as t2p02 | as t2p02 | as t2p02 |
  | t2p05 | 108.26 199.51 | 108.24 199.40 | the same |
  | t2b06 | 170.69 187.49 | 177.74 194.71 | 170.56 187.52 |

  Every line of r141 within 0.16pt of Word's.
- The corpus (fs9, 556 documents) on r7910, r141 against r139 (`cmpfs9.py`): 528 the same, 15 with lines moved, 13
  with line texts changed (5361 and 11875 always, being times; the rest page boundaries moved). No line breaks within
  a paragraph change. Read against Word's PDFs line by line (`pagecheck.py`, in this CR's tools: the lines whose text
  is unique in Word's PDF and both renders, whether each is on Word's page and how far its baseline is from Word's):
  - of 17109 such lines in the 28 movers, 13160 on Word's page on r139, 13284 on r141;
  - closer, 11: real-c2 7320 2099 to 2369 lines on Word's page, the mean offset 74.1 to 4.1pt, 85 pages to Word's 84;
    real2 5743 349 to 368 of 368, 32.5 to 0.2pt; real3 11257 1039 to 1219, 21.5 to 7.0pt; real3 5625 67 to 68 of 68,
    18.7 to 0.3pt; real 7951 158 to 161, 33.9 to 19.7pt; 12630 (real-c2), 13459 (both), 3057, 3630, 3765 (real3) by
    0.1 to 0.5pt;
  - the same, 11;
  - further, 6, each read:
    - 9454 (real-c2 and real2, two versions): one heading r141 fits at page 6's foot (755.6) where Word opens page 7
      with it, the paragraphs above it now nearer Word's (the mean offset 9.9 to 4.8pt): a page foot's knife edge;
    - 3765 (real-c2): 11 lines, 1.1 to 1.6pt; its real3 version 0.8 to 0.7;
    - real3's 7320, 12630 and 13383: on r139 already far from Word's pages (mean offsets 233, 156 and 78pt; real3
      7320 parts from Word on its contents page, CR-078 §8), so a page's pairing says little. Their real-c2 versions
      are closer or the same (7320 above; 12630 15.5 to 15.2; 13383 84.47 to 84.51 on the same pages).
  By the code, a line's leading changes only where a box whose bottom sits on the baseline (an inline picture, or
  another such box) is taller than the line's text under auto spacing above single; the movers were not each traced
  to such a line.

## 5. The gate

docx4j-76's, against its latest baseline on r139, with docx4j unchanged. A pass:
- t2p01 to t2p05 and t2b06 within 0.3pt of Word's baselines (t2p05 and t2p01 unchanged);
- the corpora: any mover a paragraph above single spacing with an inline picture taller than its text, closer to
  Word, or explained;
- events equal.

### 5.1 The gate's result

docx4j-76, 2026-12-13, on r7910: x754/x755 (docx4j fs85 with r141) against x752/x753 (fs85 with r139), the same 48
hooks, events equal.
- **Up:** real2 5743 0.9614 to 0.9909; 9454 0.9813 to 0.9907 (real2 and real-c2); real3 5625 0.9907 to 1.0000; real3
  11257 0.9737 to 0.9891; 7320 0.9112 to 0.9119 (real3), 0.9682 to 0.9705 (real-c2); ndb fa99066c51 0.96 to 1.0, and
  7f37d78481's 0.9231 to 0.9615.
- **Down:** real3 13383 0.9643 to 0.9597; real3 12630 0.9444 to 0.9438.
- **Changed with no score move:** real 2, probes 1, commented 5.
- **Totals:** real2 0.9584 to 0.9586; real3 0.9791 to 0.9792; real-c2 and ndb +0.0001.

By the gate's rule (nothing down) it is not a clean pass, and docx4j-76 puts the merge to Jason with the reading below.

**The two downs, read here independently of pages** (`gapcheck.py`). The measure: for each pair of consecutive lines,
unique in text and on one page in Word's PDF and in both renders, the baseline gap.
- real3 13383: 360 pairs, 2 changed by r141, both nearer Word's gap (the mean error 1.03 to 0.12pt);
- real3 12630: 1092 pairs, 2 changed, both nearer (1.92 to 0.35);
- their real-c2 versions the same way (1.08 to 0.10; 1.94 to 0.37);
- the ups likewise: 5743 82.81 to 0.02, 5625 59.41 to 0.23, 9454 23.43 to 13.26, real-c2 7320 4.09 to 0.13, 3765
  0.70 to 0.14;
- in all, 13 gaps changed in the 11 documents read, and all 13 are nearer Word's.

Both downs were already off Word's pages on r139: the mean offsets were 78 and 156pt, and they have 50 and 64 pages
where Word has 51 and 65. The rule puts their picture lines at Word's gaps; taking the surplus out shifts the pages
that follow against page breaks that were already Word's in neither render. So the losses are pagination, not the
rule.

## 6. Limits and open

- A text-less picture line is multiplied as the paragraph mark's line in Word (docx4j-76, t2b06: 13.72 below the
  picture's foot is a 12pt line's ascent and 0.16 x 14.65, the 24pt break's run not counted). The fork takes the
  block's own line, which is the mark's where docx4j sizes the block from it, as in t2b06.
- A picture positioned off the baseline (a `baseline-shift`, an alignment other than the baseline) is measured as a run
  is, by its span's pitch, and is not counted as a picture's rise. Unmeasured in Word.
