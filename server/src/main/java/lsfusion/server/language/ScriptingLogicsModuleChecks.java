package lsfusion.server.language;

import lsfusion.interop.form.DockedWindowFormType;
import lsfusion.interop.form.WindowFormType;
import lsfusion.server.logics.form.interactive.ManageSessionType;
import lsfusion.server.logics.form.interactive.action.edit.FormSessionScope;
import lsfusion.server.base.Custom;

import lsfusion.server.base.version.ComplexLocation;
import lsfusion.server.base.version.NeighbourComplexLocation;
import lsfusion.server.base.version.Version;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.mutable.MExclMap;
import lsfusion.server.data.expr.formula.SQLSyntaxType;
import lsfusion.server.data.expr.query.PartitionType;
import lsfusion.server.data.type.ConcatenateType;
import lsfusion.server.data.type.Type;
import lsfusion.server.language.ScriptingLogicsModule.FormActionProps;
import lsfusion.server.language.ScriptingLogicsModule.GroupingType;
import lsfusion.server.language.ScriptingLogicsModule.LAPWithParams;
import lsfusion.server.language.ScriptingLogicsModule.LPWithParams;
import lsfusion.server.language.ScriptingLogicsModule.TypedParameter;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.metacode.MetaCodeFragment;
import lsfusion.server.language.property.LP;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.action.flow.ListCaseAction;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.logics.classes.data.TSQueryClass;
import lsfusion.server.logics.classes.data.TSVectorClass;
import lsfusion.server.logics.classes.data.file.AJSONClass;
import lsfusion.server.logics.classes.data.file.FileClass;
import lsfusion.server.logics.classes.data.integral.IntegerClass;
import lsfusion.server.logics.classes.data.integral.IntegralClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.open.MappedForm;
import lsfusion.server.logics.form.open.ObjectSelector;
import lsfusion.server.logics.form.stat.SelectTop;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.group.Group;
import lsfusion.server.logics.navigator.NavigatorElement;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.navigator.window.FormsWindow;
import lsfusion.server.logics.navigator.window.NavigatorWindow;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.cases.CaseUnionProperty;
import lsfusion.server.logics.property.classes.infer.AlgType;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.classes.infer.ExClassSet;
import lsfusion.server.logics.property.classes.infer.InferType;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import lsfusion.server.physics.dev.id.name.PropertyCanonicalNameUtils;
import lsfusion.server.physics.dev.id.resolve.*;
import lsfusion.server.physics.exec.db.table.ImplementTable;

import java.util.*;

import static lsfusion.server.physics.dev.id.resolve.SignatureMatcher.isClassesSoftCompatible;

public class ScriptingLogicsModuleChecks {
    private final ScriptingLogicsModule LM;
    private final ScriptingErrorLog errLog;
    private final ScriptParser parser;
    
    public ScriptingLogicsModuleChecks(ScriptingLogicsModule LM) {
        this.LM = LM;
        this.errLog = LM.getErrLog();
        this.parser = LM.getParser();
    } 
    
    public void checkGroup(Group group, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (group == null) {
            errLog.emitGroupNotFoundError(parser, name);
        }
    }

    public void checkClass(ValueClass cls, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (cls == null) {
            errLog.emitClassNotFoundError(parser, name);
        }
    }

    public void checkProperty(LP<?> lp, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (lp == null) {
            errLog.emitPropertyNotFoundError(parser, name);
        }
    }

    public void checkAction(LA<?> lp, String name, List<ResolveClassSet> signature, boolean orPropertyMessage) throws ScriptingErrorLog.SemanticErrorException {
        if (lp == null) {
            String displayName = PropertyCanonicalNameUtils.createName(null, name, signature);
            if(orPropertyMessage)
                errLog.emitPropertyOrActionNotFoundError(parser, displayName);
            else
                errLog.emitActionNotFoundError(parser, displayName);
        }
    }

    public void checkModule(LogicsModule module, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (module == null) {
            errLog.emitModuleNotFoundError(parser, name);
        }
    }

    public void checkNamespace(String namespaceName) throws ScriptingErrorLog.SemanticErrorException {
        if (!LM.getNamespaceToModules().containsKey(namespaceName)) {
            errLog.emitNamespaceNotFoundError(parser, namespaceName);
        }
    }

    public void checkWindow(AbstractWindow window, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (window == null) {
            errLog.emitWindowNotFoundError(parser, name);
        }
    }

    // only a window declared FORMS holds forms: what is written about one is an error anywhere else, and
    // `what` is the construction that was written
    public void checkFormsWindow(AbstractWindow window, String name, String what) throws ScriptingErrorLog.SemanticErrorException {
        if (!(window instanceof FormsWindow)) {
            errLog.emitNotFormsWindowError(parser, name, what);
        }
    }

    // LIST of an object INPUT or DIALOG asks for : the value shown for each object offered, so it has to use the object
    public void checkObjectList(LPWithParams list, List<TypedParameter> context, int objectParam) throws ScriptingErrorLog.SemanticErrorException {
        TypedParameter object = context.get(objectParam);
        if (object.cls instanceof DataClass) // DIALOG alone gets here with it, and checkDialogList refuses any LIST of such an object
            return;
        if (!list.usedParams.contains(objectParam))
            errLog.emitListWithoutObjectError(parser, object.paramName);
        Type type = LM.getTypeByParamProperty(list, context);
        if (type != null && !(type instanceof DataClass))
            errLog.emitListOfObjectsError(parser, object.paramName);
    }

    // WHERE of INPUT chooses among what is offered : the objects of the custom class, or the values of the LIST expression over
    // its own parameters. So it has to use the object, or one of those parameters, and not by itself : a parameter alone has a
    // value for all that is offered
    public void checkInputWhere(LPWithParams where, LAPWithParams list, List<TypedParameter> listContext, int contextSize, boolean builtInClass) throws ScriptingErrorLog.SemanticErrorException {
        if (builtInClass && !(list instanceof LPWithParams))
            errLog.emitInputWhereWithoutListError(parser);
        if (where.getLP() == null || where.usedParams.stream().noneMatch(param -> param >= contextSize && (!builtInClass || list.usedParams.contains(param))))
            errLog.emitInputWhereWithoutObjectError(parser, builtInClass ? null : listContext.get(contextSize).paramName);
    }

    // only one object of a custom class, alone in its group, can be typed in without opening the form (LogicsModule.addDialogInputAProp)
    public <O extends ObjectSelector> void checkDialogList(MappedForm<O> mapped, List<FormActionProps> props) throws ScriptingErrorLog.SemanticErrorException {
        boolean hasList = false;
        List<O> inputObjects = new ArrayList<>();
        for (int i = 0; i < props.size(); i++) {
            if (props.get(i).out)
                inputObjects.add(mapped.objects.get(i));
            hasList |= props.get(i).listProp != null;
        }
        if (hasList && !(inputObjects.size() == 1 && mapped.form.isSingleCustomObject(inputObjects.get(0))))
            errLog.emitDialogListError(parser);
    }

    // SHOW ... ACTIVATE shows the form that is already open, exactly as it is, so everything the open carries for a
    // NEW form has nowhere to go. Refusing to compile is the only honest answer: opening anyway would ignore the
    // objects asked for, and activating anyway would show the wrong ones
    public void checkShowActivate(WindowFormType windowType, Boolean syncType, boolean hasObjects, boolean hasContextFilters,
                                  boolean readOnly, FormSessionScope sessionScope, boolean hasInitAction,
                                  boolean checkOnOk, ManageSessionType manageSession, Boolean noCancel) throws ScriptingErrorLog.SemanticErrorException {
        if (!(windowType instanceof DockedWindowFormType))
            errLog.emitActivateNotAllowedError(parser, "without WINDOW - only a form opened into a FORMS window can be activated instead");
        if (!Boolean.FALSE.equals(syncType))
            errLog.emitActivateNotAllowedError(parser, "without NOWAIT - a synchronous open waits for a result that a form already open does not give");
        if (hasObjects)
            errLog.emitActivateNotAllowedError(parser, "with OBJECTS");
        if (hasContextFilters)
            errLog.emitActivateNotAllowedError(parser, "with FILTERS");
        if (readOnly)
            errLog.emitActivateNotAllowedError(parser, "with READONLY");
        if (sessionScope != FormSessionScope.OLDSESSION)
            errLog.emitActivateNotAllowedError(parser, "with a session option");
        if (hasInitAction)
            errLog.emitActivateNotAllowedError(parser, "with an initialization block - it runs only when a form is opened");
        if (checkOnOk)
            errLog.emitActivateNotAllowedError(parser, "with CHECK");
        if (manageSession != ManageSessionType.AUTO)
            errLog.emitActivateNotAllowedError(parser, "with a session management option");
        if (noCancel != FormEntity.DEFAULT_NOCANCEL)
            errLog.emitActivateNotAllowedError(parser, "with a cancel option");
    }

    // checked where CLOSE is read and not where the window is built, because NOCLOSE arrives as a number too
    // a TABBED window draws every form it holds at once, so nothing in it is ever displaced and there is nothing for
    // a close policy to act on. Only when the two are said together, though - a later EXTEND that turns a window over
    // leaves the option it no longer needs behind, the same way a CUSTOM component does
    public void checkFormsClose(boolean single, Integer closeDelay) throws ScriptingErrorLog.SemanticErrorException {
        if (!single && closeDelay != null)
            errLog.emitFormsCloseNotAllowedError(parser);
    }

    public void checkFormCloseDelay(int closeDelay) throws ScriptingErrorLog.SemanticErrorException {
        if (closeDelay < 0 || closeDelay > FormsWindow.MAX_CLOSE_DELAY) {
            errLog.emitFormCloseDelayError(parser, closeDelay, FormsWindow.MAX_CLOSE_DELAY);
        }
    }

    public void checkFormAddress(String formId, String formName, String windowName) throws ScriptingErrorLog.SemanticErrorException {
        if (formId == null && formName == null && windowName == null) {
            errLog.emitEmptyFormAddressError(parser);
        }
    }

    public void checkNativeWindowCustom(String name, boolean nativeWithCustom) throws ScriptingErrorLog.SemanticErrorException {
        if (nativeWithCustom) {
            errLog.emitNativeWindowCustomError(parser, name);
        }
    }

    // only a LITERAL is classified: a property's text is computed, and the view that draws it is chosen once, before
    // any value arrives - see Custom for the two vocabularies, a window's being the narrower one
    public void checkWindowCustom(String name, String custom) throws ScriptingErrorLog.SemanticErrorException {
        if (custom != null && !Custom.isReactComponent(custom) && !Custom.isHtmlTemplate(custom)) {
            errLog.emitWindowCustomError(parser, name, custom);
        }
        checkCustomLength("window", name, custom);
    }

    // said here rather than let the client meet it: a written value longer than one modified-UTF string is not
    // refused when it is serialized but thrown, on every client that connects
    public void checkCustomLength(String what, String name, String custom) throws ScriptingErrorLog.SemanticErrorException {
        if (Custom.isTooLong(custom)) {
            errLog.emitCustomTooLongError(parser, what, name, custom.length());
        }
    }

    // a native window a component may draw is drawn from what the running application put in it - the forms open in the
    // forms window, the messages logged in the log window -, and the navigator's windows a component lays out exist only
    // on the client too: a template would have to name those, and a property would have nothing to compute that the
    // component cannot compute itself
    public void checkComponentOnlyCustom(String what, String name, String custom, boolean property) throws ScriptingErrorLog.SemanticErrorException {
        if (property || !Custom.isReactComponent(custom)) {
            errLog.emitComponentOnlyCustomError(parser, what, name);
        }
        checkCustomLength(what, name, custom); // the other window path checks it, and the throw it prevents is the same one
    }

    public void checkNavigatorElement(NavigatorElement element, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (element == null) {
            errLog.emitNavigatorElementNotFoundError(parser, name);
        }
    }

    public void checkTable(ImplementTable table, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (table == null) {
            errLog.emitTableNotFoundError(parser, name);
        }
    }

    public void checkForm(FormEntity form, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (form == null) {
            errLog.emitFormNotFoundError(parser, name);
        }
    }

    public void checkMetaCodeFragment(MetaCodeFragment code, String name) throws ScriptingErrorLog.SemanticErrorException {
        if (code == null) {
            errLog.emitMetaCodeFragmentNotFoundError(parser, name);
        }
    }

    public void checkParamCount(LAP<?, ?> mainProp, int paramCount) throws ScriptingErrorLog.SemanticErrorException {
        if (mainProp.getActionOrProperty().interfaces.size() != paramCount) {
            errLog.emitParamCountError(parser, mainProp, paramCount);
        }
    }

    public void checkPropertyValue(LP<?> property, Map<Property<?>, String> alwaysNullProperties) {
        if (!property.property.checkAlwaysNull(false) && !alwaysNullProperties.containsKey(property.property)) {
            String path = parser.getCurrentScriptPath(LM.getName(), parser.getCurrentParserLineNumber(), 0, "\n\t\t\t");
            String location = path + ":" + (parser.getCurrentParser().input.LT(1).getCharPositionInLine() + 1);
            alwaysNullProperties.put(property.property, location);
        }
    }

    public void checkDuplicateClass(String className) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(className, "class", new ModuleClassFinder());
    }

    public void checkDuplicateGroup(String groupName) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(groupName, "group", new ModuleGroupFinder());
    }

    public void checkDuplicateWindow(String windowName) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(windowName, "window", new ModuleWindowFinder(LM));
    }

    public void checkDuplicateNavigatorElement(String navigatorElementName) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(navigatorElementName, "navigator element", new ModuleNavigatorElementFinder(LM));
    }

    public void checkDuplicateForm(String formName) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(formName, "form", new ModuleFormFinder());
    }

    public void checkDuplicateMetaCodeFragment(String metacodeName, int paramCnt) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(metacodeName, "meta code", new ModuleMetaCodeFragmentFinder(), paramCnt);
    }

    public void checkDuplicateTable(String tableName) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(tableName, "table", new ModuleTableFinder());
    }

    private <E, P> void checkDuplicateElement(String elementName, String type, ModuleFinder<E, P> finder) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(elementName, type, finder, null);
    }

    public void checkDuplicateProperty(String propName, List<ResolveClassSet> signature) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(propName, "property", new ModuleEqualLPFinder(true), signature);
    }

    public void checkDuplicateAction(String propName, List<ResolveClassSet> signature) throws ScriptingErrorLog.SemanticErrorException {
        checkDuplicateElement(propName, "action", new ModuleEqualLAFinder(), signature);
    }

    private <E, P> void checkDuplicateElement(String elementName, String type, ModuleFinder<E, P> finder, P param) throws ScriptingErrorLog.SemanticErrorException {
        NamespaceElementFinder<E, P> nsFinder = new NamespaceElementFinder<>(finder, LM.getRequiredModules(LM.getNamespace()));
        List<NamespaceElementFinder.FoundItem<E>> foundItems = nsFinder.findInNamespace(LM.getNamespace(), elementName, param);
        if (!foundItems.isEmpty()) {
            errLog.emitAlreadyDefinedError(parser, type, elementName, foundItems);
        }
    }
    
    public void checkPropertyTypes(List<LPWithParams> properties, String errMsgPropType) throws ScriptingErrorLog.SemanticErrorException {
        LP<?> lp1 = properties.get(0).getLP();
        if(lp1 == null)
            return;
        Property<?> prop1 = lp1.property;
        for (int i = 1; i < properties.size(); i++) {
            LP<?> lp2 = properties.get(i).getLP();
            if(lp2 == null)
                return;
            Property<?> prop2 = lp2.property;
            if (prop1.getType() != null && prop2.getType() != null && prop1.getType().getCompatible(prop2.getType()) == null) {
                errLog.emitIncompatibleTypesError(parser, errMsgPropType);
            }
        }
    }

    public void checkStaticClassConstraints(boolean isAbstract, List<String> instNames, List<LocalizedString> instCaptions) throws ScriptingErrorLog.SemanticErrorException {
        assert instCaptions.size() == instNames.size();
        if (isAbstract && !instNames.isEmpty()) {
            errLog.emitAbstractClassInstancesDefError(parser);
        }

        Set<String> names = new HashSet<>();
        for (String name : instNames) {
            if (names.contains(name)) {
                errLog.emitAlreadyDefinedError(parser, "instance", name);
            }
            names.add(name);
        }
    }

    public void checkClassParents(List<String> parents) throws ScriptingErrorLog.SemanticErrorException {
        Set<ValueClass> parentsSet = new HashSet<>();
        for (String parentName : parents) {
            ValueClass valueClass = LM.findClass(parentName);
            if (!(valueClass instanceof CustomClass)) {
                errLog.emitBuiltInClassAsParentError(parser, parentName);
            }

            if (parentsSet.contains(valueClass)) {
                errLog.emitDuplicateClassParentError(parser, parentName);
            }
            parentsSet.add(valueClass);
        }
    }


    public void checkNotCIInExpr(ScriptingLogicsModule.LPNotExpr lcp) throws ScriptingErrorLog.SemanticErrorException {
        if (lcp instanceof ScriptingLogicsModule.LPContextIndependent) {
            errLog.emitCIInExprError(parser);
        }
    }
    public void checkNotTLAInExpr(LPWithParams lp, ScriptingLogicsModule.LPNotExpr lcp) throws ScriptingErrorLog.SemanticErrorException {
        if (lcp instanceof ScriptingLogicsModule.LPTrivialLA) {
            ScriptingErrorLog.SemanticErrorException error = ((ScriptingLogicsModule.LPTrivialLA) lcp).error;
            if (error != null)
                throw error;
            if (lp == null)
                errLog.emitLAInExprError(parser);
        }
    }
    public void checkNotCIDInExpr(ScriptingLogicsModule.LPNotExpr lcp) throws ScriptingErrorLog.SemanticErrorException {
        if (lcp instanceof ScriptingLogicsModule.LPCompoundID) {
            ScriptingLogicsModule.LPCompoundID compoundID = (ScriptingLogicsModule.LPCompoundID) lcp;
            if (compoundID.error != null) {
                // the error is made wherever such a name is met, also where it then turns out to name something else (an alias in
                // ORDERS, a class in INPUT), so the static objects of that name are looked up only here, where the error is thrown
                List<String> staticObjectClassNames = LM.getStaticObjectClassNames(compoundID.name);
                if (!staticObjectClassNames.isEmpty())
                    errLog.addStaticObjectHint(parser, compoundID.error, compoundID.name, staticObjectClassNames);
                throw compoundID.error;
            }
        }
    }

    public void checkFormulaClass(ValueClass cls) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof DataClass)) {
            errLog.emitFormulaReturnClassError(parser, cls.getParsedName());
        }
    }

    public void checkInputDataClass(ValueClass cls) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof DataClass)) {
            errLog.emitInputDataClassError(parser, cls.getParsedName());
        }
    }

    public void checkChangeClassActionClass(ValueClass cls, String className) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof ConcreteCustomClass)) {
            errLog.emitChangeClassActionClassError(parser, className);
        }
    }

    public void checkSingleImplementation(List<SQLSyntaxType> types) throws ScriptingErrorLog.SemanticErrorException {
        Set<SQLSyntaxType> foundTypes = new HashSet<>();
        for (SQLSyntaxType type : types) {
            if (!foundTypes.add(type)) {
                errLog.emitFormulaMultipleImplementationError(parser, type);
            }
        }
    }

    public void checkFormulaParameters(Set<Integer> params) throws ScriptingErrorLog.SemanticErrorException {
        for (int param : params) {
            if (param == 0 || param > params.size()) {
                errLog.emitFormulaParamIndexError(parser, param, params.size());
            }
        }
    }

    public void checkNamedParams(LAP<?, ?> property, List<String> namedParams) throws ScriptingErrorLog.SemanticErrorException {
        int interfaceCnt = property.getActionOrProperty().interfaces.size();
        if (interfaceCnt != namedParams.size() && !namedParams.isEmpty()) {
            errLog.emitNamedParamsError(parser, namedParams, interfaceCnt);
        }
    }

    public void checkParamsClasses(List<TypedParameter> params, List<ResolveClassSet> signature) throws ScriptingErrorLog.SemanticErrorException {
        if (!params.isEmpty()) {
            assert params.size() == signature.size();
            for (int i = 0; i < params.size(); ++i) {
                ValueClass paramClass = params.get(i).cls;
                String paramName = params.get(i).paramName;
                if (paramClass != null && !SignatureMatcher.isClassesSoftCompatible(paramClass.getResolveSet(), signature.get(i))) {
                    errLog.emitWrongPropertyParameterError(parser, paramName, paramClass.toString(), signature.get(i).toString());
                }
            }
        }
    }
    
    public <T> void checkDistinctParameters(List<T> params) throws ScriptingErrorLog.SemanticErrorException {
        Set<T> paramsSet = new HashSet<>(params);
        if (paramsSet.size() < params.size()) {
            errLog.emitDistinctParamNamesError(parser);
        }
    }

    public void checkDistinctParametersList(List<LPWithParams> lps) throws ScriptingErrorLog.SemanticErrorException {
        for (LPWithParams lp : lps) {
            checkDistinctParameters(lp.usedParams);
        }
    }

    public void checkMetaCodeParamCount(MetaCodeFragment code, int paramCnt) throws ScriptingErrorLog.SemanticErrorException {
        if (code.parameters.size() != paramCnt) {
            errLog.emitParamCountError(parser, code.parameters.size(), paramCnt);
        }
    }

    public void checkGPropAggregateConsistence(GroupingType type, List<LPWithParams> mainProps) throws ScriptingErrorLog.SemanticErrorException {
        int aggrParamsCnt = mainProps.size();
        if (type != GroupingType.CONCAT && type != GroupingType.LAST && !(type instanceof ScriptingLogicsModule.CustomGroupingType) && aggrParamsCnt > 1) {
            errLog.emitMultipleAggrGPropError(parser, type);
        }
        if (type == GroupingType.CONCAT && aggrParamsCnt != 2 && !(mainProps.get(0).getLP().property.getType() instanceof AJSONClass)) {
            errLog.emitConcatAggrGPropError(parser);
        }
    }

    public void checkGPropSumConstraints(GroupingType type, ScriptingLogicsModule.LPWithParams mainProp) throws ScriptingErrorLog.SemanticErrorException {
        if (type == GroupingType.SUM && mainProp.getLP() != null) {
            if (!(mainProp.getLP().property.getType() instanceof IntegralClass)) {
                errLog.emitNonIntegralSumArgumentError(parser);
            }
        }
    }

    public void checkGPropAggrConstraints(GroupingType type, List<LPWithParams> mainProps, List<ScriptingLogicsModule.LPWithParams> groupProps) throws ScriptingErrorLog.SemanticErrorException {
        if (type == GroupingType.AGGR || type == GroupingType.NAGGR) {
            if (mainProps.get(0).getLP() != null) {
                errLog.emitNonObjectAggrGPropError(parser);
            }
        }
    }

    public void checkGPropWhereConsistence(GroupingType type, LPWithParams where) throws ScriptingErrorLog.SemanticErrorException {
        if (type != GroupingType.AGGR && type != GroupingType.NAGGR && type != GroupingType.CONCAT && where != null) {
            errLog.emitWhereGPropError(parser, type);
        }
    }

    public void checkGPropTopConsistence(GroupingType type, SelectTop<?> selectTop) throws ScriptingErrorLog.SemanticErrorException {
        if ((type == GroupingType.EQUAL || type == GroupingType.AGGR || type == GroupingType.NAGGR) && !selectTop.isEmpty()) {
            errLog.emitTopGPropError(parser, type);
        }
    }

    public void checkNavigatorAction(LA<?> property) throws ScriptingErrorLog.SemanticErrorException {
        if (property.listInterfaces.size() > 0) {
            errLog.emitWrongNavigatorActionError(parser);
        }
    }

    public void checkAddActionsClass(ValueClass cls, String className) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof CustomClass)) {
            errLog.emitAddActionsClassError(parser, className);
        }
    }

    public void checkAggrClass(ValueClass cls, String className) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof CustomClass)) {
            errLog.emitAggrClassError(parser, className);
        }
    }

    // the object to delete is the one the property becomes NULL for, and only a single parameter of a custom class gives it
    public void checkNotNullDelete(LP<?> property, String propName) throws ScriptingErrorLog.SemanticErrorException {
        ValueClass[] paramClasses = property.getInterfaceClasses(ClassType.logPolicy);
        if (paramClasses.length != 1 || !(paramClasses[0] instanceof CustomClass)) {
            errLog.emitNotNullDeleteError(parser, propName);
        }
    }

    public void checkSessionProperty(LP<?> lp) throws ScriptingErrorLog.SemanticErrorException {
        if (!(lp.property instanceof SessionDataProperty)) {
            errLog.emitNotSessionOrLocalPropertyError(parser, lp.property.getScript());
        }
    }

    public void checkForActionConstraints(boolean isRecursive, List<Integer> oldContext, List<Integer> newContext) throws ScriptingErrorLog.SemanticErrorException {
        if (!isRecursive && oldContext.size() == newContext.size()) {
            errLog.emitForActionSameContextError(parser);
        }
    }

    public void checkNoExtendContext(int oldContextSize, List<TypedParameter> newContext) throws ScriptingErrorLog.SemanticErrorException {
        if (newContext.size() > oldContextSize) {
            List<String> exParams = new ArrayList<>();
            for(int i=oldContextSize;i<newContext.size();i++)
                exParams.add(newContext.get(i).paramName);            
            errLog.emitNoExtendContextError(parser, exParams);
        }
    }

    public void checkNoExtendContext(List<Integer> usedParams, int oldContextSize, List<TypedParameter> newContext) throws ScriptingErrorLog.SemanticErrorException {
        for(int usedParam : usedParams)
            if(usedParam >= oldContextSize)
                errLog.emitNoExtendContextError(parser, Collections.singletonList(newContext.get(usedParam).paramName));
    }

    public void checkRecursionContext(List<String> context, List<Integer> usedParams) throws ScriptingErrorLog.SemanticErrorException {
        for (String param : context) {
            if (param.startsWith("$")) {
                int indexPlain = context.indexOf(param.substring(1));
                if (indexPlain < 0) {
                    errLog.emitParamNotFoundError(parser, param.substring(1));
                }
                if (!usedParams.contains(indexPlain)) {
                    errLog.emitParameterNotUsedInRecursionError(parser, param.substring(1));
                }
            }
        }
    }

    public void checkIndexNecessaryProperty(List<LPWithParams> lps) throws ScriptingErrorLog.SemanticErrorException {
        if (lps.stream().allMatch(lp -> lp.getLP() == null)) {
            errLog.emitIndexWithoutPropertyError(parser);
        }
    }

    public void checkMarkStoredProperties(List<LPWithParams> lps) throws ScriptingErrorLog.SemanticErrorException {
//        ImplementTable table = null;
//        String firstPropertyName = null;
        for (ScriptingLogicsModule.LPWithParams lp : lps) {
            if (lp.getLP() != null) {
                checkMarkStoredProperty(lp.getLP());
//                if (table == null) {
//                    table = property.mapTable.table;
//                    firstPropertyName = name;
//                } else if (table != property.mapTable.table) {
//                    errLog.emitIndexPropertiesDifferentTablesError(parser, firstPropertyName, name);
//                }
            }
        }
    }

    public void checkMarkStoredProperty(LP lp) throws ScriptingErrorLog.SemanticErrorException {
        Property<?> property = lp.property;
        if (!property.isMarkedStored()) {
            errLog.emitShouldBeStoredError(parser, property.getName());
        }
    }

    public void checkIndexNumberOfParameters(int paramsCount, List<LPWithParams> lps) throws ScriptingErrorLog.SemanticErrorException {
        int paramsInProp = -1;
        for (LPWithParams lp : lps) {
            if (lp.getLP() != null) {
                if (paramsInProp == -1) {
                    paramsInProp = lp.usedParams.size();
                } else if (lp.usedParams.size() != paramsInProp){
                    errLog.emitIndexPropertiesNonEqualParamsCountError(parser);
                }
            }
        }
        if (paramsCount != paramsInProp) {
            errLog.emitIndexParametersError(parser);
        }
    }

    public void checkConcatenate(List<LPWithParams> params) throws ScriptingErrorLog.SemanticErrorException {
        for(LPWithParams param : params) {
            Type<?> propType = param.getLP().property.getType();
            if (!(propType instanceof AJSONClass)) {
                errLog.emitConcatError(parser);
            }
        }
    }

    public void checkDeconcatenateIndex(LPWithParams property, int index) throws ScriptingErrorLog.SemanticErrorException {
        Type<?> propType = property.getLP().property.getType();
        if (propType instanceof ConcatenateType) {
            int concatParts = ((ConcatenateType) propType).getPartsCount();
            if (index <= 0 || index > concatParts) {
                errLog.emitDeconcatIndexError(parser, index, concatParts);
            }
        } else {
            errLog.emitDeconcatError(parser);
        }
    }

    public void checkPartitionWindowConsistence(PartitionType partitionType, boolean useLast) throws ScriptingErrorLog.SemanticErrorException {
        if (!useLast && (partitionType != PartitionType.sum() && partitionType != PartitionType.previous())) {
            errLog.emitIllegalWindowPartitionError(parser);
        }
    }

    public void checkPartitionUngroupConsistence(LP<?> ungroupProp, int groupPropCnt) throws ScriptingErrorLog.SemanticErrorException {
        if (ungroupProp != null && ungroupProp.property.interfaces.size() != groupPropCnt) {
            errLog.emitUngroupParamsCntPartitionError(parser, groupPropCnt);
        }
    }

    public void checkAbstractProperty(LP<?> property, String propName) throws ScriptingErrorLog.SemanticErrorException {
        if (!(property.property instanceof CaseUnionProperty && ((CaseUnionProperty)property.property).isAbstract())) {
            errLog.emitNotAbstractPropertyError(parser, propName);
        }
    }

    public void checkAbstractAction(LA<?> action, String actionName) throws ScriptingErrorLog.SemanticErrorException {
        if (!(action.action instanceof ListCaseAction && ((ListCaseAction)action.action).isAbstract())) {
            errLog.emitNotAbstractActionError(parser, actionName);
        }
    }

    public void checkNoInline(boolean innerPD) throws ScriptingErrorLog.SemanticErrorException {
        if (innerPD) {
            errLog.emitNoInlineError(parser);
        }
    }

    public void checkEventNoParameters(LA<?> la) throws ScriptingErrorLog.SemanticErrorException {
        if (la.action.interfaces.size() > 0) {
            errLog.emitEventNoParametersError(parser);
        }
    }

    public void checkChangeClassWhere(int oldContext, ScriptingLogicsModule.LPWithParams param, LPWithParams where, List<TypedParameter> newContext) throws ScriptingErrorLog.SemanticErrorException {
        if (param.getLP() == null && param.usedParams.get(0) >= oldContext && (where == null || !where.usedParams.contains(param.usedParams.get(0)))) {
            errLog.emitChangeClassWhereError(parser, newContext.get(newContext.size() - 1).paramName);
        }
    }

    public void checkAddObjTOParams(List<Integer> toParams, List<TypedParameter> newContext, int contextSize) throws ScriptingErrorLog.SemanticErrorException {
        for (int param : toParams) {
            if (param < contextSize) {
                errLog.emitAddObjToPropertyError(parser);
            }
        }
        checkDistinctParameters(toParams);
        // an object is created for every set of the WHERE parameters, so without one of them several objects would go to the same arguments
        for (int param = contextSize; param < newContext.size(); param++) {
            if (!toParams.contains(param)) {
                errLog.emitAddObjToPropertyMissingParamError(parser, newContext.get(param).paramName);
            }
        }
    }

    // ORDER of EXPORT and JSON : a name that is no column is a new parameter (checkColumnInExpr). Its class or an expression with
    // it, also one later in the list, can give it a source to iterate over ; with neither the query could only fail. An item is
    // null when it is a column with an action that returns nothing : it is refused as the columns are checked, after ORDER
    public void checkColumnsOrder(List<LPWithParams> orders, int oldContextSize, List<TypedParameter> newContext) throws ScriptingErrorLog.SemanticErrorException {
        for (int i = oldContextSize; i < newContext.size(); i++) {
            int param = i;
            if (newContext.get(param).cls == null && orders.stream().noneMatch(order -> order != null && order.getLP() != null && order.usedParams.contains(param))) {
                errLog.emitColumnNotFoundError(parser, newContext.get(param).paramName);
            }
        }
    }

    // FILTERS of an operator that opens a form : its parameters are those of the operator, then the objects of the form
    public void checkContextFilter(LPWithParams filter, List<TypedParameter> params, List<TypedParameter> objects) throws ScriptingErrorLog.SemanticErrorException {
        String hidingParam = null;
        for (int param : filter.usedParams) {
            if (param >= params.size()) {
                if (filter.getLP() == null) // a bare object
                    errLog.emitObjectFilterError(parser, objects.get(param - params.size()).paramName);
                return;
            }
            String name = params.get(param).paramName;
            if (objects.stream().anyMatch(object -> object.paramName.equals(name)))
                hidingParam = name;
        }
        errLog.emitFixedFilterWithoutObjectsError(parser, hidingParam);
    }

    public void checkAbstractTypes(boolean isCase, boolean implIsCase) throws ScriptingErrorLog.SemanticErrorException {
        if (isCase && !implIsCase) {
            errLog.emitAbstractCaseImplError(parser);
        }
        if (!isCase && implIsCase) {
            errLog.emitAbstractNonCaseImplError(parser);
        }
    }

    public void checkRange(String valueType, int value, int lbound, int rbound) throws ScriptingErrorLog.SemanticErrorException {
        if (value < lbound || value > rbound) {
            errLog.emitOutOfRangeError(parser, valueType, lbound, rbound);
        }
    }

    public void checkImplementIsNotMain(LAP<?, ?> mainProp, LAP<?, ?> implProp) throws ScriptingErrorLog.SemanticErrorException {
        if (mainProp == implProp) {
            errLog.emitRecursiveImplementError(parser);
        }
    }

    public void checkNavigatorElementName(String name) throws ScriptingErrorLog.SemanticErrorException {
        if (name == null) {
            errLog.emitNavigatorElementFolderNameError(parser);
        }
    }

    public void checkNavigatorElementMoveOperation(NavigatorElement element, NavigatorElement parentElement,
                                                   ComplexLocation<NavigatorElement> location, boolean isEditOperation, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if (parentElement.isLeafElement()) {
            errLog.emitIllegalParentNavigatorElementError(parser, parentElement.getCanonicalName());
        }

        // если редактирование существующего элемента, и происходит перемещение элемента, то оно должно происходить только внутри своего уровня 
        if (isEditOperation && !parentElement.equals(element.getNFParent(version))) {
            errLog.emitIllegalNavigatorElementMoveError(parser, element.getCanonicalName(), parentElement.getCanonicalName());
        }

        checkNeighbour(element, parentElement, location, version);

        if (element.isAncestorOf(parentElement, version)) {
            errLog.emitIllegalAddNavigatorToSubnavigatorError(parser, element.getCanonicalName(), parentElement.getCanonicalName());
        }
    }

    private void checkNeighbour(NavigatorElement element, NavigatorElement parentElement, ComplexLocation<NavigatorElement> location, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if(location instanceof NeighbourComplexLocation) {
            NeighbourComplexLocation<NavigatorElement> neighbourLocation = (NeighbourComplexLocation<NavigatorElement>) location;

            NavigatorElement neighbour = neighbourLocation.element;
            if (!parentElement.equals(neighbour.getNFParent(version))) {
                errLog.emitIllegalInsertBeforeAfterElementError(parser, element.getCanonicalName(), parentElement.getCanonicalName(), neighbour.getCanonicalName());
            }
        }
    }

    public void checkAssignProperty(LPWithParams fromProperty, LPWithParams toProperty) throws ScriptingErrorLog.SemanticErrorException {
        LP<?> toLCP = toProperty.getLP();
        if (!toLCP.property.canBeHeurChanged(false)) {
            errLog.emitComputedPropertyChangeError(parser, toLCP.property.getName());
        }

        if (fromProperty.getLP() != null && fromProperty.getLP().property.getType() != null &&
                toLCP.property.getType().getCompatible(fromProperty.getLP().property.getType()) == null) {
            errLog.emitIncompatibleTypesError(parser, "ASSIGN");
        }
    }

    // checkAssignProperty of CHANGE in INPUT and DIALOG, which can say what to write instead
    public void checkInputChangeProperty(LPWithParams changeProp, String target) throws ScriptingErrorLog.SemanticErrorException {
        Property<?> property = changeProp.getLP().property;
        if (!property.canBeHeurChanged(false)) {
            errLog.emitComputedInputChangeError(parser, property.getName(), target);
        }
    }

    public void checkImportFromFileExpression(LPWithParams params) throws ScriptingErrorLog.SemanticErrorException {
        if (params.getLP() != null) {
            Type type = params.getLP().property.getType();
            if (!(type instanceof FileClass || type instanceof AJSONClass)) {
                errLog.emitImportFromWrongClassError(parser);
            }
        }
    }

    public void checkExportFromFileExpression(LP prop) throws ScriptingErrorLog.SemanticErrorException {
        if (prop != null) {
            Type type = prop.property.getType();
            if (!(type instanceof FileClass || type instanceof AJSONClass)) {
                errLog.emitExportFromWrongClassError(parser);
            }
        }
    }

    public void checkSessionPropertyParameter(LPWithParams property) throws ScriptingErrorLog.SemanticErrorException {
        if (property.getLP() == null) {
            errLog.emitSessionOperatorParameterError(parser);
        }
    }

    public void checkComparisonCompatibility(LPWithParams leftProp, LPWithParams rightProp, List<TypedParameter> context) throws ScriptingErrorLog.SemanticErrorException {
        if (rightProp != null) {
            // in a metacode NULL may be what a call gives for a parameter, so that the comparison never holds
            if ((isExplicitNull(leftProp) || isExplicitNull(rightProp)) && !parser.isInsideMetacode()) {
                errLog.emitComparisonWithNullError(parser);
            }
            ValueClass leftClass = getValueClass(leftProp, context);
            ValueClass rightClass = getValueClass(rightProp, context);
            if (leftClass != null && rightClass != null && !isClassesSoftCompatible(leftClass.getResolveSet(), rightClass.getResolveSet())) {
                errLog.emitRelationalOperatorClassCommpatibilityError(parser, leftClass.getParsedName(), rightClass.getParsedName());
            }
        }
    }
    
    // IS / AS with a class a value is never of. Nothing is said of two user classes - a class declared later may extend both -,
    // of a parameter with no class - the class of the value may be a guess then (INTEGER for d + 1) -, nor in a metacode, which
    // may tell by such a check what a call gives it
    public void checkClassificationCompatibility(LPWithParams prop, ValueClass checkClass, List<TypedParameter> context) throws ScriptingErrorLog.SemanticErrorException {
        if (parser.isInsideMetacode() || ScriptingLogicsModule.getUsedClasses(context, prop.usedParams).contains(null))
            return;

        ExClassSet classSet = prop.getLP() != null ? inferValueClass(prop.getLP(), prop.usedParams, context) : ExClassSet.toExValue(context.get(prop.usedParams.get(0)).cls);
        ValueClass valueClass = classSet != null && !classSet.orAny ? ExClassSet.fromExValue(classSet) : null; // with orAny the value may be of any other class too
        if (valueClass != null && !(valueClass instanceof CustomClass && checkClass instanceof CustomClass) && !isClassesSoftCompatible(valueClass.getResolveSet(), checkClass.getResolveSet())) {
            errLog.emitClassificationClassCompatibilityError(parser, valueClass.getParsedName(), checkClass.getParsedName());
        }
    }

    private static boolean isExplicitNull(LPWithParams prop) {
        return prop.getLP() != null && prop.getLP().property.isExplicitNull();
    }

    private ValueClass getValueClass(LPWithParams prop, List<TypedParameter> context) {
        if (prop.getLP() == null) {
            return context.get(prop.usedParams.get(0)).cls;
        } else {
            ValueClass valueClass = prop.getLP().property.getValueClass(ClassType.valuePolicy);
            // without the classes of the context parameters the value class is only a guess: d + 1 is INTEGER then, and DATE with a DATE d
            // only an integral guess can be wrong so (an unknown operand with an integral one), and it gives way only when it does not even
            // match the class with them, so a comparison is checked as strictly as before otherwise
            if (valueClass instanceof IntegralClass) {
                ValueClass contextClass = ExClassSet.fromExValue(inferValueClass(prop.getLP(), prop.usedParams, context));
                if (contextClass != null && !isClassesSoftCompatible(valueClass.getResolveSet(), contextClass.getResolveSet()))
                    return contextClass;
            }
            return valueClass;
        }
    }

    // the value class with the classes of the used parameters from the context, e.g. DATE for d + 1 when d is DATE
    private static <T extends PropertyInterface> ExClassSet inferValueClass(LP<T> lp, List<Integer> usedParams, List<TypedParameter> context) {
        AlgType algType = ClassType.valuePolicy.getAlg();
        if (!(algType instanceof InferType) || usedParams.size() != lp.listInterfaces.size())
            return null;

        MExclMap<T, ExClassSet> mInferred = MapFact.mExclMap();
        for (int i = 0; i < usedParams.size(); i++) {
            ValueClass paramClass = context.get(usedParams.get(i)).cls;
            if (paramClass != null)
                mInferred.exclAdd(lp.listInterfaces.get(i), ExClassSet.toExValue(paramClass));
        }
        return lp.property.inferValueClass(mInferred.immutable(), (InferType) algType);
    }

    public void checkBooleanUsage(boolean value) throws ScriptingErrorLog.SemanticErrorException {
        if (!value) {
            errLog.emitUseNullInsteadOfFalseError(parser);
        }
    }

    public void checkSignatureParam(ValueClass signatureParam) throws ScriptingErrorLog.SemanticErrorException {
        if(signatureParam == null) {
            errLog.emitSignatureParamError(parser);
        }
    }

    public void checkComponentIsContainer(ComponentView inComponent) throws ScriptingErrorLog.SemanticErrorException {
        if(!(inComponent instanceof ContainerView)) {
            errLog.emitShowInContainerError(parser);
        }
    }

    public void checkRoundType(LPWithParams prop, LPWithParams scaleProp) throws ScriptingErrorLog.SemanticErrorException {
        Type type = prop.getLP().property.getType();
        if (type != null && !(type instanceof IntegralClass)) {
            errLog.emitRoundTypeError(parser);
        }
        Type scaleType = scaleProp != null ? scaleProp.getLP().property.getType() : null;
        if (scaleType != null && !(scaleType instanceof IntegerClass)) {
            errLog.emitRoundScaleTypeError(parser);
        }
    }

    public void checkMatchLikeType(boolean match, LPWithParams leftProp, LPWithParams rightProp) throws ScriptingErrorLog.SemanticErrorException {
        if(match) {
            checkMatchType(leftProp, false);
            checkMatchType(rightProp, true);
        } else {
            checkLikeType(leftProp, false);
            checkLikeType(rightProp, true);
        }
    }

    private void checkMatchType(LPWithParams prop, boolean right) throws ScriptingErrorLog.SemanticErrorException {
        LP<?> lp = prop.getLP();
        if (lp != null) {
            Type type = lp.property.getType();
            if (!(type instanceof StringClass || type instanceof TSQueryClass || type instanceof TSVectorClass)) {
                errLog.emitMatchTypeError(parser, right);
            }
        }
    }

    private void checkLikeType(LPWithParams prop, boolean right) throws ScriptingErrorLog.SemanticErrorException {
        LP<?> lp = prop.getLP();
        if (lp != null) {
            Type type = lp.property.getType();
            if (!(type instanceof StringClass)) {
                errLog.emitLikeTypeError(parser, right);
            }
        }
    }
}
