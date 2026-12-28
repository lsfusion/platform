package lsfusion.server.logics.form.open.stat;

import com.google.common.base.Throwables;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.open.FormSelector;
import lsfusion.server.logics.form.open.ObjectSelector;
import lsfusion.server.logics.form.stat.*;
import lsfusion.server.logics.form.stat.struct.FormIntegrationType;
import lsfusion.server.logics.form.stat.struct.export.StaticExportData;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.filter.ContextFilterInstance;
import lsfusion.server.logics.form.struct.filter.ContextFilterSelector;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import org.apache.commons.lang3.ArrayUtils;

import java.io.IOException;
import java.sql.SQLException;
import java.util.function.Function;

public abstract class ExportAction<O extends ObjectSelector> extends FormStaticAction<O, FormIntegrationType> {
    private final String defaultCharset;
    private final ClassPropertyInterface charsetInterface;

    public ExportAction(LocalizedString caption, FormSelector<O> form, ImList<O> objectsToSet, ImList<Boolean> nulls, ImOrderSet<PropertyInterface> orderContextInterfaces,
                        ImSet<ContextFilterSelector<PropertyInterface, O>> contextFilters, FormIntegrationType staticType, FormSelectTop<ValueClass> selectTop,
                        String defaultCharset, ValueClass charset, ValueClass... extraParams) {
        super(caption, form, objectsToSet, nulls, orderContextInterfaces, contextFilters, staticType, selectTop, charset != null ? ArrayUtils.add(extraParams, 0, charset) : extraParams);

        this.defaultCharset = defaultCharset;
        ImOrderSet<ClassPropertyInterface> orderInterfaces = getOrderInterfaces();
        this.charsetInterface = charset != null ? orderInterfaces.get(orderInterfaces.size() - 1 - extraParams.length) : null;
    }

    protected String getCharset(ExecutionContext<ClassPropertyInterface> context) {
        String charset = charsetInterface != null ? (String) context.getKeyObject(charsetInterface) : null;
        return charset != null ? charset : defaultCharset;
    }

    protected abstract void export(ExecutionContext<ClassPropertyInterface> context, StaticExportData exportData, StaticDataGenerator.Hierarchy hierarchy, Function<GroupObjectEntity, GroupObjectEntity> mapGroups) throws IOException, SQLException, SQLHandledException;

    @Override
    protected void executeInternal(FormEntity form, ImMap<ObjectEntity, ? extends ObjectValue> mapObjectValues, ExecutionContext<ClassPropertyInterface> context, ImRevMap<ObjectEntity, O> mapResolvedObjects, ImSet<ContextFilterInstance> contextFilters) throws SQLException, SQLHandledException {
        StaticFormDataManager formDataManager = new StaticFormDataManager(form, mapObjectValues, context, contextFilters, false);
        // the groups the action names are those of its form, and the form exported can be a copy of it (FormEntity.getForm)
        Function<GroupObjectEntity, GroupObjectEntity> mapGroups = form::getExEntity;
        FormDataManager.ExportResult exportData = formDataManager.getExportData(selectTopInterfaces.mapGroups(mapGroups).mapValues(context));
        try {
            export(context, new StaticExportData(exportData.keys, exportData.properties), exportData.hierarchy, mapGroups);
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
    }
}
