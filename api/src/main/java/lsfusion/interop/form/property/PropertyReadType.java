package lsfusion.interop.form.property;

public class PropertyReadType {
    public final static byte DRAW = 0;

    public final static byte CAPTION = 1;

    public final static byte SHOWIF = 2;

    public final static byte FOOTER = 3;

    public final static byte READONLY = 4;

    public final static byte CELL_BACKGROUND = 5;

    public final static byte CELL_FOREGROUND = 6;

    public final static byte ROW_BACKGROUND = 7;

    public final static byte ROW_FOREGROUND = 8;

    public final static byte LAST = 9;

    public final static byte CONTAINER_CAPTION = 10;

    public final static byte IMAGE = 11;

    public final static byte CUSTOM = 12;

    public final static byte COMPONENT_SHOWIF = 13;

    public final static byte CUSTOM_OPTIONS = 14;

    public final static byte CONTAINER_IMAGE = 15;

    public final static byte CELL_VALUEELEMENTCLASS = 16;

    public final static byte COMPONENT_ELEMENTCLASS = 17;

    public final static byte CAPTIONELEMENTCLASS = 18;

    public final static byte COMMENT = 19;

    public final static byte COMMENTELEMENTCLASS = 20;

    public final static byte PLACEHOLDER = 21;

    public final static byte TOOLTIP = 22;

    public final static byte VALUETOOLTIP = 23;

    public final static byte PATTERN = 24;

    public final static byte REGEXP = 25;

    public final static byte REGEXPMESSAGE = 26;

    public final static byte CELL_FONT = 27;

    public final static byte CONTAINER_CAPTIONCLASS = 28;

    public final static byte CONTAINER_VALUECLASS = 29;

    public final static byte GRID_VALUECLASS = 30;

    public final static byte CELL_GRIDELEMENTCLASS = 31;

    public final static byte PROPERTY_CUSTOM_OPTIONS = 32;

    public final static byte CHANGEKEY = 33;

    public final static byte CHANGEMOUSE = 34;

    public final static byte TREE_HIERARCHICALCAPTION = 35;

    public final static byte FOOTERELEMENTCLASS = 36;

    public final static byte DEFAULTVALUE = 37;

    public final static byte ROW_SELECT = 38;

    // whether the server holds a property's values back - not read while what draws them is hidden, or while their
    // group waits for its update (FormInstance.pendingRead): TRUE under the empty key with every response that holds a
    // read of them back, NULL with the one that reads them
    public final static byte PENDING = 39;

    public final static byte PIVOT_ORDER = 40;
}
