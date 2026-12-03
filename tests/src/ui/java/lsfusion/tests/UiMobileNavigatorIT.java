package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// the navigator of the mobile layout, which a narrow page gets: a menu of all its elements, built as the page starts
// (UiMobileNavigator.lsf)
public class UiMobileNavigatorIT extends UiTest {

    // the menu shows neither an element SHOWIF hides nor the elements in a folder SHOWIF hides, as the page starts and as
    // the value changes - as the navigator's windows on a wide page show none of them. It showed them all, and a click
    // ran a hidden action. Bootstrap's menu opens a folder in place, under it: a folder hidden while open takes along
    // what is in it, and one shown again shows what its elements' own SHOWIF leaves
    @Test
    public void theMenuShowsNothingShowIfHides() throws Exception {
        load(false);
        assertOn(false, false);

        toggle(false);
        assertOn(false, true);
        button("uiMobileNavigatorFolderIfOn").click();
        assertThat(button("uiMobileNavigatorInFolder")).isVisible();
        assertHidden(button("uiMobileNavigatorInFolderIfOff"));

        toggle(false);
        assertOn(false, false);
        assertHidden(button("uiMobileNavigatorInFolder"));
        assertHidden(button("uiMobileNavigatorInFolderIfOff"));
    }

    // ... and the excel theme's menu, mmenu's, where an element is the li its button is in: the li draws the separator
    // under it, and a folder's arrow
    @Test
    public void theExcelMenuShowsNothingShowIfHides() throws Exception {
        try {
            exec("UiMobileNavigator.uiMobileNavigatorExcel");
            load(true);
            assertOn(true, false);

            toggle(true);
            assertOn(true, true);
            assertHidden(item(true, "uiMobileNavigatorInFolderIfOff"));

            toggle(true);
            assertOn(true, false);
        } finally {
            exec("UiMobileNavigator.uiMobileNavigatorDefaultTheme");
        }
    }

    // the page loaded anew, off, as a narrow one, with the menu open as no form is, and the module's folder opened in it:
    // Bootstrap's in place, under it, mmenu's in a panel of its own. The page starts as long as UiTest's first load,
    // which waits as long for the navigator
    private void load(boolean excel) throws Exception {
        exec("UiMobileNavigator.uiMobileNavigatorOff");
        page.setViewportSize(549, 620);
        page.reload();
        openMenu(excel).waitFor();
        button("uiMobileNavigator").click();
        assertSeen(excel, button("uiMobileNavigatorToggle"));
    }

    // an action's click runs it and closes the menu, which the button of the forms' toolbar opens again, the folder as
    // it was left
    private void toggle(boolean excel) {
        button("uiMobileNavigatorToggle").click();
        assertThat(openMenu(excel)).hasCount(0);
        page.locator("[data-bs-target='#mobileMenuOffcanvas']").click();
        assertThat(openMenu(excel)).hasCount(1);
        assertSeen(excel, button("uiMobileNavigatorToggle"));
    }

    private Locator openMenu(boolean excel) {
        return page.locator(excel ? ".mm-ocd.mm-ocd--open" : "#mobileMenuOffcanvas.show");
    }

    // the element and the folder SHOWIF switches
    private void assertOn(boolean excel, boolean on) {
        for (String element : new String[] {"uiMobileNavigatorIfOn", "uiMobileNavigatorFolderIfOn"})
            if (on)
                assertSeen(excel, button(element));
            else
                assertHidden(item(excel, element));
    }

    // in the menu, and hidden there: playwright takes an element that is not there for a hidden one
    private static void assertHidden(Locator item) {
        assertThat(item).hasCount(1);
        assertThat(item).isHidden();
    }

    // in the open menu: Bootstrap's shows what its offcanvas does not hide, mmenu's keeps the panels it does not show
    // off the screen, where playwright takes their elements for visible
    private static void assertSeen(boolean excel, Locator button) {
        if (excel)
            assertThat(button).isInViewport();
        else
            assertThat(button).isVisible();
    }

    private Locator item(boolean excel, String element) {
        return excel ? button(element).locator("..") : button(element);
    }

    private Locator button(String element) {
        return page.locator("[lsfusion-container='UiMobileNavigator." + element + "']");
    }
}
