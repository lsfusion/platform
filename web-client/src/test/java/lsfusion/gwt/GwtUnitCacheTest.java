package lsfusion.gwt;

import com.google.gwt.dev.javac.UnitCacheSingleton;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

// the module's GWT tests compile with no unit cache kept between runs (pom.xml says why): with one, a run after a
// change of the sources fails in GWT's compiler, and all of them with it
public class GwtUnitCacheTest {

    @Test
    public void theTestsKeepNoUnitCache() {
        assertEquals("false", System.getProperty(UnitCacheSingleton.GWT_PERSISTENTUNITCACHE));
    }
}
