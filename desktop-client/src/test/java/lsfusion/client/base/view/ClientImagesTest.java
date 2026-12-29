package lsfusion.client.base.view;

import lsfusion.base.file.AppFileDataImage;
import lsfusion.base.file.AppImage;
import lsfusion.base.file.RawFileData;
import lsfusion.interop.base.view.ColorTheme;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;

import static org.junit.Assert.assertNull;

public class ClientImagesTest {
    // a picture of a width of its own, to tell it by
    private static RawFileData picture(int width) {
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(width, 1, BufferedImage.TYPE_INT_ARGB), "png", stream);
            return new RawFileData(stream.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
    // the two kinds a computed image comes as: of a property giving a file, and of one giving a string
    public static AppFileDataImage file(int width) {
        return new AppFileDataImage(picture(width));
    }
    public static AppImage image(int width) {
        return new AppImage(null, "images/image.png", Collections.singletonMap(ColorTheme.DEFAULT, picture(width)));
    }

    // URL images have no bytes: the desktop client must not substitute its unknown-image icon
    @Test
    public void anExternalImageHasNoDesktopIcon() {
        for (String url : new String[]{"http://example.invalid/image.png", "hTtPs://example.invalid/image.svg"}) {
            AppImage image = new AppImage(null, url, null);
            for (ColorTheme colorTheme : ColorTheme.values())
                assertNull(ClientImages.getImage(image, colorTheme));
        }
    }
}
