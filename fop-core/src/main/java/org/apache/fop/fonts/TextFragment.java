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

/* Modified by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived
 * from Apache FOP 2.11: hook gsub-features, getGsubFeatures as a default method; and parseGsubFeatures, the one
 * reading of a fox:gsub-features value for FO and SVG text (fop/CR-047). See README.md, "Changes from Apache FOP
 * 2.11". */

/* $Id$ */

package org.apache.fop.fonts;

import java.text.CharacterIterator;

/**
 * Encapsulates a sub-sequence (fragement) of a text iterator (or other text source),
 * where begin index and end index are indices into larger text iterator that denote
 * [begin,end) of sub-sequence range. Additionally associated with a designated script
 * (or "auto"), a designated language (or "none"), and a (single) bidi level (or -1
 * if not known).
 */
public interface TextFragment {

    /**
     * Obtain reference to underlying iterator.
     */
    CharacterIterator getIterator();

    /**
     * Obtain beginning index (inclusive) of sub-sequence of fragment in overall text source.
     */
    int getBeginIndex();

    /**
     * Obtain ending index (exclusive) of sub-sequence of fragment in overall text source.
     */
    int getEndIndex();

    /**
     * Obtain associated script (if designated) or "auto" if not.
     */
    String getScript();

    /**
     * Obtain associated language (if designated) or "none" if not.
     */
    String getLanguage();

    /**
     * Obtain associated bidi level (if known) or -1 if not.
     */
    int getBidiLevel();

    /**
     * Obtain character at specified index within this fragment's sub-sequence,
     * where index 0 corresponds to beginning index in overal text source, and
     * subSequenceIndex must be less than ending index - beginning index.
     */
    char charAt(int subSequenceIndex);

    CharSequence subSequence(int startIndex, int endIndex);

    /**
     * A delta over the GSUB features the script's processor would apply, as tokens like
     * {@code -liga} and {@code +clig}, or null for no change.
     *
     * <p>Declared abstract rather than as a Java 8 default method because the checkstyle
     * this build pins, 2.14, cannot parse a default method and fails the whole file.
     * Upstream raised its checkstyle in FOP-3281, so this can become a default method at
     * the merge of Apache's main.</p>
     *
     * @return the delta tokens, or null
     */
    String[] getGsubFeatures();

    /**
     * Splits a {@code fox:gsub-features} value into its tokens: the one reading of the value, for the FO property
     * and for the attribute on SVG text (fop/CR-047).
     * @param value the value
     * @return the tokens, or null when there are none
     */
    static String[] parseGsubFeatures(String value) {
        if (value == null || value.trim().length() == 0) {
            return null;
        }
        return value.trim().split("\\s+");
    }
}
