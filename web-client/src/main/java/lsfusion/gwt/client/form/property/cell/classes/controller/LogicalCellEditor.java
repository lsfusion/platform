package lsfusion.gwt.client.form.property.cell.classes.controller;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.user.client.Event;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.form.event.GMouseStroke;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.classes.view.InputBasedCellRenderer;
import lsfusion.gwt.client.form.property.cell.classes.view.LogicalCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;
import lsfusion.gwt.client.form.property.cell.view.RenderContext;
import lsfusion.gwt.client.view.MainFrame;

// flips what the cell has drawn - its checkbox, or a custom renderer's drawing - once, and commits; where nothing is drawn
// (the input dialog), draws a checkbox of its own (needReplace, as InputBasedCellEditor), toggled by a click or Space as
// often as the user wants, the value committed by Enter (or the dialog's OK)
public class LogicalCellEditor extends RequestReplaceValueCellEditor {

    private boolean threeState;

    private InputElement inputElement; // the checkbox of its own

    public LogicalCellEditor(EditManager editManager, boolean threeState) {
        super(editManager);
        this.threeState = threeState;
    }

    private boolean needReplace(Element cellParent) {
        return InputBasedCellRenderer.getInputElement(cellParent) == null && !CellRenderer.isCustomElement(cellParent);
    }

    @Override
    public boolean needReplace(Element cellParent, RenderContext renderContext) {
        return needReplace(cellParent);
    }

    @Override
    public void render(Element cellParent, RenderContext renderContext, PValue oldValue, Integer renderedWidth, Integer renderedHeight) {
        inputElement = GwtClientUtils.createInputElement("checkbox");
        cellParent.appendChild(inputElement);
    }

    @Override
    public void start(EventHandler handler, Element parent, RenderContext renderContext, boolean notFocusable, PValue oldValue) {
        if (needReplace(parent)) {
            value = oldValue;
            LogicalCellRenderer.updateInput(inputElement, value, threeState);
            FocusUtils.focus(inputElement, FocusUtils.Reason.REPLACE);
            return;
        }

        MainFrame.preventDblClickAfterClick(parent);

        value = getNextValue(oldValue, threeState);

        // there are two ways to make checkbox readonly (and we need this, since we use "different" events as a change events)
        // pointer-events:none, but in that case mouse events won't work without a wrapper
        // commit changes after change in the control is done (CHANGE event) that
        if(!( // it's important to delay only that events that will lead to the CHANGE event (otherwise there will be no CHANGE event to wait)
            Event.getCurrentEvent() == handler.event &&
            InputBasedCellRenderer.getInputEventTarget(parent, handler.event) != null &&
            (GMouseStroke.isChangeEvent(handler.event)
            || GKeyStroke.isLogicalInputChangeEvent(handler.event)))) {
            // a custom renderer draws no input of the platform's: what it has drawn is flipped all the same
            assert InputBasedCellRenderer.getInputElement(parent) == null || InputBasedCellRenderer.getInputElementType(InputBasedCellRenderer.getInputElement(parent)).isLogical();
            commit(parent);
        }
    }

    @Override
    public void onBrowserEvent(Element parent, EventHandler handler) {
        if(GKeyStroke.isChangeEvent(handler.event)) {
            if (needReplace(parent)) { // toggled: the next value, drawn as the cell draws it (three states included)
                value = getNextValue(value, threeState);
                LogicalCellRenderer.updateInput(inputElement, value, threeState);
            } else
                commit(parent);
            handler.consume();
        } else if (needReplace(parent)) {
            if (GMouseStroke.isEvent(handler.event) || GKeyStroke.isLogicalInputChangeEvent(handler.event)) // the click or Space that toggles it is the checkbox's own
                handler.consume(true, false);
            else
                super.onBrowserEvent(parent, handler);
        }
    }

    private PValue value;
    @Override
    public PValue getCommitValue(Element parent, Integer contextAction) {
        return value;
    }

    @Override
    public void stop(Element parent, boolean cancel, boolean blurred) {
        value = null;
        inputElement = null;
    }

    private PValue getNextValue(PValue value, boolean threeState) {
        if (threeState) {
            Boolean value3s = PValue.get3SBooleanValue(value);
            Boolean nextValue3s;
            if (value3s == null)
                nextValue3s = true;
            else if (value3s)
                nextValue3s = false;
            else
                nextValue3s = null;
            return PValue.getPValue(nextValue3s);
        } else {
            return PValue.getPValue(!PValue.getBooleanValue(value));
        }
    }
}
