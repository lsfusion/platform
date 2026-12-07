package lsfusion.server.logics.form.interactive.dialogedit;

import lsfusion.base.Pair;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImRevMap;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.type.ObjectType;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.NullValue;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.ConcreteClass;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.form.open.FormSelector;
import lsfusion.server.logics.form.open.ObjectSelector;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;

import java.sql.SQLException;

public class ClassFormSelector implements FormSelector<ClassFormSelector.VirtualObject> {
    
    private final CustomClass cls;
    private final boolean edit;

    @Override
    public ValueClass getBaseClass(VirtualObject object) {
        assert object == virtualObject;
        return cls;
    }

    @Override
    public boolean isSingleGroup(VirtualObject object) {
        return true; // actually we don't know for sure, but for now we'll do it this way
    }

    public class VirtualObject implements ObjectSelector {
        public boolean noClasses() {
            return false;
        }

        @Override
        public Type getType() {
            return ObjectType.instance;
        }
    }
    public final VirtualObject virtualObject = new VirtualObject(); 

    public ClassFormSelector(CustomClass cls, boolean edit) {
        this.cls = cls;
        this.edit = edit;
        cls.markUsed(edit);
    }

    @Override
    public FormEntity getNFStaticForm() {
        return null;
    }

    // the form the code sets for the class, if it sets one
    public FormEntity getDeclaredForm() {
        return cls.getDeclaredForm(edit);
    }

    @Override
    public Pair<FormEntity, ImRevMap<ObjectEntity, VirtualObject>> getForm(BusinessLogics BL, DataSession session, ImMap<VirtualObject, ? extends ObjectValue> mapObjectValues, EvalScriptingLogicsModule openerLM) throws SQLException, SQLHandledException {
        assert mapObjectValues.isEmpty() || mapObjectValues.singleKey() == virtualObject;

        ObjectValue concreteObject = mapObjectValues.isEmpty() ? NullValue.instance : mapObjectValues.singleValue();
        ConcreteCustomClass concreteCustomClass = null;
        if(edit) {
            ConcreteClass concreteClass;
            if (session != null && concreteObject instanceof DataObject && (concreteClass = session.getCurrentClass((DataObject) concreteObject)) instanceof ConcreteCustomClass)
                concreteCustomClass = (ConcreteCustomClass) concreteClass;
        }

        ClassFormEntity formEntity = getForm(BL, concreteCustomClass);
        if(formEntity == null)
            return null;

        Pair<FormEntity, ImRevMap<ObjectEntity, ObjectEntity>> getForm = formEntity.form.getForm(BL, session, MapFact.singleton(formEntity.object, concreteObject), openerLM);
        return new Pair<>(getForm.first, MapFact.singletonRev(getForm.second.reverse().get(formEntity.object), virtualObject));
    }

    @Override
    public FormEntity getStaticForm(BusinessLogics BL, CustomClass customClass) {
        // the class of the passed object can be wider than the class of the form (SHOW EDIT B = a, where B extends A), then the object class says nothing about the poly form
        if(customClass == null || !customClass.isChild(cls))
            return getStaticForm(BL);

        ClassFormEntity form = getForm(BL, customClass);
        if(form != null)
            return form.form;
        return null;
    }

    public ClassFormEntity getForm(BusinessLogics BL, CustomClass customClass) {
        if(edit)
            return cls.getEditForm(BL.LM, customClass);
        else
            return cls.getDialogForm(BL.LM);
    }

    @Override
    public FormSelector<VirtualObject> merge(FormSelector formSelector) {
        if(!(formSelector instanceof ClassFormSelector))
            return null;

        ClassFormSelector classFormSelector = (ClassFormSelector) formSelector;
        if(edit != classFormSelector.edit)
            return null;

        return new ClassFormSelector(merge(cls, classFormSelector.cls), edit);
    }

    public static CustomClass merge(CustomClass cls1, CustomClass cls2) {
        return cls1.getUpSet().getOr().or(cls2.getUpSet().getOr()).getCommonClass();
    }
}
