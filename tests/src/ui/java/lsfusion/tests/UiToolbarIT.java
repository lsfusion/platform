package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// the platform's own toolbar of a grid (UiToolbar.lsf), no React view on it: its buttons and its views, the manual
// update across a pivot, a group shown as a pivot or in manual update from the start, a calendar switched to in manual
// update, a manual update whose switch the design hides, a sum after another one, and the statistics of a column
public class UiToolbarIT extends UiTest {

    private static final String FOLDER = "UiToolbar.uiTbr";
    private static final Pattern PRESSED = Pattern.compile("\\bactive\\b");
    private static final Pattern PENDING = Pattern.compile("(^|\\s)pending-cell(\\s|$)");

    // the toolbar's buttons in their order - the views, the filter button, the count, the statistics, the export, the
    // manual update -, and the view buttons switching the table to a pivot and back
    @Test
    public void theToolbarsButtonsAndViews() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiToolbar.uiTbrItems");
        assertThat(names(form)).hasText(items);
        List<String> order = Arrays.asList("Table", "Pivot", "Show filter controls", "Number of Entries", "Column statistics", "Export", "Manual update");
        @SuppressWarnings("unchecked")
        List<String> titles = (List<String>) form.locator("[lsfusion-container='TOOLBARSYSTEM(i)'] button").evaluateAll("buttons => buttons.map(b => b.title)");
        assertEquals(order, titles.stream().filter(order::contains).collect(Collectors.toList()));
        assertThat(button(form, "Table")).hasClass(PRESSED);

        button(form, "Pivot").click();
        assertThat(pivot(form)).isVisible();
        assertThat(button(form, "Pivot")).hasClass(PRESSED);
        button(form, "Table").click();
        assertThat(names(form)).hasText(items);
        assertThat(button(form, "Table")).hasClass(PRESSED);
        close(form);
    }

    // the sum of a DOUBLE after the sum of a decimal with no digits after the point keeps its digits after the point,
    // which the first one overrode in the decimal format GWT shares
    @Test
    public void aSumAfterAnotherOne() throws Exception {
        long id = System.nanoTime();
        exec("UiToolbar.uiTbrSumsSeed", "Apple" + id, "Banana" + id);
        Locator form = open(FOLDER, "UiToolbar.uiTbrSums");
        cell(form, "quantity", "1").click();
        button(form, "Calculate Sum").click();
        popup("Sum [Quantity]: 3");
        cell(form, "weight", "1.5").click();
        button(form, "Calculate Sum").click();
        popup("Sum [Weight]: 2.25");
        close(form);
    }

    // the pivot sets the group's update mode as it loads and then restores the group's own: automatic - a change made
    // in the table again comes at once -, or manual - in the table again too, its rows held back, a change lighting the
    // update button, until the forced update brings them; back in automatic update, a change comes at once again
    @Test
    public void theUpdateModeAcrossAPivot() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiToolbar.uiTbrItems");
        Locator update = button(form, "Update");
        assertThat(names(form)).hasText(items);
        button(form, "Pivot").click();
        assertThat(pivot(form)).isVisible();
        button(form, "Table").click();
        assertThat(names(form)).hasText(items);
        rename(form, "1");
        assertThat(names(form)).hasText(new String[] {items[0] + "!", items[1]});
        assertThat(update).isHidden();

        button(form, "Manual update").click();
        assertThat(update).isDisabled();
        button(form, "Pivot").click();
        assertThat(pivot(form)).isVisible();
        assertThat(button(form, "Manual update")).hasClass(PRESSED);
        button(form, "Table").click();
        assertThat(update).isVisible();
        rename(form, "2");
        assertThat(update).isEnabled();
        assertThat(grid(form)).hasCSS("filter", "opacity(0.5)");
        assertThat(names(form)).hasCount(0);
        update.click();
        assertThat(names(form)).hasText(new String[] {items[0] + "!!", items[1]});
        button(form, "Manual update").click();
        assertThat(update).isHidden();
        rename(form, "3");
        assertThat(names(form)).hasText(new String[] {items[0] + "!!!", items[1]});
        assertThat(grid(form)).hasCSS("filter", "none");
        close(form);
    }

    // a group shown as a pivot from the start (PIVOT) has its pivot set up as its data comes, in automatic update: the
    // records count and the price's sum at once, a change after it at once, the table's rows at once too
    @Test
    public void aGroupShownAsAPivotFromTheStart() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiToolbar.uiTbrPivotStart");
        assertThat(pivot(form)).isVisible();
        assertThat(button(form, "Pivot")).hasClass(PRESSED);
        assertThat(totals(form)).hasText(new String[] {"2", "2.25"});
        reprice(form, "1");
        assertThat(totals(form)).hasText(new String[] {"2", "3.25"});
        assertThat(button(form, "Update")).isHidden();
        assertThat(button(form, "Manual update")).not().hasClass(PRESSED);
        button(form, "Table").click();
        assertThat(names(form)).hasText(items);
        button(form, "Pivot").click();
        assertThat(pivot(form)).isVisible();
        assertThat(button(form, "Pivot")).hasClass(PRESSED);
        close(form);
    }

    // ... in manual update (enableManualUpdate): the pivot set up restores the manual update - its data held back from
    // the start, the group's count none of its rows, brought by the update, a change after it held back again -, and
    // the table stays in it, its rows waiting for the update, which brings them, nothing held back then
    @Test
    public void aGroupShownAsAPivotFromTheStartInManualUpdate() throws Exception {
        String[] items = seed();
        // the pivot sets the group's mode up as it loads (ChangeMode): a count asked once that is answered comes after
        // the data the answer would bring
        page.waitForResponse(response -> response.request().postData() != null
                && response.request().postData().contains("action.form.ChangeMode/"), () -> open(FOLDER, "UiToolbar.uiTbrPivotManual"));
        Locator form = form("UiToolbar.uiTbrPivotManual");
        Locator update = button(form, "Update");
        assertThat(pivot(form)).isVisible();
        button(form, "Number of Entries").click();
        popup("Number of Entries: 0");
        assertThat(button(form, "Manual update")).hasClass(PRESSED);
        assertThat(update).isEnabled();
        assertThat(totals(form)).hasText(new String[] {"", ""});
        update.click();
        assertThat(totals(form)).hasText(new String[] {"2", "2.25"});
        assertThat(update).isDisabled();
        button(form, "Number of Entries").click();
        popup("Number of Entries: 2");

        reprice(form, "1");
        assertThat(update).isEnabled();
        assertThat(totals(form)).hasText(new String[] {"2", "2.25"});
        update.click();
        assertThat(totals(form)).hasText(new String[] {"2", "3.25"});
        assertThat(update).isDisabled();
        button(form, "Table").click();
        assertThat(update).isEnabled();
        assertThat(grid(form)).hasCSS("filter", "opacity(0.5)");
        assertThat(button(form, "Manual update")).hasClass(PRESSED);
        update.click();
        assertThat(names(form)).hasText(items);
        assertThat(update).isDisabled();
        assertThat(grid(form)).hasCSS("filter", "none");
        close(form);
    }

    // a group started in manual update (enableManualUpdate) shows no rows until the update brings them; a change held
    // back lights the update button and leaves the cells as they are, drawn as not current (`pending-cell`) - the
    // server holds their values back -, and the update brings it, nothing held back then
    @Test
    public void aGroupStartedInManualUpdate() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiToolbar.uiTbrManual");
        Locator update = button(form, "Update");
        assertThat(button(form, "Manual update")).hasClass(PRESSED);
        assertThat(update).isEnabled();
        assertThat(grid(form)).hasCSS("filter", "opacity(0.5)");
        assertThat(names(form)).hasCount(0);
        update.click();
        assertThat(names(form)).hasText(items);
        assertThat(update).isDisabled();
        assertThat(grid(form)).hasCSS("filter", "none");

        rename(form, "1");
        assertThat(update).isEnabled();
        assertThat(grid(form)).hasCSS("filter", "opacity(0.5)");
        assertThat(names(form)).hasText(items);
        assertThat(names(form)).hasClass(new Pattern[] {PENDING, PENDING});
        update.click();
        assertThat(names(form)).hasText(new String[] {items[0] + "!", items[1]});
        assertThat(form.locator(".pending-cell")).hasCount(0);
        assertThat(update).isDisabled();
        assertThat(grid(form)).hasCSS("filter", "none");
        close(form);
    }

    // ... switched to its calendar: the switch's answer brings the group's columns and holds its rows back, so the
    // calendar is first drawn with no current row - on today, the items' day - and dimmed, and the update brings the
    // rows into it. It took its first day from the current row while there was none, failed, and was never drawn
    @Test
    public void aGroupInManualUpdateSwitchedToItsCalendar() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiToolbar.uiTbrManual");
        Locator update = button(form, "Update"), calendar = form.locator(".fc"), view = calendar.locator("..");
        update.click();
        assertThat(names(form)).hasText(items);
        button(form, "Calendar").click();
        assertThat(calendar).isVisible();
        assertThat(view).hasCSS("filter", "opacity(0.5)");
        assertThat(update).isEnabled();
        update.click();
        assertThat(form.locator(".fc-event").filter(new Locator.FilterOptions().setHasText(items[0]))).isVisible();
        assertThat(view).hasCSS("filter", "none");
        assertThat(update).isDisabled();
        close(form);
    }

    // a manual update whose switch the design hides (showManualUpdate = FALSE): no switch and no update button, and the
    // group in manual update all the same - the grid dimmed, the server holding its rows back -, which the pivot shown
    // and the table again keep: a change made then comes with the form's answer to it, the group's rows not (#1885)
    @Test
    public void aManualUpdateWhoseSwitchIsHidden() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiToolbar.uiTbrManualHidden");
        assertThat(button(form, "Pivot")).isVisible();
        assertThat(button(form, "Manual update")).hasCount(0);
        assertThat(button(form, "Update")).hasCount(0);
        assertThat(grid(form)).hasCSS("filter", "opacity(0.5)");
        assertThat(names(form)).hasCount(0);
        button(form, "Pivot").click();
        assertThat(pivot(form)).isVisible();
        button(form, "Table").click();
        assertThat(grid(form)).isVisible();
        rename(form, "1");
        assertThat(grid(form)).hasCSS("filter", "opacity(0.5)");
        assertThat(names(form)).hasCount(0);
        close(form);
    }

    // the statistics of the current column, of each class of the values, and no button where the design hides it; the
    // count and the sum, which are the statistics' own - of INTEGERs past an INTEGER's range too, which the sum once read
    // as an INTEGER and failed on
    @Test
    public void theStatisticsOfAColumn() throws Exception {
        long id = System.nanoTime();
        String apple = "Apple" + id, banana = "Banana" + id, cherry = "Cherry" + id, fig = "Fig" + id;
        exec("UiToolbar.uiTbrStatisticsSeed", apple, banana, cherry, fig);
        Locator form = open(FOLDER, "UiToolbar.uiTbrStatistics");
        assertThat(names(form)).hasText(new String[] {apple, banana, banana, cherry, fig});

        statistics(form, "price", "Number of Entries", "5", "Filled", "4 (80%)", "Distinct", "3 (duplicates: 1)", "Most frequent", "1.5 (2)", "Minimum", "-2",
                "Maximum", "1.5", "Range", "3.5", "Sum", "1.75", "Average", "0.44", "Median", "1.125", "Negative", "1");
        // the dates as the column shows them, the earliest first, as frequent as the second one
        List<String> dates = cells(form, "date").allTextContents();
        statistics(form, "date", "Number of Entries", "5", "Filled", "4 (80%)", "Distinct", "2", "Most frequent", dates.get(0) + " (2)", "Earliest", dates.get(0),
                "Latest", dates.get(1), "Range", "30 d");
        statistics(form, "name", "Number of Entries", "5", "Filled", "5 (100%)", "Distinct", "4 (duplicates: 1)", "Most frequent", banana + " (2)", "Minimum", apple,
                "Maximum", fig, "Length", fig.length() + "\u2013" + banana.length());
        statistics(form, "checked", "Number of Entries", "5", "Checked", "2 (40%)");
        statistics(form, "approved", "Number of Entries", "5", "Yes", "2", "No", "1", "Not set", "2");
        statistics(form, "supplier", "Number of Entries", "5", "Filled", "3 (60%)", "Distinct", "2");
        statistics(form, "pieces", "Number of Entries", "5", "Filled", "2 (40%)", "Distinct", "1 (duplicates: 1)", "Most frequent", "1,500,000,000 (2)",
                "Minimum", "1,500,000,000", "Maximum", "1,500,000,000", "Range", "0", "Sum", "3,000,000,000", "Average", "1,500,000,000", "Median", "1,500,000,000");
        statistics(form, "year", "Number of Entries", "5", "Filled", "3 (60%)", "Distinct", "2", "Most frequent", "2031 (2)", "Earliest", "2030", "Latest", "2031",
                "Range", "1");
        button(form, "Number of Entries").click();
        popup("Number of Entries: 5");
        cells(form, "pieces").first().click();
        button(form, "Calculate Sum").click();
        popup("Sum [Pieces]: 3,000,000,000");
        close(form);

        // over the changes of the session too: the item the form adds, not applied
        form = open(FOLDER, "UiToolbar.uiTbrStatisticsChanged");
        statistics(form, "price", "Number of Entries", "6", "Filled", "5 (83%)", "Distinct", "4 (duplicates: 1)", "Most frequent", "1.5 (2)", "Minimum", "-2",
                "Maximum", "3", "Range", "5", "Sum", "4.75", "Average", "0.95", "Median", "1.5", "Negative", "1");
        close(form);

        form = open(FOLDER, "UiToolbar.uiTbrSums");
        assertThat(button(form, "Number of Entries")).isVisible();
        assertThat(button(form, "Column statistics")).hasCount(0);
        close(form);
    }

    // two items under names no other attempt has - what a failed attempt saved stays in the database for its rerun -,
    // the dearer one first by name
    private static String[] seed() throws Exception {
        long id = System.nanoTime();
        String[] items = {"Apple" + id, "Banana" + id};
        exec("UiToolbar.uiTbrSeed", items);
        return items;
    }

    // the statistics of a column asked for, its cell of the first row made current - a click in the current row moves
    // the column, not the row -, a caption and a value a row
    private void statistics(Locator form, String column, String... cells) {
        cells(form, column).first().click();
        button(form, "Column statistics").click();
        assertThat(page.locator("[data-tippy-root] td")).hasText(cells);
        closePopup();
    }

    private static Locator cells(Locator form, String property) {
        return form.locator(cellSelector(property));
    }

    private static Locator names(Locator form) {
        return cells(form, "name");
    }

    private static Locator totals(Locator form) {
        return form.locator("td.pvtVal");
    }

    private static Locator pivot(Locator form) {
        return form.locator(".pvtTable.bodytable");
    }

    // the platform's grid, its names and the totals in its pivot
    private static Locator grid(Locator form) {
        return form.locator("table.lsf-table").first();
    }

    // the form's own actions: the dearer item renamed, the cheaper one repriced, the change applied - which a manual
    // update holds back - and counted; until the count, which nothing holds back, comes with the form's answer
    private static void rename(Locator form, String changes) {
        change(form, "uiTbrRename", changes);
    }

    private static void reprice(Locator form, String changes) {
        change(form, "uiTbrReprice", changes);
    }

    private static void change(Locator form, String action, String changes) {
        form.locator("button[lsfusion-container='PROPERTY(" + action + "())']").click();
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiTbrChanges())'] .panel-renderer-value")).hasText(changes);
    }
}
