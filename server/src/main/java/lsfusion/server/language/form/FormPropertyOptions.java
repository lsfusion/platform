package lsfusion.server.language.form;

import lsfusion.base.Pair;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.heavy.OrderedMap;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.interop.form.property.ClassViewType;
import lsfusion.interop.form.property.PropertyEditType;
import lsfusion.interop.form.property.PropertyGroupType;
import lsfusion.server.base.AppServerImage;
import lsfusion.server.base.version.ComplexLocation;

import lsfusion.server.language.property.oraction.ActionOrPropertySettings;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.form.interactive.action.edit.FormSessionScope;
import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import javax.swing.*;
import java.util.*;

import static lsfusion.base.BaseUtils.*;

public class FormPropertyOptions {
    private PropertyEditType editType;
    private Boolean isSelector;    
    private Boolean hintNoUpdate;
    private Boolean hintTable;
    private Boolean optimisticAsync;
    private Columns columns;
    private PropertyObjectEntity showIf;
    private PropertyObjectEntity disableIf;
    private PropertyObjectEntity readOnlyIf;
    private PropertyObjectEntity valueElementClass;
    private PropertyObjectEntity background;
    private PropertyObjectEntity foreground;
    private PropertyObjectEntity image;
    private String appImage;
    private PropertyObjectEntity header;
    private PropertyObjectEntity footer;
    private ClassViewType viewType;
    private String customRenderFunction;
    private String select; // SELECT / NOSELECT, apart from the render function (PropertyDrawEntity.setSelect)
    private String customEditorFunction;
    private GroupObjectEntity toDraw;
    private OrderedMap<String, LocalizedString> contextMenuBindings;
    private Map<KeyStroke, String> keyBindings;
    private Map<String, ActionObjectEntity> eventActions;
    private List<Pair<ActionObjectEntity, Boolean>> formChangeEventActions;
    private String eventId;
    private String integrationSID;
    private Boolean fixedOrder;
    private Boolean descending;
    private Boolean filter;
    private Boolean pivotColumn;
    private Boolean pivotRow;
    private Boolean pivotMeasure;
    private Boolean sticky;
    private Boolean sync;
    private PropertyObjectEntity propertyCustomOptions;

    // for pivoting
    public String formula;
    public ImList<PropertyDrawEntity> formulaOperands;

    public PropertyGroupType aggrFunc;

    public ImList<PropertyObjectEntity> lastAggrColumns;
    public Boolean lastAggrDesc;

    public ImList<PropertyObjectEntity> pivotOrderColumns;
    public Boolean pivotOrderDesc;

    private PropertyDrawEntity quickFilterPropertyDraw;
    private String neighbourPropertyText;

    private ComplexLocation<PropertyDrawEntity> location;

    private FormSessionScope formSessionScope;

    // NOCUSTOM: the platform's standard view, so a custom view above the property places it rather than drawing it
    private String custom; // the property's custom it gives: Custom.NOCUSTOM

    //integration options
    private Boolean attr;
    private String groupName;
    private Boolean extNull;

    public void setAggrFunc(PropertyGroupType aggrFunc) {
        this.aggrFunc = aggrFunc;
    }

    public void setLastAggr(List<PropertyObjectEntity> lastAggrColumns, boolean lastAggrDesc) {
        this.lastAggrColumns = ListFact.fromJavaList(lastAggrColumns);
        this.lastAggrDesc = lastAggrDesc;
    }

    public void setPivotOrder(List<PropertyObjectEntity> pivotOrderColumns, boolean pivotOrderDesc) {
        this.pivotOrderColumns = ListFact.fromJavaList(pivotOrderColumns);
        this.pivotOrderDesc = pivotOrderDesc;
    }

    public void setFormula(String formula, List<PropertyDrawEntity> formulaOperands) {
        this.formula = formula;
        this.formulaOperands = ListFact.fromJavaList(formulaOperands);
    }

    public FormSessionScope getFormSessionScope() {
        return formSessionScope;
    }

    public void setFormSessionScope(FormSessionScope formSessionScope) {
        this.formSessionScope = formSessionScope;
    }

    private Boolean applyChange;
    public Boolean getApplyChange() {
        return applyChange;
    }
    public void setApplyChange(Boolean applyChange) {
        this.applyChange = applyChange;
    }

    public Boolean getSelector() {
        return isSelector;
    }

    public void setSelector(Boolean selector) {
        isSelector = selector;
    }

    public PropertyEditType getEditType() {
        return editType;
    }

    public void setEditType(PropertyEditType editType) {
        this.editType = editType;
    }

    public Columns getColumns() {
        return columns;
    }

    public void setColumns(Columns columns) {
        this.columns = columns;
    }

    public void setColumns(String columnsName, List<GroupObjectEntity> columns) {
        this.columns = new Columns(columnsName, columns);
    }

    public PropertyObjectEntity getShowIf() {
        return showIf;
    }

    public void setShowIf(PropertyObjectEntity showIf) {
        this.showIf = showIf;
    }

    public PropertyObjectEntity getDisableIf() {
        return disableIf;
    }

    public void setDisableIf(PropertyObjectEntity disableIf) {
        this.disableIf = disableIf;
    }

    public PropertyObjectEntity getReadOnlyIf() {
        return readOnlyIf;
    }

    public void setReadOnlyIf(PropertyObjectEntity readOnlyIf) {
        this.readOnlyIf = readOnlyIf;
    }

    public PropertyObjectEntity getValueElementClass() {
        return valueElementClass;
    }

    public void setValueElementClass(PropertyObjectEntity valueElementClass) {
        this.valueElementClass = valueElementClass;
    }

    public PropertyObjectEntity getBackground() {
        return background;
    }

    public void setBackground(PropertyObjectEntity background) {
        this.background = background;
    }

    public PropertyObjectEntity getForeground() {
        return foreground;
    }

    public void setForeground(PropertyObjectEntity foreground) {
        this.foreground = foreground;
    }

    public PropertyObjectEntity getImage() {
        return image;
    }

    public String getAppImage() {
        return appImage;
    }

    public void setImage(Object literal, PropertyObjectEntity property) {
        if(literal instanceof LocalizedString)
            setAppImage((((LocalizedString) literal).getSourceString()));
        else if(literal instanceof String) {
            assert literal.equals(AppServerImage.NULL);
            setAppImage((String) literal);
        } else if(property != null)
            setImage(property);
        else
            setAppImage(AppServerImage.AUTO);
    }

    public void setAppImage(String image) {
        this.appImage = image;
    }

    public void setImage(PropertyObjectEntity image) {
        this.image = image;
    }

    public PropertyObjectEntity getHeader() {
        return header;
    }

    public void setHeader(PropertyObjectEntity header) {
        this.header = header;
    }

    public PropertyObjectEntity getFooter() {
        return footer;
    }

    public void setFooter(PropertyObjectEntity footer) {
        this.footer = footer;
    }

    public ClassViewType getViewType() {
        return viewType;
    }

    public void setViewType(ClassViewType viewType) {
        this.viewType = viewType;
    }
    
    public String getCustomRenderFunction() {
        return customRenderFunction;
    }
    
    public void setCustomRenderFunction(String customRenderFunction) {
        this.customRenderFunction = customRenderFunction;
    }

    public String getSelect() {
        return select;
    }

    public void setSelect(String select) {
        this.select = select;
    }

    public void setCustomEditorFunction(String customEditorFunction) {
        this.customEditorFunction = customEditorFunction;
    }

    public String getCustomEditorFunction() {
        return customEditorFunction;
    }

    public void setToDraw(GroupObjectEntity toDraw) {
        this.toDraw = toDraw;
    }

    public GroupObjectEntity getToDraw() {
        return toDraw;
    }

    public Boolean getHintNoUpdate() {
        return hintNoUpdate;
    }

    public void setHintNoUpdate(Boolean hintNoUpdate) {
        this.hintNoUpdate = hintNoUpdate;
    }

    public Boolean getHintTable() {
        return hintTable;
    }

    public void setHintTable(Boolean hintTable) {
        this.hintTable = hintTable;
    }

    public Boolean getOptimisticAsync() {
        return optimisticAsync;
    }

    public void setOptimisticAsync(Boolean optimisticAsync) {
        this.optimisticAsync = optimisticAsync;
    }

    public void addEventAction(String actionSID, ActionObjectEntity action) {
        addEventAction(action, actionSID, null, null, null);
    }

    public void addEventAction(ActionObjectEntity action, String actionType, Boolean before, LocalizedString contextMenuCaption, String keyPress) {
        addEventAction(new ActionOrPropertySettings.EditEvent(action, actionType, before, contextMenuCaption, keyPress));
    }

    public void addEventAction(ActionOrPropertySettings.EditEvent editEvent) {
        ActionObjectEntity action = (ActionObjectEntity) editEvent.action;
        if (action != null) {
            if (editEvent.isContextMenu()) {
                Action property = (Action) action.property;
                addEventAction(property.getSID(), action);
                addContextMenuBinding(property.getSID(), getContextMenuCaption(editEvent.contextMenuCaption, property));
            } else if (editEvent.isKeyPress()) {
                String propertySID = action.property.getSID();
                addEventAction(propertySID, action);
                addKeyBinding(editEvent.keyPress, propertySID);
            } else if(editEvent.before != null) {
                if(formChangeEventActions == null) {
                    formChangeEventActions = new ArrayList<>();
                }
                formChangeEventActions.add(Pair.create(action, editEvent.before));
            } else {
                if (eventActions == null) {
                    eventActions = new HashMap<>();
                }
                eventActions.put(editEvent.actionType, action);
            }
        }
    }

    public void addContextMenuBinding(String actionSID, LocalizedString caption) {
        if (contextMenuBindings == null) {
            contextMenuBindings = new OrderedMap<>();
        }
        contextMenuBindings.put(actionSID, caption);
    }

    public static LocalizedString getContextMenuCaption(LocalizedString caption, Action property) {
        if (caption == null || isRedundantString(caption.getSourceString())) {
            caption = property.caption;
        }
        if (caption == null || isRedundantString(caption.getSourceString())) {
            caption = LocalizedString.create(property.getSID());
        }
        return caption;
    }

    public OrderedMap<String, LocalizedString> getContextMenuBindings() {
        return contextMenuBindings;
    }

    public void setContextMenuBindings(OrderedMap<String, LocalizedString> contextMenuBindings) {
        this.contextMenuBindings = contextMenuBindings;
    }

    public void addKeyBinding(KeyStroke key, String actionSID) {
        if (keyBindings == null) {
            keyBindings = new HashMap<>();
        }
        keyBindings.put(key, actionSID);
    }

    public Map<KeyStroke, String> getKeyBindings() {
        return keyBindings;
    }

    public void setKeyBindings(Map<KeyStroke, String> keyBindings) {
        this.keyBindings = keyBindings;
    }

    public Map<String, ActionObjectEntity> getEventActions() {
        return eventActions;
    }

    public void setEventActions(Map<String, ActionObjectEntity> eventActions) {
        this.eventActions = eventActions;
    }

    public List<Pair<ActionObjectEntity, Boolean>> getFormChangeEventActions() {
        return formChangeEventActions;
    }

    public void setFormChangeEventActions(List<Pair<ActionObjectEntity, Boolean>> formChangeEventActions) {
        this.formChangeEventActions = formChangeEventActions;
    }

    public void setLocation(ComplexLocation<PropertyDrawEntity> location, String propText) {
        this.location = location;
        this.neighbourPropertyText = propText;
    }

    public String getNeighbourPropertyText() {
        return neighbourPropertyText;
    }

    public PropertyDrawEntity getQuickFilterPropertyDraw() {
        return quickFilterPropertyDraw;
    }

    public void setQuickFilterPropertyDraw(PropertyDrawEntity quickFilterPropertyDraw) {
        this.quickFilterPropertyDraw = quickFilterPropertyDraw;
    }

    public ComplexLocation<PropertyDrawEntity> getLocation() {
        return location;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getIntegrationSID() {
        return integrationSID;
    }

    public void setIntegrationSID(String integrationSID) {
        this.integrationSID = integrationSID;
    }

    public String getCustom() {
        return custom;
    }

    public void setCustom(String custom) {
        this.custom = custom;
    }

    public Boolean getAttr() {
        return attr;
    }

    public void setAttr(Boolean attr) {
        this.attr = attr;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public Boolean getExtNull() {
        return extNull;
    }

    public void setExtNull(Boolean extNull) {
        this.extNull = extNull;
    }


    public Boolean getFixedOrder() {
        return fixedOrder;
    }

    public void setFixedOrder(Boolean fixedOrder) {
        this.fixedOrder = fixedOrder;
    }

    public Boolean getDescending() {
        return descending;
    }

    public void setDescending(Boolean descending) {
        this.descending = descending;
    }

    public Boolean getFilter() {
        return filter;
    }

    public void setFilter(Boolean filter) {
        this.filter = filter;
    }

    public Boolean getPivotColumn() {
        return pivotColumn;
    }

    public void setPivotColumn(Boolean pivotColumn) {
        this.pivotColumn = pivotColumn;
    }

    public Boolean getPivotRow() {
        return pivotRow;
    }

    public void setPivotRow(Boolean pivotRow) {
        this.pivotRow = pivotRow;
    }

    public Boolean getPivotMeasure() {
        return pivotMeasure;
    }

    public void setPivotMeasure(Boolean pivotMeasure) {
        this.pivotMeasure = pivotMeasure;
    }

    public Boolean getSticky() {
        return sticky;
    }

    public void setSticky(Boolean sticky) {
        this.sticky = sticky;
    }

    public Boolean getSync() {
        return sync;
    }

    public void setSync(Boolean sync) {
        this.sync = sync;
    }

    public void setPropertyCustomOptions(PropertyObjectEntity propertyCustomOptions) {
        this.propertyCustomOptions = propertyCustomOptions;
    }

    public PropertyObjectEntity getPropertyCustomOptions() {
        return propertyCustomOptions;
    }

    public FormPropertyOptions overrideWith(FormPropertyOptions overrides) {
        FormPropertyOptions merged = new FormPropertyOptions();

        merged.setFormSessionScope(nvl(overrides.getFormSessionScope(), formSessionScope));
        merged.setApplyChange(nvl(overrides.getApplyChange(), applyChange));
        merged.setEditType(nvl(overrides.getEditType(), editType));
        merged.setSelector(nvl(overrides.getSelector(), isSelector));
        merged.setHintNoUpdate(nvl(overrides.getHintNoUpdate(), hintNoUpdate));
        merged.setHintTable(nvl(overrides.getHintTable(), hintTable));
        merged.setOptimisticAsync(nvl(overrides.getOptimisticAsync(), optimisticAsync));
        merged.setColumns(nvl(overrides.getColumns(), columns));
        merged.setShowIf(nvl(overrides.getShowIf(), showIf));
        merged.setDisableIf(nvl(overrides.getDisableIf(), disableIf));
        merged.setReadOnlyIf(nvl(overrides.getReadOnlyIf(), readOnlyIf));
        merged.setValueElementClass(nvl(overrides.getValueElementClass(), valueElementClass));
        merged.setBackground(nvl(overrides.getBackground(), background));
        merged.setForeground(nvl(overrides.getForeground(), foreground));
        boolean overridesImage = overrides.getImage() != null || overrides.getAppImage() != null; // one option, IMAGE or NOIMAGE
        merged.setImage(overridesImage ? overrides.getImage() : image);
        merged.setAppImage(overridesImage ? overrides.getAppImage() : appImage);
        merged.setHeader(nvl(overrides.getHeader(), header));
        merged.setFooter(nvl(overrides.getFooter(), footer));
        merged.setViewType(nvl(overrides.getViewType(), viewType));
        merged.setCustomRenderFunction(nvl(overrides.getCustomRenderFunction(), customRenderFunction));
        merged.setSelect(nvl(overrides.getSelect(), select));
        merged.setCustomEditorFunction(nvl(overrides.getCustomEditorFunction(), customEditorFunction));
        merged.setToDraw(nvl(overrides.getToDraw(), toDraw));
        merged.setEventActions(nullMerge(overrides.getEventActions(), eventActions));
        merged.setFormChangeEventActions(nullMergeList(overrides.getFormChangeEventActions(), formChangeEventActions));
        merged.setContextMenuBindings(nullMerge(overrides.getContextMenuBindings(), contextMenuBindings));
        merged.setKeyBindings(nullMerge(overrides.getKeyBindings(), keyBindings));
        merged.setEventId(nvl(overrides.getEventId(), eventId));
        merged.setIntegrationSID(nvl(overrides.getIntegrationSID(), integrationSID));

        merged.formula = nvl(overrides.formula, formula);
        merged.formulaOperands = nvl(overrides.formulaOperands, formulaOperands);
        merged.aggrFunc = nvl(overrides.aggrFunc, aggrFunc);
        merged.lastAggrColumns = nvl(overrides.lastAggrColumns, lastAggrColumns);
        merged.lastAggrDesc = nvl(overrides.lastAggrDesc, lastAggrDesc);
        merged.pivotOrderColumns = nvl(overrides.pivotOrderColumns, pivotOrderColumns);
        merged.pivotOrderDesc = nvl(overrides.pivotOrderDesc, pivotOrderDesc);

        merged.setQuickFilterPropertyDraw(nvl(overrides.getQuickFilterPropertyDraw(), quickFilterPropertyDraw));

        // NOCUSTOM wins over CUSTOM given beside it (applyPropertyOptions), not over one that overrides it
        boolean overridesCustom = overrides.getCustomRenderFunction() != null || overrides.getCustomEditorFunction() != null;
        merged.setCustom(overridesCustom ? overrides.getCustom() : nvl(overrides.getCustom(), custom));
        merged.setAttr(nvl(overrides.getAttr(), attr));
        merged.setGroupName(nvl(overrides.getGroupName(), groupName));
        merged.setExtNull(nvl(overrides.getExtNull(), extNull));

        // ORDER is overridden with its kind, the user one when neither USER nor FIXED is named
        merged.setFixedOrder(overrides.getDescending() != null ? overrides.getFixedOrder() : fixedOrder);
        merged.setDescending(nvl(overrides.getDescending(), descending));
        merged.setFilter(nvl(overrides.getFilter(), filter));

        merged.setPivotColumn(nvl(overrides.getPivotColumn(), pivotColumn));
        merged.setPivotRow(nvl(overrides.getPivotRow(), pivotRow));
        merged.setPivotMeasure(nvl(overrides.getPivotMeasure(), pivotMeasure));

        merged.setSticky(nvl(overrides.getSticky(), sticky));
        merged.setSync(nvl(overrides.getSync(), sync));

        merged.setPropertyCustomOptions(nvl(overrides.getPropertyCustomOptions(), propertyCustomOptions));

        return merged;
    }

    public static class Columns {
        public final String columnsName;
        public final List<GroupObjectEntity> columns;

        public Columns(String columnsName, List<GroupObjectEntity> columns) {
            this.columnsName = columnsName;
            this.columns = columns;
        }
    }
}
