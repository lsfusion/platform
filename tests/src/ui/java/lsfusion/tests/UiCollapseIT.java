package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// COLLAPSE CONTAINER and EXPAND CONTAINER as the browser shows them (UiCollapse.lsf): the server sends the containers
// an action collapsed and expanded with the answer to the request it ran in, and the client folds and unfolds them. And
// the other way round, a popup container opened and closed: the client sends the server the popup collapsed and expanded
public class UiCollapseIT extends UiTest {

    // in a form a code customizes - a copy of the form, with containers of its own - a COLLAPSE of the form's container
    // collapses the copy's: the client was sent the container of the form the code customizes, which the copy has not
    @Test
    public void aCollapseInACustomizedFormCollapsesTheContainer() throws Exception {
        exec("UiCollapse.uiCollapseCustomize", "true");
        try {
            Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapse");
            assertThat(property(form, "uiCollapseExtra")).isVisible(); // the copy is open
            assertThat(property(form, "uiCollapseNote")).isVisible();
            action(form, "uiCollapseFold").click();
            assertThat(property(form, "uiCollapseNote")).isHidden();
        } finally {
            exec("UiCollapse.uiCollapseCustomize");
        }
    }

    // in another form - the form's action on a button there - a COLLAPSE of the form's container does nothing: the client
    // was sent the container of the form the action names, which the other form has not, and failed on it
    @Test
    public void aCollapseInAnotherFormDoesNothing() throws Exception {
        Locator other = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseOther");
        assertThat(property(other, "uiCollapseNote")).isVisible();
        answered(0, () -> action(other, "uiCollapseFold").click());
        assertThat(property(other, "uiCollapseNote")).isVisible();
    }

    // a popup container collapsed by its design is read once it is opened: the client sends the server the popup's
    // opening, not its parent's, and the server, which had collapsed the popup as the form opened, reads what it holds
    @Test
    public void anOpenedPopupIsRead() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapsePopup");
        openPopup(form);
        assertThat(value(page.locator("[data-tippy-root]"), "uiCollapseInside")).hasText("Read");
        closePopup();
        close(form);
    }

    // a popup's closing collapses the popup, not the container it is in: what that container shows besides keeps being
    // read
    @Test
    public void aClosedPopupLeavesItsContainerRead() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapsePopup");
        openPopup(form);
        closePopup();
        action(form, "uiCollapseChange").click();
        assertThat(value(form, "uiCollapseBeside")).hasText("Changed");
        close(form);
    }

    private static void openPopup(Locator form) {
        form.locator(".popup-panel-button").filter(new Locator.FilterOptions().setHasText("Pop")).click();
    }

    private static Locator property(Locator form, String property) {
        return form.locator("[lsfusion-container='PROPERTY(" + property + "())']");
    }

    private static Locator value(Locator scope, String property) {
        String name = "[lsfusion-container='PROPERTY(" + property + "())']";
        return scope.locator(".panel-renderer-value" + name + ", " + name + " .panel-renderer-value");
    }
}
