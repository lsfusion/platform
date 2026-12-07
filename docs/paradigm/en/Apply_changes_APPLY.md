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

The apply operation itself can be canceled by the [cancel changes](Cancel_changes_CANCEL.md) operator running during the apply transaction — for example, inside the applied action or inside an event handler. The result of the apply is reflected in the `System.canceled[]` property: `TRUE` if the apply was canceled, `NULL` otherwise. After a successful apply the session is cleared — its accumulated changes are discarded since they are now in the database. After a canceled apply the session is preserved. After the operation completes (whether successfully or not), all messages issued during the apply — including those produced by the applied action and by event handlers — are written to the special property `System.applyMessage[]`. They are written in addition to being shown: the user sees the messages as usual — for example, the [message](Constraints.md#message) about a violated constraint is shown as a dialog — and `System.applyMessage[]` only keeps their text.

At the start of the transaction, the platform checks the accumulated changes against the classes of the objects they refer to, and drops the rows in which an argument or the value is an object that has since been deleted in the database or has changed class there and no longer belongs to the class declared for that argument or value. On a canceled apply it checks them again. The [working parameter](Working_parameters.md) `disableCheckDataClasses` (`false` by default) turns this check off - a diagnostic fallback, since without it an apply can carry changes for objects that no longer exist.

Every apply also creates an object of the `System.Session` class and writes the session properties the [journals](Journals_and_logs.md) read from it, `System.currentSession[]` among them. The working parameter `createSessionObjects` (`true` by default) is what does that. With it off those writes do not happen, and with them goes the session part of the journals - `System.currentSession[]` then stays `NULL`.

The apply transaction is atomic: a database error or a [constraint](Constraints.md) violation also rolls it back, returning the session and the database to their pre-apply state. By default the transaction uses the database's default isolation level. For a particular apply the platform also allows requesting the strictest *serializable* isolation level when stronger guarantees against concurrent applies are needed.

As with other session management operators, you can explicitly specify [nested local properties](Session_management.md#nested) for the apply changes operator, which will preserve their changes after the operator is executed.

:::warning
This operator works differently if executed inside a [nested session](New_session_NEWSESSION_NESTEDSESSION.md#nested): in this case, all changes are copied back to the session in which the nested session is nested (and changes are not saved to the database).
:::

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
```
