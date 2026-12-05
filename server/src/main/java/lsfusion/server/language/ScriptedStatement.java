package lsfusion.server.language;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.dev.debug.DebugInfo;

/**
 * A statement of a module that declares no element by a name: an event, a calculated event, a constraint, an index.
 * What the logics keeps of such a statement - an event's action, a constraint's property, a table's index - does not
 * tell where the statement starts, and a calculated event and an index not even their module. So the module keeps
 * them, with the properties and actions the statement is made of. An event that names its action
 * (ON name ..., WHEN name = ...) is kept as well: of the statement the action tells only that name.
 */
public class ScriptedStatement {

    public enum Type {
        EVENT, CALCULATED_EVENT, CONSTRAINT, INDEX
    }

    public final Type type;
    public final DebugInfo.DebugPoint debugPoint;
    public final ImList<ActionOrProperty<?>> uses;

    public ScriptedStatement(Type type, DebugInfo.DebugPoint debugPoint, ImList<ActionOrProperty<?>> uses) {
        this.type = type;
        this.debugPoint = debugPoint;
        this.uses = uses;
    }
}
