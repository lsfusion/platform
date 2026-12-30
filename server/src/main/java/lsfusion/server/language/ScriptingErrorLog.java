package lsfusion.server.language;

import lsfusion.server.data.expr.formula.SQLSyntaxType;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.id.resolve.NamespaceElementFinder.FoundItem;
import org.antlr.runtime.BaseRecognizer;
import org.antlr.runtime.RecognitionException;
import org.antlr.runtime.Token;
import org.antlr.runtime.TokenStream;

import java.io.StringWriter;
import java.util.*;

import static java.lang.String.format;

public class ScriptingErrorLog {
    public static class SemanticErrorException extends RecognitionException {
        private String msg;

        // The message without its position header, so that the same complaint raised at several places is recognized as
        // one; null for the errors built outside emitSimpleError, which arrive already formatted whole
        private String rawMessage;
        private String position;
        private String declaredName;
        private String referencedName;

        public SemanticErrorException(TokenStream input) {
            super(input);
            // RecognitionException(IntStream) records line/charPositionInLine from LT(1) — the next,
            // not-yet-consumed token. For a semantic error, the offending token is the one the parser
            // just consumed, so LT(1) points past it (often onto the next line). Re-anchor the position
            // on LT(-1) without mutating the input stream.
            Token prev = input.LT(-1);
            if (prev != null) {
                this.token = prev;
                this.line = prev.getLine();
                this.charPositionInLine = prev.getCharPositionInLine();
            }
        }

        public void setMessage(String msg) {
            this.msg = msg;
        }

        @Override
        public String getMessage() { return msg; }
    }

    private final StringWriter errWriter = new StringWriter();
    // what the writer holds does not tell it : the semantic errors a batch recovers are written there too
    private boolean syntaxError;
    private String moduleId = "";
    private int lineNumberShift = 0;
    
    public void setModuleId(String moduleId) {
        this.moduleId = moduleId;
    }

    public void setLineNumberShift(int lineShift) {
        this.lineNumberShift = lineShift;
    } 
    
    public void write(String s) {
        errWriter.write(s);
    }

    public boolean hasSyntaxError() {
        return syntaxError;
    }

    public String toString() {
        StringBuilder result = new StringBuilder(errWriter.toString());

        for (Map.Entry<String, List<String>> error : errorPositionsByMessage.entrySet()) {
            List<String> positions = error.getValue();
            result.append("[error]:\n\t").append(positions.get(0)).append(" ").append(error.getKey()).append("\n");

            // One per line rather than a list: a position inside an expanded metacode is itself several lines, the chain
            // of the calls that got there, and joining those into a list makes both unreadable
            List<String> shown = positions.subList(1, Math.min(positions.size(), 1 + ALSO_AT_SHOWN));
            for (String position : shown)
                result.append("\t\talso at ").append(position).append("\n");
            int rest = positions.size() - 1 - shown.size();
            if (rest > 0)
                result.append("\t\tand ").append(rest).append(" more\n");
        }

        if (suppressedErrors > 0)
            result.append(suppressedErrors).append(" more error(s) are not shown: they are about elements that were not declared because of the errors above\n");

        return result.toString();
    }

    private String getSemanticRecognitionErrorText(String msg, ScriptParser parser, RecognitionException e) {
        String text = getRecognitionErrorText(parser, "error", msg, e);
        // the run keeps looking, so promising nothing more would be a lie. And a code compiled while the server
        // runs - a script, a code that customizes a form or the application - is compiled before any action of it
        // runs : whoever sends it can set neither setting for that compile
        if (Settings.get().isBatchScriptErrors() || parser.getCurrentParser().self instanceof EvalScriptingLogicsModule)
            return text;
        return text + "Only the first error is reported: set 'batchScriptErrors' (or run with 'dryRun') to report several errors at once.";
    }

    private String getRecognitionErrorText(ScriptParser parser, String errorType, String msg, RecognitionException e) {
        return "[" + errorType + "]:\n\t" + getPosition(parser, e) + " " + msg;
    }

    private String getPosition(ScriptParser parser, RecognitionException e) {
        return getPosition(parser, e.line, e.charPositionInLine + 1);
    }

    public String getPosition(ScriptParser parser) {
        return getPosition(parser, new SemanticErrorException(parser.getCurrentParser().input));
    }

    // where a parse step stopped, for the stack of what it stopped on : a debug point counts its line and column from 0
    public String getPosition(ScriptParser parser, DebugInfo.DebugPoint point) {
        return getPosition(parser, point.line + 1, point.offset + 1);
    }

    private String getPosition(ScriptParser parser, int line, int position) {
        String module = moduleId.isEmpty() ? getModulePath(parser) : moduleId;
        return parser.getLsfConsoleLink(module, line, position, lineNumberShift);
    }

    //If the error occurs in the moduleHeader rule, moduleId is not yet set
    private String getModulePath(ScriptParser parser) {
        //remove first '/'
        return parser.getCurrentParser().self.getPath().substring(1);
    }

    // the parser and the lexer report here what is not of the grammar
    public void displayRecognitionError(BaseRecognizer parser, ScriptParser scriptParser, String errorType, String[] tokenNames, RecognitionException e) {
        syntaxError = true;
        String msg = parser.getErrorMessage(e, tokenNames);
        parser.emitErrorMessage(getRecognitionErrorText(scriptParser,  errorType, msg, e));
    }

    public static void emitSemanticError(String msg, SemanticErrorException e) throws SemanticErrorException {
        e.setMessage(msg);
        throw e;
    }

    private static final int ALSO_AT_SHOWN = 3;

    private final Map<String, List<String>> errorPositionsByMessage = new LinkedHashMap<>();
    private final Set<String> failedDeclarations = new HashSet<>();
    private int suppressedErrors = 0;
    private int reportedErrors = 0;

    /** Called from the statement rule of the grammar when a semantic error has unwound it; returning false means the
     * caller has to rethrow and the module stops here. The message goes into the log directly rather than through the
     * parser's emitErrorMessage, which keeps only what the first full parse reports while these come from the main pass. */
    public boolean recoverSemanticError(SemanticErrorException e) {
        if (!Settings.get().isBatchScriptErrors())
            return false;

        // Asked before the statement registers its own name, so that a statement failing on a reference to itself - a
        // property defined through itself, say - still reports it
        boolean consequence = e.referencedName != null && failedDeclarations.contains(baseName(e.referencedName));

        if (e.declaredName != null)
            failedDeclarations.add(e.declaredName);

        if (consequence) {
            suppressedErrors++;
            return true;
        }

        if (e.rawMessage == null) { // built and thrown outside emitSimpleError, so it is already formatted whole
            String message = e.getMessage();
            write(message.endsWith("\n") ? message : message + "\n");
            reportedErrors++;
        } else {
            List<String> positions = errorPositionsByMessage.get(e.rawMessage);
            if (positions == null) {
                positions = new ArrayList<>();
                errorPositionsByMessage.put(e.rawMessage, positions);
                reportedErrors++;
            }
            positions.add(e.position);
        }

        int limit = Settings.get().getMaxScriptErrorsPerModule();
        if (reportedErrors < limit)
            return true;

        // Only the note is left on the exception: runInit appends it after the whole log, so anything kept here would
        // come out past the log's closing lines
        e.setMessage("This module is not checked further: the limit of " + limit + " errors (maxScriptErrorsPerModule) is reached.");
        return false;
    }

    // A message names an element as it was written - with a signature in brackets, possibly with a namespace - while a
    // declaration is known by its own name alone
    private static String baseName(String name) {
        int bracket = name.indexOf('[');
        String result = bracket < 0 ? name : name.substring(0, bracket);
        return result.substring(result.lastIndexOf('.') + 1).trim();
    }

    public void emitNotFoundError(ScriptParser parser, String objectName, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("%s '%s' is not found", objectName, name), name);
    }

    public void emitClassNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "class", name);
    }

    public void emitClassSourceNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("class '%s' is not found (neither compiled on the classpath, nor as a '%s.java' resource)", name, name.substring(name.lastIndexOf('.') + 1)));
    }

    public void emitGroupNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "group", name);
    }

    public void emitPropertyNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "property", name);
    }

    public void emitPropertyOrActionNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "property or action", name);
    }

    public void emitActionNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "action", name);
    }

    public void emitModuleNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "module", name);
    }

    public void emitParamNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "parameter", name);
    }

    public void emitFormNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "form", name);
    }

    public void emitMetaCodeFragmentNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "meta code", name);
    }

    public void emitGroupObjectNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "group object", name);
    }

    public void emitGroupObjectOfClassFormError(ScriptParser parser, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("group object '%s' cannot be specified for LIST / EDIT: the form of the class is not known at compile time", name));
    }

    public void emitTreeGroupObjectNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "tree", name);
    }

    public void emitObjectNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "object", name);
    }

    public void emitComponentNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "component", name);
    }

    public void emitNavigatorElementNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "navigator element", name);
    }

    public void emitTableNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "table", name);
    }

    public void emitWindowNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "window", name);
    }

    public void emitFilterGroupNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitNotFoundError(parser, "filter group", name);
    }

    public void emitInternalClientActionHasParamsOnFileCallingError(ScriptParser parser, String argument) throws SemanticErrorException {
        emitSimpleError(parser, "Calling .js file: INTERNAL CLIENT '" + argument + "' - Should not have arguments. Use arguments only with js function() calling");
    }

    public void emitInternalClientActionHasTooMuchToPropertiesError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "Calling .js file: INTERNAL CLIENT Should have max 1 TO property");
    }

    public void emitIllegalAddNavigatorToSubnavigatorError(ScriptParser parser, String addedElement, String addedToElement) throws SemanticErrorException {
        emitSimpleError(parser, format("can't add navigator element '%s' to it's subelement '%s'", addedElement, addedToElement));
    }

    public void emitWrongNavigatorActionError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "navigator action should not have arguments");
    }
    
    public void emitIllegalInsertBeforeAfterElementError(ScriptParser parser, String element, String parentElement, String anchorElement) throws SemanticErrorException {
        emitSimpleError(parser, format("can't insert '%s' after or before '%s' in '%s'", element, anchorElement, parentElement));
    }

    public void emitIllegalGridPropertyMoveError(ScriptParser parser, String element) throws SemanticErrorException {
        emitSimpleError(parser, format("can't move '%s' because it should be in panel instead of grid", element));
    }

    public void emitIllegalNavigatorElementMoveError(ScriptParser parser, String element, String parentElement) throws SemanticErrorException {
        emitSimpleError(parser, format("can't move '%s' because it's not a direct child of '%s'", element, parentElement));
    }

    public void emitIllegalParentNavigatorElementError(ScriptParser parser, String parentElement) throws SemanticErrorException {
        emitSimpleError(parser, format("element '%s' can't be a parent element because it's not a navigator folder", parentElement));
    }
    
    public void emitGroupObjectInTreeAfterNotLastError(ScriptParser parser, String groupObjectName) throws SemanticErrorException {
        emitSimpleError(parser, format("'%s' is not last in tree group - can't use it in AFTER", groupObjectName));
    }

    public void emitGroupObjectInTreeBeforeNotFirstError(ScriptParser parser, String groupObjectName) throws SemanticErrorException {
        emitSimpleError(parser, format("'%s' is not first in tree group - can't use it in BEFORE", groupObjectName));
    }

    public void emitComponentParentError(ScriptParser parser, String compName) throws SemanticErrorException {
        emitSimpleError(parser, format("component '%s' has no parent", compName));
    }
    
    public void emitComponentMustBeAContainerError(ScriptParser parser, String componentName) throws SemanticErrorException {
        emitSimpleError(parser, format("component '%s' must be a container", componentName));
    }

    public void emitIllegalMoveComponentToSubcomponentError(ScriptParser parser, String movingComponent, String movedToComponent) throws SemanticErrorException {
        emitSimpleError(parser, format("can't move component '%s' to it's subcomponent '%s'", movingComponent, movedToComponent));
    }

    public void emitFormEmbedsItselfError(ScriptParser parser, String formName, String addFormName) throws SemanticErrorException {
        emitSimpleError(parser, format("form '%s' can't embed form '%s', which is or embeds '%s'", formName, addFormName, formName));
    }

    public void emitRemoveMainContainerError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "can't remove main container");
    }

    public void emitUnableToSetPropertyError(ScriptParser parser, String propertyName, String cause) throws SemanticErrorException {
        emitSimpleError(parser, format("unable to set property '%s'. Cause: %s", propertyName, cause));
    }

    // a filter of a FILTERGROUP is applied to the lowest object group among those its expression uses: one using no
    // object has no group to be applied to, and selecting it fails on the server
    public void emitFilterWithoutObjectsError(ScriptParser parser, String filterGroup, String caption) throws SemanticErrorException {
        emitSimpleError(parser, format("filter '%s' of filter group '%s' uses no object of the form: a filter group's filter" +
                " is applied to the lowest object group among those it uses, so one using none has no group to be applied to",
                caption, filterGroup));
    }

    public void emitWrongKeyStrokeFormatError(ScriptParser parser, String ksLiteral) throws SemanticErrorException {
        emitSimpleError(parser, format("can't create keystroke from string '%s'", ksLiteral));
    }

    public void emitNativeWindowCustomError(ScriptParser parser, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("CUSTOM is specified for NATIVE window '%s', but a native window is filled by the client itself and holds no navigator elements; only a FORMS window and System.log can be drawn by a React component", name));
    }

    public void emitNotFormsWindowError(ScriptParser parser, String name, String what) throws SemanticErrorException {
        emitSimpleError(parser, format("%s: '%s' is not a FORMS window, so it holds no forms", what, name), name);
    }

    public void emitFormCloseDelayError(ScriptParser parser, int seconds, int max) throws SemanticErrorException {
        emitSimpleError(parser, format("CLOSE %s: a delay is a number of seconds from 0 to %s; NOCLOSE is how the form is kept for good", seconds, max));
    }

    public void emitFormsCloseNotAllowedError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "a TABBED window shows every form it holds, so it never displaces one - CLOSE and NOCLOSE say when a displaced form is closed");
    }

    public void emitActivateNotAllowedError(ScriptParser parser, String what) throws SemanticErrorException {
        emitSimpleError(parser, format("SHOW ... ACTIVATE shows the form that is already open exactly as it is, so it cannot be used %s", what));
    }

    public void emitEmptyFormAddressError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "a form has to be named by at least one of a label, a form name and a window");
    }

    public void emitWindowCustomError(ScriptParser parser, String name, String custom) throws SemanticErrorException {
        emitSimpleError(parser, format("CUSTOM '%s' of window '%s' is neither a React component name (an uppercase letter followed by letters, digits, '_' or '$') nor an HTML template (it must contain a tag)", custom, name));
    }

    public void emitCustomTooLongError(ScriptParser parser, String what, String name, int length) throws SemanticErrorException {
        emitSimpleError(parser, format("CUSTOM of %s '%s' is %d characters long, which is more than the %d a written value can carry; a template this size is computed by a property instead", what, name, length, lsfusion.server.base.Custom.MAX_LENGTH));
    }

    public void emitComponentOnlyCustomError(ScriptParser parser, String what, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("CUSTOM of %s '%s' must be a React component name (an uppercase letter followed by letters, digits, '_' or '$'): what it draws exists only while the application runs, so there is nothing for a template or a computed value to name", what, name));
    }

    public void emitWindowCustomReactPropertyError(ScriptParser parser, String name, String custom) throws SemanticErrorException {
        emitSimpleError(parser, format("CUSTOM of window '%s' is both the React component '%s' and a property; a component draws the window itself, so a computed template would never be drawn", name, custom));
    }

    public void emitWindowCustomPlaceError(ScriptParser parser, String window, String message) throws SemanticErrorException {
        emitSimpleError(parser, format("CUSTOM of window '%s': %s", window, message));
    }


    public void emitWindowPositionConflictError(ScriptParser parser, String name) throws SemanticErrorException {
        emitSimpleError(parser, "both border position (LEFT, RIGHT, TOP or BOTTOM) and dock position (POSITION(x, y, width, height)) " +
                format("are specified for window '%s', only one of those should be used", name));
    }

    public void emitNativeWindowBorderPositionError(ScriptParser parser, String name, String kind) throws SemanticErrorException {
        emitSimpleError(parser, format("%s window '%s' can't be placed by an edge (LEFT, RIGHT, TOP or BOTTOM), only a navigator window can: " +
                "use dock position (POSITION(x, y, width, height)) instead", kind, name));
    }

    public void emitAddToSystemWindowError(ScriptParser parser, String neName, String windowName) throws SemanticErrorException {
        emitSimpleError(parser, format("it's illegal to add navigator element '%s' to system window '%s'", neName, windowName));
    }

    public void emitFormulaParamIndexError(ScriptParser parser, int paramIndex, int paramCount) throws SemanticErrorException {
        String errText = "wrong parameter index $" + paramIndex;
        if (paramIndex < 1) {
            errText += ", first parameter is $1";
        } else {
            errText += ", last parameter is $" + paramCount;
        }
        emitSimpleError(parser, errText);
    }

    public void emitFormulaMultipleImplementationError(ScriptParser parser, SQLSyntaxType type) throws SemanticErrorException {
        emitSimpleError(parser, format("two implementations for syntax %s", (type == null ? "DEFAULT" : type)));
    }

    public void emitFormulaDifferentParamCountError(ScriptParser parser, String implementation1, String implementation2) throws SemanticErrorException {
        String errText = "formula property implementations:";
        errText += format("\n\t%s", implementation1);
        errText += format("\n\t%s", implementation2);
        errText += "\nhave different number of parameters";
        emitSimpleError(parser, errText);
    }
    
    // first - the first occurrence of the parameter, null if the script does not write it
    public void emitParamClassRedefinitionError(ScriptParser parser, String paramName, String oldClassName, Token first) throws SemanticErrorException {
        emitSimpleError(parser, format("class of parameter '%s' was already defined as '%s'%s: the class of a parameter is written once, at its first occurrence, and its later occurrences are written bare", paramName, oldClassName, getParamPosition(parser, first)));
    }

    // className - the class a later occurrence gives the parameter, null if none does
    public void emitParamClassNonDeclarationError(ScriptParser parser, String paramName, Token first, String className) throws SemanticErrorException {
        String message = format("class of parameter '%s' should be defined at its first occurrence%s", paramName, getParamPosition(parser, first));
        if (className != null)
            message += format(": write '%s %s' there, and the later occurrences bare", className, paramName);
        emitSimpleError(parser, message);
    }

    // where new parameters cannot be introduced: the value and the WHERE of an assignment, the expression of a property with its parameters, ...
    public void emitParamNotDeclaredError(ScriptParser parser, String paramName) throws SemanticErrorException {
        emitSimpleError(parser, format("parameter '%s' is not declared earlier, and a new parameter cannot be introduced here", paramName), paramName);
    }

    // ORDER of EXPORT and JSON
    public void emitColumnNotFoundError(ScriptParser parser, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("'%s' is neither a parameter nor an ID given to a column: order by an expression, as %s(...), or give a column this ID (%s = expr)", name, name, name));
    }

    // the error stays at the position where it was made
    public void addStaticObjectHint(ScriptParser parser, SemanticErrorException error, String objectName, List<String> classNames) {
        StringJoiner objects = new StringJoiner(" or ");
        for (String className : classNames)
            objects.add(className + "." + objectName);
        error.rawMessage += "; a static object is written with its class: " + objects;
        error.setMessage(getSemanticRecognitionErrorText(error.rawMessage + "\n", parser, error));
    }

    private String getParamPosition(ScriptParser parser, Token first) {
        return first != null ? " (" + getPosition(parser, first.getLine(), first.getCharPositionInLine() + 1) + ")" : "";
    }

    public void emitBuiltInClassAsParentError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("built-in class '%s' cannot be inherited", className));
    }

    public void emitBuiltInClassFormSetupError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("can't set custom form for built-in class '%s'", className));
    }

    public void emitCustomClassExpectedError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("custom class parameter expected for property '%s'", propertyName));
    }

    public void emitTimeSeriesExpectedError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("time-related class parameter expected for property '%s'", propertyName));
    }

    public void emitEqualParamClassesExpectedError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("class parameters should be equal for property '%s'", propertyName));
    }

    public void emitAbstractClassInstancesDefError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "abstract class cannot be instantiated");
    }

    public void emitAbstractClassInstancesUseError(ScriptParser parser, String className, String objectName) throws SemanticErrorException {
        emitSimpleError(parser, format("static object '%s' not found (class '%s' is abstract)", objectName, className));
    }

    public void emitParamCountError(ScriptParser parser, LAP<?, ?> property, int paramCount) throws SemanticErrorException {
        int interfacesCount = property.getActionOrProperty().interfaces.size();
        emitParamCountError(parser, interfacesCount, paramCount);
    }

    public void emitParamCountError(ScriptParser parser, int interfacesCount, int paramCount) throws SemanticErrorException {
        emitElementCountError(parser, "parameter(s)", interfacesCount, paramCount);
    }
    
    public void emitElementCountError(ScriptParser parser, String elementName, int expected, int provided) throws SemanticErrorException {
        emitSimpleError(parser, format("%d %s expected, %d provided", expected, elementName, provided));    
    }

    public void emitConstraintPropertyAlwaysNullError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "constrained property is always NULL");
    }

    public void emitAlreadyDefinedError(ScriptParser parser, String type, String name) throws SemanticErrorException {
        emitSimpleError(parser, format("%s '%s' was already defined", type, name));
    }

    public <T> void emitAlreadyDefinedError(ScriptParser parser, String type, String name, List<FoundItem<T>> items) throws SemanticErrorException {
        assert !items.isEmpty();
        StringBuilder formatStringBuilder = new StringBuilder(format("%s '%s' was already defined in modules:", type, name));
        for (FoundItem<T> item : items) {
            formatStringBuilder.append("\n\t\t");
            formatStringBuilder.append(item.toString());
        }
        emitSimpleError(parser, formatStringBuilder.toString());
    }

    public void emitAlreadyDefinedError(ScriptParser parser, String type, String formName, String name, String oldPosition) throws SemanticErrorException {
        emitSimpleError(parser, format("%s '%s' in form '%s' was already defined at %s", type, name, formName, oldPosition));
    }

    public void emitNamedParamsError(ScriptParser parser, List<String> paramNames, int actualParameters) throws SemanticErrorException {
        emitSimpleError(parser, format("number of actual property parameters (%d) differs from number of named parameters (%d: %s)",
                actualParameters, paramNames.size(), paramNames));
    }

    public void emitFormulaReturnClassError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("formula return class must be a built-in class, '%s' provided", className));
    }

    public void emitCIInExprError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "BY clause in GROUP operator cannot be used in expressions");
    }

    public void emitLAInExprError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "actions cannot be used in expressions");
    }

    public void emitInputDataClassError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("input class must be a built-in class, '%s' class is given", className));    
    }

    public void emitIncompatibleTypesError(ScriptParser parser, String propType) throws SemanticErrorException {
        emitSimpleError(parser, format("%s's arguments' types don't match", propType));
    }

    public void emitDistinctParamNamesError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "names of parameters should be distinct");
    }

    public void emitMultipleAggrGPropError(ScriptParser parser, ScriptingLogicsModule.GroupingType groupType) throws SemanticErrorException {
        emitSimpleError(parser, format("multiple aggregate properties are forbidden with '%s' grouping type (if the expressions after the first one belong to an enclosing list, enclose the GROUP in parentheses)", groupType));
    }

    public void emitConcatAggrGPropError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "GROUP CONCAT property should have single aggregate property (JSON type) OR two aggregate properties (second is a separator)");
    }

    public void emitNonIntegralSumArgumentError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "GROUP SUM main property should have integral class as return value");
    }
    
    public void emitNonObjectAggrGPropError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "GROUP AGGR should have simple parameter as aggregate function");
    }

    public void emitWhereGPropError(ScriptParser parser, ScriptingLogicsModule.GroupingType groupType) throws SemanticErrorException {
        emitSimpleError(parser, format("WHERE clause is forbidden with '%s' grouping type (if this WHERE belongs to an enclosing operator, enclose the GROUP in parentheses)", groupType));
    }

    public void emitTopGPropError(ScriptParser parser, ScriptingLogicsModule.GroupingType groupType) throws SemanticErrorException {
        emitSimpleError(parser, format("TOP / OFFSET clause is forbidden with '%s' grouping type", groupType));
    }

    public void emitTopInnerParamGPropError(ScriptParser parser, String paramName) throws SemanticErrorException {
        emitSimpleError(parser, format("TOP / OFFSET cannot use parameter '%s' declared inside GROUP: they are the same for the whole group", paramName));
    }

    public void emitDifferentObjsNPropsQuantityError(ScriptParser parser, int numberOfObjects) throws SemanticErrorException {
        emitSimpleError(parser, format("number of properties specified after PARENT should be equal to number of objects (%d)", numberOfObjects));
    }

    public void emitCreatingClassInstanceError(ScriptParser parser, String exceptionMessage, String className) throws SemanticErrorException {
        emitSimpleError(parser, String.format("error '%s' occurred during creation of %s instance", exceptionMessage, className));
    }

    public void emitNotSessionOrLocalPropertyError(ScriptParser parser, String creationString) throws SemanticErrorException {
        emitSimpleError(parser, format("should be a session or local property instead of '%s'", creationString));
    }

    public void emitExtendActionContextError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "action parameters must be defined explicitly");
    }

    public void emitForActionSameContextError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "FOR action statement must introduce new parameters, use IF or WHILE instead");
    }

    public void emitNoExtendContextError(ScriptParser parser, List<String> newParameters) throws SemanticErrorException {
        emitSimpleError(parser, "introducing new parameters (" + newParameters + ") is not allowed in this context (declare them as parameters of the action, or introduce them first with an operator such as FOR)");
    }

    public void emitNestedRecursionError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "RECURSION property inside another recursive step is forbidden");
    }

    public void emitRecursiveParamsOutideRecursionError(ScriptParser parser, String paramName) throws SemanticErrorException {
        emitSimpleError(parser, format("recursive parameter '%s' outside recursive step is forbidden", paramName));
    }

    public void emitParameterNotUsedInRecursionError(ScriptParser parser, String paramName) throws SemanticErrorException {
        emitSimpleError(parser, format("there is no '%s' inside RECURSION", paramName));
    }

    public void emitAddActionsClassError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("built-in class '%s' cannot be used in NEW actions", className));
    }

    public void emitAggrClassError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("built-in class '%s' cannot be used in AGGR operator", className));
    }

    public void emitNotNullDeleteError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("NONULL DELETE cannot be specified for property '%s': it deletes the object the property becomes NULL for, so the property should have exactly one parameter, of a custom class", propertyName));
    }

    public void emitDeconcatIndexError(ScriptParser parser, int index, int size) throws SemanticErrorException {
        if (index == 0) {
            emitSimpleError(parser, format("wrong index '%d', indices are one-based", index));
        } else if (index > size) {
            emitSimpleError(parser, format("wrong index '%d', should be at most %d", index, size));
        }
    }

    public void emitConcatError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "CONCAT first param should be string literal OR all params should be JSON");
    }

    public void emitDeconcatError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "expression does not return a list");
    }

    public void emitIllegalWindowPartitionError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "WINDOW is allowed only with SUM and PREV types in PARTITION");
    }

    public void emitUngroupParamsCntPartitionError(ScriptParser parser, int groupPropCnt) throws SemanticErrorException {
        emitSimpleError(parser, format("UNGROUP property should have %d parameter(s)", groupPropCnt));
    }

    public void emitChangeClassActionClassError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("cannot change class to built-in or abstract class ('%s' class in given)", className));
    }

    public void emitNoInlineError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "DATA or AGGR operators cannot be used inside [ ]");
    }

    public void emitWrongClassesForTableError(ScriptParser parser, String property, String table) throws SemanticErrorException {
        emitSimpleError(parser, format("property '%s' can't be included into table '%s': wrong classes", property, table));
    }

    public void emitNotAbstractPropertyError(ScriptParser parser, String propName) throws SemanticErrorException {
        emitSimpleError(parser, format("property '%s' is not ABSTRACT", propName));
    }

    public void emitNotAbstractActionError(ScriptParser parser, String propName) throws SemanticErrorException {
        emitSimpleError(parser, format("action '%s' is not ABSTRACT", propName));
    }

    public void emitOwnNamespacePriorityError(ScriptParser parser, String namespaceName) throws SemanticErrorException {
        emitSimpleError(parser, format("namespace '%s' has maximum priority level and should be deleted from the PRIORITY list", namespaceName));
    }

    public void emitNamespaceNotFoundError(ScriptParser parser, String namespaceName) throws SemanticErrorException {
        emitSimpleError(parser, format("namespace '%s' was not found in required modules", namespaceName));
    }

    public void emitNonUniquePriorityListError(ScriptParser parser, String namespaceName) throws SemanticErrorException {
        emitSimpleError(parser, format("priority list contains namespace '%s' more than once", namespaceName));
    }

    public void emitEventNoParametersError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "event should have no parameters");
    }

    public void emitAmbiguousNameError(ScriptParser parser, List<LogicsModule> modules, String name) throws SemanticErrorException {
        String msg = String.format("ambiguous name '%s', list of modules:", name);
        for (int i = 0; i < modules.size(); i++) {
            if (i > 0) {
                msg = msg + ", ";
            }
            msg = msg + " " + modules.get(i).getName() + " (namespace " + modules.get(i).getNamespace() + ")";
        }
        emitSimpleError(parser, msg);
    }

    public void emitAmbiguousPropertyNameError(ScriptParser parser, List<FoundItem<LAP<?, ?>>> foundItems, String name) throws SemanticErrorException {
        StringBuilder msg = new StringBuilder(String.format("ambiguous name '%s', was found in modules:", name));
        for (FoundItem<LAP<?, ?>> item : foundItems) {
            msg.append("\n\t").append(item.toString());                
        }
        emitSimpleError(parser, msg.toString());
    }

    public void emitNeighbourPropertyError(ScriptParser parser, String name1, String name2) throws SemanticErrorException {
        emitSimpleError(parser, format("properties '%s' and '%s' should be in one group", name1, name2));
    }

    public void emitNamespaceNameError(ScriptParser parser, String namespaceName) throws SemanticErrorException {
        emitSimpleError(parser, format("namespace name '%s' contains underscore character", namespaceName));
    }

    public void emitDuplicateClassParentError(ScriptParser parser, String className) throws SemanticErrorException {
        emitSimpleError(parser, format("class '%s' is a parent already", className));
    }

    public void emitEvalExpressionError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "ACTION EVAL expression should be a string");
    }

    public void emitChangeClassWhereError(ScriptParser parser, String paramName) throws SemanticErrorException {
        emitSimpleError(parser, format("local param '%s' must be used in WHERE clause", paramName));
    }

    public void emitAddObjToPropertyError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "TO clause should use only local parameters introduced in WHERE clause");
    }

    public void emitAddObjToPropertyMissingParamError(ScriptParser parser, String paramName) throws SemanticErrorException {
        emitSimpleError(parser, format("local param '%s' introduced in WHERE clause must be used in TO clause", paramName));
    }

    public void emitWrongPropertyParametersError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("wrong parameters are passed to the property '%s'", propertyName));
    }

    public void emitWrongPropertyParameterError(ScriptParser parser, String paramName, String paramClass, String actualParamClass) throws SemanticErrorException {
        emitSimpleError(parser, format("parameter '%s' of class '%s' has actual class '%s'", paramName, paramClass, actualParamClass));
    }
    
    // the name is null for an expression: f(b, a)
    public void emitComputedPropertyChangeError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("%s can't be changed, its value is computed: change what it is computed from", getChangedName(propertyName)));
    }

    // the same of CHANGE in INPUT and DIALOG, where the name is null for name(customer(i)) and f(1) too. target is what has to be given instead.
    // CHANGE = f(...) is not advised where CHANGE has no expression: with the initial value left as it is, of another class
    // (OBJECTS c = name(customer(i)) CHANGE = customer(i)), the dialog doesn't open, and NULL is written to f
    public void emitComputedInputChangeError(ScriptParser parser, String propertyName, String target) throws SemanticErrorException {
        emitSimpleError(parser, format("CHANGE can't write to %s, its value is computed: give %s, or add NOCHANGE and write the result in DO", getChangedName(propertyName), target));
    }

    public static final String CHANGE_EXPR_TARGET = "CHANGE a property that can be changed (= f(...))";
    public static final String INPUT_VALUE_TARGET = "the input an initial value that can be changed (INPUT alias = f(...))";

    public static String getDialogValueTarget(String objectName) {
        return format("the object an initial value that can be changed (%s = f(...))", getDialogObject(objectName));
    }

    // objectName is null for the form of a class, which has no OBJECTS
    private static String getDialogObject(String objectName) {
        return objectName != null ? "OBJECTS " + objectName : "DIALOG LIST/EDIT Class";
    }

    private static String getChangedName(String propertyName) {
        return propertyName != null ? "property '" + propertyName + "'" : "the expression";
    }

    public void emitOnlyDataPropertyIsAllowedError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("'%s' is only allowed to be DATA property", propertyName));
    }

    public void emitColorComponentValueError(ScriptParser parser) throws SemanticErrorException {
        emitOutOfRangeError(parser, "color component", 0, 255);
    }

    public void emitOutOfRangeError(ScriptParser parser, String valueType, int lbound, int rbound) throws SemanticErrorException {
        emitSimpleError(parser, format("%s is out of range (%d-%d)", valueType, lbound, rbound));
    }

    public void emitIntegerValueError(ScriptParser parser, String literalText) throws SemanticErrorException {
        emitSimpleError(parser, format("absolute value of INTEGER constant '%s' should be less than 2147483648 (2^31), use LONG or NUMERIC instead", literalText));
    }

    public void emitLongValueError(ScriptParser parser, String literalText) throws SemanticErrorException {
        emitSimpleError(parser, format("absolute value of LONG constant '%s' should be less than 2^63, use NUMERIC instead", literalText));
    }

    public void emitDoubleValueError(ScriptParser parser, String literalText) throws SemanticErrorException {
        emitSimpleError(parser, format("double constant '%s' is out of range", literalText));
    }

    public void emitNumericValueError(ScriptParser parser, String literalText) throws SemanticErrorException {
        emitSimpleError(parser, format("numeric constant '%s' is out of range", literalText));
    }

    public void emitDateDayError(ScriptParser parser, int y, int m, int d) throws SemanticErrorException {
        emitSimpleError(parser, format("wrong date %04d-%02d-%02d", y, m, d));
    }

    public void emitAbstractCaseImplError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "abstract CASE implementation needs WHEN ... THEN block");
    }

    public void emitAbstractNonCaseImplError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "WHEN ... THEN block should be used only with CASE abstract");
    }
    
    public void emitIndexWithoutPropertyError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "index should contain at least one property");
    }
    
    public void emitIndexPropertiesNonEqualParamsCountError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "properties in INDEX statement should have the same number of parameters");    
    }

    public void emitIndexParametersError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "all parameters that can be found in INDEX statement should be passed to every property in INDEX statement");
    }
     
    public void emitShouldBeStoredError(ScriptParser parser, String propertyName) throws SemanticErrorException {
        emitSimpleError(parser, format("property '%s' should be materialized", propertyName));
    }

    public void emitIndexPropertiesDifferentTablesError(ScriptParser parser, String firstPropName, String secondPropName) throws SemanticErrorException {
        emitSimpleError(parser, format("properties '%s' and '%s' should be in one table to create index", firstPropName, secondPropName));
    }
    
    public void emitObjectOfGroupObjectError(ScriptParser parser, String objName, String groupObjName) throws SemanticErrorException {
        emitSimpleError(parser, format("group object '%s' does not contain object '%s'", groupObjName, objName));
    }

    public void emitNavigatorElementFolderNameError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "navigator folder name should be defined");
    }

    public void emitImportFromWrongClassError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "FROM expression should return FILE or JSON value");
    }

    public void emitExportFromWrongClassError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "TO expression should return FILE or JSON value");
    }

    public void emitPropertyWithParamsExpectedError(ScriptParser parser, String propertyName, String paramClasses) throws SemanticErrorException {
        emitSimpleError(parser, format("property '%s' is expected to have %s signature", propertyName, paramClasses));
    }

    public void emitRecursiveImplementError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "recursive implement");
    }

    public void emitSessionOperatorParameterError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "single parameter could not be a parameter of a session operator");
    }

    public void emitRelationalOperatorClassCommpatibilityError(ScriptParser parser, String leftClassName, String rightClassName) throws SemanticErrorException {
        emitSimpleError(parser, format("value of class '%s' is not comparable with value of class '%s'", leftClassName, rightClassName));
    }

    public void emitClassificationClassCompatibilityError(ScriptParser parser, String valueClassName, String checkClassName) throws SemanticErrorException {
        emitSimpleError(parser, format("value of class '%s' is never of class '%s': AS and IS only check the class of a value, className(expr) converts it to a built-in one", valueClassName, checkClassName));
    }

    public void emitUseNullInsteadOfFalseError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "use NULL instead of FALSE");
    }

    public void emitComparisonWithNullError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "a comparison with NULL is always NULL: use NOT x to check that x is NULL, x itself to check that it is not");
    }

    public void emitEvalModuleError(ScriptParser parser, String prefix) throws SemanticErrorException {
        emitSimpleError(parser, prefix + " cannot be used in EVAL module");
    }

    public void emitSignatureParamError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "all params should have explicit classes defined");
    }

    public void emitShowInContainerError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "SHOW IN is supported only for container, not component");
    }

    public void emitRoundTypeError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "ROUND is supported only for NUMERIC, INTEGER, LONG and DOUBLE");
    }

    public void emitRoundScaleTypeError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "ROUND scale param should be INTEGER");
    }

    public void emitMatchTypeError(ScriptParser parser, boolean right) throws SemanticErrorException {
        emitSimpleError(parser, "MATCH" + " " + (right ? "right" : "left") + " param should be string, tsquery or tsvector");
    }

    public void emitLikeTypeError(ScriptParser parser, boolean right) throws SemanticErrorException {
        emitSimpleError(parser, "LIKE " + (right ? "right" : "left") + " param should be string");
    }

    public void emitMapTileProviderNotSupportedError(ScriptParser parser, String mapTileProvider, List<String> supportedMapTileProviders) throws SemanticErrorException {
        emitSimpleError(parser, format("'%s' is not supported map option definition, use on of: %s", mapTileProvider, supportedMapTileProviders));
    }

    public void emitSimpleError(ScriptParser parser, String message) throws SemanticErrorException {
        emitSimpleError(parser, message, null);
    }

    public void emitSimpleError(ScriptParser parser, String message, String referencedName) throws SemanticErrorException {
        if (parser.getCurrentParser() != null) {
            SemanticErrorException e = new SemanticErrorException(parser.getCurrentParser().input);
            e.rawMessage = message;
            e.position = getPosition(parser, e);
            // Still readable here: the rules whose dynamic scope holds topName are unwound only once this exception is
            // on its way out
            String topName = parser.getCurrentParser().getCurrentDebugPoint().topName;
            e.declaredName = topName != null ? topName : parser.getDeclaredName();
            e.referencedName = referencedName;
            emitSemanticError(getSemanticRecognitionErrorText(message + "\n", parser, e), e);
        } else {
            throw new ScriptErrorException(message);
        }
    }

    // objectName is null for the form of a class, which has no OBJECTS
    public void emitDialogObjectNothingToChangeError(ScriptParser parser, String objectName) throws SemanticErrorException {
        emitSimpleError(parser, format("%s of DIALOG has no property to change or to filter by: give CHANGE or CONSTRAINTFILTER " +
                "a property (= f(...)), or, with no expression there, give the object an initial value that is a property (%s = f(...))",
                objectName != null ? "object '" + objectName + "'" : "the object", getDialogObject(objectName)));
    }

    public void emitObjectInputNotInDialogError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "INPUT / CHANGE of an object can be specified only in DIALOG: SHOW, PRINT, EXPORT and JSON take only the value of the object (= expr [NULL])");
    }

    public void emitObjectWithoutValueError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "the object has no value: SHOW, PRINT, EXPORT and JSON need one (= expr [NULL]), only DIALOG takes an object without it");
    }

    public void emitInputNothingToChangeError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "INPUT has no property to change or to filter by: give CHANGE a property (CHANGE = f(...)), " +
                "or, with no expression there, give the input an initial value that is a property (INPUT alias = f(...))");
    }

    public void emitListWithoutObjectError(ScriptParser parser, String objectName) throws SemanticErrorException {
        emitSimpleError(parser, format("LIST does not use '%s', the object being chosen: LIST is the value shown for each object offered, as name(%s), and one that is the same for all of them" +
                " tells none from another; a condition on the objects offered is given in WHERE of INPUT or in FILTERS of DIALOG", objectName, objectName));
    }

    public void emitInputWhereWithoutListError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "WHERE chooses among the values of the expression in LIST, and this INPUT has no such expression: add one, as in LIST name(Class o) WHERE condition(o);" +
                " if LIST is an action, check the condition in the action");
    }

    // objectName - the object being chosen, null for a value of a built-in class
    public void emitInputWhereWithoutObjectError(ScriptParser parser, String objectName) throws SemanticErrorException {
        emitSimpleError(parser, objectName != null ?
                format("WHERE is no condition on '%s', the object being chosen, so it is the same for all the objects offered: use the object, not by itself but as in 'condition(%s)' or 'condition AND %s IS Class', or check the condition with IF before INPUT", objectName, objectName, objectName) :
                "WHERE is no condition on a parameter of the expression in LIST, so it is the same for all the values offered: use a parameter, not by itself but as in LIST name(Class o) WHERE condition(o)," +
                        " or, to offer the values only if the condition is met, write it in LIST, as in LIST name(Class o) IF condition");
    }

    public void emitDialogListError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "LIST can be given only in a DIALOG that asks for one object, of a custom class and alone in its object group: only such an object can be typed in without opening the form");
    }

    public void emitListOfObjectsError(ScriptParser parser, String objectName) throws SemanticErrorException {
        emitSimpleError(parser, format("the value of LIST must be of a built-in class: LIST is the value shown for each object offered, as name(%s), not an object", objectName));
    }

    public void emitNotPrimitiveTypeInListError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "The action in LIST can only be used for built-in types");
    }

    public void emitUnableToResolveUserFilterPropertyError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "Unable to resolve user filter property");
    }

    public void emitUnableToResolveUserOrderPropertyError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "Unable to resolve user order property");
    }

    // namesWithObjects - the names on the form of the properties with this name, as name(objects)
    public void emitNotFormPropertyError(ScriptParser parser, String name, List<String> namesWithObjects) throws SemanticErrorException {
        if (namesWithObjects.isEmpty())
            emitSimpleError(parser, format("'%s' is neither an object of the form nor a property on it: a property on the form is named with its objects, as %s(...), or by its alias", name, name));
        else
            emitSimpleError(parser, format("'%s' is not a property on the form: use %s or the alias of the form property", name, String.join(" or ", namesWithObjects)));
    }

    public void emitObjectFilterError(ScriptParser parser, String objectName) throws SemanticErrorException {
        emitSimpleError(parser, format("object '%s' is not a filter: a filter is a condition on the objects of the form, a property or an expression of them", objectName));
    }

    public void emitOrderWithoutObjectsError(ScriptParser parser) throws SemanticErrorException {
        emitSimpleError(parser, "an order that uses no object of the form orders nothing: its value is the same for all the rows; order by a property or an expression of the group's objects");
    }

    // a fixed filter - of a form or of the operator that opens it - is applied to the lowest object group among those it uses
    public void emitFixedFilterWithoutObjectsError(ScriptParser parser, String hidingParam) throws SemanticErrorException {
        emitSimpleError(parser, "a filter that uses no object of the form has no object group to filter; " +
                (hidingParam != null ? format("'%s' here is the parameter, which hides the object of the form with the same name: rename the parameter", hidingParam) :
                        "use an object of the group, as in 'condition AND o IS Class'") +
                ", or check the condition with IF where the form is used");
    }

    public void emitUserFilterWithoutGroupError(ScriptParser parser, String property) throws SemanticErrorException {
        emitSimpleError(parser, format("property '%s' cannot have a user filter: it is drawn in no object group of the form, and a user filter selects rows of the group its property is drawn in;" +
                " use a property of the group's objects, or draw this one in the group with DRAW", property));
    }

    public void emitActionNotOnFormError(ScriptParser parser, String action) throws SemanticErrorException {
        emitSimpleError(parser, format("action '%s' is not on the form: an action cannot be used in an expression, it can only be the name of an action on the form", action));
    }

    // kind - filter or order
    public void emitFixedActionError(ScriptParser parser, String action, String kind) throws SemanticErrorException {
        emitSimpleError(parser, format("action '%s' cannot be a fixed %s: an action cannot be used in an expression", action, kind));
    }
}
