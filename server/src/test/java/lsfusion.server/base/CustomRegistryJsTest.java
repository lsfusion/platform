package lsfusion.server.base;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

// runs the custom-view registry's node test (src/test/js/lsfusion-custom-registry-test.js) with the module's unit tests,
// so that it is in a build; the build does not require node, so where there is none the test is skipped, not failed
public class CustomRegistryJsTest {

    private static boolean hasNode() {
        try {
            Process process = new ProcessBuilder("node", "--version").redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            if (!process.waitFor(30, TimeUnit.SECONDS)) {
                process.destroyForcibly().waitFor();
                return false;
            }
            return process.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    @Test
    public void registryJs() throws Exception {
        assumeTrue("no node on the PATH", hasNode());

        File script = new File("src/test/js/lsfusion-custom-registry-test.js"); // surefire runs in the module's directory
        assertTrue(script.getAbsolutePath(), script.isFile());

        File output = File.createTempFile("lsfusion-custom-registry-test", ".log");
        try {
            Process process = new ProcessBuilder("node", script.getPath()).redirectErrorStream(true).redirectOutput(output).start();
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                process.destroyForcibly().waitFor();
                throw new AssertionError("the node test did not finish in 2 minutes");
            }
            assertEquals(new String(Files.readAllBytes(output.toPath()), StandardCharsets.UTF_8), 0, process.exitValue());
        } finally {
            output.delete();
        }
    }
}
