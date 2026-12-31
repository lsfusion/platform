package lsfusion.server.logics.form.interactive.action.input;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.implement.PropertyInterfaceImplement;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.oraction.PropertyInterface;

import java.sql.SQLException;

public class InputActionValueList<P extends PropertyInterface> extends InputValueList<P> {

    protected final Action<P> action;

    public InputActionValueList(Action<P> action, ImMap<P, ObjectValue> mapValues) {
        super(mapValues);

        this.action = action;
    }

    @Override
    public ImSet<Property> getChangeProps() {
        return action.getUsedProps();
    }

    @Override
    public ActionOrProperty<?> getCacheKey() {
        return action;
    }

    @Override
    protected ImOrderMap<PropertyInterfaceImplement<P>, Boolean> getCacheOrders() {
        return MapFact.EMPTYORDER();
    }

    // input value
    public P singleInterface() {
        ImSet<P> extendInterfaces = action.interfaces.removeIncl(mapValues.keys());
        // as in InputContextAction, the action may not use the value; elsewhere there is no such check: a filter / order
        // always has the parameter, a property list is asked for it only where there has to be exactly one
        if(extendInterfaces.isEmpty())
            return null;
        return extendInterfaces.single();
    }

    // pretty similar to the InputContextAction.execute
    public void execute(String value, ExecutionContext<?> context) throws SQLException, SQLHandledException {
        ImMap<P, ObjectValue> values = mapValues;

        P stringInterface = singleInterface();
        if(stringInterface != null) // adding string param if it is used
            values = values.addExcl(stringInterface, new DataObject(value));

        action.execute(context.override(values, MapFact.EMPTY()));
    }
}
