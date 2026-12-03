package lsfusion.gwt.client.form.property;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.classes.GType;

// HOW A PROJECTED VALUE IS WRITTEN (GPropertyProjection): as JS has it, which a React view is given (GReactFormData) -
// a date as a Date
public enum GValueFormat {
    JS {
        public JavaScriptObject convert(GType type, GPropertyDraw property, PValue value) {
            return JSValueConverter.convertToJSValue(type, property, true, value);
        }
    };

    // a value of a type - of a property, which draws an image by its value where it is named so; none for a value
    // that is not the property's own (a footer, a condition's)
    public abstract JavaScriptObject convert(GType type, GPropertyDraw property, PValue value);
}
