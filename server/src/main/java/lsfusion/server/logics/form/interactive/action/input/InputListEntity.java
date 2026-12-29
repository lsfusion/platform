package lsfusion.server.logics.form.interactive.action.input;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.file.AppImage;
import lsfusion.server.base.AppServerImage;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.action.async.QuickAccess;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.oraction.PropertyInterface;

// pretty similar to ContextFilterEntity
public abstract class InputListEntity<P extends PropertyInterface, V extends PropertyInterface, T extends ActionOrProperty<P>> {

    protected final T property;

    protected final ImRevMap<P, V> mapValues; // external context

    public final boolean newSession;

    protected InputListEntity(T property, ImRevMap<P, V> mapValues, boolean newSession) {
        this.property = property;
        this.mapValues = mapValues;
        this.newSession = newSession;

        assert property.interfaces.containsAll(mapValues.keys());
    }

    // the list property is marked to disable the inline value list (e.g. the dedicated object-id input cast) - editing opens the picker dialog instead
    public boolean isDisableInputList() {
        return property instanceof Property && ((Property<?>) property).disableInputList;
    }

    public static <P extends PropertyInterface, V extends PropertyInterface, T extends ActionOrProperty<P>> InputListEntity<P, V, T> create(ActionOrProperty<P> property, ImRevMap<P, V> mapValues) {
        if (property instanceof Property)
            return (InputListEntity<P, V, T>) new InputPropertyListEntity<>((Property<P>)property, mapValues);
        else
            return (InputListEntity<P, V, T>) new InputActionListEntity<>((Action<P>) property, mapValues);
    }

    // the property is compared by reference - in the branches it's the same instance (for example the object-id input cast)
    public boolean equalsList(InputListEntity<?, V, ?> list) {
        return property == list.property && newSession == list.newSession && mapValues.equals(list.mapValues);
    }

    public P singleInterface() {
        return getInterfaces().single();
    }

    public ImOrderSet<P> getInterfaces() {
        return property.getFriendlyOrderInterfaces().removeOrderIncl(mapValues.keys());
    }

    public ImMap<V, ValueClass> getInterfaceClasses() {
        return mapValues.innerCrossJoin(property.getInterfaceClasses(ClassType.wherePolicy));
    }

    public <C extends PropertyInterface> InputListEntity<P, C, ?> map(ImRevMap<V, C> map) {
        return create(mapValues.join(map));
    }

    public abstract InputListEntity<P, V, ?> newSession();
    protected abstract <C extends PropertyInterface> InputListEntity<P, C, ?> create(ImRevMap<P, C> joinMapValues);

    public static <X extends PropertyInterface, V extends PropertyInterface> InputContextAction<?, V> getResetAction(BaseLogicsModule baseLM, LP targetProp) {
        assert targetProp.listInterfaces.isEmpty();
        LA<X> reset = (LA<X>) baseLM.addResetAProp(targetProp);
        return new InputContextAction<>(AppServerImage.RESET, AppImage.INPUT_RESET, (String)null, null, null, QuickAccess.DEFAULT, reset.getActionOrProperty(), MapFact.EMPTYREV());
    }

//    public boolean isDefaultWYSInput() {
//        return Property.isDefaultWYSInput(property.getValueClass(ClassType.tryEditPolicy));
//    }

    @Override
    public String toString() {
        return property + "(" + mapValues + ")" + (newSession ? " NEW" : "");
    }
}
