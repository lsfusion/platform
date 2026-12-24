package lsfusion.server.logics.form.stat.struct.export.plain;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.file.RawFileData;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.type.Type;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.integral.IntegerClass;
import lsfusion.server.logics.form.open.FormSelector;
import lsfusion.server.logics.form.open.ObjectSelector;
import lsfusion.server.logics.form.open.stat.ExportAction;
import lsfusion.server.logics.form.stat.FormSelectTop;
import lsfusion.server.logics.form.stat.StaticDataGenerator;
import lsfusion.server.logics.form.stat.struct.FormIntegrationType;
import lsfusion.server.logics.form.stat.struct.export.StaticExportData;
import lsfusion.server.logics.form.stat.struct.hierarchy.ExportData;
import lsfusion.server.logics.form.stat.struct.imports.plain.ImportPlainAction;
import lsfusion.server.logics.form.stat.struct.plain.PlainConstants;
import lsfusion.server.logics.form.struct.filter.ContextFilterSelector;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public abstract class ExportPlainAction<O extends ObjectSelector> extends ExportAction<O> {
    protected final ImMap<GroupObjectEntity, LP> exportFiles;

    private boolean useCaptionInsteadOfIntegrationSID;

    public ExportPlainAction(LocalizedString caption, FormSelector<O> form, ImList<O> objectsToSet, ImList<Boolean> nulls,
                             ImOrderSet<PropertyInterface> orderContextInterfaces, ImSet<ContextFilterSelector<PropertyInterface, O>> contextFilters,
                             FormIntegrationType staticType, ImMap<GroupObjectEntity, LP> exportFiles, FormSelectTop<ValueClass> selectTop, String defaultCharset, ValueClass charset, ValueClass... extraParams) {
        this(caption, form, objectsToSet, nulls, orderContextInterfaces, contextFilters, staticType, exportFiles, selectTop, defaultCharset, charset, false, extraParams);
    }

    public ExportPlainAction(LocalizedString caption, FormSelector<O> form, ImList<O> objectsToSet, ImList<Boolean> nulls,
                             ImOrderSet<PropertyInterface> orderContextInterfaces, ImSet<ContextFilterSelector<PropertyInterface, O>> contextFilters,
                             FormIntegrationType staticType, ImMap<GroupObjectEntity, LP> exportFiles, FormSelectTop<ValueClass> selectTop, String defaultCharset, ValueClass charset,
                             boolean useCaptionInsteadOfIntegrationSID, ValueClass... extraParams) {
        super(caption, form, objectsToSet, nulls, orderContextInterfaces, contextFilters, staticType, selectTop, defaultCharset, charset, extraParams);
        this.exportFiles = exportFiles;
        this.useCaptionInsteadOfIntegrationSID = useCaptionInsteadOfIntegrationSID;
    }

    @Override
    protected void export(ExecutionContext<ClassPropertyInterface> context, StaticExportData exportData, StaticDataGenerator.Hierarchy hierarchy, Function<GroupObjectEntity, GroupObjectEntity> mapGroups) throws IOException, SQLException, SQLHandledException {
        Map<GroupObjectEntity, RawFileData> files = new HashMap<>();

        exportGroupData(context, hierarchy.getRoot(), SetFact.EMPTY(), hierarchy, files, exportData, null);

        writeResult(context, files, mapGroups);
    }

    protected void writeResult(ExecutionContext<ClassPropertyInterface> context, Map<GroupObjectEntity, RawFileData> files, Function<GroupObjectEntity, GroupObjectEntity> mapGroups) throws SQLException, SQLHandledException {
        ImMap<GroupObjectEntity, LP> mapExportFiles = exportFiles.mapKeys(group -> group == GroupObjectEntity.NULL ? group : mapGroups.apply(group));
        for (Map.Entry<GroupObjectEntity, RawFileData> entry : files.entrySet()) {
            LP exportFile = mapExportFiles.get(entry.getKey() == null ? GroupObjectEntity.NULL : entry.getKey());
            if(exportFile != null)
                writeResult(exportFile, staticType, context, entry.getValue(), getCharset(context));
        }
    }

    protected abstract ExportPlainWriter getWriter(ExecutionContext<ClassPropertyInterface> context, ImOrderMap<String, Type> fieldTypes, boolean singleRow) throws IOException;

    protected void exportGroupData(ExecutionContext<ClassPropertyInterface> context, GroupObjectEntity currentGroup, ImSet<GroupObjectEntity> parentGroups, StaticDataGenerator.Hierarchy hierarchy, Map<GroupObjectEntity, RawFileData> files, final ExportData data, ImOrderSet<ImMap<ObjectEntity, Object>> parentRows) throws IOException {
        
        ImOrderSet<PropertyDrawEntity> childProperties = hierarchy.getProperties(currentGroup);

        ImOrderMap<String, Type> fieldTypes = MapFact.EMPTYORDER();
        ImSet<ObjectEntity> parentObjects = null;
        ImMap<ImMap<ObjectEntity, Object>, Integer> parentIndexes = null; // optimization, a lot faster then indexof
        if(!parentGroups.isEmpty()) {
            fieldTypes = MapFact.singletonOrder(PlainConstants.parentFieldName, IntegerClass.instance);
            parentObjects = GroupObjectEntity.getObjects(parentGroups);

            parentIndexes = parentRows.mapOrderValues((int i) -> i);
        }

        // index or key object access
        boolean isIndex = false;
        ImRevMap<ObjectEntity, String> mapFields = null;
        if(currentGroup != null) {
            isIndex = currentGroup.isIndex();

            if(!isIndex) {
                mapFields = ImportPlainAction.getFields(currentGroup);
                fieldTypes = fieldTypes.addOrderExcl(ImportPlainAction.getFieldTypes(currentGroup, mapFields));
            }
        }

        ImRevMap<String, PropertyDrawEntity> propertyNames = MapFact.EMPTYREV();
        for(PropertyDrawEntity property : childProperties) {
            int i = 0;
            String propertyName = null;
            while(propertyName == null || propertyNames.containsKey(propertyName)) {
                propertyName = (useCaptionInsteadOfIntegrationSID ? ThreadLocalContext.localize(property.getCaption()) : property.getIntegrationSID()) + (i > 0 ? ("_" + i) : "");
                i++;
            }
            propertyNames = propertyNames.addRevExcl(propertyName, property);
        }

        fieldTypes = fieldTypes.addOrderExcl(propertyNames.mapOrder(childProperties).mapOrderValues(new Function<PropertyDrawEntity, Type>() {
            public Type apply(PropertyDrawEntity property) {
                return data.getType(property);
            }
        }));

        ImOrderSet<ImMap<ObjectEntity, Object>> allRows = data.getRows(currentGroup);

        RawFileData resultFile;
        ExportPlainWriter exporter = getWriter(context, fieldTypes, currentGroup == null);
        try {
            exporter.writeCount(allRows.size());
            for (int i = 0, size = allRows.size(); i < size; i++) {
                final ImMap<ObjectEntity, Object> currentRow = allRows.get(i);

                ImMap<String, Object> fieldValues = propertyNames.mapValues(value -> data.getProperty(value, currentRow));

                if (!parentGroups.isEmpty()) fieldValues = fieldValues.addExcl(PlainConstants.parentFieldName, parentIndexes.get(currentRow.filterIncl(parentObjects)));

                if (currentGroup != null) if (!isIndex) fieldValues = fieldValues.addExcl(mapFields.crossJoin(currentRow));

                exporter.writeLine(fieldValues);
            }
        } finally {
            resultFile = exporter.release();
        }

        files.put(currentGroup, resultFile);

        if(currentGroup != null)
            parentGroups = parentGroups.addExcl(currentGroup);
        for(GroupObjectEntity childGroup : hierarchy.getDependencies(currentGroup))
            exportGroupData(context, childGroup, parentGroups, hierarchy, files, data, allRows);

    }

    @Override
    protected ImMap<Property, Boolean> aspectChangeExtProps(ImSet<Action<?>> recursiveAbstracts) {
        return getChangeProps(exportFiles.values().mapColValues(value -> ((LP<?>)value).property));
    }    
}
