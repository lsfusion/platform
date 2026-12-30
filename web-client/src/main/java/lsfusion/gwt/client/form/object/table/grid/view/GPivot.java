package lsfusion.gwt.client.form.object.table.grid.view;

import com.google.gwt.core.client.*;
import com.google.gwt.dom.client.*;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.ui.MenuBar;
import com.google.gwt.user.client.ui.MenuItem;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.base.Result;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeStringMap;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.GFlexAlignment;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.classes.GObjectType;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.*;
import lsfusion.gwt.client.controller.remote.DeferredRunner;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.design.GFontMetrics;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.filter.user.GFilter;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.object.table.tree.view.GTreeColumnValue;
import lsfusion.gwt.client.form.object.table.tree.view.GTreeColumnValueType;
import lsfusion.gwt.client.form.object.table.tree.view.GTreeTable;
import lsfusion.gwt.client.form.object.table.view.GGridPropertyTableHeader;
import lsfusion.gwt.client.form.property.*;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;
import lsfusion.gwt.client.form.property.cell.view.RenderContext;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.property.cell.view.UpdateContext;
import lsfusion.gwt.client.form.property.table.view.GPropertyTableBuilder;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.gwt.client.view.ColorThemeChangeListener;
import lsfusion.gwt.client.view.MainFrame;
import lsfusion.gwt.client.view.StyleDefaults;

import java.util.*;

import static java.lang.Integer.decode;
import static lsfusion.gwt.client.base.GwtSharedUtils.nullEmpty;
import static lsfusion.gwt.client.base.view.ColorUtils.*;
import static lsfusion.gwt.client.view.StyleDefaults.*;
import static lsfusion.gwt.client.form.property.JSValueConverter.convertToJSValue;
import static lsfusion.gwt.client.form.property.JSValueConverter.fromObject;
import static lsfusion.gwt.client.form.property.JSValueConverter.fromString;

public class GPivot extends GStateTableView implements ColorThemeChangeListener, RenderContext {

    private final String ICON_LEAF = "tree_leaf.png";
    private final String ICON_OPEN = "tree_open.png";
    private final String ICON_CLOSED = "tree_closed.png";
    private final static String ICON_BRANCH = "tree_dots_branch.png";
    private final static String ICON_PASSBY = "tree_dots_passby.png";

    private final String CELL_HEAT_COLOR_ATTRIBUTE_KEY = "data-heat-color";
    private final String CELL_ROW_LEVEL_ATTRIBUTE_KEY = "data-row-level";
    private final String CELL_COLUMN_LEVEL_ATTRIBUTE_KEY = "data-column-level";

    //default values from mainframe.css
    private final static String defaultFontFamily = "Segoe UI";
    private final static int defaultFontSize = 9;

    private GPropertyDraw selectedProperty;

    public GPivot(GFormController formController, GPlatformGridController gridController, GPropertyDraw selectedProperty, TableContainer tableContainer) {
        super(formController, gridController, tableContainer);
        this.selectedProperty = selectedProperty;

        GwtClientUtils.addClassName(getDrawElement(), "pivotTable");

        MainFrame.addColorThemeChangeListener(this);

        GwtClientUtils.setZeroZIndex(getElement());
    }

    @Override
    public void destroy() {
        MainFrame.removeColorThemeChangeListener(this);
    }

    public String getTDValue(Element th) {
        return th.getPropertyString("column");
    }
    public void renderTD(Element th, boolean rerender, boolean defaultHeaderHeight, Boolean sortDir, JavaScriptObject captionValue) {
        String caption = fromObject(captionValue).toString();
        Column column = columnMap.get(caption);

        if(column != null) {
            GPropertyDraw property = column.property;
            GGridPropertyTableHeader.renderTD(th, rerender, sortDir, caption, property != null ? property.captionElementClass : null, property != null ? property.appImage : null, true, property, null, grid.groupObject.grid);
        }

        th.setPropertyString("column", caption);
        th.setTitle(caption);
    }

    // in theory we can order all properties once, but so far there is no full list of properties
    private void fillPropertiesOrder(List<GPropertyDraw> properties, List<GPropertyDraw> propertiesList, Set<GPropertyDraw> propertiesSet) {
        for (GPropertyDraw property : properties) {
            if (propertiesSet.add(property)) {
                if (property.formula != null) {
                    fillPropertiesOrder(property.formulaOperands, propertiesList, propertiesSet);
                }
                propertiesList.add(property);
            }
        }
    }

    // we need key / value view since pivot
    private JsArray<JsArrayMixed> getData(NativeStringMap<Column> columnMap, Aggregator aggregator, List<String> aggrCaptions, JsArrayString systemCaptions, boolean full) {
        JsArray<JsArrayMixed> array = JavaScriptObject.createArray().cast();

        array.push(getCaptions(columnMap, aggregator, aggrCaptions, systemCaptions));

        // getting values
        for (GGroupObjectValue key : keys != null && !keys.isEmpty()  ? keys : Collections.singleton((GGroupObjectValue) null)) { // can be null if manual update
            JsArrayMixed rowValues = getValues(key);

            if (full) {
                // if there are no columns (there is no response yet, or they are all filtered, we steel need at least one row, because otherwise it breaks a lot of assertions
                // for example in pivotUI, attrValues -> showInDragDrop will not be filled -> to no COLUMN group column added to the dom -> when onRefresh will be called cols will be empty -> config will be overriden with no predefined cols
                for (String aggrCaption : !aggrCaptions.isEmpty() ? aggrCaptions : Collections.singleton((String) null)) { // putting columns to rows
                    JsArrayMixed aggrRowValues = clone(rowValues);
                    aggrRowValues.push(aggrCaption);
                    array.push(aggrRowValues);
                }
            } else {
                array.push(rowValues);
            }
        }
        return array;
    }

    private JsArrayMixed getValues(GGroupObjectValue key) {
        JsArrayMixed rowValues = JavaScriptObject.createArray().cast();
        for (int i = 0; i < properties.size(); i++) {
            List<GGroupObjectValue> propColumnKeys = columnKeys.get(i);
            NativeHashMap<GGroupObjectValue, PValue> propValues = values.get(i);
            GPropertyDraw property = properties.get(i);

            CellRenderer renderer = null;
            NativeHashMap<GGroupObjectValue, PValue> patternValues = null;
            GType renderType = property.getRenderType(RendererType.PIVOT);

            for (GGroupObjectValue columnKey : propColumnKeys) {
                if (checkShowIf(property, columnKey)) // property is hidden
                    continue;

                GGroupObjectValue fullKey = key != null ? GGroupObjectValue.getFullKey(key, columnKey) : GGroupObjectValue.EMPTY;

                pushValue(rowValues, propValues, fullKey, renderType, renderer, patternValues);
                pushOrders(rowValues, property.lastReaders, fullKey);
            }
        }
        return rowValues;
    }

    // until the group mode first changes the group is pending, and an order has no values yet; they go by the order's
    // type, since they are compared by < and >, which would take 10 before 9 as text
    private void pushOrders(JsArrayMixed values, ArrayList<GOrderReader> readers, GGroupObjectValue fullKey) {
        for (GOrderReader reader : readers) {
            PValue value = attributes.get(reader, fullKey);
            values.push(value != null ? convertToJSValue(reader.type, null, false, value) : null);
        }
    }

    // how the pivot sorts its values: the measures as the properties of the form go
    private WrapperObject getSorters() {
        WrapperObject sorters = JavaScriptObject.createObject().cast();
        sorters.putValue(COLUMN, sortAs(GwtClientUtils.toArray(aggrCaptions)));
        columnMap.foreachEntry((caption, column) -> {
            GPropertyDraw property = column.property;
            if (keys != null && !property.pivotOrderReaders.isEmpty()) {
                CellRenderer renderer = property.getCellRenderer(RendererType.PIVOT);
                NativeHashMap<GGroupObjectValue, PValue> propValues = values.get(properties.indexOf(property));
                WrapperObject orders = GwtClientUtils.newBareObject().cast(); // by the texts of the values, as formatValue gives them
                for (GGroupObjectValue key : keys) {
                    GGroupObjectValue fullKey = GGroupObjectValue.getFullKey(key, column.columnKey);
                    PValue value = propValues.get(fullKey);
                    JsArrayMixed valueOrders = JavaScriptObject.createArray().cast();
                    pushOrders(valueOrders, property.pivotOrderReaders, fullKey);
                    orders.putValue(value != null ? renderer.format(value, RendererType.PIVOT, null) : "null", valueOrders);
                }
                sorters.putValue(caption, sortByOrders(orders, property.pivotOrderDesc));
            }
        });
        return sorters;
    }

    private static native JavaScriptObject sortAs(JsArrayString values)/*-{
        return $wnd.$.pivotUtilities.sortAs(values);
    }-*/;

    // by the orders, the values equal by them as the pivot sorts them with no sorter
    private static native JavaScriptObject sortByOrders(JavaScriptObject orders, boolean desc)/*-{
        var naturalSort = $wnd.$.pivotUtilities.naturalSort;
        for (var text in orders) // the search of a filter gives the texts in lower case
            orders[text.toLowerCase()] = orders[text.toLowerCase()] || orders[text];
        return function (a, b, attr, callbacks) {
            var getOrders = function (value) { // a filter gives the texts, with no callbacks
                return orders[callbacks ? callbacks.formatValue(attr, value, true) : value];
            };
            var aOrders = getOrders(a), bOrders = getOrders(b);
            if (aOrders && bOrders) // the text typed into a filter has none
                for (var i = 0; i < aOrders.length; i++) {
                    var result = naturalSort(aOrders[i], bOrders[i]);
                    if (result !== 0)
                        return desc ? -result : result;
                }
            return naturalSort(a, b, attr, callbacks);
        };
    }-*/;

    private JsArrayMixed getCaptions(NativeStringMap<Column> columnMap, Aggregator aggregator, List<String> aggrCaptions, JsArrayString systemCaptions) {
        // we need correct formulas order
        List<GPropertyDraw> orderedProperties = new ArrayList<>();
        fillPropertiesOrder(properties, orderedProperties, new HashSet<>());
        Map<GPropertyDraw, Map<GGroupObjectValue, ColumnAggregator>> aggregators = new HashMap<>();
        Map<GPropertyDraw, List<String>> orderedColumns = new HashMap<>();

        // the pivot tells its attributes apart only by their names, the captions: a property whose caption another
        // property of the group's list has - two properties captioned alike, or a property placed on the form under an
        // alias, which keeps the caption of the one it is built from - gets its name on the form, without its
        // parameters, and a name that still clashes (columns of one property, a caption changed at runtime, the pivot's
        // own column attribute) a number. The clashes are of the captions of the form's design, among all the properties
        // of the list, shown or not - a property hidden is not even in the pivot -, so that showing or hiding one renames
        // no other
        Map<String, Integer> designCaptions = new HashMap<>();
        for (GPropertyDraw formProperty : form.getForm().propertyDraws)
            if (formProperty.groupObject == grid.groupObject && formProperty.isList)
                designCaptions.merge(formProperty.getNotEmptyCaption(), 1, Integer::sum);
        Set<String> names = new HashSet<>(Collections.singleton(COLUMN));

        for (GPropertyDraw property : orderedProperties) {
            ArrayList<String> propColumns = new ArrayList<>();
            orderedColumns.put(property, propColumns);

            int baseOrder = properties.indexOf(property);
            List<GGroupObjectValue> propColumnKeys = columnKeys.get(baseOrder);

            for (GGroupObjectValue columnKey : propColumnKeys) {
                if(checkShowIf(property, columnKey))
                    continue;

                String propCaption = property.getNotEmptyCaption(getCaption(property, columnKey));
                if (designCaptions.getOrDefault(property.getNotEmptyCaption(), 0) > 1) {
                    String formName = property.propertyFormName;
                    int params = formName.indexOf('(');
                    propCaption += " (" + (params >= 0 ? formName.substring(0, params) : formName) + ")";
                }
                String caption = propCaption;
                for (int i = 2; !names.add(caption); i++)
                    caption = propCaption + " (" + i + ")";

                columnMap.put(caption, new Column(property, columnKey));

                propColumns.add(caption);

                JsArrayString lastColumns = JavaScriptObject.createArray().cast();
                for (int j = 0, size = property.lastReaders.size(); j < size; j++) {
                    String lastCaption = caption + "$_" + j;
                    lastColumns.push(lastCaption);

                    propColumns.add(lastCaption);
                    systemCaptions.push(lastCaption);
                }

                ColumnAggregator columnAggregator = getGroupAggregator(property, lastColumns);

                if (property.formula != null) {
                    columnAggregator.setID(caption);
                    columnAggregator = getFormulaAggregator(property, columnKey, columnAggregator, aggregators);
                }

                columnAggregator.setID(caption);
                aggregators.computeIfAbsent(property, p -> new HashMap<>()).put(columnKey, columnAggregator);

                aggregator.setAggregator(caption, columnAggregator);

                if (property.getRenderType(RendererType.PIVOT) instanceof GIntegralType)
                    aggrCaptions.add(caption);
            }
        }

        // ordering in inital order (all other lists are actually sets)
        JsArrayMixed rowCaptions = JavaScriptObject.createArray().cast();
        for (int i = 0; i < properties.size(); i++)
            for (String column : orderedColumns.get(properties.get(i)))
                rowCaptions.push(column);
        rowCaptions.push(COLUMN); // putting columns to rows

        return rowCaptions;
    }

    private JavaScriptObject getPropertyCaptionsMap() {
        JavaScriptObject result = JavaScriptObject.createObject();

        for (int j = 0, propertiesSize = properties.size(); j < propertiesSize; j++) {
            GPropertyDraw property = properties.get(j);
            List<GGroupObjectValue> get = columnKeys.get(j);

            for (int i = 0, size = get.size(); i < size; i++) {
                GGroupObjectValue columnKey = get.get(i);
                jsPut(result, getColumnSID(property, i, columnKey), getCaption(property, columnKey));
            }
        }
        return result;
    }

    private native void jsPut(JavaScriptObject obj, String key, String value) /*-{
        obj[key] = value;
    }-*/;

    private void pushValue(JsArrayMixed rowValues, NativeHashMap<GGroupObjectValue, PValue> propValues, GGroupObjectValue fullKey, GType renderType, CellRenderer cellRenderer, NativeHashMap<GGroupObjectValue, PValue> patterns) {
        PValue value = propValues.get(fullKey);
        // in theory in renderColumn there is the reversed converting
        rowValues.push(value != null ? fromObject(cellRenderer != null ? cellRenderer.format(value, RendererType.PIVOT, PValue.getStringValue(patterns.get(fullKey))) : PValue.getPivotValue(renderType, value)) : null);
    }

    public static final String COLUMN = ClientMessages.Instance.get().pivotColumnAttribute();

    private Boolean firstUpdateView = false; // true - default changes applied, false - not yet
    public void setDefaultChangesApplied() {
        firstUpdateView = true;
    }

    @Override
    protected void updateView() {
        NativeStringMap<Column> prevColumnMap = columnMap;
        columnMap = new NativeStringMap<>();
        aggrCaptions = new ArrayList<>();
        Aggregator aggregator = Aggregator.create();
        JsArrayString systemColumns = JavaScriptObject.createArray().cast();
        JsArray<JsArrayMixed> data = getData(columnMap, aggregator, aggrCaptions, systemColumns, true); // convertToObjects()

        if(firstUpdateView != null) // we need to read data first, to know property captions
            initDefaultConfig(grid);
        else
            config = overrideCaptions(config, prevColumnMap, getColumnCaptions());

        config = overrideAggregators(config, getAggregators(aggregator), systemColumns);
        config = overrideCallbacks(config, getCallbacks());
        config = overrideRendererOptions(config, getRendererOptions(configFunction, getPropertyCaptionsMap()));

        if (!settings)
            GwtClientUtils.addClassName(getDrawElement(), "pivotTable-noSettings");
        else
            GwtClientUtils.removeClassName(getDrawElement(), "pivotTable-noSettings");

        render(getDrawElement(), getPageSizeWidget().getElement(), data, config, getSorters(), GwtClientUtils.getCurrentLanguage(), clusterize); // we need to updateRendererState after it is painted
    }

    public void initDefaultSettings(GPlatformGridController gridController) {
        GPivotOptions pivotOptions = gridController.getPivotOptions();
        settings = pivotOptions == null || pivotOptions.isShowSettings();
    }

    private void initDefaultConfig(GPlatformGridController gridController) {
        GPivotOptions pivotOptions = gridController.getPivotOptions();
        String rendererName = pivotOptions != null ? pivotOptions.getLocalizedType() : null;
        String aggregatorName = pivotOptions != null ? getAggregatorName(pivotOptions.getAggregation()) : null;
        configFunction = pivotOptions != null ? pivotOptions.getConfigFunction() : null;

        Map<GPropertyDraw, String> columnCaptionMap = new HashMap<>();
        columnMap.foreachEntry((key, value) -> columnCaptionMap.putIfAbsent(value.property, key));

        ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> pivotColumns = gridController.getPivotColumns();
        ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> pivotRows = gridController.getPivotRows();
        ArrayList<GPropertyDraw> pivotMeasures = gridController.getPivotMeasures();

        if(isDefaultPivot(pivotColumns) && isDefaultPivot(pivotRows) && pivotMeasures.isEmpty() && selectedProperty != null) {
            pivotRows.add(new ArrayList<>(Collections.singletonList(selectedProperty)));
        }

        Object[] columns = getPivotCaptions(columnCaptionMap, pivotColumns);
        Integer[] splitCols = getPivotSplits(pivotColumns);

        Object[] rows = getPivotCaptions(columnCaptionMap, pivotRows);
        Integer[] splitRows = getPivotSplits(pivotRows);

        JsArrayString measures = JavaScriptObject.createArray().cast();
        for(GPropertyDraw property : pivotMeasures) {
            String columnCaption = property.getCaption(columnCaptionMap);
            if(columnCaption != null) {
                measures.push(columnCaption);
            }
        }
        if(measures.length() == 0 && MainFrame.pivotOnlySelectedColumn) {
            for(GPropertyDraw property : properties) {
                if (property.getRenderType(RendererType.PIVOT) instanceof GIntegralType && (isPropertyCount(property) || property.equals(selectedProperty))) {
                    measures.push(columnCaptionMap.get(property));
                }
            }
        }
        WrapperObject inclusions = JavaScriptObject.createObject().cast();
        if(measures.length() > 0) {
            inclusions.putValue(COLUMN, measures);
        }

        JsArrayMixed sortCols = JsArrayString.createArray().cast();
        // sorted as the group is: by the user orders the form has for it, reported by the server by now (the data is
        // read), each by its own column, but for a column the pivot does not have (a hidden one, say); a sort direction
        // is ascending, as an order is
        NativeHashMap<Column, String> orderCaptionMap = getColumnCaptions();
        form.getUserOrdersController(gridController.groupObject).forEachOrder((column, ascending) -> {
            String caption = orderCaptionMap.get(column);
            if (caption != null)
                sortCols.push(createSortCol(contains(measures, caption) ? toJsArrayString(caption) : caption, ascending));
        });

        config = getDefaultConfig(columns, splitCols, rows, splitRows, inclusions, sortCols, rendererName, aggregatorName, settings);
    }

    private NativeHashMap<Column, String> getColumnCaptions() {
        NativeHashMap<Column, String> captions = new NativeHashMap<>();
        columnMap.foreachEntry((caption, column) -> captions.put(column, caption));
        return captions;
    }

    // the count the server adds to every list group, COUNT(<group>)
    private static boolean isPropertyCount(GPropertyDraw property) {
        return property.sID.startsWith("PROPERTY(COUNT(");
    }

    private boolean isDefaultPivot(ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> pivotList) {
        for (ArrayList<GPropertyDrawOrPivotColumn> pivot : pivotList) {
            for (GPropertyDrawOrPivotColumn entry : pivot) {
                if (entry instanceof GPropertyDraw)
                    return false;
            }
        }
        return true;
    }

    private Object[] getPivotCaptions(Map<GPropertyDraw, String> columnCaptionMap, ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> propertiesList) {
        ArrayList<String> captions = new ArrayList<>();
        for (ArrayList<GPropertyDrawOrPivotColumn> propertyList : propertiesList) {
            for (GPropertyDrawOrPivotColumn property : propertyList) {
                String columnCaption = property.getCaption(columnCaptionMap);
                if(columnCaption != null)
                    captions.add(columnCaption);
            }
        }
        return captions.toArray();
    }

    private Integer[] getPivotSplits(ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> propertiesList) {
        ArrayList<Integer> sizes = new ArrayList<>();
        for (ArrayList<GPropertyDrawOrPivotColumn> propertyList : propertiesList)
            if (!propertyList.isEmpty())
                sizes.add(propertyList.size());

        Integer[] splits = new Integer[propertiesList.size()];
        int count = -1;
        for(int i = 0; i < sizes.size(); i++) {
            count += sizes.get(i);
            splits[i] = count;
        }

        return splits;
    }


    @Override
    public void runGroupReport() {
        Element plot = getPlotlyChartElement();
        if (plot != null) {
            exportToImage(plot);
        } else {
            exportToExcel(getRootDiv(clusterizedRowsDiv, getDrawElement()));
        }
    }
    
    public native void exportToImage(Element element) /*-{
        $wnd.Plotly.downloadImage(element, this.@GPivot::getToImageButtonOptions(*)());
    }-*/;
    
    public native JavaScriptObject getToImageButtonOptions() /*-{
        return {format: 'jpeg', filename: 'lsfPlot'};
    }-*/;

    public native Element getRootDiv(Element clusterizedRowsDiv, Element drawElement)
        /*-{
            if(clusterizedRowsDiv != null) {
                return clusterizedRowsDiv;
            } else {
                return drawElement.getElementsByClassName("subtotalouterdiv")[0];
            }
        }-*/;

    public native void exportToExcel(Element rootDiv)
        /*-{
            var instance = this;
            instance.@GPivot::updateTableToExcelAttributes(*)(rootDiv);

            var workbook = $wnd.TableToExcel.tableToBook(rootDiv, {
                sheet: {
                    name: "lsfReport"
                }
            });

            //set column width
            var worksheet = workbook.getWorksheet(1);

            //pin header
            var totalRowLevels = instance.@GPivot::getTotalRowLevels(*)()
            if(totalRowLevels > 0) {
                worksheet.views = [{state: 'frozen', ySplit: totalRowLevels}];
                worksheet.pageSetup.printTitlesRow = '1:' + totalRowLevels;
            }

            worksheet.properties.outlineProperties = {summaryBelow: false};

            $wnd.TableToExcel.save(workbook, "lsfReport.xlsx");
        }-*/;

    private NativeStringMap<Column> columnMap;
    private List<String> aggrCaptions;
    private WrapperObject config;
    private String configFunction;
    private boolean settings = true;

    public boolean isSettings() {
        return settings;
    }

    public void switchSettings() {
        settings = !settings;
        config = overrideShowUI(config, settings);

        rerender();

        updateView(false, null);
    }

    private void fillGroupColumns(JsArrayString cols, List<GPropertyDraw> properties, List<GGroupObjectValue> columnKeys, List<GPropertyGroupType> types, List<String> aggrColumns) {
        for (int i = 0, size = cols.length(); i < size; i++) {
            String name = cols.get(i);
            if (name.equals(COLUMN))
                continue;

            Column col = columnMap.get(name);
            properties.add(col.property);
            columnKeys.add(col.columnKey);
            types.add(GPropertyGroupType.GROUP);

            if (aggrColumns.remove(name)) { // if there was aggr column in filters -> remove it from aggr columns
                applyFilter(COLUMN, aggrColumns, this.aggrCaptions);
            }
        }
    }

    private void applyFilter(String name, List<String> include, List<String> allValues) {
        JsArrayString inclusions = JavaScriptObject.createArray().cast();
        JsArrayString exclusions = JavaScriptObject.createArray().cast();
        for (String aggrCaption : allValues)
            (include.contains(aggrCaption) ? inclusions : exclusions).push(aggrCaption);
        config = overrideFilter(config, name, inclusions, exclusions);
        rerender();
    }

    boolean clusterize;
    @Override
    protected void showAllPressed() {
        clusterize = MainFrame.useClusterizeInPivot;
    }

    private native WrapperObject overrideFilter(WrapperObject config, String column, JsArrayString columnInclusions, JsArrayString columnExclusions)/*-{
        var newInclusions = {};
        newInclusions[column] = columnInclusions;
        var newExclusions = {};
        newExclusions[column] = columnExclusions;
        return Object.assign({}, config, {
            inclusions: Object.assign({}, config.inclusions, newInclusions),
            exclusions: Object.assign({}, config.exclusions, newExclusions)
        });
    }-*/;

    // the layout keeps the columns by their captions: a column whose caption has changed keeps its place in it - the first
    // drawing may well come before the data, under the captions of the design. The filters and the sortings have the captions
    // of the measures among their values, so any value there that is the same as a changed caption changes with it
    private native WrapperObject overrideCaptions(WrapperObject config, NativeStringMap<Column> prevColumnMap, NativeHashMap<Column, String> captions)/*-{
        function rename(value) {
            return Array.isArray(value) ? value.map(rename) : @GPivot::getNewCaption(*)(value, prevColumnMap, captions);
        }
        return Object.assign({}, config, {
            rows: rename(config.rows),
            cols: rename(config.cols),
            inclusions: Object.fromEntries(rename(Object.entries(config.inclusions))),
            exclusions: Object.fromEntries(rename(Object.entries(config.exclusions))),
            sortCols: config.sortCols.map(function (sortCol) {
                return Object.assign({}, sortCol, {value: rename(sortCol.value)});
            })
        });
    }-*/;

    private static String getNewCaption(String caption, NativeStringMap<Column> prevColumnMap, NativeHashMap<Column, String> captions) {
        Column column = prevColumnMap.get(caption);
        return column != null ? GwtSharedUtils.nvl(captions.get(column), caption) : caption; // null for a column not shown now
    }

    private native WrapperObject overrideDataClass(WrapperObject config, boolean subTotal)/*-{
        return Object.assign({}, config, {
            dataClass: (subTotal ? $wnd.$.pivotUtilities.SubtotalPivotData : $wnd.$.pivotUtilities.PivotData)
        });
    }-*/;

    private native WrapperObject overrideShowUI(WrapperObject config, boolean showUI)/*-{
        return Object.assign({}, config, {
            showUI: showUI
        });
    }-*/;

    private native WrapperObject overrideAggregators(WrapperObject config, JavaScriptObject aggregators, JsArrayString systemColumns)/*-{
        return Object.assign({}, config, {
            aggregators: aggregators,
            hiddenFromDragDrop: systemColumns
        });
    }-*/;

    private native WrapperObject overrideCallbacks(WrapperObject config, JavaScriptObject callbacks)/*-{
        return Object.assign({}, config, {
            callbacks: callbacks
        });
    }-*/;

    private native WrapperObject overrideRendererOptions(WrapperObject config, JavaScriptObject rendererOptions)/*-{
        return Object.assign({}, config, {
            rendererOptions: rendererOptions
        });
    }-*/;

    private native WrapperObject overrideHideColAxisHeadersColumn(WrapperObject config, boolean hide)/*-{
        return Object.assign({}, config, {
            hideColAxisHeadersColumn: hide
        });
    }-*/;

    private native WrapperObject reduceRows(WrapperObject config, JsArrayString rows, int length)/*-{
        rows = rows.slice(0, length);
        return Object.assign({}, config, {
                rows: rows
            });
    }-*/;

    private native WrapperObject overrideSortCols(WrapperObject config, JsArrayMixed sortCols)/*-{
        return Object.assign({}, config, {
            sortCols: sortCols
        });
    }-*/;

    private static native void remove(JsArrayMixed sortCols, SortCol sortCol) /*-{
        sortCols.splice(sortCols.indexOf(sortCol), 1);
    }-*/;

    private List<String> createAggrColumns(WrapperObject inclusions, WrapperObject exclusions) {
        List<String> result = new ArrayList<>();
        JsArrayString columnValues = inclusions.getArrayString(COLUMN);
        if (columnValues != null) {
            for (int i = 0, size = columnValues.length(); i < size; i++)
                result.add(columnValues.get(i));
        } else { // no filter - means all columns
            // when there are no inclusions, pivot library returns no inclusions, but some exclusions
            JsArrayString exclColumnValuesArray = exclusions.getArrayString(COLUMN);
            List<String> exclColumnValues = exclColumnValuesArray != null ? GwtClientUtils.fromArray(exclColumnValuesArray) : null;

            List<String> allColumns = aggrCaptions;
            for (int i = 0, size = allColumns.size(); i < size; i++) {
                String columnValue = allColumns.get(i);
                if(exclColumnValues == null || !exclColumnValues.contains(columnValue))
                    result.add(columnValue);
            }
        }
        return result;
    }

//    private boolean isTable = true;

    private void onRefresh(WrapperObject config, JsArrayString rows, JsArrayString cols, WrapperObject inclusions, WrapperObject exclusions, String aggregatorName, String rendererName) {
        updateSortCols(this.config, config);
        this.config = config;

        List<GPropertyDraw> properties = new ArrayList<>();
        List<GGroupObjectValue> columnKeys = new ArrayList<>();
        List<GPropertyGroupType> types = new ArrayList<>();

        List<String> aggrColumns = createAggrColumns(inclusions, exclusions);

        fillGroupColumns(rows, properties, columnKeys, types, aggrColumns);
        fillGroupColumns(cols, properties, columnKeys, types, aggrColumns);

        int aggrProps = properties.size();

        for (String aggrColumnCaption : aggrColumns) {
            Column aggrColumn = columnMap.get(aggrColumnCaption);
            properties.add(aggrColumn.property);
            columnKeys.add(aggrColumn.columnKey);
        }

        // don't reset firstUpdateView if no property is visible, when properties have only the group's own count; a
        // single measure, with no rows or columns, is one, and its totals are asked for (#1980)
        boolean visible = false;
        for (GPropertyDraw property : properties)
            if (!isPropertyCount(property)) {
                visible = true;
                break;
            }
        if(visible && (firstUpdateView == null || !firstUpdateView)) { // we don't need to update server groups, since they should be already set
            updateRendererState(true); // will wait until server will answer us if we need to change something
            grid.changeGroups(properties, columnKeys, aggrProps, firstUpdateView != null, getGroupType(aggregatorName.toUpperCase())); // we need to do "changeListViewType" if it's firstUpdateView
            firstUpdateView = null;
        }
    }

    private void afterRefresh() {
        // we don't want to do force-layout, so we'll just emulate UpdateDOMCommand behaviour
        Scheduler.get().scheduleFinally(() -> {
            // is rerendered (so there are new tableDataScroller and header), so we need force Update (and do it after pivot method)
            checkPadding(true);
            restoreScrollLeft();
            setSticky();
        });
    }

    private Element rendererElement; // we need to save renderer element, since it is asynchronously replaced, and we might update old element (that is just about to disappear)

    private void setRendererElement(Element element) {
        rendererElement = element;
    }

    public Element getRendererElement() {
        return rendererElement;
    }

    @Override
    protected Element getRendererAreaElement() {
        return getPivotRendererAreaElement();
    }
    private Element getTableDataScroller() {
        return getElement(rendererElement, ".scrolldiv");
    }
    private Element getTableDataBody() {
        return getElement(rendererElement, ".bodytable");
    }
    private Element getHeaderTableElement() {
        return getElement(rendererElement, ".headertable.pvtTable");
    }
    private Element getHeaderTableScroller() {
        return getElement(rendererElement, ".headerdiv");
    }
    private Element getBodyTableScroller() {
        return getElement(rendererElement, ".bodydiv");
    }
    private Element getPivotRendererAreaElement() {
        return getElement(rendererElement, ".pvtRendererArea");
    }
    private Element getPivotRendererElement() {
        return getElement(rendererElement, ".pvtRendererScrollDiv");
    }
    private Element getPlotlyChartElement() {
        return getElement(rendererElement, "div.js-plotly-plot");
    }

    private native NodeList<Element> getElements(com.google.gwt.dom.client.Element element, String selector) /*-{
        return element.querySelectorAll(selector);
    }-*/;

    private native Element getElement(com.google.gwt.dom.client.Element element, String selector) /*-{
        return $wnd.$(element).find(selector).get(0);
    }-*/;

    private String localizeRendererName(JavaScriptObject jsName) {
        String name = jsName.toString();
        return PivotRendererType.valueOf(name).localize();
    }

    private native WrapperObject getDefaultConfig(Object[] columns, Integer[] splitCols, Object[] rows, Integer[] splitRows, JavaScriptObject inclusions, JsArrayMixed sortCols, String rendererName, String aggregatorName, boolean showUI)/*-{
        var instance = this;
        var localizeRendererNames = function(renderers) {
            var localizedRenderers = {};
            for (var key in renderers) {
                if (renderers.hasOwnProperty(key)) {
                    localizedRenderers[instance.@GPivot::localizeRendererName(*)(key)] = renderers[key];
                }
            }
            return localizedRenderers;
        }
        var renderers = $wnd.$.extend(
            localizeRendererNames($wnd.$.pivotUtilities.subtotal_renderers),
            localizeRendererNames($wnd.$.pivotUtilities.plotly_renderers)
//            $wnd.$.pivotUtilities.c3_renderers,
//            $wnd.$.pivotUtilities.renderers,
//            localizeRendererNames($wnd.$.pivotUtilities.d3_renderers)
        );

        return {
            dataClass: $wnd.$.pivotUtilities.SubtotalPivotData,
            cols: columns, // inital columns since overwrite is false
            splitCols: splitCols,
            rows: rows, // inital rows since overwrite is false
            splitRows: splitRows,
            renderers: renderers,
            rendererName: rendererName,
            aggregatorName: aggregatorName,
            inclusions: inclusions,
            sortCols: sortCols,
            showUI:showUI,
            columnAttributeName:@lsfusion.gwt.client.form.object.table.grid.view.GPivot::COLUMN,
            toImageButtonOptions: instance.@GPivot::getToImageButtonOptions(*)(),
            onRefresh: function (config) {
                instance.@GPivot::onRefresh(*)(config, config.rows, config.cols, config.inclusions, config.exclusions, config.aggregatorName, config.rendererName);
            },
            afterRefresh: function () {
                instance.@GPivot::afterRefresh(*)();
            },
            attach: function () { // we need to add element to dom before rendering to know offsetWidth and offsetHeight for plotly
                // plus that way we avoid blinking on rerendering the whole pivotUI
                var element = instance.@GPivot::getDrawElement()();
                var pivotUIElement = instance.@GPivot::getRendererElement()();
                var existingPivotUIElement = null;
                if(element.hasChildNodes())
                    existingPivotUIElement = element.childNodes[0];
                if(pivotUIElement !== existingPivotUIElement) {
                    if(existingPivotUIElement != null)
                        element.removeChild(existingPivotUIElement);
                    element.appendChild(pivotUIElement);
                }

                var pivotElement = instance.@GPivot::getPivotRendererElement()();
                return { width : pivotElement.offsetWidth, height : pivotElement.offsetHeight };
            },
            getDisplayColor: function (rgb) {
                return @lsfusion.gwt.client.base.view.ColorUtils::getThemedColor(III)(rgb[0], rgb[1], rgb[2]);
            }
        }
    }-*/;

    protected native void render(com.google.gwt.dom.client.Element element, com.google.gwt.dom.client.Element pageSizeElement, JavaScriptObject array,
                                 JavaScriptObject config, JavaScriptObject sorters, String language, boolean clusterize)/*-{
//        var d = element;
        var d = $doc.createElement('div'); // we need some div to append it later to avoid blinking
        d.className = 'pvtUiWrapperDiv';

        config.sorters = sorters;

        // because we create new element, aggregators every time
        $wnd.$(d).pivotUI(array, config, true, language, clusterize);

        // moving pagesize controller inside
        $wnd.$(d).find(".pvtRendererFooter").append(pageSizeElement);

        this.@GPivot::setRendererElement(*)(d);

        // it's tricky in pivotUI, first refresh is with timeout 10ms, and that's why there is a blink, when pivotUI is painted with empty Renderer
        // to fix this will add it to the visible DOM in special attach method (which is called just before rendering pivot)
        // also that way we can calculate actual size which is needed for plotly
    }-*/;

    @Override
    public void colorThemeChanged() {
        refreshArrowImages(getElement());
        changePlotColorTheme(getElement());
        updateTableCellsBackground();
    }

    private native void refreshArrowImages(JavaScriptObject pivotElement) /*-{
        var instance = this
        var rootDiv = $wnd.$(pivotElement).find(".subtotalouterdiv").get(0);

        changeImages = function (className, expanded) {
            var imgs = rootDiv.getElementsByClassName(className)
            Array.prototype.forEach.call(imgs, function(img) {
                instance.@GPivot::rerenderArrow(*)(img, expanded)
            });
        }

        changeDots = function (className, branch) {
            var imgs = rootDiv.getElementsByClassName(className)
            Array.prototype.forEach.call(imgs, function(img) {
                instance.@GPivot::rerenderDots(*)(img, branch)
            });
        }

        if (rootDiv !== undefined) {
            changeImages("leaf-image", null)
            changeImages("expanded-image", true)
            changeImages("collapsed-image", false)
            changeDots("branch-image", true)
            changeDots("passby-image", false)
        }
    }-*/;

    private native void changePlotColorTheme(JavaScriptObject pivotElement) /*-{
        $wnd.$.pivotUtilities.colorThemeChanged(this.@GPivot::getPlotlyChartElement(*)());
    }-*/;

    private void updateTableCellsBackground() {
        Element tableHeader = getHeaderTableScroller();
        if (tableHeader != null) {
            NodeList<Element> tds = getElements(tableHeader, ".pvtAxisLabel, .pvtColLabel, .pvtRowLabel, .pvtColLabelFiller, .pvtEmptyHeader");
            for (int i = 0; i < tds.getLength(); i++) {
                setTableToExcelColorAttributes(tds.getItem(i), null);
            }
        }

        Element tableDataScroller = getTableDataScroller();
        if (tableDataScroller != null) {
            NodeList<Element> tds = getElements(tableDataScroller, "td, th");
            for (int i = 0; i < tds.getLength(); i++) {
                Element td = tds.getItem(i);
                String heatColorString = td.getAttribute(CELL_HEAT_COLOR_ATTRIBUTE_KEY);
                if (!GwtSharedUtils.isRedundantString(heatColorString)) {
                    String[] splitColorString = heatColorString.split(",");
                    assert splitColorString.length == 3;
                    try {
                        td.getStyle().setBackgroundColor(getThemedColor(
                                decode(splitColorString[0]),
                                decode(splitColorString[1]),
                                decode(splitColorString[2])));
                    } catch (NumberFormatException ignored) {
                    }
                } else {
                    String rowLevelString = nullEmpty(td.getAttribute(CELL_ROW_LEVEL_ATTRIBUTE_KEY));
                    int rowLevel = rowLevelString != null ? decode(rowLevelString) : -1;
                    String columnLevelString = nullEmpty(td.getAttribute(CELL_COLUMN_LEVEL_ATTRIBUTE_KEY));
                    int columnLevel = columnLevelString != null ? decode(columnLevelString) : -1;
                    setValueCellBackground(td, rowLevel, columnLevel, true);
                }
            }
        }
    }

    private static class Record extends JavaScriptObject {

        protected Record() {
        }

        public final native Object get(String column) /*-{
            return this[column];
        }-*/;
    }

    private static class GroupColumnState extends JavaScriptObject {

        protected GroupColumnState() {
        }

        private static native int compare(JavaScriptObject firstArray, JavaScriptObject secondArray) /*-{
            for (var i = 0; i < firstArray.length; i++) {
                var first = firstArray[i], second = secondArray[i];
                if (first != null && (second == null || first > second)) // null is less than any value, as in the server's orders
                    return 1;
                if (second != null && (first == null || first < second))
                    return -1;
            }
            return 0;
        }-*/;

        private native boolean checkLastValue(JsArrayString lastColumns, Record record, boolean desc) /*-{
            if (lastColumns.length === 0)
                return true;
            var lastValues = new Array(lastColumns.length);
            for (var i = 0; i < lastColumns.length; i++)
                lastValues[i] = record[lastColumns[i]];
            var compare = this.lastValues === undefined ? -2 : @GroupColumnState::compare(*)(lastValues, this.lastValues);

            if (compare === -2 || (!desc && compare > 0) || (desc && compare < 0)) {
                this.lastValues = lastValues;
                this.value = null;
            } else {
                if (compare !== 0)
                    return false;
            }
            return true;
        }-*/;

        private native void update(Object addValue, Object aggrFunc) /*-{
            this.value = aggrFunc(this.value, addValue, true);
        }-*/;

        private native Object getValue() /*-{
            return this.value;
        }-*/;
    }

    private static class State extends JavaScriptObject {

        protected State() {
        }


        public native final ColumnState getColumnState(String column)/*-{
            var columnState = this[column];
            if (columnState === undefined) {
                columnState = {};
                this[column] = columnState;
            }
            return columnState;
        }-*/;
    }

    private static class ColumnState extends State {

        protected ColumnState() {
        }

        public native final GroupColumnState getGroupState(String column)/*-{
            var groupState = this[column];
            if (groupState === undefined) {
                groupState = {};
                this[column] = groupState;
            }
            return groupState;
        }-*/;
    }

    private static class Aggregator extends JavaScriptObject {

        protected Aggregator() {
        }

        public native static Aggregator create() /*-{
            return { columns : [] };
        }-*/;

        public native final void setAggregator(String column, ColumnAggregator aggregator)/*-{
            this[column] = aggregator;
            this.columns.push(column);
        }-*/;

        public native final ColumnAggregator getAggregator(String column)/*-{
            return this[column];
        }-*/;

        public native final JsArrayString getColumns()/*-{
            return this.columns;
        }-*/;

        public native final Object aggr(Object totalAggr, Object oldValue, Object newValue)/*-{
            return totalAggr(oldValue, newValue, false);
        }-*/;

        private void push(State state, Record record, Object defaultAggrFunc) {
            String pushColumn = (String) record.get(COLUMN);
            if(pushColumn != null) // it can be null when there are no columns (see getData method)
                getAggregator(pushColumn).push(state.getColumnState(pushColumn), record, defaultAggrFunc);
        }

        private Object value(State state, Object totalAggr) {
            JsArrayString columns = getColumns();
            Object result = null;

            for (int i = 0, size = columns.length(); i < size; i++) {
                String column = columns.get(i);

                result = aggr(totalAggr, result, getAggregator(column).value(state.getColumnState(column)));
            }
            return result;
        }
    }

    private static class SortCol extends JavaScriptObject {

        protected SortCol() {
        }

        public final native void init(Object value, boolean direction) /*-{
            this['value'] = value;
            this['direction'] = direction;
        }-*/;

        public final native Object getValue() /*-{
            return this['value'];
        }-*/;

        public final native Boolean getDirection() /*-{
            return this['direction'];
        }-*/;

        public final native void changeDirection() /*-{
                this['direction'] = !this['direction'];
        }-*/;
    }

    private SortCol createSortCol(Object value, boolean direction) {
        SortCol sortCol = JavaScriptObject.createObject().cast();
        sortCol.init(value, direction);
        return sortCol;
    }

    private final static String[] aggregatorNames = new String[]{"SUM", "MAX", "MIN"};

    public JavaScriptObject getAggregators(Aggregator aggregator) {
        WrapperObject aggregators = JavaScriptObject.createObject().cast();
        for (String aggregatorName : aggregatorNames)
            aggregators.putValue(getAggregatorName(aggregatorName), getAggregator(aggregatorName, aggregator));
        return aggregators;
    }

    private String getAggregatorName(GPropertyGroupType aggregation) {
        String aggregatorName = null;
        if (aggregation != null) {
            switch (aggregation) {
                case SUM: aggregatorName = "SUM"; break;
                case MAX: aggregatorName = "MAX"; break;
                case MIN: aggregatorName = "MIN"; break;
            }
        }
        return aggregatorName != null ? getAggregatorName(aggregatorName) : null;
    }

    private String getAggregatorName(String aggregatorName) {
        ClientMessages messages = ClientMessages.Instance.get();
        switch (aggregatorName) {
            case "SUM": return messages.pivotAggregatorSum();
            case "MAX": return messages.pivotAggregatorMax();
            case "MIN": return messages.pivotAggregatorMin();
        }
        return "";
    }

    private GPropertyGroupType getGroupType(String aggregatorName) {
        ClientMessages messages = ClientMessages.Instance.get();
        if (aggregatorName.equals(messages.pivotAggregatorSum())) {
            return GPropertyGroupType.SUM;
        } else if (aggregatorName.equals(messages.pivotAggregatorMax())) {
            return GPropertyGroupType.MAX;
        } else if (aggregatorName.equals(messages.pivotAggregatorMin())) {
            return GPropertyGroupType.MIN;
        }
        return GPropertyGroupType.SUM;
    }

    public JavaScriptObject getAggregator(String aggrFuncName, Aggregator aggregator) {
        return getAggregator(aggregator, getValueAggregator(aggrFuncName));
    }

    public native JavaScriptObject getAggregator(Aggregator aggregator, Object aggrFunc) /*-{
        return function () {
            return function () {
                return {
                    aggregator: aggregator,
                    state: {},
                    push: function (record) {
                        aggregator.@Aggregator::push(*)(this.state, record, aggrFunc);
                    },
                    value: function () {
                        return aggregator.@Aggregator::value(*)(this.state, aggrFunc);
                    },
                    numInputs: 0
                }
            }
        }
    }-*/;

    private String getColumnName(String attr, JsArrayMixed columnKeys) {
        JsArrayString cols = config.getArrayString(attr);
        for (int i = 0; i < columnKeys.length(); ++i) {
            if (cols.get(i).equals(COLUMN))
                return columnKeys.getString(i);
        }
        return null;
    }

    private String getColumnName(JsArrayMixed rowKeys, JsArrayMixed columnKeys) {
        String column = getColumnName("cols", columnKeys);
        if(column != null)
            return column;

        return getColumnName("rows", rowKeys);
    }

    public void renderValueCell(Element jsElement, JavaScriptObject value, JsArrayMixed rowKeys, JsArrayMixed columnKeys) {
        assert GwtClientUtils.isTDorTH(jsElement);
        GPropertyTableBuilder.renderTD(jsElement);

        String column = getColumnName(rowKeys, columnKeys);
        if(column != null)
            renderColumn(jsElement, value, column);
        else {
            try {
                value = fromString(NumberFormat.getDecimalFormat().format(Double.valueOf(value.toString())));
            } catch (Exception ignored) {
            }
            // value is aggregator result
            renderValue(jsElement, value);
        }

        setValueCellBackground(jsElement, getRowLevel(rowKeys.length()), columnKeys.length(), false);
    }

    public JsArray formatArray(JsArray columnNames, JsArray array) {
        JsArray stringArray = JsArray.createArray().cast();
        for(int i = 0; i < array.length(); ++i) {
            stringArray.push(fromObject(formatValue(columnNames.get(i).toString(), array.get(i), false)));
        }
        return stringArray;
    }

    public String formatValue(String columnName, JavaScriptObject value, boolean nullString) {
        Column column;
        if (GwtClientUtils.isUndefinedOrNull(value)) { // 0 is a value
            return nullString ? "null" : null;
        } else if (columnName.equals(COLUMN) || (column = columnMap.get(columnName)) == null) { // a PIVOT LAST order has a system column of its own, with no property
            return value.toString();
        } else {
            GPropertyDraw property = column.property;
            return property.getCellRenderer(RendererType.PIVOT).format(getPValue(property, value), RendererType.PIVOT, null);
        }
    }

    public JavaScriptObject formatNumeric(String columnName, JavaScriptObject value) {
        if (value == null) {
            return null;
        } else if (columnName.equals(COLUMN)) {
            return getNaN();
        } else {
            GPropertyDraw property = columnMap.get(columnName).property;
            GType cellType = property.getCellType();
            return cellType instanceof GIntegralType ? fromObject(((GIntegralType) cellType).getDoubleValue(getPValue(property, value))) : getNaN();
        }
    }

    public JavaScriptObject formatDate(String columnName, JavaScriptObject value) {
        if (value == null || columnName.equals(COLUMN))
            return null;

        GPropertyDraw property = columnMap.get(columnName).property;
        GType cellType = property.getCellType();
        return cellType instanceof GADateType ? fromObject(((GADateType) cellType).toJsDate(getPValue(property, value))) : null;
    }

    private native JavaScriptObject getNaN() /*-{
        return NaN;
    }-*/;

    public void setValueCellBackground(Element td, int rowLevel, int columnLevel, boolean refresh) {
        int totalRowLevels = getTotalRowLevels();
        int totalColLevels = config.getArrayString("cols").length();
        String cellBackground = null;

        if (totalRowLevels == 0 && (rowLevel == 0 || columnLevel == 0)) {
            cellBackground = getComponentBackground();
        } else {
            int depth = 0;
            if (rowLevel >= 0 && rowLevel < totalRowLevels) {
                depth += totalRowLevels - rowLevel;
            }
            if (columnLevel >= 0 && columnLevel < totalColLevels) {
                depth += totalColLevels - columnLevel;
            }

            if (depth > 0) {
                int[] baseRGB = StyleDefaults.getComponentBackgroundRGB();
                int[] darkenStepRGB = StyleDefaults.getPivotGroupLevelDarkenStepRGB();
                cellBackground = toColorString(
                        Math.min(Math.max(baseRGB[0] + darkenStepRGB[0] * depth, 0), 255),
                        Math.min(Math.max(baseRGB[1] + darkenStepRGB[1] * depth, 1), 255),
                        Math.min(Math.max(baseRGB[2] + darkenStepRGB[2] * depth, 2), 255)
                );
            }
        }

        if (cellBackground != null) {
            td.getStyle().setBackgroundColor(cellBackground);
        }

        if (!refresh) {
            if (rowLevel >= 0) {
                td.setAttribute(CELL_ROW_LEVEL_ATTRIBUTE_KEY, String.valueOf(rowLevel));
            }
            if (columnLevel >= 0) {
                td.setAttribute(CELL_COLUMN_LEVEL_ATTRIBUTE_KEY, String.valueOf(columnLevel));
            }
        }
        setTableToExcelColorAttributes(td, rgbToArgb(cellBackground != null ? cellBackground : getComponentBackground()));
    }

    public void renderRowAttrCell(Element th, JavaScriptObject value, JsArrayMixed rowKeyValues, String attrName, Boolean isExpanded, Boolean isArrow, JsArrayBoolean isLastChildList) {
        assert GwtClientUtils.isTDorTH(th);
        GPropertyTableBuilder.renderTD(th);
        if (isArrow) {
            if (rowKeyValues.length() > 0) {
                int level = getRowLevel(rowKeyValues.length() - 1);
                renderArrow(th, getTreeColumnValue(level, isExpanded, true, false, isLastChildList));
            }
        } else {
            renderAttrCell(th, value, attrName);
        }

        setValueCellBackground(th, getRowLevel(rowKeyValues.length()), -1, false);
    }

    private GTreeColumnValue getTreeColumnValue(int level, Boolean isExpanded, boolean openDotBottom, boolean closedDotBottom, JsArrayBoolean isLastChildList) {
        boolean[] lastInLevelMap;
        if(isLastChildList != null && isLastChildList.length() > 0) {
            lastInLevelMap = new boolean[isLastChildList.length() - 1];
            for (int i = 1; i < isLastChildList.length(); i++) {
                lastInLevelMap[i - 1] = isLastChildList.get(i);
            }
        } else
            lastInLevelMap = new boolean[0];
        return new GTreeColumnValue(level, lastInLevelMap, GTreeColumnValueType.get(isExpanded), openDotBottom, closedDotBottom);
    }

    public void renderAttrCell(Element th, JavaScriptObject value, String columnName) {
        if (columnName != null && !columnName.equals(COLUMN)) {
            renderColumn(th, value, columnName);
        } else {
            // value is either empty (i.e total is rendered) or name of the column
            renderValue(th, value);
        }
    }

    private PValue getPValue(GPropertyDraw property, JavaScriptObject value) {
        return PValue.getPivotPValue(property.getRenderType(RendererType.PIVOT), JSValueConverter.<Object>toObject(value));
    }

    private void renderColumn(Element th, JavaScriptObject value, String columnName) {
        GPropertyDraw property = columnMap.get(columnName).property;

        PValue pValue = getPValue(property, value); // in theory in pushValue there is the reversed converting

        GPivot.setTableToExcelPropertyAttributes(th, pValue, property);

        UpdateContext updateContext = new UpdateContext() {
            @Override
            public boolean globalCaptionIsDrawn() {
                return true;
            }

            @Override
            public PValue getValue() {
                return pValue;
            }

            @Override
            public boolean isSelectedRow() {
                return false;
            }

            @Override
            public boolean isSelectedLink() {
                return true;
            }

            @Override
            public String getPattern() {
                return property.getPattern();
            }

            @Override
            public GFormController getForm() {
                return form;
            }

            @Override
            public Widget getPopupOwnerWidget() {
                return GPivot.this.getPopupOwnerWidget();
            }

            @Override
            public RendererType getRendererType() {
                return RendererType.PIVOT;
            }
        };
        GPropertyTableBuilder.renderAndUpdate(property, th, this, updateContext);
    }

    @Override
    public GFormController getForm() {
        return form;
    }

    @Override
    public boolean globalCaptionIsDrawn() {
        return true;
    }

    @Override
    public GFont getFont() {
        return font;
    }

    public String getCellValue(Element jsElement) {
        return getTDValue(jsElement);
    }

    public void renderColAttrCell(Element jsElement, boolean rerender, JavaScriptObject value, JsArrayMixed colKeyValues, Boolean isSubtotal, Boolean isExpanded, Boolean isArrow) {
        if (isArrow) {
            GPropertyTableBuilder.renderTD(jsElement);
            renderArrow(jsElement, getTreeColumnValue(0, isExpanded, false, false, null));
        } else {
            isSubtotal = isSubtotal || colKeyValues.length() == 0; // just in case, because in theory when there are no col keys it should be a total

            boolean isLastCol;
            String lastRenderCol;
            if (isSubtotal) {
                lastRenderCol = null;
                isLastCol = true;
            } else {
                JsArrayString cols = config.getArrayString("cols");
                int colSize = colKeyValues.length();
                lastRenderCol = cols.get(colSize - 1);
                isLastCol = colSize == cols.length();
            }

            SortCol sortCol = isSortColumn(isSubtotal, colKeyValues) ? findSortCol(config.getArrayMixed("sortCols"), colKeyValues) : null;
            Boolean sortDir = sortCol != null ? sortCol.getDirection() : null;
            if(lastRenderCol != null && lastRenderCol.equals(COLUMN)) { // value is a column name
                if(value != null) {
                    renderTD(jsElement, rerender, true, sortDir, value);
                    setTableToExcelCenterAlignment(jsElement);
                }
            } else {
                if (isLastCol && sortDir != null) { // last column may have a sortDir
                    jsElement = GGridPropertyTableHeader.wrapDiv(jsElement); // we need to wrap jsElement since all other wraps modify upper container

                    jsElement = GGridPropertyTableHeader.wrapSortImg(jsElement, sortDir);
                }

                GPropertyTableBuilder.renderTD(jsElement);
                renderAttrCell(jsElement, value, lastRenderCol);
            }

            if (value != null) {
                jsElement.setTitle(formatValue(lastRenderCol, value, false));
            }
        }
        setTableToExcelColorAttributes(jsElement, null);
    }
    
    public void renderAxisCell(Element jsElement, boolean rerender, JavaScriptObject value, String attrName, Boolean isExpanded, Boolean isArrow) {
        if (isArrow) {
            GPropertyTableBuilder.renderTD(jsElement);
            Boolean isColumn = attrName.equals(COLUMN);
            int level = isColumn ? 0 : getRowLevel(indexOf(config.getArrayString("rows"), attrName));
            JsArrayBoolean isLastChildList = JsArrayBoolean.createArray().cast();
            for(int i = 0; i <= level; i++) {
                isLastChildList.push(true);
            }
            renderArrow(jsElement, getTreeColumnValue(level, isExpanded, !isColumn, !isColumn, isLastChildList));
        } else {
            SortCol sortCol = findSortCol(config.getArrayMixed("sortCols"), attrName);
            Boolean sortDir = sortCol != null ? sortCol.getDirection() : null;
            assert attrName.equals(JSValueConverter.fromObject(value).toString());
            // value is a column name, render with rowHeight to make cal attr header to be responsible for the height
            renderTD(jsElement, rerender, false, sortDir, value);
        }
        setTableToExcelCenterAlignment(jsElement);
        setTableToExcelColorAttributes(jsElement, null);
    }

    public static void setTableToExcelRowHeight(Element element, GSize rowHeight) {
        element.setAttribute("data-height", String.valueOf(rowHeight.getPivotSize() * 0.75)); //convert pixels to points
    }

    public static void setTableToExcelPropertyAttributes(Element element, PValue value, GPropertyDraw property) {
        GFlexAlignment textAlignStyle = property.getHorzTextAlignment();
        if (textAlignStyle != null) {
            switch (textAlignStyle) {
                case START:
                    element.setAttribute("data-a-h", "left");
                    break;
                case CENTER:
                case STRETCH:
                    element.setAttribute("data-a-h", "center");
                    break;
                case END:
                    element.setAttribute("data-a-h", "right");
                    break;
            }
        }

        if(property.font != null) {
            if(property.font.family != null) {
                element.setAttribute("data-f-name", property.font.family);
            }
            if(property.font.size > 0) {
                element.setAttribute("data-f-sz", String.valueOf(property.font.size));
            }
            if(property.font.italic) {
                element.setAttribute("data-f-italic", "true");
            }
            if(property.font.bold) {
                element.setAttribute("data-f-bold", "true");
            }
        }

        //data type and format
        String type;
        String dataValue = null;
        GType propType = property.getRenderType(RendererType.PIVOT);
        if(propType instanceof GObjectType || propType instanceof GIntegralType) {
            type = "n";
            String pattern;
            if(value != null) {
                double doubleValue = (propType instanceof GObjectType ? GLongType.instance : (GIntegralType) propType).getDoubleValue(value);
                dataValue = String.valueOf(doubleValue);
                int fractDigits = 0;
                while ((long) doubleValue - doubleValue != 0) {
                    doubleValue = doubleValue * 10;
                    fractDigits++;
                }
                if (fractDigits > 0) {
                    pattern = "#,##0." + replicate('0', fractDigits);
                } else {
                    pattern = "#,##0";
                }
            } else {
                pattern = ";;;@";
            }
            element.setAttribute("data-num-fmt", pattern);
        } else if(propType instanceof GLogicalType) {
            type = "b";
            dataValue = String.valueOf(PValue.getBooleanValue(value));
        } else {
            type = "s";
        }
        element.setAttribute("data-t", type);
        if(dataValue != null) {
            element.setAttribute("data-v", dataValue);
        }
    }

    private static String replicate(char character, int length) {
        char[] chars = new char[length];
        Arrays.fill(chars, character);
        return new String(chars);
    }

    private void setTableToExcelCenterAlignment(Element element) {
        element.setAttribute("data-a-h", "center"); //horizontal alignment
        element.setAttribute("data-a-v", "middle"); //vertical alignment
    }

    private void setTableToExcelColorAttributes(Element element, String backgroundColor) {
        element.setAttribute("data-b-a-s", "thin"); //border
        element.setAttribute("data-b-a-c", rgbToArgb(getGridSeparatorBorderColor())); //border color
        element.setAttribute("data-f-color", rgbToArgb(getTextColor())); //font color
        element.setAttribute("data-fill-color", backgroundColor != null ? backgroundColor : rgbToArgb(getPanelBackground()));
    }

    private void updateTableToExcelAttributes(Element rootDiv) {
        int totalRowLevels = getTotalRowLevels();
        boolean excludeFirstColumn = totalRowLevels > 1;

        //set row height and exclude first column
        NodeList<Element> trs = getElements(rootDiv, "tr");
        for (int i = 0; i < trs.getLength(); i++) {
            Element tr = trs.getItem(i);
            tr.setAttribute("data-height", String.valueOf(getTableToExcelMaxRowHeight(tr)));
            if(excludeFirstColumn) {
                Element firstTH = getElement(tr, "th");
                if (firstTH != null) {
                    firstTH.setAttribute("data-exclude", "true");
                }
            }
        }

        //set outlineLevel
        if (excludeFirstColumn) {
            NodeList<Element> bodyTrs = getElements(getBodyTableScroller(), "tr");
            for (int i = 0; i < bodyTrs.getLength(); i++) {
                Element tr = bodyTrs.getItem(i);
                String rowLevel = nullEmpty(getAttributeRecursive(tr, CELL_ROW_LEVEL_ATTRIBUTE_KEY));
                tr.setAttribute("data-outline-level", String.valueOf((rowLevel != null ? Integer.parseInt(rowLevel) : totalRowLevels) - 1));
            }
        }

        //set horizontal and vertical alignment; font: family, size, italic, bold; border; border color; font color, background color
        NodeList<Element> elements = getElements(rootDiv, ".pvtAxisLabel, .pvtColLabel, .pvtRowLabel, .pvtColLabelFiller, .pvtVal");
        for (int i = 0; i < elements.getLength(); i++) {
            Element th = elements.getItem(i);
            updateAttribute(th, "data-f-name", defaultFontFamily);
            updateAttribute(th, "data-f-sz", String.valueOf(defaultFontSize));
            for(String attribute : new String[]{"data-a-h", "data-a-v", "data-f-italic", "data-f-bold",
                    "data-b-a-s", "data-b-a-c", "data-f-color", "data-fill-color"}) {
                updateAttribute(th, attribute, null);
            }
        }

        //set column width
        Element headerTable = getHeaderTableElement();
        int headerWidth = headerTable.getOffsetWidth();
        int sumWidth = 0;
        List<Integer> columnsWidth = new ArrayList<>();
        NodeList<Element> cols = getElements(headerTable, "col");
        for (int j = excludeFirstColumn ? 1 : 0; j < cols.getLength(); j++) {
            //Calibri 11 is default font for excel sheet
            int width = Integer.parseInt(cols.getItem(j).getStyle().getWidth().replace("px", ""));
            sumWidth += width;
            columnsWidth.add(GFontMetrics.getCharWidthString(new GFont("Calibri", 11, false, false) , width));
        }
        double coef = sumWidth >= headerWidth ? 1 : (double) headerWidth / sumWidth;
        StringBuilder colWidth = new StringBuilder();
        for(Integer w : columnsWidth) {
            colWidth.append((colWidth.length() == 0) ? "" : ",").append(w * coef);
        }
        rootDiv.setAttribute("data-cols-width", colWidth.toString());

        NodeList<Element> pvtEmptyHeaders = getElements(rootDiv, ".pvtEmptyHeader");
        for (int i = 0; i < pvtEmptyHeaders.getLength(); i++) {
            setTableToExcelColorAttributes(pvtEmptyHeaders.getItem(i), null);
        }

        NodeList<Element> rowTotals = getElements(rootDiv, ".rowTotal, .pvtGrandTotal");
        for (int i = 0; i < rowTotals.getLength(); i++) {
            rowTotals.getItem(i).setAttribute("data-a-h", "right");
        }

    }

    private double getTableToExcelMaxRowHeight(Element element) {
        String dataHeight = element.getAttribute("data-height");
        double rowHeight = 0;
        if(dataHeight.isEmpty()) {
            NodeList<Node> children = element.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node child = children.getItem(i);
                if (child.getNodeType() == Node.ELEMENT_NODE) {
                    rowHeight = Math.max(rowHeight, getTableToExcelMaxRowHeight((Element) child));
                }
            }
        } else {
            rowHeight = Double.parseDouble(dataHeight);
        }
        return rowHeight;
    }

    private void updateAttribute(Element element, String attribute, String defaultValue) {
        String value = nullEmpty(getAttributeRecursive(element, attribute));
        if(value == null) {
            value = defaultValue;
        }
        if(value != null) {
            element.setAttribute(attribute, value);
        }
    }

    private String getAttributeRecursive(Element element, String attribute) {
        String value = element.getAttribute(attribute);
        if (value.isEmpty()) {
            NodeList<Node> children = element.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node child = children.getItem(i);
                if (child.getNodeType() == Node.ELEMENT_NODE) {
                    value = getAttributeRecursive((Element) child, attribute);
                    if (!value.isEmpty()) break;
                }
            }
        }
        return value;
    }

    private int getRowLevel(int rowIndex) {
        if(rowIndex >= 0) {
            JsArrayInteger splitRows = config.getArrayInteger("splitRows");
            for(int i = 0; i < splitRows.length(); i++) {
                if(rowIndex <= splitRows.get(i))
                    return i;
            }
        }
        return -1;
    }

    public void renderValue(Element jsElement, JavaScriptObject value) {
//        GPropertyTableBuilder.setLineHeight(jsElement, rowHeight);
        GPropertyTableBuilder.setVerticalMiddleAlign(jsElement);

        jsElement.setPropertyObject("textContent", value);
    }

    private void renderArrow(Element jsElement, GTreeColumnValue treeColumnValue) {
        jsElement.removeAllChildren();
        if (treeColumnValue.level > 0) {
            jsElement.getStyle().setPaddingLeft(5, Style.Unit.PX);
        }
        GTreeTable.renderExpandDom(jsElement, treeColumnValue);
    }

    private void rerenderArrow(ImageElement img, Boolean isExpanded) {
        GwtClientUtils.setThemeImage(isExpanded == null ? ICON_LEAF : isExpanded ? ICON_OPEN : ICON_CLOSED, img::setSrc);
    }

    private void rerenderDots(ImageElement img, boolean branch) {
        if(branch) {
            GwtClientUtils.setThemeImage(ICON_BRANCH, img::setSrc);
        } else {
            GwtClientUtils.setThemeImage(ICON_PASSBY, str -> img.getStyle().setBackgroundImage("url('" + str + "')"));
        }
    }

    private int getArrowColumnWidth(int arrowLevels) {
        final int arrowBaseWidth = 35;
        return arrowBaseWidth + 15 * arrowLevels;
    }

    private final static int defaultValueWidth = 80;

    private int getValueColumnWidth(JsArrayMixed colValues) {
        int width = 0;
        JsArrayString cols = config.getArrayString("cols");
        for (int i = 0; i < cols.length(); ++i) {
            String column = cols.get(i);
            if (column.equals(COLUMN)) {
                if(i < colValues.length()) {
                    column = colValues.getString(i);
                    if(column == null) // it can be null when there are no columns (see getData method)
                        continue;
                } else
                    continue;
            }
            width = Math.max(width, getColumnMapWidth(column));
        }
        return width == 0 ? defaultValueWidth : width;
    }

    private int getAttrColumnWidth(JsArrayString cols) {
        int width = 0;
        for (int i = 0; i < cols.length(); ++i) {
            String column = cols.get(i);
            if (column != null && !column.equals(COLUMN)) {
                width = Math.max(width, getColumnMapWidth(column));
            }
        }
        return width == 0 ? defaultValueWidth : width;
    }

    private int getColumnMapWidth(String column) {
        return columnMap.get(column).property.getValueWidth(font, true, true).getPivotSize();
    }

    public int getColumnWidth(boolean isValueColumn, JsArrayMixed colKeyValues, JsArrayString axisValues, boolean isArrow, int arrowLevels) {
        if (isArrow) {
            return getArrowColumnWidth(arrowLevels);
        } else if (isValueColumn) {
            return getValueColumnWidth(colKeyValues);
        } else if (axisValues.length() > 0) {
            return getAttrColumnWidth(axisValues);
        }
        return defaultValueWidth;
    }
    
    private static class ColumnAggregator extends JavaScriptObject {

        protected ColumnAggregator() {
        }

        public final native String getID() /*-{
            return this.id;
        }-*/;

        public final native void setID(String id) /*-{
            this.id = id;
        }-*/;

        // that's pretty tricky because overlay types don't support inheritance
        public final native void push(ColumnState state, Record record, Object defaultAggrFunc) /*-{
            this.pushImpl(state, record, defaultAggrFunc);
        }-*/;

        public final native JavaScriptObject value(ColumnState state) /*-{
            return this.valueImpl(state);
        }-*/;
    }

    private static class FormulaColumnAggregator extends ColumnAggregator {

        protected FormulaColumnAggregator() {
        }

        public static native FormulaColumnAggregator create() /*-{
            return {
                pushImpl: function (state, record, defaultAggrFunc) {
                    return this.@FormulaColumnAggregator::pushImpl(*)(state, record, defaultAggrFunc);
                },
                valueImpl: function (state) {
                    return this.@FormulaColumnAggregator::valueImpl(*)(state);
                }
            }
        }-*/;

        public final native void setOperands(JsArray<ColumnAggregator> operands) /*-{
            this.operands = operands;
        }-*/;

        public final native void setFormula(String formula) /*-{
            this.formula = $wnd.math.compile(formula);
        }-*/;

        public final native JsArray<ColumnAggregator> getOperands() /*-{
            return this.operands;
        }-*/;

        public final native Object evaluateFormula(JsArrayMixed params) /*-{
            var scope = $wnd.createPlainObject(); // we need to create object not from gwt, since it uses different constructor for {} and in math library there is .constructor == Object check for scope
            for (var i = 0; i < params.length; i++) {
                var param = params[i];
                if (param == null)
                    return param;
                scope['$' + (i + 1)] = param;
            }
            return this.formula.evaluate(scope)
        }-*/;

        public final void pushImpl(ColumnState state, Record record, Object defaultAggrFunc) {
            ColumnState aggrState = state.getColumnState(getID());

            JsArray<ColumnAggregator> aggregators = getOperands();
            for (int i = 0, size = aggregators.length(); i < size; i++) {
                ColumnAggregator aggr = aggregators.get(i);
                aggr.push(aggrState, record, defaultAggrFunc);
            }
        }

        public final Object valueImpl(ColumnState state) {
            ColumnState aggrState = state.getColumnState(getID());

            JsArray<ColumnAggregator> aggregators = getOperands();
            JsArrayMixed values = JavaScriptObject.createArray().cast();
            for (int i = 0, size = aggregators.length(); i < size; i++) {
                ColumnAggregator aggr = aggregators.get(i);
                values.push(aggr.value(aggrState));
            }
            return evaluateFormula(values);
        }
    }

    private static class GroupColumnAggregator extends ColumnAggregator {

        protected GroupColumnAggregator() {
        }

        public static native GroupColumnAggregator create() /*-{
            return {
                pushImpl: function (state, record, defaultAggrFunc) {
                    return this.@GroupColumnAggregator::pushImpl(*)(state, record, defaultAggrFunc);
                },
                valueImpl: function (state) {
                    return this.@GroupColumnAggregator::valueImpl(*)(state);
                }
            }
        }-*/;

        public final native void setAggrFunc(Object aggrFunc) /*-{
            this.aggrFunc = aggrFunc;
        }-*/;

        public final native Object getAggrFunc() /*-{
            return this.aggrFunc;
        }-*/;

        public final native void setLast(JsArrayString lastColumns, boolean lastDesc) /*-{
            this.lastColumns = lastColumns;
            this.lastDesc = lastDesc;
        }-*/;

        public final native JsArrayString getLastColumns() /*-{
            return this.lastColumns;
        }-*/;

        public final native boolean getLastDesc() /*-{
            return this.lastDesc;
        }-*/;

        protected final void pushImpl(ColumnState state, Record record, Object defaultAggrFunc) {
            GroupColumnState groupState = state.getGroupState(getID());

            if (!groupState.checkLastValue(getLastColumns(), record, getLastDesc()))
                return;

            Object aggrFunc = getAggrFunc();
            if (aggrFunc == null)
                aggrFunc = defaultAggrFunc;
            groupState.update(record.get(getID()), aggrFunc);
        }

        protected final Object valueImpl(ColumnState state) {
            GroupColumnState groupState = state.getGroupState(getID());

            return groupState.getValue();
        }
    }

    private native static Object getSumAggregator()/*-{
        return function (oldValue, newValue) {
            return oldValue + newValue;
        }
    }-*/;

    private final static Object SUM = getSumAggregator();

    private native static Object getMaxAggregator()/*-{
        return function (oldValue, newValue) {
            return oldValue > newValue ? oldValue : newValue;
        }
    }-*/;

    private final static Object MAX = getMaxAggregator();

    private native static Object getMinAggregator()/*-{
        return function (oldValue, newValue) {
            return oldValue < newValue ? oldValue : newValue;
        }
    }-*/;

    private final static Object MIN = getMinAggregator();

    private native Object getFinalAggregator(Object aggrFunc)/*-{
        return function (oldValue, newValue, parseNew) {
            if (newValue == null)
                return oldValue;
            if (parseNew) {
                newValue = parseFloat(newValue);
                if (isNaN(newValue))
                    return oldValue;
            }
            if (oldValue == null)
                return newValue;
            return aggrFunc(oldValue, newValue);
        }
    }-*/;

    private Object getValueAggregator(String aggrFuncName) {
        Object baseAggrFunc;
        switch (aggrFuncName) {
            case "SUM":
                baseAggrFunc = SUM;
                break;
            case "MAX":
                baseAggrFunc = MAX;
                break;
            case "MIN":
                baseAggrFunc = MIN;
                break;
            default:
                throw new UnsupportedOperationException();
        }
        return getFinalAggregator(baseAggrFunc);
    }

    private FormulaColumnAggregator getFormulaAggregator(GPropertyDraw property, GGroupObjectValue columnKey, ColumnAggregator columnAggregator, Map<GPropertyDraw, Map<GGroupObjectValue, ColumnAggregator>> aggregators) {
        FormulaColumnAggregator aggr = FormulaColumnAggregator.create();

        // formula
        aggr.setFormula(property.formula);

        // operands
        JsArray<ColumnAggregator> aggrOperands = JavaScriptObject.createArray().cast();
        aggrOperands.push(columnAggregator);
        for (GPropertyDraw formulaOperand : property.formulaOperands)
            aggrOperands.push(aggregators.get(formulaOperand).get(columnKey));
        aggr.setOperands(aggrOperands);

        return aggr;
    }

    private boolean hasVerticalScroll;

    @Override
    public void onResize() {
        checkPadding(false);
        resizePlotlyChart();

        super.onResize();
    }

    public void checkPadding(boolean forceUpdate) {
        Element tableDataScroller = getTableDataScroller();
        if(tableDataScroller != null) {
            boolean newHasVerticalScroll = GwtClientUtils.hasVerticalScroll(tableDataScroller);

            if (forceUpdate || hasVerticalScroll != newHasVerticalScroll) {
                hasVerticalScroll = newHasVerticalScroll;

//                DataGrid.updateTableMargin(hasVerticalScroll, getHeaderTableScroller());
                DataGrid.updateTablePadding(hasVerticalScroll, getHeaderTableElement());
                DataGrid.updateVerticalScroll(hasVerticalScroll, tableDataScroller);
            }
        }
    }

    // the grid makes no export button where the design hides it (showPrintGroupXls), nor where a view draws its toolbar
    public void startFillData() {
        if (grid.exportToExcelButton != null)
            grid.exportToExcelButton.setEnabled(false);
    }

    private Element clusterizedRowsDiv;
    public void finishFillData(Element clusterizedRowsDiv) {
        if (grid.exportToExcelButton != null)
            grid.exportToExcelButton.setEnabled(true);
        this.clusterizedRowsDiv = clusterizedRowsDiv;
    }

    private Integer scrollLeft = null;
    private int scrollLeftCounter = 0;

    private void saveScrollLeft() {
        Element tableDataScroller = getTableDataScroller();
        if(tableDataScroller != null) {
            scrollLeft = tableDataScroller.getScrollLeft();
            scrollLeftCounter++;
        }

    }

    private void restoreScrollLeft() {
        Element tableDataScroller = getTableDataScroller();
        if(tableDataScroller != null && scrollLeft != null) {
            tableDataScroller.setScrollLeft(scrollLeft);
            if(scrollLeftCounter == 0) {
                scrollLeft = null;
            } else
                scrollLeftCounter--;
        }
    }

    private void setSticky() {
        Element tableHeader = getHeaderTableScroller();
        if (tableHeader != null) {
            NodeList<Element> trs = getElements(tableHeader, "tr");
            for (int i = 0; i < trs.getLength(); i++) {
                setStickyRow(trs.getItem(i), ".pvtEmptyHeader, .pvtAxisLabel", true);
            }
        }

        Element tableBody = getBodyTableScroller();
        if (tableBody != null) {
            NodeList<Element> rows = getElements(tableBody, "tr");
            int rowsCount = rows.getLength();
            for (int i = 0; i < rowsCount; i++) {
                setStickyRow(rows.getItem(i), ".pvtRowLabel", false);
                if (i == rowsCount - 1) {
                    setStickyRow(rows.getItem(rows.getLength() - 1), ".pvtTotalLabel", true);
                }
            }
        }
    }

    private void setStickyRow(Element row, String classes, boolean header) {
        NodeList<Element> cells = getElements(row, classes);
        int left = 0;
        for (int i = 0; i < cells.getLength(); i++) {
            Element cell = cells.getItem(i);
            if(i == 0)
                left = cell.getOffsetLeft();
            GwtClientUtils.addClassName(cell, header ? "data-grid-sticky-header" : "data-grid-sticky-cell");
            if (i == cells.getLength() - 1)
                GwtClientUtils.addClassName(cell, "last-sticked");
            cell.getStyle().setProperty("left", left + "px");
            left += cell.getOffsetWidth();
        }
    }

    public native void resizePlotlyChart() /*-{
        var plotlyElement = this.@GPivot::getPlotlyChartElement()();
        if (plotlyElement) {
            var pivotElement = this.@GPivot::getPivotRendererElement()();
            var update = $wnd.createPlainObject(); // we need to create object not from gwt, since it uses different constructor for { ... } and in plotly library there is .constructor == Object check for update object
            update["width"] = pivotElement.offsetWidth;
            update["height"] = pivotElement.offsetHeight;

            $wnd.Plotly.relayout(plotlyElement, update);
        }
    }-*/;

    private GroupColumnAggregator getGroupAggregator(GPropertyDraw property, JsArrayString lastColumns) {
        GroupColumnAggregator aggr = GroupColumnAggregator.create();

        // aggr function
        aggr.setAggrFunc(property.aggrFunc != null ? getValueAggregator(property.aggrFunc) : null);

        // last values
        aggr.setLast(lastColumns, property.lastAggrDesc);

        return aggr;
    }

    public JavaScriptObject getRendererOptions(String configFunction, JavaScriptObject params) {
        configFunction = nullEmpty(configFunction);
        JavaScriptObject fn = configFunction != null ? GwtClientUtils.getGlobalField(configFunction) : null;
        return getRendererOptions(fn, params);
    }

    private native JavaScriptObject getRendererOptions(JavaScriptObject fn, JavaScriptObject params) /*-{
        return fn ? fn(params) : {};
    }-*/;

    public native JavaScriptObject getCallbacks() /*-{
        var instance = this;
        
        return {
            valueCellDblClickHandler: function (event, td, rowKeyValues, colKeyValues) {
                instance.@GPivot::cellDblClickAction(*)(rowKeyValues, colKeyValues, td);
            },

            rowAttrHeaderClickHandler: function (event, th, rowKeyValues, attrName) {
                instance.@GPivot::rowAttrHeaderClickAction(*)(rowKeyValues, attrName, isOdd(event.detail));
            },

            colAttrHeaderClickHandler: function (event, element, colKeyValues, isSubtotal) {
                instance.@GPivot::colAttrHeaderClickAction(*)(colKeyValues, element, isSubtotal, event.ctrlKey, event.shiftKey, isOdd(event.detail));
            },
            
            colAxisHeaderDblClickHandler: function (event, element, attrName) {
                //nothing
            },

            rowAxisHeaderDblClickHandler: function (event, element, attrName) {
                instance.@GPivot::rowAxisHeaderDblClickAction(*)(attrName, element, attrName, event.ctrlKey, event.shiftKey);
            },
            
            renderValueCell: function (td, value, rowKeyValues, colKeyValues) {
                instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::renderValueCell(*)(td, value, rowKeyValues, colKeyValues);
            },

            renderRowAttrHeaderCell: function (th, value, rowKeyValues, attrName, isExpanded, isArrow, isLastChildList) {
                instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::renderRowAttrCell(*)(th, value, rowKeyValues, attrName, isExpanded, isArrow, isLastChildList);
            },

            renderColAttrHeaderCell: function (element, value, colKeyValues, isSubtotal, isExpanded, isArrow) {
                instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::renderColAttrCell(*)(element, false, value, colKeyValues, isSubtotal, isExpanded, isArrow);
            },

            renderAxisHeaderCell: function (element, value, attrName, isExpanded, isArrow) {
                instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::renderAxisCell(*)(element, false, value, attrName, isExpanded, isArrow);
            },

            getHeaderCellValue: function (element) {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::getCellValue(*)(element);
            },

            getColumnWidth: function (isAttributeColumn, colKeyValues, axisValues, isArrow, arrowLevels) {
                return instance.@GPivot::getColumnWidth(*)(isAttributeColumn, colKeyValues, axisValues, isArrow, arrowLevels);
            },

            checkPadding: function() {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::checkPadding(*)(false);
            },

            startFillData: function() {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::startFillData(*)();
            },

            finishFillData: function(clusterizedRowsDiv) {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::finishFillData(*)(clusterizedRowsDiv);
            },

            formatArray: function (columnNames, array) {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::formatArray(*)(columnNames, array);
            },

            formatValue: function (columnName, value, nullString) {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::formatValue(*)(columnName, value, nullString);
            },

            formatNumeric: function (columnName, value) {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::formatNumeric(*)(columnName, value);
            },

            formatDate: function (columnName, value) {
                return instance.@lsfusion.gwt.client.form.object.table.grid.view.GPivot::formatDate(*)(columnName, value);
            }
        }

        //2 double clicks will be handled as 4 clicks with detail = 1, 2, 3, 4
        function isOdd(num) { return num % 2 === 0; }

    }-*/;

    final Result<JavaScriptObject> popup = new Result<>();
    private void cellDblClickAction(JsArrayMixed rowKeyValues, JsArrayMixed colKeyValues, Element td) {
        List<String> menuItems = new ArrayList<>();
        JsArrayString cols = config.getArrayString("cols");
        JsArrayString rows = config.getArrayString("rows");
        columnMap.foreachKey(key -> {if(!contains(cols, key) && !contains(rows, key)) menuItems.add(key);});

        final MenuBar menuBar = new MenuBar(true);
        for(String caption : menuItems) {
            MenuItem menuItem = new MenuItem(caption, () -> {
                GwtClientUtils.hideAndDestroyTippyPopup(popup.result);
                config = reduceRows(config, config.getArrayString("rows"), rowKeyValues.length());

                ArrayList<GPropertyFilter> filters = new ArrayList<>();
                filters.addAll(getFilters(config.getArrayString("rows"), rowKeyValues));
                filters.addAll(getFilters(config.getArrayString("cols"), colKeyValues));

                config.getArrayString("rows").push(caption);
                // if filters isEmpty data is not updated (updateView() is not invoked) and config with new grouping row doesn't apply
                // if filters is not empty data is updated from remote changes
                if (filters.isEmpty())
                    updateView(true, null);
                else
                    grid.replaceFilterConditions(filters);
            });
            menuBar.addItem(menuItem);
            menuBar.getElement().getStyle().setProperty("maxHeight", getElement().getOffsetHeight() + "px");
            menuBar.getElement().getStyle().setOverflowY(Style.Overflow.SCROLL);
        }

        popup.result = GwtClientUtils.showTippyPopup(new PopupOwner(getPopupOwnerWidget(), td), menuBar);
    }


    private List<GPropertyFilter> getFilters(JsArrayString elements, JsArrayMixed values) {
        List<GPropertyFilter> filters = new ArrayList<>();
        for (int i = 0; i < elements.length(); i++) {
            Column column = columnMap.get(elements.get(i));
            if (column != null) {
                GPropertyDraw property = column.property;
                filters.add(new GPropertyFilter(new GFilter(property), grid.groupObject, column.columnKey, getPValue(property, getRawObjectValue(values, i)), GCompare.EQUALS));
            }
        }
        return filters;
    }

    private boolean contains(JsArrayString array, String element) {
        for (int i = 0; i < array.length(); i++) {
            if (array.get(i).equals(element)) {
                return true;
            }
        }
        return false;
    }

    private int indexOf(JsArrayString array, String element) {
        for (int i = 0; i < array.length(); i++) {
            if (array.get(i).equals(element)) {
                return i;
            }
        }
        return -1;
    }

    private JsArrayString toJsArrayString(String value) {
        JsArrayString array = JavaScriptObject.createArray().cast();
        array.push(value);
        return array;
    }

    private void rowAttrHeaderClickAction(JsArrayMixed rowKeyValues, String attrName, boolean dblClick) {
        if((dblClick || FormsController.isLinkMode()) && rowKeyValues.length() > 0) {
            Column column = columnMap.get(attrName);
            Integer rowIndex = getRowIndex(rowKeyValues, false);
            if (column != null && rowIndex != null) {
                executePropertyEditAction(column, rowIndex);
            }
        }
    }

    private void executePropertyEditAction(Column column, Integer rowIndex) {
        GPropertyDraw property = column.property;
        GGroupObjectValue fullKey = GGroupObjectValue.getFullKey(keys.get(rowIndex), column.columnKey);
        form.executePropertyEventAction(property, fullKey, GEditBindingMap.EDIT_OBJECT, GEventSource.EDIT, requestIndex -> {});
    }

    private Integer getRowIndex(JsArrayMixed keyValues, boolean cols) {
        JsArrayString rowsOrCols = config.getArrayString(cols ? "cols" : "rows");
        JsArray<JsArrayMixed> data = getData(columnMap, Aggregator.create(), aggrCaptions, JavaScriptObject.createArray().cast(), false);
        ArrayList<String> headers = toArrayList(data.get(0));
        List<Integer> headerIndexes = new ArrayList<>();
        for (int i = 0; i < rowsOrCols.length(); i++) {
            headerIndexes.add(headers.indexOf(rowsOrCols.get(i)));
        }

        Integer rowIndex = 0;
        for (int i = 1; i < data.length(); i++) {
            JsArrayMixed row = data.get(i);
            boolean found = true;
            for (int j = 0; j < keyValues.length(); j++) {
                Integer headerIndex = headerIndexes.get(j);
                if (!isSystemColumn(row, headerIndex) && !equals(getRawObjectValue(row, headerIndex), getRawObjectValue(keyValues, j))) {
                    found = false;
                    break;
                }
            }
            if (found) {
                return rowIndex;
            }
            rowIndex++;
        }
        return null;
    }

    // should be used instead of JsArrayMixed.getObject since it does some unnecessary convertions
    private native JavaScriptObject getRawObjectValue(JsArrayMixed rowValues, int index) /*-{
        return rowValues[index];
    }-*/;

    private boolean isSystemColumn(JsArrayMixed row, Integer headerIndex) {
        return row.length() <= headerIndex;
    }

    private void colAttrHeaderClickAction(JsArrayMixed columnKeyValues, Element th, Boolean isSubtotal, boolean ctrlKey, boolean shiftKey, boolean dblClick) {
        if(dblClick) {
            colAttrHeaderDblClickAction(columnKeyValues, th, isSubtotal, ctrlKey, shiftKey);
        } else {
            if(FormsController.isLinkMode() && columnKeyValues.length() > 0) {
                Column column = columnMap.get(config.getArrayString("cols").get(columnKeyValues.length() - 1));
                Integer rowIndex = getRowIndex(columnKeyValues, true);
                if (column != null && rowIndex != null) {
                    executePropertyEditAction(column, rowIndex);
                }
            }
        }
    }

    private void colAttrHeaderDblClickAction(JsArrayMixed columnKeyValues, Element th, Boolean isSubtotal, boolean ctrlKey, boolean shiftKey) {
        if (isSortColumn(isSubtotal, columnKeyValues)) {
            saveScrollLeft();
            modifySortCols(columnKeyValues, ctrlKey, shiftKey);
            if (!shiftKey && !ctrlKey) {
                unwrapOthers(rendererElement, th);
            }
            renderColAttrCell(th, true, getRawObjectValue(columnKeyValues, columnKeyValues.length() - 1), columnKeyValues, isSubtotal, false, false);

            //modifySortCols should be rendered immediately, because updateView without DeferredRunner will lead to layout shift
            updateViewLater();
        }
    }

    private void rowAxisHeaderDblClickAction(String attrName, Element th, String columnCaption, boolean ctrlKey, boolean shiftKey) {
        modifySortCols(attrName, ctrlKey, shiftKey);
        if (!shiftKey && !ctrlKey) {
            unwrapOthers(rendererElement, th);
        }
        renderAxisCell(th, true, fromString(columnCaption), attrName, false, false);

        //modifySortCols should be rendered immediately, because updateView without DeferredRunner will lead to layout shift
        updateViewLater();
    }

    private void updateViewLater() {
        DeferredRunner.get().scheduleUpdateView(new DeferredRunner.AbstractCommand() {
            @Override
            public void execute() {
                updateView(true, null);
            }
        });
    }

    private SortCol modifySortCols(Object keys, boolean ctrlKey, boolean shiftKey) {
        JsArrayMixed sortCols = config.getArrayMixed("sortCols");
        if(sortCols == null) {
            sortCols = JsArrayMixed.createArray().cast();
        }

        SortCol sortCol = findSortCol(sortCols, keys);
        if (shiftKey) {
            if(sortCol != null) {
                remove(sortCols, sortCol);
            }
        } else if(ctrlKey) {
            if (sortCol == null) {
                sortCols.push(createSortCol(keys, true));
            } else {
                sortCol.changeDirection();
            }
        } else {
            boolean direction = sortCol != null ? sortCol.getDirection() : false;
            sortCols = JsArrayMixed.createArray().cast();
            sortCols.push(createSortCol(keys, !direction));
        }

        config = overrideSortCols(config, sortCols);
        return sortCol;
    }

    private int getTotalRowLevels() {
        return config.getArrayString("splitRows").length();
    }

    private native void unwrapOthers(Element element, Element currentElement) /*-{
        $wnd.$(element).find(".sort-img").each(function () {
            if(!@GPivot::isDescendant(*)(currentElement, this)) {
                this.remove();
            }
        })
    }-*/;

    private static native boolean isDescendant(Element parent, Element child) /*-{
        var node = child.parentNode;
        while (node != null) {
            if (node === parent) {
                return true;
            }
            node = node.parentNode;
        }
        return false;
    }-*/;

    private boolean isSortColumn(boolean isSubtotal, JsArrayMixed colKeyValues) {
        return isSubtotal || colKeyValues.length() == config.getArrayString("cols").length();
    }

    private SortCol findSortCol(JsArrayMixed sortCols, Object value) {
        if(sortCols != null) {
            for (int i = 0; i < sortCols.length(); i++) {
                SortCol sortCol = sortCols.getObject(i);
                if (equals(sortCol.getValue(), value)) {
                    return sortCol;
                }
            }
        }
        return null;
    }

    private boolean equals(Object a, Object b) {
        if(a instanceof JsArrayMixed || b instanceof JsArrayMixed) {
            return a instanceof JsArrayMixed && b instanceof JsArrayMixed && arraysEquals((JsArrayMixed) a, (JsArrayMixed) b);
        } else {
            if(a == null && b == null) return true;
            return a != null && a.equals(b);
        }
    };

    private native boolean arraysEquals(JsArrayMixed a, JsArrayMixed b)/*-{
        if (a === b) return true;
        if (a.length !== b.length) return false;

        for (var i = 0; i < a.length; ++i) {
            if (a[i] !== b[i]) return false;
        }
        return true;
    }-*/;
    
    // Updates the sorting columns list and saves this list in newConfig.
    // currentConfig has actual sorting directions, newConfig has actual rows/cols lists
    // updateSortCols combines this actual data to form the new sorting columns list
    private native void updateSortCols(WrapperObject currentConfig, WrapperObject newConfig) /*-{
        var instance = this
        var sortCols = newConfig.sortCols;
        var newSortCols = [];
        for (var i = 0; i < sortCols.length; ++i) {
            if (typeof sortCols[i].value === 'string') {
                if (newConfig.rows.includes(sortCols[i].value)) {
                    instance.@GPivot::updateDirection(*)(currentConfig, sortCols[i]);
                    newSortCols.push(sortCols[i]);
                }
            } else if (instance.@GPivot::arraysEquals(*)(currentConfig.cols, newConfig.cols)) {
                instance.@GPivot::updateDirection(*)(currentConfig, sortCols[i])
                newSortCols.push(sortCols[i]);
            }
        }
        newConfig.sortCols = newSortCols;
    }-*/;

    private native void updateDirection(WrapperObject currentConfig, SortCol col) /*-{
        var currentSortCol = this.@GPivot::findSortCol(*)(currentConfig.sortCols, col.value)
        if (currentSortCol != null) {
            col.direction = currentSortCol.direction
        }
    }-*/;

    private ArrayList<String> toArrayList(JsArrayMixed jsArray) {
        ArrayList<String> arrayList = new ArrayList<>();
        for(int i = 0; i < jsArray.length(); i++) {
            arrayList.add(jsArray.getString(i));
        }
        return arrayList;
    }

    @Override
    public boolean isDefaultBoxed() {
        return false;
    }

    @Override
    public RendererType getRendererType() {
        return RendererType.PIVOT;
    }

    @Override
    public boolean isInputRemoveAllPMB() {
        return true;
    }

    @Override
    public String getPattern() {
        return null;
    }

    @Override
    public String getRegexp() {
        return null;
    }

    @Override
    public String getRegexpMessage() {
        return null;
    }
    @Override
    public String getDefaultValue() {
        return null;
    }
}
