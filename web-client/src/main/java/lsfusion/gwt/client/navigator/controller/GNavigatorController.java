package lsfusion.gwt.client.navigator.controller;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.GNavigatorScheduler;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.controller.remote.action.RequestAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.controller.remote.action.navigator.ContinueNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.ExecuteNavigatorSchedulerAction;
import lsfusion.gwt.client.controller.remote.action.navigator.GetNavigatorAsyncValues;
import lsfusion.gwt.client.controller.remote.action.navigator.ThrowInNavigatorAction;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.navigator.GNavigatorAction;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.view.GAbstractNavigatorView;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.navigator.window.GNavigatorWindow;
import lsfusion.gwt.client.view.MainFrame;

import java.util.*;
import java.util.function.Predicate;

public abstract class GNavigatorController implements GINavigatorController {
    private final FormsController formsController;

    private GNavigatorElement root;
    LinkedHashMap<GNavigatorWindow, GAbstractNavigatorView> views = new LinkedHashMap<>();
    // hack, but it's easier to do it this way
    private NativeSIDMap<GNavigatorWindow, Widget> mobileViews = new NativeSIDMap<>();
    // kept here and not in the views, since a window's contents are the subtree of the selected element of ANOTHER
    // window - a view owning it would let one renderer empty every window hanging off it
    NativeSIDMap<GNavigatorWindow, GNavigatorElement> selected = new NativeSIDMap<>();

    public GNavigatorController(FormsController formsController) {
        this.formsController = formsController;
    }

    public void initializeNavigatorViews(List<GNavigatorWindow> windows) {
        for (GNavigatorWindow window : windows) {
            views.put(window, window.createView(this));
        }
    }
    public void initMobileNavigatorView(GNavigatorWindow window, Widget widget) {
        mobileViews.put(window, widget);
    }

    public void initializeNavigatorSchedulers(List<GNavigatorScheduler> navigatorSchedulers) {
        for(GNavigatorScheduler navigatorScheduler : navigatorSchedulers) {
            scheduleNavigatorScheduler(navigatorScheduler);
        }
    }

    private void scheduleNavigatorScheduler(GNavigatorScheduler navigatorScheduler) {
        Scheduler.get().scheduleFixedPeriod(() -> {
            executeNavigatorSchedulerAction(navigatorScheduler, () -> {
                if (!navigatorScheduler.fixed) {
                    scheduleNavigatorScheduler(navigatorScheduler);
                }
            });
            return navigatorScheduler.fixed;
        }, navigatorScheduler.period * 1000);
    }

    private void executeNavigatorSchedulerAction(GNavigatorScheduler navigatorScheduler, Runnable onSuccess) {
        MainFrame.syncDispatch(new ExecuteNavigatorSchedulerAction(navigatorScheduler), new GwtActionDispatcher.ServerResponseCallback(false) {
            @Override
            protected GwtActionDispatcher getDispatcher() {
                return formsController.getDispatcher();
            }

            @Override
            protected Runnable getOnRequestFinished() {
                if(onSuccess != null)
                    return onSuccess;
                return super.getOnRequestFinished();
            }
        }, false);
    }

    public void continueServerInvocation(long requestIndex, Object actionResult, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
        MainFrame.syncDispatch(new ContinueNavigatorAction(actionResult, requestIndex, continueIndex), callback, true);
    }

    public void throwInServerInvocation(long requestIndex, Throwable throwable, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
        MainFrame.syncDispatch(new ThrowInNavigatorAction(throwable, requestIndex, continueIndex), callback, true);
    }

    public void getInputAsyncValues(String value, AsyncCallback<GFormController.GAsyncResult> callback) {
        MainFrame.navigatorDispatchAsync.getInputAsyncValues(index -> new GetNavigatorAsyncValues(value, index), callback);
    }

    @Override
    public GNavigatorElement getRoot() {
        return root;
    }

    private JavaScriptObject controller;

    public void setController(JavaScriptObject controller) {
        this.controller = controller;
    }

    @Override
    public JavaScriptObject getController() {
        return controller;
    }

    public void setRoot(GNavigatorElement root) {
        this.root = root;
    }

    // the element of a name, the root too - a change of its SHOWIF, caption, image or class names it
    // (GElementNavigator.update) -, as the desktop client finds one (ClientNavigatorElement.findElementByCanonicalName)
    public GNavigatorElement getElement(String canonicalName) {
        return getElement(root, canonicalName);
    }

    private GNavigatorElement getElement(GNavigatorElement element, String canonicalName) {
        if (element.canonicalName.equals(canonicalName))
            return element;
        for (GNavigatorElement child : element.children) {
            GNavigatorElement found = getElement(child, canonicalName);
            if (found != null)
                return found;
        }
        return null;
    }

    public Widget getNavigatorWidgetView(GNavigatorWindow window) {
        if(MainFrame.mobile)
            return mobileViews.get(window);

        return views.get(window).getView();
    }

    boolean firstUpdate = true;
    @Override
    public void update() {
        Map<GNavigatorWindow, LinkedHashSet<GNavigatorElement>> selectedElements = getWindowElements();

        Map<GAbstractWindow, Boolean> visibleElements = new HashMap<>();
        for (Map.Entry<GNavigatorWindow, LinkedHashSet<GNavigatorElement>> entry : selectedElements.entrySet()) {
            GNavigatorWindow window = entry.getKey();
            GAbstractNavigatorView view = views.get(window);
            if (view != null) {
                view.refresh(entry.getValue(), selected.get(window));
                // a standard strip with nothing to draw is hidden, but a custom one is given the empty bucket and
                // decides for itself - it is the only place an application can draw "pick a section", loading, and such
                // the root strip stays even when empty: unlike logo/system it is not auto-sized along the navbar, so
                // it always keeps its declared flex share and is the one that keeps the logo at the start and the
                // system icons at the end
                visibleElements.put(window, window.visible && (window.isCustom() || window.isRoot()
                        || entry.getValue().stream().anyMatch(element -> element.getHiddenBy() == null)));
            }
        }
        updateVisibility(visibleElements);

        if (firstUpdate) {
            firstUpdate = false; // before activating, since activate() runs update() again
            for (GNavigatorWindow navigatorWindow : views.keySet()) {
                if (navigatorWindow.isRoot()) {
                    GNavigatorElement firstFolder = getFirstFolder(selectedElements.get(navigatorWindow));
                    if (firstFolder != null)
                        activate(firstFolder, null);
                }
            }
        }
    }

    // the elements each window is given - what it draws, the subtree of the element selected in another window it
    // hangs off included, hidden ones too, which its view skips -: what update hands the views, and what the navigator's
    // state lists (GNavigatorState)
    Map<GNavigatorWindow, LinkedHashSet<GNavigatorElement>> getWindowElements() {
        Map<GNavigatorWindow, LinkedHashSet<GNavigatorElement>> selectedElements = new HashMap<>();

        for (GNavigatorWindow wind : views.keySet()) {
            selectedElements.put(wind, new LinkedHashSet<GNavigatorElement>());
        }

        // looking for "active" (selected) elements
        if(root != null) {
            for (GNavigatorElement element : root.children)
                fillSelectedElements(element, root.window, drawWindow -> false, selectedElements);
        }
        return selectedElements;
    }

    // the first folder the root window draws: a hidden one would open to nothing (GAbstractNavigatorView.forEachDrawn)
    private GNavigatorElement getFirstFolder(LinkedHashSet<GNavigatorElement> elements) {
        for (GNavigatorElement element : elements)
            if (element.isFolder() && !elements.contains(element.parent) && element.getHiddenBy() == null) // only root elements, children are drawn recursively
                return element;
        return null;
    }

    private void fillSelectedElements(GNavigatorElement currentElement, GNavigatorWindow drawWindow, Predicate<GNavigatorWindow> checkNotSelected, Map<GNavigatorWindow, LinkedHashSet<GNavigatorElement>> result) {
        GNavigatorWindow drawChildrenWindow = drawWindow;

        if(currentElement.window != null) {
            drawChildrenWindow = currentElement.window;
            if (currentElement.parentWindow)
                drawWindow = drawChildrenWindow;
        }

        if(checkNotSelected.test(drawWindow))
            return;

        result.get(drawWindow).add(currentElement);

        final GNavigatorWindow fDrawWindow = drawWindow;
        for (GNavigatorElement element : currentElement.children) {
            fillSelectedElements(element, drawChildrenWindow,
                    // if window has changed and the parent element is not selected - we're not drawing the child element
                    childDrawWindow -> childDrawWindow != fDrawWindow && selected.get(fDrawWindow) != currentElement,
                    result);
        }
    }

    @Override
    public Long activate(GNavigatorElement element, NativeEvent nativeEvent) {
        if (element.isFolder()) {
            resetSelectedElements(element);
            selected.put(element.getDrawWindow(), element);

            update();

            onSelectedElement(element);
            return null;
        } else
            return openElement((GNavigatorAction) element, nativeEvent);
    }

    @Override
    public Long openElement(GNavigatorAction element, NativeEvent nativeEvent) {
        Long requestIndex = formsController.executeNavigatorAction(element, nativeEvent, element.asyncExec == null);
        // ... and the menu of the mobile layout closed: a click on an action in it comes here, and so does activate
        MainFrame.closeNavigatorMenu();
        return requestIndex;
    }

    private void onSelectedElement(GNavigatorElement selectedElement) {
        NativeSIDMap<GNavigatorWindow, Boolean> childrenWindows = new NativeSIDMap<>();
        for (GNavigatorElement element : selectedElement.children) {
            GNavigatorWindow elementWindow = element.getDrawWindow();
            if(elementWindow != null)
                childrenWindows.put(elementWindow, true);
        }
        childrenWindows.foreachKey(child -> views.get(child).onParentSelected());

        GNavigatorWindow selectedWindow = selectedElement.getDrawWindow();
        if(selectedWindow != null)
            views.get(selectedWindow).onSelected();
    }

    // an ancestor (or self) is kept, so that switching to a deep element collapses the sibling branches with their
    // descendant windows, but not the chain leading to that element
    private void resetSelectedElements(GNavigatorElement newSelectedElement) {
        List<GNavigatorWindow> reset = new ArrayList<>();
        selected.foreachEntry((window, element) -> {
            if (element.findChild(newSelectedElement) == null)
                reset.add(window);
        });
        for (GNavigatorWindow window : reset)
            selected.remove(window);
    }
}
