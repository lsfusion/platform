package lsfusion.server.logics.form.stat.struct.hierarchy;

import com.google.common.base.Throwables;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImRevMap;
import lsfusion.server.data.expr.formula.FieldShowIf;
import lsfusion.server.data.expr.formula.JSONBuildValueFormulaImpl;
import lsfusion.server.data.expr.formula.JSONField;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.form.stat.struct.export.hierarchy.json.FormPropertyDataInterface;
import lsfusion.server.logics.form.stat.struct.imports.hierarchy.ImportHierarchicalIterator;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyReaderEntity;
import lsfusion.server.logics.property.PropertyFact;
import lsfusion.server.logics.property.implement.PropertyMapImplement;
import lsfusion.server.logics.property.oraction.PropertyInterface;

public class PropertyParseNode implements ChildParseNode {
    private final PropertyDrawEntity<?, ?> property;
    private final boolean isExclusive;

    public PropertyParseNode(PropertyDrawEntity<?, ?> property, boolean isExclusive) {
        this.property = property;
        this.isExclusive = isExclusive;
    }

    public String getKey() {
        return property.getIntegrationSID();
    }

    @Override
    public JSONField getField() {
        PropertyReaderEntity showIfProp = property.getShowIfProp();
        FieldShowIf fieldShowIf = showIfProp != null ? FieldShowIf.SHOWIF : property.isExtNull() ? FieldShowIf.EXTNULL : null;
        return new JSONField(getKey(), fieldShowIf);
    }

    @Override
    public PropertyMapImplement getShowIfProperty(ImRevMap mapObjects) {
        PropertyReaderEntity showIfProp = property.getShowIfProp();
        return showIfProp != null ? showIfProp.getReaderProperty().getImplement(mapObjects) : null;
    }

    public boolean isAttr() {
        return property.isAttr();
    }

    public <T extends Node<T>> void importNode(T node, ImMap<ObjectEntity, Object> upValues, ImportData importData, ImportHierarchicalIterator iterator) {
        Object propertyValue;
        try {
            propertyValue = node.getValue(getKey(), property.isAttr(), property.getImportType());
        } catch (ParseException e) {
            throw Throwables.propagate(e);
        }
        importData.addProperty(property, upValues, propertyValue, isExclusive);
    }
    
    public <T extends Node<T>> boolean exportNode(T node, ImMap<ObjectEntity, Object> upValues, ExportData exportData) {
        Object value = exportData.getProperty(property, upValues);
        PropertyReaderEntity showIfProp = property.getShowIfProp();
        if (showIfProp != null ? exportData.getProperty(showIfProp, upValues) != null : (value != null || (property.isExtNull() && exportData.hasProperty(property, upValues)))) {
            node.addValue(node, getKey(), property.isAttr(), value, exportData.getType(property));
            return true;
        }
        return false;
    }

    @Override
    public <X extends PropertyInterface, P extends PropertyInterface> PropertyMapImplement<?, X> getJSONProperty(FormPropertyDataInterface<P> form, ImRevMap<P, X> mapValues, ImRevMap<ObjectEntity, X> mapObjects, boolean returnString) {
        PropertyMapImplement<?, X> value = property.getReaderProperty().getImplement(mapObjects);
        return PropertyFact.createFormulaJoin(new JSONBuildValueFormulaImpl(returnString), ListFact.singleton(value));
    }
}
