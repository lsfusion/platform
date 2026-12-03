package lsfusion.gwt.client.navigator;

import lsfusion.gwt.client.base.AppBaseImage;
import lsfusion.gwt.client.form.property.PValue;

public class GImageElementNavigator extends GElementNavigator {

    public GImageElementNavigator() {
        super();
    }

    public GImageElementNavigator(String canonicalName) {
        super(canonicalName);
    }

    @Override
    public void updateElement(GNavigatorElement result, PValue value) {
        result.image = PValue.getImageValue(value); // was converted in convertFileValue
    }
}