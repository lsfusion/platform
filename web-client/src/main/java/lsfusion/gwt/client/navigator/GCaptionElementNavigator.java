package lsfusion.gwt.client.navigator;

import lsfusion.gwt.client.form.property.PValue;

public class GCaptionElementNavigator extends GElementNavigator {

    public GCaptionElementNavigator() {
        super();
    }

    public GCaptionElementNavigator(String canonicalName) {
        super(canonicalName);
    }

    @Override
    public void updateElement(GNavigatorElement result, PValue value) {
        result.caption = PValue.getCaptionStringValue(value);
    }
}