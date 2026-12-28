package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// the platform's tree (UiTree.lsf)
public class UiTreeIT extends UiTest {

    // a double click on a tree's node unfolds it
    @Test
    public void expandNode() throws Exception {
        long id = System.nanoTime(); // unique : the node of a failed attempt stays in the database for its rerun
        String category = "Category " + id, item = "Item " + id;
        exec("UiTree.uiTreeSeed", category, item);

        Locator form = open("UiTree.uiTree", "UiTree.uiTreeItems");
        // a mouse down on another row's node only selects the row (DataGrid.onCellBefore), a double click opens it
        cell(form, "uiTreeCategoryName(c)", category).dblclick();
        cell(form, "uiTreeItemName(i)", item).waitFor();
        close(form);
    }

    // a column whose message for its regexp a property gives, while its regexp is the design's, is drawn: the tree
    // read the message among the regexps the form sent, of which there were none
    @Test
    public void aRegexpMessageGivenByAPropertyIsDrawn() throws Exception {
        long id = System.nanoTime();
        String category = "Category " + id, item = "Item " + id;
        exec("UiTree.uiTreeSeed", category, item);

        Locator form = open("UiTree.uiTree", "UiTree.uiTreeMessages");
        cell(form, "uiTreeCategoryName(c)", category).dblclick();
        cell(form, "uiTreeItemName(i)", item).waitFor();
        close(form);
    }

    // a tree draws as many columns as its last group has properties, a property of a group above in the column of the
    // last group's one in its place: a property past them, which has no column, is changed by a call of the form's
    // controller, with no cell to show it loading in
    @Test
    public void aPropertyOfAGroupAbovePastTheColumnsIsChanged() throws Exception {
        long id = System.nanoTime();
        String category = "Category " + id, item = "Item " + id;
        exec("UiTree.uiTreeSeed", category, item);

        Locator form = open("UiTree.uiTree", "UiTree.uiTreeNotes");
        click(cell(form, "category", category));
        page.evaluate("() => { window.uiTreeKeep = controller => { window.uiTreeForm = controller; }; }");
        action(form, "uiTreeKeep").click();
        page.waitForFunction("() => !!window.uiTreeForm");

        String row = row(form, "category", category).getAttribute("lsfusion-row");
        assertEquals("changed", page.evaluate("async row => { try { await window.uiTreeForm.changeProperty('c.note', row, 'noted'); return 'changed'; }"
                + " catch (e) { return String(e && e.message || e); } }", row));
        assertThat(form.locator("[lsfusion-container='PROPERTY(shownNote)'] input")).hasValue("noted");

        action(form, "formCancel").click();
        answerDialog("Do you really want to undo changes?", "Yes");
        close(form);
    }

    // ... and made the current property by the server, with no column to focus: the form goes on to the next property
    // the server activates, which it focuses
    @Test
    public void aPropertyOfAGroupAbovePastTheColumnsIsActivated() throws Exception {
        long id = System.nanoTime();
        exec("UiTree.uiTreeSeed", "Category " + id, "Item " + id);

        Locator form = open("UiTree.uiTree", "UiTree.uiTreeNotes");
        action(form, "uiTreeActivateNote").click();
        page.waitForFunction("() => !!document.activeElement && !!document.activeElement.closest(\"[lsfusion-container='PROPERTY(shownNote)']\")");
        close(form);
    }

    // a text pasted into a cell of a tree runs the property's change for the cell's row, of the upper group and of the
    // lower one, and into a panel's for the current row, where the change asks for no input too: the request named the
    // column alone, and the server looked for the row as in a list, which a tree is not
    @Test
    public void aTextPastedIntoACellChangesItsRow() throws Exception {
        long id = System.nanoTime();
        String first = "Category 1 " + id, second = "Category 2 " + id, item = "Item 2 " + id;
        exec("UiTree.uiTreeSeed", first, "Item 1 " + id);
        exec("UiTree.uiTreeSeed", second, item);

        Locator form = open("UiTree.uiTree", "UiTree.uiTreePaste");
        String name = "[lsfusion-container='PROPERTY(uiTreeChanged())']";
        Locator changed = form.locator(name + ".panel-renderer-value, " + name + " .panel-renderer-value");
        for (String category : new String[] {first, second}) { // one of the two at least is not the tree's first row
            click(cell(form, "category", category));
            pasteInto(page.locator(":focus"), "pasted");
            assertThat(changed).hasText(category);
        }
        form.locator("[lsfusion-container='PROPERTY(shownCategory)'] .panel-renderer-value").focus();
        pasteInto(page.locator(":focus"), "pasted");
        assertThat(changed).hasText("shown " + second);

        row(form, "category", second).locator("[__tree_node]").dblclick();
        click(cell(form, "item", item));
        pasteInto(page.locator(":focus"), "pasted");
        assertThat(changed).hasText(item);
        close(form);
    }
}
