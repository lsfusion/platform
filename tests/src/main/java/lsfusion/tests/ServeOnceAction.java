package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import javax.net.ServerSocketFactory;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.sql.SQLException;

// a server of one connection : reads what it is sent, answers it as http does, the second parameter's milliseconds
// later, and closes. With the first one it is https, by a certificate made here, which no one trusts. Its port into elPort
public class ServeOnceAction extends InternalAction {

    private static final char[] PASSWORD = "serveonce".toCharArray();

    public ServeOnceAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        boolean https = getParam(0, context) != null;
        int late = (Integer) getParam(1, context);
        try {
            ServerSocketFactory sockets = https ? untrusted().getServerSocketFactory() : ServerSocketFactory.getDefault();
            ServerSocket server = sockets.createServerSocket(0, 1, InetAddress.getByName("localhost"));
            Thread thread = new Thread(() -> {
                try (ServerSocket closed = server; Socket client = server.accept()) {
                    client.getInputStream().read(new byte[8192]);
                    Thread.sleep(late);
                    client.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                    client.getOutputStream().flush();
                } catch (IOException | InterruptedException e) {
                    // the client went away
                }
            }, "test server of one connection");
            thread.setDaemon(true);
            thread.start();
            findProperty("elPort[]").change(server.getLocalPort(), context);
        } catch (IOException | InterruptedException | GeneralSecurityException | ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }

    // by the jdk's own keytool, the only public way it has to make a certificate
    private static SSLContext untrusted() throws IOException, InterruptedException, GeneralSecurityException {
        Path directory = Files.createTempDirectory("serveonce");
        Path file = directory.resolve("keys.p12");
        try {
            Process keytool = new ProcessBuilder(Paths.get(System.getProperty("java.home"), "bin", "keytool").toString(),
                    "-genkeypair", "-alias", "test", "-keyalg", "RSA", "-dname", "CN=localhost", "-storetype", "PKCS12",
                    "-keystore", file.toString(), "-storepass", new String(PASSWORD)).inheritIO().start();
            if (keytool.waitFor() != 0)
                throw new IOException("keytool made no certificate");

            KeyStore keys = KeyStore.getInstance("PKCS12");
            try (InputStream in = Files.newInputStream(file)) {
                keys.load(in, PASSWORD);
            }
            KeyManagerFactory managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            managers.init(keys, PASSWORD);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(managers.getKeyManagers(), null, null);
            return context;
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }
}
