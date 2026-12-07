package lsfusion.server.physics.admin.mcp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.AfterClass;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

// a tools/call of the central MCP server failed if its result has isError set, whatever its text: the MCP SDK the
// server runs on prefixes "Error executing tool" only to an error raised inside the tool, not to one raised before
// the tool runs
public class MCPRemoteClientTest {

    // a stand-in for the center that records the id of every JSON-RPC request. The client reads the center's address
    // once, as it is loaded, so the address is set here, before any test loads it
    private static final List<Object> requestIds = new ArrayList<>();
    private static final HttpServer center = startCenter();

    private static HttpServer startCenter() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/mcp", MCPRemoteClientTest::answer);
            server.start();
            System.setProperty("lsfusion.server.mcpCenterUrl", "http://127.0.0.1:" + server.getAddress().getPort() + "/mcp");
            return server;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void answer(HttpExchange exchange) throws IOException {
        JSONObject result = new JSONObject();
        if ("POST".equals(exchange.getRequestMethod())) {
            JSONObject request;
            try (InputStream in = exchange.getRequestBody()) {
                request = new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
            synchronized (requestIds) {
                requestIds.add(request.get("id"));
            }
            if ("initialize".equals(request.getString("method")))
                exchange.getResponseHeaders().set("mcp-session-id", "session");
            else
                result.put("content", new JSONArray().put(new JSONObject().put("type", "text").put("text", "ok")));
            result = new JSONObject().put("jsonrpc", "2.0").put("id", request.get("id")).put("result", result);
        }
        byte[] body = result.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    @AfterClass
    public static void stopCenter() {
        center.stop(0);
    }

    // the center routes the answers of a session by the request's id, and a server keeps one session, so two calls in
    // flight at once - two agents behind one server - that shared an id got each other's answer, or none. Every
    // request was sent with the id 1; each takes one of its own now (#2048)
    @Test
    public void requestsOfTheSessionTakeIdsOfTheirOwn() {
        assertEquals("ok", MCPRemoteClient.callRemoteTool("lsfusion_retrieve_docs", new JSONObject(), MCPAccessPath.APP));
        assertEquals("ok", MCPRemoteClient.callRemoteTool("lsfusion_get_guidance", new JSONObject(), MCPAccessPath.WEBAPP));
        synchronized (requestIds) {
            assertEquals("initialize and two calls: " + requestIds, 3, requestIds.size());
            assertEquals("ids: " + requestIds, 3, new HashSet<>(requestIds).size());
        }
    }

    private static String response(String text, Boolean isError) {
        JSONObject result = new JSONObject()
                .put("content", new JSONArray().put(new JSONObject().put("type", "text").put("text", text)));
        if (isError != null)
            result.put("isError", isError);
        return new JSONObject().put("jsonrpc", "2.0").put("id", 1).put("result", result).toString();
    }

    // what the server answers for a tool it does not have, e.g. once the tool is removed or renamed there
    @Test
    public void errorRaisedBeforeToolRunsIsThrown() {
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> MCPRemoteClient.resultText(response("Unknown tool: lsfusion_retrieve_docs", true)));
        assertEquals("Unknown tool: lsfusion_retrieve_docs", e.getMessage());
    }

    @Test
    public void errorRaisedInToolIsThrown() {
        String text = "Error executing tool lsfusion_get_guidance: pass either rules or brief";
        RuntimeException e = assertThrows(RuntimeException.class, () -> MCPRemoteClient.resultText(response(text, true)));
        assertEquals(text, e.getMessage());
    }

    @Test
    public void successfulResultIsReturned() {
        assertEquals("{\"results\":[]}", MCPRemoteClient.resultText(response("{\"results\":[]}", false)));
        assertEquals("article", MCPRemoteClient.resultText(response("article", null)));
    }
}
