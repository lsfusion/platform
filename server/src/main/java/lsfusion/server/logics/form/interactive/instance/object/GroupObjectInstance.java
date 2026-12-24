package lsfusion.server.logics.form.interactive.instance.object;

import lsfusion.base.BaseUtils;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.*;
import lsfusion.base.col.interfaces.mutable.add.MAddMap;
import lsfusion.base.col.interfaces.mutable.mapvalue.ImFilterValueMap;
import lsfusion.base.col.interfaces.mutable.mapvalue.ThrowingFunction;
import lsfusion.interop.form.UpdateMode;
import lsfusion.interop.form.event.ChangeSelection;
import lsfusion.interop.form.object.table.grid.ListViewType;
import lsfusion.base.col.heavy.OrderedMap;
import lsfusion.interop.form.property.ClassViewType;
import lsfusion.interop.form.property.Compare;
import lsfusion.interop.form.property.PropertyGroupType;
import lsfusion.interop.form.property.PropertyReadType;
import lsfusion.server.base.caches.IdentityInstanceLazy;
import lsfusion.server.base.caches.IdentityLazy;
import lsfusion.server.base.controller.stack.StackMessage;
import lsfusion.server.base.controller.stack.ThisMessage;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.OperationOwner;
import lsfusion.server.data.QueryEnvironment;
import lsfusion.server.data.expr.Expr;
import lsfusion.server.data.expr.formula.FormulaUnionExpr;
import lsfusion.server.data.expr.formula.StringOverrideFormulaImpl;
import lsfusion.server.data.expr.key.KeyExpr;
import lsfusion.server.data.expr.query.GroupExpr;
import lsfusion.server.data.expr.query.GroupType;
import lsfusion.server.data.expr.query.RecursiveExpr;
import lsfusion.server.data.expr.value.ValueExpr;
import lsfusion.server.data.expr.where.classes.data.CompareWhere;
import lsfusion.server.data.query.MapKeysInterface;
import lsfusion.server.data.query.Query;
import lsfusion.server.data.query.modify.Modify;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.table.SessionData;
import lsfusion.server.data.table.SessionTable;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.NullValue;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.data.where.Where;
import lsfusion.server.language.action.LA;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.action.session.change.PropertyChange;
import lsfusion.server.logics.action.session.change.increment.IncrementChangeProps;
import lsfusion.server.logics.action.session.change.modifier.Modifier;
import lsfusion.server.logics.action.session.classes.change.UpdateCurrentClassesSession;
import lsfusion.server.logics.action.session.table.NoPropertyTableUsage;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.OrderClass;
import lsfusion.server.logics.classes.user.BaseClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.form.interactive.UpdateType;
import lsfusion.server.logics.form.interactive.changed.ChangedData;
import lsfusion.server.logics.form.interactive.changed.MFormChanges;
import lsfusion.server.logics.form.interactive.changed.ReallyChanged;
import lsfusion.server.logics.form.interactive.instance.FormEnvironment;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.filter.AndFilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.CompareFilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.FilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.OrFilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.UserFilterInstance;
import lsfusion.server.logics.form.interactive.instance.order.OrderInstance;
import lsfusion.server.logics.form.interactive.instance.property.ActionObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyReaderInstance;
import lsfusion.server.logics.form.interactive.listener.CustomClassListener;
import lsfusion.server.logics.form.interactive.property.GroupObjectRowProp;
import lsfusion.server.logics.form.stat.LimitOffset;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.server.logics.property.implement.PropertyRevImplement;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.profiler.ProfiledObject;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

import static lsfusion.base.BaseUtils.immutableCast;

public class GroupObjectInstance implements MapKeysInterface<ObjectInstance>, ProfiledObject {
    public final SeekOrderObjects SEEK_HOME = new SeekOrderObjects(false);
    public final SeekOrderObjects SEEK_END = new SeekOrderObjects(true);
    public SeekOrderObjects SEEK_PREV() {
        return new SeekOrderObjects(false, getGroupObjectValue());
    }

    public final PropertyObjectInstance propertyBackground;
    public final PropertyObjectInstance propertyForeground;
    public final PropertyObjectInstance propertyCustomOptions;
    final static int DIRECTION_DOWN = 1;
    final static int DIRECTION_UP = 2;
    final static int DIRECTION_CENTER = 3;

    public RowBackgroundReaderInstance rowBackgroundReader = new RowBackgroundReaderInstance();
    public RowForegroundReaderInstance rowForegroundReader = new RowForegroundReaderInstance();
    public RowSelectReaderInstance rowSelectReader = new RowSelectReaderInstance();
    public CustomOptionsReaderInstance customOptionsReader = new CustomOptionsReaderInstance();

    public final GroupObjectEntity entity;

    private boolean countTreeSubElements = true;

    public static ImSet<ObjectInstance> getObjects(ImSet<GroupObjectInstance> groups) {
        MExclSet<ObjectInstance> mResult = SetFact.mExclSet();
        for(GroupObjectInstance group : groups)
            mResult.exclAddAll(group.objects);
        return mResult.immutable();
    }

    public static ImOrderSet<ObjectInstance> getOrderObjects(ImOrderSet<GroupObjectInstance> groups) {
        MOrderExclSet<ObjectInstance> mResult = SetFact.mOrderExclSet();
        for(GroupObjectInstance group : groups)
            mResult.exclAddAll(group.getOrderObjects());
        return mResult.immutableOrder();
    }

    public ImSet<ObjectInstance> objects; //
    private final ImOrderSet<ObjectInstance> orderObjects;
    public ImOrderSet<ObjectInstance> getOrderObjects() {
        return orderObjects;
    }

    public String toString() {
        return objects.toString();
    }

    // глобальный идентификатор чтобы писать во GroupObjectTable
    public int getID() {
        return entity.getID();
    }

    public String getSID() {
        return entity.getSID();
    }

    public String getIntegrationSID() {
        return entity.getIntegrationSIDValue();
    }

    public ObjectInstance getObjectInstance(String objectSID) {
        for (ObjectInstance object : objects)
            if (object.getSID().equals(objectSID))
                return object;
        return null;
    }

    public Integer pageSize;
    public int getPageSize() {
        assert !isInTree();
        return pageSize;
    }
    public int getGroupPageSize() {
        assert !isInTree();
        return getPageSize();
    }

    public void setPageSize(Integer pageSize) {
        if(entity.getPageSize() == null && !pageSize.equals(this.pageSize)){
            updated |= UPDATED_PAGESIZE;
            this.pageSize = pageSize;
        }
    }

    public void forceRefresh() {
        updated |= UPDATED_FORCE;
    }
    public boolean toRefresh() { // hack to not keep state at client, just resend it with every view (grid / pivot) change
        return (updated & UPDATED_FORCE) != 0;
    }

    private boolean autoUpdateMode = true;
    public void setUpdateMode(UpdateMode updateMode) {
        if(updateMode == UpdateMode.FORCE)
            updated |= UPDATED_FORCEMODE;
        else
            autoUpdateMode = updateMode == UpdateMode.AUTO;
    }
    public boolean toUpdate() {
        return autoUpdateMode || (updated & UPDATED_FORCEMODE) != 0;
    }

    public GroupMode groupMode; // active

    public GroupMode setGroupMode;
    public void changeGroupMode(GroupMode groupMode) {
        setGroupMode = groupMode;
    }

    public ClassViewType viewType = ClassViewType.DEFAULT;

    @IdentityInstanceLazy
    public ImRevMap<ObjectInstance, KeyExpr> getMapKeys() {
        return KeyExpr.getMapKeys(objects);
    }

    public Integer order = 0;

    public GroupObjectInstance(GroupObjectEntity entity, ImOrderSet<ObjectInstance> objects,
                               PropertyObjectInstance propertyBackground, PropertyObjectInstance propertyForeground, PropertyObjectInstance propertyCustomOptions,
                               ImMap<ObjectInstance, PropertyObjectInstance> parent, ImMap<GroupObjectRowProp, PropertyRevImplement<ClassPropertyInterface, ObjectInstance>> props) {

        this.entity = entity;

        this.objects = objects.getSet();
        this.orderObjects = objects;

        this.propertyBackground = propertyBackground;
        this.propertyForeground = propertyForeground;
        this.propertyCustomOptions = propertyCustomOptions;

        for(ObjectInstance object : objects)
            object.groupTo = this;

        this.viewType = entity.getViewType();

        this.pageSize = entity.getPageSize();

        this.parent = parent;
        this.props = props;
    }

    // caches
    public ImSet<FilterInstance> filters = null;
    public ImSet<FilterInstance> combinedAllFixedFilters;

    public ImSet<FilterInstance> getFixedFilters(boolean withClassFilter, boolean noCombine) {
        ImSet<FilterInstance> result = this.fixedFilters;
        if(withClassFilter) {
            result = result.merge(classFilter);
            if(!noCombine && !Settings.get().isDisableCombineFilters()) {
                if(combinedAllFixedFilters == null)
                    combinedAllFixedFilters = SetFact.singleton(FilterInstance.combineCached(result, true));
                return combinedAllFixedFilters;
            }
        }
        return result;
    }

    public ImSet<FilterInstance> getDynamicFilters(DynamicFilters dynamicFilters) {
        return SetFact.fromJavaSet(regularFilters).
                merge(combineUserFilters(dynamicFilters.filterUserFilters(userFilters.mapListValues(userFilter -> userFilter.filter)))).
                merge(dynamicFilters.filterViewFilters(SetFact.fromJavaSet(viewFilters)));
    }

    private boolean hasDynamicFilters() {
        return !regularFilters.isEmpty() || !userFilters.isEmpty() || !viewFilters.isEmpty();
    }

    public interface DynamicFilters {

        ImList<FilterInstance> filterUserFilters(ImList<FilterInstance> userFilters);
        ImSet<FilterInstance> filterViewFilters(ImSet<FilterInstance> viewFilters);

        DynamicFilters ALL = new DynamicFilters() {
            @Override
            public ImList<FilterInstance> filterUserFilters(ImList<FilterInstance> userFilters) {
                return userFilters;
            }

            @Override
            public ImSet<FilterInstance> filterViewFilters(ImSet<FilterInstance> viewFilters) {
                return viewFilters;
            }
        };
    }

    public static DynamicFilters NOVIEWUSERFILTER(PropertyDrawInstance userProperty) {
        return new DynamicFilters() {
            @Override
            public ImList<FilterInstance> filterUserFilters(ImList<FilterInstance> userFilters) {
                return userFilters.filterList(element -> !(element instanceof CompareFilterInstance && ((CompareFilterInstance<?>) element).hasProperty(userProperty.getFilterProperty())));
            }

            @Override
            public ImSet<FilterInstance> filterViewFilters(ImSet<FilterInstance> viewFilters) {
                return SetFact.EMPTY();
            }
        };
    }

    public ImSet<FilterInstance> getFilters() {
        return getFilters( false);
    }
    public ImSet<FilterInstance> getFilters(boolean noCombine) {
        return getFilters(DynamicFilters.ALL, noCombine);
    }
    public ImSet<FilterInstance> getFilters(DynamicFilters dynamicFilters, boolean noCombine) {
        if(dynamicFilters == DynamicFilters.ALL && !noCombine) {
            if (filters == null)
                filters = calculateFilters(dynamicFilters, noCombine);
            return filters;
        }

        return calculateFilters(dynamicFilters, noCombine);
    }

    private ImSet<FilterInstance> calculateFilters(DynamicFilters dynamicFilters, boolean noCombine) {
        ImSet<FilterInstance> result = getFixedFilters(true, noCombine).merge(getDynamicFilters(dynamicFilters));
        if(!noCombine && !Settings.get().isDisableCombineFilters())
            result = SetFact.singleton(FilterInstance.combineCached(result, true));
        return result;
    }

    private boolean dynamicFiltersSet;

    private void dynamicFiltersUpdated() {
        filters = null;
        dynamicFiltersSet = true;
        updated |= UPDATED_FILTER;
    }

    private ImSet<FilterInstance> combineUserFilters(ImList<FilterInstance> userFilters) {
        if(userFilters.isEmpty()) // optimization
            return SetFact.EMPTY();

        FilterInstance comboFilter = null;
        List<List<FilterInstance>> organizedFilters = new ArrayList<>();
        List<FilterInstance> orFilters = new ArrayList<>();
        for (FilterInstance filter : userFilters) {
            orFilters.add(filter);
            if (filter.junction) {
                organizedFilters.add(orFilters);
                orFilters = new ArrayList<>();
            }
        }
        if (!orFilters.isEmpty())
            organizedFilters.add(orFilters);

        List<FilterInstance> ands = new ArrayList<>();
        for (List<FilterInstance> ors : organizedFilters) {
            FilterInstance filt = null;
            for (FilterInstance filter : ors) {
                if (filt == null) {
                    filt = filter;
                    continue;
                }
                filt = new OrFilterInstance(filt, filter);
            }
            ands.add(filt);
        }

        for (FilterInstance filter : ands) {
            if (comboFilter == null) {
                comboFilter = filter;
                continue;
            }
            comboFilter = new AndFilterInstance(comboFilter, filter);
        }

        if(comboFilter != null)
            return SetFact.singleton(comboFilter);

        return userFilters.toOrderSet().getSet();
    }

    // вообще все фильтры
    public ImSet<FilterInstance> fixedFilters = SetFact.EMPTY();
    public FilterInstance classFilter;

    private ImList<UserFilterInstance> userFilters = ListFact.EMPTY();

    public ImList<UserFilterInstance> getUserFilters() {
        return userFilters;
    }

    // the filters the group has change nothing. Returns whether they changed
    public boolean setUserFilters(ImList<UserFilterInstance> userFilters) {
        if(!BaseUtils.hashEquals(this.userFilters, userFilters)) {
            this.userFilters = userFilters;

            dynamicFiltersUpdated();
            updated |= UPDATED_USERFILTER;
            return true;
        }
        return false;
    }

    private final Set<FilterInstance> regularFilters = new HashSet<>();
    public void addRegularFilter(FilterInstance filter) {
        regularFilters.add(filter);

        dynamicFiltersUpdated();
    }

    public void removeRegularFilter(FilterInstance filter) {
        regularFilters.remove(filter);

        dynamicFiltersUpdated();
    }

    private final Set<FilterInstance> viewFilters = new HashSet<>();
    public void setViewFilters(Set<FilterInstance> filters) {
        if(!BaseUtils.hashEquals(viewFilters, filters)) {
            viewFilters.clear();
            viewFilters.addAll(filters);
            dynamicFiltersUpdated();
        }
    }

    public ImOrderMap<OrderInstance, Boolean> fixedOrders = MapFact.EMPTYORDER();

    // обертку потому как сложный assertion
    private ImOrderMap<OrderInstance,Boolean> setOrders = null;
    public ImOrderMap<OrderInstance,Boolean> getSetOrders() {
        if(setOrders==null) // the reads of the group have to be totally ordered (stable / paginatable results), so the group objects are appended as the order tiebreak (the static analog is GroupObjectEntity.fixOrders, the property analog is GroupProperty.fixOrders)
            setOrders = userOrders.mergeOrder(fixedOrders).mergeOrder(getOrderObjects().toOrderMap(false));

        return setOrders;
    }
    private ImOrderMap<OrderInstance,Boolean> userOrders = MapFact.EMPTYORDER();
    // the column each user order is by, as it was set
    private ImMap<OrderInstance, PropertyColumn> userOrderColumns = MapFact.EMPTY();

    // the user orders by their columns, in priority order; true - descending
    public ImOrderMap<PropertyColumn, Boolean> getUserOrders() {
        return userOrders.mapOrderKeys(userOrderColumns::get);
    }

    // all the user orders at once; true - descending. The orders the group has change nothing; of two columns of one
    // order - two draws of one property - the first one is kept, and the same orders by other columns change only the
    // columns reported, not the rows. Returns whether they changed
    public boolean setUserOrders(ImOrderMap<PropertyColumn, Boolean> orders) {
        ImOrderMap<PropertyColumn, Boolean> prevOrders = getUserOrders();
        if(BaseUtils.hashEquals(prevOrders, orders))
            return false;

        OrderedMap<OrderInstance, Boolean> mOrders = new OrderedMap<>();
        Map<OrderInstance, PropertyColumn> columns = new HashMap<>();
        for (int i = 0, size = orders.size(); i < size; i++) {
            PropertyColumn column = orders.getKey(i);
            OrderInstance order = column.property.getOrderProperty().getRemappedPropertyObject(column.columnKeys, false);
            if (columns.putIfAbsent(order, column) == null)
                mOrders.put(order, orders.getValue(i));
        }
        ImOrderMap<OrderInstance, Boolean> newOrders = MapFact.fromJavaOrderMap(mOrders);
        if(!BaseUtils.hashEquals(newOrders, userOrders)) {
            userOrders = newOrders;
            setOrders = null;
            updated |= UPDATED_ORDER;
        }
        userOrderColumns = MapFact.fromJavaMap(columns);
        // reported even when unchanged: the client is told what the request was reduced to
        updated |= UPDATED_USERORDER;
        // a second column of an ordered property is dropped, so the request may leave the orders as they were
        return !BaseUtils.hashEquals(getUserOrders(), prevOrders);
    }

    // с активным интерфейсом, assertion что содержит все ObjectInstance
    public ImOrderMap<OrderInstance,Boolean> orders = MapFact.EMPTYORDER();

    boolean upKeys, downKeys;
    public ImOrderMap<ImMap<ObjectInstance,DataObject>,ImMap<OrderInstance,ObjectValue>> keys = MapFact.EMPTYORDER();

    // 0 !!! - изменился объект, 1 - класс объекта, 2 !!! - отбор, 3 !!! - хоть один класс, 4 !!! - классовый вид

    public final static int UPDATED_OBJECT = (1);
    public final static int UPDATED_KEYS = (1 << 2);
    public final static int UPDATED_FORCEMODE = (1 << 4);

    public final static int UPDATED_ORDER = (1 << 5);
    public final static int UPDATED_FILTER = (1 << 6);
    public final static int UPDATED_SELECT = (1 << 14);

    public final static int UPDATED_EXPANDS = (1 << 7);
    public final static int UPDATED_PAGESIZE = (1 << 8);

    public final static int UPDATED_FORCE = (1 << 9);
    public final static int UPDATED_FILTERPROP = (1 << 10);
    public final static int UPDATED_ORDERPROP = (1 << 11);
    public final static int UPDATED_SELECTPROP = (1 << 12);

    public final static int UPDATED_VIEWTYPEVALUE = (1 << 13);

    // the user orders / filters were set, so the form reports them to the client (FormChanges). Unlike UPDATED_ORDER /
    // UPDATED_FILTER they are not there from the start: a group nothing has set them for has nothing to report
    public final static int UPDATED_USERORDER = (1 << 15);
    public final static int UPDATED_USERFILTER = (1 << 16);

    public int updated = UPDATED_ORDER | UPDATED_FILTER;

    private boolean assertNull() {
        Iterator<ObjectInstance> it = objects.iterator();
        boolean isNull = it.next().getObjectValue() instanceof NullValue; 
        for(ObjectInstance object : objects)
            if((object.getObjectValue() instanceof NullValue)!=isNull)
                return false;
        return true;
    }

    public void forceUpdateKeys() {
        updated |= UPDATED_FILTER;
    }

    public boolean isNull() {
//        assert assertNull();
//        return objects.iterator().next().getObjectValue() instanceof NullValue;
        for (ObjectInstance object : GroupObjectInstance.getObjects(getUpTreeGroups()))
            if (object.getObjectValue() instanceof NullValue) return true;
        return false;
    }

    public ImMap<ObjectInstance,DataObject> getGroupObjectValue() {
        if(isNull())
            return MapFact.EMPTY();

        return GroupObjectInstance.getObjects(getUpTreeGroups()).mapValues(ObjectInstance::getDataObject);
    }

    public ImMap<ObjectInstance,DataObject> findGroupObjectValue(ImMap<ObjectInstance, Object> map) {
        for(ImMap<ObjectInstance, DataObject> keyRow : keys.keyIt()) {
            boolean equal = true;
            for(int i=0,size=keyRow.size();i<size;i++) {
                if(!keyRow.getValue(i).object.equals(map.get(keyRow.getKey(i)))) {
                    equal = false;
                    break;
                }
            }
            if(equal) {
                return keyRow;
            }
        }

        // actually clients call this method only for grids, and rows that are in that grids (i.e in keys collection), so upper cycle should exit before getting to this code
        // however there was a comment that in web-client because of some race conditions this code also might be called
        return null;
//        throw new RuntimeException("key not found");
    }

    public UpdateType getUpdateType() throws SQLException, SQLHandledException {
        return entity.getUpdateType(this);
    }

    @Override
    public Object getProfiledObject() {
        return entity;
    }

    public static ImMap<ObjectInstance, ValueClass> getGridClasses(ImSet<ObjectInstance> objects) {
        return objects.filterFn(element -> !element.noClasses).mapValues(ObjectInstance::getGridClass);
    }

    public static class FilterProcessor {
        protected final GroupObjectInstance groupObject;

        public FilterProcessor(GroupObjectInstance groupObject) {
            this.groupObject = groupObject;
        }

        public Where process(FilterInstance filt, ImMap<ObjectInstance, ? extends Expr> mapKeys, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
            return filt.getWhere(mapKeys, modifier, reallyChanged, null);
        }

        public ImSet<FilterInstance> getFilters() {
            return groupObject.getFilters();
        }
    }
    public Where getWhere(ImMap<ObjectInstance, ? extends Expr> mapKeys, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        return getWhere(mapKeys, modifier, reallyChanged, new FilterProcessor(this));
    }
    public Where getWhere(ImMap<ObjectInstance, ? extends Expr> mapKeys, Modifier modifier, ReallyChanged reallyChanged, FilterProcessor processor) throws SQLException, SQLHandledException {
        Where where = Where.TRUE();
        for(FilterInstance filt : processor.getFilters()) {
            Where filtWhere = processor.process(filt, mapKeys, modifier, reallyChanged);
            if(filtWhere == null)
                continue;
            where = where.and(filtWhere);
        }
        return where;
    }

    public Where getWhere(ImMap<ObjectInstance, ? extends Expr> mapKeys, Modifier modifier) throws SQLException, SQLHandledException {
        return getWhere(mapKeys, modifier, null);
    }

    public ImMap<ObjectInstance,ObjectValue> getNulls() {
        return NullValue.getMap(getObjects(getUpTreeGroups()));
    }

    boolean isSolid() {
        Iterator<ObjectInstance> i = objects.iterator();
        boolean read = i.next() instanceof CustomObjectInstance;
        while(i.hasNext())
            if(read != i.next() instanceof CustomObjectInstance)
                return false;
        return true;
    }

    public void setClassListener(CustomClassListener classListener) {
        for (ObjectInstance object : objects)
            if (object instanceof CustomObjectInstance)
                ((CustomObjectInstance)object).setClassListener(classListener);
    }

    public boolean isInTree() {
        return treeGroup!=null || parent!=null;
    }

    public TreeGroupInstance treeGroup = null;
    public ImOrderSet<GroupObjectInstance> getOrderDownTreeGroups() {
        return treeGroup!=null?treeGroup.getDownTreeGroups(this):SetFact.EMPTYORDER();
    }
    public ImSet<GroupObjectInstance> getDownTreeGroups() {
        return getOrderDownTreeGroups().getSet();
    }
    public GroupObjectInstance getUpTreeGroup() {
        return treeGroup!=null?treeGroup.getUpTreeGroup(this):null;
    }
    public ImOrderSet<GroupObjectInstance> getOrderUpTreeGroups() {
        return treeGroup!=null?treeGroup.getUpTreeGroups(this):SetFact.singletonOrder(this);
    }
    public ImSet<GroupObjectInstance> getUpTreeGroups() {
        return getOrderUpTreeGroups().getSet();
    }

    public static ImSet<GroupObjectInstance> getUpTreeGroups(ImSet<GroupObjectInstance> groups) {
        MSet<GroupObjectInstance> mResult = SetFact.mSet();
        for(GroupObjectInstance group : groups)
            mResult.addAll(group.getUpTreeGroups());
        return mResult.immutable();
    }

    public final ImMap<ObjectInstance, PropertyObjectInstance> parent;

    // поиски по свойствам\объектам
    public SeekObjects userSeeks = null;

    public void addSeek(OrderInstance order, ObjectValue value) {
        if(userSeeks==null || userSeeks == SEEK_NULL)
            userSeeks = SEEK_PREV();
        userSeeks = ((SeekOrderObjects)userSeeks).add(order, value);
    }

    public void dropSeek(ObjectInstance object) {
        if(userSeeks==null || userSeeks == SEEK_NULL)
            userSeeks = SEEK_PREV();
        userSeeks = ((SeekOrderObjects)userSeeks).remove(object);
    }

    public SeekObjects getSeekObjects(UpdateType seek) {
        switch (seek) {
            case FIRST:
                return SEEK_HOME;
            case LAST:
                return SEEK_END;
            case NULL:
                return SEEK_NULL;
            case PREV:
                return SEEK_PREV();
        }
        throw new UnsupportedOperationException();
    }
    public void seek(UpdateType seek, FormInstance eventForm, ChangeSelection changeSelection) throws SQLException, SQLHandledException {
        userSeeks = getSeekObjects(seek);

        changeSelection(eventForm, changeSelection, seek);
    }

    @IdentityLazy
    public ImSet<DataObjectInstance> getFreeDataObjects() throws SQLException, SQLHandledException {

        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();

        final ImSet<KeyExpr> usedContext = immutableCast(getWhere(mapKeys, Property.defaultModifier, null, new FilterProcessor(this) {
            @Override
            public ImSet<FilterInstance> getFilters() {
                return getFixedFilters(false, false);
            }
        }).getOuterKeys());

        return immutableCast(objects.filterFn(object -> { // если DataObject и нету ключей
            return object instanceof DataObjectInstance && !usedContext.contains(mapKeys.get(object));
        }));
    }

    public NoPropertyTableUsage<ObjectInstance> keyTable = null;
    public NoPropertyTableUsage<ObjectInstance> expandTable = null;

    // так как в updateKeys мы не drop'аем таблицу (чтобы не collapse'илось дерево) надо обновлять классы
    public void updateExpandClasses(final UpdateCurrentClassesSession session) throws SQLException, SQLHandledException {
        if(expandTable != null) {
            final SessionData sessionData = expandTable.saveData();
            expandTable.updateCurrentClasses(session);
            session.addRollbackInfo(() -> {
                OperationOwner owner = session.env.getOpOwner();
                expandTable.drop(session.sql, owner);
                expandTable.rollData(session.sql, sessionData, owner);
            });
        }
    }

    private Where getExpandWhere(ImMap<ObjectInstance, ? extends Expr> mapKeys) {
        if(expandTable==null)
            return Where.FALSE();
        else
            return expandTable.getWhere(mapKeys);
    }
    
    // the problem that here it is not guaranteed that DataObject types will be the same as in ObjectInstance (and this will lead to incorrect equals, for example in updateDrawProps where is equal to keysTable, which types are object base classes)
    private <V> ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<V, ObjectValue>> castExecuteObjects(ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<V, ObjectValue>> rows) {
        return SessionData.castTypes(rows, typeGetter);        
    }

    public void expandCollapseUp(FormInstance form, ImMap<ObjectInstance, DataObject> objects, boolean expand) throws SQLException, SQLHandledException {
        if (expandTable == null)
            expandTable = createKeyTable("expgo");

        if(parent != null) {
            Query<ObjectInstance, String> query = getRecursiveExpandQuery(false, objects, form.getModifier(), form);
            expandTable.modifyRows(form.session.sql, query, form.session.baseClass, expand ? Modify.LEFT : Modify.DELETE, form.getQueryEnv(), SessionTable.nonead);
        } else
            expandTable.modifyRecord(form.session.sql, objects, expand ? Modify.LEFT : Modify.DELETE, form.session.getOwner());

        updated |= UPDATED_EXPANDS;
    }

    public void expandCollapseDown(FormInstance form, ImMap<ObjectInstance, DataObject> value, boolean expand) throws SQLException, SQLHandledException {
        if (expandTable == null)
            expandTable = createKeyTable("expgo");

        expandTable.modifyRecord(form.session.sql, value, expand ? Modify.LEFT : Modify.DELETE, form.session.getOwner());

        updated |= UPDATED_EXPANDS;
    }

    public void expandCollapseAll(FormInstance form, boolean current, boolean expand) throws SQLException, SQLHandledException {
        expandCollapseAll(form, null, current, expand);
    }

    // current: the row given, or with none the current one, and the rows below it - and while there is no current row
    // either, every row of the top, as when not current; not current: every row of the group under the open rows above
    public void expandCollapseAll(FormInstance form, ImMap<ObjectInstance, DataObject> value, boolean current, boolean expand) throws SQLException, SQLHandledException {
        if (current && (value != null || !isNull())) {
            expandCollapseAll(form, value != null ? value : getGroupObjectValue(), expand);
        } else {
            GroupObjectInstance upTreeGroup = getUpTreeGroup();
            if (upTreeGroup == null)
                expandCollapseAllUnder(form, null, expand);
            // with no expand table above, no row there has ever been open, and the group shows no row to open or close
            else if (upTreeGroup.expandTable != null)
                expandCollapseAllUnder(form, upTreeGroup.expandTable, expand);
        }
    }

    // opens or closes the row given - and, in a group that recurses, every row of the group below it - and the rows of
    // the groups below under them
    private void expandCollapseAll(FormInstance form, ImMap<ObjectInstance, DataObject> objects, boolean expand) throws SQLException, SQLHandledException {
        NoPropertyTableUsage<ObjectInstance> rows = createKeyTable("expinggo");
        try {
            if(parent != null) {
                Query<ObjectInstance, String> query = getRecursiveExpandQuery(true, objects, form.getModifier(), form);
                rows.writeRows(form.session.sql, query, form.session.baseClass, form.getQueryEnv(), SessionTable.nonead);
            } else
                rows.modifyRecord(form.session.sql, objects, Modify.ADD, form.session.getOwner());
            expandCollapse(form, rows, expand);
        } finally {
            rows.drop(form.session.sql, form.getQueryEnv().getOpOwner());
        }
    }

    // opens or closes every row of this group under the rows of the group above that a table holds, or, with no table
    // at the top of the tree, every row of it - and the rows of the groups below under them
    private void expandCollapseAllUnder(FormInstance form, NoPropertyTableUsage<ObjectInstance> upRows, boolean expand) throws SQLException, SQLHandledException {
        NoPropertyTableUsage<ObjectInstance> rows = createKeyTable("expinggo");
        try {
            rows.writeRows(form.session.sql, getAllExpandQuery(upRows, form.getModifier(), form), form.session.baseClass, form.getQueryEnv(), SessionTable.nonead);
            expandCollapse(form, rows, expand);
        } finally {
            rows.drop(form.session.sql, form.getQueryEnv().getOpOwner());
        }
    }

    // opens or closes the rows a table holds and, in the groups below, every row under them - only these rows: a row
    // opened or closed anywhere else stays as it is
    private void expandCollapse(FormInstance form, NoPropertyTableUsage<ObjectInstance> rows, boolean expand) throws SQLException, SQLHandledException {
        if (expandTable == null)
            expandTable = createKeyTable("expgo");
        expandTable.modifyRows(form.session.sql, rows.getQuery(), form.session.baseClass, expand ? Modify.LEFT : Modify.DELETE, form.getQueryEnv(), SessionTable.nonead);
        updated |= UPDATED_EXPANDS;

        GroupObjectInstance downGroup = treeGroup.getDownTreeGroup(this);
        if (downGroup != null)
            downGroup.expandCollapseAllUnder(form, rows, expand);
    }

    private Where getRecursiveStepWhere(ImRevMap<ObjectInstance, KeyExpr> mapKeys1, ImMap<ObjectInstance, ? extends Expr> mapKeys2, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        return CompareWhere.compare(mapKeys1, parent.<Expr, SQLException, SQLHandledException>mapValuesEx(value -> value.getExpr(mapKeys2, modifier, reallyChanged)));
    }

    private Where getRecursiveExpandWhere(ImMap<ObjectInstance, DataObject> objects, boolean down, final ImRevMap<ObjectInstance, ? extends Expr> mapExprs, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();
        ImRevMap<KeyExpr, KeyExpr> mapKeysPrevKeys = KeyExpr.getMapKeys(mapKeys.valuesSet());
        final ImRevMap<ObjectInstance, KeyExpr> mapPrevKeys = mapKeys.join(mapKeysPrevKeys);

        Where initialWhere = CompareWhere.compareValues(mapKeys, objects);

        ImMap<ObjectInstance, DataObject> upObjects = objects.removeIncl(mapKeys.keys());
        ImMap<ObjectInstance, Expr> upExprs = ObjectValue.getMapExprs(upObjects);
        Where stepWhere = getTreeWhere(upExprs.addExcl(mapKeys), modifier, reallyChanged).and(
                          down ? getRecursiveStepWhere(mapPrevKeys, upExprs.addExcl(mapKeys), modifier, reallyChanged)
                               : getRecursiveStepWhere(mapKeys, upExprs.addExcl(mapPrevKeys), modifier, reallyChanged));
        Where recursiveWhere = RecursiveExpr.create(mapKeysPrevKeys, ValueExpr.get(initialWhere), ValueExpr.get(stepWhere), mapKeys.crossJoin(mapExprs)).getWhere();

        return recursiveWhere.and(CompareWhere.compareInclValues(mapExprs, upObjects));
    }

    private Where getTreeWhere(ImMap<ObjectInstance, ? extends Expr> mapExprs, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        if (parent == null || !hasDynamicFilters())
            return getWhere(mapExprs, modifier, reallyChanged);

        final ImRevMap<ObjectInstance, KeyExpr> mapAllKeys = KeyExpr.getMapKeys(mapExprs.keys());
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = mapAllKeys.filterInclRev(objects);
        ImRevMap<KeyExpr, KeyExpr> mapKeysPrevKeys = KeyExpr.getMapKeys(mapKeys.valuesSet());

        ImMap<ObjectInstance, Expr> parentExprs = parent.mapValuesEx((ThrowingFunction<PropertyObjectInstance, Expr, SQLException, SQLHandledException>) value -> value.getExpr(mapAllKeys, modifier, reallyChanged));
        Where initialWhere = getWhere(mapAllKeys, modifier, reallyChanged).and(
                             getWhere(MapFact.override(mapAllKeys, parentExprs), modifier, reallyChanged).not());
        Where stepWhere = getFixedWhere(mapAllKeys, modifier, reallyChanged).and(
                          getRecursiveStepWhere(mapKeys, MapFact.override(mapAllKeys, mapKeys.join(mapKeysPrevKeys)), modifier, reallyChanged));
        Where matchWhere = getWhere(mapExprs, modifier, reallyChanged);
        // an object of the upper groups that the filters do not read is not a key of the recursion: nothing there gives it a class
        ImSet<KeyExpr> usedKeys = immutableCast(initialWhere.getOuterKeys().merge(stepWhere.getOuterKeys()));
        // one that they read but leave without a class, in some of their branches or in all, takes the rows of its group, in the matches and in the path to them
        for (GroupObjectInstance upGroup : getOrderUpTreeGroups().reverseOrder()) // from the nearest one: the filters of a group read the groups above it
            if (upGroup != this && upGroup.isUnbounded(initialWhere, mapAllKeys, usedKeys)) {
                initialWhere = initialWhere.and(upGroup.getTreeWhere(mapAllKeys, modifier, reallyChanged));
                matchWhere = matchWhere.and(upGroup.getTreeWhere(mapExprs, modifier, reallyChanged));
                usedKeys = usedKeys.merge(BaseUtils.<ImSet<KeyExpr>>immutableCast(initialWhere.getOuterKeys()));
            }
        return matchWhere.or(
               RecursiveExpr.create(mapKeysPrevKeys, ValueExpr.get(initialWhere), ValueExpr.get(stepWhere), mapAllKeys.filterValuesRev(usedKeys).crossJoin(mapExprs)).getWhere());
    }

    private Where getFixedWhere(ImMap<ObjectInstance, ? extends Expr> mapKeys, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        return getWhere(mapKeys, modifier, reallyChanged, new FilterProcessor(this) {
            @Override
            public ImSet<FilterInstance> getFilters() {
                return getFixedFilters(true, false);
            }
        });
    }

    private Query<ObjectInstance, String> getRecursiveExpandQuery(boolean down, ImMap<ObjectInstance, DataObject> objects, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(GroupObjectInstance.getObjects(getUpTreeGroups()));

        assert parent != null;
        Where expandWhere = getRecursiveExpandWhere(objects, down, mapKeys, modifier, reallyChanged);

        return new Query<>(mapKeys, MapFact.EMPTY(), expandWhere);
    }

    private Query<ObjectInstance, String> getAllExpandQuery(NoPropertyTableUsage<ObjectInstance> upRows, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(GroupObjectInstance.getObjects(getUpTreeGroups()));

        Where expandWhere = getTreeWhere(mapKeys, modifier, reallyChanged).and(
                            upRows != null ? upRows.join(mapKeys).getWhere() : Where.TRUE());

        return new Query<>(mapKeys, MapFact.EMPTY(), expandWhere);
    }

    // whether the where leaves an object of the group, its key one of the keys, without a class in all its branches or in some
    private boolean isUnbounded(Where where, ImMap<ObjectInstance, KeyExpr> mapKeys, ImSet<KeyExpr> keys) {
        for (ObjectInstance object : objects) {
            KeyExpr key = mapKeys.get(object);
            if (keys.contains(key) && where.getKeyType(key) == null)
                return true;
        }
        return false;
    }

    private void expandFilterTree(SQLSession session, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        if (expandTable == null)
            expandTable = createKeyTable("expgo");
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(GroupObjectInstance.getObjects(getUpTreeGroups()));
        Where pathWhere = getTreeWhere(mapKeys, modifier, reallyChanged).and(getWhere(mapKeys, modifier, reallyChanged).not());
        // every object is a key of the table: one that the filters do not read takes the rows of its group
        for (GroupObjectInstance upGroup : getOrderUpTreeGroups().reverseOrder())
            if (upGroup != this && upGroup.isUnbounded(pathWhere, mapKeys, mapKeys.valuesSet()))
                pathWhere = pathWhere.and(upGroup.getTreeWhere(mapKeys, modifier, reallyChanged));
        expandTable.modifyRows(session, new Query<>(mapKeys, MapFact.EMPTY(), pathWhere), baseClass, Modify.LEFT, env, SessionTable.nonead);
        updated |= UPDATED_EXPANDS;
    }

    public void collapse(DataSession session, ImMap<ObjectInstance, DataObject> value) throws SQLException, SQLHandledException {
        if (expandTable != null) {
            expandTable.modifyRecord(session.sql, value, Modify.DELETE, session.getOwner());
            updated |= UPDATED_EXPANDS;
        }
    }

    private ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> executeGroup(SQLSession session, QueryEnvironment env, final Modifier modifier, BaseClass baseClass, int readSize, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        assert !isInTree();

        assert groupMode != null;
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();

        Where where = getWhere(mapKeys, modifier, reallyChanged);

        // first we need exprs to group
        ImMap<PropertyColumn, Expr> groupExprs = getGroupExprs(mapKeys, modifier, reallyChanged);

        // group by this exprs - max(key)
        ImRevMap<PropertyColumn, KeyExpr> groupKeys = KeyExpr.getMapKeys(groupMode.groupProps);
        ImMap<ObjectInstance, Expr> mapExprKeys = mapKeys.mapValues(keyExpr -> GroupExpr.create(groupExprs, keyExpr, where, GroupType.MAX, groupKeys));

        // group by max(key)
        Where groupWhere = GroupExpr.create(mapExprKeys, Where.TRUE(), mapKeys).getWhere();

        return castExecuteObjects(new Query<ObjectInstance, OrderInstance>(mapKeys, groupWhere).
                executeClasses(session, env, baseClass, new LimitOffset(readSize)));
    }

    public ImMap<PropertyColumn, Expr> getGroupExprs(ImMap<ObjectInstance, KeyExpr> mapKeys, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        return groupMode.groupProps.<Expr, SQLException, SQLHandledException>mapValuesEx(value -> {
            ImMap<ObjectInstance, Expr> mapObjects = MapFact.addExcl(mapKeys, value.columnKeys.mapValues((Function<DataObject, ValueExpr>) DataObject::getExpr));
            Expr expr = value.property.getGroupProperty().getExpr(mapObjects, modifier, reallyChanged);
            return FormulaUnionExpr.create(StringOverrideFormulaImpl.instance, ListFact.toList(expr, ValueExpr.IMPOSSIBLESTRING)); // override to support NULLs
        });
    }

    private ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<Object, ObjectValue>> executeTree(SQLSession session, QueryEnvironment env, final Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        assert isInTree();

        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(GroupObjectInstance.getObjects(getUpTreeGroups()));

        Where filterWhere = getTreeWhere(mapKeys, modifier, reallyChanged);

        MExclMap<Object, Expr> mPropertyExprs = MapFact.mExclMap();

        Where expandWhere;
        if(getUpTreeGroup()!=null)
            expandWhere = getUpTreeGroup().getExpandWhere(mapKeys); // для верхней группы брать только из expandTable'а
        else
            expandWhere = Where.TRUE();

        if (parent != null) {
            ImMap<ObjectInstance, Expr> parentExprs = parent.mapValuesEx((ThrowingFunction<PropertyObjectInstance, Expr, SQLException, SQLHandledException>) value -> value.getExpr(mapKeys, modifier));

            mPropertyExprs.exclAddAll(parentExprs);

            expandWhere = expandWhere.and(getNullParentWhere(parentExprs)).or(getExpandWhere(MapFact.override(mapKeys, parentExprs))); // если есть parent, то те, чей parent равен null или expanded

            mPropertyExprs.exclAdd("expandableParent", getSubElementsExpr(filterWhere, parentExprs, mapKeys.filter(parentExprs.keys()), countTreeSubElements)); // boolean
        }

        if (treeGroup != null) {
            GroupObjectInstance subGroup = treeGroup.getDownTreeGroup(this);
            if (subGroup != null)
                mPropertyExprs.exclAdd("expandableDown", subGroup.getSubElementsExpr(mapKeys, modifier, reallyChanged, countTreeSubElements));
        }

        ImOrderMap<Expr, Boolean> orderExprs = orders.mapMergeOrderKeysEx((ThrowingFunction<OrderInstance, Expr, SQLException, SQLHandledException>) value -> value.getExpr(mapKeys, modifier));

        return castExecuteObjects(new Query<>(mapKeys, mPropertyExprs.immutable(), filterWhere.and(expandWhere)).
                    executeClasses(session, env, baseClass, orderExprs));
    }

    private Expr getSubElementsExpr(Where filterWhere, ImMap<ObjectInstance, ? extends Expr> parentExprs, ImMap<ObjectInstance, KeyExpr> parentKeys, boolean countTreeSubElements) {
        if(countTreeSubElements)
            return GroupExpr.create(parentExprs, ValueExpr.COUNT, filterWhere, GroupType.SUM, parentKeys);

        return GroupExpr.create(parentExprs, ValueExpr.get(filterWhere), GroupType.LOGICAL(), parentKeys);
    }

    private Where getNullParentWhere(ImMap<ObjectInstance, Expr> parentExprs) {
        Where nullWhere = Where.FALSE();
        for (Expr parentExpr : parentExprs.valueIt()) {
            nullWhere = nullWhere.or(parentExpr.getWhere().not());
        }
        return nullWhere;
    }

    private Expr getSubElementsExpr(final ImRevMap<ObjectInstance, KeyExpr> outerMapKeys, final Modifier modifier, final ReallyChanged reallyChanged, boolean countTreeSubElements) throws SQLException, SQLHandledException {
        final ImRevMap<ObjectInstance, KeyExpr> mapKeys = KeyExpr.getMapKeys(GroupObjectInstance.getObjects(getUpTreeGroups()));

        Where filterWhere = getTreeWhere(mapKeys, modifier, reallyChanged);

        Where subGroupWhere = Where.TRUE();

        if (parent != null) {
            ImMap<ObjectInstance, Expr> parentExprs = parent.mapValuesEx((ThrowingFunction<PropertyObjectInstance, Expr, SQLException, SQLHandledException>) value -> value.getExpr(mapKeys, modifier));

            subGroupWhere = subGroupWhere.and(getNullParentWhere(parentExprs));
        }

        return getSubElementsExpr(subGroupWhere.and(filterWhere), mapKeys.remove(objects), outerMapKeys, countTreeSubElements); // boolean
    }

    protected int selectionDir = 0; // 0 - no selection, -1 - start <= end, 1 - start > end
    protected SeekOrderObjects startSelection = null;
    protected SeekOrderObjects endSelection = null; // assert (endSelection == null) == (selectionDir == 0)

    public void change(ImMap<ObjectInstance, ? extends ObjectValue> value, FormInstance eventForm, ExecutionStack stack, ChangeSelection changeSelection) throws SQLException, SQLHandledException {
        ImSet<ObjectInstance> upGroups = GroupObjectInstance.getObjects(getUpTreeGroups());
        assert value.isEmpty() || value.keys().equals(upGroups);
        for (ObjectInstance object : upGroups)
            eventForm.changeValue(object, value.isEmpty() ? NullValue.instance : value.get(object), stack);
        ImSet<ObjectInstance> downGroups = GroupObjectInstance.getObjects(getDownTreeGroups());
        for(ObjectInstance object : downGroups)
            eventForm.changeValue(object, NullValue.instance, stack);

        changeSelection(eventForm, changeSelection, UpdateType.PREV);
    }

    public void changeSelection(FormInstance eventForm, ChangeSelection changeSelection, UpdateType updateType) throws SQLException, SQLHandledException {
        if (!isInTree() && updateType != UpdateType.NULL) {
            if (selectionDir == 0 && (changeSelection == null || startSelection == null))
                changeSelection = ChangeSelection.MOVE; // because we store the prev object in the startSelection

            if (changeSelection != null) {
                SeekOrderObjects changeObject = updateType == UpdateType.PREV ? eventForm.getOrderGroupObjectValue(this) : (updateType == UpdateType.FIRST ? SEEK_HOME : SEEK_END);
                Property<?> isSelectProperty = entity.getIsSelectProperty();
                if (changeSelection == ChangeSelection.MOVE) { // dropping selection
                    startSelection = changeObject;
                    if(selectionDir != 0) {
                        endSelection = null;
                        selectionDir = 0;
                        isSelectProperty.change(eventForm, (Boolean) null);

                        updated |= UPDATED_SELECT;
                    }
                } else { // setting / changing selection
                    if(selectionDir == 0 || !BaseUtils.nullHashEquals(endSelection, changeObject)) {
                        endSelection = changeObject;
                        selectionDir = startSelection.compare(eventForm.session.sql, orders, endSelection); // != 0
                        isSelectProperty.change(eventForm, true);

                        updated |= UPDATED_SELECT;
                    }
                }
            }
        }
    }
    public boolean hasRowSelection() {
        return selectionDir != 0;
    }

    public void selectAll(FormInstance eventForm) throws SQLException, SQLHandledException {
        assert !isInTree();

        if(selectionDir == -1 && startSelection == SEEK_HOME && endSelection == SEEK_END) // everything is already selected, otherwise we'd get a select change event on every repeated select all
            return;

        Property<?> isSelectProperty = entity.getIsSelectProperty();

        startSelection = SEEK_HOME;
        endSelection = SEEK_END;
        selectionDir = -1;

        isSelectProperty.change(eventForm, true);

        updated |= UPDATED_SELECT;
    }

    public void update(MFormChanges changes, FormInstance eventForm, ImMap<ObjectInstance, ? extends ObjectValue> value, ExecutionStack stack) throws SQLException, SQLHandledException {
        changes.objects.exclAdd(this, value.isEmpty() ? NullValue.getMap(getObjects(getUpTreeGroups())) : value);
        change(value, eventForm, stack, null);
    }

    public ImMap<GroupObjectRowProp, PropertyRevImplement<ClassPropertyInterface, ObjectInstance>> props;

    private boolean pendingUpdateKeys;
    private boolean pendingUpdateScroll;
    private boolean pendingUpdateObjects;
    private boolean pendingUpdateFilters;
    private boolean pendingUpdateObject;
    private boolean pendingUpdateFilterProp;
    private boolean pendingUpdateOrderProp;
    private boolean pendingUpdateSelectProp;
    private boolean pendingUpdatePageSize;

    public final Set<PropertyReaderInstance> pendingUpdateProps = new HashSet<>();
    private boolean isPending() {
        return pendingUpdateKeys || pendingUpdateScroll || !pendingUpdateProps.isEmpty();
    }
    // we won't check for groupMode change
    public void checkPending(MFormChanges changes, Runnable change) {
        boolean wasPending = isPending();
        change.run();
        boolean isPending = isPending();
        if(isPending != wasPending)
            changes.updateStateObjects.add(this, isPending);
    }

    private MAddMap<GroupObjectRowProp, ImSet<Property>> usedEnvironmentIncrementProps = MapFact.mAddOverrideMap();
    public ImSet<Property> getUsedEnvironmentIncrementProps(GroupObjectRowProp propType) {
        return usedEnvironmentIncrementProps.get(propType);
    }

    private boolean checkEnvironmentRecursion(Property envProp, MSet<Property> mResultUsedProps, MSet<Property> mUsedProps) {
        ImSet<Property> resultUsedProps = mResultUsedProps.immutable();
        if(Property.depends(resultUsedProps, envProp))
            return true;
        if(mUsedProps != null)
            mUsedProps.addAll(resultUsedProps);
        return false;
    }

    public void updateEnvironmentIncrementProp(IncrementChangeProps environmentIncrement, final Modifier modifier, Result<ChangedData> changedProps, final ReallyChanged reallyChanged, GroupObjectRowProp propType, boolean propsChanged, boolean dataChanged, Predicate<GroupObjectInstance> hidden) throws SQLException, SQLHandledException {
        PropertyRevImplement<ClassPropertyInterface, ObjectInstance> mappedProp = props.get(propType);
        if(mappedProp != null) {
            MSet<Property> mUsedProps = null;
            if(propsChanged)
                mUsedProps = SetFact.mSet();
            else {
                if(propType.equals(GroupObjectRowProp.FILTER) &&
                    !entity.isFilterExplicitlyUsed() &&
                    (hidden.test(this) || isPending())) {
                    updated = updated | UPDATED_FILTERPROP;
                    return;
                }
                if(propType.equals(GroupObjectRowProp.ORDER) &&
                    !entity.isOrderExplicitlyUsed() &&
                    (hidden.test(this) || isPending())) {
                    updated = updated | UPDATED_ORDERPROP;
                    return;
                }
                if(propType.equals(GroupObjectRowProp.SELECT) &&
                    !entity.isSelectExplicitlyUsed() &&
                    (hidden.test(this) || isPending())) {
                    updated = updated | UPDATED_SELECTPROP;
                    return;
                }
            }
            
            final ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();
            PropertyChange<ClassPropertyInterface> change;
            ImRevMap<ClassPropertyInterface, KeyExpr> mappedKeys = mappedProp.mapping.join(mapKeys);

            MSet<Property> fmUsedProps = mUsedProps;
            Where filterWhere = null;
            if(propType.equals(GroupObjectRowProp.FILTER)) { // || propType.equals(GroupObjectProp.SELECT)
                filterWhere = getWhere(mapKeys, modifier, reallyChanged, new FilterProcessor(this) {
                    @Override
                    public Where process(FilterInstance filt, ImMap<ObjectInstance, ? extends Expr> mapKeys, Modifier modifier, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
                        final MSet<Property> mFilterUsedProps = SetFact.mSet();
                        Where result = filt.getWhere(mapKeys, modifier, reallyChanged, mFilterUsedProps);
                        if (checkEnvironmentRecursion(mappedProp.property, mFilterUsedProps, fmUsedProps))
                            return Where.TRUE();
                        return result;
                    }
                });
            }
            ImOrderMap<OrderInstance, Boolean> orders = null;
            ImMap<OrderInstance, Expr> orderExprs = null;
            if(propType.equals(GroupObjectRowProp.ORDER) || propType.equals(GroupObjectRowProp.SELECT)) {
                int ordersSize = this.orders.size();
                MOrderExclMap<OrderInstance, Boolean> mOrders = MapFact.mOrderExclMapMax(ordersSize);
                MExclMap<OrderInstance, Expr> mOrderExprs = MapFact.mExclMapMax(ordersSize);
                for (int i = 0; i < ordersSize; i++) {
                    OrderInstance order = this.orders.getKey(i);
                    final MSet<Property> mOrderUsedProps = SetFact.mSet();
                    Expr orderExpr = order.getExpr(mapKeys, modifier, reallyChanged, mOrderUsedProps);
                    if (checkEnvironmentRecursion(mappedProp.property, mOrderUsedProps, fmUsedProps))
                        continue;
                    mOrders.exclAdd(order, this.orders.getValue(i));
                    mOrderExprs.exclAdd(order, orderExpr);
                }
                orders = mOrders.immutableOrder();
                orderExprs = mOrderExprs.immutable();
            }

            switch (propType) {
                case FILTER:
                    change = new PropertyChange<>(mappedKeys, ValueExpr.TRUE, filterWhere);
                    break;
                case ORDER:
                    if (orderExprs.isEmpty())
                        change = mappedProp.property.getNoChange();
                    else {
                        Expr orderExpr;
                        if (orderExprs.size() == 1 && orders.singleValue().equals(false)) // optimization
                            orderExpr = orderExprs.singleValue();
                        else
                            orderExpr = FormulaUnionExpr.create(OrderClass.get(orders.keyOrderSet().mapListValues(OrderInstance::getType), orders.valuesList()), orders.keyOrderSet().mapList(orderExprs));
                        change = new PropertyChange<>(mappedKeys, orderExpr);
                    }
                    break;
                case SELECT:
                    Where selectWhere;
                    if(selectionDir == 0) {
                        change = mappedProp.property.getNoChange();
//                        selectWhere = CompareWhere.compareInclValues(BaseUtils.<ImRevMap<OrderInstance, KeyExpr>>immutableCast(mapKeys), startSelection.values);
                    } else {
                        boolean startLess = selectionDir < 0;
                        Where startWhere = startSelection.getWhere(orders, orderExprs, !startLess);
                        Where endWhere = endSelection.getWhere(orders, orderExprs, startLess);
                        selectWhere = startLess ? startWhere.and(endWhere.not()) : endWhere.and(startWhere.not());
                        change = new PropertyChange<>(mappedKeys, ValueExpr.TRUE, selectWhere); // filterWhere.and
                    }
                    break;
                default:
                    throw new UnsupportedOperationException();
            }
//            } finally {
//                AutoHintsAspect.popCatchDisabledHint(prevPredicate);
//            }
            environmentIncrement.add(mappedProp.property, change, dataChanged);
            if(mUsedProps != null)
                usedEnvironmentIncrementProps.add(propType, mUsedProps.immutable());

            if(changedProps != null)
                changedProps.set(changedProps.result.merge(new ChangedData(SetFact.singleton(mappedProp.property), false)));
        }
    }

    public interface ChangeEvents {
        void onFilterChanged() throws SQLException, SQLHandledException;
        void onOrderChanged() throws SQLException, SQLHandledException;
        void onSelectChanged() throws SQLException, SQLHandledException;
    }

    @StackMessage("{message.form.update.group.keys}")
    @ThisMessage
    public ImMap<ObjectInstance, DataObject> updateKeys(SQLSession sql, QueryEnvironment env, final FormInstance.FormModifier modifier, IncrementChangeProps environmentIncrement, ExecutionEnvironment execEnv, BaseClass baseClass, boolean hidden, boolean refresh, MFormChanges result, MSet<PropertyDrawInstance> mChangedDrawProps, Result<ChangedData> changedProps, ReallyChanged reallyChanged, ChangeEvents changeEvents) throws SQLException, SQLHandledException {
        if (keyTable == null) // в общем то только для hidden'а но может и потом понадобиться
            keyTable = createKeyTable("upktable-" + System.identityHashCode(execEnv));

        boolean updateObjects = false; // updated upper objects in filters / orders

        // FILTERS

        // the filters the FILTER property is calculated with, before the handlers of ON FILTER and ON ORDER
        ImSet<FilterInstance> eventFilters = getFilters();
        boolean updateFilters = (updated & UPDATED_FILTER) != 0;
        ImSet<GroupObjectInstance> sThis = SetFact.singleton(this);

        for (FilterInstance filt : getFilters())
            if (filt.objectUpdated(sThis)) {
                updateFilters = true;
                updateObjects = true;
                break;
            }

        if (!updateFilters) // изменились данные по фильтрам
            for (FilterInstance filt : getFilters())
                if (filt.dataUpdated(changedProps.result, reallyChanged, modifier, hidden, sThis)) {
                    updateFilters = true;
                    break;
                }

        if(updateFilters) {
            updateFilterProperty(true, modifier, environmentIncrement, changedProps, reallyChanged);

            changeEvents.onFilterChanged();
        }

        // ORDERS

        boolean updateOrders = (updated & UPDATED_ORDER) != 0;
        orders = getSetOrders();

        for (OrderInstance order : orders.keyIt())
            if (order.objectUpdated(sThis)) {
                updateOrders = true;
                updateObjects = true;
                break;
            }

        if (!updateOrders)
            for (OrderInstance order : orders.keyIt())
                if (order.dataUpdated(changedProps.result, reallyChanged, modifier, hidden, sThis)) {
                    updateOrders = true;
                    break;
                }

        boolean updateSelect = (updated & UPDATED_SELECT) != 0;

        if(updateOrders) {
            updateOrderProperty(true, modifier, environmentIncrement, changedProps, reallyChanged);

            changeEvents.onOrderChanged();

            // a handler of ON ORDER may set the orders: the rows are read with the ones it leaves
            if(!BaseUtils.hashEquals(getSetOrders(), orders)) {
                orders = getSetOrders();
                updateOrderProperty(true, modifier, environmentIncrement, changedProps, reallyChanged);
            }

            if(selectionDir != 0) { // we need to update selection when order is changed
                startSelection = readOrderValues(startSelection, sql, env, modifier, baseClass, reallyChanged);
                endSelection = readOrderValues(endSelection, sql, env, modifier, baseClass, reallyChanged);

                selectionDir = startSelection.compare(sql, orders, endSelection);

                updateSelect = true;
            }
        }

        // a handler of ON FILTER or ON ORDER may set the filters: the FILTER property is calculated with the ones it
        // leaves
        if(!BaseUtils.hashEquals(getFilters(), eventFilters)) {
            updateFilters = true;
            updateFilterProperty(true, modifier, environmentIncrement, changedProps, reallyChanged);
        }

        if(updateSelect)
            updateSelectProperty(true, modifier, environmentIncrement, changedProps, reallyChanged);

        // with a selection the select property is the selected range intersected with the filter, so the filter matters and the current object does not;
        // without one it is the current object itself, which the property returns then
        if(updateSelect || (selectionDir != 0 ? updateFilters : (updated & UPDATED_OBJECT) != 0))
            changeEvents.onSelectChanged();

        updateFilters = refresh || updateFilters;
        boolean updateKeys = updateFilters || updateOrders || (setGroupMode == null && userSeeks != null);

        boolean updatePageSize = (updated & UPDATED_PAGESIZE) != 0;

        // EXTRA CHECKS

        if(isInTree()) {
            if (!updateKeys && (getUpTreeGroup() != null && ((getUpTreeGroup().updated & UPDATED_EXPANDS) != 0))) {
                updateKeys = true;
            }
            if (parent != null) {
                if (!updateKeys && (updated & UPDATED_EXPANDS) != 0)
                    updateKeys = true;
                if (!updateKeys) {
                    for (PropertyObjectInstance parentProp : parent.valueIt()) {
                        if (parentProp.objectUpdated(sThis)) {
                            updateKeys = true;
                            break;
                        }
                    }
                    for (PropertyObjectInstance parentProp : parent.valueIt()) {
                        if (parentProp.dataUpdated(changedProps.result, reallyChanged, modifier, hidden, sThis)) {
                            updateKeys = true;
                            break;
                        }
                    }
                }
            }
        } else {
            if (setGroupMode != null) {
                if (updatePageSize) // if pagesize is changed there can be switch from group mode to regular and vice versa
                    updateKeys = true;

                if (!updateKeys && groupMode != null) {
                    if (!groupMode.groupProps.containsAll(setGroupMode.groupProps)) // groups added - update anyway
                        updateKeys = true;
                    int groupPageSize = getGroupPageSize();
                    if(keys.size() == groupPageSize && !BaseUtils.hashEquals(groupMode.groupProps, setGroupMode.groupProps)) // maximum number of groups and groups changed (removed) - update anyway
                        updateKeys = true;
                    if(!updateKeys) {
                        ImMap<PropertyDrawInstance, ImMap<ImMap<ObjectInstance, DataObject>, PropertyGroupType>> changedAggrProps = setGroupMode.aggrProps.removeEquals(groupMode.aggrProps);
                        if (!changedAggrProps.isEmpty()) {
                            if (BaseUtils.hashEquals(groupMode.groupProps, setGroupMode.groupProps)) { // groups are the same, so just set changed props for update
                                mChangedDrawProps.addAll(changedAggrProps.keys());
                                this.groupMode = new GroupMode(groupMode.groupProps, groupMode.aggrProps.override(changedAggrProps));
                            } else {
                                if (!changedAggrProps.isEmpty()) // if groups are changed and we need more props it makes sense to update everything
                                    updateKeys = true;
                            }
                        }
                    }
                }
            } else {
                if (groupMode != null)
                    updateKeys = true;
            }
        }

        boolean updateObject = (updated & UPDATED_OBJECT) != 0;
        boolean updateFilterProp = updateFilters || (updated & UPDATED_FILTERPROP) != 0;
        boolean updateOrderProp = updateOrders || (updated & UPDATED_ORDERPROP) != 0;
        boolean updateSelectProp = updateSelect || (updated & UPDATED_SELECTPROP) != 0;

        if(toRefresh())
            result.updateStateObjects.add(this, isPending());
        if(!hidden && toUpdate()) {
            updateKeys |= pendingUpdateKeys; updateObjects |= pendingUpdateObjects; updateObject |= pendingUpdateObject; updateFilterProp |= pendingUpdateFilterProp; updateOrderProp |= pendingUpdateOrderProp; updateSelectProp |= pendingUpdateSelectProp; updatePageSize |= pendingUpdatePageSize; updateFilters |= pendingUpdateFilters;
            checkPending(result, () -> { pendingUpdateKeys = false; pendingUpdateScroll = false; } );
            pendingUpdateObjects = false; pendingUpdateObject = false; pendingUpdateFilterProp = false; pendingUpdateOrderProp = false; pendingUpdatePageSize = false; pendingUpdateFilters = false;
        } else {
            boolean finalUpdateKeys = updateKeys; boolean changedScroll = !isInTree() && (updateObject || updatePageSize);
            checkPending(result, () -> { pendingUpdateKeys |= finalUpdateKeys; if(changedScroll) pendingUpdateScroll = updateScroll() != null; });
            pendingUpdateObjects |= updateObjects; pendingUpdateObject |= updateObject; pendingUpdateFilterProp |= updateFilterProp; pendingUpdateOrderProp |= updateOrderProp; pendingUpdateSelectProp |= updateSelectProp; pendingUpdatePageSize |= updatePageSize; pendingUpdateFilters |= updateFilters;
            return null;
        }

        if(updateFilterProp)
            updateFilterProperty(false, modifier, environmentIncrement, changedProps, reallyChanged);
        if(updateOrderProp)
            updateOrderProperty(false, modifier, environmentIncrement, changedProps, reallyChanged);
        if(updateSelectProp)
            updateSelectProperty(false, modifier, environmentIncrement, changedProps, reallyChanged);

        ImMap<ObjectInstance, DataObject> currentObject = getGroupObjectValue();
        SeekObjects seeks = null;
        int direction = DIRECTION_CENTER;

        if(isInTree()) {
            if (userSeeks != null) // if there is user seek, force refresh (because delete for example uses user seeks to update view), this hack will be gone when seeks will be supported in tree
                userSeeks = null;
        } else {
            if(setGroupMode == null) {
                if (userSeeks != null) { // пользовательский поиск
                    seeks = userSeeks;
                    userSeeks = null;
                    currentObject = MapFact.EMPTY();
                } else if (updateKeys) {
                    UpdateType updateType = getUpdateType();
                    if (!updateObjects && !(updateType == UpdateType.NULL && isNull()))
                        updateType = UpdateType.PREV;
                    seeks = getSeekObjects(updateType);
                } else if (updateObject || updatePageSize) {
                    Pair<SeekObjects, Integer> scroll = updateScroll();
                    if(scroll != null) {
                        updateKeys = true;
                        seeks = scroll.first;
                        if(scroll.second != null)
                            direction = scroll.second;
                    }
                }
            }
        }

        if (updateKeys) {
            if (parent != null && dynamicFiltersSet) {
                dynamicFiltersSet = false;
                if (hasDynamicFilters())
                    expandFilterTree(sql, env, modifier, baseClass, reallyChanged);
            }
            return readKeys(result, updateFilters, updatePageSize, currentObject, seeks, direction, sql, env, modifier, execEnv, baseClass, reallyChanged);
        }

        return null; // ничего не изменилось
    }

    public Pair<SeekObjects, Integer> updateScroll() {
        Pair<SeekObjects, Integer> scroll = null;
        ImMap<ObjectInstance, DataObject> currentObject;
        if (viewType.isList() && !(currentObject = getGroupObjectValue()).isEmpty()) { // scrolling in grid
            int keyNum = keys.indexOf(currentObject);
            int pageSize = getPageSize();
            if (keyNum < 0 && setGroupMode == null) // the current object is no row read - a JS controller's changeObject names a row the client has not read by its handle -: the rows around it are read (in a group mode the keys are the groups)
                scroll = new Pair<>(SEEK_PREV(), null);
            else if (upKeys && keyNum < pageSize) { // если меньше PageSize осталось и сверху есть ключи
                int lowestInd = pageSize * 2 - 1;
                if (lowestInd >= keys.size()) // по сути END
                    scroll = new Pair<>(SEEK_END, null);
                else
                    scroll = new Pair<>(new SeekOrderObjects(keys.getValue(lowestInd)), DIRECTION_UP);
            } else // наоборот вниз
                if (downKeys && keyNum >= keys.size() - pageSize) { // assert что pageSize не null
                    int highestInd = keys.size() - pageSize * 2;
                    if (highestInd < 0) // по сути HOME
                        scroll = new Pair<>(SEEK_HOME, null);
                    else
                        scroll = new Pair<>(new SeekOrderObjects(keys.getValue(highestInd)), DIRECTION_DOWN);
                }
        }
        return scroll;
    }

    public ImMap<ObjectInstance, DataObject> readKeys(MFormChanges result, boolean updateFilters, boolean updatePageSize, ImMap<ObjectInstance, DataObject> currentObject, SeekObjects seeks, int direction, SQLSession sql, QueryEnvironment env, Modifier modifier, ExecutionEnvironment execEnv, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        updated = (updated | UPDATED_KEYS);

        if (!viewType.isList()) { // панель
            ImMap<ObjectInstance, DataObject> readKeys = seeks.readKeys(sql, env, modifier, baseClass, reallyChanged);
            updateViewProperty(execEnv, readKeys);
            return readKeys;
        } else {
            int activeRow = -1; // какой ряд выбранным будем считать
            if (isInTree()) { // если дерево, то без поиска, но возможно с parent'ами
                ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<Object, ObjectValue>> treeElements = executeTree(sql, env, modifier, baseClass, reallyChanged);

                ImList<ImMap<ObjectInstance, DataObject>> expandParents = treeElements.mapListValues(
                        value -> immutableCast(
                                value.filterFn(
                                        (key, value1) -> key instanceof ObjectInstance && value1 instanceof DataObject)));
                keys = treeElements.mapOrderValues(MapFact::EMPTY);

                ImOrderMap<ImMap<ObjectInstance, DataObject>, Long> groupExpandables =
                        treeElements
                                .mapOrderValues(
                                        (Function<ImMap<Object, ObjectValue>, Long>) value -> {
                                            ObjectValue expandableParent = value.get("expandableParent");
                                            ObjectValue expandableDown = value.get("expandableDown");
                                            if(countTreeSubElements)
                                                return (expandableParent instanceof DataObject ? (Long)((DataObject) expandableParent).object : 0) +
                                                        (expandableDown instanceof DataObject ? (Long)((DataObject) expandableDown).object : 0);

                                            if(expandableParent instanceof DataObject || expandableDown instanceof DataObject)
                                                return 1L;
                                            return 0L;
                                        });

                result.expandables.exclAdd(this, groupExpandables.getMap());
                result.parentObjects.exclAdd(this, expandParents);
                activeRow = keys.size() == 0 ? -1 : 0;
            } else {
                keys = MapFact.EMPTYORDER();

                if(setGroupMode != null) {
                    boolean useGroupMode = groupMode != null;
                    if(updateFilters || updatePageSize)
                        useGroupMode = false;

                    if(!useGroupMode) { // we are not sure
                        int pageSize = getPageSize();
                        keys = SEEK_HOME.executeOrders(sql, env, modifier, baseClass, pageSize, true, reallyChanged);
                        if(keys.size() == pageSize)
                            useGroupMode = true;
                    }

                    if(useGroupMode) {
                        this.groupMode = setGroupMode;
                        keys = executeGroup(sql, env, modifier, baseClass, getGroupPageSize(), reallyChanged);
                    } else
                        this.groupMode = null;
                } else {
                    this.groupMode = null;

                    int pageSize = getPageSize();
                    // so far we'll consider that all lists are dynamic, i.e. show rows around current object
//                    if(isDynamicList()) {
                        SeekOrderObjects orderSeeks;
                        if (seeks == SEEK_NULL)
                            orderSeeks = SEEK_HOME;
                        else
                            orderSeeks = (SeekOrderObjects) seeks;

                        orderSeeks = readOrderValues(orderSeeks, sql, env, modifier, baseClass, reallyChanged);

                        if (direction == DIRECTION_CENTER) { // оптимизируем если HOME\END, то читаем одним запросом
                            if (orderSeeks.values.isEmpty()) {
                                if (orderSeeks.end) { // END
                                    direction = DIRECTION_UP;
                                    downKeys = false;
                                } else { // HOME
                                    direction = DIRECTION_DOWN;
                                    upKeys = false;
                                }
                            }
                        } else {
                            downKeys = true;
                            upKeys = true;
                            assert !orderSeeks.values.isEmpty();
                        }

                        int readSize = pageSize * 3 / (direction == DIRECTION_CENTER ? 2 : 1);

                        if (direction == DIRECTION_UP || direction == DIRECTION_CENTER) { // сначала Up
                            keys = keys.addOrderExcl(orderSeeks.executeOrders(sql, env, modifier, baseClass, readSize, false, reallyChanged).reverseOrder());
                            upKeys = (keys.size() == readSize);
                            activeRow = keys.size() - 1;
                        }
                        if (direction == DIRECTION_DOWN || direction == DIRECTION_CENTER) { // затем Down
                            ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> executeList = orderSeeks.executeOrders(sql, env, modifier, baseClass, readSize, true, reallyChanged);
                            if (executeList.size() > 0 && !(orderSeeks.end && activeRow > 0))
                                activeRow = keys.size(); // не выбираем если идет seekDown и уже выбран ряд - это то что надо
                            keys = keys.addOrderExcl(executeList);
                            downKeys = (executeList.size() == readSize);
                        }
//                    } else {
//                        keys = SEEK_HOME.executeOrders(sql, env, modifier, baseClass, pageSize, true, reallyChanged);
//                    }
                }
            }

            // параллельно будем обновлять ключи чтобы JoinSelect'ить
            keyTable.writeKeys(sql, keys.keys(), env.getOpOwner());
            result.gridObjects.exclAdd(this, keys.keyOrderSet());

            updateViewProperty(execEnv, keyTable);

            if(seeks == SEEK_NULL)
                return MapFact.EMPTY();

            if (!keys.containsKey(currentObject)) { // если нету currentObject'а, его нужно изменить
                if(getUpTreeGroup()==null) // если верхняя группа
                    return activeRow>=0?keys.getKey(activeRow):MapFact.EMPTY();
                else // иначе assertion что activeRow < 0, выбираем верхнюю
                    return keys.size()>0 && !currentObject.isEmpty()?keys.getKey(0):null;
            } else // так как сейчас клиент требует прислать ему groupObject даже если он не изменился, если приходят ключи
                return currentObject;
        }
    }

    public ListViewType listViewType;
    public void changeListViewType(ExecutionEnvironment execEnv, ConcreteCustomClass listViewType, ListViewType value) throws SQLException, SQLHandledException {
        setViewFilters(Collections.emptySet());

        if(this.listViewType != null && this.listViewType.isValue() != value.isValue())
            updated |= UPDATED_VIEWTYPEVALUE;
        this.listViewType = value;

        Property<?> listViewTypeProp = entity.getListViewType();
        if(listViewTypeProp != null)
            execEnv.change(listViewTypeProp, new PropertyChange<>(listViewType.getDataObject(value.getObjectName())));
    }

    private void updateViewProperty(ExecutionEnvironment execEnv, ImMap<ObjectInstance, DataObject> keys) throws SQLException, SQLHandledException {
        PropertyRevImplement<ClassPropertyInterface, ObjectInstance> viewProperty = props.get(GroupObjectRowProp.VIEW);
        if(viewProperty != null) {
            updateViewProperty(execEnv, viewProperty, keys.isEmpty() ? new PropertyChange<>(viewProperty.property.getMapKeys(), ValueExpr.TRUE, Where.FALSE()) :
                    new PropertyChange<>(ValueExpr.TRUE, viewProperty.mapping.join(keys)));
        }
    }
    
    private void updateViewProperty(ExecutionEnvironment execEnv, NoPropertyTableUsage<ObjectInstance> keyTable1) throws SQLException, SQLHandledException {
        PropertyRevImplement<ClassPropertyInterface, ObjectInstance> viewProperty = props.get(GroupObjectRowProp.VIEW);
        if(viewProperty != null) {
            ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();
            updateViewProperty(execEnv, viewProperty, new PropertyChange<>(viewProperty.mapping.join(mapKeys), ValueExpr.TRUE, keyTable1.join(mapKeys).getWhere()));
        }
    }

    private void updateViewProperty(ExecutionEnvironment execEnv, PropertyRevImplement<ClassPropertyInterface, ObjectInstance> viewProperty, PropertyChange<ClassPropertyInterface> change) throws SQLException, SQLHandledException {
        execEnv.getSession().dropChanges((SessionDataProperty)viewProperty.property);
        execEnv.change(viewProperty.property, change);
    }

    public void updateOrderProperty(boolean isOrderExplicitlyUsed, FormInstance.FormModifier modifier, IncrementChangeProps environmentIncrement, Result<ChangedData> changedProps, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        if (entity.isOrderExplicitlyUsed() == isOrderExplicitlyUsed)
            modifier.updateEnvironmentIncrementProp(new Pair<>(this, GroupObjectRowProp.ORDER), environmentIncrement, changedProps, reallyChanged, true, true);
    }

    public void updateFilterProperty(boolean isFilterExplicitlyUsed, FormInstance.FormModifier modifier, IncrementChangeProps environmentIncrement, Result<ChangedData> changedProps, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        if (entity.isFilterExplicitlyUsed() == isFilterExplicitlyUsed)
            modifier.updateEnvironmentIncrementProp(new Pair<>(this, GroupObjectRowProp.FILTER), environmentIncrement, changedProps, reallyChanged, true, true);
    }

    public void updateSelectProperty(boolean isSelectExplicitlyUsed, FormInstance.FormModifier modifier, IncrementChangeProps environmentIncrement, Result<ChangedData> changedProps, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        if (entity.isSelectExplicitlyUsed() == isSelectExplicitlyUsed)
            modifier.updateEnvironmentIncrementProp(new Pair<>(this, GroupObjectRowProp.SELECT), environmentIncrement, changedProps, reallyChanged, true, true);
    }

    @NotNull
    public SeekOrderObjects getOrderGroupObjectValue(SQLSession sql, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        ImMap<ObjectInstance, DataObject> groupObjectValue = getGroupObjectValue();

        ImMap<OrderInstance, ObjectValue> orderKey = keys.get(groupObjectValue);
        if(orderKey == null)
            return readOrderValues(SEEK_PREV(), sql, env, modifier, baseClass, reallyChanged);

        return new SeekOrderObjects(orderKey, false);
    }

    private SeekOrderObjects readOrderValues(SeekOrderObjects orderSeeks, SQLSession sql, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
        if (!orders.starts(BaseUtils.immutableCast(orderSeeks.values.keys()))) // if there are not enough keys at the front, we read on
            return orderSeeks.readValues(sql, env, modifier, baseClass, reallyChanged);

        return orderSeeks;
    }

    public ImOrderSet<ImMap<ObjectInstance, DataObject>> createObjects(DataSession session, FormInstance form, int quantity, ExecutionStack stack) throws SQLException, SQLHandledException {
        if (objects.size() > 1) {
            return SetFact.EMPTYORDER();
        }
        MOrderExclSet<ImMap<ObjectInstance, DataObject>> mResultSet = SetFact.mOrderExclSet(quantity);
        for (int i = 0; i < quantity; i++) {
            ImFilterValueMap<ObjectInstance, DataObject> mvObjectKeys = objects.mapFilterValues();
            for (int j=0,size=objects.size();j<size;j++) {
                ObjectInstance objectInstance = objects.get(j);
                if (objectInstance.getBaseClass() instanceof ConcreteCustomClass) {
                    mvObjectKeys.mapValue(j, createObject(form, objectInstance, session, stack));
                }
            }
            mResultSet.exclAdd(mvObjectKeys.immutableValue());
        }
        return mResultSet.immutableOrder();
    }

    private DataObject createObject(FormInstance form, ObjectInstance objectInstance, DataSession session, ExecutionStack stack) throws SQLException, SQLHandledException {
        PropertyDrawInstance newActionProperty = getNewPropertyDrawInstance(form, objectInstance.getSID());
        if(newActionProperty != null) {
            ((ActionObjectInstance) newActionProperty.getActionOrProperty()).execute(form, stack, null, null, form);
        } else {
            LA addObjectAction = form.BL.LM.getAddObjectAction(form.entity, objectInstance.entity, (ConcreteCustomClass) objectInstance.getBaseClass());
            addObjectAction.execute(form, stack, new FormEnvironment<>(null, null, form));
        }

        return (DataObject) form.BL.LM.getAddedObjectProperty().readClasses(form);
    }

    public PropertyDrawInstance getNewPropertyDrawInstance(FormInstance form, String objectSID) {
        String propertySID = "new";
        String integrationSID = propertySID + "[" + objectSID + "]";

        //search 'new' with object
        for (PropertyDrawInstance property : form.properties) {
            if (integrationSID.equals(property.getIntegrationSID())) {
                return property;
            }
        }

        //search 'new' without object
        PropertyDrawInstance result = null;
        for (PropertyDrawInstance property : form.properties) {
            if (propertySID.equals(property.getIntegrationSID())) {
                if (result != null) {
                    return null; //form has more than one 'new' property
                }
                result = property;
            }
        }

        return result;
    }

    private GroupObjectInstance() {
        propertyBackground = null;
        propertyForeground = null;
        propertyCustomOptions = null;

        entity = null;

        orderObjects = null;

        parent = null;
    }
    public static final GroupObjectInstance NULL = new GroupObjectInstance(); // hack for ImMap key
    
    public interface SeekObjects {
        ImMap<ObjectInstance, DataObject> readKeys(SQLSession session, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException;
    }
    
    public class SeekNullObjects implements SeekObjects {

        private SeekNullObjects() {
        }

        @Override
        public ImMap<ObjectInstance, DataObject> readKeys(SQLSession session, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) {
            return MapFact.EMPTY();
        }
    }
    private final SeekNullObjects SEEK_NULL = new SeekNullObjects();

    public class SeekOrderObjects implements SeekObjects {
        public ImMap<OrderInstance, ObjectValue> values;
        public boolean end;

        public SeekOrderObjects(ImMap<OrderInstance, ObjectValue> values) {
            this(values, false);
        }
        public SeekOrderObjects(boolean end, ImMap<ObjectInstance, DataObject> values) {
            this(BaseUtils.immutableCast(values));
            assert !end;
        }
        public SeekOrderObjects(ImMap<OrderInstance, ObjectValue> values, boolean end) {
            this.values = values;
            this.end = end;
        }
        public SeekOrderObjects(boolean end) {
            this(MapFact.EMPTY(), end);
        }

        public SeekOrderObjects add(OrderInstance order, ObjectValue value) {
//            assert !end;
            return new SeekOrderObjects(values.override(order, value), end);
        }

        public SeekOrderObjects remove(ObjectInstance object) {
//            assert !end;
            return new SeekOrderObjects(values.remove(object), end);
        }

        public int compare(SQLSession session, ImOrderMap<OrderInstance, Boolean> orders, SeekOrderObjects object) throws SQLException, SQLHandledException {
            if(BaseUtils.hashEquals(values, object.values) && end == object.end) // optimization
                return -1;

            return Expr.readValue(session, ValueExpr.TRUE.and(getWhere(orders, object)), OperationOwner.unknown) != null ? -1 : 1;
        }

        // оптимизация, так как при Limit 1 некоторые СУБД начинают чудить
        private ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> executeSingleOrders(SQLSession session, QueryEnvironment env, final Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged, Result<ImMap<OrderInstance, ObjectValue>> fullOrderValues) throws SQLException, SQLHandledException {
            assert !isInTree();

            ImMap<ObjectInstance, ObjectValue> objectValues;
            ImMap<ObjectInstance, DataObject> dataObjects;
            if(!((objectValues = values.filter(objects)).size() == objects.size() &&
                    (dataObjects = DataObject.onlyDataObjects(objectValues)) != null)) {
                assert orders.keys().containsAll(values.keys());

                fullOrderValues.set(values);
                return MapFact.EMPTYORDER();
            }

            final ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();

            ImMap<OrderInstance, Expr> orderExprs = OrderInstance.getExprs(mapKeys, orders, modifier);

            String filterKey = "filter";
            ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<Object, ObjectValue>> orderFilterValues = 
                    castExecuteObjects(new Query<>(mapKeys, MapFact.addExcl(orderExprs, filterKey, ValueExpr.get(GroupObjectInstance.this.getWhere(mapKeys, modifier, reallyChanged))), CompareWhere.compareInclValues(orderExprs, dataObjects)).
                        executeClasses(session, env, baseClass));

            ObjectValue filterValue = orderFilterValues.singleValue().get(filterKey);
            ImMap<OrderInstance, ObjectValue> orderValues = BaseUtils.immutableCast(orderFilterValues.singleValue().removeIncl(filterKey));
            if(filterValue.isNull()) {
                fullOrderValues.set(orderValues);
                return MapFact.EMPTYORDER();
            } else {
                return MapFact.singletonOrder(orderFilterValues.singleKey(), orderValues);
            }
        }

        // возвращает OrderInstance из orderSeeks со значениями, а также если есть parent, то parent'ы
        public ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> executeOrders(SQLSession session, QueryEnvironment env, final Modifier modifier, BaseClass baseClass, int readSize, boolean down, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
            assert !isInTree();

            final ImRevMap<ObjectInstance, KeyExpr> mapKeys = getMapKeys();

            // assertion что group.orders начинается с orderSeeks
            ImOrderMap<OrderInstance, Boolean> orders;
            if (readSize == 1)
                orders = GroupObjectInstance.this.orders.moveStart(values.keys());
            else
                orders = GroupObjectInstance.this.orders;

            assert orders.starts(values.keys());

            ImMap<OrderInstance, Expr> orderExprs = OrderInstance.getExprs(mapKeys, orders, modifier);

            Where orderWhere = getWhere(orders, orderExprs, false);
            if(!down)
                orderWhere = orderWhere.not();

            if (readSize == 1) { // в частном случае если есть "висячие" ключи не в фильтре и нужна одна запись ставим равно вместо >
                for(DataObjectInstance freeObject : getFreeDataObjects()) {
                    ObjectValue freeValue = values.get(freeObject);
                    if(!(freeValue instanceof DataObject))
                        freeValue = freeObject.getBaseClass().getDefaultObjectValue();
                    orderWhere = orderWhere.and(end==!down?mapKeys.get(freeObject).compare((DataObject)freeValue, Compare.EQUALS):Where.FALSE()); // seekDown==!down, чтобы и вверх и вниз не попали одни и те же ключи
                }
            }

            return castExecuteObjects(new Query<>(mapKeys, orderExprs, GroupObjectInstance.this.getWhere(mapKeys, modifier, reallyChanged).and(orderWhere)).
                        executeClasses(session, down ? orders : Query.reverseOrder(orders), new LimitOffset(readSize), baseClass, env));
        }

        public Where getWhere(ImOrderMap<OrderInstance, Boolean> orders, SeekOrderObjects objects) {
            if(objects.values.isEmpty()) // HOME | END
                return objects.end ? Where.TRUE() : Where.FALSE();

            return getWhere(orders, objects.values.mapValues(ObjectValue::getExpr), false);
        }
        // this <= orderExprs
        public Where getWhere(ImOrderMap<OrderInstance, Boolean> orders, ImMap<OrderInstance, Expr> orderExprs, boolean notEquals) {
            if(values.isEmpty()) // HOME | END
                return end ? Where.FALSE() : Where.TRUE();;

            Where orderWhere = end || notEquals ? Where.FALSE() : Where.TRUE();
            ImOrderMap<OrderInstance, Boolean> reverseOrder = orders.reverseOrder();
            for (int i=0,size=reverseOrder.size();i<size;i++) {
                OrderInstance orderInstance = reverseOrder.getKey(i);
                ObjectValue toSeek = values.get(orderInstance);
                if (toSeek != null)
                    orderWhere = toSeek.order(orderExprs.get(orderInstance), reverseOrder.getValue(i), orderWhere);
            }
            return orderWhere;
        }

        // считывает одну запись
        private Pair<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> readObjects(SQLSession session, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
            Result<ImMap<OrderInstance, ObjectValue>> fullOrderValues = new Result<>();
            ImOrderMap<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> result = executeSingleOrders(session, env, modifier, baseClass, reallyChanged, fullOrderValues);
            if(result.isEmpty())
                result = new SeekOrderObjects(fullOrderValues.result, end).executeOrders(session, env, modifier, baseClass, 1, !end, reallyChanged);
            if (result.isEmpty())
                result = new SeekOrderObjects(fullOrderValues.result, !end).executeOrders(session, env, modifier, baseClass, 1, end, reallyChanged);
            if (!result.isEmpty())
                return new Pair<>(result.singleKey(), result.singleValue());
            else
                return null;
        }

        public ImMap<ObjectInstance, DataObject> readKeys(SQLSession session, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
            Pair<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> objects = readObjects(session, env, modifier, baseClass, reallyChanged);
            if (objects != null)
                return objects.first;
            else
                return MapFact.EMPTY();
        }

        public SeekOrderObjects readValues(SQLSession session, QueryEnvironment env, Modifier modifier, BaseClass baseClass, ReallyChanged reallyChanged) throws SQLException, SQLHandledException {
            Pair<ImMap<ObjectInstance, DataObject>, ImMap<OrderInstance, ObjectValue>> objects = readObjects(session, env, modifier, baseClass, reallyChanged);
            if (objects != null)
                return new SeekOrderObjects(objects.second);
            else
                return SEEK_HOME;
        }
    }

    public NoPropertyTableUsage<ObjectInstance> createKeyTable(String debugInfo) {
        return new NoPropertyTableUsage<>(debugInfo, GroupObjectInstance.getOrderObjects(getOrderUpTreeGroups()), typeGetter);                
    }

    private final static Type.Getter<ObjectInstance> typeGetter = ObjectInstance::getType;

    public class RowBackgroundReaderInstance implements PropertyReaderInstance {
        public PropertyObjectInstance getReaderProperty() {
            return propertyBackground;
        }

        public byte getTypeID() {
            return PropertyReadType.ROW_BACKGROUND;
        }

        public int getID() {
            return GroupObjectInstance.this.getID();
        }

        @Override
        public String toString() {
            return ThreadLocalContext.localize("{logics.background} (") + GroupObjectInstance.this.toString() + ")";
        }

        @Override
        public Object getProfiledObject() {
            return entity.getPropertyBackground();
        }
    }

    public class RowForegroundReaderInstance implements PropertyReaderInstance {
        public PropertyObjectInstance getReaderProperty() {
            return propertyForeground;
        }

        public byte getTypeID() {
            return PropertyReadType.ROW_FOREGROUND;
        }

        public int getID() {
            return GroupObjectInstance.this.getID();
        }

        @Override
        public String toString() {
            return ThreadLocalContext.localize("{logics.foreground}") + " (" + GroupObjectInstance.this.toString() + ")";
        }

        @Override
        public Object getProfiledObject() {
            return entity.getPropertyForeground();
        }
    }

    public class RowSelectReaderInstance implements PropertyReaderInstance {

        public PropertyObjectInstance getReaderProperty() {
            PropertyRevImplement<ClassPropertyInterface, ObjectInstance> selectProp = getSelectProperty();
            return new PropertyObjectInstance<>(selectProp.property, selectProp.mapping);
        }

        private PropertyRevImplement<ClassPropertyInterface, ObjectInstance> getSelectProperty() {
            return props.get(GroupObjectRowProp.SELECT);
        }

        public byte getTypeID() {
            return PropertyReadType.ROW_SELECT;
        }

        public int getID() {
            return GroupObjectInstance.this.getID();
        }

        @Override
        public String toString() {
            return ThreadLocalContext.localize("{logics.select}") + " (" + GroupObjectInstance.this + ")";
        }

        @Override
        public Object getProfiledObject() {
            return getSelectProperty().property;
        }
    }

    public class CustomOptionsReaderInstance implements PropertyReaderInstance {
        public PropertyObjectInstance getReaderProperty() {
            return propertyCustomOptions;
        }

        public byte getTypeID() {
            return PropertyReadType.CUSTOM_OPTIONS;
        }

        public int getID() {
            return GroupObjectInstance.this.getID();
        }

        @Override
        public Object getProfiledObject() {
            return entity.getPropertyCustomOptions();
        }
    }
}
