package lsfusion.server.physics.admin.mcp;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.col.interfaces.mutable.MSet;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.interop.action.ServerResponse;
import lsfusion.server.base.caches.IdentityLazy;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptedElement;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.StatementParts;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.metacode.MetaCodeCall;
import lsfusion.server.language.metacode.MetaCodeFragment;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.change.AddObjectAction;
import lsfusion.server.logics.action.change.ChangeClassAction;
import lsfusion.server.logics.action.change.SetAction;
import lsfusion.server.logics.action.flow.ForAction;
import lsfusion.server.logics.action.flow.JoinAction;
import lsfusion.server.logics.action.flow.NewThreadAction;
import lsfusion.server.logics.action.implement.ActionMapImplement;
import lsfusion.server.logics.action.session.changed.OldProperty;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.user.AbstractCustomClass;
import lsfusion.server.logics.classes.user.BaseClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.form.interactive.action.FormAddress;
import lsfusion.server.logics.form.interactive.action.change.ActionObjectSelector;
import lsfusion.server.logics.form.interactive.action.expand.ExpandCollapseContainerAction;
import lsfusion.server.logics.form.interactive.action.expand.ExpandCollapseGroupObjectAction;
import lsfusion.server.logics.form.interactive.action.focus.ActivateAction;
import lsfusion.server.logics.form.interactive.action.focus.FocusAction;
import lsfusion.server.logics.form.interactive.action.focus.IsActiveFormAction;
import lsfusion.server.logics.form.interactive.action.input.InputAction;
import lsfusion.server.logics.form.interactive.action.lifecycle.CloseFormAction;
import lsfusion.server.logics.form.interactive.action.seek.SeekGroupObjectAction;
import lsfusion.server.logics.form.interactive.action.seek.SeekObjectAction;
import lsfusion.server.logics.form.interactive.action.userevent.FilterGroupAction;
import lsfusion.server.logics.form.interactive.action.userevent.FilterPropertyAction;
import lsfusion.server.logics.form.interactive.action.userevent.ReadFilterGroupsAction;
import lsfusion.server.logics.form.interactive.action.userevent.ReadFiltersPropertyAction;
import lsfusion.server.logics.form.interactive.action.userevent.ReadUserEventsAction;
import lsfusion.server.logics.form.interactive.action.userevent.UserEventAction;
import lsfusion.server.logics.form.interactive.dialogedit.ClassFormSelector;
import lsfusion.server.logics.form.open.FormAction;
import lsfusion.server.logics.form.open.FormSelector;
import lsfusion.server.logics.form.open.stat.ImportAction;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
import lsfusion.server.logics.form.struct.filter.FilterEntity;
import lsfusion.server.logics.form.struct.filter.RegularFilterEntity;
import lsfusion.server.logics.form.struct.filter.RegularFilterGroupEntity;
import lsfusion.server.logics.form.struct.group.AbstractNode;
import lsfusion.server.logics.form.struct.group.Group;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.order.OrderEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.logics.navigator.NavigatorAction;
import lsfusion.server.logics.navigator.NavigatorElement;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.IsClassProperty;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.classes.user.ObjectClassProperty;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.value.ValueProperty;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import lsfusion.server.physics.dev.id.name.CanonicalNameUtils;
import lsfusion.server.physics.dev.id.name.PropertyCanonicalNameUtils;
import lsfusion.server.physics.exec.db.table.ImplementTable;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.BitSet;

/**
 * An element of the logics as the find elements tool sees it: what the search asks of it - its names, its module, its
 * classes, what it uses - and what the answer tells of it. A kind for each kind of elements the logics keeps.
 */
abstract class MCPElement<T> {

    // in the order of the answer
    enum Type {
        MODULE("module"), CLASS("class"),
        // its name, its caption and its signature tell what it is
        PROPERTY("property", cut(0, "propertyExpressionOrNot", "propertyOptions")),
        ACTION("action", cut(0, "listActionDefinitionBody", "actionOptions")),
        FORM("form", cut(0, "componentStatementBody", "formObjectOptions", "formGroupObjectOptions", "formPropertyOptionsList",
                "imageOption", "localAsyncDeclaration", "formHintsList", "dialogFormDeclaration", "editFormDeclaration", "reportFilesDeclaration",
                "reportDeclaration", "formExtIDDeclaration", "formFiltersList", "filterGroupDeclaration", "userFiltersDeclaration", "formOrderByList",
                "formPivotOptionsDeclaration", "formEventsList", "propertyExpressionOrNot", "listActionDefinitionBody").addExcl(cut(120, "formPropertiesList"))),
        NAVIGATOR_ELEMENT("navigatorElement"), WINDOW("window", cut(0, "windowOptions")),
        GROUP("group"), TABLE("table"), METACODE("metacode", cut(0, "statements")),
        // its condition and its action are what it is
        EVENT("event", cut(120, "propertyExpressionOrNot", "topContextDependentActionDefinitionBody").addExcl(cut(0, "baseEventPE", "baseEventNotPE"))),
        CALCULATED_EVENT("calculatedEvent", cut(120, "propertyExpressionOrNot")),
        CONSTRAINT("constraint", cut(120, "propertyExpressionOrNot").addExcl(cut(0, "baseEventPE", "nonEmptyPropertyUsageList"))),
        INDEX("index"), NAVIGATOR("navigator", cut(0, "navigatorElementOptions", "navigatorSchedulerStatement"));

        final String name;
        // the parts the short code of an element is without : the rules of the grammar that read them, each with how many
        // symbols of the start of a part stay. The table follows that of the IDE plugin's tool (LSFMCPDeclaration.ElementType).
        // The text of a module and of a navigator element is no statement, so StatementParts finds no parts of it
        final ImMap<String, Integer> shortCodeRules;

        Type(String name) {
            this(name, MapFact.EMPTY());
        }

        Type(String name, ImMap<String, Integer> shortCodeRules) {
            this.name = name;
            this.shortCodeRules = shortCodeRules;
        }

        private static ImMap<String, Integer> cut(int start, String... rules) {
            return SetFact.toExclSet(rules).toMap(start);
        }

        // of the name, written in any case; null - of none
        static Type get(String name) {
            for (Type type : values())
                if (type.name.equalsIgnoreCase(name))
                    return type;
            return null;
        }
    }

    final Type type;
    // what the logics keeps of the element : a property's or an action's own object, not the one a name is resolved to
    final T object;
    // the module that declares the element, where there is one
    final String module;

    protected MCPElement(Type type, T object, String module) {
        this.type = type;
        this.object = object;
        this.module = module;
    }

    protected MCPElement(Type type, T object, LogicsModule module) {
        this(type, object, module.getName());
    }

    // the module is that of the element's statement
    protected MCPElement(Type type, T object, DebugInfo.DebugPoint point) {
        this(type, object, point != null ? point.moduleName : null);
    }

    // with the namespace; a property's and an action's with the signature too. None of a statement that declares no
    // element by a name
    abstract String getCanonicalName();

    // the element's own : what its canonical name has after the namespace. Cut here, not asked of the platform, whose
    // readers of a name check both its parts by a regex at every call - and a search asks every element of the logics
    String getName() {
        String canonicalName = getCanonicalName();
        return canonicalName.substring(canonicalName.indexOf(CanonicalNameUtils.DELIMITER) + 1);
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

    // what the element uses, as the logics keeps it : the objects of other elements, and the properties and the actions
    // of no name that stand between it and them - what its kind tells, and the metacodes whose calls generate its
    // statements : its own, and those that extend it, of whatever module
    final ImSet<Object> getUses() {
        MSet<Object> mUses = SetFact.mSet();
        addUses(mUses);
        addMetaCodes(mUses, getDebugPoint());
        for (ScriptedStatement extension : getExtensions())
            addMetaCodes(mUses, extension.debugPoint);
        return mUses.immutable();
    }

    void addUses(MSet<Object> mUses) {
    }

    // ... of those that are : a parameter of no class, an element of the navigator with no form give none
    protected static void addUse(MSet<Object> mUses, Object use) {
        if (use != null)
            mUses.add(use);
    }

    // the group a property, an action or a group is in, but for the one that takes what names no group
    protected static void addGroup(MSet<Object> mUses, AbstractNode node) {
        Group group = node.getParent();
        if (group != ThreadLocalContext.getBaseLM().privateGroup)
            addUse(mUses, group);
    }

    protected static void addUses(MSet<Object> mUses, Iterable<?> uses) {
        for (Object use : uses)
            addUse(mUses, use);
    }

    protected static ImSet<Object> getUses(Iterable<?> objects) {
        MSet<Object> mUses = SetFact.mSet();
        addUses(mUses, objects);
        return mUses.immutable();
    }

    // ... a property - what it is computed from; an action - what it reads, changes, calls and opens itself : what the
    // actions it calls use is reached through them
    static ImSet<Object> getUses(ActionOrProperty<?> actionOrProperty) {
        MSet<Object> mUses = SetFact.mSet();
        if (actionOrProperty instanceof Property) {
            mUses.addAll(((Property<?>) actionOrProperty).getDepends(false)); // without the calculated events, which are elements of their own
            // a previous value depends on nothing for the platform - a change of the property does not change it -, but
            // it is the property's
            if (actionOrProperty instanceof OldProperty)
                mUses.add(((OldProperty<?>) actionOrProperty).property);
            // a class its code names, beside those of its signature : the class an object is checked to be of, the
            // class of a static object
            if (actionOrProperty instanceof IsClassProperty)
                mUses.add(((IsClassProperty) actionOrProperty).getInterfaceClass());
            if (actionOrProperty instanceof ValueProperty)
                mUses.add(((ValueProperty) actionOrProperty).staticClass);
        } else {
            Action<?> action = (Action<?>) actionOrProperty;
            mUses.addAll(action.getDependActions());
            for (ActionMapImplement<?, ?> aspect : BaseUtils.<ActionMapImplement<?, ?>>mergeIterables(action.getBeforeAspects(), action.getAfterAspects()))
                mUses.add(aspect.action);
            // what a form it prints, exports or imports to has is reached through the form
            FormEntity form = getForm(action);
            if (form != null)
                mUses.add(form);
            else
                mUses.addAll(action.getDependProps());
            // an action that changes the class of objects - NEW, DELETE, CHANGECLASS - changes the properties that tell
            // their class, of every class an object of it can be of : the class it names is counted below, the others
            // are none of its code
            // An action that has others in it changes what they change, and is asked only for the property it writes their
            // value to; INPUT has those of its options, and does not count what they change
            Property<?> written = getWrittenProperty(action);
            if (written != null)
                mUses.add(written);
            else if (action.getDependActions().isEmpty() && !(form != null && action instanceof ImportAction) || action instanceof InputAction) {
                for (Property<?> changed : action.getChangeProps())
                    if (!(changed instanceof IsClassProperty || changed instanceof ObjectClassProperty))
                        mUses.add(changed);
            }
            // the form it asks about or takes among the open ones - whether it is the active one, the one to activate,
            // those to close -, if its code names one
            if (action instanceof IsActiveFormAction)
                mUses.add(((IsActiveFormAction) action).requestedForm);
            FormAddress address = action instanceof ActivateAction ? ((ActivateAction) action).address : action instanceof CloseFormAction ? ((CloseFormAction) action).address : null;
            if (address != null && address.form != null)
                mUses.add(address.form);
            // the part of a form its code names : the form of the part is the walk's to tell (MCPElements.getPartForms)
            addUse(mUses, getFormPart(action));
            // ... the class it gives a new object - by itself, or before what it does with the object (NEW with a
            // body is a FOR that adds it) -, or an object whose class it changes
            if (action instanceof AddObjectAction)
                mUses.add(((AddObjectAction<?, ?>) action).valueClass);
            if (action instanceof ForAction)
                addUse(mUses, ((ForAction<?>) action).addClass);
            if (action instanceof ChangeClassAction)
                mUses.add(((ChangeClassAction<?, ?>) action).valueClass);
        }
        return mUses.immutable();
    }

    // the property an action writes to as its code gives it, also a computed one, the data of which is what changes : the one
    // it assigns (<-), the one for the value of the action it calls (TO)
    private static Property<?> getWrittenProperty(Action<?> action) {
        if (action instanceof SetAction)
            return ((SetAction<?, ?, ?>) action).writeTo.property;
        if (action instanceof JoinAction && ((JoinAction<?>) action).result != null)
            return ((JoinAction<?>) action).result.property;
        if (action instanceof NewThreadAction && ((NewThreadAction) action).getResultTarget() != null)
            return ((NewThreadAction) action).getResultTarget().toProp.property;
        return null;
    }

    // the form an action opens or imports to, the one its code names - what EXPORT FROM makes has no name -; of a class - of
    // its objects' dialog, of their editing - the one the code sets for the class : the form of the class an object is of is
    // found when the action runs
    private static FormEntity getForm(Action<?> action) {
        FormEntity form = null;
        if (action instanceof ImportAction)
            form = ((ImportAction) action).formEntity;
        if (action instanceof FormAction) {
            FormSelector<?> selector = ((FormAction<?>) action).form;
            form = selector instanceof ClassFormSelector ? ((ClassFormSelector) selector).getDeclaredForm() : selector.getNFStaticForm();
        }
        return form != null && form.isNamed() ? form : null;
    }

    // the part of a form an action works with : the group of objects it seeks - or the one of the object it seeks -,
    // expands, collapses, sorts or filters, the group of filters it sets or reads, the property it activates or
    // filters, the tab it activates, the container it expands or collapses
    private static Object getFormPart(Action<?> action) {
        if (action instanceof SeekObjectAction)
            return ((SeekObjectAction) action).object.groupTo;
        if (action instanceof SeekGroupObjectAction)
            return ((SeekGroupObjectAction) action).groupObject;
        if (action instanceof ExpandCollapseGroupObjectAction)
            return ((ExpandCollapseGroupObjectAction) action).groupObject;
        if (action instanceof UserEventAction)
            return ((UserEventAction) action).groupObject;
        if (action instanceof ReadUserEventsAction)
            return ((ReadUserEventsAction) action).groupObject;
        if (action instanceof FilterGroupAction)
            return ((FilterGroupAction) action).filterGroup;
        if (action instanceof ReadFilterGroupsAction)
            return ((ReadFilterGroupsAction) action).filterGroup;
        if (action instanceof FocusAction)
            return ((FocusAction) action).property;
        if (action instanceof FilterPropertyAction)
            return ((FilterPropertyAction) action).property;
        if (action instanceof ReadFiltersPropertyAction)
            return ((ReadFiltersPropertyAction) action).property;
        if (action instanceof ActivateAction)
            return ((ActivateAction) action).requestedTab;
        if (action instanceof ExpandCollapseContainerAction)
            return ((ExpandCollapseContainerAction) action).component;
        return null;
    }

    // `modules` of a search is what its answer shows : an element by its own statement, and by the statements that
    // extend it - each where its module is one of them

    // whether its own statement is shown
    boolean isIn(FunctionSet<String> modules) {
        return modules.isFull() || module != null && modules.contains(module);
    }

    // the statements that extend it, in the order of the modules and of a module's code : one a statement declares has
    // them
    ImList<ScriptedStatement> getExtensions() {
        return ListFact.EMPTY();
    }

    // ... those of them that are shown
    ImList<ScriptedStatement> getExtensions(FunctionSet<String> modules) {
        return getExtensions().filterList(extension -> modules.contains(extension.debugPoint.moduleName));
    }

    // an item of the answer, of what is shown of the element : what the element has not, the item is left without (as
    // JSONObject.put leaves out a null). The greater the size, the more there is of it : up to MAX_MAX_SYMBOLS it is a
    // longer start of each short code, then, up to twice that, more of the statements that extend the element, then
    // longer starts of the parts left out of the codes. A position is as the platform writes it in its messages, the
    // module first : an item that has one does not say the module again, of thousands of items each would
    JSONObject toJSON(int size, FunctionSet<String> modules) {
        boolean own = isIn(modules);
        DebugInfo.DebugPoint point = own ? getDebugPoint() : null;
        JSONObject item = putStatement(new JSONObject().put("type", type.name).put("name", getCanonicalName()).put("caption", getCaption()).put("module", point == null ? module : null),
                point, own ? getCode() : null, size);
        ImList<ScriptedStatement> extensions = getExtensions(modules);
        int shown = Math.max(size - MCPFindElements.MAX_MAX_SYMBOLS, item.has("code") ? 0 : 1); // one at least, of an element that has no text of its own
        if (shown < extensions.size()) {
            item.put("extendsTotal", extensions.size());
            extensions = extensions.subList(0, shown);
        }
        if (!extensions.isEmpty())
            item.put("extends", new JSONArray(extensions.mapListValues((ScriptedStatement extension) ->
                    putStatement(new JSONObject(), extension.debugPoint, extension.script, size)).toJavaList()));
        return item;
    }

    private JSONObject putStatement(JSONObject json, DebugInfo.DebugPoint point, String code, int size) {
        return json.put("location", point != null ? point.toString() : null).put("metacodeStack", getMetaCodeStack(point)).put("code", cut(code, size));
    }

    // the calls of metacodes that generate the statement at a point, the nearest first - the call whose code has the
    // statement, then the call whose code has that call; none of a statement the code of a module has itself, nor of what
    // has no statement
    private static ImList<MetaCodeCall> getMetaCodeCalls(DebugInfo.DebugPoint point) {
        MList<MetaCodeCall> mCalls = ListFact.mList();
        if (point != null)
            for (MetaCodeCall call = point.metaCodeCall; call != null; call = call.parent)
                mCalls.add(call);
        return mCalls.immutableList();
    }

    // ... each as the code writes it; no key in an item for none
    private static JSONArray getMetaCodeStack(DebugInfo.DebugPoint point) {
        ImList<MetaCodeCall> calls = getMetaCodeCalls(point);
        return calls.isEmpty() ? null : new JSONArray(calls.mapListValues((MetaCodeCall call) -> call.script).toJavaList());
    }

    // ... their metacodes : what a metacode generates uses the metacode
    private static void addMetaCodes(MSet<Object> mUses, DebugInfo.DebugPoint point) {
        for (MetaCodeCall call : getMetaCodeCalls(point))
            mUses.add(call.metaCode);
    }

    // what stands in a code for what is left out of it, as in the answers of the IDE plugin's tool
    private static final String PLACEHOLDER = "/*…*/";

    // what an answer has of a text however it is cut : its head - the first line, where as a rule what the statement
    // declares is named, with its caption and its parameters -, up to as many symbols. An element with none of its code
    // tells too little of itself for the room it takes
    private static final int HEAD_SYMBOLS = 120;

    // a code without the parts its type names, but for their starts, and without what is past its own start. What takes no
    // more of the answer than the mark stays, so a greater size never takes less of it : what the search of the greatest
    // one goes by
    private String cut(String code, int size) {
        int partSymbols = Math.max(size - 2 * MCPFindElements.MAX_MAX_SYMBOLS, 0);
        if (code == null || code.length() <= partSymbols) // no part of it is longer, so none is looked for
            return code;

        BitSet leftOut = new BitSet(); // the symbols of the code : a part may be inside another one
        for (StatementParts.Part part : getParts(code)) {
            int start = part.start + type.shortCodeRules.get(part.rule) + partSymbols;
            if (start < part.end)
                leftOut.set(getBound(code, start), part.end);
        }
        leftOut.set(getCodeEnd(code, leftOut, size), code.length());

        StringBuilder shortCode = new StringBuilder();
        int shown = 0;
        for (int start = leftOut.nextSetBit(0), end; start >= 0; start = leftOut.nextSetBit(end)) {
            end = leftOut.nextClearBit(start);
            for (int next; (next = leftOut.nextSetBit(end)) >= 0 && StringUtils.isBlank(code.substring(end, next)); )
                end = leftOut.nextClearBit(next);
            if (JSONObject.quote(PLACEHOLDER).length() < JSONObject.quote(code.substring(start, end)).length()) {
                shortCode.append(code, shown, start).append(PLACEHOLDER);
                shown = end;
            }
        }
        return shortCode.append(code, shown, code.length()).toString();
    }

    @IdentityLazy
    private ImList<StatementParts.Part> getParts(String code) {
        return StatementParts.get(ThreadLocalContext.getBusinessLogics(), code, type.shortCodeRules.keys());
    }

    // where the start of a code ends, by those of its symbols that are not left out
    private static int getCodeEnd(String code, BitSet leftOut, int codeSymbols) {
        boolean head = true;
        int symbols = 0;
        for (int i = leftOut.nextClearBit(0); i < code.length(); i = leftOut.nextClearBit(i + 1)) {
            head = head && symbols < HEAD_SYMBOLS && code.charAt(i) != '\r' && code.charAt(i) != '\n';
            if (!head && symbols >= codeSymbols)
                return getBound(code, i);
            symbols++;
        }
        return code.length();
    }

    // where to cut a text : a character of two symbols is not parted
    private static int getBound(String code, int end) {
        return Character.isLowSurrogate(code.charAt(end)) ? end - 1 : end;
    }

    // its statement is its header : MODULE with the REQUIRE, PRIORITY and NAMESPACE after it
    static class ModuleElement extends MCPElement<ScriptingLogicsModule> {
        ModuleElement(ScriptingLogicsModule module) {
            super(Type.MODULE, module, module);
        }

        DebugInfo.DebugPoint getDebugPoint() {
            return object.getHeaderDebugPoint();
        }

        String getCode() {
            return object.getHeaderScript();
        }

        // the modules its REQUIRE names, and no other it is made to require : not System, of a module that names none,
        // nor every module, of the one that is over them all
        void addUses(MSet<Object> mUses) {
            BusinessLogics BL = ThreadLocalContext.getBusinessLogics();
            for (String requiredName : object.getHeaderRequiredNames())
                mUses.add(BL.getSysModule(requiredName));
        }

        String getCanonicalName() {
            return module;
        }

        String getName() {
            return module;
        }

        // with the file of its code, which is that of what the module declares
        JSONObject toJSON(int size, FunctionSet<String> modules) {
            return super.toJSON(size, modules).put("namespace", object.getNamespace()).put("path", object.getPath());
        }
    }

    // an element a statement declares by a name : the logics keeps that statement with it. One the platform's own code
    // makes has none
    abstract static class DeclaredElement<T extends ScriptedElement> extends MCPElement<T> {
        // the statements that extend the element - an implementation of an abstract property or action, an aspect of an
        // action, EXTEND FORM, DESIGN, EXTEND CLASS, EXTEND WINDOW, HIDE WINDOW -, added as the modules are gone through
        private ImList<ScriptedStatement> extensions = ListFact.EMPTY();

        void addExtension(ScriptedStatement extension) {
            extensions = extensions.addList(extension);
        }

        ImList<ScriptedStatement> getExtensions() {
            return extensions;
        }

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

        // its parents, but for the ones a class has with no word of its code : the class of every object, of a class
        // that names no parent, and the class of the static objects, of a class that has them
        private ImList<CustomClass> getParents() {
            BaseClass baseClass = object.getBaseClass();
            return ListFact.toList(object.getParentsListIt()).filterList(parent -> parent != baseClass && parent != baseClass.staticObjectClass);
        }

        void addUses(MSet<Object> mUses) {
            addUses(mUses, getParents());
        }

        // with those parents, of a class that has them
        JSONObject toJSON(int size, FunctionSet<String> modules) {
            JSONObject item = super.toJSON(size, modules);
            ImList<CustomClass> parents = getParents();
            if (!parents.isEmpty())
                item.put("parents", parents.mapListValues(CustomClass::getCanonicalName).toJavaList());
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

        // ... without the signature
        String getName() {
            String name = super.getName();
            return name.substring(0, name.indexOf(PropertyCanonicalNameUtils.signatureLBracket));
        }

        String getCaption() {
            return getCaption(object.caption);
        }

        ImList<ResolveClassSet> getClasses() {
            return ListFact.fromJavaList(logicsModule.getParamClasses(lap));
        }

        // ... and the classes of its signature and of its value, the group it is in, and the actions of its own events
        void addUses(MSet<Object> mUses) {
            mUses.addAll(getUses(object));
            addUses(mUses, object.getInterfaceClasses(ClassType.signaturePolicy).valueIt());
            if (object instanceof Property)
                addUse(mUses, ((Property<?>) object).getValueClass(ClassType.signaturePolicy));
            addGroup(mUses, object);
            // the actions set for its events - of a change, of a change of a group, of the editing of its object - by its
            // own statement (ON) or by an action's (ASON), wherever it is shown. Those of the context menu and of a key
            // are kept under the actions' names, with what the platform binds by itself - a log, a policy -, and are not
            // told from that
            for (String event : ServerResponse.events) {
                ActionMapImplement<?, ?> eventAction = object.getExplicitEventAction(event);
                if (eventAction != null)
                    mUses.add(eventAction.action);
            }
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

        // the classes of its objects, the properties and the actions it shows - each as the form has it and as it is
        // declared -, the properties their options and those of its groups of objects name (a header, a condition of
        // showing, a background ...), the actions it sets for their events, the properties of its filters and orders and the
        // actions of its own events. Not what the other components of its design name, nor what every form has with no word of
        // its code : its own buttons - to apply, to close and the like -, the number of the rows of a group of its objects
        void addUses(MSet<Object> mUses) {
            for (ObjectEntity objectEntity : object.getObjects())
                addUse(mUses, objectEntity.baseClass);
            for (GroupObjectEntity group : object.getGroupsIt()) {
                addOption(mUses, group.getPropertyBackground());
                addOption(mUses, group.getPropertyForeground());
                addOption(mUses, group.getPropertyCustomOptions());
            }
            for (PropertyDrawEntity<?, ?> propertyDraw : object.getPropertyDrawsList()) {
                if (propertyDraw.addParent == null) { // not what the form, or a group of its objects, adds by itself
                    addUse(mUses, propertyDraw.actionOrProperty.property);
                    addUse(mUses, propertyDraw.getInheritedProperty());
                    for (PropertyObjectEntity<?> option : propertyDraw.getPropertyExtras().valueIt())
                        addOption(mUses, option);
                    for (PropertyObjectEntity<?> option : propertyDraw.getLastAggrColumns())
                        addOption(mUses, option);
                    for (PropertyObjectEntity<?> option : propertyDraw.getPivotOrderColumns())
                        addOption(mUses, option);
                }
                // of such a one too : the form's code sets it. One made when the form is opened - a selector's - is none
                // the code names
                for (ActionObjectSelector<?> eventAction : propertyDraw.getExplicitEventActions())
                    if (eventAction instanceof ActionObjectEntity)
                        addUse(mUses, ((ActionObjectEntity<?>) eventAction).property);
            }
            for (FilterEntity filter : object.getFixedFilters())
                addUse(mUses, filter.getProperty().property);
            for (RegularFilterGroupEntity filterGroup : object.getRegularFilterGroupsList())
                for (RegularFilterEntity filter : filterGroup.getFiltersList())
                    addUse(mUses, filter.filter.getProperty().property);
            for (OrderEntity order : object.getFixedOrdersList().keyIt())
                if (order instanceof PropertyObjectEntity)
                    addUse(mUses, ((PropertyObjectEntity<?>) order).property);
            // ... nor the actions of the platform it runs by itself when it is applied and closed (FormEntity.initDefaultEvents)
            BaseLogicsModule baseLM = ThreadLocalContext.getBaseLM();
            ImSet<ActionOrProperty<?>> ownEventActions = SetFact.toSet(baseLM.getFormApplied().getActionOrProperty(), baseLM.getFormOk().getActionOrProperty(), baseLM.getFormClose().getActionOrProperty());
            for (FormEntity.EventAction eventAction : object.getEventActionsIt())
                if (!ownEventActions.contains(eventAction.action.property))
                    addUse(mUses, eventAction.action.property);
        }

        // the property an option names, if the option is given
        private static void addOption(MSet<Object> mUses, PropertyObjectEntity<?> option) {
            if (option != null)
                addUse(mUses, option.property);
        }
    }

    static class NavigatorElementElement extends DeclaredElement<NavigatorElement> {

        NavigatorElementElement(NavigatorElement element) {
            super(Type.NAVIGATOR_ELEMENT, element);
        }

        String getCaption() {
            return BaseUtils.nullEmpty(object.getCaption());
        }

        // the folder it is in - not the root of the navigator, which takes what names no folder - and its window; the
        // properties it is drawn by; the action it runs and the form it opens. Not the elements in it : it is they that
        // refer to it
        void addUses(MSet<Object> mUses) {
            if (!object.isParentRoot())
                mUses.add(object.getParent());
            addUse(mUses, object.getWindow());
            addUse(mUses, object.getHeaderProperty());
            addUse(mUses, object.getShowIfProperty());
            addUse(mUses, object.getPropertyImage());
            addUse(mUses, object.getPropertyElementClass());
            if (object instanceof NavigatorAction) {
                addUse(mUses, ((NavigatorAction) object).getAction());
                addUse(mUses, ((NavigatorAction) object).getForm());
            }
        }
    }

    static class WindowElement extends DeclaredElement<AbstractWindow> {

        WindowElement(AbstractWindow window) {
            super(Type.WINDOW, window);
        }

        String getCaption() {
            return getCaption(object.caption);
        }

        // the properties it is drawn by
        void addUses(MSet<Object> mUses) {
            addUse(mUses, object.propertyElementClass);
            addUse(mUses, object.getPropertyCustom());
        }
    }

    static class GroupElement extends DeclaredElement<Group> {

        GroupElement(Group group, LogicsModule module) {
            super(Type.GROUP, group, module);
        }

        String getCaption() {
            return getCaption(object.caption);
        }

        // the group it is in
        void addUses(MSet<Object> mUses) {
            addGroup(mUses, object);
        }
    }

    static class TableElement extends DeclaredElement<ImplementTable> {

        TableElement(ImplementTable table, LogicsModule module) {
            super(Type.TABLE, table, module);
        }

        ImList<ResolveClassSet> getClasses() {
            return object.getMapFields().values().toList().mapListValues(ValueClass::getResolveSet);
        }

        void addUses(MSet<Object> mUses) {
            addUses(mUses, object.getMapFields().values());
        }
    }

    static class MetaCodeElement extends DeclaredElement<MetaCodeFragment> {

        MetaCodeElement(MetaCodeFragment metaCode, LogicsModule module) {
            super(Type.METACODE, metaCode, module);
        }

        // its statement : the logics keeps the body - what a use of the metacode expands -, so the name, the parameters and
        // END are written around it again. It starts where the element is, with the word a search of metacodes by their
        // code looks for
        String getCode() {
            return "META " + object.getName() + "(" + String.join(", ", object.getParameters()) + ")\n    " + object.getScript() + "\nEND";
        }

        JSONObject toJSON(int size, FunctionSet<String> modules) {
            return super.toJSON(size, modules).put("params", object.getParameters());
        }
    }

    // a statement that declares no element by a name and extends none : an event, a calculated event, a constraint, an
    // index, a NAVIGATOR one. One that extends an element is that element's (DeclaredElement.addExtension)
    static class StatementElement extends MCPElement<ScriptedStatement> {

        StatementElement(ScriptedStatement statement, LogicsModule module) {
            super(getType(statement.type), statement, module);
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

        // of the parameters of the properties and the actions it is made of
        ImList<ResolveClassSet> getClasses() {
            MList<ResolveClassSet> mClasses = ListFact.mList();
            for (ActionOrProperty<?> use : object.uses)
                for (ValueClass paramClass : use.getInterfaceClasses(ClassType.signaturePolicy).valueIt())
                    mClasses.add(paramClass != null ? paramClass.getResolveSet() : null);
            return mClasses.immutableList();
        }

        // what it is made of, and what its options name : the options are none of the statement's parameters, so none of
        // its classes
        void addUses(MSet<Object> mUses) {
            addUses(mUses, object.uses);
            addUses(mUses, object.optionUses);
        }
    }
}
