package lsfusion.gwt.client.form.object.table.grid.view;

import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.event.GChangeSelection;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.grid.controller.GGridSelectionController;
import lsfusion.gwt.client.form.object.table.view.GridDataRecord;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

// what a move or a change of the columns makes of a grid's selection, for whoever draws it - the platform's table
// (GGridTable) and a React view (GReactFormData.GridRowsPart): of its rows, a range the server keeps, of which the
// grid shows at once what it has, and of its columns, a range the grid keeps itself between the two it chose
public final class GGridSelection {

    // the rows whose selection a move from prevRow to row changes, of the rows the grid has (rowKey), by what it has
    // of them as selected (rowSelectValues): a range anew (MOVE) leaves none selected; a range run on (MOVEEND) takes
    // each row on the way as the next one is not, the row moved to selected - so it grows and shrinks
    public static NativeHashMap<GGroupObjectValue, PValue> getRowChanges(NativeHashMap<GGroupObjectValue, PValue> rowSelectValues, IntFunction<GGroupObjectValue> rowKey,
                                                                         int row, int prevRow, GChangeSelection changeSelection) {
        NativeHashMap<GGroupObjectValue, PValue> changes = new NativeHashMap<>();
        if (changeSelection == GChangeSelection.MOVE) {
            rowSelectValues.foreachEntry((key, value) -> { if(GridDataRecord.isRowSelect(value)) changes.put(key, GridDataRecord.invertSelect(value)); });
        } else {
            int dir = row >= prevRow ? 1 : -1;
            for (int i = prevRow; (dir > 0 ? i <= row : i >= row); i += dir) {
                GGroupObjectValue key = rowKey.apply(i);
                PValue selectValue = GridDataRecord.invertSelect(i == row ? null : rowSelectValues.get(rowKey.apply(i + dir)));
                if(!GwtClientUtils.nullEquals(rowSelectValues.get(key), selectValue))
                    changes.put(key, selectValue);
            }
        }
        return changes;
    }

    // the rows Select All changes, of the rows the grid has: those it has not as selected yet. One it has so already the
    // server does not say again, and the form takes what is not said of a row it waits for as the row not being selected
    // (GFormController.modifyFormChangesWithChangePropertyAsyncs)
    public static NativeHashMap<GGroupObjectValue, PValue> getAllRowChanges(NativeHashMap<GGroupObjectValue, PValue> rowSelectValues, IntFunction<GGroupObjectValue> rowKey, int rowCount) {
        NativeHashMap<GGroupObjectValue, PValue> changes = new NativeHashMap<>();
        for (int i = 0; i < rowCount; i++) {
            GGroupObjectValue key = rowKey.apply(i);
            if(!GridDataRecord.isRowSelect(rowSelectValues.get(key)))
                changes.put(key, PValue.getPValue(true));
        }
        return changes;
    }

    // the column a range starts from once a move makes a column its end: that column where a range starts anew (MOVE)
    // or there is none yet (-1), else where it started
    public static int getStartColumn(int startSelectColumn, int column, GChangeSelection changeSelection) {
        return startSelectColumn < 0 || changeSelection == GChangeSelection.MOVE ? column : startSelectColumn;
    }

    public static boolean isColumnSelected(int startSelectColumn, int endSelectColumn, int column) {
        return startSelectColumn >= 0 && column >= Math.min(startSelectColumn, endSelectColumn) && column <= Math.max(startSelectColumn, endSelectColumn);
    }

    public interface ColumnChange {
        void accept(int column, boolean set);
    }
    // the columns a change of the range changes: those it leaves out, then those it takes in - a range keeps the
    // direction it was made in, so its bounds can be reversed
    public static void forColumnChanges(int startSelectColumn, int endSelectColumn, int newStart, int newEnd, ColumnChange change) {
        if (startSelectColumn >= 0)
            for (int i = Math.min(startSelectColumn, endSelectColumn); i <= Math.max(startSelectColumn, endSelectColumn); i++)
                if (!isColumnSelected(newStart, newEnd, i))
                    change.accept(i, false);
        if (newStart >= 0)
            for (int i = Math.min(newStart, newEnd); i <= Math.max(newStart, newEnd); i++)
                if (!isColumnSelected(startSelectColumn, endSelectColumn, i))
                    change.accept(i, true);
    }

    // a range's end follows its column to its new place (position, -1 where gone) - with its column gone, the first
    // one that stays on the way to the other end, as the columns stood. With none of the range left, neither end stays
    private static int getRangeEnd(int end, int other, IntUnaryOperator position) {
        int dir = end < other ? 1 : -1;
        for (int i = end; i >= 0; i += dir) {
            int column = position.applyAsInt(i);
            if (column >= 0 || i == other)
                return column;
        }
        return -1;
    }

    // the current column gone, the nearest one that stays and takes the focus, as the columns stood - those on its
    // left first -, or none
    static int getNearestFocusableColumn(int current, int count, IntUnaryOperator position,
                                         IntPredicate focusable) {
        for (int i = 0; i < count - 1; i++) {
            int column = position.applyAsInt(i < current ? current - 1 - i : i + 1);
            if (column >= 0 && focusable.test(column))
                return column;
        }
        return -1;
    }

    // ... and the columns the form reads as selected (SELECT PROPERTY), as the grid told it last - by property and
    // key, as a change of the columns moves their places. A move and a change of the columns alike tell it what
    // changes of those the range holds: those left out, then those taken in
    public static final class SelectedColumns {
        private final GGridSelectionController grid;
        private List<Column> told = new ArrayList<>();

        public SelectedColumns(GGridSelectionController grid) {
            this.grid = grid;
        }

        public ArrayList<GGridTable.ColumnSelection> update() {
            int start = grid.getStartSelectColumn(), end = grid.getEndSelectColumn();
            List<Column> selected = new ArrayList<>();
            if (start >= 0)
                for (int i = Math.min(start, end); i <= Math.max(start, end); i++) {
                    GPropertyDraw property = grid.getProperty(i);
                    if (property.hasSelectProperty)
                        selected.add(new Column(property, grid.getColumnKey(i)));
                }

            ArrayList<GGridTable.ColumnSelection> changes = new ArrayList<>();
            for (Column column : told)
                if (!selected.contains(column))
                    changes.add(new GGridTable.ColumnSelection(column.property, column.columnKey, false));
            for (Column column : selected)
                if (!told.contains(column))
                    changes.add(new GGridTable.ColumnSelection(column.property, column.columnKey, true));
            told = selected;
            return changes;
        }

        // ... and what a change of the columns leaves of the selection: each end of the range follows its column,
        // or moves inwards to the first column of the range that stays (none staying, no range); the current column
        // gone - of prevProperty - goes to the nearest focusable column as the columns stood, those on its left
        // first, else to `fallback`, and starts a range of its own where it lies outside what stays of the range.
        // The grid sets it (setSelection), and the form is told what went, what is current and what that changed
        public void keepSelection(int prevCurrent, GPropertyDraw prevProperty, int prevStart, int prevEnd,
                                  int prevCount, IntUnaryOperator position, int fallback, Transport form) {
            int start = getRangeEnd(prevStart, prevEnd, position);
            int end = getRangeEnd(prevEnd, prevStart, position);
            int current = prevCurrent >= 0 ? position.applyAsInt(prevCurrent) : -1;
            GPropertyDraw gone = null;
            if (prevCurrent >= 0 && current < 0) {
                gone = prevProperty;
                current = getNearestFocusableColumn(prevCurrent, prevCount, position, grid::isFocusable);
                if (current < 0)
                    current = fallback;
                if (current >= 0 && !isColumnSelected(start, end, current))
                    start = end = current;
            }
            grid.setSelection(current, start, end);
            form.updateGridSelection(gone, current >= 0 ? grid.getProperty(current) : null,
                    current >= 0 ? grid.getColumnKey(current) : null, update());
        }
    }

    // ... whom a grid tells what a change of its columns leaves of its selection (SelectedColumns.keepSelection):
    // the form (GFormController), which decides whose property is active
    public interface Transport {
        void updateGridSelection(GPropertyDraw gone, GPropertyDraw current, GGroupObjectValue columnKey,
                                 ArrayList<GGridTable.ColumnSelection> changes);
    }
}
