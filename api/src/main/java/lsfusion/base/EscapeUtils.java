package lsfusion.base;

import java.util.regex.Pattern;

public class EscapeUtils {

    public static String toHtml(String plainString) {
        return plainString == null ? "" : containsHtmlTag(plainString) ? plainString : escapeLineBreakHTML(plainString);
    }

    public static String escapeHTML(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    public static String escapeLineBreakHTML(String value) {
        return value.replaceAll("(\r\n|\n\r|\r|\n)", "<br/>");
    }

    public static boolean containsHtmlTag(String value) {
        return Pattern.compile("<(\"[^\"]*\"|'[^']*'|[^'\">])*>").matcher(value).find();
    }
}
