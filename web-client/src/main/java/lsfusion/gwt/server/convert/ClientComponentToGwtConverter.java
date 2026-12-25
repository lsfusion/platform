package lsfusion.gwt.server.convert;

import lsfusion.client.classes.ClientActionClass;
import lsfusion.client.classes.ClientObjectClass;
import lsfusion.client.classes.data.ClientDataClass;
import lsfusion.client.classes.data.ClientFileClass;
import lsfusion.client.form.ClientForm;
import lsfusion.client.form.design.ClientComponent;
import lsfusion.client.form.design.ClientContainer;
import lsfusion.client.form.filter.ClientRegularFilter;
import lsfusion.client.form.filter.ClientRegularFilterGroup;
import lsfusion.client.form.filter.user.ClientFilter;
import lsfusion.client.form.filter.user.ClientFilterControls;
import lsfusion.client.form.object.table.ClientOrders;
import lsfusion.client.form.object.ClientGroupObject;
import lsfusion.client.form.object.ClientObject;
import lsfusion.client.form.object.table.ClientToolbar;
import lsfusion.client.form.object.table.grid.ClientGrid;
import lsfusion.client.form.object.table.grid.ClientGridProperty;
import lsfusion.client.form.object.table.grid.user.toolbar.ClientCalculations;
import lsfusion.client.form.object.table.tree.ClientTreeGroup;
import lsfusion.client.form.property.ClientPivotColumn;
import lsfusion.client.form.property.ClientPropertyDraw;
import lsfusion.client.form.property.ClientPropertyDrawOrPivotColumn;
import lsfusion.client.form.property.async.ClientAsyncEventExec;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.GFormEventClose;
import lsfusion.gwt.client.GFormScheduler;
import lsfusion.gwt.client.base.view.GFlexAlignment;
import lsfusion.gwt.client.classes.GClass;
import lsfusion.gwt.client.classes.GInputType;
import lsfusion.gwt.client.classes.GObjectType;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.filter.GRegularFilter;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.filter.user.GFilter;
import lsfusion.gwt.client.form.filter.user.GFilterControls;
import lsfusion.gwt.client.form.object.table.GOrders;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GObject;
import lsfusion.gwt.client.form.object.table.GToolbar;
import lsfusion.gwt.client.form.object.table.grid.GGrid;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GCalculations;
import lsfusion.gwt.client.form.object.table.grid.view.GListViewType;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.property.*;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.http.provider.form.FormSessionObject;
import lsfusion.interop.base.view.FlexAlignment;
import lsfusion.interop.form.design.FontInfo;
import lsfusion.interop.form.event.*;
import lsfusion.interop.form.property.PivotOptions;
import lsfusion.interop.form.property.PropertyEditType;
import lsfusion.interop.form.property.PropertyGroupType;

import java.io.IOException;
import java.util.*;

import static lsfusion.gwt.server.convert.StaticConverters.convertColor;

@SuppressWarnings("UnusedDeclaration")
public class ClientComponentToGwtConverter extends CachedFormObjectConverter {

    private final ClientTypeToGwtConverter typeConverter = ClientTypeToGwtConverter.getInstance();
    private final ClientBindingToGwtConverter bindingConverter = ClientBindingToGwtConverter.getInstance();
    private final ClientAsyncToGwtConverter asyncConverter;
    private GForm form;

    public ClientComponentToGwtConverter(MainDispatchServlet servlet, FormSessionObject formSessionObject) {
        super(servlet, formSessionObject);

        asyncConverter = new ClientAsyncToGwtConverter(servlet, formSessionObject);
    }

    private <T extends GComponent> T initGwtComponent(ClientComponent clientComponent, T component) {
        cacheInstance(clientComponent, component);

        component.ID = clientComponent.ID;
        component.nativeSID = "c" + clientComponent.ID;
        component.sID = clientComponent.getSID();
        component.container = convertOrCast(clientComponent.container);
        component.defaultComponent = clientComponent.defaultComponent;
        component.platformDrawn = clientComponent.platformDrawn;
        component.custom = clientComponent.custom;
        component.react = clientComponent.react;

        component.elementClass = clientComponent.elementClass;

        component.width = clientComponent.width;
        component.height = clientComponent.height;

        component.span = clientComponent.span;

        component.setFlex(clientComponent.flex);
        component.setAlignment(convertFlexAlignment(clientComponent.alignment));
        component.shrink = clientComponent.shrink;
        component.alignShrink = clientComponent.alignShrink;
        component.alignCaption = clientComponent.alignCaption;
        component.overflowHorz = clientComponent.overflowHorz;
        component.overflowVert = clientComponent.overflowVert;

        if (clientComponent.background != null) {
            component.background = convertColor(clientComponent.background);
        }

        if (clientComponent.foreground != null) {
            component.foreground = convertColor(clientComponent.foreground);
        }

        component.font = convertFont(clientComponent.font);
        component.captionFont = convertFont(clientComponent.captionFont);

        component.captionVertical = clientComponent.captionVertical;
        component.captionLast = clientComponent.captionLast;
        component.captionAlignmentHorz = convertFlexAlignment(clientComponent.captionAlignmentHorz);
        component.captionAlignmentVert = convertFlexAlignment(clientComponent.captionAlignmentVert);

        return component;
    }

    private GFlexAlignment convertFlexAlignment(FlexAlignment alignment) {
        if (alignment == null) {
            return null;
        }
        try {
            return GFlexAlignment.valueOf(alignment.name());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Unknown alignment");
        }
    }

    public GFont convertFont(FontInfo clientFont) {
        GFont font = StaticConverters.convertFont(clientFont);
        if (font == null) {
            return null;
        }
        return font;
    }

    @Cached
    @Converter(from = ClientContainer.class)
    public GContainer convertContainer(ClientContainer clientContainer) throws IOException {
        GContainer container = initGwtComponent(clientContainer,  new GContainer());

        container.caption = clientContainer.caption;
        container.name = clientContainer.name;
        container.image = createImage(clientContainer.image, false);
        container.captionClass = clientContainer.captionClass;
        container.valueClass = clientContainer.valueClass;
        container.collapsible = clientContainer.collapsible;
        container.popup = clientContainer.popup;
        container.border = clientContainer.border;
        container.horizontal = clientContainer.horizontal;
        container.tabbed = clientContainer.tabbed;
        container.path = clientContainer.path;
        container.creationPath = clientContainer.creationPath;
        container.childrenAlignment = convertFlexAlignment(clientContainer.childrenAlignment);
        container.grid = clientContainer.grid;
        container.wrap = clientContainer.wrap;
        container.resizeOverflow = clientContainer.resizeOverflow;
        container.alignCaptions = clientContainer.alignCaptions;
        container.lines = clientContainer.lines;
        container.lineSize = clientContainer.lineSize;
        container.captionLineSize = clientContainer.captionLineSize;
        container.lineShrink = clientContainer.lineShrink;

        for (ClientComponent child : clientContainer.children) {
            GComponent childComponent = convertOrCast(child);
            container.children.add(childComponent);
        }
        
        return container;
    }

    @Cached
    @Converter(from = ClientRegularFilterGroup.class)
    public GRegularFilterGroup convertRegularFilterGroup(ClientRegularFilterGroup clientFilterGroup) {
        GRegularFilterGroup filterGroup = initGwtComponent(clientFilterGroup, new GRegularFilterGroup());

        filterGroup.name = clientFilterGroup.name;
        filterGroup.groupObject = convertOrCast(clientFilterGroup.groupObject);
        filterGroup.noNull = clientFilterGroup.noNull;

        for (ClientRegularFilter filter : clientFilterGroup.filters) {
            GRegularFilter regularFilter = convertOrCast(filter);
            filterGroup.filters.add(regularFilter);
        }
        return filterGroup;
    }

    @Cached
    @Converter(from = ClientRegularFilter.class)
    public GRegularFilter convertRegularFilter(ClientRegularFilter clientFilter) {
        GRegularFilter filter = new GRegularFilter();
        filter.ID = clientFilter.ID;
        filter.caption = clientFilter.caption;
        filter.script = clientFilter.script;
        if (clientFilter.keyInputEvent != null)
            filter.bindingEvents.add(bindingConverter.convertBinding(clientFilter.keyInputEvent));
        filter.showKey = clientFilter.showKey;
        if (clientFilter.mouseInputEvent != null)
            filter.bindingEvents.add(bindingConverter.convertBinding(clientFilter.mouseInputEvent));
        filter.showMouse = clientFilter.showMouse;
        return filter;
    }

    @Cached
    @Converter(from = ClientToolbar.class)
    public GToolbar convertToolbar(ClientToolbar clientToolbar) {
        GToolbar toolbar = initGwtComponent(clientToolbar, new GToolbar());
        toolbar.visible = clientToolbar.visible;

        toolbar.showViews = clientToolbar.showViews;
        toolbar.showFilters = clientToolbar.showFilters;
        toolbar.showSettings = clientToolbar.showSettings;
        toolbar.showCountQuantity = clientToolbar.showCountQuantity;
        toolbar.showCalculateSum = clientToolbar.showCalculateSum;
        toolbar.showCalculateStatistics = clientToolbar.showCalculateStatistics;
        toolbar.showPrintGroupXls = clientToolbar.showPrintGroupXls;
        toolbar.showManualUpdate = clientToolbar.showManualUpdate;
        return toolbar;
    }

    @Cached
    @Converter(from = ClientFilter.class)
    public GFilter convertFilter(ClientFilter clientFilter) {
        GFilter filter = initGwtComponent(clientFilter, new GFilter());
        filter.property = convertOrCast(clientFilter.property);
        return filter;
    }

    @Cached
    @Converter(from = ClientFilterControls.class)
    public GFilterControls convertFilterControls(ClientFilterControls clientControls) {
        return initGwtComponent(clientControls, new GFilterControls());
    }
    
    @Cached
    @Converter(from = ClientOrders.class)
    public GOrders convertOrders(ClientOrders clientOrders) {
        return initGwtComponent(clientOrders, new GOrders());
    }

    @Cached
    @Converter(from = ClientCalculations.class)
    public GCalculations convertCalculations(ClientCalculations clientCalculations) {
        return initGwtComponent(clientCalculations, new GCalculations());
    }

    @Cached
    @Converter(from = ClientGrid.class)
    public GGrid convertGrid(ClientGrid clientGrid) {
        GGrid grid = initGwtGridProperty(clientGrid, new GGrid());
        grid.groupObject = convertOrCast(clientGrid.groupObject);
        grid.quickSearch = clientGrid.quickSearch;

        grid.record = convertOrCast(clientGrid.record);
        if (grid.record != null)
            grid.record.recordContainer = grid;

        return grid;
    }

    @Cached
    @Converter(from = ClientPropertyDraw.class)
    public GPropertyDraw convertPropertyDraw(ClientPropertyDraw clientPropertyDraw) throws IOException {
        GPropertyDraw propertyDraw = initGwtComponent(clientPropertyDraw, new GPropertyDraw());

        propertyDraw.namespace = clientPropertyDraw.getNamespace();
        propertyDraw.caption = clientPropertyDraw.caption;
        propertyDraw.canonicalName = clientPropertyDraw.getCanonicalName();
        propertyDraw.propertyFormName = clientPropertyDraw.getPropertyFormName();
        propertyDraw.integrationSID = clientPropertyDraw.getIntegrationSID();

        propertyDraw.customRenderFunction = clientPropertyDraw.customRenderFunction;
        propertyDraw.customCanBeRenderedInTD = clientPropertyDraw.customCanBeRenderedInTD;
        propertyDraw.customNeedPlaceholder = clientPropertyDraw.customNeedPlaceholder;
        propertyDraw.customNeedReadonly = clientPropertyDraw.customNeedReadonly;
        propertyDraw.customNeedDefaultValue = clientPropertyDraw.customNeedDefaultValue;
        if (clientPropertyDraw.select)
            propertyDraw.select = new GSelect(clientPropertyDraw.selectMulti, clientPropertyDraw.selectNotNull,
                    clientPropertyDraw.selectHtml, clientPropertyDraw.selectChangeValue, clientPropertyDraw.selectSeparator);

        propertyDraw.wrap = clientPropertyDraw.wrap;
        propertyDraw.wrapWordBreak = clientPropertyDraw.wrapWordBreak;
        propertyDraw.collapse = clientPropertyDraw.collapse;
        propertyDraw.ellipsis = clientPropertyDraw.ellipsis;

        propertyDraw.captionWrap = clientPropertyDraw.captionWrap;
        propertyDraw.captionWrapWordBreak = clientPropertyDraw.captionWrapWordBreak;
        propertyDraw.captionCollapse = clientPropertyDraw.captionCollapse;
        propertyDraw.captionEllipsis = clientPropertyDraw.captionEllipsis;

        propertyDraw.clearText = clientPropertyDraw.clearText;
        propertyDraw.notSelectAll = clientPropertyDraw.notSelectAll;
        propertyDraw.tableName = clientPropertyDraw.tableName;
        propertyDraw.interfacesCaptions = clientPropertyDraw.interfacesCaptions;
        propertyDraw.interfacesTypes = new GClass[clientPropertyDraw.interfacesTypes.length];
        for (int i = 0; i < clientPropertyDraw.interfacesTypes.length; i++) {
            propertyDraw.interfacesTypes[i] = typeConverter.convertOrCast(clientPropertyDraw.interfacesTypes[i]);
        }
        propertyDraw.script = clientPropertyDraw.script;
        propertyDraw.creationPath = clientPropertyDraw.creationPath;
        propertyDraw.path = clientPropertyDraw.path;
        propertyDraw.formPath = clientPropertyDraw.formPath;

        propertyDraw.contextMenuDebugInfoMap = new HashMap<>();
        for(Map.Entry<String, ClientPropertyDraw.ContextMenuDebugInfo> contextMenuEntry : clientPropertyDraw.contextMenuDebugInfoMap.entrySet()) {
            ClientPropertyDraw.ContextMenuDebugInfo info = contextMenuEntry.getValue();
            propertyDraw.contextMenuDebugInfoMap.put(contextMenuEntry.getKey(), new GPropertyDraw.ContextMenuDebugInfo(info.sid, info.creationPath, info.path));
        }

        propertyDraw.groupObject = convertOrCast(clientPropertyDraw.groupObject);
        if (!clientPropertyDraw.columnGroupObjects.isEmpty()) {
            propertyDraw.columnsName = clientPropertyDraw.columnsName;
            propertyDraw.columnGroupObjects = new ArrayList<>();
            for (ClientGroupObject clientColumnGroup : clientPropertyDraw.columnGroupObjects) {
                GGroupObject columnGroup = convertOrCast(clientColumnGroup);
                propertyDraw.columnGroupObjects.add(columnGroup);
            }
        }

        propertyDraw.cellType = typeConverter.convertOrCast(clientPropertyDraw.baseType);
        propertyDraw.differentValue = clientPropertyDraw.valueType != null;
        propertyDraw.valueType = propertyDraw.differentValue ? typeConverter.convertOrCast(clientPropertyDraw.valueType) : propertyDraw.cellType;
        propertyDraw.differentFooter = clientPropertyDraw.footerType != null;
        propertyDraw.footerType = propertyDraw.differentFooter ? typeConverter.convertOrCast(clientPropertyDraw.footerType) : propertyDraw.valueType;
        propertyDraw.returnClass = typeConverter.convertOrCast(clientPropertyDraw.returnClass);
        propertyDraw.valueClassName = clientPropertyDraw.valueClassName;

        propertyDraw.tag = clientPropertyDraw.tag;
        propertyDraw.footerTag = propertyDraw.differentFooter ? clientPropertyDraw.footerTag : propertyDraw.tag;
        propertyDraw.inputType = clientPropertyDraw.inputType != null ? new GInputType(clientPropertyDraw.inputType) : null;
        propertyDraw.valueElementClass = clientPropertyDraw.valueElementClass;
        propertyDraw.captionElementClass = clientPropertyDraw.captionElementClass;
        propertyDraw.footerElementClass = clientPropertyDraw.footerElementClass;
        propertyDraw.toolbar = clientPropertyDraw.toolbar;
        propertyDraw.toolbarActions = clientPropertyDraw.toolbarActions;

        propertyDraw.externalChangeType = typeConverter.convertOrCast(clientPropertyDraw.externalChangeType);
        propertyDraw.asyncExecMap = new HashMap<>();
        for(Map.Entry<String, ClientAsyncEventExec> entry : clientPropertyDraw.asyncExecMap.entrySet()) {
            propertyDraw.asyncExecMap.put(entry.getKey(), asyncConverter.convertOrCast(entry.getValue()));
        }

        propertyDraw.ignoreHasHeaders = clientPropertyDraw.ignoreHasHeaders;

        propertyDraw.askConfirm = clientPropertyDraw.askConfirm;
        propertyDraw.askConfirmMessage = clientPropertyDraw.askConfirmMessage;

        propertyDraw.hasEditObjectAction = clientPropertyDraw.hasEditObjectAction;
        propertyDraw.hasChangeAction = clientPropertyDraw.hasChangeAction;
        propertyDraw.hasUserChangeAction = clientPropertyDraw.hasUserChangeAction;

        propertyDraw.disableInputList = clientPropertyDraw.disableInputList;

        propertyDraw.editBindingMap = clientPropertyDraw.editBindingMap != null ? bindingConverter.convertBindingMap(clientPropertyDraw.editBindingMap) : null;

        boolean canIconBeDisabled = clientPropertyDraw.baseType instanceof ClientActionClass || clientPropertyDraw.baseType instanceof ClientFileClass;
        propertyDraw.appImage = createImage(clientPropertyDraw.image, canIconBeDisabled);

        propertyDraw.editType = convertOrCast(clientPropertyDraw.editType);
        propertyDraw.defaultValue = convertOrCast(clientPropertyDraw.defaultValue);

        propertyDraw.echoSymbols = clientPropertyDraw.echoSymbols;

        propertyDraw.noSort = clientPropertyDraw.noSort;
        if(clientPropertyDraw.defaultCompare != null)
            propertyDraw.defaultCompare = GCompare.get(clientPropertyDraw.defaultCompare.ordinal());

        if(clientPropertyDraw.changeKey != null)
            propertyDraw.bindingEvents.add(bindingConverter.convertBinding(clientPropertyDraw.changeKey));
        propertyDraw.showChangeKey = clientPropertyDraw.showChangeKey;
        if(clientPropertyDraw.changeMouse != null)
            propertyDraw.bindingEvents.add(bindingConverter.convertBinding(clientPropertyDraw.changeMouse));
        propertyDraw.showChangeMouse = clientPropertyDraw.showChangeMouse;

        propertyDraw.inline = clientPropertyDraw.inline;
        propertyDraw.isList = clientPropertyDraw.isList;
        propertyDraw.explicitCustom = clientPropertyDraw.explicitCustom;

        propertyDraw.drawAsync = clientPropertyDraw.drawAsync;

        propertyDraw.focusable = clientPropertyDraw.focusable;
        propertyDraw.checkEquals = clientPropertyDraw.checkEquals;

        propertyDraw.captionReader = convertCaptionReader(clientPropertyDraw.captionReader);
        propertyDraw.loadingReader = new GLoadingReader(clientPropertyDraw.getID(), clientPropertyDraw.getGroupObject() != null ? clientPropertyDraw.getGroupObject().ID : -1);
        propertyDraw.pendingReader = new GPendingReader(clientPropertyDraw.getID(), clientPropertyDraw.getGroupObject() != null ? clientPropertyDraw.getGroupObject().ID : -1);
        propertyDraw.showIfReader = convertShowIfReader(clientPropertyDraw.showIfReader);
        propertyDraw.footerReader = convertFooterReader(clientPropertyDraw.footerReader);
        propertyDraw.readOnlyReader = convertReadOnlyReader(clientPropertyDraw.readOnlyReader);
        propertyDraw.gridElementClassReader = convertGridElementClassReader(clientPropertyDraw.gridElementClassReader);
        propertyDraw.valueElementClassReader = convertValueElementClassReader(clientPropertyDraw.valueElementClassReader);
        propertyDraw.captionElementClassReader = convertExtraPropReader(clientPropertyDraw.captionElementClassReader);
        propertyDraw.footerElementClassReader = convertExtraPropReader(clientPropertyDraw.footerElementClassReader);
        propertyDraw.fontReader = convertExtraPropReader(clientPropertyDraw.fontReader);
        propertyDraw.backgroundReader = convertBackgroundReader(clientPropertyDraw.backgroundReader);
        propertyDraw.foregroundReader = convertForegroundReader(clientPropertyDraw.foregroundReader);
        propertyDraw.imageReader = convertImageReader(clientPropertyDraw.imageReader);
        propertyDraw.hasDynamicImage = clientPropertyDraw.hasDynamicImage;
        propertyDraw.hasDynamicCaption = clientPropertyDraw.hasDynamicCaption;
        propertyDraw.commentReader = convertCommentReader(clientPropertyDraw.commentReader);
        propertyDraw.commentElementClassReader = convertExtraPropReader(clientPropertyDraw.commentElementClassReader);
        propertyDraw.placeholderReader = convertExtraPropReader(clientPropertyDraw.placeholderReader);
        propertyDraw.patternReader = convertExtraPropReader(clientPropertyDraw.patternReader);
        propertyDraw.regexpReader = convertExtraPropReader(clientPropertyDraw.regexpReader);
        propertyDraw.regexpMessageReader = convertExtraPropReader(clientPropertyDraw.regexpMessageReader);
        propertyDraw.tooltipReader = convertExtraPropReader(clientPropertyDraw.tooltipReader);
        propertyDraw.valueTooltipReader = convertExtraPropReader(clientPropertyDraw.valueTooltipReader);
        propertyDraw.propertyCustomOptionsReader = convertExtraPropReader(clientPropertyDraw.propertyCustomOptionsReader);
        propertyDraw.changeKeyReader = convertExtraPropReader(clientPropertyDraw.changeKeyReader);
        propertyDraw.changeMouseReader = convertExtraPropReader(clientPropertyDraw.changeMouseReader);
        propertyDraw.defaultValueReader = convertExtraPropReader(clientPropertyDraw.defaultValueReader);

        propertyDraw.formula = clientPropertyDraw.formula;
        if(clientPropertyDraw.formula != null) {
            ArrayList<GPropertyDraw> formulaOperands = new ArrayList<>();
            for (ClientPropertyDraw formulaOperand : clientPropertyDraw.formulaOperands)
                formulaOperands.add(convertOrCast(formulaOperand));
            propertyDraw.formulaOperands = formulaOperands;
        }

        propertyDraw.aggrFunc = clientPropertyDraw.aggrFunc;
        propertyDraw.lastAggrDesc = clientPropertyDraw.lastAggrDesc;
        propertyDraw.lastReaders = convertOrderReaders(clientPropertyDraw.lastReaders, "LAST");
        propertyDraw.pivotOrderDesc = clientPropertyDraw.pivotOrderDesc;
        propertyDraw.pivotOrderReaders = convertOrderReaders(clientPropertyDraw.pivotOrderReaders, "ORDER");

        propertyDraw.quickFilterProperty = convertOrCast(clientPropertyDraw.quickFilterProperty);

        propertyDraw.charWidth = clientPropertyDraw.charWidth;
        propertyDraw.charHeight = clientPropertyDraw.charHeight;

        propertyDraw.valueWidth = clientPropertyDraw.valueWidth;
        propertyDraw.valueHeight = clientPropertyDraw.valueHeight;

        propertyDraw.captionWidth = clientPropertyDraw.captionWidth;
        propertyDraw.captionHeight = clientPropertyDraw.captionHeight;
        propertyDraw.captionCharHeight = clientPropertyDraw.captionCharHeight;

        propertyDraw.resizeShrink = clientPropertyDraw.resizeShrink;

        propertyDraw.panelColumnVertical = clientPropertyDraw.panelColumnVertical;
        propertyDraw.panelCustom = clientPropertyDraw.panelCustom;

        propertyDraw.valueAlignmentHorz = convertFlexAlignment(clientPropertyDraw.valueAlignmentHorz);
        propertyDraw.valueAlignmentVert = convertFlexAlignment(clientPropertyDraw.valueAlignmentVert);

        propertyDraw.highlightDuplicateValue = clientPropertyDraw.highlightDuplicateValue;

        propertyDraw.valueOverflowHorz = clientPropertyDraw.valueOverflowHorz;
        propertyDraw.valueOverflowVert = clientPropertyDraw.valueOverflowVert;

        propertyDraw.valueShrinkHorz = clientPropertyDraw.valueShrinkHorz;
        propertyDraw.valueShrinkVert = clientPropertyDraw.valueShrinkVert;

        propertyDraw.comment = clientPropertyDraw.comment;
        propertyDraw.commentElementClass = clientPropertyDraw.commentElementClass;
        propertyDraw.panelCommentVertical = clientPropertyDraw.panelCommentVertical;
        propertyDraw.panelCommentFirst = clientPropertyDraw.panelCommentFirst;
        propertyDraw.panelCommentAlignment = convertFlexAlignment(clientPropertyDraw.panelCommentAlignment);

        propertyDraw.placeholder = clientPropertyDraw.placeholder;
        propertyDraw.pattern = clientPropertyDraw.pattern;
        propertyDraw.regexp = clientPropertyDraw.regexp;
        propertyDraw.regexpMessage = clientPropertyDraw.regexpMessage;

        propertyDraw.tooltip = clientPropertyDraw.tooltip;
        propertyDraw.valueTooltip = clientPropertyDraw.valueTooltip;

        propertyDraw.eventID = clientPropertyDraw.eventID;
        propertyDraw.changeOnSingleClick = clientPropertyDraw.changeOnSingleClick;
        
        propertyDraw.hide = clientPropertyDraw.hide;
        propertyDraw.remove = clientPropertyDraw.remove;

        propertyDraw.notNull = clientPropertyDraw.notNull;

        propertyDraw.sticky = clientPropertyDraw.sticky;

        propertyDraw.hasActiveProperty = clientPropertyDraw.hasActiveProperty;
        propertyDraw.hasSelectProperty = clientPropertyDraw.hasSelectProperty;

        propertyDraw.hasFooter = clientPropertyDraw.hasFooter;

//        propertyDraw.getValueWidth(null, form); // parentFont - null потому как на этом этапе интересуют только в панели свойства (а parentFont для грида, там своя ветка)

        return propertyDraw;
    }

    public GCaptionReader convertCaptionReader(ClientPropertyDraw.CaptionReader reader) {
        return reader == null ? null : new GCaptionReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GShowIfReader convertShowIfReader(ClientPropertyDraw.ShowIfReader reader) {
        return reader == null ? null : new GShowIfReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GFooterReader convertFooterReader(ClientPropertyDraw.FooterReader reader) {
        return reader == null ? null : new GFooterReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GReadOnlyReader convertReadOnlyReader(ClientPropertyDraw.ReadOnlyReader reader) {
        return reader == null ? null : new GReadOnlyReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public ArrayList<GOrderReader> convertOrderReaders(List<ClientPropertyDraw.OrderReader> readers, String prefix) {
        ArrayList<GOrderReader> result = new ArrayList<>();
        for (ClientPropertyDraw.OrderReader reader : readers)
            result.add(new GOrderReader(reader.getID(), prefix, reader.index, reader.getGroupObject() != null ? reader.getGroupObject().ID : -1, typeConverter.convertOrCast(reader.type)));
        return result;
    }

    public GGridElementClassReader convertGridElementClassReader(ClientPropertyDraw.GridElementClassReader reader) {
        return reader == null ? null : new GGridElementClassReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GValueElementClassReader convertValueElementClassReader(ClientPropertyDraw.ValueElementClassReader reader) {
        return reader == null ? null : new GValueElementClassReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GBackgroundReader convertBackgroundReader(ClientPropertyDraw.BackgroundReader reader) {
        return reader == null ? null : new GBackgroundReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GForegroundReader convertForegroundReader(ClientPropertyDraw.ForegroundReader reader) {
        return reader == null ? null : new GForegroundReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GImageReader convertImageReader(ClientPropertyDraw.ImageReader reader) {
        return reader == null ? null : new GImageReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GRowBackgroundReader convertRowBackgroundReader(ClientGroupObject.RowBackgroundReader reader) {
        return reader == null ? null : new GRowBackgroundReader(reader.getID());
    }

    public GRowSelectReader convertRowSelectReader(ClientGroupObject.RowSelectReader reader) {
        return reader == null ? null : new GRowSelectReader(reader.getID());
    }

    public GRowForegroundReader convertRowForegroundReader(ClientGroupObject.RowForegroundReader reader) {
        return reader == null ? null : new GRowForegroundReader(reader.getID());
    }

    public GCustomOptionsReader convertCustomOptionsReader(ClientGroupObject.CustomOptionsReader reader) {
        return reader == null ? null : new GCustomOptionsReader(reader.getID());
    }

    public GCommentReader convertCommentReader(ClientPropertyDraw.ExtraPropReader reader) {
        return reader == null ? null : new GCommentReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1);
    }

    public GExtraPropReader convertExtraPropReader(ClientPropertyDraw.ExtraPropReader reader) {
        return reader == null ? null : new GExtraPropReader(reader.getID(), reader.getGroupObject() != null ? reader.getGroupObject().ID : -1, reader.getType());
    }

    @Cached
    @Converter(from = PropertyEditType.class)
    public GPropertyEditType convertEditType(PropertyEditType editType) {
        switch (editType) {
            case EDITABLE: return GPropertyEditType.EDITABLE;
            case READONLY: return GPropertyEditType.READONLY;
            case DISABLE: return GPropertyEditType.DISABLE;
        }
        return null;
    }

    @Cached
    @Converter(from = ClientTreeGroup.class)
    public GTreeGroup convertTreeGroup(ClientTreeGroup clientTreeGroup) {
        GTreeGroup treeGroup = initGwtGridProperty(clientTreeGroup, new GTreeGroup());

        treeGroup.name = clientTreeGroup.name;
        convertChrome(treeGroup, clientTreeGroup.toolbar, clientTreeGroup.filtersContainer, clientTreeGroup.filterControls, clientTreeGroup.orders, clientTreeGroup.filters);

        treeGroup.hierarchicalWidth = clientTreeGroup.hierarchicalWidth;
        treeGroup.hierarchicalCaption = clientTreeGroup.hierarchicalCaption;

        for (ClientGroupObject clientGroup : clientTreeGroup.groups) {
            GGroupObject group = convertOrCast(clientGroup);
            treeGroup.groups.add(group);
        }
        return treeGroup;
    }

    // what every table has of its own, a grid and a tree alike (ClientGridProperty)
    private <T extends GGridProperty> T initGwtGridProperty(ClientGridProperty clientTable, T table) {
        initGwtComponent(clientTable, table);

        table.boxed = clientTable.boxed;
        table.valueClass = clientTable.valueClass;
        table.resizeOverflow = clientTable.resizeOverflow;
        table.resizeShrink = clientTable.resizeShrink;
        table.captionHeight = clientTable.captionHeight;
        table.captionCharHeight = clientTable.captionCharHeight;
        table.lineWidth = clientTable.lineWidth;
        table.lineHeight = clientTable.lineHeight;

        return table;
    }

    // what goes over the rows of a table or a tree (GGridProperty): its toolbar, its FILTERS box with the filters it
    // holds, its filter controls and its optional orders editor
    private void convertChrome(GGridProperty table, ClientToolbar toolbar, ClientContainer filtersContainer, ClientFilterControls filterControls, ClientOrders orders, List<ClientFilter> filters) {
        table.toolbar = convertOrCast(toolbar);
        table.filtersContainer = convertOrCast(filtersContainer);
        table.filterControls = convertOrCast(filterControls);
        table.orders = convertOrCast(orders);
        if (filters != null)
            for (ClientFilter filter : filters)
                table.filters.add(convertOrCast(filter));
    }

    @Cached
    @Converter(from = ClientGroupObject.class)
    public GGroupObject convertGroupObject(ClientGroupObject clientGroupObject) {
        GGroupObject groupObject = cacheInstance(clientGroupObject, new GGroupObject());

        int clientID = clientGroupObject.ID;
        groupObject.ID = clientID;
        groupObject.nativeSID = "g" + clientID;
        String clientSID = clientGroupObject.getSID();
        groupObject.sID = clientSID != null ? clientSID : "obj" + clientID;

        for (ClientObject clientObject : clientGroupObject.objects) {
            GObject object = convertOrCast(clientObject);
            groupObject.objects.add(object);
        }
        
        groupObject.grid = convertOrCast(clientGroupObject.grid);
        if (groupObject.grid != null) // a group in a tree has none: its tree has what goes over the rows
            convertChrome(groupObject.grid, clientGroupObject.toolbar, clientGroupObject.filtersContainer, clientGroupObject.filterControls, clientGroupObject.orders, clientGroupObject.filters);

        groupObject.viewType = GClassViewType.valueOf(clientGroupObject.viewType.name());
        groupObject.listViewType = GListViewType.valueOf(clientGroupObject.listViewType.name());
        groupObject.pivotOptions = convertOrCast(clientGroupObject.pivotOptions);
        groupObject.customRenderFunction = clientGroupObject.customRenderFunction;
        groupObject.mapTileProvider = clientGroupObject.mapTileProvider;

        groupObject.asyncInit = clientGroupObject.asyncInit;

        groupObject.isRecursive = clientGroupObject.isRecursive;
        groupObject.isMap = clientGroupObject.isMap;
        for (ClientPropertyDraw calendarDateProp : clientGroupObject.calendarDateProps) {
            groupObject.calendarDateProps.add(convertOrCast(calendarDateProp));
        }
        groupObject.parent = convertOrCast(clientGroupObject.parent);

        groupObject.hasHeaders = clientGroupObject.hasHeaders;
        groupObject.hasFooters = clientGroupObject.hasFooters;

        groupObject.enableManualUpdate = clientGroupObject.enableManualUpdate;

        for (ClientGroupObject clientUpGroup : clientGroupObject.upTreeGroups) {
            GGroupObject upGroup = convertOrCast(clientUpGroup);
            groupObject.upTreeGroups.add(upGroup);
        }

        groupObject.rowBackgroundReader = convertRowBackgroundReader(clientGroupObject.rowBackgroundReader);
        groupObject.rowSelectReader = convertRowSelectReader(clientGroupObject.rowSelectReader);
        groupObject.rowForegroundReader = convertRowForegroundReader(clientGroupObject.rowForegroundReader);
        groupObject.customOptionsReader = convertCustomOptionsReader(clientGroupObject.customOptionsReader);

        return groupObject;
    }

    @Cached
    @Converter(from = PivotOptions.class)
    public GPivotOptions convertPivotOptions(PivotOptions pivotOptions) {
        return new GPivotOptions(pivotOptions.getType(), convertGroupType(pivotOptions.getAggregation()), pivotOptions.getShowSettings(), pivotOptions.getConfigFunction());
    }

    @Cached
    @Converter(from = PropertyGroupType.class)
    public GPropertyGroupType convertGroupType(PropertyGroupType groupType) {
        return groupType != null ? GPropertyGroupType.valueOf(groupType.name()) : null;
    }

    @Cached
    @Converter(from = ClientObject.class)
    public GObject convertObject(ClientObject clientObject) {
        GType type = clientObject.baseClass instanceof ClientObjectClass ? GObjectType.instance : typeConverter.convertOrCast((ClientDataClass) clientObject.baseClass);
        return new GObject(convertOrCast(clientObject.groupObject), clientObject.getCaption(), clientObject.ID, clientObject.getSID(), type);
    }

    @Cached
    @Converter(from = ClientForm.class)
    public GForm convertForm(ClientForm clientForm) {
        GForm form = new GForm();
        this.form = form;

        form.creationPath = clientForm.creationPath;
        form.path = clientForm.path;
        for(Map.Entry<FormEvent, ClientAsyncEventExec> asyncExec : clientForm.asyncExecMap.entrySet()) {
            form.asyncExecMap.put(convertOrCast(asyncExec.getKey()), asyncConverter.convertOrCast(asyncExec.getValue()));
        }

        GContainer mainContainer = convertOrCast(clientForm.mainContainer);
        mainContainer.main = true;
        form.mainContainer = mainContainer;

        for (ClientGroupObject clientGroup : clientForm.groupObjects) {
            GGroupObject group = convertOrCast(clientGroup);
            form.groupObjects.add(group);
        }

        for (ClientPropertyDraw clientProperty : clientForm.propertyDraws) {
            GPropertyDraw property = convertOrCast(clientProperty);
            form.propertyDraws.add(property);
        }

        for (ClientRegularFilterGroup clientFilterGroup : clientForm.regularFilterGroups) {
            GRegularFilterGroup filterGroup = convertOrCast(clientFilterGroup);
            form.regularFilterGroups.add(filterGroup);
        }

        form.pivotColumns.addAll(convertPivotPropertiesList(clientForm.pivotColumns));
        form.pivotRows.addAll(convertPivotPropertiesList(clientForm.pivotRows));
        for(ClientPropertyDraw property : clientForm.pivotMeasures) {
            form.pivotMeasures.add(convertOrCast(property));
        }

        form.inputGroupObjects = new HashSet<>();
        for (ClientGroupObject groupObject : clientForm.inputGroupObjects) {
            form.inputGroupObjects.add(convertOrCast(groupObject));
        }

        return form;
    }

    private ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> convertPivotPropertiesList(List<List<ClientPropertyDrawOrPivotColumn>> pivotPropertiesList) {
        ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> gPivotPropertiesList = new ArrayList<>();
        for (List<ClientPropertyDrawOrPivotColumn> pivotPropertiesEntry : pivotPropertiesList) {
            ArrayList<GPropertyDrawOrPivotColumn> gPivotPropertiesEntry = new ArrayList<>();
            for(ClientPropertyDrawOrPivotColumn property : pivotPropertiesEntry) {
                gPivotPropertiesEntry.add(convertOrCast(property));
            }
            gPivotPropertiesList.add(gPivotPropertiesEntry);
        }
        return gPivotPropertiesList;
    }

    @Converter(from = ClientPivotColumn.class)
    public GPivotColumn convertAction(ClientPivotColumn pivotColumn) {
        return new GPivotColumn(pivotColumn.groupObject);
    }

    @Converter(from = FormScheduler.class)
    public GFormScheduler convertAction(FormScheduler scheduler) {
        return new GFormScheduler(scheduler.period, scheduler.fixed);
    }

    @Converter(from = FormEventClose.class)
    public GFormEventClose convertAction(FormEventClose formEventClose) {
        return new GFormEventClose(formEventClose.ok);
    }
}
