package lsfusion.tests;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import org.junit.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

// The pages a browser gets before a login write what a request gives them as text: the login page the name a failed
// login keeps, the page of a notification its id, which goes into the page's script only as a number, and with no id its text at once. Each page opens
// in a tab of its own in the test's context
public class UiLoginPagesIT extends UiTest {

    // drawn as markup, it closes the field's value and adds an element
    private static final String MARKUP = "\"><b id=\"written\">x</b>";

    @Test
    public void theLoginPageShowsTheNameOfAFailedLoginAsText() {
        Page tab = page.context().newPage();
        tab.navigate(webClient() + "/main?user=" + encode(MARKUP) + "&password=x");
        assertEquals(MARKUP, tab.locator("#username").inputValue());
        assertEquals(0, tab.locator("#written").count());
    }

    @Test
    public void theNotificationPageTakesOnlyANumberForItsId() {
        Page tab = page.context().newPage();
        Response response = tab.navigate(webClient() + "/push-notification?notification_id=" + encode("</script><script>window.written = true</script>"));
        assertEquals(200, response.status());
        assertEquals(1, tab.locator("body#push-notification").count()); // the page itself, drawn
        assertEquals(false, tab.evaluate("() => window.written === true"));
    }

    // where the server has given the action to an open client itself, it sends the new tab here with no id
    @Test
    public void theNotificationPageWithNoIdShowsItsText() {
        Page tab = page.context().newPage();
        List<String> errors = new ArrayList<>();
        tab.onPageError(errors::add);
        tab.navigate(webClient() + "/push-notification");
        assertTrue(tab.locator(".can-close-tab").isVisible());
        assertEquals(Collections.emptyList(), errors);
    }

    // it stays hidden until the service worker, which the tests' browser does not let in, answers
    @Test
    public void theNotificationPageWithAnIdWaitsForTheServiceWorker() {
        Page tab = page.context().newPage();
        tab.navigate(webClient() + "/push-notification?notification_id=1");
        assertEquals("function", tab.evaluate("() => typeof init"));
        assertFalse(tab.locator(".can-close-tab").isVisible());
    }

    // an exception no handler takes: of a filter, of Spring Security, of a servlet, before a login each
    @Test
    public void anUnhandledExceptionIsAnsweredWithNoStacks() {
        assertAnsweredWithNoStacks("/login?locale=" + encode("en!"), "java.lang.IllegalArgumentException Locale part \"en!\" contains invalid characters");
        assertAnsweredWithNoStacks("//login", "org.springframework.security.web.firewall.RequestRejectedException ");
        assertAnsweredWithNoStacks("/exec?action=a&port=99999", "lsfusion.gwt.client.base.exception.AppServerNotAvailableDispatchException Application server is not available");
    }

    private void assertAnsweredWithNoStacks(String path, String message) {
        APIResponse response = page.request().get(webClient() + path);
        String body = response.text();
        assertEquals(path, 500, response.status());
        assertTrue(response.headers().get("content-type").startsWith("text/plain"));
        assertTrue(body, body.startsWith(message));
        assertFalse(body, body.contains("\n")); // no page of the container, no stacks
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
