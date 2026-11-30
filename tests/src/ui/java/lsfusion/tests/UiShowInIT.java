package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// SHOW ... IN a container as the browser shows it (UiShowIn.lsf): the form goes into the container the form in context
// has, and is shown as with no IN when that form has none, or has one with an HTML template, which places only the
// children its places name. The client was sent the id of the container of the form the code names, and looked for it in
// the form in context: a customized copy has containers with ids of its own, another form has none of them, and the
// client failed on the container it did not find - or, on an id the other form gives a component of its own, put the
// form there; a container with a template took the form in and never showed it
public class UiShowInIT extends UiTest {

    private static final String FOLDER = "UiShowIn.uiShowInFolder";
    private static final String GUEST = "UiShowIn.uiShowInGuest";

    @Test
    public void aFormShownInAContainerOfACustomizedFormGoesIntoTheCopysContainer() throws Exception {
        exec("UiShowIn.uiShowInCustomize", "true");
        try {
            Locator host = open(FOLDER, "UiShowIn.uiShowInHost");
            assertThat(host.locator("[lsfusion-container='PROPERTY(uiShowInExtra())']")).isVisible(); // the copy is open
            action(host, "uiShowInOpen").click();
            assertThat(host.locator("[lsfusion-container='uiShowInPane'] [lsfusion-form='" + GUEST + "']")).isVisible();
        } finally {
            exec("UiShowIn.uiShowInCustomize");
        }
    }

    @Test
    public void aFormShownInAContainerTheFormInContextHasNotIsShownAsWithNoIn() throws Exception {
        Locator other = open(FOLDER, "UiShowIn.uiShowInOther");
        action(other, "uiShowInOpen").click();
        assertThat(form(GUEST)).isVisible();
        assertThat(form(GUEST)).hasAttribute("lsfusion-form-window", "System.forms"); // a tab, as NOWAIT with no IN
    }

    // ... and with nothing predicted while the answer is awaited: the request blocks the page, as one with nothing
    // predicted does, and no placeholder is put in the container
    @Test
    public void aFormShownInAContainerWithATemplateIsShownAsWithNoIn() throws Exception {
        Locator host = open(FOLDER, "UiShowIn.uiShowInHost");
        hold("ExecuteEventAction"); // the open's
        action(host, "uiShowInOpenInTemplate").click();
        assertThat(page.locator(".dialog-busy-content")).isVisible(); // 500 ms after the click, past a placeholder's 100
        assertThat(page.locator(".loading-async-icon")).hasCount(0);
        release();
        assertThat(form(GUEST)).isVisible();
        assertThat(form(GUEST)).hasAttribute("lsfusion-form-window", "System.forms");
    }
}
