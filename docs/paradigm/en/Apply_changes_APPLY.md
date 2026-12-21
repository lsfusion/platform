---
slug: "/Apply_changes_APPLY"
title: 'Apply changes (APPLY)'
---

The *apply changes* operator saves all changes made to the database, and also triggers the handling of all synchronous global [events](Events.md).

For this operator you can also define an *applied* action — it runs before event handling is triggered, but inside the same transaction. Execution within a single transaction increases performance and integrity, but a [cancel](Cancel_changes_CANCEL.md) rolls back the applied action's changes as well. Because the apply transaction may be retried automatically after an update conflict, deadlock, or timeout, the applied action may be executed more than once and should not perform irreversible side effects outside the platform (such as sending emails or making remote calls).

If the session is not [nested](New_session_NEWSESSION_NESTEDSESSION.md#nested), the apply is performed in the following order:

1.  Before the transaction starts, the remaining local [event](Events.md) handlers of the session are executed.
2.  Inside the transaction, the applied action (if defined) runs first, followed — in the order of dependencies between them — by the handlers of synchronous global events, [constraint](Constraints.md) checks, and [materialization](Materializations.md) updates, after which the changes are written to the database tables (subject to the [deferred execution of actions](New_session_NEWSESSION_NESTEDSESSION.md)).
3.  When all the handlers have run and the changes have been written, the transaction is committed.

When a [form](Form_events.md) session is saved, the handlers of the form `APPLY` event are executed as applied actions, while the `APPLY BEFORE` and `APPLY AFTER` form events are executed outside the transaction — before it starts and after it successfully ends, respectively.

The apply operation itself can be canceled by the [cancel changes](Cancel_changes_CANCEL.md) operator running during the apply transaction — for example, inside the applied action or inside an event handler. The result of the apply is reflected in the `System.canceled[]` property: `TRUE` if the apply was canceled, `NULL` otherwise. After a successful apply the session is cleared — its accumulated changes are discarded since they are now in the database. After a canceled apply the session is preserved — how its changes affect later applies is described in [Canceled apply](#canceled). After the operation completes (whether successfully or not), all messages issued during the apply — including those produced by the applied action and by event handlers — are written to the special property `System.applyMessage[]`. They are written in addition to being shown: the user sees the messages as usual — for example, the [message](Constraints.md#message) about a violated constraint is shown as a dialog — and `System.applyMessage[]` only keeps their text.

At the start of the transaction, the platform checks the accumulated changes against the classes of the objects they refer to, and drops the rows in which an argument or the value is an object that has since been deleted in the database or has changed class there and no longer belongs to the class declared for that argument or value. On a canceled apply it checks them again. The [working parameter](Working_parameters.md) `disableCheckDataClasses` (`false` by default) turns this check off - a diagnostic fallback, since without it an apply can carry changes for objects that no longer exist.

Every apply also creates an object of the `System.Session` class and writes the session properties the [journals](Journals_and_logs.md) read from it, `System.currentSession[]` among them. The working parameter `createSessionObjects` (`true` by default) is what does that. With it off those writes do not happen, and with them goes the session part of the journals - `System.currentSession[]` then stays `NULL`.

The apply transaction is atomic: a database error or a [constraint](Constraints.md) violation also rolls it back, returning the session and the database to their pre-apply state. By default the transaction uses the database's default isolation level. For a particular apply the platform also allows requesting the strictest *serializable* isolation level when stronger guarantees against concurrent applies are needed.

As with other session management operators, you can explicitly specify [nested local properties](Session_management.md#nested) for the apply changes operator, which will preserve their changes after the operator is executed.

:::warning
This operator works differently if executed inside a [nested session](New_session_NEWSESSION_NESTEDSESSION.md#nested): in this case, all changes are copied back to the session in which the nested session is nested (and changes are not saved to the database).
:::

### Canceled apply {#canceled}

In a session that is not [nested](New_session_NEWSESSION_NESTEDSESSION.md#nested), when the changes made before an apply violate a [constraint](Constraints.md) on a global event (the default), the apply is canceled and leaves them in the session, so every following apply in that session checks them again and, while they still violate it, is canceled too — even an apply with no new changes — until they are corrected or [canceled](Cancel_changes_CANCEL.md). On a form, a rejected value thus stays in the form's session: the form keeps showing it, and every later apply of that session is canceled. A form opened in the session of the form or the action it is opened from leaves its rejected changes there too: closing it does not cancel them. If the violated constraint is checked only in the sessions of this form (its [event](Events.md) occurs only if the session belongs to the form), an apply of that session made while the form is not open in it does not check the constraint and can save the rejected changes.

To keep a rejected change out of the form's session, an action that saves each change as soon as it is made, such as a handler of the [change event](Form_events.md#property) of a property on a form, can:

- make the change and apply it in a [new session](New_session_NEWSESSION_NESTEDSESSION.md), if the change does not depend on the unsaved changes of the form's session: of these changes, a new session sees only those of [nested](Session_management.md#nested) local properties. The rejected change is then discarded together with that session, and the form's session keeps its other unsaved changes. The result of the apply, `System.canceled[]` and `System.applyMessage[]`, is then read inside the new session: these are local properties, and the apply writes them in the session it is executed in. A new session does not belong to the form unless this is specified for it, so the [events](Events.md) that occur only in the sessions of the form do not occur in it, and the constraints on these events are not checked;
- cancel the changes of the session after its apply is canceled, where all the changes of the form's session may be saved or lost together: canceling discards all of them, not only the rejected one, and resets the local properties of the session, except those nested for canceling, to `NULL`.

A canceled apply does not stop the action that executes it, and each completed execution of the apply changes operator overwrites `System.canceled[]` and `System.applyMessage[]` of its session, so after several applies in a row they describe only the last one. If an earlier apply was canceled and its changes are still in the session, a later apply checks them again together with its own changes, and its message may name a constraint violated by the later changes instead of the one the earlier apply was canceled for, since the constraints that follow a violated one in the execution order are not checked. So an action that applies changes several times in a row can tell which apply was canceled by reading `System.canceled[]` right after each one. After a canceled apply, the action can cancel the changes before going on — reading `System.applyMessage[]` first if the message is needed, since canceling resets this property too — or end there, if its session ends together with the action: a new session, for example, or the session of a [call from an external system](Access_from_an_external_system.md) without the `session` parameter.

### Language

To declare an action that applies changes, use the [`APPLY` operator](../language/APPLY_operator.md).

### Examples

```lsf
CLASS Sku;
id = DATA INTEGER (Sku);

in = DATA LOCAL BOOLEAN (Sku);
applyIn()  {
    in(Sku s) <- TRUE WHERE id(s) = 123;
    APPLY NESTED (in[Sku]) {};
    IF canceled() THEN
        MESSAGE applyMessage();
    FOR in(Sku s) DO
        MESSAGE id(s); // shows '123'
}

calculateInTransaction()  {
    APPLY {
        id(Sku s) <- (GROUP MAX id(Sku ss)) (+) 1; // putting down a new code inside the transaction
    }
}

price = DATA NUMERIC[10,2] (Sku);
discount = DATA NUMERIC[5,2] (Sku);
CONSTRAINT price(Sku s) < 0 MESSAGE 'The price cannot be negative';
CONSTRAINT discount(Sku s) > 100 MESSAGE 'The discount cannot exceed 100%';

// saves the change at once, and a rejected change does not stay in the form's session
changePrice (Sku s)  {
    INPUT p = NUMERIC[10,2] DO {
        price(s) <- p;
        APPLY;
        IF canceled() THEN
            CANCEL; // discards all changes of the form's session
    }
}

// saves the change at once in a session of its own
changeDiscount (Sku s)  {
    INPUT d = NUMERIC[5,2] DO
        NEWSESSION {
            discount(s) <- d;
            APPLY;
        }
}

FORM prices
    OBJECTS s = Sku
    PROPERTIES(s) id, price ON CHANGE changePrice(s), discount ON CHANGE changeDiscount(s)
;

// several applies in a row: the result of each one is checked right after it
setPriceAndDiscount (NUMERIC[10,2] p, NUMERIC[5,2] d)  {
    price(Sku s) <- p WHERE s IS Sku;
    APPLY;
    IF canceled() THEN
        CANCEL; // otherwise the next apply would check the rejected prices again and be canceled too
    discount(Sku s) <- d WHERE s IS Sku;
    APPLY;
    IF canceled() THEN
        CANCEL; // the rejected discounts do not stay in the session
}
```
