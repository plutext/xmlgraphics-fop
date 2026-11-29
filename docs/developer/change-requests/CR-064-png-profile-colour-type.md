# CR-064: a colour PNG's samples are read as RGB where its embedded profile is not an RGB profile

- **Status:** BUILT on branch `CR-064-png-profile-colour-type`, stacked on `CR-063-recovery-node-positions`; not gated,
  not merged.
  - Ordered: by Jason here on 2026-11-29 ("build a fork fix for item 96 and item 97"), after docx4j-76's hand-off of
    docx4j CR-089 round 5.
- **Serves:** Enterprise CR-001 §6.6 item 97, docx4j CR-089 round 5's class V3: `Docx4J.toPDF` lost corpus document
  `dfa5245504…` with an `EOFException` in `ImageRawPNGAdapter.outputContents`.
- **Capability:** none. docx4j's workaround under consideration (the PNG without its `iCCP` chunk, or decoded pixels)
  is not needed with this.
- **Upstream:** FOP's code, reached through xmlgraphics-commons'. To be drafted, with an upstream branch on `main`;
  filing, the push and the pull request are Jason's.
- **Registry:** `fop/CR-064`, to be registered.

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
- **The drop:** §7.

## 6. Not addressed

- **A colour PNG with a grey profile.** The model is then grey, of one component, and the samples are read as grey, a
  third of each row. Nothing tells it from a grey PNG's model short of the colour space's identity, which is
  xmlgraphics-commons' detail, so it is left as it was. Unmeasured, and no document is known to have one.
- **xmlgraphics-commons.** It still builds the model on the profile. A fix there would let FOP's rule go. Not drafted.
- **Other outputs.** Only the PDF and PostScript paths read the raw PNG (`ImageRawPNG`'s only users in `fop-core`).
  The other outputs take the image in another flavour, decoded, which is xmlgraphics-commons' and the JDK's reading.
  They are not touched here, and are unmeasured on this picture.

## 7. Drop and gate

One drop carries `fop/CR-063` and `fop/CR-064`: §7.1 below, when built.

## 8. Tools

`~/fop-session-tools/2026-11-29-cr089-r5/fork/` (local; the FO holds corpus text), README.txt there: `v3/` (the picture
in an FO, `V3Probe.java`), `fix97-src/` (the fix as an overlay on r107), `fo-pic/` (the document's FO with its picture
put back).
