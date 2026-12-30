package lsfusion.http.controller.file;

import lsfusion.base.file.FileData;
import lsfusion.base.file.RawFileData;
import lsfusion.http.provider.navigator.NavigatorProvider;
import lsfusion.interop.logics.remote.RemoteLogicsInterface;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.interop.session.ResultExternalResponse;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static lsfusion.http.Fakes.fake;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

// /file/<path> outside the folders of the web server's own files is a file of the application, which an action of the
// application server gives by the path. The application server is a fake: it answers as the action does
public class WebFilesTest {

    private static final String MISSING = "missing.png";

    private final List<String> asked = new ArrayList<>(); // the paths the action is called with
    private boolean pageOpened = true;

    // the path reaches the action as it is, and nothing else of the address does
    @Test
    public void givesAFileOfTheApplicationByItsPath() throws Exception {
        for (String path : Arrays.asList("star.png", "icons/star.png", "icons/золотая звезда+#1&p=2.png", "a/exec/Some.action", "a/eval")) {
            MockHttpServletResponse response = get(path, "v=2&path=other.png&p=other.png&session=1");
            assertEquals(path, asked.remove(0));
            assertEquals(path, 200, response.getStatus());
            assertEquals(path, "a star", response.getContentAsString());
            assertEquals(path, "image/png; charset=UTF-8", response.getContentType());
            assertEquals(path, "public, max-age=86400", response.getHeader("Cache-Control"));
            assertEquals(path, Collections.singletonList("inline"), response.getHeaders("Content-Disposition"));
        }
    }

    // a browser takes no module of another type
    @Test
    public void aModuleHasTheTypeOfAScript() throws Exception {
        assertEquals("application/x-javascript; charset=UTF-8", get("lib.mjs", null).getContentType());
    }

    @Test
    public void aMissingFileIsNotFound() throws Exception {
        MockHttpServletResponse response = get(MISSING, null);
        assertEquals(404, response.getStatus());
        assertNull(response.getHeader("Cache-Control")); // a file may be put there later
        assertEquals(Collections.singletonList(MISSING), asked);
    }

    @Test
    public void aSessionWithoutAPageHasNoFiles() throws Exception {
        pageOpened = false;
        assertEquals(404, get("star.png", null).getStatus());
    }

    @Test
    public void theFoldersOfTheWebServerAreNotTheApplications() throws Exception {
        for (String folder : Arrays.asList("static", "temp", "dev"))
            assertEquals(folder, 404, get(folder + "/star.png", null).getStatus());
        assertEquals(Collections.emptyList(), asked);
    }

    private MockHttpServletResponse get(String path, String query) throws Exception {
        RemoteLogicsInterface remoteLogics = fake(RemoteLogicsInterface.class, (method, args) -> {
            assertEquals("exec", method);
            assertEquals("Utils.getWebFile[STRING]", args[2]);
            ExternalRequest.Param[] params = ((ExternalRequest) args[3]).params;
            assertEquals(1, params.length);
            String askedPath = (String) params[0].value;
            asked.add(askedPath);
            boolean found = !askedPath.equals(MISSING);
            return new ResultExternalResponse(new ExternalRequest.Result[]{new ExternalRequest.Result(found ? new FileData(new RawFileData("a star".getBytes(StandardCharsets.UTF_8)), askedPath.endsWith(".mjs") ? "mjs" : "png") : FileData.NULL, null, found ? "file" : null)},
                    new String[]{"Cache-Control", "Content-Disposition"}, new String[]{"public, max-age=86400", "inline"}, new String[0], new String[0], 200);
        });
        NavigatorProvider navigatorProvider = fake(NavigatorProvider.class, (method, args) -> {
            assertEquals("getRemoteLogics", method);
            return pageOpened ? remoteLogics : null;
        });

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/file/" + UriUtils.encodePath(path, StandardCharsets.UTF_8));
        request.setServletPath("/file");
        request.setPathInfo("/" + path);
        request.setQueryString(query);
        MockHttpServletResponse response = new MockHttpServletResponse();
        // through the request firewall every request to the web server passes
        new DownloadFileRequestHandler(navigatorProvider).handleRequest(new StrictHttpFirewall().getFirewalledRequest(request), response);
        return response;
    }
}
