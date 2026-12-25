package lsfusion.interop.form.print;

import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.fonts.FontFamily;
import org.junit.Test;

import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertTrue;

public class ReportFontExtensionsRegistryTest {

    // a print that comes while another one, the first of the process, loads the system's fonts gets them too: it was given
    // the list without them, and printed with other fonts
    @Test
    public void testPrintWaitsForSystemFonts() throws Exception {
        CountDownLatch loading = new CountDownLatch(1);
        AtomicBoolean loaded = new AtomicBoolean();
        ReportFontExtensionsRegistry registry = new ReportFontExtensionsRegistry(Collections.emptyList()) {
            @Override
            public void addPhysicalFontFamilies(DefaultJasperReportsContext context) {
                loading.countDown();
                try {
                    Thread.sleep(500); // the other print asks for the fonts meanwhile
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
                loaded.set(true);
            }
        };

        new Thread(() -> registry.getExtensions(FontFamily.class)).start();
        assertTrue(loading.await(1, TimeUnit.MINUTES));
        registry.getExtensions(FontFamily.class);
        assertTrue(loaded.get());
    }
}
