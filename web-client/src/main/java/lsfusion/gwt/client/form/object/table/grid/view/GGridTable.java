package lsfusion.gwt.client.form.object.table.grid.view;

import com.google.gwt.core.client.Duration;
import com.google.gwt.dom.client.BrowserEvents;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.dom.client.TableRowElement;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.*;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.base.jsni.NativeStringMap;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.CopyPasteUtils;
import lsfusion.gwt.client.base.view.DialogBoxHelper;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.base.view.grid.cell.Cell;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.event.GChangeSelection;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.grid.GGrid;
import lsfusion.gwt.client.form.object.table.grid.controller.GGridSelectionController;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGridUserPreferences;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGroupObjectUserPreferences;
import lsfusion.gwt.client.form.object.table.view.GGridPropertyTable;
import lsfusion.gwt.client.form.object.table.view.GGridPropertyTableFooter;
import lsfusion.gwt.client.form.object.table.view.GGridPropertyTableHeader;
import lsfusion.gwt.client.form.object.table.view.GridDataRecord;
import lsfusion.gwt.client.form.order.user.GGridSortableHeaderManager;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.view.Column;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;

import static java.lang.Boolean.TRUE;
import static java.lang.String.valueOf;
import static lsfusion.gwt.client.base.GwtSharedUtils.*;

public class GGridTable extends GGridPropertyTable<GridDataRecord, GGrid, GPlatformGridController> implements GListView, GGridSelectionController {
    private static final ClientMessages messages = ClientMessages.Instance.get();
    private static final double QUICK_SEARCH_MAX_DELAY = 2000;

    private ArrayList<GPropertyDraw> properties = new ArrayList<>();
    // map for fast incremental update, essentially needed for working with group-to-columns (columnKeys)
    private NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, GridColumn>> columnsMap = new NativeSIDMap<>();

    private ArrayList<GGroupObjectValue> rowKeys = new ArrayList<>();

    protected NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, PValue>> showIfs = new NativeSIDMap<>();

    protected NativeHashMap<GGroupObjectValue, PValue> rowSelectValues = new NativeHashMap<>();

    @SuppressWarnings("MismatchedQueryAndUpdateOfCollection")
    private NativeSIDMap<GPropertyDraw, Boolean> updatedProperties = new NativeSIDMap<>();
    private NativeSIDMap<GPropertyDraw, ArrayList<GGroupObjectValue>> columnKeys = new NativeSIDMap<>();

    private boolean rowsUpdated = false;
    private boolean selectRowsUpdated = false;

    private GGridUserPreferences generalGridPreferences;
    private GGridUserPreferences userGridPreferences;
    private GGridUserPreferences currentGridPreferences;

    private int nextColumnID = 0;

    private int pageSize = 50;

    private String lastQuickSearchPrefix = "";

    private double lastQuickSearchTime = 0;

    private long setRequestIndex;

    private int getSelectedRowCount() {
        Result<Integer> selectedRows = new Result<>(0);
        rowSelectValues.foreachValue(value -> {
            if (GridDataRecord.isRowSelect(value)) {
                selectedRows.set(selectedRows.result + 1);
            }
        });
        return selectedRows.result;
    }

    public GGridTable(GFormController iform, GPlatformGridController igroupController, TableContainer tableContainer, GGridUserPreferences[] iuserPreferences) {
        super(iform, igroupController.groupObject.grid, igroupController, igroupController.groupObject, tableContainer, null);

        generalGridPreferences = iuserPreferences != null && iuserPreferences[0] != null ? iuserPreferences[0] : new GGridUserPreferences(groupObject);
        userGridPreferences = iuserPreferences != null && iuserPreferences[1] != null ? iuserPreferences[1] : new GGridUserPreferences(groupObject);
        resetCurrentPreferences();

        if (currentGridPreferences.font != null) {
            font = currentGridPreferences.font;
        }
        if (font == null) {
            font = grid.font;
        }

        setSelectionHandler(new GridTableSelectionHandler(this));

        setRowChangedHandler((row, prevRow, reason, event) -> updateRowColumn(prevRow, -2, reason, event));
        setColumnChangedHandler((col, prevCol, reason, event) -> updateRowColumn(-2, prevCol, reason, event));

        sortableHeaderManager = new GGridSortableHeaderManager(form, false) {
            @Override
            protected Column getColumn(int column) {
                return column >= 0 && column < getColumnCount() ? new Column(getProperty(column), getColumnKey(column)) : null;
            }
        };
    }

    @Nullable
    private GChangeSelection getChangeSelection(FocusUtils.Reason reason, NativeEvent event) {
        return reason.changeSelection() ? selectionHandler.isDragSelecting() || (event != null && event.getShiftKey()) ? GChangeSelection.MOVEEND : GChangeSelection.MOVE : null;
    }

    private void updateRowColumn(int prevRow, int prevCol, FocusUtils.Reason reason, NativeEvent event) {
        int row = getSelectedRow();
        if(prevRow == -2)
            prevRow = row;
        int col = getSelectedColumn();
        if(prevCol == -2)
            prevCol = col;

        GChangeSelection changeSelection = getChangeSelection(reason, event);

        NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows = null;

        ArrayList<ColumnSelection> changeSelectionColumns = null;

        if(changeSelection != null) {
            if(prevRow < 0 || prevCol < 0)
                changeSelection = GChangeSelection.MOVE;

            changeSelectionRows = updateRowSelection(row, prevRow, reason, changeSelection);

            changeSelectionColumns = updateColumnSelection(col, prevCol, changeSelection);
        }

        if (row != prevRow || (changeSelectionRows != null && !changeSelectionRows.isEmpty())) {
            GridDataRecord selectedRecord = getSelectedRowValue();
            if (selectedRecord != null)
                form.changeGroupObjectLater(groupObject, selectedRecord.getKey(), changeSelection, changeSelectionRows);
        }

        if(col != prevCol || (changeSelectionColumns != null && !changeSelectionColumns.isEmpty())) {
            GPropertyDraw property = col >= 0 ? getProperty(col) : null;
            GGroupObjectValue columnKey = col >= 0 ? getColumnKey(col) : null;
            form.updatePropertyActive(property, columnKey, true, changeSelectionColumns);

            // each column group's own objects of the column made current (GGroupObject.getRowKey) - of a group the
            // column's key carries: a column group in PANEL view gives the columns no key, its current object being
            // every column's
            ArrayList<GGroupObject> columnGroupObjects;
            if (col != prevCol && property != null && (columnGroupObjects = property.columnGroupObjects) != null)
                for (GGroupObject groupObject : columnGroupObjects) {
                    GGroupObjectValue rowKey = groupObject.getRowKey(columnKey);
                    if (rowKey != null)
                        form.changeGroupObjectLater(groupObject, rowKey, null, null);
                }
        }
    }


    public void selectAllCells() {
        int colCount = getColumnCount();
        int rowCount = getRowCount();
        if(colCount <= 0 || rowCount <= 0)
            return;

        // not sending the rows and the columns that are already selected: a repeated select all would look like a select
        // change of the columns, and leave the rows shown as not selected
        form.selectAll(groupObject, GGridSelection.getAllRowChanges(rowSelectValues, i -> getRowValue(i).getKey(), rowCount), updateColumnSelection(0, colCount - 1));
    }

    @Nullable
    private NativeHashMap<GGroupObjectValue, PValue> updateRowSelection(int row, int prevRow, FocusUtils.Reason reason, GChangeSelection changeSelection) {
        NativeHashMap<GGroupObjectValue, PValue> changeSelectionRows = GGridSelection.getRowChanges(rowSelectValues, i -> getRowValue(i).getKey(), row, prevRow, changeSelection);

        if(!changeSelectionRows.isEmpty()) {
            updateRowSelectValues(changeSelectionRows, true); // shown at once, as the server's own word of these rows is

            if(reason != FocusUtils.Reason.COLUMNCHANGE) {
                // assert equals that is called from another updateModify
                updateModify(false);
            }
        }
        return changeSelectionRows;
    }

    public static class ColumnSelection {
        public GPropertyDraw property;
        public GGroupObjectValue columnKey;
        public boolean set;

        public ColumnSelection(GPropertyDraw property, GGroupObjectValue columnKey, boolean set) {
            this.property = property;
            this.columnKey = columnKey;
            this.set = set;
        }
    }

    private ArrayList<ColumnSelection> updateColumnSelection(int newEnd, int prevCol, GChangeSelection changeSelection) {
        return updateColumnSelection(GGridSelection.getStartColumn(startSelectColumn, newEnd, changeSelection), newEnd);
    }

    @Override
    public ArrayList<ColumnSelection> updateColumnSelection(int newStart, int newEnd) {
        ArrayList<ColumnSelection> changes = new ArrayList<>();
        if (newEnd == endSelectColumn && newStart == startSelectColumn) return changes;

        GGridSelection.forColumnChanges(startSelectColumn, endSelectColumn, newStart, newEnd, (i, set) -> addSelectedColumn(i, changes, set));

        this.startSelectColumn = newStart;
        this.endSelectColumn = newEnd;

        selectColumnsChanged();

        return changes;
    }

    private void addSelectedColumn(int column, ArrayList<ColumnSelection> changeSelectionColumns, boolean set) {
        GPropertyDraw property = getProperty(column);
        if(property.hasSelectProperty)
            changeSelectionColumns.add(new ColumnSelection(property, getColumnKey(column), set));
    }

    // ===== ITS SELECTION AS A CALL STATES IT (GGridSelectionController) - the form's controller's, of a view that
    // draws another container: what the calls ask of the rows a React view draws (GReactFormData.GridRowsPart), of
    // the table. A call changes what it names alone, the rows selected or the columns', where a user's move changes
    // both (updateRowColumn), and the rows it selects are drawn at the table's next update: it may be made while the
    // table is being drawn
    @Override
    public GGroupObjectValue getRowKey(int row) {
        return getRowValue(row).getKey();
    }
    @Override
    public NativeHashMap<GGroupObjectValue, PValue> getRowSelectValues() {
        return rowSelectValues;
    }
    @Override
    public boolean hasRowSelection() {
        return getSelectedRowCount() > 0;
    }
    // the column a call names, by its property's name: one the table shows now and lets the user move to - of a
    // property not grouped in columns, which a name tells no column of apart
    @Override
    public int readColumn(String errorPrefix, String name) {
        for (int i = 0, size = getColumnCount(); i < size; i++) {
            GPropertyDraw property = getProperty(i);
            if (name != null && name.equals(property.integrationSID) && !property.hasColumnGroupObjects() && isFocusable(i))
                return i;
        }
        throw GwtClientUtils.refusal(errorPrefix + (name == null ? "takes the name of the column, as a string"
                : "'" + name + "' is no column of '" + groupObject.getSID() + "' to make current: a property the table shows in its rows now,"
                + " focusable and not grouped in columns"));
    }
    @Override
    public void updateCurrentColumn(int column) {
        setSelectedColumn(column);
    }
    @Override
    public int getStartSelectColumn() {
        return startSelectColumn;
    }
    @Override
    public int getEndSelectColumn() {
        return endSelectColumn;
    }
    // its cells as a call's clipboard takes them: not an action's, which has no value, nor those of a property
    // grouped in columns, which a call's requests, naming a column by its property alone, tell no column of apart
    @Override
    public boolean isClipboardColumn(int column) {
        GPropertyDraw property = getProperty(column);
        return !property.isAction() && !property.hasColumnGroupObjects();
    }
    @Override
    public String getCopy(int row, int column) {
        GPropertyDraw property = getProperty(column);
        return property.formatCopy(getValueAt(row, column), property.getPasteType(), getPatternAt(row, column));
    }
    @Override
    public String getPattern(int row, int column) {
        String pattern = getPatternAt(row, column);
        return pattern != null ? pattern : getProperty(column).getPattern();
    }

    public void update(Boolean updateState) {
        updateModify(false);
        if(updateState != null)
            GStateTableView.setOpacity(updateState, getTableElement());
    }

    private void updateModify(boolean modifyGroupObject) {
        updateColumns();

        updateCaptions();
        updateFooters();

        updateRows(modifyGroupObject);
        
        if (modifyGroupObject) {
            // обновим данные в колонках. при асинхронном удалении ряда можем не получить подтверждения от сервера - придётся вернуть строку
            for (GPropertyDraw property : properties) {
                updatedProperties.put(property, TRUE);
            }
            dataUpdated = true;
        }

        updateData();
    }

    private void updateRows(boolean modifyGroupObject) {
        if (rowsUpdated) {
            checkUpdateCurrentRow();

            updateGridRows(modifyGroupObject);

            rowsChanged();

            rowsUpdated = false;
        }

        if(selectRowsUpdated) {
            updateSelectRows();

            selectRowsChanged();

            selectRowsUpdated = false;
        }

        updateCurrentRow();
    }

    // incremental records update
    private void updateGridRows(boolean modifyGroupObject) {
        int currentSize = rows.size();
        int newSize = rowKeys.size();

        if (currentSize > newSize) {
            if (modifyGroupObject) {
                for (int i = rows.size() - 1; i >= 0; i--) {
                    GridDataRecord record = rows.get(i);
                    if (!rowKeys.contains(record.getKey())) {
                        // not so sure about this incDeleteRows, because it can be called during dispatching process (when canceling async changes), and not at the beggining of the event loop
                        tableBuilder.incDeleteRows(tableWidget.getSection(), i, i + 1);
                        rows.remove(i);
                        incUpdateRowIndices(i, -1);
                        if(renderedSelectedRow == i)
                            selectedRowChanged();
                    }
                }
            } else {
                rows.removeRange(newSize, currentSize);
            }
        } else if (currentSize < newSize) {
            for (int i = currentSize; i < newSize; i++)
                rows.add(new GridDataRecord(i));
        }

        for (int i = 0; i < newSize; i++) {
            GGroupObjectValue rowKey = rowKeys.get(i);
            GridDataRecord record = rows.get(i);
            record.setKey(rowKey);

            record.setRowBackground(rowBackgroundValues.get(rowKey));
            record.setRowForeground(rowForegroundValues.get(rowKey));
        }
    }

    private void updateSelectRows() {
        int newSize = rowKeys.size();
        for (int i = 0; i < newSize; i++) {
            GGroupObjectValue rowKey = rowKeys.get(i);
            GridDataRecord record = rows.get(i);

            record.setRowSelect(rowSelectValues.get(rowKey));
        }
    }

    private void updateColumns() {
        if (columnsUpdated) {
            List<GPropertyDraw> orderedVisibleProperties = getOrderedVisibleProperties(properties);

            //разбиваем на группы свойств, которые будут идти чередуясь для каждого ключа из групп в колонках ("шахматка")
            NativeStringMap<NativeHashMap<List<GGroupObject>, Integer>> columnGroupsIndices = new NativeStringMap<>();
            List<List<GPropertyDraw>> columnGroups = new ArrayList<>();
            List<List<GGroupObjectValue>> columnGroupsColumnKeys = new ArrayList<>();

            for (GPropertyDraw property : orderedVisibleProperties) {
                if (property.columnsName != null && property.columnGroupObjects != null) {
                    List<GPropertyDraw> columnGroup;

                    Integer groupInd = getFromDoubleMap(columnGroupsIndices, property.columnsName, property.columnGroupObjects);
                    if (groupInd != null) {
                        // уже было свойство с такими же именем и группами в колонках
                        columnGroup = columnGroups.get(groupInd);
                    } else {
                        // новая группа свойств
                        columnGroup = new ArrayList<>();

                        putToDoubleNativeMap(columnGroupsIndices, property.columnsName, property.columnGroupObjects, columnGroups.size());
                        columnGroupsColumnKeys.add(columnKeys.get(property));
                        columnGroups.add(columnGroup);
                    }
                    columnGroup.add(property);
                } else {
                    columnGroupsColumnKeys.add(columnKeys.get(property));
                    columnGroups.add(Collections.singletonList(property));
                }
            }

            // the columns as they stand: the selected one, if it goes, leaves the selection on its neighbour among them
            int prevSelectedColumn = getSelectedColumn();
            ArrayList<GridColumn> prevColumns = new ArrayList<>();
            for (int i = 0; i < getColumnCount(); i++)
                prevColumns.add(getGridColumn(i));

            int currentIndex = 0;
            NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, GridColumn>> newColumnsMap = new NativeSIDMap<>();
            for (int i = 0; i < columnGroups.size(); i++) {
                for (GGroupObjectValue columnKey : columnGroupsColumnKeys.get(i)) {
                    for (GPropertyDraw property : columnGroups.get(i)) {
                        if (checkShowIf(property, columnKey))
                            continue;

                        GridColumn column = removeFromColumnsMap(columnsMap, property, columnKey);
                        if (column != null) {
                            moveGridColumn(column, currentIndex);
                        } else {
                            column = insertGridColumn(currentIndex, property, columnKey);
                            // если колонка появилась через showif без обновления данных
                            if (!updatedProperties.containsKey(property)) {
                                updatedProperties.put(property, TRUE);
                                dataUpdated = true; // если кроме появления этой колонки в гриде ничего не поменялось, всё равно нужно обновить данные и подсветки
                            }
                        }

                        // we do update captions and columns together for optimization purposes
                        updatePropertyHeader(columnKey, property, currentIndex);
                        updatePropertyFooter(columnKey, property, currentIndex);

                        property.setUserPattern(getUserPattern(property));

                        putToColumnsMap(newColumnsMap, property, columnKey, column);

                        currentIndex++;
                    }
                }
            }
            // the selected column gone: the moves left it at the end, with the other gone columns, where the removal
            // would give the selection to a column before it there, not to its neighbour - it goes to the nearest
            // column that stays and takes the focus, as the columns stood, those on its left first, the handler told;
            // with none, the removal keeps the selection in the grid
            if (prevSelectedColumn >= 0 && getSelectedColumn() >= currentIndex) {
                int column = -1;
                for (int i = 0; i < prevColumns.size() - 1 && column < 0; i++) {
                    int nearest = getColumnIndex(prevColumns.get(i < prevSelectedColumn ? prevSelectedColumn - 1 - i : i + 1));
                    if (nearest < currentIndex && isFocusable(nearest))
                        column = nearest;
                }
                if (column >= 0)
                    changeSelectedColumn(column, FocusUtils.Reason.COLUMNCHANGE, null);
            }
            // removing old columns
            columnsMap.foreachValue(columnsCollection -> columnsCollection.foreachValue(column -> {
                removeGridColumn(column);
            }));
            columnsMap = newColumnsMap;

            updateLayoutWidth();

            columnsChanged();

            columnsUpdated = false;
            captionsUpdated = false;
            footersUpdated = false;
        }
    }

    private boolean checkShowIf(GPropertyDraw property, GGroupObjectValue columnKey) {
        // property is hidden
        NativeHashMap<GGroupObjectValue, PValue> propShowIfs = showIfs.get(property);
        return propShowIfs != null && !PValue.getBooleanValue(propShowIfs.get(columnKey));
    }

    @Override
    public boolean isNoColumns() {
        return getColumnCount() == 0;
    }

    @Override
    public long getSetRequestIndex() {
        return setRequestIndex;
    }

    @Override
    public void setSetRequestIndex(long index) {
        setRequestIndex = index;
    }

    @Override
    protected GPropertyDraw getColumnPropertyDraw(int i) {
        return getProperty(i);
    }

    public boolean containsProperty(GPropertyDraw property) {
        return getGridColumn(property, null) != null;
    }

    public List<GPropertyDraw> getOrderedVisibleProperties(List<GPropertyDraw> propertiesList) {
        List<GPropertyDraw> result = new ArrayList<>();

        for (GPropertyDraw property : propertiesList) {
            if (hasUserPreferences()) {
                Boolean userHide = getUserHide(property);
                if (userHide == null || !userHide) {
                    if (getUserOrder(property) == null) {
                        setUserHide(property, true);
                        setUserOrder(property, Short.MAX_VALUE + propertiesList.indexOf(property));
                    } else {
                        result.add(property);
                    }
                }
            } else if (!property.hideOrRemove()) {
                result.add(property);
            }
        }

        if (hasUserPreferences()) {
            result.sort(getCurrentPreferences().getUserOrderComparator());
        }
        return result;
    }

    public void columnsPreferencesChanged() {
        columnsUpdated = true;
        dataUpdated = true;

        updateColumns();
        updateData();
//
//        final ArrayList<GFontWidthString> fonts = new ArrayList<>();
//        for(GPropertyDraw property : properties)
//            property.getValueWidth(font, new GWidthStringProcessor() {
//                public void addWidthString(GFontWidthString fontWidthString) {
//                    fonts.add(fontWidthString);
//                }
//            });
//        GFontMetrics.calculateFontMetrics(fonts, new GFontMetrics.MetricsCallback() {
//            @Override
//            public Widget metricsCalculated() {
//                updatedColumnsImpl();
//                updateDataImpl();
//                return null;
//            }
//        });
    }

    @Override
    public GSize getUserHeaderHeight() {
        Integer headerHeight = currentGridPreferences.headerHeight;
        if (headerHeight != null && headerHeight >= 0)
            return GSize.getResizeSize(headerHeight);
        return null;
    }

    public GFont getDesignFont() {
        return grid.font;
    }

    public static void putToColumnsMap(NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, GridColumn>> columnsMap, GPropertyDraw row, GGroupObjectValue column, GridColumn value) {
        NativeHashMap<GGroupObjectValue, GridColumn> rowMap = columnsMap.get(row);
        if (rowMap == null) {
            columnsMap.put(row, rowMap = new NativeHashMap<>());
        }
        rowMap.put(column, value);
    }

    public static GridColumn getFromColumnsMap(NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, GridColumn>> columnsMap, GPropertyDraw row, GGroupObjectValue column) {
        NativeHashMap<GGroupObjectValue, GridColumn> rowMap = columnsMap.get(row);
        if (rowMap != null) {
            return rowMap.get(column);
        }
        return null;
    }

    public static GridColumn removeFromColumnsMap(NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, GridColumn>> columnsMap, GPropertyDraw row, GGroupObjectValue column) {
        GridColumn result = null;
        NativeHashMap<GGroupObjectValue, GridColumn> rowMap = columnsMap.get(row);
        if (rowMap != null) {
            result = rowMap.remove(column);
        }
        return result;
    }

    private void updateData() {
        if (dataUpdated) {
            boolean firstRow = true;
            ArrayList<GridColumn> updatedColumns = new ArrayList<>();
            for (final GridDataRecord record : rows) {
                final GGroupObjectValue rowKey = record.getKey();
                final boolean fFirstRow = firstRow;
                updatedProperties.foreachKey(property -> {
                    NativeHashMap<GGroupObjectValue, PValue> propValues = values.get(property);
                    NativeHashMap<GGroupObjectValue, PValue> propLoadings = loadings.get(property);
                    NativeHashMap<GGroupObjectValue, PValue> propReadOnly = attributes.get(property, property.readOnlyReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyGridElementClasses = attributes.get(property, property.gridElementClassReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyValueElementClasses = attributes.get(property, property.valueElementClassReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyFonts = attributes.get(property, property.fontReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyBackgrounds = attributes.get(property, property.backgroundReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyForegrounds = attributes.get(property, property.foregroundReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyPlaceholders = attributes.get(property, property.placeholderReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyPatterns = attributes.get(property, property.patternReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyRegexps = attributes.get(property, property.regexpReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyRegexpMessages = attributes.get(property, property.regexpMessageReader);
                    NativeHashMap<GGroupObjectValue, PValue> propertyValueTooltips = attributes.get(property, property.valueTooltipReader);
                    NativeHashMap<GGroupObjectValue, PValue> actionImages = property.isAction() ? attributes.get(property, property.imageReader) : null;
                    NativeHashMap<GGroupObjectValue, PValue> propCustomOptions = attributes.get(property, property.propertyCustomOptionsReader);

                    for (GGroupObjectValue columnKey : columnKeys.get(property)) {
                        NativeHashMap<GGroupObjectValue, GridColumn> propertyColumns = columnsMap.get(property);
                        GridColumn column = propertyColumns == null ? null : propertyColumns.get(columnKey);
                        // column == null, can be null if hidden with showif
                        if (column != null) {
                            if(fFirstRow)
                                updatedColumns.add(column);
                            GGroupObjectValue fullKey = GGroupObjectValue.getFullKey(rowKey, columnKey);

                            column.setValue(record, propValues.get(fullKey));
                            column.setLoading(record, propLoadings != null && PValue.getBooleanValue(propLoadings.get(fullKey)));
                            record.setReadOnly(column.columnSID, propReadOnly == null ? null : PValue.get3SBooleanValue(propReadOnly.get(fullKey)));
                            PValue gridElementClass = propertyGridElementClasses == null ? null : propertyGridElementClasses.get(fullKey);
                            record.setGridElementClass(column.columnSID, gridElementClass == null ? property.elementClass : PValue.getClassStringValue(gridElementClass));
                            PValue valueElementClass = propertyValueElementClasses == null ? null : propertyValueElementClasses.get(fullKey);
                            record.setValueElementClass(column.columnSID, valueElementClass == null ? property.valueElementClass : PValue.getClassStringValue(valueElementClass));
                            PValue font = propertyFonts == null ? null : propertyFonts.get(fullKey);
                            record.setFont(column.columnSID, font == null ? property.font : PValue.getFontValue(font));
                            PValue background = propertyBackgrounds == null ? null : propertyBackgrounds.get(fullKey);
                            record.setBackground(column.columnSID, background == null ? property.getBackground() : PValue.getColorStringValue(background));
                            PValue foreground = propertyForegrounds == null ? null : propertyForegrounds.get(fullKey);
                            record.setForeground(column.columnSID, foreground == null ? property.getForeground() : PValue.getColorStringValue(foreground));
                            PValue placeholder = propertyPlaceholders == null ? null : propertyPlaceholders.get(fullKey);
                            record.setPlaceholder(column.columnSID, placeholder == null ? property.placeholder : PValue.getStringValue(placeholder));
                            PValue pattern = propertyPatterns == null ? null : propertyPatterns.get(fullKey);
                            record.setPattern(column.columnSID, pattern == null ? property.getPattern() : PValue.getStringValue(pattern));
                            PValue regexp = propertyRegexps == null ? null : propertyRegexps.get(fullKey);
                            record.setRegexp(column.columnSID, regexp == null ? property.regexp : PValue.getStringValue(regexp));
                            PValue regexpMessage = propertyRegexpMessages == null ? null : propertyRegexpMessages.get(fullKey);
                            record.setRegexpMessage(column.columnSID, regexpMessage == null ? property.regexpMessage : PValue.getStringValue(regexpMessage));
                            PValue valueTooltip = propertyValueTooltips == null ? null : propertyValueTooltips.get(fullKey);
                            record.setValueTooltip(column.columnSID, valueTooltip == null ? property.valueTooltip : PValue.getStringValue(valueTooltip));
                            record.setImage(column.columnSID, actionImages == null ? null : PValue.getImageValue(actionImages.get(fullKey)));
                            record.setPropertyCustomOptions(column.columnSID, propCustomOptions == null ? null : propCustomOptions.get(fullKey));
                        }
                    }
                });
                firstRow = false;
            }

            dataChanged(updatedColumns);

            updatedProperties.clear();
            dataUpdated = false;
        }
    }

    @Override
    protected boolean isRowSelect(GridDataRecord row) {
        return row.isRowSelect();
    }

    @Override
    protected GGroupObject getRowGroup(GridDataRecord row) {
        return groupObject;
    }

    public GridColumn getGridColumn(int column) {
        return (GridColumn) super.getGridColumn(column);
    }

    public GridColumn getGridColumn(Cell cell) {
        return (GridColumn) cell.getColumn();
    }
    public GridDataRecord getGridRow(Cell cell) {
        return (GridDataRecord) cell.getRow();
    }

    private GridColumn insertGridColumn(int index, GPropertyDraw property, GGroupObjectValue columnKey) {
        GridColumn column = new GridColumn(property, columnKey);
        GGridPropertyTableHeader header = noHeaders ? null : new GGridPropertyTableHeader(this, property, column);
        GGridPropertyTableFooter footer = noFooters ? null : new GGridPropertyTableFooter(this, property, column, form);

        insertColumn(index, column, header, footer);

        return column;
    }

    private void moveGridColumn(GridColumn column, int newIndex) {
        int oldIndex = getColumnIndex(column);
        if (oldIndex != newIndex)
            moveColumn(oldIndex, newIndex);
    }

    private void removeGridColumn(GridColumn column) {
        removeColumn(column);
    }

    public GPropertyDraw getCurrentProperty() {
        GPropertyDraw property = getSelectedProperty();
        if (property == null && getColumnCount() > 0) {
            property = getProperty(0);
        }
        return property;
    }

    public GGroupObjectValue getCurrentColumnKey() {
        GGroupObjectValue property = getSelectedColumnKey();
        if (property == null && getColumnCount() > 0) {
            property = getColumnKey(0);
        }
        return property;
    }

    // the value of a cell of the current row (getCurrentRow), as a new filter condition takes it
    public PValue getSelectedValue(GPropertyDraw property, GGroupObjectValue columnKey) {
        GridDataRecord selectedRecord = getCurrentRowValue();
        if (selectedRecord != null) {
            GridColumn column = getGridColumn(property, columnKey);
            if(column != null)
                return column.getValue(selectedRecord);
        }

        return null;
    }

    @Override
    public List<Pair<lsfusion.gwt.client.form.view.Column, String>> getFilterColumns() {
        List<Pair<lsfusion.gwt.client.form.view.Column, String>> result = new ArrayList<>();
        for(GPropertyDraw property : properties)
            for(GGroupObjectValue columnKey : columnKeys.get(property))
                result.add(getFilterColumn(property, columnKey));
        return result;
    }

    public void removeProperty(GPropertyDraw property) {
        int index = properties.indexOf(property);
        properties.remove(index);

        values.remove(property);
        loadings.remove(property);
        columnKeys.remove(property);

        columnsUpdated = true;
    }

    @Override
    public void updateLoadings(GPropertyDraw property, NativeHashMap<GGroupObjectValue, PValue> loadings) {
        NativeHashMap<GGroupObjectValue, PValue> loadingsMap = this.loadings.get(property);
        if (loadingsMap == null) {
            loadingsMap = new NativeHashMap<>();
            this.loadings.put(property, loadingsMap);
        }
        loadingsMap.putAll(loadings);

        updatedProperties.put(property, TRUE);
        dataUpdated = true;
    }

    public void updateProperty(final GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values) {
        if(!updateKeys) {
            if (!properties.contains(property)) {
                int newColumnIndex = GwtSharedUtils.relativePosition(property, form.getPropertyDraws(), properties);

                properties.add(newColumnIndex, property);

                this.columnKeys.put(property, columnKeys);

                columnsUpdated = true;
            } else {
                ArrayList<GGroupObjectValue> oldValues = this.columnKeys.get(property);
                if (!columnKeys.equals(oldValues)) {
                    this.columnKeys.put(property, columnKeys);
                    columnsUpdated = true;
                }
            }
        }

        NativeHashMap<GGroupObjectValue, PValue> valuesMap = this.values.get(property);
        if (updateKeys && valuesMap != null) {
            valuesMap.putAll(values);
        } else {
            NativeHashMap<GGroupObjectValue, PValue> pvalues = new NativeHashMap<>();
            pvalues.putAll(values);
            this.values.put(property, pvalues);
        }
        
        updatedProperties.put(property, TRUE);
        dataUpdated = true;
    }

    // a column's bindings: taken with the grid while the property is a column of it, and pressed on its selected row
    @Override
    public Widget getBindingWidget(GPropertyDraw property) {
        return properties.contains(property) ? getWidget() : null;
    }
    @Override
    public void onBinding(GPropertyDraw property, Event event) {
        int column = getGridColumnIndex(property, null);
        if(column >= 0 && getSelectedRow() >= 0) {
            form.onPropertyBinding(event, getSelectedEditContext(column));
        }
    }

    public void setKeys(ArrayList<GGroupObjectValue> keys) {
        this.rowKeys = keys;

        rowsUpdated = true;
    }

    public void updateShowIfValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        NativeHashMap<GGroupObjectValue, PValue> oldValues = showIfs.get(propertyDraw);
        if (!nullEquals(oldValues, values)) {
            showIfs.put(propertyDraw, values);
            columnsUpdated = true;
        }
    }

    public void updateReadOnlyValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        attributes.put(propertyDraw, propertyDraw.readOnlyReader, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateCellGridElementClasses(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateCellGridElementClasses(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateCellValueElementClasses(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateCellValueElementClasses(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateCellFontValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateCellFontValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateCellBackgroundValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateCellBackgroundValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updatePlaceholderValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updatePlaceholderValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updatePatternValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updatePatternValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateTooltipValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateTooltipValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        captionsUpdated = true;
    }

    @Override
    public void updateValueTooltipValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateValueTooltipValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updatePropertyCustomOptionsValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updatePropertyCustomOptionsValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateCellForegroundValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateCellForegroundValues(propertyDraw, values);
        updatedProperties.put(propertyDraw, TRUE);
        dataUpdated = true;
    }

    @Override
    public void updateImageValues(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateImageValues(propertyDraw, values);
        if(propertyDraw.isAction()) {
            updatedProperties.put(propertyDraw, TRUE);
            dataUpdated = true;
        } else {
            captionsUpdated = true;
        }
    }

    @Override
    public void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateRowBackgroundValues(values);
        rowsUpdated = true;
    }

    @Override
    public void updateRowSelectValues(NativeHashMap<GGroupObjectValue, PValue> values, boolean updateKeys) {
        if (updateKeys && rowSelectValues != null) {
            rowSelectValues.putAll(values);
        } else {
            NativeHashMap<GGroupObjectValue, PValue> pvalues = new NativeHashMap<>();
            pvalues.putAll(values);
            rowSelectValues = pvalues;
        }

        selectRowsUpdated = true;
    }

    @Override
    public void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        super.updateRowForegroundValues(values);
        rowsUpdated = true;
    }

    public GPropertyDraw getProperty(int column) {
        return getGridColumn(column).property;
    }

    public GPropertyDraw getProperty(Cell cell) {
        return getGridColumn(cell).property;
    }

    public int getGridColumnIndex(GPropertyDraw property, GGroupObjectValue columnKey) {
        for(int i=0,size=getColumnCount();i<size;i++) {
            GridColumn gridColumn = getGridColumn(i);
            if (property == gridColumn.property && (columnKey == null || columnKey.equals(gridColumn.columnKey))) {
                return i;
            }
        }
        return -1;
    }

    public GridColumn getGridColumn(GPropertyDraw property, GGroupObjectValue columnKey) {
        for(int i=0,size=getColumnCount();i<size;i++) {
            GridColumn gridColumn = getGridColumn(i);
            if (property == gridColumn.property && (columnKey == null || columnKey.equals(gridColumn.columnKey))) {
                return gridColumn;
            }
        }
        return null;
    }

    public void modifyGroupObject(GGroupObjectValue rowKey, boolean add, int position) {
        boolean currentKeyChanged = false;
        GGroupObjectValue currentKey = null;
        if (add) {
            if (position >= 0 && position <= rowKeys.size()) {
                rowKeys.add(position, rowKey);
            } else {
                rowKeys.add(rowKey);
            }
            currentKey = rowKey;
            currentKeyChanged = true;
        } else {
            if (GwtClientUtils.nullEquals(getCurrentKey(), rowKey) && rowKeys.size() > 0) {
                if (rowKeys.size() > 1) {
                    int index = rowKeys.indexOf(rowKey);
                    index = index == rowKeys.size() - 1 ? index - 1 : index + 1;
                    currentKey = rowKeys.get(index);
                }
                currentKeyChanged = true;
            }
            rowKeys.remove(rowKey);
        }

        rowsUpdated = true;

        if(currentKeyChanged)
            setCurrentKey(currentKey);

        updateModify(true);
    }
    @Override
    public int getRow(GGroupObjectValue key) {
        return rowKeys.indexOf(key);
    }
    @Override
    public void forEachRow(GGroupObject group, Consumer<GGroupObjectValue> row) {
        rowKeys.forEach(row);
    }

    @Override
    public GGroupObjectValue getColumnKey(Cell cell) {
        return getGridColumn(cell).columnKey;
    }

    @Override
    public GGroupObjectValue getColumnKey(int column) {
        return getGridColumn(column).columnKey;
    }

    @Override
    public Boolean isReadOnly(Cell cell) {
        GPropertyDraw property = getProperty(cell);
        if (property != null && property.isReadOnly() == null) {
            GridDataRecord rowRecord = getGridRow(cell);
            GridColumn column = getGridColumn(cell);
            if(column != null && rowRecord != null)
                return rowRecord.isReadonly(column.columnSID);
        }
        return false;
    }

    @Override
    public boolean highlightDuplicateValue(Cell cell, PValue value) {
        GPropertyDraw property = getProperty(cell);
        if  (property != null && property.highlightDuplicateValue()) {
            int prevRowIndex = cell.getRowIndex() - 1;
            if (prevRowIndex >= 0)
                return GwtClientUtils.nullEquals(value, getValueAt(prevRowIndex, cell.getColumnIndex()));
        }
        return false;
    }

    @Override
    protected boolean highlightDuplicateValue() {
        return groupObject.highlightDuplicateValue;
    }

    @Override
    public GGroupObjectValue getRowKey(Cell editCell) {
        return getGridRow(editCell).getKey();
    }

    public PValue getValueAt(int row, int col) {
        GridColumn column = getGridColumn(col);
        GridDataRecord rowValue = getRowValue(row);
        if (column == null || rowValue == null) {
            return null;
        }
        return column.getValue(rowValue);
    }

    public String getPatternAt(int row, int col) {
        GridColumn column = getGridColumn(col);
        GridDataRecord rowValue = getRowValue(row);
        if (column == null || rowValue == null) {
            return null;
        }
        return column.getPattern(rowValue);
    }

    private int getMaxColumnsCount(List<List<String>> table) {
        if(table.isEmpty())
            return 0;
        int tableColumns = 0;
        for(List<String> row : table) {
            int rowColumns = row.size();
            if(rowColumns > tableColumns)
                tableColumns = rowColumns;
        }
        return tableColumns;
    }

    @Override
    public void pasteData(Cell cell, Element renderElement, final List<List<String>> table) {
        final int tableColumns = getMaxColumnsCount(table);
        if (table.size() > 1 || tableColumns > 1) {
            DialogBoxHelper.showConfirmBox("lsFusion", messages.formGridSureToPasteMultivalue(), new PopupOwner(getPopupOwnerWidget()), chosenOption -> {
                if (chosenOption == DialogBoxHelper.OptionType.YES) {
                    final int selectedColumn = cell.getColumnIndex();
                    final int selectedRow = cell.getRowIndex();

                    int columnsToInsert = Math.min(tableColumns, getColumnCount() - selectedColumn);

                    final ArrayList<GPropertyDraw> propertyList = new ArrayList<>();
                    final ArrayList<GGroupObjectValue> columnKeys = new ArrayList<>();
                    for (int i = 0; i < columnsToInsert; i++) {
                        propertyList.add(getProperty(selectedColumn + i));
                        columnKeys.add(getColumnKey(selectedColumn + i));
                    }

                    int rowsToInsert = table.size();
                    final List<List<String>> patterns = new ArrayList<>();
                    for (int j = 0; j < rowsToInsert; j++) {
                        ArrayList<String> rowPatterns = new ArrayList<>();
                        for (int i = 0; i < columnsToInsert; i++) {
                            rowPatterns.add(getPatternAt(selectedRow + j, selectedColumn + i));
                        }
                        patterns.add(rowPatterns);
                    }

                    form.pasteExternalTable(propertyList, columnKeys, table, patterns);
                }
            });
            return;
        }
        super.pasteData(cell, renderElement, table);
    }

    @Override
    public void copyDataToClipboard(Cell cell, Element renderElement) {
        // Check if we have column selection
        if (hasSelection()) {
            Element tableElement = getTableDataFocusElement();
            CopyPasteUtils.addCopyingClass(tableElement);

            int colStart = Math.min(startSelectColumn, endSelectColumn);
            int colEnd = Math.max(startSelectColumn, endSelectColumn);

            // Collect properties and column keys
            ArrayList<GPropertyDraw> propertyList = new ArrayList<>();
            ArrayList<GGroupObjectValue> columnKeys = new ArrayList<>();

            for (int col = colStart; col <= colEnd && col < getColumnCount(); col++) {
                GridColumn column = getGridColumn(col);
                if (column != null) {
                    propertyList.add(column.property);
                    columnKeys.add(column.columnKey);
                }
            }

            // Make async server call to get the data
            form.copyExternalTable(propertyList, columnKeys, table -> {
                // Convert result to clipboard format and copy
                CopyPasteUtils.copyToClipboard(
                    GwtClientUtils.getClipboardTable(table),
                    () -> focus(FocusUtils.Reason.RESTOREFOCUS)
                );
                CopyPasteUtils.removeCopyingClassDelayed(tableElement);
            }, error -> {});

            return;
        }

        // No column selection, use parent implementation
        super.copyDataToClipboard(cell, renderElement);
    }

    protected boolean hasSelection() {
        return getSelectedRowCount() > 0 && startSelectColumn >= 0;
    }

    @Override
    protected List<Integer> getSelectedPasteColumns(Cell cell) {
        if (!hasSelection()) {
            return null;
        }

        ArrayList<Integer> selectedColumns = new ArrayList<>();
        int colStart = Math.min(startSelectColumn, endSelectColumn);
        int colEnd = Math.max(startSelectColumn, endSelectColumn);

        for (int col = colStart; col <= colEnd; col++)
            selectedColumns.add(col);
        return selectedColumns;
    }

    @Override
    public void onResize() {
        super.onResize();

        if (getWidget().isVisible()) {
            int tableHeight = getViewportClientHeight();
            if (tableHeight == 0) {
                return;
            }
            TableRowElement rowElement = getChildElement(getSelectedRow());
            if (rowElement != null) {
                int rowHeight = rowElement.getClientHeight();
                Integer currentPageSize = currentGridPreferences.pageSize;
                int newPageSize = currentPageSize != null ? currentPageSize : (tableHeight / rowHeight + 1);
                if (newPageSize != pageSize) {
                    form.changePageSizeAfterUnlock(groupObject, newPageSize);
                    pageSize = newPageSize;
                    setPageIncrement(pageSize - 1);
                }
            }
        }
    }

    @Override
    protected boolean useQuickSearchInsteadOfQuickFilter() {
        return grid.quickSearch;
    }

    @Override
    protected void quickSearch(NativeEvent editEvent) {
        if (getRowCount() > 0 && getColumnCount() > 0) {
            

            char ch = (char) editEvent.getCharCode();

            double currentTime = Duration.currentTimeMillis();
            lastQuickSearchPrefix = (lastQuickSearchTime + QUICK_SEARCH_MAX_DELAY < currentTime) ? valueOf(ch) : (lastQuickSearchPrefix + ch);

            int searchColumn = 0;
            for (int i = 0; i < getColumnCount(); ++i) {
                if (sortableHeaderManager.getSortDirection(i) != null) {
                    searchColumn = i;
                    break;
                }
            }

            for (int i = 0; i < getRowCount(); ++i) {
                if (isRowWithinBounds(i)) {
                    String string = PValue.getStringValue(getValueAt(i, searchColumn));
                    if (string != null && string.regionMatches(true, 0, lastQuickSearchPrefix, 0, lastQuickSearchPrefix.length())) {
                        selectionHandler.changeRow(i, FocusUtils.Reason.KEYMOVENAVIGATE, editEvent);
                        break;
                    }
                }
            }

            lastQuickSearchTime = currentTime;
        }
    }

    public void focusProperty(GPropertyDraw propertyDraw) {
        activateColumn(getGridColumnIndex(propertyDraw, null));
    }

    // editing set value (in EditContext), changes model and value itself
    public void setValueAt(Cell cell, PValue value) {
        GridColumn gridColumn = getGridColumn(cell);

        gridColumn.setValue(getGridRow(cell), value); // updating inner model

        values.get(gridColumn.property).put(getRowKey(cell), value); // updating outer model - controller
    }

    public Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue fullCurrentKey, PValue value) {
        GGroupObjectValue propertyColumnKey = property.filterColumnKeys(fullCurrentKey);
        if(propertyColumnKey == null)
            return null;
        return setLoadingValueAt(property, groupObject.filterRowKeys(fullCurrentKey), getGridColumnIndex(property, propertyColumnKey), propertyColumnKey, value);
    }

    @Override
    public void setLoadingAt(Cell cell) {
        GridColumn column = getGridColumn(cell);

        column.setLoading(getGridRow(cell), true); // updating inner model

        // updating outer model - controller
        NativeHashMap<GGroupObjectValue, PValue> loadingMap = loadings.get(column.property);
        if(loadingMap == null) {
            loadingMap = new NativeHashMap<>();
            loadings.put(column.property, loadingMap);
        }
        loadingMap.put(getRowKey(cell), PValue.getPValue(true));
    }

    public LinkedHashMap<Column, Boolean> getOrders() {
        return form.getOrders(groupObject);
    }

    public boolean userPreferencesSaved() {
        return userGridPreferences.hasUserPreferences();
    }

    public boolean generalPreferencesSaved() {
        return generalGridPreferences.hasUserPreferences();
    }

    public GGroupObjectUserPreferences getCurrentUserGridPreferences() {
        if (currentGridPreferences.hasUserPreferences()) {
            return currentGridPreferences.convertPreferences();
        }
        return userGridPreferences.convertPreferences();
    }

    public GGroupObjectUserPreferences getGeneralGridPreferences() {
        return generalGridPreferences.convertPreferences();
    }

    // the orders of the preferences are the server's to apply, when the form opens
    public void resetCurrentPreferences() {
        currentGridPreferences = new GGridUserPreferences(userGridPreferences.hasUserPreferences() ? userGridPreferences : generalGridPreferences);
    }

    private void doResetPreferences(final boolean forAllUsers, final boolean completeReset, final AsyncCallback<ServerResponseResult> callback) {
        GGridUserPreferences prefs;
        if (forAllUsers) {
            prefs = completeReset ? null : userGridPreferences;
        } else {
            // assert !completeReset;
            prefs = generalGridPreferences;
        }
        
        form.saveUserPreferences(currentGridPreferences, forAllUsers, completeReset, getHiddenProps(prefs), new AsyncCallback<ServerResponseResult>() {
            @Override
            public void onFailure(Throwable caught) {
                resetCurrentPreferences();
                callback.onFailure(caught);
            }

            @Override
            public void onSuccess(ServerResponseResult result) {
                if (forAllUsers) {
                    generalGridPreferences.resetPreferences();
                    if (completeReset) {
                        userGridPreferences.resetPreferences();
                    }
                } else {
                    userGridPreferences.resetPreferences();
                }
                resetCurrentPreferences();
                callback.onSuccess(result);
            }
        });
    }
    
    public void resetPreferences(boolean forAll, boolean complete, final AsyncCallback<ServerResponseResult> callback) {
        currentGridPreferences.resetPreferences();

        if (forAll) {
            doResetPreferences(true, complete, callback);
        } else if (!properties.isEmpty()) {
            doResetPreferences(false, false, callback);
        }
    }

    public void saveCurrentPreferences(final boolean forAllUsers, final AsyncCallback<ServerResponseResult> callback) {
        currentGridPreferences.setHasUserPreferences(true);

        if (!properties.isEmpty()) {
            GGridUserPreferences prefs;
            if (forAllUsers) {
                prefs = userGridPreferences.hasUserPreferences() ? userGridPreferences : currentGridPreferences;
            } else {
                prefs = currentGridPreferences;
            }

            form.saveUserPreferences(currentGridPreferences, forAllUsers, false, getHiddenProps(prefs), new AsyncCallback<ServerResponseResult>() {
                @Override
                public void onSuccess(ServerResponseResult result) {
                    if (forAllUsers) {
                        generalGridPreferences = new GGridUserPreferences(currentGridPreferences);
                        resetCurrentPreferences();
                    } else {
                        userGridPreferences = new GGridUserPreferences(currentGridPreferences);
                    }
                    callback.onSuccess(result);
                }

                @Override
                public void onFailure(Throwable caught) {
                    resetCurrentPreferences();
                    callback.onFailure(caught);
                }
            });
        }
    }

    private String[] getHiddenProps(final GGridUserPreferences preferences) {
        List<String> result = new ArrayList<>();
        if (preferences != null && preferences.hasUserPreferences()) {
            for (GPropertyDraw propertyDraw : preferences.getColumnUserPreferences().keySet()) {
                Boolean userHide = preferences.getColumnPreferences(propertyDraw).userHide;
                if (userHide != null && userHide) {
                    result.add(propertyDraw.propertyFormName);
                }
            }
        }
        return result.toArray(new String[result.size()]);
    }
    
    public void refreshUPHiddenProps(String[] propSids) {
        assert groupObject != null; // при null нету таблицы, а значит и настроек
        form.refreshUPHiddenProps(groupObject.getSID(), propSids);
    }

    public GGridUserPreferences getCurrentPreferences() {
        return currentGridPreferences;
    }

    public boolean hasUserPreferences() {
        return currentGridPreferences.hasUserPreferences();
    }

    public void setHasUserPreferences(boolean hasUserPreferences) {
        currentGridPreferences.setHasUserPreferences(hasUserPreferences);
    }

    public GFont getUserFont() {
        return currentGridPreferences.font;
    }

    public Boolean getUserHide(GPropertyDraw property) {
        return currentGridPreferences.getUserHide(property);
    }

    public String getUserCaption(GPropertyDraw property) {
        return currentGridPreferences.getUserCaption(property);
    }

    public String getUserPattern(GPropertyDraw property) {
        return currentGridPreferences.getUserPattern(property);
    }
    
    public Integer getUserWidth(GPropertyDraw property) {
        return currentGridPreferences.getUserWidth(property);
    }

    protected Double getUserFlex(GPropertyDraw property) {
        return currentGridPreferences.getUserFlex(property);
    }

    public Integer getUserOrder(GPropertyDraw property) {
        return currentGridPreferences.getUserOrder(property);
    }

    public void setUserPageSize(Integer pageSize) {
        currentGridPreferences.pageSize = pageSize;
    }

    public void setUserHeaderHeight(Integer headerHeight) {
        currentGridPreferences.headerHeight = headerHeight;
    }
    
    public void setUserFont(GFont userFont) {
        currentGridPreferences.font = userFont;
    }

    public void setUserHide(GPropertyDraw property, Boolean userHide) {
        currentGridPreferences.setUserHide(property, userHide);
    }

    public void setColumnSettings(GPropertyDraw property, String caption, String pattern, Integer order, Boolean hide) {
        currentGridPreferences.setColumnSettings(property, caption, pattern, order, hide);
    }
    
    public void setUserWidth(GPropertyDraw property, Integer userWidth) {
        currentGridPreferences.setUserWidth(property, userWidth);
    }

    protected void setUserFlex(GPropertyDraw property, Double value) {
        currentGridPreferences.setUserFlex(property, value);
    }

    public void setUserOrder(GPropertyDraw property, Integer userOrder) {
        currentGridPreferences.setUserOrder(property, userOrder);
    }

    public void setUserSort(GPropertyDraw property, Integer userSort) {
        currentGridPreferences.setUserSort(property, userSort);
    }

    public void setUserAscendingSort(GPropertyDraw property, Boolean userAscendingSort) {
        currentGridPreferences.setUserAscendingSort(property, userAscendingSort);
    }

    public void setInGrid(GPropertyDraw property, Boolean inGrid) {
        currentGridPreferences.setInGrid(property, inGrid);
    }

    private class GridColumn extends GridPropertyColumn {
        private final String columnSID;

        public final GGroupObjectValue columnKey;

        public GridColumn(GPropertyDraw property, GGroupObjectValue columnKey) {
            super(property);
            this.columnSID = "" + (nextColumnID++);

            this.columnKey = columnKey;
        }

        @Override
        public String getNativeSID() {
            return columnSID;
        }

        public void setValue(GridDataRecord record, PValue value) {
            record.setValue(columnSID, value);
        }
        public PValue getValue(GridDataRecord record) {
            return record.getValue(columnSID);
        }
        public void setLoading(GridDataRecord record, boolean loading) {
            record.setLoading(columnSID, loading);
        }

        @Override
        protected PValue getValue(GPropertyDraw property, GridDataRecord record) {
            assert this.property == property;
            return getValue(record);
        }
        @Override
        protected boolean isLoading(GPropertyDraw property, GridDataRecord record) {
            assert this.property == property;
            return record.isLoading(columnSID);
        }
        @Override
        protected AppBaseImage getImage(GPropertyDraw property, GridDataRecord record) {
            return record.getImage(columnSID);
        }

        @Override
        protected String getGridElementClass(GPropertyDraw property, GridDataRecord record) {
            return record.getGridElementClass(columnSID);
        }

        @Override
        protected String getValueElementClass(GPropertyDraw property, GridDataRecord record) {
            return record.getValueElementClass(columnSID);
        }

        @Override
        protected GFont getFont(GPropertyDraw property, GridDataRecord record) {
            return record.getFont(columnSID);
        }
        @Override
        protected String getBackground(GPropertyDraw property, GridDataRecord record) {
            return record.getBackground(columnSID);
        }
        @Override
        protected String getForeground(GPropertyDraw property, GridDataRecord record) {
            return record.getForeground(columnSID);
        }
        @Override
        protected String getPlaceholder(GPropertyDraw property, GridDataRecord record) {
            return record.getPlaceholder(columnSID);
        }
        @Override
        protected String getPattern(GPropertyDraw property, GridDataRecord record) {
            return getPattern(record);
        }
        protected String getPattern(GridDataRecord record) {
            return record.getPattern(columnSID);
        }
        @Override
        protected String getRegexp(GPropertyDraw property, GridDataRecord record) {
            return record.getRegexp(columnSID);
        }
        @Override
        protected String getRegexpMessage(GPropertyDraw property, GridDataRecord record) {
            return record.getRegexpMessage(columnSID);
        }
        @Override
        protected String getValueTooltip(GPropertyDraw property, GridDataRecord record) {
            return record.getValueTooltip(columnSID);
        }

        @Override
        protected PValue getPropertyCustomOptions(GPropertyDraw property, GridDataRecord record) {
            return record.getPropertyCustomOptions(columnSID);
        }
    }

    public class GridTableSelectionHandler extends GridPropertyTableSelectionHandler<GridDataRecord> {
        public GridTableSelectionHandler(DataGrid<GridDataRecord> table) {
            super(table);
        }

        @Override
        public boolean handleKeyEvent(Event event, FocusUtils.Reason reason) {

            assert BrowserEvents.KEYDOWN.equals(event.getType());

            int keyCode = event.getKeyCode();
            if (GKeyStroke.isSelectAllKeyEvent(event)) {
                selectAllCells();
                return true;
            }
            Boolean toEnd = null;
            if (keyCode == KeyCodes.KEY_HOME && event.getCtrlKey())
                toEnd = false;
            else if (keyCode == KeyCodes.KEY_END && event.getCtrlKey())
                toEnd = true;

            if(toEnd != null) {
                scrollToEnd(toEnd, reason, event);
                return true;
            }

            return super.handleKeyEvent(event, reason);
        }
    }
    
    @Override
    public int getPageSize() {
        return -1;
    }

    @Override
    protected void scrollToEnd(boolean toEnd, FocusUtils.Reason reason, NativeEvent event) {
        GChangeSelection changeSelection = getChangeSelection(reason, event);

        form.scrollToEnd(groupObject, toEnd, changeSelection);
    }
}
