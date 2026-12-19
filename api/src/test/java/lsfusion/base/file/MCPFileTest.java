package lsfusion.base.file;

import org.json.JSONObject;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

import static org.junit.Assert.*;

public class MCPFileTest {

    // The binary limit is exclusive and counts the bytes before base64 expands them.
    @Test
    public void aBinaryOfExactly64KiBNeedsALink() {
        byte[] bytes = new byte[64 * 1024 - 1];
        JSONObject small = MCPFile.render(new FileData(new RawFileData(bytes), "xlsx"), "lsfReport", () -> {
            throw new AssertionError("saved an inline file");
        });
        assertArrayEquals(bytes, Base64.getDecoder().decode(small.getString("base64")));
        JSONObject large = MCPFile.render(new FileData(new RawFileData(new byte[64 * 1024]), "xlsx"), "lsfReport", () -> "link");
        assertEquals("link", large.getString("url"));
        assertFalse(large.has("base64"));
    }

    // The text limit is inclusive. A CSV too big for the page's answer still has to reach the caller in full.
    @Test
    public void aTextReportOver10MiBIsALink() {
        int limit = 10 * 1024 * 1024;
        byte[] bytes = new byte[limit + 1];
        Arrays.fill(bytes, (byte) 'a');
        JSONObject small = MCPFile.render(new FileData(new RawFileData(Arrays.copyOf(bytes, limit)), "csv"), "lsfReport", () -> "link");
        assertEquals(limit, small.getString("text").length());
        JSONObject large = MCPFile.render(new FileData(new RawFileData(bytes), "csv"), "lsfReport", () -> "link");
        assertEquals("text/csv", large.getString("mimeType"));
        assertEquals("link", large.getString("url"));
        assertFalse(large.has("text"));
    }

    // When the remaining budget is too small, eval marks a text result but gives a link to a binary.
    // Neither spends any of what is left for the next result.
    @Test
    public void onlyInlineBytesCountAgainstTheBudget() {
        RawFileData bytes = new RawFileData("é", StandardCharsets.UTF_8);
        FileData text = new FileData(bytes, "txt");
        JSONObject omitted = new JSONObject(), linked = new JSONObject(), inline = new JSONObject();
        assertEquals(0, MCPFile.render(omitted, text, null, 1, size -> omitted.put("omittedSize", size), () -> "link"));
        assertEquals(2, omitted.getInt("omittedSize"));
        assertFalse(omitted.has("url") || omitted.has("text"));
        assertEquals(0, MCPFile.render(linked, new FileData(bytes, "bin"), null, 1, size -> fail(), () -> "link"));
        assertEquals("link", linked.getString("url"));
        assertEquals(2, MCPFile.render(inline, text, null, 2, size -> fail(), () -> "link"));
        assertEquals("é", inline.getString("text"));
    }
}
