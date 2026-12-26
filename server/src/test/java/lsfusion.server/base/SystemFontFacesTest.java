package lsfusion.server.base;

import com.lowagie.text.FontFactory;
import lsfusion.interop.form.print.ReportFontExtensionsRegistry;
import net.sf.jasperreports.engine.fonts.FontFace;
import net.sf.jasperreports.engine.fonts.FontFamily;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.awt.*;
import java.io.File;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class SystemFontFacesTest {

    private static final String FAMILY = "Report Test Font"; // as long as the name it replaces in the files

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    // the slanted face of a font of the system is its italic one when it is called Oblique too : it took the place of the
    // upright face, so a plain text in FreeSans was printed slanted
    @Test
    public void testObliqueFaceIsItalic() throws Exception {
        for (String face : new String[]{"", "-Bold", "-Oblique", "-BoldOblique"}) {
            // Java doesn't register a font of a family the system has, so the family gets a name no system has
            String font = new String(IOUtils.toByteArray(getClass().getResource("/fonts/dejaVuSansMono/DejaVuSansMono" + face + ".ttf")), StandardCharsets.ISO_8859_1);
            for (Charset charset : new Charset[]{StandardCharsets.ISO_8859_1, StandardCharsets.UTF_16BE}) // the names are in the file in both
                font = font.replace(encoded("DejaVu Sans Mono", charset), encoded(FAMILY, charset));
            FileUtils.writeByteArrayToFile(new File(tmp.getRoot(), "font" + face + ".ttf"), font.getBytes(StandardCharsets.ISO_8859_1));
        }

        // the fonts of the system are read once in a process, so the test has its own
        Process process = new ProcessBuilder(Paths.get(System.getProperty("java.home"), "bin", "java").toString(), "-Djava.awt.headless=true",
                "-cp", System.getProperty("java.class.path"), Faces.class.getName(), tmp.getRoot().getPath()).redirectErrorStream(true).start();
        String output = IOUtils.toString(process.getInputStream(), Charset.defaultCharset());
        assertEquals(output, 0, process.waitFor());
    }

    private static String encoded(String name, Charset charset) {
        return new String(name.getBytes(charset), StandardCharsets.ISO_8859_1);
    }

    public static class Faces {
        public static void main(String[] args) throws Exception {
            // the fonts become ones of the system: Java lists them, and OpenPDF knows their files
            for (File file : new File(args[0]).listFiles()) {
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(Font.createFont(Font.TRUETYPE_FONT, file));
                FontFactory.register(file.getPath());
            }

            FontFamily family = new ReportFontExtensionsRegistry(Collections.emptyList()).getExtensions(FontFamily.class).stream()
                    .filter(font -> font.getName().equals(FAMILY)).findFirst().get();
            assertEquals("font.ttf font-Bold.ttf font-Oblique.ttf font-BoldOblique.ttf",
                    name(family.getNormalFace()) + " " + name(family.getBoldFace()) + " " + name(family.getItalicFace()) + " " + name(family.getBoldItalicFace()));
        }

        private static String name(FontFace face) {
            return face == null ? "none" : new File(face.getPdf()).getName();
        }
    }
}
