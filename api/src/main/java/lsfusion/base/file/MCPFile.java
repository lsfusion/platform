package lsfusion.base.file;

import lsfusion.base.BaseUtils;
import lsfusion.base.MIMETypeUtils;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

// A FILE AS THE TOOLS ANSWER IT - a result of lsfusion_eval, the export of the page's lsfusion_client -: its type, name,
// MIME type and size, and its content, a text as `text`, a small binary as `base64`, else a link (`url`) the caller
// makes, the content named as a file parameter names it (FileClass), so that an answer's file can be the next call's
public final class MCPFile {
    private MCPFile() {}

    public static final int MAX_INLINE_FILE_BYTES = 10 * 1024 * 1024;
    public static final int MAX_INLINE_BINARY_BYTES = 64 * 1024;

    // ... a file that is the whole answer: a text too big to be in it is a link too
    public static JSONObject render(FileData file, String fileName, Supplier<String> url) {
        JSONObject item = new JSONObject();
        render(item, file, fileName, MAX_INLINE_FILE_BYTES, null, url);
        return item;
    }

    // ... and one of an eval's results, which share the call's budget: a text that does not fit is omitted (omitText), as
    // the eval marks it. Returns the number of bytes charged to the inline budget. A link costs nothing, its bytes
    // going to disk.
    public static int render(JSONObject item, FileData file, String fileName, int inlineRemaining,
                             IntConsumer omitText, Supplier<String> url) {
        byte[] bytes = file.getRawFile().getBytes();
        String extension = file.getExtension();
        String extKey = extension.toLowerCase(Locale.ROOT);
        String mimeType = MIMETypeUtils.isFileExtensionMIMEType(extKey) ? MIMETypeUtils.MIMETypeForFileExtension(extKey) : "application/octet-stream";
        boolean text = FileContentUtils.isLikelyText(extension, bytes, 0, bytes.length);
        // Even txt has no catalog entry: text/plain is what a plain string goes over HTTP as.
        if (text && mimeType.equals("application/octet-stream"))
            mimeType = "text/plain";

        item.put("type", "file");
        if (fileName != null)
            item.put("fileName", BaseUtils.addExtension(fileName, extension));
        item.put("extension", extension);
        item.put("mimeType", mimeType);
        item.put("size", bytes.length);
        if (bytes.length <= inlineRemaining && (text ? bytes.length <= MAX_INLINE_FILE_BYTES : bytes.length < MAX_INLINE_BINARY_BYTES)) {
            if (text)
                item.put("text", new String(bytes, StandardCharsets.UTF_8));
            else
                item.put("base64", Base64.getEncoder().encodeToString(bytes));
            return bytes.length;
        }
        if (text && omitText != null)
            omitText.accept(bytes.length);
        else
            item.put("url", url.get());
        return 0;
    }
}
