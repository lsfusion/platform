package lsfusion.server.logics.form.interactive.design;

import lsfusion.base.col.interfaces.mutable.MExclSet;
import lsfusion.interop.base.view.FlexAlignment;
import lsfusion.interop.form.design.FontInfo;
import lsfusion.server.base.Custom;
import lsfusion.server.base.caches.IdentityLazy;
import lsfusion.server.base.version.NFFact;
import lsfusion.server.base.version.Version;
import lsfusion.server.base.version.interfaces.NFProperty;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.data.LogicalClass;
import lsfusion.server.logics.form.ObjectMapping;
import lsfusion.server.logics.form.interactive.ServerIdentityObject;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.FormInstanceContext;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ServerSerializationPool;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.PropertyFact;

import java.awt.*;
import java.io.DataOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import static java.lang.Math.max;
import static lsfusion.base.BaseUtils.nvl;

public abstract class ComponentView<This extends ComponentView<This, AddParent>, AddParent extends ServerIdentityObject<AddParent, ?>> extends IdentityView<This, AddParent> {

    protected NFProperty<String> elementClass = NFFact.property();
    protected NFProperty<PropertyObjectEntity> propertyElementClass = NFFact.property();

    protected NFProperty<Integer> width = NFFact.property();
    protected NFProperty<Integer> height = NFFact.property();

    protected NFProperty<Integer> span = NFFact.property();

    protected NFProperty<Boolean> defaultComponent = NFFact.property();
    protected NFProperty<Boolean> activated = NFFact.property();

    // what the design says draws the component - its `custom`, null where it says nothing: Custom.NOCUSTOM, the
    // platform's standard view (`custom = NULL`), or a custom view of its own - a React component (isReact), a
    // container's design too (ContainerView). Inside what a React view draws, a component given one keeps its own view,
    // which the React view places instead of drawing the component (FormView.isPlatformDrawn); anywhere else that view
    // draws it where it stands
    protected final NFProperty<String> custom = NFFact.property();

    protected NFProperty<Double> flex = NFFact.property();
    protected NFProperty<FlexAlignment> alignment = NFFact.property();
    protected NFProperty<Boolean> shrink = NFFact.property();
    protected NFProperty<Boolean> alignShrink = NFFact.property();
    protected NFProperty<Boolean> alignCaption = NFFact.property();
    protected NFProperty<String> overflowHorz = NFFact.property();
    protected NFProperty<String> overflowVert = NFFact.property();

    protected NFProperty<Boolean> captionVertical = NFFact.property();
    protected NFProperty<Boolean> captionLast = NFFact.property();
    protected NFProperty<FlexAlignment> captionAlignmentHorz = NFFact.property();
    protected NFProperty<FlexAlignment> captionAlignmentVert = NFFact.property();

    protected NFProperty<Integer> marginTop = NFFact.property();
    protected NFProperty<Integer> marginBottom = NFFact.property();
    protected NFProperty<Integer> marginLeft = NFFact.property();
    protected NFProperty<Integer> marginRight = NFFact.property();

    protected NFProperty<FontInfo> font = NFFact.property();
    protected NFProperty<FontInfo> captionFont = NFFact.property();
    protected NFProperty<Color> background = NFFact.property();
    protected NFProperty<Color> foreground = NFFact.property();

    protected NFProperty<PropertyObjectEntity> showIf = NFFact.property();

    protected NFProperty<ContainerView> container = NFFact.property();
    public final NFProperty<Boolean> defaultContainer = NFFact.property();

    @Override
    public String toString() {
        return getSID();
    }

    public int getWidth(FormInstanceContext context) {
        Integer width = getWidth();
        if (width != null)
            return width;

        return getDefaultWidth(context);
    }

    public int getHeight(FormInstanceContext context) {
        Integer height = getHeight();
        if (height != null)
            return height;

        return getDefaultHeight(context);
    }

    protected int getDefaultWidth(FormInstanceContext context) {
        return -1;
    }

    protected int getDefaultHeight(FormInstanceContext context) {
        return -1;
    }

    protected boolean isDefaultCaptionVertical(FormInstanceContext context) {
        return true;
    }

    protected boolean isDefaultCaptionLast(FormInstanceContext context) {
        return false;
    }

    protected FlexAlignment getDefaultCaptionAlignmentHorz(FormInstanceContext context) {
        return FlexAlignment.START;
    }

    protected FlexAlignment getDefaultCaptionAlignmentVert(FormInstanceContext context) {
        return FlexAlignment.CENTER;
    }

    protected boolean isCaptionVertical(FormInstanceContext context) {
        Boolean captionVertical = getCaptionVertical();
        if (captionVertical != null)
            return captionVertical;

        return isDefaultCaptionVertical(context);
    }

    protected boolean isCaptionLast(FormInstanceContext context) {
        Boolean captionLast = getCaptionLast();
        if (captionLast != null)
            return captionLast;

        return isDefaultCaptionLast(context);
    }

    protected FlexAlignment getCaptionAlignmentHorz(FormInstanceContext context) {
        FlexAlignment captionAlignmentHorz = getCaptionAlignmentHorz();
        if (captionAlignmentHorz != null)
            return captionAlignmentHorz;

        return getDefaultCaptionAlignmentHorz(context);
    }

    protected FlexAlignment getCaptionAlignmentVert(FormInstanceContext context) {
        FlexAlignment captionAlignmentVert = getCaptionAlignmentVert();
        if (captionAlignmentVert != null)
            return captionAlignmentVert;

        return getDefaultCaptionAlignmentVert(context);
    }

    public String getElementClass(FormInstanceContext context) {
        String elementClass = getElementClass();
        if (elementClass != null)
            return elementClass;

        return getDefaultElementClass(context);
    }

    protected String getDefaultElementClass(FormInstanceContext context) {
        return null;
    }

    /* should be set when the component is shrinked automatically inside and can not overflow (it's needed for shadows, because sometimes they overflow, but should not be clipped) */
    /* however sometimes it's not possible to shrink component to zero (input, select, etc.), but we'll ignore this */
    public boolean isShrinkOverflowVisible(FormInstanceContext context) {
        return isDefaultShrinkOverflowVisible(context);
    }

    public boolean isDefaultShrinkOverflowVisible(FormInstanceContext context) {
        return false;
    }

    public double getFlex(FormInstanceContext context) {
        Double flex = getFlex();
        if (flex != null)
            return flex;

        ContainerView container = getLayoutParamContainer();
        if (container != null && container.isTabbed()) {
            return 1;
        }
        return getDefaultFlex(context);
    }

    protected double getDefaultFlex(FormInstanceContext context) {
        return 0;
    }

    public FlexAlignment getAlignment(FormInstanceContext context) {
        FlexAlignment alignment = getAlignment();
        if (alignment != null)
            return alignment;

        ContainerView container = getLayoutParamContainer();
        if (container != null && container.isTabbed()) {
            return FlexAlignment.STRETCH;
        }
        return getDefaultAlignment(context);
    }

    protected FlexAlignment getDefaultAlignment(FormInstanceContext context) {
        return FlexAlignment.START;
    }

    public boolean isShrink(FormInstanceContext context) {
        return isShrink(context, false);
    }

    // second parameter is needed to break the recursion in container default heuristics
    public boolean isShrink(FormInstanceContext context, boolean explicit) {
        Boolean shrink = getShrink();
        if (shrink != null)
            return shrink;
        return isDefaultShrink(context, explicit);
    }

    protected boolean isDefaultShrink(FormInstanceContext context, boolean explicit) {
        return false;
    }

    public boolean isAlignShrink(FormInstanceContext context) {
        return isAlignShrink(context, false);
    }

    // second parameter is needed to break the recursion in container default heuristics
    public boolean isAlignShrink(FormInstanceContext context, boolean explicit) {
        Boolean alignShrink = getAlignShrink();
        if (alignShrink != null)
            return alignShrink;

        FlexAlignment alignment = getAlignment(context);
        if (alignment == FlexAlignment.STRETCH)
            return true;

        return isDefaultAlignShrink(context, explicit);
    }

    protected boolean isDefaultAlignShrink(FormInstanceContext context, boolean explicit) {
        return false;
    }

    public String getOverflowHorz(FormInstanceContext context) {
        String overflowHorz = getOverflowHorz();
        if (overflowHorz != null) {
            return overflowHorz;
        }

        if (isShrinkOverflowVisible(context))
            return "visible";

        return "auto";
    }

    public String getOverflowVert(FormInstanceContext context) {
        String overflowVert = getOverflowVert();
        if (overflowVert != null) {
            return overflowVert;
        }

        if (isShrinkOverflowVisible(context))
            return "visible";

        return "auto";
    }

    protected final FormEntity.ExProperty activeTab;

    public Property<?> getNFActiveTab(Version version) {
        return activeTab.getNF(version);
    }

    public Property<?> getActiveTab() {
        return activeTab.get();
    }

    public void updateActiveTabProperty(DataSession session, Boolean value) throws SQLException, SQLHandledException {
        Property<?> activeTab = getActiveTab();
        if (activeTab != null)
            activeTab.change(session, value);
    }

    protected String sID;

    public String getSID() {
        return sID;
    }

    public void setSID(String sID) {
        this.sID = sID;
    }

    public ComponentView() {
        activeTab = new FormEntity.ExProperty(() -> PropertyFact.createChangeDataPropRev("ACTIVE TAB", this, LogicalClass.instance));
    }

    public void setSize(Dimension size, Version version) {
        this.setWidth(size.width, version);
        this.setHeight(size.height, version);
    }

    public void setMargin(int margin, Version version) {
        setMarginTop(margin, version);
        setMarginBottom(margin, version);
        setMarginLeft(margin, version);
        setMarginRight(margin, version);
    }

    public ComponentView findById(int id) {
        if(getID() == id)
            return this;
        return null;
    }

    public ComponentView getHiddenContainer() { // when used for hidden optimization
        return getContainer();
    }
    public ComponentView getNFHiddenContainer(Version version) {
        return getNFContainer(version);
    }
    public ContainerView getLayoutParamContainer() { // for using in default layouting parameters
        return getContainer();
    }

    @IdentityLazy
    public boolean isDesignHidden() {
        if(isMain()) // the form's main container has no container either, but it is the one never hidden
            return false;
        ComponentView parent = getHiddenContainer();
        if(parent == null)
            return true;
        if(parent.isMain())
            return false;
        return parent.isDesignHidden();

    }
    @IdentityLazy
    public ComponentView getDynamicHidableContainer() { // show if or user hideable
        if(isMain())
            return null;

        if(isDynamicHidable())
            return this;

        return getHiddenContainer().getDynamicHidableContainer();
    }

    @IdentityLazy
    public ComponentView getUserHidableContainer() {
        if (isMain())
            return null;

        if(isUserHidable())
            return this;

        return getHiddenContainer().getUserHidableContainer();
    }

    @IdentityLazy
    public ComponentView getShowIfHidableContainer() {
        if (isMain())
            return null;

        if(isShowIfHidable())
            return this;

        return getHiddenContainer().getShowIfHidableContainer();
    }

    public boolean isMain() {
        return this instanceof ContainerView && ((ContainerView) this).main;
    }

    public boolean isDynamicHidable() {
        return isShowIfHidable() || isUserHidable();
    }

    public boolean isShowIfHidable() {
        return this.getShowIf() != null;
    }

    // the user / client drives this component's visibility and syncs it to the server, so its data is not read while
    // hidden. Three variants: an unselected tab (exclusive, one of N), a collapsed captioned container, and a
    // platform-drawn component a CUSTOM REACT component is not showing — the last two are the isolated "this one is
    // hidden" kind. A component with a React place has only the last: React draws its parent - no tab strip
    // (isTabbed) - and it has no collapse header (isCollapsible), so what a React view draws is never hidden, and what
    // it places it shows or not
    public boolean isUserHidable() {
        ComponentView parent = getHiddenContainer();
        assert parent != null;
        if (isReactHidable())
            return true;
        if (parent instanceof ContainerView && ((ContainerView) parent).isTabbed())
            return true;

        return this instanceof ContainerView && ((ContainerView) this).isCollapsible();
    }

    // where this component's LABEL is drawn, whose visibility the label follows: a user-hidable component's label is
    // drawn by its parent - a tab strip draws a page's title, a collapse header a container's caption, a React view the
    // caption of a platform-drawn child it places - so it stays on screen while the component itself is hidden; any
    // other component's label is drawn with it
    public ComponentView getLabelPlace() {
        return !isMain() && isUserHidable() ? getHiddenContainer() : this;
    }

    // WHERE THIS COMPONENT IS: the React view that draws or places it - a component's whose custom is a React component
    // (isReact): a container's, or a grid's, which holds its record -, null when the platform draws it where it stands.
    // Walked from the component's CONTAINER - a grid's record, which has none, is in its grid (getHiddenContainer): a
    // React view answers, a component with a view of its own (hasExplicitCustom) ends the walk - that view draws
    // everything under it. Whether the component itself has one says only which entry it has there, its content or its
    // descriptor, never where the entry goes. A React view inside what another one draws is a view of its own, so the
    // first one reached is the only one there is (mirrors GComponent.getReactPlace, which ends the walk at a
    // platform-drawn component - the same answer: the topmost of these under a React view is platform-drawn, and one
    // under none has no React place to find)
    public ComponentView getReactPlace() {
        return getReactPlaceFrom(getHiddenContainer());
    }
    // ... and WHERE WHAT IT DRAWS IS, its content - what a container holds, the rows of a grid, the buttons of a
    // toolbar -: the same walk from the component itself, so one whose custom is a React component answers itself, one
    // with another view of its own nothing - that view draws it whole -, any other where it is (mirrors
    // GReactFormData.drawn)
    public ComponentView getContentReactPlace() {
        return getReactPlaceFrom(this);
    }
    // ... the walk itself, up from a component
    private static ComponentView getReactPlaceFrom(ComponentView component) {
        for (ComponentView parent = component; parent != null; parent = parent.getHiddenContainer()) {
            // the first React view answers - one REMOVEd from the design holds what it held, but nothing draws it
            if (parent.isReact())
                return parent.isInForm() ? parent : null;
            if (parent.hasExplicitCustom())
                return null;
        }
        return null;
    }
    // whether the component is in the form's design at all: a REMOVEd one is not, and neither is what it held. A grid's
    // record has no container, and is where its grid is (getHiddenContainer) (mirrors GComponent.isInForm)
    public boolean isInForm() {
        ComponentView component = this;
        while (component.getHiddenContainer() != null)
            component = component.getHiddenContainer();
        return component.isMain();
    }

    // React draws this component from data: it has a React place and no view of its own - the other half of what has
    // one, a component with a view of its own there, React places (isReactHidable) (mirrors GComponent.isReactDrawn)
    public boolean isReactDrawn() {
        return !hasExplicitCustom() && getReactPlace() != null;
    }

    // a component a React view shows or not, telling the server which (ReactContainerView reports them, as a set): a
    // platform-drawn component it places - at any depth under the containers that view draws itself -, shown while
    // placed. Never asked of a LIST property, which is as hidden as what draws its rows (FormEntity.getDrawComponent)
    // and which no view reports - its renderers are placed per row: for one this walk starts at the box it is parked
    // in, not at its rows as FormView.isPlatformDrawn does, and means nothing (asking its rows here would need the
    // form, which a component does not know). And a container the view draws (ContainerView)
    public boolean isReactHidable() {
        return hasExplicitCustom() && getReactPlace() != null;
    }

    protected boolean hasPropertyComponent() {
        return getShowIf() != null || getPropertyElementClass() != null;
    }

    public void fillPropertyComponents(MExclSet<ComponentView> mComponents) {
        if(hasPropertyComponent())
            mComponents.exclAdd(this);
    }
    // the components INSIDE this one whose visibility the client is sent (ContainerView.fillBaseComponents): none, but
    // in a container and in a grid's record
    public void fillBaseComponents(MExclSet<ComponentView> mComponents, boolean showIf, Predicate<ContainerView> reactShown) {
    }

    public boolean isAncestorOf(ComponentView container) {
        return equals(container);
    }

    public boolean isNFAncestorOf(ComponentView container, Version version) {
        Set<ComponentView> path = new HashSet<>(); // two designs merged can make a circle, which a MOVE after them can break
        for(ComponentView inside = container; inside != null && path.add(inside); inside = inside.getNFHiddenContainer(version))
            if(equals(inside))
                return true;
        return false;
    }

    void setContainer(ContainerView container, Version version) {
        this.container.set(container, version);
    }

    public void removeFromParent(Version version) {
        ContainerView nf = getNFContainer(version);
        if(nf != null) {
            nf.children.remove(this, version);
            setContainer(null, version);
        }
    }

    public void customSerialize(ServerSerializationPool pool, DataOutputStream outStream) throws IOException {
        pool.writeObject(outStream, getFont());
        pool.writeObject(outStream, getCaptionFont());
        pool.writeObject(outStream, getBackground());
        pool.writeObject(outStream, getForeground());
        pool.serializeObject(outStream, getContainer());

        pool.writeString(outStream, getElementClass(pool.context));

        outStream.writeInt(getWidth(pool.context));
        outStream.writeInt(getHeight(pool.context));

        outStream.writeInt(getSpan());

        outStream.writeDouble(getFlex(pool.context));
        pool.writeObject(outStream, getAlignment(pool.context));
        outStream.writeBoolean(isShrink(pool.context));
        outStream.writeBoolean(isAlignShrink(pool.context));
        pool.writeObject(outStream, getAlignCaption());
        pool.writeString(outStream, getOverflowHorz(pool.context));
        pool.writeString(outStream, getOverflowVert(pool.context));

        outStream.writeInt(getMarginTop());
        outStream.writeInt(getMarginBottom());
        outStream.writeInt(getMarginLeft());
        outStream.writeInt(getMarginRight());

        outStream.writeBoolean(isCaptionVertical(pool.context));
        outStream.writeBoolean(isCaptionLast(pool.context));
        pool.writeObject(outStream, getCaptionAlignmentHorz(pool.context));
        pool.writeObject(outStream, getCaptionAlignmentVert(pool.context));

        outStream.writeBoolean(isDefaultComponent());

        outStream.writeBoolean(pool.context.view.isPlatformDrawn(this)); // what the client is told is where it stands
        pool.writeString(outStream, getCustom());
        outStream.writeBoolean(isReact());

        pool.writeString(outStream, getSID());
    }

    public String getElementClass() {
        return elementClass.get();
    }
    public void setElementClass(String value, Version version) {
        elementClass.set(value, version);
    }

    public PropertyObjectEntity getPropertyElementClass() {
        return propertyElementClass.get();
    }
    public void setPropertyElementClass(PropertyObjectEntity value, Version version) {
        propertyElementClass.set(value, version);
    }

    public Integer getWidth() {
        return width.get();
    }
    public Integer getNFWidth(Version version) {
        return width.getNF(version);
    }
    public void setWidth(Integer value, Version version) {
        width.set(value, version);
    }

    public Integer getHeight() {
        return height.get();
    }
    public Integer getNFHeight(Version version) {
        return height.getNF(version);
    }
    public void setHeight(Integer value, Version version) {
        height.set(value, version);
    }

    public Integer getSpan() {
        return nvl(span.get(), 1);
    }
    public void setSpan(Integer value, Version version) {
        span.set(value, version);
    }

    public boolean isDefaultComponent() {
        return nvl(defaultComponent.get(), false);
    }
    public void setDefaultComponent(Boolean value, Version version) {
        defaultComponent.set(value, version);
    }

    public boolean isActivated() {
        return nvl(activated.get(), false);
    }
    public void setActivated(Boolean value, Version version) {
        activated.set(value, version);
    }

    // whether the component is drawn by a view of its own rather than by a custom view above it: the design gives it a
    // custom - the standard view or one of its own (PropertyDrawView adds the FORM's CUSTOM renderer)
    public boolean hasExplicitCustom() {
        return custom.get() != null;
    }
    // the component's own custom view, none where the design gives it the standard view or says nothing: a React
    // component's name, the one a component that is not a container takes, or a container's design (ContainerView)
    public String getCustom() {
        String value = custom.get();
        return Custom.NOCUSTOM.equals(value) ? null : value;
    }
    // Custom.NOCUSTOM, the standard view, or a React component (a container takes a design of its own too)
    public void setCustom(String value, Version version) {
        custom.set(value, version);
    }
    // a React component draws it: React is INFERRED from the custom value (not stored) - a bare component identifier
    // (UpperCamel) names a React component; '', an HTML template ('<div><Platform:child></div>'), or a lower-case/path
    // string is a container's plain custom design
    public boolean isReact() {
        return Custom.isReactComponent(getCustom());
    }

    public Double getFlex() {
        return flex.get();
    }
    public void setFlex(Double value, Version version) {
        flex.set(value, version);
    }

    public FlexAlignment getAlignment() {
        return alignment.get();
    }
    public void setAlignment(FlexAlignment value, Version version) {
        alignment.set(value, version);
    }

    public Boolean getShrink() {
        return shrink.get();
    }
    public void setShrink(Boolean value, Version version) {
        shrink.set(value, version);
    }

    public Boolean getAlignShrink() {
        return alignShrink.get();
    }
    public void setAlignShrink(Boolean value, Version version) {
        alignShrink.set(value, version);
    }

    public Boolean getAlignCaption() {
        return alignCaption.get();
    }
    public void setAlignCaption(Boolean value, Version version) {
        alignCaption.set(value, version);
    }

    public String getOverflowHorz() {
        return overflowHorz.get();
    }
    public void setOverflowHorz(String value, Version version) {
        overflowHorz.set(value, version);
    }

    public String getOverflowVert() {
        return overflowVert.get();
    }
    public void setOverflowVert(String value, Version version) {
        overflowVert.set(value, version);
    }

    public Boolean getCaptionVertical() {
        return captionVertical.get();
    }
    public void setCaptionVertical(Boolean value, Version version) {
        captionVertical.set(value, version);
    }

    public Boolean getCaptionLast() {
        return captionLast.get();
    }
    public void setCaptionLast(Boolean value, Version version) {
        captionLast.set(value, version);
    }

    public FlexAlignment getCaptionAlignmentHorz() {
        return captionAlignmentHorz.get();
    }
    public void setCaptionAlignmentHorz(FlexAlignment value, Version version) {
        captionAlignmentHorz.set(value, version);
    }

    public FlexAlignment getCaptionAlignmentVert() {
        return captionAlignmentVert.get();
    }
    public void setCaptionAlignmentVert(FlexAlignment value, Version version) {
        captionAlignmentVert.set(value, version);
    }

    public int getMarginTop() {
        return nvl(marginTop.get(), 0);
    }
    public void setMarginTop(int value, Version version) {
        marginTop.set(max(0, value), version);
    }

    public int getMarginBottom() {
        return nvl(marginBottom.get(), 0);
    }
    public void setMarginBottom(int value, Version version) {
        marginBottom.set(max(0, value), version);
    }

    public int getMarginLeft() {
        return nvl(marginLeft.get(), 0);
    }
    public void setMarginLeft(int value, Version version) {
        marginLeft.set(max(0, value), version);
    }

    public int getMarginRight() {
        return nvl(marginRight.get(), 0);
    }
    public void setMarginRight(int value, Version version) {
        marginRight.set(max(0, value), version);
    }

    public FontInfo getFont() {
        return font.get();
    }
    public FontInfo getNFFont(Version version) {
        return font.getNF(version);
    }
    public void setFont(FontInfo value, Version version) {
        font.set(value, version);
    }

    public FontInfo getCaptionFont() {
        return captionFont.get();
    }
    public void setCaptionFont(FontInfo value, Version version) {
        captionFont.set(value, version);
    }

    public Color getBackground() {
        return background.get();
    }
    public void setBackground(Color value, Version version) {
        background.set(value, version);
    }

    public Color getForeground() {
        return foreground.get();
    }
    public void setForeground(Color value, Version version) {
        foreground.set(value, version);
    }

    public PropertyObjectEntity getShowIf() {
        return showIf.get();
    }
    public void setShowIf(PropertyObjectEntity value, Version version) {
        showIf.set(value, version);
    }

    public ContainerView getContainer() {
        return container.get();
    }
    public ContainerView getNFContainer(Version version) {
        return container.getNF(version);
    }
    public ContainerView getNFContainer(Version version, boolean allowRead) {
        return container.getNF(version, allowRead);
    }

    private volatile boolean finalizedChanges; // volatile : the check outside the monitor has to see everything finalizeChanges wrote

    // a form finalizes its property draws, then walks its container tree, then all its components again - each pass reaching the same component,
    // and each pass walking the dozens of versioned cells below. the same guard ActionOrProperty and FormEntity already carry
    public void finalizeAroundInit() {
        if(finalizedChanges)
            return;

        synchronized (this) {
            if(finalizedChanges)
                return;

            finalizeChanges();
            finalizedChanges = true;
        }
    }

    protected void finalizeChanges() {
        elementClass.finalizeChanges();
        propertyElementClass.finalizeChanges();
        width.finalizeChanges();
        height.finalizeChanges();
        span.finalizeChanges();
        defaultComponent.finalizeChanges();
        activated.finalizeChanges();
        custom.finalizeChanges();
        flex.finalizeChanges();
        alignment.finalizeChanges();
        shrink.finalizeChanges();
        alignShrink.finalizeChanges();
        alignCaption.finalizeChanges();
        overflowHorz.finalizeChanges();
        overflowVert.finalizeChanges();
        captionVertical.finalizeChanges();
        captionLast.finalizeChanges();
        captionAlignmentHorz.finalizeChanges();
        captionAlignmentVert.finalizeChanges();
        marginTop.finalizeChanges();
        marginBottom.finalizeChanges();
        marginLeft.finalizeChanges();
        marginRight.finalizeChanges();
        font.finalizeChanges();
        captionFont.finalizeChanges();
        background.finalizeChanges();
        foreground.finalizeChanges();
        showIf.finalizeChanges();
        container.finalizeChanges();
        defaultContainer.finalizeChanges();
    }

    public void prereadAutoIcons(FormView formView, ConnectionContext context) {
    }

    // copy-constructor
    protected ComponentView(This src, ObjectMapping mapping) {
        super(src, mapping);

        this.sID = src.sID;

        activeTab = mapping.get(src.activeTab);

    }
    @Override
    public void extend(This src, ObjectMapping mapping) {
        super.extend(src, mapping);

        mapping.set(container, src.container);
        mapping.sets(defaultContainer, src.defaultContainer);

        mapping.sets(elementClass, src.elementClass);
        mapping.set(propertyElementClass, src.propertyElementClass);

        mapping.sets(width, src.width);
        mapping.sets(height, src.height);

        mapping.sets(span, src.span);

        mapping.sets(defaultComponent,src.defaultComponent);
        mapping.sets(activated, src.activated);
        mapping.sets(custom, src.custom);

        mapping.sets(flex, src.flex);
        mapping.sets(alignment, src.alignment);
        mapping.sets(shrink, src.shrink);
        mapping.sets(alignShrink,src.alignShrink);
        mapping.sets(alignCaption,src.alignCaption);
        mapping.sets(overflowHorz,src.overflowHorz);
        mapping.sets(overflowVert,src.overflowVert);

        mapping.sets(captionVertical,src.captionVertical);
        mapping.sets(captionLast,src.captionLast);
        mapping.sets(captionAlignmentHorz,src.captionAlignmentHorz);
        mapping.sets(captionAlignmentVert,src.captionAlignmentVert);

        mapping.sets(marginTop,src.marginTop);
        mapping.sets(marginBottom,src.marginBottom);
        mapping.sets(marginLeft,src.marginLeft);
        mapping.sets(marginRight,src.marginRight);

        mapping.sets(font, src.font);
        mapping.sets(captionFont, src.captionFont);
        mapping.sets(background, src.background);
        mapping.sets(foreground, src.foreground);

        mapping.set(showIf, src.showIf);
    }
    // no add


    @Override
    public void rename(This src, ObjectMapping mapping) {
        String rename = mapping.renameObjects.get(src);
        if(rename != null)
            setSID(rename);
    }
}
