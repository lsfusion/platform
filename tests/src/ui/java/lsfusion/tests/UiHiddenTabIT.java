package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.List;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// ACTIVATE TAB of a tab the browser does not show (UiHiddenTab.lsf): the panel stays on the tab it shows, and the server,
// which reads the data of its active tab only, is told that tab, with no TAB event - the user chose nothing. The client
// took the server's tab for the active one and sent nothing, so the tab shown kept the data it had, and selecting it,
// selected already, sent nothing either
public class UiHiddenTabIT extends UiTest {

    // a tab SHOWIF hides: the count the action changes on the first tab is shown, the first tab sent once, and its TAB
    // event, which the form counts, does not occur
    @Test
    public void anActivateTabOfATabShowIfHidesLeavesTheTabShownRead() {
        anActivateTabOfATabNotShownLeavesTheTabShownRead("uiHiddenTabToSecond", "uiHiddenTabSecond");
    }

    // ... and a tab with nothing shown in it, its only property hidden by SHOWIF
    @Test
    public void anActivateTabOfATabWithNothingShownLeavesTheTabShownRead() {
        anActivateTabOfATabNotShownLeavesTheTabShownRead("uiHiddenTabToThird", "uiHiddenTabThird");
    }

    private void anActivateTabOfATabNotShownLeavesTheTabShownRead(String action, String tab) {
        trackRequests(); // before the open: the first tab, which the form opens on and sends, is waited for
        Locator form = open("UiHiddenTab.uiHiddenTabFolder", "UiHiddenTab.uiHiddenTab");
        Locator count = form.locator("[lsfusion-container='PROPERTY(uiHiddenTabCount())'] input"), events = events(form);
        assertThat(count).isVisible();
        assertThat(form.locator("[lsfusion-tab='" + tab + "']")).hasCount(0);
        assertThat(events).hasText("1"); // the first tab, which the form opens on and sends
        settled();

        List<String> sent = requests("SetTabActive");
        action(form, action).click();
        assertThat(count).hasValue("1"); // in the answer to the first tab sent, as an event of it would be
        assertThat(events).hasText("1");
        assertEquals(1, sent.size());
    }

    // a tab the request that selects it shows is selected once it is shown, with nothing sent
    @Test
    public void anActivateTabOfATabShownInTheSameRequestSelectsIt() {
        trackRequests();
        Locator form = open("UiHiddenTab.uiHiddenTabFolder", "UiHiddenTab.uiHiddenTab");
        Locator note = form.locator("[lsfusion-container='PROPERTY(uiHiddenTabNote())']");
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiHiddenTabCount())']")).isVisible();
        settled();

        List<String> sent = requests("SetTabActive");
        action(form, "uiHiddenTabShowSecond").click();
        assertThat(note).isVisible();
        settled();
        assertEquals(0, sent.size());
    }

    // a request that hides a tab shown and selects it leaves the panel on the tab it showed, which the server is told:
    // the tab was selected before the layout, and, the layout taking it away, the panel went to its first tab
    @Test
    public void anActivateTabOfATabTheSameRequestHidesLeavesTheTabShownRead() {
        trackRequests();
        Locator form = open("UiHiddenTab.uiHiddenTabFolder", "UiHiddenTab.uiHiddenTab");
        Locator first = tab(form, "uiHiddenTabFirst"), second = tab(form, "uiHiddenTabSecond"), fourth = tab(form, "uiHiddenTabFourth");
        assertThat(first).isVisible();
        settled();
        action(form, "uiHiddenTabShowSecond").click();
        assertActive(second, first);
        fourth.click();
        assertActive(fourth, first);
        settled();

        List<String> sent = requests("SetTabActive");
        action(form, "uiHiddenTabHideSecond").click();
        assertThat(second).hasCount(0);
        settled();
        assertActive(fourth, first);
        assertEquals(1, sent.size());
    }

    // an ON TAB of the tab shown that selects a tab not shown: its TAB event occurs once, for the click - the tab shown,
    // sent in place of the tab not shown, fired the event again, which selected the tab not shown again, and so on; now
    // it is sent with no TAB event
    @Test
    public void anOnTabSelectingATabNotShownDoesNotLoop() {
        trackRequests();
        Locator form = open("UiHiddenTab.uiHiddenTabFolder", "UiHiddenTab.uiHiddenTab");
        Locator first = tab(form, "uiHiddenTabFirst"), fourth = tab(form, "uiHiddenTabFourth"), events = events(form);
        assertThat(events).hasText("1"); // the first tab, which the form opens on and sends
        settled();
        action(form, "uiHiddenTabRedirectOn").click();
        fourth.click();
        assertActive(fourth, first);
        settled();

        List<String> sent = requests("SetTabActive");
        first.click();
        assertActive(first, fourth);
        assertThat(events).hasText("2");
        fourth.click(); // a click after it: the client drops the answers of a loop's requests made before it
        assertActive(fourth, first);
        settled();
        assertThat(events).hasText("2");
        assertEquals(3, sent.size()); // the first tab for the click, again in place of the second, and the fourth
    }

    private static Locator tab(Locator form, String container) {
        return form.locator("[lsfusion-tab='" + container + "']");
    }

    // the tab shown, and one not
    private static void assertActive(Locator shown, Locator hidden) {
        assertThat(shown).hasClass(Pattern.compile("\\bactive\\b"));
        assertThat(hidden).not().hasClass(Pattern.compile("\\bactive\\b"));
    }

    // the TAB events of the first tab, which the form counts outside the tabs
    private static Locator events(Locator form) {
        String name = "[lsfusion-container='PROPERTY(uiHiddenTabEvents())']";
        return form.locator(".panel-renderer-value" + name + ", " + name + " .panel-renderer-value");
    }
}
