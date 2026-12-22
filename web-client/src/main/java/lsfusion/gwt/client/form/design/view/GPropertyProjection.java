package lsfusion.gwt.client.form.design.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArray;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.view.GGridPropertyTable;
import lsfusion.gwt.client.form.property.GGroupAttributeScope;
import lsfusion.gwt.client.form.property.GGroupObjectPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GAsyncEventExec;
import lsfusion.gwt.client.form.property.async.GAsyncInput;
import lsfusion.gwt.client.form.property.cell.view.RendererType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

import static lsfusion.gwt.client.base.GwtClientUtils.emptyArray;
import static lsfusion.gwt.client.base.GwtClientUtils.hasOwnField;
import static lsfusion.gwt.client.base.GwtClientUtils.isPresent;
import static lsfusion.gwt.client.base.GwtClientUtils.newBareObject;
import static lsfusion.gwt.client.base.GwtClientUtils.newObject;
import static lsfusion.gwt.client.base.GwtClientUtils.push;
import static lsfusion.gwt.client.base.GwtClientUtils.setFlag;
import static lsfusion.gwt.client.base.GwtClientUtils.setField;

// WHAT AN ENTRY OF A PROPERTY OR A COMPONENT SAYS, by the rules of its readers: its value, the attributes its readers
// bring - each into the field the reader names, converted as it says, its design value where it brings none -,
// whether it can be changed, what it is, whether the form shows it. A React view's data writes it (GReactFormData),
// and so does the form's state (GFormState), each in its own format (GValueFormat): one set of rules, so the two say
// the same
public class GPropertyProjection {

    // a property's value, as its type converts it - a SELECTION's, whose cell holds the list of its options, as
    // ReactSelect gives it (and a view's call changes it back) -; none of an ACTION, which has no value: what the
    // server sends for one, whose button never reads it (ActionCellRenderer), stays the platform's
    public static void emitPropertyValue(JavaScriptObject target, GPropertyDraw property, PValue value, GValueFormat format) {
        if (property.isAction())
            return;
        if (property.select != null)
            ReactSelect.emit(target, property, value);
        else
            setField(target, "value", format.convert(property.getRenderType(RendererType.SIMPLE), property, value));
    }

    // whether a cell can be changed - by READONLYIF where it says so, else by the property itself (READONLY, DISABLE):
    // `disabled`, or `readOnly` - which a property with no change at all is too
    public static void emitEditability(JavaScriptObject target, GPropertyDraw property, Boolean readOnlyIf) {
        Boolean readOnly = readOnlyIf != null ? readOnlyIf : property.isReadOnly();
        if (Boolean.TRUE.equals(readOnly))
            setField(target, "disabled", true);
        else if (readOnly != null || !property.hasChangeAction)
            setField(target, "readOnly", true);
    }

    // an attribute the platform has nothing for is absent
    public static void emitPresent(JavaScriptObject target, String field, Object value) {
        if (isPresent(value))
            setField(target, field, value);
    }

    // the kind of a property's value - of a selection a text: the views of its options, which the platform's element
    // shows as text too (ReactSelect)
    public static String getTypeName(GPropertyDraw property, GValueFormat format) {
        return property.select != null ? "string" : format.getTypeName(property.getRenderType(RendererType.SIMPLE));
    }
    // ... and what a change of it is - the call a view makes for what the platform's cell does on it: a value given
    // ('input', change(value)) - typed against the list of values the platform suggests ('list', getValues(text,
    // {mode: 'change'}), then change(value)) -, or the change run with none ('exec', exec(): a form opened, an action
    // run); none where it has no change, nor where no call of a view can make it: an action that asks a value first,
    // which no call of a view can give - the agent's changeProperty gives it, the form's state saying its kind
    // (GFormState.writeFacts). A value is given where the change takes one as a call gives it (externalChangeType, by which
    // change() reads it), a WAIT one too; the list is the change's input's, which a WAIT one does not send - and none of
    // a property shown as echo symbols, whose editor the platform gives no list (GFormController.edit)
    public static String getChangeKind(GPropertyDraw property) {
        if (!property.hasChangeAction)
            return null;
        if (property.getExternalChangeType() == null)
            return "exec";
        if (property.isAction())
            return null;
        return property.getInputList() != null && !property.echoSymbols ? "list" : "input";
    }
    // WHAT THE PROPERTY IS, which a view that draws or lists it - sorts, filters it - reads: the kind of its value and its
    // class - an action, which has no value, says it is one instead -, and whether the form marks it as required. Each is
    // there while it says something: no field for a default. Not whether a user may sort by it: what a sorting can be on
    // (orderProperties) leaves out what the design says not to sort by (noSort)
    public static void emitPropertyFacts(JavaScriptObject entry, GPropertyDraw property, GValueFormat format) {
        if (property.isAction()) // it is an action - which a change runs, the platform drawing it as a button
            setField(entry, "action", true);
        else {
            setField(entry, "type", getTypeName(property, format));
            // ... and the class of its value as the language spells it: NUMERIC[14,2], DATE, TBOOLEAN, a custom class's name
            emitPresent(entry, "valueType", property.valueClassName);
        }
        // whether the form marks it as required (the design's notNull, NONULL), as its column's header shows it, and its
        // field while it can be changed (PropertyPanelRenderer.setStyles, GPropertyDraw.isEditableNotNull)
        setFlag(entry, "notNull", property.notNull);
    }
    // ... and WHAT A CHANGE OF IT DOES, which only a reader that can change it reads - a React view's entry with its
    // member, a cell component, the form's state, whose agent changes it -, not a column the platform draws, which no
    // call reaches (the platform's cell changes it): what a change of it is (getChangeKind), and whether a change of it -
    // for an action, running it - asks the user first (CONFIRM, the design's askConfirm), as the question to ask, the
    // design's askConfirmMessage or the platform's own, which the server always sends with it: the platform's own
    // editor and button ask, a view's call does not, so a view asks itself; whether its value is shown as echo
    // symbols, which its editor hides as it is typed and suggests nothing for (getChangeKind) - these readers show the
    // value too, a column the platform draws hides it in its own cells -; and the kind of the value a change of it
    // takes, where its own value's kind does not say it: the input its change asks for (getExternalChangeType), by
    // which a call reads the value it is given (convertFromJSUndefValue) - of a property shown by one value and
    // changed by another, an object's name changed by its id -, none of a selection, whose change takes its options
    // as its value has them (GReactFormData.changeCell), nor of an action, which has no value of its own
    public static void emitChangeFacts(JavaScriptObject entry, GPropertyDraw property, GValueFormat format) {
        emitPresent(entry, "change", getChangeKind(property));
        if (property.askConfirm)
            setField(entry, "askConfirm", property.askConfirmMessage);
        emitEchoSymbols(entry, property);
        if (property.select == null && !property.isAction()) {
            String changeType = format.getTypeName(property.getExternalChangeType());
            if (changeType != null && !changeType.equals(getTypeName(property, format)))
                setField(entry, "changeType", changeType);
        }
    }

    // the events of its context menu a call can run (exec's `event`), in the menu's order, each with its caption - the
    // platform's own group change and object edit among them where its menu offers them -, but one that asks a value
    // first (asksInput); none where there are none. Made once by the one that gives it to a view with a member to run
    // them - a React view's entry, a cell component -, so every snapshot has the same array
    public static JavaScriptObject getContextMenu(GPropertyDraw property) {
        JsArray<JavaScriptObject> items = emptyArray();
        LinkedHashMap<String, String> contextMenu = property.getContextMenuItems();
        if (contextMenu != null)
            for (Map.Entry<String, String> item : contextMenu.entrySet())
                if (!asksInput(property, item.getKey())) {
                    JavaScriptObject menuItem = newObject();
                    setField(menuItem, "event", item.getKey());
                    setField(menuItem, "caption", item.getValue());
                    push(items, menuItem);
                }
        return items.length() > 0 ? items : null;
    }
    // whether an event of it asks a value before it runs - its input -, which the cell it is run in asks, and a call has
    // none to ask in
    public static boolean asksInput(GPropertyDraw property, String actionSID) {
        GAsyncEventExec asyncExec = property.getAsyncEventExec(actionSID);
        return asyncExec instanceof GAsyncInput && ((GAsyncInput) asyncExec).changeType != null;
    }

    // whether the keys of the grid a column is in skip it (focusable = FALSE): a call that makes the current column -
    // changeColumn, a React view's properties.change - is refused it, as the platform's grid takes no such column
    // (DataGrid.isFocusable): of a column, a React view's entry and the form's state's, there while they do
    public static void emitFocusable(JavaScriptObject entry, GPropertyDraw property) {
        if (!GGridPropertyTable.isFocusable(property))
            setField(entry, "focusable", false);
    }

    // whether the platform shows its value as echo symbols, `*` in its place (echoSymbols, a password:
    // StringBasedCellRenderer) - in a cell and in a condition's value alike: of a reader that shows or takes the value
    // (emitChangeFacts, a property's FILTER, what a condition can be on)
    public static void emitEchoSymbols(JavaScriptObject entry, GPropertyDraw property) {
        setFlag(entry, "echoSymbols", property.echoSymbols);
    }

    public static void emitHidden(JavaScriptObject entry, boolean shown) {
        if (!shown) // an attribute like any other: there while it has a value
            setField(entry, "hidden", true);
    }

    public static void emitAttribute(JavaScriptObject entry, GPropertyReader reader, PValue pvalue, GComponent owner, GValueFormat format) {
        // the converter wants the property; a container / a group's own reader has none
        GPropertyDraw property = owner instanceof GPropertyDraw ? (GPropertyDraw) owner : null;
        Object dynamic = pvalue != null ? reader.getAttributeConverter().convert(pvalue, property, format) : null;
        Object value = isPresent(dynamic) ? dynamic : (owner != null ? reader.getStaticAttribute(owner) : null); // dynamic wins; else the static design default (also when a delivered image was cleared)
        String field = reader.getAttributeField(pvalue); // the no-value case is the reader's own default
        if (field != null && isPresent(value))
            setField(entry, field, value);
    }

    // what an entry says by column, written by `write`: on the entry itself, its one column's; or, of a property grouped
    // in COLUMNS, on `columns`, one object per column, in their order, each named as a row is (GValueFormat.writeRowKey)
    public static void emitColumns(JavaScriptObject entry, GPropertyDraw property, List<GGroupObjectValue> columnKeys, GFormObjects form,
                                   GValueFormat format, BiConsumer<JavaScriptObject, GGroupObjectValue> write) {
        if (!property.hasColumnGroupObjects()) {
            write.accept(entry, GGroupObjectValue.EMPTY);
            return;
        }
        JavaScriptObject columns = emptyArray();
        for (GGroupObjectValue columnKey : columnKeys) {
            JavaScriptObject column = format.writeRowKey(columnKey, form);
            write.accept(column, columnKey);
            push(columns, column);
        }
        setField(entry, "columns", columns);
    }

    // a row's cells of a property grouped in COLUMNS, by the column's key - any string, even __proto__
    public static JavaScriptObject getColumnCells(ArrayList<GGroupObjectValue> columnKeys, GFormObjects form, BiConsumer<JavaScriptObject, GGroupObjectValue> write) {
        JavaScriptObject cells = newBareObject();
        for (GGroupObjectValue columnKey : columnKeys) {
            JavaScriptObject cell = newObject();
            write.accept(cell, columnKey);
            setField(cells, columnKey.toKeyString(form), cell);
        }
        return cells;
    }

    // a cell's attributes - what these readers bring for it (attributeAt) - and whether it can be changed, by READONLYIF
    // where that says nothing: a React view's cell (GReactFormData.ReactPropertyEntry.emitCell) and the form's state's
    // (GFormState.writeCell), by one rule
    // - and the state's column's, with no READONLYIF: what a cell is where that says nothing
    public static void emitCellAttributes(JavaScriptObject target, GPropertyDraw property, GPropertyReader[] readers, Function<GPropertyReader, PValue> attributeAt, GValueFormat format) {
        for (GPropertyReader reader : readers)
            emitAttribute(target, reader, attributeAt.apply(reader), property, format);
        if (!hasOwnField(target, "readOnly") && !hasOwnField(target, "disabled"))
            emitEditability(target, property, null);
    }

    // the readers of these that there are - a component, a property, has not every one of them
    public static GPropertyReader[] present(GPropertyReader... readers) {
        ArrayList<GPropertyReader> present = new ArrayList<>();
        for (GPropertyReader reader : readers)
            if (reader != null)
                present.add(reader);
        return present.toArray(new GPropertyReader[0]);
    }
    // ... and those of a property of a group's rows on one side of the column / cell split (isColumnAttribute): of its
    // column, read once for all its cells, or of each cell - an ACTION's image is a cell's
    public static GPropertyReader[] getReaders(GPropertyDraw property, boolean column) {
        ArrayList<GPropertyReader> readers = new ArrayList<>();
        for (GPropertyReader reader : property.getPresentationReaders())
            if (reader != null && reader.isColumnAttribute(property) == column)
                readers.add(reader);
        return readers.toArray(new GPropertyReader[0]);
    }
    // ... and the readers of a group's own each of its rows carries - its colors, its selection
    public static GGroupObjectPropertyReader[] getRowReaders(GGroupObject group) {
        ArrayList<GGroupObjectPropertyReader> readers = new ArrayList<>();
        for (GGroupObjectPropertyReader reader : group.getPresentationReaders())
            if (reader != null && reader.getAttributeScope() == GGroupAttributeScope.ROW)
                readers.add(reader);
        return readers.toArray(new GGroupObjectPropertyReader[0]);
    }
}
