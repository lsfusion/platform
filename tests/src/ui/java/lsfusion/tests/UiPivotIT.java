package lsfusion.tests;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.ReducedMotion;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// a group's pivot in the web client: what a group in manual update holds back once it is back from its pivot, the pivot
// of a group whose design hides the XLS export button, a pivot switched on before a row change is answered, PIVOT LAST
// quantities, quantities with the same caption, a measure with no rows or columns, columns renamed in a layout of the
// pivot's own, the columns and the PIVOT LAST quantity of a pivot whose rows the server groups, the order of the
// measures and the date-times in the rows, and of the months of a PIVOT ORDER, and the width of a pivot with its settings
public class UiPivotIT extends UiTest {

    private static final String RENDER_ERROR = "An error occurred rendering the PivotTable results.";

    // a group in manual update switched to its pivot and back to its table before an update there holds its rows back
    // until it is updated, and then nothing: the update brings the rows, the platform's update button is disabled and
    // the grid is not dimmed; once the manual update is off, a change shows at once, the grid not dimmed either
    // (#1886). The count the pivot adds to the group's columns stayed held back once the pivot was gone, and the group
    // pending for good. The server's side is held by the server test forms/ManualUpdate
    @Test
    public void aManualGroupBackFromItsPivotOnThePlatformsToolbar() throws Exception {
        String[] items = seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotManual");
        Locator update = form.locator("button[title='Update']"), grid = form.locator("table.lsf-table"), names = names(form);
        assertThat(update).isEnabled();
        assertThat(grid).hasCSS("filter", "opacity(0.5)");
        assertThat(names).hasCount(0); // manual from the start: nothing read yet

        update.click();
        assertThat(update).isDisabled();
        assertThat(grid).hasCSS("filter", "none");
        assertThat(names).hasText(items);

        form.locator("button[title='Pivot']").click();
        assertThat(form.locator(".pvtUiWrapperDiv")).isVisible();
        assertThat(update).isEnabled(); // the pivot holds its data back

        form.locator("button[title='Table']").click();
        assertThat(grid).hasCSS("filter", "opacity(0.5)"); // back in the table before an update: still held back
        assertThat(update).isEnabled();

        update.click();
        assertThat(update).isDisabled();
        assertThat(grid).hasCSS("filter", "none");
        assertThat(names).hasText(items);

        form.locator("button[title='Manual update']").click();
        assertThat(update).isHidden();
        renamed(form, names, items); // the switch answered
        assertThat(update).isHidden();
        assertThat(grid).hasCSS("filter", "none");
        close(form);
    }

    // the same on the toolbar a React view draws over the platform's grid: once updated, the update brings the rows and
    // the group's node says nothing is held back - updatePending false -, and once the manual update is turned off
    // through its member a change shows at once, the grid not dimmed (#1886)
    @Test
    public void aManualGroupBackFromItsPivotOnAViewsToolbar() throws Exception {
        String[] items = seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotManualHeader");
        Locator state = form.locator(".ui-pivot-state"), grid = form.locator("table.lsf-table"), names = names(form);
        assertThat(state).hasText("manual true, pending true, grid");
        assertThat(names).hasCount(0); // manual from the start: nothing read yet

        text(form, "Update rows").click();
        assertThat(state).hasText("manual true, pending false, grid");
        assertThat(names).hasText(items);

        text(form, "To pivot").click();
        assertThat(form.locator(".pvtUiWrapperDiv")).isVisible();
        assertThat(state).hasText("manual true, pending true, pivot");

        text(form, "To grid").click();
        assertThat(state).hasText("manual true, pending true, grid");

        text(form, "Update rows").click();
        assertThat(state).hasText("manual true, pending false, grid");
        assertThat(grid).hasCSS("filter", "none");
        assertThat(names).hasText(items);

        text(form, "Automatic").click();
        assertThat(state).hasText("manual false, pending false, grid");
        renamed(form, names, items); // the switch answered
        assertThat(state).hasText("manual false, pending false, grid");
        assertThat(grid).hasCSS("filter", "none");
        close(form);
    }

    // the pivot of a group whose design hides the XLS export button, switched to it by the toolbar, is drawn - its
    // rows the items -, with no error of its renderer: filling the table, the pivot disables the export button and
    // enables it again, and it read the button the toolbar made only where it shows it. The fix came with #1884 and
    // #1885, and has no issue of its own
    @Test
    public void thePivotOfAGroupWhoseDesignHidesTheExportButton() throws Exception {
        String[] items = seed();
        List<String> errors = consoleErrors();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotExportHidden");
        assertThat(names(form)).hasText(items);
        assertThat(form.locator("button[title='Export']")).hasCount(0);
        form.locator("button[title='Pivot']").click();
        assertPivot(form, items);
        assertEquals("the errors the page logged", "", String.join("\n", errors));
        close(form);
    }

    // ... and so is the pivot of such a group opened as a pivot, with its default totals: the count of the items and
    // the sum of their quantities, each in a cell of its own
    @Test
    public void aGroupWhoseDesignHidesTheExportButtonOpenedAsAPivot() throws Exception {
        seed();
        List<String> errors = consoleErrors();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotExportHiddenPivot");
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "3")).hasCount(1);
        assertThat(cellOf(pivot, "600")).hasCount(1);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
        assertThat(form.locator("button[title='Export']")).hasCount(0);
        assertEquals("the errors the page logged", "", String.join("\n", errors));
        close(form);
    }

    // a group opened as its pivot with a PIVOT LAST quantity is drawn with the quantity of the item last by name, 300,
    // not the sum: the pivot failed with a TypeError on its first drawing, while its group is pending, which has no
    // values of the order yet, then on the names of the order taken as numbers, the quantity's class, and on the
    // order's system column, which has no property to format its value with (#1968)
    @Test
    public void aPivotWithALastMeasureIsDrawn() throws Exception {
        lastMeasureIs("UiPivot.uiPivotLast", "300");
    }

    // a PIVOT LAST quantity by a number takes the row of the greatest one, 10, not of the greatest text, 9: the order's
    // values are converted by their own class, without which a boxed Integer is compared in javascript as its text
    // (#1968). The three rows fit a page, so the server does not group them and the client picks the last row itself,
    // which is what this holds
    @Test
    public void aLastMeasureByANumberTakesTheGreatest() throws Exception {
        lastMeasureIs("UiPivot.uiPivotLastRank", "200");
    }

    // ... and by a date-time, the latest, not the one of the greatest text, which begins with the day of the week
    // (#1968)
    @Test
    public void aLastMeasureByADateTimeTakesTheLatest() throws Exception {
        lastMeasureIs("UiPivot.uiPivotLastDateTime", "200");
    }

    // ... and by an order one of the rows has no value of, that row the first, and the last with DESC, as the server orders
    // rows: the client took no value for greater than a negative number, and for equal to any text, and summed both rows then
    @Test
    public void aLastMeasureTakesARowWithNoOrderForTheFirst() throws Exception {
        lastMeasureIs("UiPivot.uiPivotLastNull", "300");
        lastMeasureIs("UiPivot.uiPivotLastNullDesc", "300");
    }

    // three PIVOT LAST quantities under the same caption are three attributes of the pivot, each named by its alias and
    // with its own value - 300, 200 and 200 -: they were one attribute, its value the sum of the quantities times three,
    // 1,800, of none of them (#1978)
    @Test
    public void measuresWithTheSameCaptionStayApart() throws Exception {
        seed();
        List<String> errors = consoleErrors();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotSameCaption");
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "3")).hasCount(1);
        assertThat(cellOf(pivot, "300")).hasCount(1);
        assertThat(cellOf(pivot, "200")).hasCount(2);
        for (String other : new String[]{"100", "600", "1,800"})
            assertThat(cellOf(pivot, other)).hasCount(0);
        for (String alias : new String[]{"byName", "byRank", "byDateTime"})
            assertThat(pivot.locator("th[title='Quantity (" + alias + ")']")).hasCount(1);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
        assertEquals("the errors the page logged", "", String.join("\n", errors));
        close(form);
    }

    // ... and so are two properties captioned alike, placed without aliases and summed - 600 and 1,200 -, each named by
    // its name on the form without its parameters, and two such names: they were one attribute, its sum 4,800 (#1978)
    @Test
    public void propertiesWithTheSameCaptionStayApart() throws Exception {
        seed();
        List<String> errors = consoleErrors();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotSameCaptionSum");
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "3")).hasCount(1);
        assertThat(cellOf(pivot, "600")).hasCount(1);
        assertThat(cellOf(pivot, "1,200")).hasCount(1);
        assertThat(cellOf(pivot, "4,800")).hasCount(0);
        for (String name : new String[]{"uiPivotQuantity", "uiPivotDouble"})
            assertThat(pivot.locator("th[title='Quantity (" + name + ")']")).hasCount(1);
        for (String name : new String[]{"uiPivotName", "uiPivotUpper"})
            assertThat(attribute(form, "Name (" + name + ")")).hasCount(1);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
        assertEquals("the errors the page logged", "", String.join("\n", errors));
        close(form);
    }

    // ... and with the second one hidden, the first keeps the name it has when both are shown: showing or hiding a
    // property renames no other (#1978)
    @Test
    public void aPropertyKeepsItsNameWhenOneWithTheSameCaptionIsHidden() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotSameCaptionHidden");
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "600")).hasCount(1);
        assertThat(cellOf(pivot, "1,200")).hasCount(0);
        assertThat(pivot.locator("th[title='Quantity (uiPivotQuantity)']")).hasCount(1);
        assertThat(attribute(form, "Quantity (uiPivotDouble)")).hasCount(0);
        close(form);
    }

    // a pivot whose only measure is the quantity, with no rows or columns, opens with its total, 600: it opened with an
    // empty cell under the quantity's caption, its values coming only once its layout was changed, since the client
    // took a single measure for the group's count alone and did not ask the server for the totals (#1980) - the
    // measure given by the property's MEASURE option ...
    @Test
    public void aMeasureWithNoRowsOrColumnsShowsItsTotal() throws Exception {
        measureTotalIsShown("UiPivot.uiPivotMeasure");
    }

    // ... and by the MEASURES list of the form's PIVOT block (#1980)
    @Test
    public void aMeasuresListWithNoRowsOrColumnsShowsItsTotal() throws Exception {
        measureTotalIsShown("UiPivot.uiPivotMeasures");
    }

    private void measureTotalIsShown(String formName) throws Exception {
        seed();
        List<String> errors = consoleErrors();
        Locator form = open("UiPivot.uiPivot", formName);
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "600")).hasCount(1);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
        assertEquals("the errors the page logged", "", String.join("\n", errors));
        close(form);
    }

    // a column whose HEADER changes keeps its place in the pivot's layout: the items stay in the rows and the quantity
    // their only measure, sorted by the item, as the form is, then by the quantity. The layout keeps the columns by their
    // captions, and one renamed dropped out of it - when the form opened already, since the pivot is first drawn before
    // its data comes, under the captions of the design -, which left this pivot with no rows and no quantity
    @Test
    public void aRenamedColumnKeepsItsPlaceInTheLayout() throws Exception {
        long id = System.nanoTime();
        String cherry = "Cherry " + id, apple = "Apple " + id, banana = "Banana " + id;
        exec("UiPivot.uiPivotSeed", cherry, apple, banana); // 100, 200 and 300
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotLayout");
        assertLayout(form, "Item", "Pairs", cherry, banana, apple);
        action(form, "uiPivotRenameColumns").click();
        assertLayout(form, "Good", "Boxes", cherry, banana, apple);

        measures(form).dblclick();
        assertLayout(form, "Good", "Boxes", cherry, apple, banana);
        action(form, "uiPivotRenameColumns").click();
        assertLayout(form, "Item", "Pairs", cherry, apple, banana);
        close(form);
    }

    // the pivot has these items in its rows, in this order, under this name, and their quantities and the total under that
    // of the only measure
    private static void assertLayout(Locator form, String name, String quantity, String... items) {
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(pivot.locator("th.pvtAxisLabel").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^" + name + "$")))).hasCount(1);
        assertThat(pivot.locator("th.pvtRowLabel")).hasText(items);
        assertThat(measures(form)).hasText(new String[]{quantity});
        for (String cell : new String[]{"100", "200", "300", "600"})
            assertThat(cellOf(pivot, cell)).hasCount(1);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
    }

    // the names of the pivot's measures, over their values
    private static Locator measures(Locator form) {
        return form.locator(".subtotalouterdiv th.pvtColLabel");
    }

    // a column whose HEADER changes while the pivot is shown is renamed there at once, also when the server groups the
    // pivot's rows, which fill a page of the group, and one added then is under its HEADER: the server read nothing of the
    // columns of such a group but the values it groups by and sums, and the pivot kept the old name, and gave the added one
    // the property's name on the form, until the form was refreshed or the view switched
    @Test
    public void theColumnsOfAPivotTheServerGroupsFollowTheirHeader() throws Exception {
        String[] periods = seedPeriods();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotGrouped");
        assertPeriods(form, periods);
        action(form, "uiPivotRenamePeriods").click();
        assertPeriods(form, periods[0] + " renamed", periods[1] + " renamed");
        action(form, "uiPivotAddPeriod").click();
        assertPeriods(form, periods[0] + " renamed", periods[1] + " renamed", "Added");
        close(form);
    }

    // the columns of the pivot per period are these, each under its period's name with the quantity of the three items
    private static void assertPeriods(Locator form, String... periods) {
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "600")).hasCount(periods.length);
        for (String period : periods)
            assertThat(pivot.locator("th[title='" + period + "']")).hasCount(1);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
    }

    // a PIVOT LAST quantity of a pivot the server groups is that of the item now last, in its row and in the total, once an
    // order changes: the server read again neither the quantity, which had not changed, nor the order, and the pivot kept
    // the quantity of the item last before until the form was refreshed or the view switched. So it is once an item is
    // added after all the others: the rows had the right quantities, but the client finds the last of them for the total
    // by their orders, which the server did not send for the rows grouped anew
    @Test
    public void aLastMeasureOfAPivotTheServerGroupsFollowsItsOrder() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotGroupedLast");
        assertLast(form, "300", "300", "200");
        action(form, "uiPivotMoveLast").click();
        assertLast(form, "100", "300", "100");
        action(form, "uiPivotAddLast").click();
        assertLast(form, "240", "300", "240");
        close(form);
    }

    // ... and so it is with items that have no value of the order: the total is that of the low row, which has one, the
    // server having picked its item by the same rule
    @Test
    public void aLastMeasureOfAPivotTheServerGroupsTakesARowWithNoOrderForTheFirst() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotGroupedLastNull");
        assertLast(form, "100", "300", "100");
        close(form);
    }

    // the total of the pivot and its quantities of the high and the low items are these, each by the last item of its own
    private static void assertLast(Locator form, String... quantities) {
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(pivot.locator("th.pvtRowLabel")).hasText(new String[]{"High", "Low"});
        assertThat(pivot.locator("td")).hasText(quantities);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
    }

    // the measures put in the rows of a pivot go in the order of the form's properties, as they do in the columns, and not
    // by their names
    @Test
    public void theMeasuresInTheRowsGoInTheOrderOfTheForm() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotMeasuresInRows");
        assertLabels(rows(form), "Quantity", "Double");
        close(form);
    }

    // the date-times in the rows of a pivot ordered by them go by their time, the 9th of January, the 22nd and the 1st of
    // February, and not by their text, which begins with the day of the week, and so they do backwards once a double click
    // on their header turns the order
    @Test
    public void theDateTimesInTheRowsGoByTheirTime() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotDateTimes");
        Locator quantities = form.locator(".subtotalouterdiv td"); // the total and those of the rows
        assertThat(quantities).hasText(new String[]{"600", "100", "300", "200"});
        form.locator(".subtotalouterdiv th.pvtAxisLabel[title='Moment']").dblclick();
        assertThat(quantities).hasText(new String[]{"600", "200", "300", "100"});
        close(form);
    }

    // the row of 0 is not that of no value
    @Test
    public void zeroInTheRowsIsNotTheRowOfNoValue() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotZero");
        assertThat(form.locator(".subtotalouterdiv td")).hasText(new String[]{"600", "100", "200", "300"}); // the total first
        close(form);
    }

    // the months of a header go by the number of the month, their PIVOT ORDER, and not by their names, under their years
    @Test
    public void theMonthsInTheColumnsGoByTheirPivotOrder() throws Exception {
        Locator form = openSales("UiPivot.uiPivotMonths");
        assertLabels(columns(form), "2025", "2026", "November", "December", "July", "August", "September", "December");
        close(form);
    }

    // ... and in the rows, descending by both its orders, until a double click on the header sorts by the names
    @Test
    public void theMonthsInTheRowsGoByTheirPivotOrder() throws Exception {
        Locator form = openSales("UiPivot.uiPivotMonthsAcross");
        assertLabels(rows(form), "September", "August", "July", "December", "November");
        form.locator(".subtotalouterdiv th.pvtAxisLabel[title='Month']").dblclick();
        assertLabels(rows(form), "August", "December", "July", "November", "September");
        close(form);
    }

    // ... and when the server groups the rows, the sale with no month first, and they follow the order once its values
    // change, as the search of the filter does; the PIVOT ORDER of the amount changes nothing of its PIVOT LAST while the
    // amount is a measure
    @Test
    public void theMonthsTheServerGroupsGoByTheirPivotOrder() throws Exception {
        Locator form = openSales("UiPivot.uiPivotMonthsGrouped");
        assertLabels(rows(form), "", "July", "August", "September", "November", "December");
        Locator amounts = form.locator(".subtotalouterdiv td"); // the total and those of the rows
        assertThat(amounts).hasText(new String[]{"80", "90", "50", "60", "30", "10", "80"});
        Locator filter = form.locator(".pvtFilterBox").filter(new Locator.FilterOptions().setHas(page.locator("h4", new Page.LocatorOptions().setHasText("Month"))));
        filter.locator(".pvtSearch").evaluate("search => { search.value = '> july'; search.dispatchEvent(new Event('keyup')); }");
        assertLabels(filter.locator(".pvtCheckContainer p:not([style*='none']) span.value"), "August", "September", "November", "December");
        action(form, "uiPivotTurnMonths").click();
        assertLabels(rows(form), "", "December", "November", "September", "August", "July");
        assertThat(amounts).hasText(new String[]{"80", "90", "80", "10", "30", "60", "50"});
        close(form);
    }

    private Locator openSales(String formName) throws Exception {
        exec("UiPivot.uiPivotSeedSales");
        return open("UiPivot.uiPivot", formName);
    }

    // the labels over the pivot's columns, level by level, but for those of the only measure, and at its rows
    private static Locator columns(Locator form) {
        return form.locator(".subtotalouterdiv th.pvtColLabel").filter(new Locator.FilterOptions().setHasNotText("Amount"));
    }
    private static Locator rows(Locator form) {
        return form.locator(".subtotalouterdiv th.pvtRowLabel");
    }

    // the texts of the labels, but for the soft hyphens of a long one, the separator of the thousands and the space of an
    // empty one
    private void assertLabels(Locator labels, String... texts) {
        List<String> expected = Arrays.asList(texts), actual;
        long deadline = System.currentTimeMillis() + 20_000;
        while (!expected.equals(actual = labels.allTextContents().stream().map(text -> text.replaceAll("[\u00AD\u00A0,]", "").trim()).collect(Collectors.toList())) && System.currentTimeMillis() < deadline)
            page.waitForTimeout(50);
        assertEquals(expected, actual);
    }

    // three items and two periods, the periods under names no other attempt has, as the items
    private String[] seedPeriods() throws Exception {
        seed();
        long id = System.nanoTime();
        String[] periods = {"May " + id, "June " + id};
        exec("UiPivot.uiPivotSeedPeriods", periods);
        return periods;
    }

    // an attribute of the pivot named exactly so, in the list of the attributes; the pattern runs in javascript, which
    // has no \Q...\E of Pattern.quote, so the brackets are escaped one by one
    private static Locator attribute(Locator form, String name) {
        return form.locator("select.pvtAttr option").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^" + name.replaceAll("[()]", "\\\\$0") + "$")));
    }

    // the pivot of the form shows the count of the three items, 3, and the quantity of the item last in the order, and no
    // other quantity
    private void lastMeasureIs(String formName, String quantity) throws Exception {
        seed();
        List<String> errors = consoleErrors();
        Locator form = open("UiPivot.uiPivot", formName);
        Locator pivot = form.locator(".subtotalouterdiv");
        assertThat(cellOf(pivot, "3")).hasCount(1);
        assertThat(cellOf(pivot, quantity)).hasCount(1);
        for (String other : new String[]{"100", "200", "300", "600"})
            if (!other.equals(quantity))
                assertThat(cellOf(pivot, other)).hasCount(0);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
        assertEquals("the errors the page logged", "", String.join("\n", errors));
        close(form);
    }

    // the control: the pivot of a group with the export button is drawn as well, and its filling disables the button
    // and enables it again
    @Test
    public void thePivotOfAGroupWithTheExportButton() throws Exception {
        String[] items = seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotExport");
        assertThat(names(form)).hasText(items);
        Locator export = form.locator("button[title='Export']");
        // every change of the button's disabled attribute from now on, by the value it had before it
        export.evaluate("button => { window.uiPivotExport = [];"
                + " new MutationObserver(records => records.forEach(record => window.uiPivotExport.push(record.oldValue === null ? 'enabled' : 'disabled')))"
                + "  .observe(button, {attributes: true, attributeFilter: ['disabled'], attributeOldValue: true}); }");
        form.locator("button[title='Pivot']").click();
        assertPivot(form, items);
        assertThat(export).isEnabled();
        // the states the button went through, each once in a row, the last its state now: disabled for each fill
        String states = (String) export.evaluate("button => window.uiPivotExport.concat([button.disabled ? 'disabled' : 'enabled'])"
                + ".filter((state, i, states) => i === 0 || state !== states[i - 1]).join()");
        assertTrue("the states of the export button: " + states, states.matches("enabled(,disabled,enabled)+"));
        close(form);
    }

    // a pivot shown with its settings, the unused columns in the row above it, is as wide as its place, also once the window
    // gets narrower: the width that row had when first drawn stayed set on it in pixels, the pivot could not get narrower
    // than that, and its right edge was cut off under a horizontal scrollbar (#2094). The unused columns that no longer fit
    // the row are scrolled to in it. In a place too narrow for the settings and the data the columns, and the data under
    // them, keep the width of a field, and the pivot is scrolled
    @Test
    public void aPivotWithItsSettingsIsNoWiderThanItsPlace() throws Exception {
        seed();
        Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotSameCaption");
        assertThat(cellOf(form.locator(".subtotalouterdiv"), "3")).hasCount(1);
        Locator unused = form.locator(".pvtUnused.pvtHorizList");
        assertThat(unused).isVisible();
        assertFitsWidth(form);
        page.setViewportSize(700, 800);
        assertFitsWidth(form);

        String lastShown = "unused => [...unused.querySelectorAll('li')].pop().getBoundingClientRect().right <= unused.getBoundingClientRect().right";
        assertEquals("the last unused column fits the row", false, unused.evaluate(lastShown));
        unused.hover();
        page.mouse().wheel(1000, 0);
        page.waitForFunction(lastShown, unused.elementHandle(), new Page.WaitForFunctionOptions().setTimeout(10_000));

        page.setViewportSize(280, 800);
        page.waitForFunction("place => place.clientWidth < place.querySelector('.pvtUi').offsetWidth"
                        + " && place.querySelector('.pvtCols').clientWidth >= 100",
                form.locator(".pvtUiWrapperDiv").elementHandle(), new Page.WaitForFunctionOptions().setTimeout(10_000));
        page.setViewportSize(1280, 800);
        close(form);
    }

    // retried, since the pivot follows a new size of the window a moment later
    private void assertFitsWidth(Locator form) {
        page.waitForFunction("place => place.clientWidth > 0 && place.clientWidth <= window.innerWidth"
                        + " && place.querySelector('.pvtUi').offsetWidth === place.clientWidth",
                form.locator(".pvtUiWrapperDiv").elementHandle(), new Page.WaitForFunctionOptions().setTimeout(10_000));
    }

    // a pivot switched on while the row change a click made is unanswered gets that answer before its own, and must
    // still open with the selected column in its rows, not only the totals
    @Test
    public void aPivotSwitchedOnBeforeTheRowChangeIsAnsweredDrawsItsRows() throws Exception {
        Page original = page;
        BrowserContext context = original.context().browser().newContext(new Browser.NewContextOptions()
                .setLocale("en-US").setTimezoneId("UTC").setViewportSize(1280, 800).setReducedMotion(ReducedMotion.REDUCE));
        page = context.newPage();
        try {
            page.clock().install();
            page.navigate(original.url());
            page.locator("[lsfusion-container='System.root']").waitFor();
            page.evaluate(REQUEST_PROBE);

            String[] items = seed();
            Locator form = open("UiPivot.uiPivot", "UiPivot.uiPivotAutomatic");
            Locator names = names(form);
            assertThat(names).hasText(items);

            Route[] row = {null}, own = {null};
            APIResponse[] rowAnswer = {null};
            page.route("**/main/dispatch", route -> {
                String body = route.request().postData();
                if (isAction(body, "ChangeGroupObject")) {
                    row[0] = route;
                    rowAnswer[0] = route.fetch();
                } else if (isAction(body, "ChangeMode") && own[0] == null) {
                    own[0] = route;
                } else
                    route.resume();
            });
            page.clock().pauseAt(((Number) page.evaluate("() => Date.now()")).longValue() + 1000); // ahead of the time the call takes
            names.nth(2).click(); // the first row is current when the form opens
            page.clock().runFor(50); // the row change is sent 50 ms after the click
            until(() -> row[0] != null, "the row change sent");
            form.locator("button[title='Pivot']").click();
            until(() -> own[0] != null, "the pivot's request sent");
            row[0].fulfill(new Route.FulfillOptions().setResponse(rowAnswer[0]));
            waitApplied("ChangeGroupObject");
            page.clock().runFor(5);
            own[0].fulfill(new Route.FulfillOptions().setResponse(own[0].fetch()));
            waitApplied("ChangeMode");
            for (int step = 0; step < 8; step++) {
                page.clock().runFor(5);
                waitApplied("ChangeMode");
            }
            page.clock().resume();
            page.unroute("**/main/dispatch");

            assertThat(form.locator(".pvtTable.bodytable .pvtRowLabel")).hasText(items,
                    new LocatorAssertions.HasTextOptions().setTimeout(15_000));
        } finally {
            context.close();
            page = original;
        }
    }

    private void until(BooleanSupplier condition, String what) {
        long deadline = System.currentTimeMillis() + 20_000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline)
                throw new AssertionError("not " + what + ": " + page.evaluate("() => JSON.stringify(window.uiPivotRequests)"));
            page.waitForTimeout(20);
        }
    }

    // every request of the action sent by now answered and applied by the client
    private void waitApplied(String action) {
        until(() -> (Boolean) page.evaluate("a => window.uiPivotRequests.filter(e => e[0] === 'send' && e[1] === a).length"
                        + " === window.uiPivotRequests.filter(e => e[0] === 'applied' && e[1] === a).length", action),
                "every " + action + " applied");
    }

    private static boolean isAction(String body, String action) {
        return body != null && body.contains("." + action + "/");
    }

    // the readystatechange listener runs after the client's own, once it has applied the answer
    private static final String REQUEST_PROBE = "() => { window.uiPivotRequests = [];"
            + " const send = XMLHttpRequest.prototype.send;"
            + " XMLHttpRequest.prototype.send = function(body) {"
            + "   const action = (String(body).match(/remote\\.action\\.[a-z.]*\\.([A-Za-z]+)\\//) || [])[1];"
            + "   if (action === 'ChangeGroupObject' || action === 'ChangeMode') {"
            + "     window.uiPivotRequests.push(['send', action]);"
            + "     this.addEventListener('readystatechange', () => {"
            + "       if (this.readyState === 4) window.uiPivotRequests.push(['applied', action]); }); }"
            + "   return send.apply(this, arguments); }; }";

    // three items under names no other attempt has - what a failed attempt saved stays in the database for its rerun -,
    // shown from now on
    private String[] seed() throws Exception {
        long id = System.nanoTime();
        String[] items = {"Apple " + id, "Banana " + id, "Cherry " + id};
        exec("UiPivot.uiPivotSeed", items);
        return items;
    }

    // the items renamed by the form's action: the switch to the automatic update, which the client shows before it is
    // answered, is answered before it - the server takes a form's requests in their order -, and the names show at once
    private static void renamed(Locator form, Locator names, String[] items) {
        form.locator("button[lsfusion-container='PROPERTY(uiPivotRename())']").click();
        assertThat(names).hasText(Arrays.stream(items).map(item -> item + " renamed").toArray(String[]::new));
    }

    // the names in the platform's grid, a cell of a row each, in their order
    private static Locator names(Locator form) {
        return form.locator("td[lsfusion-container='PROPERTY(uiPivotName(i))']");
    }

    // the pivot drawn, its rows the items, and no error of its renderer in its place
    private static void assertPivot(Locator form, String[] items) {
        assertThat(form.locator(".subtotalouterdiv th.pvtRowLabel")).hasText(items);
        assertThat(form.getByText(RENDER_ERROR)).hasCount(0);
    }

    // a cell of the pivot showing exactly this
    private static Locator cellOf(Locator pivot, String text) {
        return pivot.locator("td").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^" + text + "$")));
    }
}
