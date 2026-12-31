package lsfusion.server.logics.form.interactive.action.input;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.file.AppImage;
import lsfusion.interop.action.ControllerExceptionClientAction;
import lsfusion.server.base.caches.IdentityInstanceLazy;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.SystemExplicitAction;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.flow.ChangeFlowType;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.form.interactive.action.async.InputList;
import lsfusion.server.logics.form.interactive.action.async.InputListAction;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapEventExec;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapInput;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapInputListAction;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.PropertyFact;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.classes.IsClassProperty;
import lsfusion.server.logics.property.implement.PropertyMapImplement;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import org.apache.commons.lang3.ArrayUtils;

import java.sql.SQLException;

// now it's a mix of SystemExplicitAction (if hasOldValue) and ExtendContextAction (the same can be said about FormAction)
// contextActions can be implemented the other way - with case and list actions, but in that case async optimizations would be impossible
public class InputAction extends SystemExplicitAction {
    
    private final ValueClass valueClass;
    private final LP<?> targetProp;

    //  используется только для событий поэтому по идее не надо, так как в событиях user activity быть не может
//    public ImMap<Property, Boolean> aspectChangeExtProps() {
//        return getChangeProps(requestCanceledProperty.property, requestedPropertySet.getLCP(dataClass).property);
//    }

    private final boolean hasDrawOldValue;
    private final ClassPropertyInterface oldValueInterface;
    // CONTEXT
    protected final ImSet<ClassPropertyInterface> contextInterfaces;
    
    protected final InputListEntity<?, ClassPropertyInterface, ?> contextList;
    protected final InputContextSelector<ClassPropertyInterface> contextSelector;
    protected final ImList<InputContextAction<?, ClassPropertyInterface>> contextActions; // + value param
    private final String customChangeFunction;

    private static ValueClass[] getValueClasses(boolean hasOldValue, ValueClass valueClass, int contextInterfaces) {
        return ArrayUtils.addAll(hasOldValue ? new ValueClass[]{valueClass} : new ValueClass[]{}, BaseUtils.genArray(null, contextInterfaces, ValueClass[]::new));
    }

    public <C extends PropertyInterface> InputAction(LocalizedString caption, ValueClass valueClass, LP targetProp, boolean hasDrawOldValue, C objectOldValue,
                                                     ImOrderSet<C> orderContextInterfaces, InputListEntity<?, C, ?> contextList, InputContextSelector<C> contextSelector, ImList<InputContextAction<?, C>> contextActions, String customChangeFunction) {
        super(caption, getValueClasses(hasDrawOldValue, valueClass, orderContextInterfaces.size()));

        this.valueClass = valueClass;
        this.targetProp = targetProp;
        this.customChangeFunction = customChangeFunction;

        ImOrderSet<ClassPropertyInterface> orderInterfaces = getOrderInterfaces();

        ClassPropertyInterface oldValueInterface = null;
        if(hasDrawOldValue) {
            oldValueInterface = orderInterfaces.get(0);
            orderInterfaces = orderInterfaces.subOrder(1, orderInterfaces.size());
        }
        ImRevMap<C, ClassPropertyInterface> mapContextInterfaces = orderContextInterfaces.mapSet(orderInterfaces.subOrder(0, orderContextInterfaces.size()));
        if(!hasDrawOldValue && objectOldValue != null)
            oldValueInterface = mapContextInterfaces.get(objectOldValue);

        this.hasDrawOldValue = hasDrawOldValue;
        this.oldValueInterface = oldValueInterface;

        this.contextInterfaces = mapContextInterfaces.valuesSet();
        assert valueClass instanceof DataClass || ((InputPropertyListEntity<?, C>)contextList).singleInterface() != null;
        assert contextSelector == null || contextList instanceof InputPropertyListEntity; // the filter and the orders a selector gives are only for a list of a property
        this.contextList = contextList != null ? contextList.map(mapContextInterfaces) : null;
        this.contextSelector = contextSelector != null ? contextSelector.map(mapContextInterfaces) : null;
        
        this.contextActions = contextActions.mapListValues((InputContextAction<?, C> value) -> value.map(mapContextInterfaces));
    }

    @IdentityInstanceLazy
    private InputContextListEntity<?, ClassPropertyInterface> mergeFullContextList() {
        if(contextList instanceof InputPropertyListEntity) {
            InputPropertyListEntity<?, ClassPropertyInterface> propertyList = (InputPropertyListEntity<?, ClassPropertyInterface>) contextList;
            InputContextPropertyListEntity<?, ClassPropertyInterface> list = contextSelector != null ? propertyList.merge(contextSelector.getFilterAndOrders()) : new InputContextPropertyListEntity<>(propertyList);
            // a filter is over exactly one parameter, the object of an object input, which has one always, by its class at least; the list of a data input may have any number of them
            assert list == null || (list.filter != null) == isStrict();
            return list;
        }

        return (InputActionListEntity<?, ClassPropertyInterface>) contextList;
    }
    private InputContextListEntity<?, ClassPropertyInterface> getFullContextList() {
        if(contextList == null) {
            assert contextSelector == null;
            return null;
        }

        return mergeFullContextList();
    }

    private DataClass getInputClass() {
        return valueClass instanceof DataClass ? (DataClass) valueClass : ((InputContextPropertyListEntity<?, ClassPropertyInterface>)getFullContextList()).getDataClass();
    }

    private ImList<AsyncMapInputListAction<ClassPropertyInterface>> getActions() {
        return contextActions.mapListValues((i, value) -> new AsyncMapInputListAction<>(value.image, value.id, value.getAsyncEventExec(), value.keyStroke, value.bindingModesMap, value.priority, value.quickAccessList, value.check, i));
    }

    private boolean isStrict() {
        return !(valueClass instanceof DataClass);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        boolean hasOldValue = hasDrawOldValue;
        Object oldValue = hasOldValue ? context.getKeyObject(oldValueInterface) : null;

        InputResult userValue = context.inputUserData(getInputClass(), oldValue, hasOldValue, isMultipleInput(), getFullContextList(), customChangeFunction, getInputList(), getInputListActions(context.getRemoteContext()));

        Integer contextAction;
        if(userValue != null && (contextAction = userValue.contextAction) != null) {
            contextActions.get(contextAction).execute(context, userValue.getSingleValue());
        } else {
            context.writeRequested(RequestResult.get(resolveValues(context, userValue), getInputClass(), targetProp));
        }
    }

    @IdentityInstanceLazy
    private InputList getInputList() {
        // the list property disables its inline value list (the dedicated object-id input cast) - editing opens the picker dialog
        InputContextListEntity<?, ClassPropertyInterface> list = getFullContextList();
        return new InputList(isStrict(), list != null && list.isDisableInputList());
    }

    private boolean isMultipleInput() {
        return !targetProp.listInterfaces.isEmpty();
    }

    private InputListAction[] getInputListActions(ConnectionContext context) {
        ImList<AsyncMapInputListAction<ClassPropertyInterface>> actions = getActions();
        return actions.mapListValues(action -> action.map(context)).toArray(new InputListAction[actions.size()]);
    }

    @Override
    public AsyncMapEventExec<ClassPropertyInterface> calculateAsyncEventExec(boolean optimistic, ImSet<Action<?>> recursiveAbstracts) {
        return new AsyncMapInput<>(getInputClass(), getFullContextList(), getActions(), isStrict(), isMultipleInput(), hasDrawOldValue && !optimistic, oldValueInterface, customChangeFunction);
    }

//    FormInteractiveAction doesn't include contextFilters, so not sure that InputAction should
//    @Override
//    protected ImMap<Property, Boolean> aspectUsedExtProps() {
//        return super.aspectUsedExtProps();
//    }

    @Override
    public ImSet<Action> getDependActions() {
        return BaseUtils.immutableCast(getDependContextActions().mapListValues((InputContextAction<?, ClassPropertyInterface> value) -> value.action).getCol().toSet());
    }

    // in theory should be replaced, but it's used only
//    @Override
//    public ActionMapImplement<?, ClassPropertyInterface> replace(ActionReplacer replacer) {
//        return super.replace(replacer);
//    }

    // we're removing the "new" action (just like in FormInteractiveAction all property dependendencies are not include), because it has global changes, which "break" for example FORMCHANGE flow checks (and forms with SELECTOR get MANAGESESSION for auto management sessions)
    protected ImList<InputContextAction<?, ClassPropertyInterface>> getDependContextActions() {
        return contextActions.filterList(element -> !element.id.equals(AppImage.INPUT_NEW));
    }

    @IdentityInstanceLazy
    @Override
    public PropertyMapImplement<?, ClassPropertyInterface> calcWhereProperty() {
        PropertyMapImplement<?, ClassPropertyInterface> result = super.calcWhereProperty();
        InputContextListEntity<?, ClassPropertyInterface> fullContextList = getFullContextList(); // should be called after everything is initialized
        if(fullContextList != null) { // filters don't stop form from showing, however they can be used for param classes, so we're using the same hack as in SystemAction
            ImList<PropertyMapImplement<?, ClassPropertyInterface>> contextList = getDependContextActions().mapListValues((InputContextAction<?, ClassPropertyInterface> value) -> IsClassProperty.getMapProperty(value.getInterfaceClasses()));
            result = PropertyFact.createAnd(result, PropertyFact.createUnion(interfaces, ListFact.add(contextList, ListFact.toList(IsClassProperty.getMapProperty(fullContextList.getInterfaceClasses()), PropertyFact.createTrue())))); // mix of FormAction and ExtendContextAction (since we need sort of "grouping" in list clause)
        }
        return result;
    }

    @Override
    protected ImSet<ClassPropertyInterface> getNoClassesInterfaces() {
        return contextInterfaces;
    }

    @Override
    protected ImMap<Property, Boolean> aspectChangeExtProps(ImSet<Action<?>> recursiveAbstracts) {
        return getRequestChangeExtProps(1, index -> valueClass.getType(), index -> targetProp);
    }

    @Override
    public boolean hasFlow(ChangeFlowType type, ImSet<Action<?>> recursiveAbstracts) {
        if(type == ChangeFlowType.INPUT)
            return true;
        if(type == ChangeFlowType.INTERACTIVEWAIT)
            return true;
        return super.hasFlow(type, recursiveAbstracts);
    }

    private ObjectValue resolveValue(ExecutionContext<ClassPropertyInterface> context, ObjectValue value) throws SQLException, SQLHandledException {
        if (!(valueClass instanceof DataClass))
            value = ((InputContextPropertyListEntity<?, ClassPropertyInterface>) getFullContextList()).readObject(context, value);
        return value;
    }

    private ImList<ObjectValue> resolveValues(ExecutionContext<ClassPropertyInterface> context, InputResult userValue) throws SQLException, SQLHandledException {
        if(userValue == null) // cancel
            return null;

        ImList<ObjectValue> userValues = userValue.getValues();
        MList<ObjectValue> mValues = ListFact.mList(userValues.size());
        for (int i = 0; i < userValues.size(); i++) {
            ObjectValue value = userValues.get(i);
            if (!value.isNull()) { // an explicit NULL clears, there is nothing to look up
                value = resolveValue(context, value);
                // a value the list does not offer (its filters, CHECKED BY and LIST ... WHERE, included) is refused rather than
                // taken for NULL: a NULL would pass the very constraint that filtered the value out - the input cancelled,
                // and the call that gave the value refused, cancelled, nothing said of whether the list has it outside its
                // filters; a refusal no call waits for is nothing, as the user's own cancel
                if (value.isNull()) {
                    context.delayUserInteraction(new ControllerExceptionClientAction(
                            "the value is none of the options the form offers - its filters may leave it out -: the input is cancelled", true));
                    return null; // cancel
                }
            }
            mValues.add(value);
        }
        return mValues.immutableList();
    }

}
