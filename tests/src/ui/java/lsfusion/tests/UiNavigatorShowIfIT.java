package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// a folder SHOWIF hides on a wide page (UiNavigatorShowIf.lsf), where one window draws the folder and another its
// elements
public class UiNavigatorShowIfIT extends UiTest {

    // the folder hidden takes along what is in it in the window that draws its elements - the toolbar, its folder
    // selected in the root window -, as the menu of the mobile layout shows none of them and activate refuses them:
    // the action that hid it stayed in the toolbar. And the toolbar, with nothing shown left to draw, is hidden, as one
    // with nothing to draw is: it stayed, empty
    @Test
    public void aFolderHiddenTakesAlongWhatAnotherWindowDrawsOfIt() throws Exception {
        exec("UiNavigatorShowIf.uiNsShow");
        page.reload();
        Locator folder = page.locator("[lsfusion-container='UiNavigatorShowIf.uiNs']");
        Locator toolbar = page.locator("[lsfusion-container='System.toolbar']");
        Locator hide = toolbar.locator("[lsfusion-container='UiNavigatorShowIf.uiNsHide']");
        folder.click();
        assertThat(hide).isInViewport();
        assertEquals(true, shown(toolbar));

        hide.click();
        assertThat(folder).hasCount(0);
        assertThat(hide).hasCount(0);
        assertEquals(false, shown(toolbar)); // set in the same update that took the buttons away
    }

    // the navigator is told what an action changed in it though another one waits for the form it has opened: the folder
    // stayed till that form was closed
    @Test
    public void aFolderIsHiddenWhileAnotherActionWaits() throws Exception {
        exec("UiNavigatorShowIf.uiNsShow");
        page.reload();
        Locator waited = page.locator("[lsfusion-form='UiNavigatorShowIf.uiNsWaiting']");
        page.locator("[lsfusion-container='UiNavigatorShowIf.uiNsWait']").click();
        assertThat(waited).isVisible();

        open("UiNavigatorShowIf.uiNs", page.locator("[lsfusion-container='UiNavigatorShowIf.uiNsHide']"));
        assertThat(page.locator("[lsfusion-container='UiNavigatorShowIf.uiNs']")).hasCount(0);
        assertThat(waited).isVisible();
    }
}
