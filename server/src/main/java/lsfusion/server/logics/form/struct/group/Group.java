package lsfusion.server.logics.form.struct.group;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.heavy.concurrent.weak.ConcurrentIdentityWeakHashSet;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MExclMap;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.col.interfaces.mutable.MOrderSet;
import lsfusion.server.base.caches.IdentityStartLazy;
import lsfusion.server.base.caches.ManualLazy;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.base.version.NFFact;
import lsfusion.server.base.version.Version;
import lsfusion.server.base.version.interfaces.NFOrderSet;
import lsfusion.server.language.ScriptedElement;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.struct.ValueClassWrapper;
import lsfusion.server.logics.form.struct.property.oraction.ActionOrPropertyClassImplement;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import lsfusion.server.physics.dev.id.name.CanonicalNameUtils;

import java.util.HashSet;
import java.util.Set;

public class Group extends AbstractNode implements ScriptedElement {

    private final String canonicalName;

    public final LocalizedString caption;

    private NFOrderSet<AbstractNode> children = NFFact.orderSet();

    // the statement that declares the group : its text and where it starts
    private String script;
    private DebugInfo.DebugPoint debugPoint;

    public Group(String canonicalName, LocalizedString caption) {
        this.canonicalName = canonicalName;
        this.caption = caption;
    }
    
    public static final Group NOGROUP = new Group(null, null); 

    public boolean system = false;

    public boolean createContainer() {
        return !system;
    }

    private boolean isSimple;
    public void changeChildrenToSimple(Version version) {
        isSimple = true;
        children = NFFact.simpleOrderSet(children.getNFOrderSet(version));
    }

    public ImSet<AbstractNode> getChildren() {
        return children.getSet();
    }

    public Iterable<AbstractNode> getChildrenIt() {
        return children.getIt();
    }

    public Iterable<AbstractNode> getChildrenListIt() {
        return children.getListIt();
    }

    @Override
    public void finalizeAroundInit() {
        super.finalizeAroundInit();

        for(AbstractNode child : getChildrenListIt()) // getting children list automatically finalizes it
            if(child instanceof Group)
                child.finalizeAroundInit();
    }

    public void add(AbstractNode prop, Version version) {
        Group prevParent = prop.getNFParent(version);
        if (prevParent != null) {
            if (prevParent == this) // не только оптимизация, но и mutable логика
            {
                return;
            }
            prevParent.remove(prop, version);
        }

//        if(!childrenAdded.add(prop))
//            prop = prop;

        children.add(prop, version);
        prop.setParent(this, version);
        if(isSimple)
            cleanParentActionOrPropertiesCaches(version);
    }

//    Set<AbstractNode> childrenAdded = new ConcurrentIdentityWeakHashSet<>();

    @IdentityStartLazy
    public ImMap<ActionOrProperty, Integer> getIndexedPropChildren() { // оптимизация
        MExclMap<ActionOrProperty, Integer> mResult = MapFact.mExclMap();
        int count = 0;
        for (AbstractNode child : getChildrenListIt()) {
            count++;
            if (child instanceof ActionOrProperty) {
                mResult.exclAdd((ActionOrProperty) child, count); // can be not exclusive when the property is cached and then added several times to private group (see the whole commit for example)
            }
        }
        return mResult.immutable();
    }

    public void remove(AbstractNode prop, Version version) {
        children.remove(prop, version);
        prop.parent.set(null, version);
    }

    public boolean hasChild(ActionOrProperty prop) {
        return getActionOrProperties().contains(prop);
    }

    public void cleanAllActionOrPropertiesCaches() {
        actionOrPropertiesCaches = new ActionOrPropertiesCaches();

        for (AbstractNode child : getChildrenListIt())
            if(child instanceof Group)
                ((Group) child).cleanAllActionOrPropertiesCaches();
    }
    public void cleanParentActionOrPropertiesCaches(Version version) {
        actionOrPropertiesCaches = new ActionOrPropertiesCaches();

        Group parent = getNFParent(version, true);
        if(parent != null)
            parent.cleanParentActionOrPropertiesCaches(version);
    }

    // the group's set of actions and properties, and the two views of it - both walk every action and property of the group,
    // and the whole application is asked for them repeatedly while it starts. A drop starts new caches, and a read fills the ones
    // it began with : a read a registration came during fills caches no later read takes. Nulls written by the drop instead let
    // such a read publish the set as it saw it, for every reader after - the start registers the elements of dialog, policy and
    // drill-down forms into the private group while other tasks read the whole set, and lab starts published a dozen such. No
    // lock : every registration into the private group drops it and the root, from every thread of the parse.
    // A reader may still miss what is registered while it reads : the startup tasks that need each other's registrations are
    // ordered for that (setupPropertyPolicyFormsTask -> setupDrillDownTask -> setupActionPolicyFormsTask in lsfusion.xml), and what
    // reads the whole set for good waits for all three through finalizePropsTask; checkAbstractTask and the finishLogInitTask branch
    // read it beside them, needing none of it. LazyDrillDownAction registers its action on first execution, long after startup
    private static class ActionOrPropertiesCaches {
        private volatile ImOrderSet<ActionOrProperty> actionOrProperties;
        private volatile ImOrderSet<Property> properties;
        private volatile ImOrderSet<Action> actions;
    }
    private volatile ActionOrPropertiesCaches actionOrPropertiesCaches = new ActionOrPropertiesCaches();

    @ManualLazy
    public ImOrderSet<ActionOrProperty> getActionOrProperties() {
        return getActionOrProperties(actionOrPropertiesCaches);
    }

    private ImOrderSet<ActionOrProperty> getActionOrProperties(ActionOrPropertiesCaches caches) {
        ImOrderSet<ActionOrProperty> result = caches.actionOrProperties;
        if (result == null) {
            MOrderSet<ActionOrProperty> mResult = SetFact.mOrderSet();
            for (AbstractNode child : getChildrenListIt()) {
                mResult.addAll(child.getActionOrProperties());
            }
            result = mResult.immutableOrder();
            caches.actionOrProperties = result;
        }

        return result;
    }

    @ManualLazy
    public ImOrderSet<Property> getProperties() {
        ActionOrPropertiesCaches caches = actionOrPropertiesCaches;
        ImOrderSet<Property> result = caches.properties;
        if (result == null) {
            result = BaseUtils.immutableCast(getActionOrProperties(caches).filterOrder(element -> element instanceof Property));
            caches.properties = result;
        }

        return result;
    }

    @ManualLazy
    public ImOrderSet<Action> getActions() {
        ActionOrPropertiesCaches caches = actionOrPropertiesCaches;
        ImOrderSet<Action> result = caches.actions;
        if (result == null) {
            result = BaseUtils.immutableCast(getActionOrProperties(caches).filterOrder(element -> element instanceof Action));
            caches.actions = result;
        }

        return result;
    }

    public ImList<Group> getParentGroups() {
        MList<Group> mResult = ListFact.mList();
        fillParentGroups(mResult);
        return mResult.immutableList();        
    }
    public void fillParentGroups(MList<Group> mResult) {
        Group parent = getParent();
        if (parent != null) {
            parent.fillParentGroups(mResult);
        }
        mResult.add(this);
    }
    public ImList<Group> getChildGroups() {
        MList<Group> mResult = ListFact.mList();
        fillChildGroups(mResult);
        return mResult.immutableList();
    }
    public void fillChildGroups(MList<Group> mResult) {
        mResult.add(this);
        for (AbstractNode child : getChildrenListIt()) {
            if (child instanceof Group) {
                ((Group) child).fillChildGroups(mResult);
            }
        }
    }

    @Override
    public ImList<ActionOrPropertyClassImplement> calcActionOrProperties(ImSet<ValueClassWrapper> valueClasses, ImMap<ValueClass, ImSet<ValueClassWrapper>> mapClasses, boolean isNoAny) {
        MList<ActionOrPropertyClassImplement> mResult = ListFact.mList();
        for (AbstractNode child : getChildrenListIt()) {
            mResult.addAll(child.getActionOrProperties(valueClasses, mapClasses, isNoAny));
        }
        return mResult.immutableList();
    }

    @Override
    public String toString() {
        return caption == null ? super.toString() : ThreadLocalContext.localize(caption);
    }

    public String getCanonicalName() {
        return canonicalName;
    }

    public String getName() {
        return CanonicalNameUtils.getName(canonicalName);
    }
    
    private String integrationSID;

    public void setIntegrationSID(String integrationSID) {
        this.integrationSID = integrationSID;
    }

    public String getIntegrationSID() {
        return integrationSID != null ? integrationSID : getName();
    }
    
    // todo [dale]: Используется для идентификации групп свойств в reflection, желательно перевести на canonical names
    public String getSID() {
        return CanonicalNameUtils.toSID(canonicalName);
    }

    public boolean isNamed() {
        return canonicalName != null;
    }

    public void setScriptInfo(String script, DebugInfo.DebugPoint debugPoint) {
        this.script = script;
        this.debugPoint = debugPoint;
    }

    public String getScript() {
        return script;
    }

    public DebugInfo.DebugPoint getDebugPoint() {
        return debugPoint;
    }
}
