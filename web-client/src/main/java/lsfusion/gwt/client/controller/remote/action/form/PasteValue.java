package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.object.GGroupObjectValue;

import java.io.Serializable;

public class PasteValue extends FormRequestCountingAction<ServerResponseResult> {
    public int propertyID;
    public GGroupObjectValue fullKey;
    public Serializable value;
    public String rawValue;

    public PasteValue() {
    }

    public PasteValue(int propertyID, GGroupObjectValue fullKey, Serializable value, String rawValue) {
        this.propertyID = propertyID;
        this.fullKey = fullKey;
        this.value = value;
        this.rawValue = rawValue;
    }
}
