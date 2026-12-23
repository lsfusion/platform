package lsfusion.gwt.client.form.object.table.grid.controller;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.grid.view.GGridTable;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;

import java.util.ArrayList;

// THE SELECTION OF A GRID'S ROWS AS WHAT DRAWS THE ROWS KEEPS IT - the rows a React view draws
// (GReactFormData.GridRowsPart), or the platform's table (GGridTable) -: what the calls that state the selection and
// its clipboard, a view's member's and the form's controller's (GReactFormData.changeGridObject and on), ask of it
public interface GGridSelectionController {
    // its rows, each by its place: the current one, and what it has of them as selected - the server's, shown at once
    int getRowCount();
    GGroupObjectValue getRowKey(int row);
    int getRow(GGroupObjectValue key);
    int getCurrentRow();
    boolean hasRowSelection();
    NativeHashMap<GGroupObjectValue, PValue> getRowSelectValues();
    void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys);

    // its columns, each by its place, with its property and its key - EMPTY but of a property grouped in COLUMNS - and
    // whether the user can move to it, which a call names one of (GReactFormData.readGridColumn): the current one, and
    // the range selected, its own - what a change of the range changes of the columns the form reads as selected
    int getColumnCount();
    GPropertyDraw getProperty(int column);
    GGroupObjectValue getColumnKey(int column);
    boolean isFocusable(int column);
    int getSelectedColumn();
    void updateCurrentColumn(int column);
    int getStartSelectColumn();
    int getEndSelectColumn();
    ArrayList<GGridTable.ColumnSelection> updateColumnSelection(int newStart, int newEnd);
    // ... and both as a change of the columns leaves them (GGridSelection.SelectedColumns.keepSelection), set
    // without a word: the form is told after
    void setSelection(int current, int start, int end);

    // its cells, as the clipboard takes them: whether a column's are any of them, what one holds - of a selection, its
    // options -, and the pattern its text is copied and pasted by - of a row it has not too
    boolean isClipboardColumn(int column);
    PValue getValueAt(int row, int column);
    String getPattern(int row, int column);
}
