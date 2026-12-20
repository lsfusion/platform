package lsfusion.gwt.client.form.property.cell.classes.controller;

import com.google.gwt.dom.client.Element;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.async.GInputListAction;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;

public interface RequestValueCellEditor extends RequestCellEditor {

    static boolean hasCustomEditor(String customChangeFunction) {
        return customChangeFunction != null && !customChangeFunction.equals("DEFAULT");
    }

    static RequestValueCellEditor create(EditManager editManager, GPropertyDraw property, GType type, GInputList inputList, GInputListAction[] inputListActions, EditContext editContext, boolean multipleInput, String customChangeFunction) {
        if (hasCustomEditor(customChangeFunction)) // see LsfLogics.g propertyCustomView rule
            return CustomReplaceCellEditor.create(editManager, property, type, customChangeFunction);
        return type.createCellEditor(editManager, property, property.echoSymbols ? null : inputList, // no dropdown of a property shown as echo symbols
                inputListActions, editContext, multipleInput);
    }

    PValue getCommitValue(Element parent, Integer contextAction) throws InvalidEditException;

    // whether the editor can supply a value on demand (commit(parent)), as an OK button asks; false when it commits
    // only on its own (an upload finishing, a custom editor's controller.commit(value))
    default boolean hasCommitValue() {
        return true;
    }

    default GUserInputResult getCommitResult(Element parent, Integer contextAction) throws InvalidEditException {
        return GUserInputResult.singleValue(getCommitValue(parent, contextAction), contextAction);
    }

    void commitValue(PValue value);

    void setDeferredCommitOnBlur(boolean deferredCommitOnBlur);

    void setCancelTheSameValueOnBlur(Object oldValue);
}
