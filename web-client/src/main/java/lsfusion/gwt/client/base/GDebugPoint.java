package lsfusion.gwt.client.base;

import com.google.gwt.core.client.JavaScriptObject;

import static lsfusion.gwt.client.base.GwtClientUtils.*;

// WHERE AN ELEMENT IS DECLARED, as the server writes it (DebugInfo.DebugPoint): `Module(line:column)`, from 1, with `↕`
// after the column inside a metacode the file does not have expanded - the file has its @ statement, and the line counts
// the code the metacodes generate as if the file had it -, and the file of the module, the resource path
// lsfusion_files_read takes, none of a module no file has (a customization code's). What a detailed tooltip shows and
// links to the IDE (TooltipManager.setLink), and the debug info of the state gives (GFormState, GNavigatorState)
public class GDebugPoint {
    private static final String METACODE = "↕";

    public final String text; // as the tooltip shows it
    public final String module;
    public final String path;
    public final int line;
    public final int column;
    public final boolean metacode;

    private GDebugPoint(String text, String module, String path, String position) {
        this.text = text;
        this.module = module;
        this.path = path;
        metacode = position.endsWith(METACODE);
        int colon = position.indexOf(':');
        line = Integer.parseInt(position.substring(0, colon));
        column = Integer.parseInt(position.substring(colon + 1, position.length() - (metacode ? METACODE.length() : 0)));
    }

    // where the `(` of the position the text ends with is, -1 where it ends with none
    private static int open(String text) {
        return text != null && text.endsWith(")") ? text.lastIndexOf('(') : -1;
    }

    // of `Module(line:column)` and the module's file; null where there is none - '' of a navigator element
    public static GDebugPoint read(String text, String path) {
        int open = open(text);
        return open < 0 ? null : new GDebugPoint(text, text.substring(0, open), path, text.substring(open + 1, text.length() - 1));
    }
    // ... of `/path/Module.lsf(line:column)` (DebugPoint.getFullPath), a form property's: no module - the tooltip shows it
    // by the name of its file -, and no file of `null(line:column)`, of a module no file has
    public static GDebugPoint readFull(String fullPath) {
        int open = open(fullPath);
        if (open < 0)
            return null;
        String path = fullPath.substring(0, open);
        return new GDebugPoint(fullPath.substring(path.lastIndexOf('/') + 1).replace(".lsf", ""), null,
                path.startsWith("/") ? path : null, fullPath.substring(open + 1, fullPath.length() - 1));
    }

    // ... as the state gives it, each of its fields that it has
    public static void emit(JavaScriptObject target, String field, GDebugPoint point) {
        if (point == null)
            return;
        JavaScriptObject entry = newObject();
        if (point.module != null)
            setField(entry, "module", point.module);
        if (point.path != null)
            setField(entry, "path", point.path);
        setField(entry, "line", (double) point.line);
        setField(entry, "column", (double) point.column);
        setFlag(entry, "metacode", point.metacode);
        setField(target, field, entry);
    }
    // the debug info of an element as the state gives it: what every element's tooltip shows - its canonical name and
    // where it is declared -, each that it has
    public static JavaScriptObject writeDebugInfo(String canonicalName, String creationPath, String path) {
        JavaScriptObject info = newObject();
        if (canonicalName != null)
            setField(info, "canonicalName", canonicalName);
        emit(info, "declaration", read(creationPath, path));
        return info;
    }
}
