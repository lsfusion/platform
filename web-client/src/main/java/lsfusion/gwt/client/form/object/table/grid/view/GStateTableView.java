package lsfusion.gwt.client.form.object.table.grid.view;

import com.google.gwt.core.client.*;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.Style;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.view.*;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.object.table.grid.user.design.GGroupObjectUserPreferences;
import lsfusion.gwt.client.form.object.table.view.GPropertyReaderValues;
import lsfusion.gwt.client.form.property.GExtraPropertyReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.JSValueConverter;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.gwt.client.view.MainFrame;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

// view with state, without incremental updates
public abstract class GStateTableView extends GPagedListView {

    protected GFont font;

    protected GGroupObjectValue currentKey;

    protected List<GGroupObjectValue> keys;

    protected List<GPropertyDraw> properties = new ArrayList<>();
    protected List<List<GGroupObjectValue>> columnKeys = new ArrayList<>();
    protected List<NativeHashMap<GGroupObjectValue, PValue>> values = new ArrayList<>();
    // ... and what each is drawn with, by the reader that brings it (GPropertyReaderValues): gone with the property
    protected final GPropertyReaderValues attributes = new GPropertyReaderValues();
    protected NativeHashMap<GGroupObjectValue, PValue> rowBackgroundValues = new NativeHashMap<>();
    protected NativeHashMap<GGroupObjectValue, PValue> rowForegroundValues = new NativeHashMap<>();

    @Override
    public boolean checkShowIf(GPropertyDraw property, GGroupObjectValue columnKey) {
        NativeHashMap<GGroupObjectValue, PValue> propertyShowIfs = attributes.get(property, property.showIfReader);
        return propertyShowIfs != null && propertyShowIfs.get(columnKey) == null;
    }

    public final native JsArrayMixed clone(JsArrayMixed array) /*-{
        n = array.length;
        var clone = [];
        for(var i = 0; i < n; i++) {
            clone.push(array[i]);
        }
        return clone;
    }-*/;

    public GStateTableView(GFormController form, GPlatformGridController grid, TableContainer tableContainer) {
        super(form, grid, tableContainer);

        rerender = true;
    }

    protected boolean dataUpdated = false;

    @Override
    public void setCurrentKey(GGroupObjectValue currentKey) {
        setCurrentKey(currentKey, false); // server-driven (GPlatformTableController.updateCurrentKey): the component hasn't rendered it -> re-render
    }

    private void setCurrentKey(GGroupObjectValue currentKey, boolean rendered) {
        // re-render only for an unrendered (server / non-self-rendered) change whose key ACTUALLY changed. The server
        // re-sends the (often unchanged) current alongside grid keys, so the keyChanged guard avoids spurious full
        // re-renders (notably a GPivot rebuild). rendered=true (component self-rendered, like changeProperty's
        // changeJSDiff) never re-renders.
        if (!rendered && !Objects.equals(this.currentKey, currentKey))
            dataUpdated = true;
        this.currentKey = currentKey;
    }

    @Override
    protected int getRowCount() {
        return keys != null ? keys.size() : 0;
    }

    @Override
    public void setKeys(ArrayList<GGroupObjectValue> keys) {
        this.keys = keys;

        dataUpdated = true;
    }

    @Override
    public void forEachRow(GGroupObject group, Consumer<GGroupObjectValue> row) {
        if (keys != null)
            keys.forEach(row);
    }

    @Override
    public void updateProperty(GPropertyDraw property, ArrayList<GGroupObjectValue> columnKeys, boolean updateKeys, NativeHashMap<GGroupObjectValue, PValue> values) {
        int index = properties.indexOf(property);
        if(!updateKeys) {
            if(index < 0) {
                index = GwtSharedUtils.relativePosition(property, form.getPropertyDraws(), this.properties);

                this.properties.add(index, property);
                this.columnKeys.add(index, null);
                this.values.add(index, null);
            }
            this.columnKeys.set(index, columnKeys);
        } else
            assert index >= 0;

        NativeHashMap<GGroupObjectValue, PValue> valuesMap = this.values.get(index);
        if (updateKeys && valuesMap != null) {
            valuesMap.putAll(values);
        } else {
            NativeHashMap<GGroupObjectValue, PValue> pvalues = new NativeHashMap<>();
            pvalues.putAll(values);
            this.values.set(index, pvalues);
        }

        dataUpdated = true;
    }

    @Override
    public void updateAttribute(GPropertyDraw property, GExtraPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> values) {
        attributes.put(property, reader, values);

        dataUpdated = true;
    }

    @Override
    public void updateLoadings(GPropertyDraw propertyDraw, NativeHashMap<GGroupObjectValue, PValue> values) {
    }

    @Override
    public void removeProperty(GPropertyDraw property) {
        int index = properties.indexOf(property);
        properties.remove(index);
        columnKeys.remove(index);
        values.remove(index);
        attributes.remove(property);

        dataUpdated = true;
    }

    private boolean rerender;
    protected void rerender() {
        rerender = true;
    }
    public void updateView(boolean dataUpdated, Boolean updateState) {
        if(dataUpdated || rerender) {
            updateView();
            rerender = false;
        }

        updateShown(updateState);
    }

    protected abstract void updateView();
    @Override
    public void update(Boolean updateState) {
        updateView(dataUpdated, updateState);

        dataUpdated = false;
    }

    @Override
    public boolean isNoColumns() {
        return getFirstColumnProperty() < 0;
    }

    @Override
    public void updateOrders() {
    }

    @Override
    public void updateRowBackgroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        rowBackgroundValues = values;
    }

    public String getRowBackgroundColor(GGroupObjectValue key) {
        return PValue.getColorStringValue(rowBackgroundValues.get(key));
    }
    public PValue getRowBackgroundValue(GGroupObjectValue key) {
        return rowBackgroundValues.get(key);
    }

    @Override
    public void updateRowForegroundValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        rowForegroundValues = values;
    }

    public String getRowForegroundColor(GGroupObjectValue key) {
        return PValue.getColorStringValue(rowForegroundValues.get(key));
    }
    public PValue getRowForegroundValue(GGroupObjectValue key) {
        return rowForegroundValues.get(key);
    }

    @Override
    public GGroupObjectValue getCurrentKey() {
        return currentKey; // for executing actions used for wysiwyg
    }

    protected boolean isCurrentKey(GGroupObjectValue object){
        return Objects.equals(object, getCurrentKey());
    }

    @Override
    public GPropertyDraw getCurrentProperty() {
        int property = getFirstColumnProperty();
        return property >= 0 ? properties.get(property) : null;
    }

    @Override
    public GGroupObjectValue getCurrentColumnKey() {
        int property = getFirstColumnProperty();
        return property >= 0 ? columnKeys.get(property).get(0) : null;
    }
    // the first property with a column - one grouped in COLUMNS has none while a column group has no rows -, -1: none
    private int getFirstColumnProperty() {
        for (int i = 0; i < properties.size(); i++)
            if (!columnKeys.get(i).isEmpty())
                return i;
        return -1;
    }

    @Override
    public PValue getSelectedValue(GPropertyDraw property, GGroupObjectValue columnKey) {
        return null;
    }

    @Override
    public List<Pair<Column, String>> getFilterColumns() {
        return getColumns((property, columnKey) -> true);
    }

    @Override
    public List<Pair<Column, String>> getOrderColumns() {
        return getColumns((property, columnKey) -> !checkShowIf(property, columnKey));
    }

    private List<Pair<Column, String>> getColumns(BiPredicate<GPropertyDraw, GGroupObjectValue> include) {
        List<Pair<Column, String>> result = new ArrayList<>();
        for(int i=0,size=properties.size();i<size;i++) {
            GPropertyDraw property = properties.get(i);
            for (GGroupObjectValue columnKey : columnKeys.get(i))
                if (include.test(property, columnKey))
                    result.add(property.getFilterColumn(columnKey, getCaption(property, columnKey)));
        }
        return result;
    }

    protected static String getColumnSID(GPropertyDraw property, int c, GGroupObjectValue columnKey) {
        return property.integrationSID + (columnKey.isEmpty() ? "" : "_" + c);
    }

    @Override
    public boolean containsProperty(GPropertyDraw property) {
        return properties.indexOf(property) >= 0;
    }

    protected long changeGroupObject(GGroupObjectValue value, boolean rendered) {
        setCurrentKey(value, rendered);
        return form.changeGroupObject(grid.groupObject, value, null, null);
    }

    public PValue getValue(GPropertyDraw property, GGroupObjectValue fullKey) {
        return values.get(properties.indexOf(property)).get(fullKey);
    }
    // ... and a change of the client's own, before the server answers it
    protected void setValue(GPropertyDraw property, GGroupObjectValue fullKey, PValue value) {
        values.get(properties.indexOf(property)).put(fullKey, value);
    }
    public PValue getAttribute(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key) {
        return attributes.get(property, reader, key);
    }

    protected boolean isReadOnly(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey, boolean rendered) {
        if(property.isReadOnly() != null)
            return true;

        // when result is rendered, it's important to have property pending change mechanism to cancel changes when server ignores this changes
        if(rendered && !property.hasExternalChangeActionForRendering(RendererType.SIMPLE))
            return true;

        return PValue.getBooleanValue(attributes.get(property, property.readOnlyReader, GGroupObjectValue.getFullKey(rowKey, columnKey)));
    }

    protected String getCellGridElementClass(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return PValue.getClassStringValue(attributes.get(property, property.gridElementClassReader, GGroupObjectValue.getFullKey(rowKey, columnKey)));
    }

    protected String getCellValueElementClass(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return PValue.getClassStringValue(attributes.get(property, property.valueElementClassReader, GGroupObjectValue.getFullKey(rowKey, columnKey)));
    }

    protected String getCaption(GPropertyDraw property, GGroupObjectValue columnKey) {
        return property.getCaption(attributes.get(property, property.captionReader), columnKey);
    }

    protected String getCaptionElementClass(GPropertyDraw property, GGroupObjectValue columnKey) {
        return PValue.getClassStringValue(attributes.get(property, property.captionElementClassReader, columnKey));
    }

    protected PValue getCellFont(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.fontReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellBackground(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.backgroundReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellPlaceholder(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.placeholderReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellPattern(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.patternReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellRegexp(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.regexpReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellRegexpMessage(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.regexpMessageReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellTooltip(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.tooltipReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellValueTooltip(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.valueTooltipReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected PValue getCellPropertyCustomOptions(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return attributes.get(property, property.propertyCustomOptionsReader, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }

    protected String getGridElementClass(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return getCellGridElementClass(property, rowKey, columnKey);
    }

    protected String getValueElementClass(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return getCellValueElementClass(property, rowKey, columnKey);
    }

    protected GFont getFont(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue cellFont = getCellFont(property, rowKey, columnKey);
        return cellFont == null ? property.font : PValue.getFontValue(cellFont);
    }

    protected String getBackground(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue cellBackground = getCellBackground(property, rowKey, columnKey);
        return cellBackground == null ? property.getBackground() : PValue.getColorStringValue(cellBackground);
    }

    protected String getPlaceholder(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue placeholder = getCellPlaceholder(property, rowKey, columnKey);
        return placeholder == null ? property.placeholder : PValue.getStringValue(placeholder);
    }

    protected String getPattern(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue pattern = getCellPattern(property, rowKey, columnKey);
        return pattern == null ? property.getPattern() : PValue.getStringValue(pattern);
    }

    protected String getRegexp(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue regexp = getCellRegexp(property, rowKey, columnKey);
        return regexp == null ? property.regexp : PValue.getStringValue(regexp);
    }

    protected String getRegexpMessage(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue regexpMessage = getCellRegexpMessage(property, rowKey, columnKey);
        return regexpMessage == null ? property.regexpMessage : PValue.getStringValue(regexpMessage);
    }

    protected String getTooltip(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue tooltip = getCellTooltip(property, rowKey, columnKey);
        return tooltip == null ? property.tooltip : PValue.getStringValue(tooltip);
    }

    protected String getValueTooltip(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        PValue valueTooltip = getCellValueTooltip(property, rowKey, columnKey);
        return valueTooltip == null ? property.valueTooltip : PValue.getStringValue(valueTooltip);
    }

    protected PValue getPropertyCustomOptions(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return getCellPropertyCustomOptions(property, rowKey, columnKey);
    }

    protected String getChangeKey(GPropertyDraw property, GGroupObjectValue columnKey) {
        return PValue.getStringValue(attributes.get(property, property.changeKeyReader, columnKey));
    }

    protected String getChangeMouse(GPropertyDraw property, GGroupObjectValue columnKey) {
        return PValue.getStringValue(attributes.get(property, property.changeMouseReader, columnKey));
    }

    protected String getCellForeground(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        return PValue.getColorStringValue(attributes.get(property, property.foregroundReader, GGroupObjectValue.getFullKey(rowKey, columnKey)));
    }

    protected String getForeground(GPropertyDraw property, GGroupObjectValue rowKey, GGroupObjectValue columnKey) {
        String cellForeground = getCellForeground(property, rowKey, columnKey);
        return cellForeground == null ? property.getForeground() : cellForeground;
    }
    // utils


    protected JsArray<JavaScriptObject> convertToObjectsMixed(JsArray<JsArray<JavaScriptObject>> array) {
        JsArray<JavaScriptObject> columns = array.get(0); // actually strings
        JsArray<JavaScriptObject> convert = JavaScriptObject.createArray().cast();
        for(int i=1;i<array.length();i++) {
            WrapperObject object = JavaScriptObject.createObject().cast();
            JsArray<JavaScriptObject> values = array.get(i);
            for(int j=0;j<columns.length();j++) {
                object.putValue(JSValueConverter.toString(columns.get(j)), values.get(j));
            }
            // the marshaled handle travels POSITIONALLY as one extra trailing element (getValues pushes it last,
            // past the captions) and never reaches the public row
            GGroupObjectValue rowKey = values.length() > columns.length() ? JSValueConverter.<GGroupObjectValue>toObject(values.get(columns.length())) : null;
            if (rowKey != null)
                GGroupObjectValue.registerRow(object, rowKey, form.form); // the public row.key + the same enumerable `objects` handle as react rows
            convert.push(object);
        }
        return convert;
    }

    static class WrapperObject extends JavaScriptObject {
        protected WrapperObject() {
        }
        protected native final JsArrayString getArrayString(String string) /*-{
            return this[string];
        }-*/;
        protected native final JsArrayInteger getArrayInteger(String string) /*-{
            return this[string];
        }-*/;
        protected native final JsArrayMixed getArrayMixed(String string) /*-{
            return this[string];
        }-*/;
        protected native final void putValue(String key, JavaScriptObject object) /*-{
            this[key] = object;
        }-*/;
        protected native final JavaScriptObject getValue(String key) /*-{
            return this[key];
        }-*/;
    }

    private JavaScriptObject customOptions;
    @Override
    public void updateCustomOptionsValues(NativeHashMap<GGroupObjectValue, PValue> values) {
        customOptions = JSValueConverter.convertToJSValue(GJSONType.instance, null, true, values.firstValue()); // for now we're assuming that custom options is json
        dataUpdated = true;
    }

    public JavaScriptObject getCustomOptions() {
        return customOptions;
    }
}
