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
}
