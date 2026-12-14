package lsfusion.gwt.client.base.view;

import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.jsni.NativeHashMap;

// widgets kept attached in a panel - so GWT attaches them, and they have events and sizes, wherever their elements are -,
// grouped by a key into a panel of their own each, inside that one: made as the first widget of its key comes, dropped
// as the last one goes. A GWT panel finds the child it removes by walking all of them, so a panel of thousands - a
// group's per-row renderers, every row's of every property - makes removing many of them quadratic, while a panel per
// key walks only that key's
public class AttachPanels<K> {

    private final ResizableComplexPanel parent;
    private final NativeHashMap<K, ResizableComplexPanel> panels = new NativeHashMap<>();

    public AttachPanels(ResizableComplexPanel parent) {
        this.parent = parent;
    }

    // the panel a widget of the key is attached to, and removed from
    public ResizableComplexPanel get(K key) {
        ResizableComplexPanel panel = panels.get(key);
        if (panel == null) {
            panel = new ResizableComplexPanel() {
                @Override
                public boolean remove(Widget widget) {
                    boolean removed = super.remove(widget);
                    if (removed && getWidgetCount() == 0) {
                        panels.remove(key); // first: a widget of the key attached as this one goes gets a panel of its own
                        removeFromParent();
                    }
                    return removed;
                }
            };
            parent.add(panel);
            panels.put(key, panel);
        }
        return panel;
    }
}
