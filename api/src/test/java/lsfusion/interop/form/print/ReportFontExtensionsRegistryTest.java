package lsfusion.interop.form.print;

import com.lowagie.text.FontFactory;
import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.fonts.FontFamily;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.awt.*;
import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class ReportFontExtensionsRegistryTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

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

    // a font of the system is read where it is: the copies of them all in the temporary folder, hundreds of megabytes for the
    // thousands of fonts of a desktop Linux, stayed there each time the process was stopped by force
    @Test
    public void testSystemFontIsNotCopied() throws Exception {
        File font = new File(tmp.getRoot(), "font.ttf");
        FileUtils.copyURLToFile(getClass().getResource("/net/sf/jasperreports/fonts/icons/icons.ttf"), font);
        File folder = tmp.newFolder();

        Process process = new ProcessBuilder(Paths.get(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.io.tmpdir=" + folder, "-Djava.awt.headless=true",
                "-Duser.language=en", // in the Turkish locale Java loses a font registered under a name with an I
                "-cp", System.getProperty("java.class.path"), FirstPrint.class.getName(), font.getPath()).redirectErrorStream(true).start();
        String output = IOUtils.toString(process.getInputStream(), Charset.defaultCharset());
        assertEquals(output, 0, process.waitFor());

        assertArrayEquals(new String[0], folder.list());
    }

    public static class FirstPrint {
        public static void main(String[] args) throws Exception {
            // the font becomes one of the system: Java lists it, and OpenPDF knows its file, as after FontFactory.registerDirectories()
            Font font = Font.createFont(Font.TRUETYPE_FONT, new File(args[0]));
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            FontFactory.register(args[0]);

            List<FontFamily> families = new ReportFontExtensionsRegistry(Collections.emptyList()).getExtensions(FontFamily.class);
            boolean loaded = families.stream().anyMatch(family -> family.getName().equals(font.getFamily()));
            Runtime.getRuntime().halt(loaded ? 0 : 1); // a stop by force
        }
    }
}
