package lsfusion.gwt.client.form.design.view;

import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.base.view.FlexPanel;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.design.GFormComponent;
import lsfusion.gwt.client.form.design.view.flex.FlexTabbedPanel;

import java.util.ArrayList;

public class TabbedContainerView extends GAbstractContainerView {

    protected final FlexTabbedPanel panel;

    protected final ArrayList<GComponent> visibleChildren = new ArrayList<>();

    // the tab the server has active, as far as the client knows: selecting it sends nothing
    protected GComponent currentChild;

    private final GFormController formController;

    public TabbedContainerView(final GFormController formController, final GContainer container) {
        super(container);

        assert container.tabbed;

        this.formController = formController;

        panel = new FlexTabbedPanel(null, vertical, false);

        panel.setSelectionHandler(index -> onTabSelected(index, true, true));
    }

    @Override
    protected Widget wrapBorderImpl(int index) {
//      this wrapping is necessary because:
//          we want border around the container
//          we want padding (not margin) to be "scrolled"
//          updateContainersVisibility (automatical showing / hiding containers) uses setVisible, as well as TabbedDeckPanel (switching widgets), so they conflict with each other (however in current implementation only for base components)
        FlexPanel proxyPanel = new FlexPanel(!vertical);
        GwtClientUtils.addClassName(proxyPanel, "tab-pane");
        return proxyPanel;
    }

    private int getTabIndex(GComponent component) {
        for(int i=0,size=visibleChildren.size();i<size;i++)
            if(visibleChildren.get(i).equals(component))
                return i;
        return -1;
    }

    public void activateTab(GComponent component) {
        int index = getTabIndex(component);
        if(index >= 0) {
            panel.selectTab(index);
        }
    }

    // a tab the server has made active (ACTIVATE TAB), before the layout: selected with nothing sent, by the layout
    // where the panel selects a tab (ensureTabSelection), else after it (activateServerTab) - not before it, which a
    // tab the same answer hides would leave with no tab selected, the panel then selecting its first one
    public void setActiveTab(GComponent component) {
        currentChild = component;
    }

    // a tab the server has made active, selected after the layout once it is shown: only while it is the server's tab -
    // a later one of the container, reported or the user's, takes its place, and selecting this one would send it. One
    // the layout does not show - SHOWIF hides it, or nothing in it is shown - leaves the panel on the tab it shows, which
    // is sent with no TAB event, the user having chosen nothing: the server reads the data of its active tab only, so
    // that of the tab shown would stay as it was, and selecting the tab shown sends nothing; with the event, an ON TAB
    // of the tab shown that activates the tab not shown would have it sent again, and so on
    public void activateServerTab(GComponent component) {
        if (component.equals(currentChild)) {
            int index = getTabIndex(component);
            if (index >= 0)
                panel.selectTab(index);
            else
                onTabSelected(panel.getSelectedTab(), false, false);
        }
    }

    // the last tab, selected as if the user picked it: sent to the server (unless it is a form's), which reads a tab's
    // data only while the tab is active
    public void activateLastTab() {
        int index = visibleChildren.size() - 1;
        if(index >= 0)
            selectOwnTab(index);
    }

    // a tab the client selects by itself, on an answer that hides the one selected or closes its form: sent before the
    // moves waiting, which may have another tab activated, and so before the panel selects it - its own selection then
    // sends nothing, and the layout goes after it
    private void selectOwnTab(int index) {
        onTabSelected(index, true, false);
        panel.selectTab(index);
    }

    // the tab selected, the server's from now on, sent unless it is the server's already: with its TAB event, but where
    // the client keeps it shown in place of the server's tab (activateServerTab), and after the moves waiting
    // (GFormController.asyncDispatch), but where the client itself selects it
    protected void onTabSelected(int selectedIndex, boolean event, boolean commitDelayed) {
        if (selectedIndex >= 0) {
            GComponent selectedChild = visibleChildren.get(selectedIndex);
            if (currentChild != selectedChild && !(selectedChild instanceof GFormComponent)) {
                currentChild = selectedChild;
                formController.setTabActive(container, selectedChild, event, commitDelayed);
            }
        }
    }

    @Override
    protected void addImpl(int index) {
        //adding is done in updateLayout()
    }

    @Override
    protected void removeImpl(int index) {
        int visibleIndex = visibleChildren.indexOf(children.get(index));
        if (visibleIndex != -1) {
            removeTab(visibleIndex);
        }
    }

    @Override
    public Widget getView() {
        return panel;
    }

    @Override
    public void updateLayout(long requestIndex, boolean[] childrenVisible) {
        for (int i = 0, size = children.size(); i < size; i++) {
            GComponent child = children.get(i);

            int index = visibleChildren.indexOf(child);
            if (childrenVisible[i]) {
                if (index == -1)
                    insertTab(child, i);
            } else if (index != -1) {
                removeTab(index);
            }
        }
        ensureTabSelection();

        super.updateLayout(requestIndex, childrenVisible);
    }

    private void insertTab(GComponent child, int i) {
        int index = GwtSharedUtils.relativePosition(child, children, visibleChildren);
        visibleChildren.add(index, child);
        // just like in grid it's not clear how to manage inline elements, so we'll just assert that there are no such elements in the tabbed container
        // a child with no caption of its own - a table, a toolbar, a property whose caption is not aligned - has a tab with
        // an empty title, as a container with no caption has
        CaptionWidget caption = childrenCaptions.get(i);
        panel.insertTab(caption != null ? caption.widget.widget : null, index, beforeIndex -> addChildrenWidget(panel, i, beforeIndex));
    }

    private void removeTab(int visibleIndex) {
        visibleChildren.remove(visibleIndex);
        panel.removeTab(visibleIndex, index -> removeChildrenWidget(panel, visibleIndex, index));
    }

    // the tab the server has active if it is shown, else the first one, which is then sent as the client's choice
    private void ensureTabSelection() {
        if (panel.getSelectedTab() == -1 && panel.getTabCount() != 0) {
            int index = visibleChildren.indexOf(currentChild);
            selectOwnTab(index >= 0 ? index : 0);
        }
    }

    public boolean isTabVisible(GComponent component) {
        return visibleChildren.contains(component);
    }

    // the tab selected, as the panel shows it - none while it shows no tab -, whoever selected it: the user, a call
    // (activateTab), the server (setActiveTab) - not currentChild, the server's tab, which may be one not shown
    public GComponent getSelectedTab() {
        int index = panel.getSelectedTab();
        return index >= 0 ? visibleChildren.get(index) : null;
    }
}
