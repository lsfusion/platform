package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.KeyboardModifier;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.junit.Test;

import java.util.Arrays;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// the platform's table drawn by a React view over the public API alone (UiReactTable.lsf, its view uiReactTable.jsx):
// the gestures in which it does what the platform's grid does, on both of its forms - the group's CUSTOM (UiRtGrid, the
// toolbar and the filters the platform's) and a container's view over the whole BOX (UiRtBox, the toolbar and the
// filter controls the view's own) -, by real mouse and keys over 500 items read a page of 60 at a time. And a click on
// a cell the platform draws in a row of the view (NOCUSTOM + <Platform name row/>)
public class UiReactTableIT extends UiTest {

    private static final String FOLDER = "UiReactTable.uiRt";
    private static final String GRID = "UiReactTable.uiRtItemsGrid", BOX = "UiReactTable.uiRtItemsBox", HOSTED = "UiReactTable.uiRtLinesHosted";
    private static final int ITEMS = 500;

    private final View view = view("window.uiRtView",
            " const node = view && (view.node || view.data), rows = node && node.list ? node.list : [], cur = rows.find(r => r.current),"
            + " num = r => r ? (r.number || r.index).value : null, at = n => rows.find(r => num(r) === n),"
            + " col = node && node.properties ? node.properties.find(n => node[n] && node[n].current && node[n].kind === 'column') : null,"
            + " selected = rows.filter(r => r.selected).length, table = document.querySelector('.uirt-table'),"
            + " box = table && table.querySelector('.uirt-body'), inTable = !!table && table.contains(document.activeElement),"
            + " shown = n => { const tr = box && Array.from(box.querySelectorAll('tr[data-key]')).find(tr => !!at(n) && tr.getAttribute('data-key') === String(at(n).key));"
            + " if (!tr) return false; const b = box.getBoundingClientRect(), r = tr.getBoundingClientRect();"
            + " return r.top >= b.top - 1 && r.bottom <= b.top + box.clientHeight + 1; },"
            + " focused = c => !!table && !!table.querySelector(\"tr.uirt-current > td.uirt-focus[data-col='\" + c + \"']\"),"
            + " columns = node && node.properties ? node.properties.filter(n => node[n] && node[n].kind === 'column' && !node[n].hidden) : [],"
            + " conditions = node ? (node.filters && node.filters.length ? node.filters : node.viewFilters || []) : [],"
            + " editor = table && table.querySelector('.uirt-editor'), editing = !!editor && document.activeElement === editor;");

    private interface Check {
        void run(Locator form) throws Exception;
    }

    // the form opened on the items seeded anew, the view it draws now (the closed one's left in window.uiRtView)
    private Locator openForm(String name, String items) throws Exception {
        exec("UiReactTable.uiRtSeed", items, "100");
        page.evaluate("() => { delete window.uiRtView; }");
        Locator form = open(FOLDER, name);
        // the form's ON INIT loads the view's .jsx, compiled on its first load: longer than a wait of the view's own
        page.waitForFunction("() => !!window.uiRtView", null, new Page.WaitForFunctionOptions().setTimeout(60_000));
        view.waitFor("rows.length > 0 && cur");
        // the form opens on the row the navigator remembers from the form before: back to the first one
        String first = name.equals(HOSTED) ? "index" : "number";
        form.locator(".uirt-body tr[data-key] td[data-col='" + first + "']").first().click();
        view.waitFor("inTable");
        press("Control+Home");
        view.waitFor("num(cur) === 1 && rows.length > 0 && num(rows[0]) === 1");
        return form;
    }

    // closed, its changes dropped where it asks whether to close it without applying them
    private void closeForm(Locator form) {
        form.locator("button[lsfusion-container='PROPERTY(formClose())']").click();
        Locator ask = dialog("close the form without applying the changes");
        page.waitForCondition(() -> form.count() == 0 || ask.count() > 0);
        if (ask.count() > 0)
            answerDialog("close the form without applying the changes", "Yes");
        form.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED));
    }

    // the same check on both forms, each on its first row
    private void onBoth(Check check) throws Exception {
        for (String name : Arrays.asList(GRID, BOX)) {
            Locator form = openForm(name, String.valueOf(ITEMS));
            go(form, 1, "name");
            try {
                check.run(form);
            } catch (Throwable t) {
                throw new AssertionError(name + ": " + t.getMessage(), t);
            }
            closeForm(form);
        }
    }

    // a cell of the row whose key column shows `n`
    private Locator cell(Locator form, String key, int n, String column) {
        return form.locator(".uirt-body tr[data-key]").filter(new Locator.FilterOptions()
                .setHas(page.locator("td[data-col='" + key + "']").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^" + n + "$")))))
                .locator("td[data-col='" + column + "']");
    }

    // a click on the cell of item n, waited for until the cell is current
    private void go(Locator form, int n, String column) {
        cell(form, "number", n, column).click();
        current(n, column);
    }

    // the cell of item n current - in the view's data and drawn so - and the focus in the table
    private void current(int n, String column) {
        view.waitFor("num(cur) === " + n + " && col === '" + column + "' && focused('" + column + "') && inTable");
    }

    // a key, and the cell it makes current
    private void step(String key, int n, String column) {
        press(key);
        current(n, column);
    }

    // a character or F2 that opens the editor, its text checked once it has the focus, then the rest typed into it
    private void startEdit(String key, String text, String rest) {
        press(key);
        view.waitFor("editing && editor.value === '" + text + "'");
        if (!rest.isEmpty())
            page.keyboard().type(rest);
    }

    // a click makes the row and the column current and takes the focus; the arrows move the cell, going on to the next
    // or the previous row at an end of one; Home / End are the row's first and last columns (the action column is no
    // stop: it is no column of the selection); Enter / Shift+Enter the next / previous cell; Ctrl+End / Ctrl+Home the
    // last / first row of the whole list, fully in sight; Tab takes the focus out of the table
    @Test
    public void theKeysMoveTheCurrentCellAsThePlatformsTableMovesIt() throws Exception {
        onBoth(form -> {
            go(form, 5, "name");
            step("ArrowDown", 6, "name");
            step("ArrowDown", 7, "name");
            step("ArrowDown", 8, "name");
            step("ArrowRight", 8, "category");
            step("ArrowUp", 7, "category");
            step("End", 7, "close");
            step("Home", 7, "number");
            step("ArrowLeft", 6, "close");
            step("ArrowRight", 7, "number");
            step("Enter", 7, "name");
            step("Shift+Enter", 7, "number");
            press("Control+End");
            view.waitFor("num(cur) === " + ITEMS + " && shown(" + ITEMS + ") && inTable");
            press("Control+Home");
            view.waitFor("num(cur) === 1 && shown(1) && inTable");
            press("Tab");
            view.waitFor("!inTable");
        });
    }

    // Shift with the arrows selects a range of rows and columns, which Ctrl+C copies; with no range the current cell is
    // copied; Ctrl+A selects every row read and every column, and a click drops the selection
    @Test
    public void rangesAreSelectedAndCopied() throws Exception {
        page.context().grantPermissions(Arrays.asList("clipboard-read", "clipboard-write"));
        onBoth(form -> {
            go(form, 5, "name");
            press("Shift+ArrowDown");
            view.waitFor("num(cur) === 6 && selected === 2");
            press("Shift+ArrowDown");
            view.waitFor("num(cur) === 7 && selected === 3");
            press("Shift+ArrowRight");
            view.waitFor("col === 'category' && selected === 3 && at(5).selected && at(7).selected && !at(8).selected"
                    + " && columns.filter(n => node[n].selected).join() === 'name,category'");
            press("Control+C");
            page.waitForFunction("() => navigator.clipboard.readText().then(text => text === 'item 5\\tcategory 6\\nitem 6\\tcategory 7\\nitem 7\\tcategory 8')");

            go(form, 7, "price");
            view.waitFor("selected === 0");
            press("Control+C");
            page.waitForFunction("() => navigator.clipboard.readText().then(text => text === '2.59')");

            press("Control+A");
            view.waitFor("rows.length > 60 && selected === rows.length && columns.length > 10 && columns.every(n => node[n].selected)");
            go(form, 6, "name");
            view.waitFor("selected === 0 && columns.every(n => !node[n].selected || n === 'name')");
        });
    }

    // a character typed starts the edit with it and Enter commits it, staying on the cell; F2 edits the value as it is;
    // Esc keeps the value; Delete starts the edit empty; a number typed changes what depends on it - the row's amount
    // and the column's footer; a cell READONLYIF makes read-only now opens no editor
    @Test
    public void cellsAreEditedWhereTheyStand() throws Exception {
        onBoth(form -> {
            go(form, 5, "name");
            startEdit("a", "a", "bc");
            press("Enter");
            view.waitFor("at(5).name.value === 'abc' && num(cur) === 5 && col === 'name' && inTable");

            go(form, 6, "name");
            startEdit("F2", "item 6", "X");
            press("Enter");
            view.waitFor("at(6).name.value === 'item 6X'");

            go(form, 8, "name");
            startEdit("q", "q", "");
            press("Escape");
            view.waitFor("!table.querySelector('.uirt-editor') && at(8).name.value === 'item 8' && inTable");

            go(form, 10, "name");
            startEdit("Delete", "", "");
            press("Enter");
            view.waitFor("!at(10).name.value");

            Number footer = (Number) view.value("node.quantity.footer");
            go(form, 5, "quantity");
            startEdit("7", "7", "7");
            press("Enter");
            view.waitFor("at(5).quantity.value === 77 && Math.abs(at(5).amount.value - 142.45) < 1e-9"
                    + " && node.quantity.footer === " + (footer.longValue() - 65 + 77)); // item 5's quantity was 65

            go(form, 4, "price"); // an open item's price: typed on, it is edited
            startEdit("9", "9", "");
            press("Escape");
            view.waitFor("!editor && at(4).price.value === 1.48");
            go(form, 3, "price"); // a closed item's: read only, typed on, no editor (the BOX view starts a quick filter)
            view.waitFor("at(3).price.readOnly");
            press("9");
            page.waitForTimeout(500);
            assertEquals(false, view.value("!!editor"));
        });
    }

    // a click on a checkbox of another cell only makes the cell current, Space flips it
    @Test
    public void aCheckboxIsFlippedBySpace() throws Exception {
        onBoth(form -> {
            go(form, 5, "active");
            page.waitForTimeout(500); // a toggle the click would send has come back by now
            view.waitFor("at(5).active.value !== true && !at(5).active.loading");
            press(" ");
            view.waitFor("at(5).active.value === true && !at(5).active.loading");
        });
    }

    // a double click on a header sorts by it alone, again turns it, with Ctrl adds a second sorting with its priority; a
    // single click changes nothing
    @Test
    public void theHeadersSort() throws Exception {
        onBoth(form -> {
            Locator name = form.locator("th[data-col='name']"), quantity = form.locator("th[data-col='quantity']");
            // the rows read in that order (the server reads them around the current row, not from the top)
            String names = "rows.map(r => r.name.value)", ascending = "rows.length > 10 && " + names + ".every((v, i, a) => i === 0 || a[i - 1] <= v)";
            name.dblclick();
            view.waitFor("JSON.stringify(node.orders) === JSON.stringify([{property: 'name', desc: false}]) && " + ascending
                    + " && num(rows[1]) === 10"); // item 1, item 10, item 100, ...
            name.dblclick();
            view.waitFor("JSON.stringify(node.orders) === JSON.stringify([{property: 'name', desc: true}])"
                    + " && rows.length > 10 && " + names + ".every((v, i, a) => i === 0 || a[i - 1] >= v)");
            quantity.dblclick(new Locator.DblclickOptions().setModifiers(Arrays.asList(KeyboardModifier.CONTROL)));
            view.waitFor("JSON.stringify(node.orders) === JSON.stringify([{property: 'name', desc: true}, {property: 'quantity', desc: false}])"
                    + " && table.querySelector(\"th[data-col='quantity'] .uirt-sort\").textContent === '▲2'");
            String before = (String) view.value("JSON.stringify([node.orders, rows.map(r => r.key)])");
            quantity.click();
            page.waitForTimeout(500);
            assertEquals(before, view.value("JSON.stringify([node.orders, rows.map(r => r.key)])"));
        });
    }

    // the action button in a row runs on that row; the CHANGEKEY of a toolbar action runs on the current row; the form's
    // checkbox behind a column's SHOWIF shows the column with its values
    @Test
    public void actionsAndShowIfAsInThePlatformsTable() throws Exception {
        onBoth(form -> {
            view.waitFor("at(4).status.value === 'Open'");
            cell(form, "number", 4, "close").locator("button").click();
            view.waitFor("at(4).status.value === 'Closed'");
            // ... and by the keys: End stops on the action's cell, Enter runs it, as in the platform's table
            go(form, 7, "name");
            view.waitFor("at(7).status.value === 'Open'");
            step("End", 7, "close");
            press("Enter");
            view.waitFor("at(7).status.value === 'Closed' && num(cur) === 7");

            go(form, 9, "name");
            press("F8");
            page.waitForFunction("form => { const e = document.querySelector(\"[lsfusion-form='\" + form + \"'] [lsfusion-container='PROPERTY(log)']\");"
                    + " const i = e && e.querySelector('input'); return !!e && (i ? i.value : e.textContent.trim()) === 'marked 9'; }",
                    form.getAttribute("lsfusion-form"));

            view.waitFor("!table.querySelector(\"th[data-col='note']\")");
            form.locator("[lsfusion-container='PROPERTY(showNote)'] input").click();
            view.waitFor("!!table.querySelector(\"th[data-col='note']\") && at(5).note.value === 'a note of the item 5'");
            assertThat(cell(form, "number", 5, "note")).hasText("a note of the item 5");
        });
    }

    // the wheel scrolls the rows: the current row follows the rows in sight and the next pages are read
    @Test
    public void theWheelReadsTheNextPages() throws Exception {
        onBoth(form -> {
            go(form, 2, "name");
            form.locator(".uirt-body").hover();
            // rows beyond the 180 read at first, the current row among the rows in sight: the hook seeks once the wheel
            // rests, so the wheel goes on in steps until the rows read have moved on
            String moved = "rows.some(r => num(r) > 200) && num(rows[0]) > 1 && num(cur) > 150";
            for (int i = 0; i < 30 && !Boolean.TRUE.equals(view.value(moved)); i++) {
                page.mouse().wheel(0, 600);
                page.waitForTimeout(400);
            }
            view.waitFor(moved + " && (() => { const tr = box.querySelector('tr.uirt-current'), b = box.getBoundingClientRect(), r = tr && tr.getBoundingClientRect();"
                    + " return !!tr && r.bottom > b.top && r.top < b.top + box.clientHeight; })()");
        });
    }

    // a right click on a cell whose property has a context menu (ON CONTEXTMENU) makes the cell current and shows the
    // menu's events; one picked runs on that row
    @Test
    public void theContextMenuRunsOnItsRow() throws Exception {
        onBoth(form -> {
            Locator name = cell(form, "number", 5, "name");
            name.click(new Locator.ClickOptions().setButton(com.microsoft.playwright.options.MouseButton.RIGHT));
            current(5, "name");
            Locator item = form.locator(".uirt-menu div").filter(new Locator.FilterOptions().setHasText("Menu action"));
            item.click();
            assertEquals(0, form.locator(".uirt-menu").count());
            page.waitForFunction("form => { const e = document.querySelector(\"[lsfusion-form='\" + form + \"'] [lsfusion-container='PROPERTY(log)']\");"
                    + " const i = e && e.querySelector('input'); return !!e && (i ? i.value : e.textContent.trim()) === 'menu 5'; }",
                    form.getAttribute("lsfusion-form"));
        });
    }

    // a column whose design asks it (highlightDuplicate) shows a value apart where it is the one of the row above - not
    // in the current row: the items sorted by the status, the statuses repeat
    @Test
    public void aDuplicateValueIsShownApart() throws Exception {
        onBoth(form -> {
            view.waitFor("node.status.highlightDuplicate === true && !node.name.highlightDuplicate");
            form.locator("th[data-col='status']").dblclick();
            view.waitFor("JSON.stringify(node.orders) === JSON.stringify([{property: 'status', desc: false}]) && rows.length > 10"
                    + " && rows.every((r, i) => i === 0 || rows[i - 1].status.value <= r.status.value)");
            String dup = "(r, i) => i > 0 && !r.current && rows[i - 1].status.value === r.status.value";
            String drawn = "r => table.querySelector(\"tr[data-key='\" + r.key + \"'] td[data-col='status']\").classList.contains('uirt-dup')";
            view.waitFor("rows.filter(" + dup + ").length > 5 && rows.every((r, i) => (" + drawn + ")(r) === (" + dup + ")(r, i))");
            view.waitFor("!(" + drawn + ")(cur) && !table.querySelector(\"td.uirt-dup:not([data-col='status'])\")");
        });
    }

    // typing on a cell that cannot be changed filters the rows by the property its design names for the column
    // (QUICKFILTER): on the amount, by the name - the platform's user filter in the BOX view, the view's own view filter
    // in the group's CUSTOM, where the platform's F3 and quick filter are not
    @Test
    public void typingOnAColumnFiltersByItsQuickFilter() throws Exception {
        onBoth(form -> {
            view.waitFor("node.amount.quickFilter === 'name' && !('quickFilter' in node.name)");
            go(form, 3, "name"); // an item named as the text typed: a case-sensitive string is filtered by equality
            startEdit("7", "7", "");
            press("Enter");
            view.waitFor("at(3).name.value === '7'");
            go(form, 5, "amount");
            press("7");
            view.waitFor("conditions.length === 1 && conditions[0].property === 'name' && conditions[0].value === '7'");
            view.waitFor("rows.length === 1 && num(rows[0]) === 3");
            press("Escape");
            view.waitFor("conditions.length === 0 && rows.length > 60");
        });
    }

    // the BOX view's own toolbar and filter controls: the count and the sum of the current column (getStatistics), F3
    // adds a condition with the current cell's value, Shift+F3 resets them
    @Test
    public void theBoxViewCountsSumsAndFilters() throws Exception {
        Locator form = openForm(BOX, String.valueOf(ITEMS));
        go(form, 5, "quantity");
        view.waitFor("num(cur) === 5 && col === 'quantity'");
        form.locator(".uirt-count").click();
        assertThat(form.locator(".uirt-info")).hasText("Rows: " + ITEMS);
        form.locator(".uirt-sum").click();
        assertThat(form.locator(".uirt-info")).hasText("Sum of quantity: 124,750"); // 13k mod 500 over k = 1..500: 0..499 once each

        go(form, 5, "category");
        press("F3");
        // a condition on the current cell, as in the platform's table: the rows of the category of the item 5, 25 of 500
        view.waitFor("node.filters.length === 1 && table.closest('.uirt-box').querySelectorAll('.uirt-cond').length === 1");
        view.waitFor("rows.length === 25 && rows.every(r => r.category.value === 'category 6')");
        press("Shift+F3");
        view.waitFor("node.filters.length === 0 && rows.length > 60");
        closeForm(form);
    }

    // a text a member reads (parse) is read as a pasted one, by the cell's pattern - HH:mm, the time's -: 24:00 is no time
    // of a day, 23:59 is one. moment, which reads the text first, took 24:00 for the next day's start, a TIME of 00:00
    // (no issue: what the test holds)
    @Test
    public void aTimeOf24HoursIsNoTimeOfADay() throws Exception {
        Locator form = openForm(GRID, String.valueOf(ITEMS));
        String refusal = view.syncRefusal("controller.time.parse('24:00')", "read");
        assertTrue(refusal, refusal.endsWith("'24:00' is not a value of 'time' (TIME)"));
        assertEquals("23:59", view.value("(time => time.getHours() + ':' + time.getMinutes())(controller.time.parse('23:59'))"));
        closeForm(form);
    }

    // a click on a cell the platform draws in a row of the view makes that row current and selects no range: the
    // platform's cell stops the mousedown, and the editor it opens under the pointer brings a mouseover with the button
    // down, which is no drag
    @Test
    public void aClickOnAPlatformDrawnCellMakesItsRowCurrent() throws Exception {
        Locator form = openForm(HOSTED, "100");
        view.waitFor("num(cur) === 1");
        Locator qty = cell(form, "index", 10, "qty");
        view.waitFor("table.querySelectorAll('.uirt-body .lsf-platform input, .uirt-body .lsf-platform div').length > 0"); // the hosts filled
        page.evaluate("() => { window.uiRtOver = 0; document.querySelector('.uirt-body').addEventListener('mouseover', e => { if (e.buttons === 1) window.uiRtOver++; }); }");
        qty.scrollIntoViewIfNeeded();
        BoundingBox b = qty.boundingBox();
        page.mouse().move(b.x + b.width / 2, b.y + b.height / 2);
        page.mouse().down();
        // the platform's editor opens under the pointer while the button is down, and a mouseover comes with it
        page.waitForFunction("() => !!document.querySelector(\".uirt-body tr.uirt-current td[data-col='qty'] input\") && window.uiRtOver > 0");
        page.mouse().up();
        view.waitFor("num(cur) === 10");
        page.waitForTimeout(500);
        assertEquals(0, ((Number) view.value("selected")).intValue());
        press("Escape");
        cell(form, "index", 4, "index").click();
        view.waitFor("num(cur) === 4 && selected === 0");
        closeForm(form);
    }
}
