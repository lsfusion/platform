package lsfusion.server.logics.form.stat;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.base.lambda.set.SFunctionSet;
import lsfusion.server.data.QueryEnvironment;
import lsfusion.server.data.expr.Expr;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.data.where.Where;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.action.session.change.modifier.Modifier;
import lsfusion.server.logics.classes.user.BaseClass;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.ObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyObjectInstance;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.object.TreeGroupEntity;
import lsfusion.server.logics.form.struct.order.CompareEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;

import java.sql.SQLException;

public class InteractiveFormDataInterface extends AbstractFormDataInterface {

    protected final FormInstance form;
    protected final Integer groupId;
    protected final TreeGroupEntity treeGroup; // for tree export, to restrict the hierarchy to the tree's group objects only

    public InteractiveFormDataInterface(FormInstance form, Integer groupId, TreeGroupEntity treeGroup) {
        this.form = form;
        this.groupId = groupId;
        this.treeGroup = treeGroup;
    }

    @Override
    public FormEntity getFormEntity() {
        return form.entity;
    }

    @Override
    public QueryEnvironment getQueryEnv() {
        return form.getQueryEnv();
    }

    @Override
    public DataSession getSession() {
        return form.getSession();
    }

    @Override
    public BaseClass getBaseClass() {
        return form.BL.LM.baseClass;
    }

    @Override
    public Modifier getModifier() {
        return form.getModifier();
    }

    protected GroupObjectInstance getInstance(GroupObjectEntity groupObject, FormInstance form) {
        return groupObject == GroupObjectEntity.NULL ? null : form.instanceFactory.getInstance(groupObject);
    }

    protected ObjectInstance getInstance(ObjectEntity value, FormInstance form) {
        return form.instanceFactory.getInstance(value);
    }

    protected PropertyDrawInstance getInstance(PropertyDrawEntity value, FormInstance form) {
        return form.instanceFactory.getInstance(value);
    }

    protected PropertyObjectInstance getInstance(PropertyObjectEntity value, FormInstance form) {
        return form.instanceFactory.getInstance(value);
    }

    @Override
    protected FunctionSet<PropertyDrawEntity> getPropertyFilter() { // to get WYSIWYG
        return (SFunctionSet<PropertyDrawEntity>) form::isShown;
    }

    @Override
    public Where getWhere(GroupObjectEntity groupObject, ImSet<GroupObjectEntity> valueGroups, ImMap<ObjectEntity, Expr> mapExprs) throws SQLException, SQLHandledException {
        GroupObjectInstance groupInstance = getInstance(groupObject, form);
        if(groupInstance == null) // the open form keeps filters only in its groups
            return Where.TRUE();
        ImMap<ObjectInstance, Expr> mapInstanceExprs = mapExprs.mapKeys(value -> getInstance(value, form));
        return groupInstance.getWhere(mapInstanceExprs, form.getModifier());
    }

    @Override
    public ImOrderMap<CompareEntity, Boolean> getOrders(GroupObjectEntity groupObject, ImSet<GroupObjectEntity> valueGroups) {
        GroupObjectInstance groupInstance = getInstance(groupObject, form);
        return groupInstance.orders.mapOrderKeys(value -> new CompareEntity() {
            public Type getType() {
                return value.getType();
            }
            public Expr getEntityExpr(ImMap<ObjectEntity, ? extends Expr> mapExprs, Modifier modifier) throws SQLException, SQLHandledException {
                return value.getExpr(mapExprs.mapKeys(mapValue -> getInstance(mapValue, form)), modifier);
            }
        });
    }

    @Override
    public Object read(PropertyObjectEntity property) throws SQLException, SQLHandledException {
        PropertyObjectInstance propInstance = getInstance(property, form);
        return propInstance.read(form);
    }

    @Override
    protected ObjectValue getValueObject(ObjectEntity object) {
        return getInstance(object, form).getObjectValue();
    }

    @Override
    protected ImSet<ObjectEntity> getValueObjects() {
        return getFormEntity().getObjects().filterFn(element -> !getInstance(element.groupTo, form).viewType.isList());
    }

    @Override
    public StaticDataGenerator.Hierarchy getHierarchy(boolean isReport) throws SQLException, SQLHandledException {
        GroupObjectHierarchy groupObjectHierarchy;
                
        FormEntity formEntity = getFormEntity();
        if(groupId != null) {
            GroupObjectEntity groupObject = formEntity.getGroupObject(groupId);
            groupObjectHierarchy = formEntity.getSingleGroupObjectHierarchy(groupObject);
            ImOrderSet<PropertyDrawEntity> properties = form.getPropertyEntitiesShownInGroups(SetFact.singleton(getInstance(groupObject, form)));
            if(!isReport) // a property in COLUMNS is exported for their current objects only, which can be hidden (a report checks each column itself)
                properties = properties.filterOrder(getShownFilter(properties));
            return new StaticDataGenerator.Hierarchy(groupObjectHierarchy, MapFact.singleton(groupObject, properties), formEntity.getGroupsList().getSet().filterFn(element -> groupObject.getID() != element.getID()), formEntity.getIntegrationSID());
        }
        if(treeGroup != null) {
            // tree export: keep only the tree's group objects in the hierarchy, all other (sibling) group objects become value groups, so they are not queried (same idea as the single groupId branch above, but for the set of the tree's groups)
            ImSet<GroupObjectEntity> treeGroups = treeGroup.getGroups().getSet();
            ImSet<GroupObjectEntity> valueGroups = formEntity.getGroupsList().getSet().filterFn(element -> !treeGroups.contains(element));
            // and, as in that branch, only the properties the form shows in them; each is read on the level it needs, not on the one it is drawn in
            ImOrderSet<PropertyDrawEntity> properties = form.getPropertyEntitiesShownInGroups(treeGroups.mapSetValues(group -> getInstance(group, form)));
            return formEntity.getStaticHierarchy(isReport, valueGroups, getShownFilter(properties));
        }
        return super.getHierarchy(isReport);
    }
}
