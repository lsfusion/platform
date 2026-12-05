package lsfusion.server.physics.admin.files;

import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.mutable.MList;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Strict argument unwrappers for JSON tool calls. Replaces {@code JSONObject.optString} /
 * {@code optInt} for fields that come straight from an external client: those silently
 * stringify non-strings ({@code text:123} → {@code "123"}) and silently default non-ints
 * ({@code limit:"abc"} → 0), which surfaces as confusing downstream behaviour. The helpers
 * here fail fast with a clear {@link IllegalArgumentException} so the dispatcher's catch
 * block can surface a precise tool-error result to the caller.
 */
public final class JsonToolArgs {
    private JsonToolArgs() {}

    /**
     * Read {@code obj[key]} as a string. Returns {@code null} if the key is absent or
     * explicitly JSON-null. Throws if present-but-not-a-string.
     */
    public static String getString(JSONObject obj, String key) {
        return getStringAt(obj, key, "`" + key + "`");
    }

    /**
     * Same as {@link #getString(JSONObject, String)} but lets the caller stamp a richer
     * origin path on the error message — useful for nested file-object validation, where
     * "{@code params[2].extension must be a string}" reads better than "{@code `extension`
     * must be a string}".
     */
    public static String getStringAt(JSONObject obj, String key, String origin) {
        if (!obj.has(key)) return null;
        Object v = obj.opt(key);
        if (v == null || JSONObject.NULL.equals(v)) return null;
        if (!(v instanceof String)) {
            throw new IllegalArgumentException(origin + " must be a string, got "
                    + v.getClass().getSimpleName());
        }
        return (String) v;
    }

    /**
     * Read {@code obj[key]} as an int. Returns {@code defaultValue} if the key is absent or
     * explicitly JSON-null. Throws if present-but-not-numeric or out of int range. Strings
     * like {@code "42"} are NOT parsed — strict type only, matching JSON semantics.
     */
    public static int getInt(JSONObject obj, String key, int defaultValue) {
        if (!obj.has(key)) return defaultValue;
        Object v = obj.opt(key);
        if (v == null || JSONObject.NULL.equals(v)) return defaultValue;
        if (v instanceof Integer) return (Integer) v;
        if (v instanceof Long) {
            long l = (Long) v;
            if (l > Integer.MAX_VALUE || l < Integer.MIN_VALUE) {
                throw new IllegalArgumentException("`" + key + "` is out of int range: " + l);
            }
            return (int) l;
        }
        throw new IllegalArgumentException("`" + key + "` must be an integer, got "
                + v.getClass().getSimpleName());
    }

    /**
     * Read {@code obj[key]} as a boolean. Returns {@code defaultValue} if the key is absent or
     * explicitly JSON-null. Throws if present-but-not-a-boolean.
     */
    public static boolean getBoolean(JSONObject obj, String key, boolean defaultValue) {
        if (!obj.has(key)) return defaultValue;
        Object v = obj.opt(key);
        if (v == null || JSONObject.NULL.equals(v)) return defaultValue;
        if (!(v instanceof Boolean)) {
            throw new IllegalArgumentException("`" + key + "` must be a boolean, got "
                    + v.getClass().getSimpleName());
        }
        return (Boolean) v;
    }

    /**
     * Read {@code obj[key]} as an array of strings. Returns an empty list if the key is absent
     * or explicitly JSON-null. Throws if present-but-not-an-array, or if an element of it is
     * not a string.
     */
    public static ImList<String> getStrings(JSONObject obj, String key) {
        return getArray(obj, key, String.class, "a string", "strings");
    }

    /**
     * Read {@code obj[key]} as an array of objects. Returns an empty list if the key is absent
     * or explicitly JSON-null. Throws if present-but-not-an-array, or if an element of it is
     * not an object.
     */
    public static ImList<JSONObject> getObjects(JSONObject obj, String key) {
        return getArray(obj, key, JSONObject.class, "an object", "objects");
    }

    private static <T> ImList<T> getArray(JSONObject obj, String key, Class<T> elementClass, String element, String elements) {
        if (!obj.has(key)) return ListFact.EMPTY();
        Object v = obj.opt(key);
        if (v == null || JSONObject.NULL.equals(v)) return ListFact.EMPTY();
        if (!(v instanceof JSONArray)) {
            throw new IllegalArgumentException("`" + key + "` must be an array of " + elements + ", got "
                    + v.getClass().getSimpleName());
        }
        JSONArray array = (JSONArray) v;
        MList<T> mElements = ListFact.mList(array.length());
        for (int i = 0; i < array.length(); i++) {
            Object arrayElement = array.get(i);
            if (!elementClass.isInstance(arrayElement)) {
                throw new IllegalArgumentException("`" + key + "[" + i + "]` must be " + element + ", got "
                        + arrayElement.getClass().getSimpleName());
            }
            mElements.add(elementClass.cast(arrayElement));
        }
        return mElements.immutableList();
    }
}
