package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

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
}
