package lsfusion.http.controller.file;

import com.google.common.io.ByteStreams;
import lsfusion.base.BaseUtils;
import lsfusion.gwt.server.FileUtils;
import lsfusion.http.controller.MainController;
import lsfusion.interop.session.ExternalUtils;
import org.apache.hc.core5.http.ContentType;
import org.springframework.web.HttpRequestHandler;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.Charset;

public class DownloadFileRequestHandler implements HttpRequestHandler {

    public DownloadFileRequestHandler() {}

    // a type a browser opens as a page that may run script: HTML, XHTML, SVG, any XML (a browser drops the spaces around a type)
    private static boolean isPage(String mimeType) {
        mimeType = mimeType.trim();
        return mimeType.contains("html") || mimeType.endsWith("xml");
    }

    @Override
    public void handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {

        String pathInfo = request.getPathInfo();

        boolean staticFile;
        String prefix;
        if(pathInfo.startsWith(prefix = "/" + FileUtils.STATIC_PATH + "/"))
            staticFile = true;
        else if(pathInfo.startsWith(prefix = "/" + FileUtils.TEMP_PATH + "/"))
            staticFile = false;
        else if(pathInfo.startsWith(prefix = "/" + FileUtils.DEV_PATH + "/"))
            staticFile = true;
        else {
            response.setStatus(HttpServletResponse.SC_MOVED_PERMANENTLY);
            response.setHeader("Location", MainController.getDirectUrl("/exec?action=getResource&p=" + pathInfo.replaceFirst("/", ""), request));
            return;
        }
        String fileName = pathInfo.substring(prefix.length());

        String extension = BaseUtils.getFileExtension(fileName);

        String displayName = BaseUtils.getFileName(fileName);

        String address = FileUtils.getDownloadAddress(prefix.substring(1) + fileName, request.getParameter("version"));

        Charset charset = ExternalUtils.downloadCharset;
        ContentType contentType = ExternalUtils.getContentType(extension, charset);
        response.setContentType(contentType.toString());
        //inline = open in browser, attachment = download
        response.addHeader(ExternalUtils.CONTENT_DISPOSITION_HEADER, ExternalUtils.getContentDisposition(displayName, extension, charset));
        response.setHeader("X-Content-Type-Options", "nosniff"); // a file is shown only as its type
        if(isPage(contentType.getMimeType())) { // shown in an origin of its own: no script, no form, no window, no session of the web client, no address of it in the requests it makes
            response.setHeader("Content-Security-Policy", "sandbox");
            response.setHeader("Referrer-Policy", "no-referrer");
        }
        // expiration will be set in urlRewrite.xml /file (just to have it at one place)

        // in theory e-tag and last modified may be send but since we're using "version" it's not that necessary

        // it seems that the browser might resend the request (for concurrent reading or whatever)
        if(!FileUtils.readFile(address, !staticFile, true, inStream -> {
            ByteStreams.copy(inStream, response.getOutputStream());
        })) {
            response.setHeader("Cache-Control", "no-store"); // not cached as the files are (urlrewrite.xml): a file may be saved under this URL later
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
}
