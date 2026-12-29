package lsfusion.server.logics.form.stat.print;

import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.interop.form.design.FontInfo;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.stat.InteractiveFormDataInterface;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.TreeGroupEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;

public class InteractiveFormReportInterface extends InteractiveFormDataInterface implements FormReportInterface {

    private final FormUserPreferences preferences; // now it is not stored on the server, so we need to pass it from the client

    public InteractiveFormReportInterface(FormInstance form, Integer groupId, TreeGroupEntity treeGroup, FormUserPreferences preferences) {
        super(form, groupId, treeGroup);
        this.preferences = preferences;
    }

    @Override
    public BusinessLogics getBL() {
        return form.BL;
    }

    @Override
    public ImOrderSet<PropertyDrawEntity> getUserOrder(GroupObjectEntity entity, ImOrderSet<PropertyDrawEntity> properties) {
        return form.getOrderedVisibleProperties(getInstance(entity, form), properties, preferences);
    }

    @Override
    public FontInfo getUserFont(GroupObjectEntity entity) {
        return form.getUserFont(getInstance(entity, form), preferences);
    }

    @Override
    public Integer getUserWidth(PropertyDrawEntity entity) {
        return form.getUserWidth(getInstance(entity, form), preferences);
    }

    @Override
    public String getUserPattern(PropertyDrawEntity entity) {
        return form.getUserPattern(getInstance(entity, form), preferences);
    }

    private static final String tablePrefix = "table";
    private String getReportPrefix(Integer groupId) {
        return groupId == null ? "" : tablePrefix + getFormEntity().getGroupObject(groupId).getSID() + "_";
    }

    @Override
    public String getReportPrefix() {
        return groupId != null ? getReportPrefix(groupId) : "";
    }
}
