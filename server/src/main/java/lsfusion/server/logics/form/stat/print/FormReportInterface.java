package lsfusion.server.logics.form.stat.print;

import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.interop.form.design.FontInfo;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.form.stat.FormDataInterface;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;

public interface FormReportInterface extends FormDataInterface {

    BusinessLogics getBL();

    String getReportPrefix();

    FontInfo getUserFont(GroupObjectEntity entity);
    Integer getUserWidth(PropertyDrawEntity entity);
    String getUserPattern(PropertyDrawEntity entity);
    ImOrderSet<PropertyDrawEntity> getUserOrder(GroupObjectEntity entity, ImOrderSet<PropertyDrawEntity> properties); // with user order
}
