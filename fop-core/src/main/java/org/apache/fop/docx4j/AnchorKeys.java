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
 * Apache FOP 2.12: the keys of the anchor listener's maps (fop/CR-082); and a marked block's lines, with their page
 * part, column and region (fop/CR-088). See README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.docx4j;

/**
 * The keys of the maps the anchor listener is given (capability {@code anchor-positions}, fop/CR-082, docx4j CR-100
 * D8). The listener is a {@code Consumer<Map<String, Object>>} set per render with
 * {@code FOUserAgent.setAnchorListener}: JDK types only, so that a consumer sets it by reflection and still loads
 * against Apache FOP. A consumer copies these strings rather than referencing this class.
 *
 * <p>It is called while a page is rendered, to PDF or the intermediate format (not on a replay of the intermediate
 * format, which has no areas), once for each id FOP registers: the first area carrying it, on the first page that has
 * it. An inline area ({@link #KIND_INLINE}, a comment's marker, an empty {@code fo:wrapper} with the id) gives its x
 * and its line; a block ({@link #KIND_BLOCK}) its top and bottom. Lengths are in points, on the page: from its top
 * left, y down, before the page's {@code docx4j:paint-transform}.</p>
 * <p>Capability {@code anchor-lines} (fop/CR-088, docx4j CR-100 phase 7): an {@code fo:block} with an id and
 * {@code docx4j:anchor="lines"} is also told of line by line ({@link #KIND_LINE}): once for each of its own line areas
 * (not a nested block's), on every page and in every column it is drawn in, each with its column, its region, its
 * index in the block and its page part's extent. In static content such a block, and the anchors of the inline areas
 * on its lines, are told of on every page the region is painted on; other ids there, as before, on the first. A line
 * holding an inline marked {@code docx4j:change} is told of once for each change on it ({@link #KIND_CHANGE_LINE}),
 * wherever it is drawn, in static content on every page.</p>
 */
public final class AnchorKeys {

    /** String: the area's id. */
    public static final String ID = "id";
    /** String: {@link #KIND_INLINE} or {@link #KIND_BLOCK}. */
    public static final String KIND = "kind";
    /** An inline area: x and the line's extents are given. */
    public static final String KIND_INLINE = "inline";
    /** A block area: x, top and bottom are given. */
    public static final String KIND_BLOCK = "block";
    /**
     * A line area of a block marked {@code docx4j:anchor="lines"} (fop/CR-088): x, the line's extents, {@link #COLUMN},
     * {@link #REGION}, {@link #LINE_INDEX}, {@link #BLOCK_TOP} and {@link #BLOCK_BOTTOM} are given; the id is the
     * block's.
     */
    public static final String KIND_LINE = "line";
    /**
     * A line holding an inline marked {@code docx4j:change} (or the line of a block so marked, or an empty marked
     * block's place), once for each change on the line (fop/CR-088): {@link #CHANGE}, x, the line's extents,
     * {@link #COLUMN}, {@link #REGION}, {@link #BLOCK_TOP} and {@link #BLOCK_BOTTOM} are given; {@link #ID} is the
     * holding block's id, where it has one.
     */
    public static final String KIND_CHANGE_LINE = "change-line";
    /** String, change-line: the change's number, as {@code docx4j:change} gave it. */
    public static final String CHANGE = "change";
    /** Integer, line: the line's column in its span, from 0; -1 outside the body's columns (a region, a footnote). */
    public static final String COLUMN = "column";
    /** String, line: the region the line is drawn in: "body", "before", "after", "start", "end" or "overlay". */
    public static final String REGION = "region";
    /** Integer, line: the line's index in its block, from 0, in the order the lines are drawn across pages and
     *  columns; in static content counted again on each page. */
    public static final String LINE_INDEX = "line-index";
    /** Double, line: the top of the block's part on this page, its space-before as laid out there included (none
     *  where the part begins after a break that dropped it). */
    public static final String BLOCK_TOP = "block-top";
    /** Double, line: the bottom of the block's part on this page, its space-after as laid out there included. */
    public static final String BLOCK_BOTTOM = "block-bottom";
    /** Integer: the page's index in the document, from 0, as the intermediate format's page-index. */
    public static final String PAGE_INDEX = "page-index";
    /** Integer: the page's sequence, from 0 in the document. */
    public static final String PAGE_SEQUENCE = "page-sequence";
    /** Double: the area's start (an inline) or its left edge (a block). */
    public static final String X = "x";
    /** Double, inline: the top of the area's line, its space-before included. */
    public static final String LINE_TOP = "line-top";
    /** Double, inline: the bottom of the area's line, its space-after included. */
    public static final String LINE_BOTTOM = "line-bottom";
    /** Double, inline: the top of the line area itself, without its space-before (the half-leading). */
    public static final String LINE_CONTENT_TOP = "line-content-top";
    /** Double, inline: the bottom of the line area itself, without its space-after. */
    public static final String LINE_CONTENT_BOTTOM = "line-content-bottom";
    /** Boolean, inline: the area is the first on its line. */
    public static final String LINE_START = "line-start";
    /**
     * Boolean: false where the transform at the area rotates, skews or mirrors it; x, the tops and the bottoms are then
     * the transformed points, not a line box or a block box.
     */
    public static final String UPRIGHT = "upright";
    /** Double, block: the top of the block's border box. */
    public static final String TOP = "top";
    /** Double, block: the bottom of the block's border box. */
    public static final String BOTTOM = "bottom";

    private AnchorKeys() {
    }
}
