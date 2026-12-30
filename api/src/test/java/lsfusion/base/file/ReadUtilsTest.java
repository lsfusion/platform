package lsfusion.base.file;

import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.net.InetSocketAddress;

import static org.junit.Assert.assertEquals;

public class ReadUtilsTest {

    // a Content-Disposition that names no file leaves the file the name and the extension of its address: it had none
    @Test
    public void aFileTheHeaderDoesNotNameIsNamedByItsAddress() throws Exception {
        for (String header : new String[]{"inline", "attachment; filename=\"\""})
            assertIsNamedByItsAddress(header);
    }

    private static void assertIsNamedByItsAddress(String header) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            exchange.getResponseHeaders().add("Content-Disposition", header);
            exchange.sendResponseHeaders(200, 1);
            exchange.getResponseBody().write('a');
            exchange.close();
        });
        server.start();
        try {
            NamedFileData file = ReadUtils.readFile("http://127.0.0.1:" + server.getAddress().getPort() + "/list.csv", false, false, null).fileData;
            assertEquals("list", file.getName());
            assertEquals("csv", file.getExtension());
        } finally {
            server.stop(0);
        }
    }
}
