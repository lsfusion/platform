package lsfusion.gwt.client.navigator.view;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.base.view.ReactRoot;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.controller.GINavigatorController;
import lsfusion.gwt.client.navigator.window.GNavigatorWindow;

import java.util.LinkedHashSet;

// WINDOW ... CUSTOM 'Name': a React component draws this window's elements instead of the standard toolbar. It gets the
// same bucket the standard view renders - the window's elements, which depend on what is selected elsewhere - and the
// navigator controller, whose activate() does what clicking an element does.
public class ReactNavigatorView extends ParkedNavigatorView {

    private final ReactRoot root;
    private JavaScriptObject lastData; // the projection last built, so an unchanged entry can keep its reference

    public ReactNavigatorView(GNavigatorWindow window, GINavigatorController navigatorController) {
        super(window, navigatorController);

        // the crossing BACK to the platform: the component renders the host node, we fill it with the standard button
        root = new ReactRoot(window.custom, navigatorController.getController(), buttons.placement());
        // nothing is pushed here: what the window draws is a bucket the navigator works out, and it has worked out none
        // yet, so an empty one would say "nothing to draw" about a window that may well have elements. Its first update
        // refreshes every window - one with nothing in it too, with an empty bucket - and that is what draws it

        root.mountWhileAttached(panel);
    }

    // the depth is the standard toolbar's tree indent, while a component lays its buttons out itself - in a row, in a tree
    // of its own: where a placed button goes, and how deep it looks, is the component's
    @Override
    int buttonLevel(int level) {
        return 0;
    }

    @Override
    public void refresh(LinkedHashSet<GNavigatorElement> elements, GNavigatorElement selected) {
        buttons.refresh(elements, selected); // so that <Platform name/> has a standard button to place
        root.updateData(lastData = ReactRoot.reuse(lastData, buildData(elements, selected)));
    }

    // the projection is built from the BUCKET, not from the element tree: a child that crossed into another window, or
    // one gated out because its parent is not selected, is not this window's to draw and must not leak into it. What the
    // navigator's state gives of the window (GNavigatorController.getWindowsState)
    public static JavaScriptObject buildData(LinkedHashSet<GNavigatorElement> elements, GNavigatorElement selected) {
        JavaScriptObject data = createData();
        for (GNavigatorElement element : elements) {
            String image = element.image != null ? element.image.createImageHTML() : null;
            JavaScriptObject entry = createEntry(data, element.canonicalName, element.caption, image,
                    element.platformDrawn, element.elementClass, element.hide, element.isFolder(),
                    element.equals(selected));
            for (GNavigatorElement child : element.children)
                if (elements.contains(child))
                    addChild(entry, child.canonicalName);

            if (!elements.contains(element.parent)) // the same root elements the standard view draws, children hang off them
                addRoot(data, element.canonicalName);
        }
        return data;
    }

    private static native JavaScriptObject createData()/*-{
        return { root: [], byName: {} };
    }-*/;

    // `name` is on the entry itself, so an entry passed around alone still knows what it is called - `root` and
    // `children` are arrays of names, and without it every consumer had to carry the key beside the entry.
    // A NOCUSTOM element is DRAWN by the platform, so what only its button uses - its class - is not on the entry: it
    // carries what the component may still want around the button it places - what the element is, a folder or not,
    // and whether it is selected, which the navigator's state says of every element too -, and `hidden`, which hides
    // the host of that button (usePlatform): the window draws no button for an element SHOWIF hides, so the host would
    // wait for one on the page, empty
    private static native JavaScriptObject createEntry(JavaScriptObject data, String canonicalName, String caption, String image,
                                                boolean platformDrawn, String elementClass, boolean hidden, boolean folder, boolean selected)/*-{
        var entry = platformDrawn
                ? { name: canonicalName, caption: caption, image: image, hidden: hidden, folder: folder, selected: selected,
                    platformDrawn: true, children: [] }
                : { name: canonicalName, caption: caption, image: image, elementClass: elementClass,
                    hidden: hidden, folder: folder, selected: selected, children: [] };
        data.byName[canonicalName] = entry;
        return entry;
    }-*/;

    private static native void addChild(JavaScriptObject entry, String canonicalName)/*-{
        entry.children.push(canonicalName);
    }-*/;

    private static native void addRoot(JavaScriptObject data, String canonicalName)/*-{
        data.root.push(canonicalName);
    }-*/;

}
