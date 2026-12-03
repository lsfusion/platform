package lsfusion.gwt.client.navigator.view;

import com.google.gwt.user.client.ui.ComplexPanel;
import com.google.gwt.user.client.ui.RootLayoutPanel;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.base.view.ImageButton;
import lsfusion.gwt.client.base.view.NavigatorImageButton;
import lsfusion.gwt.client.navigator.GNavigatorAction;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.GNavigatorFolder;
import lsfusion.gwt.client.navigator.controller.GINavigatorController;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.navigator.window.GNavigatorWindow;
import lsfusion.gwt.client.navigator.window.view.WindowsController;

import java.util.ArrayList;
import java.util.function.Predicate;

public abstract class MobileNavigatorView {

    protected final GINavigatorController navigatorController;
    protected final WindowsController windowsController;

    protected final static Predicate<GNavigatorWindow> ANY = navigatorWindow -> true;

    protected GNavigatorWindow logo;
    protected GNavigatorWindow system;
    protected GNavigatorWindow toolbar;


    protected static class RootPanels {

        ComplexPanel mainPanel;

        Predicate<GNavigatorWindow>[] windows;
        ComplexPanel[] windowPanels;
        GAbstractWindow[] cssWindows;

        public RootPanels(ComplexPanel mainPanel, Predicate<GNavigatorWindow>[] windows, ComplexPanel[] windowPanels, GAbstractWindow[] cssWindows) {
            this.mainPanel = mainPanel;
            this.windows = windows;
            this.windowPanels = windowPanels;
            this.cssWindows = cssWindows;
        }
    }

    protected MobileNavigatorView(ArrayList<GNavigatorWindow> navigatorWindows, WindowsController windowsController, GINavigatorController navigatorController) {
        this.navigatorController = navigatorController;
        this.windowsController = windowsController;

        for(GNavigatorWindow navigatorWindow : navigatorWindows) {
            if(navigatorWindow.isLogo())
                logo = navigatorWindow;
            if(navigatorWindow.isSystem())
                system = navigatorWindow;
            if(navigatorWindow.isToolbar())
                toolbar = navigatorWindow;
        }

        RootPanels rootPanels = initRootPanels();

        for(int i=0;i<rootPanels.windows.length;i++) {
            createChildrenMenuItems(rootPanels.windowPanels[i], rootPanels.windows[i], navigatorController.getRoot(), -1);
        }

        ComplexPanel mainPanel = rootPanels.mainPanel;
        GAbstractWindow[] cssWindows = rootPanels.cssWindows;

        if(cssWindows != null) // updating window classes after the windows have already added to the DOM
            for(GAbstractWindow cssWindow : cssWindows)
                windowsController.updateElementClass(cssWindow);
        windowsController.initNavigatorRootView(mainPanel);
        RootLayoutPanel.get().add(mainPanel);
        enable(mainPanel);
    }

    private final NativeSIDMap<GNavigatorElement, NavigatorImageButton> navigatorItems = new NativeSIDMap<>();

    protected void createNavigatorItem(ComplexPanel panel, GNavigatorElement navigatorElement, int level) {
        boolean isFolder = navigatorElement instanceof GNavigatorFolder;
        NavigatorImageButton button = new NavigatorImageButton(navigatorElement, false, isFolder, level, false); // somewhy folder should be span (otherwise there are some odd borders to the right)
        navigatorItems.put(navigatorElement, button);

        panel = wrapMenuItem(panel, level, button);
        panel.add(button);

        if (isFolder) {
            ComplexPanel subMenuPanel = initFolderPanel(button);

            createChildrenMenuItems(subMenuPanel, ANY, navigatorElement, level);

            panel.add(subMenuPanel);
        } else {
            button.addClickHandler(event -> navigatorController.openElement((GNavigatorAction) navigatorElement, event.getNativeEvent()));
        }
    }

    // the navigator's changes reach the menu as they reach the navigator's views (GNavigatorController.update): once
    // they are all written into the elements, every button reads its element anew, and an element is shown only while
    // neither it nor a folder above it is hidden, as a view draws a window's elements (GAbstractNavigatorView.forEachDrawn)
    // - carried down, since a view may keep a folder's elements beside its item rather than inside it
    public void refresh() {
        refresh(navigatorController.getRoot(), 0, true);
    }

    private void refresh(GNavigatorElement parent, int level, boolean parentDrawn) {
        for (GNavigatorElement element : parent.children) {
            NavigatorImageButton button = navigatorItems.get(element);
            button.change(element, level, false);

            boolean drawn = parentDrawn && !element.hide;
            getMenuItem(button).setVisible(drawn);
            refresh(element, level + 1, drawn);
        }
    }

    protected void createChildrenMenuItems(ComplexPanel subMenuPanel, Predicate<GNavigatorWindow> window, GNavigatorElement navigatorElement, int level) {
        for (GNavigatorElement child : navigatorElement.children) {
            if(window.test(child.window))
                createNavigatorItem(subMenuPanel, child, level + 1);
        }
    }

    protected abstract RootPanels initRootPanels();

    protected abstract ComplexPanel initFolderPanel(NavigatorImageButton button);

    protected abstract ComplexPanel wrapMenuItem(ComplexPanel panel, int level, ImageButton button);

    // the element's item in the menu, which SHOWIF hides: the button, or what the view wraps it in
    protected abstract Widget getMenuItem(NavigatorImageButton button);

    protected abstract void enable(ComplexPanel navBarPanel);

    public abstract void openNavigatorMenu();

    public abstract void closeNavigatorMenu();
}
