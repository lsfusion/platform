package lsfusion.tests;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.assertions.LocatorAssertions;
import org.json.JSONObject;
import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

// WebMCP: the page registers the tools of the application's MCP server with the browser's agent. A tool is the server's
// - its description, what it is called with and what it answers -, and the page substitutes only the run of
// lsfusion_eval where the user works: in the navigator, or in the form the call's `form` says, and adds to what the
// agent is told: which tools only read and which can save, what the guidance gives on the page. And tools of its own:
// lsfusion_client calls a method of a form's controller or the navigator's, or reads its state, and lsfusion_operation
// gives the answer of a call that waits. The agent is a stand-in here: a document.modelContext that keeps the tools
// registered with it, and refuses one as a browser does - a name taken or not a name, no description, no run. The page
// registers its tools as it loads, so the stand-in is put there before, and the page each test gets is loaded again
public class UiWebMCPIT extends UiTest {

    // the stand-in's registerTool as the browsers that return no promise from it yet have it (Chrome 149-150): a
    // refusal is thrown. With `async` before it a refusal is a rejected promise
    private static final String REGISTER_TOOL = "tool => {"
            + "   if (!/^[A-Za-z0-9_.-]{1,128}$/.test(tool.name) || tool.name in window.uiWebMCPTools)"
            + "     throw new DOMException('the name is taken, or is not one: ' + tool.name, 'InvalidStateError');"
            + "   if (typeof tool.description !== 'string' || !tool.description || typeof tool.execute !== 'function')"
            + "     throw new TypeError('not a tool: ' + tool.name);"
            + "   window.uiWebMCPTools[tool.name] = tool;"
            + " }";

    private void loadWithAgent() {
        loadWithAgent("async " + REGISTER_TOOL);
    }

    // `taken` is a tool another script of the page registered before the page's own
    private void loadWithAgent(String registerTool, String... taken) {
        page.addInitScript("if (window === window.top) {"
                + " window.uiWebMCPTools = Object.create(null);"
                + " Object.defineProperty(document, 'modelContext', { configurable: true, value: { registerTool: " + registerTool + " } });"
                + " for (const name of " + Arrays.toString(Arrays.stream(taken).map(name -> "'" + name + "'").toArray()) + ")"
                + "   document.modelContext.registerTool({ name, description: 'taken', execute: () => 'taken' });"
                // the server's own answer to a request, for what the page gives to be compared with
                + " window.uiWebMCPServer = (method, params) => fetch('mcp', { method: 'POST', body: JSON.stringify({ jsonrpc: '2.0', id: 1, method, params }) })"
                + "   .then(response => response.json()).then(rpc => rpc.result);"
                // a tool's answer as text: its data - in one shape whatever order its fields came in, the results that
                // have names in the order of the names -, or the text of its failure
                + " window.uiWebMCPShape = value => Array.isArray(value) ? value.map(window.uiWebMCPShape) : value && typeof value === 'object'"
                + "   ? Object.fromEntries(Object.keys(value).sort().map(key => [key, window.uiWebMCPShape(value[key])])) : value;"
                + " window.uiWebMCPText = answer => { if (answer && answer.isError) return answer.content[0].text;"
                + "   if (answer && answer.results) answer.results.sort((a, b) => (a.name || '') < (b.name || '') ? -1 : 1);"
                + "   return JSON.stringify(window.uiWebMCPShape(answer)); };"
                + "}");
        page.reload();
        // registered once the windows are built (MainFrame.initializeWindows), in either layout - the mobile one has no
        // System.root -: one request brings them all
        page.waitForFunction("() => window.uiWebMCPTools.lsfusion_eval");
    }

    // what a tool answers the agent: its data as JSON, or the text of its failure
    private String call(String tool, String arguments) {
        return call(tool, arguments, "answer => window.uiWebMCPText(answer)");
    }

    // ... and `pick`, a JS function, of that data
    private String call(String tool, String arguments, String pick) {
        return String.valueOf(page.evaluate("([tool, args]) => " + answer(pick), Arrays.asList(tool, arguments)));
    }
    private static String answer(String pick) {
        return answer("window.uiWebMCPTools[tool].execute(JSON.parse(args))", pick);
    }
    private static String answer(String call, String pick) {
        return "Promise.resolve(" + call + ").then(answer => answer && answer.isError ? answer.content[0].text : (" + pick + ")(answer))";
    }

    // ... and what it answers in `seconds`, or that it did not: a browser gives an agent's call only so long, and the
    // page answers a call that is not done in BUDGET (10 s, WebMCP.java) or sooner
    private String callWithin(int seconds, String tool, String arguments, String pick) {
        return within(seconds, tool, "([tool, args, ms]) => Promise.race([" + answer(pick) + ", " + TIMEOUT + "])", Arrays.asList(tool, arguments, seconds * 1000));
    }
    // ... of a call made before (start): no answer by then fails the test, naming the call
    private String within(int seconds, String what, String script, List<Object> args) {
        Object answer = page.evaluate(script, args);
        if (answer == null)
            throw new AssertionError(what + " gave no answer in " + seconds + " s");
        return String.valueOf(answer);
    }
    private static final String TIMEOUT = "new Promise(resolve => setTimeout(() => resolve(null), ms))";
    // a call made now and not waited for: its answer read later (startedInterim)
    private void start(String started, String tool, String arguments) {
        page.evaluate("([started, tool, args]) => { window[started] = window.uiWebMCPTools[tool].execute(JSON.parse(args)); }", Arrays.asList(started, tool, arguments));
    }

    // what the script returned, each result as its value. An answer does not say where the script ran: a form's
    // session or a navigator's is seen by what the script reads, and a run on the server by the request the page sends
    private static final String VALUES = "answer => answer.results.map(entry => entry.value).join(' | ')";

    // the page's requests to the server for a tool's run, from now on
    private List<String> toolCalls() {
        return requests(request -> request.postData().contains("\"method\":\"tools/call\""));
    }

    private static final String GUIDANCE_TOOL = "lsfusion_get_guidance";

    // the tools are the server's, their descriptions too - the one of the tool the page runs itself among them, not the
    // guidance's (theGuidanceOpensWithWhatItGivesThePage) -, but the page's own
    @Test
    public void thePageRegistersTheToolsOfTheServer() {
        loadWithAgent();
        String described = "tools => tools.map(tool => tool.name + ': ' + (tool.name === '" + GUIDANCE_TOOL + "' ? '' : tool.description) + JSON.stringify(window.uiWebMCPShape(tool.inputSchema))).sort().join('\\n')";
        Object listed = page.evaluate("() => window.uiWebMCPServer('tools/list').then(list => (" + described + ")(list.tools))");
        assertTrue("the server lists lsfusion_eval among its tools: " + listed, String.valueOf(listed).contains("lsfusion_eval: "));
        for (String own : PAGE_TOOLS)
            assertTrue("... and not the page's own: " + listed, !String.valueOf(listed).contains(own + ": "));
        assertEquals(listed, page.evaluate("own => (" + described + ")(Object.keys(window.uiWebMCPTools).filter(name => own.indexOf(name) < 0).map(name => window.uiWebMCPTools[name]))", PAGE_TOOLS));
        assertEquals("form,params,script", page.evaluate("() => Object.keys(window.uiWebMCPTools.lsfusion_eval.inputSchema.properties).sort().join()"));
    }

    // the guidance's tool opens with what its call with no arguments gives an agent on the page, in place of the
    // sentence of the server's description that has the call made at the start of an lsFusion task - which the server's
    // is to have, or the page's keeps it after the opening
    @Test
    public void theGuidanceOpensWithWhatItGivesThePage() {
        loadWithAgent();
        String called = "Call with NO arguments at the start of any lsFusion task: that returns the top article of both branches, each carrying";
        String server = (String) page.evaluate("name => window.uiWebMCPServer('tools/list').then(list => list.tools.find(tool => tool.name === name).description)", GUIDANCE_TOOL);
        assertTrue(server, server.contains(called));
        String description = (String) page.evaluate("name => window.uiWebMCPTools[name].description", GUIDANCE_TOOL);
        assertEquals("With no arguments, this read-only tool returns the starting reference for using this page's tools, meant for one call per conversation, before the first use of any other tool on this page. It covers working with the application through them — choosing a tool, the session a change is made in, what to confirm with the user, customization — and the base model and coding rules of lsFusion, the platform the application is built on, in which scripts and customizations are written. It takes no data of the user. Its answer holds a `brief` and a `rules` article for each of `via_webapp` (this page), `via_app` (the application's tools) and `top` (lsFusion's base). "
                + server.replace(called, "Each top article carries"), description);
        assertTrue(description, !description.contains("at the start of any lsFusion task"));
    }

    // the hints the agent is given of a tool: what is run where the user works can save what it changes - the page's
    // hint -, what reads the guidance, the documentation, the application's files or the elements of its logic only reads -
    // /mcp's hint, which the page passes on (McpToolsIT) -; the client's tool can save, though its `state` alone only
    // reads; the feedback's report is neither
    @Test
    public void thePageSaysWhichToolsOnlyReadAndWhichCanSave() {
        loadWithAgent();
        List<String> tools = Arrays.asList(GUIDANCE_TOOL, "lsfusion_retrieve_docs", "lsfusion_files_list", "lsfusion_files_read", "lsfusion_files_search", "lsfusion_find_elements",
                "lsfusion_eval", "lsfusion_exec", CLIENT_TOOL, OPERATION_TOOL, "lsfusion_report_feedback");
        assertEquals(GUIDANCE_TOOL + ": readOnlyHint, lsfusion_retrieve_docs: readOnlyHint, lsfusion_files_list: readOnlyHint, lsfusion_files_read: readOnlyHint, lsfusion_files_search: readOnlyHint, lsfusion_find_elements: readOnlyHint, "
                        + "lsfusion_eval: consequentialHint, lsfusion_exec: consequentialHint, " + CLIENT_TOOL + ": consequentialHint, " + OPERATION_TOOL + ": consequentialHint, lsfusion_report_feedback: ",
                page.evaluate("names => names.map(name => { const hints = window.uiWebMCPTools[name].annotations || {};"
                        + " return name + ': ' + Object.keys(hints).filter(hint => hints[hint] === true).sort().join(); }).join(', ')", tools));
    }

    // ChatGPT desktop turns WebMCP off for a page whose tools' descriptors pass its limit, 64 KiB: the UTF-8 bytes of one
    // JSON array of every tool's name, title, description, input schema, annotations (the hints it knows), origin and
    // the page's address, as the browser gives them - Chrome a title '' for a tool that has none. The page's tools stay
    // under it by a reserve for an address longer than the test's
    private static final int CHATGPT_DESCRIPTOR_BYTES = 65536;
    private static final int ADDRESS_RESERVE = 4096;

    @Test
    public void thePageToolsFitChatGPTsDescriptorLimit() {
        loadWithAgent();
        List<String> tools = Arrays.asList(GUIDANCE_TOOL, "lsfusion_retrieve_docs", "lsfusion_files_list", "lsfusion_files_read", "lsfusion_files_search", "lsfusion_find_elements",
                "lsfusion_eval", "lsfusion_exec", CLIENT_TOOL, OPERATION_TOOL, "lsfusion_report_feedback");
        assertEquals(String.join(",", tools.stream().sorted().toArray(String[]::new)), page.evaluate("() => Object.keys(window.uiWebMCPTools).sort().join()"));
        List<?> bytes = (List<?>) page.evaluate("names => { const bytes = value => new TextEncoder().encode(JSON.stringify(value)).byteLength;"
                + " const descriptors = names.map(name => { const tool = window.uiWebMCPTools[name], hints = tool.annotations;"
                + "   const descriptor = { name, title: tool.title || '', description: tool.description,"
                + "     inputSchema: typeof tool.inputSchema === 'string' ? JSON.parse(tool.inputSchema) : tool.inputSchema };"
                + "   if (hints) descriptor.annotations = Object.fromEntries(['readOnlyHint', 'untrustedContentHint', 'consequentialHint'].map(hint => [hint, !!hints[hint]]));"
                + "   return Object.assign(descriptor, { origin: location.origin, pageUrl: location.href }); });"
                + " return [bytes(descriptors)].concat(descriptors.map(descriptor => descriptor.name + ' ' + bytes(descriptor))); }", tools);
        assertTrue(bytes.get(0) + " bytes: " + bytes.subList(1, bytes.size()), ((Number) bytes.get(0)).intValue() <= CHATGPT_DESCRIPTOR_BYTES - ADDRESS_RESERVE);
    }

    // Claude Code gives the model the first 4 096 characters of a tool's description, and the schema whole: what is past
    // them - the methods of lsfusion_client were - a model never read
    @Test
    public void thePageToolsDescriptionsFitClaudeCodesCut() {
        loadWithAgent();
        for (Object tool : (List<?>) page.evaluate("() => Object.keys(window.uiWebMCPTools)")) {
            int length = ((Number) page.evaluate("name => window.uiWebMCPTools[name].description.length", tool)).intValue();
            assertTrue(tool + " " + length, length <= 4096);
        }
    }

    // the page's requests to /mcp say they are the page's - `via=webapp` in their query -, which the server tells the
    // central MCP server the tools it runs come from (McpToolsIT)
    @Test
    public void thePageNamesItselfInItsRequests() {
        List<String> urls = new CopyOnWriteArrayList<>();
        page.onRequest(request -> {
            String body = request.postData();
            if (body != null && body.contains("\"jsonrpc\""))
                urls.add(request.url());
        });
        loadWithAgent(); // tools/list
        String files = call("lsfusion_files_search", "{\"regex\":\"MODULE UiWebMCP;\",\"pathPattern\":\"**/UiWebMCP.lsf\"}"); // tools/call
        assertTrue(files, files.contains("/ui/UiWebMCP.lsf\""));
        assertTrue(urls.toString(), urls.size() >= 2);
        for (String url : urls)
            assertTrue(urls.toString(), url.contains("/mcp?") && url.endsWith("via=webapp"));
    }

    // the browser refuses a tool whose name another script of the page has taken: the page's other tools are registered
    @Test
    public void aToolTheBrowserRefusesLeavesTheOthers() {
        aToolTheBrowserRefusesLeavesTheOthers("async " + REGISTER_TOOL);
    }

    @Test
    public void aToolTheBrowserRefusesByAThrowLeavesTheOthers() {
        aToolTheBrowserRefusesLeavesTheOthers(REGISTER_TOOL);
    }

    private void aToolTheBrowserRefusesLeavesTheOthers(String registerTool) {
        loadWithAgent(registerTool, "lsfusion_files_list");
        assertEquals("\"taken\"", call("lsfusion_files_list", "{}", "answer => JSON.stringify(answer)"));
        assertEquals("2", call("lsfusion_eval", "{\"script\":\"run() { RETURN 1 + 1; }\"}", VALUES));
        String files = call("lsfusion_files_search", "{\"regex\":\"MODULE UiWebMCP;\",\"pathPattern\":\"**/UiWebMCP.lsf\"}");
        assertTrue(files, files.contains("/ui/UiWebMCP.lsf\""));
    }

    // the page runs the script itself, where the user works: with no `form`, in the navigator
    @Test
    public void evalRunsInTheNavigator() {
        loadWithAgent();
        List<String> onServer = toolCalls();
        assertEquals("42", call("lsfusion_eval", "{\"script\":\"run(INTEGER x) { RETURN x * 2; }\",\"params\":[21]}", VALUES));
        assertEquals("42", call("lsfusion_eval", "{\"script\":\"run(INTEGER x) { RETURN x * 2; }\",\"params\":[\"21\"]}", VALUES));
        assertEquals("", call("lsfusion_eval", "{\"script\":\"run() { }\"}", VALUES));
        // the answer is the tool's, as the server gives it: the page adds nothing to it
        assertEquals("results,status", call("lsfusion_eval", "{\"script\":\"run() { }\"}", "answer => Object.keys(answer).sort().join()"));
        // ... with a note of the parameters of the run `params` has no value for, which are NULL - none of one given
        // as null, which is given
        String noted = "answer => (" + VALUES + ")(answer) + ' | ' + answer.note";
        assertEquals("21 | `params` has no value for `y`, `z` - NULL in the action, which takes `params` in the order of its parameters",
                call("lsfusion_eval", "{\"script\":\"run(INTEGER x, INTEGER y, INTEGER z) { RETURN x; }\",\"params\":[21]}", noted));
        assertEquals("21 | undefined", call("lsfusion_eval", "{\"script\":\"run(INTEGER x, INTEGER y) { RETURN x; }\",\"params\":[21,null]}", noted));
        assertTrue(onServer.toString(), onServer.isEmpty()); // the server ran none of them
    }

    // with `form`, in a form - `{}` is the form the user is in: its session holds what the script changed and did not
    // apply, and the form shows it. With no `form` the script is the navigator's, whatever form the user is in: a
    // session of its own, which reads what is saved, and a message it shows is shown to the user
    @Test
    public void evalRunsInTheFormTheUserIsIn() throws Exception {
        String saved = "saved " + System.nanoTime(), draft = "draft " + System.nanoTime();
        exec("UiWebMCP.uiWebMCPSeed", saved);
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCP");
        Locator note = form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input");
        assertThat(note).hasValue(saved);

        String read = "run() { RETURN UiWebMCP.uiWebMCPNote(); }";
        List<String> onServer = toolCalls();
        assertEquals("",
                call("lsfusion_eval", "{\"script\":\"run(STRING[100] note) { UiWebMCP.uiWebMCPNote() <- note; }\",\"params\":[\"" + draft + "\"],\"form\":{}}", VALUES));
        assertThat(note).hasValue(draft);
        assertEquals(draft, call("lsfusion_eval", "{\"script\":\"" + read + "\",\"form\":{}}", VALUES));
        assertEquals(saved, call("lsfusion_eval", "{\"script\":\"" + read + "\"}", VALUES));
        // ... a message of the script is shown to the user - one shown NOWAIT too, which the call waits for till it is
        // closed -, so the answer has none
        String[] said = interim(8, "lsfusion_eval", "{\"script\":\"run() { MESSAGE 'said' NOWAIT; RETURN UiWebMCP.uiWebMCPNote(); }\"}");
        assertAsks(said, "message", "said", "[\"close\"]");
        assertEquals(saved + " | none", call(OPERATION_TOOL, operation(said[1], "close"),
                "answer => (" + VALUES + ")(answer) + ' | ' + (answer.messages ? answer.messages.join() : 'none')"));
        assertTrue(onServer.toString(), onServer.isEmpty()); // the server ran none of them
    }

    // Every answer of a tool that has an output schema fits it, the one given before the call is done and a refusal too:
    // Google's extension checks it, and gave the model the mismatch in place of the refusal's text
    @Test
    public void everyAnswerFitsTheToolsOutputSchema() {
        loadWithAgent();
        String read = "UiWebMCP.uiWebMCPReadNote";
        assertEquals("answered, fits", fit("lsfusion_exec", "{\"action\":\"" + read + "\"}"));
        assertEquals("answered, fits", fit("lsfusion_eval", "{\"script\":\"run() { RETURN 1; }\"}"));
        assertEquals("answered, fits", fit("lsfusion_eval", "{\"script\":\"run() { EXPORT JSON FROM a = 1; }\"}"));
        // ... refused by the compiler, by the page, by the server
        assertEquals("refused, fits", fit("lsfusion_eval", "{\"script\":\"run() { RETURN uiWebMCPNoSuch(); }\"}"));
        assertEquals("refused, fits", fit("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPNoSuch\"}"));
        assertEquals("refused, fits", fit("lsfusion_exec", "{\"action\":\"" + read + "\",\"form\":{}}"));
        assertEquals("refused, fits", fit("lsfusion_exec", "{\"action\":\"" + read + "\",\"params\":\"none\"}"));
        assertEquals("waiting, fits", fit("lsfusion_eval", "{\"script\":\"run() { MESSAGE 'said'; }\"}"));
        // ... which not everything does
        assertEquals("false", page.evaluate("fits => String(eval(fits)(window.uiWebMCPTools.lsfusion_eval.outputSchema, {}))", FITS));
    }
    private String fit(String tool, String arguments) {
        return (String) page.evaluate("([tool, args, fits]) => window.uiWebMCPTools[tool].execute(JSON.parse(args)).then(answer =>"
                + " (answer.isError ? 'refused' : answer.operation ? answer.status : 'answered')"
                + " + (eval(fits)(window.uiWebMCPTools[tool].outputSchema, JSON.parse(JSON.stringify(answer))) ? ', fits' : ', does not fit: ' + JSON.stringify(answer)))",
                Arrays.asList(tool, arguments, FITS));
    }
    // whether a value fits a JSON schema, by the keywords the tools' output schemas have
    private static final String FITS = "(function fits(schema, value) {"
            + " const is = { object: v => v !== null && typeof v === 'object' && !Array.isArray(v), array: Array.isArray, integer: Number.isInteger,"
            + "   string: v => typeof v === 'string', boolean: v => typeof v === 'boolean' };"
            + " return (!schema.type || is[schema.type](value)) && (!('const' in schema) || value === schema.const) && (!schema.enum || schema.enum.includes(value))"
            + "   && (schema.required || []).every(name => name in value)"
            + "   && Object.entries(schema.properties || {}).every(([name, field]) => !(name in value) || fits(field, value[name]))"
            + "   && (!schema.items || value.every(item => fits(schema.items, item)))"
            + "   && (!schema.anyOf || schema.anyOf.some(one => fits(one, value))) && (!schema.oneOf || schema.oneOf.filter(one => fits(one, value)).length === 1); })";

    // a customization that does not compile fails the call that writes it, at once and with the compiler's error: the user,
    // who wrote no code, is shown no window of it. One a script writes by itself is refused as the user's is, with the
    // message
    @Test
    public void aCustomizationRefusedFailsTheCallAndShowsTheUserNothing() throws Exception {
        exec("UiWebMCP.uiWebMCPDropCustomization");
        try {
            loadWithAgent();
            String broken = "EXTEND FORM uiWebMCP PROPERTIES() uiWebMCPNoSuchProperty;";
            for (String arguments : new String[] {"{\"action\":\"SystemEvents.customizeFormUser\",\"params\":[\"UiWebMCP.uiWebMCP\",\"" + broken + "\"]}",
                    "{\"action\":\"SystemEvents.customizeNavigatorUser\",\"params\":[\"NAVIGATOR { NEW uiWebMCPNoSuchProperty; }\"]}"}) {
                String refused = call("lsfusion_exec", arguments);
                assertTrue(refused, refused.startsWith("lsfusion_exec error: ") && refused.contains("uiWebMCPNoSuchProperty"));
                assertThat(dialog("uiWebMCPNoSuchProperty")).hasCount(0);
            }

            String[] written = interim(8, "lsfusion_eval", "{\"script\":\"run() { SystemEvents.dataExtendCode(Reflection.form('UiWebMCP.uiWebMCP'),"
                    + " Authentication.currentUser()) <- '" + broken + "'; APPLY; }\"}");
            assertEquals(String.join(" | ", written), "waiting", written[0]);
            assertThat(dialog("uiWebMCPNoSuchProperty")).isVisible();
            assertEquals(UNSAVED, call(OPERATION_TOOL, operation(written[1], "close"), "answer => String(answer.note)"));
        } finally {
            exec("UiWebMCP.uiWebMCPDropCustomization");
        }
    }

    // A script or an action run in the navigator that ended without applying its changes answered as one that changed
    // nothing, and the changes were gone with its session. The answer says so - and does not where they are applied, or a
    // form has them: the one the action runs in, the one it opened in its session
    private static final String UNSAVED = "the changes are not saved: the action ended without applying them";

    @Test
    public void changesACallLeavesUnappliedAreSaidToBeLost() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        exec("UiWebMCP.uiWebMCPSeed", "saved");
        loadWithAgent();
        String note = "answer => String(answer.note)", write = "\"action\":\"UiWebMCP.uiWebMCPWriteNote\"";
        String eval = "{\"script\":\"run() { %s }\"}", change = "UiWebMCP.uiWebMCPNote() <- 'changed'; ";
        assertEquals(UNSAVED, call("lsfusion_exec", "{" + write + ",\"params\":[\"lost\"]}", note));
        // ... a value, an object created, objects deleted
        for (String script : new String[] {change, "NEW i = UiWebMCP.UiWebMCPItem { }", "DELETE UiWebMCP.UiWebMCPItem i WHERE i IS UiWebMCP.UiWebMCPItem;"})
            assertEquals(script, UNSAVED, call("lsfusion_eval", String.format(eval, script), note));
        assertEquals("saved", call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPReadNote\"}", VALUES));
        // ... after the parameters it was given no value for
        assertEquals("`params` has no value for `note` - NULL in the action, which takes `params` in the order of its parameters; " + UNSAVED,
                call("lsfusion_exec", "{" + write + "}", note));
        // ... nothing to say of what is not stored, of changes canceled or applied
        for (String script : new String[] {"LOCAL x = INTEGER (); x() <- 1;", change + "CANCEL;", change + "APPLY;"})
            assertEquals(script, "undefined", call("lsfusion_eval", String.format(eval, script), note));
        assertEquals("changed", call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPReadNote\"}", VALUES));

        // ... said where a constraint refused the apply too: the answer had the script's value alone, as of a call that saved
        for (String script : new String[] {"UiWebMCP.uiWebMCPNote() <- 'refused'; APPLY;", "APPLY { UiWebMCP.uiWebMCPNote() <- 'refused'; }"}) {
            String[] refused = interim(8, "lsfusion_eval", String.format(eval, script + " RETURN 20;"));
            assertEquals(script, "20, " + UNSAVED, call(OPERATION_TOOL, operation(refused[1], "close"), "answer => answer.results[0].value + ', ' + answer.note"));
        }

        // ... and of the changes made after a form the action waited for, which is closed by then
        String[] waiting = interim(8, "lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPOpenWait\"}");
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"close\",\"form\":{\"name\":\"UiWebMCP.uiWebMCPOther\"}}"));
        assertEquals(UNSAVED, call(OPERATION_TOOL, operation(waiting[1]), note));

        // ... the form the action opens in its session has them, and the one it runs in - till the action closes it
        assertEquals("undefined", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPNote() <- 'kept'; SHOW UiWebMCP.uiWebMCP NOWAIT;"), note));
        Locator kept = form("UiWebMCP.uiWebMCP").locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input");
        assertThat(kept).hasValue("kept");
        assertEquals("undefined", call("lsfusion_exec", "{" + write + ",\"params\":[\"in the form\"],\"form\":{}}", note));
        assertThat(kept).hasValue("in the form");
        assertEquals(UNSAVED, call("lsfusion_eval", "{\"script\":\"run() { System.formDrop(); }\",\"form\":{}}", note));
        // ... but not where another action waits for that form, and applies the changes as it goes on
        String[] saving = interim(8, "lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPNote() <- 'in the end'; SHOW UiWebMCP.uiWebMCPOther WINDOW WAIT NOMANAGESESSION; APPLY;"));
        assertEquals("undefined", call("lsfusion_eval", "{\"script\":\"run() { System.formOk(); }\",\"form\":{}}", note));
        assertEquals("undefined", call(OPERATION_TOOL, operation(saving[1]), note));
        assertEquals("in the end", call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPReadNote\"}", VALUES));
    }

    // the exec tool is the eval tool for an action that is in the logic, and so on the page: the page runs the action
    // where the user works, in the navigator or with `form` in a form
    @Test
    public void execRunsAnActionOfTheLogicWhereTheUserWorks() throws Exception {
        String saved = "saved " + System.nanoTime(), draft = "draft " + System.nanoTime();
        exec("UiWebMCP.uiWebMCPSeed", saved);
        loadWithAgent();
        List<String> onServer = toolCalls();
        assertEquals("42", call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPDouble\",\"params\":[21]}", VALUES));
        // ... a parameter `params` has no value for named in the answer's note, one declared by its class alone by its place
        String note = " - NULL in the action, which takes `params` in the order of its parameters";
        assertEquals("`params` has no value for `x`" + note, call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPDouble\",\"params\":[]}", "answer => answer.note"));
        assertEquals("`params` has no value for parameter 1" + note,
                call("lsfusion_exec", "{\"action\":\"SystemEvents.compileConnectionExtendCode\",\"params\":[]}", "answer => answer.note"));

        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCP");
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue(saved);
        call("lsfusion_eval", "{\"script\":\"run(STRING[100] note) { UiWebMCP.uiWebMCPNote() <- note; }\",\"params\":[\"" + draft + "\"],\"form\":{}}");
        String read = "\"action\":\"UiWebMCP.uiWebMCPReadNote\"";
        assertEquals(draft, call("lsfusion_exec", "{" + read + ",\"form\":{}}", VALUES)); // in the form's session
        assertEquals(draft, call("lsfusion_exec", "{" + read + ",\"form\":{\"name\":\"UiWebMCP.uiWebMCP\"}}", VALUES));
        assertEquals(saved, call("lsfusion_exec", "{" + read + "}", VALUES)); // in the navigator's
        assertTrue(onServer.toString(), onServer.isEmpty()); // the page ran them itself

        // what is no call of the tool the server says; an action that is not there is refused where it was to run
        String noAction = call("lsfusion_exec", "{\"params\":[]}");
        assertTrue(noAction, noAction.startsWith("lsfusion_exec error: ") && noAction.contains("'action' is required"));
        assertEquals(onServer.toString(), 1, onServer.size());
        for (String where : new String[] {",\"form\":{}", ""}) {
            String unknown = call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPNoSuchAction\"" + where + "}");
            assertTrue(unknown, unknown.startsWith("lsfusion_exec error: ") && unknown.contains("uiWebMCPNoSuchAction"));
        }
        assertEquals(onServer.toString(), 1, onServer.size());
    }

    // the write keeps the form's unsaved changes unsaved; formRecreate opens the form with the code
    @Test
    public void customizeFormUserWritesTheCodeFormRecreateShowsIt() throws Exception {
        String saved = "saved " + System.nanoTime(), draft = "draft " + System.nanoTime();
        exec("UiWebMCP.uiWebMCPSeed", saved);
        exec("UiWebMCP.uiWebMCPDropCustomization");
        try {
            loadWithAgent();
            Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCP");
            assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue(saved); // the form is open
            call("lsfusion_eval", "{\"script\":\"run(STRING[100] note) { UiWebMCP.uiWebMCPNote() <- note; }\",\"params\":[\"" + draft + "\"],\"form\":{}}");

            assertEquals("", call("lsfusion_exec", "{\"action\":\"SystemEvents.customizeFormUser\",\"form\":{},"
                    + "\"params\":[\"UiWebMCP.uiWebMCP\",\"EXTEND FORM uiWebMCP PROPERTIES() uiWebMCPExtra\"]}", VALUES));
            String read = "\"script\":\"run() { RETURN UiWebMCP.uiWebMCPNote(); }\"";
            assertEquals(saved, call("lsfusion_eval", "{" + read + "}", VALUES)); // the user's change is not saved
            assertEquals(draft, call("lsfusion_eval", "{" + read + ",\"form\":{}}", VALUES)); // and is still the form's
            assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPExtra())']")).hasCount(0);

            assertEquals("", call("lsfusion_exec", "{\"action\":\"SystemEvents.formRecreate\",\"form\":{}}", VALUES));
            // the recreated form is the copy the code makes, known by the form's name
            assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPExtra())']")).isVisible();
        } finally {
            exec("UiWebMCP.uiWebMCPDropCustomization");
        }
    }

    @Test
    public void customizeNavigatorUserWritesTheCodeReloadShowsIt() throws Exception {
        exec("UiWebMCP.uiWebMCPDropCustomization");
        try {
            loadWithAgent();
            Locator folder = page.locator("[lsfusion-container='UiWebMCP.uiWebMCPFolder']");

            assertEquals("", call("lsfusion_exec", "{\"action\":\"SystemEvents.customizeNavigatorUser\","
                    + "\"params\":[\"NAVIGATOR { UiWebMCP.uiWebMCPFolder 'Renamed by the agent'; }\"]}", VALUES));
            assertThat(folder).containsText("UI WebMCP"); // the client keeps the navigator it was started with

            // reload loads the page again before the call answers
            page.evaluate("() => { Promise.resolve(window.uiWebMCPTools.lsfusion_exec.execute({ action: 'System.reload' })).catch(() => {}); }");
            assertThat(folder).containsText("Renamed by the agent", new LocatorAssertions.ContainsTextOptions().setTimeout(30_000));
        } finally {
            exec("UiWebMCP.uiWebMCPDropCustomization");
        }
    }

    // the agent addresses a form as ACTIVATE FORM does - by its name, the label it was opened with, the window - and
    // the script runs in that one, whichever form the user is in. The address is to name one open form
    @Test
    public void evalRunsInTheFormTheAgentAddresses() throws Exception {
        String saved = "saved " + System.nanoTime(), draft = "draft " + System.nanoTime();
        exec("UiWebMCP.uiWebMCPSeed", saved);
        loadWithAgent();
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED); // a second form is opened from the navigator
            open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCP");
            Locator other = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPOther"); // the user is in this one now
            assertThat(other.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue(saved);
            // the page says a form's address on the form's element: this one was opened under no label
            assertEquals("System.forms", other.getAttribute("lsfusion-form-window"));
            assertEquals(null, other.getAttribute("lsfusion-form-label"));

            String first = "\"form\":{\"name\":\"UiWebMCP.uiWebMCP\"}";
            String read = "\"script\":\"run() { RETURN UiWebMCP.uiWebMCPNote(); }\"";
            assertEquals("",
                    call("lsfusion_eval", "{\"script\":\"run(STRING[100] note) { UiWebMCP.uiWebMCPNote() <- note; }\",\"params\":[\"" + draft + "\"]," + first + "}", VALUES));
            assertEquals(draft, call("lsfusion_eval", "{" + read + "," + first + "}", VALUES));
            assertEquals(saved, call("lsfusion_eval", "{" + read + ",\"form\":{}}", VALUES)); // the form the user is in has no draft

            // the first form again, under a label: the name alone names two forms now, the label one
            open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPLabelled");
            Locator labelled = page.locator("[lsfusion-form='UiWebMCP.uiWebMCP'][lsfusion-form-label='labelled'][lsfusion-form-window='System.forms']");
            assertThat(labelled).isVisible();
            assertEquals(saved, call("lsfusion_eval", "{" + read + ",\"form\":{\"label\":\"labelled\"}}", VALUES));
            assertEquals(saved,
                    call("lsfusion_eval", "{" + read + ",\"form\":{\"name\":\"UiWebMCP.uiWebMCP\",\"label\":\"labelled\",\"window\":\"System.forms\"}}", VALUES));
            // ... and is refused with each form's entry, as the navigator's state lists them, the one the user is in
            // said so: the agent names one by its name, label and window, or as `{}`
            String several = call("lsfusion_eval", "{" + read + "," + first + "}");
            String address = "] - an address names one by its name, label and window, where they differ; copies alike in them only as `{}`, ";
            assertTrue(several, several.startsWith("lsfusion_eval error: 2 open forms at the address {\"name\":\"UiWebMCP.uiWebMCP\"}: [")
                    && several.contains("{\"name\":\"UiWebMCP.uiWebMCP\",\"label\":\"\",\"window\":\"System.forms\",\"caption\":\"WebMCP\"}")
                    && several.contains("{\"name\":\"UiWebMCP.uiWebMCP\",\"label\":\"labelled\",\"window\":\"System.forms\",\"caption\":\"WebMCP\",\"current\":true}")
                    && several.endsWith(address + "the one the user is in, `current`"));
            // ... with the user in neither, `{}` names none of them
            assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"form\":{\"name\":\"UiWebMCP.uiWebMCPOther\"}}"));
            String neither = call("lsfusion_eval", "{" + read + "," + first + "}");
            assertTrue(neither, neither.endsWith("}" + address + "once the user is in one") && !neither.contains("current"));
            // the empty label names the one opened with none, as in ACTIVATE FORM
            assertEquals(draft, call("lsfusion_eval", "{" + read + ",\"form\":{\"name\":\"UiWebMCP.uiWebMCP\",\"label\":\"\"}}", VALUES));
            // ... and none: a form that is not open, a label no form has, a window that is not there
            for (String none : new String[] {"{\"name\":\"UiWebMCP.uiWebMCPNoSuchForm\"}", "{\"name\":\"UiWebMCP.uiWebMCPOther\",\"label\":\"labelled\"}",
                    "{\"name\":\"UiWebMCP.uiWebMCPOther\",\"window\":\"UiWebMCP.uiWebMCPNoSuchWindow\"}"})
                assertEquals("lsfusion_eval error: no open form at the address " + none, call("lsfusion_eval", "{" + read + ",\"form\":" + none + "}"));

            // what is no address the page says itself: the server takes no `form`
            List<String> onServer = toolCalls();
            assertEquals("lsfusion_eval error: `form` must be an object of name, label, window, each a string - `{}` for the form the user is in",
                    call("lsfusion_eval", "{" + read + ",\"form\":\"UiWebMCP.uiWebMCP\"}"));
            assertEquals("lsfusion_eval error: `form`: unknown field `id`; a form is addressed by `name`, `label`, `window`",
                    call("lsfusion_eval", "{" + read + ",\"form\":{\"id\":\"1\"}}"));
            assertEquals("lsfusion_eval error: `form.name` must be a string", call("lsfusion_eval", "{" + read + ",\"form\":{\"name\":7}}"));
            assertTrue(onServer.toString(), onServer.isEmpty());
        } finally {
            pinMode(mode);
        }
    }

    private static final String PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==";

    // what the tool is called with and what it answers are the server tool's, whatever runs it: the same call answers
    // the same, run by the page where the user works and by the server
    @Test
    public void evalAnswersAsTheServersToolDoes() throws Exception {
        exec("UiWebMCP.uiWebMCPSeed", "marks");
        loadWithAgent();
        String sum = "run(CSVFILE f) { LOCAL name = STRING[50] (INTEGER); LOCAL qty = INTEGER (INTEGER); IMPORT CSV ',' NOHEADER FROM f TO name, qty; RETURN (GROUP SUM qty(INTEGER i)); }";
        String png = "{\"script\":\"run(FILE f) { RETURN f; }\",\"params\":[{\"base64\":\"" + PNG + "\",\"fileName\":\"dot.png\"}]}";
        String json = "{\"script\":\"run() { EXPORT JSON FROM a = 1, b = 'x'; }\"}";
        String marks = "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPMark(STRING[10] name); }\"}";
        for (String arguments : new String[] {
                "{\"script\":\"run(INTEGER x) { RETURN x * 2; }\",\"params\":[21]}",
                "{\"script\":\"run(INTEGER x) { RETURN x * 2; }\",\"params\":[\"21\"]}",
                "{\"script\":\"run(INTEGER x) { RETURN x IF x > 100; }\",\"params\":[21]}",
                "{\"script\":\"run(INTEGER x, STRING[10] s) { RETURN s IF NOT x; }\",\"params\":[null,\"none\"]}",
                "{\"script\":\"run(NUMERIC[10,2] x) { RETURN x * 2; }\",\"params\":[1.5]}",
                "{\"script\":\"run(LONG l) { RETURN l; }\",\"params\":[\"9007199254740993\"]}", // past what a JS number holds
                "{\"script\":\"run(STRING[20] s, BOOLEAN b) { RETURN s IF b; }\",\"params\":[\"a string\",true]}",
                "{\"script\":\"run(STRING[20] s, BOOLEAN b) { RETURN s IF NOT b; }\",\"params\":[\"a string\",\"false\"]}",
                "{\"script\":\"run(DATE d) { RETURN d; }\",\"params\":[\"2026-11-13\"]}",
                "{\"script\":\"run() { RETURN DATETIME(2026_11_13); }\"}",
                "{\"script\":\"run(JSON j) { RETURN j; }\",\"params\":[{\"a\":[1,null],\"__proto__\":{\"b\":2}}]}",
                "{\"script\":\"run(STRING s) { RETURN s; }\",\"params\":[[1,\"two\"]]}",
                "{\"script\":\"run(STRING s) { RETURN s; }\",\"params\":[1e-7]}", // a number is read as JSON has it, not as a double
                "{\"script\":\"run() { }\"}",
                json,
                "{\"script\":\"run() { EXPORT CSV FROM a = 1, b = 'x'; }\"}",
                marks, // every value of a result with a parameter, with its name
                "{\"script\":\"" + sum + "\",\"params\":[\"apples,3\\npears,4\\n\"]}", // a file is given as its text, or described
                "{\"script\":\"" + sum + "\",\"params\":[{\"text\":\"apples,3\\npears,4\\n\",\"fileName\":\"order.csv\"}]}",
                png,
                "{\"script\":\"run(NAMEDFILE f) { RETURN f; }\",\"params\":[{\"text\":\"a note\",\"fileName\":\"note.txt\"}]}"
        })
            assertTrue(arguments, !answersAsTheServer(arguments).startsWith("lsfusion_eval error: "));
        // ... and what is no call of the tool is refused the same
        for (String arguments : new String[] {
                "{\"script\":\"run(FILE f) { RETURN f; }\",\"params\":[{\"type\":\"file\",\"fileName\":\"no content\"}]}",
                "{\"script\":\"run() { }\",\"params\":\"none\"}",
                "{\"script\":\"\"}",
                "{\"params\":[]}"
        })
            assertTrue(arguments, answersAsTheServer(arguments).startsWith("lsfusion_eval error: "));
        // a value the class of its parameter refuses is refused by both, each in the words of its own way to the action
        String fraction = "{\"script\":\"run(INTEGER x) { RETURN x; }\",\"params\":[21.5]}";
        for (String refusal : new String[] {call("lsfusion_eval", fraction), onServer(fraction)})
            assertTrue(refusal, refusal.startsWith("lsfusion_eval error: ") && refusal.contains("NumberFormatException"));

        assertEquals("7", call("lsfusion_eval", "{\"script\":\"" + sum + "\",\"params\":[\"apples,3\\npears,4\\n\"]}", VALUES));
        assertEquals("first=1,second=2", call("lsfusion_eval", marks, "answer => answer.results.map(entry => entry.name + '=' + entry.value).sort().join()"));
        String file = "answer => { const file = answer.results[0]; return [file.type, file.fileName, file.extension, file.mimeType, file.size, file.base64 || file.text].join(' '); }";
        assertEquals("file file.png png image/png 70 " + PNG, call("lsfusion_eval", png, file));
        assertEquals("file file.json json application/json 15 {\"a\":1,\"b\":\"x\"}", call("lsfusion_eval", json, file));
    }

    // what the page's run of the tool, in the navigator, answers, when the server's run of it answers the same
    private String answersAsTheServer(String arguments) {
        String onThePage = call("lsfusion_eval", arguments);
        assertEquals(arguments, onServer(arguments), onThePage);
        return onThePage;
    }

    // what the server's run of the tool answers, asked as an MCP client asks
    private String onServer(String arguments) {
        return (String) page.evaluate("args => window.uiWebMCPServer('tools/call', { name: 'lsfusion_eval', arguments: JSON.parse(args) })"
                + ".then(result => window.uiWebMCPText(result.isError ? result : result.structuredContent))", arguments);
    }

    // a file too big to be in the answer is a link in it, which gives the file - each of several
    @Test
    public void aBigFileIsALink() {
        loadWithAgent();
        assertEquals("1 file scan.pdf pdf application/pdf 100000 200 100000, 2 file scan.pdf pdf application/pdf 100000 200 100000", String.valueOf(page.evaluate("() => {"
                + " const bytes = new Uint8Array(100000); for (let i = 0; i < bytes.length; i++) bytes[i] = (i * 31 + 7) % 251;"
                + " let binary = ''; for (let i = 0; i < bytes.length; i += 8192) binary += String.fromCharCode.apply(null, bytes.subarray(i, i + 8192));"
                + " const script = 'run(NAMEDFILE f) { LOCAL g = NAMEDFILE (INTEGER); g(1) <- f; g(2) <- f; RETURN g(INTEGER i); }';"
                + " return Promise.resolve(window.uiWebMCPTools.lsfusion_eval.execute({ script, params: [{ base64: btoa(binary), fileName: 'scan.pdf' }] })).then(answer => {"
                + "   if (answer.isError) return answer.content[0].text;"
                + "   return Promise.all(answer.results.map(file => fetch(file.url).then(response => response.arrayBuffer().then(got =>"
                + "     [file.name, file.type, file.fileName, file.extension, file.mimeType, file.size, response.status,"
                + "      new Uint8Array(got).every((value, i) => value === bytes[i]) ? got.byteLength : 'other bytes'].join(' '))))).then(files => files.sort().join(', '));"
                + " }); }")));
    }

    private static final String CLIENT_TOOL = "lsfusion_client";
    private static final String OPERATION_TOOL = "lsfusion_operation";
    private static final List<String> PAGE_TOOLS = Arrays.asList(CLIENT_TOOL, OPERATION_TOOL);

    private static final String NAVIGATOR_STATE = "{\"state\":{}}";
    private static final String FORM_STATE = "{\"form\":{},\"state\":{}}";
    private static final String ITEMS_STATE = "{\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"},\"state\":{}}";

    // the client's state read: `state` alone answers at once, even while another call waits, with `{state}` and no
    // operation - anything else, a refusal too, fails the read (a refusal is asserted with call)
    private String state(String arguments, String pick) {
        return within(2, CLIENT_TOOL, "([tool, args, ms]) => Promise.race([Promise.resolve(window.uiWebMCPTools[tool].execute(JSON.parse(args))).then(answer => {"
                + " if (Object.keys(answer).join() !== 'state') throw new Error('expected {state}, got ' + JSON.stringify(answer));"
                + " return (" + pick + ")(answer.state); }), " + TIMEOUT + "])", Arrays.asList(CLIENT_TOOL, arguments, 2000));
    }

    // the statistics the toolbar counts, of the group i - getStatistics' `count` -, and the count picked from its answer
    private static final String COUNT = "{\"group\":\"i\",\"type\":\"count\"}";
    private static final String ROWS = "answer => answer.result.rows";

    // a name without its group names what it can mean alone: the form level's property of that name, else that of the one
    // group that has it, in the row the call names too; one that two groups have is refused
    @Test
    public void aNameWithoutItsGroupIsOfTheOnePropertyItNames() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPNames");
        select(cell(form, "name", "b"));
        String c = row(form, "name", "c").getAttribute("lsfusion-row");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"size\",\"row\":\"" + c + "\",\"value\":31}"));
        assertThat(row(form, "name", "c").locator("td[lsfusion-container='PROPERTY(size)']")).hasText("31");
        assertThat(row(form, "name", "b").locator("td[lsfusion-container='PROPERTY(size)']")).hasText("20");

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"note\",\"value\":\"noted\"}"));
        assertThat(form.locator("[lsfusion-container='PROPERTY(note)'] input")).hasValue("noted");

        String several = callForm("changeProperty", "{\"property\":\"name\",\"value\":\"d\"}");
        assertTrue(several, several.contains("'name' names no property of the form level, nor of one object group alone: a property several groups have is named with its group, '<group>.name'"));
    }

    // a method of the form the user is in
    private String callForm(String method, String args) {
        return call(CLIENT_TOOL, formMethod(method, args));
    }
    private static String formMethod(String method, String args) {
        return "{\"method\":\"" + method + "\",\"args\":" + args + ",\"form\":{}}";
    }

    // an agent's export answers the file, which a download would give the user: a grid's and a tree's, the tree's with
    // the item under a, though its node is hidden while a is closed
    @Test
    public void theClientToolAnswersTheWorkbookOfAGridAndOfATree() throws Exception {
        openItems();
        for (String table : new String[] {"i", "items"}) {
            JSONObject file = export(table);
            assertTrue(file.getInt("size") < 64 * 1024 && !file.has("url"));
            byte[] bytes = Base64.getDecoder().decode(file.getString("base64"));
            assertEquals(file.getInt("size"), bytes.length);
            assertTrue(table, workbook(bytes).contains(">c<"));
        }
    }

    // ... a workbook too big for the answer by its link, which gives the whole table, past the rows the page has read
    @Test
    public void theClientToolAnswersALinkToABigWorkbook() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedReport");
        loadWithAgent();
        Locator items = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(items.locator("td[lsfusion-container='PROPERTY(name)']").first()).isVisible();
        JSONObject file = export("i");
        assertTrue(file.getInt("size") >= 64 * 1024 && !file.has("base64"));
        String url = file.getString("url");
        assertTrue(url, url.contains("/file/static/") && url.contains("/lsfReport.xlsx"));
        APIResponse response = page.context().request().get(webClient() + url);
        assertEquals(200, response.status());
        byte[] bytes = response.body();
        assertEquals(file.getInt("size"), bytes.length);
        assertTrue(workbook(bytes).contains("Report item 5000"));
    }

    // The three rules an agent that opens no guidance is told by the descriptions (web-client/AGENTS.md): it changed data
    // with no question asked, put its filter back over the user's, and answered "Do you really want to delete" itself
    @Test
    public void theDescriptionsSayWhatTheUserDecides() {
        loadWithAgent();
        for (String[] said : new String[][] {{CLIENT_TOOL, "wait for a yes"},
                {CLIENT_TOOL, "Unless asked, do not undo a change you did not make"}, {OPERATION_TOOL, "the user decides the answer - ask"}}) {
            String description = (String) page.evaluate("name => window.uiWebMCPTools[name].description", said[0]);
            assertTrue(said[0] + ": " + description, description.contains(said[1]));
        }
    }

    private JSONObject export(String table) {
        JSONObject answer = new JSONObject(callForm("export", "{\"table\":\"" + table + "\"}"));
        // the first report may take longer than the ten seconds a call is answered in
        for (int i = 0; i < 2 && "running".equals(answer.optString("status")); i++)
            answer = new JSONObject(call(OPERATION_TOOL, operation(answer.getString("operation"))));
        JSONObject file = answer.getJSONObject("result");
        assertEquals("file", file.getString("type"));
        assertEquals("lsfReport.xlsx", file.getString("fileName"));
        assertEquals("xlsx", file.getString("extension"));
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", file.getString("mimeType"));
        return file;
    }

    // what the client's tool says of its methods
    private String methodsText() {
        return (String) page.evaluate("name => window.uiWebMCPTools[name].inputSchema.properties.method.description", CLIENT_TOOL);
    }

    // the controller of the form the user is in, kept as window.uiWebMCPController: an INTERNAL CLIENT action's function
    // is given it, and uiWebMCPKeep keeps it
    private void keepFormController() {
        page.evaluate("() => { window.uiWebMCPKeep = controller => { window.uiWebMCPController = controller; }; }");
        assertEquals("", call("lsfusion_eval", "{\"script\":\"run() { INTERNAL CLIENT 'uiWebMCPKeep'; }\",\"form\":{}}", VALUES));
    }

    // the page's own tool calls a method of the form the user is in, by the method's name, its arguments by theirs:
    // what the form's toolbar, sortings, filters and cells do, which the form shows. A value is JSON, a date its string
    @Test
    public void theClientToolCallsAMethodOfTheForm() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        assertEquals(CLIENT_TOOL + " error: the user is in no form", callForm("getStatistics", COUNT));
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        Locator names = form.locator("td[lsfusion-container='PROPERTY(name)']");
        assertThat(names).hasCount(3);

        // what the toolbar counts, the answer the method's: the statistics asked, the rest null
        assertEquals("{\"result\":{\"average\":null,\"checked\":null,\"distinct\":null,\"filled\":null,\"max\":null,\"maxLength\":null,\"median\":null,"
                + "\"min\":null,\"minLength\":null,\"mostFrequent\":null,\"mostFrequentCount\":null,\"negative\":null,\"range\":null,\"rows\":3,\"sum\":null}}",
                callForm("getStatistics", COUNT));
        assertEquals("null,55", call(CLIENT_TOOL, formMethod("getStatistics", "{\"group\":\"i\",\"type\":\"sum\",\"property\":\"quantity\"}"),
                "answer => [answer.result.rows, answer.result.sum].map(String).join()"));
        assertEquals("{\"result\":{\"average\":null,\"checked\":null,\"distinct\":3,\"filled\":3,\"max\":\"c\",\"maxLength\":1,\"median\":null,"
                + "\"min\":\"a\",\"minLength\":1,\"mostFrequent\":\"a\",\"mostFrequentCount\":1,\"negative\":null,\"range\":null,\"rows\":3,\"sum\":null}}",
                callForm("getStatistics", "{\"group\":\"i\",\"type\":\"all\",\"property\":\"name\"}"));

        // the sortings: all of them, and one of them
        assertEquals("{}", callForm("changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"quantity\",\"desc\":true}]}"));
        assertThat(names).hasText(new String[] {"c", "b", "a"});
        assertEquals("{}", callForm("changeOrders", "{\"table\":\"i\",\"orders\":{\"property\":\"quantity\",\"desc\":false}}"));
        assertThat(names).hasText(new String[] {"a", "b", "c"});

        // the user filters: all the conditions, one more - on a date, given as its string -, and none
        assertEquals("{}", callForm("changeFilters", "{\"table\":\"i\",\"conditions\":[{\"property\":\"quantity\",\"compare\":\">\",\"value\":10}]}"));
        assertThat(names).hasText(new String[] {"b", "c"});
        assertEquals("{}", callForm("changeFilters", "{\"table\":\"i\",\"conditions\":{\"property\":\"date\",\"compare\":\">=\",\"value\":\"2026-03-01\"}}"));
        assertThat(names).hasText(new String[] {"c"});
        assertEquals("1", call(CLIENT_TOOL, formMethod("getStatistics", COUNT), ROWS));
        assertEquals("{}", callForm("changeFilters", "{\"table\":\"i\",\"conditions\":[]}"));
        assertThat(names).hasText(new String[] {"a", "b", "c"});

        // a filter group's filter, selected and not
        assertEquals("{}", callForm("changeFilterGroup", "{\"filterGroup\":\"many\",\"index\":0}"));
        assertThat(names).hasText(new String[] {"b", "c"});
        assertEquals("{}", callForm("changeFilterGroup", "{\"filterGroup\":\"many\",\"index\":null}"));
        assertThat(names).hasText(new String[] {"a", "b", "c"});

        // a property of the current row: its value set - a date's by its string -, and its change run, an action's
        select(cell(form, "name", "b"));
        Locator row = row(form, "name", "b");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"value\":21}"));
        assertThat(row.locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("21");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.date\",\"value\":\"2026-12-31\"}"));
        assertEquals("1", call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP SUM 1 IF UiWebMCP.uiWebMCPDate(UiWebMCP.UiWebMCPItem i) = 2026_12_31; }\",\"form\":{}}", VALUES));
        Locator note = form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.touch\"}"));
        assertThat(note).hasValue("touched b");
        // ... named without its group, as the state names it inside the group: that of the one group that draws one of
        // that name - in the other calls that take a property alone too -, where none does refused as before
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"quantity\",\"value\":22}"));
        assertThat(row.locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("22");
        assertEquals("a", call(CLIENT_TOOL, formMethod("getValues", "{\"property\":\"name\",\"value\":\"a\",\"options\":{\"mode\":\"values\"}}"),
                "answer => answer.result.map(value => value.rawString).join()"));
        String noFilter = callForm("changeFilter", "{\"property\":\"name\",\"value\":\"c\"}");
        assertTrue(noFilter, noFilter.contains("'name' has no FILTER"));
        String unknown = callForm("changeProperty", "{\"property\":\"noSuch\",\"value\":1}");
        assertTrue(unknown, unknown.contains("'noSuch' names no property of the form level, nor of one object group alone: a property several groups have is named with its group, '<group>.noSuch'"));
        // ... and one of no group, set and set to none
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":\"noted\"}"));
        assertThat(note).hasValue("noted");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":null}"));
        assertThat(note).hasValue("");

        // the values the form suggests for a property, each as its strings
        assertEquals("[{\"displayString\":\"a\",\"rawString\":\"a\"},{\"displayString\":\"b\",\"rawString\":\"b\"},{\"displayString\":\"c\",\"rawString\":\"c\"}]",
                call(CLIENT_TOOL, "{\"method\":\"getValues\",\"args\":{\"property\":\"i.name\",\"value\":\"\",\"options\":{\"mode\":\"values\"}},\"form\":{}}",
                        "answer => JSON.stringify(window.uiWebMCPShape(answer.result).sort((a, b) => a.rawString < b.rawString ? -1 : 1))")); // in the server's order

        // a tree's group, opened to the last node and closed
        Locator nodes = form.locator("td[lsfusion-container='PROPERTY(node)']");
        assertThat(nodes).hasText(new String[] {"a", "b"});
        assertEquals("{}", callForm("expandAll", "{\"group\":\"t\"}"));
        assertThat(nodes).hasText(new String[] {"a", "c", "b"});
        assertEquals("{}", callForm("collapseAll", "{\"group\":\"t\"}"));
        assertThat(nodes).hasText(new String[] {"a", "b"});
    }

    // A DATETIME condition took midnight with milliseconds but refused both ways the agent gave it. The day alone
    // means its start: the equality leaves the item at midnight, the one a minute later is past it.
    @Test
    public void aDateTimeFilterTakesMidnightWithSecondsOrTheDayAlone() throws Exception {
        openItems();
        Locator names = form("UiWebMCP.uiWebMCPItems").locator("td[lsfusion-container='PROPERTY(name)']");
        assertEquals("{}", callForm("changeFilters", "{\"table\":\"i\",\"conditions\":[{\"property\":\"moment\",\"compare\":\">\",\"value\":\"2026-11-30T00:00:00\"}]}"));
        assertThat(names).hasText(new String[] {"b"});
        assertEquals("{}", callForm("changeFilters", "{\"table\":\"i\",\"conditions\":[{\"property\":\"moment\",\"compare\":\"=\",\"value\":\"2026-11-30\"}]}"));
        assertThat(names).hasText(new String[] {"a"});
    }

    // a value of a date class in a method's answer - the least, the greatest and the most frequent date of a column's
    // statistics - is its ISO string, as the form's state gives it and a call takes it back, whatever the browser's
    // time zone: not the Date a view's member is given, which JSON writes in UTC - the day before, 21:00, in a zone
    // east of it
    @Test
    @InTimeZone("Europe/Minsk")
    public void aDateInAnAnswerIsAsTheFormShowsIt() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        assertEquals("-180", String.valueOf(page.evaluate("() => new Date(2026, 0, 10).getTimezoneOffset()"))); // UTC+3
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
        assertEquals("[\"2026-01-10\",\"2026-03-10\",\"2026-01-10\"]", call(CLIENT_TOOL, formMethod("getStatistics", "{\"group\":\"i\",\"type\":\"all\",\"property\":\"date\"}"),
                "answer => JSON.stringify([answer.result.min, answer.result.max, answer.result.mostFrequent])"));
    }

    // The group's filter leaves only c, whose parent is a. The default lookup finds rows by the parent's name: c by a,
    // none by b, though the INPUT offers b - which the mode `change` gives, as the description says.
    @Test
    public void theClientToolsDefaultLookupFindsRowsAndChangeFindsOptions() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItem");
        assertThat(form.locator("[lsfusion-container='PROPERTY(parent)'] select option:checked")).hasText("a");

        String none = "{\"result\":[]}";
        assertEquals(none, callForm("getValues", "{\"property\":\"i.inputParent\",\"value\":\"b\"}"));
        assertEquals(none, callForm("getValues", "{\"property\":\"i.inputParent\",\"value\":\"b\",\"options\":{\"mode\":\"objects\"}}"));
        assertEquals("b", call(CLIENT_TOOL, formMethod("getValues", "{\"property\":\"i.inputParent\",\"value\":\"b\",\"options\":{\"mode\":\"change\"}}"),
                "answer => answer.result.map(value => value.rawString).join()"));

        String c = row(form, "rowName", "c").getAttribute("lsfusion-row");
        assertEquals(c, call(CLIENT_TOOL, formMethod("getValues", "{\"property\":\"i.inputParent\",\"value\":\"a\"}"),
                "answer => answer.result.map(value => value.key).join()"));
        String description = methodsText();
        assertTrue(description, description.contains("`objects` (the default), rows of the property's group found by its value"));
    }

    // An INPUT looks the parent up on the server. Its list leaves the item itself out, so the call gets the same
    // refusal for its name as for a name no item has. The parent stays the one the call set before.
    @Test
    public void theClientToolRefusesAValueTheInputDoesNotOffer() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItem");
        Locator picked = form.locator("[lsfusion-container='PROPERTY(parent)'] select option:checked");
        assertThat(picked).hasText("a");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.inputParent\",\"value\":\"b\"}"));
        assertThat(picked).hasText("b");
        for (String value : new String[] {"c", "z"})
            assertEquals(CLIENT_TOOL + " error: " + INPUT_CANCELLED, callForm("changeProperty", "{\"property\":\"i.inputParent\",\"value\":\"" + value + "\"}"));
        assertEquals("b", call("lsfusion_eval", parentOf("c"), VALUES));
        assertThat(picked).hasText("b");
    }

    // ... in a batch the answer names each call the server refused, the changes before it and after it made
    @Test
    public void theClientToolNamesTheCallsTheServerRefusesInABatch() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItem");
        Locator picked = form.locator("[lsfusion-container='PROPERTY(parent)'] select option:checked");
        assertThat(picked).hasText("a");
        String a = row(form, "rowName", "a").getAttribute("lsfusion-row");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"r\",\"row\":\"" + a + "\"}"));
        String self = "{\"property\":\"i.inputParent\",\"value\":\"c\"}";
        String refused = CLIENT_TOOL + " error: The server refused `batch[1]` (changeProperty): " + INPUT_CANCELLED + ".";
        assertEquals(refused + " The other calls were made.", callFormMethods(
                "changeProperty", "{\"property\":\"i.inputParent\",\"value\":\"b\"}",
                "changeProperty", self,
                "changeProperty", "{\"property\":\"r.panelParent\",\"row\":\"" + a + "\",\"value\":\"c\"}"));
        assertEquals("b", call("lsfusion_eval", parentOf("c"), VALUES));
        assertEquals("c", call("lsfusion_eval", parentOf("a"), VALUES));

        // picking the option already picked sends nothing: requests 0 and 1 belong to calls 1 and 2
        assertThat(picked).hasText("b");
        assertEquals(refused + " The server refused `batch[2]` (changeProperty): " + INPUT_CANCELLED + ". The other calls were made.", callFormMethods(
                "changeProperty", "{\"property\":\"i.parent\",\"value\":\"b\"}",
                "changeProperty", self,
                "changeProperty", "{\"property\":\"i.inputParent\",\"value\":\"z\"}"));

        // ... and a call the page refuses stops the later ones even when the server refuses an earlier one
        String stopped = callFormMethods(
                "changeProperty", self,
                "changeProperty", "{\"property\":\"i.parent\",\"value\":\"z\"}",
                "changeProperty", "{\"property\":\"i.inputParent\",\"value\":\"a\"}");
        assertTrue(stopped, stopped.startsWith(CLIENT_TOOL + " error: The server refused `batch[0]` (changeProperty): " + INPUT_CANCELLED
                + ". `batch[1]` (changeProperty) failed: ") && stopped.contains("'parent' has no option \"z\"")
                && stopped.endsWith(". The calls before it were sent, in one request. The calls after it were not made."));
        assertEquals("b", call("lsfusion_eval", parentOf("c"), VALUES));
    }

    // a property drawn as a selection - its cell the options, its change a pick of one of them, as the page's element of
    // it sends (select.js) - takes the text of the option as the page shows it, as a member's change does: the parent of
    // the item c picked among the items, and then none; a text no option has is refused, and so is the same selection
    // the form does not show, whose options are not on the page. A panel has the options of its group's current row: a
    // selection there is changed in that row, another named is refused - and so is a selection in the rows of a table,
    // which keeps the options for its own cells
    @Test
    public void theClientToolPicksAnOptionOfASelection() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItem");
        Locator picked = form.locator("[lsfusion-container='PROPERTY(parent)'] select option:checked");
        assertThat(picked).hasText("a");

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.parent\",\"value\":\"b\"}"));
        assertThat(picked).hasText("b");
        assertEquals("b", call("lsfusion_eval", parentOf("c"), VALUES));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.parent\",\"value\":null}"));
        assertEquals("none", call("lsfusion_eval", parentOf("c"), VALUES));
        String error = CLIENT_TOOL + " error: ";
        String refusal = callForm("changeProperty", "{\"property\":\"i.parent\",\"value\":\"z\"}");
        assertTrue(refusal, refusal.startsWith(error) && refusal.contains("'parent' has no option \"z\""
                + " among those the form offers - its filters may leave one out"));
        // ... and the values its change would look up by text: it takes an option or the value to set
        refusal = callForm("getValues", "{\"property\":\"i.parent\",\"value\":\"\",\"options\":{\"mode\":\"change\"}}");
        assertTrue(refusal, refusal.startsWith(error) && refusal.contains("'parent' is a selection, changed by its options:"
                + " they are all in its select.list, its change taking one of them or the value to set"));
        refusal = callForm("changeProperty", "{\"property\":\"i.hiddenParent\",\"value\":null}");
        assertTrue(refusal, refusal.startsWith(error) && refusal.contains("'hiddenParent' is a selection the form does not show now"));

        String a = row(form, "rowName", "a").getAttribute("lsfusion-row"), b = row(form, "rowName", "b").getAttribute("lsfusion-row");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"r\",\"row\":\"" + a + "\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"r.panelParent\",\"row\":\"" + a + "\",\"value\":\"c\"}"));
        assertEquals("c", call("lsfusion_eval", parentOf("a"), VALUES));
        refusal = callForm("changeProperty", "{\"property\":\"r.panelParent\",\"row\":\"" + b + "\",\"value\":\"c\"}");
        assertTrue(refusal, refusal.startsWith(error) && refusal.contains("'panelParent' is a selection drawn in a panel, which has the options of the current object of 'r' only"));
        refusal = callForm("changeProperty", "{\"property\":\"r.rowParent\",\"value\":\"b\"}");
        assertTrue(refusal, refusal.startsWith(error) && refusal.contains("'rowParent' is a selection drawn in the rows of a table"));
        assertEquals("none", call("lsfusion_eval", parentOf("b"), VALUES));
    }
    // ... the script reading the parent of an item, in the form's session
    private static String parentOf(String item) {
        return "{\"script\":\"run() { RETURN GROUP MAX (OVERRIDE UiWebMCP.uiWebMCPNameParent(UiWebMCP.UiWebMCPItem i), 'none')"
                + " IF UiWebMCP.uiWebMCPName(i) = '" + item + "'; }\",\"form\":{}}";
    }

    // ... and so does a selection a React view draws, whose options the view's own cells hold (UiSelect's view, which
    // draws a button for each option): in one batch, the status of the order the form shows first and the tags of the
    // other, named by its key - two picks of a selection of several values, a batch in the batch; one of them, red, the
    // first order has, so a pick made against the first order's options would leave it out
    @Test
    public void theClientToolPicksAnOptionOfASelectionAReactViewDraws() throws Exception {
        String first = "1-" + System.nanoTime(), second = "2-" + System.nanoTime();
        exec("UiSelect.uiSelectSeed", first, second);
        loadWithAgent();
        Locator form = open("UiSelect.uiSelect", "UiSelect.uiSelectPicked");
        assertThat(form.getByText("ps Done")).isVisible(); // the options have come
        String key = (String) page.evaluate("() => String(window.uiSelectData.o.list[1].key)");
        List<String> requests = requests(request -> request.method().equals("POST"));
        assertEquals("{}", callFormMethods(
                "changeProperty", "{\"property\":\"o.panelStatus\",\"value\":\"Done\"}",
                "changeProperty", "{\"property\":\"o.uiSelectTags\",\"row\":\"" + key + "\",\"value\":[\"blue\",\"red\"]}"));
        assertEquals(1, count(requests, "ExecuteBatch"));
        page.waitForFunction("() => window.uiSelectData.o.panelStatus.value === 'Done'");
        assertEquals("Done / blue, red", call("lsfusion_eval", "{\"script\":\"run() { RETURN CONCAT ' / ', UiSelect.uiSelectNameStatus(UiSelect.uiSelectOrder('"
                + first + "')), UiSelect.uiSelectTags(UiSelect.uiSelectOrder('" + second + "')); }\",\"form\":{}}", VALUES));
    }

    // what is no call of the tool the page says, there being no server to say it; and what the form refuses is the
    // tool's failure, with the form's reason
    @Test
    public void theClientToolSaysWhatIsWrongWithACall() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3); // the user is in the form
        String error = CLIENT_TOOL + " error: ";
        assertEquals(error + "the call must be an object of method, args, batch, form, state", call(CLIENT_TOOL, "null"));
        assertEquals(error + "unknown field `group`: the call has method, args, batch, form, state", call(CLIENT_TOOL, "{\"method\":\"getStatistics\",\"group\":\"i\"}"));
        assertEquals(error + "the call needs `method`, `batch` or `state`", call(CLIENT_TOOL, "{}"));
        assertEquals(error + "`args` is given with `method`", call(CLIENT_TOOL, "{\"args\":{},\"state\":{}}"));
        // a method that takes an element is not one of the tool's
        String methods = callForm("startEditing", "{}");
        assertTrue(methods, methods.startsWith(error + "`method` must be one of changeObject, changeProperty, getValues, ") && !methods.contains("startEditing"));
        // ... and whose a method is, the form says: a form's method with no form, the navigator's with one
        assertEquals(error + "`getStatistics` is a method of a form: it is called with `form` - `{}` for the form the user is in",
                call(CLIENT_TOOL, "{\"method\":\"getStatistics\",\"args\":" + COUNT + "}"));
        // ... a name both have, `activate`, by the argument that is the other's
        assertEquals(error + "`activate` with `element` is a method of the navigator: it is called with no `form`", callForm("activate", "{\"element\":\"UiWebMCP.uiWebMCP\"}"));
        assertEquals(error + "unknown field `group`: `args` of close has no fields", callForm("close", "{\"group\":\"i\"}"));
        assertEquals(error + "`method` must be one of activate - or, with `form`, a method of a form", call(CLIENT_TOOL, "{\"method\":\"startEditing\"}"));
        assertEquals(error + "unknown field `table`: `args` of getStatistics has group, type, property, column", callForm("getStatistics", "{\"table\":\"i\"}"));
        assertEquals(error + "`args` of getStatistics must be an object of group, type, property, column", callForm("getStatistics", "[\"i\"]"));
        // ... an argument the method cannot do without, left out, by its field - the method, which takes its arguments
        // in their order, would refuse the one in its place, by the words of its positional call. COUNT needs
        // neither `property` nor `column`
        assertEquals(error + "missing field `group`: `args` of getStatistics needs group, type", callForm("getStatistics", "{\"type\":\"count\"}"));
        assertEquals(error + "missing field `table`: `args` of changeOrders needs table, orders",
                callForm("changeOrders", "{\"orders\":[{\"property\":\"quantity\",\"desc\":true}]}"));
        assertEquals(error + "missing field `element`: `args` of activate needs element", call(CLIENT_TOOL, "{\"method\":\"activate\"}"));
        assertEquals(error + "`batch[0]`: missing field `filterGroup`: `args` of changeFilterGroup needs filterGroup", callFormMethods("changeFilterGroup", "{\"index\":0}"));
        // ... an argument given as null is given: the method refuses it, as its own
        String nullGroup = callForm("getStatistics", "{\"group\":null,\"type\":\"count\"}");
        assertTrue(nullGroup, nullGroup.startsWith(error) && nullGroup.contains("takes the name of an object group or of a tree, as a string"));
        assertEquals(error + "`form` must be an object of name, label, window, each a string - `{}` for the form the user is in",
                call(CLIENT_TOOL, "{\"method\":\"getStatistics\",\"args\":" + COUNT + ",\"form\":\"UiWebMCP.uiWebMCPItems\"}"));

        for (String[] refused : new String[][] {
                {"getStatistics", "{\"group\":\"none\",\"type\":\"count\"}", "unknown object group or tree 'none'"},
                {"changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"none\",\"desc\":true}]}", "order 0: unknown property 'none' of object group 'i'"},
                // ... with the names like it the group draws
                {"changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"Quantity(i)\",\"desc\":true}]}", "order 0: unknown property 'Quantity(i)' of object group 'i'; the group draws 'quantity'"},
                {"changeProperty", "{\"property\":\"i.date\",\"value\":\"31.12.2026\"}", "\"31.12.2026\" is not a date"},
                {"changeProperty", "{\"property\":\"i.date\",\"value\":\"2026-02-30\"}", "\"2026-02-30\" is not a date"},
                // no JS coercion: "many" was written as 0, true as 1
                {"changeProperty", "{\"property\":\"i.quantity\",\"value\":\"many\"}", "\"many\" is not a number"},
                {"changeProperty", "{\"property\":\"i.quantity\",\"value\":true}", "true is not a number"},
                // a tree has no first row to move to, and no selection
                {"changeObject", "{\"group\":\"t\",\"row\":{\"to\":\"end\"}}", "'t' has no selection"},
                {"selectAll", "{\"group\":\"t\"}", "'t' has no selection"}}) {
            String refusal = callForm(refused[0], refused[1]);
            assertTrue(refusal, refusal.startsWith(error) && refusal.contains(refused[2]));
        }
    }

    // several calls of methods of the form the user is in, in one: `methodsAndArgs` is a method's name, then its arguments
    private String callFormMethods(String... methodsAndArgs) {
        return call(CLIENT_TOOL, formMethods(methodsAndArgs));
    }
    // ... the call's arguments
    private static String formMethods(String... methodsAndArgs) {
        List<String> calls = new ArrayList<>();
        for (int i = 0; i < methodsAndArgs.length; i += 2)
            calls.add("{\"method\":\"" + methodsAndArgs[i] + "\",\"args\":" + methodsAndArgs[i + 1] + "}");
        return "{\"batch\":[" + String.join(",", calls) + "],\"form\":{}}";
    }

    // several calls in one, `batch`: made in the form's batch, their changes sent in one request in their order, each
    // seeing what the calls before it changed as the page has it - a row made the current one is the row of a change
    // given none. Every call is checked before any is made - a method that answers something is called alone -, and the
    // first one that fails stops them: on the page - a throw -, what the calls before it changed is sent, the calls
    // after it are not made; on the server, what the server made before the failure stays in the form's session
    @Test
    public void theClientToolMakesCallsInOneBatch() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        Locator names = form.locator("td[lsfusion-container='PROPERTY(name)']");
        assertThat(names).hasCount(3);
        String error = CLIENT_TOOL + " error: ";
        String desc = "{\"table\":\"i\",\"orders\":[{\"property\":\"quantity\",\"desc\":true}]}";
        String many = "{\"table\":\"i\",\"conditions\":[{\"property\":\"quantity\",\"compare\":\">\",\"value\":10}]}";

        // a filter and a sorting, a row made the current one and a value changed in it: one request
        String b = row(form, "name", "b").getAttribute("lsfusion-row");
        List<String> requests = requests(request -> request.method().equals("POST"));
        assertEquals("{}", callFormMethods(
                "changeFilters", many,
                "changeOrders", desc,
                "changeObject", "{\"group\":\"i\",\"row\":\"" + b + "\"}",
                "changeProperty", "{\"property\":\"i.quantity\",\"value\":21}"));
        assertThat(names).hasText(new String[] {"c", "b"});
        assertThat(row(form, "name", "b").locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("21");
        assertEquals(1, count(requests, "ExecuteBatch"));
        // ... none of the four apart from it - a request the form makes of itself, as a page size after a resize, may go
        assertEquals(requests.toString(), 0, requests.stream().filter(body -> !body.contains(signature("ExecuteBatch")) && Stream.of("SetUserFilters",
                "SetPropertyOrders", "ChangeGroupObject", "ExecuteEventAction").anyMatch(kind -> body.contains(signature(kind)))).count());
        assertEquals("51", call(CLIENT_TOOL, formMethod("getStatistics", "{\"group\":\"i\",\"type\":\"sum\",\"property\":\"quantity\"}"),
                "answer => answer.result.sum")); // the one call, as it was

        // a call that is none, or that answers something, is refused before any is made: the sorting is not changed back
        assertEquals(error + "`batch[1]`: `getStatistics` is not made in `batch`, which carries changes only: it is called alone, with `method`",
                callFormMethods("changeOrders", "{\"table\":\"i\",\"orders\":[]}", "getStatistics", COUNT));
        assertEquals(error + "`batch[1]`: unknown field `table`: `args` of expandAll has group",
                callFormMethods("changeOrders", "{\"table\":\"i\",\"orders\":[]}", "expandAll", "{\"table\":\"i\"}"));
        assertEquals(error + "`batch[0]`: unknown field `form`: a call has method, args",
                call(CLIENT_TOOL, "{\"batch\":[{\"method\":\"update\",\"args\":{\"group\":\"i\"},\"form\":{}}],\"form\":{}}"));
        assertThat(names).hasText(new String[] {"c", "b"});
        assertEquals(error + "the call has `method` and `args`, or `batch`, not both",
                call(CLIENT_TOOL, "{\"method\":\"update\",\"batch\":[],\"form\":{}}"));
        assertEquals(error + "`batch` must be a non-empty array of calls, each an object of method, args", call(CLIENT_TOOL, "{\"batch\":[],\"form\":{}}"));
        assertEquals(error + "`batch` contains calls of a form's methods: it is given with `form` - `{}` for the form the user is in",
                call(CLIENT_TOOL, "{\"batch\":[{\"method\":\"update\",\"args\":{\"group\":\"i\"}}]}"));

        // a call that throws - which the controller's method does with a property the group has not: the calls before
        // it sent, the one after it not made - the sorting is not changed
        keepFormController();
        assertEquals("thrown", page.evaluate("() => { try { window.uiWebMCPController.changeOrders('i', [{property: 'none', desc: true}]); return 'not thrown'; }"
                + " catch (e) { return 'thrown'; } }"));
        String thrown = callFormMethods(
                "changeFilters", "{\"table\":\"i\",\"conditions\":[]}",
                "changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"none\",\"desc\":true}]}",
                "changeOrders", "{\"table\":\"i\",\"orders\":[]}");
        assertTrue(thrown, thrown.startsWith(error + "`batch[1]` (changeOrders) failed: ") && thrown.contains("unknown property 'none'")
                && thrown.endsWith(". The calls before it were made, in one request. The calls after it were not made."));
        assertThat(names).hasText(new String[] {"c", "b", "a"});

        // a request the server fails: what it made before the failure stays done. The box saying why is shown to the user,
        // and the call waits for it till it is closed, its answer the failure then
        String[] failing = interim(8, CLIENT_TOOL, formMethods(
                "changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":\"before the failure\"}",
                "changeProperty", "{\"property\":\"uiWebMCPCrash\"}"));
        assertFailureShown(failing, "uiWebMCPCrash: the action failed");
        String failed = call(OPERATION_TOOL, operation(failing[1], "close"));
        assertTrue(failed, failed.startsWith(error + "The server failed the calls' request: ") && failed.contains("uiWebMCPCrash: the action failed")
                && failed.endsWith(". What the server made before the failure stays done, nothing is taken back."));
        assertThat(dialog("uiWebMCPCrash: the action failed")).hasCount(0);
        reported("uiWebMCPCrash: the action failed");
        assertEquals("before the failure", call("lsfusion_eval", "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPNote(); }\",\"form\":{}}", VALUES));
    }

    // the form's controller makes a row the current one by the handle a lookup gives it, of a row the client has not
    // read - past the rows the form reads at once -: the form reads the rows around it and stands on it
    @Test
    public void aRowTheClientHasNotReadIsTheCurrentOneOnceChosen() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedMany");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(row(form, "name", "a")).hasCount(1);
        assertThat(row(form, "name", "far")).hasCount(0);
        keepFormController();
        page.evaluate("() => window.uiWebMCPController.getValues('i.name', 'far').then(answer => window.uiWebMCPController.changeObject('i',"
                + " answer.data.find(value => value.rawString === 'far').objects))");
        assertEquals("far", page.evaluate("() => { const current = window.uiWebMCPController.state({groups: ['i'], count: 0}).groups.i.current;"
                + " return current && current.cells.name.value; }"));
        assertThat(row(form, "name", "far")).hasCount(1);
    }

    // what the agent names it reads on the page: a property by the name on what shows it, a row by the group and the
    // key on its element. A row it sees it makes the current one, whose properties it then changes, and a node of a
    // tree it opens and closes; a key that is no row the form has of the group is refused
    @Test
    public void theClientToolTakesARowAsThePageShowsIt() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        Locator names = form.locator("td[lsfusion-container='PROPERTY(name)']");
        assertThat(names).hasCount(3);

        // a property's name as the methods take it, on its cells, on its column's header and on its field
        assertThat(names.first()).hasAttribute("lsfusion-property", "i.name");
        assertThat(form.locator("th[lsfusion-property='i.quantity']")).hasCount(1);
        assertThat(form.locator("td[lsfusion-property='t.node']")).hasCount(2);
        Locator note = form.locator("[lsfusion-property='uiWebMCPNote'] input");
        assertThat(note).hasCount(1);

        // a row of the grid made the current one, by its key - a string as the page has it, and the number it is
        Locator b = row(form, "name", "b"), c = row(form, "name", "c");
        assertThat(b).hasAttribute("lsfusion-group", "i");
        String cKey = c.getAttribute("lsfusion-row");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":\"" + b.getAttribute("lsfusion-row") + "\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.touch\"}"));
        assertThat(note).hasValue("touched b");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + cKey + "}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"value\":31}"));
        assertThat(c.locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("31");
        // ... and a property changed in a row that is not the current one, by the row's key beside the property: its
        // value set, its change run, its suggestions asked - the current row staying the one it was
        String bKey = b.getAttribute("lsfusion-row");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"row\":" + bKey + ",\"value\":22}"));
        assertThat(b.locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("22");
        assertThat(c.locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("31");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.touch\",\"row\":\"" + bKey + "\"}"));
        assertThat(note).hasValue("touched b");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.touch\"}")); // the current row is still c
        assertThat(note).hasValue("touched c");
        String suggested = call(CLIENT_TOOL, "{\"method\":\"getValues\",\"args\":{\"property\":\"i.name\",\"row\":" + bKey + ",\"value\":\"\",\"options\":{\"mode\":\"values\"}},\"form\":{}}",
                "answer => JSON.stringify(answer.result.map(value => value.rawString).sort())");
        assertEquals("[\"a\",\"b\",\"c\"]", suggested);
        // ... the key staying the row's as its element is used for another row: the rows sorted the other way round
        assertEquals("{}", callForm("changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"name\",\"desc\":true}]}"));
        assertThat(names).hasText(new String[] {"c", "b", "a"});
        assertThat(form.locator("tr[lsfusion-group='i']").first()).hasAttribute("lsfusion-row", cKey);
        assertThat(c).hasAttribute("lsfusion-row", cKey);

        // a node of the tree: a row of its group once the form has it - not before its node is opened, nor after that
        // is closed -, by its key or its objects' values
        Locator nodes = form.locator("td[lsfusion-container='PROPERTY(node)']");
        assertThat(nodes).hasText(new String[] {"a", "b"});
        Locator a = row(form, "node", "a");
        assertThat(a).hasAttribute("lsfusion-group", "t");
        String aKey = a.getAttribute("lsfusion-row");
        String error = CLIENT_TOOL + " error: ";
        String noRow = error + "'" + cKey + "' is no row the form has of group 't': a row is named by its key, as the state gives it, or by"
                + " the values of its objects, `{object: value}`, each by its name - t";
        assertEquals(noRow, callForm("changeObject", "{\"group\":\"t\",\"row\":" + cKey + "}"));
        assertEquals("{}", callForm("expand", "{\"group\":\"t\",\"row\":" + aKey + "}"));
        assertThat(nodes).hasText(new String[] {"a", "c", "b"});
        assertThat(row(form, "node", "c")).hasAttribute("lsfusion-row", cKey);
        assertEquals("{}", callForm("changeObject", "{\"group\":\"t\",\"row\":" + cKey + "}"));
        assertEquals("{}", callForm("collapse", "{\"group\":\"t\",\"row\":{\"t\":" + aKey + "}}"));
        assertThat(nodes).hasText(new String[] {"a", "b"});
        assertEquals(noRow, callForm("changeObject", "{\"group\":\"t\",\"row\":" + cKey + "}"));

        // ... and what the method says of the row, and of a group that is none
        for (String[] refused : new String[][] {
                {"expand", "{\"group\":\"i\",\"row\":" + cKey + "}", "'i' is not a group of a tree"},
                {"changeObject", "{\"group\":\"none\",\"row\":" + cKey + "}", "unknown object group 'none'"},
                // ... a row given as null - left out, the call is refused before the method, by its field
                {"changeObject", "{\"group\":\"i\",\"row\":null}", "expects a row of 'i'"},
                {"changeObject", "{\"group\":\"i\"}", "missing field `row`: `args` of changeObject needs group, row"},
                // ... beside a property: a key that is no row of the property's group, and a property that has no rows
                {"changeProperty", "{\"property\":\"i.quantity\",\"row\":0,\"value\":1}", "the call names no row of group 'i' the form shows"},
                {"getValues", "{\"property\":\"i.name\",\"row\":0,\"value\":\"\"}", "the call names no row of group 'i' the form shows"},
                // ... a column, beside the options, of a property not grouped in columns
                {"getValues", "{\"property\":\"i.name\",\"value\":\"\",\"column\":0}", "'name' is not grouped in columns, so there is no column to name"},
                {"changeProperty", "{\"property\":\"uiWebMCPNote\",\"row\":" + cKey + ",\"value\":\"x\"}", "'uiWebMCPNote' names a property of the form level, which has no rows"},
                // ... with no value too, where the key would be taken for the value
                {"changeProperty", "{\"property\":\"uiWebMCPNote\",\"row\":" + cKey + "}", "'uiWebMCPNote' names a property of the form level, which has no rows"},
                // ... and an object that names no row of it, by the values of objects it has not
                {"changeProperty", "{\"property\":\"i.quantity\",\"row\":{\"to\":\"end\"}}", "{\"to\":\"end\"} is no row the form has of group 'i'"},
                {"getValues", "{\"property\":\"i.name\",\"row\":" + cKey + ",\"value\":\"\",\"options\":[]}", "the options argument must be an object"}}) {
            String refusal = callForm(refused[0], refused[1]);
            assertTrue(refusal, refusal.startsWith(error) && refusal.contains(refused[2]));
        }
    }

    // a property grouped in COLUMNS is named with its column, `column` last, beside the row - its key as the form's
    // state gives it, or its objects' values -: getValues suggests the values of that column, changeProperty changes the
    // cell of the row in that column alone; with no column both are refused, saying how a column is named
    @Test
    public void aMethodNamesTheColumnOfAPropertyInColumns() throws Exception {
        String s = String.valueOf(System.nanoTime());
        exec("UiReactColumns.uiRcSeed", s);
        loadWithAgent();
        Locator form = open("UiReactColumns.uiRc", "UiReactColumns.uiRcBoard");
        assertThat(form.locator(".ui-rc-caption")).hasText(new String[] {s + "-A", s + "-B"});
        assertThat(form.locator(".ui-rc-name")).hasText(new String[] {s + "-1", s + "-2"}); // the first row the current one
        String groups = "{\"form\":{},\"state\":{\"groups\":[\"i\"]}}", items = "answer => JSON.stringify(answer.groups.i.";
        String a = state(groups, items + "properties.qty.columns[0].key)"),
                b = state(groups, items + "properties.qty.columns[1].objectValues)"),
                second = state(groups, items + "rows[1].key)");
        String values = "{\"property\":\"i.label\",\"value\":\"\",\"options\":{\"mode\":\"values\"}";
        String suggested = "answer => JSON.stringify(answer.result.map(value => value.rawString).sort())";
        assertEquals("[\"L11\",\"L21\"]", call(CLIENT_TOOL, formMethod("getValues", values + ",\"column\":" + a + "}"), suggested));
        assertEquals("[\"L12\",\"L22\"]", call(CLIENT_TOOL, formMethod("getValues", values + ",\"column\":" + b + "}"), suggested));

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.qty\",\"row\":" + second + ",\"value\":55,\"column\":" + b + "}"));
        check("UiReactColumns.uiRcCheckQty", s + "-2", s + "-B", "55");
        check("UiReactColumns.uiRcCheckQty", s + "-2", s + "-A", "21");
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-B", "12");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.qty\",\"value\":33,\"column\":" + a + "}")); // the current row's
        check("UiReactColumns.uiRcCheckQty", s + "-1", s + "-A", "33");

        String error = CLIENT_TOOL + " error: ";
        for (String[] refused : new String[][] {{"getValues", values + "}", "label"}, {"changeProperty", "{\"property\":\"i.qty\",\"value\":1}", "qty"}}) {
            String refusal = callForm(refused[0], refused[1]);
            assertTrue(refusal, refusal.startsWith(error) && refusal.contains("'" + refused[2] + "' is grouped in columns: name the column"));
        }
        close(form);
    }

    // ... and a row a React view draws, which has the key in its rows: the tool finds it among the rows the form has,
    // whoever draws them
    @Test
    public void theClientToolTakesARowAReactViewDraws() throws Exception {
        exec("UiReactGrid.uiRgSeed", "5");
        loadWithAgent();
        open("UiReactGrid.uiRg", "UiReactGrid.uiRgGrid");
        View view = view("window.uiRgView", "const rows = data && data.i ? data.i.list : [], current = rows.find(row => row.current);");
        view.waitFor("current && current.number.value === 1");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + view.value("String(rows[2].key)") + "}"));
        view.waitFor("current.number.value === 3");
        assertEquals(CLIENT_TOOL + " error: the call names no row of group 'i' the form shows: its list, as its filters leave it, has no such row, or the form does not show the list now",
                callForm("changeObject", "{\"group\":\"i\",\"row\":0}"));
    }

    // a value the form suggests for a property, from the objects lookup, is of a row of the property's group: the answer
    // gives the row's key - the one the page shows on the row's element, of a group of one object its object's id -,
    // which a call takes back as its `row`: the row made the current one, a property changed in it
    @Test
    public void aRowTheFormSuggestsIsTheRowACallTakes() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        Locator names = form.locator("td[lsfusion-container='PROPERTY(name)']");
        assertThat(names).hasCount(3);
        Locator note = form.locator("[lsfusion-property='uiWebMCPNote'] input");

        String lookup = "{\"method\":\"getValues\",\"args\":{\"property\":\"i.name\",\"value\":\"\"},\"form\":{}}";
        String found = call(CLIENT_TOOL, lookup, "answer => JSON.stringify(answer.result.map(value => [value.rawString, value.key]).sort())");
        String aKey = row(form, "name", "a").getAttribute("lsfusion-row"), bKey = row(form, "name", "b").getAttribute("lsfusion-row"),
                cKey = row(form, "name", "c").getAttribute("lsfusion-row");
        assertEquals("[[\"a\"," + aKey + "],[\"b\"," + bKey + "],[\"c\"," + cKey + "]]", found);
        assertEquals(cKey, call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP MAX LONG(i) IF UiWebMCP.uiWebMCPName(i) = 'c'; }\",\"form\":{}}", VALUES));
        // ... and its objects' values by their names, as the state gives a row's
        assertEquals("{\"i\":" + cKey + "}", call(CLIENT_TOOL, lookup, "answer => JSON.stringify(answer.result.find(value => value.rawString === 'c').objectValues)"));

        // ... given back as `row`, as the answer has it
        String c = call(CLIENT_TOOL, lookup, "answer => JSON.stringify(answer.result.find(value => value.rawString === 'c').key)");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + c + "}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.touch\"}"));
        assertThat(note).hasValue("touched c");
        String b = call(CLIENT_TOOL, lookup, "answer => JSON.stringify(answer.result.find(value => value.rawString === 'b').key)");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"row\":" + b + ",\"value\":23}"));
        assertThat(row(form, "name", "b").locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("23");
    }

    // ... and a row the client does not have, past the rows the form reads at once, by its key - its object's id, known
    // from anywhere, getValues answering it too -: a property changed in it, alone and in a batch with its action run,
    // its values looked up, as many more as the call asks, the row made the current one, which the next call's property
    // is changed in, the server finding the row in each request among the rows the group's list has, as its filters
    // leave it - an object made in the form's session, not saved yet, too. Made the current one alone, not in a batch,
    // whose later calls would take the current row the page has. An object a filter of the form leaves out, an id of no
    // object, and an object the user's filter leaves out the server refuses the call - as a controller's call, with no
    // failure the user is shown; a lookup as its answer
    @Test
    public void aRowTheClientDoesNotHaveIsNamedByItsObjectsId() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedMany");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(row(form, "name", "a")).hasCount(1);
        assertThat(row(form, "name", "far")).hasCount(0);
        Locator note = form.locator("[lsfusion-property='uiWebMCPNote'] input");
        String id = "{\"script\":\"run() { RETURN GROUP MAX LONG(i) IF UiWebMCP.uiWebMCPName(i) = '%s'; }\",\"form\":{}}";
        String far = call("lsfusion_eval", String.format(id, "far"), VALUES), hidden = call("lsfusion_eval", String.format(id, "hidden"), VALUES),
                n400 = call("lsfusion_eval", String.format(id, "n400"), VALUES);
        String quantityOf = "{\"script\":\"run() { RETURN GROUP MAX UiWebMCP.uiWebMCPQuantity(UiWebMCP.UiWebMCPItem i) IF UiWebMCP.uiWebMCPName(i) = '%s'; }\",\"form\":{}}";
        String quantity = String.format(quantityOf, "far");
        String current = "{\"form\":{},\"state\":{\"groups\":[\"i\"],\"count\":0}}";

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"row\":" + far + ",\"value\":7}"));
        assertEquals("7", call("lsfusion_eval", quantity, VALUES));
        // ... in a batch: the answer names the call whose row the server refused, the batch's other calls made
        String reason = "the call names no row of group 'i' the form shows: its list, as its filters leave it, has no such row, or the form does not show the list now";
        String refusedInBatch = call(CLIENT_TOOL, "{\"batch\":[{\"method\":\"changeProperty\",\"args\":{\"property\":\"i.quantity\",\"row\":" + far + ",\"value\":8}},"
                + "{\"method\":\"changeProperty\",\"args\":{\"property\":\"i.quantity\",\"row\":" + hidden + ",\"value\":1}},"
                + "{\"method\":\"changeProperty\",\"args\":{\"property\":\"i.quantity\",\"row\":" + n400 + ",\"value\":3}},"
                + "{\"method\":\"changeProperty\",\"args\":{\"property\":\"i.touch\",\"row\":" + far + "}}],\"form\":{}}");
        assertEquals(CLIENT_TOOL + " error: The server refused `batch[1]` (changeProperty): " + reason + ". The other calls were made.", refusedInBatch);
        assertEquals("8", call("lsfusion_eval", quantity, VALUES));
        assertEquals("3", call("lsfusion_eval", String.format(quantityOf, "n400"), VALUES));
        assertNotEquals("1", call("lsfusion_eval", String.format(quantityOf, "hidden"), VALUES));
        assertThat(note).hasValue("touched far");
        // ... its values looked up, in the request the form queues: as many more as the call asks, and refused where the
        // list has no row of that id
        String lookup = "{\"method\":\"getValues\",\"args\":{\"property\":\"i.name\",\"row\":%s,\"value\":\"%s\",\"options\":{%s}},\"form\":{}}";
        assertEquals("true", call(CLIENT_TOOL, String.format(lookup, far, "far", "\"mode\":\"values\""), "answer => String(answer.result.some(value => value.rawString === 'far'))"));
        String length = "answer => String(answer.result.length)";
        int fewer = Integer.parseInt(call(CLIENT_TOOL, String.format(lookup, far, "n", ""), length));
        assertEquals(fewer + 3, Integer.parseInt(call(CLIENT_TOOL, String.format(lookup, far, "n", "\"count\":3"), length)));
        String noRow = call(CLIENT_TOOL, String.format(lookup, hidden, "", ""));
        assertTrue(noRow, noRow.startsWith(CLIENT_TOOL + " error: ") && noRow.endsWith(reason));
        String batch = call(CLIENT_TOOL, "{\"batch\":[{\"method\":\"changeObject\",\"args\":{\"group\":\"i\",\"row\":" + far + "}},"
                + "{\"method\":\"changeProperty\",\"args\":{\"property\":\"i.quantity\",\"value\":8}}],\"form\":{}}");
        assertEquals(CLIENT_TOOL + " error: `batch[0]` (changeObject) failed: '" + far + "' names a row of group 'i' the client has not read, which becomes"
                + " the current one when the server answers: a call beside a group takes it alone, not in `batch`. The calls after it were not made.", batch);
        String refused = CLIENT_TOOL + " error: " + reason;
        String before = state(current, "answer => answer.groups.i.current.key");
        for (String none : new String[] {hidden, "0"})
            assertEquals(refused, callForm("changeObject", "{\"group\":\"i\",\"row\":" + none + "}"));
        assertEquals(before, state(current, "answer => answer.groups.i.current.key"));

        // ... and an object made in the form's session, not saved yet: a property changed in it, the row made the current one
        assertEquals("", call("lsfusion_eval", "{\"script\":\"run() { NEW i = UiWebMCP.UiWebMCPItem { UiWebMCP.uiWebMCPName(i) <- 'fresh'; } }\",\"form\":{}}", VALUES));
        String fresh = call("lsfusion_eval", String.format(id, "fresh"), VALUES);
        assertThat(row(form, "name", "fresh")).hasCount(0);
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"row\":" + fresh + ",\"value\":11}"));
        assertEquals("11", call("lsfusion_eval", String.format(quantityOf, "fresh"), VALUES));
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + fresh + "}"));
        assertEquals(fresh + " fresh", state(current, "answer => answer.groups.i.current.key + ' ' + answer.groups.i.current.cells.name.value"));

        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + far + "}"));
        assertEquals(far + " far", state(current, "answer => answer.groups.i.current.key + ' ' + answer.groups.i.current.cells.name.value"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"value\":9}"));
        assertEquals("9", call("lsfusion_eval", quantity, VALUES));
        assertEquals(far, call(CLIENT_TOOL, "{\"method\":\"getValues\",\"args\":{\"property\":\"i.name\",\"value\":\"far\"},\"form\":{}}",
                "answer => JSON.stringify(answer.result.find(value => value.rawString === 'far').key)"));

        assertEquals("{}", callForm("changeFilters", "{\"table\":\"i\",\"conditions\":[{\"property\":\"name\",\"value\":\"a\"}]}"));
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasText(new String[] {"a"});
        assertEquals(refused, callForm("changeObject", "{\"group\":\"i\",\"row\":" + far + "}"));
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasText(new String[] {"a"});
        assertEquals("a", state(current, "answer => answer.groups.i.current.cells.name.value"));
    }

    // ... and a row of a group of several objects, by its key - its objects' ids, in the order of the group's objects,
    // joined by '|' -, though the client does not have it: a property changed in it, its values looked up, the row made the
    // current one. A pair the group's filter leaves out the server refuses, a key of another shape the page
    @Test
    public void aRowOfSeveralObjectsIsNamedByItsObjectsIds() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedMany");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPPairs");
        assertThat(row(form, "second", "c")).hasCount(1);
        assertThat(row(form, "second", "far")).hasCount(0);
        String id = "{\"script\":\"run() { RETURN GROUP MAX LONG(i) IF UiWebMCP.uiWebMCPName(i) = '%s'; }\",\"form\":{}}";
        String a = call("lsfusion_eval", String.format(id, "a"), VALUES), b = call("lsfusion_eval", String.format(id, "b"), VALUES),
                c = call("lsfusion_eval", String.format(id, "c"), VALUES), far = call("lsfusion_eval", String.format(id, "far"), VALUES);
        assertEquals(a + "|" + c, row(form, "second", "c").getAttribute("lsfusion-row")); // the key the page writes of a row it has
        String key = "\"" + a + "|" + far + "\"";

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"p.quantity\",\"row\":" + key + ",\"value\":7}"));
        assertEquals("7", call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP MAX UiWebMCP.uiWebMCPPairQuantity(UiWebMCP.UiWebMCPItem a,"
                + " UiWebMCP.UiWebMCPItem b) IF UiWebMCP.uiWebMCPName(b) = 'far'; }\",\"form\":{}}", VALUES));
        assertEquals("true", call(CLIENT_TOOL, "{\"method\":\"getValues\",\"args\":{\"property\":\"p.second\",\"row\":" + key + ",\"value\":\"far\","
                + "\"options\":{\"mode\":\"values\"}},\"form\":{}}", "answer => String(answer.result.some(value => value.rawString === 'far'))"));
        assertEquals("{}", callForm("changeObject", "{\"group\":\"p\",\"row\":" + key + "}"));
        assertEquals("far", state("{\"form\":{},\"state\":{\"groups\":[\"p\"],\"count\":0}}", "answer => answer.groups.p.current.cells.second.value"));
        // ... and by its objects' values, `{object: value}`: one the client has made the current one, and the row it does
        // not have, a property changed in it and its values looked up
        String pair = "{\"a\":" + a + ",\"b\":" + far + "}";
        assertEquals("{}", callForm("changeObject", "{\"group\":\"p\",\"row\":{\"a\":" + a + ",\"b\":" + c + "}}"));
        assertEquals("c", state("{\"form\":{},\"state\":{\"groups\":[\"p\"],\"count\":0}}", "answer => answer.groups.p.current.cells.second.value"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"p.quantity\",\"row\":" + pair + ",\"value\":5}"));
        assertEquals("5", call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP MAX UiWebMCP.uiWebMCPPairQuantity(UiWebMCP.UiWebMCPItem a,"
                + " UiWebMCP.UiWebMCPItem b) IF UiWebMCP.uiWebMCPName(b) = 'far'; }\",\"form\":{}}", VALUES));
        assertEquals("true", call(CLIENT_TOOL, "{\"method\":\"getValues\",\"args\":{\"property\":\"p.second\",\"row\":" + pair + ",\"value\":\"far\","
                + "\"options\":{\"mode\":\"values\"}},\"form\":{}}", "answer => String(answer.result.some(value => value.rawString === 'far'))"));

        assertEquals(CLIENT_TOOL + " error: the call names no row of group 'p' the form shows: its list, as its filters leave it, has no such row, or the form does not show the list now",
                callForm("changeProperty", "{\"property\":\"p.quantity\",\"row\":\"" + b + "|" + far + "\",\"value\":1}"));
        assertEquals(CLIENT_TOOL + " error: '" + far + "' is no row the form has of group 'p': a row is named by its key, as the state gives it,"
                + " or by the values of its objects, `{object: value}`, each by its name - a, b", callForm("changeObject",
                "{\"group\":\"p\",\"row\":" + far + "}"));
        // ... values that leave an object out, or name one the row has not
        for (String values : new String[] {"{\"a\":" + a + "}", "{\"a\":" + a + ",\"b\":" + c + ",\"c\":1}"}) {
            String refused = callForm("changeObject", "{\"group\":\"p\",\"row\":" + values + "}");
            assertTrue(refused, refused.startsWith(CLIENT_TOOL + " error: " + values + " is no row the form has of group 'p'"));
        }
    }

    // ... and a row of a group of objects of built-in classes, by its key - an object's value: a number, a date as its ISO
    // string, a logical, a color, an interval as the state gives them; of several objects their parts joined by '|' -,
    // though the client does not have it, as the page writes the key of a row it has: a property changed in it, the row
    // made the current one. A row it has, by its key in another spelling of its values - 2.0 for 2 -, is that row, made
    // the current one in a batch too. A value the group's filter leaves out the server refuses, a key that is no number
    // of a group of numbers the page, as a key of a shape the page does not write
    @Test
    public void aRowOfObjectsOfBuiltInClassesIsNamedByTheirValues() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPNumbers");
        assertThat(row(form, "number", "1")).hasCount(1);
        assertThat(row(form, "number", "900")).hasCount(0);
        String eval = "{\"script\":\"run() { RETURN %s; }\",\"form\":{}}";
        String a = call("lsfusion_eval", String.format(eval, "GROUP MAX LONG(UiWebMCP.UiWebMCPItem i) IF UiWebMCP.uiWebMCPName(i) = 'a'"), VALUES);
        // the keys the page writes of the rows it has, the first of each list
        assertThat(form.locator("tr[lsfusion-group='n']").first()).hasAttribute("lsfusion-row", "1");
        assertThat(form.locator("tr[lsfusion-group='d']").first()).hasAttribute("lsfusion-row", "2026-01-01");
        assertThat(form.locator("tr[lsfusion-group='m']").first()).hasAttribute("lsfusion-row", "1|" + a);
        assertEquals("{}", callFormMethods("changeObject", "{\"group\":\"n\",\"row\":\"2.0\"}", "changeProperty", "{\"property\":\"n.note\",\"value\":\"two\"}"));
        assertEquals("two", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPNumberNote(2)"), VALUES));

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"n.note\",\"row\":900,\"value\":\"nine hundred\"}"));
        assertEquals("nine hundred", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPNumberNote(900)"), VALUES));
        assertEquals("{}", callForm("changeObject", "{\"group\":\"n\",\"row\":900}"));
        assertEquals("900", state("{\"form\":{},\"state\":{\"groups\":[\"n\"],\"count\":0}}", "answer => String(answer.groups.n.current.key)"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"d.dayNote\",\"row\":\"2026-12-01\",\"value\":\"december\"}"));
        assertEquals("december", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPDayNote(2026_12_01)"), VALUES));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"m.mark\",\"row\":\"250|" + a + "\",\"value\":7}"));
        assertEquals("7", call("lsfusion_eval", String.format(eval, "GROUP MAX UiWebMCP.uiWebMCPNumberMark(250, UiWebMCP.UiWebMCPItem i)"), VALUES));
        // ... of objects of a logical, a color and an interval class too, by the texts the state gives them - `true`,
        // `#rrggbb`, `<from>.<to>`, the bounds in milliseconds -, in another spelling too: `TRUE`, `#0000FA`
        long day = 86_400_000L, firstDay = (LocalDate.of(2026, 1, 1).toEpochDay() + 1) * day, farDay = firstDay + 249 * day;
        assertThat(form.locator("tr[lsfusion-group='r']").first()).hasAttribute("lsfusion-row", "1|true|#fa0000|" + firstDay + "." + firstDay);
        String kinds = "250|true|#0000fa|" + farDay + "." + farDay;
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"r.kindNote\",\"row\":\"" + kinds + "\",\"value\":\"kinds\"}"));
        assertEquals("kinds", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPNumberNote(250)"), VALUES));
        assertEquals("{}", callForm("changeObject", "{\"group\":\"r\",\"row\":\"250|TRUE|#0000FA|" + farDay + "." + farDay + "\"}"));
        assertEquals(kinds, state("{\"form\":{},\"state\":{\"groups\":[\"r\"],\"count\":0}}", "answer => String(answer.groups.r.current.key)"));

        // a key of a shape the page does not write: a number with its length, as `<length>:<value>`, and more parts than
        // the group has objects
        for (String shape : new String[] {"3:250|" + a, "250|" + a + "|1"}) {
            String refused = callForm("changeObject", "{\"group\":\"m\",\"row\":\"" + shape + "\"}");
            assertTrue(refused, refused.startsWith(CLIENT_TOOL + " error: '" + shape + "' is no row the form has of group 'm'"));
        }
        assertEquals(CLIENT_TOOL + " error: the call names no row of group 'n' the form shows: its list, as its filters leave it, has no such row, or the form does not show the list now",
                callForm("changeProperty", "{\"property\":\"n.note\",\"row\":1001,\"value\":\"x\"}"));
        String noNumber = callForm("changeObject", "{\"group\":\"n\",\"row\":\"many\"}");
        assertTrue(noNumber, noNumber.startsWith(CLIENT_TOOL + " error: 'many' is no row the form has of group 'n'"));

        // ... and by their values, `{object: value}`, as the state gives them, read as a call's values are: one its class
        // does not read refused
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"n.note\",\"row\":{\"n\":300},\"value\":\"three hundred\"}"));
        assertEquals("three hundred", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPNumberNote(300)"), VALUES));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"d.dayNote\",\"row\":{\"d\":\"2026-12-02\"},\"value\":\"second\"}"));
        assertEquals("second", call("lsfusion_eval", String.format(eval, "UiWebMCP.uiWebMCPDayNote(2026_12_02)"), VALUES));
        String noDate = callForm("changeProperty", "{\"property\":\"d.dayNote\",\"row\":{\"d\":\"december\"},\"value\":\"x\"}");
        assertTrue(noDate, noDate.startsWith(CLIENT_TOOL + " error: \"december\" is not a date"));
    }

    // An interval is given and taken by its bounds as dates, in ISO, as a date is - by a property's value, by a row's
    // object, by a script's parameter -: an agent that had to give milliseconds worked them out in its head, wrongly
    @Test
    public void anIntervalIsGivenAndTakenByItsDates() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPNumbers");
        assertThat(row(form, "number", "1")).hasCount(1);
        String days = "2026-12-01 - 2026-12-22", hours = "2026-12-01T08:00:00.000 - 2026-12-01T17:30:15.250";
        assertEquals("{}", callFormMethods("changeProperty", "{\"property\":\"n.period\",\"row\":1,\"value\":\"" + days + "\"}",
                "changeProperty", "{\"property\":\"n.shift\",\"row\":1,\"value\":\"2026-12-01T08:00 - 2026-12-01T17:30:15.250\"}"));
        assertEquals(days + ", " + hours, state("{\"form\":{},\"state\":{\"groups\":[\"n\"],\"count\":1}}",
                "answer => answer.groups.n.rows[0].cells.period.value + ', ' + answer.groups.n.rows[0].cells.shift.value"));
        // ... which the server has as the interval of those dates, and takes as a script's parameter
        String eval = "{\"script\":\"run(INTERVAL[DATE] given) { RETURN IF UiWebMCP.uiWebMCPNumberPeriod(1) = Time.interval(2026_12_01, 2026_12_22) AND"
                + " given = UiWebMCP.uiWebMCPNumberPeriod(1) THEN 'the same'; }\",\"params\":[\"" + days + "\"],\"form\":{}}";
        assertEquals("the same", call("lsfusion_eval", eval, VALUES));
        // ... and with ISO 8601's separator, as an agent writes one by itself
        assertEquals("the same", call("lsfusion_eval", eval.replace(days, "2026-12-01/2026-12-22"), VALUES));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"n.period\",\"row\":1,\"value\":\"2026-12-02/2026-12-23\"}"));
        assertEquals("2026-12-02 - 2026-12-23", state("{\"form\":{},\"state\":{\"groups\":[\"n\"],\"count\":1}}", "answer => answer.groups.n.rows[0].cells.period.value"));
        for (String wrong : new String[] {"12/01/2026 - 12/22/2026", "2026-12-22 - 2026-12-01"}) {
            String refusal = callForm("changeProperty", "{\"property\":\"n.period\",\"row\":1,\"value\":\"" + wrong + "\"}");
            assertTrue(refusal, refusal.startsWith(CLIENT_TOOL + " error: \"" + wrong + "\" is not an interval") && refusal.contains("'2026-12-01 - 2026-12-22'"));
        }
        // ... a row of an interval's object too, by the values the state gives of its objects
        String objects = state("{\"form\":{},\"state\":{\"groups\":[\"r\"],\"count\":1}}", "answer => JSON.stringify(answer.groups.r.rows[0].objectValues)");
        assertTrue(objects, objects.contains("\"p\":\"2026-01-02 - 2026-01-02\""));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"r.kindNote\",\"row\":" + objects + ",\"value\":\"by its dates\"}"));
        assertEquals("by its dates", call("lsfusion_eval", "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPNumberNote(1); }\",\"form\":{}}", VALUES));
    }

    // A ROW GIVES THE VALUES OF ITS OBJECTS BY THEIR NAMES, `objectValues`, beside its key: what a script's params take
    // for the objects - a key of several objects is none of their ids
    @Test
    public void aScriptTakesTheObjectsOfARowByTheirValues() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedMany");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPPairs");
        assertThat(row(form, "second", "c")).hasCount(1);
        String pair = state("{\"form\":{},\"state\":{\"groups\":[\"p\"]}}", "answer => { var values ="
                + " answer.groups.p.rows.find(row => row.cells.second.value === 'c').objectValues; return values.a + ',' + values.b; }");
        assertEquals("a/c", call("lsfusion_eval", "{\"script\":\"run(UiWebMCP.UiWebMCPItem a, UiWebMCP.UiWebMCPItem b) {"
                + " RETURN UiWebMCP.uiWebMCPName(a) + '/' + UiWebMCP.uiWebMCPName(b); }\",\"form\":{},\"params\":[" + pair + "]}", VALUES));
    }

    // ... and a group in PANEL view, which has no rows, its current object, named as a row is: its key and its objects'
    // values, which a script's params take
    @Test
    public void aGroupInPanelViewGivesItsCurrentObject() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItem");
        assertThat(form.locator("[lsfusion-container='PROPERTY(parent)'] select option:checked")).hasText("a"); // the item c's form is open
        String c = call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP MAX LONG(i) IF UiWebMCP.uiWebMCPName(i) = 'c'; }\",\"form\":{}}", VALUES);
        String current = "{\"form\":{},\"state\":{\"groups\":[\"i\"],\"count\":0}}";
        assertEquals("{\"key\":" + c + ",\"objectValues\":{\"i\":" + c + "}}", state(current, "answer => JSON.stringify(answer.groups.i.current)"));
        String item = state(current, "answer => String(answer.groups.i.current.objectValues.i)");
        assertEquals("c", call("lsfusion_eval", "{\"script\":\"run(UiWebMCP.UiWebMCPItem i) { RETURN UiWebMCP.uiWebMCPName(i); }\","
                + "\"form\":{},\"params\":[" + item + "]}", VALUES));

        // ... as the server sets it: none, then that one again
        call("lsfusion_eval", "{\"script\":\"run() { SEEK NULL UiWebMCP.uiWebMCPItem.i; }\",\"form\":{}}");
        assertEquals("true", state(current, "answer => String(answer.groups.i.current === null)")); // given, as none
        call("lsfusion_eval", "{\"script\":\"run(UiWebMCP.UiWebMCPItem x) { SEEK UiWebMCP.uiWebMCPItem.i = x; }\",\"form\":{},\"params\":[" + item + "]}");
        assertEquals("{\"key\":" + c + ",\"objectValues\":{\"i\":" + c + "}}", state(current, "answer => JSON.stringify(answer.groups.i.current)"));
    }

    // a lookup reads as many more values as the call asks - the server answering it at once, and in the request the form
    // queues, where the form's session changed the data the list reads
    @Test
    public void aLookupReadsAsManyMoreValuesAsTheCallAsksInTheRequestTheFormQueuesToo() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedMany");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(row(form, "name", "a")).hasCount(1);
        String lookup = "{\"method\":\"getValues\",\"args\":{\"property\":\"i.name\",\"value\":\"n\",\"options\":{%s}},\"form\":{}}";
        String length = "answer => String(answer.result.length)";
        int fewer = Integer.parseInt(call(CLIENT_TOOL, String.format(lookup, ""), length));
        assertEquals(fewer + 3, Integer.parseInt(call(CLIENT_TOOL, String.format(lookup, "\"count\":3"), length)));

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.name\",\"value\":\"n0\"}"));
        assertEquals(fewer + 3, Integer.parseInt(call(CLIENT_TOOL, String.format(lookup, "\"count\":3"), length)));
    }

    // the selection of a table and its clipboard, the table's own where the platform draws it: a row and a column made
    // current with what becomes of the rows and of the columns selected, the cells selected answered as a text - the
    // current row's while no row is selected -, a value pasted into every one of them, every row and column selected
    @Test
    public void theClientToolSelectsCopiesAndPastes() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        Locator rows = form.locator("tr[lsfusion-group='i']");
        assertThat(rows).hasCount(3);
        assertEquals("{}", callForm("changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"name\",\"desc\":false}]}"));
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasText(new String[] {"a", "b", "c"});
        String first = rows.nth(0).getAttribute("lsfusion-row"), last = rows.nth(2).getAttribute("lsfusion-row");

        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + first + "}"));
        assertEquals("{}", callForm("changeColumn", "{\"group\":\"i\",\"column\":\"name\"}"));
        assertEquals("{}", callForm("changeColumn", "{\"group\":\"i\",\"column\":\"quantity\",\"options\":{\"selection\":\"extend\"}}"));
        assertEquals("{\"result\":\"a\\t5\"}", callForm("copy", "{\"group\":\"i\"}"));
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + last + ",\"options\":{\"selection\":\"extend\"}}"));
        assertThat(form.locator("tr.table-select")).hasCount(3);
        assertEquals("{\"result\":\"a\\t5\\nb\\t20\\nc\\t30\"}", callForm("copy", "{\"group\":\"i\"}"));

        assertEquals("{}", callForm("changeColumn", "{\"group\":\"i\",\"column\":\"quantity\"}"));
        assertEquals("{}", callForm("paste", "{\"group\":\"i\",\"text\":\"7\"}"));
        assertThat(form.locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText(new String[] {"7", "7", "7"});
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + first + "}")); // a selection anew: no row
        assertThat(form.locator("tr.table-select")).hasCount(0);
        assertEquals("{\"result\":\"7\"}", callForm("copy", "{\"group\":\"i\"}"));
        assertEquals("{}", callForm("selectAll", "{\"group\":\"i\"}"));
        assertThat(form.locator("tr.table-select")).hasCount(3);
        String all = callForm("copy", "{\"group\":\"i\"}");
        assertTrue(all, all.startsWith("{\"result\":\"a\\t7\\t") && all.split("\\\\n").length == 3);
    }

    // an agent customizes the form the user is in and opens it anew: the form opened is a copy the code is compiled
    // into, still known by the form's name - the page's, the agent's address - and with the form's saved grid layout
    @Test
    public void aCustomizedFormIsTheFormItCustomizes() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        String address = "\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"}";
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        Locator header = form.locator("th[lsfusion-container='PROPERTY(name)']:visible");
        assertThat(header).hasText("Name");
        try {
            exec("UiWebMCP.uiWebMCPCustomize", "true");
            call("lsfusion_exec", "{\"action\":\"SystemEvents.formRecreate\"," + address + "}");
            assertThat(action(form, "uiWebMCPReadNote")).isVisible();
            assertThat(header).hasText("Saved name");
            assertEquals("3", call(CLIENT_TOOL, "{\"method\":\"getStatistics\",\"args\":" + COUNT + "," + address + "}", ROWS));
        } finally {
            exec("UiWebMCP.uiWebMCPCustomize");
        }
    }

    // the form is the one the agent addresses, whichever form the user is in
    @Test
    public void theClientToolCallsTheFormTheAgentAddresses() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED); // a second form is opened from the navigator
            Locator items = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
            assertThat(items.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
            Locator other = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPOther"); // the user is in this one now
            assertThat(other.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).isVisible();
            String count = "{\"method\":\"getStatistics\",\"args\":" + COUNT;
            String here = call(CLIENT_TOOL, count + ",\"form\":{}}");
            assertTrue(here, here.startsWith(CLIENT_TOOL + " error: ") && here.contains("unknown object group or tree 'i'"));
            assertEquals("3", call(CLIENT_TOOL, count + ",\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"}}", ROWS));
            assertEquals(CLIENT_TOOL + " error: no open form at the address {\"name\":\"UiWebMCP.uiWebMCPNoSuchForm\"}",
                    call(CLIENT_TOOL, count + ",\"form\":{\"name\":\"UiWebMCP.uiWebMCPNoSuchForm\"}}"));
        } finally {
            pinMode(mode);
        }
    }

    // the form itself: made the current one - the form the user is in from then on - and closed, the one the agent
    // addresses and the one the user is in
    @Test
    public void theClientToolActivatesAndClosesAForm() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED); // a second form is opened from the navigator
            Locator items = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
            assertThat(items.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
            Locator other = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPOther"); // the user is in this one now
            assertThat(other.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).isVisible();
            String count = "{\"method\":\"getStatistics\",\"args\":" + COUNT + ",\"form\":{}}";
            String here = call(CLIENT_TOOL, count);
            assertTrue(here, here.contains("unknown object group or tree 'i'"));

            assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"}}"));
            assertEquals("3", call(CLIENT_TOOL, count, ROWS)); // at once: the next call is for it
            assertThat(items.locator("td[lsfusion-container='PROPERTY(name)']").first()).isVisible();

            assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"close\",\"form\":{\"name\":\"UiWebMCP.uiWebMCPOther\"}}"));
            assertThat(other).hasCount(0);
            assertEquals("3", call(CLIENT_TOOL, count, ROWS)); // the user is still in the first one
            // ... with an edit under way in it: the editor is committed first - the form would wait for it to end
            Locator quantity = row(items, "name", "b").locator("td[lsfusion-container='PROPERTY(quantity)']");
            quantity.dblclick();
            assertThat(quantity.locator("input")).isVisible();
            assertEquals("{}", callForm("close", "{}"));
            assertThat(items).hasCount(0);
            assertEquals(CLIENT_TOOL + " error: the user is in no form", call(CLIENT_TOOL, count));
        } finally {
            pinMode(mode);
        }
    }

    // the form's chrome as the user changes it: a tab selected - the server told, its ON TAB run, ACTIVE TAB written -,
    // a container collapsed and expanded, each sent once, as a click on what the page shows does. What the user cannot
    // click is refused: a tab SHOWIF hides, what is no tab or no collapsible container, the tabs a React component draws
    // itself. A batch carries them, in their order with the other calls - a property's change on the tab selected after
    // it -, the call's Promise the batch's, and they take the place of what a call before them in the batch had the
    // server do to the same tabs or container, as a later COLLAPSE takes the place of an EXPAND; the form itself is not
    // made the current one in a batch
    @Test
    public void theClientToolSelectsATabAndCollapsesAContainer() {
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPChrome");
        Locator second = form.locator("[lsfusion-container='PROPERTY(onSecond)']");
        assertThat(form.locator("[lsfusion-container='PROPERTY(onFirst)']")).isVisible();
        // what the form's session holds: what its events said, and whether the second tab is active
        String done = "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPChromeDone(); }\",\"form\":{}}";
        String active = "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPChromeSecondActive(); }\",\"form\":{}}";
        assertEquals("", call("lsfusion_eval", active, VALUES));

        assertEquals("{}", callForm("activateTab", "{\"tab\":\"chromeSecond\"}"));
        assertThat(second).isVisible();
        assertEquals("second", call("lsfusion_eval", done, VALUES)); // answered once the server has it
        assertEquals("true", call("lsfusion_eval", active, VALUES));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"chromeSecond\"}")); // selected already: nothing sent
        // ... a tab inside it, in its own container
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"chromeInnerSecond\"}"));
        assertThat(form.locator("[lsfusion-container='PROPERTY(onInnerSecond)']")).isVisible();
        assertEquals("second, inner second", call("lsfusion_eval", done, VALUES));

        Locator pane = form.locator("[lsfusion-container='PROPERTY(onPane)']");
        assertEquals("{}", callForm("collapseContainer", "{\"container\":\"chromePane\"}"));
        assertThat(pane).isHidden();
        assertEquals("{}", callForm("collapseContainer", "{\"container\":\"chromePane\"}")); // collapsed already
        assertEquals("{}", callForm("expandContainer", "{\"container\":\"chromePane\"}"));
        assertThat(pane).isVisible();
        assertEquals("second, inner second, pane collapsed, pane expanded", call("lsfusion_eval", done, VALUES));

        String error = CLIENT_TOOL + " error: ";
        for (String[] refused : new String[][] {
                {"activateTab", "{\"tab\":\"chromeThird\"}", "tab 'chromeThird' is not shown, so it cannot be selected"},
                {"activateTab", "{\"tab\":\"chromePane\"}", "'chromePane' is no tab: the container it is in is not tabbed"},
                {"activateTab", "{\"tab\":\"chromeNone\"}", "unknown tab 'chromeNone'"},
                {"activateTab", "{\"tab\":\"chromeDrawnSecond\"}", "'chromeDrawnSecond' is drawn or placed by a CUSTOM REACT component"},
                {"collapseContainer", "{\"container\":\"chromeTabs\"}", "container 'chromeTabs' is not collapsible"}}) {
            String refusal = callForm(refused[0], refused[1]);
            assertTrue(refusal, refusal.startsWith(error) && refusal.contains(refused[2]));
        }
        // in `batch`: one request each, the second tab the server's before the change of a property on it
        List<String> requests = requests();
        assertEquals("{}", callFormMethods("activateTab", "{\"tab\":\"chromeFirst\"}", "collapseContainer", "{\"container\":\"chromePane\"}"));
        assertThat(form.locator("[lsfusion-container='PROPERTY(onFirst)']")).isVisible();
        assertThat(pane).isHidden();
        assertEquals("", call("lsfusion_eval", active, VALUES));
        assertEquals("{}", callFormMethods("activateTab", "{\"tab\":\"chromeSecond\"}", "changeProperty", "{\"property\":\"onSecond\",\"value\":\"typed\"}"));
        assertThat(second.locator("input")).hasValue("typed");
        assertEquals("second, inner second, pane collapsed, pane expanded, pane collapsed, second, typed", call("lsfusion_eval", done, VALUES));
        assertEquals("typed", call("lsfusion_eval", "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPChromeText(); }\",\"form\":{}}", VALUES));
        assertEquals(error + "`batch[0]`: `activate` is not made in `batch`, which carries changes only: it is called alone, with `method`",
                callFormMethods("activate", "{}"));
        // ... and the controller's batch, which a view begins: the call's Promise the batch's; the form's own activate refused
        keepFormController();
        assertEquals("the batch's", page.evaluate("async () => { const controller = window.uiWebMCPController; let tab;"
                + " const batch = controller.batch(() => { tab = controller.activateTab('chromeFirst'); controller.expandContainer('chromePane'); });"
                + " await batch; return tab === batch ? \"the batch's\" : 'another'; }"));
        assertThat(form.locator("[lsfusion-container='PROPERTY(onFirst)']")).isVisible();
        assertThat(pane).isVisible();
        assertEquals("controller.form.activate(): a batch is running, which carries changes only: make this call before the batch or after it",
                page.evaluate("() => { const controller = window.uiWebMCPController;"
                        + " try { controller.batch(() => controller.activate()); return 'made'; } catch (e) { return e.message; } }"));
        assertEquals("second, inner second, pane collapsed, pane expanded, pane collapsed, second, typed, pane expanded", call("lsfusion_eval", done, VALUES));
        // ... after an action that selects the first tab and expands the pane: the batch's tab and collapse are what
        // the page and the server have
        assertEquals("{}", callFormMethods("changeProperty", "{\"property\":\"back\"}", "activateTab", "{\"tab\":\"chromeSecond\"}",
                "collapseContainer", "{\"container\":\"chromePane\"}"));
        assertThat(second).isVisible();
        assertThat(pane).isHidden();
        assertEquals("true", call("lsfusion_eval", active, VALUES));
        assertEquals("second, inner second, pane collapsed, pane expanded, pane collapsed, second, typed, pane expanded, second, pane collapsed",
                call("lsfusion_eval", done, VALUES));
        assertEquals(4, count(requests, "ExecuteBatch"));
        assertEquals(requests.toString(), 0, requests.stream().filter(body -> !body.contains(signature("ExecuteBatch")) && Stream.of("SetTabActive",
                "SetUserHidden", "ExecuteEventAction").anyMatch(kind -> body.contains(signature(kind)))).count());
        // ... and an action that expands the pane and collapses it again, in one request: collapsed on the page too
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"flip\"}"));
        assertThat(pane).isHidden();
    }

    // a tab selected has its data read, but for the changes the server defers for a group whose update is manual: a
    // list on a tab not selected, a row of it renamed meanwhile, shows the new name once the tab is selected; its update
    // made manual, the tab selected after another rename keeps showing the names it has - the server holds the new
    // ones back, as the state says of the group and of the column -, the form's session renamed, until the group's
    // update brings the rows
    @Test
    public void aTabSelectedReadsItsDataButWhatAManualUpdateDefers() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPTabList");
        assertThat(form.locator("[lsfusion-container='PROPERTY(rename)']")).isVisible();
        Locator names = form.locator("td[lsfusion-container='PROPERTY(name)']");
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listSecond\"}"));
        assertThat(names).hasText(new String[] {"a", "b", "c"});

        // the update automatic: the row renamed while its tab is not selected is read once it is
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listFirst\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"rename\"}"));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listSecond\"}"));
        assertThat(names).hasText(new String[] {"a", "b!", "c"});

        // ... manual: not read once the tab is selected, but by the update
        assertEquals("{}", callForm("changeManual", "{\"group\":\"l\",\"manual\":true}"));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listFirst\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"rename\"}"));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listSecond\"}"));
        assertEquals("a,b!!,c", call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP CONCAT UiWebMCP.uiWebMCPName(UiWebMCP.UiWebMCPItem i), ','"
                + " ORDER UiWebMCP.uiWebMCPName(i); }\",\"form\":{}}", VALUES));
        assertThat(names.first()).isVisible();
        assertThat(names).hasText(new String[] {"a", "b!", "c"});
        // ... as the state says: the group's changes held back, the column's values among them - by the column and beside
        // the value of each cell, where an agent that reads a row alone took a value held back for the form's
        String heldBack = "answer => JSON.stringify([answer.groups.l.updatePending, 'pending' in answer.groups.l.properties.name])";
        assertEquals("[true,true]", state(FORM_STATE, heldBack));
        String cells = "answer => JSON.stringify(answer.groups.l.rows.concat(answer.groups.l.current).map(row => [row.cells.name.value, row.cells.name.pending]))";
        assertEquals("[[\"a\",true],[\"b!\",true],[\"c\",true],[\"a\",true]]", state(FORM_STATE, cells));
        assertEquals("{}", callForm("update", "{\"group\":\"l\"}"));
        assertThat(names).hasText(new String[] {"a", "b!!", "c"});
        assertEquals("[false,false]", state(FORM_STATE, heldBack));
        assertEquals("[[\"a\",null],[\"b!!\",null],[\"c\",null],[\"a\",null]]", state(FORM_STATE, cells));
    }

    // a manual group's update made automatic while the user does not see the group: the server reads none of it, and
    // holds back what it held back - the state says so - until the user sees the group. What it holds back is a row
    // renamed and a row added: the group's keys change, whatever orders its rows
    @Test
    public void aGroupMadeAutomaticWhileNotSeenStaysBehindTillItIsSeen() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPTabList");
        assertThat(form.locator("[lsfusion-container='PROPERTY(rename)']")).isVisible(); // the form open, the user in it
        Locator names = form.locator("td[lsfusion-container='PROPERTY(name)']");
        String heldBack = "answer => JSON.stringify([answer.groups.l.updatePending, 'pending' in answer.groups.l.properties.name])";
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listSecond\"}"));
        assertEquals("{}", callForm("changeManual", "{\"group\":\"l\",\"manual\":true}"));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listFirst\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"rename\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"add\"}"));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listSecond\"}"));
        assertEquals("[true,true]", state(FORM_STATE, heldBack));
        // ... made automatic while its tab is not selected
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listFirst\"}"));
        assertEquals("{}", callForm("changeManual", "{\"group\":\"l\",\"manual\":false}"));
        assertEquals("[true,true]", state(FORM_STATE, heldBack));
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"listSecond\"}"));
        assertThat(names).hasCount(4); // ... the rows read: b renamed, d added, in whatever order the list shows them
        for (String name : new String[] {"a", "b!", "c", "d"})
            assertThat(row(form, "name", name)).hasCount(1);
        assertEquals("[false,false]", state(FORM_STATE, heldBack));
    }

    // with no form the method is the navigator's: an element of the navigator activated by its name, which the page
    // shows on it (`lsfusion-container`, what a test opens a form by), as a click on it does - a folder's, shown, and a
    // form's, opened
    @Test
    public void theClientToolCallsAMethodOfTheNavigator() {
        loadWithAgent();
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"UiWebMCP.uiWebMCPFolder\"}}"));
        assertThat(page.locator("[lsfusion-container='UiWebMCP.uiWebMCPItems']")).isVisible();
        assertThat(page.locator("[lsfusion-form='UiWebMCP.uiWebMCP']")).hasCount(0);
        assertOpensForm("UiWebMCP.uiWebMCP", "UiWebMCP.uiWebMCP");
        assertEquals(CLIENT_TOOL + " error: Navigator element 'UiWebMCP.uiWebMCPNoSuchElement' not found",
                call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"UiWebMCP.uiWebMCPNoSuchElement\"}}"));
        assertEquals(CLIENT_TOOL + " error: unknown field `form`: `args` of activate has element",
                call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"form\":\"UiWebMCP.uiWebMCP\"}}"));
    }

    // activate answers once the form it opens is open: the agent reads the state right after the answer - a wait for
    // the form on the page first would hide an answer made before the action reached SHOW, or with the loading tab
    @Test
    public void activateWaitsForTheFormToOpen() {
        loadWithAgent();
        assertOpensForm("UiWebMCP.uiWebMCPSlowOpen", "UiWebMCP.uiWebMCP");
    }

    private void assertOpensForm(String element, String name) {
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"" + element + "\"}}"));
        assertEquals(name, state(NAVIGATOR_STATE, "answer => answer.forms.filter(form => form.current && !form.loading).map(form => form.name).join()"));
        assertThat(page.locator("[lsfusion-form='" + name + "']")).isVisible();
    }

    // ... and in the mobile layout, which a narrow page gets - an agent's browser pane, ChatGPT's 549 px wide -, the
    // navigator is a menu of all its elements, open while no form is: a click on a folder opens it in place, one on an
    // action runs it and closes the menu. So a folder is refused, and an action is run as a click on it in the menu
    // runs it; the navigator's state gives the menu's elements there, in place of its windows
    @Test
    public void theNavigatorsMethodInTheMobileLayout() {
        page.setViewportSize(549, 620);
        loadWithAgent();
        Locator menu = page.locator("#mobileMenuOffcanvas");
        assertThat(menu).containsClass("show");
        assertEquals(CLIENT_TOOL + " error: Navigator element 'UiWebMCP.uiWebMCPFolder' is a folder, which the mobile layout does not"
                + " activate: activate an action in it",
                call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"UiWebMCP.uiWebMCPFolder\"}}"));
        assertThat(menu.locator("[lsfusion-container='UiWebMCP.uiWebMCP']")).hasCount(1); // the menu shows its name
        assertEquals("{} true", state(NAVIGATOR_STATE, "answer => JSON.stringify(answer.windows) + ' ' + !!answer.menu.byName['UiWebMCP.uiWebMCP']")); // ... and the state, in its menu
        assertOpensForm("UiWebMCP.uiWebMCP", "UiWebMCP.uiWebMCP");
        assertThat(menu).not().containsClass("show");
    }

    // THE CLIENT'S STATE: with no form, the navigator's state - its elements in their windows, by the
    // name `activate` takes, and the open forms, by the address the tools take, the one the user is in said so -; with a
    // form, that form's state - its groups, their rows with their keys and cells, a date as its ISO string -, narrowed by
    // a filter. What it gives lsfusion_client takes as it is - an element, a form's address, a row's key -, and what is
    // no call of the tool is refused
    @Test
    public void theClientToolReadsWhatTheClientHas() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        assertEquals("[]", state(NAVIGATOR_STATE, "answer => JSON.stringify(answer.forms)"));
        String folder = "UiWebMCP.uiWebMCPFolder", items = "UiWebMCP.uiWebMCPItems";
        assertEquals("true", state(NAVIGATOR_STATE, inWindows(folder)));
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"" + folder + "\"}}"));
        assertThat(page.locator("[lsfusion-container='" + items + "']")).isVisible();
        assertEquals("true", state(NAVIGATOR_STATE, inWindows(items)));
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"" + items + "\"}}"));

        // the open form, by the address a call of it takes
        assertEquals("[{\"caption\":\"WebMCP items\",\"current\":true,\"label\":\"\",\"name\":\"" + items + "\",\"window\":\"System.forms\"}]",
                state(NAVIGATOR_STATE, "answer => JSON.stringify(window.uiWebMCPShape(answer.forms))"));
        Locator form = form(items);
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
        String address = state(NAVIGATOR_STATE, "answer => JSON.stringify((({name, label, window}) => ({name, label, window}))(answer.forms[0]))");
        assertEquals("3", call(CLIENT_TOOL, "{\"method\":\"getStatistics\",\"args\":" + COUNT + ",\"form\":" + address + "}", ROWS));

        // its rows - in the order of their objects, the group having no sorting -, a date as its ISO string, at its
        // address and as the form the user is in
        String rows = "answer => answer.groups.i.rows.map(row => row.cells.name.value + ' ' + row.cells.date.value).join(', ')";
        assertEquals("a 2026-01-10, c 2026-03-10, b 2026-02-10", state("{\"form\":" + address + ",\"state\":{}}", rows));
        assertEquals("a 2026-01-10, c 2026-03-10, b 2026-02-10", state(FORM_STATE, rows));
        // ... every group without its rows
        assertEquals("i,t 0 0", state("{\"form\":{},\"state\":{\"count\":0}}",
                "answer => Object.keys(answer.groups).sort().join() + ' ' + answer.groups.i.rows.length + ' ' + answer.groups.t.rows.length"));

        // a row's key, the row of a change and the current row
        String b = state(FORM_STATE, "answer => JSON.stringify(answer.groups.i.rows.find(row => row.cells.name.value === 'b').key)");
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.quantity\",\"row\":" + b + ",\"value\":22}"));
        assertThat(row(form, "name", "b").locator("td[lsfusion-container='PROPERTY(quantity)']")).hasText("22");
        assertEquals("{}", callForm("changeObject", "{\"group\":\"i\",\"row\":" + b + "}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"i.touch\"}"));
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue("touched b");
        assertEquals("b 22", state(FORM_STATE, "answer => answer.groups.i.current.cells.name.value + ' ' + answer.groups.i.current.cells.quantity.value"));

        // what is no call of it
        assertEquals(CLIENT_TOOL + " error: unknown field `group`: the call has method, args, batch, form, state",
                call(CLIENT_TOOL, "{\"form\":{},\"state\":{},\"group\":\"i\"}"));
        String refused = call(CLIENT_TOOL, "{\"form\":{},\"state\":{\"groups\":[\"none\"]}}");
        assertTrue(refused, refused.startsWith(CLIENT_TOOL + " error: ") && refused.contains("unknown object group 'none'"));
    }
    // An agent's first question is what is on the screen. The state of the form the user is in, where the user is in none,
    // is the navigator's, which says so; asked as a method, or narrowed with no form, it is refused with the call to make
    @Test
    public void theFirstQuestionOfWhereTheUserIsIsAnsweredOrCorrected() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        String error = CLIENT_TOOL + " error: ", folder = inWindows("UiWebMCP.uiWebMCPFolder");
        for (String asked : new String[] {FORM_STATE, "{\"form\":{},\"state\":{\"groups\":[\"i\"],\"count\":0}}"})
            assertEquals("[] true", state(asked, "answer => JSON.stringify(answer.forms) + ' ' + (" + folder + ")(answer)"));
        // ... not where a call of the form is to be made, nor with what is no filter
        assertEquals(error + "the user is in no form", call(CLIENT_TOOL, formMethod("getStatistics", COUNT)));
        assertEquals(error + "the user is in no form", call(CLIENT_TOOL, withState(formMethod("getStatistics", COUNT), "{}")));
        assertEquals(error + "no open form at the address {\"name\":\"UiWebMCP.uiWebMCPItems\"}", call(CLIENT_TOOL, ITEMS_STATE));
        for (String[] refused : new String[][] {{"{\"group\":\"i\"}", "unknown field 'group'"}, {"{\"groups\":\"i\"}", "'groups' must be an array"}, {"{\"count\":-1}", "'count' must be a whole number"}}) {
            String refusal = call(CLIENT_TOOL, "{\"form\":{},\"state\":" + refused[0] + "}");
            assertTrue(refusal, refusal.startsWith(error) && refusal.contains(refused[1]));
        }

        String asMethod = "`state` is no method but a field of the call, given beside `method` or alone: `" + FORM_STATE + "` for the form the user is in, `"
                + NAVIGATOR_STATE + "` for the navigator";
        String narrowed = "{\"form\":{},\"state\":{\"groups\":[\"i\"],\"count\":1}}";
        for (int i = 0; i < 2; i++) { // with no form open, and with one
            assertEquals(error + asMethod, call(CLIENT_TOOL, "{\"method\":\"state\"}"));
            assertEquals(error + asMethod, call(CLIENT_TOOL, "{\"method\":\"state\",\"form\":{}}"));
            assertEquals(error + "`state` with `groups`, `count` is a form's: `" + narrowed + "` for the form the user is in; the navigator's, without `form`, has no fields",
                    call(CLIENT_TOOL, "{\"state\":{\"groups\":[\"i\"],\"count\":1}}"));
            if (i == 0)
                assertThat(open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems").locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
        }
        // ... the calls the refusals give are taken
        assertEquals("i 1", state(narrowed, "answer => Object.keys(answer.groups).join() + ' ' + answer.groups.i.rows.length"));
        assertEquals("1", state(NAVIGATOR_STATE, "answer => String(answer.forms.length)"));
    }

    // ... nor is the user in a form that is still loading, which has no state yet: the navigator's says that it loads
    @Test
    public void whereTheFormStillLoadsTheNavigatorSaysSo() {
        loadWithAgent();
        assertEquals("loading", page.evaluate("async () => { const client = call => window.uiWebMCPTools." + CLIENT_TOOL + ".execute(call);"
                + " let failed = null;"
                + " client({method: 'activate', args: {element: 'UiWebMCP.uiWebMCP'}}).then(answer => { if (answer.isError) failed = answer.content[0].text; });"
                + " for (const start = Date.now(); Date.now() - start < 20000;) {"
                + "   if (failed != null) return failed;"
                + "   const answer = await client({form: {}, state: {}});"
                + "   if (answer.isError) return answer.content[0].text;"
                + "   if (!answer.state.forms) return 'opened';"
                + "   if (answer.state.forms.some(form => form.loading && form.current)) return 'loading';"
                + "   await new Promise(resolve => setTimeout(resolve, 1));"
                + " } return 'neither'; }"));
    }

    // ... whether an element of the navigator is in one of its windows
    private static String inWindows(String element) {
        return "answer => Object.keys(answer.windows).some(name => !!answer.windows[name].byName['" + element + "'])";
    }

    // ... the same read asked of a call of lsfusion_client, beside its method or batch
    private static String withState(String call, String filter) {
        return "{\"state\":" + filter + "," + call.substring(1);
    }

    // the method's own result, even where it gives none, and the rows in their new order, narrowed as in the read
    @Test
    public void aMethodAnswersWithTheFormsState() throws Exception {
        openItems();
        // A group and a window of its rows, the current row all the same. The read itself sends nothing -
        // wait out the grid sizes and leave out the poll for notifications the page makes every second
        gridsSettled();
        List<String> requests = requests(request -> !carries(request.postData(), "ClientPushMessage"));
        assertEquals("i c a", state("{\"form\":{},\"state\":{\"groups\":[\"i\"],\"offset\":1,\"count\":1}}",
                "answer => Object.keys(answer.groups).join() + ' ' + answer.groups.i.rows.map(row => row.cells.name.value).join() + ' ' + answer.groups.i.current.cells.name.value"));
        settled();
        assertTrue(requests.toString(), requests.isEmpty());

        String sort = formMethod("changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"quantity\",\"desc\":true}]}");
        assertEquals("result,state undefined i 3 c,b", call(CLIENT_TOOL, withState(sort, "{\"groups\":[\"i\"],\"count\":2}"),
                "answer => [Object.keys(answer).sort(), String(answer.result), Object.keys(answer.state.groups), answer.state.groups.i.rowCount,"
                        + " answer.state.groups.i.rows.map(row => row.cells.name.value)].join(' ')"));
        assertEquals(1, count(requests, "SetPropertyOrders"));
        assertEquals("3 b", call(CLIENT_TOOL, withState(formMethod("getStatistics", COUNT), "{\"offset\":1,\"count\":1}"),
                "answer => answer.result.rows + ' ' + answer.state.groups.i.rows.map(row => row.cells.name.value).join()"));
    }

    // ... and the state alone for a batch, after both the filter and the sorting took effect
    @Test
    public void aBatchAnswersWithTheFormsState() throws Exception {
        openItems();
        List<String> requests = requests();
        String batch = formMethods("changeFilters", "{\"table\":\"i\",\"conditions\":[{\"property\":\"quantity\",\"compare\":\">\",\"value\":10}]}",
                "changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"quantity\",\"desc\":true}]}");
        assertEquals("state i,t c,b", call(CLIENT_TOOL, withState(batch, "{}"),
                "answer => [Object.keys(answer), Object.keys(answer.state.groups).sort(), answer.state.groups.i.rows.map(row => row.cells.name.value)].join(' ')"));
        assertEquals(1, count(requests, "ExecuteBatch"));
        assertEquals(1, count(requests, "SetUserFilters"));
        assertEquals(1, count(requests, "SetPropertyOrders"));

        // the first change of a batch that fails is sent too, but the answer is the error alone
        String failing = formMethods("changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":\"before the failure\"}",
                "changeOrders", "{\"table\":\"i\",\"orders\":[{\"property\":\"none\",\"desc\":true}]}");
        start("uiWebMCPFailed", CLIENT_TOOL, withState(failing, "{}"));
        assertEquals("true false", page.evaluate("() => window.uiWebMCPFailed.then(answer => answer.isError + ' ' + ('state' in answer))"));
        assertEquals("before the failure", formNote());
    }

    // a filter the form refuses stops even the first change, before it is shown or sent - and the read alone, `null`
    // too, which the form's controller takes for the whole state
    @Test
    public void aBadStateFilterStopsTheCall() throws Exception {
        openItems();
        String change = "{\"property\":\"uiWebMCPNote\",\"value\":\"not made\"}";
        List<String> requests = requests();
        for (String method : Arrays.asList(formMethod("changeProperty", change), formMethods("changeProperty", change), "{\"form\":{}}"))
            for (String[] bad : new String[][] {
                    {"{\"groups\":[\"none\"]}", "unknown object group 'none'"},
                    {"{\"offset\":-1}", "'offset' must be a whole number"},
                    {"{\"count\":0.5}", "'count' must be a whole number"},
                    {"{\"group\":\"i\"}", "unknown field 'group'"},
                    {"null", "the filter must be an object"}}) {
                String refused = call(CLIENT_TOOL, withState(method, bad[0]));
                assertTrue(refused, refused.startsWith(CLIENT_TOOL + " error: ") && refused.contains(bad[1]));
            }
        assertThat(form("UiWebMCP.uiWebMCPItems").locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue("");
        assertEquals(0, count(requests, "ExecuteEventAction"));
        assertEquals(0, count(requests, "ExecuteBatch"));
    }

    // ... but a value the state cannot write - here any ZDATETIME, the Date of the client's own frame made to fail -
    // fails the read once the change is made. The answer must say the call is done, lest the caller make it twice
    @Test
    public void aFailedStateReadSaysTheCallIsDone() {
        loadWithAgent();
        Locator form = open("UiFormState.uiFs", "UiFormState.uiFsPlatform");
        assertThat(action(form, "uiFsKeep")).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(30_000));
        assertEquals("", call("lsfusion_eval", "{\"script\":\"run() { NEW i = UiFormState.UiFsItem {"
                + " UiFormState.uiFsName(i) <- 'far'; UiFormState.uiFsShown(i) <- TRUE;"
                + " UiFormState.uiFsZMoment(i) <- toZDateTime(0L); } }\",\"form\":{}}", VALUES));
        Locator far = row(form, "name", "far");
        assertThat(far.locator(cellSelector("zmoment"))).isVisible();

        page.evaluate("() => { document.getElementById('main').contentWindow.Date.prototype.toJSON = () => { throw new Error('no such moment'); }; }");
        String change = formMethod("changeProperty", "{\"property\":\"i.qty\",\"row\":" + far.getAttribute("lsfusion-row") + ",\"value\":42}");
        assertEquals(CLIENT_TOOL + " error: the call is done - do not make it again -, but its state is not read: no such moment",
                call(CLIENT_TOOL, withState(change, "{}")));
        assertEquals("42", call("lsfusion_eval", "{\"script\":\"run() { RETURN GROUP MAX UiFormState.uiFsQty(UiFormState.UiFsItem i)"
                + " IF UiFormState.uiFsName(i) = 'far'; }\",\"form\":{}}", VALUES)); // the cell shows it before the server answers
    }

    // without a form only {}: a folder's activation puts its elements into the navigator's windows
    @Test
    public void aNavigatorMethodAnswersWithTheNavigatorsState() {
        loadWithAgent();
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"UiFormState.uiFs\"}}"));
        String activate = "{\"method\":\"activate\",\"args\":{\"element\":\"UiWebMCP.uiWebMCPFolder\"}}";
        String items = inWindows("UiWebMCP.uiWebMCPItems");
        assertEquals(CLIENT_TOOL + " error: unknown field `windows`: `state` without `form` has no fields",
                call(CLIENT_TOOL, withState(activate, "{\"windows\":[]}")));
        assertEquals("false", state(NAVIGATOR_STATE, items));
        assertEquals("true", call(CLIENT_TOOL, withState(activate, "{}"), "answer => (" + items + ")(answer.state)"));
    }

    // the state gives what the detailed tooltips show, as data, whatever the user's roles show the user - the browser's
    // user, anonymous, is shown none -: where the form, a property, an action and an element of the navigator are
    // declared - the line of the file lsfusion_files_read reads as the state gives it -, their names, the property's
    // objects and signature, and the code of the property and of the action; the form's file is there only. A form opened
    // with its customization code is the copy that code declares: no file
    @Test
    public void theStateGivesWhatTheDetailedTooltipsShow() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(form.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
        List<String> code = Arrays.asList(call("lsfusion_files_read", "{\"path\":\"/ui/UiWebMCP.lsf\"}", "answer => answer.content").split("\\R", -1));
        String item = "answer.groups.i.properties";
        String element = "Object.values(answer.windows).map(window => window.byName['UiWebMCP.uiWebMCPItems']).find(entry => entry)";

        assertEquals("FORM uiWebMCPItems 'WebMCP items'", declared(code, state(ITEMS_STATE, "answer => " + DECLARED + "(answer.debugInfo.declaration)")));
        assertEquals("UiWebMCP.uiWebMCPItems false", state(ITEMS_STATE, "answer => answer.debugInfo.canonicalName + ' ' + ('path' in answer)"));
        assertEquals("UiWebMCP.uiWebMCPItems", state(NAVIGATOR_STATE, "answer => " + element + ".debugInfo.canonicalName"));
        assertTrue(declared(code, state(ITEMS_STATE, "answer => " + DECLARED + "(answer.properties.uiWebMCPNote.debugInfo.declaration)")).startsWith("uiWebMCPNote 'Note'"));
        // the form property's declaration names no module: the tooltip shows its file's name
        assertEquals("[\"UiWebMCP.uiWebMCPName[UiWebMCP.UiWebMCPItem]\",[\"Item\"],\"name\",\"String(50)\",[\"Item\"],true,\"UiWebMCP\",false]",
                state(ITEMS_STATE, "answer => (info => JSON.stringify([info.canonicalName, info.objects, info.sid, info.class, info.params, !!info.table,"
                        + " info.declaration.module, 'module' in info.formDeclaration]))(" + item + ".name.debugInfo)"));
        String script = state(ITEMS_STATE, "answer => " + item + ".name.debugInfo.script");
        assertTrue(script, script.startsWith("uiWebMCPName 'Name' = DATA STRING[50] (UiWebMCPItem)"));
        assertTrue(declared(code, state(ITEMS_STATE, "answer => " + DECLARED + "(" + item + ".name.debugInfo.declaration)")).startsWith("uiWebMCPName 'Name' = DATA"));
        assertTrue(declared(code, state(ITEMS_STATE, "answer => " + DECLARED + "(" + item + ".name.debugInfo.formDeclaration)")).contains("name = uiWebMCPName"));
        // an action's tooltip shows no table or signature, and the text of its statement, as a property's
        assertEquals("canonicalName,declaration,formDeclaration,objects,script,sid", state(ITEMS_STATE, "answer => Object.keys(" + item + ".touch.debugInfo).sort().join()"));
        assertEquals("uiWebMCPTouch 'Touch' (UiWebMCPItem i) { uiWebMCPNote() <- 'touched ' + uiWebMCPName(i); }",
                state(ITEMS_STATE, "answer => " + item + ".touch.debugInfo.script"));
        assertTrue(declared(code, state(ITEMS_STATE, "answer => " + DECLARED + "(" + item + ".touch.debugInfo.declaration)")).startsWith("uiWebMCPTouch 'Touch'"));
        assertEquals("NEW uiWebMCPItems;", declared(code, state(NAVIGATOR_STATE, "answer => " + DECLARED + "(" + element + ".debugInfo.declaration)")));
        // the search of the logic's elements, the server's tool the page passes on, says the form's module in where the
        // form is declared, and gives that module the file of its code
        String location = call("lsfusion_find_elements", "{\"names\":[\"UiWebMCP.uiWebMCPItems\"],\"elementTypes\":[\"form\"]}", "answer => answer.items.map(item => item.location).join()");
        assertTrue(location, location.startsWith("UiWebMCP("));
        assertEquals("/ui/UiWebMCP.lsf", call("lsfusion_find_elements", "{\"names\":[\"^UiWebMCP$\"],\"elementTypes\":[\"module\"]}", "answer => answer.items.map(item => item.path).join()"));

        try {
            exec("UiWebMCP.uiWebMCPCustomize", "true");
            call("lsfusion_exec", "{\"action\":\"SystemEvents.formRecreate\",\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"}}");
            assertThat(action(form, "uiWebMCPReadNote")).isVisible(); // the copy
            assertEquals("false", state(ITEMS_STATE, "answer => 'path' in answer.debugInfo.declaration"));
        } finally {
            exec("UiWebMCP.uiWebMCPCustomize");
        }
    }
    // what the form marks as required - the design's notNull -, the state says, as the column's header shows it: the
    // agent knows it before the apply; a property not marked says nothing
    @Test
    public void theStateSaysWhatTheFormMarksAsRequired() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(form.locator("th[lsfusion-property='i.quantity'].property-not-null")).hasCount(1);
        assertThat(form.locator("th[lsfusion-property='i.name']")).hasCount(1);
        assertThat(form.locator("th[lsfusion-property='i.name'].property-not-null")).hasCount(0);
        assertEquals("[true,false]", state(ITEMS_STATE,
                "answer => (properties => JSON.stringify([properties.quantity.notNull, 'notNull' in properties.name]))(answer.groups.i.properties)"));
    }

    // a declaration of the state's debug info - in UiWebMCP.lsf -, as `path line`, and that line of the file, trimmed
    private static final String DECLARED = "(declaration => declaration.path + ' ' + declaration.line)";
    private static String declared(List<String> code, String declaration) {
        String[] parts = declaration.split(" ");
        assertEquals(declaration, "/ui/UiWebMCP.lsf", parts[0]);
        return code.get(Integer.parseInt(parts[1]) - 1).trim();
    }

    // the methods the tool calls are the controllers': every function of the form's controller, and of the
    // navigator's, is one of them, or one of those the tool leaves out - what takes an element or a function, a view's
    // own filters, the calls of the logic and the state, which the tool reads as the controller gives it.
    // A method added to a controller is to be put in one of the two
    @Test
    public void theClientToolsMethodsAreTheControllers() throws Exception {
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCP");
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).isVisible(); // the user is in the form
        keepFormController();
        String functions = "() => Object.keys(window.uiWebMCPController).filter(name => typeof window.uiWebMCPController[name] === 'function').sort().join()";
        String methods = "([heading, leftOut]) => { const description = window.uiWebMCPTools." + CLIENT_TOOL + ".inputSchema.properties.method.description, from = description.indexOf(heading);"
                + " const till = description.indexOf('\\n\\n', from);"
                + " return (description.slice(from, till < 0 ? undefined : till).match(/^- `\\w+/gm) || []).map(name => name.slice(3))"
                + "   .concat(leftOut).sort().join(); }";
        List<String> logic = Arrays.asList("exec", "eval", "evalAction", "change");
        List<String> leftOut = new ArrayList<>(Arrays.asList("startEditing", "stopEditing", "isEditing", "batch", "changeViewFilters", "state"));
        leftOut.addAll(logic);
        assertEquals(page.evaluate(functions), page.evaluate(methods, Arrays.asList("**Methods of a form.**", leftOut)));
        String controllerState = "() => JSON.stringify(window.uiWebMCPController.state())";
        assertEquals(page.evaluate(controllerState), state(FORM_STATE, "JSON.stringify"));
        // ... the navigator's controller is what the function gets from a script run with no form
        assertEquals("", call("lsfusion_eval", "{\"script\":\"run() { INTERNAL CLIENT 'uiWebMCPKeep'; }\"}", VALUES));
        List<String> navigatorLeftOut = new ArrayList<>(logic);
        navigatorLeftOut.add("state");
        assertEquals(page.evaluate(functions), page.evaluate(methods, Arrays.asList("**Methods of the navigator.**", navigatorLeftOut)));
        assertEquals(page.evaluate(controllerState), state(NAVIGATOR_STATE, "JSON.stringify"));
        assertEquals("activate,changeColumn", page.evaluate("() => window.uiWebMCPTools." + CLIENT_TOOL + ".inputSchema.properties.method.enum.filter(name => name === 'activate' || name === 'changeColumn').sort().join()"));
        // ... a call of a sequence names the same methods
        assertEquals(true, page.evaluate("() => { const properties = window.uiWebMCPTools." + CLIENT_TOOL + ".inputSchema.properties;"
                + " return JSON.stringify(properties.batch.items.properties.method.enum) === JSON.stringify(properties.method.enum); }"));
        // ... and each is described, with what it takes
        String description = (String) page.evaluate("() => window.uiWebMCPTools." + CLIENT_TOOL + ".inputSchema.properties.method.description");
        assertTrue(description, description.contains("- `changeOrders(table, orders)` — ") && description.contains("- `export(table)` — "));
        // ... one it can do without in brackets
        assertTrue(description, description.contains("- `changeProperty(property[, row][, value][, column])` — ") && description.contains("- `getStatistics(group, type[, property][, column])` — "));
        // ... a column last, after the options too
        assertTrue(description, description.contains("- `getValues(property[, row], value[, options][, column])` — "));
    }

    @Test
    public void aToolOfTheServerRunsOnTheServer() {
        loadWithAgent();
        String files = call("lsfusion_files_list", "{\"pathPattern\":\"**/UiWebMCP.lsf\"}");
        assertTrue(files, files.contains("\"files\":[\"/ui/UiWebMCP.lsf\"]"));
    }

    // a failure is an answer too: what a tool throws does not reach the agent
    @Test
    public void aFailureIsAnAnswer() {
        loadWithAgent();
        assertEquals("lsfusion_eval error: the user is in no form", call("lsfusion_eval", "{\"script\":\"run() { }\",\"form\":{}}"));
        String unknown = call("lsfusion_eval", "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPNoSuchProperty(); }\"}");
        assertTrue(unknown, unknown.startsWith("lsfusion_eval error: ") && unknown.contains("uiWebMCPNoSuchProperty"));
        // a field the tool does not take - the `context` it had - the page says, and what is no call at all, the server
        assertEquals("lsfusion_eval error: unknown field `context`: the call has script, params, form",
                call("lsfusion_eval", "{\"script\":\"run() { }\",\"context\":\"navigator\"}"));
        String noArguments = call("lsfusion_eval", "null");
        assertTrue(noArguments, noArguments.startsWith("lsfusion_eval error: ") && noArguments.contains("'script' is required"));
        String missing = call("lsfusion_files_read", "{\"path\":\"/ui/UiWebMCPNoSuchFile.lsf\"}");
        assertTrue(missing, missing.startsWith("lsfusion_files_read error: "));
        // an action that is none, where the name is a navigator element's - a form's -, is said to be one, which the
        // navigator activates
        assertEquals("lsfusion_exec error: Action was not found: UiWebMCP.uiWebMCP; it names a navigator element, which the navigator's controller activates (activate)",
                call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCP\"}"));
        assertEquals("lsfusion_exec error: Action was not found: UiWebMCP.uiWebMCPNoSuchAction", call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPNoSuchAction\"}"));
        // ... and not a folder's, which is not taken for an action - the root's neither, which no window draws
        assertEquals("lsfusion_exec error: Action was not found: UiWebMCP.uiWebMCPFolder", call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPFolder\"}"));
        assertEquals("lsfusion_exec error: Action was not found: System.root", call("lsfusion_exec", "{\"action\":\"System.root\"}"));
    }

    // what a call that is not done answers in `seconds`: its status, its operation, what it waits for as JSON, its note
    private String[] interim(int seconds, String tool, String arguments) {
        return callWithin(seconds, tool, arguments, INTERIM).split(" \\| ");
    }
    private String[] startedInterim(int seconds, String started) {
        return within(seconds, started, "([started, ms]) => Promise.race([" + answer("window[started]", INTERIM) + ", " + TIMEOUT + "])",
                Arrays.asList(started, seconds * 1000)).split(" \\| ");
    }
    private static final String INTERIM = "answer => { if ('state' in answer) throw new Error('state in an interim answer');"
            + " return [answer.status, answer.operation, JSON.stringify(answer.waiting), answer.note].join(' | '); }";
    // ... that it waits for the user to answer a question or a message - its text, after the caption, the box's
    // answers
    private static void assertAsks(String[] interim, String kind, String text, String answers) {
        assertEquals(String.join(" | ", interim), "waiting", interim[0]);
        assertTrue(interim[2], interim[2].startsWith("{\"" + kind + "\":\"") && interim[2].endsWith(text + "\",\"answers\":" + answers + "}"));
    }
    // ... that it waits for the user to close the box saying why a request of the call failed
    private static void assertFailureShown(String[] interim, String failure) {
        assertEquals(String.join(" | ", interim), "waiting", interim[0]);
        assertTrue(interim[2], interim[2].startsWith("{\"message\":\"") && interim[2].contains(failure) && interim[2].endsWith("\",\"answers\":[\"close\"]}"));
    }
    // ... and lsfusion_operation's arguments, the operation's answer asked for, with the answer given, if it is
    private static String operation(String operation) {
        return "{\"operation\":\"" + operation + "\"}";
    }
    private static String operation(String operation, String answer) {
        return "{\"operation\":\"" + operation + "\",\"answer\":\"" + answer + "\"}";
    }
    // the note, as the form the user is in has it
    private String formNote() {
        return call("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPReadNote\",\"form\":{}}", VALUES);
    }

    private static final String INPUT = "Input";

    // a change with no value used to hold the call up till its ten seconds were up, the user alone asked for the value,
    // so check both what the call answers and what the page shows
    private String input(String tool, String arguments, String expected) {
        String reply = callWithin(8, tool, arguments, "answer => JSON.stringify(answer)");
        assertThat(dialog(INPUT)).isVisible();
        String editors = ".is-editing, td[lsfusion-property='i.name'] input"; // the dialog's own only: no cell is edited
        assertEquals(reply, dialog(INPUT).locator(editors).count(), page.locator(editors).count());
        assertTrue(reply, reply.startsWith("{"));
        JSONObject answer = new JSONObject(reply);
        assertEquals(reply, "waiting", answer.optString("status"));
        assertTrue(reply, new JSONObject("{\"input\":" + expected + ",\"answers\":[\"cancel\"]}").similar(answer.getJSONObject("waiting")));
        return answer.getString("operation");
    }
    private static String value(String operation, String json) {
        return "{\"operation\":\"" + operation + "\",\"value\":" + json + "}";
    }

    // the change of an object's name asks for its value as an explicit INPUT does, with no cell to ask it in
    // where it is the agent that makes the change
    @Test
    public void aChangeOfAnObjectsNameWaitsForTheAgent() throws Exception {
        openItems();
        Locator items = form("UiWebMCP.uiWebMCPItems");
        String key = row(items, "name", "b").getAttribute("lsfusion-row");
        String id = input(CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"i.name\",\"row\":\"" + key + "\"}"), "{\"type\":\"string\"}");
        assertEquals("{}", call(OPERATION_TOOL, value(id, "\"renamed\"")));
        assertThat(dialog(INPUT)).hasCount(0);
        assertThat(row(items, "name", "renamed")).hasAttribute("lsfusion-row", key);
    }

    // ... and an input the user answers on the page - gives the value, cancels - ends the wait as one the agent answers
    // does, the INPUT's ELSE run once however it is cancelled
    @Test
    public void aChangeWaitsForAValueOrForCancellation() {
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPChrome");
        assertThat(form.locator("[lsfusion-container='PROPERTY(onFirst)']")).isVisible();
        assertEquals("{}", callForm("activateTab", "{\"tab\":\"chromeSecond\"}"));
        String change = formMethod("changeProperty", "{\"property\":\"onInput\"}");
        String type = "{\"type\":\"string\"}";
        String first = input(CLIENT_TOOL, change, type);
        String refused = call(OPERATION_TOOL, value(first, "{\"text\":\"entered\"}"));
        assertTrue(refused, refused.startsWith(OPERATION_TOOL + " error: ") && refused.contains("is not a string"));
        assertThat(dialog(INPUT)).isVisible();
        assertEquals("{}", call(OPERATION_TOOL, value(first, "\"entered\"")));
        assertThat(form.locator("[lsfusion-container='PROPERTY(onSecond)'] input")).hasValue("entered");
        assertEquals("{}", call(OPERATION_TOOL, operation(input(CLIENT_TOOL, change, type), "cancel")));
        String third = input(CLIENT_TOOL, change, type);
        answerDialog(INPUT, "Cancel");
        assertEquals("{}", call(OPERATION_TOOL, operation(third)));
        String fourth = input(CLIENT_TOOL, change, type);
        page.keyboard().press("Escape");
        assertEquals("{}", call(OPERATION_TOOL, operation(fourth)));
        String fifth = input(CLIENT_TOOL, change, type);
        dialog(INPUT).locator("input").fill("by the user");
        answerDialog(INPUT, "OK");
        assertEquals("{}", call(OPERATION_TOOL, operation(fifth)));
        assertThat(form.locator("[lsfusion-container='PROPERTY(onSecond)'] input")).hasValue("by the user");
        assertEquals("second, typed, cancelled, cancelled, cancelled, typed",
                call("lsfusion_eval", "{\"script\":\"run() { RETURN UiWebMCP.uiWebMCPChromeDone(); }\",\"form\":{}}", VALUES));
    }

    // the navigator's exec has no cell either. An answer refused leaves the same input open, a NULL answers it
    @Test
    public void aNavigatorExecWaitsForTheRequestedNumber() {
        loadWithAgent();
        String exec = "{\"action\":\"UiWebMCP.uiWebMCPInputNumber\"}";
        String type = "{\"type\":\"number\",\"value\":7}";
        String id = input("lsfusion_exec", exec, type);
        String both = call(OPERATION_TOOL, "{\"operation\":\"" + id + "\",\"answer\":\"cancel\",\"value\":null}");
        assertTrue(both, both.startsWith(OPERATION_TOOL + " error: ") && both.contains("answer") && both.contains("value"));
        String refused = call(OPERATION_TOOL, value(id, "\"many\""));
        assertTrue(refused, refused.startsWith(OPERATION_TOOL + " error: ") && refused.contains("is not a number"));
        assertThat(dialog(INPUT)).isVisible();
        assertEquals("0", call(OPERATION_TOOL, value(id, "0"), VALUES));
        assertEquals("null", call(OPERATION_TOOL, value(input("lsfusion_exec", exec, type), "null"), VALUES));
    }

    // a file the agent cannot give through the browser's file chooser goes through the call, as a file given to
    // lsfusion_eval does - where no extension is given it is taken from fileName, a result's name naming the entry
    @Test
    public void anImportWaitsForTheAgentsFile() throws Exception {
        openItems();
        String change = formMethod("changeProperty", "{\"property\":\"uiWebMCPImport\"}");
        String type = "{\"type\":\"file\"}";
        assertEquals("{}", call(OPERATION_TOOL, value(input(CLIENT_TOOL, change, type), "{\"base64\":\"YWJj\",\"fileName\":\"a.csv\"}")));
        assertEquals("csv abc", formNote());
        assertEquals("{}", call(OPERATION_TOOL, value(input(CLIENT_TOOL, change, type), "{\"text\":\"café\",\"fileName\":\"items.csv\",\"extension\":\".txt\"}")));
        assertEquals("txt café", formNote());
        assertEquals("{}", call(OPERATION_TOOL, value(input(CLIENT_TOOL, change, type), "{\"type\":\"file\",\"name\":\"result.csv\",\"mimeType\":\"text/plain\",\"size\":3,\"text\":\"abc\"}")));
        assertEquals("file abc", formNote());
        assertEquals("{}", call(OPERATION_TOOL, value(input(CLIENT_TOOL, change, type), "\"plain\"")));
        assertEquals("file plain", formNote());

        // the server reads the file, the input answered by then: one it can not read fails the call
        String[] failing = interim(8, OPERATION_TOOL, value(input(CLIENT_TOOL, change, type), "{\"base64\":\"!\"}"));
        assertFailureShown(failing, "file.base64 is not valid base64");
        String failed = call(OPERATION_TOOL, operation(failing[1], "close"));
        assertTrue(failed, failed.contains("file.base64 is not valid base64"));
        reported("file.base64 is not valid base64");
        assertEquals("file plain", formNote());
    }

    // a call whose action opens a form and waits until it is closed - a NEW of a list does, opening the card - answers
    // as the form opens that it waits, and for which form, by the address the tools take: the agent works in the form,
    // closes it, and lsfusion_operation gives the call's own answer once the action, going on, is done
    @Test
    public void aCallWaitingForAFormAnswersWhatItWaitsFor() throws Exception {
        openItems();
        String[] waiting = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPOpenWait\"}"));
        assertEquals(String.join(" | ", waiting), "waiting", waiting[0]);
        String other = "{\"name\":\"UiWebMCP.uiWebMCPOther\",\"label\":\"\",\"window\":\"System.forms\"}";
        assertEquals("{\"form\":" + other + "}", waiting[2]);
        assertThat(form("UiWebMCP.uiWebMCPOther")).isVisible();
        // ... while it waits the agent can still read the form the other one blocks
        assertEquals("true 3", state(ITEMS_STATE,
                "state => state.blocked + ' ' + state.groups.i.rowCount"));
        assertEquals(OPERATION_TOOL + " error: operation `" + waiting[1] + "` waits for a form, which is answered by closing it: lsfusion_client with `form` " + other
                        + ", `close` - or, for a form docked into no `FORMS` window, `changeProperty` of `formClose`",
                call(OPERATION_TOOL, operation(waiting[1], "yes")));
        // ... the form the agent works in by that address, and closes
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"changeProperty\",\"args\":{\"property\":\"uiWebMCPNote\",\"value\":\"in the form\"},\"form\":" + other + "}"));
        assertThat(form("UiWebMCP.uiWebMCPOther").locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue("in the form");
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"close\",\"form\":" + other + "}"));
        assertThat(form("UiWebMCP.uiWebMCPOther")).hasCount(0);

        // the call's answer, the action done after the form - and again, as an answer lost on its way is asked again
        assertEquals("{}", call(OPERATION_TOOL, operation(waiting[1])));
        assertEquals("{}", call(OPERATION_TOOL, operation(waiting[1])));
        assertEquals(OPERATION_TOOL + " error: operation `" + waiting[1] + "` waits for no answer: it is done, lsfusion_operation with `operation` alone gives its answer", call(OPERATION_TOOL, operation(waiting[1], "yes")));
        assertEquals("after the form", formNote());
        assertEquals(OPERATION_TOOL + " error: no operation `none` on this page: an operation is the `operation` of a call's answer, and the page loaded again has none of the ones before",
                call(OPERATION_TOOL, operation("none")));
    }

    // ... and one whose action asks a question, and, answered, asks again: each question is told in turn -
    // lsfusion_operation tells the next one at once, even one asked before it was called -, the user answering it,
    // until the action is done. An answer is to the question told: the agent's answer to the first, which the user has
    // answered, is no answer to the second
    @Test
    public void aCallAskingAgainAnswersEachQuestionInTurn() throws Exception {
        openItems();
        String[] first = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPAskTwice\"}"));
        assertAsks(first, "question", "First?", "[\"yes\",\"no\"]");
        answerDialog("First?", "Yes");
        assertThat(dialog("Second?")).isVisible();
        assertEquals(OPERATION_TOOL + " error: operation `" + first[1] + "` waits for what it has not told yet: lsfusion_operation with `operation` alone tells it",
                call(OPERATION_TOOL, operation(first[1], "yes")));
        assertThat(dialog("Second?")).isVisible();
        String[] next = interim(5, OPERATION_TOOL, operation(first[1]));
        assertAsks(next, "question", "Second?", "[\"yes\",\"no\"]");
        assertEquals(first[1], next[1]);
        answerDialog("Second?", "Yes");
        assertEquals("{}", call(OPERATION_TOOL, operation(first[1])));
        assertEquals("asked twice", formNote());
    }

    // ... and the agent answers them itself, as the user does: lsfusion_operation, given the answer - one of those the
    // call says -, answers what the operation is then - the next question at once, its answer once it is done; an
    // answer that is none of them is refused, the question left asked. A message is answered as a question is
    @Test
    public void anAgentAnswersWhatTheCallAsks() throws Exception {
        openItems();
        String[] first = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPAskTwice\"}"));
        assertAsks(first, "question", "First?", "[\"yes\",\"no\"]");
        String refused = call(OPERATION_TOOL, value(first[1], "null"));
        assertTrue(refused, refused.startsWith(OPERATION_TOOL + " error: ") && refused.contains("input"));
        assertEquals(OPERATION_TOOL + " error: `answer` must be one of yes, no", call(OPERATION_TOOL, operation(first[1], "maybe")));
        assertThat(dialog("First?")).isVisible();
        assertAsks(interim(5, OPERATION_TOOL, operation(first[1], "yes")), "question", "Second?", "[\"yes\",\"no\"]");
        assertThat(dialog("First?")).hasCount(0);
        assertThat(dialog("Second?")).isVisible();
        assertEquals("{}", call(OPERATION_TOOL, operation(first[1], "yes")));
        assertThat(dialog("Second?")).hasCount(0);
        assertEquals("asked twice", formNote());

        String[] told = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPTell\"}"));
        assertAsks(told, "message", "Told", "[\"close\"]");
        assertEquals("{}", call(OPERATION_TOOL, operation(told[1], "close")));
        assertThat(dialog("Told")).hasCount(0);
        assertEquals("told", formNote());
    }

    // ... and a question the client asks itself, before any request: closing a form whose changes are not saved - the
    // form's close button pressed by the agent, lsfusion_client's `close` -, the call answers it as it does an
    // action's, and goes on with the answer as the call: a no leaves the form open, the call done; after a yes, the
    // question the close's request asks is the call's next. The question asked as the answer of the call's request is
    // dispatched - a CLOSE FORM its action runs - is the call's as well
    @Test
    public void aCallClosingAChangedFormAnswersTheClientsQuestion() throws Exception {
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPClosing");
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).isVisible();
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":\"not saved\"}"));
        String question = "Do you really want close the form without applying the changes ?";
        String[] pressed = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"formClose\"}"));
        assertAsks(pressed, "question", question, "[\"yes\",\"no\"]");
        answerDialog(question, "No");
        assertEquals("{}", call(OPERATION_TOOL, operation(pressed[1])));
        assertThat(form).isVisible();

        String[] closing = interim(8, "lsfusion_eval", "{\"script\":\"run() { CLOSE FORM UiWebMCP.uiWebMCPClosing; }\"}");
        assertAsks(closing, "question", question, "[\"yes\",\"no\"]");
        assertEquals("", call(OPERATION_TOOL, operation(closing[1], "no"), VALUES));
        assertThat(dialog(question)).hasCount(0);
        assertThat(form).isVisible();

        String[] asked = interim(8, CLIENT_TOOL, formMethod("close", "{}"));
        assertAsks(asked, "question", question, "[\"yes\",\"no\"]");
        assertThat(dialog(question)).isVisible();
        assertAsks(interim(5, OPERATION_TOOL, operation(asked[1], "yes")), "question", "Closing?", "[\"yes\",\"no\"]");
        assertThat(dialog(question)).hasCount(0);
        assertThat(dialog("Closing?")).isVisible();
        assertEquals("{}", call(OPERATION_TOOL, operation(asked[1], "yes")));
        assertThat(dialog("Closing?")).hasCount(0);
        assertThat(form).hasCount(0);
    }

    // the same close with state: a no keeps the form and its filter, a yes gives the navigator, though another form
    // now has the very address the close was made at, {}
    @Test
    public void aCloseAnswersWithTheNavigatorsStateOnlyOnceClosed() throws Exception {
        openItems();
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"UiWebMCP.uiWebMCPOther\"}}"));
        assertThat(form("UiWebMCP.uiWebMCPOther").locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).isVisible();
        assertEquals("{}", call(CLIENT_TOOL, "{\"method\":\"activate\",\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"}}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":\"not saved\"}"));
        String close = withState(formMethod("close", "{}"), "{\"groups\":[\"i\"]}");
        String question = "Do you really want close the form without applying the changes ?";
        String[] asked = interim(8, CLIENT_TOOL, close);
        assertAsks(asked, "question", question, "[\"yes\",\"no\"]");
        assertEquals("i not saved", call(OPERATION_TOOL, operation(asked[1], "no"),
                "answer => Object.keys(answer.state.groups).join() + ' ' + answer.state.properties.uiWebMCPNote.value"));

        asked = interim(8, CLIENT_TOOL, close);
        assertAsks(asked, "question", question, "[\"yes\",\"no\"]");
        assertEquals("UiWebMCP.uiWebMCPOther false", call(OPERATION_TOOL, operation(asked[1], "yes"),
                "answer => answer.state.forms.map(form => form.name).join() + ' ' + ('groups' in answer.state)"));
        assertThat(form("UiWebMCP.uiWebMCPItems")).hasCount(0);
    }

    // ... and a question the call's request asks once its action is done: the form shows in the same request what the
    // action changed, running its local events then - here one of the change the script made -, and the call answers
    // that it waits for that question as for one of its action, and with the action's result once it is answered
    @Test
    public void aCallAnswersAQuestionItsRequestAsksAfterTheAction() throws Exception {
        openItems();
        gridsSettled(); // the form updated in the call's request, not in a later one of the grids': a request waiting puts it off
        String[] asked = interim(8, "lsfusion_eval", "{\"script\":\"run() { UiWebMCP.uiWebMCPNote() <- 'asks after'; RETURN 7; }\",\"form\":{}}");
        assertAsks(asked, "question", "After?", "[\"yes\",\"no\"]");
        assertEquals("7", call(OPERATION_TOOL, operation(asked[1], "yes"), VALUES));
        assertThat(dialog("After?")).hasCount(0);
        assertEquals("asked after", formNote());
    }

    // a message the call's action shows NOWAIT - as the server shows a constraint an apply breaks, cancelling the apply -
    // pauses nothing, but the call waits for it till it is closed: the user is shown what the call did, and so is the
    // agent. A script applying a session of its own that the constraint cancels answers that it waits for the
    // constraint's message, the answer the agent closes it with being the script's own answer - here, what it read of the
    // cancel -, and nothing is saved; a warning an apply shows, cancelling nothing, is waited for as well, here till the
    // user closes it, and the order is saved. A message the log takes (`LOG`, `INFO`), shown in no dialog, is not waited
    // for
    @Test
    public void aCallWaitsForTheMessageAFailedApplyShows() throws Exception {
        exec("UiWebMCP.uiWebMCPDropOrders");
        loadWithAgent();
        String[] failed = interim(8, "lsfusion_eval", "{\"script\":\"run() { NEWSESSION { NEW o = UiWebMCP.UiWebMCPOrder { } APPLY; RETURN 'applied: ' + (IF canceled() THEN 'canceled' ELSE 'ok'); } }\"}");
        assertNotSet(failed);
        assertEquals("applied: canceled", call(OPERATION_TOOL, operation(failed[1], "close"), VALUES));
        assertThat(dialog(NOT_SET)).hasCount(0);
        assertEquals("0", orders());

        String[] warned = interim(8, "lsfusion_eval", "{\"script\":\"run() { NEWSESSION { NEW o = UiWebMCP.UiWebMCPOrder { UiWebMCP.uiWebMCPOrderKind(o) <- 'rush'; } APPLY; } RETURN UiWebMCP.uiWebMCPOrderCount(); }\"}");
        assertAsks(warned, "message", "A rush order", "[\"close\"]");
        closeDialog("A rush order");
        assertEquals("1", call(OPERATION_TOOL, operation(warned[1]), VALUES));

        // ... and three messages at once - of three types, which the server does not join into one -, each in turn, in
        // the order they were shown: the agent's answer is to the one the call told, the next one shown after it the one
        // the call tells next. The one closed under another, while a form's input had the keyboard before them, leaves the
        // keyboard to the one above it
        Locator note = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCP").locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input");
        assertThat(note).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(30_000));
        note.focus();
        assertThat(note).isFocused();
        String[] first = interim(8, "lsfusion_eval", "{\"script\":\"run() { MESSAGE 'First said' NOWAIT; MESSAGE 'Second said' NOWAIT WARN; MESSAGE 'Third said' NOWAIT SUCCESS; RETURN 2; }\"}");
        assertAsks(first, "message", "First said", "[\"close\"]");
        for (String said : new String[] {"First said", "Second said", "Third said"}) // shown at once
            assertThat(dialog(said)).isVisible();
        assertThat(dialog("Third said").locator(":focus")).hasCount(1);
        assertAsks(interim(5, OPERATION_TOOL, operation(first[1], "close")), "message", "Second said", "[\"close\"]");
        assertThat(dialog("First said")).hasCount(0);
        assertAsks(interim(5, OPERATION_TOOL, operation(first[1], "close")), "message", "Third said", "[\"close\"]");
        assertThat(dialog("Second said")).hasCount(0);
        assertThat(dialog("Third said").locator(":focus")).hasCount(1);
        assertEquals("2", call(OPERATION_TOOL, operation(first[1], "close"), VALUES));
        assertThat(dialog("Third said")).hasCount(0);
        assertEquals("3", call("lsfusion_eval", "{\"script\":\"run() { MESSAGE 'Logged' INFO NOWAIT; MESSAGE 'Logged too' LOG NOWAIT; RETURN 3; }\"}", VALUES));
    }

    private void openOrderWithoutKind() throws Exception {
        exec("UiWebMCP.uiWebMCPDropOrders");
        loadWithAgent();
        Locator form = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPOrders");
        // a run's first form opens slowly on the server just started
        assertThat(form.locator("button[lsfusion-container='PROPERTY(formApply())']")).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(30_000));
        assertEquals("", call("lsfusion_eval", "{\"script\":\"run() { NEW o = UiWebMCP.UiWebMCPOrder { } }\",\"form\":{}}", VALUES));
    }

    // ... and so does a save of a form's session that the constraint cancels - the form's Save pressed through
    // lsfusion_client, or its action run by lsfusion_exec, as a click runs it -: nothing is saved. Once the order has its
    // kind, the save answers at once
    @Test
    public void aSaveOfAFormTheConstraintCancelsWaitsForItsMessage() throws Exception {
        openOrderWithoutKind();
        String[] pressed = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"formApply\"}"));
        assertNotSet(pressed);
        assertEquals("{}", call(OPERATION_TOOL, operation(pressed[1], "close")));
        String[] run = interim(8, "lsfusion_exec", "{\"action\":\"System.formApply\",\"form\":{}}");
        assertNotSet(run);
        assertEquals("", call(OPERATION_TOOL, operation(run[1], "close"), VALUES));
        assertEquals("0", orders());

        assertEquals("{}", callForm("changeProperty", "{\"property\":\"o.kind\",\"value\":\"plain\"}"));
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"formApply\"}"));
        assertEquals("1", orders());
    }

    // the NOWAIT message outlives the request: the form is current again only once the message is closed. A change
    // made since leaves the state the call answered with as it was
    @Test
    public void aCallKeepsTheStateFromWhenItsLastWaitEnded() throws Exception {
        openOrderWithoutKind();
        String[] pressed = interim(8, CLIENT_TOOL, withState(formMethod("changeProperty", "{\"property\":\"formApply\"}"), "{}"));
        assertNotSet(pressed);
        assertEquals("false", state("{\"form\":{\"name\":\"UiWebMCP.uiWebMCPOrders\"},\"state\":{}}", "state => !!state.current"));
        String answer = call(OPERATION_TOOL, operation(pressed[1], "close"));
        String now = "state => window.uiWebMCPText({state})";
        assertEquals(state(FORM_STATE, now), answer);
        assertEquals("{}", callForm("changeProperty", "{\"property\":\"o.kind\",\"value\":\"plain\"}"));
        assertNotEquals(answer, state(FORM_STATE, now));
        assertEquals(answer, call(OPERATION_TOOL, operation(pressed[1])));
    }

    // ... the call waiting for the message of the order's constraint, shown to the user - its text, and the table of
    // the orders that break it, as the user reads them -, and the orders saved
    private static final String NOT_SET = " is not set";
    private void assertNotSet(String[] interim) {
        assertEquals(String.join(" | ", interim), "waiting", interim[0]);
        assertTrue(interim[2], interim[2].startsWith("{\"message\":\"lsFusion: Property ") && interim[2].contains(NOT_SET + "\\nOrder (ID)\\n")
                && interim[2].endsWith("\",\"answers\":[\"close\"]}"));
        assertThat(dialog(NOT_SET)).isVisible();
    }
    private String orders() {
        return call("lsfusion_eval", "{\"script\":\"run() { RETURN OVERRIDE UiWebMCP.uiWebMCPOrderCount(), 0; }\"}", VALUES);
    }

    // A call made while another call's question was open waited in the form's queue and ran whatever was answered. It is
    // not made, and says which operation the question is answered through; the form is read all the same, and the next
    // question holds a call off as the first does
    @Test
    public void aCallIsNotMadeWhereAnotherCallAsksTheUser() throws Exception {
        openItems();
        String[] asking = interim(8, CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPAskTwice\"}"));
        assertAsks(asking, "question", "First?", "[\"yes\",\"no\"]");
        String change = "{\"method\":\"changeProperty\",\"args\":{\"property\":\"uiWebMCPNote\",\"value\":\"not asked for\"}" + ITEMS;
        List<String> sent = requests("ExecuteEventAction");
        assertNotMade(CLIENT_TOOL, change, "First?\",\"answers\":[\"yes\",\"no\"]}", "operation `" + asking[1] + "` waits for");
        assertEquals("3", state(ITEMS_STATE, "state => state.groups.i.rowCount"));
        assertAsks(interim(5, OPERATION_TOOL, operation(asking[1], "yes")), "question", "Second?", "[\"yes\",\"no\"]");
        assertNotMade(CLIENT_TOOL, change, "Second?\",\"answers\":[\"yes\",\"no\"]}", "operation `" + asking[1] + "` waits for");
        assertTrue(sent.toString(), sent.isEmpty());
        assertEquals("{}", call(OPERATION_TOOL, operation(asking[1], "yes")));
        assertEquals("asked twice", formNote());
        assertEquals("{}", call(CLIENT_TOOL, change)); // ... and made once the user is asked nothing there
        assertEquals("not asked for", formNote());
    }
    private static final String ITEMS = ",\"form\":{\"name\":\"UiWebMCP.uiWebMCPItems\"}}";
    private void assertNotMade(String tool, String arguments, String waiting, String whose) {
        String answer = callWithin(3, tool, arguments, "answer => window.uiWebMCPText(answer)");
        assertTrue(answer, answer.startsWith(tool + " error: the call is not made while the form waits for the user to do {\"")
                && answer.endsWith(waiting + ", which " + whose));
    }

    // ... and where the user's own action waits, for a form the user's click opened: no operation waits for that form,
    // which the user is to close. A change and a read alike, neither run after it is closed
    @Test
    public void aCallIsNotMadeWhereTheUsersActionWaits() throws Exception {
        openItems();
        form("UiWebMCP.uiWebMCPItems").locator("button[lsfusion-container='PROPERTY(uiWebMCPOpenWait())']").click();
        Locator other = form("UiWebMCP.uiWebMCPOther");
        assertThat(other).isVisible();
        for (String method : Arrays.asList("{\"method\":\"changeProperty\",\"args\":{\"property\":\"uiWebMCPNote\",\"value\":\"not asked for\"}",
                "{\"method\":\"getStatistics\",\"args\":" + COUNT))
            assertNotMade(CLIENT_TOOL, method + ITEMS,
                    "form\":{\"name\":\"UiWebMCP.uiWebMCPOther\",\"label\":\"\",\"window\":\"System.forms\"}}", "no operation waits for: it is done on the page");
        close(other);
        assertThat(form("UiWebMCP.uiWebMCPItems").locator("[lsfusion-container='PROPERTY(uiWebMCPNote())'] input")).hasValue("after the form");
    }

    // ... but a call sent before the other one's question is asked - an agent makes several at once - waits behind it: it
    // only runs, saying which operation that question is answered through, and has none to answer; it is done after it
    @Test
    public void aCallSentBeforeAnotherOnesQuestionRunsOnceItIsAnswered() throws Exception {
        openItems();
        hold(); // both calls' requests made before the answer to the first one comes
        start("uiWebMCPAsking", CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPAskTwice\"}"));
        start("uiWebMCPHeldUp", CLIENT_TOOL, formMethod("changeProperty", "{\"property\":\"uiWebMCPNote\",\"value\":\"held up\"}"));
        release();
        String[] asking = startedInterim(8, "uiWebMCPAsking");
        assertAsks(asking, "question", "First?", "[\"yes\",\"no\"]");
        String[] heldUp = startedInterim(12, "uiWebMCPHeldUp"); // once the call has run 10 s
        assertEquals("running", heldUp[0]);
        assertEquals("", heldUp[2]);
        assertEquals("The call is not done: it waits behind an action that waits for the user to do " + asking[2] + ", which operation `" + asking[1] + "` waits for."
                + " lsfusion_operation with this `operation` gives its answer; calling " + CLIENT_TOOL + " again would run it again.", heldUp[3]);
        assertEquals(OPERATION_TOOL + " error: operation `" + heldUp[1] + "` waits for no answer: it runs", call(OPERATION_TOOL, operation(heldUp[1], "yes")));
        assertAsks(interim(5, OPERATION_TOOL, operation(asking[1], "yes")), "question", "Second?", "[\"yes\",\"no\"]");
        assertEquals("{}", call(OPERATION_TOOL, operation(asking[1], "yes")));
        assertEquals("{}", call(OPERATION_TOOL, operation(heldUp[1])));
        assertEquals("held up", formNote());
    }

    // ... but the navigator's calls wait for no other, as those of two forms do not: one made while another's question is
    // open is done and answered - it answered that it runs, and an agent asked whether to save made it again, and it was
    // saved twice -, and one that shows the user something too waits for it in its own operation, the first question
    // answered under it
    @Test
    public void aCallInTheNavigatorIsDoneWhileAnotherAsksTheUser() throws Exception {
        exec("UiWebMCP.uiWebMCPDropOrders");
        loadWithAgent();
        String[] asking = interim(8, "lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPAskCrash\"}");
        assertAsks(asking, "question", "Crash?", "[\"yes\",\"no\"]");
        String save = "NEWSESSION { NEW o = UiWebMCP.UiWebMCPOrder { UiWebMCP.uiWebMCPOrderKind(o) <- 'plain'; } APPLY; }";
        String saved = "{\"results\":[],\"status\":200}";
        assertEquals(saved, call("lsfusion_eval", "{\"script\":\"run() { " + save + " }\"}"));
        assertEquals("1", orders());
        assertThat(dialog("Crash?")).isVisible();

        String[] telling = interim(8, "lsfusion_eval", "{\"script\":\"run() { " + save + " MESSAGE 'Saved'; }\"}");
        assertAsks(telling, "message", "Saved", "[\"close\"]");
        call(OPERATION_TOOL, operation(asking[1], "no"));
        assertThat(dialog("Crash?")).hasCount(0);
        assertThat(dialog("Saved")).isVisible();
        assertEquals(saved, call(OPERATION_TOOL, operation(telling[1], "close")));
        assertEquals("2", orders());
    }

    // ... nor does a window one of them opens go under the one another waits for: it is on top, and is the form the user is
    // in - under it, it was out of the user's reach till that one was closed
    @Test
    public void aWindowOfTheNavigatorIsOnTopOfTheOneAnotherActionWaitsFor() {
        loadWithAgent();
        Locator first = page.locator(".modal-form [lsfusion-form='UiWebMCP.uiWebMCPOther']"), second = page.locator(".modal-form [lsfusion-form='UiWebMCP.uiWebMCPOrders']");
        interim(8, "lsfusion_eval", "{\"script\":\"run() { SHOW UiWebMCP.uiWebMCPOther FLOAT WAIT; }\"}");
        assertThat(first).isVisible();
        interim(8, "lsfusion_eval", "{\"script\":\"run() { SHOW UiWebMCP.uiWebMCPOrders FLOAT WAIT; }\"}");
        second.click(new Locator.ClickOptions().setTrial(true).setTimeout(5_000)); // nothing is over it
        callForm("changeProperty", "{\"property\":\"formClose\"}"); // of the form the user is in
        assertThat(second).hasCount(0);
        assertThat(first).isVisible();
    }

    // an exec of the navigator whose action asks, and fails once answered - and an activate of its element, which
    // answers its request's Promise as exec does: the call is told the question - the navigator's controller knows the
    // call its exec is for -, and its answer is the failure, which the server sends to the request's continuation: the
    // navigator's controller rejects the call's Promise then too, as a form's does. The box saying why is the call's to
    // wait for till it is closed, as its request's is
    @Test
    public void aNavigatorCallFailingAfterItsQuestionAnswersTheFailure() {
        assertNavigatorFailure("lsfusion_exec", "{\"action\":\"UiWebMCP.uiWebMCPAskCrash\"}");
    }

    @Test
    public void activateReportsItsActionsQuestionAndFailure() {
        assertNavigatorFailure(CLIENT_TOOL, "{\"method\":\"activate\",\"args\":{\"element\":\"UiWebMCP.uiWebMCPAskCrash\"}}");
    }

    private void assertNavigatorFailure(String tool, String arguments) {
        loadWithAgent();
        String[] asked = interim(8, tool, arguments);
        assertAsks(asked, "question", "Crash?", "[\"yes\",\"no\"]");
        assertFailureShown(interim(8, OPERATION_TOOL, operation(asked[1], "yes")), "uiWebMCPCrash: the action failed");
        String failed = call(OPERATION_TOOL, operation(asked[1], "close"));
        assertTrue(failed, failed.startsWith(tool + " error: ") && failed.contains("uiWebMCPCrash: the action failed"));
        assertThat(dialog("uiWebMCPCrash: the action failed")).hasCount(0);
        reported("uiWebMCPCrash: the action failed");
    }

    // the items form, open, of the three items
    private void openItems() throws Exception {
        exec("UiWebMCP.uiWebMCPSeedItems");
        loadWithAgent();
        Locator items = open("UiWebMCP.uiWebMCPFolder", "UiWebMCP.uiWebMCPItems");
        assertThat(items.locator("td[lsfusion-container='PROPERTY(name)']")).hasCount(3);
    }

    // the platform's dialog that changes a user's password (Authentication.changePasswordUser) gives the agent none of
    // the three typed into it, as the user sees none. It changes the password only by the right old one and the new one
    // repeated - one left out, or typed and cleared, is no repeat -, and opened again in the same session it has nothing
    // of what was typed before
    @Test
    public void theDialogOfAPasswordsChangeGivesTheAgentNoPassword() throws Exception {
        String old = "old" + System.nanoTime(), changed = "new" + System.nanoTime();
        exec("UiWebMCP.uiWebMCPSeedUser", old);
        loadWithAgent();
        open("UiWebMCP.uiWebMCPFolder", page.locator("[lsfusion-container='UiWebMCP.uiWebMCPChangePassword']"));
        changePassword("Wrong old password", "wrong" + old, changed, changed);
        changePassword("New passwords do not match", old, changed);
        changePassword("New passwords do not match", old, changed, changed, "");
        check("UiWebMCP.uiWebMCPCheckPassword", old);
        changePassword("Password has been changed", old, changed, changed);
        check("UiWebMCP.uiWebMCPCheckPassword", changed);
    }
    // ... the dialog open now, what is typed into it - the old password, the new one, its repeat, and what the repeat is
    // changed to -, and the message its OK ends with
    private void changePassword(String message, String... typed) {
        Locator dialog = form("Authentication.changePasswordUser");
        String[] fields = {"valueOld", "valueNew1", "valueNew2", "valueNew2"};
        for (int i = 0; i < typed.length; i++) {
            Locator input = dialog.locator("[lsfusion-container='PROPERTY(" + fields[i] + ")'] input");
            String text = typed[i];
            answered(0, () -> page.waitForRequest(request -> carries(request.postData(), "ExecuteEventAction"), () -> {
                input.dblclick(); // opens the editor, which the focus the dialog gives its first field does not
                input.fill(text);
                input.press("Tab");
            }));
        }
        String state = state(FORM_STATE, "answer => JSON.stringify(answer)");
        assertTrue(state, !state.contains(typed[0]) && !state.contains(typed[1]));
        assertEquals("true false,true false,true false", state(FORM_STATE, "answer => ['valueOld', 'valueNew1', 'valueNew2']"
                + ".map(name => answer.properties[name]).map(entry => entry.echoSymbols + ' ' + ('value' in entry)).join()"));
        action(dialog, "formOk").click();
        closeDialog(message);
    }

    // a call that takes longer than the page waits answers, before it is done, that it runs; lsfusion_operation gives
    // its answer once it is
    @Test
    public void aLongCallAnswersThatItRuns() {
        loadWithAgent();
        String[] running = interim(15, "lsfusion_eval", "{\"script\":\"run() { sleep(12000); RETURN 7; }\"}");
        assertEquals(String.join(" | ", running), "running", running[0]);
        assertEquals("7", call(OPERATION_TOOL, operation(running[1]), VALUES));
    }

    // ... and a wait of the client's own, which ends by itself - a function of the page that answers later -, is no
    // wait for the user: the call answers when it is done, with the answer
    @Test
    public void aWaitThatEndsByItselfIsNoWaitForTheUser() {
        loadWithAgent();
        page.evaluate("() => { window.uiWebMCPLater = (controller, onResult) => { setTimeout(() => onResult('later'), 1500); }; }");
        assertEquals("later", callWithin(8, "lsfusion_eval", "{\"script\":\"run() { LOCAL r = STRING (); INTERNAL CLIENT 'uiWebMCPLater' TO r; RETURN r(); }\"}", VALUES));
    }
}
