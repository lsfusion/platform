package lsfusion.server.logics.form.stat.struct.imports.hierarchy.xml;

import com.google.common.base.Throwables;
import lsfusion.base.file.RawFileData;
import lsfusion.server.logics.form.stat.struct.export.hierarchy.xml.ExportXMLAction;
import lsfusion.server.logics.form.stat.struct.hierarchy.ChildParseNode;
import lsfusion.server.logics.form.stat.struct.hierarchy.FormParseNode;
import lsfusion.server.logics.form.stat.struct.hierarchy.GroupParseNode;
import lsfusion.server.logics.form.stat.struct.hierarchy.xml.XMLNode;
import lsfusion.server.logics.form.stat.struct.imports.hierarchy.ImportHierarchicalAction;
import lsfusion.server.logics.form.struct.FormEntity;
import org.apache.commons.io.input.BOMInputStream;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.input.SAXBuilder;

import java.io.IOException;
import java.io.InputStreamReader;

public class ImportXMLAction extends ImportHierarchicalAction<XMLNode> {

    public ImportXMLAction(int paramsCount, FormEntity formEntity, boolean hasRoot, boolean hasWhere, boolean hasCharset) {
        super(paramsCount, formEntity, null, hasRoot, hasWhere, hasCharset);
    }

    private void fillNamespaceElements(Element element, GroupParseNode groupParseNode) {
        for(ChildParseNode child : groupParseNode.children)
            if(child instanceof GroupParseNode)
                fillNamespaceElements(XMLNode.addElement(element, child.getKey(), true), (GroupParseNode) child);
        groupParseNode.namespaceElement = element; // after the children's : getRootNode checks the form's one without the lock
    }

    @Override
    public XMLNode getRootNode(RawFileData fileData, String root, String charset, FormParseNode formParseNode) {
        try {
            if(formParseNode.namespaceElement == null)
                synchronized (formParseNode) {
                    if(formParseNode.namespaceElement == null) // double check
                        // not from root: the node is shared by all the imports of the form, and root only says where to read this file from
                        fillNamespaceElements(ExportXMLAction.createRootElement(null, formEntity, true), formParseNode);
                }
            return new XMLNode(findRootNode(fileData, root, charset), formParseNode);
        } catch (JDOMException | IOException e) {
            throw Throwables.propagate(e);
        }
    }

    public static Element findRootNode(RawFileData file, String root, String charset) throws JDOMException, IOException {
        //if charset is not provided, it's getting from xml header (<?xml version="1.0" encoding="utf-8"?>)
        SAXBuilder builder = XMLNode.createSecureSAXBuilder();
        Document doc = charset != null ? builder.build(new InputStreamReader(new BOMInputStream(file.getInputStream()), charset)) : builder.build(file.getInputStream());
        Element rootNode = findRootNode(doc.getRootElement(), root);
        if(rootNode == null)
            throw new RuntimeException(String.format("Import XML error: root node %s not found", root));
        return rootNode;
    }

    private static Element findRootNode(Element rootNode, String root) {
        if (root == null || rootNode.getName().equals(root))
            return rootNode;
        for (Object child : rootNode.getChildren()) {
            Element found = findRootNode((Element) child, root);
            if (found != null)
                return found;
        }
        return null;
    }
}