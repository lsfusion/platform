package lsfusion.base.file;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FileDataTest {

    // what is done with a file is found by its extension, so a file has it in lower case, and its name as its user wrote it
    @Test
    public void theExtensionIsInLowerCase() {
        NamedFileData file = new NamedFileData(new FileData(new RawFileData(new byte[0]), "JPG"), "IMG_1");
        assertEquals("jpg", file.getExtension());
        assertEquals("IMG_1", file.getName());
    }

    // one saved before that is read as it was saved
    @Test
    public void aSavedExtensionIsReadAsItIs() {
        assertEquals("JPG", new FileData(new byte[]{3, 'J', 'P', 'G'}).getExtension());
    }
}
