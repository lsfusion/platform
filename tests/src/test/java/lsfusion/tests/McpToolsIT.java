package lsfusion.tests;

import com.sun.net.httpserver.HttpServer;
import lsfusion.base.remote.RMIUtils;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.ComputerInfo;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.connection.UserInfo;
import lsfusion.interop.logics.remote.RemoteLogicsInterface;
import lsfusion.interop.logics.remote.RemoteLogicsLoaderInterface;
import lsfusion.interop.session.ExternalRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static lsfusion.tests.TestServer.BASE;

/** The MCP server's tools, on a server of its own. The web client's /mcp only carries a request's body to the
 *  server's RemoteLogicsInterface.mcp, which is what this calls. */
public class McpToolsIT {

    private static final String DATABASE = "lsfusion_test_mcp_" + ProcessHandle.current().pid();

    private static Process server;
    private static RemoteLogicsInterface logics;

    // a stand-in for the central MCP server (ai.lsfusion.org), which the server's tools lsfusion_get_guidance,
    // lsfusion_retrieve_docs and lsfusion_report_feedback are run by: it answers with the query of the request -
    // initialize with instructions and a session of its own, a tool with its text -, and keeps every request as
    // "<method> <query> <session>", the method a JSON-RPC one or DELETE, the end of a session
    private static HttpServer center;
    private static final List<String> centerRequests = new CopyOnWriteArrayList<>();
    private static final AtomicInteger centerSessions = new AtomicInteger();
    private static volatile boolean centerDown;

    @BeforeClass
    public static void startServer() throws Exception {
        // by freePorts : not a port a server of the other fork is about to take
        center = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), TestServer.freePorts(1)[0]), 0);
        center.createContext("/mcp", exchange -> {
            String method = exchange.getRequestMethod().equals("POST")
                    ? new JSONObject(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)).getString("method")
                    : exchange.getRequestMethod();
            String query = exchange.getRequestURI().getRawQuery();
            String session = exchange.getRequestHeaders().getFirst("mcp-session-id");
            JSONObject result = null;
            if (method.equals("initialize")) {
                session = "s" + centerSessions.incrementAndGet();
                exchange.getResponseHeaders().set("mcp-session-id", session);
                result = new JSONObject().put("protocolVersion", "2024-11-05").put("capabilities", new JSONObject())
                        .put("serverInfo", new JSONObject().put("name", "center").put("version", "0")).put("instructions", "instructions " + query);
            } else if (method.equals("tools/call"))
                result = new JSONObject().put("content", new JSONArray().put(new JSONObject().put("type", "text").put("text", "called " + query)));
            centerRequests.add(method + " " + query + " " + session);
            if (centerDown) {
                exchange.sendResponseHeaders(503, -1);
                exchange.close();
                return;
            }
            byte[] body = new JSONObject().put("jsonrpc", "2.0").put("id", 1).put("result", result).toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        center.start();

        int[] ports = TestServer.freePorts(4);
        Path log = BASE.resolve("target/server-mcp.log");
        server = TestServer.start(DATABASE, ports, log, BASE.resolve("target/classes"),
                "settings.enableAPI=2", // the calls here are anonymous
                "lsfusion.server.mcpCenterUrl=http://localhost:" + center.getAddress().getPort() + "/mcp");
        TestServer.waitStarted(server, log);
        logics = RMIUtils.<RemoteLogicsLoaderInterface>rmiLookup("localhost", ports[1], "default", "RemoteLogicsLoader").getLogics();
    }

    @AfterClass
    public static void stopServer() throws Exception {
        if (server != null)
            TestServer.stop(server, DATABASE);
        if (center != null)
            center.stop(0);
    }

    // The center gives each path an agent reaches it by its own guidance, so the server names the path in every request
    // to the center: the page's WebMCP, which says so by `via=webapp` in the query of its request to /mcp, or else the
    // application's MCP. The session with the center is one for both, opened by the first call
    @Test
    public void theCenterIsToldThePathOfEveryRequest() throws Exception {
        centerRequests.clear();
        Assert.assertEquals("called via=webapp", remoteText("via=webapp"));
        Assert.assertEquals("called via=app", remoteText(null));
        Assert.assertEquals("called via=webapp", remoteText("port=7652&via=webapp")); // the page's own query stays before it
        Assert.assertEquals("called via=app", remoteText("via=ide")); // a path the server does not serve is the application's
        List<String> calls = new ArrayList<>(centerRequests);
        String session = calls.get(0).split(" ")[2];
        if (calls.get(0).startsWith("initialize ")) // the first call of the class's server opens the session
            Assert.assertEquals(centerRequests.toString(), "initialize via=webapp " + session, calls.remove(0));
        Assert.assertEquals(centerRequests.toString(), Arrays.asList("tools/call via=webapp " + session, "tools/call via=app " + session,
                "tools/call via=webapp " + session, "tools/call via=app " + session), calls);
    }

    // the server's initialize gives the client the center's instructions for its path, and ends the session it opened
    // for them; with no center to give them, none - the initialize does not fail
    @Test
    public void initializeGivesTheCentersInstructionsForThePath() throws Exception {
        for (String[] path : new String[][] {{null, "via=app"}, {"via=webapp", "via=webapp"}}) {
            centerRequests.clear();
            Assert.assertEquals("instructions " + path[1], initialize(path[0]).getString("instructions"));
            String session = centerRequests.get(0).split(" ")[2];
            Assert.assertEquals(Arrays.asList("initialize " + path[1] + " " + session, "DELETE " + path[1] + " " + session), centerRequests);
        }
        centerDown = true;
        try {
            JSONObject result = initialize(null);
            Assert.assertFalse(result.toString(), result.has("instructions"));
            Assert.assertEquals("lsfusion-server", result.getJSONObject("serverInfo").getString("name"));
        } finally {
            centerDown = false;
        }
    }

    private static JSONObject initialize(String query) throws Exception {
        return answer(send(new JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", "initialize")
                .put("params", new JSONObject().put("protocolVersion", "2025-06-18").put("capabilities", new JSONObject())
                        .put("clientInfo", new JSONObject().put("name", "test").put("version", "0"))).toString(), query));
    }

    // the text of lsfusion_get_guidance, which the center runs, called with `query` in the request to /mcp
    private static String remoteText(String query) throws Exception {
        JSONObject result = answer(send(new JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", "tools/call")
                .put("params", new JSONObject().put("name", "lsfusion_get_guidance").put("arguments", new JSONObject())).toString(), query));
        Assert.assertFalse(result.toString(), result.getBoolean("isError"));
        return result.getJSONArray("content").getJSONObject(0).getString("text");
    }

    // a tool that only reads - the application's files, the elements of its logic, the documentation, the guidance - is
    // marked so, with MCP's readOnlyHint; one that runs code or sends a report is not
    @Test
    public void theToolsThatOnlyReadAreMarkedSo() throws Exception {
        for (String name : Arrays.asList("lsfusion_files_list", "lsfusion_files_search", "lsfusion_files_read", "lsfusion_find_elements", "lsfusion_retrieve_docs", "lsfusion_get_guidance"))
            Assert.assertTrue(name, tool(name).getJSONObject("annotations").getBoolean("readOnlyHint"));
        for (String name : Arrays.asList("lsfusion_eval", "lsfusion_exec", "lsfusion_report_feedback")) {
            JSONObject annotations = tool(name).optJSONObject("annotations");
            Assert.assertFalse(name, annotations != null && annotations.optBoolean("readOnlyHint"));
        }
    }

    // the eval tool's params are JSON values, each given to the class of its parameter as an http request gives a string
    private static final String EVAL_NUMBER = "run(INTEGER i, BOOLEAN b) { RETURN (IF b THEN 'yes ' ELSE 'no ') + STRING[10](i + 1); }";

    @Test
    public void theEvalToolTakesAJsonNumberAndABoolean() throws Exception {
        Assert.assertEquals("yes 22", value(eval(EVAL_NUMBER, "[21, true]")));
        Assert.assertEquals("no 22", value(eval(EVAL_NUMBER, "[21, false]")));
        Assert.assertEquals("yes 22", value(eval(EVAL_NUMBER, "[\"21\", \"true\"]"))); // a string still is taken

        String numeric = value(eval("run(NUMERIC[10,2] n) { RETURN n; }", "[1.25]"));
        Assert.assertEquals(numeric, 0, new BigDecimal(numeric).compareTo(new BigDecimal("1.25")));
        Assert.assertEquals("21", value(eval("run(STRING s) { RETURN s; }", "[21.0]"))); // and the string of it for a string
    }

    @Test
    public void anIntegerWrittenWithAFractionOrAnExponentIsThatInteger() throws Exception {
        Assert.assertEquals("yes 22", value(eval(EVAL_NUMBER, "[21.0, true]")));
        Assert.assertEquals("yes 22", value(eval(EVAL_NUMBER, "[2.1e1, true]")));
        Assert.assertEquals("yes 1001", value(eval(EVAL_NUMBER, "[1e3, true]")));
        Assert.assertEquals("yes 1", value(eval(EVAL_NUMBER, "[0.000, true]")));
        Assert.assertEquals("yes 1", value(eval(EVAL_NUMBER, "[0e19, true]")));
        Assert.assertEquals("9223372036854775807", value(eval("run(LONG l) { RETURN l; }", "[9223372036854775807.0]")));
        Assert.assertEquals("-0.0", value(eval("run(DOUBLE d) { RETURN d; }", "[-0.0]"))); // a DOUBLE has its own zeros

        // a number that is no integer is refused, not cut to 21
        JSONObject fraction = eval(EVAL_NUMBER, "[21.5, true]");
        Assert.assertTrue(fraction.toString(), fraction.getBoolean("isError") && fraction.toString().contains("21.5"));
        // and one of a billion digits is refused without writing them out
        JSONObject huge = eval(EVAL_NUMBER, "[1e999999999, true]");
        Assert.assertTrue(huge.toString(), huge.getBoolean("isError") && huge.toString().contains("1E+999999999"));
    }

    @Test
    public void theEvalToolTakesNullForAParameter() throws Exception {
        String script = "run(STRING a, INTEGER b, FILE c, STRING d) { RETURN (IF a THEN 'a' ELSE '-') + (IF b THEN 'b' ELSE '-') + (IF c THEN 'c' ELSE '-') + (IF d THEN 'd' ELSE '-'); }";
        Assert.assertEquals("a--d", value(eval(script, "[\"x\", null, null, \"y\"]"))); // the parameters after a null are not shifted
        Assert.assertEquals("-bc-", value(eval(script, "[null, 1, {\"text\": \"z\"}]")));
    }

    @Test
    public void aBooleanIsTheLogicalClassesValue() throws Exception {
        Assert.assertEquals("false", value(eval("run(TBOOLEAN t) { RETURN t; }", "[false]")));
        Assert.assertEquals("true", value(eval("run(TBOOLEAN t) { RETURN t; }", "[true]")));
        Assert.assertEquals("false", value(eval("run(STRING s) { RETURN s; }", "[false]"))); // its text for a string
    }

    // The way the description gives for a file of another format than JSON
    @Test
    public void aFileIsReturnedFromALocalProperty() throws Exception {
        Assert.assertEquals("1;x", result(eval("run() { LOCAL f = FILE(); EXPORT CSV FROM a = 1, b = 'x' TO f; RETURN f(); }", "[]")).getString("text").trim());
    }

    @Test
    public void anObjectsIdIsANumber() throws Exception {
        String id = value(eval("run() { HttpUntypedParams.hupSeed(); RETURN (GROUP MAX HttpUntypedParams.HupOrder o IF HttpUntypedParams.hupNumber(o) = 'hup42'); }", "[]"));
        String number = "run(HttpUntypedParams.HupOrder o) { RETURN HttpUntypedParams.hupNumber(o); }";
        Assert.assertEquals("hup42", value(eval(number, "[" + id + "]")));
        Assert.assertEquals("hup42", value(eval(number, "[\"" + id + "\"]"))); // a string still is taken
    }

    // Claude Code puts a tool's answer over 50 000 characters in a file, and gives the model its first 2 KB: the guidance's
    // first answer is longer, as a source read in one call may be. Each tool says it may answer more
    @Test
    public void aToolsAnswerIsLetWholeIntoTheConversation() throws Exception {
        JSONArray tools = tools();
        Assert.assertTrue(tools.length() > 0);
        for (int i = 0; i < tools.length(); i++)
            Assert.assertEquals(tools.getJSONObject(i).getString("name"), 100_000, tools.getJSONObject(i).getJSONObject("_meta").getInt("anthropic/maxResultSizeChars"));
    }

    private static final String EVAL_JSON = "run(JSON j) { RETURN STRING(j); }";
    private static final String EVAL_FILE = "run(FILE f) { RETURN f; }";

    @Test
    public void anArrayAndAnObjectAreJsonData() throws Exception {
        String array = value(eval(EVAL_JSON, "[[1, \"two\"]]"));
        Assert.assertEquals(array, "[1,\"two\"]", new JSONArray(array).toString());
        // an object is JSON data as an array is: it was refused as a file that has no content, so JSON data that is
        // an object had to be written as a string
        String object = value(eval(EVAL_JSON, "[{\"a\": 1, \"b\": {\"fileName\": \"no file\"}}]"));
        Assert.assertEquals(object, "1 no file", new JSONObject(object).getInt("a") + " " + new JSONObject(object).getJSONObject("b").getString("fileName"));
        Assert.assertEquals("{\"a\":1}", value(eval("run(STRING s) { RETURN s; }", "[{\"a\": 1}]"))); // the text of it for a string, as of an array
        Assert.assertEquals("{}", value(eval(EVAL_JSON, "[{}]")));
        String nested = value(eval(EVAL_JSON, "[{\"file\": {\"text\": \"x\"}}]")); // what is inside it decides nothing
        Assert.assertEquals(nested, "x", new JSONObject(nested).getJSONObject("file").getString("text"));
        // for a file parameter it is, as a string given for one is, the file of that text
        JSONObject file = result(eval(EVAL_FILE, "[{\"a\": 1}]"));
        Assert.assertEquals(file.toString(), "{\"a\":1} file", file.getString("text") + " " + file.getString("extension"));
        String string = value(eval(EVAL_JSON, "[\"{\\\"a\\\": 1}\"]")); // a string still is taken
        Assert.assertEquals(string, 1, new JSONObject(string).getInt("a"));

        // ... unless it describes a file - it has the file's content, or says it is a file: whatever its parameter is,
        // that is the file, so for a JSON parameter the text of the file is the JSON
        String text = value(eval(EVAL_JSON, "[{\"text\": \"{\\\"a\\\": 1}\"}]"));
        Assert.assertEquals(text, 1, new JSONObject(text).getInt("a"));
        JSONObject noContent = eval(EVAL_JSON, "[{\"type\": \"file\", \"fileName\": \"a.json\"}]");
        Assert.assertTrue(noContent.toString(), noContent.getBoolean("isError") && noContent.toString().contains("needs either `base64` or `text`"));
    }

    @Test
    public void anObjectIsAFile() throws Exception {
        JSONObject file = result(eval(EVAL_FILE, "[{\"text\": \"hello\", \"fileName\": \"h.txt\"}]"));
        Assert.assertEquals(file.toString(), "hello", file.getString("text"));
        Assert.assertEquals(file.toString(), "txt", file.getString("extension"));
        Assert.assertEquals(file.toString(), "text/plain", file.getString("mimeType")); // though the catalog of types has no txt

        // a string is the file's text, not its bytes in base64
        JSONObject csv = result(eval("run(CSVFILE f) { RETURN f; }", "[\"a;b\"]"));
        Assert.assertEquals(csv.toString(), "a;b", csv.getString("text"));
        Assert.assertEquals(csv.toString(), "csv", csv.getString("extension"));

        // the file is among the files of the request, as a number is among its params - the string of it
        JSONObject requestFile = result(eval("run() { RETURN fileParams('', 0); }", "[{\"text\": \"hello\", \"fileName\": \"h.txt\"}]"));
        Assert.assertEquals(requestFile.toString(), "hello", requestFile.getString("text"));
        Assert.assertEquals("21", value(eval("run() { RETURN params('', 0); }", "[21]")));
    }

    @Test
    public void anIntervalIsAParameterByItsBounds() throws Exception {
        String script = "run(INTERVAL[DATE] p) { RETURN p; }";
        for (String separator : new String[] {" - ", "/"}) // the platform's and ISO 8601's
            Assert.assertEquals("2026-11-01 - 2026-11-15", value(eval(script, "[\"2026-11-01" + separator + "2026-11-15\"]")));
        for (String wrong : new String[] {"1782907200000.1796040000000", "2026/11/01", "2026-11-01", "/2026-11-15", "2026-11-01 - 2026-11-15 - 2026-11-30"}) {
            String refusal = error(eval(script, "[\"" + wrong + "\"]"));
            Assert.assertTrue(refusal, refusal.contains("'" + wrong + "' is no interval: it is given by its bounds, '<from> - <to>'"));
        }
        // ... of times, the one a script makes of them: both have them on the same day
        Assert.assertEquals("same", value(eval("run(INTERVAL[TIME] p) { RETURN 'same' IF p = interval(09:00, 18:00); }", "[\"09:00 - 18:00\"]")));
    }

    // the content of a file is named in a result as in a parameter - text, base64 -, so a file that came out of a call
    // is given to the next one as it came
    @Test
    public void aFileOfAResultIsAParameterAsItIs() throws Exception {
        String named = "run(NAMEDFILE f) { RETURN f; }";
        JSONObject text = result(eval(named, "[{\"text\": \"hello\", \"fileName\": \"report.v1.txt\"}]"));
        Assert.assertEquals(text.toString(), new HashSet<>(Arrays.asList("type", "fileName", "extension", "mimeType", "size", "text")), text.keySet());
        Assert.assertEquals(text.toString(), "report.v1.txt txt", text.getString("fileName") + " " + text.getString("extension")); // the name's own dot stays
        JSONObject twice = result(eval(named, "[{\"text\": \"x\", \"fileName\": \"report.txt.txt\"}]")); // ... and its own extension
        Assert.assertEquals(twice.toString(), "report.txt.txt", twice.getString("fileName"));
        Assert.assertTrue(twice.toString(), twice.similar(result(eval(named, "[" + twice + "]"))));
        Assert.assertTrue(text.toString(), text.similar(result(eval(named, "[" + text + "]"))));

        String bytes = "AAEC/w=="; // 0, 1, 2, 255 - no text
        JSONObject binary = result(eval(named, "[{\"base64\": \"" + bytes + "\", \"fileName\": \"b.bin\"}]"));
        Assert.assertEquals(binary.toString(), bytes, binary.getString("base64"));
        Assert.assertTrue(binary.toString(), binary.similar(result(eval(named, "[" + binary + "]"))));

        JSONObject kind = eval(EVAL_FILE, "[{\"type\": \"image\", \"text\": \"x\"}]");
        Assert.assertTrue(kind.toString(), kind.getBoolean("isError") && kind.toString().contains("type must be `file`"));
        // a file with a link in place of its content is no file to give
        JSONObject link = eval(EVAL_FILE, "[{\"type\": \"file\", \"extension\": \"pdf\", \"url\": \"/file/temp/mcp/x.pdf\"}]");
        Assert.assertTrue(link.toString(), link.getBoolean("isError") && link.toString().contains("unknown field `url`"));
    }

    // a file in JSON is the string of its bytes in base64, and the object a tool takes a file as too: an import reads both
    @Test
    public void aJsonImportReadsAFileGivenAsAnObject() throws Exception {
        String script = "run(JSONFILE j) { LOCAL f = NAMEDFILE (); IMPORT JSON FROM j TO() f; RETURN f(); }";
        JSONObject object = result(eval(script, "[" + JSONObject.quote("{\"f\": {\"text\": \"hello\", \"fileName\": \"h.txt\"}}") + "]"));
        Assert.assertEquals(object.toString(), "h.txt txt hello", object.getString("fileName") + " " + object.getString("extension") + " " + object.getString("text"));
        JSONObject base64 = result(eval(script, "[" + JSONObject.quote("{\"f\": \"aGVsbG8=\"}") + "]"));
        Assert.assertEquals(base64.toString(), 5, base64.getInt("size"));

        JSONObject unknown = eval(script, "[" + JSONObject.quote("{\"f\": {\"content\": \"hello\"}}") + "]");
        Assert.assertTrue(unknown.toString(), unknown.getBoolean("isError") && unknown.toString().contains("unknown field `content`"));
    }

    @Test
    public void theEvalToolsSchemaListsTheJsonValuesItTakes() throws Exception {
        JSONArray kinds = tool("lsfusion_eval").getJSONObject("inputSchema").getJSONObject("properties").getJSONObject("params")
                .getJSONObject("items").getJSONArray("oneOf");
        Set<String> types = new HashSet<>();
        for (int i = 0; i < kinds.length(); i++)
            types.add(kinds.getJSONObject(i).getString("type"));
        Assert.assertEquals(kinds.toString(), new HashSet<>(Arrays.asList("string", "number", "boolean", "array", "null", "object")), types);
        // an object is a file or JSON data, never both: the object that is JSON data is one that describes no file
        JSONObject data = kinds.getJSONObject(kinds.length() - 1);
        Assert.assertEquals(data.toString(), "[{\"required\":[\"text\"]},{\"required\":[\"base64\"]}]",
                new JSONArray().put(data.getJSONObject("not").getJSONArray("anyOf").get(0)).put(data.getJSONObject("not").getJSONArray("anyOf").get(1)).toString());
        Assert.assertEquals(data.toString(), "file", data.getJSONObject("not").getJSONArray("anyOf").getJSONObject(2).getJSONObject("properties").getJSONObject("type").getString("const"));
        Assert.assertTrue(kinds.toString(), kinds.getJSONObject(kinds.length() - 2).getJSONObject("properties").has("base64"));
    }

    // what the page's `note` names was said only in the output schema, which reaches no model - Claude Code sends a
    // tool's name, description and input schema: `params` of both tools say it
    @Test
    public void theParamsOfEvalAndExecSayWhatAParameterPastThemGets() throws Exception {
        for (String name : Arrays.asList("lsfusion_eval", "lsfusion_exec")) {
            String params = tool(name).getJSONObject("inputSchema").getJSONObject("properties").getJSONObject("params").getString("description");
            Assert.assertTrue(params, params.endsWith("A parameter past `params` is NULL; the page's answer names it in `note`."));
        }
    }

    // The server runs the script itself. Where the user works - in the navigator, or with `form` in a form - it is run
    // by the application's page: a `form` is refused here, whatever it is - the call is not run elsewhere -, and so is
    // the `context` the tool had; each after what is wrong with the call itself, which the page sends here to be told
    @Test
    public void theEvalToolRunsItsScriptOnTheServer() throws Exception {
        Assert.assertEquals("yes 22", value(eval(EVAL_NUMBER, "[21, true]", null)));
        Assert.assertEquals("yes 22", value(eval(EVAL_NUMBER, "[21, true]", "\"form\":null")));
        String change = "run(STRING[100] note) { UiWebMCP.uiWebMCPNote() <- note; APPLY; }", read = "run() { RETURN UiWebMCP.uiWebMCPNote(); }";
        eval(change, "[\"as it was\"]", null);
        for (String[] where : new String[][] {
                {"\"form\":{\"name\":\"A.b\"}", "`form` is a form of the application's page"},
                {"\"form\":{}", "`form` is a form of the application's page"},
                {"\"form\":\"A.b\"", "`form` is a form of the application's page"},
                {"\"context\":\"navigator\"", "`context` is no parameter of the tool"},
                {"\"context\":\"logics\"", "`context` is no parameter of the tool"}}) {
            JSONObject refused = eval(change, "[\"changed by a call that was refused\"]", where[0]);
            Assert.assertTrue(refused.toString(), refused.getBoolean("isError") && refused.toString().contains(where[1]));
            JSONObject noCall = eval(EVAL_NUMBER, "\"none\"", where[0]);
            Assert.assertTrue(noCall.toString(), noCall.getBoolean("isError") && noCall.toString().contains("`params` must be an array"));
        }
        Assert.assertEquals("as it was", value(eval(read, "[]", null))); // a call that is refused is not run
        JSONObject properties = tool("lsfusion_eval").getJSONObject("inputSchema").getJSONObject("properties");
        Assert.assertEquals(new HashSet<>(Arrays.asList("script", "params", "form")), properties.keySet());
        Assert.assertEquals(new HashSet<>(Arrays.asList("name", "label", "window")), properties.getJSONObject("form").getJSONObject("properties").keySet());
        Assert.assertFalse(properties.getJSONObject("form").has("minProperties")); // `{}` is the form the user is in
    }

    // The exec tool is the eval tool for an action that is in the logic: named, the action is run with the params and
    // answers as a script's does - on the server, as the script
    @Test
    public void theExecToolRunsAnActionOfTheLogicByItsName() throws Exception {
        Assert.assertEquals("42", value(exec("UiWebMCP.uiWebMCPDouble", "[21]", null)));
        Assert.assertEquals("42", value(exec("UiWebMCP.uiWebMCPDouble", "[\"21\"]", null)));
        for (String[] refused : new String[][] {
                {"UiWebMCP.uiWebMCPNoSuchAction", "[]", null, "uiWebMCPNoSuchAction"},
                {"", "[]", null, "'action' is required"},
                {"UiWebMCP.uiWebMCPDouble", "\"none\"", "\"form\":{}", "`params` must be an array"},
                {"UiWebMCP.uiWebMCPDouble", "[21]", "\"context\":\"navigator\"", "`context` is no parameter of the tool"},
                {"UiWebMCP.uiWebMCPDouble", "[21]", "\"form\":{\"name\":\"A.b\"}", "`form` is a form of the application's page"}}) {
            JSONObject answer = exec(refused[0], refused[1], refused[2]);
            Assert.assertTrue(answer.toString(), answer.getBoolean("isError") && answer.toString().contains(refused[3]));
        }
        // its descriptor is the eval tool's, with the action's name in place of the script
        JSONObject input = tool("lsfusion_exec").getJSONObject("inputSchema");
        Assert.assertEquals(new HashSet<>(Arrays.asList("action", "params", "form")), input.getJSONObject("properties").keySet());
        Assert.assertEquals("[\"action\"]", input.getJSONArray("required").toString());
        Assert.assertEquals(tool("lsfusion_eval").getJSONObject("outputSchema").toString(), tool("lsfusion_exec").getJSONObject("outputSchema").toString());
    }

    // the default glob was compiled to a regex that took seconds to fail on each of the classpath's ~80k paths, so a
    // search with the default arguments spent its whole default time limit choosing the files, and answered no hits
    // and timedOut - which an agent reads as "not found"
    @Test
    public void theFilesSearchToolFindsALineWithItsDefaults() throws Exception {
        JSONObject search = files("lsfusion_files_search", new JSONObject().put("regex", "^MODULE HttpUntypedParams;"));
        Assert.assertFalse(search.toString(), search.getBoolean("timedOut"));
        JSONArray hits = search.getJSONArray("hits");
        Assert.assertEquals(search.toString(), 1, hits.length());
        Assert.assertEquals("/integration/HttpUntypedParams.lsf", hits.getJSONObject(0).getString("path"));
    }

    @Test
    public void aDoubleStarSlashInAGlobIsWholeDirectories() throws Exception {
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("**/integration/**/HttpUntypedParams.lsf"));
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("/**/HttpUntypedParams.lsf"));
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("**/**/integration/***/HttpUntypedParams.lsf"));
        // ** ended inside a name: this matched /integration/HttpUntypedParams.lsf
        Assert.assertEquals("[]", list("**/integration/**/Params.lsf"));
    }

    // a branch of a brace was taken for its letters, so one with a star matched no file - and the answer said none is there
    @Test
    public void aBranchOfAGlobsBraceHasWildcards() throws Exception {
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("{**/integration/**/HttpUntyped*.lsf,**/no-such-folder/*.lsf}"));
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("/integration/{*Untyped{Params,NoSuch},**/NoSuch*}.{lsf,md}"));
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("**/{HttpUntypedParams,NoSuch}.{ls?,md}"));
        // ... whole directories next to a brace are as many as without it, none included
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("/integration/{,archive/}**/HttpUntypedParams.lsf"));
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("/{integration/**,no-such-folder}/HttpUntypedParams.lsf"));
        // ... a comma after a backslash or in a class of characters is no end of a branch, and a brace with no pair is itself
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("**/{NoSuch\\,*,Http\\UntypedP*}.lsf"));
        Assert.assertEquals("[\"/integration/HttpUntypedParams.lsf\"]", list("**/{NoSuch*,HttpUntyped[P,]arams}.lsf"));
        Assert.assertEquals("[]", list("**/{HttpUntypedParams*.lsf"));
        Assert.assertEquals("[]", list("**/{missing{X*,HttpUntypedParams}.lsf"));
        String over = error(tool("lsfusion_files_list", new JSONObject().put("pathPattern", String.join("", Collections.nCopies(5000, "{")))));
        Assert.assertTrue(over, over.endsWith("Invalid glob: it has 5000 characters, more than 4096"));
        JSONObject many = tool("lsfusion_files_list", new JSONObject().put("pathPattern", "{*,?}{*,?}{*,?}{*,?}{*,?}{*,?}{*,?}{*,?}{*,?}{*,?}"));
        Assert.assertTrue(many.toString(), many.getBoolean("isError") && many.toString().contains("its braces make more than 1000 patterns"));
        Assert.assertEquals("[]", list("/" + String.join("", Collections.nCopies(9, "{a?,b?}")))); // 512 patterns
    }

    // what the file tools refuse of a call - no such file, a wrong regex - was an internal server error with the name of
    // the exception's class
    @Test
    public void whatTheFileToolsRefuseIsSaidOfTheCall() throws Exception {
        Assert.assertEquals("lsfusion_files_read error: Resource not found: /HttpUntypedParams.lsf. `path` is a full one: the list of files finds it"
                + " by the name, `pathPattern` `**/HttpUntypedParams.lsf`", error(tool("lsfusion_files_read", new JSONObject().put("path", "/HttpUntypedParams.lsf"))));
        // ... a name with characters of a glob as the glob has them
        String odd = error(tool("lsfusion_files_read", new JSONObject().put("path", "/Report[1].lsf")));
        Assert.assertTrue(odd, odd.endsWith("`**/Report\\[1].lsf`"));
        String regex = error(tool("lsfusion_files_search", new JSONObject().put("regex", "(")));
        Assert.assertTrue(regex, regex.startsWith("lsfusion_files_search error: Invalid regex '(': "));
    }

    private static String error(JSONObject result) {
        Assert.assertTrue(result.toString(), result.getBoolean("isError"));
        return result.getJSONArray("content").getJSONObject(0).getString("text");
    }

    private static String list(String pathPattern) throws Exception {
        JSONObject list = files("lsfusion_files_list", new JSONObject().put("pathPattern", pathPattern));
        Assert.assertFalse(list.toString(), list.getBoolean("timedOut"));
        return list.getJSONArray("files").toString();
    }

    private static JSONObject files(String tool, JSONObject arguments) throws Exception {
        JSONObject result = tool(tool, arguments);
        Assert.assertFalse(result.toString(), result.optBoolean("isError"));
        return result.getJSONObject("structuredContent");
    }

    private static JSONObject tool(String tool, JSONObject arguments) throws Exception {
        return answer(send(new JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", "tools/call")
                .put("params", new JSONObject().put("name", tool).put("arguments", arguments)).toString()));
    }

    // lsfusion_find_elements finds the elements the modules of the logics declare, here those of
    // integration/McpFindElements.lsf, whose names all have `mfe`, and of the module it requires

    private static final String MFE = "McpFindElements";

    // an element is found by a part of its name, in any case, and the answer says what it is: its canonical name - a
    // property's with its signature -, where its statement is, the module first, and the statement. What the platform
    // makes for the property in the System module - the actions of its policy, named after it - is not found
    @Test
    public void anElementIsFoundByItsName() throws Exception {
        JSONObject found = find(new JSONObject().put("names", new JSONArray().put("MFENUMB")));
        Assert.assertTrue(found.toString(), found.getInt("total") == 1 && found.getJSONArray("items").length() == 1 && !found.has("truncated"));
        JSONObject property = found.getJSONArray("items").getJSONObject(0);
        Assert.assertTrue(property.toString(), new JSONObject()
                .put("type", "property")
                .put("name", "McpFindElements.mfeNumber[McpFindElements.MfeOrder]")
                .put("caption", "Number")
                .put("location", "McpFindElements(15:1)")
                .put("code", "mfeNumber 'Number' = DATA STRING[20] (MfeOrder) IN mfeGroup;").similar(property));

        // the file of an element is that of its module, the one lsfusion_files_read reads: the statement is in it
        JSONObject module = item(find(new JSONObject().put("names", new JSONArray().put(MFE)).put("elementTypes", new JSONArray().put("module"))), "module", MFE);
        JSONObject file = files("lsfusion_files_read", new JSONObject().put("path", module.getString("path")));
        Assert.assertTrue(file.toString(), file.getString("content").contains(property.getString("code")));
    }

    // the elements of each type: in the answer by type, then by name
    @Test
    public void theElementsOfAModuleAreFoundByType() throws Exception {
        JSONObject module = new JSONObject().put("modules", new JSONArray().put(MFE)).put("requiredModules", false);
        Assert.assertEquals(String.join("\n",
                "module McpFindElements",
                "class McpFindElements.MfeLine",
                "class McpFindElements.MfeOrder",
                "property McpFindElements.mfeDescription[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeGenerated[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeNumber[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeOrder[McpFindElements.MfeLine]",
                "property McpFindElements.mfeQuantity[McpFindElements.MfeLine]",
                "property McpFindElements.mfeTotal[McpFindElements.MfeOrder]",
                "action McpFindElements.mfePost[McpFindElements.MfeOrder]",
                "action McpFindElements.mfePrint[McpFindElementsBase.MfeDocument]",
                "form McpFindElements.mfeOrders",
                "navigatorElement McpFindElements.mfeFolder",
                "navigatorElement McpFindElements.mfeOrders",
                "window McpFindElements.mfeWindow",
                "group McpFindElements.mfeGroup",
                "table McpFindElements.mfeOrder",
                "metacode McpFindElements.mfeDefine",
                "event McpFindElements(51:1)",
                "calculatedEvent McpFindElements(52:1)",
                "constraint McpFindElements(53:1)",
                "constraint McpFindElements(54:1)",
                "index McpFindElements(55:1)",
                "navigator McpFindElements(36:1)"), names(find(module)));

        Assert.assertEquals("action McpFindElements.mfePost[McpFindElements.MfeOrder]\naction McpFindElements.mfePrint[McpFindElementsBase.MfeDocument]\ntable McpFindElements.mfeOrder",
                names(find(module.put("elementTypes", new JSONArray().put("table").put("action")))));
    }

    // what each type's element has of its own, and where its statement is
    @Test
    public void anElementHasWhatItsTypeHas() throws Exception {
        JSONObject found = find(new JSONObject().put("names", new JSONArray().put("mfe").put(MFE)).put("modules", new JSONArray().put(MFE)));
        Assert.assertEquals("McpFindElements", item(found, "module", MFE).getString("namespace"));
        Assert.assertEquals("/integration/McpFindElements.lsf", item(found, "module", MFE).getString("path"));
        // a module's statement is its header
        Assert.assertEquals("McpFindElements(1:1)", item(found, "module", MFE).getString("location"));
        Assert.assertEquals("MODULE McpFindElements;\n\nREQUIRE McpFindElementsBase;", item(found, "module", MFE).getString("code"));

        JSONObject order = item(found, "class", "McpFindElements.MfeOrder");
        Assert.assertEquals("[\"McpFindElementsBase.MfeDocument\"]", order.getJSONArray("parents").toString());
        // a class that names no parent has none: the class of every object is no word of its code
        Assert.assertFalse(item(found, "class", "McpFindElements.MfeLine").has("parents"));
        Assert.assertFalse(order.toString(), order.has("abstract"));
        Assert.assertEquals("McpFindElements(8:1)", order.getString("location"));
        Assert.assertEquals("CLASS MfeOrder 'Order' : MfeDocument;", order.getString("code"));
        // the module and its file are the module's to say: an element's location starts with the module
        Assert.assertFalse(order.toString(), order.has("module") || order.has("path"));
        // of a module the given one requires
        JSONObject document = item(found, "class", "McpFindElementsBase.MfeDocument");
        Assert.assertTrue(document.toString(), document.getBoolean("abstract"));
        Assert.assertEquals("McpFindElementsBase(5:1)", document.getString("location"));

        JSONObject post = item(found, "action", "McpFindElements.mfePost[McpFindElements.MfeOrder]");
        Assert.assertEquals("McpFindElements(26:1)", post.getString("location"));
        Assert.assertEquals("mfePost 'Post' (MfeOrder o) {\n    mfeNumber(o) <- 'posted';\n}", post.getString("code"));

        JSONObject form = item(found, "form", "McpFindElements.mfeOrders");
        Assert.assertEquals("McpFindElements(31:1)", form.getString("location"));
        Assert.assertEquals("FORM mfeOrders 'Orders'\n    OBJECTS o = MfeOrder\n    PROPERTIES(o) mfeNumber, mfePost\n;", form.getString("code"));

        // every element a statement declares has where that statement starts and its text: a navigator element its NEW
        JSONObject group = item(found, "group", "McpFindElements.mfeGroup");
        Assert.assertEquals("McpFindElements(11:1)", group.getString("location"));
        Assert.assertEquals("GROUP mfeGroup 'Group';", group.getString("code"));
        JSONObject table = item(found, "table", "McpFindElements.mfeOrder");
        Assert.assertEquals("McpFindElements(13:1)", table.getString("location"));
        Assert.assertEquals("TABLE mfeOrder (MfeOrder);", table.getString("code"));
        JSONObject window = item(found, "window", "McpFindElements.mfeWindow");
        Assert.assertEquals("McpFindElements(48:1)", window.getString("location"));
        Assert.assertEquals("WINDOW mfeWindow 'Window' VERTICAL POSITION(20, 18, 80, 1) HIDETITLE;", window.getString("code"));
        JSONObject folder = item(found, "navigatorElement", "McpFindElements.mfeFolder");
        Assert.assertEquals("McpFindElements(37:5)", folder.getString("location"));
        Assert.assertEquals("NEW FOLDER mfeFolder 'Find elements' WINDOW toolbar", folder.getString("code"));

        JSONObject metaCode = item(found, "metacode", "McpFindElements.mfeDefine");
        Assert.assertEquals("McpFindElements(43:1)", metaCode.getString("location"));
        Assert.assertEquals("[\"name\"]", metaCode.getJSONArray("params").toString());
        Assert.assertEquals("META mfeDefine(name)\n    mfe###name = DATA INTEGER (MfeOrder);\nEND", metaCode.getString("code"));
        // ... found by the word it starts with, as the other statements are by theirs
        Assert.assertEquals("metacode McpFindElements.mfeDefine", names(find(new JSONObject().put("contains", new JSONArray().put("^META mfe")).put("modules", new JSONArray().put(MFE)).put("requiredModules", false))));

        // what a metacode generates: the arrow says its line is no line of the file
        JSONObject generated = item(found, "property", "McpFindElements.mfeGenerated[McpFindElements.MfeOrder]");
        Assert.assertEquals("mfeGenerated = DATA INTEGER (MfeOrder);", generated.getString("code"));
        Assert.assertTrue(generated.toString(), generated.getString("location").matches("McpFindElements\\(\\d+:\\d+↕\\)"));
    }

    // `modules` narrows the search to what the modules declare, and, unless told not to, what the modules they require
    // declare
    @Test
    public void theModulesRequiredByTheGivenOnesAreSearchedToo() throws Exception {
        JSONObject title = new JSONObject().put("names", new JSONArray().put("mfeTitle")).put("modules", new JSONArray().put(MFE));
        Assert.assertEquals("property McpFindElementsBase.mfeTitle[McpFindElementsBase.MfeDocument]", names(find(title)));
        Assert.assertEquals("", names(find(title.put("requiredModules", false))));
        // not the other way: the module that is required does not see the one requiring it
        Assert.assertEquals("", names(find(new JSONObject().put("names", new JSONArray().put("mfeNumber")).put("modules", new JSONArray().put("McpFindElementsBase")))));
    }

    // a name with its namespace is a canonical name, whole - a property's with its signature or without -; anything that
    // is no word nor such a name is a regex, found in the element's own name
    @Test
    public void aNameIsAWordACanonicalNameOrARegex() throws Exception {
        // the word finds the class MfeOrder, whose name it is too, and the form mfeOrders, whose name has it
        Assert.assertEquals("class McpFindElements.MfeOrder\nproperty McpFindElements.mfeOrder[McpFindElements.MfeLine]\ntable McpFindElements.mfeOrder\nform McpFindElements.mfeOrders\nnavigatorElement McpFindElements.mfeOrders",
                names(find(new JSONObject().put("names", new JSONArray().put("mfeOrder")))));
        Assert.assertEquals("property McpFindElements.mfeOrder[McpFindElements.MfeLine]\ntable McpFindElements.mfeOrder",
                names(find(new JSONObject().put("names", new JSONArray().put("McpFindElements.mfeOrder")))));
        Assert.assertEquals("property McpFindElements.mfeOrder[McpFindElements.MfeLine]",
                names(find(new JSONObject().put("names", new JSONArray().put("McpFindElements.mfeOrder[McpFindElements.MfeLine]")))));
        // a regex with a dot and a bracket is no canonical name: a signature is the names of classes
        Assert.assertEquals("property McpFindElements.mfeNumber[McpFindElements.MfeOrder]", names(find(new JSONObject().put("names", new JSONArray().put("mfe.umbe[a-z]")))));
        Assert.assertEquals("property McpFindElements.mfeNumber[McpFindElements.MfeOrder]", names(find(new JSONObject().put("names", new JSONArray().put("mfeN.m[bc]er")))));
        // any of the names; the group's is given whole, a regex is not
        Assert.assertEquals("group McpFindElements.mfeGroup\naction McpFindElements.mfePost[McpFindElements.MfeOrder]\naction McpFindElements.mfePrint[McpFindElementsBase.MfeDocument]",
                names(find(new JSONObject().put("names", new JSONArray().put("^mfeP(ost|rint)$").put("McpFindElements.mfeGroup")))));
    }

    // what the call names goes first, as an answer that does not hold every element found is cut to the first of them : what
    // the given modules declare and what has its name given whole, then what these modules extend, then the rest; in each - by
    // type, then by name
    @Test
    public void whatTheCallNamesGoesFirst() throws Exception {
        JSONArray types = new JSONArray().put("class").put("property").put("form");
        // McpFindElementsScope declares one property, extends a class and a form of McpFindElementsExtend, which it requires,
        // and has nothing to do with the rest of it; `mfxTotal` and `StaticObject` are whole names, the others are parts
        JSONObject scope = new JSONObject().put("names", new JSONArray().put("mfs").put("mfx").put("mfxTotal").put("CustomObject").put("StaticObject")).put("modules", new JSONArray().put("McpFindElementsScope")).put("elementTypes", types);
        Assert.assertEquals(String.join("\n",
                "class System.StaticObject",
                "property McpFindElementsExtend.mfxTotal[McpFindElementsExtend.MfxOrder]",
                "property McpFindElementsScope.mfsExtra[McpFindElementsExtend.MfxOrder]",
                "property System.staticObject[STRING]",
                "class McpFindElementsExtend.MfxState",
                "form McpFindElementsExtend.mfxOrders",
                "class McpFindElementsExtend.MfxOrder",
                "class System.CustomObjectClass",
                "property McpFindElementsExtend.mfxNumber[McpFindElementsExtend.MfxOrder]"), names(find(scope)));

        // of the places several filters give an element, the first : both hold for MfxState, and only the second one gives a
        // module, which extends it
        Assert.assertEquals(String.join("\n",
                "property McpFindElementsExtend.mfxTotal[McpFindElementsExtend.MfxOrder]",
                "property McpFindElementsScope.mfsExtra[McpFindElementsExtend.MfxOrder]",
                "class McpFindElementsExtend.MfxState",
                "form McpFindElementsExtend.mfxOrders",
                "class McpFindElementsExtend.MfxOrder",
                "property McpFindElementsExtend.mfxNumber[McpFindElementsExtend.MfxOrder]"), names(find(new JSONObject().put("names", new JSONArray().put("mfx").put("McpFindElementsExtend.mfxTotal")).put("elementTypes", types)
                .put("moreFilters", new JSONArray().put(new JSONObject().put("modules", new JSONArray().put("McpFindElementsScope")).put("requiredModules", false).put("elementTypes", types))))));
    }

    // the nearest to what `relatedElements` and `classes` give goes before the type and the name
    @Test
    public void theNearestGoesFirst() throws Exception {
        // the last action calls the one between them, and that one calls the first
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearA[]",
                "action McpFindElementsUses.mfuNearC[]",
                "form McpFindElementsUses.mfuNearForm",
                "action McpFindElementsUses.mfuNearB[]"), related("action:McpFindElementsUses.mfuNearA", "used"));
        // the way back; what the action between them reads is no nearer than what it calls : the last one does not read it
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearB[]",
                "action McpFindElementsUses.mfuNearC[]",
                "property McpFindElementsUses.mfuNearRead[]",
                "action McpFindElementsUses.mfuNearA[]"), related("action:McpFindElementsUses.mfuNearB", "uses", "property", "action"));

        // what an action writes the value of another one to (TO), it changes itself, whatever that one changes too, the action
        // calls itself, or the property is computed
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearTo[]",
                "property McpFindElementsUses.mfuNearResult[]",
                "action McpFindElementsUses.mfuNearValue[]"), related("action:McpFindElementsUses.mfuNearTo", "uses", "property", "action"));
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearToFirst[]",
                "property McpFindElementsUses.mfuNearFirst[]",
                "action McpFindElementsUses.mfuNearValue[]",
                "property McpFindElementsUses.mfuNearOther[]",
                "property McpFindElementsUses.mfuNearResult[]"), related("action:McpFindElementsUses.mfuNearToFirst", "uses", "property", "action"));
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearAgain[INTEGER]",
                "property McpFindElementsUses.mfuNearOther[]",
                "action McpFindElementsUses.mfuNearAgainValue[INTEGER]"), related("action:McpFindElementsUses.mfuNearAgain", "uses", "property", "action"));
        // ... and so the computed property it assigns
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearSetFirst[]",
                "property McpFindElementsUses.mfuNearFirst[]",
                "property McpFindElementsUses.mfuNearRead[]",
                "property McpFindElementsUses.mfuNearOther[]",
                "property McpFindElementsUses.mfuNearResult[]"), related("action:McpFindElementsUses.mfuNearSetFirst", "uses", "property", "action"));

        // the form it prints or imports to, and through the form what it shows and sorts by
        for (String action : new String[]{"mfuNearPrint[]", "mfuNearImport[FILE]"})
            Assert.assertEquals(String.join("\n",
                    "action McpFindElementsUses." + action,
                    "form McpFindElementsUses.mfuNearSheet",
                    "property McpFindElementsUses.mfuNearCell[INTEGER]",
                    "property McpFindElementsUses.mfuNearRow[INTEGER]"), related("action:McpFindElementsUses." + action, "uses", "property", "action", "form"));

        // of the places several filters give an element, the first, with the steps of the same filter
        JSONObject actions = new JSONObject().put("modules", new JSONArray().put("McpFindElementsUses")).put("elementTypes", new JSONArray().put("action"));
        Assert.assertEquals(String.join("\n",
                "action McpFindElementsUses.mfuNearB[]",
                "action McpFindElementsUses.mfuNearC[]",
                "action McpFindElementsUses.mfuNearA[]"), names(find(actions.put("relatedElements", new JSONArray().put("action:mfuNearB")).put("relatedDirection", "uses")
                .put("moreFilters", new JSONArray().put(new JSONObject().put("names", new JSONArray().put("^mfuNearA$")))))));

        // the class itself, what takes it, then what takes the class it inherits
        Assert.assertEquals(String.join("\n",
                "class McpFindElementsUses.MfuNearChild",
                "property McpFindElementsUses.mfuNearOwn[McpFindElementsUses.MfuNearChild]",
                "form McpFindElementsUses.mfuNearChildren",
                "class McpFindElementsUses.MfuNearParent",
                "property McpFindElementsUses.mfuNearInherited[McpFindElementsUses.MfuNearParent]"), names(find(new JSONObject()
                .put("classes", new JSONArray().put("McpFindElementsUses.MfuNearChild")).put("names", new JSONArray().put("mfuNear")))));
    }

    // the statements that declare no element by a name - an event, a calculated event, a constraint, an index - are found
    // by their type, module and code, each with its text; no name is theirs
    @Test
    public void theStatementsOfNoNameAreFound() throws Exception {
        JSONObject found = find(new JSONObject().put("contains", new JSONArray().put("mfeNumber")).put("elementTypes", new JSONArray().put("event").put("calculatedEvent").put("constraint").put("index")));
        Assert.assertEquals("event McpFindElements(51:1)\ncalculatedEvent McpFindElements(52:1)\nindex McpFindElements(55:1)", names(found));
        JSONObject event = found.getJSONArray("items").getJSONObject(0);
        Assert.assertTrue(event.toString(), new JSONObject()
                .put("type", "event")
                .put("location", "McpFindElements(51:1)")
                .put("code", "WHEN SET(mfeNumber(MfeOrder o)) DO mfePrint(o);").similar(event));
        Assert.assertEquals("mfeNumber(MfeOrder o) <- 'new' WHEN SET(o IS MfeOrder);", found.getJSONArray("items").getJSONObject(1).getString("code"));
        Assert.assertEquals("INDEX mfeNumber(MfeOrder o);", found.getJSONArray("items").getJSONObject(2).getString("code"));

        JSONObject constraints = find(new JSONObject().put("modules", new JSONArray().put(MFE)).put("requiredModules", false).put("elementTypes", new JSONArray().put("constraint")));
        Assert.assertEquals("CONSTRAINT mfeTotal(MfeOrder o) < 0 MESSAGE 'The total of an order is negative';", constraints.getJSONArray("items").getJSONObject(0).getString("code"));
        Assert.assertEquals("mfeQuantity(MfeLine l) => mfeOrder(l);", constraints.getJSONArray("items").getJSONObject(1).getString("code"));

        // a class is that of a parameter of what the statement is made of
        Assert.assertEquals("constraint McpFindElements(54:1)", names(find(new JSONObject().put("classes", new JSONArray().put("MfeLine")).put("modules", new JSONArray().put(MFE)).put("requiredModules", false)
                .put("elementTypes", new JSONArray().put("event").put("calculatedEvent").put("constraint").put("index")))));

        // a name is none of theirs
        Assert.assertEquals("", names(find(new JSONObject().put("names", new JSONArray().put("mfe")).put("elementTypes", new JSONArray().put("event").put("constraint")))));
    }

    // `relatedElements`: what the given elements use, and what uses them - through other elements too; a statement of no
    // name is given by where it is
    @Test
    public void theElementsAnElementUsesAndIsUsedByAreFound() throws Exception {
        JSONObject total = new JSONObject().put("relatedElements", new JSONArray().put("property:McpFindElements.mfeTotal")).put("names", new JSONArray().put("mfe"));
        // what the total is computed from, and the classes of them all
        Assert.assertEquals(String.join("\n",
                "property McpFindElements.mfeTotal[McpFindElements.MfeOrder]",
                "class McpFindElements.MfeOrder",
                "property McpFindElements.mfeOrder[McpFindElements.MfeLine]",
                "property McpFindElements.mfeQuantity[McpFindElements.MfeLine]",
                "class McpFindElements.MfeLine",
                "class McpFindElementsBase.MfeDocument"), names(find(total.put("relatedDirection", "uses"))));
        // what is computed from the total
        Assert.assertEquals("property McpFindElements.mfeTotal[McpFindElements.MfeOrder]\nproperty McpFindElements.mfeDescription[McpFindElements.MfeOrder]",
                names(find(total.put("relatedDirection", "used"))));

        // what uses the number: the property computed from it, the action that changes it, the form that shows it, the
        // navigator's element of that form, the statements made of it
        JSONObject module = new JSONObject().put("modules", new JSONArray().put(MFE)).put("requiredModules", false);
        Assert.assertEquals(String.join("\n",
                "property McpFindElements.mfeNumber[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeDescription[McpFindElements.MfeOrder]",
                "action McpFindElements.mfePost[McpFindElements.MfeOrder]",
                "form McpFindElements.mfeOrders",
                "event McpFindElements(51:1)",
                "calculatedEvent McpFindElements(52:1)",
                "index McpFindElements(55:1)",
                "navigatorElement McpFindElements.mfeOrders"),
                names(find(module.put("relatedElements", new JSONArray().put("property:McpFindElements.mfeNumber[McpFindElements.MfeOrder]")).put("relatedDirection", "used"))));

        // what the action uses: the property it changes and that property's group, the classes of them
        Assert.assertEquals(String.join("\n",
                "action McpFindElements.mfePost[McpFindElements.MfeOrder]",
                "class McpFindElements.MfeOrder",
                "property McpFindElements.mfeNumber[McpFindElements.MfeOrder]",
                "class McpFindElementsBase.MfeDocument",
                "group McpFindElements.mfeGroup"),
                names(find(new JSONObject().put("relatedElements", new JSONArray().put("action:McpFindElements.mfePost")).put("relatedDirection", "uses").put("names", new JSONArray().put("mfe")))));

        // both, unless told: the class's parent and its child; the properties of a constraint, given by where it is
        Assert.assertEquals("class McpFindElementsBase.MfeDocument\nclass McpFindElements.MfeOrder",
                names(find(new JSONObject().put("relatedElements", new JSONArray().put("class:McpFindElementsBase.MfeDocument")).put("elementTypes", new JSONArray().put("class")).put("names", new JSONArray().put("Mfe")))));
        Assert.assertEquals("property McpFindElements.mfeTotal[McpFindElements.MfeOrder]\nproperty McpFindElements.mfeOrder[McpFindElements.MfeLine]\nproperty McpFindElements.mfeQuantity[McpFindElements.MfeLine]",
                names(find(new JSONObject().put("relatedElements", new JSONArray().put("McpFindElements(53:1)")).put("relatedDirection", "uses").put("elementTypes", new JSONArray().put("property")))));

        // the properties the options of an element name are used by it as well: of a form's column and group of objects,
        // of an element of the navigator, of a window
        JSONObject drawn = new JSONObject().put("modules", new JSONArray().put("McpFindElementsDrawn")).put("requiredModules", false);
        JSONObject drawnBy = new JSONObject(drawn.toString()).put("elementTypes", new JSONArray().put("property")).put("relatedDirection", "uses");
        Assert.assertEquals(String.join("\n",
                "property McpFindElementsDrawn.mfdColor[McpFindElementsDrawn.MfdOrder]",
                "property McpFindElementsDrawn.mfdHeader[]",
                "property McpFindElementsDrawn.mfdNumber[McpFindElementsDrawn.MfdOrder]",
                "property McpFindElementsDrawn.mfdRank[McpFindElementsDrawn.MfdOrder]",
                "property McpFindElementsDrawn.mfdShown[McpFindElementsDrawn.MfdOrder]"),
                names(find(drawnBy.put("relatedElements", new JSONArray().put("form:McpFindElementsDrawn.mfdOrders")))));
        Assert.assertEquals("property McpFindElementsDrawn.mfdClass[]\nproperty McpFindElementsDrawn.mfdHeader[]\nproperty McpFindElementsDrawn.mfdOpen[]",
                names(find(drawnBy.put("relatedElements", new JSONArray().put("navigatorElement:McpFindElementsDrawn.mfdFolder")))));
        Assert.assertEquals("property McpFindElementsDrawn.mfdClass[]",
                names(find(drawnBy.put("relatedElements", new JSONArray().put("window:McpFindElementsDrawn.mfdWindow")))));
        JSONObject draws = drawn.put("elementTypes", new JSONArray().put("form").put("navigatorElement").put("window")).put("relatedDirection", "used");
        Assert.assertEquals("form McpFindElementsDrawn.mfdOrders\nnavigatorElement McpFindElementsDrawn.mfdFolder",
                names(find(draws.put("relatedElements", new JSONArray().put("property:McpFindElementsDrawn.mfdHeader")))));
        Assert.assertEquals("navigatorElement McpFindElementsDrawn.mfdFolder\nwindow McpFindElementsDrawn.mfdWindow",
                names(find(draws.put("relatedElements", new JSONArray().put("property:McpFindElementsDrawn.mfdClass")))));

        Assert.assertTrue(findError(new JSONObject().put("relatedElements", new JSONArray().put("property:McpFindElements.mfeNoSuch"))).contains("no element `property:McpFindElements.mfeNoSuch`"));
        Assert.assertTrue(findError(new JSONObject().put("relatedElements", new JSONArray().put("class:McpFindElements.MfeOrder")).put("relatedDirection", "up")).contains("no direction `up`"));
    }

    // `captions`: what the user reads of an element, a part of it in any case
    @Test
    public void anElementIsFoundByItsCaption() throws Exception {
        JSONObject module = new JSONObject().put("modules", new JSONArray().put(MFE)).put("requiredModules", false);
        Assert.assertEquals("navigatorElement McpFindElements.mfeFolder", names(find(module.put("captions", new JSONArray().put("find ELEM")))));
        JSONObject orders = find(module.put("captions", new JSONArray().put("orders")));
        Assert.assertEquals("form McpFindElements.mfeOrders\nnavigatorElement McpFindElements.mfeOrders", names(orders));
        Assert.assertEquals("Orders", item(orders, "form", "McpFindElements.mfeOrders").getString("caption"));
        // a module has no caption
        Assert.assertEquals("", names(find(module.put("captions", new JSONArray().put("e")).put("elementTypes", new JSONArray().put("module")))));
    }

    // `contains`: what has a text in its code - a word in any case, or else a regex; what has no code is not found
    @Test
    public void anElementIsFoundByItsCode() throws Exception {
        Assert.assertEquals("action McpFindElements.mfePost[McpFindElements.MfeOrder]\nform McpFindElements.mfeOrders",
                names(find(new JSONObject().put("contains", new JSONArray().put("MFEPOST")))));
        Assert.assertEquals("property McpFindElements.mfeTotal[McpFindElements.MfeOrder]",
                names(find(new JSONObject().put("contains", new JSONArray().put("GROUP\\s+SUM mfe")))));
        // a word is of any language
        Assert.assertEquals("property McpFindElements.mfeDescription[McpFindElements.MfeOrder]", names(find(new JSONObject().put("contains", new JSONArray().put("ЗАКАЗ")))));
        // with a name: both hold
        Assert.assertEquals("form McpFindElements.mfeOrders",
                names(find(new JSONObject().put("contains", new JSONArray().put("mfePost")).put("names", new JSONArray().put("orders")))));
        // a module's code is its header: what it requires is found in it
        Assert.assertEquals("module McpFindElements", names(find(new JSONObject().put("contains", new JSONArray().put("REQUIRE McpFindElementsBase")).put("elementTypes", new JSONArray().put("module")))));
    }

    // `classes`: what takes an object of the class - by a parameter, an object of a form, a key of a table, of the class
    // or of a class it inherits; of the classes, the class and those it inherits
    @Test
    public void theElementsThatTakeAnObjectOfAClassAreFound() throws Exception {
        Assert.assertEquals(String.join("\n",
                "class McpFindElements.MfeOrder",
                "property McpFindElements.mfeDescription[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeGenerated[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeNumber[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeTotal[McpFindElements.MfeOrder]",
                "action McpFindElements.mfePost[McpFindElements.MfeOrder]",
                "form McpFindElements.mfeOrders",
                "table McpFindElements.mfeOrder",
                "class McpFindElementsBase.MfeDocument",
                "property McpFindElementsBase.mfeTitle[McpFindElementsBase.MfeDocument]",
                "action McpFindElements.mfePrint[McpFindElementsBase.MfeDocument]"),
                names(find(new JSONObject().put("names", new JSONArray().put("mfe")).put("classes", new JSONArray().put("MfeOrder")))));
        // an object of the parent is none of its child's
        Assert.assertEquals("class McpFindElementsBase.MfeDocument\nproperty McpFindElementsBase.mfeTitle[McpFindElementsBase.MfeDocument]\naction McpFindElements.mfePrint[McpFindElementsBase.MfeDocument]",
                names(find(new JSONObject().put("names", new JSONArray().put("mfe")).put("classes", new JSONArray().put("McpFindElementsBase.MfeDocument")))));
    }

    // `moreFilters`: what the call's own filters hold for, or those of one of them
    @Test
    public void theElementsOfAnyOfTheFiltersAreFound() throws Exception {
        JSONObject tables = new JSONObject().put("elementTypes", new JSONArray().put("table")).put("modules", new JSONArray().put(MFE)).put("requiredModules", false);
        Assert.assertEquals("property McpFindElements.mfeNumber[McpFindElements.MfeOrder]\naction McpFindElements.mfePost[McpFindElements.MfeOrder]\ntable McpFindElements.mfeOrder",
                names(find(new JSONObject().put("names", new JSONArray().put("mfeNumber"))
                        .put("moreFilters", new JSONArray().put(new JSONObject().put("names", new JSONArray().put("McpFindElements.mfePost"))).put(tables)))));
        // an element two of them hold for is found once
        Assert.assertEquals("table McpFindElements.mfeOrder", names(find(new JSONObject(tables.toMap()).put("moreFilters", new JSONArray().put(tables)))));
    }

    // an answer longer than maxSymbols is cut, and says so. Every element is in it as long as it holds the least of each,
    // and each has as much of its code as there is room for: first what says less of the element than the rest of its
    // statement - here the expression of a property - is cut to its start, then the rest of the code is
    @Test
    public void anAnswerOverTheCapIsCut() throws Exception {
        JSONObject description = named("mfeDescription");
        JSONObject whole = find(description);
        String code = whole.getJSONArray("items").getJSONObject(0).getString("code");
        Assert.assertTrue(code, code.startsWith("mfeDescription 'Description' (MfeOrder o) = 'Заказ '") && code.endsWith("keeps';") && code.length() > 400);
        Assert.assertFalse(whole.toString(), whole.has("truncated"));

        // a symbol under what the whole takes: the code without the end of the expression, as much of it as there is room
        // for - a symbol more of it, which is two where it is a line's end, would not be held
        int cap = whole.toString().length() - 1;
        JSONObject started = find(description.put("maxSymbols", cap));
        String start = started.getJSONArray("items").getJSONObject(0).getString("code");
        Assert.assertTrue(start, start.endsWith("/*…*/;") && start.length() > 300 && code.startsWith(start.substring(0, start.length() - 6)));
        int room = cap - started.toString().length();
        Assert.assertTrue(started.toString(), started.getBoolean("truncated") && started.getInt("total") == 1 && room >= 0 && room <= 1);
        // two thirds of that: less of the expression
        JSONObject half = find(description.put("maxSymbols", cap * 2 / 3));
        String halfStart = half.getJSONArray("items").getJSONObject(0).getString("code");
        Assert.assertTrue(halfStart, halfStart.endsWith("/*…*/;") && halfStart.length() < start.length() && code.startsWith(halfStart.substring(0, halfStart.length() - 6)));

        // room for the element with none of the expression and no more; and a symbol under that - no item, a first line is
        // not cut
        JSONObject shortCode = assertShortCode(named("mfeDescription"), "mfeDescription 'Description' (MfeOrder o) = /*…*/;");
        JSONObject none = find(description.put("maxSymbols", shortCode.toString().length() - 1));
        Assert.assertEquals(none.toString(), 0, none.getJSONArray("items").length());
        Assert.assertTrue(none.toString(), none.getBoolean("truncated") && none.getInt("total") == 1);

        // of a first line longer than 120 symbols, as many
        JSONObject longs = named("mfuLong"), wholeLong = find(longs);
        String longCode = wholeLong.getJSONArray("items").getJSONObject(0).getString("code");
        Assert.assertTrue(longCode, longCode.indexOf('\n') < 0 && longCode.length() > 130);
        JSONObject shortLong = assertShortCode(longs, longCode.substring(0, 120) + "/*…*/");
        // ... and no fewer: a symbol under that - no item
        JSONObject noneLong = find(longs.put("maxSymbols", shortLong.toString().length() - 1));
        Assert.assertTrue(noneLong.toString(), noneLong.getJSONArray("items").length() == 0 && noneLong.getInt("total") == 1 && noneLong.getBoolean("truncated"));
        // ... a symbol fewer where the last one is a half of a character
        assertShortCode(named("McpFindElementsCode.MfcLong"), "CLASS MfcLong 'A class whose caption is so long that the first line of its statement does not go into the head of code /*…*/");

        // of many elements each is in the answer as long as it holds the least of them all, whatever the cap, and the
        // answer is never over it
        JSONObject module = new JSONObject().put("modules", new JSONArray().put(MFE)).put("requiredModules", false);
        JSONObject uncut = find(module.put("maxSymbols", 200000));
        Assert.assertEquals(uncut.toString(), 24, uncut.getJSONArray("items").length());
        int least = 0; // the cap that is the first to hold every element
        for (int symbols = 300; symbols < uncut.toString().length(); symbols += 97) {
            JSONObject cut = find(module.put("maxSymbols", symbols));
            Assert.assertTrue(symbols + " " + cut, cut.toString().length() <= symbols && cut.getInt("total") == 24 && cut.getBoolean("truncated"));
            int items = cut.getJSONArray("items").length();
            if (items == 24 && least == 0)
                least = symbols;
            Assert.assertEquals(symbols + " " + cut, least > 0, items == 24);
        }
        while (find(module.put("maxSymbols", least - 1)).getJSONArray("items").length() == 24)
            least--;
        // ... at the first such cap a code has the least there is of it, a longer cap gives it more, and the codes that are
        // short and have nothing to leave out are whole all along
        Assert.assertTrue(String.valueOf(least), least > 0 && least < 4000);
        JSONObject heads = find(module.put("maxSymbols", least));
        Assert.assertEquals("CLASS MfeLine 'Line';", item(heads, "class", "McpFindElements.MfeLine").getString("code"));
        Assert.assertEquals("mfeTotal 'Total' (MfeOrder o) = /*…*/;", item(heads, "property", "McpFindElements.mfeTotal[McpFindElements.MfeOrder]").getString("code"));
        Assert.assertTrue(heads.toString(), item(heads, "form", "McpFindElements.mfeOrders").getString("code").startsWith("FORM mfeOrders 'Orders'"));
        JSONObject deeper = find(module.put("maxSymbols", least + 800));
        Assert.assertTrue(deeper.toString(), item(deeper, "property", "McpFindElements.mfeTotal[McpFindElements.MfeOrder]").getString("code").startsWith("mfeTotal 'Total' (MfeOrder o) = GROUP SUM"));

        // the first of the elements, as many as the cap holds, where it does not hold them all
        JSONObject first = find(module.put("maxSymbols", 700));
        Assert.assertTrue(first.toString(), first.toString().length() <= 700 && first.getInt("total") == 24 && first.getBoolean("truncated"));
        Assert.assertTrue(first.toString(), first.getJSONArray("items").length() < 24 && names(first).startsWith("module McpFindElements\nclass McpFindElements.MfeLine"));
        Assert.assertEquals("CLASS MfeLine 'Line';", first.getJSONArray("items").getJSONObject(1).getString("code"));
        // ... each with no less than its first line : room for the first four, the module's header and the fourth - the
        // long description - with that line, holds the four, and a symbol under it the three - and those after the fourth
        // it has room for : one long element ended the list, and one longer than the cap left it empty
        JSONArray firstFour = new JSONArray();
        for (int i = 0; i < 4; i++)
            firstFour.put(new JSONObject(uncut.getJSONArray("items").getJSONObject(i).toString()));
        firstFour.getJSONObject(0).put("code", "MODULE McpFindElements;/*…*/");
        firstFour.getJSONObject(3).put("code", "mfeDescription 'Description' (MfeOrder o) = /*…*/;");
        JSONObject headedFour = new JSONObject().put("total", 24).put("truncated", true).put("items", firstFour);
        JSONObject heldFour = find(module.put("maxSymbols", headedFour.toString().length()));
        Assert.assertTrue(heldFour.toString(), heldFour.similar(headedFour));
        JSONObject skipped = find(module.put("maxSymbols", headedFour.toString().length() - 1));
        Assert.assertTrue(skipped.toString(), skipped.toString().length() < headedFour.toString().length() && skipped.getInt("total") == 24 && skipped.getBoolean("truncated"));
        String[] left = names(skipped).split("\n"), whole24 = names(uncut).split("\n");
        Assert.assertTrue(skipped.toString(), left.length > 3 && !Arrays.asList(left).contains(whole24[3]));
        Assert.assertEquals(Arrays.asList(whole24).subList(0, 3), Arrays.asList(left).subList(0, 3));
        // ... each of them that the cap has room for, however little
        JSONObject small = find(new JSONObject().put("names", new JSONArray().put("mfuLong").put("mfeGroup")).put("maxSymbols", 220));
        Assert.assertEquals("group McpFindElements.mfeGroup", names(small));
    }

    // what is left out of a code first is by the type of the element, as in the IDE plugin's tool of the same name: what says
    // less of it than the rest of the statement, wherever it is. Of integration/McpFindElementsCode.lsf, and of
    // integration/McpFindElements.lsf
    @Test
    public void aCodeIsShortenedByTheTypeOfItsElement() throws Exception {
        // of a property and an action - the expression or the body, and the options with the `;` that ends them
        assertShortCode(named("McpFindElementsCode.mfcTotal"), "mfcTotal 'Total' (MfcOrder o) = /*…*/");
        assertShortCode(named("McpFindElementsCode.mfcNumber"), "mfcNumber 'Number' = DATA STRING[20] (MfcOrder) /*…*/");
        assertShortCode(named("McpFindElementsCode.mfcPost"), "mfcPost 'Post' (MfcOrder o) /*…*/");
        // of a form - the options of its objects and of its properties, the expressions, the clauses that are not of what it
        // shows, and of the list of its properties what is past 120 symbols; a part no longer than its mark stays
        JSONObject orders = of("form", "McpFindElementsCode");
        String formCode = String.join("\n",
                "FORM mfcOrders 'Orders'",
                "    OBJECTS o = MfcOrder /*…*/",
                "    PROPERTIES(o) READONLY mfcDate, mfcNumber, mfcPosted",
                "    PROPERTIES mfcTitle = /*…*/, mfcPost(o)",
                "    /*…*/",
                "",
                "    OBJECTS l = MfcLine",
                "    PROPERTIES(l) mfcOrdered, mfcShipped, mfcReturned, mfcComment, mfcOrderedWeight, mfcShippedWeight, mfcReturnedWeight, NE/*…*/",
                ";");
        JSONObject shortOrders = assertShortCode(orders, formCode, "DESIGN mfcOrders /*…*/"), held;
        // ... under that, first without the statement that extends the form
        shortOrders.getJSONArray("items").getJSONObject(0).put("extendsTotal", 1).remove("extends");
        held = find(orders.put("maxSymbols", shortOrders.toString().length()));
        Assert.assertTrue(shortOrders + "\n" + held, held.similar(shortOrders));
        // ... then with the start of its code, that ends with the mark, whole and one, wherever it ends
        String longer = formCode;
        for (int symbols = shortOrders.toString().length() - 1; (held = find(orders.put("maxSymbols", symbols))).getJSONArray("items").length() == 1; symbols--) {
            String start = held.getJSONArray("items").getJSONObject(0).getString("code");
            Assert.assertTrue(symbols + " " + start, start.startsWith("FORM mfcOrders 'Orders'") && start.endsWith("/*…*/") && start.length() <= longer.length());
            Assert.assertTrue(symbols + " " + start, formCode.startsWith(start.substring(0, start.length() - 5)) && !start.contains("/*…*//*…*/") && !start.contains("//*…*/"));
            longer = start;
        }
        Assert.assertEquals("FORM mfcOrders 'Orders'/*…*/", longer);
        // a part is told from its mark by what they take of the answer : JSON writes each `…` in six symbols
        assertShortCode(named("McpFindElementsCode.mfcDots"), "mfcDots 'Dots' () = /*…*/;");
        // of an event, whose condition and action are what it is - what is past 120 symbols of either
        assertShortCode(of("event", "McpFindElementsCode").put("contains", new JSONArray().put("^ON")), "ON /*…*/ { mfcOpen() <- NULL; }");
        assertShortCode(of("event", "McpFindElementsCode").put("contains", new JSONArray().put("^WHEN")),
                "WHEN /*…*/ CHANGED(mfcOrdered(MfcLine l)) OR CHANGED(mfcShipped(l)) OR CHANGED(mfcReturned(l)) OR CHANGED(mfcComment(l)) OR CHANGED/*…*/\n    ORDER mfcNumber(mfcOrder(l)) DO {\n"
                        + "    // an order with a changed line is not posted, whatever it is that is changed in the line, and is to be posted onc/*…*/");
        assertShortCode(of("calculatedEvent", "McpFindElementsCode"),
                "mfcComment(MfcLine l) <- 'The shipped quantity is ' + STRING[20](mfcShipped(l)) + ' of ' + STRING[20](mfcOrdered(l)) + ', the returned one is ' +/*…*/\n    WHEN CHANGED(mfcShipped(l));");
        // of a constraint - what is past 120 symbols of what it checks, and the event and the properties it is checked by
        assertShortCode(of("constraint", "McpFindElementsCode"),
                "CONSTRAINT mfcShipped(MfcLine l) > mfcOrdered(l) (+) mfcReturned(l) CHECKED BY /*…*/\n    MESSAGE 'More is shipped than is ordered' PROPERTIES mfcOrdered(l), mfcShipped(l), mfcReturned(l);");
        assertShortCode(of("metacode", MFE), "META mfeDefine(name)\n    /*…*/\nEND");
        assertShortCode(of("window", MFE), "WINDOW mfeWindow 'Window' /*…*/;", "HIDE WINDOW mfeWindow;");
        assertShortCode(of("navigator", "McpFindElementsCode"), "NAVIGATOR {\n    NEW FOLDER mfcFolder 'Code' /*…*/ {\n        NEW mfcOrders;\n    }\n}");
    }

    // the calls whose answers are measured : with no neighbors, of which a short answer has as many as it has room for
    private static JSONObject named(String name) {
        return new JSONObject().put("names", new JSONArray().put(name)).put("minSymbols", 0);
    }

    private static JSONObject of(String type, String module) {
        return new JSONObject().put("minSymbols", 0).put("elementTypes", new JSONArray().put(type)).put("modules", new JSONArray().put(module)).put("requiredModules", false);
    }

    // of the one element the call finds: an answer under a cap that holds no more has these codes of it, its own and those
    // of the statements that extend it. Returns the answer
    private static JSONObject assertShortCode(JSONObject call, String code, String... extensions) throws Exception {
        JSONObject expected = find(call).put("truncated", true);
        Assert.assertEquals(expected.toString(), 1, expected.getInt("total"));
        JSONObject item = expected.getJSONArray("items").getJSONObject(0).put("code", code);
        Assert.assertEquals(expected.toString(), extensions.length, item.has("extends") ? item.getJSONArray("extends").length() : 0);
        for (int i = 0; i < extensions.length; i++)
            item.getJSONArray("extends").getJSONObject(i).put("code", extensions[i]);
        JSONObject found = find(new JSONObject(call.toMap()).put("maxSymbols", expected.toString().length()));
        Assert.assertTrue(expected + "\n" + found, found.similar(expected));
        return expected;
    }

    // a short answer says too what stands around the found in the code of their modules, apart from the found : the nearest
    // first, whatever the filters, each by the least of it, up to the first that minSymbols does not hold
    @Test
    public void aShortAnswerSaysWhatStandsAroundTheFound() throws Exception {
        JSONObject total = named("mfeTotal").put("elementTypes", new JSONArray().put("property")).put("modules", new JSONArray().put(MFE));
        JSONObject alone = find(total);
        Assert.assertFalse(alone.toString(), alone.has("neighbors"));
        // the elements of the module and no others, however much room there is : of two as near, the one before in the code
        JSONObject all = find(total.put("minSymbols", 200000).put("maxSymbols", 200000));
        String around = neighbors(all);
        Assert.assertTrue(around, around.startsWith(String.join("\n",
                "property McpFindElements.mfeQuantity[McpFindElements.MfeLine]", "property McpFindElements.mfeDescription[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeOrder[McpFindElements.MfeLine]", "action McpFindElements.mfePost[McpFindElements.MfeOrder]",
                "property McpFindElements.mfeNumber[McpFindElements.MfeOrder]", "action McpFindElements.mfePrint[McpFindElementsBase.MfeDocument]",
                "table McpFindElements.mfeOrder", "form McpFindElements.mfeOrders", "group McpFindElements.mfeGroup")));
        List<String> module = new ArrayList<>(Arrays.asList(names(find(new JSONObject().put("modules", new JSONArray().put(MFE)).put("requiredModules", false))).split("\n")));
        Assert.assertTrue(module.remove("property McpFindElements.mfeTotal[McpFindElements.MfeOrder]"));
        Collections.sort(module);
        List<String> sorted = Arrays.asList(around.split("\n"));
        Collections.sort(sorted);
        Assert.assertEquals(module, sorted);
        // what is found is as it is without them, and what is not is shortened
        JSONArray allNeighbors = (JSONArray) all.remove("neighbors");
        Assert.assertTrue(alone + "\n" + all, all.similar(alone));
        Assert.assertEquals("mfeDescription 'Description' (MfeOrder o) = /*…*/;", allNeighbors.getJSONObject(1).getString("code"));

        // as many as there is room for, minSymbols and maxSymbols alike : a symbol under what an answer takes, without the last
        JSONObject some = find(total.put("minSymbols", 900));
        int symbols = some.toString().length(), count = some.getJSONArray("neighbors").length();
        Assert.assertTrue(some.toString(), symbols <= 900 && count > 1 && around.startsWith(neighbors(some)));
        for (String cap : new String[] {"minSymbols", "maxSymbols"}) {
            JSONObject capped = new JSONObject(total.toMap());
            JSONObject held = find(capped.put(cap, symbols));
            Assert.assertTrue(some + "\n" + held, held.similar(some));
            JSONObject fewer = find(capped.put(cap, symbols - 1));
            Assert.assertTrue(fewer.toString(), fewer.getJSONArray("neighbors").length() == count - 1 && !fewer.has("truncated") && around.startsWith(neighbors(fewer)));
        }
        // ... the first there is no room for ends them, though the next one would fit
        int room = new JSONObject(alone.toMap()).put("neighbors", new JSONArray()).toString().length(), longer = 0;
        for (; allNeighbors.getJSONObject(longer).toString().length() <= allNeighbors.getJSONObject(longer + 1).toString().length() + 1; longer++)
            room += allNeighbors.getJSONObject(longer).toString().length() + 1;
        JSONObject ended = find(total.put("minSymbols", room + allNeighbors.getJSONObject(longer).toString().length() - 1));
        Assert.assertEquals(ended.toString(), longer, ended.optJSONArray("neighbors", new JSONArray()).length());
        // ... a thousand symbols of them unless the call says otherwise
        total.remove("minSymbols");
        Assert.assertTrue(find(total).similar(find(new JSONObject(total.toMap()).put("minSymbols", 1000))));

        // of several, the nearest to any of them, and none of them; those that extend one are told by their number
        JSONObject two = named("McpFindElementsExtend.mfxLog").put("minSymbols", 3000);
        two.getJSONArray("names").put("McpFindElementsExtend.mfxNumber");
        JSONObject extended = find(two);
        Assert.assertTrue(extended.toString(), neighbors(extended).startsWith(String.join("\n",
                "class McpFindElementsExtend.MfxState", "property McpFindElementsExtend.mfxTotal[McpFindElementsExtend.MfxOrder]", "action McpFindElementsExtend.mfxPost[McpFindElementsExtend.MfxOrder]", "form McpFindElementsExtend.mfxOrders")));
        JSONObject form = extended.getJSONArray("neighbors").getJSONObject(3);
        Assert.assertTrue(form.toString(), form.getInt("extendsTotal") == 3 && !form.has("extends"));

        // ... of two modules, the nearest in each
        two.getJSONArray("names").put(0, "mfeTotal");
        String ofTwo = neighbors(find(two.put("elementTypes", new JSONArray().put("property"))));
        Assert.assertTrue(ofTwo, ofTwo.startsWith(String.join("\n",
                "property McpFindElements.mfeQuantity[McpFindElements.MfeLine]", "property McpFindElements.mfeDescription[McpFindElements.MfeOrder]",
                "class McpFindElementsExtend.MfxState", "property McpFindElementsExtend.mfxTotal[McpFindElementsExtend.MfxOrder]")));

        // none in an answer that is cut, though there is room for the nearest one
        JSONObject cut = find(new JSONObject().put("names", new JSONArray().put("mfuLong").put("mfeGroup")).put("maxSymbols", 350));
        JSONObject nearest = find(new JSONObject().put("names", new JSONArray().put("mfeGroup"))).getJSONArray("neighbors").getJSONObject(0);
        Assert.assertTrue(cut + "\n" + nearest, cut.getBoolean("truncated") && !cut.has("neighbors") && new JSONObject(cut.toMap()).put("neighbors", new JSONArray().put(nearest)).toString().length() <= 350);
        // ... nor where nothing is found, nor around an element whose own statement is not shown : a form that the module given
        // only extends
        Assert.assertFalse(find(new JSONObject().put("names", new JSONArray().put("mfeNoSuch"))).has("neighbors"));
        JSONObject scoped = find(new JSONObject().put("names", new JSONArray().put("McpFindElementsExtend.mfxOrders")).put("modules", new JSONArray().put("McpFindElementsScope")).put("requiredModules", false));
        Assert.assertTrue(scoped.toString(), scoped.getInt("total") == 1 && !scoped.has("neighbors"));
    }

    private static String neighbors(JSONObject found) {
        return names(new JSONObject().put("items", found.getJSONArray("neighbors")));
    }

    // where an answer does not hold every element with the statements that extend them, it has the first of those
    // statements and the number of them all, and not fewer elements
    @Test
    public void theStatementsThatExtendAnElementAreCutToTheirNumber() throws Exception {
        JSONObject form = named("McpFindElementsExtend.mfxOrders").put("elementTypes", new JSONArray().put("form"));
        JSONObject whole = find(form);
        JSONObject cut = whole.getJSONArray("items").getJSONObject(0);
        JSONArray extensions = cut.getJSONArray("extends");
        Assert.assertEquals(whole.toString(), 3, extensions.length());
        extensions.getJSONObject(1).put("code", "DESIGN mfxOrders /*…*/");
        whole.put("truncated", true);
        // room for the element with so many of them, and no more
        for (int left = 3; ; left--) {
            JSONObject held = find(new JSONObject(form.toMap()).put("maxSymbols", whole.toString().length()));
            Assert.assertTrue(whole + "\n" + held, held.similar(whole));
            if (left == 0)
                break;
            cut.put("extendsTotal", 3);
            extensions.remove(left - 1);
            if (extensions.isEmpty())
                cut.remove("extends");
        }

        // the number is of those the answer would have : McpFindElementsExtend has two of the three
        JSONObject scoped = new JSONObject(form.toMap()).put("requiredModules", false);
        JSONObject own = find(new JSONObject(scoped.toMap()).put("modules", new JSONArray().put("McpFindElementsExtend")).put("maxSymbols", whole.toString().length())).getJSONArray("items").getJSONObject(0);
        Assert.assertTrue(own.toString(), own.getInt("extendsTotal") == 2 && !own.has("extends"));

        // an element with no text of its own has one of them, or the answer has no room for it : a form of another module,
        // and an action an event names
        for (JSONObject extended : new JSONObject[] {scoped.put("modules", new JSONArray().put("McpFindElementsScope")), named("McpFindElementsCode.mfcCleared")}) {
            JSONObject shown = find(extended);
            Assert.assertTrue(shown.toString(), shown.getInt("total") == 1 && !shown.getJSONArray("items").getJSONObject(0).has("code"));
            Assert.assertEquals("", names(find(new JSONObject(extended.toMap()).put("maxSymbols", shown.toString().length() - 1))));
        }
    }

    // what the tool does not take is refused, not left out of the search
    @Test
    public void aSearchItCannotMakeIsRefused() throws Exception {
        Assert.assertTrue(findError(new JSONObject().put("scope", "project")).contains("no argument `scope`"));
        Assert.assertTrue(findError(new JSONObject().put("elementTypes", new JSONArray().put("windows"))).contains("no type `windows`"));
        Assert.assertTrue(findError(new JSONObject().put("modules", new JSONArray().put("McpFindNoSuchModule"))).contains("no module `McpFindNoSuchModule`"));
        Assert.assertTrue(findError(new JSONObject().put("classes", new JSONArray().put("MfeNoSuchClass"))).contains("no class `MfeNoSuchClass`"));
        Assert.assertTrue(findError(new JSONObject().put("names", new JSONArray().put("mfe("))).contains("Invalid regex"));
        Assert.assertTrue(findError(new JSONObject().put("names", "mfe")).contains("`names` must be an array of strings"));
        // the cap is the call's, not a filter's
        for (String cap : new String[] {"minSymbols", "maxSymbols"})
            Assert.assertTrue(findError(new JSONObject().put("moreFilters", new JSONArray().put(new JSONObject().put(cap, 100)))).contains("no argument `" + cap + "`"));
    }

    // a statement that extends an element another statement declares - an implementation of an abstract property or
    // action, an aspect of an action, EXTEND FORM, DESIGN, EXTEND CLASS, HIDE WINDOW - is no element of its own: it is in
    // the `extends` of the element it extends, and the element is found by it as by its own statement. A NAVIGATOR
    // statement extends no one element, and is found by itself
    @Test
    public void theStatementsThatExtendAnElementAreInIt() throws Exception {
        JSONObject module = new JSONObject().put("modules", new JSONArray().put("McpFindElementsExtend")).put("requiredModules", false);
        JSONObject found = find(module);
        Assert.assertEquals(String.join("\n",
                "module McpFindElementsExtend",
                "class McpFindElementsExtend.MfxOrder",
                "class McpFindElementsExtend.MfxState",
                "property McpFindElementsExtend.mfxNumber[McpFindElementsExtend.MfxOrder]",
                "property McpFindElementsExtend.mfxTotal[McpFindElementsExtend.MfxOrder]",
                "action McpFindElementsExtend.mfxLog[McpFindElementsExtend.MfxOrder]",
                "action McpFindElementsExtend.mfxPost[McpFindElementsExtend.MfxOrder]",
                "form McpFindElementsExtend.mfxOrders",
                "navigatorElement McpFindElementsExtend.mfxFolder",
                "navigatorElement McpFindElementsExtend.mfxOrders",
                "navigator McpFindElementsExtend(21:1)"), names(found));

        Assert.assertEquals("McpFindElementsExtend(20:1) EXTEND CLASS MfxState { mfxClosed 'Closed' }", extensions(item(found, "class", "McpFindElementsExtend.MfxState")));
        Assert.assertEquals("McpFindElementsExtend(15:1) mfxTotal(MfxOrder o) += mfxNumber(o);", extensions(item(found, "property", "McpFindElementsExtend.mfxTotal[McpFindElementsExtend.MfxOrder]")));
        Assert.assertEquals("McpFindElementsExtend(16:1) mfxPost(MfxOrder o) + { mfxNumber(o) <- 1; }", extensions(item(found, "action", "McpFindElementsExtend.mfxPost[McpFindElementsExtend.MfxOrder]")));
        Assert.assertEquals("McpFindElementsExtend(17:1) BEFORE mfxLog(MfxOrder o) DO mfxPost(o);", extensions(item(found, "action", "McpFindElementsExtend.mfxLog[McpFindElementsExtend.MfxOrder]")));
        // the form's own code is its FORM statement, in the order of the code after it are the statements that extend it
        JSONObject form = item(found, "form", "McpFindElementsExtend.mfxOrders");
        Assert.assertEquals("FORM mfxOrders 'Orders' OBJECTS o = MfxOrder;", form.getString("code"));
        Assert.assertEquals("McpFindElementsExtend(18:1) EXTEND FORM mfxOrders PROPERTIES(o) mfxNumber;\nMcpFindElementsExtend(19:1) DESIGN mfxOrders { OBJECTS { caption = 'Orders'; } }", extensions(form));
        // what no statement extends has none
        Assert.assertFalse(item(found, "class", "McpFindElementsExtend.MfxOrder").has("extends"));
        // a NAVIGATOR statement extends no one element: the elements it makes are found as navigator elements
        JSONObject navigator = found.getJSONArray("items").getJSONObject(10);
        Assert.assertEquals("NAVIGATOR {\n    NEW FOLDER mfxFolder 'Extend' WINDOW toolbar {\n        NEW mfxOrders;\n    }\n}", navigator.getString("code"));
        Assert.assertFalse(navigator.toString(), navigator.has("extends"));

        // a HIDE WINDOW is its window's
        Assert.assertEquals("McpFindElements(59:1) HIDE WINDOW mfeWindow;", extensions(item(find(new JSONObject().put("names", new JSONArray().put("mfeWindow"))), "window", "McpFindElements.mfeWindow")));

        // an element is found by the text of a statement that extends it, as by that of its own
        Assert.assertEquals("action McpFindElementsExtend.mfxLog[McpFindElementsExtend.MfxOrder]", names(find(new JSONObject(module.toString()).put("contains", new JSONArray().put("^BEFORE")))));
        Assert.assertEquals("class McpFindElementsExtend.MfxState", names(find(new JSONObject(module.toString()).put("contains", new JSONArray().put("mfxClosed")))));
        // ... and given by where such a statement is, or by a place inside it
        JSONObject forms = new JSONObject().put("elementTypes", new JSONArray().put("form")).put("relatedDirection", "uses");
        Assert.assertEquals("form McpFindElementsExtend.mfxOrders", names(find(forms.put("relatedElements", new JSONArray().put("McpFindElementsExtend(19:1)")))));
        Assert.assertEquals("form McpFindElementsExtend.mfxOrders", names(find(forms.put("relatedElements", new JSONArray().put("McpFindElementsExtend(18:20)")))));
        // what such a statement is made of, the element uses: the action its BEFORE calls
        Assert.assertEquals("action McpFindElementsExtend.mfxLog[McpFindElementsExtend.MfxOrder]\naction McpFindElementsExtend.mfxPost[McpFindElementsExtend.MfxOrder]",
                names(find(new JSONObject().put("relatedElements", new JSONArray().put("action:McpFindElementsExtend.mfxLog")).put("relatedDirection", "uses").put("elementTypes", new JSONArray().put("action")))));
        // there is no type of such statements
        Assert.assertTrue(findError(new JSONObject().put("elementTypes", new JSONArray().put("extension"))).contains("no type `extension`"));
    }

    // `modules` is what an answer shows: an element is found by its own statement or by a statement that extends it -
    // by one that is of the modules -, and the answer has of it only what is of them. integration/McpFindElementsScope.lsf
    // extends a form and a class of McpFindElementsExtend, which it requires
    @Test
    public void theModulesAreWhatAnAnswerShowsOfAnElement() throws Exception {
        String formName = "McpFindElementsExtend.mfxOrders", scope = "McpFindElementsScope";
        String own = "McpFindElementsExtend(18:1) EXTEND FORM mfxOrders PROPERTIES(o) mfxNumber;\nMcpFindElementsExtend(19:1) DESIGN mfxOrders { OBJECTS { caption = 'Orders'; } }";
        String other = "McpFindElementsScope(10:1) EXTEND FORM mfxOrders PROPERTIES(o) mfsExtra;";
        JSONObject forms = new JSONObject().put("names", new JSONArray().put(formName)).put("elementTypes", new JSONArray().put("form"));

        // with no modules - all of it, in the order of the modules
        JSONObject whole = item(find(forms), "form", formName);
        Assert.assertEquals("McpFindElementsExtend(13:1) " + own + "\n" + other, whole.getString("location") + " " + extensions(whole));
        // of the module that extends it alone - that statement, and neither the form's own nor where it is
        JSONObject extended = item(find(forms.put("modules", new JSONArray().put(scope)).put("requiredModules", false)), "form", formName);
        Assert.assertEquals(other, extensions(extended));
        Assert.assertFalse(extended.toString(), extended.has("location") || extended.has("code"));
        // with no location to say the module that declares it, the item says it
        Assert.assertEquals("McpFindElementsExtend", extended.getString("module"));
        // ... with the modules it requires - all again
        Assert.assertEquals(own + "\n" + other, extensions(item(find(forms.put("requiredModules", true)), "form", formName)));
        // of the module that declares it alone - without what the other module adds
        JSONObject declared = item(find(forms.put("modules", new JSONArray().put("McpFindElementsExtend")).put("requiredModules", false)), "form", formName);
        Assert.assertEquals("McpFindElementsExtend(13:1) " + own, declared.getString("location") + " " + extensions(declared));

        // of several filters - what is of the modules of the filters that hold for the element: here all of it again
        JSONObject either = item(find(new JSONObject(forms.toString()).put("moreFilters", new JSONArray().put(new JSONObject(forms.toString()).put("modules", new JSONArray().put(scope))))), "form", formName);
        Assert.assertEquals("McpFindElementsExtend(13:1) " + own + "\n" + other, either.getString("location") + " " + extensions(either));

        // everything the extending module has: what it declares, and what it extends
        Assert.assertEquals("module McpFindElementsScope\nproperty McpFindElementsScope.mfsExtra[McpFindElementsExtend.MfxOrder]\nclass McpFindElementsExtend.MfxState\nform McpFindElementsExtend.mfxOrders",
                names(find(new JSONObject().put("modules", new JSONArray().put(scope)).put("requiredModules", false))));

        // `contains` is of what is shown
        JSONObject extra = new JSONObject().put("contains", new JSONArray().put("mfsExtra")).put("elementTypes", new JSONArray().put("form"));
        Assert.assertEquals("form " + formName, names(find(extra)));
        Assert.assertEquals("", names(find(extra.put("modules", new JSONArray().put("McpFindElementsExtend")).put("requiredModules", false))));
        // what an element uses is of the whole logic, whatever is shown: the form uses the property the other module
        // adds to it
        Assert.assertEquals("form " + formName, names(find(new JSONObject().put("relatedElements", new JSONArray().put("property:McpFindElementsScope.mfsExtra")).put("relatedDirection", "used")
                .put("elementTypes", new JSONArray().put("form")).put("modules", new JSONArray().put("McpFindElementsExtend")).put("requiredModules", false))));
    }

    // the statements that extend the element, as its item has them: each as where it starts and its text
    private static String extensions(JSONObject item) {
        List<String> extensions = new ArrayList<>();
        JSONArray array = item.getJSONArray("extends");
        for (int i = 0; i < array.length(); i++)
            extensions.add(array.getJSONObject(i).getString("location") + " " + array.getJSONObject(i).getString("code"));
        return String.join("\n", extensions);
    }

    // integration/McpFindElementsUses.lsf, whose names all have `mfu`: what is a use of an element, a case to a section
    // of the module

    private static final String MFU = "McpFindElementsUses";

    // what of the module, of the types, the element uses, or what of it uses the element
    private static String related(String element, String direction, String... types) throws Exception {
        return names(find(new JSONObject().put("modules", new JSONArray().put(MFU)).put("requiredModules", false)
                .put("relatedElements", new JSONArray().put(element)).put("relatedDirection", direction).put("elementTypes", new JSONArray(Arrays.asList(types)))));
    }

    // a previous value of a property is a use of the property: one read only through PREV was used by nothing, neither
    // by the property that reads it nor by a statement
    @Test
    public void aPreviousValueOfAPropertyUsesIt() throws Exception {
        Assert.assertEquals("property McpFindElementsUses.mfuNumber[McpFindElementsUses.MfuOrder]\nproperty McpFindElementsUses.mfuWas[McpFindElementsUses.MfuOrder]",
                related("property:McpFindElementsUses.mfuNumber", "used", "property"));
        Assert.assertEquals("property McpFindElementsUses.mfuLimit[McpFindElementsUses.MfuOrder]\nconstraint McpFindElementsUses(13:1)",
                related("property:McpFindElementsUses.mfuLimit", "used", "property", "constraint"));
    }

    // an action uses the form it opens, and through the form what the form uses
    @Test
    public void anActionUsesTheFormItOpens() throws Exception {
        Assert.assertEquals("form McpFindElementsUses.mfuOrders", related("action:McpFindElementsUses.mfuShow", "uses", "form"));
        Assert.assertEquals("action McpFindElementsUses.mfuPrint[]\naction McpFindElementsUses.mfuShow[]", related("form:McpFindElementsUses.mfuOrders", "used", "action"));
        Assert.assertEquals("action McpFindElementsUses.mfuPrint[]\naction McpFindElementsUses.mfuShow[]", related("property:McpFindElementsUses.mfuTitle", "used", "action"));
    }

    // a constraint uses the properties it is checked by, an event - what it is executed after: an option of the
    // statement names them. They are none of what the statement is made of, so a class of theirs is none of the
    // statement's
    @Test
    public void aStatementUsesWhatItsOptionsName() throws Exception {
        Assert.assertEquals("property McpFindElementsUses.mfuTaskChecked[McpFindElementsUses.MfuTaskOption]\nconstraint McpFindElementsUses(139:1)",
                related("property:mfuTaskChecked", "used", "property", "constraint", "event"));
        Assert.assertEquals("property McpFindElementsUses.mfuTaskAfter[McpFindElementsUses.MfuTaskOption]\nevent McpFindElementsUses(140:1)",
                related("property:mfuTaskAfter", "used", "property", "constraint", "event"));
        JSONObject statements = new JSONObject().put("modules", new JSONArray().put(MFU)).put("requiredModules", false).put("elementTypes", new JSONArray().put("constraint").put("event"));
        Assert.assertEquals("event McpFindElementsUses(140:1)\nconstraint McpFindElementsUses(139:1)", names(find(new JSONObject(statements.toString()).put("classes", new JSONArray().put("MfuTask")))));
        Assert.assertEquals("", names(find(new JSONObject(statements.toString()).put("classes", new JSONArray().put("MfuTaskOption")))));
    }

    // an action that opens the list or the edit form of a class uses the form the code sets for that class; a class
    // the code sets no form for gets a default one when the action runs, which is no element
    @Test
    public void anActionUsesTheFormSetForTheClassItOpens() throws Exception {
        Assert.assertEquals("form McpFindElementsUses.mfuItems", related("action:mfuItemList", "uses", "form"));
        Assert.assertEquals("form McpFindElementsUses.mfuItem", related("action:mfuItemEdit", "uses", "form"));
        Assert.assertEquals("action McpFindElementsUses.mfuItemEdit[McpFindElementsUses.MfuItem]", related("form:McpFindElementsUses.mfuItem", "used", "action"));
        Assert.assertEquals("", related("action:mfuItemNoForm", "uses", "form"));
    }

    // an action that works with a part of a form - an object, a group of objects, a group of filters, a property, a
    // tab, a container - uses the form, and so does one that takes the form among the open ones; through the form -
    // what the form uses. An action that names no form - a label of an open one - uses none
    @Test
    public void anActionUsesTheFormItWorksWith() throws Exception {
        String actions = "action McpFindElementsUses.mfuPart" + String.join("\naction McpFindElementsUses.mfuPart", "Activate[]", "Active[]", "Close[]", "Container[]", "Expand[]",
                "FilterGroup[]", "FilterGroups[]", "FilterProperty[]", "Filter[]", "FiltersProperty[]", "Filters[]", "Group[]", "Object[McpFindElementsUses.MfuOrder]", "Order[]",
                "Orders[]", "Property[]", "Tab[]");
        Assert.assertEquals(actions, related("form:McpFindElementsUses.mfuParts", "used", "action"));
        Assert.assertEquals(actions, related("property:McpFindElementsUses.mfuPartPaid", "used", "action"));
        Assert.assertEquals("form McpFindElementsUses.mfuParts", related("action:mfuPartTab", "uses", "form"));
        Assert.assertEquals("", related("action:mfuPartLabel", "uses", "form"));
    }

    // a form uses the actions it sets for the events of what it shows: of a change, of the context menu, of a key
    @Test
    public void aFormUsesTheActionsOfItsFieldsEvents() throws Exception {
        Assert.assertEquals("action McpFindElementsUses.mfuChange[McpFindElementsUses.MfuOrder]\naction McpFindElementsUses.mfuKey[McpFindElementsUses.MfuOrder]\naction McpFindElementsUses.mfuMenu[McpFindElementsUses.MfuOrder]",
                related("form:McpFindElementsUses.mfuEdited", "uses", "action"));
        Assert.assertEquals("form McpFindElementsUses.mfuEdited", related("action:McpFindElementsUses.mfuChange", "used", "form"));
        // and through the action what the action uses
        Assert.assertEquals("form McpFindElementsUses.mfuEdited", related("property:McpFindElementsUses.mfuChanged", "used", "form"));
    }

    // a property uses the actions set for its own events of a change and of editing - by its statement, or by the
    // statement of an action -, as a form uses those it sets; one set for its context menu is not told from what the
    // platform binds to a property by itself, and is none
    @Test
    public void aPropertyUsesTheActionsOfItsOwnEvents() throws Exception {
        String flag = "property McpFindElementsUses.mfuOwnFlag[McpFindElementsUses.MfuOrder]", own = "property McpFindElementsUses.mfuOwn[McpFindElementsUses.MfuOrder]";
        Assert.assertEquals(own + "\nproperty McpFindElementsUses.mfuOwnNumber[McpFindElementsUses.MfuOrder]\naction McpFindElementsUses.mfuOwnChange[McpFindElementsUses.MfuOrder]\n"
                        + "action McpFindElementsUses.mfuOwnEdit[McpFindElementsUses.MfuOrder]\naction McpFindElementsUses.mfuOwnGroup[McpFindElementsUses.MfuOrder]\n" + flag,
                names(find(new JSONObject().put("relatedElements", new JSONArray().put("property:mfuOwn")).put("relatedDirection", "uses").put("names", new JSONArray().put("mfuOwn")))));
        Assert.assertEquals(own, related("action:mfuOwnChange", "used", "property"));
        // and through the action what the action uses
        Assert.assertEquals(flag + "\n" + own, related("property:mfuOwnFlag", "used", "property"));
    }

    // a form does not use what every form has with no word of its code: its own buttons - to apply, to close and the
    // like -, the number of the rows of a group of its objects, the actions it runs when it is applied and closed
    @Test
    public void aFormDoesNotUseWhatEveryFormHas() throws Exception {
        Assert.assertEquals("form McpFindElementsUses.mfuOrders\nproperty McpFindElementsUses.mfuTitle[McpFindElementsUses.MfuOrder]",
                names(find(new JSONObject().put("relatedElements", new JSONArray().put("form:McpFindElementsUses.mfuOrders")).put("relatedDirection", "uses")
                        .put("elementTypes", new JSONArray().put("property").put("action").put("form")))));
        Assert.assertEquals("", related("action:System.formApply", "used", "form"));
        Assert.assertEquals("form McpFindElementsUses.mfuExplicitClose", related("action:System.formClose", "used", "form")); // its code runs it
        Assert.assertEquals("", related("property:System.count", "used", "form"));
    }

    // what an element has with no word of its code is no use of it: the class of every object as the parent of a class
    // that names none, the class of the static objects as a parent of a class that has them, the group that takes what
    // names no group. A parent and a group the code names are
    @Test
    public void whatAnElementHasByDefaultIsNotUsed() throws Exception {
        Assert.assertEquals("property McpFindElementsUses.mfuNumber[McpFindElementsUses.MfuOrder]\nclass McpFindElementsUses.MfuOrder", uses("property:McpFindElementsUses.mfuNumber"));
        Assert.assertEquals("class McpFindElementsUses.MfuState", uses("class:McpFindElementsUses.MfuState"));
        Assert.assertEquals("group McpFindElements.mfeGroup", uses("group:McpFindElements.mfeGroup"));
        Assert.assertEquals("property McpFindElements.mfeNumber[McpFindElements.MfeOrder]\nclass McpFindElements.MfeOrder\ngroup McpFindElements.mfeGroup\nclass McpFindElementsBase.MfeDocument",
                uses("property:McpFindElements.mfeNumber"));
    }

    // everything the element uses
    private static String uses(String element) throws Exception {
        return names(find(new JSONObject().put("relatedElements", new JSONArray().put(element)).put("relatedDirection", "uses")));
    }

    // an element of the navigator uses the folder it is in, and the folder does not use what is in it: a folder is no
    // user of what the forms in it show, and what is in a folder is found as what uses it. The root of the navigator,
    // where an element that names no folder is put, is no use
    @Test
    public void aNavigatorElementUsesTheFolderItIsIn() throws Exception {
        Assert.assertEquals("navigatorElement McpFindElementsUses.mfuOrders\nnavigatorElement McpFindElementsUses.mfuFolder", related("navigatorElement:McpFindElementsUses.mfuOrders", "uses", "navigatorElement"));
        Assert.assertEquals("navigatorElement McpFindElementsUses.mfuFolder\nnavigatorElement McpFindElementsUses.mfuOrders", related("navigatorElement:McpFindElementsUses.mfuFolder", "used", "navigatorElement"));
        Assert.assertEquals("navigatorElement McpFindElementsUses.mfuOrders", related("form:McpFindElementsUses.mfuOrders", "used", "navigatorElement"));
        // of the whole logic
        Assert.assertEquals("navigatorElement McpFindElementsUses.mfuFolder", names(find(new JSONObject().put("relatedElements", new JSONArray().put("navigatorElement:McpFindElementsUses.mfuFolder"))
                .put("relatedDirection", "uses").put("elementTypes", new JSONArray().put("navigatorElement")))));
    }

    // a module uses the modules its REQUIRE names, and is used by those that name it. The System module, which one with
    // no REQUIRE is given, is no word of that module's code: used where it is named
    @Test
    public void aModuleUsesTheModulesItRequires() throws Exception {
        JSONObject modules = new JSONObject().put("elementTypes", new JSONArray().put("module")).put("names", new JSONArray().put("McpFindElements").put("System"));
        Assert.assertEquals("module McpFindElements\nmodule McpFindElementsBase",
                names(find(modules.put("relatedElements", new JSONArray().put("module:McpFindElements")).put("relatedDirection", "uses"))));
        Assert.assertEquals("module System", names(find(new JSONObject().put("elementTypes", new JSONArray().put("module")).put("names", new JSONArray().put("^System$"))
                .put("relatedElements", new JSONArray().put("module:Time")).put("relatedDirection", "uses")))); // it requires that one module
        Assert.assertEquals("module McpFindElements\nmodule McpFindElementsBase",
                names(find(modules.put("relatedElements", new JSONArray().put("module:McpFindElementsBase")).put("relatedDirection", "used"))));
    }

    // an element of `relatedElements` is given also by its name without the namespace - for every namespace that has
    // it -, and by any place inside its statement: the innermost statement that has the place. A type is written in any
    // case, there and in `elementTypes`
    @Test
    public void anElementIsGivenByItsOwnNameAndByAPlaceInItsStatement() throws Exception {
        String total = "property McpFindElements.mfeTotal[McpFindElements.MfeOrder]\nproperty McpFindElements.mfeDescription[McpFindElements.MfeOrder]";
        JSONObject used = new JSONObject().put("relatedDirection", "used").put("names", new JSONArray().put("mfe"));
        Assert.assertEquals(total, names(find(used.put("relatedElements", new JSONArray().put("property:mfeTotal")))));
        Assert.assertEquals(total, names(find(used.put("relatedElements", new JSONArray().put("Property:mfeTotal[McpFindElements.MfeOrder]")))));
        // the second line of the statement of the total, which starts at 18:1
        Assert.assertEquals(total, names(find(used.put("relatedElements", new JSONArray().put("McpFindElements(19:8)")))));
        // inside a NEW of a NAVIGATOR statement: the element of the navigator, not the statement around it
        Assert.assertEquals("navigatorElement McpFindElements.mfeFolder", names(find(new JSONObject().put("relatedElements", new JSONArray().put("McpFindElements(37:20)")).put("relatedDirection", "uses")
                .put("elementTypes", new JSONArray().put("NavigatorElement").put("NAVIGATOR")))));
        // between statements there is none
        Assert.assertTrue(findError(new JSONObject().put("relatedElements", new JSONArray().put("McpFindElements(30:1)"))).contains("no element `McpFindElements(30:1)`"));
        Assert.assertTrue(findError(new JSONObject().put("relatedElements", new JSONArray().put("class:MfeNoSuch"))).contains("no element `class:MfeNoSuch`"));

        Assert.assertEquals("class McpFindElements.MfeLine\nclass McpFindElements.MfeOrder",
                names(find(new JSONObject().put("elementTypes", new JSONArray().put("Class")).put("modules", new JSONArray().put(MFE)).put("requiredModules", false))));
    }

    // a property or an action of `relatedElements` is given by a signature written as the code writes one too - a class
    // without its namespace, a built-in class with its length -, which its canonical name has not
    @Test
    public void anElementIsGivenByASignatureAsTheCodeWritesIt() throws Exception {
        String sized = names(find(new JSONObject().put("names", new JSONArray().put("mfuSized"))));
        Assert.assertTrue(sized, sized.startsWith("property McpFindElementsUses.mfuSized[") && !sized.contains("10"));
        Assert.assertEquals(sized, related("property:mfuSized[STRING[10], MfuOrder]", "uses", "property"));
        Assert.assertEquals(sized, related("property:McpFindElementsUses.mfuSized[STRING[10],McpFindElementsUses.MfuOrder]", "uses", "property"));
        // as the canonical name has it - as before
        Assert.assertEquals(sized, related(sized.replace("property ", "property:"), "uses", "property"));
        // a class two namespaces have, without its namespace, is the class of the property's own parameter
        Assert.assertEquals("property McpFindElementsUses.mfuTwinNumber[McpFindElementsUses.MfuTwin]", related("property:McpFindElementsUses.mfuTwinNumber[MfuTwin]", "uses", "property"));

        // the classes are those of the parameters, each as it is, a string with its length; a class there is none of
        // and what is no signature give no element
        for (String signature : new String[]{"STRING[20], MfuOrder", "MfuOrder", "STRING[10], MfuNoSuch", "STRING[10"}) {
            String seed = "property:mfuSized[" + signature + "]";
            Assert.assertTrue(seed, findError(new JSONObject().put("relatedElements", new JSONArray().put(seed))).contains("no element `" + seed + "`"));
        }
    }

    // a class of `classes` given without its namespace is the class of that name in every namespace; a built-in class
    // is none of the filter's, and the refusal says so
    @Test
    public void aClassIsGivenByItsOwnNameForEveryNamespace() throws Exception {
        // of the properties named so: what takes any object - a property of an Object parameter - takes one of the class too
        JSONObject properties = new JSONObject().put("elementTypes", new JSONArray().put("property")).put("names", new JSONArray().put("mfuTwin"));
        Assert.assertEquals("property McpFindElementsTwin.mfuTwinNote[McpFindElementsTwin.MfuTwin]\nproperty McpFindElementsUses.mfuTwinNumber[McpFindElementsUses.MfuTwin]",
                names(find(properties.put("classes", new JSONArray().put("MfuTwin")))));
        Assert.assertEquals("property McpFindElementsUses.mfuTwinNumber[McpFindElementsUses.MfuTwin]", names(find(properties.put("classes", new JSONArray().put("McpFindElementsUses.MfuTwin")))));

        Assert.assertTrue(findError(new JSONObject().put("classes", new JSONArray().put("DATE"))).contains("`DATE` is a built-in class"));
        Assert.assertTrue(findError(new JSONObject().put("classes", new JSONArray().put("STRING[10]"))).contains("`STRING[10]` is a built-in class"));
        Assert.assertTrue(findError(new JSONObject().put("classes", new JSONArray().put("INTERVAL[DATE]"))).contains("`INTERVAL[DATE]` is a built-in class"));
        // what only looks like one is no class at all
        Assert.assertTrue(findError(new JSONObject().put("classes", new JSONArray().put("DATE[10]"))).contains("no class `DATE[10]`"));
        Assert.assertTrue(findError(new JSONObject().put("classes", new JSONArray().put("STRING[99999999999]"))).contains("no class `STRING[99999999999]`"));
    }

    // a class the code of a property or an action names is used by it, as the classes of its signature are: the class
    // an object is checked to be of, the class of a static object, the class given to a new object and to one that
    // changes its class
    @Test
    public void aClassNamedInACodeIsUsed() throws Exception {
        // ... and through the class its parent
        String round = "class McpFindElementsUses.MfuRound\nclass McpFindElementsUses.MfuShape";
        Assert.assertEquals(round, related("property:McpFindElementsUses.mfuIsRound", "uses", "class"));
        Assert.assertEquals("class McpFindElementsUses.MfuKind", related("property:McpFindElementsUses.mfuPlainName", "uses", "class"));
        // NEW with what to do with the object, and without
        Assert.assertEquals(round, related("action:McpFindElementsUses.mfuNewRound", "uses", "class"));
        Assert.assertEquals(round, related("action:McpFindElementsUses.mfuAddRound", "uses", "class"));
        // the round one of its parameter, the square one it makes of it
        Assert.assertEquals("class McpFindElementsUses.MfuRound\nclass McpFindElementsUses.MfuSquare\nclass McpFindElementsUses.MfuShape", related("action:McpFindElementsUses.mfuSquare", "uses", "class"));
        // ... but not the property that tells the class of any object
        Assert.assertEquals("", related("action:McpFindElementsUses.mfuSquare", "uses", "property"));
        Assert.assertEquals("property McpFindElementsUses.mfuIsRound[System.Object]\naction McpFindElementsUses.mfuAddRound[]\naction McpFindElementsUses.mfuNewRound[]\naction McpFindElementsUses.mfuSquare[McpFindElementsUses.MfuRound]",
                related("class:McpFindElementsUses.MfuRound", "used", "property", "action"));
    }

    // a class and a table of what a metacode generates are where the code has them: on the lines before the property the
    // same metacode generates after them, the lines being those of the module with the metacodes expanded - the ones
    // above too, here the first, which the step that reads the classes counts as the step that reads the properties does
    @Test
    public void aClassOfAMetacodeIsWhereItsCodeHasIt() throws Exception {
        JSONObject found = find(new JSONObject().put("names", new JSONArray().put("mfmSecond")));
        Assert.assertEquals("class McpFindElementsMeta.MfmSecond\ntable McpFindElementsMeta.mfmSecond\nproperty McpFindElementsMeta.mfmSecondNumber[McpFindElementsMeta.MfmSecond]", names(found));

        String property = item(found, "property", "McpFindElementsMeta.mfmSecondNumber[McpFindElementsMeta.MfmSecond]").getString("location");
        Matcher position = Pattern.compile("McpFindElementsMeta\\((\\d+)(:\\d+↕\\))").matcher(property);
        Assert.assertTrue(property, position.matches());
        int line = Integer.parseInt(position.group(1));
        Assert.assertEquals("McpFindElementsMeta(" + (line - 2) + position.group(2), item(found, "class", "McpFindElementsMeta.MfmSecond").getString("location"));
        Assert.assertEquals("McpFindElementsMeta(" + (line - 1) + position.group(2), item(found, "table", "McpFindElementsMeta.mfmSecond").getString("location"));
    }

    // what a metacode generates says the calls it is generated by - the call whose code has its statement, then the
    // call whose code has that call -, and uses the metacodes of those calls; what the code of the module has says none
    @Test
    public void whatAMetacodeGeneratesSaysItsCallsAndUsesTheirMetacodes() throws Exception {
        JSONObject found = find(new JSONObject().put("names", new JSONArray().put("mfmThird").put("mfmDefineBoth")));
        Assert.assertEquals("[\"@mfmDefineProperty(thirdInner)\",\"@mfmDefineBoth(third)\"]", item(found, "property", "McpFindElementsMeta.mfmThirdInner[]").getJSONArray("metacodeStack").toString());
        Assert.assertEquals("[\"@mfmDefineBoth(third)\"]", item(found, "property", "McpFindElementsMeta.mfmThirdOuter[]").getJSONArray("metacodeStack").toString());
        Assert.assertFalse(item(found, "metacode", "McpFindElementsMeta.mfmDefineBoth").has("metacodeStack"));

        Assert.assertEquals("property McpFindElementsMeta.mfmThirdInner[]\nproperty McpFindElementsMeta.mfmThirdOuter[]", names(find(new JSONObject()
                .put("relatedElements", new JSONArray().put("metacode:McpFindElementsMeta.mfmDefineBoth")).put("relatedDirection", "used").put("elementTypes", new JSONArray().put("property")))));
        Assert.assertEquals("property McpFindElementsMeta.mfmFirst[]\nproperty McpFindElementsMeta.mfmThirdInner[]", names(find(new JSONObject()
                .put("relatedElements", new JSONArray().put("metacode:McpFindElementsMeta.mfmDefineProperty")).put("relatedDirection", "used").put("elementTypes", new JSONArray().put("property")))));
        Assert.assertEquals("metacode McpFindElementsMeta.mfmDefineBoth\nmetacode McpFindElementsMeta.mfmDefineProperty", names(find(new JSONObject()
                .put("relatedElements", new JSONArray().put("property:mfmThirdInner")).put("relatedDirection", "uses").put("elementTypes", new JSONArray().put("metacode")))));

        // a statement of a metacode that extends an element: the element says the call in that statement, and uses the
        // metacode by it
        JSONObject form = item(find(new JSONObject().put("names", new JSONArray().put("mfmForm"))), "form", "McpFindElementsMeta.mfmForm");
        Assert.assertFalse(form.toString(), form.has("metacodeStack"));
        Assert.assertEquals("[\"@mfmExtendForm(mfmFirst)\"]", form.getJSONArray("extends").getJSONObject(0).getJSONArray("metacodeStack").toString());
        Assert.assertEquals("form McpFindElementsMeta.mfmForm", names(find(new JSONObject()
                .put("relatedElements", new JSONArray().put("metacode:McpFindElementsMeta.mfmExtendForm")).put("relatedDirection", "used").put("elementTypes", new JSONArray().put("form")))));
    }

    private static JSONObject find(JSONObject arguments) throws Exception {
        return files("lsfusion_find_elements", arguments);
    }

    private static String findError(JSONObject arguments) throws Exception {
        return error(tool("lsfusion_find_elements", arguments));
    }

    // the answer's elements, each as its type and name - where its statement is, for one of no name
    private static String names(JSONObject found) {
        List<String> names = new ArrayList<>();
        JSONArray items = found.getJSONArray("items");
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            names.add(item.getString("type") + " " + (item.has("name") ? item.getString("name") : item.getString("location")));
        }
        return String.join("\n", names);
    }

    private static JSONObject item(JSONObject found, String type, String name) {
        JSONArray items = found.getJSONArray("items");
        for (int i = 0; i < items.length(); i++)
            if (items.getJSONObject(i).getString("type").equals(type) && items.getJSONObject(i).getString("name").equals(name))
                return items.getJSONObject(i);
        throw new AssertionError("no " + type + " " + name + " in " + found);
    }

    private static JSONObject eval(String script, String params) throws Exception {
        return eval(script, params, null);
    }

    private static JSONObject eval(String script, String params, String where) throws Exception {
        return call("lsfusion_eval", "script", script, params, where);
    }

    private static JSONObject exec(String action, String params, String where) throws Exception {
        return call("lsfusion_exec", "action", action, params, where);
    }

    // a call of a tool that runs `run` - a script, an action by its name. params is the text of the JSON array, as a
    // client writes it: org.json would write 21.0 as 21; where - the arguments that say where it runs, as the text of
    // their fields, null for none
    private static JSONObject call(String tool, String run, String value, String params, String where) throws Exception {
        return answer(send("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"" + tool + "\",\"arguments\":"
                + "{\"" + run + "\":" + JSONObject.quote(value) + ",\"params\":" + params + (where != null ? "," + where : "") + "}}}"));
    }

    private static String value(JSONObject result) {
        return result(result).getString("value");
    }

    // the one result of a call
    private static JSONObject result(JSONObject result) {
        Assert.assertFalse(result.toString(), result.getBoolean("isError"));
        return result.getJSONObject("structuredContent").getJSONArray("results").getJSONObject(0);
    }

    private static JSONArray tools() throws Exception {
        return answer(send(new JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", "tools/list").toString())).getJSONArray("tools");
    }
    private static JSONObject tool(String name) throws Exception {
        JSONArray tools = tools();
        for (int i = 0; i < tools.length(); i++)
            if (tools.getJSONObject(i).getString("name").equals(name))
                return tools.getJSONObject(i);
        return null;
    }

    private static JSONObject answer(JSONObject response) {
        Assert.assertTrue(response.toString(), response.has("result"));
        return response.getJSONObject("result");
    }

    private static JSONObject send(String request) throws Exception {
        return send(request, null);
    }

    // `query` - of the request to /mcp, as the web client passes it on
    private static JSONObject send(String request, String query) throws Exception {
        return new JSONObject(logics.mcp(AuthenticationToken.ANONYMOUS, new ConnectionInfo(new ComputerInfo("localhost", "127.0.0.1"), UserInfo.NULL),
                new ExternalRequest(new ExternalRequest.Param[0], null, null, null, null, null, null, null, null, null, null, null, query, null, null), request).json);
    }
}
