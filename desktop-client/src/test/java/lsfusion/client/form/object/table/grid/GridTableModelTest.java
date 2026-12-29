package lsfusion.client.form.object.table.grid;

import lsfusion.base.file.AppImage;
import lsfusion.client.form.object.ClientGroupObject;
import lsfusion.client.form.object.ClientGroupObjectValue;
import lsfusion.client.form.object.ClientObject;
import lsfusion.client.form.property.ClientPropertyDraw;
import org.junit.Test;

import java.awt.*;
import java.util.*;
import java.util.List;

import static lsfusion.client.base.view.ClientImagesTest.*;
import static org.junit.Assert.*;

// The desktop's grid model, as far as the computed images of its cells go: the server sends one as a file where the
// property gives a file, and as an image of the application where it gives a string
public class GridTableModelTest {
    private final ClientObject object = new ClientObject();
    private final ClientPropertyDraw property = new ClientPropertyDraw();
    private final GridTableModel model = new GridTableModel();

    public GridTableModelTest() {
        ClientGroupObject group = new ClientGroupObject();
        object.groupObject = group;
        group.objects.add(object);
        model.updateColumns(Collections.singletonList(property), new HashMap<>(), new HashMap<>(), new HashMap<>());
    }

    // the images of the rows, a row for each value
    private Image[] images(Object... values) {
        List<ClientGroupObjectValue> rows = new ArrayList<>();
        Map<ClientGroupObjectValue, Object> imageValues = new HashMap<>();
        for (int i = 0; i < values.length; i++) {
            ClientGroupObjectValue row = new ClientGroupObjectValue(object, i);
            rows.add(row);
            imageValues.put(row, values[i]);
        }
        model.updateRows(rows, new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(),
                Collections.singletonMap(property, imageValues));

        Image[] images = new Image[values.length];
        for (int i = 0; i < values.length; i++)
            images[i] = model.getImage(i, 0);
        return images;
    }

    @Test
    public void aCellDrawsAnImageOfEitherKind() {
        Image[] images = images(file(3), image(5));
        assertEquals(3, images[0].getWidth(null));
        assertEquals(5, images[1].getWidth(null));
    }

    // an icon of a font has no file: it is drawn as the unknown image, as such an icon given in the design is
    @Test
    public void aCellTakesAFontIcon() {
        assertNotNull(images(new AppImage("fa fa-user", null, null))[0]);
    }

    @Test
    public void aCellWithNoFileToDrawHasNoImage() {
        assertArrayEquals(new Image[2], images(new AppImage(null, "https://example.invalid/image.png", null), null));
    }
}
