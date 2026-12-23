package lsfusion.base.file;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WriteUtilsTest {

    private static String getPath(String path, String name, String extension) {
        return WriteUtils.appendExtension(path, new NamedFileData(new FileData(new RawFileData(new byte[0]), extension), name));
    }

    // a file is written into a folder under the last part of its name, with the last part of its extension
    @Test
    public void testNameInFolder() {
        assertEquals("folder/report.txt", getPath("folder/", "../other/report", "a/../../txt"));
        assertEquals("folder/list.txt", getPath("folder/list", "report", "a/../../txt"));
    }
}
