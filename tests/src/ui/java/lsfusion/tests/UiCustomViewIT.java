package lsfusion.tests;

import com.microsoft.playwright.ElementHandle;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.junit.Test;

import java.util.List;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

// what a custom view's controller does (UiCustomView.lsf, its views in UiCustomView.js): the places of a React view
// that can hold no view - one outside the page, a second one of a row's editor -, a value a React view gives a member,
// the calls to the server a React view makes through the form's controller, a custom cell renderer's controller, the
// React components a property's and a group's CUSTOM name, and the controller an INTERNAL CLIENT action of a form and
// of the navigator gives the JS function it runs
public class UiCustomViewIT extends UiTest {

    private static final String FOLDER = "UiCustomView.uiCustomView";

    // the place a React view renders first for a child the platform draws is in a node it never puts in the page: once
    // the render is over, the place gives the child up, saying so on the console, and the place in the page takes it
    // (#1756)
    @Test
    public void aPlaceOutsideThePageGivesItsChildUp() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewStray");
        Locator live = form.locator(".ui-custom-view-live");
        assertThat(live.locator("[lsfusion-container='PROPERTY(uiCustomViewNote())']")).isVisible();
        assertThat(live.locator(".lsf-view-error")).hasCount(0);
        close(form);
    }

    // two places of the platform's editor of one row: the first keeps it and the second says so, and once the view
    // takes the first one away the second gets the editor (#1754)
    @Test
    public void theSecondPlaceOfARowsEditorTakesItOnceTheFirstGoes() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewRows");
        Locator row = form.locator(".ui-custom-view-row").filter(new Locator.FilterOptions().setHasText(items[0]));
        Locator first = row.locator(".ui-custom-view-first"), second = row.locator(".ui-custom-view-second");
        assertThat(first).hasText("1");
        place("twice");
        assertThat(second.locator(".lsf-view-error"))
                .hasText("lsFusion: 'i.uiCustomViewQuantity' is already placed by another <Platform>");
        assertThat(first).hasText("1");

        place("second");
        assertThat(first).hasCount(0);
        assertThat(second.locator(".lsf-view-error")).hasCount(0);
        assertThat(second).hasText("1");
        close(form);
    }

    // a 0 a view gives the member of an integer property is 0, not NULL - a JS 0 held as an object reads as null in the
    // client's Java: the view is given 0 back once the change is answered, its cell no longer loading - the value the
    // change shows at once is the view's own -, and 0 is what the form saves
    @Test
    public void aZeroAViewGivesIsZero() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewQuantities");
        Locator row = form.locator(".ui-custom-view-quantity-row").filter(new Locator.FilterOptions().setHasText(items[0]));
        Locator quantity = row.locator(".ui-custom-view-quantity");
        assertThat(quantity).hasText("number 1");
        row.locator(".ui-custom-view-zero").click();
        assertThat(quantity).hasText("number 0");
        Locator save = form.locator("button[lsfusion-container='PROPERTY(formApply())']");
        assertThat(save).isEnabled(); // the server has the change
        save.click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[0], "0");
        close(form);
    }

    // the calls a React view makes to the server through the form's controller resolve to what the server answers, of
    // its type - eval to the RETURN of its script, exec to the RETURN of the action, evalAction and change to nothing -
    // and run in the form's session, a change seen by the calls after it and by the form; a call that fails is rejected
    // with its error
    @Test
    public void aViewsCallsToTheServer() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        Locator results = form.locator(".ui-custom-view-results li");
        call(form, "eval");
        assertThat(results).hasText(new String[] {"eval: number 42"});
        call(form, "evalAction");
        call(form, "read");
        assertThat(results).hasText(new String[] {"eval: number 42", "evalAction: undefined undefined", "read: number 5"});
        assertThat(value(form, "uiCustomViewCount")).hasText("5");
        call(form, "exec");
        call(form, "change");
        assertThat(results).hasText(new String[] {"eval: number 42", "evalAction: undefined undefined", "read: number 5",
                "exec: number 8", "change: undefined undefined"});
        assertThat(value(form, "uiCustomViewCount")).hasText("9");
        call(form, "broken");
        call(form, "missing");
        assertThat(results).hasText(new Pattern[] {Pattern.compile("^eval: number 42$"),
                Pattern.compile("^evalAction: undefined undefined$"), Pattern.compile("^read: number 5$"),
                Pattern.compile("^exec: number 8$"), Pattern.compile("^change: undefined undefined$"),
                Pattern.compile("^broken rejected: .+"), Pattern.compile("^missing rejected: .+")});
        close(form);
    }

    // a call made through the controller of a form the server has closed throws nothing: the promise it returns is
    // rejected - Form is closed - and does not hang. A close the client only foresees, taking the form off the page as
    // an action that may close it is clicked, is not that yet: the server may refuse it, so a call made the moment the
    // form's element goes - a view's input committed as the form goes - is sent and runs after the close's request, on
    // the form the user gets back as on the one that closes
    @Test
    public void aCallOfAClosedFormIsRejected() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});
        page.evaluate("() => window.uiCustomViewCalls.form.evalAction('UiCustomView.uiCustomViewKeep() <- TRUE;')");
        Locator tryClose = form.locator("button[lsfusion-container='PROPERTY(uiCustomViewTryClose())']");

        callAsTheFormGoes("controller.form.change('uiCustomViewCount', 7)");
        tryClose.click();
        assertEquals("resolved", goneCall());
        assertThat(form).isVisible();
        assertThat(value(form, "uiCustomViewCount")).hasText("7");

        callAsTheFormGoes("controller.form.change('uiCustomViewCount', 8)");
        tryClose.click();
        assertEquals("resolved", goneCall());
        assertThat(form).hasCount(0);
        assertEquals("Form is closed", page.evaluate("() => window.uiCustomViewCalls.form.eval('run() { RETURN 1; }')"
                + ".then(() => 'resolved', error => error.message)"));
    }

    // a close asked while the client foresees one - a view's member running a close action as the view is unmounted,
    // while the form is being taken out of its window - is not foreseen again: the server refusing the first close and
    // taking the second, the form the first answer puts back goes with the second, as a form the server closes does
    @Test
    public void aCloseAskedWhileOneIsForeseenClosesTheForm() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});
        page.evaluate("() => window.uiCustomViewCalls.form.evalAction('UiCustomView.uiCustomViewKeep() <- TRUE;')");

        page.evaluate("() => { window.uiCustomViewGoneCall = undefined; window.uiCustomViewUnmounted = controller =>"
                + " controller.uiCustomViewClose.exec().then(() => { window.uiCustomViewGoneCall = 'resolved'; },"
                + " error => { window.uiCustomViewGoneCall = error.message; }); }");
        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewTryClose())']").click();
        assertEquals("resolved", goneCall());
        assertThat(form).hasCount(0);
    }

    // a call through the view's controller - `controller` in it - made the moment the form's element leaves the page,
    // what came of it - resolved, or the message it was rejected with - read by goneCall
    private void callAsTheFormGoes(String call) {
        page.evaluate("() => { window.uiCustomViewGoneCall = undefined;"
                + " const form = document.querySelector(\"[lsfusion-form='UiCustomView.uiCustomViewCalls']\"),"
                + " controller = window.uiCustomViewCalls;"
                + " const observer = new MutationObserver(() => { if (!form.isConnected) { observer.disconnect();"
                + " " + call + ".then(() => { window.uiCustomViewGoneCall = 'resolved'; },"
                + " error => { window.uiCustomViewGoneCall = error.message; }); } });"
                + " observer.observe(document.body, {childList: true, subtree: true}); }");
    }
    private String goneCall() {
        return (String) page.waitForFunction("() => window.uiCustomViewGoneCall", null,
                new Page.WaitForFunctionOptions().setTimeout(10_000)).jsonValue();
    }

    // the JS function an INTERNAL CLIENT action runs is given the action's parameters and the form's controller: what
    // it returns is the action's answer (TO), and a change it makes through the controller - one that declares the
    // callbacks, run asynchronously - is the form's, made in its session; the client function after it in the action
    // runs once the function says it is done, the change over, and it is given both callbacks
    @Test
    public void aClientActionIsGivenTheFormsController() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewClient");
        Locator answer = value(form, "uiCustomViewAnswer");
        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewOnClient())']").click();
        assertThat(answer).hasText("42, with a controller");
        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewThroughServer())']").click();
        assertThat(answer).hasText("the server says 63");
        assertEquals("after the change, given function function", page.waitForFunction(
                "() => window.uiCustomViewAfterServerSaw", null, new Page.WaitForFunctionOptions().setTimeout(10_000)).jsonValue());
        close(form);
    }

    // the JS function an INTERNAL CLIENT action of the navigator runs is given the navigator's controller, which calls
    // the server as a form's does: a script it evaluates resolves to its RETURN, and an action it runs by name runs
    @Test
    public void aClientActionOfTheNavigatorIsGivenItsController() throws Exception {
        seed();
        open(FOLDER, "UiCustomView.uiCustomViewFromNavigator");
        check("UiCustomView.uiCustomViewCheckNavigatorMarks", "navigator number 42");
    }

    // a script whose RETURN has a parameter left free answers with a value for each value of the parameter: the call
    // resolves to all of them, each with its name - an array, whatever their number -, where a result without
    // parameters is its value. It resolved to the first of the values, the others dropped without a sign
    @Test
    public void aResultWithParametersResolvesToEveryValue() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});

        String quantity = "UiCustomView.uiCustomViewShownQuantity(STRING[50] name)";
        assertEquals("[{\"name\":\"" + items[0] + "\",\"value\":1},{\"name\":\"" + items[1] + "\",\"value\":2}]",
                formEval("RETURN " + quantity + ";"));
        assertEquals("[{\"name\":\"" + items[1] + "\",\"value\":2}]",
                formEval("RETURN " + quantity + " IF UiCustomView.uiCustomViewShownQuantity(name) = 2;"));
        assertEquals("[]", formEval("RETURN " + quantity + " IF UiCustomView.uiCustomViewShownQuantity(name) = 3;"));
        assertEquals("2", formEval("RETURN UiCustomView.uiCustomViewShownQuantity('" + items[1] + "');"));
    }

    // what a script evaluated through the calls form's controller resolves to, as JSON, results in the order of their names
    private String formEval(String body) {
        return (String) page.evaluate("script => window.uiCustomViewCalls.form.eval(script).then(value => JSON.stringify("
                + "Array.isArray(value) ? value.slice().sort((a, b) => a.name < b.name ? -1 : 1) : value))", "run() { " + body + " }");
    }

    // ... and so does a call of the navigator's controller
    @Test
    public void aResultWithParametersResolvesToEveryValueInTheNavigator() throws Exception {
        String[] items = seed();
        open(FOLDER, "UiCustomView.uiCustomViewResultsFromNavigator");
        check("UiCustomView.uiCustomViewCheckNavigatorMarks", items[0] + " = 1 and " + items[1] + " = 2");
    }

    // a date is taken back as the Date it is projected as, and as a string too: the one a date input of the class has
    // for its value - a date, a time, a date and time, to the minute -, which the class reads as it
    // reads its own inputs'. A string with a time zone, a time or a date and time given for a date, one that names a day
    // no month has, and one of a time past the day's last minute is refused, with the shapes a date is given in. It was
    // read as a Date whatever it was, and failed as one; 24:00 moment took for the next day's start (no issue: what the
    // test holds)
    @Test
    public void aDateIsTakenBackAsItsISOString() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});

        String are = "RETURN TRUE IF UiCustomView.uiCustomViewDate() = %s AND UiCustomView.uiCustomViewTime() = %s AND UiCustomView.uiCustomViewDateTime() = %s;";
        changeTimes("'2026-02-28'", "'10:30'", "'2026-02-28T10:30'");
        assertEquals("true", formEval(String.format(are, "2026_02_28", "10:30", "2026_02_28_10:30")));
        changeTimes("new Date(2026, 1, 27)", "'23:59'", "new Date(2026, 1, 27, 9, 5)");
        assertEquals("true", formEval(String.format(are, "2026_02_27", "23:59", "2026_02_27_09:05")));

        for (String none : new String[] {"'28.02.2026'", "'2026-02-30'", "'2026-02-30T10:30:00'", "'2026-02-28T10:30:00'", "'2026-02-28T10:30:00.000Z'", "'10:30'", "'2026-13-01'", "'5'", "''", "5"}) {
            String refusal = changeRefused("uiCustomViewDate", none);
            assertTrue(refusal, refusal.endsWith(" is not a date: a date is given as a Date, or as its ISO string, '2026-11-15'"));
        }
        String refusal = changeRefused("uiCustomViewTime", "'24:00'");
        assertTrue(refusal, refusal.endsWith(" is not a time: a time is given as a Date, or as its ISO string, '10:30:15.250', '10:30:15' or '10:30'"));
        refusal = changeRefused("uiCustomViewDateTime", "'2026-02-27T24:00:00'");
        assertTrue(refusal, refusal.contains(" is not a date and time: a date and time is given as a Date, or as its ISO string, "));
        assertEquals("true", formEval(String.format(are, "2026_02_27", "23:59", "2026_02_27_09:05")));
    }

    // the refusal of a change of a property of the calls form to what a JS expression gives, 'changed' where it is changed
    private String changeRefused(String property, String value) {
        return (String) page.evaluate("() => { try { window.uiCustomViewCalls.form.changeProperty('" + property + "', " + value + ");"
                + " return 'changed'; } catch (e) { return e.message; } }");
    }

    // the three time properties of the calls form, each changed to what a JS expression gives
    private void changeTimes(String date, String time, String dateTime) {
        page.evaluate("() => { const form = window.uiCustomViewCalls.form; return form.changeProperty('uiCustomViewDate', " + date + ")"
                + ".then(() => form.changeProperty('uiCustomViewTime', " + time + ")).then(() => form.changeProperty('uiCustomViewDateTime', " + dateTime + ")).then(() => null); }");
    }

    // an argument reaches the server as JS has it - a number, a boolean, a string, an object told apart: false is a
    // value and not none, a number is the number it is - a big one too -, an object and an array are JSON data. A
    // string given for a number is the number it holds, as an http request's parameter is (#2001), so an object's id
    // may be given as a key read out of data.<group>.keys, which is a string; a string that holds no number is rejected
    @Test
    public void anArgumentOfACallIsWhatJsGave() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});

        String next = "run(INTEGER i) { RETURN i + 1; }";
        assertEquals("22", evalWith(next, "21"));
        assertEquals("22", evalWith(next, "'21'"));
        String string = evalWith(next, "'abc'");
        assertTrue(string, string.startsWith("rejected: "));
        String id = formEval("NEW i = UiCustomView.UiCustomViewItem { UiCustomView.uiCustomViewQuantity(i) <- 7; RETURN LONG(i); }");
        assertEquals("7", evalWith("run(UiCustomView.UiCustomViewItem i) { RETURN UiCustomView.uiCustomViewQuantity(i); }", "'" + id + "'"));
        assertEquals("\"-b\"", evalWith("run(STRING a, INTEGER b) { RETURN (IF a THEN 'a' ELSE '-') + (IF b THEN 'b' ELSE '-'); }", "null, 1"));

        assertEquals("false", evalWith("run(TBOOLEAN t) { RETURN t; }", "false"));
        // a logical's text read as an http request's - "false" was TRUE, a TBOOLEAN's "true" FALSE -, a number
        // approximated, 0 as FALSE - it was TRUE -, another text refused
        String logical = "run(BOOLEAN b) { RETURN IF b THEN 'yes' ELSE 'no'; }";
        assertEquals("\"no\"", evalWith(logical, "'false'"));
        assertEquals("\"yes\"", evalWith(logical, "'true'"));
        assertEquals("\"no\"", evalWith(logical, "0"));
        assertEquals("\"yes\"", evalWith(logical, "1"));
        assertEquals("true", evalWith("run(TBOOLEAN t) { RETURN t; }", "'true'"));
        String yes = evalWith(logical, "'yes'");
        assertTrue(yes, yes.startsWith("rejected: ") && yes.contains("'yes' is not a logical"));
        String nan = evalWith(logical, "NaN"); // it was TRUE
        assertTrue(nan, nan.startsWith("rejected: ") && nan.contains("'NaN' is not a logical"));
        String same = "run(STRING s) { RETURN s; }";
        assertEquals("\"false\"", evalWith(same, "false"));
        assertEquals("\"1000000000000000128\"", evalWith("run(LONG l) { RETURN STRING(l); }", "1000000000000000128")); // not its shortest decimal

        assertEquals("{\"a\":1}", evalWith("run(JSON j) { RETURN j; }", "{a: 1}"));
        assertEquals("[1,\"\u0451\"]", evalWith("run(JSON j) { RETURN j; }", "[1, '\u0451']"));
        assertEquals("\"{\\\"a\\\":1}\"", evalWith(same, "{a: 1}")); // the text of it, as it is written
    }

    // a file is given to a call as it is given to an MCP tool: a string is the file's text - the text of a JSON file
    // too, a string being no object -, and an object describes the file, with its name and extension, by its text or
    // by its bytes in base64
    @Test
    public void aFileIsGivenToACallAsItsTextOrAsAnObject() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});

        String content = "run(FILE f) { RETURN STRING(f); }";
        assertEquals("\"a;b\"", evalWith(content, "'a;b'"));
        assertEquals("\"{\\\"a\\\":1}\"", evalWith(content, "'{\"a\":1}'"));
        assertEquals("\"bytes\"", evalWith(content, "{base64: btoa('bytes')}"));
        assertEquals("\"a;b\"", evalWith(content, "{text: 'a;b', extension: 'csv'}"));
        String link = evalWith("run(NAMEDFILE f) { RETURN f; }", "{text: 'named', fileName: 'note.txt'}");
        assertTrue(link, link.contains("note.txt"));
        String unknown = evalWith(content, "{content: 'x'}");
        assertTrue(unknown, unknown.startsWith("rejected: ") && unknown.contains("unknown field `content`"));
    }

    // what a script evaluated through the calls form's controller with the arguments given, as JS writes them, resolves
    // to, as JSON, or is rejected with
    private String evalWith(String script, String arguments) {
        return (String) page.evaluate("script => window.uiCustomViewCalls.form.eval(script, " + arguments + ").then("
                + "value => value === undefined ? 'undefined' : JSON.stringify(value), error => 'rejected: ' + error.message)", script);
    }

    // a call made as the MCP eval tool's - controller.mcp.eval, exec and evalAction: its arguments are the tool's
    // params, bound as an http request's are, and it resolves with what the tool answers - every result, and the
    // status
    @Test
    public void aCallMadeAsTheMcpToolsTakesItsParamsAndGivesItsAnswer() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});

        String next = "run(INTEGER i) { RETURN i + 1; }";
        String same = "run(STRING s) { RETURN s; }";
        String answer = "answer => [answer.status].concat(answer.results.map(entry => typeof entry.value + ' ' + entry.value)).join(', ')";
        assertEquals("200, string 22", resultOf("controller.mcp.eval(script, 21)", next, answer));
        assertEquals("200, string 22", resultOf("controller.mcp.eval(script, '21')", next, answer)); // the string of a number is the number
        assertEquals("200, string {\"a\":1}", resultOf("controller.mcp.eval(script, {a: 1})", same, answer)); // JSON data is its text
        assertEquals("200, string a;b", resultOf("controller.mcp.eval(script, {text: 'a;b'})", same, answer)); // a file whatever the class
        assertEquals("200, string x", resultOf("controller.mcp.eval(script, [1, 'two'], 'x')", // an array is one param, JSON data
                "run(STRING a, STRING b) { RETURN b IF a = '[1,\"two\"]'; }", answer));
        assertEquals("200", resultOf("controller.mcp.eval(script)", "run() { }", answer)); // no result is no entry
        String fraction = resultOf("controller.mcp.eval(script, 21.5)", next, answer);
        assertTrue(fraction, fraction.startsWith("rejected: "));
        // the status is the call's: the form's session keeps no status of a call before
        assertEquals("404, string x", resultOf("controller.mcp.eval(script)", "run() { statusHttpTo() <- 404; RETURN 'x'; }", answer));
        assertEquals("200, string 22", resultOf("controller.mcp.eval(script, 21)", next, answer));
        // ... nor a header: a Content-Type sets the charset a result is written in, and JSON data that is no UTF-8 text is bytes
        String text = "answer => 'text' in answer.results[0]";
        assertEquals("false", resultOf("controller.mcp.eval(script, {a: 1})", "run(JSON j) { headersTo('Content-Type') <- 'application/json; charset=UTF-16'; RETURN j; }", text));
        assertEquals("true", resultOf("controller.mcp.eval(script, {a: 1})", "run(JSON j) { RETURN j; }", text));
        // an action run by name, and a body of one
        assertEquals("a text", resultOf("controller.mcp.exec(script)", "UiCustomView.uiCustomViewTextFile", "answer => answer.results[0].text"));
        assertEquals("200, string 22", resultOf("controller.mcp.evalAction(script, '21')", "RETURN INTEGER($1) + 1;", answer));
        // ... its parameters given no value named in the answer's note as the body has them
        assertEquals("`params` has no value for `$2` - NULL in the action, which takes `params` in the order of its parameters",
                resultOf("controller.mcp.evalAction(script, '21')", "RETURN INTEGER($1) + INTEGER($2);", "answer => answer.note"));
    }

    // a file in the answer of a call made as the MCP eval tool's is what the tool gives for a file: its name, extension,
    // type and size with its text, the bytes of a small binary in base64, or a link to a bigger one, which gives the
    // file. An ordinary call's file is the link it was
    @Test
    public void aFileOfACallMadeAsTheMcpToolsIsWhatTheToolGives() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCalls");
        call(form, "eval");
        assertThat(form.locator(".ui-custom-view-results li")).hasText(new String[] {"eval: number 42"});

        String text = "run() { RETURN TEXTFILE('a text'); }";
        String mcp = "controller.mcp";
        assertEquals("file file.txt txt 6 a text", resultOf(mcp + ".eval(script)", text,
                fileOf("file => [file.type, file.fileName, file.extension, file.size, file.text].join(' ')")));
        assertEquals("file pdf application/pdf 5 a PDF", resultOf(mcp + ".eval(script)", "run() { RETURN PDFFILE(FILE('a PDF')); }",
                fileOf("file => [file.type, file.extension, file.mimeType, file.size, atob(file.base64)].join(' ')")));
        // a content longer than the 64 KiB one piece of a serialized string holds - a text, a binary in base64
        String sized = fileOf("file => [file.extension, file.size, 'text' in file ? file.text.length : atob(file.base64).length].join(' ')");
        assertEquals("txt 70000 70000", resultOf(mcp + ".eval(script, 'x'.repeat(70000))", "run(TEXT t) { RETURN TEXTFILE(t); }", sized));
        assertEquals("pdf 50000 50000", resultOf(mcp + ".eval(script, 'x'.repeat(50000))", "run(TEXT t) { RETURN PDFFILE(FILE(t)); }", sized));
        // too big to be in the answer, the file is a link in it
        assertEquals("file pdf 70000 false false 200 70000", resultOf(mcp + ".eval(script, 'x'.repeat(70000))", "run(TEXT t) { RETURN PDFFILE(FILE(t)); }",
                fileOf("file => fetch(file.url).then(response => response.arrayBuffer().then(got =>"
                        + " [file.type, file.extension, file.size, 'text' in file, 'base64' in file, response.status, got.byteLength].join(' ')))")));
        // ... beside a content longer than that piece: the text the link is in goes in pieces too
        assertEquals("pdf 70000 200 70000, txt 70000 70000", resultOf(mcp + ".eval(script, {text: 'x'.repeat(70000), fileName: 'big.txt'},"
                        + " {base64: btoa('x'.repeat(70000)), fileName: 'scan.pdf'})",
                "run(NAMEDFILE a, NAMEDFILE b) { LOCAL g = NAMEDFILE (INTEGER); g(1) <- a; g(2) <- b; RETURN g(INTEGER i); }",
                "answer => Promise.all(answer.results.map(file => 'text' in file ? [file.extension, file.size, file.text.length].join(' ')"
                        + " : fetch(file.url).then(response => response.arrayBuffer().then(got =>"
                        + " [file.extension, file.size, response.status, got.byteLength].join(' '))))).then(files => files.sort().join(', '))"));
        // the content is named as a file given to a call is, so what came out is a parameter of the next call as it is
        assertEquals("txt 6 a text", resultOf(mcp + ".eval(\"" + text + "\").then(answer => " + mcp + ".eval(script, answer.results[0]))",
                "run(FILE f) { RETURN f; }", fileOf("file => [file.extension, file.size, file.text].join(' ')")));

        assertEquals("string true", resultOf("controller.eval(script)", text, "value => typeof value + ' ' + /[.]txt/.test(value)"));
    }

    // the JS function that reads the one result of a tool's answer by `read`
    private static String fileOf(String read) {
        return "answer => (" + read + ")(answer.results[0])";
    }

    // what a call of the calls form's controller - `controller` in it, `script` what it is given - resolves to, read by
    // the JS function, or is rejected with
    private String resultOf(String call, String script, String read) {
        return String.valueOf(page.evaluate("script => { const controller = window.uiCustomViewCalls.form; return " + call + ".then(" + read
                + ", error => 'rejected: ' + error.message); }", script));
    }

    // ... and so does a call of the navigator's controller
    @Test
    public void aCallMadeAsTheMcpToolsGivesItsAnswerInTheNavigator() throws Exception {
        seed();
        open(FOLDER, "UiCustomView.uiCustomViewFileFromNavigator");
        check("UiCustomView.uiCustomViewCheckNavigatorMarks", "file txt a text");
    }

    // a custom cell renderer changes its property through its controller - the server has the value, which the form
    // shows in a property of its own - and reaches the form's controller from there, whose call resolves to what the
    // server answers
    @Test
    public void aCustomCellRendererChangesItsPropertyAndCallsTheServer() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCell");
        Locator field = form.locator(".ui-custom-view-cell-field");
        field.fill("typed");
        field.blur();
        assertThat(value(form, "uiCustomViewCellEcho")).hasText("typed");
        form.locator(".ui-custom-view-cell-exec").click();
        assertThat(form.locator(".ui-custom-view-cell-result")).hasText("exec: number 8");
        close(form);
    }

    // a custom cell renderer is given the options of its own row's change, in a row that is not the current one too: the
    // request named the column alone, and the server took the current row's
    @Test
    public void aCustomCellRendererGetsTheOptionsOfItsRow() throws Exception {
        String[] items = seed();
        String id = items[0].substring(items[0].indexOf(' ') + 1); // both names have it
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCellOptions");
        Locator cells = form.locator("tr[lsfusion-row] .ui-custom-view-options");
        assertThat(cells).hasText(new String[] {"1", "2"});
        assertThat(row(form, "uiCustomViewName(i)", items[0])).hasClass(Pattern.compile("table-active"));
        for (int i = 0; i < items.length; i++)
            assertEquals(items[i], cells.nth(i).evaluate("(cell, text) => new Promise((resolve, reject) => cell.testController.getValues(text,"
                    + " answer => { if (!answer.more) resolve(answer.data.map(option => option.rawString).join()); }, () => reject(new Error('no options'))))", id));
        close(form);
    }

    // a property's CUSTOM that is a React component: the platform draws each cell with it, and the component's
    // controller changes the cell it stands in - a row of the grid that is not the current one, the current item on
    // the panel, the one value of a property of no group -, while its host is out of the page too, and names no row.
    // READONLYIF is the server's to refuse, as with a classic render function. A cell the form hides is unmounted, and
    // a call through the controller it had is refused while the form hides the property
    @Test
    public void reactCustomCellsUseTheirOwnKeysAndUnmountWhenHidden() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactCells");
        Locator cells = form.locator(".data-grid-cell .ui-custom-react-cell");
        assertThat(cells).hasText(new String[] {"1", "2"});
        assertThat(cells.first()).isDisabled();
        assertEquals(NOT_ALLOWED, cells.first().evaluate("button => button.testController.change(99).then(() => 'not rejected', e => e.message)"));
        assertThat(cells.first()).hasText("1");
        cells.nth(1).evaluate("button => {"
                + "const host = button.closest('lsfusion-react-cell');"
                + "const parent = host.parentNode, next = host.nextSibling;"
                + "host.remove();"
                + "try { return button.testController.change(12); }"
                + "finally { parent.insertBefore(host, next); }"
                + "}");
        assertThat(cells).hasText(new String[] {"1", "12"});
        String noRow = "takes no row and no column: the component draws one cell, and this is that cell's controller";
        assertEquals("controller.change(): " + noRow, // a 0 is a row given too
                cells.nth(1).evaluate("button => { try { button.testController.change(5, 0); } catch (e) { return e.message; } }"));
        assertEquals("controller.getValues(): " + noRow,
                cells.nth(1).evaluate("button => { try { button.testController.getValues('1', {row: {}}); } catch (e) { return e.message; } }"));

        value(form, "uiCustomViewCount").locator(".ui-custom-react-cell").click();
        assertThat(value(form, "uiCustomViewCountEcho")).hasText("10");
        assertThat(cells.first()).isEnabled();
        assertThat(cells.first()).hasText("1");

        form.getByText(items[1], new Locator.GetByTextOptions().setExact(true)).click();
        form.locator(".panel-renderer-value .ui-custom-react-cell")
                .filter(new Locator.FilterOptions().setHasText("12")).click();
        assertThat(cells).hasText(new String[] {"1", "22"});

        page.evaluate("() => { window.uiCustomViewReleasedCell = null; }");
        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewToggleCells())']").click();
        assertThat(cells).hasCount(0);
        page.waitForFunction("() => !!window.uiCustomViewReleasedCell");
        assertEquals("controller.change(): 'uiCustomViewQuantity' is not shown by the form now"
                        + " (its entry is hidden), so it has nobody to change it for",
                page.evaluate("() => { try { window.uiCustomViewReleasedCell.change(99); } catch (e) { return e.message; } }"));

        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewToggleCells())']").click();
        assertThat(cells).hasText(new String[] {"1", "22"});
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[0], "1");
        check("UiCustomView.uiCustomViewCheckQuantity", items[1], "22");
        close(form);
    }

    // a grid hands its cells other rows as they are sorted: the component of a cell stays mounted, with its state and
    // the controller it was first given, which changes the row the cell shows now. The row a grid sizes its columns by
    // draws no component
    @Test
    public void reactCustomCellsKeepTheirComponentsWhenRowsMove() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactCells");
        Locator cells = form.locator(".data-grid-cell .ui-custom-react-cell");
        assertThat(cells).hasText(new String[] {"1", "2"});
        Locator sizingRow = form.locator(".data-grid-column-row").first();
        assertThat(sizingRow).isAttached();
        assertThat(sizingRow.locator(".ui-custom-react-cell")).hasCount(0);
        String firstInstance = cells.first().getAttribute("data-instance");
        String secondInstance = cells.last().getAttribute("data-instance");

        form.locator("th[lsfusion-container='PROPERTY(uiCustomViewName(i))']:visible").dblclick();
        assertThat(cells).hasText(new String[] {"2", "1"});
        assertThat(cells.first()).hasAttribute("data-instance", firstInstance);
        assertThat(cells.last()).hasAttribute("data-instance", secondInstance);
        assertThat(cells.first()).hasAttribute("data-matching-context", "true");
        assertThat(cells.last()).hasAttribute("data-matching-context", "true");
        assertThat(cells.first()).hasAttribute("data-stable-controller", "true");
        assertThat(cells.last()).hasAttribute("data-stable-controller", "true");

        cells.first().click();
        assertThat(cells).hasText(new String[] {"12", "1"});
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[0], "1");
        check("UiCustomView.uiCustomViewCheckQuantity", items[1], "12");
        close(form);
    }

    // a group's CUSTOM that is a React component: it draws the group as a view that draws its grid is given it - the
    // rows by their keys, each cell with its value and whether it can be changed, the properties' names and captions,
    // the group's OPTIONS -, and changes the current object and a row's value through the group's member, the row
    // named by itself or by its key; the grid switched to the table and back draws it again
    @Test
    public void reactCustomGroupIsGivenTheGroupAsAViewAndSwitchesViews() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactGroup");
        Locator cards = form.locator(".ui-custom-cards");
        assertThat(cards).containsText("Cards");
        assertThat(cards).hasAttribute("data-properties", "uiCustomViewName,uiCustomViewQuantity,uiCustomViewBump");
        Locator rows = cards.locator(".ui-custom-card");
        assertThat(rows).hasCount(2);
        Locator second = rows.nth(1);
        assertThat(second).hasAttribute("data-name-read-only", "true");
        assertThat(second.locator(".ui-custom-card-quantity")).hasAttribute("title", "Quantity");
        // what no view of the platform's draws reaches the component too: the column's comment and its default value
        assertThat(cards).hasAttribute("data-comment", "pcs");
        assertThat(cards).hasAttribute("data-default", "pcs");
        second.getByText(items[1]).click();
        assertThat(second).hasAttribute("data-current", "true");
        second.locator(".ui-custom-card-quantity").click();
        assertThat(second.locator(".ui-custom-card-quantity")).hasText("12");
        assertThat(rows.first().locator(".ui-custom-card-quantity")).hasText("1");

        form.locator("[title='Table']").click();
        assertThat(cards).hasCount(0);
        form.locator("[title='Custom view']").click();
        assertThat(cards).containsText("Cards");
        assertThat(rows.nth(1).locator(".ui-custom-card-quantity")).hasText("12");

        // the key of an action of the rows runs it for the current row, as where a view draws the grid
        rows.first().getByText(items[0]).click();
        assertThat(rows.first()).hasAttribute("data-current", "true");
        page.keyboard().press("F9");
        assertThat(rows.first().locator(".ui-custom-card-quantity")).hasText("101");

        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[0], "101");
        check("UiCustomView.uiCustomViewCheckQuantity", items[1], "12");
        close(form);
    }

    // the component of a group's CUSTOM is drawn in an element that fills the place of the table whatever it draws, and
    // scrolls what does not fit there: the rows scroll in a box of the view's own, and nothing overflows the table's box
    // (where it would cover the page size message under the element)
    @Test
    public void reactCustomGroupFillsThePlaceOfTheTable() throws Exception {
        int count = 100;
        exec("UiCustomView.uiCustomViewSeedCards", "Card " + System.nanoTime(), String.valueOf(count));
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactGroup");
        Locator cards = form.locator(".ui-custom-cards");
        assertThat(cards.locator(".ui-custom-card")).hasCount(count);
        assertTrue("the element the component is drawn in fills the place of the table",
                (Boolean) cards.evaluate("c => Math.abs(c.parentElement.offsetHeight - c.closest('.table-container').clientHeight) <= 1"));
        assertTrue("the rows scroll in that element, as useSeekOnScroll finds a box that scrolls them",
                (Boolean) cards.evaluate("c => { const e = c.parentElement; return getComputedStyle(e).overflowY === 'auto' && e.scrollHeight > e.clientHeight; }"));
        assertTrue("nothing overflows the table's box",
                (Boolean) cards.evaluate("c => { const t = c.closest('.table-container'); return t.scrollHeight <= t.clientHeight + 1 && t.scrollTop === 0; }"));
        close(form);
    }

    // ... and the keys that scroll scroll that element, as a container scrolls with the focus inside it: the focus that
    // comes to the table - a click on what the component draws that takes no focus, Tab - goes on to the element, and
    // stays in the table as the toolbar switches its views; the focus a button the component draws takes stays on it
    @Test
    public void reactCustomGroupScrollsWithTheKeys() throws Exception {
        int count = 100;
        exec("UiCustomView.uiCustomViewSeedCards", "Card " + System.nanoTime(), String.valueOf(count));
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactGroup");
        Locator cards = form.locator(".ui-custom-cards");
        assertThat(cards.locator(".ui-custom-card")).hasCount(count);
        ElementHandle element = cards.evaluateHandle("c => c.parentElement").asElement();

        Locator card = cards.locator(".ui-custom-card").nth(1);
        card.click(new Locator.ClickOptions().setPosition(card.boundingBox().width - 5, 5)); // its part with no button
        page.waitForFunction("e => document.activeElement === e", element);
        page.keyboard().press("PageDown");
        page.waitForFunction("e => e.scrollTop > 0", element);
        page.keyboard().press("Home");
        page.waitForFunction("e => e.scrollTop === 0", element);

        // out of the table with Shift+Tab - from the element to the table's box, its Tab stop, and on - and in with Tab
        ElementHandle box = cards.evaluateHandle("c => c.closest('.table-container')").asElement();
        page.keyboard().press("Shift+Tab");
        page.keyboard().press("Shift+Tab");
        page.waitForFunction("t => !t.contains(document.activeElement)", box);
        page.keyboard().press("Tab");
        page.waitForFunction("e => document.activeElement === e", element);
        page.keyboard().press("End");
        page.waitForFunction("e => e.scrollTop > 0 && e.scrollTop >= e.scrollHeight - e.clientHeight - 1", element);

        form.locator("[title='Table']").click();
        assertThat(cards).hasCount(0);
        assertThat(form.locator(cellSelector("uiCustomViewName(i)")).first()).isVisible(); // the grid drawn
        page.waitForFunction("t => t.contains(document.activeElement)", box);
        form.locator("[title='Custom view']").click();
        assertThat(cards.locator(".ui-custom-card")).hasCount(count);
        element = cards.evaluateHandle("c => c.parentElement").asElement();
        page.waitForFunction("e => document.activeElement === e", element);
        page.keyboard().press("PageDown");
        page.waitForFunction("e => e.scrollTop > 0", element);

        page.evaluate("() => document.activeElement.blur()");
        Locator button = card.locator("button").first();
        button.evaluate("b => b.focus()"); // one focus() - the locator's focuses twice
        assertTrue("the focus a button the component draws takes stays on it", (Boolean) button.evaluate("b => document.activeElement === b"));
        close(form);
    }

    // ... and is that size as the component is mounted: in a window, which draws the component as it is attached, when
    // the toolbar switches the table back to it
    @Test
    public void reactCustomGroupIsMountedInThePlaceOfTheTable() throws Exception {
        int count = 100;
        exec("UiCustomView.uiCustomViewSeedCards", "Card " + System.nanoTime(), String.valueOf(count));
        open(FOLDER, "UiCustomView.uiCustomViewReactGroupWindow");
        Locator form = form("UiCustomView.uiCustomViewReactGroup");
        Locator cards = form.locator(".ui-custom-cards");
        assertThat(cards.locator(".ui-custom-card")).hasCount(count);
        form.locator("[title='Table']").click();
        assertThat(cards).hasCount(0);
        form.locator("[title='Custom view']").click();
        assertThat(cards.locator(".ui-custom-card")).hasCount(count);
        Object mounted = page.evaluate("() => window.uiCustomViewCardsMounted");
        assertTrue("the component, mounted, measured " + mounted + " for the place of the table",
                (Boolean) cards.evaluate("c => Math.abs(window.uiCustomViewCardsMounted - c.closest('.table-container').clientHeight) <= 1"));
        close(form);
    }

    // ... and what the component focuses as it is mounted there keeps the focus: the toolbar switching the focused
    // table to the component passes the table's focus on to the element only when the component has taken none
    @Test
    public void reactCustomGroupKeepsTheFocusItsComponentTakesAsItIsMounted() throws Exception {
        exec("UiCustomView.uiCustomViewSeedCards", "Card " + System.nanoTime(), "3");
        open(FOLDER, "UiCustomView.uiCustomViewReactGroupFocusWindow");
        Locator form = form("UiCustomView.uiCustomViewReactGroupFocus");
        Locator field = form.locator(".ui-custom-focus-field");
        assertThat(field).hasCount(1);
        switchThroughTheTable(form, field);
        page.waitForFunction("() => document.activeElement.classList.contains('ui-custom-focus-field')");
        close(form);
    }

    // ... and where the design gives the table no size, the table grows with what the component draws: nothing scrolls
    // in the element or in the table's box. What does not fit the element goes as the table's overflowHorz / overflowVert
    // say, as in the view of any component
    @Test
    public void reactCustomGroupWithNoSizeGrowsWithItsRows() throws Exception {
        int count = 60;
        exec("UiCustomView.uiCustomViewSeedCards", "Card " + System.nanoTime(), String.valueOf(count));
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactGroupFree");
        Locator cards = form.locator(".ui-custom-cards");
        assertThat(cards.locator(".ui-custom-card")).hasCount(count);
        assertTrue("the element the component is drawn in is as high as what it draws",
                (Boolean) cards.evaluate("c => { const e = c.parentElement; return e.scrollHeight <= e.clientHeight + 1; }"));
        assertTrue("the table's box is as high as the element",
                (Boolean) cards.evaluate("c => { const t = c.closest('.table-container'); return t.scrollHeight <= t.clientHeight + 1; }"));
        assertTrue("the rows are higher than the page",
                (Boolean) cards.evaluate("c => c.offsetHeight > window.innerHeight"));
        assertEquals("the table's overflowHorz / overflowVert on the element", "clip", cards.evaluate("c => getComputedStyle(c.parentElement).overflowY"));
        close(form);
    }

    // the component of a group's CUSTOM follows what the form does to the group as a view of the form does: a property
    // it draws, activated, is the current column, and the component's handler gives the focus to its button on the
    // current card - which the form's active property then is, the blur of the button pressed taking nothing back -,
    // activated again, the column current already, takes the focus back from the button pressed; one the grid's keys
    // skip (focusable = FALSE) is not made current, and leaves the focus where it was; a row removed goes, and the row
    // beside it is the current one; the view filters the component states are read back from its data, and filter its
    // rows
    @Test
    public void reactCustomGroupFollowsTheFormsFocusRemovalAndViewFilters() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewReactGroup");
        Locator cards = form.locator(".ui-custom-cards");
        Locator rows = cards.locator(".ui-custom-card");
        assertThat(rows).hasCount(2);

        assertThat(cards).hasAttribute("data-current-column", "");
        Locator activateName = form.locator("button[lsfusion-container='PROPERTY(uiCustomViewActivateName())']");
        settled(); // the requests counted from here on
        activateName.click();
        settled();
        assertThat(activateName).isFocused();
        assertThat(cards).hasAttribute("data-current-column", "");
        Locator activate = form.locator("button[lsfusion-container='PROPERTY(uiCustomViewActivateQuantity())']");
        Locator quantity = cards.locator(".ui-custom-card[data-current='true'] .ui-custom-card-quantity");
        Locator active = form.locator("[lsfusion-container='PROPERTY(uiCustomViewQuantityActive())'] input");
        activate.click();
        assertThat(cards).hasAttribute("data-current-column", "uiCustomViewQuantity");
        assertThat(quantity).isFocused();
        settled();
        assertThat(active).isChecked();
        activate.click();
        assertThat(quantity).isFocused();
        settled();
        assertThat(active).isChecked();

        assertThat(cards).hasAttribute("data-view-filters", "0");
        rows.nth(1).getByText(items[1]).click();
        assertThat(rows.nth(1)).hasAttribute("data-current", "true");
        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewRemove(i))']").click();
        assertThat(rows).hasCount(1);
        assertThat(rows.first()).hasAttribute("data-current", "true");
        assertThat(rows.first()).containsText(items[0]);

        cards.locator(".ui-custom-cards-filter").click();
        assertThat(cards).hasAttribute("data-view-filters", "1");
        assertThat(rows).hasCount(0);
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        close(form);
    }

    // a group in CUSTOM view inside a React container: the platform draws its grid in that view with no custom = NULL
    // on it, and the container places it - the group's React component draws the rows there and changes one
    @Test
    public void reactContainerPlacesTheGridOfACustomGroup() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewPlacedGroup");
        Locator rows = form.locator(".ui-custom-cards-outer .lsf-platform .ui-custom-cards .ui-custom-card");
        assertThat(rows).hasCount(2);
        rows.nth(1).locator(".ui-custom-card-quantity").click();
        assertThat(rows.nth(1).locator(".ui-custom-card-quantity")).hasText("12");
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[1], "12");
        close(form);
    }

    // a React view places what the platform draws with a React component of a property's CUSTOM as it places the
    // platform's own editor: a row's cell in the row, the panel's value where the view puts it, each changing its own -
    // and each drawn in the tree of the view that places it, the grid's view in its container's: one root for the form
    @Test
    public void reactFormPlacesPlatformCustomPropertiesInGridAndPanel() throws Exception {
        String[] items = seed();
        countRoots();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewPlacedProperties");
        Locator rows = form.locator(".ui-custom-placed-grid .ui-custom-placed-row");
        Locator panel = form.locator(".ui-custom-placed-panel lsfusion-react-cell .ui-custom-react-cell");
        assertThat(rows).hasCount(2);
        assertThat(form.locator("lsfusion-react-cell")).hasCount(3);
        assertThat(rows.first().locator(".ui-custom-react-cell")).hasText("1");
        assertThat(rows.first().locator(".ui-custom-standard-cell")).hasText("1");
        assertThat(panel).hasAttribute("data-matching-context", "true");
        assertThat(panel).hasAttribute("data-theme", "placed");
        Locator second = rows.nth(1);
        Locator cell = second.locator(".ui-custom-react-cell");
        assertThat(cell).hasAttribute("data-matching-context", "true");
        assertThat(cell).hasAttribute("data-theme", "placed");
        assertEquals(1, roots(form));
        rows.first().getByText(items[0]).click();
        assertThat(panel).hasText("1");
        cell.click();
        assertThat(cell).hasText("12");
        assertThat(panel).hasText("1");
        second.getByText(items[1]).click();
        assertThat(second).hasAttribute("data-current", "true");
        assertThat(panel).hasText("12");
        panel.click();
        assertThat(panel).hasText("22");
        assertThat(cell).hasText("22");
        assertThat(cell).hasAttribute("data-stable-controller", "true");
        assertThat(panel).hasAttribute("data-stable-controller", "true");
        assertThat(rows.first().locator(".ui-custom-react-cell")).hasText("1");

        // the editor the platform draws in the current row takes the focus when its property is activated
        form.locator("button[lsfusion-container='PROPERTY(uiCustomViewActivateStandard())']").click();
        assertThat(rows.nth(1).locator(".ui-custom-standard-cell :focus")).hasCount(1);

        // the grid switched to the platform's table and back, again and again: the component's rows go with the editors
        // placed in them, and come back with editors of their own - one of each in a row, none left of those before
        for (int round = 0; round < 3; round++) {
            form.locator("[title='Table']").click();
            assertThat(rows).hasCount(0);
            assertThat(form.locator("td[lsfusion-container='PROPERTY(standardQuantity)']")).hasCount(2);
            form.locator("[title='Custom view']").click();
            assertThat(rows).hasCount(2);
            assertThat(rows.nth(1).locator(".ui-custom-react-cell")).hasText("22");
            assertThat(rows.nth(1).locator(".ui-custom-standard-cell")).hasText("22");
            assertThat(form.locator(".ui-custom-placed-grid .ui-custom-react-cell")).hasCount(2);
            assertThat(form.locator(".ui-custom-placed-grid .ui-custom-standard-cell")).hasCount(2);
        }

        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[0], "1");
        check("UiCustomView.uiCustomViewCheckQuantity", items[1], "22");
        close(form);
    }

    // what the platform draws with a React component inside a view a React view places is drawn in that view's tree,
    // not in a React root of its own - the cells of a table placed whole, however many, a group's CUSTOM, a container
    // with a component of its own, and what that container places in its turn, in its tree: the context the view
    // provides reaches each, each keeps its own data and controller, and the page makes one root for the form. A table
    // sorted keeps its cells' components. A component lives as its place does: taken away it is unmounted, and given
    // back it is mounted anew - unless its place is given ownRoot: then it is drawn in a root of its own, which the
    // view's context does not reach, stays mounted while it has no place, and is the same component when given back -
    // and keeps that root when its place is no longer given ownRoot. What it places itself is still drawn in its tree
    @Test
    public void reactComponentsAViewPlacesAreDrawnInItsTree() throws Exception {
        String[] items = seed();
        countRoots();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewEmbedded");
        Locator cells = form.locator(".ui-custom-embedded-table .data-grid-cell .ui-custom-react-cell");
        assertThat(cells).hasText(new String[] {"1", "2"});
        Locator cards = form.locator(".ui-custom-embedded-cards .ui-custom-cards");
        assertThat(cards.locator(".ui-custom-card")).hasCount(2);
        Locator inner = form.locator(".ui-custom-embedded-inner .ui-custom-embedded-inner-view");
        for (Locator embedded : new Locator[] {cells.first(), cells.last(), cards, inner})
            assertThat(embedded).hasAttribute("data-theme", "outer");
        Locator count = form.locator(".ui-custom-embedded-count .ui-custom-react-cell");
        assertThat(count).hasAttribute("data-theme", "inner");
        assertThat(cells.first()).hasAttribute("data-matching-context", "true");
        assertEquals(1, roots(form));

        String firstInstance = cells.first().getAttribute("data-instance");
        form.locator("th[lsfusion-container='PROPERTY(uiCustomViewName(i))']:visible").dblclick();
        assertThat(cells).hasText(new String[] {"2", "1"});
        assertThat(cells.first()).hasAttribute("data-instance", firstInstance);
        cells.first().click();
        assertThat(cells).hasText(new String[] {"12", "1"});
        cards.locator(".ui-custom-card-quantity").first().click();
        assertThat(cells).hasText(new String[] {"12", "11"});

        String innerInstance = inner.getAttribute("data-instance");
        page.evaluate("() => window.uiCustomViewEmbedded.placeInner(false)");
        assertThat(inner).hasCount(0);
        page.evaluate("() => window.uiCustomViewEmbedded.placeInner(true)");
        assertThat(inner).hasAttribute("data-theme", "outer");
        assertThat(inner).not().hasAttribute("data-instance", innerInstance);
        assertThat(count).hasAttribute("data-theme", "inner");
        assertEquals(1, roots(form));

        page.evaluate("() => window.uiCustomViewEmbedded.ownRootInner(true)");
        assertThat(inner).hasAttribute("data-theme", "none");
        String ownInstance = inner.getAttribute("data-instance");
        page.evaluate("() => window.uiCustomViewEmbedded.placeInner(false)");
        assertThat(inner).hasCount(0);
        page.evaluate("() => window.uiCustomViewEmbedded.placeInner(true)");
        assertThat(inner).hasAttribute("data-instance", ownInstance);
        page.evaluate("() => window.uiCustomViewEmbedded.ownRootInner(false)");
        assertThat(count).hasAttribute("data-theme", "inner");
        assertThat(inner).hasAttribute("data-instance", ownInstance);
        assertThat(inner).hasAttribute("data-theme", "none");
        assertEquals(2, roots(form));

        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiCustomView.uiCustomViewCheckQuantity", items[1], "12");
        check("UiCustomView.uiCustomViewCheckQuantity", items[0], "11");
        close(form);
    }

    // the nodes the page makes React roots in are kept from now on, and those of them in a form counted
    private void countRoots() {
        page.evaluate("() => { if (window.uiCustomViewRoots) return;"
                + " const create = ReactDOM.createRoot, roots = window.uiCustomViewRoots = [];"
                + " ReactDOM.createRoot = function (node) { roots.push(node); return create.apply(this, arguments); }; }");
    }
    private static int roots(Locator form) {
        return (Integer) form.evaluate("form => window.uiCustomViewRoots.filter(node => form.contains(node)).length");
    }

    // a handler of a property's component runs before the platform's handling of the cell, and can stop it, whether
    // the component is drawn in a root of its own - where no React view places it, and no context reaches it - or in
    // the tree of a view that places its table: a mouse press it stops does not make the row current. Drawn in a
    // view's tree, its events bubble through that view's own handlers around the place, and one it stops reaches none
    // of them
    @Test
    public void aReactCellStopsAnEventBeforeThePlatformHandlesIt() throws Exception {
        for (String name : new String[] {"uiCustomViewReactCells", "uiCustomViewEmbedded"}) {
            String[] items = seed();
            Locator form = open(FOLDER, "UiCustomView." + name);
            Locator cells = form.locator(".data-grid-cell .ui-custom-react-cell");
            assertThat(cells).hasCount(2);
            assertThat(cells.first()).hasAttribute("data-theme", name.equals("uiCustomViewEmbedded") ? "outer" : "none");
            Locator rows = form.locator("tr.data-grid-row")
                    .filter(new Locator.FilterOptions().setHas(page.locator(".ui-custom-react-cell")));
            Locator firstRow = rows.first(), secondRow = rows.last();
            form.getByText(items[0], new Locator.GetByTextOptions().setExact(true)).first().click();
            assertThat(firstRow).hasClass(Pattern.compile("\\btable-active\\b"));

            page.evaluate("() => { window.uiCustomViewStops = 'mousedown'; window.uiCustomViewStopped = 0; }");
            cells.last().click();
            assertThat(cells.last()).hasText("12");
            assertEquals(1, page.evaluate("() => window.uiCustomViewStopped"));
            assertThat(firstRow).hasClass(Pattern.compile("\\btable-active\\b"));

            page.evaluate("() => { window.uiCustomViewStops = null; }");
            cells.last().click();
            assertThat(cells.last()).hasText("22");
            assertThat(secondRow).hasClass(Pattern.compile("\\btable-active\\b"));

            if (name.equals("uiCustomViewEmbedded")) {
                page.evaluate("() => { window.uiCustomViewOuterKeys = 0; }");
                cells.last().press("F8");
                assertEquals(1, page.evaluate("() => window.uiCustomViewOuterKeys"));
                page.evaluate("() => { window.uiCustomViewStops = 'keydown'; }");
                cells.last().press("F8");
                assertEquals(1, page.evaluate("() => window.uiCustomViewOuterKeys"));
                page.evaluate("() => { window.uiCustomViewStops = null; }");
            }
            form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
            check("UiCustomView.uiCustomViewCheckQuantity", items[1], "22");
            close(form);
        }
    }

    // a classic render function of a group named as a component is, and not registered as one, is called as before
    @Test
    public void anUppercaseClassicCustomGroupStillUsesCallbacks() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewClassicGroup");
        assertThat(form.getByText("2 classic rows")).isVisible();
        close(form);
    }

    // a property the form hides leaves a group's custom view, and what it was drawn with leaves with it: the property
    // after it keeps its own
    @Test
    public void aCustomGroupDropsAHiddenPropertyWithItsAttributes() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewClassicGroup");
        Locator view = form.locator("[data-name-background]");
        Locator toggle = form.locator("button[lsfusion-container='PROPERTY(uiCustomViewToggleCells())']");
        assertThat(view).hasAttribute("data-marked", "true");
        assertThat(view).hasAttribute("data-name-background", "none");
        toggle.click();
        assertThat(view).hasAttribute("data-marked", "false");
        assertThat(view).hasAttribute("data-name-background", "none");
        toggle.click();
        assertThat(view).hasAttribute("data-marked", "true");
        assertThat(view).hasAttribute("data-name-background", "none");
        close(form);
    }

    // the class of a property's caption a property gives stays the property's in a group's custom view, as a
    // property before it leaves and comes back
    @Test
    public void aCustomGroupKeepsACaptionClassWithItsProperty() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewClassicGroup");
        Locator view = form.locator("[data-name-caption-class]");
        Locator toggle = form.locator("button[lsfusion-container='PROPERTY(uiCustomViewToggleCells())']");
        assertThat(view).hasAttribute("data-marked", "true");
        assertThat(view).hasAttribute("data-name-caption-class", "ui-custom-view-caption");
        toggle.click();
        assertThat(view).hasAttribute("data-marked", "false");
        assertThat(view).hasAttribute("data-name-caption-class", "ui-custom-view-caption");
        toggle.click();
        assertThat(view).hasAttribute("data-marked", "true");
        assertThat(view).hasAttribute("data-name-caption-class", "ui-custom-view-caption");
        close(form);
    }

    // a group whose component did not compile says so in the place of its table, as a container does, and the console
    // says why; the rest of the form is there - the table its toolbar switches to shows the rows
    @Test
    public void aGroupWhoseComponentDidNotCompileSaysSoInItsPlace() throws Exception {
        String[] items = seed();
        List<String> console = consoleErrors();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewBrokenGroup");
        Locator error = form.locator(".lsf-view-error");
        assertThat(error).hasText("lsFusion: 'UiCustomViewBroken' is not a registered component");
        assertThat(error).isVisible();
        assertTrue(console.toString(), console.stream().anyMatch(text -> text.contains("uiCustomViewBroken.jsx failed to compile")));
        form.locator("[title='Table']").click();
        assertThat(error).hasCount(0);
        assertThat(form.locator(cellSelector("uiCustomViewName(i)"))).hasText(items);
        close(form);
    }

    // ... and so does a property whose render function is found nowhere, in each of its cells and on the panel
    @Test
    public void aPropertyWhoseRenderFunctionIsNowhereSaysSoInItsPlace() throws Exception {
        String[] items = seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewUnknownCells");
        String error = "lsFusion: 'uiCustomViewUnknown' is not a registered component";
        Locator cells = form.locator(cellSelector("uiCustomViewQuantity(i)"));
        assertThat(cells).hasText(new String[] {error, error});
        Locator panel = form.locator(".panel-renderer-value .lsf-view-error");
        assertThat(panel).hasText(error);
        assertThat(panel).isVisible();
        assertThat(form.locator(cellSelector("uiCustomViewName(i)"))).hasText(items);
        action(form, "uiCustomViewToggleCells").click();
        assertThat(cells).hasCount(0);
        assertThat(panel).isVisible();
        close(form);
    }

    // an action on the panel is drawn by its CUSTOM alone - the form writes no caption into what it draws -, whose button
    // runs the action; one whose CUSTOM is found nowhere says so in its place, and the form works
    @Test
    public void anActionOnThePanelIsDrawnByItsCustom() throws Exception {
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewActions");
        assertThat(form.locator("[lsfusion-container='PROPERTY(classicAdd)']")).hasText("classic");
        assertThat(form.locator("[lsfusion-container='PROPERTY(reactAdd)']")).hasText("react");
        assertThat(form.locator("[lsfusion-container='PROPERTY(unknownAdd)']"))
                .hasText("lsFusion: 'uiCustomViewUnknown' is not a registered component");
        Locator buttons = form.locator(".ui-custom-action");
        buttons.nth(0).click();
        assertThat(value(form, "uiCustomViewCount")).hasText("1");
        buttons.nth(1).click();
        assertThat(value(form, "uiCustomViewCount")).hasText("2");
        close(form);
    }

    // the focus that comes to the table of a group's classic CUSTOM goes on to the element its render names, whatever
    // the render draws it comes to - a button beside that element as well, as it always did (a React CUSTOM's button
    // keeps it: reactCustomGroupScrollsWithTheKeys)
    @Test
    public void aClassicCustomGroupPassesTheTablesFocusOnToItsFocusElement() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewClassicFocus");
        Locator field = form.locator(".ui-custom-classic-focus-field");
        Locator button = form.locator(".ui-custom-classic-focus-button");
        assertThat(button).hasCount(1);
        page.evaluate("() => document.activeElement.blur()");
        button.evaluate("b => b.focus()"); // one focus() - the locator's focuses twice
        page.waitForFunction("f => document.activeElement === f", field.elementHandle());
        close(form);
    }

    // a key of the form pressed in a field a CUSTOM draws finds in the form what is typed there: the field, which gives it
    // as the focus leaves it, loses the focus before the key's action runs, and has it back - in a cell of the grid and
    // on the panel ...
    @Test
    public void aKeyFindsWhatIsTypedInACustomCell() throws Exception {
        seed();
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCellDraft");
        Locator cell = form.locator(".table-container tbody .ui-custom-draft-field").first();
        cell.click();
        typeAndTake(form, cell, "typed in the grid");
        typeAndTake(form, form.locator(".panel-renderer-value .ui-custom-draft-field"), "typed on the panel");
        close(form);
    }

    // ... and the wheel, which scrolls the table away from the row the edit is in and makes a row in sight the current
    // one, leaves what is typed to the row it was typed in
    @Test
    public void theWheelLeavesWhatIsTypedInACustomCellToItsRow() throws Exception {
        String prefix = "Card " + System.nanoTime(), text = "typed before the wheel";
        exec("UiCustomView.uiCustomViewSeedCards", prefix, "100");
        Locator form = open(FOLDER, "UiCustomView.uiCustomViewCellDraft");
        Locator typed = row(form, "uiCustomViewName(i)", prefix + " 1");
        Locator field = typed.locator(".ui-custom-draft-field");
        field.click();
        field.fill(text);
        assertThat(field).isFocused();
        field.hover();
        page.mouse().wheel(0, 1000);
        assertThat(typed).not().hasClass(Pattern.compile("\\btable-active\\b"));
        assertThat(typed.locator(cellSelector("draftEcho"))).hasText(text);
        assertThat(form.locator(cellSelector("draftEcho")).filter(new Locator.FilterOptions().setHasText(text))).hasCount(1);
        close(form);
    }

    // ... and in a group's CUSTOM, wherever the focus came to the field from: the table the toolbar switched to the
    // CUSTOM, a property the platform draws in the CUSTOM, which itself keeps the focus through a key
    @Test
    public void aKeyFindsWhatIsTypedInAClassicCustomGroup() throws Exception {
        Locator form = openDraft("uiCustomViewClassicDraft");
        aKeyFindsWhatIsTypedAfterTheTable(form);
        close(form);
    }

    @Test
    public void aKeyFindsWhatIsTypedInAReactCustomGroup() throws Exception {
        Locator form = openDraft("uiCustomViewReactDraft");
        aKeyFindsWhatIsTypedAfterTheTable(form);
        aKeyFindsWhatIsTypedAfterThePlacedName(form);
        close(form);
    }

    // ... and so in what the React component of a container, and of the table of a tree, draws
    @Test
    public void aKeyFindsWhatIsTypedInAReactContainer() throws Exception {
        Locator form = openDraft("uiCustomViewContainerDraft");
        aKeyFindsWhatIsTypedAfterThePlacedName(form);
        Locator filter = form.locator(".ui-custom-draft-filter"); // which tells the form nothing of the focus
        filter.locator("select").focus();
        aKeyLeavesTheFocusIn(filter);
        typeAndTake(form, "typed after the filter");
        close(form);
    }

    @Test
    public void aKeyFindsWhatIsTypedInAReactTree() throws Exception {
        Locator form = openDraft("uiCustomViewTreeDraft");
        aKeyFindsWhatIsTypedAfterThePlacedName(form);
        close(form);
    }

    private Locator openDraft(String name) throws Exception {
        seed();
        Locator form = open(FOLDER, "UiCustomView." + name);
        typeAndTake(form, "typed in the view");
        return form;
    }

    private void aKeyFindsWhatIsTypedAfterTheTable(Locator form) {
        switchThroughTheTable(form, form.locator(".ui-custom-draft-field"));
        typeAndTake(form, "typed after the table");
    }

    private void aKeyFindsWhatIsTypedAfterThePlacedName(Locator form) {
        Locator placed = form.locator(".ui-custom-draft-name");
        placed.click();
        page.waitForFunction("() => document.activeElement.closest('.ui-custom-draft-name')");
        aKeyLeavesTheFocusIn(placed);
        typeAndTake(form, "typed after the name");
    }

    private void aKeyLeavesTheFocusIn(Locator placed) {
        placed.evaluate("p => p.addEventListener('focusout', () => p.setAttribute('data-left', 'true'))");
        press("F8");
        assertNull("what the platform draws lost the focus to a key", placed.getAttribute("data-left"));
    }

    private void typeAndTake(Locator form, String text) {
        typeAndTake(form, form.locator(".ui-custom-draft-field"), text);
    }

    private void typeAndTake(Locator form, Locator field, String text) {
        field.fill(text);
        press("F8");
        assertThat(value(form, "uiCustomViewTaken")).hasText(text);
        assertThat(field).isFocused();
    }

    // the toolbar switching a group to the table and back to its CUSTOM, which draws `drawn`, with the focus in the table
    private void switchThroughTheTable(Locator form, Locator drawn) {
        form.locator("[title='Table']").click();
        assertThat(drawn).hasCount(0);
        form.locator(".table-container tbody td >> visible=true").first().click();
        page.waitForFunction("() => document.activeElement.classList.contains('table-container')");
        form.locator("[title='Custom view']").click();
        assertThat(drawn).hasCount(1);
        page.waitForFunction("() => document.activeElement.closest('.table-container')"); // left there by the switch
    }

    // two items under names no other attempt has - what a failed attempt saved stays in the database for its rerun -,
    // of the quantities 1 and 2
    private String[] seed() throws Exception {
        long id = System.nanoTime();
        String[] items = {"First " + id, "Second " + id};
        exec("UiCustomView.uiCustomViewSeed", items);
        return items;
    }

    private static void call(Locator form, String name) {
        form.locator(".ui-custom-view-" + name).click();
    }

    private static Locator value(Locator form, String property) {
        String container = "[lsfusion-container='PROPERTY(" + property + "())']";
        return form.locator(container + ".panel-renderer-value, " + container + " .panel-renderer-value");
    }

    // what the first row of the rows view places from now on, see UiCustomView.js
    private void place(String what) {
        page.waitForFunction("() => !!window.uiCustomViewRows");
        page.evaluate("what => window.uiCustomViewRows.place(what)", what);
    }
}
