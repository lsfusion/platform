package lsfusion.tests;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static lsfusion.tests.TestServer.BASE;
import static lsfusion.tests.TestServer.read;
import static lsfusion.tests.TestServer.excerpt;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** The compile corpus. The server runs with dryRun, which compiles the logic and exits before it opens
 *  a database connection. compile/ok has to compile; every compile/fail module has to fail with the lines its
 *  .expected lists. The ok modules go in one run, a failing one needs a run of its own - the log then holds the
 *  errors of that module and nothing else. A failing case of several modules keeps the others in a folder of its
 *  name, next to it: they are compiled with it, and are no cases of their own. The runs do not depend on each other, so they go several at a time: each
 *  case's server starts as soon as the corpus is read, and its test only waits for it. */
@RunWith(Parameterized.class)
public class LsfCompileTest {

    // a run takes one to two cores
    private static final ExecutorService SERVERS = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
    // a dryRun lives seconds, and the C2 compiler took most of its cpu
    private static final List<String> JVM_OPTIONS = Collections.singletonList("-XX:TieredStopAtLevel=1");

    private final String name;
    private final Future<Integer> run; // the server's exit code, null when it did not finish in time
    private final List<String> expected; // null for the ok corpus, which only has to compile

    public LsfCompileTest(String name, Future<Integer> run, List<String> expected) {
        this.name = name;
        this.run = run;
        this.expected = expected;
    }

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> corpus() throws IOException {
        List<Object[]> cases = new ArrayList<>();
        cases.add(new Object[]{"ok", compile("ok", "logics.includePaths=/ok/*"), null});
        // no module of the corpus : a server that cannot even create its Spring context, here because its port is no
        // number, has to end a dryRun with a failure too, not with the exit code of a logic that compiled
        cases.add(new Object[]{"brokenContext", compile("brokenContext", "rmi.port=abc"), Collections.singletonList("Error creating logics instance")});

        Path fail = BASE.resolve("compile/fail");
        try (Stream<Path> modules = Files.walk(fail)) {
            for (Path module : (Iterable<Path>) modules.filter(path -> path.toString().endsWith(".lsf")).sorted()::iterator) {
                if (isCaseFolder(module.getParent()))
                    continue;
                String file = fail.relativize(module).toString().replace('\\', '/');
                String name = file.substring(0, file.length() - ".lsf".length()); // the case is the .lsf and its .expected together
                String includePaths = "/fail/" + file + (Files.isDirectory(fail.resolve(name)) ? ";/fail/" + name + "/*" : "");
                cases.add(new Object[]{"fail/" + name, compile("fail/" + name, "logics.includePaths=" + includePaths), expectedLines(fail.resolve(name + ".expected"))});
            }
        }
        return cases;
    }

    private static boolean isCaseFolder(Path folder) {
        return Files.exists(folder.resolveSibling(folder.getFileName() + ".lsf"));
    }

    private static List<String> expectedLines(Path expected) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String line : Files.readAllLines(expected))
            if (!line.trim().isEmpty())
                lines.add(line.trim());
        return lines;
    }

    private static Path log(String name) {
        return BASE.resolve("target/compile-" + name.replace('/', '-') + ".log");
    }

    private static Future<Integer> compile(String name, String setting) {
        return SERVERS.submit(() -> {
            Process server = TestServer.start(TestServer.classPath(BASE.resolve("compile")), log(name), JVM_OPTIONS,
                    "settings.dryRun=true", setting);
            if (!server.waitFor(10, TimeUnit.MINUTES)) { // a compiler that loops would hold the build until someone stops it
                server.destroyForcibly();
                return null;
            }
            return server.exitValue();
        });
    }

    @Test
    public void compiles() throws Exception {
        Integer exitCode = run.get();
        String output = read(log(name));
        if (exitCode == null)
            fail("did not compile in 10 minutes\n" + excerpt(output));

        if (expected == null) {
            assertEquals(excerpt(output), 0, exitCode.intValue());
        } else {
            assertTrue("compiled, but was expected to fail\n" + excerpt(output), exitCode != 0);
            for (String line : expected)
                assertTrue("not among the errors reported: " + line + "\n" + excerpt(output), output.contains(line));
        }
    }
}
