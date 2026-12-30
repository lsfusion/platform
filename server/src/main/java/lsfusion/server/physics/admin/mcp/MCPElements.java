package lsfusion.server.physics.admin.mcp;

import com.google.common.collect.Iterables;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MExclMap;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.col.interfaces.mutable.add.MAddExclMap;
import lsfusion.base.col.interfaces.mutable.add.MAddMap;
import lsfusion.server.base.caches.IdentityStrongLazy;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.metacode.MetaCodeFragment;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.form.interactive.ServerIdentityObject;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.group.Group;
import lsfusion.server.logics.navigator.NavigatorElement;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.exec.db.table.ImplementTable;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.function.Function;

/**
 * The elements of the logics as the find elements tool sees them, and what is the same for every search: the element
 * of an object of the logics, what an object uses, what uses it. The code declares them all before the server starts -
 * what the platform makes afterwards for an element is none -, so they are made once and kept between the calls
 * (MCPDispatcher.getElements), with what is made of them later, by the call that first needs it; a search only reads
 * them.
 */
class MCPElements {

    // in the order of the modules; the statements that declare no element by a name after the elements
    final ImList<MCPElement<?>> list;
    // the element of what the logics keeps of it
    private final MAddMap<Object, MCPElement<?>> objectElements = MapFact.mAddMap(MapFact.override());

    MCPElements() {
        BusinessLogics BL = ThreadLocalContext.getBusinessLogics();
        MList<MCPElement<?>> mElements = ListFact.mList();
        for (LogicsModule module : BL.getLogicModules()) {
            mElements.add(new MCPElement.ModuleElement((ScriptingLogicsModule) module)); // every module is a scripted one

            for (CustomClass cls : module.getClasses())
                mElements.add(new MCPElement.ClassElement(cls, module));

            for (LAP<?, ?> lap : module.getNamedLAPs()) {
                MCPElement.ActionOrPropertyElement element = new MCPElement.ActionOrPropertyElement(lap, module);
                // an identifier of the language starts with a letter : a name that does not is one the platform makes for
                // an element of the code - its policy, its log, a table's class, a form's navigator action -, no element of it
                if (Character.isLetter(element.getName().charAt(0)))
                    mElements.add(element);
            }

            for (FormEntity form : module.getNamedForms())
                mElements.add(new MCPElement.FormElement(form, module));

            for (Group group : module.getGroups())
                mElements.add(new MCPElement.GroupElement(group, module));

            for (ImplementTable table : module.getTables())
                mElements.add(new MCPElement.TableElement(table, module));

            for (MetaCodeFragment metaCode : module.getMetaCodeFragments())
                mElements.add(new MCPElement.MetaCodeElement(metaCode, module));
        }

        for (NavigatorElement element : BL.LM.navigator.getElements())
            mElements.add(new MCPElement.NavigatorElementElement(element));

        for (AbstractWindow window : BL.LM.navigator.getWindows())
            mElements.add(new MCPElement.WindowElement(window));

        // the statements that declare no element by a name, after the elements : one that extends an element is that
        // element's, the others are elements themselves
        for (int i = 0, size = mElements.size(); i < size; i++)
            objectElements.add(mElements.get(i).object, mElements.get(i));
        for (LogicsModule module : BL.getLogicModules())
            for (ScriptedStatement statement : ((ScriptingLogicsModule) module).getStatements()) // every module is a scripted one
                if (statement.type == ScriptedStatement.Type.EXTEND) {
                    // what a statement extends is an element a statement declares; one the search has no element of -
                    // a property or an action the platform makes - has no item to show the statement in
                    MCPElement<?> extended = objectElements.get(statement.element);
                    if (extended != null)
                        ((MCPElement.DeclaredElement<?>) extended).addExtension(statement);
                } else {
                    MCPElement<?> element = new MCPElement.StatementElement(statement, module);
                    mElements.add(element);
                    objectElements.add(statement, element);
                }

        list = mElements.immutableList();
    }

    // the elements of the modules that have a statement, in the order of the code
    ImList<MCPElement<?>> getCode(ImSet<String> modules) {
        return list.filterList(element -> element.getDebugPoint() != null && modules.contains(element.module)).getCol().sort(Comparator.<MCPElement<?>, String>comparing(element -> element.module)
                .thenComparingInt(element -> element.getDebugPoint().globalLine).thenComparingInt(element -> element.getDebugPoint().offset));
    }

    // what an object uses : an element - as it tells; a property or an action that is none - one of no name, or one the
    // platform makes for an element - what it is made of; a part of a form - the form, so that an action that works
    // with the part uses the form. What the statements that extend an element are made of needs no walk of its own :
    // the logics keeps it in the element - an implementation among the cases of the abstract property or action, an
    // aspect with its action, what extends a form in the form
    ImSet<Object> getUses(Object object) {
        MCPElement<?> element = objectElements.get(object);
        return element != null ? element.getUses() : object instanceof ActionOrProperty ? MCPElement.getUses((ActionOrProperty<?>) object)
                : object instanceof ServerIdentityObject && !(object instanceof FormEntity) ? MCPElement.getUses(Collections.singleton(getPartForms().get(object))) : SetFact.EMPTY();
    }

    // the form of each part of a form an action can work with (MCPElement.getFormPart) : a part does not keep its form,
    // so the forms of the code are asked for theirs, when a walk first meets a part. None of a part of a form the code
    // does not declare
    @IdentityStrongLazy
    private MAddExclMap<Object, FormEntity> getPartForms() {
        MAddExclMap<Object, FormEntity> mPartForms = MapFact.mAddExclMap();
        for (FormEntity form : ThreadLocalContext.getBusinessLogics().getFormEntities())
            for (Object formPart : Iterables.<Object>concat(form.getGroupsIt(), form.getRegularFilterGroupsList(), form.getPropertyDrawsIt(), form.getRichDesign().getComponents()))
                mPartForms.exclAdd(formPart, form);
        return mPartForms;
    }

    // what uses each object - an element, and what stands between the elements -, by one walk of all the elements use :
    // a search of what uses an element goes back by it from the element, where a walk of its own would go through the
    // whole logics at every call
    @IdentityStrongLazy // a long computation over the whole logics : once, by one call at a time
    ImMap<Object, ImList<Object>> getUsedBy() {
        MExclMap<Object, MList<Object>> mUsedBy = MapFact.mExclMap();
        this.<Object>walk(list.mapListValues((MCPElement<?> element) -> element.object), object -> {
            ImSet<Object> uses = getUses(object);
            for (Object use : uses) {
                MList<Object> mUsing = mUsedBy.get(use);
                if (mUsing == null) {
                    mUsing = ListFact.mList();
                    mUsedBy.exclAdd(use, mUsing);
                }
                mUsing.add(object);
            }
            return uses;
        });
        return mUsedBy.immutable().mapValues((MList<Object> mUsing) -> mUsing.immutableList());
    }

    // the objects, and all that is reached from them by the links, each with the least number of steps to it : a step is a
    // link to an element, one to what stands between the elements is none. What is reached without a step goes before what
    // waits, so an object is first met by its shortest way; each is asked for its links once, so a cycle of them ends
    <T> ImMap<T, Integer> walk(Iterable<T> objects, Function<T, Iterable<T>> links) {
        MExclMap<T, Integer> mSteps = MapFact.mExclMap();
        Deque<T> left = new ArrayDeque<>();
        for (T object : objects)
            if (mSteps.get(object) == null) {
                mSteps.exclAdd(object, 0);
                left.add(object);
            }
        while (!left.isEmpty()) {
            T object = left.remove();
            int steps = mSteps.get(object);
            for (T linked : links.apply(object))
                if (mSteps.get(linked) == null) {
                    if (objectElements.containsKey(linked)) {
                        mSteps.exclAdd(linked, steps + 1);
                        left.addLast(linked);
                    } else {
                        mSteps.exclAdd(linked, steps);
                        left.addFirst(linked);
                    }
                }
        }
        return mSteps.immutable();
    }
}
