---
slug: "/Rules_via_app"
title: 'Rules: running application'
---

## Application context

1. For a running-the-system task, the assistant SHOULD read `lsfusion_get_guidance(brief='operation')` before choosing a mechanism. It MUST read the area rules its code triggers, temporary scripts included.

2. The assistant SHOULD use the application's existing forms, filters, properties and actions before declaring its own in a script or a [customization](#logic-changes).

3. Where what it has of a form does not answer what the assistant needs to know — what events and constraints do, what lies beyond the form, why a call was refused or answered unexpectedly —, it SHOULD read the code rather than infer it from what it sees: with `lsfusion_files_*`, the form's, with its [saved customization](../brief/Brief_via_app.md#saved-customization), then, where that is not enough, the application's, starting, where it can, from where each declares the element rather than reading whole modules. What it finds, it uses by point 2.

## Action execution

1. The assistant MUST treat `lsfusion_eval` and `lsfusion_exec` calls as execution on live data and MUST confirm the target, scope and effects of a change with the user before making it. Before treating a call as read-only, it MUST check the called actions for their own `APPLY` and external effects: discarding the call's session does not undo them.

2. In scripts, the assistant MUST follow the area rules on [non-interactive `APPLY`](Rules_changes.md#change-sessions-newsession-apply), [local events](Rules_changes.md#where-local-events-actually-run) and [raw `r'...'` literals in comparisons](Rules_view.md#internationalization).

3. Where a call answered with an error, or the `APPLY` of its script was canceled (`canceled[]`), the assistant MUST NOT tell the user that the change was saved or the value obtained. It MUST say what it could not do or get, rather than give an estimate or a guess in its place.

## Logic changes

1. The assistant MUST distinguish executing actions, saving settings and customization, and changing the logic. For what neither eval code nor a form's or the application's code declares — a class, a stored property, a global event, a constraint — it MUST use the logics' [customization code](../brief/Brief_via_app.md#saved-customization) or a source edit and deployment, and let the user choose: the logics' code is held by this installation's database rather than by the project's source files.

2. Where a form's or the application's [customization](../paradigm/System_SystemEvents.md) code covers the request, the assistant SHOULD use it rather than the logics' code or a source edit, which take a start of the server or a deployment. Where the request does not say whether the change is for one user or for all, it MUST ask the user. It MUST write the fragment of that scope: a wider one changes more than the request asks for. Before writing a fragment, it MUST read it and keep the code the change does not concern: a write replaces the whole fragment.

## Customization code

1. The assistant SHOULD NOT check a code by a trial run through `lsfusion_eval`: the [save](../brief/Brief_via_app.md#customization-check) compiles a changed code as the form, the connection or the start does, while eval code refuses the classes, global events and constraints the logics' code may declare. It MUST NOT treat a saved code, or a call that raised no error, as proof that the customization took effect: a call goes on without a code that does not compile. It MUST verify the result once the change takes effect — itself where its calls reach it, over `/mcp` the application's code at once and the logics' after the start of the server, and through the user, told what to reopen, where only the user's client shows it. It MUST check reported customization errors, those of the unchanged codes compiled over a changed one as well — users' own codes over the code for all users, forms' codes over the application's, both over the logics' —: they are compiled only as they are used.

2. Before writing the logics' code, the assistant MUST agree with the user who starts the server again and when: the change takes effect only then, and the start disconnects every user. It MUST NOT drop from the code, without the user's consent, a class or a stored property that holds data, or a `REQUIRE` that alone brings a module into the logics: their data leaves the application, and writing the code back does not return it, or the start stops while dropping a table with data (`db.denyDropTables`) or a module (`db.denyDropModules`) is denied. After the start, it MUST check that what the code declares is there.

3. When a page's tool or another code must address what the application's code declares by a full name that holds across compilations, the assistant MUST give that code a namespace of its own (`NAMESPACE`): without it, the name changes with every compilation.

## A call over `/mcp`

1. The assistant MUST NOT report `MESSAGE` output in `messages` as shown to the user, or an empty answer as successful execution of an `@@ui` action: the output only returns to the caller, and the action is queued for the interface instead of running.

2. The assistant MUST obtain needed values and confirmation from the user before calling code that requires them. It MUST NOT use `ASK` for consent: it receives YES without asking anyone.

3. Before user-specific work — a personal setting, a personal customization — the assistant MUST establish whose account it changes: over `/mcp`, `Authentication.currentUser[]` is the token's account, possibly a shared integration account.

## Client actions over `/mcp`

[Client actions](../brief/Brief_via_app.md) in a call over `/mcp` have no client to run on; on the page the user's own client runs them directly, and delivery is left for the rare case of another tab or client.

1. To show something to a user or open a form for them from a call over `/mcp`, the assistant MUST deliver the action to that user's connection with [`NEWEXECUTOR ... CLIENT`](../language/NEWEXECUTOR_operator.md) and a nested plain `NEWTHREAD`: in the call itself a `MESSAGE` only returns to the caller, and a form cannot open. Before delivering, it MUST establish which user and which of the user's connections are meant. It MUST NOT assume the delivered action shares an open form's session: it runs in a separate navigator session, which matters when the task depends on an open form's pending changes.

2. The assistant MUST NOT substitute [`NEWTHREAD ... CLIENT`](../language/NEWTHREAD_operator.md) with a local property for that delivery: it only records a notification id. It MUST NOT treat a returning `NOWAIT` delivery as proof that the action has completed.

## The application's page

1. Where the assistant can use a browser that gives the application's [page](../brief/Brief_via_app.md#the-applications-page) its tools — a browser already open, or one it can open itself —, it SHOULD handle the user's request, including a question about data, on that page with those tools, opening the page if it is not open and leaving the sign-in to the user. Over `/mcp` it SHOULD call only what it cannot do on the page, where the token's account and a session of its own suit the call, and SHOULD tell the user where the application shows the result, if it does.
