package lsfusion.base;

import org.junit.Test;

import java.io.File;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;

// The texts of every language against the English ones, the base, and against what ApiResourceBundle makes of them
// (#2045)
public class ApiResourceBundleTest {

    private static final String BUNDLE = "ApiResourceBundle";

    private static final Pattern ARGUMENT = Pattern.compile("\\{(\\d+)}");
    // an argument with a format, {0,number}: it takes a value of its kind only, and what a caller passes the texts do not
    // tell. No text has one, and the checks here do not read one
    private static final Pattern FORMATTED = Pattern.compile("\\{\\d+,");

    // a key a language lacks is shown in English there; a key only a language has is read by nobody
    @Test
    public void languagesHaveTheKeysOfTheBase() throws URISyntaxException {
        List<String> problems = new ArrayList<>();
        ResourceBundle base = LocalizeUtils.getBundle(BUNDLE, Locale.ROOT);
        for (Locale language : languages()) {
            PropertyResourceBundle bundle = (PropertyResourceBundle) LocalizeUtils.getBundle(BUNDLE, language);
            for (String key : new TreeSet<>(bundle.keySet())) // the language's keys and the base's
                if (!base.containsKey(key))
                    problems.add(name(language) + " " + key + ": not in the base");
                else if (bundle.handleGetObject(key) == null)
                    problems.add(name(language) + " " + key + ": no text");
        }
        assertEquals("", String.join("\n", problems));
    }

    // an argument a text leaves out is not shown; for one the base does not have nothing is passed
    @Test
    public void textsHaveTheArgumentsOfTheBase() throws URISyntaxException {
        checkTexts((key, text, baseArguments) -> FORMATTED.matcher(text).find() ? "an argument with a format in " + text :
                arguments(text).equals(baseArguments) ? null : "the arguments of " + text + " are not the base's, " + baseArguments);
    }

    // a text goes through MessageFormat only when its caller passes parameters, and callers pass them exactly to the
    // texts with arguments. There a lone apostrophe opens a quote: it is not shown, nor is an argument after it filled
    // in - an apostrophe is written doubled. A text without arguments is shown as it is written, a doubled apostrophe
    // twice
    @Test
    public void textsAreShownAsWritten() throws URISyntaxException {
        checkTexts((key, text, baseArguments) -> {
            String expected = text.replace("''", "'"), shown;
            if (baseArguments.isEmpty())
                shown = ApiResourceBundle.getString(key);
            else {
                SortedSet<Integer> arguments = arguments(text);
                arguments.addAll(baseArguments);
                Object[] params = new Object[arguments.last() + 1];
                for (int argument : arguments) {
                    params[argument] = "value " + argument; // a value of its own: none is left out or put into the place of another
                    expected = expected.replace("{" + argument + "}", "value " + argument);
                }
                shown = ApiResourceBundle.getString(key, params);
            }
            return shown.equals(expected) ? null : "written as " + text + ", shown as " + shown;
        });
    }

    private interface Check {
        String problem(String key, String text, SortedSet<Integer> baseArguments);
    }

    // the texts each language has of its own, the base's too
    private static void checkTexts(Check check) throws URISyntaxException {
        List<String> problems = new ArrayList<>();
        ResourceBundle base = LocalizeUtils.getBundle(BUNDLE, Locale.ROOT);
        Locale defaultLocale = Locale.getDefault(), display = Locale.getDefault(Locale.Category.DISPLAY), format = Locale.getDefault(Locale.Category.FORMAT);
        try {
            for (Locale language : languages()) {
                Locale.setDefault(language); // the language ApiResourceBundle answers in
                PropertyResourceBundle bundle = (PropertyResourceBundle) LocalizeUtils.getBundle(BUNDLE, language);
                for (String key : new TreeSet<>(base.keySet())) {
                    String text = (String) bundle.handleGetObject(key);
                    String problem = text == null ? null : check.problem(key, text, arguments(base.getString(key)));
                    if (problem != null)
                        problems.add(name(language) + " " + key + ": " + problem);
                }
            }
        } finally {
            Locale.setDefault(defaultLocale); // the default of each category with it, which a machine may have set apart
            Locale.setDefault(Locale.Category.DISPLAY, display);
            Locale.setDefault(Locale.Category.FORMAT, format);
        }
        assertEquals("", String.join("\n", problems));
    }

    private static SortedSet<Integer> arguments(String text) {
        SortedSet<Integer> arguments = new TreeSet<>();
        Matcher matcher = ARGUMENT.matcher(text);
        while (matcher.find())
            arguments.add(Integer.valueOf(matcher.group(1)));
        return arguments;
    }

    // the base and every language the bundle has a file of
    private static List<Locale> languages() throws URISyntaxException {
        List<Locale> languages = new ArrayList<>();
        languages.add(Locale.ROOT);
        Pattern file = Pattern.compile(BUNDLE + "_(\\w+)\\.properties");
        String[] names = new File(LocalizeUtils.class.getResource("/" + BUNDLE + ".properties").toURI()).getParentFile().list();
        Arrays.sort(names);
        for (String name : names) {
            Matcher matcher = file.matcher(name);
            if (matcher.matches())
                languages.add(Locale.forLanguageTag(matcher.group(1).replace('_', '-')));
        }
        return languages;
    }

    private static String name(Locale language) {
        return BUNDLE + (language.equals(Locale.ROOT) ? "" : "_" + language);
    }
}
