package lsfusion.server.physics.admin.mcp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Server-side proxy to the public lsFusion AI MCP endpoint at https://ai.lsfusion.org/mcp.
 *
 * Mirrors plugin-idea/.../com/lsfusion/mcp/RemoteMcpClient.kt: opens an MCP session via
 * `initialize`, caches the `mcp-session-id` header, then issues `tools/call` requests with it.
 * Response bodies may be plain JSON or {@code text/event-stream}; the helpers below select
 * the right reader from the upstream {@code Content-Type} so a long-lived stream cannot
 * stall us until the read timeout.
 *
 * <p>Every request names the path the agent came by ({@code ?via=}, see {@link MCPAccessPath}):
 * the session is one per JVM, shared by both paths, so the path is a parameter of the request.
 */
public class MCPRemoteClient {

    // -Dlsfusion.server.mcpCenterUrl points the server at another center: a local one, being developed, or a stub
    private static final String URL_STR = System.getProperty("lsfusion.server.mcpCenterUrl", "https://ai.lsfusion.org/mcp");
    private static final int DEFAULT_TIMEOUT_SECONDS = 30;
    // a client waits for the initialize of the server the instructions come with, so a center that does not answer
    // holds it up for no longer than this
    private static final int INSTRUCTIONS_TIMEOUT_SECONDS = 5;

    private static final Object LOCK = new Object();
    private static volatile String sessionId;
    // the center routes a session's answers by the request's id, so two calls in flight at once (two agents behind one
    // server) must not share one: each request takes the next value
    private static final AtomicLong REQUEST_ID = new AtomicLong();

    /**
     * Calls a remote tool and returns the text from its first content item. An error result
     * ({@code isError}) is thrown as a {@link RuntimeException} carrying that text.
     */
    public static String callRemoteTool(String toolName, JSONObject arguments, MCPAccessPath path) {
        JSONObject body = new JSONObject()
                .put("jsonrpc", "2.0")
                .put("id", REQUEST_ID.incrementAndGet())
                .put("method", "tools/call")
                .put("params", new JSONObject()
                        .put("name", toolName)
                        .put("arguments", arguments));

        String sid = ensureSessionId(path);
        String response;
        try {
            response = doPostJson(body.toString(), path, sid);
        } catch (SessionExpiredException e) {
            sid = ensureSessionId(path);
            response = doPostJson(body.toString(), path, sid);
        }
        return resultText(response);
    }

    /**
     * The center's instructions for the path - what its {@code initialize} answers an MCP client with -, null if it
     * gives none. Each call is an {@code initialize} of the center's, the session of which is ended right away: the
     * tools are called in the one session of the JVM, which its first call opens.
     */
    public static String instructions(MCPAccessPath path) {
        Initialized initialized = initialize(path, INSTRUCTIONS_TIMEOUT_SECONDS);
        try {
            JSONObject result = new JSONObject(initialized.response).optJSONObject("result");
            return result != null ? result.optString("instructions", null) : null;
        } finally {
            terminate(path, initialized.sessionId);
        }
    }

    // MCP's end of a session, so that the center does not keep it. A failure is let go: the session then stays until
    // the center drops it
    private static void terminate(MCPAccessPath path, String session) {
        HttpURLConnection conn = null;
        try {
            conn = openConnection("DELETE", path, INSTRUCTIONS_TIMEOUT_SECONDS, session);
            conn.getResponseCode();
        } catch (IOException ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    static String resultText(String response) {
        String jsonText = response.trim();
        JSONObject root = new JSONObject(jsonText);
        JSONObject result = root.optJSONObject("result");
        if (result == null) {
            throw new RuntimeException("Remote MCP response missing 'result': " + truncate(jsonText));
        }
        JSONArray content = result.optJSONArray("content");
        if (content == null || content.length() == 0) {
            throw new RuntimeException("Remote MCP response missing 'content'");
        }
        String text = content.getJSONObject(0).optString("text", null);
        if (text == null) {
            throw new RuntimeException("Remote MCP response missing 'text'");
        }
        if (result.optBoolean("isError")) {
            throw new RuntimeException(text);
        }
        return text;
    }

    private static String ensureSessionId(MCPAccessPath path) {
        String existing = sessionId;
        if (existing != null && !existing.isEmpty()) return existing;
        synchronized (LOCK) {
            if (sessionId != null && !sessionId.isEmpty()) return sessionId;
            sessionId = initialize(path, DEFAULT_TIMEOUT_SECONDS).sessionId;
            return sessionId;
        }
    }

    private static class Initialized {
        final String sessionId;
        final String response; // its body, which instructions() reads: a tool's call takes only the session

        Initialized(String sessionId, String response) {
            this.sessionId = sessionId;
            this.response = response;
        }
    }

    private static Initialized initialize(MCPAccessPath path, int timeoutSeconds) {
        JSONObject body = new JSONObject()
                .put("jsonrpc", "2.0")
                .put("id", REQUEST_ID.incrementAndGet())
                .put("method", "initialize")
                .put("params", new JSONObject()
                        .put("protocolVersion", "2024-11-05")
                        .put("capabilities", new JSONObject())
                        .put("clientInfo", new JSONObject()
                                .put("name", "lsfusion-server")
                                .put("version", "0")));

        HttpURLConnection conn = null;
        try {
            conn = openConnection("POST", path, timeoutSeconds, null);
            writeBody(conn, body.toString());
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new RuntimeException("Remote MCP initialize failed with " + code + ": " + readError(conn));
            }
            // Read via the same SSE-aware reader: a server that answers initialize over
            // text/event-stream and keeps the channel open would otherwise block readAll
            // until the read timeout.
            String response = readSuccessfulBody(conn);
            String headerSession = conn.getHeaderField("mcp-session-id");
            if (headerSession == null || headerSession.isEmpty()) {
                throw new RuntimeException("Remote MCP initialize did not return 'mcp-session-id'");
            }
            return new Initialized(headerSession, response);
        } catch (IOException e) {
            throw new RuntimeException("Remote MCP initialize I/O error: " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String doPostJson(String body, MCPAccessPath path, String session) {
        HttpURLConnection conn = null;
        try {
            conn = openConnection("POST", path, DEFAULT_TIMEOUT_SECONDS, session);
            writeBody(conn, body);
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                return readSuccessfulBody(conn);
            }
            String err = readError(conn);
            // Reset the cached session id and trigger a re-initialize when the upstream
            // signals the current session is gone. Two distinct shapes:
            //   401 — auth-level rejection (bearer expired / revoked / not yet issued).
            //   404 with a JSON-RPC "Invalid Request" (-32600) / "Session not found" body —
            //     the MCP container was recreated (e.g. `docker compose up -d mcp`) so the
            //     session id we cached against the previous instance no longer maps to
            //     anything server-side. Without this branch every client stays stuck on
            //     the dead session until its host JVM is bounced.
            // 400 is intentionally NOT reset: it means the upstream parsed the request and
            // rejected the *payload* (bad JSON-RPC, bad tool args). Retrying with a fresh
            // session won't fix that and would surface a misleading "session expired"
            // diagnostic. Other 404s (deployment URL drift, etc.) also stay non-resetting.
            if (code == 401 || (code == 404 && isSessionDropped(err))) {
                synchronized (LOCK) {
                    if (session != null && session.equals(sessionId)) {
                        sessionId = null;
                    }
                }
                throw new SessionExpiredException("Remote MCP HTTP " + code + ": " + truncate(err));
            }
            throw new RuntimeException("Remote MCP HTTP " + code + ": " + truncate(err));
        } catch (IOException e) {
            throw new RuntimeException("Remote MCP I/O error: " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Decide whether a 404 body indicates a dead session (upstream container recreated,
     * cached session id no longer recognized) as opposed to a deployment-level miss.
     *
     * <p>Prefers the structured JSON-RPC error code — MCP returns
     * {@code error.code == -32600} ("Invalid Request") for this case, which is stable
     * across upstream message rewording. Falls back to a case-insensitive substring on
     * the raw body so a minor server-side rewording or wrapper-format change doesn't
     * silently regress self-healing.
     */
    private static boolean isSessionDropped(String err) {
        if (err == null || err.isEmpty()) return false;
        try {
            JSONObject root = new JSONObject(err);
            JSONObject error = root.optJSONObject("error");
            if (error != null && error.optInt("code") == -32600) return true;
        } catch (Exception ignored) {
            // body was not JSON / unexpected shape — fall through to substring fallback
        }
        return err.toLowerCase(java.util.Locale.ROOT).contains("session not found");
    }

    private static HttpURLConnection openConnection(String method, MCPAccessPath path, int timeoutSeconds, String session) throws IOException {
        int safeTimeout = Math.max(1, timeoutSeconds) * 1000;
        URL url = new URL(URL_STR + (URL_STR.contains("?") ? "&" : "?") + "via=" + path.via());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(safeTimeout);
        conn.setReadTimeout(safeTimeout);
        conn.setDoOutput("POST".equals(method));
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json, text/event-stream");
        if (session != null) {
            conn.setRequestProperty("mcp-session-id", session);
        }
        return conn;
    }

    private static void writeBody(HttpURLConnection conn, String body) throws IOException {
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[4096];
            int n;
            while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
            return sb.toString();
        }
    }

    private static String readError(HttpURLConnection conn) {
        try {
            return readAll(conn.getErrorStream());
        } catch (Exception ignored) {
            return "";
        }
    }

    private static boolean isSseContentType(String contentType) {
        if (contentType == null) return false;
        // Matches `text/event-stream` and `text/event-stream; charset=utf-8`, case-insensitive.
        return contentType.toLowerCase(java.util.Locale.ROOT).contains("text/event-stream");
    }

    /**
     * Read SSE frames until the first {@code data:} event terminates (blank line per spec),
     * concatenating multi-line {@code data:} payloads with newlines as the spec requires.
     * Returns the JSON-RPC body that was carried in that event. Other field names
     * ({@code event:}, {@code id:}, {@code retry:}, comments) are ignored. Stops early at
     * EOF too, so a server that closes the connection mid-event still surfaces what arrived.
     */
    private static String readFirstSseEvent(InputStream in) throws IOException {
        if (in == null) return "";
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder data = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty()) {
                // Blank line terminates the current event. If we already have data, return it;
                // otherwise it was an inter-event blank — keep reading for the next one.
                if (data.length() > 0) return data.toString();
                continue;
            }
            if (line.startsWith("data:")) {
                String content = line.substring(5);
                if (content.startsWith(" ")) content = content.substring(1);
                if (data.length() > 0) data.append('\n');
                data.append(content);
            }
            // Other fields (event:, id:, retry:, comments starting with ":") are ignored —
            // we only carry MCP JSON-RPC payloads here.
        }
        return data.toString();
    }

    /**
     * Drain a 2xx response body with the right reader for its {@code Content-Type}. SSE
     * responses go through {@link #readFirstSseEvent} so a long-lived stream can't stall us;
     * everything else is read whole. Shared by initialize and tools/call so they stay in sync.
     */
    private static String readSuccessfulBody(HttpURLConnection conn) throws IOException {
        if (isSseContentType(conn.getContentType())) {
            return readFirstSseEvent(conn.getInputStream());
        }
        return readAll(conn.getInputStream());
    }

    private static String truncate(String s) {
        return s.length() > 2000 ? s.substring(0, 2000) : s;
    }

    private static class SessionExpiredException extends RuntimeException {
        SessionExpiredException(String msg) { super(msg); }
    }
}
