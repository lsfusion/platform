package lsfusion.gwt.client.form.property;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.base.BaseImage;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.property.cell.view.RendererType;

// how an attribute reader's value is converted for the projection — declared by the reader
// (getAttributeConverter) and converted polymorphically here, in the format it is written in (GValueFormat), which only a
// value-typed attribute, the footer, reads. Returns the JS value to store: a String, Boolean or plain JS object.
public enum GAttributeConverter {
    CLASS   { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return PValue.getClassStringValue(v); } },
    COLOR   { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return PValue.getColorStringValue(v); } },
    CAPTION { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return GPropertyDraw.getDynamicCaption(v); } },
    STRING  { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return PValue.getStringValue(v); } },
    TEXT    { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return trim(PValue.getStringValue(v)); } }, // trimmed string, like getDynamicComment / getDynamicTooltip
    IMAGE   { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { BaseImage i = PValue.getImageValue(v); return i != null ? i.createImageHTML() : null; } },
    BOOLEAN { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return PValue.get3SBooleanValue(v); } }, // 3-state, like GGridTable.setReadOnly; may be null
    FLAG    { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return PValue.getBooleanValue(v); } }, // 2-state present->true (like row select): NOT get3SBooleanValue (a client-optimistic false is still present -> true)
    FONT    { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { GFont font = PValue.getFontValue(v); return font != null ? buildFont(font.family, font.size, font.bold, font.italic) : null; } }, // plain { family, size, bold, italic }
    FOOTER  { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return f.convert(d.getRenderType(RendererType.FOOTER), null, v); } }, // value-typed, of the footer's own type
    JSON    { public Object convert(PValue v, GPropertyDraw d, GValueFormat f) { return JSValueConverter.convertToJSValue(GJSONType.instance, null, false, v); } }; // JSON, like the GWT views

    public abstract Object convert(PValue value, GPropertyDraw draw, GValueFormat format);

    private static String trim(String s) { return s != null ? s.trim() : null; }

    private static native JavaScriptObject buildFont(String family, int size, boolean bold, boolean italic) /*-{ return { family: family, size: size, bold: bold, italic: italic }; }-*/;
}
