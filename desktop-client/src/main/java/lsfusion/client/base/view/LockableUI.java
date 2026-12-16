package lsfusion.client.base.view;

import javax.swing.*;
import javax.swing.plaf.LayerUI;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;

// a layer that, while locked, shows its view as it was when locked, through the effects, under a wait cursor: the view
// is hidden then, the only way to keep the key bindings of its components from working
public class LockableUI extends LayerUI<Container> {

    private final BufferedImageOp[] effects;

    private JLayer<?> layer;
    private boolean locked;
    private BufferedImage image; // the view through the effects, while locked

    public LockableUI(BufferedImageOp... effects) {
        this.effects = effects;
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        layer = (JLayer<?>) c;
    }

    public void setLocked(boolean locked) {
        if (this.locked != locked) {
            this.locked = locked;
            image = locked ? draw() : null;
            layer.getView().setVisible(!locked);
            // the glass pane, hidden by default, takes the mouse only while it has a cursor
            JPanel glassPane = layer.getGlassPane();
            glassPane.setVisible(locked);
            glassPane.setCursor(locked ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : null);
            layer.repaint();
        }
    }

    // called out of a repaint only: there a component that its parent does not paint as a child, as the hidden view,
    // draws itself through the window's buffer, onto the screen at its place
    private BufferedImage draw() {
        if (layer.getWidth() == 0 || layer.getHeight() == 0)
            return null;

        BufferedImage image = new BufferedImage(layer.getWidth(), layer.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D imageGraphics = image.createGraphics();
        layer.getView().paint(imageGraphics);
        // each effect is drawn over the image the ones before it left: where it makes pixels translucent, they blend
        // with what was there
        BufferedImage source = new BufferedImage(image.getWidth(), image.getHeight(), image.getType());
        Graphics2D sourceGraphics = source.createGraphics();
        for (BufferedImageOp effect : effects) {
            sourceGraphics.drawImage(image, 0, 0, null);
            imageGraphics.drawImage(source, effect, 0, 0);
        }
        sourceGraphics.dispose();
        imageGraphics.dispose();
        return image;
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        if (locked) {
            if (image == null || image.getWidth() != c.getWidth() || image.getHeight() != c.getHeight())
                // the layer is resized: drawn again after this repaint, see draw
                SwingUtilities.invokeLater(() -> {
                    if (locked) {
                        image = draw();
                        layer.repaint();
                    }
                });
            if (image != null)
                g.drawImage(image, 0, 0, null);
        } else
            super.paint(g, c);
    }
}
