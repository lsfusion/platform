package lsfusion.server.language;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.dev.debug.DebugInfo;

/**
 * A statement of a module that declares no element by a name: an event, a calculated event, a constraint, an index, a
 * NAVIGATOR statement, and one that extends an element another statement declares - an implementation of an abstract
 * property or action (+=, +), an aspect of an action (BEFORE, AFTER), EXTEND FORM, DESIGN, EXTEND CLASS, EXTEND WINDOW,
 * HIDE WINDOW. What the logics keeps of such a statement - an event's action, a constraint's property, a table's
 * index, a case of an abstract property, what a form, a class or a window was given - tells neither where the
 * statement is nor its text, and a calculated event and an index not even their module. So the module keeps them, in
 * the order they are made: those of the step of the classes (EXTEND CLASS) first, then the others by the code's order.
 * An event that names its action (ON name ..., WHEN name = ...) is kept as well: of the statement the action tells
 * only that name. A NAVIGATOR statement extends no one element : it makes elements, each keeping its own NEW, and
 * changes others.
 */
public class ScriptedStatement {

    public enum Type {
        EVENT, CALCULATED_EVENT, CONSTRAINT, INDEX, EXTEND, NAVIGATOR
    }

    public final Type type;
    public final DebugInfo.DebugPoint debugPoint;
    public final String script;
    // what an EXTEND statement extends : the other kinds have none
    public final ScriptedElement element;
    // the properties and actions the statement is made of : none of one that works on a form, a class, a window or the
    // navigator - the element has what it uses
    public final ImList<ActionOrProperty<?>> uses;
    // the properties and actions its options name beside those : what an event or a constraint comes AFTER, what a
    // constraint is CHECKED BY
    public final ImList<ActionOrProperty<?>> optionUses;

    public ScriptedStatement(Type type, DebugInfo.DebugPoint debugPoint, String script, ScriptedElement element, ImList<ActionOrProperty<?>> uses, ImList<ActionOrProperty<?>> optionUses) {
        this.type = type;
        this.debugPoint = debugPoint;
        this.script = script;
        this.element = element;
        this.uses = uses;
        this.optionUses = optionUses;
    }
}
