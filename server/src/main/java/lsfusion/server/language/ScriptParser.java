package lsfusion.server.language;

import com.google.common.base.Throwables;
import lsfusion.base.ExceptionUtils;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.server.base.controller.stack.ExecutionStackAspect;
import lsfusion.server.logics.event.PrevScope;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import org.antlr.runtime.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import java.util.function.Consumer;

public class ScriptParser {
    public enum State {PRE, META_CLASS_TABLE, MAIN, METADECL, GENMETA}

    private State currentState = null;
    private Stack<ParserInfo> parsers = new Stack<>();

    /** Количество строк в развернутых метакодах во всем файле выше. Используется для определения номера строки
     * в файле с развернутыми метакодами в случае, если на самом деле метакоды свернуты      */
    private int globalExpandedLines = 0;
    
    /** Количество строк в развернутых полностью метакодах выше по стеку. Например, при использовании нескольких 
     * метакодов на одном уровне. Считается внутри метакода, если мы сейчас не внутри метакода, то равно 0  */ 
    private int currentExpandedLines = 0;
    
    /** Суммируются относительные позиции развернутых метакодов выше по стеку. Определяется общий сдвиг парсящихся 
     * сейчас метакодов  */
    private int currentExpansionLine = 0;
    
    private boolean insideMetaDecl = false;
    private int prevMetaToken;
    private List<Pair<String, Boolean>> metaTokens;

    /** Определяет интерпретируется ли сейчас код сформированный "неразвернутым" в IDE метакодом. Если равен true, 
     * то не нужно создавать делегаты для отладчика */
    private boolean insideNonEnabledMeta = false;

    /** What the statement being parsed declares, read when an error is raised. Only the statements with no dynamic scope
     * of their own report it here - a property or an action statement keeps the name in its grammar rule instead. */
    private String declaredName = null;

    public void setDeclaredName(String name) {
        declaredName = name;
    }

    public String getDeclaredName() {
        return declaredName;
    }

    /** A semantic error unwinds the whole ANTLR rule stack in one throw, leaving everything kept outside those rule
     * frames wherever the error found it. Recovering at the next statement without putting it back would report every
     * later error of the module at the wrong file and line, or trip the asserts in leaveMetaDeclState and dropPrevScope. */
    public static class RecoveryPoint {
        private final PrevScope prevScope;
        private final String declaredName;
        private final int parsersSize;
        private final State currentState;
        private final int globalExpandedLines;
        private final int currentExpandedLines;
        private final int currentExpansionLine;
        private final boolean insideMetaDecl;
        private final int prevMetaToken;
        private final List<Pair<String, Boolean>> metaTokens;
        private final boolean insideNonEnabledMeta;
        private final boolean insideFormOrDesignStatement;
        private final int prevFormOrDesignStatementToken;
        private final List<String> formOrDesignStatementTokens;

        private RecoveryPoint(ScriptParser parser, ScriptingLogicsModule LM) {
            prevScope = LM.getPrevScope();
            declaredName = parser.declaredName;
            parsersSize = parser.parsers.size();
            currentState = parser.currentState;
            globalExpandedLines = parser.globalExpandedLines;
            currentExpandedLines = parser.currentExpandedLines;
            currentExpansionLine = parser.currentExpansionLine;
            insideMetaDecl = parser.insideMetaDecl;
            prevMetaToken = parser.prevMetaToken;
            metaTokens = parser.metaTokens;
            insideNonEnabledMeta = parser.insideNonEnabledMeta;
            insideFormOrDesignStatement = parser.insideFormOrDesignStatement;
            prevFormOrDesignStatementToken = parser.prevFormOrDesignStatementToken;
            formOrDesignStatementTokens = parser.formOrDesignStatementTokens;
        }
    }

    public RecoveryPoint markRecoveryPoint(ScriptingLogicsModule LM) {
        return new RecoveryPoint(this, LM);
    }

    public void restoreRecoveryPoint(RecoveryPoint point, ScriptingLogicsModule LM) {
        LM.restorePrevScope(point.prevScope);
        declaredName = point.declaredName;
        while (parsers.size() > point.parsersSize)
            parsers.pop();
        currentState = point.currentState;
        globalExpandedLines = point.globalExpandedLines;
        currentExpandedLines = point.currentExpandedLines;
        currentExpansionLine = point.currentExpansionLine;
        insideMetaDecl = point.insideMetaDecl;
        prevMetaToken = point.prevMetaToken;
        metaTokens = point.metaTokens;
        insideNonEnabledMeta = point.insideNonEnabledMeta;
        insideFormOrDesignStatement = point.insideFormOrDesignStatement;
        prevFormOrDesignStatementToken = point.prevFormOrDesignStatementToken;
        formOrDesignStatementTokens = point.formOrDesignStatementTokens;
    }

    public void initParseStep(ScriptingLogicsModule LM, CharStream stream, State state) throws RecognitionException {
        LsfLogicsLexer lexer = new LsfLogicsLexer(stream);
        LsfLogicsParser parser = new LsfLogicsParser(new CommonTokenStream(lexer));

        parser.self = LM;
        parser.parseState = state;

        lexer.self = LM;
        lexer.parseState = state;

        globalExpandedLines = 0;
        currentExpandedLines = 0;
        currentState = state;
        parsers.push(new ParserInfo(parser, null, null,null, 0));
        try {
            if (state == State.PRE) {
                parser.moduleHeader();
            } else {
                parser.script();
            }
        } catch (Throwable t) {
            DebugInfo.DebugPoint cdg = parser.getCurrentDebugPoint();
            ExecutionStackAspect.setExceptionStackString("Error during parsing at " + getLsfConsoleLink(cdg.moduleName, cdg.line, cdg.offset, 0));
            throw ExceptionUtils.propagate(t, RecognitionException.class);
        } finally {
            parsers.pop();
            currentState = null;
        }
    }

    public String getLsfConsoleLink(String moduleId, int line, int position, int lineShift) {
        return getCurrentScriptPath(moduleId, line, lineShift, "\n\t\t\t") + ":" + position;
    }

    public void runMetaCode(ScriptingLogicsModule LM, String code, int metaLineNumber, String metaModuleName, String callString, 
                            int lineNumberBefore, int lineNumberAfter, boolean enabledMeta) throws RecognitionException {
        runCode(LM, code, metaLineNumber, metaModuleName, callString, lineNumberBefore, parser -> {
            try {
                assert !insideMetaDecl;

                //lineNumber is 1-based
                currentExpansionLine += lineNumberAfter - 1;

                boolean isTopParser = parsers.size() == 2; // for meta decl parsing it doesn't matter; 2 because we already pushed lastParser

                if (!enabledMeta && isTopParser) {
                    insideNonEnabledMeta = true;
                }
                int expandedLinesBefore = globalExpandedLines;

                parser.metaCodeParsingStatement();

                // at each step that runs a metacode, the one of the classes too : where a class, a table of a metacode is
                // declared is a line of this count
                int codeLinesCnt = linesCount(code);
                globalExpandedLines += codeLinesCnt - 1;

                if (isTopParser) {
                    currentExpandedLines = 0;
                    // expanded in the file : its lines, with those of the metacodes inside it, are the file's own, which the
                    // code below it is already counted with
                    if (enabledMeta)
                        globalExpandedLines = expandedLinesBefore;
                } else {
                    currentExpandedLines += codeLinesCnt - 1;
                }

                if (!enabledMeta && isTopParser) {
                    insideNonEnabledMeta = false;
                }

                currentExpansionLine -= lineNumberAfter - 1;

            } catch (RecognitionException e) {
                throw Throwables.propagate(e);
            }
        });
    }

    public ScriptingLogicsModule.LPWithParams runStringInterpolateCode(ScriptingLogicsModule LM, String code, String moduleName, int lineNumber, List<ScriptingLogicsModule.TypedParameter> context, ScriptingLogicsModule.ActionStatementContext actions, boolean dynamic) {
        Result<ScriptingLogicsModule.LPWithParams> result = new Result();

        runCode(LM, code, 0, moduleName, "", lineNumber, parser -> {
            try {
                result.set(parser.propertyExpression(context, actions, dynamic));
            } catch (RecognitionException e) {
                throw Throwables.propagate(e);
            }
        });

        return result.result;
    }

    public void runCode(ScriptingLogicsModule LM ,String code, int metaLineNumber, String metaModuleName, String callString,
                            int lineNumberBefore, Consumer<LsfLogicsParser> consumer) {
        LsfLogicsLexer lexer = new LsfLogicsLexer(new ANTLRStringStream(code));
        LsfLogicsParser parser = new LsfLogicsParser(new CommonTokenStream(lexer));

        lexer.self = LM;
        lexer.parseState = currentState;

        parser.self = LM;
        parser.parseState = currentState;

        ParserInfo lastParser = new ParserInfo(parser, metaLineNumber, metaModuleName, callString, lineNumberBefore);

        parsers.push(lastParser);
        try {
            consumer.accept(parser);
        } finally {
            parsers.pop();
        }
    }
    
    private int linesCount(String code) {
        int count = 1;
        for (int i = 0; i < code.length(); i++) {
            if (code.charAt(i) == '\n') {
                count++;
            }
        }
        return count;
    }

    public boolean isInsideMetaDecl() {
        return insideMetaDecl;
    }

    public void enterMetaDeclState() {
        insideMetaDecl = true;
        // only the metaclass pass declares the fragment, the main one harvested the body and threw it away : it is left
        // without a list at all, so a consumer that forgets to check the pass gets an NPE and not a silently empty body
        metaTokens = currentState == State.META_CLASS_TABLE ? new ArrayList<>() : null;

        markMetaDeclCode(")");
    }
    public void grabMetaDeclCode() {
        if(!insideMetaDecl || metaTokens == null)
            return;

        Parser curParser = getCurrentParser();
        int newToken = curParser.input.index();
        for(int i = prevMetaToken; i < newToken; i++) {
            Token lt = curParser.input.get(i);
            int type = lt.getType();
            metaTokens.add(new Pair<>(lt.getText(), type == LsfLogicsParser.STRING_LITERAL || type == LsfLogicsParser.ID));
        }
        prevMetaToken = newToken;
    }
    public void skipMetaDeclCode() {
        if(!insideMetaDecl)
            return;

        markMetaDeclCode("}");
    }
    private void markMetaDeclCode(String prevToken) {
        Token braceToken = getCurrentParser().input.LT(-1);
        assert braceToken.getText().equals(prevToken);
        prevMetaToken = braceToken.getTokenIndex() + 1; // we want to include spaces / comments after prevToken
    }

    public List<Pair<String, Boolean>> leaveMetaDeclState() {
        assert insideMetaDecl;

        grabMetaDeclCode();
        
        List<Pair<String, Boolean>> result = metaTokens;

        metaTokens = null;
        insideMetaDecl = false;

        return result;
    }

    public boolean isInsideMetacode() {
        return parsers.size() > 1;
    }

    private boolean insideFormOrDesignStatement = false;
    private int prevFormOrDesignStatementToken;
    private List<String> formOrDesignStatementTokens;
    public void enterFormOrDesignStatementState() {
        insideFormOrDesignStatement = true;
        // same as for the metacode body above : only the main pass keeps the statement text
        formOrDesignStatementTokens = currentState == State.MAIN ? new ArrayList<>() : null;
        markFormOrDesignStatementCode();
    }

    public void grabFormOrDesignStatementCode() {
        if(!insideFormOrDesignStatement || formOrDesignStatementTokens == null)
            return;

        Parser curParser = getCurrentParser();
        int newToken = curParser.input.index();
        for(int i = prevFormOrDesignStatementToken; i < newToken; i++) {
            formOrDesignStatementTokens.add(curParser.input.get(i).getText());
        }
        prevFormOrDesignStatementToken = newToken;
    }

    private void markFormOrDesignStatementCode() {
        Token prevToken = getCurrentParser().input.LT(-1);
        prevFormOrDesignStatementToken = prevToken != null ? prevToken.getTokenIndex() + 1 : 0;
    }

    public List<String> leaveFormOrDesignStatementState() {
        grabFormOrDesignStatementCode();

        List<String> result = formOrDesignStatementTokens;

        formOrDesignStatementTokens = null;
        insideFormOrDesignStatement = false;

        return result;
    }

    public LsfLogicsParser getCurrentParser() {
        if(parsers.size() > 0)
            return getCurrentParserInfo().getParser();
        return null;
    }

    public ParserInfo getCurrentParserInfo() {
        return parsers.lastElement();
    }

    public boolean isInsideNonEnabledMeta() {
        return insideNonEnabledMeta;
    }

    // lineShift : the lines of the module's text before its code - the header a code compiled while the server runs is
    // wrapped in -, which a line of the module leaves out : of the code, of a metacode the code declares. A metacode
    // another module declares, and a string the code interpolates (no module), count lines of their own
    public String getCurrentScriptPath(String moduleName, int lineNumber, int lineShift, String separator) {
        StringBuilder path = new StringBuilder();

        for (int i = 0; i < parsers.size(); i++) {
            String curModuleName = i == 0 ? moduleName : parsers.get(i).getMetacodeDefinitionModuleName();
            path.append(curModuleName);
            path.append(":");

            int curLineNumber = lineNumber;
            if (i+1 < parsers.size()) {
                curLineNumber = parsers.get(i+1).getLineNumber();
            }
            if (i > 0) {
                curLineNumber += parsers.get(i).getMetacodeDefinitionLineNumber() - 1;
            }
            if (lineShift != 0 && moduleName.equals(curModuleName))
                curLineNumber -= lineShift;

            path.append(curLineNumber);
            if (i+1 < parsers.size()) {
                path.append(":");
                path.append("\t");
                path.append(parsers.get(i+1).getMetacodeCallStr());
                path.append(separator);
            }
        }
        return path.toString();
    }

    public DebugInfo.DebugPoint getGlobalDebugPoint(String moduleName, String path, boolean previous) {
        return getGlobalDebugPoint(moduleName, path, previous, null, null);
    }

    public DebugInfo.DebugPoint getGlobalDebugPoint(String moduleName, String path, boolean previous, String topName, LocalizedString topCaption) {
        Token token = getToken(getCurrentParserInfo().getParser(), previous);

        boolean insideNonEnabledMeta = isInsideNonEnabledMeta();

        int globalCurrentLineNumber = (insideNonEnabledMeta ? globalExpandedLines : currentExpandedLines) + currentExpansionLine + token.getLine() - 1;
        int globalPositionInLine = token.getCharPositionInLine();

        int globalExpandedCurrentLineNumber = globalExpandedLines + currentExpansionLine + token.getLine() - 1;

        return new DebugInfo.DebugPoint(moduleName, path, globalCurrentLineNumber, globalPositionInLine, insideNonEnabledMeta, globalExpandedCurrentLineNumber, topName, topCaption);
    }

    public int getCurrentParserLineNumber() {
        Token token = getToken(getCurrentParserInfo().getParser(), false);

        return token.getLine();
    }

    private Token getToken(Parser parser, boolean previous) {
        if (previous) {
            return parser.input.LT(-1);
        }
            
        Token token = parser.input.LT(1);
        if (token.getType() == Token.EOF) {
            token = parser.input.LT(-1);
        }
        return token;
    }
}
