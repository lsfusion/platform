package lsfusion.server.logics.form.interactive.action;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.interop.form.FormActivateType;
import lsfusion.interop.form.ShowFormType;
import lsfusion.interop.form.WindowFormType;
import lsfusion.server.logics.action.implement.ActionValueImplement;
import lsfusion.server.logics.form.interactive.ManageSessionType;
import lsfusion.server.logics.form.struct.filter.ContextFilterInstance;
import lsfusion.server.logics.form.struct.object.ObjectEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

public class FormOptions {
    public Boolean noCancel;
    public ManageSessionType manageSession;
    public ShowFormType type;
    public ImList<ObjectEntity> inputObjects;
    public ImSet<ContextFilterInstance> contextFilters;
    public boolean showReadonly;
    public FormActivateType activateType;
    public boolean syncType;
    public boolean showDrop;
    public boolean checkOnOk;
    public String formId;
    public ActionValueImplement<?> initAction;

    public FormOptions(Boolean noCancel, ManageSessionType manageSession, ShowFormType type,
                       ImList<ObjectEntity> inputObjects, ImSet<ContextFilterInstance> contextFilters,
                       boolean showReadonly, FormActivateType activateType, boolean syncType, boolean showDrop, boolean checkOnOk, String formId,
                       ActionValueImplement<?> initAction) {
        this.noCancel = noCancel;
        this.manageSession = manageSession;
        this.type = type;
        this.inputObjects = inputObjects;
        this.contextFilters = contextFilters;
        this.showReadonly = showReadonly;
        this.activateType = activateType;
        this.syncType = syncType;
        this.showDrop = showDrop;
        this.checkOnOk = checkOnOk;
        this.formId = formId;
        this.initAction = initAction;
    }

    // the options for the form made again (FormRecreateAction), whose objects are the ones the closed form's are mapped to
    public FormOptions mapObjects(Function<ObjectEntity, ObjectEntity> mapping) {
        return new FormOptions(noCancel, manageSession, type, inputObjects != null ? inputObjects.mapListValues(mapping) : null,
                contextFilters != null ? contextFilters.mapSetValues(filter -> filter.mapObjects(mapping)) : null,
                showReadonly, activateType, syncType, showDrop, checkOnOk, formId, initAction);
    }

    public WindowFormType getWindowFormType() {
        return type.getWindowType();
    }

    public Set<Integer> getInputGroupObjects() {
        Set<Integer> result = new HashSet<>();
        if(inputObjects != null) {
            for (ObjectEntity objectEntity : inputObjects) {
                result.add(objectEntity.groupTo.getID());
            }
        }
        return result;
    }
}
