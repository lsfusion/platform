package lsfusion.server.language.proxy;

import lsfusion.server.base.version.Version;
import lsfusion.server.logics.form.interactive.design.object.GridPropertyView;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.physics.dev.i18n.LocalizedString;

public class GridPropertyViewProxy<T extends GridPropertyView> extends ComponentViewProxy<T> {

    public GridPropertyViewProxy(T target) {
        super(target);
    }

    public void setValueClass(Object caption) {
        Version version = getVersion();
        if(caption instanceof LocalizedString) {
            target.setValueClass(((LocalizedString) caption).getSourceString(), version);
            target.setPropertyValueClass(null, version);
        } else
            target.setPropertyValueClass((PropertyObjectEntity<?>) caption, version);
    }
}
