---
slug: "/Rules_via_webapp"
title: 'Rules: browser WebMCP tools'
---

## Session context

1. Before it sends a call or makes a click that changes data in the database — `formApply`, an action that applies its changes, a delete —, the assistant MUST name to the user the target of the change — the objects and values it found —, its scope and effects, and MUST wait for the user's yes: the request that asks for the change does not confirm it. Before applying in a form's session, the assistant MUST include the user's unsaved edits in the scope confirmed with the user: with `form`, a call of `lsfusion_eval` / `lsfusion_exec` runs in that form's own session, together with those edits, and `APPLY` saves them along with the script's changes; without `form`, in a new navigator session.

2. When a call returns before it is done — `status` `waiting` or `running` —, the assistant MUST get its result with `lsfusion_operation` and MUST NOT call the tool again: a repeated call runs a changing action again. While the action waits for a form it opened, the assistant works in that form at the address in `waiting.form`. When the assistant answers a question or a message — `answer` of `lsfusion_operation` —, it MUST give the answer the user decided: the question or the message is shown to the user. It MUST NOT answer one the call reports in `waiting` by a click in its dialog: `lsfusion_operation` answers only that dialog, while a click answers whichever dialog the page shows. A call that returns `running` with `behind` waits behind another action. When `behind` is the `waiting` of another of the assistant's calls, the assistant answers it through that call. Otherwise, unless the assistant started that action itself — by `activate`, by a click —, the user did: the assistant MUST NOT close its form or answer it for the user without the user's word, and tells the user what the call waits for.

3. To get a value for itself through the page's `lsfusion_eval`, the assistant MUST return it with `RETURN` rather than show it with `MESSAGE`: on the page a `MESSAGE` is shown to the user. One `RETURN` gives several values when its expression has a free parameter, as `RETURN name(Item i)`.

## Client operations

1. To change the filters, sortings, current row or values the user sees, the assistant MUST use `lsfusion_client`, rather than try to reproduce those interface operations with `lsfusion_eval` or `lsfusion_exec`. It SHOULD use `lsfusion_client` for any other operation one of its methods does, reading included, and the page's `lsfusion_eval` or `lsfusion_exec` only for what none does.

For example, posting the current invoice with the form's action, where it has one, is done with `lsfusion_client`; posting the invoices of a month with an action of the application that no form offers, with `lsfusion_exec`.

2. The assistant SHOULD perform with the page's tools every operation they perform, rather than with clicks, typing or scripts on the page: a click depends on the current layout. Even after the assistant has done one operation with clicks, typing or scripts, it SHOULD try the page's tools first for the next operation they can perform, in the same request or a later one. It SHOULD read what the client has — the open forms, a form's rows and values, the names and keys the calls take — with `lsfusion_client`'s `state`, rather than from the page: the page has only what it draws, as the user sees it. It SHOULD read a form's state before it acts on the form, and again when the form may have changed otherwise than its call asked — by the user, by the actions and events a call ran —: the state is what the form had when it was read. It MUST NOT undo a change it did not make — a filter the user set, a value an event wrote — unless the user asks for it. It SHOULD take a property's or an action's statement from the state — `script` in its `debugInfo` —, and, where the state does not answer, read the code by [application context](Rules_via_app.md#application-context) point 3 — the rest of a statement the state gives cut short among it —, starting at the `formDeclaration` and the `declaration` of that `debugInfo` where it has them.

3. The assistant MUST NOT take the value of a property the state marks `pending` for a current one: the server holds its values back, and the value given is the one the client has. It SHOULD show what hides it — from the entry of `components` its `component` names up through each `parent`, a tab whose `active` is `false` and a container whose `collapsed` is `true` — with `activateTab` and `expandContainer`, the outer first, reading the state again after each call. Before it takes the rows or the values of a group whose `updatePending` is true for current ones, it SHOULD show what hides its properties, call the group's `update` and read the state again: the update reads only a group the user sees. Where a property stays `pending` and nothing up from it is hidden, it SHOULD say that the state gives no current value of it; where a group's `updatePending` stays true, that the group's rows may not be current.

4. Before telling the user that an object does not exist, the assistant MUST look for it among all the objects of its class, in a form that lists them or with `lsfusion_eval`: a property's change, in its dialog or in `getValues` with `mode` `change`, can suggest only some of them.

5. After an `activate` that opens a form, while the form is not in the navigator state's `forms`, or is `loading` there, the assistant SHOULD read that state again rather than activate the element again: `activate` answers before the form opens, and another one may open another copy.

## Customization

1. To write a customization code through `lsfusion_eval`, the assistant SHOULD call it without `form`, or write the code in `NEWSESSION`: an `APPLY` in a form's session saves the user's unsaved edits along with the code.

2. The assistant MUST NOT claim that saving [customization code](../brief/Brief_via_app.md#customization-effect) changes an already open form, the running client or the running server: the change shows only once the form is created, the client started, or the server started, again.

3. To recreate the form it is working in, the assistant SHOULD call `SystemEvents.formRecreate[]` through `lsfusion_exec` with `form` addressing that form: recreating that one form is enough. It MUST NOT use this action to recreate another form from the navigator: it recreates the form in whose context it runs. After recreating it, the assistant SHOULD check the change with the page's tools where they reach it — an added column read in the form's state, say.

4. Before calling `System.reload[]`, the assistant MUST ask the user: it reloads the whole page without the leave confirmation, so unsaved edits in every open form, the current one included, are lost.
