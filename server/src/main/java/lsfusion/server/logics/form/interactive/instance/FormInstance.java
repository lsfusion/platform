package lsfusion.server.logics.form.interactive.instance;

import com.google.common.base.Objects;
import com.google.common.base.Throwables;
import lsfusion.base.BaseUtils;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.heavy.OrderedMap;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.*;
import lsfusion.base.col.interfaces.mutable.add.MAddExclMap;
import lsfusion.base.col.interfaces.mutable.add.MAddSet;
import lsfusion.base.col.interfaces.mutable.mapvalue.ImOrderValueMap;
import lsfusion.base.col.interfaces.mutable.mapvalue.ThrowingFunction;
import lsfusion.base.lambda.E2Callable;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.interop.action.*;
import lsfusion.interop.form.DockedWindowFormType;
import lsfusion.interop.form.ModalityWindowFormType;
import lsfusion.interop.form.UpdateMode;
import lsfusion.interop.form.WindowFormType;
import lsfusion.interop.form.design.FontInfo;
import lsfusion.interop.form.event.ChangeSelection;
import lsfusion.server.logics.classes.ConcreteClass;
import lsfusion.server.logics.form.interactive.event.*;
import lsfusion.interop.form.object.table.grid.ListViewType;
import lsfusion.interop.form.object.table.grid.user.design.ColumnUserPreferences;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;
import lsfusion.interop.form.object.table.grid.user.design.GroupObjectUserPreferences;
import lsfusion.interop.form.object.table.grid.user.toolbar.ColumnStatistics;
import lsfusion.interop.form.object.table.grid.user.toolbar.FormGrouping;
import lsfusion.interop.form.object.table.grid.user.toolbar.StatisticsType;
import lsfusion.interop.form.order.Scroll;
import lsfusion.interop.form.print.FormPrintType;
import lsfusion.interop.form.property.Compare;
import lsfusion.interop.form.property.EventSource;
import lsfusion.server.base.caches.ManualLazy;
import lsfusion.server.base.controller.stack.ParamMessage;
import lsfusion.server.base.controller.stack.StackMessage;
import lsfusion.server.base.controller.stack.ThisMessage;
import lsfusion.server.base.controller.thread.AssertSynchronized;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.QueryEnvironment;
import lsfusion.server.data.caches.AbstractOuterContext;
import lsfusion.server.data.expr.Expr;
import lsfusion.server.data.expr.formula.FormulaExpr;
import lsfusion.server.data.expr.formula.FormulaUnionExpr;
import lsfusion.server.data.expr.formula.StringOverrideFormulaImpl;
import lsfusion.server.data.expr.key.KeyExpr;
import lsfusion.server.data.expr.query.GroupExpr;
import lsfusion.server.data.expr.query.GroupType;
import lsfusion.server.data.expr.query.SubQueryExpr;
import lsfusion.server.data.expr.value.StaticValueExpr;
import lsfusion.server.data.expr.value.ValueExpr;
import lsfusion.server.data.expr.where.classes.data.MatchWhere;
import lsfusion.server.data.query.Query;
import lsfusion.server.data.query.build.QueryBuilder;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.sql.lambda.SQLCallable;
import lsfusion.server.data.sql.lambda.SQLFunction;
import lsfusion.server.data.sql.lambda.SQLRunnable;
import lsfusion.server.data.sql.syntax.SQLSyntax;
import lsfusion.server.data.stat.Stat;
import lsfusion.server.data.type.ObjectType;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.NullValue;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.data.where.Where;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.controller.stack.SameThreadExecutionStack;
import lsfusion.server.logics.action.flow.FormChangeFlowType;
import lsfusion.server.logics.action.implement.ActionValueImplement;
import lsfusion.server.logics.action.interactive.UserInteraction;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.action.session.change.PropertyChange;
import lsfusion.server.logics.action.session.change.increment.IncrementChangeProps;
import lsfusion.server.logics.action.session.change.modifier.Modifier;
import lsfusion.server.logics.action.session.change.modifier.OverridePropSourceSessionModifier;
import lsfusion.server.logics.action.session.change.modifier.SessionModifier;
import lsfusion.server.logics.action.session.classes.change.UpdateCurrentClassesSession;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.data.LogicalClass;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.logics.classes.data.integral.DoubleClass;
import lsfusion.server.logics.classes.data.integral.IntegerClass;
import lsfusion.server.logics.classes.data.integral.IntegralClass;
import lsfusion.server.logics.classes.data.integral.NumericClass;
import lsfusion.server.logics.classes.data.time.DateClass;
import lsfusion.server.logics.classes.data.time.TimeSeriesClass;
import lsfusion.server.logics.classes.data.time.YearClass;
import lsfusion.server.logics.classes.user.BaseClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.ConcreteObjectClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.form.interactive.FormCloseType;
import lsfusion.server.logics.form.interactive.FormEventType;
import lsfusion.server.logics.form.interactive.ManageSessionType;
import lsfusion.server.logics.form.interactive.UpdateType;
import lsfusion.server.logics.form.interactive.action.FormOptions;
import lsfusion.server.logics.form.interactive.action.async.*;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapInput;
import lsfusion.server.logics.form.interactive.action.input.*;
import lsfusion.server.logics.form.interactive.changed.*;
import lsfusion.server.logics.form.interactive.controller.init.InstanceFactory;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.FormInstanceContext;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.interactive.design.object.GridPropertyView;
import lsfusion.server.logics.form.interactive.design.object.GridView;
import lsfusion.server.logics.form.interactive.design.object.TreeGroupView;
import lsfusion.server.logics.form.interactive.instance.design.*;
import lsfusion.server.logics.form.interactive.instance.filter.FilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.NotNullFilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.RegularFilterGroupInstance;
import lsfusion.server.logics.form.interactive.instance.filter.RegularFilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.UserFilterInstance;
import lsfusion.server.logics.form.interactive.instance.object.*;
import lsfusion.server.logics.form.interactive.instance.order.OrderInstance;
import lsfusion.server.logics.form.interactive.instance.property.*;
import lsfusion.server.logics.form.interactive.listener.CustomClassListener;
import lsfusion.server.logics.form.interactive.listener.FocusListener;
import lsfusion.server.logics.form.interactive.property.*;
import lsfusion.server.logics.form.stat.LimitOffset;
import lsfusion.server.logics.form.stat.print.FormReportManager;
import lsfusion.server.logics.form.stat.print.StaticFormReportManager;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
import lsfusion.server.logics.form.struct.filter.FilterEntityInstance;
import lsfusion.server.logics.form.struct.filter.RegularFilterGroupEntity;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.object.TreeGroupEntity;
import lsfusion.server.logics.form.struct.order.OrderEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.navigator.controller.env.FormContextQueryEnvironment;
import lsfusion.server.logics.navigator.controller.env.ChangesObject;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.classes.IsClassProperty;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.server.logics.property.implement.PropertyRevImplement;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.security.policy.SecurityPolicy;
import lsfusion.server.physics.admin.log.LogInfo;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.admin.profiler.ProfiledObject;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import javax.swing.*;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

import static lsfusion.base.BaseUtils.*;
import static lsfusion.interop.action.ServerResponse.CHANGE;
import static lsfusion.interop.action.ServerResponse.GROUP_CHANGE;
import static lsfusion.interop.action.ServerResponse.INPUT;
import static lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance.*;

// класс в котором лежит какие изменения произошли

// нужен какой-то объект который
//  разделит клиента и серверную часть кинув каждому свои данные
// так клиента волнуют панели на форме, список гридов в привязке, дизайн и порядок представлений
// сервера колышет дерево и св-ва предст. с привязкой к объектам

public class FormInstance extends ExecutionEnvironment implements ReallyChanged, ProfiledObject, AutoCloseable, ChangesObject {

    private final Function<ComponentView, PropertyObjectInstance<?>> GET_COMPONENT_SHOWIF =
            new Function<ComponentView, PropertyObjectInstance<?>>() {
                @Override
                public PropertyObjectInstance<?> apply(ComponentView key) {
                    return instanceFactory.getInstance(key.getShowIf());
                }
            };

    public final LogicsInstance logicsInstance;

    public final BusinessLogics BL;

    public final FormEntity entity;

    public final InstanceFactory instanceFactory;

    public final SecurityPolicy securityPolicy;

    private final ImOrderSet<GroupObjectInstance> groups;

    // собсно этот объект порядок колышет столько же сколько и дизайн представлений
    public final ImList<PropertyDrawInstance<?>> properties;

    public FormOptions options;

    public FormInstance recreatedForm;
    // the module of the code that opened the form (ExecutionContext.createAndRequestFormInstance) : its code is
    // compiled under it, it is recreated under it - a copy where its code was compiled (FormEntity.getRecreateLM)
    public EvalScriptingLogicsModule openerLM;

    // A form's init - its ON INIT, as it is created, and its first reading with the events of that reading, made with its
    // client data (RemoteForm.initClientData) unless the first changes optimization is off - runs in the request that
    // opens the form, and the open goes to the client in that request's answer, after what the init does there. So until
    // the client's first request for the form's changes (endInit), what the form addresses to its client waits
    // (interact):
    // - the opens of forms IN its containers, and its closing, are kept and run by that request, which its first actions
    //   ask the client for (RemoteForm.getFirstActions) - with nothing kept, the wait ends with the open;
    // - its closing is noted too (closedOnInit): closed as it is created - by its ON INIT -, the form is not sent at all,
    //   but read once and closed (readOnceAndClose, ExecutionContext.createAndRequestFormInstance).
    // Sacrificed: a form not sent - opened with no client (openFormsWithoutClient), closed by its ON INIT - runs none of
    // what is kept, nor does a form of the external form API (refused for now), which asks for no changes
    private List<SQLRunnable> initInteractions = new ArrayList<>(); // null - the init has ended
    public boolean closedOnInit;

    // an interaction with its own client, which the form may ask for during its init
    public void interact(SQLRunnable interaction) throws SQLException, SQLHandledException {
        if (initInteractions != null)
            initInteractions.add(interaction);
        else
            interaction.run();
    }

    public boolean hasInitInteractions() {
        return initInteractions != null && !initInteractions.isEmpty();
    }

    // the form's client has it: what the init kept runs, in the current request, and what the form addresses to its
    // client from now on goes at once
    public void endInit() throws SQLException, SQLHandledException {
        List<SQLRunnable> interactions = initInteractions;
        if (interactions == null) // ended before
            return;
        initInteractions = null;
        for (SQLRunnable interaction : interactions)
            interaction.run();
    }

    // read once, as a client gets its first changes - the events of that reading run -, and closed, with no client to show
    // it to: closed by its own ON INIT, or opened with no client (RemoteSessionContext)
    public void readOnceAndClose(ExecutionStack stack) throws SQLException, SQLHandledException {
        try {
            getChanges(stack, context);
        } finally { // a handler of the reading may fail: the form is closed all the same
            close();
        }
    }

    // "закэшированная" проверка присутствия в интерфейсе, отличается от кэша тем что по сути функция от mutable объекта
    // ... with the columns its own SHOWIF shows the property in, by the values of their objects - one of no objects where it is not
    // in COLUMNS, none where no SHOWIF of it has been read -; replaced whole: the lookups read it beside the form's queue
    private volatile Map<PropertyDrawInstance, ImSet<ImMap<ObjectInstance, Object>>> isShown = new HashMap<>();
    protected Set<PropertyDrawInstance> isStaticShown = new HashSet<>();
    protected Set<ComponentView> isComponentHidden = ConcurrentHashMap.newKeySet(); // the lookups read it beside the form's queue
    protected Set<ComponentView> isBaseComponentHidden = new HashSet<>();
    private static <T> boolean addShownHidden(Set<T> isShownHidden, T property, boolean shownHidden) {
        if(shownHidden)
            return !isShownHidden.add(property);
        return isShownHidden.remove(property);
    }

    private final boolean isSync;
    private final boolean isModal;
    private final boolean isEditing;

    public boolean isSync() {
        return isSync;
    }
    public boolean isModal() {
        return isModal;
    }

    public final boolean manageSession;
    
    private final Locale locale;

    private ImSet<ObjectInstance> objects;

    public boolean local = false; // временный хак для resolve'а, так как modifier очищается синхронно, а форма нет, можно было бы в транзакцию перенести, но там подмену modifier'а (resolveModifier) так не встроишь

    private ImSet<PropertyDrawInstance<?>> userPrefsHiddenProperties;

    // init form instance + some rare / deprecated branches
    public final FormInstanceContext context;

    public final FormContextQueryEnvironment env;

    public FormInstance(FormEntity entity, LogicsInstance logicsInstance, DataSession session, SecurityPolicy securityPolicy,
                        FocusListener focusListener, CustomClassListener classListener, ImMap<ObjectEntity, ? extends ObjectValue> mapObjects,
                        ExecutionStack stack, boolean interactive, boolean isExternal, Locale locale, FormOptions options) throws SQLException, SQLHandledException {
        WindowFormType type = options.getWindowFormType();
        this.isSync = options.syncType;
        this.isModal = type.isModal();
        this.isEditing = type.isEditing();

        this.session = session;
        this.entity = entity;
        this.logicsInstance = logicsInstance;
        this.BL = logicsInstance.getBusinessLogics();

        if(options.showReadonly)
            securityPolicy = securityPolicy.add(logicsInstance.getSecurityManager().getReadOnlySecurityPolicy(session));
        this.securityPolicy = securityPolicy;

        this.locale = locale;

        this.weakFocusListener = new WeakReference<>(focusListener);
        this.weakClassListener = new WeakReference<>(classListener);

        this.env = new FormContextQueryEnvironment(entity, session.env);

        FormInstanceContext context = new FormInstanceContext(entity, entity.view, securityPolicy, isUseBootstrap(), isContentWordWrap(), highlightDuplicateValue(), isNative(), isMobile(), logicsInstance.getDbManager(), getQueryEnv());
        this.context = context;
        instanceFactory = new InstanceFactory(context);

        groups = entity.getGroupsList().mapOrderSetValues(instanceFactory::getInstance);
        ImOrderSet<GroupObjectInstance> groupObjects = getOrderGroups();

        ImMap<GroupObjectEntity, ImSet<PropertyDrawEntity>> groupPivotProps = null;
        ImMap<GroupObjectEntity, ImSet<PropertyDrawEntity>> groupMeasureProps = null;
        for (int i = 0, size = groupObjects.size(); i < size; i++) {
            GroupObjectInstance groupObject = groupObjects.get(i);
            GroupObjectEntity groupEntity = groupObject.entity;

            groupObject.order = i;
            groupObject.setClassListener(classListener);
            if(groupObject.pageSize == null)
                groupObject.pageSize = entity.hasNoProperties(groupEntity) ? (entity.usedAsGroupColumn(groupEntity) ? 0 : 1) : Settings.get().getPageSizeDefaultValue();

            if(groupObject.viewType.isList()) {
                // should correspond RemoteForm.changeMode in general
                ListViewType listViewType = groupEntity.getListViewTypeValue();

                if (groupObject.entity.isEnableManualUpdate())
                    groupObject.setUpdateMode(UpdateMode.MANUAL);

                if(listViewType != ListViewType.GRID) {
                    if (listViewType == ListViewType.PIVOT) {
                        if(groupEntity.isAsyncInit()) // will wait for first changeGroupMode
                            groupObject.setUpdateMode(UpdateMode.MANUAL);
                        else {
                            // should correspond RemoteForm.changeMode method (block with changeGroupMode)
                            if (groupPivotProps == null) {
                                groupPivotProps = entity.getPivotGroupProps();
                                groupMeasureProps = entity.getPivotMeasureProps();
                            }
                            Function<PropertyDrawEntity, PropertyColumn> propToColumn = prop -> new PropertyColumn(instanceFactory.getInstance(prop), MapFact.EMPTY());

                            ImSet<PropertyColumn> pivotColumns = SetFact.EMPTY();
                            ImSet<PropertyDrawEntity> pivotProps = groupPivotProps.get(groupEntity);
                            if (pivotProps != null)
                                pivotColumns = pivotProps.mapSetValues(propToColumn);

                            ImSet<PropertyColumn> measureColumns = SetFact.EMPTY();
                            ImSet<PropertyDrawEntity> measureProps = groupMeasureProps.get(groupEntity);
                            if (measureProps != null)
                                measureColumns = measureProps.mapSetValues(propToColumn);

                            groupObject.changeGroupMode(GroupMode.create(pivotColumns, measureColumns, groupEntity.getPivotOptions().getAggregation(), instanceFactory));
                        }
                    }
                    changePageSize(groupObject, listViewType == ListViewType.CALENDAR ? 10 : 1000); // GStateTableView.getDefaultPageSize
                }

                changeListViewType(groupObject, listViewType);
            }
        }

        for (TreeGroupEntity treeGroup : entity.getTreeGroupsIt()) {
            instanceFactory.getInstance(treeGroup); // чтобы зарегить ссылки
        }

        ImOrderSet<PropertyDrawEntity> propertyDraws = (ImOrderSet<PropertyDrawEntity>) entity.getPropertyDrawsList();
        MList<PropertyDrawInstance<?>> mProperties = ListFact.mListMax(propertyDraws.size());
        for (PropertyDrawEntity<?, ?> propertyDrawEntity : propertyDraws)
            if (securityPolicy.checkPropertyViewPermission(propertyDrawEntity.getSecurityProperty())) {
                PropertyDrawInstance propertyDrawInstance = instanceFactory.getInstance(propertyDrawEntity);
                if (propertyDrawInstance.toDraw == null)
                    propertyDrawInstance.toDraw = instanceFactory.getInstance(propertyDrawEntity.getToDraw(entity));
                mProperties.add(propertyDrawInstance);
            }
        properties = mProperties.immutableList();

        ImSet<FilterEntityInstance> allFixedFilters = BaseUtils.immutableCast(entity.getFixedFilters());
        if (options.contextFilters != null)
            allFixedFilters = allFixedFilters.addExcl(options.contextFilters);
        ImMap<GroupObjectInstance, ImSet<FilterInstance>> fixedFilters = allFixedFilters.mapSetValues(value -> value.getInstance(instanceFactory)).group(key -> key.getApplyObject());
        for (int i = 0, size = fixedFilters.size(); i < size; i++)
            fixedFilters.getKey(i).fixedFilters = fixedFilters.getValue(i);
        for (GroupObjectInstance groupObject : groupObjects)
            groupObject.classFilter = new NotNullFilterInstance<>(FilterInstance.getPropertyObjectInstance(IsClassProperty.getProperty(getGridClasses(groupObject.objects))));

        for (RegularFilterGroupEntity filterGroupEntity : entity.getRegularFilterGroupsList()) {
            regularFilterGroups.add(instanceFactory.getInstance(filterGroupEntity));
        }

//        for(Property property : entity.asyncInitPropertyChanges)
//            asyncPropertyChanges.put(property, HasChanges.NULL);

        ImMap<GroupObjectInstance, ImOrderMap<OrderInstance, Boolean>> fixedOrders = entity.getFixedOrdersList().mapOrderKeys((Function<OrderEntity, OrderInstance>) value -> ((OrderEntity<?, ?>)value).getInstance(instanceFactory)).groupOrder(key -> key.getApplyObject());
        for (int i = 0, size = fixedOrders.size(); i < size; i++)
            fixedOrders.getKey(i).fixedOrders = fixedOrders.getValue(i);

        //устанавливаем фильтры и порядки по умолчанию...
        for (RegularFilterGroupInstance filterGroup : regularFilterGroups) {
            int defaultInd = filterGroup.entity.getDefaultFilterIndex();
            if (defaultInd >= 0 && defaultInd < filterGroup.filters.size()) {
                setRegularFilter(filterGroup, filterGroup.filters.get(defaultInd));
            }
        }

        for (GroupObjectInstance group : getGroups())
            group.setUserOrders(getDefaultOrders(group));

        this.userPrefsHiddenProperties = entity.getUserPrefsHiddenProperties().mapSetValues(instanceFactory::getInstance);

        this.session.registerForm(this);
        
        boolean adjNoCancel, adjManageSession;
        if(interactive) {
            int prevOwners = updateSessionOwner(true, stack);

            if(options.manageSession == ManageSessionType.AUTO)
                adjManageSession = heuristicManageSession(context, options.showReadonly, prevOwners, session.isNested());
            else
                adjManageSession = options.manageSession.isManageSession();

            if(options.noCancel == null)
                adjNoCancel = heuristicNoCancel(mapObjects);
            else
                adjNoCancel = options.noCancel;
        } else { // non-interactive form instance, used only by deprecated createFormInstance(FormEntity), will be removed in 8.0
            adjManageSession = false;
            adjNoCancel = false; // temp
        }

        this.manageSession = adjManageSession;
        environmentIncrement = createEnvironmentIncrement(options.syncType || adjManageSession, type, isExternal, adjNoCancel, adjManageSession, options.showDrop);

        this.options = options;

        // here it's tricky here, because of the forms aggregation (when the same form is aggregated twice), one data property can be used for several object instances
        // so we use the first just like in the getExEntity
        MMap<SessionDataProperty, Pair<GroupObjectInstance, GroupObjectRowProp>> mEnvironmentIncrementSources = MapFact.mMap(MapFact.keep());
        for (GroupObjectInstance groupObject : groupObjects) {
            ImMap<GroupObjectRowProp, PropertyRevImplement<ClassPropertyInterface, ObjectInstance>> props = groupObject.props;
            for(int i = 0, size = props.size(); i<size; i++)
                mEnvironmentIncrementSources.add((SessionDataProperty) props.getValue(i).property, new Pair<>(groupObject, props.getKey(i)));
        }
        environmentIncrementSources = mEnvironmentIncrementSources.immutable();
        
        if (!interactive) // non-interactive form instance, used only by deprecated createFormInstance(FormEntity), will be removed in 8.0
            getChanges(stack, context);

        processComponent(entity.view.getMainContainer());

        MExclMap<ObjectEntity, ObjectValue> mSeekCachedObjects = MapFact.mExclMap();
        for (GroupObjectInstance groupObject : groupObjects) {
            UpdateType updateType = groupObject.getUpdateType();
            if (updateType != UpdateType.PREV) {
                groupObject.seek(updateType, this, null);
            } else {
                for (ObjectInstance object : groupObject.objects) {
                    // ставим на объекты из cache'а
                    if (object.getBaseClass() instanceof CustomClass && classListener != null) {
                        CustomClass cacheClass = (CustomClass) object.getBaseClass();
                        Long objectID = classListener.getObject(cacheClass, entity, groupObject.entity);
                        mSeekCachedObjects.exclAdd(object.entity, session.getObjectValue(cacheClass, objectID));
                    }
                }
            }
        }
        mapObjects = MapFact.override(mSeekCachedObjects.immutable(), DataObject.filterDataObjects(mapObjects));
        for (int i = 0, size = mapObjects.size(); i < size; i++)
            seekObject(instanceFactory.getInstance(mapObjects.getKey(i)), mapObjects.getValue(i), stack);

        // the orders of the grid preferences the user has saved - the user's own, else everyone's -, before ON INIT,
        // which may set orders in its turn
        if (interactive) {
            FormUserPreferences userPreferences = loadUserPreferences();
            if (userPreferences != null) // a form with no name keeps no preferences
                for (GroupObjectInstance group : getGroups()) {
                    GroupObjectUserPreferences groupPreferences = userPreferences.getUsedPreferences(group.getSID());
                    if (groupPreferences != null)
                        group.setUserOrders(getPreferencesOrders(group, groupPreferences));
                }
        }

        fireOnInit(stack);

        ServerLoggers.remoteLifeLog("FORM OPEN : " + this);
    }

    public void changeListViewType(GroupObjectInstance groupObject, ListViewType listViewType) throws SQLException, SQLHandledException {
        setViewFilters(groupObject, Collections.emptySet());
        groupObject.changeListViewType(this, BL.LM.listViewType, listViewType);
    }

    public boolean setUserFilters(GroupObjectInstance groupObject, ImList<UserFilterInstance> filters) throws SQLException, SQLHandledException {
        boolean changed = groupObject.setUserFilters(filters);
        if(changed)
            updateRowProp(groupObject, GroupObjectRowProp.FILTER);
        return changed;
    }

    private void addRegularFilter(FilterInstance filter) throws SQLException, SQLHandledException {
        GroupObjectInstance groupObject = filter.getApplyObject();
        groupObject.addRegularFilter(filter);
        updateRowProp(groupObject, GroupObjectRowProp.FILTER);
    }

    private void removeRegularFilter(FilterInstance filter) throws SQLException, SQLHandledException {
        GroupObjectInstance groupObject = filter.getApplyObject();
        groupObject.removeRegularFilter(filter);
        updateRowProp(groupObject, GroupObjectRowProp.FILTER);
    }

    public void setViewFilters(GroupObjectInstance groupObject, Set<FilterInstance> filters) throws SQLException, SQLHandledException {
        if(groupObject.setViewFilters(filters))
            updateRowProp(groupObject, GroupObjectRowProp.FILTER);
    }

    public boolean setUserOrders(GroupObjectInstance groupObject, ImOrderMap<PropertyColumn, Boolean> orders) throws SQLException, SQLHandledException {
        boolean changed = groupObject.setUserOrders(orders);
        if(changed) {
            groupObject.applyOrders(this);
            updateRowProp(groupObject, GroupObjectRowProp.ORDER);
        }
        return changed;
    }

    // the rows are read by the new filters, orders or selection of a group when the form is read, while its property is
    // calculated by them at once, as it is once the data it reads changes: an action that comes before that reading - the
    // next call of a batch, a handler of the change, the rest of the action that made it - reads the property. Before the
    // first reading, and in a group updated by hand, it waits as the rows do
    public void updateRowProp(GroupObjectInstance groupObject, GroupObjectRowProp propType) throws SQLException, SQLHandledException {
        if(groupObject.keyTable != null) {
            if(groupObject.toUpdate() || groupObject.entity.isExplicitlyUsed(propType))
                getModifier().updateSource(new Pair<>(groupObject, propType), true, true);
            else
                groupObject.pendingUpdateRowProps.add(propType);
        }
    }

    // an object the filters and orders of other groups take by its value changed: the rows of a group itself and of the
    // groups below it in the tree are read for all the values of the object
    private void updateObjectRowProps(ObjectInstance object) throws SQLException, SQLHandledException {
        for (GroupObjectInstance group : getGroups())
            if(!object.objectInGrid(SetFact.singleton(group))) {
                if(group.getFilters().containsFn(filter -> filter.getObjects().contains(object)))
                    updateRowProp(group, GroupObjectRowProp.FILTER);
                if(group.orders.keys().containsFn(order -> order.getObjectInstances().toSet().contains(object)))
                    updateRowProp(group, GroupObjectRowProp.ORDER);
            }
    }

    public static class DiffForm {
        public final String type;
        public final FormEntity entity;
        public final String stackString;
        public final Boolean explicit;
        public final Boolean heur;

        public DiffForm(String type, FormEntity entity, String stackString, Boolean explicit, Boolean heur) {
            this.type = type;
            this.entity = entity;
            this.stackString = stackString;
            this.explicit = explicit;
            this.heur = heur;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            DiffForm diffForm = (DiffForm) o;
            return Objects.equal(type, diffForm.type) &&
                    Objects.equal(entity, diffForm.entity) &&
                    Objects.equal(stackString, diffForm.stackString) &&
                    Objects.equal(explicit, diffForm.explicit) &&
                    Objects.equal(heur, diffForm.heur);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(type, entity, stackString, explicit, heur);
        }
    }

    private boolean heuristicManageSession(FormInstanceContext context, boolean showReadOnly, int prevOwners, boolean isNested) {
        return prevOwners <= 0 && !showReadOnly && (!context.entity.hasNoChange(FormChangeFlowType.INSTANCE) || isNested);
    }

    private boolean heuristicNoCancel(ImMap<ObjectEntity, ? extends ObjectValue> mapObjects) {
        for(int i=0,size = mapObjects.size();i<size;i++) {
            ObjectEntity object = mapObjects.getKey(i);
            ObjectValue value = mapObjects.getValue(i);

            if (object.groupTo.isPanel() && value instanceof DataObject && !((DataObject) value).objectClass.inSet(object.baseClass.getUpSet()))
                return true;
        }
        return false;
    }

    private static IncrementChangeProps createEnvironmentIncrement(boolean showOk, WindowFormType type, boolean isExternal, boolean isAdd, boolean manageSession, boolean showDrop) throws SQLException, SQLHandledException {
        IncrementChangeProps environment = new IncrementChangeProps();
        environment.add(FormEntity.showOk, PropertyChange.STATIC(showOk));
        environment.add(FormEntity.isDocked, PropertyChange.STATIC(type instanceof DockedWindowFormType));
        environment.add(FormEntity.isEditing, PropertyChange.STATIC(type.isEditing()));
        environment.add(FormEntity.isAdd, PropertyChange.STATIC(isAdd));
        environment.add(FormEntity.isManageSession, PropertyChange.STATIC(manageSession));
        environment.add(FormEntity.isExternal, PropertyChange.STATIC(isExternal));
        environment.add(FormEntity.showDrop, PropertyChange.STATIC(showDrop));
        return environment;
    }

    public ImSet<GroupObjectInstance> getGroups() {
        return groups.getSet();
    }
    
    private void processComponent(ComponentView component) throws SQLException, SQLHandledException {
        if (component instanceof ContainerView) {
            ContainerView<?> container = (ContainerView) component;
            
            // `collapsed` on what has no collapse header - a platform-drawn child, one React draws - hides nothing
            if (container.isCollapsed() && container.isCollapsible()) {
                collapseContainer(container);
            }
            
            for (ComponentView childComponent : container.getChildrenIt()) {
                processComponent(childComponent);
            }
        } else if (component instanceof GridView) {
            // what a DESIGN puts into GRID(g) is in the grid's record, a container with no container of its own: it is
            // where its grid is, as for the design's other walks (GridView.findById)
            ContainerView<?> record = ((GridView) component).getRecord();
            if (record != null)
                processComponent(record);
        }
        
        // no tab strip shows what has a React place, so a design's `activated` means nothing there
        if (component.isActivated() && component.getReactPlace() == null) {
            activateTab(component);
        }
    } 

    public ImOrderSet<GroupObjectInstance> getOrderGroups() {
        return groups;
    }

    // the orders the form opens a group with (ORDERS); true - descending
    private ImOrderMap<PropertyColumn, Boolean> getDefaultOrders(GroupObjectInstance group) {
        MOrderExclMap<PropertyColumn, Boolean> mOrders = MapFact.mOrderExclMap();
        ImOrderMap<PropertyDrawEntity, Boolean> defaultOrders = entity.getDefaultOrdersList();
        for (int i = 0, size = defaultOrders.size(); i < size; i++) {
            PropertyDrawInstance<?> property = instanceFactory.getInstance(defaultOrders.getKey(i));
            if (property.toDraw == group)
                mOrders.exclAdd(new PropertyColumn(property, MapFact.EMPTY()), defaultOrders.getValue(i));
        }
        return mOrders.immutableOrder();
    }

    // the orders of the grid preferences a user has for a group: the columns sorted there, in their sort order - but a
    // property in columns, as a preference names no column; true - descending
    private ImOrderMap<PropertyColumn, Boolean> getPreferencesOrders(GroupObjectInstance group, GroupObjectUserPreferences preferences) {
        List<Map.Entry<String, ColumnUserPreferences>> sorted = new ArrayList<>();
        for (Map.Entry<String, ColumnUserPreferences> entry : preferences.getColumnUserPreferences().entrySet())
            if (entry.getValue().userSort != null && entry.getValue().userAscendingSort != null)
                sorted.add(entry);
        sorted.sort(Comparator.comparing(entry -> entry.getValue().userSort));

        MOrderExclMap<PropertyColumn, Boolean> mOrders = MapFact.mOrderExclMap();
        for (Map.Entry<String, ColumnUserPreferences> entry : sorted) {
            PropertyDrawInstance<?> property = getPropertyDraw(entry.getKey());
            if (property != null && property.toDraw == group && property.getColumnGroupObjects().isEmpty())
                mOrders.exclAdd(new PropertyColumn(property, MapFact.EMPTY()), !entry.getValue().userAscendingSort);
        }
        return mOrders.immutableOrder();
    }

    public FormUserPreferences loadUserPreferences() {
        if (!entity.isNamed()) {
            return null;
        }
        
        List<GroupObjectUserPreferences> goUserPreferences = new ArrayList<>();
        List<GroupObjectUserPreferences> goGeneralPreferences = new ArrayList<>();
        try {

            ObjectValue formValue = BL.reflectionLM.formByCanonicalName.readClasses(session, new DataObject(entity.getCanonicalName(), StringClass.get(100)));
            if (formValue.isNull())
                return null;
            DataObject formObject = (DataObject) formValue;

            KeyExpr propertyDrawExpr = new KeyExpr("propertyDraw");

            Long userId = (Long) BL.authenticationLM.currentUser.read(session);
            DataObject currentUser = session.getDataObject(BL.authenticationLM.user, userId);

            Expr customUserExpr = currentUser.getExpr();

            ImRevMap<String, KeyExpr> newKeys = MapFact.singletonRev("propertyDraw", propertyDrawExpr);

            QueryBuilder<String, String> query = new QueryBuilder<>(newKeys);
            Expr groupObjectPropertyDrawExpr = BL.reflectionLM.groupObjectPropertyDraw.getExpr(propertyDrawExpr);
            
            query.addProperty("propertySID", BL.reflectionLM.sidPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("groupObject", groupObjectPropertyDrawExpr);
            query.addProperty("groupObjectSID", BL.reflectionLM.sidGroupObject.getExpr(groupObjectPropertyDrawExpr));

            query.addProperty("generalShowPropertyName", BL.reflectionLM.nameShowPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalCaption", BL.reflectionLM.columnCaptionPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalPattern", BL.reflectionLM.columnPatternPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalWidth", BL.reflectionLM.columnWidthPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalFlex", BL.reflectionLM.columnFlexPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalOrder", BL.reflectionLM.columnOrderPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalSort", BL.reflectionLM.columnSortPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalAscendingSort", BL.reflectionLM.columnAscendingSortPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("generalHasUserPreferences", BL.reflectionLM.hasUserPreferencesGroupObject.getExpr(groupObjectPropertyDrawExpr));
            query.addProperty("generalFontSize", BL.reflectionLM.fontSizeGroupObject.getExpr(groupObjectPropertyDrawExpr));
            query.addProperty("generalPageSize", BL.reflectionLM.pageSizeGroupObject.getExpr(groupObjectPropertyDrawExpr));
            query.addProperty("generalHeaderHeight", BL.reflectionLM.headerHeightGroupObject.getExpr(groupObjectPropertyDrawExpr));
            query.addProperty("generalIsFontBold", BL.reflectionLM.isFontBoldGroupObject.getExpr(groupObjectPropertyDrawExpr));
            query.addProperty("generalIsFontItalic", BL.reflectionLM.isFontItalicGroupObject.getExpr(groupObjectPropertyDrawExpr));

            query.addProperty("userShowPropertyName", BL.reflectionLM.nameShowPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userCaption", BL.reflectionLM.columnCaptionPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userPattern", BL.reflectionLM.columnPatternPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userWidth", BL.reflectionLM.columnWidthPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userFlex", BL.reflectionLM.columnFlexPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userOrder", BL.reflectionLM.columnOrderPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userSort", BL.reflectionLM.columnSortPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userAscendingSort", BL.reflectionLM.columnAscendingSortPropertyDrawCustomUser.getExpr(propertyDrawExpr, customUserExpr));
            query.addProperty("userHasUserPreferences", BL.reflectionLM.hasUserPreferencesGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr));
            query.addProperty("userFontSize", BL.reflectionLM.fontSizeGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr));
            query.addProperty("userPageSize", BL.reflectionLM.pageSizeGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr));
            query.addProperty("userHeaderHeight", BL.reflectionLM.headerHeightGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr));
            query.addProperty("userIsFontBold", BL.reflectionLM.isFontBoldGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr));
            query.addProperty("userIsFontItalic", BL.reflectionLM.isFontItalicGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr));

            query.and(BL.reflectionLM.formPropertyDraw.getExpr(propertyDrawExpr).compare(formObject.getExpr(), Compare.EQUALS));
            query.and(BL.reflectionLM.hasUserPreferencesOverrideGroupObjectCustomUser.getExpr(groupObjectPropertyDrawExpr, customUserExpr).getWhere());

            ImOrderMap<ImMap<String, Object>, ImMap<String, Object>> result = query.execute(this);

            for (ImMap<String, Object> values : result.valueIt()) {
                readPreferencesValues(values, goGeneralPreferences, true);
                readPreferencesValues(values, goUserPreferences, false);
            }
        } catch (SQLException | SQLHandledException e) {
            throw Throwables.propagate(e);
        }

        return new FormUserPreferences(goGeneralPreferences, goUserPreferences);
    }

    public void refreshUPHiddenProperties(String groupObjectSID, String[] hiddenSids) {
        GroupObjectInstance go = getGroupObjectInstance(groupObjectSID);
        List<String> hiddenSidsList = new ArrayList<>(Arrays.asList(hiddenSids));
        
        Set<PropertyDrawInstance<?>> hiddenProps = new HashSet<>(userPrefsHiddenProperties.toJavaSet()); // removing from singleton is not supported
        
        for (PropertyDrawInstance property : userPrefsHiddenProperties) {
            if (property.toDraw == go && !property.getEntity().isRemove()) {
                if (!hiddenSidsList.contains(property.getSID())) {
                    hiddenProps.remove(property);        
                } else {
                    hiddenSidsList.remove(property.getSID());
                }
            }
        }

        for (String sid : hiddenSidsList) {
            PropertyDrawInstance prop = getPropertyDraw(sid);
            if (prop != null) {
                hiddenProps.add(prop);
            }
        }
        
        userPrefsHiddenProperties = SetFact.fromJavaSet(hiddenProps);
    }
    
    public void readPreferencesValues(ImMap<String, Object> values, List<GroupObjectUserPreferences> goPreferences, boolean general) {
        String prefix = general ? "general" : "user";
        String propertyDrawSID = values.get("propertySID").toString().trim();
        Long groupObjectPropertyDraw = (Long) values.get("groupObject");

        if (groupObjectPropertyDraw != null) {
            String groupObjectSID = (String) values.get("groupObjectSID");

            String hide = (String) values.get(prefix + "ShowPropertyName");
            Boolean needToHide = hide == null ? null : hide.trim().endsWith("Hide");
            String caption = (String) values.get(prefix + "Caption");
            String pattern = (String) values.get(prefix + "Pattern");
            Integer width = (Integer) values.get(prefix + "Width");
            Double flex = (Double) values.get(prefix + "Flex");
            Integer order = (Integer) values.get(prefix + "Order");
            Integer sort = (Integer) values.get(prefix + "Sort");
            Boolean userAscendingSort = (Boolean) values.get(prefix + "AscendingSort");
            ColumnUserPreferences columnPrefs = new ColumnUserPreferences(needToHide, caption, pattern, width, flex, order, sort, userAscendingSort != null ? userAscendingSort : (sort != null ? false : null), null);

            Integer pageSize = (Integer) values.get(prefix + "PageSize");
            Integer headerHeight = (Integer) values.get(prefix + "HeaderHeight");

            Object hasPreferences = values.get(prefix + "HasUserPreferences");
            Integer fontSize = (Integer) values.get(prefix + "FontSize");
            boolean isFontBold = values.get(prefix + "IsFontBold") != null;
            boolean isFontItalic = values.get(prefix + "IsFontItalic") != null;

            PropertyDrawInstance property = getPropertyDraw(propertyDrawSID);
            if(property == null) {
                //ServerLoggers.assertLog(false, "LoadUserPreferences property not found: " + propertyDrawSID);
            } else {
                if (userPrefsHiddenProperties.contains(property)) {
                    if (hasPreferences != null && (needToHide == null || !needToHide)) {
                        userPrefsHiddenProperties = userPrefsHiddenProperties.removeIncl(property);
                    }
                } else if (hasPreferences != null && needToHide != null && needToHide) {
                    userPrefsHiddenProperties = userPrefsHiddenProperties.addExcl(property);
                }
            }
            
            
            boolean prefsFound = false;
            for (GroupObjectUserPreferences groupObjectPreferences : goPreferences) {
                if (groupObjectPreferences.groupObjectSID.equals(groupObjectSID.trim())) {
                    groupObjectPreferences.getColumnUserPreferences().put(propertyDrawSID, columnPrefs);
                    if (!groupObjectPreferences.hasUserPreferences)
                        groupObjectPreferences.hasUserPreferences = hasPreferences != null;
                    if (groupObjectPreferences.fontInfo == null)
                        groupObjectPreferences.fontInfo = new FontInfo(null, fontSize, isFontBold, isFontItalic);
                    prefsFound = true;
                }
            }
            if (!prefsFound) {
                Map preferencesMap = new HashMap<>();
                preferencesMap.put(propertyDrawSID, columnPrefs);
                goPreferences.add(new GroupObjectUserPreferences(preferencesMap,
                        groupObjectSID.trim(),
                        new FontInfo(null, fontSize == null ? 0 : fontSize, isFontBold, isFontItalic),
                        pageSize, headerHeight, hasPreferences != null));
            }
        }    
    }

    public void saveUserPreferences(ExecutionStack stack, GroupObjectUserPreferences preferences, boolean forAllUsers, boolean completeOverride) {
        if (!entity.isNamed()) {
            return;
        }

        try (DataSession dataSession = session.createSession()) {
            // the settings of all users are saved only by a user the clients offer it to: one of a role that shows detailed info
            if ((forAllUsers || completeOverride) && BL.securityLM.showDetailedInfoUser.read(dataSession, BL.authenticationLM.currentUser.readClasses(dataSession)) == null)
                throw new RuntimeException(ThreadLocalContext.localize("{form.navigator.not.enough.permissions}"));

            List<DataObject> userObjectList = completeOverride ? readUserObjectList() : null;

            DataObject userObject = (!forAllUsers && !completeOverride) ? (DataObject) BL.authenticationLM.currentUser.readClasses(dataSession) : null;
            for (Map.Entry<String, ColumnUserPreferences> entry : preferences.getColumnUserPreferences().entrySet()) {
                ObjectValue propertyDrawObjectValue = BL.reflectionLM.propertyDrawByFormNameAndPropertyDrawSid.readClasses(
                        dataSession, new DataObject(entity.getCanonicalName(), StringClass.get(100)), new DataObject(entry.getKey(), StringClass.get(100)));
                if (propertyDrawObjectValue instanceof DataObject) {
                    DataObject propertyDrawObject = (DataObject) propertyDrawObjectValue;
                    ColumnUserPreferences columnPreferences = entry.getValue();
                    Long idShow = columnPreferences.userHide == null ? null : BL.reflectionLM.propertyDrawShowStatus.getObjectID(columnPreferences.userHide ? "Hide" : "Show");
                    if (completeOverride) {
                        for (DataObject user : userObjectList) {
                            changeUserColumnPreferences(columnPreferences, dataSession, idShow, propertyDrawObject, user);
                        }
                    }
                    if (forAllUsers) {
                        BL.reflectionLM.showPropertyDraw.change(idShow, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnCaptionPropertyDraw.change(columnPreferences.userCaption, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnPatternPropertyDraw.change(columnPreferences.userPattern, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnWidthPropertyDraw.change(columnPreferences.userWidth, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnFlexPropertyDraw.change(columnPreferences.userFlex, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnOrderPropertyDraw.change(columnPreferences.userOrder, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnSortPropertyDraw.change(columnPreferences.userSort, dataSession, propertyDrawObject);
                        BL.reflectionLM.columnAscendingSortPropertyDraw.change(columnPreferences.userAscendingSort, dataSession, propertyDrawObject);
                        BL.reflectionLM.inGridPropertyDraw.change(columnPreferences.inGrid, dataSession, propertyDrawObject);
                    } else if (!completeOverride) {
                        changeUserColumnPreferences(columnPreferences, dataSession, idShow, propertyDrawObject, userObject);
                    }
                } else {
                    throw new RuntimeException(ThreadLocalContext.localize(LocalizedString.createFormatted("{logics.error.object.not.found}", entry.getKey(), entity.getCanonicalName())));
                }
            }
            DataObject groupObjectObject = (DataObject) BL.reflectionLM.groupObjectSIDFormNameGroupObject.readClasses(dataSession, new DataObject(preferences.groupObjectSID, StringClass.get(100)), new DataObject(entity.getCanonicalName(), StringClass.get(100)));
            if (completeOverride) {
                for (DataObject user : userObjectList) {
                    changeUserGOPreferences(preferences, dataSession, groupObjectObject, user);
                }
            }
            if (forAllUsers) {
                BL.reflectionLM.hasUserPreferencesGroupObject.change(preferences.hasUserPreferences ? true : null, dataSession, groupObjectObject);
                BL.reflectionLM.fontSizeGroupObject.change(preferences.fontInfo.fontSize != -1 ? preferences.fontInfo.fontSize : null, dataSession, groupObjectObject);
                BL.reflectionLM.pageSizeGroupObject.change(preferences.pageSize, dataSession, groupObjectObject);
                BL.reflectionLM.headerHeightGroupObject.change(preferences.headerHeight, dataSession, groupObjectObject);
                BL.reflectionLM.isFontBoldGroupObject.change(preferences.fontInfo.isBold() ? true : null, dataSession, groupObjectObject);
                BL.reflectionLM.isFontItalicGroupObject.change(preferences.fontInfo.isItalic() ? true : null, dataSession, groupObjectObject);
            } else if (!completeOverride) {
                changeUserGOPreferences(preferences, dataSession, groupObjectObject, userObject);
            }
            
            dataSession.applyException(BL, stack);
        } catch (SQLException | SQLHandledException e) {
            throw Throwables.propagate(e);
        }
    }
    
    private void changeUserColumnPreferences(ColumnUserPreferences columnPreferences, DataSession dataSession, Long idShow, DataObject propertyDrawObject, DataObject user) throws SQLException, SQLHandledException {
        BL.reflectionLM.showPropertyDrawCustomUser.change(idShow, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnCaptionPropertyDrawCustomUser.change(columnPreferences.userCaption, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnPatternPropertyDrawCustomUser.change(columnPreferences.userPattern, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnWidthPropertyDrawCustomUser.change(columnPreferences.userWidth, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnFlexPropertyDrawCustomUser.change(columnPreferences.userFlex, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnOrderPropertyDrawCustomUser.change(columnPreferences.userOrder, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnSortPropertyDrawCustomUser.change(columnPreferences.userSort, dataSession, propertyDrawObject, user);
        BL.reflectionLM.columnAscendingSortPropertyDrawCustomUser.change(columnPreferences.userAscendingSort, dataSession, propertyDrawObject, user);
        BL.reflectionLM.inGridPropertyDrawCustomUser.change(columnPreferences.inGrid, dataSession, propertyDrawObject, user);
    }
    
    private void changeUserGOPreferences(GroupObjectUserPreferences preferences, DataSession dataSession, DataObject groupObject, DataObject user) throws SQLException, SQLHandledException {
        BL.reflectionLM.hasUserPreferencesGroupObjectCustomUser.change(preferences.hasUserPreferences ? true : null, dataSession, groupObject, user);
        BL.reflectionLM.fontSizeGroupObjectCustomUser.change(preferences.fontInfo.fontSize != -1 ? preferences.fontInfo.fontSize : null, dataSession, groupObject, user);
        BL.reflectionLM.pageSizeGroupObjectCustomUser.change(preferences.pageSize, dataSession, groupObject, user);
        BL.reflectionLM.headerHeightGroupObjectCustomUser.change(preferences.headerHeight, dataSession, groupObject, user);
        BL.reflectionLM.isFontBoldGroupObjectCustomUser.change(preferences.fontInfo.isBold() ? true : null, dataSession, groupObject, user);
        BL.reflectionLM.isFontItalicGroupObjectCustomUser.change(preferences.fontInfo.isItalic() ? true : null, dataSession, groupObject, user);
    }
    

    private List<DataObject> readUserObjectList() throws SQLException, SQLHandledException {
        List<DataObject> userObjectList = new ArrayList<>();
        KeyExpr customUserExpr = new KeyExpr("customUser");
        ImRevMap<String, KeyExpr> keys = MapFact.singletonRev("customUser", customUserExpr);
        QueryBuilder<String, String> query = new QueryBuilder<>(keys);
        query.and(BL.authenticationLM.loginCustomUser.getExpr(customUserExpr).getWhere());
        ImOrderMap<ImMap<String, DataObject>, ImMap<String, ObjectValue>> queryResult = query.executeClasses(this);
        for (ImMap<String, DataObject> values : queryResult.keyIt()) {
            userObjectList.add(values.get("customUser"));
        }
        return userObjectList;
    }

    public CustomClass getCustomClass(long classID) {
        return BL.LM.baseClass.findClassID(classID);
    }

    public final DataSession session;

    private final WeakReference<FocusListener> weakFocusListener;

    public FocusListener getFocusListener() {
        return weakFocusListener.get();
    }
    
    public LogInfo getLogInfo() {
        FocusListener focusListener = getFocusListener();
        if(focusListener != null)
            return focusListener.getLogInfo();

        return LogInfo.system; 
    }

    private final WeakReference<CustomClassListener> weakClassListener;

    public CustomClassListener getClassListener() {
        return weakClassListener.get();
    }

    @ManualLazy
    public ImSet<ObjectInstance> getObjects() {
        if (objects == null)
            objects = GroupObjectInstance.getObjects(getGroups());
        return objects;
    }

    // ----------------------------------- Поиск объектов по ID ------------------------------ //
    public GroupObjectInstance getGroupObjectInstance(int groupID) {
        for (GroupObjectInstance groupObject : getGroups())
            if (groupObject.getID() == groupID)
                return groupObject;
        return null;
    }

    public ObjectInstance getObjectInstance(int objectID) {
        for (ObjectInstance object : getObjects())
            if (object.getID() == objectID)
                return object;
        return null;
    }

    public ObjectInstance getObjectInstance(String sid) {
        for (ObjectInstance object : getObjects())
            if (object.getSID().equals(sid))
                return object;
        return null;
    }

    public PropertyDrawInstance getPropertyDraw(int propertyID) {
        for (PropertyDrawInstance property : properties)
            if (property.getID() == propertyID)
                return property;
        return null;
    }

    public RegularFilterGroupInstance getRegularFilterGroup(int groupID) {
        for (RegularFilterGroupInstance filterGroup : regularFilterGroups)
            if (filterGroup.getID() == groupID)
                return filterGroup;
        return null;
    }

    public GroupObjectInstance getGroupObjectInstance(String sid) {
        for (GroupObjectInstance groupObject : getGroups())
            if (groupObject.getSID().equals(sid))
                return groupObject;
        return null;
    }

    public GroupObjectInstance getGroupObjectInstanceIntegration(String sid) {
        for (GroupObjectInstance groupObject : getGroups())
            if (groupObject.getIntegrationSID().equals(sid))
                return groupObject;
        return null;
    }
    
    public PropertyDrawInstance getPropertyDraw(String sid) {
        for (PropertyDrawInstance property : properties)
            if (property.getSID().equals(sid))
                return property;
        return null;
    }

    public PropertyDrawInstance getPropertyDrawIntegration(String groupSID, String sid) {
        for (PropertyDrawInstance property : properties)
            if (((groupSID == null && property.toDraw == null) || (groupSID != null && property.toDraw != null && property.toDraw.getIntegrationSID().equals(groupSID)))
                    && sid.equals(property.getIntegrationSID()))
                return property;
        return null;
    }

    // ----------------------------------- Навигация ----------------------------------------- //

    public void changeGroupObject(GroupObjectInstance group, Scroll changeType, ChangeSelection changeSelection) throws SQLException, SQLHandledException {
        UpdateType updateType = null;

        switch (changeType) {
            case HOME:
                updateType = UpdateType.FIRST;
                break;
            case END:
                updateType = UpdateType.LAST;
                break;
        }

        group.seek(updateType, this, changeSelection);
    }

    public void selectAll(GroupObjectInstance group, List<ColumnSelection> columnSelections, ExecutionStack stack) throws SQLException, SQLHandledException {
        group.selectAll(this);

        changeSelection(columnSelections, stack);
    }

    public void changeValue(ObjectInstance object, ObjectValue changeValue, ExecutionStack stack) throws SQLException, SQLHandledException {
        if(object.changeValue(changeValue)) {
            if (object instanceof CustomObjectInstance)
                ((CustomObjectInstance) object).updateCurrentClass(session, this);
            object.updateValueProperty(this);
            updateObjectRowProps(object);

            fireObjectChanged(object, stack);
        }
    }

    public void expandCurrentGroupObject(ObjectInstance object) throws SQLException, SQLHandledException {
        GroupObjectInstance groupObject = object.groupTo;
        if (groupObject != null && groupObject.isInTree()) {
            for (GroupObjectInstance group : getOrderGroups()) {
                ImOrderSet<GroupObjectInstance> upGroups = group.getOrderUpTreeGroups();
                MExclMap<ObjectInstance, DataObject> mValue = MapFact.mExclMap();
                int upObjects = 0;
                if (group.parent != null) {
                    ImMap<ObjectInstance, DataObject> goValue = group.getGroupObjectValue();
                    upObjects += goValue.size();
                    mValue.exclAddAll(goValue);
                } else {
                    for (GroupObjectInstance goi : upGroups) {
                        if (goi != null && !goi.equals(group)) {
                            upObjects += goi.objects.size();
                            mValue.exclAddAll(goi.getGroupObjectValue());
                        }
                    }
                }
                ImMap<ObjectInstance, DataObject> value = mValue.immutable();
                if (!value.isEmpty() && value.size() == upObjects) { // проверка на то, что в каждом из верхних groupObject выбран какой-то объект
                    if (group.parent != null) {
                        group.expandCollapseDown(this, value, true);
                    } else {
                        group.getUpTreeGroup().expandCollapseDown(this, value, true);
                    }
                }
                if (group.equals(groupObject)) {
                    break;
                }
            }
        }
    }

    public List<RegularFilterGroupInstance> regularFilterGroups = new ArrayList<>();
    public Map<RegularFilterGroupInstance, RegularFilterInstance> regularFilterValues = new HashMap<>();

    // the filter groups whose filter was set during the request, which the form reports to the client (FormChanges)
    private ImSet<RegularFilterGroupInstance> updatedRegularFilterGroups = SetFact.EMPTY();

    // the filter selected in a filter group, null for none - as a client, FILTERGROUP or the form's default selects it;
    // the filter selected already changes nothing. Returns whether the selection changed
    public boolean setRegularFilter(RegularFilterGroupInstance filterGroup, RegularFilterInstance filter) throws SQLException, SQLHandledException {
        RegularFilterInstance prevFilter = regularFilterValues.get(filterGroup);
        if (filter == prevFilter)
            return false;

        if (prevFilter != null)
            removeRegularFilter(prevFilter.filter);

        if (filter == null) {
            regularFilterValues.remove(filterGroup);
        } else {
            regularFilterValues.put(filterGroup, filter);
            addRegularFilter(filter.filter);
        }

        updatedRegularFilterGroups = updatedRegularFilterGroups.merge(filterGroup);
        return true;
    }

    // -------------------------------------- Изменение данных ----------------------------------- //

    // пометка что изменились данные
    public boolean dataChanged = true;

    public <P extends PropertyInterface> DataObject addFormObject(CustomObjectInstance object, ConcreteCustomClass cls, DataObject pushed, ExecutionStack stack) throws SQLException, SQLHandledException {
        DataObject dataObject = session.addObjectAutoSet(cls, pushed, BL, getClassListener(), entity);

        for (FilterInstance filter : object.groupTo.getFilters(true))
            filter.resolveAdd(this, object, dataObject, stack);

        expandCurrentGroupObject(object);

        // todo : теоретически надо переделывать
        // нужно менять текущий объект, иначе не будет работать ImportFromExcelActionProperty
        seekObject(object, dataObject, stack);

        // меняем вид, если при добавлении может получиться, что фильтр не выполнится, нужно как-то проверить в общем случае
//      changeClassView(object.groupTo, ClassViewType.PANEL);

        dataChanged = true;

        return dataObject;
    }

    public void changeClass(PropertyObjectInterfaceInstance objectInstance, DataObject dataObject, ConcreteObjectClass cls) throws SQLException, SQLHandledException {
        if (objectInstance instanceof CustomObjectInstance) {
            CustomObjectInstance object = (CustomObjectInstance) objectInstance;

            object.changeClass(session, this, dataObject, cls);
            dataChanged = true;
        } else
            session.changeClass(objectInstance, dataObject, cls);
    }

    public void executeExternalEventAction(final PropertyDrawInstance<?> property, final ImMap<ObjectInstance, ? extends ObjectValue> keys, Function<AsyncEventExec, PushAsyncResult> asyncResult, final ExecutionStack stack, FormInstanceContext context, EventSource eventSource) throws SQLException, SQLHandledException {
        executeEventAction(property, CHANGE, keys, eventSource, asyncResult, stack, context);
    }

    // the call that asked for the change is refused, cancelled: nothing is shown of the user's own edit. A paste is not: its
    // contract is to skip the cells the form does not allow to change
    public static void delayNotAllowed(String reason, EventSource eventSource) {
        ThreadLocalContext.delayUserInteraction(EditNotPerformedClientAction.instance);
        if(eventSource != EventSource.PASTE)
            ThreadLocalContext.delayUserInteraction(new ControllerExceptionClientAction(reason, true));
    }

    @ThisMessage
    public void executeEventAction(final PropertyDrawInstance<?> property, String eventActionSID, final ImMap<ObjectInstance, ? extends ObjectValue> keys, EventSource eventSource, Function<AsyncEventExec, PushAsyncResult> asyncResult, final ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException {
        PropertyObjectInstance<?> propertyReadOnly = property.propertyReadOnly;
        SQLCallable<Boolean> checkReadOnly = propertyReadOnly != null ? () -> propertyReadOnly.getRemappedPropertyObject(keys, true).read(FormInstance.this) != null : null;

        ActionObjectEntity<?> eventActionEntity = property.entity.getCheckedEventAction(eventActionSID, eventSource, context, checkReadOnly);
        if(eventActionEntity == null) {
            delayNotAllowed("the form does not allow it - the property or action is read-only here, or the user has no permission for it", eventSource);
            return;
        }

        BL.LM.changeEventSource(this, eventSource);

        BL.LM.dropBeforeCanceled(this);
        fireChangeEvent(property, stack, keys, true);
        if(BL.LM.isBeforeCanceled(this))
            return;

        PushAsyncResult result = null;
        if(asyncResult != null) {
            AsyncEventExec asyncEventExec = property.getEntity().getAsyncEventExec(context, eventActionEntity, eventSource.isExternalChange());
            result = asyncResult.apply(asyncEventExec);
//            if(result == null) // in case of paste can be null
//                return;
        }

        final ActionObjectInstance remappedEventAction = instanceFactory.getInstance(eventActionEntity).getRemappedPropertyObject(keys, true);
        remappedEventAction.execute(FormInstance.this, stack, result, property, FormInstance.this);

        fireChangeEvent(property, stack, keys, false);
    }

    public GroupObjectInstance.SeekOrderObjects getOrderGroupObjectValue(GroupObjectInstance groupObject) throws SQLException, SQLHandledException {
        return groupObject.getOrderGroupObjectValue(session.sql, getQueryEnv(), getModifier(), BL.LM.baseClass, this);
    }

    public void pasteExternalTable(List<PropertyDrawInstance> properties, List<ImMap<ObjectInstance, ObjectValue>> columnKeys, List<List<byte[]>> values, ArrayList<ArrayList<String>> rawValues, boolean forceGroupChange, ExecutionStack stack, FormInstanceContext context) throws SQLException, IOException, SQLHandledException {
        if (columnKeys.stream().allMatch(key -> key == null)) // no column the form shows: no rows are added either
            return;
        GroupObjectInstance groupObject = properties.get(0).toDraw;
        ImOrderSet<ImMap<ObjectInstance, DataObject>> executeList = groupObject != null ? getOrderGroupObjectValue(groupObject).executeOrders(session.sql, getQueryEnv(), getModifier(), BL.LM.baseClass, values.size(), true, this).keyOrderSet() :
                SetFact.singletonOrder(MapFact.EMPTY()); // a property without objects is drawn in the panel, so its single value is pasted with no keys

        //создание объектов
        int availableQuantity = executeList.size();
        if (availableQuantity < values.size()) {
            executeList = executeList.addOrderExcl(groupObject.createObjects(session, this, values.size() - availableQuantity, stack));
        }

        for (int i = 0; i < properties.size(); i++) {
            if (columnKeys.get(i) == null) // a column the form does not show
                continue;
            PropertyDrawInstance property = properties.get(i);

            ImOrderValueMap<ImMap<ObjectInstance, DataObject>, Pair<Object, String>> mvPasteRows = executeList.mapItOrderValues();
            for (int j = 0; j < executeList.size(); j++) {
                Object value = deserializeObject(values.get(j).get(i));
                mvPasteRows.mapValue(j, new Pair<>(value, rawValues.get(j).get(i)));
            }

            // the client learns of a dropped selection from the answer, so it may paste into rows not selected any more,
            // and a group change with none selected changes every row
            boolean groupChange = forceGroupChange && groupObject.hasRowSelection();
            executePasteAction(property, columnKeys.get(i), mvPasteRows.immutableValueOrder(), groupChange, stack, context);
        }
    }

    public Pair<List<List<byte[]>>, ArrayList<ArrayList<String>>> copyExternalTable(List<PropertyDrawInstance> properties, List<ImMap<ObjectInstance, DataObject>> columnKeys, FormInstanceContext context) throws SQLException, SQLHandledException, IOException {
        GroupObjectInstance groupObject = properties.get(0).toDraw;

        // Create KeyExpr map for query
        ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(groupObject.objects);

        // Get SELECT and FILTER properties
        // Create WHERE clause: SELECT AND FILTER
        Where where = groupObject.props.get(GroupObjectRowProp.SELECT).mapExpr(mapKeys, getModifier()).getWhere().and(
                        groupObject.props.get(GroupObjectRowProp.FILTER).mapExpr(mapKeys, getModifier()).getWhere());

        // Build properties map with index and property expressions
        MExclMap<Integer, Expr> mPropertyExprs = MapFact.mExclMap(properties.size());
        for (int i = 0; i < properties.size(); i++) {
            ImMap<ObjectInstance, Expr> fullKeys = MapFact.addExcl(mapKeys, columnKeys.get(i).mapValues(value -> value.getExpr()));

            mPropertyExprs.exclAdd(i, ((PropertyDrawInstance<?>) properties.get(i)).getValueProperty().getExpr(fullKeys, getModifier()));
        }

        // Get order expressions from groupObject.orders
        ImOrderMap<Expr, Boolean> orderExprs = groupObject.orders.mapMergeOrderKeysEx(
            (ThrowingFunction<OrderInstance, Expr, SQLException, SQLHandledException>) value -> value.getExpr(mapKeys, getModifier())
        );

        // Execute query
        Query<ObjectInstance, Integer> query = new Query<>(mapKeys, mPropertyExprs.immutable(), where);
        ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<Integer, ObjectValue>> result =
            query.executeClasses(session.sql, getQueryEnv(), BL.LM.baseClass, orderExprs);

        // Transform results into List<List<byte[]>> and ArrayList<ArrayList<String>>
        List<List<byte[]>> values = new ArrayList<>();
        ArrayList<ArrayList<String>> rawValues = new ArrayList<>();

        for (ImMap<Integer, ObjectValue> row : result.valueIt()) {
            List<byte[]> valueRow = new ArrayList<>();
            ArrayList<String> rawValueRow = new ArrayList<>();

            for (int i = 0; i < properties.size(); i++) {
                PropertyDrawInstance<?> property = properties.get(i);

                ObjectValue objectValue = row.get(i);
                Object value = objectValue.getValue();

                // Serialize value (for client-side processing)
                valueRow.add(serializeObject(value));

                // Format value as string (rawValue for clipboard)
                String stringValue = null;
                if (value != null) {
                    Type pasteType = property.entity.getPasteType(context);
                    if(pasteType == null)
                        pasteType = objectValue.getType();
                    try {
                        stringValue = pasteType.formatUI(value);
                    } catch (Exception e) {
                        stringValue = value.toString();
                    }
                }
                rawValueRow.add(stringValue);
            }

            values.add(valueRow);
            rawValues.add(rawValueRow);
        }

        return new Pair<>(values, rawValues);
    }

    public void pasteMulticellValue(Map<PropertyDrawInstance, ImOrderMap<ImMap<ObjectInstance, ObjectValue>, Pair<Object, String>>> cellsValues, ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException {
        for (Entry<PropertyDrawInstance, ImOrderMap<ImMap<ObjectInstance, ObjectValue>, Pair<Object, String>>> e : cellsValues.entrySet()) { // бежим по ячейкам
            PropertyDrawInstance property = e.getKey();
            executePasteAction(property, null, e.getValue(), false, stack, context);
        }
    }

    private static InputResult getPasteResult(Object value, ConcreteClass concreteClass) {
        return InputResult.singleValue(value, concreteClass);
    }

    private void executePasteAction(PropertyDrawInstance<?> property, ImMap<ObjectInstance, ObjectValue> columnKey, ImOrderMap<? extends ImMap<ObjectInstance, ? extends ObjectValue>, Pair<Object, String>> pasteRows, boolean forceGroupChange, ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException {
        if (!pasteRows.isEmpty()) {
            String actionSID = forceGroupChange ? GROUP_CHANGE : CHANGE;
            for (int i = 0, size = pasteRows.size(); i < size; i++) {
                ImMap<ObjectInstance, ? extends ObjectValue> key = pasteRows.getKey(i);
                Pair<Object, String> value = pasteRows.getValue(i);
                if (columnKey != null) {
                    key = MapFact.addExcl(key, columnKey);
                }
                Type propType = property.isProperty(context) ? property.entity.getPasteType(context) : null;
                executeEventAction(property, actionSID, key, EventSource.PASTE, asyncEventExec -> asyncEventExec instanceof AsyncInput ?
                        new PushAsyncInput(getPasteResult(value.first, ((AsyncInput) asyncEventExec).changeType)) :
                        new PushExternalInput(type -> {
                            Object paste;
                            if(propType != null && type.getCompatible(propType) != null)
                                paste = value.first;
                            else {
                                try {
                                    // actually this method is used only when INPUT type does not coincide with the render type (otherwise parsing is made on the client)
                                    // so we won't use any pattern here
                                    paste = type.parseUI(value.second);
                                } catch (ParseException e) {
                                    paste = null;
                                }
                            }
                            return getPasteResult(paste, type);
                        }), stack, context);
            }
        }
    }

    // aggregate over the same rows a group change would target - the marked rows if any, all filtered otherwise (see Action.getGroupChange)
    private Where getSelectionWhere(GroupObjectInstance group, ImRevMap<ObjectInstance, KeyExpr> mapKeys) throws SQLException, SQLHandledException {
        return instanceFactory.getInstance(group.entity.getGroupChangeSelectProperty()).getExpr(mapKeys, getModifier()).getWhere();
    }

    // the row of a list group - not in a tree, not grouped (a pivot), whose rows are its objects - named by its
    // objects' values, which the client may not have read: the objects of those values where the group's list has them
    // now, its filters, the user's too, leaving them -, null where it has none. An object of a custom class, named by
    // its id, of its stored class, as a grid's keys are (Query.executeClasses) and the form's objects
    // (DataObject.refresh) - `unknown` for one made in the session, as DataSession.addObject makes it and the session
    // keys its changes; its class in the session is apart (DataSession.getCurrentClass), and a key of that class would
    // not meet its changes -, of a built-in class the value itself, the group's where, read in the form's session,
    // finding one not saved yet too. And null while the form does not send the group's rows - it is hidden, or updated
    // by hand -: the client would not learn the group's current objects then, and a call after it would take the ones
    // it shows
    public ImMap<ObjectInstance, DataObject> readGroupObjectRow(GroupObjectInstance group, ImMap<ObjectInstance, Object> values) throws SQLException, SQLHandledException {
        if (!group.viewType.isList() || group.isInTree() || group.setGroupMode != null || isHidden(group) || !group.toUpdate())
            return null;
        MExclMap<ObjectInstance, DataObject> mRow = MapFact.mExclMap();
        for (ObjectInstance object : group.getOrderObjects()) {
            Object value = values.get(object);
            if (value == null)
                return null;
            mRow.exclAdd(object, session.getDataObject(object.getBaseClass(), value));
        }
        ImMap<ObjectInstance, DataObject> row = mRow.immutable();
        return new Query<Object, Object>(MapFact.EMPTYREV(), group.getWhere(row.mapValues(value -> value.getExpr()), getModifier())).execute(this).isEmpty() ? null : row;
    }

    private ImMap<ObjectInstance, Expr> overrideColumnKeys(ImRevMap<ObjectInstance, KeyExpr> mapKeys, ImMap<ObjectInstance, ? extends ObjectValue> columnKeys) {
        // замещение с добавлением
        return MapFact.override(mapKeys, columnKeys.mapValues(ObjectValue::getExpr));
    }

    // the statistics of the rows a group change would target (getSelectionWhere), those asked, in one query: their count,
    // or of a column of them - of a number - the sum, or all the statistics its class has (ColumnStatistics)
    public ColumnStatistics getStatistics(GroupObjectInstance groupObject, StatisticsType asked, PropertyDrawInstance<?> propertyDraw, ImMap<ObjectInstance, ? extends ObjectValue> columnKeys) throws SQLException, SQLHandledException {
        ImRevMap<ObjectInstance, KeyExpr> mapKeys = groupObject.getMapKeys();
        Where where = getSelectionWhere(groupObject, mapKeys);

        // the column's values on the rows, and its class - none for the count, which names no column and asks nothing of one
        Expr expr = null, selected = null;
        Type type = null;
        if (propertyDraw != null) {
            PropertyObjectInstance<?> property = propertyDraw.getSumProperty();
            expr = property.getExpr(overrideColumnKeys(mapKeys, columnKeys), getModifier());
            selected = expr.and(where);
            type = property.getType();
        }
        boolean number = type instanceof IntegralClass;
        boolean amount = number && !(type instanceof YearClass); // a year has no average, median, negatives
        boolean ordered = number || type instanceof TimeSeriesClass || type instanceof StringClass;
        boolean counted = ordered || type instanceof ObjectType;
        boolean threeState = type instanceof LogicalClass && ((LogicalClass) type).threeState;

        boolean all = asked == StatisticsType.ALL;
        boolean count = all || asked == StatisticsType.COUNT;
        boolean sum = all ? amount : asked == StatisticsType.SUM; // a year's too where it is asked alone, as the toolbar's sum always gave it

        QueryBuilder<Object, String> query = new QueryBuilder<>(MapFact.EMPTYREV());
        if (count)
            query.addProperty("rows", GroupExpr.create(MapFact.EMPTY(), ValueExpr.COUNT, where, GroupType.SUM, MapFact.EMPTY()));
        // the database's SUM, read as a NUMERIC of any size, a DOUBLE's as a DOUBLE: the platform's SUM sums INTEGERs as an
        // INTEGER, which overflows, and takes a sum near zero for none (notZero)
        if (sum)
            query.addProperty("sum", GroupExpr.create(MapFact.EMPTY(), ListFact.singleton(selected), MapFact.EMPTYORDER(), false,
                    GroupType.CUSTOM("SUM", false, type instanceof DoubleClass ? (DoubleClass) type : NumericClass.defaultNumeric, false), MapFact.EMPTY(), false));
        if (all) {
            query.addProperty("filled", GroupExpr.create(MapFact.EMPTY(), ValueExpr.COUNT, where.and(expr.getWhere()), GroupType.SUM, MapFact.EMPTY()));
            if (threeState)
                query.addProperty("checked", GroupExpr.create(MapFact.EMPTY(), ValueExpr.COUNT, where.and(expr.compare(new StaticValueExpr(true, LogicalClass.threeStateInstance), Compare.EQUALS)), GroupType.SUM, MapFact.EMPTY()));
            if (counted) {
                KeyExpr value = new KeyExpr("value");
                Expr frequency = GroupExpr.create(MapFact.singleton("value", expr), ValueExpr.COUNT, where, GroupType.SUM, MapFact.singleton("value", value));
                Where valueWhere = frequency.getWhere();
                query.addProperty("distinct", GroupExpr.create(MapFact.EMPTY(), ValueExpr.COUNT, valueWhere, GroupType.SUM, MapFact.EMPTY()));
                if (ordered) { // an object's most frequent value would be its id
                    query.addProperty("mostFrequent", GroupExpr.create(MapFact.EMPTY(), ListFact.toList(ValueExpr.get(valueWhere), value),
                            MapFact.toOrderMap(frequency, false, value, true), false, GroupType.LAST, MapFact.EMPTY(), false)); // the least of several
                    query.addProperty("mostFrequentCount", GroupExpr.create(MapFact.EMPTY(), frequency, valueWhere, GroupType.MAX, MapFact.EMPTY()));
                    query.addProperty("min", GroupExpr.create(MapFact.EMPTY(), expr, where, GroupType.MIN, MapFact.EMPTY()));
                    query.addProperty("max", GroupExpr.create(MapFact.EMPTY(), expr, where, GroupType.MAX, MapFact.EMPTY()));
                }
            }
            if (amount) {
                // the database's AVG, with two digits after the point at least
                IntegralClass<?> integral = (IntegralClass<?>) type;
                int scale = Math.max(integral.getScale(), 2);
                DataClass<?> averageClass = integral instanceof DoubleClass ? integral : NumericClass.get(integral.getWhole() + scale, scale);
                query.addProperty("average", GroupExpr.create(MapFact.EMPTY(), ListFact.singleton(selected), MapFact.EMPTYORDER(), false,
                        GroupType.CUSTOM("AVG", false, averageClass, false), MapFact.EMPTY(), false));
                // percentile_cont takes and gives a DOUBLE: a big LONG or NUMERIC loses precision; the first expression is the conditions on the rows, as LAST's
                query.addProperty("median", GroupExpr.create(MapFact.EMPTY(), ListFact.toList(ValueExpr.TRUE, new StaticValueExpr(0.5, DoubleClass.instance)),
                        MapFact.singletonOrder(selected, false), true, GroupType.CUSTOM("percentile_cont", true, DoubleClass.instance, false), MapFact.EMPTY(), false));
                query.addProperty("negative", GroupExpr.create(MapFact.EMPTY(), ValueExpr.COUNT, where.and(expr.compare(new StaticValueExpr(0, IntegerClass.instance), Compare.LESS)), GroupType.SUM, MapFact.EMPTY()));
            }
            if (type instanceof StringClass && !((StringClass) type).length.isUnlimited()) { // a text's length tells little, and reads the whole text
                Expr length = FormulaExpr.createCustomFormula("char_length(prm1)", IntegerClass.instance, expr);
                query.addProperty("minLength", GroupExpr.create(MapFact.EMPTY(), length, where, GroupType.MIN, MapFact.EMPTY()));
                query.addProperty("maxLength", GroupExpr.create(MapFact.EMPTY(), length, where, GroupType.MAX, MapFact.EMPTY()));
            }
        }
        ImMap<String, Object> result = query.execute(this).getValue(0);

        Object min = result.get("min");
        Object max = result.get("max");
        Number range = null;
        if (min != null) {
            if (type instanceof TimeSeriesClass) // the days between two dates, the time between two times
                range = (type instanceof DateClass ? Duration.ofDays(ChronoUnit.DAYS.between((LocalDate) min, (LocalDate) max)) : Duration.between((Temporal) min, (Temporal) max)).toMillis();
            else if (type instanceof DoubleClass)
                range = (Double) max - (Double) min;
            else if (number)
                range = new BigDecimal(max.toString()).subtract(new BigDecimal(min.toString()));
        }

        // a count of no rows is NULL, as any sum of the platform's that is zero (notZero)
        Long filled = all ? nvl((Long) result.get("filled"), 0L) : null;
        Long checked = all && type instanceof LogicalClass ? (threeState ? nvl((Long) result.get("checked"), 0L) : filled) : null; // a BOOLEAN has no other value
        Long distinct = all && counted ? nvl((Long) result.get("distinct"), 0L) : null;
        Long negative = all && amount ? nvl((Long) result.get("negative"), 0L) : null;
        return new ColumnStatistics(count ? nvl((Long) result.get("rows"), 0L) : null, filled, checked,
                distinct, result.get("mostFrequent"), (Long) result.get("mostFrequentCount"), min, max, range,
                sum ? nvl((Number) result.get("sum"), 0) : null, (Number) result.get("average"), (Number) result.get("median"), negative,
                (Integer) result.get("minLength"), (Integer) result.get("maxLength"));
    }

    private enum HasChanges {
        HAS, NO, NULL;

        public static HasChanges toHasChanges(Boolean b) {
            return b != null ? (b ? HAS : NO) : NULL;
        }

        public Boolean toBoolean() {
            switch (this) {
                case HAS:
                    return true;
                case NO:
                    return false;
            }
            return null;
        }

    }

    // later it would be better if this map is automatically cleaned / filled some way (see proceedAllEventActions in FormEntity.finalizaeAroundInit)
    private Map<Property, HasChanges> asyncPropertyChanges = new ConcurrentHashMap<>();
    // thread-safe
    private void updateAsyncPropertyChanges() throws SQLException, SQLHandledException {
        for(Property property : asyncPropertyChanges.keySet())
            updateAsyncPropertyChanges(property);
    }
    // thread-safe
    private <P extends PropertyInterface> boolean updateAsyncPropertyChanges(Property property) throws SQLException, SQLHandledException {
        // something more efficient like isReallyChange could be used (passing inputvaluelist), but so far it doesn't seem to be reall necessary
        boolean hasChanges = property.hasChanges(getModifier());
        asyncPropertyChanges.put(property, HasChanges.toHasChanges(hasChanges));
        return hasChanges;
    }
    // true - has, false - has not, null - not sure, not thread-safe
    private Boolean hasOptimisticAsyncChanges(Property property) {
        if(asyncPropertyChanges.containsKey(property))
            return asyncPropertyChanges.get(property).toBoolean();

        asyncPropertyChanges.put(property, HasChanges.NULL);
        return null;
    }

    public static <P extends PropertyInterface> PropertyAsync<P>[] getAsyncValues(InputValueList<P> list, ExecutionContext<?> context, String value, int neededCount, AsyncMode asyncMode) throws SQLException, SQLHandledException {
        DataSession session = context.getSession();
        return getAsyncValues(list, session.sql, session.env, session.baseClass, context.getModifier(), () -> () -> context, value, neededCount, asyncMode);
    }

    public static <P extends PropertyInterface> PropertyAsync<P>[] getAsyncValues(InputValueList<P> list, SQLSession sql, QueryEnvironment env, BaseClass baseClass, Modifier modifier, E2Callable<ExecContext, SQLException, SQLHandledException> contextSupplier, String value, int neededCount, AsyncMode asyncMode) throws SQLException, SQLHandledException {
        Settings settings = Settings.get();

        if(list instanceof InputActionValueList) {
            try(ExecContext execContext = contextSupplier.call()) {
                ExecutionContext<?> context = execContext.getContext();
                BaseLogicsModule lm = context.getBL().LM;
                // the session may be the one of the form, with the values offered the last time
                context.getSession().dropChanges((SessionDataProperty) lm.inputList.property);
                context.getSession().dropChanges((SessionDataProperty) lm.displayInputList.property);

                ((InputActionValueList<P>) list).execute(value, context);

                ImOrderMap<ImMap<Integer, Object>, ImMap<Integer, Object>> asyncs = LP.readAll(new LP[]{lm.inputList, lm.displayInputList}, context.getEnv());

                assert !asyncMode.isObjects();
                ImMap<Integer, PropertyAsync<P>> resultList = asyncs.getMap().mapKeyValues(key -> (Integer) key.singleValue(), valueResult -> {
                    String rawString = (String) valueResult.get(0);
                    return new PropertyAsync<>(nvl((String) valueResult.get(1), rawString), rawString, null);
                });
                return resultList.sort().valuesList().toArray(new PropertyAsync[resultList.size()]);
            }
        }

        InputPropertyValueList<P> propertyList = (InputPropertyValueList<P>) list;

        boolean highlight = propertyList.isHighlight();

        InputListExpr<P> listExprKeys = propertyList.getListExpr(modifier, asyncMode);

        Expr listExpr = listExprKeys.expr;
        if(!value.isEmpty()) {
            Where filter;
            if (Settings.get().isInputListSearchInsteadOfContains())
                filter = listExpr.compare(new DataObject(value), Compare.MATCH);
            else
                filter = listExpr.compare(new DataObject(FilterInstance.needWrapContains(value, true) ? FilterInstance.wrapContains(value) : value), Compare.CONTAINS);
            listExpr = listExpr.and(filter);
        }

        if(listExprKeys.orders.isEmpty()) {
            double extraReadCoeff = settings.getAsyncValuesExtraReadCoeff();
            double statDegree = settings.getStatDegree();
            int maxLimitRead = settings.getAsyncValuesMaxReadCount();

            double estDistinctRate = (asyncMode.isValues() ? propertyList.getSelectStat().getCount() : 1) * extraReadCoeff;
            int estNeededRead = (int) BaseUtils.min(((double) neededCount * estDistinctRate), maxLimitRead);
            while (estNeededRead <= maxLimitRead) {
                // t(o) = LIMIT estX BY t(o)
                long ceilEstNeedRead = new Stat((long) estNeededRead, true).getCount(); // we use "degreed" value instead of actual value, to have more granular caches
                Pair<PropertyAsync<P>[], Long> result = getAsyncValues(sql, env, baseClass, SubQueryExpr.create(listExpr, false, (int) ceilEstNeedRead), MapFact.EMPTYORDER(), listExprKeys.mapKeys, asyncMode, neededCount, value, highlight);
                PropertyAsync<P>[] resultValues = result.first;
                long count = result.second;

                boolean foundNeeded = resultValues.length >= neededCount;
                if (foundNeeded || // found it
                        count < estNeededRead) { // or we've read all the records, no need to read more
                    // if we're looking for objects (strict mode) we have to check if there is the exact match (otherwise it won't be possible to enter such value)
                    if (asyncMode.isStrict()) {
                        int valueIndex = getValueIndex(resultValues, value);
                        if (foundNeeded && valueIndex < 0 && !value.isEmpty()) {
                            ImMap<P, DataObject> asyncKey = getAsyncKey(listExprKeys, sql, env, baseClass, new DataObject(value));
                            if (asyncKey != null)
                                resultValues = BaseUtils.addElement(new PropertyAsync<>("<b>" + value + "</b>", value, asyncMode.isObjects() ? asyncKey : null), resultValues, PropertyAsync[]::new);
                        } else if(valueIndex > 0) {
                            // somewhy postgres doesn't give the equal value the highest rank, so we move it to the top
                            PropertyAsync<P> equalValue = resultValues[valueIndex];
                            resultValues[valueIndex] = resultValues[0];
                            resultValues[0] = equalValue;
                        }
                    }
                    return resultValues;
                }

                // continue reading - we've read estNeededRead records and got resultValues.length, so we'll increase estNeededRead on that ratio (but not less than coeff)
                estNeededRead = (int) (estNeededRead * BaseUtils.max((double) neededCount * extraReadCoeff / (double) resultValues.length, statDegree));
            }
        }

        return getAsyncValues(sql, env, baseClass, listExpr, listExprKeys.orders, listExprKeys.mapKeys, asyncMode, neededCount, value, highlight).first;
    }
    public interface ExecContext extends AutoCloseable {
        ExecutionContext<?> getContext() throws SQLException;

        default void close() throws SQLException {
        }
    }

    private static <P extends PropertyInterface> int getValueIndex(PropertyAsync<P>[] resultValues, String value) {
        for (int i = 0, resultValuesLength = resultValues.length; i < resultValuesLength; i++) {
            PropertyAsync<P> resultValue = resultValues[i];
            if (resultValue.rawString.trim().equals(value))
                return i;
        }
        return -1;
    }

    private static <P extends PropertyInterface, Q> Pair<PropertyAsync<P>[], Long> getAsyncValues(SQLSession sql, QueryEnvironment env, BaseClass baseClass, Expr listBaseExpr, ImOrderMap<Expr, Boolean> orderExprs, ImRevMap<P, KeyExpr> baseKeys, AsyncMode asyncMode, int neededCount, String value, boolean highlight) throws SQLException, SQLHandledException {
        // z = GROUP SUM 1 BY t(o)
        Expr countExpr;
        Expr listExpr;
        Where listWhere;
        ImRevMap<Q, KeyExpr> groupListKeys;
        boolean needObjects = asyncMode.isObjects();
        boolean readObjects = needObjects || !AbstractOuterContext.getOuterColKeys(orderExprs.keys()).isEmpty(); // because we use value order exprs to enforce ranking ordering
        if(readObjects) {
            groupListKeys = (ImRevMap<Q, KeyExpr>) baseKeys;
            countExpr = ValueExpr.COUNT;
            listWhere = listBaseExpr.getWhere();
            listExpr = listBaseExpr;
        } else {
            KeyExpr listKeyExpr = new KeyExpr("list");
            Q key = (Q) "key";
            groupListKeys = MapFact.singletonRev(key, listKeyExpr);
            countExpr = GroupExpr.create(MapFact.singleton(key, listBaseExpr), ValueExpr.COUNT, GroupType.SUM, groupListKeys);
            listWhere = countExpr.getWhere();
            listExpr = listKeyExpr;
        }

        // SELECT t, highl(t) WHERE z(t) ORDER BY rank(t) LIMIR act
        String language = ThreadLocalContext.getBusinessLogics().getSearchLanguage();
        SQLSyntax syntax = sql.syntax;
        Expr matchExpr = value.isEmpty() ? null : new DataObject(value).getExpr();

        MExclMap<String, Expr> mProps = MapFact.mExclMap();
        MOrderExclMap<String, Boolean> mOrders = MapFact.mOrderExclMap();
        mProps.exclAdd("highlight", value.isEmpty() || !highlight ? listExpr : FormulaExpr.createCustomFormula(MatchWhere.getHighlight(syntax, "prm1", "prm2", language), StringClass.text, listExpr, matchExpr));

        mProps.exclAdd("rank", value.isEmpty() ? ValueExpr.COUNT : FormulaExpr.createCustomFormula(MatchWhere.getRank(syntax, "prm1", "prm2", language), DoubleClass.instance, listExpr, matchExpr));
        mOrders.exclAdd("rank", true);
        mProps.exclAdd("count", countExpr);
        mOrders.exclAdd("count", true);

        for(int i = 0, size = orderExprs.size(); i < size; i++) {
            mProps.exclAdd("order" + i, orderExprs.getKey(i));
            mOrders.exclAdd("order" + i, orderExprs.getValue(i));
        }

        if(readObjects)
            mProps.exclAdd("raw", listExpr);

        ImOrderMap<ImMap<Q, DataObject>, ImMap<String, ObjectValue>> result = new Query<>(groupListKeys, mProps.immutable(), listWhere).
                executeClasses(sql, mOrders.immutableOrder(), new LimitOffset(neededCount), baseClass, env);

        PropertyAsync<P>[] resultValues = new PropertyAsync[result.size()];
        long count = 0;
        for (int i = 0, size = result.size(); i < size; i++) {
            ImMap<String, ObjectValue> values = result.getValue(i);
            count += (Long) values.get("count").getValue();
            resultValues[i] = new PropertyAsync<P>(BaseUtils.nullToString(values.get("highlight").getValue()), // a String for the platform's own lists (isDefaultWYSInput), a value of any class for getSelectProperty, getValues and an INPUT's LIST
                    BaseUtils.nullToString((readObjects ? values.get("raw") : result.getKey(i).singleValue()).getValue()),
                    needObjects ? (ImMap<P, DataObject>) result.getKey(i) : null);
        }

        return new Pair<>(resultValues, count);
    }

    public static <P extends PropertyInterface> ObjectValue getAsyncKey(InputPropertyValueList<P> list, DataSession session, Modifier modifier, ObjectValue value) throws SQLException, SQLHandledException {
        InputListExpr<P> listExprKeys = list.getListExpr(modifier, null);
        ImMap<P, DataObject> row = getAsyncKey(listExprKeys, session.sql, session.env, session.baseClass, value);
        if(row == null)
            return NullValue.instance;
        return row.get(list.singleInterface());
    }

    public static <P extends PropertyInterface> ImMap<P, DataObject> getAsyncKey(InputListExpr<P> listExprKeys, SQLSession sql, QueryEnvironment env, BaseClass baseClass, ObjectValue value) throws SQLException, SQLHandledException {
        ImSet<ImMap<P, DataObject>> keys =
                new Query<>(listExprKeys.mapKeys, listExprKeys.expr, "value", listExprKeys.expr.compare(value.getExpr(), Compare.EQUALS))
                .executeClasses(sql, env, baseClass, new LimitOffset(1))
                .keys();
        if(keys.isEmpty())
            return null;
        return keys.get(0);
    }

    private static <P extends PropertyInterface> Async[] convertPropertyAsyncs(AsyncDataConverter<P> converter, PropertyAsync<P>[] propAsyncs) {
        Async[] result = new Async[propAsyncs.length];
        for(int i=0;i<propAsyncs.length;i++) {
            PropertyAsync<P> propAsync = propAsyncs[i];
            result[i] = new Async(propAsync.displayString, propAsync.rawString, converter != null ? converter.convert(propAsync.key) : null);
        }
        return result;
    }
    private static <P extends PropertyInterface> boolean checkAsyncLength(InputValueList<P> list, String value, AsyncMode mode) {
        Settings settings = Settings.get();
        return list instanceof InputPropertyValueList && value.length() <= settings.getAsyncValuesTooShortThreshold() && !mode.isObjects() && !((InputPropertyValueList<P>)list).getInterfaceCost().rows.less(new Stat(settings.getAsyncValuesTooShortDataCompletionCount()));
    }
    public static Async[] getInputAsyncValues(String value, int neededCount, Supplier<Boolean> optimisticRun, ExecutionStack stack, FormEnvironment<?> formEnv) throws SQLException, SQLHandledException {
        InputValueList<?> listProperty;
        AsyncMode asyncMode;
        QueryEnvironment queryEnv;
        InputContext<?> inputContext = ThreadLocalContext.lockInputContext();
        try {
            if (inputContext == null) // recheck
                return new Async[] {Async.CANCELED};

            listProperty = inputContext.list;
            asyncMode = AsyncMapInput.getAsyncMode(inputContext.strict);

            if (checkAsyncLength(listProperty, value, asyncMode))
                return new Async[] {Async.NEEDMORE};

            if (!inputContext.newSession)
                for (Property<?> changeProp : listProperty.getChangeProps())
                    if (changeProp.hasChanges(inputContext.context.getModifier()))
                        return convertPropertyAsyncs(null, getAsyncValues(listProperty, inputContext.context, value, neededCount, asyncMode));

            queryEnv = formEnv != null ? formEnv.getInstance().getQueryEnv() : inputContext.context.getQueryEnv();
        } finally {
            ThreadLocalContext.unlockInputContext();
        }

        // we need synchronized recheck to synchronously set the cancelable thread and check that this is the last request
        // this way we'll guarantee that there is always one global request running (a single local one is guaranteed by regular local requests synchronization)
        if (!optimisticRun.get())
            return new Async[] {Async.CANCELED};

        return convertPropertyAsyncs(null, inputContext.context.getDbManager().getAsyncValues(listProperty, queryEnv, stack, formEnv, value, neededCount, asyncMode));
    }

    public <P extends PropertyInterface, X extends PropertyInterface> Async[] getAsyncValues(PropertyDrawInstance<P> propertyDraw, ImMap<ObjectInstance, ? extends ObjectValue> keys, String actionSID, String value, int neededCount, boolean optimistic, Supplier<Boolean> optimisticRun, FormInstanceContext context, ExecutionStack stack) throws SQLException, SQLHandledException {
        InputValueList<X> listProperty;
        AsyncDataConverter<X> converter;
        AsyncMode asyncMode;
        boolean needRecheck = false;

        FormEnvironment formEnv = new FormEnvironment(null, propertyDraw, this);
        if (actionSID.equals(INPUT)) {
            assert optimistic;
            return getInputAsyncValues(value, neededCount, optimisticRun, stack, formEnv);
        } else {
            Result<String> rValue = new Result<>(value);
            PropertyDrawInstance.AsyncValueList<X> valueList = (PropertyDrawInstance.AsyncValueList<X>) propertyDraw.getAsyncValueList(actionSID, rValue, context, this, keys);
            if(valueList == null)
                return new Async[] {Async.CANCELED};

            value = rValue.result;
            listProperty = (InputValueList<X>) valueList.list;
            converter = valueList.converter;
            asyncMode = valueList.asyncMode;

            if(checkAsyncLength(listProperty, value, asyncMode))
                return new Async[] {Async.NEEDMORE};

            if(!valueList.newSession) { // ! new session
                for(Property<X> changeProp : listProperty.getChangeProps())
                    if (optimistic) {
                        Boolean hasOptimisticChanges = hasOptimisticAsyncChanges(changeProp);
                        if (hasOptimisticChanges == null) // not sure yet
                            needRecheck = true;
                        else if (hasOptimisticChanges)
                            return null; // switching to pessimistic mode
                    } else {
                        if (updateAsyncPropertyChanges(changeProp)) // recheck changes since we're in a thread-safe mode
                            return convertPropertyAsyncs(converter, getAsyncValues(listProperty, new ExecutionContext(MapFact.EMPTY(), this, stack, formEnv), value, neededCount, asyncMode));
                    }
            }
        }

        // we need synchronized recheck to synchronously set the cancelable thread and check that this is the last request
        // this way we'll guarantee that there is always one global form request running (single local form request is guaranteed by regular local requests synchronization)
        if(!optimisticRun.get())
            return new Async[] {Async.CANCELED};

        Async[] result = convertPropertyAsyncs(converter, logicsInstance.getDbManager().getAsyncValues(listProperty, getQueryEnv(), stack, formEnv, value, neededCount, asyncMode));
        if(needRecheck) // not sure yet, resending RECHECK
            result = BaseUtils.addElement(result, Async.RECHECK, Async[]::new);
        return result;

    }

    private static String getSID(PropertyDrawInstance property, int index) {
        return property.getID() + "_" + index;
    }

    public Map<List<Object>, List<Object>> groupData(ImOrderMap<PropertyDrawInstance, ImList<ImMap<ObjectInstance, DataObject>>> toGroup,
                                                     ImOrderMap<Object, ImList<ImMap<ObjectInstance, DataObject>>> toSum,
                                                     ImOrderMap<PropertyDrawInstance, ImList<ImMap<ObjectInstance, DataObject>>> toMax, boolean onlyNotNull, FormInstanceContext context) throws SQLException, SQLHandledException {
        GroupObjectInstance groupObject = toGroup.getKey(0).toDraw;
        ImRevMap<ObjectInstance, KeyExpr> mapKeys = groupObject.getMapKeys();

        MRevMap<String, KeyExpr> mKeyExprMap = MapFact.mRevMap();
        MExclMap<String, Expr> mExprMap = MapFact.mExclMap();
        for (PropertyDrawInstance property : toGroup.keyIt()) {
            int i = 0;
            for (ImMap<ObjectInstance, DataObject> columnKeys : toGroup.get(property)) {
                i++;
                ImMap<ObjectInstance, Expr> keys = overrideColumnKeys(mapKeys, columnKeys);
                String propertyKey = getSID(property, i);
                mKeyExprMap.revAdd(propertyKey, new KeyExpr("expr"));
                Expr propExpr = property.getSumProperty().getExpr(keys, getModifier());
                // override to support NULLs
                Expr expr = FormulaUnionExpr.create(StringOverrideFormulaImpl.instance, ListFact.toList(propExpr, ValueExpr.IMPOSSIBLESTRING));
                mExprMap.exclAdd(propertyKey, expr);
            }
        }
        ImRevMap<String, KeyExpr> keyExprMap = mKeyExprMap.immutableRev();
        ImMap<String, Expr> exprMap = mExprMap.immutable();

        QueryBuilder<String, String> query = new QueryBuilder<>(keyExprMap);
        Expr exprQuant = GroupExpr.create(exprMap, ValueExpr.COUNT, groupObject.getWhere(mapKeys, getModifier()), GroupType.SUM, keyExprMap);
        query.and(exprQuant.getWhere());

        int separator = toSum.size();
        int idIndex = 0;
        for (int i = 0; i < toSum.size() + toMax.size(); i++) {
            PropertyDrawInstance property;
            ImList<ImMap<ObjectInstance, DataObject>> currentList;
            GroupType groupType;
            if (i < separator) {
                groupType = GroupType.SUM;

                Object sumObject = toSum.getKey(i);
                if (!(sumObject instanceof PropertyDrawInstance)) {
                    query.addProperty("quant", exprQuant);
                    continue;
                }

                property = (PropertyDrawInstance) sumObject;
                currentList = toSum.getValue(i);
            } else {
                property = toMax.getKey(i - separator);
                currentList = toMax.getValue(i - separator);

                groupType = GroupType.MAXCHECK(property.getSumProperty().getType());
            }
            for (ImMap<ObjectInstance, DataObject> columnKeys : currentList) {
                idIndex++;
                ImMap<ObjectInstance, Expr> keys = overrideColumnKeys(mapKeys, columnKeys);
                Expr expr = GroupExpr.create(exprMap, property.getSumProperty().getExpr(keys, getModifier()), groupObject.getWhere(mapKeys, getModifier()), groupType, keyExprMap);
                query.addProperty(getSID(property, idIndex), expr);
                if (onlyNotNull) {
                    query.and(expr.getWhere());
                }
            }
        }

        // to get real key values, not converted to String
        for (PropertyDrawInstance property : toGroup.keyIt()) {
            int i = 0;
            for (ImMap<ObjectInstance, DataObject> columnKeys : toGroup.get(property)) {
                i++;
                Expr expr = property.getSumProperty().getExpr(overrideColumnKeys(mapKeys, columnKeys), getModifier());
                Expr gexpr = GroupExpr.create(exprMap, expr, groupObject.getWhere(mapKeys, getModifier()), GroupType.ANY, keyExprMap);
                query.addProperty(getSID(property, i) + "_key", gexpr);
            }
        }

        Map<List<Object>, List<Object>> resultMap = new OrderedMap<>();
        ImOrderMap<ImMap<String, Object>, ImMap<String, Object>> result = query.execute(this);
        for (int j = 0, size = result.size(); j < size; j++) {
            ImMap<String, Object> oneValue = result.getValue(j);

            List<Object> groupList = new ArrayList<>();
            List<Object> sumList = new ArrayList<>();

            for (PropertyDrawInstance propertyDraw : toGroup.keyIt()) {
                for (int i = 1; i <= toGroup.get(propertyDraw).size(); i++) {
                    groupList.add(oneValue.get(getSID(propertyDraw, i) + "_key"));
                }
            }
            int index = 1;
            for (int k = 0, sizeK = toSum.size(); k < sizeK; k++) {
                Object propertyDraw = toSum.getKey(k);
                if (propertyDraw instanceof PropertyDrawInstance) {
                    for (int i = 1, sizeI = toSum.getValue(k).size(); i <= sizeI; i++) {
                        sumList.add(oneValue.get(getSID(((PropertyDrawInstance) propertyDraw), index)));
                        index++;
                    }
                } else
                    sumList.add(oneValue.get("quant"));
            }
            for (int k = 0, sizeK = toMax.size(); k < sizeK; k++) {
                PropertyDrawInstance propertyDraw = toMax.getKey(k);
                for (int i = 1, sizeI = toMax.getValue(k).size(); i <= sizeI; i++) {
                    sumList.add(oneValue.get(getSID(propertyDraw, index)));
                    index++;
                }
            }
            resultMap.put(groupList, sumList);
        }
        return resultMap;
    }

    public List<FormGrouping> readGroupings(String groupObjectSID) throws SQLException, SQLHandledException {
        if (!entity.isNamed()) {
            return null;
        }
        
        Map<String, FormGrouping> groupings = new LinkedHashMap<>();
        
        ObjectValue groupObjectObjectValue = BL.reflectionLM.groupObjectSIDFormNameGroupObject.readClasses(session, new DataObject(groupObjectSID, StringClass.get(100)), new DataObject(entity.getCanonicalName(), StringClass.get(100)));
        
        if (groupObjectObjectValue instanceof DataObject) {
            KeyExpr propertyDrawExpr = new KeyExpr("propertyDraw");

            KeyExpr formGroupingExpr = new KeyExpr("formGrouping");

            ImRevMap<String, KeyExpr> newKeys = MapFact.toRevMap("formGrouping", formGroupingExpr, "propertyDraw", propertyDrawExpr);

            QueryBuilder<String, String> query = new QueryBuilder<>(newKeys);

            query.addProperty("groupingSID", BL.reflectionLM.nameFormGrouping.getExpr(formGroupingExpr));
            query.addProperty("itemQuantity", BL.reflectionLM.itemQuantityFormGrouping.getExpr(formGroupingExpr));
            query.addProperty("propertySID", BL.reflectionLM.sidPropertyDraw.getExpr(propertyDrawExpr));
            query.addProperty("groupOrder", BL.reflectionLM.groupOrderFormGroupingPropertyDraw.getExpr(formGroupingExpr, propertyDrawExpr));
            query.addProperty("sum", BL.reflectionLM.sumFormGroupingPropertyDraw.getExpr(formGroupingExpr, propertyDrawExpr));
            query.addProperty("max", BL.reflectionLM.maxFormGroupingPropertyDraw.getExpr(formGroupingExpr, propertyDrawExpr));
            query.addProperty("pivot", BL.reflectionLM.pivotFormGroupingPropertyDraw.getExpr(formGroupingExpr, propertyDrawExpr));
            
            Expr goExpr = ((DataObject) groupObjectObjectValue).getExpr();
            query.and(BL.reflectionLM.groupObjectFormGrouping.getExpr(formGroupingExpr).compare(goExpr, Compare.EQUALS));
            query.and(BL.reflectionLM.groupObjectPropertyDraw.getExpr(propertyDrawExpr).compare(goExpr, Compare.EQUALS));

            ImOrderMap<ImMap<String, Object>, ImMap<String, Object>> queryResult = query.execute(this);

            for (ImMap<String, Object> values : queryResult.valueIt()) {
                String groupingSID = (String) values.get("groupingSID");
                FormGrouping grouping = groupings.get(groupingSID);
                if (grouping == null) {
                    grouping = new FormGrouping((String) values.get("groupingSID"), groupObjectSID, (Boolean) values.get("itemQuantity"), new ArrayList<>());
                    groupings.put(groupingSID, grouping);
                }
                grouping.propertyGroupings.add(grouping.new PropertyGrouping((String) values.get("propertySID"), (Integer) values.get("groupOrder"), (Boolean) values.get("sum"), (Boolean) values.get("max"), (Boolean) values.get("pivot")));
            }
        }
        return new ArrayList<>(groupings.values());
    }

    public void saveGrouping(FormGrouping grouping, ExecutionStack stack) throws SQLException, ScriptingErrorLog.SemanticErrorException, SQLHandledException {
        if (!entity.isNamed()) {
            return;
        }
        
        try (DataSession dataSession = session.createSession()) {
            ObjectValue groupObjectObjectValue = BL.reflectionLM.groupObjectSIDFormNameGroupObject.readClasses(dataSession, new DataObject(grouping.groupObjectSID, StringClass.get(100)), new DataObject(entity.getCanonicalName(), StringClass.get(100)));
            if (!(groupObjectObjectValue instanceof DataObject)) {
                throw new RuntimeException(ThreadLocalContext.localize(LocalizedString.createFormatted("{logics.error.object.not.found}", grouping.groupObjectSID, entity.getCanonicalName())));
            }
            DataObject groupObjectObject = (DataObject) groupObjectObjectValue;
            ObjectValue groupingObjectValue = BL.reflectionLM.formGroupingNameFormGroupingGroupObject.readClasses(dataSession, new DataObject(grouping.name, StringClass.get(100)), groupObjectObject);
            DataObject groupingObject;
            if (groupingObjectValue instanceof DataObject) {
                groupingObject = (DataObject) groupingObjectValue;

                if (grouping.propertyGroupings == null) { // признак удаления группировки
                    dataSession.changeClass(groupingObject, null);
                    dataSession.applyException(BL, stack);
                    return;
                }
            } else {
                assert grouping.propertyGroupings != null;
                groupingObject = dataSession.addObject((ConcreteCustomClass) BL.reflectionLM.findClass("FormGrouping"));
                BL.reflectionLM.groupObjectFormGrouping.change(groupObjectObject, dataSession, groupingObject);
                BL.reflectionLM.nameFormGrouping.change(grouping.name, dataSession, groupingObject);
            }
            assert grouping.propertyGroupings != null;
            BL.reflectionLM.itemQuantityFormGrouping.change(grouping.showItemQuantity, dataSession, groupingObject);

            for (FormGrouping.PropertyGrouping propGrouping : grouping.propertyGroupings) {
                ObjectValue propertyDrawObjectValue = BL.reflectionLM.propertyDrawByFormNameAndPropertyDrawSid.readClasses(
                        dataSession, new DataObject(entity.getCanonicalName(), StringClass.get(100)), new DataObject(propGrouping.propertySID, StringClass.get(100)));
                if (propertyDrawObjectValue instanceof DataObject) {
                    DataObject propertyDrawObject = (DataObject) propertyDrawObjectValue;
                    BL.reflectionLM.groupOrderFormGroupingPropertyDraw.change(propGrouping.groupingOrder, dataSession, groupingObject, propertyDrawObject);
                    BL.reflectionLM.sumFormGroupingPropertyDraw.change(propGrouping.sum, dataSession, groupingObject, propertyDrawObject);
                    BL.reflectionLM.maxFormGroupingPropertyDraw.change(propGrouping.max, dataSession, groupingObject, propertyDrawObject);
                    BL.reflectionLM.pivotFormGroupingPropertyDraw.change(propGrouping.pivot, dataSession, groupingObject, propertyDrawObject);
                } else {
                    throw new RuntimeException(ThreadLocalContext.localize(LocalizedString.createFormatted("{logics.error.property.not.found}", propGrouping.propertySID, entity.getCanonicalName())));
                }
            }
            dataSession.applyException(BL, stack);
        }
    }

    // Обновление данных
    public void refreshData() throws SQLException, SQLHandledException {

        for (ObjectInstance object : getObjects())
            if (object instanceof CustomObjectInstance)
                ((CustomObjectInstance) object).refreshValueClass(session, this);
        refresh = true;
        dataChanged = session.hasChanges();
    }

    public boolean checkApply(ExecutionStack stack, UserInteraction interaction) throws SQLException, SQLHandledException {
        return session.check(BL, this, stack, interaction);
    }

    private class FormStack extends SameThreadExecutionStack {

        public FormStack(ExecutionStack upStack) {
            super(upStack);
        }

        protected DataSession getSession() {
            return session;
        }

        @Override
        public void updateCurrentClasses(UpdateCurrentClassesSession session) throws SQLException, SQLHandledException {
            for (GroupObjectInstance group : getGroups())
                group.updateExpandClasses(session);
            super.updateCurrentClasses(session);
        }
    }
    
    // formApply "injected" in every apply
    public boolean apply(BusinessLogics BL, ExecutionStack stack, UserInteraction interaction, ImOrderSet<ActionValueImplement> applyActions, FunctionSet<SessionDataProperty> keepProperties, ExecutionEnvironment sessionEventFormEnv, Result<String> applyMessage, boolean forceSerializable) throws SQLException, SQLHandledException {
        assert sessionEventFormEnv == null || this == sessionEventFormEnv;

        stack = new FormStack(stack);

        BL.LM.dropBeforeCanceled(this);
        fireOnBeforeApply(stack);        
        if(BL.LM.isBeforeCanceled(this))
            return false;

        if (!session.apply(BL, stack, interaction, applyActions.mergeOrder(getEventsOnApply()), keepProperties, this, applyMessage, forceSerializable))
            return false;

        environmentIncrement.add(FormEntity.isAdd, PropertyChange.STATIC(false));
        
        refreshData();
        dataChanged = true;

        // has to be after refreshData to have object classes refreshed
        fireOnAfterApply(stack);

        return true;
    }

    @Override
    public boolean cancel(ExecutionStack stack, FunctionSet<SessionDataProperty> keep) throws SQLException, SQLHandledException {
        if(super.cancel(stack, keep)) {
            // пробежим по всем объектам
            for (ObjectInstance object : getObjects())
                if (object instanceof CustomObjectInstance)
                    ((CustomObjectInstance) object).updateCurrentClass(session, this);
            fireOnCancel(stack);

            dataChanged = true;
            return true;
        }
        return false;
    }

    // ------------------ Через эти методы сообщает верхним объектам об изменениях ------------------- //

    // В дальнейшем наверное надо будет переделать на Listener'ы...
    protected void objectChanged(ConcreteCustomClass cls, Integer objectID) {
    }

    public void changePageSize(GroupObjectInstance groupObject, Integer pageSize) {
        groupObject.setPageSize(pageSize);
    }

    public void gainedFocus(ExecutionStack stack) {
        dataChanged = true;

        session.env.form.changeCurrentForm(entity.getCanonicalName());
    }

    public int updateSessionOwner(boolean set, ExecutionStack stack) throws SQLException, SQLHandledException {
        ExecutionEnvironment env = getSession();
        LP<?> sessionOwners = BL.LM.sessionOwners;
        int prevOwners = nvl((Integer) sessionOwners.read(env), 0);
        int newOwners = prevOwners + (set ? 1 : -1);
        sessionOwners.change(newOwners == 0 ? null : newOwners, env);
        return prevOwners;
    }

    public void cleanViews() {
        for(SessionModifier modifier : modifiers.values()) // нужен для того чтобы очистить views раньше и не синхронизировать тогда clean и eventChange
            modifier.cleanViews();
    }

    @Override
    protected void onClose(Object o) throws SQLException {
        assert o == null;

        ServerLoggers.remoteLifeLog("FORM CLOSE : " + this);

        // detaching the modifiers here, and not only on the delayed destroy path (see RemoteForm), makes it an invariant of the close itself : after it no eventChange reaches them,
        // so the cleanup queued right below can not race the session's other threads over their structures (which is what cleanViews is for - see SessionModifier.cleanViews);
        // the repeated call is expected and harmless (see OverrideSessionModifier.clean)
        try {
            cleanViews();
        } catch (Throwable t) { // the detaching must not prevent the unregistration below : that is what queues the cleanup of this form's tables, and skipping it would leak them
            ServerLoggers.sqlSuppLog(t);
        }

        session.unregisterForm(this);
    }


    // --------------------------------------------------------------------------------------- //
    // --------------------- Общение в обратную сторону с ClientForm ------------------------- //
    // --------------------------------------------------------------------------------------- //

    public ConcreteCustomClass getObjectClass(ObjectInstance object) {

        if (!(object instanceof CustomObjectInstance))
            return null;

        return ((CustomObjectInstance) object).currentClass;
    }

    @Deprecated //deprecated since 7.0
    public void seekObject(ObjectInstance object, ObjectValue value) throws SQLException, SQLHandledException {
        seekObject(object, value, ThreadLocalContext.getStack());
    }

    public void seekObject(ObjectInstance object, ObjectValue value, ExecutionStack stack) throws SQLException, SQLHandledException {
        changeValue(object, value, stack);

        if(value instanceof DataObject) // ignoring null values, it's important when we're seeking with NULL option (since we want to set null object if all objects are NULL)
            object.groupTo.addSeek(object, value);
    }

    // explicit SEEK with explicit updateType
    public void seekObjects(GroupObjectInstance group, ImMap<ObjectInstance, ObjectValue> objectInstances, UpdateType type, ExecutionStack stack) throws SQLException, SQLHandledException {
        if(group == null)
            group = objectInstances.getKey(0).groupTo;
        if(type == null)
            type = group.getUpdateType();
        // assert that all objects are from this group
        group.seek(type, this, null);
        for (int i = 0; i < objectInstances.size(); ++i)
            seekObject(objectInstances.getKey(i), objectInstances.getValue(i), stack);
    }

    private ImList<ComponentView> userActivateTabs = ListFact.EMPTY();
    // programmatic activate tab
    public void activateTab(ComponentView view) throws SQLException, SQLHandledException {
        // what a CUSTOM REACT component draws or places is shown by that component, not by a tab strip - none is drawn
        // there, a `tabbed` container React draws being no tabbed one (ContainerView.isTabbed) - so this would write
        // ACTIVE TAB true for something no strip will ever show (and fail setTabActive's `assert view.isTabbed()`
        // under -ea). Refused the way a scripted COLLAPSE / EXPAND on the same component is
        // (ExpandCollapseContainerAction)
        if (view.getReactPlace() != null)
            throw new RuntimeException("ACTIVATE TAB is set for '" + view.getSID() + "', which a CUSTOM REACT component"
                    + " draws or places - its visibility is controlled by that component");
        if (!(view instanceof ContainerView && ((ContainerView) view).getChildrenList().isEmpty())) {
            setTabActive(view.getContainer(), view);
            userActivateTabs = userActivateTabs.addList(view);
        }
    }

    private ImList<PropertyDrawInstance> userActivateProps = ListFact.EMPTY(); 
    // программный activate property
    public void activateProperty(PropertyDrawEntity view) {
        // what a CUSTOM REACT component draws is that component's - its visibility, its focus, its editor -, and the
        // platform sends it no command: a panel property it draws, a column of a tree's rows it draws, has no field of
        // the platform's to focus, so the client would drop this silently. Refused as ACTIVATE TAB is (activateTab). A
        // column of a grid's rows it draws - an action's too - is made the grid's current column, as the platform's grid
        // makes one current (GReactFormData's focusProperty of its entry): the component is told by its handler
        // (properties.onActivate), and moves its focus there. One the platform draws and the component places is focused
        // as anywhere else
        if (entity.view.isReactDrawn(view) && !(view.isList(entity) && !view.getToDraw(entity).isInTree()))
            throw new RuntimeException("ACTIVATE PROPERTY is set for '" + view.getSID() + "', which a CUSTOM REACT"
                    + " component draws outside the columns of a grid's rows - its focus is controlled by that component");
        userActivateProps = userActivateProps.addList(instanceFactory.getInstance(view));
    }
    
    private ImList<ContainerView> userCollapseContainers = ListFact.EMPTY();
    public void collapseContainer(ContainerView container) throws SQLException, SQLHandledException {
        setUserHidden(container, true);
        userCollapseContainers = userCollapseContainers.addList(container);
    } 
    
    private ImList<ContainerView> userExpandContainers = ListFact.EMPTY();
    public void expandContainer(ContainerView container) throws SQLException, SQLHandledException {
        setUserHidden(container, false);
        userExpandContainers = userExpandContainers.addList(container);
    }

    // кэш на изменение
    protected Set<PropertyObjectInstance> isReallyChanged = new HashSet<>();
    public boolean containsChange(PropertyObjectInstance instance) {
        return isReallyChanged.contains(instance);
    }
    public void addChange(PropertyObjectInstance instance) {
        isReallyChanged.add(instance);
    }

    protected Set<PropertyReaderInstance> pendingRead = SetFact.mAddRemoveSet();

    private ComponentView getDrawComponent(PropertyDrawInstance<?> property) {
        return entity.getDrawComponent(property.entity);
    }

    private boolean isUserHidden(PropertyDrawInstance<?> property) {
        ComponentView drawComponent = getDrawComponent(property);
        assert !isNoUserHidden(drawComponent); // так как если бы был null не попалы бы в newIsShown в readShowIfs
        return isUserHidden(drawComponent);
    }

    private boolean isHidden(ComponentView component) { // is Tab or showIfHidden or designHidden
        if(component.isMain()) // form container
            return false;

        if(isStaticHidden(component))
            return true;

        // its caption follows where it is drawn (ComponentView.getLabelPlace): a tab / collapsible / react-placed
        // platform-drawn container's is drawn by its parent, so it must keep updating even while the component's own
        // body is hidden. The body / data is gated separately (isHidden(group), and a child property's own
        // dynamic-hidable container which resolves to this one)
        ComponentView dynamicHidableContainer = component.getLabelPlace().getDynamicHidableContainer();

        return dynamicHidableContainer != null && isDynamicHidden(dynamicHidableContainer);
    }

    private boolean isHidden(GroupObjectInstance group) { // is Tab or showIfHidden or designHidden
        FormEntity.ComponentUpSet containers = entity.getDrawDynamicHideableContainers(group.entity);
        if (containers == null) // cheat / оптимизация, иначе пришлось бы в isHidden и еще в нескольких местах явную проверку на null
            return false;
        for (ComponentView component : containers.it())
            if (!isDynamicHidden(component))
                return false;
        // для случая, когда группа PANEL, в группе только свойства, зависящие от ключей, и находятся не в первом табе.
        // наличие ключа влияет на видимость этих свойств, которая в свою очередь влияет на видимость таба.
        // неполное решение, т.к. возможны ещё более сложные случаи
        if (group.isNull() && group.entity.isPanel()) {
            return false;
        }
        return true;
    }

    private boolean isNoUserHidden(ComponentView component) { // design or showf
        return isStaticHidden(component) || isShowIfHidden(component);
    }

    private boolean isDynamicHidden(ComponentView component) { // showif or user (tab / collapse / react)
        assert !isStaticHidden(component);
        assert component.isDynamicHidable();
        return isShowIfHidden(component) || isUserHidden(component);
    }

    private boolean isStaticHidden(ComponentView component) { // static
        return entity.isDesignHidden(component);
    }

    private boolean isShowIfHidden(ComponentView component) { // dynamic
        assert !isStaticHidden(component);

        ComponentView showIfHidableContainer = component.getShowIfHidableContainer();
        if(showIfHidableContainer == null)
            return false;
        assert !isStaticHidden(showIfHidableContainer);
        assert showIfHidableContainer.isShowIfHidable();

        if(isComponentHidden.contains(showIfHidableContainer))
            return true;

        return isShowIfHidden(showIfHidableContainer.getHiddenContainer());
    }

    // whether a SHOWIF, its own or a container's, hides the property in the column the keys name, by what the form read last,
    // for its client: nothing is read here. Where they name none, in the column of the current objects
    public boolean isShowIfHidden(PropertyDrawInstance<?> property, ImMap<ObjectInstance, ? extends ObjectValue> keys) {
        ComponentView drawComponent = getDrawComponent(property);
        if (!isStaticHidden(drawComponent) && isShowIfHidden(drawComponent))
            return true;
        if (property.isDefinitelyShown())
            return false;
        ImSet<ImMap<ObjectInstance, Object>> columns = isShown.get(property);
        return columns == null || !columns.contains(ObjectValue.getMapValues(property.getColumnObjectsInGrid().mapValues(ObjectInstance::getObjectValue).overrideIncl(keys)));
    }

    private boolean isUserHidden(ComponentView component) {
        ComponentView userHidableContainer = component.getUserHidableContainer();
        if(userHidableContainer == null)
            return false;
        assert !isNoUserHidden(userHidableContainer);
        assert userHidableContainer.isUserHidable();

        ComponentView container = userHidableContainer.getHiddenContainer();
        // exclusive: one child active - never what a React view places, whose parent React draws: no tabbed one
        // (ContainerView.isTabbed)
        if(container instanceof ContainerView && ((ContainerView) container).isTabbed()) {
            ComponentView active = activeTabs.get((ContainerView)container);
            ImList<ComponentView> siblings = ((ContainerView) container).getChildrenList();
            if (active == null && siblings.size() > 0) // аналогичные проверки на клиентах, чтобы при init'е не вызывать
                active = siblings.get(0);
            if (!userHidableContainer.equals(active))
                return true;
        } else { // isolated: collapsed captioned container or react-hidden platform-drawn child, both plain membership
            if(userHidden.contains(userHidableContainer))
                return true;
        }

        return isUserHidden(userHidableContainer.getHiddenContainer());
    }

    protected Map<ContainerView, ComponentView> activeTabs = new HashMap<>();
    protected PropertyDrawEntity activeProperty = null;
    // components the client isolatedly hid: a collapsed captioned container, or a platform-drawn child a CUSTOM REACT
    // component is not showing. A component is in at most one user-hidable role (a platform-drawn container is not collapsible)
    protected Set<ComponentView> userHidden = new HashSet<>();

    // the tab active in its container from now on, whoever makes it so - an ACTIVATE TAB, the client (SetTabActive) -:
    // the tab an ACTIVATE TAB queued for the client there and not sent yet - earlier in this request, a batch's, or in
    // one whose changes went unsent (ASYNCUPDATE) - is not sent at all, ACTIVATE TAB queuing its own after this. The
    // client takes the commands of the answer to its own request, and would show that tab, the form having this one
    public void setTabActive(ContainerView view, ComponentView page) throws SQLException, SQLHandledException {
        assert view.isTabbed();
        userActivateTabs = userActivateTabs.filterList(tab -> tab.getContainer() != view);
        updateActiveTabProperty(page);
        activeTabs.put(view, page);
    }

    public static class ColumnSelection {
        public final PropertyDrawEntity property;
        public final ImMap<ObjectInstance, DataObject> columnKey;
        public final boolean set;

        public ColumnSelection(PropertyDrawEntity property, ImMap<ObjectInstance, DataObject> columnKey, boolean set) {
            this.property = property;
            this.columnKey = columnKey;
            this.set = set;
        }
    }

    public void changePropertyActive(PropertyDrawEntity property, ImMap<ObjectInstance, DataObject> columnKey, boolean focused,
                                     List<ColumnSelection> changeSelectionColumns, ExecutionStack stack) throws SQLException, SQLHandledException {
        updateActiveProperty(property, columnKey, focused);

        if(changeSelectionColumns != null)
            changeSelection(changeSelectionColumns, stack);
    }
    
    // a user hid a component: a collapsed container, or a CUSTOM REACT component hiding a platform-drawn child. A
    // non-user-hidable id just adds ignored membership (isUserHidden only tests contains() on a resolved user-hidable
    // ancestor). The COLLAPSE or EXPAND queued for it and not sent yet is not sent at all, as a tab's is (setTabActive),
    // COLLAPSE and EXPAND queuing their own after this: the client makes every collapse before every expand
    public void setUserHidden(ComponentView component, boolean hidden) {
        userCollapseContainers = userCollapseContainers.filterList(container -> container != component);
        userExpandContainers = userExpandContainers.filterList(container -> container != component);
        if (hidden) {
            userHidden.add(component);
        } else {
            userHidden.remove(component);
        }
    }

    private void updateActiveTabProperty(ComponentView page) throws SQLException, SQLHandledException {
        ComponentView prevActiveTab = activeTabs.get(page.getLayoutParamContainer());
        if(prevActiveTab != null) {
            prevActiveTab.updateActiveTabProperty(session, null);
        }
        page.updateActiveTabProperty(session, true);
    }

    private void updateActiveProperty(PropertyDrawEntity newActiveProperty, ImMap<ObjectInstance, DataObject> columnKey, boolean focused) throws SQLException, SQLHandledException {
        if(activeProperty != null)
            activeProperty.updateActiveProperty(session, null);
        if(newActiveProperty != null)
            newActiveProperty.updateActiveProperty(session, focused ? true : null);
        activeProperty = newActiveProperty;
    }
    private void changeSelection(List<ColumnSelection> changeSelectionColumns, ExecutionStack stack) throws SQLException, SQLHandledException {
        for(ColumnSelection columnSelection : changeSelectionColumns) // the whole selection the client sent is applied first, so that a handler that fails doesn't leave the rest of the columns unselected on the server while the client shows them selected
            columnSelection.property.updateSelectProperty(session, columnSelection.columnKey, columnSelection.set ? true : null);

        for(ColumnSelection columnSelection : changeSelectionColumns)
            fireEvent(new UserEventObject(columnSelection.property.getSID(), UserEventObject.Type.SELECTPROPERTY), stack);
    }

    public ImOrderSet<PropertyDrawEntity> getPropertyEntitiesShownInGroups(ImSet<GroupObjectInstance> groups) {
        return properties.filterList(property -> {
            return isShown.containsKey(property) && property.isProperty(context) && property.isList() && groups.contains(property.toDraw); // toDraw and not getApplyObject to get WYSIWYG
        }).toOrderExclSet().mapOrderSetValues(value -> ((PropertyDrawInstance<?>)value).entity);
    }

    public boolean isShown(PropertyDrawEntity<?, ?> property) {
        return isShown.containsKey(instanceFactory.getInstance(property));
    }

    // should be the same as GridTable.getOrderedVisibleProperties 
    public ImOrderSet<PropertyDrawEntity> getOrderedVisibleProperties(GroupObjectInstance groupObject, ImOrderSet<PropertyDrawEntity> properties, FormUserPreferences preferences) {
        GroupObjectUserPreferences groupPreferences = getGroupPreferences(groupObject, preferences);
        if (groupPreferences == null)
            return properties;

        List<PropertyDrawEntity> list = new ArrayList<>(properties.toJavaList());
        list.sort(getUserOrderComparator(properties, groupPreferences));
        return SetFact.fromJavaOrderSet(list);
    }

    private Comparator<PropertyDrawEntity> getUserOrderComparator(ImOrderSet<PropertyDrawEntity> baseOrder, final GroupObjectUserPreferences groupPreferences) {
        final ImMap<PropertyDrawEntity, Integer> userOrders = baseOrder.getSet().mapValues((PropertyDrawEntity value) -> getUserOrder(instanceFactory.getInstance(value), groupPreferences));
        return (c1, c2) -> {
            Integer order1 = userOrders.get(c1);
            Integer order2 = userOrders.get(c2);
            if (order1 == null)
                return order2 == null ? 0 : 1;
            else
                return order2 == null ? -1 : (order1 - order2);
        };
    }

    private Integer getUserOrder(PropertyDrawInstance property, GroupObjectUserPreferences groupPreferences) {
        ColumnUserPreferences propertyPreferences = getPropertyPreferences(property, groupPreferences);
        if (propertyPreferences == null)
            return null;

        return propertyPreferences.userOrder;
    }

    public FontInfo getUserFont(GroupObjectInstance group, FormUserPreferences preferences) {
        GroupObjectUserPreferences groupPreferences = getGroupPreferences(group, preferences);
        if (groupPreferences == null) 
            return null;

        return groupPreferences.fontInfo;
    }

    private GroupObjectUserPreferences getGroupPreferences(GroupObjectInstance group, FormUserPreferences preferences) {
        if (group == null || preferences == null) return null;

        return preferences.getUsedPreferences(group.getSID());
    }

    public Integer getUserWidth(PropertyDrawInstance instance, FormUserPreferences preferences) {
        GroupObjectUserPreferences groupPreferences = getGroupPreferences(instance.toDraw, preferences);
        if (groupPreferences == null)
            return null;

        ColumnUserPreferences propertyPreferences = getPropertyPreferences(instance, groupPreferences);
        if (propertyPreferences == null) 
            return null;

        return propertyPreferences.userWidth;
    }

    public String getUserPattern(PropertyDrawInstance instance, FormUserPreferences preferences) {
        GroupObjectUserPreferences groupPreferences = getGroupPreferences(instance.toDraw, preferences);
        if (groupPreferences == null)
            return null;

        ColumnUserPreferences propertyPreferences = getPropertyPreferences(instance, groupPreferences);
        if (propertyPreferences == null)
            return null;

        return propertyPreferences.userPattern;
    }

    private ColumnUserPreferences getPropertyPreferences(PropertyDrawInstance instance, GroupObjectUserPreferences groupPreferences) {
        ColumnUserPreferences propertyPreferences = groupPreferences.getColumnUserPreferences().get(instance.getSID());
        if(propertyPreferences == null) 
            return null;

        return propertyPreferences;
    }

    private boolean refresh = true;

    private boolean classUpdated(Updated updated, GroupObjectInstance groupObject) {
        return updated.classUpdated(SetFact.singleton(groupObject));
    }

    private boolean objectUpdated(Updated updated, GroupObjectInstance groupObject) {
        return updated.objectUpdated(SetFact.singleton(groupObject));
    }

    private boolean objectUpdated(Updated updated, ImSet<GroupObjectInstance> groupObjects) {
        return updated.objectUpdated(groupObjects);
    }

    private boolean propertyUpdated(PropertyObjectInstance<?> updated, ImSet<GroupObjectInstance> groupObjects, ChangedData changedProps, boolean hidden) throws SQLException, SQLHandledException {
        return objectUpdated(updated, groupObjects)
                || groupUpdated(groupObjects, UPDATED_KEYS)
                || dataUpdated(updated, changedProps, hidden, groupObjects);
    }

    private boolean groupUpdated(ImSet<GroupObjectInstance> groupObjects, int flags) {
        for (GroupObjectInstance groupObject : groupObjects)
            if ((groupObject.updated & flags) != 0)
                return true;
        return false;
    }

    private boolean dataUpdated(Updated updated, ChangedData changedProps, boolean hidden, ImSet<GroupObjectInstance> groupObjects) throws SQLException, SQLHandledException {
        return updated.dataUpdated(changedProps, this, getModifier(), hidden, groupObjects);
    }

    private void applyOrders() {
        for (GroupObjectInstance group : getGroups())
            group.orders = group.getSetOrders();
    }

    @Override
    public Object getProfiledObject() {
        return entity;
    }

    private static class GroupObjectValue {
        private GroupObjectInstance group;
        private ImMap<ObjectInstance, DataObject> value;

        private GroupObjectValue(GroupObjectInstance group, ImMap<ObjectInstance, DataObject> value) {
            this.group = group;
            this.value = value;
        }
    }

    private <R extends PropertyReaderInstance> void updateDrawProps(
            MExclMap<R, ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue>> properties,
            ImSet<GroupObjectInstance> keyGroupObjects,
            ImSet<R> propertySet) throws SQLException, SQLHandledException {
        queryPropertyObjectValues(propertySet, properties, keyGroupObjects, PropertyReaderInstance::getReaderProperty);
    }

    private <T> Expr groupExpr(SQLFunction<PropertyObjectInstance<?>, Expr> getExpr, T key, Where groupModeWhere, ImMap<Object, Expr> groupModeExprs, ImSet<GroupMode> groupModes) throws SQLException, SQLHandledException {
        if(key instanceof AggrReaderInstance) {
            for(GroupMode groupMode : groupModes) {
                Expr transformedExpr = groupMode.transformExpr(getExpr, (AggrReaderInstance) key, groupModeWhere, groupModeExprs);
                if(transformedExpr != null)
                    return transformedExpr;
            }
        }
        return Expr.NULL();
    }
    private <T> Expr listExpr(SQLFunction<PropertyObjectInstance<?>, Expr> getExpr, T key, Function<T, PropertyObjectInstance<?>> getPropertyObject) throws SQLException, SQLHandledException {
        return getExpr.apply(getPropertyObject.apply(key));
    }

    @StackMessage("{message.form.update.props}")
    private <T> void queryPropertyObjectValues(
            @ParamMessage ImSet<T> keysSet,
            MExclMap<T, ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue>> valuesMap,
            ImSet<GroupObjectInstance> keyGroupObjects,
            Function<T, PropertyObjectInstance<?>> getGridPropertyObject
    ) throws SQLException, SQLHandledException {

        ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(GroupObjectInstance.getObjects(getUpTreeGroups(keyGroupObjects)));
        Modifier modifier = getModifier();

        Where groupModeWhere = null;
        ImMap<Object, Expr> groupModeExprs = MapFact.EMPTY();
        ImSet<GroupMode> groupModes = SetFact.EMPTY();
        ImSet<ObjectInstance> groupModeKeys = SetFact.EMPTY();

        Where groupWhere = Where.TRUE();
        for (GroupObjectInstance keyGroup : keyGroupObjects) {
            Where where = keyGroup.keyTable.getWhere(mapKeys); // call mapExprs to optimize if where is anded
            groupWhere = groupWhere.and(where);

            if(keyGroup.groupMode != null) {
                assert !keyGroup.isInTree();
                Where activeGroupWhere = keyGroup.getWhere(mapKeys, modifier);

                groupModes = groupModes.addExcl(keyGroup.groupMode);
                groupModeExprs = groupModeExprs.addExcl(keyGroup.getGroupExprs(mapKeys.filter(keyGroup.objects), modifier, null)); // because active group mode is usually one, so we will not do some extra optimization
                groupModeWhere = groupModeWhere != null ? groupModeWhere.and(activeGroupWhere) : activeGroupWhere;
                groupModeKeys = groupModeKeys.addExcl(keyGroup.objects);
            }
        }

        QueryBuilder<ObjectInstance, T> selectProps = new QueryBuilder<>(mapKeys, groupWhere);
        ImMap<ObjectInstance, ? extends Expr> mapExprs;

        if(groupModeWhere != null) {
            groupModeExprs = groupModeExprs.addExcl(mapKeys.removeIncl(groupModeKeys));
            mapExprs = mapKeys; // we don't need groupwhere in it, so will "disable" this optimization
        } else
            mapExprs = selectProps.getMapExprs();

        for (T key : keysSet) {
            SQLFunction<PropertyObjectInstance<?>, Expr> getExpr = value -> value.getExpr(mapExprs, modifier, this);
            Expr expr;

            if(groupModeWhere != null)
                expr = groupExpr(getExpr, key, groupModeWhere, groupModeExprs, groupModes);
            else
                expr = listExpr(getExpr, key, getGridPropertyObject);

            selectProps.addProperty(key, expr);
        }

        ImMap<ImMap<ObjectInstance, DataObject>, ImMap<T, ObjectValue>> queryResult = selectProps.executeClasses(this, BL.LM.baseClass).getMap();
        for (final T key : keysSet)
            valuesMap.exclAdd(key, queryResult.mapValues(value -> value.get(key)));
    }

    // returns what has changed since the last call
    private ChangedData updateData(Result<ChangedData> mChangedProps, ExecutionStack stack, boolean forceLocalEvents) throws SQLException, SQLHandledException {
        ChangedData changedProps = session.updateExternal(this);

        if (dataChanged) {
            if(forceLocalEvents || !entity.getLocalAsync()) {
                session.executeSessionEvents(BL, this, stack);
            }

            updateAsyncPropertyChanges();
            ChangedData update = session.update(this);
            if(update.wasRestart) // очищаем кэш при рестарте
                isReallyChanged.clear();
            changedProps = changedProps.merge(update);
            if(forceLocalEvents || !entity.getLocalAsync()) {
                dataChanged = false;
            }
        }

        mChangedProps.set(mChangedProps.result.merge(changedProps));
        return changedProps;
    }

    public FormChanges getChanges(ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException {
        return getChanges(stack, context, false, ListFact.mList());
    }

    @StackMessage("{message.form.end.apply}")
    @ThisMessage
    @AssertSynchronized
    public FormChanges getChanges(ExecutionStack stack, FormInstanceContext context, boolean forceLocalEvents, MList<ClientAction> resultActions) throws SQLException, SQLHandledException {

        checkNavigatorDeactivated();

        final MFormChanges result = new MFormChanges();

        QueryEnvironment queryEnv = getQueryEnv();

        Result<ChangedData> mChangedProps = new Result<>(ChangedData.EMPTY);
        MSet<PropertyDrawInstance> mChangedDrawProps = SetFact.mSet();

        fillChangedObjects(result, stack, queryEnv, mChangedProps, mChangedDrawProps, forceLocalEvents);

        if (dataChanged) // the local events of a LOCALASYNC form are left for a request of their own
            resultActions.add(new AsyncGetRemoteChangesClientAction(true));

        fillChangedDrawProps(context, result, mChangedDrawProps.immutable().merge(forcePropertyDrawUpdates), mChangedProps.result);
        
        result.activateTabs.addAll(userActivateTabs);
        result.activateProps.addAll(userActivateProps);
        
        result.collapseContainers.addAll(userCollapseContainers);
        result.expandContainers.addAll(userExpandContainers);

        for (GroupObjectInstance group : getGroups()) {
            if ((group.updated & GroupObjectInstance.UPDATED_USERORDER) != 0)
                result.userOrders.exclAdd(group, group.getUserOrders());
            if ((group.updated & GroupObjectInstance.UPDATED_USERFILTER) != 0)
                result.userFilters.exclAdd(group, group.getUserFilters());
        }
        for (RegularFilterGroupInstance filterGroup : updatedRegularFilterGroups) {
            RegularFilterInstance filter = regularFilterValues.get(filterGroup);
            result.regularFilters.exclAdd(filterGroup, filter != null ? filter.getID() : -1);
        }

        result.needConfirm = needConfirm();

        // сбрасываем все пометки
        userActivateTabs = ListFact.EMPTY();
        userActivateProps = ListFact.EMPTY();
        userCollapseContainers = ListFact.EMPTY();
        userExpandContainers = ListFact.EMPTY();
        updatedRegularFilterGroups = SetFact.EMPTY();
        for (GroupObjectInstance group : getGroups()) {
            for (ObjectInstance object : group.objects)
                object.updated = 0;
            group.updated = 0;
        }
        forcePropertyDrawUpdates = SetFact.EMPTY();
        refresh = false;

//        result.out(this);
//        try {
//            Thread.sleep(4000);
//        } catch (InterruptedException e) {
//            e.printStackTrace();
//        }

        return result.immutable();
    }

    @StackMessage("{message.getting.changed.objects}")
    public void fillChangedObjects(MFormChanges result, ExecutionStack stack, QueryEnvironment queryEnv, Result<ChangedData> changeProps, MSet<PropertyDrawInstance> mChangedDrawProps, boolean forceLocalEvents) throws SQLException, SQLHandledException {
        updateContainersShowIfs(GroupObjectEntity.NULL, updateData(changeProps, stack, forceLocalEvents), refresh);

        GroupObjectValue updateGroupObject = null; // так как текущий groupObject идет относительно treeGroup, а не group
        for (GroupObjectInstance group : getOrderGroups()) {
            try {
                ImMap<ObjectInstance, DataObject> selectObjects = group.updateKeys(session.sql, queryEnv, getModifier(), environmentIncrement, this, BL.LM.baseClass, isHidden(group), refresh || group.toRefresh(), result, mChangedDrawProps, changeProps, this, getObjectEvents(stack, group));
                if (selectObjects != null) // то есть нужно изменять объект
                    updateGroupObject = new GroupObjectValue(group, selectObjects);

                if (group.getDownTreeGroups().isEmpty() && updateGroupObject != null) { // так как в tree группе currentObject друг на друга никак не влияют, то можно и нужно делать updateGroupObject в конце
                    GroupObjectInstance updatedGroup = updateGroupObject.group;
                    updatedGroup.update(result, this, updateGroupObject.value, stack);
                    updateGroupObject = null;

                    if ((updatedGroup.updated & GroupObjectInstance.UPDATED_OBJECT) != 0 && !updatedGroup.hasRowSelection()) // the current object changed during this cycle (a seek, the filter dropping the current row), and the select property returns it when nothing is selected
                        fireOnUpdateKeys(stack, updatedGroup, GroupObjectEventObject.Type.SELECT); // no dedup with the fire from updateKeys - one gesture may give two events, and a handler of a change event has to be idempotent anyway

                    if (updatedGroup != group)
                        updateContainersShowIfs(updatedGroup.entity, changeProps.result, refresh);
                }

                // the handlers of the group and its VIEW properties may have changed what the next groups are read by
                updateContainersShowIfs(GroupObjectEntity.NULL, updateData(changeProps, stack, forceLocalEvents), false);

                if (updateGroupObject == null || updateGroupObject.group != group)
                    updateContainersShowIfs(group.entity, changeProps.result, refresh);
            } catch (EmptyStackException e) {
                systemLogger.error("OBJECTS : " + group + " FORM " + entity.toString());
                throw Throwables.propagate(e);
            }
        }
    }

    private void checkNavigatorDeactivated() {
        CustomClassListener classListener = getClassListener();
        ServerLoggers.assertLog(classListener == null || !classListener.isDeactivated(), "NAVIGATOR DEACTIVATED " + BaseUtils.nullToString(classListener));
    }

    public boolean isUseBootstrap() {
        CustomClassListener classListener = getClassListener();
        return classListener != null && classListener.isUseBootstrap();
    }
    public boolean isContentWordWrap() {
        CustomClassListener classListener = getClassListener();
        return classListener != null && classListener.isContentWordWrap();
    }
    public boolean highlightDuplicateValue() {
        CustomClassListener classListener = getClassListener();
        return classListener != null && classListener.highlightDuplicateValue();
    }
    public boolean isNative() {
        CustomClassListener classListener = getClassListener();
        return classListener != null && classListener.isNative();
    }
    public boolean isMobile() {
        CustomClassListener classListener = getClassListener();
        return classListener != null && classListener.isMobile();
    }

    @StackMessage("{message.getting.visible.properties}")
    private Map<PropertyDrawInstance, ImSet<ImMap<ObjectInstance, Object>>> readShowIfs(ChangedData changedProps, MFormChanges result) throws SQLException, SQLHandledException {
        updateBaseComponentsShowIfs(result);

        return updatePropertiesShowIfs(changedProps, result);
    }

    private Map<PropertyDrawInstance, ImSet<ImMap<ObjectInstance, Object>>> updatePropertiesShowIfs(ChangedData changedProps, MFormChanges result) throws SQLException, SQLHandledException {
        Map<PropertyDrawInstance, ImSet<ImMap<ObjectInstance, Object>>> newShown = new HashMap<>();

        MAddSet<ComponentView> hiddenButDefinitelyShownSet = SetFact.mAddSet(); // не ComponentDownSet для оптимизации
        MAddExclMap<PropertyReaderInstance, ComponentView> hiddenNotSureShown = MapFact.mAddExclMap();
        final MExclMap<PropertyDrawInstance.ShowIfReaderInstance, ImSet<GroupObjectInstance>> mShowIfs = MapFact.mExclMap();
        for (PropertyDrawInstance<?> drawProperty : properties) {
            ImSet<GroupObjectInstance> propRowGrids = drawProperty.getGroupObjectsInGrid();
            ComponentView drawComponent = getDrawComponent(drawProperty);

            // in theory this part can be optimized to check if (objects, or user preference, hidden was update) but probably it will be premature optimization
            boolean newStaticShown = isPropertyStaticShown(drawComponent, drawProperty, propRowGrids);
            boolean oldStaticShown = addShownHidden(isStaticShown, drawProperty, newStaticShown);

            if (newStaticShown) {
                newShown.put(drawProperty, isShown.getOrDefault(drawProperty, SetFact.EMPTY())); // the columns shown before, till its SHOWIF is read

                boolean hidden = isUserHidden(drawProperty);
                ComponentView userHidableContainer = drawComponent.getUserHidableContainer(); // у tab container'а по сравнению с containerShowIfs есть разница, так как они оптимизированы на изменение видимости без перезапроса данных

                boolean isDefinitelyShown = drawProperty.isDefinitelyShown();
                if (!isDefinitelyShown) {
                    ImSet<GroupObjectInstance> propRowColumnGrids = drawProperty.getColumnGroupObjectsInGrid();
                    PropertyDrawInstance.ShowIfReaderInstance showIfReader = drawProperty.showIfReader;
                    GroupObjectInstance toDraw = drawProperty.toDraw;
                    boolean read = refresh // this check is pretty equivalent to fillChangedReader
                                   || !oldStaticShown
                                   || (toDraw != null && toDraw.toRefresh())
                                   || (!hidden && pendingRead.contains(showIfReader))
                                   || propertyUpdated(drawProperty.propertyShowIf, propRowColumnGrids, changedProps, hidden);
                    if (read) {
                        mShowIfs.exclAdd(showIfReader, propRowColumnGrids);
                        if(hidden)
                            hiddenNotSureShown.exclAdd(showIfReader, userHidableContainer);
                    } else {
                        // nor static / nor dynamic visibility changed, reading from cache
                        boolean oldShown = isShown.containsKey(drawProperty);
                        if(!oldShown)
                            newShown.remove(drawProperty);
                        isDefinitelyShown = oldShown;
                    }
                }
                if(hidden && isDefinitelyShown) // помечаем component'ы которые точно показываются
                    hiddenButDefinitelyShownSet.add(userHidableContainer);
            }
        }
        ImMap<PropertyDrawInstance.ShowIfReaderInstance, ImSet<GroupObjectInstance>> showIfs = mShowIfs.immutable();

        // on refresh we must read every showIf even for hidden tabs whose container has a
        // definitely-shown property: otherwise drawProperties stay in newShown (added by the
        // newStaticShown branch above) without their showIf being evaluated, so the initial
        // response sends them as shown — and the client adds their columns / shows the tab
        // until the user clicks on it and the same showIf is finally evaluated and dropped
        if(hiddenNotSureShown.size() > 0 && !refresh) { // optimization
            FormEntity.ComponentDownSet hiddenButDefinitelyShown = FormEntity.ComponentDownSet.create(hiddenButDefinitelyShownSet);

            MFilterMap<PropertyDrawInstance.ShowIfReaderInstance, ImSet<GroupObjectInstance>> mRestShowIfs = MapFact.mFilter(showIfs);
            for (int i = 0, size = showIfs.size(); i < size; i++) {
                PropertyDrawInstance.ShowIfReaderInstance showIf = showIfs.getKey(i);
                ComponentView component = hiddenNotSureShown.get(showIf);
                if (component != null && hiddenButDefinitelyShown.containsAll(component)) // те которые попали в hiddenButDefinitelyShown - добавляем в pendingHidden, исключаем из ShowIf'а
                    pendingRead.add(showIf);
                else { // исключаем из pendingHidden, оставляем в map'е
                    pendingRead.remove(showIf);
                    mRestShowIfs.keep(showIf, showIfs.getValue(i));
                }
            }
            showIfs = MapFact.imFilter(mRestShowIfs, showIfs);
        } else {
            pendingRead.removeAll(showIfs.keys().toJavaCol());
        }

        MExclMap<PropertyDrawInstance.ShowIfReaderInstance, ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue>> mShowIfValues = MapFact.mExclMap();
        ImMap<ImSet<GroupObjectInstance>, ImSet<PropertyDrawInstance.ShowIfReaderInstance>> changedShowIfs = showIfs.groupValues();
        for (int i = 0, size = changedShowIfs.size(); i < size; i++) {
            updateDrawProps(mShowIfValues, changedShowIfs.getKey(i), changedShowIfs.getValue(i));
        }

        ImMap<PropertyDrawInstance.ShowIfReaderInstance, ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue>> showIfValues = mShowIfValues.immutable();
        for (int i = 0, size = showIfValues.size(); i < size; ++i) {
            PropertyDrawInstance.ShowIfReaderInstance key = showIfValues.getKey(i);
            ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue> values = showIfValues.getValue(i);

            ImSet<ImMap<ObjectInstance, DataObject>> columns = values.filterFnValues(value -> !value.isNull()).keys();

            if (columns.isEmpty()) {
                newShown.remove(key.getPropertyDraw());
            } else {
                assert newShown.containsKey(key.getPropertyDraw());
                newShown.put(key.getPropertyDraw(), columns.mapSetValues(DataObject::getMapDataValues));
                result.properties.exclAdd(key, values);
            }
        }

        return newShown;
    }

    private boolean isPropertyStaticShown(ComponentView drawComponent, PropertyDrawInstance drawProperty, ImSet<GroupObjectInstance> propRowColumnGrids) {
        // what its client keeps nothing of, whatever its SHOWIF says (FormView.reactKeepsNothing)
        if (entity.view.reactKeepsNothing(drawProperty.getEntity()))
            return false;

        if(!drawProperty.isInInterface(propRowColumnGrids, true) && !drawProperty.getEntity().isSelector() && drawProperty.propertyShowIf == null) { // allow SHOWIF / SELECTOR to decide visibility dynamically
            return false;
        }

        if (isNoUserHidden(drawComponent)) { // hidden, но без учета tab, для него отдельная оптимизация, чтобы не переобновляться при переключении "туда-назад",  связан с assertion'ом в FormInstance.isHidden
            return false;
        }

        if (userPrefsHiddenProperties.contains(drawProperty) && drawProperty.isList()) { // панель показывается всегда
            return false;
        }

        return true;
    }

    private void updateContainersShowIfs(GroupObjectEntity updatedGroup, ChangedData changedProps, boolean refresh) throws SQLException, SQLHandledException {
        ImSet<ComponentView> components = entity.getPropertyComponentShowIfs().get(updatedGroup);
        if(components == null)
            components = SetFact.EMPTY();

        ImSet<ComponentView> changed = components.<SQLException, SQLHandledException>filterFnEx(
                key -> refresh || propertyUpdated(instanceFactory.getInstance(key.getShowIf()), SetFact.EMPTY(), changedProps, false));

        if(changed.isEmpty()) // optimization
            return;

        MExclMap<ComponentView, ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue>> mChangedValues = MapFact.mExclMap();
        queryPropertyObjectValues(changed, mChangedValues, SetFact.EMPTY(), GET_COMPONENT_SHOWIF);
        ImMap<ComponentView, ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue>> changedValues = mChangedValues.immutable();

        for (int i = 0, size = changedValues.size() ; i < size; i++) {
            addShownHidden(isComponentHidden, changedValues.getKey(i), changedValues.getValue(i).getValue(0).getValue() == null);
        }
    }

    private void updateBaseComponentsShowIfs(MFormChanges result) {
        ImSet<ComponentView> changed = entity.getBaseComponents();

        if(changed.isEmpty()) // optimization
            return;

        for (int i = 0; i < changed.size(); i++) {
            ComponentView component = changed.get(i);
            boolean newIsHidden = isNoUserHidden(component);
            boolean oldIsHidden = addShownHidden(isBaseComponentHidden, component, newIsHidden);

            if(newIsHidden != oldIsHidden) {
                // a container a react view is told about
                ComponentViewInstance<?> componentInstance = component instanceof ContainerView
                        ? instanceFactory.getInstance((ContainerView) component) : instanceFactory.getInstance(component);
                ImMap<ImMap<ObjectInstance, DataObject>, ObjectValue> values = MapFact.singleton(MapFact.EMPTY(), newIsHidden ? new DataObject(true) : NullValue.instance);
                result.properties.exclAdd(componentInstance.showIfReader, values);
            }
        }
    }

    private ImSet<PropertyDrawInstance> forcePropertyDrawUpdates = SetFact.EMPTY();
    public void forcePropertyDrawUpdate(PropertyDrawInstance propertyDraw) {
        forcePropertyDrawUpdates = forcePropertyDrawUpdates.merge(propertyDraw);
    }

    private boolean propertyUpdated(PropertyReaderInstance propertyDraw, GroupObjectInstance toDraw, PropertyObjectInstance propertyObjectInstance, ImSet<GroupObjectInstance> groupObjects, ImSet<PropertyDrawInstance> changedDrawProps, ChangedData changedProps, boolean hidden, FormInstanceContext context) throws SQLException, SQLHandledException {
        if (propertyDraw instanceof AggrReaderInstance) // an order of PIVOT LAST or PIVOT ORDER is needed along with the property it is of
            propertyDraw = ((AggrReaderInstance) propertyDraw).getAggrProperty();

        if (propertyDraw instanceof PropertyDrawInstance) {
            if (changedDrawProps.contains((PropertyDrawInstance) propertyDraw))
                return true;

            if(toDraw != null && (toDraw.updated & UPDATED_VIEWTYPEVALUE) != 0 && ((PropertyDrawInstance<?>) propertyDraw).entity.isDifferentValue(context))
                return true;
        }

        if(propertyDraw instanceof GroupObjectInstance.RowSelectReaderInstance) {
            if((toDraw.updated & UPDATED_SELECT) != 0)
                return true;
        }

        // since we return null for all not needed props they are not updated (except when keys are updated and we need to resend nulls)
        // what is not read by the rows is updated as ever: a pivot needs the captions of it, the rest (a footer, say) is read for nothing
        if(toDraw != null && toDraw.groupMode != null && groupObjects.contains(toDraw) && !(propertyDraw instanceof PropertyDrawInstance && (toDraw.groupMode.need((PropertyDrawInstance) propertyDraw) || groupUpdated(groupObjects, UPDATED_KEYS))))
            return false;

        // with any of the orders of PIVOT LAST changed the last row of a group can be another one, and the value and all the orders with it
        if(toDraw != null && toDraw.groupMode != null && propertyDraw instanceof PropertyDrawInstance)
            for(PropertyObjectInstance<?> order : ((PropertyDrawInstance<?>) propertyDraw).propertiesAggrLast)
                if(propertyUpdated(order, groupObjects, changedProps, hidden))
                    return true;

        return propertyUpdated(propertyObjectInstance, groupObjects, changedProps, hidden);
    }

    @StackMessage("{message.getting.changed.property.values}")
    private void fillChangedDrawProps(FormInstanceContext context, MFormChanges result, ImSet<PropertyDrawInstance> changedDrawProps, ChangedData changedProps) throws SQLException, SQLHandledException {
        Map<PropertyDrawInstance, ImSet<ImMap<ObjectInstance, Object>>> newShown = readShowIfs(changedProps, result);

        ImMap<PropertyReaderInstance, ImSet<GroupObjectInstance>> readProperties = getChangedDrawProps(context, newShown.keySet(), changedDrawProps, changedProps, result);
        isShown = newShown;

        ImMap<ImSet<GroupObjectInstance>, ImSet<PropertyReaderInstance>> groupReadProps = readProperties.groupValues();
        for (int i = 0, size = groupReadProps.size(); i < size; i++) {
            updateDrawProps(result.properties, groupReadProps.getKey(i), groupReadProps.getValue(i));
        }
    }

    @StackMessage("{message.getting.changed.properties}")
    private ImMap<PropertyReaderInstance, ImSet<GroupObjectInstance>> getChangedDrawProps(FormInstanceContext context, Set<PropertyDrawInstance> newShown, ImSet<PropertyDrawInstance> changedDrawProps, ChangedData changedProps, MFormChanges result) throws SQLException, SQLHandledException {
        MExclMap<PropertyReaderInstance, ImSet<GroupObjectInstance>> mReadProperties = MapFact.mExclMap();

        for (PropertyDrawInstance<?> drawProperty : properties) {
            boolean newPropIsShown = newShown.contains(drawProperty);
            boolean oldPropIsShown = isShown.containsKey(drawProperty);

            if (newPropIsShown) {
                GroupObjectInstance toDraw = drawProperty.toDraw;
                boolean isList = drawProperty.isList();
                boolean update = toDraw == null || !isList || toDraw.toUpdate();
                boolean updateCaption = update || (isList && toDraw.listViewType.isPivot() && (toDraw.toRefresh() || toDraw.setGroupMode == null)); // we want to update captions when switching to pivot, and while the one opened as pivot waits for its first changeGroupMode, to avoid some unnecessary effects (blinking when default property captions are shown, especially when there are group-to-columns) since pivot really relies on caption
                boolean hidden = isUserHidden(drawProperty);
                // ... and its label follows where it is drawn (getLabelPlace): a tab strip keeps showing the title of
                // a page it does not show - the caption with its change key and mouse, the caption's class, the image,
                // the tooltip -, a React view the caption, image and comment of a platform-drawn child it does not
                // place. Not an action's, whose caption is its button's face, nor a list property's, whose caption
                // heads its column in the grid
                boolean labelHidden = isList || !drawProperty.isProperty(context) ? hidden
                        : isUserHidden(getDrawComponent(drawProperty).getLabelPlace());

                ImSet<GroupObjectInstance> propRowGrids = drawProperty.getGroupObjectsInGrid();
                ImSet<GroupObjectInstance> propRowColumnGrids = drawProperty.getColumnGroupObjectsInGrid();

                fillChangedReader(drawProperty, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.captionReader, toDraw, result, propRowColumnGrids, labelHidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.captionElementClassReader, toDraw, result, propRowColumnGrids, labelHidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.footerReader, toDraw, result, propRowColumnGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.footerElementClassReader, toDraw, result, propRowColumnGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.readOnlyReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.gridElementClassReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.valueElementClassReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.fontReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.backgroundReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.foregroundReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.imageReader, toDraw, result, drawProperty.isProperty(context) ? propRowColumnGrids : propRowGrids, labelHidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.commentReader, toDraw, result, propRowColumnGrids, labelHidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.commentElementClassReader, toDraw, result, propRowColumnGrids, hidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.placeholderReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.patternReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.regexpReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.regexpMessageReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.tooltipReader, toDraw, result, propRowColumnGrids, labelHidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.valueTooltipReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.propertyCustomOptionsReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.changeKeyReader, toDraw, result, propRowColumnGrids, labelHidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.changeMouseReader, toDraw, result, propRowColumnGrids, labelHidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(drawProperty.defaultValueReader, toDraw, result, propRowColumnGrids, hidden, updateCaption, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
                for(PropertyDrawInstance<?>.OrderReaderInstance orderReader : drawProperty.orderReaders)
                    fillChangedReader(orderReader, toDraw, result, propRowGrids, hidden, update, oldPropIsShown, mReadProperties, changedDrawProps, changedProps, context);
            } else if (oldPropIsShown) {
                result.dropProperties.exclAdd(drawProperty);

                // ... and nothing of it is held back any more: shown again, it is read whole (wasShown), while a reader
                // of it left pending would keep its group pending for good - the pivot's count, which only the pivot
                // shows, once the pivot is left before an update there, or a column hidden while its change is held back
                GroupObjectInstance toDraw = drawProperty.toDraw;
                if (toDraw != null)
                    toDraw.checkPending(result, () -> toDraw.pendingUpdateProps.removeIf(reader -> reader.getPropertyDraw() == drawProperty));
            }
        }

        for (GroupObjectInstance group : getGroups()) {
            boolean hidden = isHidden(group);
            boolean update = group.toUpdate();

            ImSet<GroupObjectInstance> gridGroups = (group.viewType.isList() ? SetFact.singleton(group) : SetFact.EMPTY());

            fillChangedReader(group.rowBackgroundReader, group, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
            fillChangedReader(group.rowForegroundReader, group, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
            fillChangedReader(group.rowSelectReader, group, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
            fillChangedReader(group.customOptionsReader, group, result, SetFact.EMPTY(), hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
        }

        for (ComponentView component : entity.getPropertyComponents()) {
            boolean hidden = isHidden(component);
            boolean update = true;

            ImSet<GroupObjectInstance> gridGroups = SetFact.EMPTY();

            ComponentViewInstance<?> componentInstance;
            if(component instanceof ContainerView) {
                ContainerView container = (ContainerView) component;

                ContainerViewInstance containerInstance = instanceFactory.getInstance(container);
                fillChangedReader(containerInstance.captionReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(containerInstance.captionClassReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(containerInstance.valueClassReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(containerInstance.imageReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
                fillChangedReader(containerInstance.customReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);

                componentInstance = containerInstance;
            } else {
                componentInstance = instanceFactory.getInstance(component);
                if (component instanceof GridPropertyView) {
                    GridPropertyViewInstance gridInstance = (GridPropertyViewInstance) componentInstance;
                    fillChangedReader(gridInstance.valueClassReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
                    if (component instanceof TreeGroupView) {
                        TreeGroupViewInstance treeInstance = (TreeGroupViewInstance) componentInstance;
                        fillChangedReader(treeInstance.hierarchicalCaptionReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
                    }
                }
            }

            fillChangedReader(componentInstance.elementClassReader, null, result, gridGroups, hidden, update, true, mReadProperties, changedDrawProps, changedProps, context);
        }
        return mReadProperties.immutable();
    }

    private void fillChangedReader(PropertyReaderInstance propertyReader, GroupObjectInstance toDraw, MFormChanges result, ImSet<GroupObjectInstance> columnGroupGrids, boolean hidden, boolean update, boolean wasShown, MExclMap<PropertyReaderInstance, ImSet<GroupObjectInstance>> readProperties, ImSet<PropertyDrawInstance> changedDrawProps, ChangedData changedProps, FormInstanceContext context) throws SQLException, SQLHandledException {
        PropertyObjectInstance<?> drawProperty = propertyReader.getReaderProperty(); // actually in pivot mode of what is read by the rows we care only for AggrReaderInstance but that gonna be checked in propertyUpdated
        if(drawProperty == null)
            return;

        boolean needed = !hidden && update;

        // the client has nothing of it: it is shown now, or the client makes its view of the group anew (grid / pivot)
        boolean renewed = !wasShown || (toDraw != null && toDraw.toRefresh());

        boolean read = refresh || renewed || propertyUpdated(propertyReader, toDraw, drawProperty, columnGroupGrids, changedDrawProps, changedProps, !needed, context);

        if(needed) {
            if(pendingRead.remove(propertyReader)) {
                fillPendingRead(propertyReader, result, false, context);
                read = true;
            }
        } else {
            if(read) {
                pendingRead.add(propertyReader);
                fillPendingRead(propertyReader, result, true, context);

                // nulls go in the place of the values held back - the property shown, with the keys it has now - only
                // where the client cannot keep the ones it has: it has nothing of the property (the tab needs to know
                // whether to show it), or the keys they go by are read anew - a client takes a property's columns with
                // its values alone
                if(propertyReader instanceof PropertyDrawInstance && (renewed || groupUpdated(columnGroupGrids, UPDATED_KEYS)))
                    readProperties.exclAdd(((PropertyDrawInstance<?>)propertyReader).hiddenReader, columnGroupGrids);

                read = false;
            }
        }

        if(toDraw != null && (read || pendingRead.contains(propertyReader))) {
            toDraw.checkPending(result, () -> {
                if (!hidden && !update)
                    toDraw.pendingUpdateProps.add(propertyReader);
                else
                    toDraw.pendingUpdateProps.remove(propertyReader);
            });
        }

        if(read)
            readProperties.exclAdd(propertyReader, columnGroupGrids);
    }

    // a property's values held back are said to be, by a reader of the property of its own (pendingReader): the client
    // keeps the ones it has. Nothing is said of an action, which has no value; what its reader brings - whether it can
    // be run - is kept the same way
    private void fillPendingRead(PropertyReaderInstance propertyReader, MFormChanges result, boolean pending, FormInstanceContext context) {
        if(propertyReader instanceof PropertyDrawInstance && ((PropertyDrawInstance<?>) propertyReader).isProperty(context))
            result.properties.exclAdd(((PropertyDrawInstance<?>) propertyReader).pendingReader, MapFact.singleton(MapFact.EMPTY(), pending ? new DataObject(true) : NullValue.instance));
    }

    public ImSet<PropertyDrawInstance<?>> getProperties() {
        return properties.toOrderSet().getSet().filterFn(property -> property.isProperty(context));
    }

    // считывает все данные с формы
    @Deprecated //deprecated since 2.0, will be removed in 8.0
    public FormData getFormData(ImSet<PropertyDrawInstance<?>> propertyDraws, ImSet<GroupObjectInstance> classGroups, LimitOffset limitOffset) throws SQLException, SQLHandledException {

        checkNavigatorDeactivated();

        applyOrders();

        // пока сделаем тупо получаем один большой запрос

        QueryBuilder<ObjectInstance, Object> query = new QueryBuilder<>(GroupObjectInstance.getObjects(classGroups));
        MOrderMap<Object, Boolean> mQueryOrders = MapFact.mOrderMap();

        for (GroupObjectInstance group : getGroups()) {

            if (classGroups.contains(group)) {

                // не фиксированные ключи
                query.and(group.getWhere(query.getMapExprs(), getModifier()));

                // закинем Order'ы
                for (int i = 0, size = group.orders.size(); i < size; i++) {
                    Object orderObject = new Object();
                    query.addProperty(orderObject, group.orders.getKey(i).getExpr(query.getMapExprs(), getModifier()));
                    mQueryOrders.add(orderObject, group.orders.getValue(i));
                }

                for (ObjectInstance object : group.objects) {
                    query.addProperty(object, object.getExpr(query.getMapExprs(), getModifier()));
                    mQueryOrders.add(object, false);
                }

                if (group.viewType.isPanel()) {
                    for (ObjectInstance object : group.objects) {
                        query.and(object.getExpr(query.getMapExprs(), getModifier()).compare(object.getObjectValue().getExpr(), Compare.EQUALS));
                    }
                }
            }
        }

        for (PropertyDrawInstance<?> property : propertyDraws)
            query.addProperty(property, property.getSumProperty().getExpr(query.getMapExprs(), getModifier()));

        ImOrderMap<ImMap<ObjectInstance, Object>, ImMap<Object, Object>> resultSelect = query.execute(this, mQueryOrders.immutableOrder(), limitOffset);

        Set<Integer> notEmptyValues = new HashSet<>();
        LinkedHashMap<ImMap<ObjectInstance, Object>, ImMap<PropertyDrawInstance, Object>> result = new LinkedHashMap<>();
        MOrderExclMap<ImMap<ObjectInstance, Object>, ImMap<PropertyDrawInstance, Object>> mResult = MapFact.mOrderExclMap(resultSelect.size());
        for (int i = 0, size = resultSelect.size(); i < size; i++) {
            ImMap<ObjectInstance, Object> resultKey = resultSelect.getKey(i);
            ImMap<Object, Object> resultValue = resultSelect.getValue(i);

            MExclMap<ObjectInstance, Object> mGroupValue = MapFact.mExclMap();
            for (GroupObjectInstance group : getGroups())
                for (ObjectInstance object : group.objects)
                    if (classGroups.contains(group))
                        mGroupValue.exclAdd(object, resultKey.get(object));
                    else
                        mGroupValue.exclAdd(object, object.getObjectValue().getValue());
            ImMap<PropertyDrawInstance, Object> values = resultValue.filterIncl(propertyDraws);
            for(int j = 0; j < values.size(); j++) {
                if(values.getValue(j) != null)
                    notEmptyValues.add(j);
            }
            result.put(mGroupValue.immutable(), resultValue.filterIncl(propertyDraws));
        }
        for(Entry<ImMap<ObjectInstance, Object>, ImMap<PropertyDrawInstance, Object>> entry : result.entrySet()) {
            ImMap<PropertyDrawInstance, Object> sourceValues = entry.getValue();
            ImMap<PropertyDrawInstance, Object> targetValues = MapFact.EMPTY();
            for(int j = 0; j < sourceValues.size(); j++) {
                if(notEmptyValues.contains(j))
                    targetValues = targetValues.addExcl(sourceValues.getKey(j), sourceValues.getValue(j));
            }
            mResult.exclAdd(entry.getKey(), targetValues);    
        }

        return new FormData(mResult.immutableOrder());
    }

    public Object read(PropertyObjectInstance<?> property) throws SQLException, SQLHandledException {
        return property.read(this);
    }

    // ---------------------------------------- Events ----------------------------------------

    public void fireObjectChanged(ObjectInstance object, ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(new ObjectEventObject(object.entity.getSID()), stack);
    }

    private ChangeEvents getObjectEvents(ExecutionStack stack, GroupObjectInstance group) {
        return new ChangeEvents() {
            public void onFilterChanged() throws SQLException, SQLHandledException {
                fireOnUpdateKeys(stack, group, GroupObjectEventObject.Type.FILTER);
            }

            public void onOrderChanged() throws SQLException, SQLHandledException {
                fireOnUpdateKeys(stack, group, GroupObjectEventObject.Type.ORDER);
            }

            public void onSelectChanged() throws SQLException, SQLHandledException {
                fireOnUpdateKeys(stack, group, GroupObjectEventObject.Type.SELECT);
            }
        };
    }

    public void fireFilterGroupChanged(String filterGroup, ExecutionStack stack) throws SQLException, SQLHandledException {
        fireOnUserActivity(stack, filterGroup, UserEventObject.Type.FILTERGROUP);
    }

    public void fireFilterPropertyChanged(String filterProperty, ExecutionStack stack) throws SQLException, SQLHandledException {
        fireOnUserActivity(stack, filterProperty, UserEventObject.Type.FILTERPROPERTY);
    }

    public void fireOnInit(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.INIT, stack);
        if(options.initAction != null)
            options.initAction.execute(this, stack);
    }

    public void fireOnBeforeApply(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.BEFOREAPPLY, stack);
    }

    public void fireOnAfterApply(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.AFTERAPPLY, stack);
    }

    public void fireOnBeforeOk(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.BEFOREOK, stack);
    }

    public void fireOnAfterOk(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.AFTEROK, stack);
        formResult = FormCloseType.OK;
    }
    
    public void fireOnOk(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.OK, stack);
    }

    public void fireOnCancel(ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(FormEventType.CANCEL, stack);
    }

    public ImOrderSet<ActionValueImplement> getEventsOnOk() {
        return getEvents(FormEventType.OK);
    }
    public ImOrderSet<ActionValueImplement> getEventsOnApply() {
        return getEvents(FormEventType.APPLY);
    }

    public void fireOnClose(ExecutionStack stack) throws SQLException, SQLHandledException {
        formResult = FormCloseType.CLOSE;
        fireEvent(FormEventType.CLOSE, stack);
    }

    public void fireOnDrop(ExecutionStack stack) throws SQLException, SQLHandledException {
        formResult = FormCloseType.DROP;
        fireEvent(FormEventType.DROP, stack);
    }

    public void fireOnUpdateKeys(ExecutionStack stack, GroupObjectInstance groupObject, GroupObjectEventObject.Type type) throws SQLException, SQLHandledException {
        fireEvent(new GroupObjectEventObject(groupObject.getSID(), type), stack);
    }

    public void fireOnUserActivity(ExecutionStack stack, GroupObjectInstance groupObject, UserEventObject.Type type) throws SQLException, SQLHandledException {
        fireEvent(new UserEventObject(groupObject.getSID(), type), stack);
    }

    public void fireOnUserActivity(ExecutionStack stack, String filter, UserEventObject.Type type) throws SQLException, SQLHandledException {
        fireEvent(new UserEventObject(filter, type), stack);
    }

    public void fireContainerEvent(ExecutionStack stack, ComponentView container, boolean collapse) throws SQLException, SQLHandledException {
        fireEvent(new FormContainerEvent(container, collapse), stack, null, null);
    }

    public void fireClientEvent(ExecutionStack stack, FormServerEvent formEvent, PushAsyncResult pushedAsyncResult) throws SQLException, SQLHandledException {
        fireEvent(formEvent, stack, null, pushedAsyncResult);
    }

    public void fireChangeEvent(PropertyDrawInstance property, ExecutionStack stack, ImMap<ObjectInstance, ? extends ObjectValue> keys, boolean before) throws SQLException, SQLHandledException {
        fireEvent(new FormChangeEvent(property.getEntity(), before), stack, keys);
    }

    private void fireEvent(FormServerEvent eventObject, ExecutionStack stack) throws SQLException, SQLHandledException {
        fireEvent(eventObject, stack, null);
    }

    private void fireEvent(FormServerEvent eventObject, ExecutionStack stack, ImMap<ObjectInstance, ? extends ObjectValue> keys) throws SQLException, SQLHandledException {
        fireEvent(eventObject, stack, keys, null);
    }

    private void fireEvent(FormServerEvent eventObject, ExecutionStack stack, ImMap<ObjectInstance, ? extends ObjectValue> keys, PushAsyncResult pushedAsyncResult) throws SQLException, SQLHandledException {
        for(ActionValueImplement event : getEvents(eventObject, keys))
            event.execute(this, stack, pushedAsyncResult);
    }

    private ImOrderSet<ActionValueImplement> getEvents(FormServerEvent eventObject) {
        return getEvents(eventObject, null);
    }

    private ImOrderSet<ActionValueImplement> getEvents(FormServerEvent eventObject, ImMap<ObjectInstance, ? extends ObjectValue> keys) {
        MOrderSet<ActionValueImplement> mResult = SetFact.mOrderSet();
        Iterable<ActionObjectEntity<?>> actionsOnEvent = entity.getEventActionsListIt(eventObject);
        if (actionsOnEvent != null) {
            for (ActionObjectEntity<?> autoAction : actionsOnEvent) {
                if (securityPolicy.checkPropertyChangePermission(autoAction.property, autoAction.property)) { // для проверки null'ов и политики безопасности
                    ActionObjectInstance<? extends PropertyInterface> autoInstance = instanceFactory.getInstance(autoAction);
                    if(keys != null) {
                        autoInstance = autoInstance.getRemappedPropertyObject(keys, true);
                    }

                    mResult.add(autoInstance.getValueImplement(this));
                }
            }
        }
        return mResult.immutableOrder();
    }

    private FormCloseType formResult = FormCloseType.DROP;

    public FormCloseType getFormResult() {
        return formResult;
    }

    public DataSession getSession() {
        return session;
    }

    @Override
    public DataSession getChangesSession() {
        return session;
    }

    public Locale getLocale() {
        return locale;
    }
    
    private final IncrementChangeProps environmentIncrement;
    private final ImMap<SessionDataProperty, Pair<GroupObjectInstance, GroupObjectRowProp>> environmentIncrementSources;

    public class FormModifier extends OverridePropSourceSessionModifier<SessionDataProperty> {

        public FormModifier(String debugInfo, IncrementChangeProps overrideChange, FunctionSet<Property> forceDisableHintIncrement, FunctionSet<Property> forceDisableNoUpdate, FunctionSet<Property> forceHintIncrement, FunctionSet<Property> forceNoUpdate, SessionModifier modifier) {
            super(debugInfo, overrideChange, forceDisableHintIncrement, forceDisableNoUpdate, forceHintIncrement, forceNoUpdate, modifier);
        }

        @Override
        protected ImSet<Property> getSourceProperties(SessionDataProperty property) {
            Pair<GroupObjectInstance, GroupObjectRowProp> source = environmentIncrementSources.get(property);
            if(source == null)
                return SetFact.EMPTY();
            ImSet<Property> result = source.first.getUsedEnvironmentIncrementProps(source.second);
            if(result == null)
                return SetFact.EMPTY();
            return result;
        }

            // нужно не в транзакции, так как если откатится, у ведомления начнут приходить не целостными из restart и это может привести к странному поведению
            // поэтому по-хорошему надо делать явное обновление в restart (как updateSessionEventNotChangedOld), но пока делать не будем, а просто не будем update'ить в транзакции
//            @Override
//            protected boolean noUpdateInTransaction() {
//                return false;
//            }

        // recursion guard, just like in notifySourceChange (however this guard is needed optimization if property is really complex and thus uses a lot of prereads / materialized changes)
        private ImSet<Pair<GroupObjectInstance, GroupObjectRowProp>> updateChangesRecursionGuard = SetFact.EMPTY();

        public void updateEnvironmentIncrementProp(Pair<GroupObjectInstance, GroupObjectRowProp> source, IncrementChangeProps environmentIncrement, Result<ChangedData> changedProps, final ReallyChanged reallyChanged, boolean propsChanged, boolean dataChanged) throws SQLException, SQLHandledException {
            if(!updateChangesRecursionGuard.contains(source)) {
                ImSet<Pair<GroupObjectInstance, GroupObjectRowProp>> prevRecursionGuard = updateChangesRecursionGuard;
                updateChangesRecursionGuard = updateChangesRecursionGuard.addExcl(source);
                try {
                    source.first.updateEnvironmentIncrementProp(environmentIncrement, this, changedProps, reallyChanged, source.second, propsChanged, dataChanged);
                } finally {
                    updateChangesRecursionGuard = prevRecursionGuard;
                }
            }
        }

        @Override
        protected void updateSource(SessionDataProperty property, boolean dataChanged, boolean forceUpdate) throws SQLException, SQLHandledException {
            updateSource(environmentIncrementSources.get(property), false, dataChanged);
        }

        public void updateSource(Pair<GroupObjectInstance, GroupObjectRowProp> source, boolean propsChanged, boolean dataChanged) throws SQLException, SQLHandledException {
            if(!getSQL().isInTransaction()) { // если в транзакции предполагается что все обновится само (в форме - refresh будет)
                GroupObjectInstance group = source.first;
                if(!group.entity.isExplicitlyUsed(source.second) && (isHidden(group) || group.isPending())) { // only the actions over the group's rows read it, once the group is visible and refreshed
                    if(!updateChangesRecursionGuard.contains(source)) // it is being calculated right now
                        group.pendingUpdateRowProps.add(source.second);
                } else
                    updateEnvironmentIncrementProp(source, environmentIncrement, null, FormInstance.this, propsChanged, dataChanged);
            } else
                ServerLoggers.exinfoLog("FAILED TO UPDATE SOURCE IN TRANSACTION " + source);
        }
    }

    private FormModifier createModifier() {
        return new FormModifier(toString(), environmentIncrement, SetFact.EMPTY(), SetFact.EMPTY(), entity.getHintsIncrementTable(), entity.getHintsNoUpdate(), session.getModifier());
    }

    public Map<SessionModifier, FormModifier> modifiers = new HashMap<>();

    @ManualLazy
    public FormModifier getModifier() {
        SessionModifier sessionModifier = session.getModifier();
        FormModifier modifier = modifiers.get(sessionModifier);
        if (modifier == null) {
            modifier = createModifier();
            modifiers.put(sessionModifier, modifier);
        }
        return modifier;
    }

    public FormInstance getFormInstance() {
        return this;
    }

    public void formCancel(ExecutionContext context) throws SQLException, SQLHandledException {
        int result = (Integer) context.requestUserInteraction(new ConfirmClientAction("lsFusion", ThreadLocalContext.localize("{form.do.you.really.want.to.undo.changes}")));
        if (result == JOptionPane.YES_OPTION) {
            cancel(context.stack);
        }
    }

    private boolean needConfirm() {
        return manageSession && session.isStoredDataChanged() && !isEditing;
    }

    public void formClose(ExecutionContext<ClassPropertyInterface> context, boolean skipConfirmCloseDialog) throws SQLException, SQLHandledException {
        if (!context.isPushedConfirmedClose() && needConfirm() && !skipConfirmCloseDialog) {
            int result = (Integer) context.requestUserInteraction(new ConfirmClientAction("lsFusion", ThreadLocalContext.localize("{form.do.you.really.want.to.close.form}")));
            if (result != JOptionPane.YES_OPTION) {
                return;
            }
        }

        fireOnClose(context.stack);
        formHideAndDestroy(context);
    }

    private void formHideAndDestroy(ExecutionContext context) throws SQLException, SQLHandledException {
        ServerLoggers.remoteLifeLog("FORM HIDE : " + this);

        //reset all activeTab properties
        for(ComponentView activeTab : activeTabs.values()) {
                activeTab.updateActiveTabProperty(session, null);
        }

        // waits during the form's init, as the rest it addresses to its client does; closed as it is created - by its ON
        // INIT -, the form is not sent at all
        if (initInteractions != null)
            closedOnInit = true;
        interact(() -> {
            context.delayUserInteraction(new HideFormClientAction());

            // destroy will be postponed to the last response
            context.delayUserInteraction(new DestroyFormClientAction(Settings.get().getCloseConfirmedDelay(), Settings.get().getCloseNotConfirmedDelay()));
        });

        updateSessionOwner(false, context.stack);
    }

    public void formDrop(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        fireOnDrop(context.stack);
        formHideAndDestroy(context);
    }

    public void formOk(ExecutionContext context) throws SQLException, SQLHandledException {
        assert context.getEnv() == this;
        
        if (options.checkOnOk) {
            if (!checkApply(context.stack, context)) {
                return;
            }
        }

        BL.LM.dropBeforeCanceled(this);
        fireOnBeforeOk(context.stack);
        if(BL.LM.isBeforeCanceled(this))
            return;

        if (manageSession) {
            if (!context.apply(getEventsOnOk())) {
                return;
            }
        } else
            fireOnOk(context.stack);

        fireOnAfterOk(context.stack);

        formHideAndDestroy(context);
    }

    public void formRefresh() throws SQLException, SQLHandledException {
        if(!Settings.get().isDisableExternalAndForceClearHints())
            session.refresh();

        refreshData();
    }

    @Override
    public String toString() {
        return "FORM["+System.identityHashCode(this) + " - " + entity.getSID()+","+getClassListener()+"]";
    }

    @Override
    public void close() throws SQLException { // в общем случае пытается закрыть, а не закрывает объект
        explicitClose();
    }

    public List<String> getCustomReportPathList() throws SQLException, SQLHandledException {
        FormReportManager newFormManager = new StaticFormReportManager(entity, MapFact.EMPTY(), null, SetFact.EMPTY()); // можно теоретически interactiveFormManager использовать, но он в RemoteForm, а переносить его сюда, не хочется создавать такую зависимость 
        return newFormManager.getCustomReportPathList(FormPrintType.PRINT);
    }

    public static List<String> saveAndGetCustomReportPathList(FormEntity formEntity, boolean recreate) throws SQLException, SQLHandledException {
        FormReportManager newFormManager = new StaticFormReportManager(formEntity, MapFact.EMPTY(), null, SetFact.EMPTY());
        return newFormManager.saveAndGetCustomReportPathList(FormPrintType.PRINT, recreate);
    }


    @Override
    public QueryEnvironment getQueryEnv() {
        return env;
    }
}
