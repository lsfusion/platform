grammar LsfLogics;

@header {
	package lsfusion.server.language;

    import lsfusion.base.BaseUtils;
    import lsfusion.base.Pair;
    import lsfusion.base.Result;
    import lsfusion.base.col.MapFact;
    import lsfusion.base.col.heavy.OrderedMap;
    import lsfusion.base.col.interfaces.immutable.ImOrderSet;
    import lsfusion.interop.action.MessageClientType;
    import lsfusion.base.col.interfaces.immutable.ImList;
    import lsfusion.interop.action.ServerResponse;
    import lsfusion.interop.form.WindowFormType;
    import lsfusion.interop.form.DockedWindowFormType;
    import lsfusion.server.logics.navigator.window.FormsWindow;
    import lsfusion.interop.form.ModalityWindowFormType;
    import lsfusion.interop.base.view.FlexAlignment;
    import lsfusion.server.logics.form.interactive.event.FormChangeEvent;
    import lsfusion.server.logics.form.interactive.event.FormContainerEvent;
    import lsfusion.server.logics.form.interactive.event.FormServerScheduler;
    import lsfusion.interop.form.object.table.grid.ListViewType;
    import lsfusion.interop.form.property.ClassViewType;
    import lsfusion.interop.form.property.PivotOptions;
    import lsfusion.interop.form.property.PropertyEditType;
    import lsfusion.interop.form.property.PropertyGroupType;
    import lsfusion.interop.form.print.FormPrintType;
    import lsfusion.interop.navigator.NavigatorScheduler;
    import lsfusion.server.base.version.Version;
    import lsfusion.server.base.AppServerImage;
    import lsfusion.server.base.Custom;
    import lsfusion.server.data.expr.formula.SQLSyntaxType;
    import lsfusion.server.data.expr.query.PartitionType;
    import lsfusion.server.data.table.IndexType;
    import lsfusion.server.language.ScriptParser;
    import lsfusion.server.language.ScriptingErrorLog;
    import lsfusion.server.language.ScriptingLogicsModule;
    import lsfusion.server.language.ScriptingLogicsModule.*;
    import lsfusion.server.language.action.ActionSettings;
    import lsfusion.server.language.action.LA;
    import lsfusion.server.language.form.FormPropertyOptions;
    import lsfusion.server.language.form.ScriptingFormEntity;
    import lsfusion.server.language.form.ScriptingFormEntity.RegularFilterInfo;
    import lsfusion.server.language.form.design.ScriptingFormView;
    import lsfusion.server.language.form.object.ScriptingTreeGroup;
    import lsfusion.server.language.form.object.ScriptingGroupObject;
    import lsfusion.server.language.form.object.ScriptingObject;
    import lsfusion.server.language.navigator.window.BorderPosition;
    import lsfusion.server.language.navigator.window.DockPosition;
    import lsfusion.server.language.navigator.window.NavigatorWindowOptions;
    import lsfusion.server.language.navigator.window.Orientation;
    import lsfusion.server.language.property.LP;
    import lsfusion.server.language.property.PropertySettings;
    import lsfusion.server.language.property.oraction.ActionOrPropertySettings;
    import lsfusion.server.language.property.oraction.LAP;
    import lsfusion.server.logics.action.flow.ChangeFlowActionType;
    import lsfusion.server.logics.action.flow.Inline;
    import lsfusion.server.logics.action.flow.ListCaseAction;
    import lsfusion.server.logics.action.session.LocalNestedType;
    import lsfusion.server.logics.action.session.changed.IncrementType;
    import lsfusion.server.logics.classes.ValueClass;
    import lsfusion.server.logics.classes.data.DataClass;
    import lsfusion.server.logics.classes.user.CustomClass;
    import lsfusion.server.logics.classes.user.set.ResolveClassSet;
    import lsfusion.server.logics.event.ChangeEvent;
    import lsfusion.server.logics.event.Event;
    import lsfusion.server.logics.event.SystemEvent;
    import lsfusion.server.logics.form.interactive.FormEventType;
    import lsfusion.server.logics.form.interactive.ManageSessionType;
    import lsfusion.server.logics.form.interactive.UpdateType;
    import lsfusion.interop.form.FormActivateType;
    import lsfusion.server.logics.form.interactive.action.FormAddress;
    import lsfusion.server.logics.form.interactive.action.async.QuickAccess;
    import lsfusion.server.logics.form.interactive.action.async.QuickAccessMode;
    import lsfusion.server.logics.form.interactive.action.expand.ExpandCollapseType;
    import lsfusion.server.logics.form.interactive.action.edit.FormSessionScope;
    import lsfusion.server.logics.form.interactive.design.ComponentView;
    import lsfusion.server.logics.form.interactive.event.FormServerEvent;
    import lsfusion.server.logics.form.interactive.event.ObjectEventObject;
    import lsfusion.server.logics.form.interactive.event.GroupObjectEventObject;
    import lsfusion.server.logics.form.interactive.event.UserEventObject;
    import lsfusion.server.logics.form.interactive.property.GroupObjectProp;
    import lsfusion.server.logics.form.interactive.property.GroupObjectRowProp;
    import lsfusion.server.logics.form.interactive.property.GroupObjectStateProp;
    import lsfusion.server.logics.form.interactive.property.ColumnProp;
    import lsfusion.server.logics.form.open.MappedForm;
    import lsfusion.server.logics.form.open.interactive.ContainerWindowFormType;
    import lsfusion.server.logics.form.stat.FormSelectTop;
    import lsfusion.server.logics.form.stat.SelectTop;
    import lsfusion.server.logics.form.stat.struct.FormIntegrationType;
    import lsfusion.server.logics.form.struct.FormEntity;
    import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
    import lsfusion.server.logics.form.struct.object.TreeGroupEntity;
    import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
    import lsfusion.server.logics.form.struct.object.ObjectEntity;
    import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
    import lsfusion.server.logics.form.struct.property.PropertyDrawEntityOrPivotColumn;
    import lsfusion.server.logics.form.struct.property.PivotColumn;
    import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
    import lsfusion.server.logics.navigator.NavigatorElement;
    import lsfusion.server.logics.property.cases.CaseUnionProperty;
    import lsfusion.server.logics.property.Property.Lazy;
    import lsfusion.server.logics.property.set.Cycle;
	import lsfusion.server.base.version.ComplexLocation;
    import lsfusion.server.physics.admin.reflection.ReflectionPropertyType;
    import lsfusion.server.physics.dev.debug.BooleanDebug;
    import lsfusion.server.physics.dev.debug.DebugInfo;
    import lsfusion.server.physics.dev.debug.PropertyFollowsDebug;
    import lsfusion.server.physics.dev.i18n.LocalizedString;
    import lsfusion.server.physics.dev.integration.internal.to.InternalFormat;
    import lsfusion.server.physics.dev.integration.external.to.ExternalFormat;
    import lsfusion.interop.session.ExternalHttpMethod;
    import org.antlr.runtime.BitSet;
    import org.antlr.runtime.*;
    
    import javax.mail.Message;
    import java.awt.*;
    import java.math.BigDecimal;
    import java.util.*;
    import java.util.function.*;
    import java.time.*;

    import static java.util.Arrays.asList;
    import static lsfusion.server.language.ScriptingLogicsModule.WindowType.*;
}

@lexer::header { 
	package lsfusion.server.language; 
	import lsfusion.server.language.ScriptingLogicsModule;
	import lsfusion.server.language.ScriptParser;
	import lsfusion.server.language.ScriptedStringUtils;
}

@lexer::members {
	public ScriptingLogicsModule self;
	public ScriptParser.State parseState;

	public boolean isFirstFullParse() {
		return parseState == ScriptParser.State.META_CLASS_TABLE;
	}

	@Override
	public void emitErrorMessage(String msg) {
		if (isFirstFullParse() || parseState == ScriptParser.State.PRE) { 
			self.getErrLog().write(msg + "\n");
		}
	}

	@Override
	public void displayRecognitionError(String[] tokenNames, RecognitionException e) {
		self.getErrLog().displayRecognitionError(this, self.getParser(), "error", tokenNames, e);
	}
	
	private boolean ahead(String text) {
		for(int i = 0; i < text.length(); i++) {
			if(input.LA(i + 1) != text.charAt(i)) {
				return false;
			}
		}
		return true;
	}	

    private boolean isRawStringSpecialChar(int ch) {
    	return ScriptedStringUtils.isRawStringSpecialChar(ch);
    }

	// the rules of the parser alone are followed (traceIn and traceOut in the members below)
	@Override
	public void traceIn(String rule, int index) {
	}

	@Override
	public void traceOut(String rule, int index) {
	}
}

@members {
	public ScriptingLogicsModule self;
	public ScriptParser.State parseState;
	public StatementParts parts; // what is asked of a statement parsed by itself (StatementParts.get); null for any other parse

	private boolean insideRecursion = false;
	private boolean skipping = false;

    private String getRowParamName(List<TypedParameter> context) {
        String base = "row";
        String candidate = base;
        int i = 2;
        while (containsParamName(context, candidate)) {
            candidate = base + i++;
        }
        return candidate;
    }

    private boolean containsParamName(List<TypedParameter> context, String name) {
        for (TypedParameter p : context) {
            if (name.equals(p.paramName))
                return true;
        }
        return false;
    }

	public boolean inParseState(ScriptParser.State parseState) {
		return this.parseState == parseState;
	}

	public boolean inPreParseState() {
		return inParseState(ScriptParser.State.PRE);
	}

	public boolean inMetaClassTableParseState() {
		return inParseState(ScriptParser.State.META_CLASS_TABLE);
	}

	public boolean inMainParseState() {
		return inParseState(ScriptParser.State.MAIN);
	}

	public boolean inGenMetaParseState() {
		return inParseState(ScriptParser.State.GENMETA);
	}

	public boolean inMetaParseState() {
		return inGenMetaParseState() || inParseState(ScriptParser.State.METADECL);
	}

	public boolean isFirstFullParse() {
		return inMetaClassTableParseState();
	}

	public DebugInfo.DebugPoint getCurrentDebugPoint() {
		return getCurrentDebugPoint(false);
	}

	public DebugInfo.DebugPoint getCurrentDebugPoint(boolean previous) {
		if (!$propertyStatement.isEmpty()) {
			return self.getParser().getGlobalDebugPoint(self.getName(), self.getPath(), previous, $propertyStatement::topName, $propertyStatement::topCaption);
		}
		if (!$actionStatement.isEmpty()) {
			return self.getParser().getGlobalDebugPoint(self.getName(), self.getPath(), previous, $actionStatement::topName, $actionStatement::topCaption);
		}
		if (!$overridePropertyStatement.isEmpty()) {
			return self.getParser().getGlobalDebugPoint(self.getName(), self.getPath(), previous, $overridePropertyStatement::topName, null);
		}
		if (!$overrideActionStatement.isEmpty()) {
			return self.getParser().getGlobalDebugPoint(self.getName(), self.getPath(), previous, $overrideActionStatement::topName, null);
		}
		return self.getParser().getGlobalDebugPoint(self.getName(), self.getPath(), previous);
	}

	public DebugInfo.DebugPoint getEventDebugPoint() {
		return getCurrentDebugPoint();
	}

	public void setObjectProperty(Object propertyReceiver, String propertyName, Object propertyValue, Version version, Supplier<DebugInfo.DebugPoint> debugPoint) throws ScriptingErrorLog.SemanticErrorException {
        $designStatement::design.setObjectProperty(propertyReceiver, propertyName, propertyValue, version, debugPoint);
	}

	public List<GroupObjectEntity> getGroupObjectsList(List<String> ids, Version version) throws ScriptingErrorLog.SemanticErrorException {
		if (inMainParseState()) {
			return $formStatement::form.getGroupObjectsList(ids, version);
		}
		return null;
	}

	public TypedParameter TP(String className, String paramName) throws ScriptingErrorLog.SemanticErrorException {
		return self.new TypedParameter(className, paramName);
	}

	public TypedParameter TP(String paramName) throws ScriptingErrorLog.SemanticErrorException {
		return self.new TypedParameter((ValueClass)null, paramName);
	}

	// Where a statement ends only its own rule tells: one ends with a semicolon, another with a brace, and what follows
	// the brace - an ELSE, an option of an action - may still be of the same statement. So the statement an error stopped
	// is read once more, from its start, as the code generated by an IDE is: with nothing of it executed
	private void skipStatement(int statementStartIndex) throws RecognitionException {
		ScriptParser.State savedParseState = parseState;
		parseState = ScriptParser.State.GENMETA;
		skipping = true;

		input.seek(statementStartIndex);
		statement();

		skipping = false;
		parseState = savedParseState;
	}

	@Override
	public void emitErrorMessage(String msg) {
		if (isFirstFullParse() || inPreParseState()) { 
			self.getErrLog().write(msg + "\n");
		}
	}

	@Override
	public void displayRecognitionError(String[] tokenNames, RecognitionException e) {
		self.getErrLog().displayRecognitionError(this, self.getParser(), "error", tokenNames, e);
	}

	// every rule calls them as it starts and as it ends : the trace option in pom.xml. Not while it only looks ahead
	@Override
	public void traceIn(String rule, int index) {
		if (parts != null && state.backtracking == 0)
			parts.start(rule, input);
	}

	@Override
	public void traceOut(String rule, int index) {
		if (parts != null && state.backtracking == 0)
			parts.end(rule, input);
	}
}

@rulecatch {
	catch(RecognitionException re) {
		if (re instanceof ScriptingErrorLog.SemanticErrorException) {
			if (!skipping) // literals are checked in every parse state, and the statement being skipped has its error reported
				throw re;
		} else {
			reportError(re);
			recover(input,re);
		}
	}
}

script	
	:	moduleHeader 
		statements 
		EOF
	;

statements
	:	statement*
	;

moduleHeader
@init {
	List<String> requiredModules = new ArrayList<>();
	List<String> namespacePriority = new ArrayList<>();
	String namespaceName = null;
}
@after {
	if (inPreParseState()) {
		self.initScriptingModule($name.text, namespaceName, requiredModules, namespacePriority, $text, $start.getLine() - 1, $start.getCharPositionInLine());
	} else if (isFirstFullParse()) {
		self.initModulesAndNamespaces(requiredModules, namespacePriority);
	}
}
	:	'MODULE' name=ID ';'
		('REQUIRE' list=nonEmptyIdList ';' { requiredModules = $list.ids; })?
		('PRIORITY' list=nonEmptyIdList ';' { namespacePriority = $list.ids; })?
		('NAMESPACE' nname=ID ';' { namespaceName = $nname.text; })?
	;


statement
@init {
	int statementStartIndex = input.index();
	int savedFsp = state._fsp;
	ScriptParser.State savedParseState = parseState;
	boolean savedRecursion = insideRecursion;
	ScriptParser.RecoveryPoint recoveryPoint = self.getParser().markRecoveryPoint(self);
}
	:	(	classStatement
		|	extendClassStatement
		|	groupStatement
		|	propertyStatement
		|	actionStatement
		|	overridePropertyStatement
		|	overrideActionStatement
		|	constraintStatement
		|	followsStatement
		|	writeWhenStatement
		|	eventStatement
		|	globalEventStatement
		|	aspectStatement
		|	tableStatement
		|	indexStatement
		|	formStatement
		|	designStatement
		|	windowStatement
		|	navigatorStatement
		|	metaCodeDeclarationStatement
		|	metaCodeStatement 
		|	emptyStatement
		)
	;
	// The only place a semantic error can be recovered at: it unwinds every rule between where it was thrown and here, and
	// a statement returns nothing and has no @after, so nothing goes on to read a null from it
	catch [ScriptingErrorLog.SemanticErrorException e] {
		if (!self.getErrLog().recoverSemanticError(e))
			throw e;

		state._fsp = savedFsp; // pushFollow increments before each call and the matching decrement is skipped when the call unwinds
		state.errorRecovery = false;
		state.lastErrorIndex = -1;
		parseState = savedParseState;
		insideRecursion = savedRecursion;
		self.getParser().restoreRecoveryPoint(recoveryPoint, self);
		skipStatement(statementStartIndex);
	}
	catch [RecognitionException re] {
		reportError(re);
		recover(input, re);
	}

metaCodeParsingStatement  // metacode parsing rule
	:
		statements
	;

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// CLASS STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////


classStatement 
@init {
	List<String> classParents = new ArrayList<>();
	boolean isAbstract = false;
	boolean isNative = false;
	boolean isComplex = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint(); 
}
@after {
	if (inMetaClassTableParseState()) {
	    if (!isNative)
		    self.addScriptedClass($nameCaption.name, $nameCaption.caption, $image.image, isAbstract, $classData.names, $classData.captions, $classData.images, $classData.parents, isComplex, point, $text);
	}
}
	:	'CLASS'
		('ABSTRACT' {isAbstract = true;} | 'NATIVE' {isNative = true;})?
		('COMPLEX' { isComplex = true; })?
		nameCaption=simpleNameWithCaption
		(image=imageOption)?
		classData=classInstancesAndParents
	;

extendClassStatement
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMetaClassTableParseState()) {
		self.extendClass($className.sid, $classData.names, $classData.captions, $classData.images, $classData.parents, point, $text);
	}
}
	:	'EXTEND' 'CLASS' 
		className=compoundID 
		classData=classInstancesAndParents 
	;

classInstancesAndParents returns [List<String> names, List<LocalizedString> captions, List<String> images, List<String> parents]
@init {
	$parents = new ArrayList<>();
	$names = new ArrayList<>();
	$captions = new ArrayList<>();
	$images = new ArrayList<>();
}
	:	(
			'{'
				(firstInstData=simpleNameWithCaption { $names.add($firstInstData.name); $captions.add($firstInstData.caption); }
				(firstInstImg = imageOption)? {$images.add($firstInstImg.image);}
				(',' nextInstData=simpleNameWithCaption { $names.add($nextInstData.name); $captions.add($nextInstData.caption); }
				(nextInstImg = imageOption)? {$images.add($nextInstImg.image); })*)?
			'}'
			(clist=classParentsList ';' { $parents = $clist.list; })?
		|
			(clist=classParentsList { $parents = $clist.list; })? ';'
		)
	; 

classParentsList returns [List<String> list]
	:	':' parentList=nonEmptyClassIdList { $list = $parentList.ids; }
	; 

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// GROUP STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////

groupStatement
@init {
	String parent = null;
	boolean isNative = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState() && !isNative) {
		self.addScriptedGroup($groupNameCaption.name, $groupNameCaption.caption, $extID.val, parent, point, $text);
	}
}
	:	'GROUP' ('NATIVE' { isNative = true; })?
		groupNameCaption=simpleNameWithCaption
		('EXTID' extID=stringLiteral)?
		(':' parentName=compoundID { parent = $parentName.sid; })?
		';'
	;


////////////////////////////////////////////////////////////////////////////////
/////////////////////////////////// FORM STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////

formStatement
scope {
	ScriptingFormEntity form;
}
@init {
	boolean initialDeclaration = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
        if(initialDeclaration)
            self.finalizeScriptedForm($formStatement::form, $declaration.caption, $declaration.icon, $text);
        else
            self.addScriptedExtend($formStatement::form.getForm(), point, $text);
	}
}
	:	(	declaration=formDeclaration { $formStatement::form = $declaration.form; initialDeclaration = true; }
		|	extDecl=extendingFormDeclaration { $formStatement::form = $extDecl.form; }
		)
		(	formFormsList
		|	formGroupObjectsList
		|	formExtendGroupObjectsList
		|	formTreeGroupObjectList
		|	formExtendTreeGroupObjectList
		|	formFiltersList
		|	formPropertiesList
		|	formExtendPropertiesList
		|	formHintsList
		|	formEventsList
		|	filterGroupDeclaration
		|	userFiltersDeclaration
		|	formOrderByList
	    |   formPivotOptionsDeclaration
		|	dialogFormDeclaration
		|	editFormDeclaration
		|	reportFilesDeclaration
		|	reportDeclaration
		|   formExtIDDeclaration
		|   localAsyncDeclaration
		|	formAPIList
		)*
		';'
	;

dialogFormDeclaration
	:	'LIST' cid=classId 'OBJECT' oid=ID
		{
			if (inMainParseState()) {
				self.setAsDialogForm($formStatement::form, $cid.sid, $oid.text);
			}
		}
	;

editFormDeclaration
	:	'EDIT' cid=classId 'OBJECT' oid=ID
		{
			if (inMainParseState()) {
				self.setAsEditForm($formStatement::form, $cid.sid, $oid.text);
			}
		}
	;
	
reportFilesDeclaration
	:	('REPORTS' | 'REPORTFILES') reportPath (',' reportPath)*
	;
	
reportPath
@init {
	GroupObjectEntity groupObject = null;
	PropertyObjectEntity property = null;
}
@after {
	if (inMainParseState()) {
		$formStatement::form.setReportPath(groupObject, property, self.getVersion());
	}
}
	:	(	'TOP' 
		| 	go = formGroupObjectEntity { groupObject = $go.groupObject; }
		) 
		prop = formPropertyObject { property = $prop.property; }
	;

reportDeclaration
@init {
	PropertyObjectEntity property = null;
}
@after {
	if (inMainParseState()) {
		$formStatement::form.setReportPath(property, self.getVersion());
	}
}
	:	'REPORT' prop = formPropertyObject { property = $prop.property; }
	;

localAsyncDeclaration
@after {
	if (inMainParseState()) {
		$formStatement::form.setLocalAsync(true, self.getVersion());
	}
}
	:	'LOCALASYNC'
	;

formExtIDDeclaration
@init {
	String formExtID = null;
}
@after {
	if (inMainParseState()) {
		$formStatement::form.setIntegrationSID(formExtID, self.getVersion());
	}
}
	:	'FORMEXTID' id=stringLiteral { formExtID = $id.val; }
	;

formDeclaration returns [ScriptingFormEntity form, LocalizedString caption, String icon]
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		$form = self.createScriptedForm($formNameCaption.name, point);
	}
}
	:	'FORM' 
		formNameCaption=simpleNameWithCaption { $caption = $formNameCaption.caption; }
		(img=imageOption { $icon = $img.image; })?
	;


extendingFormDeclaration returns [ScriptingFormEntity form]
@after {
	if (inMainParseState()) {
		$form = self.getFormForExtending($formName.sid);
	}
}
	:	'EXTEND' 'FORM' formName=compoundID
	;

formFormsList
@init {
    boolean extend = false;
}
	:	('EXTEND' { extend = true; } )?
	    'FORMS'
		formFormsListItem[extend]
		(',' formFormsListItem[extend])*
	;

formFormsListItem[boolean extend]
@init {
    Map<String, String> objectsMapping = null;
    Map<String, String> propertiesMapping = null;
    Map<String, String> filterGroupsMapping = null;
    Map<String, String> componentsMapping = null;
}
@after {
    if (inMainParseState()) {
        $formStatement::form.addScriptingForm(extend, $formName.sid, $alias.text, objectsMapping, propertiesMapping, filterGroupsMapping, componentsMapping, self.getVersion());
    }
}
    :
        ( alias=ID EQ )?
        formName=compoundID
		('('
		    (
		        obj = formMappingObjects { objectsMapping = obj; }
		    |   props = formMappingProperties { propertiesMapping = props; }
		    |   filterGroups = formMappingFilterGroups { filterGroupsMapping = filterGroups; }
		    |   components = formMappingComponents { componentsMapping = components; }
		    )*
		 ')')?
    ;

formMappingObjects returns [Map<String, String> mapping = new OrderedMap<String, String>()]
@after {
}
    : 'OBJECTS' (m = formMapping { mapping.put($m.key, $m.value); }
                (',' m = formMapping { mapping.put($m.key, $m.value); })*)?
    ;

formMappingProperties returns [Map<String, String> mapping = new OrderedMap<String, String>()]
@after {
}
    : 'PROPERTIES' (m = formMapping { mapping.put($m.key, $m.value); }
                (',' m = formMapping { mapping.put($m.key, $m.value); })*)?
    ;

formMappingFilterGroups returns [Map<String, String> mapping = new OrderedMap<String, String>()]
@after {
}
    : 'FILTERGROUPS' (m = formMapping { mapping.put($m.key, $m.value); }
                (',' m = formMapping { mapping.put($m.key, $m.value); })*)?
    ;

formMappingComponents returns [Map<String, String> mapping = new OrderedMap<String, String>()]
@after {
}
    : 'DESIGN' (m = formMapping { mapping.put($m.key, $m.value); }
                (',' m = formMapping { mapping.put($m.key, $m.value); })*)?
    ;

formMapping returns [String key, String value]
    : k = ID { $key = $k.text; } EQ v = ID { $value = $v.text; }
    ;

formGroupObjectsList
	:	'OBJECTS'
		formGroupObjectDeclaration
		(',' formGroupObjectDeclaration)*
	;

formExtendGroupObjectsList
	:	'EXTEND' 'OBJECTS'
		formExtendGroupObjectDeclaration
		(',' formExtendGroupObjectDeclaration)*
	;

formExtendGroupObjectDeclaration
@init {
	GroupObjectEntity groupObject = null;
	LocalizedString caption = null;
}
	:	(c=localizedStringLiteral { caption = $c.val; } EQ)?
		id=ID
		{
			if (inMainParseState()) {
				groupObject = $formStatement::form.findScriptingGroupOrSingleObject($id.text, self.getVersion(), getCurrentDebugPoint(true));
			}
		}
		objOpts=formObjectOptions
		{
			if (inMainParseState()) {
				$objOpts.object.caption = caption;
				$formStatement::form.applyGroupObjectSingleObjectOptions(groupObject, $objOpts.object, self.getVersion());
			}
		}
		opts=formGroupObjectOptions
		{
			if (inMainParseState()) {
				$formStatement::form.applyGroupObjectOptions(groupObject, $opts.groupObject, self.getVersion());
			}
		}
	;

formTreeGroupObjectList
@init {
	String treeSID = null;
	List<GroupObjectEntity> groups = new ArrayList<>();
	TreeGroupEntity treeGroup = null;
}
	:	'TREE'
		(id = ID { treeSID = $id.text; })?
		groupElement=formGroupObjectDeclaration { groups.add($groupElement.groupObject); }
		(',' groupElement=formGroupObjectDeclaration { groups.add($groupElement.groupObject); })*
        {
            if (inMainParseState()) {
                treeGroup = $formStatement::form.addScriptingTreeGroupObject(treeSID, groups, self.getVersion(), getCurrentDebugPoint(true));
            }
        }
	    opts = formTreeGroupObjectOptions
        {
            if (inMainParseState()) {
                $formStatement::form.applyTreeGroupObjectOptions(treeGroup, $opts.treeGroup, self.getVersion());
            }
        }
	;

formExtendTreeGroupObjectList
@init {
	TreeGroupEntity treeGroup = null;
}
	:	'EXTEND' 'TREE'
		id = ID
		{
			if (inMainParseState()) {
				treeGroup = $formStatement::form.findScriptingTreeGroupObject($id.text, self.getVersion());
			}
		}
		opts = formTreeGroupObjectOptions
		{
			if (inMainParseState()) {
				$formStatement::form.applyTreeGroupObjectOptions(treeGroup, $opts.treeGroup, self.getVersion());
			}
		}
	;

formGroupObjectDeclaration returns [GroupObjectEntity groupObject]
	:	object=formGroupObject
	    opts=formGroupObjectOptions
        {
            if (inMainParseState()) {
                $formStatement::form.applyGroupObjectOptions($object.groupObject, $opts.groupObject, self.getVersion());
                $groupObject = $object.groupObject;
            }
        }
	;

formGroupObjectOptions returns [ScriptingGroupObject groupObject]
@init {
	$groupObject = new ScriptingGroupObject();
}
	:	(	viewType=formGroupObjectViewType { $groupObject.setViewType($viewType.type, $viewType.listType); $groupObject.setPivotOptions($viewType.options);
	                                           $groupObject.setCustomTypeRenderFunction($viewType.customRenderFunction); $groupObject.setCustomOptions($viewType.customOptions);
	                                           $groupObject.setMapTileProvider($viewType.mapTileProvider);}
		|	pageSize=formGroupObjectPageSize { $groupObject.setPageSize($pageSize.value); }
		|	update=formGroupObjectUpdate { $groupObject.setUpdateType($update.updateType); }
		|	relative=formGroupObjectRelativePosition { $groupObject.setLocation($relative.location); }
		|	group=formGroupObjectGroup { $groupObject.setPropertyGroupName($group.formObjectGroup); }
		|   extID=formExtID { $groupObject.setIntegrationSID($extID.extID); }
		|   formExtKey { $groupObject.setIntegrationKey(true); }
		|   formSubReport { $groupObject.setSubReport($formSubReport.pathProperty);  }
		|   background=formGroupObjectBackground { $groupObject.setBackground($background.background); }
		|   foreground=formGroupObjectForeground { $groupObject.setForeground($foreground.foreground); }
		)*
	;

formTreeGroupObjectOptions returns [ScriptingTreeGroup treeGroup]
@init { $treeGroup = new ScriptingTreeGroup(); }
	:	(	relative=formGroupObjectRelativePosition { $treeGroup.location = $relative.location; }
		)*
	;

formGroupObject returns [GroupObjectEntity groupObject]
	:	sdecl=formSingleGroupObjectDeclaration { $groupObject = $sdecl.groupObject; }
	|	mdecl=formMultiGroupObjectDeclaration { $groupObject = $mdecl.groupObject; }
	;


formGroupObjectViewType returns [ClassViewType type, ListViewType listType, PivotOptions options, String customRenderFunction, FormLPUsage customOptions, String mapTileProvider]
	:	viewType=groupObjectClassViewType { $type = $viewType.type; $listType = $viewType.listType; $options = $viewType.options;
	                                        $customRenderFunction = $viewType.customRenderFunction; $mapTileProvider = $viewType.mapTileProvider;}
        (('OPTIONS'| 'HEADER') // HEADER is deprecated since 6.0, will be removed in 8.0, use OPTIONS instead
                decl=customOptionsGroupObjectContext { $customOptions = $decl.customOptions; })?
	;

groupObjectClassViewType returns [ClassViewType type, ListViewType listType, PivotOptions options, String customRenderFunction, String mapTileProvider]
	:   'PANEL' {$type = ClassViewType.PANEL;}
	|   'TOOLBAR' {$type = ClassViewType.TOOLBAR;}
	|   'POPUP' {$type = ClassViewType.POPUP;}
	|   'GRID' {$type = ClassViewType.LIST;}
    |	lType=listViewType { $listType = $lType.type; $options = $lType.options; $customRenderFunction = $lType.customRenderFunction; $mapTileProvider = $lType.mapTileProvider;}
	;

propertyClassViewType returns [ClassViewType type]
	:   'PANEL' {$type = ClassViewType.PANEL;}
	|   'GRID' {$type = ClassViewType.LIST;}
	|   'TOOLBAR' {$type = ClassViewType.TOOLBAR;}
	|   'POPUP' {$type = ClassViewType.POPUP;}
	;

propertyCustomView returns [String customRenderFunction, String customEditorFunction]
	:	'CUSTOM'
	            ((renderFun=stringLiteral { $customRenderFunction = $renderFun.val;})
	        |   ((renderFun=stringLiteral { $customRenderFunction = $renderFun.val;})?
	            pedt = propertyEditCustomView { $customEditorFunction = $pedt.customEditorFunction; }))
	;

// the selection, apart from who draws the value (propertyCustomView): SELECT followed by its element type, or NOSELECT
propertySelectView returns [String select]
	:	'SELECT' { $select = PropertyDrawEntity.SELECT + PropertyDrawEntity.AUTOSELECT; } ({ input.LA(1)!=ID }? ('AUTO' | type=stringLiteral { $select = PropertyDrawEntity.SELECT + $type.val;}))?
	    |
	    'NOSELECT' { $select = PropertyDrawEntity.NOSELECT; }
	;

propertyEditCustomView returns [String customEditorFunction]
    :
        // EDIT <type> is deprecated since 5.0, will be removed in 8.0, use CHANGE instead
        ('CHANGE' | ('EDIT' primitiveType)) { $customEditorFunction = "DEFAULT"; } (editFun=stringLiteral {$customEditorFunction = $editFun.val; })? // "DEFAULT" is hardcoded and used in GFormController.edit
    ;

listViewType returns [ListViewType type, PivotOptions options, String customRenderFunction, String mapTileProvider]

	:   'PIVOT' {$type = ListViewType.PIVOT;} opt = pivotOptions {$options = $opt.options; }
	|   'MAP' (tileProvider = stringLiteral)? {$type = ListViewType.MAP; $mapTileProvider = $tileProvider.val;}
	|   'CUSTOM' function=stringLiteral {$type = ListViewType.CUSTOM; $customRenderFunction = $function.val;}
	|   'CALENDAR' {$type = ListViewType.CALENDAR;}
    ;

customOptionsGroupObjectContext returns [FormLPUsage customOptions]
	:	propObj=formLPUsage{ $customOptions = $propObj.propUsage; }
	;

propertyGroupType returns [PropertyGroupType type]
	: 	('SUM' {$type = PropertyGroupType.SUM;} | 'MAX' {$type = PropertyGroupType.MAX;} | 'MIN' {$type = PropertyGroupType.MIN;})
	;

propertyPivotOrders returns [List<PropertyObjectEntity> properties = new ArrayList<>(), Boolean desc = false]
	: 	('DESC' { $desc = true; } )?
	    '('
        prop=formPropertyObject { $properties.add($prop.property); }
        (',' prop=formPropertyObject { $properties.add($prop.property); })*
        ')'
	;

// temporary it's definitely shouldn't be an option
propertyFormula returns [String formula, List<PropertyDrawEntity> operands]
@init {
    $operands = new ArrayList<>();
}
	: 	'FORMULA' f=stringLiteral { $formula = $f.val; }
	    '('
	        (pd=formPropertyDraw { $operands.add($pd.property); }
	        (',' pd=formPropertyDraw { $operands.add($pd.property); })*)?
	    ')'
	;

formGroupObjectPageSize returns [Integer value = null]
	:	'PAGESIZE' size=intLiteral { $value = $size.val; }
	;

staticRelativePosition returns [ComplexLocation location]
	:	'FIRST' { $location = ComplexLocation.FIRST(); }
    |	'LAST' { $location = ComplexLocation.LAST(); }
    |	'DEFAULT' { $location = ComplexLocation.DEFAULT(); }
	;

formGroupObjectRelativePosition returns [ComplexLocation<GroupObjectEntity> location]
	:	'AFTER' go=formGroupObjectEntity { $location = ComplexLocation.AFTER($go.groupObject); }
	|	'BEFORE' go=formGroupObjectEntity { $location = ComplexLocation.BEFORE($go.groupObject); }
	|	st=staticRelativePosition { $location = $st.location; }
	;

formPropertyDrawRelativePosition returns [ComplexLocation<PropertyDrawEntity> location, String propText]
	:	'AFTER' pd=formPropertyDraw { $location = ComplexLocation.AFTER($pd.property); $propText = $pd.text; }
	|	'BEFORE' pd=formPropertyDraw { $location = ComplexLocation.BEFORE($pd.property); $propText = $pd.text; }
	|	st=staticRelativePosition { $location = $st.location; }
	;

componentRelativePosition returns [ComplexLocation<ComponentView> location]
	:	'AFTER' cm=componentSelector { $location = ComplexLocation.AFTER($cm.component); }
	|	'BEFORE' cm=componentSelector { $location = ComplexLocation.BEFORE($cm.component); }
    |	st=staticRelativePosition { $location = $st.location; }
	;

navigatorElementRelativePosition returns [ComplexLocation<NavigatorElement> location]
	:	'AFTER' ne=navigatorElementSelector { $location = ComplexLocation.AFTER($ne.element); }
	|	'BEFORE' ne=navigatorElementSelector { $location = ComplexLocation.BEFORE($ne.element); }
	|	st=staticRelativePosition { $location = $st.location; }
	;

formGroupObjectBackground returns [FormLPUsage background]
    :	'BACKGROUND' propObj=formLPUsage { background = $propObj.propUsage; }
    ;

formGroupObjectForeground returns [FormLPUsage foreground]
    :	'FOREGROUND' propObj=formLPUsage { foreground = $propObj.propUsage; }
    ;

formGroupObjectUpdate returns [UpdateType updateType]
@init {
}
	:	'FIRST' { $updateType = UpdateType.FIRST; }
	|	'LAST' { $updateType = UpdateType.LAST; }
	|   'PREV' { $updateType = UpdateType.PREV; }
	|   'NULL' { $updateType = UpdateType.NULL; }
	;

formGroupObjectGroup returns [String formObjectGroup]
	:	'IN' groupName=compoundID { $formObjectGroup = $groupName.sid; }
	;

formExtID returns [String extID]
	:	'EXTID' id=stringLiteral { $extID = $id.val; }
	;

formExtKey
	:	'EXTKEY'
	;

formSubReport returns [PropertyObjectEntity pathProperty]
	:	'SUBREPORT' (prop=formPropertyObject { pathProperty = $prop.property; })?
	;

formSingleGroupObjectDeclaration returns [GroupObjectEntity groupObject]
	:	foDecl=formObjectDeclaration[true] { $groupObject = $foDecl.groupObject; }
	;

formMultiGroupObjectDeclaration returns [GroupObjectEntity groupObject]
@init {
    String name = null;
	List<ObjectEntity> objects = new ArrayList<>();
}
	:	(gname=ID { name = $gname.text; } EQ)?
		'('
			objDecl=formObjectDeclaration[false] { objects.add($objDecl.object); }
			(',' objDecl=formObjectDeclaration[false] { objects.add($objDecl.object); })*
		')'
        {
            if (inMainParseState()) {
                $groupObject = $formStatement::form.addScriptingGroupObject(name, objects, self.getVersion(), getCurrentDebugPoint(true));
            }
        }
	;

formObjectOptions returns [ScriptingObject object]
@init { $object = new ScriptingObject(); }
	:	(	'ON' 'CHANGE' faprop=formActionObject { $object.event = $faprop.action; }
		|	'EXTID' eid=stringLiteral { $object.integrationSID = $eid.val; }
		|	'PARENT' decl=formExprDeclaration { $object.parentProperty = $decl.property; $object.parentMapping = $decl.mapping; }
		)*
	;

formObjectDeclaration[boolean single] returns [ObjectEntity object, GroupObjectEntity groupObject]
@init {
	String name = null;
	String className = null;
	LocalizedString caption = null;
}
	:	((objectName=ID { name = $objectName.text; })? (c=localizedStringLiteral { caption = $c.val; })? EQ)?
		id=classId {
            className = $id.sid;
		    if (inMainParseState()) {
                $object = $formStatement::form.addScriptingObject(name, className, self.getVersion());
                if(single)
                    $groupObject = $formStatement::form.addScriptingGroupObject(null, asList($object), self.getVersion(), getCurrentDebugPoint(true));
            }
		}
		objOpts=formObjectOptions
		{
		    if (inMainParseState()) {
		        $objOpts.object.caption = caption;
		        $formStatement::form.applyObjectOptions($object, $objOpts.object, self.getVersion());
            }
		}
	;
	
formPropertiesList
@init {
	List<PropertyDrawEntity> propertyDraws = new ArrayList<>();
	List<FormPropertyOptions> options = new ArrayList<>();
}
@after {
	if (inMainParseState()) { // only locations
		$formStatement::form.applyPropertyOptions(propertyDraws, $opts.options, options, self.getVersion());
	}
}
	:	('PROPERTIES' '(' objects=idList ')' opts=formPropertyOptionsList list=formPropertyUList[$objects.ids, $opts.options]
		{
			propertyDraws = $list.propertyDraws;
			options = $list.options;
		}
	|	'PROPERTIES' opts=formPropertyOptionsList mappedList=formMappedPropertiesList[$opts.options]
		{
			propertyDraws = $mappedList.propertyDraws;
			options = $mappedList.options;
		})
	;

// form controller API allow-list (issue #1650): actions/properties callable via the form controller exec/change,
// bypassing the @@api/enableAPI gate, optionally under an alias. Phase 1 is access + aliasing only (no parameter mapping).
formAPIList
	:	'CUSTOMS' formAPIItem (',' formAPIItem)*
	;

formAPIItem
@init {
	String alias = null;
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedAPIEntry(alias, $u.propUsage, self.getVersion());
	}
}
	:	(a=ID EQ { alias = $a.text; })? u=actionOrPropertyUsage
	;

formExtendPropertiesList
@init {
	List<PropertyDrawEntity> propertyDraws = new ArrayList<>();
	List<FormPropertyOptions> options = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$formStatement::form.applyPropertyOptions(propertyDraws, $opts.options, options, self.getVersion());
	}
}
	:	'EXTEND' 'PROPERTIES'
		opts=formPropertyOptionsList
		first=formExtendMappedPropertyListItem[$opts.options]
		{
			propertyDraws.add($first.propertyDraw);
			options.add($first.itemOpts);
		}
		(',' next=formExtendMappedPropertyListItem[$opts.options]
		{
			propertyDraws.add($next.propertyDraw);
			options.add($next.itemOpts);
		})*
	;

formExtendMappedPropertyListItem[FormPropertyOptions commonOptions] returns [PropertyDrawEntity propertyDraw, FormPropertyOptions itemOpts]
@init {
	LocalizedString caption = null;
}
	:	(c=localizedStringLiteral { caption = $c.val; } EQ)?
		prop=formPropertyDraw
		{
			$propertyDraw = $prop.property;
		}
		itemOptions=formPropertyOptionsList
		{
			$itemOpts = $itemOptions.options;
			if (inMainParseState()) {
				$formStatement::form.applyPropertyOptions($propertyDraw, commonOptions, $itemOpts, caption, self.getVersion());
			}
		}
	;

// потенциально две проблемы с убиранием =pE -> (a=)?pe | pe решается простым lookahead, два pe подряд SHOWIF pe pe, факторится с ? так чтобы formPropertyOptionsList заканчивался на pe а дальше formMappedProperty | pe после чего formMappedProperty lookahead'ся 
formPropertyOptionsList returns [FormPropertyOptions options]
@init {
	$options = new FormPropertyOptions();
}
	:	(	editType = propertyEditTypeLiteral { $options.setEditType($editType.val); }
	    |   'SELECTOR' { $options.setSelector(true); }
		|	'HINTNOUPDATE' { $options.setHintNoUpdate(true); }
		|	'HINTTABLE' { $options.setHintTable(true); }
        |   fs = formSessionScopeClause { $options.setFormSessionScope($fs.result); }
		|	'APPLY' { $options.setApplyChange(true); }
		|	'OPTIMISTICASYNC' { $options.setOptimisticAsync(true); }
		|	'COLUMNS' (columnsName=stringLiteral)? '(' ids=nonEmptyIdList ')' { $options.setColumns($columnsName.text, getGroupObjectsList($ids.ids, self.getVersion())); }
		|	'SHOWIF' propObj=formPropertyObject { $options.setShowIf($propObj.property); }
		|	'DISABLEIF' propObj=formPropertyObject { $options.setDisableIf($propObj.property); }
		|	'READONLYIF' propObj=formPropertyObject { $options.setReadOnlyIf($propObj.property); }
		|	'CLASS' propObj=formPropertyObject { $options.setValueElementClass($propObj.property); }
		|	'BACKGROUND' propObj=formPropertyObject { $options.setBackground($propObj.property); }
		|	'FOREGROUND' propObj=formPropertyObject { $options.setForeground($propObj.property); }
		|	('IMAGE' ('AUTO' | propObj=formPropertyObject)? { $options.setImage($propObj.literal, $propObj.property); } | 'NOIMAGE' { $options.setImage(AppServerImage.NULL, null); } )
		|	'HEADER' propObj=formPropertyObject { $options.setHeader($propObj.property); }
		|	'FOOTER' propObj=formPropertyObject { $options.setFooter($propObj.property); }
		|	viewType=propertyClassViewType { $options.setViewType($viewType.type); }
		|	customView=propertyCustomView { $options.setCustomRenderFunction($customView.customRenderFunction); $options.setCustomEditorFunction($customView.customEditorFunction); }
		|	selectView=propertySelectView { $options.setSelect($selectView.select); }
		|	'NOCUSTOM' { $options.setCustom(Custom.NOCUSTOM); }
		|	'PIVOT' pgt=propertyGroupType { $options.setAggrFunc($pgt.type); }
		|	'PIVOT' 'LAST' pla=propertyPivotOrders { $options.setLastAggr($pla.properties, $pla.desc); }
		|	'PIVOT' 'ORDER' po=propertyPivotOrders { $options.setPivotOrder($po.properties, $po.desc); }
		|	'PIVOT' pf=propertyFormula { $options.setFormula($pf.formula, $pf.operands); }
		|	'DRAW' toDraw=formGroupObjectEntity { $options.setToDraw($toDraw.groupObject); }
		|   pl=formPropertyDrawRelativePosition { $options.setLocation($pl.location, $pl.propText); }
		|	'QUICKFILTER' pdraw=formPropertyDraw { $options.setQuickFilterPropertyDraw($pdraw.property); }
		|	'ON' et=formEventType prop=formActionObject { $options.addEventAction($prop.action, $et.type, $et.before, $et.contextMenuCaption, $et.keyPress); }
		|	'EVENTID' id=stringLiteral { $options.setEventId($id.val); }
		|	'ATTR' { $options.setAttr(true); }
		|   'IN' groupName=compoundID { $options.setGroupName($groupName.sid); }
		|   ('EXTID' id=stringLiteral { $options.setIntegrationSID($id.val); } | 'NOEXTID' { $options.setIntegrationSID("NOEXTID"); })
		|   'EXTNULL' { $options.setExtNull(true); }
		|   ol=formPropertyOptionOrderLiteral { $options.setFixedOrder($ol.fixed); $options.setDescending($ol.descending); }
		|   'FILTER' { $options.setFilter(true); }
		|   'COLUMN' { $options.setPivotColumn(true); }
		|   'ROW' { $options.setPivotRow(true); }
		|   'MEASURE' { $options.setPivotMeasure(true); }
		|   st = stickyOption { $options.setSticky($st.sticky); }
		|   sync = syncTypeLiteral { $options.setSync($sync.val); }
		|   'OPTIONS' propObj=formPropertyObject { options.setPropertyCustomOptions($propObj.property); }
		)*
	;

formPropertyDraw returns [PropertyDrawEntity property]
	:	prop=formPropertyDrawSelector
		{
			if (inMainParseState()) {
				$property = $formStatement::form.getPropertyDraw($prop.sid, $prop.name, self.getVersion());
			}
		}
	;

// a property of a form as it is written - by its name, or by its name and objects -, found by the one it is written
// for (formPropertyDraw, formPropertyID, formComponentSelector, formComponentIDSelector)
formPropertyDrawSelector returns [String sid, String name]
	:	id=ID { $sid = $id.text; $name = $id.text; }
	|	prop=mappedPropertyDraw
		{
			if (inMainParseState()) {
				$sid = PropertyDrawEntity.createSID($prop.name, $prop.mapping);
			}
			$name = $prop.name;
		}
	;

formMappedPropertiesList[FormPropertyOptions commonOptions] returns [List<PropertyDrawEntity> propertyDraws, List<FormPropertyOptions> options]
@init {
	$propertyDraws = new ArrayList<>();
	$options = new ArrayList<>();
}
	:	first=formMappedPropertyListItem[commonOptions]
		{
			$propertyDraws.add($first.propertyDraw);
			$options.add($first.opts);
		}
		(',' next=formMappedPropertyListItem[commonOptions]
		{
			$propertyDraws.add($next.propertyDraw);
			$options.add($next.opts);
		})*
	;

formMappedPropertyListItem[FormPropertyOptions commonOptions] returns [PropertyDrawEntity propertyDraw, FormPropertyOptions opts]
@init {
	String alias = null;
	LocalizedString caption = null;
	AbstractFormActionOrPropertyUsage lpUsage = null;
}
	:	(
			mappedProp=formMappedProperty
			{
        		lpUsage = $mappedProp.propUsage;
			}
		|
		    (
		    	(id=simpleNameOrWithCaption { alias = $id.name; caption = $id.caption; })?
				EQ
				(   mappedProp = formMappedPredefinedOrAction // formMappedProperty without simple f(a,b) - formExprDeclaration will proceed this (otherwise x=f(a,b)*g(a,b) will be parsed as x=f(a,b))
                    { lpUsage = $mappedProp.propUsage; }
				|   expr=formExprOrTrivialLADeclaration
				    {
                        if(inMainParseState()) {
                            if($expr.fu != null)
                                lpUsage = $expr.fu;
                            else // we don't need checkPropertyIsNew because it is checked in makeActionOrPropertyPublic(FormLAPUsage)
                                lpUsage = new FormLPUsage($expr.property, $expr.mapping, $expr.signature);
                        }
				    }
				|	action=formActionDeclaration
				    {
                        if(inMainParseState()) {
                            lpUsage = new FormLAUsage($action.action, $action.mapping, $action.signature);
                        }
				    })
				)
			)
		{
		    if (inMainParseState()) {
		        $propertyDraw = $formStatement::form.addScriptingPropertyDraw(alias, lpUsage, commonOptions, self.getVersion(), getCurrentDebugPoint(true));
            }
		}
		options=formPropertyOptionsList
		{
			$opts = $options.options;
		    if (inMainParseState()) {
		        $formStatement::form.applyPropertyOptions($propertyDraw, commonOptions, $opts, caption, self.getVersion());
            }
		}
	;

formPropertyObject returns [PropertyObjectEntity property = null, Object literal]
	:   fd = designOrFormPropertyObject[null] { $property = $fd.property; $literal = $fd.literal; }
	;

designPropertyObject returns [PropertyObjectEntity property = null, Object literal]
	:   fd = designOrFormPropertyObject[$designStatement::design] { $property = $fd.property; $literal = $fd.literal; }
	;

// may be used in design
designOrFormPropertyObject[ScriptingFormView design] returns [PropertyObjectEntity property = null, Object literal]
@init {
    AbstractFormPropertyUsage propUsage = null;
}
	:	expr=designOrFormExprDeclaration[design] { propUsage = new FormLPUsage($expr.property, $expr.mapping); $literal = $expr.literal; }
		{
			if (inMainParseState()) {
			    if(design != null)
			        $property = design.addPropertyObject(propUsage);
                else
				    $property = $formStatement::form.addPropertyObject(propUsage);
			}
		}
	;

formLPUsage returns [FormLPUsage propUsage]
	:	expr=designOrFormExprDeclaration[null] { propUsage = new FormLPUsage($expr.property, $expr.mapping); }
	;

formActionObject returns [ActionObjectEntity action = null]
@init {
    AbstractFormActionUsage propUsage = null;
    ImOrderSet<String> mapping = null;
}
	:	(	mProperty=mappedPropertyObjectUsage { propUsage = new FormActionUsage($mProperty.propUsage, $mProperty.mapping); }
		|	mAction=formActionDeclaration { propUsage = new FormLAUsage($mAction.action, $mAction.mapping); }
		)
		{
			if (inMainParseState()) {
				$action = $formStatement::form.addActionObject(propUsage);
			}
		}
	;

formGroupObjectEntity returns [GroupObjectEntity groupObject]
	:	id = ID { 
			if (inMainParseState()) {
				$groupObject = $formStatement::form.getGroupObjectEntity($ID.text, self.getVersion());
			} 
		}
	;

formMappedProperty returns [BaseFormActionOrPropertyUsage propUsage]
@after {
    $propUsage.setMapping($objects.ids); // // need this because mapping is parsed after usage
}
	:	pu=formPropertyUsage[null] { $propUsage = $pu.propUsage; }
		'('
			objects=idList
		')'
	;

formMappedPredefinedOrAction returns [BaseFormActionOrPropertyUsage propUsage] // actually FormPredefinedUsage or FormActionUsage 
@after {
    $propUsage.setMapping($objects.ids); // // need this because mapping is parsed after usage
}
	:	pu=formPredefinedOrActionUsage[null] { $propUsage = $pu.propUsage; }
		'('
			objects=idList
		')'
	;

mappedPropertyObjectUsage returns [NamedPropertyUsage propUsage, List<String> mapping]
	:	pu=propertyUsage { $propUsage = $pu.propUsage; }
		'('
			objects=idList { $mapping = $objects.ids; }
		')'
	;

mappedPropertyDraw returns [String name, List<String> mapping]
	:	pDrawName=mappedPropertyDrawName { $name = $pDrawName.name; }
		'('
		list=idList { $mapping = $list.ids; }
		')'
	;

// a draw is referenced by its SID name, which is either an ordinary ID or a predefined operator (NEW[class]/NEWEDIT[class]/EDIT[class]/VALUE/INTERVAL/DELETE),
// so that built-in operator draws resolve the same way as ordinary ones
mappedPropertyDrawName returns [String name]
	:	id=ID { $name = $id.text; }
	|	p=predefinedPropertyName { $name = $p.systemName + ($p.signature == null ? "" : "[" + $p.signature + "]"); }
	;

// the predefined form operators and their optional [class] signature, shared by the declaration side (formPredefinedUsage) and the reference side (mappedPropertyDrawName)
predefinedPropertyName returns [String systemName, String signature]
	:	(
				(	cid='NEW'		{ $systemName = $cid.text; }
				|	cid='NEWEDIT'	{ $systemName = $cid.text; }
				|	cid='EDIT'		{ $systemName = $cid.text; }
				)
				( '[' clId=compoundID ']' { $signature = $clId.sid; } )?
			)
	|	cid='VALUE'		{ $systemName = $cid.text; }
	|	cid='INTERVAL'	{ $systemName = $cid.text; }
	|	cid='DELETE'	{ $systemName = $cid.text; }
	;

formPropertyUList[List<String> mapping, FormPropertyOptions commonOptions] returns [List<PropertyDrawEntity> propertyDraws, List<FormPropertyOptions> options]
@init {
	$propertyDraws = new ArrayList<>();
	$options = new ArrayList<>();
}
	:	first=formPropertyUListItem[mapping, commonOptions]
		{
			$propertyDraws.add($first.propertyDraw);
			$options.add($first.opts);
		}
		(',' next=formPropertyUListItem[mapping, commonOptions]
		{
			$propertyDraws.add($next.propertyDraw);
			$options.add($next.opts);
		})*
	;

formPropertyUListItem[List<String> mapping, FormPropertyOptions commonOptions] returns [PropertyDrawEntity propertyDraw, FormPropertyOptions opts]
@init {
	String alias = null;
	LocalizedString caption = null;
}
	:	(id=simpleNameOrWithCaption EQ { alias = $id.name; caption = $id.caption; })?
		pu=formPropertyUsage[mapping]
		{
		    if (inMainParseState()) {
		        $propertyDraw = $formStatement::form.addScriptingPropertyDraw(alias, $pu.propUsage, commonOptions, self.getVersion(), getCurrentDebugPoint(true));
            }
		}
		options=formPropertyOptionsList
		{
			$opts = $options.options;
		    if (inMainParseState()) {
		        $formStatement::form.applyPropertyOptions($propertyDraw, commonOptions, $opts, caption, self.getVersion());
            }
		}
	;

formPropertyUsage[List<String> mapping] returns [BaseFormActionOrPropertyUsage propUsage]
@init {
   String systemName = null;
   List<String> signature = null;
}
	:	fpp = actionOrPropertyUsage { $propUsage = $fpp.propUsage.createFormUsage(mapping); } 
	    |	
	    fpd = formPredefinedUsage[mapping] { $propUsage = $fpd.propUsage; }
   ;
   
formPredefinedUsage[List<String> mapping] returns [FormPredefinedUsage propUsage]
    :	p=predefinedPropertyName
		{
			$propUsage = new FormPredefinedUsage(new NamedPropertyUsage($p.systemName, $p.signature == null ? null : Collections.singletonList($p.signature)), mapping);
		}
;

formPredefinedOrActionUsage[List<String> mapping] returns [BaseFormActionOrPropertyUsage propUsage] // actually FormPredefinedUsage or FormActionUsage
	:	('ACTION' pu = propertyUsage { $propUsage = new ActionUsage($pu.propUsage).createFormUsage(mapping); }) 
	    |	
	    fpd = formPredefinedUsage[mapping] { $propUsage = $fpd.propUsage; }

;

nonEmptyActionOrPropertyUsageList returns [List<ActionOrPropertyUsage> propUsages]
@init {
	$propUsages = new ArrayList<>();
}
	:	first=actionOrPropertyUsage { $propUsages.add($first.propUsage); }
		(',' next=actionOrPropertyUsage { $propUsages.add($next.propUsage); })*
	;

actionOrPropertyUsage returns [ActionOrPropertyUsage propUsage]
@init {
   boolean action = false;
}
    :
        ('ACTION' { action = true; } )?
        pu=propertyUsage { $propUsage = action ? new ActionUsage($pu.propUsage) : new PropertyElseActionUsage($pu.propUsage); }    
    ;

formFiltersList
@init {
	List<PropertyDrawOrPropertyExpr> properties = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedFilters(properties, self.getVersion());
	}
}
	:	'FILTERS'
	    decl=propertyDrawOrPropertyExprFilter
		{
			properties.add($decl.result);
		}
	    (','
	    	decl=propertyDrawOrPropertyExprFilter
	    	{
	    		properties.add($decl.result);
	    	}
	    )*
	;

// the entry is checked as it is parsed, so that an error points at it, not at the end of the block
propertyDrawOrPropertyExprFilter returns [PropertyDrawOrPropertyExpr result]
	:	decl=propertyDrawOrPropertyExpr
		{
			$result = $decl.result;
			if (inMainParseState())
				$formStatement::form.checkScriptedFilter($result);
		}
	;

formHintsList
@init {
	boolean hintNoUpdate = true;
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedHints(hintNoUpdate, $list.propUsages, self.getVersion());
	}
}
	:	(('HINTNOUPDATE') | ('HINTTABLE' { hintNoUpdate = false; })) 'LIST'
		list=nonEmptyPropertyUsageList
	;

formEventsList
@init {
	List<ActionObjectEntity> actions = new ArrayList<>();
	List<FormServerEvent> types = new ArrayList<>();
	List<Boolean> replaces = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedFormEvents(actions, types, replaces, self.getVersion());
	}
}
	:	('EVENTS')?
		decl=formEventDeclaration { actions.add($decl.action); types.add($decl.type); replaces.add($decl.replace); }
		(',' decl=formEventDeclaration { actions.add($decl.action); types.add($decl.type); replaces.add($decl.replace); })*
	;


formEventDeclaration returns [ActionObjectEntity action, FormServerEvent type, Boolean replace = null]
@init {
    Boolean before = null;
}
	:	'ON'
		(	'OK' ('BEFORE' { before = true; } | 'AFTER' { before = false; })? { $type = before == null ? FormEventType.OK : (before ? FormEventType.BEFOREOK : FormEventType.AFTEROK); }
		|	'APPLY' ('BEFORE' { before = true; } | 'AFTER' { before = false; })? { $type = before == null ? FormEventType.APPLY : (before ? FormEventType.BEFOREAPPLY : FormEventType.AFTERAPPLY); }
		|	'CLOSE'	 { $type = FormEventType.CLOSE; }
		|	'INIT'	 { $type = FormEventType.INIT; }
		|	'CANCEL' { $type = FormEventType.CANCEL; }
		|	'DROP'	 { $type = FormEventType.DROP; }
		|	'QUERYOK'	 { $type = FormEventType.QUERYOK; }
		|	'QUERYCLOSE'	 { $type = FormEventType.QUERYCLOSE; }
		| 	changeEvent = changeEventDeclaration { $type = $changeEvent.type; }
		| 	containerEvent=formContainerEventDeclaration { $type = new FormContainerEvent($containerEvent.component, $containerEvent.collapse); }
		| 	schedule = scheduleEventDeclaration { $type = new FormServerScheduler($schedule.period, $schedule.fixed); }
		)
		('REPLACE' { $replace = true; } | 'NOREPLACE' { $replace = false; } )?
		faprop=formActionObject { $action = $faprop.action; }
	;

changeEventDeclaration returns [FormServerEvent type]
@init {
    Boolean before = null;
}
    :
    'CHANGE' objectId=ID { $type = new ObjectEventObject($objectId.text); }
    |
    'CHANGE'? (
        ('OBJECT' objectId=ID { $type = new ObjectEventObject($objectId.text); }
        |  'FILTER' objectId=ID { $type = new GroupObjectEventObject($objectId.text, GroupObjectEventObject.Type.FILTER); }
        |  'ORDER' objectId=ID { $type = new GroupObjectEventObject($objectId.text, GroupObjectEventObject.Type.ORDER); }
        |  'SELECT' objectId=ID { $type = new GroupObjectEventObject($objectId.text, GroupObjectEventObject.Type.SELECT); }
        |  'FILTERS' objectId=ID { $type = new UserEventObject($objectId.text, UserEventObject.Type.FILTER); }
        |  'ORDERS' objectId=ID { $type = new UserEventObject($objectId.text, UserEventObject.Type.ORDER); }
        |  'PROPERTY' ('BEFORE' { before = true; } | 'AFTER' { before = false; })? prop=formPropertyDraw { $type = new FormChangeEvent($prop.property, before); }
        |  'FILTERGROUPS' filterGroupId=ID { $type = new UserEventObject($filterGroupId.text, UserEventObject.Type.FILTERGROUP); }
        |  'FILTERS' 'PROPERTY' prop=formPropertyDraw { if (inMainParseState()) { $type = new UserEventObject($prop.property.getSID(), UserEventObject.Type.FILTERPROPERTY); } }
        |  'SELECT' 'PROPERTY' prop=formPropertyDraw { if (inMainParseState()) { $type = new UserEventObject($prop.property.getSID(), UserEventObject.Type.SELECTPROPERTY); } }
        )
     )
    ;

formContainerEventDeclaration returns [ComponentView component, boolean collapse = false]
@init {
	ScriptingFormView formView = null;
}
    :   ('COLLAPSE' { $collapse = true; } | 'EXPAND' | 'TAB')
        {
            if(inMainParseState()) {
                formView = self.getFormDesign($formStatement::form.getForm());
            }
        }
        comp=formComponentSelector[formView] {
            if (inMainParseState()) {
                $component = $comp.component;
            }
        }
    ;

scheduleEventDeclaration returns [int period, boolean fixed]
	:   'SCHEDULE' 'PERIOD' periodLiteral=intLiteral { $period = $periodLiteral.val; } ('FIXED' { $fixed = true; })?
	;

filterGroupDeclaration
@init {
    boolean extend = false;
	String filterGroupSID = null;
	boolean noNull = false;
	List<RegularFilterInfo> filters = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedRegularFilterGroup(filterGroupSID, noNull, filters, extend, self.getVersion());
	}
}
	:	('EXTEND' { extend = true; } )?
	    'FILTERGROUP' sid=ID { filterGroupSID = $sid.text; } ('NULL' { noNull = false; } | 'NONULL' { noNull = true; })?
		( rf=formRegularFilterDeclaration { filters.add($rf.filter); } )*
	;
	
formRegularFilterDeclaration returns [RegularFilterInfo filter]
@init {
	String keyEvent = null;
	String mouseEvent = null;
	boolean isMouseEvent = false;
	boolean showKey = true;
	boolean showMouse = true;
}
    :   'FILTER' caption=localizedStringLiteral fd=formExprDeclaration (
            { isMouseEvent = false; showKey = true; showMouse = true; } ('KEY' | 'MOUSE' { isMouseEvent = true; })?
            key=stringLiteral {if(isMouseEvent) mouseEvent = $key.val; else keyEvent = $key.val;}
            ('SHOW' | 'HIDE' { if(isMouseEvent) showMouse = false; else showKey = false; })?
            )* setDefault=filterSetDefault
        {
            $filter = new RegularFilterInfo($caption.val, keyEvent, showKey, mouseEvent, showMouse, $fd.property, $fd.mapping, $fd.text, $setDefault.isDefault);
        }
    ;
	
formExprDeclaration returns [LP property, ImOrderSet<String> mapping, List<ResolveClassSet> signature]
    :   dfe = designOrFormExprDeclaration[null] { $property = $dfe.property; $mapping = $dfe.mapping; $signature = $dfe.signature; }
    ;

designOrFormExprDeclaration[ScriptingFormView design] returns [LP property, ImOrderSet<String> mapping, List<ResolveClassSet> signature, Object literal]
@init {
	List<TypedParameter> context = new ArrayList<>();
	if (inMainParseState()) {
	    if(design != null)
	        context = design.getTypedObjectsNames(self.getVersion());
	    else
		    context = $formStatement::form.getTypedObjectsNames(self.getVersion());
	}
}
@after {
	if (inMainParseState()) {
		if($expr.literal != null)
		    $literal = $expr.literal.value;

		$mapping = self.getUsedNames(context, $expr.property.usedParams);
		$signature = self.getUsedClasses(context, $expr.property.usedParams);
	}
}
	:	expr=propertyExpressionOrLiteral[context, null] { if (inMainParseState()) { $property = self.checkSingleParam($expr.property).getLP(); } }
	;

formExprOrTrivialLADeclaration returns [LP property, ImOrderSet<String> mapping, List<ResolveClassSet> signature, FormActionOrPropertyUsage fu]
@init {
	List<TypedParameter> context = new ArrayList<>();
	if (inMainParseState()) {
		context = $formStatement::form.getTypedObjectsNames(self.getVersion());
	}
}
@after {
	if (inMainParseState()) {
	    if($expr.la != null)
	        $fu = $expr.la.action;
	    else { 
	        $property = self.checkSingleParam($expr.property).getLP();
            $mapping = self.getUsedNames(context, $expr.property.usedParams);
            $signature = self.getUsedClasses(context, $expr.property.usedParams);
        }  
	}	
}
	:	expr=propertyExpressionOrTrivialLA[context, null, false]
	;

formActionDeclaration returns [LA action, ImOrderSet<String> mapping, List<ResolveClassSet> signature]
@init {
	List<TypedParameter> context = new ArrayList<>();
	if (inMainParseState()) {
		context = $formStatement::form.getTypedObjectsNames(self.getVersion());
	}
}
@after {
	if (inMainParseState()) {
		$mapping = self.getUsedNames(context, $aDB.action.usedParams);
		$signature = self.getUsedClasses(context, $aDB.action.usedParams);
	}
}
	:	aDB=listTopContextDependentActionDefinitionBody[context, false, false] { if (inMainParseState()) { $action = $aDB.action.getLP(); } }
	;
	
filterSetDefault returns [boolean isDefault = false]
	:	('DEFAULT' { $isDefault = true; })?
	;

userFiltersDeclaration
@init {
	List<PropertyDrawEntity> properties = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedUserFilters(properties, self.getVersion());
	}
}
	:	'USERFILTERS'
		prop=formPropertyDraw { properties.add($prop.property); }
		(',' prop=formPropertyDraw { properties.add($prop.property); } )*
	;

formOrderByList
@init {
	List<PropertyDrawOrPropertyExpr> properties = new ArrayList<>();
	List<Boolean> orders = new ArrayList<>();
	boolean addFirst = false;
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addScriptedDefaultOrder(properties, orders, addFirst, self.getVersion());
	}
}
	:	'ORDERS'
	    ('FIRST' { addFirst = true; })?
	    orderedProp=propertyDrawOrPropertyExprWithOrder
		{
			properties.add($orderedProp.result);
			orders.add($orderedProp.descending);
		}
		(',' orderedProp=propertyDrawOrPropertyExprWithOrder
		{
			properties.add($orderedProp.result);
			orders.add($orderedProp.descending);
		} )*
	;

propertyDrawOrPropertyExprWithOrder returns [PropertyDrawOrPropertyExpr result, boolean descending = false]
	:	decl=propertyDrawOrPropertyExpr
		{
			$result = $decl.result;
			if (inMainParseState()) // as in propertyDrawOrPropertyExprFilter
				$formStatement::form.checkScriptedOrder($result);
		}
		('DESC' { $descending = true; })?
	;

propertyDrawOrPropertyExpr returns [PropertyDrawOrPropertyExpr result = new PropertyDrawOrPropertyExpr()]
@init {
	List<TypedParameter> context = new ArrayList<>();
	if (inMainParseState()) {
		context = $formStatement::form.getTypedObjectsNames(self.getVersion());
	}
}
	:	expr=propertyExpressionOrTrivialLAOrCompoundID[context, null]
		{
			if (inMainParseState()) {
				// a bare name that is no object, and a call of an action, give no mapping: they can only name a property or an action on the form
				if ($expr.property != null && ($expr.id == null || $expr.id.error == null))
					$result.mapping = self.getUsedNames(context, $expr.property.usedParams);
				$result.propertyDraw = $formStatement::form.getUserPropertyDraw($result.mapping, $expr.property, $expr.la, $expr.id, self.getVersion());
				$result.propertyExpr = $expr.property;
			}
		}
		('USER' { $result.fixed = false; } | 'FIXED' { $result.fixed = true; })?
	;

orderLiteral returns [boolean descending = false]
    :   'ORDER' ('DESC' { $descending = true; })?
    ;

formPropertyOptionOrderLiteral returns [Boolean fixed = null, boolean descending = false]
    :   'ORDER' ('USER' { $fixed = false; } | 'FIXED' { $fixed = true; })? ('DESC' { $descending = true; })?
    ;

formPivotOptionsDeclaration
@init {
	List<Pair<String, PivotOptions>> pivotOptions = new ArrayList<>();
	List<List<PropertyDrawEntityOrPivotColumn>> pivotColumns = new ArrayList<>();
	List<List<PropertyDrawEntityOrPivotColumn>> pivotRows = new ArrayList<>();
	List<PropertyDrawEntity> pivotMeasures = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$formStatement::form.addPivotOptions(pivotOptions, pivotColumns, pivotRows, pivotMeasures, self.getVersion());
	}
}
	:	'PIVOT'
	    (   (options=groupObjectPivotOptions { pivotOptions.add(Pair.create($options.groupObject, $options.options)); })
        |   ('COLUMNS' column=pivotPropertyDrawList { pivotColumns.add($column.props); } (',' column=pivotPropertyDrawList { pivotColumns.add($column.props); } )*)
        |   ('ROWS' row=pivotPropertyDrawList { pivotRows.add($row.props); } (',' row=pivotPropertyDrawList { pivotRows.add($row.props); } )*)
        |   ('MEASURES' measure=formPropertyDraw { pivotMeasures.add($measure.property); } (',' measure=formPropertyDraw { pivotMeasures.add($measure.property); } )*)
        )+
	;

groupObjectPivotOptions returns [String groupObject, PivotOptions options = new PivotOptions()]
    :   group=ID { $groupObject = $group.text; }
		opt = pivotOptions {$options = $opt.options; }
    ;

pivotOptions returns [PivotOptions options = new PivotOptions()]
    :
    (   t=stringLiteral { $options.setType($t.val); }
    |   a=propertyGroupType { $options.setAggregation($a.type); }
    |   ('SETTINGS'  { $options.setShowSettings(true); } | 'NOSETTINGS'  { $options.setShowSettings(false); })
    |   ('CONFIG'  sLiteral=stringLiteral { $options.setConfigFunction($sLiteral.val); })
    )*
    ;

pivotPropertyDrawList returns [List<PropertyDrawEntityOrPivotColumn> props = new ArrayList<>()]
	:	prop=pivotFormPropertyDraw { props.add($prop.property); }
	|   '(' prop=pivotFormPropertyDraw { props.add($prop.property); } (',' prop=pivotFormPropertyDraw { props.add($prop.property); } )* ')'
	;

pivotFormPropertyDraw returns [PropertyDrawEntityOrPivotColumn property]
    :   p=formPropertyDraw {property = $p.property; } | 'MEASURES' '(' group=formGroupObjectEntity { property = new PivotColumn($group.groupObject); } ')'
    ;

////////////////////////////////////////////////////////////////////////////////
//////////////////////////////// PROPERTY STATEMENT ////////////////////////////
////////////////////////////////////////////////////////////////////////////////

propertyStatement
scope {
	String topName;
	LocalizedString topCaption;
}
@init {
	List<TypedParameter> context = new ArrayList<>();
	List<ResolveClassSet> signature = null; 
	boolean dynamic = true;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
	
	String propertyName = null;
	LocalizedString caption = null;
	LP property = null;
	PropertySettings ps = new PropertySettings();
}
@after {
	if (inMainParseState() && property != null) { // == null when native
		property = self.addSettingsToProperty(property, propertyName, caption, context, signature, ps, point);
		self.setScriptInfo(property, $text, point);
	}
}
	:	declaration=actionOrPropertyDeclaration { if ($declaration.params != null) { context = $declaration.params; dynamic = false; } }
		{
			$propertyStatement::topName = propertyName = $declaration.name;
			$propertyStatement::topCaption = caption = $declaration.caption;
		}
        EQ
        pdef=propertyDefinition[context, dynamic, false, Collections.emptyList()] { property = $pdef.property; signature = $pdef.signature; }
        ((popt=propertyOptions[propertyName, caption, context, signature] { ps = $popt.ps; } ) | ';')
	;

actionStatement
scope {
	String topName;
	LocalizedString topCaption;
}
@init {
	List<TypedParameter> context = new ArrayList<>();
	List<ResolveClassSet> signature = null;
	boolean dynamic = true;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();

	String actionName = null;
	LocalizedString caption = null;
	LA action = null;
	ActionSettings as = new ActionSettings();
}
@after {
	if (inMainParseState()) {
        self.addSettingsToAction(action, actionName, caption, context, signature, as);
		self.setScriptInfo(action, $text, point);
	}
}
	:	'ACTION'?
	    declaration=actionOrPropertyDeclaration { if ($declaration.params != null) { context = $declaration.params; dynamic = false; } }
		{
			$actionStatement::topName = actionName = $declaration.name;
			$actionStatement::topCaption = caption = $declaration.caption;
		}
        (
            (   ciADB=contextIndependentActionDB[context] { if(inMainParseState()) { action = $ciADB.action; signature = $ciADB.signature; } }
                ((aopt=actionOptions[actionName, caption, context, signature] { as = $aopt.as; } ) | ';')
            )
        |
            (   aDB=listTopContextDependentActionDefinitionBody[context, dynamic, true] { if (inMainParseState()) { action = $aDB.action.getLP(); signature = $aDB.signature; }}
                (aopt=actionOptions[actionName, caption, context, signature]  { as = $aopt.as; } )?
            )
        )
	;

propertyDefinition[List<TypedParameter> context, boolean dynamic, boolean innerPD, List<TypedParameter> outerContext] returns [LP property, List<ResolveClassSet> signature, List<Integer> usedContext, boolean ci]
@init {
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
    if (inMainParseState()) {
        if($ci)
            self.propertyDefinitionCreated($property, point);

        if($property != null)
            $property.setExplicitClasses($signature); // we need to set it for innerPD also because they are used in resolving
    }
}
	:
	      ciPD=contextIndependentPD[context, dynamic, innerPD] { $property = $ciPD.property; $signature = $ciPD.signature; $usedContext = $ciPD.usedContext; $ci = true; }
    |	  exprOrCIPD=propertyExpressionOrContextIndependent[context, dynamic] {
                if($exprOrCIPD.ci != null) {
                    $property = $exprOrCIPD.ci.property; $signature = $exprOrCIPD.ci.signature; $usedContext = $exprOrCIPD.ci.usedContext; $ci = true;
                } else
                    if (inMainParseState()) {
                        $property = self.checkSingleParam($exprOrCIPD.property).getLP();
                        $usedContext = self.getResultInterfaces(outerContext.size(), $exprOrCIPD.property);
                        $signature = self.getClassesFromTypedParams(outerContext.size(), $usedContext, context);
                    }
           }
    |	  'NATIVE' classId '(' clist=classIdList ')' { if (inMainParseState()) { $signature = self.createClassSetsFromClassNames($clist.ids); }}
	;

actionOrPropertyDeclaration returns [String name, LocalizedString caption, List<TypedParameter> params]
	:	nameCaption=simpleNameWithCaption { $name = $nameCaption.name; $caption = $nameCaption.caption; }
		('(' paramList=typedParameterList ')' { $params = $paramList.params; })? 
	;


propertyExpression[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
    :   exprOrNotExpr=propertyExpressionOrNot[context, actions, dynamic] { $property = $exprOrNotExpr.property; }
        { if(inMainParseState()) { self.checkNotExprInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci); } }
;

propertyExpressionFull[List<TypedParameter> context] returns [LPWithParams property]
    :   exprOrCIPD=propertyExpressionOrContextIndependent[context, false] { $property = $exprOrCIPD.property; }
        {
            if(inMainParseState()) {
                self.checkNotExprInExpr($exprOrCIPD.property, $exprOrCIPD.ci);

                $property.getLP().setExplicitClasses(self.getClassesFromTypedParams(context)); // need this for ABSTRACT correct implementation
             }
        }
;

propertyExpressionOrContextIndependent[List<TypedParameter> context, boolean dynamic] returns [LPWithParams property, LPContextIndependent ci]
@init {
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
    :   exprOrNotExpr=propertyExpressionOrNot[context, null, dynamic] { $property = $exprOrNotExpr.property;  }
        {
            if(inMainParseState()) {
                $ci = self.checkCIInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci);
                if($property != null)
                    $property = self.patchExtendParams($property, context, dynamic, point);
            }
        }
;

propertyExpressionOrTrivialLA[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPTrivialLA la]
    :   exprOrNotExpr=propertyExpressionOrNot[context, actions, dynamic] { $property = $exprOrNotExpr.property;  }
        { if(inMainParseState()) { $la = self.checkTLAInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci); } }
;

propertyExpressionOrLiteral[List<TypedParameter> context, ActionStatementContext actions] returns [LPWithParams property, LPLiteral literal]
    :   exprOrNotExpr=propertyExpressionOrNot[context, actions, false] { $property = $exprOrNotExpr.property;  }
        { if(inMainParseState()) { $literal = self.checkLiteralInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci); } }
;

propertyExpressionOrCompoundID[List<TypedParameter> context, ActionStatementContext actions] returns [LPWithParams property, LPCompoundID id]
    :   exprOrNotExpr=propertyExpressionOrNot[context, actions, false] { $property = $exprOrNotExpr.property;  }
        { if(inMainParseState()) { $id = self.checkCompoundIDInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci); } }
;

propertyExpressionOrTrivialLAOrCompoundID[List<TypedParameter> context, ActionStatementContext actions] returns [LPWithParams property, LPTrivialLA la, LPCompoundID id]
    :   exprOrNotExpr=propertyExpressionOrNot[context, actions, false] { $property = $exprOrNotExpr.property;  }
        {
            if(inMainParseState()) {
                if($exprOrNotExpr.ci instanceof LPTrivialLA)
                    $la = (LPTrivialLA) $exprOrNotExpr.ci;
                else if($exprOrNotExpr.ci instanceof LPCompoundID)
                    $id = (LPCompoundID) $exprOrNotExpr.ci;
                else
                    self.checkNotExprInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci);
            }
        }
;

propertyExpressionOrNot[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
    if (inMainParseState()) {
        if($property != null)
            self.propertyDefinitionCreated($property.getLP(), point);
    }
}
	:	pe=ifPE[context, actions, dynamic] { $property = $pe.property; $ci = $pe.ci; }
	;


ifPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedIfProp(props);
	}
}
	:	firstExpr=orPE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
        ( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
        'IF' nextExpr=orPE[context, actions, dynamic] { props.add($nextExpr.property); }
        { if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } })*
	;

orPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedOrProp(props);
	}
}
	:	firstExpr=xorPE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
		'OR' nextExpr=xorPE[context, actions, dynamic] { props.add($nextExpr.property); }
		 { if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } })*
	;

xorPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedXorProp(props);
	}
}
	:	firstExpr=andPE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
		'XOR' nextExpr=andPE[context, actions, dynamic] { props.add($nextExpr.property); }
		{ if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } })*
	;

andPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedAndProp(props);
	}
}
	:	firstExpr=notPE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
		'AND' nextExpr=notPE[context, actions, dynamic] { props.add($nextExpr.property); }
        { if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } })*
	;

notPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	boolean notWas = false;
}
@after {
	if (inMainParseState() && notWas) {
		$property = self.addScriptedNotProp($notExpr.property);
	}
}
	:	'NOT' notExpr=notPE[context, actions, dynamic] { notWas = true; } { if(inMainParseState()) { self.checkNotExprInExpr($notExpr.property, $notExpr.ci); } }
	|	expr=equalityPE[context, actions, dynamic] { $property = $expr.property; $ci = $expr.ci; }
	;

equalityPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	LPWithParams leftProp = null, rightProp = null;
	String op = null;
}
@after {
	if (inMainParseState() && op != null) {
		$property = self.addScriptedEqualityProp(op, leftProp, rightProp, context);
	} else {
		$property = leftProp;
	}
}
	:	lhs=relationalPE[context, actions, dynamic] { leftProp = $lhs.property; $ci = $lhs.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($lhs.property, $ci); } }
		(operand=EQ_OPERAND { op = $operand.text; } | operand=EQ { op = $operand.text; })
		rhs=relationalPE[context, actions, dynamic] { rightProp = $rhs.property; }
		{ if(inMainParseState()) { self.checkNotExprInExpr($rhs.property, $rhs.ci); } })?
	;


relationalPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	LPWithParams leftProp = null, rightProp = null;
	LP mainProp = null;
	String op = null;
}
@after {
	if (inMainParseState())
	{
		if (op != null) {
			$property = self.addScriptedRelationalProp(op, leftProp, rightProp, context);
		} else {
			$property = leftProp;
		}
	}
}
	:	lhs=likePE[context, actions, dynamic] { leftProp = $lhs.property; $ci = $lhs.ci; }
		(
			(   { if(inMainParseState()) { $ci = self.checkNotExprInExpr($lhs.property, $ci); } }
			    operand=relOperand { op = $operand.text; }
			    rhs=likePE[context, actions, dynamic] { rightProp = $rhs.property; }
			    { if(inMainParseState()) { self.checkNotExprInExpr($rhs.property, $rhs.ci); } }
			)
		)?
	;


likePE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	LPWithParams leftProp = null, rightProp = null;
	boolean match = false;
}
@after {
	if (inMainParseState()) {
	    if(rightProp != null)
		    $property = self.addScriptedLikeProp(match, leftProp, rightProp);
	    else
		    $property = leftProp;
	}
}
	:	lhs=additiveORPE[context, actions, dynamic] { leftProp = $lhs.property; $ci = $lhs.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($lhs.property, $ci); } }
		('LIKE' | 'MATCH' { match = true; })
		rhs=additiveORPE[context, actions, dynamic] { rightProp = $rhs.property; }
        { if(inMainParseState()) { self.checkNotExprInExpr($rhs.property, $rhs.ci); } })?
	;

additiveORPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
	List<String> ops = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedAdditiveOrProp(ops, props);
	}
}
	:	firstExpr=additivePE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
		(operand=ADDOR_OPERAND nextExpr=additivePE[context, actions, dynamic] { ops.add($operand.text); props.add($nextExpr.property); }
        { if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } }))*
	;
	
	
additivePE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
	List<String> ops = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedAdditiveProp(ops, props);
	}
}
	:	firstExpr=multiplicativePE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
		(operand=PLUS | operand=MINUS) { ops.add($operand.text); }
		nextExpr=multiplicativePE[context, actions, dynamic] { props.add($nextExpr.property); }
		{ if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } })*
	;
		
	
multiplicativePE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	List<LPWithParams> props = new ArrayList<>();
	List<String> ops = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedMultiplicativeProp(ops, props);
	}
}
	:	firstExpr=unaryMinusPE[context, actions, dynamic] { props.add($firstExpr.property); $ci = $firstExpr.ci; }
		( { if(inMainParseState()) { $ci = self.checkNotExprInExpr($firstExpr.property, $ci); } }
		operand=multOperand { ops.add($operand.text); }
		nextExpr=unaryMinusPE[context, actions, dynamic] { props.add($nextExpr.property); }
		{ if(inMainParseState()) { self.checkNotExprInExpr($nextExpr.property, $nextExpr.ci); } })*
	;

unaryMinusPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	boolean minusWas = false;
}
@after {
	if (inMainParseState() && minusWas) {
		$property = self.addScriptedUnaryMinusProp($expr.property);
	}
}
	:	MINUS expr=unaryMinusPE[context, actions, dynamic] { minusWas = true; } { if(inMainParseState()) { $ci = self.checkNumericLiteralInExpr($expr.property, $expr.ci); } }
	|	simpleExpr=postfixUnaryPE[context, actions, dynamic] { $property = $simpleExpr.property; $ci = $simpleExpr.ci; }
	;

		 
postfixUnaryPE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	boolean hasPostfix = false;
	Boolean type = null;
}
@after {
	if (inMainParseState()) {
	    if(hasPostfix)
    		$property = self.addScriptedDCCProp($expr.property, $index.val);
        else if(type != null)
            $property = self.addScriptedTypeProp($expr.property, $clsId.sid, type, context);
	}
}
	:	expr=simplePE[context, actions, dynamic] { $property = $expr.property; $ci = $expr.ci; }
		(
		    { if(inMainParseState()) { $ci = self.checkNotExprInExpr($expr.property, $ci); } }
		    (
			    '[' index=uintLiteral ']' { hasPostfix = true; }
                |
                ('IS' { type = true; } | 'AS' { type = false; } )
                clsId=classId
            )
		)?
	;		 

		 
simplePE[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
	:	'(' expr=propertyExpression[context, actions, dynamic] ')' { $property = $expr.property; }
	|	primitive=expressionPrimitive[context, actions, dynamic] { $property = $primitive.property; $ci = $primitive.ci; }
	;

	
expressionPrimitive[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
	:	param=singleParameter[context, dynamic] { $property = $param.property; $ci = $param.ci; }
	|	expr=expressionFriendlyPD[context, actions, dynamic] { $property = $expr.property; $ci = $expr.ci; }
	;

singleParameter[List<TypedParameter> context, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
	TypedParameter parameter = null;
}
@after {
	if (inMainParseState()) {
		Pair<LPWithParams, LPNotExpr> constantProp = self.addSingleParameter(parameter, $context, $dynamic, insideRecursion);
        $property = constantProp.first;
        $ci = constantProp.second;
	}
}
	:
	    tp = typedParameter { parameter = $tp.param; }
	    |
	    rp = RECURSIVE_PARAM { parameter = TP($rp.text); }
	;
	
expressionFriendlyPD[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@after {
	if (inMainParseState() && $ci == null) {
		self.checkPropertyValue($property.getLP());
	}
}
	:	joinDef=joinPropertyDefinition[context, actions, dynamic] { $property = $joinDef.property; $ci = $joinDef.la; }
	|	multiDef=multiPropertyDefinition[context, actions, dynamic] { $property = $multiDef.property; }
	|	overDef=overridePropertyDefinition[context, actions, dynamic] { $property = $overDef.property; }
	|	ifElseDef=ifElsePropertyDefinition[context, actions, dynamic] { $property = $ifElseDef.property; }
	|	maxDef=maxPropertyDefinition[context, actions, dynamic] { $property = $maxDef.property; }
	|	caseDef=casePropertyDefinition[context, actions, dynamic] { $property = $caseDef.property; }
	|	partDef=partitionPropertyDefinition[context, actions, dynamic] { $property = $partDef.property; }
	|	groupDef=groupCDPropertyDefinition[context, actions, dynamic] { $property = $groupDef.property; $ci = $groupDef.ci; }
	|	recDef=recursivePropertyDefinition[context, actions, dynamic] { $property = $recDef.property; }
	|	structDef=structCreationPropertyDefinition[context, actions, dynamic] { $property = $structDef.property; }
	|	concatDef=concatPropertyDefinition[context, actions, dynamic] { $property = $concatDef.property; }
    |	jsonDef=jsonPropertyDefinition[context, actions, dynamic] { $property = $jsonDef.property; }
    |	jsonFormDef=jsonFormPropertyDefinition[context, actions, dynamic] { $property = $jsonFormDef.property; }
	|	castDef=castPropertyDefinition[context, actions, dynamic] { $property = $castDef.property; }
	|	sessionDef=sessionPropertyDefinition[context, actions, dynamic] { $property = $sessionDef.property; }
	|	signDef=signaturePropertyDefinition[context, actions, dynamic] { $property = $signDef.property; }
	|	activePropDef=activePropertyDefinition[context, actions, dynamic] { $property = $activePropDef.property; }
	|	activeTabDef=activeTabDefinition[context, actions, dynamic] { $property = $activeTabDef.property; }
	|	roundProp=roundPropertyDefinition[context, actions, dynamic] { $property = $roundProp.property; }
	|	constDef=constantProperty[context, actions, dynamic] { $property = $constDef.property; $ci = $constDef.ci; }
	|	oProp=objectPropertyDefinition { $property = $oProp.property; }
	;

contextIndependentPD[List<TypedParameter> context, boolean dynamic, boolean innerPD] returns [LP property, List<ResolveClassSet> signature, List<Integer> usedContext = Collections.emptyList()]
	: 	dataDef=dataPropertyDefinition[context, innerPD] { $property = $dataDef.property; $signature = $dataDef.signature; }
	|	abstractDef=abstractPropertyDefinition[context, innerPD] { $property = $abstractDef.property; $signature = $abstractDef.signature; }
	|	formulaProp=formulaPropertyDefinition[context, innerPD] { $property = $formulaProp.property; $signature = $formulaProp.signature; }
	|	aggrDef=aggrPropertyDefinition[context, dynamic, innerPD] { $property = $aggrDef.property; $signature = $aggrDef.signature; $usedContext = $aggrDef.usedContext; }
	|	goProp=groupObjectPropertyDefinition { $property = $goProp.property; $signature = $goProp.signature; }
	|	pdProp=propertyDrawPropertyDefinition { $property = $pdProp.property; $signature = $pdProp.signature; }
	|	reflectionDef=reflectionPropertyDefinition { $property = $reflectionDef.property; $signature = $reflectionDef.signature;  }
	;

joinPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPTrivialLA la]
@init {
	boolean isInline = false;
	boolean ci = false;
	List<Integer> usedContext = null;
}
@after {
	if (inMainParseState()) {
		if (isInline) {
			$property = self.addScriptedJProp(true, $iProp.property, $exprList.props, usedContext, ci);
		} else {
		    Pair<LPWithParams, LPTrivialLA> actionOrProperty = self.addScriptedJProp(true, $uProp.propUsage, $exprList.props, context, actions);
            $property = actionOrProperty.first;
            $la = actionOrProperty.second;
		}
	}
}
	:	('JOIN')?
		(	uProp=propertyUsage
		|	iProp=inlineProperty[context] { isInline = true; usedContext = $iProp.usedContext; ci=$iProp.ci; }
		)
		'('
		exprList=propertyExpressionList[context, actions, dynamic]
		')'
	;


aggrPropertyDefinition[List<TypedParameter> context, boolean dynamic, boolean innerPD] returns [LP property, List<ResolveClassSet> signature, List<Integer> usedContext]
@init {
    DebugInfo.DebugPoint newDebugPoint = null, deleteDebugPoint = null;
    DebugInfo.DebugPoint aggrDebugPoint = getEventDebugPoint();
}
@after {
	if (inMainParseState()) {
		LPContextIndependent ci = self.addScriptedAGProp(context, $aggrClass.sid, $whereExpr.property, $et.event, aggrDebugPoint, $newEv.event, newDebugPoint, $deleteEv.event, deleteDebugPoint, innerPD);
		$property = ci.property;
		$usedContext = ci.usedContext;		
		$signature = ci.signature;
	}
}
	:	'AGGR'
	    et=baseEventPE
	    aggrClass=classId
	    'WHERE'
	    whereExpr=propertyExpression[context, null, dynamic]
	    ( { newDebugPoint = getEventDebugPoint(); } 'NEW' newEv=baseEventNotPE)?
	    ( { deleteDebugPoint = getEventDebugPoint(); } 'DELETE' deleteEv=baseEventNotPE)?
	;
	
groupCDPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPContextIndependent ci]
@init {
	List<TypedParameter> newContext = new ArrayList<>(context);
    DebugInfo.DebugPoint debugPoint = getEventDebugPoint();
}
@after {
	if (inMainParseState()) {
		Pair<LPWithParams, LPContextIndependent> peOrCI = self.addScriptedCDGProp(context.size(), $exprList.props, $gp.type,
		    $gp.mainProps, $gp.orderProps, $gp.descending, $gp.whereProp, $gp.selectTop, newContext, debugPoint);
		$property = peOrCI.first;
		$ci = peOrCI.second;
	}
}
	:	'GROUP'
	    gp=groupPropertyBodyDefinition[newContext, actions]
	    ('BY' exprList=nonEmptyPropertyExpressionList[newContext, actions, true])?
	;
	
groupPropertyBodyDefinition[List<TypedParameter> context, ActionStatementContext actions] returns [GroupingType type, List<LPWithParams> mainProps = new ArrayList<>(),
    List<LPWithParams> orderProps = new ArrayList<>(), boolean descending = false, LPWithParams whereProp = null, SelectTop<LPWithParams> selectTop = null]
	:
    	(
    	    gt=groupingType { $type = $gt.type; }
            mainList=nonEmptyPropertyExpressionList[context, actions, true] { $mainProps = $mainList.props; }
            (order = orderLiteral { $descending = $order.descending; }
            orderList=nonEmptyPropertyExpressionList[context, actions, true] { $orderProps = $orderList.props; })?
        |
            gt=groupingTypeOrder { $type = $gt.type; }
            mainList=nonEmptyPropertyExpressionList[context, actions, true] { $mainProps = $mainList.props; }
            (order = orderLiteral { $descending = $order.descending; }
            orderList=nonEmptyPropertyExpressionList[context, actions, true] { $orderProps = $orderList.props; })
        |
            { boolean setOrdered = false; }
            gct = aggrCustomType
            (
                mainList=nonEmptyPropertyExpressionList[context, actions, true] { $mainProps = $mainList.props; }
                (('WITHIN' { setOrdered = true; })? order = orderLiteral { $descending = $order.descending; }
                orderList=nonEmptyPropertyExpressionList[context, actions, true] { $orderProps = $orderList.props; })?
                |
                ('WITHIN' { setOrdered = true; })? order = orderLiteral { $descending = $order.descending; }
                orderList=nonEmptyPropertyExpressionList[context, actions, true] { $orderProps = $orderList.props; }
            )
            { $type = new CustomGroupingType($gct.func, setOrdered, $gct.cls, $gct.valueNull); }
        )
        (to = topOffset[context, actions, true] { $selectTop = $to.result; })?
        ('WHERE' whereExpr=propertyExpression[context, actions, true] { $whereProp = $whereExpr.property; } )?
    ;

aggrCustomType returns [DataClass cls = null, String func = null, boolean valueNull = false]
    :
        'CUSTOM'
        ('NULL' { $valueNull = true; } )?
        (clsName = primitiveType { if(inMainParseState()) $cls = (DataClass)self.findClass($clsName.text); })?
        t = stringLiteral { $func = $t.val; }
    ;

groupingType returns [GroupingType type]
	:	'SUM' 	{ $type = GroupingType.SUM; }
	|	'MAX' 	{ $type = GroupingType.MAX; }
	|	'MIN' 	{ $type = GroupingType.MIN; }
	|	'AGGR' { $type = GroupingType.AGGR; }
	|	'NAGGR' { $type = GroupingType.NAGGR; }
	|	'EQUAL'	{ $type = GroupingType.EQUAL; }	
	;

groupingTypeOrder returns [GroupingType type]
	:	'CONCAT' { $type = GroupingType.CONCAT; }
	|	'LAST'	{ $type = GroupingType.LAST; }
	;


partitionPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	List<LPWithParams> paramProps = new ArrayList<>();
	NamedPropertyUsage pUsage = null;
	PartitionType type = null;
	int exprCnt = 1;
	int groupExprCnt = 0;
	boolean strict = false;
	int precision = 0;
	boolean descending = false;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedPartitionProp(type, pUsage, strict, precision, descending, $to.result, exprCnt, groupExprCnt, paramProps, context);
	}
}
	:	'PARTITION' (
            (
                (	'SUM'	{ type = PartitionType.sum(); }
                |	'PREV'	{ type = PartitionType.previous(); }
                |   'LAST'  { type = PartitionType.select(); }
                )
            |	'UNGROUP'
                ungroupProp=propertyUsage { pUsage = $ungroupProp.propUsage; }
                (	'PROPORTION' { type = PartitionType.distrCumProportion(); }
                    ('STRICT' { strict = true; })?
                    'ROUND' '(' prec=intLiteral ')' { precision = $prec.val; }
                |	'LIMIT' { type = PartitionType.distrRestrict(); }
                    ('STRICT' { strict = true; })?
                )
            )
            expr=propertyExpression[context, actions, dynamic] { paramProps.add($expr.property); }
            (	order = orderLiteral { descending = $order.descending; }
                orderList=nonEmptyPropertyExpressionList[context, actions, dynamic] { paramProps.addAll($orderList.props); }
            )?
            |
            gct = aggrCustomType { type = PartitionType.CUSTOM($gct.func, $gct.cls, $gct.valueNull); }
            (
                mainList=nonEmptyPropertyExpressionList[context, actions, dynamic] { paramProps.addAll($mainList.props); exprCnt = $mainList.props.size(); }
                (order = orderLiteral { descending = $order.descending; }
                orderList=nonEmptyPropertyExpressionList[context, actions, dynamic] { paramProps.addAll($orderList.props); })?
                |
                { exprCnt = 0; }
                order = orderLiteral { descending = $order.descending; }
                orderList=nonEmptyPropertyExpressionList[context, actions, dynamic] { paramProps.addAll($orderList.props); }
            )
        )
        (to = topOffset[context, actions, dynamic])?
		(	'BY'
			exprList=nonEmptyPropertyExpressionList[context, actions, dynamic] { paramProps.addAll(0, $exprList.props); }
    		{ groupExprCnt = $exprList.props.size(); }
		)?
	;


dataPropertyDefinition[List<TypedParameter> context, boolean innerPD] returns [LP property, List<ResolveClassSet> signature]
@init {
	boolean localProp = false;
	LocalNestedType nestedType = null;

}
@after {
	if (inMainParseState()) {
	    ImList<ValueClass> paramClasses = self.findClasses($paramClassNames.ids, context);
		$property = self.addScriptedDProp($returnClass.sid, paramClasses, localProp, innerPD, false, nestedType);
		$signature = self.getParamClasses($property, paramClasses, innerPD);
	}
}
	:	'DATA'
		('LOCAL' nlm=nestedLocalModifier { localProp = true; nestedType = $nlm.nestedType; })?
		returnClass=classId
		('('
			paramClassNames=classIdList
		')')?
	;

nestedLocalModifier returns[LocalNestedType nestedType = null]
	:	('NESTED' { $nestedType = LocalNestedType.ALL; }
	        (   'MANAGESESSION' { $nestedType = LocalNestedType.MANAGESESSION; }
	        |   'NOMANAGESESSION' { $nestedType = LocalNestedType.NOMANAGESESSION; }
	        )?
        )?
	;

abstractPropertyDefinition[List<TypedParameter> context, boolean innerPD] returns [LP property, List<ResolveClassSet> signature]
@init {
	boolean isExclusive = true;
	boolean isLast = false;
	boolean isChecked = false;
	CaseUnionProperty.Type type = CaseUnionProperty.Type.MULTI;	
}
@after {
	if (inMainParseState()) {
        ImList<ValueClass> paramClasses = self.findClasses($paramClassNames.ids, context);
        $property = self.addScriptedAbstractProp(type, $returnClass.sid, paramClasses, isExclusive, isChecked, isLast, innerPD);
        $signature = self.getParamClasses($property, paramClasses, innerPD);
	}
}
	:	'ABSTRACT'
		(
			(	'CASE' { type = CaseUnionProperty.Type.CASE; isExclusive = false; }
			|	'MULTI'	{ type = CaseUnionProperty.Type.MULTI; isExclusive = true; } 
			|   'VALUE' { type = CaseUnionProperty.Type.VALUE; isExclusive = false; } 
			)
			(opt=abstractExclusiveOverrideOption { isExclusive = $opt.isExclusive; if($opt.isLast != null) isLast = $opt.isLast;})?
		)?
		('FULL' { isChecked = true; })?
		returnClass=classId
		('('
			paramClassNames=classIdList
		')')?
	;

abstractActionDefinition[List<TypedParameter> context] returns [LA action, List<ResolveClassSet> signature]
@init {
	boolean isExclusive = true;
	boolean isLast = false;
	boolean isChecked = false;
	ListCaseAction.AbstractType type = ListCaseAction.AbstractType.MULTI;
}
@after {
	if (inMainParseState()) {
        ImList<ValueClass> paramClasses = self.findClasses($paramClassNames.ids, context);
		$action = self.addScriptedAbstractAction(type, paramClasses, isExclusive, isChecked, isLast, $returnClass.sid, $returnClassNames.ids);
        $signature = self.getParamClasses($action, paramClasses, false);
	}
}
	:	'ABSTRACT'
		(
			(	
				(	'CASE' { type = ListCaseAction.AbstractType.CASE; isExclusive = false; }
			 	|	'MULTI'	{ type = ListCaseAction.AbstractType.MULTI; isExclusive = true; }
			 	) (opt=abstractExclusiveOverrideOption { isExclusive = $opt.isExclusive; if ($opt.isLast!=null) isLast = $opt.isLast;})?
			)
		|	('LIST' { type = ListCaseAction.AbstractType.LIST; isLast = true; } (acopt=abstractCaseAddOption { isLast = $acopt.isLast; } )?
		)
		)?
		('FULL' { isChecked = true; })?
		('('
			paramClassNames=classIdList
		')')?
		(returnClass=classId
            ('('
                returnClassNames=classIdList
            ')')?
		)?
	;
	
overridePropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	boolean isExclusive = false;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedOverrideProp($exprList.props, isExclusive);
	}
}
	:	(('OVERRIDE') | ('EXCLUSIVE' { isExclusive = true; }))
		exprList=nonEmptyPropertyExpressionList[context, actions, dynamic]
	;


ifElsePropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	LPWithParams elseProp = null;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedIfElseUProp($ifExpr.property, $thenExpr.property, elseProp);
	}
}
	:	'IF' ifExpr=propertyExpression[context, actions, dynamic]
		'THEN' thenExpr=propertyExpression[context, actions, dynamic]
		('ELSE' elseExpr=propertyExpression[context, actions, dynamic] { elseProp = $elseExpr.property; })?
	;


maxPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	boolean isMin = true;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedMaxProp($exprList.props, isMin);
	}
}
	:	(('MAX') { isMin = false; } | ('MIN'))
		exprList=nonEmptyPropertyExpressionList[context, actions, dynamic]
	;


casePropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	List<LPWithParams> whenProps = new ArrayList<>();
	List<LPWithParams> thenProps = new ArrayList<>();
	LPWithParams elseProp = null;
	boolean isExclusive = false;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedCaseUProp(whenProps, thenProps, elseProp, isExclusive);
	}
}
	:	'CASE' (opt=exclusiveOverrideOption { isExclusive = $opt.isExclusive; })?
			( branch=caseBranchBody[context, actions, dynamic] { whenProps.add($branch.whenProperty); thenProps.add($branch.thenProperty); } )+
			('ELSE' elseExpr=propertyExpression[context, actions, dynamic] { elseProp = $elseExpr.property; })?
	;


caseBranchBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams whenProperty, LPWithParams thenProperty]
	:	'WHEN' whenExpr=propertyExpression[context, actions, dynamic] { $whenProperty = $whenExpr.property; }
		'THEN' thenExpr=propertyExpression[context, actions, dynamic] { $thenProperty = $thenExpr.property; }
	;

multiPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	boolean isExclusive = true;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedMultiProp($exprList.props, isExclusive);
	}
}
	:	'MULTI'
		exprList=nonEmptyPropertyExpressionList[context, actions, dynamic]
		(opt=exclusiveOverrideOption { isExclusive = $opt.isExclusive; })? // нельзя наверх так как есть оператор OVERRIDE
	;

recursivePropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	Cycle cycleType = Cycle.NO;
	List<TypedParameter> recursiveContext = null;
	if (inMainParseState() && insideRecursion) {
		self.getErrLog().emitNestedRecursionError(self.getParser());
	}
    DebugInfo.DebugPoint debugPoint = getEventDebugPoint();
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedRProp(recursiveContext, $zeroStep.property, $nextStep.property, cycleType, debugPoint);
	}
	insideRecursion = false;
}
	:	'RECURSION'
		zeroStep=propertyExpression[context, actions, dynamic]
		'STEP'
		{
			insideRecursion = true;
		  	recursiveContext = new ArrayList<TypedParameter>(context);
		}
		nextStep=propertyExpression[recursiveContext, actions, dynamic]
		('CYCLES'
			(	'YES' { cycleType = Cycle.YES; }
			|	'NO' { cycleType = Cycle.NO; }
			|	'IMPOSSIBLE' { cycleType = Cycle.IMPOSSIBLE; }
			)
		)?
	;

structCreationPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@after {
	if (inMainParseState()) {
		$property = self.addScriptedCCProp($list.props);
	}
}
	:	'STRUCT'
		'('
		list=nonEmptyPropertyExpressionList[context, actions, dynamic]
		')'
	;

castPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@after {
	if (inMainParseState()) {
		$property = self.addScriptedCastProp($ptype.text, $expr.property);
	}
}
	:   ptype=primitiveType '(' expr=propertyExpression[context, actions, dynamic] ')'
	;

concatPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
    String separatorValue = null;
    LPWithParams separatorProperty = null;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedConcatProp(separatorValue, separatorProperty, $list.props);
	}
}
	:   'CONCAT' separator=propertyExpressionOrLiteral[context, actions] {
                                 if (inMainParseState()) {
                                     if($separator.literal != null && $separator.literal.value instanceof LocalizedString) {
                                         separatorValue = ((LocalizedString) $separator.literal.value).toString();
                                     } else {
                                         separatorProperty = $separator.property;
                                     }
                                 }
                             } ',' list=nonEmptyPropertyExpressionList[context, actions, dynamic]
	;

jsonFormPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, FormEntity form, MappedForm mapped]
@init {
    List<TypedParameter> objectsContext = null;
    List<LPWithParams> contextFilters = new ArrayList<>();
    boolean returnString = false;
}
@after {
	if (inMainParseState()) {
	    $property = self.addScriptedJSONFormProp($mf.mapped, $mf.props, objectsContext, contextFilters, context, $fts.result, returnString);
	}
}
	:   ('JSON' | 'JSONTEXT' { returnString = true; }) '(' mf=mappedForm[context, null, actions, dynamic] {
                if(inMainParseState())
                    objectsContext = self.getTypedObjectsNames($mf.mapped);
            }
            (cf = contextFiltersClause[context, actions, objectsContext] { contextFilters.addAll($cf.contextFilters); })?
            (fts = formTopOffset[$mf.form, context, actions, dynamic])?
        ')'
	;

jsonPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	List<TypedParameter> newContext = new ArrayList<>(context);
    List<LPWithParams> orderProperties = new ArrayList<>();
    List<Boolean> orderDescendings = new ArrayList<>();
    boolean returnString = false;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedJSONProperty(context, $plist.aliases, $plist.literals, $plist.properties, $plist.propUsages,
		 $whereExpr.property, orderProperties, orderDescendings, $to.result, returnString, newContext);
	}
}
	:	('JSON' | 'JSONTEXT' { returnString = true; })
		'FROM' plist=nonEmptyAliasedPropertyExpressionList[newContext, actions, true]
		('WHERE' whereExpr=propertyExpression[newContext, actions, true])?
		(order=columnsOrder[newContext, actions, $plist.aliases, $plist.properties] { orderProperties = $order.properties; orderDescendings = $order.descendings; })?
        (to = topOffset[newContext, actions, true])?
	;

sessionPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@init {
	IncrementType type = null;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedSessionProp(type, $expr.property);
	}
}
	:	(	'PREV' { type = null; }
		| 	'CHANGED' { type = IncrementType.CHANGED; }
		| 	'SET' { type = IncrementType.SET; }
		| 	'DROPPED' { type = IncrementType.DROP; }
		| 	'SETCHANGED' { type = IncrementType.SETCHANGED; }
		|	'DROPCHANGED' { type = IncrementType.DROPCHANGED; }
		| 	'SETDROPPED' { type = IncrementType.DROPSET; }
		)
		'('
		expr=propertyExpression[context, actions, dynamic]
		')'
	;

signaturePropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@after {
	if (inMainParseState()) {
		$property = self.addScriptedSignatureProp($expr.property);
	}
}
	: 	'ISCLASS' '(' expr=propertyExpression[context, actions, dynamic] ')'
	;

activeTabDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@after {
	if (inMainParseState()) {
		$property = self.addScriptedActiveTabProp($fc.component);
	}
}
	: 	'ACTIVE' 'TAB' fc = formComponentID
	;

activePropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@after {
	if (inMainParseState()) {
		$property = self.addScriptedActivePropertyProp($fp.propertyDraw);
	}
}
	: 	'ACTIVE' 'PROPERTY' fp = formPropertyID
	;

roundPropertyDefinition[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property]
@after {
	if (inMainParseState()) {
		property = self.addScriptedRoundProp($expr.property, $scaleExpr.property);
	}
}
	:	'ROUND' '(' expr=propertyExpression[context, actions, dynamic] (',' scaleExpr = propertyExpression[context, actions, dynamic] )? ')'
	;

formulaPropertyDefinition[List<TypedParameter> context, boolean innerPD] returns [LP property, List<ResolveClassSet> signature]
@init {
	String className = null;
	boolean valueNull = false;
	boolean paramsNull = false;
}
@after {
	if (inMainParseState()) {
        ImList<ValueClass> paramClasses = self.findClasses($params.classNames, context);
        List<String> paramNames = self.getParamNamesFromTypedParams($params.ids, context, innerPD);
		$property = self.addScriptedSFProp($value.className, $value.id, paramClasses, paramNames, $synt.types, $synt.strings, valueNull, paramsNull);
        $signature = self.getParamClasses($property, paramClasses, innerPD);
	}
}
	:	'FORMULA'
		('NULL' { valueNull = true; })?
	    (value = typedIdOrStringLiteral)?
		synt=formulaPropertySyntaxList
        ('('
            params=typedIdOrStringLiteralList
        ')')?
		('NULL' { paramsNull = true; })?
	;

idOrStringLiteral returns [String id, boolean literal]
    :
        pid=ID { $id = $pid.text; $literal = false; }
    |	sLiteral=stringLiteral { $id = $sLiteral.val; $literal = true; }
;

typedIdOrStringLiteral returns [String className, String id]
    :
    clsName=classId { $className = $clsName.sid; }
    (exid = idOrStringLiteral { $id = $exid.id; } )?
;

typedIdOrStringLiteralList returns [List<String> classNames, List<String> ids]
@init {
	$classNames = new ArrayList<>();
	$ids = new ArrayList<>();
}
	:	(neList=nonEmptyTypedIdOrStringLiteralList { $classNames = $neList.classNames; $ids = $neList.ids; })?
	;

nonEmptyTypedIdOrStringLiteralList returns [List<String> classNames, List<String> ids]
@init {
	$classNames = new ArrayList<>();
	$ids = new ArrayList<>();
}
	:	firstIsl=typedIdOrStringLiteral { $classNames.add($firstIsl.className); $ids.add($firstIsl.id); }
		(',' isl=typedIdOrStringLiteral { $classNames.add($isl.className); $ids.add($isl.id); })*
	;

formulaPropertySyntaxList returns [List<SQLSyntaxType> types = new ArrayList<>(), List<String> strings = new ArrayList<>()]
	:	firstType=formulaPropertySyntaxType firstText=stringLiteral { $types.add($firstType.type); $strings.add($firstText.val); }
		(',' nextType=formulaPropertySyntaxType nextText=stringLiteral { $types.add($nextType.type); $strings.add($nextText.val); })*
	;

formulaPropertySyntaxType returns [SQLSyntaxType type = null]
	:	('PG' { $type = SQLSyntaxType.POSTGRES; } | 'MS' { $type = SQLSyntaxType.MSSQL; })? 
	;

groupObjectPropertyDefinition returns [LP property, List<ResolveClassSet> signature]
@init {
	GroupObjectProp prop = null;
}
@after {
	if (inMainParseState()) {
		$signature = new ArrayList<>();
		$property = self.addScriptedGroupObjectProp($gobj.sid, prop, $signature);
	}
}
	:	('FILTER' { prop = GroupObjectRowProp.FILTER; }
	    | 'ORDER' { prop = GroupObjectRowProp.ORDER; }
	    | 'SELECT' { prop = GroupObjectRowProp.SELECT; }
	    | 'VIEW' { prop = GroupObjectRowProp.VIEW; }
	    | 'SELECT' 'ACTIVE' { prop = GroupObjectStateProp.ISSELECT; }
	    | 'VIEWTYPE' { prop = GroupObjectStateProp.VIEWTYPE; } )
		gobj=formGroupObjectID
	;

propertyDrawPropertyDefinition returns [LP property, List<ResolveClassSet> signature]
@init {
	ColumnProp prop = null;
}
@after {
	if (inMainParseState()) {
		$signature = new ArrayList<>();
		$property = self.addScriptedPropertyDrawProp($fp.propertyDraw, prop, $signature);
	}
}
	:	('SELECT' { prop = ColumnProp.SELECT; })
	    'PROPERTY'
	    fp = formPropertyID
	;

objectPropertyDefinition returns [LPWithParams property]
@init {
	GroupObjectProp prop = null;
}
@after {
	if (inMainParseState()) {
		$property = self.addScriptedValueObjectProp($gobj.sid);
	}
}
	:	('VALUE' | 'ACTIVE')
		gobj=formObjectID
	;

reflectionPropertyDefinition returns [LP property, List<ResolveClassSet> signature]
@init {
	ReflectionPropertyType type = null;
	ActionOrPropertyUsage propertyUsage = null;
}
@after{
	if (inMainParseState()) {
		$signature = new ArrayList<>();	
		$property = self.addScriptedReflectionProperty(type, propertyUsage, $signature);
	}
}
	:	'REFLECTION' t=reflectionPropertyType { type = $t.type; } pu=actionOrPropertyUsage { propertyUsage = $pu.propUsage; }
	;
	
reflectionPropertyType returns [ReflectionPropertyType type]
	:	'CANONICALNAME' { $type = ReflectionPropertyType.CANONICAL_NAME; }
	;

readActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    boolean clientAction = false;
    boolean dialog = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedReadAction($expr.property, $pUsage.propUsage, context, clientAction, dialog);
	}
}
	:	'READ' ('CLIENT' { clientAction = true; } ('DIALOG' { dialog = true; })? )? expr=propertyExpression[context, actions, dynamic] ('TO' pUsage=propertyUsage)?
	;

writeActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    boolean clientAction = false;
	boolean dialog = false;
	boolean append = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedWriteAction($fromExpr.property, $expr.property, context, clientAction, dialog, append);
	}
}
	:	'WRITE' ('CLIENT' { clientAction = true; } ('DIALOG' { dialog = true; })? )? fromExpr=propertyExpression[context, actions, dynamic]
	    'TO' expr=propertyExpression[context, actions, dynamic] ('APPEND' { append = true; })?

	;

importActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);

	FormIntegrationType format = null;
	LPWithParams sheet = null;
	boolean sheetAll = false;
	LPWithParams memo = null;
	LPWithParams where = null;
	LPWithParams separator = null;
	boolean hasHeader = false;
	boolean noEscape = false;
	boolean strict = false;
	LPWithParams charset = null;
	LPWithParams root = null;
	boolean attr = false;
    List<TypedParameter> fieldParams = null;
    List<String> toParams = null;

	List<String> ids = null;
	List<Boolean> literals = null;
}
@after {
	if (inMainParseState()) {
        $action = self.addScriptedImportAction(format, $expr.property, ids, literals, $plist.propUsages, $pflist.nulls, $dDB.action, $dDB.elseAction, context, newContext, $wherePropertyUsage.propUsage, sheet, sheetAll, separator, !hasHeader, noEscape, strict, charset, root, fieldParams, toParams, attr, where, memo);
	}
} 
	:	'IMPORT'
		(type = importSourceFormat [context, actions, dynamic] { format = $type.format; sheet = $type.sheet; sheetAll = $type.sheetAll; memo = $type.memo; where = $type.where; separator = $type.separator;
		        hasHeader = $type.hasHeader; noEscape = $type.noEscape; strict = $type.strict; root = $type.root; attr = $type.attr; charset = $type.charset; })?
		'FROM' expr=propertyExpression[context, actions, dynamic] { if (inMainParseState()) self.getChecks().checkImportFromFileExpression($expr.property); }
		(
            'FIELDS' ('(' list=typedParameterList { if(inMainParseState()) { fieldParams = list; } } ')')?
            {
                if(inMainParseState()) {
                    if(fieldParams == null)
                        fieldParams = Arrays.asList(TP("INTEGER", getRowParamName(newContext)));
                    self.getParamIndices(fieldParams, newContext, true, insideRecursion);
                }
            }
            pflist = nonEmptyImportFieldDefinitions[newContext] { ids = $pflist.ids; literals = $pflist.literals; }
            dDB=doInputBody[context, newContext]
            |
		    'TO' ('(' paramClassNames=classIdList { if(inMainParseState()) { toParams = $paramClassNames.ids; } } ')')?
             {
                 if(inMainParseState() && toParams == null) {
                     toParams = Collections.singletonList("INTEGER");
                 }
             }
		    plist = nonEmptyPropertyUsageListWithIds { ids = $plist.ids; literals = $plist.literals; }
		    ('WHERE' wherePropertyUsage=propertyUsage)?
		)
	;

nonEmptyImportFieldDefinitions[List<TypedParameter> newContext] returns [List<String> ids, List<Boolean> literals, List<Boolean> nulls]
@init {
	$ids = new ArrayList<String>();
	$literals = new ArrayList<Boolean>();
	$nulls = new ArrayList<Boolean>();
}
	:	field = importFieldDefinition[newContext] { $ids.add($field.id); $literals.add($field.literal); $nulls.add($field.nulls); }
		(',' field = importFieldDefinition[newContext] { $ids.add($field.id); $literals.add($field.literal); $nulls.add($field.nulls); })*
	;

importFieldDefinition[List<TypedParameter> newContext] returns [String id, Boolean literal, boolean nulls = false]
@init {
    DataClass dataClass = null;
}
    :
        ptype=primitiveType { if(inMainParseState()) dataClass = (DataClass)self.findClass($ptype.text); }
        (varID=ID EQ)?
        exid = idOrStringLiteral { $id = $exid.id; $literal = $exid.literal; }
        ('NULL' { $nulls = true; } )?
        {
        	if(inMainParseState())
                self.getParamIndex(self.new TypedParameter(dataClass, $varID.text != null ? $varID.text : $id), newContext, true, insideRecursion);
        }
    ;

exportActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<>(context);

    FormIntegrationType format = null;
    List<LPWithParams> orderProperties = new ArrayList<>();
    List<Boolean> orderDescendings = new ArrayList<>();
	LPWithParams separator = null;
	Boolean hasHeader = null;
	boolean noEscape = false;
	LPWithParams charset = null;
	LPWithParams sheetName = null;
	boolean attr = false;
	LPWithParams root = null;
	LPWithParams tag = null;

}
@after {
	if (inMainParseState()) {
			$action = self.addScriptedExportAction(context, format, $plist.aliases, $plist.literals, $plist.properties, $plist.propUsages, $whereExpr.property, $pUsage.propUsage,
			                                                 sheetName, root, tag, separator, hasHeader, noEscape, $to.result, charset, attr, orderProperties, orderDescendings, newContext);
	}
}
	:	'EXPORT'
	    (type = exportSourceFormat [context, actions, dynamic] { format = $type.format; separator = $type.separator; hasHeader = $type.hasHeader; noEscape = $type.noEscape;
	                                                    sheetName = $type.sheetName; charset = $type.charset; root = $type.root; tag = $type.tag; attr = $type.attr; })?
		'FROM' plist=nonEmptyAliasedPropertyExpressionList[newContext, actions, true]
		('WHERE' whereExpr=propertyExpression[newContext, actions, true])?
		(order=columnsOrder[newContext, actions, $plist.aliases, $plist.properties] { orderProperties = $order.properties; orderDescendings = $order.descendings; })?
		(to = topOffset[context, actions, dynamic])?
		('TO' pUsage=propertyUsage)?
	;

// ORDER of EXPORT and JSON : an item can be the ID of a column. What the other operators with ORDER take has no IDs
columnsOrder[List<TypedParameter> context, ActionStatementContext actions, List<String> columnIds, List<LPWithParams> columns] returns [List<LPWithParams> properties = new ArrayList<>(), List<Boolean> descendings = new ArrayList<>()]
@init {
	int contextSize = context.size();
}
@after {
	if (inMainParseState()) {
		self.getChecks().checkColumnsOrder($properties, contextSize, context);
	}
}
	:	'ORDER' orderedProp=propertyExpressionWithOrder[context, actions, columnIds, columns] { $properties.add($orderedProp.property); $descendings.add($orderedProp.descending); }
		(',' orderedProp=propertyExpressionWithOrder[context, actions, columnIds, columns] { $properties.add($orderedProp.property); $descendings.add($orderedProp.descending); } )*
	;

propertyExpressionWithOrder[List<TypedParameter> context, ActionStatementContext actions, List<String> columnIds, List<LPWithParams> columns] returns [LPWithParams property, boolean descending = false]
@init {
	int contextSize = context.size();
}
	:	exprOrNotExpr=propertyExpressionOrNot[context, actions, true]
		{ if(inMainParseState()) { $property = self.checkColumnInExpr($exprOrNotExpr.property, $exprOrNotExpr.ci, context, contextSize, columnIds, columns); } }
		('DESC' { $descending = true; })?
	;

nonEmptyAliasedPropertyExpressionList[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [List<String> aliases = new ArrayList<>(), List<Boolean> literals = new ArrayList<>(), List<LPWithParams> properties = new ArrayList<>(), List<LPTrivialLA> propUsages = new ArrayList<>()]
@init {
    String alias;
}
    :
        expr=exportAliasedPropertyExpression[context, actions, dynamic] { $aliases.add($expr.alias); $literals.add($expr.literal); $properties.add($expr.property); $propUsages.add($expr.propUsage); }
		(',' expr=exportAliasedPropertyExpression[context, actions, dynamic] { $aliases.add($expr.alias); $literals.add($expr.literal); $properties.add($expr.property); $propUsages.add($expr.propUsage); } )*
	;

exportAliasedPropertyExpression[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [String alias = null, Boolean literal = null, LPWithParams property, LPTrivialLA propUsage]
    :
        ( { (input.LA(1)==ID || input.LA(1)==STRING_LITERAL) && input.LA(2)==EQ }?
          exid = idOrStringLiteral { $alias = $exid.id; $literal = $exid.literal; }
          EQ
        )?
        expr=propertyExpressionOrTrivialLA[context, actions, dynamic] { $property = $expr.property; $propUsage = $expr.la; }
    ;

importFormActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    FormIntegrationType format = null;
	LPWithParams sheet = null;
	boolean sheetAll = false;
	LPWithParams memo = null;
	LPWithParams where = null;
	LPWithParams separator = null;
	boolean hasHeader = false;
	boolean noEscape = false;
	boolean strict = false;
	LPWithParams charset = null;
	LPWithParams root = null;
	boolean attr = false;
    FormEntity form = null;
}
@after {
	if (inMainParseState()) {
	    $action = self.addScriptedImportFormAction(format, context, $fileExprs.property, $fileExprs.properties, form, sheet, sheetAll, !hasHeader, noEscape, strict, attr, charset, separator, root, where, memo);
	}
}
	:	'IMPORT'
	    (namespace=ID '.')? formSName=ID { if (inMainParseState()) { form = self.findForm(($namespace == null ? "" : $namespace.text + ".") + $formSName.text); }}
	    (type = importSourceFormat [context, actions, dynamic] { format = $type.format; sheet = $type.sheet; sheetAll = $type.sheetAll; where = $type.where; memo = $type.memo; separator = $type.separator;
               hasHeader = $type.hasHeader; noEscape = $type.noEscape; strict = $type.strict; root = $type.root; attr = $type.attr; charset = $type.charset;   })?
	    ('FROM' fileExprs=importFormPropertyExpressions[context, actions, dynamic, form])?
	;

importFormPropertyExpressions[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic, FormEntity formEntity] returns [LPWithParams property, OrderedMap<GroupObjectEntity, LPWithParams> properties]
@init {
	$properties = new OrderedMap<>();
}
	:	{ input.LA(2)==EQ }?
		firstGroupObject=fileGroupObject[formEntity] EQ firstExpr=propertyExpression[context, actions, dynamic] { if(inMainParseState()) { $properties.put($firstGroupObject.groupObject, $firstExpr.property); } }
		(',' nextGroupObject=fileGroupObject[formEntity] EQ nextExpr=propertyExpression[context, actions, dynamic] { if(inMainParseState()) { $properties.put($nextGroupObject.groupObject, $nextExpr.property); } } )*
	|	expr=propertyExpression[context, actions, dynamic] { $property = $expr.property; }
	;

newThreadActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	List<LPWithParams> props = new ArrayList<>();
	List<LP> localProps = new ArrayList<LP>();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedNewThreadAction($aDB.action, $connExpr.property, $periodExpr.property, $delayExpr.property, $pUsage.propUsage, $toUsage.propUsage);
	}
}
	:	'NEWTHREAD' aDB=keepContextFlowActionDefinitionBody[context, dynamic]
	    (
	    	(   'CONNECTION' connExpr=propertyExpression[context, actions, dynamic]
		    |   'SCHEDULE' ('PERIOD' periodExpr=propertyExpression[context, actions, dynamic])? ('DELAY' delayExpr=propertyExpression[context, actions, dynamic])? ('TO' toUsage=propertyUsage)?
		    |   'CLIENT' pUsage=propertyUsage ('TO' toUsage=propertyUsage)?
		    |   'TO' toUsage=propertyUsage
    	    )
    	    ';'
        )?
	;

newExecutorActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	List<LPWithParams> props = new ArrayList<>();
	List<LP> localProps = new ArrayList<LP>();
	Boolean syncType = null;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedNewExecutorAction($aDB.action, $threadsExpr.property, $connExpr.property, $timeoutExpr.property, syncType);
	}
}
	:	'NEWEXECUTOR' aDB=keepContextFlowActionDefinitionBody[context, dynamic]
	        ( 'THREADS' threadsExpr=propertyExpression[context, actions, dynamic]
	        | 'CLIENT' connExpr=propertyExpression[context, actions, dynamic]
	        )
	         (   'WAIT' (timeoutExpr=propertyExpression[context, actions, dynamic])? { syncType = true; }
	         |   'NOWAIT' { syncType = false; }
	         )? ';'
	;

newConnectionActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedNewConnectionAction($aDB.action);
	}
}
	:	'NEWCONNECTION' aDB=keepContextFlowActionDefinitionBody[context, dynamic]
	;

newSessionActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	List<NamedPropertyUsage> migrateSessionProps = Collections.emptyList();
	boolean migrateClasses = false;
	boolean migrateAllSessionProps = false;
	boolean isNested = false;
	boolean singleApply = false;
	boolean newSQL = false;
	List<String> ids = null;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedNewSessionAProp($aDB.action, migrateSessionProps, migrateAllSessionProps, migrateClasses, isNested, singleApply, newSQL, ids);
	}
}
	:	(	'NEWSESSION' ('NEWSQL' { newSQL = true; })?
	        ('FORMS' (neIdList=nonEmptyCompoundIdList { ids = $neIdList.ids; }) )?
	        (mps=nestedPropertiesSelector { migrateAllSessionProps = $mps.all; migrateSessionProps = $mps.props;
	            migrateClasses = $mps.classes; })?

		|	'NESTEDSESSION' { isNested = true; }
		)
		('SINGLE' { singleApply = true; })?
		aDB=keepContextFlowActionDefinitionBody[context, dynamic]
	;

nonEmptyPropertyUsageListWithIds returns [List<String> ids, List<Boolean> literals, List<NamedPropertyUsage> propUsages]
@init {
	$ids = new ArrayList<String>();
	$literals = new ArrayList<Boolean>();
	$propUsages = new ArrayList<NamedPropertyUsage>();
}
	:	usage = propertyUsageWithId { $ids.add($usage.id); $literals.add($usage.literal); $propUsages.add($usage.propUsage); }
		(',' usage = propertyUsageWithId { $ids.add($usage.id); $literals.add($usage.literal); $propUsages.add($usage.propUsage); })*
	;

propertyUsageWithId returns [String id = null, Boolean literal = null, NamedPropertyUsage propUsage]
	:	pu=propertyUsage { $propUsage = $pu.propUsage; }
		(	EQ
            exid = idOrStringLiteral { $id = $exid.id; $literal = $exid.literal; }
		)?
	;

importSourceFormat [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [FormIntegrationType format, LPWithParams sheet, boolean sheetAll, LPWithParams memo, LPWithParams where, LPWithParams separator, boolean hasHeader, boolean noEscape, boolean strict, LPWithParams charset, LPWithParams root, boolean attr]
	:	'CSV'	{ $format = FormIntegrationType.CSV; } (
	            (separatorProperty = propertyExpression[context, actions, dynamic] { $separator = $separatorProperty.property; })?
	            (hasHeaderVal = hasHeaderOption { $hasHeader = $hasHeaderVal.hasHeader; })?
	            (noEscapeVal = noEscapeOption { $noEscape = $noEscapeVal.noEscape; })?
	            ('STRICT' { $strict = true; })?
	            ('WHERE' whereProperty = propertyExpression[context, actions, dynamic] {$where = $whereProperty.property; })?
	            ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
	            )
    |	'DBF'	{ $format = FormIntegrationType.DBF; } (
                ('STRICT' { $strict = true; })?
                ('MEMO' memoProperty = propertyExpression[context, actions, dynamic] {$memo = $memoProperty.property; })?
                ('WHERE' whereProperty = propertyExpression[context, actions, dynamic] {$where = $whereProperty.property; })?
                ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
                )
    |   'XLS' 	{ $format = FormIntegrationType.XLS; } (
                (hasHeaderVal = hasHeaderOption { $hasHeader = $hasHeaderVal.hasHeader; })?
                ('STRICT' { $strict = true; })?
                ('SHEET' ((sheetProperty = propertyExpression[context, actions, dynamic] { $sheet = $sheetProperty.property; }) | ('ALL' {$sheetAll = true; })) )?
                ('WHERE' whereProperty = propertyExpression[context, actions, dynamic] {$where = $whereProperty.property; })?
                )
	|	'JSON'	{ $format = FormIntegrationType.JSON; } (
	            ('ROOT' rootProperty = propertyExpression[context, actions, dynamic] {$root = $rootProperty.property; })?
	            ('WHERE' whereProperty = propertyExpression[context, actions, dynamic] {$where = $whereProperty.property; })?
	            ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
	            )
	|	'XML'	{ $format = FormIntegrationType.XML; } (
	            ('ROOT' rootProperty = propertyExpression[context, actions, dynamic] {$root = $rootProperty.property; })?
	            ('ATTR' { $attr = true; })?
	            ('WHERE' whereProperty = propertyExpression[context, actions, dynamic] {$where = $whereProperty.property; })?
	            ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
	            )
	|	'TABLE'	{ $format = FormIntegrationType.TABLE; } (
	            ('STRICT' { $strict = true; })?
	            ('WHERE' whereProperty = propertyExpression[context, actions, dynamic] {$where = $whereProperty.property; })?
	            )
	;

propertyUsage returns [String name, NamedPropertyUsage propUsage]
@init {
	List<String> classList = null;
}
@after {
	$propUsage = new NamedPropertyUsage($pname.name, classList);
}
	:	pname=propertyName { $name = $pname.name; } ('[' cidList=signatureClassList ']' { classList = $cidList.ids; })?
	;

inlineProperty[List<TypedParameter> context] returns [LP property, List<Integer> usedContext, boolean ci]
@init {
	List<TypedParameter> newContext = new ArrayList<>(context);
}
	:	'['
	            pd = propertyDefinition[newContext, true, true, context] {$property = $pd.property; $usedContext = $pd.usedContext; $ci = $pd.ci;}
		']'
	;

propertyName returns [String name]
	:	id=compoundID { $name = $id.sid; }
	;

propertyOptions[String propertyName, LocalizedString caption, List<TypedParameter> context, List<ResolveClassSet> signature] returns [PropertySettings ps = new PropertySettings()]
	:	recursivePropertyOptions[propertyName, caption, $ps, context]
	;

recursivePropertyOptions[String propertyName, LocalizedString caption, PropertySettings ps, List<TypedParameter> context]
	:	semiPropertyOption[ps] (';' | recursivePropertyOptions[propertyName, caption, ps, context])
	|	nonSemiPropertyOption[ps, context] recursivePropertyOptions[propertyName, caption, ps, context]?
	;

actionOptions[String actionName, LocalizedString caption, List<TypedParameter> context, List<ResolveClassSet> signature] returns [ActionSettings as = new ActionSettings()]
	:	recursiveActionOptions[actionName, caption, $as, context]
	;

recursiveActionOptions[String actionName, LocalizedString caption, ActionSettings as, List<TypedParameter> context]
	:	semiActionOption[actionName, caption, as] (';' | recursiveActionOptions[actionName, caption, as, context])
	|	nonSemiActionOption[as, context] recursiveActionOptions[actionName, caption, as, context]?
	;

semiActionOrPropertyOption[ActionOrPropertySettings ps]
    :	inSetting [ps]
	|	viewTypeSetting [ps]
	|	customViewSetting [ps]
	|	flexCharWidthSetting [ps]
	|	charWidthSetting [ps]
	|	changeKeySetting [ps]
	|	changeMouseSetting [ps]
	|	stickySetting [ps]
	|	syncSetting [ps]
	|   imageSetting [ps]
	|   extIdSetting[ps]
	|   annotationSetting[ps]
    ;

semiPropertyOption[PropertySettings ps]
    :	semiActionOrPropertyOption[ps]
    |   materializedSetting [ps]
    |	indexedSetting [ps]
	|	complexSetting [ps]
	|	prereadSetting [ps]
	|	hintSettings [ps]
	|	tableSetting [ps]
	|   defaultCompareSetting [ps]
	|	autosetSetting [ps]
	|	patternSetting [ps]
	|	regexpSetting [ps]
	|	echoSymbolsSetting [ps]
	|	setNotNullSetting [ps]
	|	aggrSetting [ps]
	|	eventIdSetting [ps]
	|   lazySetting [ps]
    ;

semiActionOption[String actionName, LocalizedString caption, ActionSettings as]
    :	semiActionOrPropertyOption[as]
	|	asonEventActionSetting [as]
	|	confirmSetting [as]
    ;

nonSemiActionOrPropertyOption[ActionOrPropertySettings ps, List<TypedParameter> context]
    :	onEditEventSetting [ps, context]
    ;

nonSemiPropertyOption[PropertySettings ps, List<TypedParameter> context]
    :   nonSemiActionOrPropertyOption[ps, context]
    ;

nonSemiActionOption[ActionSettings as, List<TypedParameter> context]
    :   nonSemiActionOrPropertyOption[as, context]
    ;

inSetting [ActionOrPropertySettings ps]
	:	'IN' name=compoundID { ps.groupName = $name.sid; }
	;

viewTypeSetting [ActionOrPropertySettings ps]
	:	viewType=propertyClassViewType { ps.viewType = $viewType.type; }
	;

customViewSetting [ActionOrPropertySettings ps]
	:	customView=propertyCustomView { ps.customRenderFunction = $customView.customRenderFunction; ps.customEditorFunction = $customView.customEditorFunction; }
	|	selectView=propertySelectView { ps.customRenderFunction = $selectView.select; ps.customEditorFunction = null; } // a property declares one of the two
	;

flexCharWidthSetting [ActionOrPropertySettings ps]
@init {
	Boolean flex = null;
}
@after {
	if (inMainParseState()) {
		self.setFlexCharWidth(ps, $width.val, flex);
	}
}
	:	'CHARWIDTH' width = intLiteral
	    (	('FLEX' { flex = true; })
        |	('NOFLEX' { flex = false; })
        )
	;

charWidthSetting [ActionOrPropertySettings ps]
	:	'CHARWIDTH' width = intLiteral {ps.charWidth = $width.val;}
	;

changeKeySetting [ActionOrPropertySettings ps]
@init {
	Boolean show = null;
}
@after {
	if (inMainParseState()) {
		self.setChangeKey(ps, $key.val, show);
	}
}
	:	'CHANGEKEY' key = stringLiteral
		(	('SHOW' { show = true; })
		|	('HIDE' { show = false; })
		)?
	;

changeMouseSetting [ActionOrPropertySettings ps]
@init {
	Boolean show = null;
}
@after {
	if (inMainParseState()) {
		self.setChangeMouse(ps, $key.val, show);
	}
}
	:	'CHANGEMOUSE' key = stringLiteral
		(	('SHOW' { show = true; })
		|	('HIDE' { show = false; })
		)?
	;

stickySetting [ActionOrPropertySettings ps]
    :   st = stickyOption { ps.sticky = $st.sticky;}
    ;

stickyOption returns[boolean sticky = false]
	:	'STICKY' { sticky = true; } | 'NOSTICKY' { sticky = false; }
	;

syncSetting [ActionOrPropertySettings ps]
    :
        s = syncTypeLiteral { ps.sync = $s.val; }
    ;

imageSetting [ActionOrPropertySettings ps]
	:   img=imageOption { ps.image = $img.image; }
	;

extIdSetting [ActionOrPropertySettings ps]
    :	'EXTID' id = stringLiteral { ps.extId = $id.val; }
    ;

annotationSetting [ActionOrPropertySettings ps]
    :   '@@' ann = ID { ps.addAnnotation($ann.text); } ('(' stringLiteral (',' stringLiteral)?  ')')?
    ;

materializedSetting [PropertySettings ps]
	:	'MATERIALIZED' (name=stringLiteral)? { ps.isMaterialized = true; ps.field = $name.val; }
	;

indexedSetting [PropertySettings ps]
	:	'INDEXED' { ps.indexType = IndexType.DEFAULT; } (dbName=stringLiteral { ps.indexName = $dbName.val; })?
	        (('LIKE' { ps.indexType = IndexType.LIKE; }) | ('MATCH' { ps.indexType = IndexType.MATCH; }))?
	;

complexSetting [PropertySettings ps]
	:	('COMPLEX' { ps.isComplex = true; } | 'NOCOMPLEX' { ps.isComplex = false; } )
	;

prereadSetting [PropertySettings ps]
	:	'PREREAD' { ps.isPreread = true; }
	;

hintSettings [PropertySettings ps]
	:	('HINT' { ps.isHint = true; } | 'NOHINT' { ps.isHint = false; } )
	;

tableSetting [PropertySettings ps]
	:	'TABLE' tbl = compoundID { ps.table = $tbl.sid; }
	;

defaultCompareSetting [PropertySettings ps]
	:	'DEFAULTCOMPARE' defaultCompare = stringLiteral { ps.defaultCompare = $defaultCompare.val; }
	;

autosetSetting [PropertySettings ps]
	:	'AUTOSET' { ps.autoset = true; }
	;

patternSetting [PropertySettings ps]
	:	'PATTERN' exp = localizedStringLiteral { ps.pattern = $exp.val; }
	;

regexpSetting [PropertySettings ps]
	:	'REGEXP' exp = localizedStringLiteral { ps.regexp = $exp.val; }
		(mess = localizedStringLiteral { ps.regexpMessage = $mess.val; } )?
	;

echoSymbolsSetting [PropertySettings ps]
	:	'ECHO' { ps.echoSymbols = true; }
	;

setNotNullSetting [PropertySettings ps]
    :   s=notNullSetting {
							ps.notNull = new BooleanDebug($s.debugPoint);
							ps.notNullResolve = $s.toResolve;
							ps.notNullEvent = $s.event;
							ps.notNullResolveEvent = $s.resolveEvent;
						 }
    ;

notNullSetting returns [DebugInfo.DebugPoint debugPoint, BooleanDebug toResolve = null, Event event, Event resolveEvent]
@init {
    $debugPoint = getEventDebugPoint();
}
	:	'NONULL'
	    et=baseEventNotPE { $event = $et.event; }
	    (dt = notNullDeleteSetting { $toResolve = new BooleanDebug($dt.debugPoint); $resolveEvent = $dt.event; })?
	;

aggrSetting [PropertySettings ps]
    :   'AGGR' { ps.aggr = true; }
    ;

eventIdSetting [PropertySettings ps]
	:	'EVENTID' id=stringLiteral { ps.eventId = $id.val; }
	;

lazySetting [PropertySettings ps]
@init {
	Lazy lazy = Lazy.WEAK;
	Boolean wait = null;
	DebugInfo.DebugPoint debugPoint = getEventDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.setLazy(ps, lazy, wait, debugPoint);
	}
}
	:   'LAZY' ('WEAK' {lazy = Lazy.WEAK; } | 'STRONG' { lazy = Lazy.STRONG; })? (w = syncTypeLiteral { wait = $w.val; })?
	;

asonEventActionSetting [ActionSettings as]
	:	'ASON' et=formEventType usage=actionOrPropertyUsage { as.addActionEditEvent($usage.propUsage, $et.type, $et.before, $et.contextMenuCaption, $et.keyPress); }
	;

confirmSetting [ActionSettings as]
	:	'CONFIRM' { as.askConfirm = true; }
	;

notNullDeleteSetting returns [DebugInfo.DebugPoint debugPoint, Event event]
@init {
    $debugPoint = getEventDebugPoint();
}
    :   'DELETE'
        et=baseEventNotPE { $event = $et.event; }
	;

onEditEventSetting [ActionOrPropertySettings ps, List<TypedParameter> context]
	:	'ON' et=formEventType aDB=listTopContextDependentActionDefinitionBody[context, false, false]  {
		    ps.addEditEvent($aDB.action, $et.type, $et.before, $et.contextMenuCaption, $et.keyPress); }
	;

formEventType returns [String type, Boolean before, LocalizedString contextMenuCaption, String keyPress]
	:	'CHANGE' { $type = ServerResponse.CHANGE; } ('BEFORE' { $before = true; } | 'AFTER' { $before = false; })?
	|	'CHANGEWYS' { $type = ServerResponse.CHANGE_WYS; }
	|	'EDIT' { $type = ServerResponse.EDIT_OBJECT; }
	|	'GROUPCHANGE' { $type = ServerResponse.GROUP_CHANGE; }
	|   'CONTEXTMENU' { $type = ServerResponse.CONTEXTMENU; } (c=localizedStringLiteralNoID { $contextMenuCaption = $c.val; })?
	|   'KEYPRESS' { $type = ServerResponse.KEYPRESS; } key=stringLiteral { $keyPress = $key.val; }
	;

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// ACTION PROPERTIES ///////////////////////////
////////////////////////////////////////////////////////////////////////////////

// "multiple inheritance" of topContextDependentActionDefinitionBody
listTopContextDependentActionDefinitionBody[List<TypedParameter> context, boolean dynamic, boolean needFullContext] returns [LAWithParams action, List<ResolveClassSet> signature]
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
    if (inMainParseState()) {
        Result<List<ResolveClassSet>> rSignature = new Result<>();
        $action = self.modifyContextFlowActionDefinitionBodyCreated($action, context, new ArrayList<TypedParameter>(), needFullContext, rSignature);
        $signature = rSignature.result;

		DebugInfo.DebugPoint endPoint = getCurrentDebugPoint(true);
		self.actionDefinitionBodyCreated($action, $signature, point, endPoint, true, null);

        self.topContextActionDefinitionBodyCreated($action);
    }
}
    :   aDB=listActionDefinitionBody[context, dynamic] { if(inMainParseState()) { $action = $aDB.action; } }
	;

endDeclTopContextDependentActionDefinitionBody[List<TypedParameter> context] returns [LAWithParams action]
    :   aDB=topContextDependentActionDefinitionBody[context] { $action = $aDB.action; }
	;

// top level, not recursive
topContextDependentActionDefinitionBody[List<TypedParameter> context] returns [LAWithParams action]
@after{
    if (inMainParseState()) {
        self.topContextActionDefinitionBodyCreated($action);
    }
}
    :   aDB=modifyContextFlowActionDefinitionBody[new ArrayList<TypedParameter>(), context, false] { $action = $aDB.action; }
	;

// modifies context + is flow action (uses another actions)
modifyContextFlowActionDefinitionBody[List<TypedParameter> oldContext, List<TypedParameter> newContext, boolean explicitCreated] returns [LAWithParams action]
@after{
    if (inMainParseState() && !explicitCreated) {
        $action = self.modifyContextFlowActionDefinitionBodyCreated($action, newContext, $oldContext);
    }
}
    :	aDB=actionDefinitionBody[newContext, false, true] { $action = $aDB.action; }
	;

keepContextFlowActionDefinitionBody[List<TypedParameter> context, boolean dynamic] returns [LAWithParams action]
    :	aDB=actionDefinitionBody[context, dynamic, false] { $action = $aDB.action; }
	;

actionDefinitionBody[List<TypedParameter> context, boolean dynamic, boolean modifyContext] returns [LAWithParams action]
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
	ActionStatementContext actions = new ActionStatementContext(context);
}
@after{
	if (inMainParseState()) {
		DebugInfo.DebugPoint endPoint = getCurrentDebugPoint(true);
		$action = self.actionDefinitionBodyCreated($action, point, endPoint, actions, modifyContext);
	}
}
	:	(   recDB=recursiveContextActionDB[context, actions, dynamic]	{ $action = $recDB.action; }
	    |	leafDB=leafContextActionDB[context, actions, dynamic]	{ $action = $leafDB.action; }
	    )
	;

// recursive or mixed (in mixed rule there can be semi, but not necessary)
recursiveContextActionDB[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
	:	(   extDB=recursiveExtendContextActionDB[context, actions, dynamic]	{ $action = $extDB.action; }
	    |	keepDB=recursiveKeepContextActionDB[context, actions, dynamic]	{ $action = $keepDB.action; }
	    )
;

recursiveExtendContextActionDB[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	if (inMainParseState() && dynamic) {
		self.getErrLog().emitExtendActionContextError(self.getParser());
	}
}
	:	forADB=forActionDefinitionBody[context, actions] { $action = $forADB.action; }
	|	dialogADB=dialogActionDefinitionBody[context, actions] { $action = $dialogADB.action; } // mixed, input
	|	inputADB=inputActionDefinitionBody[context, actions] { $action = $inputADB.action; } // mixed, input
	|	newADB=newActionDefinitionBody[context, actions] { $action = $newADB.action; }
	|	recalculateADB=recalculateActionDefinitionBody[context, actions] { $action = $recalculateADB.action; }
	;

recursiveKeepContextActionDB[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
	:	listADB=listActionDefinitionBody[context, dynamic] { $action = $listADB.action; }
	|	confirmADB=confirmActionDefinitionBody[context, actions] { $action = $confirmADB.action; } // mixed, input
	|	importADB=importActionDefinitionBody[context, actions, dynamic] { $action = $importADB.action; } // mixed
	|	newSessionADB=newSessionActionDefinitionBody[context, actions, dynamic] { $action = $newSessionADB.action; }
	|	requestADB=requestActionDefinitionBody[context, actions, dynamic] { $action = $requestADB.action; }
	|	tryADB=tryActionDefinitionBody[context, actions, dynamic] { $action = $tryADB.action; } // mixed
	|	ifADB=ifActionDefinitionBody[context, actions, dynamic] { $action = $ifADB.action; }
	|	caseADB=caseActionDefinitionBody[context, actions, dynamic] { $action = $caseADB.action; }
	|	multiADB=multiActionDefinitionBody[context, actions, dynamic] { $action = $multiADB.action; }
	|	applyADB=applyActionDefinitionBody[context, actions, dynamic] { $action = $applyADB.action; }
    |   newThreadADB=newThreadActionDefinitionBody[context, actions, dynamic] { $action = $newThreadADB.action; } // mixed
	|	newExecutorADB=newExecutorActionDefinitionBody[context, actions, dynamic] { $action = $newExecutorADB.action; } // mixed, recursive but always semi
	|	newConnectionADB=newConnectionActionDefinitionBody[context, actions, dynamic] { $action = $newConnectionADB.action; }
;

// always semi in the end
leafContextActionDB[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
	:	(   extDB=leafExtendContextActionDB[context, actions, dynamic]	{ $action = $extDB.action; }
	    |	keepDB=leafKeepContextActionDB[context, actions, dynamic]	{ $action = $keepDB.action; }
	    ) ';'
;

leafExtendContextActionDB[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    boolean isKeepContext = false; // hack for execActionDefinitionBody
}
@after {
	if (inMainParseState() && dynamic && !isKeepContext) {
		self.getErrLog().emitExtendActionContextError(self.getParser());
	}
}
	// actually exec is keepContextActionDB but to make grammar LL* we need to combine it with change (do a left-factoring) 
	:	setADB=changeOrExecActionDefinitionBody[context, actions, dynamic] { $action = $setADB.action; isKeepContext = $setADB.isKeepContext; }
	|	classADB=changeClassActionDefinitionBody[context, actions] { $action = $classADB.action; }
	|	delADB=deleteActionDefinitionBody[context, actions] { $action = $delADB.action; }
	|	addADB=newWhereActionDefinitionBody[context, actions] { $action = $addADB.action; }
	|	returnADB=returnActionDefinitionBody[context, actions] { $action = $returnADB.action; }
	;

leafKeepContextActionDB[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
	:	termADB=terminalFlowActionDefinitionBody { $action = $termADB.action; }
	|  	cancelPDB=cancelActionDefinitionBody[context, actions, dynamic] { $action = $cancelPDB.action; }
	|	formADB=formActionDefinitionBody[context, actions, dynamic] { $action = $formADB.action; }
	|	printADB=printActionDefinitionBody[context, actions, dynamic] { $action = $printADB.action; }
	|	exportFormADB=exportFormActionDefinitionBody[context, actions, dynamic] { $action = $exportFormADB.action; }
	|	exportADB=exportActionDefinitionBody[context, actions, dynamic] { $action = $exportADB.action; }
	|	msgADB=messageActionDefinitionBody[context, actions, dynamic] { $action = $msgADB.action; }
	|	asyncADB=asyncUpdateActionDefinitionBody[context, actions, dynamic] { $action = $asyncADB.action; }
	|	seekADB=seekObjectActionDefinitionBody[context, actions, dynamic] { $action = $seekADB.action; }
	|	expandADB=expandGroupObjectActionDefinitionBody[context, actions, dynamic] { $action = $expandADB.action; }
	|	collapseADB=collapseGroupObjectActionDefinitionBody[context, actions, dynamic] { $action = $collapseADB.action; }
	|   orderADB=orderActionDefinitionBody[context, actions, dynamic] { $action = $orderADB.action; }
	|   readOrdersADB=readOrdersActionDefinitionBody[context, actions, dynamic] { $action = $readOrdersADB.action; }
	|   filterADB=filterActionDefinitionBody[context, actions, dynamic] { $action = $filterADB.action; }
	|   readFiltersADB=readFiltersActionDefinitionBody[context, actions, dynamic] { $action = $readFiltersADB.action; }
	|   filterGroupADB=filterGroupActionDefinitionBody[context, actions, dynamic] { $action = $filterGroupADB.action; }
	|   readFilterGroupsADB=readFilterGroupsActionDefinitionBody[context, actions, dynamic] { $action = $readFilterGroupsADB.action; }
    |   filterPropertyADB=filterPropertyActionDefinitionBody[context, actions, dynamic] { $action = $filterPropertyADB.action; }
	|   readFiltersPropertyADB=readFiltersPropertyActionDefinitionBody[context, actions, dynamic] { $action = $readFiltersPropertyADB.action; }
	|	mailADB=emailActionDefinitionBody[context, actions, dynamic] { $action = $mailADB.action; }
	|	evalADB=evalActionDefinitionBody[context, actions, dynamic] { $action = $evalADB.action; }
	|	readADB=readActionDefinitionBody[context, actions, dynamic] { $action = $readADB.action; }
	|	writeADB=writeActionDefinitionBody[context, actions, dynamic] { $action = $writeADB.action; }
	|	importFormADB=importFormActionDefinitionBody[context, actions, dynamic] { $action = $importFormADB.action; }
	|	activeFormADB=activeFormActionDefinitionBody[context, actions, dynamic] { $action = $activeFormADB.action; }
	|	activateADB=activateActionDefinitionBody[context, actions, dynamic] { $action = $activateADB.action; }
	|	closeFormADB=closeFormActionDefinitionBody[context, actions, dynamic] { $action = $closeFormADB.action; }
	|	expandCollapseADB=expandCollapseActionDefinitionBody[context, actions, dynamic] { $action = $expandCollapseADB.action; }
	|	screenShotADB=screenShotActionDefinitionBody[context, actions, dynamic] { $action = $screenShotADB.action; }
    |   internalADB=internalContextActionDefinitionBody[context, actions, dynamic] { $action = $internalADB.action;}
    |   externalADB=externalActionDefinitionBody[context, actions, dynamic] { $action = $externalADB.action;}
    |   showRecDepADB=showRecDepActionDefinitionBody[context, actions, dynamic] { $action = $showRecDepADB.action;}
	|	emptyADB=emptyActionDefinitionBody[context, actions, dynamic] { $action = $emptyADB.action; }
	;

contextIndependentActionDB[List<TypedParameter> context] returns [LA action, List<ResolveClassSet> signature]
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
	Boolean needToCreateDelegate = null;
}
@after{
	if (inMainParseState()) {
		DebugInfo.DebugPoint endPoint = getCurrentDebugPoint(true);
		self.actionDefinitionBodyCreated($action, point, endPoint, false, needToCreateDelegate, $signature);

        self.topContextActionDefinitionBodyCreated($action);
	}
}
	:	internalADB=internalActionDefinitionBody[context] { $action = $internalADB.action; $signature = $internalADB.signature; }
    |	abstractActionDef=abstractActionDefinition[context] { $action = $abstractActionDef.action; $signature = $abstractActionDef.signature; needToCreateDelegate = false; } // to debug into implementation immediately, without stepping on abstract declaration
	;

mappedForm[List<TypedParameter> context, List<TypedParameter> newContext, ActionStatementContext actions, boolean dynamic] returns [MappedForm mapped, List<FormActionProps> props = new ArrayList<>(), FormEntity form]
@init {

    CustomClass mappedCls = null;
    boolean edit = false;
}
	:
	(
		(	formName=compoundID { if(inMainParseState()) { $form = self.findForm($formName.sid); } }
			('OBJECTS' list=formActionObjectList[$form, context, newContext, actions, dynamic] { $props = $list.props; })?
			{
				if(inMainParseState())
					$mapped = MappedForm.create($form, $list.objects != null ? $list.objects : new ArrayList<ObjectEntity>());
			}
		)
	    |
	    (	('LIST' | ('EDIT' { edit = true; } ))
			cls = classId { if(inMainParseState()) { mappedCls = (CustomClass)self.findClass($cls.sid); } }
			(object=formActionProps["object", mappedCls, context, newContext, actions, dynamic] { $props = Collections.singletonList($object.props); })
			{
				if(inMainParseState())
					$mapped = MappedForm.create(mappedCls, edit);
			}
		)
	)
;


emptyActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
    if (inMainParseState()) {
        $action = new LAWithParams(self.baseLM.getEmpty(), new ArrayList<Integer>());
    }
}
    :
    ;

formActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {

	Boolean syncType = null;
	WindowFormType windowType = null;

    List<TypedParameter> objectsContext = null;
    List<LPWithParams> contextFilters = new ArrayList<>();

    ManageSessionType manageSession = ManageSessionType.AUTO;
	Boolean noCancel = FormEntity.DEFAULT_NOCANCEL; // temporary, should be NULL
	FormSessionScope formSessionScope = FormSessionScope.OLDSESSION;

	boolean readOnly = false;
	boolean checkOnOk = false;

	String formId = null;
	FormActivateType activateType = null;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedShowFAProp($mf.mapped, $mf.props, syncType, windowType, manageSession, formSessionScope, checkOnOk, noCancel, readOnly,
		                                     $ia.action, objectsContext, contextFilters, context, formId, activateType);
	}
}
	:	'SHOW' (formIdVal = stringLiteral { formId = $formIdVal.val; } '=' )? mf=mappedForm[context, null, actions, dynamic]
	    {
	        if(inMainParseState())
                objectsContext = self.getTypedObjectsNames($mf.mapped);
	    }
		(
		    cf = contextFiltersClause[context, actions, objectsContext] { contextFilters.addAll($cf.contextFilters); }
		|   sync = syncTypeLiteral { syncType = $sync.val; }
		|   window = windowTypeLiteral { windowType = $window.val; }

        |	ms=manageSessionClause { manageSession = $ms.result; }
		|	nc=noCancelClause { noCancel = $nc.result; }
		|	fs=formSessionScopeClause { formSessionScope = $fs.result; }

		|	'READONLY' { readOnly = true; }
		|	'CHECK' { checkOnOk = true; }
		|	'ACTIVATE' { activateType = FormActivateType.FIXED; } ('USER' { activateType = FormActivateType.USER; })?
		)*
		(ia=listActionDefinitionBody[context, dynamic])?
	;

dialogActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	WindowFormType windowType = null;

	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	
	List<TypedParameter> objectsContext = null;
	List<LPWithParams> contextFilters = new ArrayList<>();

	ManageSessionType manageSession = ManageSessionType.AUTO;
	Boolean noCancel = FormEntity.DEFAULT_NOCANCEL; // temporary, should be NULL
	FormSessionScope formSessionScope = FormSessionScope.OLDSESSION;

	boolean checkOnOk = false;

	boolean readOnly = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedDialogFAProp($mf.mapped, $mf.props, windowType, manageSession, formSessionScope, checkOnOk, noCancel, readOnly, $ia.action, $dDB.action, $dDB.elseAction, objectsContext, contextFilters, context, newContext);
	}
}
	:	'DIALOG' mf=mappedForm[context, newContext, actions, false]
	    {
            if(inMainParseState()) {
                self.getChecks().checkDialogList($mf.mapped, $mf.props);
        	    objectsContext = self.getTypedObjectsNames($mf.mapped);
            }
        }
		(   cf = contextFiltersClause[context, actions, objectsContext] { contextFilters.addAll($cf.contextFilters); }
		|   window = windowTypeLiteral { windowType = $window.val; }
		|	ms=manageSessionClause { manageSession = $ms.result; }
		|	nc=noCancelClause { noCancel = $nc.result; }
		|	fs=formSessionScopeClause { formSessionScope = $fs.result; }

		|	'READONLY' { readOnly = true; }
		|	'CHECK' { checkOnOk = true; }
		)*
		(ia=listActionDefinitionBody[context, false])?
		dDB=doInputBody[context, newContext]
	;

manageSessionClause returns [ManageSessionType result]
    :	'MANAGESESSION' { $result = ManageSessionType.MANAGESESSION; }
	|	'NOMANAGESESSION' { $result = ManageSessionType.NOMANAGESESSION; }
    ;

formSessionScopeClause returns [FormSessionScope result]
    :	'NEWSESSION' { $result = FormSessionScope.NEWSESSION; }
	|	'NESTEDSESSION' { $result = FormSessionScope.NESTEDSESSION; }
	|   'THISSESSION' { $result = FormSessionScope.OLDSESSION; }
    ;

noCancelClause returns [boolean result]
    :	'CANCEL' { $result = false; }
	|	'NOCANCEL' { $result = true; }
    ;

doInputBody[List<TypedParameter> oldContext, List<TypedParameter> newContext] returns [LAWithParams action, LAWithParams elseAction]
        // used explicit modifyContextFlowActionDefinitionBodyCreated to support CHANGE clauses inside extendDoParams, but need modifyContext flag in actionDefinitionBody to get right DelegationType
    :	(('DO' dDB=modifyContextFlowActionDefinitionBody[oldContext, newContext, true] { $action = $dDB.action; } ) ('ELSE' eDB=keepContextFlowActionDefinitionBody[oldContext, false] { $elseAction = $eDB.action; } )?)
	|	';'
;

syncTypeLiteral returns [boolean val]
	:	'WAIT' { $val = true; }
	|	'NOWAIT' { $val = false; }
	;

windowTypeLiteral returns [WindowFormType val]
	:	'FLOAT' { $val = ModalityWindowFormType.FLOAT; }
	|	('WINDOW' | 'DOCKED' { if(inMainParseState()) self.addDockedDeprecationWarning(); })
	        { $val = new DockedWindowFormType(FormsWindow.DEFAULT_DOCKED_WINDOW_NAME); }
	        (wid=compoundID { if(inMainParseState()) { $val = self.getDockedWindowFormType($wid.sid); } })?
	|	'EMBEDDED' { $val = ModalityWindowFormType.EMBEDDED; }
	|	'POPUP' { $val = ModalityWindowFormType.POPUP; }
	|   'IN' fc = formComponentID {
	        if(inMainParseState()) {
                self.getChecks().checkComponentIsContainer($fc.component);
                $val = new ContainerWindowFormType($fc.component);
	        }
	     }
	;

printActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    List<TypedParameter> objectsContext = null;
    List<LPWithParams> contextFilters = new ArrayList<>();

	FormPrintType printType = null;
    Boolean syncType = null;
    MessageClientType messageType = MessageClientType.DEFAULT;
    LPWithParams printerProperty = null;
    LPWithParams sheetNameProperty = null;
    LPWithParams passwordProperty = null;
    boolean server = false;
    boolean autoPrint = false;
}
@after {
	if (inMainParseState()) {
        $action = self.addScriptedPrintFAProp($mf.mapped, $mf.props, printType, server, autoPrint, $pUsage.propUsage, syncType, messageType,
            $fts.result, printerProperty, sheetNameProperty, passwordProperty, objectsContext, contextFilters, context);
	}
}
	:	'PRINT' ('CLIENT' | 'SERVER' { server = true; })?
	    mf=mappedForm[context, null, actions, dynamic] {
            if(inMainParseState())
                 objectsContext = self.getTypedObjectsNames($mf.mapped);
        }
        (cf = contextFiltersClause[context, actions, objectsContext] { contextFilters.addAll($cf.contextFilters); })?
        (
            ( // static - rest
                'MESSAGE' { printType = FormPrintType.MESSAGE; }
                (
                    sync = syncTypeLiteral { syncType = $sync.val; }
                |   mt = messageTypeLiteral { messageType = $mt.val; }
                )*
                (fts = formTopOffset[$mf.form, context, actions, dynamic])?
            )
            |
            ( // static - interactive
                { printType = FormPrintType.PRINT; }
                ( // static - jasper
                    type = printType [context, actions, dynamic] { printType = $type.printType; sheetNameProperty = $type.sheetName; passwordProperty = $type.passwordProperty;}
                    ('TO' pUsage=propertyUsage)?
                )?
                ( 'PREVIEW' | 'NOPREVIEW' { autoPrint = true; } )?
                (sync = syncTypeLiteral { syncType = $sync.val; })?
                ('TO' pe = propertyExpression[context, actions, dynamic] { printerProperty = $pe.property; })?
            )
        )
	;

printType [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [FormPrintType printType, LPWithParams sheetName, LPWithParams passwordProperty]
        :    'XLS'  { $printType = FormPrintType.XLS; } (sheet = sheetExpression[context, actions, dynamic] { $sheetName = $sheet.sheetName; })? ('PASSWORD' pwd = propertyExpression[context, actions, dynamic] { $passwordProperty = $pwd.property; })?
        |	'XLSX' { $printType = FormPrintType.XLSX; } (sheet = sheetExpression[context, actions, dynamic] { $sheetName = $sheet.sheetName; })? ('PASSWORD' pwd = propertyExpression[context, actions, dynamic] { $passwordProperty = $pwd.property; })?
        |	'PDF' { $printType = FormPrintType.PDF; }
        |	'DOC'  { $printType = FormPrintType.DOC; }
        |	'DOCX' { $printType = FormPrintType.DOCX; }
        |	'RTF' { $printType = FormPrintType.RTF; }
        |	'HTML' { $printType = FormPrintType.HTML; }
        ;

exportFormActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    List<TypedParameter> objectsContext = null;
    List<LPWithParams> contextFilters = new ArrayList<>();

    FormIntegrationType format = null;
	LPWithParams separator = null;
	Boolean hasHeader = null;
	boolean noEscape = false;
	LPWithParams charset = null;
	boolean attr = false;
	LPWithParams sheetName = null;
	LPWithParams root = null;
	LPWithParams tag = null;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedExportFAProp($mf.mapped, $mf.props, format, sheetName, root, tag, attr, hasHeader, separator, noEscape,
		                                       $fts.result, charset, $pUsage.propUsage, $pUsages.pUsages,
		                                       objectsContext, contextFilters, context);
	}
}
	:	'EXPORT' mf=mappedForm[context, null, actions, dynamic] {
	        if(inMainParseState())
                objectsContext = self.getTypedObjectsNames($mf.mapped);
	    }
	    (cf = contextFiltersClause[context, actions, objectsContext] { contextFilters.addAll($cf.contextFilters); })?
		(type = exportSourceFormat [context, actions, dynamic] { format = $type.format; separator = $type.separator; hasHeader = $type.hasHeader; noEscape = $type.noEscape;
        	                                                    charset = $type.charset; sheetName = $type.sheetName; root = $type.root; tag = $type.tag; attr = $type.attr; })?
        (fts = formTopOffset[$mf.form, context, actions, dynamic])?

		('TO' (pUsages=groupObjectPropertyUsageMap[$mf.form] | pUsage=propertyUsage))?
	;

topOffset[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [SelectTop<LPWithParams> result]
@after {
    $result = new SelectTop($selectTop.property, $selectOffset.property);
}
    :  'TOP' selectTop = propertyExpression[context, actions, dynamic]
       ('OFFSET' selectOffset = propertyExpression[context, actions, dynamic])?
       |
       'OFFSET' selectOffset = propertyExpression[context, actions, dynamic]
    ;

formTopOffset[FormEntity form, List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [FormSelectTop<LPWithParams> result]
@after {
    $result = new FormSelectTop($selectTop.property, $selectOffset.property, $selectTops.result, $selectOffsets.result);
}
    :  'TOP' ({ input.LA(1)==ID && input.LA(2)==EQ }? selectTops=groupObjectTopOffsetMap[form, context, actions, dynamic] | selectTop = propertyExpression[context, actions, dynamic] )
       ('OFFSET' ({ input.LA(1)==ID && input.LA(2)==EQ }? selectOffsets=groupObjectTopOffsetMap[form, context, actions, dynamic] | selectOffset = propertyExpression[context, actions, dynamic] ) )?
       |
       ('OFFSET' ({ input.LA(1)==ID && input.LA(2)==EQ }? selectOffsets=groupObjectTopOffsetMap[form, context, actions, dynamic] | selectOffset = propertyExpression[context, actions, dynamic] ) )
    ;

contextFiltersClause[List<TypedParameter> oldContext, ActionStatementContext actions, List<TypedParameter> objectsContext] returns [List<LPWithParams> contextFilters = new ArrayList<>()]
@init {
    List<TypedParameter> context = new ArrayList<>();
}
    :   'FILTERS' {
            if(inMainParseState()) {
                context.addAll(oldContext);
                context.addAll(objectsContext);
            }
        }
        decl=contextFilter[context, actions, oldContext, objectsContext] { contextFilters.add($decl.property); }
        (',' decl=contextFilter[context, actions, oldContext, objectsContext] { contextFilters.add($decl.property); })*
    ;

contextFilter[List<TypedParameter> context, ActionStatementContext actions, List<TypedParameter> oldContext, List<TypedParameter> objectsContext] returns [LPWithParams property]
    :   decl=propertyExpression[context, actions, false]
        {
            $property = $decl.property;
            if(inMainParseState())
                self.getChecks().checkContextFilter($property, oldContext, objectsContext);
        }
    ;

exportSourceFormat [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [FormIntegrationType format, LPWithParams separator, Boolean hasHeader, boolean noEscape, LPWithParams charset, LPWithParams sheetName, LPWithParams root, LPWithParams tag, boolean attr]
	:	'CSV' { $format = FormIntegrationType.CSV; } (separatorProperty = propertyExpression[context, actions, dynamic] { $separator = $separatorProperty.property; })? (hasHeaderVal = hasHeaderOption { $hasHeader = $hasHeaderVal.hasHeader; })? (noEscapeVal = noEscapeOption { $noEscape = $noEscapeVal.noEscape; })? ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
    |	'DBF' { $format = FormIntegrationType.DBF; } ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
    |   'XLS' { $format = FormIntegrationType.XLS; } (sheet = sheetExpression[context, actions, dynamic] { $sheetName = $sheet.sheetName; })? (hasHeaderVal = hasHeaderOption { $hasHeader = $hasHeaderVal.hasHeader; })?
    |   'XLSX' { $format = FormIntegrationType.XLSX; } (sheet = sheetExpression[context, actions, dynamic] { $sheetName = $sheet.sheetName; })? (hasHeaderVal = hasHeaderOption { $hasHeader = $hasHeaderVal.hasHeader; })?
	|	'JSON' { $format = FormIntegrationType.JSON; } ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
	|	'XML' { $format = FormIntegrationType.XML; } (hasHeaderVal = hasHeaderOption { $hasHeader = $hasHeaderVal.hasHeader; })? ('ROOT' rootProperty = propertyExpression[context, actions, dynamic] {$root = $rootProperty.property; })?
	                                                 ('TAG' tagProperty = propertyExpression[context, actions, dynamic] {$tag = $tagProperty.property; })? ('ATTR' { $attr = true; })? ('CHARSET' charsetProperty = propertyExpression[context, actions, dynamic] { $charset = $charsetProperty.property; })?
	|	'TABLE' { $format = FormIntegrationType.TABLE; }
	;

hasHeaderOption returns [boolean hasHeader]
    :	'HEADER' { $hasHeader = true; }
    |	'NOHEADER'{ $hasHeader = false; }
	;

noEscapeOption returns [boolean noEscape]
    :	'NOESCAPE' { $noEscape = true; }
    |	'ESCAPE'{ $noEscape = false; }
	;

sheetExpression[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams sheetName]
        :   'SHEET' name = propertyExpression[context, actions, dynamic] { $sheetName = $name.property; }
        ;

groupObjectTopOffsetMap[FormEntity formEntity, List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [OrderedMap<GroupObjectEntity, LPWithParams> result]
@init {
	$result = new OrderedMap<>();
	GroupObjectEntity go = null;
}
	:	firstGroupObject=ID { if(inMainParseState()) { go=self.findGroupObjectEntity(formEntity, $firstGroupObject.text); } }  EQ firstSelectTop=propertyExpression[context, actions, dynamic] { if(inMainParseState()) { $result.put(go, $firstSelectTop.property); } }
		(',' nextGroupObject=ID { if(inMainParseState()) { go=self.findGroupObjectEntity(formEntity, $nextGroupObject.text); } } EQ nextSelectTop=propertyExpression[context, actions, dynamic] { if(inMainParseState()) { $result.put(go, $nextSelectTop.property); } } )*
	;

groupObjectPropertyUsageMap[FormEntity formEntity] returns [OrderedMap<GroupObjectEntity, NamedPropertyUsage> pUsages]
@init {
	$pUsages = new OrderedMap<>();
}
	:	firstGroupObject=fileGroupObject[formEntity] EQ firstPropertyUsage=propertyUsage { if(inMainParseState()) { $pUsages.put($firstGroupObject.groupObject, $firstPropertyUsage.propUsage); } }
		(',' nextGroupObject=fileGroupObject[formEntity] EQ nextPropertyUsage = propertyUsage { if(inMainParseState()) { $pUsages.put($nextGroupObject.groupObject, $nextPropertyUsage.propUsage); } } )*
	;

fileGroupObject[FormEntity formEntity] returns [GroupObjectEntity groupObject]
	:	'ROOT' { $groupObject = GroupObjectEntity.NULL; }
	|	name=ID { if(inMainParseState()) { $groupObject = self.findGroupObjectEntity(formEntity, $name.text); } }
	;

formActionObjectList[FormEntity formEntity, List<TypedParameter> context, List<TypedParameter> newContext, ActionStatementContext actions, boolean dynamic] returns [List<ObjectEntity> objects = new ArrayList<>(), List<FormActionProps> props = new ArrayList<>() ]
@init {
    ObjectEntity object = null;
}
	:	id=ID { if(inMainParseState()) { object=self.findObjectEntity(formEntity, $id.text); $objects.add(object); } } fap=formActionProps[$id.text, object != null ? object.baseClass : null, context, newContext, actions, dynamic] { $props.add($fap.props); }
		(',' id=ID { if(inMainParseState()) { object=self.findObjectEntity(formEntity, $id.text); $objects.add(object); } } fap=formActionProps[$id.text, object != null ? object.baseClass : null, context, newContext, actions, dynamic] { $props.add($fap.props); })*
	;

formActionProps[String objectName, ValueClass objectClass, List<TypedParameter> context, List<TypedParameter> newContext, ActionStatementContext actions, boolean dynamic] returns [FormActionProps props]
@init {
    LPWithParams in = null;
    Boolean inNull = false;
    boolean out = false;
    Integer outParamNum = null;
    Boolean outNull = false;
    NamedPropertyUsage outProp = null;

    LPWithParams listProp = null;

    LPWithParams changeProp = null;

    boolean assign = false;
    boolean constraintFilter = false;

    DebugInfo.DebugPoint assignDebugPoint = null;
}
@after {
    $props = new FormActionProps(in, inNull, out, outParamNum, outNull, outProp, constraintFilter, assign, listProp, changeProp, assignDebugPoint);
}
    :   (EQ expr=propertyExpression[context, actions, dynamic] { in = $expr.property; } ('NULL' { inNull = true; } )? )?
        (
            (   'INPUT'
                |
                (
                { assignDebugPoint = getCurrentDebugPoint(); }
                'CHANGE' { assign = true; outNull = true; constraintFilter = true; }
                (EQ consExpr=propertyExpression[context, actions, dynamic])? { changeProp = $consExpr.property; }
                ('NOCONSTRAINTFILTER' { constraintFilter = false; } )?
                ('NOCHANGE' { assign = false; assignDebugPoint = null; } )?
                )
            )
            { if(newContext == null && inMainParseState()) self.getErrLog().emitObjectInputNotInDialogError(self.getParser()); }
            { out = true; inNull = true; }
            varID=ID?
            { if(inMainParseState()) { outParamNum = self.getParamIndex(self.new TypedParameter(objectClass, $varID.text != null ? $varID.text : objectName), newContext, true, insideRecursion); } }
            ('NULL' { outNull = true; })?
            ('TO' pUsage=propertyUsage { outProp = $pUsage.propUsage; } )?
            (('CONSTRAINTFILTER' { constraintFilter = true; } ) (EQ consExpr=propertyExpression[context, actions, dynamic] { changeProp = $consExpr.property; } )?)?
            // the passes before the main one get here with no newContext too (the check above is only in the main one), and GROUP copies the list
            ('LIST' listExpr=propertyExpression[newContext != null ? newContext : new ArrayList<TypedParameter>(), actions, dynamic] { listProp = $listExpr.property; if(inMainParseState()) self.getChecks().checkObjectList(listProp, newContext, outParamNum); } )?
        )?
        { if(newContext == null && in == null && inMainParseState()) self.getErrLog().emitObjectWithoutValueError(self.getParser()); }
    ;

idEqualPEList[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [List<String> ids = new ArrayList<>(), List<LPWithParams> exprs = new ArrayList<>(), List<Boolean> nulls = new ArrayList<>()]
@init {
	boolean allowNulls = false;
}
	:	id=ID { $ids.add($id.text); } EQ expr=propertyExpression[context, actions, dynamic] { $exprs.add($expr.property); } { allowNulls = false; } ('NULL' { allowNulls = true; })? { $nulls.add(allowNulls); }
		(',' id=ID { $ids.add($id.text); } EQ expr=propertyExpression[context, actions, dynamic] { $exprs.add($expr.property); } { allowNulls = false; } ('NULL' { allowNulls = true; })? { $nulls.add(allowNulls); })*
	;

internalActionDefinitionBody[List<TypedParameter> context] returns [LA action, List<ResolveClassSet> signature]
@init {
	boolean allowNullValue = false;
	List<String> classes = null;
	boolean clientAction = false;
    boolean syncType = false;
}
@after {
	if (inMainParseState()) {
        ImList<ValueClass> paramClasses = self.findClasses(classes, context);
		$signature = classes == null ? self.getClassesFromTypedParams(context) : self.createClassSetsFromClassNames(classes);
        if(clientAction)
            $action = self.addScriptedInternalClientAction($classN.val, paramClasses, syncType);
        else if($code.val == null)
	        $action = self.addScriptedInternalAction($classN.val, paramClasses, allowNullValue);
	    else
		    $action = self.addScriptedInternalAction($code.val, allowNullValue);
        $signature = self.getParamClasses($action, paramClasses, false);
	}
}

	:	'INTERNAL'
	    ('CLIENT' { clientAction = true; } )?
        (sync = syncTypeLiteral { syncType = $sync.val; })?
        (
            classN = stringLiteral ('(' cls=classIdList ')' { classes = $cls.ids; })?
		|   code = codeLiteral
        )
	    ('NULL' { allowNullValue = true; })?
	;

internalContextActionDefinitionBody [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    InternalFormat format = null;
    List<LPWithParams> params = new ArrayList<>();
    List<NamedPropertyUsage> toList = new ArrayList<>();
    boolean syncType = false;
}
@after {
	if (inMainParseState()) {
      if(format == InternalFormat.DB) {
        $action = self.addScriptedInternalDBAction($execProp.property, params, context, toList);
      } else if(format == InternalFormat.CLIENT) {
        $action = self.addScriptedInternalClientAction($execProp.property, params, context, toList, syncType);
      }
	}
}
	:	'INTERNAL'
	    (
	        ( 'DB' { format = InternalFormat.DB; } )
	    |
	        ( 'CLIENT' { format = InternalFormat.CLIENT; } (sync = syncTypeLiteral { syncType = $sync.val; })? )
	    )
        execProp = propertyExpression[context, actions, dynamic]
        ('PARAMS' exprList=propertyExpressionList[context, actions, dynamic] { params = $exprList.props; } )?
        ('TO' tl = nonEmptyPropertyUsageList { toList = $tl.propUsages; } )?
	;

externalActionDefinitionBody [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    List<LPWithParams> params = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
      if($type.format == ExternalFormat.DB) {
        $action = self.addScriptedExternalDBAction($type.conStr, $type.exec, params, context, $tl.propUsages);
      } else if($type.format == ExternalFormat.DBF) {
        $action = self.addScriptedExternalDBFAction($type.conStr, $type.charset, params, context, $tl.propUsages);
      } else if($type.format == ExternalFormat.JAVA) {
        $action = self.addScriptedExternalJavaAction(params, context, $tl.propUsages);
      } else if($type.format == ExternalFormat.TCP) {
        $action = self.addScriptedExternalTCPAction($type.clientAction, $type.conStr, params, context);
      } else if($type.format == ExternalFormat.UDP) {
        $action = self.addScriptedExternalUDPAction($type.clientAction, $type.conStr, params, context);
      } else if($type.format == ExternalFormat.HTTP) {
        $action = self.addScriptedExternalHTTPAction($type.clientAction, $type.method, $type.conStr, $type.bodyUrl, $type.bodyParamNames, $type.bodyParamHeadersList,
            $type.headers, $type.cookies, $type.headersTo, $type.cookiesTo, $type.noEncode, params, context, $tl.propUsages);
      } else if($type.format == ExternalFormat.LSF) {
        $action = self.addScriptedExternalLSFAction($type.conStr, $type.exec, $type.eval, $type.action, params, context, $tl.propUsages);
      }
	}
}
	:	'EXTERNAL'
	    type = externalFormat[context, actions, dynamic]
	    ('PARAMS' exprList=propertyExpressionList[context, actions, dynamic] { params = $exprList.props; } )?
	    ('TO' tl = nonEmptyPropertyUsageList)?
	;

externalFormat [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [ExternalFormat format, ExternalHttpMethod method, boolean clientAction, LPWithParams conStr, LPWithParams bodyUrl, LPWithParams exec, List<LPWithParams> bodyParamNames = new ArrayList<>(), List<NamedPropertyUsage> bodyParamHeadersList = new ArrayList<>(), NamedPropertyUsage headers, NamedPropertyUsage cookies, NamedPropertyUsage headersTo, NamedPropertyUsage cookiesTo, boolean noEncode = false, boolean eval = false, boolean action = false, String charset]
	:	'SQL'	{ $format = ExternalFormat.DB; } conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; } 'EXEC' execVal = propertyExpression[context, actions, dynamic] { $exec = $execVal.property; }
    |	'TCP'	{ $format = ExternalFormat.TCP; } ('CLIENT' { $clientAction = true; })?
                conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; }
	|	'UDP'	{ $format = ExternalFormat.UDP; } ('CLIENT' { $clientAction = true; })?
	            conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; }
	|	'HTTP'	{ $format = ExternalFormat.HTTP; } ('CLIENT' { $clientAction = true; })?
	            (methodVal = externalHttpMethod { $method = $methodVal.method; })? conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; }
	            (
	                'BODYURL' bodyUrlVal = propertyExpression[context, actions, dynamic] { $bodyUrl = $bodyUrlVal.property; }
	            |   'BODYPARAMNAMES' firstName=propertyExpression[context, actions, dynamic] { $bodyParamNames.add($firstName.property); } (',' nextName=propertyExpression[context, actions, dynamic] { $bodyParamNames.add($nextName.property); })*
	            |   'BODYPARAMHEADERS' firstProp = propertyUsage { $bodyParamHeadersList.add($firstProp.propUsage); } (',' nextProp = propertyUsage { $bodyParamHeadersList.add($nextProp.propUsage); })*
	            |   'HEADERS' headersVal = propertyUsage { $headers = $headersVal.propUsage; }
	            |   'COOKIES' cookiesVal = propertyUsage { $cookies = $cookiesVal.propUsage; }
	            |   'HEADERSTO' headersToVal = propertyUsage { $headersTo = $headersToVal.propUsage; }
	            |   'COOKIESTO' cookiesToVal = propertyUsage { $cookiesTo = $cookiesToVal.propUsage; }
	            |   'NOENCODE' { $noEncode = true; }
	            )*
	|	'DBF'	{ $format = ExternalFormat.DBF; } conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; } 'APPEND' ('CHARSET' charsetVal = stringLiteral { $charset = $charsetVal.val; })?
	|	'LSF'	{ $format = ExternalFormat.LSF; } conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; } ('EXEC' | ('EVAL' { $eval = true; } ('ACTION' { $action = true; })? )) execVal = propertyExpression[context, actions, dynamic] { $exec = $execVal.property; }
	|   'JAVA' 	{ $format = ExternalFormat.JAVA; } conStrVal = propertyExpression[context, actions, dynamic] { $conStr = $conStrVal.property; }
	;

externalHttpMethod returns [ExternalHttpMethod method]
	:	'DELETE' { $method = ExternalHttpMethod.DELETE; }
	|	'GET'    { $method = ExternalHttpMethod.GET; }
	|	'PATCH'    { $method = ExternalHttpMethod.PATCH; }
	|	'POST'	 { $method = ExternalHttpMethod.POST; }
	|	'PUT'    { $method = ExternalHttpMethod.PUT; }
	;

newWhereActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	LPWithParams condition = null;
	NamedPropertyUsage toPropUsage = null;
	List<LPWithParams> toPropMapping = null;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedAddObjProp(context, $cid.sid, toPropUsage, toPropMapping, condition, newContext, point);
	}
}
	:	'NEW' cid=classId
		'WHERE' pe=propertyExpression[newContext, actions, true] { condition = $pe.property; }
		('TO' toProp=propertyUsage '(' params=singleParameterList[newContext, false] ')' { toPropUsage = $toProp.propUsage; toPropMapping = $params.props; } )?
	;

returnActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	LPWithParams result = null;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedReturnProp(context, actions, $pe.property, newContext, point);
	}
}
	:	'RETURN' pe=propertyExpression[newContext, actions, true] { result = $pe.property; }
	;

newActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);

	String varName = "added";
}
@after {
	if (inMainParseState()) {
        $action = self.addScriptedNewAProp(context, $actDB.action, $addObj.paramCnt, $addObj.className, $addObj.autoset);
	}
}
	:
	    addObj=forAddObjClause[newContext]
//        ('TO' pUsage=propertyUsage)?
   		actDB=modifyContextFlowActionDefinitionBody[context, newContext, false]
	;

emailActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    Boolean syncType = null;
	LPWithParams fromProp = null;
	LPWithParams subjProp = null;
	LPWithParams bodyProp = null;

	List<Message.RecipientType> recipTypes = new ArrayList<>();
	List<LPWithParams> recipProps = new ArrayList<>();

	List<LPWithParams> attachFileNames = new ArrayList<>();
	List<LPWithParams> attachFiles = new ArrayList<>();

    List<NamedPropertyUsage> attachFileNameProps = new ArrayList<>();
    List<NamedPropertyUsage> attachFileProps = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedEmailProp(fromProp, subjProp, bodyProp, recipTypes, recipProps, attachFileNames, attachFiles,
		                                    attachFileNameProps, attachFileProps, syncType);
	}
}
	:	'EMAIL'
		('FROM' fromExpr=propertyExpression[context, actions, dynamic] { fromProp = $fromExpr.property; } )?
		('SUBJECT' subjExpr=propertyExpression[context, actions, dynamic] { subjProp = $subjExpr.property; })?
		(
			recipType=emailRecipientTypeLiteral { recipTypes.add($recipType.val); }
			recipExpr=propertyExpression[context, actions, dynamic] { recipProps.add($recipExpr.property); }
		)+
		('BODY' bodyExpr=propertyExpression[context, actions, dynamic] { bodyProp = $bodyExpr.property; })?
		(   'ATTACH'
		    (
                (attachFile=propertyExpression[context, actions, dynamic] { attachFiles.add($attachFile.property); }
                { LPWithParams attachFileName = null;}
                ('NAME' attachFileNameExpr=propertyExpression[context, actions, dynamic] { attachFileName = $attachFileNameExpr.property; } )?
                { attachFileNames.add(attachFileName); })
            |
                ('LIST'
                attachFileProp = propertyUsage { attachFileProps.add($attachFileProp.propUsage); }
                { NamedPropertyUsage attachFileNamesProp = null; }
                ('NAME' attachFileNameProp = propertyUsage { attachFileNamesProp = $attachFileNameProp.propUsage; })?
                { attachFileNameProps.add(attachFileNamesProp); })
            )
		)*
		(sync = syncTypeLiteral{ syncType = $sync.val; })?
	;

confirmActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
    List<TypedParameter> newContext;
    boolean yesNo = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedConfirmProp($mpe.property, $hpe.property, $dDB.action, $dDB.elseAction, yesNo, context, newContext);
	}
}
	:	'ASK'
        mpe=propertyExpression[context, actions, false]
        ('HEADER' hpe=propertyExpression[context, actions, false])?
        { newContext = new ArrayList<TypedParameter>(context); }
	    ((varID=ID { if (inMainParseState()) { self.getParamIndex(self.new TypedParameter("BOOLEAN", $varID.text), newContext, true, insideRecursion); } } EQ)? 'YESNO' { yesNo = true;} )?
        dDB=doInputBody[context, newContext]
	;
		
messageActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    boolean syncType = true;
    MessageClientType messageType = MessageClientType.DEFAULT;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedMessageProp($mpe.property, $hpe.property, !syncType, messageType);
	}
}
	:	'MESSAGE'
	    mpe=propertyExpression[context, actions, dynamic]
	    ('HEADER' hpe=propertyExpression[context, actions, dynamic])?
	    (
	        sync = syncTypeLiteral { syncType = $sync.val; }
	    |   mt = messageTypeLiteral { messageType = $mt.val; }
        )*
	;

messageTypeLiteral returns [MessageClientType val]
	:	'LOG' { $val = MessageClientType.LOG; }
	|	'INFO' { $val = MessageClientType.INFO; }
	|   'SUCCESS' { $val = MessageClientType.SUCCESS; }
	|	'WARN' { $val = MessageClientType.WARN; }
	|	'ERROR' { $val = MessageClientType.ERROR; }
	|	'DEFAULT' { $val = MessageClientType.DEFAULT; }
	;

asyncUpdateActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedAsyncUpdateProp($pe.property);
	}
}
	:	'ASYNCUPDATE' pe=propertyExpression[context, actions, dynamic]
	;

seekObjectActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	UpdateType type = null;
	List<String> objNames = new ArrayList<>();
	List<LPWithParams> lps = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$action = obj != null ? self.addScriptedObjectSeekProp($obj.sid, $pe.property, type)
		                      : self.addScriptedGroupObjectSeekProp($gobj.sid, objNames, lps, type);
	}
}
	:	('SEEK' | 'ACTIVATE') ('FIRST' { type = UpdateType.FIRST; } | 'LAST' { type = UpdateType.LAST; } | 'NULL' { type = UpdateType.NULL; })?
		(	obj=formObjectID EQ pe=propertyExpression[context, actions, dynamic]
		|	gobj=formGroupObjectID ('OBJECTS' list=seekObjectsList[context, actions, dynamic] { objNames = $list.objects; lps = $list.values; })?
		)
	;

seekObjectsList[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [List<String> objects, List<LPWithParams> values]
	:	list=idEqualPEList[context, actions, dynamic] { $objects = $list.ids; $values = $list.exprs; }
	;

expandGroupObjectActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	ExpandCollapseType type = ExpandCollapseType.DOWN;
	List<String> objNames = new ArrayList<>();
	List<LPWithParams> lps = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedGroupObjectExpandProp($gobj.sid, objNames, lps, type, true);
	}
}
	:	'EXPAND' ('DOWN' { type = ExpandCollapseType.DOWN; } | 'UP' { type = ExpandCollapseType.UP; } | ('ALL' { type = ExpandCollapseType.ALL; } ('TOP' { type = ExpandCollapseType.ALLTOP; })?) )?
		gobj=formGroupObjectID ('OBJECTS' list=expandCollapseObjectsList[context, actions, dynamic] { objNames = $list.objects; lps = $list.values; })?
	;

collapseGroupObjectActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	ExpandCollapseType type = ExpandCollapseType.DOWN;
	List<String> objNames = new ArrayList<>();
	List<LPWithParams> lps = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedGroupObjectExpandProp($gobj.sid, objNames, lps, type, false);
	}
}
	:	'COLLAPSE' ('DOWN' { type = ExpandCollapseType.DOWN; } | ('ALL' { type = ExpandCollapseType.ALL; } ('TOP' { type = ExpandCollapseType.ALLTOP; })?) )?
		gobj=formGroupObjectID ('OBJECTS' list=expandCollapseObjectsList[context, actions, dynamic] { objNames = $list.objects; lps = $list.values; })?
	;

expandCollapseObjectsList[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [List<String> objects, List<LPWithParams> values]
	:	list=idEqualPEList[context, actions, dynamic] { $objects = $list.ids; $values = $list.exprs; }
	;

orderActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedOrderProp($gobj.sid, $expr.property, context);
	}
}
    :   'ORDER'
        gobj=formGroupObjectID
        ('FROM' expr=propertyExpression[context, actions, dynamic])?
    ;

readOrdersActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedReadOrdersProp($gobj.sid, $pu.propUsage);
	}
}
    :   'ORDERS'
        gobj=formGroupObjectID
        ('TO' pu=propertyUsage)?
    ;

 filterActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
 @after {
 	if (inMainParseState()) {
 		$action = self.addScriptedFilterProp($gobj.sid, $expr.property, context);
 	}
 }
     :   'FILTER'
         gobj=formGroupObjectID
         ('FROM' expr=propertyExpression[context, actions, dynamic])?
     ;

readFiltersActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedReadFiltersProp($gobj.sid, $pu.propUsage);
	}
}
    :   'FILTERS'
        gobj=formGroupObjectID
        ('TO' pu=propertyUsage)?
    ;

 filterGroupActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
 @after {
 	if (inMainParseState()) {
 		$action = self.addScriptedFilterGroupProp($fg.sid, $expr.property, context);
 	}
 }

     :   'FILTERGROUP'
         fg=formFilterGroupID
         ('FROM' expr=propertyExpression[context, actions, dynamic])?
     ;

readFilterGroupsActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedReadFilterGroupsProp($fg.sid, $pu.propUsage);
	}
}
    :   'FILTERGROUPS'
        fg=formFilterGroupID
        ('TO' pu=propertyUsage)?
    ;

 filterPropertyActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
 @init {
     PropertyDrawEntity propertyDraw = null;
 }
 @after {
 	if (inMainParseState()) {
 		$action = self.addScriptedFilterPropertyProp(propertyDraw, $expr.property, context);
 	}
 }

     :   'FILTER' 'PROPERTY'
         fp=formPropertyID { propertyDraw = $fp.propertyDraw; if (inMainParseState()) self.checkUserFilter($fp.form, propertyDraw); }
         ('FROM' expr=propertyExpression[context, actions, dynamic])?
     ;

readFiltersPropertyActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
 @init {
     PropertyDrawEntity propertyDraw = null;
 }
@after {
	if (inMainParseState()) {
		$action = self.addScriptedReadFiltersPropertyProp(propertyDraw, $pu.propUsage);
	}
}
    :   'FILTERS' 'PROPERTY'
        fp=formPropertyID { propertyDraw = $fp.propertyDraw; if (inMainParseState()) self.checkUserFilter($fp.form, propertyDraw); }
        ('TO' pu=propertyUsage)?
    ;


changeClassActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	LPWithParams condition = null;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedChangeClassAProp(context.size(), newContext, $param.property, $className.sid, condition, point);
	}
}
	:	'CHANGECLASS' param=propertyExpression[newContext, actions, true] 'TO' className=classId
		('WHERE' pe=propertyExpression[newContext, actions, false] { condition = $pe.property; })?
	;

deleteActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	LPWithParams condition = null;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedDeleteAProp(context.size(), newContext, $param.property, condition, point);
	}
}
	:	'DELETE' param=propertyExpression[newContext, actions, true]
		('WHERE' pe=propertyExpression[newContext, actions, false] { condition = $pe.property; })?
	;  

evalActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	boolean isAction = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedEvalAction($expr.property, $exprList.props, context, isAction);
	}
}
	:	'EVAL' ('ACTION' { isAction = true; })? expr=propertyExpression[context, actions, dynamic] ('PARAMS' exprList=propertyExpressionList[context, actions, dynamic])?
	;

requestActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedRequestAProp($aDB.action, $dDB.action, $eDB.action);
	}
}
	:	'REQUEST' aDB=keepContextFlowActionDefinitionBody[context, dynamic] 'DO' dDB=keepContextFlowActionDefinitionBody[context, dynamic]
	    ('ELSE' eDB=keepContextFlowActionDefinitionBody[context, dynamic])?
	;

inputActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	boolean assign = false;
	boolean multipleInput = false;
	boolean constraintFilter = false;
	DebugInfo.DebugPoint assignDebugPoint = null;

    NamedPropertyUsage outProp = null;
    LPWithParams changeProp = null;
    LAPWithParams listProp = null;
    LPWithParams whereProp = null;

    List<String> actionImages = new ArrayList<>();
    List<String> keyPresses = new ArrayList<>();
    List<List<QuickAccess>> quickAccesses = new ArrayList<>();
    List<LAWithParams> contextActions = new ArrayList<>();
    String customEditorFunction = null;
    List<TypedParameter> doContext = newContext;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedInputAProp($in.valueClass, $in.initValue, outProp, $dDB.action, $dDB.elseAction, context, doContext, multipleInput,
		 assign, constraintFilter, changeProp, listProp, whereProp, actionImages, keyPresses, quickAccesses, contextActions, assignDebugPoint,
		 $fs.result, customEditorFunction);
	}
}
	:	'INPUT' ('MULTI' { multipleInput = true; })?
	    in=mappedInput[newContext, actions]
        ( { assignDebugPoint = getCurrentDebugPoint(); }// copy paste of 'CHANGE' in formActionProps
            'CHANGE' { assign = true; constraintFilter = true; }
            (EQ consExpr=propertyExpression[context, actions, false])? { changeProp = $consExpr.property; }
            ('NOCONSTRAINTFILTER' { constraintFilter = false; } )?
            ('NOCHANGE' { assign = false; assignDebugPoint = null; } )?
        )?
        {
            List<TypedParameter> newListContext;
            boolean listDynamic;
            if($in.valueClass instanceof DataClass) {
                newListContext = new ArrayList<TypedParameter>(context);
                listDynamic = true;
            } else {
                newListContext = newContext;
                listDynamic = false;
            }
            // it's tricky here, we need row before input values (IMPORT does the same way), but we can't add it in MULTI because we need newListContext / newActionsContext without this row
            if(multipleInput && inMainParseState()) {
                doContext = new ArrayList<TypedParameter>(context);
                self.getParamIndex(self.new TypedParameter("INTEGER", "row"), doContext, true, insideRecursion);
                doContext.addAll(newContext.subList(context.size(), newContext.size()));
            }

            List<TypedParameter> newActionsContext = new ArrayList<TypedParameter>(newContext);
        }
        ('CUSTOM' editFun=stringLiteral {customEditorFunction = $editFun.val;})?
	    ('LIST'
	        (
	            listExpr=propertyExpression[newListContext, actions, listDynamic] {
                    listProp = $listExpr.property;
                    if(!listDynamic && inMainParseState()) {
                        self.getChecks().checkObjectList($listExpr.property, newListContext, newListContext.size() - 1);
                        newActionsContext.set(newActionsContext.size() - 1, self.new TypedParameter((DataClass)$listExpr.property.getLP().property.getType(), newActionsContext.get(newContext.size() - 1).paramName));
                    }
                }
                |
                actDB=listActionDefinitionBody[newActionsContext, false] {
                    // assert listDynamic
                    listProp = $actDB.action;
                }
            )
        )?
        ('WHERE' whereExpr=propertyExpression[newListContext, actions, false] { // no need to use dynamic context, because params should be either on global context or declared in LIST
            whereProp = $whereExpr.property;
            if(inMainParseState())
                self.getChecks().checkInputWhere(whereProp, listProp, newListContext, context.size(), listDynamic);
        })?
        (acts = contextActions[newActionsContext] { actionImages = $acts.actionImages; keyPresses = $acts.keyPresses; quickAccesses = $acts.quickAccesses; contextActions = $acts.actions; })?
        fs=formSessionScopeClause?
		('TO' pUsage=propertyUsage { outProp = $pUsage.propUsage; } )?
        dDB=doInputBody[context, doContext]
	;

contextActions[List<TypedParameter> context] returns [List<String> actionImages = new ArrayList<>(), List<String> keyPresses = new ArrayList<>(), List<List<QuickAccess>> quickAccesses = new ArrayList<>(), List<LAWithParams> actions = new ArrayList<>()]
	:
	'ACTIONS' act = contextAction[context] { $actionImages.add($act.actionImage); $keyPresses.add($act.keyPress); $quickAccesses.add($act.quickAccess); $actions.add($act.action); }
	(',' nextAct = contextAction[context] { $actionImages.add($nextAct.actionImage); $keyPresses.add($nextAct.keyPress); $quickAccesses.add($nextAct.quickAccess); $actions.add($nextAct.action); })*
	;

contextAction[List<TypedParameter> context] returns [String actionImage, String keyPress = "", List<QuickAccess> quickAccess = new ArrayList<>(), LAWithParams action]
	:
	image=stringLiteral { $actionImage = $image.val; } ('KEYPRESS' kp=stringLiteral { $keyPress = $kp.val; })?
	          ('TOOLBAR' (quickAccess { $quickAccess.add(new QuickAccess($quickAccess.mode, $quickAccess.hover)); })*)? actDB=listActionDefinitionBody[context, false] { $action = $actDB.action; }
	;

quickAccess returns [QuickAccessMode mode, Boolean hover = false]
	:
	('ALL' { $mode = QuickAccessMode.ALL; } | 'SELECTED' { $mode = QuickAccessMode.SELECTED; } | 'FOCUSED' { $mode = QuickAccessMode.FOCUSED; }) ('HOVER' { $hover = true; })?
	;

mappedInput[List<TypedParameter> context, ActionStatementContext actions] returns [ValueClass valueClass, LPWithParams initValue = null]
@init {
    String varName = "object"; // for INPUT =f() CHANGE and INPUT LONG;
}
@after {
	if (inMainParseState()) {
		$valueClass = self.getInputValueClass(varName, context, $pe.id != null ? $pe.id.name : $ptype.text, $pe.property, insideRecursion);
		if($pe.id == null)
    		$initValue = $pe.property;
	}
}
    :    
    (
        (varID=ID EQ { varName = $varID.text; } )?
        ptype=primitiveType
    )
    |	
    ( 
        (varID=ID { varName = $varID.text; } )?
        EQ pe=propertyExpressionOrCompoundID[context, actions]
    )
;

activeFormActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedActiveFormAProp($name.sid);
	}
}
	:	'ACTIVE' 'FORM' name=compoundID
	;

activateActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    FormAddress address = null;
    ComponentView component = null;
    PropertyDrawEntity propertyDraw = null;
}
@after {
	if (inMainParseState()) {
	    if(address != null)
	        $action = self.addScriptedActivateFormAProp(address);
	    else if(component != null)
		    $action = self.addScriptedActivateAProp(component);
        else
            $action = self.addScriptedFocusAction(propertyDraw);
	}
}
	:	'ACTIVATE'
		(	'FORM' fa=formAddress { address = $fa.address; }
		|	'TAB' fc = formComponentID { component = $fc.component; }
		|   'PROPERTY' fp = formPropertyID { propertyDraw = $fp.propertyDraw; }
		)
	;

closeFormActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    FormAddress address = null;
}
@after {
	if (inMainParseState()) {
        $action = self.addScriptedCloseFormAProp(address);
	}
}
	:	'CLOSE' 'FORM' fa=formAddress { address = $fa.address; }
	;

// which open form the statement means: ['label' =] [form] [WINDOW window], at least one part. The bare 'label' is the
// spelling CLOSE FORM shipped with. An omitted part does not narrow: CLOSE FORM orders closes every instance of the
// form whatever its label, and 'label' alone reaches that label in any form and any window
formAddress returns [FormAddress address]
@init {
    String formId = null;
    String formName = null;
    String windowName = null;
}
@after {
    if (inMainParseState())
        $address = self.getFormAddress(formId, formName, windowName);
}
	:	(	lbl=stringLiteral '=' fName=compoundID { formId = $lbl.val; formName = $fName.sid; }
		|	fName2=compoundID { formName = $fName2.sid; }
		|	lbl2=stringLiteralNoID { formId = $lbl2.val; }
		)?
		('WINDOW' wid=compoundID { windowName = $wid.sid; })?
	;

expandCollapseActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    ComponentView component = null;
    boolean collapse = true;
}
@after {
	if (inMainParseState()) {
		 $action = self.addScriptedCollapseExpandAProp(component, collapse);
	}
}
	:	(	'COLLAPSE'
		|	'EXPAND' { collapse = false; }
		)
		'CONTAINER'
		fc = formComponentID { component = $fc.component; }
	;

screenShotActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    boolean html = false;
    boolean formRender = false;
    String containerSID = null;
    NamedPropertyUsage targetProp = null;
}
@after {
	if (inMainParseState()) {
		 $action = self.addScriptedScreenShotAProp(html, formRender, containerSID, targetProp);
	}
}
	:	'SCREENSHOT'
		('HTML' { html = true; })?
		(	'FORM' { formRender = true; }
		|	cSID = ID { containerSID = $cSID.text; }
		)?
		('TO' pUsage = propertyUsage { targetProp = $pUsage.propUsage; })?
	;

listActionDefinitionBody[List<TypedParameter> context, boolean dynamic] returns [LAWithParams action]
@init {
	List<LAWithParams> props = new ArrayList<>();
	List<LP> localProps = new ArrayList<>();
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedListAProp(props, localProps);
	}
}
	:	'{'
			(	(aDB=keepContextFlowActionDefinitionBody[context, dynamic] { props.add($aDB.action); })
			|	def=localDataPropertyDefinition ';' { if (inMainParseState()) localProps.addAll($def.properties); }
			)*
		'}'
	;

nestedPropertiesSelector returns[boolean all = false, List<NamedPropertyUsage> props = new ArrayList<>(), boolean classes = false]
    :   'NESTED'
            (   'LOCAL' { $all = true; }
            |   (
            	'(' list=nonEmptyPropertyUsageList { $props = $list.propUsages; } ')'
            	)
            )?
            ('CLASSES' { $classes = true; })?
    ;
	
localDataPropertyDefinition returns [List<LP<?>> properties]
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		$properties = self.addLocalDataProperty($propNames.ids, $returnClass.sid, $paramClasses.ids, $nlm.nestedType, point);
	}
}
	:	'LOCAL'
		nlm = nestedLocalModifier
		propNames=nonEmptyIdList
		EQ returnClass=classId
		'('
			paramClasses=classIdList
		')'
	;

changeOrExecActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action, boolean isKeepContext = false]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context); 
	LPWithParams condition = null;
	boolean isChange = false;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
	    if(isChange)
    		$action = self.addScriptedChangePropertyAProp(context, $propUsage.propUsage, $params.props, $expr.property, condition, newContext, point);
        else {
            if(!dynamic)
                self.checkNoExtendContext(context.size(), newContext);
			$action = self.addScriptedJoinAProp($propUsage.propUsage, $to.propUsage, $params.props, context);
			$isKeepContext = true;
        }
	}
}
	:	('CHANGE' | 'EXEC')?
		propUsage=propertyUsage
		'(' params=propertyExpressionList[newContext, actions, true] ')'
		(('<-' { isChange = true; }
		expr=propertyExpression[newContext, actions, false] //no need to use dynamic context, because params should be either on global context or used in the left side
		('WHERE'
		whereExpr=propertyExpression[newContext, actions, false] { condition = $whereExpr.property; })?)
		| ('TO' to=propertyUsage)?)
	;

recalculateActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	LPWithParams condition = null;
	Boolean classes = null;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedRecalculatePropertyAProp(context, $propUsage.propUsage, $params.props, condition, classes, newContext);
	}
}
	:	'RECALCULATE'
	    ('CLASSES' { classes = true; } | 'NOCLASSES' { classes = false; } )?
		propUsage=propertyUsage
		'(' params=propertyExpressionList[newContext, actions, true] ')'
		('WHERE'
		whereExpr=propertyExpression[newContext, actions, false] { condition = $whereExpr.property; })?
	;

tryActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedTryAProp($tryADB.action, $catchADB.action, $finallyADB.action);
	}
}
	:	'TRY' tryADB=keepContextFlowActionDefinitionBody[context, dynamic]
	    ( 'CATCH' catchADB=keepContextFlowActionDefinitionBody[context, dynamic] )?
		( 'FINALLY' finallyADB=keepContextFlowActionDefinitionBody[context, dynamic] )?
	;

ifActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@after {
	if (inMainParseState()) {
		$action = self.addScriptedIfAProp($expr.property, $thenADB.action, $elseADB.action);
	}
}
	:	'IF' expr=propertyExpression[context, actions, dynamic]
		'THEN' thenADB=keepContextFlowActionDefinitionBody[context, dynamic]
		('ELSE' elseADB=keepContextFlowActionDefinitionBody[context, dynamic])?
	;

caseActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	List<LPWithParams> whenProps = new ArrayList<>();
	List<LAWithParams> thenActions = new ArrayList<>();
	LAWithParams elseAction = null;
	boolean isExclusive = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedCaseAProp(whenProps, thenActions, elseAction, isExclusive);
	}
}
	:	'CASE' (opt=exclusiveOverrideOption { isExclusive = $opt.isExclusive; })?
			( branch=actionCaseBranchBody[context, actions, dynamic] { whenProps.add($branch.whenProperty); thenActions.add($branch.thenAction); } )+
			('ELSE' elseAct=keepContextFlowActionDefinitionBody[context, dynamic] { elseAction = $elseAct.action; })?
	;

actionCaseBranchBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams whenProperty, LAWithParams thenAction]
	:	'WHEN' whenExpr=propertyExpression[context, actions, dynamic] { $whenProperty = $whenExpr.property; }
		'THEN' thenAct=keepContextFlowActionDefinitionBody[context, dynamic] { $thenAction = $thenAct.action; }
	;

applyActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	boolean single = false;
	List<NamedPropertyUsage> keepSessionProps = Collections.emptyList();
	boolean keepAllSessionProps = false;
	boolean serializable = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedApplyAProp($applyADB.action, single, keepSessionProps, keepAllSessionProps, serializable);
	}
}
	:	'APPLY'
        (mps=nestedPropertiesSelector { keepAllSessionProps = $mps.all; keepSessionProps = $mps.props; })?
        ('SINGLE' { single = true; })?
        ('SERIALIZABLE' { serializable = true; })?
        applyADB=keepContextFlowActionDefinitionBody[context, dynamic]
	;

cancelActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	List<NamedPropertyUsage> keepSessionProps = Collections.emptyList();
	boolean keepAllSessionProps = false;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedCancelAProp(keepSessionProps, keepAllSessionProps);
	}
}
	:	'CANCEL'
        (mps=nestedPropertiesSelector { keepAllSessionProps = $mps.all; keepSessionProps = $mps.props; })?
	;

multiActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
	boolean isExclusive = true;
}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedMultiAProp($actList.actions, isExclusive);
	}
}
	:	'MULTI' (opt=exclusiveOverrideOption { isExclusive = $opt.isExclusive; })?
		actList=nonEmptyActionPDBList[context, dynamic]
	;

forAddObjClause[List<TypedParameter> context] returns [Integer paramCnt, String className, Boolean autoset = false]
@init {
	String varName = "added";
}
@after {
	if (inMainParseState()) {
		$paramCnt = self.getParamIndex(self.new TypedParameter($className, varName), context, true, insideRecursion);
	}
}
	:	'NEW'
		(varID=ID EQ {varName = $varID.text;})?
		addClass=classId { $className = $addClass.sid; }
        ('AUTOSET' { $autoset = true; } )?
	;

forActionDefinitionBody[List<TypedParameter> context, ActionStatementContext actions] returns [LAWithParams action]
@init {
	boolean recursive = false;
	boolean descending = false;
	List<TypedParameter> newContext = new ArrayList<TypedParameter>(context);
	List<LPWithParams> orders = new ArrayList<>();
	Inline inline = null;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();

}
@after {
	if (inMainParseState()) {
		$action = self.addScriptedForAProp(context, newContext, $expr.property, orders, $to.result, $actDB.action, $elseActDB.action, $addObj.paramCnt, $addObj.className, $addObj.autoset, recursive, descending, $in.noInline, $in.forceInline, point);
	}	
}
	:	(	'FOR'
		| 	'WHILE' { recursive = true; }
		)
		expr=propertyExpression[newContext, actions, true]
		(order = orderLiteral { descending = $order.descending; }
			ordExprs=nonEmptyPropertyExpressionList[newContext, actions, true] { orders = $ordExprs.props; }
		)?
		(to = topOffset[context, actions, false])?
		in = inlineStatement[newContext]
		(addObj=forAddObjClause[newContext])?
		'DO' actDB=modifyContextFlowActionDefinitionBody[context, newContext, false]
		( {!recursive}?=> 'ELSE' elseActDB=keepContextFlowActionDefinitionBody[context, false])?
	;

terminalFlowActionDefinitionBody returns [LAWithParams action]
@init {
	ChangeFlowActionType type = null;
}
@after {
	if (inMainParseState()) {
		$action = self.getTerminalFlowAction(type);
	}
}
	:	'BREAK' { type = ChangeFlowActionType.BREAK; }
	|   'CONTINUE' { type = ChangeFlowActionType.CONTINUE; }
	|	'RETURN' { type = ChangeFlowActionType.RETURN; }
	;


////////////////////////////////////////////////////////////////////////////////
/////////////////////////////OVERRIDE STATEMENT/////////////////////////////////
////////////////////////////////////////////////////////////////////////////////

overrideWhenExpression[List<TypedParameter> context] returns [LPWithParams property]
    :   exprOrCIPD=propertyExpressionFull[context] { $property = $exprOrCIPD.property; }
;

overridePropertyStatement
scope {
	String topName;
}
@init {
	List<TypedParameter> context = new ArrayList<>();
	LPWithParams when = null;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
        self.addImplementationToAbstractProp($prop.propUsage, $list.params, $expr.property, when, point, $text);
	}
}
	:	prop=propertyUsage 
	{
		$overridePropertyStatement::topName = $prop.name;
	}
		'(' list=typedParameterList ')' { context = $list.params; }
        '+='
        (
            'WHEN' whenExpr=overrideWhenExpression[context] 'THEN' { when = $whenExpr.property; }
            expr=propertyExpression[context, null, false]
        |
            expr=propertyExpressionFull[context] // for abstract VALUE will also support patch / explicit classes params (because param classes are also explicitly set in property definition, for WHEN will keep as it is)
        )
        ';'
	;

overrideActionStatement
scope {
	String topName;
}
@init {
	List<TypedParameter> context = new ArrayList<>();
	LPWithParams when = null;

	boolean optimisticAsync = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
        self.addImplementationToAbstractAction($prop.propUsage, $list.params, $actionDB.action, when, optimisticAsync, point, $text);
	}
}
	:	'ACTION'?
	    prop=propertyUsage
	{
		$overrideActionStatement::topName = $prop.name;
	}
		'(' list=typedParameterList ')' { context = $list.params; }
        '+'
        ('WHEN' whenExpr=overrideWhenExpression[context] 'THEN' { when = $whenExpr.property; })?
        actionDB=listTopContextDependentActionDefinitionBody[context, false, when == null] // for abstract LIST will also support patch / explicit classes params (because param classes are also explicitly set in property definition, for WHEN will keep as it is)
        ('OPTIMISTICASYNC' { optimisticAsync = true; } )?
	;

////////////////////////////////////////////////////////////////////////////////
//////////////////////////////// CONSTRAINT STATEMENT //////////////////////////
////////////////////////////////////////////////////////////////////////////////

constraintStatement 
@init {
    List<TypedParameter> context = new ArrayList<>();
	boolean checked = false;
	LP<?> property = null;
	List<NamedPropertyUsage> propUsages = null;
	List<LPWithParams> properties = new ArrayList<>();
	DebugInfo.DebugPoint debugPoint = getEventDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedConstraint(property, context, $et.event, checked, propUsages, $message.property.getLP(), properties, debugPoint, $text);
	}
}
	:	'CONSTRAINT'
		et=baseEventPE
		{
			if (inMainParseState()) {
				self.setPrevScope($et.event);
			}
		}
		expr=propertyExpression[context, null, true] { if (inMainParseState()) property = self.checkSingleParam($expr.property).getLP(); }
		('CHECKED' { checked = true; }
			('BY' list=nonEmptyPropertyUsageList { propUsages = $list.propUsages; })?
		)?
		'MESSAGE' message=propertyExpression[new ArrayList<TypedParameter>(), null, false]
		{
			if (inMainParseState()) {
				self.dropPrevScope($et.event);
			}
		}
		('PROPERTIES' propExprs=nonEmptyPropertyExpressionList[context, null, false] { properties = $propExprs.props; })?
		';'
	;


////////////////////////////////////////////////////////////////////////////////
///////////////////////////////// FOLLOWS STATEMENT ////////////////////////////
////////////////////////////////////////////////////////////////////////////////

followsStatement
@init {
	List<TypedParameter> context;
	NamedPropertyUsage mainProp;
	Event event = Event.APPLY;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedFollows(mainProp, context, $fcl.pfollows, $fcl.prop, $fcl.event, $fcl.debug, point, $text);
	}
}
	:	prop=mappedProperty { mainProp = $prop.propUsage; context = $prop.mapping; }
		'=>'
		fcl=followsClause[context] 
		';'
;
	
followsClause[List<TypedParameter> context] returns [LPWithParams prop, Event event = Event.APPLY, DebugInfo.DebugPoint debug, List<PropertyFollowsDebug> pfollows = new ArrayList<>()] 
@init {
    $debug = getEventDebugPoint();
}
    :	
        et=baseEventPE { $event = $et.event; }
        {
            if (inMainParseState()) {
                self.setPrevScope($et.event);
            }
        }
        expr = propertyExpression[context, null, false]
		('RESOLVE'
			('LEFT' {$pfollows.add(new PropertyFollowsDebug(null, true, false, getEventDebugPoint(), null));})?
			('RIGHT' {$pfollows.add(new PropertyFollowsDebug(null, false, false, getEventDebugPoint(), null));})?
		)? { $prop = $expr.property; }
        {
            if (inMainParseState()) {
                self.dropPrevScope($et.event);
            }
        }
;

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// WRITE STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////

writeWhenStatement
@init {
    boolean action = false;
    DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedWriteWhen($mainProp.propUsage, $mainProp.mapping, $valueExpr.property, $whenExpr.property, action, point, $text);
	}
}
	:	mainProp=mappedProperty
		'<-'
		{
			if (inMainParseState()) {
				self.setPrevScope(ChangeEvent.scope);
			}
		}
		valueExpr=propertyExpression[$mainProp.mapping, null, false]
		'WHEN'
		('DO' { action = true; })? // DO - undocumented syntax
		whenExpr=propertyExpression[$mainProp.mapping, null, false]
		{
			if (inMainParseState()) {
				self.dropPrevScope(ChangeEvent.scope);
			}
		}
		';'
	;

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// EVENT STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////

eventStatement
@init {
	List<TypedParameter> context = new ArrayList<>();
	List<LPWithParams> orderProps = new ArrayList<>();
	boolean descending = false;
	DebugInfo.DebugPoint debug = getEventDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedWhen($whenExpr.property, context, $action.action, orderProps, descending, $et.event, $in.noInline, $in.forceInline, debug, null, $text);
	} 
}
	:	'WHEN'
		et=baseEventPE
		{
			if (inMainParseState()) {
				self.setPrevScope($et.event);
			}
		}
		whenExpr=propertyExpression[context, null, true]
		(	order = orderLiteral { descending = $order.descending; }
			orderList=nonEmptyPropertyExpressionList[context, null, false] { orderProps.addAll($orderList.props); }
		)?
		in=inlineStatement[context]
		'DO'
		action=endDeclTopContextDependentActionDefinitionBody[context]
		{
			if (inMainParseState()) {
				self.dropPrevScope($et.event);
			}
		}
	;

////////////////////////////////////////////////////////////////////////////////
//////////////////////////// GLOBAL EVENT STATEMENT ////////////////////////////
////////////////////////////////////////////////////////////////////////////////

globalEventStatement
@init {
	boolean single = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedGlobalEvent($action.action, $et.event, single, point, $text);
	}
}
	:	'ON' 
		et=baseEventNotPE
		{
			if (inMainParseState()) {
				self.setPrevScope($et.event);
			}
		}
		('SINGLE' { single = true; })?
		action=endDeclTopContextDependentActionDefinitionBody[new ArrayList<TypedParameter>()]
		{
			if (inMainParseState()) {
				self.dropPrevScope($et.event);
			}
		}
	;

baseEventNotPE returns [Event event]
@init {
	SystemEvent baseEvent = SystemEvent.APPLY;
	List<String> ids = null;
	List<ActionOrPropertyUsage> puAfters = null;
}
@after {
	if (inMainParseState()) {
		$event = self.createScriptedEvent($name.text, baseEvent, ids, puAfters);
	}
}
	:
	    (name=ID)?
	    ('GLOBAL' { baseEvent = SystemEvent.APPLY; } | 'LOCAL' { baseEvent = SystemEvent.SESSION; })?
		('FORMS' (neIdList=nonEmptyCompoundIdList { ids = $neIdList.ids; }) )?
		(('GOAFTER' | 'AFTER') (nePropList=nonEmptyActionOrPropertyUsageList { puAfters = $nePropList.propUsages; }) )?
	;

baseEventPE returns [Event event]
@init {
	SystemEvent baseEvent = SystemEvent.APPLY;
	List<String> ids = null;
	List<ActionOrPropertyUsage> puAfters = null;
}
@after {
	if (inMainParseState()) {
		$event = self.createScriptedEvent($name.text, baseEvent, ids, puAfters);
	}
}
	:	('GLOBAL' { baseEvent = SystemEvent.APPLY; } | 'LOCAL' { baseEvent = SystemEvent.SESSION; })?
		('FORMS' (neIdList=nonEmptyCompoundIdList { ids = $neIdList.ids; }) )?
		(('GOAFTER' | 'AFTER') (nePropList=nonEmptyActionOrPropertyUsageList { puAfters = $nePropList.propUsages; }) )?
        ( { input.LA(1)==ID && input.LA(2)==EQ }?
          name=ID EQ
        )?
	;

showRecDepActionDefinitionBody [List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LAWithParams action]
@init {
    boolean showRec = false;
    boolean global = true;
}
@after {
	if (inMainParseState()) {
        $action = self.addScriptedShowRecDepAction($nePropList.propUsages, showRec, global);
	}
}
	:	(   'SHOWREC' { showRec = true; }
	        |
	        'SHOWDEP'
            ('GLOBAL' | 'LOCAL' { global = false; })?
        )
        (nePropList=nonEmptyActionOrPropertyUsageList)?
	;

inlineStatement[List<TypedParameter> context] returns [List<LPWithParams> noInline = new ArrayList<>(), boolean forceInline = false]
	:   ('NOINLINE' { $noInline = null; } ( '(' params=singleParameterList[context, false] { $noInline = $params.props; } ')' )? )?
	    ('INLINE' { $forceInline = true; })?
	;

////////////////////////////////////////////////////////////////////////////////
//////////////////////////////// ASPECT STATEMENT //////////////////////////////
////////////////////////////////////////////////////////////////////////////////

aspectStatement
@init {
	boolean before = true;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedAspect($mainProp.propUsage, $mainProp.mapping, $action.action, before, point, $text);
	}
}
	:	(	'BEFORE' 
		| 	'AFTER' { before = false; }
		)
		mainProp=mappedProperty
		'DO' action=endDeclTopContextDependentActionDefinitionBody[$mainProp.mapping]
	;


////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// TABLE STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////

tableStatement 
@init {
	boolean isFull = false;
	boolean isNoDefault = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMetaClassTableParseState()) {
		self.addScriptedTable($name.text, $dbName.val, $list.ids, isFull, isNoDefault, point, $text);
	}
}
	:	'TABLE' name=ID (dbName = stringLiteral)? '(' list=classIdList ')' ('FULL' {isFull = true;} | 'NODEFAULT' { isNoDefault = true; } )? ';';

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// INDEX STATEMENT /////////////////////////////
////////////////////////////////////////////////////////////////////////////////

mappedPropertyOrSimpleParam[List<TypedParameter> context] returns [LPWithParams property]
    :   (   toProp=propertyUsage '(' params=singleParameterList[context, true] ')' { if(inMainParseState()) { $property = self.findIndexProp($toProp.propUsage, $params.props, context); } }
        |   param=singleParameter[context, true] { $property = $param.property; }
        )
;

nonEmptyMappedPropertyOrSimpleParamList[List<TypedParameter> context] returns [List<LPWithParams> props]
@init {
	$props = new ArrayList<>();
}
	:	first=mappedPropertyOrSimpleParam[context] { $props.add($first.property); }
		(',' next=mappedPropertyOrSimpleParam[context] { $props.add($next.property); })*
	;

indexStatement
@init {
	List<TypedParameter> context = new ArrayList<>();
	IndexType indexType = IndexType.DEFAULT;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedIndex($dbName.val, context, $list.props, indexType, point, $text);
	}	
}
	:	'INDEX' (dbName=stringLiteralNoID)? ('LIKE' { indexType = IndexType.LIKE; } | 'MATCH' { indexType = IndexType.MATCH; })? list=nonEmptyMappedPropertyOrSimpleParamList[context] ';'
	;


////////////////////////////////////////////////////////////////////////////////
/////////////////////////////// WINDOW STATEMENT ////////////////////////////
////////////////////////////////////////////////////////////////////////////////

windowStatement
	:	windowCreateStatement
	|	windowExtendStatement
	|	windowHideStatement
	;

windowCreateStatement
@init {
	boolean isNative = false;
	boolean isForms = false;
	boolean single = false;
	Integer closeDelay = null;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedWindow(isNative, isForms, single, closeDelay, $name.name, $name.caption, $opts.options, point, $text);
	}
}
    // FORMS: the window holds forms opened into it with SHOW ... WINDOW <window>, and draws one at a time unless
    // it is TABBED - which is one window in an application, so it is the one that says so
	:	'WINDOW' name=simpleNameWithCaption ('NATIVE' { isNative = true; } | 'FORMS' { isForms = true; single = true; } (fk=formsKind { single = !$fk.tabbed; })? (fc=formsClose { closeDelay = $fc.delay; })?)? opts=windowOptions  ';'
	;

// how a FORMS window draws what is opened into it: a tab per form, or one at a time
formsKind returns [boolean tabbed]
	:	'TABBED' { $tabbed = true; }
	|	'NOTABBED'
	;

// when the form a new one displaced is closed: at once, after that many seconds, or never. Only a window that draws
// one form at a time displaces anything, so this says nothing about a TABBED one
formsClose returns [int delay]
	:	'CLOSE' d=intLiteral { if(inMainParseState()) $delay = self.getFormCloseDelay($d.val); }
	|	'NOCLOSE' { $delay = FormsWindow.NOCLOSE; }
	;

windowExtendStatement
@init {
	Boolean single = null;
	Integer closeDelay = null;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
	:	'EXTEND' 'WINDOW' wid=compoundID
		(	cst=windowCustom ';'
			{
				if (inMainParseState()) {
					self.setWindowCustom($wid.sid, $cst.custom, $cst.property, point, $text);
				}
			}
		// how a window draws the forms opened into it is the other thing an EXTEND can turn over, and the only way
		// to say it about System.forms, which the platform declares and an application cannot. What it does not say
		// it does not change - a window told when to close displaced forms keeps the strip or the single form it had
		|	'FORMS' (fk=formsKind { single = !$fk.tabbed; } (fc=formsClose { closeDelay = $fc.delay; })? | fc2=formsClose { closeDelay = $fc2.delay; }) ';'
			{
				if (inMainParseState()) {
					self.setWindowFormsKind($wid.sid, single, closeDelay, point, $text);
				}
			}
		)
	;

windowCustom returns [String custom, LPWithParams property]
@init {
	List<TypedParameter> context = new ArrayList<>();
}
	:	'CUSTOM' cst=propertyExpressionOrLiteral[context, null] {
			if (inMainParseState()) {
				if($cst.literal != null && $cst.literal.value instanceof LocalizedString) {
					$custom = ((LocalizedString) $cst.literal.value).toString();
				} else {
					$property = $cst.property;
				}
			}
		}
	;

windowHideStatement
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
	:	'HIDE' 'WINDOW' wid=compoundID ';'
		{
			if (inMainParseState()) {
				self.hideWindow($wid.sid, point, $text);
			}
		}
	;

windowOptions returns [NavigatorWindowOptions options]
@init {
	$options = new NavigatorWindowOptions();
	List<TypedParameter> context = new ArrayList<>();
}
	:	(	'HIDETITLE' { $options.setDrawTitle(false); }
		|	'HIDESCROLLBARS' { $options.setDrawScrollBars(false); }
		|	'AUTOSIZE' { $options.setAutoSize(true); }
		|	o=orientation { $options.setOrientation($o.val); }
		|	dp=dockPosition { $options.setDockPosition($dp.val); }
		|	bp=borderPosition { $options.setBorderPosition($bp.val); }
		|	'HALIGN' '(' ha=flexAlignmentLiteral ')' { $options.setHAlign($ha.val); }
		|	'VALIGN' '(' va=flexAlignmentLiteral ')' { $options.setVAlign($va.val); }
		|	'TEXTHALIGN' '(' tha=flexAlignmentLiteral ')' { $options.setTextHAlign($tha.val); }
		|	'TEXTVALIGN' '(' tva=flexAlignmentLiteral ')' { $options.setTextVAlign($tva.val); }
        |	'CLASS' aclass=propertyExpressionOrLiteral[context, null] {
                if (inMainParseState()) {
                    if($aclass.literal != null && $aclass.literal.value instanceof LocalizedString) {
                        $options.elementClass = ((LocalizedString) $aclass.literal.value).toString();
                    } else {
                        $options.elementClassProperty = $aclass.property;
                    }
                }
            }
        |	cst=windowCustom {
                if (inMainParseState()) {
                    // one occurrence carries EITHER the literal or the property, and the two are a pair - so an
                    // occurrence overwrites only what it brought, the way the CLASS option above does
                    if($cst.custom != null) {
                        $options.custom = $cst.custom;
                    } else {
                        $options.customProperty = $cst.property;
                    }
                }
            }
		)*
	;

borderPosition returns [BorderPosition val]
	:	'LEFT'		{ $val = BorderPosition.LEFT; }
	|	'RIGHT'		{ $val = BorderPosition.RIGHT; }
	|	'TOP'		{ $val = BorderPosition.TOP; }
	|	'BOTTOM'	{ $val = BorderPosition.BOTTOM; }
	;

dockPosition returns [DockPosition val]
	:	'POSITION' '(' x=intLiteral ',' y=intLiteral ',' w=intLiteral ',' h=intLiteral ')' { $val = new DockPosition($x.val, $y.val, $w.val, $h.val); }
	;

orientation returns [Orientation val]
	:	'VERTICAL'		{ $val = Orientation.VERTICAL; }
	|	'HORIZONTAL'	{ $val = Orientation.HORIZONTAL; }
	;


////////////////////////////////////////////////////////////////////////////////
/////////////////////////////// NAVIGATOR STATEMENT ////////////////////////////
////////////////////////////////////////////////////////////////////////////////

navigatorStatement
@init {
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
		self.addScriptedNavigator(point, $text);
	}
}
	:	'NAVIGATOR'
		// what lays the navigator's windows out instead of the standard layout - said of the navigator as a whole, so
		// it is an option of the statement and not of an element
		(	cst=windowCustom
			{
				if (inMainParseState()) {
					self.setNavigatorCustom($cst.custom, $cst.property);
				}
			}
		)?
		navigatorElementStatementBody[self.getNavigator().getRoot()]
	;

navigatorElementStatementBody[NavigatorElement parentElement]
	:	'{'
			(	moveNavigatorElementStatement[parentElement]
			|	newNavigatorElementStatement[parentElement]
			|	editNavigatorElementStatement[parentElement]
			|	emptyStatement
			|   navigatorSchedulerStatement
			)*
		'}'
	|	emptyStatement
	;

moveNavigatorElementStatement[NavigatorElement parentElement]
	:	'MOVE' elem=navigatorElementSelector (caption=localizedStringLiteral)? opts=navigatorElementOptions
		{
			if (inMainParseState()) {
				self.setupNavigatorElement($elem.element, $caption.val, $parentElement, $opts.options, false);
			}
		}
		navigatorElementStatementBody[$elem.element]
	;

newNavigatorElementStatement[NavigatorElement parentElement]
@init {
	NavigatorElement newElement = null;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
	:	'NEW' b=navigatorElementDescription opts=navigatorElementOptions
		{
			if (inMainParseState()) {
				self.setupNavigatorElement($b.element, null, $parentElement, $opts.options, false);
				// what declares the element ends here : the elements inside it are declared each by its own NEW
				$b.element.setScriptInfo($text, point);
			}
		}
		navigatorElementStatementBody[$b.element]
	;

navigatorElementDescription returns [NavigatorElement element]
@init {
	boolean isAction = false;
}
@after {
	if (inMainParseState()) {
		$element = self.createScriptedNavigatorElement($name.text, $caption.val, $pu.propUsage, $formName.sid, isAction);
 	}	
}
	:	'FOLDER' name=ID (caption=localizedStringLiteral)?
	|	'FORM' ((name=ID)? (caption=localizedStringLiteral)? '=')? formName=compoundID
	|	('ACTION' { isAction = true; } )? ((name=ID)? (caption=localizedStringLiteral)? '=')? pu=propertyUsage
	;

navigatorElementOptions returns [NavigatorElementOptions options] 
@init {
	$options = new NavigatorElementOptions();
	List<TypedParameter> context = new ArrayList<>();
}
	:
	(	('WINDOW' wid=compoundID { $options.windowName = $wid.sid; } ('PARENT' { $options.parentWindow = true; })? )
	|	pos=navigatorElementRelativePosition { $options.location = $pos.location; }
	|	('IMAGE' (image=propertyExpressionOrLiteral[context, null])? {
	        if (inMainParseState()) {
	            if($image.literal != null && $image.literal.value instanceof LocalizedString) {
	                $options.imageOption = new ImageOption(((LocalizedString) $image.literal.value).toString());
	            } else if($image.property != null) {
	                $options.imageOption = new ImageOption($image.property);
	            } else
	                $options.imageOption = new ImageOption(true);
	        }
	    } | 'NOIMAGE' { $options.imageOption = new ImageOption(false); } )
	|	'CLASS' aclass = propertyExpressionOrLiteral[context, null] {
	        if (inMainParseState()) {
	            if($aclass.literal != null && $aclass.literal.value instanceof LocalizedString) {
	                $options.elementClass = ((LocalizedString) $aclass.literal.value).toString();
	            } else {
	                $options.elementClassProperty = $aclass.property;
	            }
	        }
	    }
	|   'HEADER' headerExpr = propertyExpression[context, null, false] { $options.headerProperty = $headerExpr.property; }
	|   'SHOWIF' showIfExpr = propertyExpression[context, null, false] { $options.showIfProperty = $showIfExpr.property; }
	|   'NOCUSTOM' { $options.custom = Custom.NOCUSTOM; }
	|   changeKey = changeKeyNavigatorElement { $options.setChangeKey($changeKey.changeKey, $changeKey.show); }
	|   changeMouse = changeMouseNavigatorElement { $options.setChangeMouse($changeMouse.changeMouse, $changeMouse.show); }
	)*
	;

changeKeyNavigatorElement returns [String changeKey, boolean show = false]
	:	'CHANGEKEY' key = stringLiteral {$changeKey = $key.val;}
		(	('SHOW' { $show = true; })
		|	('HIDE' { $show = false; })
		)?
	;

changeMouseNavigatorElement returns [String changeMouse, boolean show = false]
	:	'CHANGEMOUSE' key = stringLiteral {$changeMouse = $key.val;}
		(	('SHOW' { $show = true; })
		|	('HIDE' { $show = false; })
		)?
	;

editNavigatorElementStatement[NavigatorElement parentElement]
	:	elem=navigatorElementSelector (caption=localizedStringLiteral)? opts=navigatorElementOptions
		{
			if (inMainParseState()) {
				self.setupNavigatorElement($elem.element, $caption.val, $parentElement, $opts.options, true);
			}
		}
		navigatorElementStatementBody[$elem.element]
	;
	
navigatorElementSelector returns [NavigatorElement element]
	:	cid=compoundID
		{
			if (inMainParseState()) {
				$element = self.findNavigatorElement($cid.sid);
			}
		}
	;

navigatorSchedulerStatement
@after {
	if (inMainParseState()) {
	    self.addNavigatorScheduler($action.action.getLP(), new NavigatorScheduler($schedule.period, $schedule.fixed));
	}
}
	:
		schedule = scheduleEventDeclaration action=keepContextFlowActionDefinitionBody[new ArrayList<>(), false]
	;

////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// DESIGN STATEMENT ////////////////////////////
////////////////////////////////////////////////////////////////////////////////

designStatement
scope {
	ScriptingFormView design;
}
@init {
	ScriptingFormView formView = null;
	boolean applyDefault = false;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();
}
@after {
	if (inMainParseState()) {
	    self.addScriptedExtend(formView.getView().entity, point, $text);
	}
}
	:	header=designHeader	{ $designStatement::design = formView = $header.view; }
		componentStatementBody[formView == null ? null : formView.getMainContainer()]
	;

designHeader returns [ScriptingFormView view]
@init {
	boolean customDesign = false;
	LocalizedString caption = null;
}
@after {
	if (inMainParseState()) {
		$view = self.getFormDesign($cid.sid, caption, customDesign);
	}
}
	:	'DESIGN' cid=compoundID (s=localizedStringLiteral { caption = $s.val; })? ('CUSTOM' { customDesign = true; })?
	;

componentStatementBody [ComponentView parentComponent]
	:	'{'
		(	setObjectPropertyStatement[parentComponent]
		|	setupComponentStatement
		|	newComponentStatement[parentComponent]
		|	moveComponentStatement[parentComponent]
		|	removeComponentStatement
		|	emptyStatement
		)*
		'}'
	|	emptyStatement
	;

setupComponentStatement
	:	comp=componentSelector componentStatementBody[$comp.component]
	;

newComponentStatement[ComponentView parentComponent]
@init {
	ComponentView newComp = null;
}
	:	'NEW' cid=ID (insPosition=componentRelativePosition)?
		{
			if (inMainParseState()) {
				newComp = $designStatement::design.createNewComponent($cid.text, parentComponent, $insPosition.location, self.getVersion(), getCurrentDebugPoint());
			}
		}
		componentStatementBody[newComp]
	;
	
moveComponentStatement[ComponentView parentComponent]
@init {
	ComponentView insComp = null;
}
	:	'MOVE' insSelector=componentSelector { insComp = $insSelector.component; } (insPosition=componentRelativePosition)?
		{
			if (inMainParseState()) {
				$designStatement::design.moveComponent(insComp, parentComponent, $insPosition.location, self.getVersion());
			}
		}
		componentStatementBody[insComp]
	;

removeComponentStatement
	:	'REMOVE' compSelector=componentSelector ';'
		{
			if (inMainParseState()) {
				$designStatement::design.removeComponent($compSelector.component, self.getVersion());
			}
		}
	;

componentSelector returns [ComponentView component]
    :
        exc=formComponentSelector[$designStatement::design] { $component = $exc.component; }
    ;
    
// a component of the form a statement is on - DESIGN, the events of its containers; a reference to a form by its name
// finds it by formComponentIDSelector, written the same way. A property and its filter are found before their ')', for
// an error to point at the property
formComponentSelector[ScriptingFormView formView] returns [ComponentView component]
	:	'PARENT' '(' child=formComponentSelector[formView] ')'
		{
			if (inMainParseState()) {
				$component = formView.getParentContainer($child.component, self.getVersion());
			}
		}
	|	'PROPERTY' '(' prop=formPropertyDrawSelector
		{
			if (inMainParseState()) {
				$component = formView.getPropertyView($prop.sid, self.getVersion());
			}
		}
		')'
	|   'FILTER' '(' filter=formPropertyDrawSelector
		{
			if (inMainParseState()) {
				$component = formView.getFilterView($filter.sid, self.getVersion());
			}
		}
		')'
	|   exc=formContainersComponentSelector
	    {
			if (inMainParseState()) {
				$component = formView.getComponentBySID($exc.sid, self.getVersion());
			}
	    }
	|	mid=ID
		{
			if (inMainParseState()) {
				$component = formView.getComponentBySID($mid.text, self.getVersion());
			}
		}
	;

// a component of a form a reference names (formComponentID), found by the module
formComponentIDSelector[FormEntity form] returns [ComponentView component]
	:	'PARENT' '(' child=formComponentIDSelector[form] ')'
		{
			if (inMainParseState()) {
				$component = self.findParentContainer($child.component);
			}
		}
	|	'PROPERTY' '(' prop=formPropertyDrawSelector
		{
			if (inMainParseState()) {
				$component = self.findPropertyView(form, $prop.sid);
			}
		}
		')'
	|   'FILTER' '(' filter=formPropertyDrawSelector
		{
			if (inMainParseState()) {
				$component = self.findFilterView(form, $filter.sid);
			}
		}
		')'
	|   exc=formContainersComponentSelector
	    {
			if (inMainParseState()) {
				$component = self.findComponentBySID(form, $exc.sid);
			}
	    }
	|	mid=ID
		{
			if (inMainParseState()) {
				$component = self.findComponentBySID(form, $mid.text);
			}
		}
	;
formContainersComponentSelector returns [String sid]
    :   gt = groupObjectTreeComponentSelector { $sid = $gt.sid; }
    |   gs = componentSingleSelectorType { $sid = $gs.text; } ('(' 'FORM' go = ID ')' { $sid += "(FORM " + $go.text + ")"; })?
    |   'GROUP' '(' (   ',' ggo = groupObjectTreeSelector { $sid = "GROUP(," + $ggo.sid + ")"; }
                    |   ggr = compoundID ',' ggo = groupObjectTreeSelector { if(inMainParseState()) $sid = "GROUP(" + self.findGroup($ggr.sid).getCanonicalName() + "," + $ggo.sid + ")"; }
                    |   ggr = compoundID { if(inMainParseState()) $sid = "GROUP(" + self.findGroup($ggr.sid).getCanonicalName() + ")"; }
                    |   { $sid = "GROUP()"; }
                    ) ')'
    |   'FILTERGROUP' '(' gfg = ID ')' { $sid = "FILTERGROUP(" + $gfg.text + ")"; }
    ;

componentSingleSelectorType
    :
    	'BOX' | 'OBJECTS' | 'TOOLBARBOX' | 'TOOLBARLEFT' | 'TOOLBARRIGHT' | 'TOOLBAR' | 'POPUP' | 'PANEL'
    ;

groupObjectTreeSelector returns [String sid]
    :
           'TREE' tg = ID { $sid = "TREE " + $tg.text; }
        |   go = ID { $sid = $go.text; }
    ;

groupObjectTreeComponentSelector returns [String sid]
@init {
	String result = null;
}
    :
        ( cst=componentSingleSelectorType { result = $cst.text; } 
        |   gost=groupObjectTreeComponentSelectorType 
            { 
                result = $gost.text;
            })
        '(' gots = groupObjectTreeSelector ')'
        {
            $sid = result + "(" + $gots.sid + ")";
        }
    ;

groupObjectTreeComponentSelectorType
    :
        'TOOLBARSYSTEM' | 'FILTERGROUPS' | 'GRID' | 'FILTERBOX' | 'FILTERS' | 'FILTERCONTROLS' | 'ORDERS'
    ;

setObjectPropertyStatement[Object propertyReceiver] returns [String id, Object value]
	:	ID EQ componentPropertyValue ';'  {
            if(inMainParseState())
	            setObjectProperty($propertyReceiver, $ID.text, $componentPropertyValue.value, self.getVersion(), () -> getCurrentDebugPoint());
        }
	;

componentPropertyValue returns [Object value]
	:   dim=dimensionLiteral { $value = $dim.val; }
	|   {";".equals(input.LT(2).getText())}?=> b=booleanLiteral { $value = $b.val; }
	|   {";".equals(input.LT(2).getText())}?=> tb=tbooleanLiteral { $value = $tb.val; }
	|   alignment=flexAlignmentLiteral { $value = $alignment.val; }
	|   prop=designPropertyObject { $value = BaseUtils.nvl($prop.literal, $prop.property); }
	;


////////////////////////////////////////////////////////////////////////////////
////////////////////////////////// META STATEMENT //////////////////////////////
////////////////////////////////////////////////////////////////////////////////

metaCodeDeclarationStatement
@init {
	List<Pair<String, Boolean>> tokens;
	DebugInfo.DebugPoint point = getCurrentDebugPoint();

    ScriptParser.State oldState = null;
}
@after {
	if (inMetaClassTableParseState()) {
		self.addScriptedMetaCodeFragment($id.text, $list.ids, tokens, point);
	}
}
	
	:	'META' id=ID '(' list=idList ')'
        {
            self.getParser().enterMetaDeclState();
            oldState = parseState;
            parseState = ScriptParser.State.METADECL;
        }
        statements
        {
            tokens = self.getParser().leaveMetaDeclState();

            parseState = oldState;
        }
		'END'
	;


metaCodeStatement
@init {
	int lineNumberBefore = self.getParser().getCurrentParserLineNumber();
	ScriptParser.State oldState = null; 
	boolean enabledMeta = false;
	int lineNumberAfter;
	String call = null;
}
@after {
    if(!inMetaParseState()) // we don't want to run meta when we're in META declaration, or inside the @code generated by IDE
    	self.runMetaCode($id.sid, $list.ids, call, lineNumberBefore, lineNumberAfter, enabledMeta);
}
	:	'@' id=compoundID '(' list=metaCodeIdList ')' {
            lineNumberAfter = self.getParser().getCurrentParserLineNumber();
            call = input.toString($start, input.LT(-1)); // the call without the code an IDE generates for it
            }
		(
		{
		    enabledMeta = true;

            if(!inGenMetaParseState()) { // we want to skip generated statements, so grabbing only topmost rules
                self.getParser().grabMetaDeclCode();

                oldState = parseState;
                parseState = ScriptParser.State.GENMETA;
            }
		}
		'{'
		statements
		'}'
		{
            if(oldState != null)
                parseState = oldState;

            if(!inGenMetaParseState()) // we want to skip generated statements, so grabbing only topmost rules
                self.getParser().skipMetaDeclCode(); // we want to skip generated statements
		}
		)? // for intellij plugin
		';'	
	;


metaCodeIdList returns [List<String> ids]
@init {
	ids = new ArrayList<>();
}
	:	firstId=metaCodeId { ids.add($firstId.sid); }
		( ',' nextId=metaCodeId { ids.add($nextId.sid); })* 
	;


metaCodeId returns [String sid]
	:	id=compoundID 		{ $sid = $id.sid; }
	|	ptype=primitiveType	{ $sid = $ptype.text; } 
	|	lit=metaCodeLiteral { $sid = $lit.sid; }
	|	{ $sid = ""; }
	;

metaCodeLiteral returns [String sid]
	:	slit=metaCodeStringLiteral { $sid = $slit.val; }
	|	lit=metaCodeNonStringLiteral { $sid = $lit.text; }
	;

metaCodeStringLiteral returns [String val]
	:	slit=multilineStringLiteral { $val = $slit.val; }
	|   rslit=rawMultilineStringLiteral { $val = $rslit.val; }
	;

metaCodeNonStringLiteral
	:	UINT_LITERAL
	|	UNUMERIC_LITERAL
	|	UDOUBLE_LITERAL
	|	ULONG_LITERAL
	|	LOGICAL_LITERAL
	|	T_LOGICAL_LITERAL
	|	DATE_LITERAL
	|	DATETIME_LITERAL
	|	TIME_LITERAL
	|	NULL_LITERAL
	|	COLOR_LITERAL
	;


////////////////////////////////////////////////////////////////////////////////
/////////////////////////////////////// COMMON /////////////////////////////////
////////////////////////////////////////////////////////////////////////////////

emptyStatement
	:	';'
	;

mappedProperty returns [NamedPropertyUsage propUsage, List<TypedParameter> mapping]
	:	propU=propertyUsage { $propUsage = $propU.propUsage; }
		'('
		list=typedParameterList { $mapping = $list.params; }
		')'
	;

typedParameter returns [TypedParameter param]
@after {
	if (inMainParseState()) {
		$param = self.new TypedParameter($cname.sid, $pname.text, $pname);
	}
}
	:	(cname=classId)? pname=ID
	;

imageOption returns [String image]
    :   ('IMAGE' (img=stringLiteral)? {$image = BaseUtils.nvl($img.val, AppServerImage.AUTO); } | 'NOIMAGE' { $image = AppServerImage.NULL; } )
    ;

simpleNameWithCaption returns [String name, LocalizedString caption]
	:	simpleName=ID { $name = $simpleName.text; }
		(captionStr=localizedStringLiteral { $caption = $captionStr.val; })?
	;

simpleNameOrWithCaption returns [String name, LocalizedString caption] 
	:	(   simpleName=ID { $name = $simpleName.text; }
		    (captionStr=localizedStringLiteral { $caption = $captionStr.val; })?
        )
        |
            (captionStr=localizedStringLiteral { $caption = $captionStr.val; })
	;
	
idList returns [List<String> ids] 
@init {
	ids = new ArrayList<>();	
} 
	:	(neIdList=nonEmptyIdList { ids = $neIdList.ids; })?
	;

classIdList returns [List<String> ids]
@init {
	$ids = new ArrayList<>();
}
	:	(neList=nonEmptyClassIdList { ids = $neList.ids; })?
	;

nonEmptyClassIdList returns [List<String> ids]
@init {
	ids = new ArrayList<>();
}
	:	firstClassName=classId { ids.add($firstClassName.sid); }
		(',' className=classId { ids.add($className.sid); })*
	;

signatureClassList returns [List<String> ids]
@init {
	$ids = new ArrayList<>();
}
	:	(neList=nonEmptySignatureClassList { ids = $neList.ids; })?
	;

nonEmptySignatureClassList returns [List<String> ids]
@init {
	ids = new ArrayList<>();
}
	:	firstClassName=signatureClass { ids.add($firstClassName.sid); }
		(',' className=signatureClass { ids.add($className.sid); })*
	;

typedParameterList returns [List<TypedParameter> params]
@init {
	$params = new ArrayList<>();
}
	:	(neList=nonEmptyTypedParameterList { $params = $neList.params; })?
	;

nonEmptyTypedParameterList returns [List<TypedParameter> params]
@init {
	params = new ArrayList<>();
}
	:	firstParam=typedParameter { params.add($firstParam.param); }
		(',' param=typedParameter { params.add($param.param); })*
	;

nonEmptyIdList returns [List<String> ids]
@init {
	ids = new ArrayList<>(); 
}
	:	firstId=ID	{ $ids.add($firstId.text); }
		(',' nextId=ID	{ $ids.add($nextId.text); })*
	;

nonEmptyCompoundIdList returns [List<String> ids]
@init {
	ids = new ArrayList<>();
}
	:	firstId=compoundID	{ $ids.add($firstId.sid); }
		(',' nextId=compoundID	{ $ids.add($nextId.sid); })*
	;

nonEmptyPropertyUsageList returns [List<NamedPropertyUsage> propUsages]
@init {
	$propUsages = new ArrayList<>();
}
	:	first=propertyUsage { $propUsages.add($first.propUsage); }
		(',' next=propertyUsage { $propUsages.add($next.propUsage); })* 
	; 

singleParameterList[List<TypedParameter> context, boolean dynamic] returns [List<LPWithParams> props]
@init {
	props = new ArrayList<>();
}
	:	(first=singleParameter[context, dynamic] { props.add($first.property); }
		(',' next=singleParameter[context, dynamic] { props.add($next.property); })*)?
	;

nonEmptyActionPDBList[List<TypedParameter> context, boolean dynamic] returns [List<LAWithParams> actions]
@init {
	$actions = new ArrayList<>();
}
	:	first=keepContextFlowActionDefinitionBody[context, dynamic] { $actions.add($first.action); }
		(',' next=keepContextFlowActionDefinitionBody[context, dynamic] { $actions.add($next.action); })*
	; 

propertyExpressionList[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [List<LPWithParams> props]
@init {
	$props = new ArrayList<>();
}
	:	(neList=nonEmptyPropertyExpressionList[context, actions, dynamic] { $props = $neList.props; })?
	;
	

nonEmptyPropertyExpressionList[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [List<LPWithParams> props]
@init {
	$props = new ArrayList<>();
}
	:	first=propertyExpression[context, actions, dynamic] { $props.add($first.property); }
		(',' next=propertyExpression[context, actions, dynamic] { $props.add($next.property); })*
	;
	
constantProperty[List<TypedParameter> context, ActionStatementContext actions, boolean dynamic] returns [LPWithParams property, LPNotExpr ci]
@init {
    int lineNumber = self.getParser().getCurrentParserLineNumber();
	ScriptingLogicsModule.ConstType cls = null;
	Object value = null;
}
@after {
	if (inMainParseState()) {
		Pair<LPWithParams, LPNotExpr> constantProp = self.addConstantProp(cls, value, lineNumber, context, actions, dynamic);
		$property = constantProp.first;
		$ci = constantProp.second;
	}
}
	:	lit = expressionLiteral { cls = $lit.cls; value = $lit.value; }
	;

expressionLiteral returns [ScriptingLogicsModule.ConstType cls, Object value]
	:	cl=commonLiteral { $cls = $cl.cls; $value = $cl.value; } 	
	|	str=multilineStringLiteral { $cls = ScriptingLogicsModule.ConstType.STRING; $value = $str.val; }
	|   rstr=rawMultilineStringLiteral { $cls = ScriptingLogicsModule.ConstType.RSTRING; $value = $rstr.val; }
	;

commonLiteral returns [ScriptingLogicsModule.ConstType cls, Object value]
	: 	vint=uintLiteral	{ $cls = ScriptingLogicsModule.ConstType.INT; $value = $vint.val; }
	|	vlong=ulongLiteral	{ $cls = ScriptingLogicsModule.ConstType.LONG; $value = $vlong.val; }
	|	vnum=unumericLiteral   { $cls = ScriptingLogicsModule.ConstType.NUMERIC; $value = $vnum.val; }
	|	vdouble=udoubleLiteral { $cls = ScriptingLogicsModule.ConstType.REAL; $value = $vdouble.val; }
	|	vbool=booleanLiteral	{ $cls = ScriptingLogicsModule.ConstType.LOGICAL; $value = $vbool.val; { if (inMainParseState()) self.getChecks().checkBooleanUsage($vbool.val); }}
	|	vtbool=tbooleanLiteral	{ $cls = ScriptingLogicsModule.ConstType.TLOGICAL; $value = $vtbool.val; }
	|	vdate=dateLiteral	{ $cls = ScriptingLogicsModule.ConstType.DATE; $value = $vdate.val; }
	|	vdatetime=dateTimeLiteral { $cls = ScriptingLogicsModule.ConstType.DATETIME; $value = $vdatetime.val; }
	|	vtime=timeLiteral 	{ $cls = ScriptingLogicsModule.ConstType.TIME; $value = $vtime.val; }
	|	vsobj=staticObjectID { $cls = ScriptingLogicsModule.ConstType.STATIC; $value = $vsobj.sid; }
	|	vnull=NULL_LITERAL 	{ $cls = ScriptingLogicsModule.ConstType.NULL; }
	|	vcolor=colorLiteral { $cls = ScriptingLogicsModule.ConstType.COLOR; $value = $vcolor.val; }		
	;

classId returns [String sid]
	:	id=compoundID { $sid = $id.sid; }
	|	pid=primitiveType { $sid = $pid.text; }
	;

signatureClass returns [String sid]
	:	cid=classId { $sid = $cid.sid; }
	|	uc=unknownClass { $sid = $uc.text; }	
	; 

unknownClass 
	:	'?'
	;
	
compoundID returns [String sid]
	:	firstPart=ID { $sid = $firstPart.text; } ('.' secondPart=ID { $sid = $sid + '.' + $secondPart.text; })?
	;

staticObjectID returns [String sid]
	:	(namespacePart=ID '.')? classPart=ID '.' namePart=ID { $sid = ($namespacePart != null ? $namespacePart.text + '.' : "") + $classPart.text + '.' + $namePart.text; }
	;

formGroupObjectID returns [String sid]
    :	id=formPartID { $sid = $id.sid; }
    ;

formFilterGroupID returns [String sid]
    :	id=formPartID { $sid = $id.sid; }
    ;

formObjectID returns [String sid]
    :	id=formPartID { $sid = $id.sid; }
    ;

formPartID returns [String sid]
    :	(namespacePart=ID '.')? formPart=ID '.' namePart=ID { $sid = ($namespacePart != null ? $namespacePart.text + '.' : "") + $formPart.text + '.' + $namePart.text; }
    ;

formComponentID returns [ComponentView component]
@init {
	FormEntity form = null;
}
    :
        (namespacePart=ID '.')? formPart=ID '.'
        {
            if(inMainParseState()) {
                form = self.findForm(($namespacePart != null ? $namespacePart.text + '.' : "") + $formPart.text);
            }
        }
        cs = formComponentIDSelector[form] { $component = $cs.component; }
    ;

formPropertyID returns [FormEntity form, PropertyDrawEntity propertyDraw]
    :
        (namespace=ID '.')? formSName=ID '.'
        {
            if(inMainParseState()) {
                $form = self.findForm(($namespace == null ? "" : $namespace.text + ".") + $formSName.text);
            }
        }
        prop=formPropertyDrawSelector
        {
            if(inMainParseState()) {
                $propertyDraw = self.findPropertyDrawEntity($form, $prop.sid, $prop.name);
            }
        }
    ;

exclusiveOverrideOption returns [boolean isExclusive]
	:	'OVERRIDE' { $isExclusive = false; }
	|	'EXCLUSIVE'{ $isExclusive = true; } 
	;

abstractExclusiveOverrideOption returns [boolean isExclusive, Boolean isLast = null]
	:	('OVERRIDE' { $isExclusive = false; } (acopt = abstractCaseAddOption {$isLast = $acopt.isLast; } )? )
	|	'EXCLUSIVE'{ $isExclusive = true; }
	;

abstractCaseAddOption returns [boolean isLast]
	:	'FIRST' { $isLast = false; }
	|	'LAST'{ $isLast = true; }
	;

colorLiteral returns [Color val]
	:	c=COLOR_LITERAL { $val = Color.decode($c.text); }
	|	'RGB' '(' r=uintLiteral ',' g=uintLiteral ',' b=uintLiteral ')' { $val = self.createScriptedColor($r.val, $g.val, $b.val); } 
	;

multilineStringLiteral returns [String val]
	:	s=STRING_LITERAL { $val = self.removeCarriageReturn($s.text); }
	;

rawMultilineStringLiteral returns [String val]
	:   rs=RAW_STRING_LITERAL { $val = self.removeCarriageReturn($rs.text); }
	;

stringLiteral returns [String val]
	:	s=stringLiteralNoID { $val = $s.val; }
    |   id=ID { $val = null; }
	;

primitiveType returns [String val]
	:	p=PRIMITIVE_TYPE | JSON_TYPE | JSON_TEXT_TYPE | XML_TYPE | HTML_TYPE { $val = $p.text; }
	;

// there are some rules where ID is not desirable (see usages), where there is an ID
// it makes sense to be synchronized with noIDCheck in LSF.bnf in idea-plugin
localizedStringLiteralNoID returns [LocalizedString val]
	:	s=multilineStringLiteral { $val = self.transformLocalizedStringLiteral($s.val); }
	|   rs=rawMultilineStringLiteral { $val = self.getRawLocalizedStringLiteralText($rs.text); }
	;

stringLiteralNoID returns [String val]
	:	s=multilineStringLiteral { $val = self.transformStringLiteral($s.text); }
	|   rs=rawMultilineStringLiteral { $val = self.getRawStringLiteralText($rs.text); }
	;

localizedStringLiteral returns [LocalizedString val]
	:	ls=localizedStringLiteralNoID { $val = $ls.val; }
    |   s=ID { $val = null; }
	;

intLiteral returns [int val]
@init {
	boolean isMinus = false;
}
	:	(MINUS {isMinus=true;})?
		ui=uintLiteral  { $val = isMinus ? -$ui.val : $ui.val; }
	;

dateLiteral returns [LocalDate val]
	:	date=DATE_LITERAL { $val = self.dateLiteralToDate($date.text); }
	;

dateTimeLiteral returns [LocalDateTime val]
	:	time=DATETIME_LITERAL { $val = self.dateTimeLiteralToTimestamp($time.text); }
	;

timeLiteral returns [LocalTime val]
	:	time=TIME_LITERAL { $val = self.timeLiteralToTime($time.text); }
	;

booleanLiteral returns [boolean val]
	:	bool=LOGICAL_LITERAL { $val = Boolean.valueOf($bool.text); }
	;

tbooleanLiteral returns [boolean val]
	:	bool=T_LOGICAL_LITERAL { $val = self.tBooleanToBoolean($bool.text); }
	;

dimensionLiteral returns [Dimension val]
	:	'(' x=intLiteral ',' y=intLiteral ')' { $val = new Dimension($x.val, $y.val); }
	;

codeLiteral returns [String val]
	:	s=CODE_LITERAL { $val = $s.text; }
	;

flexAlignmentLiteral returns [FlexAlignment val]
    :   'START' { $val = FlexAlignment.START; }
    |   'CENTER' { $val = FlexAlignment.CENTER; }
    |   'END' { $val = FlexAlignment.END; }
    |   'STRETCH' { $val = FlexAlignment.STRETCH; }
    ;

propertyEditTypeLiteral returns [PropertyEditType val]
	:	'CHANGEABLE' { $val = PropertyEditType.EDITABLE; }
	|	'READONLY' { $val = PropertyEditType.READONLY; }
	|	'DISABLE' { $val = PropertyEditType.DISABLE; }
	;

emailRecipientTypeLiteral returns [Message.RecipientType val]
	:	'TO'	{ $val = Message.RecipientType.TO; }
	|	'CC'	{ $val = Message.RecipientType.CC; }
	|	'BCC'	{ $val = Message.RecipientType.BCC; }
	;

udoubleLiteral returns [double val]
	:	d=UDOUBLE_LITERAL { $val = self.createScriptedDouble($d.text.substring(0, $d.text.length() - 1)); }
	;	

unumericLiteral returns [BigDecimal val]
	:	u=UNUMERIC_LITERAL { $val = self.createScriptedNumeric($u.text); }
	;

uintLiteral returns [int val]
	:	u=UINT_LITERAL { $val = self.createScriptedInteger($u.text); }
	;		

ulongLiteral returns [long val]
	:	u=ULONG_LITERAL { $val = self.createScriptedLong($u.text.substring(0, $u.text.length() - 1)); }
	;

relOperand 
	:	RELEQ_OPERAND | LESS_OPERAND | GR_OPERAND	
	;
	
multOperand
	:	MULT | DIV
	;

/////////////////////////////////////////////////////////////////////////////////
//////////////////////////////////// LEXER //////////////////////////////////////
/////////////////////////////////////////////////////////////////////////////////
	
fragment NEWLINE	:	'\r'?'\n'; 
fragment SPACE		:	(' '|'\t'); // If this fragment is changed then it is necessary to manually change the file createLsfJSLogics_g4.sh in the jenkins project.
fragment DIGIT		:	'0'..'9';
fragment DIGITS		:	('0'..'9')+;
fragment EDIGITS	:	('0'..'9')*;
fragment HEX_DIGIT	: 	'0'..'9' | 'a'..'f' | 'A'..'F';
fragment FIRST_ID_LETTER	: ('a'..'z'|'A'..'Z');
fragment NEXT_ID_LETTER		: ('a'..'z'|'A'..'Z'|'_'|'0'..'9'); // If this fragment is changed then it is necessary to manually change the file createLsfJSLogics_g4.sh in the jenkins project.
fragment OPEN_CODE_BRACKET	: '<{';
fragment CLOSE_CODE_BRACKET : '}>';

fragment STR_LITERAL_CHAR
	:	('\\'.)
	|	~('\''|'\\'|'$')
	| 	{input.LA(1) == '$' && input.LA(2) != '{'}?=> '$'
	;

fragment SIMPLE_RAW_STR_LITERAL_CHAR: ~('\'');
fragment RAW_STR_SPECIAL_CHAR: ~(NEXT_ID_LETTER|SPACE|'\n'|'\''|'+'|'*'|','|'='|'<'|'>'|'('|')'|'['|']'|'{'|'}'|'#');

fragment ESCAPED_STR_LITERAL_CHAR:	('\\'.) | ~('\\'|'{'|'}');
fragment BLOCK: '{' (BLOCK | ESCAPED_STR_LITERAL_CHAR)* '}';
fragment INTERPOLATION_BLOCK: '${' (BLOCK | ESCAPED_STR_LITERAL_CHAR)* '}';
fragment STRING_LITERAL_FRAGMENT:	'\'' (INTERPOLATION_BLOCK | STR_LITERAL_CHAR)* '\'';

fragment ID_FRAGMENT : FIRST_ID_LETTER NEXT_ID_LETTER*;
fragment NEXTID_FRAGMENT : NEXT_ID_LETTER+;


fragment ID_META_FRAGMENT : ('###' | '##')? ID_FRAGMENT (('###' | '##') NEXTID_FRAGMENT)*;

fragment STRING_META_SUFFIX_FRAGMENT : (('###' | '##') (NEXTID_FRAGMENT | STRING_LITERAL_FRAGMENT))*;
fragment STRING_META_FRAGMENT : ('###' | '##')? (NEXTID_FRAGMENT ('###' | '##'))* STRING_LITERAL_FRAGMENT STRING_META_SUFFIX_FRAGMENT;

fragment INTERVAL_TYPE : 'DATE' | 'DATETIME' | 'TIME' | 'ZDATETIME';

PRIMITIVE_TYPE  :	'INTEGER' | 'DOUBLE' | 'LONG' | 'BOOLEAN' | 'TBOOLEAN' | 'DATE' | ('DATETIME' ('[' '0'..'6' ']')?) | ('ZDATETIME' ('[' '0'..'6' ']')?) | 'YEAR'
                |   'TEXT' | 'RICHTEXT' | 'HTMLTEXT' | ('TIME' ('[' '0'..'6' ']')?) | 'WORDFILE' | 'IMAGEFILE' | 'PDFFILE' | 'VIDEOFILE' | 'DBFFILE' | 'RAWFILE'
				| 	'FILE' | 'EXCELFILE' | 'TEXTFILE' | 'CSVFILE' | 'HTMLFILE' | 'JSONFILE' | 'XMLFILE' | 'TABLEFILE' | 'NAMEDFILE'
				|   'WORDLINK' | 'IMAGELINK' | 'PDFLINK' | 'VIDEOLINK' | 'DBFLINK'
				|   'RAWLINK' | 'LINK' | 'EXCELLINK' | 'TEXTLINK' | 'CSVLINK' | 'HTMLLINK' | 'JSONLINK' | 'XMLLINK' | 'TABLELINK'
				|   ('BPSTRING' ('[' DIGITS ']')?) | ('BPISTRING' ('[' DIGITS ']')?)
				|	('STRING' ('[' DIGITS ']')?) | ('ISTRING' ('[' DIGITS ']')?) | 'NUMERIC' ('[' DIGITS ',' DIGITS ']')? | 'COLOR'
				|   ('INTERVAL' ('[' INTERVAL_TYPE ']'))
				|   'TSVECTOR' | 'TSQUERY';
JSON_TYPE       :   'JSON';
JSON_TEXT_TYPE  :   'JSONTEXT';
XML_TYPE        :   'XML';
HTML_TYPE       :   'HTML';
LOGICAL_LITERAL :	'TRUE' | 'FALSE';
T_LOGICAL_LITERAL:	'TTRUE' | 'TFALSE';
NULL_LITERAL	:	'NULL';
ID				:	ID_META_FRAGMENT;
STRING_LITERAL	:	STRING_META_FRAGMENT;
WS				:	(NEWLINE | SPACE)+ { $channel=HIDDEN; }; // a whole run in one token : without the + every single space and tab became its own token, which is a third of the stream - 759k of them for the tree, 493k with it
COLOR_LITERAL 	:	'#' HEX_DIGIT HEX_DIGIT HEX_DIGIT HEX_DIGIT HEX_DIGIT HEX_DIGIT;
RAW_STRING_LITERAL:		('r'|'R') '\'' SIMPLE_RAW_STR_LITERAL_CHAR* '\''
				  |  	(   {(input.LA(1) == 'r' || input.LA(1) == 'R') && isRawStringSpecialChar(input.LA(2)) && input.LA(3) == '\''}?=>
				            ('r'|'R') c=RAW_STR_SPECIAL_CHAR '\'' { Character ch = $c.text.charAt(0); }
	                    	({input.LA(1) != '\'' || input.LA(2) != ch}?=> .)*
	                    	'\'' RAW_STR_SPECIAL_CHAR
	                    )
				  ;
COMMENTS		:	'//' ~('\n')* ('\n' | EOF) { $channel=HIDDEN; };
MULTILINE_COMMENTS	:	'/*' .* '*/' { $channel=HIDDEN; };
UINT_LITERAL 	:	DIGITS;
ULONG_LITERAL	:	DIGITS('l'|'L');
UDOUBLE_LITERAL	:	DIGITS '.' EDIGITS('d'|'D');
UNUMERIC_LITERAL:	DIGITS '.' EDIGITS;	  
DATE_LITERAL	:	DIGIT DIGIT DIGIT DIGIT '_' DIGIT DIGIT '_' DIGIT DIGIT; 
DATETIME_LITERAL:	DIGIT DIGIT DIGIT DIGIT '_' DIGIT DIGIT '_' DIGIT DIGIT '_' DIGIT DIGIT ':' DIGIT DIGIT (':' DIGIT DIGIT)?;
TIME_LITERAL	:	DIGIT DIGIT ':' DIGIT DIGIT (':' DIGIT DIGIT)?;
RECURSIVE_PARAM :	'$' FIRST_ID_LETTER NEXT_ID_LETTER*;	
EQ_OPERAND		:	('==') | ('!=');
EQ	            :	'=';
LESS_OPERAND	: 	('<');
GR_OPERAND		:	('>');
RELEQ_OPERAND	: 	('<=') | ('>=');
MINUS			:	'-';
PLUS			:	'+';
MULT			:	'*';
DIV				:	'/';
ADDOR_OPERAND	:	'(+)' | {ahead("(-)")}?=> '(-)';
CODE_LITERAL    : OPEN_CODE_BRACKET .* CLOSE_CODE_BRACKET;
