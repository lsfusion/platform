package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.KeyboardModifier;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// the FORMS windows of an application (UiFormsWindow.lsf): what a window that draws one form at a time does with the
// form it displaces - closes it, asks about its changes, keeps it -, docked-modal pairs in it, the address ACTIVATE
// FORM and CLOSE FORM name a form by, an open that activates the form it finds, a value a React view supplies, a window
// HIDE WINDOW hides, and a window a React component draws. The forms are opened from the buttons of a launcher in
// System.forms, or from the navigator
public class UiFormsWindowIT extends UiTest {

    private static final String FOLDER = "UiFormsWindow.uiFormsWindow";
    private static final String FIRST = "UiFormsWindow.uiFormsWindowFirst", SECOND = "UiFormsWindow.uiFormsWindowSecond",
            ITEMS = "UiFormsWindow.uiFormsWindowItems", GUEST = "UiFormsWindow.uiFormsWindowGuest",
            HOST = "UiFormsWindow.uiFormsWindowHost", PICKER = "UiFormsWindow.uiFormsWindowPicker",
            SHUT = "UiFormsWindow.uiFormsWindowShut", PICK_SHUT = "UiFormsWindow.uiFormsWindowPickShut";

    // a window of one form closes the form it displaces at once - on the server too -, which is what it does with no
    // CLOSE said, and shows nothing of its own around the form it draws: no tab strip (#1842)
    @Test
    public void aWindowOfOneFormClosesTheFormItDisplaces() throws Exception {
        seed();
        Locator launcher = launcher(), one = window("one");
        action(launcher, "uiFormsWindowFirstIntoOne").click();
        assertThat(in(one, "uiFormsWindowFirst")).isVisible();
        action(launcher, "uiFormsWindowSecondIntoOne").click();
        assertThat(in(one, "uiFormsWindowSecond")).isVisible();
        assertThat(in(one, "uiFormsWindowFirst")).hasCount(0);
        assertThat(one.locator(".nav-tabs")).hasCount(0);
        check("UiFormsWindow.uiFormsWindowCheckClosed", "1");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
    }

    // two opens into a window of one form in one action, which arrive in one response: the window draws the second
    // and closes the first
    @Test
    public void twoOpensInOneActionLeaveTheSecondDrawn() throws Exception {
        seed();
        Locator launcher = launcher(), one = window("one");
        action(launcher, "uiFormsWindowBothIntoOne").click();
        assertThat(in(one, "uiFormsWindowSecond")).isVisible();
        assertThat(in(one, "uiFormsWindowFirst")).hasCount(0);
        check("UiFormsWindow.uiFormsWindowCheckClosed", "1");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
    }

    // a displaced form with unsaved changes asks before it closes, and the one the user keeps stays in the window,
    // hidden, until ACTIVATE FORM brings it back with its changes; a later CLOSE FORM asks again
    @Test
    public void aDisplacedFormWithUnsavedChangesAsksBeforeItCloses() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), one = window("one");
        action(launcher, "uiFormsWindowItemsIntoOne").click();
        Locator form = in(one, "uiFormsWindowItems"), quantity = quantity(form, items[0]);
        change(form, quantity);

        action(launcher, "uiFormsWindowFirstIntoOne").click();
        answer("No");
        assertThat(in(one, "uiFormsWindowFirst")).isVisible();
        assertThat(form).isHidden();

        action(launcher, "uiFormsWindowActivateItems").click();
        assertThat(form).isVisible();
        assertThat(quantity).hasText("5");
        action(launcher, "uiFormsWindowCloseItems").click();
        answer("Yes");
        assertThat(form).hasCount(0);
    }

    // a form that refused to close - the user kept its unsaved changes - is asked again by the next CLOSE FORM of its
    // label (#1849)
    @Test
    public void aFormThatRefusedToCloseIsAskedAgain() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), keep = window("keep");
        action(launcher, "uiFormsWindowKeptIntoKeep").click();
        Locator form = in(keep, "uiFormsWindowItems");
        change(form, quantity(form, items[0]));

        action(launcher, "uiFormsWindowCloseKept").click();
        answer("No");
        assertThat(form).isVisible();
        action(launcher, "uiFormsWindowCloseKept").click();
        answer("Yes");
        assertThat(form).hasCount(0);
    }

    // a window that closes nothing (NOCLOSE) keeps the form it displaced, hidden, and draws it again once the form
    // that took its place is closed (#1842)
    @Test
    public void aWindowThatClosesNothingKeepsWhatItDisplaced() throws Exception {
        Locator launcher = launcher(), keep = window("keep");
        action(launcher, "uiFormsWindowFirstIntoKeep").click();
        assertThat(in(keep, "uiFormsWindowFirst")).isVisible();
        action(launcher, "uiFormsWindowSecondIntoKeep").click();
        assertThat(in(keep, "uiFormsWindowSecond")).isVisible();
        assertThat(in(keep, "uiFormsWindowFirst")).isHidden();
        action(launcher, "uiFormsWindowCloseSecond").click();
        assertThat(in(keep, "uiFormsWindowSecond")).hasCount(0);
        assertThat(in(keep, "uiFormsWindowFirst")).isVisible();
    }

    // ACTIVATE FORM run by a form's own action brings the form it names forward, as the navigator's does (#1845)
    @Test
    public void activateFormFromAFormBringsItForward() throws Exception {
        Locator launcher = launcher(), keep = window("keep");
        action(launcher, "uiFormsWindowFirstIntoKeep").click();
        action(launcher, "uiFormsWindowSecondIntoKeep").click();
        assertThat(in(keep, "uiFormsWindowFirst")).isHidden();
        action(launcher, "uiFormsWindowActivateFirst").click();
        assertThat(in(keep, "uiFormsWindowFirst")).isVisible();
        assertThat(in(keep, "uiFormsWindowSecond")).isHidden();
    }

    // two instances of one form are told apart by their labels: ACTIVATE FORM and CLOSE FORM of a label reach that
    // instance alone, and CLOSE FORM of the form's name every instance (#1844)
    @Test
    public void aFormIsAddressedByItsLabel() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), keep = window("keep");
        action(launcher, "uiFormsWindowLabelledIntoKeep").click();
        Locator forms = in(keep, "uiFormsWindowItem");
        assertThat(forms).hasCount(2);
        assertThat(text(keep, items[1])).isVisible();
        assertThat(text(keep, items[0])).isHidden();

        action(launcher, "uiFormsWindowActivateA").click();
        assertThat(text(keep, items[0])).isVisible();
        assertThat(text(keep, items[1])).isHidden();
        action(launcher, "uiFormsWindowCloseA").click();
        assertThat(forms).hasCount(1);
        assertThat(text(keep, items[1])).isVisible();
        check("UiFormsWindow.uiFormsWindowCheckItemClosed", "1,0");

        action(launcher, "uiFormsWindowAIntoKeep").click();
        assertThat(forms).hasCount(2);
        assertThat(text(keep, items[0])).isVisible();
        action(launcher, "uiFormsWindowCloseEveryItem").click();
        assertThat(forms).hasCount(0);
        check("UiFormsWindow.uiFormsWindowCheckItemClosed", "2,1");
    }

    // the label '' names the instance opened with none, beside one opened under a label, and SHOW '' = opens one with
    // none
    @Test
    public void theEmptyLabelNamesAFormOpenedWithNone() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), keep = window("keep");
        action(launcher, "uiFormsWindowAAndNoneIntoKeep").click();
        Locator forms = in(keep, "uiFormsWindowItem");
        assertThat(forms).hasCount(2);
        action(launcher, "uiFormsWindowActivateA").click();
        assertThat(text(keep, items[0])).isVisible();

        action(launcher, "uiFormsWindowActivateNone").click();
        assertThat(text(keep, items[1])).isVisible();
        assertThat(text(keep, items[0])).isHidden();
        action(launcher, "uiFormsWindowCloseNone").click();
        assertThat(forms).hasCount(1);
        assertThat(text(keep, items[0])).isVisible();
        check("UiFormsWindow.uiFormsWindowCheckItemClosed", "0,1");

        action(launcher, "uiFormsWindowEmptyIntoKeep").click();
        assertThat(forms).hasCount(2);
        assertThat(keep.locator("[lsfusion-form-label]")).hasCount(1); // 'a' alone carries a label
        action(launcher, "uiFormsWindowCloseNone").click();
        assertThat(forms).hasCount(1);
        check("UiFormsWindow.uiFormsWindowCheckItemClosed", "0,2");
    }

    // a docked-modal child opened into the window its opener is in keeps the opener, though the window closes a form
    // it displaces at once, and the window draws the opener again once the child is closed
    @Test
    public void aDockedModalChildKeepsItsOpener() throws Exception {
        Locator launcher = launcher(), one = window("one");
        action(launcher, "uiFormsWindowFirstIntoOne").click();
        Locator first = in(one, "uiFormsWindowFirst");
        action(first, "uiFormsWindowChildIntoOne").click();
        Locator child = in(one, "uiFormsWindowThird");
        assertThat(child).isVisible();
        assertThat(first).isHidden();
        close(child);
        assertThat(first).isVisible();
    }

    // a docked-modal child aimed at a window from a form in another window takes nobody's place there: the window
    // keeps the form it draws, and draws it again once the child is closed
    @Test
    public void aDockedModalChildFromAnotherWindowTakesNobodysPlace() throws Exception {
        Locator launcher = launcher(), one = window("one");
        action(launcher, "uiFormsWindowFirstIntoOne").click();
        Locator first = in(one, "uiFormsWindowFirst");
        assertThat(first).isVisible();
        action(launcher, "uiFormsWindowSecondIntoOneWait").click();
        Locator child = in(one, "uiFormsWindowSecond");
        assertThat(child).isVisible();
        assertThat(first).isHidden();
        close(child);
        assertThat(first).isVisible();
    }

    // the opener of a docked-modal child closed by CLOSE FORM while the child is open: once the child is closed too,
    // the window draws the form it still holds rather than nothing
    @Test
    public void anOpenerClosedUnderItsChildLeavesTheWindowDrawing() throws Exception {
        Locator launcher = launcher(), keep = window("keep");
        action(launcher, "uiFormsWindowSecondIntoKeep").click();
        action(launcher, "uiFormsWindowFirstIntoKeep").click();
        Locator first = in(keep, "uiFormsWindowFirst"), second = in(keep, "uiFormsWindowSecond");
        assertThat(second).isHidden();
        action(first, "uiFormsWindowChildIntoKeep").click();
        Locator child = in(keep, "uiFormsWindowThird");
        assertThat(child).isVisible();
        action(launcher, "uiFormsWindowCloseFirst").click();
        assertThat(first).hasCount(0);
        assertThat(child).isVisible();
        close(child);
        assertThat(second).isVisible();
    }

    // an open that activates the form it finds (SHOW ... ACTIVATE), run by a form's button: the second run brings the
    // form already there forward, and the server still runs the action - the statement and the aspect after the open,
    // and the handler of the button's own change after the action - without building the form again; so it does in a
    // session of its own (NEWSESSION), and the activation stands where the branch with the open is not taken on the
    // server (#1843)
    @Test
    public void anOpenThatActivatesTheFormItFindsStillRunsItsAction() throws Exception {
        seed();
        Locator launcher = launcher(), keep = window("keep");
        Locator first = in(keep, "uiFormsWindowFirst"), second = in(keep, "uiFormsWindowSecond");
        pressCompleted(launcher, "uiFormsWindowFirstOnce");
        marks("after", "aspect after", "property after");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        assertThat(first).isVisible();

        action(launcher, "uiFormsWindowSecondIntoKeep").click();
        assertThat(first).isHidden();
        pressCompleted(launcher, "uiFormsWindowFirstOnce");
        marks("after", "aspect after", "property after", "after", "aspect after", "property after");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        assertThat(first).isVisible();
        assertThat(second).isHidden();
        assertThat(first).hasCount(1);

        action(launcher, "uiFormsWindowActivateSecond").click();
        assertThat(first).isHidden();
        pressCompleted(launcher, "uiFormsWindowFirstOnceInSession");
        marks("after", "aspect after", "property after", "after", "aspect after", "property after", "in a session");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        assertThat(first).isVisible();
        assertThat(second).isHidden();

        action(launcher, "uiFormsWindowActivateSecond").click();
        assertThat(first).isHidden();
        pressCompleted(launcher, "uiFormsWindowFirstOnceIf");
        marks("after", "aspect after", "property after", "after", "aspect after", "property after", "in a session",
                "not taken");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        assertThat(first).isVisible();
        assertThat(second).isHidden();
    }

    // an open that activates the form it finds builds one where the form already there has another label, or is in
    // another window - and reuses the one it built the next time
    @Test
    public void anOpenThatActivatesReusesOnlyTheFormOfItsLabelAndWindow() throws Exception {
        seed();
        Locator launcher = launcher(), keep = window("keep"), one = window("one");
        action(launcher, "uiFormsWindowFirstIntoKeep").click();
        assertThat(in(keep, "uiFormsWindowFirst")).isVisible();
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");

        action(launcher, "uiFormsWindowFirstOnceLabelled").click();
        marks("labelled");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "2");
        action(launcher, "uiFormsWindowFirstOnceLabelled").click();
        marks("labelled", "labelled");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "2");
        assertThat(in(keep, "uiFormsWindowFirst")).hasCount(2);

        action(launcher, "uiFormsWindowFirstOnceIntoOne").click();
        marks("labelled", "labelled", "into one");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "3");
        assertThat(in(one, "uiFormsWindowFirst")).isVisible();
        action(launcher, "uiFormsWindowFirstOnceIntoOne").click();
        marks("labelled", "labelled", "into one", "into one");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "3");
        assertThat(in(one, "uiFormsWindowFirst")).hasCount(1);
        assertThat(in(keep, "uiFormsWindowFirst")).hasCount(2);
    }

    // the navigator's actions wait for no other: while one waits for the form it has opened, the form another one opens
    // comes at once - it came only once the first one was closed
    @Test
    public void theNavigatorOpensAFormWhileItsActionWaitsForAnother() throws Exception {
        seed();
        Locator waited = in(window("one"), "uiFormsWindowSecond");
        open(FOLDER, "UiFormsWindow.uiFormsWindowSecondIntoOneWait");
        assertThat(waited).isVisible();
        openCompleted("uiFormsWindowFirstOnce");
        marks("after", "aspect after");
        assertThat(in(window("keep"), "uiFormsWindowFirst")).isVisible();
        assertThat(waited).isVisible();
    }

    // the same open run by the navigator, with nothing open in System.forms - with Ctrl held as well, which changes
    // nothing for an open that always activates (ACTIVATE without USER) (#1843)
    @Test
    public void anOpenFromTheNavigatorActivatesTheFormItFinds() throws Exception {
        seed();
        Locator keep = window("keep"), first = in(keep, "uiFormsWindowFirst"), second = in(keep, "uiFormsWindowSecond");
        openCompleted("uiFormsWindowFirstOnce");
        marks("after", "aspect after");
        assertThat(first).isVisible();
        open(FOLDER, "UiFormsWindow.uiFormsWindowSecondIntoKeep");
        assertThat(first).isHidden();
        openCompleted("uiFormsWindowFirstOnce");
        marks("after", "aspect after", "after", "aspect after");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        assertThat(first).isVisible();
        assertThat(second).isHidden();

        open(FOLDER, "UiFormsWindow.uiFormsWindowActivateSecond");
        assertThat(first).isHidden();
        completed("UiFormsWindow.uiFormsWindowFirstOnce", () -> openWithCtrl("UiFormsWindow.uiFormsWindowFirstOnce"));
        marks("after", "aspect after", "after", "aspect after", "after", "aspect after");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        assertThat(first).isVisible();
        assertThat(second).isHidden();
        assertThat(first).hasCount(1);
    }

    // two opens that reuse the form already there in one action: the first takes the activation the request carries,
    // the second builds a form, which the client finds a duplicate of - and closes, so that the server's form does not
    // stay open unseen (#1848)
    @Test
    public void aDuplicateTheClientDoesNotShowIsClosed() throws Exception {
        seed();
        Locator launcher = launcher(), keep = window("keep"), first = in(keep, "uiFormsWindowFirst");
        action(launcher, "uiFormsWindowFirstIntoKeep").click();
        assertThat(first).isVisible();
        action(launcher, "uiFormsWindowFirstTwice").click();
        check("UiFormsWindow.uiFormsWindowCheckClosed", "1");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "2");
        assertThat(first).hasCount(1);
        assertThat(first).isVisible();
    }

    // a value a React view supplies and an action it runs by name are not activated by the client before the server
    // answers: the open of the form already there builds a form, which the client closes when it arrives
    @Test
    public void aViewsValueAndCallBuildAFormTheClientCloses() throws Exception {
        seed();
        Locator first = in(window("keep"), "uiFormsWindowFirst");
        open(FOLDER, "UiFormsWindow.uiFormsWindowFirstOnce");
        marks("after", "aspect after");
        assertThat(first).isVisible();
        Locator form = open(FOLDER, "UiFormsWindow.uiFormsWindowPush");
        form.locator(".ui-forms-window-push-by-name").click();
        marks("after", "aspect after", "after", "aspect after");
        check("UiFormsWindow.uiFormsWindowCheckClosed", "1");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "2");
        form.locator(".ui-forms-window-push-opener").click();
        check("UiFormsWindow.uiFormsWindowCheckClosed", "2");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "3");
        assertThat(first).hasCount(1);
        close(form);
    }

    // an action that closes its own form and then opens, with ACTIVATE, a form the window already holds: the window
    // draws the form it holds, once - the place of the form closed goes to no second one -, and the form the server
    // built for the open, unseen, is closed (#1848)
    @Test
    public void anOpenThatActivatesAfterItsFormClosesLeavesOneForm() throws Exception {
        seed();
        Locator first = form(FIRST), push = form("UiFormsWindow.uiFormsWindowPush");
        open(FOLDER, "UiFormsWindow.uiFormsWindowFirstAndPushIntoForms");
        assertThat(push).isVisible();
        assertThat(first).isHidden();
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        push.locator(".ui-forms-window-push-close-and-show").click();
        check("UiFormsWindow.uiFormsWindowCheckClosed", "1");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "2");
        assertThat(push).hasCount(0);
        assertThat(first).hasCount(1);
        assertThat(first).isVisible();
    }

    // a form whose close event opens a floating form, opened once more by an action a React view runs by name: the
    // client answers the open with the form the window holds and closes the duplicate the server built, unseen, and
    // that close's event runs as any other - the floating form it opens is shown, once, and the mark after it is left,
    // with no error -, the push the unseen close carries taken for the confirmation of no open (#1841, #1848)
    @Test
    public void theCloseEventOfADuplicateClosedUnseenRuns() throws Exception {
        seed();
        Locator source = form("UiFormsWindow.uiFormsWindowCloseSource"), push = form("UiFormsWindow.uiFormsWindowPush");
        Locator target = form("UiFormsWindow.uiFormsWindowCloseTarget");
        open(FOLDER, "UiFormsWindow.uiFormsWindowCloseSourceAndPushIntoForms");
        assertThat(push).isVisible();
        assertThat(source).isHidden();
        push.locator(".ui-forms-window-push-close-source").click();
        marks("query close");
        assertThat(target).hasCount(1);
        assertThat(target).isVisible();
        assertThat(source).hasCount(1);
        assertThat(source).isVisible();
        assertThat(page.locator(".modal-dialog:not(:has([lsfusion-form]))")).hasCount(0);
        close(target);
        close(source);
        close(push);
    }

    // a floating form opened without waiting for it is shown, with no backdrop: the page around it stays in use - the
    // launcher under it opens a form as before
    @Test
    public void aFloatingFormNotWaitedForIsShown() throws Exception {
        seed();
        Locator launcher = launcher(), one = window("one"), target = form("UiFormsWindow.uiFormsWindowCloseTarget");
        action(launcher, "uiFormsWindowCloseTargetFloating").click();
        assertThat(target).isVisible();
        action(launcher, "uiFormsWindowFirstIntoOne").click();
        assertThat(in(one, "uiFormsWindowFirst")).isVisible();
        assertThat(target).isVisible();
        close(target);
    }

    // ... and in the excel theme, whose window styles are its own: the page around the window takes the mouse, and so
    // does the window - its close button closes it. The window took no click, and neither did the page around it (#2095)
    @Test
    public void aFloatingFormNotWaitedForTakesTheMouseInExcel() throws Exception {
        seed();
        inExcel(() -> {
            Locator launcher = launcher(), one = window("one"), target = form("UiFormsWindow.uiFormsWindowCloseTarget");
            action(launcher, "uiFormsWindowCloseTargetFloating").click();
            assertThat(target).isVisible();
            action(launcher, "uiFormsWindowFirstIntoOne").click();
            assertThat(in(one, "uiFormsWindowFirst")).isVisible();
            assertThat(target).isVisible();
            close(target);
        });
    }

    // two floating forms not waited for, opened one after the other from the same form, the launcher under them: the
    // later one comes on top of the earlier one, the keyboard in it. A window the server waits for keeps under it the
    // windows its opener's later requests open - those requests run only once it is closed -; one not waited for holds
    // no request back, yet it kept the later one under it as well
    @Test
    public void aFloatingFormOpenedLaterFromTheSameFormComesOnTop() throws Exception {
        Locator launcher = launcher(), third = form("UiFormsWindow.uiFormsWindowThird"), second = form(SECOND);
        action(launcher, "uiFormsWindowThirdFloating").click();
        assertThat(third).isVisible();
        action(launcher, "uiFormsWindowSecondFloating").click();
        assertThat(second).isVisible();
        onTop(second);
        assertThat(second.locator(":focus")).hasCount(1);
        close(second);
        close(third);
    }

    // three floating forms not waited for, each opened from the one under it, closed out of the order they were opened
    // in - the middle one first, by the upper one's CLOSE FORM: the upper one keeps the keyboard while it is open, then
    // hands it to the lower one, past the middle one, and the lower one to the launcher they were opened from, whose
    // key runs
    @Test
    public void floatingFormsClosedOutOfOrderGiveTheKeyboardBack() throws Exception {
        seed();
        Locator launcher = launcher(), lower = form("UiFormsWindow.uiFormsWindowLower"),
                middle = form("UiFormsWindow.uiFormsWindowMiddle"), upper = form("UiFormsWindow.uiFormsWindowUpper");
        action(launcher, "uiFormsWindowLowerFloating").click();
        assertThat(lower).isVisible();
        action(lower, "uiFormsWindowMiddleFloating").click();
        assertThat(middle).isVisible();
        action(middle, "uiFormsWindowUpperFloating").click();
        assertThat(upper).isVisible();

        action(upper, "uiFormsWindowCloseMiddle").click();
        assertThat(middle).hasCount(0);
        assertThat(upper.locator(":focus")).hasCount(1);

        close(upper);
        assertThat(lower.locator(":focus")).hasCount(1);
        close(lower);
        assertThat(launcher.locator(":focus")).hasCount(1);
        press("F6");
        marks("launcher key");
    }

    // a floating form not waited for whose opener - the launcher - is closed under it: once the floating form is closed
    // too, the keyboard goes to the form System.forms shows then, the launcher being gone
    @Test
    public void aFloatingFormWhoseOpenerClosedGivesTheKeyboardToTheFormShown() throws Exception {
        Locator launcher = launcher(), lower = form("UiFormsWindow.uiFormsWindowLower"), second = form(SECOND);
        action(launcher, "uiFormsWindowSecondIntoForms").click();
        assertThat(second).isVisible();
        page.locator(".tab-bar .nav-item").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^Launcher$"))).click();
        assertThat(launcher).isVisible();
        action(launcher, "uiFormsWindowLowerFloating").click();
        assertThat(lower).isVisible();

        action(lower, "uiFormsWindowCloseLauncher").click();
        assertThat(launcher).hasCount(0);
        assertThat(second).isVisible();
        close(lower);
        assertThat(second.locator(":focus")).hasCount(1);
    }

    // a form shown in a tab of a container of the launcher is drawn there, and CLOSE FORM takes it out. The client made
    // the form's component with no alignment, and the container's layout failed on it - the form was never drawn
    @Test
    public void aFormInAContainerIsDrawnThere() throws Exception {
        Locator launcher = launcher(), guest = form(GUEST);
        action(launcher, "uiFormsWindowGuestIntoLauncher").click();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();

        action(launcher, "uiFormsWindowCloseGuest").click();
        assertThat(guest).hasCount(0);
    }

    // a form shown in a container of the launcher, closed by CLOSE FORM from a floating form - the current form then:
    // it leaves the launcher's container. It was taken out of the current form's layout, where it is not, and stayed
    @Test
    public void aFormInAContainerClosedFromAnotherFormLeavesItsContainer() throws Exception {
        Locator launcher = launcher(), guest = form(GUEST), closer = form("UiFormsWindow.uiFormsWindowGuestCloser");
        action(launcher, "uiFormsWindowGuestIntoLauncher").click();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();
        action(launcher, "uiFormsWindowGuestCloserFloating").click();
        assertThat(closer).isVisible();

        action(closer, "uiFormsWindowCloseGuest").click();
        assertThat(guest).hasCount(0);
        assertThat(closer).isVisible();
    }

    // a form shown in a container that is a tab of an outer tabbed container, then closed: the container, empty, is
    // hidden, and its tab with it. The layout was not updated once the form was taken out, and the tab stayed, empty
    @Test
    public void aContainerAFormInItLeftIsHidden() throws Exception {
        Locator launcher = launcher(), guest = form(GUEST), boxTab = launcher.locator("[lsfusion-tab='guestBox']");
        assertThat(boxTab).hasCount(0);
        action(launcher, "uiFormsWindowGuestIntoBox").click();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).hasCount(1);
        assertThat(boxTab).isVisible();

        action(launcher, "uiFormsWindowCloseGuest").click();
        assertThat(guest).hasCount(0);
        assertThat(boxTab).hasCount(0);
    }

    // a form shown in a tab of a tabbed container whose active tab is the first, then closed: the last tab, which the
    // container shows then, is the server's active tab too, and its data come. It was shown with nothing sent, and the
    // server, still with the first tab active, did not read it
    @Test
    public void theTabShownOnceAFormInATabbedContainerLeftIsActiveOnTheServer() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), guest = form(GUEST), secondName = secondName(launcher);
        assertThat(secondName).isHidden();
        action(launcher, "uiFormsWindowGuestIntoTabs").click();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();

        action(launcher, "uiFormsWindowCloseGuest").click();
        assertThat(guest).hasCount(0);
        assertThat(secondName).isVisible();
        assertThat(secondName.locator(".panel-renderer-value")).hasText("Name: " + items[1]);
    }

    // ... and when SHOWIF has hidden the server's active tab meanwhile: the last tab is the only one sent. The layout,
    // updated before it was selected, selected the first tab shown, and sent it - the server made active a tab the user
    // never saw
    @Test
    public void onlyTheTabShownOnceAFormInATabbedContainerLeftIsSent() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), guest = form(GUEST);
        action(launcher, "uiFormsWindowGuestIntoTabs").click();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();
        action(launcher, "uiFormsWindowHideTabA").click();
        assertThat(launcher.locator("[lsfusion-tab='guestTabA']")).hasCount(0);

        List<String> sent = requests("SetTabActive");
        action(launcher, "uiFormsWindowCloseGuest").click();
        assertThat(guest).hasCount(0);
        assertThat(secondName(launcher).locator(".panel-renderer-value")).hasText("Name: " + items[1]);
        assertEquals(1, sent.size());
    }

    // ... and when the form's answer comes after its placeholder - the tab the client shows for an open it predicts, 100 ms
    // after the click, which the form then arrives in -: nothing is sent as the form arrives, which takes the keyboard,
    // and the close sends the last tab. The placeholder was never taken for the form's window, so the client took it out
    // as the form came, which sent the last tab while the form was shown, and the close then sent nothing
    @Test
    public void onlyTheTabShownOnceAFormInATabbedContainerLeftIsSentWhenTheFormCameLate() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), guest = form(GUEST);
        trackRequests(); // before the open: a focus the arrival sends is waited for
        hold();
        action(launcher, "uiFormsWindowGuestIntoTabs").click();
        assertThat(launcher.locator(".loading-async-icon")).isVisible();
        List<String> arrived = requests("SetTabActive"), gained = requests("GainedFocus");
        release();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();
        page.waitForCondition(() -> !gained.isEmpty());
        settled();
        assertEquals(1, gained.size());
        action(launcher, "uiFormsWindowHideTabA").click();
        assertThat(launcher.locator("[lsfusion-tab='guestTabA']")).hasCount(0);
        assertEquals(0, arrived.size());

        List<String> sent = requests("SetTabActive");
        action(launcher, "uiFormsWindowCloseGuest").click();
        assertThat(guest).hasCount(0);
        assertThat(secondName(launcher).locator(".panel-renderer-value")).hasText("Name: " + items[1]);
        assertEquals(1, sent.size());
    }

    // ... and when another tab was chosen while the answer was awaited: the form is left in its tab, not shown, and takes
    // no keyboard - as a FORMS window leaves a form in a tab not selected. Built anew as it came, it chose its tab
    @Test
    public void aFormInATabbedContainerThatCameLateIsLeftInItsTab() throws Exception {
        Locator launcher = launcher(), guest = launcher.locator("[lsfusion-form='" + GUEST + "']"),
                note = launcher.locator("[lsfusion-container='PROPERTY(uiFormsWindowTabNote())']");
        trackRequests(); // before the open: a focus the arrival sends is waited for
        hold();
        action(launcher, "uiFormsWindowGuestIntoTabs").click();
        assertThat(launcher.locator(".loading-async-icon")).isVisible();
        launcher.locator("[lsfusion-tab='guestTabB']").click();
        assertThat(note).isVisible();

        List<String> gained = requests("GainedFocus");
        release();
        assertThat(guest).hasCount(1);
        settled();
        assertThat(guest).isHidden();
        assertThat(note).isVisible();
        assertEquals(0, gained.size());
    }

    // ... and when a form of another window was chosen meanwhile: the form, shown, takes the keyboard from none, as a form
    // any window brings after its placeholder takes none from a form chosen in the meantime. It took the keyboard
    // whatever form was chosen
    @Test
    public void aFormInAContainerThatCameLateLeavesTheKeyboardToAFormChosenMeanwhile() throws Exception {
        Locator launcher = launcher(), second = in(window("one"), "uiFormsWindowSecond");
        action(launcher, "uiFormsWindowSecondIntoOne").click();
        assertThat(second).isVisible();

        trackRequests(); // before the open: a focus the arrival sends is waited for
        hold("ExecuteEventAction"); // the open's - the one action run while it is held
        action(launcher, "uiFormsWindowGuestIntoTabs").click();
        assertThat(launcher.locator(".loading-async-icon")).isVisible();
        List<String> chosen = requests("GainedFocus");
        second.locator("[lsfusion-container='PROPERTY(uiFormsWindowText())']").click();
        page.waitForCondition(() -> !chosen.isEmpty());

        List<String> gained = requests("GainedFocus");
        release();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();
        settled();
        assertThat(second.locator(":focus")).hasCount(1);
        assertEquals(0, gained.size());
    }

    // a form shown in a container that recreates itself - closes and opens again as it was opened, in one answer -: the
    // form that comes takes the place the closed one leaves, laid out as it was, as a form in a FORMS window takes its
    // tab. The client compared the two opens' types by identity, built the form a container of its own in the form just
    // closed, which has no such container, and failed
    @Test
    public void aFormInAContainerRecreatedTakesItsPlace() throws Exception {
        Locator launcher = launcher(), guest = launcher.locator("[lsfusion-form='" + GUEST + "']"),
                fresh = launcher.locator("[lsfusion-form='" + GUEST + "']:not([ui-test-closed])");
        String text = "[lsfusion-container='PROPERTY(uiFormsWindowText())']";
        action(launcher, "uiFormsWindowGuestIntoLauncher").click();
        assertThat(guest).isVisible();
        guest.evaluate("form => form.setAttribute('ui-test-closed', '')");
        String closed = box(guest.locator(text));

        action(guest, "uiFormsWindowGuestRecreate").click();
        assertThat(fresh).isVisible();
        assertThat(guest).hasCount(1);
        settled();
        assertEquals(closed, box(fresh.locator(text)));
    }

    // a form shown in a container that closes itself and, in one answer, shows itself naming the launcher's container
    // again: IN looks it up in the design of the form in context, the closing guest, which has none, so the form is
    // shown as with no IN, a tab (sacrificed: a form keeps no link to the form whose container it is shown in)
    @Test
    public void aFormInAContainerShownThereAgainByItselfOpensAsWithNoIn() throws Exception {
        Locator launcher = launcher(), guest = launcher.locator("[lsfusion-form='" + GUEST + "']");
        action(launcher, "uiFormsWindowGuestIntoLauncher").click();
        assertThat(guest).isVisible();

        action(guest, "uiFormsWindowGuestAgain").click();
        assertThat(guest).hasCount(0);
        assertThat(form(GUEST)).hasAttribute("lsfusion-form-window", "System.forms");
    }

    // a form shown in a container of a form whose close, asked before, is answered while the client's placeholder for
    // it is up - 100 ms after the click -: the placeholder goes with the form it is in, and the form that comes is not
    // shown. The client asked every form in a container of the closed one to close, the placeholder's too, which has
    // none yet, and failed
    @Test
    public void aFormInAContainerOfAFormClosedBeforeItCameIsNotShown() throws Exception {
        Locator launcher = launcher();
        hold();
        action(launcher, "uiFormsWindowCloseAfterMark").click();
        assertThat(launcher).isVisible();
        action(launcher, "uiFormsWindowGuestIntoLauncher").click();
        assertThat(launcher.locator(".loading-async-icon")).isVisible();
        release();
        assertThat(launcher).hasCount(0);
        settled();
        assertThat(form(GUEST)).hasCount(0);
    }

    // a form opened from the navigator that shows another one in a container of its own as it is built, in its ON INIT:
    // the other form is drawn there. Its open came to the client before the form's own, and was looked for a container
    // in the navigator, which has no form, and failed
    @Test
    public void aFormShownInAContainerOfAFormBeingOpenedFromTheNavigatorIsDrawnThere() throws Exception {
        Locator host = open(FOLDER, HOST);
        assertThat(host.locator("[lsfusion-container='hostPane'] [lsfusion-form='" + GUEST + "']")).isVisible();
    }

    // ... and opened from a button of another form: the other form is drawn in the form being opened, not in the form the
    // button is in. Its open came first, and was looked for a container in the launcher
    @Test
    public void aFormShownInAContainerOfAFormBeingOpenedFromAFormIsDrawnThere() throws Exception {
        Locator launcher = launcher(), host = form(HOST);
        action(launcher, "uiFormsWindowHostIntoForms").click();
        assertThat(host.locator("[lsfusion-container='hostPane'] [lsfusion-form='" + GUEST + "']")).isVisible();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).hasCount(0);
    }

    // ... and as a floating window the button waits for, whose open is the last of the answer
    @Test
    public void aFormShownInAContainerOfAFormBeingOpenedAsAWindowIsDrawnThere() throws Exception {
        Locator launcher = launcher(), host = page.locator(".modal-form [lsfusion-form='" + HOST + "']");
        action(launcher, "uiFormsWindowHostFloating").click();
        assertThat(host.locator("[lsfusion-container='hostPane'] [lsfusion-form='" + GUEST + "']")).isVisible();
    }

    // ... and shown there by an event of the form's first reading - its ON CHANGE of the item that reading makes current
    // -, which runs in the request opening the form too, the navigator's: the other form is drawn there. Its open came
    // first, and was looked for a container in the navigator, which has no form, and failed
    @Test
    public void aFormShownInAContainerOfAFormByAnEventOfItsFirstReadingIsDrawnThere() throws Exception {
        seed();
        Locator picker = open(FOLDER, PICKER);
        assertThat(picker.locator("[lsfusion-container='pickerPane'] [lsfusion-form='" + GUEST + "']")).isVisible();
    }

    // a form that closes itself as it is built, in its ON INIT, opened from a button of another form: it goes, and the
    // form the button is in stays - on the server too, its next button answered. The close came to the client before the
    // form, in the answer to the launcher, which took it for its own and closed
    @Test
    public void aFormClosingItselfAsItIsOpenedFromAFormLeavesThatForm() throws Exception {
        Locator launcher = launcher();
        pressCompleted(launcher, "uiFormsWindowShutIntoForms");
        assertThat(form(SHUT)).hasCount(0);
        assertThat(launcher).isVisible();
        action(launcher, "uiFormsWindowGuestIntoLauncher").click();
        assertThat(launcher.locator("[lsfusion-form='" + GUEST + "']")).isVisible();
    }

    // ... and from the navigator: it is not shown. The navigator dropped its close, and the form came, open
    @Test
    public void aFormClosingItselfAsItIsOpenedFromTheNavigatorIsNotShown() throws Exception {
        openCompleted("uiFormsWindowShut");
        assertThat(form(SHUT)).hasCount(0);
    }

    // ... and into the window of one form, from a button of the form that window holds: that form stays. A form that came
    // and then went would have displaced it, and the window closes the form it displaces
    @Test
    public void aFormClosingItselfAsItIsOpenedIntoAWindowOfOneFormLeavesTheFormThere() throws Exception {
        Locator launcher = launcher(), first = in(window("one"), "uiFormsWindowFirst");
        action(launcher, "uiFormsWindowFirstIntoOne").click();
        assertThat(first).isVisible();
        pressCompleted(first, "uiFormsWindowShutIntoOne");
        assertThat(form(SHUT)).hasCount(0);
        assertThat(first).isVisible();
    }

    // a form that closes itself in an event of its first reading - its ON CHANGE of the item that reading makes current
    // -, opened from the navigator: sent as it is read in the request opening it, the form goes with its own first
    // request. The navigator dropped its close, which came ahead of the form, and the form came, open on the client
    // though closed on the server
    @Test
    public void aFormClosingItselfByAnEventOfItsFirstReadingGoes() throws Exception {
        seed();
        openCompleted("uiFormsWindowPickShut");
        assertThat(form(PICK_SHUT)).hasCount(0);
    }

    // a floating form not waited for whose answer comes after the client's placeholder - the window the client shows
    // for an open it predicts, 100 ms after the click, which the form then arrives in -: the placeholder and the form
    // in it are a window not waited for - no backdrop, the page around it in use, a floating form the launcher under it
    // opens then coming on top of it. The placeholder was built as a window waited for, which the form kept
    @Test
    public void aFloatingFormNotWaitedForAnsweredLateLeavesThePageInUse() throws Exception {
        Locator launcher = launcher(), target = form("UiFormsWindow.uiFormsWindowCloseTarget"), second = form(SECOND);
        Locator placeholder = page.locator(".modal-form:not(:has([lsfusion-form]))");
        hold();
        action(launcher, "uiFormsWindowCloseTargetFloating").click();
        assertThat(placeholder.locator(".modal-dialog")).isVisible();
        assertThat(placeholder.locator("> .modal-backdrop")).hasCount(0);
        release();
        assertThat(target).isVisible();
        Locator window = page.locator(".modal-form").filter(new Locator.FilterOptions().setHas(target));
        assertThat(window.locator("> .modal-backdrop")).hasCount(0);
        assertThat(window).hasClass(Pattern.compile("\\bmodal-nowait\\b"));
        action(launcher, "uiFormsWindowSecondFloating").click();
        assertThat(second).isVisible();
        onTop(second);
        close(second);
        close(target);
    }

    // a floating form that comes in the placeholder of another branch of its action - the client predicts the first
    // branch when two branches open two forms, and an open waited for when they open one form both ways -: its window is
    // its own all the same, with a backdrop if the form is waited for and with none if not
    @Test
    public void aFloatingFormHasABackdropIfWaitedForWhicheverBranchWasPredicted() throws Exception {
        Locator launcher = launcher(), target = form("UiFormsWindow.uiFormsWindowCloseTarget");
        Locator placeholder = page.locator(".modal-form:not(:has([lsfusion-form]))");
        Locator window = page.locator(".modal-form").filter(new Locator.FilterOptions().setHas(target));

        // predicted: Third not waited for; opened: Close target waited for
        hold();
        action(launcher, "uiFormsWindowBranchesOfTwoForms").click();
        assertThat(placeholder.locator(".modal-dialog")).isVisible();
        assertThat(placeholder.locator("> .modal-backdrop")).hasCount(0);
        release();
        assertThat(target).isVisible();
        assertThat(window.locator("> .modal-backdrop")).hasCount(1);
        assertThat(window).not().hasClass(Pattern.compile("\\bmodal-nowait\\b"));
        close(target);

        // predicted: Close target waited for, the branches merged; opened: Close target not waited for
        hold();
        action(launcher, "uiFormsWindowBranchesOfOneForm").click();
        assertThat(placeholder.locator(".modal-dialog")).isVisible();
        assertThat(placeholder.locator("> .modal-backdrop")).hasCount(1);
        release();
        assertThat(target).isVisible();
        assertThat(window.locator("> .modal-backdrop")).hasCount(0);
        assertThat(window).hasClass(Pattern.compile("\\bmodal-nowait\\b"));
        close(target);
    }

    // a popup form answered after the client's «Loading» placeholder is drawn in its place, the keyboard in it
    @Test
    public void aPopupFormAnsweredLateIsDrawnInThePopupShownForIt() throws Exception {
        Locator launcher = launcher(), third = form("UiFormsWindow.uiFormsWindowThird");
        Locator popup = page.locator("[data-tippy-root]");
        hold();
        action(launcher, "uiFormsWindowThirdPopup").click();
        assertThat(popup.locator(".loading-async-icon")).isVisible();
        assertThat(popup.locator(".tippy-box")).isFocused(); // its fade-in over: then the popup takes the keyboard
        release();
        assertThat(popup.locator(third)).isVisible();
        assertThat(popup.locator(".loading-async-icon")).hasCount(0);
        assertThat(third.locator(":focus")).hasCount(1);
        page.evaluate("() => document.activeElement.blur()");
        assertThat(popup).hasCount(0);
        assertThat(third).hasCount(0);
    }

    // a form with two handlers of its close event, each opening the form already there with ACTIVATE: each handler
    // takes the activation the request carries and runs on - the form is not built again, both leave their mark -,
    // and the form closes. It is closed by its tab's close button: its Close button closes it with no close event
    @Test
    public void twoCloseHandlersShareOneActivation() throws Exception {
        seed();
        Locator first = in(window("keep"), "uiFormsWindowFirst");
        open(FOLDER, "UiFormsWindow.uiFormsWindowFirstOnce");
        marks("after", "aspect after");
        open(FOLDER, "UiFormsWindow.uiFormsWindowSecondIntoKeep");
        assertThat(first).isHidden();
        Locator events = open(FOLDER, "UiFormsWindow.uiFormsWindowEvents");
        page.locator(".tab-bar .nav-item").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^Events$")))
                .locator(".tab-close-button").click();
        marks("after", "aspect after", "first handler", "second handler");
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");
        events.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED));
        assertThat(first).isVisible();
    }

    // a value a React view supplies is not taken for the client's confirmation of a close: a change whose handler
    // closes the form asks about its unsaved changes as the form's Close button does, and the form stays when the user
    // keeps them (#1841)
    @Test
    public void aViewsValueIsNotTakenForTheConfirmationOfAClose() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiFormsWindow.uiFormsWindowPush");
        form.locator(".ui-forms-window-push-stored").click();
        assertThat(save(form)).isEnabled(); // the server knows of the change
        form.locator(".ui-forms-window-push-closer").click();
        answer("No");
        assertThat(form).isVisible();
        form.locator("button[lsfusion-container='PROPERTY(formClose())']").click();
        answer("Yes");
        assertThat(form).hasCount(0);
    }

    // a value a React view supplies to a property whose change handler asks for none reaches the handler, which runs
    // (#1840)
    @Test
    public void aViewsValueReachesAHandlerThatAsksForNone() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiFormsWindow.uiFormsWindowPush");
        form.locator(".ui-forms-window-push-plain").click();
        marks("plain");
        close(form);
    }

    // a value a React view supplies while the user holds Shift - typing a capital letter into a field of the view does
    // - is the value, not a GROUP change: the server has the change, and the form saves it (#1847)
    @Test
    public void aViewsValueWithShiftHeldIsNotAGroupChange() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiFormsWindow.uiFormsWindowPush");
        page.keyboard().down("Shift");
        form.locator(".ui-forms-window-push-stored").click();
        page.keyboard().up("Shift");
        assertThat(save(form)).isEnabled(); // the server has the change
        save(form).click();
        check("UiFormsWindow.uiFormsWindowCheckStored", "changed");
        close(form);
    }

    // a form opened into a window HIDE WINDOW leaves undrawn is open, and not seen, and does not take the keyboard: the
    // form the user works in keeps it
    @Test
    public void aFormOpenedIntoAHiddenWindowLeavesTheKeyboardWhereItIs() throws Exception {
        seed();
        Locator launcher = launcher(), second = form(SECOND);
        action(launcher, "uiFormsWindowSecondIntoHidden").click();
        assertThat(second).hasCount(1);
        assertThat(second).isHidden();
        launcherHasTheKeyboard();
    }

    // the form the keyboard works in closes while the form another window shows is still the client's placeholder,
    // which cannot take the keyboard: the form takes it as it arrives, not at the user's next click
    @Test
    public void aFormArrivingAfterTheKeyboardsFormClosedTakesTheKeyboard() throws Exception {
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED); // the folder stays out as the launcher comes, so a second form opens beside it
            Locator launcher = launcher(), keep = window("keep"), second = in(keep, "uiFormsWindowSecond");
            assertThat(launcher).isVisible();
            hold("ExecuteNavigatorAction");
            open(FOLDER, "UiFormsWindow.uiFormsWindowSecondIntoKeep");
            // the placeholder the client shows for the open: without it the form would take the keyboard as any form does
            assertThat(keep.locator(".loading-async-icon")).isVisible();
            assertThat(second).hasCount(0);
            action(launcher, "uiFormsWindowFirstIntoKeep").focus(); // the launcher takes the keyboard from the placeholder
            close(launcher);
            release();
            assertThat(second).isVisible();
            assertThat(second.locator(":focus")).hasCount(1);
        } finally {
            release(); // a failure before the release above would hold the pin mode's request too
            pinMode(mode);
        }
    }

    // ---------------------------------------------------------------- a window a React component draws

    // a window a React component draws closes nothing by itself, though it is declared to close a displaced form at
    // once: the component draws every form it holds
    @Test
    public void aWindowAComponentDrawsClosesNothingByItself() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        assertThat(in(board, "uiFormsWindowFirst")).isVisible();
        action(launcher, "uiFormsWindowSecondIntoBoard").click();
        assertThat(in(board, "uiFormsWindowSecond")).isVisible();
        assertThat(in(board, "uiFormsWindowFirst")).isVisible();
        board(SECOND, FIRST, SECOND);
    }

    // the component is given the forms its window holds - in the order they were opened, the last one current - and
    // places the ones it wants: a form it places nowhere stays open, and is placed again as it was left; its
    // activateForm makes a form the current one, its closeForm closes one
    @Test
    public void aComponentPlacesTheFormsItsWindowHolds() throws Exception {
        seed();
        Locator launcher = launcher(), board = window("board");
        place("current");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        board(FIRST, FIRST);
        // a form placed nowhere waits outside the window, so whether it is open is asked of the whole page
        Locator first = form(FIRST), second = form(SECOND);
        assertThat(in(board, "uiFormsWindowFirst")).isVisible();
        first.evaluate("form => form.dataset.uiFormsWindowLeft = 'first'"); // the element, to see that it comes back

        action(launcher, "uiFormsWindowSecondIntoBoard").click();
        board(SECOND, FIRST, SECOND);
        assertThat(in(board, "uiFormsWindowSecond")).isVisible();
        assertThat(first).hasCount(1);
        assertThat(first).isHidden();

        tab(board, "uiFormsWindowFirst").locator(".ui-forms-window-board-select").click();
        board(FIRST, FIRST, SECOND);
        assertThat(board.locator("[data-ui-forms-window-left='first']")).isVisible();
        assertThat(second).hasCount(1);
        assertThat(second).isHidden();
        check("UiFormsWindow.uiFormsWindowCheckBuilt", "1");

        tab(board, "uiFormsWindowFirst").locator(".ui-forms-window-board-close").click();
        board(SECOND, SECOND);
        assertThat(first).hasCount(0);
        assertThat(in(board, "uiFormsWindowSecond")).isVisible();
    }

    // a click into a form the component places, which is not the current one, makes it the current one
    @Test
    public void aClickIntoAFormTheComponentPlacesMakesItCurrent() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        action(launcher, "uiFormsWindowSecondIntoBoard").click();
        board(SECOND, FIRST, SECOND);
        in(board, "uiFormsWindowFirst").locator("[lsfusion-container='PROPERTY(uiFormsWindowText())']").click();
        board(FIRST, FIRST, SECOND);
    }

    // a form a docked-modal child is opened from is blocked in the projection, and the component's close of it is
    // refused, as the standard tab disables its close button, until the child is closed
    @Test
    public void aFormBlockedByItsChildIsNotClosed() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        Locator first = in(board, "uiFormsWindowFirst");
        action(first, "uiFormsWindowChildIntoBoard").click();
        Locator child = in(board, "uiFormsWindowThird");
        assertThat(child).isVisible();
        Locator opener = tab(board, "uiFormsWindowFirst");
        assertThat(opener).hasClass(Pattern.compile("ui-forms-window-board-blocked"));

        opener.locator(".ui-forms-window-board-close").click();
        assertThat(board.locator(".ui-forms-window-board-view")).hasAttribute("data-close-refusal",
                Pattern.compile("is blocked by a form opened from it and cannot be closed"));
        close(child);
        assertThat(first).isVisible(); // the close refused did not close it
        assertThat(opener).not().hasClass(Pattern.compile("ui-forms-window-board-blocked"));
        opener.locator(".ui-forms-window-board-close").click();
        assertThat(first).hasCount(0);
    }

    // the component's close of all the forms its window holds asks each of them to close, from the last one: the one
    // with unsaved changes asks and stays when the user keeps them, while the ones beside it close; its close of that
    // one asks too
    @Test
    public void aComponentsCloseOfAllAsksTheFormWithUnsavedChanges() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        action(launcher, "uiFormsWindowItemsIntoBoard").click();
        action(launcher, "uiFormsWindowSecondIntoBoard").click();
        board(SECOND, FIRST, ITEMS, SECOND);
        Locator form = in(board, "uiFormsWindowItems");
        change(form, quantity(form, items[0]));

        board.locator(".ui-forms-window-board-close-all").click();
        answer("No");
        board(ITEMS, ITEMS);
        check("UiFormsWindow.uiFormsWindowCheckClosed", "1");
        tab(board, "uiFormsWindowItems").locator(".ui-forms-window-board-close").click();
        answer("Yes");
        board("");
        assertThat(form).hasCount(0);
    }

    // what the component cannot place it is told in the place itself: a second place of a form says the first one
    // keeps it, and takes it over once the component takes the first one away; a place of a name no open form has
    // says so
    @Test
    public void aComponentsPlaceThatCannotWorkSaysSo() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        place("twice");
        Locator firstPlace = board.locator(".ui-forms-window-board-first"), secondPlace = board.locator(".ui-forms-window-board-second");
        assertThat(in(firstPlace, "uiFormsWindowFirst")).isVisible();
        assertThat(secondPlace.locator(".lsf-view-error")).containsText("already placed by another <Platform>");

        place("second");
        assertThat(in(secondPlace, "uiFormsWindowFirst")).isVisible();
        assertThat(secondPlace.locator(".lsf-view-error")).hasCount(0);

        place("none");
        assertThat(board.locator(".ui-forms-window-board-none .lsf-view-error")).containsText("is not an open form");
    }

    // a component's activateForm of the form its window already draws still moves the keyboard into it from a form of
    // another window
    @Test
    public void aComponentsSelectMovesTheKeyboardIntoTheFormItDraws() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        Locator first = in(board, "uiFormsWindowFirst");
        assertThat(first).isVisible();
        launcher.locator("[lsfusion-container='PROPERTY(uiFormsWindowText())']").click();
        assertThat(launcher.locator(":focus")).hasCount(1);
        tab(board, "uiFormsWindowFirst").locator(".ui-forms-window-board-select").click();
        assertThat(first.locator(":focus")).hasCount(1);
    }

    // a form the component places is given the size of its place whenever the component changes it, as it is when the
    // page is resized: the grid of Items keeps its selected row in sight as its place is made smaller
    @Test
    public void aFormIsGivenTheSizeTheComponentGivesItsPlace() throws Exception {
        String prefix = "Many " + System.nanoTime();
        exec("UiFormsWindow.uiFormsWindowSeedMany", prefix);
        Locator launcher = launcher(), items = in(window("board"), "uiFormsWindowItems");
        action(launcher, "uiFormsWindowItemsIntoBoard").click();
        Locator row = cell(items, "uiFormsWindowName(i)", prefix + " 15");
        placeHeight(items, 600);
        assertThat(row).isInViewport();
        select(row);
        gridsSettled(); // nothing on its way to the form any more, whose answer would measure it again

        placeHeight(items, 350);
        assertThat(row).isInViewport();
    }

    // the component chooses the edit mode the platform's mode button chooses, among the modes it is given, and is given
    // the mode chosen; it is given the caption of a form as the form's data changes it
    @Test
    public void aComponentChoosesTheEditModeAndFollowsACaption() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowSecondIntoBoard").click();
        Locator mode = board.locator(".ui-forms-window-board-edit-mode");
        assertThat(mode).hasText("DEFAULT");
        assertThat(board.locator(".ui-forms-window-board-mode")).hasText(new String[] {"Default Mode", "Link Mode", "Dialog Mode", "Group Change Mode"});
        String[] modes = {"LINK", "DIALOG", "GROUPCHANGE", "DEFAULT"};
        String[] captions = {"Link Mode", "Dialog Mode", "Group Change Mode", "Default Mode"};
        for (int i = 0; i < modes.length; i++) {
            board.locator(".ui-forms-window-board-mode[data-mode='" + modes[i] + "']").click();
            assertThat(mode).hasText(modes[i]);
            assertThat(page.locator("button[title='" + captions[i] + "']")).hasCount(1);
        }

        Locator caption = tab(board, "uiFormsWindowSecond").locator(".ui-forms-window-board-select");
        assertThat(caption).hasText("Second");
        edit(in(board, "uiFormsWindowSecond").locator("[lsfusion-container='PROPERTY(uiFormsWindowText())']"), "ab");
        assertThat(caption).hasText("Second ab");
    }

    // the component's full screen and the platform's key for it (ALT+F11) undo each other, either way round: in full
    // screen the page draws System.forms alone - no navigator, no other window, the board neither: hidden, its
    // component kept and given the forms all the same, with full screen off, which is System.forms' -, and once it is
    // over the board is drawn again, its component given the forms as they were and full screen off
    @Test
    public void aComponentsFullScreenAndTheKeyUndoEachOther() throws Exception {
        Locator launcher = launcher(), board = window("board");
        Locator navigator = page.locator("[lsfusion-container='System.root']");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        board(FIRST, FIRST);
        fullScreen(false);

        board.locator(".ui-forms-window-board-full-screen").click();
        assertThat(navigator).isHidden();
        assertThat(board).isHidden();
        assertThat(launcher).isVisible();
        board(FIRST, FIRST);
        fullScreen(false);
        idle();
        page.keyboard().press("Alt+F11");
        assertThat(navigator).isVisible();
        assertThat(in(board, "uiFormsWindowFirst")).isVisible();
        board(FIRST, FIRST);
        fullScreen(false);

        idle();
        page.keyboard().press("Alt+F11");
        assertThat(navigator).isHidden();
        assertThat(board).isHidden();
        page.evaluate("() => window.uiFormsWindowBoard.controller.toggleFullScreen()");
        assertThat(navigator).isVisible();
        assertThat(in(board, "uiFormsWindowFirst")).isVisible();
        board(FIRST, FIRST);
        fullScreen(false);
    }

    // the React view of a form in System.forms through the full screen, which draws System.forms alone, and back: the
    // same view all along - what it counted in its own state stays, and its effect does not run again
    @Test
    public void theFullScreenKeepsAViewInSystemForms() throws Exception {
        Locator launcher = launcher(), counter = form("UiFormsWindow.uiFormsWindowCounter").locator(".ui-forms-window-counter");
        Locator navigator = page.locator("[lsfusion-container='System.root']");
        action(launcher, "uiFormsWindowCounterIntoForms").click();
        counter.click();
        assertThat(counter).hasText("Clicked 1");
        mounts(1);

        idle();
        page.keyboard().press("Alt+F11");
        assertThat(navigator).isHidden();
        assertThat(counter).hasText("Clicked 1");
        idle();
        page.keyboard().press("Alt+F11");
        assertThat(navigator).isVisible();
        assertThat(counter).hasText("Clicked 1");
        mounts(1);
    }

    // the grid of a form in System.forms through the full screen and back: given the whole page, it asks for the rows
    // that fit there, and for the ones that fit its window again after - the full screen's layer passes the page's
    // resizes on to System.forms' view, which the hidden layout passes none
    @Test
    public void theFullScreenResizesTheFormsOfSystemForms() throws Exception {
        String[] items = seed();
        Locator launcher = launcher(), navigator = page.locator("[lsfusion-container='System.root']");
        List<String> pageSizes = requests("ChangePageSize");
        action(launcher, "uiFormsWindowItemsIntoForms").click();
        assertThat(text(form(ITEMS), items[0])).isVisible();
        page.waitForTimeout(1000); // the page size the grid asks for as it opens, sent 100 ms after it is measured

        int opened = pageSizes.size();
        idle();
        page.keyboard().press("Alt+F11");
        assertThat(navigator).isHidden();
        waitForSent(pageSizes, opened + 1);
        idle();
        page.keyboard().press("Alt+F11");
        assertThat(navigator).isVisible();
        waitForSent(pageSizes, opened + 2);
    }

    // the component of another forms window through the full screen, which does not draw that window, and back: the
    // same component all along - what it chose to place, in its own state, stays chosen
    @Test
    public void theFullScreenKeepsTheComponentOfAnotherWindow() throws Exception {
        Locator launcher = launcher(), board = window("board");
        action(launcher, "uiFormsWindowFirstIntoBoard").click();
        action(launcher, "uiFormsWindowSecondIntoBoard").click();
        board(SECOND, FIRST, SECOND);
        place("current");
        assertThat(in(board, "uiFormsWindowFirst")).isHidden();

        idle();
        page.keyboard().press("Alt+F11");
        assertThat(board).isHidden();
        idle();
        page.keyboard().press("Alt+F11");
        assertThat(in(board, "uiFormsWindowSecond")).isVisible();
        assertThat(in(board, "uiFormsWindowFirst")).isHidden();
    }

    // ---------------------------------------------------------------- helpers

    private Locator launcher() {
        return open(FOLDER, "UiFormsWindow.uiFormsWindowLauncher");
    }

    // two items under names no other attempt has - what a failed attempt saved stays in the database for its rerun -,
    // the first and the second of the forms; what the server counts and marks starts over, the stored value none
    private String[] seed() throws Exception {
        String[] items = {"First " + System.nanoTime(), "Second " + System.nanoTime()};
        exec("UiFormsWindow.uiFormsWindowSeed", items);
        return items;
    }

    // what the actions marked since the seed, in turn
    private void marks(String... marks) throws Exception {
        check("UiFormsWindow.uiFormsWindowCheckMarks", String.join(",", marks));
    }

    // one of the FORMS windows, by its class: one, keep, board
    private Locator window(String name) {
        return page.locator(".ui-forms-window-" + name);
    }

    // a form of the module inside a window or a form
    private static Locator in(Locator scope, String form) {
        return scope.locator("[lsfusion-form='UiFormsWindow." + form + "']");
    }

    // the property the launcher's last tab shows: the second item's name
    private static Locator secondName(Locator launcher) {
        return launcher.locator("[lsfusion-container='PROPERTY(uiFormsWindowSecondName())']");
    }

    // where an element is drawn and how big, to the pixel
    private static String box(Locator element) {
        BoundingBox box = element.boundingBox();
        return Math.round(box.x) + "," + Math.round(box.y) + " " + Math.round(box.width) + "x" + Math.round(box.height);
    }

    // a click into the form reaches it - no other window is over it -, as playwright's checks before a click tell
    private static void onTop(Locator form) {
        try {
            form.click(new Locator.ClickOptions().setTrial(true).setTimeout(5_000));
        } catch (PlaywrightException e) {
            throw new AssertionError("another window is over " + form, e);
        }
    }

    // the button of an action pressed, and its request answered: what the window draws then is what the server's
    // answer leaves, not only what the client predicted
    private void pressCompleted(Locator form, String action) {
        completed("ExecuteEventAction", () -> action(form, action).click());
    }

    // ... and an element of the navigator
    private void openCompleted(String action) {
        completed("UiFormsWindow." + action, () -> open(FOLDER, "UiFormsWindow." + action));
    }

    // the click, then until the answer to the request whose body names what is given has arrived, and the page has run
    // to its next frame
    private void completed(String request, Runnable click) {
        page.waitForResponse(response -> response.request().postData() != null
                && response.request().postData().contains(request), click).finished();
        page.evaluate("() => new Promise(resolve => requestAnimationFrame(resolve))");
    }

    // until the board's component is given the full screen mode expected
    private void fullScreen(boolean expected) {
        page.waitForFunction("expected => window.uiFormsWindowBoard.data.fullScreen === expected", expected);
    }

    // until the counter's view has been drawn anew - mounted - the number of times expected, failing with how many
    private void mounts(int expected) {
        try {
            page.waitForFunction("expected => window.uiFormsWindowCounterMounts === expected", expected,
                    new Page.WaitForFunctionOptions().setTimeout(5_000));
        } catch (PlaywrightException e) {
            throw new AssertionError("the counter's view was mounted " + page.evaluate("() => window.uiFormsWindowCounterMounts")
                    + " times, not " + expected, e);
        }
    }

    private static Locator save(Locator form) {
        return form.locator("button[lsfusion-container='PROPERTY(formApply())']");
    }

    // the cell of an item's quantity in a grid of items
    private Locator quantity(Locator form, String item) {
        return row(form, "uiFormsWindowName(i)", item).locator("td[lsfusion-container='PROPERTY(uiFormsWindowQuantity(i))']");
    }

    // a change of a form's stored data - an item's quantity - which the form asks about before it closes: drawn at
    // once, and known to the server once the form's Save is enabled
    private void change(Locator form, Locator quantity) {
        edit(quantity, "5");
        assertThat(quantity).hasText("5");
        assertThat(save(form)).isEnabled();
    }

    // the question a form with unsaved changes asks before it closes, answered
    private void answer(String option) {
        Locator question = page.locator(".modal-dialog").filter(new Locator.FilterOptions().setHasText("Do you really want close the form"));
        question.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(option).setExact(true)).click();
        assertThat(question).hasCount(0);
    }

    // a navigator element clicked with Ctrl held, its folder unfolded first as open does
    private void openWithCtrl(String element) {
        Locator item = page.locator("[lsfusion-container='" + element + "']");
        try {
            assertThat(item).isInViewport(new LocatorAssertions.IsInViewportOptions().setTimeout(1));
        } catch (AssertionError e) {
            page.locator("[lsfusion-container='" + FOLDER + "']").click();
            assertThat(item).isInViewport();
        }
        item.click(new Locator.ClickOptions().setModifiers(Collections.singletonList(KeyboardModifier.CONTROL)));
        page.mouse().move(640, 400);
    }

    // the board's tab of a form
    private static Locator tab(Locator board, String form) {
        return board.locator(".ui-forms-window-board-tab[data-form='UiFormsWindow." + form + "']");
    }

    // what the board places from now on, see UiFormsWindow.js
    private void place(String what) {
        page.waitForFunction("() => !!window.uiFormsWindowBoard");
        page.evaluate("what => window.uiFormsWindowBoard.place(what)", what);
    }

    // the keyboard is the launcher's: its key runs with the focus nowhere - on the page itself, which hands a key to
    // the form the keyboard works in
    private void launcherHasTheKeyboard() throws Exception {
        page.evaluate("() => document.activeElement.blur()");
        press("F9");
        marks("launcher keyboard");
    }

    // until the board's component is given exactly the forms named - by their canonical names, in the order given,
    // each once - and the one named current and no other, failing with what it is given then
    private void board(String current, String... open) {
        try {
            page.waitForFunction("([open, current]) => { const data = window.uiFormsWindowBoard && window.uiFormsWindowBoard.data;"
                    + " if (!data) return false;"
                    + " const names = list => list.map(name => data.byName[name] && data.byName[name].canonicalName).join();"
                    + " return Object.keys(data.byName).sort().join() === data.open.slice().sort().join() && names(data.open) === open"
                    + " && names(data.open.filter(name => data.byName[name].selected)) === current; }",
                    Arrays.asList(String.join(",", open), current), new Page.WaitForFunctionOptions().setTimeout(10_000));
        } catch (PlaywrightException e) {
            throw new AssertionError("the board is given " + page.evaluate("() => JSON.stringify(window.uiFormsWindowBoard && window.uiFormsWindowBoard.data)")
                    + ", not " + Arrays.toString(open) + " with " + current + " current", e);
        }
    }

    // until that many requests of the kind are sent, failing with how many were
    private void waitForSent(List<String> requests, int count) {
        long deadline = System.currentTimeMillis() + 10_000;
        while (requests.size() < count) {
            if (System.currentTimeMillis() > deadline)
                throw new AssertionError(requests.size() + " requests sent, not " + count);
            page.waitForTimeout(100);
        }
    }

}
