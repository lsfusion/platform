package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// the log window a React component draws (src/ui/log: UiLogWindow.lsf, UiLogWindow.js): the logged messages as its data
// - newest first, each with the caption of what logged it and whether it failed -, and each message's markup, which the
// platform builds, placed where the component renders <Platform name/> for it. A window is on every page of its
// application, so the class runs against a test server of its own, on the suite's web client
public class UiLogWindowIT extends UiTest {

    private static final String DATABASE = "lsfusion_test_ui_log_" + ProcessHandle.current().pid();
    private static Process server;
    private static int rmiPort;

    @BeforeClass
    public static void startLogServer() throws Exception {
        int[] ports = TestServer.freePorts(4);
        rmiPort = ports[1];
        server = startServer(DATABASE, ports, TestServer.BASE.resolve("src/ui/log"));
    }

    @AfterClass
    public static void stopLogServer() throws Exception {
        if (server != null)
            TestServer.stop(server, DATABASE);
    }

    @Override
    protected String main() {
        return "/main?port=" + rmiPort;
    }

    // the component is drawn before the first message, with none; a message only the log shows and an error, whose dialog
    // is closed, come newest first, each with its caption and whether it failed, and their markup in their places
    @Test
    public void theMessagesAreTheComponentsData() {
        page.waitForFunction("() => window.uiLog && uiLog.messages.length === 0");

        say();
        page.waitForFunction("() => uiLog.messages.length === 1");
        assertEquals("Saying false", entry(0));
        assertThat(message("ok").locator(".ui-log-caption")).hasText("Saying");
        assertThat(message("ok").locator(".ui-log-place")).containsText("said");

        button("uiLogFail").click();
        closeDialog("went wrong");
        page.waitForFunction("() => uiLog.messages.length === 2");
        assertEquals("Failing true", entry(0));
        assertEquals("Saying false", entry(1));
        assertEquals(true, page.evaluate("() => uiLog.byName[uiLog.messages[0]].time >= uiLog.byName[uiLog.messages[1]].time"));
        assertThat(message("failed").locator(".ui-log-place")).containsText("went wrong");
        assertThat(page.locator(".ui-log-message").first()).containsClass("ui-log-failed"); // newest first
    }

    // a message the component stops placing stays logged, its markup kept - in the document, out of the log - and the
    // very same markup is placed again
    @Test
    public void aMessageNotPlacedIsKeptAndPlacedAgain() {
        page.waitForFunction("() => window.uiLog");
        say();
        say();
        page.waitForFunction("() => uiLog.messages.length === 2");
        assertThat(page.locator(".ui-log-place")).hasCount(2);
        page.waitForFunction("() => (window.uiLogOlder = document.querySelectorAll('.ui-log-place')[1].firstElementChild) != null");

        switchPlaced(); // the newest alone
        assertThat(page.locator(".ui-log-place")).hasCount(1);
        assertEquals(2, page.evaluate("() => uiLog.messages.length"));
        assertEquals(true, page.evaluate("() => uiLogOlder.isConnected && !uiLogOlder.closest('.ui-log')"));

        switchPlaced(); // every message again
        assertThat(page.locator(".ui-log-place")).hasCount(2);
        page.waitForFunction("() => document.querySelectorAll('.ui-log-place')[1].firstElementChild === uiLogOlder");
        assertThat(page.locator(".ui-log-place").nth(1)).containsText("said");
    }

    // the component's own button; the log window, not pinned, is hidden again a moment after a message shows it, so the
    // click is dispatched rather than made with the mouse
    private void switchPlaced() {
        page.locator(".ui-log-switch").dispatchEvent("click");
    }

    private void say() {
        button("uiLogSay").click();
    }

    private Locator button(String element) {
        return page.locator("[lsfusion-container='UiLogWindow." + element + "']");
    }

    private Locator message(String kind) {
        return page.locator(".ui-log-message.ui-log-" + kind);
    }

    // a message's caption and whether it failed, by its place in data.messages
    private String entry(int index) {
        return (String) page.evaluate("i => { const m = uiLog.byName[uiLog.messages[i]]; return document.querySelectorAll('.ui-log-caption')[i].textContent + ' ' + m.failed; }", index);
    }
}
