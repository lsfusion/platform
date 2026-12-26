package lsfusion.server.language.proxy;

import lsfusion.interop.base.view.FlexAlignment;
import lsfusion.server.base.version.Version;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.physics.dev.i18n.LocalizedString;

public class ContainerViewProxy extends ComponentViewProxy<ContainerView> {

    public ContainerViewProxy(ContainerView target) {
        super(target);
    }

    @SuppressWarnings("unused")
    public void setCaption(Object caption) {
        Version version = getVersion();
        if(caption instanceof LocalizedString) {
            target.setCaption((LocalizedString) caption, version);
            target.setPropertyCaption(null, version);
        } else {
            // we want to keep base name for example for form name prediction in async form opening
            if (target.getNFCaption(version) == null) {
                // it's important for web-client to know that caption may appear as container caption is implemented as wrapper panel
                target.setCaption(LocalizedString.NONAME, version);
            }
            target.setPropertyCaption((PropertyObjectEntity<?>) caption, version);
        }
    }

    @SuppressWarnings("unused")
    public void setCaptionClass(Object caption) {
        Version version = getVersion();
        if(caption instanceof LocalizedString) {
            target.setCaptionClass(((LocalizedString) caption).getSourceString(), version);
            target.setPropertyCaptionClass(null, version);
        } else
            target.setPropertyCaptionClass((PropertyObjectEntity<?>) caption, version);
    }

    @SuppressWarnings("unused")
    public void setValueClass(Object caption) {
        Version version = getVersion();
        if(caption instanceof LocalizedString) {
            target.setValueClass(((LocalizedString) caption).getSourceString(), version);
            target.setPropertyValueClass(null, version);
        } else
            target.setPropertyValueClass((PropertyObjectEntity<?>) caption, version);
    }

    @SuppressWarnings("unused")
    public void setImage(Object image) {
        Version version = getVersion();
        if(image instanceof LocalizedString) {
            target.setImage(((LocalizedString) image).getSourceString(), null, version); // should be something else, but for now it's not that important
            target.setPropertyImage(null, version);
        } else {
            // we want to keep base name for example for form name prediction in async form opening
//            if (target.caption == null) {
                // it's important for web-client to know that caption may appear as container caption is implemented as wrapper panel
//                target.caption = LocalizedString.NONAME;
//            }
            target.setPropertyImage((PropertyObjectEntity<?>) image, version);
        }
    }

    @SuppressWarnings("unused")
    public void setCollapsible(boolean collapsible) {
        target.setCollapsible(collapsible, getVersion());
    }

    @SuppressWarnings("unused")
    public void setPopup(boolean popup) {
        target.setPopup(popup, getVersion());
    }

    @SuppressWarnings("unused")
    public void setBorder(boolean border) {
        target.setBorder(border, getVersion());
    }

    @SuppressWarnings("unused")
    public void setCollapsed(boolean collapsed) {
        target.setCollapsed(collapsed, getVersion());
    }

    @SuppressWarnings("unused")
    public void setHorizontal(boolean horizontal) {
        target.setHorizontal(horizontal, getVersion());
    }

    @SuppressWarnings("unused")
    public void setTabbed(boolean tabbed) {
        target.setTabbed(tabbed, getVersion());
    }

    @SuppressWarnings("unused")
    public void setChildrenAlignment(FlexAlignment childrenAlignment) {
        target.setChildrenAlignment(childrenAlignment, getVersion());
    }

    @SuppressWarnings("unused")
    public void setGrid(boolean grid) {
        target.setGrid(grid, getVersion());
    }

    @SuppressWarnings("unused")
    public void setWrap(boolean wrap) {
        target.setWrap(wrap, getVersion());
    }

    @SuppressWarnings("unused")
    public void setAlignCaptions(boolean alignCaptions) {
        target.setAlignCaptions(alignCaptions, getVersion());
    }

    @SuppressWarnings("unused")
    public void setResizeOverflow(boolean resizeOverflow) {
        target.setResizeOverflow(resizeOverflow, getVersion());
    }

    @SuppressWarnings("unused")
    public void setLines(int lines) {
        target.setLines(lines, getVersion());
    }

    @SuppressWarnings("unused")
    public void setReversed(boolean reversed) {
        target.setReversed(reversed, getVersion());
    }

    @SuppressWarnings("unused")
    public void setLineSize(int lineSize) {
        target.setLineSize(lineSize, getVersion());
    }

    @SuppressWarnings("unused")
    public void setCaptionLineSize(int captionLineSize) {
        target.setCaptionLineSize(captionLineSize, getVersion());
    }

    @SuppressWarnings("unused")
    public void setLineShrink(boolean lineShrink) {
        target.setLineShrink(lineShrink, getVersion());
    }

    @SuppressWarnings("unused")
    @Override
    public void setCustom(Object custom) {
        // a CUSTOM container: the value IS the design. React vs plain custom is inferred from this string in
        // ComponentView.isReact() (a component identifier -> React; '' / HTML template / property -> plain custom),
        // so nothing else is set here - and NULL is the standard view, which every component takes
        if(isExplicitNull(custom))
            super.setCustom(custom);
        else if(custom instanceof LocalizedString)
            target.setCustom(custom.toString(), getVersion());
        else
            target.setPropertyCustom((PropertyObjectEntity<?>) custom, getVersion());
    }
    
    // USERFILTER component became FILTERS container in v5.0, use REMOVE FILTERS(...) instead
    @Deprecated //deprecated since 5.0, will be removed in 8.0
    public void setVisible(boolean visible) {
        if (target.getSID().startsWith("FILTERS") && !visible) {
            target.removeFromParent(Version.current());
        }
    }
}
