package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// the letter quoted in a reply (Email.writeMessage, UiMailReply.lsf) is shown in the web client in a frame of its HTML
// file served in an origin of its own: its script does not run in the web client's page and its document is not
// reachable from the page
public class UiMailReplyIT extends UiTest {

    @Test
    public void quotedLetterIsShownInAFrameOfItsOwnOrigin() {
        Map<String, Integer> responses = new ConcurrentHashMap<>();
        page.onResponse(response -> responses.put(response.url(), response.status()));
        // listen in capture phase before opening the form so a fast load from localhost is not missed
        page.evaluate("() => document.addEventListener('load', event => {"
                + " if (event.target && event.target.tagName === 'IFRAME' && event.target.src.includes('/file/'))"
                + " event.target.setAttribute('data-loaded', '1');"
                + " }, true)");

        open("UiMailReply.uiMailReply",
                page.locator("[lsfusion-container='System.toolbar'] [lsfusion-container='UiMailReply.uiMailReplyOpen']"));

        Locator form = form("Email.writeMessage");
        assertThat(form).isVisible();

        Locator iframe = form.locator("iframe");
        assertThat(iframe).isVisible();
        assertThat(iframe).hasAttribute("src", Pattern.compile("/file/"));
        assertThat(iframe).hasAttribute("data-loaded", "1");

        String url = (String) iframe.evaluate("frame => frame.src");
        assertEquals(url, Integer.valueOf(200), responses.get(url));

        // wait past the frame's load so an image's error event has time to fire
        page.waitForTimeout(1500);
        assertEquals("the quoted letter's script ran in the page", "undefined",
                page.evaluate("() => typeof window.lsfQuotedScript"));
        assertEquals("the frame's document is reachable from the page", true,
                iframe.evaluate("frame => frame.contentDocument === null"));

        close(form);
    }
}
