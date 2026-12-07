package lsfusion.server.logics;

import lsfusion.base.LocalizeUtils;
import lsfusion.server.logics.scripted.LocalizedStringOutsideServer;
import lsfusion.server.physics.dev.i18n.DefaultLocalizer;
import lsfusion.server.physics.dev.i18n.LocalizedString;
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

// The texts of every language against the English ones, the base, and against what the server makes of them (#2045)
public class ServerResourceBundleTest {

    private static final String BUNDLE = "ServerResourceBundle";

    private static final Pattern ARGUMENT = Pattern.compile("\\{(\\d+)}");
    // an argument with a format, {0,number}: a localized string fills in none, it shows one as it is written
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
        checkTexts((language, key, text, baseArguments) -> FORMATTED.matcher(text).find() ? "an argument with a format in " + text :
                arguments(text).equals(baseArguments) ? null : "the arguments of " + text + " are not the base's, " + baseArguments);
    }

    // the server reads a text as a localized string, and with parameters as a formatted one, which doubles the
    // apostrophes itself before MessageFormat gets the text: an apostrophe is written once, with arguments or without,
    // and a doubled one is shown twice
    @Test
    public void textsAreShownAsWritten() throws URISyntaxException, ReflectiveOperationException {
        LocalizedString.Localizer localizer = new DefaultLocalizer();
        LocalizedStringOutsideServer.setCachesDisabled(true); // the test makes localized strings itself
        try {
            checkTexts((language, key, text, baseArguments) -> {
                String expected = text.replace("''", "'");
                LocalizedString string;
                if (baseArguments.isEmpty())
                    string = LocalizedString.create("{" + key + "}");
                else {
                    SortedSet<Integer> arguments = arguments(text);
                    arguments.addAll(baseArguments);
                    Object[] params = new Object[arguments.last() + 1];
                    for (int argument = 0; argument < params.length; argument++) {
                        params[argument] = "value " + argument; // a value of its own: none is left out or put into the place of another
                        expected = expected.replace("{" + argument + "}", "value " + argument);
                    }
                    string = LocalizedString.createFormatted("{" + key + "}", params);
                }
                String shown = string.getString(language, localizer);
                return shown.equals(expected) ? null : "written as " + text + ", shown as " + shown;
            });
        } finally {
            LocalizedStringOutsideServer.setCachesDisabled(false);
        }
    }


    private interface Check {
        String problem(Locale language, String key, String text, SortedSet<Integer> baseArguments);
    }

    // the texts each language has of its own, the base's too
    private static void checkTexts(Check check) throws URISyntaxException {
        List<String> problems = new ArrayList<>();
        ResourceBundle base = LocalizeUtils.getBundle(BUNDLE, Locale.ROOT);
        for (Locale language : languages()) {
            PropertyResourceBundle bundle = (PropertyResourceBundle) LocalizeUtils.getBundle(BUNDLE, language);
            for (String key : new TreeSet<>(base.keySet())) {
                String text = (String) bundle.handleGetObject(key);
                String problem = text == null ? null : check.problem(language, key, text, arguments(base.getString(key)));
                if (problem != null)
                    problems.add(name(language) + " " + key + ": " + problem);
            }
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
        String[] names = new File(ServerResourceBundle.class.getResource("/" + BUNDLE + ".properties").toURI()).getParentFile().list();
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
