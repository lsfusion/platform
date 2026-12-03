package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// the state of a form (UiFormState.lsf, its view in UiFormState.js), as the form's controller's state() gives it: the
// same whoever draws the form
public class UiFormStateIT extends UiTest {

    private static final String FOLDER = "UiFormState.uiFs";

    // the form's controller its action Keep was given, its state read anew each time, and that state's groups
    private final View kept = new View("const form = window.uiFsForm, s = form && form.state(), i = s && s.groups.i, n = s && s.groups.n;",
            "!!form", "the form's state is ", "window.uiFsForm && window.uiFsForm.state()");
    // a form drawn by the platform and the same form with its rows and its tree drawn by a React view have one state:
    // their groups - their columns, rows, cells, current rows, sortings, filters and filter groups -, their tree and
    // their properties of the form level; only the views the platform's table may switch to are the platform's alone
    @Test
    public void theStateIsTheSameWhoeverDrawsTheForm() throws Exception {
        String[] items = seed();
        String platform = state("UiFormState.uiFsPlatform", items), react = state("UiFormState.uiFsReact", items);
        assertEquals(platform, react);
        assertTrue(platform, platform.contains("\"rows\":[{\"key\":"));
    }

    // a form opened, its rows and nodes there, and its controller kept: its action Keep given it
    private Locator keep(String name, String[] items) {
        Locator form = open(FOLDER, name);
        if (name.endsWith("React"))
            assertThat(form.locator(".ui-fs-rows")).hasText("3 rows, 2 nodes");
        else
            assertThat(cell(form, "name", items[2])).isVisible();
        page.evaluate("() => { delete window.uiFsForm; }");
        action(form, "uiFsKeep").click();
        kept.drawn();
        return form;
    }

    // ... and its state as JSON - its properties, its groups but the views a platform's table may switch to, and its
    // trees -, and the form closed again
    private String state(String name, String[] items) {
        Locator form = keep(name, items);
        String state = (String) kept.value("JSON.stringify({properties: s.properties, groups: s.groups, trees: s.trees},"
                + " (field, value) => field === 'listView' || field === 'listViews' ? undefined : value)");
        close(form);
        return state;
    }

    // three items shown from now on, under names no other attempt has - what a failed attempt saved stays in the
    // database for its rerun -: the first of qty 5, the second of qty 20 under the first in the tree, the third of qty 7
    private static String[] seed() throws Exception {
        long id = System.nanoTime();
        String[] items = {"A " + id, "B " + id, "C " + id};
        exec("UiFormState.uiFsSeed", items[0], items[1], items[2]);
        return items;
    }
}
