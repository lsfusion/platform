package lsfusion.tests;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

// the web client follows the user's language: its own texts, not a stale locale cookie (#1103), and the separators of
// the numbers put into its editors (#2037)
public class UiLocaleIT extends UiTest {

    private static final String PASSWORD = "uiLocalePassword1";
    private static final String FOLDER = "UiLocale.uiLocale", FORM = "UiLocale.uiLocaleDates";

    private String permutations; // the war's compiled scripts, each with the locale and the browser it is for

    @Before
    public void russianInTheWar() {
        APIResponse mappings = page.context().request().get(webClient() + "/main/compilation-mappings.txt");
        assertEquals(mappings.text(), 200, mappings.status());
        permutations = mappings.text();
        Assume.assumeTrue("the war has no Russian permutation", permutations.contains("locale ru"));
    }

    private String login(String language) throws Exception {
        String login = "uiLocale" + System.nanoTime();
        exec("UiLocale.uiLocaleUser", login, PASSWORD, language);
        page.navigate(webClient() + "/login");
        page.locator("#username").fill(login);
        page.locator("#password").fill(PASSWORD);
        page.locator("#login-form [type=submit]").click();
        root();
        return login;
    }

    private void root() {
        page.locator("[lsfusion-container='System.root']").waitFor();
    }

    private void datePicker(String today) {
        Locator form = open(FOLDER, FORM);
        form.locator("[lsfusion-container='PROPERTY(uiLocaleDate())'] input").click();
        assertThat(page.locator(".daterangepicker .ranges li >> visible=true").first()).hasText(today);
        page.keyboard().press("Escape");
        close(form);
    }

    @Test
    public void languageChangedOnTheServer() throws Exception {
        String login = login("en");
        datePicker("Today");

        exec("UiLocale.uiLocaleLanguage", login, "ru");
        page.reload();
        root();
        datePicker("Сегодня");
    }

    @Test
    public void languageInCapitals() throws Exception {
        String login = login("en");
        exec("UiLocale.uiLocaleLanguage", login, "RU");
        page.reload();
        root();
        datePicker("Сегодня");
    }

    // several languages share one compiled script (the locales main.gwt.xml collapses), which takes the texts of the
    // user's language as it starts: each of them shows its own (#2042)
    @Test
    public void languagesOfOneScript() throws Exception {
        Set<List<String>> scripts = scripts("es");
        assertFalse("the war has no Spanish script", scripts.isEmpty());
        assertEquals(scripts, scripts("pt"));

        String login = login("es");
        datePicker("Hoy");

        exec("UiLocale.uiLocaleLanguage", login, "pt");
        page.reload();
        root();
        datePicker("Hoje");
    }

    // each script with the browser it is for: languages share a script where a browser gets the same one for them
    private Set<List<String>> scripts(String language) {
        Set<List<String>> scripts = new HashSet<>();
        for (String permutation : permutations.split("\n\n")) {
            List<String> script = new ArrayList<>(Arrays.asList(permutation.split("\n")));
            if (script.remove("locale " + language))
                scripts.add(script);
        }
        return scripts;
    }

    @Test
    public void anonymousAfterLogout() throws Exception {
        login("ru");
        datePicker("Сегодня");

        page.navigate(webClient() + "/logout");
        page.navigate(webClient() + "/main");
        root();
        datePicker("Today");
    }

    // in a locale with ',' as the decimal separator a '.' typed, pasted or put in by the browser is taken for the decimal
    // separator by the editor of a number with a pattern, which has an input mask, rather than dropped with the digits
    // after it going into the integer part (#2037). The value committed is shown with the two decimals of the pattern,
    // the text being edited is not
    @Test
    public void dotAsDecimalSeparator() throws Exception {
        login("ru");
        page.context().grantPermissions(Arrays.asList("clipboard-read", "clipboard-write"));
        Locator form = open(FOLDER, "UiLocale.uiLocaleNumbers");
        Locator amount = form.locator("[lsfusion-container='PROPERTY(uiLocaleAmount())'] input");

        amount.dblclick();
        idle();
        amount.pressSequentially("33.9");
        press(amount, "Enter");
        assertThat(amount).hasValue("33,90");

        paste(amount, "12.5");
        assertThat(amount).hasValue("12,50");

        paste(amount, "1,234.5"); // both separators: the last one is the decimal one
        assertThat(amount).hasValue(Pattern.compile("1\\s234,50"));

        paste(amount, "1 250,50."); // a full stop after the number separates nothing
        assertThat(amount).hasValue(Pattern.compile("1\\s250,50"));

        amount.dblclick();
        amount.fill("7.5"); // as the browser's autofill puts a text in, at once
        press(amount, "Enter");
        assertThat(amount).hasValue("7,50");
        close(form);
    }

    // a pattern without decimals has no decimal separator to take a '.' for: it is grouping there, as before (#2037)
    @Test
    public void dotInPatternWithoutDecimals() throws Exception {
        login("ru");
        page.context().grantPermissions(Arrays.asList("clipboard-read", "clipboard-write"));
        Locator form = open(FOLDER, "UiLocale.uiLocaleNumbers");
        Locator whole = form.locator("[lsfusion-container='PROPERTY(uiLocaleWhole())'] input");

        paste(whole, "1.234");
        assertThat(whole).hasValue(Pattern.compile("1\\s234"));
        close(form);
    }

    // a text pasted into the editor in place of its value, and committed
    private void paste(Locator input, String text) {
        input.dblclick();
        input.selectText();
        page.evaluate("text => navigator.clipboard.writeText(text)", text);
        press(input, "Control+V");
        press(input, "Enter");
    }
}
