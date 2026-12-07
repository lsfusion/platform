package lsfusion.server.logics.classes.data;

import lsfusion.server.logics.scripted.LocalizedStringOutsideServer;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class StringClassTest {

    @BeforeClass
    public static void disableCaches() throws ReflectiveOperationException {
        LocalizedStringOutsideServer.setCachesDisabled(true); // a string class makes its caption as it is made
    }

    @AfterClass
    public static void enableCaches() throws ReflectiveOperationException {
        LocalizedStringOutsideServer.setCachesDisabled(false);
    }

    // a blank-padded string says so in its caption whether it tells the case of its letters or not: the mark was put
    // only into the caption of the one that does (#2045)
    @Test
    public void blankPaddedIsInTheCaption() {
        assertEquals("{classes.string} (bp)", StringClass.get(true, false, 7).getCaption().getSourceString());
        assertEquals("{classes.insensitive.string} (bp)", StringClass.get(true, true, 7).getCaption().getSourceString());
        assertEquals("{classes.string}", StringClass.get(false, false, 7).getCaption().getSourceString());
        assertEquals("{classes.insensitive.string}", StringClass.get(false, true, 7).getCaption().getSourceString());
    }
}
