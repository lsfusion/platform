package lsfusion.base.file;

import org.json.JSONObject;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class MCPFileTest {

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
