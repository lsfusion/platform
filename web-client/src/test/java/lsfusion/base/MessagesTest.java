package lsfusion.base;

import com.google.gwt.i18n.rebind.MessageFormatParser;
import lsfusion.http.Fakes;
import org.apache.commons.text.StringEscapeUtils;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.servlet.http.HttpServletRequest;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.net.URISyntaxException;
import java.text.ParseException;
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
import static org.junit.Assert.assertNotNull;

// The texts of every language against the English ones, the base, and against what is made of them: the pages' texts
// and the GWT client's (#2045)
public class MessagesTest {

    private static final String PAGES = "ServerMessages";
    private static final String CLIENT = "lsfusion.gwt.client.ClientMessages";

    private static final Pattern ARGUMENT = Pattern.compile("\\{(\\d+)}");
    // an argument of a page's text with a format, {0,number}: it takes a value of its kind only, and what a caller
    // passes the texts do not tell. No text has one, and the checks here do not read one
    private static final Pattern FORMATTED = Pattern.compile("\\{\\d+,");

    // a key a language lacks is shown in English there; a key only a language has is read by nobody
    @Test
    public void languagesHaveTheKeysOfTheBase() throws URISyntaxException {
        List<String> problems = new ArrayList<>();
        for (String name : new String[]{PAGES, CLIENT}) {
            ResourceBundle base = LocalizeUtils.getBundle(name, Locale.ROOT);
            for (Locale language : languages(name)) {
                PropertyResourceBundle bundle = (PropertyResourceBundle) LocalizeUtils.getBundle(name, language);
                for (String key : new TreeSet<>(bundle.keySet())) // the language's keys and the base's
                    if (!base.containsKey(key))
                        problems.add(name(name, language) + " " + key + ": not in the base");
                    else if (bundle.handleGetObject(key) == null)
                        problems.add(name(name, language) + " " + key + ": no text");
            }
        }
        assertEquals("", String.join("\n", problems));
    }

    // GWT compiles the client for the locales its module sets, English - the base - among them. A language that has
    // texts and is not set there gets the client in English, and so does a locale set there that has none
    @Test
    public void theClientIsCompiledForTheLanguagesOfItsTexts() throws Exception {
        SortedSet<String> languages = new TreeSet<>();
        for (Locale language : languages(CLIENT))
            languages.add(language.equals(Locale.ROOT) ? "en" : language.toLanguageTag());

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        NodeList properties = factory.newDocumentBuilder().parse(MessagesTest.class.getResourceAsStream("/lsfusion/gwt/main.gwt.xml")).getElementsByTagName("set-property");
        String locales = null;
        for (int i = 0; i < properties.getLength(); i++) {
            Element property = (Element) properties.item(i);
            if (property.getAttribute("name").equals("locale"))
                locales = property.getAttribute("value"); // set again, the property is what it is set to last
        }
        assertNotNull("the module sets no locales", locales);
        assertEquals(languages, new TreeSet<>(Arrays.asList(locales.split(","))));
    }

    // an argument a text leaves out is not shown; for one the base does not have nothing is passed, and GWT does not
    // compile a text that has it
    @Test
    public void textsHaveTheArgumentsOfTheBase() throws URISyntaxException {
        checkTexts((name, language, key, text, baseArguments) -> name.equals(PAGES) && FORMATTED.matcher(text).find() ? "an argument with a format in " + text :
                arguments(name, text).equals(baseArguments) ? null : "the arguments of " + text + " are not the base's, " + baseArguments);
    }

    // a page's text goes through MessageFormat only when it is read with parameters, and it is exactly the texts with
    // arguments that are; the GWT compiler reads every text of the client as such a pattern. There a lone apostrophe
    // opens a quote: it is not shown, nor is an argument after it filled in, and a quote left open GWT does not
    // compile - an apostrophe is written doubled. A page's text without arguments is shown as it is written, a
    // doubled apostrophe twice
    @Test
    public void textsAreShownAsWritten() throws URISyntaxException {
        checkTexts((name, language, key, text, baseArguments) -> {
            String expected = text.replace("''", "'"), shown;
            if (name.equals(CLIENT))
                shown = compiled(text);
            else {
                HttpServletRequest request = Fakes.fake(HttpServletRequest.class, (method, args) -> language); // asked for its locale only
                SortedSet<Integer> arguments = arguments(name, text);
                arguments.addAll(baseArguments);
                Object[] params = new Object[baseArguments.isEmpty() ? 0 : arguments.last() + 1];
                for (int argument : arguments)
                    if (argument < params.length) {
                        params[argument] = "value " + argument; // a value of its own: none is left out or put into the place of another
                        expected = expected.replace("{" + argument + "}", "value " + argument);
                    }
                shown = ServerMessages.getString(request, key, params);
            }
            return shown.equals(expected) ? null : "written as " + text + ", shown as " + shown;
        });
    }

    // what the GWT compiler makes of a text, an argument left as it is written
    private static String compiled(String text) {
        try {
            StringBuilder compiled = new StringBuilder();
            for (MessageFormatParser.TemplateChunk chunk : MessageFormatParser.parse(text))
                compiled.append(chunk.isLiteral() ? StringEscapeUtils.unescapeJava(chunk.getString()) : chunk.getString()); // a literal is parsed into Java source
            return compiled.toString();
        } catch (ParseException e) {
            return "a compile error, " + e.getMessage();
        }
    }

    private interface Check {
        String problem(String name, Locale language, String key, String text, SortedSet<Integer> baseArguments);
    }

    // the texts each language has of its own, the base's too
    private static void checkTexts(Check check) throws URISyntaxException {
        List<String> problems = new ArrayList<>();
        for (String name : new String[]{PAGES, CLIENT}) {
            ResourceBundle base = LocalizeUtils.getBundle(name, Locale.ROOT);
            for (Locale language : languages(name)) {
                PropertyResourceBundle bundle = (PropertyResourceBundle) LocalizeUtils.getBundle(name, language);
                for (String key : new TreeSet<>(base.keySet())) {
                    String text = (String) bundle.handleGetObject(key);
                    String problem = text == null ? null : check.problem(name, language, key, text, arguments(name, base.getString(key)));
                    if (problem != null)
                        problems.add(name(name, language) + " " + key + ": " + problem);
                }
            }
        }
        assertEquals("", String.join("\n", problems));
    }

    // the client's as GWT reads them, with a format or without; of a text GWT does not compile, none, which
    // textsAreShownAsWritten tells of
    private static SortedSet<Integer> arguments(String name, String text) {
        SortedSet<Integer> arguments = new TreeSet<>();
        if (name.equals(CLIENT)) {
            try {
                for (MessageFormatParser.TemplateChunk chunk : MessageFormatParser.parse(text))
                    if (chunk instanceof MessageFormatParser.ArgumentChunk)
                        arguments.add(((MessageFormatParser.ArgumentChunk) chunk).getArgumentNumber());
            } catch (ParseException ignored) {
            }
        } else {
            Matcher matcher = ARGUMENT.matcher(text);
            while (matcher.find())
                arguments.add(Integer.valueOf(matcher.group(1)));
        }
        return arguments;
    }

    // the base and every language the bundle has a file of
    private static List<Locale> languages(String name) throws URISyntaxException {
        List<Locale> languages = new ArrayList<>();
        languages.add(Locale.ROOT);
        File base = new File(MessagesTest.class.getResource("/" + name.replace('.', '/') + ".properties").toURI());
        Pattern file = Pattern.compile(base.getName().replace(".properties", "") + "_(\\w+)\\.properties");
        String[] files = base.getParentFile().list();
        Arrays.sort(files);
        for (String fileName : files) {
            Matcher matcher = file.matcher(fileName);
            if (matcher.matches())
                languages.add(Locale.forLanguageTag(matcher.group(1).replace('_', '-')));
        }
        return languages;
    }

    private static String name(String name, Locale language) {
        return name.substring(name.lastIndexOf('.') + 1) + (language.equals(Locale.ROOT) ? "" : "_" + language);
    }
}
