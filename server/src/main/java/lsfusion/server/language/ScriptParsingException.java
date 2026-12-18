package lsfusion.server.language;

public class ScriptParsingException extends RuntimeException {
    // whether the code is not of the grammar, rather than only refers to what is not there or cannot be there
    public final boolean syntax;

    public ScriptParsingException(String message) {
        this(message, false);
    }

    public ScriptParsingException(String message, boolean syntax) {
        super(message);
        this.syntax = syntax;
    }
}
