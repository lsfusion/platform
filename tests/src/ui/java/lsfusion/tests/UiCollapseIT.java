package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// COLLAPSE CONTAINER and EXPAND CONTAINER as the browser shows them (UiCollapse.lsf): the server sends the containers
// an action collapsed and expanded with the answer to the request it ran in, and the client folds and unfolds them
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

    private static Locator property(Locator form, String property) {
        return form.locator("[lsfusion-container='PROPERTY(" + property + "())']");
    }
}
