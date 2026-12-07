---
slug: "/Change_sessions"
title: 'Change sessions'
---

[Actions](Actions.md) can change the state of the system in which they are executed. It is not always desirable to write these changes directly to the database, both from the perspective of integrity and from the perspective of the ergonomics of the system. The platform therefore allows to accumulate these changes locally in *change sessions.* 

Changes in a session may be changes in [data](Data_properties_DATA.md) properties, including local ones, as well as changes in [classes](User_classes.md) of objects. The former are done by actions created using the [property change operator](Property_change_CHANGE.md), the latter using the [add](New_object_NEW.md)/[change](Class_change_CHANGECLASS_DELETE.md) object class operators.

Each time an action is executed, the *current* session is determined by the execution context: for an action invoked from a form (the most common case) the form's session becomes its current session; for a nested call the caller's current session is inherited; for a top-level invocation (scheduler, event handler, remote call) the session is supplied by the platform when the action is dispatched. The current session can also be replaced for the inner action by the [new session](New_session_NEWSESSION_NESTEDSESSION.md) operator.

If an action refers to some property during the execution, then its value is calculated taking into account the changes made in the current session of that action.

Two basic operations are supported for a session — [application](Apply_changes_APPLY.md) and [cancellation](Cancel_changes_CANCEL.md) — as well as a set of operators for [working with changes](Change_operators_SET_CHANGED_etc.md) (including getting a [previous value](Previous_value_PREV.md) in the session).

Note that change sessions are not thread safe, therefore when using operators that explicitly or implicitly perform actions in a new thread and do not block their execution flow, it is highly recommended not to access the current session after they are executed (such "multi-threaded" operators include the [new thread](New_threads_NEWTHREAD_NEWEXECUTOR.md) and [asynchronous](In_an_interactive_view_SHOW_DIALOG.md#flow) [form opening](In_an_interactive_view_SHOW_DIALOG.md) operators). In this case, it is recommended that you always create a new session.

### Session life cycle {#lifecycle}

#### Applying and canceling {#apply}

In a session that is not nested, applying and canceling changes work as follows:

|Operation|Changes of data and classes|[Local properties](Data_properties_DATA.md#local)|
|---|---|---|
|Successful [apply](Apply_changes_APPLY.md)|Written to the database, after which the session is cleared|Reset to `NULL`, except those [nested](#local) for this operation|
|Canceled apply: a constraint on a global event is violated, or a cancel runs in the applied action or in a synchronous global event handler|The transaction is rolled back together with the changes of the applied action and of the global event handlers. The session keeps the changes made before the transaction, including those of the local event handlers at the start of the apply|Kept as they were before the transaction|
|[Cancel](Cancel_changes_CANCEL.md) outside an apply transaction|Undone: created objects disappear, and class and value changes are reverted|Reset to `NULL`, except those nested for this operation|

After the apply changes operator completes, `System.canceled[]` is `TRUE` if the apply was canceled and `NULL` otherwise, and `System.applyMessage[]` holds the messages issued during the apply transaction. By default, at the start of the transaction and again after a canceled apply, a row is [dropped](Apply_changes_APPLY.md) from the changes if an argument or the value is an object that has meanwhile been deleted in the database or has changed class there to one the property does not accept.

#### Local properties {#local}

|Local property|In a session that is not nested, after a successful apply or after a cancel outside an apply transaction|Into a [new session](#new) and back|
|---|---|---|
|Not nested|Reset to `NULL`|Not carried: `NULL` in the new session, and the values assigned there stay there|
|[Nested](Session_management.md#nested)|Kept|Carried in and copied back|
|Nested for applying and canceling only|Kept|Not carried, as if not nested|
|Nested for new sessions only|Reset to `NULL`|Carried in and copied back|

A new session carries in and copies back only the nested local properties that the action executed in it uses or changes, and all the nested local properties if the action can open an interactive form other than an embedded form or a popup. A nested session receives every local property, since it copies the whole session, and copies back the nested ones by the same rule as a new session. A new session on a separate SQL connection carries no local properties in either direction.

A local property can also be marked nested on a particular operator — by name, or together with all the local properties of the session. Such a mark covers only that operator. In particular, a mark on a new session does not cover an apply or a cancel executed in it: a successful apply and a cancel outside an apply transaction reset the property, and the reset value is what is copied back, unless that apply or cancel marks the property too, or the property is declared nested in a mode that keeps it after applying and canceling.

#### New sessions {#new}

|Session|What it sees|When the action finishes|An apply and a cancel in it|
|---|---|---|---|
|[New session](New_session_NEWSESSION_NESTEDSESSION.md)|The database without the changes of the current session, plus the [nested local properties](#local) carried in. Created objects and class changes are carried in only when this is requested|The nested local properties are copied back, and if created objects and class changes are carried in, those of the new session are copied back too|As in a session that is [not nested](#apply). An apply writes the changes of the new session to the database, while the current session keeps its own changes|
|[Nested session](New_session_NEWSESSION_NESTEDSESSION.md#nested)|All changes of the current session, local properties included. Before the nested session is created, the [local event handlers](#events) of the current session are executed|The nested local properties are copied back|An apply copies all changes to the current session and writes nothing to the database: synchronous global event handlers and checks of constraints on a global event run when these changes are applied to the database. A cancel copies the changes of the current session into the nested session again|
|[New session on a separate SQL connection](New_session_NEWSESSION_NESTEDSESSION.md#newsql)|The data committed in the database, without the local properties and class changes of the current session|Nothing is copied back|As in a session that is not nested. An apply runs in a transaction of its own, independent of the current session|

If any of these sessions is to be created during the apply transaction of the current session — in the applied action or in a global event handler — none is created. The action is deferred: it runs in the current session, inside the same transaction, after the event handlers and constraint checks of the apply have run and the changes have been written, and then the event handlers and constraint checks run again for its changes. Its changes are committed or rolled back together with those of the apply, and an apply inside it does not apply anything separately.

#### Event handlers and constraints {#events}

|What runs|When|On a cancel or a violation|
|---|---|---|
|[Local event](Events.md#local) handlers|Not when data changes, but outside an apply transaction: when a form open in the interactive view synchronizes its changes, when such a form opens (by default), at the start of an apply, when a nested session is created, and when `System.executeLocalEvents[]` is called|The changes of the session are canceled|
|Synchronous [global event](Events.md) handlers|Inside the apply transaction, after the applied action, in the order of dependencies together with constraint checks and materialization updates. Not when a nested session is applied|The apply is canceled|
|[Constraints](Constraints.md) on a global event (the default)|Together with the global event handlers, so a constraint sees the changes of the handlers that precede it in the order of dependencies. Not when data changes, not when local events run, and not when a nested session is applied|A violation cancels the apply, and the constraints after the violated one in the order of dependencies are not checked|
|Constraints on a local event|Where local events run|A violation cancels the changes of the session|

#### Previous values and change operators {#prev}

|Where it is read|[Previous value](Previous_value_PREV.md)|[Change operators](Change_operators_SET_CHANGED_etc.md)|
|---|---|---|
|Outside event handlers and constraints|The current value in the database without the changes of the session|Show the changes of the session|
|In a local event handler|The same|Show the changes made since the [reference point](Events.md#change), which is the end of the previous execution of local events in the session, and before the first one, the start of the session. By default, the changes already present in the session when a form opens in the interactive view outside an apply transaction are treated as made before the reference point|
|In a synchronous global event handler or a constraint on a global event|The value in the database before the changes being applied|Show the changes being applied|
