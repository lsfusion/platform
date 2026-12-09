package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// COLLAPSE CONTAINER and EXPAND CONTAINER as the browser shows them (UiCollapse.lsf): the server sends the containers
// an action collapsed and expanded with the answer to the request it ran in, and the client folds and unfolds them. And
// the other way round, a popup container opened and closed: the client sends the server the popup collapsed and expanded,
// a popup in a tab that SHOWIF hides and shows too, a click into a popup as it fades in, a popup whose button is not
// shown; and a popup the server collapses and expands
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

    // a popup container in a tab that SHOWIF hides and then shows again opens, and is read, as it did before: the tab
    // took the popup's button off the page, and the popup that button opens was let go with it, so the same button, back
    // on the page, opened nothing
    @Test
    public void aPopupInATabShownAgainOpens() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        Locator tab = form.locator("[lsfusion-tab='uiCollapseTabFirst']");
        assertThat(tab).isVisible();
        action(form, "uiCollapseHideTab").click();
        assertThat(tab).hasCount(0);
        action(form, "uiCollapseShowTab").click();
        tab.click();
        openPopup(form);
        assertThat(value(page.locator("[data-tippy-root]"), "uiCollapseTabInside")).hasText("Read");
        closePopup();
        close(form);
    }

    // a click into a popup as it fades in keeps the focus where the click put it, which the popup took back to itself once
    // its fade-in was over
    @Test
    public void aClickIntoAPopupAsItFadesInKeepsTheFocus() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        openPopup(form);
        page.locator("[data-tippy-root] [lsfusion-container='PROPERTY(uiCollapseTabNote())']").click();
        page.waitForFunction("() => { const root = document.querySelector('[data-tippy-root]'); return !!root && root._tippy.state.isShown; }");
        assertThat(page.locator("[data-tippy-root] [lsfusion-container='PROPERTY(uiCollapseTabNote())']:focus-within")).hasCount(1);
        closePopup();
        close(form);
    }

    // a popup container closes once its button is not shown - here an action in it selects another tab -, as a click
    // away closes it: the server is told, and its ON COLLAPSE runs. It stayed open over the other tab, with no button
    @Test
    public void aPopupClosesOnceItsButtonIsNotShown() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        openPopup(form);
        action(page.locator("[data-tippy-root]"), "uiCollapseTabToSecond").click();
        assertThat(page.locator("[data-tippy-root]")).hasCount(0);
        assertThat(value(form, "uiCollapseTabCollapses")).hasText("1");
        close(form);
    }

    // a popup container the server collapses is closed - here an action in it collapses it: it stayed open
    @Test
    public void aPopupTheServerCollapsesCloses() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        openPopup(form);
        action(page.locator("[data-tippy-root]"), "uiCollapseTabFold").click();
        assertThat(page.locator("[data-tippy-root]")).hasCount(0);
        close(form);
    }

    // a popup container the server expands is opened, and read: it stayed closed
    @Test
    public void aPopupTheServerExpandsOpens() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        action(form, "uiCollapseTabOpen").click();
        assertThat(value(page.locator("[data-tippy-root]"), "uiCollapseTabInside")).hasText("Read");
        closePopup();
        close(form);
    }

    // ... the property in it the server activates keeping the focus, which the popup took once it was shown
    @Test
    public void aPopupTheServerExpandsLeavesThePropertyItActivatesFocused() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        action(form, "uiCollapseTabOpenAt").click();
        page.waitForFunction("() => { const root = document.querySelector('[data-tippy-root]'); return !!root && root._tippy.state.isShown; }");
        assertThat(page.locator("[data-tippy-root] [lsfusion-container='PROPERTY(uiCollapseTabNote())']:focus-within")).hasCount(1);
        closePopup();
        close(form);
    }

    // ... in a tab the same answer selects, once it is selected
    @Test
    public void aPopupTheServerExpandsInATabItSelectsOpens() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        form.locator("[lsfusion-tab='uiCollapseTabSecond']").click();
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiCollapseTabOther())']")).isVisible();
        action(form, "uiCollapseTabOpenFirst").click();
        assertThat(value(page.locator("[data-tippy-root]"), "uiCollapseTabInside")).hasText("Read");
        closePopup();
        close(form);
    }

    // ... one with no caption too, collapsible as one with a caption is: the server neither expanded it nor stopped
    // reading it. Expanded from an action in another popup, not one it is in, it closes that one, as a popup the user
    // opens does, the server told of the other's collapse
    @Test
    public void aPopupWithNoCaptionTheServerExpandsOpens() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        openPopup(form);
        action(page.locator("[data-tippy-root]"), "uiCollapseTabOpenBare").click();
        assertThat(value(page.locator("[data-tippy-root]"), "uiCollapseTabBare")).hasText("Bare");
        assertThat(page.locator("[data-tippy-root]")).hasCount(1);
        assertThat(value(form, "uiCollapseTabCollapses")).hasText("1");
        closePopup();
        close(form);
    }

    // ... but not one whose button is not shown - here in a tab not selected -, which would be shown with no button
    @Test
    public void aPopupTheServerExpandsWithItsButtonNotShownStaysClosed() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseTab");
        trackRequests();
        action(form, "uiCollapseTabOpenAway").click();
        settled();
        assertThat(page.locator("[data-tippy-root]")).hasCount(0);
        close(form);
    }

    // a COLLAPSE whose answer comes after the user expanded the container leaves it expanded, its content read: the
    // server takes the click after the action - in the order they were sent -, so it has what the click left, and the
    // action's report, older than the click, is not shown over it
    @Test
    public void aCollapseAnsweredAfterTheUserExpandedLeavesItExpanded() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseLate");
        Locator pane = pane(form), note = property(form, "uiCollapseLateNote");
        assertThat(pane).hasClass(COLLAPSED); // as the form opens

        clickedMeanwhile(form, "uiCollapseLateFold", pane); // expanded by the click
        assertThat(pane).not().hasClass(COLLAPSED);
        assertThat(note).isVisible();
        assertThat(note).containsText("read"); // ... and read by the server
    }

    // ... and an EXPAND whose answer comes after the user collapsed it leaves it collapsed
    @Test
    public void anExpandAnsweredAfterTheUserCollapsedLeavesItCollapsed() {
        Locator form = open("UiCollapse.uiCollapseFolder", "UiCollapse.uiCollapseLate");
        Locator pane = pane(form);
        answered(0, pane::click); // expanded, and answered
        assertThat(pane).not().hasClass(COLLAPSED);

        clickedMeanwhile(form, "uiCollapseLateUnfold", pane); // collapsed by the click
        assertThat(pane).hasClass(COLLAPSED);
    }

    private static final Pattern COLLAPSED = Pattern.compile("(^|\\s)collapsed(\\s|$)");

    // the user clicks the container's caption while the action's request is on its way, and the click's request reaches
    // the server once the action's answer is made: one that reached it while the action ran would take the action's
    // changes into its own answer (RemoteForm.prepareResponse), and the click drops the report before it is sent
    private void clickedMeanwhile(Locator form, String action, Locator pane) {
        trackRequests();
        hold("ExecuteEventAction", "SetUserHidden");
        action(form, action).click();
        pane.click();
        release("ExecuteEventAction");
        release();
        settled();
    }

    private static void openPopup(Locator form) {
        form.locator(".popup-panel-button").filter(new Locator.FilterOptions().setHasText("Pop")).click();
    }

    private static Locator pane(Locator form) {
        return form.locator(".collapsible").filter(new Locator.FilterOptions().setHasText("Late pane"));
    }

    private static Locator property(Locator form, String property) {
        return form.locator("[lsfusion-container='PROPERTY(" + property + "())']");
    }

    private static Locator value(Locator scope, String property) {
        String name = "[lsfusion-container='PROPERTY(" + property + "())']";
        return scope.locator(".panel-renderer-value" + name + ", " + name + " .panel-renderer-value");
    }
}
