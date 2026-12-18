package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.junit.Test;

import java.util.Arrays;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// the platform's own filter panel over its grid (UiFilterPanel.lsf), no React view on it: its keys, its manual apply
// mode, a quick filter on another column, the toolbars that turn the filters off, and a box with an HTML template
public class UiFilterPanelIT extends UiTest {

    private static final String FOLDER = "UiFilterPanel.uiFpn";

    // F3 starts a condition on the current cell, the cell's value in its editor, which a value typed and Enter apply;
    // Shift+F3 takes every condition off; F3 and Enter apply the cell's own value; Escape in the grid takes the
    // conditions off; a key typed in a read-only column starts a condition of its own, the key in its editor
    @Test
    public void thePanelsKeys() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnItems");
        Locator editor = form.locator(".filter:visible input");
        assertThat(names(form)).hasText(items);
        key(cell(form, "name", items[1]), "F3");
        assertThat(editor).hasValue(items[1]);
        assertThat(editor).isFocused();
        editor.fill(items[0]);
        press(editor, "Enter");
        assertThat(names(form)).hasText(new String[] {items[0]});
        key(cell(form, "name", items[0]), "Shift+F3");
        assertThat(names(form)).hasText(items);

        key(cell(form, "name", items[1]), "F3");
        assertThat(editor).hasValue(items[1]);
        assertThat(editor).isFocused();
        press(editor, "Enter");
        assertThat(names(form)).hasText(new String[] {items[1]});
        key(cell(form, "name", items[1]), "Escape");
        assertThat(names(form)).hasText(items);

        key(cell(form, "name", items[1]), "A");
        assertThat(editor).hasValue("A");
        assertThat(editor).isFocused();
        editor.fill(items[0]);
        press(editor, "Enter");
        assertThat(names(form)).hasText(new String[] {items[0]});
        key(cell(form, "name", items[0]), "Shift+F3");
        assertThat(names(form)).hasText(items);
        close(form);
    }

    // a condition's value editor turns the browser's autofill off: Chrome offered in it the values of the saved addresses
    // that start with what was typed - a country -, though it did not take it for a field of an address (#2005)
    @Test
    public void aConditionsEditorTurnsTheBrowsersAutofillOff() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnItems");
        Locator editor = form.locator(".filter:visible input");
        key(cell(form, "name", items[1]), "F3");
        assertThat(editor).isFocused();
        assertThat(editor).hasAttribute("autocomplete", "off");
        close(form);
    }

    // lines pasted into a condition's editor - values copied from a column of a table or a spreadsheet, the last line
    // ended too - are as many values, separated by matchSearchSeparator, and the condition holds for any of them, the
    // first and the last alike (#2067); the editor, a single-line input, used to get the lines from the browser joined
    // by spaces, one value that matched nothing. A multi-line editor, a TEXT's, keeps the lines in one value
    @Test
    public void pastedLinesAreSeparateValues() throws Exception {
        String[] items = seed();
        page.context().grantPermissions(Arrays.asList("clipboard-read", "clipboard-write"));
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnItems");
        Locator editor = form.locator(".filter:visible input");
        for (String[] lines : new String[][] {{items[0], "Cherry", items[0]}, {"Cherry", items[1], items[1]}}) { // the lines, the item they show
            key(cell(form, "name", items[1]), "F3");
            assertThat(editor).isFocused();
            editor.selectText();
            page.evaluate("text => navigator.clipboard.writeText(text)", lines[0] + "\r\n" + lines[1] + "\r\n");
            press(editor, "Control+V");
            assertThat(editor).hasValue(lines[0] + "," + lines[1]);
            press(editor, "Enter");
            assertThat(names(form)).hasText(new String[] {lines[2]});
            key(cell(form, "name", lines[2]), "Shift+F3");
            assertThat(names(form)).hasText(items);
        }

        Locator textEditor = form.locator(".filter:visible textarea");
        key(row(form, "name", items[1]).locator(cellSelector("note")), "F3");
        assertThat(textEditor).isFocused();
        page.evaluate("text => navigator.clipboard.writeText(text)", "Cherry\r\nPlum\r\n");
        press(textEditor, "Control+V");
        assertThat(textEditor).hasValue("Cherry\nPlum\n");
        press(textEditor, "Escape");
        close(form);
    }

    // in the manual apply mode (userFiltersManualApplyMode) the panel holds a condition committed back while its
    // controls are shown, lighting its apply button, which applies it; with the controls hidden, a change of the
    // condition applies as it is made
    @Test
    public void thePanelsManualApplyMode() throws Exception {
        String[] items = seed();
        exec("UiFilterPanel.uiFpnManualApply", "true");
        try {
            reload(); // a client is told the mode as it starts
            Locator form = open(FOLDER, "UiFilterPanel.uiFpnItems");
            Locator editor = form.locator(".filter:visible input"), apply = button(form, "Apply filters");
            key(cell(form, "name", items[1]), "F3");
            editor.fill(items[0]);
            press(editor, "Enter");
            assertThat(apply).isEnabled();
            // asked after the Enter, the count would be of the condition applied
            button(form, "Number of Entries").click();
            popup("Number of Entries: 2");
            assertThat(names(form)).hasText(items);
            apply.click();
            assertThat(names(form)).hasText(new String[] {items[0]});

            button(form, "Hide filter controls").click();
            assertThat(apply).isHidden();
            edit(form.locator(".filter:visible .filter-data-property-value"), items[1]);
            assertThat(names(form)).hasText(new String[] {items[1]});
            button(form, "Show filter controls").click();
            button(form, "Reset all filters").click();
            assertThat(names(form)).hasText(items);
            close(form);
        } finally {
            exec("UiFilterPanel.uiFpnManualApply", "false");
        }
    }

    // a key typed in a cell of a column with a QUICKFILTER starts a condition on the column it names - typed in a price
    // cell, on the name -, the key in its editor; Enter applies it, and Escape in the grid takes it off
    @Test
    public void aQuickFilterOnAnotherColumn() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnQuick");
        Locator condition = form.locator(".filter:visible"), editor = condition.locator("input");
        key(cell(form, "price", "0.75"), "B");
        assertThat(condition).hasCount(1);
        assertThat(condition.locator(".filter-label").first()).hasText("Name");
        assertThat(editor).hasValue("B");
        assertThat(editor).isFocused();
        editor.fill("Banana");
        press(editor, "Enter");
        assertThat(names(form)).hasText(new String[] {items[1]});
        key(cell(form, "price", "0.75"), "Escape");
        assertThat(condition).hasCount(0);
        assertThat(names(form)).hasText(items);
        close(form);
    }

    // a condition the server states (FILTER) shows on the panel, filtering the grid; the filter button shows the
    // panel's controls over it, starting no other, and hides them leaving it shown and applied
    @Test
    public void theFilterButtonOverAConditionTheServerStates() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnItems");
        Locator conditions = form.locator(".filter:visible");
        assertThat(names(form)).hasText(items);
        form.locator("button[lsfusion-container='PROPERTY(uiFpnFilterDear())']").click();
        assertThat(names(form)).hasText(new String[] {items[0]});
        assertThat(conditions).hasCount(1);
        button(form, "Show filter controls").click();
        assertThat(button(form, "Add filter")).isVisible();
        assertThat(conditions).hasCount(1);
        button(form, "Hide filter controls").click();
        assertThat(button(form, "Add filter")).isHidden();
        // asked after the controls hide, the count would be of the conditions they sent
        button(form, "Number of Entries").click();
        popup("Number of Entries: 1");
        assertThat(conditions).hasCount(1);
        assertThat(names(form)).hasText(new String[] {items[0]});
        close(form);
    }

    // the filter button over an empty panel shows its controls with a condition to fill in - on the grid's first
    // property, its editor focused -, and hides them, the condition left untouched going with them: it filters nothing.
    // Shown again, they come with a new one
    @Test
    public void theFilterButtonOverAnEmptyPanel() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnItems");
        Locator conditions = form.locator(".filter:visible");
        assertThat(names(form)).hasText(items);
        assertThat(conditions).hasCount(0);
        button(form, "Show filter controls").click();
        assertThat(button(form, "Add filter")).isVisible();
        assertThat(conditions).hasCount(1);
        assertThat(conditions.locator(".filter-label").first()).hasText("Name");
        assertThat(conditions.locator("input")).isFocused();
        button(form, "Hide filter controls").click();
        assertThat(button(form, "Add filter")).isHidden();
        assertThat(conditions).hasCount(0);
        // asked after the controls hide, the count would be of a condition they applied
        button(form, "Number of Entries").click();
        popup("Number of Entries: 2");
        assertThat(names(form)).hasText(items);
        button(form, "Show filter controls").click();
        assertThat(conditions).hasCount(1);
        close(form);
    }

    // a QUICKFILTER of a property of a group in PANEL view: a key typed in a name cell starts a condition on it, which
    // no list of the grid's takes - left out, said on the console -, the rows staying - a value no category has, which
    // sent would leave none -, the condition on the panel; Escape in the grid takes it off
    @Test
    public void aQuickFilterOnAPanelGroupsProperty() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnQuick");
        Locator condition = form.locator(".filter:visible"), editor = condition.locator("input");
        key(cell(form, "name", items[0]), "F");
        assertThat(condition).hasCount(1);
        assertThat(editor).isFocused();
        assertThat(editor).hasValue("F");
        editor.fill("NoMatch" + System.nanoTime());
        idle();
        page.waitForConsoleMessage(new Page.WaitForConsoleMessageOptions().setPredicate(message -> message.text().equals(
                "the filters of 'i': the condition on 'PROPERTY(catName)' is on a property of group 'c', which is none of theirs, so it is not sent")),
                () -> editor.press("Enter"));
        button(form, "Number of Entries").click(); // asked after the Enter, the count would be of the condition sent
        popup("Number of Entries: 2");
        assertThat(names(form)).hasText(items);
        assertThat(condition).hasCount(1);
        key(cell(form, "name", items[0]), "Escape");
        assertThat(condition).hasCount(0);
        close(form);
    }

    // a grid's and a tree's toolbars that turn the filters off (showFilters = FALSE) have no filter button, the tree's
    // that turns its export off (showPrintGroupXls = FALSE) no export, as the grid's toolbar does (#1885); and F3 in
    // the grid starts no condition
    @Test
    public void toolbarsThatTurnTheFiltersOff() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnNoFilters");
        Locator tree = form.locator("[lsfusion-container='TOOLBARSYSTEM(TREE cats)']");
        assertThat(button(form, "Number of Entries")).isVisible();
        assertThat(button(tree, "Expand whole tree")).isVisible();
        assertThat(button(form, "Show filter controls")).hasCount(0);
        assertThat(button(tree, "Export")).hasCount(0);
        assertThat(button(form, "Export")).hasCount(1);
        key(cell(form, "name", items[1]), "F3");
        button(form, "Number of Entries").click(); // asked after F3, the count would be of a condition it started
        popup("Number of Entries: 2");
        assertThat(form.locator(".filter:visible")).hasCount(0);
        assertThat(names(form)).hasText(items);
        close(form);
    }

    // a FILTERS box with an HTML template is as one the design lays out nowhere: a template places only the children
    // its places name, and a row of the box's has no name - the filter button and F3 put one there, and it was never
    // shown. So the button shows the controls with no add and no condition, and F3 in the grid starts none
    @Test
    public void aFiltersBoxWithATemplateIsAsOneLaidOutNowhere() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnTemplate");
        assertThat(form.locator(".ui-fpn-template")).hasCount(1);
        button(form, "Show filter controls").click();
        assertThat(button(form, "Reset all filters")).isVisible();
        assertThat(button(form, "Add filter")).hasCount(0);
        assertThat(page.locator(".filter")).hasCount(0);
        key(cell(form, "name", items[1]), "F3");
        button(form, "Number of Entries").click(); // asked after F3, the count would be of a condition it started
        popup("Number of Entries: 2");
        assertThat(page.locator(".filter")).hasCount(0);
        assertThat(names(form)).hasText(items);
        close(form);
    }

    // a cell of a property in COLUMNS of a group in PANEL view, in another row: the click makes the row current and
    // leaves the cell focused - the column group's current object, every column's, stays as it is -, and F3 starts a
    // condition on its column
    @Test
    public void aColumnsCellOfAPanelGroupInAnotherRow() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiFilterPanel.uiFpnColumns");
        Locator row = row(form, "name", items[1]);
        assertThat(names(form)).hasText(items);
        click(row.locator("td[lsfusion-container='PROPERTY(inCat)']"));
        assertThat(row).hasClass(Pattern.compile("table-active"));
        assertThat(form.locator("td.focused-cell")).hasAttribute("lsfusion-container", "PROPERTY(inCat)");
        press("F3");
        // the column's caption is its category's name, the seed's other names with Fruit in place of Apple
        assertThat(form.locator(".filter:visible .filter-label").first()).hasText("Fruit" + items[0].substring("Apple".length()));
        assertThat(page.locator(".modal-content")).hasCount(0);
        close(form);
    }

    // a category with two items in it, under names no other attempt has - what a failed attempt saved stays in the
    // database for its rerun -, the dearer item first by name; returns the items
    private String[] seed() throws Exception {
        long id = System.nanoTime();
        String[] items = {"Apple" + id, "Banana" + id};
        exec("UiFilterPanel.uiFpnSeed", "Fruit" + id, items[0], items[1]);
        return items;
    }

    // the names in the platform's grid
    private static Locator names(Locator form) {
        return form.locator("td[lsfusion-container='PROPERTY(name)']");
    }

    private void reload() {
        page.reload();
        page.locator("[lsfusion-container='System.root']").waitFor();
    }
}
