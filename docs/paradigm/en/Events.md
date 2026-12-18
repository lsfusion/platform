---
slug: "/Events"
title: 'Events'
---

*Events* are a mechanism that allows to execute certain [actions](Actions.md) at certain points in time (these actions shall be called event *handlers*).

### Event types {#type}

There are two types of events:

-   *Synchronous* - occur immediately after a data change.
-   *Asynchronous* - occur at arbitrary points in time as the server manages to complete execution of all defined handlers, and/or after a certain period of time.

In turn, from the perspective of the scope of changes, events can be divided into:

-   *Local* - occur locally for each change session.
-   *Global* - occur globally for the entire database.

Thus, events can be synchronous local, synchronous global, asynchronous local, and asynchronous global. Note that by default global events are synchronous and local events are asynchronous (as the most commonly used combinations). Also, by default, all events are global.

Advantages of synchronous events:

-   If necessary, you can cancel the changes in the handler if, for example, these changes do not meet the necessary conditions.
-   They guarantee greater integrity, since after the changes have been written the user is guaranteed to be working with the updated data.

Advantages of asynchronous events:

-   You can release the user immediately and run the handlers "in the background". This improves system ergonomics. However, it is possible only when updating the data is not critical for the user's further work (for global events, for example, within the next 5-10 minutes, until the server has time to complete the next handling cycle).
-   Handlers are grouped for a large number of changes, including those made by different users (in the case of global events), and, accordingly, are run fewer times, thereby improving the overall system performance.

Advantages of local events:

-   The user sees the results of the event handlers immediately, not only after he has saved to the common database.

Advantages of global events:

-   They provide better performance and integrity, due both to the fact that the handlers are run only after the changes are saved to the common database (that is, significantly less often), and to the use of the numerous DBMS capabilities for working with transactions.

The platform also allows to additionally specify that the event will occur only if the change session belongs to one of the given forms; a form that embeds the contents of one of them, such as the form a [customization code](System_SystemEvents.md) makes, counts as that form. If this is not done, then it must be kept in mind that most of the described events occur very often, so their handlers should not have side effects (for example, showing messages) if there are no changes in the session. Ideally, events should be [simple](Simple_event.md) and should generally be used only to optimize the performance of really complex cases.

When several handlers react to the same change, the order in which they are executed follows the data dependencies between them: a handler that uses data modified by another handler is executed after it. A handler can also be required explicitly to be executed after the specified properties and actions.

Those dependencies are the ones the platform sees in the handlers themselves. The [working parameter](Working_parameters.md) `useCalculatedEventsInEventOrder` (`false` by default) also counts the changes a handler reaches through [calculated events](Calculated_events.md), which orders such handlers more accurately but ties more of them together, so handlers that used to be independent can end up in one cycle. It is read while the logics are being built, so it takes effect only after a server restart.

### Executing local events {#local}

Local event handlers are executed not at the very moment the data is changed, but at the following points of the [change session](Change_sessions.md)'s life:

-   when synchronizing changes with a form open in the [interactive view](Interactive_view.md) - after each data change on the form (if asynchronous local event handling is enabled for the form - after the changes are displayed on the form);
-   by default - when [opening a form](In_an_interactive_view_SHOW_DIALOG.md) in the interactive view;
-   at the beginning of [applying changes](Apply_changes_APPLY.md) - before global events are executed;
-   when creating a [nested session](New_session_NEWSESSION_NESTEDSESSION.md);
-   when the system action `System.executeLocalEvents[]` ([System module](System_System.md)) is called explicitly.

If changes are made outside an interactive form - for example, in an action called [from an external system](Access_from_an_external_system.md) or in the [scheduler](Scheduler.md) - the only one of these points that normally occurs is applying changes. So reading a property right after changing data in the same action returns the value without the local event handlers applied - unlike [calculated events](Calculated_events.md), which are computed on every access to the property. For the handlers to run, the changes must be applied, or `System.executeLocalEvents[]` must be called explicitly.

### Change operators' event mode {#change}

When handling events, [change operators](Change_operators_SET_CHANGED_etc.md) switch to a special mode (called *event* mode): they return changes accumulated since the previous occurrence of the event (or rather, since the end of its handling) instead of changes since the start of the session. For a [local event](#local) the previous occurrence is the end of the previous execution of local events in the session, whichever handlers ran then: the reference point is kept per property and shared by all local event handlers, and it moves forward at the end of every execution of local events, whether or not the condition of a particular handler held for any object. Until local events have been executed for the first time in the session, event mode coincides with the standard one, and by default, the changes already present in the session when a form opens in the interactive view outside an apply transaction are treated as made before the reference point. The [previous value](Previous_value_PREV.md) operator does not switch modes — it always uses the session-start scope — but for a global synchronous event the apply runs in a fresh transaction, so "session start" inside the handler corresponds to the time when the previous occurrence of the event finished handling.

Event mode is also supported for the [cancel changes](Cancel_changes_CANCEL.md) operator. In this case, when changes are canceled inside the global event handler, the session is not cleared, but [applying changes](Apply_changes_APPLY.md) which led to the execution of this handler is canceled. The global event must be synchronous, otherwise the platform will throw an error.

By default, the following modes are used in event handling:

-   for the previous value operator: standard mode (value at the beginning of the session)
-   for change operators - event (value at the time the previous event occurred). 
-   for the cancel changes operator - event mode (canceling the apply, not clearing the session) in a synchronous global event handler, and standard mode (clearing the session) in a local one.

In the value of an assignment event - the part written into the property, as opposed to the condition - the previous value operator is not held at the start of the apply: it is read as of the moment the assignment runs, after the events applied before it. The [working parameter](Working_parameters.md) `useEventValuePrevHeuristic` (`true` by default) is what allows that. With it off those values are held like the ones in the condition, which costs extra work in every apply and buys no real consistency in time anyway. It is read while the logics are being built, so it takes effect only after a server restart.


:::info
For change operators and the previous value operator, when executing global synchronous event handlers, these modes (standard and event) coincide
:::

### Language

To create actions that handle events, use the [`ON` statement](../language/ON_statement.md).

### Examples

```lsf
CLASS Sku;
name = DATA STRING[100] (Sku);

ON {
    LOCAL changedName = BOOLEAN (Sku);
    changedName(Sku s) <- CHANGED(name(s));
    IF (GROUP SUM 1 IF changedName(Sku s)) THEN {
        MESSAGE 'Changed ' + (GROUP SUM 1 IF changedName(Sku s)) + ' skus!!!';
    }
}

CLASS Order;

CLASS Customer;
name = DATA STRING[50] (Customer);

customer = DATA Customer (Order);
discount = DATA NUMERIC[6,2] (Order);

ON LOCAL {
    FOR CHANGED(customer(Order o)) AND name(customer(o)) = 'Best customer' DO
        discount(o) <- 50;
}
```

 
