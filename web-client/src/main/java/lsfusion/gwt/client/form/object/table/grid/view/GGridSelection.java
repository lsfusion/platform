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
    // key, as a change of the columns moves their places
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
    }
}
