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

/* Modified by Plutext Pty Ltd for the docx4j FO renderer (docx4j-fo-renderer), a modified distribution derived from
 * Apache FOP 2.12: hook text-effects, the text-effect painter called under and over a run's text area, its drawing an
 * artifact, and the text drawn invisibly where it drew the glyphs (fop/CR-043); hook page-paint-transform, a page's
 * content painted in one group under its master's docx4j:paint-transform, and its docx4j:markup-pane filled first
 * (fop/CR-082); hook anchor-positions, each id's position told to the user agent's anchor listener; hook
 * page-overlays, a page's overlay drawn after its regions (fop/CR-082); hook paint-grid, a page's text sizes,
 * baselines, rules, borders and fills painted on its master's docx4j:paint-grid, its glyphs kept where the layout
 * put them (fop/CR-085); hook anchor-lines, the lines of a block marked docx4j:anchor="lines" told to the anchor
 * listener, each with its column, region, index and page part, and in static content on every page; and hook
 * decoration-rules, underlines and line-throughs drawn from the font as Word draws them, on the paint grid, and double
 * where marked (fop/CR-088); and a double border's three parts each on whole units of the paint grid (fop/CR-089). See
 * README.md, "Changes from Apache FOP 2.11". */

/* $Id$ */

package org.apache.fop.render.intermediate;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Stack;
import java.util.function.BiFunction;

import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.apache.batik.parser.AWTTransformProducer;

import org.apache.xmlgraphics.util.QName;
import org.apache.xmlgraphics.xmp.Metadata;
import org.apache.xmlgraphics.xmp.schemas.DublinCoreAdapter;
import org.apache.xmlgraphics.xmp.schemas.DublinCoreSchema;
import org.apache.xmlgraphics.xmp.schemas.XMPBasicAdapter;
import org.apache.xmlgraphics.xmp.schemas.XMPBasicSchema;

import org.apache.fop.Version;
import org.apache.fop.accessibility.StructureTreeElement;
import org.apache.fop.apps.FOPException;
import org.apache.fop.apps.FOUserAgent;
import org.apache.fop.apps.MimeConstants;
import org.apache.fop.area.Area;
import org.apache.fop.area.AreaTreeObject;
import org.apache.fop.area.Block;
import org.apache.fop.area.BlockViewport;
import org.apache.fop.area.BookmarkData;
import org.apache.fop.area.CTM;
import org.apache.fop.area.DestinationData;
import org.apache.fop.area.LineArea;
import org.apache.fop.area.OffDocumentExtensionAttachment;
import org.apache.fop.area.OffDocumentItem;
import org.apache.fop.area.PageSequence;
import org.apache.fop.area.PageViewport;
import org.apache.fop.area.RegionViewport;
import org.apache.fop.area.Trait;
import org.apache.fop.area.inline.AbstractTextArea;
import org.apache.fop.area.inline.BasicLinkArea;
import org.apache.fop.area.inline.FilledArea;
import org.apache.fop.area.inline.ForeignObject;
import org.apache.fop.area.inline.Image;
import org.apache.fop.area.inline.InlineArea;
import org.apache.fop.area.inline.InlineParent;
import org.apache.fop.area.inline.InlineViewport;
import org.apache.fop.area.inline.Leader;
import org.apache.fop.area.inline.Space;
import org.apache.fop.area.inline.SpaceArea;
import org.apache.fop.area.inline.TextArea;
import org.apache.fop.area.inline.WordArea;
import org.apache.fop.datatypes.URISpecification;
import org.apache.fop.docx4j.TextEffectKeys;
import org.apache.fop.fo.extensions.ExtensionAttachment;
import org.apache.fop.fo.extensions.xmp.XMPMetadata;
import org.apache.fop.fonts.Font;
import org.apache.fop.fonts.FontInfo;
import org.apache.fop.fonts.FontTriplet;
import org.apache.fop.fonts.LazyFont;
import org.apache.fop.fonts.Typeface;
import org.apache.fop.render.AbstractPathOrientedRenderer;
import org.apache.fop.render.Renderer;
import org.apache.fop.render.RendererEventProducer;
import org.apache.fop.render.intermediate.extensions.AbstractAction;
import org.apache.fop.render.intermediate.extensions.ActionSet;
import org.apache.fop.render.intermediate.extensions.Bookmark;
import org.apache.fop.render.intermediate.extensions.BookmarkTree;
import org.apache.fop.render.intermediate.extensions.GoToXYAction;
import org.apache.fop.render.intermediate.extensions.Link;
import org.apache.fop.render.intermediate.extensions.NamedDestination;
import org.apache.fop.render.intermediate.extensions.URIAction;
import org.apache.fop.traits.BorderProps;
import org.apache.fop.traits.BorderStyle;
import org.apache.fop.util.CharUtilities;
import org.apache.fop.util.StringUtils;

/**
 * This renderer implementation is an adapter to the {@link IFPainter} interface. It is used
 * to generate content using FOP's intermediate format.
 */
public class IFRenderer extends AbstractPathOrientedRenderer {

    //TODO Many parts of the Renderer infrastructure are using floats (coordinates in points)
    //instead of ints (in millipoints). A lot of conversion to and from is performed.
    //When the new IF is established, the Renderer infrastructure should be revisited so check
    //if optimizations can be done to avoid int->float->int conversions.

    /** logging instance */
    protected static final Log log = LogFactory.getLog(IFRenderer.class);

    /** XML MIME type */
    public static final String IF_MIME_TYPE = MimeConstants.MIME_FOP_IF;

    private IFDocumentHandler documentHandler;
    private IFPainter painter;

    /** If not null, the XMLRenderer will mimic another renderer by using its font setup. */
    protected Renderer mimic;

    private boolean inPageSequence;

    private Stack graphicContextStack = new Stack();
    private Stack viewportDimensionStack = new Stack();
    private IFGraphicContext graphicContext = new IFGraphicContext();

    /** The markup page attributes already reported as not understood, one event for each (fop/CR-082). */
    private final java.util.Set<String> markupAttributesReported = new java.util.HashSet<String>();

    /** Hook anchor-positions (fop/CR-082): the ids already told to the anchor listener. */
    private final java.util.Set<String> anchorsReported = new java.util.HashSet<String>();
    /** Whether the anchor listener failed in this render, and is no longer called. */
    private boolean anchorListenerFailed;
    /** The page sequence being rendered, from 0. */
    private int pageSequenceIndex = -1;
    /** The inverse of the page's paint transform while one is in force, so that positions are given before it. */
    private AffineTransform pagePaintInverse;
    /** fop/CR-085: the page's paint grid, or null */
    private PaintGrid paintGrid;
    /** fop/CR-085: content space's offset from the current coordinates, where {@link #onPaintGrid()} found one */
    private double gridTX;
    private double gridTY;
    //private Stack groupStack = new Stack();

    private Metadata documentMetadata;

    /**
     * Maps XSL-FO element IDs to their on-page XY-positions
     * Must be used in conjunction with the page reference to fully specify the details
     * of a "go-to" action.
     */
    private Map idPositions = new java.util.HashMap();

    /**
     * The "go-to" actions in idGoTos that are not complete yet
     */
    private List unfinishedGoTos = new java.util.ArrayList();
    // can't use a Set because PDFGoTo.equals returns true if the target is the same,
    // even if the object number differs

    /** Maps unique PageViewport key to page indices (for link target handling) */
    protected Map pageIndices = new java.util.HashMap();

    private BookmarkTree bookmarkTree;
    private List deferredDestinations = new java.util.ArrayList();
    private List deferredLinks = new java.util.ArrayList();
    private ActionSet actionSet = new ActionSet();

    private TextUtil textUtil = new TextUtil();

    private Stack<String> ids = new Stack<String>();

    /**
     * Main constructor
     *
     * @param userAgent the user agent that contains configuration details. This cannot be null.
     */
    public IFRenderer(FOUserAgent userAgent) {
        super(userAgent);
    }

    /** {@inheritDoc} */
    public String getMimeType() {
        return IF_MIME_TYPE;
    }

    /**
     * Sets the {@link IFDocumentHandler} to be used by the {@link IFRenderer}.
     * @param documentHandler the {@link IFDocumentHandler}
     */
    public void setDocumentHandler(IFDocumentHandler documentHandler) {
        this.documentHandler = documentHandler;
    }

    /** {@inheritDoc} */
    public void setupFontInfo(FontInfo inFontInfo) throws FOPException {
        if (this.documentHandler == null) {
            this.documentHandler = createDefaultDocumentHandler();
        }
        IFUtil.setupFonts(this.documentHandler, inFontInfo);
        this.fontInfo = inFontInfo;
    }

    private void handleIFException(IFException ife) {
        if (ife.getCause() instanceof SAXException) {
            throw new RuntimeException(ife.getCause());
        } else {
            throw new RuntimeException(ife);
        }
    }

    private void handleIFExceptionWithIOException(IFException ife) throws IOException {
        Throwable cause = ife.getCause();
        if (cause instanceof IOException) {
            throw (IOException) cause;
        } else {
            handleIFException(ife);
        }
    }

    /** {@inheritDoc} */
    public boolean supportsOutOfOrder() {
        return (this.documentHandler != null
                ? this.documentHandler.supportsPagesOutOfOrder() : false);
    }

    /**
     * Returns the document navigation handler if available/supported.
     * @return the document navigation handler or null if not supported
     */
    protected IFDocumentNavigationHandler getDocumentNavigationHandler() {
        return this.documentHandler.getDocumentNavigationHandler();
    }

    /**
     * Indicates whether document navigation features are supported by the document handler.
     * @return true if document navigation features are available
     */
    protected boolean hasDocumentNavigation() {
        return getDocumentNavigationHandler() != null;
    }

    /**
     * Creates a default {@link IFDocumentHandler} when none has been set.
     * @return the default IFDocumentHandler
     */
    protected IFDocumentHandler createDefaultDocumentHandler() {
        FOUserAgent userAgent = getUserAgent();
        IFSerializer serializer = new IFSerializer(new IFContext(userAgent));
        if (userAgent.isAccessibilityEnabled()) {
            userAgent.setStructureTreeEventHandler(serializer.getStructureTreeEventHandler());
        }
        return serializer;
    }

    /** {@inheritDoc} */
    public void startRenderer(OutputStream outputStream)
                throws IOException {
        try {
            if (outputStream != null) {
                StreamResult result = new StreamResult(outputStream);
                if (getUserAgent().getOutputFile() != null) {
                    result.setSystemId(
                            getUserAgent().getOutputFile().toURI().toURL().toExternalForm());
                }
                if (this.documentHandler == null) {
                    this.documentHandler = createDefaultDocumentHandler();
                }
                this.documentHandler.setResult(result);
            }
            super.startRenderer(null);
            if (log.isDebugEnabled()) {
                log.debug("Rendering areas via IF document handler ("
                        + this.documentHandler.getClass().getName() + ")...");
            }
            documentHandler.startDocument();
            documentHandler.startDocumentHeader();
        } catch (IFException e) {
            handleIFExceptionWithIOException(e);
        }
    }

    /** {@inheritDoc} */
    public void stopRenderer() throws IOException {
        try {
            if (this.inPageSequence) {
                documentHandler.endPageSequence();
                this.inPageSequence = false;
            }
            documentHandler.startDocumentTrailer();

            //Wrap up document navigation
            if (hasDocumentNavigation()) {
                finishOpenGoTos();
                Iterator iter = this.deferredDestinations.iterator();
                while (iter.hasNext()) {
                    NamedDestination dest = (NamedDestination)iter.next();
                    iter.remove();
                    getDocumentNavigationHandler().renderNamedDestination(dest);
                }

                if (this.bookmarkTree != null) {
                    getDocumentNavigationHandler().renderBookmarkTree(this.bookmarkTree);
                }
            }

            documentHandler.endDocumentTrailer();
            documentHandler.endDocument();
        } catch (IFException e) {
            handleIFExceptionWithIOException(e);
        }
        pageIndices.clear();
        idPositions.clear();
        actionSet.clear();
        super.stopRenderer();
        log.debug("Rendering finished.");
    }

    @Override
    public void setDocumentLocale(Locale locale) {
        documentHandler.setDocumentLocale(locale);
    }

    /** {@inheritDoc} */
    public void processOffDocumentItem(OffDocumentItem odi) {
        if (odi instanceof DestinationData) {
            // render Destinations
            renderDestination((DestinationData) odi);
        } else if (odi instanceof BookmarkData) {
            // render Bookmark-Tree
            renderBookmarkTree((BookmarkData) odi);
        } else if (odi instanceof OffDocumentExtensionAttachment) {
            ExtensionAttachment attachment = ((OffDocumentExtensionAttachment)odi).getAttachment();
            if (XMPMetadata.CATEGORY.equals(attachment.getCategory())) {
                renderXMPMetadata((XMPMetadata)attachment);
            } else {
                try {
                    this.documentHandler.handleExtensionObject(attachment);
                } catch (IFException ife) {
                    handleIFException(ife);
                }
            }
        }
    }

    private void renderDestination(DestinationData dd) {
        if (!hasDocumentNavigation()) {
            return;
        }
        String targetID = dd.getIDRef();
        if (targetID == null || targetID.length() == 0) {
            throw new IllegalArgumentException("DestinationData must contain a ID reference");
        }
        PageViewport pv = dd.getPageViewport();
        if (pv != null) {
            GoToXYAction action = getGoToActionForID(targetID, pv.getPageIndex());
            NamedDestination namedDestination = new NamedDestination(targetID, action);
            this.deferredDestinations.add(namedDestination);
        } else {
            //Warning already issued by AreaTreeHandler (debug level is sufficient)
            log.debug("Unresolved destination item received: " + dd.getIDRef());
        }
    }

    /**
     * Renders a Bookmark-Tree object
     * @param bookmarks the BookmarkData object containing all the Bookmark-Items
     */
    protected void renderBookmarkTree(BookmarkData bookmarks) {
        assert this.bookmarkTree == null;
        if (!hasDocumentNavigation()) {
            return;
        }
        this.bookmarkTree = new BookmarkTree();
        for (int i = 0; i < bookmarks.getCount(); i++) {
            BookmarkData ext = bookmarks.getSubData(i);
            Bookmark b = renderBookmarkItem(ext);
            bookmarkTree.addBookmark(b);
        }
    }

    private Bookmark renderBookmarkItem(BookmarkData bookmarkItem) {

        String targetID = bookmarkItem.getIDRef();
        if (targetID == null || targetID.length() == 0) {
            throw new IllegalArgumentException("DestinationData must contain a ID reference");
        }
        GoToXYAction action = null;
        PageViewport pv = bookmarkItem.getPageViewport();

        if (pv != null) {
            action = getGoToActionForID(targetID, pv.getPageIndex());
        } else {
            //Warning already issued by AreaTreeHandler (debug level is sufficient)
            log.debug("Bookmark with IDRef \"" + targetID + "\" has a null PageViewport.");
        }

        Bookmark b = new Bookmark(
                bookmarkItem.getBookmarkTitle(),
                bookmarkItem.showChildItems(),
                action);
        for (int i = 0; i < bookmarkItem.getCount(); i++) {
            b.addChildBookmark(renderBookmarkItem(bookmarkItem.getSubData(i)));
        }
        return b;
    }

    private void renderXMPMetadata(XMPMetadata metadata) {
        this.documentMetadata = metadata.getMetadata();
    }

    private GoToXYAction getGoToActionForID(String targetID, int pageIndex) {
        // Already a GoToXY present for this target? If not, create.
        GoToXYAction action = (GoToXYAction)actionSet.get(targetID);
        //GoToXYAction action = (GoToXYAction)idGoTos.get(targetID);
        if (action == null) {
            /* if (pageIndex < 0) {
                //pageIndex = page
            } */
            Point position = (Point)idPositions.get(targetID);
            // can the GoTo already be fully filled in?
            if (pageIndex >= 0 && position != null) {
                action = new GoToXYAction(targetID, pageIndex, position, documentHandler.getContext());
            } else {
                // Not complete yet, can't use getPDFGoTo:
                action = new GoToXYAction(targetID, pageIndex, null, documentHandler.getContext());
                unfinishedGoTos.add(action);
            }
            action = (GoToXYAction)actionSet.put(action);
            //idGoTos.put(targetID, action);
        }
        return action;
    }

    private void finishOpenGoTos() {
        int count = unfinishedGoTos.size();
        if (count > 0) {
            Point defaultPos = new Point(0, 0);  // top-o-page
            while (!unfinishedGoTos.isEmpty()) {
                GoToXYAction action = (GoToXYAction)unfinishedGoTos.get(0);
                noteGoToPosition(action, defaultPos);
            }
            // dysfunctional if pageref is null
        }
    }

    private void noteGoToPosition(GoToXYAction action, Point position) {
        action.setTargetLocation(position);
        try {
            getDocumentNavigationHandler().addResolvedAction(action);
        } catch (IFException ife) {
            handleIFException(ife);
        }
        unfinishedGoTos.remove(action);
    }

    private void noteGoToPosition(GoToXYAction action, PageViewport pv, Point position) {
        action.setPageIndex(pv.getPageIndex());
        noteGoToPosition(action, position);
    }

    private void saveAbsolutePosition(String id, PageViewport pv,
            int relativeIPP, int relativeBPP, AffineTransform tf) {
        Point position = new Point(relativeIPP, relativeBPP);
        tf.transform(position, position);
        idPositions.put(id, position);
        // is there already a GoTo action waiting to be completed?
        GoToXYAction action = (GoToXYAction)actionSet.get(id);
        if (action != null) {
            noteGoToPosition(action, pv, position);
        }
    }

    private void saveAbsolutePosition(String id, int relativeIPP, int relativeBPP) {
        saveAbsolutePosition(id, this.currentPageViewport,
                             relativeIPP, relativeBPP, graphicContext.getTransform());
    }

    private void saveBlockPosIfTargetable(Block block) {
        String id = getTargetableID(block);
        if (hasDocumentNavigation() && id != null) {
            // FIXME: Like elsewhere in the renderer code, absolute and relative
            //        directions are happily mixed here. This makes sure that the
            //        links point to the right location, but it is not correct.
            int ipp = block.getXOffset();
            int bpp = block.getYOffset() + block.getSpaceBefore();
            int positioning = block.getPositioning();
            if (!(positioning == Block.FIXED || positioning == Block.ABSOLUTE)) {
                ipp += currentIPPosition;
                bpp += currentBPPosition;
            }
            saveAbsolutePosition(id, currentPageViewport, ipp, bpp, graphicContext.getTransform());
        }
    }

    private void saveInlinePosIfTargetable(InlineArea inlineArea) {
        String id = getTargetableID(inlineArea);
        if (hasDocumentNavigation() && id != null) {
            int extraMarginBefore = 5000; // millipoints
            int ipp = currentIPPosition;
            int bpp = currentBPPosition
                + inlineArea.getBlockProgressionOffset() - extraMarginBefore;
            saveAbsolutePosition(id, ipp, bpp);
        }
    }

    private String getTargetableID(Area area) {
        String id = (String) area.getTrait(Trait.PROD_ID);
        if (id == null || id.length() == 0
            || !currentPageViewport.isFirstWithID(id)
            || idPositions.containsKey(id)) {
            return null;
        } else {
            return id;
        }
    }

    /** {@inheritDoc} */
    public void startPageSequence(PageSequence pageSequence) {
        pageSequenceIndex++;
        try {
            if (this.inPageSequence) {
                documentHandler.endPageSequence();
                documentHandler.getContext().setLanguage(null);
            } else {
                if (this.documentMetadata == null) {
                    this.documentMetadata = createDefaultDocumentMetadata();
                }
                documentHandler.handleExtensionObject(this.documentMetadata);
                documentHandler.endDocumentHeader();
                this.inPageSequence = true;
            }
            establishForeignAttributes(pageSequence.getForeignAttributes());
            documentHandler.getContext().setLanguage(pageSequence.getLocale());
            documentHandler.startPageSequence(null);
            resetForeignAttributes();
            processExtensionAttachments(pageSequence);
        } catch (IFException e) {
            handleIFException(e);
        }
    }

    private Metadata createDefaultDocumentMetadata() {
        Metadata xmp = new Metadata();
        DublinCoreAdapter dc = DublinCoreSchema.getAdapter(xmp);
        if (getUserAgent().getTitle() != null) {
            dc.setTitle(getUserAgent().getTitle());
        }
        if (getUserAgent().getAuthor() != null) {
            dc.addCreator(getUserAgent().getAuthor());
        }
        if (getUserAgent().getKeywords() != null) {
            dc.addSubject(getUserAgent().getKeywords());
        }
        XMPBasicAdapter xmpBasic = XMPBasicSchema.getAdapter(xmp);
        if (getUserAgent().getProducer() != null) {
            xmpBasic.setCreatorTool(getUserAgent().getProducer());
        } else {
            xmpBasic.setCreatorTool(Version.getVersion());
        }
        xmpBasic.setMetadataDate(new java.util.Date());
        if (getUserAgent().getCreationDate() != null) {
            xmpBasic.setCreateDate(getUserAgent().getCreationDate());
        } else {
            xmpBasic.setCreateDate(xmpBasic.getMetadataDate());
        }
        return xmp;
    }

    /** {@inheritDoc} */
    public void preparePage(PageViewport page) {
        super.preparePage(page);
    }

    /**
     * Hook page-paint-transform (fop/CR-082): Word's markup page. Where the page's master carries
     * {@code docx4j:paint-transform}, the page's content is painted in one group under it, pushed on the base graphic
     * context so that a fixed container's break out of the state stack keeps it; links, destinations and pattern
     * matrices take it through the current transform. Where it carries {@code docx4j:markup-pane}, the pane is filled
     * first, inside the group, with no region type, so that a tagged PDF doesn't mark it as the previous page's footer.
     * The group is drawn content in the intermediate format, so a replay paints it once.
     * @return true where a group was opened or a pane drawn, and {@link #endMarkupPage()} must follow the content
     */
    private boolean startMarkupPage(PageViewport page, Dimension dim) throws IFException {
        String transformValue = page.getForeignAttributeValue(MarkupPage.PAINT_TRANSFORM);
        String paneValue = page.getForeignAttributeValue(MarkupPage.MARKUP_PANE);
        if (transformValue == null && paneValue == null) {
            return false;
        }
        AffineTransform transform = null;
        if (transformValue != null) {
            transform = MarkupPage.paintTransform(transformValue, dim.height);
            if (transform == null) {
                markupAttributeIgnored(MarkupPage.PAINT_TRANSFORM, transformValue);
            }
        }
        Rectangle pane = null;
        if (paneValue != null) {
            pane = MarkupPage.pane(paneValue);
            if (pane == null) {
                markupAttributeIgnored(MarkupPage.MARKUP_PANE, paneValue);
            }
        }
        if (transform == null && pane == null) {
            return false;
        }
        // a fresh base context, since dropping the groups doesn't undo its transform
        graphicContext = new IFGraphicContext();
        if (transform != null) {
            try {
                pagePaintInverse = transform.createInverse();
            } catch (java.awt.geom.NoninvertibleTransformException e) {
                pagePaintInverse = null; // not with k above 0
            }
            IFGraphicContext.Group group = new IFGraphicContext.Group(transform);
            graphicContext.pushGroup(group);
            group.start(painter);
        }
        if (pane != null) {
            documentHandler.getContext().setRegionType((String) null);
            painter.fillRect(pane, MarkupPage.PANE_COLOR);
        }
        return true;
    }

    /**
     * Hook page-overlays (fop/CR-082): the page's overlay, after its regions and inside the page's group, from the
     * page's origin, with no region type, so that a tagged PDF marks what has no structure a plain artifact.
     */
    @Override
    protected void renderPageAreas(org.apache.fop.area.Page page) {
        super.renderPageAreas(page);
        Block overlay = page.getOverlay();
        if (overlay == null) {
            return;
        }
        documentHandler.getContext().setRegionType((String) null);
        currentIPPosition = 0;
        currentBPPosition = 0;
        currentRegion = "overlay";
        renderBlock(overlay);
        currentRegion = null;
    }

    /** Ends the page group {@link #startMarkupPage(PageViewport, Dimension)} opened (fop/CR-082). */
    private void endMarkupPage() throws IFException {
        pagePaintInverse = null;
        IFGraphicContext.Group[] groups = graphicContext.dropGroups();
        for (int i = groups.length - 1; i >= 0; i--) {
            groups[i].end(painter);
        }
        graphicContext = new IFGraphicContext();
    }

    /** Hook paint-grid (fop/CR-085): the grid the page's master names, or null. */
    private PaintGrid readPaintGrid(PageViewport page) {
        String value = page.getForeignAttributeValue(PaintGrid.ATTRIBUTE);
        if (value == null) {
            return null;
        }
        PaintGrid grid = PaintGrid.valueOf(value);
        if (grid == null) {
            markupAttributeIgnored(PaintGrid.ATTRIBUTE, value);
        }
        return grid;
    }

    /**
     * Hook paint-grid (fop/CR-085): whether what is painted next goes on the page's paint grid, which it does where
     * the page has one and the current coordinates are content space moved, neither scaled nor turned; it notes the
     * move for {@link #gridX(double)} and {@link #gridY(double)}.
     */
    private boolean onPaintGrid() {
        if (paintGrid == null) {
            return false;
        }
        AffineTransform t = anchorTransform();
        if (!PaintGrid.isTranslation(t)) {
            return false;
        }
        gridTX = t.getTranslateX();
        gridTY = t.getTranslateY();
        return true;
    }

    /** An x in the current coordinates, millipoints, on the paint grid (fop/CR-085). */
    private double gridX(double x) {
        return paintGrid.snap(x + gridTX) - gridTX;
    }

    /** A y in the current coordinates, millipoints, on the paint grid (fop/CR-085). */
    private double gridY(double y) {
        return paintGrid.snap(y + gridTY) - gridTY;
    }

    private void markupAttributeIgnored(QName attribute, String value) {
        if (markupAttributesReported.add(attribute.getQName() + "=" + value)) {
            RendererEventProducer.Provider.get(getUserAgent().getEventBroadcaster())
                    .markupPageAttributeIgnored(this, attribute.getQName(), value);
        }
    }

    /** {@inheritDoc} */
    public void renderPage(PageViewport page) throws IOException, FOPException {
        if (log.isTraceEnabled()) {
            log.trace("renderPage() " + page);
        }
        try {
            pageIndices.put(page.getKey(), page.getPageIndex());
            Rectangle viewArea = page.getViewArea();
            Dimension dim = new Dimension(viewArea.width, viewArea.height);

            establishForeignAttributes(page.getForeignAttributes());
            documentHandler.getContext().setPageIndex(page.getPageIndex());
            documentHandler.getContext().setPageNumber(page.getPageNumber());
            documentHandler.startPage(page.getPageIndex(), page.getPageNumberString(),
                    page.getSimplePageMasterName(), dim);
            resetForeignAttributes();
            documentHandler.startPageHeader();

            //Add page attachments to page header
            processExtensionAttachments(page);

            documentHandler.endPageHeader();
            this.painter = documentHandler.startPageContent();
            boolean markupPage = startMarkupPage(page, dim);
            paintGrid = readPaintGrid(page);
            super.renderPage(page);
            paintGrid = null;
            if (markupPage) {
                endMarkupPage();
            }
            this.painter = null;
            documentHandler.endPageContent();

            documentHandler.startPageTrailer();
            if (hasDocumentNavigation()) {
                Iterator iter = this.deferredLinks.iterator();
                while (iter.hasNext()) {
                    Link link = (Link)iter.next();
                    iter.remove();
                    getDocumentNavigationHandler().renderLink(link);
                }
            }
            documentHandler.endPageTrailer();

            establishForeignAttributes(page.getForeignAttributes());
            documentHandler.endPage();
            documentHandler.getContext().setPageIndex(-1);
            resetForeignAttributes();
        } catch (IFException e) {
            handleIFException(e);
        }
    }

    private void processExtensionAttachments(AreaTreeObject area) throws IFException {
        if (area.hasExtensionAttachments()) {
            for (ExtensionAttachment attachment : area.getExtensionAttachments()) {
                this.documentHandler.handleExtensionObject(attachment);
            }
        }
    }

    private void establishForeignAttributes(Map foreignAttributes) {
        documentHandler.getContext().setForeignAttributes(foreignAttributes);
    }

    private void resetForeignAttributes() {
        documentHandler.getContext().resetForeignAttributes();
    }

    private void establishStructureTreeElement(StructureTreeElement structureTreeElement) {
        documentHandler.getContext().setStructureTreeElement(structureTreeElement);
    }

    private void resetStructurePointer() {
        documentHandler.getContext().resetStructureTreeElement();
    }

    /** {@inheritDoc} */
    protected void saveGraphicsState() {
        graphicContextStack.push(graphicContext);
        graphicContext = (IFGraphicContext)graphicContext.clone();
    }

    /** {@inheritDoc} */
    protected void restoreGraphicsState() {
        while (graphicContext.getGroupStackSize() > 0) {
            IFGraphicContext.Group[] groups = graphicContext.dropGroups();
            for (int i = groups.length - 1; i >= 0; i--) {
                try {
                    groups[i].end(painter);
                } catch (IFException ife) {
                    handleIFException(ife);
                }
            }
        }
        graphicContext = (IFGraphicContext)graphicContextStack.pop();
    }

    private void pushGroup(IFGraphicContext.Group group) {
        graphicContext.pushGroup(group);
        try {
            group.start(painter);
        } catch (IFException ife) {
            handleIFException(ife);
        }
    }

    /** {@inheritDoc} */
    protected List breakOutOfStateStack() {
        log.debug("Block.FIXED --> break out");
        List breakOutList = new java.util.ArrayList();
        while (!this.graphicContextStack.empty()) {
            //Handle groups
            IFGraphicContext.Group[] groups = graphicContext.getGroups();
            for (int j = groups.length - 1; j >= 0; j--) {
                try {
                    groups[j].end(painter);
                } catch (IFException ife) {
                    handleIFException(ife);
                }
            }

            breakOutList.add(0, this.graphicContext);
            graphicContext = (IFGraphicContext)graphicContextStack.pop();
        }
        return breakOutList;
    }

    /** {@inheritDoc} */
    protected void restoreStateStackAfterBreakOut(List breakOutList) {
        log.debug("Block.FIXED --> restoring context after break-out");
        for (Object aBreakOutList : breakOutList) {
            graphicContextStack.push(graphicContext);
            this.graphicContext = (IFGraphicContext) aBreakOutList;

            //Handle groups
            IFGraphicContext.Group[] groups = graphicContext.getGroups();
            for (IFGraphicContext.Group group : groups) {
                try {
                    group.start(painter);
                } catch (IFException ife) {
                    handleIFException(ife);
                }
            }
        }
        log.debug("restored.");
    }

    /** {@inheritDoc} */
    protected void concatenateTransformationMatrix(AffineTransform at) {
        if (!at.isIdentity()) {
            concatenateTransformationMatrixMpt(ptToMpt(at), false);
        }
    }

    private void concatenateTransformationMatrixMpt(AffineTransform at, boolean force) {
        if (force || !at.isIdentity()) {
            if (log.isTraceEnabled()) {
                log.trace("-----concatenateTransformationMatrix: " + at);
            }
            IFGraphicContext.Group group = new IFGraphicContext.Group(at);
            pushGroup(group);
        }
    }

    /** {@inheritDoc} */
    protected void beginTextObject() {
        //nop - Ignore, handled by painter internally
    }

    /** {@inheritDoc} */
    protected void endTextObject() {
        //nop - Ignore, handled by painter internally
    }

    /** {@inheritDoc} */
    protected void renderRegionViewport(RegionViewport viewport) {
        Dimension dim = new Dimension(viewport.getIPD(), viewport.getBPD());
        viewportDimensionStack.push(dim);
        documentHandler.getContext().setRegionType(viewport.getRegionReference().getRegionClass());
        String outerRegion = currentRegion;
        currentRegion = regionName(viewport.getRegionReference().getRegionClass());
        super.renderRegionViewport(viewport);
        currentRegion = outerRegion;
        viewportDimensionStack.pop();
    }

    /** Hook anchor-lines (fop/CR-088): the region being drawn, as {@code AnchorKeys.REGION} names it, or null. */
    private String currentRegion;
    /** Hook anchor-lines (fop/CR-088): the column of the body being drawn, from 0, or -1 outside the columns. */
    private int currentColumn = -1;

    private static String regionName(int regionClass) {
        switch (regionClass) {
        case org.apache.fop.fo.Constants.FO_REGION_BODY:
            return "body";
        case org.apache.fop.fo.Constants.FO_REGION_BEFORE:
            return "before";
        case org.apache.fop.fo.Constants.FO_REGION_AFTER:
            return "after";
        case org.apache.fop.fo.Constants.FO_REGION_START:
            return "start";
        case org.apache.fop.fo.Constants.FO_REGION_END:
            return "end";
        default:
            return null;
        }
    }

    /** @return whether static content is being drawn: a region other than the body (fop/CR-088) */
    private boolean inStaticRegion() {
        return currentRegion != null && !"body".equals(currentRegion) && !"overlay".equals(currentRegion);
    }

    /** Hook anchor-lines (fop/CR-088): the column being drawn. */
    @Override
    protected void renderFlow(org.apache.fop.area.NormalFlow flow) {
        int outer = currentColumn;
        currentColumn = columnIndex;
        super.renderFlow(flow);
        currentColumn = outer;
    }

    /** {@inheritDoc} */
    protected void renderBlockViewport(BlockViewport bv, List children) {
        //Essentially the same code as in the super class but optimized for the IF

        // Handle new layer.
        boolean inNewLayer = false;
        if (maybeStartLayer(bv)) {
            inNewLayer = true;
        }

        //This is the content-rect
        Dimension dim = new Dimension(bv.getIPD(), bv.getBPD());
        viewportDimensionStack.push(dim);

        // save positions
        int saveIP = currentIPPosition;
        int saveBP = currentBPPosition;

        CTM ctm = bv.getCTM();
        int borderPaddingStart = bv.getBorderAndPaddingWidthStart();
        int borderPaddingBefore = bv.getBorderAndPaddingWidthBefore();

        if (bv.getPositioning() == Block.ABSOLUTE
                || bv.getPositioning() == Block.FIXED) {

            //For FIXED, we need to break out of the current viewports to the
            //one established by the page. We save the state stack for restoration
            //after the block-container has been painted. See below.
            List breakOutList = null;
            if (bv.getPositioning() == Block.FIXED) {
                breakOutList = breakOutOfStateStack();
            }

            AffineTransform positionTransform = new AffineTransform();
            positionTransform.translate(bv.getXOffset(), bv.getYOffset());

            //"left/"top" (bv.getX/YOffset()) specify the position of the content rectangle
            positionTransform.translate(-borderPaddingStart, -borderPaddingBefore);

            //Free transformation for the block-container viewport
            String transf;
            transf = bv.getForeignAttributeValue(FOX_TRANSFORM);
            if (transf != null) {
                AffineTransform freeTransform = AWTTransformProducer.createAffineTransform(transf);
                positionTransform.concatenate(freeTransform);
            }

            saveGraphicsState();
            //Viewport position
            concatenateTransformationMatrixMpt(positionTransform, false);

            //Background and borders
            float bpwidth = (borderPaddingStart + bv.getBorderAndPaddingWidthEnd());
            float bpheight = (borderPaddingBefore + bv.getBorderAndPaddingWidthAfter());
            drawBackAndBorders(bv, 0, 0,
                    (dim.width + bpwidth) / 1000f, (dim.height + bpheight) / 1000f);

            //Shift to content rectangle after border painting
            AffineTransform contentRectTransform = new AffineTransform();
            contentRectTransform.translate(borderPaddingStart, borderPaddingBefore);
            concatenateTransformationMatrixMpt(contentRectTransform, false);

            //saveGraphicsState();
            //Set up coordinate system for content rectangle
            AffineTransform contentTransform = ctm.toAffineTransform();
            //concatenateTransformationMatrixMpt(contentTransform);
            startViewport(contentTransform, bv.getClipRectangle());

            currentIPPosition = 0;
            currentBPPosition = 0;
            renderBlocks(bv, children);

            endViewport();
            //restoreGraphicsState();
            restoreGraphicsState();

            if (breakOutList != null) {
                restoreStateStackAfterBreakOut(breakOutList);
            }

            currentIPPosition = saveIP;
            currentBPPosition = saveBP;
        } else {

            currentBPPosition += bv.getSpaceBefore();

            //borders and background in the old coordinate system
            handleBlockTraits(bv);

            //Advance to start of content area
            currentIPPosition += bv.getStartIndent();

            CTM tempctm = new CTM(containingIPPosition, currentBPPosition);
            ctm = tempctm.multiply(ctm);

            //Now adjust for border/padding
            currentBPPosition += borderPaddingBefore;

            startVParea(ctm, bv.getClipRectangle());
            currentIPPosition = 0;
            currentBPPosition = 0;
            renderBlocks(bv, children);
            endVParea();

            currentIPPosition = saveIP;
            currentBPPosition = saveBP;

            currentBPPosition += bv.getAllocBPD();
        }
        viewportDimensionStack.pop();
        maybeEndLayer(bv, inNewLayer);
    }

    /** {@inheritDoc} */
    public void renderInlineViewport(InlineViewport viewport) {
        StructureTreeElement structElem
                = (StructureTreeElement) viewport.getTrait(Trait.STRUCTURE_TREE_ELEMENT);
        establishStructureTreeElement(structElem);
        pushID(viewport);
        Dimension dim = new Dimension(viewport.getIPD(), viewport.getBPD());
        viewportDimensionStack.push(dim);
        super.renderInlineViewport(viewport);
        viewportDimensionStack.pop();
        resetStructurePointer();
        popID(viewport);
    }

    /** {@inheritDoc} */
    protected void startVParea(CTM ctm, Rectangle clippingRect) {
        if (log.isTraceEnabled()) {
            log.trace("startVParea() ctm=" + ctm + ", clippingRect=" + clippingRect);
        }
        AffineTransform at = new AffineTransform(ctm.toArray());
        startViewport(at, clippingRect);
        if (log.isTraceEnabled()) {
            log.trace("startVPArea: " + at + " --> " + graphicContext.getTransform());
        }
    }

    private void startViewport(AffineTransform at, Rectangle clipRect) {
        saveGraphicsState();
        try {
            IFGraphicContext.Viewport viewport = new IFGraphicContext.Viewport(
                    at, (Dimension)viewportDimensionStack.peek(), clipRect);
            graphicContext.pushGroup(viewport);
            viewport.start(painter);
        } catch (IFException e) {
            handleIFException(e);
        }
    }

    /** {@inheritDoc} */
    protected void endVParea() {
        log.trace("endVParea()");
        endViewport();
        if (log.isTraceEnabled()) {
            log.trace("endVPArea() --> " + graphicContext.getTransform());
        }
    }

    private void endViewport() {
        restoreGraphicsState();
    }

    /** {@inheritDoc} */
    protected void startLayer(String layer) {
        if (log.isTraceEnabled()) {
            log.trace("startLayer() layer=" + layer);
        }
        saveGraphicsState();
        pushGroup(new IFGraphicContext.Group(layer));
    }

    /** {@inheritDoc} */
    protected void endLayer() {
        if (log.isTraceEnabled()) {
            log.trace("endLayer()");
        }
        restoreGraphicsState();
    }

    /** {@inheritDoc} */
    protected void renderInlineArea(InlineArea inlineArea) {
        reportInlineAnchor(inlineArea);
        saveInlinePosIfTargetable(inlineArea);
        pushID(inlineArea);
        super.renderInlineArea(inlineArea);
        popID(inlineArea);
    }

    /** {@inheritDoc} */
    public void renderInlineParent(InlineParent ip) {
        // stuff we only need if a link must be created:
        Rectangle ipRect = null;
        AbstractAction action = null;
        // make sure the rect is determined *before* calling super!
        int ipp = currentIPPosition;
        int bpp = currentBPPosition + ip.getBlockProgressionOffset();
        ipRect = new Rectangle(ipp, bpp, ip.getIPD(), ip.getBPD());
        AffineTransform transform = graphicContext.getTransform();
        ipRect = transform.createTransformedShape(ipRect).getBounds();

        // render contents
        super.renderInlineParent(ip);

        boolean linkTraitFound = false;

        // try INTERNAL_LINK first
        Trait.InternalLink intLink = (Trait.InternalLink) ip.getTrait(Trait.INTERNAL_LINK);
        if (intLink != null) {
            linkTraitFound = true;
            String pvKey = intLink.getPVKey();
            String idRef = intLink.getIDRef();
            boolean pvKeyOK = pvKey != null && pvKey.length() > 0;
            boolean idRefOK = idRef != null && idRef.length() > 0;
            if (pvKeyOK && idRefOK) {
                Integer pageIndex = (Integer)pageIndices.get(pvKey);
                action = getGoToActionForID(idRef, (pageIndex != null ? pageIndex : -1));
            } else {
                //Warnings already issued by AreaTreeHandler
            }
        }

        // no INTERNAL_LINK, look for EXTERNAL_LINK
        if (!linkTraitFound) {
            Trait.ExternalLink extLink = (Trait.ExternalLink) ip.getTrait(Trait.EXTERNAL_LINK);
            if (extLink != null) {
                String extDest = extLink.getDestination();
                if (extDest != null && extDest.length() > 0) {
                    linkTraitFound = true;
                    action = new URIAction(extDest, extLink.newWindow(), extLink.getAltText());
                    action = actionSet.put(action);
                }
            }
        }

        // warn if link trait found but not allowed, else create link
        if (linkTraitFound) {
            StructureTreeElement structElem
                    = (StructureTreeElement) ip.getTrait(Trait.STRUCTURE_TREE_ELEMENT);
            action.setStructureTreeElement(structElem);
            Link link = new Link(action, ipRect);
            this.deferredLinks.add(link);
        } else if (ip instanceof BasicLinkArea) {
            BasicLinkArea linkArea = (BasicLinkArea) ip;
            if (linkArea.getResolver() != null) {
                String id = linkArea.getResolver().getIDRefs()[0];
                action = getGoToActionForID(id, -1);
                Link link = new Link(action, ipRect);
                this.deferredLinks.add(link);
            }
        }
    }

    /** {@inheritDoc} */
    protected void renderBlock(Block block) {
        if (log.isTraceEnabled()) {
            log.trace("renderBlock() " + block);
        }
        reportBlockAnchor(block);
        markLinesBlock(block);
        markBlockPart(block);
        blockStack.push(block);
        saveBlockPosIfTargetable(block);
        pushID(block);
        IFContext context = documentHandler.getContext();
        Locale oldLocale = context.getLanguage();
        context.setLanguage(block.getLocale());
        String oldLocation = context.getLocation();
        context.setLocation(block.getLocation());
        super.renderBlock(block);
        context.setLocation(oldLocation);
        context.setLanguage(oldLocale);
        popID(block);
        blockStack.pop();
        linesBlocks.remove(block);
        reportEmptyChangeBlock(block);
        blockParts.remove(block);
    }

    private void pushID(Area area) {
        String prodID = (String) area.getTrait(Trait.PROD_ID);
        if (prodID != null) {
            ids.push(prodID);
            documentHandler.getContext().setID(prodID);
        }
    }

    private void popID(Area area) {
        String prodID = (String) area.getTrait(Trait.PROD_ID);
        if (prodID != null) {
            ids.pop();
            documentHandler.getContext().setID(ids.empty() ? "" : ids.peek());
        }
    }

    private Typeface getTypeface(String fontName) {
        Typeface tf = fontInfo.getFonts().get(fontName);
        if (tf instanceof LazyFont) {
            tf = ((LazyFont)tf).getRealFont();
        }
        return tf;
    }

    /** {@inheritDoc} */
    protected void renderText(TextArea text) {
        if (log.isTraceEnabled()) {
            log.trace("renderText() " + text);
        }
        renderInlineAreaBackAndBorders(text);
        Color ct = (Color) text.getTrait(Trait.COLOR);

        beginTextObject();

        String fontName = getInternalFontNameForArea(text);
        int size = (Integer) text.getTrait(Trait.FONT_SIZE);
        // fop/CR-085: on the page's paint grid, the size painted (a sub- or superscript's apart) and the baseline
        boolean onGrid = onPaintGrid();
        int paintedSize = onGrid && !text.isBaselineShifted() ? paintGrid.size(size) : size;
        StructureTreeElement structElem
                = (StructureTreeElement) text.getTrait(Trait.STRUCTURE_TREE_ELEMENT);
        establishStructureTreeElement(structElem);

        // This assumes that *all* CIDFonts use a /ToUnicode mapping
        Typeface tf = getTypeface(fontName);

        FontTriplet triplet = (FontTriplet)text.getTrait(Trait.FONT);
        try {
            painter.setFont(triplet.getName(), triplet.getStyle(), triplet.getWeight(),
                    "normal", paintedSize, ct);
        } catch (IFException e) {
            handleIFException(e);
        }

        int rx = currentIPPosition + text.getBorderAndPaddingWidthStart();
        int bl = currentBPPosition + text.getBlockProgressionOffset() + text.getBaselineOffset();
        if (onGrid) {
            bl = (int) Math.round(gridY(bl));
        }
        textUtil.flush();
        textUtil.setStartPosition(rx, bl);
        textUtil.setSpacing(text.getTextLetterSpaceAdjust(), text.getTextWordSpaceAdjust());
        textUtil.setPaintedSize(paintedSize == size ? null : getFontFromArea(text), triplet, paintedSize);
        documentHandler.getContext().setHyphenated(text.isHyphenated());
        super.renderText(text);

        // fop/CR-043: a run's text effects, drawn by the text-effect painter under its group's text and over it
        EffectGroup group = textEffectGroup(text, tf, triplet, ct, rx, bl, structElem);
        if (group != null && group.invisible) {
            establishForeignAttributes(TextEffectPainting.INVISIBLE_ATTRIBUTES);
        }
        textUtil.flush();
        if (group != null && group.invisible) {
            resetForeignAttributes();
        }
        if (group != null && group.areas.get(group.areas.size() - 1) == text) {
            paintTextEffect(group.painter, group.id, group.run, TextEffectKeys.PHASE_OVER, group.x, group.y,
                    structElem);
            effectGroup = null;
        }
        if (group == null || !group.decorationsDrawn) {
            renderTextDecoration(tf, size, text, bl, rx);
        }
        documentHandler.getContext().setHyphenated(false);
        resetStructurePointer();
    }

    /** A run's text on a line in one font, which the text-effect painter draws as one (fop/CR-043). */
    private static final class EffectGroup {
        final String id;
        final BiFunction<String, Map<String, Object>, Map<String, Object>> painter;
        final List<TextArea> areas;
        final Map<String, Object> run;
        /** the group's start on its baseline, in the coordinates of the painter */
        final int x;
        final int y;
        boolean invisible;
        boolean decorationsDrawn;

        EffectGroup(String id, BiFunction<String, Map<String, Object>, Map<String, Object>> painter,
                List<TextArea> areas, Map<String, Object> run, int x, int y) {
            this.id = id;
            this.painter = painter;
            this.areas = areas;
            this.run = run;
            this.x = x;
            this.y = y;
        }

        boolean holds(TextArea text) {
            for (TextArea a : areas) {
                if (a == text) {
                    return true;
                }
            }
            return false;
        }
    }

    /** The text-effect group being drawn, from its first area's under call to its last area's over call. */
    private EffectGroup effectGroup;

    /** The line being drawn, for a text-effect group's areas (fop/CR-043 §10): a line's inline areas don't know their
     *  line, the line manager adding them without setting it. */
    private LineArea currentLine;

    /** {@inheritDoc} */
    @Override
    protected void renderLineArea(LineArea line) {
        LineArea outer = currentLine;
        int outerTop = currentLineTop;
        InlineArea outerFirst = currentLineFirst;
        currentLine = line;
        currentLineTop = currentBPPosition;
        currentLineFirst = firstLeaf(line.getInlineAreas());
        reportLineAnchor(line);
        reportChangeLines(line);
        super.renderLineArea(line);
        currentLine = outer;
        currentLineTop = outerTop;
        currentLineFirst = outerFirst;
    }

    /** The current line's top, its space-before included, in the current context (fop/CR-082). */
    private int currentLineTop;
    /** The first leaf area of the current line (fop/CR-082). */
    private InlineArea currentLineFirst;

    private static InlineArea firstLeaf(List<InlineArea> areas) {
        InlineArea first = (areas == null || areas.isEmpty()) ? null : areas.get(0);
        while (first instanceof InlineParent) {
            List<InlineArea> children = ((InlineParent) first).getChildAreas();
            if (children == null || children.isEmpty()) {
                break;
            }
            first = children.get(0);
        }
        return first;
    }

    /**
     * Hook anchor-positions (fop/CR-082): the id an area carries, where the anchor listener is set and the id is told
     * for the first time, on the first page that has it; else null.
     */
    private String anchorID(Area area) {
        if (anchorListenerFailed || getUserAgent().getAnchorListener() == null) {
            return null;
        }
        String id = (String) area.getTrait(Trait.PROD_ID);
        if (id == null || id.length() == 0) {
            return null;
        }
        if (area instanceof InlineArea && inStaticRegion() && !blockStack.isEmpty()
                && linesBlocks.containsKey(blockStack.peek())) {
            // hook anchor-lines (fop/CR-088): an anchor on a marked block's line in static content, on every page
            return anchorsReported.contains(perPage(id)) ? null : id;
        }
        if (!currentPageViewport.isFirstWithID(id) || anchorsReported.contains(id)) {
            return null;
        }
        return id;
    }

    /** The key an id told of on each page is kept under: the id and the page (fop/CR-088). */
    private String perPage(String id) {
        return id + '\u0000' + currentPageViewport.getPageIndex();
    }

    /** Hook anchor-lines (fop/CR-088): the blocks being drawn, innermost on top. */
    private final java.util.Deque<Block> blockStack = new java.util.ArrayDeque<Block>();
    /** Hook anchor-lines (fop/CR-088): the marked blocks being drawn, each its id and its part's top and bottom (the
     *  spaces as laid out included), in the coordinates its lines are drawn in. */
    private final java.util.IdentityHashMap<Block, Object[]> linesBlocks
            = new java.util.IdentityHashMap<Block, Object[]>();
    /** Hook anchor-lines (fop/CR-088): the next line index of each marked block, by its id (and page, in static
     *  content). */
    private final Map<String, Integer> lineIndexes = new HashMap<String, Integer>();

    /**
     * Hook anchor-lines (fop/CR-088): where a block marked {@code docx4j:anchor="lines"} with an id is drawn, keeps
     * its part's top and bottom, its space-before and space-after as laid out included, for its lines' calls.
     */
    private void markLinesBlock(Block block) {
        if (anchorListenerFailed || getUserAgent().getAnchorListener() == null
                || !org.apache.fop.layoutmgr.BlockLayoutManager.LINES.equals(
                        block.getForeignAttributeValue(org.apache.fop.layoutmgr.BlockLayoutManager.ANCHOR))) {
            return;
        }
        String id = (String) block.getTrait(Trait.PROD_ID);
        if (id == null || id.length() == 0 || block.getPositioning() != Block.STACK) {
            return;
        }
        int top = currentBPPosition + block.getYOffset();
        int bottom = top + block.getAllocBPD();
        linesBlocks.put(block, new Object[] {id, Integer.valueOf(top), Integer.valueOf(bottom)});
    }

    /** Tells the anchor listener of a marked block's line (fop/CR-088). */
    private void reportLineAnchor(LineArea line) {
        Block block = blockStack.peek();
        Object[] marked = block == null ? null : linesBlocks.get(block);
        if (marked == null || anchorListenerFailed) {
            return;
        }
        String id = (String) marked[0];
        String key = inStaticRegion() ? perPage(id) : id;
        Integer next = lineIndexes.get(key);
        int index = next == null ? 0 : next;
        lineIndexes.put(key, index + 1);
        AffineTransform t = anchorTransform();
        int bl = line.getBidiLevel();
        int x = currentIPPosition + (bl >= 0 && (bl & 1) == 1 ? line.getEndIndent() : line.getStartIndent());
        int contentTop = currentLineTop + line.getSpaceBefore();
        int contentBottom = contentTop + line.getBPD();
        double[] p = {x, currentLineTop, x, currentLineTop + line.getAllocBPD(), x, contentTop, x, contentBottom,
                x, (Integer) marked[1], x, (Integer) marked[2]};
        t.transform(p, 0, p, 0, 6);
        Map<String, Object> m = anchorMap(id, org.apache.fop.docx4j.AnchorKeys.KIND_LINE, p[0], t);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_TOP, p[1] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_BOTTOM, p[3] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_CONTENT_TOP, p[5] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_CONTENT_BOTTOM, p[7] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.BLOCK_TOP, p[9] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.BLOCK_BOTTOM, p[11] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.COLUMN, "body".equals(currentRegion) ? currentColumn : -1);
        m.put(org.apache.fop.docx4j.AnchorKeys.REGION, currentRegion);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_INDEX, index);
        tellLine(id, m);
    }

    /** Hook anchor-lines (fop/CR-088): each stacked block's part being drawn, {top, bottom, lines told of a change},
     *  its spaces as laid out included, in the coordinates its lines are drawn in. */
    private final java.util.IdentityHashMap<Block, int[]> blockParts = new java.util.IdentityHashMap<Block, int[]>();

    /** Keeps a stacked block's part for the change-lines of its lines (fop/CR-088). */
    private void markBlockPart(Block block) {
        if (anchorListenerFailed || getUserAgent().getAnchorListener() == null
                || block.getPositioning() != Block.STACK) {
            return;
        }
        int top = currentBPPosition + block.getYOffset();
        blockParts.put(block, new int[] {top, top + block.getAllocBPD(), 0});
    }

    /**
     * Hook anchor-lines (fop/CR-088): tells the anchor listener of a line holding an inline marked
     * {@code docx4j:change}, once for each change on it, and of a line of a block so marked: docx4j CR-100 phase 7's
     * change bars, beside each line of a tracked change, with no marker in the text.
     */
    private void reportChangeLines(LineArea line) {
        Block block = blockStack.peek();
        int[] part = block == null ? null : blockParts.get(block);
        if (part == null || anchorListenerFailed) {
            return;
        }
        java.util.Set<String> changes = new java.util.LinkedHashSet<String>();
        String own = block.getForeignAttributeValue(org.apache.fop.layoutmgr.BlockLayoutManager.CHANGE);
        if (own != null) {
            changes.add(own);
        }
        collectChanges(line.getInlineAreas(), changes);
        String mark = line.getForeignAttributeValue(org.apache.fop.layoutmgr.BlockLayoutManager.CHANGE_MARK);
        if (mark != null) {
            // a paragraph mark's change: Word bars the paragraph's last line for it
            changes.add(mark);
        }
        if (changes.isEmpty()) {
            return;
        }
        part[2]++;
        int bl = line.getBidiLevel();
        int x = currentIPPosition + (bl >= 0 && (bl & 1) == 1 ? line.getEndIndent() : line.getStartIndent());
        int contentTop = currentLineTop + line.getSpaceBefore();
        for (String change : changes) {
            tellChangeLine(block, change, x, currentLineTop, currentLineTop + line.getAllocBPD(), contentTop,
                    contentTop + line.getBPD(), part);
        }
    }

    /** An empty block marked {@code docx4j:change}, with no line on this page part: its place (fop/CR-088). */
    private void reportEmptyChangeBlock(Block block) {
        int[] part = blockParts.get(block);
        String change = block.getForeignAttributeValue(org.apache.fop.layoutmgr.BlockLayoutManager.CHANGE);
        if (part == null || part[2] > 0 || change == null || anchorListenerFailed) {
            return;
        }
        int top = part[0] + block.getSpaceBefore() + block.getBorderAndPaddingWidthBefore();
        int bottom = top + block.getBPD();
        tellChangeLine(block, change, currentIPPosition + block.getXOffset(), top, bottom, top, bottom, part);
    }

    /** The changes the inline areas of a line carry, in order, nested inlines' too (fop/CR-088). */
    private static void collectChanges(List<InlineArea> areas, java.util.Set<String> changes) {
        if (areas == null) {
            return;
        }
        for (InlineArea a : areas) {
            String change = a.getForeignAttributeValue(org.apache.fop.layoutmgr.BlockLayoutManager.CHANGE);
            if (change != null) {
                changes.add(change);
            }
            if (a instanceof InlineParent) {
                collectChanges(((InlineParent) a).getChildAreas(), changes);
            }
        }
    }

    private void tellChangeLine(Block block, String change, int x, int top, int bottom, int contentTop,
            int contentBottom, int[] part) {
        AffineTransform t = anchorTransform();
        double[] p = {x, top, x, bottom, x, contentTop, x, contentBottom, x, part[0], x, part[1]};
        t.transform(p, 0, p, 0, 6);
        String id = (String) block.getTrait(Trait.PROD_ID);
        Map<String, Object> m = anchorMap(id == null || id.length() == 0 ? null : id,
                org.apache.fop.docx4j.AnchorKeys.KIND_CHANGE_LINE, p[0], t);
        m.put(org.apache.fop.docx4j.AnchorKeys.CHANGE, change);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_TOP, p[1] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_BOTTOM, p[3] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_CONTENT_TOP, p[5] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_CONTENT_BOTTOM, p[7] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.BLOCK_TOP, p[9] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.BLOCK_BOTTOM, p[11] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.COLUMN, "body".equals(currentRegion) ? currentColumn : -1);
        m.put(org.apache.fop.docx4j.AnchorKeys.REGION, currentRegion);
        tellLine(change, m);
    }

    private void tellLine(String id, Map<String, Object> m) {
        try {
            getUserAgent().getAnchorListener().accept(m);
        } catch (RuntimeException e) {
            anchorListenerFailed = true;
            log.warn("The anchor listener failed on " + id + "; it is not called again in this render", e);
        }
    }

    /** The renderer's transform at this point, before the page's paint transform (fop/CR-082). */
    private AffineTransform anchorTransform() {
        AffineTransform t = graphicContext.getTransform();
        if (pagePaintInverse == null) {
            return t;
        }
        AffineTransform pre = new AffineTransform(pagePaintInverse);
        pre.concatenate(t);
        return pre;
    }

    private static boolean upright(AffineTransform t) {
        return t.getShearX() == 0 && t.getShearY() == 0 && t.getScaleX() > 0 && t.getScaleY() > 0;
    }

    /** Tells the anchor listener where an inline area with an id was drawn, and its line (fop/CR-082). */
    private void reportInlineAnchor(InlineArea area) {
        String id = anchorID(area);
        if (id == null || currentLine == null) {
            return;
        }
        AffineTransform t = anchorTransform();
        int x = currentIPPosition;
        int contentTop = currentLineTop + currentLine.getSpaceBefore();
        int contentBottom = contentTop + currentLine.getBPD();
        double[] p = {x, currentLineTop, x, currentLineTop + currentLine.getAllocBPD(), x, contentTop, x,
                contentBottom};
        t.transform(p, 0, p, 0, 4);
        Map<String, Object> m = anchorMap(id, org.apache.fop.docx4j.AnchorKeys.KIND_INLINE, p[0], t);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_TOP, p[1] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_BOTTOM, p[3] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_CONTENT_TOP, p[5] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_CONTENT_BOTTOM, p[7] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.LINE_START, area == currentLineFirst);
        tellAnchor(id, m);
    }

    /** Tells the anchor listener where a block with an id was drawn (fop/CR-082). */
    private void reportBlockAnchor(Block block) {
        String id = anchorID(block);
        if (id == null) {
            return;
        }
        int x = block.getXOffset();
        int top = block.getYOffset() + block.getSpaceBefore();
        int positioning = block.getPositioning();
        AffineTransform t;
        if (positioning == Block.FIXED) {
            t = new AffineTransform(); // the page's own coordinates
        } else {
            t = anchorTransform();
            if (positioning != Block.ABSOLUTE) {
                x += currentIPPosition;
                top += currentBPPosition;
            }
        }
        int bottom = top + block.getBorderAndPaddingWidthBefore() + block.getBPD()
                + block.getBorderAndPaddingWidthAfter();
        double[] p = {x, top, x, bottom};
        t.transform(p, 0, p, 0, 2);
        Map<String, Object> m = anchorMap(id, org.apache.fop.docx4j.AnchorKeys.KIND_BLOCK, p[0], t);
        m.put(org.apache.fop.docx4j.AnchorKeys.TOP, p[1] / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.BOTTOM, p[3] / 1000d);
        tellAnchor(id, m);
    }

    private Map<String, Object> anchorMap(String id, String kind, double x, AffineTransform t) {
        Map<String, Object> m = new HashMap<String, Object>();
        m.put(org.apache.fop.docx4j.AnchorKeys.ID, id);
        m.put(org.apache.fop.docx4j.AnchorKeys.KIND, kind);
        m.put(org.apache.fop.docx4j.AnchorKeys.PAGE_INDEX, currentPageViewport.getPageIndex());
        m.put(org.apache.fop.docx4j.AnchorKeys.PAGE_SEQUENCE, Math.max(pageSequenceIndex, 0));
        m.put(org.apache.fop.docx4j.AnchorKeys.X, x / 1000d);
        m.put(org.apache.fop.docx4j.AnchorKeys.UPRIGHT, upright(t));
        return m;
    }

    private void tellAnchor(String id, Map<String, Object> m) {
        anchorsReported.add(id);
        if (inStaticRegion()) {
            anchorsReported.add(perPage(id)); // fop/CR-088
        }
        try {
            getUserAgent().getAnchorListener().accept(m);
        } catch (RuntimeException e) {
            anchorListenerFailed = true;
            log.warn("The anchor listener failed on " + id + "; it is not called again in this render", e);
        }
    }

    /**
     * The text-effect group a text area belongs to: the one being drawn, or a new one this area starts, for which the
     * painter's under call is made here, before the area's text (fop/CR-043). A group is the consecutive text areas of
     * a line with the same id and font, across the inlines inside the run and the leaders and spaces between them:
     * Word's frame and pictures are one per run, per line, per font (docx4j's round cr083-phase5), and a consumer
     * gives each run an id of its own, on the run's outer inline, its chunks inner inlines (fop/CR-043 §10).
     * @return the group, or null where the area has no id or the render no painter
     */
    private EffectGroup textEffectGroup(TextArea text, Typeface tf, FontTriplet triplet, Color color, int rx,
            int bl, StructureTreeElement structElem) {
        String id = text.getForeignAttributeValue(TextEffectPainting.TEXT_EFFECT);
        BiFunction<String, Map<String, Object>, Map<String, Object>> fx
                = id == null ? null : getUserAgent().getTextEffectPainter();
        if (fx == null) {
            return null;
        }
        if (effectGroup != null && effectGroup.holds(text)) {
            return effectGroup;
        }
        List<TextArea> areas = new java.util.ArrayList<TextArea>();
        List<TextEffectPainting.Part> parts = new java.util.ArrayList<TextEffectPainting.Part>();
        String fontName = getInternalFontNameForArea(text);
        Object size = text.getTrait(Trait.FONT_SIZE);
        List<int[]> where = new java.util.ArrayList<int[]>();
        List<InlineArea> line = lineFrom(text, where);
        int[] start = where.get(0);
        for (int k = 0; k < line.size(); k++) {
            InlineArea a = line.get(k);
            if (a instanceof TextArea && a != text
                    && ((TextArea) a).getForeignAttributeValue(TextEffectPainting.TEXT_EFFECT) == null
                    && isBlank((TextArea) a)) {
                // white space with no id between a run's parts: a Word-mode tab's blank, written as a space
                // character (WordLeaders.blankLeaderArea)
                continue;
            }
            if (a instanceof TextArea) {
                TextArea t = (TextArea) a;
                if (t != text && (!id.equals(t.getForeignAttributeValue(TextEffectPainting.TEXT_EFFECT))
                        || !fontName.equals(getInternalFontNameForArea(t))
                        || !size.equals(t.getTrait(Trait.FONT_SIZE)))) {
                    break;
                }
                TextUtil u = collectText(t);
                String s = u.text.toString();
                areas.add(t);
                parts.add(new TextEffectPainting.Part(t, StringUtils.processSoftHyphen(s, painter),
                        u.trimAdjustments(u.dp, s.length()), where.get(k)[0] - start[0], where.get(k)[1] - start[1]));
            } else if (!(a instanceof Leader || a instanceof Space || a instanceof FilledArea
                    || a instanceof SpaceArea)) {
                break;
            }
        }
        Map<String, Object> run = TextEffectPainting.describe(parts, tf, getFontFromArea(text), triplet, color);
        effectGroup = new EffectGroup(id, fx, areas, run, rx, bl);
        Map<String, Object> under = paintTextEffect(fx, id, run, TextEffectKeys.PHASE_UNDER, rx, bl, structElem);
        if (under != null) {
            effectGroup.invisible = Boolean.TRUE.equals(under.get(TextEffectKeys.GLYPHS_DRAWN));
            effectGroup.decorationsDrawn = Boolean.TRUE.equals(under.get(TextEffectKeys.DECORATIONS_DRAWN));
        }
        return effectGroup;
    }

    /**
     * The leaf inline areas of a text area's line from the text area on, in the order they are drawn, the inline
     * parents walked into (fop/CR-043 §10).
     * @param text the text area
     * @param where filled with each area's start across (a text area's text start) and baseline down, millipoints
     *     from the line's start, as {@link #renderInlineParent} and {@link #renderText} reach them
     * @return the areas, the text area first; the text area alone where it is not in the line being drawn
     */
    private List<InlineArea> lineFrom(TextArea text, List<int[]> where) {
        List<InlineArea> all = new java.util.ArrayList<InlineArea>();
        List<int[]> at = new java.util.ArrayList<int[]>();
        if (currentLine != null) {
            flatten(currentLine.getInlineAreas(), 0, 0, all, at);
        }
        int i = 0;
        while (i < all.size() && all.get(i) != text) {
            i++;
        }
        if (i == all.size()) {
            where.add(new int[] {0, 0});
            return java.util.Collections.<InlineArea>singletonList(text);
        }
        where.addAll(at.subList(i, at.size()));
        return all.subList(i, all.size());
    }

    /** Whether a text area holds white space only. */
    private static boolean isBlank(TextArea t) {
        for (Object child : t.getChildAreas()) {
            if (child instanceof WordArea && ((WordArea) child).getWord().trim().length() > 0) {
                return false;
            }
        }
        return true;
    }

    private static void flatten(List<?> children, int ip, int bp, List<InlineArea> all, List<int[]> at) {
        for (Object child : children) {
            InlineArea area = (InlineArea) child;
            if (area instanceof TextArea) {
                // first: a text area is an inline parent too, of its words
                all.add(area);
                at.add(new int[] {ip + area.getBorderAndPaddingWidthStart(),
                        bp + area.getBlockProgressionOffset() + ((TextArea) area).getBaselineOffset()});
            } else if (area instanceof InlineParent && !(area instanceof FilledArea)) {
                int level = area.getBidiLevel();
                int start = ip + ((level == -1 || (level & 1) == 0)
                        ? area.getBorderAndPaddingWidthStart() : area.getBorderAndPaddingWidthEnd());
                flatten(((InlineParent) area).getChildAreas(), start, bp + area.getBlockProgressionOffset(), all, at);
            } else {
                all.add(area);
                at.add(new int[] {ip, bp});
            }
            ip += area.getAllocIPD();
        }
    }

    /** A text area's text and position adjustments as {@link #renderWord} and {@link #renderSpace} gather them, for
     *  an area not yet drawn (fop/CR-043). */
    private TextUtil collectText(TextArea t) {
        TextUtil u = new TextUtil();
        for (Object child : t.getChildAreas()) {
            if (child instanceof WordArea) {
                WordArea word = (WordArea) child;
                String s = word.getWord();
                int[][] dp = word.getGlyphPositionAdjustments();
                if (dp == null || IFUtil.isDPOnlyDX(dp)) {
                    int[] dx = dp == null ? word.getLetterAdjustArray() : IFUtil.convertDPToDX(dp);
                    for (int i = 0; i < s.length(); i++) {
                        u.addChar(s.charAt(i));
                        if (dx != null && i < dx.length) {
                            u.adjust(dx[i]);
                        }
                    }
                } else {
                    for (int i = 0; i < s.length(); i++) {
                        u.addChar(s.charAt(i));
                        if (i < dp.length) {
                            u.adjust(dp[i]);
                        }
                    }
                }
            } else if (child instanceof SpaceArea) {
                String s = ((SpaceArea) child).getSpace();
                for (int i = 0; i < s.length(); i++) {
                    u.addChar(s.charAt(i));
                }
            }
        }
        return u;
    }

    /**
     * Calls the text-effect painter for a group and draws what it returns, an SVG document, as an artifact: with
     * no structure element, which the PDF painter marks {@code /Artifact} (fop/CR-043).
     * @return what the painter returned, or null
     */
    private Map<String, Object> paintTextEffect(BiFunction<String, Map<String, Object>, Map<String, Object>> effects,
            String id, Map<String, Object> run, String phase, int x, int y, StructureTreeElement structElem) {
        Map<String, Object> call = new HashMap<String, Object>(run);
        call.put(TextEffectKeys.PHASE, phase);
        Map<String, Object> result;
        try {
            result = effects.apply(id, call);
        } catch (RuntimeException e) {
            log.warn("The text-effect painter failed on " + id + " (" + phase + "); the text is drawn without it", e);
            return null;
        }
        if (result == null) {
            return null;
        }
        Object svg = result.get(TextEffectKeys.SVG);
        Object r = result.get(TextEffectKeys.RECT);
        if (svg instanceof Document && r instanceof Rectangle2D) {
            if (!(svg instanceof org.w3c.dom.svg.SVGDocument)) {
                // FOP's SVG preloader takes Batik's documents only: a plain DOM one is cloned into Batik's
                svg = org.apache.fop.image.loader.batik.BatikUtil.cloneSVGDocument((Document) svg);
            }
            Rectangle2D rr = (Rectangle2D) r;
            Rectangle rect = new Rectangle(x + (int) Math.round(rr.getX() * 1000),
                    y + (int) Math.round(rr.getY() * 1000), (int) Math.round(rr.getWidth() * 1000),
                    (int) Math.round(rr.getHeight() * 1000));
            resetStructurePointer();
            try {
                painter.drawImage((Document) svg, rect);
            } catch (IFException e) {
                handleIFException(e);
            }
            establishStructureTreeElement(structElem);
        }
        return result;
    }

    /** {@inheritDoc} */
    protected void renderWord(WordArea word) {
        Font font = getFontFromArea(word.getParentArea());
        String s = word.getWord();

        int[][] dp = word.getGlyphPositionAdjustments();
        Area parentArea = word.getParentArea();
        assert (parentArea instanceof AbstractTextArea);
        if (dp == null) {
            renderTextWithAdjustments(s, word.getLetterAdjustArray(), word.isReversed(),
                    font, (AbstractTextArea) parentArea);
        } else if (IFUtil.isDPOnlyDX(dp)) {
            renderTextWithAdjustments(s, IFUtil.convertDPToDX(dp), word.isReversed(),
                    font, (AbstractTextArea) parentArea);
        } else {
            renderTextWithAdjustments(s, dp, word.isReversed(),
                    font, (AbstractTextArea) parentArea);
        }

        textUtil.nextIsSpace = word.isNextIsSpace();
        super.renderWord(word);
    }

    /** {@inheritDoc} */
    protected void renderSpace(SpaceArea space) {
        Font font = getFontFromArea(space.getParentArea());
        String s = space.getSpace();

        Area parentArea = space.getParentArea();
        assert (parentArea instanceof AbstractTextArea);
        AbstractTextArea textArea = (AbstractTextArea) parentArea;
        renderTextWithAdjustments(s, (int[]) null, false, font, textArea);

        /* COMBINED is always false
        if (textUtil.COMBINED && space.isAdjustable()) {
            //Used for justified text, for example
            int tws = textArea.getTextWordSpaceAdjust()
                         + 2 * textArea.getTextLetterSpaceAdjust();
            if (tws != 0) {
                textUtil.adjust(tws);
            }
        }
        */
        super.renderSpace(space);
    }

    /**
     * Does low-level rendering of text using DX only position adjustments.
     * @param s text to render
     * @param dx an array of widths for letter adjustment (may be null)
     * @param reversed if true then text has been reversed (from logical order)
     * @param font to font in use
     * @param parentArea the parent text area to retrieve certain traits from
     */
    private void renderTextWithAdjustments(String s,
                              int[] dx, boolean reversed,
                              Font font, AbstractTextArea parentArea) {
        int l = s.length();
        if (l == 0) {
            return;
        }
        for (int i = 0; i < l; i++) {
            char ch = s.charAt(i);
            textUtil.addChar(ch);
            int glyphAdjust = 0;
            /* COMBINED is always false
            if (textUtil.COMBINED && font.hasChar(ch)) {
                int tls = (i < l - 1 ? parentArea.getTextLetterSpaceAdjust() : 0);
                glyphAdjust += tls;
            }
            */
            if (dx != null && i < l) {
                glyphAdjust += dx[i];
            }
            textUtil.adjust(glyphAdjust);
        }
    }

    /**
     * Does low-level rendering of text using generalized position adjustments.
     * @param s text to render
     * @param dp an array of 4-tuples, expressing [X,Y] placment
     * adjustments and [X,Y] advancement adjustments, in that order (may be null)
     * @param reversed if true then text has been reversed (from logical order)
     * @param font to font in use
     * @param parentArea the parent text area to retrieve certain traits from
     */
    private void renderTextWithAdjustments(String s,
                              int[][] dp, boolean reversed,
                              Font font, AbstractTextArea parentArea) {
        // assert !textUtil.COMBINED;
        for (int i = 0, n = s.length(); i < n; i++) {
            textUtil.addChar(s.charAt(i));
            if (dp != null) {
                textUtil.adjust(dp[i]);
            }
        }
    }

    private class TextUtil {
        private static final int INITIAL_BUFFER_SIZE = 16;
        private int[][] dp = new int[INITIAL_BUFFER_SIZE][];
        private final StringBuffer text = new StringBuffer();
        private int startx;
        private int starty;
        private int tls;
        private int tws;
        private boolean nextIsSpace;
        /** fop/CR-085: the font at the layout's size, where the text is painted at another, else null */
        private Font layoutFont;
        private FontTriplet paintedTriplet;
        private int paintedSize;

        void addChar(char ch) {
            text.append(ch);
        }

        void adjust(int dx) {
            if (dx != 0) {
                adjust(new int[] {
                        dx,                         // xPlaAdjust
                        0,                          // yPlaAdjust
                        dx,                         // xAdvAdjust
                        0                           // yAdvAdjust
                    });
            }
        }

        void adjust(int[] pa) {
            if (!IFUtil.isPAIdentity(pa)) {
                int idx = text.length();
                if (idx > dp.length - 1) {
                    int newSize = Math.max(dp.length, idx + 1) + INITIAL_BUFFER_SIZE;
                    int[][] newDP = new int[newSize][];
                    // reuse prior DP[0]...DP[dp.length-1]
                    System.arraycopy(dp, 0, newDP, 0, dp.length);
                    // switch to new DP, leaving DP[dp.length]...DP[newDP.length-1] unpopulated
                    dp = newDP;
                }
                if (dp[idx - 1] == null) {
                    dp[idx - 1] = new int[4];
                }
                IFUtil.adjustPA(dp[idx - 1], pa);
            }
        }

        void reset() {
            if (text.length() > 0) {
                text.setLength(0);
                for (int i = 0, n = dp.length; i < n; i++) {
                    dp[i] = null;
                }
            }
        }

        void setStartPosition(int x, int y) {
            this.startx = x;
            this.starty = y;
        }

        void setSpacing(int tls, int tws) {
            this.tls = tls;
            this.tws = tws;
        }

        /**
         * fop/CR-085: the text that follows is painted at a size other than the layout's.
         * @param layoutFont the font at the layout's size, or null where the text is painted at it
         * @param triplet the font's triplet
         * @param size the size painted, millipoints
         */
        void setPaintedSize(Font layoutFont, FontTriplet triplet, int size) {
            this.layoutFont = layoutFont;
            this.paintedTriplet = triplet;
            this.paintedSize = size;
        }

        void flush() {
            if (text.length() > 0) {
                try {
                    /* if (COMBINED) { // COMBINED is always false
                        painter.drawText(startx, starty, 0, 0,
                                         trimAdjustments(dp, text.length()), text.toString());
                    } else { */
                    String s = StringUtils.processSoftHyphen(text.toString(), painter);
                    int[][] adjustments = trimAdjustments(dp, text.length());
                    if (layoutFont != null) {
                        adjustments = keepAdvances(adjustments, s);
                    }
                    painter.drawText(startx, starty, tls, tws, adjustments, s, nextIsSpace);
                    /* } */
                } catch (IFException e) {
                    handleIFException(e);
                }
                reset();
            }
        }

        void drawText(int x, int y, int letterSpacing, int wordSpacing, int[][] dx, String text, boolean nextIsSpace)
                throws IFException {
            painter.drawText(startx, starty, tls, tws, dx, StringUtils.processSoftHyphen(text, painter), nextIsSpace);
        }

        /**
         * fop/CR-085: the adjustments that keep each glyph where the layout put it, though the text is painted at the
         * paint grid's size: each glyph after the first is moved by what its predecessors' advances differ by at the
         * two sizes, rounded from their running total, so that no glyph is more than half a millipoint from its place.
         * The advances are the painter's: on the DX path the font's widths at the size (a PDF viewer's), on the DP
         * path FOP's (as {@code PDFPainter} places each glyph).
         * @param adjustments the text's adjustments, or null
         * @param s the text painted
         * @return the adjustments with the size's corrections added
         */
        private int[][] keepAdvances(int[][] adjustments, String s) {
            boolean dxOnly = adjustments == null || IFUtil.isDPOnlyDX(adjustments);
            Font painted = fontInfo.getFontInstance(paintedTriplet, paintedSize);
            int n = s.length();
            int[][] out = new int[n][];
            if (adjustments != null) {
                for (int i = 0, m = Math.min(n, adjustments.length); i < m; i++) {
                    if (adjustments[i] != null) {
                        out[i] = adjustments[i].clone();
                    }
                }
            }
            long exact = 0;
            long applied = 0;
            for (int i = 0; i < n;) {
                int cp = s.codePointAt(i);
                int next = i + Character.charCount(cp);
                exact += advance(layoutFont, cp, dxOnly) - advance(painted, cp, dxOnly);
                if (next < n) {
                    long wanted = Math.round(exact / 1000.0);
                    int d = (int) (wanted - applied);
                    if (d != 0) {
                        if (out[next] == null) {
                            out[next] = new int[4];
                        }
                        out[next][0] += d;
                        out[next][2] += d;
                    }
                    applied = wanted;
                }
                i = next;
            }
            return trimAdjustments(out, n);
        }

        /**
         * fop/CR-085: a character's advance as the painter paints it, in thousandths of a millipoint. On the DX path
         * it is its glyph's width in the embedded font at the size, which a PDF viewer advances by: the typeface's
         * own, not the layout's metrics, which a consumer may give other widths (docx4j gives Word's); a fixed-width
         * space the font lacks is painted as a space made its width. On the DP path it is the layout's width, which
         * {@code PDFPainter} places each glyph by.
         */
        private long advance(Font font, int cp, boolean dxOnly) {
            if (!dxOnly) {
                return font.getCharWidth(cp) * 1000L;
            }
            Typeface typeface = getTypeface(font.getFontName());
            if (!font.hasCodePoint(cp) && CharUtilities.isFixedWidthSpace(cp)) {
                return typeface.getWidth(font.mapChar(CharUtilities.SPACE), font.getFontSize())
                        - (font.getCharWidth(CharUtilities.SPACE) - font.getCharWidth(cp)) * 1000L;
            }
            return typeface.getWidth(font.mapCodePoint(cp), font.getFontSize());
        }

        /**
         * Trim adjustments array <code>dp</code> to be no greater length than
         * text length, and where trailing all-zero entries are removed.
         * @param dp a position adjustments array (or null)
         * @param textLength the length of the associated text
         * @return either the original value of <code>dp</code> or a copy
         * of its first N significant adjustment entries, such that N is
         * no greater than text length, and the last entry has a non-zero
         * adjustment.
         */
        private int[][] trimAdjustments(int[][] dp, int textLength) {
            if (dp != null) {
                int tl = textLength;
                int pl = dp.length;
                int i  = (tl < pl) ? tl : pl;
                while (i > 0) {
                    int[] pa = dp [ i - 1 ];
                    if ((pa != null) && !IFUtil.isPAIdentity(pa)) {
                        break;
                    } else {
                        i--;
                    }
                }
                if (i == 0) {
                    dp = null;
                } else if (i < pl) {
                    dp = IFUtil.copyDP(dp, 0, i);
                }
            }
            return dp;
        }
    }

    /** {@inheritDoc} */
    public void renderImage(Image image, Rectangle2D pos) {
        drawImage(image.getURL(), pos, image.getForeignAttributes());
    }

    /** {@inheritDoc} */
    protected void drawImage(String uri, Rectangle2D pos, Map foreignAttributes) {
        Rectangle posInt = new Rectangle(
                currentIPPosition + (int)pos.getX(),
                currentBPPosition + (int)pos.getY(),
                (int)pos.getWidth(),
                (int)pos.getHeight());
        uri = URISpecification.getURL(uri);
        try {
            establishForeignAttributes(foreignAttributes);
            painter.drawImage(uri, posInt);
            resetForeignAttributes();
        } catch (IFException ife) {
            handleIFException(ife);
        }
    }

    /** {@inheritDoc} */
    public void renderForeignObject(ForeignObject fo, Rectangle2D pos) {
        endTextObject();
        Rectangle posInt = new Rectangle(
                currentIPPosition + (int)pos.getX(),
                currentBPPosition + (int)pos.getY(),
                (int)pos.getWidth(),
                (int)pos.getHeight());
        Document doc = fo.getDocument();
        try {
            establishForeignAttributes(fo.getForeignAttributes());
            painter.drawImage(doc, posInt);
            resetForeignAttributes();
        } catch (IFException ife) {
            handleIFException(ife);
        }
    }

    /** {@inheritDoc} */
    public void renderLeader(Leader area) {
        renderInlineAreaBackAndBorders(area);

        int ruleThickness = area.getRuleThickness();
        int startx = currentIPPosition + area.getBorderAndPaddingWidthStart();
        int starty = currentBPPosition + area.getBlockProgressionOffset() + (ruleThickness / 2);
        int endx = currentIPPosition
                        + area.getBorderAndPaddingWidthStart()
                        + area.getIPD();
        if (onPaintGrid()) {
            // fop/CR-085: a rule's ends and its top edge on the grid, its thickness truncated to it
            int top = currentBPPosition + area.getBlockProgressionOffset();
            int thickness = paintGrid.thickness(ruleThickness);
            starty = (int) Math.round(gridY(top) + thickness / 2.0);
            startx = (int) Math.round(gridX(startx));
            endx = (int) Math.round(gridX(endx));
            ruleThickness = thickness;
        }
        Color col = (Color)area.getTrait(Trait.COLOR);

        Point start = new Point(startx, starty);
        Point end = new Point(endx, starty);
        try {
            painter.drawLine(start, end, ruleThickness, col, area.getRuleStyle());
        } catch (IFException ife) {
            handleIFException(ife);
        }

        super.renderLeader(area);
    }

    /** {@inheritDoc} */
    protected void clip() {
        throw new IllegalStateException("Not used");
    }

    /** {@inheritDoc} */
    protected void clipRect(float x, float y, float width, float height) {
        pushGroup(new IFGraphicContext.Group());
        try {
            painter.clipRect(toMillipointRectangle(x, y, width, height));
        } catch (IFException ife) {
            handleIFException(ife);
        }
    }
    /** {@inheritDoc} */
    protected void clipBackground(float startx, float starty,
            float width, float height,
            BorderProps bpsBefore, BorderProps bpsAfter,
            BorderProps bpsStart, BorderProps bpsEnd) {
        pushGroup(new IFGraphicContext.Group());
        Rectangle rect = toMillipointRectangle(startx, starty, width, height);
        try {
            painter.clipBackground(rect,
                 bpsBefore,  bpsAfter, bpsStart,  bpsEnd);
        } catch (IFException ife) {
            handleIFException(ife);
        }
    }
    /** {@inheritDoc} */
    protected void closePath() {
        throw new IllegalStateException("Not used");
    }

    /**
     * Hook paint-grid (fop/CR-085): on the page's paint grid, an area's background and borders are painted on it.
     * Each border's top or left edge goes to the nearest unit, so that the halves two cells paint of a collapsed border
     * still meet, and its width is truncated to whole units, at least one, as Word truncates a border's width; an edge
     * with no border goes to the nearest unit. The background fills what the borders leave.
     */
    @Override
    protected void drawBackAndBorders(Area backgroundArea, Area borderArea,
                    float startx, float starty, float width, float height) {
        if (!onPaintGrid()) {
            super.drawBackAndBorders(backgroundArea, borderArea, startx, starty, width, height);
            return;
        }
        BorderProps before = (BorderProps) borderArea.getTrait(Trait.BORDER_BEFORE);
        BorderProps after = (BorderProps) borderArea.getTrait(Trait.BORDER_AFTER);
        BorderProps start = (BorderProps) borderArea.getTrait(Trait.BORDER_START);
        BorderProps end = (BorderProps) borderArea.getTrait(Trait.BORDER_END);
        int level = backgroundArea.getBidiLevel();
        boolean leftToRight = (level == -1) || ((level & 1) == 0);
        double x0 = startx * 1000.0;
        double y0 = starty * 1000.0;
        double[] h = gridSpan(x0, x0 + width * 1000.0, leftToRight ? start : end, leftToRight ? end : start, gridTX);
        double[] v = gridSpan(y0, y0 + height * 1000.0, before, after, gridTY);
        float sx = (float) (h[0] / 1000);
        float sy = (float) (v[0] / 1000);
        float w = (float) ((h[1] - h[0]) / 1000);
        float ht = (float) ((v[1] - v[0]) / 1000);
        before = gridBorder(before);
        after = gridBorder(after);
        start = gridBorder(start);
        end = gridBorder(end);
        Trait.Background back = (Trait.Background) backgroundArea.getTrait(Trait.BACKGROUND);
        drawBackground(sx, sy, w, ht, back, before, after, start, end, level);
        Color bg = Color.white;
        if (back != null && back.getColor() != null) {
            bg = back.getColor();
        }
        drawBorders(sx, sy, w, ht, before, after, start, end, level, bg);
    }

    /**
     * One axis of a border rectangle on the paint grid (fop/CR-085), millipoints in the current coordinates.
     * @param lo the rectangle's left or top
     * @param hi its right or bottom
     * @param near the border at lo, or null
     * @param far the border at hi, or null
     * @param offset content space's offset from the current coordinates on the axis
     * @return lo and hi on the grid
     */
    private double[] gridSpan(double lo, double hi, BorderProps near, BorderProps far, double offset) {
        double lo2 = paintGrid.snap(lo + offset) - offset;
        int farWidth = far == null ? 0 : far.width;
        double hi2;
        if (farWidth > 0) {
            hi2 = paintGrid.snap(hi - farWidth + offset) - offset + gridWidth(far);
        } else {
            hi2 = paintGrid.snap(hi + offset) - offset;
        }
        if (hi > lo) {
            int nearWidth = near == null ? 0 : near.width;
            double least = Math.max(paintGrid.getUnit(),
                    paintGrid.thickness(nearWidth) + paintGrid.thickness(farWidth));
            if (hi2 - lo2 < least) {
                hi2 = lo2 + least;
            }
        } else {
            hi2 = lo2;
        }
        return new double[] {lo2, hi2};
    }

    /** A border's width on the paint grid (fop/CR-085); a double border's on whole units each of its three parts,
     *  as Word draws a double border's lines and gap (fop/CR-089: da01's sz 12, 1.44 each at 300 and 600 dpi, where
     *  the whole 4.5 on the grid made 1.48 at 600). */
    private BorderProps gridBorder(BorderProps bp) {
        if (bp == null || bp.width <= 0) {
            return bp;
        }
        int width = gridWidth(bp);
        if (width == bp.width) {
            return bp;
        }
        return new BorderProps(bp.style, width, bp.getRadiusStart(), bp.getRadiusEnd(), bp.color, bp.getMode());
    }

    /** A border's width on the paint grid: whole units, at least one, truncated; a double border's three parts each
     *  so (fop/CR-089). */
    private int gridWidth(BorderProps bp) {
        return bp.style == org.apache.fop.fo.Constants.EN_DOUBLE ? 3 * paintGrid.thickness(bp.width / 3.0)
                : paintGrid.thickness(bp.width);
    }

    /** {@inheritDoc} */
    protected void drawBackground(float startx, float starty,
            float width, float height,
            Trait.Background back,
            BorderProps bpsBefore, BorderProps bpsAfter,
            BorderProps bpsStart, BorderProps bpsEnd) {
        if (painter.isBackgroundRequired(bpsBefore, bpsAfter, bpsStart, bpsEnd)) {
            super.drawBackground(startx, starty, width, height,
                     back,  bpsBefore,  bpsAfter,
                     bpsStart,  bpsEnd);
        }
    }

    /** {@inheritDoc} */
    protected void drawBorders(float startx, float starty,
            float width, float height,
            BorderProps bpsBefore, BorderProps bpsAfter,
            BorderProps bpsStart, BorderProps bpsEnd, int level, Color innerBackgroundColor) {
        Rectangle rect = toMillipointRectangle(startx, starty, width, height);
        try {
            BorderProps bpsTop = bpsBefore;
            BorderProps bpsBottom = bpsAfter;
            BorderProps bpsLeft;
            BorderProps bpsRight;
            if ((level == -1) || ((level & 1) == 0)) {
                bpsLeft = bpsStart;
                bpsRight = bpsEnd;
            } else {
                bpsLeft = bpsEnd;
                bpsRight = bpsStart;
            }
            painter.drawBorderRect(rect, bpsTop, bpsBottom, bpsLeft, bpsRight, innerBackgroundColor);
        } catch (IFException ife) {
            handleIFException(ife);
        }
    }

    /**
     * Hook decoration-rules (fop/CR-088): an underlined or struck text area marked for Word's rules or for double
     * rules.
     *
     * <p><b>The single rule.</b> Marked {@code docx4j:decoration-rules="font"} (fo:root's), as Word draws it, from the
     * font: an underline's top at the post table's underline position below the baseline, a line-through's top at
     * OS/2's strikeout position above it, each as thick as the font says (Word for Windows at 300 dpi on 12pt
     * Liberation Serif, docx4j CR-100 &#xa7;3.9: tops 0.72 below and 2.40 above, 0.48 thick, from 0.721, 2.461 and
     * 0.586; at 24pt 1.44 and 1.20 thick; Word for Mac the same rule in the face it draws). On a page with a paint grid
     * (fop/CR-085) the top goes to the nearest unit from the baseline on it, and the thickness to the nearest whole
     * number of units, at least one; elsewhere they are exact. Unmarked, FOP's own
     * ({@code AbstractPathOrientedRenderer}'s: a sixteenth of the descender either side of half the descender below the
     * baseline, or of 0.45 of the cap height above it).</p>
     *
     * <p><b>Double</b> ({@code docx4j:text-decoration-style="double"}, the innermost inline's), as Word draws moved
     * text, from the single rule, its top T and thickness t (docx4j-76's readings of gold-n11 and mac-run1, 12pt): a
     * line-through as two rules of t with tops T - t and T + t, either side of the single's band (Windows 2.88 and
     * 1.92 above the baseline, the Mac 3.60 and 2.64: exact on both); an underline as two rules of half t, centred on
     * the single, their tops 2.5 t apart (the Mac's 0.72 and 1.92 around 1.20 to 1.68, exact; Windows' a unit lower,
     * open). The overline is FOP's, single.</p>
     */
    @Override
    protected void renderTextDecoration(org.apache.fop.fonts.FontMetrics fm, int fontsize, InlineArea inline,
            int baseline, int startx) {
        String style = inline.getForeignAttributeValue(
                org.apache.fop.layoutmgr.inline.WordLineLayoutManager.DECORATION_STYLE_QNAME);
        String rules = inline.getForeignAttributeValue(
                org.apache.fop.layoutmgr.inline.WordLineLayoutManager.DECORATION_RULES_QNAME);
        boolean dbl = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.DOUBLE.equals(style);
        boolean font = org.apache.fop.layoutmgr.inline.WordLineLayoutManager.FONT.equals(rules);
        if (!(dbl || font) || !(inline.hasUnderline() || inline.hasLineThrough())) {
            super.renderTextDecoration(fm, fontsize, inline, baseline, startx);
            return;
        }
        endTextObject();
        float descender = fm.getDescender(fontsize) / 1000f;
        float capHeight = fm.getCapHeight(fontsize) / 1000f;
        double h = (descender / -8.0) / 2.0; // half FOP's rule's thickness
        int x1 = startx;
        int x2 = startx + inline.getIPD();
        if (inline.hasUnderline()) {
            Color ct = (Color) inline.getTrait(Trait.UNDERLINE_COLOR);
            double t = font ? fm.getUnderlineThickness(fontsize) / 1000.0 : 2 * h;
            // FOP keeps a rule's centre (OFFontLoader takes half the thickness off the font's figure, as an AFM
            // font's is): the font's top, which Word places, is half the thickness above it
            double top = font ? baseline - (fm.getUnderlinePosition(fontsize) / 1000.0 + t / 2)
                    : baseline - descender / 2.0 - h;
            decorationRules(x1, x2, baseline, top, t, dbl, false, font, ct);
        }
        if (inline.hasOverline()) {
            Color ct = (Color) inline.getTrait(Trait.OVERLINE_COLOR);
            float y = (float) (baseline - (1.1 * capHeight));
            drawBorderLine(x1 / 1000f, (float) ((y - h) / 1000), x2 / 1000f, (float) ((y + h) / 1000), true, true,
                    BorderStyle.SOLID, ct);
        }
        if (inline.hasLineThrough()) {
            Color ct = (Color) inline.getTrait(Trait.LINETHROUGH_COLOR);
            double t = font ? fm.getStrikeoutThickness(fontsize) / 1000.0 : 2 * h;
            double top = font ? baseline - (fm.getStrikeoutPosition(fontsize) / 1000.0 + t / 2)
                    : baseline - 0.45 * capHeight - h;
            decorationRules(x1, x2, baseline, top, t, dbl, true, font, ct);
        }
    }

    /**
     * Draws a decoration's single or double rules from the single rule's top and thickness (fop/CR-088). By the font's
     * rules on a paint grid, the single's top goes to the nearest unit and its thickness to the nearest whole number of
     * units, at least one, and a double's rules are taken from it so, each top on the grid; else, as FOP's own rules,
     * through {@link #drawBorderLine}.
     * @param x1 the start, millipoints
     * @param x2 the end, millipoints
     * @param baseline the baseline, millipoints
     * @param top the single rule's top, millipoints, y down
     * @param t the single rule's thickness, millipoints
     * @param dbl whether drawn double
     * @param strike whether a line-through (else an underline)
     * @param font whether by the font's rules
     * @param color the colour
     */
    private void decorationRules(int x1, int x2, int baseline, double top, double t, boolean dbl, boolean strike,
            boolean font, Color color) {
        boolean grid = font && onPaintGrid();
        int unit = grid ? paintGrid.getUnit() : 0;
        if (grid) {
            // the single rule on the grid first, as Word's doubles are its: its top from the baseline on the grid
            top = gridY(gridY(baseline) + (top - baseline));
            t = Math.max(1, (long) Math.floor(t / unit + 0.5)) * (double) unit;
        }
        double[][] rules; // each {top, thickness}
        if (!dbl) {
            rules = new double[][] {{top, t}};
        } else if (strike) {
            rules = new double[][] {{top - t, t}, {top + t, t}};
        } else {
            double half = grid ? Math.max(1, (long) Math.floor(t / 2 / unit + 0.5)) * (double) unit : t / 2;
            double first = top + t / 2 - (2.5 * t + half) / 2;
            rules = new double[][] {{first, half}, {first + 2.5 * t, half}};
        }
        if (grid) {
            updateColor(color, true);
            double ax = gridX(x1);
            double bx = gridX(x2);
            for (double[] r : rules) {
                fillRect((float) (ax / 1000), (float) (gridY(r[0]) / 1000), (float) ((bx - ax) / 1000),
                        (float) (r[1] / 1000));
            }
            return;
        }
        for (double[] r : rules) {
            drawBorderLine(x1 / 1000f, (float) (r[0] / 1000), x2 / 1000f, (float) ((r[0] + r[1]) / 1000), true, true,
                    BorderStyle.SOLID, color);
        }
    }

    /** {@inheritDoc} */
    protected void drawBorderLine(float x1, float y1, float x2, float y2, boolean horz,
            boolean startOrBefore, BorderStyle style, Color col) {
        //Simplified implementation that is only used by renderTextDecoration()
        //drawBorders() is overridden and uses the Painter's high-level method drawBorderRect()
        updateColor(col, true);
        if (onPaintGrid()) {
            // fop/CR-085: a decoration is a rule, its ends and its top or left edge on the grid, its thickness
            // truncated to it
            double ax = gridX(x1 * 1000.0);
            double ay = gridY(y1 * 1000.0);
            if (horz) {
                double bx = gridX(x2 * 1000.0);
                double t = paintGrid.thickness((y2 - y1) * 1000.0);
                fillRect((float) (ax / 1000), (float) (ay / 1000), (float) ((bx - ax) / 1000), (float) (t / 1000));
            } else {
                double by = gridY(y2 * 1000.0);
                double t = paintGrid.thickness((x2 - x1) * 1000.0);
                fillRect((float) (ax / 1000), (float) (ay / 1000), (float) (t / 1000), (float) ((by - ay) / 1000));
            }
            return;
        }
        fillRect(x1, y1, x2 - x1, y2 - y1);
    }

    private int toMillipoints(float coordinate) {
        return Math.round(coordinate * 1000);
    }

    private Rectangle toMillipointRectangle(float x, float y, float width, float height) {
        return new Rectangle(
                toMillipoints(x),
                toMillipoints(y),
                toMillipoints(width),
                toMillipoints(height));
    }

    /** {@inheritDoc} */
    protected void fillRect(float x, float y, float width, float height) {
        try {
            painter.fillRect(
                    toMillipointRectangle(x, y, width, height),
                    this.graphicContext.getPaint());
        } catch (IFException e) {
            handleIFException(e);
        }
    }

    /** {@inheritDoc} */
    protected void moveTo(float x, float y) {
        throw new IllegalStateException("Not used");
    }

    /** {@inheritDoc} */
    protected void lineTo(float x, float y) {
        throw new IllegalStateException("Not used");
    }

    /** {@inheritDoc} */
    protected void updateColor(Color col, boolean fill) {
        if (fill) {
            this.graphicContext.setPaint(col);
        } else {
            this.graphicContext.setColor(col);
        }

    }

}
