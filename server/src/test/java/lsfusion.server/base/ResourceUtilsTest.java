package lsfusion.server.base;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

// a resource found by a name relative to the classpath : the server's own .lsf files are on the classpath of its tests
public class ResourceUtilsTest {

    @Test
    public void aNameWithAFolderFindsTheResourceInThatFolder() {
        assertEquals("/system/Utils.lsf", ResourceUtils.findResourcePath("system/Utils.lsf", true, true, null));
        assertNull(ResourceUtils.findResourcePath("utils/Utils.lsf", true, true, null));
    }

    @Test
    public void aNameWithoutAFolderFindsTheShallowestResource() {
        assertEquals("/system/Utils.lsf", ResourceUtils.findResourcePath("Utils.lsf", true, true, null));
    }

    @Test
    public void aNameIsMatchedAsItIsWritten() {
        assertNull(ResourceUtils.findResourcePath("syst(em/Utils.lsf", true, true, null));
        assertNull(ResourceUtils.findResourcePath("sys.em/Utils.lsf", true, true, null));
        assertNull(ResourceUtils.findResourcePath("system/Utils.[lsf", true, true, null));
    }

    // a file on a disk is opened by any of these (by the last one on Windows), a file in a jar by none
    @Test
    public void anAbsolutePathIsExact() {
        for (String path : new String[]{"/system/../system/Utils.lsf", "/system/./Utils.lsf", "/system//Utils.lsf", "/system/Utils.lsf/", "/system\\Utils.lsf"})
            assertNull(path, ResourceUtils.findResourcePath(path, true, true, null));
    }

    @Test
    public void aFolderIsNoResource() {
        for (String folder : new String[]{"/system", "/org/junit"}) { // on a disk, in a jar
            assertNotNull(folder, ResourceUtils.getResource(folder));
            assertNull(folder, ResourceUtils.findResourcePath(folder, true, true, null));
            assertNull(folder, ResourceUtils.findResourcePath(folder + "/", true, true, null));
        }
        for (String file : new String[]{"/system/Utils.lsf", "/org/junit/Test.class"})
            assertEquals(file, ResourceUtils.findResourcePath(file, true, true, null));
    }

    @Test
    public void aMissingResourceIsNotKept() throws Exception {
        String name = "added" + System.nanoTime() + ".txt";
        assertNull(ResourceUtils.findResourceAsFileData("/" + name, true, true, null, null));
        Path added = Files.write(Paths.get(ResourceUtilsTest.class.getResource("/").toURI()).resolve(name), new byte[]{1}); // to a folder of the classpath
        try {
            assertNotNull(ResourceUtils.findResourceAsFileData("/" + name, true, true, null, null));
        } finally {
            Files.delete(added);
        }
    }

    @Test
    public void aResourceIsClosedOnceItIsRead() {
        List<InputStream> streams = new ArrayList<>();
        ResourceUtils.calcFindResourceAs("system/Utils.lsf", stream -> {
            streams.add(stream);
            return stream.read();
        }, false, false, null, null);

        try {
            streams.get(0).read();
            fail("the resource is still open");
        } catch (IOException e) { // closed
        }
    }
}
