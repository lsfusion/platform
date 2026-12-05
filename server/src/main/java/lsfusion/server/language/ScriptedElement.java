package lsfusion.server.language;

import lsfusion.server.physics.dev.debug.DebugInfo;

/**
 * An element of the logics a statement declares by a name: a property, an action, a form, a class, a group, a table, a
 * window, a navigator element, a metacode. It keeps that statement - its text and where it starts. An element no
 * statement declares keeps neither.
 */
public interface ScriptedElement {

    // the name with the namespace, a property's and an action's with the signature too; none of an element made without
    // a name - a property and an action of an expression, a form, a group and a table the platform makes
    String getCanonicalName();

    // the text of the statement that declares the element; of a metacode - of its body
    String getScript();

    // where that statement starts
    DebugInfo.DebugPoint getDebugPoint();
}
