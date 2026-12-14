package lsfusion.server.physics.admin.interpreter;

import lsfusion.base.Pair;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.lambda.set.FullFunctionSet;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.*;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.action.controller.stack.EvalExecutionStack;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.event.Event;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.property.LazyProperty;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;

public class EvalUtils {
    private static final AtomicLong uniqueNameCounter = new AtomicLong(0);

    private static String getUniqueName() {
        return "UNIQUE" + uniqueNameCounter.incrementAndGet() + "NSNAME";
    }

    // code of another shape - a declaration, a statement of a module - fails at the grammar of the run action the code of
    // EVAL ACTION is wrapped into, and the parser's error names only what that grammar expects there. Code the parser
    // reads has the shape : its errors get no note
    private static final String ACTION_CODE_SHAPE = "EVAL ACTION code is the body of an action: action operators and LOCAL declarations, wrapped into a run action. " +
            "An action, a property or a form is declared in the code of EVAL without ACTION (/eval rather than /eval/action), which declares a run action of its own; " +
            "a class, an event or a constraint cannot be declared in either.\n";

    public static Pair<LA, UnaryOperator<ExecutionStack>> evaluateAndFindAction(BusinessLogics BL, EvalScriptingLogicsModule parentLM, String script, boolean action) {
        if(script != null && script.startsWith("\uFEFF"))
            script = script.substring(1);
        EvalScriptingLogicsModule module;
        try {
            module = BL.LM.evaluate(null, action ? EvalActionParser.parse(script) : script, parentLM, false);
        } catch (ScriptParsingException e) {
            if(action && e.syntax)
                throw new ScriptParsingException(e.getMessage() + ACTION_CODE_SHAPE, e.syntax);
            throw e;
        }
        return findAction(module, "run");
    }

    // the name a parameter of a run action has in the code its caller wrote : an action body's `$1` is the parameter
    // the run it is wrapped into names for it (EvalActionParser). A code naming a parameter of its own so, with the
    // wrapper's prefix and a number, is told it as `$1` too: a rare case given up
    public static String getParamName(String name) {
        return name != null && name.matches(EvalActionParser.paramPrefix + "\\d+") ? "$" + name.substring(EvalActionParser.paramPrefix.length()) : name;
    }
    
    private static class WrapResult {
        public int additionalLines;
        public String code;
        
        public WrapResult(String code, int additionalLines) {
            this.code = code;
            this.additionalLines = additionalLines;
        }
    }

    public static EvalScriptingLogicsModule evaluate(BusinessLogics BL, EvalScriptingLogicsModule parentLM, String namespace, String require, String priorities, FormEntity customizedForm, final ImSet<Pair<LP, LogicsModule.LocalPropertyData>> locals, boolean prevEventScope, String script, boolean changesNavigator) {
        String name = getUniqueName();
        WrapResult wrapResult = wrapScript(BL, parentLM, namespace, require, priorities, customizedForm, script, name);
        
        String code = wrapResult.code;
        EvalScriptingLogicsModule module = new EvalScriptingLogicsModule(BL.LM, BL, parentLM, customizedForm, code, changesNavigator);
        module.getErrLog().setLineNumberShift(wrapResult.additionalLines);
        // the module gets its name from its header, so an error before the header is parsed would have no module to point to
        module.getErrLog().setModuleId(name);
        
        module.order = BL.getLogicModules().size() + 1;
        module.visible = FullFunctionSet.instance();
        if(prevEventScope)
            module.setPrevScope(Event.SESSION);
        try { // we need separated runInit, to fail after recovered syntax errors
            module.runInit(ScriptingLogicsModule::initModuleDependencies);
            module.runInit(ScriptingLogicsModule::initMetaAndClasses);
            if(locals != null) {
                for(Pair<LP, LogicsModule.LocalPropertyData> local : locals) {
                    module.addWatchLocalDataProperty(local.first, local.second);
                }
            }
            module.runInit(ScriptingLogicsModule::initMainLogic);
            for(LazyProperty property : module.lazyProps) {
                property.finalizeInit(); // needed at least for lazy properties
                property.finalizeLazyInit();
            }
            // finalize forms task (other elements can't be created in script, but the navigator's, in a copy of the navigator)
            module.markFormsForFinalization();
            for(FormEntity form : module.getAllModuleForms())
                form.finalizeAndPreread();
            module.finalizeAndCheckNavigator();
            // an evaluated script is the only thing that could add a cyclic property dependency after checkRecursionsTask has already run, and then
            // getRecDepends would recurse until the stack ends instead of naming anything. it can't today : events are rejected here, and an abstract
            // is unusable in an eval module (its cases are never finalized, so reading them fails) - which is why there is no check around this.
            // when that abstract limitation is lifted, bring one back : catch StackOverflowError here and run checkRecursions over the module's own
            // properties (BL.getProperties() will not do, an evaluated module is not added to the business logics) - it throws naming the cycle,
            // and if it finds none the overflow was about something else and has to be rethrown as it is
        } finally {
            if(prevEventScope)
                module.dropPrevScope(Event.SESSION);
        }
        return module;
    }

    // the action, and how to wrap the stack it will be run in into a stack of the script's module : past here the module
    // goes on only inside that stack
    public static Pair<LA, UnaryOperator<ExecutionStack>> findAction(EvalScriptingLogicsModule module, String action) {
        try {
            return new Pair<>(module.findAction(module.getNamespace() + '.' + action), upStack -> {
                module.flushWrapped(); // the script's code starts running
                return new EvalExecutionStack(module, upStack);
            });
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw new UnsupportedOperationException(); // should not be since there is no currentParser in module
        } catch (ScriptErrorException e) {  // we don't need stack for ScriptErrorException, since it is obvious, so will convert it to scriptParsingException
            String message = e.getMessage();
            if(message.endsWith(" is not found")) // hack but for now will do
                message = ThreadLocalContext.localize("{eval.script.form.exception.without.run.block}");
            throw new ScriptParsingException(message);
        }
    }

    private static WrapResult wrapScript(BusinessLogics BL, EvalScriptingLogicsModule parentLM, String namespace, String require, String priorities, FormEntity customizedForm, String script, String name) {
        StringBuilder strBuilder = new StringBuilder();
        strBuilder.append("MODULE ");
        strBuilder.append(name);
        strBuilder.append(";\n");
        strBuilder.append("REQUIRE ");
        
        if (require != null) {
            strBuilder.append(require);
        } else {
            boolean isFirst = true;
            for (LogicsModule module : BL.getLogicModules()) {
                if (!isFirst) {
                    strBuilder.append(", ");
                }
                isFirst = false;
                strBuilder.append(module.getName());
            }
            if(parentLM != null)
                strBuilder.append(isFirst ? "" : ", ").append(parentLM.getName());
        }
        strBuilder.append(";\n");
        int additionalLines = 2;
        
        if(priorities != null) {
            strBuilder.append("PRIORITY ");
            strBuilder.append(priorities);
            strBuilder.append(";\n");
            ++additionalLines;
        }

        if(namespace != null) {
            strBuilder.append("NAMESPACE ");
            strBuilder.append(namespace);
            strBuilder.append(";\n");
            ++additionalLines;
        }

        // a statement the script is compiled after - the copy of the form a code customizes -, a line of its own : an
        // error of the script names the script's line
        if(customizedForm != null) {
            strBuilder.append("FORM ").append(customizedForm.getName()).append(" EXTEND FORMS ").append(customizedForm.getCanonicalName());
            strBuilder.append(";\n");
            ++additionalLines;
        }

        strBuilder.append(script);
        return new WrapResult(strBuilder.toString(), additionalLines);
    }

    private static class EvalActionParser {
        private enum State {SCRIPT, PARAM, STRING, COMMENT}

        private static String paramPrefix = "nvbxcz";

        public static String parse(String script) {

            if(script != null) {
                if(!script.endsWith(";")) {
                    script += ";";
                }
                int maxParam = 0;
                StringBuilder result = new StringBuilder();
                StringBuilder currentParam = new StringBuilder();
                State currentState = State.SCRIPT;
                boolean prevSlash = false;
                boolean prevBackSlash = false;

                int i = 0;
                while (i < script.length()) {
                    char c = script.charAt(i);
                    switch (currentState) {
                        case SCRIPT:
                            if (c == '/' && prevSlash) {
                                //comment starts
                                currentState = State.COMMENT;
                                result.append(c);
                            } else if (c == '\'') {
                                //string literal starts
                                currentState = State.STRING;
                                result.append(c);
                            } else if (c == '$') {
                                //param starts
                                currentState = State.PARAM;
                                currentParam = new StringBuilder();
                                break;
                            } else {
                                result.append(c);
                            }
                            break;
                        case PARAM:
                            if (Character.isDigit(c)) {
                                //param continues
                                currentParam.append(c);
                            } else {
                                //param ends
                                result.append(paramPrefix).append(currentParam);
                                int paramIndex = Integer.parseInt(currentParam.toString());
                                if(paramIndex > maxParam)
                                    maxParam = paramIndex;
                                if (c == '/' && prevSlash) {
                                    //comment starts
                                    currentState = State.COMMENT;
                                } else if (c == '\'') {
                                    //string literal starts
                                    currentState = State.STRING;
                                } else {
                                    currentState = State.SCRIPT;
                                }
                                result.append(c);
                            }
                            break;
                        case STRING:
                            if (c == '\'' && !prevBackSlash) {
                                //string literal ends
                                currentState = State.SCRIPT;
                            }
                            result.append(c);
                            break;
                        case COMMENT:
                            if (c == '\n') {
                                //comment ends
                                currentState = State.SCRIPT;
                            }
                            result.append(c);
                            break;
                    }
                    prevSlash = c == '/';
                    prevBackSlash = c == '\\';
                    i++;
                }

                String params = ListFact.consecutiveList(maxParam).toString(index -> paramPrefix + index, ", ");
                return String.format("run(%s) {%s\n};", params, result);
            } else return null;
        }
    }
}
