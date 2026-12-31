package lsfusion.gwt.client.form.object.table.view;

import com.google.gwt.dom.client.*;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.*;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.base.resize.ResizeHelper;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.CopyPasteUtils;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.base.view.grid.Column;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.base.view.grid.RowIndexHolder;
import lsfusion.gwt.client.base.view.grid.cell.Cell;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.filter.user.controller.GFilterInputController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.event.*;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.controller.GPlatformTableController;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.order.user.GGridSortableHeaderManager;
import lsfusion.gwt.client.form.property.GExtraPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyReaderValues;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.classes.view.InputBasedCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.ExecuteEditContext;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;
import lsfusion.gwt.client.form.property.cell.view.RenderContext;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.property.cell.view.UpdateContext;
import lsfusion.gwt.client.form.property.table.view.GPropertyTable;
import lsfusion.gwt.client.form.property.table.view.GPropertyTableBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static lsfusion.gwt.client.base.GwtClientUtils.nvl;
import static lsfusion.gwt.client.form.event.GKeyStroke.*;
import lsfusion.gwt.client.form.design.view.GFormLayout;

public abstract class GGridPropertyTable<T extends GridDataRecord, G extends GGridProperty, C extends GPlatformTableController<?, ?, ?>> extends GPropertyTable<T> implements GTableView {
    protected boolean columnsUpdated = true; //could be no properties on init
    protected boolean captionsUpdated = false;
    protected boolean footersUpdated = false;
    protected boolean dataUpdated = false;

    public static class RangeArrayList<T> extends ArrayList<T> {
        public void removeRange(int fromIndex, int toIndex) {
            super.removeRange(fromIndex, toIndex);
        }
    }
    protected RangeArrayList<T> rows = new RangeArrayList<>();

    // we have to keep it until updateDataImpl to have rows order
    // plus what's more important we shouldn't change selectedRow, before update'in rows, otherwise we'll have inconsistent selectedRow - rows state
    protected GGroupObjectValue currentKey;
    protected Integer currentExpandingIndex;

    public void setCurrentKey(GGroupObjectValue currentKey) {
        // we're counting on the checkUpdateCurrentRow to handle that case (otherwise there will be problems with the expandingIndex)
        // - unless a key, none too, is set and not shown yet
        if(!(GwtClientUtils.nullHashEquals(getSelectedKey(), currentKey) && !currentRowUpdated))
            setCurrentKey(currentKey, null);
    }
    public void setCurrentKey(GGroupObjectValue currentKey, Integer currentExpandingIndex) {
        this.currentKey = currentKey;
        this.currentExpandingIndex = currentExpandingIndex;

        this.currentRowUpdated = true;
    }

    @Override
    protected ArrayList<T> getRows() {
        return rows;
    }

    protected NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, PValue>> values = new NativeSIDMap<>();
    protected NativeSIDMap<GPropertyDraw, NativeHashMap<GGroupObjectValue, PValue>> loadings = new NativeSIDMap<>();
    // ... and what each property is drawn with besides, by the reader that brings it (GPropertyReaderValues)
    protected final GPropertyReaderValues attributes = new GPropertyReaderValues();

    protected NativeHashMap<GGroupObjectValue, PValue> rowBackgroundValues = new NativeHashMap<>();
    protected NativeHashMap<GGroupObjectValue, PValue> rowForegroundValues = new NativeHashMap<>();

    public static String getCaptionElementClass(NativeHashMap<GGroupObjectValue, PValue> propCaptionElementClasses, GPropertyDraw property, GGroupObjectValue columnKey) {
        if (propCaptionElementClasses != null)
            return PValue.getClassStringValue(propCaptionElementClasses.get(columnKey));

        return property.captionElementClass;
    }
    public static String getFooterElementClass(NativeHashMap<GGroupObjectValue, PValue> propFooterElementClasses, GPropertyDraw property, GGroupObjectValue columnKey) {
        if (propFooterElementClasses != null)
            return PValue.getClassStringValue(propFooterElementClasses.get(columnKey));

        return property.footerElementClass;
    }
    public static AppBaseImage getPropertyImage(NativeHashMap<GGroupObjectValue, PValue> propImages, GPropertyDraw property, GGroupObjectValue columnKey) {
        if (propImages != null)
            return PValue.getImageValue(propImages.get(columnKey)); // was converted in convertFileValue

        return property.appImage;
    }

    public static String getPropertyTooltip(NativeHashMap<GGroupObjectValue, PValue> propTooltips, GPropertyDraw property, GGroupObjectValue columnKey) {
        if (propTooltips != null)
            return getDynamicTooltip(propTooltips.get(columnKey));

        return property.tooltip;
    }

    public static String getDynamicComment(PValue commentObject) {
        String comment = PValue.getStringValue(commentObject);
        return comment != null ? comment.trim() : null;
    }

    public static String getDynamicTooltip(PValue tooltipObject) {
        String tooltip = PValue.getStringValue(tooltipObject);
        return tooltip != null ? tooltip.trim() : null;
    }

    protected GGridPropertyTableHeader getGridHeader(int i) {
        return (GGridPropertyTableHeader) getHeader(i);
    }

    protected GGridPropertyTableFooter getGridFooter(int i) {
        return (GGridPropertyTableFooter) getFooter(i);
    }

    public GGridSortableHeaderManager sortableHeaderManager;
    
    public GFont font;

    // the TABLE whose rows it draws - a list group's grid, or a tree -, and the platform's controller of it, whose
    // filter commands its keys give
    protected final G grid;
    protected final C groupController;

    public GGridPropertyTable(GFormController form, G grid, C groupController, GGroupObject groupObject, TableContainer tableContainer, GFont font) {
        super(form, groupObject, tableContainer, !groupObject.hasHeaders, !groupObject.hasFooters);

        this.grid = grid;
        this.groupController = groupController;
        this.font = font;

        setTableBuilder(new GGridPropertyTableBuilder<T>(this, form.form));

        GFormController.setBindingGroupObject(tableContainer, groupObject);

        // ADD FILTER
        addFilterBinding(new GKeyInputEvent(ADD_USER_FILTER_KEY_STROKE),
                event -> groupController.addFilter(event));
        // REPLACE FILTER
        addFilterBinding(new GKeyInputEvent(REPLACE_USER_FILTER_KEY_STROKE),
                event -> groupController.replaceFilter(event));
        // REMOVE FILTERS
        GFormController.BindingExec removeFilters = event -> groupController.resetFilters();
        addFilterBinding(new GKeyInputEvent(REMOVE_USER_FILTERS_KEY_STROKE),
                removeFilters);
        addFilterBinding(nativeEvent -> {
                    if (GKeyStroke.isEscapeKeyEvent(nativeEvent) && GKeyStroke.isPlainKeyEvent(nativeEvent)) {
                        GFilterInputController filter = groupController.getFilter();
                        return filter != null && filter.hasConditionsToReset();
                    }
                    return false;
                }, null, removeFilters);
        // AUTO FILTER
        addFilterBinding(GKeyStroke::isPossibleStartFilteringEvent,
                event -> {
                if (useQuickSearchInsteadOfQuickFilter()) {
                    quickSearch(event);
                } else {
                    GPropertyDraw filterProperty = null;
                    GGroupObjectValue filterColumnKey = null;
                    GPropertyDraw currentProperty = getSelectedProperty();
                    if(currentProperty != null && currentProperty.quickFilterProperty != null) {
                        filterProperty = currentProperty.quickFilterProperty;
                        filterColumnKey = filterProperty.getColumnKeyBeside(currentProperty, getSelectedColumnKey());
                    }

                    groupController.quickEditFilter(event, filterProperty, filterColumnKey);
                }
            });
        GwtClientUtils.setZeroZIndex(getElement());
    }

    public final ResizeHelper resizeHelper = new ResizeHelper() {

        @Override
        public int getChildAbsolutePosition(int index, boolean left) {
            Element element = getHeaderElement(index);
            return left ? element.getAbsoluteLeft() : element.getAbsoluteRight();
        }

        @Override
        public void propagateChildResizeEvent(int index, NativeEvent event, Element cursorElement) {
        }

        @Override
        public double resizeChild(int index, int delta) {
            return resizeColumn(index, delta);
        }

        @Override
        public boolean isChildResizable(int index) {
            return true;
        }

        @Override
        public boolean isResizeOnScroll(int index, NativeEvent event) {
            return false;
        }

        @Override
        public int getScrollSize(int index) {
            return 0;
        }

        @Override
        public int getChildCount() {
            return getColumnCount();
        }

        @Override
        public boolean isVertical() {
            return false;
        }
    };

    private void addFilterBinding(GInputEvent event, GFormController.BindingExec pressed) {
        addFilterBinding(event::isEvent, pressed);
    }
    private void addFilterBinding(GFormController.BindingCheck event, GFormController.BindingExec pressed) {
        addFilterBinding(event, GBindingMode.NO, pressed);
    }
    private void addFilterBinding(GFormController.BindingCheck event, GBindingMode bindPreview, GFormController.BindingExec pressed) {
        form.addBinding(event, new GBindingEnv(null, bindPreview, null, null, GBindingMode.ONLY, GBindingMode.NO, null, null, null), null, pressed, tableContainer, groupObject);
    }

    public GFont getFont() {
        return font;
    }

    public String getPattern(Cell cell, GPropertyDraw property, GGridPropertyTable<T, ?, ?>.GridPropertyColumn column) {
        T row = (T) cell.getRow();
        return column.getPattern(property, row);
    }

    public String getRegexp(Cell cell, GPropertyDraw property, GGridPropertyTable<T, ?, ?>.GridPropertyColumn column) {
        T row = (T) cell.getRow();
        return column.getRegexp(property, row);
    }

    public String getRegexpMessage(Cell cell, GPropertyDraw property, GGridPropertyTable<T, ?, ?>.GridPropertyColumn column) {
        T row = (T) cell.getRow();
        return column.getRegexpMessage(property, row);
    }

    public void activateColumn(int columnIndex) {
        if(columnIndex >= 0 && isFocusable(columnIndex))
            focusColumn(columnIndex, FocusUtils.Reason.ACTIVATE);
    }
    
    public GGroupObjectValue getSelectedKey() {
        GridDataRecord selectedRowValue = getSelectedRowValue();
        return selectedRowValue != null ? selectedRowValue.getKey() : null;
    }
    // ... and the current one: while a key set is not shown yet (setCurrentKey, till updateCurrentRow), that one - the
    // row it is going to be on, which the form's requests name meanwhile (GTableView.getCurrentKey)
    @Override
    public GGroupObjectValue getCurrentKey() {
        return currentRowUpdated ? currentKey : getSelectedKey();
    }

    protected Integer getSelectedExpandingIndex() {
        GridDataRecord selectedRowValue = getSelectedRowValue();
        return selectedRowValue != null ? selectedRowValue.getExpandingIndex() : null;
    }

    // there is a contract if there are keys there should be current object
    // but for example modifyFormChangesWithChangeCurrentObjectAsyncs removes object change (+ when there are no keys nothing is also send)
    // so we'll put current (last) key to ensure that selected row will match rows collection
    protected void checkUpdateCurrentRow() {
        // assert rowUpdated AND ! it's important to do this before update rows to have relevant selectedKey
        if(!currentRowUpdated)
            setCurrentKey(getSelectedKey(), getSelectedExpandingIndex());
    }

    private boolean currentRowUpdated = false;
    // the row of the current key (getCurrentKey): while a key set is not shown yet, the row it is going to be on - -1
    // where the rows have none -, else the selected one
    @Override
    public int getCurrentRow() {
        if (currentRowUpdated) {
            int row = currentKey != null ? getRowByKey(currentKey, currentExpandingIndex) : -1;

            // if we didn't find currentKey with that expandingIndex, it can be because the currentKey has become unexpanded
            // so we're just looking for the object record and then shifting this index with the expanding index
            if(currentExpandingIndex != null && !currentExpandingIndex.equals(GridDataRecord.objectExpandingIndex) &&
                    row < 0) {
                int objectRow = getRowByKey(currentKey, GridDataRecord.objectExpandingIndex);
                if(objectRow >= 0)
                    row = Math.min(objectRow + currentExpandingIndex + 1, getRowCount() - 1);
            }

            return row;
        }
        return getSelectedRow();
    }
    public T getCurrentRowValue() {
        int row = getCurrentRow();
        return row >= 0 ? getRowValue(row) : null;
    }
    public void updateCurrentRow() {
        if (currentRowUpdated) {
            setSelectedRow(getCurrentRow());

            currentKey = null;
            currentExpandingIndex = null;
            currentRowUpdated = false;
        }

        assert getSelectedRow() < getRowCount();
    }

    public GPropertyDraw getSelectedProperty() {
        if(getSelectedRow() >= 0 && getSelectedColumn() >= 0)
            return getProperty(getSelectedCell());
        return null;
    }

    public GGroupObjectValue getSelectedColumnKey() {
        if(getSelectedRow() >= 0 && getSelectedColumn() >= 0)
            return getColumnKey(getSelectedCell());
        return null;
    }

    public void removeProperty(GPropertyDraw property) {
        values.remove(property);
        loadings.remove(property);
        attributes.removeExtraReaders(property);

        columnsUpdated = true;
    }

    // what a property is drawn with, by its reader: its cells', or its column's - the header and the footer
    public void updateAttribute(GPropertyDraw property, GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        attributes.put(reader, values);

        if (reader.isCellAttribute(property))
            dataUpdated = true;
        else {
            captionsUpdated = true;
            footersUpdated = true;
        }
        if (reader == property.patternReader) // a cell's, but the footer is drawn by it too (getFooterPattern)
            footersUpdated = true;
    }

    public void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        rowBackgroundValues = values;
    }

    public void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        rowForegroundValues = values;
    }

    // ===== what it keeps, read back (GTableView): a cell's value and what a reader brings, a row's colors
    public PValue getValue(GPropertyDraw property, GGroupObjectValue key) {
        NativeHashMap<GGroupObjectValue, PValue> propertyValues = values.get(property);
        return propertyValues != null ? propertyValues.get(key) : null;
    }
    public PValue getAttribute(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key) {
        return attributes.get(reader, key);
    }
    public PValue getRowBackgroundValue(GGroupObjectValue key) {
        return rowBackgroundValues.get(key);
    }
    public PValue getRowForegroundValue(GGroupObjectValue key) {
        return rowForegroundValues.get(key);
    }

    public void headerClicked(int columnIndex, boolean ctrlDown, boolean shiftDown) {
        sortableHeaderManager.headerClicked(columnIndex, ctrlDown, shiftDown);
        updateHeadersDOM(false);
    }

    public Boolean getSortDirection(GGridPropertyTableHeader header) {
        return sortableHeaderManager.getSortDirection(getHeaderIndex(header));
    }
    
    protected boolean useQuickSearchInsteadOfQuickFilter() {
        return false;
    }

    protected void quickSearch(NativeEvent event) {
        //do nothing by default
    }

    public G getGrid() {
        return grid;
    }

    // the orders the form has for a group changed: the header draws them as it reads them
    public void updateOrders() {
        headersChanged();
    }

    public void runGroupReport() {
        form.runTableReport(grid);
    }

    public void selectNextCellInColumn(boolean forward, NativeEvent event) {
        selectionHandler.nextColumn(forward, FocusUtils.Reason.KEYNEXTNAVIGATE, event);
    }

    public static class GridPropertyTableSelectionHandler<T extends GridDataRecord> extends DataGridSelectionHandler<T> {
        public GridPropertyTableSelectionHandler(DataGrid<T> table) {
            super(table);
        }

        @Override
        public boolean handleKeyEvent(Event event, FocusUtils.Reason reason) {
            assert BrowserEvents.KEYDOWN.equals(event.getType());

            int keyCode = event.getKeyCode();
            if (keyCode == KeyCodes.KEY_HOME && !event.getCtrlKey()) {
                int i=0;
                while (!isFocusable(i))
                    i++;
                changeColumn(i, reason, event);
                return true;
            } else if (keyCode == KeyCodes.KEY_END && !event.getCtrlKey()) {
                int i=display.getColumnCount()-1;
                while (!isFocusable(i))
                    i--;
                changeColumn(i, reason, event);
                return true;
            }
            return super.handleKeyEvent(event, reason);
        }
    }

    @Override
    protected GSize getColumnWidth(int column) {
        if(resized)
            return GSize.getResizeSize(doublePrefs[column]);

        return prefs[column];
    }

    @Override
    protected double getColumnFlexPerc(int column) {
        return flexPercents[column];
    }

    @Override
    public boolean isColumnFlex(int column) {
        return baseFlexes[column] > 0;
    }

    private double[] flexPercents;
    private void updateLayoutWidthColumns() {
        double totalFlexValues = 0;
        int columnCount = getColumnCount();
        for (int i = 0; i < columnCount; i++)
            totalFlexValues += flexes[i];

        int precision = 10000;
        int restPercent = 100 * precision;
        flexPercents = new double[columnCount];
        for(int i=0;i<columnCount;i++) {
            if(baseFlexes[i] > 0) {
                double flex = flexes[i];
                int flexPercent = (int) Math.round(flex * restPercent / totalFlexValues);
                restPercent -= flexPercent;
                totalFlexValues -= flex;
                flexPercents[i] = ((double) flexPercent / (double) precision);
            }
        }
    }

    private boolean[] flexPrefs;
    public double resizeColumn(int column, int delta) {
//        int body = ;
        int columnCount = getColumnCount();
        if(!resized) {
            resized = true;
            doublePrefs = new double[columnCount];
            intBasePrefs = new int[columnCount];
            flexPrefs = new boolean[columnCount];
            for (int i = 0; i < columnCount; i++) {
                Double pxPref = prefs[i].getResizeSize();
                Integer pxBasePref = basePrefs[i].getIntResizeSize();
                doublePrefs[i] = pxPref != null ? pxPref : -1.0;
                intBasePrefs[i] = pxBasePref != null ? pxBasePref : -1;
                flexPrefs[i] = false;
            }
            prefs = null;
            basePrefs = null;

            margins = 0;
            for (int i = 0; i < columnCount; i++) {
                int actualSize = getClientColumnWidth(i);
                if(doublePrefs[i] < -0.5 || intBasePrefs[i] < 0) {
                    if(doublePrefs[i] < -0.5)
                        doublePrefs[i] = actualSize;
                    if(intBasePrefs[i] < 0)
                        intBasePrefs[i] = actualSize;
                }
                margins += getFullColumnWidth(i) - actualSize;
            }
        }

        // the resized column is allowed to get narrower than its value width (the other columns keep their bases)
        boolean shrink = isColumnResizeShrink(column);
        int[] resizeBasePrefs = intBasePrefs;
        if(shrink) {
            resizeBasePrefs = Arrays.copyOf(intBasePrefs, columnCount);
            resizeBasePrefs[column] = Math.min(resizeBasePrefs[column], RESIZE_SHRINK_MIN_WIDTH);
        }

        int viewWidth = getViewportWidth() - margins;
        double restDelta = GwtClientUtils.calculateNewFlexes(column, delta, viewWidth, doublePrefs, flexes, resizeBasePrefs, baseFlexes, flexPrefs, true, isResizeOverflow(), margins, false);

        if(shrink)
            restoreShrunkColumnBase(column, viewWidth);

        for (int i = 0; i < columnCount; i++) {
            int userWidth = (int) Math.round(doublePrefs[i]);
            // a shrinkable column at its base saves no width, so that it follows its base when the base changes (for example, with the font)
            setUserWidth(i, isColumnResizeShrink(i) && userWidth == intBasePrefs[i] ? null : userWidth);
            setUserFlex(i, flexes[i]);
        }

        updateLayoutWidthColumns();

        widthsChanged();
        onResize();

        return restDelta;
    }

    // calculateNewFlexes turns the part of the pref above the lowered base into flex, so the column would be squeezed down to that base when the view narrows:
    // the pref goes back to the base (or to the width, if it is narrower), the rest of the width stays flex, and the other columns keep their widths
    private void restoreShrunkColumnBase(int column, int viewWidth) {
        double totalPref = 0.0;
        double totalFlex = 0.0;
        for (int i = 0; i < doublePrefs.length; i++) {
            totalPref += doublePrefs[i];
            totalFlex += flexes[i];
        }
        double flexWidth = viewWidth - totalPref;
        if(!(flexWidth > 0.0 && totalFlex > 0.0)) // no free space, the widths are the prefs
            return;

        double width = doublePrefs[column] + flexWidth * flexes[column] / totalFlex;
        double pref = Math.min(width, intBasePrefs[column]);
        // the new flex is the rest of the width at the current px per flex unit (flexWidth / totalFlex), and the move of px from flex to the pref keeps that ratio,
        // so the flexes of the other columns stay as they are
        flexes[column] = (width - pref) * totalFlex / flexWidth;
        doublePrefs[column] = pref;
    }

    public Widget getPopupOwnerWidget() {
        return getWidget();
    }

    protected abstract void setUserWidth(GPropertyDraw property, Integer value);
    protected abstract void setUserFlex(GPropertyDraw property, Double value);
    protected abstract Integer getUserWidth(GPropertyDraw property);
    protected abstract Double getUserFlex(GPropertyDraw property);

    protected abstract GPropertyDraw getColumnPropertyDraw(int i);
    protected abstract GGroupObjectValue getColumnKey(int i);
    // the group a row is a row of, null for a row that is none's: what the row's element says of it
    // (GGridPropertyTableBuilder)
    protected abstract GGroupObject getRowGroup(T row);

    protected void updateCaptions() {
        if (captionsUpdated) {
            for (int i = 0, size = getColumnCount(); i < size; i++) {
                updatePropertyHeader(i);
            }
            headersChanged();
            captionsUpdated = false;
        }
    }

    protected void updateFooters() {
        if (footersUpdated) {
            for (int i = 0, size = getColumnCount(); i < size; i++) {
                updatePropertyFooter(i);
            }
            headersChanged();
            footersUpdated = false;
        }
    }

    private boolean resized;
    private double[] doublePrefs;  // mutable, should be equal to prefs
    private int[] intBasePrefs;
    private int margins;

    private double[] flexes;
    private double[] baseFlexes;
    private GSize[] prefs;
    private GSize[] basePrefs;

    public void updateLayoutWidth() {
        int columnsCount = getColumnCount();

        resized = false;
        doublePrefs = null;
        intBasePrefs = null;
        flexPrefs = null;
        margins = 0;

        flexes = new double[columnsCount];
        baseFlexes = new double[columnsCount];

        prefs = new GSize[columnsCount];
        basePrefs = new GSize[columnsCount];
        for (int i = 0; i < columnsCount; ++i) {
            double baseFlex = getColumnFlex(i);
            baseFlexes[i] = baseFlex;

            GSize basePref = getColumnBaseWidth(i);
            basePrefs[i] = basePref;

            GSize pref = basePref;
            Integer userWidth = getUserWidth(i);
            if(baseFlex > 0 && userWidth != null) {
                if(isColumnResizeShrink(i))
                    pref = GSize.getResizeSize(Math.max(userWidth, RESIZE_SHRINK_MIN_WIDTH));
                else
                    pref = pref.max(GSize.getResizeSize(userWidth));
            }
            prefs[i] = pref;

            double flex = baseFlex;
            Double userFlex = getUserFlex(i);
            if(baseFlex > 0 && userFlex != null)
                flex = userFlex;
            flexes[i] = flex;
        }
        updateLayoutWidthColumns();
    }

    protected void updatePropertyHeader(int index) {
        updatePropertyHeader(getColumnKey(index), getColumnPropertyDraw(index), index);
    }

    protected void updatePropertyHeader(GGroupObjectValue columnKey, GPropertyDraw property, int index) {
        String columnCaption = getPropertyCaption(property, columnKey);
        GGridPropertyTableHeader header = getGridHeader(index);
        if(header != null) {
            header.setCaption(columnCaption, property.notNull, property.hasChangeAction);
            header.setCaptionElementClass(getCaptionElementClass(property, columnKey));
            header.setImage(!property.isAction() ? getPropertyImage(property, columnKey) : null);
            header.setPaths(property.path, property.creationPath, property.formPath);
            header.setTooltip(property.getTooltip(nvl(getPropertyTooltip(property, columnKey), columnCaption)));
        } else
            assert property.ignoreHasHeaders || columnCaption == null || columnCaption.isEmpty();
    }

    protected void updatePropertyFooter(int index) {
        updatePropertyFooter(getColumnKey(index), getColumnPropertyDraw(index), index);
    }

    protected void updatePropertyFooter(GGroupObjectValue columnKey, GPropertyDraw property, int index) {
        GGridPropertyTableFooter footer = getGridFooter(index);
        if(footer != null) {
            footer.setValue(getPropertyFooter(property, columnKey));
            footer.setFooterElementClass(getFooterElementClass(property, columnKey));
            footer.setPattern(getFooterPattern(property));
        }
    }

    protected Pair<GGroupObjectValue, PValue> setLoadingValueAt(GPropertyDraw property, GGroupObjectValue propertyRowKey, int columnIndex, GGroupObjectValue propertyColumnKey, PValue value) {
        if(propertyRowKey == null)
            return null;

        if(columnIndex < 0)
            return null;

        int rowIndex = getRowByKey(propertyRowKey, GridDataRecord.objectExpandingIndex);
        if(rowIndex < 0)
            return null;

        GridPropertyColumn column = getGridColumn(columnIndex);
        T rowRecord = getRowValue(rowIndex);
        Cell cell = new Cell(rowIndex, columnIndex, column, rowRecord);

        PValue oldValue = column.getValue(property, rowRecord);

        setLoadingAt(cell);
        if(value != PValue.UNDEFINED) // none to show - an action's run, a value the server decides -: its own, loading
            setValueAt(cell, value);

        column.updateDom(cell, getElement(cell));

        return new Pair<>(GGroupObjectValue.getFullKey(propertyRowKey, propertyColumnKey), oldValue);
    }


    public Pair<lsfusion.gwt.client.form.view.Column, String> getFilterColumn(GPropertyDraw property, GGroupObjectValue columnKey) {
        return property.getFilterColumn(columnKey, getPropertyCaption(property, columnKey));
    }

    protected String getPropertyCaption(GPropertyDraw property, GGroupObjectValue columnKey) {
        String userCaption = getUserCaption(property);
        if (userCaption != null)
            return userCaption;

        return property.getCaption(attributes.get(property.captionReader), columnKey);
    }

    protected String getCaptionElementClass(GPropertyDraw property, GGroupObjectValue columnKey) {
        return getCaptionElementClass(attributes.get(property.captionElementClassReader), property, columnKey);
    }

    protected String getFooterElementClass(GPropertyDraw property, GGroupObjectValue columnKey) {
        return getFooterElementClass(attributes.get(property.footerElementClassReader), property, columnKey);
    }

    protected String getFooterPattern(GPropertyDraw property) {
        NativeHashMap<GGroupObjectValue, PValue> propPatterns = attributes.get(property.patternReader);
        if (propPatterns != null) {
            PValue pattern = propPatterns.firstValue();
            if (pattern != null)
                return PValue.getStringValue(pattern);
        }
        return null;
    }

    protected AppBaseImage getPropertyImage(GPropertyDraw property, GGroupObjectValue columnKey) {
        return getPropertyImage(attributes.get(property.imageReader), property, columnKey);
    }

    protected String getPropertyTooltip(GPropertyDraw property, GGroupObjectValue columnKey) {
        return getPropertyTooltip(attributes.get(property.tooltipReader), property, columnKey);
    }

    protected PValue getPropertyFooter(GPropertyDraw property, GGroupObjectValue columnKey) {
        return attributes.get(property.footerReader, columnKey);
    }

    // ... and what a cell of the property is drawn with: what its reader gives for the cell, else the property's own
    protected Boolean getCellReadOnly(GPropertyDraw property, GGroupObjectValue fullKey) {
        return PValue.get3SBooleanValue(attributes.get(property.readOnlyReader, fullKey));
    }

    protected String getCellGridElementClass(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue gridElementClass = attributes.get(property.gridElementClassReader, fullKey);
        return gridElementClass == null ? property.elementClass : PValue.getClassStringValue(gridElementClass);
    }

    protected String getCellValueElementClass(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue valueElementClass = attributes.get(property.valueElementClassReader, fullKey);
        return valueElementClass == null ? property.valueElementClass : PValue.getClassStringValue(valueElementClass);
    }

    protected GFont getCellFont(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue font = attributes.get(property.fontReader, fullKey);
        return font == null ? property.font : PValue.getFontValue(font);
    }

    protected String getCellBackground(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue background = attributes.get(property.backgroundReader, fullKey);
        return background == null ? property.getBackground() : PValue.getColorStringValue(background);
    }

    protected String getCellForeground(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue foreground = attributes.get(property.foregroundReader, fullKey);
        return foreground == null ? property.getForeground() : PValue.getColorStringValue(foreground);
    }

    protected String getCellPlaceholder(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue placeholder = attributes.get(property.placeholderReader, fullKey);
        return placeholder == null ? property.placeholder : PValue.getStringValue(placeholder);
    }

    protected String getCellPattern(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue pattern = attributes.get(property.patternReader, fullKey);
        return pattern == null ? property.getPattern() : PValue.getStringValue(pattern);
    }

    protected String getCellRegexp(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue regexp = attributes.get(property.regexpReader, fullKey);
        return regexp == null ? property.regexp : PValue.getStringValue(regexp);
    }

    protected String getCellRegexpMessage(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue regexpMessage = attributes.get(property.regexpMessageReader, fullKey);
        return regexpMessage == null ? property.regexpMessage : PValue.getStringValue(regexpMessage);
    }

    protected String getCellValueTooltip(GPropertyDraw property, GGroupObjectValue fullKey) {
        PValue valueTooltip = attributes.get(property.valueTooltipReader, fullKey);
        return valueTooltip == null ? property.valueTooltip : PValue.getStringValue(valueTooltip);
    }

    protected AppBaseImage getCellImage(GPropertyDraw property, GGroupObjectValue fullKey) {
        return property.isAction() ? PValue.getImageValue(attributes.get(property.imageReader, fullKey)) : null;
    }

    protected PValue getCellPropertyCustomOptions(GPropertyDraw property, GGroupObjectValue fullKey) {
        return attributes.get(property.propertyCustomOptionsReader, fullKey);
    }

    protected Boolean isResizeOverflow() {
        return grid.resizeOverflow;
    }

    private static final int RESIZE_SHRINK_MIN_WIDTH = 20;

    // can the user make the column narrower than its value width (only for stretchable columns, the others keep fixed widths)
    protected boolean isColumnResizeShrink(int i) {
        if(!(getColumnFlex(i) > 0))
            return false;
        Boolean resizeShrink = getColumnPropertyDraw(i).resizeShrink;
        return resizeShrink != null ? resizeShrink : getGrid().resizeShrink;
    }

    public GSize getUserHeaderHeight() {
        return null;
    }

    protected String getUserCaption(GPropertyDraw propertyDraw) {
        return null;
    }

    protected double getColumnFlex(int i) {
        return getColumnPropertyDraw(i).getFlex(RendererType.GRID);
    }

    protected void setUserWidth(int i, Integer width) {
        setUserWidth(getColumnPropertyDraw(i), width);
    }
    protected void setUserFlex(int i, double width) {
        setUserFlex(getColumnPropertyDraw(i), width);
    }

    protected Integer getUserWidth(int i) {
        return getUserWidth(getColumnPropertyDraw(i));
    }
protected Double getUserFlex(int i) {
        return getUserFlex(getColumnPropertyDraw(i));
    }
    protected GSize getColumnBaseWidth(int i) {
        // we need not null, because table with table-layout:fixed, uses auto which just split the rest percents equally
        // and table-layout:auto won't do for a lot of reasons
        // plus calc(100px+3%) doesn't work (despite the css specification), however not sure that this would help
        // plus there is a problem with paddings:
        //      when setting width to a column, this width is set "with paddings", that could be fixed, by setting widths for the first row (however in that case we would have to create one invisible virtual row in the header)
        //      but the main problem is that % percentage works really odd (but only in Chrome, in Firefox it works fine), it respects paddings, but not the way it does in divs (i.e subtract paddings, and then split the rest). This might create problems in resizing,
        //      plus Firefox doesn't respect min-width for td (as well as Chrome)
        // but there is another way : to create separate columns for flex props : one fixed size, one percent size, and set colspan 2 for headers / rows
        return getColumnPropertyDraw(i).getValueWidth(font, true, true);
    }

    private <C> Element getRenderElement(Cell cell, TableCellElement parent) {
        if(parent == null)
            return null;

        GPropertyDraw property = getProperty(cell);
        if(property == null)
            return null;

        return GPropertyTableBuilder.getRenderSizedElement(parent, property, RendererType.GRID);
    }

    protected Element getSelectedRenderElement(int column) {
        return getRenderElement(getSelectedCell(column), getSelectedElement(column));
    }

    protected ExecuteEditContext getSelectedEditContext(int column) {
        return getEditContext(getSelectedCell(column), getSelectedRenderElement(column));
    }

    public <C> void onBrowserEvent(Cell cell, EventHandler eventHandler, Column<T, C> column, TableCellElement parent) {
        Element renderElement = getRenderElement(cell, parent);

        form.onPropertyBrowserEvent(eventHandler, renderElement, parent != null, getTableDataFocusElement(),
                handler -> selectionHandler.onCellBefore(handler, cell, rowChanged -> isChangeOnSingleClick(cell, eventHandler.event, (Boolean) rowChanged, column), () -> renderElement != null ? InputBasedCellRenderer.getFocusEventTarget(renderElement, eventHandler.event) : null),
                handler -> column.onEditEvent(handler, cell, renderElement),
                handler -> selectionHandler.onCellAfter(handler, cell),
                handler -> copyDataToClipboard(cell, renderElement),
                handler -> pasteDataFromClipboard(cell, renderElement, handler),
                false, cell.getColumn().isCustomRenderer(RendererType.GRID), true);
    }

    public void copyDataToClipboard(Cell cell, Element renderElement) {
        CopyPasteUtils.putIntoClipboard(renderElement);
    }

    public void pasteDataFromClipboard(Cell cell, Element renderElement, EventHandler handler) {
        CopyPasteUtils.getFromClipboard(handler, line ->
            pasteData(cell, renderElement, GwtClientUtils.getClipboardTable(line)));
    }

    protected List<Integer> getSelectedPasteColumns(Cell cell) {
        return null;
    }

    @Override
    public void pasteData(Cell cell, Element renderElement, List<List<String>> table) {
        if (!table.isEmpty() && !table.get(0).isEmpty()) {
            int currentColumn = cell.getColumnIndex();

            List<Integer> selectedColumns = getSelectedPasteColumns(cell);
            boolean forceGroupChange = selectedColumns != null;
            for (int selectedColumn : forceGroupChange ? selectedColumns : Collections.singletonList(cell.getColumnIndex())) {
                Cell pasteCell = cell;
                Element pasteRenderElement = renderElement;
                if (selectedColumn != currentColumn) {
                    pasteCell = new Cell(cell.getRowIndex(), selectedColumn, getColumn(selectedColumn), (RowIndexHolder) cell.getRow());
                    pasteRenderElement = getRenderElement(pasteCell, getElement(pasteCell));
                }
                form.pasteValue(getEditContext(pasteCell, pasteRenderElement), table.get(0).get(0), forceGroupChange);
            }
        }
    }

    // whether the grid's keys stop on a column of the property: unless it says focusable = FALSE - a React view's grid
    // too (GReactFormData's activateColumn)
    public static boolean isFocusable(GPropertyDraw property) {
        return property.focusable == null || property.focusable;
    }

    public abstract class GridPropertyColumn extends Column<T, Object> {
        // the property the column is of: a grid column's, the last group's in a tree's column - where a cell of
        // another group draws that group's property in the column's place, or none (getProperty(cell))
        public final GPropertyDraw property;

        public GridPropertyColumn(GPropertyDraw property) {
            this.property = property;
        }

        @Override
        public boolean isCustomRenderer(RendererType rendererType) {
            return property.getCellRenderer(rendererType).isCustomRenderer();
        }

        @Override
        public boolean isFocusable() {
            return GGridPropertyTable.isFocusable(property);
        }

        @Override
        public boolean isSticky() {
            return property.sticky;
        }

        protected abstract PValue getValue(GPropertyDraw property, T record);
        protected abstract boolean isLoading(GPropertyDraw property, T record);
        protected abstract AppBaseImage getImage(GPropertyDraw property, T record);
        protected abstract String getGridElementClass(GPropertyDraw property, T record);
        protected abstract String getValueElementClass(GPropertyDraw property, T record);
        protected abstract GFont getFont(GPropertyDraw property, T record);
        protected abstract String getBackground(GPropertyDraw property, T record);
        protected abstract String getForeground(GPropertyDraw property, T record);
        protected abstract String getPlaceholder(GPropertyDraw property, T record);
        protected abstract String getPattern(GPropertyDraw property, T record);
        protected abstract String getRegexp(GPropertyDraw property, T record);
        protected abstract String getRegexpMessage(GPropertyDraw property, T record);
        protected abstract String getValueTooltip(GPropertyDraw property, T record);
        protected abstract PValue getPropertyCustomOptions(GPropertyDraw property, T record);

        @Override
        public void onEditEvent(EventHandler handler, Cell editCell, Element editRenderElement) {
            form.executePropertyEventAction(handler, getEditContext(editCell, editRenderElement));
        }

        public void renderDom(Cell cell, TableCellElement cellElement) {
            GPropertyDraw property = getProperty(cell);
            // the cell can be re-rendered for another property in a tree; the hidden column row (no row value, used for sizing) is not labeled
            if(cell.getRow() != null)
                setColumnDebugInfo(cellElement, property, getColumnKey(cell));

            if(property == null) // in tree there can be no property in groups other than last
                return;

            Element renderElement = GPropertyTableBuilder.renderSized(cellElement, property, font, RendererType.GRID);
            form.render(property, renderElement, getRenderContext(cell, renderElement, property, this));
        }

        @Override
        public void updateDom(Cell cell, TableCellElement cellElement) {
            GPropertyDraw property = getProperty(cell);
            if (property == null) // in tree there can be no property in groups other than last
                return;

            // RERENDER IF NEEDED : we don't have the previous state, so we have to store it in element

            Element renderElement = GPropertyTableBuilder.getRenderSizedElement(cellElement, property, RendererType.GRID);
            form.update(property, renderElement, getUpdateContext(cell, renderElement, property, this));
        }
//
//        @Override
//        public Element getSizedDom(Cell cell, TableCellElement cellElement) {
//            GPropertyDraw property = getProperty(cell);
//            if (property == null) // in tree there can be no property in groups other than last
//                return super.getSizedDom(cell, cellElement);
//
//            return GPropertyTableBuilder.getRenderSizedElement(cellElement, property);
//        }
    }

    protected static boolean incrementalUpdate = true;
    protected void incUpdateRowIndices(int startFrom, int shift) {
        assert incrementalUpdate;

        for(int i=startFrom,size=rows.size();i<size;i++) {
            GridDataRecord row = rows.get(i);
            assert row.getRowIndex() + shift == i;
            row.rowIndex = i;
        }
    }

    // debug info, the same label as the property has in the panel - and, of a property grouped in COLUMNS, the key of
    // its column (GFormLayout.setPropertyName)
    public void setColumnDebugInfo(Element element, GPropertyDraw property, GGroupObjectValue columnKey) {
        if(property != null)
            element.setAttribute("lsfusion-container", property.sID);
        else
            element.removeAttribute("lsfusion-container");
        GFormLayout.setPropertyName(element, property, property != null ? property.getColumnKeyString(columnKey, form.form) : null);
    }

    public GridPropertyColumn getGridColumn(int column) {
        return (GridPropertyColumn) getColumn(column);
    }

    @Override
    protected RenderContext getRenderContext(Cell cell, Element renderElement, GPropertyDraw property, GGridPropertyTable<T, ?, ?>.GridPropertyColumn column) {
        return new RenderContext() {
            @Override
            public GFormController getForm() {
                return form;
            }

            @Override
            public boolean globalCaptionIsDrawn() {
                return GGridPropertyTable.this.globalCaptionIsDrawn();
            }

            @Override
            public Boolean isPropertyReadOnly() {
                return GGridPropertyTable.this.isReadOnly(cell);
            }

            @Override
            public GFont getFont() {
                return GGridPropertyTable.this.getFont();
            }

            @Override
            public RendererType getRendererType() {
                return RendererType.GRID;
            }

            @Override
            public boolean isInputRemoveAllPMB() {
                return true;
            }

            @Override
            public String getPattern() {
                return GGridPropertyTable.this.getPattern(cell, property, column);
            }

            @Override
            public String getRegexp() {
                return GGridPropertyTable.this.getRegexp(cell, property, column);
            }

            @Override
            public Widget getPopupOwnerWidget() {
                return GGridPropertyTable.this.getPopupOwnerWidget();
            }

            @Override
            public String getRegexpMessage() {
                return GGridPropertyTable.this.getRegexpMessage(cell, property, column);
            }

            @Override
            public String getDefaultValue() {
                return null;
            }
        };
    }

    private boolean globalCaptionIsDrawn() {
        return true;
    }

    public UpdateContext getUpdateContext(Cell cell, Element renderElement, GPropertyDraw property, GGridPropertyTable<T, ?, ?>.GridPropertyColumn column) {
        return new UpdateContext() {
            @Override
            public void getAsyncValues(String value, String actionSID, AsyncCallback<GFormController.GAsyncResult> callback, int increaseValuesNeededCount) {
                form.getAsyncValues(value, getEditContext(cell, renderElement), actionSID, callback, increaseValuesNeededCount);
            }

            @Override
            public void changeProperty(PValue changeValue, GFormController.ChangedRenderValueSupplier renderValueSupplier) {
                form.changeProperty(getEditContext(cell, renderElement), changeValue, renderValueSupplier);
            }

            @Override
            public GFormController getForm() {
                return form;
            }

            @Override
            public Boolean isPropertyReadOnly() {
                return GGridPropertyTable.this.isReadOnly(cell);
            }

            @Override
            public boolean globalCaptionIsDrawn() {
                return GGridPropertyTable.this.globalCaptionIsDrawn();
            }

            @Override
            public PValue getValue() {
                return column.getValue(property, (T) cell.getRow());
            }

            @Override
            public GGroupObjectValue getFullKey() {
                GGroupObjectValue rowKey = property.isList ? getRowKey(cell) : GGroupObjectValue.EMPTY;
                return GGroupObjectValue.getFullKey(rowKey, getColumnKey(cell));
            }

            @Override
            public boolean highlightDuplicateValue(PValue value) {
                return GGridPropertyTable.this.highlightDuplicateValue(cell, value);
            }

            @Override
            public boolean isLoading() {
                return column.isLoading(property, (T) cell.getRow());
            }

            @Override
            public boolean isPendingRead() {
                return PValue.getBooleanValue(getAttribute(property, property.pendingReader, GGroupObjectValue.EMPTY));
            }

            @Override
            public boolean isSelectedRow() {
                return GGridPropertyTable.this.isSelectedRow(cell);
            }

            public boolean isFocusedColumn() {
                return GGridPropertyTable.this.isFocusedColumn(cell);
            }

            @Override
            public AppBaseImage getImage() {
                return column.getImage(property, (T) cell.getRow());
            }

            @Override
            public CellRenderer.ToolbarAction[] getToolbarActions() {
                return !property.toolbarActions || isPropertyReadOnly() != null ? UpdateContext.super.getToolbarActions() : property.getQuickAccessActions(isSelectedRow(), isFocusedColumn());
            }

            @Override
            public String getGridElementClass() {
                T row = (T) cell.getRow();
                return column.getGridElementClass(property, row);
            }

            @Override
            public String getValueElementClass() {
                T row = (T) cell.getRow();
                return column.getValueElementClass(property, row);
            }

            @Override
            public GFont getFont() {
                T row = (T) cell.getRow();
                return column.getFont(property, row);
            }

            @Override
            public String getBackground() {
                T row = (T) cell.getRow();
                String background = column.getBackground(property, row);
                return background != null ? background : row.getRowBackground();
            }

            @Override
            public String getForeground() {
                T row = (T) cell.getRow();
                String foreground = column.getForeground(property, row);
                return foreground != null ? foreground : row.getRowForeground();
            }

            @Override
            public String getPlaceholder() {
                T row = (T) cell.getRow();
                return column.getPlaceholder(property, row);
            }

            @Override
            public String getPattern() {
                return GGridPropertyTable.this.getPattern(cell, property, column);
            }

            @Override
            public String getRegexp() {
                T row = (T) cell.getRow();
                return column.getRegexp(property, row);
            }

            @Override
            public String getRegexpMessage() {
                T row = (T) cell.getRow();
                return column.getRegexpMessage(property, row);
            }

            @Override
            public String getValueTooltip() {
                T row = (T) cell.getRow();
                return column.getValueTooltip(property, row);
            }

            @Override
            public PValue getPropertyCustomOptions() {
                T row = (T) cell.getRow();
                return column.getPropertyCustomOptions(property, row);
            }

            @Override
            public Widget getPopupOwnerWidget() {
                return GGridPropertyTable.this.getPopupOwnerWidget();
            }

            @Override
            public RendererType getRendererType() {
                return RendererType.GRID;
            }
        };
    }

    @Override
    public void changeSelectedCell(int row, int column, FocusUtils.Reason reason, NativeEvent event) {
        form.checkCommitEditing(event);

        super.changeSelectedCell(row, column, reason, event);

        if(!checkFocusElement(reason, null))
            focus(reason);
    }

    public void focus(FocusUtils.Reason reason) {
        FocusUtils.focus(getTableDataFocusElement(), reason);
    }

    @Override
    public void focusedChanged(Element target) {
        super.focusedChanged(target);

        // the focus that comes to the table's box, or has a reason (the platform gives it), goes on to the current cell; what takes it by itself keeps it, as a control pressed before the table gets the press that makes its cell current
        if(target == getTableDataFocusElement() || FocusUtils.getFocusReason(target) != null)
            checkFocusElement(null, target);
    }

    private boolean checkFocusElement(FocusUtils.Reason reason, Element target) {
        int selectedColumn = getSelectedColumn();
        Element selectedRenderElement = selectedColumn >= 0 && getSelectedRow() >= 0 ? getSelectedRenderElement(selectedColumn) : null;

        if(isFocused() && selectedRenderElement != null) {
            Object focusElement = CellRenderer.getFocusElement(selectedRenderElement);
            if (focusElement != null && focusElement != CellRenderer.NULL && focusElement != target) { // last check - optimization
                if(target != null) {
                    assert reason == null;
                    reason = FocusUtils.getFocusReason(target);
                    if(reason == null)
                        reason = FocusUtils.Reason.FOCUSNAVIGATE;
                }
                FocusUtils.focus((Element) focusElement, reason);
                return true;
            }
        }
        return false;
    }
}
