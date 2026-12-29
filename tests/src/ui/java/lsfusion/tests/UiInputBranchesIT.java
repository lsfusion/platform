package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// what a text input suggests when its list is read over no parameters or over two, or has a condition: alone, and in the
// branches of an IF or an OVERRIDE, where the branch that is executed gives the list; and what an object is picked from in
// such branches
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

    // a list over two parameters with a WHERE by one of them, and such lists in the branches
    @Test
    public void aConditionByOneOfTwoParameters() throws Exception {
        String name = seed("test");
        Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesAliases");
        suggests(form, "alias", name, "first alias 1 " + name, "first alias 2 " + name);
        suggests(form, "either", name, "first alias 1 " + name, "second alias 1 " + name);
        close(form);

        name = seed("live");
        form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesAliases");
        suggests(form, "either", name, "first " + name);
        close(form);
    }

    // an object picked by its id in one branch and by its code in the other: the selection drawn for it has the numbers of
    // the branch
    @Test
    public void numbersOfDifferentKinds() throws Exception {
        seed("live");
        Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesPicking");
        Locator code = form.locator("[lsfusion-container='PROPERTY(code)']");
        assertThat(code).containsText("7001");
        assertThat(code).containsText("7002");
        close(form);
    }

    // an object picked from a list that is empty in one branch: the selection drawn for it has the objects of the branch
    @Test
    public void aListEmptyInABranch() throws Exception {
        for (String mode : new String[]{"test", "live"}) {
            String name = seed(mode);
            Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesPicking");
            assertThat(form.locator("[lsfusion-container='PROPERTY(code)']")).containsText(Pattern.compile("\\d")); // the selections are drawn
            Locator allowed = form.locator("[lsfusion-container='PROPERTY(allowed)']");
            if (mode.equals("test"))
                assertThat(allowed).not().containsText("first " + name);
            else
                assertThat(allowed).containsText("first " + name);
            close(form);
        }
    }

    // the form of a property that is one of two others without parameters opens, and the value suggested, and changed, is
    // the one of the branch shown
    @Test
    public void aSettingOfTwoValues() throws Exception {
        for (String mode : new String[]{"test", "live"}) {
            String name = seed(mode);
            Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesSetting");
            suggests(form, "host", name, mode + " host " + name);

            Locator input = editor(form, "host");
            input.fill("changed " + name);
            press(input, "Enter");
            form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
            check("UiInputBranches.uiInputBranchesCheckHosts", (mode.equals("test") ? "changed " : "test host ") + name,
                  (mode.equals("live") ? "changed " : "live host ") + name);
            close(form);
        }
    }

    // the same of a host with one for all as its default - a value of one parameter or of none -, of values of two
    // parameters, which the branches may have in different orders, of lists by parameters of different classes, one of them
    // told only by the condition of its branch, and of a list of strings beside one of numbers, also with a list that is
    // always empty between them
    @Test
    public void valuesOfDifferentParameters() throws Exception {
        for (String mode : new String[]{"test", "live"}) {
            String name = seed(mode);
            Locator form = open("UiInputBranches.uiInputBranches", "UiInputBranches.uiInputBranchesServers");
            // the change of a server's host is the one of its own host, the default being shown or not
            if (mode.equals("test"))
                suggests(form, "serverHost", name, "own host " + name);
            else
                suggests(form, "serverHost", name);
            suggests(form, "link", name, mode + " link " + name);
            suggests(form, "mixedLink", name, (mode.equals("test") ? "test link " : "turned link ") + name);
            if (mode.equals("test")) {
                suggests(form, "mixed", name, "number " + name);
                suggests(form, "given", name, name);
            } else {
                suggests(form, "mixed", name, "first " + name, "second " + name);
                suggests(form, "given", name, "first " + name, "second " + name);
            }
            suggests(form, "quantity", name, (mode.equals("live") ? "number " : "") + name);
            suggests(form, "empty", name, (mode.equals("live") ? "number " : "") + name);
            close(form);
        }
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
