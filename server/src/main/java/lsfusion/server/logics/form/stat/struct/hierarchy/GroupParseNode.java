package lsfusion.server.logics.form.stat.struct.hierarchy;

import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.server.data.expr.formula.JSONBuildFormulaImpl;
import lsfusion.server.logics.form.stat.struct.export.hierarchy.json.FormPropertyDataInterface;
import lsfusion.server.logics.form.stat.struct.imports.hierarchy.ImportHierarchicalIterator;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.property.PropertyFact;
import lsfusion.server.logics.property.implement.PropertyMapImplement;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import org.jdom2.Element;

public abstract class GroupParseNode implements ParseNode {
    public final ImOrderSet<ChildParseNode> children;

    public volatile Element namespaceElement; // filled synchronized only for IMPORT XML, but checked without the lock

    public GroupParseNode(ImOrderSet<ChildParseNode> children) {
        this.children = children;
    }

    protected <T extends Node<T>> void importChildrenNodes(T node, ImMap<ObjectEntity, Object> upValues, ImportData importData, ImportHierarchicalIterator iterator){
        for (ParseNode child : children) {
            child.importNode(node, upValues, importData, iterator);
        }
    }
    protected <T extends Node<T>> boolean exportChildrenNodes(T node, ImMap<ObjectEntity, Object> upValues, ExportData importData) {
        boolean hasNotEmptyChild = false;
        for(ParseNode child : children) {
            hasNotEmptyChild = child.exportNode(node, upValues, importData) || hasNotEmptyChild;
        }
        return hasNotEmptyChild;
    }

    // the row of an object group : its children, if the conditions of the group are met
    protected <X extends PropertyInterface, P extends PropertyInterface> PropertyMapImplement<?, X> getRowJSONProperty(GroupObjectEntity group, FormPropertyDataInterface<P> form, ImRevMap<P, X> mapValues, ImRevMap<ObjectEntity, X> mapObjects, boolean returnString) {
        return PropertyFact.createAnd(getChildrenJSONProperties(form, mapValues, mapObjects, true, returnString), form.getWhere(group, mapValues, mapObjects));
    }

    public <X extends PropertyInterface, P extends PropertyInterface> PropertyMapImplement<?, X> getChildrenJSONProperties(FormPropertyDataInterface<P> form, ImRevMap<P, X> mapValues, ImRevMap<ObjectEntity, X> mapObjects, boolean convertValue, boolean returnString) {
        ImList<PropertyMapImplement<?, X>> values = children.mapListValues((ChildParseNode child) -> child.getJSONProperty(form, mapValues, mapObjects, returnString));
        if(convertValue && children.size() == 1 && children.single().getKey().equals("value")) // value unwrapping
            return values.single();

        return PropertyFact.createFormulaUnion(new JSONBuildFormulaImpl(children.mapListValues(ChildParseNode::getKey), returnString), values);
    }
}
