package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Route;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// data.formRefresh.loading (#1669): where a React view draws the form's Refresh button, the button's entry says the
// form waits for the server, from the moment its asynchronous request has waited 20 ms until the answer comes - and
// only that view is drawn again as it changes (UiReactLoading.lsf, UiReactLoading.js)
public class UiReactLoadingIT extends UiTest {

    // the form's own exec is an asynchronous request: held back, the board's entry says loading and the board draws its
    // indicator; answered, it says so no more. The view beside it, drawing no Refresh button, is not drawn again
    @Test
    public void theRefreshButtonsEntrySaysTheFormWaits() throws Exception {
        Locator form = open("UiReactLoading.uiReactLoading", "UiReactLoading.uiRlRefresh");
        View board = view("window.uiRl", "");
        board.waitFor(IDLE);
        page.waitForFunction("() => window.uiRlOtherDraws > 0");
        Object otherDraws = page.evaluate("() => window.uiRlOtherDraws");

        // the exec's request alone is held, whatever else the page sends
        List<Route> held = new ArrayList<>();
        page.route("**/main/dispatch", route -> {
            String body = route.request().postData();
            if (body != null && body.contains("uiRlRun"))
                held.add(route);
            else
                route.resume();
        });
        board.call("controller.form.exec('uiRlRun')");
        page.waitForCondition(() -> !held.isEmpty());
        board.waitFor("data.formRefresh.loading === true");
        assertThat(page.locator(".ui-rl-spinner")).isVisible();

        page.unroute("**/main/dispatch");
        held.forEach(Route::resume);
        board.waitFor("data.uiRlRuns.value == 1");
        board.waitFor(IDLE);
        assertThat(page.locator(".ui-rl-spinner")).hasCount(0);
        assertEquals("the view drawing no Refresh button drawn again", otherDraws, page.evaluate("() => window.uiRlOtherDraws"));
        close(form);
    }

    // while the form does not wait the entry has no `loading` at all, not false
    private static final String IDLE = "!Object.prototype.hasOwnProperty.call(data.formRefresh, 'loading')";
}
