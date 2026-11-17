package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// a navigator window a React component draws, placing the platform's buttons with <Platform> and drawing the other
// elements from their entries, and a navigator window drawn from an HTML template (src/ui/navigator:
// UiNavigatorWindow.lsf, UiNavigatorWindow.js). A window is on every page of its application, so the class runs against
// a test server of its own, on the suite's web client
public class UiNavigatorWindowIT extends UiTest {

    private static final String DATABASE = "lsfusion_test_ui_navigator_" + ProcessHandle.current().pid();
    private static Process server;
    private static int rmiPort, serverHttpPort;

    @BeforeClass
    public static void startNavigatorServer() throws Exception {
        int[] ports = TestServer.freePorts(4);
        serverHttpPort = ports[0];
        rmiPort = ports[1];
        server = startServer(DATABASE, ports, TestServer.BASE.resolve("src/ui/navigator"));
    }

    @AfterClass
    public static void stopNavigatorServer() throws Exception {
        if (server != null)
            TestServer.stop(server, DATABASE);
    }

    @Override
    protected String main() {
        return "/main?port=" + rmiPort;
    }

    @Override
    protected int httpPort() {
        return serverHttpPort;
    }

    // the window draws no button for an element SHOWIF hides, so the place <Platform> rendered for it waited on the page,
    // empty, with the room the component gave it: the element's entry says it is hidden, and the place is hidden while
    // it does - and holds the button again once SHOWIF shows the element
    @Test
    public void thePlaceOfAButtonShowIfHidesIsHidden() {
        Locator place = place("uiNavigatorWindowSometimes"), entry = entry("uiNavigatorWindowSometimes");
        assertThat(place("uiNavigatorWindowToggle").locator(buttonOf("uiNavigatorWindowToggle"))).isVisible();
        assertThat(place).hasCount(1);
        assertHiddenByItsEntry(place);
        assertThat(entry).hasText("hidden");

        toggle(); // the answer to it brings the navigator's changes, SHOWIF's among them
        assertThat(entry).hasText("shown");
        assertThat(place.locator(buttonOf("uiNavigatorWindowSometimes"))).isVisible();

        toggle();
        assertThat(entry).hasText("hidden");
        assertHiddenByItsEntry(place);
    }

    // an element the component draws itself has an entry with its caption, class and image as their expressions give
    // them, and says it is no folder. The component's button activates the element, as the platform's button does: the
    // action runs, and the navigator's changes its answer brings give the entry the caption, class and image of the run
    @Test
    public void anEntryHasWhatItsExpressionsGive() throws Exception {
        exec("UiNavigatorWindow.uiNavigatorWindowReset");
        page.reload(); // the navigator is read as the page loads
        page.locator("[lsfusion-container='System.root']").waitFor(); // a page load can take longer than an assertion waits
        Locator run = button("uiNavigatorWindowRun");
        assertThat(run).hasText("Run");
        assertThat(run).containsClass("ui-nw-fresh");
        assertThat(run).hasAttribute("data-folder", "false");
        assertThat(run.locator("i.bi-circle")).hasCount(1);

        run.click();
        assertThat(run).hasText("Ran");
        assertThat(run).containsClass("ui-nw-ran");
        assertThat(run).not().containsClass("ui-nw-fresh");
        assertThat(run.locator("i.bi-check-circle")).hasCount(1);
    }

    // a folder the component draws, its child among its children, is not selected until the component's button
    // activates it: then its entry says it is selected
    @Test
    public void aFolderIsSelectedByTheComponentsButton() {
        Locator folder = button("uiNavigatorWindowFolder");
        assertThat(folder).hasAttribute("data-folder", "true");
        assertThat(folder).hasAttribute("data-selected", "false");
        assertEquals("UiNavigatorWindow.uiNavigatorWindowInner", page.evaluate("() => uiNw.byName['UiNavigatorWindow.uiNavigatorWindowFolder'].children.join()"));
        assertThat(button("uiNavigatorWindowInner")).hasAttribute("data-folder", "false");

        folder.click();
        assertThat(folder).hasAttribute("data-selected", "true");
    }

    // a window drawn from an HTML template: its markup, the platform's button of the element it places, which runs the
    // element's action, and nothing shown of the element it gives no place
    @Test
    public void aTemplateWindowPlacesTheButtonsItNames() throws Exception {
        exec("UiNavigatorWindow.uiNavigatorWindowReset");
        Locator template = page.locator(".ui-nw-template");
        assertThat(template.locator(".ui-nw-template-head")).hasText("Templated window");
        Locator templated = template.locator(buttonOf("uiNavigatorWindowTemplated"));
        assertThat(templated).isVisible();
        // its button is built, and kept off the page's view - no place shows it
        assertThat(template.locator(buttonOf("uiNavigatorWindowUnplaced"))).hasCount(0);
        assertThat(page.locator(buttonOf("uiNavigatorWindowUnplaced"))).isHidden();

        templated.click();
        check("UiNavigatorWindow.uiNavigatorWindowCheckTemplateRuns", "1");
    }

    // what the component draws itself for an element, named by its name in the module
    private Locator button(String element) {
        return page.locator(".ui-nw-button." + element);
    }

    // hidden, and by <Platform>, which gives the place `hidden` - not by anything above it
    private static void assertHiddenByItsEntry(Locator place) {
        assertThat(place).isHidden();
        assertThat(place).hasAttribute("hidden", "");
    }

    private void toggle() {
        place("uiNavigatorWindowToggle").locator(buttonOf("uiNavigatorWindowToggle")).click();
    }

    // what the component draws for an element, named by its name in the module
    private Locator place(String element) {
        return page.locator(".ui-nw-place." + element);
    }

    private Locator entry(String element) {
        return page.locator(".ui-nw-entry." + element);
    }

    private static String buttonOf(String element) {
        return "[lsfusion-container='UiNavigatorWindow." + element + "']";
    }
}
