package lsfusion.server.physics.admin.mcp;

import lsfusion.base.BaseUtils;
import lsfusion.base.file.NamedFileData;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.logics.remote.MCPResult;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.server.base.caches.IdentityInstanceLazy;
import lsfusion.server.logics.controller.remote.RemoteLogics;
import lsfusion.server.physics.admin.authentication.controller.remote.RemoteConnection;
import lsfusion.server.physics.admin.files.ClasspathFileTools;
import lsfusion.server.physics.admin.files.JsonToolArgs;
import lsfusion.server.physics.admin.log.ServerLoggers;
import org.apache.hc.core5.http.NameValuePair;
import org.apache.hc.core5.net.URLEncodedUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * Server-side MCP (Model Context Protocol) dispatcher.
 *
 * <p>Speaks JSON-RPC 2.0 — {@code initialize} / {@code tools/list} / {@code tools/call} —
 * as a pure string-in / string-out transformation. The web tier owns the HTTP transport
 * (see {@code lsfusion.http.controller.MCPRequestHandler} in web-client) and forwards the
 * raw JSON body through {@code RemoteLogicsInterface.mcp}, so the same dispatch code runs
 * regardless of where the request enters from.
 *
 * <p>Three dispatch strategies, picked per tool by {@code handleToolsCall}:
 * <ul>
 *   <li>Pure protocol / no app state — {@code tools/list}, {@code initialize},
 *       {@code lsfusion_retrieve_*}, {@code lsfusion_get_guidance}. No session, no gate.</li>
 *   <li>Classpath read + gated — {@code lsfusion_files_*} (via {@link ClasspathFileTools}).
 *       {@code RemoteLogics.access} runs the per-role {@code enableAPI} check, then the
 *       classpath scan runs without a session. {@code lsfusion_find_elements}
 *       ({@link MCPFindElements}) reads the logics behind the same check.</li>
 *   <li>Script execution — {@code lsfusion_eval} via {@link MCPEvalTool} → {@code RemoteLogics.eval}.
 *       Reuses the API-eval pipeline incl. {@code checkEnableApi}, which ignores the script's own annotations.</li>
 * </ul>
 *
 * <p>Authentication itself (bogus-bearer rejection, anonymous-vs-{@code enableAPI=2}
 * decision, JWT verification) happens earlier at {@code OAuthDispatcher.validateToken}
 * before any request reaches this dispatcher. {@code token} here is either a JWT-verified
 * user-token or — when {@code enableAPI=2} explicitly allows anonymous on the API surface —
 * an anonymous token; the action-level {@code checkAPIAccess} calls handle the latter case
 * by reading the resolved {@code enableAPI} (which may be a per-user / role-based override).
 */
public class MCPDispatcher {

    private static final String PROTOCOL_VERSION = "2024-11-05";

    static final String TOOL_FILES_PREFIX = "lsfusion_files_";
    static final String TOOL_FILES_LIST = TOOL_FILES_PREFIX + "list";
    static final String TOOL_FILES_SEARCH = TOOL_FILES_PREFIX + "search";
    static final String TOOL_FILES_READ = TOOL_FILES_PREFIX + "read";

    static final String TOOL_FIND_ELEMENTS = "lsfusion_find_elements";

    static final String TOOL_RETRIEVE_DOCS = "lsfusion_retrieve_docs";
    static final String TOOL_GET_GUIDANCE = "lsfusion_get_guidance";
    static final String TOOL_REPORT_FEEDBACK = "lsfusion_report_feedback";

    static final String TOOL_EVAL = "lsfusion_eval";
    static final String TOOL_EXEC = "lsfusion_exec";

    // Tools handled by proxying to the public lsFusion MCP endpoint
    // (https://ai.lsfusion.org/mcp) via MCPRemoteClient. Sister tools
    // lsfusion_retrieve_howtos / lsfusion_retrieve_community were removed
    // together with the legacy Pinecone backend that fed them; the new OpenAI
    // The VS indexes the three reference doc folders (language, paradigm, how-to).
    // `brief` and `rules` are published but NOT indexed: an article there is named
    // and delivered whole by get_guidance, so chunking it would only recreate the
    // partial-delivery problem that change removed.
    // under the single lsfusion_retrieve_docs tool.
    private static final Set<String> REMOTE_TOOLS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            TOOL_RETRIEVE_DOCS, TOOL_GET_GUIDANCE, TOOL_REPORT_FEEDBACK)));

    private final RemoteLogics remoteLogics;

    public MCPDispatcher(RemoteLogics remoteLogics) {
        this.remoteLogics = remoteLogics;
    }

    // the elements of the logics for the find elements tool : made at its first call and kept while the calls come, as
    // what the platform computes of the logics is - the search of a call only reads them. An instance with what is
    // made of it later, not a value another making of it would equal
    @IdentityInstanceLazy
    private MCPElements getElements() {
        return new MCPElements();
    }

    /**
     * Handle one JSON-RPC frame.
     *
     * <p>An empty / blank body is treated as a {@code tools/list} request — convenient for a
     * quick {@code curl -X POST .../mcp} discovery probe. JSON-RPC <em>notifications</em>
     * (requests without an {@code id} member) return {@code MCPResult} with {@code json=null}
     * per spec; the web tier acknowledges with HTTP 202.
     *
     * <p>Returned {@link MCPResult} pairs the JSON-RPC envelope with a side-map of binary
     * payloads referenced as placeholders inside the JSON. The web tier resolves those
     * placeholders to download URLs (via {@code FileUtils.saveMCPFile}) before writing the
     * HTTP response. The placeholder pattern carries {@code placeholderId} — a per-call
     * random salt — so user-returned strings can't accidentally match.
     */
    public MCPResult dispatch(AuthenticationToken token, ConnectionInfo connectionInfo, ExternalRequest request, String body) {
        String placeholderId = BaseUtils.randomString(20);
        LinkedHashMap<String, NamedFileData> files = new LinkedHashMap<>();
        JSONObject rpc;
        boolean syntheticRequest = false;
        try {
            String trimmed = body == null ? "" : body.trim();
            if (trimmed.isEmpty()) {
                // Empty body → synthetic `tools/list` for plain-curl discovery; pass an id so it
                // is not classified as a JSON-RPC notification (which would yield no response).
                rpc = new JSONObject().put("jsonrpc", "2.0").put("id", 0).put("method", "tools/list");
                syntheticRequest = true;
            } else {
                rpc = new JSONObject(trimmed);
            }
        } catch (Exception e) {
            return new MCPResult(rpcError("2.0", null, -32700, "Parse error: " + e.getMessage(), null).toString(), files);
        }
        boolean isNotification = !syntheticRequest && !rpc.has("id");
        JSONObject response = handleRpc(rpc, token, connectionInfo, request, files, placeholderId);
        // Notifications discard the response body per JSON-RPC spec — also drop the side-map
        // so we don't pay RMI bytes shipping FileData payloads the web tier would only throw
        // away (web-tier short-circuits to 202 and never calls resolveFiles for null json).
        if (isNotification) return new MCPResult(null, new LinkedHashMap<>());
        return new MCPResult(response.toString(), files);
    }

    private JSONObject handleRpc(JSONObject rpc, AuthenticationToken token, ConnectionInfo connectionInfo, ExternalRequest request,
                                 LinkedHashMap<String, NamedFileData> files, String placeholderId) {
        // Strict envelope: same contract we apply to tool args. A non-string `jsonrpc` /
        // `method`, an unsupported jsonrpc version, or a present-but-non-object `params`
        // is a malformed envelope and gets a clean -32600. Coercion (e.g. `method:123` →
        // dispatchable `"123"`, `"jsonrpc":"1.0"` silently echoed back) is exactly what
        // we're avoiding.
        Object id = rpc.has("id") ? rpc.opt("id") : null;
        String jsonrpc;
        String method;
        try {
            String j = JsonToolArgs.getString(rpc, "jsonrpc");
            if (j == null) {
                jsonrpc = "2.0";
            } else if (!"2.0".equals(j)) {
                return rpcError("2.0", id, -32600,
                        "Unsupported `jsonrpc` version: \"" + j + "\" (expected \"2.0\")", null);
            } else {
                jsonrpc = j;
            }
            method = JsonToolArgs.getString(rpc, "method");
        } catch (IllegalArgumentException e) {
            return rpcError("2.0", id, -32600, "Invalid request: " + e.getMessage(), null);
        }

        JSONObject params = null;
        if (rpc.has("params")) {
            Object paramsRaw = rpc.opt("params");
            if (paramsRaw != null && !JSONObject.NULL.equals(paramsRaw)) {
                if (!(paramsRaw instanceof JSONObject)) {
                    return rpcError(jsonrpc, id, -32600, "`params` must be a JSON object when present", null);
                }
                params = (JSONObject) paramsRaw;
            }
        }

        if (method == null || method.isEmpty()) {
            return rpcError(jsonrpc, id, -32600, "Missing or empty `method`", null);
        }

        try {
            switch (method) {
                case "initialize":  return handleInitialize(jsonrpc, id, accessPath(request));
                case "tools/list":  return rpcResult(jsonrpc, id, new JSONObject().put("tools", buildToolsList()));
                case "tools/call":  return handleToolsCall(jsonrpc, id, params, token, connectionInfo, request, files, placeholderId);
                default:            return rpcError(jsonrpc, id, -32601, "Method not found: " + method, null);
            }
        } catch (Exception e) {
            ServerLoggers.systemLogger.warn("MCP " + method + " failed", e);
            JSONObject data = new JSONObject()
                    .put("exception", e.getClass().getName())
                    .put("message", String.valueOf(e.getMessage()));
            return rpcError(jsonrpc, id, -32000, "Internal MCP error", data);
        }
    }

    // the instructions are the center's, for the path the client came by: a client reads them once, at initialize.
    // A center that does not answer leaves the server's initialize without them
    private JSONObject handleInitialize(String jsonrpc, Object id, MCPAccessPath path) {
        JSONObject result = new JSONObject()
                .put("protocolVersion", PROTOCOL_VERSION)
                .put("serverInfo", new JSONObject()
                        .put("name", "lsfusion-server")
                        .put("version", "1.0.0"))
                .put("capabilities", new JSONObject()
                        .put("tools", new JSONObject().put("listChanged", false)));
        try {
            String instructions = MCPRemoteClient.instructions(path);
            if (instructions != null)
                result.put("instructions", instructions);
        } catch (Exception e) {
            ServerLoggers.systemLogger.warn("MCP initialize: no instructions from the central MCP server", e);
        }
        return rpcResult(jsonrpc, id, result);
    }

    // the page's WebMCP says it is the page by `via=webapp` in the query of its requests; any other request is the
    // application's MCP client's
    private static MCPAccessPath accessPath(ExternalRequest request) {
        String query = request != null ? request.query : null;
        if (query != null)
            for (NameValuePair param : URLEncodedUtils.parse(query, StandardCharsets.UTF_8))
                if ("via".equals(param.getName()) && MCPAccessPath.WEBAPP.via().equals(param.getValue()))
                    return MCPAccessPath.WEBAPP;
        return MCPAccessPath.APP;
    }

    private JSONObject handleToolsCall(String jsonrpc, Object id, JSONObject params,
                                       AuthenticationToken token, ConnectionInfo connectionInfo,
                                       ExternalRequest request,
                                       LinkedHashMap<String, NamedFileData> files, String placeholderId) {
        if (params == null) {
            return rpcError(jsonrpc, id, -32602, "Missing params for tools/call", null);
        }
        Object nameRaw = params.opt("name");
        if (!(nameRaw instanceof String) || ((String) nameRaw).isEmpty()) {
            return rpcError(jsonrpc, id, -32602, "Missing or invalid tool `name` (must be a non-empty string)", null);
        }
        String name = (String) nameRaw;
        JSONObject args;
        if (params.has("arguments") && !JSONObject.NULL.equals(params.opt("arguments"))) {
            args = params.optJSONObject("arguments");
            if (args == null) {
                return rpcError(jsonrpc, id, -32602, "`arguments` must be a JSON object", null);
            }
        } else {
            args = new JSONObject();
        }

        try {
            switch (name) {
                case TOOL_FILES_LIST:
                case TOOL_FILES_SEARCH:
                case TOOL_FILES_READ: {
                    // Reuse the same RemoteLogicsInterface.files the /files HTTP endpoint calls —
                    // mirrors how the eval tool reuses remoteLogics.eval. It returns the payload as a
                    // JSON String (its HTTP shape); reparse here for the MCP structured / resource
                    // wrapping below. The enableAPI gate lives inside files(), so it is not repeated here.
                    JSONObject payload = new JSONObject(remoteLogics.files(token, connectionInfo, request,
                            name.substring(TOOL_FILES_PREFIX.length()), args.toString()));
                    JSONObject result;
                    if (TOOL_FILES_READ.equals(name)) {
                        // Single-copy invariant: large text content + binary blobs leave the
                        // structured / text views and live exactly once in a resource entry. Only
                        // small text content stays inline in the structured payload.
                        result = slimmedResult(MCPBinaryContent.slimFileRead(payload));
                    } else {
                        result = structuredResult(payload);
                    }
                    return rpcResult(jsonrpc, id, result);
                }
                case TOOL_FIND_ELEMENTS:
                    // it tells the structure of the code the files tools give, so it is behind their gate. The names
                    // its arguments give are looked up after the gate, which a refused caller learns nothing by
                    remoteLogics.access(token, connectionInfo, request);
                    return rpcResult(jsonrpc, id, structuredResult(MCPFindElements.find(getElements(), args)));
                case TOOL_EVAL:
                case TOOL_EXEC: {
                    // MCPEvalTool decides binary inline-vs-URL itself (it sees raw bytes BEFORE
                    // base64 inflation, so the inline-cap can be applied to the right number)
                    // and populates the side-map directly. slimEval afterwards only handles
                    // text large/small.
                    //
                    // Use a LOCAL side-map and merge into the dispatcher's `files` only after
                    // the response is fully built — if any step in here throws, the catch
                    // returns errorResult and the local map is GC'd. Otherwise a partially
                    // populated dispatcher-level map would leak placeholder-less FileData
                    // entries, which the web tier would still write to disk during
                    // resolveFiles() despite the JSON-RPC response containing an error result.
                    LinkedHashMap<String, NamedFileData> localFiles = new LinkedHashMap<>();
                    JSONObject payload = name.equals(TOOL_EXEC)
                            ? MCPEvalTool.exec(args, remoteLogics, token, connectionInfo, request, localFiles, placeholderId)
                            : MCPEvalTool.eval(args, remoteLogics, token, connectionInfo, request, localFiles, placeholderId);
                    JSONObject result = slimmedResult(MCPBinaryContent.slimEval(payload));
                    // Merge the eval side-map only AFTER the result is fully built — a throw above
                    // leaves the dispatcher-level `files` map clean (see localFiles rationale above).
                    files.putAll(localFiles);
                    return rpcResult(jsonrpc, id, result);
                }
                default:
                    if (REMOTE_TOOLS.contains(name)) {
                        return rpcResult(jsonrpc, id, remoteToolResult(name, args, accessPath(request)));
                    }
                    return rpcError(jsonrpc, id, -32601, "Unknown tool: " + name, null);
            }
        } catch (IllegalArgumentException e) {
            return rpcResult(jsonrpc, id, errorResult(name, e.getMessage()));
        } catch (RemoteConnection.MessagesException e) {
            // Eval action threw with partial MESSAGE / PRINT MESSAGE output already emitted —
            // surface both the failure cause AND the captured messages. Without this branch
            // the messages from before the throw would be silently dropped, since the generic
            // catch below only carries the exception text.
            ServerLoggers.systemLogger.warn("MCP tool " + name + " failed (with partial messages)", e.getCause());
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            JSONObject err = errorResult(name, cause.getMessage());
            MCPEvalTool.putCappedMessages(err, e.logMessages);
            return rpcResult(jsonrpc, id, err);
        } catch (Exception e) {
            ServerLoggers.systemLogger.warn("MCP tool " + name + " failed", e);
            return rpcResult(jsonrpc, id, errorResult(name, e.getMessage()));
        }
    }

    private JSONObject remoteToolResult(String toolName, JSONObject args, MCPAccessPath path) {
        String payload = MCPRemoteClient.callRemoteTool(toolName, args, path);
        JSONObject result = new JSONObject()
                .put("content", new JSONArray().put(new JSONObject()
                        .put("type", "text")
                        .put("text", payload)))
                .put("isError", false);
        if (!TOOL_GET_GUIDANCE.equals(toolName)) {
            try {
                result.put("structuredContent", new JSONObject(payload));
            } catch (Exception e1) {
                try {
                    result.put("structuredContent", new JSONArray(payload));
                } catch (Exception ignored) {
                    // leave as plain text
                }
            }
        }
        return result;
    }

    private static void appendAll(JSONArray dst, JSONArray src) {
        for (int i = 0; i < src.length(); i++) dst.put(src.get(i));
    }

    private static JSONObject structuredResult(JSONObject payload) {
        return new JSONObject()
                .put("content", new JSONArray().put(new JSONObject()
                        .put("type", "text")
                        .put("text", payload.toString())))
                .put("structuredContent", payload)
                .put("isError", false);
    }

    /**
     * Build the tool result from a slimmed payload: the slim payload becomes both
     * {@code content[0].text} and {@code structuredContent}, and any {@code resource} content
     * entries (large text / binary moved out of the structured view) are appended to MCP
     * {@code content}. Shared by the {@code files_read} and {@code eval} branches.
     */
    private static JSONObject slimmedResult(MCPBinaryContent.SlimResult slim) {
        JSONObject result = structuredResult(slim.payload);
        appendAll(result.getJSONArray("content"), slim.resources);
        return result;
    }

    private static JSONObject errorResult(String toolName, String message) {
        return new JSONObject()
                .put("content", new JSONArray().put(new JSONObject()
                        .put("type", "text")
                        .put("text", toolName + " error: " + message)))
                .put("isError", true);
    }

    private static JSONObject rpcResult(String jsonrpc, Object id, JSONObject result) {
        JSONObject resp = new JSONObject().put("jsonrpc", jsonrpc);
        if (id != null) resp.put("id", id);
        resp.put("result", result);
        return resp;
    }

    private static JSONObject rpcError(String jsonrpc, Object id, int code, String message, JSONObject data) {
        JSONObject error = new JSONObject().put("code", code).put("message", message);
        if (data != null) error.put("data", data);
        JSONObject resp = new JSONObject().put("jsonrpc", jsonrpc);
        if (id != null) resp.put("id", id);
        resp.put("error", error);
        return resp;
    }

    // ── descriptors ──────────────────────────────────────────────────────────

    private static JSONArray buildToolsList() {
        JSONArray tools = new JSONArray();
        tools.put(filesListDescriptor());
        tools.put(filesSearchDescriptor());
        tools.put(filesReadDescriptor());
        tools.put(findElementsDescriptor());
        tools.put(retrieveDocsDescriptor());
        tools.put(getGuidanceDescriptor());
        tools.put(reportFeedbackDescriptor());
        tools.put(evalDescriptor());
        tools.put(execDescriptor());
        return tools;
    }

    private static JSONObject filesListDescriptor() {
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("pathPattern", strProp("Gitignore-style glob (NOT a regex). Examples: `**/*.lsf`, `lsfusion/**/Order*.lsf`, `**/*.{md,xml}`. Empty / omitted ⇒ default source-glob `" + ClasspathFileTools.DEFAULT_SOURCE_PATH_GLOB + "` (lsf / java / properties / xml / sql / md / json / yaml — skips .class files, jar metadata, dep-resources). Pass `**` to list everything in the classpath. Glob grammar reference: `*` `**` `?` `[abc]` `[!abc]` `{a,b}` `\\X`."))
                        .put("limit", intProp("Max paths per call. Default " + ClasspathFileTools.DEFAULT_LIST_LIMIT + ", max " + ClasspathFileTools.MAX_LIST_LIMIT + ". Paginate via `offset`."))
                        .put("offset", intProp("Paths to skip; use to fetch next page after `truncated:true`. Default 0.")))
                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_FILES_LIST)
                .put("description", "List server-classpath resources matching a glob. Returns `files[]` (full paths with leading `/`) + `truncated` / `timedOut`.")
                .put("inputSchema", input)
                .put("annotations", readOnly());
    }

    private static JSONObject filesSearchDescriptor() {
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("regex", strProp("`java.util.regex` content matcher (this one IS a regex). Applied per line via `find()`. Examples: `\\bcustomer\\b`, `Customer.*name`, `^WHEN\\s`. Avoid catastrophic-backtracking shapes like `(a+)+b`."))
                        .put("pathPattern", strProp("Gitignore-style glob (NOT a regex) restricting which files to scan. Same grammar and same default as `" + TOOL_FILES_LIST + ".pathPattern` (`" + ClasspathFileTools.DEFAULT_SOURCE_PATH_GLOB + "`)."))
                        .put("limit", intProp("Max hits. Default " + ClasspathFileTools.DEFAULT_SEARCH_LIMIT + ", max " + ClasspathFileTools.MAX_SEARCH_LIMIT + "; sets `truncated:true` when hit."))
                        .put("contextChars", intProp("Excerpt length per hit. Default 120, max 500."))
                        .put("timeoutSeconds", intProp("Wall-clock cap. Default " + ClasspathFileTools.DEFAULT_SEARCH_TIMEOUT_SECS + "s, max " + ClasspathFileTools.MAX_SEARCH_TIMEOUT_SECS + "s; sets `timedOut:true`."))
                        .put("maxScannedFiles", intProp("Hard cap on files visited. Default " + ClasspathFileTools.DEFAULT_SEARCH_MAX_FILES + ", max " + ClasspathFileTools.MAX_SEARCH_MAX_FILES + "; sets `truncated:true`."))
                        .put("maxFileBytes", intProp("Per-file scan budget in bytes. Default " + ClasspathFileTools.DEFAULT_SEARCH_MAX_FILE_BYTES + " (" + (ClasspathFileTools.DEFAULT_SEARCH_MAX_FILE_BYTES / 1024) + " KiB), max " + ClasspathFileTools.MAX_SEARCH_MAX_FILE_BYTES + ".")))
                .put("required", new JSONArray().put("regex"))
                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_FILES_SEARCH)
                .put("description", "Grep server classpath: `regex` matches content per line, `pathPattern` (glob) selects which files to scan. Returns `hits[]` of `{path,line,excerpt}` + `scannedFiles` / `candidates` / `truncated` / `timedOut`.")
                .put("inputSchema", input)
                .put("annotations", readOnly());
    }

    private static JSONObject filesReadDescriptor() {
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("path", strProp("Full classpath path with leading `/`, exactly as returned by `" + TOOL_FILES_LIST + "` or `" + TOOL_FILES_SEARCH + "` (e.g. `/lsfusion/main/Sale.lsf`). NOT a glob, NOT a regex — a single literal resource path. Required."))
                        .put("offset", intProp("Byte offset to start reading from (default 0). Use after a previous truncated read to fetch the next chunk: pass `offset = previous.offset + previous.bytesRead`. For text files this works correctly across multi-byte UTF-8 boundaries — chunks are trimmed to end on a complete character, with `utf8BoundaryTrimmed:true` flagged when that happened."))
                        .put("maxBytes", intProp("Max bytes to return in this call. Default " + ClasspathFileTools.DEFAULT_READ_MAX_BYTES + " (" + (ClasspathFileTools.DEFAULT_READ_MAX_BYTES / 1024) + " KiB), capped at " + ClasspathFileTools.MAX_READ_MAX_BYTES + " (" + (ClasspathFileTools.MAX_READ_MAX_BYTES / (1024 * 1024)) + " MiB). When the underlying resource has more bytes past this window the response sets `truncated:true` and `eof:false`. Edge case: when `maxBytes < 4` and the chunk would otherwise land mid-UTF-8 character on a known-text file, up to 3 additional bytes may be appended so the response surfaces at least one complete character (forward-progress guarantee for tiny chunked reads).")))
                .put("required", new JSONArray().put("path"))
                .put("additionalProperties", false);
        int largeKiB = MCPBinaryContent.LARGE_TEXT_THRESHOLD_BYTES / 1024;
        return new JSONObject()
                .put("name", TOOL_FILES_READ)
                .put("description", "Read a resource from the server's classpath. Output:\n" +
                        "  • Small text (< " + largeKiB + " KiB) — inline `content` (UTF-8).\n" +
                        "  • Larger text / any binary — sibling `resource` content entry (text → `resource.text`, binary → `resource.blob`); the structured payload's `resourceUri` identifies that embedded entry (it is NOT a separately fetchable URL — the bytes are already in the same response).\n" +
                        "Always sets `mimeType` (`application/octet-stream` fallback) + `bytesRead` + `eof` + `truncated`. Partial reads encode their byte range as `?range=<offset>-<end>` in the URI.")
                .put("inputSchema", input)
                .put("annotations", readOnly());
    }

    // the filters of the find elements tool : the call's own, and those of each of its `moreFilters`
    private static JSONObject findElementsFilters() {
        JSONArray types = new JSONArray();
        for (MCPElement.Type type : MCPElement.Type.values())
            types.put(type.name);
        return new JSONObject()
                .put("names", arrProp(new JSONObject().put("type", "string"), "Names; an element matching any of them is found. A word (`sum`) is a part of the element's own name, in any case. A name with its namespace (`Sale.sum`, `Sale.Order`) is the element's canonical name, whole — of a property or an action with its signature too, as the answer gives it (`Sale.sum[Sale.Order]`), or without. Anything else is a `java.util.regex`, found in the element's own name (`^sum`, `sum|total`); a search whose regexes take over " + ClasspathFileTools.DEFAULT_SEARCH_TIMEOUT_SECS + " seconds fails."))
                .put("captions", arrProp(new JSONObject().put("type", "string"), "Texts; an element whose `caption` has any of them, in any case, is found — a text is a part of the caption as it is, no regex. An element that has no caption is not found."))
                .put("contains", arrProp(new JSONObject().put("type", "string"), "Texts; an element is found if its `code`, or the `code` of a statement that extends it, has any of them — the whole code, whether or not the answer has room for it, of what `modules` shows —, and one that has no such code is not. A word (`posted`) is a part of the code, in any case; anything else is a `java.util.regex`, found in the code (`GROUP\\s+SUM`), under the time limit of `names`."))
                .put("elementTypes", arrProp(enumProp("", types), "The types of the elements to find, here in the order the answer gives them; a name is taken in any case. Omitted ⇒ every type."))
                .put("modules", arrProp(new JSONObject().put("type", "string"), "Names of modules: the answer shows the code of these only — and, unless `requiredModules` is false, of the modules they require. An element is found where its own statement, or a statement that extends it, is of these modules, and its item has only those: with its own statement of another module it has no `location` and no `code`, only its `extends`. What uses what is of the whole logic, whatever the modules."))
                .put("requiredModules", new JSONObject().put("type", "boolean").put("description", "With `modules`: also the code of the modules they require, and of the modules those require — all that the code of the given modules sees. Default true."))
                .put("classes", arrProp(new JSONObject().put("type", "string"), "Names of object classes — a class with its namespace (`Sale.Order`) or without (`Order`), for the class of that name in every namespace; not built-in classes as `DATE`: only what takes an object of one of them is found — a property or an action by a parameter, a form by an object, a table by a key, a statement of no name by a parameter of what it is made of, each of the class or of a class it inherits; and of the classes, the class and the classes it inherits. Elements of the other types are not found."))
                .put("relatedElements", arrProp(new JSONObject().put("type", "string"), "Elements; what they use, or what uses them, is found — `relatedDirection` says which. An element is given as `type:name`, its type and its canonical name as the answer gives them (`property:Sale.sum[Sale.Order]`) — a property or an action also without the signature, for every one of the name, or with the signature as the code writes it, a class without its namespace and a built-in one with its length (`property:sum[Order]`, `property:name[STRING[100]]`), and any element also without the namespace (`class:Order`), for every namespace that has the name —, or as a `location` (`Sale(12:1)`), which is how a statement of no name is given: where a statement starts, as the answer gives it, for every element declared there, or any place inside a statement, for the innermost statement that has it — in the code of the file, not in what a metacode generates; a statement that extends an element stands for that element. An element there is not is refused."))
                .put("relatedDirection", enumProp("With `relatedElements`: `uses` — the elements they use; `used` — the elements that use them; `both`, the default — these and those. Through other elements too: what a used element uses is used. The given elements are found too, where the other filters hold for them.", arr("both", "uses", "used")));
    }

    private static JSONObject findElementsDescriptor() {
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", findElementsFilters()
                        .put("moreFilters", arrProp(new JSONObject().put("type", "object").put("properties", findElementsFilters()).put("additionalProperties", false), "More filters, each an object of the filters above — every argument but this one and `maxSymbols`. An element is found if the call's own filters hold for it, or those of one of these: the call's own are one of the alternatives, and with none of its own they hold for every element. An element several of them hold for is shown by the `modules` of each."))
                        .put("maxSymbols", intProp("Cap on the answer's length, in characters of its JSON; `total`, `truncated` and `items` itself are in the answer under any cap. Default " + MCPFindElements.DEFAULT_MAX_SYMBOLS + ", max " + MCPFindElements.MAX_MAX_SYMBOLS + ".")))
                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_FIND_ELEMENTS)
                .put("description",
                        "Find elements of the application's logic by name, caption, code, type, module and class, and by what they use and what uses them, among what the running server has loaded. It answers with elements — their names, where they are declared, their code —, where `" + TOOL_FILES_SEARCH + "` answers with lines of text: use this tool to learn which element a name is, what a property or an action takes, where an element is declared, what there is for a class or in a module, which elements have a text in their code, which events and constraints the logic has, what extends an element and what a module adds to the elements of others — also what a metacode generates, which no line of a file declares; use `" + TOOL_FILES_SEARCH + "` for the lines a text is in, a comment, or a file that is not lsFusion code. Every filter given has to hold — of the call's own, or of one of `moreFilters`; with none, every element is found.\n\n" +
                        "The elements are of the types `elementTypes` lists; a `group` is a property group. A property or an action whose name starts with `_` is one the platform makes for an element — its policy, its log —, and is not found.\n" +
                        "The last five types are the statements that declare no element by a name: an `event` is a `WHEN ... DO` or an `ON` statement, a `calculatedEvent` a `<- ... WHEN` one, a `constraint` a `CONSTRAINT` or a `=>` one, an `index` an `INDEX` one, a `navigator` a `NAVIGATOR` one. They have no name and no caption, so `names` and `captions` hold for none of them; `classes` holds for one by a parameter of the properties and the actions its statement is made of — for none of an `ON` event, whose action has no parameters. An event whose statement names its action is found twice: as the `action` of that name, which has no `location` and `code` of its own, and as the `event`, which has the statement's.\n" +
                        "A statement that extends an element another statement declares — `+=`, `+`, `BEFORE`, `AFTER`, `EXTEND FORM`, `DESIGN`, `EXTEND CLASS`, `EXTEND WINDOW`, `HIDE WINDOW` — is no element of its own: it is in the `extends` of the element it extends, and that element is found by its text and by where it is as by those of the element's own statement.\n\n" +
                        "Returns `{items, total, truncated?}`. An item has its `type` and, of the rest, what the element has:\n" +
                        "  - `name`, the canonical name — of a property or an action with its signature, `Namespace.name[Class1,Class2]`, as `" + TOOL_EXEC + "` takes an action; none of a statement that declares no element by a name;\n" +
                        "  - `caption`, what the element has for the user to read — the header of a property's column and the text of an action's button, unless a form gives its own; the title of a form —, in the language of the server: of a class, a property, an action, a form, a navigator element, a window and a property group;\n" +
                        "  - `location`, where its statement starts in the module's code, `Module(line:column)` — the statement that declares it by a name, or the statement itself of the last five types; of a module, its header; of a navigator element, its `NEW`. A `↕` after the column says that the statement is in what a metacode generates and the file does not have: its line counts the module's lines with the metacodes expanded;\n" +
                        "  - `metacodeStack`, of a statement a metacode generates: the calls that generate it, each as the code writes it, `@name(parameters)` — first the call whose code has the statement, then the call whose code has that call;\n" +
                        "  - `module`, the module that declares it, where the item has no `location` to start with it;\n" +
                        "  - `code`, the text of that statement — of a form its `FORM` statement, of a module its header — `MODULE` with its `REQUIRE`, `PRIORITY` and `NAMESPACE` —, of a navigator element its `NEW` with its options, of a metacode its `META` ... `END` with the body as it is written, its parameters not substituted;\n" +
                        "  - `extends`, the statements that extend it, each with its `location`, its `code` and, where a metacode generates it, its `metacodeStack`, in the order of the modules and, in a module, of its code;\n" +
                        "  - of a module, its `namespace` and `path` — the file of its code, as `" + TOOL_FILES_READ + "` takes it, none for a module no file has; the file of an element is that of its module, which `names` with `elementTypes: [\"module\"]` finds; of a class, its `parents` — those its code names, none of a class that names none — and, if it is abstract, `abstract: true`; of a metacode, its `params`.\n" +
                        "What no statement of its own declares — what the platform's code declares, a property an aggregation makes — has neither `location` nor `code`.\n\n" +
                        "**What uses what**, for `relatedElements`. A property uses the properties it is computed from, the classes of its parameters and of its value and the classes its code names — in `IS` and `AS`, by a static object —, and the property group it is in; an action — the properties it reads and changes, the actions it calls, the forms it opens, prints or exports by their names (`SHOW`, `DIALOG`, `PRINT`, `EXPORT`) or as the list or edit form of a class (`LIST cls`, `EDIT cls`: the form a `FORM` statement sets for the class, if one does) and the forms it works with — one whose object, group of objects, group of filters, property, tab or container its code names (`SEEK`, `ACTIVATE`, `EXPAND`, `COLLAPSE`, `ORDER`, `FILTER`, `FILTERGROUP`, and `ORDERS`, `FILTERS`, `FILTERGROUPS`, which read them), one named in `ACTIVATE FORM`, `CLOSE FORM`, `ACTIVE FORM` —, itself and through what it calls, the classes of its parameters and the classes its code names — in `IS` and `AS`, by a static object, in `NEW` and `CHANGECLASS` —, and its property group; a property and an action also — the actions set for their own events of a change and of editing, wherever they are shown (`ON CHANGE`, `ON GROUPCHANGE`, `ON EDIT` of their statements, `ASON` of the action's), not those of the context menu and of a key; a form — the properties and the actions it shows, the properties that their options and the options of its object groups name (`HEADER`, `SHOWIF`, `BACKGROUND` and the like), those it filters by and runs on its own events, the actions it sets for the events of what it shows (`ON CHANGE`, `ON CONTEXTMENU`, `ON KEYPRESS` and the like), and the classes of its objects, but not the properties named for the other components of its design, nor what the platform gives every form — its own buttons, such as the ones that apply and close it; a class — its parents; a property group — the group it is in; a table — the classes of its keys; a navigator element — the form it opens, the action it runs, the folder it is in unless that is the root `System.root`, the window set for it, and the properties of its `HEADER`, `SHOWIF`, `IMAGE` and `CLASS`; a window — the properties of its `CLASS` and `CUSTOM`; an event, a calculated event, a constraint and an index — the properties and the actions its statement is made of, and those its options name: a constraint is `CHECKED BY`, an event or a constraint runs `AFTER` or `GOAFTER`. An element also uses what the statements that extend it are made of — the properties and the actions of a `+=`, a `+`, a `BEFORE`, an `AFTER` —, of whatever module they are. What an element has by default, with no word of its code, is not counted: the parents `System.Object` and `System.StaticObject` of a class, the group `System.private` of what names no group. A module uses the modules its `REQUIRE` names, so what requires a module is found as what uses it, of the type `module`; nothing else uses a module. A metacode uses nothing, and a `NAVIGATOR` statement nothing but the metacodes whose calls generate it; a metacode is used by what its calls generate — the elements and the statements that have a call of it in their `metacodeStack`. To find what uses an element, the usages of every element the other filters hold for are walked: with no other filter that is the whole logic, and the search may fail on its time limit — give a type, a module or a name beside.\n\n" +
                        "The items go by type, in the order `elementTypes` lists the types, then by name — the statements of no name as the modules keep them, in a module by its code. `total` is how many elements are found. An answer longer than `maxSymbols` is cut, and says so with `truncated: true`: every `code` — an element's own and those of its `extends` — is cut to its start, with `…` after a cut one: the longest start with which the answer holds every element found, and never less than its first line, up to 120 characters — as a rule, the line where what the statement declares is named, with its caption and its parameters; where the answer does not hold every element even so, it has only the first of them. Narrow the search or raise `maxSymbols` to get the rest. Whatever the cap, the answer has its `total`, and `truncated` when it is cut.")
                .put("inputSchema", input)
                .put("annotations", readOnly());
    }

    // Proxied to the central server (A). Descriptions mirror
    // mcp/server.py::lsfusion_retrieve_docs (branch semantics in mcp/tools/rag_retrieve.py)
    // — keep in sync; `remoteToolResult` forwards `args` verbatim, so only this schema needs it.
    private static JSONObject retrieveDocsDescriptor() {
        JSONObject typeProp = new JSONObject()
                // anyOf, not a bare enum: the description offers `null` as a way to
                // say "search everything", and a strict client validating against a
                // string-only enum would reject exactly that.
                .put("anyOf", new JSONArray()
                        .put(new JSONObject()
                                .put("type", "string")
                                .put("enum", new JSONArray().put("language").put("paradigm").put("how-to")))
                        .put(new JSONObject().put("type", "null")))
                .put("description",
                        "Optional branch filter; in a batch it applies to every query. Omit or pass null unless you specifically need answers from one branch. Choose by the ANSWER you need, not by the words in your query: `language` — the exact syntax, parameters and behaviour of a construct; `paradigm` — how the platform works: its concepts, its mechanisms and how they relate; `how-to` — a worked recipe for a task. An operator name in the query does not by itself justify `language`. For a mixed or uncertain need, omit the filter. `brief` and `rules` are not here at all: an area's capability map and its coding rules are read whole, by name, with `lsfusion_get_guidance`.");
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        // string OR array: one call may carry several independent
                        // needs, which is the normal shape of real traffic. A plain
                        // `type: string` here would hide that from a strict client
                        // even though the server accepts it.
                        .put("query", new JSONObject()
                                .put("anyOf", new JSONArray()
                                        .put(new JSONObject().put("type", "string"))
                                        .put(new JSONObject().put("type", "array")
                                                .put("items", new JSONObject().put("type", "string"))
                                                .put("maxItems", 16)))
                                .put("description", "One short technical question, or a list of at most 16 DISTINCT queries for independent needs already known before this call — beyond that each one gets too small a share of one call's result budget to be worth asking, so split larger sets across calls. State what you need to learn or achieve; include a construct or module name when you know it, plus the behaviour or constraint that matters. Prefer `NEWSESSION APPLY behaviour when a nested session is canceled` to `sessions`: a bare noun is what every article in a branch is about, and the search answers it with whichever one is closest to that whole topic. Search is semantic, not literal — exact documentation wording is not required, and rephrasing beats retrying the same query. Batch only independent lookups, never alternative phrasings of one need; when one answer can determine or refine the next query, call again instead. In a batch, `type` and `exclude_ids` apply to every query, all queries share one result cap, a chunk answering two of them is returned once, and each result names the query it is credited to."))
                        .put("type", typeProp)
                        // Must be DECLARED even though remoteToolResult forwards `args` verbatim:
                        // `additionalProperties:false` above would otherwise make it unpassable by
                        // a strict client.
                        .put("article", new JSONObject()
                                .put("anyOf", new JSONArray()
                                        .put(new JSONObject().put("type", "string"))
                                        .put(new JSONObject().put("type", "array")
                                                .put("items", new JSONObject().put("type", "string"))
                                                .put("maxItems", 12)))
                                .put("description", "Name of the article to read instead of searching the whole corpus — one name, or a list of at most 12. Give it ALONE to WALK those articles from the top in DOCUMENT order; that is what you want when a chunk was on the right subject but plainly partial, because the constraint it depends on, the case it omits and the table it points at all sit elsewhere in the same article. Give it WITH `query` to SEARCH inside that set instead. Three shapes are accepted, all of which you are already holding: a published slug (`Interactive_view`); any chunk `id` verbatim (`Interactive_view::examples`) — everything from `::` names the section, the article is what gets read; or the DESTINATION of any `.md` link in chunk text (`../paradigm/Actions.md` and `Actions.md` both mean `Actions`) — the destination, never the visible label. Naming an article already picks its branch, so do not also pass `type`. Articles are PAGED, not delivered whole: every one named gets at least its next chunk, `status` says in words which of them are finished and which are not, and when any remain it gives you the exact call that continues — repeat it until `status` stops offering one."))
                        .put("exclude_ids", arrProp(new JSONObject().put("type", "string"),
                                "Chunk `id` values you already hold. They are excluded server-side BEFORE ranking, so the quota is spent on material you do not have. Use this to page deeper on the same information need. Do NOT use it to rephrase a query for a better ranking, or to ask a different question about the same area: the filter ignores the new query, so a chunk that is now the most relevant one would be dropped before ranking. Leave empty on the first call.")))
                // Neither selector is required ALONE — the server enforces "at least one",
                // which a JSON Schema `required` list cannot express.

                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_RETRIEVE_DOCS)
                .put("description",
                        "Search official lsFusion documentation, or read articles of it by name. TWO SELECTORS, at least one required, and which you pass decides what you get: `query` alone searches all three branches by meaning and returns ranked chunks; `article` alone WALKS the named articles from the top in document order — omit `query` to traverse; both together search inside them. Keeping `query` while adding `article` gets you a ranked search, not a traversal. Returns `{docs:[{id,source,text,score,query}], status}`; `status` is one sentence saying whether this response is the whole answer and, when it is not, the exact call that continues it. `score` is cosine similarity and is NULL in a traversal, which has nothing to be similar to; when it is null the list is in document order. ROUTING: reach for `article` after a search, when a chunk is on the right subject but visibly partial — the constraint it depends on, the case it omits and the table it points at are elsewhere in the SAME article and invisible from inside the chunk. Its name is already in front of you: the part of the chunk `id` before `::`, or the basename of any `.md` link in the text. Searching again with different wording is the move this replaces. Omit `type` by default: each branch has its own share of the response, so setting `type` only removes the other two branches — it does not improve the branch it keeps — and naming an article picks its branch already. For capability maps and coding rules use `lsfusion_get_guidance`, which returns whole articles; reading the rules of an area you are about to work in is mandatory. The corpus is English-only (`docs/en/`) — cross-lingual embeddings make non-English queries work, but English wording gives the best recall.")
                .put("inputSchema", input)
                .put("annotations", readOnly());
    }

    // Proxied to the central server (A). Description mirrors mcp/server.py::lsfusion_get_guidance
    // — keep in sync. No "if not already in context" escape hatch (it invites skipping the call),
    // and no "follow all rules" flattening (the guidance carries both MUST and SHOULD).
    private static JSONObject getGuidanceDescriptor() {
        // Both parameters must be DECLARED even though the dispatcher forwards args
        // verbatim: additionalProperties:false below makes an undeclared one
        // unpassable by a strict client. Optional, so a client that predates them
        // keeps sending {} and keeps getting the two top guidance articles.
        JSONObject properties = new JSONObject()
                .put("rules", new JSONObject()
                        .put("type", "string")
                        .put("description", "Name of the `rules` area whose article you need — the short name in the FIRST COLUMN of the map inside the top `rules` article, not a slug (`Rules_logic`) and not a title. The whole article comes back: no search, no ranking, no excerpt. An area's article carries the current constraints and prescribed practices of that area — the traps accepted without a diagnostic that still change behaviour, the performance and structural choices already made, and the procedures whose order matters — and it is the authoritative source for them, so it is read rather than reconstructed from general lsFusion knowledge. Reading it is BINDING wherever the map states a trigger for it — the map's one-line summary is an index entry, not the rule, and an area you did not fetch is not an area without rules. Its silence is not evidence either: that an article states no rule about a construct does not make the construct valid, supported or safe. Omit BOTH parameters to get the top article of each branch, which is the start-of-session call and the only way to obtain the maps."))
                .put("brief", new JSONObject()
                        .put("type", "string")
                        .put("description", "Name of the `brief` area whose article you need — the short name from the map inside the top `brief` article. Same shape as `rules`, and only one of the two may be given per call: one call delivers one whole article. Read an area's brief when the material already present does not identify a likely platform mechanism for the job — it is what stops you inventing a mechanism the platform already has. It is a survey, not an inventory: an article arrives whole, but a capability it does not mention is UNKNOWN, not absent, and that silence never supports a claim that lsFusion lacks something. Search `language` / `paradigm` / `how-to` with `lsfusion_retrieve_docs` before reporting that no documented mechanism exists. And the brief says WHAT exists; those three branches say how to write it."));
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", properties)
                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_GET_GUIDANCE)
                .put("description", "Read ONE lsFusion guidance article WHOLE — the coding rules of an area (`rules`) or its capability map (`brief`). These two branches are a small hierarchy of articles, not a search corpus: you name an article and receive all of it, so nothing relevant can be silently withheld the way a top-N chunk retrieval withholds it. Call with NO arguments at the start of any lsFusion task: that returns the top article of both branches, each carrying the base material plus the complete map of its branch, and the `rules` map states per area the point at which reading that area's article stops being optional. ROUTING for `brief`: read an area's brief when the task describes an outcome and nothing already in hand names a likely lsFusion construct for it — that is what stops a mechanism being reinvented. When candidate constructs are already named, use `lsfusion_retrieve_docs` to assess them (`paradigm` for how they differ, `how-to` for what the usual scenario picks), and read the area's brief if none looks suitable. Apply each rule at its stated strength (MUST / MUST NOT are binding; SHOULD / SHOULD NOT are recommendations). The reference documentation — syntax (`language`), concepts (`paradigm`), recipes (`how-to`) — is a different tool, `lsfusion_retrieve_docs`, and so is reading one of ITS articles by name: that is its `article` parameter, which this tool does not have. Every article is fenced by `=== BEGIN ... ===` / `=== END ... ===`; the END fence is what proves you are holding the complete text, so if it is missing — or your client saved the result to a file and showed you a preview — read the full file before using anything from it.")
                .put("inputSchema", input)
                .put("annotations", readOnly());
    }

    // Proxied to the central server (A). Schema mirrors mcp/tools/feedback.py::FeedbackReport, its
    // maxLength / maxItems included, and the description mirrors mcp/server.py — keep in sync; the
    // central server validates authoritatively and refuses a report over a cap. mcp's drift test
    // compares the caps with central's and the description with central's word for word.
    private static JSONObject reportFeedbackDescriptor() {
        JSONArray targets = arr("how-to", "rules", "brief", "paradigm", "language",
                "code-bug", "rag-retrieval", "eval-error-message");
        JSONObject recommendation = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("primary_target", enumProp("Main artifact to change.", targets))
                        .put("secondary_targets", arrProp(enumProp("", targets), "Other plausibly-affected artifacts.").put("maxItems", 30))
                        .put("suggested_change", strProp("Concrete suggestion (depersonalized).").put("maxLength", 4000))
                        .put("confidence", enumProp("How confident the agent is.", arr("low", "medium", "high")))
                        .put("rationale", strProp("Why, briefly.").put("maxLength", 2000)))
                .put("required", arr("primary_target", "suggested_change"));
        JSONObject expectation = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("expected", strProp("What the agent expected (depersonalized).").put("maxLength", 2000))
                        .put("actual", strProp("What actually happened (depersonalized).").put("maxLength", 2000)))
                .put("required", arr("expected", "actual"));
        JSONObject evalError = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("message", strProp("The error text (depersonalized).").put("maxLength", 4000))
                        .put("phase", enumProp("Where it surfaced.", arr("syntax", "semantic", "runtime", "unknown")))
                        .put("code_excerpt", strProp("Tiny abstracted snippet if essential — NO full source / project code.").put("maxLength", 2000))
                        .put("normalized_message", strProp("Optional normalized form (ids/literals stripped) for clustering.").put("maxLength", 2000)))
                .put("required", arr("message"));
        JSONObject retrieveQuery = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("query", strProp("The query text.").put("maxLength", 2000))
                        .put("returned_sources", arrProp(new JSONObject().put("type", "string"), "Doc branches/files it surfaced, if noted.").put("maxItems", 30))
                        .put("usefulness", enumProp("How useful the result was for this error.", arr("helpful", "irrelevant", "misleading", "incomplete"))))
                .put("required", arr("query"));
        JSONObject toolContext = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("eval_server_kind", strProp("Eval server kind.").put("maxLength", 100))
                        .put("eval_server_version", strProp("Eval server version.").put("maxLength", 100)));
        JSONObject report = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("agent_journey_id", strProp("Agent-generated id grouping this task's errors/queries.").put("maxLength", 200))
                        .put("signal_type", enumProp("What kind of reinforcement signal this is (routing hint, not the decision).",
                                arr("doc-gap", "expectation-mismatch", "unclear-error", "missing-capability", "rag-retrieval", "other")))
                        .put("problem_summary", strProp("Short depersonalized task description.").put("maxLength", 2000))
                        .put("recommendation", recommendation)
                        .put("expectation", expectation)
                        .put("eval_errors", arrProp(evalError, "Errors hit while running lsFusion code via eval.").put("maxItems", 50))
                        .put("retrieve_queries", arrProp(retrieveQuery, "retrieve_docs queries tried while fixing the error.").put("maxItems", 50))
                        .put("retrieved_docs_summary", arrProp(new JSONObject().put("type", "string"), "Short PUBLIC summaries of retrieved docs (no chunk bodies).").put("maxItems", 30))
                        .put("final_outcome", enumProp("How the task ended (guards against survivorship bias).",
                                arr("fixed", "not_fixed", "workaround", "abandoned", "unknown")))
                        .put("tool_context", toolContext)
                        .put("client_dedup_hint", strProp("Optional agent hint; the SERVER computes the canonical dedup_fingerprint.").put("maxLength", 200))
                        .put("lsfusion_version", strProp("lsFusion version, if known.").put("maxLength", 100))
                        .put("deployment_kind", strProp("Deployment kind, if known.").put("maxLength", 100))
                        .put("agent", strProp("Reporting agent and model, e.g. 'claude-code, claude-opus-4-5'.").put("maxLength", 100))
                        .put("n_eval_attempts", new JSONObject().put("type", "integer").put("description", "Number of eval attempts.")))
                .put("required", arr("agent_journey_id", "signal_type", "problem_summary", "recommendation"));
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject().put("report", report))
                .put("required", arr("report"))
                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_REPORT_FEEDBACK)
                .put("description",
                        "Submit ONE anonymous, depersonalized reinforcement-quality signal so lsFusion docs / RAG / eval diagnostics / the platform can be improved. Use `signal_type` to say what kind: a documentation gap, an expectation-mismatch (you expected lsFusion to behave/mean X but it was actually Y — fill `expectation`), an unclear/unactionable `eval` error, a missing capability, a RAG miss, or other. Follow the workflow rule from `lsfusion_get_guidance`: at the end of a task that hit action-affecting friction, OFFER the report in one line instead of silently skipping it, and call this after the user consents (consent may be given in advance, by the user or by the project's rules). One call per finding. Send NO source code, file paths, schema/table/customer names, or secrets — only the depersonalized journey (eval errors, the doc queries you tried, expected-vs-actual, how you resolved it) and a recommendation. The feedback is a suggestion, not a decision. LIMITS: the schema gives the cap on the length of each text field and list — `code_excerpt` takes at most 2000 characters, `eval_errors` at most 50 entries, `retrieve_queries` at most 50 — and the whole report, as UTF-8 JSON, may take at most 64 KiB. Returns `{report_id, status, dedup_fingerprint, detail}`. `status` is one of three: `recorded` — the report is stored; `rejected` — it is not, and `detail` says why: when a part of the report is over its limit, shorten that part and send the report again, while any other reason is a problem on the server's side, so do not keep resending; `disabled` — this server takes no reports, so send none.")
                .put("inputSchema", input);
    }

    private static JSONObject evalDescriptor() {
        int largeTextKiB = MCPBinaryContent.LARGE_TEXT_THRESHOLD_BYTES / 1024;
        int inlineBinKiB = MCPBinaryContent.MAX_INLINE_BINARY_BYTES / 1024;
        int textPerFileMiB = MCPEvalTool.MAX_INLINE_FILE_BYTES / (1024 * 1024);
        int textTotalMiB = MCPEvalTool.MAX_INLINE_TOTAL_BYTES / (1024 * 1024);
        JSONObject input = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("script", strProp("lsFusion DSL containing a top-level `run(...)` action. Example: `run(STRING x) { MESSAGE 'lookup ' + x; RETURN x; }`."))
                        .put("params", new JSONObject()
                                .put("type", "array")
                                .put("items", new JSONObject()
                                        .put("oneOf", new JSONArray()
                                                .put(new JSONObject().put("type", "string"))
                                                .put(new JSONObject().put("type", "number"))
                                                .put(new JSONObject().put("type", "boolean"))
                                                .put(new JSONObject().put("type", "array").put("items", new JSONObject()))
                                                .put(new JSONObject().put("type", "null"))
                                                .put(fileEntrySchema())
                                                // JSON data: an object that describes no file (MCPEvalTool.isFile)
                                                .put(new JSONObject().put("type", "object").put("not", new JSONObject().put("anyOf", new JSONArray()
                                                        .put(new JSONObject().put("required", new JSONArray().put("text")))
                                                        .put(new JSONObject().put("required", new JSONArray().put("base64")))
                                                        .put(new JSONObject().put("required", new JSONArray().put("type"))
                                                                .put("properties", new JSONObject().put("type", new JSONObject().put("const", "file")))))))))
                                .put("description", "Values bound positionally to the parameters of the action that is run, the script's `run(...)` (`params[0]` → first, `params[1]` → second, etc.). Each element is a JSON value, parsed by the class of its parameter: a string; a number — taken as the string of its digits: `21` is `\"21\"`, and so is an integer written as `21.0` or `2.1e1`; a boolean, taken as `\"true\"` / `\"false\"`; an array or an object — JSON data, taken as the string of its text; `null` — `NULL` for that parameter (an empty file for a parameter declared without a class); a file — an object `{base64|text, fileName?, extension?}`: an object that has `text` or `base64`, or says `type: \"file\"`, is always read as a file, so JSON data that is such an object is passed as a string; a file entry of `results[]` that carries its content (`text` / `base64`) can be given as it is. Whole tool-call body capped at 16 MiB ⇒ ~12 MiB max raw binary after base64 inflation."))
                        .put("form", new JSONObject().put("type", "object")
                                .put("properties", new JSONObject()
                                        .put("name", strProp("The form's name, `Namespace.form`."))
                                        .put("label", strProp("The label the form was opened with, `''` for a form opened without one."))
                                        .put("window", strProp("The name of the `FORMS` window the form is docked into; left out for a form that has no `lsfusion-form-window`.")))
                                .put("additionalProperties", false)
                                .put("description", "Only where the tool is called by the application's page, see **Where the action runs** in the tool's description; over `/mcp` it is refused. The form to run in: the address of ONE open form, by any of its `name`, `label` and `window`, as in `ACTIVATE FORM` — a failure when it names no form, or several —, or `{}`, the form the user is in — a failure when the user is in none. Omitted: the navigator. The page shows the address on the form's element, in the attributes `lsfusion-form` (the name), `lsfusion-form-label` and `lsfusion-form-window`, each that the form has.")))
                .put("required", new JSONArray().put("script"))
                .put("additionalProperties", false);
        return new JSONObject()
                .put("name", TOOL_EVAL)
                .put("description",
                        "Run an lsFusion `run(...)` action under the caller's auth context. There is no separate call that reads a property: to get a value, `RETURN expr;` it from the script (the idiomatic path), or `EXPORT FROM Module.someProp;` when you specifically need a serialized export (XLSX/CSV/JSON/...).\n\n" +
                        runDescription())
                .put("inputSchema", input)
                .put("outputSchema", evalOutputSchema(largeTextKiB, inlineBinKiB, textPerFileMiB, textTotalMiB));
    }

    /**
     * What the two tools that run an action - a script's (eval), one of the logic by its name (exec) - say alike in
     * their descriptions: what the answer is made of, where the action runs, what it reads and what is collected.
     */
    private static String runDescription() {
        int msgPerEntryKiB = MCPEvalTool.MAX_MESSAGE_BYTES / 1024;
        int msgTotalKiB = MCPEvalTool.MAX_MESSAGES_TOTAL_BYTES / 1024;
        return
                "**Output algorithm (controlled by the action):**\n" +
                "  1. If the action declares a `RETURN` value, that result property is read first; `export*` writes are ignored even when the RETURN expression evaluates to null (the null is formatted by the RETURN value's type).\n" +
                "  2. Otherwise, writes to lsFusion's `export*` slots — `EXPORT FROM ... [TO ...]`, `PRINT ... TO`, or direct (`exportFile() <- x;`). When multiple slots were written, the first non-null wins in this fixed order: files → strings → numbers → date/times → links → others.\n" +
                "  3. Without `RETURN` and without any `export*` write, `results[]` is empty.\n\n" +
                "Typically `results[]` has one entry; multi-entry only when the winning property is parameterized (e.g. `RETURN total(customer)` with `customer` left as a free interface). `EXPORT FROM` without an explicit format defaults to JSON. Null file slots are dropped from `results[]` entirely — an absent entry IS the null signal. The answer is `{results, status, messages?}`: an entry of `results[]` has `value` — a plain value, as its string — or, for a file, `type: \"file\"` with its `text`, `base64` or `url` and `fileName`, `extension`, `mimeType`, `size`; `name` too where the result is parameterized. `status` is the HTTP status the action set, 200 when it set none. `outputSchema` has every field.\n\n" +
                "**Where the action runs.** It depends on who calls the tool, and the rest of this description is the same for each but for what is said here:\n" +
                "  - called over `/mcp` — on the server, in a session of its own, discarded when the call ends unless the action applies it. There is nobody to show anything to: MESSAGE output is collected into `messages`, and the action has the HTTP request of the call to read (both below). An action meant for the user's interface (`@@ui`) is not run by such a call: it is queued for that interface, and the answer is empty. `form` is refused.\n" +
                "  - called by the application's page, by a browser's AI agent — where the user works: under the user's access rights, as an action the user started. A form the action shows opens in the user's browser, and a `MESSAGE` or a dialog is shown to the user — a call that waits for the user's answer, or takes long, answers before it is done, with an `operation`, whose answer lsfusion_operation gives; so the answer has no `messages` (read values with `RETURN`), and the action has no HTTP request to read. Without `form` it runs in the navigator, in a new session per call; with `form`, in a form — the one `form` addresses, `{}` being the form the user is in: in the form's own session, with its unsaved changes, kept when the form applies them.\n" +
                "The answer does not say where the action ran. On the page a big file's `url` is a link of the application's page, which needs the user's session, a large text stays in `results[]` rather than moving to a resource, and the 16 MiB cap of a call's body, which is `/mcp`'s, does not apply.\n\n" +
                "**HTTP envelope passthrough (over `/mcp`).** The /mcp request's metadata (headers, cookies, body, URL components) reaches the action via the same lsFusion properties `/eval` populates — `headers[name]`, `cookies[name]`, etc.\n\n" +
                "**`messages` capture (over `/mcp`).** MESSAGE / PRINT MESSAGE output is collected server-side and surfaced, when non-empty, as a `messages` array. Plain `MESSAGE` (the common case) appears as the raw text; explicit non-default forms keep a literal type prefix (`\"WARN: ...\"`, `\"ERROR: ...\"`, `\"INFO: ...\"`, `\"LOG: ...\"`, `\"SUCCESS: ...\"`). Capped at " + MCPEvalTool.MAX_MESSAGES_COUNT + " entries / " + msgTotalKiB + " KiB total / " + msgPerEntryKiB + " KiB per entry; overage replaced with a `\"... N more messages omitted\"` tail entry.\n\n" +
                "**Error path:** when the action threw, the answer is an error — `isError`, with the text of the failure in `content` — and any captured `messages` beside them. Over `/mcp` this is a deviation from the MCP defaults: `structuredContent` is absent, and `messages` is at the result's top level instead of inside it.";
    }

    /**
     * The exec tool is the eval tool for an action that is in the logic: its descriptor is that tool's, with the name
     * of the action in place of the script.
     */
    private static JSONObject execDescriptor() {
        JSONObject descriptor = evalDescriptor();
        JSONObject input = descriptor.getJSONObject("inputSchema");
        input.getJSONObject("properties").remove("script");
        input.getJSONObject("properties").put("action", strProp("The action's name, `Namespace.action` — with the classes of its parameters where the name alone names several: `Namespace.action[CLASS1,CLASS2]`."));
        input.put("required", new JSONArray().put("action"));
        return descriptor
                .put("name", TOOL_EXEC)
                .put("description",
                        "Run an action of the application's logic by its name, under the caller's auth context, as `/exec` does — `" + TOOL_EVAL + "` for an action that is already there, with its `params` bound to the action's parameters. An action marked `@@api` is open to an authenticated caller where `enableAPI` closes the rest of the API; a script is not.\n\n" +
                        "In a form — with `form`, on the application's page — the name is looked up first among what the form exposes to its page (the form's `CUSTOMS`), by the name it is exposed under, and such an action is run whatever `enableAPI` is, as the form's own page runs it; then in the logic.\n\n" +
                        runDescription());
    }

    /**
     * JSON-schema for {@code structuredContent} returned on the success path. Each
     * {@code results[]} entry has all common metadata fields at the top level (name, type,
     * fileName, extension, mimeType, size) plus exactly one payload-field group from
     * {@code oneOf} (value / text / base64 / url / resourceUri / truncated). Null file slots
     * are dropped from the array entirely — an absent entry IS the null signal, and an
     * AI-agent consumer can't act on the distinction between "slot was null" and "slot
     * wasn't there" anyway. Field descriptions explain when each appears, so a client
     * validating the schema or rendering it as docs gets the same picture as the prose
     * description above.
     */
    private static JSONObject evalOutputSchema(int largeTextKiB, int inlineBinKiB, int textPerFileMiB, int textTotalMiB) {
        JSONObject resultProps = new JSONObject()
                .put("name", strProp("Optional identifier — set only on parameterized multi-key results, formatted as comma-joined key tuple. Absent for the typical case of a single value."))
                .put("type", new JSONObject().put("const", "file").put("description", "Present only for file-typed values (FileData). Absent for plain scalars (String / Number / Date / Boolean / etc.)."))
                .put("fileName", strProp("Original filename, with its extension, without directory part. May be absent."))
                .put("extension", strProp("File extension without the dot (e.g. `xlsx`, `pdf`, `json`)."))
                .put("mimeType", strProp("Resolved via the lsFusion MIME catalog; for an extension it does not have - `text/plain` of a text file, `application/octet-stream` of any other."))
                .put("size", intProp("Raw byte length of the file."))
                .put("value", strProp("UTF-8 text representation of a plain scalar (lsFusion String / Text / Number / Date / Boolean / ...) under " + largeTextKiB + " KiB."))
                .put("text", strProp("The text of a text-classified file (.json, .csv, .txt, .lsf, etc.) under " + largeTextKiB + " KiB. A file's content is named as in `params` - `text` / `base64` -, so an entry that carries it can be given to the next call as a parameter as it is."))
                .put("base64", strProp("Base64-encoded raw bytes. Set for binary files under " + inlineBinKiB + " KiB that fit the per-call inline budget."))
                .put("url", strProp("Download URL. Set for binary files ≥ " + inlineBinKiB + " KiB or when the inline budget is exhausted. Path-absolute and single-use (e.g. `.../file/temp/mcp/<24-char-nonce>/<fileName>.<ext>`): fetch with plain GET, no auth header — the nonce IS the credential. Where the tool is called by the application's page it is a link of that page instead: not single-use, fetched in the user's web session."))
                .put("resourceUri", strProp("URI of a sibling `resource` content entry on the same tool result. Set when text ≥ " + largeTextKiB + " KiB; the bytes are in `content[*].resource.text` of THIS response, NOT separately fetchable."))
                .put("truncated", new JSONObject().put("const", true).put("description", "Set when text exceeded the per-call inline cap; bytes are NOT in the response."))
                .put("omittedReason", new JSONObject()
                        .put("enum", new JSONArray().put("perFileCap").put("totalCap"))
                        .put("description", "`perFileCap`: a single text value > " + textPerFileMiB + " MiB. `totalCap`: text fits perFileCap but doesn't fit the remaining " + textTotalMiB + " MiB inline budget."))
                .put("omittedSize", intProp("UTF-8 byte length of the omitted text."))
                .put("inlineLimit", intProp("Per-text-value cap in bytes (currently " + textPerFileMiB + " MiB)."))
                .put("totalLimit", intProp("Per-call inline total budget in bytes (currently " + textTotalMiB + " MiB)."));

        JSONArray variants = new JSONArray()
                .put(new JSONObject().put("title", "Inline scalar").put("required", new JSONArray().put("value")))
                .put(new JSONObject().put("title", "Inline text of a file").put("required", new JSONArray().put("type").put("text")))
                .put(new JSONObject().put("title", "Large text → resource pointer").put("required", new JSONArray().put("resourceUri")))
                .put(new JSONObject().put("title", "Inline binary").put("required", new JSONArray().put("type").put("base64")))
                .put(new JSONObject().put("title", "URL-delivered binary").put("required", new JSONArray().put("type").put("url")))
                .put(new JSONObject().put("title", "Truncated text").put("required", new JSONArray().put("truncated").put("omittedReason").put("omittedSize")));

        JSONObject resultItem = new JSONObject()
                .put("type", "object")
                .put("description", "One returned value from the `RETURN`-or-`export*` selection. Exactly one payload-field group is set per entry — see `oneOf` variants.")
                .put("properties", resultProps)
                .put("oneOf", variants);

        return new JSONObject()
                .put("type", "object")
                .put("required", new JSONArray().put("status").put("results"))
                .put("properties", new JSONObject()
                        .put("status", intProp("HTTP-style status code the action set (default 200)."))
                        .put("results", new JSONObject()
                                .put("type", "array")
                                .put("description", "Returned values. Per-entry shape in `items`; population algorithm in the tool description.")
                                .put("items", resultItem))
                        .put("messages", new JSONObject()
                                .put("type", "array")
                                .put("description", "Captured `MESSAGE` / `PRINT MESSAGE` output.")
                                .put("items", new JSONObject().put("type", "string"))));
    }

    /**
     * JSON-schema fragment for one file payload — used as an alternative to a plain string
     * inside {@code params}. The {@code oneOf} clause encodes the runtime invariant
     * (exactly one of {@code base64} / {@code text}) so a strict MCP client can reject the
     * shape before the request leaves it; {@code additionalProperties:false} matches the
     * server-side fail-fast validation in
     * {@code FileClass.buildFileParam} (unknown fields throw
     * {@link IllegalArgumentException}). The other fields of a result's entry are taken too -
     * {@code type} is {@code file}, the rest is not read -, so an entry that carries its
     * content is a parameter as it is.
     */
    private static JSONObject fileEntrySchema() {
        return new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("base64", new JSONObject().put("type", "string").put("description", "Binary content, base64-encoded (xlsx/pdf/zip/png/…)."))
                        .put("text", new JSONObject().put("type", "string").put("description", "Text content as UTF-8 (csv/json/xml/…)."))
                        .put("fileName", new JSONObject().put("type", "string").put("description", "Original filename, e.g. \"report.xlsx\". Directory part and trailing extension are stripped before binding — script's `param.fileName` sees just the base name (\"report\"). Used to derive `extension` when omitted."))
                        .put("extension", new JSONObject().put("type", "string").put("description", "Extension without the dot (\"xlsx\"). Drives `IMPORT XLSX FROM …` etc. Resolution: explicit → from `fileName` → \"file\"."))
                        .put("type", new JSONObject().put("const", "file").put("description", "As in an entry of `results[]`."))
                        .put("mimeType", new JSONObject().put("type", "string").put("description", "Not read: as in an entry of `results[]`."))
                        .put("size", new JSONObject().put("type", "integer").put("description", "Not read: as in an entry of `results[]`."))
                        .put("name", new JSONObject().put("type", "string").put("description", "Not read: as in an entry of `results[]`.")))
                .put("oneOf", new JSONArray()
                        .put(new JSONObject().put("required", new JSONArray().put("base64")))
                        .put(new JSONObject().put("required", new JSONArray().put("text"))))
                .put("additionalProperties", false);
    }

    // MCP's hint that a tool only reads - a hint: what a client asks the user before is the client's to decide; the
    // application's page passes it on to the browser's agent (WebMCP has the same hint)
    private static JSONObject readOnly() {
        return new JSONObject().put("readOnlyHint", true);
    }

    private static JSONObject strProp(String description) {
        return new JSONObject().put("type", "string").put("description", description);
    }

    private static JSONArray arr(String... values) {
        JSONArray a = new JSONArray();
        for (String v : values) a.put(v);
        return a;
    }

    private static JSONObject enumProp(String description, JSONArray values) {
        return new JSONObject().put("type", "string").put("enum", values).put("description", description);
    }

    private static JSONObject arrProp(JSONObject items, String description) {
        return new JSONObject().put("type", "array").put("items", items).put("description", description);
    }

    private static JSONObject intProp(String description) {
        return new JSONObject().put("type", "integer").put("description", description);
    }
}
