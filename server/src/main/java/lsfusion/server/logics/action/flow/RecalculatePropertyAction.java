package lsfusion.server.logics.action.flow;

import lsfusion.base.col.ListFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.MSet;
import lsfusion.server.base.caches.IdentityInstanceLazy;
import lsfusion.server.data.expr.Expr;
import lsfusion.server.data.expr.key.KeyExpr;
import lsfusion.server.data.expr.value.ValueExpr;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.data.where.Where;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.session.change.PropertyChange;
import lsfusion.server.logics.property.AggregateProperty;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.PropertyFact;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.data.AbstractDataProperty;
import lsfusion.server.logics.property.implement.PropertyInterfaceImplement;
import lsfusion.server.logics.property.implement.PropertyMapImplement;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import java.sql.SQLException;

public class RecalculatePropertyAction<P extends PropertyInterface, I extends PropertyInterface> extends ExtendContextAction<I> {
    private final PropertyMapImplement<P, I> recalc;
    private final PropertyInterfaceImplement<I> where;
    private final Boolean classes;

    public RecalculatePropertyAction(LocalizedString caption, ImSet<I> innerInterfaces, ImOrderSet<I> mapInterfaces, PropertyMapImplement<P, I> recalc, PropertyInterfaceImplement<I> where, Boolean classes) {
        super(caption, innerInterfaces, mapInterfaces);
        this.recalc = recalc;
        this.where = where;
        this.classes = classes;
        finalizeInit();
    }

    @IdentityInstanceLazy
    public PropertyMapImplement<?, PropertyInterface> calcWhereProperty() {
        ImList<PropertyInterfaceImplement<PropertyInterface>> listWheres = ListFact.EMPTY();
        return PropertyFact.createUnion(interfaces, listWheres);
    }

    @IdentityInstanceLazy
    private PropertyMapImplement<?, I> getFullProperty() {
        return where != null ? PropertyFact.createNotNull(where) : PropertyFact.createTrue();
    }

    @Override
    protected PropertyMapImplement<?, I> calcGroupWhereProperty() {
        return getFullProperty();
    }

    @Override
    public ImSet<Action> getDependActions() {
        return SetFact.EMPTY();
    }

    @Override
    protected void fillDependProps(MSet<Property> depends) {
        if (where != null)
            where.mapFillDepends(depends);
    }

    @Override
    protected FlowResult executeExtend(ExecutionContext<PropertyInterface> context, ImRevMap<I, KeyExpr> innerKeys, ImMap<I, ? extends ObjectValue> innerValues, ImMap<I, Expr> innerExprs) throws SQLException, SQLHandledException {
        return executeExtendGenerics(context, innerKeys, innerValues, innerExprs);
    }

    private <X extends PropertyInterface> FlowResult executeExtendGenerics(ExecutionContext<PropertyInterface> context, ImRevMap<I, KeyExpr> innerKeys, ImMap<I, ? extends ObjectValue> innerValues, ImMap<I, Expr> innerExprs) throws SQLException, SQLHandledException {
        PropertyMapImplement<X, I> recalc = (PropertyMapImplement<X, I>) this.recalc.mapIdentityImplement();
        assert this.recalc.property.isMarkedStored();

        PropertyChange<X> propertyChange = null;
        if(where != null) {
            Where exprWhere = where.mapExpr(innerExprs, context.getModifier()).getWhere();
            ImMap<X, DataObject> writeInnerValues = DataObject.onlyDataObjects(recalc.mapping.innerJoin(innerValues));
            if (writeInnerValues != null)
                propertyChange = new PropertyChange<X>(writeInnerValues, recalc.mapping.rightJoin(innerKeys), ValueExpr.get(exprWhere), exprWhere);                
            else
                proceedNullException();
        }

        if(recalc.property instanceof AggregateProperty)
            context.getDbManager().runMaterializationRecalculation(context.getSession(), context.getSession().sql, (AggregateProperty<X>) recalc.property, propertyChange, true, classes);
        else
            context.getDbManager().runRecalculateClasses(context.getSession().sql, (AbstractDataProperty) recalc.property, (PropertyChange<ClassPropertyInterface>)propertyChange, true);
        return FlowResult.FINISH;
    }

    @Override
    public boolean hasFlow(ChangeFlowType type, ImSet<Action<?>> recursiveAbstracts) {
        if(type == ChangeFlowType.ANYEFFECT)
            return true;
        return super.hasFlow(type, recursiveAbstracts);
    }
}