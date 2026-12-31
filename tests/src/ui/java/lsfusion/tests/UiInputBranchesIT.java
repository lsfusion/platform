package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// what a text input suggests when its list has a condition: alone, and in the branches of an IF, where the branch that is
// executed gives the list
public class UiInputBranchesIT extends UiTest {

    // a list with a condition that is the same for every value in one branch, a WHERE by the value in the other: each branch
    // keeps its own
    @Test
    public void aConditionInEachBranch() throws Exception {
        String name = seed("test");
        Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesConditions");
        suggests(form, "host", name, "first " + name, "second " + name);
        close(form);

        name = seed("live");
        form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesConditions");
        suggests(form, "host", name, "first " + name);
        close(form);
    }

    // a list over two parameters with a WHERE by one of them
    @Test
    public void aConditionByOneOfTwoParameters() throws Exception {
        String name = seed("test");
        Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesAliases");
        suggests(form, "alias", name, "first alias 1 " + name, "first alias 2 " + name);
        close(form);
    }

    // the values of a name no other attempt has: what a failed attempt saved stays in the database for its rerun
    private String seed(String mode) throws Exception {
        String name = String.valueOf(System.nanoTime());
        exec("UiInputBranches.uiInputBranchesSeed", name, mode);
        return name;
    }

    // the input of a value being edited: one the server starts the editing of is drawn as a text before
    private static Locator editor(Locator form, String property) {
        Locator value = form.locator("[lsfusion-container='PROPERTY(" + property + ")']");
        value.click();
        return value.locator("input");
    }

    // the values suggested for a search text, in any order, or the message that there are none; the editing is cancelled
    // then
    private void suggests(Locator form, String property, String text, String... values) {
        Locator input = editor(form, property);
        Locator popup = page.locator(".lsf-dropdown:visible"), suggestions = popup.locator("li.dropdown-item");
        assertThat(popup).isVisible(); // of the text the value had
        input.selectText();
        input.pressSequentially(text); // the search follows the keys, a fill() has none
        for (String value : values)
            assertThat(suggestions.filter(new Locator.FilterOptions().setHasText(value))).hasCount(1);
        if (values.length == 0)
            assertThat(popup).containsText("Nothing found");
        assertThat(suggestions).hasCount(values.length);
        press(input, "Escape");
    }
}
