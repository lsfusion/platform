package lsfusion.tests;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.BoundingBox;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// the layout of the navigator's windows: their sizes, which the client keeps in the browser's local storage when the page
// is left, and Service's reset of the layout (UiWindowsLayout.lsf)
public class UiWindowsLayoutIT extends UiTest {

    // UiFormsTabsIT's control: the standard tabs hide an inactive tab's close button with the user's setting on - of a
    // form a React view draws too -, by the class the window is given. The setting is the suite's user's, so it is
    // turned off again whatever happens
    @Test
    public void theStandardTabsHideAnInactiveTabsCloseButton() {
        trackRequests();
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED);
            page.waitForResponse(response -> carries(response.request().postData(), "ExecuteNavigatorAction"),
                    () -> open("UiWindowsLayout.uiWindowsLayoutTabs", "UiWindowsLayout.uiWindowsLayoutHideInactiveClose")).finished();
            settled();
            Locator react = open("UiWindowsLayout.uiWindowsLayoutTabs", "UiWindowsLayout.uiWindowsLayoutReact");
            assertThat(react.locator(".ui-windows-layout-react")).isVisible();
            assertThat(open("UiWindowsLayout.uiWindowsLayout", "UiWindowsLayout.uiWindowsLayoutReset")).isVisible();
            settled();

            Locator inactive = page.locator(".tab-bar .nav-item")
                    .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^React layout tab$")));
            assertThat(inactive).not().containsClass("active");
            assertThat(inactive.locator(".tab-close-button")).hasCSS("display", "none");
            assertThat(page.locator(".dont-show-close-button")).hasCount(1);
        } finally {
            try {
                page.waitForResponse(response -> carries(response.request().postData(), "ExecuteNavigatorAction"),
                        () -> open("UiWindowsLayout.uiWindowsLayoutTabs", "UiWindowsLayout.uiWindowsLayoutShowInactiveClose")).finished();
                settled();
            } finally {
                pinMode(mode);
            }
        }
    }

    // an unpinned toolbar is laid out by the standard layout's popup rules
    @Test
    public void anUnpinnedToolbarKeepsItsPopupClass() {
        assertThat(page.locator("[lsfusion-container='System.toolbar']")).containsClass("navbar-popup-over-selected-hover");
    }

    // with the navigator unpinned (the server's default pins the bar) System.root shows its captions only on hover; it is
    // alone with the class in the horizontal strip, so BaseImage leaves it on the window's own view rather than lifting it
    // to the FlexPanel of logo, root and system
    @Test
    public void anUnpinnedRootKeepsItsTextOnHoverClass() {
        String mode = pinMode();
        try {
            pinMode(UNPINNED);
            assertThat(page.locator("[lsfusion-container='System.root']")).containsClass("navbar-text-on-hover");
        } finally {
            pinMode(mode);
        }
    }

    // UiNavigatorButtonsIT's control: System.root drawn by the standard toolbar shows the captions of an unpinned
    // navigator only on hover while a form is open
    @Test
    public void anUnpinnedRootShowsItsCaptionsOnlyOnHover() {
        String mode = pinMode();
        try {
            pinMode(UNPINNED);
            Locator root = page.locator("[lsfusion-container='System.root']");
            assertThat(open("UiWindowsLayout.uiWindowsLayout", "UiWindowsLayout.uiWindowsLayoutReset")).isVisible();
            navigatorSettled(root);
            Locator button = root.locator("[lsfusion-container='UiWindowsLayout.uiWindowsLayout']");
            assertEquals(true, button.evaluate("button => !!button.closest('.navbar-text-on-hover')"));
            caption(button, false);

            root.hover();
            caption(button, true);
        } finally {
            pinMode(mode);
        }
    }

    // UiNavigatorButtonsIT's control: the standard toolbar indents its tree by depth - Administration's sections are
    // drawn there, their items a level deeper
    @Test
    public void theToolbarIndentsTheLevelsOfItsTree() {
        trackRequests();
        page.locator("[lsfusion-container='System.system'] [lsfusion-container='System.administration']").click();
        settled();
        Locator toolbar = page.locator("[lsfusion-container='System.toolbar']");
        Locator application = toolbar.locator("[lsfusion-container='System.application']");
        assertThat(application).containsClass("nav-link-horz-0");
        assertThat(application).hasCSS("margin-left", "0px");
        Locator options = toolbar.locator("[lsfusion-container='System.options']");
        assertThat(options).containsClass("nav-link-horz-1");
        assertThat(options).hasCSS("margin-left", "16px");
    }

    // the sizes are stored when the page is left in a browser that does not fire unload: Chrome stops firing it for a
    // growing share of its users and, from version 158, for all of them, so a panel collapsed by its splitter came back
    // at its default size on every login (#1945). The Permissions-Policy header turns unload off in the Chrome of any version
    @Test
    public void theSizesAreStoredWhenThePageIsLeftWithoutUnload() {
        page.route("**/main", route -> {
            APIResponse response = route.fetch();
            Map<String, String> headers = new HashMap<>(response.headers());
            headers.put("permissions-policy", "unload=()");
            route.fulfill(new Route.FulfillOptions().setResponse(response).setHeaders(headers));
        });
        page.reload(); // the document the rule opened was served without the header
        page.locator("[lsfusion-container='System.root']").waitFor();
        assertEquals(false, page.evaluate("() => document.featurePolicy.allowsFeature('unload')"));
        page.evaluate("() => localStorage.clear()"); // what leaving the document without the header stored

        page.reload();
        page.locator("[lsfusion-container='System.root']").waitFor();
        assertEquals(true, page.evaluate("() => Object.keys(localStorage).some(key => key.endsWith('_System.log'))"));
    }

    // the log window's pin button pins the window and unpins it - the web client runs the button's action by its name,
    // through the navigator's controller, and the answer gives the window its class. The pin is kept for the design
    // environment, so it is pressed back whatever happens. The button is clicked by its event: an unpinned log window
    // shows it on hover only. An event does not wait, as a click does, for the glass of a request in flight - the
    // client's start sends one as the page comes up -, and the client drops what comes under it
    @Test
    public void theLogsPinButtonPinsTheLogWindow() {
        Locator log = page.locator(".navbar:has(.nav-log-pin)");
        Locator pin = log.locator(".nav-log-pin");
        assertThat(log).containsClass(LOG_UNPINNED); // the server's default
        try {
            idle();
            pin.dispatchEvent("click");
            assertThat(log).not().containsClass(LOG_UNPINNED);
        } finally {
            if (!log.getAttribute("class").contains(LOG_UNPINNED)) {
                idle();
                pin.dispatchEvent("click");
            }
        }
        assertThat(log).containsClass(LOG_UNPINNED);
    }
    private static final String LOG_UNPINNED = "navbar-always-hide-unpinned";

    // the reset run by an element of the navigator - not by a form's button, which runs it as well - puts back the declared
    // size of a window the user dragged: here System.toolbar's width, the navigator pinned entirely, which makes the toolbar
    // a window beside the forms. The pin mode is kept for the design environment, so it is switched back whatever happens
    @Test
    public void aResetFromTheNavigatorPutsBackTheDeclaredSize() {
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED);
            page.locator("[lsfusion-container='UiWindowsLayout.uiWindowsLayoutActions']").click();
            Locator toolbar = page.locator("[lsfusion-container='System.toolbar']");
            Locator reset = toolbar.locator("[lsfusion-container='UiWindowsLayout.uiWindowsLayoutResetFromNavigator']");
            assertThat(reset).isVisible();
            int declared = width(toolbar);

            // the toolbar's border to the forms, below its items
            BoundingBox box = toolbar.boundingBox();
            double x = box.x + box.width - 2, y = box.y + box.height - 20;
            page.mouse().move(x, y);
            page.mouse().down();
            page.mouse().move(x + 120, y, new Mouse.MoveOptions().setSteps(6));
            page.mouse().up();
            int dragged = width(toolbar);
            assertTrue("the toolbar dragged from " + declared + " px to " + dragged, dragged > declared + 60);

            page.waitForResponse(response -> carries(response.request().postData(), "ExecuteNavigatorAction"), reset::click).finished();
            assertThat(toolbar).hasJSProperty("offsetWidth", declared);
        } finally {
            pinMode(mode);
        }
    }

    // a form's button maximizes the forms, as the navigator does as the client starts: the page draws System.forms alone
    @Test
    public void aFormsButtonMaximizesTheForms() {
        Locator navigator = page.locator("[lsfusion-container='System.root']");
        Locator form = open("UiWindowsLayout.uiWindowsLayoutActions", "UiWindowsLayout.uiWindowsLayoutMaximize");
        assertThat(navigator).isVisible();

        action(form, "maximizeForm").click();
        assertThat(navigator).isHidden();
        assertThat(form).isVisible();
    }

    // the reset puts back the visibility the windows are declared with, and the navigator's rule over it, as the desktop
    // client does: a navigator window with nothing to draw stays hidden - here System.toolbar, while the section
    // selected has its item drawn by System.system -, not shown empty until the navigator's next update
    @Test
    public void aResetLeavesAWindowWithNothingToDrawHidden() {
        Locator toolbar = page.locator("[lsfusion-container='System.toolbar']");
        assertEquals(true, shown(toolbar));
        Locator form = open("UiWindowsLayout.uiWindowsLayout", "UiWindowsLayout.uiWindowsLayoutReset");
        assertEquals(false, shown(toolbar));

        // the reset comes with the answer to the button's request, and is done once that answer is applied
        page.waitForResponse(response -> carries(response.request().postData(), "ExecuteEventAction"),
                () -> action(form, "resetWindowsLayout").click()).finished();
        page.evaluate("() => new Promise(resolve => requestAnimationFrame(resolve))");
        assertEquals(false, shown(toolbar));
    }

    // whether the layout shows a window: it hides one with display none - an unpinned toolbar, slid out of the viewport,
    // is still shown
    private static boolean shown(Locator window) {
        return !"none".equals(window.evaluate("element => element.style.display"));
    }

    private static int width(Locator element) {
        return ((Number) element.evaluate("element => element.offsetWidth")).intValue();
    }
}
