package lsfusion.base;

import org.junit.Test;

import static org.junit.Assert.*;

public class MIMETypeUtilsTest {

    // A camera names its pictures IMG_1.JPG, and an uploaded file keeps its name.
    @Test
    public void theTypeOfAFileDoesNotDependOnTheCaseOfItsExtension() {
        assertEquals("image/jpeg", MIMETypeUtils.MIMETypeForFileExtension("jpg"));
        assertEquals("image/jpeg", MIMETypeUtils.MIMETypeForFileExtension("JPG"));
        assertEquals("image/svg+xml", MIMETypeUtils.MIMETypeForFileExtension("Svg"));
        assertTrue(MIMETypeUtils.isFileExtensionMIMEType("JPG"));

        // The one extension the list itself has in upper case.
        assertEquals("application/x-compress", MIMETypeUtils.MIMETypeForFileExtension("Z"));
        assertEquals("application/x-compress", MIMETypeUtils.MIMETypeForFileExtension("z"));
    }

    @Test
    public void anUnknownExtensionStaysAsWritten() {
        assertEquals("application/LSF", MIMETypeUtils.MIMETypeForFileExtension("LSF"));
        assertFalse(MIMETypeUtils.isFileExtensionMIMEType("LSF"));
    }
}
