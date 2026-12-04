package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// a child of a tabbed container that has no caption of its own (UiTabTitle.lsf) - the table of an object group put into
// the container directly, a property whose caption is not aligned - as the browser shows it: a tab with an empty title,
// as a container with no caption is. The web client took every tab's title from its child's caption, and the form
// failed to open
public class UiTabTitleIT extends UiTest {

    // the table's tab has an empty title, and shows the table's rows once it is selected
    @Test
    public void aTableInATabbedContainerIsATabWithAnEmptyTitle() {
        Locator form = open("UiTabTitle.uiTabTitleFolder", "UiTabTitle.uiTabTitleTable");
        Locator tabs = tabs(form, "uiTabTitleTablePages");
        assertThat(tabs).hasText(new String[] {"First", ""});
        Locator red = cell(form, "uiTabTitleColorName(c)", "Red");
        assertThat(red).isHidden();

        tabs.nth(1).click();
        assertThat(red).isVisible();
        close(form);
    }

    // the property's tab has an empty title, and the property's caption stays by its value
    @Test
    public void aPropertyWhoseCaptionIsNotAlignedIsATabWithAnEmptyTitle() {
        Locator form = open("UiTabTitle.uiTabTitleFolder", "UiTabTitle.uiTabTitleProperty");
        Locator tabs = tabs(form, "uiTabTitlePropertyPages");
        assertThat(tabs).hasText(new String[] {"First", ""});
        Locator caption = form.locator("[lsfusion-container='PROPERTY(uiTabTitleComment())'] .panel-property-label");
        assertThat(caption).isHidden();

        tabs.nth(1).click();
        assertThat(caption).isVisible();
        assertThat(caption).hasText("Comment");
        close(form);
    }

    // the table's tab hidden by its SHOWIF and shown again has an empty title again - a new one, the tab bar has none to
    // find the old one by -, and shows the table's rows once it is selected
    @Test
    public void aTableTabHiddenAndShownAgainHasAnEmptyTitle() {
        Locator form = open("UiTabTitle.uiTabTitleFolder", "UiTabTitle.uiTabTitleShowIf");
        Locator tabs = tabs(form, "uiTabTitleShowIfPages");
        assertThat(tabs).hasText(new String[] {"First", ""});
        Locator red = cell(form, "uiTabTitleColorName(c)", "Red");
        tabs.nth(1).click();
        assertThat(red).isVisible();

        action(form, "uiTabTitleToggle").click();
        assertThat(tabs).hasText(new String[] {"First"});
        action(form, "uiTabTitleToggle").click();
        assertThat(tabs).hasText(new String[] {"First", ""});

        tabs.nth(1).click();
        assertThat(red).isVisible();
        close(form);
    }

    private static Locator tabs(Locator form, String container) {
        return form.locator("[lsfusion-container='" + container + "'] .nav-link");
    }
}
