package lsfusion.gwt.client.navigator.controller;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.base.GDebugPoint;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.view.GFormState;
import lsfusion.gwt.client.form.view.FormContainer;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.view.ReactNavigatorView;
import lsfusion.gwt.client.navigator.window.GNavigatorWindow;
import lsfusion.gwt.client.view.MainFrame;

import java.util.LinkedHashSet;
import java.util.Map;

import static lsfusion.gwt.client.base.GwtClientUtils.*;

// THE NAVIGATOR'S STATE, what its controller's state() gives - a snapshot, plain data, as a form's is (GFormState): the
// open forms, by the address a call of a form takes, and the navigator's windows, with the elements `activate` takes -
// in the mobile layout, which has none, its menu of all of them (MobileNavigatorView), as a window's elements are given:
// every element under the root, a folder's opening in place, none selected
public class GNavigatorState {

    public static JavaScriptObject read(GNavigatorController navigator, FormsController forms) {
        JavaScriptObject state = newObject();
        setField(state, "forms", writeForms(forms));
        setField(state, "windows", writeWindows(navigator));
        if (MainFrame.mobile) {
            LinkedHashSet<GNavigatorElement> elements = new LinkedHashSet<>();
            addMenuElements(navigator.getRoot(), elements);
            setField(state, "menu", writeElements(elements, null));
        }
        return state;
    }
    private static void addMenuElements(GNavigatorElement folder, LinkedHashSet<GNavigatorElement> elements) {
        for (GNavigatorElement element : folder.children) {
            elements.add(element);
            addMenuElements(element, elements);
        }
    }

    // THE OPEN FORMS, in the order an address finds them in (FormsController.findForms): each form by its address
    // (GFormState.writeAddress) - whether it is the current one, and whether a form opened from it blocks it, among it -;
    // a form that has not arrived by the caption the request that opened it carried, and its name where its window knows
    // it (a docked one), `loading` - no session to call yet -, whether it is the current one too: it has opened none to
    // block it
    private static JavaScriptObject writeForms(FormsController forms) {
        FormContainer currentForm = MainFrame.getCurrentForm();
        JavaScriptObject entries = emptyArray();
        for (FormContainer formContainer : forms.findForms(null, null, null)) {
            JavaScriptObject entry = newObject();
            GFormController form = formContainer.getForm();
            if (form != null)
                GFormState.writeAddress(entry, form);
            else {
                setField(entry, "name", FormsController.getCanonicalName(formContainer));
                setField(entry, "caption", formContainer.requestedCaption);
                setField(entry, "loading", true);
                setFlag(entry, "current", formContainer == currentForm);
            }
            push(entries, entry);
        }
        return entries;
    }

    // THE NAVIGATOR'S WINDOWS: each window that is given elements (GNavigatorController.getWindowElements), by its name;
    // none in the mobile layout, where the navigator is a menu of all its elements, which update draws no window of
    private static JavaScriptObject writeWindows(GNavigatorController navigator) {
        JavaScriptObject windows = newBareObject();
        if (MainFrame.mobile)
            return windows;
        Map<GNavigatorWindow, LinkedHashSet<GNavigatorElement>> windowElements = navigator.getWindowElements();
        for (GNavigatorWindow window : navigator.views.keySet()) { // in the windows' order
            LinkedHashSet<GNavigatorElement> elements = windowElements.get(window);
            if (!elements.isEmpty())
                setField(windows, window.canonicalName, writeElements(elements, navigator.selected.get(window)));
        }
        return windows;
    }

    // ... a window's elements, as a React view of the window is given them (ReactNavigatorView.buildData), and each
    // element's debug info, which a React view is not given: what its detailed tooltip shows
    // (GNavigatorElement.getTooltipText), its name and where it is declared
    private static JavaScriptObject writeElements(LinkedHashSet<GNavigatorElement> elements, GNavigatorElement selected) {
        JavaScriptObject data = ReactNavigatorView.buildData(elements, selected);
        JavaScriptObject byName = getField(data, "byName");
        for (GNavigatorElement element : elements)
            setField(getField(byName, element.canonicalName), "debugInfo",
                    GDebugPoint.writeDebugInfo(element.canonicalName, element.creationPath, element.path));
        return data;
    }
}
