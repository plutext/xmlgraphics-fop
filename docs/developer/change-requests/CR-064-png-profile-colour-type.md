# CR-064: a colour PNG's samples are read as RGB where its embedded profile is not an RGB profile

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at cc2465b9a on 2026-11-30, with `fop/CR-063`, on Jason's
  word ("merge"), after docx4j-76's gate on drop r108 (b595 against b594, 0 movers, every event count equal; §7).
  RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-064-png-profile-colour-type`, stacked on `CR-063-recovery-node-positions` (code
  3920af8b0).
  - Ordered: by Jason here on 2026-11-29 ("build a fork fix for item 96 and item 97"), after docx4j-76's hand-off of
    docx4j CR-089 round 5.
- **Serves:** Enterprise CR-001 §6.6 item 97, docx4j CR-089 round 5's class V3: `Docx4J.toPDF` lost corpus document
  `dfa5245504…` with an `EOFException` in `ImageRawPNGAdapter.outputContents`.
- **Capability:** none. docx4j's workaround under consideration (the PNG without its `iCCP` chunk, or decoded pixels)
  is not needed with this.
- **Upstream:** FOP's code, reached through xmlgraphics-commons'. JIRA drafted
  (`docs/upstream/png-profile-colour-type.txt`), not filed; branch `FOP-png-profile-colour-type` in
  `../fop-upstream-wt` (f628777bc, on `main` 8c1244295), local. Jason's.
- **Registry:** `fop/CR-064`, done.

## 1. The failure

On drop r107, through docx4j's own FOP path (RenderFo, docx4j-76's FO with its picture put back):

```
java.io.EOFException
  at java.io.DataInputStream.readFully(DataInputStream.java:210)
  at org.apache.fop.render.pdf.ImageRawPNGAdapter.outputContents(ImageRawPNGAdapter.java:235)
  ... IFException: I/O error flushing the PDF document
```

Measured here on the picture alone in an FO: Apache FOP 2.12, Apache `main` 8c1244295 (xmlgraphics-commons 2.12) and
r107 alike. PostScript output fails the same way, in `ImageEncoderPNG.writeTo`.

**The picture** is in the document's header: PNG colour type 2 (RGB, 8 bits), 519 by 267. Its `iCCP` chunk holds "U.S.
Web Coated (SWOP) v2", an output (`prtr`) profile of colour space CMYK. PNG requires an RGB profile for colour types 2,
3 and 6. The pixel data is sound: it inflates to 415,986 bytes, 267 x (1 + 519 x 3), and ImageIO reads the file as
three-band RGB.

## 2. The cause

1. **xmlgraphics-commons' model.** `PNGFile.getImageRawPNG` builds a colour PNG's colour model (types 2 and 6) on
   `new ICC_ColorSpace(profile)`, whatever the profile's colour space. Measured: a `ComponentColorModel` of 4
   components, no alpha, colour space type CMYK. The grey types (0 and 4) are built on `CS_GRAY` whatever their
   profile, and a palette image (type 3) on an `IndexColorModel`.
2. **FOP's reading.** FOP's raw PNG paths take the interleaved component count from the model
   (`ImageRawPNGAdapter.setup`, `ImageEncoderPNG`'s constructor: `getNumComponents()`). They take the colour space from
   it too (`ImageRawPNG.getColorSpace()`, the model's), and the PDF adapter embeds the profile
   (`AbstractImageAdapter.getEffectiveICCProfile`).
3. **The failure.** With 4 components and no alpha, the adapter took the samples for RGB with alpha. It read each row
   as 4 x 519 bytes from rows of 3 x 519 and ran off the end of the data. Had it not, the image would have been
   written as CMYK under the CMYK profile.

## 3. The fix

**`org.apache.fop.render.RawPNGColorModel`**, shared by the PDF and PostScript paths:
- **The rule.** A raw PNG's colour model whose colour space is neither grey nor RGB can only be a colour PNG's, built on
  a profile PNG does not allow. Its profile is ignored (`ignoresProfile`, `iccProfile`).
- **The model.** Its samples are read in an RGB model with the image's alpha (`of`). The colour space is the one
  xmlgraphics-commons gives a colour PNG with no profile: sRGB where the PNG has an `sRGB` chunk, linear RGB
  otherwise.

**The users:**
- **The PDF adapter** (`ImageRawPNGAdapter`) takes its component count, its colour space (`getImageColorSpace`) and its
  profile (`getEffectiveICCProfile`) from it. It warns once per image (commons logging, not a FOP event): "The PNG ...
  embeds a colour profile that is not an RGB profile; the profile is ignored and the image read as RGB."
- **PostScript** (`ImageEncoderPNG`, `PSImageHandlerRawPNG`) takes its component count, model and colour space from it.

The rule is that of PNG's specification. A colour PNG's profile that is an RGB profile, and every grey or palette PNG,
are read as before.

## 4. Tests

`RawPNGProfileColourTypeTestCase`:
- **The model**, with and without alpha: RGB, 3 or 4 components, no profile. An sRGB profile is kept.
- **The PDF adapter**, with and without alpha, on a raw PNG whose model commons built on the test tree's CMYK printer
  profile (`ISOcoated_v2_300_bas.icc`). Expected: three colours, DeviceRGB, no ICC stream, the RGB samples written.
  Without the fix: DeviceCMYK.
- **The PostScript encoder**, likewise: the RGB samples. Without the fix: the `EOFException`.
- **A document:** an RGB PNG written by ImageIO with an `iCCP` chunk holding the CMYK profile, through
  xmlgraphics-commons' loader to PDF and PostScript. Expected: the image DeviceRGB, no four-component ICC stream, and
  PostScript written. Without the fix: "I/O error flushing the PDF document".

FOP's own `ImageRawPNGAdapterTestCase` and `ImageEncoderPNGTestCase` pass unchanged. Their mocked models have no colour
space, and those are read as before.

## 5. Measurements

- **Before the tests, as an overlay on r107:**
  - the picture alone converts to PDF and to PostScript. The PDF's image is `/DeviceRGB`, and its samples, extracted,
    are identical to ImageIO's reading of the PNG (0 of 415,719 differ);
  - the document through RenderFo with its picture converts, 6 pages.
- **The drop, r108:** §7.

## 6. Not addressed

- **A colour PNG with a grey profile.** The model is then grey, of one component, and the samples are read as grey, a
  third of each row. Nothing tells it from a grey PNG's model short of the colour space's identity, which is
  xmlgraphics-commons' detail, so it is left as it was. Unmeasured, and no document is known to have one.
- **xmlgraphics-commons.** It still builds the model on the profile. A fix there would let FOP's rule go. Not drafted.
- **Other outputs.** Only the PDF and PostScript paths read the raw PNG (`ImageRawPNG`'s only users in `fop-core`).
  The other outputs take the image in another flavour, decoded, which is xmlgraphics-commons' and the JDK's reading.
  They are not touched here, and are unmeasured on this picture.

## 7. Drop and gate

One drop carries `fop/CR-063` and `fop/CR-064`.

**Drop r108:** `~/fop-renderers/r108-CR-064-3920af8b0/`, built from branch `CR-064-png-profile-colour-type` at
3920af8b0, stacked on `CR-063-recovery-node-positions` (098bbdf8f), cut from `2.12-docx4j.3` at bb26ddd81 (r107's code).
- **The jars:**
  - core sha256 ec51ff0c4fda3b951b4a83401772f1f4a274c3c07963277acd883ca7605d093f;
  - util and events are r107's files, the build's equal to them entry for entry: 24f0f069... and 9198b871....
- **Against r107** only these core classes differ: `BreakingAlgorithm` and `PageBreakingAlgorithm` with their inner
  classes, `ImageRawPNGAdapter`, `ImageEncoderPNG`, `PSImageHandlerRawPNG`, and the new `RawPNGColorModel`.

**Measured on r108:**
- **CI's command:** 4330 tests, 0 failures; checkstyle 0; spotbugs 0.
- **Through RenderFo**, docx4j-76's FOs on docx4j df192eb5b:
  - `de9e9b36cc` converts, 28 pages, the note at page 1's foot;
  - `dfa5245504`, with its picture put back in the FO, converts, 6 pages;
  - round 4's eleven documents convert, every page count as on r107.
- **The corpus:** r108 against r107 on the fork's 556 documents, all the same, apart from dates, IDs and the version.
  Every render exits 0 (`corpus/run108.sh`, `cmp108.py`; `out108/` for the next drop).
- **Upstream, on Apache `main` 8c1244295:**
  - `FOP-recovery-node-positions` (e9c4ca691): fop-core 3735 tests, 0 failures; checkstyle clean. Its layout test
    fails without the fix.
  - `FOP-png-profile-colour-type` (f628777bc): the raw PNG tests 21, 0 failures; checkstyle clean.
    `RawPNGProfileColourTypeTestCase` fails without the fix.

A pass would be:
- `de9e9b36cc` and `dfa5245504` complete under strict;
- nothing else moves against b591 (r107);
- every event count is equal.

Handed to docx4j-76 for the gate.

**Gated PASS 2026-11-29** by docx4j-76 on drop r108, the jar hashes confirmed:
- **b595 against b594.** Both are docx4j with CR-089 phase 7 (uncommitted, no FOP code), b595 on r108's three jars and
  b594 on r107. 0 movers, every event count equal, and the four corpora's scoreboards and the 325 probes
  byte-identical. b594 against b593 (docx4j df192eb5b on r107) was 0 movers too, so the line from b591 is unbroken.
- **Under strict** (the same docx4j on r108): `de9e9b36cc` complete, and `dfa5245504` complete.
- **Round 5's 69 problem documents:** 10 complete, 57 refused as before, and 2 lost (V2's f3e7a54724 and 4346e5a5d7,
  the readRaster fallback, set aside by Jason).
- **Round 4's 19 lost:** 15 complete and 4 lost, exactly as on r107 (V2's three, and cb56cc892d).
- **b595 on r108 is the fork's baseline.** docx4j needs no workaround for V3 once this ships.

**Merged** to `2.12-docx4j.3` by fast-forward at cc2465b9a on 2026-11-30, on Jason's word ("merge"). The merged
head's unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`, `JAVA_HOME` set) has jars
equal to r108's, entry for entry.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-r5/fork/` (local; the FO holds corpus text), README.txt there: `v3/` (the picture
in an FO, `V3Probe.java`), `fix97-src/` (the fix as an overlay on r107), `fo-pic/` (the document's FO with its picture
put back).
