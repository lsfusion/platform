package lsfusion.server.physics.admin.mcp;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptedElement;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.metacode.MetaCodeFragment;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.user.AbstractCustomClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.group.Group;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.navigator.NavigatorElement;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import lsfusion.server.physics.dev.id.name.CanonicalNameUtils;
import lsfusion.server.physics.exec.db.table.ImplementTable;
import org.json.JSONObject;

/**
 * An element of the logics as the find elements tool sees it: what the search asks of it - its names, its module, its
 * classes - and what the answer tells of it. A kind for each kind of elements the logics keeps.
 */
abstract class MCPElement<T> {

    // in the order of the answer
    enum Type {
        MODULE("module"), CLASS("class"), PROPERTY("property"), ACTION("action"), FORM("form"),
        NAVIGATOR_ELEMENT("navigatorElement"), WINDOW("window"), GROUP("group"), TABLE("table"), METACODE("metacode"),
        EVENT("event"), CALCULATED_EVENT("calculatedEvent"), CONSTRAINT("constraint"), INDEX("index"),
        EXTENSION("extension"), NAVIGATOR("navigator");

        final String name;

        Type(String name) {
            this.name = name;
        }
    }

    final Type type;
    // what the logics keeps of the element : a property's or an action's own object, not the one a name is resolved to
    final T object;
    // the module that declares the element, and the file of that module's code : each where there is one
    final String module;
    final String path;

    protected MCPElement(Type type, T object, String module, String path) {
        this.type = type;
        this.object = object;
        this.module = module;
        this.path = path;
    }

    protected MCPElement(Type type, T object, LogicsModule module) {
        this(type, object, module.getName(), ((ScriptingLogicsModule) module).getPath()); // every module is a scripted one
    }

    // the module is that of the element's statement
    protected MCPElement(Type type, T object, DebugInfo.DebugPoint point) {
        this(type, object, point != null ? point.moduleName : null, point != null ? point.path : null);
    }

    // with the namespace; a property's and an action's with the signature too. None of a statement that declares no
    // element by a name
    abstract String getCanonicalName();

    // the element's own
    String getName() {
        return CanonicalNameUtils.getName(getCanonicalName());
    }

    // where its statement starts in the module's code, and the text of that statement
    DebugInfo.DebugPoint getDebugPoint() {
        return null;
    }

    String getCode() {
        return null;
    }

    // what its declaration gives for the user to read, in the language of the server : a call has no user's language of
    // its own
    String getCaption() {
        return null;
    }

    protected static String getCaption(LocalizedString caption) {
        return BaseUtils.nullEmpty(ThreadLocalContext.localize(caption));
    }

    // what takes an object : the classes of the element's parameters, of its objects, of its keys; a class that is not
    // known is null
    ImList<ResolveClassSet> getClasses() {
        return ListFact.EMPTY();
    }

    // an item of the answer, with the code cut to codeSymbols : what the element has not, it is left without (as
    // JSONObject.put leaves out a null)
    JSONObject toJSON(int codeSymbols) {
        String code = codeSymbols > 0 ? getCode() : null;
        if (code != null && code.length() > codeSymbols)
            code = code.substring(0, codeSymbols) + "…";
        DebugInfo.DebugPoint point = getDebugPoint();
        return new JSONObject().put("type", type.name).put("name", getCanonicalName()).put("caption", getCaption()).put("module", module).put("path", path)
                .put("location", point != null ? point.toString() : null).put("code", code); // a position as the platform writes it in its messages
    }

    static class ModuleElement extends MCPElement<LogicsModule> {

        ModuleElement(LogicsModule module) {
            super(Type.MODULE, module, module);
        }

        String getCanonicalName() {
            return module;
        }

        String getName() {
            return module;
        }

        JSONObject toJSON(int codeSymbols) {
            JSONObject item = super.toJSON(codeSymbols).put("namespace", object.getNamespace());
            item.remove("module"); // it is the module
            return item;
        }
    }

    // an element a statement declares by a name : the logics keeps that statement with it. One the platform's own code
    // makes has none
    abstract static class DeclaredElement<T extends ScriptedElement> extends MCPElement<T> {

        protected DeclaredElement(Type type, T object, LogicsModule module) {
            super(type, object, module);
        }

        // the navigator is one for the logics : the module of an element of it, and of a window, is that of its statement
        protected DeclaredElement(Type type, T object) {
            super(type, object, object.getDebugPoint());
        }

        String getCanonicalName() {
            return object.getCanonicalName();
        }

        DebugInfo.DebugPoint getDebugPoint() {
            return object.getDebugPoint();
        }

        String getCode() {
            return object.getScript();
        }
    }

    static class ClassElement extends DeclaredElement<CustomClass> {

        ClassElement(CustomClass cls, LogicsModule module) {
            super(Type.CLASS, cls, module);
        }

        String getCaption() {
            return getCaption(object.caption);
        }

        ImList<ResolveClassSet> getClasses() {
            return ListFact.singleton(object.getResolveSet());
        }

        JSONObject toJSON(int codeSymbols) {
            JSONObject item = super.toJSON(codeSymbols).put("parents", ListFact.toList(object.getParentsListIt()).mapListValues(CustomClass::getCanonicalName).toJavaList());
            if (object instanceof AbstractCustomClass)
                item.put("abstract", true);
            return item;
        }
    }

    // a property or an action
    static class ActionOrPropertyElement extends DeclaredElement<ActionOrProperty<?>> {
        private final LAP<?, ?> lap;
        private final LogicsModule logicsModule;

        ActionOrPropertyElement(LAP<?, ?> lap, LogicsModule module) {
            super(lap instanceof LA ? Type.ACTION : Type.PROPERTY, lap.getActionOrProperty(), module);
            this.lap = lap;
            this.logicsModule = module;
        }

        String getName() {
            return object.getName();
        }

        String getCaption() {
            return getCaption(object.caption);
        }

        ImList<ResolveClassSet> getClasses() {
            return ListFact.fromJavaList(logicsModule.getParamClasses(lap));
        }
    }

    static class FormElement extends DeclaredElement<FormEntity> {

        FormElement(FormEntity form, LogicsModule module) {
            super(Type.FORM, form, module);
        }

        String getCaption() {
            return getCaption(object.getCaption());
        }

        ImList<ResolveClassSet> getClasses() {
            return object.getObjects().toList().mapListValues((ObjectEntity objectEntity) -> objectEntity.baseClass != null ? objectEntity.baseClass.getResolveSet() : null);
        }
    }

    static class NavigatorElementElement extends DeclaredElement<NavigatorElement> {

        NavigatorElementElement(NavigatorElement element) {
            super(Type.NAVIGATOR_ELEMENT, element);
        }

        String getCaption() {
            return BaseUtils.nullEmpty(object.getCaption());
        }
    }

    static class WindowElement extends DeclaredElement<AbstractWindow> {

        WindowElement(AbstractWindow window) {
            super(Type.WINDOW, window);
        }

        String getCaption() {
            return getCaption(object.caption);
        }
    }

    static class GroupElement extends DeclaredElement<Group> {

        GroupElement(Group group, LogicsModule module) {
            super(Type.GROUP, group, module);
        }

        String getCaption() {
            return getCaption(object.caption);
        }
    }

    static class TableElement extends DeclaredElement<ImplementTable> {

        TableElement(ImplementTable table, LogicsModule module) {
            super(Type.TABLE, table, module);
        }

        ImList<ResolveClassSet> getClasses() {
            return object.getMapFields().values().toList().mapListValues(ValueClass::getResolveSet);
        }
    }

    // its text is its body
    static class MetaCodeElement extends DeclaredElement<MetaCodeFragment> {

        MetaCodeElement(MetaCodeFragment metaCode, LogicsModule module) {
            super(Type.METACODE, metaCode, module);
        }

        JSONObject toJSON(int codeSymbols) {
            return super.toJSON(codeSymbols).put("params", object.getParameters());
        }
    }

    // a statement that declares no element by a name : an event, a calculated event, a constraint, an index, one that
    // extends an element another statement declares, a NAVIGATOR one
    static class StatementElement extends MCPElement<ScriptedStatement> {
        // what an extension extends : none of the other kinds, nor of an extension of what the search does not find
        private final MCPElement<?> extendedElement;

        StatementElement(ScriptedStatement statement, LogicsModule module, MCPElement<?> extendedElement) {
            super(getType(statement.type), statement, module);
            this.extendedElement = extendedElement;
        }

        private static Type getType(ScriptedStatement.Type type) {
            switch (type) {
                case EVENT:
                    return Type.EVENT;
                case CALCULATED_EVENT:
                    return Type.CALCULATED_EVENT;
                case CONSTRAINT:
                    return Type.CONSTRAINT;
                case INDEX:
                    return Type.INDEX;
                case EXTEND:
                    return Type.EXTENSION;
                case NAVIGATOR:
                    return Type.NAVIGATOR;
            }
            throw new UnsupportedOperationException();
        }

        String getCanonicalName() {
            return null;
        }

        String getName() {
            return null;
        }

        DebugInfo.DebugPoint getDebugPoint() {
            return object.debugPoint;
        }

        String getCode() {
            return object.script;
        }

        // of the parameters of the properties and the actions it is made of, and those of what it extends
        ImList<ResolveClassSet> getClasses() {
            MList<ResolveClassSet> mClasses = ListFact.mList();
            for (ActionOrProperty<?> use : object.uses)
                for (ValueClass paramClass : use.getInterfaceClasses(ClassType.signaturePolicy).valueIt())
                    mClasses.add(paramClass != null ? paramClass.getResolveSet() : null);
            if (extendedElement != null)
                mClasses.addAll(extendedElement.getClasses());
            return mClasses.immutableList();
        }

        // the element it extends as `relatedElements` takes one
        JSONObject toJSON(int codeSymbols) {
            return super.toJSON(codeSymbols).put("extends", extendedElement != null ? extendedElement.type.name + ":" + extendedElement.getCanonicalName() : null);
        }
    }
}
