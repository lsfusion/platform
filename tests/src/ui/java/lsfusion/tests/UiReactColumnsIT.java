package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// properties grouped in COLUMNS in a React view (UiReactColumns.lsf, web/uiReactColumns.jsx, #1676): one the
// view draws by column, one the platform draws with an editor per row and column
public class UiReactColumnsIT extends UiTest {

    private final View board = view("window.uiRcState", "");

    // the entry lists a column per row of the column group, with its caption, and a row carries a cell per column; the
    // member changes the cell it names, on the server too, and has to name the column, and so does the form's
    // changeProperty, the column named with the property; a sorting names a column; a column its SHOWIF hides goes,
    // with its cells
    @Test
    public void aViewDrawsAPropertyByColumn() throws Exception {
        String s = seed();
        Locator form = open("UiReactColumns.uiRc", "UiReactColumns.uiRcBoard");
        Locator rows = form.locator(".ui-rc-row");
        assertThat(form.locator(".ui-rc-caption")).hasText(new String[] {s + "-A", s + "-B"});
        assertThat(form.locator(".ui-rc-name")).hasText(new String[] {s + "-1", s + "-2"});
        assertThat(rows.nth(0).locator(".ui-rc-qty")).hasText(new String[] {"11", "12"});
        assertThat(rows.nth(1).locator(".ui-rc-qty")).hasText(new String[] {"21", "22"});

        board.drawn().call("controller.i.qty.change(77, data.i.list[1], data.i.qty.columns[0])");
        check("UiReactColumns.uiRcCheckQty", s + "-2", s + "-A", "77");
        check("UiReactColumns.uiRcCheckQty", s + "-2", s + "-B", "22");
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-A", "11");
        board.waitFor("!data.i.list[1].qty[data.i.qty.columns[0].key].loading");
        assertThat(rows.nth(1).locator(".ui-rc-qty")).hasText(new String[] {"77", "22"});
        assertThat(rows.nth(0).locator(".ui-rc-qty")).hasText(new String[] {"11", "12"});
        assertEquals("controller.i.qty.change(): 'qty' is grouped in columns: name the column - one of its entry's `columns`,"
                + " its objects handle, its key, or its objects' values, {k}", board.syncRefusal("controller.i.qty.change(1, data.i.list[0])"));
        board.call("controller.form.changeProperty({property: 'i.qty', column: data.i.qty.columns[1].objectValues}, data.i.list[0], 13)");
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-B", "13");
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-A", "11");
        assertThat(rows.nth(0).locator(".ui-rc-qty")).hasText(new String[] {"11", "13"});

        board.call("controller.i.orders.change([{property: 'qty', column: data.i.qty.columns[1], desc: true}])");
        assertThat(form.locator(".ui-rc-name")).hasText(new String[] {s + "-2", s + "-1"}); // by B: 22, 13
        board.waitFor("data.i.orders.length === 1 && data.i.orders[0].property === 'qty' && data.i.orders[0].column === data.i.qty.columns[1].key");

        board.call("controller.uiRcHideA.exec()");
        assertThat(form.locator(".ui-rc-caption")).hasText(new String[] {s + "-B"});
        assertThat(rows.nth(0).locator(".ui-rc-qty")).hasText(new String[] {"22"});
        assertThat(rows.nth(1).locator(".ui-rc-qty")).hasText(new String[] {"13"});
        close(form);
    }

    // a property the platform draws has its editor in the host of each row and column, with that cell's value, and
    // an edit in one changes that cell alone
    @Test
    public void thePlatformDrawsAnEditorPerRowAndColumn() throws Exception {
        String s = seed();
        Locator form = open("UiReactColumns.uiRc", "UiReactColumns.uiRcBoard");
        Locator rows = form.locator(".ui-rc-row");
        assertThat(rows.nth(0).locator(".ui-rc-note .panel-renderer-value")).hasText(new String[] {"111", "112"});
        assertThat(rows.nth(1).locator(".ui-rc-note .panel-renderer-value")).hasText(new String[] {"121", "122"});
        assertThat(form.locator(".ui-rc-note .lsf-view-error")).hasCount(0);
        // ... each showing the key of its column, by which the page's tool names it (lsfusion-column)
        Object columnKeys = page.evaluate("() => window.uiRcState.data.i.note.columns.map(column => String(column.key)).join()");
        assertEquals(columnKeys + "," + columnKeys, form.locator("[lsfusion-property='i.note'][lsfusion-column]")
                .evaluateAll("elements => elements.map(element => element.getAttribute('lsfusion-column')).join()"));

        Locator editor = rows.nth(1).locator(".ui-rc-note .panel-renderer-value").nth(1);
        idle();
        edit(editor, "345");
        idle();
        check("UiReactColumns.uiRcCheckNote", s + "-2", s + "-B", "345");
        check("UiReactColumns.uiRcCheckNote", s + "-2", s + "-A", "121");
        check("UiReactColumns.uiRcCheckNote", s + "-1", s + "-B", "112");
        assertThat(rows.nth(1).locator(".ui-rc-note .panel-renderer-value")).hasText(new String[] {"121", "345"});
        close(form);
    }

    // Pasting into an editor whose ON CHANGE takes no input must run it for that cell, even off the current row.
    @Test
    public void pasteRunsChangeForTheEditorsCell() throws Exception {
        String s = seed();
        Locator form = open("UiReactColumns.uiRc", "UiReactColumns.uiRcBoard");
        board.waitFor("data.i.list[0].current");
        Locator rows = form.locator(".ui-rc-row");
        Locator editor = rows.nth(1).locator(".ui-rc-stamp .panel-renderer-value").nth(1);
        assertThat(editor).hasText("122");
        idle();
        editor.focus();
        pasteInto(editor, "345");
        assertThat(form.locator(".ui-rc-note .panel-renderer-value")).hasText(new String[] {"111", "112", "121", "999"});
        check("UiReactColumns.uiRcCheckNote", s + "-2", s + "-B", "999");
        check("UiReactColumns.uiRcCheckNote", s + "-1", s + "-B", "112");
        assertEquals(true, board.value("data.i.list[0].current"));
        close(form);
    }

    // the form's state gives a property grouped in COLUMNS by column, as the page's tool reads it: each column's key -
    // the one the page shows on it, lsfusion-column - and its objects' values, a row's cells per column, and a column
    // its SHOWIF hides `hidden`, with no values; a call names a column by its objects' values too
    @Test
    public void theStateGivesAPropertyByColumn() throws Exception {
        String s = seed();
        Locator form = open("UiReactColumns.uiRc", "UiReactColumns.uiRcBoard");
        board.drawn();
        String items = "controller.form.state().groups.i";
        Object shownKeys = form.locator(".ui-rc-row").nth(0).locator("[lsfusion-property='i.note'][lsfusion-column]")
                .evaluateAll("elements => elements.map(element => element.getAttribute('lsfusion-column')).join()");
        assertEquals(shownKeys, board.value(items + ".properties.note.columns.map(column => String(column.key)).join()"));
        assertEquals(board.value("data.i.qty.columns.map(column => column.key + ':' + column.objectValues.k).join()"),
                board.value(items + ".properties.qty.columns.map(column => column.key + ':' + column.objectValues.k).join()"));
        assertEquals(true, board.value("Object.getPrototypeOf(" + items + ".rows[1].cells.qty) === null"));
        assertEquals("111,112|21,22", board.value("(state => [state.rows[0].cells.note, state.rows[1].cells.qty].map(cell =>"
                + " state.properties.qty.columns.map(column => cell[column.key].value).join()).join('|'))(" + items + ")"));

        board.call("controller.uiRcHideA.exec()");
        assertThat(form.locator(".ui-rc-caption")).hasText(new String[] {s + "-B"});
        assertEquals("true,|,22", board.value("(state => [state.properties.qty.columns.map(column => column.hidden).join(),"
                + " state.properties.qty.columns.map(column => state.rows[1].cells.qty[column.key].value).join()].join('|'))(" + items + ")"));

        // ... no call takes the column hidden, while one of the other column is taken
        String cell = "controller.form.changeProperty({property: 'i.qty', column: " + items + ".properties.qty.columns[%d].key}, " + items + ".rows[0].key, 5)";
        String refusal = "the form does not show 'qty' now: a SHOWIF hides it";
        assertEquals(refusal, board.rejection(String.format(cell, 0)));
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-A", "11");
        assertEquals(refusal, board.rejection("controller.form.getStatistics('i', 'sum', 'qty', " + items + ".properties.qty.columns[0].key)"));
        closeDialog(refusal);
        reported(refusal);
        assertEquals("undefined", board.answer(String.format(cell, 1)));
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-B", "5");

        // ... and a call names a column by its objects' values, as the state gives them: a sorting by B, which the state
        // lists with B's key
        board.call("controller.form.changeOrders('i', [{property: 'qty', column: " + items + ".properties.qty.columns[1].objectValues, desc: true}])");
        assertThat(form.locator(".ui-rc-name")).hasText(new String[] {s + "-2", s + "-1"}); // by B: 22, 5
        assertEquals(board.value("JSON.stringify([{property: 'qty', desc: true, column: data.i.qty.columns[0].key}])"),
                board.value("JSON.stringify(" + items + ".orders)"));

        // ... of a list the column hidden is left out, and the state follows
        String both = "[0, 1].map(i => ({property: 'qty', column: " + items + ".properties.qty.columns[i].objectValues, %s}))";
        String listed = "JSON.stringify(" + items + ".%s.map(entry => entry.column))", b = String.valueOf(board.value("JSON.stringify([data.i.qty.columns[0].key])"));
        board.call("controller.form.changeOrders('i', " + String.format(both, "desc: false") + ")");
        assertThat(form.locator(".ui-rc-name")).hasText(new String[] {s + "-1", s + "-2"}); // by B: 5, 22
        assertEquals(b, board.value(String.format(listed, "orders")));
        board.call("controller.form.changeFilters('i', " + String.format(both, "compare: '>', value: 10") + ")");
        assertThat(form.locator(".ui-rc-name")).hasText(new String[] {s + "-2"}); // by B: 22
        assertEquals(b, board.value(String.format(listed, "filters")));
        close(form);
    }

    private String seed() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        exec("UiReactColumns.uiRcSeed", suffix);
        return suffix;
    }
}
