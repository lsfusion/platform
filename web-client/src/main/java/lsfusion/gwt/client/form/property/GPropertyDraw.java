package lsfusion.gwt.client.form.property;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.Event;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.*;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.GFlexAlignment;
import lsfusion.gwt.client.base.view.ReactRoot;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.classes.*;
import lsfusion.gwt.client.classes.data.*;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.design.GFontMetrics;
import lsfusion.gwt.client.form.design.view.CaptionWidget;
import lsfusion.gwt.client.form.design.view.ReactCellRenderer;
import lsfusion.gwt.client.form.event.*;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.object.GObject;
import lsfusion.gwt.client.form.property.async.*;
import lsfusion.gwt.client.form.property.cell.GEditBindingMap;
import lsfusion.gwt.client.form.property.cell.classes.view.InputBasedCellRenderer;
import lsfusion.gwt.client.form.property.cell.controller.ExecuteEditContext;
import lsfusion.gwt.client.form.property.cell.view.*;
import lsfusion.gwt.client.form.view.Column;
import lsfusion.gwt.client.form.property.panel.view.ActionOrPropertyValueController;
import lsfusion.gwt.client.form.property.panel.view.PanelRenderer;
import lsfusion.gwt.client.view.MainFrame;
import lsfusion.interop.action.ServerResponse;

import java.io.Serializable;
import java.text.ParseException;
import java.util.*;
import java.util.function.BiConsumer;

import static com.google.gwt.dom.client.BrowserEvents.KEYDOWN;
import static lsfusion.gwt.client.base.GwtClientUtils.*;
import static lsfusion.gwt.client.form.event.GKeyStroke.*;

public class GPropertyDraw extends GComponent implements GPropertyReader, GPropertyDrawOrPivotColumn, Serializable {
    public String namespace;

    public String caption;
    public String captionElementClass;
    public String footerElementClass;
    public AppStaticImage appImage;

    public String canonicalName;
    public String propertyFormName;
    public String integrationSID;
    
    public String customRenderFunction;
    public boolean customCanBeRenderedInTD;
    public boolean customNeedPlaceholder;
    public boolean customNeedReadonly;
    public boolean customNeedDefaultValue;
    // its selection, null where it is none: what a React view that draws it projects and changes it as
    // (GReactFormData.ReactPropertyEntry)
    public GSelect select;

    public boolean wrap;
    public boolean wrapWordBreak;
    public boolean collapse;
    public boolean ellipsis;

    public boolean captionWrap;
    public boolean captionWrapWordBreak;
    public boolean captionCollapse;
    public boolean captionEllipsis;

    public boolean clearText;
    public boolean notSelectAll;
    public String tableName;
    public String[] interfacesCaptions;
    public GClass[] interfacesTypes;
    public String script;
    public String creationPath;
    public String path;
    public String formPath;

    public Map<String, ContextMenuDebugInfo> contextMenuDebugInfoMap;

    public GGroupObject groupObject;
    public String columnsName;
    public ArrayList<GGroupObject> columnGroupObjects;

    public Boolean inline;

    public boolean isList;
    // whether the form gives it a view of its own, the platform's - the standard one (NOCUSTOM) or a CUSTOM render
    // function (PropertyDrawEntity.hasExplicitCustom): what a React component of its group's CUSTOM does not draw but
    // places, in each row (GReactFormData.GroupViewState) - where a view of the form draws the rows, the server says it
    // (isPlatformDrawnPerRow)
    public boolean explicitCustom;

    public boolean isPlatformDrawnPerRow() {
        return isPlatformDrawn() && isList;
    }

    public GType getCellType() {
        return cellType;
    }

    public GType getValueType() {
        return valueType;
    }

    public GType getRenderType(RendererType type) {
        if(type == RendererType.CELL)
            return getCellType();
        else if(type == RendererType.FOOTER)
            return footerType;
        else
            return getValueType();
    }
    public GType getPasteType() {
        return getValueType();
    }

    public GType cellType;
    public GType valueType;
    public boolean differentValue;
    public GType footerType;
    public boolean differentFooter;

    public GClass returnClass;
    // the class of its value as the language spells it, an action's none
    public String valueClassName;

    public String tag;
    public String footerTag;
    public GInputType inputType;
    public String valueElementClass;
    public boolean toolbar;
    public boolean toolbarActions;

    public GDataType externalChangeType;
    public Map<String, GAsyncEventExec> asyncExecMap;

    public GDataType getExternalChangeType() {
        return externalChangeType;
    }
    // ... of a value pasted: none - the paste type - for a selection with no explicit change, whose change takes its
    // options, while a value pasted changes the property's own value (PropertyDrawEntity.getEventActionOrProperty)
    public GDataType getPasteChangeType() {
        return select != null && !select.changeValue ? null : externalChangeType;
    }

    // its column beside a column of another property - a quick filter's beside the current cell's, a FILTER's beside the
    // column a new condition starts on: that column's key where both are grouped in the same COLUMNS, else none - the
    // column of the current objects of its column groups (EMPTY)
    public GGroupObjectValue getColumnKeyBeside(GPropertyDraw property, GGroupObjectValue columnKey) {
        return columnGroupObjects != null && property != null && columnGroupObjects.equals(property.columnGroupObjects) ? columnKey : GGroupObjectValue.EMPTY;
    }

    public boolean hasColumnGroupObjects() {
        return columnGroupObjects != null && !columnGroupObjects.isEmpty();
    }

    // the key of a column of it as the page shows it (lsfusion-column) - of a property grouped in COLUMNS, none of any other
    public String getColumnKeyString(GGroupObjectValue columnKey, GFormObjects form) {
        return hasColumnGroupObjects() && columnKey != null ? columnKey.toKeyString(form) : null;
    }

    // the component that draws its values: the one that draws its group's rows (GGroupObject.getDrawComponent) where it
    // is shown in them, else itself (mirrors FormEntity.getDrawComponent)
    public GComponent getDrawComponent() {
        return isList ? groupObject.getDrawComponent() : this;
    }

    public GType getFilterBaseType() {
        GType filterType = getRenderType(RendererType.FILTER);
        return getDefaultCompare().escapeSeparator() ? filterType.getFilterMatchType() : filterType;
    }

    public GDataType getChangeType() {
        GAsyncEventExec asyncExec = getAsyncEventExec(ServerResponse.CHANGE);
        return asyncExec instanceof GAsyncInput ? ((GAsyncInput) asyncExec).changeType : null;
    }

    public GInputList getInputList() {
        GAsyncEventExec asyncExec = getAsyncEventExec(ServerResponse.CHANGE);
        return asyncExec instanceof GAsyncInput ? ((GAsyncInput) asyncExec).inputList : null;
    }

    public GInputListAction[] getInputListActions() {
        GAsyncEventExec asyncExec = getAsyncEventExec(ServerResponse.CHANGE);
        return asyncExec instanceof GAsyncInput ? ((GAsyncInput) asyncExec).inputListActions : null;
    }

    // the column groups its columns are keyed by: those in a grid, as on the server
    // (PropertyDrawInstance.getColumnGroupObjectsInGrid) - one in a panel has no rows, so its object is in no column's key,
    // as getColumnKeys finds no rows of it
    public List<GGroupObject> getColumnGroupObjectsInGrid() {
        List<GGroupObject> inGrid = new ArrayList<>();
        if (columnGroupObjects != null)
            for (GGroupObject columnGroupObject : columnGroupObjects)
                if (columnGroupObject.viewType.isList())
                    inGrid.add(columnGroupObject);
        return inGrid;
    }
    // ... and the objects its columns' keys hold, which a call names a column by the values of, as a row's
    // (GGroupObjectValue.readObjectValues): those of each of these groups
    public List<GObject> getColumnObjects() {
        List<GObject> objects = new ArrayList<>();
        for (GGroupObject columnGroupObject : getColumnGroupObjectsInGrid())
            objects.addAll(columnGroupObject.objects);
        return objects;
    }

    // ... and the key of the column a full key names: of these groups' objects
    public GGroupObjectValue filterColumnKeys(GGroupObjectValue fullCurrentKey) {
        return fullCurrentKey.filter(getColumnGroupObjectsInGrid());
    }

    // ... and the key of its CELL a key names: its ROW's, asked of its group - a grid's own objects, a tree's whole path
    // (GGroupObject.getRowKey) -, else the row given, with its column's; null where the key holds no row of it and none
    // is given, or no column of it
    public GGroupObjectValue getCellKey(GGroupObjectValue fullCurrentKey, GGroupObjectValue currentRowKey) {
        GGroupObjectValue rowKey = groupObject.getRowKey(fullCurrentKey);
        if (rowKey == null)
            rowKey = currentRowKey;
        GGroupObjectValue columnKey = filterColumnKeys(fullCurrentKey);
        return rowKey == null || columnKey == null ? null : GGroupObjectValue.getFullKey(rowKey, columnKey);
    }

    // each of its column groups with its own objects of a column (GGroupObject.getRowKey), which a column made current
    // makes current too (GGridTable.updateRowColumn) - of a group the column's key carries: a column group in PANEL view
    // gives the columns no key, its current object being every column's
    public void forColumnGroupRows(GGroupObjectValue columnKey, BiConsumer<GGroupObject, GGroupObjectValue> row) {
        if (columnGroupObjects != null)
            for (GGroupObject columnGroup : columnGroupObjects) {
                GGroupObjectValue rowKey = columnGroup.getRowKey(columnKey);
                if (rowKey != null)
                    row.accept(columnGroup, rowKey);
            }
    }

    public Boolean loadingReplaceImage;
    public boolean isLoadingReplaceImage() {
        if(loadingReplaceImage != null)
            return loadingReplaceImage;

        return !hasDynamicImage(); // move to server afterwards
    }

    public static class QuickAccessAction implements CellRenderer.ToolbarAction {
        public final BaseStaticImage action;
        public final GKeyStroke keyStroke;
        public final int index;
        public final boolean hover;

        @Override
        public boolean isHover() {
            return hover;
        }

        @Override
        public GKeyStroke getKeyStroke() {
            return keyStroke;
        }

        @Override
        public BaseStaticImage getImage() {
            return action;
        }

        @Override
        public void setOnPressed(Element actionImgElement, UpdateContext updateContext) {
            setToolbarAction(actionImgElement, index);
//            setToolbarAction(actionImgElement, () -> updateContext.executeContextAction(index));
        }

        @Override
        public boolean matches(CellRenderer.ToolbarAction action) {
            if(!(action instanceof QuickAccessAction))
                return false;

            return isHover() == action.isHover() && index == ((QuickAccessAction) action).index;
        }

        public QuickAccessAction(BaseStaticImage action, GKeyStroke keyStroke, int index, boolean hover) {
            this.action = action;
            this.keyStroke = keyStroke;
            this.index = index;
            this.hover = hover;
        }
    }

    private transient QuickAccessAction[] quickAccessSelectedFocusedActions;
    private transient QuickAccessAction[] quickAccessSelectedActions;
    private transient QuickAccessAction[] quickAccessActions;
    // manual caching
    public QuickAccessAction[] getQuickAccessActions(boolean isSelected, boolean isFocused) {
        if(isSelected) {
            if(isFocused) {
                if (quickAccessSelectedFocusedActions == null) {
                    quickAccessSelectedFocusedActions = calculateQuickAccessActions(true, true);
                }
                return quickAccessSelectedFocusedActions;
            }
            if (quickAccessSelectedActions == null) {
                quickAccessSelectedActions = calculateQuickAccessActions(true, false);
            }
            return quickAccessSelectedActions;
        }

        if(quickAccessActions == null) {
            quickAccessActions = calculateQuickAccessActions(false, false);
        }
        return quickAccessActions;
    }

    private QuickAccessAction[] calculateQuickAccessActions(boolean isSelected, boolean isFocused) {
        GInputListAction[] inputListActions = getInputListActions();

        List<QuickAccessAction> actions = new ArrayList<>();
        if(inputListActions != null) {
            for (int i = 0; i < inputListActions.length; i++) {
                List<GQuickAccess> quickAccessList = inputListActions[i].quickAccessList;

                boolean enable = false;
                boolean hover = true;
                for (GQuickAccess quickAccess : quickAccessList) {
                    switch (quickAccess.mode) {
                        case ALL:
                            enable = true;
                            if (!quickAccess.hover) {
                                hover = false;
                            }
                            break;
                        case SELECTED:
                            if (isSelected) {
                                enable = true;
                                if (!quickAccess.hover) {
                                    hover = false;
                                }
                            }
                            break;
                        case FOCUSED:
                            if (isSelected && isFocused) {
                                enable = true;
                                if (!quickAccess.hover) {
                                    hover = false;
                                }
                            }
                    }
                }

                GInputListAction action = inputListActions[i];
                if (enable) {
                    actions.add(new QuickAccessAction(action.action, action.keyStroke, action.index, hover));
                }
            }
        }
        return actions.toArray(new QuickAccessAction[0]);
    }

    public GAsyncEventExec getAsyncEventExec(String actionSID) {
        return asyncExecMap.get(actionSID);
    }

    public boolean ignoreHasHeaders;

    public boolean askConfirm;
    public String askConfirmMessage;

    public boolean hasEditObjectAction;
    public boolean hasChangeAction; // programmatic or user
    public boolean hasUserChangeAction; // programmatic or user

    public boolean hasExternalChangeActionForRendering(RendererType rendererType) {
        return canUseChangeValueForRendering(externalChangeType, rendererType);
    }
    // ... and what a cell shows until the answer to its change to the value (WYSIWYG): the value, where the change writes
    // the value shown - else, a custom action or an unbound input, the value it has (UNDEFINED), the cell loading, as
    // one with no value does
    public PValue getExternalChangeRenderValue(PValue value, RendererType rendererType) {
        return hasExternalChangeActionForRendering(rendererType) ? value : PValue.UNDEFINED;
    }

    public boolean disableInputList;

    public GEditBindingMap editBindingMap;

    public boolean hasDynamicImage;
    public boolean hasDynamicCaption;
    public Boolean focusable;
    public boolean checkEquals;
    public GPropertyEditType editType = GPropertyEditType.EDITABLE;
    public String defaultValue;

    public boolean echoSymbols;
    public boolean noSort;
    public GCompare defaultCompare;

    public GCompare getDefaultCompare() {
        return defaultCompare != null ? defaultCompare : GCompare.EQUALS;
    }

    public GCompare[] getFilterCompares() {
        return getRenderType(RendererType.FILTER).getFilterCompares();
    }

    public boolean hasStaticImage() {
        assert isAction();
        return appImage != null;
    }
    public boolean hasDynamicImage() {
        return hasDynamicImage;
    }
    public boolean hasDynamicCaption() {
        return hasDynamicCaption;
    }

    public ArrayList<GInputBindingEvent> bindingEvents = new ArrayList<>();
    public boolean showChangeKey;
    public boolean showChangeMouse;

    public boolean hasKeyBinding() {
        for(GInputBindingEvent bindingEvent : bindingEvents)
            if(bindingEvent.inputEvent instanceof GKeyInputEvent)
                return true;
        return false;
    }
    public String getKeyBindingText() {
        assert hasKeyBinding();
        String result = "";
        for(GInputBindingEvent bindingEvent : bindingEvents)
            if(bindingEvent.inputEvent instanceof GKeyInputEvent) {
                result = (result.isEmpty() ? "" : result + ",") + ((GKeyInputEvent) bindingEvent.inputEvent).keyStroke;
            }
        return result;
    }

    public String getKeyBindingText(GInputBindingEvent changeKey) {
        return ((GKeyInputEvent) changeKey.inputEvent).keyStroke.toString();
    }

    public boolean hasMouseBinding() {
        for(GInputBindingEvent bindingEvent : bindingEvents)
            if(bindingEvent.inputEvent instanceof GMouseInputEvent)
                return true;
        return false;
    }
    public String getMouseBindingText() {
        assert hasMouseBinding();
        String result = "";
        for(GInputBindingEvent bindingEvent : bindingEvents)
            if(bindingEvent.inputEvent instanceof GMouseInputEvent) {
                result = (result.isEmpty() ? "" : result + ",") + ((GMouseInputEvent) bindingEvent.inputEvent).mouseEvent;
            }
        return result;
    }

    public String getMouseBindingText(GInputBindingEvent changeMouse) {
        return ((GMouseInputEvent) changeMouse.inputEvent).mouseEvent;
    }

    public boolean drawAsync;

    public GCaptionReader captionReader;
    public GLoadingReader loadingReader;
    public GPendingReader pendingReader;
    public GShowIfReader showIfReader;
    public GFooterReader footerReader;
    public GReadOnlyReader readOnlyReader;
    public GGridElementClassReader gridElementClassReader;
    public GValueElementClassReader valueElementClassReader;

    public GExtraPropReader captionElementClassReader;
    public GExtraPropReader footerElementClassReader;
    public GExtraPropReader fontReader;
    public GBackgroundReader backgroundReader;
    public GForegroundReader foregroundReader;
    public GImageReader imageReader;

    public GCommentReader commentReader;
    public GExtraPropReader commentElementClassReader;
    public GExtraPropReader placeholderReader;
    public GExtraPropReader patternReader;
    public GExtraPropReader regexpReader;
    public GExtraPropReader regexpMessageReader;
    public GExtraPropReader tooltipReader;
    public GExtraPropReader valueTooltipReader;
    public GExtraPropReader propertyCustomOptionsReader;
    public GExtraPropReader changeKeyReader;
    public GExtraPropReader changeMouseReader;
    public GExtraPropReader defaultValueReader;

    // all of this draw's semantic display readers, projected onto its object for react-owned properties; native DOM/CSS
    // presentation (element classes and font) stays owned by the native renderers and is deliberately not projected.
    // declares its own attribute field name + converter (getAttributeField / getAttributeConverter), so GReactFormData iterates generically.
    // (showIf/changeKey/changeMouse are NOT presentation and are omitted; entries may be null and are skipped. Nor is
    // the loading reader: whether a cell is loading is its entry's to say (GReactFormData.ReactPropertyEntry.isLoading),
    // as it is a platform's cell's (ActionOrPropertyValue.isLoading)). Nor, of a property grouped in COLUMNS, whether
    // its values are held back: the server sends it once for all its columns, at the empty key, so its entry says it
    // (GReactFormData.ReactPropertyEntry.emitHeldBack, GFormState.writeColumns), not a column)
    public GPropertyReader[] getPresentationReaders() {
        return new GPropertyReader[] {
                captionReader, readOnlyReader, backgroundReader, foregroundReader, imageReader, footerReader,
                commentReader, placeholderReader, patternReader, regexpReader,
                regexpMessageReader, tooltipReader, valueTooltipReader, propertyCustomOptionsReader, defaultValueReader,
                hasColumnGroupObjects() ? null : pendingReader
        };
    }

    @Override
    public GPropertyReader getCaptionReader() {
        return captionReader;
    }
    @Override
    public GPropertyReader getImageReader() {
        return imageReader; // every property has one (ClientPropertyDraw): a static image is read through it too
    }
    @Override
    public String getStaticCaption() {
        return caption;
    }
    @Override
    public BaseImage getStaticImage() {
        return appImage;
    }

    // for pivoting
    public String formula;
    public ArrayList<GPropertyDraw> formulaOperands;

    public String aggrFunc;
    public ArrayList<GOrderReader> lastReaders;
    public boolean lastAggrDesc;
    public ArrayList<GOrderReader> pivotOrderReaders;
    public boolean pivotOrderDesc;

    public GPropertyDraw quickFilterProperty;

    public int charWidth;
    public int charHeight;

    public int valueWidth;
    public int valueHeight;

    public int captionWidth;
    public int captionHeight;
    public int captionCharHeight;

    public Boolean resizeShrink;

    public boolean panelColumnVertical;
    public boolean panelCustom;

    public GFlexAlignment valueAlignmentHorz;
    public GFlexAlignment valueAlignmentVert;

    public boolean highlightDuplicateValue;

    public String valueOverflowHorz;
    public String valueOverflowVert;

    public boolean valueShrinkHorz;
    public boolean valueShrinkVert;

    public String comment;
    public String commentElementClass;
    public boolean panelCommentVertical;
    public boolean panelCommentFirst;
    public GFlexAlignment panelCommentAlignment;

    public String placeholder;

    public String pattern;
    public String userPattern;

    public String regexp;
    public String regexpMessage;

    public String tooltip;
    public String valueTooltip;

    public String eventID;
    public Boolean changeOnSingleClick;

    public boolean hide;
    public boolean remove;

    private transient CellRenderer cellRenderer;
    private transient CellRenderer valueRenderer;
    private transient CellRenderer footerRenderer;

    public boolean notNull;

    public boolean sticky;

    public boolean hasActiveProperty;
    public boolean hasSelectProperty;

    public boolean hasFooter;

    private String changeOrGroupChange() {
        return changeOrGroupChange(false);
    }
    private String changeOrGroupChange(boolean noGroupChange) {
        return GEditBindingMap.changeOrGroupChange(!isList || noGroupChange);
    }

    private boolean isPanelDoubleClickChange(Event editEvent, ExecuteEditContext editContext) {
        return editContext.isPanel() && changeOnSingleClick != null && !changeOnSingleClick && GEditBindingMap.getToolbarAction(editEvent) == null;
    }

    public boolean isSuppressedPanelSingleClick(Event editEvent, ExecuteEditContext editContext) {
        return GMouseStroke.isChangeEvent(editEvent) && isPanelDoubleClickChange(editEvent, editContext);
    }

    // eventually gets to PropertyDrawEntity.getEventAction (which is symmetrical to this)
    public String getEventSID(Event editEvent, boolean isBinding, ExecuteEditContext editContext, Result<Integer> contextAction) {
        if(isBinding)
            return changeOrGroupChange(GKeyStroke.isKeyEvent(editEvent) && FormsController.isForceGroupChangeMode()); // if binding has alt in it, it doesn't mean that we want group change

        if (editBindingMap != null) { // property bindings
            String actionSID = editBindingMap.getEventSID(editEvent);
            if(actionSID != null)
                return actionSID;
        }

        Integer inputActionIndex = getKeyInputActionIndex(getInputListActions(), editEvent, false);
        if(inputActionIndex != null) {
            contextAction.set(inputActionIndex);
            return changeOrGroupChange();
        }

        if (isEditObjectEvent(editEvent, hasEditObjectAction, hasUserChangeAction, customRenderFunction != null)) // has to be before isChangeEvent, since also handles MOUSE CHANGE event
            return GEditBindingMap.EDIT_OBJECT;

        // a React component of the property draws the cell and changes it by its own calls (ReactCellRenderer), as a
        // React view does with what it draws: no event in the cell starts the platform's change of it - but the one on
        // a toolbar action, which the platform draws there itself
        if (editContext.getRendererType() == RendererType.CELL && isReactCustom() && GEditBindingMap.getToolbarAction(editEvent) == null)
            return null;

        // starting change on focus, or any key pressed when focus is on input
        Element editElement = editContext.getEditElement();
        InputElement inputElement = InputBasedCellRenderer.getInputEventTarget(editElement, editEvent);
        if (inputElement != null) {
            UpdateContext updateContext = editContext.getUpdateContext();

            GInputType inputType = InputBasedCellRenderer.getInputElementType(inputElement);
            if(inputType.isStretchText()) {
                if (DataGrid.FOCUSIN.equals(editEvent.getType()) && !FocusUtils.isSuppressOnFocusChange(inputElement))
                    return changeOrGroupChange();

                if (InputBasedCellRenderer.isInputKeyEvent(editEvent, updateContext, inputType.isMultilineText()))
                    return changeOrGroupChange(isCharAddKeyEvent(editEvent)); // we don't want shift + char to be considered as group change
            }

            if (!updateContext.isNavigateInput() && GKeyStroke.isKeyDownEvent(editEvent))
                if (editEvent.getShiftKey() && (isCharNavigateHorzKeyEvent(editEvent) || isCharNavigateVertKeyEvent(editEvent))) {
                    return changeOrGroupChange();
                }
        }

        if (GMouseStroke.isChangeEvent(editEvent)) {
            if (isSuppressedPanelSingleClick(editEvent, editContext))
                return null;

            contextAction.set((Integer) GEditBindingMap.getToolbarAction(editEvent));
            return changeOrGroupChange();
        }

        if (GMouseStroke.isDoubleChangeEvent(editEvent) && isPanelDoubleClickChange(editEvent, editContext))
            return changeOrGroupChange();

        if (GKeyStroke.isGroupChangeKeyEvent(editEvent))
            return GEditBindingMap.GROUP_CHANGE;

        GType changeType = getChangeType();
        if (isCharModifyKeyEvent(editEvent, changeType == null ? null : changeType.getEditEventFilter()) ||
                isDropEvent(editEvent) || isChangeAppendKeyEvent(editEvent))
            return changeOrGroupChange(isCharAddKeyEvent(editEvent)); // we don't want shift + char to be considered as group change

        return null;
    }

    public Integer getKeyInputActionIndex(GInputListAction[] actions, Event editEvent, boolean isEditing) {
        if (actions != null && KEYDOWN.equals(editEvent.getType())) {
            GKeyStroke keyStroke = null;
            for (GInputListAction action : actions) {
                if (action.keyStroke != null) {
                    if (keyStroke == null)
                        keyStroke = getKeyStroke(editEvent);
                    if (keyStroke.equals(action.keyStroke) && bindEditing(action.editingBindingMode, isEditing)) {
                        return action.index;
                    }
                }
            }
        }
        return null;
    }

    public Integer getDialogInputActionIndex(GInputListAction[] actions) {
        if (actions != null && (disableInputList || FormsController.isDialogMode())) {
            for (GInputListAction action : actions) {
                //addDialogInputAProp from server
                if (action.id != null && action.id.equals(AppStaticImage.INPUT_DIALOG)) {
                    return action.index;
                }
            }
        }
        return null;
    }

    private boolean bindEditing(GBindingMode bindEditing, boolean isEditing) {
        switch (bindEditing) {
            case AUTO:
            case ALL:
                return true;
            case NO:
                return !isEditing;
            case ONLY:
                return isEditing;
            case INPUT:
            default:
                throw new UnsupportedOperationException("Unsupported bindingMode " + bindEditing);
        }
    }

    public boolean isFilterChange(Event editEvent, Result<Boolean> contextAction) {
        return GEditBindingMap.isDefaultFilterChange(editEvent, contextAction, getRenderType(RendererType.FILTER).getEditEventFilter());
    }

    public GPropertyDraw(){}

    public PanelRenderer createPanelRenderer(GFormController form, ActionOrPropertyValueController controller, GGroupObjectValue columnKey, GGroupObjectValue rowKey, Result<CaptionWidget> captionContainer) {
        return getRenderType(RendererType.PANEL).createPanelRenderer(form, controller, this, columnKey, rowKey, captionContainer);
    }

    public boolean isAction() {
        return getValueType() instanceof GActionType;
    }

    // a filter is a comparison with this property's value, and an action has none - so the filters a client sends
    // leave a condition on one out (GFormController.getFilterDTOs)
    public boolean canBeFiltered() {
        return !isAction();
    }

    public boolean hideOrRemove() {
        return hide || remove;
    }

    public boolean isPanelBoolean() {
        return getRenderType(RendererType.PANEL) instanceof GLogicalType;
    }

    public CellRenderer getCellRenderer(RendererType rendererType) {
        if(rendererType == RendererType.FOOTER && differentFooter) {
            if (footerRenderer == null)
                footerRenderer = createCellRenderer(rendererType, true);
            return footerRenderer;
        } else if(rendererType == RendererType.CELL || !differentValue && !isReactCustom()) {
            if (cellRenderer == null) {
                cellRenderer = createCellRenderer(rendererType, false);
            }
            return cellRenderer;
        } else {
            if (valueRenderer == null)
                valueRenderer = createCellRenderer(rendererType, true);
            return valueRenderer;
        }
    }

    public boolean isCustom(RendererType rendererType) {
        return getCellRenderer(rendererType) instanceof CustomCellRenderer;
    }

    // whether a React root draws its custom (ReactCellRenderer): one draws a cell of the property and
    // nothing else that shows its value - a filter's, a pivot's -, being given the controller of a cell
    private boolean isReactCustom() {
        return ReactRoot.draws(customRenderFunction);
    }

    private CellRenderer createCellRenderer(RendererType rendererType, boolean noCustom) {
        if (customRenderFunction != null && !noCustom) // we don't want custom renderer if value type differs from the cell type
            return isReactCustom() ? new ReactCellRenderer(this) : new CustomCellRenderer(this, customRenderFunction);

        return getRenderType(rendererType).createCellRenderer(this);
    }

    public void setUserPattern(String userPattern) {
        this.userPattern = userPattern;
    }

    public PValue parsePaste(String s, GType parseType, String pattern) {
        if (s == null) {
            return null;
        }
        if(parseType == null)
            return null;
        try {
            return parseType.parseString(s, pattern);
        } catch (ParseException pe) {
            return null;
        }
    }

    public String formatCopy(PValue value, GType formatType, String pattern) {
        if (value == null) {
            return null;
        }
        return formatType.formatString(value, pattern);
    }

    public String getPattern() {
        return nvl(userPattern, pattern);
    }

    public boolean canUseChangeValueForRendering(GType type, RendererType rendererType) {
        GType renderType = getRenderType(rendererType);
        // compare against the render type's data type: an object property is rendered/changed as its LONG id (since
        // #1657), so getDataType normalizes its GObjectType to that long and the optimistic overlay matches
        return type != null && renderType.getDataType().getClass() == type.getClass() && !(renderType instanceof GJSONType) && !(renderType instanceof GFileType);
    }

    public String getPanelCaption(String caption, GInputBindingEvent changeKey, GInputBindingEvent changeMouse) { //сюды перадаваць dynamicEventCaption
        if(caption == null)
            return null;

        String keyEventCaption = changeKey != null ? getKeyBindingText(changeKey) : showChangeKey && hasKeyBinding() ? getKeyBindingText() : null;
        String mouseEventCaption = changeMouse != null ? getMouseBindingText(changeMouse) : showChangeMouse && hasMouseBinding() ? getMouseBindingText() : null;
        String eventCaption = getEventCaption(keyEventCaption, mouseEventCaption);
        return caption + (eventCaption != null ? " (" + eventCaption + ")" : "");
    }

    public String getNotEmptyCaption(String caption) {
        if (GwtSharedUtils.isRedundantString(caption)) {
            caption = propertyFormName;
//            return getMessages().propertyEmptyCaption();
        }
        return caption;
    }
    public String getNotEmptyCaption() {
        return getNotEmptyCaption(caption);
    }

    // its caption for a column: the dynamic one, where the server sends it - captions, the caption reader's values by
    // the column key -, trimmed (getDynamicCaption), else the design's
    public String getCaption(NativeHashMap<GGroupObjectValue, PValue> captions, GGroupObjectValue columnKey) {
        if (captions != null)
            return getDynamicCaption(captions.get(columnKey));

        return caption;
    }
    public static String getDynamicCaption(PValue captionObject) {
        String caption = PValue.getCaptionStringValue(captionObject);
        return caption != null ? caption.trim() : null;
    }
    // ... and a column of it as the filters take it: the column, with the caption it is shown with there, never empty
    public Pair<Column, String> getFilterColumn(GGroupObjectValue columnKey, String caption) {
        return new Pair<>(new Column(this, columnKey), getNotEmptyCaption(caption));
    }

    private static ClientMessages getMessages() {
        return ClientMessages.Instance.get();
    }
    
    public static final String TOOL_TIP_FORMAT =
            "<html><b>%s</b><br>%s";

    public static String getDetailedToolTipFormat() {
        return  createTooltipHorizontalSeparator() +
                "<b>" + getMessages().propertyTooltipCanonicalName() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipTable() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipObjects() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipSignature() + ":</b> %s (%s)<br>" +
                "<b>" + getMessages().propertyTooltipScript() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipPath() + ":</b> %s<a class='lsf-tooltip-path'></a> &ensp; <a class='lsf-tooltip-help'></a><br>" +
                createTooltipHorizontalSeparator() +
                "<b>" + getMessages().propertyTooltipFormPropertyName() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipFormPropertyDeclaration() + ":</b> %s<a class='lsf-form-property-declaration'></a> &ensp; <a class='lsf-tooltip-form-decl-help'></a>&ensp;" +
                "</html>";
    }  
    
    public static String getDetailedActionToolTipFormat() {
        return  createTooltipHorizontalSeparator() +
                "<b>sID:</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipObjects() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipScript() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipPath() + ":</b> %s<a class='lsf-tooltip-path'></a> &ensp; <a class='lsf-tooltip-help'></a><br>" +
                createTooltipHorizontalSeparator() +
                "<b>" + getMessages().propertyTooltipFormPropertyName() + ":</b> %s<br>" +
                "<b>" + getMessages().propertyTooltipFormPropertyDeclaration() + ":</b> %s<a class='lsf-form-property-declaration'></a> &ensp; <a class='lsf-tooltip-form-decl-help'></a>&ensp;" +
                "</html>";
    }

    public static String getChangeKeyToolTipFormat() {
        return createTooltipHorizontalSeparator() + "<b>" + getMessages().propertyTooltipHotkey() + ":</b> %s<br>";
    }
    public String getQuickActionTooltipText(GKeyStroke keyStroke) {
        return keyStroke != null ? ("<b>" + getMessages().propertyTooltipHotkey() + ":</b> " + keyStroke) : null;
    }

    public String getTooltip(String caption) {
        String propCaption = GwtSharedUtils.nullTrim(!GwtSharedUtils.isRedundantString(tooltip) ? tooltip : caption);

        String eventCaption = getEventCaption(hasKeyBinding() ? getKeyBindingText() : null, hasMouseBinding() ? getMouseBindingText() : null);
        String bindingText = eventCaption != null ? GwtSharedUtils.stringFormat(getChangeKeyToolTipFormat(), eventCaption) : "";

        if (!MainFrame.showDetailedInfo) {
            return propCaption.isEmpty() ? null : GwtSharedUtils.stringFormat(TOOL_TIP_FORMAT, propCaption, bindingText);
        } else {
            String ifaceObjects = GwtSharedUtils.toString(", ", interfacesCaptions);
            String scriptPath = creationPath != null ? creationPath : "";
            String scriptFormPath = formPath != null ? formPath : "";
            String script = this.script != null ? SafeHtmlUtils.htmlEscape(this.script).replaceAll("(\r\n|\n\r|\r|\n)", "<br/>") : "";

            if (isAction()) {
                return GwtSharedUtils.stringFormat(TOOL_TIP_FORMAT + getDetailedActionToolTipFormat(),
                        propCaption, bindingText, canonicalName, ifaceObjects, script, scriptPath, propertyFormName, scriptFormPath);
            } else {
                String tableName = this.tableName != null ? this.tableName : "&lt;none&gt;";
                String returnClass = this.returnClass != null ? this.returnClass.toString() : "";
                String ifaceClasses = GwtSharedUtils.toString(", ", interfacesTypes);

                return GwtSharedUtils.stringFormat(TOOL_TIP_FORMAT + getDetailedToolTipFormat(),
                        propCaption, bindingText, canonicalName, tableName, ifaceObjects, returnClass, ifaceClasses,
                        script, scriptPath, propertyFormName, scriptFormPath);
            }
        }
    }

    public GSize getImageWidth(GFont font) {
        assert isAction();
        return appImage != null ? appImage.getWidth(font) : null;
    }
    public GSize getImageHeight(GFont font) {
        assert isAction();
        return appImage != null ? appImage.getHeight(font) : null;
    }

    public Boolean isReadOnly() {
        return editType == GPropertyEditType.EDITABLE ? null : editType == GPropertyEditType.DISABLE;
    }

    public boolean isEditableNotNull(RenderContext renderContext) {
        return isEditableNotNull(renderContext.isPropertyReadOnly());
    }

    public boolean isEditableNotNull(UpdateContext updateContext) {
        return isEditableNotNull(updateContext.isPropertyReadOnly());
    }

    private boolean isEditableNotNull(Boolean isPropertyReadonly) {
        return notNull && isPropertyReadonly == null;
    }

    public String getTag(RendererType rendererType) {
        return rendererType == RendererType.FOOTER ? footerTag : tag;
    }
    public boolean isTagInput(RendererType rendererType) {
        String tag = getTag(rendererType);
        return tag != null && tag.equals("input");
    }

    public boolean isFlex() {
        return flex == -2 || super.isFlex();
    }
    public double getFlex(RendererType rendererType) {
        if (flex == -2) {
            return getValueWidth(null, true, false).getValueFlexSize();
        }
        return super.getFlex(rendererType);
    }

    public boolean isPanelCommentFirst() {
        return panelCommentFirst;
    }

    public GFlexAlignment getPanelValueAlignment() {
        return getRenderType(RendererType.PANEL) instanceof GLogicalType && isTagInput(RendererType.PANEL) ? GFlexAlignment.CENTER : GFlexAlignment.STRETCH; // we don't want to stretch input, since it's usually has fixed size
    }

    public GFlexAlignment getPanelCommentAlignment() {
        return panelCommentAlignment;
    }

    public GFlexAlignment getHorzTextAlignment() {
        return valueAlignmentHorz;
    }

    public GFlexAlignment getVertTextAlignment() {
        return valueAlignmentVert;
    }

    public String getValueOverflowHorz() {
        return valueOverflowHorz;
    }

    public String getValueOverflowVert() {
        return valueOverflowVert;
    }

    public boolean getValueShrinkHorz() {
        return valueShrinkHorz;
    }

    public boolean getValueShrinkVert() {
        return valueShrinkVert;
    }

    // the keys of its columns: the product of the rows of its column groups in a grid - one in a panel keys no column -,
    // none while the form has not got the rows of one of them, the key of no objects where there is no such group. A new
    // list of a column group: the form's list of its rows is the one the platform's table changes in place, adding and
    // removing a row before the server answers (GGridTable.modifyGroupObject), which the keys handed out are compared
    // with
    public static ArrayList<GGroupObjectValue> getColumnKeys(GPropertyDraw property, NativeSIDMap<GGroupObject, ArrayList<GGroupObjectValue>> currentGridObjects) {
        ArrayList<GGroupObjectValue> columnKeys = GGroupObjectValue.SINGLE_EMPTY_KEY_LIST;
        for (GGroupObject columnGroupObject : property.getColumnGroupObjectsInGrid()) {
            ArrayList<GGroupObjectValue> rowKeys = currentGridObjects.get(columnGroupObject);
            if (rowKeys == null)
                return new ArrayList<>();
            columnKeys = GGroupObject.mergeGroupValues(columnKeys, rowKeys);
        }
        return columnKeys;
    }

    // its own values, the property being the reader of them
    @Override
    public void update(GFormController controller, NativeHashMap<GGroupObjectValue, PValue> values, boolean partial) {
        controller.getPropertyController(this).updateValue(this, values, partial);
    }

    public boolean hasAutoSize() {
        return hasAutoWidth() || hasAutoHeight();
    }

    public boolean hasAutoWidth() {
        return valueWidth == -1;
    }

    public boolean hasAutoHeight() {
        return valueHeight == -1;
    }

    // not null
    public GSize getValueWidth(GFont parentFont, boolean needNotNull, boolean globalCaptionIsDrawn) {
        if (valueWidth >= 0)
            return GSize.getValueSize(valueWidth);

        if(!needNotNull && hasAutoWidth())
            return null;

        return getValueType().getValueWidth(getFont(parentFont), this, needNotNull, globalCaptionIsDrawn);
    }

    // not null
    public GSize getValueHeight(GFont parentFont, boolean needNotNull, boolean globalCaptionIsDrawn) {
        if (valueHeight >= 0)
            return GSize.getValueSize(valueHeight);

        if(!needNotNull && hasAutoHeight())
            return null;

        return getValueType().getValueHeight(getFont(parentFont), this, globalCaptionIsDrawn);
    }

    private GFont getFont(GFont parentFont) {
        if(font != null)
            return font;

        if(parentFont != null)
            return parentFont;

        return null;
    }

    public ImageHtmlOrTextType getCaptionHtmlOrTextType() {
        // property / action grid caption
        return new ImageHtmlOrTextType() {
            @Override
            protected boolean isEllipsis() {
                return captionEllipsis;
            }

            @Override
            protected boolean isCollapse() {
                return captionCollapse;
            }

            @Override
            public boolean isWrap() {
                return captionWrap;
            }

            @Override
            public int getWrapLines() {
                if(captionHeight == -2 && !captionEllipsis) // we don't need display-box when we already has value set and don't need ellipsis
                    return -1;

                return captionCharHeight;
            }

            @Override
            public GFont getWrapLinesFont() {
                return captionFont;
            }

            @Override
            protected boolean isWrapWordBreak() {
                return captionWrapWordBreak;
            }
        };
    }

    private int getWrapLines() {
        if(valueHeight == -2 && !ellipsis) // we don't need display-box when we already has value set and don't need ellipsis
            return -1;

        return charHeight;
    }
    private GFont getWrapLinesFont() {
        return font;
    }

    // not clear if it is caption, or data (however rendered as caption)
    public ImageHtmlOrTextType getActionHtmlOrTextType() {
        return new ImageHtmlOrTextType() {
            @Override
            public boolean isImageVertical() {
                return captionVertical;
            }

            @Override
            public boolean isWrap() {
                return wrap;
            }

            @Override
            public int getWrapLines() {
                return GPropertyDraw.this.getWrapLines();
            }

            @Override
            public GFont getWrapLinesFont() {
                return GPropertyDraw.this.getWrapLinesFont();
            }

            @Override
            protected boolean isWrapWordBreak() {
                return wrapWordBreak;
            }

            @Override
            protected boolean isCollapse() {
                return collapse;
            }

            @Override
            protected boolean isEllipsis() {
                return ellipsis;
            }
        };
    }

    public DataHtmlOrTextType getDataHtmlOrTextType() {
        return new DataHtmlOrTextType() {
            @Override
            public boolean isWrap() {
                return wrap;
            }

            @Override
            public int getWrapLines() {
                return GPropertyDraw.this.getWrapLines();
            }

            @Override
            public GFont getWrapLinesFont() {
                return GPropertyDraw.this.getWrapLinesFont();
            }

            @Override
            protected boolean isWrapWordBreak() {
                return wrapWordBreak;
            }

            @Override
            protected boolean isCollapse() {
                return collapse;
            }

            @Override
            protected boolean isEllipsis() {
                return ellipsis;
            }
        };
    }

    public GSize getCaptionWidth() {
        if(captionWidth >= 0)
            return GSize.getValueSize(captionWidth);

        return null;
    }

    public GSize getCaptionHeight() {
        return getHeight(captionHeight, captionCharHeight, captionFont, false);
    }

    public static GSize getHeight(int captionHeight, int captionCharHeight, GFont font, boolean needNotNull) {
        if(captionHeight >= 0)
            return GSize.getValueSize(captionHeight);

        if(!needNotNull && captionHeight == -1)
            return null;

        return GFontMetrics.getStringHeight(font, captionCharHeight != -1 ? captionCharHeight : 3);
    }

    public GFormatType getFormatType(RendererType rendererType) {
        return (GFormatType) getRenderType(rendererType).getDataType();
    }

    public LinkedHashMap<String, String> getContextMenuItems() {
        return editBindingMap == null ? null : editBindingMap.getContextMenuItems();
    }

    public boolean isFocusable() {
        if(focusable != null)
            return focusable;
        return !hasKeyBinding();
    }

    public boolean highlightDuplicateValue() {
        return highlightDuplicateValue;
    }

    @Override
    public int hashCode() {
        return ID;
    }

    @Override
    public String toString() {
        return sID + " " + caption;
    }

    @Override
    public boolean isDefautAlignCaption() {
        return caption != null && !hasColumnGroupObjects() && !hide && ((!isAction() && !captionVertical && !isPanelBoolean()) || isTab());
    }

    public boolean isInline() {
        // not supported yet
        // also there is an aligned caption check, but it's done above
        if(hasColumnGroupObjects() || (container != null && !container.supportsInline()))
            return false;

        if(inline != null)
            return inline;

        return isInCustom();
    }

    // should match PropertyDrawEntity.isPredefinedImage
    public boolean isPredefinedImage() {
        String sid = integrationSID;
        return sid != null && sid.equals("image") && select == null;
    }

    @Override
    public boolean equalsGroupObject(GGroupObject group) {
        return GwtSharedUtils.nullEquals(groupObject, group);
    }

    @Override
    public String getCaption(Map<GPropertyDraw, String> columnCaptionMap) {
        return columnCaptionMap.get(this);
    }

    public static class ContextMenuDebugInfo implements Serializable {
        public String sid;
        public String creationPath;
        public String path;

        @SuppressWarnings("unused")
        public ContextMenuDebugInfo() {
        }

        public ContextMenuDebugInfo(String sid, String creationPath, String path) {
            this.sid = sid;
            this.creationPath = creationPath;
            this.path = path;
        }

        public String getTooltip(String sid, String caption) {
            if (!MainFrame.showDetailedInfo) {
                return caption.isEmpty() ? null : GwtSharedUtils.stringFormat(TOOL_TIP_FORMAT, caption);
            } else {
                return GwtSharedUtils.stringFormat(TOOL_TIP_FORMAT + getDetailedActionToolTipFormat(), caption, sid, nvl(creationPath, ""));
            }
        }

        public static final String TOOL_TIP_FORMAT =
                "<html><b>%s</b>";

        public static String getDetailedActionToolTipFormat() {
            return createTooltipHorizontalSeparator() +
                    "<b>sID:</b> %s<br>" +
                    "<b>" + getMessages().propertyTooltipPath() + ":</b> %s<a class='lsf-tooltip-path'></a> &ensp; <a class='lsf-tooltip-help'></a>" +
                    "</html>";
        }
    }
}
