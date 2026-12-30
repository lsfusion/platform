package lsfusion.server.logics.property.oraction;

import com.google.common.base.Throwables;
import lsfusion.base.Pair;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.comb.ListPermutations;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.form.event.InputBindingEvent;
import lsfusion.interop.form.property.ClassViewType;
import lsfusion.interop.form.property.Compare;
import lsfusion.interop.form.property.PivotOptions;
import lsfusion.server.base.AppServerImage;
import lsfusion.server.base.ResourceUtils;
import lsfusion.server.base.caches.ManualLazy;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.base.version.NFFact;
import lsfusion.server.base.version.Version;
import lsfusion.server.base.version.interfaces.NFMap;
import lsfusion.server.base.version.interfaces.NFOrderMap;
import lsfusion.server.data.type.Type;
import lsfusion.server.language.action.LA;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.flow.ChangeFlowType;
import lsfusion.server.logics.action.implement.ActionMapImplement;
import lsfusion.server.logics.action.session.changed.OldProperty;
import lsfusion.server.logics.action.session.changed.SessionProperty;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.AndClassSet;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.event.ApplyGlobalEvent;
import lsfusion.server.logics.event.Link;
import lsfusion.server.logics.event.LinkType;
import lsfusion.server.logics.form.interactive.action.edit.FormSessionScope;
import lsfusion.server.logics.form.interactive.action.edit.ChangeEventScope;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.FormInstanceContext;
import lsfusion.server.logics.form.interactive.design.property.PropertyDrawView;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.ValueClassWrapper;
import lsfusion.server.logics.form.struct.group.AbstractNode;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.oraction.ActionOrPropertyClassImplement;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.classes.infer.ExClassSet;
import lsfusion.server.logics.property.implement.PropertyInterfaceImplement;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.language.ScriptedElement;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import lsfusion.server.physics.dev.id.name.PropertyCanonicalNameParser;
import lsfusion.server.physics.dev.id.name.PropertyCanonicalNameUtils;

import javax.swing.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.IntFunction;

import static lsfusion.interop.action.ServerResponse.*;
import static lsfusion.server.logics.form.struct.property.PropertyDrawEntity.NOSELECT;
import static lsfusion.server.logics.form.struct.property.PropertyDrawEntity.SELECT;
import static lsfusion.server.physics.admin.log.ServerLoggers.startLog;

public abstract class ActionOrProperty<T extends PropertyInterface> extends AbstractNode implements ScriptedElement {
    public static final IntFunction<PropertyInterface> genInterface = PropertyInterface::new;

    private int ID = 0;
    protected String canonicalName;
    protected String extId;
    public ImSet<String> annotations;
    public ImRevMap<T, String> paramNames;

    private boolean local = false;
    
    // вот отсюда идут свойства, которые отвечают за логику представлений и подставляются автоматически для PropertyDrawEntity и PropertyDrawView
    public LocalizedString caption; // assert not null

    public AppServerImage.Reader image;

    public void setImage(String imagePath) {
        this.image = AppServerImage.createPropertyImage(imagePath, AppServerImage.getAutoName(() -> caption, this::getName));
    }

    private String customRenderFunction;

    public String getCustomRenderFunction() {
        return customRenderFunction;
    }

    public void setCustomRenderFunction(String customRenderFunction) {
        this.customRenderFunction = customRenderFunction;
    }

    public void setSelect(String select) {
        setCustomRenderFunction(select == null ? null : select.equals("No") ? NOSELECT : (SELECT + select));
    }

    public boolean hasAnnotation(String annotation) {
        return annotations != null && annotations.contains(annotation);
    }

    public LocalizedString localizedToString() {
        LocalizedString result = LocalizedString.create(getSID());
        if (caption != null) {
            result = LocalizedString.concatList(result, " '", caption, "'");    
        }
        if (debugInfo != null) {
            result = LocalizedString.concat(result, " [" + debugInfo + "]");
        }
        return result;
    } 


    private static String collapsibleFormattedText = null;
    private static String getCollapsibleFormattedText() {
        if(collapsibleFormattedText == null)
            collapsibleFormattedText = ResourceUtils.findResourceAsString("collapsible-text.html", false, false, null, "web");
        return collapsibleFormattedText;
    }

    public static LocalizedString getCollapsibleFormattedText(String text) {
        return LocalizedString.create(getCollapsibleFormattedText().replace("${text}", text));
    }

    private static String collapsibleTextHeader = null;
    private static String getCollapsibleTextHeader() {
        if(collapsibleTextHeader == null)
            collapsibleTextHeader = ResourceUtils.findResourceAsString("collapsible-text-header.html", false, false, null, "web");
        return collapsibleTextHeader;
    }

    public static LocalizedString getCollapsibleTextHeader(String text) {
        return LocalizedString.create(getCollapsibleTextHeader().replace("${text}", text));
    }

    private static String highlightText = null;
    private static String getHighlightText() {
        if(highlightText == null)
            highlightText = ResourceUtils.findResourceAsString("highlight-text.html", false, false, null, "web");
        return highlightText;
    }

    public static LocalizedString getHighlightText(LocalizedString text) {
        return LocalizedString.createFormatted(getHighlightText().replace("${text}","{0}"), text);
    }

    public LocalizedString exToString(Function<String, LocalizedString> debugInfoFormatter) {
        LocalizedString result = caption;

        if(debugInfoFormatter != null) {
            String systemInfo = getCanonicalName();
            if (debugInfo != null)
                systemInfo = (systemInfo != null ? systemInfo + " " : "") + "[" + debugInfo + "]";

            if (systemInfo != null)
                result = LocalizedString.concatList(result, debugInfoFormatter.apply(systemInfo));
        }

        return result;
    }

    private String fullString;
    @ManualLazy
    public String toString() {
        if(fullString == null)
            fullString = calcToString();
        return fullString;
    }
    private String calcToString() {
        String result;
        if (canonicalName != null) {
            result = canonicalName;
        } else {
            String topName = getTopName();
            result = topName != null ? "at " + topName : getPID();
        }
        
        LocalizedString caption;
        if (this.caption != null && this.caption != LocalizedString.NONAME) {
            caption = this.caption;
        } else {
            caption = getTopCaption();
        }
        if (caption != null) {
            result += " '" + ThreadLocalContext.localize(caption) + "'";
        }

        if (debugInfo != null) {
            result += " [" + debugInfo + "]";
        }
        return result;
    }

    protected DebugInfo debugInfo;

    public abstract DebugInfo getDebugInfo();

    // the statement that declares it by a name : its text and where it starts. The point of debugInfo is another one,
    // where the definition starts - of a property after the `=`
    private String script;
    private DebugInfo.DebugPoint debugPoint;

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

    public String getCreationPath() {
        return debugPoint != null ? debugPoint.toString() : null;
    }

    public String getPath() {
        return debugPoint != null ? debugPoint.path : null;
    }

    public boolean isField() {
        return false;
    }

    public int getID() {
        return ID;
    }

    public void setID(int ID) {
        this.ID = ID;
    }

    public ValueClass[] getInterfaceClasses(ImOrderSet<T> listInterfaces, ClassType classType) { // notification, load, lazy, dc, obsolete, в конструкторах при определении классов действий в основном
        return listInterfaces.mapList(getInterfaceClasses(classType)).toArray(new ValueClass[listInterfaces.size()]);
    }
    public abstract ImMap<T, ValueClass> getInterfaceClasses(ClassType type);
    public ImOrderSet<String> getInterfaceNames(ImOrderSet<T> listInterfaces) { // notification, load, lazy, dc, obsolete, в конструкторах при определении классов действий в основном
        return listInterfaces.mapOrder(paramNames);
    }

    public abstract boolean isInInterface(ImMap<T, ? extends AndClassSet> interfaceClasses, boolean isAny);

    public ActionOrProperty(LocalizedString caption, ImOrderSet<T> interfaces) {
        assert caption != null;
        this.ID = BaseLogicsModule.generateStaticNewID();
        this.caption = caption;
        this.interfaces = interfaces.getSet();
        this.orderInterfaces = interfaces;

        setContextMenuAction(GROUP_CHANGE, new ContextMenuBinding(LocalizedString.create("{logics.property.groupchange}"), this::showGroupChange), Version.global());
        setContextMenuAction(ServerResponse.EDIT_OBJECT, LocalizedString.create("{logics.property.editobject}"), Version.global());

//        notFinalized.put(this, ExceptionUtils.getStackTrace());
    }

    private boolean showGroupChange(PropertyDrawView property, FormInstanceContext context) {
        return property.hasUserChangeAction(context) && !property.hasFlow(context, ChangeFlowType.NOGROUPCHANGE);
    }

    public final ImSet<T> interfaces;
    private final ImOrderSet<T> orderInterfaces;
    protected ImOrderSet<T> getOrderInterfaces() {
        return orderInterfaces;
    }

    public int getInterfaceCount() {
        return interfaces.size();
    }
    
    public ImOrderSet<T> getReflectionOrderInterfaces() {
        return orderInterfaces;
    }
    
    public ImOrderSet<T> getFriendlyOrderInterfaces() { 
        return orderInterfaces; 
    }

    public Type getInterfaceType(T propertyInterface) {
        return getInterfaceType(propertyInterface, ClassType.materializeChangePolicy);
    }

    public Type getWhereInterfaceType(T propertyInterface) {
        return getInterfaceType(propertyInterface, ClassType.wherePolicy);
    }

    public Type getInterfaceType(T propertyInterface, ClassType classType) {
        ValueClass valueClass = getInterfaceClasses(classType).get(propertyInterface);
        return valueClass != null ? valueClass.getType() : null;
    }

    public abstract boolean isDrawNotNull();

    /** Whether running the action, or changing the property, changes nothing but what is local */
    public abstract boolean ignoreReadOnlyPolicy();
    public boolean ignoreChangeSecurityPolicy;
    
    public String getName() {
        if (isNamed()) {
            return PropertyCanonicalNameParser.getName(canonicalName);
        }
        return null;
    }

    public static AppServerImage getDefaultImage(String name, AppServerImage.AutoName autoName, float rankingThreshold, boolean useDefaultIcon, ConnectionContext context) {
        return AppServerImage.createDefaultImage(rankingThreshold, name, AppServerImage.Style.PROPERTY, autoName,
                defaultContext -> useDefaultIcon ? AppServerImage.createPropertyImage(AppServerImage.ACTION, autoName).get(defaultContext) : null, context);
    }

    public String getNamespace() {
        if (isNamed()) {
            return PropertyCanonicalNameParser.getNamespace(canonicalName);
        }
        return null;
    }

    public String getCanonicalName() {
        return canonicalName;
    }

    public void setCanonicalName(String namespace, String name, List<ResolveClassSet> signature, ImOrderSet<T> signatureOrder) {
        assert name != null && namespace != null;
        assert canonicalName == null;

        this.canonicalName = PropertyCanonicalNameUtils.createName(namespace, name, signature);
    }

    public String getExtId() {
        return extId;
    }

    public void setExtId(String extId) {
        this.extId = extId;
    }

    final public boolean isNamed() {
        return canonicalName != null;
    }

    public static class ContextMenuBinding {
        public final LocalizedString caption;
        public final LA action;
        public final BiPredicate<PropertyDrawView, FormInstanceContext> show;

        public ContextMenuBinding(LocalizedString caption, BiPredicate<PropertyDrawView, FormInstanceContext> show) {
            this(caption, null, show);
        }

        public ContextMenuBinding(LocalizedString caption, LA action, BiPredicate<PropertyDrawView, FormInstanceContext> show) {
            this.caption = caption;
            this.action = action;
            this.show = show;
        }

        public boolean show(PropertyDrawView propertyDraw, FormInstanceContext context) {
            return show == null || show.test(propertyDraw, context);
        }
    }

    // what statements of modules bind to the property (ASON, ON), beside the items it is made with and the ones the start's
    // tasks add. Modules that do not require each other are parsed at once, so the bindings are NF, as a form's property's
    // are (PropertyDrawEntity), and go by the module order, not by the parse threads' timing : of two modules binding one
    // key or one event the later one wins, and an item bound to the context menu again stays as it was bound first - its
    // caption and its place -, as on a form. The items the property is made with go before every module's
    // (Version.global()), the ones the start's tasks add after them (Version.last())
    private final NFMap<KeyStroke, String> keyBindings = NFFact.map();
    private final NFOrderMap<String, ContextMenuBinding> contextMenuBindings = NFFact.orderMap();
    private final NFMap<String, ActionMapImplement<?, T>> eventActions = NFFact.map();

    public void setKeyAction(KeyStroke ks, String actionSID, Version version) {
        keyBindings.add(ks, actionSID, version);
    }

    public ImMap<KeyStroke, String> getKeyBindings() {
        return keyBindings.getMap();
    }

    public void setContextMenuAction(String actionSID, LocalizedString caption, Version version) {
        setContextMenuAction(actionSID, null, caption, version);
    }

    public void setContextMenuAction(String actionSID, LA contextMenuAction, LocalizedString caption, Version version) {
        setContextMenuAction(actionSID, new ContextMenuBinding(caption, contextMenuAction, null), version);
    }

    public void setContextMenuAction(String actionSID, ContextMenuBinding contextMenuBinding, Version version) {
        contextMenuBindings.add(actionSID, contextMenuBinding, version);
    }

    public ImOrderMap<String, ContextMenuBinding> getContextMenuBindings() {
        return contextMenuBindings.getListMap();
    }

    public void setEventAction(String eventActionSID, ActionMapImplement<?, T> eventActionImplement, Version version) {
        if(eventActionSID.equals(CHANGE_WYS)) { // CHANGE_WYS is deprecated since 5.0 and ignored, will be removed in 8.0
            startLog("WARNING! CHANGE_WYS is deprecated, use LIST clause in INPUT / DIALOG operator instead " + this);
            return;
        }

        eventActions.add(eventActionSID, eventActionImplement, version);
    }

    private ImMap<String, ActionMapImplement<?, T>> getEventActions() {
        return eventActions.getMap();
    }

    // actually protected (friend of PropertyMapImplement)
    public ActionMapImplement<?, T> getEventAction(String eventActionSID, ChangeEventScope defaultChangeEventScope, ImList<Property> viewProperties, String customChangeFunction) {
        ActionMapImplement<?, T> eventAction = getExplicitEventAction(eventActionSID);
        if (eventAction != null)
            return eventAction;

        assert CHANGE.equals(eventActionSID) || EDIT_OBJECT.equals(eventActionSID); // explicit event actions can be also CONTEXTMENU
        return getDefaultEventAction(eventActionSID, defaultChangeEventScope, viewProperties, customChangeFunction);
    }

    public ActionMapImplement<?, T> getExplicitEventAction(String eventActionSID) {
        return getEventActions().get(eventActionSID);
    }

    public abstract ActionMapImplement<?, T> getDefaultEventAction(String eventActionSID, ChangeEventScope defaultChangeEventScope, ImList<Property> viewProperties, String customChangeFunction);

    public boolean checkEquals() {
        return this instanceof Property;
    }

    public ImRevMap<T, T> getIdentityInterfaces() {
        return interfaces.toRevMap();
    }

    public boolean hasChild(ActionOrProperty prop) {
        return prop.equals(this);
    }

    public boolean hasNFChild(ActionOrProperty prop, Version version) {
        return hasChild(prop);
    }

    public ImOrderSet<ActionOrProperty> getActionOrProperties() {
        return SetFact.singletonOrder(this);
    }

    @Override
    public ImList<ActionOrPropertyClassImplement> getActionOrProperties(ImSet<ValueClassWrapper> valueClasses, ImMap<ValueClass, ImSet<ValueClassWrapper>> mapClasses, boolean isNoAny) {
        if(valueClasses.size() == 1) { // optimization primarily for DrillDown
            if(interfaces.size() == 1 && isInValueClassInterface(getOrderInterfaces(), valueClasses.toOrderSet(), isNoAny))
                return ListFact.singleton(createClassImplement(valueClasses.toOrderSet(), SetFact.singletonOrder(interfaces.single())));
            return ListFact.EMPTY();
        }

        return super.getActionOrProperties(valueClasses, mapClasses, isNoAny);
    }

    @Override
    public ImList<ActionOrPropertyClassImplement> calcActionOrProperties(ImSet<ValueClassWrapper> valueClasses, ImMap<ValueClass, ImSet<ValueClassWrapper>> mapClasses, boolean isNoAny) {
        return getActionOrProperties(FormEntity.getSubsets(valueClasses), isNoAny);
    }

    private ImList<ActionOrPropertyClassImplement> getActionOrProperties(ImCol<ImSet<ValueClassWrapper>> classLists, boolean isNoAny) {
        MList<ActionOrPropertyClassImplement> mResultList = ListFact.mList();
        for (ImSet<ValueClassWrapper> classes : classLists) {
            if (interfaces.size() == classes.size()) {
                final ImOrderSet<ValueClassWrapper> orderClasses = classes.toOrderSet();
                for (ImOrderSet<T> mapping : new ListPermutations<>(getOrderInterfaces())) {
                    if (isInValueClassInterface(mapping, orderClasses, isNoAny)) {
                        mResultList.add(createClassImplement(orderClasses, mapping));
                    }
                }
            }
        }
        return mResultList.immutableList();
    }

    private boolean isInValueClassInterface(ImOrderSet<T> mapping, ImOrderSet<ValueClassWrapper> orderClasses, boolean isNoAny) {
        // if isAny true for very abstract classes (for example Object) there are too many props added, which has a really bad performance
        int classCount = 0;
        for(ValueClassWrapper orderClass : orderClasses) {
            ValueClass valueClass = orderClass.valueClass;
            if(valueClass instanceof CustomClass)
                classCount += ((CustomClass) valueClass).getAllChildren().size();
        }
        boolean isAny = !isNoAny && classCount < 100;
        return isInInterface(mapping.mapOrderValues((i, value) -> orderClasses.get(i).valueClass.getUpSet()), isAny);
    }

    protected abstract ActionOrPropertyClassImplement<T, ?> createClassImplement(ImOrderSet<ValueClassWrapper> classes, ImOrderSet<T> mapping);

    public T getInterfaceById(int iID) {
        for (T inter : interfaces) {
            if (inter.getID() == iID) {
                return inter;
            }
        }

        return null;
    }

    protected boolean finalized = false;
    public void finalizeInit() {
        assert !finalized;
        finalized = true;
    }

//    private static ConcurrentHashMap<Property, String> notFinalized = new ConcurrentHashMap<Property, String>();

    private boolean finalizedChanges;

    protected void finalizeChanges() {
        eventActions.finalizeChanges();
        keyBindings.finalizeChanges();
        contextMenuBindings.finalizeChanges();
    }

    public void finalizeAroundInit() {
        super.finalizeAroundInit();

//        notFinalized.remove(this);
        // we need this synchronization since property finalization first marks modules, and only then reads all properties (so property can be finalized twice)
        // the same approach is used in FormEntity
        if(!finalizedChanges) {
            synchronized (this) { // in theory there can be separate lock, but for now there is no need for this
                if(!finalizedChanges) {
                    finalizeChanges();
                    finalizedChanges = true;
                }
            }
        }
    }

    public void prereadCaches() {
        getInterfaceClasses(ClassType.strictPolicy);
        getInterfaceClasses(ClassType.signaturePolicy);
    }

    protected abstract ImCol<Pair<ActionOrProperty<?>, LinkType>> calculateLinks(boolean events);

    public ImOrderSet<Link> links; // public for preread multithread optimization
    @ManualLazy
    public ImOrderSet<Link> getSortedLinks(boolean events) { // чисто для лексикографики
        if(links==null)
            links = calculateLinks(events).mapMergeSetValues(value -> new Link(ActionOrProperty.this, value.first, value.second)).sortSet(BusinessLogics.linkToComparator); // sorting for determenism, no need to cache because it's called once for each property
        return links;
    }
    public void dropLinks() {
        links = null;
    }
    public abstract ImSet<SessionProperty> getSessionCalcDepends(boolean events);

    public abstract ImSet<OldProperty> getParseOldDepends(); // именно так, а не через getSessionCalcDepends, так как может использоваться до инициализации логики

    public ImSet<OldProperty> getOldDepends() {
        // без событий, так как либо используется в глобальных событиях когда вычисляемые события \ удаления отдельно отрабатываются
        // в локальных же событиях вычисляемые и должны браться на начало сессии
        return getSessionCalcDepends(false).mapMergeSetValues(SessionProperty::getOldProperty);
    }

    // hack, that's why in separate methods
    public <V> ImRevMap<T, V> getMapInterfaces(final ImOrderSet<V> list) {
        return getOrderInterfaces().mapOrderRevValues((i, value) -> list.get(i));
    }
    public <V> ImRevMap<T, V> getMapInterfaces(final ImOrderSet<V> list, int offset) {
        ImOrderSet<T> orderInterfaces = getOrderInterfaces();
        return orderInterfaces.subOrder(offset, orderInterfaces.size()).mapOrderRevValues((i, value) -> list.get(i));
    }

    public boolean drillDownInNewSession() {
        return false;
    }

    protected static <T extends PropertyInterface> ImMap<T, ResolveClassSet> getPackedSignature(ImOrderSet<T> interfaces, List<ResolveClassSet> signature) {
        return interfaces.mapList(ListFact.fromJavaList(signature)).removeNulls();
    }

    public void setExplicitClasses(ImOrderSet<T> interfaces, List<ResolveClassSet> signature) {
        this.explicitClasses = getPackedSignature(interfaces, signature);

//        checkExplicitInterfaces();
    }
    
    public String getPID() {
        return "p" + ID;
    }
    
    public String getSID() {
        return canonicalName != null ? canonicalName : getPID(); 
    }
    
    public String getTopName() {
        if (debugInfo != null) {
            return debugInfo.getTopName();
        }
        return null;
    }
    
    public LocalizedString getTopCaption() {
        if (debugInfo != null) {
            return debugInfo.getTopCaption();
        }
        return null;
    }

    public boolean isLocal() {
        return local;
    }

    public void setLocal(boolean local) {
        this.local = local;
    }

    protected ImMap<T, ResolveClassSet> explicitClasses; // без nulls

    public interface Checker<V> {
        void checkEquals(Object object, V expl, V calc);
    }

    protected BaseLogicsModule getBaseLM() {
        return ThreadLocalContext.getBaseLM();
    }

    protected BusinessLogics getBusinessLogics() {
        return ThreadLocalContext.getBusinessLogics();
    }

    public static <T, V> ImMap<T, V> getExplicitCalcInterfaces(ImSet<T> interfaces, ImMap<T, V> explicitInterfaces, Callable<ImMap<T,V>> calcInterfaces, Object object, Checker<V> checker) {
        
        ImMap<T, V> inferred = null;
        if (explicitInterfaces != null)
            inferred = explicitInterfaces;

        if (inferred == null || inferred.size() < interfaces.size() || checker != null) {
            try {
                ImMap<T, V> calcInferred = calcInterfaces.call();
                if (calcInferred == null) {
                    return null;
                }
                if (inferred == null)
                    inferred = calcInferred;
                else {
                    if (checker != null) checkExplicitCalcInterfaces(checker, object, inferred, calcInferred);
                    inferred = calcInferred.override(inferred); // тут возможно replaceValues достаточно, но не так просто оценить
                }
            } catch (Exception e) {
                throw Throwables.propagate(e);
            }
        }
        return inferred;
    }

    private static  <T, V> void checkExplicitCalcInterfaces(Checker<V> checker, Object object, ImMap<T, V> inferred, ImMap<T, V> calcInferred) {
        for(int i=0, size = inferred.size(); i<size; i++) {
            T key = inferred.getKey(i);
            V calcValue = calcInferred.get(key);
            V inferValue = inferred.getValue(i);
            checker.checkEquals(object, inferValue, calcValue);
        }
    }

    public abstract void checkExplicitInterfaces();

    protected static void checkExplicitInterfaces(String typeCheck, Object object, ExClassSet expl, ExClassSet calc) {
        boolean onlyObjects = true;
        ResolveClassSet resExpl = ExClassSet.fromEx(expl);
        ResolveClassSet resCalc = ExClassSet.fromEx(calc);
        if(resExpl == null)
            return;
        if(resCalc == null || calc.orAny) {
            if(!(onlyObjects && resExpl instanceof DataClass)) {
                ServerLoggers.systemLogger.info(typeCheck + " MISSING " + (resExpl instanceof DataClass ? "DATA " : "OBJECT ") + object + ", CALC : " + calc + ", INF : " + expl);
            }

            return;
        }

        AndClassSet explAnd = resExpl.toAnd();
        AndClassSet calcAnd = resCalc.toAnd();
        if(explAnd.containsAll(calcAnd, true)) // && calcAnd.containsAll(explAnd, false);
            return;

        if(!(onlyObjects && resExpl instanceof DataClass && resCalc instanceof DataClass))
            ServerLoggers.systemLogger.info(typeCheck + " INCORRECT " + (resExpl instanceof DataClass && resCalc instanceof DataClass ? "DATA " : "OBJECT ") + object + ", CALC : " + calc + ", INF : " + expl);
    }

    public String getChangeExtSID() {
        return null;
    }

    public interface DefaultProcessor {
        // из-за inherit entity и view могут быть другого свойства
        void proceedDefaultDraw(PropertyDrawEntity entity, FormEntity form, Version version);
        default void proceedDefaultDesign(PropertyDrawView propertyView, Version version) {
        }
    }

    // + caption, который одновременно и draw и не draw
    public static class DrawOptions {
        
        // свойства, но пока реализовано как для всех
        private Integer charWidth;
        private Integer valueWidth;
        private Integer valueHeight;
        private Integer captionWidth;
        private Integer captionHeight;
        private Boolean valueFlex;

        // свойства, но пока реализовано как для всех
        private LocalizedString pattern;
        private LocalizedString regexp;
        private LocalizedString regexpMessage;
        private Boolean echoSymbols;

        // действия, но пока реализовано как для всех
        private Boolean askConfirm;
        private String askConfirmMessage;

        // свойства, но пока реализовано как для всех
        private String eventID;

        // для всех
        private Compare defaultCompare;

        // для всех
        private InputBindingEvent changeKey;
        private Boolean showChangeKey;
        private InputBindingEvent changeMouse;
        private Boolean showChangeMouse;

        // для всех
        private ClassViewType viewType;
        private String customEditorFunction;
        private PivotOptions pivotOptions;

        private Boolean sticky;
        private Boolean sync;

        private String extId;

        // для всех 
        private ImList<DefaultProcessor> processors = ListFact.EMPTY();
        
        public void proceedDefaultDraw(PropertyDrawEntity<?, ?> entity, FormEntity form, Version version) {
            if(viewType != null)
                entity.setViewType(viewType, form, version);
            if(customEditorFunction != null)
                entity.setCustomChangeFunction(customEditorFunction, version);
            if(askConfirm != null)
                entity.setAskConfirm(askConfirm, version);
            if(askConfirmMessage != null)
                entity.setAskConfirmMessage(askConfirmMessage, version);
            if(eventID != null)
                entity.setEventID(eventID, version);

            for(DefaultProcessor processor : processors)
                processor.proceedDefaultDraw(entity, form, version);

            if(form.view != null) // can be non-interactive
                proceedDefaultDesign(entity.view, version);
        }

        public void proceedDefaultDesign(PropertyDrawView propertyView, Version version) {
            if(charWidth != null)
                propertyView.setCharWidth(charWidth, version);
            if(valueFlex != null)
                propertyView.setValueFlex(valueFlex, version);
            if(valueWidth != null)
                propertyView.setValueWidth(valueWidth, version);
            if(valueWidth != null)
                propertyView.setValueHeight(valueHeight, version);
            if(captionWidth != null)
                propertyView.setCaptionWidth(captionWidth, version);
            if(captionHeight != null)
                propertyView.setCaptionHeight(captionHeight, version);
            if(changeKey != null)
                propertyView.setChangeKey(changeKey, version);
            if(showChangeKey != null)
                propertyView.setShowChangeKey(showChangeKey, version);
            if(changeMouse != null)
                propertyView.setChangeMouse(changeMouse, version);
            if(showChangeMouse != null)
                propertyView.setShowChangeMouse(showChangeMouse, version);

            if(pattern != null)
                propertyView.setPattern(pattern, version);
            if(regexp != null)
                propertyView.setRegexp(regexp, version);
            if(regexpMessage != null)
                propertyView.setRegexpMessage(regexpMessage, version);

            if(echoSymbols != null)
                propertyView.setEchoSymbols(echoSymbols, version);

            if(defaultCompare != null)
                propertyView.setDefaultCompare(defaultCompare, version);

            if(sticky != null)
                propertyView.setSticky(sticky, version);
            if(sync != null)
                propertyView.setSync(sync, version);

            for(DefaultProcessor processor : processors)
                processor.proceedDefaultDesign(propertyView, version);
        }
        
        public void inheritDrawOptions(DrawOptions options) {
            if(charWidth == null)
                setCharWidth(options.charWidth);

            if(defaultCompare == null)
                setDefaultCompare(options.defaultCompare);

            if(pattern == null)
                setPattern(options.pattern);
            if(regexp == null)
                setRegexp(options.regexp);
            if(regexpMessage == null)
                setRegexpMessage(options.regexpMessage);
            if(echoSymbols == null)
                setEchoSymbols(options.echoSymbols);
            
            if(askConfirm == null)
                setAskConfirm(options.askConfirm);
            if(askConfirmMessage == null)
                setAskConfirmMessage(options.askConfirmMessage);
            
            if(eventID == null)
                setEventID(options.eventID);
            
            if(changeKey == null)
                setChangeKey(options.changeKey);
            if(showChangeKey == null)
                setShowChangeKey(options.showChangeKey);
            if(changeMouse == null)
                setChangeMouse(options.changeMouse);
            if(showChangeMouse == null)
                setShowChangeMouse(options.showChangeMouse);

            if(viewType == null)
                setViewType(options.viewType);
            if(pivotOptions == null)
                setPivotOptions(options.pivotOptions);
            if(sticky == null)
                setSticky(options.sticky);
            if(sync == null)
                setSync(options.sync);
            if(extId == null)
                setExtId(options.extId);
            
            processors = options.processors.addList(processors);
        }

        // setters
        
        public void addProcessor(DefaultProcessor processor) {
            processors = processors.addList(processor);
        }

        public Compare getDefaultCompare() {
            return defaultCompare;
        }

        public void setDefaultCompare(String defaultCompare) {
            this.defaultCompare = ActionOrPropertyUtils.stringToCompare(defaultCompare);
        }

        public void setDefaultCompare(Compare defaultCompare) {
            this.defaultCompare = defaultCompare;
        }


        public void setCharWidth(Integer charWidth) {
            this.charWidth = charWidth;
        }
        public void setValueFlex(Boolean flex) {
            this.valueFlex = flex;
        }

        public void setPattern(LocalizedString pattern) {
            this.pattern = pattern;
        }

        public void setRegexp(LocalizedString regexp) {
            this.regexp = regexp;
        }

        public void setRegexpMessage(LocalizedString regexpMessage) {
            this.regexpMessage = regexpMessage;
        }

        public void setEchoSymbols(Boolean echoSymbols) {
            this.echoSymbols = echoSymbols;
        }

        public void setAskConfirm(Boolean askConfirm) {
            this.askConfirm = askConfirm;
        }

        public void setAskConfirmMessage(String askConfirmMessage) {
            this.askConfirmMessage = askConfirmMessage;
        }

        public void setEventID(String eventID) {
            this.eventID = eventID;
        }

        public void setChangeKey(InputBindingEvent changeKey) {
            this.changeKey = changeKey;
        }

        public void setShowChangeKey(Boolean showChangeKey) {
            this.showChangeKey = showChangeKey;
        }

        public void setChangeMouse(InputBindingEvent changeMouse) {
            this.changeMouse = changeMouse;
        }

        public void setShowChangeMouse(Boolean showChangeMouse) {
            this.showChangeMouse = showChangeMouse;
        }

        public void setViewType(ClassViewType viewType) {
            this.viewType = viewType;
        }

        public void setCustomEditorFunction(String customEditorFunction) {
            this.customEditorFunction = customEditorFunction;
        }

        public void setPivotOptions(PivotOptions pivotOptions) {
            this.pivotOptions = pivotOptions;
        }

        public void setSticky(Boolean sticky) {
            this.sticky = sticky;
        }

        public void setSync(Boolean sync) {
            this.sync = sync;
        }

        public void setExtId(String extId) {
            this.extId = extId;
        }
    }

    public DrawOptions drawOptions = new DrawOptions();
    
    protected ApplyGlobalEvent event;
    // важно кэшировать так как equals'ов пока нет, а они важны (в общем то только для Stored, и для RemoveClasses )
    public ApplyGlobalEvent getApplyEvent() {
        return null;        
    }

    protected boolean checkProps(ImCol<? extends PropertyInterfaceImplement<T>> col) {
        return col.filterCol(element -> !interfaces.containsAll(element.getInterfaces())).isEmpty();
    }
    protected boolean checkActions(ImCol<ActionMapImplement<?, T>> col) {
        return col.filterCol(element -> !interfaces.containsAll(element.mapping.valuesSet())).isEmpty();
    }
}
