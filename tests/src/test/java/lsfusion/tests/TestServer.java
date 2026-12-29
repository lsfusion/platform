package lsfusion.tests;

import lsfusion.base.BaseUtils;
import lsfusion.base.remote.RMIUtils;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.ComputerInfo;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.connection.UserInfo;
import lsfusion.interop.logics.remote.RemoteLogicsLoaderInterface;
import lsfusion.interop.navigator.NavigatorInfo;
import lsfusion.interop.navigator.remote.RemoteNavigatorInterface;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.interop.session.SessionInfo;

import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

// starts the platform's bootstrap in a jvm of its own, with the command line production uses and the jvm options a
// runner adds - and the platform's assertions on, as in a developer's run, so a broken internal contract fails a test
// and not only the IDE
class TestServer {
    static final Path BASE = Paths.get("").toAbsolutePath();

    private static final String DB_SERVER = System.getProperty("db.server", "localhost");
    private static final String DB_USER = System.getProperty("db.user", "postgres");
    private static final String DB_PASSWORD = System.getProperty("db.password", "");

    // what maven resolved for this module (written by dependency:build-classpath), plus the roots holding the
    // .lsf under test - which of those the server sees is exactly what the two runners differ in
    static String classPath(Path... roots) throws IOException {
        StringBuilder classPath = new StringBuilder(read(BASE.resolve("target/server-classpath.txt")));
        for (Path root : roots)
            classPath.append(File.pathSeparatorChar).append(root);
        return classPath.toString();
    }

    // the test logics on a database of its own and on the given ports - http, rmi, websocket, debugger - all of them
    // free ones, as whoever runs this usually has a server of their own up. `root` holds the logics' modules - a Path,
    // so that no setting after it can be taken for it
    static Process start(String database, int[] ports, Path log, Path root, String... settings) throws IOException {
        return start(database, ports, log, Collections.singletonList(root), settings);
    }

    static Process start(String database, int[] ports, Path log, List<Path> roots, String... settings) throws IOException {
        List<String> properties = new ArrayList<>(Arrays.asList(
                "db.name=" + database, "db.server=" + DB_SERVER, "db.user=" + DB_USER, "db.password=" + DB_PASSWORD,
                "http.port=" + ports[0], "rmi.port=" + ports[1], "webSocket.port=" + ports[2], "debugger.port=" + ports[3]));
        properties.addAll(Arrays.asList(settings));
        return start(classPath(roots.toArray(new Path[0])), log, Collections.emptyList(), properties.toArray(new String[0]));
    }

    interface Check {
        boolean done() throws Exception;
    }

    static void waitFor(Check check, Process process, Path log, String failure) throws Exception {
        long deadline = System.currentTimeMillis() + Duration.ofMinutes(10).toMillis();
        while (!check.done()) {
            if (!process.isAlive() || System.currentTimeMillis() > deadline)
                throw new IllegalStateException(failure + "\n" + excerpt(read(log)));
            Thread.sleep(250);
        }
    }

    static void waitStarted(Process server, Path log) throws Exception {
        waitFor(() -> read(log).contains("Server has successfully started"), server, log, "the test server did not start");
    }

    static void stop(Process server, String database) throws Exception {
        kill(server);
        dropDatabase(database);
    }

    static void kill(Process server) throws InterruptedException {
        server.destroyForcibly(); // not destroy() : a server a test left deadlocked would never finish an orderly shutdown
        server.waitFor();
    }

    static void dropDatabase(String database) throws SQLException {
        if (Boolean.getBoolean("lsf.keepDb")) {
            System.out.println("kept the test database " + database);
            return;
        }
        try (Connection connection = DriverManager.getConnection("jdbc:postgresql://" + DB_SERVER + "/postgres", DB_USER, DB_PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + database + " WITH (FORCE)");
        }
    }

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    // a request to a test server's http port, as an integration sends it : the headers given in name - value pairs
    static HttpResponse<String> post(int port, String path, String body, String contentType, String... headers) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofMinutes(1))
                .header("Content-Type", contentType + "; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        for (int i = 0; i < headers.length; i += 2)
            request.header(headers[i], headers[i + 1]);
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    static HttpResponse<String> get(int port, String path) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).timeout(Duration.ofMinutes(1)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    // where a client of a test connects from
    static ConnectionInfo connection() {
        return new ConnectionInfo(new ComputerInfo("localhost", "127.0.0.1"), UserInfo.NULL);
    }

    // a navigator of its own, as a client makes one after the login
    static RemoteNavigatorInterface navigator(int rmiPort, AuthenticationToken token) throws Exception {
        NavigatorInfo info = new NavigatorInfo(new SessionInfo(connection(),
                ExternalRequest.EMPTY), null, null, null, null, null, null, null, null, null,
                BaseUtils.getPlatformVersion(), BaseUtils.getApiVersion());
        return RMIUtils.<RemoteLogicsLoaderInterface>rmiLookup("localhost", rmiPort, "default", "RemoteLogicsLoader")
                .getLogics().createNavigator(token, info);
    }

    // all open at once : taken one by one, each closed before the next is opened, two of them could get the same port.
    // And none picked lately by a jvm of this run : a port is closed between its pick and the server's bind, which comes
    // a minute or more later, and meanwhile the system may hand it to the other fork of the run, which picks its ports
    // the same way - so the ports picked are kept in a file, under a lock : the last thousand, the earlier runs' that
    // target/ still has included
    static synchronized int[] freePorts(int count) throws IOException {
        try (FileChannel channel = FileChannel.open(BASE.resolve("target/ports.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock lock = channel.lock()) {
            Path file = BASE.resolve("target/ports.txt");
            List<String> picked = Files.exists(file) ? new ArrayList<>(Files.readAllLines(file)) : new ArrayList<>();
            int[] ports = new int[count];
            List<ServerSocket> sockets = new ArrayList<>();
            try {
                for (int i = 0; i < count; ) {
                    ServerSocket socket = new ServerSocket(0);
                    sockets.add(socket);
                    if (!picked.contains(String.valueOf(socket.getLocalPort()))) {
                        picked.add(String.valueOf(socket.getLocalPort()));
                        ports[i++] = socket.getLocalPort();
                    }
                }
            } finally {
                for (ServerSocket socket : sockets)
                    socket.close();
            }
            Files.write(file, picked.subList(Math.max(0, picked.size() - 1000), picked.size()));
            return ports;
        }
    }

    // the tests a failure of which is reported as skipped, see quarantine.txt
    static Set<String> quarantine() throws IOException {
        Set<String> quarantined = new HashSet<>();
        for (String line : Files.readAllLines(BASE.resolve("quarantine.txt")))
            if (!line.trim().isEmpty() && !line.trim().startsWith("#"))
                quarantined.add(line.trim());
        return quarantined;
    }

    static Process start(String classPath, Path log, List<String> jvmOptions, String... properties) throws IOException {
        List<String> command = new ArrayList<>(Arrays.asList(
                Paths.get(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", classPath,
                "-ea:lsfusion...",
                "--add-opens=java.base/java.util=ALL-UNNAMED",
                "--add-opens=java.base/java.lang=ALL-UNNAMED",
                // what a server leaves there - the fonts it printed with, unfinished reports - outlives the forced stop (kill): mvn clean takes it
                "-Djava.io.tmpdir=" + Files.createDirectories(BASE.resolve("target/tmp")),
                // set in tests/pom.xml : by default a server takes a quarter of the machine, and several run at once
                "-Xmx" + System.getProperty("tests.serverXmx", "1536m")));
        command.addAll(jvmOptions); // after the heap, so that a caller's -Xmx wins
        for (String property : properties)
            command.add("-D" + property);
        command.add("lsfusion.server.logics.BusinessLogicsBootstrap");

        Files.createDirectories(log.getParent());
        return new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
    }

    static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), Charset.defaultCharset());
    }

    // the two ways the server reports it could not start: LogicsInstance.start logs so every exception it stops on,
    // BusinessLogicsBootstrap.start a spring context that could not be built
    private static final Pattern START_FAILURE = Pattern.compile("Exception while starting logics instance|Error creating logics instance");

    // what a failure quotes of the server's log: its last 50 lines, and above them, when it lies further up, the first
    // report of why the server could not start - under a long stack trace the end holds nothing of it but frames. Only
    // that report is looked for, not any error: the server logs errors it goes on after too (the tess4j one of every full
    // start, an ambiguous implementation), and not every failure gets one (a jvm that did not start, a hang). Lines are
    // cut at 500 chars, as the log opens with the whole classpath on one line
    static String excerpt(String output) {
        List<String> lines = new ArrayList<>();
        for (String line : output.split("\n"))
            lines.add(line.length() > 500 ? line.substring(0, 500) + " ..." : line);
        int tail = Math.max(0, lines.size() - 50);
        String end = String.join("\n", lines.subList(tail, lines.size()));

        int failure = 0;
        while (failure < tail && !START_FAILURE.matcher(lines.get(failure)).find())
            failure++;
        if (failure == tail) // no report, or it is in the end anyway
            return end;
        int failureEnd = Math.min(failure + 20, tail);
        return String.join("\n", lines.subList(failure, failureEnd)) + "\n" + (failureEnd < tail ? "... " + (tail - failureEnd) + " lines ...\n" : "") + end;
    }
}
