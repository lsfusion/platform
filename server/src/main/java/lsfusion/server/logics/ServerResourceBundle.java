package lsfusion.server.logics;

import lsfusion.base.LocalizeUtils;

public class ServerResourceBundle {
    public static String getString(String key) {
        return LocalizeUtils.getBundle("ServerResourceBundle").getString(key);
    }
}