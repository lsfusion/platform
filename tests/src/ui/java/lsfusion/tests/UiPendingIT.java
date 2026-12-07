package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// the values the server holds back in the web client (UiPending.lsf): it does not read a property's values that changed
// while what draws them is hidden, or while their group waits for its update, and says so. The client keeps the values
// it has and draws them as not current - each cell of the property with the class `pending-cell` - until the server
// reads them; nulls used to come in their place, the cells empty and marked by nothing
public class UiPendingIT extends UiTest {

    private static final Pattern PENDING = Pattern.compile("(^|\\s)pending-cell(\\s|$)");

    // a tab not shown: a note and a column changed while it is not, and shown before the answer comes - the request that
    // selects the tab held -, keep their values, pending; a column that did not change is not; the answer brings the new
    // values, and nothing is pending
    @Test
    public void valuesChangedInATabNotShownStayPendingUntilRead() throws Exception {
        String[] items = seed();
        Locator form = open("UiPending.uiPending", "UiPending.uiPendingTabs");
        Locator second = form.locator("[lsfusion-tab='uiPendingSecond']"), first = form.locator("[lsfusion-tab='uiPendingFirst']");
        Locator note = form.locator("[lsfusion-container='PROPERTY(note)'] input");
        Locator qty = row(form, "name", items[0]).locator(cellSelector("qty")), name = cell(form, "name", items[0]);
        second.click();
        assertThat(note).hasValue("old");
        assertThat(qty).hasText("1");
        settled();
        assertThat(form.locator(".pending-cell")).hasCount(0);

        first.click();
        settled();
        action(form, "uiPendingBump").click();
        settled();
        hold("SetTabActive");
        second.click();
        assertThat(note).isVisible();
        assertThat(note).hasValue("old");
        assertThat(note).hasClass(PENDING);
        assertThat(qty).hasText("1");
        assertThat(qty).hasClass(PENDING);
        assertThat(name).not().hasClass(PENDING);

        release("SetTabActive");
        assertThat(note).hasValue("old!");
        assertThat(qty).hasText("11");
        assertThat(form.locator(".pending-cell")).hasCount(0);
        action(form, "formApply").click(); // a form with changes would ask before it closes
        close(form);
    }

    // a group in manual update: a column an action changes keeps its values, pending, in the dimmed grid, until the
    // group's update; so does a cell edited there - the edit stays in it, pending with its column, the server having
    // held back what it made of it
    @Test
    public void aColumnChangedInAManualUpdateStaysPendingUntilTheUpdate() throws Exception {
        String[] items = seed();
        Locator form = open("UiPending.uiPending", "UiPending.uiPendingManual");
        Locator update = form.locator("button[title='Update']"), grid = form.locator("table.lsf-table");
        update.click(); // manual from the start: nothing read yet
        Locator qty = row(form, "name", items[0]).locator(cellSelector("qty")), other = row(form, "name", items[1]).locator(cellSelector("qty"));
        Locator name = cell(form, "name", items[0]);
        assertThat(qty).hasText("1");
        assertThat(update).isDisabled();
        assertThat(form.locator(".pending-cell")).hasCount(0);

        action(form, "uiPendingBump").click();
        assertThat(update).isEnabled();
        assertThat(grid).hasCSS("filter", "opacity(0.5)");
        assertThat(qty).hasText("1");
        assertThat(qty).hasClass(PENDING);
        assertThat(other).hasClass(PENDING);
        assertThat(name).not().hasClass(PENDING);

        update.click();
        assertThat(qty).hasText("11");
        assertThat(update).isDisabled();
        assertThat(form.locator(".pending-cell")).hasCount(0);

        edit(qty, "5");
        assertThat(update).isEnabled();
        assertThat(qty).hasText("5");
        assertThat(qty).hasClass(PENDING);
        assertThat(other).hasText("12");
        assertThat(other).hasClass(PENDING);

        update.click();
        assertThat(update).isDisabled();
        assertThat(qty).hasText("5");
        assertThat(form.locator(".pending-cell")).hasCount(0);
        action(form, "formApply").click(); // a form with changes would ask before it closes
        close(form);
    }

    // a property grouped in columns, in a group in manual update: when one column more comes while its values are held
    // back, the client gets the columns it has now - the nulls the server sends where a client has nothing to keep the
    // values in, the keys of the columns coming only with them -, empty and pending, until the update brings the values
    @Test
    public void columnsThatChangeInAManualUpdateComeEmptyAndPending() throws Exception {
        String[] items = seed();
        Locator form = open("UiPending.uiPending", "UiPending.uiPendingColumns");
        Locator update = form.locator("button[title='Update']:visible"); // the items': the months' group has none to show
        update.click(); // manual from the start: nothing read yet
        Locator quantities = row(form, "name", items[0]).locator(cellSelector("monthQty"));
        assertThat(quantities).hasText(new String[] {"1"});
        assertThat(form.locator(".pending-cell")).hasCount(0);

        action(form, "uiPendingShowMonths").click();
        assertThat(quantities).hasText(new String[] {"", ""});
        assertThat(quantities).hasClass(new Pattern[] {PENDING, PENDING});

        update.click();
        assertThat(quantities).hasText(new String[] {"1", "3"});
        assertThat(form.locator(".pending-cell")).hasCount(0);
        action(form, "formApply").click(); // a form with changes would ask before it closes
        close(form);
    }

    // a group drawn by a render function of its own (CUSTOM), in manual update: a change the view makes itself is kept
    // where the view draws from, so it is still there once its answer - which holds the values back - has the view drawn
    // anew; the view used to draw the value before the change then
    @Test
    public void aChangeACustomViewMakesInAManualUpdateStays() throws Exception {
        String[] items = seed();
        Locator form = open("UiPending.uiPending", "UiPending.uiPendingCustom");
        Locator update = form.locator("button[title='Update']"), cards = form.locator(".ui-pending-card");
        update.click(); // manual from the start: nothing read yet
        assertThat(cards).hasText(new String[] {items[0] + ": 1", items[1] + ": 2"});

        cards.first().click();
        assertThat(update).isEnabled();
        settled();
        assertThat(cards).hasText(new String[] {items[0] + ": 5", items[1] + ": 2"});

        update.click();
        assertThat(update).isDisabled();
        assertThat(cards).hasText(new String[] {items[0] + ": 5", items[1] + ": 2"});
        action(form, "formApply").click(); // a form with changes would ask before it closes
        close(form);
    }

    // two items shown from now on, of quantities 1 and 2, and the note 'old'; two months, the first shown
    private static String[] seed() throws Exception {
        long nonce = System.nanoTime();
        String[] items = {"Pending A " + nonce, "Pending B " + nonce};
        exec("UiPending.uiPendingSeed", items);
        return items;
    }
}
