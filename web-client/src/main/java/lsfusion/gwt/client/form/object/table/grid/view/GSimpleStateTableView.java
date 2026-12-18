package lsfusion.gwt.client.form.object.table.grid.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.client.JsArray;
import com.google.gwt.core.client.JsDate;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.BaseImage;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.ImageHtmlOrTextType;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.classes.data.*;
import lsfusion.gwt.client.form.controller.ExecCallback;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.design.view.GReactFormData;
import lsfusion.gwt.client.form.event.GMouseStroke;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.filter.user.GFilter;
import lsfusion.gwt.client.form.filter.user.GPropertyFilter;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.TableContainer;
import lsfusion.gwt.client.form.object.table.grid.controller.GPlatformGridController;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.JSValueConverter;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.interop.action.ServerResponse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

import static lsfusion.gwt.client.form.property.JSValueConverter.convertToJSValue;
import static lsfusion.gwt.client.form.property.JSValueConverter.fromObject;
import static lsfusion.gwt.client.form.property.JSValueConverter.fromString;

public abstract class GSimpleStateTableView<P> extends GStateTableView {

    protected final JavaScriptObject controller;

    public GSimpleStateTableView(GFormController form, GPlatformGridController grid, TableContainer tableContainer) {
        super(form, grid, tableContainer);

        Element drawElement = getDrawElement();
        this.controller = getController(drawElement, form.controller);
        GwtClientUtils.setZeroZIndex(drawElement);
    }

    @Override
    public void onBrowserEvent(Element target, EventHandler eventHandler) {
//        if((popupObject != null && getPopupElement().isOrHasChild(target))) // if there is a popupElement we'll consider it not to be part of this view (otherwise on mouse change event focusElement.focus works, and popup panel elements looses focus)
//            return;

        // a dblclick opens the full record below (via form.onPropertyBrowserEvent) - any popup already shown
        // from the single click that preceded it would otherwise be left stuck on screen over the new form
        if (popupObject != null && GMouseStroke.isDblClickEvent(eventHandler.event))
            hidePopup();

        Element cellParent = getCellParent(target);
        form.onPropertyBrowserEvent(eventHandler, cellParent, cellParent != null, getTableDataFocusElement(),
                handler -> {}, // no outer context
                handler -> {}, // no edit
                handler -> {}, // no outer context
                handler -> {}, handler -> {}, // no copy / paste for now
                false, true, true
        );
    }

    protected abstract Element getCellParent(Element target);

    private NativeHashMap<String, Column> columnMap;

    // a custom view's controller.changeProperty(prop, ...) for a prop that is NOT a column of this grid (e.g. a
    // PANEL action like edit/delete) is the FORM controller's job (see #1655); the grid path only stamps this grid's
    // row key. isGridProperty gates that delegation to the form controller (which resolves the property form-wide).
    private boolean isGridProperty(String key) {
        return getColumn(key) != null;
    }
    private Column getColumn(String key) {
        Column column = columnMap.get(key);
        if (column == null) {
            for (GPropertyDraw property : form.getPropertyDraws()) {
                // only properties that are columns of this grid: otherwise the parallel-array
                // getters index by properties.indexOf(property) == -1 and throw (the column key is
                // also unknown here, so EMPTY is only meaningful for an in-grid ungrouped property)
                if (key.equals(property.integrationSID) && containsProperty(property)) {
                    column = new Column(property, GGroupObjectValue.EMPTY);
                    break;
                }
            }
        }
        return column;
    }

    @Override
    protected void updateView() {
        columnMap = new NativeHashMap<>();
        JsArray<JavaScriptObject> list = convertToObjectsMixed(getData(columnMap));

        if(popupObject != null && !isCurrentKey(popupKey)) // if another current key set hiding popup
            hidePopup();

        onUpdate(getDrawElement(), list);
    }

    protected abstract void onUpdate(Element element, JsArray<JavaScriptObject> list);

    @Override
    protected Element getRendererAreaElement() {
        return getElement();
    }

    // we need key / value view since pivot
    private JsArray<JsArray<JavaScriptObject>> getData(NativeHashMap<String, Column> columnMap) {
        JsArray<JsArray<JavaScriptObject>> array = JavaScriptObject.createArray().cast();

        array.push(getCaptions(columnMap, null));

        // getting values
        if(keys != null)
            for (GGroupObjectValue key : keys) { // can be null if manual update
                array.push(getValues(key));
            }
        return array;
    }

    private JsArray<JavaScriptObject> getValues(GGroupObjectValue key) {
        JsArray<JavaScriptObject> rowValues = JavaScriptObject.createArray().cast();
        for (int i = 0; i < properties.size(); i++) {
            GPropertyDraw property = properties.get(i);
            List<GGroupObjectValue> propColumnKeys = columnKeys.get(i);
            NativeHashMap<GGroupObjectValue, PValue> propValues = values.get(i);

            for (int j = 0; j < propColumnKeys.size(); j++) {
                GGroupObjectValue columnKey = propColumnKeys.get(j);
                if(checkShowIf(property, columnKey))
                    continue;

                GGroupObjectValue fullKey = key != null ? GGroupObjectValue.getFullKey(key, columnKey) : GGroupObjectValue.EMPTY;

                rowValues.push(convertToJSValue(property, propValues.get(fullKey), RendererType.SIMPLE, !(this instanceof GMap) && !(this instanceof GCalendar))); // we want images in map and calendar
            }
        }
        rowValues.push(fromObject(key));
        return rowValues;
    }

    protected JsArray<JavaScriptObject> getCaptions(NativeHashMap<String, Column> columnMap, BiPredicate<GPropertyDraw, String> filter) {
        JsArray<JavaScriptObject> columns = JavaScriptObject.createArray().cast();
        for (int i = 0, size = properties.size() ; i < size; i++) {
            GPropertyDraw property = properties.get(i);

            List<GGroupObjectValue> propColumnKeys = columnKeys.get(i);
            for (int c = 0; c < propColumnKeys.size(); c++) {
                GGroupObjectValue columnKey = propColumnKeys.get(c);
                if(checkShowIf(property, columnKey))
                    continue;

                String columnName = getColumnSID(property, c, columnKey);
                if (filter != null && !filter.test(property, columnName))
                    continue;

                columnMap.put(columnName, new Column(property, columnKey));
                columns.push(fromString(columnName));
            }
        }
        return columns;
    }


    // ... the Promise of its request - none made for the current object, or an object naming none
    protected JavaScriptObject changeSimpleGroupObject(JavaScriptObject object, boolean rendered, P elementClicked) {
        return form.requestPromise(call -> changeCurrentObject(object, rendered, elementClicked, call));
    }
    private void changeCurrentObject(JavaScriptObject object, boolean rendered, P elementClicked, ExecCallback call) {
        GGroupObjectValue key = getObjects(object);
        if(key == null && !GwtClientUtils.isUndefinedOrNull(object)) { // an EXPLICIT object that didn't resolve (bare key / clone):
            call.onCancel(); // no-op like the form controller, rather than clearing the current object via changeGroupObject(null)
            return;
        }

        long requestIndex;
        if(!GwtClientUtils.nullEquals(this.currentKey, key)) {
            requestIndex = changeGroupObject(key, rendered);
            call.onSuccess(requestIndex);
        } else {
            requestIndex = -2; // we're not waiting for any response, just show popup as it is
            call.onCancel();
        }

        Widget recordView;
        if(elementClicked != null && (recordView = grid.recordView) != null) {
            if(popupObject != null)
                hidePopup();

            popupKey = key;
            popupElementClicked = elementClicked;

            if (recordView.isVisible())
                showPopup();
            else
                popupRequestIndex = requestIndex;
        }
    }

    private void showPopup() {
        popupObject = showPopup(getPopupElement(), popupElementClicked);

        popupRequestIndex = -2; // we are no longer waiting for popup
        popupElementClicked = null; // in theory it's better to do it on popupObject close, but this way is also ok
    }

    protected Element getPopupElement() {
        return grid.recordView.getElement();
    }

    private void hidePopup() {
        hidePopup(popupObject);

        popupObject = null;
        popupKey = null;
    }

    protected abstract JavaScriptObject showPopup(Element popupElement, P popupElementClicked);

    protected abstract void hidePopup(JavaScriptObject popup);

    private JavaScriptObject popupObject;
    private P popupElementClicked = null;
    private GGroupObjectValue popupKey = null;
    private long popupRequestIndex = -2;

    @Override
    public void updateRecordLayout(long requestIndex) {
        Widget recordView = grid.recordView;
        if(popupObject == null) { // no popup
            if(requestIndex <= popupRequestIndex && recordView.isVisible()) // but has to be
                showPopup();
        } else {
            if(!recordView.isVisible())
                hidePopup();
        }
    }

    // what the controller's changeProperty gives for a column of this grid, read as the column's property's change reads
    // it: a value the type refuses is refused here, before the call changes anything - the view's diff list, the other
    // cells of changeProperties too
    private PValue readJSValue(String column, JavaScriptObject newValue) { // can be UNDEFINED
        return JSValueConverter.convertFromJSUndefValue(getColumn(column).property, newValue);
    }

    // several cells, changed in one batch - the controller's deprecated changeProperties. Every value is read before any
    // cell is changed: one its type refuses changes no cell, though the batch sends what was made before a throw
    protected JavaScriptObject changeJSProperties(String[] columns, JavaScriptObject[] objects, JavaScriptObject[] newValues) {
        return batch(() -> {
            PValue[] values = new PValue[columns.length];
            for (int i = 0; i < columns.length; i++)
                if(isGridProperty(columns[i])) // unknown property key passed from the (external) JS API: changeProperty skips it
                    values[i] = readJSValue(columns[i], newValues[i]);
            for (int i = 0; i < columns.length; i++)
                changeProperty(columns[i], objects[i], values[i]);
        });
    }

    // a change of one cell: the column's property on the object - the current one, when none is given -, the Promise of
    // its request returned (GFormController.executePropertyEventAction); none where the call is made of nothing
    protected JavaScriptObject changeProperty(String column, JavaScriptObject object, PValue newValue) {
        Column gridColumn = getColumn(column);
        if(gridColumn == null) // unknown property key passed from the (external) JS API
            return null;
        GGroupObjectValue objectsKey;
        if(GwtClientUtils.isUndefinedOrNull(object))
            objectsKey = getCurrentKey(); // null / omitted object -> the current object
        else {
            objectsKey = getObjects(object); // a data row or a raw objects handle
            // an EXPLICIT object that is neither a row nor a handle: reject loudly instead of feeding null into
            // getFullKey -> NPE
            if(objectsKey == null) {
                GwtClientUtils.consoleError("changeProperty('" + column + "'): the object argument is not a data row or an objects handle; pass one of those");
                return null;
            }
        }
        GPropertyDraw property = gridColumn.property;
        GGroupObjectValue fullKey = GGroupObjectValue.getFullKey(objectsKey, gridColumn.columnKey);
        return form.executePropertyEventAction(property, fullKey, GFormController.getCellChangeSID(property, newValue != PValue.UNDEFINED), newValue, changeRequestIndex -> {
            PValue shownValue = property.getExternalChangeRenderValue(newValue, RendererType.SIMPLE);
            if(shownValue != PValue.UNDEFINED) { // or use the old value instead of the new value in that case
                PValue oldValue = getValue(property, fullKey);
                // kept where the view draws from, as a grid's cell keeps it (GGridTable.setValueAt): what the view
                // shows of it is its own, and drawn anew before the answer it would show the value before
                setValue(property, fullKey, shownValue);
                form.pendingChangeProperty(property, fullKey, shownValue, oldValue, changeRequestIndex);
            }
        });
    }

    // the view's batch: the changes made in run shown at once and sent together, in one request, when it ends
    // (GFormController.batch) - the Promise of the request returned
    protected JavaScriptObject batch(Runnable run) {
        return form.batch(run);
    }
    protected JavaScriptObject batchJS(JavaScriptObject run) {
        return GReactFormData.batch(form, "batch()", run);
    }

    protected String getCaption(String property) {
        Column column = getColumn(property);
        if(column == null)
            return null;

        return getCaption(column.property, column.columnKey);
    }

    protected String getCaptionElementClass(String property) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getCaptionElementClass(column.property, column.columnKey);
    }

    protected boolean isReadOnly(String property, GGroupObjectValue object, boolean rendered) {
        Column column = getColumn(property);
        if(column == null)
            return false;
        return isReadOnly(column.property, object, column.columnKey, rendered);
    }

    protected Boolean isReadOnly(String property, JavaScriptObject object) {
        return isReadOnly(property, getJsObjects(object), true) ? false : null;
    }

    protected String getGridElementClass(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getGridElementClass(column.property, object, column.columnKey);
    }

    protected String getGridElementClass(String property, JavaScriptObject object) {
        return getGridElementClass(property, getJsObjects(object));
    }

    protected String getValueElementClass(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getValueElementClass(column.property, object, column.columnKey);
    }

    protected String getValueElementClass(String property, JavaScriptObject object) {
        return getValueElementClass(property, getJsObjects(object));
    }

    protected GFont getFont(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getFont(column.property, object, column.columnKey);
    }

    protected String getBackground(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getBackground(column.property, object, column.columnKey);
    }

    protected String getPlaceholder(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getPlaceholder(column.property, object, column.columnKey);
    }

    protected String getPattern(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getPattern(column.property, object, column.columnKey);
    }

    protected String getRegexp(String regexp, GGroupObjectValue object) {
        Column column = getColumn(regexp);
        if(column == null)
            return null;
        return getRegexp(column.property, object, column.columnKey);
    }

    protected String getRegexpMessage(String regexpMessage, GGroupObjectValue object) {
        Column column = getColumn(regexpMessage);
        if(column == null)
            return null;
        return getRegexpMessage(column.property, object, column.columnKey);
    }

    protected String getTooltip(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getTooltip(column.property, object, column.columnKey);
    }

    protected String getValueTooltip(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getValueTooltip(column.property, object, column.columnKey);
    }

    protected JavaScriptObject getPropertyCustomOptions(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;

        return convertToJSValue(GJSONType.instance, null, false, getPropertyCustomOptions(column.property, object, column.columnKey));
    }

    protected String getChangeKey(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getChangeKey(column.property, column.columnKey);
    }

    protected String getChangeMouse(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getChangeMouse(column.property, column.columnKey);
    }

    protected JavaScriptObject getValue(String property, GGroupObjectValue groupObjectValue) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return convertToJSValue(column.property, getValue(column.property, GGroupObjectValue.getFullKey(groupObjectValue, column.columnKey)), RendererType.SIMPLE, !(this instanceof GMap));
    }

    protected GFont getFont(String property, JavaScriptObject object) {
        return getFont(property, getJsObjects(object));
    }

    protected String getBackground(String property, JavaScriptObject object) {
        return getBackground(property, getJsObjects(object));
    }

    protected String getPlaceholder(String property, JavaScriptObject object) {
        return getPlaceholder(property, getJsObjects(object));
    }

    protected String getPattern(String property, JavaScriptObject object) {
        return getPattern(property, getJsObjects(object));
    }

    protected String getRegexp(String property, JavaScriptObject object) {
        return getRegexp(property, getJsObjects(object));
    }

    protected String getRegexpMessage(String property, JavaScriptObject object) {
        return getRegexpMessage(property, getJsObjects(object));
    }

    protected String getTooltip(String property, JavaScriptObject object) {
        return getTooltip(property, getJsObjects(object));
    }

    protected String getValueTooltip(String property, JavaScriptObject object) {
        return getValueTooltip(property, getJsObjects(object));
    }

    protected JavaScriptObject getPropertyCustomOptions(String property, JavaScriptObject object) {
        return getPropertyCustomOptions(property, getJsObjects(object));
    }

    protected String getChangeKey(String property, JavaScriptObject object) {
        return getChangeKey(property, getJsObjects(object));
    }

    protected String getChangeMouse(String property, JavaScriptObject object) {
        return getChangeMouse(property, getJsObjects(object));
    }

    protected JavaScriptObject getValue(String property, JavaScriptObject object) {
        return getValue(property, getJsObjects(object));
    }

    protected String getForeground(String property, GGroupObjectValue object) {
        Column column = getColumn(property);
        if(column == null)
            return null;
        return getForeground(column.property, object, column.columnKey);
    }

    protected String getForeground(String property, JavaScriptObject object) {
        return getForeground(property, getJsObjects(object));
    }

    protected boolean isCurrentObjectKey(JavaScriptObject object){
        return isCurrentKey(getJsObjects(object));
    }

    // the 2-arg changeProperty(property, X) guess: the column adapter over the single GFormController.isChangeObject
    // core (which form is the call — value or object — decided by the property's value slot)
    public boolean isChangeObject(String property, JavaScriptObject object) {
        Column column = getColumn(property);
        return form.isChangeObject(column != null ? column.property : null, object);
    }

    // the subclass/controller-facing resolution: a row of this form, or an opaque getObjects()/async round-trip raw GGV
    // handle (deployed classic pattern: getObjects(row) kept in JS state, passed back into changeObject/changeProperty
    // later, even after the row left the list). GGroupObjectValue.resolveObject accepts the raw GGV centrally (via
    // fromHandle), so no local instanceof is needed here.
    protected GGroupObjectValue getObjects(JavaScriptObject object) {
        return GGroupObjectValue.resolveObject(object);
    }
    // key can be obtained from getAsyncValues for example, and not passed at all
    protected GGroupObjectValue getJsObjects(JavaScriptObject object) {
        if(GwtClientUtils.isUndefinedOrNull(object)) // raw JS arg: a numeric 0 key would read as null under Java == null (GWT falsy-primitive collapse)
            return getCurrentKey();
        return getObjects(object); // a row of this form or a raw GGV handle; null for anything else (no bare-key/clone resolution)
    }
    protected JavaScriptObject createWithObjects(JavaScriptObject object, JavaScriptObject objects) {
        return GGroupObjectValue.createRow(object, objects, form.form); // shared with the cell renderer's controller
    }

    protected JavaScriptObject setDateIntervalViewFilter(String startProperty, String endProperty, int pageSize, JsDate start, JsDate end) {
        Column startColumn = getColumn(startProperty);
        Column endColumn = endProperty != null ? getColumn(endProperty) : startColumn;
        if(startColumn == null || endColumn == null) // a property not among the view's columns: no filter, no request
            return form.noRequestPromise();

        boolean isDateTimeFilter = !(startColumn.property.getCellType() instanceof GDateType);
        PValue leftBorder = isDateTimeFilter ? GDateTimeType.instance.fromJsDate(start) : GDateType.instance.fromJsDate(start);
        PValue rightBorder = isDateTimeFilter ? GDateTimeType.instance.fromJsDate(end) : GDateType.instance.fromJsDate(end);

        return setViewFilters(pageSize, new GPropertyFilter(new GFilter(endColumn.property), grid.groupObject, endColumn.columnKey, leftBorder, GCompare.GREATER_EQUALS),
                new GPropertyFilter(new GFilter(startColumn.property), grid.groupObject, startColumn.columnKey, rightBorder, GCompare.LESS_EQUALS));
    }

    protected JavaScriptObject setBooleanViewFilter(String property, int pageSize) {
        Column column = getColumn(property);
        if(column == null)
            return form.noRequestPromise();
        return setViewFilters(pageSize, new GPropertyFilter(new GFilter(column.property), grid.groupObject, column.columnKey, PValue.getPValue(true), GCompare.EQUALS));
    }

    // ... the Promise of their request
    private JavaScriptObject setViewFilters(int pageSize, GPropertyFilter... filters) {
        JavaScriptObject promise = form.changeViewFilters(grid.groupObject, Arrays.asList(filters), pageSize);
        setPageSize(pageSize);
        return promise;
    }

    protected void getAsyncValues(String property, String value, JavaScriptObject successCallBack, JavaScriptObject failureCallBack, int increaseValuesNeededCount, String mode) {
        Column column = getColumn(property);
        if(column == null) { // unknown property key passed from the (external) JS API
            if(failureCallBack != null)
                GwtClientUtils.call(failureCallBack);
            return;
        }
        String actionSID = GFormController.getAsyncActionSID(mode); // default OBJECTS; values/strictValues/change select the server lookup
        if(actionSID == null) {
            GwtClientUtils.consoleError("controller.<property>.getValues(): " + GFormController.getUnknownModeReason(mode));
            if(failureCallBack != null)
                GwtClientUtils.call(failureCallBack);
            return;
        }
        form.getAsyncValues(value, column.property, column.columnKey, actionSID, form.getJSCallback(successCallBack, failureCallBack), increaseValuesNeededCount);
    }

    private static class Change<V extends JavaScriptObject> {
        public final String type;
        public final int index;
        public final V object;

        public Change(String type, int index, V object) {
            this.type = type;
            this.index = index;
            this.object = object;
        }

        protected void apply(JavaScriptObject fnc) {
            nativeApply(fnc, type, index, object);
        }
        protected native void nativeApply(JavaScriptObject fnc, String type, int index, V object)/*-{
            fnc(type, index, object)
        }-*/;
    }

    // wagner - fischer algorithm
    // diff from s2 make s1
    private static <V extends JavaScriptObject> ArrayList<Change<V>> buildDiff(JsArray<V> s1, JsArray<V> s2, int insertCost, int deleteCost, BiFunction<V, V, Integer> fnReplaceCost, boolean removeFirst) {
        ArrayList<Change<V>> diff = new ArrayList<>();

        int c1 = s1.length();
        int c2 = s2.length();

        int[][] D = new int[c2+1][];
        for(int i1 = 0; i1 <= c2; i1++)
            D[i1] = new int[c1+1];

        D[0][0]=0;
        for(int i1 = 1; i1 <= c1; i1++)
            D[0][i1] = D[0][i1-1] + insertCost;
        for(int i2 = 1; i2 <= c2; i2++) {
            D[i2][0] = D[i2 - 1][0] + deleteCost;
            for (int i1 = 1; i1 <= c1; i1++) {
                int replaceCost = fnReplaceCost.apply(s1.get(i1 - 1), s2.get(i2 - 1));
                D[i2][i1] = Math.min(Math.min(D[i2 - 1][i1] + deleteCost,
                        D[i2][i1 - 1] + insertCost),
                        D[i2 - 1][i1 - 1] + replaceCost);
            }
        }

        int i2 = c2;
        int i1 = c1;
        while(i2 > 0 || i1 > 0) {
            int cost = D[i2][i1];
            if(i1 == 0 || (i2 > 0 && cost == D[i2 - 1][i1] + deleteCost)) {
                i2 = i2 - 1;
                diff.add(new Change<>("remove", i1, s2.get(i2)));
            } else if (i2 == 0 || cost == D[i2][i1 - 1] + insertCost) {
                i1 = i1 - 1;
                diff.add(new Change<>("add", i1, s1.get(i1)));
            } else {
                i2 = i2 - 1;
                i1 = i1 - 1;

                if(D[i2 + 1][i1 + 1] - D[i2][i1] > 0)
                    diff.add(new Change<>("update", i1, s1.get(i1)));
            }
        }

        Collections.reverse(diff);
        return removeFirst ? removeFirstOrder(diff) : diff;
    }

    private static <V extends JavaScriptObject> ArrayList<Change<V>> removeFirstOrder(ArrayList<Change<V>> diff) {
        ArrayList<Change<V>> removeFirstDiff = new ArrayList<>();
        int addCount = 0;
        for (Change<V> ch : diff) {
            if (ch.type.equals("remove")) {
                removeFirstDiff.add(new Change<>(ch.type, ch.index - addCount, ch.object));
            } else if (ch.type.equals("add")) {
                ++addCount;
            }
        }
        for (Change<V> ch : diff) {
            if (!ch.type.equals("remove")) {
                removeFirstDiff.add(ch);
            }
        }
        return removeFirstDiff;
    }

    // fnc - method with params:
    //  type - remove, add, update
    //  index - current location
    //  object - object

    // replaceFnc (to, from) - 0 if equals, so no replace should be done, 100000 if can not be updated, 1 - if can be updated

    // option - 0 if totally equals
    // 100000 if key are not equals
    // 1 - otherwise

    public static <K, V extends JavaScriptObject> void clearDiff(Element element) {
        GwtClientUtils.deleteField(element, "prevList");
    }

    public static <K, V extends JavaScriptObject> void diff(JsArray<V> list, Element element, JavaScriptObject proceed, JavaScriptObject getObjectString, String objectsField, boolean noDiffObjects, boolean removeFirst) {
        JsArray<V> prevList = (JsArray<V>) GwtClientUtils.getField(element, "prevList");
        if(prevList == null)
            prevList = GwtClientUtils.emptyArray();

        // what a row's identity holds - its handle, and its objects' values, which say what its key does - is no content
        JsArrayString identity = JavaScriptObject.createArray().cast();
        identity.push(objectsField);
        identity.push(GGroupObjectValue.OBJECT_VALUES);
        ArrayList<Change<V>> diff = buildDiff(list, prevList, 10, 10, (to, from) -> {
                                                    if(!JSValueConverter.toString(GwtClientUtils.call(getObjectString, to)).equals(JSValueConverter.toString(GwtClientUtils.call(getObjectString, from))))
                                                        return noDiffObjects ? 100000 : 1;
                                                    return GwtClientUtils.plainEquals(to, from, identity) ? 0 : 1;
                                                }, removeFirst);
        for (Change<V> vChange : diff) {
            vChange.apply(proceed);
        }

        GwtClientUtils.setField(element, "prevList", list);
    }

    public static <V extends JavaScriptObject> JsArray<V> changeJSDiff(Element element, JsArray<V> list, V object, JavaScriptObject controller, String propertyName, JavaScriptObject newValue, String type, int index) {
        JsArray<V> prevList = (JsArray<V>) GwtClientUtils.getField(element, "prevList");
        if(list == null) {
            if (prevList == null)
                return null;
            list = prevList;
        } else {
            // assert prevList == null || list.equals(prevList)
        }

        list = changeDiff(list, object, controller, propertyName, newValue, type, index);

        if(prevList != null)
            GwtClientUtils.setField(element, "prevList", list);

        return list;
    }

    public static native <V extends JavaScriptObject> JsArray<V> changeDiff(JsArray<V> list, V object, JavaScriptObject controller, String propertyName, JavaScriptObject newValue, String type, int index)/*-{
        if(type === "add")
            return $wnd.addObjectToArray(list, $wnd.replaceField(object, propertyName, newValue), index == null ? list.length : index);

        var objectsString = controller.getObjectsString(object);
        var testFunction = function (oldObject) { return controller.getObjectsString(oldObject) === objectsString; };

        if(type === "remove")
            return $wnd.removeObjectFromArray(list, testFunction);

        return $wnd.replaceObjectFieldInArray(list, testFunction, propertyName, newValue);
    }-*/;

    protected native JavaScriptObject getController(Element element, JavaScriptObject formController)/*-{
        var thisObj = this;
        return {
            changeProperty: function (property, object, newValue, type, index) {
                if (typeof property !== 'string' || !thisObj.@GSimpleStateTableView::isGridProperty(Ljava/lang/String;)(property))
                    // not a column of THIS grid (e.g. a PANEL action edit/delete), or a property named with its column,
                    // {property, column} - the grid's own columns are named by strings -: the form controller's job
                    // (#1655) - forward to its property-change implementation, the form's controller's changeProperty;
                    // it resolves the property form-wide (any group, incl. form-level) and makes the same (object,
                    // value) guess - taken from the Java field, to quote the call as this view's
                    return (thisObj.@lsfusion.gwt.client.form.object.table.grid.view.GPagedListView::form.@lsfusion.gwt.client.form.controller.GFormController::classicChangeProperty)(property, "changeProperty", object, newValue);
                if(object !== undefined) {
                    if(newValue === undefined) { //object passed, newValue not passed
                        //guess if object is object or newValue
                        if (thisObj.@GSimpleStateTableView::isChangeObject(*)(property, object)) {
                            newValue = @GwtClientUtils::UNDEFINED;
                        } else {
                            newValue = object;
                            object = null;
                        }
                    }
                } else {
                    if(newValue === undefined)
                        newValue = @GwtClientUtils::UNDEFINED;
                    object = null;
                }

                var value = thisObj.@GSimpleStateTableView::readJSValue(*)(property, newValue);

                @GSimpleStateTableView::changeJSDiff(*)(element, null, object, this, property, newValue, type, index);

                return thisObj.@GSimpleStateTableView::changeProperty(*)(property, object, value);
            },
            // deprecated since 6.0, will be removed in 8.0, use changeProperty instead
            changeDateProperty: function (property, object, year, month, day) {
                return changeProperty(property, object, new Date(year, month - 1, day))
            },
            // deprecated since 7.0, use batch with changeProperty instead
            changeProperties: function (properties, objects, newValues) {
                return thisObj.@GSimpleStateTableView::changeJSProperties(*)(properties, objects, newValues);
            },
            batch: function (run) {
                return thisObj.@GSimpleStateTableView::batchJS(*)(run);
            },
            isCurrent: function (object) {
                return thisObj.@GSimpleStateTableView::isCurrentObjectKey(*)(object);
            },
            getCaption: function (property) {
                return thisObj.@GSimpleStateTableView::getCaption(Ljava/lang/String;)(property);
            },
            getCaptionClass: function (property) {
                return thisObj.@GSimpleStateTableView::getCaptionElementClass(Ljava/lang/String;)(property);
            },
            isPropertyReadOnly: function (property, object) {
                return thisObj.@GSimpleStateTableView::isReadOnly(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            isTabFocusable: function () {
                return true;
            },
            getGridClass: function (property, object) {
                return thisObj.@GSimpleStateTableView::getGridElementClass(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getValueClass: function (property, object) {
                return thisObj.@GSimpleStateTableView::getValueElementClass(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getFont: function (property, object) {
                return thisObj.@GSimpleStateTableView::getFont(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getBackground: function (property, object) {
                return thisObj.@GSimpleStateTableView::getBackground(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getForeground: function (property, object) {
                return thisObj.@GSimpleStateTableView::getForeground(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getPlaceholder: function (property, object) {
                return thisObj.@GSimpleStateTableView::getPlaceholder(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getPattern: function (property, object) {
                return thisObj.@GSimpleStateTableView::getPattern(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getRegexp: function (property, object) {
                return thisObj.@GSimpleStateTableView::getRegexp(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getRegexpMessage: function (property, object) {
                return thisObj.@GSimpleStateTableView::getRegexpMessage(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getTooltip: function (property, object) {
                return thisObj.@GSimpleStateTableView::getTooltip(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getValueTooltip: function (property, object) {
                return thisObj.@GSimpleStateTableView::getValueTooltip(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getPropertyCustomOptions: function (property, object) {
                return thisObj.@GSimpleStateTableView::getPropertyCustomOptions(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getChangeKey: function (property, object) {
                return thisObj.@GSimpleStateTableView::getChangeKey(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getChangeMouse: function (property, object) {
                return thisObj.@GSimpleStateTableView::getChangeMouse(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            getValue: function (property, object) {
                return thisObj.@GSimpleStateTableView::getValue(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(property, object);
            },
            changeObject: function (object, rendered, elementClicked) {
                if(rendered === undefined)
                    rendered = false;
                if(elementClicked === undefined)
                    elementClicked = null;
                return thisObj.@GSimpleStateTableView::changeSimpleGroupObject(*)(object, rendered, elementClicked);
            },
            setDateIntervalViewFilter: function (startProperty, endProperty, pageSize, start, end) {
                return thisObj.@GSimpleStateTableView::setDateIntervalViewFilter(*)(startProperty, endProperty, pageSize, start, end);
            },
            setBooleanViewFilter: function (property, pageSize) {
                return thisObj.@GSimpleStateTableView::setBooleanViewFilter(*)(property, pageSize);
            },
            getGroupObjectBackgroundColor: function(object) {
                var color = object.color;
                if (color)
                    return color.toString();
                return thisObj.@GStateTableView::getRowBackgroundColor(*)(thisObj.@GSimpleStateTableView::getJsObjects(*)(object));
            },
            getDisplayBackgroundColor: function (color, isCurrent) {
                return @lsfusion.gwt.client.base.view.ColorUtils::getThemedColor(Ljava/lang/String;)(color);
            },
            getDisplayForegroundColor: function (color) {
                return @lsfusion.gwt.client.base.view.ColorUtils::getThemedColor(Ljava/lang/String;)(color);
            },
            getGroupObjectForegroundColor: function(object) {
                return thisObj.@GStateTableView::getRowForegroundColor(*)(thisObj.@GSimpleStateTableView::getJsObjects(*)(object));
            },
            getValues: function (property, value, successCallback, failureCallback) {
                return this.getPropertyValues(property, value, successCallback, failureCallback);
            },
            // getPropertyValues(property, value[, mode], ok, fail[, count]); mode right after value (parameter-guess: ok = first
            // function arg, mode present iff there are 2 pre-callback args). mode: 'objects' (def, item.objects = handle) | 'values' | 'change'
            getPropertyValues: function (property) {
                var okIndex = -1;
                for (var i = 1; i < arguments.length; i++)
                    if (typeof arguments[i] === 'function') { okIndex = i; break; }
                var value = arguments[1];
                var mode = okIndex === 3 ? arguments[2] : null; // {value, mode, ok, ...} vs {value, ok, ...}
                var successCallback = arguments[okIndex], failureCallback = arguments[okIndex + 1], count = arguments[okIndex + 2];
                return thisObj.@GSimpleStateTableView::getAsyncValues(*)(property, value, successCallback, failureCallback, count == null ? 0 : count, mode == null ? null : mode);
            },
            getObjects: function (object) {
                return thisObj.@GSimpleStateTableView::getObjects(*)(object);
            },
            getObjectsField: function () {
                return @lsfusion.gwt.client.form.object.GGroupObjectValue::ROW_OBJECTS;
            },
            getObjectsString: function (object) {
                // the canonical key string (shared with the CUSTOM REACT contract); used internally for diff EQUALITY
                // only — null-tolerant: a clone of a since-deleted/fabricated row may no longer resolve to a handle,
                // but its copied public key is still a perfectly good equality token
                var k = this.getObjects(object);
                if (k !== null) return k.@lsfusion.gwt.client.form.object.GGroupObjectValue::toKeyString(*)(thisObj.@lsfusion.gwt.client.form.object.table.grid.view.GPagedListView::form.@lsfusion.gwt.client.form.controller.GFormController::form);
                return (object !== null && typeof object === 'object') ? String(object.key) : String(object);
            },
            createObject: function (object, objects) {
                return thisObj.@GSimpleStateTableView::createWithObjects(*)(object, objects);
            },
            diff: function (newList, fnc, noDiffObjects, removeFirst) {
                var controller = this;
                @GSimpleStateTableView::diff(*)(newList, element, fnc, function(object) {return controller.getObjectsString(object);}, controller.getObjectsField(), noDiffObjects, removeFirst); // exclude the `objects` identity handle from content diff (it's identity, not content; === stability is only a twins-cache optimization)
            },
            clearDiff: function () {
                @GSimpleStateTableView::clearDiff(*)(element);
            },
            getColorThemeName: function () {
                return @lsfusion.gwt.client.view.MainFrame::colorTheme.@java.lang.Enum::name()();
            },
            isList: function () {
                return true;
            },
            isRenderInputKeyEvent: function (event, multiLine) {
                return false;
            },
            isEditInputKeyEvent: function (event, multiLine) {
                return false;
            },
            previewEvent: function (element, event) {
                return thisObj.@GSimpleStateTableView::previewEvent(*)(element, event);
            },
            form: formController
        };
    }-*/;

    protected static String getCaption(JavaScriptObject element, Function<JavaScriptObject, String> defaultCaption) {
        String elementCaption = getElementCaption(element);
        return elementCaption != null ? elementCaption : defaultCaption.apply(element);
    }

    protected static BaseImage getImage(JavaScriptObject element, Supplier<BaseImage> defaultImage) {
        BaseImage elementImage = getElementImage(element);
        return elementImage != null ? elementImage : defaultImage.get();
    }

    private static native String getElementCaption(JavaScriptObject element)/*-{
        return element.caption;
    }-*/;

    // icon is deprecated since 6.0, will be removed in 8.0, use image instead
    private static native BaseImage getElementImage(JavaScriptObject element)/*-{
        return element.image ? element.image : (element.icon ? @lsfusion.gwt.client.base.AppLinkImage::new(Ljava/lang/String;Ljava/lang/String;)(element.icon, "") : null);
    }-*/;

    protected Element createImageCaptionElement(BaseImage image, String caption, ImageHtmlOrTextType type) {
        Element element = GwtClientUtils.createFocusElement("div");
        BaseImage.initImageText(element, type);
        BaseImage.updateText(element, caption);
        BaseImage.updateImage(image, element);
        return element;
    }

    protected boolean previewEvent(Element element, Event event) {
        return form.previewCustomEvent(event, element);
    }
}
