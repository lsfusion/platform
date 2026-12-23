package lsfusion.interop.session;

import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

// the name of a file in its Content-Disposition : filename* is percent-encoded (RFC 8187), where a plus is a plus, not a
// space, as it is in a URL's query
public class ContentDispositionTest {

    private static String header(String name, String extension) {
        return ExternalUtils.getContentDisposition(name, extension, StandardCharsets.UTF_8);
    }

    @Test
    public void aSpaceIsPercentEncoded() {
        Assert.assertEquals("inline; filename=\"price list\"; filename*=UTF-8''price%20list.xlsx", header("price list", "xlsx"));
        Assert.assertEquals("inline; filename=\"a+b\"; filename*=UTF-8''a%2Bb.txt", header("a+b", "txt"));
    }

    // ... and is read back as it was written, by the platform too
    @Test
    public void aNameIsReadBackAsWritten() throws Exception {
        for (String name : new String[] {"price list", "a+b", "100% off; new", "\u041f\u0440\u0430\u0439\u0441 \u043b\u0438\u0441\u0442 + 2026"})
            Assert.assertEquals(name + ".xlsx", ExternalUtils.getContentDispositionFileName(header(name, "xlsx")).second);
    }
}
