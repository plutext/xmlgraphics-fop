/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/* Added by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived from
 * Apache FOP 2.12: a raw PNG's samples read in the colour model of its colour type, a colour PNG's embedded profile
 * ignored where it is not an RGB profile (fop/CR-064). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.awt.image.ColorModel;
import java.awt.image.ComponentColorModel;
import java.awt.image.IndexColorModel;

import org.apache.xmlgraphics.image.loader.impl.ImageRawPNG;

/**
 * The colour model a raw PNG's samples are in.
 *
 * <p>xmlgraphics-commons builds a colour PNG's colour model (PNG colour types 2 and 6, RGB and RGB with alpha) on its
 * embedded profile ({@code iCCP}), whatever the profile's colour space. PNG requires an RGB profile there. Given
 * another, a CMYK printer profile say, the model has four colour components where the samples hold three, and FOP read
 * each row as that many: four bytes a pixel from rows of three, past the end of the data ({@code EOFException}, the
 * document lost; docx4j CR-089 round 5's V3, corpus dfa5245504). Such a profile is ignored here and the samples read
 * as RGB, with alpha where the model has it, as a PNG without a profile is read. The grey types are built on a grey
 * colour space whatever their profile, and a palette image on an {@code IndexColorModel}, so a colour space that is
 * neither grey nor RGB can only be a colour PNG's. (fop/CR-064)</p>
 */
public final class RawPNGColorModel {

    private RawPNGColorModel() {
    }

    /**
     * Whether the PNG's colour model was built on an embedded profile of a colour space neither grey nor RGB, which
     * its samples are not in.
     * @param png the PNG
     * @return true where the profile is to be ignored
     */
    public static boolean ignoresProfile(ImageRawPNG png) {
        ColorModel cm = png.getColorModel();
        if (cm == null || cm instanceof IndexColorModel) {
            return false;
        }
        ColorSpace cs = cm.getColorSpace();
        return cs != null && cs.getType() != ColorSpace.TYPE_RGB && cs.getType() != ColorSpace.TYPE_GRAY;
    }

    /**
     * The colour model the PNG's samples are in: the image's own, or, where its profile is ignored, RGB with the
     * image's alpha, in the colour space xmlgraphics-commons gives a colour PNG with no profile (sRGB where the PNG
     * has an {@code sRGB} chunk, linear RGB otherwise).
     * @param png the PNG
     * @return the colour model
     */
    public static ColorModel of(ImageRawPNG png) {
        ColorModel cm = png.getColorModel();
        if (!ignoresProfile(png)) {
            return cm;
        }
        ColorSpace rgb = ColorSpace.getInstance(png.getRenderingIntent() != -1
                ? ColorSpace.CS_sRGB : ColorSpace.CS_LINEAR_RGB);
        return new ComponentColorModel(rgb, cm.hasAlpha(), false, cm.getTransparency(), cm.getTransferType());
    }

    /**
     * The PNG's embedded profile, or null where it is ignored.
     * @param png the PNG
     * @return the profile
     */
    public static ICC_Profile iccProfile(ImageRawPNG png) {
        return ignoresProfile(png) ? null : png.getICCProfile();
    }
}
