package lsfusion.base;

import lsfusion.http.controller.MainController;

import javax.servlet.http.HttpServletRequest;
import java.text.MessageFormat;
import java.util.Locale;

public class ServerMessages {
    
    public static String getString(HttpServletRequest request, String key, Object... params) {
        String string = getString(key, ServerUtils.getLocale(request));
        if(params.length == 0) // optimization
            return string;
        return MessageFormat.format(string, params);
    }
    
    // a text as a string literal of a page's script, which a quote or an apostrophe in the text would end otherwise
    public static String getScriptString(HttpServletRequest request, String key) {
        return MainController.getScriptString(getString(request, key));
    }

    private static String getString(String key, Locale locale) {
        return LocalizeUtils.getBundle("ServerMessages", locale).getString(key);
    }
}
