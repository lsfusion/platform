package lsfusion.server.logics.form.stat.struct.hierarchy.xml;

import com.google.common.base.Throwables;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.server.data.type.Type;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.form.stat.struct.hierarchy.GroupObjectParseNode;
import lsfusion.server.logics.form.stat.struct.hierarchy.GroupParseNode;
import lsfusion.server.logics.form.stat.struct.hierarchy.Node;
import lsfusion.server.logics.form.stat.struct.hierarchy.PropertyGroupParseNode;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.jdom2.*;
import org.jdom2.input.SAXBuilder;
import org.jdom2.input.sax.XMLReaderJAXPFactory;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.jetbrains.annotations.NotNull;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static lsfusion.base.BaseUtils.nvl;

public class XMLNode implements Node<XMLNode> {
    public final Element element; // addContent, getChildren
    private final Element namespaceElement; // null during export; parallel element built from form EXTIDs during import
    private final String tag;

    public XMLNode(Element element, String tag) { // only in export
        this(element, null, tag);
    }

    public XMLNode(Element element, GroupParseNode parseNode) { // only in import
        this(element, parseNode.namespaceElement, null);
    }

    public XMLNode(Element element, Element namespaceElement, String tag) {
        this.element = element;
        this.namespaceElement = namespaceElement;
        this.tag = tag;
    }

    @Override
    public XMLNode getNode(String key, PropertyGroupParseNode parseNode) {
        Element childElement = getXMLChild(key);
        if(childElement == null)
            return null;
        // only in import
        return new XMLNode(childElement, parseNode);
    }

    private static String parseXMLNamespace(String fullNameAndNamespaces, Result<String> uri, Result<String> shortName, Result<List<Namespace>> extraNamespaces) {
        // Split main part and extra namespaces
        int firstSemicolon = fullNameAndNamespaces.indexOf(";");
        String fullName = firstSemicolon >= 0
                ? fullNameAndNamespaces.substring(0, firstSemicolon)
                : fullNameAndNamespaces;

        // Parse extra namespaces
        if (extraNamespaces != null) {
            List<Namespace> extras = new ArrayList<>();

            if (firstSemicolon >= 0) {
                String[] parts = fullNameAndNamespaces.substring(firstSemicolon + 1).split(";");

                for (String part : parts) {
                    int eqIndex = part.indexOf("=");
                    if (eqIndex > 0) {
                        String nsName = part.substring(0, eqIndex);
                        String nsUrl = part.substring(eqIndex + 1);
                        extras.add(Namespace.getNamespace(nsName, nsUrl));
                    }
                }
            }

            extraNamespaces.set(extras);
        }

        int nsIndex = fullName.lastIndexOf(":");
        if(nsIndex < 0) {
            shortName.set(fullName);
            return null;
        }

        shortName.set(fullName.substring(nsIndex + 1));
        int uriIndex = fullName.indexOf("=");
        if(uriIndex < 0) {
            String prefix = fullName.substring(0, nsIndex);
            if (Verifier.checkNamespacePrefix(prefix) != null) {
                uri.set(prefix);
                return "";
            }
            return prefix;
        }
        
        uri.set(fullName.substring(uriIndex + 1, nsIndex));
        return fullName.substring(0, uriIndex);
    }

    private static Namespace getXMLNamespace(Element element, Element namespaceElement, String fullName, Result<String> shortName, Result<List<Namespace>> extraNamespaces, boolean inheritNamespace, boolean importResolving) {
        Result<String> uri = new Result<>();
        String nsName = parseXMLNamespace(fullName, uri, shortName, extraNamespaces);

        if(nsName == null) {
            Namespace defaultNamespace;
            if (inheritNamespace) {
                // NO_NAMESPACE : the form declares none, so the document's one is taken
                if(namespaceElement != null && (defaultNamespace = getDefaultNamespace(namespaceElement)) != Namespace.NO_NAMESPACE)
                    return defaultNamespace;

                return getDefaultNamespace(element);
            }

            return Namespace.NO_NAMESPACE;
        }

        if(uri.result != null)
            return Namespace.getNamespace(nsName, uri.result);

        Namespace namespace;
        // Form structure (virtual element) takes priority over the incoming document element
        if(namespaceElement != null && (namespace = namespaceElement.getNamespace(nsName)) != null)
            return namespace;

        // fallback to the imported element (backward compatibility)
        if(element != null && (namespace = element.getNamespace(nsName)) != null)
            return namespace;

        if(nsName.equals("xmlns"))
            return null; //it's namespace declaration

        if(importResolving)
            return null;

        return Namespace.getNamespace(nsName, "http://www.w3.org/" + nsName);
    }

    // element.getNamespace("") asks the attributes too, and one with no prefix answers NO_NAMESPACE whatever the default namespace is
    private static Namespace getDefaultNamespace(Element element) {
        for(; element != null; element = element.getParentElement()) {
            if(element.getNamespacePrefix().isEmpty())
                return element.getNamespace();
            for(Namespace namespace : element.getAdditionalNamespaces())
                if(namespace.getPrefix().isEmpty())
                    return namespace;
        }
        return Namespace.NO_NAMESPACE;
    }

    @Override
    public boolean isUpDown() {
        return true; // we need this to resolve namespaces in element.getNamespace
    }

    // IMPORT
    private Namespace getXMLNamespace(String fullName, Result<String> shortName, boolean inheritNamespace) {
        return getXMLNamespace(element, namespaceElement, fullName, shortName, null, inheritNamespace, false);
    }

    // EXPORT + IMPORT RESOLVING
    public static Namespace addXMLNamespace(Element element, String fullName, Result<String> shortName, Result<List<Namespace>> extraNamespaces, boolean inheritNamespace, boolean importResolving) {
        return getXMLNamespace(element, null, fullName, shortName, extraNamespaces, inheritNamespace, importResolving);
    }

    public static Element createRootElement(String key, boolean importResolving) {
        return addElement(null, nvl(key, "export"), importResolving);
    }

    public static Element addElement(Element parentElement, String key, boolean importResolving) {
        Element childElement = createElement();
        addElement(parentElement, childElement, key, importResolving);
        return childElement;
    }

    public static void addElement(Element parentElement, Element childElement, String key, boolean importResolving) {
        Result<String> shortKey = new Result<>();
        Result<List<Namespace>> extraNamespaces = new Result<>();
        Namespace namespace = addXMLNamespace(parentElement, key, shortKey, extraNamespaces, parentElement != null, importResolving);
        childElement.setName(shortKey.result);
        if(!(importResolving && namespace == null))
            childElement.setNamespace(namespace);
        for(Namespace extraNamespace : extraNamespaces.result)
            childElement.addNamespaceDeclaration(extraNamespace);
        if(parentElement != null)
            parentElement.addContent(childElement);
    }

    public String getXMLAttributeValue(String key) {
        Result<String> shortKey = new Result<>();
        Namespace namespace = getXMLNamespace(key, shortKey, false); // attributes don't inherit tags namespaces
        return namespace != null ? element.getAttributeValue(shortKey.result, namespace) : element.getAttributeValue(shortKey.result);
    }

    public Element getXMLChild(String key) {
        Result<String> shortKey = new Result<>();
        Namespace namespace = getXMLNamespace(key, shortKey, true);
        return element.getChild(shortKey.result, namespace);
    }

    public List getXMLChildren(String key) {
        Result<String> shortKey = new Result<>();
        Namespace namespace = getXMLNamespace(key, shortKey, true);
        return element.getChildren(shortKey.result, namespace);
    }

    private static String getOutputFullText(Element content) {
        XMLOutputter outp = new XMLOutputter();
        outp.setFormat(Format.getRawFormat());
        StringWriter sw = new StringWriter();
        try {
            outp.output(content.getContent(), sw);
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
        return sw.getBuffer().toString();
    }
    // copy of getText, but without Text filter
    private static String getFullText(Element element) {
        for(int i=0,size=element.getContentSize();i<size;i++) // optimization
            if(!(element.getContent(i) instanceof Text))
                return getOutputFullText(element);
        return element.getText();
    }

    private static final String escapeInnerXMLPostfix = ":escapeInnerXML";

    // the postfix says how EXPORT writes the value, the file has the name without it
    private static String getPropertyName(String key) {
        return StringUtils.removeEnd(key, escapeInnerXMLPostfix);
    }

    @Override
    public Object getValue(String key, boolean attr, Type type) throws ParseException {
        key = getPropertyName(key);
        String stringValue;
        if(attr)
            stringValue = getXMLAttributeValue(key);
        else {
            if(key.equals("value"))
                stringValue = element.getText(); // array and objects will be ignored (see getText implementation)
            else if(key.equals("value:full")) {
                stringValue = getFullText(element);
            } else {
                Element childElement = getXMLChild(key);
                stringValue = childElement != null ? getFullText(childElement) : null; // array and objects will be ignored (see getText implementation)
            }
        }
        try {
            return type.parseXML(stringValue);
        } catch (ParseException e) {
            throw ParseException.propagateWithMessage(String.format(" (tag %s)", key), e);
        }
    }

    @Override
    public Iterable<Pair<Object, XMLNode>> getMap(String key, GroupObjectParseNode parseNode, boolean isIndex) {
        MList<Pair<Object, XMLNode>> mResult = ListFact.mList();
        if(isIndex) {
            List children = key.equals("value") || key.equals("value:full") ? element.getChildren() : getXMLChildren(key);
            // only in import
            for (int i = 0; i < children.size(); i++)
                mResult.add(new Pair<>(i, new XMLNode((Element) children.get(i), parseNode)));
        } else {
            Element child = getXMLChild(key);
            if(child != null)
                // only in import
                for(Object value : child.getChildren())
                    mResult.add(new Pair<>(((Element) value).getName(), new XMLNode((Element) value, parseNode)));
        }
        return mResult.immutableList();
    }

    public XMLNode createNode() {
        return new XMLNode(createElement(), (String)null);
    }

    @NotNull
    private static Element createElement() {
        return new Element("dumb");
    }

    public void addXMLAttributeValue(Element element, String key, String stringValue) {
        if(key.toLowerCase().startsWith("xmlns")) {
            String nsName = "";
            int nsIndex = key.indexOf(":");
            if(nsIndex >= 0)
                nsName = key.substring(nsIndex + 1);

            Namespace namespace = Namespace.getNamespace(nsName, stringValue);
            element.addNamespaceDeclaration(namespace);
        } else {
            Result<String> shortKey = new Result<>();
            Namespace namespace = addXMLNamespace(element, key, shortKey, null, false, false);
            element.setAttribute(shortKey.result, stringValue, namespace);
        }
    }

    private static void addXMLChild(Element element, String key, List<Content> content) {
        if(key.equals("value") || key.equals("value:full")) {
            element.addContent(content);
        } else {
            addElement(element, key, false).addContent(content);
        }
    }

    // the JDK's own XML parser, with its limits on entity expansions
    private static final String JDK_SAX_PARSER_FACTORY = "com.sun.org.apache.xerces.internal.jaxp.SAXParserFactoryImpl";

    // a parsed document is read on its own: an external DTD or entity resolves to nothing, entity expansions are limited
    public static SAXBuilder createSecureSAXBuilder() {
        SAXBuilder builder = new SAXBuilder(new XMLReaderJAXPFactory(JDK_SAX_PARSER_FACTORY, ClassLoader.getSystemClassLoader(), false));
        builder.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
        builder.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        builder.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        return builder;
    }

    //check if it's XML inside
    private static List<Content> parseObject(String str, boolean escapeInnerXML) {
        if (!escapeInnerXML && str.contains("<") && str.contains("/") && str.contains(">")) {
            try {
                List<Content> children = new ArrayList<>(createSecureSAXBuilder().build(IOUtils.toInputStream("<wrap>" + str + "</wrap>")).getRootElement().getContent());
                children.forEach(Content::detach);
                return children;
            } catch (JDOMException | IOException ignored) {
            }
        }
        return Collections.singletonList(new Text(str));
    }

    // because of the difference between edge and node-based approaches we have to set name while adding edges 
    private static void addXMLChild(Element element, String key, Element childElement) {
        addElement(element, childElement, key, false);
    }

    public void addNode(XMLNode node, String key, XMLNode childNode) {
        addXMLChild(node.element, key, childNode.element);
    }

    public void removeNode(XMLNode node, XMLNode childNode) {
        assert isUpDown();
        node.element.removeContent(childNode.element);
    }

    public void addValue(XMLNode node, String key, boolean attr, Object value, Type type) {
        boolean escapeInnerXML = key.endsWith(escapeInnerXMLPostfix);
        key = getPropertyName(key);

        String stringValue = value == null ? "" : type.formatXML(value);
        if(attr) {
            addXMLAttributeValue(node.element, key, stringValue);
        } else {
            addXMLChild(node.element, key, parseObject(stringValue, escapeInnerXML));
        }
    }

    public boolean addMap(XMLNode node, String key, boolean isIndex, Iterable<Pair<Pair<Object, DataClass>, XMLNode>> map) {
        boolean isNotEmpty = false;
        if(isIndex) {
            for(Pair<Pair<Object, DataClass>, XMLNode> value : map) {
                isNotEmpty = true;
                addXMLChild(node.element, tag != null ? tag : key, value.second.element);
            }
        } else {
            isNotEmpty = true;
            Element addElement = new Element(tag != null ? tag : key);
            for(Pair<Pair<Object, DataClass>, XMLNode> value : map) { // we don't support namespaces in getMap, so won't support it here
                value.second.element.setName(value.first.second.formatXML(value.first.first));
                addElement.addContent(value.second.element);
            }
            node.element.addContent(addElement); // need to support namespaces, but it is not used for now
        }
        return isNotEmpty;
    }
}
