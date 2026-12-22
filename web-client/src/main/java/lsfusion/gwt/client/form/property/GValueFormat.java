package lsfusion.gwt.client.form.property;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.object.GGroupObjectValue;

import static lsfusion.gwt.client.base.GwtClientUtils.newObject;

// HOW A PROJECTED VALUE IS WRITTEN (GPropertyProjection): as JS has it, which a React view is given (GReactFormData) -
// a date as a Date -, or as JSON has it, which the form's state gives (GFormState) - a date as its ISO string -: the
// same values, by the same rules
// - a call takes the JSON's back (JSValueConverter.fromJSDate)
public enum GValueFormat {
    JS {
        public JavaScriptObject convert(GType type, GPropertyDraw property, PValue value) {
            return JSValueConverter.convertToJSValue(type, property, true, value);
        }
        @Override
        public JavaScriptObject writeRowKey(GGroupObjectValue key, GFormObjects form) {
            JavaScriptObject row = newObject();
            GGroupObjectValue.registerRow(row, key, form);
            return row;
        }
    },
    JSON {
        public JavaScriptObject convert(GType type, GPropertyDraw property, PValue value) {
            return JSValueConverter.convertToJSONValue(type, property, value);
        }
        @Override
        public String getTypeName(GType type) {
            return JSValueConverter.getJSONTypeName(type);
        }
    };

    // a value of a type - of a property, which draws an image by its value where it is named so; none for a value
    // that is not the property's own (a footer, a condition's)
    public abstract JavaScriptObject convert(GType type, GPropertyDraw property, PValue value);
    // ... and the name of the kind a value of a type is of, as an entry's `type` says it
    public String getTypeName(GType type) {
        return JSValueConverter.getJSTypeName(type);
    }
    // ... and what names a row of a group, or a column of a property grouped in COLUMNS: its key, as the page shows it,
    // which a call takes as the row or the column, and the values of its objects by their names, which a server call takes
    // for their parameters (GGroupObjectValue.setKey), a view's with its handle too (registerRow)
    public JavaScriptObject writeRowKey(GGroupObjectValue key, GFormObjects form) {
        JavaScriptObject row = newObject();
        GGroupObjectValue.setKey(row, key, form, this);
        return row;
    }
}
