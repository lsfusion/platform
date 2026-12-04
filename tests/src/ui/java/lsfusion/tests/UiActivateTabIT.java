package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// a tab that is not a container - a property or the table of an object group put into a tabbed container directly - as
// the browser shows it when the server makes it active (UiActivateTab.lsf): by ACTIVATE TAB, and by `activated` in the
// design. The clients took the tab the server sent for a container, found none by its id, and failed the request on it
public class UiActivateTabIT extends UiTest {

    // the form opens on its first tab, and ACTIVATE TAB of the property shows the property's tab
    @Test
    public void anActivateTabOfAPropertySelectsItsTab() {
        Locator form = open("UiActivateTab.uiActivateTabFolder", "UiActivateTab.uiActivateTab");
        assertThat(property(form, "uiActTabNote")).isVisible();
        assertThat(property(form, "uiActTabComment")).isHidden();

        action(form, "uiActTabShowComment").click();
        assertThat(property(form, "uiActTabComment")).isVisible();
        assertThat(property(form, "uiActTabNote")).isHidden();
    }

    // ... and ACTIVATE TAB of the table shows the table's, its rows read
    @Test
    public void anActivateTabOfATableSelectsItsTab() {
        Locator form = open("UiActivateTab.uiActivateTabFolder", "UiActivateTab.uiActivateTab");
        Locator red = cell(form, "uiActTabColorName(c)", "Red");
        assertThat(property(form, "uiActTabNote")).isVisible();
        assertThat(red).isHidden();

        action(form, "uiActTabShowTable").click();
        assertThat(red).isVisible();
        assertThat(property(form, "uiActTabNote")).isHidden();
    }

    // a property `activated` in the design is the tab shown as the form opens
    @Test
    public void aPropertyActivatedInTheDesignIsTheTabShownAsTheFormOpens() {
        Locator form = open("UiActivateTab.uiActivateTabFolder", "UiActivateTab.uiActivatedTab");
        assertThat(property(form, "uiActTabComment")).isVisible();
        assertThat(property(form, "uiActTabNote")).isHidden();
    }

    private static Locator property(Locator form, String property) {
        return form.locator("[lsfusion-container='PROPERTY(" + property + "())']");
    }
}
