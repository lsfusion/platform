package lsfusion.server.logics.form.stat;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MExclMap;
import lsfusion.interop.form.property.Compare;
import lsfusion.server.data.expr.Expr;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.data.where.Where;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawExtraType;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;

import java.sql.SQLException;
import java.util.function.BiFunction;

public abstract class AbstractFormDataInterface implements FormDataInterface {

    protected abstract ObjectValue getValueObject(ObjectEntity object);

    @Override
    public ImMap<ObjectEntity, ObjectValue> getObjectValues(ImSet<GroupObjectEntity> valueGroups) {
        MExclMap<ObjectEntity, ObjectValue> mResult = MapFact.mExclMap();
        for(GroupObjectEntity group : valueGroups)
            for(ObjectEntity object : group.getObjects())
                mResult.exclAdd(object, getValueObject(object));
        return mResult.immutable();
    }

    @Override
    public Where getValueWhere(GroupObjectEntity groupObject, ImSet<GroupObjectEntity> valueGroups, ImMap<ObjectEntity, Expr> mapExprs) {
        Where where = Where.TRUE();
        if(!valueGroups.contains(groupObject)) { // if wasn't remove from hierarchy, then use it as regular filter (otherwise will be used in getValueObjects)
            for(ObjectEntity object : getValueObjects())
                if(object.groupTo == groupObject)
                    where = where.and(mapExprs.get(object).compare(getValueObject(object).getExpr(), Compare.EQUALS));
        }            
        return where;
    }

    protected abstract ImSet<ObjectEntity> getValueObjects();

    // SHOWIF is read once for the whole property. Where not all its objects have a value (those of the rows in PRINT) it hides nothing
    private boolean isShown(PropertyDrawEntity<?, ?> property) throws SQLException, SQLHandledException {
        PropertyObjectEntity<?> showIf = property.getPropertyExtra(PropertyDrawExtraType.SHOWIF);
        return showIf == null || showIf.getObjectInstances().containsFn(object -> getValueObject(object) == null) || read(showIf) != null;
    }

    protected BiFunction<GroupObjectEntity, ImOrderSet<PropertyDrawEntity>, ImOrderSet<PropertyDrawEntity>> getShownFilter(ImOrderSet<PropertyDrawEntity> properties) throws SQLException, SQLHandledException {
        ImSet<PropertyDrawEntity> shown = properties.getSet().<SQLException, SQLHandledException>filterFnEx(this::isShown);
        return (group, groupProperties) -> groupProperties.filterOrder(shown);
    }

    // group objects, that will be removed from hierarchy
    private ImSet<GroupObjectEntity> getValueGroupObjects() {
        return getValueGroupObjects(getValueObjects());
    }

    public static ImSet<GroupObjectEntity> getValueGroupObjects(ImSet<ObjectEntity> objects) {
        return objects.group((ObjectEntity key) -> key.groupTo).filterFn((key, value) -> {
            return key.getObjects().size() == value.size(); // only groups with all objects
        }).keys();
    }

    protected BiFunction<GroupObjectEntity, ImOrderSet<PropertyDrawEntity>, ImOrderSet<PropertyDrawEntity>> getPropertyFilter() throws SQLException, SQLHandledException {
        return null;
    }

    @Override
    public StaticDataGenerator.Hierarchy getHierarchy(boolean isReport) throws SQLException, SQLHandledException {
        // for reports its important to keep hierarchy the same (because there are templates for post processing)
        ImSet<GroupObjectEntity> valueGroups = isReport ? SetFact.EMPTY() : getValueGroupObjects();
        return getFormEntity().getStaticHierarchy(isReport, valueGroups, getPropertyFilter());
    }
}
