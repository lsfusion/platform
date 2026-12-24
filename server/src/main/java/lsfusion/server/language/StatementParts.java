package lsfusion.server.language;

import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.server.logics.BusinessLogics;
import org.antlr.runtime.CommonToken;
import org.antlr.runtime.RecognitionException;
import org.antlr.runtime.TokenStream;

import java.util.Stack;

/**
 * What of a statement the given rules of the grammar read : the parser tells of every rule as it starts and as it ends
 * (traceIn and traceOut in LsfLogics.g).
 */
public class StatementParts {

    public static class Part {
        public final String rule;
        public final int start; // in the text of the statement
        public final int end;

        private Part(String rule, int start, int end) {
            this.rule = rule;
            this.start = start;
            this.end = end;
        }
    }

    private final ImSet<String> rules;
    private final Stack<Integer> starts = new Stack<>(); // of the parts being read, one inside another
    private final MList<Part> mParts = ListFact.mList();

    private StatementParts(ImSet<String> rules) {
        this.rules = rules;
    }

    void start(String rule, TokenStream input) {
        if (rules.contains(rule))
            starts.push(((CommonToken) input.LT(1)).getStartIndex());
    }

    void end(String rule, TokenStream input) {
        if (rules.contains(rule)) {
            int start = starts.pop(), end = ((CommonToken) input.LT(-1)).getStopIndex() + 1;
            if (start < end) // a rule of options reads nothing where there are none
                mParts.add(new Part(rule, start, end));
        }
    }

    // the parts of a statement by its text alone, those inside another one before it; none of a text that is not of the
    // grammar
    public static ImList<Part> get(BusinessLogics BL, String code, ImSet<String> rules) {
        StatementParts parts = new StatementParts(rules);
        // a parser is a module's, and keeps where it is : the statement is parsed in a module of its own, of no code
        ScriptingLogicsModule LM = new ScriptingLogicsModule("", BL.LM, BL);
        LM.getErrLog().setModuleId("statement"); // an error is said to be in a module, though nobody is told of this one
        // nothing is created by the statement in the state of the code an IDE expands a metacode into
        LM.getParser().runCode(LM, code, 0, null, null, null, 0, parser -> {
            parser.parseState = ScriptParser.State.GENMETA;
            parser.parts = parts;
            try {
                parser.statement();
            } catch (RecognitionException e) { // of a literal, as of a date of no month : the parts before it are found
            }
        });
        return LM.getErrLog().hasSyntaxError() ? ListFact.<Part>EMPTY() : parts.mParts.immutableList();
    }
}
