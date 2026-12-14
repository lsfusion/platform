---
slug: "/Brief_via_app"
title: 'Brief: running application'
---

## Running application

An application's `/mcp` reaches its deployed source (`lsfusion_files_*`), data and actions (`lsfusion_eval`, `lsfusion_exec`). [Eval code](../paradigm/Eval_EVAL.md) can add local elements and call loaded ones but cannot change the project's persistent structure. Settings and [saved customization](#saved-customization) are stored data, changed in the running application. The logics' code among them changes that structure too, at the next start of the server. The project's source files change only by a source edit and a deployment, outside this kind.

## A call over `/mcp`

`Authentication.currentUser[]` is the MCP token's account, possibly a shared integration account rather than the person asking. A dialog has nobody to answer it: `ASK` receives YES without asking anyone, `INPUT` is unsupported, and an interactive form does not open. Discarding the call's session does not undo what called actions applied themselves, or effects outside the database.

## Saved customization {#saved-customization}

[`SystemEvents`](../paradigm/System_SystemEvents.md) stores customization code in the database:
- of a form of the logics — `EXTEND FORM` and `DESIGN` statements — in `dataExtendCode[Form]` for all users and `dataExtendCode[Form, User]` for one user, joined and compiled when the form is created. A form the application's code declares is changed in that code;
- of the application — `NAVIGATOR` and `WINDOW` statements and the forms, actions and properties the added elements need — in `dataExtendCode[]` and `dataExtendCode[User]`, joined and compiled when a connection of the user starts;
- of the logics — what any module declares: classes and their tables, stored properties, events, constraints — in `logicsExtendCode[]`, for all users: the body of the module `LogicsExtendCode`, built into the logics when the server starts, with the database synchronized to it.

A form's and the application's code refuse classes, global events and constraints, as eval code does.

## Customization reads and writes

Writing or dropping any of them takes the right to evaluate a script, as `lsfusion_eval` does. `lsfusion_eval` reads a fragment with `RETURN`. The current user's fragment is replaced whole through `lsfusion_exec` by `SystemEvents.customizeFormUser[STRING, TEXT]`, whose `params` are the form's canonical name and the code, and by `SystemEvents.customizeNavigatorUser[TEXT]`, with the code. They save it in a separate session without applying the caller's changes. `NULL` or empty code removes it, and a refused save raises an error with its reason. `lsfusion_eval` writes the other fragments, another user's included, whole with `APPLY`. A refused save cancels the apply, with the reason in `System.applyMessage[]`.

## Typical customizations

The column or tab asked for may already be in the form's state or code, its saved fragments included. In a form's code:
- a column — `EXTEND FORM` with `PROPERTIES`; the code can declare a non-stored property for it, a count as `GROUP SUM 1 BY ...`;
- row highlighting — `EXTEND OBJECTS` inside `EXTEND FORM`, with the group option `BACKGROUND`;
- a tab — `EXTEND FORM` adds an object group with `FILTERS` by the current object, and in `DESIGN` `MOVE` places its container in one with `tabbed = TRUE`;
- a default filter — `FILTERGROUP` with `FILTER ... DEFAULT`, a default sorting — `ORDERS`.

In the application's code:
- a list or a report the user opens without the agent — a `FORM` with `FILTERS` for a subset or `GROUP SUM ... BY` for totals, which `NEW` in `NAVIGATOR` adds to a folder, `AFTER` or `BEFORE` an element there;
- a menu section — `NEW FOLDER` in `NAVIGATOR`, with `MOVE` for the existing elements.

In a form's code, `EXTEND FORM` and `DESIGN` take the form's name and refuse its canonical name.

## Customization check {#customization-check}

A save compiles a changed code without running it — the logics' code by a build of the logics with it in a separate process, which takes the build's time — and refuses a code that does not compile, saving nothing. A cleared code for all users or of the logics is not compiled, nor are users' codes over it, while a cleared user's code leaves the one for all users, if any, compiled as the user's was used. The save does not find runtime errors, a code broken by a changed code it is compiled over, or what only the database synchronization finds. A form's or the application's code that does not compile as the form is created or the connection starts is left out with its error reported: a client shows it, while a call over `/mcp` returns a form's error in `messages` and only logs the application's on the server.

## Customization effect {#customization-effect}

A form's change shows when the form is created again. The application's shows when a connection starts again, and the logics' when the server starts again, which disconnects every user. Over `/mcp` each call of `lsfusion_eval` or `lsfusion_exec` takes the application's code, and what it declares, as saved when the call begins, while the user reopens the form or restarts the client. On the page see [form recreation](Brief_via_webapp.md#form-recreation). A start the logics' code stops is fixed in the database, outside this kind.

What a form's code declares is named in a namespace new at every compilation: the code cannot give one. So is what the application's code declares, unless the header of the joined code, the fragment for all users first, gives `NAMESPACE`. The logics' code names its declarations in `LogicsExtendCode` unless it gives its own namespace, and a form a code customizes keeps its name.

## Client actions over `/mcp`

A call over `/mcp` has no user's client: in the call itself a `MESSAGE` only returns to the caller in `messages`, and a form or a file cannot open. To run a client action in a connected user's client, the script delivers it to that user's [connection](../paradigm/System_SystemEvents.md) (`SystemEvents.Connection`) with [`NEWEXECUTOR ... CLIENT`](../language/NEWEXECUTOR_operator.md) and a nested plain `NEWTHREAD`:

```lsf
FOR userLogin(Connection c) = 'alice' AND connectionStatus(c) = ConnectionStatus.connectedConnection DO
    NEWEXECUTOR {
        NEWTHREAD MESSAGE 'The report is ready';
    } CLIENT c NOWAIT;
```

Here the connections are those of the user with the login `alice`. A user can have several connected connections — browser tabs, a desktop client — and `FOR` reaches each. `lastActivity[Connection]` tells the most recently active one. The delivered action runs on the server in a new session at that connection's navigator, not in an open form's session. Its interactive operators address that client's UI, and `Authentication.currentUser[]` there is the connection's user. `NOWAIT` returns at once, without waiting for the action to finish; `WAIT` waits, with an optional timeout.

On the application's page this is not needed for the user's own client: there [eval and exec](Brief_via_webapp.md) already run in it. Delivery to a connection remains there only for the rare case of acting in another tab or client of the user.

## The application's page

The application's page is usually at the address of `/mcp` with `/main` in place of `/mcp`. In a browser that supports WebMCP, over https or at `localhost`, the page gives the browser's AI agent [its tools](Brief_via_webapp.md): `lsfusion_client` and `lsfusion_eval` / `lsfusion_exec` in the user's client. A call over `/mcp` cannot change a form the user has open or see its unsaved edits; the page's tools can, as the user signed in there. The page an agent works on and the `/mcp` it is connected to can be of different applications.
